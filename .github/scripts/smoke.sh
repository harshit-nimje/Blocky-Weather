#!/usr/bin/env bash
# Installs the minified release APK and checks that it starts twice without crashing.
# The second start reads the forecast cached by the first, which exercises Moshi under R8.
set -euo pipefail
PKG=com.aistudio.gridcast.vkmqrx
ls -l app/build/outputs/apk/release/
adb install app/build/outputs/apk/release/*.apk
adb logcat -c
for run in 1 2; do
  adb shell am start -W -n "$PKG/com.example.MainActivity"
  sleep 25
  if ! adb shell pidof "$PKG" >/dev/null || adb logcat -d | grep -q "FATAL EXCEPTION"; then
    echo "App crashed on run $run"
    adb logcat -d | grep -A40 "FATAL EXCEPTION" || adb logcat -d | tail -100
    exit 1
  fi
  echo "Run $run: app is alive"
  adb shell uiautomator dump /sdcard/ui.xml && adb shell cat /sdcard/ui.xml | grep -o 'text="[^"]\+"' | head -30 || echo "UI dump unavailable"
  adb shell am force-stop "$PKG"
done
adb logcat -d | grep -E "JsonDataException|JsonEncodingException|NoSuchFieldException|ClassNotFoundException.*com\.example" && exit 1 || echo "No serialization errors in logcat"
