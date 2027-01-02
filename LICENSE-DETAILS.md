# Licensing, provenance and credits

## Original upstream project

**Prism Download Manager** by **Jan Sechovec and Prism contributors** (GitHub: [FortoGraphy](https://github.com/FortoGraphy)).

- Original source: [FortoGraphy/prism-download-manager](https://github.com/FortoGraphy/prism-download-manager).
- Based on upstream Prism 1.4.6, commit [106dc8f027d18613f52f035e5fb86046e57429c0](https://github.com/FortoGraphy/prism-download-manager/tree/106dc8f027d18613f52f035e5fb86046e57429c0).
- Original copyright © 2026 Jan Sechovec and Prism contributors.
- Original license: [MIT License at the pinned revision](https://github.com/FortoGraphy/prism-download-manager/blob/106dc8f027d18613f52f035e5fb86046e57429c0/LICENSE). The full original notice is retained in [LICENSE](LICENSE), the source archive, and the APK assets.

## Independent Android port

**Tharan Brad (TechLearner007) — project developer and maintainer. ChatGPT — AI development assistance.**

Tharan directed the project, approved the SpectraDown name and Logo A, and tested the Android app on his device. GPT assisted with the Android port, UI adaptation, Java/WebView integration, bug fixes, builds, and documentation. The native Prism download engine is retained; its original authorship is not claimed by the port maintainers.

SpectraDown was previously called Prism Mobile. It is an independent, unofficial Android adaptation, not a release from, endorsed by, or affiliated with the upstream developer. The separate name and approved new logo distinguish the port. The Android package identifier and signing certificate remain unchanged for update compatibility.

## MIT permissions and conditions

The original MIT license permits using, copying, modifying and distributing the software, including commercial distribution, subject to retaining its copyright and permission notice in copies or substantial portions. It includes a no-warranty disclaimer. Read the full license rather than relying on this summary. The Android port source is distributed under the MIT license; third-party components remain under their respective licenses. Attribution does not imply endorsement or ownership of third-party names, artwork or components.

## Third-party components and font notices

- [THIRD_PARTY-UPSTREAM.md](THIRD_PARTY-UPSTREAM.md) preserves the upstream dependency and licensing inventory. It includes desktop-only dependencies that are not all used in the Android build.
- The source archive includes the original bundled notices at `android/assets/THIRD-PARTY-LICENSES.zip` and the individual Prism, Inter and JetBrains Mono license files. The fonts are distributed under SIL Open Font License 1.1.
- Additional exact-revision license files for JNI, JNI macros, jni-sys macros, lazy-regex's proc macros, rustls-platform-verifier Android support and suppaftp are included in `licenses/supplemental/` in the source archive and [SpectraDown-1.0.0-beta.4-LICENSES.zip](SpectraDown-1.0.0-beta.4-LICENSES.zip). These fill gaps found in the crate packages' own license-file contents.
- The target-specific r-efi lockfile entry declares MIT OR Apache-2.0 OR LGPL-2.1-or-later; its pinned upstream source contains an AUTHORS licensing statement and README but no standalone root license file. Those documents and the exact revision link are included for transparency. It is an EFI/UEFI dependency, not an Android feature; no claim is made that this inventory is an exhaustive legal audit.
- Licenses for React, Motion and other bundled JavaScript libraries are retained in the dependency notices. Build tools and runtime system WebView have their own licenses.

## Distribution and security

The release provides the exact tested signed APK, full corresponding Android project source, the test report, SHA-256 checksums and supplemental notices. The native ARM64 library is unchanged from Beta 2, and its source and lockfiles are provided. Signing credentials and private build artifacts are not distributed. The Beta 4 APK includes the new torrent engine and bundled license notices; additional notices accompany it separately.

This project is provided as-is. If an attribution or license notice is missing or incorrect, please open an issue so it can be corrected.

## Beta 4 BitTorrent engine

The independent Android port includes the unmodified `org.libtorrent4j:libtorrent4j:2.1.0-39` Java wrapper and `org.libtorrent4j:libtorrent4j-android-arm64:2.1.0-39` native distribution. The pinned artifact SHA-256 checks and retrieval locations are in fetch-torrent-deps.sh. The upstream libtorrent4j/FrostWire MIT notices, underlying libtorrent BSD 3-Clause notice, Boost Software License and OpenSSL 3.5.5 Apache-2.0 license are bundled in android/assets/torrent-licenses/. This is independent from the original Rust engine.


## Beta 8 additions

AndroidX WebKit 1.9.0, Core 1.1.0 and Annotation 1.2.0 are pinned in the source build script and licensed Apache-2.0. Manrope and Outfit fonts are supplied under SIL Open Font License 1.1. Four Kenney CC0 interface sounds include provenance and license notices in the source and APK. DeepSeek assisted the Liquid Glass design. No universal media extractor or copyrighted music tracks are bundled.
