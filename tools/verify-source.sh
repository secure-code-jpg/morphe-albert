#!/usr/bin/env sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"
SOURCE="$ROOT/patches/src/main/kotlin/local/privacy/ah/PrivacyPatches.kt"

TMP=$(mktemp "${TMPDIR:-/tmp}/privacy-patches.XXXXXX")
trap 'rm -f -- "$TMP"' EXIT
trap 'exit 1' HUP INT TERM
gzip -dc -- "$SOURCE.gz" > "$TMP"
if ! cmp -s -- "$SOURCE" "$TMP"; then
    printf '%s\n' 'Source mismatch: edit PrivacyPatches.kt, then run sh tools/compress-source.sh.' >&2
    exit 1
fi
printf '%s\n' 'Canonical Kotlin and compressed source match byte-for-byte.'
