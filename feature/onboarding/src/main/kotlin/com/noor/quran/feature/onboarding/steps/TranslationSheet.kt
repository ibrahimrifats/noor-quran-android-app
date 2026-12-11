package com.noor.quran.feature.onboarding.steps

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.quran.core.design.OnboardingTheme
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.TranslationInfo
import com.noor.quran.feature.onboarding.Hairline
import com.noor.quran.feature.onboarding.OnboardingFlow
import com.noor.quran.feature.onboarding.OnboardingLocales
import com.noor.quran.feature.onboarding.OnboardingSectionLabel
import java.text.Collator

internal data class TranslationGroup(val code: String, val name: String, val items: List<TranslationInfo>)

/**
 * Translations grouped by language, the reader's language first, the rest by
 * name. A query matches a language name (whole group) or a translation name.
 * O(n log n) in the number of translations.
 */
internal fun translationGroups(all: List<TranslationInfo>, uiLanguage: String, query: String): List<TranslationGroup> {
    val trimmed = query.trim()
    val collator = Collator.getInstance(OnboardingLocales.locale(uiLanguage))
    return all.groupBy { it.languageCode }
        .mapNotNull { (code, items) ->
            val name = OnboardingLocales.languageName(code, uiLanguage)
            val matching = if (trimmed.isEmpty() || name.contains(trimmed, ignoreCase = true)) {
                items
            } else {
                items.filter { OnboardingFlow.translationName(it.id).contains(trimmed, ignoreCase = true) }
            }
            matching.takeIf { it.isNotEmpty() }?.let { TranslationGroup(code, name, it) }
        }
        .sortedWith { a, b ->
            when {
                a.code == uiLanguage -> -1
                b.code == uiLanguage -> 1
                else -> collator.compare(a.name, b.name)
            }
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TranslationSheet(
    translations: List<TranslationInfo>,
    uiLanguage: String,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = OnboardingTheme.colors
    var query by rememberSaveable { mutableStateOf("") }
    val groups = remember(translations, uiLanguage, query) { translationGroups(translations, uiLanguage, query) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(),
        containerColor = colors.background,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                stringResource(R.string.onboarding_style_translation),
                color = colors.ink,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).semantics { heading() },
            )
            SheetSearch(query, onChange = { query = it }, modifier = Modifier.padding(horizontal = 20.dp))
            LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
                groups.forEach { group ->
                    item(key = "h-" + group.code, contentType = "header") { OnboardingSectionLabel(group.name) }
                    items(group.items, key = { it.id }, contentType = { "translation" }) { info ->
                        val selected = info.id == selectedId
                        Column(
                            Modifier.selectable(selected = selected, role = Role.RadioButton) {
                                onSelect(info.id)
                                onDismiss()
                            },
                        ) {
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(vertical = 10.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    OnboardingFlow.translationName(info.id),
                                    color = colors.ink,
                                    fontSize = 16.sp,
                                    modifier = Modifier.weight(1f),
                                )
                                if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.accent)
                            }
                            Hairline()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetSearch(query: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = OnboardingTheme.colors
    val style = TextStyle(color = colors.ink, fontSize = 16.sp, fontWeight = FontWeight.Medium)
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .background(colors.surface, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.secondary, modifier = Modifier.size(18.dp))
        BasicTextField(
            value = query,
            onValueChange = onChange,
            singleLine = true,
            textStyle = style,
            cursorBrush = SolidColor(colors.accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            modifier = Modifier.weight(1f),
            decorationBox = { field ->
                Box {
                    if (query.isEmpty()) Text(stringResource(R.string.hero_searchAction), style = style.copy(color = colors.secondary))
                    field()
                }
            },
        )
    }
}
