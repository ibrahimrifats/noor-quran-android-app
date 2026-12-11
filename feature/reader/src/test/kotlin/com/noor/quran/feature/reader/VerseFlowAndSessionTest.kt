package com.noor.quran.feature.reader

import androidx.lifecycle.SavedStateHandle
import com.noor.quran.core.model.ReaderMode
import com.noor.quran.core.model.ReaderSettings
import com.noor.quran.core.settings.InMemorySettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.StandardTestDispatcher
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
class VerseFlowAndSessionTest {
    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun flow(bookmarks: FakeBookmarkStore = FakeBookmarkStore(), saved: SavedStateHandle = SavedStateHandle()) =
        VerseFlowViewModel(
            initialSurah = 112,
            catalog = FakeSurahCatalog(listOf(FATIHA, IKHLAS)),
            scripture = FakeScriptureReader(),
            translations = FakeTranslationCatalog(),
            settingsStore = InMemorySettingsStore(),
            wordByWord = null,
            bookmarks = bookmarks,
            likes = FakeLikeStore(),
            languageCode = "en",
            savedState = saved,
        )

    @Test
    fun sharesTheSameTextAsIos() = runTest {
        val vm = flow()
        vm.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        assertEquals(
            "قُلْ هُوَ اللَّهُ أَحَدٌ\n\nSay, He is Allah, [who is] One\n\n— Al-Ikhlas (112:1)\nhttps://quranenc.com",
            vm.shareText(1),
        )
    }

    @Test
    fun bookmarkLimitShowsTheLimitState() = runTest {
        val vm = flow(FakeBookmarkStore(full = true))
        vm.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        vm.toggleBookmark(1)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.bookmarkLimitReached)
        vm.consumeBookmarkLimit()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.bookmarkLimitReached)
    }

    @Test
    fun likeAndBookmarkFollowTheStores() = runTest {
        val vm = flow()
        vm.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        vm.toggleLike(1)
        vm.toggleBookmark(1)
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.liked.size)
        assertEquals(1, vm.uiState.value.bookmarked.size)
    }

    @Test
    fun remembersThePlaceAndKeepsItForTheSameInitialSurah() = runTest {
        val saved = SavedStateHandle()
        val vm = flow(saved = saved)
        vm.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        vm.onActiveAyah(3)
        vm.openInitial(112)
        advanceUntilIdle()
        assertEquals(3, vm.uiState.value.activeAyah)

        val restored = flow(saved = saved)
        assertEquals(3, restored.uiState.value.activeAyah)

        vm.openInitial(1)
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.surahNumber)
        assertEquals(1, vm.uiState.value.activeAyah)
    }

    @Test
    fun filtersSurahsByNumberOrName() {
        val all = listOf(FATIHA, IKHLAS)
        assertEquals(listOf(IKHLAS), VerseFlowViewModel.filterSurahs(all, "112"))
        assertEquals(listOf(FATIHA), VerseFlowViewModel.filterSurahs(all, "opener"))
        assertEquals(all, VerseFlowViewModel.filterSurahs(all, "  "))
    }

    @Test
    fun checksModeFocusesOneAyahAndMarksOnlyInRangeWords() {
        val reader = ReaderUiState(
            content = ReaderContent.Loading,
            settings = ReaderSettings(showTajweedChecks = true),
            ayat = (1..3).map { n ->
                AyahDisplay(com.noor.quran.core.model.AyahText(n, "a b c", "t"), "a b c", emptyList(), null)
            },
        )
        val practice = PracticeState(phase = PracticePhase.Ended, checks = SAMPLE_CHECKS, checkedAyah = 1)
        val state = deriveSession(reader, ReaderSession(ReaderMode.AI), practice) { listOf("a", "b", "c") }
        assertTrue(state.checksMode)
        assertEquals(1, state.activeFocus)
        assertEquals(2, state.nextAyah)
        assertEquals(listOf(1), state.dockAyat)
        assertEquals(1, state.markedAyah)
        assertEquals(setOf(0, 1, 2), state.markedWords)

        val read = deriveSession(reader, ReaderSession(ReaderMode.MEMORIZE, revealedAyat = setOf(2)), PracticeState()) { emptyList() }
        assertFalse(read.checksMode)
        assertEquals(listOf(1, 2, 3), read.dockAyat)
        assertTrue(read.isMasked(1))
        assertFalse(read.isMasked(2))
    }
}
