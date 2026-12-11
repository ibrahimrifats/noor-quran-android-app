package com.noor.quran.feature.onboarding

import com.noor.quran.core.data.ports.ActivityStore
import com.noor.quran.core.data.ports.AuthSession
import com.noor.quran.core.data.ports.ReaderProfileStore
import com.noor.quran.core.data.ports.ReminderAuthorization
import com.noor.quran.core.data.ports.ReminderRequest
import com.noor.quran.core.data.ports.ReminderScheduler
import com.noor.quran.core.data.ports.ScriptureReader
import com.noor.quran.core.data.ports.TranslationCatalog
import com.noor.quran.core.data.ports.WordByWordReader
import com.noor.quran.core.model.ActivityEvent
import com.noor.quran.core.model.ActivityLog
import com.noor.quran.core.model.AppUser
import com.noor.quran.core.model.AyahGrammar
import com.noor.quran.core.model.AyahText
import com.noor.quran.core.model.AyahWords
import com.noor.quran.core.model.ReaderProfile
import com.noor.quran.core.model.SurahText
import com.noor.quran.core.model.TranslationInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.update

internal class FakeActivityStore : ActivityStore {
    val state = MutableStateFlow(ActivityLog())
    override fun log(): Flow<ActivityLog> = state
    override suspend fun record(event: ActivityEvent) = Unit
    override suspend fun setDailyGoal(minutes: Int) = state.update { it.copy(dailyGoalMinutes = minutes.coerceIn(5, 180)) }
    override suspend fun clear() = Unit
}

internal class FakeProfileStore : ReaderProfileStore {
    private val state = MutableStateFlow(ReaderProfile.EMPTY)
    override val profile: Flow<ReaderProfile> = state
    override suspend fun current(): ReaderProfile = state.value
    override suspend fun save(profile: ReaderProfile) {
        state.value = profile
    }
}

internal class FakeReminderScheduler(
    private val answer: ReminderAuthorization = ReminderAuthorization.NOT_DETERMINED,
) : ReminderScheduler {
    var replaceCount = 0
    override suspend fun authorization(): ReminderAuthorization = answer
    override suspend fun replaceAll(requests: List<ReminderRequest>) {
        replaceCount++
    }
    override val taps: Flow<com.noor.quran.core.model.AyahRef> = emptyFlow()
}

internal class FakeAuth(user: AppUser? = null, override val isAvailable: Boolean = false) : AuthSession {
    override val user: StateFlow<AppUser?> = MutableStateFlow(user)
    override suspend fun signOut() = Unit
}

internal class StubTranslations(private val fail: Boolean = false) : TranslationCatalog {
    private val saheeh = TranslationInfo("english_saheeh", "en", "", 6236)
    private val turkish = TranslationInfo("turkish_diyanet", "tr", "", 6236)

    override suspend fun list(): List<TranslationInfo> {
        if (fail) error("offline")
        return listOf(saheeh, turkish)
    }

    override suspend fun defaultFor(languageCode: String): TranslationInfo {
        if (fail) error("offline")
        return list().firstOrNull { it.languageCode == languageCode } ?: saheeh
    }
}

internal class StubScripture : ScriptureReader {
    override suspend fun read(surah: Int, translationId: String): SurahText =
        SurahText(surah, translationId, listOf(AyahText(1, "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ ١", "In the name of Allah")))

    override suspend fun indopakWords(surah: Int): Map<Int, List<String>> = mapOf(1 to listOf("بِسۡمِ", "اللّٰہِ"))
}

internal class StubWords : WordByWordReader {
    override suspend fun glossLanguages(): List<String> = listOf("en")
    override suspend fun words(surah: Int, glossLanguage: String): List<AyahWords> =
        listOf(AyahWords(1, listOf("bis'mi", "l-lahi", "l-rahmani", "l-rahimi"), listOf("In (the) name", "(of) Allah", "the Most Gracious", "the Most Merciful")))
    override suspend fun grammar(surah: Int): List<AyahGrammar> = emptyList()
}
