package com.noor.quran.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.quran.core.design.NoorTheme
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.design.QuranTypography
import com.noor.quran.core.design.Spacing
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.ArabicScript
import com.noor.quran.core.model.Surah
import java.text.NumberFormat

/** iOS Dynamic Type "Large" sizes used on Home. Tabular digits like `.monospacedDigit()`. */
internal object HomeText {
    val headline = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
    val subheadlineNumber = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
    val body = TextStyle(fontSize = 17.sp, lineHeight = 22.sp)
    val caption = TextStyle(fontSize = 12.sp, lineHeight = 16.sp)
    val subheadline = TextStyle(fontSize = 15.sp, lineHeight = 20.sp)
}

/** Where a row sits in its inset-grouped card, so only the outer corners round. */
internal enum class RowPosition { FIRST, MIDDLE, LAST, ONLY }

private const val CARD_CORNER = 10

internal fun rowPosition(index: Int, count: Int): RowPosition = when {
    count == 1 -> RowPosition.ONLY
    index == 0 -> RowPosition.FIRST
    index == count - 1 -> RowPosition.LAST
    else -> RowPosition.MIDDLE
}

/** One piece of an iOS `.insetGrouped` card, as a lazy item. */
@Composable
internal fun Modifier.groupedCard(position: RowPosition): Modifier {
    val r = CARD_CORNER.dp
    val shape = when (position) {
        RowPosition.ONLY -> RoundedCornerShape(r)
        RowPosition.FIRST -> RoundedCornerShape(topStart = r, topEnd = r)
        RowPosition.LAST -> RoundedCornerShape(bottomStart = r, bottomEnd = r)
        RowPosition.MIDDLE -> RoundedCornerShape(0.dp)
    }
    return clip(shape).background(NoorThemeTokens.colors.cardBackground)
}

/** Locale digits for numbers shown in rows (Swift's `.formatted()`). */
@Composable
internal fun rememberNumberFormat(): NumberFormat {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) { NumberFormat.getIntegerInstance(locale) }
}

/** iOS `.searchable(placement: .navigationBarDrawer(.always))`: a rounded filled field. */
@Composable
internal fun HomeSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoorThemeTokens.colors
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        textStyle = HomeText.body,
        placeholder = { Text(stringResource(R.string.surahs_title), style = HomeText.body) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Filled.Cancel, contentDescription = stringResource(R.string.search_clear))
                }
            }
        },
        shape = RoundedCornerShape(10.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = colors.surfaceSecondary,
            unfocusedContainerColor = colors.surfaceSecondary,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedTextColor = colors.text,
            unfocusedTextColor = colors.text,
            focusedPlaceholderColor = colors.muted,
            unfocusedPlaceholderColor = colors.muted,
            focusedLeadingIconColor = colors.muted,
            unfocusedLeadingIconColor = colors.muted,
            focusedTrailingIconColor = colors.muted,
            unfocusedTrailingIconColor = colors.muted,
            cursorColor = colors.accent,
        ),
    )
}

/** iOS `SurahRow` inside a `NavigationLink` (so it ends with the disclosure chevron). */
@Composable
internal fun SurahRow(
    surah: Surah,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoorThemeTokens.colors
    val numbers = rememberNumberFormat()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.lg, vertical = 11.dp + Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier.size(34.dp).background(colors.subtleTint, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = numbers.format(surah.number),
                style = HomeText.subheadlineNumber,
                color = colors.accent,
                maxLines = 1,
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = surah.nameTransliterated, style = HomeText.headline, color = colors.text)
            Text(
                text = "${surah.nameTranslated} · ${numbers.format(surah.ayahCount)} ${stringResource(R.string.surahs_ayatUnit)}",
                style = HomeText.caption,
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = surah.nameArabic,
            // A single-line name: keep the font, drop the tall reading line height.
            style = QuranTypography.arabic(ArabicScript.UTHMANI, 22).copy(lineHeight = TextUnit.Unspecified),
            color = colors.text,
            maxLines = 1,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.muted.copy(alpha = 0.6f),
            modifier = Modifier.size(18.dp),
        )
    }
}

/** iOS `ContentUnavailableView` for a search or filter with no match. */
@Composable
internal fun SurahEmptyResult(modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = Spacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = colors.muted, modifier = Modifier.size(44.dp))
        Text(
            text = stringResource(R.string.surahs_emptyTitle),
            style = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
            color = colors.text,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.surahs_emptyBody),
            style = HomeText.subheadline,
            color = colors.muted,
            textAlign = TextAlign.Center,
        )
    }
}

private val previewSurah = Surah(
    number = 1,
    slug = "al-fatihah",
    nameTransliterated = "Al-Fatihah",
    nameTranslated = "The Opening",
    nameArabic = "الفاتحة",
    ayahCount = 7,
    juz = 1,
    revelationPlace = com.noor.quran.core.model.RevelationPlace.MECCAN,
)

@Preview
@Composable
private fun SurahRowPreview() {
    NoorTheme {
        Column(Modifier.background(NoorThemeTokens.colors.groupedBackground).padding(Spacing.lg)) {
            SurahRow(surah = previewSurah, onClick = {}, modifier = Modifier.groupedCard(RowPosition.ONLY))
        }
    }
}

@Preview
@Composable
private fun SearchAndEmptyPreview() {
    NoorTheme {
        Column(Modifier.background(NoorThemeTokens.colors.groupedBackground).padding(Spacing.lg)) {
            HomeSearchField(query = "xyz", onQueryChange = {})
            SurahEmptyResult(modifier = Modifier.padding(top = Spacing.lg).groupedCard(RowPosition.ONLY))
        }
    }
}
