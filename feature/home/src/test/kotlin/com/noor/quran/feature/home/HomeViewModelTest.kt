package com.noor.quran.feature.home

import com.noor.quran.core.data.ports.SurahCatalog
import com.noor.quran.core.model.RevelationPlace
import com.noor.quran.core.model.Surah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val fatihah = Surah(1, "al-fatihah", "Al-Fatihah", "The Opening", "الفاتحة", 7, 1, RevelationPlace.MECCAN)
    private val baqarah = Surah(2, "al-baqarah", "Al-Baqarah", "The Cow", "البقرة", 286, 1, RevelationPlace.MEDINAN)
    private val ikhlas = Surah(112, "al-ikhlas", "Al-Ikhlas", "Sincerity", "الإخلاص", 4, 30, RevelationPlace.MECCAN)
    private val all = listOf(fatihah, baqarah, ikhlas)

    private class FakeCatalog(private val surahs: List<Surah>, private val fail: Boolean = false) : SurahCatalog {
        override suspend fun list(): List<Surah> {
            if (fail) error("catalog unavailable")
            return surahs
        }

        override suspend fun find(number: Int): Surah? = surahs.firstOrNull { it.number == number }
    }

    @Before fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.loaded(surahs: List<Surah> = all): HomeViewModel =
        HomeViewModel(FakeCatalog(surahs)).also { advanceUntilIdle() }

    @Test fun loadsTheCatalogAndShowsEverySurahByDefault() = runTest {
        val state = loaded().uiState.value
        assertEquals(all, state.surahs)
        assertEquals(all, state.filteredSurahs)
        assertFalse(state.showsEmptyResult)
    }

    @Test fun filtersByPlaceOfRevelation() = runTest {
        val vm = loaded()
        vm.setFilter(SurahFilter.MECCAN)
        assertEquals(listOf(fatihah, ikhlas), vm.uiState.value.filteredSurahs)
        vm.setFilter(SurahFilter.MEDINAN)
        assertEquals(listOf(baqarah), vm.uiState.value.filteredSurahs)
        vm.setFilter(SurahFilter.ALL)
        assertEquals(all, vm.uiState.value.filteredSurahs)
    }

    @Test fun searchMatchesNamesCaseInsensitivelyAfterTrimming() = runTest {
        val vm = loaded()
        vm.setSearchQuery("  cow ")
        assertEquals(listOf(baqarah), vm.uiState.value.filteredSurahs)
        vm.setSearchQuery("IKHLAS")
        assertEquals(listOf(ikhlas), vm.uiState.value.filteredSurahs)
        vm.setSearchQuery("البقرة")
        assertEquals(listOf(baqarah), vm.uiState.value.filteredSurahs)
    }

    @Test fun searchMatchesTheExactSurahNumber() = runTest {
        val vm = loaded()
        vm.setSearchQuery("112")
        assertEquals(listOf(ikhlas), vm.uiState.value.filteredSurahs)
        vm.setSearchQuery("2")
        assertEquals(listOf(baqarah), vm.uiState.value.filteredSurahs)
    }

    @Test fun searchAndFilterCombine() = runTest {
        val vm = loaded()
        vm.setFilter(SurahFilter.MEDINAN)
        vm.setSearchQuery("opening")
        assertTrue(vm.uiState.value.filteredSurahs.isEmpty())
        assertTrue(vm.uiState.value.showsEmptyResult)
    }

    @Test fun noEmptyStateBeforeTheCatalogLoads() = runTest {
        val vm = HomeViewModel(FakeCatalog(all))
        vm.setSearchQuery("zzz")
        assertFalse(vm.uiState.value.showsEmptyResult)
    }

    @Test fun aFailingCatalogLeavesAnEmptyListWithoutCrashing() = runTest {
        val vm = HomeViewModel(FakeCatalog(all, fail = true))
        advanceUntilIdle()
        assertTrue(vm.uiState.value.surahs.isEmpty())
        assertFalse(vm.uiState.value.showsEmptyResult)
    }

    @Test fun theRamadanPillShowsUntilDismissed() = runTest {
        val vm = loaded()
        assertTrue(vm.uiState.value.showRamadanPill)
        vm.dismissRamadanPill()
        assertFalse(vm.uiState.value.showRamadanPill)
    }
}
