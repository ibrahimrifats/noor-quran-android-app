package com.noor.quran.core.data.adapters

import com.noor.quran.core.common.NoorLog
import com.noor.quran.core.data.contract.ContractJson
import com.noor.quran.core.data.ports.ActivityStore
import com.noor.quran.core.data.ports.BookmarkStore
import com.noor.quran.core.data.ports.LikeStore
import com.noor.quran.core.model.ActivityEvent
import com.noor.quran.core.model.ActivityLog
import com.noor.quran.core.model.AyahRef
import com.noor.quran.core.model.Bookmark
import com.noor.quran.core.model.BookmarkLimitReachedException
import com.noor.quran.core.model.DailyActivity
import com.noor.quran.core.storage.FileStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import java.util.TimeZone

/**
 * One JSON file in the downloads area (survives app updates and cache
 * clears), loaded lazily on first use. A corrupt file is logged and read as
 * the default, so a bad write can never lock the reader out of a screen.
 */
internal class JsonFileState<T>(
    private val store: FileStore,
    private val path: String,
    private val serializer: KSerializer<T>,
    private val default: T,
) {
    private val mutex = Mutex()
    private var loaded = false
    val state = MutableStateFlow(default)

    /** Emits the stored value, loading it from disk first if needed. */
    fun flow(): Flow<T> = state.onStart { mutex.withLock { ensureLoaded() } }

    suspend fun current(): T = mutex.withLock { ensureLoaded(); state.value }

    /** Runs [change] under the lock and writes its result. */
    suspend fun update(change: (T) -> T): T = mutex.withLock {
        ensureLoaded()
        val next = change(state.value)
        state.value = next
        store.write(path, ContractJson.encodeToString(serializer, next).encodeToByteArray(), etag = null)
        next
    }

    private suspend fun ensureLoaded() {
        if (loaded) return
        loaded = true
        val bytes = store.read(path)?.bytes ?: return
        runCatching { ContractJson.decodeFromString(serializer, bytes.decodeToString()) }
            .onSuccess { state.value = it }
            .onFailure { NoorLog.w("Data", "Unreadable $path; using defaults") }
    }
}

/** [BookmarkStore] in `user/bookmarks.v1.json`. */
public class FileBookmarkStore(
    store: FileStore,
    private val clockMs: () -> Long = System::currentTimeMillis,
) : BookmarkStore {
    private val file = JsonFileState(store, "user/bookmarks.v1.json", ListSerializer(BookmarkDto.serializer()), emptyList())

    override fun all(): Flow<List<Bookmark>> = file.flow().map { list -> list.mapNotNull { it.toModel() } }

    override suspend fun toggle(ayah: AyahRef) {
        file.update { items ->
            if (items.any { it.matches(ayah) }) {
                items.filterNot { it.matches(ayah) }
            } else {
                if (items.size >= Bookmark.MAX_COUNT) throw BookmarkLimitReachedException()
                listOf(BookmarkDto.from(Bookmark(ayah, createdAtMs = clockMs()))) + items
            }
        }
    }

    override suspend fun update(bookmark: Bookmark) {
        file.update { items ->
            val index = items.indexOfFirst { it.matches(bookmark.ayah) }
            if (index >= 0) {
                items.toMutableList().apply { set(index, BookmarkDto.from(bookmark)) }
            } else {
                if (items.size >= Bookmark.MAX_COUNT) throw BookmarkLimitReachedException()
                listOf(BookmarkDto.from(bookmark)) + items
            }
        }
    }
}

/** [LikeStore] in `user/likes.v1.json`. */
public class FileLikeStore(store: FileStore) : LikeStore {
    private val file = JsonFileState(store, "user/likes.v1.json", ListSerializer(AyahRefDto.serializer()), emptyList())

    override fun all(): Flow<Set<AyahRef>> = file.flow().map { list -> list.mapNotNull { it.toModel() }.toSet() }

    override suspend fun toggle(ayah: AyahRef): Boolean {
        var nowLiked = false
        file.update { items ->
            val exists = items.any { it.surah == ayah.surah && it.ayah == ayah.ayah }
            nowLiked = !exists
            if (exists) items.filterNot { it.surah == ayah.surah && it.ayah == ayah.ayah } else items + AyahRefDto(ayah.surah, ayah.ayah)
        }
        return nowLiked
    }
}

/** [ActivityStore] in `user/activity.v1.json`. Days follow the device's local time zone. */
public class FileActivityStore(
    store: FileStore,
    private val timeZone: () -> TimeZone = TimeZone::getDefault,
) : ActivityStore {
    private val file = JsonFileState(store, "user/activity.v1.json", ActivityLogDto.serializer(), ActivityLogDto())

    override fun log(): Flow<ActivityLog> = file.flow().map { it.toModel() }

    override suspend fun record(event: ActivityEvent) {
        file.update { ActivityLogDto.from(it.toModel().recording(event, timeZone())) }
    }

    override suspend fun setDailyGoal(minutes: Int) {
        file.update { it.copy(dailyGoalMinutes = ActivityLog.clampGoal(minutes)) }
    }

    override suspend fun clear() {
        file.update { ActivityLogDto(dailyGoalMinutes = it.dailyGoalMinutes) }
    }
}

@Serializable
internal data class AyahRefDto(val surah: Int, val ayah: Int) {
    fun toModel(): AyahRef? = runCatching { AyahRef(surah, ayah) }.getOrNull()
}

@Serializable
internal data class BookmarkDto(
    val surah: Int,
    val ayah: Int,
    val note: String = "",
    val tags: List<String> = emptyList(),
    val createdAtMs: Long = 0,
) {
    fun matches(ref: AyahRef): Boolean = surah == ref.surah && ayah == ref.ayah

    fun toModel(): Bookmark? = runCatching { Bookmark(AyahRef(surah, ayah), note, tags, createdAtMs) }.getOrNull()

    companion object {
        fun from(b: Bookmark) = BookmarkDto(b.ayah.surah, b.ayah.ayah, b.note, b.tags, b.createdAtMs)
    }
}

@Serializable
internal data class ActivityLogDto(
    val dailyGoalMinutes: Int = ActivityLog.DEFAULT_DAILY_GOAL_MINUTES,
    val days: List<DailyActivityDto> = emptyList(),
    val recentSurahs: List<Int> = emptyList(),
) {
    fun toModel() = ActivityLog(
        dailyGoalMinutes = ActivityLog.clampGoal(dailyGoalMinutes),
        days = days.associate { it.dayKey to DailyActivity(it.dayKey, it.minutes, it.ayatRead, it.practiceSessions) },
        recentSurahs = recentSurahs.filter { it in 1..114 },
    )

    companion object {
        fun from(log: ActivityLog) = ActivityLogDto(
            dailyGoalMinutes = log.dailyGoalMinutes,
            days = log.days.values.map { DailyActivityDto(it.dayKey, it.minutes, it.ayatRead, it.practiceSessions) },
            recentSurahs = log.recentSurahs,
        )
    }
}

@Serializable
internal data class DailyActivityDto(
    val dayKey: String,
    val minutes: Int = 0,
    val ayatRead: Int = 0,
    val practiceSessions: Int = 0,
)
