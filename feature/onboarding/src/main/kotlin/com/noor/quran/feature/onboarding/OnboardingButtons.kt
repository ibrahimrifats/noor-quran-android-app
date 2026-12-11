package com.noor.quran.feature.onboarding

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import com.noor.quran.core.design.OnboardingTheme
import com.noor.quran.core.i18n.R

private val ButtonShape = RoundedCornerShape(16.dp)
private val ButtonText = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)

/** The 56-dp filled button at the bottom of each step (iOS `OnboardingPrimaryButtonStyle`). */
@Composable
internal fun OnboardingPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = OnboardingTheme.colors
    FilledButton(onClick, colors.primary, colors.onPrimary, modifier, enabled, content)
}

@Composable
internal fun OnboardingPrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    OnboardingPrimaryButton(onClick, modifier, enabled) { Text(text) }
}

@Composable
private fun FilledButton(
    onClick: () -> Unit,
    fill: Color,
    textColor: Color,
    modifier: Modifier,
    enabled: Boolean,
    content: @Composable RowScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.98f else 1f, tween(120), label = "press")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .scale(scale)
            .alpha(if (!enabled) 0.45f else if (pressed) 0.85f else 1f)
            .clip(ButtonShape)
            .background(fill, ButtonShape)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides textColor, LocalTextStyle provides ButtonText.copy(color = textColor)) {
            content()
        }
    }
}

/** Outlined 56-dp button (Google). */
@Composable
internal fun OnboardingOutlineButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = OnboardingTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .alpha(if (!enabled) 0.45f else if (pressed) 0.7f else 1f)
            .clip(ButtonShape)
            .border(BorderStroke(1.dp, colors.ring), ButtonShape)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.ink, LocalTextStyle provides ButtonText.copy(color = colors.ink)) {
            content()
        }
    }
}

/** The quiet 44-dp text button under the main one ("Not now", "Go to Home"). */
@Composable
internal fun OnboardingTextButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = OnboardingTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .alpha(if (!enabled) 0.45f else if (pressed) 0.6f else 1f)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = ButtonText.copy(color = colors.ink))
    }
}

@Preview
@Composable
private fun OnboardingButtonsPreview() {
    Column(
        Modifier.background(OnboardingTheme.colors.background).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        OnboardingPrimaryButton(stringResource(R.string.onboarding_continue), onClick = {})
        OnboardingPrimaryButton(stringResource(R.string.onboarding_continue), onClick = {}, enabled = false)
        OnboardingOutlineButton(onClick = {}) { Text(stringResource(R.string.onboarding_sync_google)) }
        OnboardingTextButton(stringResource(R.string.onboarding_notify_notNow), onClick = {})
    }
}
