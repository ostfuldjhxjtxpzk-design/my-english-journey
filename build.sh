#!/usr/bin/env bash
# One command to build MY ENGLISH JOURNEY from a clean checkout.
#
# Requires: JDK 17, Android SDK with platform 35 and build-tools 35.0.0, and Gradle 8.11+.
# Set JAVA_HOME and ANDROID_HOME (or put them in local.properties), then run ./build.sh
#
# What it does: fetches the speech model if it is not present, runs every unit test, and
# assembles the debug APK. The tutor model files are NOT part of this step; scripts/add-models.sh
# puts them into the built APK, because the Android Gradle Plugin cannot pack ~1 GB assets.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

: "${JAVA_HOME:?set JAVA_HOME to a JDK 17}"
: "${ANDROID_HOME:?set ANDROID_HOME to an Android SDK with platform 35}"
GRADLE="${GRADLE:-gradle}"

ASR_ZIP="app/src/main/assets/models/vosk-model-small-en-us-0.15.zip"
ASR_SHA="30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498"
if [ ! -f "$ASR_ZIP" ]; then
  echo "fetching the offline speech model (Apache-2.0, ~41 MB)..."
  mkdir -p "$(dirname "$ASR_ZIP")"
  curl -fL --retry 3 -o "$ASR_ZIP.part" https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip
  echo "$ASR_SHA  $ASR_ZIP.part" | sha256sum -c -
  mv "$ASR_ZIP.part" "$ASR_ZIP"
fi

"$GRADLE" :app:testDebugUnitTest :app:assembleDebug --no-daemon \
  -Dorg.gradle.jvmargs="-Xmx1400m -XX:MaxMetaspaceSize=512m" \
  -Pkotlin.compiler.execution.strategy=in-process

APK="app/build/outputs/apk/debug/app-debug.apk"
echo
echo "APK: $APK ($(stat -c%s "$APK") bytes)"
sha256sum "$APK"
echo "Next, to put both tutor models inside the APK: scripts/add-models.sh"
