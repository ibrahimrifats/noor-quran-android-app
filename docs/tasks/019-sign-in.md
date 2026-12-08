# 019 · Google sign-in (Supabase, PKCE)

| | |
| --- | --- |
| Status | open |
| Depends on | 017 |
| Module | :core:auth (new) |
| Who | **Architect review**: write the plan, then stop and ask the maintainer before coding |

## Goal
Optional Google sign-in through Supabase Auth, in the system browser, with the session stored securely.

## Why
Needed for Profile and Ramadan sync. Reading never requires it.

## Read first (web reference)
- `learn-quran-with-ai/apps/web/src/components/auth/google-sign-in-button.tsx`
- `learn-quran-with-ai/apps/web/src/app/api/auth/callback/route.ts`
- `learn-quran-with-ai/apps/web/src/lib/supabase/`
- `learn-quran-with-ai/docs/adr/0005-auth-session-in-browser.md`
- `learn-quran-with-ai/docs/api/mobile-contract.md` and this repo's `docs/architecture.md`

## Contract
mobile-contract.md §6. Redirect `com.noor.quran://auth-callback` must be added in Supabase → Auth → URL configuration by the maintainer. Publishable key only.

## Files
- supabase-kt (auth) in the version catalog
- Custom Tabs flow with PKCE; intent filter for the callback scheme (exported, validated host/path)
- Session in EncryptedSharedPreferences `auth.xml` (already excluded from backups)
- port AuthSession { val user: Flow<User?>; suspend fun signIn(); suspend fun signOut() }

## Port / signature (keep it exactly)
```kotlin
interface AuthSession { val user: StateFlow<AppUser?>; suspend fun signInWithGoogle(activity: Activity); suspend fun signOut() }
```

## Acceptance criteria
- [ ] Sign-in, restart (still signed in), sign-out (session removed from secure storage).
- [ ] No token in logs, backups or plain preferences.
- [ ] Cancelled sign-in returns quietly.

## Tests to add
- Callback URL validation (wrong scheme/host rejected).
- Session store round trip with a fake secure store.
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
