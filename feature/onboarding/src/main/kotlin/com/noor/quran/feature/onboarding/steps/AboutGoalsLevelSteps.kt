package com.noor.quran.feature.onboarding.steps

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.quran.core.design.OnboardingTheme
import com.noor.quran.core.design.QuranTypography
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.ArabicLevel
import com.noor.quran.core.model.ArabicScript
import com.noor.quran.core.model.ReaderGreeting
import com.noor.quran.core.model.ReadingGoal
import com.noor.quran.feature.onboarding.OnboardingActions
import com.noor.quran.feature.onboarding.OnboardingChoiceRow
import com.noor.quran.feature.onboarding.OnboardingFlow
import com.noor.quran.feature.onboarding.OnboardingNote
import com.noor.quran.feature.onboarding.OnboardingPreviewData
import com.noor.quran.feature.onboarding.OnboardingPrimaryButton
import com.noor.quran.feature.onboarding.OnboardingStep
import com.noor.quran.feature.onboarding.OnboardingStepScaffold
import com.noor.quran.feature.onboarding.OnboardingUiState
import com.noor.quran.feature.onboarding.PreviewOnboardingActions

/** Text keys and icons for each goal, shared by the goals and summary screens. */
internal object GoalCopy {
    @StringRes
    fun title(goal: ReadingGoal): Int = when (goal) {
        ReadingGoal.DAILY -> R.string.onboarding_goals_daily_title
        ReadingGoal.MEANING -> R.string.onboarding_goals_meaning_title
        ReadingGoal.RECITE -> R.string.onboarding_goals_recite_title
        ReadingGoal.MEMORIZE -> R.string.onboarding_goals_memorize_title
        ReadingGoal.KHATM -> R.string.onboarding_goals_khatm_title
    }

    @StringRes
    fun body(goal: ReadingGoal): Int = when (goal) {
        ReadingGoal.DAILY -> R.string.onboarding_goals_daily_body
        ReadingGoal.MEANING -> R.string.onboarding_goals_meaning_body
        ReadingGoal.RECITE -> R.string.onboarding_goals_recite_body
        ReadingGoal.MEMORIZE -> R.string.onboarding_goals_memorize_body
        ReadingGoal.KHATM -> R.string.onboarding_goals_khatm_body
    }

    fun icon(goal: ReadingGoal): ImageVector = when (goal) {
        ReadingGoal.DAILY -> Icons.Outlined.Book
        ReadingGoal.MEANING -> Icons.Outlined.Language
        ReadingGoal.RECITE -> Icons.Outlined.Mic
        ReadingGoal.MEMORIZE -> Icons.Outlined.Sync
        ReadingGoal.KHATM -> Icons.Outlined.CalendarMonth
    }
}

/** Screen 4: first name and how to be greeted. Optional; Skip moves on. */
@Composable
internal fun AboutStep(state: OnboardingUiState, actions: OnboardingActions, modifier: Modifier = Modifier) {
    val colors = OnboardingTheme.colors
    val focus = LocalFocusManager.current
    OnboardingStepScaffold(
        step = OnboardingStep.ABOUT,
        title = stringResource(R.string.onboarding_about_title),
        onBack = actions::goBack,
        onSkip = actions::goNext,
        modifier = modifier,
        footer = {
            OnboardingPrimaryButton(stringResource(R.string.onboarding_continue), onClick = {
                focus.clearFocus()
                actions.goNext()
            })
        },
    ) {
        item(key = "name", contentType = "name") {
            Column {
                val label = buildAnnotatedString {
                    append(stringResource(R.string.onboarding_about_name))
                    append(" ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Medium)) { append(stringResource(R.string.onboarding_about_optional)) }
                }
                FieldLabel(label)
                NameField(state.answers.firstName, actions::setFirstName, onDone = { focus.clearFocus() })
                FieldLabel(buildAnnotatedString { append(stringResource(R.string.onboarding_about_iAm)) }, top = 22)
            }
        }
        item(key = "greetings", contentType = "greetings") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GreetingRow(state, actions, ReaderGreeting.BROTHER, R.string.onboarding_about_brother) { ArabicTile(BROTHER_AR) }
                GreetingRow(state, actions, ReaderGreeting.SISTER, R.string.onboarding_about_sister) { ArabicTile(SISTER_AR) }
                GreetingRow(state, actions, ReaderGreeting.PREFER_NOT, R.string.onboarding_about_preferNot) {
                    Icon(Icons.Outlined.RemoveCircleOutline, contentDescription = null, tint = colors.ink)
                }
                OnboardingNote(stringResource(R.string.onboarding_about_note), icon = Icons.Outlined.Lock, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

@Composable
private fun FieldLabel(text: androidx.compose.ui.text.AnnotatedString, top: Int = 0) {
    Text(
        text,
        color = OnboardingTheme.colors.secondary,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = top.dp, bottom = 8.dp),
    )
}

@Composable
private fun NameField(value: String, onChange: (String) -> Unit, onDone: () -> Unit) {
    val colors = OnboardingTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val style = TextStyle(color = colors.ink, fontSize = 16.sp, fontWeight = FontWeight.Medium)
    val shape = RoundedCornerShape(14.dp)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = style,
        cursorBrush = SolidColor(colors.accent),
        interactionSource = interaction,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .border(1.dp, if (focused) colors.selectedBorder else colors.hairline, shape),
        decorationBox = { field ->
            Box(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(stringResource(R.string.onboarding_about_namePlaceholder), style = style.copy(color = colors.secondary))
                }
                field()
            }
        },
    )
}

@Composable
private fun GreetingRow(
    state: OnboardingUiState,
    actions: OnboardingActions,
    greeting: ReaderGreeting,
    @StringRes title: Int,
    icon: @Composable () -> Unit,
) {
    OnboardingChoiceRow(
        title = stringResource(title),
        isSelected = state.answers.greeting == greeting,
        onClick = { actions.selectGreeting(greeting) },
        icon = icon,
    )
}

/** An Arabic word in a tile; decorative, so hidden from screen readers. */
@Composable
private fun ArabicTile(word: String, sizeSp: Int = 20) {
    Text(
        word,
        style = QuranTypography.arabic(ArabicScript.UTHMANI, sizeSp).copy(fontSize = sizeSp.sp, lineHeight = (sizeSp * 1.3f).sp),
        color = OnboardingTheme.colors.ink,
        maxLines = 1,
        overflow = TextOverflow.Clip,
        modifier = Modifier.clearAndSetSemantics {},
    )
}

/** Screen 5: reasons for reading. Pick any number. */
@Composable
internal fun GoalsStep(state: OnboardingUiState, actions: OnboardingActions, modifier: Modifier = Modifier) {
    val colors = OnboardingTheme.colors
    OnboardingStepScaffold(
        step = OnboardingStep.GOALS,
        title = stringResource(R.string.onboarding_goals_title),
        subtitle = stringResource(R.string.onboarding_goals_subtitle),
        onBack = actions::goBack,
        modifier = modifier,
        footer = { OnboardingPrimaryButton(stringResource(R.string.onboarding_continue), onClick = actions::goNext) },
    ) {
        item(key = "goals", contentType = "goals") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ReadingGoal.entries.forEach { goal ->
                    val selected = goal in state.answers.goals
                    OnboardingChoiceRow(
                        title = stringResource(GoalCopy.title(goal)),
                        detail = stringResource(GoalCopy.body(goal)),
                        isSelected = selected,
                        isMultiple = true,
                        onClick = { actions.toggleGoal(goal) },
                    ) {
                        Icon(
                            GoalCopy.icon(goal),
                            contentDescription = null,
                            tint = if (selected) colors.accent else colors.ink,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

private class LevelSample(val level: ArabicLevel, val arabic: String, @StringRes val title: Int, @StringRes val detail: Int)

// Design samples of growing fluency (letters, then words of 1:1 and 1:2); decoration, not recitation text.
private val LEVEL_SAMPLES = listOf(
    LevelSample(ArabicLevel.STARTING, "ا ب", R.string.onboarding_level_starting_title, R.string.onboarding_level_starting_body),
    LevelSample(ArabicLevel.SLOW, "بِسْمِ", R.string.onboarding_level_slow_title, R.string.onboarding_level_slow_body),
    LevelSample(ArabicLevel.FLUENT, "ٱلْحَمْدُ", R.string.onboarding_level_fluent_title, R.string.onboarding_level_fluent_body),
    LevelSample(ArabicLevel.HAFIZ, "حافظ", R.string.onboarding_level_hafiz_title, R.string.onboarding_level_hafiz_body),
)
private const val BROTHER_AR = "أخ"
private const val SISTER_AR = "أخت"

/** Screen 6: how comfortable the reader is with Arabic. Sets the reading-view defaults. */
@Composable
internal fun LevelStep(state: OnboardingUiState, actions: OnboardingActions, modifier: Modifier = Modifier) {
    val level = state.answers.level
    OnboardingStepScaffold(
        step = OnboardingStep.LEVEL,
        title = stringResource(R.string.onboarding_level_title),
        subtitle = stringResource(R.string.onboarding_level_subtitle),
        onBack = actions::goBack,
        modifier = modifier,
        footer = {
            OnboardingPrimaryButton(stringResource(R.string.onboarding_continue), onClick = actions::goNext, enabled = level != null)
        },
    ) {
        item(key = "levels", contentType = "levels") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LEVEL_SAMPLES.forEach { sample ->
                    OnboardingChoiceRow(
                        title = stringResource(sample.title),
                        detail = stringResource(sample.detail),
                        isSelected = level == sample.level,
                        onClick = { actions.selectLevel(sample.level) },
                    ) { ArabicTile(sample.arabic, sizeSp = 17) }
                }
                AnimatedVisibility(
                    visible = level != null && OnboardingFlow.wantsReadingHelp(level),
                    enter = fadeIn(tween(200, easing = EaseOut)),
                    exit = fadeOut(tween(200, easing = EaseOut)),
                ) {
                    OnboardingNote(
                        stringResource(R.string.onboarding_level_helpNote),
                        icon = Icons.Outlined.AutoAwesome,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun AboutStepPreview() {
    Box(Modifier.background(OnboardingTheme.colors.background)) {
        AboutStep(OnboardingPreviewData.state(OnboardingStep.ABOUT), PreviewOnboardingActions)
    }
}

@Preview
@Composable
private fun LevelStepPreview() {
    Box(Modifier.background(OnboardingTheme.colors.background)) {
        LevelStep(OnboardingPreviewData.state(OnboardingStep.LEVEL), PreviewOnboardingActions)
    }
}
