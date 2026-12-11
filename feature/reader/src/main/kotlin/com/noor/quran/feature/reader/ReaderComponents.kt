package com.noor.quran.feature.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.noor.quran.core.design.NoorTheme
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.design.Spacing
import com.noor.quran.core.i18n.R

/**
 * An iOS segmented control as a Material 3 [SingleChoiceSegmentedButtonRow]:
 * a grey track with the chosen segment as a white (card) pill, no check icon.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> NoorSegmentedPicker(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoorThemeTokens.colors
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (value, label) ->
            SegmentedButton(
                selected = value == selected,
                onClick = { onSelect(value) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = colors.cardBackground,
                    activeContentColor = colors.text,
                    activeBorderColor = colors.line,
                    inactiveContainerColor = colors.surfaceSecondary,
                    inactiveContentColor = colors.text,
                    inactiveBorderColor = colors.line,
                ),
                icon = {},
                label = {
                    Text(
                        text = label,
                        style = ReaderType.subheadlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

/** iOS `ContentUnavailableView` with an icon, title, description and an optional action. */
@Composable
internal fun ContentUnavailable(
    title: String,
    description: String?,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Filled.WifiOff,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = NoorThemeTokens.colors
    Column(
        modifier = modifier.fillMaxSize().padding(Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = colors.muted, modifier = Modifier.size(44.dp))
        Text(title, style = ReaderType.title3Bold, color = colors.text, textAlign = TextAlign.Center)
        if (description != null) {
            Text(description, style = ReaderType.subheadline, color = colors.muted, textAlign = TextAlign.Center)
        }
        if (actionLabel != null && onAction != null) {
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                modifier = Modifier.padding(top = Spacing.sm),
            ) { Text(actionLabel) }
        }
    }
}

/** The offline / unavailable state shared by the reader and Verse Flow. */
@Composable
internal fun ReaderOffline(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    ContentUnavailable(
        title = stringResource(R.string.offline_title),
        description = stringResource(R.string.offline_reader),
        actionLabel = stringResource(R.string.tafseer_retry),
        onAction = onRetry,
        modifier = modifier,
    )
}

@Preview
@Composable
private fun SegmentedPreview() {
    NoorTheme {
        NoorSegmentedPicker(
            options = listOf(1 to "Read", 2 to "Read with AI", 3 to "Memorize"),
            selected = 1,
            onSelect = {},
        )
    }
}

@Preview
@Composable
private fun OfflinePreview() {
    NoorTheme { ReaderOffline(onRetry = {}) }
}
