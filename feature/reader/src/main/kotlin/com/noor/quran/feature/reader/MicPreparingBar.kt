package com.noor.quran.feature.reader

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.layout
import com.noor.quran.core.design.WaterFill
import com.noor.quran.core.design.NoorTheme
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.ReaderMode
import kotlinx.coroutines.delay

private const val TICK_MS = 200L
private const val TIP_INTERVAL_MS = 4_000L
private const val SLOW_OPEN_MS = 1_200L
private val TIPS = listOf(R.string.mic_preparingTips_0, R.string.mic_preparingTips_1, R.string.mic_preparingTips_2)

/**
 * The dock while the AI model gets ready (iOS `MicPreparingBar`):
 * - downloading ([progress] not null): blue water fills the dock along the
 *   [SetupProgress] curve, and a tip rotates every 4 s
 * - opening a model already on the device ([progress] null): the dock keeps
 *   its usual text, and says "Getting AI ready…" only after 1.2 s
 */
@Composable
internal fun MicPreparingBar(
    mode: ReaderMode,
    progress: Float?,
    modifier: Modifier = Modifier,
) {
    val appearedAt = remember { System.currentTimeMillis() }
    val tracker = remember { SetupProgressTracker() }
    var now by remember { mutableLongStateOf(appearedAt) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(TICK_MS)
            now = System.currentTimeMillis()
        }
    }
    if (progress != null) {
        val percent = tracker.percent(progress.toDouble(), now)
        val tip = ((now - appearedAt) / TIP_INTERVAL_MS % TIPS.size).toInt()
        Downloading(percent, tip, modifier)
    } else {
        Opening(mode, isSlow = now - appearedAt > SLOW_OPEN_MS, modifier = modifier)
    }
}

@Composable
private fun Downloading(percent: Int, tip: Int, modifier: Modifier) {
    val colors = NoorThemeTokens.colors
    val label = stringResource(R.string.mic_preparingProgress)
    Box(modifier.fillMaxWidth()) {
        // Reaches past the dock's own padding so the water fills it edge to edge.
        WaterFill(
            fraction = percent / 100f,
            modifier = Modifier.matchParentSize().outset(horizontal = DockPaddingH, vertical = DockPaddingV)
                .clip(RoundedCornerShape(50)),
        )
        DownloadingRow(percent, tip, label)
    }
}

@Composable
private fun DownloadingRow(percent: Int, tip: Int, label: String) {
    val colors = NoorThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .clearAndSetSemantics {
                contentDescription = label
                stateDescription = "$percent%"
            },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = colors.text, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Crossfade(targetState = tip, animationSpec = tween(300), label = "tip") { index ->
                Text(stringResource(TIPS[index]), style = ReaderType.subheadlineSemibold, color = colors.text)
            }
            Text(
                text = stringResource(R.string.mic_preparingDownloading, percent.toString()),
                style = ReaderType.caption.copy(fontFeatureSettings = ReaderType.TABULAR),
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun Modifier.outset(horizontal: Dp, vertical: Dp): Modifier = layout { measurable, constraints ->
    val h = horizontal.roundToPx()
    val v = vertical.roundToPx()
    val placeable = measurable.measure(
        Constraints.fixed(constraints.maxWidth + 2 * h, constraints.maxHeight + 2 * v),
    )
    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(-h, -v) }
}

@Composable
private fun Opening(mode: ReaderMode, isSlow: Boolean, modifier: Modifier) {
    val colors = NoorThemeTokens.colors
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 46.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(42.dp).background(colors.surfaceSecondary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (isSlow) {
                CircularProgressIndicator(color = colors.text, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            } else {
                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = colors.text, modifier = Modifier.size(20.dp))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = if (isSlow) stringResource(R.string.mic_preparing) else modeTitle(mode),
                style = ReaderType.subheadlineSemibold,
                color = colors.text,
            )
            Text(
                text = stringResource(if (mode == ReaderMode.MEMORIZE) R.string.reader_hints_memorize else R.string.reader_hints_ai),
                style = ReaderType.caption,
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun modeTitle(mode: ReaderMode): String =
    stringResource(if (mode == ReaderMode.MEMORIZE) R.string.reader_modes_memorize else R.string.reader_modes_ai)

@Preview
@Composable
private fun PreparingPreview() {
    NoorTheme { MicPreparingBar(mode = ReaderMode.AI, progress = 0.4f) }
}
