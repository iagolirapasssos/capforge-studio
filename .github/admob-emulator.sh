#!/usr/bin/env bash
# Runs the AdMob test app on the emulator and prints what it logged.
set -x
PKG=appinventor.ai_capforge.AdsTest
APK=$(ls apk/out/*.apk | head -1)
adb install -r "$APK"
adb shell ping -c 2 googleads.g.doubleclick.net || true
adb logcat -c
adb shell am start -n $PKG/.Screen1
sleep 120
adb logcat -d > logcat.txt
PID=$(adb shell pidof $PKG | tr -d '\r')
echo "== app process $PID"
grep -E "CAPFORGE_ADS" logcat.txt
echo "== app log (info and above)"
grep -E "\s$PID\s" logcat.txt | grep -vE "\s[VD]\s" | tail -200
echo "== ads log"
grep -iE "\bAds\b|GoogleMobileAds|gms.ads|admob" logcat.txt | tail -60
adb exec-out screencap -p > screen.png
if grep -q "FATAL EXCEPTION" logcat.txt; then grep -A30 "FATAL EXCEPTION" logcat.txt | head -60; echo "::error::The app crashed"; exit 1; fi
grep -q "CAPFORGE_ADS" logcat.txt || { echo "::error::The app logged no ad events"; exit 1; }
grep -E "CAPFORGE_ADS .*(loaded|failed)" logcat.txt || echo "::warning::No ad finished loading in 2 minutes"
