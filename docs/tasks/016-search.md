# 016 · Search: surahs, juz and ayah references

| | |
| --- | --- |
| Status | open |
| Depends on | 003 |
| Module | :feature:search (new) + :core:data |
| Who | Any contributor or agent, following this file exactly |

## Goal
One search box: '2:255' jumps to an ayah, '18' offers surah/juz/ayah 18, text matches surah names and meanings.

## Why
Same as the web's search.

## Read first (web reference)
- `learn-quran-with-ai/apps/web/src/lib/search/parse-query.ts` (Arabic-Indic digits too)
- `learn-quran-with-ai/apps/web/src/lib/search/search-quran.ts`
- `learn-quran-with-ai/apps/web/src/lib/search/juz.ts`
- `learn-quran-with-ai/apps/web/src/lib/search/search.test.ts`
- `learn-quran-with-ai/docs/api/mobile-contract.md` and this repo's `docs/architecture.md`

## Contract
Local only: `surahs.json` (bundled) and translated names `surah-names/{lang}.json`.

## Files
- core/data/.../search/ParseQuery.kt, SearchQuran.kt (ports of the web files)
- feature/search
- tests: port search.test.ts

## Port / signature (keep it exactly)
```kotlin
fun parseQuery(input: String): ParsedQuery; fun searchQuran(query: ParsedQuery, surahs: List<Surah>): SearchResults
```

## Acceptance criteria
- [ ] All web search tests pass when ported.
- [ ] Arabic-Indic and Persian digits work.

## Tests to add
- Ported web tests.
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
