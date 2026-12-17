package com.example.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.BuildConfig
import com.example.data.local.DeadlineEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.UniMailDebugLogEntity
import com.example.data.local.UniMailEntity
import com.example.data.local.UniPlannerDatabase
import com.example.data.local.UserPreferencesManager
import com.example.data.repository.UniMailParser
import com.example.reminders.DeadlineNotificationManager
import com.example.reminders.DeadlineReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

data class NotificationFilterInput(
  val packageName: String,
  val isGroupSummary: Boolean,
  val extraSubText: String,
  val extraInfoText: String,
  val extraSummaryText: String,
  val extraTitle: String,
  val extraTitleBig: String,
  val extraConversationTitle: String,
  val extraText: String,
  val extraBigText: String,
  val extraTextLines: List<String>,
)

data class NotificationFilterDecision(
  val accepted: Boolean,
  val sourceApp: String,
  val matchedField: String,
  val reason: String,
)

/**
 * Pure, testable filter rules for Gmail and Outlook notifications.
 * Produces decisions containing NO mail body text.
 */
object UniMailNotificationFilter {
  const val GMAIL_PACKAGE = "com.google.android.gm"
  const val OUTLOOK_PACKAGE = "com.microsoft.office.outlook"

  private val UNIVERSITY_DOMAIN_REGEX = Regex("\\b[a-z0-9._%+-]*@(?:[a-z0-9-]+\\.)*(?:ousl\\.lk|ou\\.ac\\.lk)\\b", RegexOption.IGNORE_CASE)

  fun appLabelForPackage(pkg: String): String = when (pkg) {
    GMAIL_PACKAGE -> "Gmail"
    OUTLOOK_PACKAGE -> "Outlook"
    else -> "Other App"
  }

  fun parseTokenList(csv: String): List<String> =
    csv.split(",", "\n", ";")
      .map { it.trim().lowercase() }
      .filter { it.isNotEmpty() }

  fun evaluate(
    input: NotificationFilterInput,
    allowedAccountTokens: List<String>,
    allowedSenderNames: List<String>,
  ): NotificationFilterDecision {
    val sourceApp = appLabelForPackage(input.packageName)

    // 1. Package gate: ONLY Gmail and Outlook notifications are ever inspected
    if (input.packageName != GMAIL_PACKAGE && input.packageName != OUTLOOK_PACKAGE) {
      return NotificationFilterDecision(
        accepted = false,
        sourceApp = sourceApp,
        matchedField = "Package Filter",
        reason = "Ignored non-mail app notification ($sourceApp)",
      )
    }

    // 2. Skip grouped inbox summary notifications ("3 new messages"); child notifications carry individual mails
    if (input.isGroupSummary) {
      return NotificationFilterDecision(
        accepted = false,
        sourceApp = sourceApp,
        matchedField = "FLAG_GROUP_SUMMARY",
        reason = "Skipped $sourceApp group summary notification; individual child items are processed separately",
      )
    }

    // 3. Match receiving university account in Android's account/subtext extras:
    //    - Gmail shows receiving account (e.g. s123456@ousl.lk) in EXTRA_SUB_TEXT / EXTRA_SUMMARY_TEXT
    //    - Outlook may expose account hint in EXTRA_SUB_TEXT or EXTRA_INFO_TEXT
    val accountFields = listOf(
      "EXTRA_SUB_TEXT" to input.extraSubText,
      "EXTRA_INFO_TEXT" to input.extraInfoText,
      "EXTRA_SUMMARY_TEXT" to input.extraSummaryText,
    )
    for ((fieldName, value) in accountFields) {
      val lower = value.lowercase()
      val matchedToken = allowedAccountTokens.firstOrNull { token -> lower.contains(token) }
      if (matchedToken != null) {
        return NotificationFilterDecision(
          accepted = true,
          sourceApp = sourceApp,
          matchedField = fieldName,
          reason = "Matched receiving university account ($matchedToken) in $fieldName",
        )
      }
    }

    // 4. Match sender display name (when Gmail/Outlook hides email address and shows sender name only)
    //    Inspects EXTRA_TITLE, EXTRA_TITLE_BIG, and EXTRA_CONVERSATION_TITLE against user's editable sender list
    val senderFields = listOf(
      "EXTRA_TITLE" to input.extraTitle,
      "EXTRA_TITLE_BIG" to input.extraTitleBig,
      "EXTRA_CONVERSATION_TITLE" to input.extraConversationTitle,
    )
    for ((fieldName, value) in senderFields) {
      val lower = value.lowercase()
      val matchedSender = allowedSenderNames.firstOrNull { sender -> lower.contains(sender) }
      if (matchedSender != null) {
        return NotificationFilterDecision(
          accepted = true,
          sourceApp = sourceApp,
          matchedField = fieldName,
          reason = "Matched editable sender name '$matchedSender' in $fieldName",
        )
      }
    }

    // 5. Fallback domain check in notification body preview (in memory only; never logged)
    val previewCombined = buildString {
      append(input.extraText).append(' ')
      append(input.extraBigText).append(' ')
      input.extraTextLines.forEach { append(it).append(' ') }
    }
    if (UNIVERSITY_DOMAIN_REGEX.containsMatchIn(previewCombined)) {
      return NotificationFilterDecision(
        accepted = true,
        sourceApp = sourceApp,
        matchedField = "EXTRA_TEXT / EXTRA_BIG_TEXT (domain)",
        reason = "Matched explicit @ou.ac.lk / @ousl.lk domain address in preview",
      )
    }

    return NotificationFilterDecision(
      accepted = false,
      sourceApp = sourceApp,
      matchedField = "EXTRA_SUB_TEXT / EXTRA_TITLE",
      reason = "Skipped: receiving university account not shown in EXTRA_SUB_TEXT and sender name did not match editable sender list",
    )
  }
}

class UniMailNotificationListenerService : NotificationListenerService() {

  private val serviceScope = CoroutineScope(Dispatchers.IO)
  private val recentFingerprints = ConcurrentHashMap<String, Long>()

  override fun onNotificationPosted(sbn: StatusBarNotification) {
    val pkg = sbn.packageName ?: return
    val notification = sbn.notification ?: return
    val extras = notification.extras ?: return

    val isGroupSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
    val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
    val infoText = extras.getCharSequence(Notification.EXTRA_INFO_TEXT)?.toString().orEmpty()
    val summaryText = extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)?.toString().orEmpty()
    val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
    val titleBig = extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString().orEmpty()
    val conversationTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString().orEmpty()
    val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
    val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
    val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
      ?.mapNotNull { it?.toString() }
      .orEmpty()

    val filterInput = NotificationFilterInput(
      packageName = pkg,
      isGroupSummary = isGroupSummary,
      extraSubText = subText,
      extraInfoText = infoText,
      extraSummaryText = summaryText,
      extraTitle = title,
      extraTitleBig = titleBig,
      extraConversationTitle = conversationTitle,
      extraText = text,
      extraBigText = bigText,
      extraTextLines = textLines,
    )

    serviceScope.launch {
      val database = UniPlannerDatabase.getInstance(applicationContext)
      val debugLogDao = database.uniMailDebugLogDao()
      val prefsManager = UserPreferencesManager(applicationContext)

      // Fast ignore for non-Gmail/Outlook apps without persisting mail/notification text
      if (pkg != UniMailNotificationFilter.GMAIL_PACKAGE && pkg != UniMailNotificationFilter.OUTLOOK_PACKAGE) {
        if (BuildConfig.DEBUG) {
          debugLogDao.insertLog(
            UniMailDebugLogEntity(
              sourceApp = "Other App",
              matchedField = "Package Filter",
              decision = "Skipped",
              reason = "Ignored non-Gmail/Outlook package",
            ),
          )
        }
        return@launch
      }

      val allowedAccountTokens = UniMailNotificationFilter.parseTokenList(prefsManager.uniMailAccounts.first())
      val allowedSenderNames = UniMailNotificationFilter.parseTokenList(prefsManager.uniMailSenders.first())

      val decision = UniMailNotificationFilter.evaluate(
        input = filterInput,
        allowedAccountTokens = allowedAccountTokens,
        allowedSenderNames = allowedSenderNames,
      )

      // Shortened/grouped duplicate notification suppression via key + content hash (no raw text persisted)
      val contentHash = "${pkg}|${title}|${text}|${bigText}|${textLines.joinToString("|")}".hashCode()
      val fingerprint = "${sbn.key}:$contentHash"
      val now = System.currentTimeMillis()
      val lastSeen = recentFingerprints[fingerprint]
      if (decision.accepted && lastSeen != null && (now - lastSeen) < 120_000L) {
        if (BuildConfig.DEBUG) {
          debugLogDao.insertLog(
            UniMailDebugLogEntity(
              sourceApp = decision.sourceApp,
              matchedField = "Duplicate Filter",
              decision = "Skipped",
              reason = "Suppressed duplicate notification update within 2 minutes",
            ),
          )
        }
        return@launch
      }

      if (BuildConfig.DEBUG) {
        debugLogDao.insertLog(
          UniMailDebugLogEntity(
            sourceApp = decision.sourceApp,
            matchedField = decision.matchedField,
            decision = if (decision.accepted) "Accepted" else "Skipped",
            reason = decision.reason,
          ),
        )
      }

      if (!decision.accepted) {
        return@launch
      }

      recentFingerprints[fingerprint] = now

      try {
        val mailDao = database.uniMailDao()
        val subjectDao = database.subjectDao()
        val deadlineDao = database.deadlineDao()

        val previewLines = textLines.joinToString("\n")
        val fullBody = listOf(titleBig, text, bigText, previewLines)
          .filter { it.isNotBlank() }
          .joinToString("\n")

        val parsed = UniMailParser.parseMail(
          sender = title,
          subject = titleBig.ifBlank { title },
          body = fullBody,
        )

        val status = when {
          parsed.isCancelled -> "Cancelled"
          parsed.isPostponed -> "Postponed"
          parsed.isSure -> "AutoAdded"
          else -> "NeedsReview"
        }

        // Duplicate database event suppression across grouped/reposted notifications
        val existingMails = mailDao.observeAllMails().first()
        val isDuplicateDb = existingMails.any { existing ->
          existing.courseCode.equals(parsed.courseCode, ignoreCase = true) &&
            existing.typeKey.equals(parsed.typeKey, ignoreCase = true) &&
            abs(existing.dueDateEpochMillis - parsed.dueDateEpochMillis) < 3_600_000L &&
            !parsed.isPostponed &&
            !parsed.isCancelled
        }
        if (isDuplicateDb) {
          return@launch
        }

        if (parsed.isPostponed) {
          mailDao.updateEventByCourseAndType(parsed.courseCode, parsed.typeKey, parsed.title, parsed.dueDateEpochMillis)
        }

        val senderLabel = title.ifBlank { "${decision.sourceApp} University Mail" }
        val mailEntity = UniMailEntity(
          title = parsed.title,
          courseCode = parsed.courseCode,
          typeKey = parsed.typeKey,
          dueDateEpochMillis = parsed.dueDateEpochMillis,
          venue = parsed.venue,
          zoomLink = parsed.zoomLink,
          sender = senderLabel,
          status = status,
          originalUid = sbn.key ?: "",
        )

        mailDao.insertMail(mailEntity)

        if (status == "AutoAdded") {
          val subjects = subjectDao.observeSubjectsWithDetails().first()
          var subjectId = subjects.find { it.subject.code.equals(parsed.courseCode, ignoreCase = true) }?.subject?.id ?: 0L
          if (subjectId == 0L) {
            subjectId = subjectDao.insertSubject(
              SubjectEntity(
                code = parsed.courseCode,
                name = "${parsed.courseCode} Course",
                paletteKey = "Periwinkle",
                iconKey = "Book",
                notes = "Auto-imported from OUSL mail",
              ),
            )
          }

          val deadlineId = deadlineDao.insertDeadline(
            DeadlineEntity(
              title = parsed.title,
              subjectId = subjectId,
              typeKey = parsed.typeKey,
              dueDateEpochMillis = parsed.dueDateEpochMillis,
              priorityKey = if (parsed.typeKey == "TMA" || parsed.typeKey == "Exam") "High" else "Medium",
            ),
          )

          val item = deadlineDao.getDeadlineWithSubjectOnce(deadlineId)
          if (item != null) {
            DeadlineReminderScheduler.scheduleRemindersForDeadline(applicationContext, item)
          }

          DeadlineNotificationManager.showDeadlineReminder(
            context = applicationContext,
            deadlineId = deadlineId,
            title = parsed.title,
            subjectCode = parsed.courseCode,
            leadTimeText = "from mail notification",
          )
        }
      } catch (_: Exception) {
        // Privacy-preserving: avoid logging raw notification text on parse/DB errors
      }
    }
  }

  override fun onNotificationRemoved(sbn: StatusBarNotification) {
    // No-op
  }
}
