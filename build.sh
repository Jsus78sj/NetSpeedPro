#!/usr/bin/env bash
# Gradle-free build: aapt2 -> javac -> d8 -> zipalign -> apksigner.
# Usage: ./build.sh            (uses $ANDROID_SDK_ROOT or $ANDROID_HOME)
set -euo pipefail

SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Android/Sdk}}"
BT="$SDK/build-tools/34.0.0"
PLATFORM="$SDK/platforms/android-34/android.jar"
ROOT="$(cd "$(dirname "$0")" && pwd)"
OUT="$ROOT/build"
MAN="$ROOT/app/src/main/AndroidManifest.xml"
RES="$ROOT/app/src/main/res"
SRC="$ROOT/app/src/main/java"

command -v javac >/dev/null || { echo "javac not on PATH"; exit 1; }
[ -f "$PLATFORM" ] || { echo "android.jar not found: $PLATFORM"; exit 1; }

rm -rf "$OUT"; mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

"$BT/aapt2" compile --dir "$RES" -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$PLATFORM" --manifest "$MAN" \
  --java "$OUT/gen" --min-sdk-version 26 --target-sdk-version 34 \
  --version-code 1 --version-name 1.0.0 "$OUT/res.zip"

find "$SRC" "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac --release 8 -classpath "$PLATFORM" -d "$OUT/classes" @"$OUT/sources.txt" -Xlint:-options

"$BT/d8" -JXmx900m --release --lib "$PLATFORM" --min-api 26 --output "$OUT/dex" \
  $(find "$OUT/classes" -name '*.class')

cd "$OUT"
cp base.apk unsigned.apk
zip -q -j unsigned.apk dex/classes.dex
"$BT/zipalign" -f -p 4 unsigned.apk aligned.apk

KS="$ROOT/keystore/netspeed.jks"
if [ ! -f "$KS" ]; then
  mkdir -p "$ROOT/keystore"
  keytool -genkeypair -keystore "$KS" -alias netspeed -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass netspeed123 -keypass netspeed123 -dname "CN=NetSpeed Pro, O=NetSpeed, C=IN"
fi

"$BT/apksigner" sign --ks "$KS" --ks-pass pass:netspeed123 --key-pass pass:netspeed123 \
  --ks-key-alias netspeed --out NetSpeedPro.apk aligned.apk
"$BT/apksigner" verify --verbose NetSpeedPro.apk | head -4
echo "built: $OUT/NetSpeedPro.apk"
