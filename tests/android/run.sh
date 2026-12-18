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
adb install --no-incremental -r build/JabarAsisten.apk
adb install --no-incremental -r build/check.apk
adb shell am start -W -n id.jabar.asisten/.MainActivity
sleep 4
adb shell pidof id.jabar.asisten
for phase in choose restore; do
  adb shell am force-stop id.jabar.asisten
  adb shell am instrument -w -e phase "$phase" id.jabar.asisten.check/.Check | tee "build/$phase.log"
  grep -F "status=JABAR_OK" "build/$phase.log"
done
