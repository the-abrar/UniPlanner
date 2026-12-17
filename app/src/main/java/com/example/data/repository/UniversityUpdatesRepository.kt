package com.example.data.repository

import android.content.Context
import android.util.Xml
import com.example.data.local.DeadlineEntity
import com.example.data.local.NewsDao
import com.example.data.local.NewsEntity
import com.example.data.local.UniPlannerDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

class UniversityUpdatesRepository(private val context: Context) {
  private val newsDao = UniPlannerDatabase.getInstance(context).newsDao()
  private val deadlineDao = UniPlannerDatabase.getInstance(context).deadlineDao()
  private val client = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(15, TimeUnit.SECONDS)
    .build()

  val newsFlow: Flow<List<NewsEntity>> = newsDao.observeNews()
  val unreadNewsCountFlow: Flow<Int> = newsDao.observeUnreadCount()

  suspend fun fetchAndCacheNews(): Result<Int> = withContext(Dispatchers.IO) {
    try {
      val request = Request.Builder()
        .url("https://ou.ac.lk/news/feed/")
        .header("User-Agent", "UniPlanner-Android")
        .build()

      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return@withContext Result.failure(Exception("HTTP error ${response.code}"))
        val xmlBody = response.body?.string() ?: return@withContext Result.failure(Exception("Empty body"))
        val articles = parseRss(xmlBody)
        newsDao.insertNews(articles)
        Result.success(articles.size)
      }
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private fun parseRss(xml: String): List<NewsEntity> {
    val articles = mutableListOf<NewsEntity>()
    try {
      val parser = Xml.newPullParser()
      parser.setInput(StringReader(xml))
      var eventType = parser.eventType
      var title = ""
      var link = ""
      var pubDate = ""
      var description = ""
      var currentTag = ""
      var insideItem = false

      while (eventType != XmlPullParser.END_DOCUMENT) {
        when (eventType) {
          XmlPullParser.START_TAG -> {
            currentTag = parser.name
            if (currentTag.equals("item", ignoreCase = true)) {
              insideItem = true
              title = ""
              link = ""
              pubDate = ""
              description = ""
            }
          }
          XmlPullParser.TEXT -> {
            val text = parser.text?.trim() ?: ""
            if (insideItem) {
              when (currentTag.lowercase(Locale.ROOT)) {
                "title" -> title = text
                "link" -> link = text
                "pubdate" -> pubDate = text
                "description", "summary" -> description = text
              }
            }
          }
          XmlPullParser.END_TAG -> {
            if (parser.name.equals("item", ignoreCase = true)) {
              insideItem = false
              val cleanDesc = description.replace(Regex("<.*?>"), "").trim()
              val id = link.ifEmpty { title }
              if (id.isNotEmpty()) {
                articles.add(
                  NewsEntity(
                    id = id,
                    title = title,
                    summary = cleanDesc,
                    link = link,
                    pubDate = pubDate,
                    isRead = false,
                  )
                )
              }
            }
            currentTag = ""
          }
        }
        eventType = parser.next()
      }
    } catch (e: Exception) {
      e.printStackTrace()
    }
    return articles
  }

  suspend fun syncIcalCalendar(icalUrl: String, defaultSubjectId: Long): Result<Int> = withContext(Dispatchers.IO) {
    if (icalUrl.isBlank()) return@withContext Result.failure(Exception("Invalid URL"))
    try {
      val request = Request.Builder()
        .url(icalUrl)
        .header("User-Agent", "UniPlanner-Android")
        .build()

      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return@withContext Result.failure(Exception("HTTP error ${response.code}"))
        val icsText = response.body?.string() ?: return@withContext Result.failure(Exception("Empty body"))
        val events = parseIcal(icsText)
        var importedCount = 0

        for (ev in events) {
          val dueDateMillis = parseIcalDate(ev.dtstart) ?: (System.currentTimeMillis() + TimeUnit.DAYS.toMillis(7))
          val title = "[LMS] ${ev.summary}"
          
          val deadline = DeadlineEntity(
            title = title,
            subjectId = defaultSubjectId,
            typeKey = "Assignment",
            dueDateEpochMillis = dueDateMillis,
            priorityKey = "Medium",
            isCompleted = false,
          )
          deadlineDao.insertDeadline(deadline)
          importedCount++
        }
        Result.success(importedCount)
      }
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  data class IcalEvent(val summary: String, val dtstart: String, val uid: String)

  private fun parseIcal(ics: String): List<IcalEvent> {
    val events = mutableListOf<IcalEvent>()
    val lines = ics.lines()
    var inEvent = false
    var summary = ""
    var dtstart = ""
    var uid = ""

    for (line in lines) {
      val trimmed = line.trim()
      if (trimmed == "BEGIN:VEVENT") {
        inEvent = true
        summary = ""
        dtstart = ""
        uid = ""
      } else if (trimmed == "END:VEVENT") {
        inEvent = false
        if (summary.isNotEmpty()) {
          events.add(IcalEvent(summary, dtstart, uid))
        }
      } else if (inEvent) {
        when {
          trimmed.startsWith("SUMMARY:") -> summary = trimmed.substringAfter("SUMMARY:")
          trimmed.startsWith("DTSTART:") || trimmed.startsWith("DTSTART;") -> dtstart = trimmed.substringAfter(":")
          trimmed.startsWith("UID:") -> uid = trimmed.substringAfter("UID:")
        }
      }
    }
    return events
  }

  private fun parseIcalDate(dateStr: String): Long? {
    try {
      val clean = dateStr.replace("Z", "").trim()
      val format = if (clean.contains("T")) {
        SimpleDateFormat("yyyyMMdd'T'HHmmss", Locale.US)
      } else {
        SimpleDateFormat("yyyyMMdd", Locale.US)
      }
      return format.parse(clean)?.time
    } catch (e: Exception) {
      return null
    }
  }

  suspend fun markNewsRead(articleId: String) = withContext(Dispatchers.IO) {
    newsDao.markAsRead(articleId)
  }
}
