package com.noor.quran.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noor.quran.core.data.ports.SurahCatalog
import com.noor.quran.core.model.RevelationPlace
import com.noor.quran.core.model.Surah
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Segmented filter above the surah list (iOS `SurahFilter`). */
public enum class SurahFilter { ALL, MECCAN, MEDINAN }

/** Everything Home draws. [filteredSurahs] is derived once per change, not per frame. */
public data class HomeUiState(
    val surahs: List<Surah> = emptyList(),
    val searchQuery: String = "",
    val filter: SurahFilter = SurahFilter.ALL,
    val filteredSurahs: List<Surah> = emptyList(),
    /** iOS keeps this as view state; here it survives rotation too. */
    val showRamadanPill: Boolean = true,
) {
    /** "No surah found" only after the catalog loaded, never while it is still empty. */
    val showsEmptyResult: Boolean get() = filteredSurahs.isEmpty() && surahs.isNotEmpty()
}

/** Gets its port through the constructor, so tests and previews pass a fake catalog. */
public class HomeViewModel(private val catalog: SurahCatalog) : ViewModel() {
    private val state = MutableStateFlow(HomeUiState())
    public val uiState: StateFlow<HomeUiState> = state.asStateFlow()

    init {
        load()
    }

    public fun load() {
        viewModelScope.launch {
            // The catalog is bundled; if it ever fails, Home shows an empty list like iOS.
            val surahs = try {
                catalog.list()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyList()
            }
            state.update { it.copy(surahs = surahs).refiltered() }
        }
    }

    public fun setSearchQuery(query: String) {
        state.update { it.copy(searchQuery = query).refiltered() }
    }

    public fun setFilter(filter: SurahFilter) {
        state.update { it.copy(filter = filter).refiltered() }
    }

    public fun dismissRamadanPill() {
        state.update { it.copy(showRamadanPill = false) }
    }

    private fun HomeUiState.refiltered(): HomeUiState =
        copy(filteredSurahs = filterSurahs(surahs, filter, searchQuery))
}

/**
 * iOS `HomeViewModel.filteredSurahs`: revelation place first, then the trimmed
 * query matches the exact number or any name (case-insensitive). O(n) over 114 surahs.
 */
internal fun filterSurahs(surahs: List<Surah>, filter: SurahFilter, rawQuery: String): List<Surah> {
    val query = rawQuery.trim()
    val number = query.toIntOrNull()
    return surahs.filter { surah ->
        val placeMatches = when (filter) {
            SurahFilter.ALL -> true
            SurahFilter.MECCAN -> surah.revelationPlace == RevelationPlace.MECCAN
            SurahFilter.MEDINAN -> surah.revelationPlace == RevelationPlace.MEDINAN
        }
        placeMatches && (
            query.isEmpty() ||
                (number != null && surah.number == number) ||
                surah.nameTransliterated.contains(query, ignoreCase = true) ||
                surah.nameTranslated.contains(query, ignoreCase = true) ||
                surah.nameArabic.contains(query)
            )
    }
}
