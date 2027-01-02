#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
TOOLS="${ANDROID_TOOLS:-$(cd .. && pwd)/.android-tools}"
BT="${ANDROID_BUILD_TOOLS:-$TOOLS/android-15}"
PLATFORM="${ANDROID_JAR:-$TOOLS/android-35/android.jar}"
JDK="${JAVA_HOME:-$TOOLS/jdk}"
export PATH="$JDK/bin:$PATH"
TARGET="${CARGO_TARGET_DIR:-$(cd .. && pwd)/.rust-target}"
OUT="${OUTPUT_DIR:-$(pwd)/output}"
DEPS="${TORRENT_DEPS:-$(pwd)/.build/torrent-deps}"
export TORRENT_DEPS="$DEPS"
./fetch-torrent-deps.sh
TORRENT_JAR="$DEPS/libtorrent4j-2.1.0-39.jar"
TORRENT_NATIVE="$DEPS/libtorrent4j-android-arm64-2.1.0-39.jar"
mkdir -p "$OUT" .build/classes .build/resources .build/dex .build/assets/ui
rm -rf .build/assets/* .build/classes/* .build/dex/* .build/resources/* .build/package
mkdir -p .build/assets/ui
cp -a ui/dist/. .build/assets/ui/
cp -a android/assets/. .build/assets/
"$BT/aapt2" compile --dir android/res -o .build/resources.zip
"$BT/aapt2" link -I "$PLATFORM" --manifest android/AndroidManifest.xml --java .build/resources -A .build/assets -o .build/base.apk .build/resources.zip
javac --release 8 -cp "$PLATFORM:$TORRENT_JAR" -d .build/classes $(find android/src .build/resources -name '*.java')
"$BT/d8" --release --min-api 26 --lib "$PLATFORM" --output .build/dex "$TORRENT_JAR" $(find .build/classes -name '*.class')
mkdir -p .build/package/lib/arm64-v8a
if [ -n "${PRISM_NATIVE_LIBRARY:-}" ]; then
    cp "$PRISM_NATIVE_LIBRARY" .build/package/lib/arm64-v8a/libprism_mobile.so
else
    cp "$TARGET/aarch64-linux-android/release/libprism_mobile.so" .build/package/lib/arm64-v8a/
fi
unzip -p "$TORRENT_NATIVE" lib/arm64-v8a/libtorrent4j.so > .build/package/lib/arm64-v8a/libtorrent4j.so
cp .build/dex/classes*.dex .build/package/
cp .build/base.apk .build/unsigned.apk
(cd .build/package && zip -q -0 ../unsigned.apk classes*.dex lib/arm64-v8a/*.so)
"$BT/zipalign" -f -P 16 4 .build/unsigned.apk .build/aligned.apk
KEY="${PRISM_KEYSTORE:-$(pwd)/.build/prism-mobile-signing.p12}"
if [ ! -f "$KEY" ]; then echo "Matching Prism Mobile signing key required"; exit 1; fi
"$BT/apksigner" sign --ks "$KEY" --ks-pass env:PRISM_KEYSTORE_PASSWORD --ks-key-alias prism-mobile --out "$OUT/SpectraDown-1.0.0-beta.4-arm64.apk" .build/aligned.apk
"$BT/apksigner" verify --verbose --print-certs "$OUT/SpectraDown-1.0.0-beta.4-arm64.apk"
"$BT/aapt" dump badging "$OUT/SpectraDown-1.0.0-beta.4-arm64.apk" | sed -n '1,25p'
