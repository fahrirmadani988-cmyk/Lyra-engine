#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
B=${BT:-${ANDROID_HOME:-}/build-tools/35.0.0}
APK=${1:-distribution/JabarAsisten.apk}
INFO=$("$B/apksigner" verify --print-certs "$APK")
DIGEST=$(printf '%s\n' "$INFO" | awk '/certificate SHA-256 digest:/{print $NF}')
[[ "$DIGEST" =~ ^[0-9a-f]{64}$ && "$DIGEST" = "$(cat distribution/certificate.sha256)" ]] || {
    echo 'Sertifikat rilis berubah. Pembaruan ditolak.' >&2; exit 1;
}
META=$("$B/aapt2" dump badging "$APK")
XML=$("$B/aapt2" dump xmltree "$APK" --file AndroidManifest.xml)
if grep -Eq 'BIND_DEVICE_ADMIN|DEVICE_ADMIN_ENABLED|BIND_ACCESSIBILITY_SERVICE' <<<"$XML"; then
    echo 'Unexpected privileged service' >&2; exit 1
fi
python3 - "$APK" "${2:-}" "$META" <<'PYTHON'
import pathlib,sys,re,zipfile,xml.etree.ElementTree as ET
pkg='id.jabar.asisten.stable'
meta=sys.argv[3]
manifest=ET.parse('android/AndroidManifest.xml').getroot()
android='{http://schemas.android.com/apk/res/android}'
code=manifest.get(android+'versionCode')
name=manifest.get(android+'versionName')
if not meta.startswith(f"package: name='{pkg}' versionCode='{code}' versionName='{name}'"):
    raise SystemExit('Unexpected package or version')
print(pkg,'v'+name,'versionCode',code)
with zipfile.ZipFile(sys.argv[1]) as apk:
    for path in ['ui/index.html','android/hashes.txt','android/greeting.mp3','android/profile.bin']:
        if apk.read('assets/'+path.split('/')[-1])!=pathlib.Path(path).read_bytes():
            raise SystemExit('Outdated asset '+path)
    if sys.argv[2]:
        def contents(z):
            return {n:z.read(n) for n in z.namelist() if not n.startswith('META-INF/')}
        with zipfile.ZipFile(sys.argv[2]) as rebuilt:
            a,b=contents(apk),contents(rebuilt)
            diffs=[n for n in set(a)|set(b) if a.get(n)!=b.get(n)]
            if diffs:raise SystemExit('Rebuild mismatch: '+str(diffs))
        print('Verified compiled classes, manifest, resources and assets')
PYTHON
