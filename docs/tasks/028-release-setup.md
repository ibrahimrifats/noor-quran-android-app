# 028 · Store release setup

| | |
| --- | --- |
| Status | open |
| Depends on | 017 |
| Module | :app |
| Who | **Architect review**: write the plan, then stop and ask the maintainer before coding |

## Goal
Signed release builds, store listing, privacy labels that match the privacy page, and a CI release job.

## Why
Shipping.

## Read first (web reference)
- `learn-quran-with-ai/apps/web/src/app/[locale]/privacy` (the privacy page)
- `learn-quran-with-ai/docs/seo/strategy.md (App stores section)`
- `learn-quran-with-ai/docs/api/mobile-contract.md` and this repo's `docs/architecture.md`

## Contract
Privacy labels must list exactly what the privacy page lists (INVARIANTS: privacy). Signing keys never in git.

## Files
- Play App Signing; upload key in CI secrets
- versionCode from CI run number
- Data safety form draft in docs/release/

## Port / signature (keep it exactly)
```kotlin
(none)
```

## Acceptance criteria
- [ ] A release build is produced by CI from a tag.
- [ ] Privacy answers reviewed by the maintainer.

## Tests to add
- (none: checklist in docs/release/)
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
