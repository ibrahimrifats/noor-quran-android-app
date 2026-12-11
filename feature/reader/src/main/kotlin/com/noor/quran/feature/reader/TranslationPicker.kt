package com.noor.quran.feature.reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noor.quran.core.data.ports.TranslationCatalog
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.i18n.R
import com.noor.quran.core.settings.SettingsStore
import kotlinx.coroutines.launch

/** Searchable list of every translation grouped by language (iOS `TranslationPicker`). */
@Composable
internal fun TranslationPicker(
    catalog: TranslationCatalog,
    settings: SettingsStore,
    languageCode: String,
    onDismiss: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val model = remember(catalog, settings, languageCode, locale) {
        TranslationPickerModel(catalog, settings, languageCode, locale)
    }
    val state by model.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    LaunchedEffect(model) { model.load() }
    val colors = NoorThemeTokens.colors

    NoorSheet(
        title = stringResource(R.string.settings_translations),
        closeLabel = stringResource(R.string.settings_close),
        onDismiss = onDismiss,
        closeAtStart = true,
        fullHeight = true,
    ) {
        SearchField(
            value = state.query,
            onValueChange = model::setQuery,
            placeholder = stringResource(R.string.settings_translationSearch),
        )
        when {
            state.isLoading && state.allTranslations.isEmpty() -> Box(
                Modifier.fillMaxWidth().heightIn(min = 240.dp),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator(color = colors.accent) }
            state.groups.isEmpty() -> Box(Modifier.heightIn(min = 280.dp)) {
                ContentUnavailable(
                    title = stringResource(R.string.settings_translationEmpty),
                    description = null,
                    icon = Icons.Filled.Search,
                )
            }
            else -> LazyColumn(Modifier.fillMaxSize()) {
                state.groups.forEach { group ->
                    item(key = "h-${group.languageCode}", contentType = "header") { SectionHeader(group.languageName) }
                    itemsIndexed(group.translations, key = { _, info -> info.id }, contentType = { _, _ -> "row" }) { index, info ->
                        SectionCard(isFirst = index == 0, isLast = index == group.translations.lastIndex) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        scope.launch {
                                            model.select(info)
                                            onDismiss()
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(TranslationPickerModel.displayName(info), style = ReaderType.body, color = colors.text)
                                    Text(
                                        info.sourceUrl,
                                        style = ReaderType.caption2,
                                        color = colors.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (state.selectedId == info.id) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = colors.accent)
                                }
                            }
                        }
                    }
                }
                item(key = "end", contentType = "spacer") { Spacer(Modifier.size(24.dp)) }
            }
        }
    }
}

/** iOS `.searchable` field under the sheet's title. */
@Composable
internal fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val colors = NoorThemeTokens.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        placeholder = { Text(placeholder, color = colors.muted) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = colors.muted) },
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surfaceSecondary,
            unfocusedContainerColor = colors.surfaceSecondary,
            focusedBorderColor = colors.surfaceSecondary,
            unfocusedBorderColor = colors.surfaceSecondary,
            cursorColor = colors.accent,
            focusedTextColor = colors.text,
            unfocusedTextColor = colors.text,
        ),
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    )
}
