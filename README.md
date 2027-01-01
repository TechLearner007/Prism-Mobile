# Prism Mobile 1.0.0-beta.2 (unofficial Android port)

<p align="center">
  <a href="https://github.com/TechLearner007/Prism-Mobile/releases/download/v1.0.0-beta.2/Prism-Mobile-1.0.0-beta.2-arm64.apk"><img src="https://img.shields.io/badge/DOWNLOAD%20APK-1.0.0%20BETA%202-8175EC?style=for-the-badge&amp;logo=android&amp;logoColor=white" alt="Download Prism Mobile APK"></a>
</p>

<p align="center"><strong><a href="https://github.com/TechLearner007/Prism-Mobile/releases/download/v1.0.0-beta.2/Prism-Mobile-1.0.0-beta.2-arm64.apk">Direct APK download</a></strong> · Android 8.0+ · ARM64 · 10.1 MB<br>
<a href="https://github.com/TechLearner007/Prism-Mobile/releases">All releases</a> · <a href="https://github.com/TechLearner007/Prism-Mobile/releases/tag/v1.0.0-beta.2">Release notes and checksums</a></p>

Prism Mobile is an Android adaptation of [Prism Download Manager](https://github.com/FortoGraphy/prism-download-manager), based on upstream revision 106dc8f027d18613f52f035e5fb86046e57429c0 (Prism 1.4.6).

Original copyright (c) 2026 Jan Sechovec and Prism contributors. Application Rebuild and ported by GPT / Tharan. The original MIT license, bundled font notices and dependency licenses are retained. This is an independent port, not an official upstream release.

## Screenshots

Actual Prism Mobile Beta 2 screens, captured on Android. Tap a screenshot to view it at full size.

<table>
  <tr>
    <td align="center"><strong>Downloads dashboard</strong><br><a href="screenshot-downloads.webp"><img src="screenshot-downloads.webp" width="270" alt="Prism Mobile downloads dashboard"></a></td>
    <td align="center"><strong>Live download details</strong><br><a href="screenshot-transfer.webp"><img src="screenshot-transfer.webp" width="270" alt="Prism Mobile download progress, file map, speed graph and connections"></a></td>
  </tr>
  <tr>
    <td align="center"><strong>Optional browser</strong><br><a href="screenshot-browser.webp"><img src="screenshot-browser.webp" width="270" alt="Prism browser with ad and tracker protection"></a></td>
    <td align="center"><strong>Browser integration</strong><br><a href="screenshot-integration.webp"><img src="screenshot-integration.webp" width="270" alt="Prism Mobile Android Share and browser integration options"></a></td>
  </tr>
</table>

## Beta 2

- Theme-matched tap feedback replaces Android WebView's cyan-green touch highlight.
- Animated page transitions and sliding bottom navigation indicator; swipe between Downloads, Integration, Settings and the optional Browser.
- Refined glass effects, with a persistent on/off setting and the original Prism color palette.
- First-launch introduction with credits and a choice to enable the optional browser. Browser is off by default; turning it off removes its tab.
- Optional browser in a separate restricted Android WebView: address/search, back/forward, home, refresh, URL capture, download review and long-press link capture.
- Ad and tracker blocker enabled by default when the browser is enabled: 227 bundled host rules, conservative cosmetic filtering, custom domain rules, per-site exceptions and blocked-request count. Browser chrome follows the system/app theme; websites retain their own styling.
- One Settings entry. Top-right clipboard shortcut opens the download review with the copied URL.
- Manual release checks from [TechLearner007/Prism-Mobile](https://github.com/TechLearner007/Prism-Mobile) only. Compatible APK links are offered for review and download; installation is manual and subject to Android signature verification.

## Retained from Beta 1

The original Rust prism-engine (unchanged native binary) provides HTTP(S), FTP(S), parallel connections, segmentation, queues, pause/resume, transfer limits and optional SHA-256. Existing Android Share integration, manual URLs, custom URI capture, background foreground-service notifications, JSON history, MediaStore Downloads export and SAF fallback remain. Android ABI: arm64-v8a, Android 8.0+ (API 26), target API 35. No account or telemetry.

## Limitations

This remains a beta and does not have full desktop feature parity: no torrents, HLS/DASH remux, yt-dlp/FFmpeg, model search, Prism Send, scheduler or grabber. Direct links may be shared from Chrome, Edge and Firefox; silent capture of every external browser download is not supported. The development Firefox extension is unsigned, and its installation/URI handoff depends on the browser. The optional built-in browser is single-tab. Its host and cosmetic blocking is not a full uBlock/AdGuard filter engine and cannot guarantee removal of all first-party, dynamic or streaming ads. Some sites may break and need a site exception. Browser login cookies are not copied to the download engine; protected links can require separate authentication. Browser data clearing covers cache and cookies. Android's foreground limits, storage access, OS intent handling, mobile browser page rendering and update installation require actual device testing. Updating existing installs requires the same signing certificate. See TEST-REPORT.txt.

## Build (Linux)

Install Rust with aarch64-linux-android target, JDK 21, Node/npm, Android SDK API 35, build-tools 35 and NDK r27c. The scripts accept ANDROID_TOOLS (or ANDROID_NDK_HOME, ANDROID_JAR, ANDROID_BUILD_TOOLS, JAVA_HOME), CARGO_TARGET_DIR and optionally CARGO_HOME.

1. `cd ui && npm ci && npm run build && cd ..`
2. `./build-native.sh`
3. Set PRISM_KEYSTORE and PRISM_KEYSTORE_PASSWORD to your private signing credentials. Never publish them.
4. `./build-apk.sh`

The signed APK is placed in output/ unless OUTPUT_DIR is set. To update an existing installation, use its original signing key. The build deliberately requires an explicit signing key.

## Tests

`tests/Beta2RulesTest.java` covers the platform-independent browser and release-version rules. `tests/beta2-ui.py` uses Playwright with a mocked Android bridge. Host/UI tests do not establish actual Android runtime compatibility.
