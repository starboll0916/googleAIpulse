package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.Article
import com.example.data.SourceFilterTab
import com.example.ui.PulseUiState
import com.example.ui.components.FeedArticleCard
import com.example.ui.components.FeedSkeletonList
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.LeadStoryCard
import com.example.ui.components.StudioStatusBanner
import com.example.ui.stringsFor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PulseFeedScreen(
    uiState: PulseUiState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTab: (SourceFilterTab?) -> Unit,
    onSearchActiveChange: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onRetryTranslation: () -> Unit,
    onArticleClick: (Article) -> Unit,
    onToggleBookmark: (Article) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = stringsFor(uiState.language)
    val colorScheme = MaterialTheme.colorScheme
    val articles = uiState.filteredArticles

    Column(
        modifier = modifier
            .widthIn(max = 800.dp)
            .fillMaxSize()
    ) {
        // Bilingual Studio Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.appTitlePrimary,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = strings.appTitleSubtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            LanguageTogglePill(
                selectedLanguage = uiState.language,
                onSelectLanguage = onSelectLanguage
            )

            IconButton(
                onClick = { onSearchActiveChange(!uiState.isSearchActive) },
                modifier = Modifier.testTag("search_toggle_button")
            ) {
                Icon(
                    imageVector = if (uiState.isSearchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = if (uiState.isSearchActive) strings.searchClear else "Search",
                    tint = colorScheme.onSurfaceVariant
                )
            }
        }

        // Expandable Inline Search Bar
        AnimatedVisibility(
            visible = uiState.isSearchActive,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = strings.searchPlaceholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.searchClear,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colorScheme.surface,
                    unfocusedContainerColor = colorScheme.surface,
                    focusedBorderColor = colorScheme.primary,
                    unfocusedBorderColor = colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("feed_search_input")
            )
        }

        // Source Filter Chips Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SourceFilterChip(
                label = strings.filterAll,
                selected = uiState.selectedTab == null,
                onClick = { onSelectTab(null) },
                testTag = "filter_chip_all"
            )
            SourceFilterTab.entries.forEach { tab ->
                SourceFilterChip(
                    label = tab.label(uiState.language),
                    selected = uiState.selectedTab == tab,
                    onClick = {
                        onSelectTab(if (uiState.selectedTab == tab) null else tab)
                    },
                    testTag = "filter_chip_${tab.id}"
                )
            }
        }

        // Pull-to-refresh Feed Body
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing && !uiState.isInitialLoading,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                uiState.isInitialLoading -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item { FeedSkeletonList() }
                    }
                }

                uiState.allArticles.isEmpty() && uiState.feedErrorMessage != null -> {
                    EmptyOrErrorPanel(
                        icon = Icons.Rounded.CloudOff,
                        title = strings.feedErrorTitle,
                        body = uiState.feedErrorMessage,
                        actionLabel = strings.retry,
                        onAction = onRefresh,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                uiState.allArticles.isEmpty() -> {
                    EmptyOrErrorPanel(
                        icon = Icons.Rounded.Refresh,
                        title = strings.feedEmptyTitle,
                        body = strings.feedEmptyBody,
                        actionLabel = strings.refresh,
                        onAction = onRefresh,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                articles.isEmpty() -> {
                    EmptyOrErrorPanel(
                        icon = Icons.Rounded.Search,
                        title = strings.searchNoResultsTitle,
                        body = strings.searchNoResultsBody,
                        actionLabel = strings.searchClear,
                        onAction = {
                            onSearchQueryChange("")
                            onSelectTab(null)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 6.dp,
                            bottom = 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("pulse_feed_list")
                    ) {
                        if (uiState.isTranslating) {
                            item(key = "translating_banner") {
                                StudioStatusBanner(
                                    message = strings.translatingFeedBanner,
                                    isLoading = true
                                )
                            }
                        }

                        val translationError = uiState.translationErrorMessage
                        if (translationError != null && uiState.language == AppLanguage.KO) {
                            item(key = "translation_error_banner") {
                                StudioStatusBanner(
                                    message = "${strings.translationErrorPrefix}$translationError",
                                    icon = Icons.Rounded.WarningAmber,
                                    isError = true,
                                    actionLabel = strings.retry,
                                    onAction = onRetryTranslation
                                )
                            }
                        }

                        if (uiState.failedSources.isNotEmpty()) {
                            item(key = "partial_feed_banner") {
                                val names = uiState.failedSources.joinToString(", ") {
                                    it.label(uiState.language)
                                }
                                StudioStatusBanner(
                                    message = "${strings.offlinePartialBanner}$names",
                                    icon = Icons.Rounded.CloudOff,
                                    isError = false,
                                    actionLabel = strings.retry,
                                    onAction = onRefresh
                                )
                            }
                        }

                        itemsIndexed(
                            items = articles,
                            key = { _, item -> item.id }
                        ) { index, article ->
                            val isCardTranslating = uiState.translatingArticleIds.contains(article.id)
                            if (index == 0 && uiState.searchQuery.isBlank()) {
                                LeadStoryCard(
                                    article = article,
                                    language = uiState.language,
                                    strings = strings,
                                    isTranslating = isCardTranslating,
                                    onClick = { onArticleClick(article) },
                                    onToggleBookmark = { onToggleBookmark(article) }
                                )
                            } else {
                                FeedArticleCard(
                                    article = article,
                                    language = uiState.language,
                                    strings = strings,
                                    isTranslating = isCardTranslating,
                                    onClick = { onArticleClick(article) },
                                    onToggleBookmark = { onToggleBookmark(article) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colorScheme = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1
            )
        },
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) colorScheme.primary.copy(alpha = 0.45f) else colorScheme.outlineVariant
        ),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = colorScheme.surface,
            labelColor = colorScheme.onSurfaceVariant,
            selectedContainerColor = colorScheme.primaryContainer,
            selectedLabelColor = colorScheme.onPrimaryContainer
        ),
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
private fun EmptyOrErrorPanel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier.padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colorScheme.surfaceVariant,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("feed_empty_action_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(text = actionLabel)
            }
        }
    }
}
