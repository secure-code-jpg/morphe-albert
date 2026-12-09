package local.privacy.ah

import app.morphe.patcher.patch.*
import org.w3c.dom.Document

// Kept independent of the private helpers in PrivacyPatches.kt.
internal val uiCompatibility = Compatibility(
    name = "Albert Heijn",
    packageName = "com.icemobile.albertheijn",
    apkFileType = ApkFileType.XAPK_REQUIRED,
    targets = listOf(AppTarget(version = "9.50.0", versionCode = 1808940890,
        isExperimental = true, minSdk = 32)),
)

internal fun Document.verifyUiTarget() {
    val root = documentElement
    val android = "http://schemas.android.com/apk/res/android"
    if (root.tagName != "manifest" ||
        root.getAttribute("package") != "com.icemobile.albertheijn" ||
        root.getAttributeNS(android, "versionName") != "9.50.0" ||
        root.getAttributeNS(android, "versionCode") != "1808940890" ||
        root.getElementsByTagName("application").length != 1)
        throw PatchException("Unexpected APK for experimental UI patches")
}
