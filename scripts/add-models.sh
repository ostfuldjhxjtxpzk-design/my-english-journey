#!/usr/bin/env bash
# Adds the two tutor model files into an already-built APK as stored (uncompressed) entries,
# then re-aligns and re-signs it. This exists because the Android Gradle Plugin cannot pack a
# ~1 GB asset: it reads the whole asset into one byte[] and dies with OutOfMemoryError.
#
# Usage: MODELS_DIR=/path/with/the/two/litertlm/files ./scripts/add-models.sh [apk]
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
APK="${1:-$ROOT/app/build/outputs/apk/debug/app-debug.apk}"
MODELS_DIR="${MODELS_DIR:-/downloads/models/assets/models}"
OUT_DIR="${OUT_DIR:-$ROOT/app/build/outputs/apk/model}"
KEYSTORE="${KEYSTORE:-$HOME/.android/debug.keystore}"

: "${ANDROID_HOME:?set ANDROID_HOME to an Android SDK with build-tools 35.0.0}"
BT="$ANDROID_HOME/build-tools/35.0.0"
: "${JAVA_HOME:?set JAVA_HOME to a JDK 17}"
export PATH="$JAVA_HOME/bin:$PATH"

MODELS=(Qwen3-1.7B_dynamic_wi4b32_afp32.litertlm Qwen3-0.6B_dynamic_wi4b32_afp32.litertlm)
for m in "${MODELS[@]}"; do
  [ -f "$MODELS_DIR/$m" ] || { echo "missing model: $MODELS_DIR/$m" >&2; exit 1; }
done

mkdir -p "$OUT_DIR"
WORK="$OUT_DIR/work"
rm -rf "$WORK"; mkdir -p "$WORK/assets/models"
cp "$APK" "$WORK/base.apk"
for m in "${MODELS[@]}"; do cp "$MODELS_DIR/$m" "$WORK/assets/models/$m"; done

( cd "$WORK" && zip -0 -q base.apk assets/models/Qwen3-1.7B_dynamic_wi4b32_afp32.litertlm assets/models/Qwen3-0.6B_dynamic_wi4b32_afp32.litertlm )

"$BT/zipalign" -f -p 4 "$WORK/base.apk" "$WORK/aligned.apk"
"$BT/zipalign" -c -p -v 4 "$WORK/aligned.apk" > /dev/null
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass pass:android --key-pass pass:android \
  --ks-key-alias androiddebugkey --min-sdk-version 24 \
  --v1-signing-enabled true --v2-signing-enabled true \
  --out "$OUT_DIR/MY-ENGLISH-JOURNEY-debug.apk" "$WORK/aligned.apk"
"$BT/apksigner" verify --min-sdk-version 24 --verbose "$OUT_DIR/MY-ENGLISH-JOURNEY-debug.apk" | head -5

FINAL="$OUT_DIR/MY-ENGLISH-JOURNEY-debug.apk"
echo
echo "APK: $FINAL ($(stat -c%s "$FINAL") bytes)"
sha256sum "$FINAL"
unzip -l "$FINAL" | grep -E "assets/models/.*litertlm"
