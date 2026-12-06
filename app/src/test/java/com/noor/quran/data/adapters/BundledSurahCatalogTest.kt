package com.noor.quran.data.adapters

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BundledSurahCatalogTest {
    private val catalog = BundledSurahCatalog()

    @Test
    fun findReturnsSurahByNumber() = runTest {
        assertEquals("Al-Fatihah", catalog.find(1)?.nameTransliterated)
    }

    @Test
    fun findReturnsNullWhenNotFound() = runTest {
        assertNull(catalog.find(999))
    }
}
