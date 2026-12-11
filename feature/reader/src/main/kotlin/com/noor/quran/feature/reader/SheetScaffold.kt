package com.noor.quran.feature.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.noor.quran.core.design.NoorThemeTokens

/**
 * An iOS sheet with an inline navigation bar: a centred title and a text
 * button to close it (at the end for a confirmation, at the start for a
 * cancel, as iOS places them). Opens half height and drags up to full.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NoorSheet(
    title: String,
    closeLabel: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    closeAtStart: Boolean = false,
    fullHeight: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = NoorThemeTokens.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = fullHeight),
        containerColor = colors.groupedBackground,
        modifier = modifier,
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(horizontal = 8.dp)) {
            Text(
                text = title,
                style = ReaderType.body.copy(fontWeight = ReaderType.subheadlineSemibold.fontWeight),
                color = colors.text,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 96.dp),
            )
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(if (closeAtStart) Alignment.CenterStart else Alignment.CenterEnd),
            ) {
                Text(closeLabel, color = colors.accent, style = ReaderType.body, maxLines = 1)
            }
        }
        content()
    }
}

/** An inset-grouped section header: upper-case footnote above the card. */
@Composable
internal fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    val locale = LocalConfiguration.current.locales[0]
    Text(
        text = text.uppercase(locale),
        style = ReaderType.caption.copy(fontSize = ReaderType.footnoteMedium.fontSize),
        color = colors.muted,
        modifier = modifier.fillMaxWidth().padding(start = 32.dp, end = 32.dp, top = 16.dp, bottom = 6.dp),
    )
}

/**
 * One row of an inset-grouped card. Rows of a section share one card: the
 * first rounds the top corners, the last the bottom, and a hairline sits
 * between rows. Works item by item, so it fits inside a LazyColumn.
 */
@Composable
internal fun SectionCard(
    isFirst: Boolean,
    isLast: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = NoorThemeTokens.colors
    val radius = 10.dp
    val shape = RoundedCornerShape(
        topStart = if (isFirst) radius else 0.dp,
        topEnd = if (isFirst) radius else 0.dp,
        bottomStart = if (isLast) radius else 0.dp,
        bottomEnd = if (isLast) radius else 0.dp,
    )
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .background(colors.cardBackground),
    ) {
        Column(Modifier.padding(horizontal = 16.dp), content = content)
        if (!isLast) HorizontalDivider(Modifier.padding(start = 16.dp), thickness = 0.5.dp, color = colors.line)
    }
}
