# 021 · Ramadan planner (on device)

| | |
| --- | --- |
| Status | open |
| Depends on | 003 |
| Module | :feature:ramadan (new) |
| Who | Any contributor or agent, following this file exactly |

## Goal
The web's Ramadan reading planner: khatm goal, days, daily portions in pages or juz, progress.

## Why
Seasonal feature of the web.

## Read first (web reference)
- `learn-quran-with-ai/apps/web/src/lib/ramadan/` (plan-math.ts, plan-options.ts, page-ranges.ts, ramadan-calendar.ts, plan-store.ts, ramadan.test.ts)
- `learn-quran-with-ai/apps/web/src/components/ramadan/`
- `learn-quran-with-ai/docs/api/mobile-contract.md` and this repo's `docs/architecture.md`

## Contract
`mushaf/madani-604.json` for pages. Plan stored on the device; sync is task 022.

## Files
- port lib/ramadan pure functions to Kotlin with their tests
- storage (Room, append-only migration)
- feature/ramadan

## Port / signature (keep it exactly)
```kotlin
interface RamadanPlanStore { val plan: Flow<RamadanPlan?>; suspend fun save(plan: RamadanPlan); suspend fun record(event: ReadingEvent) }
```

## Acceptance criteria
- [ ] Ported web tests pass.
- [ ] Respects `features.ramadanPlanner`.

## Tests to add
- All cases of ramadan.test.ts.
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
