package com.noor.quran.core.design

import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.sp
import com.noor.quran.core.model.ArabicScript
import org.junit.Assert.assertEquals
import org.junit.Test

class QuranTypographyTest {
    @Test
    fun clampsArabicFontSizes() {
        assertEquals(20, QuranTypography.clampedArabicSize(10))
        assertEquals(24, QuranTypography.clampedArabicSize(24))
        assertEquals(56, QuranTypography.clampedArabicSize(90))
    }

    @Test
    fun clampsTranslationFontSizes() {
        assertEquals(13, QuranTypography.clampedTranslationSize(8))
        assertEquals(16, QuranTypography.clampedTranslationSize(16))
        assertEquals(26, QuranTypography.clampedTranslationSize(40))
    }

    @Test
    fun arabicBuildsClampedRtlTextStyleForBothScripts() {
        val uthmaniLow = QuranTypography.arabic(ArabicScript.UTHMANI, sizeSp = 12)
        assertEquals(20.sp, uthmaniLow.fontSize)
        assertEquals(TextDirection.Rtl, uthmaniLow.textDirection)

        val indopakHigh = QuranTypography.arabic(ArabicScript.INDOPAK, sizeSp = 72)
        assertEquals(56.sp, indopakHigh.fontSize)
        assertEquals(TextDirection.Rtl, indopakHigh.textDirection)
    }

    @Test
    fun translationBuildsClampedTextStyle() {
        assertEquals(13.sp, QuranTypography.translation(sizeSp = 6).fontSize)
        assertEquals(15.sp, QuranTypography.translation(sizeSp = 15).fontSize)
        assertEquals(26.sp, QuranTypography.translation(sizeSp = 40).fontSize)
    }
}
