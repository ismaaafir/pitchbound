#!/usr/bin/env bash
# Runs inside the emulator job: records the animated key moments from the debug-only MomentDemoActivity.
set -uo pipefail
PKG=online.vibeskill.footballcareer.debug
ACT=$PKG/online.vibeskill.pitchbound.MomentDemoActivity
OUT=demo-out; mkdir -p $OUT/stills
adb install -r app/build/outputs/apk/debug/app-debug.apk
for k in window_animation_scale transition_animation_scale animator_duration_scale; do adb shell settings put global $k 1; done
adb shell settings put global sysui_demo_allowed 1
demo() { adb shell am broadcast -a com.android.systemui.demo -e command "$@" > /dev/null; }
demo enter; demo clock -e hhmm 1930; demo network -e mobile show -e level 4 -e datatype none; demo battery -e level 100 -e plugged false; demo notifications -e visible false

# 1. 30-second clip: two moments (a one-on-one goal, then a penalty), looping
adb shell am force-stop $PKG
adb shell am start -n $ACT --es only two
sleep 2
adb shell screenrecord --time-limit 30 --bit-rate 8000000 /sdcard/moments.mp4
adb pull /sdcard/moments.mp4 $OUT/moments-30s.mp4

# 2. stills of the goal (ball in the net + GOAL!) in each locale, for store screenshots 1-2
for loc in ${LOCALES:-en-GB}; do
  adb shell cmd locale set-app-locales $PKG --locales $loc > /dev/null 2>&1
  for which in goal penalty; do
    adb shell am force-stop $PKG
    adb shell am start -n $ACT --es only $which > /dev/null
    # frames: aim/run-up, ball in flight, outcome
    sleep 1.4; adb exec-out screencap -p > $OUT/stills/$loc-$which-1-runup.png
    sleep 0.6; adb exec-out screencap -p > $OUT/stills/$loc-$which-2-flight.png
    sleep 0.9; adb exec-out screencap -p > $OUT/stills/$loc-$which-3-outcome.png
  done
done
adb shell cmd locale set-app-locales $PKG --locales "" > /dev/null 2>&1
ls -la $OUT $OUT/stills | head -60
