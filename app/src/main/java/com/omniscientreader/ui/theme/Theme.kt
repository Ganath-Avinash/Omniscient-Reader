package com.omniscientreader.ui.theme

import android.app.Activity
import android.graphics.drawable.ColorDrawable
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp

enum class ThemeMode { LIGHT, DARK, HIGH_CONTRAST }

/**
 * The accent colour the reader picks. [fill] is the bright colour (buttons, bars, rings; dark text sits on it).
 * The three text colours are the same hue darkened or lightened until they read at 4.5:1 (7:1 in high contrast)
 * on that theme's paper and panels. ContrastTest checks every combination.
 */
enum class Accent(val label: String, val fill: Color, val textLight: Color, val textDark: Color, val textHigh: Color) {
    ORANGE("Orange", Color(0xFFFF5A36), Color(0xFFDE2800), Color(0xFFFF5A36), Color(0xFFAB1F00)),
    BLUE("Blue", Color(0xFF5B8DFF), Color(0xFF2366FF), Color(0xFF5B8DFF), Color(0xFF0044E0)),
    GREEN("Green", Color(0xFF2EC27E), Color(0xFF1E8053), Color(0xFF2EC27E), Color(0xFF186340)),
    PURPLE("Purple", Color(0xFFA78BFA), Color(0xFF7A50F7), Color(0xFFA78BFA), Color(0xFF551FF5)),
    PINK("Pink", Color(0xFFFF6FAE), Color(0xFFDF0062), Color(0xFFFF6FAE), Color(0xFFAC004B)),
    GOLD("Gold", Color(0xFFFFC23D), Color(0xFF996900), Color(0xFFFFC23D), Color(0xFF755000)),
}

/** Text sizes offered in settings. Kept small on purpose: larger sizes break layouts. */
object TextSizes {
    val levels = listOf(1.0f, 1.15f, 1.3f)
    val labels = listOf("Default", "Large", "Largest")
    fun snap(v: Float): Float = levels.minByOrNull { kotlin.math.abs(it - v) } ?: 1f
}

/** One full palette. Colour pairs below are checked by ContrastTest (WCAG AA, 4.5:1). */
@Immutable
data class InkColors(
    val paper: Color,       // screen background
    val panel: Color,       // cards, bubbles, chips
    val ink: Color,         // text and outlines
    val shadow: Color,      // hard offset shadow
    val halftone: Color,    // background dots (transparent in high contrast)
    val accentText: Color,  // the accent, adjusted so it can be used as text
    val isDark: Boolean,
    val accent: Color = Color(0xFFFF5A36),   // bright accent for fills; set from the reader's choice
    val faint: Color = Color(0x1F1A1A1A),    // empty tracks and bars
    val strokeBoost: Dp = 0.dp,              // extra outline thickness (high contrast)
)

val LightInk = InkColors(
    paper = Color(0xFFFFFBF6), panel = Color(0xFFFFFFFF), ink = Color(0xFF1A1A1A),
    shadow = Color(0xFF1A1A1A), halftone = Color(0x99E9E6E0), accentText = Color(0xFFDE2800), isDark = false,
    faint = Color(0x1F1A1A1A),
)
val DarkInk = InkColors(
    paper = Color(0xFF14110F), panel = Color(0xFF221E1B), ink = Color(0xFFF5EFE8),
    shadow = Color(0xFF000000), halftone = Color(0xFF2A2523), accentText = Color(0xFFFF5A36), isDark = true,
    faint = Color(0x33F5EFE8),
)
val HighContrastInk = InkColors(
    paper = Color(0xFFFFFFFF), panel = Color(0xFFFFFFFF), ink = Color(0xFF000000),
    shadow = Color(0xFF000000), halftone = Color.Transparent, accentText = Color(0xFFAB1F00), isDark = false,
    faint = Color(0x59000000), strokeBoost = 1.5.dp,
)

/** The palette for a theme with the reader's accent applied. */
fun inkFor(mode: ThemeMode, accent: Accent): InkColors = when (mode) {
    ThemeMode.LIGHT -> LightInk.copy(accent = accent.fill, accentText = accent.textLight)
    ThemeMode.DARK -> DarkInk.copy(accent = accent.fill, accentText = accent.textDark)
    ThemeMode.HIGH_CONTRAST -> HighContrastInk.copy(accent = accent.fill, accentText = accent.textHigh)
}

val LocalInkColors = staticCompositionLocalOf { LightInk }

/**
 * Brand constants never change with the theme (they are artwork). Themed colours are
 * composable getters, so they can only be read while composing; capture them in a val
 * before using them inside draw lambdas.
 */
object Ink {
    val Orange = Color(0xFFFF5A36)   // brand orange for artwork only; UI uses Accent
    val Highlight = Color(0xFFFBD38D)
    val Gold = Color(0xFFFFD66B)
    val Outline = Color(0xFF1A1A1A)   // character art outlines, always dark

    val Paper: Color @Composable @ReadOnlyComposable get() = LocalInkColors.current.paper
    val Panel: Color @Composable @ReadOnlyComposable get() = LocalInkColors.current.panel
    val Black: Color @Composable @ReadOnlyComposable get() = LocalInkColors.current.ink   // text and borders
    val Shadow: Color @Composable @ReadOnlyComposable get() = LocalInkColors.current.shadow
    val Halftone: Color @Composable @ReadOnlyComposable get() = LocalInkColors.current.halftone
    val AccentText: Color @Composable @ReadOnlyComposable get() = LocalInkColors.current.accentText
    val Accent: Color @Composable @ReadOnlyComposable get() = LocalInkColors.current.accent
    val Faint: Color @Composable @ReadOnlyComposable get() = LocalInkColors.current.faint
    val StrokeBoost: Dp @Composable @ReadOnlyComposable get() = LocalInkColors.current.strokeBoost
}

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = 40.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 22.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 18.sp, lineHeight = 26.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 16.sp),
)

object AppText {
    val bubble = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 20.sp, lineHeight = 28.sp)
}

@Composable
fun AppTheme(
    mode: ThemeMode = ThemeMode.LIGHT,
    accent: Accent = Accent.ORANGE,
    textScale: Float = 1f,
    reducedMotion: Boolean = false,
    manageWindow: Boolean = true,      // false for the translucent Look up popup, which must keep its see-through window
    content: @Composable () -> Unit,
) {
    val colors = inkFor(mode, accent)
    val scheme = if (colors.isDark) {
        darkColorScheme(primary = colors.accent, onPrimary = Color(0xFF1A1A1A), background = colors.paper,
            onBackground = colors.ink, surface = colors.panel, onSurface = colors.ink)
    } else {
        lightColorScheme(primary = colors.accent, onPrimary = Color(0xFF1A1A1A), background = colors.paper,
            onBackground = colors.ink, surface = colors.panel, onSurface = colors.ink)
    }
    val context = LocalContext.current
    val systemReduced = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val base = LocalDensity.current
    val density = remember(base, textScale) { Density(base.density, base.fontScale * textScale) }
    val motion = remember(reducedMotion, systemReduced) { MotionPolicy(reducedMotion || systemReduced) }

    // Make the phone's window and status bar follow the in-app theme (dark theme on a light phone, and the reverse).
    val view = LocalView.current
    if (manageWindow && !view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.setBackgroundDrawable(ColorDrawable(colors.paper.toArgb()))
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !colors.isDark
            controller.isAppearanceLightNavigationBars = !colors.isDark
        }
    }

    CompositionLocalProvider(
        LocalInkColors provides colors,
        LocalMotionPolicy provides motion,
        LocalDensity provides density,
    ) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, content = content)
    }
}
