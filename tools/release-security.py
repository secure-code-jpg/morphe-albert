#!/usr/bin/env python3
"""Fail-closed release preflight; never print or persist private key material."""
import base64
import json
import os
from pathlib import Path
import re
import subprocess
import sys

VERSION = re.compile(r"(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)")
# RFC 8410 PKCS#8 Ed25519 seed and SubjectPublicKeyInfo prefixes.
PRIVATE_PREFIX = bytes.fromhex("302e020100300506032b657004220420")
PUBLIC_PREFIX = bytes.fromhex("302a300506032b6570032100")


def version(value):
    if not isinstance(value, str) or not VERSION.fullmatch(value):
        raise ValueError("Invalid stable release version")
    return tuple(map(int, value.split(".")))


def raw_key(value):
    try:
        raw = base64.b64decode(value.strip(), validate=True)
    except (ValueError, AttributeError):
        raise ValueError("Invalid canonical raw Ed25519 key") from None
    if len(raw) != 32 or base64.b64encode(raw).decode("ascii") != value.strip():
        raise ValueError("Invalid canonical raw Ed25519 key")
    return raw


def check_key(public_path):
    public = raw_key(Path(public_path).read_text())
    secret = os.environ.pop("MORPHE_SIGNING_KEY", "")
    if not secret.strip():
        raise ValueError("Missing MORPHE_SIGNING_KEY")
    private = raw_key(secret)
    # OpenSSL is preinstalled on ubuntu-latest. Secret only enters via stdin.
    # Official Morphe signing and bundle verification remain mandatory.
    result = subprocess.run(
        ["openssl", "pkey", "-inform", "DER", "-pubout", "-outform", "DER"],
        input=PRIVATE_PREFIX + private, stdout=subprocess.PIPE,
        stderr=subprocess.DEVNULL, check=True,
    )
    if result.stdout != PUBLIC_PREFIX + public:
        raise ValueError("Signing private key does not match reviewed public key")


def check_versions(candidate, previous, tags_path):
    wanted = version(candidate)
    if version(previous) >= wanted:
        raise ValueError("Source metadata already current or newer")
    # Every line originates from gh's paginated release listing, including drafts.
    for tag in Path(tags_path).read_text().splitlines():
        if tag.startswith("v") and VERSION.fullmatch(tag[1:]):
            if version(tag[1:]) >= wanted:
                raise ValueError("Duplicate or newer stable release exists")


def check_metadata(path, expected, url, key_path):
    obj = json.loads(Path(path).read_text())
    if not isinstance(obj, dict) or version(obj.get("version")) != version(expected):
        raise ValueError("Metadata version mismatch")
    if obj.get("download_url") != url or obj.get("signature_download_url") != "":
        raise ValueError("Metadata download URL mismatch")
    if raw_key(obj.get("public_key", "")) != raw_key(Path(key_path).read_text()):
        raise ValueError("Metadata public key mismatch")
    if not isinstance(obj.get("created_at"), str) or not obj["created_at"]:
        raise ValueError("Missing publication timestamp")


def main(args):
    if len(args) == 2 and args[0] == "key":
        check_key(args[1])
    elif len(args) == 4 and args[0] == "versions":
        check_versions(*args[1:])
    elif len(args) == 5 and args[0] == "metadata":
        check_metadata(*args[1:])
    else:
        raise ValueError("Invalid release-security invocation")
    print("Release security check passed.")


if __name__ == "__main__":
    try:
        main(sys.argv[1:])
    except (ValueError, OSError, TypeError, AttributeError, subprocess.CalledProcessError) as exc:
        # Do not include subprocess arguments, key text or JSON input in logs.
        sys.exit("Release security check failed: " + (str(exc) if type(exc) is ValueError and not isinstance(exc, json.JSONDecodeError) else "invalid input or failed command"))
