package com.noor.quran.feature.onboarding.steps

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.ArrowCircleDown
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Laptop
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PhoneIphone
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.design.OnboardingTheme
import com.noor.quran.core.i18n.R
import com.noor.quran.feature.onboarding.Hairline
import com.noor.quran.feature.onboarding.OnboardingActions
import com.noor.quran.feature.onboarding.OnboardingIconTile
import com.noor.quran.feature.onboarding.OnboardingNote
import com.noor.quran.feature.onboarding.OnboardingOutlineButton
import com.noor.quran.feature.onboarding.OnboardingPreviewData
import com.noor.quran.feature.onboarding.OnboardingPrimaryButton
import com.noor.quran.feature.onboarding.OnboardingStep
import com.noor.quran.feature.onboarding.OnboardingStepScaffold
import com.noor.quran.feature.onboarding.OnboardingTextButton
import com.noor.quran.feature.onboarding.OnboardingUiState
import com.noor.quran.feature.onboarding.PreviewOnboardingActions
import com.noor.quran.feature.onboarding.SignInError

/**
 * Screen 10: explains AI practice. It does not ask for the microphone: the
 * app asks the first time the reader practises (INVARIANTS #4).
 */
@Composable
internal fun MicStep(actions: OnboardingActions, modifier: Modifier = Modifier) {
    OnboardingStepScaffold(
        step = OnboardingStep.MIC,
        title = stringResource(R.string.onboarding_mic_title),
        subtitle = stringResource(R.string.onboarding_mic_subtitle),
        centered = true,
        onBack = actions::goBack,
        modifier = modifier,
        footer = { OnboardingPrimaryButton(stringResource(R.string.onboarding_continue), onClick = actions::goNext) },
    ) {
        item(key = "mic", contentType = "mic") {
            Column {
                MicIllustration()
                Column(Modifier.padding(horizontal = 4.dp)) {
                    Fact(Icons.Outlined.PhoneIphone, R.string.onboarding_mic_onDevice, divider = false)
                    Fact(Icons.Outlined.Security, R.string.onboarding_mic_private, divider = true)
                    Fact(Icons.Outlined.WifiOff, R.string.onboarding_mic_offline, divider = true)
                }
                OnboardingNote(stringResource(R.string.onboarding_mic_whenAsked), icon = Icons.Outlined.Mic, modifier = Modifier.padding(top = 12.dp))
            }
        }
    }
}

/** The mic with a slow pulsing ring (1.6 s, ease in-out, back and forth). */
@Composable
private fun MicIllustration() {
    val colors = OnboardingTheme.colors
    val brand = OnboardingTheme.brandColors
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = EaseInOut), RepeatMode.Reverse),
        label = "pulse",
    )
    Box(Modifier.fillMaxWidth().height(230.dp).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(220.dp).background(
                Brush.radialGradient(listOf(brand[0].copy(alpha = 0.16f), brand[2].copy(alpha = 0.06f), Color.Transparent)),
                CircleShape,
            ),
        )
        Box(
            Modifier
                .size(160.dp)
                .scale(1f + 0.08f * pulse)
                .alpha(1f - 0.6f * pulse)
                .border(1.dp, colors.selectedBorder.copy(alpha = 0.25f), CircleShape),
        )
        Box(Modifier.size(124.dp).background(brand[0].copy(alpha = 0.12f), CircleShape))
        Box(Modifier.size(104.dp).background(OnboardingTheme.brandGradient, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Mic, contentDescription = null, tint = Color.White, modifier = Modifier.size(42.dp))
        }
    }
}

@Composable
private fun Fact(icon: ImageVector, text: Int, divider: Boolean) {
    Column {
        if (divider) Hairline()
        Row(
            Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OnboardingIconTile(icon, size = 34.dp)
            Text(
                stringResource(text),
                color = OnboardingTheme.colors.ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * Screen 11: what the recitation AI is. Nothing downloads here: the model
 * downloads the first time the reader practises.
 */
@Composable
internal fun ModelStep(actions: OnboardingActions, modifier: Modifier = Modifier) {
    val colors = OnboardingTheme.colors
    OnboardingStepScaffold(
        step = OnboardingStep.MODEL,
        title = stringResource(R.string.onboarding_model_title),
        subtitle = stringResource(R.string.onboarding_model_subtitle),
        onBack = actions::goBack,
        modifier = modifier,
        footer = { OnboardingPrimaryButton(stringResource(R.string.onboarding_continue), onClick = actions::goNext) },
    ) {
        item(key = "model", contentType = "model") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(
                    Modifier.fillMaxWidth().border(1.dp, colors.hairline, RoundedCornerShape(22.dp)).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(52.dp).background(OnboardingTheme.brandGradient, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(stringResource(R.string.onboarding_model_name), color = colors.ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(stringResource(R.string.onboarding_model_by), color = colors.secondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                        Text(
                            stringResource(R.string.onboarding_model_size),
                            color = colors.ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.background(colors.surface, CircleShape).padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModelFeature(Icons.Outlined.ArrowCircleDown, R.string.onboarding_model_oneTime, Modifier.weight(1f))
                        ModelFeature(Icons.Outlined.WifiOff, R.string.onboarding_model_offline, Modifier.weight(1f))
                        ModelFeature(Icons.Outlined.Lock, R.string.onboarding_model_private, Modifier.weight(1f))
                    }
                }
                OnboardingNote(stringResource(R.string.onboarding_model_when), icon = Icons.Outlined.Info)
            }
        }
    }
}

@Composable
private fun ModelFeature(icon: ImageVector, text: Int, modifier: Modifier = Modifier) {
    val colors = OnboardingTheme.colors
    Column(
        modifier
            .heightIn(min = 94.dp)
            .background(colors.surface, RoundedCornerShape(14.dp))
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
        Text(stringResource(text), color = colors.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    }
}

/**
 * Screen 12: optional account. Skipped when the reader is already signed in.
 * Android signs in with Google only, and offers it only when the
 * `AuthSession` says sign-in is available.
 */
@Composable
internal fun SyncStep(state: OnboardingUiState, actions: OnboardingActions, modifier: Modifier = Modifier) {
    val colors = OnboardingTheme.colors
    val enabled = !state.isSigningIn
    Box(modifier.fillMaxSize()) {
        OnboardingStepScaffold(
            step = OnboardingStep.SYNC,
            title = stringResource(R.string.onboarding_sync_title),
            subtitle = stringResource(R.string.onboarding_sync_subtitle),
            onBack = actions::goBack.takeIf { enabled },
            footer = {
                if (state.isSignInAvailable) {
                    OnboardingOutlineButton(onClick = actions::signInWithGoogle, enabled = enabled, modifier = Modifier.padding(top = 4.dp)) {
                        Text(
                            GOOGLE_MARK,
                            color = OnboardingTheme.brandColors[2],
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.clearAndSetSemantics {},
                        )
                        Text(stringResource(R.string.onboarding_sync_google))
                    }
                }
                OnboardingTextButton(stringResource(R.string.onboarding_sync_without), onClick = actions::goNext, enabled = enabled)
            },
        ) {
            item(key = "sync", contentType = "sync") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 150.dp)
                            .background(colors.pastelCard, RoundedCornerShape(24.dp))
                            .clearAndSetSemantics {},
                        horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Device(Icons.Outlined.PhoneIphone)
                        Device(Icons.Outlined.Sync)
                        Device(Icons.Outlined.Laptop)
                    }
                    Point(R.string.onboarding_sync_point1)
                    Point(R.string.onboarding_sync_point2)
                    state.signInError?.let { error ->
                        val text = when (error) {
                            SignInError.NOT_CONFIGURED -> R.string.auth_notConfigured
                            SignInError.FAILED -> R.string.onboarding_sync_error
                        }
                        Text(stringResource(text), color = NoorThemeTokens.colors.bad, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        if (state.isSigningIn) {
            CircularProgressIndicator(color = colors.accent, modifier = Modifier.align(Alignment.Center))
        }
    }
}

private const val GOOGLE_MARK = "G"

@Composable
private fun Device(icon: ImageVector) {
    val colors = OnboardingTheme.colors
    val shape = RoundedCornerShape(18.dp)
    val shadow = Color.Black.copy(alpha = 0.08f)
    Box(
        Modifier
            .size(58.dp)
            .shadow(8.dp, shape, ambientColor = shadow, spotColor = shadow)
            .background(colors.background.copy(alpha = 0.85f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(26.dp))
    }
}

@Composable
private fun Point(text: Int) {
    val colors = OnboardingTheme.colors
    Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
        Text(stringResource(text), color = colors.noteText, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
    }
}

@Preview
@Composable
private fun MicStepPreview() {
    Box(Modifier.background(OnboardingTheme.colors.background)) { MicStep(PreviewOnboardingActions) }
}

@Preview
@Composable
private fun SyncStepPreview() {
    Box(Modifier.background(OnboardingTheme.colors.background)) {
        SyncStep(OnboardingPreviewData.state(OnboardingStep.SYNC).copy(isSignInAvailable = true), PreviewOnboardingActions)
    }
}
