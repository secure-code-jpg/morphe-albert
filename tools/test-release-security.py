#!/usr/bin/env python3
"""Offline tests: real ephemeral Ed25519 keys, release ordering, Git CAS behavior."""
import base64
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

GUARD = Path(__file__).with_name("release-security.py").resolve()


def run(*args, cwd=None, **kwargs):
    return subprocess.run(args, cwd=cwd, stdout=subprocess.PIPE,
                          stderr=subprocess.PIPE, **kwargs)


class ReleaseSecurity(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        self.env = dict(os.environ)
        self.env.pop("MORPHE_SIGNING_KEY", None)

    def guard(self, *args, ok=True, secret=None):
        env = self.env.copy()
        if secret is not None:
            env["MORPHE_SIGNING_KEY"] = secret
        result = run(sys.executable, str(GUARD), *map(str, args), env=env)
        self.assertEqual(result.returncode == 0, ok, result.stderr.decode())
        if secret:
            self.assertNotIn(secret.encode(), result.stdout + result.stderr)

    def keypair(self):
        private = run("openssl", "genpkey", "-algorithm", "ED25519", "-outform", "DER", check=True).stdout
        public = run("openssl", "pkey", "-inform", "DER", "-pubout", "-outform", "DER", input=private, check=True).stdout
        return base64.b64encode(private[-32:]).decode(), base64.b64encode(public[-32:]).decode()

    def test_keys(self):
        private, public = self.keypair()
        wrong, _ = self.keypair()
        path = self.root / "key.pub"
        path.write_text(public + "\n")
        self.guard("key", path, secret=private)
        for secret in (None, "   ", "not-base64", base64.b64encode(b"x" * 31).decode(), wrong):
            self.guard("key", path, secret=secret, ok=False)
        path.write_text("bad public key")
        self.guard("key", path, secret=private, ok=False)
        path.unlink()
        self.guard("key", path, secret=private, ok=False)

    def test_release_order(self):
        path = self.root / "tags"
        for tags, previous, ok in (
            ("v0.1.0\n", "0.1.0", True),
            ("v0.1.1\n", "0.1.0", False),  # duplicate, draft or published
            ("v0.1.10\n", "0.1.0", False), # numeric ordering
            ("v0.1.0\n", "0.1.1", False),
            ("", "0.2.0", False),
            ("", "invalid", False),
            ("v0.1.2-rc.1\n", "0.1.0", True),
        ):
            path.write_text(tags)
            self.guard("versions", "0.1.1", previous, path, ok=ok)
        path.unlink()
        self.guard("versions", "0.1.1", "0.1.0", path, ok=False)

    def test_metadata(self):
        _, public = self.keypair()
        _, wrong = self.keypair()
        key = self.root / "key.pub"
        key.write_text(public)
        path = self.root / "metadata.json"
        url = "https://example.invalid/patches-0.1.1.mpp"
        good = dict(version="0.1.1", download_url=url, signature_download_url="", public_key=public, created_at="2026-01-01T00:00:00")
        path.write_text(json.dumps(good))
        self.guard("metadata", path, "0.1.1", url, key)
        for field, value in (("version", "0.1.0"), ("download_url", "wrong"), ("public_key", wrong), ("signature_download_url", "wrong"), ("created_at", "")):
            path.write_text(json.dumps({**good, field: value}))
            self.guard("metadata", path, "0.1.1", url, key, ok=False)
        path.write_text(json.dumps(good) * 2)
        self.guard("metadata", path, "0.1.1", url, key, ok=False)

    def test_concurrent_metadata_push(self):
        remote = self.root / "remote.git"
        run("git", "init", "--bare", "--initial-branch=main", str(remote), check=True)
        def git(cwd, *args, check=True):
            return run("git", "-C", str(cwd), *args, check=check)
        a, b = self.root / "a", self.root / "b"
        run("git", "clone", str(remote), str(a), check=True)
        def commit(repo, value):
            for name in ("patches-list.json", "patches-bundle.json"):
                (repo / name).write_text(value)
            git(repo, "add", "patches-list.json", "patches-bundle.json")
            git(repo, "-c", "user.name=Test", "-c", "user.email=test@example.invalid", "commit", "-m", value)
        commit(a, "old")
        git(a, "push", "origin", "HEAD:refs/heads/main")
        run("git", "clone", str(remote), str(b), check=True)
        commit(a, "newer")
        commit(b, "stale")
        git(a, "push", "origin", "HEAD:refs/heads/main")
        rejected = git(b, "push", "origin", "HEAD:refs/heads/main", check=False)
        self.assertNotEqual(rejected.returncode, 0)
        for name in ("patches-list.json", "patches-bundle.json"):
            self.assertEqual(git(remote, "show", "main:" + name).stdout, b"newer")


if __name__ == "__main__":
    unittest.main(verbosity=2)
