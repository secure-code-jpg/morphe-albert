// Host-only test template. Run via test-manifest-dom.py; not part of the patch bundle.
import org.w3c.dom.Document
import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import java.io.StringReader
import java.io.StringWriter
import org.xml.sax.InputSource

private class PatchException(message: String): RuntimeException(message)
// INSERT_PRODUCTION

private fun parse(xml: String): Document = DocumentBuilderFactory.newInstance().apply {
    isNamespaceAware = true
    setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
    setFeature("http://xml.org/sax/features/external-general-entities", false)
    setFeature("http://xml.org/sax/features/external-parameter-entities", false)
    isExpandEntityReferences = false
}.newDocumentBuilder().parse(InputSource(StringReader(xml)))
private fun serialize(doc: Document): String = StringWriter().also { TransformerFactory.newInstance().newTransformer().transform(DOMSource(doc), StreamResult(it)) }.toString()
private fun copy(doc: Document) = parse(serialize(doc))
private fun Element.named(tag: String, name: String) = direct(tag).filter { it.getAttributeNS(ANDROID, "name") == name }
private fun expectReject(doc: Document, patch: (Document)->Unit) {
    val before = copy(doc)
    try { patch(doc); error("Expected PatchException") } catch (e: PatchException) { }
    check(before.isEqualNode(copy(doc))) { "Rejected input mutated" }
}
fun main(args: Array<String>) {
    val original = parse(java.io.File(args[0]).readText())
    val ops = listOf(::ads, ::firebase, ::batch, ::fcm, ::measurement)
    val allowedPermissions = setOf("com.google.android.gms.permission.AD_ID", "android.permission.ACCESS_ADSERVICES_ATTRIBUTION", "android.permission.ACCESS_ADSERVICES_AD_ID", "android.permission.AD_SERVICES_CONFIG", "com.google.android.finsky.permission.BIND_GET_INSTALL_REFERRER_SERVICE")
    val flags = listOf("firebase_analytics_collection_enabled" to false, "firebase_analytics_collection_deactivated" to true, "google_analytics_adid_collection_enabled" to false, "google_analytics_automatic_screen_reporting_enabled" to false, "google_analytics_deferred_deep_link_enabled" to false, "firebase_crashlytics_collection_enabled" to false, "firebase_performance_collection_enabled" to false, "firebase_performance_collection_deactivated" to true, "firebase_sessions_enabled" to false)
    val components = listOf("receiver" to "AppMeasurementReceiver","service" to "AppMeasurementService","service" to "AppMeasurementJobService")
    for (mask in 0..31) {
        val actual = copy(original); val baseline = copy(original)
        ops.forEachIndexed { i, op -> if (mask and (1 shl i) != 0) op(actual) }
        val app = actual.verifyTarget(); val baseApp = baseline.verifyTarget()
        check(copy(actual).isEqualNode(copy(copy(actual))))
        if (mask and 1 != 0) for (name in allowedPermissions) {
            check(actual.documentElement.named("uses-permission", name).isEmpty())
            baseline.documentElement.removeChild(baseline.documentElement.named("uses-permission", name).single())
        }
        val selected = (if(mask and 2 != 0) flags else emptyList()) + (if(mask and 4 != 0) listOf("batch_opted_out_by_default" to true) else emptyList()) + (if(mask and 8 != 0) listOf("firebase_messaging_auto_init_enabled" to false) else emptyList())
        for ((key, value) in selected) {
            val node = app.named("meta-data", key).single()
            check(node.getAttributeNS(ANDROID,"value") == value.toString() && !node.hasAttributeNS(ANDROID,"resource"))
            val old = baseApp.named("meta-data", key).singleOrNull()
            if(old == null) { check(node.attributes.length == 2 && !node.hasChildNodes()); app.removeChild(node) }
            else { node.removeAttributeNS(ANDROID,"value"); old.removeAttributeNS(ANDROID,"value"); old.removeAttributeNS(ANDROID,"resource") }
        }
        if(mask and 16 != 0) for ((tag,name) in components) {
            val n = "com.google.android.gms.measurement.$name"; val node = app.named(tag,n).single()
            check(node.getAttributeNS(ANDROID,"enabled") == "false")
            node.removeAttributeNS(ANDROID,"enabled"); baseApp.named(tag,n).single().removeAttributeNS(ANDROID,"enabled")
        }
        check(copy(actual).isEqualNode(copy(baseline))) { "Unexpected mutation for mask $mask" }
    }
    println("PASS: 32 combinations, full DOM allow-list comparison and XML roundtrip")
    var negatives=0
    for(op in ops) {
        for(attr in listOf("package","versionName","versionCode")) for (missing in listOf(false,true)) {
            val d=copy(original); val root=d.documentElement
            if(attr=="package") { if(missing) root.removeAttribute(attr) else root.setAttribute(attr,"wrong") }
            else { if(missing) root.removeAttributeNS(ANDROID,attr) else root.setAttributeNS(ANDROID,"android:$attr","wrong") }
            expectReject(d,op); negatives++
        }
        for(duplicate in listOf(false,true)) { val d=copy(original); val app=d.verifyTarget(); if(duplicate) d.documentElement.appendChild(app.cloneNode(true)) else d.documentElement.removeChild(app); expectReject(d,op); negatives++ }
    }
    for(name in allowedPermissions) for(duplicate in listOf(false,true)) { val d=copy(original); val r=d.documentElement; val node=r.named("uses-permission",name).single(); if(duplicate) r.appendChild(node.cloneNode(true)) else r.removeChild(node); expectReject(d,::ads); negatives++ }
    for((tag,name) in components) for(duplicate in listOf(false,true)) { val d=copy(original); val app=d.verifyTarget(); val node=app.named(tag,"com.google.android.gms.measurement.$name").single(); if(duplicate) app.appendChild(node.cloneNode(true)) else app.removeChild(node); expectReject(d,::measurement); negatives++ }
    for((key,op) in listOf("firebase_analytics_collection_enabled" to ::firebase,"batch_opted_out_by_default" to ::batch,"firebase_messaging_auto_init_enabled" to ::fcm)) { val d=copy(original); val app=d.verifyTarget(); repeat(2) { val n=d.createElement("meta-data");n.setAttributeNS(ANDROID,"android:name",key);app.appendChild(n) };expectReject(d,op); negatives++ }
    println("PASS: $negatives malformed-input rejection/no-mutation cases")
    var defects=0
    val d=copy(original); val app=d.verifyTarget(); repeat(2) { val n=d.createElement("meta-data"); n.setAttributeNS(ANDROID,"android:name","firebase_sessions_enabled");app.appendChild(n) }
    val before=copy(d)
    var rejected=false
    try { firebase(d) } catch (e: PatchException) { rejected=true }
    if(!rejected || !before.isEqualNode(copy(d))) { println("FAIL: late Firebase duplicate is not rejected atomically"); defects++ }
    val nested=copy(original); val root=nested.documentElement; val nestedApp=nested.verifyTarget(); val holder=nested.createElement("unexpected")
    root.removeChild(nestedApp); holder.appendChild(nestedApp); root.appendChild(holder)
    try { nested.verifyTarget(); println("FAIL: nested application accepted"); defects++ } catch (e: PatchException) { }
    val resource=copy(original); val n=resource.verifyTarget().named("meta-data","batch_opted_out_by_default").single()
    n.removeAttributeNS(ANDROID,"value"); n.setAttributeNS(ANDROID,"android:resource","@bool/example"); batch(resource)
    check(!n.hasAttributeNS(ANDROID,"resource") && n.getAttributeNS(ANDROID,"value")=="true")
    println("PASS: resource-backed metadata converted to a single boolean value")
    if(defects != 0) error("$defects manifest validation defects")
}
