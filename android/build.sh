#!/usr/bin/env bash
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
if [[ -n "${ANDROID_SDK_ROOT:-}" ]]; then
  bt="${ANDROID_BUILD_TOOLS:-$ANDROID_SDK_ROOT/build-tools/35.0.0}"
  platform="$ANDROID_SDK_ROOT/platforms/android-35/android.jar"
else
  bt="${ANDROID_BUILD_TOOLS:?Set ANDROID_BUILD_TOOLS or ANDROID_SDK_ROOT}"
  platform="${ANDROID_PLATFORM_JAR:?Set ANDROID_PLATFORM_JAR or ANDROID_SDK_ROOT}"
fi
: "${SIGN_KEYSTORE:?Set SIGN_KEYSTORE to your release key store}"
: "${SIGN_KS_PASS:?Export SIGN_KS_PASS as the keystore password}"
stage="$(mktemp -d)"; trap 'rm -rf "$stage"' EXIT
out="${1:-$root/dist/meus-livros-1.0.0.apk}"
mkdir -p "$stage/assets/web" "$stage/classes" "$stage/dex" "$(dirname "$out")"
for f in index.html styles.css app.js data.mjs manifest.webmanifest pwa.js sw.js; do
  cp "$root/$f" "$stage/assets/web/"
done
cp -r "$root/assets" "$stage/assets/web/"
"$bt/aapt2" compile --dir "$root/android/res" -o "$stage/res.zip"
"$bt/aapt2" link -I "$platform" --manifest "$root/android/AndroidManifest.xml" -A "$stage/assets" -o "$stage/base.apk" "$stage/res.zip"
javac --release 8 -cp "$platform" -d "$stage/classes" "$root/android/MainActivity.java"
jar cf "$stage/classes.jar" -C "$stage/classes" .
"$bt/d8" --release --min-api 23 --lib "$platform" --output "$stage/dex" "$stage/classes.jar"
(cd "$stage/dex" && zip -q "$stage/base.apk" classes.dex)
"$bt/zipalign" -f 4 "$stage/base.apk" "$stage/aligned.apk"
sign=()
if [[ -n "${SIGN_KEY_PASS:-}" ]]; then sign+=(--key-pass env:SIGN_KEY_PASS); fi
"$bt/apksigner" sign --ks "$SIGN_KEYSTORE" --ks-key-alias "${SIGN_KEY_ALIAS:-meus-livros}" --ks-pass env:SIGN_KS_PASS "${sign[@]}" --out "$out" "$stage/aligned.apk"
"$bt/apksigner" verify --verbose "$out"
"$bt/zipalign" -c -v 4 "$out" >/dev/null
echo "APK: $out"

