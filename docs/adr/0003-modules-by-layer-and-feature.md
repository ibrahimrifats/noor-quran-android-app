# 0003: Modules by layer and by feature, with manual dependency injection

- Status: accepted
- Date: 2026-12-08

## Context
Every web feature will come to this app over the years, and many
contributors (and AI agents) will touch it. One app module lets any file
import any other, so boundaries erode and builds slow down.

## Decision
- **Gradle modules:**
  - `:core:*` for shared layers (model, network, storage, data, audio,
    recitation, i18n, design)
  - `:feature:*` for each screen or flow
  - `:app` as the composition root
- **JVM modules** where Android isn't needed.
- **Shared build setup** in `build-logic/` convention plugins.
- **Enforced direction:** `scripts/check-module-graph.sh` (`make graph`)
  allows features → ports only.
- **Dependency injection** is manual, through `AppContainer`, with no
  Hilt or Dagger.

## Consequences
- Boundaries are enforced by the compiler and by a script that names the
  offending line.
- Incremental builds recompile only what changed.
- "Where does this come from?" is answered by one readable file
  (`AppContainer`), not generated code.
- Cost: a little wiring by hand per feature. A new module needs one
  `include` and a three-line build file.

## Alternatives considered
- **Single module:** simplest today, but the boundaries can't be enforced.
- **Hilt:** less wiring, but annotation processing, slower builds and
  errors that are harder to read for new contributors.
