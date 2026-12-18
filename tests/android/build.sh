#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
B=${BT:-${ANDROID_HOME:-}/build-tools/35.0.0}
J=${AJAR:-${ANDROID_HOME:-}/platforms/android-35/android.jar}
D=$(mktemp -d)
mkdir -p "$D/classes" "$D/dex"
if [[ -n "${ECJ:-}" ]]; then
    java -jar "$ECJ" -proc:none -1.8 -classpath "$J" -d "$D/classes" tests/android/Check.java
else
    javac --release 8 -cp "$J" -d "$D/classes" tests/android/Check.java
fi
"$B/d8" --lib "$J" --min-api 26 --output "$D/dex" "$D"/classes/id/jabar/asisten/check/*.class
"$B/aapt2" link -I "$J" --manifest tests/android/AndroidManifest.xml -o "$D/dex/check.apk"
(cd "$D/dex"; python3 -c 'import zipfile; zipfile.ZipFile("check.apk","a").write("classes.dex")')
"$B/zipalign" -f 4 "$D/dex/check.apk" "$D/test.apk"
"$B/apksigner" sign --ks build/debug.jks --ks-pass pass:android --out build/check.apk "$D/test.apk"
"$B/apksigner" verify build/check.apk
