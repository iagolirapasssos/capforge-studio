#!/usr/bin/env bash
# Runs the Computer Vision test app on an emulator and checks what it logged:
# the text and the QR code in the picture must be read, and the face and label
# results must come back, all without a server.
set -x
PKG=appinventor.ai_capforge.VisionTest
APK=$(ls apk/out/*.apk | head -1)
adb install -r "$APK"
adb logcat -c
adb shell am start -n $PKG/.Screen1
sleep 45
adb logcat -d > logcat.txt
grep -E "CAPFORGE_VISION" logcat.txt
adb exec-out screencap -p > screen.png
if grep -q "FATAL EXCEPTION" logcat.txt; then grep -A30 "FATAL EXCEPTION" logcat.txt | head -60; echo "::error::The app crashed"; exit 1; fi
fail=0
grep -q "CAPFORGE_VISION text .*CAPFORGE" logcat.txt || { echo "::error::The text was not read"; fail=1; }
grep -q "CAPFORGE_VISION codes .*capforge.example" logcat.txt || { echo "::error::The QR code was not read"; fail=1; }
grep -q "CAPFORGE_VISION faces " logcat.txt || { echo "::error::No face result"; fail=1; }
grep -q "CAPFORGE_VISION labels " logcat.txt || { echo "::error::No label result"; fail=1; }
exit $fail
