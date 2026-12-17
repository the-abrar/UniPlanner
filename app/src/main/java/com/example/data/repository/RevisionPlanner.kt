package com.example.data.repository

import com.example.data.local.DeadlineEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.WeakTopicEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.abs

data class SuggestedRevisionSession(
  val id: String,
  val subjectId: Long,
  val subjectCode: String,
  val topicTitle: String,
  val title: String,
  val scheduledAtMillis: Long,
  val durationMinutes: Int,
  val priorityKey: String,
  val clashWarning: String? = null,
)

object RevisionPlanner {
  private const val REVISION_PREFIX = "Revise: "
  private const val CLASH_WINDOW_MILLIS = 45L * 60L * 1000L

  fun extractRevisionTopic(deadlineTitle: String): String {
    val trimmed = deadlineTitle.trim()
    return if (trimmed.startsWith(REVISION_PREFIX, ignoreCase = true)) {
      trimmed.drop(REVISION_PREFIX.length).trim().ifBlank { trimmed }
    } else {
      trimmed
    }
  }

  fun generatePlan(
    subject: SubjectEntity,
    weakTopics: List<WeakTopicEntity>,
    examDateMillis: Long,
    existingDeadlines: List<DeadlineEntity> = emptyList(),
    preferredHour: Int = 18,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault(),
  ): List<SuggestedRevisionSession> {
    val topicTitles = weakTopics
      .filter { !it.revised }
      .map { it.title.trim() }
      .filter { it.isNotBlank() }
      .ifEmpty {
        weakTopics.map { it.title.trim() }.filter { it.isNotBlank() }
      }
    return generatePlanFromTopics(
      subject = subject,
      topicTitles = topicTitles,
      examDateMillis = examDateMillis,
      existingDeadlines = existingDeadlines,
      preferredHour = preferredHour,
      nowMillis = nowMillis,
      zoneId = zoneId,
    )
  }

  fun generatePlanFromTopics(
    subject: SubjectEntity,
    topicTitles: List<String>,
    examDateMillis: Long,
    existingDeadlines: List<DeadlineEntity> = emptyList(),
    preferredHour: Int = 18,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault(),
  ): List<SuggestedRevisionSession> {
    val safeHour = preferredHour.coerceIn(7, 21)
    val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
    val rawExamDate = Instant.ofEpochMilli(examDateMillis).atZone(zoneId).toLocalDate()
    val examDate = if (rawExamDate.isBefore(today)) today else rawExamDate

    val daysUntilExam = ChronoUnit.DAYS.between(today, examDate)
    val startDate = if (daysUntilExam <= 1L) today else today.plusDays(1)
    val endDate = if (examDate.isAfter(today)) examDate.minusDays(1) else today
    val availableDays = ChronoUnit.DAYS.between(startDate, endDate).coerceAtLeast(0L) + 1L

    val cleanedTopics = topicTitles
      .map { it.trim() }
      .filter { it.isNotBlank() }
      .distinctBy { it.lowercase() }
      .toMutableList()

    if (cleanedTopics.isEmpty()) {
      cleanedTopics.add("${subject.code} core syllabus review")
      cleanedTopics.add("${subject.code} formulas & past questions")
    } else if (cleanedTopics.size >= 2 && availableDays >= 2L) {
      cleanedTopics.add("Final exam & formula recap (${subject.code})")
    }

    val openExisting = existingDeadlines.filter { !it.isCompleted }
    val slotUsageByDay = mutableMapOf<LocalDate, Int>()
    val sessions = mutableListOf<SuggestedRevisionSession>()

    cleanedTopics.forEachIndexed { index, topic ->
      val dayOffset = if (cleanedTopics.size == 1 || availableDays == 1L) {
        0L
      } else {
        (index * (availableDays - 1L)) / (cleanedTopics.size - 1L)
      }
      val sessionDay = startDate.plusDays(dayOffset)
      val sameDaySlot = slotUsageByDay.getOrDefault(sessionDay, 0)
      slotUsageByDay[sessionDay] = sameDaySlot + 1

      var candidateHour = (safeHour + sameDaySlot * 2).coerceAtMost(22)
      var candidateMillis = sessionDay.atTime(candidateHour, 0).atZone(zoneId).toInstant().toEpochMilli()

      // Keep same-day sessions at least 30 minutes in the future when possible
      if (sessionDay == today && candidateMillis <= nowMillis) {
        val nextHour = Instant.ofEpochMilli(nowMillis).atZone(zoneId).hour + 1
        candidateHour = nextHour.coerceIn(safeHour, 23)
        candidateMillis = sessionDay.atTime(candidateHour, 0).atZone(zoneId).toInstant().toEpochMilli()
      }

      // Check existing deadlines and shift +1h if it resolves a clash
      var clashing = findClash(candidateMillis, openExisting)
      if (clashing != null && candidateHour < 22) {
        val shiftedMillis = sessionDay.atTime(candidateHour + 1, 0).atZone(zoneId).toInstant().toEpochMilli()
        if (findClash(shiftedMillis, openExisting) == null) {
          candidateMillis = shiftedMillis
          clashing = null
        }
      }

      val daysBeforeExam = ChronoUnit.DAYS.between(sessionDay, examDate)
      val priority = when {
        daysBeforeExam <= 2L -> "High"
        daysBeforeExam <= 5L -> "Medium"
        else -> "Low"
      }
      val duration = if (daysBeforeExam <= 2L) 45 else 25

      sessions.add(
        SuggestedRevisionSession(
          id = "${subject.id}_${index}_${candidateMillis}",
          subjectId = subject.id,
          subjectCode = subject.code,
          topicTitle = topic,
          title = if (topic.startsWith("Final exam", ignoreCase = true)) topic else "$REVISION_PREFIX$topic",
          scheduledAtMillis = candidateMillis,
          durationMinutes = duration,
          priorityKey = priority,
          clashWarning = clashing?.let { "Close to '${it.title}'" },
        ),
      )
    }

    return sessions.sortedBy { it.scheduledAtMillis }
  }

  private fun findClash(candidateMillis: Long, existing: List<DeadlineEntity>): DeadlineEntity? {
    return existing.firstOrNull { abs(it.dueDateEpochMillis - candidateMillis) < CLASH_WINDOW_MILLIS }
  }
}
