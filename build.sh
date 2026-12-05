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

# Versión: se puede cambiar sin editar el script, p. ej.
#   VERSION_CODE=22 VERSION_NAME=1.0 ./build.sh
VERSION_CODE="${VERSION_CODE:-22}"
VERSION_NAME="${VERSION_NAME:-1.0}"

# Comprobar que existen las herramientas antes de empezar.
for need in "$JAVA_HOME/bin/javac" "$BT/aapt2" "$BT/d8" "$BT/zipalign" "$BT/apksigner" "$PLATFORM"; do
  if [ ! -e "$need" ]; then
    echo "ERROR: falta $need" >&2
    echo "Descarga el JDK 17 en tools/ y el Android SDK (build-tools 34.0.0, platform android-34) en sdk/." >&2
    exit 1
  fi
done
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
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME"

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

# Firma. Si defines RELEASE_KEYSTORE y RELEASE_KS_PASS se usa tu keystore
# propia (la contraseña va por variable de entorno, nunca escrita aquí):
#   RELEASE_KEYSTORE=/ruta/release.jks RELEASE_KS_PASS=... ./build.sh
# Sin ellas se usa la debug.keystore de siempre.
# OJO: Android solo actualiza una app si la firma es la MISMA. Si cambias de
# la debug.keystore a una propia, quien ya tenga la app instalada tendrá que
# desinstalarla una vez antes de instalar la nueva.
if [ -n "${RELEASE_KEYSTORE:-}" ] && [ -n "${RELEASE_KS_PASS:-}" ]; then
  echo "== firmando con keystore de release =="
  "$BT/apksigner" sign --ks "$RELEASE_KEYSTORE" --ks-pass env:RELEASE_KS_PASS \
    --key-pass env:RELEASE_KS_PASS \
    --ks-key-alias "${RELEASE_KS_ALIAS:-launcher}" \
    --out "$PWD/launcher-estereo.apk" "$OUT/aligned.apk"
else
  echo "AVISO: firmando con la debug.keystore (clave pública, solo para pruebas)." >&2
  if [ ! -f "$PWD/debug.keystore" ]; then
    keytool -genkeypair -keystore "$PWD/debug.keystore" -storepass android \
      -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 \
      -dname "CN=Android Debug,O=Android,C=US" -noprompt
  fi
  "$BT/apksigner" sign --ks "$PWD/debug.keystore" --ks-pass pass:android \
    --key-pass pass:android --ks-key-alias androiddebugkey \
    --out "$PWD/launcher-estereo.apk" "$OUT/aligned.apk"
fi

echo "== verify =="
"$BT/apksigner" verify --verbose "$PWD/launcher-estereo.apk"
"$BT/aapt2" dump badging "$PWD/launcher-estereo.apk" | head -20
ls -lh "$PWD/launcher-estereo.apk"

# update.json nuevo, con el sha256 que la app exige desde v20.
# No pisa tu update.json: copia sus campos al que ya publicas.
APK_SHA256="$(python3 -c "import hashlib,sys; print(hashlib.sha256(open(sys.argv[1],'rb').read()).hexdigest())" "$PWD/launcher-estereo.apk")"
cat > "$PWD/update.json.new" <<EOF
{
  "versionCode": $VERSION_CODE,
  "versionName": "$VERSION_NAME",
  "apkUrl": "${APK_URL:-https://github.com/TrinitMuse/launcher-estereo/releases/download/v1.0/launcher-estereo.apk}",
  "sha256": "$APK_SHA256"
}
EOF
echo "== sha256: $APK_SHA256"
echo "== update.json.new generado (revisa apkUrl y súbelo junto al APK)"
