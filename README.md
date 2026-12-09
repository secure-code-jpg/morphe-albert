# Albert Heijn privacy patches for Morphe

A version-locked Morphe patch source for **Albert Heijn 9.50.0** (package: com.icemobile.albertheijn, version code: 1808940890).

**Target input:** the original APKPure 9.50.0 XAPK (base APK + ARM64 + mdpi splits). This patch source is experimental and must not be applied to another app version.

## Add to Morphe Manager

After the first successful build/release on the main branch:

1. Open Morphe Manager → Sources → Add source.
2. Enter this repository URL: https://github.com/secure-code-jpg/morphe-albert
3. Refresh the source list and select the Albert Heijn patches.
4. Select the original Albert Heijn 9.50.0 XAPK as the input and apply the desired patches.

The repository's GitHub Actions workflow builds the .mpp bundle and publishes the first GitHub release after the PR is merged. The source cannot be used by Morphe Manager until that workflow succeeds.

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

Build locally:

    ./gradlew buildAndroid --no-daemon

The .mpp output is written to patches/build/libs/. Pull requests run a build check and upload the bundle as a workflow artifact. A successful build on main publishes the versioned .mpp release and updates the Morphe source metadata.

## Scope and limitations

- This suppresses selected tracking entry points and collection defaults; it does **not** physically remove every SDK.
- Google Maps, ML Kit, Play Services, reCAPTCHA, Firebase Installations/Remote Config, explicit FCM registration, native/Flutter telemetry and additional first-party/server-side analytics may remain.
- Google code is not removed wholesale because some Google components support app functionality such as scanning, maps, login or integrity checks.
- No claim is made that the app is fully tracker-free or Google-free.
- Login, Bonuskaart, offers, receipts, barcode scanning, store finder, checkout, push and network traffic still require runtime testing on a spare device/profile.

## Target compatibility

- Package: com.icemobile.albertheijn
- Version: 9.50.0
- Version code: 1808940890
- Input type: XAPK (required)
- Minimum Android SDK: 32
- Morphe Patcher: 2.8.2 (via the official Morphe patches Gradle plugin)

This project is independent and is not affiliated with Albert Heijn or the Morphe project.
