# Noor Quran: Android

The native Android app of Noor (learn-quran-with-ai). Read the Quran in 56
languages with 77 translations, and practise recitation with an on-device AI.

- Once per clone: `make setup`, so commits show your name only, never your email.
- Optional: `cp secrets.properties.example secrets.properties`. Only sign-in and the AI need keys; reading works without them.
- Open this folder in Android Studio and press Run.
- `make check` runs the module-graph check, lint, unit tests and a debug build.
- Architecture: `docs/architecture.md`. Work plan: `docs/tasks/`. Data contract: `learn-quran-with-ai/docs/api/mobile-contract.md`.
- AI agents: start with `AGENTS.md` and `INVARIANTS.md`.
