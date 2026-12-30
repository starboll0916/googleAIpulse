package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.Article
import com.example.data.NewsSource
import com.example.data.StudioBrief

@Entity(tableName = "articles")
data class ArticleEntity(
    @PrimaryKey val id: String,
    val sourceId: String,
    val titleEn: String,
    val summaryEn: String,
    val contentEn: String,
    val author: String,
    val articleUrl: String,
    val imageUrl: String?,
    val publishedAtMillis: Long,
    val categoriesCsv: String,
    val titleKo: String? = null,
    val summaryKo: String? = null,
    val briefEnJson: String? = null,
    val briefKoJson: String? = null,
    val isBookmarked: Boolean = false,
    val isRead: Boolean = false,
    val translatedAtMillis: Long? = null
) {
    fun toDomain(): Article = Article(
        id = id,
        source = NewsSource.fromId(sourceId),
        titleEn = titleEn,
        summaryEn = summaryEn,
        contentEn = contentEn,
        author = author,
        articleUrl = articleUrl,
        imageUrl = imageUrl,
        publishedAtMillis = publishedAtMillis,
        categories = categoriesCsv.split(CATEGORY_DELIMITER)
            .map(String::trim)
            .filter(String::isNotBlank),
        titleKo = titleKo,
        summaryKo = summaryKo,
        briefEn = StudioBrief.fromJsonString(briefEnJson),
        briefKo = StudioBrief.fromJsonString(briefKoJson),
        isBookmarked = isBookmarked,
        isRead = isRead,
        translatedAtMillis = translatedAtMillis
    )

    companion object {
        const val CATEGORY_DELIMITER = "||"

        fun fromDomain(article: Article): ArticleEntity = ArticleEntity(
            id = article.id,
            sourceId = article.source.id,
            titleEn = article.titleEn,
            summaryEn = article.summaryEn,
            contentEn = article.contentEn,
            author = article.author,
            articleUrl = article.articleUrl,
            imageUrl = article.imageUrl,
            publishedAtMillis = article.publishedAtMillis,
            categoriesCsv = article.categories.joinToString(CATEGORY_DELIMITER),
            titleKo = article.titleKo,
            summaryKo = article.summaryKo,
            briefEnJson = article.briefEn?.toJsonString(),
            briefKoJson = article.briefKo?.toJsonString(),
            isBookmarked = article.isBookmarked,
            isRead = article.isRead,
            translatedAtMillis = article.translatedAtMillis
        )
    }
}
