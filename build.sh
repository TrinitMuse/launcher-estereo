#!/bin/bash
# Build Launcher Estéreo APK sin Gradle: aapt2 + javac + d8 + apksigner.
set -e
cd "$(dirname "$0")"
export JAVA_HOME="$PWD/tools/jdk-17.0.21.1+2"
export PATH="$JAVA_HOME/bin:$PATH"
SDK="$PWD/sdk"
BT="$SDK/build-tools/34.0.0"
PLATFORM="$SDK/platforms/android-34/android.jar"
APP="$PWD/app/src/main"
OUT="$PWD/build"
rm -rf "$OUT" && mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "== aapt2 compile =="
"$BT/aapt2" compile --dir "$APP/res" -o "$OUT/compiled.zip"

echo "== aapt2 link =="
"$BT/aapt2" link -I "$PLATFORM" \
  --manifest "$APP/AndroidManifest.xml" \
  --java "$OUT/gen" \
  -o "$OUT/unsigned.apk" \
  "$OUT/compiled.zip" \
  --auto-add-overlay \
  --min-sdk-version 28 --target-sdk-version 34 \
  --version-code 18 --version-name 1.0

echo "== javac =="
find "$APP/java" "$OUT/gen" -name "*.java" > "$OUT/sources.txt"
javac --release 8 -encoding UTF-8 -cp "$PLATFORM" -d "$OUT/classes" @"$OUT/sources.txt"

echo "== d8 (dex) =="
(cd "$OUT/classes" && jar cf "$OUT/classes.jar" .)
"$BT/d8" --min-api 28 --output "$OUT/dex" --lib "$PLATFORM" "$OUT/classes.jar"

echo "== add dex + align + sign =="
python3 - "$OUT/unsigned.apk" "$OUT/dex/classes.dex" <<'PY'
import sys, zipfile, shutil
src, dex, = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(src, 'a', zipfile.ZIP_DEFLATED) as z:
    z.write(dex, 'classes.dex')
PY
"$BT/zipalign" -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

if [ ! -f "$PWD/debug.keystore" ]; then
  keytool -genkeypair -keystore "$PWD/debug.keystore" -storepass android \
    -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US" -noprompt
fi
"$BT/apksigner" sign --ks "$PWD/debug.keystore" --ks-pass pass:android \
  --key-pass pass:android --ks-key-alias androiddebugkey \
  --out "$PWD/launcher-estereo.apk" "$OUT/aligned.apk"

echo "== verify =="
"$BT/apksigner" verify --verbose "$PWD/launcher-estereo.apk"
"$BT/aapt2" dump badging "$PWD/launcher-estereo.apk" | head -20
ls -lh "$PWD/launcher-estereo.apk"
