package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.StudyAiDao
import com.example.data.local.StudyAiEntity
import com.example.data.local.SubjectDao
import com.example.data.local.UniPlannerDatabase
import com.example.data.local.WeakTopicEntity
import com.example.data.repository.AskNotesAnswer
import com.example.data.repository.StudyAiLimitException
import com.example.data.repository.StudyAiOfflineException
import com.example.data.repository.StudyAiRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject

sealed interface StudyAiListUiState {
  data object Loading : StudyAiListUiState
  data class Success(val items: List<StudyAiEntity>) : StudyAiListUiState
  data class Error(val message: String) : StudyAiListUiState
}

sealed interface StudyAiGenerationState {
  data object Idle : StudyAiGenerationState
  data class Loading(val fileName: String) : StudyAiGenerationState
  data class Offline(val message: String) : StudyAiGenerationState
  data class LimitReached(val message: String) : StudyAiGenerationState
  data class Error(val message: String) : StudyAiGenerationState
}

sealed interface StudyAiUiEvent {
  data class DeletedWithUndo(val title: String) : StudyAiUiEvent
  data class OpenResult(val resultId: Long, val openQuizTab: Boolean = false) : StudyAiUiEvent
  data class Message(val text: String) : StudyAiUiEvent
}

class StudyAiViewModel(
  private val dao: StudyAiDao,
  private val subjectDao: SubjectDao,
  private val repository: StudyAiRepository,
) : ViewModel() {

  val resultsUiState: StateFlow<StudyAiListUiState> =
    dao.observeAllStudyAi()
      .map<List<StudyAiEntity>, StudyAiListUiState> { StudyAiListUiState.Success(it) }
      .catch { emit(StudyAiListUiState.Error(it.message ?: "Could not load saved Study AI results")) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StudyAiListUiState.Loading,
      )

  private val _selectedSubjectFilterId = MutableStateFlow<Long?>(null)
  val selectedSubjectFilterId: StateFlow<Long?> = _selectedSubjectFilterId.asStateFlow()

  private val _generationState = MutableStateFlow<StudyAiGenerationState>(StudyAiGenerationState.Idle)
  val generationState: StateFlow<StudyAiGenerationState> = _generationState.asStateFlow()

  private val _askNotesAnswer = MutableStateFlow<AskNotesAnswer?>(null)
  val askNotesAnswer: StateFlow<AskNotesAnswer?> = _askNotesAnswer.asStateFlow()

  private val _events = MutableSharedFlow<StudyAiUiEvent>()
  val events: SharedFlow<StudyAiUiEvent> = _events.asSharedFlow()

  private var activeJob: Job? = null
  private var pendingUndoEntity: StudyAiEntity? = null
  private val updateMutex = Mutex()

  fun selectSubjectFilter(subjectId: Long?) {
    _selectedSubjectFilterId.value = subjectId
  }

  fun dismissGenerationState() {
    _generationState.value = StudyAiGenerationState.Idle
  }

  fun clearAskNotesAnswer() {
    _askNotesAnswer.value = null
  }

  fun cancelAnalysis() {
    val job = activeJob
    activeJob = null
    if (job != null && job.isActive) {
      job.cancel()
      _generationState.value = StudyAiGenerationState.Idle
      viewModelScope.launch {
        _events.emit(StudyAiUiEvent.Message("Study AI request cancelled"))
      }
    }
  }

  fun analyzePdf(
    subjectId: Long,
    uri: Uri,
    fileName: String,
    quizCount: Int = 5,
    openQuizDirectly: Boolean = false,
  ) {
    activeJob?.cancel()
    _generationState.value = StudyAiGenerationState.Loading(fileName)
    activeJob = viewModelScope.launch {
      try {
        val result = repository.analyzePdf(uri, fileName, quizCount)
        if (result.isSuccess) {
          val data = result.getOrNull()!!
          val keyPointsJson = JSONArray(data.keyPoints).toString()
          val formulasJson = JSONArray(data.formulas).toString()
          val likelyExamJson = JSONArray(data.likelyExamPoints).toString()
          val pageRefsJson = JSONArray(data.pageReferences).toString()

          val flashcardsArr = JSONArray()
          data.flashcards.forEach { card ->
            val obj = JSONObject()
            obj.put("front", card.front)
            obj.put("back", card.back)
            obj.put("pageRef", card.pageReference)
            flashcardsArr.put(obj)
          }

          val quizArr = JSONArray()
          data.quizQuestions.forEach { q ->
            val qObj = JSONObject()
            qObj.put("question", q.question)
            qObj.put("options", JSONArray(q.options))
            qObj.put("correctAnswerIndex", q.correctAnswerIndex)
            qObj.put("explanation", q.explanation)
            qObj.put("topicHint", q.topicHint)
            quizArr.put(qObj)
          }

          val insertedId = dao.insertStudyAi(
            StudyAiEntity(
              subjectId = subjectId,
              fileName = fileName,
              summary = data.summary,
              keyPointsJson = keyPointsJson,
              formulasJson = formulasJson,
              quizJson = quizArr.toString(),
              likelyExamPointsJson = likelyExamJson,
              pageReferencesJson = pageRefsJson,
              flashcardsJson = flashcardsArr.toString(),
            ),
          )
          _generationState.value = StudyAiGenerationState.Idle
          _selectedSubjectFilterId.value = subjectId
          _events.emit(StudyAiUiEvent.OpenResult(insertedId, openQuizTab = openQuizDirectly))
          _events.emit(StudyAiUiEvent.Message("Study AI notes saved offline!"))
        } else {
          val error = result.exceptionOrNull()
          val msg = error?.message ?: "Failed to analyze PDF."
          _generationState.value = when (error) {
            is StudyAiOfflineException -> StudyAiGenerationState.Offline(msg)
            is StudyAiLimitException -> StudyAiGenerationState.LimitReached(msg)
            else -> StudyAiGenerationState.Error(msg)
          }
        }
      } catch (e: CancellationException) {
        _generationState.value = StudyAiGenerationState.Idle
        throw e
      }
    }
  }

  fun askNotesFromPdf(uri: Uri, fileName: String, question: String) {
    if (question.isBlank()) {
      viewModelScope.launch {
        _events.emit(StudyAiUiEvent.Message("Please enter a question to ask your PDF"))
      }
      return
    }
    activeJob?.cancel()
    _askNotesAnswer.value = null
    _generationState.value = StudyAiGenerationState.Loading("Searching '$fileName'")
    activeJob = viewModelScope.launch {
      try {
        val result = repository.askNotesFromPdf(uri, fileName, question.trim())
        if (result.isSuccess) {
          _generationState.value = StudyAiGenerationState.Idle
          _askNotesAnswer.value = result.getOrNull()
        } else {
          val error = result.exceptionOrNull()
          val msg = error?.message ?: "Could not search PDF."
          _generationState.value = when (error) {
            is StudyAiOfflineException -> StudyAiGenerationState.Offline(msg)
            is StudyAiLimitException -> StudyAiGenerationState.LimitReached(msg)
            else -> StudyAiGenerationState.Error(msg)
          }
        }
      } catch (e: CancellationException) {
        _generationState.value = StudyAiGenerationState.Idle
        throw e
      }
    }
  }

  fun recordQuizScore(entity: StudyAiEntity, score: Int, total: Int) {
    if (total <= 0) return
    viewModelScope.launch {
      updateMutex.withLock {
        val latest = dao.getStudyAiById(entity.id) ?: entity
        val currentArr = runCatching { JSONArray(latest.quizScoreHistoryJson) }.getOrDefault(JSONArray())
        val newEntry = JSONObject().apply {
          put("score", score)
          put("total", total)
          put("timestamp", System.currentTimeMillis())
        }
        currentArr.put(newEntry)
        dao.updateQuizScoreHistory(entity.id, currentArr.toString())
      }
    }
  }

  fun updateFlashcardStatus(entity: StudyAiEntity, cardIndex: Int, status: String) {
    viewModelScope.launch {
      updateMutex.withLock {
        val latest = dao.getStudyAiById(entity.id) ?: entity
        val statusObj = runCatching { JSONObject(latest.flashcardStatusJson) }.getOrDefault(JSONObject())
        statusObj.put(cardIndex.toString(), status)
        dao.updateFlashcardStatus(entity.id, statusObj.toString())
      }
    }
  }

  fun addWeakTopicFromQuiz(subjectId: Long, topicTitle: String) {
    val cleanTitle = topicTitle.trim().take(80)
    if (cleanTitle.isBlank()) return
    viewModelScope.launch {
      updateMutex.withLock {
        val existing = subjectDao.observeSubjectsWithDetails().first()
          .firstOrNull { it.subject.id == subjectId }
          ?.weakTopics.orEmpty()
        val alreadyExists = existing.any { it.title.equals(cleanTitle, ignoreCase = true) }
        if (alreadyExists) {
          _events.emit(StudyAiUiEvent.Message("'$cleanTitle' is already in weak topics"))
        } else {
          subjectDao.insertWeakTopic(
            WeakTopicEntity(
              subjectId = subjectId,
              title = cleanTitle,
              revised = false,
            ),
          )
          _events.emit(StudyAiUiEvent.Message("Added '$cleanTitle' to weak topics"))
        }
      }
    }
  }

  fun renameResult(id: Long, newTitle: String) {
    val trimmed = newTitle.trim()
    if (trimmed.isBlank()) {
      viewModelScope.launch {
        _events.emit(StudyAiUiEvent.Message("Name cannot be blank"))
      }
      return
    }
    viewModelScope.launch {
      dao.renameStudyAi(id, trimmed)
      _events.emit(StudyAiUiEvent.Message("Renamed to $trimmed"))
    }
  }

  fun deleteResult(entity: StudyAiEntity) {
    viewModelScope.launch {
      pendingUndoEntity = entity
      dao.deleteStudyAiById(entity.id)
      _events.emit(StudyAiUiEvent.DeletedWithUndo(entity.fileName))
    }
  }

  fun undoDelete() {
    val snapshot = pendingUndoEntity ?: return
    pendingUndoEntity = null
    viewModelScope.launch {
      dao.insertStudyAi(snapshot)
      _events.emit(StudyAiUiEvent.Message("Restored ${snapshot.fileName}"))
    }
  }

  fun onDeleteSnackbarDismissed() {
    pendingUndoEntity = null
  }

  companion object {
    fun factory(application: Application): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          val db = UniPlannerDatabase.getInstance(application)
          val repo = StudyAiRepository(application)
          return StudyAiViewModel(db.studyAiDao(), db.subjectDao(), repo) as T
        }
      }
  }
}
