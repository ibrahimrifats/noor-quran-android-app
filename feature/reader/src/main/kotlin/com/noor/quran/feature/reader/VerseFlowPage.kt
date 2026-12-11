package com.noor.quran.feature.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.quran.core.design.NoorTheme
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.design.QuranTypography
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.ArabicScript
import com.noor.quran.core.model.AyahText
import com.noor.quran.core.model.ReaderSettings
import com.noor.quran.core.model.RevelationPlace
import com.noor.quran.core.model.Surah

/** What the side rail of one page shows and does. */
internal class VersePageActions(
    val isLiked: Boolean,
    val isSaved: Boolean,
    val audioButton: AyahAudioButton?,
    val hasTafseer: Boolean,
    val hasListReader: Boolean,
    val onLike: () -> Unit,
    val onBookmark: () -> Unit,
    val onShare: () -> Unit,
    val onPlay: () -> Unit,
    val onTafseer: () -> Unit,
    val onSettings: () -> Unit,
    val onListReader: () -> Unit,
)

/**
 * One full-height Verse Flow page (iOS `versePage`): the ayah centred, and
 * the trailing action rail. Long ayat scroll inside the page instead of
 * being clipped at large font sizes.
 */
@Composable
internal fun VersePage(
    surah: Surah,
    row: AyahDisplay,
    settings: ReaderSettings,
    script: ArabicScript,
    actions: VersePageActions,
    modifier: Modifier = Modifier,
) {
    val colors = NoorThemeTokens.colors
    BoxWithConstraints(modifier.fillMaxSize()) {
        val pageHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = pageHeight)
                .padding(start = 22.dp, end = 42.dp, top = 90.dp, bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "${surah.number}:${row.number}",
                style = ReaderType.captionSemibold.copy(fontFeatureSettings = ReaderType.TABULAR),
                color = colors.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(colors.subtleTint)
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            )
            if (settings.showArabic) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = row.arabicText,
                        style = QuranTypography.arabic(script, maxOf(26, settings.effectiveArabicFontSize)),
                        color = colors.text,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp),
                    )
                }
            }
            val translit = row.ayahWords?.joinedTransliteration
            if (settings.showTransliteration && !translit.isNullOrEmpty()) {
                Text(
                    translit,
                    style = ReaderType.subheadlineItalic,
                    color = colors.accent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 36.dp),
                )
            }
            if (settings.showTranslation && row.ayah.translation.isNotEmpty()) {
                val size = maxOf(16, settings.effectiveTranslationFontSize)
                Text(
                    row.ayah.translation,
                    style = QuranTypography.translation(size).copy(fontFamily = FontFamily.Serif, lineHeight = (size + 8).sp),
                    color = colors.text.copy(alpha = 0.86f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 36.dp),
                )
            }
            Text(
                "${surah.nameTransliterated} · ${surah.nameArabic}",
                style = ReaderType.footnoteMedium,
                color = colors.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        ActionRail(actions, row.number, Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 44.dp))
    }
}

@Composable
private fun ActionRail(actions: VersePageActions, ayah: Int, modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    var menuOpen by remember { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(18.dp)) {
        // Like: the app has no "like" label yet (see the port report); the icon state carries the meaning.
        GlassGlyph(
            icon = if (actions.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            tint = if (actions.isLiked) colors.bad else colors.text,
            contentDescription = null,
            onClick = actions.onLike,
        )
        GlassGlyph(
            icon = if (actions.isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
            tint = if (actions.isSaved) colors.accent else colors.text,
            contentDescription = stringResource(if (actions.isSaved) R.string.ayahMenu_removeBookmark else R.string.ayahMenu_bookmark),
            onClick = actions.onBookmark,
        )
        if (actions.audioButton != null) {
            val playing = actions.audioButton == AyahAudioButton.PAUSE
            GlassGlyph(
                icon = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                tint = if (actions.audioButton == AyahAudioButton.FAILED) colors.bad else colors.text,
                contentDescription = stringResource(if (playing) R.string.reader_stopAyah else R.string.reader_playAyah, ayah.toString()),
                loading = actions.audioButton == AyahAudioButton.LOADING,
                onClick = actions.onPlay,
            )
        }
        GlassGlyph(
            icon = Icons.AutoMirrored.Outlined.Send,
            tint = colors.text,
            contentDescription = stringResource(R.string.ayahMenu_share),
            onClick = actions.onShare,
        )
        Box {
            GlassGlyph(
                icon = Icons.Filled.MoreHoriz,
                tint = colors.text,
                contentDescription = stringResource(R.string.dashboard_more),
                onClick = { menuOpen = true },
            )
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                if (actions.hasTafseer) {
                    MenuItem(stringResource(R.string.ayahMenu_tafseer), Icons.Filled.Book) {
                        menuOpen = false
                        actions.onTafseer()
                    }
                }
                MenuItem(stringResource(R.string.reader_settings), Icons.Outlined.Settings) {
                    menuOpen = false
                    actions.onSettings()
                }
                if (actions.hasListReader) {
                    MenuItem(stringResource(R.string.reader_views_list), Icons.AutoMirrored.Filled.List) {
                        menuOpen = false
                        actions.onListReader()
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuItem(text: String, icon: ImageVector, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        onClick = onClick,
    )
}

/** iOS `actionGlyph`: a 44 dp frosted circle with a thin outline. */
@Composable
internal fun GlassGlyph(
    icon: ImageVector,
    tint: Color,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Int = 44,
    loading: Boolean = false,
) {
    val colors = NoorThemeTokens.colors
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(colors.cardBackground.copy(alpha = 0.72f))
            .border(0.5.dp, colors.text.copy(alpha = 0.08f), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(color = colors.muted, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        } else {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size((size * 0.5f).dp))
        }
    }
}

@Preview(heightDp = 640)
@Composable
private fun VersePagePreview() {
    NoorTheme {
        VersePage(
            surah = Surah(112, "al-ikhlas", "Al-Ikhlas", "The Sincerity", "الإخلاص", 4, 30, RevelationPlace.MECCAN),
            row = AyahDisplay(
                ayah = AyahText(1, "قُلْ هُوَ ٱللَّهُ أَحَدٌ", "Say, He is Allah, [who is] One"),
                arabicText = "قُلْ هُوَ ٱللَّهُ أَحَدٌ",
                words = emptyList(),
                ayahWords = null,
            ),
            settings = ReaderSettings.DEFAULT,
            script = ArabicScript.UTHMANI,
            actions = VersePageActions(
                isLiked = true, isSaved = false, audioButton = AyahAudioButton.PLAY, hasTafseer = true,
                hasListReader = true, onLike = {}, onBookmark = {}, onShare = {}, onPlay = {}, onTafseer = {},
                onSettings = {}, onListReader = {},
            ),
        )
    }
}
