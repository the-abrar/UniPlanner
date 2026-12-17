package com.example

import android.app.Application
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.UserPreferencesManager
import com.example.ui.components.PlanRevisionSheet
import com.example.ui.components.PeachCanvasBackground
import com.example.ui.components.UniBottomBar
import com.example.ui.components.UniNavTab
import com.example.ui.components.rememberShouldReduceMotion
import com.example.ui.screens.DeadlinesScreen
import com.example.ui.screens.FocusScreen
import com.example.ui.screens.FocusTopicRequest
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudyAiScreen
import com.example.ui.screens.SubjectsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.UpdatesScreen
import com.example.ui.screens.UniMailDebugScreen
import com.example.ui.viewmodel.DeadlinesUiState
import com.example.ui.theme.UniPlannerTheme
import com.example.ui.viewmodel.DeadlinesUiEvent
import com.example.ui.viewmodel.DeadlinesViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.StudyAiUiEvent
import com.example.ui.viewmodel.StudyAiViewModel
import com.example.ui.viewmodel.SubjectUiEvent
import com.example.ui.viewmodel.SubjectsUiState
import com.example.ui.viewmodel.SubjectsViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // Configure Firebase App Check with launch intent before any UI or Firebase calls
    configureAppCheck(this, intent)

    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
    )

    setContent {
      val context = LocalContext.current
      val prefsManager = remember { UserPreferencesManager(context) }
      val onboardingCompleted by prefsManager.onboardingCompleted.collectAsStateWithLifecycle(initialValue = true)
      val storedDarkMode by prefsManager.darkMode.collectAsStateWithLifecycle(initialValue = false)
      val storedReduceMotion by prefsManager.reduceMotion.collectAsStateWithLifecycle(initialValue = false)
      val storedHaptics by prefsManager.hapticsEnabled.collectAsStateWithLifecycle(initialValue = true)
      val scope = rememberCoroutineScope()

      var darkTheme by remember { mutableStateOf(false) }
      var userReduceMotion by remember { mutableStateOf(false) }
      var hapticsEnabled by remember { mutableStateOf(true) }

      LaunchedEffect(storedDarkMode, storedReduceMotion, storedHaptics) {
        darkTheme = storedDarkMode
        userReduceMotion = storedReduceMotion
        hapticsEnabled = storedHaptics
      }

      LaunchedEffect(darkTheme) {
        if (darkTheme) {
          enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
          )
        } else {
          enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
          )
        }
      }

      UniPlannerTheme(darkTheme = darkTheme) {
        if (!onboardingCompleted) {
          OnboardingScreen(
            onFinishOnboarding = {
              scope.launch { prefsManager.setOnboardingCompleted(true) }
            },
            reduceMotion = rememberShouldReduceMotion(userReduceMotion),
          )
        } else {
          UniPlannerAppRoot(
            prefsManager = prefsManager,
            darkTheme = darkTheme,
            onToggleDarkTheme = { enabled ->
              scope.launch { prefsManager.setDarkMode(enabled) }
            },
            userReduceMotion = userReduceMotion,
            onToggleReduceMotion = { enabled ->
              scope.launch { prefsManager.setReduceMotion(enabled) }
            },
            hapticsEnabled = hapticsEnabled,
            onToggleHaptics = { enabled ->
              scope.launch { prefsManager.setHapticsEnabled(enabled) }
            },
          )
        }
      }
    }
  }
}

@Composable
fun UniPlannerAppRoot(
  prefsManager: UserPreferencesManager,
  darkTheme: Boolean,
  onToggleDarkTheme: (Boolean) -> Unit,
  userReduceMotion: Boolean,
  onToggleReduceMotion: (Boolean) -> Unit,
  hapticsEnabled: Boolean,
  onToggleHaptics: (Boolean) -> Unit,
) {
  val context = LocalContext.current
  val application = context.applicationContext as Application

  val mainViewModel: MainViewModel = viewModel(
    factory = MainViewModel.factory(application)
  )
  val newsList by mainViewModel.newsList.collectAsStateWithLifecycle()
  val unreadCount by mainViewModel.unreadCount.collectAsStateWithLifecycle()
  val isRefreshing by mainViewModel.isRefreshing.collectAsStateWithLifecycle()
  val lmsIcalUrl by mainViewModel.lmsIcalUrl.collectAsStateWithLifecycle()
  val studyMinutesToday by prefsManager.studyMinutesToday.collectAsStateWithLifecycle(initialValue = 0)

  val subjectsViewModel: SubjectsViewModel = viewModel(
    factory = SubjectsViewModel.factory(application)
  )
  val subjectsUiState by subjectsViewModel.uiState.collectAsStateWithLifecycle()
  val selectedSubjectId by subjectsViewModel.selectedSubjectId.collectAsStateWithLifecycle()

  val deadlinesViewModel: DeadlinesViewModel = viewModel(
    factory = DeadlinesViewModel.factory(application)
  )
  val deadlinesUiState by deadlinesViewModel.uiState.collectAsStateWithLifecycle()

  val studyAiViewModel: StudyAiViewModel = viewModel(
    factory = StudyAiViewModel.factory(application)
  )
  val studyAiResultsUiState by studyAiViewModel.resultsUiState.collectAsStateWithLifecycle()
  val studyAiFilterSubjectId by studyAiViewModel.selectedSubjectFilterId.collectAsStateWithLifecycle()
  val studyAiGenerationState by studyAiViewModel.generationState.collectAsStateWithLifecycle()
  val studyAiAskNotesAnswer by studyAiViewModel.askNotesAnswer.collectAsStateWithLifecycle()
  var openStudyAiResultId by rememberSaveable { mutableStateOf<Long?>(null) }
  var openStudyAiQuizTab by rememberSaveable { mutableStateOf(false) }

  var selectedTab by rememberSaveable { mutableStateOf(UniNavTab.Today) }
  var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
  var showUpdatesScreen by rememberSaveable { mutableStateOf(false) }
  var showUniMailDebugScreen by rememberSaveable { mutableStateOf(false) }
  var showRevisionPlannerSheet by rememberSaveable { mutableStateOf(false) }
  var revisionPlannerSubjectId by rememberSaveable { mutableStateOf<Long?>(null) }
  var pendingFocusTopic by remember { mutableStateOf<FocusTopicRequest?>(null) }
  val reduceMotion = rememberShouldReduceMotion(userReduceMotion)
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val haptics = LocalHapticFeedback.current

  LaunchedEffect(subjectsViewModel) {
    subjectsViewModel.events.collect { event ->
      when (event) {
        is SubjectUiEvent.DeletedWithUndo -> {
          snackbarHostState.currentSnackbarData?.dismiss()
          val result = snackbarHostState.showSnackbar(
            message = "Deleted ${event.subjectName}",
            actionLabel = "Undo",
            withDismissAction = true,
            duration = SnackbarDuration.Long,
          )
          if (result == SnackbarResult.ActionPerformed) {
            subjectsViewModel.undoDelete()
          } else {
            subjectsViewModel.onDeleteSnackbarDismissed()
          }
        }
        is SubjectUiEvent.Message -> {
          snackbarHostState.currentSnackbarData?.dismiss()
          snackbarHostState.showSnackbar(event.text)
        }
      }
    }
  }

  LaunchedEffect(deadlinesViewModel) {
    deadlinesViewModel.events.collect { event ->
      when (event) {
        is DeadlinesUiEvent.DeletedWithUndo -> {
          snackbarHostState.currentSnackbarData?.dismiss()
          val result = snackbarHostState.showSnackbar(
            message = "Deleted ${event.deadlineTitle}",
            actionLabel = "Undo",
            withDismissAction = true,
            duration = SnackbarDuration.Long,
          )
          if (result == SnackbarResult.ActionPerformed) {
            deadlinesViewModel.undoDelete()
          } else {
            deadlinesViewModel.onDeleteSnackbarDismissed()
          }
        }
        is DeadlinesUiEvent.Message -> {
          snackbarHostState.currentSnackbarData?.dismiss()
          snackbarHostState.showSnackbar(event.text)
        }
      }
    }
  }

  LaunchedEffect(studyAiViewModel) {
    studyAiViewModel.events.collect { event ->
      when (event) {
        is StudyAiUiEvent.DeletedWithUndo -> {
          snackbarHostState.currentSnackbarData?.dismiss()
          val result = snackbarHostState.showSnackbar(
            message = "Deleted ${event.title}",
            actionLabel = "Undo",
            withDismissAction = true,
            duration = SnackbarDuration.Long,
          )
          if (result == SnackbarResult.ActionPerformed) {
            studyAiViewModel.undoDelete()
          } else {
            studyAiViewModel.onDeleteSnackbarDismissed()
          }
        }
        is StudyAiUiEvent.OpenResult -> {
          openStudyAiResultId = event.resultId
          openStudyAiQuizTab = event.openQuizTab
        }
        is StudyAiUiEvent.Message -> {
          snackbarHostState.currentSnackbarData?.dismiss()
          snackbarHostState.showSnackbar(event.text)
        }
      }
    }
  }

  if (showUniMailDebugScreen) {
    BackHandler {
      showUniMailDebugScreen = false
    }
  } else if (showUpdatesScreen) {
    BackHandler {
      showUpdatesScreen = false
    }
  } else if (showSettingsScreen) {
    BackHandler {
      showSettingsScreen = false
    }
  } else if (selectedTab != UniNavTab.Today) {
    BackHandler {
      selectedTab = UniNavTab.Today
    }
  }

  val selectTab: (UniNavTab) -> Unit = { tab ->
    if (tab != selectedTab && hapticsEnabled) {
      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    selectedTab = tab
    showSettingsScreen = false
    showUpdatesScreen = false
    showUniMailDebugScreen = false
  }

  val showBellScreen: () -> Unit = {
    showUpdatesScreen = true
    showUniMailDebugScreen = false
  }

  val showMessage: (String) -> Unit = { message ->
    scope.launch {
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar(message)
    }
  }

  val startFocusFromTopic: (String, String) -> Unit = { subjectCode, topicTitle ->
    subjectsViewModel.selectSubject(null)
    pendingFocusTopic = FocusTopicRequest(
      subjectCode = subjectCode,
      topicTitle = topicTitle,
      autoStart = true,
    )
    selectTab(UniNavTab.Focus)
  }

  val openRevisionPlanner: (Long?) -> Unit = { subjectId ->
    subjectsViewModel.selectSubject(null)
    revisionPlannerSubjectId = subjectId
    showRevisionPlannerSheet = true
  }

  val subjectCount = (subjectsUiState as? SubjectsUiState.Success)?.subjects?.size ?: 0

  PeachCanvasBackground {
    Box(modifier = Modifier.fillMaxSize()) {
      if (showUniMailDebugScreen && BuildConfig.DEBUG) {
        UniMailDebugScreen(
          onBack = { showUniMailDebugScreen = false },
          onShowMessage = showMessage,
          reduceMotion = reduceMotion,
        )
      } else if (showUpdatesScreen) {
        UpdatesScreen(
          newsList = newsList,
          isRefreshing = isRefreshing,
          onRefresh = { mainViewModel.refreshNews() },
          onArticleClick = { article ->
            mainViewModel.markArticleRead(article.id)
          },
          onBack = { showUpdatesScreen = false },
          reduceMotion = reduceMotion,
        )
      } else if (showSettingsScreen) {
        SettingsScreen(
          darkTheme = darkTheme,
          onToggleDarkTheme = onToggleDarkTheme,
          reduceMotion = userReduceMotion,
          onToggleReduceMotion = onToggleReduceMotion,
          hapticsEnabled = hapticsEnabled,
          onToggleHaptics = onToggleHaptics,
          lmsIcalUrl = lmsIcalUrl,
          onSaveLmsUrl = mainViewModel::saveLmsUrl,
          onSyncLms = {
            val firstSubId = (subjectsUiState as? SubjectsUiState.Success)?.subjects?.firstOrNull()?.subject?.id ?: 1L
            mainViewModel.syncLmsCalendar(firstSubId) { msg -> showMessage(msg) }
          },
          onShowMessage = showMessage,
          onBack = { showSettingsScreen = false },
          onBellClick = showBellScreen,
          onOpenDebugLogs = {
            if (BuildConfig.DEBUG) {
              showUniMailDebugScreen = true
            }
          },
          hasBadge = unreadCount > 0,
        )
      } else {
        when (selectedTab) {
          UniNavTab.Today -> {
            TodayScreen(
              deadlinesState = deadlinesUiState,
              subjectCount = subjectCount,
              studyMinutesToday = studyMinutesToday,
              onToggleDeadlineCompleted = deadlinesViewModel::toggleCompleted,
              onOpenSettings = { showSettingsScreen = true },
              onOpenDeadlines = { selectTab(UniNavTab.Deadlines) },
              onOpenFocus = { selectTab(UniNavTab.Focus) },
              onOpenSubjects = { selectTab(UniNavTab.Subjects) },
              onStartRevisionFocus = startFocusFromTopic,
              onOpenRevisionPlanner = { openRevisionPlanner(null) },
              onBellClick = showBellScreen,
              hasBadge = unreadCount > 0,
              reduceMotion = reduceMotion,
            )
          }
          UniNavTab.Deadlines -> {
            DeadlinesScreen(
              deadlinesState = deadlinesUiState,
              subjectsState = subjectsUiState,
              onSaveDeadline = deadlinesViewModel::saveDeadline,
              onToggleCompleted = deadlinesViewModel::toggleCompleted,
              onDeleteDeadline = deadlinesViewModel::deleteDeadline,
              onShowMessage = showMessage,
              onBack = { selectTab(UniNavTab.Today) },
              onBellClick = showBellScreen,
              hasBadge = unreadCount > 0,
              reduceMotion = reduceMotion,
            )
          }
          UniNavTab.StudyAi -> {
            StudyAiScreen(
              resultsState = studyAiResultsUiState,
              subjectsState = subjectsUiState,
              selectedSubjectFilterId = studyAiFilterSubjectId,
              generationState = studyAiGenerationState,
              askNotesAnswer = studyAiAskNotesAnswer,
              openResultRequestId = openStudyAiResultId,
              openResultQuizTab = openStudyAiQuizTab,
              onConsumeOpenResultRequest = {
                openStudyAiResultId = null
                openStudyAiQuizTab = false
              },
              onSelectSubjectFilter = studyAiViewModel::selectSubjectFilter,
              onAnalyzePdf = studyAiViewModel::analyzePdf,
              onAskNotesFromPdf = studyAiViewModel::askNotesFromPdf,
              onClearAskNotesAnswer = studyAiViewModel::clearAskNotesAnswer,
              onRecordQuizScore = studyAiViewModel::recordQuizScore,
              onUpdateFlashcardStatus = studyAiViewModel::updateFlashcardStatus,
              onAddWeakTopicFromQuiz = studyAiViewModel::addWeakTopicFromQuiz,
              onCancelAnalysis = studyAiViewModel::cancelAnalysis,
              onDismissGenerationState = studyAiViewModel::dismissGenerationState,
              onRenameResult = studyAiViewModel::renameResult,
              onDeleteResult = studyAiViewModel::deleteResult,
              onOpenSubjects = { selectTab(UniNavTab.Subjects) },
              onStartTopicFocus = startFocusFromTopic,
              onOpenRevisionPlanner = openRevisionPlanner,
              onShowMessage = showMessage,
              onBack = { selectTab(UniNavTab.Today) },
              onBellClick = showBellScreen,
              hasBadge = unreadCount > 0,
              reduceMotion = reduceMotion,
            )
          }
          UniNavTab.Focus -> {
            FocusScreen(
              subjectsState = subjectsUiState,
              studyMinutesToday = studyMinutesToday,
              focusTopicRequest = pendingFocusTopic,
              onConsumeFocusTopicRequest = { pendingFocusTopic = null },
              onSessionCompleted = { mins ->
                scope.launch { prefsManager.addStudyMinutes(mins) }
              },
              onBack = { selectTab(UniNavTab.Today) },
              onBellClick = showBellScreen,
              hasBadge = unreadCount > 0,
              reduceMotion = reduceMotion,
            )
          }
          UniNavTab.Subjects -> {
            SubjectsScreen(
              uiState = subjectsUiState,
              selectedSubjectId = selectedSubjectId,
              onSelectSubject = subjectsViewModel::selectSubject,
              onSaveSubject = subjectsViewModel::saveSubject,
              onUpdateNotes = subjectsViewModel::updateNotes,
              onDeleteSubject = subjectsViewModel::deleteSubject,
              onAddWeakTopic = subjectsViewModel::addWeakTopic,
              onToggleWeakTopic = subjectsViewModel::toggleWeakTopic,
              onDeleteWeakTopic = subjectsViewModel::deleteWeakTopic,
              onAddPhotoFromPicker = subjectsViewModel::addPhotoFromPicker,
              onPrepareCameraCapture = subjectsViewModel::prepareCameraCapture,
              onSaveCapturedPhoto = subjectsViewModel::saveCapturedPhoto,
              onDeletePhoto = subjectsViewModel::deletePhoto,
              onOpenStudyAiForSubject = { subId ->
                subjectsViewModel.selectSubject(null)
                studyAiViewModel.selectSubjectFilter(subId)
                selectTab(UniNavTab.StudyAi)
              },
              onStartTopicFocus = startFocusFromTopic,
              onOpenRevisionPlanner = { subId -> openRevisionPlanner(subId) },
              onShowMessage = showMessage,
              onBack = { selectTab(UniNavTab.Today) },
              onBellClick = showBellScreen,
              hasBadge = unreadCount > 0,
              reduceMotion = reduceMotion,
            )
          }
        }
      }

      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(bottom = 92.dp, start = 16.dp, end = 16.dp),
      )

      if (!showSettingsScreen && !showUpdatesScreen && !showUniMailDebugScreen) {
        UniBottomBar(
          selectedTab = selectedTab,
          onSelectTab = selectTab,
          reduceMotion = reduceMotion,
          modifier = Modifier.align(Alignment.BottomCenter),
        )
      }

      if (showRevisionPlannerSheet) {
        val subjectsList = (subjectsUiState as? SubjectsUiState.Success)?.subjects.orEmpty()
        val deadlinesList = (deadlinesUiState as? DeadlinesUiState.Success)?.items?.map { it.deadline }.orEmpty()
        PlanRevisionSheet(
          subjectsWithDetails = subjectsList,
          existingDeadlines = deadlinesList,
          initialSubjectId = revisionPlannerSubjectId,
          onDismiss = { showRevisionPlannerSheet = false },
          onConfirmAddSessions = { confirmed ->
            deadlinesViewModel.confirmRevisionPlan(confirmed)
          },
          onOpenSubjects = {
            showRevisionPlannerSheet = false
            selectTab(UniNavTab.Subjects)
          },
        )
      }
    }
  }
}
