#!/usr/bin/env bash
set -euo pipefail

root="$(cd -- "$(dirname -- "$0")/.." && pwd)"
fail() { printf 'Validation failed: %s\n' "$*" >&2; exit 1; }
semver='^(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)$'
version="$(sed -n 's/^version=//p' "$root/gradle.properties")"
[[ "$version" =~ $semver ]] || fail "gradle.properties must contain exactly one stable version=MAJOR.MINOR.PATCH"

if [[ "$#" -eq 1 && "$1" == --version ]]; then
    printf '%s\n' "$version"
    exit 0
fi
published=false
if [[ "$#" -eq 1 && "$1" == --published ]]; then
    published=true
    # Published metadata may legitimately lag the build version until release succeeds.
    version="$(jq -ers 'if length == 1 and (.[0].version | type == "string") then .[0].version else error("invalid published metadata") end' "$root/patches-bundle.json")"
    [[ "$version" =~ $semver ]] || fail "Invalid published metadata version"
    set -- "$root/patches-list.json"
fi
[[ "$#" -ge 1 && "$#" -le 2 ]] || fail "Usage: $0 --version | --published | CATALOGUE [BUNDLE]"
catalogue="$1"

# Slurp to reject empty files and multiple JSON documents. Every nested
# compatibility entry must pass, not just the first patch or target.
jq -es --arg version "$version" --arg pin "8635e5cd6e4e61bf18446d3ca78e25c115b35ad9916c2b6f87e8a8be7a82891c" --argjson published "$published" '
    def approved:
        ["Disable Firebase collection defaults", "Remove advertising identifier permissions"];
    def target:
        type == "object"
        and .version == "9.50.0"
        and .isExperimental == true
        and .minSdk == 32
        and (.versionCodes |
            type == "object"
            and (keys == ["ARM64_V8A", "ARMEABI_V7A", "X86", "X86_64"])
            and all(.[]; type == "number" and . == 1808940890));
    def compatibility:
        type == "object"
        and .packageName == "com.icemobile.albertheijn"
        and .apkFileType == "XAPK_REQUIRED"
        and (if $published and $version == "0.1.0" then .signatures == null else .signatures == [$pin] end)
        and (.targets | type == "array" and length == 1 and all(.[]; target));
    def patch:
        type == "object"
        and (.name | type == "string" and test("\\S"))
        and (.default | type == "boolean")
        and (.compatiblePackages | type == "array" and length == 1 and all(.[]; compatibility));
    length == 1 and (.[0] |
        type == "object" and .version == $version
        and (.patches |
            type == "array" and length > 0
            and all(.[]; patch)
            and (map(.name) | length == (unique | length))
            and (map(select(.default) | .name) | sort == (approved | sort))))
' "$catalogue" >/dev/null || fail "Invalid catalogue: JSON, version, patch names, compatibility or approved defaults"
printf 'Catalogue validated for version %s.\n' "$version"

if [[ "$#" -eq 2 ]]; then
    bundle="$2"
    [[ "$(basename -- "$bundle")" == "patches-$version.mpp" ]] || fail "Unexpected artifact filename (sources/Javadoc are not release bundles)"
    [[ -f "$bundle" && -s "$bundle" && ! -L "$bundle" ]] || fail "Missing, empty or symlinked patch bundle"
    # Python is part of the Ubuntu runner; no third-party packages are needed.
    # zipfile checks CRCs and works with Morphe's optional ZIP-comment signature.
    python3 - "$bundle" "$version" <<'PY'
import re
import sys
from zipfile import ZipFile, BadZipFile

bundle, version = sys.argv[1:]
try:
    with ZipFile(bundle) as archive:
        names = archive.namelist()
        if len(names) != len(set(names)):
            raise ValueError("duplicate archive entries")
        bad = archive.testzip()
        if bad is not None:
            raise ValueError("archive CRC mismatch")
        required = (
            "META-INF/MANIFEST.MF",
            "local/privacy/ah/PrivacyPatchesKt.class",
            "classes.dex",
        )
        for name in required:
            if archive.getinfo(name).file_size == 0:
                raise ValueError("empty required entry: " + name)
        manifest = archive.read(required[0]).decode("utf-8")
        main = manifest.replace("\r\n", "\n").replace("\r", "\n").split("\n\n", 1)[0]
        main = main.replace("\n ", "")
        versions = [line.split(": ", 1)[1] for line in main.splitlines()
                    if line.lower().startswith("version: ")]
        if versions != [version]:
            raise ValueError("manifest Version does not match Gradle version")
        with archive.open(required[1]) as cls:
            if cls.read(4) != b"\xca\xfe\xba\xbe":
                raise ValueError("invalid patch class header")
        with archive.open(required[2]) as dex:
            if not re.fullmatch(rb"dex\n[0-9]{3}\x00", dex.read(8)):
                raise ValueError("invalid Android DEX header")
except (OSError, BadZipFile, KeyError, ValueError, RuntimeError) as exc:
    sys.exit(f"Bundle validation failed: {exc}")
print("Bundle archive, required entries, headers and manifest version validated.")
PY
fi
