---
name: add-data-feature
description: Use when implementing a new data-backed feature in Noor's Android app (surah reader, translations, tafseer, word-by-word, bookmarks, audio, recitation), or swapping where existing data comes from.
---

# Add a data feature (ports and adapters)

Screens never touch the network, files or a database directly. They call `Services.<name>`. This keeps the code open for extension without editing what works.

1. **Port.** Check the web app's `apps/web/src/data/ports/` for the same feature and reuse its name and contract. Add a Kotlin `interface` in `app/src/main/java/com/noor/quran/data/ports/`. Keep it small, one job. Document "returns null when not found".
2. **Model.** Value types in `app/src/main/java/com/noor/quran/model/`. Store **codes** in data; labels belong in UI resources.
3. **Source.** Bundled JSON, the web app's CDN, or Room or DataStore. All I/O runs off the main thread. Fall back gracefully (empty, or English) so an outage never breaks a screen.
4. **Adapter.** `app/src/main/java/com/noor/quran/data/adapters/<Name>.*`: `class X(...) : Port`, with its sources passed to the constructor. Add a test with fakes (JUnit (`*Test.kt` under `app/src/test/java/com/noor/quran`, with fakes)).
5. **Wire it.** One line in `app/src/main/java/com/noor/quran/data/Services`. With no backend yet, use a Null Object adapter.
6. **Offline.** Downloads are idempotent and resumable; the reader's downloads survive app updates (`INVARIANTS.md`).
7. **Check.** Run `make check`.
