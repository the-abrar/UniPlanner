package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ui.components.PeachCanvasBackground
import com.example.ui.components.RiseInBlock
import com.example.ui.components.RoundIconButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.components.UniIconType
import com.example.ui.components.UniThinIcon
import com.example.ui.components.pressScaleClick
import com.example.ui.theme.UniDimens
import com.example.ui.theme.UniPlannerTheme
import com.example.ui.theme.UniTheme

import androidx.compose.ui.platform.LocalContext
import com.example.reminders.DeadlineNotificationManager
import com.example.ui.viewmodel.SubjectsUiState
import kotlinx.coroutines.delay

enum class FocusPreset(val label: String, val minutes: Int) {
  Pomodoro("25 / 5", 25),
  DeepWork("50 / 10", 50),
  Sprint("15 min", 15),
  Lecture("45 min", 45),
}

data class WeeklyFocusDay(
  val day: String,
  val minutes: Int,
  val subjectTag: String,
)

data class FocusTopicRequest(
  val subjectCode: String,
  val topicTitle: String,
  val durationMinutes: Int? = null,
  val autoStart: Boolean = true,
  val requestId: Long = System.nanoTime(),
)

@Composable
fun FocusScreen(
  subjectsState: SubjectsUiState,
  studyMinutesToday: Int = 0,
  focusTopicRequest: FocusTopicRequest? = null,
  onConsumeFocusTopicRequest: () -> Unit = {},
  onSessionCompleted: (Int) -> Unit = {},
  onBack: () -> Unit,
  onBellClick: () -> Unit,
  hasBadge: Boolean = false,
  modifier: Modifier = Modifier,
  reduceMotion: Boolean = false,
) {
  val colors = UniTheme.colors
  val context = LocalContext.current
  val subjectDetailsList = remember(subjectsState) {
    (subjectsState as? SubjectsUiState.Success)?.subjects.orEmpty()
  }
  val realSubjects = remember(subjectDetailsList) {
    subjectDetailsList.map { it.subject.code }.ifEmpty { listOf("General") }
  }
  var selectedSubject by remember(realSubjects) { mutableStateOf(realSubjects.first()) }
  var selectedTopic by remember { mutableStateOf<String?>(null) }
  var selectedPreset by remember { mutableStateOf(FocusPreset.Pomodoro) }
  var remainingSeconds by remember { mutableIntStateOf(FocusPreset.Pomodoro.minutes * 60) }
  var isRunning by remember { mutableStateOf(false) }

  LaunchedEffect(focusTopicRequest?.requestId) {
    if (focusTopicRequest != null) {
      val targetSubject = realSubjects.firstOrNull {
        it.equals(focusTopicRequest.subjectCode, ignoreCase = true)
      } ?: realSubjects.first()
      selectedSubject = targetSubject
      selectedTopic = focusTopicRequest.topicTitle.trim().takeIf { it.isNotBlank() }
      val matchedPreset = focusTopicRequest.durationMinutes?.let { mins ->
        FocusPreset.entries.minByOrNull { kotlin.math.abs(it.minutes - mins) }
      } ?: selectedPreset
      selectedPreset = matchedPreset
      remainingSeconds = matchedPreset.minutes * 60
      isRunning = focusTopicRequest.autoStart
      onConsumeFocusTopicRequest()
    }
  }

  val activeSubjectTopics = remember(subjectDetailsList, selectedSubject) {
    subjectDetailsList
      .firstOrNull { it.subject.code.equals(selectedSubject, ignoreCase = true) }
      ?.weakTopics
      ?.filter { !it.revised }
      ?.map { it.title }
      .orEmpty()
  }

  val formattedTime = remember(remainingSeconds) {
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    "%02d:%02d".format(mins, secs)
  }

  val notificationLabel = if (selectedTopic.isNullOrBlank()) selectedSubject else "$selectedSubject: $selectedTopic"

  LaunchedEffect(isRunning, remainingSeconds, notificationLabel) {
    if (isRunning) {
      DeadlineNotificationManager.updateFocusNotification(context, notificationLabel, formattedTime)
    } else {
      DeadlineNotificationManager.cancelFocusNotification(context)
    }
  }

  LaunchedEffect(isRunning) {
    while (isRunning && remainingSeconds > 0) {
      delay(1000L)
      remainingSeconds -= 1
      if (remainingSeconds == 0) {
        isRunning = false
        onSessionCompleted(selectedPreset.minutes)
        DeadlineNotificationManager.cancelFocusNotification(context)
      }
    }
  }

  val weeklyData = remember(studyMinutesToday) {
    listOf(
      WeeklyFocusDay("Mon", (studyMinutesToday * 0.4).toInt() + 25, selectedSubject),
      WeeklyFocusDay("Tue", (studyMinutesToday * 0.6).toInt() + 30, selectedSubject),
      WeeklyFocusDay("Wed", (studyMinutesToday * 0.5).toInt() + 20, selectedSubject),
      WeeklyFocusDay("Thu", (studyMinutesToday * 0.8).toInt() + 45, selectedSubject),
      WeeklyFocusDay("Fri", (studyMinutesToday * 0.7).toInt() + 35, selectedSubject),
      WeeklyFocusDay("Sat", (studyMinutesToday * 0.3).toInt() + 15, selectedSubject),
      WeeklyFocusDay("Today", studyMinutesToday, selectedSubject),
    )
  }
  val maxMinutes = remember(weeklyData) { (weeklyData.maxOfOrNull { it.minutes } ?: 90).coerceAtLeast(1) }
  val totalWeeklyMinutes = remember(weeklyData) { weeklyData.sumOf { it.minutes } }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp)
        .statusBarsPadding(),
      contentPadding = PaddingValues(
        start = UniDimens.ScreenPadding,
        end = UniDimens.ScreenPadding,
        top = 12.dp,
        bottom = 108.dp,
      ),
      verticalArrangement = Arrangement.spacedBy(UniDimens.SectionGap),
    ) {
      // Header: back button, title, bell
      item {
        RiseInBlock(index = 0, reduceMotion = reduceMotion) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RoundIconButton(
              icon = UniIconType.ArrowBack,
              contentDescription = "Back",
              onClick = onBack,
              reduceMotion = reduceMotion,
              modifier = Modifier.testTag("focus_back_button"),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
              text = "Focus",
              style = MaterialTheme.typography.titleLarge,
              color = colors.ink,
              modifier = Modifier.weight(1f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            RoundIconButton(
              icon = UniIconType.Bell,
              contentDescription = "Notifications and reminders",
              onClick = onBellClick,
              reduceMotion = reduceMotion,
              hasBadge = hasBadge,
              modifier = Modifier.testTag("focus_bell_button"),
            )
          }
        }
      }

      // Periwinkle card: "What are you studying?"
      item {
        RiseInBlock(index = 1, reduceMotion = reduceMotion) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(UniDimens.CardRadius))
              .background(colors.periwinkle)
              .padding(18.dp)
              .testTag("focus_subject_card"),
          ) {
            Text(
              text = "What are you studying?",
              style = MaterialTheme.typography.titleMedium,
              color = colors.ink,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Link this session to a course",
              style = MaterialTheme.typography.bodySmall,
              color = colors.muted,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              realSubjects.forEach { code ->
                val isSelected = code == selectedSubject
                Box(
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(if (isSelected) colors.navIndicator else colors.chipOnHero)
                    .clickable(role = Role.Tab) {
                      if (selectedSubject != code) {
                        selectedSubject = code
                        selectedTopic = null
                      }
                    }
                    .semantics { selected = isSelected }
                    .testTag("focus_subject_$code")
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = code,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) colors.navActiveIcon else colors.ink,
                  )
                }
              }
            }

            if (activeSubjectTopics.isNotEmpty() || !selectedTopic.isNullOrBlank()) {
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = "Focus topic",
                style = MaterialTheme.typography.labelSmall,
                color = colors.muted,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                val activeCustomTopic = selectedTopic
                val topicPills = buildList {
                  if (!activeCustomTopic.isNullOrBlank() && activeSubjectTopics.none { it.equals(activeCustomTopic, ignoreCase = true) }) {
                    add(activeCustomTopic)
                  }
                  addAll(activeSubjectTopics)
                }
                topicPills.forEach { topic ->
                  val topicSelected = selectedTopic.equals(topic, ignoreCase = true)
                  Box(
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .clip(CircleShape)
                      .background(if (topicSelected) colors.mint else colors.chipOnHero)
                      .clickable(role = Role.Tab) {
                        selectedTopic = if (topicSelected) null else topic
                      }
                      .testTag("focus_topic_chip")
                      .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = if (topicSelected) "✓ $topic" else topic,
                      style = MaterialTheme.typography.labelMedium,
                      color = colors.ink,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // White sheet with large timer and duration chips
      item {
        RiseInBlock(index = 2, reduceMotion = reduceMotion) {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("focus_timer_sheet"),
            shape = RoundedCornerShape(UniDimens.SheetRadius),
            color = colors.surface,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 22.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              val statusLabel = buildString {
                append(if (isRunning) "Focusing on $selectedSubject" else "Ready • $selectedSubject")
                if (!selectedTopic.isNullOrBlank()) {
                  append(" • $selectedTopic")
                }
              }
              StatusPill(
                label = statusLabel,
                tone = if (isRunning) StatusTone.Done else StatusTone.Neutral,
              )

              Spacer(modifier = Modifier.height(16.dp))

              Text(
                text = formattedTime,
                style = MaterialTheme.typography.displayLarge,
                color = colors.ink,
                modifier = Modifier.testTag("focus_timer_display"),
              )

              Spacer(modifier = Modifier.height(18.dp))

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
              ) {
                FocusPreset.entries.forEach { preset ->
                  val isSelected = preset == selectedPreset
                  Box(
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .clip(CircleShape)
                      .background(if (isSelected) colors.navIndicator else colors.peachDeep)
                      .clickable(role = Role.Tab) {
                        selectedPreset = preset
                        isRunning = false
                        remainingSeconds = preset.minutes * 60
                      }
                      .semantics { selected = isSelected }
                      .testTag("focus_preset_${preset.name.lowercase()}")
                      .padding(horizontal = 14.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = preset.label,
                      style = MaterialTheme.typography.labelMedium,
                      color = if (isSelected) colors.navActiveIcon else colors.ink,
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(20.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                // Primary Start / Pause pill
                Row(
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .clip(CircleShape)
                    .background(colors.navIndicator)
                    .pressScaleClick(
                      reduceMotion = reduceMotion,
                      onClick = { isRunning = !isRunning },
                    )
                    .testTag("focus_start_pause_button")
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                  horizontalArrangement = Arrangement.Center,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  UniThinIcon(
                    type = if (isRunning) UniIconType.Pause else UniIconType.Play,
                    tint = colors.navActiveIcon,
                    size = 18.dp,
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = if (isRunning) "Pause" else "Start session",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.navActiveIcon,
                  )
                }

                RoundIconButton(
                  icon = UniIconType.Reset,
                  contentDescription = "Reset timer",
                  onClick = {
                    isRunning = false
                    remainingSeconds = selectedPreset.minutes * 60
                  },
                  containerColor = colors.peachDeep,
                  reduceMotion = reduceMotion,
                  modifier = Modifier.testTag("focus_reset_button"),
                )
              }
            }
          }
        }
      }

      // Weekly chart below
      item {
        RiseInBlock(index = 3, reduceMotion = reduceMotion) {
          val chartAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
          LaunchedEffect(reduceMotion) {
            if (reduceMotion) {
              chartAnim.snapTo(1f)
            } else {
              chartAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
              )
            }
          }

          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("focus_weekly_chart"),
            shape = RoundedCornerShape(UniDimens.SheetRadius),
            color = colors.surface,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Weekly focus",
                  style = MaterialTheme.typography.titleMedium,
                  color = colors.ink,
                )
                Text(
                  text = "${totalWeeklyMinutes / 60}h ${totalWeeklyMinutes % 60}m total",
                  style = MaterialTheme.typography.bodySmall,
                  color = colors.muted,
                )
              }

              Spacer(modifier = Modifier.height(18.dp))

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(140.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom,
              ) {
                weeklyData.forEachIndexed { index, entry ->
                  val barFraction = ((entry.minutes.toFloat() / maxMinutes.toFloat()) * chartAnim.value)
                    .coerceIn(0.08f, 1f)
                  val barColor = when (index % 4) {
                    0 -> colors.periwinkle
                    1 -> colors.mint
                    2 -> colors.mustard
                    else -> colors.peachDeep
                  }

                  Column(
                    modifier = Modifier
                      .weight(1f)
                      .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                  ) {
                    Text(
                      text = "${entry.minutes}m",
                      style = MaterialTheme.typography.labelSmall,
                      color = colors.muted,
                      maxLines = 1,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                      modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                      contentAlignment = Alignment.BottomCenter,
                    ) {
                      Box(
                        modifier = Modifier
                          .fillMaxWidth(0.72f)
                          .fillMaxHeight(barFraction)
                          .clip(RoundedCornerShape(10.dp))
                          .background(barColor)
                      )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                      text = entry.day,
                      style = MaterialTheme.typography.labelSmall,
                      color = colors.ink,
                      maxLines = 1,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun FocusScreenPreview() {
  UniPlannerTheme(darkTheme = false) {
    PeachCanvasBackground {
      FocusScreen(
        subjectsState = SubjectsUiState.Loading,
        onBack = {},
        onBellClick = {},
        reduceMotion = true,
      )
    }
  }
}
