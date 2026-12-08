# 020 · Profile tab

| | |
| --- | --- |
| Status | open |
| Depends on | 019, 015 |
| Module | :feature:profile (new) + :core:auth |
| Who | Any contributor or agent, following this file exactly |

## Goal
Profile tab: signed-out prompt, or the reader's name/avatar, optional gender and country, and on-device activity numbers.

## Why
Same as the web's Profile tab.

## Read first (web reference)
- `learn-quran-with-ai/apps/web/src/lib/profile/profile-api.ts`
- `learn-quran-with-ai/apps/web/src/components/settings/profile-dashboard.tsx`
- `learn-quran-with-ai/apps/web/src/components/settings/profile-card.tsx`
- `learn-quran-with-ai/docs/api/mobile-contract.md` and this repo's `docs/architecture.md`

## Contract
`profiles` select own row; update only `gender`, `country_code`, `details_prompted_at`; `rpc touch_last_seen()` at most every 5 minutes while open.

## Files
- core/data/.../ports/ProfileRepository.kt + SupabaseProfileRepository
- feature/profile

## Port / signature (keep it exactly)
```kotlin
interface ProfileRepository { suspend fun load(): Profile?; suspend fun updateDetails(gender: String?, countryCode: String?) ; suspend fun touchLastSeen() }
```

## Acceptance criteria
- [ ] Signed out: a sign-in card, and the on-device numbers still show.
- [ ] touch_last_seen throttled to 5 minutes.
- [ ] Only the allowed columns are ever updated.

## Tests to add
- Throttle.
- Update payload contains only allowed fields.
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
