package com.noor.quran.core.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Brand colours retained for compatibility with early callers.
val NoorGreen = Color(0xFF1FE59A)
val NoorBlue = Color(0xFF22B4FF)

/**
 * Named spacing tokens for consistent layout rhythm across screens
 * (see .agents/skills/android-compose/SKILL.md).
 */
object Spacing {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
}

/**
 * Adaptive light/dark design tokens ported 1:1 from iOS `NoorTheme.swift`
 * and the web app's `apps/web/src/app/globals.css` (>= 4.5:1 contrast).
 */
@Immutable
data class NoorColors(
    // Core Adaptive Surfaces
    val groupedBackground: Color,
    val cardBackground: Color,
    val surfaceSecondary: Color,
    val line: Color,
    val heroTint: Color,
    // Text & Brand Accents
    val text: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val subtleTint: Color,
    val gold: Color,
    // Semantic Status
    val ok: Color,
    val bad: Color,
    val warn: Color,
    // Pastel Card Palette (hero / Ramadan / feature cards)
    val pastelBase: Color,
    val pastelA: Color,
    val pastelB: Color,
    val pastelC: Color,
    val pastelD: Color,
    // Legacy Aliases
    val green: Color,
    val blue: Color,
) {
    /** Calm solid emerald matching web/iOS `--accent`. */
    val brandGradient: Brush
        get() = Brush.linearGradient(listOf(accent, accent))

    /** Subtle pastel wash (`--pastel-base` + `--pastel-a` + `--pastel-b`). */
    val pastelWash: Brush
        get() = Brush.linearGradient(
            listOf(
                pastelBase,
                pastelA.copy(alpha = 0.35f),
                pastelB.copy(alpha = 0.28f),
            ),
        )
}

val LightNoorColors = NoorColors(
    groupedBackground = Color(0xFFF2F2F7),
    cardBackground = Color(0xFFFFFFFF),
    surfaceSecondary = Color(0xFFE5E5EA),
    line = Color(0xFFD8D8DC),
    heroTint = Color(0xFFE6EDEB),
    text = Color(0xFF1D1D1F),
    muted = Color(0xFF5C5C61),
    accent = Color(0xFF00704E),
    onAccent = Color(0xFFFFFFFF),
    subtleTint = Color(0xFFE0F2EB),
    gold = Color(0xFF7A5C0B),
    ok = Color(0xFF00704E),
    bad = Color(0xFFB3261E),
    warn = Color(0xFF8A5200),
    pastelBase = Color(0xFFEEF5F2),
    pastelA = Color(0xFFA6EBCD),
    pastelB = Color(0xFFB4DAFA),
    pastelC = Color(0xFFFBD2AC),
    pastelD = Color(0xFFDCD0F8),
    green = Color(0xFF2F9A74),
    blue = Color(0xFF00704E),
)

val DarkNoorColors = NoorColors(
    groupedBackground = Color(0xFF000000),
    cardBackground = Color(0xFF1C1C1E),
    surfaceSecondary = Color(0xFF2C2C2E),
    line = Color(0xFF38383A),
    heroTint = Color(0xFF000000),
    text = Color(0xFFF5F5F7),
    muted = Color(0xFFA1A1A6),
    accent = Color(0xFF4CD7A6),
    onAccent = Color(0xFF00261A),
    subtleTint = Color(0xFF12312A),
    gold = Color(0xFFE7CB86),
    ok = Color(0xFF4CD7A6),
    bad = Color(0xFFFF7A72),
    warn = Color(0xFFFFB340),
    pastelBase = Color(0xFF0F1C19),
    pastelA = Color(0xFF12443A),
    pastelB = Color(0xFF132F45),
    pastelC = Color(0xFF3A2A1C),
    pastelD = Color(0xFF2A2342),
    green = Color(0xFF4CD7A6),
    blue = Color(0xFF3AA982),
)

private val LightColorScheme = lightColorScheme(
    primary = LightNoorColors.accent,
    onPrimary = LightNoorColors.onAccent,
    primaryContainer = LightNoorColors.subtleTint,
    onPrimaryContainer = LightNoorColors.accent,
    secondary = LightNoorColors.gold,
    onSecondary = Color(0xFFFFFFFF),
    background = LightNoorColors.groupedBackground,
    onBackground = LightNoorColors.text,
    surface = LightNoorColors.cardBackground,
    onSurface = LightNoorColors.text,
    surfaceVariant = LightNoorColors.surfaceSecondary,
    onSurfaceVariant = LightNoorColors.muted,
    outline = LightNoorColors.line,
    outlineVariant = LightNoorColors.line,
    error = LightNoorColors.bad,
    onError = Color(0xFFFFFFFF),
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkNoorColors.accent,
    onPrimary = DarkNoorColors.onAccent,
    primaryContainer = DarkNoorColors.subtleTint,
    onPrimaryContainer = DarkNoorColors.accent,
    secondary = DarkNoorColors.gold,
    onSecondary = Color(0xFF000000),
    background = DarkNoorColors.groupedBackground,
    onBackground = DarkNoorColors.text,
    surface = DarkNoorColors.cardBackground,
    onSurface = DarkNoorColors.text,
    surfaceVariant = DarkNoorColors.surfaceSecondary,
    onSurfaceVariant = DarkNoorColors.muted,
    outline = DarkNoorColors.line,
    outlineVariant = DarkNoorColors.line,
    error = DarkNoorColors.bad,
    onError = Color(0xFF000000),
)

val LocalNoorColors = staticCompositionLocalOf { LightNoorColors }

object NoorThemeTokens {
    val colors: NoorColors
        @Composable
        @ReadOnlyComposable
        get() = LocalNoorColors.current
}

@Composable
fun NoorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val noorColors = if (darkTheme) DarkNoorColors else LightNoorColors
    val onboardingColors = if (darkTheme) DarkOnboardingColors else LightOnboardingColors
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(
        LocalNoorColors provides noorColors,
        LocalOnboardingColors provides onboardingColors,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}
