# 001 · Scripture reader data (Arabic + translation)

| | |
| --- | --- |
| Status | open |
| Depends on | nothing |
| Module | :core:data |
| Who | Any contributor or agent, following this file exactly |

## Goal
Load one surah's Arabic (Uthmani) text with one translation, offline first.

## Why
Every reading screen needs it. It is the web's `ScriptureReader` + `TranslationSource` ports.

## Read first (web reference)
- `learn-quran-with-ai/apps/web/src/data/ports/quran-ports.ts` (ScriptureReader, TranslationSource)
- `learn-quran-with-ai/apps/web/src/data/adapters/quran-scripture-reader.ts`
- `learn-quran-with-ai/apps/web/src/types/translation.ts`
- `learn-quran-with-ai/docs/api/mobile-contract.md` and this repo's `docs/architecture.md`

## Contract
`arabic/{n}.json`, `translations/{id}/{n}.json`, `manifest.json` (mobile-contract.md §2). Fixtures: `arabic/112.json`, `translations/english_saheeh/112.json`, `manifest.json`.

## Files
- core/model/src/main/kotlin/com/noor/quran/core/model/SurahText.kt (new: `SurahText(surah: Int, translationId: String, ayat: List<AyahText>)`, `AyahText(ayah, arabic, translation, footnotes)`)
- core/data/src/main/kotlin/com/noor/quran/core/data/ports/ScriptureReader.kt (new)
- core/data/src/main/kotlin/com/noor/quran/core/data/ports/TranslationCatalog.kt (new)
- core/data/src/main/kotlin/com/noor/quran/core/data/adapters/StaticScriptureReader.kt (new, uses QuranDataFiles + ContractJson DTOs that already exist)
- core/data/src/main/kotlin/com/noor/quran/core/data/adapters/StaticTranslationCatalog.kt (new)
- app/src/main/java/com/noor/quran/AppContainer.kt (2 lines: wire both)
- core/data/src/test/kotlin/com/noor/quran/core/data/StaticScriptureReaderTest.kt (new)

## Port / signature (keep it exactly)
```kotlin
interface ScriptureReader {
    /** Null when [surah] is outside 1..114. Falls back to "english_saheeh" when [translationId] has no file. */
    suspend fun read(surah: Int, translationId: String): SurahText?
}

interface TranslationCatalog {
    /** All translations from manifest.json, in file order. */
    suspend fun list(): List<TranslationInfo>
    /** The first translation for [languageCode], else "english_saheeh" (same rule as the web). */
    suspend fun defaultFor(languageCode: String): TranslationInfo
}
```

## Acceptance criteria
- [ ] Surah 112 with `english_saheeh` returns 4 ayat whose Arabic and translation equal the fixture text **byte for byte** (INVARIANTS #1: never edit Quran text).
- [ ] An unknown translation id falls back to `english_saheeh`, and `SurahText.translationId` says which one was used.
- [ ] Footnotes are kept as given (nil/null when absent).
- [ ] Arabic and translation are fetched in parallel.

## Tests to add
- Fake `QuranDataFiles` serving the fixtures: surah 112 is decoded correctly.
- Unknown translation → English fallback.
- Surah 0 and 115 → null/nil without a network call.
- `defaultFor("bn")` returns a Bengali translation; `defaultFor("xx")` returns english_saheeh.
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
