package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp

object UniDimens {
  val ScreenPadding = 16.dp
  val ItemGap = 12.dp
  val SectionGap = 20.dp
  val SheetRadius = 28.dp
  val CardRadius = 20.dp
}

val UniShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

private val LightColorScheme =
  lightColorScheme(
    primary = InkLight,
    onPrimary = SurfaceLight,
    secondary = PeriwinkleLight,
    onSecondary = InkLight,
    tertiary = MintLight,
    onTertiary = InkLight,
    background = CanvasLight,
    onBackground = InkLight,
    surface = SurfaceLight,
    onSurface = InkLight,
    surfaceVariant = PeachDeepLight,
    onSurfaceVariant = MutedLight,
  )

private val DarkColorScheme =
  darkColorScheme(
    primary = InkDark,
    onPrimary = CanvasDark,
    secondary = PeriwinkleDark,
    onSecondary = InkDark,
    tertiary = MintDark,
    onTertiary = InkDark,
    background = CanvasDark,
    onBackground = InkDark,
    surface = SurfaceDark,
    onSurface = InkDark,
    surfaceVariant = PeachDeepDark,
    onSurfaceVariant = MutedDark,
  )

object UniTheme {
  val colors: UniColors
    @Composable @ReadOnlyComposable get() = LocalUniColors.current
}

@Composable
fun UniPlannerTheme(
  darkTheme: Boolean = false,
  content: @Composable () -> Unit,
) {
  val uniColors = if (darkTheme) DarkUniColors else LightUniColors
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  CompositionLocalProvider(LocalUniColors provides uniColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = UniTypography,
      shapes = UniShapes,
      content = content,
    )
  }
}
