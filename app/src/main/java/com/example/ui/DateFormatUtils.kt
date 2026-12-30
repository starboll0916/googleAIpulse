package com.example.ui

import com.example.data.AppLanguage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatRelativeTimestamp(timestampMillis: Long, language: AppLanguage): String {
    if (timestampMillis <= 0L) return if (language == AppLanguage.KO) "방금" else "Just now"
    val diffMs = (System.currentTimeMillis() - timestampMillis).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    val hours = minutes / 60L
    val days = hours / 24L

    return when {
        minutes < 2L -> if (language == AppLanguage.KO) "방금 전" else "Just now"
        minutes < 60L -> if (language == AppLanguage.KO) "${minutes}분 전" else "${minutes}m ago"
        hours < 24L -> if (language == AppLanguage.KO) "${hours}시간 전" else "${hours}h ago"
        days < 7L -> if (language == AppLanguage.KO) "${days}일 전" else "${days}d ago"
        else -> {
            val locale = if (language == AppLanguage.KO) Locale.KOREAN else Locale.US
            val pattern = if (language == AppLanguage.KO) "yyyy.MM.dd" else "MMM d, yyyy"
            SimpleDateFormat(pattern, locale).format(Date(timestampMillis))
        }
    }
}

fun formatExactDate(timestampMillis: Long, language: AppLanguage): String {
    val locale = if (language == AppLanguage.KO) Locale.KOREAN else Locale.US
    val pattern = if (language == AppLanguage.KO) "yyyy년 M월 d일" else "MMM d, yyyy"
    return SimpleDateFormat(pattern, locale).format(Date(timestampMillis))
}

fun formatRefreshTime(timestampMillis: Long, language: AppLanguage): String {
    if (timestampMillis <= 0L) return if (language == AppLanguage.KO) "기록 없음" else "Never"
    val locale = if (language == AppLanguage.KO) Locale.KOREAN else Locale.US
    val pattern = if (language == AppLanguage.KO) "M/d HH:mm" else "MMM d, HH:mm"
    return SimpleDateFormat(pattern, locale).format(Date(timestampMillis))
}
