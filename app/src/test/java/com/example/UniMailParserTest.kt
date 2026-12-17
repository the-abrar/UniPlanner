package com.example

import com.example.data.repository.UniMailParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UniMailParserTest {

  @Test
  fun parseTmaMailWithDueDate() {
    val subject = "EEX3410 TMA 01 Submission Due"
    val body = "Dear student, please submit your TMA 01 for EEX3410 by 20/12/2026. Venue: Lab 3."
    val parsed = UniMailParser.parseMail("moodle@ou.ac.lk", subject, body)

    assertEquals("EEX3410", parsed.courseCode)
    assertEquals("TMA", parsed.typeKey)
    assertTrue(parsed.isSure)
    assertFalse(parsed.isPostponed)
    assertFalse(parsed.isCancelled)
  }

  @Test
  fun parseLabMailSameDay() {
    val subject = "Practical Lab Session for MAU2101"
    val body = "Today at 14:00 there will be a practical lab session. Join via Zoom: https://zoom.us/j/123456"
    val parsed = UniMailParser.parseMail("admin@ousl.lk", subject, body)

    assertEquals("MAU2101", parsed.courseCode)
    assertEquals("Lab", parsed.typeKey)
    assertTrue(parsed.isSure)
    assertTrue(parsed.zoomLink.contains("zoom.us"))
  }

  @Test
  fun parsePostponedClass() {
    val subject = "Postponed: CSE3202 Day School"
    val body = "The Day School for CSE3202 scheduled for tomorrow has been postponed to 25/12/2026."
    val parsed = UniMailParser.parseMail("lms@ou.ac.lk", subject, body)

    assertEquals("CSE3202", parsed.courseCode)
    assertEquals("DaySchool", parsed.typeKey)
    assertTrue(parsed.isPostponed)
  }

  @Test
  fun parseMailWithoutDateGoesToReview() {
    val subject = "General Announcement for Physics"
    val body = "Please check the notice board for updates regarding PHYS108."
    val parsed = UniMailParser.parseMail("physics@ou.ac.lk", subject, body)

    assertEquals("PHYS108", parsed.courseCode)
    assertFalse("Should be unsure due to missing date or announcement type", parsed.isSure)
  }
}
