#!/usr/bin/env python3
"""Fail-closed preflight for the exact original AH 9.50.0 XAPK. No APK is committed."""
import argparse
import hashlib
import re
import shutil
import subprocess
import sys
import tempfile
import zipfile
from pathlib import Path

CERTIFICATE = "8635e5cd6e4e61bf18446d3ca78e25c115b35ad9916c2b6f87e8a8be7a82891c"
XAPK_SHA256 = "1f987bbd1bfe102b83fbadd2930543f073854a45a785aeb5e5c4036b91998264"
APKS = {
    "com.icemobile.albertheijn.apk": (84198523, "813f5adec2c82b12296538b66c3674a4c2f5787abda6642c9a2bf0e9d6133587"),
    "config.arm64_v8a.apk": (213267739, "74ad1b797d1af75739387a3888c8af8f586d63839c887a0bc4dd87a0082324c6"),
    "config.mdpi.apk": (1197154, "bb1cfd9eb39fd384f12bd963e9bb30e4d08b365409730cc7cadea77d918e9181"),
}


def verify(path, apksigner):
    # Copy once to a private directory so the inspected bytes cannot change
    # between the outer hash, archive inspection and signer verification.
    with tempfile.TemporaryDirectory(prefix="ah-apk-verify-") as directory:
        work = Path(directory)
        original = work / "input.xapk"
        with path.open("rb") as source, original.open("xb") as target:
            shutil.copyfileobj(source, target, 1024 * 1024)
        with original.open("rb") as source:
            if hashlib.file_digest(source, "sha256").hexdigest() != XAPK_SHA256:
                raise ValueError("XAPK SHA-256 differs from the reviewed original")
        with zipfile.ZipFile(original) as archive:
            names = archive.namelist()
            if len(names) != len(set(names)):
                raise ValueError("Duplicate archive entries")
            if {name for name in names if name.lower().endswith(".apk")} != set(APKS):
                raise ValueError("Unexpected or missing APK split")
            for name, (size, expected) in APKS.items():
                info = archive.getinfo(name)
                if info.file_size != size:
                    raise ValueError(f"{name}: unexpected APK size")
                # Only extract known filenames, never arbitrary archive paths.
                apk = work / name
                with archive.open(info) as source, apk.open("xb") as target:
                    shutil.copyfileobj(source, target, 1024 * 1024)
                with apk.open("rb") as source:
                    if hashlib.file_digest(source, "sha256").hexdigest() != expected:
                        raise ValueError(f"{name}: APK SHA-256 mismatch")
                result = subprocess.run(
                    [apksigner, "verify", "--verbose", "--print-certs",
                     "--min-sdk-version", "32", str(apk)],
                    capture_output=True, text=True, check=True, timeout=180,
                    encoding="utf-8", errors="strict",
                )
                output = result.stdout
                signers = re.findall(
                    r"^Signer #([0-9]+) certificate SHA-256 digest:\s*([0-9a-fA-F]{64})\s*$",
                    output, re.MULTILINE,
                )
                if [(number, digest.lower()) for number, digest in signers] != [("1", CERTIFICATE)]:
                    raise ValueError(f"{name}: unexpected, missing or multiple signer certificates")
                if re.findall(r"^Number of signers:\s*([0-9]+)\s*$", output, re.MULTILINE) != ["1"]:
                    raise ValueError(f"{name}: unexpected signer count")
                if not re.search(
                    r"^Verified using v[23](?:\.1)? scheme .*: true\s*$",
                    output, re.MULTILINE,
                ):
                    raise ValueError(f"{name}: no verified modern APK signing scheme")
                print(f"PASS {name}: SHA-256 and apksigner certificate {CERTIFICATE}")
                print(output, end="" if output.endswith("\n") else "\n")
                apk.unlink()
    print("PASS: exact original XAPK and all three APK signers verified")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("xapk", type=Path)
    parser.add_argument("--apksigner", default="apksigner", help="Trusted Android SDK apksigner executable")
    args = parser.parse_args()
    executable = shutil.which(args.apksigner)
    if not executable:
        parser.exit(1, "REJECTED: Android SDK apksigner not found; no verification performed\n")
    try:
        verify(args.xapk, executable)
    except (OSError, ValueError, RuntimeError, zipfile.BadZipFile, subprocess.SubprocessError) as error:
        parser.exit(1, f"REJECTED: {error}\n")


if __name__ == "__main__":
    main()
