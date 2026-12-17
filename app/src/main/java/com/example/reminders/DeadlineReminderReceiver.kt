package com.example.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class DeadlineReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val deadlineId = intent.getLongExtra("EXTRA_DEADLINE_ID", -1L)
    val title = intent.getStringExtra("EXTRA_TITLE") ?: "Upcoming deadline"
    val subjectCode = intent.getStringExtra("EXTRA_SUBJECT_CODE") ?: "Course"
    val leadText = intent.getStringExtra("EXTRA_LEAD_TEXT") ?: "soon"

    if (deadlineId != -1L) {
      DeadlineNotificationManager.showDeadlineReminder(
        context = context,
        deadlineId = deadlineId,
        title = title,
        subjectCode = subjectCode,
        leadTimeText = leadText,
      )
    }
  }
}
