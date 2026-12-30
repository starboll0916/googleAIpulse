package com.example.data.remote

import android.util.Log
import android.util.Xml
import androidx.core.text.HtmlCompat
import com.example.data.Article
import com.example.data.FeedFetchResult
import com.example.data.NewsSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

private const val TAG = "RssFeedService"
private const val MAX_ITEMS_PER_SOURCE = 18

private val IMG_SRC_PATTERN = Pattern.compile(
    "<img[^>]+src=[\"']([^\"']+)[\"']",
    Pattern.CASE_INSENSITIVE
)

class RssFeedService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()
) {

    suspend fun fetchAllFeeds(): FeedFetchResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val results = coroutineScope {
            NewsSource.entries.map { source ->
                async { source to runCatching { fetchSource(source) } }
            }.awaitAll()
        }

        val articles = mutableListOf<Article>()
        val failed = mutableListOf<NewsSource>()

        for ((source, result) in results) {
            result.onSuccess { list ->
                if (list.isEmpty()) {
                    Log.w(TAG, "Source ${source.id} returned 0 items")
                    failed += source
                } else {
                    articles += list
                }
            }.onFailure { err ->
                Log.e(TAG, "Failed fetching ${source.id}: ${err.message}", err)
                failed += source
            }
        }

        val deduped = articles
            .distinctBy { it.id }
            .sortedByDescending { it.publishedAtMillis }

        FeedFetchResult(
            articles = deduped,
            failedSources = failed,
            fetchedAtMillis = now
        )
    }

    private fun fetchSource(source: NewsSource): List<Article> {
        if (source == NewsSource.GITHUB_TRENDING) {
            return fetchGitHubTrending(source)
        }
        val urls = listOfNotNull(source.primaryUrl, source.fallbackUrl)
        var lastError: Exception? = null
        for (url in urls) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "GoogleAIPulseAndroid/1.0 (+https://blog.google/)")
                    .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code} for $url")
                    }
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) {
                        throw IllegalStateException("Empty RSS body for $url")
                    }
                    val parsed = parseFeedXml(body, source)
                    if (parsed.isNotEmpty()) {
                        return parsed.take(MAX_ITEMS_PER_SOURCE)
                    }
                }
            } catch (e: Exception) {
                lastError = e
                Log.w(TAG, "Attempt failed for $url: ${e.message}")
            }
        }
        throw lastError ?: IllegalStateException("No items parsed from ${source.id}")
    }

    private fun fetchGitHubTrending(source: NewsSource): List<Article> {
        val request = Request.Builder()
            .url(source.primaryUrl)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"
            )
            .header("Accept", "text/html,application/xhtml+xml")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code} for ${source.primaryUrl}")
            }
            val html = response.body?.string().orEmpty()
            if (html.isBlank()) {
                throw IllegalStateException("Empty HTML body for ${source.primaryUrl}")
            }
            val parsed = parseGitHubTrendingHtml(html, source)
            if (parsed.isEmpty()) {
                throw IllegalStateException("No trending repositories parsed from ${source.primaryUrl}")
            }
            return parsed.take(MAX_ITEMS_PER_SOURCE)
        }
    }

    internal fun parseGitHubTrendingHtml(html: String, source: NewsSource): List<Article> {
        val articleRegex = Regex(
            "<article[^>]*class=\"[^\"]*Box-row[^\"]*\"[^>]*>(.*?)</article>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        val repoLinkRegex = Regex(
            "<h2[^>]*>.*?<a[^>]*href=\"/([^/\"?#\\s]+/[^/\"?#\\s]+)\"",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        val descRegex = Regex(
            "<p[^>]*class=\"[^\"]*col-9[^\"]*\"[^>]*>(.*?)</p>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        val langRegex = Regex(
            "itemprop=\"programmingLanguage\"[^>]*>(.*?)</span>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        val totalStarsRegex = Regex(
            "href=\"/[^\"\\s]+/stargazers\"[^>]*>(.*?)</a>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        val starsTodayRegex = Regex(
            "([0-9][0-9,]*)\\s+stars\\s+today",
            RegexOption.IGNORE_CASE
        )

        val now = System.currentTimeMillis()
        val results = mutableListOf<Article>()
        articleRegex.findAll(html).forEachIndexed { index, match ->
            val block = match.groupValues[1]
            val repoPath = repoLinkRegex.find(block)?.groupValues?.getOrNull(1)?.trim() ?: return@forEachIndexed
            val repoUrl = "https://github.com/$repoPath"
            val owner = repoPath.substringBefore('/').ifBlank { "GitHub" }
            val description = descRegex.find(block)?.groupValues?.getOrNull(1)?.let(::cleanText).orEmpty()
            val language = langRegex.find(block)?.groupValues?.getOrNull(1)?.let(::cleanText).orEmpty()
            val totalStars = totalStarsRegex.find(block)?.groupValues?.getOrNull(1)?.let(::cleanText).orEmpty()
            val starsToday = starsTodayRegex.find(block)?.groupValues?.getOrNull(1)?.trim().orEmpty()

            val metaParts = mutableListOf<String>()
            if (language.isNotBlank()) metaParts += language
            if (starsToday.isNotBlank()) metaParts += "+$starsToday today"
            if (totalStars.isNotBlank()) metaParts += "$totalStars stars"

            val summary = buildString {
                if (metaParts.isNotEmpty()) {
                    append(metaParts.joinToString(" · "))
                }
                if (description.isNotBlank()) {
                    if (isNotEmpty()) append(" — ")
                    append(description)
                }
            }.ifBlank { "Trending repository on GitHub: $repoPath" }

            val content = buildString {
                append(repoPath)
                if (metaParts.isNotEmpty()) {
                    append(" (")
                    append(metaParts.joinToString(" · "))
                    append(")")
                }
                if (description.isNotBlank()) {
                    append("\n\n")
                    append(description)
                }
                append("\n\nOpen the original repository on GitHub to explore the README, code, and releases.")
            }

            val cats = buildList {
                if (language.isNotBlank()) add(language)
                add("Trending")
                add("#${index + 1}")
            }

            results += Article(
                id = stableId(repoUrl),
                source = source,
                titleEn = repoPath,
                summaryEn = summary.take(360).let { if (it.length == 360) "$it…" else it },
                contentEn = content,
                author = owner,
                articleUrl = repoUrl,
                imageUrl = null,
                publishedAtMillis = now - (index * 60_000L),
                categories = cats
            )
        }
        return results
    }

    internal fun parseFeedXml(xml: String, source: NewsSource): List<Article> {
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            setInput(StringReader(xml))
        }

        val articles = mutableListOf<Article>()
        var inEntry = false
        var title = ""
        var link = ""
        var descriptionRaw = ""
        var contentEncodedRaw = ""
        var author = ""
        var pubDateRaw = ""
        var imageUrl: String? = null
        val categories = mutableListOf<String>()
        var currentTag = ""

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name.lowercase(Locale.US)
                    currentTag = tag
                    when (tag) {
                        "item", "entry" -> {
                            inEntry = true
                            title = ""
                            link = ""
                            descriptionRaw = ""
                            contentEncodedRaw = ""
                            author = ""
                            pubDateRaw = ""
                            imageUrl = null
                            categories.clear()
                        }
                        "media:content", "media:thumbnail" -> if (inEntry && imageUrl == null) {
                            val candidate = parser.getAttributeValue(null, "url")
                            if (isValidImageUrl(candidate)) imageUrl = candidate
                        }
                        "enclosure" -> if (inEntry && imageUrl == null) {
                            val type = parser.getAttributeValue(null, "type").orEmpty()
                            val candidate = parser.getAttributeValue(null, "url")
                            if (type.startsWith("image/", ignoreCase = true) && isValidImageUrl(candidate)) {
                                imageUrl = candidate
                            }
                        }
                        "link" -> if (inEntry) {
                            val href = parser.getAttributeValue(null, "href")
                            val rel = parser.getAttributeValue(null, "rel").orEmpty()
                            if (!href.isNullOrBlank() && (rel.isBlank() || rel.equals("alternate", true))) {
                                link = href.trim()
                            }
                        }
                        "category" -> if (inEntry) {
                            val term = parser.getAttributeValue(null, "term")
                            if (!term.isNullOrBlank()) {
                                categories += cleanText(term)
                            }
                        }
                    }
                }
                XmlPullParser.TEXT -> if (inEntry) {
                    val text = parser.text.orEmpty()
                    if (text.isNotBlank()) {
                        when (currentTag) {
                            "title" -> title += text
                            "link" -> if (link.isBlank()) link += text
                            "description", "summary" -> descriptionRaw += text
                            "content:encoded", "content" -> contentEncodedRaw += text
                            "author", "dc:creator", "name" -> if (author.isBlank()) author += text
                            "pubdate", "published", "updated", "dc:date" -> if (pubDateRaw.isBlank()) pubDateRaw += text
                            "category" -> categories += text
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.lowercase(Locale.US)
                    if (tag == "item" || tag == "entry") {
                        inEntry = false
                        val cleanTitle = cleanText(title)
                        val cleanLink = link.trim()
                        if (cleanTitle.isNotBlank() && cleanLink.isNotBlank()) {
                            if (imageUrl == null) {
                                imageUrl = extractFirstImageUrl(contentEncodedRaw)
                                    ?: extractFirstImageUrl(descriptionRaw)
                            }
                            val plainDesc = cleanText(descriptionRaw)
                            val plainContent = cleanText(contentEncodedRaw)
                            val (summary, fullContent) = if (source == NewsSource.HACKER_NEWS) {
                                formatHackerNewsSummary(cleanLink, plainDesc, cleanTitle)
                            } else {
                                val s = (plainDesc.ifBlank { plainContent }).take(360)
                                    .let { if (it.length == 360) "$it…" else it }
                                val c = plainContent.ifBlank { plainDesc }.take(2400)
                                s to c
                            }
                            val cleanAuthor = cleanText(author).ifBlank { source.labelEn }
                            val uniqueCats = categories.map(::cleanText)
                                .filter { it.isNotBlank() && it.length <= 28 }
                                .distinct()
                                .take(4)

                            articles += Article(
                                id = stableId(cleanLink),
                                source = source,
                                titleEn = cleanTitle,
                                summaryEn = summary.ifBlank { cleanTitle },
                                contentEn = fullContent.ifBlank { summary.ifBlank { cleanTitle } },
                                author = cleanAuthor,
                                articleUrl = cleanLink,
                                imageUrl = imageUrl,
                                publishedAtMillis = parseDateMillis(pubDateRaw.trim()),
                                categories = if (source == NewsSource.HACKER_NEWS && uniqueCats.isEmpty()) {
                                    extractHost(cleanLink)?.let { listOf(it, "Frontpage") } ?: listOf("Frontpage")
                                } else uniqueCats
                            )
                        }
                    }
                    currentTag = ""
                }
            }
            eventType = parser.next()
        }
        return articles
    }

    private fun cleanText(raw: String): String {
        if (raw.isBlank()) return ""
        val decoded = HtmlCompat.fromHtml(raw, HtmlCompat.FROM_HTML_MODE_LEGACY).toString()
        return decoded
            .replace('\u00A0', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun extractFirstImageUrl(html: String): String? {
        if (html.isBlank()) return null
        val matcher = IMG_SRC_PATTERN.matcher(html)
        return if (matcher.find()) {
            val url = matcher.group(1)?.trim()
            if (isValidImageUrl(url)) url else null
        } else null
    }

    private fun isValidImageUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val lower = url.lowercase(Locale.US)
        return (lower.startsWith("https://") || lower.startsWith("http://")) &&
            !lower.contains("feedburner.com") &&
            !lower.endsWith(".svg") &&
            !lower.contains("1x1")
    }

    private fun parseDateMillis(raw: String): Long {
        if (raw.isBlank()) return System.currentTimeMillis()
        val formats = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "EEE, d MMM yyyy HH:mm:ss Z",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd"
        )
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(raw)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // Try next format.
            }
        }
        return System.currentTimeMillis()
    }

    private fun formatHackerNewsSummary(
        articleUrl: String,
        plainDescription: String,
        title: String
    ): Pair<String, String> {
        val pointsMatch = Regex("Points:\\s*(\\d+)", RegexOption.IGNORE_CASE).find(plainDescription)
        val commentsMatch = Regex("#\\s*Comments:\\s*(\\d+)", RegexOption.IGNORE_CASE).find(plainDescription)
        val host = extractHost(articleUrl)

        val parts = mutableListOf<String>()
        if (host != null) parts += host
        pointsMatch?.groupValues?.getOrNull(1)?.let { parts += "$it pts" }
        commentsMatch?.groupValues?.getOrNull(1)?.let { parts += "$it comments" }

        val summary = if (parts.isNotEmpty()) {
            "Featured on Hacker News · ${parts.joinToString(" · ")}"
        } else {
            "Trending discussion on Hacker News"
        }

        val fullContent = buildString {
            append(summary)
            append(". ")
            append("Headline: ")
            append(title)
            if (host != null) {
                append(". Source domain: ")
                append(host)
            }
            append(". Open the original post to read the full article or community discussion.")
        }
        return summary to fullContent
    }

    private fun extractHost(url: String): String? = try {
        java.net.URI(url).host?.removePrefix("www.")?.takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }

    private fun stableId(url: String): String {
        val canonical = url.trim().lowercase(Locale.US).substringBefore('?').trimEnd('/')
        val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }
}
