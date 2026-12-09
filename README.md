# Albert Heijn privacy patches for Morphe

An independent, unofficial, version-locked Morphe patch source for **Albert Heijn 9.50.0** (package: `com.icemobile.albertheijn`, version code: `1808940890`). It is not affiliated with Albert Heijn or the Morphe project.

**Target input:** the original APKPure 9.50.0 XAPK (base APK + ARM64 + mdpi splits). This patch source is experimental and must not be applied to another app version.

## Project status

The [v0.1.0 release](https://github.com/secure-code-jpg/morphe-albert/releases/tag/v0.1.0) publishes an experimental `.mpp` bundle. The existing release predates the mandatory signing workflow. All ten patches remain experimental; the runtime validation matrix is initially NOT RUN. Building or publishing a bundle does not establish runtime compatibility or privacy effectiveness. Only the documented 9.50.0 XAPK is supported; other app versions and untested split/ABI combinations must not be forced.

## Add to Morphe Manager

Use the currently published release and matching source metadata:

1. Open Morphe Manager → Sources → Add source.
2. Enter this repository URL: https://github.com/secure-code-jpg/morphe-albert
3. Refresh the source list and select the Albert Heijn patches.
4. Select the original Albert Heijn 9.50.0 XAPK as the input and apply the desired patches.

Pull requests and pushes to `main` run the build check. New releases are published only from matching, reviewed stable version tags on `main` with the required signing configuration (see [SIGNING.md](SIGNING.md)). A normal merge does not publish a release. The catalogue and bundle metadata describe the last successful publication; verify that their versions and download URL agree before using the source.

## Patches

| Patch | Default | Effect / risk |
|---|---:|---|
| Remove advertising identifier permissions | On | Removes five AD ID, attribution and install-referrer permissions. Does not remove all identifiers. |
| Disable Firebase collection defaults | On | Adds Analytics/Performance deactivation flags, Crashlytics/Sessions defaults and disables screen reporting. |
| Suppress AppsFlyer tracking entry points | Off | No-ops 21 exact methods. Deep-link and attribution callbacks may change. |
| Keep Batch opted out | Off | Blocks startup/opt-in and selected event/location methods. Personalised notifications may change. |
| Suppress Embrace startup and telemetry | Off | No-ops 32 selected methods. Native and Flutter telemetry paths are not comprehensively covered. |
| Disable Firebase Messaging automatic initialization | Off | Disables automatic FCM initialization; push notifications may stop. |
| Disable Google Maps library attribution initializer | Off | Suppresses one attribution initializer; does not remove Maps. |
| Suppress AH ad tracking worker | Off | Skips the exact ad URL tracking worker. Existing queued data may remain. |
| Suppress AH analytics upload worker | Off | Skips the exact analytics upload worker; may delay consent-related analytics delivery. |
| Disable Google measurement background components | Off | Disables three measurement-only manifest components. Other in-process collection may remain. |

The default set is conservative. Enable optional patches individually and test the app after each change.

## Build from source

Requirements: Java 21 and internet access for Gradle/Morphe dependencies.

The canonical implementation is the readable Kotlin file at:
`patches/src/main/kotlin/local/privacy/ah/PrivacyPatches.kt`.
The adjacent `.kt.gz` is a generated compatibility copy; do not edit it directly.

After editing the Kotlin source, regenerate and verify the compressed copy:

    sh tools/compress-source.sh
    sh tools/verify-source.sh

Commit both files together. Compression uses `gzip -n -9` (no stored filename or timestamp; use GNU gzip for reproducible output). The legacy `sh tools/expand-source.sh` command now verifies consistency without overwriting the canonical file. A mismatch or missing file fails the command.

Build and generate the local catalogue (configure GitHub Packages read credentials first):

    sh tools/verify-source.sh
    ./gradlew :patches:buildAndroid :patches:generatePatchesList --no-daemon

The `.mpp` output is written to `patches/build/libs/`. The local catalogue generation updates `patches-list.json`; do not commit this as published metadata from a development build. Validate the generated catalogue and bundle with `tools/validate-catalogue.sh` as described in the maintainer guide.

## Maintainer documentation

- [Maintainer guide](docs/maintainer-guide.md) — architecture, build, catalogue, compatibility and release procedures.
- [Runtime validation matrix](docs/runtime-validation.md) — independent patch tests and privacy/functionality checks; not evidence of completed tests.
- [Signed releases](SIGNING.md) — key setup, tag-driven publication and failure recovery.

- [Privacy coverage audit](docs/tracking-coverage.md) — static coverage, residual tracking paths, evidence and risk-ranked investigations; not a runtime verdict.

## Scope and limitations

- This suppresses selected tracking entry points and collection defaults; it does **not** physically remove every SDK.
- Google Maps, ML Kit, Play Services, reCAPTCHA, Firebase Installations/Remote Config, explicit FCM registration, native/Flutter telemetry and additional first-party/server-side analytics may remain.
- Google code is not removed wholesale because some Google components support app functionality such as scanning, maps, login or integrity checks.
- No claim is made that the app is fully tracker-free or Google-free.
- Login, Bonuskaart, offers, receipts, barcode scanning, store finder, checkout, push and network traffic still require runtime testing on a spare device/profile.

## Original APK verification

Before patching, follow [APK certificate validation](docs/apk-certificate-validation.md) and run the local fail-closed XAPK preflight. The certificate pin is pending official apksigner and Manager validation; metadata alone is not an automatic all-split integrity check.

## Target compatibility

- Package: com.icemobile.albertheijn
- Version: 9.50.0
- Version code: 1808940890
- Input type: XAPK (required)
- Minimum Android SDK: 32 (app compatibility; separate from the API 26 patch-bundle build check)
- Morphe Patcher: 2.8.2 (declared dependency reference; the official Morphe patches Gradle plugin supplies the dependency)
- Experimental: yes; runtime testing required

