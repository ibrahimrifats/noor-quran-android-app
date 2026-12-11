package com.noor.quran.core.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Adaptive onboarding tokens ported 1:1 from iOS `OnboardingTheme.swift`.
 * Light values match the store-screenshot design; dark values keep the same
 * roles at >= 4.5:1 contrast.
 */
@Immutable
data class OnboardingColors(
    val background: Color,
    val ink: Color,
    val secondary: Color,
    val noteText: Color,
    val surface: Color,
    val hairline: Color,
    val ring: Color,
    val track: Color,
    val accent: Color,
    val selectedBorder: Color,
    val selectedFill: Color,
    val primary: Color,
    val onPrimary: Color,
    val signInFill: Color,
    val onSignInFill: Color,
    val pastelCardStart: Color,
    val pastelCardMid: Color,
    val pastelCardEnd: Color,
) {
    /** Soft mint-to-sky card behind the notification and sync illustrations. */
    val pastelCard: Brush
        get() = Brush.linearGradient(listOf(pastelCardStart, pastelCardMid, pastelCardEnd))
}

val LightOnboardingColors = OnboardingColors(
    background = Color(0xFFFFFFFF),
    ink = Color(0xFF0B1F2A),
    secondary = Color(0xFF52646C),
    noteText = Color(0xFF3D4F57),
    surface = Color(0xFFF4F7F8),
    hairline = Color(0xFFE3E8EB),
    ring = Color(0xFFC4CED3),
    track = Color(0xFFE6ECEE),
    accent = Color(0xFF087F78),
    selectedBorder = Color(0xFF0FA89D),
    selectedFill = Color(0xFFEEFAF8),
    primary = Color(0xFF04293A),
    onPrimary = Color(0xFFFFFFFF),
    signInFill = Color(0xFF000000),
    onSignInFill = Color(0xFFFFFFFF),
    pastelCardStart = Color(0xFFD9FCEB),
    pastelCardMid = Color(0xFFCFF6F3),
    pastelCardEnd = Color(0xFFD6EEFF),
)

val DarkOnboardingColors = OnboardingColors(
    background = Color(0xFF0A1114),
    ink = Color(0xFFF1F5F6),
    secondary = Color(0xFFA3B3BA),
    noteText = Color(0xFFB9C6CC),
    surface = Color(0xFF172126),
    hairline = Color(0xFF27333A),
    ring = Color(0xFF56656C),
    track = Color(0xFF24313A),
    accent = Color(0xFF5FE0CF),
    selectedBorder = Color(0xFF2FD1C2),
    selectedFill = Color(0xFF0E2C29),
    primary = Color(0xFFE6F4F1),
    onPrimary = Color(0xFF04293A),
    signInFill = Color(0xFFFFFFFF),
    onSignInFill = Color(0xFF000000),
    pastelCardStart = Color(0xFF0F2A22),
    pastelCardMid = Color(0xFF0E2A2A),
    pastelCardEnd = Color(0xFF0F2233),
)

val LocalOnboardingColors = staticCompositionLocalOf { LightOnboardingColors }

object OnboardingTheme {
    val colors: OnboardingColors
        @Composable
        @ReadOnlyComposable
        get() = LocalOnboardingColors.current

    /** Brand gradient: #25FA9B -> #12E8D0 -> #24B3FE. */
    val brandColors: List<Color> = listOf(
        Color(0xFF25FA9B),
        Color(0xFF12E8D0),
        Color(0xFF24B3FE),
    )

    val brandGradient: Brush = Brush.linearGradient(brandColors)
}
