package com.noor.quran.core.design

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.sp
import com.noor.quran.core.model.ArabicScript

/**
 * Quran reading typography and clamped font-size ranges, matching iOS
 * `QuranTypography.swift` and the web reader (`reader-settings.ts`).
 *
 * Uses bundled Quran fonts when placed in `core/design/src/main/res/font/`
 * alongside their OFL license files, and falls back to the platform serif
 * font when no custom font resource is bundled yet.
 */
object QuranTypography {
    val ARABIC_SIZES: IntRange = 20..56
    val TRANSLATION_SIZES: IntRange = 13..26

    fun clampedArabicSize(sizeSp: Int): Int = sizeSp.coerceIn(ARABIC_SIZES)

    fun clampedTranslationSize(sizeSp: Int): Int = sizeSp.coerceIn(TRANSLATION_SIZES)

    fun arabic(script: ArabicScript, sizeSp: Int): TextStyle {
        val clamped = clampedArabicSize(sizeSp)
        val lineHeightMultiplier = when (script) {
            ArabicScript.UTHMANI -> 1.85f
            ArabicScript.INDOPAK -> 2.0f
        }
        return TextStyle(
            fontFamily = fontFamilyFor(script),
            fontWeight = FontWeight.Normal,
            fontSize = clamped.sp,
            lineHeight = (clamped * lineHeightMultiplier).sp,
            textDirection = TextDirection.Rtl,
        )
    }

    fun translation(sizeSp: Int): TextStyle {
        val clamped = clampedTranslationSize(sizeSp)
        return TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Normal,
            fontSize = clamped.sp,
            lineHeight = (clamped * 1.55f).sp,
        )
    }

    private fun fontFamilyFor(script: ArabicScript): FontFamily = when (script) {
        // When OFL-licensed amiri_quran_regular.ttf / indopak_nastaleeq.ttf are
        // placed in res/font/, wire FontFamily(Font(R.font.<name>)) here.
        ArabicScript.UTHMANI -> FontFamily.Serif
        ArabicScript.INDOPAK -> FontFamily.Serif
    }
}
