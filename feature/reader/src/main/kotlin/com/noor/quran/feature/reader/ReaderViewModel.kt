package com.noor.quran.feature.reader

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noor.quran.core.data.ports.ScriptureReader
import com.noor.quran.core.data.ports.SurahCatalog
import com.noor.quran.core.data.ports.TranslationCatalog
import com.noor.quran.core.data.ports.WordByWordReader
import com.noor.quran.core.model.ArabicScript
import com.noor.quran.core.model.AyahText
import com.noor.quran.core.model.AyahWords
import com.noor.quran.core.model.ReaderSettings
import com.noor.quran.core.model.Surah
import com.noor.quran.core.model.SurahText
import com.noor.quran.core.model.TranslationInfo
import com.noor.quran.core.settings.InMemorySettingsStore
import com.noor.quran.core.settings.SettingsStore
import kotlinx.coroutines.flow.StateFlow

/** What the reader can show (iOS `ReaderState`). */
public sealed interface ReaderContent {
    public data object Loading : ReaderContent

    public data class Ready(val surah: Surah, val text: SurahText, val credit: String) : ReaderContent

    public data object Unavailable : ReaderContent
}

/**
 * One ayah as the list draws it. Built once per surah or settings change in
 * the view model, never on each recomposition: splitting Arabic into words
 * walks the text and allocates one string per word.
 */
@Immutable
public data class AyahDisplay(
    val ayah: AyahText,
    /** Uthmani text, or the IndoPak words joined when that script is chosen. */
    val arabicText: String,
    /** Words for the word grid; empty unless word-by-word is on. */
    val words: List<String>,
    val ayahWords: AyahWords?,
) {
    val number: Int get() = ayah.ayah
}

/** The reader's one immutable state (iOS `ReaderViewModel`'s published fields). */
@Immutable
public data class ReaderUiState(
    val content: ReaderContent = ReaderContent.Loading,
    val settings: ReaderSettings = ReaderSettings.DEFAULT,
    /** The chosen script, or the language's default (iOS `effectiveScript`). */
    val script: ArabicScript = ArabicScript.UTHMANI,
    val ayat: List<AyahDisplay> = emptyList(),
    val availableGlossLanguages: List<String> = emptyList(),
    val currentTranslation: TranslationInfo? = null,
)

/**
 * Loads one surah with its translation and the optional IndoPak and
 * word-by-word data, and follows the reader's settings (iOS `ReaderViewModel`).
 * Also backs [ReaderSettingsSheet], which Profile opens on its own.
 */
public class ReaderViewModel(
    surah: Int,
    catalog: SurahCatalog,
    reader: ScriptureReader,
    translations: TranslationCatalog,
    public val languageCode: String,
    settings: SettingsStore = InMemorySettingsStore(),
    wordByWord: WordByWordReader? = null,
) : ViewModel() {
    public val surahNumber: Int = surah

    internal val content: ReaderContentModel = ReaderContentModel(
        surahNumber = surah,
        languageCode = languageCode,
        catalog = catalog,
        reader = reader,
        translations = translations,
        settingsStore = settings,
        wordByWord = wordByWord,
        scope = viewModelScope,
    )

    public val uiState: StateFlow<ReaderUiState> = content.state

    /** Reads the settings, starts following them and loads the surah. */
    public fun load() {
        content.load()
    }

    /** [load] once; later calls (a rotation, a second screen) do nothing. */
    public fun ensureLoaded() {
        content.ensureLoaded()
    }

    /** Loads the surah text again (the offline screen's "Try again"). */
    public fun retry() {
        content.retry()
    }

    public fun updateSettings(change: (ReaderSettings) -> ReaderSettings) {
        content.updateSettings(change)
    }

    /** The words of [ayahNumber] in the shown script (for the checks sheet). */
    public fun arabicWords(ayahNumber: Int): List<String> = content.arabicWords(ayahNumber)
}
