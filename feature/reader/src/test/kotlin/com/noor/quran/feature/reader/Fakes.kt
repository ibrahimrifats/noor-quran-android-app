package com.noor.quran.feature.reader

import com.noor.quran.core.data.ports.ActivityStore
import com.noor.quran.core.data.ports.BookmarkStore
import com.noor.quran.core.data.ports.DataUnavailableException
import com.noor.quran.core.data.ports.LikeStore
import com.noor.quran.core.data.ports.ScriptureReader
import com.noor.quran.core.data.ports.SurahCatalog
import com.noor.quran.core.data.ports.TranslationCatalog
import com.noor.quran.core.model.ActivityEvent
import com.noor.quran.core.model.ActivityLog
import com.noor.quran.core.model.AyahRef
import com.noor.quran.core.model.AyahText
import com.noor.quran.core.model.Bookmark
import com.noor.quran.core.model.BookmarkLimitReachedException
import com.noor.quran.core.model.RevelationPlace
import com.noor.quran.core.model.Surah
import com.noor.quran.core.model.SurahText
import com.noor.quran.core.model.TranslationInfo
import com.noor.quran.core.recitation.CheckCategory
import com.noor.quran.core.recitation.CheckKind
import com.noor.quran.core.recitation.RecitationCheck
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal val IKHLAS = Surah(112, "al-ikhlas", "Al-Ikhlas", "The Sincerity", "الإخلاص", 4, 30, RevelationPlace.MECCAN)
internal val FATIHA = Surah(1, "al-fatihah", "Al-Fatihah", "The Opener", "الفاتحة", 7, 1, RevelationPlace.MECCAN)

internal class FakeSurahCatalog(private val surahs: List<Surah> = listOf(IKHLAS)) : SurahCatalog {
    override suspend fun list(): List<Surah> = surahs

    override suspend fun find(number: Int): Surah? = surahs.firstOrNull { it.number == number }
}

internal class FakeScriptureReader(var shouldFail: Boolean = false) : ScriptureReader {
    override suspend fun read(surah: Int, translationId: String): SurahText? {
        if (shouldFail) throw DataUnavailableException("arabic/$surah.json")
        return SurahText(
            surah = surah,
            translationId = translationId,
            ayat = listOf(AyahText(1, "قُلْ هُوَ اللَّهُ أَحَدٌ", "Say, He is Allah, [who is] One")),
        )
    }
}

internal class FakeTranslationCatalog : TranslationCatalog {
    val info = TranslationInfo("english_saheeh", "en", "https://quranenc.com", 6236)

    override suspend fun list(): List<TranslationInfo> = listOf(info)

    override suspend fun defaultFor(languageCode: String): TranslationInfo = info
}

internal class FakeActivityStore : ActivityStore {
    private val state = MutableStateFlow(ActivityLog.EMPTY)

    override fun log(): Flow<ActivityLog> = state

    override suspend fun record(event: ActivityEvent) = state.update { it.recording(event) }

    override suspend fun setDailyGoal(minutes: Int) = Unit

    override suspend fun clear() = Unit

    val current: ActivityLog get() = state.value
}

internal class FakeBookmarkStore(private val full: Boolean = false) : BookmarkStore {
    private val state = MutableStateFlow<List<Bookmark>>(emptyList())

    override fun all(): Flow<List<Bookmark>> = state

    override suspend fun toggle(ayah: AyahRef) {
        if (state.value.any { it.ayah == ayah }) {
            state.update { list -> list.filterNot { it.ayah == ayah } }
        } else {
            if (full) throw BookmarkLimitReachedException()
            state.update { listOf(Bookmark(ayah)) + it }
        }
    }

    override suspend fun update(bookmark: Bookmark) = Unit
}

internal class FakeLikeStore : LikeStore {
    private val state = MutableStateFlow<Set<AyahRef>>(emptySet())

    override fun all(): Flow<Set<AyahRef>> = state

    override suspend fun toggle(ayah: AyahRef): Boolean {
        val liked = ayah !in state.value
        state.update { if (liked) it + ayah else it - ayah }
        return liked
    }
}

/** The iOS `MockPronunciationEngine.sampleTokens`: the engine's unit vocabulary in Latin letters. */
internal val SAMPLE_TOKENS = listOf(
    "", "|",
    "ʔ", "b", "t", "th", "j", "ḥ", "kh", "d", "dh", "r", "z", "s", "sh",
    "ṣ", "ḍ", "ṭ", "ẓ", "ʕ", "gh", "f", "q", "k", "l", "m", "n", "h", "w", "y",
    "ñ", "a", "i", "u", "aa", "ii", "uu", "?",
)

/** The iOS `MockPronunciationEngine.sampleChecks`. */
internal val SAMPLE_CHECKS = listOf(
    RecitationCheck("cons_sub@0", "cons_sub", CheckCategory.LETTERS, CheckKind.HeardAs(listOf(13, 31), listOf(15, 31)), 0, false),
    RecitationCheck("vowel_sub@4", "vowel_sub", CheckCategory.HARAKAT, CheckKind.HeardAs(listOf(24, 32), listOf(24, 31)), 1, false),
    RecitationCheck("short_to_long@8", "short_to_long", CheckCategory.VOWEL_LENGTH, CheckKind.HeardAs(listOf(11, 31), listOf(11, 34)), 2, false),
    RecitationCheck("madd@9", "madd", CheckCategory.TAJWEED, CheckKind.Madd(2, listOf(4, 5)), 2, false),
    RecitationCheck("gemination@5", "gemination", CheckCategory.TAJWEED, CheckKind.ShaddaNotHeard(24), 1, false),
)

/** English templates matching `core/i18n` values/strings.xml, for JVM tests without resources. */
internal object EnglishCheckStrings : CheckStrings {
    override fun heardInstead(heard: String, expected: String) = "Heard $heard where the ayah has $expected"

    override fun notHeard(expected: String) = "$expected was not heard"

    override fun maddHeld(count: Int, allowed: String) = "Held about $count counts where $allowed are expected"

    override fun qalqalahNotHeard(letter: String) = "Qalqalah not heard on $letter"

    override fun shaddaNotHeard(letter: String) = "Shadda not heard on $letter"

    override fun soundName(id: Int): String? = when (id) {
        30 -> "ikhfa nasal"
        31 -> "fatha"
        32 -> "kasra"
        33 -> "damma"
        34 -> "long fatha (ā)"
        35 -> "long kasra (ī)"
        36 -> "long damma (ū)"
        else -> null
    }
}
