# SpectraDown 1.0.0-beta.4 (unofficial Android port)

SpectraDown (formerly Prism Mobile) is an Android adaptation of [Prism Download Manager](https://github.com/FortoGraphy/prism-download-manager), based on upstream revision 106dc8f027d18613f52f035e5fb86046e57429c0 (Prism 1.4.6).

Original copyright (c) 2026 Jan Sechovec and Prism contributors. Port developer / maintainer: Tharan Brad (TechLearner007). AI development assistance: ChatGPT. The original MIT license, bundled font notices and dependency licenses are retained. This is an independent port, not an official upstream release.

## Beta 4 — experimental BitTorrent, browser full screen, updater

- Add a magnet link through Add URL, clipboard, Android intents or the optional browser; choose a local .torrent using the Android file picker. Torrent downloads are independent of the existing HTTP/FTP engine. The app uses libtorrent4j 2.1.0-39 on ARM64.
- Torrent details show peers, seeds, progress, transfer speed and file list; supports pausing and resuming, retrying and deleting. Metadata is validated before file downloading. Resume data is saved periodically and on pause, and verified files are exported with nested paths to the existing selected storage location. Torrent pieces can be uploaded during the transfer; seeding stops when completed. Normal HTTP/FTP and torrent concurrency limits are per engine.
- Browser full-screen button beside the address/search bar hides the app header and navigation footer, and restores them on demand. Android system bars remain accessible.
- Replace GitHub release REST requests with a bounded HTTPS GET of this repository's update.json, strict own-repository release/ABI validation, checksum handoff, 15-minute cache, error backoff and manual Releases fallback. Previous installations that cannot check via the REST API must install Beta 4 manually once.
- Retain the app package dev.prism.mobile, existing signing certificate and original Rust ARM64 library.
- Experimental beta: host Java/UI tests passed; full live peer transfer, Android-native torrent runtime, and storage export still require phone testing (host listening port unavailable).

## Beta 3
 
- Rebranded to SpectraDown with Tharan's selected logo A in the launcher, header, empty screen, browser, welcome and About. Original Prism attribution retained.
- Existing package, signing identity, history database, preferences and link handoff kept for upgrade compatibility.
- Settings > Downloads > Download location uses Android's Storage Access Framework folder picker with persisted read/write access. On Android 10+, the default is the public Downloads/SpectraDown folder via MediaStore; on Android 8/9 select a folder before adding downloads. Existing files already exported by prior builds are not moved. Staging remains in app-private transfers for multipart resume; only completed files are copied to the public folder. Copy failures retain staging and are visible in details, where Save file retries.
- Long-press any download card/progress row (550 ms) or open transfer details > Delete options. Unfinished transfers are stopped before deleting temporary data. Saved files can be removed from the list while keeping the file or deleted from the device, with an explicit confirmation. Android may refuse deletion if folder access is revoked.
- Remote WebView transfers keyboard focus on touch; viewport layout no longer hides the browser on URL changes. Local address typing remains stable across browser polling.
- The former GitHub REST updater is replaced in Beta 4.
 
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

The original Rust prism-engine (unchanged native binary) provides HTTP(S), FTP(S), parallel connections, segmentation, queues, pause/resume, transfer limits and optional SHA-256. Existing Android Share integration, manual URLs, custom URI capture, background foreground-service notifications, JSON history, MediaStore Downloads export remains, now with persisted SAF folder selection. Android ABI: arm64-v8a, Android 8.0+ (API 26), target API 35. No account or telemetry.

## Limitations

This remains a beta and does not have full desktop feature parity: no post-completion seeding, torrent file selection, HLS/DASH remux, yt-dlp/FFmpeg, model search, Prism Send, scheduler or grabber. Direct links may be shared from Chrome, Edge and Firefox; silent capture of every external browser download is not supported. The development Firefox extension is unsigned, and its installation/URI handoff depends on the browser. The optional built-in browser is single-tab. Its host and cosmetic blocking is not a full uBlock/AdGuard filter engine and cannot guarantee removal of all first-party, dynamic or streaming ads. Some sites may break and need a site exception. Browser login cookies are not copied to the download engine; protected links can require separate authentication. Browser data clearing covers cache and cookies. Android's foreground limits, storage access, OS intent handling, mobile browser page rendering and update installation require actual device testing. Updating existing installs requires the same signing certificate. See TEST-REPORT.txt.

## Build (Linux)

Install Rust with aarch64-linux-android target, JDK 21, Node/npm, Android SDK API 35 or 36, build-tools 35 and NDK r27c. The scripts accept ANDROID_TOOLS (or ANDROID_NDK_HOME, ANDROID_JAR, ANDROID_BUILD_TOOLS, JAVA_HOME), CARGO_TARGET_DIR and optionally CARGO_HOME.

1. `cd ui && npm ci && npm run build && cd ..`
2. `./build-native.sh` (or set PRISM_NATIVE_LIBRARY to a verified compatible existing ARM64 binary).
3. Set PRISM_KEYSTORE and PRISM_KEYSTORE_PASSWORD to your private signing credentials. Never publish them.
4. `./build-apk.sh` automatically fetches and verifies the pinned libtorrent4j Java and ARM64 artifacts, or uses TORRENT_DEPS to locate cached copies.

The signed APK is placed in output/ unless OUTPUT_DIR is set. To update an existing installation, use its original signing key. The build deliberately requires an explicit signing key.

## Tests

`tests/Beta2RulesTest.java` covers the platform-independent browser and release-version rules. `tests/beta3-ui.py` uses Playwright with a mocked Android bridge. Host/UI tests do not establish actual Android runtime compatibility.

The Beta 4 tests include UpdateManifestRulesTest.java, beta4-ui.py (mocked native bridge), and TorrentPeerTest.java, a loopback-only real-peer test using generated bytes. The peer test is included for future runs on a host with working libtorrent networking. It did not reach peer transfer in the current environment. See TEST-REPORT.txt.
