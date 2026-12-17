package com.example.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.MainActivity
import com.example.R
import com.example.data.local.DeadlineWithSubject
import com.example.data.local.UniPlannerDatabase
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class UniPlannerAppWidget : GlanceAppWidget() {

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val database = UniPlannerDatabase.getInstance(context)
    val deadlines = try {
      database.deadlineDao().observeDeadlinesWithSubject().first()
    } catch (e: Exception) {
      emptyList()
    }

    val now = System.currentTimeMillis()
    val activeDeadlines = deadlines
      .filter { !it.deadline.isCompleted && it.deadline.dueDateEpochMillis >= now - TimeUnit.HOURS.toMillis(24) }
      .sortedBy { it.deadline.dueDateEpochMillis }
      .take(3)

    provideContent {
      GlanceTheme {
        WidgetContent(deadlines = activeDeadlines)
      }
    }
  }

  @Composable
  private fun WidgetContent(deadlines: List<DeadlineWithSubject>) {
    Column(
      modifier = GlanceModifier
        .fillMaxSize()
        .background(ImageProvider(R.drawable.widget_background))
        .padding(14.dp)
        .clickable(actionStartActivity<MainActivity>()),
      verticalAlignment = Alignment.Vertical.Top,
    ) {
      Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Vertical.CenterVertically,
      ) {
        Text(
          text = "Uni Planner • Next Deadlines",
          style = TextStyle(
            color = ColorProvider(day = Color(0xFF111111), night = Color(0xFFEEEEEE)),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
          ),
        )
      }

      Spacer(modifier = GlanceModifier.height(8.dp))

      if (deadlines.isEmpty()) {
        Text(
          text = "All caught up! No pending deadlines.",
          style = TextStyle(
            color = ColorProvider(day = Color(0xFF66615F), night = Color(0xFFB0AAA7)),
            fontSize = 12.sp,
          ),
        )
      } else {
        deadlines.forEach { item ->
          val diffMillis = item.deadline.dueDateEpochMillis - System.currentTimeMillis()
          val days = TimeUnit.MILLISECONDS.toDays(diffMillis)
          val timeLeftText = when {
            days < 0 -> "Overdue"
            days == 0L -> "Due today"
            days == 1L -> "Due tomorrow"
            else -> "Due in $days days"
          }
          val subjectCode = item.subject?.code ?: "General"

          Column(
            modifier = GlanceModifier
              .fillMaxWidth()
              .padding(vertical = 4.dp),
          ) {
            Row(
              modifier = GlanceModifier.fillMaxWidth(),
              verticalAlignment = Alignment.Vertical.CenterVertically,
            ) {
              Text(
                text = "• ${item.deadline.title}",
                style = TextStyle(
                  color = ColorProvider(day = Color(0xFF111111), night = Color(0xFFEEEEEE)),
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Medium,
                ),
                modifier = GlanceModifier.defaultWeight(),
              )
              Text(
                text = timeLeftText,
                style = TextStyle(
                  color = ColorProvider(day = Color(0xFF7C5CFF), night = Color(0xFF9E84FF)),
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                ),
              )
            }
            Text(
              text = "$subjectCode • ${item.deadline.typeKey}",
              style = TextStyle(
                color = ColorProvider(day = Color(0xFF66615F), night = Color(0xFFB0AAA7)),
                fontSize = 11.sp,
              ),
            )
          }
        }
      }
    }
  }
}

class UniPlannerAppWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = UniPlannerAppWidget()
}
