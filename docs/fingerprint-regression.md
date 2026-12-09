# Patch fingerprint regression — Albert Heijn 9.50.0

## Static validation result

Input: supplied original APKPure 9.50.0 XAPK, SHA-256 `1f987bbd1bfe102b83fbadd2930543f073854a45a785aeb5e5c4036b91998264`. Baseline source: canonical `PrivacyPatches.kt` on main at `33727c6a183ca303fa373ad207531bd9347bf75f7a7b092c05636943c4333a9a`. All three APKs were inspected for root DEX entries; the base contains classes.dex through classes5.dex, and the ARM64/mdpi splits contain no DEX.

| Fingerprint group | Unique targets | Static PASS | Missing | Ambiguous | Mismatch |
| --- | ---: | ---: | ---: | ---: | ---: |
| AppsFlyer | 21 | 21 | 0 | 0 | 0 |
| Batch | 6 | 6 | 0 | 0 | 0 |
| Embrace | 32 | 32 | 0 | 0 | 0 |
| Firebase Analytics | 1 | 1 | 0 | 0 | 0 |
| Maps attribution | 1 | 1 | 0 | 0 | 0 |
| AH ad worker | 1 | 1 | 0 | 0 | 0 |
| AH analytics worker | 1 | 1 | 0 | 0 | 0 |
| Shared WorkManager success factory | 1 | 1 | 0 | 0 | 0 |
| Total | 64 | 64 | 0 | 0 | 0 |

The two workers independently declare the same factory fingerprint, so there are 65 fingerprint declarations/checks but 64 distinct methods. The manifest-only patches have no method fingerprints. The [baseline TSV](../tools/fingerprints-9.50.0.tsv) records exact owner, method name, parameter and return descriptors, decimal access flags, register count, 16-bit code units, decoded instruction-record count (including payload records) and APK/DEX location. The code-unit sum, not the number of instructions, is the Kotlin match criterion. The extra decoded count and location are regression observations. Each target matched one definition and one exact method; all structural values matched. No APK bytecode or account data is committed.

## Reproduce

Use Python 3.11+ (standard library only) from the repository root:

```sh
python3 tools/check_fingerprints.py --source-only
python3 -m unittest discover -s tools -p 'test_check_fingerprints.py' -v
python3 tools/check_fingerprints.py '/absolute/path/to/original-9.50.0.xapk'
```

The last command requires the exact pinned archive supplied for this audit. It fails closed on a digest mismatch, absent signatures, duplicate owners/methods, changed access flags/registers/code units, decoded counts or DEX locations. Exit 0 = all requested checks pass; 1 = fingerprint mismatch/missing/ambiguous; 2 = input or source/baseline error. Do not upload the proprietary XAPK to CI or commit it. A digest pins bytes, not publisher authenticity.

CI runs source-only comparison and 12 synthetic regression tests. Source-only mode explicitly reports XAPK NOT RUN; it does not re-read the app or prove patch application. The independent local checker was executed against the supplied archive using the extracted source target inventory and a source-shaped fixture; all 64 passed, and all 12 synthetic tests passed. The checked-in lock was also compared byte-for-byte with that local result. The full canonical source is checked in CI.

## Scope and maintenance

The checker is intentionally version-locked and uses a restricted source inventory parser and ordinary little-endian DEX tables, not a general Kotlin compiler or Android bytecode verifier. It validates the current seven target lists and both inline factory checks, plus resolver and method-filter inventory. Review and extend it if fingerprint syntax or mechanisms change; never simply regenerate the lock to silence CI. For any new supported XAPK, independently validate provenance, compare all expected and actual metadata, review new/changed signatures and add relevant negative tests. Re-run the actual XAPK check locally and review the baseline diff before accepting changes.

Static validation is not proof of Morphe patch application, rewritten DEX verification, installability, application behavior, or privacy effectiveness. No patch application, device runtime tests, signature authenticity check or live network tests were performed here. All patches remain experimental; follow [runtime validation](runtime-validation.md) on a spare device.
