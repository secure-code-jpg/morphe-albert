package local.privacy.ah.ads

import app.morphe.patcher.patch.*
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import org.w3c.dom.Document

internal val adCompatibility = Compatibility(
    name = "Albert Heijn",
    packageName = "com.icemobile.albertheijn",
    apkFileType = ApkFileType.XAPK_REQUIRED,
    signatures = setOf("8635e5cd6e4e61bf18446d3ca78e25c115b35ad9916c2b6f87e8a8be7a82891c"),
    targets = listOf(AppTarget(version = "9.50.0", versionCode = 1808940890,
        isExperimental = true, minSdk = 32)),
)

internal fun Document.verifyAdManifest() {
    val root = documentElement
    val android = "http://schemas.android.com/apk/res/android"
    if (root.tagName != "manifest" ||
        root.getAttribute("package") != "com.icemobile.albertheijn" ||
        root.getAttributeNS(android, "versionName") != "9.50.0" ||
        root.getAttributeNS(android, "versionCode") != "1808940890" ||
        root.getElementsByTagName("application").length != 1)
        throw PatchException("Unexpected manifest for advertisement patches")
}

internal fun Method.matchesAdMethod(
    methodName: String, params: String, returns: String,
    flags: Int, registers: Int, codeUnits: Int,
): Boolean = name == methodName && parameterTypes.joinToString("") == params &&
    returnType == returns && accessFlags == flags &&
    implementation?.let { impl ->
        impl.registerCount == registers &&
            impl.instructions.sumOf { it.codeUnits } == codeUnits
    } == true

internal fun Method.callsAdMethod(
    owner: String, methodName: String, params: String, returns: String,
): Boolean = implementation?.instructions?.any {
    val ref = (it as? ReferenceInstruction)?.reference as? MethodReference
    ref != null && ref.definingClass == owner && ref.name == methodName &&
        ref.parameterTypes.joinToString("") == params && ref.returnType == returns
} == true

internal fun Method.hasAdString(value: String): Boolean =
    implementation?.instructions?.any {
        ((it as? ReferenceInstruction)?.reference as? StringReference)?.string == value
    } == true

// This is the app's own success-with-empty-list result, not null or an error.
// v0 and v1 are local registers in every verified target.
internal val emptyAdSuccess = """
    new-instance v0, Lu1b;
    sget-object v1, Lr7b;->b:Lr7b;
    invoke-direct {v0, v1}, Lu1b;-><init>(Ljava/lang/Object;)V
    return-object v0
""".trimIndent()

internal fun verifyAdResultTypes(success: com.android.tools.smali.dexlib2.iface.ClassDef,
    emptyList: com.android.tools.smali.dexlib2.iface.ClassDef) {
    if (success.superclass != "Lv1b;" ||
        success.methods.count {
            it.matchesAdMethod("<init>", "Ljava/lang/Object;", "V", 65537, 2, 6)
        } != 1 ||
        success.fields.count {
            it.name == "a" && it.type == "Ljava/lang/Object;" && it.accessFlags == 17
        } != 1 ||
        "Ljava/util/List;" !in emptyList.interfaces ||
        emptyList.fields.count {
            it.name == "b" && it.type == "Lr7b;" && it.accessFlags == 25
        } != 1 ||
        emptyList.methods.count {
            it.matchesAdMethod("<clinit>", "", "V", 65544, 1, 8)
        } != 1)
        throw PatchException("Advertisement empty-result types changed")
}
