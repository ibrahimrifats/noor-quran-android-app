package com.noor.quran.feature.reader

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noor.quran.core.audio.PlaybackState
import com.noor.quran.core.audio.RecitationAudio
import com.noor.quran.core.data.ports.BookmarkStore
import com.noor.quran.core.data.ports.LikeStore
import com.noor.quran.core.data.ports.ScriptureReader
import com.noor.quran.core.data.ports.SurahCatalog
import com.noor.quran.core.data.ports.TranslationCatalog
import com.noor.quran.core.data.ports.WordByWordReader
import com.noor.quran.core.model.AyahRef
import com.noor.quran.core.model.BookmarkLimitReachedException
import com.noor.quran.core.model.Surah
import com.noor.quran.core.settings.SettingsStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Verse Flow's own state: where the reader is, and what the pager overlays show. */
internal data class VerseFlowLocal(
    val surahNumber: Int,
    val activeAyah: Int,
    val allSurahs: List<Surah> = emptyList(),
    val surahQuery: String = "",
    val bookmarkLimitReached: Boolean = false,
    /** Bumps on every jump, so the pager restarts at [activeAyah] even within one surah. */
    val jumpId: Int = 0,
)

@Immutable
internal data class VerseFlowUiState(
    val surahNumber: Int,
    val activeAyah: Int,
    val reader: ReaderUiState = ReaderUiState(),
    val liked: Set<AyahRef> = emptySet(),
    val bookmarked: Set<AyahRef> = emptySet(),
    val filteredSurahs: List<Surah> = emptyList(),
    val surahQuery: String = "",
    val bookmarkLimitReached: Boolean = false,
    val jumpId: Int = 0,
    val audioStatus: AyahAudioStatus = AyahAudioStatus(),
)

/**
 * Verse Flow: one ayah per full-height page (iOS `VerseFlowView`). Keeps the
 * reader's place (surah and ayah) in [savedState], so it survives a tab
 * switch and process death. Holds one surah at a time: switching surah
 * cancels the old one's loading scope and drops its text.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class VerseFlowViewModel(
    initialSurah: Int,
    private val catalog: SurahCatalog,
    private val scripture: ScriptureReader,
    val translations: TranslationCatalog,
    val settingsStore: SettingsStore,
    private val wordByWord: WordByWordReader?,
    private val bookmarks: BookmarkStore,
    private val likes: LikeStore,
    val languageCode: String,
    audio: RecitationAudio? = null,
    private val savedState: SavedStateHandle = SavedStateHandle(),
    private val random: Random = Random.Default,
) : ViewModel() {
    private val local = MutableStateFlow(
        VerseFlowLocal(
            surahNumber = savedState[KEY_SURAH] ?: initialSurah,
            activeAyah = savedState[KEY_AYAH] ?: 1,
        ),
    )
    private val audio: AyahAudioController? = audio?.let { AyahAudioController(it, viewModelScope) }
    val hasAudio: Boolean get() = audio != null
    private var appliedInitial: Int = savedState[KEY_INITIAL] ?: initialSurah
    private var contentScope: CoroutineScope? = null
    private val _content = MutableStateFlow(newContent(local.value.surahNumber))

    /** The surah being shown; the settings sheet edits through it. */
    internal val content: StateFlow<ReaderContentModel> = _content

    val uiState: StateFlow<VerseFlowUiState> = combine(
        _content.flatMapLatest { it.state },
        local,
        likes.all().catch { emit(emptySet()) },
        bookmarks.all().map { list -> list.map { it.ayah }.toSet() }.catch { emit(emptySet()) },
    ) { reader, l, liked, saved ->
        VerseFlowUiState(
            surahNumber = l.surahNumber,
            activeAyah = l.activeAyah,
            reader = reader,
            liked = liked,
            bookmarked = saved,
            filteredSurahs = filterSurahs(l.allSurahs, l.surahQuery),
            surahQuery = l.surahQuery,
            bookmarkLimitReached = l.bookmarkLimitReached,
            jumpId = l.jumpId,
        )
    }.combine(audioStatusFlow()) { state, audio -> state.copy(audioStatus = audio) }
        .stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        VerseFlowUiState(local.value.surahNumber, local.value.activeAyah),
    )

    init {
        savedState[KEY_INITIAL] = appliedInitial
        viewModelScope.launch {
            val all = try {
                catalog.list()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }
            local.update { it.copy(allSurahs = all) }
        }
        _content.value.load()
    }

    /** The app asked for another starting surah (e.g. from the list reader); a repeat of the same one keeps the place. */
    fun openInitial(surah: Int) {
        if (surah == appliedInitial) return
        appliedInitial = surah
        savedState[KEY_INITIAL] = surah
        switchSurah(surah, 1)
    }

    fun onActiveAyah(ayah: Int) {
        if (local.value.activeAyah == ayah) return
        local.update { it.copy(activeAyah = ayah) }
        savedState[KEY_AYAH] = ayah
    }

    fun retry() = _content.value.retry()

    fun switchSurah(surah: Int, ayah: Int) {
        if (surah !in Surah.NUMBERS) return
        local.update { it.copy(surahNumber = surah, activeAyah = ayah, surahQuery = "", jumpId = it.jumpId + 1) }
        savedState[KEY_SURAH] = surah
        savedState[KEY_AYAH] = ayah
        contentScope?.cancel()
        _content.value = newContent(surah).also { it.load() }
    }

    fun jumpToRandomAyah() {
        val surahs = local.value.allSurahs
        if (surahs.isEmpty()) return
        val picked = surahs[random.nextInt(surahs.size)]
        switchSurah(picked.number, random.nextInt(1, maxOf(1, picked.ayahCount) + 1))
    }

    fun setSurahQuery(query: String) = local.update { it.copy(surahQuery = query) }

    fun toggleLike(ayah: Int) {
        val ref = refOf(ayah) ?: return
        viewModelScope.launch { runCatchingPort { likes.toggle(ref) } }
    }

    fun toggleBookmark(ayah: Int) {
        val ref = refOf(ayah) ?: return
        viewModelScope.launch {
            try {
                bookmarks.toggle(ref)
            } catch (e: CancellationException) {
                throw e
            } catch (_: BookmarkLimitReachedException) {
                local.update { it.copy(bookmarkLimitReached = true) }
            } catch (_: Exception) {
                // Saving failed on the device; the icon keeps showing the stored state.
            }
        }
    }

    fun consumeBookmarkLimit() = local.update { it.copy(bookmarkLimitReached = false) }

    /** Exactly the text iOS shares: Arabic, translation, reference and the translation credit. */
    fun shareText(ayah: Int): String? {
        val ready = uiState.value.reader.content as? ReaderContent.Ready ?: return null
        val text = ready.text.ayat.firstOrNull { it.ayah == ayah } ?: return null
        val surah = ready.surah
        return "${text.arabic}\n\n${text.translation}\n\n— ${surah.nameTransliterated} (${surah.number}:${text.ayah})\n${ready.credit}"
    }

    fun togglePlay(ayah: Int) {
        val ref = refOf(ayah) ?: return
        audio?.toggle(ref)
    }

    fun stopAudio() {
        audio?.stop()
    }

    override fun onCleared() {
        audio?.stop()
    }

    private fun audioStatusFlow() =
        (audio?.state ?: MutableStateFlow(PlaybackState.Idle)).map { it.toStatus() }.distinctUntilChanged()

    private fun refOf(ayah: Int): AyahRef? = runCatching { AyahRef(local.value.surahNumber, ayah) }.getOrNull()

    private fun newContent(surah: Int): ReaderContentModel {
        val scope = CoroutineScope(viewModelScope.coroutineContext + Job(viewModelScope.coroutineContext[Job]))
        contentScope = scope
        return ReaderContentModel(
            surahNumber = surah,
            languageCode = languageCode,
            catalog = catalog,
            reader = scripture,
            translations = translations,
            settingsStore = settingsStore,
            wordByWord = wordByWord,
            scope = scope,
        )
    }

    private suspend fun runCatchingPort(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // A failed like stays as it was; nothing else depends on it.
        }
    }

    companion object {
        private const val KEY_SURAH = "verseFlow.surah"
        private const val KEY_AYAH = "verseFlow.ayah"
        private const val KEY_INITIAL = "verseFlow.initialSurah"

        /** iOS surah picker search: number, transliterated, translated or Arabic name. */
        fun filterSurahs(all: List<Surah>, query: String): List<Surah> {
            val q = query.trim()
            if (q.isEmpty()) return all
            val number = q.toIntOrNull()
            return all.filter { s ->
                (number != null && s.number == number) ||
                    s.nameTransliterated.contains(q, ignoreCase = true) ||
                    s.nameTranslated.contains(q, ignoreCase = true) ||
                    s.nameArabic.contains(q)
            }
        }
    }
}
