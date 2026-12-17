package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.PhotoStorage
import com.example.data.local.SubjectPhotoEntity
import com.example.data.local.SubjectWithDetails
import com.example.data.local.UniPlannerDatabase
import com.example.data.repository.SubjectRepository
import java.io.File
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SubjectsUiState {
  data object Loading : SubjectsUiState
  data class Success(val subjects: List<SubjectWithDetails>) : SubjectsUiState
  data class Error(val message: String) : SubjectsUiState
}

sealed interface SubjectUiEvent {
  data class DeletedWithUndo(val subjectName: String) : SubjectUiEvent
  data class Message(val text: String) : SubjectUiEvent
}

class SubjectsViewModel(
  private val repository: SubjectRepository,
) : ViewModel() {

  private val _reloadTrigger = MutableStateFlow(0)

  val uiState: StateFlow<SubjectsUiState> =
    repository.observeSubjects()
      .map<List<SubjectWithDetails>, SubjectsUiState> { SubjectsUiState.Success(it) }
      .catch { emit(SubjectsUiState.Error(it.message ?: "Could not load subjects")) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SubjectsUiState.Loading,
      )

  private val _selectedSubjectId = MutableStateFlow<Long?>(null)
  val selectedSubjectId: StateFlow<Long?> = _selectedSubjectId.asStateFlow()

  private val _events = MutableSharedFlow<SubjectUiEvent>()
  val events: SharedFlow<SubjectUiEvent> = _events.asSharedFlow()

  private var pendingUndoSnapshot: SubjectWithDetails? = null

  fun selectSubject(subjectId: Long?) {
    _selectedSubjectId.value = subjectId
  }

  fun saveSubject(
    existingId: Long? = null,
    code: String,
    name: String,
    paletteKey: String,
    iconKey: String,
    notes: String,
  ) {
    if (name.isBlank()) {
      viewModelScope.launch {
        _events.emit(SubjectUiEvent.Message("Please enter a subject name"))
      }
      return
    }
    viewModelScope.launch {
      runCatching {
        repository.saveSubject(
          existingId = existingId,
          code = if (code.isBlank()) name.take(6).uppercase() else code,
          name = name,
          paletteKey = paletteKey,
          iconKey = iconKey,
          notes = notes,
        )
      }.onFailure {
        _events.emit(SubjectUiEvent.Message("Failed to save subject"))
      }
    }
  }

  fun updateNotes(subjectId: Long, notes: String) {
    viewModelScope.launch {
      repository.updateNotes(subjectId, notes)
    }
  }

  fun deleteSubject(subjectId: Long) {
    viewModelScope.launch {
      val previous = pendingUndoSnapshot
      if (previous != null) {
        repository.discardDeletedPhotos(previous)
      }
      val snapshot = repository.deleteSubjectWithSnapshot(subjectId)
      if (snapshot != null) {
        if (_selectedSubjectId.value == subjectId) {
          _selectedSubjectId.value = null
        }
        pendingUndoSnapshot = snapshot
        _events.emit(SubjectUiEvent.DeletedWithUndo(snapshot.subject.name))
      }
    }
  }

  fun undoDelete() {
    val snapshot = pendingUndoSnapshot ?: return
    pendingUndoSnapshot = null
    viewModelScope.launch {
      repository.restoreSubject(snapshot)
    }
  }

  fun onDeleteSnackbarDismissed() {
    val snapshot = pendingUndoSnapshot ?: return
    pendingUndoSnapshot = null
    viewModelScope.launch {
      repository.discardDeletedPhotos(snapshot)
    }
  }

  fun addWeakTopic(subjectId: Long, title: String) {
    if (title.isBlank()) return
    viewModelScope.launch {
      repository.addWeakTopic(subjectId, title)
    }
  }

  fun toggleWeakTopic(topicId: Long, revised: Boolean) {
    viewModelScope.launch {
      repository.setWeakTopicRevised(topicId, revised)
    }
  }

  fun deleteWeakTopic(topicId: Long) {
    viewModelScope.launch {
      repository.deleteWeakTopic(topicId)
    }
  }

  fun addPhotoFromPicker(subjectId: Long, uri: Uri) {
    viewModelScope.launch {
      val ok = repository.addPhotoFromPickerUri(subjectId, uri)
      if (!ok) {
        _events.emit(SubjectUiEvent.Message("Could not import selected photo"))
      }
    }
  }

  fun prepareCameraCapture(): Pair<File, Uri>? = repository.prepareCameraCapture()

  fun saveCapturedPhoto(subjectId: Long, tempFile: File) {
    viewModelScope.launch {
      val ok = repository.saveCapturedPhoto(subjectId, tempFile)
      if (!ok) {
        _events.emit(SubjectUiEvent.Message("Could not save captured photo"))
      }
    }
  }

  fun deletePhoto(photo: SubjectPhotoEntity) {
    viewModelScope.launch {
      repository.deletePhoto(photo)
    }
  }

  fun retry() {
    _reloadTrigger.value += 1
  }

  companion object {
    fun factory(application: Application): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          val db = UniPlannerDatabase.getInstance(application)
          val storage = PhotoStorage(application)
          val repo = SubjectRepository(db.subjectDao(), storage)
          return SubjectsViewModel(repo) as T
        }
      }
  }
}
