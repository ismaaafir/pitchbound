#!/usr/bin/env bash
# Regression test for the 0.1.1 launch crash (androidx.startup.StartupException in WorkManagerInitializer).
# Cause: R8 removed the no-arg constructor of androidx.work.impl.WorkDatabase_Impl, which Room creates by
# reflection on the first launch. This fails the build if the minified release no longer keeps it.
#   check-r8-startup.sh <mapping.txt>
set -euo pipefail
MAP=${1:?mapping.txt}
cls=$(grep -n '^androidx\.work\.impl\.WorkDatabase_Impl -> ' "$MAP" || true)
if [ -z "$cls" ]; then
  # Not listed at all: either fully kept without renaming (fine only if the class exists) or removed.
  echo "WorkDatabase_Impl not in mapping.txt"; exit 1
fi
echo "$cls"
start=$(echo "$cls" | cut -d: -f1)
# Members follow the class line, indented, until the next class line.
members=$(awk -v s="$start" 'NR>s && /^[^ ]/ {exit} NR>s {print}' "$MAP")
if echo "$members" | grep -Eq 'void <init>\(\)'; then
  echo "OK: WorkDatabase_Impl keeps its no-arg constructor"
else
  echo "FAIL: WorkDatabase_Impl() constructor missing from the minified build: the 0.1.1 launch crash would return"
  exit 1
fi
