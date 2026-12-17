package com.example.ui.components

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DeadlineEntity
import com.example.data.local.SubjectWithDetails
import com.example.data.repository.RevisionPlanner
import com.example.data.repository.SuggestedRevisionSession
import com.example.ui.theme.UniDimens
import com.example.ui.theme.UniTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlanRevisionSheet(
  subjectsWithDetails: List<SubjectWithDetails>,
  existingDeadlines: List<DeadlineEntity>,
  initialSubjectId: Long?,
  onDismiss: () -> Unit,
  onConfirmAddSessions: (List<SuggestedRevisionSession>) -> Unit,
  onOpenSubjects: () -> Unit,
) {
  val colors = UniTheme.colors
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var selectedSubjectId by remember(initialSubjectId, subjectsWithDetails) {
    mutableStateOf(initialSubjectId ?: subjectsWithDetails.firstOrNull()?.subject?.id)
  }
  val activeDetails = subjectsWithDetails.firstOrNull { it.subject.id == selectedSubjectId }
    ?: subjectsWithDetails.firstOrNull()

  // Pre-fill exam date from an existing open Exam deadline for this subject if found
  var examDateMillis by remember(activeDetails?.subject?.id, existingDeadlines) {
    val matchingExam = activeDetails?.let { details ->
      existingDeadlines
        .filter { !it.isCompleted && it.subjectId == details.subject.id && it.typeKey.equals("Exam", ignoreCase = true) }
        .minByOrNull { it.dueDateEpochMillis }
    }
    mutableLongStateOf(matchingExam?.dueDateEpochMillis ?: (System.currentTimeMillis() + TimeUnit.DAYS.toMillis(7)))
  }

  var preferredHour by remember { mutableIntStateOf(18) }
  var extraTopicDraft by remember { mutableStateOf("") }
  val selectedTopics = remember(activeDetails?.subject?.id) {
    mutableStateListOf<String>().apply {
      val weak = activeDetails?.weakTopics?.filter { !it.revised }?.map { it.title }.orEmpty()
      val allWeak = if (weak.isNotEmpty()) weak else activeDetails?.weakTopics?.map { it.title }.orEmpty()
      addAll(allWeak)
    }
  }

  var proposedSessions by remember { mutableStateOf<List<SuggestedRevisionSession>>(emptyList()) }
  val checkedSessions = remember { mutableStateMapOf<String, Boolean>() }

  LaunchedEffect(activeDetails?.subject?.id) {
    proposedSessions = emptyList()
    checkedSessions.clear()
  }

  val dateFormat = remember { SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()) }
  val sessionDateFormat = remember { SimpleDateFormat("EEE dd MMM • HH:mm", Locale.getDefault()) }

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
        .padding(bottom = 28.dp)
        .testTag("plan_revision_sheet"),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "Plan my revision",
        style = MaterialTheme.typography.titleLarge,
        color = colors.ink,
      )
      Text(
        text = "Pick your exam date and weak topics. Nothing is added to your schedule until you confirm.",
        style = MaterialTheme.typography.bodySmall,
        color = colors.muted,
      )

      if (activeDetails == null) {
        Surface(
          shape = RoundedCornerShape(UniDimens.CardRadius),
          color = colors.peachDeep,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Add a subject first to plan revision sessions.", style = MaterialTheme.typography.bodyMedium, color = colors.ink)
            TextButton(onClick = {
              onDismiss()
              onOpenSubjects()
            }) {
              Text("Open Subjects", color = colors.ink)
            }
          }
        }
      } else {
        // 1. Course selector
        Text(text = "Course", style = MaterialTheme.typography.labelMedium, color = colors.muted)
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          subjectsWithDetails.forEach { details ->
            val isSelected = details.subject.id == activeDetails.subject.id
            PlannerChip(
              label = details.subject.code,
              isSelected = isSelected,
              onClick = { selectedSubjectId = details.subject.id },
              testTag = "plan_subject_${details.subject.id}",
            )
          }
        }

        // 2. Exam date selector
        Text(
          text = "Exam date: ${dateFormat.format(Date(examDateMillis))}",
          style = MaterialTheme.typography.labelMedium,
          color = colors.muted,
        )
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(3L to "+3 days", 7L to "+7 days", 14L to "+14 days").forEach { (days, label) ->
            PlannerChip(
              label = label,
              isSelected = false,
              onClick = {
                examDateMillis = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(days)
                proposedSessions = emptyList()
              },
            )
          }
          PlannerChip(
            label = "Pick date",
            isSelected = false,
            onClick = {
              val cal = Calendar.getInstance().apply { timeInMillis = examDateMillis }
              DatePickerDialog(
                context,
                { _, year, month, dayOfMonth ->
                  val chosen = Calendar.getInstance().apply {
                    set(year, month, dayOfMonth, 9, 0, 0)
                  }
                  examDateMillis = chosen.timeInMillis
                  proposedSessions = emptyList()
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH),
              ).show()
            },
            testTag = "plan_pick_exam_date",
          )
        }

        // 3. Preferred study slot
        Text(text = "Preferred time", style = MaterialTheme.typography.labelMedium, color = colors.muted)
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(8 to "08:00", 14 to "14:00", 18 to "18:00", 20 to "20:00").forEach { (hour, label) ->
            PlannerChip(
              label = label,
              isSelected = preferredHour == hour,
              onClick = {
                preferredHour = hour
                proposedSessions = emptyList()
              },
            )
          }
        }

        // 4. Weak topics selection + quick add
        Text(
          text = "Topics to include (${selectedTopics.size})",
          style = MaterialTheme.typography.labelMedium,
          color = colors.muted,
        )
        if (activeDetails.weakTopics.isEmpty() && selectedTopics.isEmpty()) {
          Text(
            text = "No weak topics listed for ${activeDetails.subject.code} yet. Add a topic below or generate a general syllabus review plan.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted,
          )
        } else {
          val candidateTopics = (activeDetails.weakTopics.map { it.title } + selectedTopics).distinct()
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            candidateTopics.forEach { topic ->
              val included = selectedTopics.any { it.equals(topic, ignoreCase = true) }
              PlannerChip(
                label = if (included) "✓ $topic" else topic,
                isSelected = included,
                onClick = {
                  if (included) {
                    selectedTopics.removeAll { it.equals(topic, ignoreCase = true) }
                  } else {
                    selectedTopics.add(topic)
                  }
                  proposedSessions = emptyList()
                },
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = extraTopicDraft,
            onValueChange = { extraTopicDraft = it },
            label = { Text("Add extra topic") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("plan_extra_topic_input"),
          )
          Box(
            modifier = Modifier
              .heightIn(min = 48.dp)
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .background(colors.peachDeep)
              .clickable(role = Role.Button) {
                val clean = extraTopicDraft.trim()
                if (clean.isNotBlank() && selectedTopics.none { it.equals(clean, ignoreCase = true) }) {
                  selectedTopics.add(clean)
                  extraTopicDraft = ""
                  proposedSessions = emptyList()
                }
              }
              .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text("Add", style = MaterialTheme.typography.labelMedium, color = colors.ink)
          }
        }

        // Generate suggestions button
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(colors.periwinkle)
            .clickable(role = Role.Button) {
              val generated = RevisionPlanner.generatePlanFromTopics(
                subject = activeDetails.subject,
                topicTitles = selectedTopics.toList(),
                examDateMillis = examDateMillis,
                existingDeadlines = existingDeadlines,
                preferredHour = preferredHour,
              )
              proposedSessions = generated
              checkedSessions.clear()
              generated.forEach { checkedSessions[it.id] = true }
            }
            .testTag("plan_generate_sessions_button"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = if (proposedSessions.isEmpty()) "Suggest revision sessions" else "Refresh suggestions",
            style = MaterialTheme.typography.labelLarge,
            color = colors.ink,
          )
        }

        // Suggested sessions preview (awaiting explicit user confirmation)
        if (proposedSessions.isNotEmpty()) {
          val selectedCount = proposedSessions.count { checkedSessions[it.id] == true }
          Text(
            text = "Suggested study plan ($selectedCount selected)",
            style = MaterialTheme.typography.titleSmall,
            color = colors.ink,
          )

          proposedSessions.forEach { session ->
            val checked = checkedSessions[session.id] == true
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = if (checked) colors.canvas else colors.canvas.copy(alpha = 0.45f),
              modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Checkbox) { checkedSessions[session.id] = !checked }
                .testTag("plan_session_item_${session.id}"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Checkbox(
                  checked = checked,
                  onCheckedChange = { checkedSessions[session.id] = it },
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = session.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${sessionDateFormat.format(Date(session.scheduledAtMillis))} • ${session.durationMinutes} min",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                  )
                  if (session.clashWarning != null) {
                    Text(
                      text = "Warning: ${session.clashWarning}",
                      style = MaterialTheme.typography.labelSmall,
                      color = colors.overdueDot,
                    )
                  }
                }
                StatusPill(label = session.priorityKey, tone = StatusTone.DueSoon)
              }
            }
          }

          val confirmedList = proposedSessions.filter { checkedSessions[it.id] == true }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            TextButton(
              onClick = onDismiss,
              modifier = Modifier.heightIn(min = 48.dp),
            ) {
              Text("Cancel", color = colors.muted)
            }
            Box(
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(if (confirmedList.isNotEmpty()) colors.navIndicator else colors.canvas)
                .clickable(enabled = confirmedList.isNotEmpty(), role = Role.Button) {
                  onConfirmAddSessions(confirmedList)
                  onDismiss()
                }
                .testTag("plan_confirm_add_button"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "Confirm & add ${confirmedList.size}",
                style = MaterialTheme.typography.labelLarge,
                color = if (confirmedList.isNotEmpty()) colors.navActiveIcon else colors.muted,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PlannerChip(
  label: String,
  isSelected: Boolean,
  onClick: () -> Unit,
  testTag: String? = null,
) {
  val colors = UniTheme.colors
  val base = if (testTag != null) Modifier.testTag(testTag) else Modifier
  Box(
    modifier = base
      .minimumInteractiveComponentSize()
      .clip(CircleShape)
      .background(if (isSelected) colors.navIndicator else colors.canvas)
      .clickable(role = Role.Tab, onClick = onClick)
      .semantics { selected = isSelected }
      .padding(horizontal = 14.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = if (isSelected) colors.navActiveIcon else colors.ink,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
