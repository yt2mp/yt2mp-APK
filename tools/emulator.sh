#!/usr/bin/env bash
# Starts the test emulator, installs the debug APK and launches the app.
#
# -gpu host is deliberate: swiftshader_indirect died with "bad color buffer
# handle" mid-session. Window position comes from
# ~/.android/emulator-ui-settings.ini, since this emulator build rejects
# -window-x/-window-y as unknown options.
#
# Usage: tools/emulator.sh [avd-name]

set -euo pipefail

AVD="${1:-yt2mp_test}"
SDK="${ANDROID_HOME:-$LOCALAPPDATA/Android/Sdk}"
EMU="$SDK/emulator/emulator.exe"
ADB="$SDK/platform-tools/adb.exe"
APK="app/build/outputs/apk/debug/app-debug.apk"

if ! "$EMU" -list-avds | grep -qx "$AVD"; then
  echo "No AVD called '$AVD'. Available:"
  "$EMU" -list-avds
  exit 1
fi

echo "Starting $AVD…"
"$EMU" -avd "$AVD" \
  -no-snapshot -no-boot-anim \
  -gpu host \
  -memory 2048 &

echo "Waiting for boot…"
"$ADB" wait-for-device
until [ "$("$ADB" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r\n ')" = "1" ]; do
  sleep 3
done

if [ -f "$APK" ]; then
  echo "Installing…"
  "$ADB" install -r "$APK"
  "$ADB" shell am start -n com.albis.yt2mp/.MainActivity
else
  echo "No debug APK yet — run ./gradlew :app:assembleDebug first."
fi

echo "Ready. Screenshot with:"
echo "  $ADB exec-out screencap -p > shot.png"
