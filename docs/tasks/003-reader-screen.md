# 003 · Reader screen and navigation from Home

| | |
| --- | --- |
| Status | open |
| Depends on | 001, 002 |
| Module | :feature:reader (new) |
| Who | Any contributor or agent, following this file exactly |

## Goal
Tap a surah on Home → a reader screen lists its ayat (Arabic + translation) with the translation's credit.

## Why
The core reading experience.

## Read first (web reference)
- `learn-quran-with-ai/apps/web/src/components/reader/reader-screen.tsx`
- `learn-quran-with-ai/apps/web/src/components/reader/ayah-item.tsx`
- `learn-quran-with-ai/apps/web/src/components/reader/surah-title-banner.tsx`
- `learn-quran-with-ai/apps/web/src/components/reader/ayah-list.tsx`
- `learn-quran-with-ai/docs/api/mobile-contract.md` and this repo's `docs/architecture.md`

## Contract
Uses `ScriptureReader` (task 001) only. Credit: `manifest.json` `sourceUrl` (always shown under the translation, like the web).

## Files
- feature/reader/build.gradle.kts (`plugins { id("noor.android.feature") }`)
- settings.gradle.kts (`include(":feature:reader")`) and app/build.gradle.kts (dependency)
- feature/reader/src/main/kotlin/com/noor/quran/feature/reader/ReaderViewModel.kt
- feature/reader/src/main/kotlin/com/noor/quran/feature/reader/ReaderScreen.kt
- feature/reader/src/main/kotlin/com/noor/quran/feature/reader/AyahItem.kt
- app: add androidx.navigation.compose to the version catalog and a NavHost in MainActivity (`home`, `reader/{surah}`)
- feature/home: `HomeScreen(onOpenSurah: (Int) -> Unit)`
- feature/reader/src/test/.../ReaderViewModelTest.kt

## Port / signature (keep it exactly)
```kotlin
sealed interface ReaderUiState {
    data object Loading : ReaderUiState
    data class Ready(val surah: Surah, val text: SurahText, val credit: String) : ReaderUiState
    data object Unavailable : ReaderUiState   // offline and never downloaded
}
class ReaderViewModel(surah: Int, catalog: SurahCatalog, reader: ScriptureReader, translations: TranslationCatalog, languageCode: String) : ViewModel()
```

## Acceptance criteria
- [ ] Opening Al-Fatihah shows 7 ayat; Arabic is right-aligned in the Quran font, translation in the reader's language default.
- [ ] Offline with nothing cached shows the `offline.reader` UI string and a retry, not a crash.
- [ ] Every visible string comes from the generated i18n keys (no literals).
- [ ] Scrolling a 286-ayah surah stays smooth (lazy list, stable keys = ayah number).

## Tests to add
- View model: Loading → Ready with fake ports; Unavailable when the reader throws.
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
