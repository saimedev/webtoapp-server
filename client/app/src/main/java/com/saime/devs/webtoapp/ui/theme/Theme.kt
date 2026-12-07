package com.saime.devs.webtoapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saime.devs.webtoapp.R

/*
 * Web2App v3 design system, "Royal Violet" theme (th-1 tokens of the prototype):
 * --bg #FFFFFF  --ink #1E1240  --text2 #5D5578  --soft #EFEBFF  --line #E4DEF7  --off #CBC2EA
 * --accent #7C4DFF  --accent-light #B49BFF  --accent-soft #F1ECFF  --gray #F4F4F7  --mute #B7A9EC  --deep #0F0826
 * Font: Plus Jakarta Sans (SIL OFL 1.1), weights 400–800.
 */

val Accent = Color(0xFF7C4DFF)
val AccentPressed = Color(0xFF6A3BEF)
val AccentLight = Color(0xFFB49BFF)
val InkFixed = Color(0xFF1E1240)

// Kept for existing call sites.
val Violet = Accent
val VioletLight = AccentLight
val Cyan = AccentLight
val Success = Color(0xFF157A47)
val SuccessSoft = Color(0xFFE7F8EF)
val Danger = Color(0xFFC8372D)
val DangerSoft = Color(0xFFFDECEA)
val Warn = Color(0xFFE58A00)
val WarnSoft = Color(0xFFFFF6E5)
val Star = Color(0xFFF4B400)

/** v4 Brand "Go Pro" gold. */
val Gold = Color(0xFFF9C440)
val GoldLight = Color(0xFFFFE08A)
val GoldDeep = Color(0xFFF0A12B)
val OnGold = Color(0xFF3A2400)
val GoldSoft = Color(0xFFFFF6DC)

/** Quick-create / icon tile palette from the prototype. */
object Tile {
    val Orange = Color(0xFFF26B3A); val OrangeSoft = Color(0xFFFFF1EC)
    val Green = Color(0xFF0E9F8E); val GreenSoft = Color(0xFFE8F7F4)
    val Amber = Color(0xFFE58A00); val AmberSoft = Color(0xFFFFF6E5)
    val Blue = Color(0xFF2563EB); val BlueSoft = Color(0xFFEAF1FF)
    val Pink = Color(0xFFDB2777); val PinkSoft = Color(0xFFFDEBF4)
    val Purple = Color(0xFF7C4DFF); val PurpleSoft = Color(0xFFF1ECFF)
    val Slate = Color(0xFF5F6272)
}

@Immutable
data class W2AColors(
    val bg: Color,
    val ink: Color,
    val text2: Color,
    val soft: Color,
    val line: Color,
    val off: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val gray: Color,
    val mute: Color,
    val divider: Color,
    val navLine: Color,
    val dark: Boolean,
)

private val LightTokens = W2AColors(
    bg = Color(0xFFFFFFFF), ink = InkFixed, text2 = Color(0xFF5D5578), soft = Color(0xFFEFEBFF),
    line = Color(0xFFE4DEF7), off = Color(0xFFCBC2EA), accent = Accent, onAccent = Color.White,
    accentSoft = Color(0xFFF1ECFF), gray = Color(0xFFF4F4F7), mute = Color(0xFFB7A9EC),
    divider = Color(0xFFE9E9EE), navLine = Color(0xFFE2E2E8), dark = false,
)

// Dark variant built from the same family (deep #0F0826) for users who pick Dark.
private val DarkTokens = W2AColors(
    bg = Color(0xFF0F0826), ink = Color(0xFFF3F0FF), text2 = Color(0xFFB7A9EC), soft = Color(0xFF2A1F52),
    line = Color(0xFF34295F), off = Color(0xFF4A3E78), accent = Accent, onAccent = Color.White,
    accentSoft = Color(0xFF261A55), gray = Color(0xFF1A1236), mute = Color(0xFF8E80C7),
    divider = Color(0xFF2A2150), navLine = Color(0xFF2A2150), dark = true,
)

val LocalW2A = staticCompositionLocalOf { LightTokens }

object W2A {
    val c: W2AColors @Composable @ReadOnlyComposable get() = LocalW2A.current
}

// Theme-dependent colours used across the screens.
val Bg: Color @Composable @ReadOnlyComposable get() = LocalW2A.current.bg
val Surface1: Color @Composable @ReadOnlyComposable get() = LocalW2A.current.gray
val Surface2: Color @Composable @ReadOnlyComposable get() = LocalW2A.current.line
val Outline: Color @Composable @ReadOnlyComposable get() = LocalW2A.current.line
val TextMain: Color @Composable @ReadOnlyComposable get() = LocalW2A.current.ink
val TextDim: Color @Composable @ReadOnlyComposable get() = LocalW2A.current.text2
val Ink: Color @Composable @ReadOnlyComposable get() = LocalW2A.current.ink
val Gray: Color @Composable @ReadOnlyComposable get() = LocalW2A.current.gray
val AccentSoft: Color @Composable @ReadOnlyComposable get() = LocalW2A.current.accentSoft
val Soft: Color @Composable @ReadOnlyComposable get() = LocalW2A.current.soft
val Line: Color @Composable @ReadOnlyComposable get() = LocalW2A.current.line
val Off: Color @Composable @ReadOnlyComposable get() = LocalW2A.current.off
val Divider: Color @Composable @ReadOnlyComposable get() = LocalW2A.current.divider

val Jakarta = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold),
)

private fun scheme(t: W2AColors) = if (t.dark) darkColorScheme(
    primary = t.accent, onPrimary = t.onAccent, primaryContainer = t.accentSoft, onPrimaryContainer = t.ink,
    secondary = t.ink, onSecondary = t.bg, secondaryContainer = t.soft, onSecondaryContainer = t.ink,
    tertiary = AccentLight, background = t.bg, onBackground = t.ink, surface = t.bg, onSurface = t.ink,
    surfaceVariant = t.gray, onSurfaceVariant = t.text2, surfaceContainerLowest = t.bg, surfaceContainerLow = t.gray,
    surfaceContainer = t.gray, surfaceContainerHigh = t.gray, surfaceContainerHighest = t.soft,
    inverseSurface = t.ink, inverseOnSurface = t.bg, outline = t.line, outlineVariant = t.divider,
    error = Color(0xFFFF8A80), onError = Color.Black, errorContainer = Color(0xFF4A1512),
) else lightColorScheme(
    primary = t.accent, onPrimary = t.onAccent, primaryContainer = t.accentSoft, onPrimaryContainer = t.ink,
    secondary = t.ink, onSecondary = Color.White, secondaryContainer = t.soft, onSecondaryContainer = t.ink,
    tertiary = AccentLight, background = t.bg, onBackground = t.ink, surface = t.bg, onSurface = t.ink,
    surfaceVariant = t.gray, onSurfaceVariant = t.text2, surfaceContainerLowest = Color.White, surfaceContainerLow = t.gray,
    surfaceContainer = t.gray, surfaceContainerHigh = Color.White, surfaceContainerHighest = t.soft,
    inverseSurface = t.ink, inverseOnSurface = Color.White, outline = t.line, outlineVariant = t.divider,
    error = Danger, onError = Color.White, errorContainer = DangerSoft,
)

private fun ts(size: Int, line: Int, w: FontWeight, ls: Double = 0.0) =
    TextStyle(fontFamily = Jakarta, fontSize = size.sp, lineHeight = line.sp, fontWeight = w, letterSpacing = ls.sp)

private val Type = Typography(
    displaySmall = ts(32, 40, FontWeight.ExtraBold, -1.0),
    headlineLarge = ts(28, 32, FontWeight.ExtraBold),
    headlineMedium = ts(22, 32, FontWeight.ExtraBold, -0.3),
    headlineSmall = ts(20, 24, FontWeight.ExtraBold),
    titleLarge = ts(18, 24, FontWeight.ExtraBold),
    titleMedium = ts(16, 24, FontWeight.ExtraBold),
    titleSmall = ts(15, 24, FontWeight.ExtraBold),
    bodyLarge = ts(16, 24, FontWeight.Normal),
    bodyMedium = ts(14, 20, FontWeight.Normal),
    bodySmall = ts(12, 16, FontWeight.Normal),
    labelLarge = ts(14, 20, FontWeight.ExtraBold),
    labelMedium = ts(12, 16, FontWeight.Bold),
    labelSmall = ts(11, 16, FontWeight.ExtraBold),
)

private val W2AShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun isDarkMode(mode: String): Boolean = when (mode) {
    "dark" -> true
    "system" -> isSystemInDarkTheme()
    else -> false
}

@Composable
fun WebToAppTheme(mode: String = "light", content: @Composable () -> Unit) {
    val tokens = if (isDarkMode(mode)) DarkTokens else LightTokens
    CompositionLocalProvider(LocalW2A provides tokens) {
        MaterialTheme(colorScheme = scheme(tokens), typography = Type, shapes = W2AShapes, content = content)
    }
}
