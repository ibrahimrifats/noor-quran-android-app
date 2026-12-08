package com.noor.quran.core.storage

/**
 * Bytes on the device, by relative path ("arabic/1.json"). Adapters depend
 * on this interface; tests use [InMemoryFileStore].
 */
public interface FileStore {
    /** Null when the file isn't stored. */
    public suspend fun read(path: String): StoredFile?

    /** Atomic: a reader sees the old file or the new one, never half of it. */
    public suspend fun write(path: String, bytes: ByteArray, etag: String?)

    public suspend fun delete(path: String)

    /** Total size of everything stored, for Settings ("Downloads: 120 MB"). */
    public suspend fun sizeBytes(): Long
}

public class StoredFile(
    public val bytes: ByteArray,
    public val etag: String?,
    /** Epoch milliseconds of the last write. */
    public val savedAtMs: Long,
)

/**
 * The two kinds of storage (docs/architecture.md, "Data and offline"):
 * [cache] can be rebuilt from the network at any time and the OS may clear it;
 * [downloads] is what the reader chose to keep (translations, tafseer, audio)
 * and an app update must never delete it (web INVARIANTS #8).
 */
public class StorageAreas(
    public val cache: FileStore,
    public val downloads: FileStore,
)
