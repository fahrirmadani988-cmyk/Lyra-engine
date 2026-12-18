#!/usr/bin/env bash
set -euo pipefail
test "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" = 30
adb shell input keyevent 82
adb install -r build/JabarAsisten.apk
adb install -r build/check.apk
for phase in choose restore; do
  adb shell am force-stop id.jabar.asisten
  adb shell am instrument -w -e phase "$phase" id.jabar.asisten.check/.Check | tee "build/$phase.log"
  grep -F "status=JABAR_OK" "build/$phase.log"
done
