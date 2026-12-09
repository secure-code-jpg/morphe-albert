# Original APK certificate validation — Albert Heijn 9.50.0

**Status: draft; official apksigner execution and Manager rejection tests remain required before merge/release.** The supplied private XAPK was examined locally; no APK or XAPK is committed.

## Evidence

Target: com.icemobile.albertheijn 9.50.0 (1808940890), original APKPure base + ARM64 + mdpi XAPK. XAPK SHA-256: 1f987bbd1bfe102b83fbadd2930543f073854a45a785aeb5e5c4036b91998264.

All three APKs contain a single matching signer in both v2 and v3 signing blocks:
- Subject: O=IceMobile, L=Amsterdam.
- Certificate SHA-256: 8635e5cd6e4e61bf18446d3ca78e25c115b35ad9916c2b6f87e8a8be7a82891c
- Certificate SHA-1: a1a4145da9a16941d74c8438bab6ef006124aa19

Local independent inspection verified the RSA PKCS#1 v1.5 SHA-256 signatures over each scheme's signed data, matched the DER public key to the certificate, and recomputed the APK chunked SHA-256 signed-content digests for both v2 and v3. All six checks passed; changing one byte in the mdpi APK failed the content-digest comparison. This is a targeted cryptographic check of these files, not the complete Android verifier. [APKMirror's 9.50.0 entry](https://www.apkmirror.com/apk/albert-heijn/albert-heijn-supermarkt/albert-heijn-supermarkt-9-50-0-release/albert-heijn-supermarkt-9-50-0-3-android-apk-download/) reports the same signing certificate fingerprint and subject. This is third-party corroboration, not direct publisher/Play Console attestation. Confirm against a trusted Play-distributed APK or publisher-provided fingerprint before treating the pin as authoritative.

| APK | SHA-256 of entire APK | Independent v2/v3 check | apksigner |
| --- | --- | --- | --- |
| com.icemobile.albertheijn.apk | 813f5adec2c82b12296538b66c3674a4c2f5787abda6642c9a2bf0e9d6133587 | PASS | NOT RUN |
| config.arm64_v8a.apk | 74ad1b797d1af75739387a3888c8af8f586d63839c887a0bc4dd87a0082324c6 | PASS | NOT RUN |
| config.mdpi.apk | bb1cfd9eb39fd384f12bd963e9bb30e4d08b365409730cc7cadea77d918e9181 | PASS | NOT RUN |

Android SDK apksigner was unavailable and downloading the SDK was blocked by the environment. No apksigner output is claimed.

## Preflight (required before patching)

Use Python 3.11+ and a trusted installed [Android SDK apksigner](https://developer.android.com/tools/apksigner). Run locally on the exact original private file:

    python3 tools/verify-original-xapk.py /path/to/original.xapk --apksigner /path/to/android-sdk/build-tools/36.0.0/apksigner

The verifier requires the exact reviewed XAPK hash, exact three APK members, expected sizes and hashes, and successful apksigner verification for every member at supported API 32+. Each must report exactly one matching SHA-256 signer and a verified modern signature scheme. Missing tools, malformed archives, modified/re-signed input, changed archive packaging, missing/extra splits and mismatched signers fail closed. The exact XAPK hash is intentionally restrictive to the documented input, not a claim that all other legitimately signed Albert Heijn distributions are malicious. Do not reuse this allowlist for a different version or split layout. Keep the verified file unchanged between verification and patching.

## Morphe compatibility and enforcement boundaries

The ten original privacy patches and the four newly added ad/UI patches use three Compatibility declarations; this draft pins the same candidate fingerprint in all three via signatures = setOf(...), supported by [Morphe Patcher v2.8.2 Compatibility.kt](https://github.com/MorpheApp/morphe-patcher/blob/v2.8.2/src/main/kotlin/app/morphe/patcher/patch/Compatibility.kt). Existing package/version/code/XAPK and experimental restrictions remain. The generator serializes signatures; validate the generated catalogue after building. Published metadata remains unchanged until a successful reviewed release.

Morphe compatibility metadata is not a substitute for cryptographic validation of every split. [Manager documentation](https://github.com/MorpheApp/morphe-manager/blob/main/docs/patching-simple-mode.md) describes warning on certificate mismatch. The patch bundle cannot guarantee strict rejection in every client or invocation solely through this metadata. The independent preflight rejects invalid inputs when used; it is not automatically invoked by Manager. Do not bypass its checks or dismiss certificate warnings. A hard automatic rejection in Manager itself requires testing the exact client version and, if necessary, upstream changes before split merging.

## Merge/release gates

- Run the preflight with real Android apksigner against the original; retain sanitized tool version, per-split signer and verification output.
- Confirm certificate against trusted publisher/Play-distributed evidence.
- Negative tests: changed original bytes, missing/extra split, unsigned or differently signed test input, missing verifier, and valid original. Exercise the actual verifier and Manager path; confirm rejection rather than warning/override.
- Verify source compression, build and generate catalogue; check every generated entry (currently fourteen) contains exactly the pinned fingerprint, with no compatibility expansion.
- Run the existing runtime validation matrix. No production-ready claim, no release or signing-key change is authorized by this draft.
