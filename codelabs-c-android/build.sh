#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

PROJ_DIR="$(cd "$(dirname "$0")" && pwd)"
BUILD_DIR="$PROJ_DIR/build"
ANDROID_JAR="$PROJ_DIR/tools/android.jar"
KEYSTORE="$PROJ_DIR/tools/debug.keystore"
OUT_APK="$PROJ_DIR/CodelabsC-arm64.apk"

rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/res_compiled" "$BUILD_DIR/gen" "$BUILD_DIR/classes" "$BUILD_DIR/dex"

echo "[1/6] Compiling resources with aapt2..."
aapt2 compile --dir "$PROJ_DIR/res" -o "$BUILD_DIR/res_compiled/resources.zip"

echo "[2/6] Linking resources and manifest..."
aapt2 link \
    -o "$BUILD_DIR/unsigned.apk" \
    -I "$ANDROID_JAR" \
    --manifest "$PROJ_DIR/AndroidManifest.xml" \
    --java "$BUILD_DIR/gen" \
    -A "$PROJ_DIR/assets" \
    --min-sdk-version 24 \
    --target-sdk-version 34 \
    "$BUILD_DIR/res_compiled/resources.zip"

echo "[3/6] Compiling Java sources..."
JAVA_FILES=$(find "$PROJ_DIR/src" "$BUILD_DIR/gen" -name "*.java")
javac \
    --release 11 \
    -classpath "$ANDROID_JAR" \
    -d "$BUILD_DIR/classes" \
    $JAVA_FILES

echo "[4/6] Converting bytecode to DEX with d8..."
CLASS_FILES=$(find "$BUILD_DIR/classes" -name "*.class")
d8 \
    --min-api 24 \
    --lib "$ANDROID_JAR" \
    --output "$BUILD_DIR/dex" \
    $CLASS_FILES

echo "[5/6] Packaging classes.dex and native libs into APK..."
python3 - "$BUILD_DIR/unsigned.apk" "$BUILD_DIR/dex/classes.dex" "$PROJ_DIR/lib" << 'PY'
import os, sys, zipfile

apk_path, dex_path, lib_root = sys.argv[1], sys.argv[2], sys.argv[3]
with zipfile.ZipFile(apk_path, "a", compression=zipfile.ZIP_DEFLATED) as zf:
    zf.write(dex_path, "classes.dex")
    for root, dirs, files in os.walk(lib_root):
        for fn in files:
            full = os.path.join(root, fn)
            arcname = os.path.join("lib", os.path.relpath(full, lib_root))
            zf.write(full, arcname, compress_type=zipfile.ZIP_DEFLATED)
PY

echo "[6/6] Zipaligning and signing APK..."
zipalign -f 4 "$BUILD_DIR/unsigned.apk" "$BUILD_DIR/aligned.apk"

if [ ! -f "$KEYSTORE" ]; then
    keytool -genkeypair -v \
        -keystore "$KEYSTORE" \
        -alias codelabsc \
        -keyalg RSA \
        -keysize 2048 \
        -validity 10000 \
        -storepass android \
        -keypass android \
        -dname "CN=CodelabsC, OU=Dev, O=ICL, L=ID, S=ID, C=ID" >/dev/null 2>&1
fi

apksigner sign \
    --ks "$KEYSTORE" \
    --ks-key-alias codelabsc \
    --ks-pass pass:android \
    --key-pass pass:android \
    --out "$OUT_APK" \
    "$BUILD_DIR/aligned.apk"

apksigner verify --verbose "$OUT_APK" | head -n 10
echo ""
echo "SUCCESS! APK built at: $OUT_APK"
ls -lh "$OUT_APK"
