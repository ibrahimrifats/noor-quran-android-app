package com.noor.quran

import android.content.Context
import android.os.Build
import com.noor.quran.core.audio.ExoPlayerRecitationAudio
import com.noor.quran.core.audio.RecitationAudio
import com.noor.quran.core.data.adapters.ApiTafseerReader
import com.noor.quran.core.data.adapters.BundledSurahCatalog
import com.noor.quran.core.data.adapters.CachedQuranDataFiles
import com.noor.quran.core.data.adapters.FileActivityStore
import com.noor.quran.core.data.adapters.FileBookmarkStore
import com.noor.quran.core.data.adapters.FileLikeStore
import com.noor.quran.core.data.adapters.FileRamadanPlanStore
import com.noor.quran.core.data.adapters.FileReaderProfileStore
import com.noor.quran.core.data.adapters.RemoteAppConfigSource
import com.noor.quran.core.data.adapters.StaticScriptureReader
import com.noor.quran.core.data.adapters.StaticTranslationCatalog
import com.noor.quran.core.data.adapters.StaticWordByWordReader
import com.noor.quran.core.data.adapters.SupabaseFeedbackSender
import com.noor.quran.core.data.ports.ActivityStore
import com.noor.quran.core.data.ports.AppConfigSource
import com.noor.quran.core.data.ports.AuthSession
import com.noor.quran.core.data.ports.BookmarkStore
import com.noor.quran.core.data.ports.FeedbackSender
import com.noor.quran.core.data.ports.LikeStore
import com.noor.quran.core.data.ports.QuranDataFiles
import com.noor.quran.core.data.ports.RamadanPlanStore
import com.noor.quran.core.data.ports.ReaderProfileStore
import com.noor.quran.core.data.ports.ScriptureReader
import com.noor.quran.core.data.ports.SignedOutAuthSession
import com.noor.quran.core.data.ports.SurahCatalog
import com.noor.quran.core.data.ports.TafseerReader
import com.noor.quran.core.data.ports.TranslationCatalog
import com.noor.quran.core.data.ports.WordByWordReader
import com.noor.quran.core.data.reminders.ReminderPlanner
import com.noor.quran.core.data.reminders.ReminderTexts
import com.noor.quran.core.network.HttpClient
import com.noor.quran.core.network.OkHttpHttpClient
import com.noor.quran.core.network.RetryingHttpClient
import com.noor.quran.core.network.UrlPolicy
import com.noor.quran.core.recitation.MockPronunciationEngine
import com.noor.quran.core.recitation.PronunciationEngine
import com.noor.quran.core.recitation.RecitationModelStorage
import com.noor.quran.core.reminders.WorkManagerReminderScheduler
import com.noor.quran.core.settings.DataStoreSettingsStore
import com.noor.quran.core.settings.SettingsStore
import com.noor.quran.core.storage.DiskFileStore
import com.noor.quran.core.storage.StorageAreas
import kotlinx.coroutines.flow.first
import java.io.File
import java.net.URI
import java.util.TimeZone
import com.noor.quran.core.i18n.R as I18nR

/**
 * Composition root (iOS `AppContainer`): the only place that decides which
 * adapter backs each port (manual dependency injection, no framework, so
 * "where does this come from?" is answered by reading one file). A new data
 * feature is a new port, a new adapter and one line here.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val webOrigin = BuildConfig.WEB_ORIGIN.trimEnd('/')

    /** Debug builds may reach the local web app over plain HTTP; release builds never. */
    private val urlPolicy = UrlPolicy(
        cleartextHosts = if (BuildConfig.DEBUG) setOfNotNull(URI(webOrigin).host.takeIf { webOrigin.startsWith("http://") }) else emptySet(),
    )

    private val http: HttpClient = RetryingHttpClient(OkHttpHttpClient(urlPolicy, BuildConfig.VERSION_NAME))

    val storage = StorageAreas(
        cache = DiskFileStore(File(appContext.cacheDir, "noor-data")),
        downloads = DiskFileStore(File(appContext.filesDir, "noor-downloads")),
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
    val wordByWord: WordByWordReader = StaticWordByWordReader(quranFiles)
    val tafseer: TafseerReader = ApiTafseerReader(appConfig, http, storage.cache)

    // What the reader keeps (downloads area: survives updates and cache clears; INVARIANTS #6).
    val settings: SettingsStore = DataStoreSettingsStore.create(appContext)
    val bookmarks: BookmarkStore = FileBookmarkStore(storage.downloads)
    val likes: LikeStore = FileLikeStore(storage.downloads)
    val activity: ActivityStore = FileActivityStore(storage.downloads)
    val ramadan: RamadanPlanStore = FileRamadanPlanStore(storage.downloads)
    val profiles: ReaderProfileStore = FileReaderProfileStore(storage.downloads)

    val feedback: FeedbackSender = SupabaseFeedbackSender(
        supabaseUrl = BuildConfig.SUPABASE_URL,
        publishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY,
        http = http,
        // OS version, app version and model family only: never an identifier (task 023).
        deviceInfo = {
            mapOf(
                "platform" to "Android",
                "osVersion" to Build.VERSION.RELEASE.orEmpty(),
                "appVersion" to BuildConfig.VERSION_NAME,
                "model" to Build.MANUFACTURER.orEmpty(),
            )
        },
    )

    /** Google sign-in (task 019) waits for the maintainer's approval; until then nobody is signed in. */
    val auth: AuthSession = SignedOutAuthSession()

    /** Local reminders; MainActivity forwards notification taps here. */
    val reminderScheduler = WorkManagerReminderScheduler(appContext)

    val audio: RecitationAudio = ExoPlayerRecitationAudio(appContext) {
        val cfg = appConfig.current().audio
        cfg.sources to cfg.startTimeoutMs
    }

    /** The mock until the Quran Lab SDK adapter (task 026) is approved and wired. */
    val pronunciation: PronunciationEngine = MockPronunciationEngine()

    /** The AI model as a download in Profile; null until the SDK adapter exists (iOS: nil without a key). */
    val recitationModel: RecitationModelStorage? = null

    /**
     * Reschedules every local reminder from the saved plan, written in
     * [localized]'s language (iOS `refreshReminders`). Idempotent: run at each
     * launch (keeps the 30-day Verse of the Day window rolling), after
     * onboarding and after a language change.
     */
    suspend fun refreshReminders(localized: Context) {
        val plan = profiles.current().reminders
        val goal = activity.log().first().dailyGoalMinutes
        val texts = ReminderTexts(
            dailyTitle = localized.getString(I18nR.string.onboarding_notify_reminderTitle),
            dailyBody = { minutes -> localized.getString(I18nR.string.onboarding_notify_reminderBody, minutes.toString()) },
            verseTitle = localized.getString(I18nR.string.onboarding_daily_verse),
            verseBody = { name, ref -> localized.getString(I18nR.string.onboarding_notify_verseBody, name, ref) },
        )
        val requests = ReminderPlanner.requests(
            plan = plan,
            dailyMinutes = goal,
            nowMs = System.currentTimeMillis(),
            timeZone = TimeZone.getDefault(),
            surahs = surahs.list(),
            texts = texts,
        )
        reminderScheduler.replaceAll(requests)
    }
}
