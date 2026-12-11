package com.noor.quran.feature.onboarding

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noor.quran.core.design.OnboardingTheme
import com.noor.quran.feature.onboarding.steps.AboutStep
import com.noor.quran.feature.onboarding.steps.CountryStep
import com.noor.quran.feature.onboarding.steps.DailyGoalStep
import com.noor.quran.feature.onboarding.steps.DoneStep
import com.noor.quran.feature.onboarding.steps.GoalsStep
import com.noor.quran.feature.onboarding.steps.LanguageStep
import com.noor.quran.feature.onboarding.steps.LevelStep
import com.noor.quran.feature.onboarding.steps.MicStep
import com.noor.quran.feature.onboarding.steps.ModelStep
import com.noor.quran.feature.onboarding.steps.NotifyStep
import com.noor.quran.feature.onboarding.steps.ReadingStyleStep
import com.noor.quran.feature.onboarding.steps.SyncStep
import com.noor.quran.feature.onboarding.steps.WelcomeStep

/**
 * The onboarding flow: one screen at a time over the design's canvas and top
 * glow. The view model decides the order (and skips); this only shows the
 * current step and animates between steps.
 *
 * @param onFinished called once every answer is saved and the onboarding flag is set.
 * @param logo the app logo for Welcome and the notification preview (it lives in `:app`).
 */
@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    onFinished: (OnboardingExit) -> Unit,
    modifier: Modifier = Modifier,
    logo: Painter? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnFinished by rememberUpdatedState(onFinished)
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.onNotificationPermissionResult(granted)
    }
    // INVARIANTS #4: asked only here, after "Allow", on a step shown only when a reminder is on.
    val askNotifications: () -> Unit = {
        val needsPrompt = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsPrompt) {
            viewModel.notificationPromptShown()
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.onNotificationPermissionResult(true)
        }
    }
    // The system back gesture does what the on-screen back button does.
    BackHandler(enabled = state.canGoBack && !state.isSigningIn && !state.isAskingNotifications) { viewModel.goBack() }
    OnboardingContent(
        state = state,
        actions = viewModel,
        onAskNotifications = askNotifications,
        onFinish = { exit -> viewModel.finish(exit) { currentOnFinished(it) } },
        modifier = modifier,
        logo = logo,
    )
}

/** Stateless body of [OnboardingScreen], so previews can draw any step without a view model. */
@Composable
internal fun OnboardingContent(
    state: OnboardingUiState,
    actions: OnboardingActions,
    onAskNotifications: () -> Unit,
    onFinish: (OnboardingExit) -> Unit,
    modifier: Modifier = Modifier,
    logo: Painter? = null,
) {
    val colors = OnboardingTheme.colors
    Box(modifier.fillMaxSize().background(colors.background)) {
        Glow(strong = state.step == OnboardingStep.WELCOME || state.step == OnboardingStep.DONE)
        // A new UI language rebuilds every label in it.
        key(state.languageRevision) {
            AnimatedContent(
                targetState = state.step,
                transitionSpec = { stepTransition(state.movedForward) },
                modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
                label = "onboardingStep",
            ) { step ->
                StepBody(step, state, actions, onAskNotifications, onFinish, logo)
            }
        }
    }
}

@Composable
private fun StepBody(
    step: OnboardingStep,
    state: OnboardingUiState,
    actions: OnboardingActions,
    onAskNotifications: () -> Unit,
    onFinish: (OnboardingExit) -> Unit,
    logo: Painter?,
) {
    when (step) {
        OnboardingStep.WELCOME -> WelcomeStep(onStart = actions::goNext, logo = logo)
        OnboardingStep.LANGUAGE -> LanguageStep(state, actions)
        OnboardingStep.COUNTRY -> CountryStep(state, actions)
        OnboardingStep.ABOUT -> AboutStep(state, actions)
        OnboardingStep.GOALS -> GoalsStep(state, actions)
        OnboardingStep.LEVEL -> LevelStep(state, actions)
        OnboardingStep.STYLE -> ReadingStyleStep(state, actions)
        OnboardingStep.DAILY -> DailyGoalStep(state, actions)
        OnboardingStep.NOTIFY -> NotifyStep(state, actions, onAllow = onAskNotifications, logo = logo)
        OnboardingStep.MIC -> MicStep(actions)
        OnboardingStep.MODEL -> ModelStep(actions)
        OnboardingStep.SYNC -> SyncStep(state, actions)
        OnboardingStep.DONE -> DoneStep(state, onFinish)
    }
}

/**
 * iOS `.spring(response: 0.42, dampingFraction: 0.9)`: stiffness = (2π / response)² ≈ 224.
 * Forward slides in from the end edge, back from the start edge; `SlideDirection`
 * Start/End already mirror in right-to-left, as SwiftUI does.
 */
private fun androidx.compose.animation.AnimatedContentTransitionScope<OnboardingStep>.stepTransition(
    forward: Boolean,
): ContentTransform {
    val slide = spring(dampingRatio = 0.9f, stiffness = STEP_STIFFNESS, visibilityThreshold = IntOffset(1, 1))
    val fade = spring<Float>(dampingRatio = 0.9f, stiffness = STEP_STIFFNESS)
    val direction = if (forward) SlideDirection.Start else SlideDirection.End
    return (slideIntoContainer(direction, slide) + fadeIn(fade))
        .togetherWith(slideOutOfContainer(direction, slide) + fadeOut(fade))
}

private const val STEP_STIFFNESS = 224f

/** Welcome and All set get the large glow; question screens a small one, top end. */
@Composable
private fun Glow(strong: Boolean, modifier: Modifier = Modifier) {
    val brand = OnboardingTheme.brandColors
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier.fillMaxSize()) {
        val width = (if (strong) 670.dp else 360.dp).toPx()
        val height = (if (strong) 620.dp else 360.dp).toPx()
        val endX = size.width + 60.dp.toPx()
        val x = when {
            strong -> size.width / 2
            isRtl -> size.width - endX
            else -> endX
        }
        val center = Offset(x, (if (strong) 110.dp else 20.dp).toPx())
        val radius = (if (strong) 330.dp else 180.dp).toPx()
        val brush = Brush.radialGradient(
            colors = listOf(
                brand[0].copy(alpha = if (strong) 0.28f else 0.16f),
                brand[2].copy(alpha = if (strong) 0.08f else 0.06f),
                Color.Transparent,
            ),
            center = center,
            radius = radius,
        )
        drawOval(brush, topLeft = Offset(center.x - width / 2, center.y - height / 2), size = Size(width, height))
    }
}

@Preview
@Composable
private fun OnboardingWelcomePreview() {
    OnboardingContent(
        state = OnboardingPreviewData.state(OnboardingStep.WELCOME),
        actions = PreviewOnboardingActions,
        onAskNotifications = {},
        onFinish = {},
    )
}

@Preview
@Composable
private fun OnboardingDonePreview() {
    OnboardingContent(
        state = OnboardingPreviewData.state(OnboardingStep.DONE),
        actions = PreviewOnboardingActions,
        onAskNotifications = {},
        onFinish = {},
    )
}
