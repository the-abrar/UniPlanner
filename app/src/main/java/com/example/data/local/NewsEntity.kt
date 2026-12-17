package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "news_articles")
data class NewsEntity(
  @PrimaryKey
  val id: String,
  val title: String,
  val summary: String,
  val link: String,
  val pubDate: String,
  val isRead: Boolean = false,
)
