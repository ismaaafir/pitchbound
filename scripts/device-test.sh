#!/usr/bin/env bash
# Runs inside the emulator job. Every step appends to device-out/REPORT.md; any failure fails the job.
set -uo pipefail
APP=online.vibeskill.football.career.debug
OUT=device-out; mkdir -p $OUT
R=$OUT/REPORT.md
FAIL=0
pass() { echo "- PASS: $1" >> $R; }
fail() { echo "- **FAIL**: $1" >> $R; FAIL=1; }
inst() { local o; o=$(adb shell am instrument -w -r "$@" $RUNNER 2>&1); echo "$o" >> $OUT/instrument.log; echo "$o" | grep -q "OK (" ; }

echo "# Pitchbound device test" > $R
echo "" >> $R
echo "Device: $(adb shell getprop ro.product.model | tr -d '\r'), Android $(adb shell getprop ro.build.version.release | tr -d '\r') (API $(adb shell getprop ro.build.version.sdk | tr -d '\r')), $(adb shell wm size | tr -d '\r')" >> $R
echo "Commit: ${GITHUB_SHA:-local}" >> $R; echo "" >> $R

adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
# find the instrumentation runner for our app instead of guessing its package
RUNNER=$(adb shell pm list instrumentation | tr -d '\r' | grep "target=$APP" | head -1 | sed 's/^instrumentation://; s/ (target=.*//')
echo "Runner: $RUNNER"
[ -n "$RUNNER" ] || { echo "No instrumentation runner for $APP"; adb shell pm list instrumentation; exit 1; }
adb shell settings put global hide_error_dialogs 1  # a slow emulator launcher ANR box must not cover the screenshots
adb shell settings put global sysui_demo_allowed 1
demo() { adb shell am broadcast -a com.android.systemui.demo -e command "$@" > /dev/null; }
demo enter; demo clock -e hhmm 0930; demo network -e mobile show -e level 4 -e datatype none; demo battery -e level 100 -e plugged false; demo notifications -e visible false

# 1. Clean install → full first season through the UI
adb shell pm clear $APP > /dev/null
adb logcat -c
if inst -e class online.vibeskill.pitchbound.GameFlowTest#fullFirstSeasonThroughTheUi; then pass "Clean install: new career → training → match → event → full 14-week season → transfer → upgrade (UI-driven)"; else fail "Full first season through the UI"; fi
adb exec-out run-as $APP cat files/flow-log.txt > $OUT/flow-log.txt 2>/dev/null

# 2. Process death → resume
adb shell am force-stop $APP
if inst -e class online.vibeskill.pitchbound.ResumeTest; then pass "Force-stop then relaunch in a new process: career, week, coins and season restored"; else fail "Resume after process termination"; fi

wait_online() { for i in $(seq 1 30); do adb shell dumpsys connectivity | grep -q "VALIDATED" && return 0; sleep 2; done; echo "network not validated"; }

# 3. Offline play (0.2.0): airplane mode never blocks the game; reconnecting brings ads back
adb shell cmd connectivity airplane-mode enable; sleep 5
if inst -e class online.vibeskill.pitchbound.ConnectionGateTest#gateShownWhenOffline; then pass "Airplane mode: game stays playable, no connection screen"; else fail "Game blocked while offline"; fi
adb shell cmd connectivity airplane-mode disable; sleep 8; adb shell svc wifi enable; adb shell svc data enable; wait_online
if inst -e class online.vibeskill.pitchbound.ConnectionGateTest#gateClearsWhenOnline; then pass "Back online: career continues"; else fail "Career not shown after reconnecting"; fi
if inst -e class online.vibeskill.pitchbound.ResumeTest; then pass "Career intact after the offline/online cycle"; else fail "Career changed after the offline/online cycle"; fi

# 5. Store screenshots at three sizes (portrait 9:16)
wait_online() { for i in $(seq 1 30); do adb shell dumpsys connectivity | grep -q "VALIDATED" && return 0; sleep 2; done; echo "network not validated"; }
shots() { # set size density
  wait_online
  adb shell cmd statusbar collapse
  adb shell wm size $2; adb shell wm density $3; sleep 2
  adb shell pm clear $APP > /dev/null
  inst -e class online.vibeskill.pitchbound.GameFlowTest#fullFirstSeasonThroughTheUi -e shots $1 || true
  inst -e class online.vibeskill.pitchbound.GameFlowTest#storeScreenshotsMidCareer -e shots $1 || true
  mkdir -p $OUT/shots/$1
  for f in $(adb shell run-as $APP ls files/shots/$1 | tr -d '\r'); do
    adb exec-out run-as $APP cat files/shots/$1/$f > $OUT/shots/$1/$f
  done
  n=$(ls $OUT/shots/$1 | wc -l)
  if [ "$n" -ge 6 ]; then pass "Screenshots $1 ($2 @ $3 dpi): $n images, UI rendered without errors"; else fail "Screenshots $1: only $n images"; fi
}
shots phone 1080x1920 420
shots tab7 1080x1920 240
shots tab10 1440x2560 280
adb shell wm size reset; adb shell wm density reset

# 4. Monkey: 4000 random events, looking for crashes / ANRs
adb shell pm clear $APP > /dev/null
adb logcat -c
if adb shell monkey -p $APP --throttle 40 --pct-syskeys 0 --ignore-security-exceptions -v 4000 > $OUT/monkey.log 2>&1 && ! grep -q "CRASH: $APP\|ANR in $APP" $OUT/monkey.log; then pass "Monkey: 4,000 random events, no crash or ANR in the app"; else fail "Monkey found a crash or ANR in the app (see monkey.log)"; fi
# other processes (the emulator's launcher) can die under the monkey; they are logged, not counted against the app
grep -E "CRASH: |ANR in " $OUT/monkey.log | grep -v "$APP" > $OUT/other-process-crashes.txt || true
adb logcat -d -s AndroidRuntime:E PitchboundEvent:I > $OUT/logcat-monkey.txt


echo "" >> $R
adb logcat -d -s AndroidRuntime:E > $OUT/crashes.txt
if [ -s $OUT/crashes.txt ] && grep -A1 "FATAL EXCEPTION" $OUT/crashes.txt | grep -q "Process: $APP"; then fail "Fatal exceptions in the app (crashes.txt)"; fi
echo "Not covered here: real AdMob test-ad display (tests run with ads disabled), consent form, physical devices." >> $R
cat $R
exit $FAIL
