package com.noor.quran.feature.reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.design.QuranTypography
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.ArabicScript
import com.noor.quran.core.model.Surah

/** Verse Flow's searchable surah list (iOS `surahPickerSheet`). Filtering happens in the view model. */
@Composable
internal fun SurahPickerSheet(
    surahs: List<Surah>,
    query: String,
    onQueryChange: (String) -> Unit,
    onPick: (Surah) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = NoorThemeTokens.colors
    NoorSheet(
        title = stringResource(R.string.surahs_title),
        closeLabel = stringResource(R.string.settings_close),
        onDismiss = onDismiss,
        closeAtStart = true,
        fullHeight = true,
    ) {
        SearchField(value = query, onValueChange = onQueryChange, placeholder = stringResource(R.string.surahs_title))
        LazyColumn(Modifier.fillMaxSize()) {
            itemsIndexed(surahs, key = { _, s -> s.number }, contentType = { _, _ -> "surah" }) { index, surah ->
                SectionCard(isFirst = index == 0, isLast = index == surahs.lastIndex) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onPick(surah) }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            "${surah.number}.",
                            style = ReaderType.subheadline.copy(fontFeatureSettings = ReaderType.TABULAR),
                            color = colors.muted,
                        )
                        Text(surah.nameTransliterated, style = ReaderType.body, color = colors.text, modifier = Modifier.weight(1f))
                        Text(surah.nameArabic, style = QuranTypography.arabic(ArabicScript.UTHMANI, 18), color = colors.muted)
                    }
                }
            }
            item(key = "end", contentType = "spacer") { Spacer(Modifier.size(24.dp)) }
        }
    }
}
