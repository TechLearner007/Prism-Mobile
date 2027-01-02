#!/usr/bin/env bash
# Internet-enabled dependency preparation. No signing key or APK is needed.
set -euo pipefail
cd "$(dirname "$0")/.."
source fdroid/toolchain-env.sh
if [[ "$(node --version)" != "v24.24.0" ]]; then
  echo "Install the pinned Node.js version using fdroid/install-node.sh first." >&2; exit 2
fi
test "$(rustc --version | awk '{print $2}')" = 1.101.0
rustc --print target-libdir --target aarch64-linux-android | xargs -r test -d
mkdir -p "$CARGO_HOME" "$TORRENT_DEPS"
cargo fetch --locked
(cd ui && npm ci --ignore-scripts --no-audit --no-fund)
./fetch-torrent-deps.sh
