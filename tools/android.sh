#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
B=${BT:-${ANDROID_HOME:-}/build-tools/35.0.0}
JAR=${AJAR:-${ANDROID_HOME:-}/platforms/android-35/android.jar}
D=$(mktemp -d)
mkdir -p "$D/classes" "$D/dex" "$D/assets" build
cp ui/index.html android/hashes.txt android/greeting.mp3 android/profile.bin "$D/assets/"
if [[ -n "${ECJ:-}" ]]; then
  java -jar "$ECJ" -proc:none -1.8 -classpath "$JAR" -d "$D/classes" android/src/id/jabar/asisten/*.java
else
  javac --release 8 -cp "$JAR" -d "$D/classes" android/src/id/jabar/asisten/*.java
fi
"$B/d8" --lib "$JAR" --min-api 26 --output "$D/dex" "$D"/classes/id/jabar/asisten/*.class
"$B/aapt2" compile --dir android/res -o "$D/res.zip"
"$B/aapt2" link -I "$JAR" --manifest android/AndroidManifest.xml -A "$D/assets" -o "$D/dex/app.apk" "$D/res.zip"
(cd "$D/dex"; python3 -c 'import zipfile; zipfile.ZipFile("app.apk","a").write("classes.dex")')
"$B/zipalign" -f 4 "$D/dex/app.apk" "$D/aligned.apk"
KEY=${DEBUG_KEY:-build/debug.jks}
if [[ ! -f "$KEY" ]]; then
 keytool -genkeypair -keystore "$KEY" -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=ID"
fi
"$B/apksigner" sign --ks "$KEY" --ks-pass pass:android --out build/JabarAsisten.apk "$D/aligned.apk"
"$B/apksigner" verify --verbose build/JabarAsisten.apk
