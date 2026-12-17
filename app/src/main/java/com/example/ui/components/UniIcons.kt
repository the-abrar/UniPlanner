package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.UniTheme
import kotlin.math.cos
import kotlin.math.sin

enum class UniIconType {
  Today,
  Deadlines,
  Focus,
  Subjects,
  Settings,
  Bell,
  Search,
  ArrowUpRight,
  ArrowBack,
  Check,
  Tasks,
  Clock,
  Book,
  Close,
  Play,
  Pause,
  Reset,
  Note,
  Moon,
  Spark,
  Archive,
  Plus,
  Camera,
  Photo,
  Edit,
  Trash,
}

@Composable
fun UniThinIcon(
  type: UniIconType,
  modifier: Modifier = Modifier,
  tint: Color = UniTheme.colors.ink,
  size: Dp = 22.dp,
  strokeWidth: Dp = 1.5.dp,
) {
  Canvas(modifier = modifier.size(size)) {
    val w = this.size.width
    val h = this.size.height
    val stroke = Stroke(
      width = strokeWidth.toPx(),
      cap = StrokeCap.Round,
      join = StrokeJoin.Round,
    )

    when (type) {
      UniIconType.Today -> {
        val path = Path().apply {
          moveTo(w * 0.16f, h * 0.44f)
          lineTo(w * 0.50f, h * 0.16f)
          lineTo(w * 0.84f, h * 0.44f)
          moveTo(w * 0.24f, h * 0.40f)
          lineTo(w * 0.24f, h * 0.82f)
          lineTo(w * 0.76f, h * 0.82f)
          lineTo(w * 0.76f, h * 0.40f)
        }
        drawPath(path, tint, style = stroke)
        drawLine(tint, Offset(w * 0.42f, h * 0.82f), Offset(w * 0.42f, h * 0.58f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.58f, h * 0.82f), Offset(w * 0.58f, h * 0.58f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.42f, h * 0.58f), Offset(w * 0.58f, h * 0.58f), stroke.width, StrokeCap.Round)
      }

      UniIconType.Deadlines -> {
        drawRoundRect(
          color = tint,
          topLeft = Offset(w * 0.16f, h * 0.22f),
          size = Size(w * 0.68f, h * 0.62f),
          cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
          style = stroke,
        )
        drawLine(tint, Offset(w * 0.16f, h * 0.40f), Offset(w * 0.84f, h * 0.40f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.34f, h * 0.14f), Offset(w * 0.34f, h * 0.28f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.66f, h * 0.14f), Offset(w * 0.66f, h * 0.28f), stroke.width, StrokeCap.Round)
        drawCircle(tint, radius = w * 0.04f, center = Offset(w * 0.36f, h * 0.58f))
        drawCircle(tint, radius = w * 0.04f, center = Offset(w * 0.50f, h * 0.58f))
        drawCircle(tint, radius = w * 0.04f, center = Offset(w * 0.64f, h * 0.58f))
        drawCircle(tint, radius = w * 0.04f, center = Offset(w * 0.36f, h * 0.70f))
      }

      UniIconType.Focus -> {
        drawCircle(
          color = tint,
          radius = w * 0.33f,
          center = Offset(w * 0.50f, h * 0.54f),
          style = stroke,
        )
        drawLine(tint, Offset(w * 0.40f, h * 0.14f), Offset(w * 0.60f, h * 0.14f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.50f, h * 0.14f), Offset(w * 0.50f, h * 0.21f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.50f, h * 0.54f), Offset(w * 0.50f, h * 0.37f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.50f, h * 0.54f), Offset(w * 0.64f, h * 0.60f), stroke.width, StrokeCap.Round)
      }

      UniIconType.Subjects, UniIconType.Book -> {
        val leftPage = Path().apply {
          moveTo(w * 0.50f, h * 0.26f)
          cubicTo(w * 0.38f, h * 0.20f, w * 0.24f, h * 0.20f, w * 0.14f, h * 0.26f)
          lineTo(w * 0.14f, h * 0.78f)
          cubicTo(w * 0.24f, h * 0.72f, w * 0.38f, h * 0.72f, w * 0.50f, h * 0.78f)
          close()
        }
        val rightPage = Path().apply {
          moveTo(w * 0.50f, h * 0.26f)
          cubicTo(w * 0.62f, h * 0.20f, w * 0.76f, h * 0.20f, w * 0.86f, h * 0.26f)
          lineTo(w * 0.86f, h * 0.78f)
          cubicTo(w * 0.76f, h * 0.72f, w * 0.62f, h * 0.72f, w * 0.50f, h * 0.78f)
          close()
        }
        drawPath(leftPage, tint, style = stroke)
        drawPath(rightPage, tint, style = stroke)
      }

      UniIconType.Settings -> {
        drawCircle(tint, radius = w * 0.14f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
        drawCircle(tint, radius = w * 0.31f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
        for (i in 0 until 6) {
          val angle = (i * 60.0) * Math.PI / 180.0
          val r1 = w * 0.31f
          val r2 = w * 0.40f
          val cx = w * 0.50f
          val cy = h * 0.50f
          drawLine(
            color = tint,
            start = Offset(cx + (r1 * cos(angle)).toFloat(), cy + (r1 * sin(angle)).toFloat()),
            end = Offset(cx + (r2 * cos(angle)).toFloat(), cy + (r2 * sin(angle)).toFloat()),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
          )
        }
      }

      UniIconType.Bell -> {
        val bell = Path().apply {
          moveTo(w * 0.24f, h * 0.68f)
          lineTo(w * 0.76f, h * 0.68f)
          lineTo(w * 0.70f, h * 0.54f)
          lineTo(w * 0.70f, h * 0.42f)
          cubicTo(w * 0.70f, h * 0.26f, w * 0.60f, h * 0.18f, w * 0.50f, h * 0.18f)
          cubicTo(w * 0.40f, h * 0.18f, w * 0.30f, h * 0.26f, w * 0.30f, h * 0.42f)
          lineTo(w * 0.30f, h * 0.54f)
          close()
        }
        drawPath(bell, tint, style = stroke)
        drawLine(tint, Offset(w * 0.42f, h * 0.78f), Offset(w * 0.58f, h * 0.78f), stroke.width, StrokeCap.Round)
      }

      UniIconType.Search -> {
        drawCircle(tint, radius = w * 0.27f, center = Offset(w * 0.44f, h * 0.44f), style = stroke)
        drawLine(tint, Offset(w * 0.64f, h * 0.64f), Offset(w * 0.82f, h * 0.82f), stroke.width, StrokeCap.Round)
      }

      UniIconType.ArrowUpRight -> {
        drawLine(tint, Offset(w * 0.28f, h * 0.72f), Offset(w * 0.72f, h * 0.28f), stroke.width, StrokeCap.Round)
        val head = Path().apply {
          moveTo(w * 0.38f, h * 0.28f)
          lineTo(w * 0.72f, h * 0.28f)
          lineTo(w * 0.72f, h * 0.62f)
        }
        drawPath(head, tint, style = stroke)
      }

      UniIconType.ArrowBack -> {
        drawLine(tint, Offset(w * 0.76f, h * 0.50f), Offset(w * 0.24f, h * 0.50f), stroke.width, StrokeCap.Round)
        val head = Path().apply {
          moveTo(w * 0.46f, h * 0.28f)
          lineTo(w * 0.24f, h * 0.50f)
          lineTo(w * 0.46f, h * 0.72f)
        }
        drawPath(head, tint, style = stroke)
      }

      UniIconType.Check -> {
        val tick = Path().apply {
          moveTo(w * 0.22f, h * 0.52f)
          lineTo(w * 0.42f, h * 0.72f)
          lineTo(w * 0.78f, h * 0.32f)
        }
        drawPath(tick, tint, style = stroke)
      }

      UniIconType.Tasks -> {
        drawRoundRect(
          color = tint,
          topLeft = Offset(w * 0.18f, h * 0.18f),
          size = Size(w * 0.64f, h * 0.64f),
          cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
          style = stroke,
        )
        val tick = Path().apply {
          moveTo(w * 0.34f, h * 0.50f)
          lineTo(w * 0.46f, h * 0.62f)
          lineTo(w * 0.68f, h * 0.38f)
        }
        drawPath(tick, tint, style = stroke)
      }

      UniIconType.Clock -> {
        drawCircle(tint, radius = w * 0.35f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
        drawLine(tint, Offset(w * 0.50f, h * 0.50f), Offset(w * 0.50f, h * 0.32f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.50f, h * 0.50f), Offset(w * 0.64f, h * 0.56f), stroke.width, StrokeCap.Round)
      }

      UniIconType.Close -> {
        drawLine(tint, Offset(w * 0.28f, h * 0.28f), Offset(w * 0.72f, h * 0.72f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.72f, h * 0.28f), Offset(w * 0.28f, h * 0.72f), stroke.width, StrokeCap.Round)
      }

      UniIconType.Play -> {
        val tri = Path().apply {
          moveTo(w * 0.30f, h * 0.22f)
          lineTo(w * 0.78f, h * 0.50f)
          lineTo(w * 0.30f, h * 0.78f)
          close()
        }
        drawPath(tri, tint, style = stroke)
      }

      UniIconType.Pause -> {
        drawLine(tint, Offset(w * 0.36f, h * 0.24f), Offset(w * 0.36f, h * 0.76f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.64f, h * 0.24f), Offset(w * 0.64f, h * 0.76f), stroke.width, StrokeCap.Round)
      }

      UniIconType.Reset -> {
        drawArc(
          color = tint,
          startAngle = -50f,
          sweepAngle = 285f,
          useCenter = false,
          topLeft = Offset(w * 0.18f, h * 0.18f),
          size = Size(w * 0.64f, h * 0.64f),
          style = stroke,
        )
        val head = Path().apply {
          moveTo(w * 0.60f, h * 0.16f)
          lineTo(w * 0.76f, h * 0.24f)
          lineTo(w * 0.64f, h * 0.36f)
        }
        drawPath(head, tint, style = stroke)
      }

      UniIconType.Note -> {
        drawRoundRect(
          color = tint,
          topLeft = Offset(w * 0.20f, h * 0.14f),
          size = Size(w * 0.60f, h * 0.72f),
          cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
          style = stroke,
        )
        drawLine(tint, Offset(w * 0.34f, h * 0.36f), Offset(w * 0.66f, h * 0.36f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.34f, h * 0.52f), Offset(w * 0.66f, h * 0.52f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.34f, h * 0.68f), Offset(w * 0.54f, h * 0.68f), stroke.width, StrokeCap.Round)
      }

      UniIconType.Moon -> {
        val crescent = Path().apply {
          moveTo(w * 0.66f, h * 0.20f)
          cubicTo(w * 0.42f, h * 0.22f, w * 0.26f, h * 0.42f, w * 0.32f, h * 0.64f)
          cubicTo(w * 0.38f, h * 0.80f, w * 0.60f, h * 0.86f, w * 0.78f, h * 0.72f)
          cubicTo(w * 0.56f, h * 0.72f, w * 0.46f, h * 0.54f, w * 0.52f, h * 0.36f)
          cubicTo(w * 0.56f, h * 0.28f, w * 0.60f, h * 0.22f, w * 0.66f, h * 0.20f)
          close()
        }
        drawPath(crescent, tint, style = stroke)
      }

      UniIconType.Spark -> {
        drawLine(tint, Offset(w * 0.50f, h * 0.16f), Offset(w * 0.50f, h * 0.84f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.16f, h * 0.50f), Offset(w * 0.84f, h * 0.50f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.28f, h * 0.28f), Offset(w * 0.72f, h * 0.72f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.72f, h * 0.28f), Offset(w * 0.28f, h * 0.72f), stroke.width, StrokeCap.Round)
      }

      UniIconType.Archive -> {
        drawRoundRect(
          color = tint,
          topLeft = Offset(w * 0.14f, h * 0.20f),
          size = Size(w * 0.72f, h * 0.18f),
          cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
          style = stroke,
        )
        drawRoundRect(
          color = tint,
          topLeft = Offset(w * 0.20f, h * 0.38f),
          size = Size(w * 0.60f, h * 0.44f),
          cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
          style = stroke,
        )
        drawLine(tint, Offset(w * 0.40f, h * 0.56f), Offset(w * 0.60f, h * 0.56f), stroke.width, StrokeCap.Round)
      }

      UniIconType.Plus -> {
        drawLine(tint, Offset(w * 0.50f, h * 0.22f), Offset(w * 0.50f, h * 0.78f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.22f, h * 0.50f), Offset(w * 0.78f, h * 0.50f), stroke.width, StrokeCap.Round)
      }

      UniIconType.Camera -> {
        drawRoundRect(
          color = tint,
          topLeft = Offset(w * 0.14f, h * 0.28f),
          size = Size(w * 0.72f, h * 0.52f),
          cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
          style = stroke,
        )
        val topBump = Path().apply {
          moveTo(w * 0.34f, h * 0.28f)
          lineTo(w * 0.40f, h * 0.18f)
          lineTo(w * 0.60f, h * 0.18f)
          lineTo(w * 0.66f, h * 0.28f)
        }
        drawPath(topBump, tint, style = stroke)
        drawCircle(tint, radius = w * 0.14f, center = Offset(w * 0.50f, h * 0.54f), style = stroke)
      }

      UniIconType.Photo -> {
        drawRoundRect(
          color = tint,
          topLeft = Offset(w * 0.16f, h * 0.18f),
          size = Size(w * 0.68f, h * 0.64f),
          cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
          style = stroke,
        )
        drawCircle(tint, radius = w * 0.07f, center = Offset(w * 0.34f, h * 0.36f), style = stroke)
        val hills = Path().apply {
          moveTo(w * 0.22f, h * 0.72f)
          lineTo(w * 0.44f, h * 0.50f)
          lineTo(w * 0.58f, h * 0.64f)
          lineTo(w * 0.68f, h * 0.54f)
          lineTo(w * 0.78f, h * 0.72f)
        }
        drawPath(hills, tint, style = stroke)
      }

      UniIconType.Edit -> {
        val pen = Path().apply {
          moveTo(w * 0.20f, h * 0.80f)
          lineTo(w * 0.24f, h * 0.62f)
          lineTo(w * 0.68f, h * 0.18f)
          lineTo(w * 0.82f, h * 0.32f)
          lineTo(w * 0.38f, h * 0.76f)
          close()
        }
        drawPath(pen, tint, style = stroke)
      }

      UniIconType.Trash -> {
        drawLine(tint, Offset(w * 0.20f, h * 0.28f), Offset(w * 0.80f, h * 0.28f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.38f, h * 0.18f), Offset(w * 0.62f, h * 0.18f), stroke.width, StrokeCap.Round)
        val bin = Path().apply {
          moveTo(w * 0.28f, h * 0.28f)
          lineTo(w * 0.32f, h * 0.80f)
          lineTo(w * 0.68f, h * 0.80f)
          lineTo(w * 0.72f, h * 0.28f)
        }
        drawPath(bin, tint, style = stroke)
      }
    }
  }
}

enum class ActionIllustrationType {
  Deadline,
  Note,
  Focus,
  Photo,
  Quiz,
  Flashcards,
  AskNotes,
}

@Composable
fun ActionLineIllustration(
  type: ActionIllustrationType,
  modifier: Modifier = Modifier,
  tint: Color = UniTheme.colors.ink,
) {
  Canvas(modifier = modifier.size(34.dp)) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

    when (type) {
      ActionIllustrationType.Deadline -> {
        drawRoundRect(
          color = tint,
          topLeft = Offset(w * 0.12f, h * 0.20f),
          size = Size(w * 0.76f, h * 0.66f),
          cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
          style = stroke,
        )
        drawLine(tint, Offset(w * 0.12f, h * 0.40f), Offset(w * 0.88f, h * 0.40f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.34f, h * 0.10f), Offset(w * 0.34f, h * 0.24f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.66f, h * 0.10f), Offset(w * 0.66f, h * 0.24f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.32f, h * 0.60f), Offset(w * 0.46f, h * 0.70f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.46f, h * 0.70f), Offset(w * 0.68f, h * 0.50f), stroke.width, StrokeCap.Round)
      }

      ActionIllustrationType.Note -> {
        drawRoundRect(
          color = tint,
          topLeft = Offset(w * 0.16f, h * 0.12f),
          size = Size(w * 0.68f, h * 0.76f),
          cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
          style = stroke,
        )
        drawLine(tint, Offset(w * 0.32f, h * 0.34f), Offset(w * 0.68f, h * 0.34f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.32f, h * 0.50f), Offset(w * 0.68f, h * 0.50f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.32f, h * 0.66f), Offset(w * 0.54f, h * 0.66f), stroke.width, StrokeCap.Round)
      }

      ActionIllustrationType.Focus -> {
        val glass = Path().apply {
          moveTo(w * 0.24f, h * 0.16f)
          lineTo(w * 0.76f, h * 0.16f)
          lineTo(w * 0.52f, h * 0.50f)
          lineTo(w * 0.76f, h * 0.84f)
          lineTo(w * 0.24f, h * 0.84f)
          lineTo(w * 0.48f, h * 0.50f)
          close()
        }
        drawPath(glass, tint, style = stroke)
      }

      ActionIllustrationType.Photo -> {
        drawRoundRect(
          color = tint,
          topLeft = Offset(w * 0.12f, h * 0.26f),
          size = Size(w * 0.76f, h * 0.56f),
          cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
          style = stroke,
        )
        val topBump = Path().apply {
          moveTo(w * 0.34f, h * 0.26f)
          lineTo(w * 0.40f, h * 0.16f)
          lineTo(w * 0.60f, h * 0.16f)
          lineTo(w * 0.66f, h * 0.26f)
        }
        drawPath(topBump, tint, style = stroke)
        drawCircle(tint, radius = w * 0.15f, center = Offset(w * 0.50f, h * 0.54f), style = stroke)
      }

      ActionIllustrationType.Quiz -> {
        drawCircle(tint, radius = w * 0.34f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
        val tick = Path().apply {
          moveTo(w * 0.34f, h * 0.52f)
          lineTo(w * 0.46f, h * 0.64f)
          lineTo(w * 0.68f, h * 0.38f)
        }
        drawPath(tick, tint, style = stroke)
      }

      ActionIllustrationType.Flashcards -> {
        drawRoundRect(
          color = tint,
          topLeft = Offset(w * 0.12f, h * 0.28f),
          size = Size(w * 0.62f, h * 0.54f),
          cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
          style = stroke,
        )
        drawRoundRect(
          color = tint,
          topLeft = Offset(w * 0.28f, h * 0.16f),
          size = Size(w * 0.60f, h * 0.52f),
          cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
          style = stroke,
        )
        drawLine(tint, Offset(w * 0.42f, h * 0.36f), Offset(w * 0.72f, h * 0.36f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.42f, h * 0.50f), Offset(w * 0.62f, h * 0.50f), stroke.width, StrokeCap.Round)
      }

      ActionIllustrationType.AskNotes -> {
        val bubble = Path().apply {
          moveTo(w * 0.16f, h * 0.22f)
          lineTo(w * 0.84f, h * 0.22f)
          lineTo(w * 0.84f, h * 0.66f)
          lineTo(w * 0.44f, h * 0.66f)
          lineTo(w * 0.26f, h * 0.82f)
          lineTo(w * 0.26f, h * 0.66f)
          lineTo(w * 0.16f, h * 0.66f)
          close()
        }
        drawPath(bubble, tint, style = stroke)
        drawCircle(tint, radius = w * 0.045f, center = Offset(w * 0.36f, h * 0.44f))
        drawCircle(tint, radius = w * 0.045f, center = Offset(w * 0.50f, h * 0.44f))
        drawCircle(tint, radius = w * 0.045f, center = Offset(w * 0.64f, h * 0.44f))
      }
    }
  }
}

@Composable
fun StudentAvatar(
  modifier: Modifier = Modifier,
  backgroundColor: Color = UniTheme.colors.periwinkle,
  strokeColor: Color = UniTheme.colors.ink,
) {
  Canvas(modifier = modifier.size(48.dp)) {
    val w = size.width
    val h = size.height
    drawCircle(color = backgroundColor)
    val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawCircle(
      color = strokeColor,
      radius = w * 0.16f,
      center = Offset(w * 0.50f, h * 0.39f),
      style = stroke,
    )
    val shoulders = Path().apply {
      moveTo(w * 0.25f, h * 0.78f)
      cubicTo(w * 0.27f, h * 0.60f, w * 0.73f, h * 0.60f, w * 0.75f, h * 0.78f)
    }
    drawPath(shoulders, strokeColor, style = stroke)
  }
}
