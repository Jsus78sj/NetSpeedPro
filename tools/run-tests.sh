#!/usr/bin/env bash
# Runs the measurement-core tests on a plain JVM (no device needed).
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="$ROOT/build/test"
mkdir -p "$OUT"
javac -d "$OUT" \
  "$ROOT/app/src/main/java/com/netspeed/pro/core/SpeedMath.java" \
  "$ROOT/app/src/main/java/com/netspeed/pro/core/Fmt.java" \
  "$ROOT/tools/SpeedMathTest.java"
java -cp "$OUT" SpeedMathTest
