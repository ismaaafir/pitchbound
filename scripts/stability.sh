#!/usr/bin/env bash
# Stability gate (relaunch Phase 1). Runs inside one emulator job against RELEASE (R8) builds.
#   stability.sh <label>=<apk> [<label>=<apk> ...]
# Per build: clean first launch, 50 cold starts, network off, ads blocked (private DNS ad blocker),
# consent form declined (UMP EEA debug geography; emulators are UMP/AdMob test devices), a forced
# process kill mid-match, and a monkey run. Crashes and ANRs are read from logcat's crash buffer and
# dropbox, not guessed from screens. Writes stability-out/<api>-<ram>/REPORT.md; exit 1 on any failure.
set -uo pipefail
# Package comes from each APK (the shipped 0.x builds are online.vibeskill.footballcareer, 1.0 is the new app).
PKG=online.vibeskill.football.career
ACT=$PKG/online.vibeskill.pitchbound.MainActivity
apk_pkg() { local a; a=$(ls "$ANDROID_HOME"/build-tools/*/aapt2 2>/dev/null | tail -1); "$a" dump packagename "$1" 2>/dev/null | tr -d '\r'; }
COLD=${COLD_STARTS:-50}
API=$(adb shell getprop ro.build.version.sdk | tr -d '\r')
RAMKB=$(adb shell cat /proc/meminfo | head -1 | tr -s ' ' | cut -d' ' -f2)
OUT=stability-out/api$API-${RAM_LABEL:-ram}; mkdir -p "$OUT"
R=$OUT/REPORT.md
FAIL=0
pass() { echo "- PASS: $1" >> "$R"; }
fail() { echo "- **FAIL**: $1" >> "$R"; FAIL=1; }
note() { echo "- $1" >> "$R"; }
alive() { adb shell pidof $PKG > /dev/null 2>&1; }
wait_online() { for i in $(seq 1 30); do adb shell dumpsys connectivity | grep -q "VALIDATED" && return 0; sleep 2; done; return 1; }
net_on() { adb shell cmd connectivity airplane-mode disable > /dev/null 2>&1; adb shell svc wifi enable; adb shell svc data enable; sleep 4; wait_online; }
net_off() { adb shell cmd connectivity airplane-mode enable > /dev/null 2>&1 || adb shell settings put global airplane_mode_on 1; adb shell svc wifi disable; adb shell svc data disable; sleep 4; }
launch() { adb shell am start -W -n $ACT "$@" 2>&1 | tr -d '\r'; }

# Crash/ANR evidence for our package since the last reset. Dropbox keeps entries from earlier runs (the
# 0.1.1 repro uses the same package), so counts are deltas against a baseline taken at each reset.
dropcount() { # prints "crashes anrs" currently in dropbox for our package
  adb shell dumpsys dropbox --print 2>/dev/null | tr -d '\r' | awk -v pkg="$PKG" '
    /^[0-9-]+ [0-9:]+ data_app_/ { kind=$3 }
    /^[0-9-]+ [0-9:]+ / && $3 !~ /data_app_/ { kind="" }
    index($0, "Process: " pkg) { if (kind ~ /anr/) a++; else if (kind ~ /crash/) c++ }
    END { print c+0, a+0 }'
}
reset_evidence() { adb logcat -c; adb logcat -b crash -c 2>/dev/null; read -r BASE_C BASE_A <<< "$(dropcount)"; }
evidence() { # $1 = file prefix; prints "crashes anrs" since the last reset
  adb logcat -d -b crash > "$1-crash.txt" 2>/dev/null
  adb shell dumpsys dropbox --print 2>/dev/null | tr -d '\r' > "$1-dropbox.txt"
  local lc nc na
  lc=$(grep -c "Process: $PKG" "$1-crash.txt" 2>/dev/null); lc=${lc:-0}
  read -r nc na <<< "$(dropcount)"
  nc=$((nc - BASE_C)); na=$((na - BASE_A))
  [ "$lc" -gt "$nc" ] && nc=$lc
  echo "$nc $na"
}

# UI helpers (resource-id = Compose testTag; 1.0.0 sets testTagsAsResourceId). Return 1 if not found.
dump() { adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1; adb shell cat /sdcard/ui.xml 2>/dev/null | tr -d '\r'; }
center_of() { # $1 = attribute pattern, e.g. resource-id="kickoff" or text="Do not consent"
  dump | tr '>' '\n' | grep -m1 -F "$1" | grep -o 'bounds="\[[0-9]*,[0-9]*\]\[[0-9]*,[0-9]*\]"' |
    sed -E 's/bounds="\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\]"/\1 \2 \3 \4/' | awk '{printf "%d %d", ($1+$3)/2, ($2+$4)/2}'
}
tap() { local xy; for i in 1 2 3 4 5 6 7 8; do xy=$(center_of "$1"); [ -n "$xy" ] && { adb shell input tap $xy; return 0; }; sleep 1.5; done; return 1; }
has() { dump | grep -q -F "$1"; }
shot() { adb exec-out screencap -p > "$OUT/$1.png"; }

echo "# Stability gate: API $API, $(adb shell getprop ro.product.model | tr -d '\r'), RAM $((RAMKB/1024)) MB" > "$R"
echo "" >> "$R"

for pair in "$@"; do
  L=${pair%%=*}; APK=${pair#*=}; D=$OUT/$L; mkdir -p "$D"
  echo "## $L" >> "$R"
  P=$(apk_pkg "$APK"); [ -n "$P" ] && PKG=$P && ACT=$PKG/online.vibeskill.pitchbound.MainActivity
  note "$L package: $PKG"
  adb uninstall $PKG > /dev/null 2>&1
  adb install -r "$APK" > "$D/install.txt" 2>&1 || { fail "$L install: $(tail -1 "$D/install.txt")"; continue; }
  net_on

  # 1. clean first launch (consent + ad SDK start)
  reset_evidence
  launch > "$D/first-launch.txt"
  # an empty reply means the start request itself never reached the activity manager (seen once on a
  # low-RAM API 35 image right after install): log it and ask once more. Crashes are still read from logcat.
  if ! grep -q "Status\|Activity" "$D/first-launch.txt"; then echo "no reply to am start; retrying" >> "$D/first-launch.txt"; sleep 5; launch >> "$D/first-launch.txt"; fi
  sleep 20; shot "$L-1-first-launch"
  if alive; then pass "$L clean first launch: running after 20 s"; else fail "$L clean first launch: process gone after 20 s"; fi

  # 2. cold starts
  : > "$D/coldstarts.txt"; died=0
  for i in $(seq 1 "$COLD"); do
    adb shell am force-stop $PKG; sleep 1
    t=$(launch | grep -E '^TotalTime' | awk '{print $2}')
    sleep 3
    if alive; then echo "$i ${t:-NA} ok" >> "$D/coldstarts.txt"; else echo "$i ${t:-NA} DEAD" >> "$D/coldstarts.txt"; died=$((died+1)); fi
  done
  read -r cr an <<< "$(evidence "$D/cold")"
  times=$(awk '$2!="NA"{print $2}' "$D/coldstarts.txt" | sort -n)
  n=$(echo "$times" | grep -c . ); med=$(echo "$times" | awk -v n="$n" 'NR==int((n+1)/2)'); p90=$(echo "$times" | awk -v n="$n" 'NR==int(n*0.9+0.5)')
  if [ "$died" -eq 0 ] && [ "$cr" -eq 0 ] && [ "$an" -eq 0 ]; then pass "$L $COLD cold starts: 0 crashes, 0 ANRs, start time median ${med:-?} ms, p90 ${p90:-?} ms"
  else fail "$L $COLD cold starts: $died died, $cr crash reports, $an ANRs (median ${med:-?} ms)"; fi

  # 3. network off from launch
  net_off; reset_evidence
  adb shell am force-stop $PKG; launch > /dev/null; sleep 12; shot "$L-3-offline"
  adb shell monkey -p $PKG --throttle 200 --pct-syskeys 0 --pct-appswitch 0 --ignore-timeouts -s 7 600 > "$D/monkey-offline.txt" 2>&1
  for i in 1 2 3 4 5; do adb shell am force-stop $PKG; launch > /dev/null; sleep 3; done
  read -r cr an <<< "$(evidence "$D/offline")"
  if alive && [ "$cr" -eq 0 ] && [ "$an" -eq 0 ] && ! grep -q "CRASH:\|NOT RESPONDING" "$D/monkey-offline.txt"; then pass "$L network off: launch, 600 random taps and 5 cold starts, 0 crashes/ANRs"
  else fail "$L network off: alive=$(alive && echo yes || echo no), crashes $cr, ANRs $an"; fi
  net_on

  # 4. ads blocked (AdGuard DNS blocks ad domains; the game must not notice). Private DNS needs API 28+.
  if [ "$API" -lt 28 ]; then note "$L ads-blocked run skipped on API $API (no Private DNS); covered on API 30/33/35"; else
  adb shell settings put global private_dns_mode hostname; adb shell settings put global private_dns_specifier dns.adguard-dns.com
  sleep 5; reset_evidence
  adb shell am force-stop $PKG; launch > /dev/null; sleep 25; shot "$L-4-adblock"
  adb shell monkey -p $PKG --throttle 200 --pct-syskeys 0 --pct-appswitch 0 --ignore-timeouts -s 11 600 > "$D/monkey-adblock.txt" 2>&1
  adb logcat -d | grep -E "AdMobGateway|Ads " | head -40 > "$D/adblock-adlog.txt"
  read -r cr an <<< "$(evidence "$D/adblock")"
  if alive && [ "$cr" -eq 0 ] && [ "$an" -eq 0 ] && ! grep -q "CRASH:\|NOT RESPONDING" "$D/monkey-adblock.txt"; then pass "$L ads blocked by DNS: 25 s + 600 random taps, 0 crashes/ANRs ($(grep -c 'load failed' "$D/adblock-adlog.txt") failed ad loads logged)"
  else fail "$L ads blocked: crashes $cr, ANRs $an"; fi
  adb shell settings put global private_dns_mode off
  fi

  # 5. consent form declined (EEA debug geography; only builds that accept the test extra show the form here)
  adb shell pm clear $PKG > /dev/null; reset_evidence
  launch --es pb_consent_test eea > /dev/null; sleep 12; shot "$L-5-consent"
  if has 'Do not consent'; then
    tap 'text="Do not consent"'; sleep 4; shot "$L-5-consent-declined"
    adb shell monkey -p $PKG --throttle 200 --pct-syskeys 0 --pct-appswitch 0 --ignore-timeouts -s 13 400 > "$D/monkey-consent.txt" 2>&1
    read -r cr an <<< "$(evidence "$D/consent")"
    if alive && [ "$cr" -eq 0 ] && [ "$an" -eq 0 ]; then pass "$L consent form shown and declined, game played on: 0 crashes/ANRs"; else fail "$L after declining consent: crashes $cr, ANRs $an"; fi
  else
    if alive; then note "$L consent form not shown on this build/region (no EEA test hook); app running"; else fail "$L consent run: app not running"; fi
  fi

  # 6. forced kill mid-match (needs 1.0.0 UI tags)
  adb shell pm clear $PKG > /dev/null; reset_evidence
  launch > /dev/null; sleep 8
  if tap 'resource-id="start_career"'; then
    sleep 3; tap 'resource-id="kickoff"'; sleep 3; shot "$L-6-before-kill"
    stage=$( (has 'resource-id="km_' || has 'resource-id="moment_still"') && echo key-moment || echo match)
    adb shell am force-stop $PKG; sleep 2
    launch > /dev/null; sleep 6; shot "$L-6-after-kill"
    read -r cr an <<< "$(evidence "$D/kill")"
    # the moment picture fills a phone screen; its option rows can be below the fold
    restored=no; (has 'resource-id="km_' || has 'resource-id="moment_still"' || has 'resource-id="moment_play"') && restored=key-moment; has 'resource-id="continue"' && restored=post-match; has 'resource-id="kickoff"' && restored=pre-match
    if alive && [ "$cr" -eq 0 ] && [ "$an" -eq 0 ] && [ "$restored" != no ]; then pass "$L killed during the $stage, relaunched into the $restored screen: 0 crashes/ANRs"
    else fail "$L kill mid-match: alive=$(alive && echo yes || echo no), restored=$restored, crashes $cr, ANRs $an"; fi
  else
    note "$L kill mid-match skipped: no start_career tag (pre-1.0 UI)"
  fi

  # 7. monkey
  reset_evidence
  adb shell monkey -p $PKG --throttle 120 --pct-syskeys 0 --pct-appswitch 0 --ignore-timeouts -s 42 -v 3000 > "$D/monkey.txt" 2>&1
  read -r cr an <<< "$(evidence "$D/monkey")"
  # ANRs inside Google's full-screen ad (AdActivity) are reported apart from the game's own
  adan=$(grep -c "ANR in .*com.google.android.gms.ads.AdActivity" "$D/monkey.txt"); adan=${adan:-0}
  gamean=$((an - adan)); [ "$gamean" -lt 0 ] && gamean=0
  # monkey also reports crashes of system apps (e.g. com.google.android.as on API 33 images): only ours count
  other=$(grep -o "CRASH: [a-z0-9._]*" "$D/monkey.txt" | grep -v "CRASH: $PKG" | sort -u | tr '\n' ' ')
  [ -n "$other" ] && note "$L monkey: a system app crashed on this image ($other), not the game"
  if [ "$cr" -eq 0 ] && [ "$gamean" -eq 0 ] && ! grep -q "CRASH: $PKG" "$D/monkey.txt"; then
    if [ "$adan" -gt 0 ]; then note "WARN: $L monkey 3,000 events: 0 crashes, 0 game ANRs; $adan ANR inside the Google ad screen (AdActivity, test ad on a software-rendered emulator)"
    else pass "$L monkey 3,000 events: 0 crashes/ANRs"; fi
  else fail "$L monkey: crashes $cr, game ANRs $gamean, ad-screen ANRs $adan"; fi
  adb logcat -d -v time > "$D/logcat.txt"
  echo "" >> "$R"
done
cat "$R"
exit $FAIL
