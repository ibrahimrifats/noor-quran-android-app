# 010 · Ayah audio player with source failover

| | |
| --- | --- |
| Status | open |
| Depends on | 003 |
| Module | :core:audio |
| Who | Any contributor or agent, following this file exactly |

## Goal
Play an ayah (and continue to the next) from EveryAyah, failing over to our server, in the background with lock-screen controls.

## Why
Listening is core; failover keeps it working when EveryAyah is down.

## Read first (web reference)
- `learn-quran-with-ai/apps/web/src/config/recitation.ts`
- `learn-quran-with-ai/apps/web/src/components/reader/audio/source-failover.ts`
- `learn-quran-with-ai/apps/web/src/components/reader/audio/`
- `learn-quran-with-ai/docs/api/mobile-contract.md` and this repo's `docs/architecture.md`

## Contract
`audio.sources` + `startTimeoutMs` from app-config (mobile-contract.md §4). The failover logic already exists and is tested (`SourceFailover` and the ayah URL builder in the same module). Do not rewrite it; drive it.

## Files
- version catalog: media3-exoplayer, media3-session (already listed)
- core/audio/src/main/kotlin/com/noor/quran/core/audio/Media3RecitationAudio.kt (implements RecitationAudio; Player.Listener → onSourceError / onPlaybackStarted)
- core/audio/src/main/kotlin/com/noor/quran/core/audio/PlaybackService.kt (MediaSessionService) + manifest entry with foregroundServiceType=mediaPlayback
- feature/reader: play button per ayah + mini player
- tests for the adapter's state mapping with a fake player

## Port / signature (keep it exactly)
```kotlin
RecitationAudio (exists in core/audio). Add `fun playFrom(ayah: AyahRef, continuous: Boolean)` only if needed, documented.
```

## Acceptance criteria
- [ ] Plays 1:1 then continues to 1:2… until the surah ends or the reader stops.
- [ ] With EveryAyah blocked (point source 0 to an invalid host in a debug config), playback comes from our server within ~8 s.
- [ ] Keeps playing with the screen off; lock-screen play/pause works.
- [ ] An interruption (call) pauses and does not fail over.

## Tests to add
- State mapping: error → next source; playing → Playing state; last source error → Failed.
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
