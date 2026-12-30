package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.Article
import com.example.data.NewsRepository
import com.example.data.NewsSource
import com.example.data.SourceFilterTab
import com.example.data.StudioBrief
import com.example.data.ThemeMode
import com.example.data.UserPreferences
import com.example.data.ai.GeminiTranslationService
import com.example.data.local.PreferencesRepository
import com.example.data.local.PulseDatabase
import com.example.data.remote.RssFeedService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "NewsViewModel"

sealed interface BriefUiState {
    data object Idle : BriefUiState
    data class Loading(val progressChars: Int = 0) : BriefUiState
    data class Ready(val brief: StudioBrief) : BriefUiState
    data class Error(val message: String) : BriefUiState
}

data class PulseUiState(
    val preferences: UserPreferences = UserPreferences(),
    val allArticles: List<Article> = emptyList(),
    val bookmarkedArticles: List<Article> = emptyList(),
    val selectedTab: SourceFilterTab? = null,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isTranslating: Boolean = false,
    val translatingArticleIds: Set<String> = emptySet(),
    val failedSources: List<NewsSource> = emptyList(),
    val feedErrorMessage: String? = null,
    val translationErrorMessage: String? = null,
    val totalCachedCount: Int = 0,
    val translatedCachedCount: Int = 0
) {
    val language: AppLanguage get() = preferences.preferredLanguage
    val themeMode: ThemeMode get() = preferences.themeMode

    val filteredArticles: List<Article>
        get() {
            val q = searchQuery.trim().lowercase()
            return allArticles.filter { article ->
                val matchesTab = selectedTab == null || selectedTab.matches(article.source)
                if (!matchesTab) return@filter false
                if (q.isEmpty()) return@filter true
                article.titleEn.lowercase().contains(q) ||
                    article.summaryEn.lowercase().contains(q) ||
                    article.titleKo.orEmpty().lowercase().contains(q) ||
                    article.summaryKo.orEmpty().lowercase().contains(q) ||
                    article.author.lowercase().contains(q) ||
                    article.categories.any { it.lowercase().contains(q) }
            }
        }
}

class NewsViewModel(application: Application) : AndroidViewModel(application) {

    private val database = PulseDatabase.getInstance(application)
    private val repository = NewsRepository(
        dao = database.articleDao(),
        rssService = RssFeedService(),
        translationService = GeminiTranslationService(),
        preferencesRepository = PreferencesRepository(application)
    )

    private val _selectedTab = MutableStateFlow<SourceFilterTab?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _isSearchActive = MutableStateFlow(false)
    private val _isInitialLoading = MutableStateFlow(true)
    private val _isRefreshing = MutableStateFlow(false)
    private val _isTranslating = MutableStateFlow(false)
    private val _translatingIds = MutableStateFlow<Set<String>>(emptySet())
    private val _failedSources = MutableStateFlow<List<NewsSource>>(emptyList())
    private val _feedError = MutableStateFlow<String?>(null)
    private val _translationError = MutableStateFlow<String?>(null)

    private val _briefStates = MutableStateFlow<Map<String, BriefUiState>>(emptyMap())
    val briefStates: StateFlow<Map<String, BriefUiState>> = _briefStates

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    private var translationJob: Job? = null

    private data class FilterMeta(
        val tab: SourceFilterTab?,
        val query: String,
        val searchActive: Boolean
    )

    private data class SyncMeta(
        val initialLoading: Boolean,
        val refreshing: Boolean,
        val translating: Boolean,
        val translatingIds: Set<String>,
        val failedSources: List<NewsSource>,
        val feedError: String?,
        val translationError: String?
    )

    private val filterFlow = combine(
        _selectedTab,
        _searchQuery,
        _isSearchActive
    ) { tab, query, active -> FilterMeta(tab, query, active) }

    private val syncFlow = combine(
        _isInitialLoading,
        _isRefreshing,
        _isTranslating,
        _translatingIds,
        combine(_failedSources, _feedError, _translationError) { failed, feedErr, trErr ->
            Triple(failed, feedErr, trErr)
        }
    ) { initLoad, refreshing, translating, ids, errors ->
        SyncMeta(
            initialLoading = initLoad,
            refreshing = refreshing,
            translating = translating,
            translatingIds = ids,
            failedSources = errors.first,
            feedError = errors.second,
            translationError = errors.third
        )
    }

    val uiState: StateFlow<PulseUiState> = combine(
        repository.preferencesFlow,
        repository.articlesFlow,
        repository.bookmarkedFlow,
        filterFlow,
        syncFlow
    ) { prefs, all, saved, filter, sync ->
        PulseUiState(
            preferences = prefs,
            allArticles = all,
            bookmarkedArticles = saved,
            selectedTab = filter.tab,
            searchQuery = filter.query,
            isSearchActive = filter.searchActive,
            isInitialLoading = sync.initialLoading && all.isEmpty(),
            isRefreshing = sync.refreshing,
            isTranslating = sync.translating,
            translatingArticleIds = sync.translatingIds,
            failedSources = sync.failedSources,
            feedErrorMessage = sync.feedError,
            translationErrorMessage = sync.translationError,
            totalCachedCount = all.size,
            translatedCachedCount = all.count { it.hasKoreanTranslation }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PulseUiState()
    )

    init {
        refreshFeeds(isInitial = true)
    }

    fun observeArticle(id: String): Flow<Article?> = repository.observeArticle(id)

    fun refreshFeeds(isInitial: Boolean = false) {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            if (isInitial) _isInitialLoading.value = true
            _isRefreshing.value = true
            _feedError.value = null
            try {
                val result = repository.refreshFromFeeds()
                _failedSources.value = result.failedSources
                if (result.articles.isEmpty()) {
                    _feedError.value = "Could not load articles from configured news feeds."
                } else {
                    val state = uiState.value
                    if (state.language == AppLanguage.KO && state.preferences.autoTranslateKo) {
                        translateVisibleUntranslated(result.articles.take(12))
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Feed refresh failed", e)
                _feedError.value = e.localizedMessage ?: "Network error while fetching RSS feeds."
            } finally {
                _isInitialLoading.value = false
                _isRefreshing.value = false
            }
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.setLanguage(language)
            _translationError.value = null
            if (language == AppLanguage.KO && uiState.value.preferences.autoTranslateKo) {
                translateVisibleUntranslated(uiState.value.filteredArticles.take(12))
            }
        }
    }

    fun toggleLanguage() {
        val next = if (uiState.value.language == AppLanguage.EN) AppLanguage.KO else AppLanguage.EN
        setLanguage(next)
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun setAutoTranslateKo(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoTranslateKo(enabled)
            if (enabled && uiState.value.language == AppLanguage.KO) {
                translateVisibleUntranslated(uiState.value.filteredArticles.take(12))
            }
        }
    }

    fun selectTab(tab: SourceFilterTab?) {
        _selectedTab.value = tab
        val state = uiState.value
        if (state.language == AppLanguage.KO && state.preferences.autoTranslateKo) {
            val filtered = state.allArticles.filter { tab == null || tab.matches(it.source) }
            translateVisibleUntranslated(filtered.take(12))
        }
    }

    fun setSearchActive(active: Boolean) {
        _isSearchActive.value = active
        if (!active) _searchQuery.value = ""
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun retryTranslation() {
        _translationError.value = null
        translateVisibleUntranslated(uiState.value.filteredArticles.take(12), force = true)
    }

    fun translateSingleArticle(article: Article) {
        if (article.hasKoreanTranslation) return
        translateVisibleUntranslated(listOf(article), force = true)
    }

    private fun translateVisibleUntranslated(candidates: List<Article>, force: Boolean = false) {
        val pending = candidates.filter { !it.hasKoreanTranslation }
        if (pending.isEmpty()) return
        if (!force && _isTranslating.value) return

        translationJob?.cancel()
        translationJob = viewModelScope.launch {
            _isTranslating.value = true
            _translationError.value = null
            _translatingIds.value = _translatingIds.value + pending.map { it.id }
            try {
                repository.translateArticlesToKorean(pending)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Translation timed out", e)
                _translationError.value = "Gemini translation timed out. Please retry."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Translation failed", e)
                _translationError.value = e.localizedMessage ?: "Translation failed."
            } finally {
                _translatingIds.value = _translatingIds.value - pending.map { it.id }.toSet()
                _isTranslating.value = false
            }
        }
    }

    private fun briefKey(articleId: String, language: AppLanguage): String = "${articleId}_${language.code}"

    fun briefStateFor(article: Article, language: AppLanguage): BriefUiState {
        val cached = article.displayBrief(language)
        val live = _briefStates.value[briefKey(article.id, language)]
        return when {
            live is BriefUiState.Loading || live is BriefUiState.Error -> live
            cached != null -> BriefUiState.Ready(cached)
            else -> live ?: BriefUiState.Idle
        }
    }

    fun generateStudioBrief(article: Article, language: AppLanguage) {
        val key = briefKey(article.id, language)
        viewModelScope.launch {
            _briefStates.value = _briefStates.value + (key to BriefUiState.Loading(0))
            try {
                val brief = repository.generateAndSaveBrief(
                    article = article,
                    language = language,
                    onStreamingProgress = { chars ->
                        _briefStates.value = _briefStates.value + (key to BriefUiState.Loading(chars))
                    }
                )
                _briefStates.value = _briefStates.value + (key to BriefUiState.Ready(brief))
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Studio brief timed out", e)
                _briefStates.value = _briefStates.value + (
                    key to BriefUiState.Error("Gemini brief generation timed out. Please try again.")
                    )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Studio brief failed", e)
                _briefStates.value = _briefStates.value + (
                    key to BriefUiState.Error(e.localizedMessage ?: "Failed to generate Studio Brief.")
                    )
            }
        }
    }

    fun toggleBookmark(article: Article) {
        viewModelScope.launch {
            repository.toggleBookmark(article.id, article.isBookmarked)
            val strings = stringsFor(uiState.value.language)
            val msg = if (!article.isBookmarked) strings.readerBookmarkAdded else strings.readerBookmarkRemoved
            _events.emit(msg)
        }
    }

    fun markArticleRead(articleId: String) {
        viewModelScope.launch {
            repository.markRead(articleId)
        }
    }

    fun clearTranslationCache() {
        viewModelScope.launch {
            repository.clearTranslationCache()
            _briefStates.value = emptyMap()
            _translationError.value = null
            _events.emit(stringsFor(uiState.value.language).settingsTranslationsCleared)
        }
    }

    fun clearUnsavedArticles() {
        viewModelScope.launch {
            repository.clearArticleCacheKeepSaved()
            _events.emit(stringsFor(uiState.value.language).settingsArticlesCleared)
        }
    }
}
