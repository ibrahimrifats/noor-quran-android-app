package com.noor.quran.feature.onboarding.steps

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.quran.core.design.OnboardingTheme
import com.noor.quran.core.i18n.R
import com.noor.quran.feature.onboarding.OnboardingActions
import com.noor.quran.feature.onboarding.OnboardingFlow
import com.noor.quran.feature.onboarding.OnboardingListRow
import com.noor.quran.feature.onboarding.OnboardingPreviewData
import com.noor.quran.feature.onboarding.OnboardingPrimaryButton
import com.noor.quran.feature.onboarding.OnboardingSectionLabel
import com.noor.quran.feature.onboarding.OnboardingStep
import com.noor.quran.feature.onboarding.OnboardingStepScaffold
import com.noor.quran.feature.onboarding.OnboardingUiState
import com.noor.quran.feature.onboarding.PreviewOnboardingActions
import com.noor.quran.feature.onboarding.TileShape

/** Screen 2: the seven UI languages, each named in itself. */
@Composable
internal fun LanguageStep(state: OnboardingUiState, actions: OnboardingActions, modifier: Modifier = Modifier) {
    val options = state.languages
    OnboardingStepScaffold(
        step = OnboardingStep.LANGUAGE,
        title = stringResource(R.string.onboarding_language_title),
        subtitle = stringResource(R.string.onboarding_language_subtitle),
        onBack = actions::goBack,
        modifier = modifier,
        footer = { OnboardingPrimaryButton(stringResource(R.string.onboarding_continue), onClick = actions::goNext) },
    ) {
        items(options, key = { it.code }, contentType = { "language" }) { option ->
            OnboardingListRow(
                title = option.nativeName,
                detail = option.localizedName.takeIf { it != option.nativeName },
                isSelected = option.code == state.answers.language,
                showsDivider = option.code != options.last().code,
                onClick = { actions.selectLanguage(option.code) },
            )
        }
    }
}

/** Screen 3: country, with the device's region first and a search field. */
@Composable
internal fun CountryStep(state: OnboardingUiState, actions: OnboardingActions, modifier: Modifier = Modifier) {
    OnboardingStepScaffold(
        step = OnboardingStep.COUNTRY,
        title = stringResource(R.string.onboarding_country_title),
        subtitle = stringResource(R.string.onboarding_country_subtitle),
        onBack = actions::goBack,
        modifier = modifier,
        footer = {
            OnboardingPrimaryButton(
                stringResource(R.string.onboarding_continue),
                onClick = actions::goNext,
                enabled = state.answers.country.isNotEmpty(),
            )
        },
    ) {
        item(key = "search", contentType = "search") { SearchField(state.countryQuery, actions::setCountryQuery) }
        val detected = state.detectedCountry
        if (detected != null && state.countryQuery.isEmpty()) {
            item(key = "detectedLabel", contentType = "label") {
                OnboardingSectionLabel(stringResource(R.string.onboarding_country_detected))
            }
            item(key = "detected", contentType = "country") {
                CountryRow(detected, state.countryName(detected), state.answers.country == detected, false, actions)
            }
        }
        item(key = "allLabel", contentType = "label") { OnboardingSectionLabel(stringResource(R.string.onboarding_country_all)) }
        // Lazy: about 250 rows, composed only as they scroll in.
        items(state.countries, key = { "c-" + it.code }, contentType = { "country" }) { country ->
            CountryRow(country.code, country.name, state.answers.country == country.code, true, actions)
        }
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = OnboardingTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .background(colors.surface, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.secondary, modifier = Modifier.size(20.dp))
        val style = TextStyle(color = colors.ink, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        BasicTextField(
            value = query,
            onValueChange = onChange,
            singleLine = true,
            textStyle = style,
            cursorBrush = SolidColor(colors.accent),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Search,
            ),
            modifier = Modifier.weight(1f),
            decorationBox = { field ->
                Box {
                    if (query.isEmpty()) {
                        Text(stringResource(R.string.onboarding_country_search), style = style.copy(color = colors.secondary))
                    }
                    field()
                }
            },
        )
    }
}

@Composable
private fun CountryRow(code: String, name: String, selected: Boolean, divider: Boolean, actions: OnboardingActions) {
    val colors = OnboardingTheme.colors
    OnboardingListRow(
        title = name,
        isSelected = selected,
        showsDivider = divider,
        onClick = { actions.selectCountry(code) },
    ) {
        Box(
            Modifier
                .size(42.dp)
                .background(if (selected) colors.background else colors.surface, TileShape)
                .clearAndSetSemantics {},
            contentAlignment = Alignment.Center,
        ) {
            Text(OnboardingFlow.flag(code), fontSize = 22.sp)
        }
    }
}

@Preview
@Composable
private fun LanguageStepPreview() {
    Box(Modifier.background(OnboardingTheme.colors.background)) {
        LanguageStep(OnboardingPreviewData.state(OnboardingStep.LANGUAGE), PreviewOnboardingActions)
    }
}

@Preview
@Composable
private fun CountryStepPreview() {
    Box(Modifier.background(OnboardingTheme.colors.background)) {
        CountryStep(OnboardingPreviewData.state(OnboardingStep.COUNTRY), PreviewOnboardingActions)
    }
}
