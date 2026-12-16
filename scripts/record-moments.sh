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

# 1. 30-second clip of two moments (one-on-one goal, penalty), looping; warm the process up first
adb shell am start -n $ACT --es only two > /dev/null
sleep 20
adb shell screenrecord --time-limit 30 --bit-rate 8000000 /sdcard/moments.mp4
adb pull /sdcard/moments.mp4 $OUT/moments-30s.mp4

# 2. stills (burst every ~0.35 s through one moment) per locale, for store screenshots 1-2
for loc in ${LOCALES:-en-GB}; do
  adb shell cmd locale set-app-locales $PKG --locales $loc > /dev/null 2>&1
  for which in goal penalty; do
    adb shell am start -S -n $ACT --es only $which > /dev/null
    sleep 9
    adb shell am start -f 0x10008000 -n $ACT --es only $which > /dev/null   # second start: warm process, fresh activity
    sleep 0.6
    for n in 01 02 03 04 05 06 07 08 09 10 11 12; do
      adb exec-out screencap -p > /tmp/s.png && convert /tmp/s.png -quality 90 $OUT/stills/$loc-$which-$n.jpg
      sleep 0.15
    done
  done
done
adb shell cmd locale set-app-locales $PKG --locales "" > /dev/null 2>&1
ls -la $OUT | head; ls $OUT/stills | wc -l
