package com.noor.quran.feature.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.quran.core.design.NoorTheme
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.i18n.R
import kotlin.math.roundToInt

/** Verse Flow's floating top bar: back, random ayah, translation language and the surah picker (iOS `topFloatingBar`). */
@Composable
internal fun FlowTopBar(
    surahName: String,
    activeAyah: Int,
    languageLabel: String,
    embeddedInTab: Boolean,
    onBack: () -> Unit,
    onRandom: () -> Unit,
    onTranslation: () -> Unit,
    onSurah: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoorThemeTokens.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!embeddedInTab) {
            GlassGlyph(
                icon = Icons.AutoMirrored.Filled.ArrowBackIos,
                tint = colors.text,
                contentDescription = stringResource(R.string.onboarding_back),
                onClick = onBack,
                size = 36,
            )
        }
        // Random ayah: no label key exists yet (see the port report).
        GlassGlyph(icon = Icons.Filled.Casino, tint = colors.text, contentDescription = null, onClick = onRandom, size = 36)
        GlassCapsule(onClick = onTranslation) {
            Text(languageLabel, style = ReaderType.captionBold, color = colors.text)
        }
        Spacer(Modifier.weight(1f))
        GlassCapsule(onClick = onSurah) {
            Text(
                "$surahName $activeAyah",
                style = ReaderType.subheadlineSemibold,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = colors.text, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun GlassCapsule(onClick: () -> Unit, content: @Composable () -> Unit) {
    val colors = NoorThemeTokens.colors
    Row(
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(50))
            .background(colors.cardBackground.copy(alpha = 0.72f))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

/** The thin progress ticks on the leading edge (iOS `leadingScrubber`); decorative, so hidden from talkback. */
@Composable
internal fun LeadingScrubber(current: Int, total: Int, modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    val maxTicks = minOf(total, 28)
    val activeTick = if (maxTicks > 1 && total > 1) {
        ((current - 1).toDouble() / (total - 1) * (maxTicks - 1)).roundToInt()
    } else {
        0
    }
    val small = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = ReaderType.TABULAR)
    Column(
        modifier = modifier.padding(start = 8.dp).clearAndSetSemantics {},
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("1", style = small, color = colors.muted.copy(alpha = 0.6f))
        repeat(maxTicks) { index ->
            val active = index == activeTick
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .width(if (active) 4.dp else 2.dp)
                        .height(if (active) 16.dp else 6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (active) colors.accent else colors.muted.copy(alpha = 0.28f)),
                )
                if (active) {
                    Text(
                        "$current",
                        style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = ReaderType.TABULAR),
                        color = colors.accent,
                    )
                }
            }
        }
        Text("$total", style = small, color = colors.muted.copy(alpha = 0.6f))
    }
}

@Preview
@Composable
private fun TopBarPreview() {
    NoorTheme {
        FlowTopBar("Al-Ikhlas", 2, "EN", embeddedInTab = false, onBack = {}, onRandom = {}, onTranslation = {}, onSurah = {})
    }
}

@Preview(heightDp = 400)
@Composable
private fun ScrubberPreview() {
    NoorTheme { LeadingScrubber(current = 120, total = 286) }
}
