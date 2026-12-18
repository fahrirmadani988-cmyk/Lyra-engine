"""Refuse a release whose Android identity, version or signing certificate regressed."""
import pathlib
import re
import subprocess
import sys
import xml.etree.ElementTree as ET

def parse(data):
    root = ET.fromstring(data)
    ns = "{http://schemas.android.com/apk/res/android}"
    return (root.get("package"), int(root.get(ns+"versionCode")), "v"+root.get(ns+"versionName"))

tag = sys.argv[1]
manifest = "android/AndroidManifest.xml"
pin = "distribution/certificate.sha256"
package, code, name = parse(pathlib.Path(manifest).read_bytes())
if not re.fullmatch(r"v\d+\.\d+\.\d+", tag) or tag != name or package != "id.jabar.asisten.stable":
    raise SystemExit("Unexpected tag, version or Android package")
for earlier in subprocess.check_output(["git","tag","--list","v*"], text=True).splitlines():
    if earlier == tag:
        continue
    revision = subprocess.run(["git","show",earlier+":"+manifest],capture_output=True)
    if revision.returncode:
        continue
    old_package, old_code, _ = parse(revision.stdout)
    if package != old_package:
        continue
    if code <= old_code:
        raise SystemExit("versionCode must increase after "+earlier)
    if subprocess.check_output(["git","show",earlier+":"+pin]).strip() != pathlib.Path(pin).read_bytes().strip():
        raise SystemExit("Signing certificate changed after "+earlier)
print("Version and signer history verified for",tag)
