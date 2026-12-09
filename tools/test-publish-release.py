#!/usr/bin/env python3
"""Exercise the real publication script using local, non-network command doubles."""
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest

TOOLS = Path(__file__).resolve().parent

MOCK = r'''#!/usr/bin/env python3
import json, os, pathlib, sys
name = pathlib.Path(sys.argv[0]).name
args = sys.argv[1:]
case = os.environ['CASE']
asset = pathlib.Path(os.environ['ASSET'])
log = pathlib.Path(os.environ['LOG'])
with log.open('a') as f:
    f.write(name + ' ' + ' '.join(args[:2]) + '\n')
if name == 'git':
    if args[0] == 'show':
        if args[1].endswith('morphe-signing.pub'):
            print('changed' if case == 'key-changed' else 'test-public-key')
        else:
            print('{"version":"0.1.2"}' if case == 'metadata-newer' else '{"version":"0.1.0"}')
    elif args[0] == 'ls-remote':
        print(('other' if case == 'tag-moved' else 'commit') + '\t' + os.environ['GITHUB_REF'])
    elif args[0] == 'rev-parse':
        print('commit')
    elif args[0] == 'merge-base' and case == 'not-main':
        sys.exit(1)
elif name == 'gh':
    if args[0] == 'api':
        if case == 'list-failed': sys.exit(1)
        if 'gh release create' in log.read_text():
            print('v0.1.1')
            if case == 'concurrent-newer': print('v0.1.2')
            if case == 'concurrent-duplicate': print('v0.1.1')
        else:
            print('v0.1.1' if case == 'duplicate' else 'v0.1.2' if case == 'newer' else 'v0.1.0')
    elif args[:2] == ['release', 'create']:
        if case == 'upload-failed': sys.exit(1)
    elif args[:2] == ['release', 'download']:
        if case == 'draft-download-failed': sys.exit(1)
        dest = pathlib.Path(args[args.index('--dir') + 1]) / asset.name
        dest.write_bytes(b'bad' if case == 'draft-mismatch' else asset.read_bytes())
    elif args[:2] == ['release', 'edit']:
        if case == 'publish-failed': sys.exit(1)
    elif args[:2] == ['release', 'view']:
        if case == 'view-failed': sys.exit(1)
        print(json.dumps(dict(tagName=os.environ['TAG'], name='Albert Heijn Privacy Patches '+os.environ['TAG'],
          isDraft=case == 'still-draft', isPrerelease=False, publishedAt='2026-01-01T00:00:00Z',
          assets=[dict(name=asset.name, url=os.environ['DOWNLOAD_URL'], size=1 if case == 'wrong-size' else asset.stat().st_size)])))
elif name == 'curl':
    if case == 'public-download-failed': sys.exit(1)
    pathlib.Path(args[args.index('--output') + 1]).write_bytes(b'bad' if case == 'public-mismatch' else asset.read_bytes())
else:
    sys.exit(99)
'''


class Publication(unittest.TestCase):
    def test_publication_failures(self):
        cases = ('ok', 'key-changed', 'metadata-newer', 'tag-moved', 'not-main',
                 'list-failed', 'duplicate', 'newer', 'upload-failed',
                 'draft-download-failed', 'draft-mismatch', 'publish-failed',
                 'public-download-failed', 'public-mismatch', 'view-failed',
                 'still-draft', 'wrong-size', 'concurrent-newer', 'concurrent-duplicate')
        for case in cases:
            if os.environ.get("RELEASE_TEST_CASES") and case not in os.environ["RELEASE_TEST_CASES"].split(","):
                continue
            with self.subTest(case=case), tempfile.TemporaryDirectory() as tmp:
                root = Path(tmp)
                (root / 'tools').mkdir()
                for name in ('publish-release.sh', 'release-security.py'):
                    shutil.copyfile(TOOLS / name, root / 'tools' / name)
                bin_dir = root / 'bin'
                bin_dir.mkdir()
                for name in ('git', 'gh', 'curl'):
                    file = bin_dir / name
                    file.write_text(MOCK)
                    file.chmod(0o755)
                asset = root / 'patches-0.1.1.mpp'
                asset.write_bytes(b'test bundle')
                (root / 'morphe-signing.pub').write_text('test-public-key\n')
                # Existing metadata and an old receipt must never be reused or altered.
                metadata = root / 'patches-bundle.json'
                metadata.write_text('{"version":"0.1.0"}')
                catalogue = root / 'patches-list.json'
                catalogue.write_text('old catalogue')
                receipt = root / 'morphe-release.json'
                receipt.write_text('stale receipt')
                env = dict(os.environ, PATH=str(bin_dir) + os.pathsep + os.environ['PATH'],
                           CASE=case, LOG=str(root / 'log'), RUNNER_TEMP=tmp,
                           GITHUB_REPOSITORY='example/test', GITHUB_REF='refs/tags/v0.1.1',
                           TAG='v0.1.1', VERSION='0.1.1', ASSET=str(asset),
                           DOWNLOAD_URL='https://example.invalid/patches-0.1.1.mpp')
                result = subprocess.run(['bash', str(root / 'tools/publish-release.sh')], cwd=root, env=env, capture_output=True)
                self.assertEqual(result.returncode == 0, case == 'ok', result.stderr.decode())
                self.assertEqual(receipt.exists(), case == 'ok')
                self.assertEqual(metadata.read_text(), '{"version":"0.1.0"}')
                self.assertEqual(catalogue.read_text(), 'old catalogue')
                log = (root / 'log').read_text()
                if case in cases[1:8]:
                    self.assertNotIn('gh release create', log)
                if case in ('upload-failed', 'draft-download-failed', 'draft-mismatch', 'concurrent-newer', 'concurrent-duplicate'):
                    self.assertNotIn('gh release edit', log)
                if case == 'ok':
                    self.assertEqual(json.loads(receipt.read_text())['tagName'], 'v0.1.1')
                print('PASS:', case)


if __name__ == '__main__':
    unittest.main(verbosity=2)
