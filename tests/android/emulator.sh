#!/usr/bin/env bash
# For an ephemeral GitHub-hosted Ubuntu runner.
set -euo pipefail
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
image="system-images;android-30;google_apis;x86_64"
sdkmanager "emulator" "platform-tools" "$image"
if [[ -e /dev/kvm && ! -w /dev/kvm ]]; then
    sudo chgrp "$(id -gn)" /dev/kvm
    sudo chmod g+rw /dev/kvm
fi
export ANDROID_USER_HOME="$RUNNER_TEMP/android-user"
export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"
mkdir -p "$ANDROID_AVD_HOME"
avd="$ANDROID_AVD_HOME/jabar11.avd"
avdmanager create avd --force --name jabar11 --package "$image" --device pixel_2 --path "$avd" <<<no
test -f "$avd/config.ini"
printf 'avd.ini.encoding=UTF-8\npath=%s\ntarget=android-30\n' "$avd" >"$ANDROID_AVD_HOME/jabar11.ini"
emulator -list-avds
adb start-server
emulator -avd jabar11 -no-window -no-boot-anim -no-audio -no-snapshot -gpu swiftshader -feature -Vulkan -camera-back none -camera-front none >build/emulator.log 2>&1 &
pid=$!
trap 'kill "$pid" 2>/dev/null || true' EXIT
for attempt in {1..150}; do
    if ! kill -0 "$pid" 2>/dev/null; then tail -40 build/emulator.log; exit 1; fi
    if [[ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ]]; then
        adb shell wm dismiss-keyguard
        sleep 5
        bash tests/android/run.sh
        exit 0
    fi
    sleep 2
done
tail -40 build/emulator.log
exit 1
