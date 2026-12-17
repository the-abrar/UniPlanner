package com.example.ui.screens

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.local.UniPlannerDatabase
import com.example.data.local.UserPreferencesManager
import com.example.ui.components.RiseInBlock
import com.example.ui.components.RoundIconButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.components.UniIconType
import com.example.ui.theme.UniDimens
import com.example.ui.theme.UniTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UniMailDebugScreen(
  onBack: () -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
  reduceMotion: Boolean = false,
) {
  val colors = UniTheme.colors
  val context = LocalContext.current
  val application = context.applicationContext as Application
  val db = remember { UniPlannerDatabase.getInstance(application) }
  val prefsManager = remember { UserPreferencesManager(context) }

  val logs by db.uniMailDebugLogDao().observeLogs().collectAsStateWithLifecycle(initialValue = emptyList())
  val storedAccounts by prefsManager.uniMailAccounts.collectAsStateWithLifecycle(initialValue = "ousl.lk, ou.ac.lk")
  val storedSenders by prefsManager.uniMailSenders.collectAsStateWithLifecycle(
    initialValue = "ou.ac.lk, ousl.lk, moodle, lms, registrar, ousl, exam, faculty, coordinator",
  )

  var accountsInput by remember(storedAccounts) { mutableStateOf(storedAccounts) }
  var sendersInput by remember(storedSenders) { mutableStateOf(storedSenders) }
  val scope = rememberCoroutineScope()

  val dateFormat = remember { SimpleDateFormat("dd MMM, HH:mm:ss", Locale.US) }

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
      item {
        RiseInBlock(index = 0, reduceMotion = reduceMotion) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              RoundIconButton(
                icon = UniIconType.ArrowBack,
                onClick = onBack,
                contentDescription = "Back",
                modifier = Modifier.testTag("mail_debug_back_button"),
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = "Uni Mail Debug Logs",
                  style = MaterialTheme.typography.titleLarge,
                  color = colors.ink,
                )
                Text(
                  text = "Debug-only • Zero mail text stored",
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.muted,
                )
              }
            }
            RoundIconButton(
              icon = UniIconType.Trash,
              onClick = {
                scope.launch {
                  db.uniMailDebugLogDao().clearLogs()
                  onShowMessage("Cleared debug logs")
                }
              },
              contentDescription = "Clear Logs",
              modifier = Modifier.testTag("mail_debug_clear_button"),
            )
          }
        }
      }

      // Inspected Notification Fields Overview
      item {
        RiseInBlock(index = 1, reduceMotion = reduceMotion) {
          Surface(
            shape = RoundedCornerShape(UniDimens.SheetRadius),
            color = colors.periwinkle,
            shadowElevation = 0.dp,
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = "Notification Fields Inspected",
                style = MaterialTheme.typography.titleSmall,
                color = colors.ink,
              )
              Text(
                text = "• Package: com.google.android.gm (Gmail), com.microsoft.office.outlook (Outlook)\n" +
                  "• Receiving account: EXTRA_SUB_TEXT, EXTRA_INFO_TEXT, EXTRA_SUMMARY_TEXT\n" +
                  "• Sender display name: EXTRA_TITLE, EXTRA_TITLE_BIG, EXTRA_CONVERSATION_TITLE\n" +
                  "• Preview text (EXTRA_TEXT / EXTRA_BIG_TEXT / EXTRA_TEXT_LINES): parsed in memory only; never saved to logs.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.ink,
              )
            }
          }
        }
      }

      // Editable Receiving University Account & Allowed Sender Names
      item {
        RiseInBlock(index = 2, reduceMotion = reduceMotion) {
          Surface(
            shape = RoundedCornerShape(UniDimens.SheetRadius),
            color = colors.surface,
            shadowElevation = 0.dp,
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = "Receiving University Account(s)",
                style = MaterialTheme.typography.titleSmall,
                color = colors.ink,
              )
              Text(
                text = "Comma-separated account addresses or domains (e.g. s123456@ousl.lk, ousl.lk, ou.ac.lk) matched in EXTRA_SUB_TEXT / EXTRA_INFO_TEXT:",
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
              )
              OutlinedTextField(
                value = accountsInput,
                onValueChange = { accountsInput = it },
                modifier = Modifier.fillMaxWidth().testTag("mail_debug_accounts_input"),
              )

              Text(
                text = "Editable Sender Names & Keywords",
                style = MaterialTheme.typography.titleSmall,
                color = colors.ink,
              )
              Text(
                text = "Gmail/Outlook often show only a sender's name in EXTRA_TITLE. Add lecturer or department names here:",
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
              )
              OutlinedTextField(
                value = sendersInput,
                onValueChange = { sendersInput = it },
                modifier = Modifier.fillMaxWidth().testTag("mail_debug_senders_input"),
              )

              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .clip(CircleShape)
                  .background(colors.peachDeep)
                  .clickable(role = Role.Button) {
                    scope.launch {
                      prefsManager.setUniMailAccounts(accountsInput)
                      prefsManager.setUniMailSenders(sendersInput)
                      onShowMessage("Saved account & sender filter rules!")
                    }
                  }
                  .testTag("mail_debug_save_filters_button")
                  .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text("Save Filter Rules", style = MaterialTheme.typography.labelMedium, color = colors.ink)
              }
            }
          }
        }
      }

      // Decision Logs List
      item {
        RiseInBlock(index = 3, reduceMotion = reduceMotion) {
          Text(
            text = "Notification Decisions (${logs.size})",
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
          )
        }
      }

      if (logs.isEmpty()) {
        item {
          Surface(
            shape = RoundedCornerShape(UniDimens.SheetRadius),
            color = colors.surface,
          ) {
            Box(
              modifier = Modifier.fillMaxWidth().padding(28.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "No mail notification decisions logged yet.\nWhen Gmail or Outlook posts a notification, the filter result (Accepted or Skipped) and matched field appear here without storing any mail text.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted,
              )
            }
          }
        }
      } else {
        items(logs, key = { it.id }) { log ->
          RiseInBlock(index = 4, reduceMotion = reduceMotion) {
            Surface(
              shape = RoundedCornerShape(UniDimens.SheetRadius),
              color = colors.surface,
              shadowElevation = 0.dp,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = log.sourceApp,
                      style = MaterialTheme.typography.titleSmall,
                      color = colors.ink,
                    )
                    Text(
                      text = "Field: ${log.matchedField}",
                      style = MaterialTheme.typography.labelSmall,
                      color = colors.muted,
                    )
                  }
                  val tone = if (log.decision == "Accepted") StatusTone.Done else StatusTone.Overdue
                  StatusPill(label = log.decision, tone = tone)
                }
                Text(
                  text = log.reason,
                  style = MaterialTheme.typography.bodySmall,
                  color = colors.ink,
                )
                Text(
                  text = dateFormat.format(Date(log.timestamp)),
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.muted,
                )
              }
            }
          }
        }
      }
    }
  }
}
