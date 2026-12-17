package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.UniDimens
import com.example.ui.theme.UniTheme
import kotlinx.coroutines.delay

@Composable
fun rememberShouldReduceMotion(userReduceMotion: Boolean = false): Boolean {
  val context = LocalContext.current
  val animatorScale = remember(context) {
    runCatching {
      Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
      )
    }.getOrDefault(1f)
  }
  return userReduceMotion || animatorScale == 0f
}

fun Modifier.pressScaleClick(
  reduceMotion: Boolean = false,
  interactionSource: MutableInteractionSource? = null,
  onClick: () -> Unit,
): Modifier = composed {
  val source = interactionSource ?: remember { MutableInteractionSource() }
  val isPressed by source.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed && !reduceMotion) 0.96f else 1f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "pressScale",
  )
  this
    .graphicsLayer {
      scaleX = scale
      scaleY = scale
    }
    .clickable(
      interactionSource = source,
      indication = null,
      onClick = onClick,
    )
}

@Composable
fun RiseInBlock(
  index: Int,
  reduceMotion: Boolean,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val progress = remember { Animatable(if (reduceMotion) 1f else 0f) }

  LaunchedEffect(reduceMotion) {
    if (reduceMotion) {
      progress.snapTo(1f)
    } else if (progress.value < 1f) {
      delay((index.coerceAtMost(5) * 45L))
      progress.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
      )
    }
  }

  Box(
    modifier = modifier.graphicsLayer {
      alpha = progress.value
      translationY = (1f - progress.value) * 18.dp.toPx()
    }
  ) {
    content()
  }
}

@Composable
fun PeachCanvasBackground(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val peach = UniTheme.colors.peach
  val canvas = UniTheme.colors.canvas

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(canvas)
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(300.dp)
        .background(
          Brush.verticalGradient(
            colors = listOf(peach, peach.copy(alpha = 0.72f), canvas)
          )
        )
    )
    content()
  }
}

@Composable
fun RoundIconButton(
  icon: UniIconType,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  containerColor: Color = UniTheme.colors.peachDeep,
  tint: Color = UniTheme.colors.ink,
  reduceMotion: Boolean = false,
  hasBadge: Boolean = false,
) {
  Box(
    modifier = modifier
      .size(48.dp)
      .minimumInteractiveComponentSize()
      .clip(CircleShape)
      .background(containerColor)
      .pressScaleClick(reduceMotion = reduceMotion, onClick = onClick)
      .semantics {
        this.contentDescription = contentDescription
      },
    contentAlignment = Alignment.Center,
  ) {
    UniThinIcon(type = icon, tint = tint, size = 20.dp)
    if (hasBadge) {
      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(10.dp)
          .size(10.dp)
          .clip(CircleShape)
          .background(UniTheme.colors.navIndicator)
      )
    }
  }
}

@Composable
fun ActionCard(
  title: String,
  containerColor: Color,
  illustration: ActionIllustrationType,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  reduceMotion: Boolean = false,
  testTag: String? = null,
) {
  val colors = UniTheme.colors
  val baseModifier = if (testTag != null) modifier.testTag(testTag) else modifier

  Column(
    modifier = baseModifier
      .fillMaxWidth()
      .heightIn(min = 128.dp)
      .clip(RoundedCornerShape(UniDimens.CardRadius))
      .background(containerColor)
      .pressScaleClick(reduceMotion = reduceMotion, onClick = onClick)
      .padding(16.dp),
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleSmall,
      color = colors.ink,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(modifier = Modifier.height(16.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Bottom,
    ) {
      ActionLineIllustration(
        type = illustration,
        tint = colors.ink,
      )
      Box(
        modifier = Modifier
          .size(34.dp)
          .clip(CircleShape)
          .background(colors.circleButtonOnCard),
        contentAlignment = Alignment.Center,
      ) {
        UniThinIcon(
          type = UniIconType.ArrowUpRight,
          tint = colors.ink,
          size = 16.dp,
        )
      }
    }
  }
}

@Composable
fun StatChip(
  icon: UniIconType,
  value: String,
  label: String,
  modifier: Modifier = Modifier,
  containerColor: Color = UniTheme.colors.chipOnHero,
) {
  val colors = UniTheme.colors
  Surface(
    modifier = modifier,
    shape = CircleShape,
    color = containerColor,
    shadowElevation = 0.dp,
    tonalElevation = 0.dp,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      UniThinIcon(type = icon, tint = colors.ink, size = 15.dp)
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.labelMedium,
        color = colors.ink,
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = colors.muted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

enum class StatusTone {
  Done,
  DueSoon,
  Overdue,
  Neutral,
}

@Composable
fun StatusPill(
  label: String,
  tone: StatusTone,
  modifier: Modifier = Modifier,
) {
  val colors = UniTheme.colors
  val (bg, dot) = when (tone) {
    StatusTone.Done -> colors.mint to colors.doneDot
    StatusTone.DueSoon -> colors.butter to colors.dueSoonDot
    StatusTone.Overdue -> colors.pink to colors.overdueDot
    StatusTone.Neutral -> colors.peachDeep to colors.muted
  }

  Surface(
    modifier = modifier,
    shape = CircleShape,
    color = bg,
    shadowElevation = 0.dp,
    tonalElevation = 0.dp,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Canvas(modifier = Modifier.size(6.dp)) {
        drawCircle(color = dot)
      }
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = colors.ink,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun ListRow(
  title: String,
  time: String,
  meta: String,
  statusLabel: String,
  statusTone: StatusTone,
  isDone: Boolean,
  onToggleDone: () -> Unit,
  modifier: Modifier = Modifier,
  reduceMotion: Boolean = false,
  testTag: String? = null,
) {
  val colors = UniTheme.colors
  val tickProgress by animateFloatAsState(
    targetValue = if (isDone) 1f else 0f,
    animationSpec = if (reduceMotion) tween(0) else tween(durationMillis = 260, easing = FastOutSlowInEasing),
    label = "tickProgress",
  )
  val circleFill by animateColorAsState(
    targetValue = if (isDone) colors.mint else colors.peachDeep,
    animationSpec = if (reduceMotion) tween(0) else tween(durationMillis = 220),
    label = "tickCircleFill",
  )

  val rowModifier = if (testTag != null) modifier.testTag(testTag) else modifier

  Row(
    modifier = rowModifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .clickable(
        role = Role.Checkbox,
        onClick = onToggleDone,
      )
      .padding(vertical = 8.dp, horizontal = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // 40dp circular icon / animated tick target (wrapped in 48dp minimum touch area)
    Box(
      modifier = Modifier
        .size(48.dp)
        .semantics {
          contentDescription = if (isDone) "Mark $title incomplete" else "Mark $title done"
        },
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(circleFill),
        contentAlignment = Alignment.Center,
      ) {
        if (tickProgress > 0.01f) {
          AnimatedDrawTick(
            progress = tickProgress,
            color = colors.ink,
            modifier = Modifier.size(18.dp),
          )
        } else {
          UniThinIcon(
            type = UniIconType.Tasks,
            tint = colors.ink,
            size = 18.dp,
          )
        }
      }
    }

    Spacer(modifier = Modifier.width(8.dp))

    Column(modifier = Modifier.weight(1f)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall.copy(
            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
          ),
          color = if (isDone) colors.muted else colors.ink,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f, fill = false),
        )
        Text(
          text = time,
          style = MaterialTheme.typography.labelSmall,
          color = colors.muted,
          maxLines = 1,
        )
      }
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = meta,
        style = MaterialTheme.typography.bodySmall,
        color = colors.muted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Spacer(modifier = Modifier.width(10.dp))

    StatusPill(label = statusLabel, tone = statusTone)
  }
}

@Composable
private fun AnimatedDrawTick(
  progress: Float,
  color: Color,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val strokeW = 1.6.dp.toPx()

    val start = Offset(w * 0.20f, h * 0.52f)
    val mid = Offset(w * 0.42f, h * 0.74f)
    val end = Offset(w * 0.80f, h * 0.28f)

    val firstSegment = (progress / 0.4f).coerceIn(0f, 1f)
    if (firstSegment > 0f) {
      val currentMid = Offset(
        x = start.x + (mid.x - start.x) * firstSegment,
        y = start.y + (mid.y - start.y) * firstSegment,
      )
      drawLine(
        color = color,
        start = start,
        end = currentMid,
        strokeWidth = strokeW,
        cap = StrokeCap.Round,
      )
    }

    val secondSegment = ((progress - 0.4f) / 0.6f).coerceIn(0f, 1f)
    if (secondSegment > 0f) {
      val currentEnd = Offset(
        x = mid.x + (end.x - mid.x) * secondSegment,
        y = mid.y + (end.y - mid.y) * secondSegment,
      )
      drawLine(
        color = color,
        start = mid,
        end = currentEnd,
        strokeWidth = strokeW,
        cap = StrokeCap.Round,
      )
    }
  }
}
