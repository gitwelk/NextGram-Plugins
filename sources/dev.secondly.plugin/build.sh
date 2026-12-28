#!/bin/sh
# usage: ./build.sh [keystore.p12] [password] [alias]
# Needs JDK 17+, Android SDK with d8/android.jar, NextGram SDK jars, python3.
set -eu
cd "$(dirname "$0")"

KEYSTORE="${1:-${NGP_KEYSTORE:-secondly.p12}}"
STORE_PASS="${2:-${NGP_STORE_PASS:-android}}"
ALIAS="${3:-${NGP_KEY_ALIAS:-secondly}}"
KEY_PASS="${NGP_KEY_PASS:-$STORE_PASS}"

SDK_DIR="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/tmp/opencode/sdk-build/android-sdk}}"
if [ -d "$SDK_DIR/build-tools" ]; then
  BUILD_TOOLS="$(find "$SDK_DIR/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -1)"
else
  BUILD_TOOLS=""
fi
D8="${D8:-$BUILD_TOOLS/d8}"
if [ ! -x "$D8" ]; then
  echo "d8 не найден (SDK_DIR=$SDK_DIR)" >&2
  exit 1
fi

ANDROID_JAR="${ANDROID_JAR:-$SDK_DIR/platforms/android-36/android.jar}"
if [ ! -f "$ANDROID_JAR" ]; then
  ANDROID_JAR="$(find "$SDK_DIR/platforms" -name android.jar | sort -V | tail -1)"
fi
if [ ! -f "$ANDROID_JAR" ]; then
  echo "android.jar не найден (SDK_DIR=$SDK_DIR)" >&2
  exit 1
fi

SDK_LIBS="${NGP_SDK_DIR:-/tmp/opencode/sdk-build/sdk-libs}"
SDK_JAR="$SDK_LIBS/nextgram-plugin-sdk.jar"
SDK_ANDROID_JAR="$SDK_LIBS/nextgram-plugin-sdk-android.jar"
if [ ! -f "$SDK_JAR" ]; then
  echo "nextgram-plugin-sdk.jar не найден (NGP_SDK_DIR=$SDK_LIBS)" >&2
  exit 1
fi

VERSION="$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1], encoding="utf-8"))["version"])' plugin.json)"
OUTPUT="dist/secondly-$VERSION.ngp"

rm -rf build
mkdir -p build/stubs build/classes build/dex build/pkg/android/dex build/pkg/assets dist

# Host class stub: compile-time only, never packaged.
javac --release 17 -encoding utf-8 -d build/stubs \
  stubs/org/telegram/messenger/time/FastDateFormat.java
jar --create --file build/stubs.jar -C build/stubs .

# Plugin sources against the real NextGram SDK, Android platform and the host stub.
CP="build/stubs:$SDK_JAR:$ANDROID_JAR"
if [ -f "$SDK_ANDROID_JAR" ]; then CP="$CP:$SDK_ANDROID_JAR"; fi
javac --release 17 -encoding utf-8 -g:none -cp "$CP" -d build/classes \
  $(find src -name '*.java' -type f | sort)
jar --create --file build/classes.jar -C build/classes .

D8_ARGS="--min-api 23 --output build/dex --classpath build/classes.jar --lib build/stubs.jar --lib $SDK_JAR --lib $ANDROID_JAR"
if [ -f "$SDK_ANDROID_JAR" ]; then D8_ARGS="$D8_ARGS --lib $SDK_ANDROID_JAR"; fi
# shellcheck disable=SC2086
"$D8" $D8_ARGS build/classes.jar
cp build/dex/classes.dex build/pkg/android/dex/classes.dex
cp plugin.json README.md build/pkg/
cp assets/icon.png build/pkg/assets/

python3 - build/pkg "$OUTPUT" <<'PY'
import sys
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED

root = Path(sys.argv[1])
out = Path(sys.argv[2])
out.parent.mkdir(parents=True, exist_ok=True)
with ZipFile(out, "w", ZIP_DEFLATED) as archive:
    for path in sorted(root.rglob("*")):
        if path.is_file():
            archive.write(path, path.relative_to(root).as_posix())
PY

jarsigner -keystore "$KEYSTORE" -storepass "$STORE_PASS" -keypass "$KEY_PASS" \
  -sigfile NGP -digestalg SHA-256 -sigalg SHA256withECDSA "$OUTPUT" "$ALIAS"
jarsigner -verify -keystore "$KEYSTORE" -storepass "$STORE_PASS" "$OUTPUT" >/dev/null
rm -rf build
echo "built signed package: $OUTPUT"
