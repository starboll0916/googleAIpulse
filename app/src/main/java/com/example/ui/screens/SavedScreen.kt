package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppLanguage
import com.example.data.Article
import com.example.ui.PulseUiState
import com.example.ui.components.FeedArticleCard
import com.example.ui.components.LanguageTogglePill
import com.example.ui.stringsFor

@Composable
fun SavedScreen(
    uiState: PulseUiState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onArticleClick: (Article) -> Unit,
    onToggleBookmark: (Article) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = stringsFor(uiState.language)
    val colorScheme = MaterialTheme.colorScheme
    val saved = uiState.bookmarkedArticles

    Column(
        modifier = modifier
            .widthIn(max = 800.dp)
            .fillMaxSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.savedTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface
                )
                Text(
                    text = if (uiState.language == AppLanguage.KO) {
                        "${saved.size}개 저장됨"
                    } else {
                        "${saved.size} saved offline"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant
                )
            }

            LanguageTogglePill(
                selectedLanguage = uiState.language,
                onSelectLanguage = onSelectLanguage
            )
        }

        if (saved.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp)
                    .testTag("saved_empty_state"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val previewPainter = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_empty_saved)
                    } else null

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = colorScheme.surface
                    ) {
                        AsyncImage(
                            model = R.drawable.img_empty_saved,
                            contentDescription = strings.savedEmptyTitle,
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(160.dp)
                                .clip(RoundedCornerShape(24.dp))
                        )
                    }
                    Text(
                        text = strings.savedEmptyTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.savedEmptyBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("saved_articles_list")
            ) {
                items(items = saved, key = { it.id }) { article ->
                    FeedArticleCard(
                        article = article,
                        language = uiState.language,
                        strings = strings,
                        isTranslating = uiState.translatingArticleIds.contains(article.id),
                        onClick = { onArticleClick(article) },
                        onToggleBookmark = { onToggleBookmark(article) }
                    )
                }
            }
        }
    }
}
