package com.noor.quran.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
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
 * separated by hairlines. Kept private to this module; the only screen that
 * needs it today is Profile.
 */

/** iOS text styles used by the grouped list (Dynamic Type "Large" sizes). */
internal object GroupedText {
    val body = TextStyle(fontSize = 17.sp, lineHeight = 22.sp)
    val headline = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
    val subheadlineSemibold = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
    val footnote = TextStyle(fontSize = 13.sp, lineHeight = 18.sp)
    val caption = TextStyle(fontSize = 12.sp, lineHeight = 16.sp)
}

private val SectionCorner = RoundedCornerShape(10.dp)

/** Leading icon column width (iOS `.frame(width: 28)`). */
internal val RowIconWidth = 28.dp

/** One inset-grouped section: header text, then a card holding [content]. */
@Composable
internal fun GroupedSection(
    header: String?,
    modifier: Modifier = Modifier,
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
                modifier = Modifier.padding(start = Spacing.lg, end = Spacing.lg, bottom = 6.dp),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SectionCorner)
                .background(colors.cardBackground),
            content = content,
        )
    }
}

/** A row's padding and minimum height, like a SwiftUI list cell. */
@Composable
internal fun GroupedRow(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    verticalPadding: Dp = 11.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val clickable = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .then(clickable)
            .padding(horizontal = Spacing.lg, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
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

/** A leading icon in the accent colour, centred in the 28dp icon column. */
@Composable
internal fun RowIcon(
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.size(width = RowIconWidth, height = 22.dp), contentAlignment = Alignment.Center) {
        Icon(imageVector = icon, contentDescription = null, tint = NoorThemeTokens.colors.accent, modifier = Modifier.size(20.dp))
    }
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
        Column(
            modifier = Modifier.background(NoorThemeTokens.colors.groupedBackground).padding(vertical = Spacing.lg),
        ) {
            GroupedSection(header = stringResource(R.string.settingsPage_general)) {
                GroupedRow {
                    Text(stringResource(R.string.settingsPage_language), style = GroupedText.body, color = NoorThemeTokens.colors.text)
                }
                GroupedDivider()
                GroupedRow(onClick = {}) {
                    Text(
                        text = stringResource(R.string.settingsPage_readingText),
                        style = GroupedText.body,
                        color = NoorThemeTokens.colors.text,
                        modifier = Modifier.weight(1f),
                    )
                    RowChevron()
                }
            }
        }
    }
}
