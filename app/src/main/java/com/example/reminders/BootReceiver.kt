package com.example.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.UniPlannerDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action
    if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
      val pendingResult = goAsync()
      CoroutineScope(Dispatchers.IO).launch {
        try {
          val database = UniPlannerDatabase.getInstance(context)
          val deadlines = database.deadlineDao().observeDeadlinesWithSubject().first()
          val now = System.currentTimeMillis()
          for (item in deadlines) {
            if (!item.deadline.isCompleted && item.deadline.dueDateEpochMillis > now) {
              DeadlineReminderScheduler.scheduleRemindersForDeadline(context, item)
            }
          }
        } catch (e: Exception) {
          e.printStackTrace()
        } finally {
          pendingResult.finish()
        }
      }
    }
  }
}
