package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.data.NewsSource

// Light Google AI Studio palette
val StudioLightBackground = Color(0xFFF8F9FA)
val StudioLightSurface = Color(0xFFFFFFFF)
val StudioLightSurfaceVariant = Color(0xFFF1F3F4)
val StudioLightSurfaceHigh = Color(0xFFE8EAED)
val StudioLightOutline = Color(0xFFBDC1C6)
val StudioLightOutlineVariant = Color(0xFFDADCE0)
val StudioLightPrimary = Color(0xFF1A73E8)
val StudioLightOnPrimary = Color(0xFFFFFFFF)
val StudioLightPrimaryContainer = Color(0xFFE8F0FE)
val StudioLightOnPrimaryContainer = Color(0xFF174EA6)
val StudioLightSecondary = Color(0xFF3F51B5)
val StudioLightSecondaryContainer = Color(0xFFE8EAF6)
val StudioLightOnSecondaryContainer = Color(0xFF1A237E)
val StudioLightTertiary = Color(0xFF0D9488)
val StudioLightTertiaryContainer = Color(0xFFE0F2F1)
val StudioLightOnTertiaryContainer = Color(0xFF004D40)
val StudioLightOnSurface = Color(0xFF1F1F1F)
val StudioLightOnSurfaceVariant = Color(0xFF5F6368)
val StudioLightError = Color(0xFFC5221F)
val StudioLightErrorContainer = Color(0xFFFCE8E6)
val StudioLightOnErrorContainer = Color(0xFF8C1D18)
val StudioLightHnAccent = Color(0xFFD9480F)
val StudioLightHnContainer = Color(0xFFFFF4E6)
val StudioLightGitHubAccent = Color(0xFF6E40C9)
val StudioLightGitHubContainer = Color(0xFFF3EEFC)
val StudioLightOpenAiAccent = Color(0xFF18181B)
val StudioLightOpenAiContainer = Color(0xFFEEEEF0)

// Dark Google AI Studio palette
val StudioDarkBackground = Color(0xFF131314)
val StudioDarkSurface = Color(0xFF1E1F20)
val StudioDarkSurfaceLow = Color(0xFF18191A)
val StudioDarkSurfaceVariant = Color(0xFF282A2C)
val StudioDarkOutline = Color(0xFF5F6368)
val StudioDarkOutlineVariant = Color(0xFF3C4043)
val StudioDarkPrimary = Color(0xFF8AB4F8)
val StudioDarkOnPrimary = Color(0xFF041E49)
val StudioDarkPrimaryContainer = Color(0xFF1D3354)
val StudioDarkOnPrimaryContainer = Color(0xFFD2E3FC)
val StudioDarkSecondary = Color(0xFFA5B4FC)
val StudioDarkSecondaryContainer = Color(0xFF272E4F)
val StudioDarkOnSecondaryContainer = Color(0xFFE0E7FF)
val StudioDarkTertiary = Color(0xFF5EEAD4)
val StudioDarkTertiaryContainer = Color(0xFF113A36)
val StudioDarkOnTertiaryContainer = Color(0xFFCCFBF1)
val StudioDarkOnSurface = Color(0xFFE3E3E3)
val StudioDarkOnSurfaceVariant = Color(0xFF9AA0A6)
val StudioDarkError = Color(0xFFF28B82)
val StudioDarkErrorContainer = Color(0xFF5C1916)
val StudioDarkOnErrorContainer = Color(0xFFFAD2CF)
val StudioDarkHnAccent = Color(0xFFFFA94D)
val StudioDarkHnContainer = Color(0xFF3B2110)
val StudioDarkGitHubAccent = Color(0xFFC4B5FD)
val StudioDarkGitHubContainer = Color(0xFF2B2145)
val StudioDarkOpenAiAccent = Color(0xFFE4E4E7)
val StudioDarkOpenAiContainer = Color(0xFF2A2A2E)

data class SourceBadgeColors(
    val content: Color,
    val container: Color
)

@Composable
fun sourceBadgeColors(source: NewsSource, isDark: Boolean): SourceBadgeColors = when (source) {
    NewsSource.GOOGLE_AI -> if (isDark) {
        SourceBadgeColors(StudioDarkPrimary, StudioDarkPrimaryContainer)
    } else {
        SourceBadgeColors(StudioLightPrimary, StudioLightPrimaryContainer)
    }
    NewsSource.RESEARCH -> if (isDark) {
        SourceBadgeColors(StudioDarkSecondary, StudioDarkSecondaryContainer)
    } else {
        SourceBadgeColors(StudioLightSecondary, StudioLightSecondaryContainer)
    }
    NewsSource.DEEPMIND -> if (isDark) {
        SourceBadgeColors(StudioDarkTertiary, StudioDarkTertiaryContainer)
    } else {
        SourceBadgeColors(StudioLightTertiary, StudioLightTertiaryContainer)
    }
    NewsSource.HACKER_NEWS -> if (isDark) {
        SourceBadgeColors(StudioDarkHnAccent, StudioDarkHnContainer)
    } else {
        SourceBadgeColors(StudioLightHnAccent, StudioLightHnContainer)
    }
    NewsSource.GITHUB_TRENDING -> if (isDark) {
        SourceBadgeColors(StudioDarkGitHubAccent, StudioDarkGitHubContainer)
    } else {
        SourceBadgeColors(StudioLightGitHubAccent, StudioLightGitHubContainer)
    }
    NewsSource.OPENAI -> if (isDark) {
        SourceBadgeColors(StudioDarkOpenAiAccent, StudioDarkOpenAiContainer)
    } else {
        SourceBadgeColors(StudioLightOpenAiAccent, StudioLightOpenAiContainer)
    }
}
