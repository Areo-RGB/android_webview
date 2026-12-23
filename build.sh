#!/usr/bin/env bash
# Lightest possible build: no Gradle, no AndroidX, no resources, 1 Java file.
# aapt2 (manifest only) + javac + d8 + zipalign + apksigner
set -euo pipefail
cd "$(dirname "$0")"

SDK="${ANDROID_HOME:-$HOME/Android/Sdk}"
BT="$SDK/build-tools/35.0.0"
ANDROID_JAR="$SDK/platforms/android-35/android.jar"
MIN_SDK=23
TARGET_SDK=35

rm -rf build && mkdir -p build/classes build/dex

# Debug key (created once, reused so installs upgrade in place)
KEYSTORE="$HOME/.android/debug.keystore"
if [ ! -f "$KEYSTORE" ]; then
  mkdir -p "$(dirname "$KEYSTORE")"
  keytool -genkeypair -keystore "$KEYSTORE" -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1
fi

# 1. Manifest -> unsigned APK skeleton (no res/ at all = smallest APK)
"$BT/aapt2" link -o build/unsigned.apk -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml --min-sdk-version $MIN_SDK --target-sdk-version $TARGET_SDK

# 2. Compile the single Activity
javac -source 17 -target 17 -nowarn -classpath "$ANDROID_JAR" \
  -d build/classes -sourcepath src \
  $(find src -name '*.java')

# 3. DEX it (min-api 23, release = no debug info)
"$BT/d8" --release --min-api $MIN_SDK --lib "$ANDROID_JAR" \
  --output build/dex $(find build/classes -name '*.class')

# 4. Pack dex into APK, align, sign
(cd build/dex && zip -q ../unsigned.apk classes.dex)
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass pass:android --key-pass pass:android \
  --out WebViewLite.apk build/aligned.apk
"$BT/apksigner" verify --verbose WebViewLite.apk

echo "Built: $(pwd)/WebViewLite.apk"
ls -lh WebViewLite.apk
"$BT/aapt2" dump badging WebViewLite.apk | head -5
