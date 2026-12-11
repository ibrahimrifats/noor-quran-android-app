package com.noor.quran.feature.reader

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.noor.quran.core.design.NoorTheme
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.design.QuranTypography
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.ArabicScript
import com.noor.quran.core.model.AyahText
import com.noor.quran.core.model.ReaderSettings

/**
 * One ayah (iOS `AyahRow`): number badge, Arabic (or the word grid),
 * transliteration, translation, footnotes, Memorize peek/hide, and an action
 * row with play (Android task 010) and tafseer.
 */
@Composable
internal fun AyahRow(
    surahNumber: Int,
    row: AyahDisplay,
    arabicWords: List<String>,
    settings: ReaderSettings,
    script: ArabicScript,
    modifier: Modifier = Modifier,
    isMasked: Boolean = false,
    isFocused: Boolean = false,
    markedWords: Set<Int> = emptySet(),
    audioButton: AyahAudioButton? = null,
    onTogglePeek: (() -> Unit)? = null,
    onOpenTafseer: (() -> Unit)? = null,
    onFocus: (() -> Unit)? = null,
    onTogglePlay: (() -> Unit)? = null,
) {
    val colors = NoorThemeTokens.colors
    val noRipple = remember { MutableInteractionSource() }
    val horizontal by animateDpAsState(if (isFocused) 10.dp else 0.dp, label = "focusPadding")
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(1.5.dp, if (isFocused) colors.accent else Color.Transparent, RoundedCornerShape(12.dp))
            .clickable(interactionSource = noRipple, indication = null, enabled = onFocus != null) { onFocus?.invoke() }
            .padding(vertical = 12.dp, horizontal = horizontal),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AyahHeader(surahNumber, row.number, isMasked, onTogglePeek)

        if (settings.showArabic) {
            val maskAlpha by animateFloatAsState(if (isMasked) 0.35f else 1f, tween(200), label = "mask")
            val maskBlur by animateDpAsState(if (isMasked) 12.dp else 0.dp, tween(200), label = "blur")
            val useWordGrid = arabicWords.isNotEmpty() &&
                ((settings.showWordByWord && row.ayahWords != null) || markedWords.isNotEmpty())
            val tapArabic = onTogglePeek ?: onFocus
            val arabicModifier = Modifier
                .fillMaxWidth()
                .blur(maskBlur)
                .alpha(maskAlpha)
                .clickable(interactionSource = noRipple, indication = null, enabled = tapArabic != null) {
                    tapArabic?.invoke()
                }
            if (useWordGrid) {
                val items = remember(arabicWords, row.ayahWords, markedWords, settings.showWordByWord) {
                    buildWordItems(arabicWords, if (settings.showWordByWord) row.ayahWords else null, markedWords)
                }
                WordGrid(
                    words = items,
                    script = script,
                    arabicFontSize = settings.effectiveArabicFontSize,
                    showTransliteration = settings.showWordByWord && settings.showTransliteration,
                    showGloss = settings.showWordByWord,
                    modifier = arabicModifier,
                )
            } else {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = row.arabicText,
                        style = QuranTypography.arabic(script, settings.effectiveArabicFontSize),
                        color = colors.text,
                        textAlign = TextAlign.Start,
                        modifier = arabicModifier,
                    )
                }
            }
        }

        val translit = row.ayahWords?.joinedTransliteration
        if (settings.showTransliteration && !settings.showWordByWord && !translit.isNullOrEmpty()) {
            Text(translit, style = ReaderType.subheadlineItalic, color = colors.accent, modifier = Modifier.fillMaxWidth())
        }

        if (settings.showTranslation && row.ayah.translation.isNotEmpty()) {
            Text(
                text = row.ayah.translation,
                style = QuranTypography.translation(settings.effectiveTranslationFontSize),
                color = colors.text.copy(alpha = 0.9f),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        val footnotes = row.ayah.footnotes
        if (settings.showTranslation && !footnotes.isNullOrEmpty()) {
            Text(
                text = footnotes,
                style = ReaderType.caption,
                color = colors.muted,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.groupedBackground)
                    .padding(10.dp),
            )
        }

        if (onOpenTafseer != null || onTogglePlay != null) {
            AyahActions(row.number, audioButton, onTogglePlay, onOpenTafseer)
        }
    }
}

@Composable
private fun AyahHeader(surahNumber: Int, ayah: Int, isMasked: Boolean, onTogglePeek: (() -> Unit)?) {
    val colors = NoorThemeTokens.colors
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$surahNumber:$ayah",
            style = ReaderType.captionSemibold.copy(fontFeatureSettings = ReaderType.TABULAR),
            color = colors.accent,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(colors.subtleTint)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
        Spacer(Modifier.weight(1f))
        if (onTogglePeek != null) {
            LabelButton(
                icon = if (isMasked) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                text = stringResource(if (isMasked) R.string.reader_peek else R.string.reader_hide),
                tint = colors.accent,
                onClick = onTogglePeek,
            )
        }
    }
}

@Composable
private fun AyahActions(
    ayah: Int,
    audioButton: AyahAudioButton?,
    onTogglePlay: (() -> Unit)?,
    onOpenTafseer: (() -> Unit)?,
) {
    val colors = NoorThemeTokens.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 2.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onTogglePlay != null) {
                val playing = audioButton == AyahAudioButton.PAUSE
                if (audioButton == AyahAudioButton.LOADING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = colors.muted,
                    )
                } else {
                    LabelButton(
                        icon = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        text = null,
                        contentDescription = stringResource(
                            if (playing) R.string.reader_stopAyah else R.string.reader_playAyah,
                            ayah.toString(),
                        ),
                        tint = if (playing) colors.accent else colors.muted,
                        onClick = onTogglePlay,
                    )
                }
            }
            if (onOpenTafseer != null) {
                LabelButton(
                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                    text = stringResource(R.string.tafseer_title),
                    tint = colors.muted,
                    onClick = onOpenTafseer,
                )
            }
        }
        if (audioButton == AyahAudioButton.FAILED) {
            Text(stringResource(R.string.reader_audioError), style = ReaderType.caption, color = colors.bad)
        }
    }
}

/** iOS `Label` in a plain button: small icon and caption text in one tint. */
@Composable
internal fun LabelButton(
    icon: ImageVector,
    text: String?,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(16.dp))
        if (text != null) Text(text, style = ReaderType.captionMedium, color = tint)
    }
}

@Preview
@Composable
private fun AyahRowPreview() {
    NoorTheme {
        AyahRow(
            surahNumber = 112,
            row = AyahDisplay(
                ayah = AyahText(1, "قُلْ هُوَ ٱللَّهُ أَحَدٌ", "Say, He is Allah, [who is] One"),
                arabicText = "قُلْ هُوَ ٱللَّهُ أَحَدٌ",
                words = emptyList(),
                ayahWords = null,
            ),
            arabicWords = emptyList(),
            settings = ReaderSettings.DEFAULT,
            script = ArabicScript.UTHMANI,
            audioButton = AyahAudioButton.PLAY,
            onOpenTafseer = {},
            onTogglePlay = {},
        )
    }
}
