<p align="center">
  <img src="spectradown-logo.png" width="112" alt="SpectraDown logo">
</p>
<h1 align="center">SpectraDown</h1>
<p align="center">An independent, open-source Android download manager based on Prism.</p>
<p align="center">
  <a href="https://github.com/TechLearner007/Prism-Mobile/releases/download/v1.0.0-beta.6/SpectraDown-1.0.0-beta.6-LG-arm64.apk"><img src="https://img.shields.io/badge/DOWNLOAD%20APK-1.0.0%20BETA%206-8175EC?style=for-the-badge&amp;logo=android&amp;logoColor=white" alt="Download SpectraDown APK"></a>
</p>
<p align="center"><strong><a href="https://github.com/TechLearner007/Prism-Mobile/releases/download/v1.0.0-beta.6/SpectraDown-1.0.0-beta.6-LG-arm64.apk">Direct APK download</a></strong> · Android 8.0+ · ARM64 · 26.4 MiB<br>
<a href="https://github.com/TechLearner007/Prism-Mobile/releases/tag/v1.0.0-beta.6">Release notes and checksums</a> · <a href="SpectraDown-1.0.0-beta.6-LG-source.zip">Full source</a> · <a href="LICENSE">MIT License</a></p>

SpectraDown (formerly Prism Mobile) brings the Prism download engine and a dark, glass-inspired interface to Android. The source is based on [Prism Download Manager](https://github.com/FortoGraphy/prism-download-manager), revision [106dc8f](https://github.com/FortoGraphy/prism-download-manager/tree/106dc8f027d18613f52f035e5fb86046e57429c0) (Prism 1.4.6). It is unofficial and independent of the original project.

## Version 1.0.0 Beta 6 — Liquid Glass Edition

- Integrated DeepSeek-assisted Liquid Glass styling, animated splash, touch feedback and navigation transitions.
- Retained beta.5 deletion-confirmation protection, original native download engines and own-repository updater.
- Same SpectraDown name, package ID and signing certificate; update in place from previous versions.
- Maintainer reported the installed APK working. Signature and 16 KiB alignment verified; 36 JVM rule tests passed. Full device acceptance remains limited. See [Beta 6 test report](SpectraDown-1.0.0-beta.6-LG-TEST-REPORT.txt).
- Older releases remain available on the [release history](https://github.com/TechLearner007/Prism-Mobile/releases).

## Version 1.0.0 Beta 4 — experimental

- Magnet links and .torrent document import through the native libtorrent4j engine alongside the existing HTTP(S)/FTP(S) engine. Peer/seed statistics, pause/resume, and completed-file export.
- Browser full-screen toggle retains the address/search bar and an exit control.
- Own-repository HTTPS [update manifest](update.json), replacing REST release queries, with caching/backoff, SHA-256 verification handoff, and manual release-page fallback.
- Install Beta 4 manually once if Beta 3 reports HTTP 405. Same signing identity and package.
- Real Android peer transfers still require device acceptance testing; see [Beta 4 test report](SpectraDown-1.0.0-beta.4-TEST-REPORT.txt). This is a prerelease, not a stable torrent client.
- Older releases remain available: [Beta 3](https://github.com/TechLearner007/Prism-Mobile/releases/tag/v1.0.0-beta.3) and [Beta 2](https://github.com/TechLearner007/Prism-Mobile/releases/tag/v1.0.0-beta.2).

## Version 1.0.0 Beta 3

- New SpectraDown name and approved logo across the app and launcher.
- Public Downloads/SpectraDown destination, plus an Android folder picker with persistent permissions. Files are published on completion; private segmented staging supports pause and resume. On Android 8/9, choose a writable folder first.
- Long-press a download's progress card to stop/delete its data. Completed entries can be removed from history while keeping the saved file, or deleted from the device.
- Browser focus and keyboard fixes for typing in search fields; the optional browser remains off by default.
- App identity, signing certificate, history and settings preserved for upgrades from Prism Mobile Beta 2.

## Features

- Parallel HTTP(S)/FTP(S) downloads, pause/resume, queues, configurable connection counts and speed limits, live speed graphs, file maps, and optional SHA-256 verification.
- Swipeable bottom navigation, animated transitions, dark and light themes and optional glass effects.
- Optional built-in browser with ad/tracker filtering, custom blocked domains and site exceptions. Enable it under Settings.
- Android Share and direct URL capture from external browsers; an unsigned development Firefox extension is included in source. Silent interception of every browser download is not supported.
- Manual update checks use this independent repository’s HTTPS manifest, not the upstream Prism repository or GitHub REST release API.

## Screenshots

Beta 3 UI previews from the phone-sized local test environment (mocked Android bridge, not device screenshots).

<table>
<tr><td align="center"><strong>Downloads</strong><br><img src="screenshot-home-beta3.png" width="240" alt="SpectraDown downloads"></td><td align="center"><strong>Optional browser</strong><br><img src="screenshot-browser-beta3.png" width="240" alt="SpectraDown browser"></td></tr>
<tr><td align="center"><strong>Settings</strong><br><img src="screenshot-settings-beta3.png" width="240" alt="SpectraDown settings"></td><td align="center"><strong>Welcome</strong><br><img src="screenshot-welcome-beta3.png" width="240" alt="SpectraDown welcome"></td></tr>
</table>

## Installation

1. Download the signed ARM64 APK above. Android may ask for permission to install from your browser/file manager.
2. Upgrade directly over SpectraDown Beta 4, Beta 3 or Prism Mobile Beta 2 (same signing certificate and package). Back up important files first.
3. Open Settings → Downloads → Download location to choose your folder or use public Downloads/SpectraDown. Android may restrict access to certain roots; use an allowed folder.
4. Long-press a download card for deletion options.

## Developer credits and license

**Original developer:** Jan Sechovec and Prism contributors — [FortoGraphy/prism-download-manager](https://github.com/FortoGraphy/prism-download-manager). Original copyright © 2026 Jan Sechovec and Prism contributors.

**Tharan Brad (TechLearner007) — project developer and maintainer. ChatGPT — AI development assistance. DeepSeek — Liquid Glass design assistance.**

Tharan led the project, selected the name/logo, and tested the Android build; GPT assisted with porting, fixes, builds and documentation. The original engine remains the work of the original contributors. This is an independent adaptation, not an official Prism release.

SpectraDown is distributed under the [MIT License](LICENSE), with the upstream notice preserved and third-party components under their own licenses. See [licensing, provenance and credits](LICENSE-DETAILS.md), [upstream third-party inventory](THIRD_PARTY-UPSTREAM.md), and [supplemental dependency licenses](SpectraDown-1.0.0-beta.4-LICENSES.zip). The complete source archive includes the original and supplemental notices. The signing key is private.

## Source and builds

Download and extract [the full project source archive](SpectraDown-1.0.0-beta.6-LG-source.zip). It includes the Android shell, native Rust source, React UI, extension, lockfiles, build scripts, and tests.

Build on Linux with Rust (aarch64-linux-android), JDK 21, Node/npm, Android SDK 35/36 and build-tools 35 and NDK r27c:
1. Run `cd ui && npm ci && npm run build && cd ..`.
2. Run `./build-native.sh`.
3. Run `./fetch-torrent-deps.sh` to obtain pinned torrent dependencies.
4. Set your own private `PRISM_KEYSTORE` and `PRISM_KEYSTORE_PASSWORD`, and run `./build-apk.sh`.

See the included README for tool configuration. To update the published app, the original private signing key is required. Beta 4 includes libtorrent4j and its notices, with supplemental licenses also distributed separately.

## Testing and limits

Beta 4 passed APK build/signature/16 KiB alignment, 36 JVM rules and 12 mocked phone UI scenarios. Native torrent metadata creation and parsing passed, but a real peer transfer was not verified because the test host could not obtain listening ports. See the [Beta 4 test report](SpectraDown-1.0.0-beta.4-TEST-REPORT.txt). Tharan reported the Beta 3 app working on his phone. APK signatures and alignment, 23 JVM rules and ten mocked UI scenarios passed. The [test report](TEST-REPORT.txt) records the pre-publication testing scope and device checklist. Not every phone, folder provider or web page is verified. The app's filter cannot block all ads, and browser cookies are not handed to the download engine. No complete desktop feature parity is claimed. No in-app telemetry or account is required.

[Changelog](CHANGELOG.md) · [Report issues](https://github.com/TechLearner007/Prism-Mobile/issues)
