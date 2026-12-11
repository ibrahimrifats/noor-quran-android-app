package com.noor.quran.core.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.noor.quran.core.model.ReaderSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.noorSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "noor_reader_settings",
)

/**
 * [SettingsStore] backed by Jetpack DataStore Preferences on the device.
 * Stores all reader settings in one JSON entry so corrupt or partial data
 * degrades field-by-field via [ReaderSettingsCodec].
 */
public class DataStoreSettingsStore(
    private val dataStore: DataStore<Preferences>,
) : SettingsStore {
    override val settings: Flow<ReaderSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs -> ReaderSettingsCodec.decode(prefs[SETTINGS_KEY]) }

    override suspend fun update(change: (ReaderSettings) -> ReaderSettings) {
        dataStore.edit { prefs ->
            val current = ReaderSettingsCodec.decode(prefs[SETTINGS_KEY])
            val next = change(current).clamped()
            prefs[SETTINGS_KEY] = ReaderSettingsCodec.encode(next)
        }
    }

    public companion object {
        private val SETTINGS_KEY = stringPreferencesKey("noor.reader.settings.v1")

        public fun create(context: Context): DataStoreSettingsStore =
            DataStoreSettingsStore(context.applicationContext.noorSettingsDataStore)
    }
}
