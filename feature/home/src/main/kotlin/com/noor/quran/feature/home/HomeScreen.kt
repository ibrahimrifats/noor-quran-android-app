package com.noor.quran.feature.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noor.quran.core.design.NoorTheme
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.design.RamadanFloatingPill
import com.noor.quran.core.design.Spacing
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.ReaderDestination
import com.noor.quran.core.model.ReaderMode
import com.noor.quran.core.model.RevelationPlace
import com.noor.quran.core.model.Surah

/**
 * Home tab (iOS `HomeView`): large "Noor" title with an always-visible surah
 * search, the dismissible Ramadan pill, the All/Meccan/Medinan filter and the
 * surah list. Callbacks are optional exactly where iOS takes optional closures:
 * no [onOpenRamadan] hides the pill, no [onOpenFlow] hides the Verse Flow button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun HomeScreen(
    viewModel: HomeViewModel,
    modifier: Modifier = Modifier,
    onOpenRamadan: (() -> Unit)? = null,
    onOpenFlow: ((Int) -> Unit)? = null,
    onOpenReader: ((ReaderDestination) -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        onQueryChange = viewModel::setSearchQuery,
        onFilterChange = viewModel::setFilter,
        onDismissRamadan = viewModel::dismissRamadanPill,
        modifier = modifier,
        onOpenRamadan = onOpenRamadan,
        onOpenFlow = onOpenFlow,
        onOpenReader = onOpenReader,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeContent(
    state: HomeUiState,
    onQueryChange: (String) -> Unit,
    onFilterChange: (SurahFilter) -> Unit,
    onDismissRamadan: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenRamadan: (() -> Unit)? = null,
    onOpenFlow: ((Int) -> Unit)? = null,
    onOpenReader: ((ReaderDestination) -> Unit)? = null,
) {
    val colors = NoorThemeTokens.colors
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = colors.groupedBackground,
        topBar = {
            HomeTopBar(
                query = state.searchQuery,
                onQueryChange = onQueryChange,
                onOpenFlow = onOpenFlow,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = Spacing.lg, end = Spacing.lg, top = Spacing.xs, bottom = Spacing.xl),
        ) {
            headerSection(state, onFilterChange, onDismissRamadan, onOpenRamadan)
            surahSection(state) { surah ->
                onOpenReader?.invoke(ReaderDestination(surahNumber = surah.number, mode = ReaderMode.READ))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenFlow: ((Int) -> Unit)?,
    scrollBehavior: TopAppBarScrollBehavior,
    modifier: Modifier = Modifier,
) {
    val colors = NoorThemeTokens.colors
    Column(modifier = modifier) {
        LargeTopAppBar(
            title = { Text(stringResource(R.string.brand_name), fontWeight = FontWeight.Bold) },
            actions = {
                if (onOpenFlow != null) {
                    // SF "rectangle.stack.fill": stacked cards of Verse Flow.
                    IconButton(onClick = { onOpenFlow(1) }) {
                        Icon(Icons.Filled.ViewCarousel, contentDescription = stringResource(R.string.reader_views_flow))
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = colors.groupedBackground,
                scrolledContainerColor = colors.groupedBackground,
                titleContentColor = colors.text,
                actionIconContentColor = colors.accent,
            ),
            scrollBehavior = scrollBehavior,
        )
        HomeSearchField(
            query = query,
            onQueryChange = onQueryChange,
            modifier = Modifier.padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.sm),
        )
    }
}

/** First iOS section: the Ramadan pill (until dismissed) and the segmented filter. */
private fun LazyListScope.headerSection(
    state: HomeUiState,
    onFilterChange: (SurahFilter) -> Unit,
    onDismissRamadan: () -> Unit,
    onOpenRamadan: (() -> Unit)?,
) {
    if (state.showRamadanPill && onOpenRamadan != null) {
        item(key = "ramadan_pill", contentType = "ramadan_pill") {
            RamadanFloatingPill(
                title = stringResource(R.string.ramadan_title),
                subtitle = stringResource(R.string.ramadan_prepare),
                ctaTitle = stringResource(R.string.ramadan_start),
                dismissContentDescription = stringResource(R.string.install_close),
                onTapCTA = onOpenRamadan,
                onDismiss = onDismissRamadan,
                progress = 0.14,
                modifier = Modifier.animateItem().fillMaxWidth().padding(vertical = Spacing.xs),
            )
        }
    }
    item(key = "filter", contentType = "filter") {
        val label = stringResource(R.string.surahs_filterLabel)
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .animateItem()
                .fillMaxWidth()
                .padding(top = Spacing.xs, bottom = 6.dp)
                .semantics { contentDescription = label },
        ) {
            val options = listOf(
                SurahFilter.ALL to R.string.surahs_filters_all,
                SurahFilter.MECCAN to R.string.surahs_filters_meccan,
                SurahFilter.MEDINAN to R.string.surahs_filters_medinan,
            )
            options.forEachIndexed { index, (option, labelRes) ->
                SegmentedButton(
                    selected = state.filter == option,
                    onClick = { onFilterChange(option) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    icon = {},
                ) {
                    Text(text = stringResource(labelRes))
                }
            }
        }
    }
    item(key = "section_gap", contentType = "gap") {
        Spacer(Modifier.height(Spacing.xl))
    }
}

/** Second iOS section: the surah card, or "No surah found". */
private fun LazyListScope.surahSection(state: HomeUiState, onOpen: (Surah) -> Unit) {
    if (state.showsEmptyResult) {
        item(key = "empty", contentType = "empty") {
            SurahEmptyResult(modifier = Modifier.animateItem().groupedCard(RowPosition.ONLY))
        }
        return
    }
    val count = state.filteredSurahs.size
    itemsIndexed(state.filteredSurahs, key = { _, s -> s.number }, contentType = { _, _ -> "surah" }) { index, surah ->
        Column(modifier = Modifier.animateItem().groupedCard(rowPosition(index, count))) {
            if (index > 0) {
                // iOS separators start under the name, past the 34dp number disc.
                HorizontalDivider(
                    modifier = Modifier.padding(start = Spacing.lg + 34.dp + 14.dp),
                    thickness = 0.5.dp,
                    color = NoorThemeTokens.colors.line,
                )
            }
            SurahRow(surah = surah, onClick = { onOpen(surah) })
        }
    }
}

private val previewSurahs = listOf(
    Surah(1, "al-fatihah", "Al-Fatihah", "The Opening", "الفاتحة", 7, 1, RevelationPlace.MECCAN),
    Surah(2, "al-baqarah", "Al-Baqarah", "The Cow", "البقرة", 286, 1, RevelationPlace.MEDINAN),
    Surah(112, "al-ikhlas", "Al-Ikhlas", "Sincerity", "الإخلاص", 4, 30, RevelationPlace.MECCAN),
)

@Preview
@Composable
private fun HomeContentPreview() {
    NoorTheme {
        HomeContent(
            state = HomeUiState(surahs = previewSurahs, filteredSurahs = previewSurahs),
            onQueryChange = {},
            onFilterChange = {},
            onDismissRamadan = {},
            onOpenRamadan = {},
            onOpenFlow = {},
            onOpenReader = {},
        )
    }
}
