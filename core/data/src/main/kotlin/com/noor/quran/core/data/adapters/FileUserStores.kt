package com.noor.quran.core.data.adapters

import com.noor.quran.core.data.ports.RamadanPlanStore
import com.noor.quran.core.data.ports.ReaderProfileStore
import com.noor.quran.core.model.ArabicLevel
import com.noor.quran.core.model.RamadanPlan
import com.noor.quran.core.model.RamadanUnit
import com.noor.quran.core.model.ReaderGreeting
import com.noor.quran.core.model.ReaderProfile
import com.noor.quran.core.model.ReadingEvent
import com.noor.quran.core.model.ReadingGoal
import com.noor.quran.core.model.ReminderPlan
import com.noor.quran.core.storage.FileStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

/** [RamadanPlanStore] in `user/ramadan.v1.json`. */
public class FileRamadanPlanStore(store: FileStore) : RamadanPlanStore {
    private val file = JsonFileState(store, "user/ramadan.v1.json", RamadanFileDto.serializer(), RamadanFileDto())

    override val plan: Flow<RamadanPlan?> = file.flow().map { it.plan?.toModel() }

    override suspend fun save(plan: RamadanPlan) {
        file.update { RamadanFileDto(RamadanPlanDto.from(plan)) }
    }

    override suspend fun record(event: ReadingEvent) {
        file.update { current ->
            val existing = current.plan?.toModel() ?: return@update current
            val pages = minOf(existing.totalPagesTarget, existing.pagesCompleted + event.pagesRead.coerceAtLeast(0))
            RamadanFileDto(RamadanPlanDto.from(existing.copy(pagesCompleted = pages)))
        }
    }
}

/** [ReaderProfileStore] in `user/profile.v1.json`. Unknown or corrupt fields fall back to defaults. */
public class FileReaderProfileStore(store: FileStore) : ReaderProfileStore {
    private val file = JsonFileState(store, "user/profile.v1.json", ReaderProfileDto.serializer(), ReaderProfileDto())

    override val profile: Flow<ReaderProfile> = file.flow().map { it.toModel() }

    override suspend fun current(): ReaderProfile = file.current().toModel()

    override suspend fun save(profile: ReaderProfile) {
        file.update { ReaderProfileDto.from(profile) }
    }
}

/** Wrapper so "no plan" is an explicit, readable state on disk. */
@Serializable
internal data class RamadanFileDto(val plan: RamadanPlanDto? = null)

@Serializable
internal data class RamadanPlanDto(
    val khatmTarget: Int = 1,
    val totalDays: Int = 30,
    val unit: String = RamadanUnit.PAGES.rawValue,
    val startDateMs: Long = 0,
    val pagesCompleted: Int = 0,
    val sessionsPerDay: Int = 5,
) {
    fun toModel() = RamadanPlan(khatmTarget, totalDays, RamadanUnit.fromRaw(unit), startDateMs, pagesCompleted, sessionsPerDay)

    companion object {
        fun from(p: RamadanPlan) = RamadanPlanDto(
            p.khatmTarget, p.totalDays, p.unit.rawValue, p.startDateMs, p.pagesCompleted, p.sessionsPerDay,
        )
    }
}

@Serializable
internal data class ReminderPlanDto(
    val dailyReminderOn: Boolean = false,
    val hour: Int = ReminderPlan.DEFAULT_HOUR,
    val minute: Int = ReminderPlan.DEFAULT_MINUTE,
    val verseOfDayOn: Boolean = false,
)

@Serializable
internal data class ReaderProfileDto(
    val firstName: String? = null,
    val greeting: String? = null,
    val goals: List<String> = emptyList(),
    val arabicLevel: String? = null,
    val dailyMinutes: Int? = null,
    val reminders: ReminderPlanDto = ReminderPlanDto(),
) {
    fun toModel() = ReaderProfile(
        firstName = firstName,
        greeting = ReaderGreeting.entries.firstOrNull { it.rawValue == greeting },
        goals = goals.mapNotNull { raw -> ReadingGoal.entries.firstOrNull { it.rawValue == raw } }.toSet(),
        arabicLevel = ArabicLevel.entries.firstOrNull { it.rawValue == arabicLevel },
        dailyMinutes = dailyMinutes,
        reminders = ReminderPlan(reminders.dailyReminderOn, reminders.hour, reminders.minute, reminders.verseOfDayOn),
    )

    companion object {
        fun from(p: ReaderProfile) = ReaderProfileDto(
            firstName = p.firstName,
            greeting = p.greeting?.rawValue,
            goals = p.goals.map { it.rawValue }.sorted(),
            arabicLevel = p.arabicLevel?.rawValue,
            dailyMinutes = p.dailyMinutes,
            reminders = ReminderPlanDto(p.reminders.dailyReminderOn, p.reminders.hour, p.reminders.minute, p.reminders.verseOfDayOn),
        )
    }
}
