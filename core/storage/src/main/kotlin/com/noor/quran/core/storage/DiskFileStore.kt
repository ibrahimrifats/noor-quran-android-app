package com.noor.quran.core.storage

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * [FileStore] in a folder (the app passes cacheDir or filesDir/downloads).
 * Writes go to a temp file first and are renamed into place, so a crash or
 * a full disk never leaves a half-written JSON file behind. The ETag sits
 * next to the file as "{name}.etag".
 */
public class DiskFileStore(
    private val root: File,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis,
) : FileStore {
    override suspend fun read(path: String): StoredFile? = withContext(io) {
        val file = fileFor(path)
        if (!file.isFile) return@withContext null
        val etag = etagFile(file).takeIf { it.isFile }?.readText()
        StoredFile(file.readBytes(), etag, file.lastModified())
    }

    override suspend fun write(path: String, bytes: ByteArray, etag: String?): Unit = withContext(io) {
        val file = fileFor(path)
        file.parentFile?.mkdirs()
        val temp = File(file.parentFile, "${file.name}.tmp")
        temp.writeBytes(bytes)
        if (!temp.renameTo(file)) {
            file.delete()
            check(temp.renameTo(file)) { "Could not save $path" }
        }
        file.setLastModified(clock())
        val etagFile = etagFile(file)
        if (etag != null) etagFile.writeText(etag) else etagFile.delete()
    }

    override suspend fun delete(path: String): Unit = withContext(io) {
        val file = fileFor(path)
        file.delete()
        etagFile(file).delete()
    }

    override suspend fun sizeBytes(): Long = withContext(io) {
        root.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun fileFor(path: String) = File(root, SafePath.check(path))

    private fun etagFile(file: File) = File(file.parentFile, "${file.name}.etag")
}
