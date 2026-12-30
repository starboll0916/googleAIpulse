package com.example.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.ArticleReaderScreen
import com.example.ui.screens.PulseFeedScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.screens.SettingsScreen
import kotlinx.coroutines.flow.collectLatest

const val ROUTE_FEED = "feed"
const val ROUTE_SAVED = "saved"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_READER = "reader/{articleId}"

private fun readerRoute(articleId: String): String = "reader/$articleId"

private data class TopDestination(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val label: (PulseStrings) -> String,
    val testTag: String
)

private val topDestinations = listOf(
    TopDestination(
        route = ROUTE_FEED,
        selectedIcon = Icons.Filled.Newspaper,
        unselectedIcon = Icons.Outlined.Newspaper,
        label = { it.navFeed },
        testTag = "nav_tab_feed"
    ),
    TopDestination(
        route = ROUTE_SAVED,
        selectedIcon = Icons.Filled.Bookmark,
        unselectedIcon = Icons.Outlined.BookmarkBorder,
        label = { it.navSaved },
        testTag = "nav_tab_saved"
    ),
    TopDestination(
        route = ROUTE_SETTINGS,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        label = { it.navSettings },
        testTag = "nav_tab_settings"
    )
)

@Composable
fun PulseApp(viewModel: NewsViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val briefStates by viewModel.briefStates.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showChrome = currentRoute in topDestinations.map { it.route }
    val strings = stringsFor(uiState.language)
    val colorScheme = MaterialTheme.colorScheme

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showChrome && !useNavRail) {
                    HorizontalDivider(color = colorScheme.outlineVariant)
                    NavigationBar(
                        containerColor = colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label(strings)
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label(strings),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showChrome && useNavRail) {
                    NavigationRail(
                        containerColor = colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label(strings)
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label(strings),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                    VerticalDivider(color = colorScheme.outlineVariant)
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_FEED,
                        enterTransition = { fadeIn() },
                        exitTransition = { fadeOut() }
                    ) {
                        composable(ROUTE_FEED) {
                            PulseFeedScreen(
                                uiState = uiState,
                                onSelectLanguage = viewModel::setLanguage,
                                onSelectTab = viewModel::selectTab,
                                onSearchActiveChange = viewModel::setSearchActive,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onRefresh = { viewModel.refreshFeeds(isInitial = false) },
                                onRetryTranslation = viewModel::retryTranslation,
                                onArticleClick = { article ->
                                    viewModel.markArticleRead(article.id)
                                    navController.navigate(readerRoute(article.id))
                                },
                                onToggleBookmark = viewModel::toggleBookmark
                            )
                        }

                        composable(ROUTE_SAVED) {
                            SavedScreen(
                                uiState = uiState,
                                onSelectLanguage = viewModel::setLanguage,
                                onArticleClick = { article ->
                                    viewModel.markArticleRead(article.id)
                                    navController.navigate(readerRoute(article.id))
                                },
                                onToggleBookmark = viewModel::toggleBookmark
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(
                                uiState = uiState,
                                onSelectThemeMode = viewModel::setThemeMode,
                                onSelectLanguage = viewModel::setLanguage,
                                onAutoTranslateChange = viewModel::setAutoTranslateKo,
                                onRefreshFeeds = { viewModel.refreshFeeds(isInitial = false) },
                                onClearTranslations = viewModel::clearTranslationCache,
                                onClearUnsavedArticles = viewModel::clearUnsavedArticles
                            )
                        }

                        composable(
                            route = ROUTE_READER,
                            arguments = listOf(navArgument("articleId") { type = NavType.StringType })
                        ) { entry ->
                            val articleId = entry.arguments?.getString("articleId").orEmpty()
                            val article by viewModel.observeArticle(articleId)
                                .collectAsStateWithLifecycle(
                                    initialValue = uiState.allArticles.firstOrNull { it.id == articleId }
                                        ?: uiState.bookmarkedArticles.firstOrNull { it.id == articleId }
                                )

                            val activeBriefState = article?.let { current ->
                                val live = briefStates["${current.id}_${uiState.language.code}"]
                                val cached = current.displayBrief(uiState.language)
                                when {
                                    live is BriefUiState.Loading || live is BriefUiState.Error -> live
                                    cached != null -> BriefUiState.Ready(cached)
                                    else -> live ?: BriefUiState.Idle
                                }
                            } ?: BriefUiState.Idle

                            ArticleReaderScreen(
                                article = article,
                                language = uiState.language,
                                briefState = activeBriefState,
                                isTranslatingArticle = uiState.translatingArticleIds.contains(articleId),
                                onBack = { navController.popBackStack() },
                                onSelectLanguage = viewModel::setLanguage,
                                onToggleBookmark = viewModel::toggleBookmark,
                                onTranslateNow = viewModel::translateSingleArticle,
                                onGenerateBrief = viewModel::generateStudioBrief
                            )
                        }
                    }
                }
            }
        }
    }
}
