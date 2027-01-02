#!/usr/bin/env bash
# Compile from source without a signing key. Requires fdroid/prepare.sh first.
set -euo pipefail
cd "$(dirname "$0")/.."
source fdroid/toolchain-env.sh
umask 022
[[ "$(node --version)" = v24.24.0 ]]
[[ "$(rustc --version | awk '{print $2}')" = 1.101.0 ]]
[[ "$(javac -version 2>&1)" =~ ^javac\ 21([.]|$) ]]
BT="$ANDROID_BUILD_TOOLS"
PLATFORM="$ANDROID_JAR"
NDK="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin"
test -f "$PLATFORM"
test -x "$BT/aapt2"
test -x "$NDK/aarch64-linux-android26-clang"
# The cached Maven Central archives must match the public SHA-256 allowlist.
JAR="$TORRENT_DEPS/libtorrent4j-2.1.0-39.jar"
NATIVE="$TORRENT_DEPS/libtorrent4j-android-arm64-2.1.0-39.jar"
test -f "$JAR" && test -f "$NATIVE"
./fetch-torrent-deps.sh
# Build the UI and native Rust engine independently of the previous signed APK.
(cd ui && npm run build)
export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$NDK/aarch64-linux-android26-clang"
export CC_aarch64_linux_android="$NDK/aarch64-linux-android26-clang"
export CXX_aarch64_linux_android="$NDK/aarch64-linux-android26-clang++"
export AR_aarch64_linux_android="$NDK/llvm-ar"
export CARGO_BUILD_JOBS="${CARGO_BUILD_JOBS:-4}"
export CARGO_NET_OFFLINE=true
export CARGO_ENCODED_RUSTFLAGS="$(printf '%s\037%s\037%s\037%s\037%s\037%s'   -C 'link-arg=-Wl,-z,max-page-size=16384'   "--remap-path-prefix=$ROOT=/src/spectradown"   "--remap-path-prefix=$CARGO_HOME=/src/cargo"   "--remap-path-prefix=$(rustc --print sysroot)=/src/rust"   "--remap-path-prefix=$ANDROID_NDK_HOME=/src/ndk")"
export CFLAGS_aarch64_linux_android="-ffile-prefix-map=$ROOT=/src/spectradown -ffile-prefix-map=$CARGO_HOME=/src/cargo"
cargo build --locked --offline --target aarch64-linux-android --release -p prism-mobile-native
WORK="$ROOT/.fdroid-build"
OUT="$ROOT/output"
rm -rf "$WORK"
mkdir -p "$WORK"/{classes,resources,dex,assets/ui,extra/lib/arm64-v8a} "$OUT"
cp -a ui/dist/. "$WORK/assets/ui/"
cp -a android/assets/. "$WORK/assets/"
"$BT/aapt2" compile --dir android/res -o "$WORK/resources.zip"
"$BT/aapt2" link -I "$PLATFORM" --manifest android/AndroidManifest.xml --java "$WORK/resources" -A "$WORK/assets" -o "$WORK/base.apk" "$WORK/resources.zip"
mapfile -d '' javafiles < <(find android/src "$WORK/resources" -name '*.java' -print0 | sort -z)
javac --release 8 -cp "$PLATFORM:$JAR" -d "$WORK/classes" "${javafiles[@]}"
mapfile -d '' classfiles < <(find "$WORK/classes" -name '*.class' -print0 | sort -z)
"$BT/d8" --release --min-api 26 --lib "$PLATFORM" --output "$WORK/dex" "$JAR" "${classfiles[@]}"
cp "$CARGO_TARGET_DIR/aarch64-linux-android/release/libprism_mobile.so" "$WORK/extra/lib/arm64-v8a/"
unzip -p "$NATIVE" lib/arm64-v8a/libtorrent4j.so > "$WORK/extra/lib/arm64-v8a/libtorrent4j.so"
cp "$WORK"/dex/classes*.dex "$WORK/extra/"
python3 fdroid/pack-apk.py "$WORK/base.apk" "$WORK/extra" "$WORK/unsigned.apk"
"$BT/zipalign" -f -P 16 4 "$WORK/unsigned.apk" "$OUT/SpectraDown-unsigned-arm64.apk"
"$BT/zipalign" -c -P 16 4 "$OUT/SpectraDown-unsigned-arm64.apk"
"$BT/aapt" dump badging "$OUT/SpectraDown-unsigned-arm64.apk" | sed -n '1,20p'
sha256sum "$OUT/SpectraDown-unsigned-arm64.apk"
