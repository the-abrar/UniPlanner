package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DeadlineDao
import com.example.data.local.DeadlineEntity
import com.example.data.local.SubjectDao
import com.example.data.local.SubjectEntity
import com.example.data.local.UniPlannerDatabase
import com.example.data.repository.DeadlineRepository
import com.example.ui.components.StatusTone
import com.example.ui.screens.formatCountdown
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DeadlineTest {

  private lateinit var database: UniPlannerDatabase
  private lateinit var subjectDao: SubjectDao
  private lateinit var deadlineDao: DeadlineDao
  private lateinit var repository: DeadlineRepository

  @Before
  fun setup() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    database = UniPlannerDatabase.createInMemory(context)
    subjectDao = database.subjectDao()
    deadlineDao = database.deadlineDao()
    repository = DeadlineRepository(deadlineDao)
  }

  @After
  fun teardown() {
    database.close()
  }

  @Test
  fun testCountdownCalculations() {
    val now = System.currentTimeMillis()
    val past = now - TimeUnit.HOURS.toMillis(4)
    val tomorrow = now + TimeUnit.DAYS.toMillis(1) + TimeUnit.HOURS.toMillis(2)
    val nextWeek = now + TimeUnit.DAYS.toMillis(6)

    val overdueResult = formatCountdown(past)
    assertEquals(StatusTone.Overdue, overdueResult.tone)

    val tomorrowResult = formatCountdown(tomorrow)
    assertEquals(StatusTone.DueSoon, tomorrowResult.tone)
    assertEquals("Due tomorrow", tomorrowResult.label)

    val nextWeekResult = formatCountdown(nextWeek)
    assertEquals(StatusTone.Neutral, nextWeekResult.tone)
  }

  @Test
  fun insertQueryCompleteAndDeleteDeadline() = runTest {
    val subjectId = subjectDao.insertSubject(
      SubjectEntity(code = "CS101", name = "Algorithms")
    )

    val deadlineId = repository.saveDeadline(
      title = "Lab 2 Report",
      subjectId = subjectId,
      typeKey = "Lab",
      dueDateEpochMillis = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(3),
      priorityKey = "High",
    )

    val list = repository.observeDeadlines().first()
    assertEquals(1, list.size)
    assertEquals("Lab 2 Report", list.first().deadline.title)
    assertEquals("Algorithms", list.first().subject?.name)

    repository.setCompleted(deadlineId, true)
    val completedList = repository.observeDeadlines().first()
    assertEquals(true, completedList.first().deadline.isCompleted)

    val snapshot = repository.deleteDeadlineWithSnapshot(deadlineId)
    assertNotNull(snapshot)
    assertEquals(0, repository.observeDeadlines().first().size)

    val restoredId = repository.restoreDeadline(snapshot!!)
    val restoredList = repository.observeDeadlines().first()
    assertEquals(1, restoredList.size)
    assertEquals("Lab 2 Report", restoredList.first().deadline.title)
  }
}
