package com.noor.quran.feature.onboarding.steps

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.quran.core.design.OnboardingTheme
import com.noor.quran.core.design.QuranTypography
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.ArabicScript
import com.noor.quran.feature.onboarding.CardShape
import com.noor.quran.feature.onboarding.Hairline
import com.noor.quran.feature.onboarding.OnboardingActions
import com.noor.quran.feature.onboarding.OnboardingCard
import com.noor.quran.feature.onboarding.OnboardingPreviewData
import com.noor.quran.feature.onboarding.OnboardingPrimaryButton
import com.noor.quran.feature.onboarding.OnboardingStep
import com.noor.quran.feature.onboarding.OnboardingStepScaffold
import com.noor.quran.feature.onboarding.OnboardingToggleRow
import com.noor.quran.feature.onboarding.OnboardingUiState
import com.noor.quran.feature.onboarding.PreviewOnboardingActions
import com.noor.quran.feature.onboarding.PreviewWord

/** Screen 7: script, translation and the two helps, with a live preview of 1:1. */
@Composable
internal fun ReadingStyleStep(state: OnboardingUiState, actions: OnboardingActions, modifier: Modifier = Modifier) {
    var showTranslations by rememberSaveable { mutableStateOf(false) }
    OnboardingStepScaffold(
        step = OnboardingStep.STYLE,
        title = stringResource(R.string.onboarding_style_title),
        subtitle = stringResource(R.string.onboarding_style_subtitle),
        onBack = actions::goBack,
        modifier = modifier,
        footer = { OnboardingPrimaryButton(stringResource(R.string.onboarding_continue), onClick = actions::goNext) },
    ) {
        item(key = "style", contentType = "style") {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ScriptPicker(state.answers.script, actions::setScript)
                AyahPreview(state)
                TranslationButton(state.translationLabel, enabled = state.translations.isNotEmpty()) { showTranslations = true }
                OnboardingCard {
                    OnboardingToggleRow(
                        stringResource(R.string.onboarding_style_wordByWord),
                        isOn = state.answers.showWordByWord,
                        onChange = actions::setWordByWord,
                        showsDivider = true,
                    )
                    OnboardingToggleRow(
                        stringResource(R.string.onboarding_style_transliteration),
                        isOn = state.answers.showTransliteration,
                        onChange = actions::setTransliteration,
                    )
                }
            }
        }
    }
    if (showTranslations) {
        TranslationSheet(
            translations = state.translations,
            uiLanguage = state.answers.language,
            selectedId = state.answers.translationId,
            onSelect = actions::setTranslation,
            onDismiss = { showTranslations = false },
        )
    }
}

@Composable
private fun ScriptPicker(script: ArabicScript, onSelect: (ArabicScript) -> Unit) {
    val colors = OnboardingTheme.colors
    val options = listOf(ArabicScript.UTHMANI to R.string.onboarding_style_uthmani, ArabicScript.INDOPAK to R.string.onboarding_style_indopak)
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (value, label) ->
            SegmentedButton(
                selected = script == value,
                onClick = { onSelect(value) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                icon = {},
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = colors.selectedFill,
                    activeContentColor = colors.ink,
                    activeBorderColor = colors.selectedBorder,
                    inactiveContainerColor = colors.surface,
                    inactiveContentColor = colors.secondary,
                    inactiveBorderColor = colors.hairline,
                ),
            ) { Text(stringResource(label), fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun AyahPreview(state: OnboardingUiState) {
    val colors = OnboardingTheme.colors
    Column(
        Modifier.fillMaxWidth().border(1.dp, colors.hairline, CardShape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            stringResource(R.string.onboarding_style_preview).uppercase(),
            color = colors.accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.66.sp,
        )
        // The Quran reads right to left whatever the UI language.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 60.dp).semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                state.previewWords.forEach { word ->
                    PreviewWordColumn(word, state.answers.script, state.answers.showTransliteration, state.answers.showWordByWord, Modifier.weight(1f))
                }
            }
        }
        if (state.previewTranslation.isNotEmpty()) {
            Column(Modifier.fillMaxWidth()) {
                Hairline()
                Text(
                    state.previewTranslation,
                    color = colors.ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun PreviewWordColumn(
    word: PreviewWord,
    script: ArabicScript,
    showTransliteration: Boolean,
    showGloss: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = OnboardingTheme.colors
    val enter = fadeIn(tween(200, easing = EaseOut)) + expandVertically(tween(200, easing = EaseOut))
    val exit = fadeOut(tween(200, easing = EaseOut)) + shrinkVertically(tween(200, easing = EaseOut))
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        BasicText(
            word.arabic,
            style = QuranTypography.arabic(script, 22).copy(color = colors.ink, textAlign = TextAlign.Center),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 22.sp),
            modifier = Modifier.padding(bottom = 6.dp),
        )
        AnimatedVisibility(showTransliteration && word.transliteration != null, enter = enter, exit = exit) {
            Text(
                word.transliteration.orEmpty(),
                color = colors.accent,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                fontStyle = FontStyle.Italic,
                textAlign = TextAlign.Center,
            )
        }
        AnimatedVisibility(showGloss && word.gloss != null, enter = enter, exit = exit) {
            Text(
                word.gloss.orEmpty(),
                color = colors.secondary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun TranslationButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = OnboardingTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .border(1.dp, colors.hairline, CardShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(stringResource(R.string.onboarding_style_translation), color = colors.secondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(label, color = colors.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, contentDescription = null, tint = colors.secondary, modifier = Modifier.size(14.dp))
    }
}

@Preview
@Composable
private fun ReadingStyleStepPreview() {
    Box(Modifier.background(OnboardingTheme.colors.background)) {
        ReadingStyleStep(OnboardingPreviewData.state(OnboardingStep.STYLE), PreviewOnboardingActions)
    }
}
