# Architecture

How the Android app is built, and how to add a feature without breaking
what already works. The iOS app (`noor-quran-iOS-app`) has the same layers
and the same names, and the web app (`learn-quran-with-ai`) is the
reference, so a feature moves between platforms by name.

## The idea in one picture

```
 feature/*  (screens + view models)          what the reader sees
      │ depends on ports only
      ▼
 core:data ports  ── SurahCatalog, QuranDataFiles, AppConfigSource …
 core:audio port  ── RecitationAudio          core:recitation ── PronunciationEngine
      ▲ implemented by adapters
      │
 core:data adapters ──► core:network (HttpClient)   core:storage (FileStore)
      │                        │                          │
      ▼                        ▼                          ▼
 bundled JSON           web CDN / Supabase Storage   files on the device

 app  (AppContainer)  the composition root: the only module that sees every adapter
```

A screen asks a port ("give me the surahs") and never knows whether the
answer came from the bundled copy, the cache or the network. Tests and
previews pass fakes to the same constructor.

## Modules

| Module | Kind | Holds | May depend on |
| --- | --- | --- | --- |
| `:app` | Android app | `AppContainer` (wires adapters to ports), `MainActivity`, navigation, logcat sink | everything |
| `:core:common` | JVM | `NoorLog` (one logging facade) | nothing |
| `:core:model` | JVM | Plain data: `Surah`, `AyahRef`, `AppConfig`, `TranslationInfo`, `WordTiming` | nothing |
| `:core:network` | JVM | `HttpClient` port, OkHttp adapter, `UrlPolicy` (HTTPS only), `RetryingHttpClient` | common |
| `:core:storage` | JVM | `FileStore` port, `DiskFileStore` (atomic writes, path guard), cache vs downloads | nothing |
| `:core:data` | JVM | Contract DTOs and mappers, the data **ports**, and their adapters | model, common, network, storage |
| `:core:audio` | Android lib | `RecitationAudio` port, `SourceFailover`, `AyahAudioUrls` | model, common |
| `:core:recitation` | JVM | `PronunciationEngine` port + mock (the Quran Lab SDK adapter comes in a task) | model |
| `:core:i18n` | Android lib | UI text **generated** from the web's `en.json` (56 languages), `LocaleDefaults` | model |
| `:core:design` | Android lib | `NoorTheme`, colours, fonts and shared Compose components | nothing |
| `:core:settings` | Android lib | `SettingsStore` port + DataStore adapter (reader settings, language, appearance) | model |
| `:core:reminders` | Android lib | `WorkManagerReminderScheduler` (the `ReminderScheduler` adapter: daily reminder, Verse of the Day) | model, data, common, i18n |
| `:feature:<name>` | Android lib + Compose | One screen or flow: composables + view model | model, data, design, i18n, audio, recitation |

`make graph` (`scripts/check-module-graph.sh`) enforces the arrows. A feature
never imports `:core:network` or `:core:storage`, never imports another
feature, and nothing in `core` imports a feature. Modules that don't need
Android are plain JVM modules: they compile and test fastest, and they can't
call Android APIs by accident.

**Build setup** lives once in `build-logic/` (convention plugins). A new
module's build file is a few lines:

```kotlin
plugins { id("noor.android.feature") }   // or noor.jvm.library / noor.android.library
```

Then add `include(":feature:reader")` to `settings.gradle.kts`, and one
`implementation(project(...))` to `app/build.gradle.kts`. Every version is
pinned in `gradle/libs.versions.toml`.

## Add a feature: the recipe

1. Read the web version: its port in
   `learn-quran-with-ai/apps/web/src/data/ports/`, and its screen. Reuse the
   names.
2. Add the **port** (an interface) in the core module it belongs to, with a
   doc comment that states its contract, e.g. "returns null when not found,
   never throws".
3. Add the **adapter** next to it, and test it with fakes
   (`FakeHttp`, `InMemoryFileStore`).
4. Wire it with one line in `AppContainer`.
5. Add `:feature:<name>`. Its view model takes ports in its constructor;
   test it with a fake port.
6. UI text: add it to the web's `en.json` first, then run `make strings`.
   Never write a user-visible string in Kotlin.
7. Run `make check`.

## Data and offline

- **Same source as the web** (ADR 0002, web ADR 0008). The contract is
  `learn-quran-with-ai/docs/api/mobile-contract.md`.
- **Offline first.** `CachedQuranDataFiles.get(path)` tries, in order:
  1. the reader's downloads
  2. a fresh cache entry (under 1 day old)
  3. each data host from `app-config.json`, sending an ETag
  4. a stale cached copy

  It fails only when no copy exists anywhere.
- **Two storage areas** (`StorageAreas`):
  - `cache` (`cacheDir/noor-data`): can be rebuilt, and the OS may clear it.
  - `downloads` (`filesDir/noor-downloads`): what the reader chose to keep. Updates never delete it.
- **Writes are atomic.** Each file is written to a temp file and then renamed,
  so a crash never leaves half a JSON file behind.
- **Remote config** (`RemoteAppConfigSource`):
  - The bundled copy is used at the first launch.
  - After that, the last good download is used, refreshed at every start.
  - A broken file is ignored. The server can never stop reading.
- **Contract tests.** `make contract` copies the web's real files into
  `core/data/src/test/resources/contract/`, and `ContractFixturesTest`
  decodes them all. When the web changes a format, CI fails here.

## Audio

- **URLs:** `{source}/{SSS}{AAA}.mp3`, from `app-config.json`
  `audio.sources`. EveryAyah comes first, then our backup copy.
- **Failover:** `SourceFailover` ports the web's `source-failover.ts`
  exactly.
  - It moves to the next source on an error, or after `startTimeoutMs` with
    no sound.
  - That deadline is armed only while a next source exists.
  - It is unit-tested with virtual time.
- **The player** (Media3 ExoPlayer with a `MediaSessionService`, for
  background play and lock-screen controls) is added by a task. It
  implements `RecitationAudio` and drives `SourceFailover` through
  `FailoverPlayer`.
- **Word highlight:** comes from `timings/{n}.json`.

## Recitation practice (on-device AI)

`PronunciationEngine` matches the web's contract. Until the SDK task lands,
`MockPronunciationEngine` stands in. It judges nothing.

The real adapter wraps Quran Lab's `ai.quranlab:tajweedformer`, and its rules
are in `.agents/skills/quranlab-sdk/SKILL.md`:
- The model downloads from Quran Lab and is never bundled.
- Audio never leaves the phone.
- Every mistake, highlight or score comes from the skill's documented
  engine and passes its test vectors.

## Security (open source, so assume attackers read the code)

| Concern | What we do |
| --- | --- |
| Secrets | `secrets.properties` (git-ignored) or CI env vars → `BuildConfig`. Only public client keys ship. The Supabase secret key never goes in the app. |
| Transport | Release builds are HTTPS-only and trust system CAs only (`network_security_config.xml`). `UrlPolicy` checks every URL, redirects included. Debug builds allow plain HTTP only to `10.0.2.2`/`localhost`. |
| Untrusted input | Typed decoding (`ContractJson`), a 32 MB body cap, `SafePath` against path traversal, and tafseer and footnotes shown as plain text, never HTML. |
| Sign-in (task) | Supabase PKCE in Custom Tabs, never a WebView. Session in Keystore-backed encrypted storage, excluded from backups (`data_extraction_rules.xml`). |
| Privacy | No personal data in logs (`NoorLog`). Recitation audio stays on the device. Bookmarks, progress and settings stay local unless a reviewed migration adds sync. |
| Supply chain | Pinned versions, Dependabot, CodeQL, gitleaks in CI, R8 in release. |

## Debugging

- **Logs:** filter logcat with `Noor/` (tags like `Noor/Data`,
  `Noor/Http`, `Noor/Audio`). One tap's journey can be followed across
  modules. Release builds log warnings and errors only.
- **Where does X come from?** Open `AppContainer`. Every port is wired there.
- **Test against your local web app:** set
  `NOOR_WEB_ORIGIN=http://10.0.2.2:3000` in `secrets.properties` and run
  `make dev` in the web repo.
- **Bad data:**
  1. Clear the app's cache in Settings → Apps. Downloads are kept.
  2. Then compare the file with the fixture in
     `core/data/src/test/resources/contract/`.
- **Diagnostics screen:** a debug-only screen (task 024) shows the config,
  cache sizes, the last network errors and the audio source in use.

## Built for millions of readers

The phone does the work, and the servers only serve static files. The reading
path needs no database and no app server:
- static JSON from a CDN, cached on the device and revalidated with ETags
- audio from EveryAyah with our copy as backup

Signed-in features (Ramadan plan sync, profile) are the only server writes,
and they are throttled exactly as on the web.

## Work plan

Features are built from small task files in `docs/tasks/` (see its
`README.md`), in order. Each task names the web code to mirror, the
contract, the exact files and the tests.
