package com.noor.quran.core.audio

import com.noor.quran.core.model.AyahRef
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class AyahAudioUrlsTest {
    @Test
    fun fileNameUsesAsciiDigitsEvenOnAnArabicDevice() {
        val saved = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("ar"))
            assertEquals("002255.mp3", AyahAudioUrls.fileName(AyahRef(2, 255)))
        } finally {
            Locale.setDefault(saved)
        }
    }

    @Test
    fun urlsFollowSourceOrderWithoutDoubleSlashes() {
        val urls = AyahAudioUrls.forAyah(AyahRef(1, 1), listOf("https://a.example/x/", "https://b.example/y"))
        assertEquals(listOf("https://a.example/x/001001.mp3", "https://b.example/y/001001.mp3"), urls)
    }
}
