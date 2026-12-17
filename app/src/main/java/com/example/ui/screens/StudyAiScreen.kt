package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.data.local.StudyAiEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.SubjectWithDetails
import com.example.data.repository.AskNotesAnswer
import com.example.data.repository.QuizQuestion
import com.example.data.repository.StudyAiRepository
import com.example.ui.components.ActionCard
import com.example.ui.components.ActionIllustrationType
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
import com.example.ui.viewmodel.StudyAiGenerationState
import com.example.ui.viewmodel.StudyAiListUiState
import com.example.ui.viewmodel.SubjectsUiState
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val STUDY_AI_DISCLAIMER = "AI can make mistakes. Check with your lecture notes."

private enum class StudyResultSectionFocus {
  Summary,
  Quiz,
}

private enum class PdfPickPurpose {
  Summary,
  Quiz,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudyAiScreen(
  resultsState: StudyAiListUiState,
  subjectsState: SubjectsUiState,
  selectedSubjectFilterId: Long?,
  generationState: StudyAiGenerationState,
  askNotesAnswer: AskNotesAnswer?,
  openResultRequestId: Long?,
  openResultQuizTab: Boolean = false,
  onConsumeOpenResultRequest: () -> Unit,
  onSelectSubjectFilter: (Long?) -> Unit,
  onAnalyzePdf: (subjectId: Long, uri: Uri, fileName: String, quizCount: Int, openQuizDirectly: Boolean) -> Unit,
  onAskNotesFromPdf: (uri: Uri, fileName: String, question: String) -> Unit,
  onClearAskNotesAnswer: () -> Unit,
  onRecordQuizScore: (entity: StudyAiEntity, score: Int, total: Int) -> Unit,
  onUpdateFlashcardStatus: (entity: StudyAiEntity, cardIndex: Int, status: String) -> Unit,
  onAddWeakTopicFromQuiz: (subjectId: Long, topicTitle: String) -> Unit,
  onCancelAnalysis: () -> Unit,
  onDismissGenerationState: () -> Unit,
  onRenameResult: (Long, String) -> Unit,
  onDeleteResult: (StudyAiEntity) -> Unit,
  onOpenSubjects: () -> Unit,
  onStartTopicFocus: (subjectCode: String, topicTitle: String) -> Unit = { _, _ -> },
  onOpenRevisionPlanner: (subjectId: Long?) -> Unit = {},
  onShowMessage: (String) -> Unit,
  onBack: () -> Unit,
  onBellClick: () -> Unit,
  hasBadge: Boolean = false,
  modifier: Modifier = Modifier,
  reduceMotion: Boolean = false,
) {
  val colors = UniTheme.colors
  val context = LocalContext.current

  val subjects: List<SubjectEntity> = remember(subjectsState) {
    (subjectsState as? SubjectsUiState.Success)?.subjects?.map { it.subject }.orEmpty()
  }
  val subjectById = remember(subjects) { subjects.associateBy { it.id } }

  val allResults = (resultsState as? StudyAiListUiState.Success)?.items.orEmpty()
  val filteredResults = remember(allResults, selectedSubjectFilterId) {
    if (selectedSubjectFilterId == null) {
      allResults
    } else {
      allResults.filter { it.subjectId == selectedSubjectFilterId }
    }
  }

  var showUploadDialog by remember { mutableStateOf(false) }
  var pendingPdfUri by remember { mutableStateOf<Uri?>(null) }
  var pendingPdfName by remember { mutableStateOf("study_document.pdf") }
  var pendingPdfSizeLabel by remember { mutableStateOf<String?>(null) }
  var pendingPurpose by remember { mutableStateOf(PdfPickPurpose.Summary) }
  var selectedQuizCount by remember { mutableIntStateOf(5) }
  var uploadTargetSubjectId by remember(selectedSubjectFilterId, subjects) {
    mutableStateOf(selectedSubjectFilterId ?: subjects.firstOrNull()?.id)
  }

  var viewingResultId by remember { mutableStateOf<Long?>(null) }
  var viewingFocusSection by remember { mutableStateOf(StudyResultSectionFocus.Summary) }
  var renamingResult by remember { mutableStateOf<StudyAiEntity?>(null) }
  var flashcardsEntityId by remember { mutableStateOf<Long?>(null) }
  var showAskNotesSheet by remember { mutableStateOf(false) }

  LaunchedEffect(openResultRequestId, openResultQuizTab, allResults) {
    if (openResultRequestId != null) {
      val match = allResults.firstOrNull { it.id == openResultRequestId }
      if (match != null) {
        viewingFocusSection = if (openResultQuizTab) {
          StudyResultSectionFocus.Quiz
        } else {
          StudyResultSectionFocus.Summary
        }
        viewingResultId = match.id
        onConsumeOpenResultRequest()
      }
    }
  }

  val pdfPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      pendingPdfUri = uri
      val (resolvedName, resolvedSize) = queryPdfMetadata(context, uri)
      pendingPdfName = resolvedName
      pendingPdfSizeLabel = resolvedSize
      uploadTargetSubjectId = selectedSubjectFilterId ?: subjects.firstOrNull()?.id
      showUploadDialog = true
    }
  }

  val startPdfPickFlow: (PdfPickPurpose) -> Unit = { purpose ->
    if (generationState is StudyAiGenerationState.Loading) {
      onShowMessage("An analysis is already running")
    } else if (subjects.isEmpty()) {
      onShowMessage("Please add a subject first so notes save under a course")
    } else {
      pendingPurpose = purpose
      pdfPickerLauncher.launch(arrayOf("application/pdf"))
    }
  }

  val dateFormat = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.US) }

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
      // 1. Header: Back button, Title, Bell button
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
              modifier = Modifier.testTag("study_ai_back_button"),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
              text = "Study AI",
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
              modifier = Modifier.testTag("study_ai_bell_button"),
            )
          }
        }
      }

      // 2. Top Periwinkle Card: "What do you want to study?"
      item {
        RiseInBlock(index = 1, reduceMotion = reduceMotion) {
          val activeSubjectLabel = selectedSubjectFilterId?.let { subjectById[it]?.code } ?: "All courses"
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(UniDimens.CardRadius))
              .background(colors.periwinkle)
              .padding(18.dp)
              .testTag("study_ai_hero_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "What do you want to study?",
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink,
                modifier = Modifier.weight(1f),
              )
              Spacer(modifier = Modifier.width(8.dp))
              StatusPill(label = activeSubjectLabel, tone = StatusTone.Neutral)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Summarize lecture PDFs with formulas & exam points, practice 5 or 10-question quizzes, flip flashcards, and ask your PDF notes.",
              style = MaterialTheme.typography.bodySmall,
              color = colors.muted,
            )
            Spacer(modifier = Modifier.height(14.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              StatChip(
                icon = UniIconType.Spark,
                value = allResults.size.toString(),
                label = if (allResults.size == 1) "saved deck" else "saved decks",
              )
              StatChip(
                icon = UniIconType.Book,
                value = subjects.size.toString(),
                label = if (subjects.size == 1) "course" else "courses",
              )
              Box(
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .clip(CircleShape)
                  .background(colors.navIndicator)
                  .pressScaleClick(reduceMotion = reduceMotion) {
                    onOpenRevisionPlanner(selectedSubjectFilterId)
                  }
                  .testTag("study_ai_plan_revision_button")
                  .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "Plan my revision",
                  style = MaterialTheme.typography.labelMedium,
                  color = colors.navActiveIcon,
                )
              }
            }
            Spacer(modifier = Modifier.height(10.dp))
            StudyAiDisclaimerText(testTag = "study_ai_disclaimer")
          }
        }
      }

      // 3. Action Cards 2x2: Summarise PDF, Quiz me, Flashcards, Ask my notes
      item {
        RiseInBlock(index = 2, reduceMotion = reduceMotion) {
          Column(verticalArrangement = Arrangement.spacedBy(UniDimens.ItemGap)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(UniDimens.ItemGap),
            ) {
              ActionCard(
                title = "Summarise PDF",
                containerColor = colors.peachDeep,
                illustration = ActionIllustrationType.Note,
                onClick = { startPdfPickFlow(PdfPickPurpose.Summary) },
                reduceMotion = reduceMotion,
                modifier = Modifier.weight(1f),
                testTag = "study_ai_card_summarise",
              )
              ActionCard(
                title = "Quiz me",
                containerColor = colors.mustard,
                illustration = ActionIllustrationType.Quiz,
                onClick = {
                  val target = filteredResults.firstOrNull()
                  if (target != null) {
                    viewingFocusSection = StudyResultSectionFocus.Quiz
                    viewingResultId = target.id
                  } else {
                    startPdfPickFlow(PdfPickPurpose.Quiz)
                  }
                },
                reduceMotion = reduceMotion,
                modifier = Modifier.weight(1f),
                testTag = "study_ai_card_quiz",
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(UniDimens.ItemGap),
            ) {
              ActionCard(
                title = "Flashcards",
                containerColor = colors.mint,
                illustration = ActionIllustrationType.Flashcards,
                onClick = {
                  val target = filteredResults.firstOrNull()
                  if (target != null) {
                    flashcardsEntityId = target.id
                  } else {
                    onShowMessage("Summarise a PDF first to create flashcards")
                    startPdfPickFlow(PdfPickPurpose.Summary)
                  }
                },
                reduceMotion = reduceMotion,
                modifier = Modifier.weight(1f),
                testTag = "study_ai_card_flashcards",
              )
              ActionCard(
                title = "Ask my notes",
                containerColor = colors.butter,
                illustration = ActionIllustrationType.AskNotes,
                onClick = { showAskNotesSheet = true },
                reduceMotion = reduceMotion,
                modifier = Modifier.weight(1f),
                testTag = "study_ai_card_ask_notes",
              )
            }
          }
        }
      }

      // Generation state banner: Loading (with Cancel), Offline, LimitReached, or Error
      if (generationState !is StudyAiGenerationState.Idle) {
        item {
          StudyAiStatusBanner(
            state = generationState,
            onCancel = onCancelAnalysis,
            onDismiss = onDismissGenerationState,
          )
        }
      }

      // 4. Subject Filter Chips
      item {
        RiseInBlock(index = 3, reduceMotion = reduceMotion) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            val allSelected = selectedSubjectFilterId == null
            SubjectFilterChip(
              label = "All",
              isSelected = allSelected,
              onClick = { onSelectSubjectFilter(null) },
              testTag = "study_ai_filter_all",
            )
            subjects.forEach { subject ->
              val isSelected = selectedSubjectFilterId == subject.id
              SubjectFilterChip(
                label = subject.code,
                isSelected = isSelected,
                onClick = { onSelectSubjectFilter(subject.id) },
                testTag = "study_ai_filter_${subject.id}",
              )
            }
          }
        }
      }

      // 5. White Sheet "Recent" with saved results (open, rename, delete with undo)
      item {
        RiseInBlock(index = 4, reduceMotion = reduceMotion) {
          Surface(
            shape = RoundedCornerShape(UniDimens.SheetRadius),
            color = colors.surface,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("study_ai_recent_sheet"),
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
                  text = "Recent",
                  style = MaterialTheme.typography.titleMedium,
                  color = colors.ink,
                )
                Text(
                  text = "${filteredResults.size} saved",
                  style = MaterialTheme.typography.bodySmall,
                  color = colors.muted,
                )
              }

              Spacer(modifier = Modifier.height(12.dp))

              when (resultsState) {
                is StudyAiListUiState.Loading -> {
                  Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    CircularProgressIndicator(
                      color = colors.ink,
                      strokeWidth = 2.dp,
                      modifier = Modifier.size(26.dp),
                    )
                  }
                }

                is StudyAiListUiState.Error -> {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(16.dp))
                      .background(colors.pink)
                      .padding(16.dp),
                  ) {
                    Text(
                      text = resultsState.message,
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.ink,
                    )
                  }
                }

                is StudyAiListUiState.Success -> {
                  if (filteredResults.isEmpty()) {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 22.dp, horizontal = 8.dp)
                        .testTag("study_ai_empty_state"),
                      horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                      Box(
                        modifier = Modifier
                          .size(52.dp)
                          .clip(CircleShape)
                          .background(colors.peachDeep),
                        contentAlignment = Alignment.Center,
                      ) {
                        UniThinIcon(type = UniIconType.Spark, tint = colors.ink, size = 22.dp)
                      }
                      Spacer(modifier = Modifier.height(12.dp))
                      Text(
                        text = if (selectedSubjectFilterId == null) "No Study AI notes yet" else "No notes for this subject yet",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.ink,
                      )
                      Spacer(modifier = Modifier.height(6.dp))
                      Text(
                        text = if (subjects.isEmpty()) {
                          "Create a subject first, then upload a lecture PDF to save summaries and quizzes offline."
                        } else {
                          "Tap Summarise PDF above to create summaries, formulas, exam points, flashcards, and quizzes stored offline."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                      )
                      Spacer(modifier = Modifier.height(14.dp))
                      Box(
                        modifier = Modifier
                          .minimumInteractiveComponentSize()
                          .clip(CircleShape)
                          .background(colors.navIndicator)
                          .pressScaleClick(reduceMotion = reduceMotion) {
                            if (subjects.isEmpty()) onOpenSubjects() else startPdfPickFlow(PdfPickPurpose.Summary)
                          }
                          .padding(horizontal = 20.dp, vertical = 12.dp),
                      ) {
                        Text(
                          text = if (subjects.isEmpty()) "Add a subject" else "Pick PDF",
                          style = MaterialTheme.typography.labelLarge,
                          color = colors.navActiveIcon,
                        )
                      }
                    }
                  } else {
                    filteredResults.forEachIndexed { idx, item ->
                      val subjectCode = subjectById[item.subjectId]?.code ?: "Course"
                      val quizCount = remember(item.quizJson) {
                        runCatching { JSONArray(item.quizJson).length() }.getOrDefault(0)
                      }
                      val latestScore = remember(item.quizScoreHistoryJson) {
                        StudyAiRepository.parseScoreHistory(item.quizScoreHistoryJson).lastOrNull()
                      }

                      RecentStudyAiRow(
                        entity = item,
                        subjectCode = subjectCode,
                        quizCount = quizCount,
                        latestScoreLabel = latestScore?.let { "Best/Last ${it.score}/${it.total}" },
                        dateLabel = dateFormat.format(Date(item.createdAt)),
                        onOpen = {
                          viewingFocusSection = StudyResultSectionFocus.Summary
                          viewingResultId = item.id
                        },
                        onRename = { renamingResult = item },
                        onDelete = { onDeleteResult(item) },
                      )

                      if (idx < filteredResults.lastIndex) {
                        HorizontalDivider(
                          modifier = Modifier.padding(start = 52.dp),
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
  }

  // Ask before uploading file dialog (with subject selector and 5 / 10 question quiz selector)
  if (showUploadDialog) {
    val sizeSuffix = pendingPdfSizeLabel?.let { " ($it)" } ?: ""
    AlertDialog(
      onDismissRequest = { showUploadDialog = false },
      containerColor = colors.surface,
      shape = RoundedCornerShape(UniDimens.SheetRadius),
      title = {
        Text("Upload PDF to Study AI?", style = MaterialTheme.typography.titleLarge, color = colors.ink)
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "File: $pendingPdfName$sizeSuffix\n\n" +
              "Only this selected PDF will be sent securely via Firebase AI Logic to generate your summary, formulas, exam points, flashcards, and quiz. " +
              "University mail data and LMS links are never sent.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.ink,
          )
          Text(
            text = "Quiz length:",
            style = MaterialTheme.typography.labelMedium,
            color = colors.muted,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SubjectFilterChip(
              label = "5 questions",
              isSelected = selectedQuizCount == 5,
              onClick = { selectedQuizCount = 5 },
              testTag = "study_ai_quiz_len_5",
            )
            SubjectFilterChip(
              label = "10 questions",
              isSelected = selectedQuizCount == 10,
              onClick = { selectedQuizCount = 10 },
              testTag = "study_ai_quiz_len_10",
            )
          }
          if (subjects.isNotEmpty()) {
            Text(
              text = "Save under subject:",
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
                val isSelected = uploadTargetSubjectId == subject.id
                SubjectFilterChip(
                  label = subject.code,
                  isSelected = isSelected,
                  onClick = { uploadTargetSubjectId = subject.id },
                )
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            showUploadDialog = false
            val uri = pendingPdfUri ?: return@TextButton
            val targetId = uploadTargetSubjectId ?: subjects.firstOrNull()?.id
            if (targetId == null) {
              onShowMessage("Please create a subject first")
              return@TextButton
            }
            onAnalyzePdf(
              targetId,
              uri,
              pendingPdfName,
              selectedQuizCount,
              pendingPurpose == PdfPickPurpose.Quiz,
            )
          },
          modifier = Modifier.testTag("study_ai_page_confirm_upload"),
        ) {
          Text("Upload & Analyze", color = colors.ink)
        }
      },
      dismissButton = {
        TextButton(onClick = { showUploadDialog = false }) {
          Text("Cancel", color = colors.muted)
        }
      },
    )
  }

  // Rename Saved Result Dialog
  val renameTarget = renamingResult
  if (renameTarget != null) {
    var draftName by remember(renameTarget.id) { mutableStateOf(renameTarget.fileName) }
    AlertDialog(
      onDismissRequest = { renamingResult = null },
      containerColor = colors.surface,
      shape = RoundedCornerShape(UniDimens.SheetRadius),
      title = {
        Text("Rename study note", style = MaterialTheme.typography.titleLarge, color = colors.ink)
      },
      text = {
        OutlinedTextField(
          value = draftName,
          onValueChange = { draftName = it },
          label = { Text("Title") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("study_ai_rename_input"),
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onRenameResult(renameTarget.id, draftName)
            renamingResult = null
          },
          modifier = Modifier.testTag("study_ai_rename_confirm"),
        ) {
          Text("Save", color = colors.ink)
        }
      },
      dismissButton = {
        TextButton(onClick = { renamingResult = null }) {
          Text("Cancel", color = colors.muted)
        }
      },
    )
  }

  // Open Saved Result ModalBottomSheet (Summary, Formulas, Exam Points, Page Refs, Quiz + Explanations + Score History + Weak Topics)
  val openEntity = viewingResultId?.let { id -> allResults.firstOrNull { it.id == id } }
  if (openEntity != null) {
    StudyAiDetailSheet(
      entity = openEntity,
      subjectCode = subjectById[openEntity.subjectId]?.code ?: "Course",
      initialFocus = viewingFocusSection,
      onNewQuizFromPdf = {
        viewingResultId = null
        startPdfPickFlow(PdfPickPurpose.Quiz)
      },
      onRecordQuizScore = { score, total -> onRecordQuizScore(openEntity, score, total) },
      onAddWeakTopic = { topic -> onAddWeakTopicFromQuiz(openEntity.subjectId, topic) },
      onOpenFlashcards = {
        viewingResultId = null
        flashcardsEntityId = openEntity.id
      },
      onStartTopicFocus = { topic ->
        viewingResultId = null
        onStartTopicFocus(subjectById[openEntity.subjectId]?.code ?: "Course", topic)
      },
      onPlanRevision = {
        viewingResultId = null
        onOpenRevisionPlanner(openEntity.subjectId)
      },
      onDismiss = { viewingResultId = null },
      onRename = {
        viewingResultId = null
        renamingResult = openEntity
      },
      onDelete = {
        viewingResultId = null
        onDeleteResult(openEntity)
      },
    )
  }

  // Flashcards Sheet (3D flip animation, Know / Revise again persistence)
  val flashcardEntity = flashcardsEntityId?.let { id -> allResults.firstOrNull { it.id == id } }
  if (flashcardEntity != null) {
    StudyAiFlashcardsSheet(
      entity = flashcardEntity,
      reduceMotion = reduceMotion,
      onUpdateStatus = { idx, status ->
        onUpdateFlashcardStatus(flashcardEntity, idx, status)
      },
      onDismiss = { flashcardsEntityId = null },
    )
  }

  // Ask My Notes Sheet (Grounded PDF Q&A -> "Not found in this file." + upload consent + saved offline fallback search)
  if (showAskNotesSheet) {
    StudyAiAskNotesSheet(
      results = filteredResults,
      subjectById = subjectById,
      generationState = generationState,
      askNotesAnswer = askNotesAnswer,
      onAskPdf = onAskNotesFromPdf,
      onCancelGeneration = onCancelAnalysis,
      onDismissGenerationState = onDismissGenerationState,
      onClearAnswer = onClearAskNotesAnswer,
      onOpenResult = { entity ->
        showAskNotesSheet = false
        viewingFocusSection = StudyResultSectionFocus.Summary
        viewingResultId = entity.id
      },
      onDismiss = {
        onClearAskNotesAnswer()
        showAskNotesSheet = false
      },
    )
  }
}

@Composable
private fun StudyAiDisclaimerText(
  testTag: String? = null,
) {
  val colors = UniTheme.colors
  Row(
    modifier = (if (testTag != null) Modifier.testTag(testTag) else Modifier)
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(colors.surface.copy(alpha = 0.65f))
      .padding(horizontal = 10.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    UniThinIcon(type = UniIconType.Spark, tint = colors.muted, size = 14.dp)
    Text(
      text = STUDY_AI_DISCLAIMER,
      style = MaterialTheme.typography.labelSmall,
      color = colors.muted,
    )
  }
}

@Composable
private fun SubjectFilterChip(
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
      .background(if (isSelected) colors.navIndicator else colors.surface)
      .clickable(role = Role.Tab, onClick = onClick)
      .semantics { selected = isSelected }
      .padding(horizontal = 16.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = if (isSelected) colors.navActiveIcon else colors.ink,
      maxLines = 1,
    )
  }
}

@Composable
private fun StudyAiStatusBanner(
  state: StudyAiGenerationState,
  onCancel: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = UniTheme.colors
  val (bg, title, body) = when (state) {
    is StudyAiGenerationState.Loading -> Triple(
      colors.peachDeep,
      "Working on '${state.fileName}'...",
      "Only this selected PDF is used. Mail data and LMS links stay off.",
    )
    is StudyAiGenerationState.Offline -> Triple(
      colors.periwinkle,
      "You're offline",
      state.message,
    )
    is StudyAiGenerationState.LimitReached -> Triple(
      colors.butter,
      "Free-tier limit reached",
      state.message,
    )
    is StudyAiGenerationState.Error -> Triple(
      colors.pink,
      "Couldn't process PDF",
      state.message,
    )
    StudyAiGenerationState.Idle -> return
  }

  Surface(
    shape = RoundedCornerShape(UniDimens.CardRadius),
    color = bg,
    shadowElevation = 0.dp,
    modifier = Modifier.fillMaxWidth().testTag("study_ai_status_banner"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (state is StudyAiGenerationState.Loading) {
        CircularProgressIndicator(
          modifier = Modifier.size(24.dp),
          color = colors.ink,
          strokeWidth = 2.dp,
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(text = title, style = MaterialTheme.typography.titleSmall, color = colors.ink)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = body, style = MaterialTheme.typography.bodySmall, color = colors.muted)
      }
      if (state is StudyAiGenerationState.Loading) {
        Box(
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(colors.surface)
            .clickable(role = Role.Button, onClick = onCancel)
            .testTag("study_ai_cancel_button")
            .padding(horizontal = 14.dp, vertical = 10.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text("Cancel", style = MaterialTheme.typography.labelMedium, color = colors.ink)
        }
      } else {
        TextButton(onClick = onDismiss) {
          Text("Dismiss", color = colors.ink)
        }
      }
    }
  }
}

@Composable
private fun RecentStudyAiRow(
  entity: StudyAiEntity,
  subjectCode: String,
  quizCount: Int,
  latestScoreLabel: String?,
  dateLabel: String,
  onOpen: () -> Unit,
  onRename: () -> Unit,
  onDelete: () -> Unit,
) {
  val colors = UniTheme.colors
  val meta = buildString {
    append("$subjectCode • ${quizCount}Q Quiz")
    if (!latestScoreLabel.isNullOrBlank()) {
      append(" • $latestScoreLabel")
    }
    append(" • $dateLabel")
  }
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .clickable(role = Role.Button, onClick = onOpen)
      .testTag("study_ai_recent_row_${entity.id}")
      .padding(vertical = 8.dp, horizontal = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .size(42.dp)
        .clip(CircleShape)
        .background(colors.periwinkle),
      contentAlignment = Alignment.Center,
    ) {
      UniThinIcon(type = UniIconType.Spark, tint = colors.ink, size = 18.dp)
    }

    Spacer(modifier = Modifier.width(10.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = entity.fileName,
        style = MaterialTheme.typography.titleSmall,
        color = colors.ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = meta,
        style = MaterialTheme.typography.bodySmall,
        color = colors.muted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Box(
      modifier = Modifier
        .size(48.dp)
        .minimumInteractiveComponentSize()
        .clip(CircleShape)
        .clickable(role = Role.Button, onClick = onRename)
        .testTag("study_ai_rename_${entity.id}")
        .semantics { contentDescription = "Rename ${entity.fileName}" },
      contentAlignment = Alignment.Center,
    ) {
      UniThinIcon(type = UniIconType.Edit, tint = colors.muted, size = 17.dp)
    }

    Box(
      modifier = Modifier
        .size(48.dp)
        .minimumInteractiveComponentSize()
        .clip(CircleShape)
        .clickable(role = Role.Button, onClick = onDelete)
        .testTag("study_ai_delete_${entity.id}")
        .semantics { contentDescription = "Delete ${entity.fileName}" },
      contentAlignment = Alignment.Center,
    ) {
      UniThinIcon(type = UniIconType.Trash, tint = colors.overdueDot, size = 17.dp)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun StudyAiDetailSheet(
  entity: StudyAiEntity,
  subjectCode: String,
  initialFocus: StudyResultSectionFocus,
  onNewQuizFromPdf: () -> Unit,
  onRecordQuizScore: (score: Int, total: Int) -> Unit,
  onAddWeakTopic: (String) -> Unit,
  onOpenFlashcards: () -> Unit,
  onStartTopicFocus: (String) -> Unit,
  onPlanRevision: () -> Unit,
  onDismiss: () -> Unit,
  onRename: () -> Unit,
  onDelete: () -> Unit,
) {
  val colors = UniTheme.colors
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedTab by remember(entity.id, initialFocus) { mutableStateOf(initialFocus) }

  val keyPoints = remember(entity.keyPointsJson) {
    runCatching { StudyAiRepository.parseStringArray(JSONArray(entity.keyPointsJson)) }.getOrDefault(emptyList())
  }
  val formulas = remember(entity.formulasJson) {
    runCatching { StudyAiRepository.parseStringArray(JSONArray(entity.formulasJson)) }.getOrDefault(emptyList())
  }
  val likelyExamPoints = remember(entity.likelyExamPointsJson) {
    runCatching { StudyAiRepository.parseStringArray(JSONArray(entity.likelyExamPointsJson)) }.getOrDefault(emptyList())
  }
  val pageReferences = remember(entity.pageReferencesJson) {
    runCatching { StudyAiRepository.parseStringArray(JSONArray(entity.pageReferencesJson)) }.getOrDefault(emptyList())
  }
  val scoreHistory = remember(entity.quizScoreHistoryJson) {
    StudyAiRepository.parseScoreHistory(entity.quizScoreHistoryJson).reversed()
  }

  val quizList: List<QuizQuestion> = remember(entity.quizJson) {
    runCatching {
      val arr = JSONArray(entity.quizJson)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val q = obj.optString("question", "").trim()
          val optArr = obj.optJSONArray("options") ?: JSONArray()
          val opts = (0 until optArr.length()).map { optArr.optString(it, "") }
          val correct = obj.optInt("correctAnswerIndex", 0)
          val explanation = obj.optString("explanation", "").trim()
          val topicHint = obj.optString("topicHint", "").trim()
          if (q.isNotBlank() && opts.isNotEmpty()) {
            add(
              QuizQuestion(
                question = q,
                options = opts,
                correctAnswerIndex = correct,
                explanation = explanation,
                topicHint = topicHint,
              ),
            )
          }
        }
      }
    }.getOrDefault(emptyList())
  }

  val userAnswers = remember(entity.id) { mutableStateMapOf<Int, Int>() }
  val addedWeakTopics = remember(entity.id) { mutableStateMapOf<Int, Boolean>() }
  var savedAttemptForCurrentAnswers by remember(entity.id) { mutableStateOf(false) }

  val correctCount = quizList.indices.count { userAnswers[it] == quizList[it].correctAnswerIndex }
  val allAnswered = quizList.isNotEmpty() && userAnswers.size == quizList.size

  LaunchedEffect(allAnswered, entity.id) {
    if (allAnswered && !savedAttemptForCurrentAnswers) {
      savedAttemptForCurrentAnswers = true
      onRecordQuizScore(correctCount, quizList.size)
    }
  }

  val scoreDateFormat = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.US) }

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
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(text = subjectCode, style = MaterialTheme.typography.labelMedium, color = colors.muted)
          Text(
            text = entity.fileName,
            style = MaterialTheme.typography.titleLarge,
            color = colors.ink,
          )
        }
        RoundIconButton(
          icon = UniIconType.Edit,
          contentDescription = "Rename note",
          onClick = onRename,
        )
        Spacer(modifier = Modifier.width(8.dp))
        RoundIconButton(
          icon = UniIconType.Trash,
          contentDescription = "Delete note",
          containerColor = colors.pink,
          onClick = onDelete,
        )
      }

      // Summary / Quiz / Flashcards switch pills
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SubjectFilterChip(
          label = "Summary & Notes",
          isSelected = selectedTab == StudyResultSectionFocus.Summary,
          onClick = { selectedTab = StudyResultSectionFocus.Summary },
          testTag = "study_ai_tab_summary",
        )
        SubjectFilterChip(
          label = "Quiz (${quizList.size}Q)",
          isSelected = selectedTab == StudyResultSectionFocus.Quiz,
          onClick = { selectedTab = StudyResultSectionFocus.Quiz },
          testTag = "study_ai_tab_quiz",
        )
        SubjectFilterChip(
          label = "Flashcards",
          isSelected = false,
          onClick = onOpenFlashcards,
          testTag = "study_ai_tab_flashcards",
        )
      }

      if (selectedTab == StudyResultSectionFocus.Summary) {
        Surface(
          shape = RoundedCornerShape(UniDimens.CardRadius),
          color = colors.peachDeep,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = "Summary", style = MaterialTheme.typography.titleSmall, color = colors.ink)
            Text(text = entity.summary, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
          }
        }

        if (keyPoints.isNotEmpty()) {
          Text(text = "Key Points", style = MaterialTheme.typography.titleSmall, color = colors.ink)
          keyPoints.forEach { kp ->
            Text(text = "• $kp", style = MaterialTheme.typography.bodySmall, color = colors.ink)
          }
        }

        Text(text = "Important Formulas", style = MaterialTheme.typography.titleSmall, color = colors.ink)
        if (formulas.isEmpty()) {
          Text(text = "No formulas found in this document.", style = MaterialTheme.typography.bodySmall, color = colors.muted)
        } else {
          formulas.forEach { f ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = colors.periwinkle.copy(alpha = 0.5f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = f,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                color = colors.ink,
                modifier = Modifier.padding(12.dp),
              )
            }
          }
        }

        if (likelyExamPoints.isNotEmpty()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Likely Exam Points",
              style = MaterialTheme.typography.titleSmall,
              color = colors.ink,
              modifier = Modifier.testTag("study_ai_likely_exam_heading"),
            )
            Box(
              modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(CircleShape)
                .background(colors.periwinkle)
                .clickable(role = Role.Button, onClick = onPlanRevision)
                .testTag("study_ai_detail_plan_revision")
                .padding(horizontal = 12.dp, vertical = 10.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text("Plan revision", style = MaterialTheme.typography.labelSmall, color = colors.ink)
            }
          }
          Surface(
            shape = RoundedCornerShape(UniDimens.CardRadius),
            color = colors.butter.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              likelyExamPoints.forEach { point ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "★ $point",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.ink,
                    modifier = Modifier.weight(1f),
                  )
                  Box(
                    modifier = Modifier
                      .heightIn(min = 48.dp)
                      .clip(CircleShape)
                      .background(colors.mustard)
                      .clickable(role = Role.Button) { onStartTopicFocus(point.take(48)) }
                      .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text("Focus", style = MaterialTheme.typography.labelSmall, color = colors.ink)
                  }
                }
              }
            }
          }
        }

        if (pageReferences.isNotEmpty()) {
          Text(
            text = "Page Numbers & Sections",
            style = MaterialTheme.typography.titleSmall,
            color = colors.ink,
            modifier = Modifier.testTag("study_ai_page_refs_heading"),
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            pageReferences.forEach { ref ->
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.canvas,
              ) {
                Text(
                  text = ref,
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.ink,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            }
          }
        }
      } else {
        // Quiz Tab
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(text = "Practice Quiz", style = MaterialTheme.typography.titleMedium, color = colors.ink)
            if (userAnswers.isNotEmpty()) {
              Text(
                text = "Answered ${userAnswers.size}/${quizList.size} • Score: $correctCount/${quizList.size}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
              )
            }
          }
          Box(
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .background(colors.mustard)
              .clickable(role = Role.Button, onClick = onNewQuizFromPdf)
              .testTag("study_ai_new_quiz_pdf_button")
              .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text("New PDF Quiz", style = MaterialTheme.typography.labelMedium, color = colors.ink)
          }
        }

        if (scoreHistory.isNotEmpty()) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.canvas,
            modifier = Modifier.fillMaxWidth().testTag("study_ai_score_history_card"),
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(text = "Score History", style = MaterialTheme.typography.labelMedium, color = colors.ink)
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                scoreHistory.take(5).forEach { attempt ->
                  val pct = if (attempt.total > 0) (attempt.score * 100) / attempt.total else 0
                  StatusPill(
                    label = "${attempt.score}/${attempt.total} ($pct%) • ${scoreDateFormat.format(Date(attempt.timestamp))}",
                    tone = if (pct >= 70) StatusTone.Done else StatusTone.DueSoon,
                  )
                }
              }
            }
          }
        }

        if (quizList.isEmpty()) {
          Text(text = "No quiz questions saved for this item.", style = MaterialTheme.typography.bodyMedium, color = colors.muted)
        } else {
          quizList.forEachIndexed { qIdx, qItem ->
            val selectedOpt = userAnswers[qIdx]
            val answered = selectedOpt != null
            val isWrong = answered && selectedOpt != qItem.correctAnswerIndex

            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(text = "Q${qIdx + 1}. ${qItem.question}", style = MaterialTheme.typography.bodyMedium, color = colors.ink)
              qItem.options.forEachIndexed { optIdx, optText ->
                val isSelected = selectedOpt == optIdx
                val isCorrect = qItem.correctAnswerIndex == optIdx
                val bg = when {
                  answered && isCorrect -> colors.mint
                  answered && isSelected && !isCorrect -> colors.pink
                  isSelected -> colors.peachDeep
                  else -> colors.canvas
                }
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = bg,
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.RadioButton) {
                      if (!answered) userAnswers[qIdx] = optIdx
                    },
                ) {
                  Box(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                  ) {
                    Text(text = optText, style = MaterialTheme.typography.bodySmall, color = colors.ink)
                  }
                }
              }

              if (answered) {
                val explanationText = qItem.explanation.ifBlank {
                  val correctLabel = qItem.options.getOrElse(qItem.correctAnswerIndex) { "" }
                  if (correctLabel.isNotBlank()) "Correct answer: $correctLabel" else "Reviewed."
                }
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = if (isWrong) colors.pink.copy(alpha = 0.45f) else colors.mint.copy(alpha = 0.45f),
                  modifier = Modifier.fillMaxWidth().testTag("study_ai_quiz_explanation_$qIdx"),
                ) {
                  Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                      text = (if (isWrong) "Not quite — " else "Correct — ") + explanationText,
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.ink,
                    )
                    if (isWrong) {
                      val weakLabel = qItem.topicHint.ifBlank { qItem.question.take(55) }
                      val alreadyAdded = addedWeakTopics[qIdx] == true
                      FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        Box(
                          modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(if (alreadyAdded) colors.mint else colors.surface)
                            .clickable(role = Role.Button) {
                              if (!alreadyAdded) {
                                addedWeakTopics[qIdx] = true
                                onAddWeakTopic(weakLabel)
                              }
                            }
                            .testTag("study_ai_add_weak_topic_$qIdx")
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                          contentAlignment = Alignment.CenterStart,
                        ) {
                          Text(
                            text = if (alreadyAdded) "Added to weak topics ✓" else "Add \"$weakLabel\" to weak topics",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.ink,
                          )
                        }
                        Box(
                          modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(colors.mustard)
                            .clickable(role = Role.Button) { onStartTopicFocus(weakLabel) }
                            .testTag("study_ai_quiz_focus_$qIdx")
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                          contentAlignment = Alignment.Center,
                        ) {
                          Text(
                            text = "Start Focus",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.ink,
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          if (userAnswers.isNotEmpty()) {
            TextButton(
              onClick = {
                userAnswers.clear()
                addedWeakTopics.clear()
                savedAttemptForCurrentAnswers = false
              },
              modifier = Modifier.heightIn(min = 48.dp),
            ) {
              Text("Retake Quiz", color = colors.ink)
            }
          }
        }
      }

      StudyAiDisclaimerText()
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudyAiFlashcardsSheet(
  entity: StudyAiEntity,
  reduceMotion: Boolean,
  onUpdateStatus: (cardIndex: Int, status: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = UniTheme.colors
  val density = LocalDensity.current.density
  val cards = remember(entity.flashcardsJson, entity.keyPointsJson, entity.formulasJson) {
    StudyAiRepository.parseFlashcardsFromEntity(entity)
  }
  val statusMap = remember(entity.flashcardStatusJson) {
    runCatching {
      val obj = JSONObject(entity.flashcardStatusJson)
      buildMap {
        val keys = obj.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          val idx = k.toIntOrNull()
          if (idx != null) put(idx, obj.optString(k, ""))
        }
      }
    }.getOrDefault(emptyMap())
  }

  var index by remember(entity.id) { mutableIntStateOf(0) }
  var isFlipped by remember(entity.id, index) { mutableStateOf(false) }

  val rotation by animateFloatAsState(
    targetValue = if (isFlipped) 180f else 0f,
    animationSpec = tween(durationMillis = if (reduceMotion) 0 else 360),
    label = "flashcard_flip_rotation",
  )

  val knownCount = cards.indices.count { statusMap[it] == "know" }
  val reviseCount = cards.indices.count { statusMap[it] == "revise" }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = colors.surface,
    shape = RoundedCornerShape(topStart = UniDimens.SheetRadius, topEnd = UniDimens.SheetRadius),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Flashcards • ${entity.fileName}",
          style = MaterialTheme.typography.titleMedium,
          color = colors.ink,
          modifier = Modifier.weight(1f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        StatusPill(label = "$knownCount Know • $reviseCount Revise", tone = StatusTone.Neutral)
      }

      if (cards.isEmpty()) {
        Text(
          text = "No flashcards or key points available in this note yet.",
          style = MaterialTheme.typography.bodyMedium,
          color = colors.muted,
        )
      } else {
        val safeIdx = index.coerceIn(0, cards.lastIndex)
        val card = cards[safeIdx]
        val cardStatus = statusMap[safeIdx]
        val showBack = rotation > 90f

        Surface(
          shape = RoundedCornerShape(UniDimens.CardRadius),
          color = when {
            showBack && cardStatus == "know" -> colors.mint
            showBack && cardStatus == "revise" -> colors.butter
            showBack -> colors.periwinkle
            else -> colors.peachDeep
          },
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 190.dp)
            .graphicsLayer {
              rotationY = rotation
              cameraDistance = 12f * density
            }
            .clip(RoundedCornerShape(UniDimens.CardRadius))
            .clickable(role = Role.Button) { isFlipped = !isFlipped }
            .testTag("study_ai_flashcard_surface"),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp)
              .graphicsLayer {
                if (showBack) rotationY = 180f
              },
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              val sideLabel = if (showBack) "Answer ${safeIdx + 1}/${cards.size}" else "Prompt ${safeIdx + 1}/${cards.size}"
              StatusPill(label = sideLabel, tone = StatusTone.Neutral)
              if (card.pageReference.isNotBlank()) {
                StatusPill(label = card.pageReference, tone = StatusTone.Done)
              }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
              text = if (showBack) card.back else card.front,
              style = MaterialTheme.typography.titleSmall,
              color = colors.ink,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
              text = if (showBack) "Tap card to see prompt" else "Tap card to flip for answer",
              style = MaterialTheme.typography.labelSmall,
              color = colors.muted,
            )
          }
        }

        // "Know" / "Revise again" 48dp buttons
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .background(colors.butter)
              .clickable(role = Role.Button) {
                onUpdateStatus(safeIdx, "revise")
                isFlipped = false
                index = (safeIdx + 1) % cards.size
              }
              .testTag("study_ai_flashcard_revise"),
            contentAlignment = Alignment.Center,
          ) {
            Text("Revise again", style = MaterialTheme.typography.labelLarge, color = colors.ink)
          }
          Box(
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .background(colors.mint)
              .clickable(role = Role.Button) {
                onUpdateStatus(safeIdx, "know")
                isFlipped = false
                index = (safeIdx + 1) % cards.size
              }
              .testTag("study_ai_flashcard_know"),
            contentAlignment = Alignment.Center,
          ) {
            Text("Know", style = MaterialTheme.typography.labelLarge, color = colors.ink)
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          TextButton(
            onClick = {
              isFlipped = false
              if (safeIdx > 0) index = safeIdx - 1
            },
            enabled = safeIdx > 0,
            modifier = Modifier.heightIn(min = 48.dp),
          ) {
            Text("Previous", color = colors.ink)
          }
          TextButton(
            onClick = {
              isFlipped = false
              index = (safeIdx + 1) % cards.size
            },
            modifier = Modifier.heightIn(min = 48.dp),
          ) {
            Text("Next card", color = colors.ink)
          }
        }
      }

      StudyAiDisclaimerText()
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudyAiAskNotesSheet(
  results: List<StudyAiEntity>,
  subjectById: Map<Long, SubjectEntity>,
  generationState: StudyAiGenerationState,
  askNotesAnswer: AskNotesAnswer?,
  onAskPdf: (uri: Uri, fileName: String, question: String) -> Unit,
  onCancelGeneration: () -> Unit,
  onDismissGenerationState: () -> Unit,
  onClearAnswer: () -> Unit,
  onOpenResult: (StudyAiEntity) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = UniTheme.colors
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var selectedPdfUri by remember { mutableStateOf<Uri?>(null) }
  var selectedPdfName by remember { mutableStateOf<String?>(null) }
  var selectedPdfSize by remember { mutableStateOf<String?>(null) }
  var question by remember { mutableStateOf("") }
  var showConfirmUpload by remember { mutableStateOf(false) }

  val pdfPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      val (name, size) = queryPdfMetadata(context, uri)
      selectedPdfUri = uri
      selectedPdfName = name
      selectedPdfSize = size
      onClearAnswer()
    }
  }

  val matchingLocal = remember(question, results) {
    val q = question.trim()
    if (q.isEmpty()) results.take(3) else results.filter {
      it.fileName.contains(q, ignoreCase = true) ||
        it.summary.contains(q, ignoreCase = true) ||
        it.keyPointsJson.contains(q, ignoreCase = true) ||
        it.formulasJson.contains(q, ignoreCase = true)
    }.take(3)
  }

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
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(text = "Ask my notes", style = MaterialTheme.typography.titleMedium, color = colors.ink)
      Text(
        text = "Pick a PDF and ask a question. Answers come strictly from that file or report \"Not found in this file.\"",
        style = MaterialTheme.typography.bodySmall,
        color = colors.muted,
      )

      // PDF selector pill
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.canvas)
            .clickable(role = Role.Button) {
              pdfPickerLauncher.launch(arrayOf("application/pdf"))
            }
            .testTag("study_ai_ask_pick_pdf")
            .padding(horizontal = 14.dp, vertical = 12.dp),
          contentAlignment = Alignment.CenterStart,
        ) {
          Text(
            text = selectedPdfName?.let { name ->
              val sizeStr = selectedPdfSize?.let { " ($it)" } ?: ""
              "PDF: $name$sizeStr"
            } ?: "Choose PDF file...",
            style = MaterialTheme.typography.bodySmall,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      OutlinedTextField(
        value = question,
        onValueChange = { question = it },
        label = { Text("Ask a question about this PDF...") },
        modifier = Modifier.fillMaxWidth().testTag("study_ai_ask_input"),
      )

      val canSubmit = selectedPdfUri != null && question.isNotBlank() && generationState !is StudyAiGenerationState.Loading
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .minimumInteractiveComponentSize()
          .clip(CircleShape)
          .background(if (canSubmit) colors.navIndicator else colors.canvas)
          .clickable(role = Role.Button) {
            if (selectedPdfUri == null) {
              pdfPickerLauncher.launch(arrayOf("application/pdf"))
            } else if (question.isNotBlank() && generationState !is StudyAiGenerationState.Loading) {
              showConfirmUpload = true
            }
          }
          .testTag("study_ai_ask_submit_button"),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = if (selectedPdfUri == null) "Pick PDF to Ask" else "Ask PDF",
          style = MaterialTheme.typography.labelLarge,
          color = if (canSubmit) colors.navActiveIcon else colors.muted,
        )
      }

      if (generationState !is StudyAiGenerationState.Idle) {
        StudyAiStatusBanner(
          state = generationState,
          onCancel = onCancelGeneration,
          onDismiss = onDismissGenerationState,
        )
      }

      if (askNotesAnswer != null) {
        Surface(
          shape = RoundedCornerShape(UniDimens.CardRadius),
          color = if (askNotesAnswer.foundInFile) colors.mint else colors.butter,
          modifier = Modifier.fillMaxWidth().testTag("study_ai_ask_answer_card"),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              StatusPill(
                label = if (askNotesAnswer.foundInFile) "Found in PDF" else "Not found in this file.",
                tone = if (askNotesAnswer.foundInFile) StatusTone.Done else StatusTone.Neutral,
              )
              if (askNotesAnswer.foundInFile && askNotesAnswer.pageReference.isNotBlank()) {
                StatusPill(label = askNotesAnswer.pageReference, tone = StatusTone.Neutral)
              }
            }
            Text(
              text = askNotesAnswer.answer,
              style = MaterialTheme.typography.bodyMedium,
              color = colors.ink,
            )
          }
        }
      }

      if (matchingLocal.isNotEmpty()) {
        HorizontalDivider(color = colors.canvas)
        Text(
          text = if (question.isBlank()) "Saved offline decks" else "Saved notes matching \"${question.trim()}\"",
          style = MaterialTheme.typography.labelMedium,
          color = colors.muted,
        )
        matchingLocal.forEach { entity ->
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.canvas,
            modifier = Modifier
              .fillMaxWidth()
              .clickable(role = Role.Button) { onOpenResult(entity) },
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "${subjectById[entity.subjectId]?.code ?: "Course"} • ${entity.fileName}",
                style = MaterialTheme.typography.titleSmall,
                color = colors.ink,
              )
              Text(
                text = entity.summary,
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      StudyAiDisclaimerText()
    }
  }

  if (showConfirmUpload) {
    val fileName = selectedPdfName ?: "study_document.pdf"
    val sizeSuffix = selectedPdfSize?.let { " ($it)" } ?: ""
    AlertDialog(
      onDismissRequest = { showConfirmUpload = false },
      containerColor = colors.surface,
      shape = RoundedCornerShape(UniDimens.SheetRadius),
      title = {
        Text("Upload PDF to ask your question?", style = MaterialTheme.typography.titleLarge, color = colors.ink)
      },
      text = {
        Text(
          text = "File: $fileName$sizeSuffix\n\n" +
            "Only this selected PDF and your question will be sent via Firebase AI Logic. " +
            "University mail data and LMS links are never sent.",
          style = MaterialTheme.typography.bodyMedium,
          color = colors.ink,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showConfirmUpload = false
            val uri = selectedPdfUri ?: return@TextButton
            onAskPdf(uri, fileName, question)
          },
          modifier = Modifier.testTag("study_ai_ask_confirm_upload"),
        ) {
          Text("Upload & Ask", color = colors.ink)
        }
      },
      dismissButton = {
        TextButton(onClick = { showConfirmUpload = false }) {
          Text("Cancel", color = colors.muted)
        }
      },
    )
  }
}

private fun queryPdfMetadata(context: android.content.Context, uri: Uri): Pair<String, String?> {
  var resolvedName = "study_document.pdf"
  var resolvedSize: String? = null
  context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
    if (cursor.moveToFirst()) {
      val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
      if (nameIdx >= 0) {
        resolvedName = cursor.getString(nameIdx) ?: "study_document.pdf"
      }
      val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
      if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
        resolvedSize = formatBytesLabel(cursor.getLong(sizeIdx))
      }
    }
  }
  return resolvedName to resolvedSize
}

private fun formatBytesLabel(bytes: Long): String {
  if (bytes <= 0L) return "Unknown size"
  val kb = bytes / 1024.0
  val mb = kb / 1024.0
  return if (mb >= 1.0) {
    String.format(Locale.US, "%.1f MB", mb)
  } else {
    String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
  }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun StudyAiScreenPreview() {
  val subjects = listOf(
    SubjectWithDetails(
      subject = SubjectEntity(id = 1, code = "EEX3410", name = "Electrical Circuits", paletteKey = "Periwinkle", iconKey = "Book"),
      weakTopics = emptyList(),
      photos = emptyList(),
    ),
  )
  UniPlannerTheme(darkTheme = false) {
    PeachCanvasBackground {
      StudyAiScreen(
        resultsState = StudyAiListUiState.Success(
          listOf(
            StudyAiEntity(
              id = 1,
              subjectId = 1,
              fileName = "Week3_Circuits.pdf",
              summary = "Covers Ohm's law, series-parallel resistors, and Kirchhoff's loop rule.",
              keyPointsJson = """["V = I * R (p. 2)","KVL loop sum = 0 (p. 4)"]""",
              formulasJson = """["V = I * R"]""",
              quizJson = """[{"question":"Unit of resistance?","options":["Volt","Ohm","Amp","Watt"],"correctAnswerIndex":1,"explanation":"Resistance is measured in Ohms."}]""",
              likelyExamPointsJson = """["Apply KVL to two-loop resistor network"]""",
              pageReferencesJson = """["p. 2: Ohm's Law","p. 4: KVL"]""",
            ),
          ),
        ),
        subjectsState = SubjectsUiState.Success(subjects),
        selectedSubjectFilterId = null,
        generationState = StudyAiGenerationState.Idle,
        askNotesAnswer = null,
        openResultRequestId = null,
        onConsumeOpenResultRequest = {},
        onSelectSubjectFilter = {},
        onAnalyzePdf = { _, _, _, _, _ -> },
        onAskNotesFromPdf = { _, _, _ -> },
        onClearAskNotesAnswer = {},
        onRecordQuizScore = { _, _, _ -> },
        onUpdateFlashcardStatus = { _, _, _ -> },
        onAddWeakTopicFromQuiz = { _, _ -> },
        onCancelAnalysis = {},
        onDismissGenerationState = {},
        onRenameResult = { _, _ -> },
        onDeleteResult = {},
        onOpenSubjects = {},
        onShowMessage = {},
        onBack = {},
        onBellClick = {},
        reduceMotion = true,
      )
    }
  }
}
