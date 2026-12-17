package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.local.StudyAiEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.UniMailDebugLogEntity
import com.example.data.local.UniPlannerDatabase
import com.example.data.repository.StudyAiRepository
import com.example.service.NotificationFilterInput
import com.example.service.UniMailNotificationFilter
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
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StudyAiAndMailFilterTest {

  private lateinit var db: UniPlannerDatabase

  @Before
  fun setUp() {
    db = UniPlannerDatabase.createInMemory(ApplicationProvider.getApplicationContext())
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun notificationFilterMatchesReceivingUniversityAccountInSubText() {
    val input = NotificationFilterInput(
      packageName = UniMailNotificationFilter.GMAIL_PACKAGE,
      isGroupSummary = false,
      extraSubText = "s92012345@ousl.lk",
      extraInfoText = "",
      extraSummaryText = "",
      extraTitle = "Academic Coordinator",
      extraTitleBig = "",
      extraConversationTitle = "",
      extraText = "EEX3410 TMA 01 due 20/12/2026",
      extraBigText = "",
      extraTextLines = emptyList(),
    )

    val decision = UniMailNotificationFilter.evaluate(
      input = input,
      allowedAccountTokens = listOf("ousl.lk", "ou.ac.lk"),
      allowedSenderNames = listOf("registrar", "moodle"),
    )

    assertTrue(decision.accepted)
    assertEquals("Gmail", decision.sourceApp)
    assertEquals("EXTRA_SUB_TEXT", decision.matchedField)
    assertFalse("Debug reason must not store mail body text", decision.reason.contains("TMA 01"))
  }

  @Test
  fun notificationFilterMatchesEditableSenderNameWhenEmailHidden() {
    val input = NotificationFilterInput(
      packageName = UniMailNotificationFilter.OUTLOOK_PACKAGE,
      isGroupSummary = false,
      extraSubText = "Inbox",
      extraInfoText = "",
      extraSummaryText = "",
      extraTitle = "Dr. Perera",
      extraTitleBig = "",
      extraConversationTitle = "",
      extraText = "Lab session tomorrow at 2.00 p.m.",
      extraBigText = "",
      extraTextLines = emptyList(),
    )

    val decision = UniMailNotificationFilter.evaluate(
      input = input,
      allowedAccountTokens = listOf("ousl.lk", "ou.ac.lk"),
      allowedSenderNames = listOf("dr. perera", "registrar"),
    )

    assertTrue(decision.accepted)
    assertEquals("Outlook", decision.sourceApp)
    assertEquals("EXTRA_TITLE", decision.matchedField)
    assertFalse("Debug reason must not store mail body text", decision.reason.contains("Lab session"))
  }

  @Test
  fun notificationFilterSkipsGroupSummaryAndNonMailApps() {
    val nonMail = UniMailNotificationFilter.evaluate(
      input = NotificationFilterInput(
        packageName = "com.whatsapp",
        isGroupSummary = false,
        extraSubText = "ousl.lk",
        extraInfoText = "",
        extraSummaryText = "",
        extraTitle = "Registrar",
        extraTitleBig = "",
        extraConversationTitle = "",
        extraText = "Secret chat message",
        extraBigText = "",
        extraTextLines = emptyList(),
      ),
      allowedAccountTokens = listOf("ousl.lk"),
      allowedSenderNames = listOf("registrar"),
    )
    assertFalse(nonMail.accepted)
    assertEquals("Package Filter", nonMail.matchedField)
    assertFalse(nonMail.reason.contains("Secret chat"))

    val summary = UniMailNotificationFilter.evaluate(
      input = NotificationFilterInput(
        packageName = UniMailNotificationFilter.GMAIL_PACKAGE,
        isGroupSummary = true,
        extraSubText = "s92012345@ousl.lk",
        extraInfoText = "",
        extraSummaryText = "",
        extraTitle = "3 new messages",
        extraTitleBig = "",
        extraConversationTitle = "",
        extraText = "3 new messages",
        extraBigText = "",
        extraTextLines = emptyList(),
      ),
      allowedAccountTokens = listOf("ousl.lk"),
      allowedSenderNames = listOf("registrar"),
    )
    assertFalse(summary.accepted)
    assertEquals("FLAG_GROUP_SUMMARY", summary.matchedField)
  }

  @Test
  fun notificationFilterSkipsUnrelatedPersonalMail() {
    val personal = UniMailNotificationFilter.evaluate(
      input = NotificationFilterInput(
        packageName = UniMailNotificationFilter.GMAIL_PACKAGE,
        isGroupSummary = false,
        extraSubText = "personal@gmail.com",
        extraInfoText = "",
        extraSummaryText = "",
        extraTitle = "Bank Promo",
        extraTitleBig = "",
        extraConversationTitle = "",
        extraText = "Get 10% cashback this weekend",
        extraBigText = "",
        extraTextLines = emptyList(),
      ),
      allowedAccountTokens = listOf("ousl.lk", "ou.ac.lk"),
      allowedSenderNames = listOf("moodle", "registrar"),
    )

    assertFalse(personal.accepted)
    assertFalse(personal.reason.contains("cashback"))
    assertFalse(personal.reason.contains("Bank Promo"))
  }

  @Test
  fun studyAiJsonParsesAndPersistsOfflineWithSubject() = runBlocking {
    val sampleJson = """
      {
        "summary": "Covers Ohm's law and Kirchhoff's circuit laws.",
        "keyPoints": [
          "Voltage equals current times resistance",
          "Sum of currents at a node is zero"
        ],
        "formulas": ["V = I * R", "Sum(I_in) = Sum(I_out)"],
        "quiz": [
          {"question": "Q1", "options": ["A", "B", "C", "D"], "correctAnswerIndex": 0},
          {"question": "Q2", "options": ["A", "B", "C", "D"], "correctAnswerIndex": 1},
          {"question": "Q3", "options": ["A", "B", "C", "D"], "correctAnswerIndex": 2},
          {"question": "Q4", "options": ["A", "B", "C", "D"], "correctAnswerIndex": 3},
          {"question": "Q5", "options": ["A", "B", "C", "D"], "correctAnswerIndex": 0}
        ]
      }
    """.trimIndent()

    val parsed = StudyAiRepository.parseStudyAiJson(sampleJson)
    assertEquals("Covers Ohm's law and Kirchhoff's circuit laws.", parsed.summary)
    assertEquals(2, parsed.keyPoints.size)
    assertEquals(2, parsed.formulas.size)
    assertEquals(5, parsed.quizQuestions.size)

    val subjectId = db.subjectDao().insertSubject(
      SubjectEntity(
        code = "EEX3410",
        name = "Electrical Circuits",
        paletteKey = "Periwinkle",
        iconKey = "Book",
      ),
    )

    db.studyAiDao().insertStudyAi(
      StudyAiEntity(
        subjectId = subjectId,
        fileName = "lecture1.pdf",
        summary = parsed.summary,
        keyPointsJson = """["Voltage equals current times resistance"]""",
        formulasJson = """["V = I * R"]""",
        quizJson = """[{"question":"Q1","options":["A","B","C","D"],"correctAnswerIndex":0}]""",
      ),
    )

    val saved = db.studyAiDao().observeStudyAiForSubject(subjectId).first()
    assertEquals(1, saved.size)
    assertEquals("lecture1.pdf", saved.first().fileName)

    db.uniMailDebugLogDao().insertLog(
      UniMailDebugLogEntity(
        sourceApp = "Gmail",
        matchedField = "EXTRA_SUB_TEXT",
        decision = "Accepted",
        reason = "Matched receiving university account",
      ),
    )
    val logs = db.uniMailDebugLogDao().observeLogs().first()
    assertEquals(1, logs.size)
    assertEquals("Accepted", logs.first().decision)
  }

  @Test
  fun bottomNavHasStudyAiInCenterAndSettingsRemovedFromTabs() {
    val entries = com.example.ui.components.UniNavTab.entries
    assertEquals(5, entries.size)
    assertEquals(com.example.ui.components.UniNavTab.Today, entries[0])
    assertEquals(com.example.ui.components.UniNavTab.Deadlines, entries[1])
    assertEquals(com.example.ui.components.UniNavTab.StudyAi, entries[2])
    assertEquals(com.example.ui.components.UniIconType.Spark, entries[2].icon)
    assertEquals(com.example.ui.components.UniNavTab.Focus, entries[3])
    assertEquals(com.example.ui.components.UniNavTab.Subjects, entries[4])
  }

  @Test
  fun studyAiDaoRenameDeleteAndRestorePreservesExistingData() = runBlocking {
    val subjectId = db.subjectDao().insertSubject(
      SubjectEntity(
        code = "CS201",
        name = "Algorithms",
        paletteKey = "Mint",
        iconKey = "Book",
      ),
    )

    val original = StudyAiEntity(
      subjectId = subjectId,
      fileName = "Lecture1_Slides.pdf",
      summary = "Time complexity and Big-O notation.",
      keyPointsJson = """["O(n log n) merge sort"]""",
      formulasJson = """["T(n) = 2T(n/2) + n"]""",
      quizJson = """[{"question":"Merge sort complexity?","options":["O(n)","O(n log n)","O(n^2)","O(1)"],"correctAnswerIndex":1}]""",
    )
    val id = db.studyAiDao().insertStudyAi(original)
    db.studyAiDao().renameStudyAi(id, "Algorithms Week 1")

    val allAfterRename = db.studyAiDao().observeAllStudyAi().first()
    assertEquals(1, allAfterRename.size)
    assertEquals("Algorithms Week 1", allAfterRename.first().fileName)
    assertEquals("Time complexity and Big-O notation.", allAfterRename.first().summary)

    val snapshot = allAfterRename.first()
    db.studyAiDao().deleteStudyAiById(id)
    assertTrue(db.studyAiDao().observeAllStudyAi().first().isEmpty())

    // Simulate Undo restore
    db.studyAiDao().insertStudyAi(snapshot)
    val restored = db.studyAiDao().observeAllStudyAi().first()
    assertEquals(1, restored.size)
    assertEquals("Algorithms Week 1", restored.first().fileName)
    assertEquals(snapshot.quizJson, restored.first().quizJson)
  }

  @Test
  fun task2StudyJsonParsesExamPointsPageRefsFlashcardsAndTenQuestionQuiz() {
    val questionsJson = (1..10).joinToString(",") { idx ->
      """{"question":"Question $idx","options":["Opt A","Opt B","Opt C","Opt D"],"correctAnswerIndex":${idx % 4},"explanation":"Explanation $idx","topicHint":"Topic $idx"}"""
    }
    val json = """
      {
        "summary": "Covers Laplace transforms and poles.",
        "keyPoints": ["ROC determines stability (p. 2)", "Final value theorem (p. 5)"],
        "formulas": ["L{f(t)} = integral(f(t)e^-st dt)"],
        "likelyExamPoints": ["Prove stability from pole locations"],
        "pageReferences": ["p. 2: ROC", "p. 5: Final Value Theorem"],
        "flashcards": [
          {"front": "When is a causal LTI system BIBO stable?", "back": "All poles lie in the open left half-plane", "pageRef": "p. 4"}
        ],
        "quiz": [$questionsJson]
      }
    """.trimIndent()

    val parsed = StudyAiRepository.parseStudyAiJson(json)
    assertEquals(10, parsed.quizQuestions.size)
    assertEquals("Explanation 1", parsed.quizQuestions.first().explanation)
    assertEquals("Topic 1", parsed.quizQuestions.first().topicHint)
    assertEquals(1, parsed.likelyExamPoints.size)
    assertEquals(2, parsed.pageReferences.size)
    assertEquals(1, parsed.flashcards.size)
    assertEquals("p. 4", parsed.flashcards.first().pageReference)
  }

  @Test
  fun askNotesJsonReturnsGroundedAnswerOrNotFoundInThisFile() {
    val foundJson = """{"foundInFile":true,"answer":"Thevenin resistance is found with sources zeroed.","pageReference":"p. 7"}"""
    val found = StudyAiRepository.parseAskNotesJson(foundJson)
    assertTrue(found.foundInFile)
    assertEquals("p. 7", found.pageReference)
    assertTrue(found.answer.contains("Thevenin"))

    val missingJson = """{"foundInFile":false,"answer":"Based on outside physics...","pageReference":"p. 1"}"""
    val missing = StudyAiRepository.parseAskNotesJson(missingJson)
    assertFalse(missing.foundInFile)
    assertEquals("Not found in this file.", missing.answer)
    assertEquals("", missing.pageReference)
  }

  @Test
  fun scoreHistoryFlashcardsAndWeakTopicsFromQuizPersistCleanly() = runBlocking {
    val subjectId = db.subjectDao().insertSubject(
      SubjectEntity(
        code = "EEX4430",
        name = "Signals",
        paletteKey = "Butter",
        iconKey = "Book",
      ),
    )
    val entity = StudyAiEntity(
      subjectId = subjectId,
      fileName = "Signals_Ch2.pdf",
      summary = "Fourier transform pairs.",
      keyPointsJson = """["Linearity holds"]""",
      formulasJson = """["X(w) = int x(t)e^-jwt dt"]""",
      quizJson = """[{"question":"Q1","options":["A","B","C","D"],"correctAnswerIndex":0,"explanation":"A is right","topicHint":"Fourier Linearity"}]""",
    )
    val id = db.studyAiDao().insertStudyAi(entity)
    val inserted = db.studyAiDao().observeAllStudyAi().first().first { it.id == id }

    // Backwards-compatible flashcards fallback when flashcardsJson is empty
    val fallbackCards = StudyAiRepository.parseFlashcardsFromEntity(inserted)
    assertEquals(2, fallbackCards.size)

    val viewModel = com.example.ui.viewmodel.StudyAiViewModel(
      dao = db.studyAiDao(),
      subjectDao = db.subjectDao(),
      repository = StudyAiRepository(ApplicationProvider.getApplicationContext()),
    )

    viewModel.recordQuizScore(inserted, score = 4, total = 5)
    viewModel.updateFlashcardStatus(inserted, cardIndex = 0, status = "know")
    viewModel.updateFlashcardStatus(inserted, cardIndex = 1, status = "revise")
    viewModel.addWeakTopicFromQuiz(subjectId, "Fourier Linearity")
    // Calling twice must not duplicate
    viewModel.addWeakTopicFromQuiz(subjectId, "Fourier Linearity")

    // Drain Main looper and Room background executor deterministically in Robolectric
    repeat(10) {
      org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
      kotlinx.coroutines.delay(50)
    }

    val updated = db.studyAiDao().getStudyAiById(id)!!
    val history = StudyAiRepository.parseScoreHistory(updated.quizScoreHistoryJson)
    assertEquals(1, history.size)
    assertEquals(4, history.first().score)
    assertEquals(5, history.first().total)
    assertTrue(updated.flashcardStatusJson.contains("\"0\":\"know\""))
    assertTrue(updated.flashcardStatusJson.contains("\"1\":\"revise\""))

    val subjectDetails = db.subjectDao().observeSubjectsWithDetails().first().first { it.subject.id == subjectId }
    assertEquals(1, subjectDetails.weakTopics.size)
    assertEquals("Fourier Linearity", subjectDetails.weakTopics.first().title)
  }
}
