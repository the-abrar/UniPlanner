package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DeadlineEntity
import com.example.data.local.StudyAiEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.SubjectPhotoEntity
import com.example.data.local.UniPlannerDatabase
import com.example.data.local.WeakTopicEntity
import com.example.data.repository.BackupRestoreManager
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
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupRestoreTest {

  private lateinit var database: UniPlannerDatabase
  private lateinit var context: Context
  private lateinit var backupRestoreManager: BackupRestoreManager

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    database = UniPlannerDatabase.createInMemory(context)
    backupRestoreManager = BackupRestoreManager(
      context = context,
      database = database,
    )
  }

  @After
  fun teardown() {
    database.close()
  }

  @Test
  fun exportAndRestoreFullArchive() = runTest {
    val subjectDao = database.subjectDao()
    val deadlineDao = database.deadlineDao()
    val studyAiDao = database.studyAiDao()

    // 1. Insert seed data
    val sId = subjectDao.insertSubject(
      SubjectEntity(
        code = "EE3201",
        name = "Signals and Systems",
        paletteKey = "Periwinkle",
        iconKey = "Spark",
        notes = "Fourier series formulas",
      )
    )

    subjectDao.insertWeakTopic(
      WeakTopicEntity(
        subjectId = sId,
        title = "Discrete Fourier Transform",
        revised = false,
      )
    )

    val tempPhoto = File(context.filesDir, "test_diagram.jpg")
    tempPhoto.writeText("fake image bytes")
    subjectDao.insertPhoto(
      SubjectPhotoEntity(
        subjectId = sId,
        filePath = tempPhoto.absolutePath,
        caption = "Pole zero diagram",
      )
    )

    deadlineDao.insertDeadline(
      DeadlineEntity(
        title = "TMA 01 Signals",
        subjectId = sId,
        typeKey = "TMA",
        dueDateEpochMillis = System.currentTimeMillis() + 86400000L * 5,
        priorityKey = "High",
        isCompleted = false,
      )
    )

    studyAiDao.insertStudyAi(
      StudyAiEntity(
        subjectId = sId,
        fileName = "Signals_Ch3.pdf",
        summary = "Covers Fourier transform properties.",
        keyPointsJson = """["Linearity (p. 2)","Time shifting (p. 4)"]""",
        formulasJson = """["X(jw) = integral x(t)e^(-jwt) dt"]""",
        quizJson = """[{"question":"Dual of time shift?","options":["Freq shift","Scaling","Conjugation","None"],"correctAnswerIndex":0}]""",
      ),
    )

    // 2. Export to zip output stream
    val byteOut = ByteArrayOutputStream()
    val exportResult = backupRestoreManager.exportBackup(byteOut)
    assertTrue("Export should succeed", exportResult.isSuccess)
    assertTrue("Bytes should be non-empty", byteOut.size() > 0)

    // 3. Clear database to simulate reinstall
    subjectDao.deleteSubjectById(sId)
    assertEquals(0, subjectDao.getSubjectCount())
    assertEquals(0, deadlineDao.observeDeadlinesWithSubject().first().size)
    assertEquals(0, studyAiDao.observeAllStudyAi().first().size)

    // 4. Restore from the zip byte stream
    val byteIn = ByteArrayInputStream(byteOut.toByteArray())
    val restoreResult = backupRestoreManager.restoreBackup(byteIn)
    assertTrue("Restore should succeed", restoreResult.isSuccess)

    // 5. Verify restored data
    val restoredSubjects = subjectDao.observeSubjectsWithDetails().first()
    assertEquals(1, restoredSubjects.size)
    val restoredSubject = restoredSubjects.first()
    assertEquals("EE3201", restoredSubject.subject.code)
    assertEquals("Signals and Systems", restoredSubject.subject.name)
    assertEquals("Fourier series formulas", restoredSubject.subject.notes)
    assertEquals(1, restoredSubject.weakTopics.size)
    assertEquals("Discrete Fourier Transform", restoredSubject.weakTopics.first().title)
    assertEquals(1, restoredSubject.photos.size)
    assertEquals("Pole zero diagram", restoredSubject.photos.first().caption)

    val restoredDeadlines = deadlineDao.observeDeadlinesWithSubject().first()
    assertEquals(1, restoredDeadlines.size)
    assertEquals("TMA 01 Signals", restoredDeadlines.first().deadline.title)
    assertEquals("TMA", restoredDeadlines.first().deadline.typeKey)
    assertEquals("High", restoredDeadlines.first().deadline.priorityKey)

    val restoredStudyAi = studyAiDao.observeAllStudyAi().first()
    assertEquals(1, restoredStudyAi.size)
    assertEquals("Signals_Ch3.pdf", restoredStudyAi.first().fileName)
    assertEquals(restoredSubject.subject.id, restoredStudyAi.first().subjectId)
  }

  @Test
  fun cleanInstallRestoreIncludesStudyAiResultsAndRemapsIds() = runTest {
    val subjectDao = database.subjectDao()
    val deadlineDao = database.deadlineDao()
    val studyAiDao = database.studyAiDao()

    // Seed two subjects so auto-increment IDs won't match a clean DB starting from 1 after deleting subject1
    val s1Id = subjectDao.insertSubject(
      SubjectEntity(code = "OLD100", name = "Old Dropped Course", paletteKey = "Mint", iconKey = "Book"),
    )
    val s2Id = subjectDao.insertSubject(
      SubjectEntity(code = "EEX3410", name = "Electrical Measurements", paletteKey = "Periwinkle", iconKey = "Spark", notes = "Bridges & op-amps"),
    )
    subjectDao.deleteSubjectById(s1Id) // remaining subject has id = 2

    subjectDao.insertWeakTopic(
      WeakTopicEntity(subjectId = s2Id, title = "Wheatstone Bridge", revised = false),
    )
    deadlineDao.insertDeadline(
      DeadlineEntity(
        title = "Revise: Wheatstone Bridge",
        subjectId = s2Id,
        typeKey = "Revision",
        dueDateEpochMillis = System.currentTimeMillis() + 86400000L * 2,
        priorityKey = "High",
        isCompleted = false,
      ),
    )
    val sampleQuiz = """[{"question":"Null detector reads what at balance?","options":["Zero","Max","Half","Infinity"],"correctAnswerIndex":0,"explanation":"No current flows across the bridge at balance.","topicHint":"Wheatstone Bridge"}]"""
    val sampleExam = """["Derive balance equation R1/R2 = R3/R4 (p. 5)"]"""
    val samplePages = """["p. 5: Wheatstone bridge balance","p. 9: Kelvin double bridge"]"""
    val sampleFlashcards = """[{"front":"Balance condition?","back":"R1 * R4 = R2 * R3","pageRef":"p. 5"}]"""
    val sampleScores = """[{"score":4,"total":5,"timestamp":1700000000000}]"""
    val sampleStatus = """{"0":"know"}"""

    studyAiDao.insertStudyAi(
      StudyAiEntity(
        subjectId = s2Id,
        fileName = "EEX3410_Lab2.pdf",
        summary = "DC bridges and low-resistance measurement.",
        keyPointsJson = """["Wheatstone measures medium R (p. 4)"]""",
        formulasJson = """["Rx = R3 * (R2 / R1)"]""",
        quizJson = sampleQuiz,
        likelyExamPointsJson = sampleExam,
        pageReferencesJson = samplePages,
        flashcardsJson = sampleFlashcards,
        quizScoreHistoryJson = sampleScores,
        flashcardStatusJson = sampleStatus,
      ),
    )

    val zipOut = ByteArrayOutputStream()
    val exportResult = backupRestoreManager.exportBackup(zipOut)
    assertTrue("Clean-install backup export should succeed", exportResult.isSuccess)
    assertEquals(3, exportResult.getOrNull()) // 1 subject + 1 deadline + 1 study AI result

    // Simulate brand-new clean install with a fresh empty database instance
    val cleanInstallDb = UniPlannerDatabase.createInMemory(context)
    try {
      val cleanBackupManager = BackupRestoreManager(context = context, database = cleanInstallDb)
      assertEquals(0, cleanInstallDb.subjectDao().getSubjectCount())
      assertEquals(0, cleanInstallDb.studyAiDao().observeAllStudyAi().first().size)

      val restoreResult = cleanBackupManager.restoreBackup(ByteArrayInputStream(zipOut.toByteArray()))
      assertTrue("Restore on clean install DB should succeed", restoreResult.isSuccess)
      assertEquals(3, restoreResult.getOrNull())

      val restoredSubjects = cleanInstallDb.subjectDao().observeSubjectsWithDetails().first()
      assertEquals(1, restoredSubjects.size)
      val restoredSubId = restoredSubjects.first().subject.id
      assertEquals("EEX3410", restoredSubjects.first().subject.code)
      assertEquals(1, restoredSubjects.first().weakTopics.size)

      val restoredDeadlines = cleanInstallDb.deadlineDao().observeDeadlinesWithSubject().first()
      assertEquals(1, restoredDeadlines.size)
      assertEquals("Revision", restoredDeadlines.first().deadline.typeKey)
      assertEquals(restoredSubId, restoredDeadlines.first().deadline.subjectId)

      val restoredStudyAi = cleanInstallDb.studyAiDao().observeAllStudyAi().first()
      assertEquals(1, restoredStudyAi.size)
      val restoredAi = restoredStudyAi.first()
      assertEquals(restoredSubId, restoredAi.subjectId)
      assertEquals("EEX3410_Lab2.pdf", restoredAi.fileName)
      assertEquals("DC bridges and low-resistance measurement.", restoredAi.summary)
      assertEquals(sampleQuiz, restoredAi.quizJson)
      assertEquals(sampleExam, restoredAi.likelyExamPointsJson)
      assertEquals(samplePages, restoredAi.pageReferencesJson)
      assertEquals(sampleFlashcards, restoredAi.flashcardsJson)
      assertEquals(sampleScores, restoredAi.quizScoreHistoryJson)
      assertEquals(sampleStatus, restoredAi.flashcardStatusJson)
    } finally {
      cleanInstallDb.close()
    }
  }
}
