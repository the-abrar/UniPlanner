package com.example.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

object DeadlineNotificationManager {
  const val CHANNEL_REMINDERS = "uni_deadlines_channel"
  const val CHANNEL_FOCUS = "uni_focus_channel"
  private const val NOTIFICATION_ID_BASE = 1000

  fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

      val remindersChannel = NotificationChannel(
        CHANNEL_REMINDERS,
        "Deadline Reminders",
        NotificationManager.IMPORTANCE_HIGH
      ).apply {
        description = "Alerts for upcoming assignments, TMAs, and exams"
        enableVibration(true)
      }

      val focusChannel = NotificationChannel(
        CHANNEL_FOCUS,
        "Focus Timer",
        NotificationManager.IMPORTANCE_LOW
      ).apply {
        description = "Shows active study and focus timer progress"
      }

      notificationManager.createNotificationChannel(remindersChannel)
      notificationManager.createNotificationChannel(focusChannel)
    }
  }

  fun showDeadlineReminder(
    context: Context,
    deadlineId: Long,
    title: String,
    subjectCode: String,
    leadTimeText: String,
  ) {
    ensureChannels(context)
    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pendingIntent = PendingIntent.getActivity(
      context,
      deadlineId.toInt(),
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
      .setSmallIcon(R.drawable.ic_study_logo)
      .setContentTitle("Deadline Alert: $subjectCode")
      .setContentText("$title is due $leadTimeText!")
      .setStyle(NotificationCompat.BigTextStyle().bigText("$title ($subjectCode) is due $leadTimeText. Open Uni Planner to review."))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setContentIntent(pendingIntent)
      .setAutoCancel(true)
      .build()

    val notificationId = (NOTIFICATION_ID_BASE + (deadlineId % 10000)).toInt()
    notificationManager.notify(notificationId, notification)
  }

  fun buildFocusNotification(
    context: Context,
    subjectCode: String,
    formattedTime: String,
  ): android.app.Notification {
    ensureChannels(context)
    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    val pendingIntent = PendingIntent.getActivity(
      context,
      999,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    return NotificationCompat.Builder(context, CHANNEL_FOCUS)
      .setSmallIcon(R.drawable.ic_study_logo)
      .setContentTitle("Focus Session: $subjectCode")
      .setContentText("Remaining: $formattedTime")
      .setContentIntent(pendingIntent)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .build()
  }

  fun updateFocusNotification(context: Context, subjectCode: String, formattedTime: String) {
    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val notif = buildFocusNotification(context, subjectCode, formattedTime)
    notificationManager.notify(999, notif)
  }

  fun cancelFocusNotification(context: Context) {
    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    notificationManager.cancel(999)
  }
}
