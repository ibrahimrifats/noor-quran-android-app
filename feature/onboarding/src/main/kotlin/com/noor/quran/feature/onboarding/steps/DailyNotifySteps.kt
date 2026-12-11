package com.noor.quran.feature.onboarding.steps

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.quran.core.design.OnboardingTheme
import com.noor.quran.core.i18n.R
import com.noor.quran.feature.onboarding.CardShape
import com.noor.quran.feature.onboarding.DailyGoalChoice
import com.noor.quran.feature.onboarding.Hairline
import com.noor.quran.feature.onboarding.OnboardingActions
import com.noor.quran.feature.onboarding.OnboardingCard
import com.noor.quran.feature.onboarding.OnboardingNote
import com.noor.quran.feature.onboarding.OnboardingPreviewData
import com.noor.quran.feature.onboarding.OnboardingPrimaryButton
import com.noor.quran.feature.onboarding.OnboardingStep
import com.noor.quran.feature.onboarding.OnboardingStepScaffold
import com.noor.quran.feature.onboarding.OnboardingTextButton
import com.noor.quran.feature.onboarding.OnboardingToggleRow
import com.noor.quran.feature.onboarding.OnboardingUiState
import com.noor.quran.feature.onboarding.PreviewOnboardingActions

/**
 * Screen 8: minutes a day, the reminder time, and Verse of the Day.
 * Nothing is scheduled here; the reminders start once onboarding finishes.
 */
@Composable
internal fun DailyGoalStep(state: OnboardingUiState, actions: OnboardingActions, modifier: Modifier = Modifier) {
    var pickingTime by rememberSaveable { mutableStateOf(false) }
    val reminders = state.answers.reminders
    OnboardingStepScaffold(
        step = OnboardingStep.DAILY,
        title = stringResource(R.string.onboarding_daily_title),
        subtitle = stringResource(R.string.onboarding_daily_subtitle),
        onBack = actions::goBack,
        modifier = modifier,
        footer = { OnboardingPrimaryButton(stringResource(R.string.onboarding_daily_cta), onClick = actions::goNext) },
    ) {
        item(key = "daily", contentType = "daily") {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DailyGoalChoice.entries.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { choice ->
                                GoalTile(choice, state.answers.dailyMinutes == choice.minutes, Modifier.weight(1f)) {
                                    actions.setDailyMinutes(choice.minutes)
                                }
                            }
                        }
                    }
                }
                OnboardingCard {
                    OnboardingToggleRow(
                        title = stringResource(R.string.onboarding_daily_reminder),
                        detail = stringResource(R.string.onboarding_daily_reminderHint),
                        isOn = reminders.dailyReminderOn,
                        onChange = actions::setDailyReminder,
                        showsDivider = true,
                    )
                    AnimatedVisibility(
                        visible = reminders.dailyReminderOn,
                        enter = fadeIn(tween(200, easing = EaseOut)) + expandVertically(tween(200, easing = EaseOut)),
                        exit = fadeOut(tween(200, easing = EaseOut)) + shrinkVertically(tween(200, easing = EaseOut)),
                    ) {
                        TimeRow(state.reminderTimeText, onClick = { pickingTime = true })
                    }
                    OnboardingToggleRow(
                        title = stringResource(R.string.onboarding_daily_verse),
                        detail = stringResource(R.string.onboarding_daily_verseHint),
                        isOn = reminders.verseOfDayOn,
                        onChange = actions::setVerseOfDay,
                    )
                }
            }
        }
    }
    if (pickingTime) {
        ReminderTimeDialog(
            hour = reminders.hour,
            minute = reminders.minute,
            onConfirm = { hour, minute ->
                actions.setReminderTime(hour, minute)
                pickingTime = false
            },
            onDismiss = { pickingTime = false },
        )
    }
}

@Composable
private fun GoalTile(choice: DailyGoalChoice, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = OnboardingTheme.colors
    val fill by animateColorAsState(if (selected) colors.selectedFill else colors.background, tween(150), label = "fill")
    val label = when (choice) {
        DailyGoalChoice.EASY -> R.string.onboarding_daily_easy
        DailyGoalChoice.STEADY -> R.string.onboarding_daily_steady
        DailyGoalChoice.FOCUSED -> R.string.onboarding_daily_focused
        DailyGoalChoice.SERIOUS -> R.string.onboarding_daily_serious
    }
    Column(
        modifier
            .background(fill, CardShape)
            .border(if (selected) 2.dp else 1.dp, if (selected) colors.selectedBorder else colors.hairline, CardShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BasicText(
            stringResource(R.string.onboarding_daily_minutes, choice.minutes.toString()),
            style = TextStyle(color = colors.ink, fontWeight = FontWeight.ExtraBold),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 15.sp, maxFontSize = 26.sp),
        )
        Text(
            stringResource(label),
            color = if (selected) colors.accent else colors.secondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun TimeRow(time: String, onClick: () -> Unit) {
    val colors = OnboardingTheme.colors
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .selectable(selected = false, role = Role.Button, onClick = onClick)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.onboarding_daily_reminderTime),
                color = colors.ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Text(
                time,
                color = colors.ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .background(colors.surface, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
        Hairline()
    }
}

private const val NOTIFY_PREVIEW_SURAH = "Al-Fatihah"
private const val NOTIFY_PREVIEW_REF = "1:1"

/**
 * Screen 9: shown only when a reminder is on and the system hasn't asked yet.
 * The permission prompt appears only after the reader taps "Allow" ([onAllow]).
 */
@Composable
internal fun NotifyStep(
    state: OnboardingUiState,
    actions: OnboardingActions,
    onAllow: () -> Unit,
    modifier: Modifier = Modifier,
    logo: Painter? = null,
) {
    val reminders = state.answers.reminders
    OnboardingStepScaffold(
        step = OnboardingStep.NOTIFY,
        title = stringResource(R.string.onboarding_notify_title),
        subtitle = stringResource(R.string.onboarding_notify_subtitle),
        onBack = actions::goBack,
        modifier = modifier,
        footer = {
            OnboardingPrimaryButton(stringResource(R.string.onboarding_notify_allow), onClick = onAllow, enabled = !state.isAskingNotifications)
            OnboardingTextButton(
                stringResource(R.string.onboarding_notify_notNow),
                onClick = actions::skipNotifications,
                enabled = !state.isAskingNotifications,
            )
        },
    ) {
        item(key = "notify", contentType = "notify") {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp)
                        .background(OnboardingTheme.colors.pastelCard, RoundedCornerShape(26.dp))
                        .padding(vertical = 26.dp, horizontal = 16.dp)
                        .semantics(mergeDescendants = true) {},
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                ) {
                    if (reminders.verseOfDayOn) {
                        Banner(
                            title = stringResource(R.string.onboarding_daily_verse),
                            time = stringResource(R.string.onboarding_notify_now),
                            body = stringResource(R.string.onboarding_notify_verseBody, NOTIFY_PREVIEW_SURAH, NOTIFY_PREVIEW_REF),
                            logo = logo,
                        )
                    }
                    if (reminders.dailyReminderOn) {
                        Banner(
                            title = stringResource(R.string.onboarding_notify_reminderTitle),
                            time = state.reminderTimeText,
                            body = stringResource(R.string.onboarding_notify_reminderBody, state.answers.dailyMinutes.toString()),
                            logo = logo,
                            modifier = Modifier.alpha(0.85f),
                        )
                    }
                }
                OnboardingNote(stringResource(R.string.onboarding_notify_note), icon = Icons.Outlined.NotificationsActive)
            }
        }
    }
}

@Composable
private fun Banner(title: String, time: String, body: String, logo: Painter?, modifier: Modifier = Modifier) {
    val colors = OnboardingTheme.colors
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier
            .fillMaxWidth()
            .shadow(14.dp, shape, ambientColor = Color.Black.copy(alpha = 0.12f), spotColor = Color.Black.copy(alpha = 0.12f))
            .background(colors.background.copy(alpha = 0.92f), shape)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val iconShape = RoundedCornerShape(10.dp)
        if (logo != null) {
            Image(logo, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.size(38.dp).clip(iconShape))
        } else {
            Box(Modifier.size(38.dp).background(OnboardingTheme.brandGradient, iconShape), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, color = colors.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(time, color = colors.secondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            Text(body, color = colors.noteText, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Preview
@Composable
private fun DailyGoalStepPreview() {
    Box(Modifier.background(OnboardingTheme.colors.background)) {
        DailyGoalStep(OnboardingPreviewData.state(OnboardingStep.DAILY), PreviewOnboardingActions)
    }
}

@Preview
@Composable
private fun NotifyStepPreview() {
    Box(Modifier.background(OnboardingTheme.colors.background)) {
        NotifyStep(OnboardingPreviewData.state(OnboardingStep.NOTIFY), PreviewOnboardingActions, onAllow = {})
    }
}
