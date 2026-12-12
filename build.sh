#!/bin/bash
# Build the 3万天 watch APK: aapt2 + javac + d8 + apksigner, no Gradle.
set -e
cd "$(dirname "$0")"

SDK_JAR=/opt/android-sdk/platforms/android-28/android.jar
D8_JAR=/opt/android-sdk/build-tools/34.0.0/lib/d8.jar
BT=/usr/lib/android-sdk/build-tools/29.0.3
AAPT2="$BT/aapt2"
ZIPALIGN="$BT/zipalign"
APKSIGNER="$BT/apksigner"

rm -rf build
mkdir -p build/gen build/classes build/dex build/res

echo "[1/6] icon"
# python3 make_icon.py  # 使用提供的 PNG

VERSION_CODE=$(grep -o 'android:versionCode="[0-9]*"' AndroidManifest.xml | grep -o '[0-9]*')
VERSION_NAME=$(grep -o 'android:versionName="[^"]*"' AndroidManifest.xml | sed 's/.*="//;s/"//')
echo "[2/6] resources ($VERSION_CODE $VERSION_NAME)"
"$AAPT2" compile --dir res -o build/res.zip
"$AAPT2" link \
  -o build/app.ap_ \
  -I "$SDK_JAR" \
  --manifest AndroidManifest.xml \
  --auto-add-overlay \
  -R build/res.zip \
  --java build/gen \
  --min-sdk-version 26 \
  --target-sdk-version 27 \
  --version-code "$VERSION_CODE" \
  --version-name "$VERSION_NAME"

echo "[3/6] javac"
find src build/gen -name '*.java' > build/sources.txt
javac --release 8 -nowarn -encoding UTF-8 \
  -cp "$SDK_JAR" \
  -d build/classes \
  @build/sources.txt 2>&1 | grep -v "warning: \[options\]" || true
[ -f build/classes/com/YukioZola/ThirtyThousandDays/MainActivity.class ] || { echo "javac failed"; exit 1; }

echo "[4/6] dex"
find build/classes -name '*.class' > build/classes.txt
java -cp "$D8_JAR" com.android.tools.r8.D8 \
  --release --lib "$SDK_JAR" --min-api 26 \
  --output build/dex @build/classes.txt

echo "[5/6] package"
python3 - <<'PY'
import zipfile
with zipfile.ZipFile("build/app.ap_") as src, zipfile.ZipFile("build/unsigned.apk", "w", zipfile.ZIP_DEFLATED) as dst:
    for item in src.infolist():
        dst.writestr(item, src.read(item.filename))
    dst.write("build/dex/classes.dex", "classes.dex")
PY
"$ZIPALIGN" -f 4 build/unsigned.apk build/aligned.apk

echo "[6/6] sign"
KEYSTORE=keystore.jks
if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -keystore "$KEYSTORE" -alias days3w \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass days3w -keypass days3w \
    -dname "CN=3W Days, OU=dsh, O=dsh, L=earth, C=CN" >/dev/null 2>&1
fi
mkdir -p dist
"$APKSIGNER" sign --ks "$KEYSTORE" --ks-pass pass:days3w --key-pass pass:days3w \
  --out dist/3wantian.apk build/aligned.apk
"$APKSIGNER" verify dist/3wantian.apk | head -2
ls -lh dist/3wantian.apk
echo DONE
