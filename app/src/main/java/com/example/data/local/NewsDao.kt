package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NewsDao {
  @Query("SELECT * FROM news_articles ORDER BY pubDate DESC")
  fun observeNews(): Flow<List<NewsEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertNews(articles: List<NewsEntity>)

  @Query("UPDATE news_articles SET isRead = 1 WHERE id = :articleId")
  suspend fun markAsRead(articleId: String)

  @Query("SELECT COUNT(*) FROM news_articles WHERE isRead = 0")
  fun observeUnreadCount(): Flow<Int>
}
