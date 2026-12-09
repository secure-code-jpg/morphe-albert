#!/usr/bin/env bash
set -euo pipefail
root="$(cd -- "$(dirname -- "$0")/.." && pwd)"
validator="$root/tools/validate-catalogue.sh"
tmp="$(mktemp -d)"
trap 'rm -rf -- "$tmp"' EXIT
version="$(bash "$validator" --version)"
# Use the real published catalogue as a baseline, replacing only the fixture's
# release version so the tests also work during a version bump.
jq --arg version "$version" --arg pin "8635e5cd6e4e61bf18446d3ca78e25c115b35ad9916c2b6f87e8a8be7a82891c" '.version = $version | (.patches[].compatiblePackages[].signatures) = [$pin]' "$root/patches-list.json" > "$tmp/good.json"

reject() {
    local label="$1"
    shift
    if bash "$validator" "$@" > "$tmp/result" 2>&1; then
        printf 'FAIL: accepted %s\n' "$label" >&2
        exit 1
    fi
    printf 'PASS: rejected %s\n' "$label"
}
mutate() {
    local label="$1" filter="$2"
    jq "$filter" "$tmp/good.json" > "$tmp/bad.json"
    reject "$label" "$tmp/bad.json"
}

bash "$validator" "$tmp/good.json"
printf '{not JSON\n' > "$tmp/bad.json"
reject "invalid JSON" "$tmp/bad.json"
cat "$tmp/good.json" "$tmp/good.json" > "$tmp/bad.json"
reject "multiple JSON documents" "$tmp/bad.json"
mutate "empty catalogue" '.patches = []'
mutate "duplicate names" '.patches += [.patches[0]]'
mutate "empty patch name" '.patches[0].name = " "'
mutate "missing compatibility" 'del(.patches[0].compatiblePackages)'
mutate "null compatibility" '.patches[0].compatiblePackages = null'
mutate "empty compatibility" '.patches[0].compatiblePackages = []'
mutate "wrong package" '.patches[0].compatiblePackages[0].packageName = "other.app"'
mutate "wrong APK type" '.patches[0].compatiblePackages[0].apkFileType = "APK"'
mutate "missing certificate pin" 'del(.patches[0].compatiblePackages[0].signatures)'
mutate "wrong certificate pin" '.patches[0].compatiblePackages[0].signatures = ["wrong"]'
mutate "extra certificate pin" '.patches[0].compatiblePackages[0].signatures += ["wrong"]'
mutate "empty targets" '.patches[0].compatiblePackages[0].targets = []'
mutate "wrong app version" '.patches[0].compatiblePackages[0].targets[0].version = "9.51.0"'
mutate "wrong version code" '.patches[0].compatiblePackages[0].targets[0].versionCodes.ARM64_V8A = 1'
mutate "missing ABI" 'del(.patches[0].compatiblePackages[0].targets[0].versionCodes.X86)'
mutate "string version code" '.patches[0].compatiblePackages[0].targets[0].versionCodes.X86 = "1808940890"'
mutate "non-experimental target" '.patches[0].compatiblePackages[0].targets[0].isExperimental = false'
mutate "wrong minimum SDK" '.patches[0].compatiblePackages[0].targets[0].minSdk = 21'
mutate "unapproved default" '(.patches[] | select(.default == false) | .default) = true'
mutate "disabled approved default" '(.patches[] | select(.name == "Disable Firebase collection defaults") | .default) = false'
mutate "non-boolean default" '.patches[0].default = "false"'
mutate "wrong catalogue version" '.version = "not-the-build-version"'

# Synthetic ZIP fixtures exercise structural checks only; not valid executable
# patch bundles. The workflow separately validates the real Gradle output.
python3 - "$tmp" "$version" <<'PY'
from pathlib import Path
import sys
from zipfile import ZipFile

root, version = Path(sys.argv[1]), sys.argv[2]
name = f"patches-{version}.mpp"
entries = {
    "META-INF/MANIFEST.MF": f"Manifest-Version: 1.0\r\nVersion: {version}\r\n\r\n".encode(),
    "local/privacy/ah/PrivacyPatchesKt.class": b"\xca\xfe\xba\xbe",
    "classes.dex": b"dex\n035\x00",
}
for case in ("good", "missing-dex", "bad-dex", "bad-version", "bad-crc", "empty", "malformed"):
    directory = root / case
    directory.mkdir()
    file = directory / name
    if case == "empty":
        file.touch()
        continue
    if case == "malformed":
        file.write_bytes(b"not a zip")
        continue
    data = entries.copy()
    if case == "missing-dex":
        del data["classes.dex"]
    if case == "bad-dex":
        data["classes.dex"] = b"not dex"
    if case == "bad-version":
        data["META-INF/MANIFEST.MF"] = b"Manifest-Version: 1.0\r\nVersion: wrong\r\n\r\n"
    with ZipFile(file, "w") as archive:
        for key, value in data.items():
            archive.writestr(key, value)
    if case == "bad-crc":
        file.write_bytes(file.read_bytes().replace(b"dex\n035\x00", b"dex\n036\x00", 1))
PY
asset="patches-$version.mpp"
bash "$validator" "$tmp/good.json" "$tmp/good/$asset"
for case in missing-dex bad-dex bad-version bad-crc empty malformed; do
    reject "$case bundle" "$tmp/good.json" "$tmp/$case/$asset"
done
for suffix in sources javadoc; do
    cp "$tmp/good/$asset" "$tmp/patches-$version-$suffix.mpp"
    reject "$suffix bundle" "$tmp/good.json" "$tmp/patches-$version-$suffix.mpp"
done
printf 'All validator fixtures passed.\n'
