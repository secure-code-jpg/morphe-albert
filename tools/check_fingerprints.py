#!/usr/bin/env python3
"""Offline exact-target check for the version-locked AH XAPK; Python stdlib only."""
import argparse
import hashlib
import io
import re
import struct
import sys
import zipfile
from collections import Counter, defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / 'patches/src/main/kotlin/local/privacy/ah/PrivacyPatches.kt'
LOCK = Path(__file__).with_name('fingerprints-9.50.0.tsv')
SHA256 = '1f987bbd1bfe102b83fbadd2930543f073854a45a785aeb5e5c4036b91998264'
GROUPS = {'appsflyerTargets': 21, 'batchTargets': 6, 'embraceTargets': 32,
          'firebaseTargets': 1, 'mapsAttributionTargets': 1, 'ahAdsTargets': 1,
          'ahAnalyticsTargets': 1}
TARGET = re.compile(r'Target\("([^"\n]+)",\s*"([^"\n]+)",\s*"([^"\n]*)",\s*"([^"\n]+)",\s*(\d+),\s*(\d+),\s*(\d+),\s*(true|false)\)')
FACTORY = re.compile(r'classDefBy\("([^"\n]+)"\)\.methods\.filter\s*\{\s*method\s*->\s*method\.name\s*==\s*"([^"\n]+)"\s*&&\s*method\.parameterTypes\.isEmpty\(\)\s*&&\s*method\.returnType\s*==\s*"([^"\n]+)"\s*&&\s*method\.accessFlags\s*==\s*(\d+)\s*&&\s*method\.implementation\?\.let\s*\{\s*impl\s*->\s*impl\.registerCount\s*==\s*(\d+)\s*&&\s*impl\.instructions\.sumOf\s*\{\s*it\.codeUnits\s*\}\s*==\s*(\d+)\s*\}\s*==\s*true\s*\}')


def source_targets(source):
    targets = {}
    groups = re.findall(r'private val (\w+Targets)\s*=\s*listOf\((.*?)\n\)', source, re.S)
    if Counter(name for name, _ in groups) != Counter(GROUPS.keys()):
        raise ValueError('target group inventory changed')
    for group, body in groups:
        matches = list(TARGET.finditer(body))
        if len(matches) != GROUPS[group] or TARGET.sub('', body).strip(' ,\n\t'):
            raise ValueError(f'unrecognized or changed target list: {group}')
        for m in matches:
            owner, name, params, returns, flags, regs, units, early = m.groups()
            key = tuple(s.replace(r'\$', '$') for s in (owner, name, params, returns))
            if key in targets or (early == 'true' and returns != 'Z'):
                raise ValueError(f'duplicate or invalid target: {key}')
            targets[key] = (int(flags), int(regs), int(units))
    # Both workers contain the same inline fingerprint; neither may disappear silently.
    factories = FACTORY.findall(source)
    if len(factories) != 2 or factories[0] != factories[1]:
        raise ValueError('shared worker factory inventory changed')
    owner, name, returns, flags, regs, units = factories[0]
    key = (owner, name, '', returns)
    if key in targets:
        raise ValueError('duplicate factory target')
    targets[key] = (int(flags), int(regs), int(units))
    if len(TARGET.findall(source)) != sum(GROUPS.values()):
        raise ValueError('target outside recognized groups')
    if Counter(re.findall(r'\bresolveTargets\((\w+Targets)\)', source)) != Counter(GROUPS.keys()):
        raise ValueError('target resolver call inventory changed')
    if len(re.findall(r'\.methods\s*\.filter\b', source)) != 3:
        raise ValueError('method filter inventory changed')
    return targets


def load_lock(path):
    """Read the reviewed signature, structural metadata and decoded count baseline."""
    rows = {}
    for line in path.read_text(encoding='utf-8').splitlines():
        if line.startswith('#') or not line:
            continue
        owner, name, params, ret, flags, regs, units, count, location = line.split('\t')
        key = (owner, name, params, ret)
        if key in rows:
            raise ValueError(f'duplicate lock entry: {key}')
        rows[key] = (int(flags), int(regs), int(units), int(count), location)
    if len(rows) != sum(GROUPS.values()) + 1:
        raise ValueError('lock inventory changed')
    return rows


def verify_source(targets, lock):
    expected = {key: row[:3] for key, row in lock.items()}
    if targets != expected:
        changed = sorted(key for key in targets.keys() | expected.keys()
                         if targets.get(key) != expected.get(key))
        raise ValueError(f'source fingerprint differs from baseline: {changed}')


def instruction_count(code):
    """Count decoded DEX instruction records, including switch/array payloads."""
    widths = [0] * 256
    for lo, hi, width in [(0, 1, 1), (2, 2, 2), (3, 3, 3), (4, 4, 1),
                          (5, 5, 2), (6, 6, 3), (7, 7, 1), (8, 8, 2), (9, 9, 3),
                          (10, 18, 1), (19, 19, 2), (20, 20, 3), (21, 22, 2),
                          (23, 23, 3), (24, 24, 5), (25, 26, 2), (27, 27, 3),
                          (28, 28, 2), (29, 30, 1), (31, 32, 2), (33, 33, 1),
                          (34, 35, 2), (36, 38, 3), (39, 40, 1), (41, 41, 2),
                          (42, 44, 3), (45, 61, 2), (68, 109, 2), (110, 114, 3),
                          (116, 120, 3), (123, 143, 1), (144, 175, 2),
                          (176, 207, 1), (208, 226, 2), (250, 251, 4),
                          (252, 253, 3), (254, 255, 2)]:
        widths[lo:hi + 1] = [width] * (hi - lo + 1)
    i = count = 0
    while i < len(code):
        word = code[i]
        if word == 0x100:
            width = 4 + 2 * code[i + 1]
        elif word == 0x200:
            width = 2 + 4 * code[i + 1]
        elif word == 0x300:
            width = 4 + (code[i + 1] * (code[i + 2] | code[i + 3] << 16) + 1) // 2
        else:
            width = widths[word & 255]
            if word & 255 == 0 and word != 0:
                raise ValueError('unknown DEX payload')
        if not width or i + width > len(code):
            raise ValueError('unknown/truncated DEX instruction')
        i += width
        count += 1
    return count


def dex_methods(data, owners):
    """Yield owner definitions and method metadata from ordinary little-endian DEX."""
    def u32(off):
        return struct.unpack_from('<I', data, off)[0]

    def leb(off):
        value = 0
        for shift in range(0, 35, 7):
            byte = data[off]; off += 1
            value |= (byte & 127) << shift
            if byte < 128:
                return value, off
        raise ValueError('invalid ULEB128')

    if data[:4] != b'dex\n' or data[4:7] not in (b'035', b'037', b'038', b'039', b'040') or u32(32) != len(data) or u32(40) != 0x12345678:
        raise ValueError('unsupported or invalid DEX header')
    ns, so, nt, to, np, po, _, _, nm, mo, nc, co = struct.unpack_from('<12I', data, 56)

    def string(index):
        if index >= ns:
            raise ValueError('invalid string index')
        _, off = leb(u32(so + 4 * index))
        end = data.index(0, off)
        return data[off:end].decode('utf-8', errors='surrogatepass')

    def typ(index):
        if index >= nt:
            raise ValueError('invalid type index')
        return string(u32(to + 4 * index))

    for ci in range(nc):
        off = co + 32 * ci
        owner = typ(u32(off))
        if owner not in owners:
            continue
        class_data = u32(off + 24)
        methods = []
        if class_data:
            pos = class_data
            sizes = []
            for _ in range(4):
                n, pos = leb(pos); sizes.append(n)
            for _ in range(sizes[0] + sizes[1]):
                _, pos = leb(pos); _, pos = leb(pos)
            for n in sizes[2:]:
                idx = 0
                for _ in range(n):
                    delta, pos = leb(pos); idx += delta
                    flags, pos = leb(pos); code_off, pos = leb(pos)
                    if idx >= nm:
                        raise ValueError('invalid method index')
                    cls, proto, name = struct.unpack_from('<HHI', data, mo + 8 * idx)
                    if typ(cls) != owner or proto >= np:
                        raise ValueError('invalid method owner/prototype')
                    _, ret, params_off = struct.unpack_from('<III', data, po + 12 * proto)
                    params = ''.join(typ(struct.unpack_from('<H', data, params_off + 4 + 2 * j)[0]) for j in range(u32(params_off))) if params_off else ''
                    key = (owner, string(name), params, typ(ret))
                    regs = units = None
                    if code_off:
                        regs = struct.unpack_from('<H', data, code_off)[0]
                        units = u32(code_off + 12)
                    methods.append((key, flags, regs, units, code_off))
        yield owner, methods


def scan_xapk(path, targets):
    with path.open('rb') as stream:
        digest = hashlib.file_digest(stream, 'sha256').hexdigest()
    if digest != SHA256:
        raise ValueError('XAPK SHA-256 mismatch; only the supplied original is supported')
    owners = {key[0] for key in targets}
    classes = defaultdict(list)
    found = defaultdict(list)
    with zipfile.ZipFile(path) as outer:
        apks = [n for n in outer.namelist() if n.endswith('.apk')]
        if sorted(apks) != sorted(['com.icemobile.albertheijn.apk', 'config.arm64_v8a.apk', 'config.mdpi.apk']):
            raise ValueError('unexpected APK split inventory')
        for apk in apks:
            with zipfile.ZipFile(io.BytesIO(outer.read(apk))) as inner:
                dexes = [n for n in inner.namelist() if re.fullmatch(r'classes(?:[2-9]|[1-9][0-9]+)?\.dex', n)]
                if len(dexes) != len(set(dexes)):
                    raise ValueError('duplicate DEX archive entry')
                for dex in dexes:
                    data = inner.read(dex)
                    location = apk + ':' + dex
                    for owner, methods in dex_methods(data, owners):
                        classes[owner].append(location)
                        for key, flags, regs, units, off in methods:
                            if key in targets:
                                count = instruction_count(struct.unpack_from(f'<{units}H', data, off + 16)) if off else None
                                found[key].append((flags, regs, units, count, location))
    return classes, found


def evaluate(targets, classes, found, lock=None):
    results = []
    for key, expected in targets.items():
        candidates = found.get(key, [])
        definitions = classes.get(key[0], [])
        if len(definitions) > 1 or len(candidates) > 1:
            status = 'AMBIGUOUS'
        elif not candidates:
            status = 'MISSING'
        elif candidates[0][:3] != expected:
            status = 'MISMATCH'
        elif lock is not None and candidates[0] != lock[key]:
            status = 'MISMATCH'
        else:
            status = 'PASS'
        results.append((key, status, expected, candidates))
    return results


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('xapk', nargs='?', type=Path)
    parser.add_argument('--source-only', action='store_true', help='check source against recorded baseline; no XAPK read')
    parser.add_argument('--source', type=Path, default=SOURCE)
    args = parser.parse_args()
    if args.source_only == (args.xapk is not None):
        parser.error('provide either an XAPK or --source-only')
    try:
        targets = source_targets(args.source.read_text(encoding='utf-8'))
        lock = load_lock(LOCK)
        verify_source(targets, lock)
        if args.source_only:
            print(f'SOURCE ONLY: {len(targets)} fingerprints match the recorded baseline; XAPK NOT RUN')
            return 0
        results = evaluate(targets, *scan_xapk(args.xapk, targets), lock=lock)
        for (owner, name, params, returns), status, expected, candidates in results:
            print(f'{status} {owner}->{name}({params}){returns} expected={expected} actual={candidates}')
        print(dict(Counter(row[1] for row in results)))
        return 0 if all(row[1] == 'PASS' for row in results) else 1
    except (OSError, ValueError, IndexError, struct.error, zipfile.BadZipFile) as exc:
        print(f'ERROR: {exc}', file=sys.stderr)
        return 2


if __name__ == '__main__':
    sys.exit(main())
