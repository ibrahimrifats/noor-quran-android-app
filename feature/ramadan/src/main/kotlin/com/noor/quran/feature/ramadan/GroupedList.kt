package com.noor.quran.feature.ramadan

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.quran.core.design.NoorTheme
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.design.Spacing
import com.noor.quran.core.i18n.R

/*
 * A small iOS `List(.insetGrouped)` look-alike: rounded cards on the grouped
 * background, an upper-case footnote header above each, rows of at least 44dp
 * separated by hairlines. Features never import each other, so each grouped
 * screen keeps its own copy of these few helpers.
 */

/** iOS text styles (Dynamic Type "Large" sizes). `tnum` = `.monospacedDigit()`. */
internal object GroupedText {
    val body = TextStyle(fontSize = 17.sp, lineHeight = 22.sp)
    val bodyNumber = body.copy(fontFeatureSettings = "tnum")
    val headline = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
    val headlineNumber = headline.copy(fontFeatureSettings = "tnum")
    val subheadline = TextStyle(fontSize = 15.sp, lineHeight = 20.sp)
    val subheadlineNumber = subheadline.copy(fontFeatureSettings = "tnum")
    val footnote = TextStyle(fontSize = 13.sp, lineHeight = 18.sp)
    val caption = TextStyle(fontSize = 12.sp, lineHeight = 16.sp)
    val captionNumber = caption.copy(fontFeatureSettings = "tnum")
    val captionSemibold = caption.copy(fontWeight = FontWeight.SemiBold)
    val caption2Number = TextStyle(fontSize = 11.sp, lineHeight = 13.sp, fontFeatureSettings = "tnum")
    val titleBoldNumber = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")
    val title2Number = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")
}

private val SectionCorner = RoundedCornerShape(10.dp)

/** Gap between iOS grouped sections. */
internal val SectionGap: Dp = 35.dp

/** One inset-grouped section: optional header text, then [content] (in a card when [card]). */
@Composable
internal fun GroupedSection(
    header: String?,
    modifier: Modifier = Modifier,
    card: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = NoorThemeTokens.colors
    val locale = LocalConfiguration.current.locales[0]
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.lg)) {
        if (header != null) {
            Text(
                text = header.uppercase(locale),
                style = GroupedText.footnote,
                color = colors.muted,
                modifier = Modifier
                    .padding(start = Spacing.lg, end = Spacing.lg, bottom = 6.dp)
                    .semantics { heading() },
            )
        }
        val body = if (card) Modifier.clip(SectionCorner).background(colors.cardBackground) else Modifier
        Column(modifier = Modifier.fillMaxWidth().then(body), content = content)
    }
}

/** A row's padding and minimum height, like a SwiftUI list cell. */
@Composable
internal fun GroupedRow(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    verticalPadding: Dp = 11.dp,
    spacing: Dp = Spacing.md,
    content: @Composable RowScope.() -> Unit,
) {
    val clickable = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .then(clickable)
            .padding(horizontal = Spacing.lg, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

/** Hairline between rows, inset from the leading edge as iOS does. */
@Composable
internal fun GroupedDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(start = Spacing.lg),
        thickness = 0.5.dp,
        color = NoorThemeTokens.colors.line,
    )
}

/** The small trailing chevron of a navigation row (iOS `chevron.forward`, tertiary). */
@Composable
internal fun RowChevron(modifier: Modifier = Modifier) {
    Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = NoorThemeTokens.colors.muted.copy(alpha = 0.6f),
        modifier = modifier.size(18.dp),
    )
}

@Preview
@Composable
private fun GroupedSectionPreview() {
    NoorTheme {
        Column(Modifier.background(NoorThemeTokens.colors.groupedBackground).padding(vertical = Spacing.lg)) {
            GroupedSection(header = stringResource(R.string.brand_name)) {
                GroupedRow { Text(stringResource(R.string.brand_name), style = GroupedText.body, color = NoorThemeTokens.colors.text) }
                GroupedDivider()
                GroupedRow(onClick = {}) {
                    Text(stringResource(R.string.brand_name), style = GroupedText.body, color = NoorThemeTokens.colors.text, modifier = Modifier.weight(1f))
                    RowChevron()
                }
            }
        }
    }
}
