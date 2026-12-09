# Manifest validation — Agent 8

Audited main commit 33727c6a183ca303fa373ad207531bd9347bf75f7a7b092c05636943c4333a9a, PrivacyPatches.kt blob 1ca734801ea0e2cb88bc7bdb258038bce65f5035b6f006ac58bfada5cbd9eaee. Original user-supplied XAPK: com.icemobile.albertheijn, 9.50.0, 1808940890. Base binary manifest SHA-256 ca2476732fa9a5d6e3b1bc4ceef5fdddd1330ae1610c990f8232f05f0acd5274. ARM64 and mdpi split manifests were also inspected; neither contains the target permissions or measurement components. The versionName guard rejects those split manifests. No original APK, manifest dump or API keys committed.

## Exact mutation allow-list

| Patch | Changes |
| --- | --- |
| removeAdvertisingIdentifiersPatch | Remove root uses-permission nodes for com.google.android.gms.permission.AD_ID, android.permission.ACCESS_ADSERVICES_ATTRIBUTION, android.permission.ACCESS_ADSERVICES_AD_ID, android.permission.AD_SERVICES_CONFIG, com.google.android.finsky.permission.BIND_GET_INSTALL_REFERRER_SERVICE |
| firebasePrivacyPatch | Set application metadata firebase_analytics_collection_enabled=false, firebase_analytics_collection_deactivated=true, google_analytics_adid_collection_enabled=false, google_analytics_automatic_screen_reporting_enabled=false, google_analytics_deferred_deep_link_enabled=false, firebase_crashlytics_collection_enabled=false, firebase_performance_collection_enabled=false, firebase_performance_collection_deactivated=true, firebase_sessions_enabled=false |
| batchPrivacyPatch | Set application metadata batch_opted_out_by_default=true |
| disableFcmAutoInitPatch | Set application metadata firebase_messaging_auto_init_enabled=false |
| disableGoogleMeasurementComponentsPatch | Set android:enabled=false on com.google.android.gms.measurement.AppMeasurementReceiver (receiver), AppMeasurementService and AppMeasurementJobService (services); no removals |

The other five privacy patches read the manifest for version validation only. All five permission targets and three component targets occur exactly once in the original. Original metadata already contains batch_opted_out_by_default=true, firebase_analytics_collection_enabled=false and google_analytics_automatic_screen_reporting_enabled=false; eight requested flags are absent. With all five patches applied, 27 permissions become 22, 133 application components remain 133, and 17 application-level metadata entries become 25. All three measurement components originally have enabled=true; exported=false and the JobService binding permission stay unchanged. POST_NOTIFICATIONS, CAMERA, RECORD_AUDIO, network, location, FCM receive permission, activities, providers, intent filters, service permissions, unrelated attributes and metadata remain unchanged in the DOM test.

## Executed evidence

Original binary XML decoded locally using a small binary XML reader, preserving namespace-qualified attributes and ordered elements. A host Kotlin/JDK 21 harness ran verbatim copies of the production DOM helpers and mutation bodies with a local PatchException stand-in. All 32 combinations of the five manifest mutations passed full remaining-DOM comparison after removing/normalizing only allowed differences. All outputs serialized and reparsed. This is XML well-formedness, not Android package-manager validation. 59 rejection cases passed without mutation: wrong/missing package, versionName or versionCode; missing/duplicate application; missing/duplicate each target permission and component; duplicate first Firebase, Batch and FCM metadata. Missing optional metadata is inserted, existing resource-backed metadata is converted to a boolean value and android:resource removed. Original APK and both splits were not modified.

Two failing cases reproduced:
1. Firebase metadata writes are sequential: duplicate firebase_sessions_enabled throws only after earlier flags have been written. The exception does not make the DOM transactional; Morphe rollback and DEX transaction behavior remain unverified. Preflight every requested metadata key before mutating any DOM nodes or bytecode.
2. verifyTarget uses getElementsByTagName("application"), counting descendants, so a sole nested application under an unexpected element is accepted. Require exactly one direct application child and reject additional nested application elements.

The new host-only test runner extracts the current production DOM code and fails on unexpected source layout/inventory. Run with Python 3, JDK and kotlinc and a namespace-preserving decoded ORIGINAL base manifest: python3 tools/test-manifest-dom.py /path/to/decoded/AndroidManifest.xml. It reports defects as a nonzero exit. The equivalent standalone harness was executed locally; the repository extraction wrapper itself has not been executed locally against the checked-out repository. Do not treat this host audit as a Morphe integration test.

## NOT RUN

Morphe build/application, aapt2 Android resource compilation, binary manifest validation after patching, APK signing/installation, permission behavior, split packaging, runtime notification and component behavior. No Android SDK/device, Gradle dependency cache or network access was available locally. These checks remain necessary before release. Validate the actual produced APK manifest against the original, including all split manifests, and install on a supported Android device. No production source, generated metadata or workflows changed by this audit.
