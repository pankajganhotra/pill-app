#!/usr/bin/env bash
# Every theme, resting and live, on the CI emulator (TVC-204).
set -euo pipefail
P=in.co.thevibecoder.pill; mkdir -p shots
snap() { adb exec-out screencap -p > "shots/$1.png"; }
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
adb shell cmd overlay enable-exclusive --category com.android.internal.display.cutout.emulation.hole 2>/dev/null || true
adb shell settings put global animator_duration_scale 0
adb shell appops set $P SYSTEM_ALERT_WINDOW allow
adb shell cmd notification allow_listener $P/dev.tvc.pill.PillListener
for t in obsidian chai monsoon mint gulal arcade; do
  adb shell am force-stop $P
  adb shell "run-as $P sh -c 'mkdir -p shared_prefs; echo \"<?xml version=\\\"1.0\\\" encoding=\\\"utf-8\\\" standalone=\\\"yes\\\"?><map><string name=\\\"theme\\\">$t</string><set name=\\\"owned\\\"><string>pro_lifetime</string></set></map>\" > shared_prefs/pill.xml'"
  adb shell am start -W -n $P/dev.tvc.pill.MainActivity >/dev/null; sleep 3
  adb shell input keyevent HOME; sleep 2
  snap "$t-1-resting"
  adb shell "cmd notification post -t Bank pay$t 'Rs.500 received from Asha $t'"; sleep 1; snap "$t-2-live-upi"; sleep 2; snap "$t-2b-live-upi"
  adb shell "cmd notification post -t Cricket cr$t 'IND 187/4 (32.1 overs)'"; sleep 3; snap "$t-3-live-cricket"
  adb shell "cmd notification cancel pay" 2>/dev/null || true
done
