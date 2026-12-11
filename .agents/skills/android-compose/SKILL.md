---
name: android-compose
description: Use when writing or reviewing Kotlin and Jetpack Compose code in Noor's Android app - screens, composables, view models, UI state, lists, navigation, theming, spacing and coroutines.
---

# Android coding (Kotlin + Jetpack Compose)

These are the coding rules for every screen and view model. Where a rule
names a library, this repo's own choice (from `docs/architecture.md` and
`docs/adr/`) wins; those cases are marked **In Noor**.

## UI

- Jetpack Compose with Material 3 only. No XML layouts.
- `dp` for layout and padding, `sp` for text. Never raw pixels.
- Consistent spacing: `Arrangement.spacedBy(X.dp)` and the shared spacing
  tokens (`Spacing` / `Dimens` in `:core:design`; create them there the
  first time a screen needs one), never ad-hoc numbers.
  Adapt to device width with `WindowSizeClass`.
- Layout uses start/end, never left/right, so RTL works.

## Architecture

- MVVM + unidirectional data flow (UDF). Business logic stays out of
  composables: events go up to the view model, state comes down.
- Repository pattern. **In Noor** the "repositories" are the **ports** in
  `:core:data` (and `:core:audio`, `:core:recitation`). A view model takes
  ports in its constructor; a screen never touches the network, files or a
  database directly.

## State

- The view model exposes one immutable `UiState` through a `StateFlow`; the
  screen collects it with `collectAsStateWithLifecycle()`.
- Hoist state. Use `remember` for UI-only state and `derivedStateOf` when a
  value is computed from state that changes more often than the result.

## Lists

- `LazyColumn`, `LazyRow` or `LazyVerticalGrid`, always with a stable `key`
  and a `contentType`.

## Concurrency

- Kotlin coroutines (`viewModelScope`, `Dispatchers.IO`) and `Flow`. Never
  block the main thread.

## Navigation

- Type-safe Navigation Compose with `@Serializable` routes. Navigation lives
  in `:app`; a feature exposes its screen and never imports another feature.

## Networking and storage

- `kotlinx.serialization` for JSON.
- General rule: Retrofit or Ktor for HTTP, Room for databases, DataStore for
  preferences. **In Noor** HTTP goes through the `HttpClient` port (OkHttp
  adapter, HTTPS only) and files through the `FileStore` port; features use
  neither directly. Adding Room, DataStore, Retrofit or Ktor is an
  architecture change: propose it through the `feature-design` skill first.

## Dependency injection

- Constructor injection everywhere.
- General rule: Hilt or Koin. **In Noor** wiring is manual in `AppContainer`
  (the composition root in `:app`). Don't add Hilt or Koin without an
  approved proposal.

## Theming and resources

- `MaterialTheme` tokens (from `NoorTheme`), vector drawables. No hard-coded
  hex colours.
- No hard-coded UI strings. **In Noor** UI text is generated into `:core:i18n`
  from the web's `en.json` (`make strings`); see the `add-ui-language` skill.

## Code quality

- Small, stateless composables. `modifier: Modifier = Modifier` is the first
  optional parameter.
- Add a `@Preview` to every UI component, fed by fakes, not real ports.
- Files of 200–600 lines at most; finish with `make check`.
