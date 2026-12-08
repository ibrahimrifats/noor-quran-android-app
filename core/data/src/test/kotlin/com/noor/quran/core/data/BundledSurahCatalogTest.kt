package com.noor.quran.core.data

import com.noor.quran.core.data.adapters.BundledSurahCatalog
import com.noor.quran.core.model.RevelationPlace
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BundledSurahCatalogTest {
    private val catalog = BundledSurahCatalog()

    @Test fun listsAll114() = runTest { assertEquals(114, catalog.list().size) }

    @Test fun findsBySurahNumber() = runTest {
        val baqarah = catalog.find(2)!!
        assertEquals("al-baqarah", baqarah.slug)
        assertEquals(286, baqarah.ayahCount)
        assertEquals(RevelationPlace.MEDINAN, baqarah.revelationPlace)
    }

    @Test fun unknownNumberIsNull() = runTest { assertNull(catalog.find(999)) }
}
