package com.noor.quran.core.storage

/** A [FileStore] in memory, for tests and previews. */
public class InMemoryFileStore(private val clock: () -> Long = { 0L }) : FileStore {
    private val files = mutableMapOf<String, StoredFile>()

    override suspend fun read(path: String): StoredFile? = files[SafePath.check(path)]

    override suspend fun write(path: String, bytes: ByteArray, etag: String?) {
        files[SafePath.check(path)] = StoredFile(bytes, etag, clock())
    }

    override suspend fun delete(path: String) {
        files.remove(path)
    }

    override suspend fun sizeBytes(): Long = files.values.sumOf { it.bytes.size.toLong() }
}
