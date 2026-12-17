package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.PeachCanvasBackground
import com.example.ui.components.RiseInBlock
import com.example.ui.components.RoundIconButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.components.UniIconType
import com.example.ui.components.UniThinIcon
import com.example.ui.theme.UniDimens
import com.example.ui.theme.UniPlannerTheme
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.ui.platform.LocalContext
import com.example.widget.UniPlannerAppWidgetReceiver
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import com.example.data.repository.BackupRestoreManager
import kotlinx.coroutines.launch
import com.example.ui.theme.UniTheme
import android.content.Intent
import android.provider.Settings
import com.example.data.repository.UniMailParser
import com.example.data.local.UniPlannerDatabase
import com.example.data.local.DeadlineEntity
import com.example.data.local.UniMailEntity
import com.example.reminders.DeadlineReminderScheduler
import com.example.reminders.DeadlineNotificationManager
import kotlinx.coroutines.flow.first
import com.example.data.local.SubjectEntity

@Composable
fun SettingsScreen(
  darkTheme: Boolean,
  onToggleDarkTheme: (Boolean) -> Unit,
  reduceMotion: Boolean,
  onToggleReduceMotion: (Boolean) -> Unit,
  hapticsEnabled: Boolean,
  onToggleHaptics: (Boolean) -> Unit,
  lmsIcalUrl: String,
  onSaveLmsUrl: (String) -> Unit,
  onSyncLms: () -> Unit,
  onShowMessage: (String) -> Unit,
  onBack: () -> Unit,
  onBellClick: () -> Unit,
  onOpenDebugLogs: () -> Unit,
  hasBadge: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val colors = UniTheme.colors
  val reminderSchedules = remember {
    listOf("7d, 3d, 1d, 2h", "3d, 1d, 2h", "1d, 2h")
  }
  var reminderPresetIndex by remember { mutableIntStateOf(0) }
  var showAboutDialog by remember { mutableStateOf(false) }
  var showPasteMailDialog by remember { mutableStateOf(false) }

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val backupManager = remember { BackupRestoreManager(context) }

  val exportLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("application/zip")
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val result = backupManager.exportBackupToUri(uri)
        if (result.isSuccess) {
          onShowMessage("Backup exported (${result.getOrNull()} items)!")
        } else {
          onShowMessage("Export failed: ${result.exceptionOrNull()?.message}")
        }
      }
    }
  }

  val importLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val result = backupManager.importBackupFromUri(uri)
        if (result.isSuccess) {
          onShowMessage("Backup restored (${result.getOrNull()} items)!")
        } else {
          onShowMessage("Restore failed: ${result.exceptionOrNull()?.message}")
        }
      }
    }
  }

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
              modifier = Modifier.testTag("settings_back_button"),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
              text = "Settings",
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
              modifier = Modifier.testTag("settings_bell_button"),
            )
          }
        }
      }

      // Group 1: Appearance & Motion
      item {
        RiseInBlock(index = 1, reduceMotion = reduceMotion) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Appearance & motion",
              style = MaterialTheme.typography.titleMedium,
              color = colors.ink,
            )
            Surface(
              shape = RoundedCornerShape(UniDimens.SheetRadius),
              color = colors.surface,
              shadowElevation = 0.dp,
              tonalElevation = 0.dp,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                SettingsToggleRow(
                  icon = UniIconType.Moon,
                  title = "Dark appearance",
                  subtitle = "Muted pastels on dark neutral surfaces",
                  checked = darkTheme,
                  onCheckedChange = onToggleDarkTheme,
                  testTag = "settings_dark_toggle",
                )
                HorizontalDivider(
                  modifier = Modifier.padding(start = 52.dp),
                  color = colors.canvas,
                )
                SettingsToggleRow(
                  icon = UniIconType.Spark,
                  title = "Reduce motion",
                  subtitle = "Disable spring scales and slide transitions",
                  checked = reduceMotion,
                  onCheckedChange = onToggleReduceMotion,
                  testTag = "settings_reduce_motion_toggle",
                )
                HorizontalDivider(
                  modifier = Modifier.padding(start = 52.dp),
                  color = colors.canvas,
                )
                SettingsToggleRow(
                  icon = UniIconType.Focus,
                  title = "Haptic feedback",
                  subtitle = "Subtle tactile tap on actions",
                  checked = hapticsEnabled,
                  onCheckedChange = onToggleHaptics,
                  testTag = "settings_haptics_toggle",
                )
              }
            }
          }
        }
      }

      // Group 2: Reminders
      item {
        RiseInBlock(index = 2, reduceMotion = reduceMotion) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Reminders",
              style = MaterialTheme.typography.titleMedium,
              color = colors.ink,
            )
            Surface(
              shape = RoundedCornerShape(UniDimens.SheetRadius),
              color = colors.surface,
              shadowElevation = 0.dp,
              tonalElevation = 0.dp,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable(role = Role.Button) {
                    reminderPresetIndex = (reminderPresetIndex + 1) % reminderSchedules.size
                  }
                  .testTag("settings_reminder_preset_row")
                  .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.peachDeep),
                  contentAlignment = Alignment.Center,
                ) {
                  UniThinIcon(type = UniIconType.Bell, tint = colors.ink, size = 18.dp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Deadline alerts",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.ink,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = "Tap to cycle lead times",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                StatusPill(
                  label = reminderSchedules[reminderPresetIndex],
                  tone = StatusTone.DueSoon,
                )
              }
            }
          }
        }
      }

      // Group 3: Backup & Offline Storage
      item {
        RiseInBlock(index = 3, reduceMotion = reduceMotion) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Backup & privacy",
              style = MaterialTheme.typography.titleMedium,
              color = colors.ink,
            )
            Surface(
              shape = RoundedCornerShape(UniDimens.SheetRadius),
              color = colors.surface,
              shadowElevation = 0.dp,
              tonalElevation = 0.dp,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier = Modifier
                      .size(40.dp)
                      .clip(CircleShape)
                      .background(colors.mint),
                    contentAlignment = Alignment.Center,
                  ) {
                    UniThinIcon(type = UniIconType.Archive, tint = colors.ink, size = 18.dp)
                  }
                  Spacer(modifier = Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "JSON + photos backup",
                      style = MaterialTheme.typography.titleSmall,
                      color = colors.ink,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                      text = "Full offline archive in a zip file",
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.muted,
                    )
                  }
                }
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .heightIn(min = 48.dp)
                      .minimumInteractiveComponentSize()
                      .clip(CircleShape)
                      .background(colors.peachDeep)
                      .clickable(role = Role.Button) {
                        exportLauncher.launch("uni_planner_backup.zip")
                      }
                      .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = "Export (.zip)",
                      style = MaterialTheme.typography.labelMedium,
                      color = colors.ink,
                      textAlign = TextAlign.Center,
                    )
                  }
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .heightIn(min = 48.dp)
                      .minimumInteractiveComponentSize()
                      .clip(CircleShape)
                      .background(colors.navIndicator)
                      .clickable(role = Role.Button) {
                        importLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                      }
                      .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = "Import (.zip)",
                      style = MaterialTheme.typography.labelMedium,
                      color = colors.navActiveIcon,
                      textAlign = TextAlign.Center,
                    )
                  }
                }
                HorizontalDivider(
                  modifier = Modifier.padding(start = 52.dp),
                  color = colors.canvas,
                )
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier = Modifier
                      .size(40.dp)
                      .clip(CircleShape)
                      .background(colors.periwinkle),
                    contentAlignment = Alignment.Center,
                  ) {
                    UniThinIcon(type = UniIconType.Check, tint = colors.ink, size = 18.dp)
                  }
                  Spacer(modifier = Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "Offline-first & Private",
                      style = MaterialTheme.typography.titleSmall,
                      color = colors.ink,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                      text = "On-device database, no tracking",
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.muted,
                    )
                  }
                  StatusPill(label = "Private", tone = StatusTone.Done)
                }
                HorizontalDivider(
                  modifier = Modifier.padding(start = 52.dp),
                  color = colors.canvas,
                )
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { showAboutDialog = true }
                    .padding(vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier = Modifier
                      .size(40.dp)
                      .clip(CircleShape)
                      .background(colors.peachDeep),
                    contentAlignment = Alignment.Center,
                  ) {
                    Image(
                      painter = painterResource(id = R.drawable.ic_study_logo),
                      contentDescription = "Uni Planner app icon",
                      modifier = Modifier.size(24.dp).clip(CircleShape),
                    )
                  }
                  Spacer(modifier = Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "About Uni Planner",
                      style = MaterialTheme.typography.titleSmall,
                      color = colors.ink,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                      text = "Logo, version, and details",
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.muted,
                    )
                  }
                  StatusPill(label = "v1.0", tone = StatusTone.Neutral)
                }
              }
            }
          }
        }
      }

      // Group 3.5: OUSL LMS Calendar Sync
      item {
        RiseInBlock(index = 3, reduceMotion = reduceMotion) {
          var urlInput by remember(lmsIcalUrl) { mutableStateOf(lmsIcalUrl) }
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Connect LMS calendar",
              style = MaterialTheme.typography.titleMedium,
              color = colors.ink,
            )
            Surface(
              shape = RoundedCornerShape(UniDimens.SheetRadius),
              color = colors.surface,
              shadowElevation = 0.dp,
              tonalElevation = 0.dp,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(18.dp)) {
                Text(
                  text = "Paste your Moodle / OUSL calendar export iCal (.ics) URL below. No password required.",
                  style = MaterialTheme.typography.bodySmall,
                  color = colors.muted,
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                  value = urlInput,
                  onValueChange = { urlInput = it },
                  label = { Text("Calendar .ics URL") },
                  singleLine = true,
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier.fillMaxWidth().testTag("settings_lms_url_input"),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .heightIn(min = 48.dp)
                      .minimumInteractiveComponentSize()
                      .clip(CircleShape)
                      .background(colors.peachDeep)
                      .clickable(role = Role.Button) {
                        onSaveLmsUrl(urlInput)
                        onShowMessage("LMS calendar URL saved")
                      }
                      .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = "Save URL",
                      style = MaterialTheme.typography.labelMedium,
                      color = colors.ink,
                      textAlign = TextAlign.Center,
                    )
                  }
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .heightIn(min = 48.dp)
                      .minimumInteractiveComponentSize()
                      .clip(CircleShape)
                      .background(colors.navIndicator)
                      .clickable(role = Role.Button) {
                        onSaveLmsUrl(urlInput)
                        onSyncLms()
                      }
                      .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = "Sync Now",
                      style = MaterialTheme.typography.labelMedium,
                      color = colors.navActiveIcon,
                      textAlign = TextAlign.Center,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Group 4: Uni Mail Auto-Schedule (OUSL)
      item {
        RiseInBlock(index = 4, reduceMotion = reduceMotion) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Uni Mail Auto-Schedule",
              style = MaterialTheme.typography.titleMedium,
              color = colors.ink,
            )
            Surface(
              shape = RoundedCornerShape(UniDimens.SheetRadius),
              color = colors.surface,
              shadowElevation = 0.dp,
              tonalElevation = 0.dp,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier = Modifier
                      .size(40.dp)
                      .clip(CircleShape)
                      .background(colors.periwinkle),
                    contentAlignment = Alignment.Center,
                  ) {
                    UniThinIcon(type = UniIconType.Spark, tint = colors.ink, size = 18.dp)
                  }
                  Spacer(modifier = Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "Gmail / Outlook (ou.ac.lk)",
                      style = MaterialTheme.typography.titleSmall,
                      color = colors.ink,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                      text = "Auto-detect TMAs, labs & exams on-device",
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.muted,
                    )
                  }
                }
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .heightIn(min = 48.dp)
                      .minimumInteractiveComponentSize()
                      .clip(CircleShape)
                      .background(colors.peachDeep)
                      .clickable(role = Role.Button) {
                        try {
                          context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        } catch (e: Exception) {
                          onShowMessage("Cannot open notification settings")
                        }
                      }
                      .padding(horizontal = 8.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = "Enable",
                      style = MaterialTheme.typography.labelMedium,
                      color = colors.ink,
                      textAlign = TextAlign.Center,
                    )
                  }
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .heightIn(min = 48.dp)
                      .minimumInteractiveComponentSize()
                      .clip(CircleShape)
                      .background(colors.mustard)
                      .clickable(role = Role.Button) {
                        showPasteMailDialog = true
                      }
                      .padding(horizontal = 8.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = "Paste",
                      style = MaterialTheme.typography.labelMedium,
                      color = colors.ink,
                      textAlign = TextAlign.Center,
                    )
                  }
                  if (BuildConfig.DEBUG) {
                    Box(
                      modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(colors.navIndicator)
                        .clickable(role = Role.Button) {
                          onOpenDebugLogs()
                        }
                        .testTag("settings_mail_debug_logs_button")
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = "Debug Logs",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.navActiveIcon,
                        textAlign = TextAlign.Center,
                      )
                    }
                  }
                }
                HorizontalDivider(
                  modifier = Modifier.padding(start = 52.dp),
                  color = colors.canvas,
                )
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) {
                      scope.launch {
                        val db = UniPlannerDatabase.getInstance(context)
                        db.uniMailDao().deleteAllMails()
                        db.uniMailDebugLogDao().clearLogs()
                        onShowMessage("Disconnected and deleted all mail data.")
                      }
                    }
                    .padding(vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier = Modifier
                      .size(40.dp)
                      .clip(CircleShape)
                      .background(colors.pink),
                    contentAlignment = Alignment.Center,
                  ) {
                    UniThinIcon(type = UniIconType.Trash, tint = colors.ink, size = 18.dp)
                  }
                  Spacer(modifier = Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "Disconnect and delete mail data",
                      style = MaterialTheme.typography.titleSmall,
                      color = colors.ink,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                      text = "Clear all parsed mail records",
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.muted,
                    )
                  }
                }
              }
            }
          }
        }
      }

      if (showPasteMailDialog) {
        item {
          PasteMailDialog(
            onDismiss = { showPasteMailDialog = false },
            onParsed = { msg -> onShowMessage(msg) },
          )
        }
      }

      // Group 5: Home Screen Widget
      item {
        RiseInBlock(index = 4, reduceMotion = reduceMotion) {
          val context = LocalContext.current
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Home screen widget",
              style = MaterialTheme.typography.titleMedium,
              color = colors.ink,
            )
            Surface(
              shape = RoundedCornerShape(UniDimens.SheetRadius),
              color = colors.surface,
              shadowElevation = 0.dp,
              tonalElevation = 0.dp,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable(role = Role.Button) {
                    val appWidgetManager = AppWidgetManager.getInstance(context)
                    val myProvider = ComponentName(context, UniPlannerAppWidgetReceiver::class.java)
                    if (appWidgetManager.isRequestPinAppWidgetSupported) {
                      appWidgetManager.requestPinAppWidget(myProvider, null, null)
                      onShowMessage("Widget pin requested!")
                    } else {
                      onShowMessage("Pinning not supported by launcher. Add widget manually.")
                    }
                  }
                  .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.mustard),
                  contentAlignment = Alignment.Center,
                ) {
                  UniThinIcon(type = UniIconType.Spark, tint = colors.ink, size = 18.dp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Add widget to home screen",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.ink,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = "Display next 3 deadlines",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                  )
                }
                StatusPill(label = "Pin", tone = StatusTone.DueSoon)
              }
            }
          }
        }
      }
    }

    if (showAboutDialog) {
      AboutDialog(onDismiss = { showAboutDialog = false })
    }
  }
}

@Composable
private fun SettingsToggleRow(
  icon: UniIconType,
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  val colors = UniTheme.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .size(40.dp)
        .clip(CircleShape)
        .background(colors.peachDeep),
      contentAlignment = Alignment.Center,
    ) {
      UniThinIcon(type = icon, tint = colors.ink, size = 18.dp)
    }
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = colors.ink,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = colors.muted,
      )
    }
    Spacer(modifier = Modifier.width(8.dp))
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
      colors = SwitchDefaults.colors(
        checkedThumbColor = colors.navActiveIcon,
        checkedTrackColor = colors.navIndicator,
        uncheckedThumbColor = colors.ink,
        uncheckedTrackColor = colors.peachDeep,
        uncheckedBorderColor = colors.peachDeep,
      ),
    )
  }
}

@Composable
private fun PasteMailDialog(
  onDismiss: () -> Unit,
  onParsed: (String) -> Unit,
) {
  val colors = UniTheme.colors
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var rawText by remember { mutableStateOf("") }

  androidx.compose.material3.AlertDialog(
    onDismissRequest = onDismiss,
    confirmButton = {
      androidx.compose.material3.TextButton(
        onClick = {
          if (rawText.isNotBlank()) {
            scope.launch {
              val parsed = UniMailParser.parseMail("pasted@ou.ac.lk", "Pasted Mail Event", rawText)
              val db = UniPlannerDatabase.getInstance(context)
              val mailDao = db.uniMailDao()
              val subjectDao = db.subjectDao()
              val deadlineDao = db.deadlineDao()

              mailDao.insertMail(
                UniMailEntity(
                  title = parsed.title,
                  courseCode = parsed.courseCode,
                  typeKey = parsed.typeKey,
                  dueDateEpochMillis = parsed.dueDateEpochMillis,
                  venue = parsed.venue,
                  zoomLink = parsed.zoomLink,
                  sender = "Pasted Mail",
                  status = if (parsed.isSure) "AutoAdded" else "NeedsReview",
                )
              )

              if (parsed.isSure) {
                val subjects = subjectDao.observeSubjectsWithDetails().first()
                var subjectId = subjects.find { it.subject.code.equals(parsed.courseCode, ignoreCase = true) }?.subject?.id ?: 0L
                if (subjectId == 0L) {
                  subjectId = subjectDao.insertSubject(
                    SubjectEntity(
                      code = parsed.courseCode,
                      name = "${parsed.courseCode} Course",
                      paletteKey = "Periwinkle",
                      iconKey = "Book",
                    )
                  )
                }
                val deadlineId = deadlineDao.insertDeadline(
                  DeadlineEntity(
                    title = parsed.title,
                    subjectId = subjectId,
                    typeKey = parsed.typeKey,
                    dueDateEpochMillis = parsed.dueDateEpochMillis,
                    priorityKey = if (parsed.typeKey == "TMA" || parsed.typeKey == "Exam") "High" else "Medium",
                  )
                )
                val item = deadlineDao.getDeadlineWithSubjectOnce(deadlineId)
                if (item != null) {
                  DeadlineReminderScheduler.scheduleRemindersForDeadline(context, item)
                }
                onParsed("Added deadline for ${parsed.courseCode} (${parsed.typeKey})!")
              } else {
                onParsed("Event placed in review (missing date or type).")
              }
              onDismiss()
            }
          }
        }
      ) {
        Text("Parse & Add", color = colors.ink)
      }
    },
    dismissButton = {
      androidx.compose.material3.TextButton(onClick = onDismiss) {
        Text("Cancel", color = colors.muted)
      }
    },
    title = {
      Text("Paste Uni Mail / Notification", style = MaterialTheme.typography.titleLarge, color = colors.ink)
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Paste full mail or notification text here to test on-device parsing:", style = MaterialTheme.typography.bodySmall, color = colors.muted)
        OutlinedTextField(
          value = rawText,
          onValueChange = { rawText = it },
          placeholder = { Text("e.g. EEX3410 TMA 01 due on 20/12/2026") },
          modifier = Modifier.fillMaxWidth().height(140.dp),
        )
      }
    },
    containerColor = colors.surface,
    shape = RoundedCornerShape(UniDimens.SheetRadius),
  )
}

@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
  val colors = UniTheme.colors
  androidx.compose.material3.AlertDialog(
    onDismissRequest = onDismiss,
    confirmButton = {
      androidx.compose.material3.TextButton(onClick = onDismiss) {
        Text("Close", color = colors.ink)
      }
    },
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
          painter = painterResource(id = R.drawable.ic_study_logo),
          contentDescription = "Uni Planner app icon",
          modifier = Modifier.size(40.dp).clip(CircleShape),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text("Uni Planner", style = MaterialTheme.typography.titleLarge, color = colors.ink)
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Version 1.0", style = MaterialTheme.typography.bodyMedium, color = colors.muted)
        Text("Offline-first university student planner with OUSL public news feed and Moodle calendar ICS sync.", style = MaterialTheme.typography.bodyMedium, color = colors.ink)
        Text("Built with Kotlin, Jetpack Compose, and Room Database.", style = MaterialTheme.typography.bodySmall, color = colors.muted)
      }
    },
    containerColor = colors.surface,
    shape = RoundedCornerShape(UniDimens.SheetRadius),
  )
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SettingsScreenPreview() {
  UniPlannerTheme(darkTheme = false) {
    PeachCanvasBackground {
      SettingsScreen(
        darkTheme = false,
        onToggleDarkTheme = {},
        reduceMotion = true,
        onToggleReduceMotion = {},
        hapticsEnabled = true,
        onToggleHaptics = {},
        lmsIcalUrl = "https://example.com/calendar.ics",
        onSaveLmsUrl = {},
        onSyncLms = {},
        onShowMessage = {},
        onBack = {},
        onBellClick = {},
        onOpenDebugLogs = {},
        hasBadge = false,
      )
    }
  }
}
