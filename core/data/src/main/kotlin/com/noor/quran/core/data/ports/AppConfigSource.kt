package com.noor.quran.core.data.ports

import com.noor.quran.core.model.AppConfig

/** The server's settings for the app (docs/api/mobile-contract.md §1). Never fails. */
public interface AppConfigSource {
    /** The best config available now: last downloaded copy, else the bundled default. */
    public suspend fun current(): AppConfig

    /** Downloads a fresh copy when online; keeps the current one on any failure. */
    public suspend fun refresh(): AppConfig
}
