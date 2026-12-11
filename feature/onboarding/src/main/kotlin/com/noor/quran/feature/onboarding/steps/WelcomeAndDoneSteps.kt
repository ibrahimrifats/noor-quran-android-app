package com.noor.quran.feature.onboarding.steps

import android.icu.text.ListFormatter
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.quran.core.design.OnboardingTheme
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.ArabicScript
import com.noor.quran.core.model.ReadingGoal
import com.noor.quran.feature.onboarding.Hairline
import com.noor.quran.feature.onboarding.OnboardingExit
import com.noor.quran.feature.onboarding.OnboardingFlow
import com.noor.quran.feature.onboarding.OnboardingIconTile
import com.noor.quran.feature.onboarding.OnboardingLocales
import com.noor.quran.feature.onboarding.OnboardingPreviewData
import com.noor.quran.feature.onboarding.OnboardingPrimaryButton
import com.noor.quran.feature.onboarding.OnboardingStep
import com.noor.quran.feature.onboarding.OnboardingTextButton
import com.noor.quran.feature.onboarding.OnboardingUiState

/** Screen 1: logo, tagline, three promises, "Get started" and the legal line. */
@Composable
internal fun WelcomeStep(onStart: () -> Unit, modifier: Modifier = Modifier, logo: Painter? = null) {
    val colors = OnboardingTheme.colors
    BoxWithConstraints(modifier.fillMaxSize()) {
        val minHeight = maxHeight
        // Scrolls only when a large font scale needs it; otherwise fills the screen.
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Column(
                Modifier.fillMaxWidth().heightIn(min = minHeight),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Spacer(Modifier.height(40.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    BrandLogo(logo)
                    Text(
                        stringResource(R.string.brand_name),
                        color = colors.ink,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1.2).sp,
                        modifier = Modifier.padding(top = 26.dp).semantics { heading() },
                    )
                    Text(
                        stringResource(R.string.brand_tagline),
                        color = colors.accent,
                        fontSize = 22.sp,
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 10.dp, start = 24.dp, end = 24.dp),
                    )
                    Column(
                        Modifier.fillMaxWidth().padding(start = 32.dp, end = 32.dp, top = 56.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        Promise(Icons.Outlined.Mic, R.string.onboarding_welcome_aiTitle, R.string.onboarding_welcome_aiBody)
                        Promise(
                            Icons.Outlined.Language,
                            R.string.onboarding_welcome_translationsTitle,
                            R.string.onboarding_welcome_translationsBody,
                        )
                        Promise(
                            Icons.Outlined.VerifiedUser,
                            R.string.onboarding_welcome_privateTitle,
                            R.string.onboarding_welcome_privateBody,
                        )
                    }
                }
                Column(
                    Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    OnboardingPrimaryButton(stringResource(R.string.onboarding_welcome_start), onClick = onStart)
                    // Markdown links: Terms and Privacy open in the browser.
                    Text(
                        markdownLinks(stringResource(R.string.onboarding_welcome_legal), colors.ink),
                        color = colors.secondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandLogo(logo: Painter?) {
    val shape = RoundedCornerShape(26.dp)
    val glow = OnboardingTheme.brandColors[1].copy(alpha = 0.35f)
    val base = Modifier.size(104.dp).shadow(20.dp, shape, ambientColor = glow, spotColor = glow)
    if (logo != null) {
        Image(logo, contentDescription = null, contentScale = ContentScale.Fit, modifier = base.clip(shape))
    } else {
        Box(base.background(OnboardingTheme.brandGradient, shape), contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, tint = Color.White, modifier = Modifier.size(48.dp))
        }
    }
}

@Composable
private fun Promise(icon: ImageVector, title: Int, detail: Int) {
    val colors = OnboardingTheme.colors
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OnboardingIconTile(icon)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(title), color = colors.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(stringResource(detail), color = colors.secondary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
        }
    }
}

/** Screen 13: a summary of the choices and the two ways in. */
@Composable
internal fun DoneStep(state: OnboardingUiState, onFinish: (OnboardingExit) -> Unit, modifier: Modifier = Modifier) {
    val colors = OnboardingTheme.colors
    Column(modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DoneBadge(Modifier.padding(top = 60.dp))
            Text(
                stringResource(R.string.onboarding_done_title),
                color = colors.ink,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.75).sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 28.dp).semantics { heading() },
            )
            Text(
                stringResource(R.string.onboarding_done_subtitle),
                color = colors.secondary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp),
            )
            Summary(state, Modifier.padding(top = 26.dp, bottom = 12.dp))
        }
        Column(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val enabled = !state.isFinishing
            OnboardingPrimaryButton(onClick = { onFinish(OnboardingExit.READ_FATIHAH) }, enabled = enabled) {
                Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(stringResource(R.string.onboarding_done_start))
            }
            OnboardingTextButton(
                stringResource(R.string.onboarding_done_home),
                onClick = { onFinish(OnboardingExit.HOME) },
                enabled = enabled,
            )
        }
    }
}

@Composable
private fun DoneBadge(modifier: Modifier = Modifier) {
    val glow = OnboardingTheme.brandColors[1].copy(alpha = 0.4f)
    Box(
        modifier.size(112.dp).background(OnboardingTheme.brandColors[0].copy(alpha = 0.14f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(92.dp)
                .shadow(18.dp, CircleShape, ambientColor = glow, spotColor = glow)
                .background(OnboardingTheme.brandGradient, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(44.dp))
        }
    }
}

@Composable
private fun Summary(state: OnboardingUiState, modifier: Modifier = Modifier) {
    val answers = state.answers
    val languageName = state.languages.firstOrNull { it.code == answers.language }?.nativeName ?: answers.language
    val minutes = answers.dailyMinutes.toString()
    val goalText = if (answers.reminders.dailyReminderOn) {
        stringResource(R.string.onboarding_done_goalWithTime, minutes, state.reminderTimeText)
    } else {
        stringResource(R.string.onboarding_daily_minutes, minutes)
    }
    // The chosen goals' titles, in the order the goals screen lists them.
    val focusTitles = ReadingGoal.entries.filter { it in answers.goals }.map { stringResource(GoalCopy.title(it)) }
    val focusText = joinAsList(focusTitles, answers.language)
    val script = stringResource(
        if (answers.script == ArabicScript.INDOPAK) R.string.onboarding_style_indopak else R.string.onboarding_style_uthmani,
    )
    Column(
        modifier
            .fillMaxWidth()
            .border(1.dp, OnboardingTheme.colors.hairline, RoundedCornerShape(20.dp))
            .padding(horizontal = 18.dp, vertical = 4.dp),
    ) {
        SummaryRow(stringResource(R.string.onboarding_done_language), languageName, first = true)
        if (state.translationLabel.isNotEmpty()) {
            SummaryRow(
                stringResource(R.string.onboarding_done_translation),
                OnboardingFlow.translationName(answers.translationId.orEmpty()),
            )
        }
        SummaryRow(stringResource(R.string.onboarding_done_script), script)
        SummaryRow(stringResource(R.string.onboarding_done_goal), goalText)
        if (focusText.isNotEmpty()) SummaryRow(stringResource(R.string.onboarding_done_focus), focusText)
    }
}

@Composable
private fun SummaryRow(label: String, value: String, first: Boolean = false) {
    val colors = OnboardingTheme.colors
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        if (!first) Hairline()
        Row(
            Modifier.fillMaxWidth().padding(vertical = 13.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(label, color = colors.secondary, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
            Text(
                value,
                color = colors.ink,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** "A, B and C" in the UI language (ICU, API 26+); a comma list before that. */
private fun joinAsList(items: List<String>, language: String): String = when {
    items.isEmpty() -> ""
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ->
        ListFormatter.getInstance(OnboardingLocales.locale(language)).format(items)
    else -> items.joinToString(", ")
}

@Preview
@Composable
private fun WelcomeStepPreview() {
    Box(Modifier.background(OnboardingTheme.colors.background)) { WelcomeStep(onStart = {}) }
}

@Preview
@Composable
private fun DoneStepPreview() {
    Box(Modifier.background(OnboardingTheme.colors.background)) {
        DoneStep(OnboardingPreviewData.state(OnboardingStep.DONE), onFinish = {})
    }
}
