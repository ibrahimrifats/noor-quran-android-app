package com.noor.quran.feature.reader

import androidx.compose.runtime.Immutable
import com.noor.quran.core.data.ports.TranslationCatalog
import com.noor.quran.core.model.TranslationInfo
import com.noor.quran.core.settings.SettingsStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import java.util.Locale

public data class TranslationGroup(
    val languageCode: String,
    val languageName: String,
    val translations: List<TranslationInfo>,
)

@Immutable
public data class TranslationPickerState(
    val query: String = "",
    val allTranslations: List<TranslationInfo> = emptyList(),
    val groups: List<TranslationGroup> = emptyList(),
    val selectedId: String? = null,
    val isLoading: Boolean = false,
)

/** The searchable translation list grouped by language (iOS `TranslationPickerModel`). */
public class TranslationPickerModel(
    private val catalog: TranslationCatalog,
    private val settings: SettingsStore,
    private val languageCode: String,
    private val displayLocale: Locale = Locale.getDefault(),
) {
    private val _state = MutableStateFlow(TranslationPickerState())
    public val state: StateFlow<TranslationPickerState> = _state.asStateFlow()

    public suspend fun load() {
        _state.update { it.copy(isLoading = true) }
        val current = runCatching { settings.settings.first() }.getOrNull()
        var selected = current?.translationId(languageCode)
        val all = safely { catalog.list() }.orEmpty()
        if (selected == null) selected = safely { catalog.defaultFor(languageCode) }?.id
        _state.update {
            it.copy(
                allTranslations = all,
                groups = groupAndFilter(all, it.query, displayLocale),
                selectedId = selected,
                isLoading = false,
            )
        }
    }

    public fun setQuery(query: String) {
        _state.update { it.copy(query = query, groups = groupAndFilter(it.allTranslations, query, displayLocale)) }
    }

    public suspend fun select(translation: TranslationInfo) {
        _state.update { it.copy(selectedId = translation.id) }
        settings.update { s -> s.copy(translationByLanguage = s.translationByLanguage + (languageCode to translation.id)) }
    }

    private suspend fun <T> safely(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    public companion object {
        /** "english_saheeh" → "Saheeh"; "bengali_abu_bakr" → "Abu Bakr". */
        public fun displayName(translation: TranslationInfo): String {
            val parts = translation.id.split("_")
            return if (parts.size > 1) {
                parts.drop(1).joinToString(" ") { it.capitalizeWord() }
            } else {
                translation.id.capitalizeWord()
            }
        }

        public fun groupAndFilter(
            translations: List<TranslationInfo>,
            query: String,
            displayLocale: Locale = Locale.getDefault(),
        ): List<TranslationGroup> {
            val trimmed = query.trim()
            val filtered = translations.filter { info ->
                if (trimmed.isEmpty()) return@filter true
                val langName = Locale.forLanguageTag(info.languageCode).getDisplayLanguage(displayLocale)
                langName.contains(trimmed, ignoreCase = true) ||
                    displayName(info).contains(trimmed, ignoreCase = true) ||
                    info.id.contains(trimmed, ignoreCase = true) ||
                    info.languageCode.contains(trimmed, ignoreCase = true)
            }
            return filtered.groupBy { it.languageCode }
                .map { (code, items) ->
                    TranslationGroup(code, languageName(code, displayLocale), items)
                }
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.languageName })
        }

        internal fun languageName(code: String, displayLocale: Locale): String {
            val name = Locale.forLanguageTag(code).getDisplayLanguage(displayLocale)
            return if (name.isEmpty() || name == code) {
                code.uppercase(displayLocale)
            } else {
                name.replaceFirstChar { it.titlecase(displayLocale) }
            }
        }

        private fun String.capitalizeWord(): String =
            lowercase(Locale.ROOT).replaceFirstChar { it.titlecase(Locale.ROOT) }
    }
}
