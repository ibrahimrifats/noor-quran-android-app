# 002 · Quran fonts and reading typography

| | |
| --- | --- |
| Status | open |
| Depends on | nothing |
| Module | :core:design |
| Who | Any contributor or agent, following this file exactly |

## Goal
Ship the Arabic fonts the web uses and expose reading text styles from the design module.

## Why
Arabic must render with a Quran font (correct marks and ligatures) on every phone, not the system font.

## Read first (web reference)
- `learn-quran-with-ai/apps/web/src/lib/reader/arabic-script.ts` (INDOPAK_FONT_URL)
- `learn-quran-with-ai/apps/web/public/fonts/ (the font files and their licence files)`
- `learn-quran-with-ai/apps/web/src/lib/reader/reader-settings.ts` (font size ranges: Arabic 20–56, translation 13–26)
- `learn-quran-with-ai/docs/api/mobile-contract.md` and this repo's `docs/architecture.md`

## Contract
No network. Fonts are bundled. Copy only fonts whose licence (OFL or similar) is in the web repo; add the licence text next to them.

## Files
- core/design/src/main/res/font/ (font files, lowercase names)
- core/design/src/main/kotlin/com/noor/quran/core/design/QuranTypography.kt (new)
- core/design/src/main/assets/licenses/ (licence texts)

## Port / signature (keep it exactly)
```kotlin
object QuranTypography {
    fun arabic(script: ArabicScript, sizeSp: Int): TextStyle   // Amiri Quran or IndoPak Nastaleeq
    fun translation(sizeSp: Int): TextStyle
    val ARABIC_SIZES: IntRange = 20..56
    val TRANSLATION_SIZES: IntRange = 13..26
}
```

## Acceptance criteria
- [ ] Arabic text in a preview renders in Amiri Quran (Uthmani) or IndoPak Nastaleeq (IndoPak).
- [ ] Sizes outside the ranges are clamped.
- [ ] Each font's licence ships with it; no font without a licence file in the web repo.

## Tests to add
- Clamping of sizes (unit test).
- The font resources exist and load (unit test that loads each by name).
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
