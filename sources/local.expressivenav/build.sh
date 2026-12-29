#!/usr/bin/env bash
# Run after compiling the two SDK modules in NextGram.
set -euo pipefail
ng="$(cd "${1:?NextGram checkout required}" && pwd)"
src="$(cd "$(dirname "$0")" && pwd)"
out="${2:?output .ngp required}"
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
api="$tmp/nextgram-plugin-sdk/build/classes/java/main"
android="$tmp/nextgram-plugin-sdk-android/build/intermediates/javac/debug/compileDebugJavaWithJavac/classes"
mkdir -p "$api" "$android" "$tmp/docs/plugins/tools"
cp -R "$ng/nextgram-plugin-sdk/build/classes/java/main/." "$api/"
cp -R "$ng/nextgram-plugin-sdk-android/build/intermediates/javac/debug/compileDebugJavaWithJavac/classes/." "$android/"
cp "$ng/docs/plugins/tools/build-ngp.sh" "$tmp/docs/plugins/tools/"
# Compile-only ABI. Do not package upstream classes or alter the SDK build.
storage="$ng/TMessagesProj/src/main/java/org/telegram/messenger/MessagesStorage.java"
grep -q 'public static MessagesStorage getInstance(int ' "$storage"
grep -q 'public void readAllDialogs(int ' "$storage"
cat >"$tmp/MessagesStorage.java" <<'JAVA'
package org.telegram.messenger;
public abstract class MessagesStorage {
    public static native MessagesStorage getInstance(int account);
    public abstract void readAllDialogs(int folder);
}
JAVA
javac --release 17 -cp "$api:${ANDROID_HOME:-$ANDROID_SDK_ROOT}/platforms/android-36/android.jar" \
    -d "$android" "$tmp/MessagesStorage.java" $(find "$ng/nextgram-plugin-sdk-internal/src/main" -name '*.java')
bash "$tmp/docs/plugins/tools/build-ngp.sh" "$src" "$out"
