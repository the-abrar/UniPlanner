package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light Palette
val CanvasLight = Color(0xFFEEEDF0)
val PeachLight = Color(0xFFF4E7DF)
val PeachDeepLight = Color(0xFFEDDDD3)
val SurfaceLight = Color(0xFFFFFFFF)
val PeriwinkleLight = Color(0xFFBFC9F8)
val MustardLight = Color(0xFFDEC974)
val MintLight = Color(0xFFCBE3DD)
val PinkLight = Color(0xFFF5DCDF)
val ButterLight = Color(0xFFF5EBC4)
val InkLight = Color(0xFF111111)
val MutedLight = Color(0xFF66615F)

// Semantic status dot colors (Light)
val DoneDotLight = Color(0xFF2E7D5B)
val OverdueDotLight = Color(0xFFC94A5A)
val DueSoonDotLight = Color(0xFFB38B1D)

// Dark Palette (dark neutral surfaces + muted pastels)
val CanvasDark = Color(0xFF141417)
val PeachDark = Color(0xFF241E1B)
val PeachDeepDark = Color(0xFF332924)
val SurfaceDark = Color(0xFF1E1E22)
val PeriwinkleDark = Color(0xFF3A4266)
val MustardDark = Color(0xFF544B27)
val MintDark = Color(0xFF28473F)
val PinkDark = Color(0xFF543035)
val ButterDark = Color(0xFF4F4526)
val InkDark = Color(0xFFF4F3F6)
val MutedDark = Color(0xFFA6A09E)

// Semantic status dot colors (Dark)
val DoneDotDark = Color(0xFF6CD3A6)
val OverdueDotDark = Color(0xFFF28B99)
val DueSoonDotDark = Color(0xFFE6C865)

@Immutable
data class UniColors(
  val canvas: Color,
  val peach: Color,
  val peachDeep: Color,
  val surface: Color,
  val periwinkle: Color,
  val mustard: Color,
  val mint: Color,
  val pink: Color,
  val butter: Color,
  val ink: Color,
  val muted: Color,
  val navIndicator: Color,
  val navActiveIcon: Color,
  val chipOnHero: Color,
  val circleButtonOnCard: Color,
  val doneDot: Color,
  val overdueDot: Color,
  val dueSoonDot: Color,
  val isDark: Boolean,
)

val LightUniColors =
  UniColors(
    canvas = CanvasLight,
    peach = PeachLight,
    peachDeep = PeachDeepLight,
    surface = SurfaceLight,
    periwinkle = PeriwinkleLight,
    mustard = MustardLight,
    mint = MintLight,
    pink = PinkLight,
    butter = ButterLight,
    ink = InkLight,
    muted = MutedLight,
    navIndicator = InkLight,
    navActiveIcon = SurfaceLight,
    chipOnHero = SurfaceLight.copy(alpha = 0.78f),
    circleButtonOnCard = SurfaceLight.copy(alpha = 0.72f),
    doneDot = DoneDotLight,
    overdueDot = OverdueDotLight,
    dueSoonDot = DueSoonDotLight,
    isDark = false,
  )

val DarkUniColors =
  UniColors(
    canvas = CanvasDark,
    peach = PeachDark,
    peachDeep = PeachDeepDark,
    surface = SurfaceDark,
    periwinkle = PeriwinkleDark,
    mustard = MustardDark,
    mint = MintDark,
    pink = PinkDark,
    butter = ButterDark,
    ink = InkDark,
    muted = MutedDark,
    navIndicator = InkDark,
    navActiveIcon = CanvasDark,
    chipOnHero = SurfaceDark.copy(alpha = 0.80f),
    circleButtonOnCard = SurfaceDark.copy(alpha = 0.65f),
    doneDot = DoneDotDark,
    overdueDot = OverdueDotDark,
    dueSoonDot = DueSoonDotDark,
    isDark = true,
  )

val LocalUniColors = staticCompositionLocalOf { LightUniColors }
