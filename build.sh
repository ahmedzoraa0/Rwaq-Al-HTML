#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Set ANDROID_HOME to the Android SDK directory}"
: "${KEYSTORE:?Set KEYSTORE to a PKCS12 signing file}"
: "${KS_PASS:?Set KS_PASS to the signing password}"
BT="${BT:-$ANDROID_HOME/build-tools/35.0.0}"
JAR="${ANDROID_JAR:-$ANDROID_HOME/platforms/android-35/android.jar}"
VERSION=$(sed -n 's/.*android:versionName="\([0-9.]*\)".*/\1/p' AndroidManifest.xml)
[[ "$VERSION" =~ ^[0-9]+[.][0-9]+[.][0-9]+$ ]] || { echo "Invalid versionName"; exit 1; }
APK="Riwaq-$VERSION.apk"
grep -Fq "رواق الـHTML · $VERSION</p>" assets/app.js || { echo "Settings version differs from AndroidManifest.xml"; exit 1; }
OUT=$(mktemp -d)
trap 'rm -rf "$OUT"' EXIT
mkdir "$OUT"/{gen,cls,dex}
"$BT/aapt2" compile --dir res -o "$OUT/res.zip"
FLAGS=()
if [[ "${RIWAQ_CI:-0}" == 1 ]]; then
  FLAGS+=(--rename-manifest-package com.localpages.shelf.ci)
fi
"$BT/aapt2" link "${FLAGS[@]}" -I "$JAR" -o "$OUT/bare.apk" --manifest AndroidManifest.xml --java "$OUT/gen" -A assets "$OUT/res.zip"
java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -encoding UTF-8 -bootclasspath "$JAR:$BT/core-lambda-stubs.jar" -d "$OUT/cls" src/*.java "$OUT"/gen/com/localpages/shelf/R.java
java -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 --release --lib "$JAR" --min-api 26 --output "$OUT/dex" $(find "$OUT/cls" -name '*.class')
(cd "$OUT/dex" && zip -q ../bare.apk classes.dex)
"$BT/zipalign" -f 4 "$OUT/bare.apk" "$OUT/aligned.apk"
java -jar "$BT/lib/apksigner.jar" sign --ks "$KEYSTORE" --ks-pass env:KS_PASS --out "$APK" "$OUT/aligned.apk"
java -jar "$BT/lib/apksigner.jar" verify --verbose "$APK"
