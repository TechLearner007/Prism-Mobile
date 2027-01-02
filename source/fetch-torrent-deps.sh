#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
dir="${TORRENT_DEPS:-$(pwd)/.build/torrent-deps}"
mkdir -p "$dir"
v=2.1.0-39
base=https://repo.maven.apache.org/maven2/org/libtorrent4j
for artifact in libtorrent4j libtorrent4j-android-arm64; do
    name="$artifact-$v.jar"
    if [ ! -f "$dir/$name" ]; then
        curl --fail --location --retry 2 --connect-timeout 15 "$base/$artifact/$v/$name" -o "$dir/$name.tmp"
        mv "$dir/$name.tmp" "$dir/$name"
    fi
done
(cd "$dir" && sha256sum -c <<'HASHES'
f3cc58c318c7bcb680c9e20fd69695dd149602f33ccd953f932790dc771a4e35  libtorrent4j-2.1.0-39.jar
59aa4c32c0dc62c95e24c2e3fdf805624625a1f8214e2442fae492e381ecbbdc  libtorrent4j-android-arm64-2.1.0-39.jar
HASHES
)
