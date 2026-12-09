import struct
import tempfile
import unittest
from pathlib import Path

import check_fingerprints as check

KEY = ('LExample;', 'm', '', 'V')
EXPECTED = (9, 1, 1)
LOC = 'base.apk:classes.dex'
CANDIDATE = (*EXPECTED, 1, LOC)


def sample_dex():
    """Minimal synthetic little-endian DEX tables, not an installable application."""
    data = bytearray(320)
    data[:8] = b'dex\n035\0'
    def put(fmt, off, *values):
        struct.pack_into('<' + fmt, data, off, *values)
    put('III', 32, len(data), 112, 0x12345678)
    put('12I', 56, 4, 112, 3, 128, 2, 140, 0, 0, 2, 164, 1, 180)
    pos = 212
    for idx, value in enumerate((b'LExample;', b'V', b'I', b'm')):
        put('I', 112 + idx * 4, pos)
        encoded = bytes([len(value)]) + value + b'\0'
        data[pos:pos + len(encoded)] = encoded
        pos += len(encoded)
    put('3I', 128, 0, 1, 2)
    put('6I', 140, 1, 1, 0, 1, 1, 240)
    put('HHIHHI', 164, 0, 0, 3, 0, 1, 3)
    put('I', 180, 0)
    put('I', 204, 248)
    put('IH', 240, 1, 2)
    # Four class-data counts, followed by two method records with independent deltas.
    data[248:260] = bytes([0, 0, 1, 1, 0, 9, 0x90, 2, 1, 1, 0xac, 2])
    put('HHHHIIH', 272, 1, 0, 0, 0, 0, 1, 0x0e)
    put('HHHHIIHH', 300, 2, 2, 0, 0, 0, 2, 0x12, 0x0e)
    return bytes(data)


class RegressionTests(unittest.TestCase):
    def status(self, candidates, definitions=(LOC,), lock=None):
        return check.evaluate({KEY: EXPECTED}, {KEY[0]: definitions},
                              {KEY: candidates}, lock)[0][1]

    def test_unique_exact_match(self):
        self.assertEqual(self.status([CANDIDATE]), 'PASS')

    def test_missing_and_wrong_signature(self):
        wrong = ('LExample;', 'm', 'I', 'V')
        result = check.evaluate({KEY: EXPECTED}, {KEY[0]: [LOC]}, {wrong: [CANDIDATE]})
        self.assertEqual(result[0][1], 'MISSING')
        self.assertEqual(self.status([]), 'MISSING')

    def test_ambiguous_methods(self):
        self.assertEqual(self.status([CANDIDATE, CANDIDATE]), 'AMBIGUOUS')

    def test_duplicate_class_across_dex(self):
        self.assertEqual(self.status([CANDIDATE], (LOC, 'base.apk:classes2.dex')), 'AMBIGUOUS')

    def test_flags_registers_code_units_and_no_implementation(self):
        for candidate in [(1, 1, 1, 1, LOC), (9, 2, 1, 1, LOC), (9, 1, 2, 1, LOC),
                          (9, None, None, None, LOC)]:
            with self.subTest(candidate=candidate):
                self.assertEqual(self.status([candidate]), 'MISMATCH')

    def test_decoded_count_and_dex_location_drift(self):
        for candidate in [(*EXPECTED, 2, LOC), (*EXPECTED, 1, 'other.dex')]:
            self.assertEqual(self.status([candidate], lock={KEY: CANDIDATE}), 'MISMATCH')

    def test_dex_signatures_and_overloads(self):
        [(owner, methods)] = list(check.dex_methods(sample_dex(), {KEY[0]}))
        self.assertEqual(owner, KEY[0])
        self.assertEqual(methods, [(KEY, 9, 1, 1, 272),
                                  (('LExample;', 'm', 'I', 'V'), 1, 2, 2, 300)])

    def test_invalid_dex_header(self):
        with self.assertRaises(ValueError):
            list(check.dex_methods(b'not dex', {KEY[0]}))

    def test_instruction_width_and_payloads(self):
        self.assertEqual(check.instruction_count([0x12, 0x1a, 0, 0x71, 0, 0, 0x0e]), 4)
        self.assertEqual(check.instruction_count([0x100, 1, 0, 0, 0, 0,
                                                  0x200, 1, 0, 0, 0, 0,
                                                  0x300, 1, 3, 0, 0, 0]), 3)
        with self.assertRaises(ValueError):
            check.instruction_count([0x71, 0])
        with self.assertRaises(ValueError):
            check.instruction_count([0x73])

    def test_wrong_xapk_rejected_before_parsing(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / 'bad.xapk'
            path.write_bytes(b'not the original')
            with self.assertRaisesRegex(ValueError, 'SHA-256 mismatch'):
                check.scan_xapk(path, {KEY: EXPECTED})

    def test_source_drift(self):
        check.verify_source({KEY: EXPECTED}, {KEY: CANDIDATE})
        with self.assertRaisesRegex(ValueError, 'source fingerprint differs'):
            check.verify_source({KEY: (9, 2, 1)}, {KEY: CANDIDATE})
        with self.assertRaisesRegex(ValueError, 'source fingerprint differs'):
            check.verify_source({}, {KEY: CANDIDATE})

    def test_source_inventory_and_factory_regression(self):
        # Synthetic source-shaped fixture built from the reviewed lock. The real Kotlin
        # file is independently checked by --source-only in CI.
        lock = check.load_lock(check.LOCK)
        rows = list(lock.items())
        index = 0
        lines = []
        for group, count in check.GROUPS.items():
            lines.append(f'private val {group} = listOf(')
            for (owner, name, params, ret), (flags, regs, units, _, _) in rows[index:index+count]:
                owner, params = owner.replace('$', r'\$'), params.replace('$', r'\$')
                lines.append(f'    Target("{owner}", "{name}", "{params}", "{ret}", {flags}, {regs}, {units}, false),')
            index += count
            lines.extend((')', f'resolveTargets({group})'))
        lines.append('mutableClassDefBy(target.owner).methods.filter { it.matches(target) }')
        factory = '''classDefBy("Lj3i;").methods.filter { method ->
            method.name == "a" && method.parameterTypes.isEmpty() &&
                method.returnType == "Li3i;" && method.accessFlags == 9 &&
                method.implementation?.let { impl ->
                    impl.registerCount == 2 && impl.instructions.sumOf { it.codeUnits } == 8
                } == true
        }'''
        source = '\n'.join(lines + [factory, factory])
        check.verify_source(check.source_targets(source), lock)
        with self.assertRaisesRegex(ValueError, 'factory inventory'):
            check.source_targets(source.replace('impl.registerCount == 2', 'impl.registerCount == 3', 1))
        with self.assertRaisesRegex(ValueError, 'resolver call inventory'):
            check.source_targets(source.replace('resolveTargets(batchTargets)', 'resolveTargets(otherTargets)'))
        with self.assertRaisesRegex(ValueError, 'target group inventory'):
            check.source_targets(source.replace('private val batchTargets', 'private val changedTargets'))


if __name__ == '__main__':
    unittest.main()
