# 007 · Word-by-word: transliteration and meanings

| | |
| --- | --- |
| Status | open |
| Depends on | 003, 004 |
| Module | :core:data + :feature:reader |
| Who | Any contributor or agent, following this file exactly |

## Goal
Under each Arabic word, optionally show its transliteration and its meaning in the reader's language.

## Why
Same as the web's word-by-word reader; helps learners.

## Read first (web reference)
- `learn-quran-with-ai/apps/web/src/lib/reader/word-data.ts` (resolveGlossLanguage)
- `learn-quran-with-ai/apps/web/src/components/reader/ayah-word.tsx`
- `learn-quran-with-ai/apps/web/src/data/ports/planned-ports.ts` (WordByWordReader)
- `learn-quran-with-ai/docs/api/mobile-contract.md` and this repo's `docs/architecture.md`

## Contract
`words/manifest.json`, `words/transliteration/{n}.json`, `words/gloss/{lang}/{n}.json`. Credit from `words/manifest.json` `source`. A gloss is never machine-translated: only languages in the manifest.

## Files
- core/data/.../ports/WordByWordReader.kt
- core/data/.../adapters/StaticWordByWordReader.kt
- feature/reader/.../WordGrid.kt
- tests

## Port / signature (keep it exactly)
```kotlin
interface WordByWordReader {
    /** Per ayah, per word. Null when the surah has no word data. */
    suspend fun words(surah: Int, glossLanguage: String): List<AyahWords>?
    suspend fun glossLanguages(): List<String>
}
```

## Acceptance criteria
- [ ] Gloss language = the reader's choice if available, else the interface language if available, else English (web `resolveGlossLanguage`).
- [ ] Words wrap right-to-left; each column shows Arabic, transliteration, meaning.
- [ ] Toggles from settings (`showTransliteration`, `showWordByWord`) apply.

## Tests to add
- Gloss language resolution (3 cases).
- Fixtures for surah 112 decode; word counts match the Arabic.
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
