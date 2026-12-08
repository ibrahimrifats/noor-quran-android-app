#!/bin/sh
# Keeps the module graph pointing one way (docs/architecture.md, "Modules"):
#   features -> ports (core:data, core:audio...)  never -> network/storage/other features
#   core     -> never a feature
#   model    -> nothing
# A grep over build files: fast, runs anywhere, and its failure names the line.
set -eu
cd "$(dirname "$0")/.."
status=0

fail() {
    echo "Module graph: $1" >&2
    status=1
}

for file in feature/*/build.gradle.kts; do
    [ -f "$file" ] || continue
    if grep -nE 'project\(":(core:network|core:storage|feature:[^"]*)"\)' "$file"; then
        fail "$file: a feature uses ports only (no :core:network, :core:storage or other features)"
    fi
done

for file in core/*/build.gradle.kts; do
    if grep -n 'project(":feature:' "$file"; then
        fail "$file: core modules never depend on a feature"
    fi
done

if grep -n 'project(' core/model/build.gradle.kts; then
    fail "core/model depends on nothing"
fi

[ "$status" -eq 0 ] && echo "Module graph OK"
exit "$status"
