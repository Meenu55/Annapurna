#!/usr/bin/env bash
set -euo pipefail
pkg=io.github.shashanks1011.annapurna.debug
mkdir -p pantry-output
adb wait-for-device
adb shell svc power stayon true
adb shell locksettings set-disabled true || true
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell input keyevent KEYCODE_HOME
# Let Quickstep finish its first launch before installing and starting tests.
sleep 20
adb shell settings put secure show_ime_with_hard_keyboard 0
adb shell settings put global heads_up_notifications_enabled 0
adb install -r -t app/build/outputs/apk/debug/*.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/*.apk
result=0
for lang in en hi mr; do
  out=pantry-output/$lang
  mkdir -p "$out"
  adb shell cmd statusbar collapse
  adb shell pm clear "$pkg"
  adb shell pm grant "$pkg" android.permission.POST_NOTIFICATIONS
  adb shell am instrument -w -e class com.example.annapurna.PantryCaptureTest -e pantryLang "$lang" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/test.txt" || result=1
  if ! grep -q 'OK (1 test)' "$out/test.txt"; then
    result=1
    adb exec-out screencap -p > "$out/diagnostic.png"
  fi
  for shot in 00-before 01-editor 02-low-stock 03-notification; do
    adb exec-out run-as "$pkg" cat "files/$shot.png" > "$out/$shot.png" || result=1
    if ! file "$out/$shot.png" | grep -q 'PNG image'; then
      echo "Missing $lang $shot"
      rm -f "$out/$shot.png"
      result=1
    fi
  done
done
exit "$result"
