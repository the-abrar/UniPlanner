package com.example.data.repository

import com.example.data.local.UniMailEntity
import java.util.Calendar
import java.util.regex.Pattern

data class ParsedMailResult(
  val title: String,
  val courseCode: String,
  val typeKey: String,
  val dueDateEpochMillis: Long,
  val venue: String,
  val zoomLink: String,
  val isPostponed: Boolean,
  val isCancelled: Boolean,
  val isSure: Boolean, // false if missing date or type -> NeedsReview
)

object UniMailParser {

  private val COURSE_REGEX = Pattern.compile("\\b([A-Z]{2,4}\\d{3,4})\\b", Pattern.CASE_INSENSITIVE)
  private val ZOOM_REGEX = Pattern.compile("(https?://[\\w./?-]*zoom\\.us[\\w./?-]*|https?://meet\\.google\\.com/[\\w-]*)", Pattern.CASE_INSENSITIVE)
  private val VENUE_REGEX = Pattern.compile("(?:at|venue|location|room)[:\\s]+([A-Za-z0-9\\s#-]+)(?:\\.|\\n|$)", Pattern.CASE_INSENSITIVE)

  fun parseMail(sender: String, subject: String, body: String): ParsedMailResult {
    val fullText = "$subject $body"

    // 1. Check postponement or cancellation
    val lower = fullText.lowercase()
    val isPostponed = lower.contains("postponed") || lower.contains("rescheduled") || lower.contains("extended")
    val isCancelled = lower.contains("cancelled") || lower.contains("canceled")

    // 2. Detect Course Code
    val courseMatcher = COURSE_REGEX.matcher(fullText)
    val courseCode = if (courseMatcher.find()) courseMatcher.group(1)?.uppercase() ?: "GEN1000" else "GEN1000"

    // 3. Detect Event Type
    val typeKey = when {
      lower.contains("tma") || lower.contains("assignment") || lower.contains("project") -> "TMA"
      lower.contains("cat") || lower.contains("continuous assessment") -> "CAT"
      lower.contains("lab") || lower.contains("practical") -> "Lab"
      lower.contains("day school") || lower.contains("dayschool") -> "DaySchool"
      lower.contains("tutorial") || lower.contains("tute") -> "Tutorial"
      lower.contains("viva") || lower.contains("presentation") -> "Viva"
      lower.contains("exam") || lower.contains("examination") -> "Exam"
      lower.contains("class") || lower.contains("lecture") -> "Class"
      else -> "Announcement"
    }

    // 4. Detect Zoom / Meet link
    val zoomMatcher = ZOOM_REGEX.matcher(fullText)
    val zoomLink = if (zoomMatcher.find()) zoomMatcher.group(1) ?: "" else ""

    // 5. Detect Venue
    val venueMatcher = VENUE_REGEX.matcher(fullText)
    val venue = if (venueMatcher.find()) venueMatcher.group(1)?.trim() ?: "" else ""

    // 6. Detect Date & Time
    val dueDate = extractDateMillis(fullText)
    val isSure = dueDate != null && typeKey != "Announcement"

    val finalDueDate = dueDate ?: (System.currentTimeMillis() + 86400000L * 3) // default 3 days if missing for review

    return ParsedMailResult(
      title = subject.ifBlank { "$courseCode $typeKey Notification" },
      courseCode = courseCode,
      typeKey = typeKey,
      dueDateEpochMillis = finalDueDate,
      venue = venue,
      zoomLink = zoomLink,
      isPostponed = isPostponed,
      isCancelled = isCancelled,
      isSure = isSure,
    )
  }

  private fun extractDateMillis(text: String): Long? {
    val cal = Calendar.getInstance()
    val now = cal.timeInMillis

    val lower = text.lowercase()
    if (lower.contains("tomorrow")) {
      cal.add(Calendar.DAY_OF_YEAR, 1)
      cal.set(Calendar.HOUR_OF_DAY, 17)
      cal.set(Calendar.MINUTE, 0)
      return cal.timeInMillis
    }
    if (lower.contains("today")) {
      cal.set(Calendar.HOUR_OF_DAY, 23)
      cal.set(Calendar.MINUTE, 59)
      return cal.timeInMillis
    }

    // Pattern for DD/MM/YYYY or DD-MM-YYYY
    val datePattern = Pattern.compile("\\b(\\d{1,2})[/\\-](\\d{1,2})[/\\-](\\d{2,4})\\b")
    val matcher = datePattern.matcher(text)
    if (matcher.find()) {
      try {
        val day = matcher.group(1)?.toInt() ?: 1
        val month = (matcher.group(2)?.toInt() ?: 1) - 1
        var year = matcher.group(3)?.toInt() ?: 2026
        if (year < 100) year += 2000
        cal.set(year, month, day, 17, 0, 0)
        return cal.timeInMillis
      } catch (e: Exception) {
        // ignore
      }
    }

    // Pattern for "20 Dec" or "20 December"
    val textDatePattern = Pattern.compile("\\b(\\d{1,2})\\s+(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\\b", Pattern.CASE_INSENSITIVE)
    val textMatcher = textDatePattern.matcher(text)
    if (textMatcher.find()) {
      try {
        val day = textMatcher.group(1)?.toInt() ?: 1
        val monthStr = textMatcher.group(2)?.lowercase() ?: "dec"
        val month = when (monthStr) {
          "jan" -> 0; "feb" -> 1; "mar" -> 2; "apr" -> 3; "may" -> 4; "jun" -> 5
          "jul" -> 6; "aug" -> 7; "sep" -> 8; "oct" -> 9; "nov" -> 10; else -> 11
        }
        cal.set(Calendar.MONTH, month)
        cal.set(Calendar.DAY_OF_MONTH, day)
        cal.set(Calendar.HOUR_OF_DAY, 17)
        cal.set(Calendar.MINUTE, 0)
        return cal.timeInMillis
      } catch (e: Exception) {
        // ignore
      }
    }

    return null
  }
}
