# Android runtime validation — Albert Heijn 9.50.0

> **Initial state: NOT RUN. All ten patches remain experimental.** Compilation, generated metadata, and successful release publication are not evidence of Android runtime compatibility, functional correctness, or privacy improvement. This document defines procedures and blank result records only; no device execution is claimed.

## 1. Target and reproducibility

Repository: [secure-code-jpg/morphe-albert](https://github.com/secure-code-jpg/morphe-albert). Reference metadata inspected on main at commit `fe33a54552ca8f6872fcd0c31af2e013db624dc184c0bd3072b5d6dd1c49b2e7`.

- App: Albert Heijn; package `com.icemobile.albertheijn`; version name `9.50.0`; version code `1808940890`.
- Input: original, unmodified APKPure 9.50.0 XAPK, containing base APK + ARM64 + mdpi splits as documented by the repository. Minimum SDK 32 (Android 12L). Use a compatible spare physical ARM64 device; do not force incompatible splits or use a different app version.
- Source URL: `https://github.com/secure-code-jpg/morphe-albert`.
- Source metadata: [patches-bundle.json](../patches-bundle.json), [patches-list.json](../patches-list.json).
- Reference release: [v0.1.0](https://github.com/secure-code-jpg/morphe-albert/releases/tag/v0.1.0), binary asset [patches-0.1.0.mpp](https://github.com/secure-code-jpg/morphe-albert/releases/download/v0.1.0/patches-0.1.0.mpp). Published asset digest at inspection: `sha256:d2a8dc344d1148320c4a1cce4e6afb186433c3d71fdbbba5b9e0d1b2c48b0886`. This is not an independently downloaded or verified digest. Recheck at execution: the [release workflow](../.github/workflows/release.yml) can replace the asset at the same tag. Do not silently mix bundles within a comparison; if bytes change, pin a new run and restart the baseline.
- Repository build dependency: Morphe Patcher 2.8.2. Record the actual Morphe Manager and runtime patcher versions separately; do not infer installed versions from Gradle.
- The catalogue advertises additional architecture targets; this procedure initially covers the documented ARM64 XAPK only. Other devices/ABIs are unvalidated.

### Preparation and safety

1. Use a dedicated spare device or isolated Android test profile with permission to test. Prefer a second supported Android version/device for repeatability; the minimum target and a newer supported Android version are useful coverage. Record exact OS/API, build/security patch, model, ABI, Play Services availability/version, locale, region, network and device time. Do not disable Play Protect, integrity checks, certificate validation, authentication, app sandboxing or other security controls. Stop and record BLOCKED if the service refuses the modified app; do not evade that refusal.
2. Obtain the XAPK lawfully from the documented source, check provenance and package/signing identity against trusted original information where available, and inspect split manifests with supported local APK tools. Record SHA-256 of the XAPK, extracted APKs if inspected, the actual .mpp and generated outputs. For example use `sha256sum filename` on a trusted workstation (or `shasum -a 256 filename`). A digest identifies bytes; it does not establish publisher authenticity. Do not proceed on unexplained mismatch, missing split or untrusted source.
3. Use an authorized test account, known product barcode, public store location, test cart and authorized pre-existing receipt. Avoid real payments, order placement, live loyalty redemption, other people's data and unsolicited notifications. Checkout completion requires separate explicit authorization. Record available test fixtures without personal values.
4. Disable automatic app updates through normal user settings for the test window if needed. Record consent, permissions, notification preferences, account state and network settings; keep equivalent conditions for every run. Do not alter consent to manufacture a result; any additional consent scenario is a separate matched run.
5. Start each configuration from the same original XAPK, never from an already patched output. Use separate clean test profiles or uninstall and reinstall between configurations using normal Android controls; signing keys may differ, so do not attempt to overwrite the original with an incompatible signature. Preserve required test evidence before uninstalling. Clearing data removes local state; use only the dedicated test profile, never a production account/device without consent. Keep the same signing approach across patched runs and record its public certificate fingerprint, not any private key. Explicitly label clean versus warm scenarios; do not copy app-private state.
6. Establish the original (O) baseline first, then D (defaults only) as the first patched configuration. Run S01–S06 for source integration first (patching may be completed before baseline installation); run the complete functional and network suite on O and D before moving to individual optional configurations. Investigate baseline or default failures before attribution to optional patches. Retest D between optional runs when service/network conditions change. Stop the affected path on a blocker; record dependent tests as BLOCKED with the reason, or NOT RUN if not attempted and not established as blocked.
7. For each optional configuration select only D1 + D2 + the named optional patch; all seven other optional patches OFF. Repeat S06, F01–F14 and the matching privacy test plus its targeted patch check. Never enable all optional patches together in the initial investigation. If isolating a failing default is necessary, add a separately labelled single-default diagnostic run from the original XAPK; do not confuse it with the initial matrix.
8. Use identical time budgets and action order in matched tests. Record timestamp/time zone and any backend outage, account change, device permission change or unexpected result. A comparison confounded by these factors is BLOCKED until repeated under equivalent conditions.

## 2. Patch inventory and configurations

Use the exact patch names displayed by the current published catalogue. Identifiers below are local QA aliases, not Morphe patch identifiers. All are experimental.

| Alias | Exact patch name | Default |
| --- | --- | --- |
| D1 | Remove advertising identifier permissions | On |
| D2 | Disable Firebase collection defaults | On |
| P1 | Suppress AppsFlyer tracking entry points | Off |
| P2 | Keep Batch opted out | Off |
| P3 | Suppress Embrace startup and telemetry | Off |
| P4 | Disable Firebase Messaging automatic initialization | Off |
| P5 | Disable Google Maps library attribution initializer | Off |
| P6 | Suppress AH ad tracking worker | Off |
| P7 | Suppress AH analytics upload worker | Off |
| P8 | Disable Google measurement background components | Off |

| Configuration | Description | Selected patches |
| --- | --- | --- |
| O | Original, unmodified XAPK | None |
| D | Default patches | D1 + D2 |
| AF | AppsFlyer | D1 + D2 + P1 |
| BA | Batch | D1 + D2 + P2 |
| EM | Embrace | D1 + D2 + P3 |
| FC | FCM auto-initialization | D1 + D2 + P4 |
| MA | Google Maps attribution | D1 + D2 + P5 |
| AD | AH advertising worker | D1 + D2 + P6 |
| AN | AH analytics worker | D1 + D2 + P7 |
| GM | Google measurement components | D1 + D2 + P8 |

## 3. Source integration — first test stage

Record Manager version and patcher version if exposed, source URL, catalogue/bundle versions, metadata date, release asset filename/digest and exact selections. UI labels can differ by Manager version: use its supported source, refresh, patch and file-selection controls. Do not force compatibility or substitute an APK for the required XAPK.

| Procedure ID | Test | Steps | Expected result |
| --- | --- | --- | --- |
| S01 | Add source | On a fresh Manager install/profile, open Sources → Add source; enter the repository URL below, save and refresh. Record Manager version and screenshot of the resulting entry. | One reachable repository source is added; no metadata/parser error. |
| S02 | Update existing source | On a separate existing-source setup, record the displayed metadata and bundle version/date before refresh; refresh/update that same source through Manager; reopen Sources. If a newer publication is available verify adoption; otherwise verify a successful unchanged refresh and separately record that upgrade across releases was not exercised. | Existing entry refreshes without duplicates or stale metadata; a genuinely newer available publication is adopted. An unchanged refresh is not evidence of version-to-version upgrade. |
| S03 | Recognize all patches | Open this source's patch selector for the target XAPK; compare exact names, count, defaults, experimental flag and compatibility with the inventory below and published patches-list.json. | Exactly ten recognized patches; D1/D2 on by default and P1–P8 off; target 9.50.0/XAPK required/experimental. If a Manager version hides metadata, corroborate with catalogue and record UI limitation. |
| S04 | Download bundle | Read patches-bundle.json and patches-list.json; compare their versions and release asset. Download via Manager, confirm selected source/bundle and asset name in its UI or diagnostic log; independently obtain the official asset and hash it. Compare Manager's downloaded bytes if accessible through supported export or logs. | Correct binary .mpp is retrieved from the advertised release, not a sources archive; version and available digest match. If downloaded bytes cannot be verified, mark that verification BLOCKED rather than assume equality. |
| S05 | Select original XAPK | Use Manager's supported local-file selection; choose the unmodified 9.50.0 XAPK. Verify package/version/code and split inventory before patching; capture compatibility screen and exact input digest. | Manager recognizes the required XAPK target without forcing compatibility; correct base, ARM64 and mdpi splits; no unsupported-version or missing-split warning. |
| S06 | Apply patches | With only D1/D2 selected, patch the original XAPK using Manager's normal workflow. Preserve redacted patch log and output identity; repeat independently for each optional configuration when reached. | All selected patches apply successfully, no compatibility/fingerprint/manifest/split errors, valid output produced. No forced compatibility, skipped required patch, or unapproved workaround. Installation is tested separately. |

If the source, catalogue or asset is unavailable, record the error and stop the affected patching run. If there is only one published version, a refresh can be tested, but a genuine upgrade cannot; use a separate S02-UPGRADE result (initially NOT RUN). If Manager does not expose the downloaded bytes, record verification limitations; do not claim its cache matches the independently downloaded asset without evidence. Preserve redacted Manager diagnostics. Do not modify repository metadata to make a test pass.

## 4. Application functionality matrix

Run each procedure on every configuration (O, D, AF, BA, EM, FC, MA, AD, AN, GM). Each configuration/procedure pair is an independent test result, not a single aggregate pass. Start with a clean install, then execute in order, resetting only the relevant state where a procedure requires it. Restore the same cart/consent state for network comparisons. For destructive or account-changing steps, use only authorized test data.

| Procedure ID | Functionality | Steps | Expected result |
| --- | --- | --- | --- |
| F01 | Installation | On the prepared profile install the original via a trusted XAPK-capable installer for O, or the Manager-produced output for patched configurations. Check package, version/code, split handling and normal Android install result; verify no conflicting original signature remains. | Install succeeds using normal Android installer; correct package/version, no missing split or signature error. |
| F02 | First launch | Open from launcher on clean data; follow normal onboarding and consent with the agreed settings; wait up to 60 s on working network, navigate to home and one tab. | Usable home/onboarding, no crash, ANR, blank screen or endless loading. |
| F03 | Login and logout | Use an authorized test account and normal authentication including any required verification; open a signed-in view, log out, verify signed-out state and sign in again for subsequent tests. | Login and logout complete; signed-in content available only as authorized; no credentials exposed or stale signed-in state after logout. |
| F04 | Session persistence | While signed in, background for 5 min, reopen, then force-stop normally and relaunch; optionally reboot and reopen. Record time and any normal reauthentication; compare to O. | Session survives expected lifecycle events as in O, or normal reauthentication occurs; no unexpected loss or account mixing. |
| F05 | Bonuskaart | Open the loyalty card, verify it renders and matches the test account without recording its number/barcode. Navigate away/back; verify offline display only if O supports it. Use no live redemption unless separately authorized. | Correct card is accessible and readable, no blank or wrong card; normal offline behavior matches O. |
| F06 | Offers and promotions | Open Bonus/offers; browse categories, open a promotion detail, optionally activate a reversible test-account offer if permitted; compare availability under same store/account context. | Offers load and details/navigation work; expected authorized activation behaves like O; no missing UI or errors. |
| F07 | Receipts | Use a test account with a pre-existing authorized receipt; open list and one detail; compare date/item/total privately; do not export real receipt data. | Receipt list/detail load for the correct account; content is consistent with O. Missing test receipt is BLOCKED. |
| F08 | Barcode scanning | Use a known non-sensitive product EAN; grant camera permission normally, scan in good lighting, compare product result with O; deny permission and verify normal recovery, then restore it. | Scanner opens, reads product and shows correct result; denial handled without crash; no requirement to bypass permission controls. |
| F09 | Store finder and maps | Search a known public store by town/postcode; open map, pan/zoom, select marker and details; optionally grant location normally and verify nearby results without logging precise location. | Map tiles, markers, details and search load; location denial handled; results comparable to O. |
| F10 | Shopping cart | Use same store/fulfilment mode and available test products; add two items, change quantity, remove one, revisit cart, then restore starting cart after test. | Correct items, quantities and totals; persistence/navigation works as in O; no duplicate or unexpected order. |
| F11 | Checkout | Using authorized test account/cart and supported fulfilment mode, proceed to checkout; verify delivery/pickup, address and payment screens only where permitted. Stop before irreversible purchase/payment. Full completion requires an explicitly authorized test transaction or official test environment; record separately. | Checkout reaches intended confirmation boundary with correct totals and no regression. End-to-end purchase remains BLOCKED unless authorized and actually completed. |
| F12 | Push registration and delivery | Grant notification permission normally; enable the same app/account notification preferences, observe supported registration indicators (no token values). Arrange an authorized known test notification using ordinary app/backend capabilities; test foreground/background delivery and tap routing within the agreed observation window. | Registration evidence and attributable delivery/tap routing match O; no unsolicited sends. If registration cannot be observed or a controlled delivery cannot be arranged, record that part BLOCKED; delivery absence alone is not proof of disabled FCM. |
| F13 | Deep links | Open known legitimate AH links from browser or an authorized notification (product/offer and signed-in route if available); test cold/warm app and signed-out state; use Android's normal app-link preferences. | Links resolve to expected app screen or normal browser/auth fallback matching O; no crash or authorization bypass. |
| F14 | Restart and crash recovery | Test repeated normal launches, background/foreground, Android force-stop and restart, and reboot; optionally disconnect/reconnect network to test ordinary recovery. If a natural crash occurs, capture redacted stack trace and relaunch; do not deliberately corrupt app data or exploit a fault. | App resumes or relaunches without crash loop, ANR or data corruption; normal session/cart behavior preserved. If no actual crash occurs, crash-specific recovery remains NOT RUN. |

F11 checkout navigation and full order completion, F12 registration and delivery, and F14 restart and actual crash recovery are distinct assertions. Record additional sub-results in section 7; never convert a partial success into a full PASS. If the original itself cannot perform a feature, record its failure/blocker and do not claim the patched variant is equivalent based solely on both failing.

## 5. Patch-specific checks

The two default patches are tested together in D first. Optional checks compare exactly one additional patch against D, while O remains the unmodified functional reference. For static checks, inspect only authorized local APK artifacts using supported offline manifest-analysis tools; static evidence is supplementary, not a runtime verdict. Compare the target changes against the matching patch implementation/catalogue, not a guess based on SDK names.

| Procedure ID | Configuration | Patch | Steps | Expected result |
| --- | --- | --- | --- | --- |
| T-D1 | D | Remove advertising identifier permissions | Inspect packaged manifest with a local supported APK analyzer; compare permission list with O; verify the five targeted advertising/attribution permissions are removed per implementation; rerun login/offers and network comparison. | Targeted permissions absent; no unrelated permissions removed unexpectedly. Identifier absence is not established by manifest alone. |
| T-D2 | D | Disable Firebase collection defaults | Compare packaged manifest/metadata with O for Analytics/Performance deactivation, Crashlytics/Sessions defaults and screen reporting; run first launch, session, push and privacy observation. | Expected collection flags present; core app and push remain functional; other Firebase services may remain. |
| T-P1 | AF | Suppress AppsFlyer tracking entry points | Compare AF to D; exercise cold start, login, offers, legitimate deep links and notification taps. Observe attributable AppsFlyer traffic under matched conditions. | Selected entry-point effects consistent with reduced attributable activity if observable; no deep-link/callback regression. Other attribution paths may remain. |
| T-P2 | BA | Keep Batch opted out | Compare BA to D; exercise consent/preferences, normal startup and authorized push registration/delivery; observe attributable Batch traffic. | Opt-out behavior where observable; record any personalized notification loss separately. No assertion that all Batch activity is removed. |
| T-P3 | EM | Suppress Embrace startup and telemetry | Compare EM to D; exercise startup, navigation, background/resume and restart; observe attributable Embrace traffic; do not induce a crash just to generate telemetry. | No app startup/recovery regression; selected telemetry suppression where observable; native/Flutter routes may remain. |
| T-P4 | FC | Disable Firebase Messaging automatic initialization | Compare FC to D; test clean launch before explicit registration, then normal notification opt-in, background/foreground delivery and tap. Record auto versus explicit registration only if observable. | Automatic initialization suppression where evidenced; explicit registration may remain. Any push loss is a functional FAIL against O/D, even if anticipated. |
| T-P5 | MA | Disable Google Maps library attribution initializer | Compare MA to D; run store search, map load, pan/zoom, markers, location grant/denial and observe attributable traffic. | Map functionality preserved; selected initializer suppression where evidenced. Maps traffic may legitimately remain. |
| T-P6 | AD | Suppress AH ad tracking worker | Compare AD to D; browse offers and ordinary ad-bearing screens if present; background, reconnect and observe scheduled work using supported diagnostics. | Targeted ad worker activity reduced/absent if positively attributable; offers/cart unaffected; existing queued data may remain. |
| T-P7 | AN | Suppress AH analytics upload worker | Compare AN to D; use normal consent settings, browse offers/cart, background and reconnect; observe worker/queue evidence if available without private-data access. | Targeted upload activity suppressed where observable; record consent delivery or queue accumulation concerns; no core regression. |
| T-P8 | GM | Disable Google measurement background components | Compare GM to D; compare packaged manifest for three measurement-only components, then exercise launch, background/restart and notification delivery; observe attributable measurement traffic. | Three targeted components disabled; unrelated components intact; in-process collection may remain. |

A targeted effect that cannot be independently observed is BLOCKED for that assertion, not PASS. An expected trade-off (for example push loss with FC or personalized notification changes with BA) is still a functional regression when measured against a working baseline; do not relabel it PASS simply because the risk was documented. Record both the privacy effect and functional impact separately. No patch leaves experimental status based on this document.

## 6. Privacy and network validation

### Safe collection

- Use only devices, networks and accounts you are authorized to monitor. Prefer passive metadata capture on a dedicated test Wi-Fi access point/router or a trusted on-device local VPN-based monitor with per-app attribution. Android's supported network usage UI or aggregated counters can supplement attribution. Run the same method in all variants; if a VPN changes connectivity or interferes with app behavior, document it and repeat with a suitable passive method. Router/DNS observations alone are device-level, not definitive app-level attribution.
- Capture destination hostnames when naturally visible, destination IP/port, protocol, direction, timestamps, connection counts and aggregate byte counts. Do not assume DNS visibility (encrypted DNS, TLS, QUIC, cached resolutions, shared IPs and CDN hosting limit attribution). Keep TLS encrypted. Do not install a custom CA for interception, bypass certificate pinning, decrypt traffic without authorization, root/hook the app, tamper with integrity checks, extract private app data or disable protections. Do not block endpoints to manufacture a reduction.
- For crash/ANR evidence use supported Android diagnostics and, if authorized, USB debugging on the test device (e.g. `adb logcat` filtered to relevant app/process and short time window). Collect only the necessary excerpt; never publish a full bugreport or unfiltered log. Disable debugging afterward if no longer needed.
- Keep raw captures local, access-restricted and encrypted, with a predefined retention/deletion period. Before sharing, redact account/customer IDs, loyalty numbers and barcodes, email/phone/address, precise location, device and advertising IDs, push tokens, auth headers/cookies, session IDs, credentials, receipt/order/payment data, URL query strings and identifiers in paths or hostnames. Replace internal IPs with consistent pseudonyms when needed. Inspect screenshots, log excerpts and filenames for the same information. Share only minimized sanitized aggregates or excerpts; never commit raw captures, personal data, APKs or keys to this repository.

### Matched observation script

Use the same device/profile characteristics, app version, network, consent, permissions, test account/store, capture tool and application actions for O, D and all optional variants. Capture separate labelled windows. Perform at least three matched repetitions where practical (clean install/first launch and warm runs distinguished); record actual durations and repeat count. Record ambient device activity with the app stopped for 2 minutes before each run; exclude or separately report unrelated traffic without claiming attribution you cannot support.

1. Start capture before first launch; observe onboarding/consent and idle on home for 5 minutes.
2. Sign in through the normal UI; browse Bonuskaart, offers, authorized receipt, scan a product, find a public store/map, add/remove a test cart item and navigate to the permitted checkout boundary. Allocate the same 10-minute action window; mark unavailable actions in the record.
3. Open known legitimate deep links, exercise ordinary notification registration/delivery if available and background the app for 15 minutes. Record any authorized notification trigger and time; if none is available, mark the delivery assertion BLOCKED.
4. Resume, briefly disconnect/reconnect through Android's ordinary network controls if part of the matched script, then observe another 10 minutes for deferred work. Record charging, battery optimization and network constraints without disabling protections. Add a separately labelled longer observation (e.g. 60 minutes) across variants if worker scheduling is not observed. Never treat an idle window as proof a worker will never run.
5. Stop capture and record sanitized per-window counts/bytes, destinations and attribution confidence (confirmed by supported evidence, probable, unknown). Classify first-party functional, suspected telemetry, shared/ambiguous and unrelated traffic. Keep AH API, Maps, authentication and push traffic distinct from presumed analytics where evidence permits. A hostname or IP alone does not prove payload purpose or tracker identity.

### Network comparison tests

For each test, use the script above. Compare D to O; compare each optional variant to both D and O. For a measurable effect, report absolute and relative changes by destination/category/window, using N/A when baseline count is zero; include new destinations, functional failures, repeat variability and whether comparable triggers occurred. No arbitrary percentage threshold is a substitute for attributable evidence. If encrypted/ambiguous traffic or missing triggers prevent establishing a specific effect, record BLOCKED for that claim. If a positively identified targeted behavior persists despite an exercised trigger and the patch's documented scope, record FAIL and investigate; residual unrelated paths are not by themselves failures.

| Procedure ID | Configuration | Reference | Expected result |
| --- | --- | --- | --- |
| N-O | O | None | Usable original baseline with matched observation windows and attribution limits recorded. |
| N-D | D | O | Comparable observations versus O; document targeted advertising/Firebase changes where attributable and any functional regressions. |
| N-AF | AF | D and O | Comparable observations versus D and O; document attributable effect of the single additional patch, residual/new traffic and regressions. |
| N-BA | BA | D and O | Comparable observations versus D and O; document attributable effect of the single additional patch, residual/new traffic and regressions. |
| N-EM | EM | D and O | Comparable observations versus D and O; document attributable effect of the single additional patch, residual/new traffic and regressions. |
| N-FC | FC | D and O | Comparable observations versus D and O; document attributable effect of the single additional patch, residual/new traffic and regressions. |
| N-MA | MA | D and O | Comparable observations versus D and O; document attributable effect of the single additional patch, residual/new traffic and regressions. |
| N-AD | AD | D and O | Comparable observations versus D and O; document attributable effect of the single additional patch, residual/new traffic and regressions. |
| N-AN | AN | D and O | Comparable observations versus D and O; document attributable effect of the single additional patch, residual/new traffic and regressions. |
| N-GM | GM | D and O | Comparable observations versus D and O; document attributable effect of the single additional patch, residual/new traffic and regressions. |

Use one sanitized summary row per repetition/window/category/destination, with at least these fields:

| Run / config | Window / duration | Destination (sanitized) | Category / attribution confidence | Connections | Tx / Rx bytes | Baseline count / bytes | Delta | Evidence / limitations |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| — | — | — | — | — | — | — | — | NOT RUN |

The scope is selected telemetry suppression, not total tracker removal, total Google SDK removal or proof of anonymity. Encrypted payloads, explicit registration, native/Flutter code, first-party/server-side analytics, delayed jobs and unexercised paths may remain. A lack of observed connections is only a finding for the measured interval and conditions.

## 7. Result records

Each unique test ID is the configuration plus procedure ID where applicable. Use a new run ID for each device, configuration, repetition or retest; never overwrite a previous outcome. The initial records below are **NOT RUN**; `—` means not recorded, not zero or PASS. AH version is the intended target until independently verified on the device. Patch aliases expand exactly as in section 2. For O, Morphe version may be N/A for installation/runtime, but record Manager/patcher versions for source/patch runs. Expected-result references point to the full procedure text above; copy the exact expectation into an exported standalone record.

Every executed record must include the fields in this table (plus run ID/date and relevant fixture/consent state in Notes or a linked run header). Record actual observations, not just status. Supporting evidence must be a sanitized artifact reference, with timestamp and relevant excerpt/hash where useful. If no evidence exists, say why.

- **PASS**: all required assertions for that test were actually executed and supported by evidence; expected behavior observed.
- **FAIL**: executed assertion differs from expectation, including reproducible crashes, missing functionality or an observed targeted-behavior failure.
- **BLOCKED**: required execution or verification is prevented by a documented prerequisite, security refusal, outage, unavailable fixture or insufficient observation. Do not bypass the blocker.
- **NOT RUN**: not attempted, no runtime verdict. Use this for all initial rows.

### Reusable record template

| Field | Value |
| --- | --- |
| Test ID / run ID | — |
| Android version (API / build) | — |
| Device model / ABI | — |
| Albert Heijn version / code | 9.50.0 / 1808940890 (target, unverified) |
| Morphe version (Manager / patcher / bundle) | — |
| Selected patches | — |
| Expected result | — |
| Actual result | — |
| Status | NOT RUN |
| Supporting evidence | — |
| Notes (UTC time, fixtures, consent, blockers, retest link) | — |

### Initial source, functional, patch and privacy records

All rows are preallocated for the initial test device. Duplicate for additional devices/repetitions; keep original observations. The target version shorthand `9.50.0*` means target only, not verified. Each expected reference is defined in sections 3–6; subchecks are explicitly described below.

| Test ID | Android version | Device model | AH version | Morphe version | Selected patches | Expected result | Actual result | Status | Supporting evidence | Notes |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| S01 | — | — | 9.50.0* | — | None | S01 | — | NOT RUN | — | — |
| S02 | — | — | 9.50.0* | — | None | S02 | — | NOT RUN | — | — |
| S03 | — | — | 9.50.0* | — | D1 + D2 | S03 | — | NOT RUN | — | — |
| S04 | — | — | 9.50.0* | — | None | S04 | — | NOT RUN | — | — |
| S05 | — | — | 9.50.0* | — | D1 + D2 | S05 | — | NOT RUN | — | — |
| S06 | — | — | 9.50.0* | — | D1 + D2 | S06 | — | NOT RUN | — | — |
| S02-UPGRADE | — | — | 9.50.0* | — | None | A newer available publication is adopted; see S02. | — | NOT RUN | — | — |
| AF-S06 | — | — | 9.50.0* | — | D1 + D2 + P1 | S06 | — | NOT RUN | — | — |
| BA-S06 | — | — | 9.50.0* | — | D1 + D2 + P2 | S06 | — | NOT RUN | — | — |
| EM-S06 | — | — | 9.50.0* | — | D1 + D2 + P3 | S06 | — | NOT RUN | — | — |
| FC-S06 | — | — | 9.50.0* | — | D1 + D2 + P4 | S06 | — | NOT RUN | — | — |
| MA-S06 | — | — | 9.50.0* | — | D1 + D2 + P5 | S06 | — | NOT RUN | — | — |
| AD-S06 | — | — | 9.50.0* | — | D1 + D2 + P6 | S06 | — | NOT RUN | — | — |
| AN-S06 | — | — | 9.50.0* | — | D1 + D2 + P7 | S06 | — | NOT RUN | — | — |
| GM-S06 | — | — | 9.50.0* | — | D1 + D2 + P8 | S06 | — | NOT RUN | — | — |
| O-F01 | — | — | 9.50.0* | — | None | F01 | — | NOT RUN | — | — |
| O-F02 | — | — | 9.50.0* | — | None | F02 | — | NOT RUN | — | — |
| O-F03 | — | — | 9.50.0* | — | None | F03 | — | NOT RUN | — | — |
| O-F04 | — | — | 9.50.0* | — | None | F04 | — | NOT RUN | — | — |
| O-F05 | — | — | 9.50.0* | — | None | F05 | — | NOT RUN | — | — |
| O-F06 | — | — | 9.50.0* | — | None | F06 | — | NOT RUN | — | — |
| O-F07 | — | — | 9.50.0* | — | None | F07 | — | NOT RUN | — | — |
| O-F08 | — | — | 9.50.0* | — | None | F08 | — | NOT RUN | — | — |
| O-F09 | — | — | 9.50.0* | — | None | F09 | — | NOT RUN | — | — |
| O-F10 | — | — | 9.50.0* | — | None | F10 | — | NOT RUN | — | — |
| O-F11 | — | — | 9.50.0* | — | None | F11 | — | NOT RUN | — | — |
| O-F12 | — | — | 9.50.0* | — | None | F12 | — | NOT RUN | — | — |
| O-F13 | — | — | 9.50.0* | — | None | F13 | — | NOT RUN | — | — |
| O-F14 | — | — | 9.50.0* | — | None | F14 | — | NOT RUN | — | — |
| O-F11-PURCHASE | — | — | 9.50.0* | — | None | Authorized complete checkout/order succeeds; see F11. | — | NOT RUN | — | — |
| O-F12-REG | — | — | 9.50.0* | — | None | Normal registration evidenced; see F12. | — | NOT RUN | — | — |
| O-F12-DEL | — | — | 9.50.0* | — | None | Authorized notification delivered and routed; see F12. | — | NOT RUN | — | — |
| O-F14-CRASH | — | — | 9.50.0* | — | None | Actual observed crash followed by successful recovery; see F14. | — | NOT RUN | — | — |
| D-F01 | — | — | 9.50.0* | — | D1 + D2 | F01 | — | NOT RUN | — | — |
| D-F02 | — | — | 9.50.0* | — | D1 + D2 | F02 | — | NOT RUN | — | — |
| D-F03 | — | — | 9.50.0* | — | D1 + D2 | F03 | — | NOT RUN | — | — |
| D-F04 | — | — | 9.50.0* | — | D1 + D2 | F04 | — | NOT RUN | — | — |
| D-F05 | — | — | 9.50.0* | — | D1 + D2 | F05 | — | NOT RUN | — | — |
| D-F06 | — | — | 9.50.0* | — | D1 + D2 | F06 | — | NOT RUN | — | — |
| D-F07 | — | — | 9.50.0* | — | D1 + D2 | F07 | — | NOT RUN | — | — |
| D-F08 | — | — | 9.50.0* | — | D1 + D2 | F08 | — | NOT RUN | — | — |
| D-F09 | — | — | 9.50.0* | — | D1 + D2 | F09 | — | NOT RUN | — | — |
| D-F10 | — | — | 9.50.0* | — | D1 + D2 | F10 | — | NOT RUN | — | — |
| D-F11 | — | — | 9.50.0* | — | D1 + D2 | F11 | — | NOT RUN | — | — |
| D-F12 | — | — | 9.50.0* | — | D1 + D2 | F12 | — | NOT RUN | — | — |
| D-F13 | — | — | 9.50.0* | — | D1 + D2 | F13 | — | NOT RUN | — | — |
| D-F14 | — | — | 9.50.0* | — | D1 + D2 | F14 | — | NOT RUN | — | — |
| D-F11-PURCHASE | — | — | 9.50.0* | — | D1 + D2 | Authorized complete checkout/order succeeds; see F11. | — | NOT RUN | — | — |
| D-F12-REG | — | — | 9.50.0* | — | D1 + D2 | Normal registration evidenced; see F12. | — | NOT RUN | — | — |
| D-F12-DEL | — | — | 9.50.0* | — | D1 + D2 | Authorized notification delivered and routed; see F12. | — | NOT RUN | — | — |
| D-F14-CRASH | — | — | 9.50.0* | — | D1 + D2 | Actual observed crash followed by successful recovery; see F14. | — | NOT RUN | — | — |
| AF-F01 | — | — | 9.50.0* | — | D1 + D2 + P1 | F01 | — | NOT RUN | — | — |
| AF-F02 | — | — | 9.50.0* | — | D1 + D2 + P1 | F02 | — | NOT RUN | — | — |
| AF-F03 | — | — | 9.50.0* | — | D1 + D2 + P1 | F03 | — | NOT RUN | — | — |
| AF-F04 | — | — | 9.50.0* | — | D1 + D2 + P1 | F04 | — | NOT RUN | — | — |
| AF-F05 | — | — | 9.50.0* | — | D1 + D2 + P1 | F05 | — | NOT RUN | — | — |
| AF-F06 | — | — | 9.50.0* | — | D1 + D2 + P1 | F06 | — | NOT RUN | — | — |
| AF-F07 | — | — | 9.50.0* | — | D1 + D2 + P1 | F07 | — | NOT RUN | — | — |
| AF-F08 | — | — | 9.50.0* | — | D1 + D2 + P1 | F08 | — | NOT RUN | — | — |
| AF-F09 | — | — | 9.50.0* | — | D1 + D2 + P1 | F09 | — | NOT RUN | — | — |
| AF-F10 | — | — | 9.50.0* | — | D1 + D2 + P1 | F10 | — | NOT RUN | — | — |
| AF-F11 | — | — | 9.50.0* | — | D1 + D2 + P1 | F11 | — | NOT RUN | — | — |
| AF-F12 | — | — | 9.50.0* | — | D1 + D2 + P1 | F12 | — | NOT RUN | — | — |
| AF-F13 | — | — | 9.50.0* | — | D1 + D2 + P1 | F13 | — | NOT RUN | — | — |
| AF-F14 | — | — | 9.50.0* | — | D1 + D2 + P1 | F14 | — | NOT RUN | — | — |
| AF-F11-PURCHASE | — | — | 9.50.0* | — | D1 + D2 + P1 | Authorized complete checkout/order succeeds; see F11. | — | NOT RUN | — | — |
| AF-F12-REG | — | — | 9.50.0* | — | D1 + D2 + P1 | Normal registration evidenced; see F12. | — | NOT RUN | — | — |
| AF-F12-DEL | — | — | 9.50.0* | — | D1 + D2 + P1 | Authorized notification delivered and routed; see F12. | — | NOT RUN | — | — |
| AF-F14-CRASH | — | — | 9.50.0* | — | D1 + D2 + P1 | Actual observed crash followed by successful recovery; see F14. | — | NOT RUN | — | — |
| BA-F01 | — | — | 9.50.0* | — | D1 + D2 + P2 | F01 | — | NOT RUN | — | — |
| BA-F02 | — | — | 9.50.0* | — | D1 + D2 + P2 | F02 | — | NOT RUN | — | — |
| BA-F03 | — | — | 9.50.0* | — | D1 + D2 + P2 | F03 | — | NOT RUN | — | — |
| BA-F04 | — | — | 9.50.0* | — | D1 + D2 + P2 | F04 | — | NOT RUN | — | — |
| BA-F05 | — | — | 9.50.0* | — | D1 + D2 + P2 | F05 | — | NOT RUN | — | — |
| BA-F06 | — | — | 9.50.0* | — | D1 + D2 + P2 | F06 | — | NOT RUN | — | — |
| BA-F07 | — | — | 9.50.0* | — | D1 + D2 + P2 | F07 | — | NOT RUN | — | — |
| BA-F08 | — | — | 9.50.0* | — | D1 + D2 + P2 | F08 | — | NOT RUN | — | — |
| BA-F09 | — | — | 9.50.0* | — | D1 + D2 + P2 | F09 | — | NOT RUN | — | — |
| BA-F10 | — | — | 9.50.0* | — | D1 + D2 + P2 | F10 | — | NOT RUN | — | — |
| BA-F11 | — | — | 9.50.0* | — | D1 + D2 + P2 | F11 | — | NOT RUN | — | — |
| BA-F12 | — | — | 9.50.0* | — | D1 + D2 + P2 | F12 | — | NOT RUN | — | — |
| BA-F13 | — | — | 9.50.0* | — | D1 + D2 + P2 | F13 | — | NOT RUN | — | — |
| BA-F14 | — | — | 9.50.0* | — | D1 + D2 + P2 | F14 | — | NOT RUN | — | — |
| BA-F11-PURCHASE | — | — | 9.50.0* | — | D1 + D2 + P2 | Authorized complete checkout/order succeeds; see F11. | — | NOT RUN | — | — |
| BA-F12-REG | — | — | 9.50.0* | — | D1 + D2 + P2 | Normal registration evidenced; see F12. | — | NOT RUN | — | — |
| BA-F12-DEL | — | — | 9.50.0* | — | D1 + D2 + P2 | Authorized notification delivered and routed; see F12. | — | NOT RUN | — | — |
| BA-F14-CRASH | — | — | 9.50.0* | — | D1 + D2 + P2 | Actual observed crash followed by successful recovery; see F14. | — | NOT RUN | — | — |
| EM-F01 | — | — | 9.50.0* | — | D1 + D2 + P3 | F01 | — | NOT RUN | — | — |
| EM-F02 | — | — | 9.50.0* | — | D1 + D2 + P3 | F02 | — | NOT RUN | — | — |
| EM-F03 | — | — | 9.50.0* | — | D1 + D2 + P3 | F03 | — | NOT RUN | — | — |
| EM-F04 | — | — | 9.50.0* | — | D1 + D2 + P3 | F04 | — | NOT RUN | — | — |
| EM-F05 | — | — | 9.50.0* | — | D1 + D2 + P3 | F05 | — | NOT RUN | — | — |
| EM-F06 | — | — | 9.50.0* | — | D1 + D2 + P3 | F06 | — | NOT RUN | — | — |
| EM-F07 | — | — | 9.50.0* | — | D1 + D2 + P3 | F07 | — | NOT RUN | — | — |
| EM-F08 | — | — | 9.50.0* | — | D1 + D2 + P3 | F08 | — | NOT RUN | — | — |
| EM-F09 | — | — | 9.50.0* | — | D1 + D2 + P3 | F09 | — | NOT RUN | — | — |
| EM-F10 | — | — | 9.50.0* | — | D1 + D2 + P3 | F10 | — | NOT RUN | — | — |
| EM-F11 | — | — | 9.50.0* | — | D1 + D2 + P3 | F11 | — | NOT RUN | — | — |
| EM-F12 | — | — | 9.50.0* | — | D1 + D2 + P3 | F12 | — | NOT RUN | — | — |
| EM-F13 | — | — | 9.50.0* | — | D1 + D2 + P3 | F13 | — | NOT RUN | — | — |
| EM-F14 | — | — | 9.50.0* | — | D1 + D2 + P3 | F14 | — | NOT RUN | — | — |
| EM-F11-PURCHASE | — | — | 9.50.0* | — | D1 + D2 + P3 | Authorized complete checkout/order succeeds; see F11. | — | NOT RUN | — | — |
| EM-F12-REG | — | — | 9.50.0* | — | D1 + D2 + P3 | Normal registration evidenced; see F12. | — | NOT RUN | — | — |
| EM-F12-DEL | — | — | 9.50.0* | — | D1 + D2 + P3 | Authorized notification delivered and routed; see F12. | — | NOT RUN | — | — |
| EM-F14-CRASH | — | — | 9.50.0* | — | D1 + D2 + P3 | Actual observed crash followed by successful recovery; see F14. | — | NOT RUN | — | — |
| FC-F01 | — | — | 9.50.0* | — | D1 + D2 + P4 | F01 | — | NOT RUN | — | — |
| FC-F02 | — | — | 9.50.0* | — | D1 + D2 + P4 | F02 | — | NOT RUN | — | — |
| FC-F03 | — | — | 9.50.0* | — | D1 + D2 + P4 | F03 | — | NOT RUN | — | — |
| FC-F04 | — | — | 9.50.0* | — | D1 + D2 + P4 | F04 | — | NOT RUN | — | — |
| FC-F05 | — | — | 9.50.0* | — | D1 + D2 + P4 | F05 | — | NOT RUN | — | — |
| FC-F06 | — | — | 9.50.0* | — | D1 + D2 + P4 | F06 | — | NOT RUN | — | — |
| FC-F07 | — | — | 9.50.0* | — | D1 + D2 + P4 | F07 | — | NOT RUN | — | — |
| FC-F08 | — | — | 9.50.0* | — | D1 + D2 + P4 | F08 | — | NOT RUN | — | — |
| FC-F09 | — | — | 9.50.0* | — | D1 + D2 + P4 | F09 | — | NOT RUN | — | — |
| FC-F10 | — | — | 9.50.0* | — | D1 + D2 + P4 | F10 | — | NOT RUN | — | — |
| FC-F11 | — | — | 9.50.0* | — | D1 + D2 + P4 | F11 | — | NOT RUN | — | — |
| FC-F12 | — | — | 9.50.0* | — | D1 + D2 + P4 | F12 | — | NOT RUN | — | — |
| FC-F13 | — | — | 9.50.0* | — | D1 + D2 + P4 | F13 | — | NOT RUN | — | — |
| FC-F14 | — | — | 9.50.0* | — | D1 + D2 + P4 | F14 | — | NOT RUN | — | — |
| FC-F11-PURCHASE | — | — | 9.50.0* | — | D1 + D2 + P4 | Authorized complete checkout/order succeeds; see F11. | — | NOT RUN | — | — |
| FC-F12-REG | — | — | 9.50.0* | — | D1 + D2 + P4 | Normal registration evidenced; see F12. | — | NOT RUN | — | — |
| FC-F12-DEL | — | — | 9.50.0* | — | D1 + D2 + P4 | Authorized notification delivered and routed; see F12. | — | NOT RUN | — | — |
| FC-F14-CRASH | — | — | 9.50.0* | — | D1 + D2 + P4 | Actual observed crash followed by successful recovery; see F14. | — | NOT RUN | — | — |
| MA-F01 | — | — | 9.50.0* | — | D1 + D2 + P5 | F01 | — | NOT RUN | — | — |
| MA-F02 | — | — | 9.50.0* | — | D1 + D2 + P5 | F02 | — | NOT RUN | — | — |
| MA-F03 | — | — | 9.50.0* | — | D1 + D2 + P5 | F03 | — | NOT RUN | — | — |
| MA-F04 | — | — | 9.50.0* | — | D1 + D2 + P5 | F04 | — | NOT RUN | — | — |
| MA-F05 | — | — | 9.50.0* | — | D1 + D2 + P5 | F05 | — | NOT RUN | — | — |
| MA-F06 | — | — | 9.50.0* | — | D1 + D2 + P5 | F06 | — | NOT RUN | — | — |
| MA-F07 | — | — | 9.50.0* | — | D1 + D2 + P5 | F07 | — | NOT RUN | — | — |
| MA-F08 | — | — | 9.50.0* | — | D1 + D2 + P5 | F08 | — | NOT RUN | — | — |
| MA-F09 | — | — | 9.50.0* | — | D1 + D2 + P5 | F09 | — | NOT RUN | — | — |
| MA-F10 | — | — | 9.50.0* | — | D1 + D2 + P5 | F10 | — | NOT RUN | — | — |
| MA-F11 | — | — | 9.50.0* | — | D1 + D2 + P5 | F11 | — | NOT RUN | — | — |
| MA-F12 | — | — | 9.50.0* | — | D1 + D2 + P5 | F12 | — | NOT RUN | — | — |
| MA-F13 | — | — | 9.50.0* | — | D1 + D2 + P5 | F13 | — | NOT RUN | — | — |
| MA-F14 | — | — | 9.50.0* | — | D1 + D2 + P5 | F14 | — | NOT RUN | — | — |
| MA-F11-PURCHASE | — | — | 9.50.0* | — | D1 + D2 + P5 | Authorized complete checkout/order succeeds; see F11. | — | NOT RUN | — | — |
| MA-F12-REG | — | — | 9.50.0* | — | D1 + D2 + P5 | Normal registration evidenced; see F12. | — | NOT RUN | — | — |
| MA-F12-DEL | — | — | 9.50.0* | — | D1 + D2 + P5 | Authorized notification delivered and routed; see F12. | — | NOT RUN | — | — |
| MA-F14-CRASH | — | — | 9.50.0* | — | D1 + D2 + P5 | Actual observed crash followed by successful recovery; see F14. | — | NOT RUN | — | — |
| AD-F01 | — | — | 9.50.0* | — | D1 + D2 + P6 | F01 | — | NOT RUN | — | — |
| AD-F02 | — | — | 9.50.0* | — | D1 + D2 + P6 | F02 | — | NOT RUN | — | — |
| AD-F03 | — | — | 9.50.0* | — | D1 + D2 + P6 | F03 | — | NOT RUN | — | — |
| AD-F04 | — | — | 9.50.0* | — | D1 + D2 + P6 | F04 | — | NOT RUN | — | — |
| AD-F05 | — | — | 9.50.0* | — | D1 + D2 + P6 | F05 | — | NOT RUN | — | — |
| AD-F06 | — | — | 9.50.0* | — | D1 + D2 + P6 | F06 | — | NOT RUN | — | — |
| AD-F07 | — | — | 9.50.0* | — | D1 + D2 + P6 | F07 | — | NOT RUN | — | — |
| AD-F08 | — | — | 9.50.0* | — | D1 + D2 + P6 | F08 | — | NOT RUN | — | — |
| AD-F09 | — | — | 9.50.0* | — | D1 + D2 + P6 | F09 | — | NOT RUN | — | — |
| AD-F10 | — | — | 9.50.0* | — | D1 + D2 + P6 | F10 | — | NOT RUN | — | — |
| AD-F11 | — | — | 9.50.0* | — | D1 + D2 + P6 | F11 | — | NOT RUN | — | — |
| AD-F12 | — | — | 9.50.0* | — | D1 + D2 + P6 | F12 | — | NOT RUN | — | — |
| AD-F13 | — | — | 9.50.0* | — | D1 + D2 + P6 | F13 | — | NOT RUN | — | — |
| AD-F14 | — | — | 9.50.0* | — | D1 + D2 + P6 | F14 | — | NOT RUN | — | — |
| AD-F11-PURCHASE | — | — | 9.50.0* | — | D1 + D2 + P6 | Authorized complete checkout/order succeeds; see F11. | — | NOT RUN | — | — |
| AD-F12-REG | — | — | 9.50.0* | — | D1 + D2 + P6 | Normal registration evidenced; see F12. | — | NOT RUN | — | — |
| AD-F12-DEL | — | — | 9.50.0* | — | D1 + D2 + P6 | Authorized notification delivered and routed; see F12. | — | NOT RUN | — | — |
| AD-F14-CRASH | — | — | 9.50.0* | — | D1 + D2 + P6 | Actual observed crash followed by successful recovery; see F14. | — | NOT RUN | — | — |
| AN-F01 | — | — | 9.50.0* | — | D1 + D2 + P7 | F01 | — | NOT RUN | — | — |
| AN-F02 | — | — | 9.50.0* | — | D1 + D2 + P7 | F02 | — | NOT RUN | — | — |
| AN-F03 | — | — | 9.50.0* | — | D1 + D2 + P7 | F03 | — | NOT RUN | — | — |
| AN-F04 | — | — | 9.50.0* | — | D1 + D2 + P7 | F04 | — | NOT RUN | — | — |
| AN-F05 | — | — | 9.50.0* | — | D1 + D2 + P7 | F05 | — | NOT RUN | — | — |
| AN-F06 | — | — | 9.50.0* | — | D1 + D2 + P7 | F06 | — | NOT RUN | — | — |
| AN-F07 | — | — | 9.50.0* | — | D1 + D2 + P7 | F07 | — | NOT RUN | — | — |
| AN-F08 | — | — | 9.50.0* | — | D1 + D2 + P7 | F08 | — | NOT RUN | — | — |
| AN-F09 | — | — | 9.50.0* | — | D1 + D2 + P7 | F09 | — | NOT RUN | — | — |
| AN-F10 | — | — | 9.50.0* | — | D1 + D2 + P7 | F10 | — | NOT RUN | — | — |
| AN-F11 | — | — | 9.50.0* | — | D1 + D2 + P7 | F11 | — | NOT RUN | — | — |
| AN-F12 | — | — | 9.50.0* | — | D1 + D2 + P7 | F12 | — | NOT RUN | — | — |
| AN-F13 | — | — | 9.50.0* | — | D1 + D2 + P7 | F13 | — | NOT RUN | — | — |
| AN-F14 | — | — | 9.50.0* | — | D1 + D2 + P7 | F14 | — | NOT RUN | — | — |
| AN-F11-PURCHASE | — | — | 9.50.0* | — | D1 + D2 + P7 | Authorized complete checkout/order succeeds; see F11. | — | NOT RUN | — | — |
| AN-F12-REG | — | — | 9.50.0* | — | D1 + D2 + P7 | Normal registration evidenced; see F12. | — | NOT RUN | — | — |
| AN-F12-DEL | — | — | 9.50.0* | — | D1 + D2 + P7 | Authorized notification delivered and routed; see F12. | — | NOT RUN | — | — |
| AN-F14-CRASH | — | — | 9.50.0* | — | D1 + D2 + P7 | Actual observed crash followed by successful recovery; see F14. | — | NOT RUN | — | — |
| GM-F01 | — | — | 9.50.0* | — | D1 + D2 + P8 | F01 | — | NOT RUN | — | — |
| GM-F02 | — | — | 9.50.0* | — | D1 + D2 + P8 | F02 | — | NOT RUN | — | — |
| GM-F03 | — | — | 9.50.0* | — | D1 + D2 + P8 | F03 | — | NOT RUN | — | — |
| GM-F04 | — | — | 9.50.0* | — | D1 + D2 + P8 | F04 | — | NOT RUN | — | — |
| GM-F05 | — | — | 9.50.0* | — | D1 + D2 + P8 | F05 | — | NOT RUN | — | — |
| GM-F06 | — | — | 9.50.0* | — | D1 + D2 + P8 | F06 | — | NOT RUN | — | — |
| GM-F07 | — | — | 9.50.0* | — | D1 + D2 + P8 | F07 | — | NOT RUN | — | — |
| GM-F08 | — | — | 9.50.0* | — | D1 + D2 + P8 | F08 | — | NOT RUN | — | — |
| GM-F09 | — | — | 9.50.0* | — | D1 + D2 + P8 | F09 | — | NOT RUN | — | — |
| GM-F10 | — | — | 9.50.0* | — | D1 + D2 + P8 | F10 | — | NOT RUN | — | — |
| GM-F11 | — | — | 9.50.0* | — | D1 + D2 + P8 | F11 | — | NOT RUN | — | — |
| GM-F12 | — | — | 9.50.0* | — | D1 + D2 + P8 | F12 | — | NOT RUN | — | — |
| GM-F13 | — | — | 9.50.0* | — | D1 + D2 + P8 | F13 | — | NOT RUN | — | — |
| GM-F14 | — | — | 9.50.0* | — | D1 + D2 + P8 | F14 | — | NOT RUN | — | — |
| GM-F11-PURCHASE | — | — | 9.50.0* | — | D1 + D2 + P8 | Authorized complete checkout/order succeeds; see F11. | — | NOT RUN | — | — |
| GM-F12-REG | — | — | 9.50.0* | — | D1 + D2 + P8 | Normal registration evidenced; see F12. | — | NOT RUN | — | — |
| GM-F12-DEL | — | — | 9.50.0* | — | D1 + D2 + P8 | Authorized notification delivered and routed; see F12. | — | NOT RUN | — | — |
| GM-F14-CRASH | — | — | 9.50.0* | — | D1 + D2 + P8 | Actual observed crash followed by successful recovery; see F14. | — | NOT RUN | — | — |
| T-D1 | — | — | 9.50.0* | — | D1 + D2 | T-D1 | — | NOT RUN | — | — |
| T-D2 | — | — | 9.50.0* | — | D1 + D2 | T-D2 | — | NOT RUN | — | — |
| T-P1 | — | — | 9.50.0* | — | D1 + D2 + P1 | T-P1 | — | NOT RUN | — | — |
| T-P2 | — | — | 9.50.0* | — | D1 + D2 + P2 | T-P2 | — | NOT RUN | — | — |
| T-P3 | — | — | 9.50.0* | — | D1 + D2 + P3 | T-P3 | — | NOT RUN | — | — |
| T-P4 | — | — | 9.50.0* | — | D1 + D2 + P4 | T-P4 | — | NOT RUN | — | — |
| T-P5 | — | — | 9.50.0* | — | D1 + D2 + P5 | T-P5 | — | NOT RUN | — | — |
| T-P6 | — | — | 9.50.0* | — | D1 + D2 + P6 | T-P6 | — | NOT RUN | — | — |
| T-P7 | — | — | 9.50.0* | — | D1 + D2 + P7 | T-P7 | — | NOT RUN | — | — |
| T-P8 | — | — | 9.50.0* | — | D1 + D2 + P8 | T-P8 | — | NOT RUN | — | — |
| N-O | — | — | 9.50.0* | — | None | N-O | — | NOT RUN | — | — |
| N-D | — | — | 9.50.0* | — | D1 + D2 | N-D | — | NOT RUN | — | — |
| N-AF | — | — | 9.50.0* | — | D1 + D2 + P1 | N-AF | — | NOT RUN | — | — |
| N-BA | — | — | 9.50.0* | — | D1 + D2 + P2 | N-BA | — | NOT RUN | — | — |
| N-EM | — | — | 9.50.0* | — | D1 + D2 + P3 | N-EM | — | NOT RUN | — | — |
| N-FC | — | — | 9.50.0* | — | D1 + D2 + P4 | N-FC | — | NOT RUN | — | — |
| N-MA | — | — | 9.50.0* | — | D1 + D2 + P5 | N-MA | — | NOT RUN | — | — |
| N-AD | — | — | 9.50.0* | — | D1 + D2 + P6 | N-AD | — | NOT RUN | — | — |
| N-AN | — | — | 9.50.0* | — | D1 + D2 + P7 | N-AN | — | NOT RUN | — | — |
| N-GM | — | — | 9.50.0* | — | D1 + D2 + P8 | N-GM | — | NOT RUN | — | — |

### Triage and reporting

For each FAIL/BLOCKED, record reproducibility, first affected configuration, exact patch selection, smallest reproducible steps, baseline result, sanitized error/log reference, device and bundle identity, functional/privacy impact and next safe action. Recheck an affected baseline on the same device; isolate only one changed variable at a time. Do not retry by bypassing security controls. Preserve expected trade-offs as explicit defects/limitations rather than hiding them.

Report counts per configuration and device for PASS, FAIL, BLOCKED and NOT RUN (including subchecks). Identify any unverified Manager download identity, upgrade path, account-dependent flows, checkout completion, push delivery, crash recovery and network attribution. Do not declare runtime compatibility or privacy success from build CI, a static check or a partial matrix. No experimental flag, patch default, compatibility target or release workflow is changed by this procedure; any later change requires separate review and actual evidence.

