#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
B=${BT:-${ANDROID_HOME:-}/build-tools/35.0.0}
JAR=${AJAR:-${ANDROID_HOME:-}/platforms/android-35/android.jar}
MODE=${1:---release}
case "$MODE" in
    --release|--test|--test-baseline) ;;
    *) echo "Usage: bash tools/android.sh [--release|--test|--test-baseline]" >&2; exit 2;;
esac
if [[ "$MODE" = --release ]]; then
    KEY=${JABAR_KEYSTORE:-../jabar-signing/release.p12}
    PASS=${JABAR_PASSWORD_FILE:-../jabar-signing/pass}
    if [[ ! -s "$KEY" || ! -s "$PASS" ]]; then
        echo 'Kunci rilis tidak tersedia. Gunakan kunci asli. Pembuatan rilis dihentikan.' >&2; exit 1
    fi
fi
D=$(mktemp -d)
mkdir -p "$D/classes" "$D/dex" "$D/assets" build
MANIFEST=android/AndroidManifest.xml
if [[ "$MODE" = --test-baseline ]]; then
    python3 - "$D/AndroidManifest.xml" <<'PYTHON'
import re,sys,pathlib
m=pathlib.Path("android/AndroidManifest.xml").read_text()
pathlib.Path(sys.argv[1]).write_text(re.sub(r'android:versionCode="([0-9]+)"',lambda match:'android:versionCode="%d"'%(int(match[1])-1),m))
PYTHON
    MANIFEST="$D/AndroidManifest.xml"
fi
cp ui/index.html android/hashes.txt android/greeting.mp3 android/profile.bin "$D/assets/"
if [[ -n "${ECJ:-}" ]]; then
  java -jar "$ECJ" -proc:none -1.8 -classpath "$JAR" -d "$D/classes" android/src/id/jabar/asisten/*.java
else
  javac --release 8 -cp "$JAR" -d "$D/classes" android/src/id/jabar/asisten/*.java
fi
"$B/d8" --lib "$JAR" --min-api 26 --output "$D/dex" "$D"/classes/id/jabar/asisten/*.class
"$B/aapt2" compile --dir android/res -o "$D/res.zip"
"$B/aapt2" link -I "$JAR" --manifest "$MANIFEST" -A "$D/assets" -o "$D/dex/app.apk" "$D/res.zip"
(cd "$D/dex"; python3 -c 'import zipfile; zipfile.ZipFile("app.apk","a").write("classes.dex")')
"$B/zipalign" -f 4 "$D/dex/app.apk" "$D/aligned.apk"
if [[ "$MODE" = --release ]]; then
    "$B/apksigner" sign --ks "$KEY" --ks-key-alias jabar-release --ks-pass "file:$PASS" --out "$D/release.apk" "$D/aligned.apk"
    bash tools/verify-release.sh "$D/release.apk"
    cp "$D/release.apk" distribution/JabarAsisten.apk
    echo "Signed and verified distribution/JabarAsisten.apk"
else
    KEY=build/debug.jks
    if [[ ! -f "$KEY" ]]; then
        keytool -genkeypair -keystore "$KEY" -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=ID"
    fi
    OUT=build/test.apk
    if [[ "$MODE" = --test-baseline ]]; then OUT=build/baseline.apk; fi
    "$B/apksigner" sign --ks "$KEY" --ks-pass pass:android --out "$OUT" "$D/aligned.apk"
    "$B/apksigner" verify "$OUT"
fi
