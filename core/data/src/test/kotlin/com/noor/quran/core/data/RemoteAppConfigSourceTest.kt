package com.noor.quran.core.data

import com.noor.quran.core.data.adapters.RemoteAppConfigSource
import com.noor.quran.core.model.Feature
import com.noor.quran.core.network.HttpResponse
import com.noor.quran.core.storage.InMemoryFileStore
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteAppConfigSourceTest {
    private val url = "https://site.test/quran/app-config.json"

    private fun source(http: FakeHttp, supabaseUrl: String = "https://abc.supabase.co") =
        RemoteAppConfigSource(url, supabaseUrl, http, InMemoryFileStore())

    @Test fun startsFromTheBundledCopyAndResolvesStorage() = runTest {
        val config = source(FakeHttp(emptyMap())).current()
        assertEquals("https://abc.supabase.co/storage/v1/object/public/quran", config.dataBaseUrls.first())
        assertTrue(config.audio.sources.first().startsWith("https://everyayah.com/"))
    }

    @Test fun withoutSupabaseTheSiteCopyIsUsedAlone() = runTest {
        val config = source(FakeHttp(emptyMap()), supabaseUrl = "").current()
        assertEquals(listOf("https://learnquranwithai.org/quran"), config.dataBaseUrls)
    }

    @Test fun aBrokenDownloadKeepsTheCurrentConfig() = runTest {
        val source = source(FakeHttp(mapOf(url to HttpResponse.Ok("{not json".encodeToByteArray(), null))))
        assertEquals(source.current(), source.refresh())
    }

    @Test fun featuresMissingFromTheFileAreOn() = runTest {
        val json = """{"contractVersion":1,"data":{"baseUrls":["https://a.test"]},"api":{"baseUrl":"https://a.test"},
            "audio":{"reciter":"r","sources":["https://b.test"],"startTimeoutMs":8000},
            "minAppVersion":{"ios":"1.0.0","android":"1.0.0"},"features":{"tafseer":false}}"""
        val config = source(FakeHttp(mapOf(url to HttpResponse.Ok(json.encodeToByteArray(), null)))).refresh()
        assertEquals(false, config.isEnabled(Feature.TAFSEER))
        assertEquals(true, config.isEnabled(Feature.VERSE_CARDS))
    }
}
