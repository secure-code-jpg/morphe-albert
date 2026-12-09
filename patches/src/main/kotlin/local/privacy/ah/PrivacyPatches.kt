package local.privacy.ah

import app.morphe.patcher.patch.*
import app.morphe.patcher.util.returnEarly
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import org.w3c.dom.Document
import org.w3c.dom.Element

private const val PACKAGE = "com.icemobile.albertheijn"
private const val VERSION = "9.50.0"
private const val VERSION_CODE = "1808940890"
private const val ANDROID = "http://schemas.android.com/apk/res/android"
private val compatibility = Compatibility(
    name = "Albert Heijn",
    packageName = PACKAGE,
    apkFileType = ApkFileType.XAPK_REQUIRED,
    signatures = setOf("8635e5cd6e4e61bf18446d3ca78e25c115b35ad9916c2b6f87e8a8be7a82891c"),
    targets = listOf(AppTarget(version = VERSION, versionCode = 1808940890,
        isExperimental = true, minSdk = 32)),
)

private data class Target(val owner: String, val name: String,
    val params: String, val returns: String, val flags: Int, val registers: Int, val codeUnits: Int, val returnTrue: Boolean)

private fun com.android.tools.smali.dexlib2.iface.Method.matches(target: Target): Boolean =
    name == target.name && returnType == target.returns &&
        parameterTypes.joinToString("") == target.params && accessFlags == target.flags &&
        implementation?.let { impl ->
            impl.registerCount == target.registers &&
                impl.instructions.sumOf { it.codeUnits } == target.codeUnits
        } == true

private fun resolveTargets(targets: List<Target>) = targets.map { target ->
    val matches = mutableClassDefBy(target.owner).methods.filter { it.matches(target) }
    if (matches.size != 1)
        throw PatchException("Missing or ambiguous target: ${target.owner}->${target.name}(${target.params})")
    target to matches.single()
}

// Fail on missing or ambiguous exact signatures. No wildcard package deletion.
private fun Document.verifyTarget(): Element {
    val root = documentElement
    if (root.tagName != "manifest" || root.getAttribute("package") != PACKAGE ||
        root.getAttributeNS(ANDROID, "versionName") != VERSION ||
        root.getAttributeNS(ANDROID, "versionCode") != VERSION_CODE)
        throw PatchException("Unexpected APK. Only Albert Heijn 9.50.0 (1808940890) is targeted.")
    val apps = root.getElementsByTagName("application")
    if (apps.length != 1) throw PatchException("Expected one application element")
    return apps.item(0) as Element
}

private fun Element.direct(tag: String): List<Element> =
    (0 until childNodes.length).mapNotNull { childNodes.item(it) as? Element }
        .filter { it.tagName == tag }

private fun Element.setMetadata(key: String, value: Boolean) {
    val found = direct("meta-data").filter { it.getAttributeNS(ANDROID, "name") == key }
    if (found.size > 1) throw PatchException("Duplicate metadata: $key")
    val node = found.singleOrNull() ?: ownerDocument.createElement("meta-data").also {
        it.setAttributeNS(ANDROID, "android:name", key)
        appendChild(it)
    }
    node.removeAttributeNS(ANDROID, "resource")
    node.setAttributeNS(ANDROID, "android:value", value.toString())
}

private val appsflyerTargets = listOf(
    Target("Lcom/appsflyer/internal/AFa1tSDK;", "isStopped", "", "Z", 17, 3, 45, true),
    Target("Lcom/appsflyer/internal/AFa1tSDK;", "logAdRevenue", "Lcom/appsflyer/AFAdRevenueData;Ljava/util/Map;", "V", 17, 4, 117, false),
    Target("Lcom/appsflyer/internal/AFa1tSDK;", "logEvent", "Landroid/content/Context;Ljava/lang/String;Ljava/util/Map;", "V", 17, 5, 21, false),
    Target("Lcom/appsflyer/internal/AFa1tSDK;", "logEvent", "Landroid/content/Context;Ljava/lang/String;Ljava/util/Map;Lcom/appsflyer/attribution/AppsFlyerRequestListener;", "V", 17, 11, 208, false),
    Target("Lcom/appsflyer/internal/AFa1tSDK;", "logLocation", "Landroid/content/Context;DD", "V", 17, 9, 62, false),
    Target("Lcom/appsflyer/internal/AFa1tSDK;", "logSession", "Landroid/content/Context;", "V", 17, 5, 53, false),
    Target("Lcom/appsflyer/internal/AFa1tSDK;", "sendPushNotificationData", "Landroid/app/Activity;", "V", 17, 20, 415, false),
    Target("Lcom/appsflyer/internal/AFa1tSDK;", "setCustomerIdAndLogSession", "Ljava/lang/String;Landroid/content/Context;", "V", 17, 7, 149, false),
    Target("Lcom/appsflyer/internal/AFa1tSDK;", "setCustomerUserId", "Ljava/lang/String;", "V", 17, 4, 82, false),
    Target("Lcom/appsflyer/internal/AFa1tSDK;", "setPhoneNumber", "Ljava/lang/String;", "V", 17, 4, 29, false),
    Target("Lcom/appsflyer/internal/AFa1tSDK;", "setUserEmails", "Lcom/appsflyer/AppsFlyerProperties\$EmailsCryptType;[Ljava/lang/String;", "V", 145, 9, 141, false),
    Target("Lcom/appsflyer/internal/AFa1tSDK;", "setUserEmails", "[Ljava/lang/String;", "V", 145, 4, 35, false),
    Target("Lcom/appsflyer/internal/AFa1tSDK;", "start", "Landroid/content/Context;", "V", 17, 4, 18, false),
    Target("Lcom/appsflyer/internal/AFa1tSDK;", "start", "Landroid/content/Context;Ljava/lang/String;", "V", 17, 4, 18, false),
    Target("Lcom/appsflyer/internal/AFa1tSDK;", "start", "Landroid/content/Context;Ljava/lang/String;Lcom/appsflyer/attribution/AppsFlyerRequestListener;", "V", 17, 12, 300, false),
    Target("Lcom/appsflyer/internal/AFa1tSDK;", "updateServerUninstallToken", "Landroid/content/Context;Ljava/lang/String;", "V", 17, 9, 140, false),
    Target("Lcom/appsflyer/MultipleInstallBroadcastReceiver;", "onReceive", "Landroid/content/Context;Landroid/content/Intent;", "V", 1, 11, 201, false),
    Target("Lcom/appsflyer/internal/AFa1tSDK;", "setAdditionalData", "Ljava/util/Map;", "V", 17, 4, 18, false),
    Target("Lcom/appsflyer/internal/AFa1tSDK;", "setAndroidIdData", "Ljava/lang/String;", "V", 17, 4, 18, false),
    Target("Lcom/appsflyer/internal/AFa1tSDK;", "setImeiData", "Ljava/lang/String;", "V", 17, 5, 65, false),
    Target("Lcom/appsflyer/internal/AFa1tSDK;", "setInstallId", "Ljava/lang/String;", "V", 17, 5, 129, false),
)

private val batchTargets = listOf(
    Target("Lcom/batch/android/Batch;", "isOptedOut", "Landroid/content/Context;", "Z", 9, 2, 18, true),
    Target("Lcom/batch/android/Batch;", "optIn", "Landroid/content/Context;", "V", 9, 2, 16, false),
    Target("Lcom/batch/android/Batch;", "start", "Ljava/lang/String;", "V", 9, 4, 14, false),
    Target("Lcom/batch/android/Batch\$Profile;", "trackEvent", "Ljava/lang/String;", "V", 9, 3, 9, false),
    Target("Lcom/batch/android/Batch\$Profile;", "trackEvent", "Ljava/lang/String;Lcom/batch/android/BatchEventAttributes;", "V", 9, 3, 8, false),
    Target("Lcom/batch/android/Batch\$Profile;", "trackLocation", "Landroid/location/Location;", "V", 9, 2, 8, false),
)

private val embraceTargets = listOf(
    Target("Lio/embrace/android/embracesdk/Embrace;", "addBreadcrumb", "Ljava/lang/String;", "V", 1, 2, 9, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "logException", "Ljava/lang/Throwable;Lio/embrace/android/embracesdk/Severity;Ljava/util/Map;Ljava/lang/String;", "V", 1, 5, 15, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "logMessage", "Ljava/lang/String;Lio/embrace/android/embracesdk/Severity;Ljava/util/Map;", "V", 1, 4, 15, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "logMessage", "Ljava/lang/String;Lio/embrace/android/embracesdk/Severity;Ljava/util/Map;Ljava/lang/String;Ljava/lang/String;", "V", 1, 6, 21, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "logMessage", "Ljava/lang/String;Lio/embrace/android/embracesdk/Severity;Ljava/util/Map;[B", "V", 1, 5, 18, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "recordNetworkRequest", "Lio/embrace/android/embracesdk/network/EmbraceNetworkRequest;", "V", 1, 2, 9, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "setUserEmail", "Ljava/lang/String;", "V", 1, 2, 6, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "setUserIdentifier", "Ljava/lang/String;", "V", 1, 2, 6, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "setUsername", "Ljava/lang/String;", "V", 1, 2, 6, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "start", "Landroid/content/Context;", "V", 1, 2, 9, false),
    Target("Lio/embrace/android/embracesdk/internal/instrumentation/bytecode/AutoSdkInitializationBytecodeEntrypoint;", "onCreate", "Landroid/app/Application;", "V", 25, 2, 9, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "addLoadTraceAttribute", "Landroid/app/Activity;Ljava/lang/String;Ljava/lang/String;", "V", 1, 4, 15, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "addLoadTraceChildSpan", "Landroid/app/Activity;Ljava/lang/String;JJ", "V", 1, 7, 12, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "addLoadTraceChildSpan", "Landroid/app/Activity;Ljava/lang/String;JJLjava/util/Map;Ljava/util/List;Lio/embrace/android/embracesdk/spans/ErrorCode;", "V", 1, 10, 18, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "addLogRecordExporter", "Lgbi;", "V", 1, 2, 9, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "addLogRecordProcessor", "Ljbi;", "V", 1, 2, 9, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "addSpanExporter", "Lqsu;", "V", 1, 2, 9, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "addSpanProcessor", "Lktu;", "V", 1, 2, 9, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "addStartupTraceAttribute", "Ljava/lang/String;Ljava/lang/String;", "V", 1, 3, 12, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "addStartupTraceChildSpan", "Ljava/lang/String;JJ", "V", 1, 6, 9, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "addStartupTraceChildSpan", "Ljava/lang/String;JJLjava/util/Map;Ljava/util/List;Lio/embrace/android/embracesdk/spans/ErrorCode;", "V", 1, 9, 15, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "addUserPersona", "Ljava/lang/String;", "V", 1, 2, 9, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "logCustomStacktrace", "[Ljava/lang/StackTraceElement;Lio/embrace/android/embracesdk/Severity;Ljava/util/Map;Ljava/lang/String;", "V", 1, 5, 15, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "logError", "Ljava/lang/String;", "V", 1, 2, 9, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "logInfo", "Ljava/lang/String;", "V", 1, 2, 9, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "logPushNotification", "Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/Integer;Ljava/lang/Integer;Ljava/lang/Boolean;Ljava/lang/Boolean;", "V", 1, 9, 6, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "logWarning", "Ljava/lang/String;", "V", 1, 2, 9, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "setResourceAttribute", "Ljava/lang/String;Ljava/lang/String;", "V", 1, 3, 12, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "trackExperiment", "Ljava/lang/String;Ljava/lang/String;Ljava/lang/Long;", "V", 1, 4, 9, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "trackExperiments", "Ljava/util/List;", "V", 1, 2, 9, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "trackFeatureFlag", "Ljava/lang/String;Ljava/lang/String;Ljava/lang/Long;", "V", 1, 4, 9, false),
    Target("Lio/embrace/android/embracesdk/Embrace;", "trackFeatureFlags", "Ljava/util/List;", "V", 1, 2, 9, false),
)

private val firebaseTargets = listOf(
    Target("Lcom/google/firebase/analytics/FirebaseAnalytics;", "setCurrentScreen", "Landroid/app/Activity;Ljava/lang/String;Ljava/lang/String;", "V", 1, 5, 18, false),
)

private val trackingPermissions = setOf(
    "com.google.android.gms.permission.AD_ID",
    "android.permission.ACCESS_ADSERVICES_ATTRIBUTION",
    "android.permission.ACCESS_ADSERVICES_AD_ID",
    "android.permission.AD_SERVICES_CONFIG",
    "com.google.android.finsky.permission.BIND_GET_INSTALL_REFERRER_SERVICE",
)

val removeAdvertisingIdentifiersPatch = patch(
    name = "Remove advertising identifier permissions",
    description = "Removes five advertising/attribution permissions, not all identifiers.",
    default = true,
) {
    compatibleWith(compatibility)
    execute {
        document("AndroidManifest.xml").use { doc ->
            doc.verifyTarget()
            val root = doc.documentElement
            val nodes = root.direct("uses-permission").filter {
                it.getAttributeNS(ANDROID, "name") in trackingPermissions
            }
            if (nodes.size != trackingPermissions.size ||
                nodes.map { it.getAttributeNS(ANDROID, "name") }.toSet() != trackingPermissions)
                throw PatchException("Advertising permission inventory changed")
            nodes.forEach { root.removeChild(it) }
        }
    }
}

val firebasePrivacyPatch = patch(
    name = "Disable Firebase collection defaults",
    description = "Sets analytics/performance deactivation flags, disables crash/session defaults and screen reporting.",
    default = true,
) {
    compatibleWith(compatibility)
    execute {
        document("AndroidManifest.xml").use { doc -> doc.verifyTarget() }
        // Resolve every method before changing any method in this patch.
        val resolved = resolveTargets(firebaseTargets)
        resolved.forEach { (target, method) ->
            if (target.returnTrue) method.returnEarly(true) else method.returnEarly()
        }

        document("AndroidManifest.xml").use { doc ->
            val app = doc.verifyTarget()
            app.setMetadata("firebase_analytics_collection_enabled", false)
            app.setMetadata("firebase_analytics_collection_deactivated", true)
            app.setMetadata("google_analytics_adid_collection_enabled", false)
            app.setMetadata("google_analytics_automatic_screen_reporting_enabled", false)
            app.setMetadata("google_analytics_deferred_deep_link_enabled", false)
            app.setMetadata("firebase_crashlytics_collection_enabled", false)
            app.setMetadata("firebase_performance_collection_enabled", false)
            app.setMetadata("firebase_performance_collection_deactivated", true)
            app.setMetadata("firebase_sessions_enabled", false)
        }

    }
}

val appsflyerPrivacyPatch = patch(
    name = "Suppress AppsFlyer tracking entry points",
    description = "Stops selected attribution and event methods. Deep-link and callback behaviour may change.",
    default = false,
) {
    compatibleWith(compatibility)
    execute {
        document("AndroidManifest.xml").use { doc -> doc.verifyTarget() }
        // Resolve every method before changing any method in this patch.
        val resolved = resolveTargets(appsflyerTargets)
        resolved.forEach { (target, method) ->
            if (target.returnTrue) method.returnEarly(true) else method.returnEarly()
        }

    }
}

val batchPrivacyPatch = patch(
    name = "Keep Batch opted out",
    description = "Blocks explicit opt-in and start and reports opted-out status. May affect personalised notifications.",
    default = false,
) {
    compatibleWith(compatibility)
    execute {
        document("AndroidManifest.xml").use { doc -> doc.verifyTarget() }
        // Resolve every method before changing any method in this patch.
        val resolved = resolveTargets(batchTargets)
        resolved.forEach { (target, method) ->
            if (target.returnTrue) method.returnEarly(true) else method.returnEarly()
        }

        document("AndroidManifest.xml").use { doc ->
            val app = doc.verifyTarget()
            app.setMetadata("batch_opted_out_by_default", true)
        }

    }
}

val embracePrivacyPatch = patch(
    name = "Suppress Embrace startup and telemetry",
    description = "Blocks selected startup and reporting methods. Native/Flutter paths are not covered.",
    default = false,
) {
    compatibleWith(compatibility)
    execute {
        document("AndroidManifest.xml").use { doc -> doc.verifyTarget() }
        // Resolve every method before changing any method in this patch.
        val resolved = resolveTargets(embraceTargets)
        resolved.forEach { (target, method) ->
            if (target.returnTrue) method.returnEarly(true) else method.returnEarly()
        }

    }
}

val disableFcmAutoInitPatch = patch(
    name = "Disable Firebase Messaging automatic initialization",
    description = "Disables automatic FCM registration by default. Push may stop; explicit registration is not blocked.",
    default = false,
) {
    compatibleWith(compatibility)
    execute {
        document("AndroidManifest.xml").use { doc ->
            val app = doc.verifyTarget()
            app.setMetadata("firebase_messaging_auto_init_enabled", false)
        }
    }
}

private val mapsAttributionTargets = listOf(
    Target("Lcom/google/maps/android/utils/attribution/AttributionIdInitializer;", "create", "Landroid/content/Context;", "V", 1, 2, 9, false),
)

private val ahAdsTargets = listOf(
    Target("Lnl/ah/appie/framework/analytics/ads/UrlTrackableAdsEventWorker;", "c", "Lkotlin/coroutines/Continuation;", "Ljava/lang/Object;", 17, 19, 357, false),
)

private val ahAnalyticsTargets = listOf(
    Target("Lnl/ah/appie/framework/analytics/serveranalytics/domain/AnalyticsWorker;", "c", "Lkotlin/coroutines/Continuation;", "Ljava/lang/Object;", 17, 9, 163, false),
)

val mapsAttributionPrivacyPatch = patch(
    name = "Disable Google Maps library attribution initializer",
    description = "Suppresses the Maps utility attribution initializer, not Maps itself.",
    default = false,
) {
    compatibleWith(compatibility)
    execute {
        document("AndroidManifest.xml").use { doc -> doc.verifyTarget() }
        val resolved = resolveTargets(mapsAttributionTargets)
        resolved.forEach { (_, method) -> method.returnEarly() }
    }
}

val ahAdsPrivacyPatch = patch(
    name = "Suppress AH ad tracking worker",
    description = "Returns the original WorkManager success type without running the ad URL tracking worker. Existing queued data may remain.",
    default = false,
) {
    compatibleWith(compatibility)
    execute {
        document("AndroidManifest.xml").use { doc -> doc.verifyTarget() }
        val resolved = resolveTargets(ahAdsTargets)
        val factory = classDefBy("Lj3i;").methods.filter { method ->
            method.name == "a" && method.parameterTypes.isEmpty() &&
                method.returnType == "Li3i;" && method.accessFlags == 9 &&
                method.implementation?.let { impl ->
                    impl.registerCount == 2 && impl.instructions.sumOf { it.codeUnits } == 8
                } == true
        }
        if (factory.size != 1) throw PatchException("WorkManager success factory changed")
        resolved.forEach { (_, method) ->
            method.addInstructions(0, """
                invoke-static {}, Lj3i;->a()Li3i;
                move-result-object v0
                return-object v0
            """.trimIndent())
        }
    }
}

val ahAnalyticsPrivacyPatch = patch(
    name = "Suppress AH analytics upload worker",
    description = "Skips the analytics upload job. May affect consent event delivery or cause queued data to accumulate.",
    default = false,
) {
    compatibleWith(compatibility)
    execute {
        document("AndroidManifest.xml").use { doc -> doc.verifyTarget() }
        val resolved = resolveTargets(ahAnalyticsTargets)
        val factory = classDefBy("Lj3i;").methods.filter { method ->
            method.name == "a" && method.parameterTypes.isEmpty() &&
                method.returnType == "Li3i;" && method.accessFlags == 9 &&
                method.implementation?.let { impl ->
                    impl.registerCount == 2 && impl.instructions.sumOf { it.codeUnits } == 8
                } == true
        }
        if (factory.size != 1) throw PatchException("WorkManager success factory changed")
        resolved.forEach { (_, method) ->
            method.addInstructions(0, """
                invoke-static {}, Lj3i;->a()Li3i;
                move-result-object v0
                return-object v0
            """.trimIndent())
        }
    }
}

val disableGoogleMeasurementComponentsPatch = patch(
    name = "Disable Google measurement background components",
    description = "Disables three measurement-only Android components. In-process collection paths may remain.",
    default = false,
) {
    compatibleWith(compatibility)
    execute {
        document("AndroidManifest.xml").use { doc ->
            val app = doc.verifyTarget()
            val components = listOf(
                "receiver" to "com.google.android.gms.measurement.AppMeasurementReceiver",
                "service" to "com.google.android.gms.measurement.AppMeasurementService",
                "service" to "com.google.android.gms.measurement.AppMeasurementJobService",
            ).map { (tag, name) ->
                val matches = app.direct(tag).filter { it.getAttributeNS(ANDROID, "name") == name }
                if (matches.size != 1) throw PatchException("Measurement component changed: $name")
                matches.single()
            }
            components.forEach { it.setAttributeNS(ANDROID, "android:enabled", "false") }
        }
    }
}
