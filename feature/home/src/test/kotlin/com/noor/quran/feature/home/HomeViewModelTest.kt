package com.noor.quran.feature.home

import com.noor.quran.core.data.ports.SurahCatalog
import com.noor.quran.core.model.RevelationPlace
import com.noor.quran.core.model.Surah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val fatihah = Surah(1, "al-fatihah", "Al-Fatihah", "The Opening", "الفاتحة", 7, 1, RevelationPlace.MECCAN)

    private val fakeCatalog = object : SurahCatalog {
        override suspend fun list() = listOf(fatihah)

        override suspend fun find(number: Int) = fatihah.takeIf { number == 1 }
    }

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun showsTheCatalog() = runTest {
        assertEquals(listOf(fatihah), HomeViewModel(fakeCatalog).surahs.value)
    }
}
