#!/usr/bin/env bash
# Runs inside the emulator job: records the animated key moments from the debug-only MomentDemoActivity.
set -uo pipefail
PKG=online.vibeskill.football.career.debug
ACT=$PKG/online.vibeskill.pitchbound.MomentDemoActivity
OUT=demo-out; mkdir -p $OUT/stills
adb install -r app/build/outputs/apk/debug/app-debug.apk
for k in window_animation_scale transition_animation_scale animator_duration_scale; do adb shell settings put global $k 1; done
adb shell settings put global sysui_demo_allowed 1
adb shell settings put global hide_error_dialogs 1  # a slow launcher ANR box must not sit over the recording
# the emulator launcher keeps raising "isn't responding" boxes over the reel: install-free home swap, then disable it
for L in com.google.android.apps.nexuslauncher com.android.launcher3; do adb shell pm disable-user --user 0 $L > /dev/null 2>&1 || true; done
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS > /dev/null 2>&1 || true
demo() { adb shell am broadcast -a com.android.systemui.demo -e command "$@" > /dev/null; }
demo enter; demo clock -e hhmm 1930; demo network -e mobile show -e level 4 -e datatype none; demo battery -e level 100 -e plugged false; demo notifications -e visible false

# 1. ~60-second recording of the moment reel (12 moment types in turn); warm the process up first
adb shell am start -n $ACT > /dev/null
sleep 20
adb shell am start -S -n $ACT > /dev/null
sleep 3
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS > /dev/null 2>&1 || true
adb shell screenrecord --time-limit 75 --bit-rate 8000000 /sdcard/moments.mp4
adb pull /sdcard/moments.mp4 $OUT/moments-raw.mp4
# the reel opens on the app's launch screen: start the clip at the first moment instead
if command -v ffmpeg >/dev/null; then ffmpeg -loglevel error -y -ss 5 -i $OUT/moments-raw.mp4 -c:v libx264 -preset veryfast -crf 18 -pix_fmt yuv420p $OUT/moments-46s.mp4 && rm $OUT/moments-raw.mp4; else mv $OUT/moments-raw.mp4 $OUT/moments-46s.mp4; fi

# 2. stills (burst every ~0.35 s through one moment) per locale, for store screenshots 1-2
for loc in ${LOCALES:-en-GB}; do
  adb shell cmd locale set-app-locales $PKG --locales $loc > /dev/null 2>&1
  for which in goal penalty; do
    adb shell am start -S -n $ACT --es only $which > /dev/null
    sleep 9
    adb shell am start -f 0x10008000 -n $ACT --es only $which > /dev/null   # second start: warm process, fresh activity
    sleep 0.6
    for n in 01 02 03 04 05 06 07 08 09 10; do
      adb exec-out screencap -p > $OUT/stills/$loc-$which-$n.png
      sleep 0.15
    done
  done
done
adb shell cmd locale set-app-locales $PKG --locales "" > /dev/null 2>&1
ls -la $OUT | head; ls $OUT/stills | wc -l
