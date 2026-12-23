#!/usr/bin/env bash
# Runs on the CI emulator: first run asks for both permissions in turn, then the pill really appears.
set -euo pipefail
P=in.co.thevibecoder.pill; mkdir -p shots
snap() { adb exec-out screencap -p > "shots/$1.png"; }
sees() { for _ in 1 2 3 4 5 6 7 8; do adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1 || true; adb shell cat /sdcard/u.xml | grep -qF "$1" && return 0; sleep 2; done; echo "NOT ON SCREEN: $1"; snap "missing"; adb logcat -d -t 300 | grep -E "AndroidRuntime|$P" || true; exit 1; }
open() { adb shell am start -W -n $P/dev.tvc.pill.MainActivity >/dev/null; sleep 2; }
calm() { adb shell settings put global animator_duration_scale "$1"; }  # uiautomator needs an idle screen
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
adb shell cmd overlay enable-exclusive --category com.android.internal.display.cutout.emulation.hole 2>/dev/null || true
calm 0; open; sees "Allow display over apps"; snap 1-overlay
adb shell appops set $P SYSTEM_ALERT_WINDOW allow; adb shell input keyevent HOME; open; sees "Allow notification access"; snap 2-reading
adb shell cmd notification allow_listener $P/dev.tvc.pill.PillListener; adb shell input keyevent HOME; open; sees "On your screen now"; snap 3-home
adb shell input swipe 500 1900 500 700 300; sleep 1; sees "Get Pro for"; snap 4-pro
adb shell input swipe 900 1100 100 1100 300; sleep 1; snap 4b-capsules
adb shell input keyevent HOME; sleep 1
adb shell "cmd notification post -t Bank pay 'Rs.500 received from Asha'"; sleep 2; snap 5-live-pill
adb shell dumpsys window windows | grep "package=$P appop=SYSTEM_ALERT_WINDOW" >/dev/null || { echo "pill window missing"; exit 1; }
adb shell settings put global animator_duration_scale 0; adb shell dumpsys window displays | grep -oE "boundingRectTop=[^)]*\)" | head -1 || true
tap() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1 || true; local b; b=$(adb shell cat /sdcard/u.xml | tr '>' '\n' | grep -F "text=\"$1\"" | grep -oE 'bounds="[^"]+"' | grep -oE '[0-9]+' | tr '\n' ' '); set -- $b; [ $# = 4 ] || { snap missing; echo "CANNOT TAP"; exit 1; }; adb shell input tap $((($1+$3)/2)) $((($2+$4)/2)); sleep 2; }
pill() { adb shell dumpsys window windows | grep -c "package=$P appop=SYSTEM_ALERT_WINDOW" || true; }
open; sees "Pill is on"; tap "Position, size and alerts"; sees "Up and down"; snap 6-settings; tap "Try it"; snap 7-try
adb shell input keyevent BACK; sleep 1; sees "Pill is on"; tap "Pill is on"; sees "Pill is off"; snap 8-off; [ "$(pill)" = 0 ] || { echo "pill still there when off"; exit 1; }
tap "Pill is off"; sees "Pill is on"; [ "$(pill)" != 0 ] || { echo "pill did not come back"; exit 1; }
echo "smoke ok"
