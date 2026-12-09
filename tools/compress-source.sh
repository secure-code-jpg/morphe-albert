#!/usr/bin/env sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"
SOURCE="$ROOT/patches/src/main/kotlin/local/privacy/ah/PrivacyPatches.kt"
OUTPUT="$SOURCE.gz"

# Do not store the source filename or timestamp in the gzip header.
TMP=$(mktemp "$OUTPUT.tmp.XXXXXX")
trap 'rm -f -- "$TMP"' EXIT
trap 'exit 1' HUP INT TERM
gzip -n -9 -c -- "$SOURCE" > "$TMP"
chmod 644 "$TMP"
mv -f -- "$TMP" "$OUTPUT"
printf 'Generated %s\n' "$OUTPUT"
