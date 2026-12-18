#!/usr/bin/env bash
set -euo pipefail
test "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" = 30
diagnose(){
    adb logcat -b crash -d | tail -100
    adb logcat -d -s JabarCheck chromium | tail -50
    adb logcat -d -s AndroidRuntime chromium WebViewFactory ActivityTaskManager ActivityManager | tail -110
}
trap diagnose ERR
adb shell input keyevent 82
pkg=id.jabar.asisten.stable
legacy=id.jabar.asisten
component="$pkg/id.jabar.asisten.MainActivity"
# A real legacy release with an incompatible debug certificate stays installed.
curl --retry 3 -fsSL https://github.com/fahrirmadani988-cmyk/Lyra-engine/releases/download/v1.3.0/JabarAsisten.apk -o build/old.apk
echo '498dcb1305c9ea906b95d5510140e1b5501c60e72442e3eae5204374e64c5f27  build/old.apk' | sha256sum -c -
adb install --no-incremental build/old.apk
adb install --no-incremental build/baseline.apk
adb install --no-incremental build/check.apk
adb shell am start -W -n "$component"
sleep 4
adb shell pidof "$pkg"
for phase in choose restore; do
  adb shell am force-stop "$pkg"
  if [[ $phase = restore ]]; then
    adb install --no-incremental -r build/test.apk
  fi
  adb shell am instrument -w -e phase "$phase" id.jabar.asisten.check/.Check | tee "build/$phase.log"
  grep -F "status=JABAR_OK" "build/$phase.log"
done
echo "Update kept app preferences"
adb uninstall id.jabar.asisten.check
adb uninstall "$pkg"
# Now exercise the exact signed APK to be published.
curl --retry 3 -fsSL https://github.com/fahrirmadani988-cmyk/Lyra-engine/releases/download/v1.4.0/JabarAsisten.apk -o build/stable14.apk
echo '2f6ed1bc0bcadad8a765b5f92dc8e010730638dde3e08c1d0188281f03efc083  build/stable14.apk' | sha256sum -c -
adb install --no-incremental build/stable14.apk
adb install --no-incremental -r distribution/JabarAsisten.apk
adb shell am start -W -n "$component"
sleep 4
adb shell pidof "$pkg"
adb shell pm path "$legacy" | grep -F 'package:'
echo "Legacy and release APK coexist"
adb install --no-incremental -r distribution/JabarAsisten.apk
adb uninstall "$pkg"
if adb shell pm list packages | tr -d '\r' | grep -Fx "package:$pkg"; then exit 1; fi
adb shell pm path "$legacy" | grep -F 'package:'
adb uninstall "$legacy"
echo "Release uninstall verified"
