# F-Droid preparation — SpectraDown

Status: candidate recipe for review, not an accepted F-Droid release. The app
source was extracted from the original published 1.0.0-beta.4 archive
(SHA-256 dc38656dfdf0ec31ad1166dff7e07c3f9f6f8e939052508c75d3b13a1834f227).
The existing source and APK releases stay intact on GitHub.

## Build requirements (Linux x86_64)

- JDK 21 (OpenJDK, not Oracle's proprietary distribution), Python 3, make, zip,
  unzip, curl, CMake, Ninja, C/C++ build essentials and Git.
- Android SDK API 36, build-tools 35.0.0, NDK 27.2.12479018 (r27c).
- Rust 1.101.0 and aarch64-linux-android target.
- Node.js 24.24.0 (official build, SHA-256 pinned by install-node.sh).
- Cargo.lock and ui/package-lock.json provide fixed crate/npm versions;
  the two libtorrent4j 2.1.0-39 Maven Central artifacts are SHA-256 pinned
  in the existing fetch-torrent-deps.sh. These are upstream FLOSS
  dependencies, not code from our old APK.

With the toolchain installed:

```sh
export ANDROID_HOME=/path/to/android-sdk
rustup default 1.101.0
rustup target add aarch64-linux-android
./fdroid/install-node.sh
./fdroid/prepare.sh
./fdroid/build-unsigned.sh
```

The preparation step downloads dependencies from the normal trusted registries.
The build does not need network access for Rust or Maven and never reads
a private signing key or uses the existing compiled Prism engine. The output is
`output/SpectraDown-unsigned-arm64.apk`. It is unsigned and not an installable
release. The official F-Droid build should use the same recipe after review.

The new deterministic ZIP assembly normalizes timestamps, order and permissions;
the Rust build remaps build paths. These are reproducibility improvements, not
proof that the new build matches the already-published Beta 4 signed APK.
The unpublished Beta 5 candidate uses the new pipeline; see the branch-level
F-Droid readiness report for local verification and remaining gates. A release
must be independently verified and signed outside F-Droid.
F-Droid's reproducible upstream signing procedure can then verify it using
the publicly known certificate SHA-256:
`fac1f1cb8c7ef4aa1680120d273171b4c7b83adc52d0cb397b0d2f11246657aa`.

Do not distribute private signing key files or passwords. Do not overwrite the
published Beta 4 tag, APK or update manifest with this unsigned test build.

## F-Droid submission gate

- Submit only after a full source build, review of dependency provenance and
  scanner results, Beta 5 Android torrent transfer, deletion and folder export testing. Beta 4
  torrent and deletion were reported working by the maintainer.
- The public development period is short. F-Droid has a general three-month
  public-development expectation with exceptions; maintainers decide.
- No claim of official listing or F-Droid approval is made.
- Keep the external GitHub manifest-based manual update checker for existing
  GitHub users; the same signed build is required to support seamless
  installation upgrades. Review whether F-Droid wants the app's updater
  disabled or changed; do not silently create a different signed flavor.
- Real device screenshots are recommended before submission. Current images
  are clearly identified as mocked phone-sized previews in the listing.
- The torrent library is open-source libtorrent4j and libtorrent with notices.
  Its Maven Central native artifact must be reviewed for F-Droid acceptance.
- The optional browser's user-entered sites can contain external ads or
  trackers and BitTorrent shares pieces with peers; disclose these behaviors
  without claiming that all traffic is private.

## Signing and local signature verification (Beta 5)

The original signing key stays private. With Android build-tools 35.0.0, sign
the aligned unsigned APK using the following options outside the buildserver:

```sh
apksigner sign --alignment-preserved true --v4-signing-enabled false \
  --ks "$PRIVATE_KEYSTORE" --ks-pass env:PRISM_KEYSTORE_PASSWORD \
  --ks-key-alias prism-mobile --out SpectraDown-1.0.0-beta.5-arm64.apk \
  output/SpectraDown-unsigned-arm64.apk
```

The default signer rewrites local ZIP alignment fields, which failed
apksigcopier even with identical unsigned builds. Preserving alignment made the
signed candidate and signature-copied second build byte-identical and valid.
See the branch-level report. The official isolated builder must still reproduce
the APK, and the candidate must be device-tested before publication.
