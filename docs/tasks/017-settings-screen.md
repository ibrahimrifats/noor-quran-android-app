# 017 · Settings screen

| | |
| --- | --- |
| Status | open |
| Depends on | 004, 005, 006 |
| Module | :feature:settings (new) |
| Who | Any contributor or agent, following this file exactly |

## Goal
A Settings tab: translation, script, font sizes with live preview, toggles, theme, about and licences.

## Why
Same as the web's settings list.

## Read first (web reference)
- `learn-quran-with-ai/apps/web/src/components/settings/settings-list.tsx`
- `learn-quran-with-ai/apps/web/src/components/reader/settings/`
- `learn-quran-with-ai/docs/api/mobile-contract.md` and this repo's `docs/architecture.md`

## Contract
Settings store (task 004). Licences: fonts (task 002), data sources (QuranEnc, quran.com, EveryAyah, Tanzil if used).

## Files
- feature/settings/...
- app: bottom navigation (Home, Saved, Dashboard, Settings, Profile later)

## Port / signature (keep it exactly)
```kotlin
(uses SettingsStore)
```

## Acceptance criteria
- [ ] Every setting changes the reader immediately.
- [ ] About shows app version, source credits and licences; links open in the system browser.

## Tests to add
- View model maps settings to UI and back.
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
