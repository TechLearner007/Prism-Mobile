#!/usr/bin/env bash
# Sourced by both the dependency preparation and build scripts.
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd -P)"
export PATH="$HOME/.local/spectradown-node-24.24.0/bin:$HOME/.cargo/bin:$PATH"
export CARGO_HOME="${CARGO_HOME:-$HOME/.cargo}"
export ANDROID_HOME="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
: "${ANDROID_HOME:?Set ANDROID_HOME to the Android SDK directory}"
export ANDROID_NDK_HOME="${ANDROID_NDK_HOME:-$ANDROID_HOME/ndk/27.2.12479018}"
export ANDROID_BUILD_TOOLS="${ANDROID_BUILD_TOOLS:-$ANDROID_HOME/build-tools/35.0.0}"
export ANDROID_JAR="${ANDROID_JAR:-$ANDROID_HOME/platforms/android-36/android.jar}"
export TORRENT_DEPS="${TORRENT_DEPS:-$ROOT/.fdroid-cache/torrent}"
export CARGO_TARGET_DIR="${CARGO_TARGET_DIR:-$ROOT/.fdroid-cache/target}"
export CARGO_INCREMENTAL=0
export LC_ALL=C.UTF-8 TZ=UTC
export SOURCE_DATE_EPOCH=315532800
