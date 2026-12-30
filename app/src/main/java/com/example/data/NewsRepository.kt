package com.example.data

import com.example.data.ai.GeminiTranslationService
import com.example.data.local.ArticleDao
import com.example.data.local.ArticleEntity
import com.example.data.local.PreferencesRepository
import com.example.data.remote.RssFeedService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class NewsRepository(
    private val dao: ArticleDao,
    private val rssService: RssFeedService,
    private val translationService: GeminiTranslationService,
    private val preferencesRepository: PreferencesRepository
) {
    val articlesFlow: Flow<List<Article>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    val bookmarkedFlow: Flow<List<Article>> =
        dao.observeBookmarked().map { entities -> entities.map { it.toDomain() } }

    val preferencesFlow: Flow<UserPreferences> = preferencesRepository.preferencesFlow

    val totalCountFlow: Flow<Int> = dao.observeTotalCount()

    val translatedCountFlow: Flow<Int> = dao.observeTranslatedCount()

    fun observeArticle(id: String): Flow<Article?> =
        dao.observeById(id).map { it?.toDomain() }

    suspend fun refreshFromFeeds(): FeedFetchResult {
        val result = rssService.fetchAllFeeds()
        if (result.articles.isNotEmpty()) {
            val existingById = dao.getByIds(result.articles.map { it.id })
                .associateBy { it.id }

            val merged = result.articles.map { fresh ->
                val existing = existingById[fresh.id]
                if (existing != null) {
                    ArticleEntity.fromDomain(fresh).copy(
                        titleKo = existing.titleKo,
                        summaryKo = existing.summaryKo,
                        briefEnJson = existing.briefEnJson,
                        briefKoJson = existing.briefKoJson,
                        isBookmarked = existing.isBookmarked,
                        isRead = existing.isRead,
                        translatedAtMillis = existing.translatedAtMillis
                    )
                } else {
                    ArticleEntity.fromDomain(fresh)
                }
            }
            dao.upsertAll(merged)
            preferencesRepository.setLastRefreshMillis(result.fetchedAtMillis)
        }
        return result
    }

    suspend fun translateArticlesToKorean(articles: List<Article>): Int {
        val untranslated = articles.filter { !it.hasKoreanTranslation }
        if (untranslated.isEmpty()) return 0

        val now = System.currentTimeMillis()
        var translatedTotal = 0
        untranslated.chunked(6).forEach { batch ->
            val translations = translationService.translateBatch(batch)
            translations.forEach { t ->
                dao.updateTranslation(
                    id = t.id,
                    titleKo = t.titleKo,
                    summaryKo = t.summaryKo,
                    timestamp = now
                )
                translatedTotal++
            }
        }
        return translatedTotal
    }

    suspend fun generateAndSaveBrief(
        article: Article,
        language: AppLanguage,
        onStreamingProgress: (Int) -> Unit = {}
    ): StudioBrief {
        val brief = translationService.generateStudioBrief(
            article = article,
            language = language,
            onStreamingProgress = onStreamingProgress
        )
        val json = brief.toJsonString()
        when (language) {
            AppLanguage.EN -> dao.updateBriefEn(article.id, json)
            AppLanguage.KO -> dao.updateBriefKo(article.id, json)
        }
        return brief
    }

    suspend fun toggleBookmark(articleId: String, currentBookmarked: Boolean) {
        dao.setBookmarked(articleId, !currentBookmarked)
    }

    suspend fun markRead(articleId: String) {
        dao.markRead(articleId)
    }

    suspend fun setLanguage(language: AppLanguage) {
        preferencesRepository.setLanguage(language)
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        preferencesRepository.setThemeMode(mode)
    }

    suspend fun setAutoTranslateKo(enabled: Boolean) {
        preferencesRepository.setAutoTranslateKo(enabled)
    }

    suspend fun clearTranslationCache() {
        dao.clearAiCaches()
    }

    suspend fun clearArticleCacheKeepSaved() {
        dao.clearUnbookmarkedArticles()
    }
}
