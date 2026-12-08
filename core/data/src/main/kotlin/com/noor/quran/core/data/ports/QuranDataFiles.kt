package com.noor.quran.core.data.ports

/**
 * The static Quran files ("arabic/1.json", "translations/{id}/{n}.json").
 * Reader adapters build on this port, so they don't care whether the bytes
 * come from the cache, the site or Supabase Storage.
 */
public interface QuranDataFiles {
    /** Throws [DataUnavailableException] when no copy can be found online or offline. */
    public suspend fun get(path: String): ByteArray
}

public class DataUnavailableException(path: String, cause: Throwable? = null) :
    Exception("No copy of $path online or on this device", cause)
