#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_HOME:?Set ANDROID_HOME}"
BT="${BT:-$ANDROID_HOME/build-tools/35.0.0}"
JAR="${ANDROID_JAR:-$ANDROID_HOME/platforms/android-35/android.jar}"
if grep -Ei "android.webkit|ServerSocket|127[.]0[.]0[.]1|android.permission.INTERNET" src/*.java AndroidManifest.xml; then exit 1; fi
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
mkdir "$TMP"/{gen,cls}
"$BT/aapt2" compile --dir res -o "$TMP/res.zip"
"$BT/aapt2" link -I "$JAR" -o "$TMP/temp.apk" --manifest AndroidManifest.xml --java "$TMP/gen" "$TMP/res.zip"
java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -encoding UTF-8 -bootclasspath "$JAR:$BT/core-lambda-stubs.jar" -d "$TMP/cls" src/*.java "$TMP"/gen/com/localpages/shelf/R.java tests/CheckLocal.java
cd "$TMP"
java -cp "$TMP/cls:$JAR" com.localpages.shelf.CheckLocal
