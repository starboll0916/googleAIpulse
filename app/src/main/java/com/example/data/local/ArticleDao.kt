package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ArticleDao {
    @Query("SELECT * FROM articles ORDER BY publishedAtMillis DESC")
    fun observeAll(): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM articles WHERE isBookmarked = 1 ORDER BY publishedAtMillis DESC")
    fun observeBookmarked(): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM articles WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<ArticleEntity?>

    @Query("SELECT * FROM articles WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ArticleEntity?

    @Query("SELECT * FROM articles WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<ArticleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ArticleEntity>)

    @Query("UPDATE articles SET titleKo = :titleKo, summaryKo = :summaryKo, translatedAtMillis = :timestamp WHERE id = :id")
    suspend fun updateTranslation(id: String, titleKo: String, summaryKo: String, timestamp: Long)

    @Query("UPDATE articles SET briefEnJson = :briefJson WHERE id = :id")
    suspend fun updateBriefEn(id: String, briefJson: String)

    @Query("UPDATE articles SET briefKoJson = :briefJson WHERE id = :id")
    suspend fun updateBriefKo(id: String, briefJson: String)

    @Query("UPDATE articles SET isBookmarked = :bookmarked WHERE id = :id")
    suspend fun setBookmarked(id: String, bookmarked: Boolean)

    @Query("UPDATE articles SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: String)

    @Query("UPDATE articles SET titleKo = NULL, summaryKo = NULL, briefEnJson = NULL, briefKoJson = NULL, translatedAtMillis = NULL")
    suspend fun clearAiCaches()

    @Query("DELETE FROM articles WHERE isBookmarked = 0")
    suspend fun clearUnbookmarkedArticles()

    @Query("SELECT COUNT(*) FROM articles WHERE titleKo IS NOT NULL AND titleKo != ''")
    fun observeTranslatedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM articles")
    fun observeTotalCount(): Flow<Int>
}
