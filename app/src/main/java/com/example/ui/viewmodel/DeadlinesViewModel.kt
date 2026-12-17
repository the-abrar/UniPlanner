package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.DeadlineEntity
import com.example.data.local.DeadlineWithSubject
import com.example.data.local.UniPlannerDatabase
import com.example.data.repository.DeadlineRepository
import com.example.data.repository.SuggestedRevisionSession
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import com.example.reminders.DeadlineReminderScheduler

sealed interface DeadlinesUiState {
  data object Loading : DeadlinesUiState
  data class Success(val items: List<DeadlineWithSubject>) : DeadlinesUiState
  data class Error(val message: String) : DeadlinesUiState
}

sealed interface DeadlinesUiEvent {
  data class DeletedWithUndo(val deadlineTitle: String) : DeadlinesUiEvent
  data class Message(val text: String) : DeadlinesUiEvent
}

class DeadlinesViewModel(
  private val repository: DeadlineRepository,
  private val application: Application,
) : ViewModel() {

  val uiState: StateFlow<DeadlinesUiState> =
    repository.observeDeadlines()
      .map<List<DeadlineWithSubject>, DeadlinesUiState> { DeadlinesUiState.Success(it) }
      .catch { emit(DeadlinesUiState.Error(it.message ?: "Could not load deadlines")) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DeadlinesUiState.Loading,
      )

  private val _events = MutableSharedFlow<DeadlinesUiEvent>()
  val events: SharedFlow<DeadlinesUiEvent> = _events.asSharedFlow()

  private var pendingUndoSnapshot: DeadlineEntity? = null

  fun saveDeadline(
    existingId: Long? = null,
    title: String,
    subjectId: Long,
    typeKey: String,
    dueDateEpochMillis: Long,
    priorityKey: String,
  ) {
    if (title.isBlank()) {
      viewModelScope.launch {
        _events.emit(DeadlinesUiEvent.Message("Please enter a deadline title"))
      }
      return
    }
    if (subjectId <= 0L) {
      viewModelScope.launch {
        _events.emit(DeadlinesUiEvent.Message("Please select a valid subject"))
      }
      return
    }
    viewModelScope.launch {
      runCatching {
        val savedId = repository.saveDeadline(
          existingId = existingId,
          title = title,
          subjectId = subjectId,
          typeKey = typeKey,
          dueDateEpochMillis = dueDateEpochMillis,
          priorityKey = priorityKey,
        )
        val database = UniPlannerDatabase.getInstance(application)
        val item = database.deadlineDao().getDeadlineWithSubjectOnce(savedId)
        if (item != null) {
          DeadlineReminderScheduler.scheduleRemindersForDeadline(application, item)
        }
      }.onFailure {
        _events.emit(DeadlinesUiEvent.Message("Failed to save deadline"))
      }
    }
  }

  fun confirmRevisionPlan(sessions: List<SuggestedRevisionSession>) {
    if (sessions.isEmpty()) return
    viewModelScope.launch {
      runCatching {
        val database = UniPlannerDatabase.getInstance(application)
        sessions.forEach { session ->
          val savedId = repository.saveDeadline(
            existingId = null,
            title = session.title,
            subjectId = session.subjectId,
            typeKey = "Revision",
            dueDateEpochMillis = session.scheduledAtMillis,
            priorityKey = session.priorityKey,
          )
          val item = database.deadlineDao().getDeadlineWithSubjectOnce(savedId)
          if (item != null) {
            DeadlineReminderScheduler.scheduleRemindersForDeadline(application, item)
          }
        }
        _events.emit(
          DeadlinesUiEvent.Message(
            "Added ${sessions.size} revision ${if (sessions.size == 1) "session" else "sessions"}",
          ),
        )
      }.onFailure {
        _events.emit(DeadlinesUiEvent.Message("Failed to save revision plan"))
      }
    }
  }

  fun toggleCompleted(deadlineId: Long, completed: Boolean) {
    viewModelScope.launch {
      repository.setCompleted(deadlineId, completed)
      val database = UniPlannerDatabase.getInstance(application)
      val item = database.deadlineDao().getDeadlineWithSubjectOnce(deadlineId)
      if (item != null) {
        if (completed) {
          DeadlineReminderScheduler.cancelRemindersForDeadline(application, deadlineId)
        } else {
          DeadlineReminderScheduler.scheduleRemindersForDeadline(application, item)
        }
      }
    }
  }

  fun deleteDeadline(deadlineId: Long) {
    viewModelScope.launch {
      DeadlineReminderScheduler.cancelRemindersForDeadline(application, deadlineId)
      val snapshot = repository.deleteDeadlineWithSnapshot(deadlineId)
      if (snapshot != null) {
        pendingUndoSnapshot = snapshot
        _events.emit(DeadlinesUiEvent.DeletedWithUndo(snapshot.title))
      }
    }
  }

  fun undoDelete() {
    val snapshot = pendingUndoSnapshot ?: return
    pendingUndoSnapshot = null
    viewModelScope.launch {
      val restoredId = repository.restoreDeadline(snapshot)
      val database = UniPlannerDatabase.getInstance(application)
      val item = database.deadlineDao().getDeadlineWithSubjectOnce(restoredId)
      if (item != null) {
        DeadlineReminderScheduler.scheduleRemindersForDeadline(application, item)
      }
    }
  }

  fun onDeleteSnackbarDismissed() {
    pendingUndoSnapshot = null
  }

  companion object {
    fun factory(application: Application): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          val db = UniPlannerDatabase.getInstance(application)
          val repo = DeadlineRepository(db.deadlineDao())
          return DeadlinesViewModel(repo, application) as T
        }
      }
  }
}
