package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.data.local.DeadlineWithSubject
import com.example.data.repository.RevisionPlanner
import com.example.ui.components.ActionCard
import com.example.ui.components.ActionIllustrationType
import com.example.ui.components.ListRow
import com.example.ui.components.PeachCanvasBackground
import com.example.ui.components.RiseInBlock
import com.example.ui.components.RoundIconButton
import com.example.ui.components.StatChip
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.components.StudentAvatar
import com.example.ui.components.UniBottomBar
import com.example.ui.components.UniIconType
import com.example.ui.components.UniNavTab
import com.example.ui.components.UniThinIcon
import com.example.ui.components.pressScaleClick
import com.example.ui.theme.UniDimens
import com.example.ui.theme.UniPlannerTheme
import com.example.ui.theme.UniTheme
import com.example.ui.viewmodel.DeadlinesUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
  deadlinesState: DeadlinesUiState,
  subjectCount: Int,
  studyMinutesToday: Int = 0,
  onToggleDeadlineCompleted: (Long, Boolean) -> Unit = { _, _ -> },
  onOpenSettings: () -> Unit,
  onOpenDeadlines: () -> Unit,
  onOpenFocus: () -> Unit,
  onOpenSubjects: () -> Unit,
  onStartRevisionFocus: (subjectCode: String, topicTitle: String) -> Unit = { _, _ -> },
  onOpenRevisionPlanner: () -> Unit = {},
  onBellClick: () -> Unit,
  hasBadge: Boolean = false,
  modifier: Modifier = Modifier,
  reduceMotion: Boolean = false,
  bottomContentPadding: androidx.compose.ui.unit.Dp = 108.dp,
) {
  val colors = UniTheme.colors
  var searchQuery by remember { mutableStateOf("") }

  val allItems: List<DeadlineWithSubject> = (deadlinesState as? DeadlinesUiState.Success)?.items.orEmpty()
  val openItems = remember(allItems) { allItems.filter { !it.deadline.isCompleted } }
  val nearestDeadline = remember(openItems) { openItems.minByOrNull { it.deadline.dueDateEpochMillis } }
  val nextRevisionSession = remember(openItems) {
    openItems.firstOrNull { it.deadline.typeKey.equals("Revision", ignoreCase = true) }
  }

  val filteredItems = remember(searchQuery, allItems) {
    val q = searchQuery.trim()
    if (q.isEmpty()) {
      allItems
    } else {
      allItems.filter {
        it.deadline.title.contains(q, ignoreCase = true) ||
          (it.subject?.code?.contains(q, ignoreCase = true) == true) ||
          (it.subject?.name?.contains(q, ignoreCase = true) == true) ||
          it.deadline.typeKey.contains(q, ignoreCase = true)
      }
    }
  }

  val remainingCount = openItems.size

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp)
        .statusBarsPadding(),
      contentPadding = PaddingValues(
        start = UniDimens.ScreenPadding,
        end = UniDimens.ScreenPadding,
        top = 12.dp,
        bottom = bottomContentPadding,
      ),
      verticalArrangement = Arrangement.spacedBy(UniDimens.SectionGap),
    ) {
      // 1. Header: avatar, "Welcome back" + user name, bell button
      item {
        RiseInBlock(index = 0, reduceMotion = reduceMotion) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .pressScaleClick(reduceMotion = reduceMotion, onClick = onOpenSettings)
                .testTag("today_avatar_button")
                .semantics {
                  contentDescription = "Open settings"
                },
              contentAlignment = Alignment.Center,
            ) {
              StudentAvatar()
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Welcome back",
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "Student",
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            Spacer(modifier = Modifier.width(12.dp))

            RoundIconButton(
              icon = UniIconType.Bell,
              contentDescription = "Notifications and reminders",
              onClick = onBellClick,
              reduceMotion = reduceMotion,
              hasBadge = hasBadge,
              modifier = Modifier.testTag("today_bell_button"),
            )
          }
        }
      }

      // 2. White search pill: "Search tasks and deadlines"
      item {
        RiseInBlock(index = 1, reduceMotion = reduceMotion) {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 50.dp)
              .testTag("today_search_pill"),
            shape = CircleShape,
            color = colors.surface,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              UniThinIcon(
                type = UniIconType.Search,
                tint = colors.muted,
                size = 20.dp,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Box(modifier = Modifier.weight(1f)) {
                if (searchQuery.isEmpty()) {
                  Text(
                    text = "Search tasks and deadlines",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                BasicTextField(
                  value = searchQuery,
                  onValueChange = { searchQuery = it },
                  singleLine = true,
                  textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.ink),
                  cursorBrush = SolidColor(colors.ink),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("today_search_input"),
                )
              }
              if (searchQuery.isNotEmpty()) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(
                      role = Role.Button,
                      onClick = { searchQuery = "" },
                    )
                    .semantics { contentDescription = "Clear search" },
                  contentAlignment = Alignment.Center,
                ) {
                  UniThinIcon(
                    type = UniIconType.Close,
                    tint = colors.muted,
                    size = 16.dp,
                  )
                }
              }
            }
          }
        }
      }

      // 3. PeachDeep hero card: "Next: <deadline title>", countdown, chips
      item {
        RiseInBlock(index = 2, reduceMotion = reduceMotion) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(UniDimens.CardRadius))
              .background(colors.peachDeep)
              .pressScaleClick(reduceMotion = reduceMotion, onClick = onOpenDeadlines)
              .testTag("today_hero_card")
              .padding(18.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              val heroTitle = nearestDeadline?.let { "Next: ${it.deadline.title}" } ?: "All caught up!"
              Text(
                text = heroTitle,
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Spacer(modifier = Modifier.width(8.dp))
              if (nearestDeadline != null) {
                val countdown = formatCountdown(nearestDeadline.deadline.dueDateEpochMillis)
                StatusPill(
                  label = countdown.label,
                  tone = countdown.tone,
                )
              } else {
                StatusPill(label = "No deadlines", tone = StatusTone.Done)
              }
            }

            Spacer(modifier = Modifier.height(6.dp))

            val heroSubtitle = nearestDeadline?.let {
              "${it.subject?.code ?: "Course"} • ${it.deadline.typeKey} • ${formatDueDate(it.deadline.dueDateEpochMillis)}"
            } ?: "Tap to add your first deadline"

            Text(
              text = heroSubtitle,
              style = MaterialTheme.typography.bodySmall,
              color = colors.muted,
            )

            Spacer(modifier = Modifier.height(16.dp))

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              StatChip(
                icon = UniIconType.Tasks,
                value = remainingCount.toString(),
                label = "tasks today",
              )
              StatChip(
                icon = UniIconType.Clock,
                value = "${studyMinutesToday}m",
                label = "study today",
              )
              StatChip(
                icon = UniIconType.Book,
                value = subjectCount.toString(),
                label = "subjects",
              )
            }
          }
        }
      }

      // 3b. Next Revision Session card
      item {
        RiseInBlock(index = 2, reduceMotion = reduceMotion) {
          if (nextRevisionSession != null) {
            val revisionCountdown = formatCountdown(nextRevisionSession.deadline.dueDateEpochMillis)
            val revisionCourse = nextRevisionSession.subject?.code ?: "Course"
            val revisionTopic = RevisionPlanner.extractRevisionTopic(nextRevisionSession.deadline.title)
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(UniDimens.CardRadius))
                .background(colors.mint)
                .padding(16.dp)
                .testTag("today_next_revision_card"),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                StatusPill(label = "Next revision session", tone = StatusTone.Done)
                StatusPill(label = revisionCountdown.label, tone = revisionCountdown.tone)
              }
              Text(
                text = nextRevisionSession.deadline.title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "$revisionCourse • ${formatDueDate(nextRevisionSession.deadline.dueDateEpochMillis)}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(colors.navIndicator)
                    .pressScaleClick(reduceMotion = reduceMotion) {
                      onStartRevisionFocus(revisionCourse, revisionTopic)
                    }
                    .testTag("today_next_revision_focus_button")
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = "Start Focus",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.navActiveIcon,
                  )
                }
                Box(
                  modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .pressScaleClick(reduceMotion = reduceMotion) {
                      onToggleDeadlineCompleted(nextRevisionSession.deadline.id, true)
                    }
                    .testTag("today_next_revision_done_button")
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = "Done",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.ink,
                  )
                }
              }
            }
          } else {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(UniDimens.CardRadius))
                .background(colors.periwinkle)
                .padding(16.dp)
                .testTag("today_plan_revision_prompt"),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = "Next revision session",
                style = MaterialTheme.typography.titleSmall,
                color = colors.ink,
              )
              Text(
                text = "Build a study plan from your exam date & weak topics.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
              )
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .clip(CircleShape)
                  .background(colors.navIndicator)
                  .pressScaleClick(reduceMotion = reduceMotion, onClick = onOpenRevisionPlanner)
                  .testTag("today_plan_revision_button")
                  .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "Plan revision",
                  style = MaterialTheme.typography.labelLarge,
                  color = colors.navActiveIcon,
                )
              }
            }
          }
        }
      }

      // 4. Quick Actions 2x2
      item {
        RiseInBlock(index = 3, reduceMotion = reduceMotion) {
          Column(verticalArrangement = Arrangement.spacedBy(UniDimens.ItemGap)) {
            Text(
              text = "Quick actions",
              style = MaterialTheme.typography.titleMedium,
              color = colors.ink,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(UniDimens.ItemGap),
            ) {
              ActionCard(
                title = "Add deadline",
                containerColor = colors.periwinkle,
                illustration = ActionIllustrationType.Deadline,
                onClick = onOpenDeadlines,
                reduceMotion = reduceMotion,
                modifier = Modifier.weight(1f),
                testTag = "action_add_deadline",
              )
              ActionCard(
                title = "Add note",
                containerColor = colors.peachDeep,
                illustration = ActionIllustrationType.Note,
                onClick = onOpenSubjects,
                reduceMotion = reduceMotion,
                modifier = Modifier.weight(1f),
                testTag = "action_add_note",
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(UniDimens.ItemGap),
            ) {
              ActionCard(
                title = "Start focus",
                containerColor = colors.mustard,
                illustration = ActionIllustrationType.Focus,
                onClick = onOpenFocus,
                reduceMotion = reduceMotion,
                modifier = Modifier.weight(1f),
                testTag = "action_start_focus",
              )
              ActionCard(
                title = "Add photo",
                containerColor = colors.mint,
                illustration = ActionIllustrationType.Photo,
                onClick = onOpenSubjects,
                reduceMotion = reduceMotion,
                modifier = Modifier.weight(1f),
                testTag = "action_add_photo",
              )
            }
          }
        }
      }

      // 5. White sheet "Today's schedule": ListRows with real deadlines
      item {
        RiseInBlock(index = 4, reduceMotion = reduceMotion) {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("today_schedule_sheet"),
            shape = RoundedCornerShape(UniDimens.SheetRadius),
            color = colors.surface,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Today's schedule",
                  style = MaterialTheme.typography.titleMedium,
                  color = colors.ink,
                )
                Text(
                  text = "${filteredItems.size} items",
                  style = MaterialTheme.typography.bodySmall,
                  color = colors.muted,
                )
              }

              Spacer(modifier = Modifier.height(10.dp))

              if (filteredItems.isEmpty()) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = if (searchQuery.isNotEmpty()) "No matching tasks" else "No deadlines scheduled. Enjoy your day!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                  )
                }
              } else {
                val timeFormat = SimpleDateFormat("HH:mm", Locale.US)
                filteredItems.forEachIndexed { idx, item ->
                  val countdown = formatCountdown(item.deadline.dueDateEpochMillis)
                  val statusLabel = if (item.deadline.isCompleted) "Done" else countdown.label
                  val statusTone = if (item.deadline.isCompleted) StatusTone.Done else countdown.tone
                  val timeStr = timeFormat.format(Date(item.deadline.dueDateEpochMillis))
                  val metaStr = "${item.subject?.code ?: "Course"} • ${item.deadline.typeKey}"

                  ListRow(
                    title = item.deadline.title,
                    time = timeStr,
                    meta = metaStr,
                    statusLabel = statusLabel,
                    statusTone = statusTone,
                    isDone = item.deadline.isCompleted,
                    reduceMotion = reduceMotion,
                    testTag = "schedule_row_${item.deadline.id}",
                    onToggleDone = {
                      onToggleDeadlineCompleted(item.deadline.id, !item.deadline.isCompleted)
                    },
                  )

                  if (idx < filteredItems.lastIndex) {
                    HorizontalDivider(
                      modifier = Modifier.padding(start = 56.dp, end = 4.dp),
                      thickness = 1.dp,
                      color = colors.canvas,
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

@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "Today Light")
@Composable
private fun TodayScreenPreviewLight() {
  UniPlannerTheme(darkTheme = false) {
    PeachCanvasBackground {
      Box(modifier = Modifier.fillMaxSize()) {
        TodayScreen(
          deadlinesState = DeadlinesUiState.Loading,
          subjectCount = 4,
          onOpenSettings = {},
          onOpenDeadlines = {},
          onOpenFocus = {},
          onOpenSubjects = {},
          onBellClick = {},
          reduceMotion = true,
        )
        UniBottomBar(
          selectedTab = UniNavTab.Today,
          onSelectTab = {},
          reduceMotion = true,
          modifier = Modifier.align(Alignment.BottomCenter),
        )
      }
    }
  }
}
