#!/usr/bin/env bash
# Install the specific official Node.js binary into the unprivileged build user's home.
set -euo pipefail
v=24.24.0
file="node-v${v}-linux-x64.tar.xz"
sha=e18f625c59096773a08eabc889e41a9b44a265478ca3ad36441b66f8216dde17
dest="$HOME/.local/spectradown-node-$v"
if [[ -x "$dest/bin/node" ]] && [[ "$("$dest/bin/node" --version)" == "v$v" ]]; then exit 0; fi
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
curl --fail --location --retry 2 "https://nodejs.org/dist/v$v/$file" -o "$tmp/$file"
(cd "$tmp" && printf '%s  %s\n' "$sha" "$file" | sha256sum -c -)
mkdir -p "$dest"
tar xJf "$tmp/$file" --strip-components=1 -C "$dest"
test "$("$dest/bin/node" --version)" = "v$v"
