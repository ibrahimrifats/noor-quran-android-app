# 009 · Surah introduction (Tadabbur sheet)

| | |
| --- | --- |
| Status | open |
| Depends on | 003 |
| Module | :core:data + :feature:reader |
| Who | Any contributor or agent, following this file exactly |

## Goal
Show a surah's introduction from a verified source in the reader's language, else English.

## Why
Same as the web's Tadabbur sheet.

## Read first (web reference)
- `learn-quran-with-ai/apps/web/src/lib/reader/surah-info.ts` (resolveSurahInfoLanguage)
- `learn-quran-with-ai/apps/web/src/components/reader/tadabbur-sheet.tsx`
- `learn-quran-with-ai/data/schemas/surah-info.schema.json`
- `learn-quran-with-ai/docs/api/mobile-contract.md` and this repo's `docs/architecture.md`

## Contract
`surah-info/manifest.json`, `surah-info/{lang}/{n}.json` (Storage). Text exactly as the source; credit line always shown; never machine-translated.

## Files
- core/data/.../ports/SurahInfoReader.kt
- core/data/.../adapters/StaticSurahInfoReader.kt
- feature/reader/.../SurahInfoSheet.kt
- tests

## Port / signature (keep it exactly)
```kotlin
interface SurahInfoReader { suspend fun forSurah(surah: Int, languageCode: String): SurahInfo? }
```

## Acceptance criteria
- [ ] Language resolution identical to the web.
- [ ] Headings and paragraphs shown as plain text, source and edition credited.

## Tests to add
- Language resolution cases.
- Decoding against a schema-valid sample (add one real file from Storage to the fixtures via the web repo first).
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
