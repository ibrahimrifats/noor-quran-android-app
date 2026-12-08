# 004 · Reader settings store

| | |
| --- | --- |
| Status | open |
| Depends on | nothing |
| Module | :core:settings (new, Android library, DataStore Preferences) |
| Who | Any contributor or agent, following this file exactly |

## Goal
Persist the reader's settings on the device with the same fields and defaults as the web.

## Why
Translation choice, script, font sizes and toggles must survive restarts; many later tasks read them.

## Read first (web reference)
- `learn-quran-with-ai/apps/web/src/lib/reader/reader-settings.ts` (fields, zod schema, defaults per screen size)
- `learn-quran-with-ai/apps/web/src/lib/reader/arabic-script.ts` (default script per language)
- `learn-quran-with-ai/docs/api/mobile-contract.md` and this repo's `docs/architecture.md`

## Contract
Device only. Never uploaded (INVARIANTS: privacy).

## Files
- core/settings/build.gradle.kts, settings.gradle.kts include, version catalog: androidx.datastore:datastore-preferences
- core/model/src/main/kotlin/com/noor/quran/core/model/ReaderSettings.kt (data class + defaults)
- core/settings/src/main/kotlin/com/noor/quran/core/settings/SettingsStore.kt (port) and DataStoreSettingsStore.kt (adapter)
- app/AppContainer.kt (wire)
- core/settings/src/test/.../ReaderSettingsTest.kt

## Port / signature (keep it exactly)
```kotlin
interface SettingsStore {
    val settings: Flow<ReaderSettings>
    suspend fun update(change: (ReaderSettings) -> ReaderSettings)
}
```

## Acceptance criteria
- [ ] Same fields as the web's reader settings: showArabic, showTranslation, showTransliteration, showWordByWord, translationByLanguage, wordByWordByLanguage, arabicScript, arabicFontSize, translationFontSize.
- [ ] Defaults match the web (phone: Arabic 24, translation 14; script from `LocaleDefaults`).
- [ ] Corrupt stored data falls back to defaults field by field, never crashes.
- [ ] Font sizes are clamped to the web's ranges.

## Tests to add
- Defaults for `bn` use IndoPak, for `en` Uthmani.
- Round trip save/load.
- Corrupt JSON → defaults.
- Use the existing fakes: `FakeHttp`, `FixedConfig` (core/data tests) and `InMemoryFileStore` (core:storage).

## Done when
- [ ] `make check` passes.
- [ ] New ports are wired in `app/src/main/java/com/noor/quran/AppContainer.kt` only.
- [ ] UI text comes from `core/i18n` (generated: `R.string.<key_with_underscores>`).
- [ ] This file's Status is set to `done` and the index row is ticked.

## Do not
- Change a port signature given in this task, the data contract or `INVARIANTS.md`. If one seems wrong, stop and ask.
- Edit Quran text or translations, or show AI-generated religious content (INVARIANTS #1, #2).
- Write a user-visible string in code. Add it to the web's `en.json`, then run `make strings`.
- Call the network or the disk from a screen. Screens use ports only.
- Add a dependency that isn't listed here without asking. Pin every version you add.
- Upload anything the privacy page doesn't list (bookmarks, activity, settings, audio stay on the device).
- Add AI attribution anywhere (commits, files, PRs).
