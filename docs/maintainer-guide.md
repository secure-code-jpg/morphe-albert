# Maintainer guide

This guide describes the repository as inspected on main at cfb5416ecbe6331bcc869d63160b2dcf5099f37c0eac5b04a47c69fac8473075, with the project naming and documentation cleanup in this PR. It is an independent, unofficial Morphe patch project, not an Albert Heijn client or SDK distribution.

**Status:** experimental. The existing v0.1.0 release and source metadata predate mandatory signed releases. [Runtime validation](runtime-validation.md) starts with NOT RUN records; no production-readiness, tracker-free or Google-free claim is justified. The [privacy coverage audit](tracking-coverage.md) records static findings against its pinned source baseline and original archive; do not treat those findings as runtime proof. Follow the version-specific source and current workflows if they differ from older documentation.

## 1. Repository architecture

| Path | Responsibility |
| --- | --- |
| [settings.gradle.kts](../settings.gradle.kts) | Root name morphe-albert; Morphe settings plugin 2.1.2, dependency repositories, extension ProGuard configuration. |
| [build.gradle.kts](../build.gradle.kts) | Root build marker; no patch implementation. |
| [gradle.properties](../gradle.properties) | Authoritative build/release semantic version (currently 0.1.0) and Gradle settings. |
| [gradle/libs.versions.toml](../gradle/libs.versions.toml) | Dependency version catalogue; Morphe Patcher 2.8.2 is a declared reference, while the Gradle plugin supplies the dependency. |
| gradlew, gradlew.bat, gradle/wrapper/ | Pinned Gradle wrapper; use it instead of an unrelated system Gradle. |
| [patches/build.gradle.kts](../patches/build.gradle.kts) | Patch bundle project (:patches), project metadata, catalogue generation and Android API checks. |
| [PrivacyPatches.kt][K] | Canonical readable Kotlin source for all ten version-locked patches. |
| [PrivacyPatches.kt.gz][G] | Generated compatibility copy of the Kotlin source; never edit independently. |
| [PatchListGenerator.kt][L] | Loads patch declarations from the JVM JAR and writes the root patches-list.json. |
| extensions/proguard-rules.pro | Extension shrinker configuration referenced by the settings plugin. |
| tools/ | Source compression, verification and legacy expansion entry point; catalogue/bundle validator and its negative-test fixtures. |
| [patches-list.json](../patches-list.json) | Generated catalogue of the published patch names, options, defaults, package compatibility and bundle version. |
| [patches-bundle.json](../patches-bundle.json) | Published source discovery metadata, including release version, asset URL and signing metadata when available. |
| [.github/workflows/build.yml][B] | PR/main build check and artifact upload. |
| [.github/workflows/release.yml][R] | Tag-triggered signing, release verification and source metadata publication. |
| [SIGNING.md][S] | Signing setup, key rotation and recovery procedures. |
| [runtime-validation.md](runtime-validation.md) | Reproducible source integration, functional, per-patch and network test matrix. |

The target application is external to this repository. Keep original and patched APK/XAPK archives, disassembly, test traffic, credentials and keys in authorized local storage outside the checkout. The ignore rules exclude common APK formats, MPP artifacts and private signing key files, but do not rely on ignore rules alone. Never force-add proprietary packages or private material.

## 2. How the Gradle project works

The settings plugin app.morphe.patches supplies the Morphe project structure and buildAndroid task. The patch project group is local.privacy.ah and its about block identifies the Albert Heijn project, maintainer, repository, issue tracker and AGPL-3.0 license. Changing the root project name does not rename :patches or its expected patches-VERSION.mpp artifact. Do not confuse a patch bundle with an installable application APK.

Kotlin patch declarations use Morphe's patch DSL, shared compatibility and resource/bytecode operations. The JVM JAR is built first for catalogue introspection; buildAndroid produces the Android-compatible MPP. The existing build invokes D8 classfile desugaring and AnimalSniffer to verify Android API availability across the patch archive, including bundled code. checkAndroidApi is a dependency of both check and buildAndroid. The API 26 signature used in that build check is **not** the supported Albert Heijn minimum SDK, which is 32.

generatePatchesList depends on build, runs util.PatchListGeneratorKt on the JVM JAR and reads its manifest Version. Gson is compile-only for the patch project and available separately to the generator; it is not intended to be bundled for that purpose. The generator reads patch declarations, sorts by name and emits compatibility/default/option data into the root catalogue. The publish task also depends on the generator. Do not hand-edit the catalogue to advertise an unbuilt or unpublished version.

## 3. Canonical Kotlin and source compression

Edit only patches/src/main/kotlin/local/privacy/ah/PrivacyPatches.kt for future approved patch changes. The adjacent .kt.gz is derived from it, not a second source of truth. After each change:

    sh tools/compress-source.sh
    sh tools/verify-source.sh
    git diff -- patches/src/main/kotlin/local/privacy/ah/PrivacyPatches.kt
    git status --short

Commit the canonical source and regenerated gzip together. The compressor uses GNU gzip -n -9, writes via a temporary file and replaces the generated copy; -n omits timestamp and filename. The verifier decompresses into a temporary file and compares bytes without modifying the Kotlin. Git attributes enforce LF for Kotlin and treat gzip as binary. The legacy sh tools/expand-source.sh command now invokes the verifier and never overwrites Kotlin. Missing/mismatched copies are errors; regenerate from the reviewed canonical file, never reconstruct over an edited canonical file.

**Current CI behaviour:** the build workflow now runs the non-destructive source verifier before compilation. The release workflow still directly decompresses gzip over the Kotlin in its clean checkout, so require a successful source consistency check on the exact reviewed tag commit before publication. Release workflow changes are outside this cleanup.

## 4. Build locally

Use a trusted clone, Java 21, Git, GNU gzip, Bash, jq, Python 3, a POSIX shell and network access for the pinned Gradle wrapper and dependency repositories. unzip is useful for inspecting the MPP; Android SDK build tools and an offline DEX inspector are required for app compatibility investigations, not for an ordinary patch bundle build.

The GitHub Packages repository in settings.gradle.kts accepts Gradle properties gpr.user/gpr.key or environment variables GITHUB_ACTOR/GITHUB_TOKEN. Configure a least-privilege package-read credential in a protected user-level Gradle configuration or shell environment, not the tracked gradle.properties, command-line history, logs or PR. Avoid exporting the signing key for ordinary development builds. If credentials or network access are unavailable, record the build as blocked instead of claiming a pass.

From the repository root:

    java -version
    sh tools/verify-source.sh
    bash tools/validate-catalogue.sh --published
    bash tools/test-validate-catalogue.sh
    ./gradlew :patches:clean :patches:buildAndroid :patches:generatePatchesList --no-daemon

On Windows use gradlew.bat for Gradle commands and a suitable shell/GNU gzip environment for source scripts. The release workflow uses a clean build, no build/configuration cache and reruns tasks; reproduce those flags when diagnosing release differences.

    version=$(bash tools/validate-catalogue.sh --version)
    bundle="patches/build/libs/patches-$version.mpp"
    test -s "$bundle"
    unzip -l "$bundle"

A successful build checks compilation and the Android API surface; it does not apply patches to an XAPK or run Android. A local bundle is a development artifact unless it passes the release signing/publication process. Record source revision, version, toolchain, output hash and build result. Do not commit build output or locally generated release metadata.

## 5. Validate the generated catalogue

Run the repository's validator before and after the build. Before generation, --published checks the catalogue against the published metadata version (which may legitimately lag Gradle); after generation, pass the actual bundle and catalogue:

    bash tools/validate-catalogue.sh patches-list.json "$bundle"

The validator checks stable version, JSON structure, unique nonempty names, boolean defaults, the two approved default patches, exact package/version/code/ABI mapping, XAPK requirement, minimum SDK and experimental status. It also checks the expected filename, ZIP CRCs and required nonempty manifest, Kotlin class and Android DEX entries, class/DEX headers and manifest Version. Its synthetic fixtures verify rejection of malformed or incompatible catalogue and archive cases; they do not exercise runtime patching or cryptographic signature validation. The validator currently requires a nonempty inventory rather than exactly ten names, so additionally check the current expected count and compare the full names/descriptions/options against source:

    jq -e '(.patches | length) == 10' patches-list.json

For an intentional app version update, revise the validator and its fixtures in the same reviewed version-support effort. The following supplemental check documents the current baseline expectations:

    jq -e --arg v "$version" '
      .version == $v and
      (.patches | type == "array" and length == 10) and
      ([.patches[].name] | unique | length == 10) and
      ([.patches[] | select(.default == true) | .name] | sort) ==
        ["Disable Firebase collection defaults","Remove advertising identifier permissions"] and
      ([.patches[] | select(.default == false)] | length == 8) and
      all(.patches[]; (.compatiblePackages | length == 1) and
        all(.compatiblePackages[];
          .packageName == "com.icemobile.albertheijn" and
          .apkFileType == "XAPK_REQUIRED" and
          (.targets | length == 1) and
          all(.targets[];
            .version == "9.50.0" and .minSdk == 32 and
            .isExperimental == true and
            (.versionCodes | type == "object" and length > 0) and
            all(.versionCodes[]; . == 1808940890))))
    ' patches-list.json

This is a baseline-specific check, not a generic validator for future versions. Review all names, descriptions, default states, options and target mappings against the ten source declarations and README table; reject duplicates, unexpected options, broadened targets or lost experimental status. The generator currently emits architecture version codes beyond the documented ARM64 input; do not infer tested split/ABI support from that metadata. For a deliberate future version change, update the checks and expected inventory in review.

For a **published** release (not an unreleased local build), also compare the two root JSON versions, the release tag and asset URL, asset bytes/hash and embedded signature against the expected public key. The root metadata can legitimately remain at the prior publication while development version changes; never edit it simply to make local validation pass. Keep development-generated JSON out of the commit (inspect git diff, then restore only the generated file if no intended change is present).

## 6. Add support for a new Albert Heijn version

Current compatibility is package com.icemobile.albertheijn, version name 9.50.0, version code 1808940890, required XAPK, documented base + ARM64 + mdpi split set, minimum SDK 32, experimental. The Kotlin compatibility declaration and verifyTarget() manifest guard must agree. Do not loosen or remove the guard to get a successful patch.

A new version requires every one of the following, in order:

1. Verify package name against the trusted original and intended app identity.
2. Verify version name **and** version code from decoded manifests, not the archive filename.
3. Verify APK split requirements: base, architecture, density, feature/configuration dependencies and actual target device compatibility.
4. Recheck every relevant DEX method and the worker success factory, including semantic behaviour, not merely name matches.
5. Recheck every relevant manifest permission, metadata key and component, including split declarations and merged-manifest behaviour.
6. Update explicit compatibility, the manifest guard, fingerprints and relevant descriptions only with version-specific evidence. Preserve the existing version only if its own exact targets/guards remain supported and independently tested; do not claim multi-version support by adding catalogue entries alone.
7. Regenerate compressed source, rebuild the patch bundle and generate and validate its catalogue.
8. Run compatibility tests: recognized supported XAPK, successful application of each patch, rejection of wrong package/version/code and missing or ambiguous targets; inspect the patched output and confirm no unintended changes.
9. Run runtime validation on original and patched configurations with documented results before considering removal of experimental status. Unresolved regressions, missing coverage or blocked tests retain experimental status.

Open a dedicated version-support PR with sanitized evidence, risks and exact tested inputs. No original APK, XAPK, extracted DEX or wholesale decompiled code in Git. Never reuse old obfuscated method targets without checking the new APK.

## 7. Verify a new APK/XAPK before changing compatibility

Obtain an unmodified archive from a lawful, trusted source. Record provenance, archive SHA-256, member names and individual APK hashes. A hash identifies bytes; it is not a publisher authentication proof. Use Android SDK apksigner verify --print-certs on each extracted APK and compare signing identity/signing lineage against a trusted original; confirm splits belong to the same application and compatible signer. Do not accept unexplained signature, package, version or split mismatches.

Inspect locally (examples, substitute actual filenames in a private working directory):

    sha256sum original.xapk
    unzip -l original.xapk
    apkanalyzer manifest print base.apk
    apksigner verify --print-certs base.apk

List the archive before extraction; use a trusted safe extraction tool that prevents traversal and extract only required members. Inspect all split manifests, not just XAPK manifest.json. Record package, versionName, versionCode, min/target SDK, split names and required features, ABI/density, signing identity, DEX files, native libraries and target manifest entries. Use an offline DEX inspector/disassembler on all code-bearing APKs and multidex members; record method descriptors and fingerprints as minimal evidence, not proprietary bodies. Treat SDK presence as evidence of presence, not tracking.

Compare current and new inputs in a private workspace. If the input type, split layout or fingerprint is not established, stop; do not advertise compatibility. Never disable Android security or integrity checks to force a test.

## 8. Update DEX targets safely

Read [PrivacyPatches.kt][K], including Target, matches(), resolveTargets(), verifyTarget(), all target lists and both worker patches. Current matching checks owner class, method name, exact concatenated parameter descriptors, return descriptor, access flags, registers and instruction code-unit sum; exactly one match is required. Counts are structural fingerprints, not proof of semantic identity. Patch lists resolve their targets before modifying methods within that patch; this does not guarantee rollback across all selected patches.

For each candidate version, identify the actual optional tracking path from callers, implementation, data flow and return/callback contract. Verify the original instruction sequence and register use; examine overloads, bridges, synthetic methods and coroutine behaviour. Record old/new owner and descriptor, flags, register count, code units, evidence of purpose, expected return semantics and functionality risk. Verify every target even if it appears unchanged. Obfuscation can reuse names for unrelated methods.

The two AH workers use an exact obfuscated factory and return type rather than a guessed WorkManager result; recheck the factory fingerprint and verify its implementation and success semantics for the new version, not just the worker methods. Ensure early returns preserve the expected type, verifier constraints and caller expectations. Check queue, retry, acknowledgement and consent effects. Do not invent names, match by package wildcard, delete whole SDKs or add speculative suppression. If missing/ambiguous, fail closed and investigate. Keep useful functionality such as authentication, maps, scanning and notifications separate from optional telemetry.

For manifest edits confirm the exact parent/tag and occurrence count, existing values, resource-vs-value metadata, enabled state and split interactions. Check the five permission targets and three measurement components specifically; verify all Firebase/Batch/FCM metadata semantics. Reinspect the output manifest and patched DEX after application, including expected unchanged components.

## 9. Test each patch independently

Follow the [runtime validation matrix](runtime-validation.md), which defines S01–S06 source integration, F01–F14 functionality, patch-specific and matched network tests, and result records. All ten are experimental; build and catalogue checks do not replace tests. Test only on an authorized spare device/profile and test account. Start from the same verified original XAPK for each run.

| Run | Patches selected |
| --- | --- |
| O | None (original baseline) |
| D | Remove advertising identifier permissions + Disable Firebase collection defaults (the two defaults) |
| AF | D + Suppress AppsFlyer tracking entry points |
| BA | D + Keep Batch opted out |
| EM | D + Suppress Embrace startup and telemetry |
| FC | D + Disable Firebase Messaging automatic initialization |
| MA | D + Disable Google Maps library attribution initializer |
| AD | D + Suppress AH ad tracking worker |
| AN | D + Suppress AH analytics upload worker |
| GM | D + Disable Google measurement background components |

Do not initially combine optional patches. If D regresses, isolate each default in a separate single-default diagnostic run from the original. First establish valid O and D baselines, then apply one optional patch at a time and compare to D and O. Verify expected static changes, patch logs, installation, login/logout, session, Bonuskaart, offers, receipts, scanning, maps, basket/checkout, push, deep links, restart and consent. Stop before irreversible actions unless separately authorized. Test relevant clean and existing-state scenarios, pending events, offline/reconnect and background jobs without copying app-private state or erasing production data.

Use equivalent conditions and document exact device/OS, Manager and patcher versions, source/asset hashes, selections, consent, timestamps, sanitized logs, and PASS/FAIL/BLOCKED/NOT RUN per assertion. Network observations must be authorized; avoid collecting sensitive payloads or bypassing security. Distinguish essential requests from optional telemetry and client-side from server-side processing. Presence of an SDK is not proof of active tracking; absence in a limited capture is not proof of no tracking. Do not claim complete tracker or Google SDK removal. Record blocked/untested paths and retain experimental status until justified.

## 10. Create a release

Read [SIGNING.md][S] and the current [release workflow][R] before tagging. The authoritative version is gradle.properties, **not** patches-list.json or patches-bundle.json. The release workflow accepts stable vMAJOR.MINOR.PATCH tags pointing to commits on main; ordinary main pushes/PR merges only build. Manual workflow dispatch also needs the matching tag ref. Do not reuse, move or overwrite a published tag or release asset.

Release checklist:

1. Review patch scope and compatibility evidence; complete relevant runtime tests or explicitly disclose experimental limitations. Confirm canonical/gzip consistency, clean build, generated catalogue and artifact checks.
2. Ensure the real signing public key is tracked on main and matches the configured private secret. At this baseline no public key file exists on main, and secret availability cannot be inferred. Complete signing setup first.
3. Confirm the build workflow resolves the expected artifact filename from gradle.properties using tools/validate-catalogue.sh --version and validates the actual output. The former fixed 0.1.0 path has been removed on main. Confirm canonical/gzip consistency on the tagged commit because the release workflow still extracts directly. This cleanup does not alter workflows.
4. Bump gradle.properties through review to the next appropriate stable semantic version. Do not bump merely to publish this docs-only cleanup; select the next version when intentionally releasing. Confirm new version is greater than the previous metadata and all existing stable releases (including drafts), and ensure a green build.
5. Merge the reviewed version/public-key changes through normal review; tag only the intended main commit, after pulling and inspecting it:

       git switch main
       git pull --ff-only
       version=$(sed -n 's/^version=//p' gradle.properties)
       git tag -a "v$version" -m "Release v$version"
       git push origin "refs/tags/v$version"

6. Observe the release job to completion before tagging another version. It validates tag/version, main ancestry and signing configuration, builds and signs cleanly, checks the catalogue and signed MPP, creates a draft and byte-compares the downloaded asset before publication. It then downloads the actual public asset, byte-compares again, verifies release metadata and commits the two source metadata files together to main without force. Verify the resulting metadata points to the intended published version, actual signer and asset; test Manager source refresh/download separately.
7. Record release URL, tag commit, bundle hash, actual public key identity, catalogue version, CI result and runtime limitations in the release review. A release is a distribution event, not proof of runtime readiness. The runtime matrix refers to an older release workflow that could replace an asset; the current workflow explicitly refuses existing releases, including drafts. Follow the current immutable-asset policy.

## 11. Bundle signing

Use the official Morphe Gradle signing mechanism; this signs the MPP bundle, not the original APK or the patched application's Android install certificate. [SIGNING.md][S] is the detailed operational reference.

On a trusted maintainer machine, configure package-read credentials, then generate the official keypair:

    umask 077
    ./gradlew :patches:generateSigningKey

It creates morphe-signing.key (private) and morphe-signing.pub (public). Back up the private key securely outside the checkout, never commit, print, paste or upload it as an artifact. Configure MORPHE_SIGNING_KEY as a restricted repository Actions secret using the GitHub UI or authenticated CLI (gh secret set MORPHE_SIGNING_KEY < morphe-signing.key). Commit only the real public key through review; remove the local private file after secure backup. Restrict tag creation and release permissions; do not expose the secret to untrusted PRs. Rotate keys only through reviewed public-key change, secret replacement and a new version/tag; Manager may require users to accept the new key.

The workflow validates the public key as canonical Base64 raw 32-byte Ed25519, requires it tracked and equal to main, and refuses a private key file in CI. It invokes the project's actual Morphe Patcher PatchBundleSignature verifier on the signed MPP, requires the signer to match the committed public key, checks manifest Version and classes.dex, then verifies upload/download equality. This is the embedded MorpheSig1 signature, so patches-bundle.json receives public_key and leaves signature_download_url empty. Do not create an ad hoc detached signature or put private material in metadata. The existing v0.1.0 publication predates this policy; do not pretend it is newly signed.

The build includes a timestamp and runs on hosted runners; tag pinning and gzip reproducibility do not imply byte-for-byte reproducible MPP rebuilds. Compare the published bytes to the actual signed build, not an unrelated rebuilt bundle.

## 12. Recover from a failed release

Use Actions logs, the exact tagged commit, release/draft state and published metadata to determine the failure stage. Never force-push main, move a tag, overwrite a published binary, lower the advertised version or expose credentials.

| Failure stage | Recovery |
| --- | --- |
| Preflight: missing credentials/key, wrong ref/version, old version, invalid public key | Fix authorized configuration. If the same tag remains valid and no release exists, rerun on that tag. If tracked source/version/key must change, review a new commit and new version/tag; never move the old tag. |
| Build/catalogue/signature verification | Diagnose from logs and local clean build. Keep metadata unchanged. Correct via reviewed change/new version as needed. Do not publish an unsigned or mismatched bundle. |
| Draft created or asset verification failed | Inspect existing draft manually; workflow rejects rerun over a draft. Prefer abandoning that version and issuing a reviewed newer tag. Never silently replace or delete an existing published asset. |
| Public asset exists but post-publication download or metadata push failed | Old metadata may remain. Independently download the exact published tag asset, verify embedded signer, version, DEX, catalogue provenance and public URL using the official verifier. Submit a reviewed metadata-only recovery PR for both JSON files if still newer; do not roll metadata back over a newer publication. |
| Main advanced or key rotated during publication | Inspect the latest main/key/version and release state; do not force the metadata commit or weaken protections. Review recovery against the current state. |

Release jobs are serialized, but GitHub may replace a pending job with a newer pending job. Publish one tag at a time. Recheck published source discovery and Manager behaviour after recovery. If a release is unsafe, disclose the issue and prepare a forward fix; do not rewrite historic signed assets. See [SIGNING.md][S] for the exact recovery constraints.

## 13. Handle incompatible application updates

If a user receives a newer/older app version, a changed version code, unsupported split/ABI or a target mismatch, decline patch application for that input. Preserve current compatibility and experimental flag. Ask for a legally obtained original of the precise version and non-sensitive package/split/version/hash evidence; never request that proprietary binaries be committed. Do not force compatibility, guess obfuscated names, remove exact-match checks or bypass integrity/security controls.

Users may continue with the unmodified official application if the older version is unsupported by its backend or unavailable safely. Do not encourage insecure downgrades or unsupported installations. Record the incompatibility as an issue with sanitized diagnostics, then follow sections 6–9 in a dedicated support PR. Release only after the reviewed checks and applicable tests; maintain conservative defaults and disclose limitations.

## 14. Maintainer handoff checklist

- Review exactly the intended files and confirm source/gzip consistency for all patch changes.
- Build and verify generated catalogue, compatibility metadata and artifact; distinguish local generated metadata from published state.
- Record app version/split/signature evidence and exact fingerprints for new targets; preserve fail-closed checks.
- Run and record independent runtime scenarios before promoting compatibility status.
- Release from reviewed main, with valid key configuration and increasing stable tags; verify public bytes and metadata.
- Keep original APKs, personal data, credentials and private keys out of Git. Report limitations instead of inventing privacy coverage.

[K]: ../patches/src/main/kotlin/local/privacy/ah/PrivacyPatches.kt
[G]: ../patches/src/main/kotlin/local/privacy/ah/PrivacyPatches.kt.gz
[L]: ../patches/src/main/kotlin/util/PatchListGenerator.kt
[B]: ../.github/workflows/build.yml
[R]: ../.github/workflows/release.yml
[S]: ../SIGNING.md
