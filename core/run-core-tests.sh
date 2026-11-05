#!/usr/bin/env bash
# Compiles and runs the core test suite with a bare Kotlin compiler (no Gradle, no downloads).
# Usage: KOTLINC=/path/to/kotlinc ./run-core-tests.sh
set -euo pipefail
cd "$(dirname "$0")"
K="${KOTLINC:-kotlinc}"
OUT="${OUT_DIR:-build/plain-tests}"
LIB="$(dirname "$(command -v "$K/bin/kotlinc" 2>/dev/null || echo "$K")")/../lib"
[ -d "$K/lib" ] && LIB="$K/lib"
KC="$K/bin/kotlinc"; [ -x "$KC" ] || KC="$K"
rm -rf "$OUT" && mkdir -p "$OUT"
"$KC" src/main/kotlin src/test/kotlin/online/vibeskill/pitchbound/core/CoreTests.kt -cp "$LIB/kotlin-test.jar" -d "$OUT" -nowarn
cp -r src/main/resources/* "$OUT/"
java -cp "$OUT:$LIB/kotlin-stdlib.jar:$LIB/kotlin-test.jar" online.vibeskill.pitchbound.core.CoreTestsKt
