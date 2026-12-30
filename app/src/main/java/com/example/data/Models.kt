package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max

enum class AppLanguage(val code: String) {
    EN("EN"),
    KO("KO");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN
    }
}

enum class ThemeMode(val key: String) {
    SYSTEM("SYSTEM"),
    LIGHT("LIGHT"),
    DARK("DARK");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: SYSTEM
    }
}

enum class NewsSource(
    val id: String,
    val labelEn: String,
    val labelKo: String,
    val shortBadge: String,
    val primaryUrl: String,
    val fallbackUrl: String? = null
) {
    GOOGLE_AI(
        id = "GOOGLE_AI",
        labelEn = "Google AI",
        labelKo = "구글 AI",
        shortBadge = "GOOGLE AI",
        primaryUrl = "https://blog.google/technology/ai/rss/",
        fallbackUrl = "https://blog.google/innovation-and-ai/technology/ai/rss/"
    ),
    RESEARCH(
        id = "RESEARCH",
        labelEn = "Research",
        labelKo = "리서치",
        shortBadge = "RESEARCH",
        primaryUrl = "https://research.google/blog/rss/"
    ),
    DEEPMIND(
        id = "DEEPMIND",
        labelEn = "DeepMind",
        labelKo = "딥마인드",
        shortBadge = "DEEPMIND",
        primaryUrl = "https://deepmind.google/blog/rss.xml"
    ),
    HACKER_NEWS(
        id = "HACKER_NEWS",
        labelEn = "Hacker News",
        labelKo = "해커 뉴스",
        shortBadge = "HACKER NEWS",
        primaryUrl = "https://hnrss.org/frontpage",
        fallbackUrl = "https://news.ycombinator.com/rss"
    ),
    GITHUB_TRENDING(
        id = "GITHUB_TRENDING",
        labelEn = "GitHub Trending",
        labelKo = "GitHub 트렌딩",
        shortBadge = "GITHUB",
        primaryUrl = "https://github.com/trending"
    ),
    OPENAI(
        id = "OPENAI",
        labelEn = "OpenAI",
        labelKo = "OpenAI",
        shortBadge = "OPENAI",
        primaryUrl = "https://openai.com/news/rss.xml",
        fallbackUrl = "https://openai.com/news/company-announcements/rss.xml"
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.EN -> labelEn
        AppLanguage.KO -> labelKo
    }

    companion object {
        fun fromId(id: String): NewsSource =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: GOOGLE_AI
    }
}

enum class SourceFilterTab(
    val id: String,
    val labelEn: String,
    val labelKo: String,
    val sources: Set<NewsSource>
) {
    GOOGLE(
        id = "google",
        labelEn = "Google",
        labelKo = "구글",
        sources = setOf(NewsSource.GOOGLE_AI, NewsSource.RESEARCH, NewsSource.DEEPMIND)
    ),
    HACKER_NEWS(
        id = "hacker_news",
        labelEn = "Hacker News",
        labelKo = "해커 뉴스",
        sources = setOf(NewsSource.HACKER_NEWS)
    ),
    GITHUB(
        id = "github",
        labelEn = "GitHub",
        labelKo = "GitHub",
        sources = setOf(NewsSource.GITHUB_TRENDING)
    ),
    OPENAI(
        id = "openai",
        labelEn = "OpenAI",
        labelKo = "OpenAI",
        sources = setOf(NewsSource.OPENAI)
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.EN -> labelEn
        AppLanguage.KO -> labelKo
    }

    fun matches(source: NewsSource): Boolean = source in sources
}

data class StudioBrief(
    val takeaways: List<String>,
    val technicalImpact: String,
    val audience: String,
    val keyTerms: List<String>
) {
    fun toJsonString(): String {
        val obj = JSONObject()
        val takeawaysArr = JSONArray()
        takeaways.forEach { takeawaysArr.put(it) }
        val termsArr = JSONArray()
        keyTerms.forEach { termsArr.put(it) }
        obj.put("takeaways", takeawaysArr)
        obj.put("technicalImpact", technicalImpact)
        obj.put("audience", audience)
        obj.put("keyTerms", termsArr)
        return obj.toString()
    }

    companion object {
        fun fromJsonString(raw: String?): StudioBrief? {
            if (raw.isNullOrBlank()) return null
            return try {
                val obj = JSONObject(raw)
                val tArr = obj.optJSONArray("takeaways") ?: JSONArray()
                val takeaways = (0 until tArr.length()).mapNotNull {
                    tArr.optString(it).takeIf(String::isNotBlank)
                }
                val kArr = obj.optJSONArray("keyTerms") ?: JSONArray()
                val keyTerms = (0 until kArr.length()).mapNotNull {
                    kArr.optString(it).takeIf(String::isNotBlank)
                }
                val impact = obj.optString("technicalImpact", "").trim()
                val audience = obj.optString("audience", "").trim()
                if (takeaways.isEmpty() && impact.isBlank()) null
                else StudioBrief(takeaways, impact, audience, keyTerms)
            } catch (_: Exception) {
                null
            }
        }
    }
}

data class Article(
    val id: String,
    val source: NewsSource,
    val titleEn: String,
    val summaryEn: String,
    val contentEn: String,
    val author: String,
    val articleUrl: String,
    val imageUrl: String?,
    val publishedAtMillis: Long,
    val categories: List<String>,
    val titleKo: String? = null,
    val summaryKo: String? = null,
    val briefEn: StudioBrief? = null,
    val briefKo: StudioBrief? = null,
    val isBookmarked: Boolean = false,
    val isRead: Boolean = false,
    val translatedAtMillis: Long? = null
) {
    val hasKoreanTranslation: Boolean
        get() = !titleKo.isNullOrBlank() && !summaryKo.isNullOrBlank()

    fun displayTitle(language: AppLanguage): String =
        if (language == AppLanguage.KO && !titleKo.isNullOrBlank()) titleKo else titleEn

    fun displaySummary(language: AppLanguage): String =
        if (language == AppLanguage.KO && !summaryKo.isNullOrBlank()) summaryKo else summaryEn

    fun displayBrief(language: AppLanguage): StudioBrief? =
        if (language == AppLanguage.KO) briefKo else briefEn

    val estimatedReadMinutes: Int
        get() {
            val words = (contentEn.ifBlank { summaryEn }).split(Regex("\\s+")).size
            return max(1, (words / 180) + 1)
        }
}

data class ArticleTranslation(
    val id: String,
    val titleKo: String,
    val summaryKo: String
)

data class FeedFetchResult(
    val articles: List<Article>,
    val failedSources: List<NewsSource>,
    val fetchedAtMillis: Long
)

data class UserPreferences(
    val preferredLanguage: AppLanguage = AppLanguage.EN,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val autoTranslateKo: Boolean = true,
    val lastRefreshMillis: Long = 0L
)
