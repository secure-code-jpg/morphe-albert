#!/usr/bin/env sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"

# The Kotlin file is now canonical. Keep the legacy build entry point,
# but never extract over it (even when the gzip is newer).
exec sh "$ROOT/tools/verify-source.sh"
