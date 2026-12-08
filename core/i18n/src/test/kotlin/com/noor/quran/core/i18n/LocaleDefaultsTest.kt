package com.noor.quran.core.i18n

import com.noor.quran.core.model.ArabicScript
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocaleDefaultsTest {
    @Test fun bengaliDefaultsToIndopak() = assertEquals(ArabicScript.INDOPAK, LocaleDefaults.arabicScript("bn"))

    @Test fun englishDefaultsToUthmani() = assertEquals(ArabicScript.UTHMANI, LocaleDefaults.arabicScript("en"))

    @Test fun urduIsRightToLeft() = assertTrue(LocaleDefaults.isRightToLeft("ur"))
}
