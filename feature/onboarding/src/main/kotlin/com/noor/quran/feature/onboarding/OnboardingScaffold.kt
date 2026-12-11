package com.noor.quran.feature.onboarding

import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.quran.core.design.OnboardingTheme
import com.noor.quran.core.i18n.R

/**
 * The frame every question screen shares: back button, 11-part progress bar,
 * optional Skip, title and subtitle, a lazy scrolling body, and a bottom bar
 * that fades the content out under it (the design's white gradient).
 */
@Composable
internal fun OnboardingStepScaffold(
    step: OnboardingStep,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    centered: Boolean = false,
    onBack: (() -> Unit)? = null,
    onSkip: (() -> Unit)? = null,
    footer: @Composable ColumnScope.() -> Unit,
    content: LazyListScope.() -> Unit,
) {
    val colors = OnboardingTheme.colors
    Column(modifier.fillMaxSize()) {
        Header(step, onBack, onSkip, Modifier.padding(top = 12.dp, start = 20.dp, end = 20.dp))
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 26.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val align = if (centered) TextAlign.Center else TextAlign.Start
            Text(
                text = title,
                color = colors.ink,
                fontSize = 28.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.7).sp,
                textAlign = align,
                modifier = Modifier.fillMaxWidth().semantics { heading() },
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = colors.secondary,
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = align,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 24.dp),
                content = content,
            )
            // The bottom bar's gradient reaches 24 dp up over the list.
            Spacer(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(24.dp)
                    .background(Brush.verticalGradient(listOf(colors.background.copy(alpha = 0f), colors.background))),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.background)
                .padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = footer,
        )
    }
}

@Composable
private fun Header(step: OnboardingStep, onBack: (() -> Unit)?, onSkip: (() -> Unit)?, modifier: Modifier = Modifier) {
    val colors = OnboardingTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(44.dp).clip(CircleShape).background(colors.surface, CircleShape),
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBackIos,
                    contentDescription = stringResource(R.string.onboarding_back),
                    tint = colors.ink,
                    // The iOS chevron sits optically centred; this glyph's point is at its start.
                    modifier = Modifier.size(18.dp).padding(start = 4.dp),
                )
            }
        } else {
            Spacer(Modifier.size(44.dp))
        }
        val index = step.progressIndex
        if (index != null) {
            OnboardingProgressBar(current = index, total = OnboardingStep.PROGRESS_COUNT, modifier = Modifier.weight(1f))
        } else {
            Spacer(Modifier.weight(1f))
        }
        if (onSkip != null) {
            TextButton(onClick = onSkip, modifier = Modifier.widthIn(min = 44.dp).heightIn(min = 44.dp)) {
                Text(
                    stringResource(R.string.onboarding_skip),
                    color = colors.secondary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        } else {
            Spacer(Modifier.size(44.dp))
        }
    }
}

/** Eleven capsules; the ones up to [current] fill with the brand gradient (ease-out, 300 ms). */
@Composable
internal fun OnboardingProgressBar(current: Int, total: Int, modifier: Modifier = Modifier) {
    val colors = OnboardingTheme.colors
    val label = stringResource(R.string.onboarding_progress, current.toString(), total.toString())
    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (index in 1..total) {
            val filled by animateFloatAsState(
                targetValue = if (index <= current) 1f else 0f,
                animationSpec = tween(300, easing = EaseOut),
                label = "segment",
            )
            Box(
                Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.track),
            ) {
                Box(Modifier.fillMaxSize().background(OnboardingTheme.brandGradient, alpha = filled))
            }
        }
    }
}

@Preview
@Composable
private fun OnboardingStepScaffoldPreview() {
    Box(Modifier.background(OnboardingTheme.colors.background)) {
        OnboardingStepScaffold(
            step = OnboardingStep.GOALS,
            title = stringResource(R.string.onboarding_goals_title),
            subtitle = stringResource(R.string.onboarding_goals_subtitle),
            onBack = {},
            onSkip = {},
            footer = { OnboardingPrimaryButton(stringResource(R.string.onboarding_continue), onClick = {}) },
        ) {
            item { OnboardingNote(stringResource(R.string.onboarding_about_note)) }
        }
    }
}
