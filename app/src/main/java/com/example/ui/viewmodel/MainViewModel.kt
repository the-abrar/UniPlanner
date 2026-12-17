package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserPreferencesManager
import com.example.data.repository.UniversityUpdatesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
  private val updatesRepo = UniversityUpdatesRepository(application)
  private val prefsManager = UserPreferencesManager(application)

  val newsList = updatesRepo.newsFlow.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = emptyList(),
  )

  val unreadCount = updatesRepo.unreadNewsCountFlow.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = 0,
  )

  val lmsIcalUrl = prefsManager.lmsIcalUrl.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = "",
  )

  private val _isRefreshing = MutableStateFlow(false)
  val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

  init {
    refreshNews()
  }

  fun refreshNews() {
    viewModelScope.launch {
      _isRefreshing.value = true
      updatesRepo.fetchAndCacheNews()
      _isRefreshing.value = false
    }
  }

  fun saveLmsUrl(url: String) {
    viewModelScope.launch {
      prefsManager.setLmsIcalUrl(url)
    }
  }

  fun syncLmsCalendar(defaultSubjectId: Long, onResult: (String) -> Unit) {
    viewModelScope.launch {
      val url = lmsIcalUrl.value
      if (url.isBlank()) {
        onResult("Please enter a valid iCal URL first")
        return@launch
      }
      val result = updatesRepo.syncIcalCalendar(url, defaultSubjectId)
      if (result.isSuccess) {
        onResult("Successfully synced ${result.getOrNull()} LMS events!")
      } else {
        onResult("Sync failed: ${result.exceptionOrNull()?.message ?: "Unknown error"}")
      }
    }
  }

  fun markArticleRead(articleId: String) {
    viewModelScope.launch {
      updatesRepo.markNewsRead(articleId)
    }
  }

  companion object {
    fun factory(application: Application): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return MainViewModel(application) as T
        }
      }
  }
}
