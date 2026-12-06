---
name: add-ui-language
description: Use when adding a new interface language to Noor's Android app, translating new UI text, or fixing a translation.
---

# Add or update an interface language

Interface text lives in app/src/main/res/values/strings.xml. English is the source of truth. The web app's `apps/web/src/i18n/messages/{code}.json` already has 56 languages: reuse its wording so the apps and web say the same thing.

## New text

1. Add the English string first. Never hard-code user-facing text in code.
2. Values go in placeholders (`%1$d`, `%1$s`).
3. Plurals use the platform's plural support (`<plurals>`) with that language's CLDR categories.

## New language

1. Add app/src/main/res/values-{code}/strings.xml with every key.
2. Layout uses start/end (`padding(start = …)`, `Arrangement.Start`), never left/right, so RTL works (`android:supportsRtl="true"` is set).
3. "Noor" stays untranslated. Use the terms speakers actually use for surah, ayah, juz and tafseer.

Translations drafted by AI need a native speaker's review; say so in the pull request.
