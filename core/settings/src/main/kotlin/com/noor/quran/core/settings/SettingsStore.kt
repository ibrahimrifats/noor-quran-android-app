package com.noor.quran.core.settings

import com.noor.quran.core.model.ReaderSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Persists [ReaderSettings] on the device only (INVARIANTS #4: privacy).
 */
public interface SettingsStore {
    public val settings: Flow<ReaderSettings>
    public suspend fun update(change: (ReaderSettings) -> ReaderSettings)
}

/**
 * In-memory [SettingsStore] for unit tests and Compose previews.
 */
public class InMemorySettingsStore(
    initial: ReaderSettings = ReaderSettings.DEFAULT,
) : SettingsStore {
    private val state = MutableStateFlow(initial.clamped())

    override val settings: Flow<ReaderSettings> = state.asStateFlow()

    override suspend fun update(change: (ReaderSettings) -> ReaderSettings) {
        state.update { current -> change(current).clamped() }
    }
}
