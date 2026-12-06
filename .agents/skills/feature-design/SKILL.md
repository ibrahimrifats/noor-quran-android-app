---
name: feature-design
description: Use when adding a feature, refactoring, or changing architecture in Noor's Android app, for example the surah reader, translations, tafseer, bookmarks, audio or recitation practice.
---

# Feature design (planned work)

Planned work goes through OpenSpec, so the plan is reviewable before code exists.

1. **Define.** Link or create a GitHub issue. Create an OpenSpec change with the `openspec-propose` skill. The proposal needs a measurable goal, for example "surah opens in < 300 ms on a low-end phone" or "app size grows < 2 MB".
2. **Look at the web app first.** The same feature may exist in `learn-quran-with-ai` (`apps/web/src/data/ports/`, `openspec/changes/`). Reuse its port names, data format and decisions.
3. **Generate.** List 2–3 real options. Never stop at the first idea.
4. **Evaluate.** Compare on performance, app size, offline behaviour, accessibility, i18n/RTL, privacy and cost. Recommend one. **Stop and wait for the maintainer's approval.**
5. **Implement.** Use `openspec-apply-change`. Small steps; `make check` passes after each one. For a data feature follow `add-data-feature`: port → adapter → one line in `Services`.
6. **Review.** Measure against the goal. Archive with `openspec-archive-change`. If the architecture changed, add an ADR in `docs/adr/`. Close the issue.

## Where things go

| Kind of change | Location |
| --- | --- |
| Data shapes | `app/src/main/java/com/noor/quran/model/` |
| Data contract (port) | `app/src/main/java/com/noor/quran/data/ports/` |
| Implementation (adapter) | `app/src/main/java/com/noor/quran/data/adapters/` |
| Wiring | `app/src/main/java/com/noor/quran/data/Services`, and only there |
| Screens | Composables in `app/src/main/java/com/noor/quran/ui/<feature>/` with a `ViewModel` that takes ports in its constructor |
| UI text | app/src/main/res/values/strings.xml |
| Tests | JUnit (`*Test.kt` under `app/src/test/java/com/noor/quran`, with fakes) |

Read `docs/architecture.md` and `INVARIANTS.md` before proposing.
