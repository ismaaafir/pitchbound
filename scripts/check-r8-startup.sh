#!/usr/bin/env bash
# Regression test for the 0.1.1 launch crash (androidx.startup.StartupException in WorkManagerInitializer).
# Cause: R8 removed the no-arg constructor of androidx.work.impl.WorkDatabase_Impl, which Room creates by
# reflection on the first launch. Fails if the minified APK no longer defines WorkDatabase_Impl.<init>().
#   check-r8-startup.sh <release.apk>
set -euo pipefail
APK=${1:?release apk}
AA=$(ls "$ANDROID_HOME"/cmdline-tools/*/bin/apkanalyzer 2>/dev/null | head -1)
[ -x "$AA" ] || { echo "apkanalyzer not found under \$ANDROID_HOME"; exit 1; }
out=$("$AA" dex packages --defined-only "$APK" | grep -F 'androidx.work.impl.WorkDatabase_Impl' || true)
echo "$out" | head -5
if echo "$out" | grep -Eq '^M .*WorkDatabase_Impl (void )?<init>\(\)'; then
  echo "OK: WorkDatabase_Impl keeps its no-arg constructor"
else
  echo "FAIL: WorkDatabase_Impl() constructor missing from the minified build: the 0.1.1 launch crash would return"
  exit 1
fi
