package com.noor.quran.core.storage

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DiskFileStoreTest {
    @get:Rule val folder = TemporaryFolder()

    private fun store() = DiskFileStore(folder.root, clock = { 1_000L })

    @Test fun writesAndReadsBackWithEtag() = runTest {
        val store = store()
        store.write("arabic/1.json", byteArrayOf(1, 2, 3), "\"abc\"")
        val file = store.read("arabic/1.json")!!
        assertArrayEquals(byteArrayOf(1, 2, 3), file.bytes)
        assertEquals("\"abc\"", file.etag)
    }

    @Test fun missingFileIsNull() = runTest {
        assertNull(store().read("arabic/2.json"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun refusesPathTraversal() = runTest {
        store().write("../outside.json", byteArrayOf(1), null)
    }

    @Test(expected = IllegalArgumentException::class)
    fun refusesAbsolutePaths() = runTest {
        store().read("/etc/hosts")
    }
}
