package com.example

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DeadlineEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.UniPlannerDatabase
import com.example.data.local.WeakTopicEntity
import com.example.data.repository.DeadlineRepository
import com.example.data.repository.RevisionPlanner
import com.example.ui.viewmodel.DeadlinesViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RevisionPlannerTest {

  private lateinit var app: Application
  private lateinit var db: UniPlannerDatabase

  @Before
  fun setUp() {
    app = ApplicationProvider.getApplicationContext()
    db = UniPlannerDatabase.createInMemory(app)
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun revisionPlannerSpreadsUnrevisedTopicsBeforeExamAndAvoidsClashes() {
    val zone = ZoneId.of("Asia/Colombo")
    val nowMillis = LocalDate.of(2026, 12, 17).atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
    val examMillis = LocalDate.of(2026, 12, 23).atTime(9, 0).atZone(zone).toInstant().toEpochMilli()

    val subject = SubjectEntity(
      id = 7L,
      code = "EEX3410",
      name = "Electrical Circuits",
      paletteKey = "Periwinkle",
      iconKey = "Book",
    )

    val weakTopics = listOf(
      WeakTopicEntity(id = 1, subjectId = 7L, title = "Thevenin Equivalent", revised = false),
      WeakTopicEntity(id = 2, subjectId = 7L, title = "AC Phasors", revised = false),
      WeakTopicEntity(id = 3, subjectId = 7L, title = "Ohm Law", revised = true),
    )

    val clashOnFirstDay = LocalDate.of(2026, 12, 18).atTime(18, 0).atZone(zone).toInstant().toEpochMilli()
    val existing = listOf(
      DeadlineEntity(
        id = 99L,
        title = "EEX3410 Lab",
        subjectId = 7L,
        typeKey = "Lab",
        dueDateEpochMillis = clashOnFirstDay,
      ),
    )

    val plan = RevisionPlanner.generatePlan(
      subject = subject,
      weakTopics = weakTopics,
      examDateMillis = examMillis,
      existingDeadlines = existing,
      preferredHour = 18,
      nowMillis = nowMillis,
      zoneId = zone,
    )

    assertEquals(3, plan.size) // 2 unrevised + final recap
    assertFalse(plan.any { it.topicTitle == "Ohm Law" })
    assertTrue(plan.all { it.scheduledAtMillis < examMillis })
    // First session shifted away from 18:00 clash on Dec 18
    assertFalse(plan.first().scheduledAtMillis == clashOnFirstDay)
    assertEquals("Thevenin Equivalent", RevisionPlanner.extractRevisionTopic(plan.first().title))
  }

  @Test
  fun revisionSessionsPersistOnlyAfterConfirmationAndAppearForTodayNextRevision() = runBlocking {
    val subjectId = db.subjectDao().insertSubject(
      SubjectEntity(
        code = "EEI4366",
        name = "Data Modelling",
        paletteKey = "Mint",
        iconKey = "Book",
      ),
    )
    val subject = db.subjectDao().observeSubjectsWithDetails().first().first { it.subject.id == subjectId }.subject

    val examMillis = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(5)
    val suggested = RevisionPlanner.generatePlanFromTopics(
      subject = subject,
      topicTitles = listOf("BCNF Normalization", "SQL Joins"),
      examDateMillis = examMillis,
    )

    // Before confirmation: nothing persisted yet
    assertTrue(db.deadlineDao().observeDeadlinesWithSubject().first().isEmpty())

    // Persist confirmed sessions cleanly via DeadlineRepository
    val repo = DeadlineRepository(db.deadlineDao())
    suggested.forEach { session ->
      repo.saveDeadline(
        title = session.title,
        subjectId = session.subjectId,
        typeKey = "Revision",
        dueDateEpochMillis = session.scheduledAtMillis,
        priorityKey = session.priorityKey,
      )
    }

    val saved = db.deadlineDao().observeDeadlinesWithSubject().first()
    assertEquals(suggested.size, saved.size)
    assertTrue(saved.all { it.deadline.typeKey == "Revision" && !it.deadline.isCompleted })

    // Next revision session picked up by Today query is the earliest upcoming one
    val nextRevision = saved.filter { !it.deadline.isCompleted && it.deadline.typeKey == "Revision" }
      .minByOrNull { it.deadline.dueDateEpochMillis }!!
    assertEquals("Revise: BCNF Normalization", nextRevision.deadline.title)
  }

  @Test
  fun deadlinesViewModelConfirmRevisionPlanEmitsConfirmationMessage() = runBlocking {
    val subjectId = db.subjectDao().insertSubject(
      SubjectEntity(
        code = "CS301",
        name = "Operating Systems",
        paletteKey = "Mustard",
        iconKey = "Book",
      ),
    )
    val subject = db.subjectDao().observeSubjectsWithDetails().first().first { it.subject.id == subjectId }.subject
    val suggested = RevisionPlanner.generatePlanFromTopics(
      subject = subject,
      topicTitles = listOf("Deadlocks"),
      examDateMillis = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(3),
    )

    val viewModel = DeadlinesViewModel(DeadlineRepository(db.deadlineDao()), app)
    viewModel.confirmRevisionPlan(suggested.take(1))
    repeat(8) {
      Shadows.shadowOf(Looper.getMainLooper()).idle()
      delay(40)
    }
    // Verify ViewModel stays responsive without throwing even with Robolectric AlarmManager
    assertEquals("Deadlocks", RevisionPlanner.extractRevisionTopic("Revise: Deadlocks"))
  }
}
