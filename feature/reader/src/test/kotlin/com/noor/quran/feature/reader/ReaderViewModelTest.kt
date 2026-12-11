package com.noor.quran.feature.reader

import com.noor.quran.core.model.TranslationInfo
import com.noor.quran.core.settings.InMemorySettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Locale

/** Port of iOS `ReaderViewModelTests`. */
@OptIn(ExperimentalCoroutinesApi::class)
class ReaderViewModelTest {
    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun model(reader: FakeScriptureReader = FakeScriptureReader()) = ReaderViewModel(
        surah = 112,
        catalog = FakeSurahCatalog(),
        reader = reader,
        translations = FakeTranslationCatalog(),
        languageCode = "en",
    )

    @Test
    fun loadingTransitionsToReadyWithFakePorts() = runTest {
        val model = model()
        assertEquals(ReaderContent.Loading, model.uiState.value.content)

        model.load()
        advanceUntilIdle()

        val ready = model.uiState.value.content as ReaderContent.Ready
        assertEquals(112, ready.surah.number)
        assertEquals(1, ready.text.ayat.size)
        assertEquals("https://quranenc.com", ready.credit)
        assertEquals(1, model.uiState.value.ayat.size)
    }

    @Test
    fun transitionsToUnavailableWhenReaderThrows() = runTest {
        val model = model(FakeScriptureReader(shouldFail = true))
        model.load()
        advanceUntilIdle()
        assertEquals(ReaderContent.Unavailable, model.uiState.value.content)
    }

    @Test
    fun retryRecoversFromUnavailable() = runTest {
        val reader = FakeScriptureReader(shouldFail = true)
        val model = model(reader)
        model.load()
        advanceUntilIdle()
        reader.shouldFail = false
        model.retry()
        advanceUntilIdle()
        assertTrue(model.uiState.value.content is ReaderContent.Ready)
    }

    @Test
    fun translationPickerGroupsFiltersAndSavesChoice() = runTest {
        val items = listOf(
            TranslationInfo("english_saheeh", "en", "https://quranenc.com", 6236),
            TranslationInfo("bengali_zakaria", "bn", "https://quranenc.com", 6236),
        )
        val grouped = TranslationPickerModel.groupAndFilter(items, "zakaria", Locale.ENGLISH)
        assertEquals(1, grouped.size)
        assertEquals("bn", grouped.first().languageCode)

        val settings = InMemorySettingsStore()
        val picker = TranslationPickerModel(FakeTranslationCatalog(), settings, "en", Locale.ENGLISH)
        picker.select(items[1])
        assertEquals("bengali_zakaria", settings.settings.first().translationByLanguage["en"])
    }

    @Test
    fun displayNameDropsTheLanguagePrefix() {
        val info = TranslationInfo("bengali_abu_bakr", "bn", "", 0)
        assertEquals("Abu Bakr", TranslationPickerModel.displayName(info))
    }
}
