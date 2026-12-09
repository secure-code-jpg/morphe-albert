#!/usr/bin/env python3
"""Run the manifest-only JVM audit against decoded original manifest XML.

Extracts the production DOM code, not a separate Python implementation.
Requires JDK, kotlinc and Python 3. Never writes to the APK or input XML.
"""
import pathlib
import re
import subprocess
import sys
import tempfile

root = pathlib.Path(__file__).resolve().parents[1]
source = (root / "patches/src/main/kotlin/local/privacy/ah/PrivacyPatches.kt").read_text()
template = (root / "tools/ManifestDomAudit.kt").read_text()
names = {
    "removeAdvertisingIdentifiersPatch": "ads",
    "firebasePrivacyPatch": "firebase",
    "batchPrivacyPatch": "batch",
    "disableFcmAutoInitPatch": "fcm",
    "disableGoogleMeasurementComponentsPatch": "measurement",
}
if len(sys.argv) != 2:
    sys.exit("Usage: python3 tools/test-manifest-dom.py /path/to/decoded/AndroidManifest.xml")
manifest = pathlib.Path(sys.argv[1]).resolve(strict=True)

def between(start, end):
    return source.split(start, 1)[1].split(end, 1)[0]

constants = "\n".join(re.findall(r'^private const val (?:PACKAGE|VERSION|VERSION_CODE|ANDROID) = "[^"]+"$', source, re.M))
if len(constants.splitlines()) != 4:
    sys.exit("Manifest constants changed; review extractor")
helpers = "private fun Document.verifyTarget" + between("private fun Document.verifyTarget", "private val appsflyerTargets")
permissions = "private val trackingPermissions" + between("private val trackingPermissions", "val removeAdvertisingIdentifiersPatch")
sections = re.split(r'^val (\w+) = patch\(', source, flags=re.M)
patches = dict(zip(sections[1::2], sections[2::2]))
bodies = []
seen = set()
for name, section in patches.items():
    blocks = re.findall(r'document\("AndroidManifest\.xml"\)\.use \{ doc ->\n(.*?)\n        \}', section, re.S)
    if not blocks:
        continue
    if name not in names or len(blocks) != 1:
        sys.exit("Unexpected manifest mutation block: " + name)
    seen.add(name)
    bodies.append("private fun " + names[name] + "(doc: Document) {\n" + blocks[0] + "\n}")
if seen != set(names) or source.count('document("AndroidManifest.xml")') != 12:
    sys.exit("Manifest inventory changed; review extractor")
if template.count("// INSERT_PRODUCTION") != 1:
    sys.exit("Missing test template marker")
code = template.replace("// INSERT_PRODUCTION", "\n".join([constants, helpers, permissions, *bodies]))
with tempfile.TemporaryDirectory(prefix="ah-manifest-audit-") as d:
    src = pathlib.Path(d) / "Audit.kt"
    jar = pathlib.Path(d) / "audit.jar"
    src.write_text(code)
    subprocess.run(["kotlinc", str(src), "-include-runtime", "-d", str(jar)], check=True)
    sys.exit(subprocess.run(["java", "-jar", str(jar), str(manifest)]).returncode)
