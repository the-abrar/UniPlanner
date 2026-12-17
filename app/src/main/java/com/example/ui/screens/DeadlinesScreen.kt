package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.data.local.DeadlineEntity
import com.example.data.local.DeadlineWithSubject
import com.example.data.local.SubjectEntity
import com.example.ui.components.ListRow
import com.example.ui.components.PeachCanvasBackground
import com.example.ui.components.RiseInBlock
import com.example.ui.components.RoundIconButton
import com.example.ui.components.StatChip
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.components.UniIconType
import com.example.ui.components.UniThinIcon
import com.example.ui.components.pressScaleClick
import com.example.ui.theme.UniDimens
import com.example.ui.theme.UniPlannerTheme
import com.example.ui.theme.UniTheme
import com.example.ui.viewmodel.DeadlinesUiState
import com.example.ui.viewmodel.SubjectsUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class DeadlineFilter(val label: String) {
  All("All"),
  TMA("TMA"),
  Lab("Lab"),
  Assignment("Assignment"),
  Exam("Exam"),
  Revision("Revision"),
}

enum class DeadlineViewMode {
  List,
  Timeline,
}

@Composable
fun DeadlinesScreen(
  deadlinesState: DeadlinesUiState,
  subjectsState: SubjectsUiState,
  onSaveDeadline: (
    existingId: Long?,
    title: String,
    subjectId: Long,
    typeKey: String,
    dueDateEpochMillis: Long,
    priorityKey: String,
  ) -> Unit,
  onToggleCompleted: (deadlineId: Long, completed: Boolean) -> Unit,
  onDeleteDeadline: (deadlineId: Long) -> Unit,
  onShowMessage: (String) -> Unit,
  onBack: () -> Unit,
  onBellClick: () -> Unit,
  hasBadge: Boolean = false,
  modifier: Modifier = Modifier,
  reduceMotion: Boolean = false,
) {
  var viewMode by remember { mutableStateOf(DeadlineViewMode.List) }
  var selectedFilter by remember { mutableStateOf(DeadlineFilter.All) }
  var showEditorForDeadline by remember { mutableStateOf<DeadlineEntity?>(null) }
  var isCreatingNew by remember { mutableStateOf(false) }
  var confirmDeleteDeadline by remember { mutableStateOf<DeadlineEntity?>(null) }

  val subjects = (subjectsState as? SubjectsUiState.Success)?.subjects?.map { it.subject }.orEmpty()

  DeadlinesScreenContent(
    deadlinesState = deadlinesState,
    viewMode = viewMode,
    onViewModeChange = { viewMode = it },
    selectedFilter = selectedFilter,
    onFilterChange = { selectedFilter = it },
    onOpenCreate = {
      if (subjects.isEmpty()) {
        onShowMessage("Please add a subject first before creating a deadline")
      } else {
        isCreatingNew = true
        showEditorForDeadline = null
      }
    },
    onOpenEdit = { deadline ->
      isCreatingNew = false
      showEditorForDeadline = deadline
    },
    onRequestDelete = { deadline ->
      confirmDeleteDeadline = deadline
    },
    onToggleCompleted = onToggleCompleted,
    onBack = onBack,
    onBellClick = onBellClick,
    hasBadge = hasBadge,
    reduceMotion = reduceMotion,
    modifier = modifier,
  )

  if (isCreatingNew || showEditorForDeadline != null) {
    DeadlineEditorSheet(
      existing = showEditorForDeadline,
      subjects = subjects,
      onDismiss = {
        isCreatingNew = false
        showEditorForDeadline = null
      },
      onSave = { title, subjectId, typeKey, dueDateMillis, priorityKey ->
        onSaveDeadline(
          showEditorForDeadline?.id,
          title,
          subjectId,
          typeKey,
          dueDateMillis,
          priorityKey,
        )
        isCreatingNew = false
        showEditorForDeadline = null
      },
      onShowMessage = onShowMessage,
    )
  }

  val pendingDelete = confirmDeleteDeadline
  if (pendingDelete != null) {
    val colors = UniTheme.colors
    AlertDialog(
      onDismissRequest = { confirmDeleteDeadline = null },
      containerColor = colors.surface,
      title = {
        Text(
          text = "Delete ${pendingDelete.title}?",
          style = MaterialTheme.typography.titleMedium,
          color = colors.ink,
        )
      },
      text = {
        Text(
          text = "This removes the deadline. You can undo right after deleting.",
          style = MaterialTheme.typography.bodyMedium,
          color = colors.muted,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteDeadline(pendingDelete.id)
            confirmDeleteDeadline = null
          },
          modifier = Modifier.testTag("confirm_delete_deadline_button"),
        ) {
          Text("Delete", color = colors.overdueDot)
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmDeleteDeadline = null }) {
          Text("Cancel", color = colors.ink)
        }
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeadlinesScreenContent(
  deadlinesState: DeadlinesUiState,
  viewMode: DeadlineViewMode,
  onViewModeChange: (DeadlineViewMode) -> Unit,
  selectedFilter: DeadlineFilter,
  onFilterChange: (DeadlineFilter) -> Unit,
  onOpenCreate: () -> Unit,
  onOpenEdit: (DeadlineEntity) -> Unit,
  onRequestDelete: (DeadlineEntity) -> Unit,
  onToggleCompleted: (Long, Boolean) -> Unit,
  onBack: () -> Unit,
  onBellClick: () -> Unit,
  hasBadge: Boolean = false,
  reduceMotion: Boolean,
  modifier: Modifier = Modifier,
) {
  val colors = UniTheme.colors
  val allDeadlines = (deadlinesState as? DeadlinesUiState.Success)?.items.orEmpty()

  val filteredDeadlines = remember(selectedFilter, allDeadlines) {
    if (selectedFilter == DeadlineFilter.All) {
      allDeadlines
    } else {
      allDeadlines.filter { it.deadline.typeKey.equals(selectedFilter.label, ignoreCase = true) }
    }
  }

  val nearestOpen = remember(allDeadlines) {
    allDeadlines.firstOrNull { !it.deadline.isCompleted }
  }

  val openCount = allDeadlines.count { !it.deadline.isCompleted }
  val completedCount = allDeadlines.count { it.deadline.isCompleted }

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
      // Header: back button, title, bell, add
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
              modifier = Modifier.testTag("deadlines_back_button"),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
              text = "Deadlines",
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
              modifier = Modifier.testTag("deadlines_bell_button"),
            )
            Spacer(modifier = Modifier.width(8.dp))
            RoundIconButton(
              icon = UniIconType.Plus,
              contentDescription = "Add deadline",
              onClick = onOpenCreate,
              containerColor = colors.navIndicator,
              tint = colors.navActiveIcon,
              reduceMotion = reduceMotion,
              modifier = Modifier.testTag("deadlines_add_button"),
            )
          }
        }
      }

      // Periwinkle card for nearest deadline with accurate live countdown
      item {
        RiseInBlock(index = 1, reduceMotion = reduceMotion) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(UniDimens.CardRadius))
              .background(colors.periwinkle)
              .padding(18.dp)
              .testTag("deadlines_nearest_card"),
          ) {
            val countdownInfo = formatCountdown(nearestOpen?.deadline?.dueDateEpochMillis)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Nearest deadline",
                style = MaterialTheme.typography.labelMedium,
                color = colors.muted,
              )
              StatusPill(
                label = countdownInfo.label,
                tone = countdownInfo.tone,
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = nearestOpen?.deadline?.title ?: "No upcoming deadlines",
              style = MaterialTheme.typography.titleMedium,
              color = colors.ink,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            val subjectName = nearestOpen?.subject?.name ?: "General"
            val typeStr = nearestOpen?.deadline?.typeKey ?: "Assignment"
            val dateStr = formatDueDate(nearestOpen?.deadline?.dueDateEpochMillis)
            Text(
              text = "$subjectName • $typeStr • $dateStr",
              style = MaterialTheme.typography.bodySmall,
              color = colors.muted,
            )
            Spacer(modifier = Modifier.height(14.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              StatChip(
                icon = UniIconType.Deadlines,
                value = openCount.toString(),
                label = "upcoming",
              )
              StatChip(
                icon = UniIconType.Tasks,
                value = completedCount.toString(),
                label = "completed",
              )
            }
          }
        }
      }

      // Filter chips and View Mode toggle
      item {
        RiseInBlock(index = 2, reduceMotion = reduceMotion) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              DeadlineFilter.entries.forEach { filter ->
                val isSelected = filter == selectedFilter
                Box(
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(if (isSelected) colors.navIndicator else colors.surface)
                    .clickable(role = Role.Tab, onClick = { onFilterChange(filter) })
                    .semantics { selected = isSelected }
                    .testTag("deadline_filter_${filter.label.lowercase()}")
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = filter.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) colors.navActiveIcon else colors.ink,
                  )
                }
              }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // View mode switch (List vs Timeline)
            Row(
              modifier = Modifier
                .clip(CircleShape)
                .background(colors.surface)
                .padding(4.dp),
            ) {
              val isList = viewMode == DeadlineViewMode.List
              Box(
                modifier = Modifier
                  .clip(CircleShape)
                  .background(if (isList) colors.navIndicator else Color.Transparent)
                  .clickable(role = Role.Tab) { onViewModeChange(DeadlineViewMode.List) }
                  .testTag("view_mode_list")
                  .padding(horizontal = 10.dp, vertical = 6.dp),
              ) {
                Text(
                  text = "List",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (isList) colors.navActiveIcon else colors.ink,
                )
              }
              Box(
                modifier = Modifier
                  .clip(CircleShape)
                  .background(if (!isList) colors.navIndicator else Color.Transparent)
                  .clickable(role = Role.Tab) { onViewModeChange(DeadlineViewMode.Timeline) }
                  .testTag("view_mode_timeline")
                  .padding(horizontal = 10.dp, vertical = 6.dp),
              ) {
                Text(
                  text = "Timeline",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (!isList) colors.navActiveIcon else colors.ink,
                )
              }
            }
          }
        }
      }

      when (deadlinesState) {
        is DeadlinesUiState.Loading -> {
          item {
            Surface(
              shape = RoundedCornerShape(UniDimens.SheetRadius),
              color = colors.surface,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                CircularProgressIndicator(color = colors.ink, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text("Loading deadlines...", style = MaterialTheme.typography.bodyMedium, color = colors.muted)
              }
            }
          }
        }

        is DeadlinesUiState.Error -> {
          item {
            Surface(
              shape = RoundedCornerShape(UniDimens.SheetRadius),
              color = colors.pink,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(20.dp)) {
                Text("Could not load deadlines", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                Spacer(modifier = Modifier.height(4.dp))
                Text(deadlinesState.message, style = MaterialTheme.typography.bodySmall, color = colors.muted)
              }
            }
          }
        }

        is DeadlinesUiState.Success -> {
          item {
            RiseInBlock(index = 3, reduceMotion = reduceMotion) {
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("deadlines_list_sheet"),
                shape = RoundedCornerShape(UniDimens.SheetRadius),
                color = colors.surface,
                shadowElevation = 0.dp,
                tonalElevation = 0.dp,
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = if (selectedFilter == DeadlineFilter.All) "All deadlines" else "${selectedFilter.label} deadlines",
                      style = MaterialTheme.typography.titleMedium,
                      color = colors.ink,
                    )
                    Text(
                      text = "${filteredDeadlines.size} items",
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.muted,
                    )
                  }

                  Spacer(modifier = Modifier.height(10.dp))

                  if (filteredDeadlines.isEmpty()) {
                    Box(
                      modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = "No deadlines in this category",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.muted,
                      )
                    }
                  } else {
                    if (viewMode == DeadlineViewMode.List) {
                      filteredDeadlines.forEachIndexed { idx, item ->
                        val d = item.deadline
                        val countdown = formatCountdown(d.dueDateEpochMillis)
                        val statusLabel = if (d.isCompleted) "Done" else countdown.label
                        val statusTone = if (d.isCompleted) StatusTone.Done else countdown.tone

                        ListRow(
                          title = d.title,
                          time = formatDueDate(d.dueDateEpochMillis),
                          meta = "${item.subject?.name ?: "General"} • ${d.typeKey}",
                          statusLabel = statusLabel,
                          statusTone = statusTone,
                          isDone = d.isCompleted,
                          reduceMotion = reduceMotion,
                          testTag = "deadline_row_${d.id}",
                          onToggleDone = { onToggleCompleted(d.id, !d.isCompleted) },
                        )
                        if (idx < filteredDeadlines.lastIndex) {
                          HorizontalDivider(
                            modifier = Modifier.padding(start = 56.dp, end = 4.dp),
                            thickness = 1.dp,
                            color = colors.canvas,
                          )
                        }
                      }
                    } else {
                      val grouped = filteredDeadlines.groupBy { formatTimelineDate(it.deadline.dueDateEpochMillis) }
                      grouped.forEach { (dateHeader, list) ->
                        Text(
                          text = dateHeader,
                          style = MaterialTheme.typography.labelMedium,
                          color = colors.muted,
                          modifier = Modifier.padding(vertical = 8.dp),
                        )
                        list.forEach { item ->
                          val d = item.deadline
                          val countdown = formatCountdown(d.dueDateEpochMillis)
                          ListRow(
                            title = d.title,
                            time = formatDueTime(d.dueDateEpochMillis),
                            meta = "${item.subject?.name ?: "General"} • ${d.typeKey}",
                            statusLabel = if (d.isCompleted) "Done" else countdown.label,
                            statusTone = if (d.isCompleted) StatusTone.Done else countdown.tone,
                            isDone = d.isCompleted,
                            reduceMotion = reduceMotion,
                            testTag = "timeline_row_${d.id}",
                            onToggleDone = { onToggleCompleted(d.id, !d.isCompleted) },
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
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeadlineEditorSheet(
  existing: DeadlineEntity?,
  subjects: List<SubjectEntity>,
  onDismiss: () -> Unit,
  onSave: (title: String, subjectId: Long, typeKey: String, dueDateMillis: Long, priorityKey: String) -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val colors = UniTheme.colors
  var titleInput by remember(existing) { mutableStateOf<String>(existing?.title ?: "") }
  var subjectIdInput by remember(existing) {
    mutableStateOf<Long>(existing?.subjectId ?: subjects.firstOrNull()?.id ?: 0L)
  }
  var typeKeyInput by remember(existing) { mutableStateOf<String>(existing?.typeKey ?: "Assignment") }
  var priorityKeyInput by remember(existing) { mutableStateOf<String>(existing?.priorityKey ?: "Medium") }
  var dueDateMillisInput by remember(existing) {
    mutableStateOf<Long>(
      existing?.dueDateEpochMillis ?: (System.currentTimeMillis() + TimeUnit.DAYS.toMillis(2))
    )
  }

  val types = listOf("TMA", "Lab", "Assignment", "Exam", "Revision")
  val priorities = listOf("High", "Medium", "Low")
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = colors.surface,
    shape = RoundedCornerShape(topStart = UniDimens.SheetRadius, topEnd = UniDimens.SheetRadius),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = if (existing == null) "New deadline" else "Edit deadline",
        style = MaterialTheme.typography.titleLarge,
        color = colors.ink,
      )

      OutlinedTextField(
        value = titleInput,
        onValueChange = { titleInput = it },
        label = { Text("Deadline title") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("editor_deadline_title"),
      )

      Text(
        text = "Subject",
        style = MaterialTheme.typography.labelMedium,
        color = colors.muted,
      )
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        subjects.forEach { subject ->
          val isSelected = subject.id == subjectIdInput
          Box(
            modifier = Modifier
              .clip(CircleShape)
              .background(if (isSelected) colors.navIndicator else colors.peachDeep)
              .clickable(role = Role.RadioButton) { subjectIdInput = subject.id }
              .padding(horizontal = 14.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "${subject.code} - ${subject.name}",
              style = MaterialTheme.typography.labelMedium,
              color = if (isSelected) colors.navActiveIcon else colors.ink,
              maxLines = 1,
            )
          }
        }
      }

      Text(
        text = "Type",
        style = MaterialTheme.typography.labelMedium,
        color = colors.muted,
      )
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        types.forEach { t ->
          val isSelected = t.equals(typeKeyInput, ignoreCase = true)
          Box(
            modifier = Modifier
              .clip(CircleShape)
              .background(if (isSelected) colors.navIndicator else colors.peachDeep)
              .clickable(role = Role.RadioButton) { typeKeyInput = t }
              .padding(horizontal = 14.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = t,
              style = MaterialTheme.typography.labelMedium,
              color = if (isSelected) colors.navActiveIcon else colors.ink,
            )
          }
        }
      }

      Text(
        text = "Priority",
        style = MaterialTheme.typography.labelMedium,
        color = colors.muted,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        priorities.forEach { p ->
          val isSelected = p.equals(priorityKeyInput, ignoreCase = true)
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(CircleShape)
              .background(if (isSelected) colors.navIndicator else colors.peachDeep)
              .clickable(role = Role.RadioButton) { priorityKeyInput = p }
              .padding(vertical = 9.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = p,
              style = MaterialTheme.typography.labelMedium,
              color = if (isSelected) colors.navActiveIcon else colors.ink,
            )
          }
        }
      }

      Text(
        text = "Due Date & Time: ${formatDueDate(dueDateMillisInput)}",
        style = MaterialTheme.typography.labelMedium,
        color = colors.muted,
      )
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val presets = listOf(
          "In 1 day" to TimeUnit.DAYS.toMillis(1),
          "In 2 days" to TimeUnit.DAYS.toMillis(2),
          "In 5 days" to TimeUnit.DAYS.toMillis(5),
          "In 7 days" to TimeUnit.DAYS.toMillis(7),
        )
        presets.forEach { (label, duration) ->
          Box(
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .background(colors.peachDeep)
              .clickable(role = Role.Button) { dueDateMillisInput = System.currentTimeMillis() + duration }
              .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.ink)
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 52.dp)
          .clip(CircleShape)
          .background(colors.navIndicator)
          .pressScaleClick {
            val finalTitle = titleInput
            val finalSubjectId = subjectIdInput
            if (finalTitle.isBlank()) {
              onShowMessage("Please enter a deadline title")
              return@pressScaleClick
            }
            if (finalSubjectId <= 0L) {
              onShowMessage("Please select a valid subject")
              return@pressScaleClick
            }
            onSave(finalTitle, finalSubjectId, typeKeyInput, dueDateMillisInput, priorityKeyInput)
          }
          .testTag("editor_save_deadline_button"),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = if (existing == null) "Create deadline" else "Save changes",
          style = MaterialTheme.typography.labelLarge,
          color = colors.navActiveIcon,
        )
      }
    }
  }
}

data class CountdownResult(val label: String, val tone: StatusTone)

fun formatCountdown(epochMillis: Long?): CountdownResult {
  if (epochMillis == null) return CountdownResult("No deadline", StatusTone.Neutral)
  val now = System.currentTimeMillis()
  val diff = epochMillis - now
  if (diff < 0) {
    val daysOverdue = TimeUnit.MILLISECONDS.toDays(-diff)
    return CountdownResult(if (daysOverdue == 0L) "Overdue today" else "Overdue ${daysOverdue}d", StatusTone.Overdue)
  }
  val days = TimeUnit.MILLISECONDS.toDays(diff)
  val hours = TimeUnit.MILLISECONDS.toHours(diff) % 24
  return when {
    days == 0L && hours == 0L -> CountdownResult("Due very soon", StatusTone.Overdue)
    days == 0L -> CountdownResult("Due in ${hours}h", StatusTone.DueSoon)
    days == 1L -> CountdownResult("Due tomorrow", StatusTone.DueSoon)
    days <= 3L -> CountdownResult("Due in ${days} days", StatusTone.DueSoon)
    else -> CountdownResult("Due in $days days", StatusTone.Neutral)
  }
}

fun formatDueDate(epochMillis: Long?): String {
  if (epochMillis == null) return ""
  val sdf = SimpleDateFormat("EEE dd MMM, HH:mm", Locale.getDefault())
  return sdf.format(Date(epochMillis))
}

fun formatDueTime(epochMillis: Long?): String {
  if (epochMillis == null) return ""
  val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
  return sdf.format(Date(epochMillis))
}

fun formatTimelineDate(epochMillis: Long?): String {
  if (epochMillis == null) return "Upcoming"
  val sdf = SimpleDateFormat("EEEE, dd MMM", Locale.getDefault())
  return sdf.format(Date(epochMillis))
}
