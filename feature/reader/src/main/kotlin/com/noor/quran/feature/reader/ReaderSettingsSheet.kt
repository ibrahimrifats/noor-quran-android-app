package com.noor.quran.feature.reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.ArabicScript
import com.noor.quran.core.model.ReaderSettings
import kotlin.math.roundToInt

/**
 * The reading display options, applied live (iOS `ReaderSettingsSheet`).
 * Public so Profile's "Reading text" row opens the same sheet with a
 * [ReaderViewModel] of its own (iOS uses one for surah 1).
 */
@Composable
public fun ReaderSettingsSheet(
    viewModel: ReaderViewModel,
    onDismiss: () -> Unit,
) {
    LaunchedEffect(viewModel) { viewModel.ensureLoaded() }
    ReaderSettingsSheet(model = viewModel.content, onDismiss = onDismiss)
}

@Composable
internal fun ReaderSettingsSheet(model: ReaderContentModel, onDismiss: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    var showTranslationPicker by rememberSaveable { mutableStateOf(false) }
    val settings = state.settings
    val update = model::updateSettings

    NoorSheet(
        title = stringResource(R.string.settings_title),
        closeLabel = stringResource(R.string.settings_close),
        onDismiss = onDismiss,
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            SectionHeader(stringResource(R.string.settings_content))
            ToggleRow(stringResource(R.string.settings_arabic), settings.showArabic, isFirst = true) { on ->
                update { it.copy(showArabic = on) }
            }
            ToggleRow(stringResource(R.string.settings_translation), settings.showTranslation) { on ->
                update { it.copy(showTranslation = on) }
            }
            ToggleRow(stringResource(R.string.settings_transliteration), settings.showTransliteration) { on ->
                update { it.copy(showTransliteration = on) }
            }
            ToggleRow(stringResource(R.string.settings_wordByWord), settings.showWordByWord, isLast = true) { on ->
                update { it.copy(showWordByWord = on) }
            }

            SectionHeader(stringResource(R.string.settings_translations))
            TranslationRow(state, isLast = state.availableGlossLanguages.isEmpty()) { showTranslationPicker = true }
            if (state.availableGlossLanguages.isNotEmpty()) {
                GlossLanguageRow(
                    languages = state.availableGlossLanguages,
                    selected = settings.wordByWordLanguage(model.languageCode),
                    onSelect = { code ->
                        val lang = model.languageCode
                        update { s ->
                            val map = if (code == null) s.wordByWordByLanguage - lang else s.wordByWordByLanguage + (lang to code)
                            s.copy(wordByWordByLanguage = map)
                        }
                    },
                )
            }

            SectionHeader(stringResource(R.string.settings_font))
            FontSection(settings, state.script, update)

            Spacer(Modifier.size(16.dp))
            SectionCard(isFirst = true, isLast = true) {
                Text(
                    text = stringResource(R.string.settings_reset),
                    style = ReaderType.body,
                    color = NoorThemeTokens.colors.bad,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { update(::resetDisplay) }
                        .padding(vertical = 12.dp),
                )
            }
        }
    }

    if (showTranslationPicker) {
        TranslationPicker(
            catalog = model.translations,
            settings = model.settingsStore,
            languageCode = model.languageCode,
            onDismiss = { showTranslationPicker = false },
        )
    }
}

/** iOS "Reset to defaults": display options only, never the language or onboarding. */
internal fun resetDisplay(s: ReaderSettings): ReaderSettings = s.copy(
    showArabic = true,
    showTranslation = true,
    showTransliteration = false,
    showWordByWord = false,
    arabicScript = null,
    arabicFontSize = null,
    translationFontSize = null,
)

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    onChange: (Boolean) -> Unit,
) {
    val colors = NoorThemeTokens.colors
    SectionCard(isFirst = isFirst, isLast = isLast) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Switch) { onChange(!checked) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = ReaderType.body, color = colors.text, modifier = Modifier.weight(1f))
            Switch(
                checked = checked,
                onCheckedChange = onChange,
                colors = SwitchDefaults.colors(checkedTrackColor = colors.accent, checkedThumbColor = colors.onAccent),
            )
        }
    }
}

@Composable
private fun TranslationRow(state: ReaderUiState, isLast: Boolean, onClick: () -> Unit) {
    val colors = NoorThemeTokens.colors
    SectionCard(isFirst = true, isLast = isLast) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.settings_translationChange), style = ReaderType.body, color = colors.text, modifier = Modifier.weight(1f))
            state.currentTranslation?.let {
                Text(TranslationPickerModel.displayName(it), style = ReaderType.body, color = colors.muted)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.line)
        }
    }
}

@Composable
private fun GlossLanguageRow(languages: List<String>, selected: String?, onSelect: (String?) -> Unit) {
    val colors = NoorThemeTokens.colors
    val locale = LocalConfiguration.current.locales[0]
    var open by remember { mutableStateOf(false) }
    val defaultLabel = stringResource(R.string.settings_wordByWordDefault)
    val name: (String) -> String = { TranslationPickerModel.languageName(it, locale) }
    SectionCard(isFirst = false, isLast = true) {
        Box {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.DropdownList) { open = true },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.settings_wordByWordLanguage), style = ReaderType.body, color = colors.text, modifier = Modifier.weight(1f))
                Text(selected?.let(name) ?: defaultLabel, style = ReaderType.body, color = colors.muted, maxLines = 1)
                Icon(Icons.Filled.UnfoldMore, contentDescription = null, tint = colors.muted, modifier = Modifier.size(16.dp))
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                DropdownMenuItem(text = { Text(defaultLabel) }, onClick = { open = false; onSelect(null) })
                languages.forEach { code ->
                    DropdownMenuItem(text = { Text(name(code)) }, onClick = { open = false; onSelect(code) })
                }
            }
        }
    }
}

@Composable
private fun FontSection(
    settings: ReaderSettings,
    script: ArabicScript,
    update: ((ReaderSettings) -> ReaderSettings) -> Unit,
) {
    SectionCard(isFirst = true, isLast = false) {
        NoorSegmentedPicker(
            options = listOf(
                ArabicScript.UTHMANI to stringResource(R.string.settings_scriptNames_uthmani),
                ArabicScript.INDOPAK to stringResource(R.string.settings_scriptNames_indopak),
            ),
            selected = script,
            onSelect = { chosen -> update { it.copy(arabicScript = chosen) } },
            modifier = Modifier.padding(vertical = 10.dp),
        )
    }
    SectionCard(isFirst = false, isLast = false) {
        SizeSlider(
            label = stringResource(R.string.settings_arabicFontSize, settings.effectiveArabicFontSize.toString()),
            value = settings.effectiveArabicFontSize,
            range = ReaderSettings.ARABIC_SIZE_RANGE,
            step = 2,
            onChange = { size -> update { it.copy(arabicFontSize = size) } },
        )
    }
    SectionCard(isFirst = false, isLast = true) {
        SizeSlider(
            label = stringResource(R.string.settings_translationFontSize, settings.effectiveTranslationFontSize.toString()),
            value = settings.effectiveTranslationFontSize,
            range = ReaderSettings.TRANSLATION_SIZE_RANGE,
            step = 1,
            onChange = { size -> update { it.copy(translationFontSize = size) } },
        )
    }
}

@Composable
private fun SizeSlider(label: String, value: Int, range: IntRange, step: Int, onChange: (Int) -> Unit) {
    val colors = NoorThemeTokens.colors
    Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = ReaderType.body, color = colors.text)
        Slider(
            value = value.toFloat(),
            onValueChange = { raw ->
                val snapped = (((raw - range.first) / step).roundToInt() * step + range.first).coerceIn(range)
                if (snapped != value) onChange(snapped)
            },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = (range.last - range.first) / step - 1,
            colors = SliderDefaults.colors(thumbColor = colors.cardBackground, activeTrackColor = colors.accent),
        )
    }
}
