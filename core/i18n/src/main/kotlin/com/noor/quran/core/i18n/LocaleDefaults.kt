package com.noor.quran.core.i18n

import com.noor.quran.core.model.ArabicScript

/**
 * Per-language defaults, the same as the web (apps/web/src/lib/reader/arabic-script.ts
 * and src/config/languages.ts). The UI text itself is generated into
 * src/main/res by the web repo's `pnpm data:mobile-strings`: never edit it here.
 */
public object LocaleDefaults {
    /** South Asian readers grew up with the IndoPak script. */
    private val INDOPAK_LANGUAGES = setOf("bn", "ur", "hi", "as", "pa")

    private val RTL_LANGUAGES = setOf("ar", "ckb", "ps", "fa", "ur", "ug")

    public fun arabicScript(languageCode: String): ArabicScript =
        if (languageCode in INDOPAK_LANGUAGES) ArabicScript.INDOPAK else ArabicScript.UTHMANI

    public fun isRightToLeft(languageCode: String): Boolean = languageCode in RTL_LANGUAGES
}
