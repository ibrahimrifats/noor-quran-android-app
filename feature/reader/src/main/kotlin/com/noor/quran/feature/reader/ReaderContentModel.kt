package com.noor.quran.feature.reader

import com.noor.quran.core.data.ports.GlossLanguageResolver
import com.noor.quran.core.data.ports.ScriptureReader
import com.noor.quran.core.data.ports.SurahCatalog
import com.noor.quran.core.data.ports.TranslationCatalog
import com.noor.quran.core.data.ports.WordByWordReader
import com.noor.quran.core.i18n.LocaleDefaults
import com.noor.quran.core.model.ArabicScript
import com.noor.quran.core.model.AyahText
import com.noor.quran.core.model.AyahWords
import com.noor.quran.core.model.ReaderSettings
import com.noor.quran.core.model.Surah
import com.noor.quran.core.model.SurahText
import com.noor.quran.core.model.TranslationInfo
import com.noor.quran.core.settings.SettingsStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The reader's loading logic as a plain class on a given [scope], so both
 * [ReaderViewModel] and Verse Flow (which swaps surahs and cancels the old
 * scope) can use it. A port of iOS `ReaderViewModel`.
 */
internal class ReaderContentModel(
    val surahNumber: Int,
    val languageCode: String,
    private val catalog: SurahCatalog,
    private val reader: ScriptureReader,
    val translations: TranslationCatalog,
    val settingsStore: SettingsStore,
    private val wordByWord: WordByWordReader?,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(ReaderUiState(script = LocaleDefaults.arabicScript(languageCode)))
    val state: StateFlow<ReaderUiState> = _state.asStateFlow()

    private var indopakByAyah: Map<Int, List<String>> = emptyMap()
    private var wordsByAyah: Map<Int, AyahWords> = emptyMap()
    private var uthmaniWordsByAyah: Map<Int, List<String>> = emptyMap()
    private var settingsJob: Job? = null
    private var contentJob: Job? = null
    private var started = false

    private val settings: ReaderSettings get() = _state.value.settings

    fun ensureLoaded() {
        if (!started) load()
    }

    fun load() {
        started = true
        contentJob?.cancel()
        contentJob = scope.launch {
            val current = runCatching { settingsStore.settings.first() }.getOrDefault(ReaderSettings.DEFAULT)
            _state.update { it.copy(settings = current, script = scriptFor(current)) }
            startObservingSettings()
            reloadContent()
        }
    }

    fun retry() {
        contentJob?.cancel()
        contentJob = scope.launch { reloadContent() }
    }

    fun updateSettings(change: (ReaderSettings) -> ReaderSettings) {
        scope.launch { settingsStore.update(change) }
    }

    /** Words for the word grid and the checks sheet, in the shown script (iOS `arabicWords(for:)`). */
    fun arabicWords(ayahNumber: Int): List<String> {
        val ready = _state.value.content as? ReaderContent.Ready ?: return emptyList()
        val ayah = ready.text.ayat.firstOrNull { it.ayah == ayahNumber } ?: return emptyList()
        return wordsFor(ayah, _state.value.script)
    }

    private fun wordsFor(ayah: AyahText, script: ArabicScript): List<String> {
        if (script == ArabicScript.INDOPAK) {
            val words = indopakByAyah[ayah.ayah]
            if (!words.isNullOrEmpty()) return words
        }
        return uthmaniWordsByAyah[ayah.ayah] ?: split(ayah.arabic)
    }

    private fun startObservingSettings() {
        if (settingsJob != null) return
        settingsJob = scope.launch {
            settingsStore.settings.collect { updated -> apply(updated) }
        }
    }

    private suspend fun apply(updated: ReaderSettings) {
        val previous = settings
        if (previous == updated) return
        _state.update { it.copy(settings = updated, script = scriptFor(updated)) }
        val translationChanged = previous.translationId(languageCode) != updated.translationId(languageCode)
        val scriptChanged = previous.arabicScript != updated.arabicScript
        val wordsChanged = previous.showWordByWord != updated.showWordByWord ||
            previous.showTransliteration != updated.showTransliteration ||
            previous.wordByWordLanguage(languageCode) != updated.wordByWordLanguage(languageCode)

        val ready = _state.value.content as? ReaderContent.Ready
        when {
            translationChanged -> {
                contentJob?.cancel()
                contentJob = scope.launch { reloadContent() }
            }
            (scriptChanged || wordsChanged) && ready != null -> {
                loadOptionalEnhancements(ready.surah, ready.text)
                rebuildRows(ready.text)
            }
        }
    }

    private suspend fun reloadContent() {
        _state.update { it.copy(content = ReaderContent.Loading) }
        val surah = try {
            catalog.find(surahNumber)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        if (surah == null) {
            _state.update { it.copy(content = ReaderContent.Unavailable) }
            return
        }
        try {
            val translationInfo = resolveTranslation()
            val text = reader.read(surahNumber, translationInfo.id)
            if (text == null) {
                _state.update { it.copy(content = ReaderContent.Unavailable) }
                return
            }
            val creditInfo = creditFor(text.translationId, translationInfo)
            rebuildRows(text)
            _state.update {
                it.copy(
                    content = ReaderContent.Ready(surah, text, creditInfo.sourceUrl),
                    currentTranslation = creditInfo,
                )
            }
            loadOptionalEnhancements(surah, text)
            rebuildRows(text)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            _state.update { it.copy(content = ReaderContent.Unavailable) }
        }
    }

    private suspend fun resolveTranslation(): TranslationInfo {
        val chosenId = settings.translationId(languageCode)
        if (chosenId != null) {
            val match = listOrEmpty().firstOrNull { it.id == chosenId }
            if (match != null) return match
        }
        return translations.defaultFor(languageCode)
    }

    private suspend fun creditFor(translationId: String, fallback: TranslationInfo): TranslationInfo {
        if (translationId == fallback.id) return fallback
        return listOrEmpty().firstOrNull { it.id == translationId } ?: fallback
    }

    private suspend fun listOrEmpty(): List<TranslationInfo> = try {
        translations.list()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        emptyList()
    }

    private suspend fun loadOptionalEnhancements(surah: Surah, text: SurahText) {
        val current = settings
        if (scriptFor(current) == ArabicScript.INDOPAK && indopakByAyah.isEmpty()) {
            val rows = optional { reader.indopakWords(surah.number) }
            if (rows != null) indopakByAyah = rows
        }
        if (current.showWordByWord && uthmaniWordsByAyah.isEmpty()) {
            val ayat = text.ayat
            uthmaniWordsByAyah = withContext(Dispatchers.Default) {
                ayat.associate { it.ayah to split(it.arabic) }
            }
        }
        val wbw = wordByWord ?: return
        if (!current.showWordByWord && !current.showTransliteration) return
        if (_state.value.availableGlossLanguages.isEmpty()) {
            val languages = optional { wbw.glossLanguages() }.orEmpty()
            _state.update { it.copy(availableGlossLanguages = languages) }
        }
        val gloss = GlossLanguageResolver.resolve(
            chosen = current.wordByWordLanguage(languageCode),
            locale = languageCode,
            available = _state.value.availableGlossLanguages,
        )
        val rows = optional { wbw.words(surah.number, gloss) }
        if (rows != null) wordsByAyah = rows.associateBy { it.ayah }
    }

    /** Recomputes the per-ayah rows: O(ayat) once per change, not per frame. */
    private fun rebuildRows(text: SurahText) {
        val current = settings
        val script = scriptFor(current)
        val rows = text.ayat.map { ayah ->
            val indopak = if (script == ArabicScript.INDOPAK) indopakByAyah[ayah.ayah] else null
            AyahDisplay(
                ayah = ayah,
                arabicText = if (!indopak.isNullOrEmpty()) indopak.joinToString(" ") else ayah.arabic,
                words = if (current.showWordByWord) wordsFor(ayah, script) else emptyList(),
                ayahWords = wordsByAyah[ayah.ayah],
            )
        }
        _state.update { it.copy(ayat = rows) }
    }

    private fun scriptFor(s: ReaderSettings): ArabicScript =
        s.arabicScript ?: LocaleDefaults.arabicScript(languageCode)

    private suspend fun <T> optional(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    private companion object {
        private val WHITESPACE = Regex("\\s+")

        fun split(arabic: String): List<String> = arabic.split(WHITESPACE).filter { it.isNotEmpty() }
    }
}
