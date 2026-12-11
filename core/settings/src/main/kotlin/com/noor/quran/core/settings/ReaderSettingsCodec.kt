package com.noor.quran.core.settings

import com.noor.quran.core.model.AppAppearance
import com.noor.quran.core.model.ArabicScript
import com.noor.quran.core.model.ReaderSettings
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

/**
 * Field-by-field JSON codec for [ReaderSettings].
 * Any corrupt or partial payload falls back to defaults per field instead of
 * throwing, matching web `parseReaderSettings` and iOS `ReaderSettings.init(from:)`.
 */
public object ReaderSettingsCodec {
    private val json = Json { ignoreUnknownKeys = true }

    public fun encode(settings: ReaderSettings): String {
        val clamped = settings.clamped()
        val obj = buildJsonObject {
            put("showArabic", clamped.showArabic)
            put("showTranslation", clamped.showTranslation)
            put("showTransliteration", clamped.showTransliteration)
            put("showWordByWord", clamped.showWordByWord)
            put("translationByLanguage", clamped.translationByLanguage.toJsonObject())
            put("wordByWordByLanguage", clamped.wordByWordByLanguage.toJsonObject())
            put("arabicScript", clamped.arabicScript?.name?.lowercase())
            put("arabicFontSize", clamped.arabicFontSize)
            put("translationFontSize", clamped.translationFontSize)
            put("appLanguageCode", clamped.appLanguageCode)
            put("countryCode", clamped.countryCode)
            put("appearance", clamped.appearance?.rawValue)
            put("hasCompletedOnboarding", clamped.hasCompletedOnboarding)
            put("showTajweedChecks", clamped.showTajweedChecks)
        }
        return obj.toString()
    }

    public fun decode(raw: String?): ReaderSettings {
        if (raw.isNullOrBlank()) return ReaderSettings.DEFAULT
        val obj = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
            ?: return ReaderSettings.DEFAULT

        val defaults = ReaderSettings.DEFAULT
        return ReaderSettings(
            showArabic = obj.booleanField("showArabic") ?: defaults.showArabic,
            showTranslation = obj.booleanField("showTranslation") ?: defaults.showTranslation,
            showTransliteration = obj.booleanField("showTransliteration") ?: defaults.showTransliteration,
            showWordByWord = obj.booleanField("showWordByWord") ?: defaults.showWordByWord,
            translationByLanguage = obj.stringMapField("translationByLanguage") ?: defaults.translationByLanguage,
            wordByWordByLanguage = obj.stringMapField("wordByWordByLanguage") ?: defaults.wordByWordByLanguage,
            arabicScript = parseScript(obj.stringField("arabicScript")),
            arabicFontSize = obj.intField("arabicFontSize")?.let(ReaderSettings::clampArabic),
            translationFontSize = obj.intField("translationFontSize")?.let(ReaderSettings::clampTranslation),
            appLanguageCode = obj.stringField("appLanguageCode"),
            countryCode = obj.stringField("countryCode"),
            appearance = AppAppearance.fromRaw(obj.stringField("appearance")),
            hasCompletedOnboarding = obj.booleanField("hasCompletedOnboarding") ?: defaults.hasCompletedOnboarding,
            showTajweedChecks = obj.booleanField("showTajweedChecks") ?: defaults.showTajweedChecks,
        )
    }

    private fun parseScript(raw: String?): ArabicScript? = when (raw?.lowercase()) {
        "uthmani" -> ArabicScript.UTHMANI
        "indopak" -> ArabicScript.INDOPAK
        else -> null
    }

    private fun Map<String, String>.toJsonObject(): JsonObject = buildJsonObject {
        forEach { (k, v) -> put(k, v) }
    }

    private fun JsonObject.booleanField(key: String): Boolean? =
        (this[key] as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull

    private fun JsonObject.intField(key: String): Int? =
        (this[key] as? JsonPrimitive)?.takeIf { !it.isString }?.intOrNull

    private fun JsonObject.stringField(key: String): String? {
        val element = this[key] ?: return null
        if (element is JsonNull) return null
        val primitive = element as? JsonPrimitive ?: return null
        return if (primitive.isString) primitive.content else null
    }

    private fun JsonObject.stringMapField(key: String): Map<String, String>? {
        val element = this[key] as? JsonObject ?: return null
        val result = LinkedHashMap<String, String>(element.size)
        for ((k, v) in element) {
            val primitive = v as? JsonPrimitive ?: continue
            if (primitive.isString) result[k] = primitive.content
        }
        return result
    }
}
