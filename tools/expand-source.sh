#!/usr/bin/env sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"
SOURCE="$ROOT/patches/src/main/kotlin/local/privacy/ah/PrivacyPatches.kt.gz"
OUTPUT="$ROOT/patches/src/main/kotlin/local/privacy/ah/PrivacyPatches.kt"
gzip -dc "$SOURCE" > "$OUTPUT"
printf 'Expanded %s\n' "$OUTPUT"
