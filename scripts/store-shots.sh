#!/usr/bin/env bash
# Runs inside an emulator job: plays to a mid-career state in each listing language and captures the store
# screens (in-game text in that language). Output: store-out/<locale>/*.png
set -uo pipefail
APP=online.vibeskill.football.career.debug
OUT=store-out; mkdir -p $OUT
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
RUNNER=$(adb shell pm list instrumentation | tr -d '\r' | grep "target=$APP" | head -1 | sed 's/^instrumentation://; s/ (target=.*//')
adb shell settings put global hide_error_dialogs 1  # a slow emulator launcher ANR box must not cover the screenshots
adb shell settings put global sysui_demo_allowed 1
demo() { adb shell am broadcast -a com.android.systemui.demo -e command "$@" > /dev/null; }
demo enter; demo clock -e hhmm 1930; demo network -e mobile show -e level 4 -e datatype none; demo battery -e level 100 -e plugged false; demo notifications -e visible false
name_for() { case $1 in pt-*) echo Lucas_Moreira;; es-*) echo Mateo_Rios;; tr-*) echo Emre_Kaya;; id-*) echo Rizky_Pratama;;
  fr-*) echo Hugo_Lefort;; it-*) echo Luca_Ferri;; de-*) echo Jonas_Weber;; vi-*) echo Minh_Tran;; ru-*) echo Artem_Volkov;; *) echo Sam_Okafor;; esac; }
for loc in ${LOCALES:-en-GB}; do
  adb shell pm clear $APP > /dev/null
  adb shell cmd locale set-app-locales $APP --locales $loc
  adb shell am instrument -w -r -e class online.vibeskill.pitchbound.GameFlowTest#storeScreenshotsMidCareer -e shots $loc -e player $(name_for $loc) $RUNNER > $OUT/instrument-$loc.log 2>&1
  mkdir -p $OUT/$loc
  for f in $(adb shell run-as $APP ls files/shots/$loc | tr -d '\r'); do adb exec-out run-as $APP cat files/shots/$loc/$f > $OUT/$loc/$f; done
  echo "$loc: $(ls $OUT/$loc | wc -l) screens"
done
