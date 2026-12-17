package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.NewsDao
import com.example.data.local.NewsEntity
import com.example.data.local.UniPlannerDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UniversityUpdatesTest {

  private lateinit var database: UniPlannerDatabase
  private lateinit var newsDao: NewsDao

  @Before
  fun setup() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    database = UniPlannerDatabase.createInMemory(context)
    newsDao = database.newsDao()
  }

  @After
  fun teardown() {
    database.close()
  }

  @Test
  fun testNewsPersistenceAndUnreadCount() = runTest {
    val sampleNews = listOf(
      NewsEntity(
        id = "https://ou.ac.lk/news/item-1",
        title = "Exam Schedule for 2026 Released",
        summary = "Final exam timetables are now available on the OUSL portal.",
        link = "https://ou.ac.lk/news/item-1",
        pubDate = "2026-06-01",
        isRead = false,
      ),
      NewsEntity(
        id = "https://ou.ac.lk/news/item-2",
        title = "Registration Deadline Extended",
        summary = "Course registrations have been extended until next week.",
        link = "https://ou.ac.lk/news/item-2",
        pubDate = "2026-06-02",
        isRead = false,
      ),
    )

    newsDao.insertNews(sampleNews)

    val list = newsDao.observeNews().first()
    assertEquals(2, list.size)

    val unreadCount = newsDao.observeUnreadCount().first()
    assertEquals(2, unreadCount)

    // Mark one as read
    newsDao.markAsRead("https://ou.ac.lk/news/item-1")
    val updatedUnread = newsDao.observeUnreadCount().first()
    assertEquals(1, updatedUnread)
  }

  @Test
  fun testIcalEventParsingLogic() {
    val sampleIcs = """
      BEGIN:VCALENDAR
      VERSION:2.0
      PRODID:-//Moodle//NONSGML Moodle 4.0//EN
      BEGIN:VEVENT
      UID:assignment-101@moodle.ou.ac.lk
      SUMMARY:TMA 01 Submission Due
      DESCRIPTION:Submit your answers to TMA 1 online
      DTSTART:20260715T180000Z
      END:VEVENT
      BEGIN:VEVENT
      UID:assignment-102@moodle.ou.ac.lk
      SUMMARY:Lab Report 2
      DESCRIPTION:Submit Lab 2 report in PDF format
      DTSTART:20260720T235900Z
      END:VEVENT
      END:VCALENDAR
    """.trimIndent()

    val lines = sampleIcs.lines()
    var inEvent = false
    var summary = ""
    var uid = ""
    val events = mutableListOf<Pair<String, String>>()

    for (line in lines) {
      val trimmed = line.trim()
      if (trimmed == "BEGIN:VEVENT") {
        inEvent = true
        summary = ""
        uid = ""
      } else if (trimmed == "END:VEVENT") {
        inEvent = false
        if (summary.isNotEmpty()) {
          events.add(summary to uid)
        }
      } else if (inEvent) {
        if (trimmed.startsWith("SUMMARY:")) summary = trimmed.substringAfter("SUMMARY:")
        if (trimmed.startsWith("UID:")) uid = trimmed.substringAfter("UID:")
      }
    }

    assertEquals(2, events.size)
    assertEquals("TMA 01 Submission Due", events[0].first)
    assertEquals("assignment-101@moodle.ou.ac.lk", events[0].second)
    assertEquals("Lab Report 2", events[1].first)
  }
}
