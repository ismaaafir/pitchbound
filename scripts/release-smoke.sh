#!/usr/bin/env bash
# Runs inside the emulator job. Plays RELEASE builds (R8-minified, real ad ids; emulators count as AdMob
# test devices) the way a player would: cold start, wait, tap around with monkey, relaunch.
# Usage: release-smoke.sh <label>=<apk> [<label>=<apk> ...]
set -uo pipefail
PKG=online.vibeskill.football.career
API=$(adb shell getprop ro.build.version.sdk | tr -d '\r')
OUT=smoke-out/api$API; mkdir -p "$OUT"
R=$OUT/REPORT.md
echo "# Release smoke, API $API ($(adb shell getprop ro.product.model | tr -d '\r'), RAM $(adb shell cat /proc/meminfo | head -1 | tr -s ' ' | cut -d' ' -f2) kB)" > "$R"
echo "" >> "$R"

alive() { adb shell pidof $PKG > /dev/null 2>&1; }
wait_online() { for i in $(seq 1 30); do adb shell dumpsys connectivity | grep -q "VALIDATED" && return 0; sleep 2; done; }

for pair in "$@"; do
  L=${pair%%=*}; APK=${pair#*=}
  D=$OUT/$L; mkdir -p "$D"
  echo "## $L" >> "$R"
  adb uninstall $PKG > /dev/null 2>&1
  adb install -r "$APK" > "$D/install.txt" 2>&1 || { echo "- **FAIL** install: $(tail -1 "$D/install.txt")" >> "$R"; continue; }
  wait_online
  adb logcat -c; adb logcat -b crash -c 2>/dev/null

  # 1. cold start, give consent + ads time to run
  adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 > /dev/null 2>&1
  sleep 25
  adb exec-out screencap -p > "$D/1-after-launch.png"
  if alive; then echo "- PASS cold start: still running after 25 s" >> "$R"; else echo "- **FAIL** cold start: process gone after 25 s" >> "$R"; fi

  # 2. second launch (WorkManager/Room already initialised on disk)
  adb shell am force-stop $PKG; sleep 2
  adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 > /dev/null 2>&1
  sleep 15
  adb exec-out screencap -p > "$D/2-relaunch.png"
  if alive; then echo "- PASS relaunch" >> "$R"; else echo "- **FAIL** relaunch: process gone" >> "$R"; fi

  # 3. random play (no system keys, so it stays in the app)
  adb shell monkey -p $PKG --throttle 250 --pct-syskeys 0 --pct-appswitch 0 --ignore-timeouts -s 42 -v 2500 > "$D/monkey.txt" 2>&1
  sleep 3
  adb exec-out screencap -p > "$D/3-after-monkey.png"
  if grep -q "CRASH:\|NOT RESPONDING" "$D/monkey.txt"; then echo "- **FAIL** monkey: $(grep -m1 'CRASH:\|NOT RESPONDING' "$D/monkey.txt")" >> "$R"; else echo "- PASS monkey 2500 events" >> "$R"; fi

  adb logcat -d -b crash > "$D/crash.txt" 2>/dev/null
  adb logcat -d -v time > "$D/logcat.txt"
  grep -E "AndroidRuntime|StartupException|FATAL|WorkManager|WM-|Ads|AdMobGateway|UserMessagingPlatform|ConsentInformation" "$D/logcat.txt" | head -150 > "$D/logcat-key.txt"
  if [ -s "$D/crash.txt" ]; then
    echo "" >> "$R"; echo '```' >> "$R"; head -40 "$D/crash.txt" >> "$R"; echo '```' >> "$R"
  fi
  echo "- Ad lines: $(grep -c -E 'Ads|AdMobGateway' "$D/logcat.txt") (see logcat-key.txt)" >> "$R"
  echo "" >> "$R"
done
cat "$R"
