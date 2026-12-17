#!/usr/bin/env bash
# Runs the billing test app on an emulator with Google Play and prints what it
# logged. Without a Google account, Play Billing answers with an error code;
# the check is that the component connects or reports that error, and the app
# does not crash.
set -x
PKG=appinventor.ai_capforge.BillingTest
APK=$(ls apk/out/*.apk | head -1)
adb install -r "$APK"
adb logcat -c
adb shell am start -n $PKG/.Screen1
sleep 60
adb logcat -d > logcat.txt
grep -E "CAPFORGE_BILLING" logcat.txt
grep -iE "BillingClient|billingclient" logcat.txt | tail -40
adb exec-out screencap -p > screen.png
if grep -q "FATAL EXCEPTION" logcat.txt; then grep -A30 "FATAL EXCEPTION" logcat.txt | head -60; echo "::error::The app crashed"; exit 1; fi
grep -qE "CAPFORGE_BILLING (connected|error)" logcat.txt || { echo "::error::The billing component reported nothing"; exit 1; }
