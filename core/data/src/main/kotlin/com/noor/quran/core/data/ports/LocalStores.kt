package com.noor.quran.core.data.ports

import com.noor.quran.core.model.ActivityEvent
import com.noor.quran.core.model.ActivityLog
import com.noor.quran.core.model.AyahRef
import com.noor.quran.core.model.Bookmark
import com.noor.quran.core.model.RamadanPlan
import com.noor.quran.core.model.ReaderProfile
import com.noor.quran.core.model.ReadingEvent
import kotlinx.coroutines.flow.Flow

/** On-device saved ayat, newest first, up to [Bookmark.MAX_COUNT] (task 013). Never uploaded. */
public interface BookmarkStore {
    public fun all(): Flow<List<Bookmark>>

    /** Removes [ayah] if saved, else saves it. Throws [com.noor.quran.core.model.BookmarkLimitReachedException] at the limit. */
    public suspend fun toggle(ayah: AyahRef)

    /** Saves the note and tags of [bookmark], adding it when new (same limit as [toggle]). */
    public suspend fun update(bookmark: Bookmark)
}

/** On-device liked ayat for Verse Flow. Never uploaded. */
public interface LikeStore {
    public fun all(): Flow<Set<AyahRef>>

    /** Returns true when [ayah] is now liked. */
    public suspend fun toggle(ayah: AyahRef): Boolean
}

/** On-device reading activity and daily goal (task 015). Never uploaded. */
public interface ActivityStore {
    public fun log(): Flow<ActivityLog>

    public suspend fun record(event: ActivityEvent)

    /** Clamped to 5..180 minutes. */
    public suspend fun setDailyGoal(minutes: Int)

    /** Forgets every day and recent surah; keeps the daily goal. */
    public suspend fun clear()
}

/** On-device Ramadan reading plan (task 021). */
public interface RamadanPlanStore {
    public val plan: Flow<RamadanPlan?>

    public suspend fun save(plan: RamadanPlan)

    /** Adds pages to the plan (capped at its target); does nothing without a plan. */
    public suspend fun record(event: ReadingEvent)
}

/** What the reader shared in onboarding, on the device only (INVARIANTS #4). */
public interface ReaderProfileStore {
    public val profile: Flow<ReaderProfile>

    public suspend fun current(): ReaderProfile

    public suspend fun save(profile: ReaderProfile)
}

/**
 * Chooses the gloss language: the reader's choice if available, else the
 * interface language if available, else English (iOS `GlossLanguageResolver`).
 */
public object GlossLanguageResolver {
    public const val FALLBACK: String = "en"

    public fun resolve(chosen: String?, locale: String, available: List<String>): String = when {
        chosen != null && chosen in available -> chosen
        locale in available -> locale
        else -> FALLBACK
    }
}
