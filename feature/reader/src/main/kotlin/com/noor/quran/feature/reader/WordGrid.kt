package com.noor.quran.feature.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.noor.quran.core.design.NoorTheme
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.design.QuranTypography
import com.noor.quran.core.model.ArabicScript
import com.noor.quran.core.model.WordItem

/**
 * Arabic words flowing right to left and wrapping, each with its optional
 * transliteration and meaning underneath (iOS `WordGrid`). The flow is always
 * right to left, whatever the app's language.
 */
@Composable
internal fun WordGrid(
    words: List<WordItem>,
    script: ArabicScript,
    arabicFontSize: Int,
    showTransliteration: Boolean,
    showGloss: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = NoorThemeTokens.colors
    val arabicStyle = QuranTypography.arabic(script, arabicFontSize) // once per row, not per word
    val tileShape = RoundedCornerShape(8.dp)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        FlowRow(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            words.forEach { item ->
                Column(
                    modifier = Modifier
                        .width(IntrinsicSize.Max)
                        .clip(tileShape)
                        .background(if (item.isMarked) colors.warn.copy(alpha = 0.12f) else colors.subtleTint.copy(alpha = 0.45f))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(item.arabic, style = arabicStyle, color = colors.text, maxLines = 1, softWrap = false)
                    if (item.isMarked) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(colors.warn),
                        )
                    }
                    val translit = item.transliteration
                    if (showTransliteration && !translit.isNullOrEmpty()) {
                        Text(translit, style = ReaderType.caption2, color = colors.accent, maxLines = 1)
                    }
                    val gloss = item.gloss
                    if (showGloss && !gloss.isNullOrEmpty()) {
                        Text(
                            gloss,
                            style = ReaderType.caption2,
                            color = colors.muted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 110.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Joins the words with their word-by-word data (iOS `AyahRow.buildWordItems`). */
internal fun buildWordItems(
    arabicWords: List<String>,
    ayahWords: com.noor.quran.core.model.AyahWords?,
    markedWords: Set<Int>,
): List<WordItem> = arabicWords.mapIndexed { index, word ->
    WordItem(
        index = index,
        arabic = word,
        transliteration = ayahWords?.transliterations?.getOrNull(index),
        gloss = ayahWords?.glosses?.getOrNull(index),
        isMarked = index in markedWords,
    )
}

@Preview
@Composable
private fun WordGridPreview() {
    NoorTheme {
        WordGrid(
            words = listOf(
                WordItem(0, "قُلْ", "qul", "Say"),
                WordItem(1, "هُوَ", "huwa", "He", isMarked = true),
                WordItem(2, "ٱللَّهُ", "l-lahu", "Allah"),
                WordItem(3, "أَحَدٌ", "aḥadun", "the One"),
            ),
            script = ArabicScript.UTHMANI,
            arabicFontSize = 24,
            showTransliteration = true,
            showGloss = true,
        )
    }
}
