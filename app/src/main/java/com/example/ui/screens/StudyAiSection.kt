package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.StudyAiEntity
import com.example.data.local.UniPlannerDatabase
import com.example.data.repository.StudyAiRepository
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.components.UniIconType
import com.example.ui.components.UniThinIcon
import com.example.ui.components.pressScaleClick
import com.example.ui.theme.UniDimens
import com.example.ui.theme.UniTheme
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun StudyAiSection(
  subjectId: Long,
  onOpenInStudyAi: () -> Unit,
  onShowMessage: (String) -> Unit,
  reduceMotion: Boolean,
) {
  val colors = UniTheme.colors
  val context = LocalContext.current
  val db = remember { UniPlannerDatabase.getInstance(context) }
  val studyAiDao = remember { db.studyAiDao() }
  val studyAiRepository = remember { StudyAiRepository(context) }
  val scope = rememberCoroutineScope()

  val savedAnalyses by studyAiDao.observeStudyAiForSubject(subjectId)
    .collectAsStateWithLifecycle(initialValue = emptyList())

  var showConfirmDialog by remember { mutableStateOf(false) }
  var isAnalyzing by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var selectedPdfUri by remember { mutableStateOf<Uri?>(null) }
  var selectedPdfName by remember { mutableStateOf("study_document.pdf") }
  var selectedPdfSizeLabel by remember { mutableStateOf<String?>(null) }

  val pdfPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      selectedPdfUri = uri
      var resolvedName = "study_document.pdf"
      var resolvedSize: String? = null
      context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
          val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (nameIndex >= 0) {
            resolvedName = cursor.getString(nameIndex) ?: "study_document.pdf"
          }
          val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
          if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
            val sizeBytes = cursor.getLong(sizeIndex)
            resolvedSize = formatReadableSize(sizeBytes)
          }
        }
      }
      selectedPdfName = resolvedName
      selectedPdfSizeLabel = resolvedSize
      errorMessage = null
      showConfirmDialog = true
    }
  }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
        Text(
          text = "Study AI",
          style = MaterialTheme.typography.titleMedium,
          color = colors.ink,
        )
        Text(
          text = "${savedAnalyses.size} saved offline • PDF summaries & quizzes",
          style = MaterialTheme.typography.bodySmall,
          color = colors.muted,
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(colors.periwinkle)
            .pressScaleClick(reduceMotion = reduceMotion, onClick = onOpenInStudyAi)
            .testTag("subject_open_study_ai_button")
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          UniThinIcon(type = UniIconType.ArrowUpRight, tint = colors.ink, size = 15.dp)
          Spacer(modifier = Modifier.width(4.dp))
          Text("Study AI", style = MaterialTheme.typography.labelMedium, color = colors.ink)
        }
        Row(
          modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(colors.mustard)
            .pressScaleClick(reduceMotion = reduceMotion) {
              if (!isAnalyzing) {
                pdfPickerLauncher.launch(arrayOf("application/pdf"))
              }
            }
            .testTag("study_ai_pick_pdf_button")
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          UniThinIcon(type = UniIconType.Spark, tint = colors.ink, size = 15.dp)
          Spacer(modifier = Modifier.width(4.dp))
          Text("Pick PDF", style = MaterialTheme.typography.labelMedium, color = colors.ink)
        }
      }
    }

    if (isAnalyzing) {
      Surface(
        shape = RoundedCornerShape(UniDimens.CardRadius),
        color = colors.peachDeep,
        modifier = Modifier.fillMaxWidth().testTag("study_ai_loading_card"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          CircularProgressIndicator(
            modifier = Modifier.size(24.dp),
            color = colors.ink,
            strokeWidth = 2.dp,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Analyzing '$selectedPdfName'...",
              style = MaterialTheme.typography.titleSmall,
              color = colors.ink,
            )
            Text(
              text = "Building summary, formulas and 5-question quiz. Mail data & LMS links stay off.",
              style = MaterialTheme.typography.bodySmall,
              color = colors.muted,
            )
          }
        }
      }
    }

    val currentError = errorMessage
    if (currentError != null) {
      Surface(
        shape = RoundedCornerShape(UniDimens.CardRadius),
        color = colors.pink,
        modifier = Modifier.fillMaxWidth().testTag("study_ai_error_card"),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "Study AI couldn't process PDF",
            style = MaterialTheme.typography.titleSmall,
            color = colors.ink,
          )
          Text(
            text = currentError,
            style = MaterialTheme.typography.bodySmall,
            color = colors.ink,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            TextButton(onClick = { errorMessage = null }) {
              Text("Dismiss", color = colors.ink)
            }
          }
        }
      }
    }

    if (savedAnalyses.isEmpty() && !isAnalyzing) {
      Surface(
        shape = RoundedCornerShape(UniDimens.CardRadius),
        color = colors.canvas,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Box(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          contentAlignment = Alignment.CenterStart,
        ) {
          Text(
            text = "No Study AI notes saved for this subject yet. Tap 'Pick PDF' to summarize lecture slides or handouts and save them offline.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted,
          )
        }
      }
    } else {
      savedAnalyses.forEach { analysis ->
        StudyAiResultCard(
          entity = analysis,
          onDelete = {
            scope.launch {
              studyAiDao.deleteStudyAiById(analysis.id)
              onShowMessage("Deleted Study AI analysis")
            }
          },
        )
      }
    }

    Text(
      text = "AI can make mistakes. Check with your lecture notes.",
      style = MaterialTheme.typography.labelSmall,
      color = colors.muted,
    )
  }

  if (showConfirmDialog) {
    val sizeSuffix = selectedPdfSizeLabel?.let { " ($it)" } ?: ""
    AlertDialog(
      onDismissRequest = { showConfirmDialog = false },
      confirmButton = {
        TextButton(
          onClick = {
            showConfirmDialog = false
            val uri = selectedPdfUri ?: return@TextButton
            isAnalyzing = true
            errorMessage = null
            scope.launch {
              val result = studyAiRepository.analyzePdf(uri, selectedPdfName)
              isAnalyzing = false
              if (result.isSuccess) {
                val data = result.getOrNull()!!
                val keyPointsJson = JSONArray(data.keyPoints).toString()
                val formulasJson = JSONArray(data.formulas).toString()

                val quizArr = JSONArray()
                data.quizQuestions.forEach { q ->
                  val qObj = JSONObject()
                  qObj.put("question", q.question)
                  qObj.put("options", JSONArray(q.options))
                  qObj.put("correctAnswerIndex", q.correctAnswerIndex)
                  quizArr.put(qObj)
                }

                studyAiDao.insertStudyAi(
                  StudyAiEntity(
                    subjectId = subjectId,
                    fileName = selectedPdfName,
                    summary = data.summary,
                    keyPointsJson = keyPointsJson,
                    formulasJson = formulasJson,
                    quizJson = quizArr.toString(),
                  ),
                )
                onShowMessage("Study AI notes saved offline for this subject!")
              } else {
                val err = result.exceptionOrNull()?.message ?: "Check internet connection and try again."
                errorMessage = err
                onShowMessage(err)
              }
            }
          },
          modifier = Modifier.testTag("study_ai_confirm_upload_button"),
        ) {
          Text("Upload & Analyze", color = colors.ink)
        }
      },
      dismissButton = {
        TextButton(onClick = { showConfirmDialog = false }) {
          Text("Cancel", color = colors.muted)
        }
      },
      title = {
        Text("Upload PDF to Study AI?", style = MaterialTheme.typography.titleLarge, color = colors.ink)
      },
      text = {
        Text(
          text = "File: $selectedPdfName$sizeSuffix\n\n" +
            "Only this selected PDF will be uploaded via Firebase AI Logic to generate your summary, key points, formulas, and 5-question quiz. " +
            "Your university mail data and Moodle LMS links are never sent. Results are saved offline on your phone.",
          style = MaterialTheme.typography.bodyMedium,
          color = colors.ink,
        )
      },
      containerColor = colors.surface,
      shape = RoundedCornerShape(UniDimens.SheetRadius),
    )
  }
}

@Composable
private fun StudyAiResultCard(
  entity: StudyAiEntity,
  onDelete: () -> Unit,
) {
  val colors = UniTheme.colors
  var expanded by remember { mutableStateOf(true) }

  val keyPoints = remember(entity.keyPointsJson) {
    try {
      val arr = JSONArray(entity.keyPointsJson)
      (0 until arr.length()).map { arr.optString(it, "") }.filter { it.isNotBlank() }
    } catch (_: Exception) {
      emptyList()
    }
  }

  val formulas = remember(entity.formulasJson) {
    try {
      val arr = JSONArray(entity.formulasJson)
      (0 until arr.length()).map { arr.optString(it, "") }.filter { it.isNotBlank() }
    } catch (_: Exception) {
      emptyList()
    }
  }

  val quizList = remember(entity.quizJson) {
    try {
      val arr = JSONArray(entity.quizJson)
      val list = mutableListOf<Triple<String, List<String>, Int>>()
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val q = obj.optString("question", "")
        val optArr = obj.optJSONArray("options") ?: JSONArray()
        val opts = (0 until optArr.length()).map { optArr.optString(it, "") }
        val correct = obj.optInt("correctAnswerIndex", 0)
        if (q.isNotBlank() && opts.isNotEmpty()) {
          list.add(Triple(q, opts, correct))
        }
      }
      list
    } catch (_: Exception) {
      emptyList()
    }
  }

  val userAnswers = remember(entity.id) { mutableStateMapOf<Int, Int>() }
  val correctCount = quizList.indices.count { idx ->
    userAnswers[idx] == quizList[idx].third
  }

  Surface(
    shape = RoundedCornerShape(UniDimens.CardRadius),
    color = colors.canvas,
    shadowElevation = 0.dp,
    modifier = Modifier
      .fillMaxWidth()
      .clickable(role = Role.Button) { expanded = !expanded },
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(
            text = entity.fileName,
            style = MaterialTheme.typography.titleSmall,
            color = colors.ink,
          )
          Text(
            text = if (expanded) "Saved offline • Tap to collapse" else "Saved offline • Tap to expand",
            style = MaterialTheme.typography.labelSmall,
            color = colors.muted,
          )
        }
        StatusPill(label = "${quizList.size}Q Quiz", tone = StatusTone.DueSoon)
      }

      Text(
        text = entity.summary,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.ink,
        maxLines = if (expanded) Int.MAX_VALUE else 3,
      )

      if (expanded) {
        HorizontalDivider(color = colors.surface)

        if (keyPoints.isNotEmpty()) {
          Text(text = "Key Points", style = MaterialTheme.typography.titleSmall, color = colors.ink)
          keyPoints.forEach { kp ->
            Text(text = "• $kp", style = MaterialTheme.typography.bodySmall, color = colors.ink)
          }
        }

        Spacer(modifier = Modifier.height(2.dp))
        Text(text = "Important Formulas", style = MaterialTheme.typography.titleSmall, color = colors.ink)
        if (formulas.isEmpty()) {
          Text(
            text = "No formulas found in this PDF.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted,
          )
        } else {
          formulas.forEach { formula ->
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = colors.periwinkle.copy(alpha = 0.45f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = formula,
                style = MaterialTheme.typography.bodySmall,
                color = colors.ink,
                modifier = Modifier.padding(10.dp),
              )
            }
          }
        }

        if (quizList.isNotEmpty()) {
          Spacer(modifier = Modifier.height(4.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Practice Quiz (${quizList.size} questions)",
              style = MaterialTheme.typography.titleSmall,
              color = colors.ink,
            )
            if (userAnswers.isNotEmpty()) {
              Text(
                text = "Score: $correctCount/${quizList.size}",
                style = MaterialTheme.typography.labelMedium,
                color = colors.ink,
              )
            }
          }
          quizList.forEachIndexed { qIdx, (qText, options, correctIdx) ->
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(text = "Q${qIdx + 1}. $qText", style = MaterialTheme.typography.bodyMedium, color = colors.ink)
              options.forEachIndexed { optIdx, optText ->
                val isSelected = userAnswers[qIdx] == optIdx
                val isCorrect = correctIdx == optIdx
                val answered = userAnswers.containsKey(qIdx)

                val btnColor = when {
                  answered && isCorrect -> colors.mint
                  answered && isSelected && !isCorrect -> colors.pink
                  isSelected -> colors.peachDeep
                  else -> colors.surface
                }

                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = btnColor,
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.RadioButton) {
                      if (!answered) {
                        userAnswers[qIdx] = optIdx
                      }
                    },
                ) {
                  Box(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                  ) {
                    Text(
                      text = optText,
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.ink,
                    )
                  }
                }
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (userAnswers.isNotEmpty()) {
            TextButton(onClick = { userAnswers.clear() }) {
              Text("Retake Quiz", color = colors.ink)
            }
          } else {
            Spacer(modifier = Modifier.width(1.dp))
          }
          TextButton(onClick = onDelete) {
            Text("Delete Analysis", color = colors.overdueDot)
          }
        }
      }
    }
  }
}

private fun formatReadableSize(bytes: Long): String {
  if (bytes <= 0L) return "Unknown size"
  val kb = bytes / 1024.0
  val mb = kb / 1024.0
  return if (mb >= 1.0) {
    String.format(java.util.Locale.US, "%.1f MB", mb)
  } else {
    String.format(java.util.Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
  }
}
