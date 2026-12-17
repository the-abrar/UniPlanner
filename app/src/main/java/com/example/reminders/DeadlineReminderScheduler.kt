package com.example.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.DeadlineWithSubject
import java.util.concurrent.TimeUnit

object DeadlineReminderScheduler {

  private val LEAD_TIMES = listOf(
    Pair(TimeUnit.DAYS.toMillis(7), "in 7 days"),
    Pair(TimeUnit.DAYS.toMillis(3), "in 3 days"),
    Pair(TimeUnit.DAYS.toMillis(1), "tomorrow"),
    Pair(TimeUnit.HOURS.toMillis(2), "in 2 hours"),
  )

  fun scheduleRemindersForDeadline(context: Context, item: DeadlineWithSubject) {
    if (item.deadline.isCompleted) {
      cancelRemindersForDeadline(context, item.deadline.id)
      return
    }

    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val now = System.currentTimeMillis()
    val dueDate = item.deadline.dueDateEpochMillis

    LEAD_TIMES.forEachIndexed { index, (leadMillis, leadText) ->
      val triggerAtMillis = dueDate - leadMillis
      if (triggerAtMillis > now) {
        val requestCode = generateRequestCode(item.deadline.id, index)
        val intent = Intent(context, DeadlineReminderReceiver::class.java).apply {
          putExtra("EXTRA_DEADLINE_ID", item.deadline.id)
          putExtra("EXTRA_TITLE", item.deadline.title)
          putExtra("EXTRA_SUBJECT_CODE", item.subject?.code ?: "Course")
          putExtra("EXTRA_LEAD_TEXT", leadText)
        }
        val pendingIntent = PendingIntent.getBroadcast(
          context,
          requestCode,
          intent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
              alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
              alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
          } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
          } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
          }
        } catch (e: Exception) {
          alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
      }
    }
  }

  fun cancelRemindersForDeadline(context: Context, deadlineId: Long) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    for (index in LEAD_TIMES.indices) {
      val requestCode = generateRequestCode(deadlineId, index)
      val intent = Intent(context, DeadlineReminderReceiver::class.java)
      val pendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
      )
      if (pendingIntent != null) {
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
      }
    }
  }

  private fun generateRequestCode(deadlineId: Long, leadIndex: Int): Int {
    return ((deadlineId % 100000) * 10 + leadIndex).toInt()
  }
}
