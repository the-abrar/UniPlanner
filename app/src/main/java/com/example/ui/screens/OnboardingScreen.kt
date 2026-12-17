package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.PeachCanvasBackground
import com.example.ui.components.pressScaleClick
import com.example.ui.theme.UniDimens
import com.example.ui.theme.UniTheme

data class OnboardingStep(
  val title: String,
  val subtitle: String,
  val badge: String,
)

@Composable
fun OnboardingScreen(
  onFinishOnboarding: () -> Unit,
  modifier: Modifier = Modifier,
  reduceMotion: Boolean = false,
) {
  val colors = UniTheme.colors
  var currentStep by remember { mutableIntStateOf(0) }

  val steps = remember {
    listOf(
      OnboardingStep(
        title = "Organize Your Academic Life",
        subtitle = "Keep all your university deadlines, courses, notes, and weak topics in one gorgeous, warm pastel planner.",
        badge = "Step 1 of 3",
      ),
      OnboardingStep(
        title = "Deep Focus & Study Stats",
        subtitle = "Boost concentration with built-in Pomodoro timers, subject tracking, and weekly focus duration charts.",
        badge = "Step 2 of 3",
      ),
      OnboardingStep(
        title = "OUSL Updates & LMS Calendar",
        subtitle = "Sync public announcements offline and import your Moodle calendar securely with encrypted iCal feeds.",
        badge = "Step 3 of 3",
      ),
    )
  }

  val step = steps[currentStep]

  PeachCanvasBackground {
    Box(
      modifier = modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(UniDimens.ScreenPadding),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("onboarding_card"),
        shape = RoundedCornerShape(UniDimens.SheetRadius),
        color = colors.surface,
        shadowElevation = 0.dp,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          // Badge
          Box(
            modifier = Modifier
              .clip(CircleShape)
              .background(colors.peachDeep)
              .padding(horizontal = 12.dp, vertical = 6.dp),
          ) {
            Text(
              text = step.badge,
              style = MaterialTheme.typography.labelSmall,
              color = colors.ink,
            )
          }

          Spacer(modifier = Modifier.height(24.dp))

          // App Logo from study.png
          Box(
            modifier = Modifier
              .size(130.dp)
              .clip(RoundedCornerShape(28.dp))
              .background(colors.periwinkle),
            contentAlignment = Alignment.Center,
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_study_logo),
              contentDescription = "Uni Planner Logo",
              modifier = Modifier
                .size(110.dp)
                .clip(RoundedCornerShape(20.dp)),
              contentScale = ContentScale.Fit,
            )
          }

          Spacer(modifier = Modifier.height(28.dp))

          Text(
            text = step.title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.ink,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(12.dp))

          Text(
            text = step.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(32.dp))

          // Step indicators
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            steps.indices.forEach { idx ->
              Box(
                modifier = Modifier
                  .size(if (idx == currentStep) 24.dp else 8.dp, 8.dp)
                  .clip(CircleShape)
                  .background(if (idx == currentStep) colors.navIndicator else colors.peachDeep)
              )
            }
          }

          Spacer(modifier = Modifier.height(24.dp))

          // Action button
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            if (currentStep > 0) {
              Box(
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 50.dp)
                  .minimumInteractiveComponentSize()
                  .clip(CircleShape)
                  .background(colors.peachDeep)
                  .pressScaleClick(
                    reduceMotion = reduceMotion,
                    onClick = { currentStep -= 1 },
                  )
                  .testTag("onboarding_back_button")
                  .padding(horizontal = 12.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "Back",
                  style = MaterialTheme.typography.labelLarge,
                  color = colors.ink,
                  textAlign = TextAlign.Center,
                )
              }
            }

            Box(
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 50.dp)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(colors.navIndicator)
                .pressScaleClick(
                  reduceMotion = reduceMotion,
                  onClick = {
                    if (currentStep < steps.lastIndex) {
                      currentStep += 1
                    } else {
                      onFinishOnboarding()
                    }
                  },
                )
                .testTag("onboarding_next_button")
                .padding(horizontal = 12.dp, vertical = 12.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = if (currentStep == steps.lastIndex) "Get Started" else "Continue",
                style = MaterialTheme.typography.labelLarge,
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
