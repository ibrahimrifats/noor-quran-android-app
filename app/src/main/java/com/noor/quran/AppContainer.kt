package com.noor.quran

import android.content.Context
import com.noor.quran.core.data.adapters.BundledSurahCatalog
import com.noor.quran.core.data.adapters.CachedQuranDataFiles
import com.noor.quran.core.data.adapters.RemoteAppConfigSource
import com.noor.quran.core.data.adapters.StaticScriptureReader
import com.noor.quran.core.data.adapters.StaticTranslationCatalog
import com.noor.quran.core.data.ports.AppConfigSource
import com.noor.quran.core.data.ports.QuranDataFiles
import com.noor.quran.core.data.ports.ScriptureReader
import com.noor.quran.core.data.ports.SurahCatalog
import com.noor.quran.core.data.ports.TranslationCatalog
import com.noor.quran.core.network.HttpClient
import com.noor.quran.core.network.OkHttpHttpClient
import com.noor.quran.core.network.RetryingHttpClient
import com.noor.quran.core.network.UrlPolicy
import com.noor.quran.core.recitation.MockPronunciationEngine
import com.noor.quran.core.recitation.PronunciationEngine
import com.noor.quran.core.storage.DiskFileStore
import com.noor.quran.core.storage.StorageAreas
import java.io.File
import java.net.URI

/**
 * Composition root: the only place that decides which adapter backs each
 * port (manual dependency injection, no framework, so "where does this come
 * from?" is answered by reading one file). A new data feature is a new port,
 * a new adapter and one line here.
 */
class AppContainer(context: Context) {
    private val webOrigin = BuildConfig.WEB_ORIGIN.trimEnd('/')

    /** Debug builds may reach the local web app over plain HTTP; release builds never. */
    private val urlPolicy = UrlPolicy(
        cleartextHosts = if (BuildConfig.DEBUG) setOfNotNull(URI(webOrigin).host.takeIf { webOrigin.startsWith("http://") }) else emptySet(),
    )

    private val http: HttpClient = RetryingHttpClient(OkHttpHttpClient(urlPolicy, BuildConfig.VERSION_NAME))

    val storage = StorageAreas(
        cache = DiskFileStore(File(context.cacheDir, "noor-data")),
        downloads = DiskFileStore(File(context.filesDir, "noor-downloads")),
    )

    val appConfig: AppConfigSource = RemoteAppConfigSource(
        url = "$webOrigin/quran/app-config.json",
        supabaseUrl = BuildConfig.SUPABASE_URL,
        http = http,
        cache = storage.cache,
    )

    val quranFiles: QuranDataFiles = CachedQuranDataFiles(appConfig, http, storage.cache, storage.downloads)

    val surahs: SurahCatalog = BundledSurahCatalog()

    val scripture: ScriptureReader = StaticScriptureReader(quranFiles)

    val translations: TranslationCatalog = StaticTranslationCatalog(quranFiles)

    /** The mock until the Quran Lab SDK task lands (docs/tasks). */
    val pronunciation: PronunciationEngine = MockPronunciationEngine()
}
