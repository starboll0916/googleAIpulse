package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.AppLanguage
import com.example.data.Article
import com.example.data.NewsSource
import com.example.ui.PulseStrings
import com.example.ui.formatRelativeTimestamp
import com.example.ui.theme.LocalIsStudioDark
import com.example.ui.theme.sourceBadgeColors

fun fallbackDrawableFor(source: NewsSource): Int = when (source) {
    NewsSource.GOOGLE_AI -> R.drawable.img_fallback_ai
    NewsSource.RESEARCH -> R.drawable.img_fallback_research
    NewsSource.DEEPMIND -> R.drawable.img_fallback_deepmind
    NewsSource.HACKER_NEWS,
    NewsSource.GITHUB_TRENDING,
    NewsSource.OPENAI -> R.drawable.img_fallback_ai
}

@Composable
fun LanguageTogglePill(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(999.dp)),
        shape = RoundedCornerShape(999.dp),
        color = colorScheme.surfaceVariant.copy(alpha = 0.7f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppLanguage.entries.forEach { lang ->
                val isSelected = lang == selectedLanguage
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) colorScheme.primary else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "lang_pill_bg"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "lang_pill_fg"
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .background(bgColor)
                        .clickable(
                            role = Role.Tab,
                            onClick = { if (!isSelected) onSelectLanguage(lang) }
                        )
                        .testTag("lang_toggle_${lang.code.lowercase()}")
                        .semantics {
                            contentDescription = if (lang == AppLanguage.EN) {
                                "Switch to English"
                            } else {
                                "한국어로 전환"
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = lang.code,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = contentColor
                    )
                }
            }
        }
    }
}

@Composable
fun SourceBadge(
    source: NewsSource,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsStudioDark.current
    val badgeColors = sourceBadgeColors(source, isDark)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = badgeColors.container
    ) {
        Text(
            text = if (language == AppLanguage.KO) source.labelKo else source.shortBadge,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = badgeColors.content,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ArticleThumbnail(
    article: Article,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    if (article.imageUrl.isNullOrBlank()) {
        when (article.source) {
            NewsSource.HACKER_NEWS -> {
                HackerNewsFallbackArtwork(modifier = modifier)
                return
            }
            NewsSource.GITHUB_TRENDING -> {
                GitHubFallbackArtwork(modifier = modifier)
                return
            }
            NewsSource.OPENAI -> {
                OpenAiFallbackArtwork(modifier = modifier)
                return
            }
            else -> Unit
        }
    }

    val fallbackRes = fallbackDrawableFor(article.source)
    val context = LocalContext.current
    val inspectionPainter = if (LocalInspectionMode.current) {
        painterResource(fallbackRes)
    } else null

    val model: Any = if (!article.imageUrl.isNullOrBlank()) {
        ImageRequest.Builder(context)
            .data(article.imageUrl)
            .crossfade(true)
            .error(fallbackRes)
            .fallback(fallbackRes)
            .build()
    } else {
        ImageRequest.Builder(context)
            .data(fallbackRes)
            .crossfade(true)
            .build()
    }

    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        placeholder = inspectionPainter ?: painterResource(fallbackRes),
        error = painterResource(fallbackRes),
        fallback = painterResource(fallbackRes),
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
private fun HackerNewsFallbackArtwork(modifier: Modifier = Modifier) {
    val isDark = LocalIsStudioDark.current
    val badgeColors = sourceBadgeColors(NewsSource.HACKER_NEWS, isDark)
    val startColor = if (isDark) Color(0xFF2B180C) else Color(0xFFFFF4E6)
    val endColor = if (isDark) Color(0xFF1A1512) else Color(0xFFFFE8CC)
    val gridColor = badgeColors.content.copy(alpha = if (isDark) 0.14f else 0.12f)

    Box(
        modifier = modifier.background(
            Brush.linearGradient(colors = listOf(startColor, endColor))
        ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 18.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(
                    color = gridColor,
                    start = androidx.compose.ui.geometry.Offset(x, 0f),
                    end = androidx.compose.ui.geometry.Offset(x, size.height),
                    strokeWidth = 1f
                )
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(
                    color = gridColor,
                    start = androidx.compose.ui.geometry.Offset(0f, y),
                    end = androidx.compose.ui.geometry.Offset(size.width, y),
                    strokeWidth = 1f
                )
                y += step
            }
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = badgeColors.content,
            shadowElevation = 0.dp
        ) {
            Text(
                text = "Y",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = if (isDark) Color(0xFF1E1108) else Color.White,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun GitHubFallbackArtwork(modifier: Modifier = Modifier) {
    val isDark = LocalIsStudioDark.current
    val badgeColors = sourceBadgeColors(NewsSource.GITHUB_TRENDING, isDark)
    val startColor = if (isDark) Color(0xFF1D1730) else Color(0xFFF5F1FD)
    val endColor = if (isDark) Color(0xFF14151C) else Color(0xFFEBE4FA)
    val gridColor = badgeColors.content.copy(alpha = if (isDark) 0.14f else 0.12f)

    Box(
        modifier = modifier.background(
            Brush.linearGradient(colors = listOf(startColor, endColor))
        ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 18.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(
                    color = gridColor,
                    start = androidx.compose.ui.geometry.Offset(x, 0f),
                    end = androidx.compose.ui.geometry.Offset(x, size.height),
                    strokeWidth = 1f
                )
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(
                    color = gridColor,
                    start = androidx.compose.ui.geometry.Offset(0f, y),
                    end = androidx.compose.ui.geometry.Offset(size.width, y),
                    strokeWidth = 1f
                )
                y += step
            }
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = badgeColors.content,
            shadowElevation = 0.dp
        ) {
            Text(
                text = "</>",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isDark) Color(0xFF1A132B) else Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun OpenAiFallbackArtwork(modifier: Modifier = Modifier) {
    val isDark = LocalIsStudioDark.current
    val badgeColors = sourceBadgeColors(NewsSource.OPENAI, isDark)
    val startColor = if (isDark) Color(0xFF202124) else Color(0xFFF6F6F7)
    val endColor = if (isDark) Color(0xFF141517) else Color(0xFFE7E7EA)
    val ringColor = badgeColors.content.copy(alpha = if (isDark) 0.16f else 0.12f)

    Box(
        modifier = modifier.background(
            Brush.linearGradient(colors = listOf(startColor, endColor))
        ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.28f
            for (i in 1..3) {
                drawCircle(
                    color = ringColor,
                    radius = baseRadius * i * 0.65f,
                    center = center,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = badgeColors.content,
            shadowElevation = 0.dp
        ) {
            Text(
                text = "O",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = if (isDark) Color(0xFF141517) else Color.White,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun LeadStoryCard(
    article: Article,
    language: AppLanguage,
    strings: PulseStrings,
    isTranslating: Boolean,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lead_story_card")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            ) {
                ArticleThumbnail(
                    article = article,
                    contentDescription = article.displayTitle(language),
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.08f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.45f)
                                )
                            )
                        )
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    shape = RoundedCornerShape(999.dp),
                    color = colorScheme.surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(colorScheme.primary)
                        )
                        Text(
                            text = strings.leadStoryBadge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.onSurface
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SourceBadge(source = article.source, language = language)
                    Text(
                        text = formatRelativeTimestamp(article.publishedAtMillis, language),
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    TranslationStatusIndicator(
                        language = language,
                        hasTranslation = article.hasKoreanTranslation,
                        isTranslating = isTranslating,
                        strings = strings
                    )
                }

                AnimatedContent(
                    targetState = article.displayTitle(language),
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "lead_title"
                ) { title ->
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                AnimatedContent(
                    targetState = article.displaySummary(language),
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "lead_summary"
                ) { summary ->
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${article.author} · ${article.estimatedReadMinutes} ${strings.readerMinutesSuffix}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier.testTag("bookmark_lead_button")
                    ) {
                        Icon(
                            imageVector = if (article.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (article.isBookmarked) "Remove bookmark" else "Bookmark story",
                            tint = if (article.isBookmarked) colorScheme.primary else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FeedArticleCard(
    article: Article,
    language: AppLanguage,
    strings: PulseStrings,
    isTranslating: Boolean,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("article_card_${article.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SourceBadge(source = article.source, language = language)
                        Text(
                            text = formatRelativeTimestamp(article.publishedAtMillis, language),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }

                    AnimatedContent(
                        targetState = article.displayTitle(language),
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "card_title"
                    ) { title ->
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (article.isRead) {
                                colorScheme.onSurface.copy(alpha = 0.72f)
                            } else {
                                colorScheme.onSurface
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    AnimatedContent(
                        targetState = article.displaySummary(language),
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "card_summary"
                    ) { summary ->
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                ArticleThumbnail(
                    article = article,
                    contentDescription = null,
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TranslationStatusIndicator(
                    language = language,
                    hasTranslation = article.hasKoreanTranslation,
                    isTranslating = isTranslating,
                    strings = strings
                )
                if (language == AppLanguage.KO && (isTranslating || article.hasKoreanTranslation)) {
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = "${article.estimatedReadMinutes} ${strings.readerMinutesSuffix}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.testTag("bookmark_button_${article.id}")
                ) {
                    Icon(
                        imageVector = if (article.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (article.isBookmarked) "Remove bookmark" else "Bookmark story",
                        tint = if (article.isBookmarked) colorScheme.primary else colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TranslationStatusIndicator(
    language: AppLanguage,
    hasTranslation: Boolean,
    isTranslating: Boolean,
    strings: PulseStrings
) {
    if (language != AppLanguage.KO) return
    val colorScheme = MaterialTheme.colorScheme
    when {
        isTranslating -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(11.dp),
                    strokeWidth = 1.5.dp,
                    color = colorScheme.primary
                )
                Text(
                    text = strings.translatingBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.primary
                )
            }
        }
        hasTranslation -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = colorScheme.tertiary,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = strings.translatedBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.tertiary
                )
            }
        }
    }
}

@Composable
fun StudioStatusBanner(
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.AutoAwesome,
    isError: Boolean = false,
    isLoading: Boolean = false,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    val bg = if (isError) colorScheme.errorContainer else colorScheme.primaryContainer.copy(alpha = 0.65f)
    val fg = if (isError) colorScheme.onErrorContainer else colorScheme.onPrimaryContainer
    val borderColor = if (isError) colorScheme.error.copy(alpha = 0.35f) else colorScheme.primary.copy(alpha = 0.25f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = fg
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = fg,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (actionLabel != null && onAction != null) {
                TextButton(onClick = onAction) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = fg
                    )
                }
            }
        }
    }
}

@Composable
fun FeedSkeletonList(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "skeleton_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_alpha"
    )
    val colorScheme = MaterialTheme.colorScheme
    val barColor = colorScheme.surfaceVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .alpha(pulse),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = colorScheme.surface,
            border = BorderStroke(1.dp, colorScheme.outlineVariant)
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(barColor)
                )
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(84.dp)
                            .height(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(barColor)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(barColor)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(16.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(barColor)
                    )
                }
            }
        }

        repeat(3) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = colorScheme.surface,
                border = BorderStroke(1.dp, colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(72.dp)
                                .height(14.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(barColor)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(18.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(barColor)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .height(14.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(barColor)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(barColor)
                    )
                }
            }
        }
    }
}
