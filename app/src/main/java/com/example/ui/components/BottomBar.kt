package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.UniDimens
import com.example.ui.theme.UniTheme

enum class UniNavTab(
  val icon: UniIconType,
  val label: String,
  val tag: String,
) {
  Today(UniIconType.Today, "Today", "nav_today"),
  Deadlines(UniIconType.Deadlines, "Deadlines", "nav_deadlines"),
  StudyAi(UniIconType.Spark, "Study AI", "nav_study_ai"),
  Focus(UniIconType.Focus, "Focus", "nav_focus"),
  Subjects(UniIconType.Subjects, "Subjects", "nav_subjects"),
}

@Composable
fun UniBottomBar(
  selectedTab: UniNavTab,
  onSelectTab: (UniNavTab) -> Unit,
  modifier: Modifier = Modifier,
  reduceMotion: Boolean = false,
) {
  val colors = UniTheme.colors
  val tabs = UniNavTab.entries
  val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

  Box(
    modifier = modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .padding(horizontal = UniDimens.ScreenPadding, vertical = 12.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 520.dp)
        .height(68.dp),
      shape = RoundedCornerShape(30.dp),
      color = colors.surface,
      shadowElevation = 2.dp,
      tonalElevation = 0.dp,
    ) {
      BoxWithConstraints(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart,
      ) {
        val slotWidth = maxWidth / tabs.size
        val indicatorSize = 52.dp
        val targetOffset = (slotWidth * selectedIndex) + ((slotWidth - indicatorSize) / 2f)

        val animatedOffset by animateDpAsState(
          targetValue = targetOffset,
          animationSpec = if (reduceMotion) {
            snap()
          } else {
            spring(
              dampingRatio = Spring.DampingRatioNoBouncy,
              stiffness = Spring.StiffnessMedium,
            )
          },
          label = "navIndicatorOffset",
        )

        // Sliding 52dp black rounded square indicator
        Box(
          modifier = Modifier
            .offset(x = animatedOffset)
            .size(indicatorSize)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.navIndicator)
        )

        Row(
          modifier = Modifier.fillMaxSize(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          tabs.forEach { tab ->
            val isSelected = tab == selectedTab
            val iconTint by animateColorAsState(
              targetValue = if (isSelected) colors.navActiveIcon else colors.muted,
              label = "navIconTint_${tab.name}",
            )
            val interactionSource = remember { MutableInteractionSource() }

            Box(
              modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag(tab.tag)
                .clickable(
                  interactionSource = interactionSource,
                  indication = null,
                  role = Role.Tab,
                  onClick = { onSelectTab(tab) },
                )
                .semantics {
                  contentDescription = tab.label
                  selected = isSelected
                },
              contentAlignment = Alignment.Center,
            ) {
              UniThinIcon(
                type = tab.icon,
                tint = iconTint,
                size = 22.dp,
              )
            }
          }
        }
      }
    }
  }
}
