package com.noor.quran.feature.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.noor.quran.core.design.NoorTheme
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.design.QuranTypography
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.ArabicScript
import com.noor.quran.core.model.ReaderMode
import com.noor.quran.core.model.RevelationPlace
import com.noor.quran.core.model.Surah
import com.noor.quran.core.model.TranslationInfo

/**
 * The surah heading word ("Surah" in Arabic) that iOS draws above every surah
 * as part of the Quran page, in every app language, like a mushaf heading.
 */
private const val SURAH_HEADING = "سورة"

/** The mode picker, the Arabic / Arabic + translation picker and the surah banner (iOS first section). */
@Composable
internal fun ReaderHeader(
    surah: Surah,
    mode: ReaderMode,
    showTranslation: Boolean,
    script: ArabicScript,
    onModeChange: (ReaderMode) -> Unit,
    onShowTranslation: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val arabic = stringResource(R.string.settings_arabic)
    val translation = stringResource(R.string.settings_translation)
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        NoorSegmentedPicker(
            options = listOf(
                ReaderMode.READ to stringResource(R.string.reader_modes_read),
                ReaderMode.AI to stringResource(R.string.reader_modes_ai),
                ReaderMode.MEMORIZE to stringResource(R.string.reader_modes_memorize),
            ),
            selected = mode,
            onSelect = onModeChange,
            modifier = Modifier.padding(vertical = 4.dp),
        )
        NoorSegmentedPicker(
            options = listOf(true to "$arabic + $translation", false to arabic),
            selected = showTranslation,
            onSelect = onShowTranslation,
            modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
        )
        SurahBanner(surah, script, Modifier.padding(top = 4.dp, bottom = 8.dp))
    }
}

/** The framed gold surah banner (iOS `surahBanner`). */
@Composable
internal fun SurahBanner(surah: Surah, script: ArabicScript, modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    val outer = RoundedCornerShape(10.dp)
    val inner = RoundedCornerShape(7.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(outer)
            .background(colors.subtleTint)
            .border(1.4.dp, colors.gold, outer),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .matchParentSize()
                .padding(4.dp)
                .border(0.7.dp, colors.gold.copy(alpha = 0.45f), inner),
        )
        val capsule = RoundedCornerShape(50)
        Text(
            text = "$SURAH_HEADING ${surah.nameArabic}",
            style = QuranTypography.arabic(script, 26),
            color = colors.gold,
            modifier = Modifier
                .padding(vertical = 10.dp)
                .clip(capsule)
                .background(colors.cardBackground)
                .border(1.dp, colors.gold, capsule)
                .padding(horizontal = 28.dp, vertical = 8.dp),
        )
    }
}

/** Translation credit and the previous / next surah links (iOS last section). */
@Composable
internal fun ReaderFooter(
    surah: Surah,
    credit: String,
    translation: TranslationInfo?,
    onNavigateSurah: ((Int) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = NoorThemeTokens.colors
    val uriHandler = LocalUriHandler.current
    Column(modifier) {
        SectionCard(isFirst = true, isLast = onNavigateSurah == null) {
            Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val name = translation?.let { TranslationPickerModel.displayName(it) } ?: credit
                Text(
                    stringResource(R.string.reader_translationCredit, name),
                    style = ReaderType.captionSemibold,
                    color = colors.muted,
                )
                val isLink = credit.startsWith("https://") || credit.startsWith("http://")
                Text(
                    text = credit,
                    style = ReaderType.caption,
                    color = if (isLink) colors.accent else colors.muted,
                    modifier = if (isLink) Modifier.clickable { runCatching { uriHandler.openUri(credit) } } else Modifier,
                )
            }
        }
        if (onNavigateSurah != null) {
            SectionCard(isFirst = false, isLast = true) {
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (surah.number > 1) {
                        NavLink(
                            text = stringResource(R.string.reader_previousSurah),
                            leading = true,
                            onClick = { onNavigateSurah(surah.number - 1) },
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    if (surah.number < Surah.COUNT) {
                        NavLink(
                            text = stringResource(R.string.reader_nextSurah),
                            leading = false,
                            onClick = { onNavigateSurah(surah.number + 1) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavLink(text: String, leading: Boolean, onClick: () -> Unit) {
    val colors = NoorThemeTokens.colors
    Row(
        Modifier.clip(RoundedCornerShape(6.dp)).clickable(role = Role.Button, onClick = onClick).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (leading) Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, tint = colors.accent, modifier = Modifier.size(18.dp))
        Text(text, style = ReaderType.subheadlineMedium, color = colors.accent)
        if (!leading) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.accent, modifier = Modifier.size(18.dp))
    }
}

@Preview
@Composable
private fun HeaderPreview() {
    NoorTheme {
        ReaderHeader(
            surah = Surah(112, "al-ikhlas", "Al-Ikhlas", "The Sincerity", "الإخلاص", 4, 30, RevelationPlace.MECCAN),
            mode = ReaderMode.READ,
            showTranslation = true,
            script = ArabicScript.UTHMANI,
            onModeChange = {},
            onShowTranslation = {},
        )
    }
}
