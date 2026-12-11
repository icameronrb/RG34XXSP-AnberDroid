#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
SDK="${ANDROID_HOME:-/home/cameron/Android/Sdk}"
BT="$SDK/build-tools/36.0.0"
PLATFORM="$SDK/platforms/android-35/android.jar"

BUILD="$ROOT/build"
GEN="$BUILD/gen"
OBJ="$BUILD/obj"
RES_ZIP="$BUILD/res.zip"
APK_UNALIGNED="$BUILD/AnberDroidTweaks-unaligned.apk"
APK_ALIGNED="$BUILD/AnberDroidTweaks-aligned.apk"
APK_SIGNED="$BUILD/AnberDroidTweaks.apk"
KEYSTORE="$BUILD/debug.keystore"

rm -rf "$GEN" "$OBJ" "$BUILD/dex" "$RES_ZIP" "$APK_UNALIGNED" "$APK_ALIGNED" "$APK_SIGNED"
mkdir -p "$GEN" "$OBJ" "$BUILD/dex"

# 1. Compile resources
"$BT/aapt2" compile --dir "$ROOT/app/src/main/res" -o "$RES_ZIP"

# 2. Link resources and generate R.java
"$BT/aapt2" link \
  -I "$PLATFORM" \
  --manifest "$ROOT/app/src/main/AndroidManifest.xml" \
  --java "$GEN" \
  -o "$APK_UNALIGNED" \
  "$RES_ZIP"

# 3. Compile Java sources
javac --release 11 \
  -classpath "$PLATFORM" \
  -d "$OBJ" \
  "$GEN"/com/anberdroid/tweaks/R.java \
  "$ROOT"/app/src/main/java/com/anberdroid/tweaks/*.java

# 4. Dex classes
mapfile -t CLASSES < <(find "$OBJ" -name '*.class')
"$BT/d8" --lib "$PLATFORM" --min-api 29 --output "$BUILD/dex" "${CLASSES[@]}"

# 5. Add classes.dex to APK
(cd "$BUILD/dex" && zip -q "$APK_UNALIGNED" classes.dex)

# 6. Align APK
"$BT/zipalign" -f -p 4 "$APK_UNALIGNED" "$APK_ALIGNED"

# 7. Sign APK (debug keystore)
if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -v \
    -keystore "$KEYSTORE" \
    -storepass android -keypass android \
    -alias androiddebugkey \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=AnberDroid,O=AnberDroid,C=US" >/dev/null 2>&1
fi

"$BT/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-pass pass:android \
  --key-pass pass:android \
  --out "$APK_SIGNED" \
  "$APK_ALIGNED"

echo "Built: $APK_SIGNED"
