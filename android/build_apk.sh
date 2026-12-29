#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SDK="${ANDROID_HOME:-/opt/android-sdk}"
BUILD_TOOLS="$SDK/build-tools/35.0.0"
PLATFORM_JAR="$SDK/platforms/android-35/android.jar"

BUILD_DIR="$SCRIPT_DIR/build"
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/compiled_res" "$BUILD_DIR/gen" "$BUILD_DIR/classes" "$BUILD_DIR/dex"

echo "1) Compiling Android resources..."
"$BUILD_TOOLS/aapt2" compile --dir "$SCRIPT_DIR/res" -o "$BUILD_DIR/compiled_res.zip"

echo "2) Linking resources & generating R.java..."
"$BUILD_TOOLS/aapt2" link \
    --proto-format \
    -I "$PLATFORM_JAR" \
    --manifest "$SCRIPT_DIR/AndroidManifest.xml" \
    -R "$BUILD_DIR/compiled_res.zip" \
    --java "$BUILD_DIR/gen" \
    -o "$BUILD_DIR/base.apk" \
    --auto-add-overlay

# Convert proto APK to standard binary APK format for zipalign/apksigner
"$BUILD_TOOLS/aapt2" link \
    -I "$PLATFORM_JAR" \
    --manifest "$SCRIPT_DIR/AndroidManifest.xml" \
    -R "$BUILD_DIR/compiled_res.zip" \
    -o "$BUILD_DIR/unsigned.apk" \
    --auto-add-overlay

echo "3) Compiling Java sources..."
javac -source 11 -target 11 \
    -cp "$PLATFORM_JAR" \
    -d "$BUILD_DIR/classes" \
    "$BUILD_DIR/gen/com/hyochanie555/mybudongsan/R.java" \
    "$SCRIPT_DIR/src/com/hyochanie555/mybudongsan/MainActivity.java"

echo "4) Converting classes to DEX..."
"$BUILD_TOOLS/d8" \
    --lib "$PLATFORM_JAR" \
    --min-api 26 \
    --output "$BUILD_DIR/dex" \
    $(find "$BUILD_DIR/classes" -name "*.class")

echo "5) Packaging classes.dex into APK..."
cp "$BUILD_DIR/unsigned.apk" "$BUILD_DIR/unaligned.apk"
(cd "$BUILD_DIR/dex" && zip -q "$BUILD_DIR/unaligned.apk" classes.dex)

echo "6) Aligning APK..."
"$BUILD_TOOLS/zipalign" -f -p 4 "$BUILD_DIR/unaligned.apk" "$BUILD_DIR/aligned.apk"

KEYSTORE="${KEYSTORE_PATH:-$BUILD_DIR/mybudongsan-release.keystore}"
KEY_ALIAS="${KEY_ALIAS:-mybudongsan}"
KEY_PASS="${KEY_PASS:-mybudongsan2026}"

if [ ! -f "$KEYSTORE" ]; then
    echo "7) Generating signing keystore..."
    keytool -genkeypair -v \
        -keystore "$KEYSTORE" \
        -alias "$KEY_ALIAS" \
        -keyalg RSA \
        -keysize 2048 \
        -validity 10000 \
        -storepass "$KEY_PASS" \
        -keypass "$KEY_PASS" \
        -dname "CN=myBudongsan, OU=Personal, O=hyochanie555, L=Seoul, C=KR"
fi

echo "8) Signing APK..."
"$BUILD_TOOLS/apksigner" sign \
    --ks "$KEYSTORE" \
    --ks-key-alias "$KEY_ALIAS" \
    --ks-pass "pass:$KEY_PASS" \
    --key-pass "pass:$KEY_PASS" \
    --v1-signing-enabled true \
    --v2-signing-enabled true \
    --v3-signing-enabled true \
    --out "$BUILD_DIR/myBudongsan.apk" \
    "$BUILD_DIR/aligned.apk"

echo "9) Verifying APK signature..."
"$BUILD_TOOLS/apksigner" verify --verbose "$BUILD_DIR/myBudongsan.apk" | head -n 10
ls -lh "$BUILD_DIR/myBudongsan.apk"
