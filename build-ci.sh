#!/usr/bin/env bash
# Build a separate installable package without access to production credentials.
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Set ANDROID_HOME to the Android SDK directory}"
BT="${BT:-$ANDROID_HOME/build-tools/35.0.0}"
TMP_BUILD=$(mktemp -d)
trap 'rm -rf "$TMP_BUILD"' EXIT
cp -R AndroidManifest.xml assets res src build.sh "$TMP_BUILD/"
mkdir -p dist
(
  cd "$TMP_BUILD"
  # Keep Java class names and R references unchanged. AAPT2 remaps only the app ID.
  sed -i '/name="app_name"/s@</string>@ (CI)</string>@' res/values/style.xml
  sed -i s/com.localpages.shelf.archive/com.localpages.shelf.ci.archive/ AndroidManifest.xml
  sed -i s/com.localpages.shelf.update/com.localpages.shelf.ci.update/ AndroidManifest.xml
  export KEYSTORE="$TMP_BUILD/ci.p12"
  KS_PASS=$(openssl rand -hex 24)
  export KS_PASS
  keytool -genkeypair -alias riwaq-ci -keystore "$KEYSTORE" -storetype PKCS12 \
    -storepass:env KS_PASS -keyalg RSA -keysize 2048 -validity 365 \
    -dname 'CN=Riwaq Test Build'
  RIWAQ_CI=1 bash build.sh
  badge=$("$BT/aapt" dump badging Riwaq-*.apk)
  grep -Fq "package: name='com.localpages.shelf.ci'" <<< "$badge"
  grep -Fq "launchable-activity: name='com.localpages.shelf.Main'" <<< "$badge"
  "$BT/zipalign" -c 4 Riwaq-*.apk
)
for apk in "$TMP_BUILD"/Riwaq-*.apk; do
  name=$(basename "$apk" .apk)
  cp "$apk" "dist/$name-ci.apk"
  (cd dist && sha256sum "$name-ci.apk" > "$name-ci.apk.sha256")
done
