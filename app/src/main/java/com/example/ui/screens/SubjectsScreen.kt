package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.local.SubjectEntity
import com.example.data.local.SubjectPhotoEntity
import com.example.data.local.SubjectWithDetails
import com.example.data.local.WeakTopicEntity
import com.example.ui.components.ListRow
import com.example.ui.components.PeachCanvasBackground
import com.example.ui.components.RiseInBlock
import com.example.ui.components.RoundIconButton
import com.example.ui.components.StatChip
import com.example.ui.components.StatusTone
import com.example.ui.components.UniIconType
import com.example.ui.components.UniThinIcon
import com.example.ui.components.pressScaleClick
import com.example.ui.theme.UniDimens
import com.example.ui.theme.UniPlannerTheme
import com.example.ui.theme.UniTheme
import com.example.ui.viewmodel.SubjectsUiState
import java.io.File

enum class SubjectPalette(val key: String) {
  Periwinkle("Periwinkle"),
  PeachDeep("PeachDeep"),
  Mustard("Mustard"),
  Mint("Mint"),
  Pink("Pink"),
  Butter("Butter");

  companion object {
    fun fromKey(key: String): SubjectPalette =
      entries.firstOrNull { it.key == key } ?: Periwinkle
  }
}

enum class SubjectIconOption(val key: String, val icon: UniIconType) {
  Book("Book", UniIconType.Book),
  Tasks("Tasks", UniIconType.Tasks),
  Focus("Focus", UniIconType.Focus),
  Note("Note", UniIconType.Note),
  Spark("Spark", UniIconType.Spark),
  Deadlines("Deadlines", UniIconType.Deadlines);

  companion object {
    fun fromKey(key: String): UniIconType =
      entries.firstOrNull { it.key == key }?.icon ?: UniIconType.Book
  }
}

@Composable
fun SubjectsScreen(
  uiState: SubjectsUiState,
  selectedSubjectId: Long?,
  onSelectSubject: (Long?) -> Unit,
  onSaveSubject: (
    existingId: Long?,
    code: String,
    name: String,
    paletteKey: String,
    iconKey: String,
    notes: String,
  ) -> Unit,
  onUpdateNotes: (subjectId: Long, notes: String) -> Unit,
  onDeleteSubject: (subjectId: Long) -> Unit,
  onAddWeakTopic: (subjectId: Long, title: String) -> Unit,
  onToggleWeakTopic: (topicId: Long, revised: Boolean) -> Unit,
  onDeleteWeakTopic: (topicId: Long) -> Unit,
  onAddPhotoFromPicker: (subjectId: Long, uri: android.net.Uri) -> Unit,
  onPrepareCameraCapture: () -> Pair<File, android.net.Uri>?,
  onSaveCapturedPhoto: (subjectId: Long, tempFile: File) -> Unit,
  onDeletePhoto: (SubjectPhotoEntity) -> Unit,
  onOpenStudyAiForSubject: (Long) -> Unit = {},
  onStartTopicFocus: (subjectCode: String, topicTitle: String) -> Unit = { _, _ -> },
  onOpenRevisionPlanner: (subjectId: Long) -> Unit = {},
  onShowMessage: (String) -> Unit,
  onBack: () -> Unit,
  onBellClick: () -> Unit,
  hasBadge: Boolean = false,
  modifier: Modifier = Modifier,
  reduceMotion: Boolean = false,
) {
  var showEditorForSubject by remember { mutableStateOf<SubjectEntity?>(null) }
  var isCreatingNew by remember { mutableStateOf(false) }
  var confirmDeleteSubject by remember { mutableStateOf<SubjectEntity?>(null) }
  var previewPhoto by remember { mutableStateOf<SubjectPhotoEntity?>(null) }

  SubjectsScreenContent(
    uiState = uiState,
    selectedSubjectId = selectedSubjectId,
    onSelectSubject = onSelectSubject,
    onOpenCreate = {
      isCreatingNew = true
      showEditorForSubject = null
    },
    onOpenEdit = { entity ->
      isCreatingNew = false
      showEditorForSubject = entity
    },
    onRequestDelete = { entity ->
      confirmDeleteSubject = entity
    },
    onUpdateNotes = onUpdateNotes,
    onAddWeakTopic = onAddWeakTopic,
    onToggleWeakTopic = onToggleWeakTopic,
    onDeleteWeakTopic = onDeleteWeakTopic,
    onAddPhotoFromPicker = onAddPhotoFromPicker,
    onPrepareCameraCapture = onPrepareCameraCapture,
    onSaveCapturedPhoto = onSaveCapturedPhoto,
    onPreviewPhoto = { previewPhoto = it },
    onDeletePhoto = onDeletePhoto,
    onOpenStudyAiForSubject = onOpenStudyAiForSubject,
    onStartTopicFocus = onStartTopicFocus,
    onOpenRevisionPlanner = onOpenRevisionPlanner,
    onShowMessage = onShowMessage,
    onBack = onBack,
    onBellClick = onBellClick,
    hasBadge = hasBadge,
    reduceMotion = reduceMotion,
    modifier = modifier,
  )

  if (isCreatingNew || showEditorForSubject != null) {
    SubjectEditorSheet(
      existing = showEditorForSubject,
      onDismiss = {
        isCreatingNew = false
        showEditorForSubject = null
      },
      onSave = { code, name, paletteKey, iconKey, notes ->
        onSaveSubject(
          showEditorForSubject?.id,
          code,
          name,
          paletteKey,
          iconKey,
          notes,
        )
        isCreatingNew = false
        showEditorForSubject = null
      },
    )
  }

  val pendingDelete = confirmDeleteSubject
  if (pendingDelete != null) {
    val colors = UniTheme.colors
    AlertDialog(
      onDismissRequest = { confirmDeleteSubject = null },
      containerColor = colors.surface,
      title = {
        Text(
          text = "Delete ${pendingDelete.name}?",
          style = MaterialTheme.typography.titleMedium,
          color = colors.ink,
        )
      },
      text = {
        Text(
          text = "This removes its notes, weak topics, and study photos. You can undo right after deleting.",
          style = MaterialTheme.typography.bodyMedium,
          color = colors.muted,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteSubject(pendingDelete.id)
            confirmDeleteSubject = null
          },
          modifier = Modifier.testTag("confirm_delete_subject_button"),
        ) {
          Text("Delete", color = colors.overdueDot)
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmDeleteSubject = null }) {
          Text("Cancel", color = colors.ink)
        }
      },
    )
  }

  val viewingPhoto = previewPhoto
  if (viewingPhoto != null) {
    PhotoPreviewDialog(
      photo = viewingPhoto,
      onDismiss = { previewPhoto = null },
      onDelete = {
        onDeletePhoto(viewingPhoto)
        previewPhoto = null
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SubjectsScreenContent(
  uiState: SubjectsUiState,
  selectedSubjectId: Long?,
  onSelectSubject: (Long?) -> Unit,
  onOpenCreate: () -> Unit,
  onOpenEdit: (SubjectEntity) -> Unit,
  onRequestDelete: (SubjectEntity) -> Unit,
  onUpdateNotes: (subjectId: Long, notes: String) -> Unit,
  onAddWeakTopic: (subjectId: Long, title: String) -> Unit,
  onToggleWeakTopic: (topicId: Long, revised: Boolean) -> Unit,
  onDeleteWeakTopic: (topicId: Long) -> Unit,
  onAddPhotoFromPicker: (subjectId: Long, uri: android.net.Uri) -> Unit,
  onPrepareCameraCapture: () -> Pair<File, android.net.Uri>?,
  onSaveCapturedPhoto: (subjectId: Long, tempFile: File) -> Unit,
  onPreviewPhoto: (SubjectPhotoEntity) -> Unit,
  onDeletePhoto: (SubjectPhotoEntity) -> Unit,
  onOpenStudyAiForSubject: (Long) -> Unit,
  onStartTopicFocus: (subjectCode: String, topicTitle: String) -> Unit,
  onOpenRevisionPlanner: (Long) -> Unit,
  onShowMessage: (String) -> Unit,
  onBack: () -> Unit,
  onBellClick: () -> Unit,
  hasBadge: Boolean,
  reduceMotion: Boolean,
  modifier: Modifier = Modifier,
) {
  val colors = UniTheme.colors
  val subjects = (uiState as? SubjectsUiState.Success)?.subjects.orEmpty()
  val activeSubject = subjects.firstOrNull { it.subject.id == selectedSubjectId }
  val totalWeakLeft = subjects.sumOf { s -> s.weakTopics.count { !it.revised } }
  val totalPhotos = subjects.sumOf { it.photos.size }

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
      // Header: back, title, bell, add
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
              modifier = Modifier.testTag("subjects_back_button"),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
              text = "Subjects",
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
              modifier = Modifier.testTag("subjects_bell_button"),
            )
            Spacer(modifier = Modifier.width(8.dp))
            RoundIconButton(
              icon = UniIconType.Plus,
              contentDescription = "Add subject",
              onClick = onOpenCreate,
              containerColor = colors.navIndicator,
              tint = colors.navActiveIcon,
              reduceMotion = reduceMotion,
              modifier = Modifier.testTag("subjects_add_button"),
            )
          }
        }
      }

      // Periwinkle summary card
      item {
        RiseInBlock(index = 1, reduceMotion = reduceMotion) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(UniDimens.CardRadius))
              .background(colors.periwinkle)
              .padding(18.dp)
              .testTag("subjects_summary_card"),
          ) {
            Text(
              text = "Study library",
              style = MaterialTheme.typography.labelMedium,
              color = colors.muted,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "${subjects.size} active ${if (subjects.size == 1) "course" else "courses"}",
              style = MaterialTheme.typography.titleMedium,
              color = colors.ink,
            )
            Spacer(modifier = Modifier.height(14.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              StatChip(
                icon = UniIconType.Tasks,
                value = totalWeakLeft.toString(),
                label = "to revise",
              )
              StatChip(
                icon = UniIconType.Photo,
                value = totalPhotos.toString(),
                label = "photos",
              )
            }
          }
        }
      }

      when (uiState) {
        is SubjectsUiState.Loading -> {
          item {
            Surface(
              shape = RoundedCornerShape(UniDimens.SheetRadius),
              color = colors.surface,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                CircularProgressIndicator(
                  color = colors.ink,
                  strokeWidth = 2.dp,
                  modifier = Modifier.size(28.dp),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                  text = "Loading your subjects...",
                  style = MaterialTheme.typography.bodyMedium,
                  color = colors.muted,
                )
              }
            }
          }
        }

        is SubjectsUiState.Error -> {
          item {
            Surface(
              shape = RoundedCornerShape(UniDimens.SheetRadius),
              color = colors.pink,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(20.dp),
              ) {
                Text(
                  text = "Could not load subjects",
                  style = MaterialTheme.typography.titleMedium,
                  color = colors.ink,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = uiState.message,
                  style = MaterialTheme.typography.bodySmall,
                  color = colors.muted,
                )
              }
            }
          }
        }

        is SubjectsUiState.Success -> {
          if (subjects.isEmpty()) {
            item {
              RiseInBlock(index = 2, reduceMotion = reduceMotion) {
                Surface(
                  shape = RoundedCornerShape(UniDimens.SheetRadius),
                  color = colors.surface,
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("subjects_empty_state"),
                ) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    Box(
                      modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(colors.peachDeep),
                      contentAlignment = Alignment.Center,
                    ) {
                      UniThinIcon(type = UniIconType.Book, tint = colors.ink, size = 24.dp)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                      text = "No subjects yet",
                      style = MaterialTheme.typography.titleMedium,
                      color = colors.ink,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                      text = "Add your courses to keep short notes, whiteboard photos, and weak topics organized offline.",
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.muted,
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Box(
                      modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.navIndicator)
                        .pressScaleClick(reduceMotion = reduceMotion, onClick = onOpenCreate)
                        .testTag("empty_add_subject_button")
                        .padding(horizontal = 22.dp, vertical = 12.dp),
                    ) {
                      Text(
                        text = "Add first subject",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.navActiveIcon,
                      )
                    }
                  }
                }
              }
            }
          } else {
            item {
              RiseInBlock(index = 2, reduceMotion = reduceMotion) {
                Column(verticalArrangement = Arrangement.spacedBy(UniDimens.ItemGap)) {
                  Text(
                    text = "Your courses",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ink,
                  )

                  subjects.chunked(2).forEach { pair ->
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(UniDimens.ItemGap),
                    ) {
                      pair.forEach { details ->
                        val cardColor = subjectPaletteColor(SubjectPalette.fromKey(details.subject.paletteKey))
                        SubjectGridCard(
                          details = details,
                          containerColor = cardColor,
                          reduceMotion = reduceMotion,
                          onClick = { onSelectSubject(details.subject.id) },
                          modifier = Modifier.weight(1f),
                        )
                      }
                      if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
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

  if (activeSubject != null) {
    SubjectDetailSheet(
      details = activeSubject,
      reduceMotion = reduceMotion,
      onDismiss = { onSelectSubject(null) },
      onEdit = { onOpenEdit(activeSubject.subject) },
      onDelete = { onRequestDelete(activeSubject.subject) },
      onSaveNotes = { notes -> onUpdateNotes(activeSubject.subject.id, notes) },
      onAddWeakTopic = { title -> onAddWeakTopic(activeSubject.subject.id, title) },
      onToggleWeakTopic = onToggleWeakTopic,
      onDeleteWeakTopic = onDeleteWeakTopic,
      onAddPhotoFromPicker = { uri -> onAddPhotoFromPicker(activeSubject.subject.id, uri) },
      onPrepareCameraCapture = onPrepareCameraCapture,
      onSaveCapturedPhoto = { file -> onSaveCapturedPhoto(activeSubject.subject.id, file) },
      onPreviewPhoto = onPreviewPhoto,
      onDeletePhoto = onDeletePhoto,
      onOpenStudyAi = { onOpenStudyAiForSubject(activeSubject.subject.id) },
      onStartTopicFocus = { topicTitle -> onStartTopicFocus(activeSubject.subject.code, topicTitle) },
      onOpenRevisionPlanner = { onOpenRevisionPlanner(activeSubject.subject.id) },
      onShowMessage = onShowMessage,
    )
  }
}

@Composable
private fun SubjectGridCard(
  details: SubjectWithDetails,
  containerColor: Color,
  reduceMotion: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = UniTheme.colors
  val subject = details.subject
  val unrevisedCount = details.weakTopics.count { !it.revised }
  val iconType = SubjectIconOption.fromKey(subject.iconKey)

  Column(
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 152.dp)
      .clip(RoundedCornerShape(UniDimens.CardRadius))
      .background(containerColor)
      .pressScaleClick(reduceMotion = reduceMotion, onClick = onClick)
      .testTag("subject_card_${subject.id}")
      .padding(16.dp),
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    Column {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = subject.code,
          style = MaterialTheme.typography.labelSmall,
          color = colors.muted,
          maxLines = 1,
        )
        UniThinIcon(type = iconType, tint = colors.ink, size = 16.dp)
      }
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = subject.name,
        style = MaterialTheme.typography.titleSmall,
        color = colors.ink,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Spacer(modifier = Modifier.height(16.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text(
          text = if (details.weakTopics.isEmpty()) "No weak topics"
          else if (unrevisedCount == 0) "All revised"
          else "$unrevisedCount to revise",
          style = MaterialTheme.typography.labelSmall,
          color = colors.muted,
          maxLines = 1,
        )
        if (details.photos.isNotEmpty()) {
          Text(
            text = "${details.photos.size} ${if (details.photos.size == 1) "photo" else "photos"}",
            style = MaterialTheme.typography.labelSmall,
            color = colors.ink,
            maxLines = 1,
          )
        }
      }
      Box(
        modifier = Modifier
          .size(34.dp)
          .clip(CircleShape)
          .background(colors.circleButtonOnCard),
        contentAlignment = Alignment.Center,
      ) {
        UniThinIcon(
          type = UniIconType.ArrowUpRight,
          tint = colors.ink,
          size = 16.dp,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubjectDetailSheet(
  details: SubjectWithDetails,
  reduceMotion: Boolean,
  onDismiss: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onSaveNotes: (String) -> Unit,
  onAddWeakTopic: (String) -> Unit,
  onToggleWeakTopic: (Long, Boolean) -> Unit,
  onDeleteWeakTopic: (Long) -> Unit,
  onAddPhotoFromPicker: (android.net.Uri) -> Unit,
  onPrepareCameraCapture: () -> Pair<File, android.net.Uri>?,
  onSaveCapturedPhoto: (File) -> Unit,
  onPreviewPhoto: (SubjectPhotoEntity) -> Unit,
  onDeletePhoto: (SubjectPhotoEntity) -> Unit,
  onOpenStudyAi: () -> Unit,
  onStartTopicFocus: (topicTitle: String) -> Unit,
  onOpenRevisionPlanner: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val colors = UniTheme.colors
  val context = LocalContext.current
  val subject = details.subject
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var notesDraft by remember(subject.id, subject.notes) { mutableStateOf(subject.notes) }
  var newTopicDraft by remember(subject.id) { mutableStateOf("") }
  var pendingCameraFile by remember { mutableStateOf<File?>(null) }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      onAddPhotoFromPicker(uri)
    }
  }

  val takePictureLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicture(),
  ) { success ->
    val tempFile = pendingCameraFile
    pendingCameraFile = null
    if (success && tempFile != null) {
      onSaveCapturedPhoto(tempFile)
    }
  }

  val launchCameraFlow: () -> Unit = {
    val pair = onPrepareCameraCapture()
    if (pair != null) {
      pendingCameraFile = pair.first
      takePictureLauncher.launch(pair.second)
    } else {
      onShowMessage("Camera storage unavailable")
    }
  }

  val cameraPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      launchCameraFlow()
    } else {
      onShowMessage("Camera permission is needed to take study photos")
    }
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
    ) {
      // Top row: Code + Edit + Delete
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = subject.code,
            style = MaterialTheme.typography.labelMedium,
            color = colors.muted,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = subject.name,
            style = MaterialTheme.typography.titleLarge,
            color = colors.ink,
          )
        }
        RoundIconButton(
          icon = UniIconType.Edit,
          contentDescription = "Edit subject",
          onClick = onEdit,
          reduceMotion = reduceMotion,
          modifier = Modifier.testTag("detail_edit_subject"),
        )
        Spacer(modifier = Modifier.width(8.dp))
        RoundIconButton(
          icon = UniIconType.Trash,
          contentDescription = "Delete subject",
          onClick = onDelete,
          containerColor = colors.pink,
          reduceMotion = reduceMotion,
          modifier = Modifier.testTag("detail_delete_subject"),
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Short notes
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(UniDimens.CardRadius))
          .background(colors.peachDeep)
          .padding(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Short notes",
            style = MaterialTheme.typography.labelMedium,
            color = colors.muted,
          )
          if (notesDraft != subject.notes) {
            Box(
              modifier = Modifier
                .clip(CircleShape)
                .background(colors.navIndicator)
                .clickable(role = Role.Button) { onSaveNotes(notesDraft) }
                .padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
              Text(
                text = "Save",
                style = MaterialTheme.typography.labelSmall,
                color = colors.navActiveIcon,
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
          value = notesDraft,
          onValueChange = { notesDraft = it },
          placeholder = {
            Text(
              text = "Write quick formulas, lecture takeaways, or reminders...",
              style = MaterialTheme.typography.bodySmall,
              color = colors.muted,
            )
          },
          textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.ink),
          minLines = 2,
          maxLines = 4,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color.Transparent,
            unfocusedBorderColor = Color.Transparent,
            focusedContainerColor = colors.surface.copy(alpha = 0.7f),
            unfocusedContainerColor = colors.surface.copy(alpha = 0.55f),
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("subject_notes_input"),
        )
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Photos section
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Photos",
          style = MaterialTheme.typography.titleMedium,
          color = colors.ink,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier
              .clip(CircleShape)
              .background(colors.peachDeep)
              .pressScaleClick(reduceMotion = reduceMotion) {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              }
              .testTag("subject_pick_photo_button")
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            UniThinIcon(type = UniIconType.Photo, tint = colors.ink, size = 15.dp)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Gallery", style = MaterialTheme.typography.labelMedium, color = colors.ink)
          }

          Row(
            modifier = Modifier
              .clip(CircleShape)
              .background(colors.mint)
              .pressScaleClick(reduceMotion = reduceMotion) {
                val hasCamera = ContextCompat.checkSelfPermission(
                  context,
                  Manifest.permission.CAMERA,
                ) == PackageManager.PERMISSION_GRANTED
                if (hasCamera) {
                  launchCameraFlow()
                } else {
                  cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
              }
              .testTag("subject_camera_photo_button")
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            UniThinIcon(type = UniIconType.Camera, tint = colors.ink, size = 15.dp)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Camera", style = MaterialTheme.typography.labelMedium, color = colors.ink)
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      if (details.photos.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.canvas)
            .padding(16.dp),
        ) {
          Text(
            text = "No study photos yet. Add whiteboard shots or handwritten pages.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted,
          )
        }
      } else {
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(details.photos, key = { it.id }) { photo ->
            Box(
              modifier = Modifier
                .size(92.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.canvas)
                .clickable { onPreviewPhoto(photo) }
                .testTag("subject_photo_${photo.id}"),
            ) {
              AsyncImage(
                model = File(photo.filePath),
                contentDescription = "Subject study photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
              Box(
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .padding(4.dp)
                  .minimumInteractiveComponentSize()
                  .size(28.dp)
                  .clip(CircleShape)
                  .background(colors.surface.copy(alpha = 0.85f))
                  .clickable(role = Role.Button) { onDeletePhoto(photo) }
                  .semantics { contentDescription = "Remove photo" },
                contentAlignment = Alignment.Center,
              ) {
                UniThinIcon(type = UniIconType.Close, tint = colors.ink, size = 12.dp)
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Weak topics section
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Weak topics",
          style = MaterialTheme.typography.titleMedium,
          color = colors.ink,
        )
        Box(
          modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(colors.periwinkle)
            .pressScaleClick(reduceMotion = reduceMotion, onClick = onOpenRevisionPlanner)
            .testTag("subject_plan_revision_button")
            .padding(horizontal = 14.dp, vertical = 10.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Plan revision",
            style = MaterialTheme.typography.labelMedium,
            color = colors.ink,
          )
        }
      }
      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = newTopicDraft,
          onValueChange = { newTopicDraft = it },
          placeholder = {
            Text("Add a weak topic to revise", style = MaterialTheme.typography.bodySmall, color = colors.muted)
          },
          singleLine = true,
          textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.ink),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.ink,
            unfocusedBorderColor = colors.canvas,
            focusedContainerColor = colors.canvas,
            unfocusedContainerColor = colors.canvas,
          ),
          shape = CircleShape,
          modifier = Modifier
            .weight(1f)
            .testTag("weak_topic_input"),
        )
        Box(
          modifier = Modifier
            .heightIn(min = 50.dp)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(colors.navIndicator)
            .pressScaleClick(reduceMotion = reduceMotion) {
              if (newTopicDraft.isNotBlank()) {
                onAddWeakTopic(newTopicDraft)
                newTopicDraft = ""
              }
            }
            .testTag("add_weak_topic_button")
            .padding(horizontal = 18.dp, vertical = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Add",
            style = MaterialTheme.typography.labelLarge,
            color = colors.navActiveIcon,
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      if (details.weakTopics.isEmpty()) {
        Text(
          text = "No weak topics added yet.",
          style = MaterialTheme.typography.bodySmall,
          color = colors.muted,
          modifier = Modifier.padding(vertical = 8.dp),
        )
      } else {
        details.weakTopics.forEachIndexed { idx, topic ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            ListRow(
              title = topic.title,
              time = "",
              meta = if (topic.revised) "Revised" else "Needs review",
              statusLabel = if (topic.revised) "Done" else "Revise",
              statusTone = if (topic.revised) StatusTone.Done else StatusTone.DueSoon,
              isDone = topic.revised,
              reduceMotion = reduceMotion,
              testTag = "weak_topic_row_${topic.id}",
              onToggleDone = { onToggleWeakTopic(topic.id, !topic.revised) },
              modifier = Modifier.weight(1f),
            )
            Box(
              modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(CircleShape)
                .background(colors.mustard)
                .clickable(role = Role.Button) { onStartTopicFocus(topic.title) }
                .testTag("weak_topic_focus_${topic.id}")
                .padding(horizontal = 12.dp, vertical = 10.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "Focus",
                style = MaterialTheme.typography.labelSmall,
                color = colors.ink,
              )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button) { onDeleteWeakTopic(topic.id) }
                .semantics { contentDescription = "Delete topic ${topic.title}" },
              contentAlignment = Alignment.Center,
            ) {
              UniThinIcon(type = UniIconType.Close, tint = colors.muted, size = 14.dp)
            }
          }
          if (idx < details.weakTopics.lastIndex) {
            HorizontalDivider(
              modifier = Modifier.padding(start = 56.dp),
              color = colors.canvas,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))
      HorizontalDivider(color = colors.canvas)
      Spacer(modifier = Modifier.height(16.dp))

      StudyAiSection(
        subjectId = subject.id,
        onOpenInStudyAi = onOpenStudyAi,
        onShowMessage = onShowMessage,
        reduceMotion = reduceMotion,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubjectEditorSheet(
  existing: SubjectEntity?,
  onDismiss: () -> Unit,
  onSave: (code: String, name: String, paletteKey: String, iconKey: String, notes: String) -> Unit,
) {
  val colors = UniTheme.colors
  var code by remember(existing) { mutableStateOf(existing?.code ?: "") }
  var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
  var paletteKey by remember(existing) { mutableStateOf(existing?.paletteKey ?: SubjectPalette.Periwinkle.key) }
  var iconKey by remember(existing) { mutableStateOf(existing?.iconKey ?: SubjectIconOption.Book.key) }
  var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }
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
        text = if (existing == null) "New subject" else "Edit subject",
        style = MaterialTheme.typography.titleLarge,
        color = colors.ink,
      )

      OutlinedTextField(
        value = code,
        onValueChange = { code = it },
        label = { Text("Course code (e.g. CS101)") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("editor_subject_code"),
      )

      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("Course name") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("editor_subject_name"),
      )

      Text(
        text = "Colour",
        style = MaterialTheme.typography.labelMedium,
        color = colors.muted,
      )
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        SubjectPalette.entries.forEach { palette ->
          val swatchColor = subjectPaletteColor(palette)
          val selected = palette.key == paletteKey
          Box(
            modifier = Modifier
              .size(48.dp)
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .clickable(role = Role.RadioButton) { paletteKey = palette.key }
              .semantics { contentDescription = "Colour ${palette.key}" },
            contentAlignment = Alignment.Center,
          ) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(swatchColor)
                .then(
                  if (selected) Modifier.border(2.dp, colors.ink, CircleShape) else Modifier
                ),
              contentAlignment = Alignment.Center,
            ) {
              if (selected) {
                UniThinIcon(type = UniIconType.Check, tint = colors.ink, size = 16.dp)
              }
            }
          }
        }
      }

      Text(
        text = "Icon",
        style = MaterialTheme.typography.labelMedium,
        color = colors.muted,
      )
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        SubjectIconOption.entries.forEach { option ->
          val selected = option.key == iconKey
          Box(
            modifier = Modifier
              .size(48.dp)
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .background(if (selected) colors.navIndicator else colors.peachDeep)
              .clickable(role = Role.RadioButton) { iconKey = option.key }
              .semantics { contentDescription = "Icon ${option.key}" },
            contentAlignment = Alignment.Center,
          ) {
            UniThinIcon(
              type = option.icon,
              tint = if (selected) colors.navActiveIcon else colors.ink,
              size = 18.dp,
            )
          }
        }
      }

      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text("Short notes (optional)") },
        minLines = 2,
        maxLines = 4,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("editor_subject_notes"),
      )

      Spacer(modifier = Modifier.height(4.dp))

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 52.dp)
          .clip(CircleShape)
          .background(colors.navIndicator)
          .clickable(role = Role.Button) {
            onSave(code, name, paletteKey, iconKey, notes)
          }
          .testTag("editor_save_subject_button")
          .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = if (existing == null) "Create subject" else "Save changes",
          style = MaterialTheme.typography.labelLarge,
          color = colors.navActiveIcon,
        )
      }
    }
  }
}

@Composable
private fun PhotoPreviewDialog(
  photo: SubjectPhotoEntity,
  onDismiss: () -> Unit,
  onDelete: () -> Unit,
) {
  val colors = UniTheme.colors
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(UniDimens.SheetRadius),
      color = colors.surface,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        AsyncImage(
          model = File(photo.filePath),
          contentDescription = "Full study photo",
          contentScale = ContentScale.Fit,
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 240.dp, max = 420.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.canvas),
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          TextButton(onClick = onDelete) {
            Text("Delete photo", color = colors.overdueDot)
          }
          TextButton(onClick = onDismiss) {
            Text("Close", color = colors.ink)
          }
        }
      }
    }
  }
}

@Composable
private fun subjectPaletteColor(palette: SubjectPalette): Color {
  val colors = UniTheme.colors
  return when (palette) {
    SubjectPalette.Periwinkle -> colors.periwinkle
    SubjectPalette.PeachDeep -> colors.peachDeep
    SubjectPalette.Mustard -> colors.mustard
    SubjectPalette.Mint -> colors.mint
    SubjectPalette.Pink -> colors.pink
    SubjectPalette.Butter -> colors.butter
  }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SubjectsScreenPreview() {
  val sample = listOf(
    SubjectWithDetails(
      subject = SubjectEntity(id = 1, code = "CS101", name = "Algorithms & Data Structures", paletteKey = "Periwinkle", iconKey = "Book"),
      weakTopics = listOf(WeakTopicEntity(id = 1, subjectId = 1, title = "AVL Trees", revised = false)),
      photos = emptyList(),
    ),
    SubjectWithDetails(
      subject = SubjectEntity(id = 2, code = "MATH204", name = "Linear Algebra", paletteKey = "Mustard", iconKey = "Spark"),
      weakTopics = emptyList(),
      photos = emptyList(),
    ),
  )
  UniPlannerTheme(darkTheme = false) {
    PeachCanvasBackground {
      SubjectsScreen(
        uiState = SubjectsUiState.Success(sample),
        selectedSubjectId = null,
        onSelectSubject = {},
        onSaveSubject = { _, _, _, _, _, _ -> },
        onUpdateNotes = { _, _ -> },
        onDeleteSubject = {},
        onAddWeakTopic = { _, _ -> },
        onToggleWeakTopic = { _, _ -> },
        onDeleteWeakTopic = {},
        onAddPhotoFromPicker = { _, _ -> },
        onPrepareCameraCapture = { null },
        onSaveCapturedPhoto = { _, _ -> },
        onDeletePhoto = {},
        onShowMessage = {},
        onBack = {},
        onBellClick = {},
        reduceMotion = true,
      )
    }
  }
}
