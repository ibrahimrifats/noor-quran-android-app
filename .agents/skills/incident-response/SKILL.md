---
name: incident-response
description: Use when fixing a bug, crash, hang, broken screen, failing test or slow screen in Noor's Android app.
---

# Incident response (urgent work)

Work through these steps in order. Don't skip to the fix.

1. **Identify.** Reproduce first. State the symptom, who is affected (OS version, device, language, signed-in or not, online or offline), and since which app version. Check `git log` for recent changes to the area.
2. **Find the cause.** Use evidence, not guesses: the device log (Logcat, ANR traces, Play Console vitals), crash reports, `git log -p` / `git blame`. Write the root cause in one sentence.
3. **Decide.** Fix forward or roll back (halt the staged rollout). Choose the lowest-risk option and say why.
4. **Act.** Make the smallest safe fix. Add a regression test that fails before and passes after (JUnit (`*Test.kt` under `app/src/test/java/com/noor/quran`, with fakes)). Run `make check`.
5. **Review.** For anything users noticed, add a blameless postmortem in `docs/postmortems/YYYY-MM-DD-<slug>.md` (what happened, cause, fix, prevention). Prefer a test, lint rule or type over a note.

## Footguns to check first

- Work on the main thread (file reads, JSON parsing of a long surah, database) causes ANRs and jank.
- "Wrong language" usually means a missing translation file: adapters must fall back to English.
- Offline bugs: test with airplane mode after a fresh install and after an update.
- RTL bugs: test in Arabic or Urdu.
