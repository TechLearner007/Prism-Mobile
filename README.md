<p align="center">
  <img src="spectradown-logo.png" alt="SpectraDown logo" width="116">
</p>
<h1 align="center">SpectraDown</h1>
<p align="center"><strong>Beyond speed. Designed to flow.</strong></p>
<p align="center">
  A powerful, independent open-source Android download manager featuring a Liquid Glass interface.
</p>
<p align="center">
  <a href="https://github.com/TechLearner007/Prism-Mobile/releases/download/v1.0.0-beta.9/SpectraDown-1.0.0-beta.9-arm64.apk"><img alt="Download APK — Beta 9" src="https://img.shields.io/badge/DOWNLOAD%20APK-BETA%209-7861e9?style=for-the-badge&amp;logo=android&amp;logoColor=white"></a>
</p>
<p align="center">
  <img alt="Android 8+" src="https://img.shields.io/badge/Android-8.0%2B-36c99a?logo=android">
  <img alt="ARM64" src="https://img.shields.io/badge/ABI-ARM64-7078f6">
  <a href="LICENSE"><img alt="MIT License" src="https://img.shields.io/badge/License-MIT-777b8e"></a>
  <a href="https://github.com/TechLearner007/Prism-Mobile/releases"><img alt="Release download count" src="https://img.shields.io/github/downloads/TechLearner007/Prism-Mobile/total?label=downloads&amp;color=7861e9"></a>
</p>
<p align="center">
  <a href="https://github.com/TechLearner007/Prism-Mobile/releases/tag/v1.0.0-beta.9">Release notes</a> ·
  <a href="https://github.com/TechLearner007/Prism-Mobile/releases/download/v1.0.0-beta.9/SpectraDown-1.0.0-beta.9-source.zip">Complete source</a> ·
  <a href="https://github.com/TechLearner007/Prism-Mobile/releases">All releases</a> ·
  <a href="https://github.com/TechLearner007/Prism-Mobile/issues">Report a bug</a>
</p>

> **Beta 9 — 1.0.0-beta.9** · 2 January 2027 · 27.30 MiB · ARM64 · Pre-release. The maintainer has successfully tested this version on his Android phone. Upgrade directly from compatible signed versions without uninstalling.

## What's new in Beta 9 — External browser integration

The tested Beta 9 build implements the Firefox and Vivaldi feature request from [@peerkaiser8-create](https://github.com/peerkaiser8-create) in [issue #1](https://github.com/TechLearner007/Prism-Mobile/issues/1).

- Android HTTP(S) download handoff, with the URL and optional browser-provided file name prefilled in the download confirmation screen.
- Review the destination and settings before tapping Start download.
- **Firefox:** Settings → Download Settings → Manage downloads with another app, then select SpectraDown when offered.
- **Vivaldi:** Settings → Downloads → External download manager → SpectraDown.
- Android Share remains available as a fallback. Browser authentication cookies are not transferred.

The maintainer reports successful phone testing. The signed Beta 9 APK and full source are now published. The download links and in-app update manifest point to Beta 9. External-handler availability depends on browser versions and file types.

## Screenshots

Liquid Glass interface previews captured from the Beta 8 browser test harness using representative sample data. Select any screenshot to view its original PNG (390 × 844). These are interface previews, not physical-device screenshots; the current Beta 9 release is described above.

<table>
  <tr>
    <td align="center"><strong>Download review</strong><br><a href="docs/beta8/download-review.png"><img src="docs/beta8/download-review.png" width="300" alt="Reviewing a download before starting"></a></td>
    <td align="center"><strong>AMOLED</strong><br><a href="docs/beta8/amoled.png"><img src="docs/beta8/amoled.png" width="300" alt="Pure black appearance settings"></a></td>
  </tr>
  <tr>
    <td align="center"><strong>Browser</strong><br><a href="docs/beta8/browser.png"><img src="docs/beta8/browser.png" width="300" alt="Browser start screen"></a></td>
    <td align="center"><strong>Tabs</strong><br><a href="docs/beta8/tabs.png"><img src="docs/beta8/tabs.png" width="300" alt="Normal and private tab controls, sample tab placeholders"></a></td>
  </tr>
  <tr>
    <td align="center"><strong>Clipboard review</strong><br><a href="docs/beta8/clipboard.png"><img src="docs/beta8/clipboard.png" width="300" alt="Glass clipboard dialog"></a></td>
    <td align="center"><strong>Media links</strong><br><a href="docs/beta8/media.png"><img src="docs/beta8/media.png" width="300" alt="Media link review"></a></td>
  </tr>
  <tr>
    <td align="center"><strong>Permissions</strong><br><a href="docs/beta8/permissions.png"><img src="docs/beta8/permissions.png" width="300" alt="Permission management"></a></td>
    <td align="center"><strong>Sounds</strong><br><a href="docs/beta8/sounds.png"><img src="docs/beta8/sounds.png" width="300" alt="Notification tone settings"></a></td>
  </tr>
  <tr>
    <td align="center"><strong>Glass splash</strong><br><a href="docs/beta8/splash.png"><img src="docs/beta8/splash.png" width="300" alt="SpectraDown glass splash"></a></td>
    <td></td>
  </tr>
</table>

[Browse the original gallery files](docs/beta8).

## Demo videos

Watch the short, silent Beta 8 interface walkthroughs on demand. The original demos were captured at 6 FPS; MP4 is the preferred viewing format, while GIF versions remain available for reference. These demonstrations do not show actual network transfers, Android permission dialogs, live WebView thumbnails or sound playback.

| Walkthrough | MP4 | GIF |
| :--- | :---: | :---: |
| Glass launch & download review | [Watch](docs/beta8/demo-launch.mp4) | [View GIF](docs/beta8/demo-launch.gif) |
| AMOLED & personalization | [Watch](docs/beta8/demo-appearance.mp4) | [View GIF](docs/beta8/demo-appearance.gif) |
| Browser tabs & media | [Watch](docs/beta8/demo-browser.mp4) | [View GIF](docs/beta8/demo-browser.gif) |
| Permission & notification center | [Watch](docs/beta8/demo-permissions.mp4) | [View GIF](docs/beta8/demo-permissions.gif) |

## Features retained from Beta 8

| Area | Improvements |
| :--- | :--- |
| **Liquid Glass** | Redesigned splash, branded icon, modern confirmation sheets, animated navigation and a brief download-icon glow once a captured transfer begins. |
| **Personalization** | AMOLED, dark/light/system themes, Inter, Manrope, Outfit, Android sans, serif and JetBrains Mono; three switches, optional wobble, density/text size and immersive app fullscreen. |
| **Browser** | Up to eight tabs, in-memory page previews, optional normal-tab restoration, bookmarks/history and isolated private profiles on supported Android System WebView. |
| **Media links** | Review direct video/audio URLs, find accessible page media, review recognized platform page links or open them in a compatible external media app. |
| **Permission center** | Check notifications and scoped folder access; no unnecessary phone, microphone or broad audio permission. |
| **Notifications** | Four CC0 interface tones, preview controls, separate completion/failure choices and Android channel sound settings. |
| **Download control** | Settings Plus, speed presets, parallel transfer limits, category folders, torrent defaults, Wi-Fi/charging/battery-saver rules, storage statistics, preference backup and restore. |

## What you can do

- **Download files:** Parallel HTTP/HTTPS/FTP(S), pause/resume, queues, connection and transfer-speed controls, live speed graphs and optional SHA-256 verification.
- **Manage files and torrents:** Select download folders with Android's scoped storage picker, keep completed files or delete them from history, import magnet links or .torrent files, inspect peers and torrent progress. BitTorrent remains experimental; peers may see your IP.
- **Browse without leaving the app:** Enable the optional browser, navigate/search, manage bookmarks/history/tabs, use per-site exceptions for its host and cosmetic ad-filter rules.
- **Capture from other apps:** Use Android's Share menu or paste a direct link. External browser automatic interception is not universal. An unsigned Firefox development extension is included in the source.
- **Review before downloading:** The download sheet shows the destination and options; platform webpage links are not silently saved as video files.

## Getting started

1. **[Download the signed Beta 9 APK](https://github.com/TechLearner007/Prism-Mobile/releases/download/v1.0.0-beta.9/SpectraDown-1.0.0-beta.9-arm64.apk)** on an ARM64 Android 8.0 or newer device.
2. Open the APK and allow installation from your chosen file manager if Android requires it. For an existing SpectraDown install with the same signing certificate, update in place; back up important files first.
3. Open Settings and use **Permission center** to review notifications and choose a writable download location. On Android 8/9, pick a writable folder before saving.
4. Paste a direct file URL, or use Share → SpectraDown from a compatible external app. Review the link, destination and options, then start the transfer.
5. Use **Settings → Appearance** for AMOLED, fonts, switch designs and motion; **Settings → Notifications** for sounds. Enable the optional browser in settings if desired. Long-press a download card for deletion options.
6. Use the in-app update check for releases from this repository only.

### Compatibility & boundaries

- Package: `dev.prism.mobile` · Version code: `10009` · Minimum API: 26 · Target API: 35 · ABI: `arm64-v8a`.
- Private tab isolation requires Android System WebView's multi-profile support; unavailable devices do not silently fall back to a non-private profile. Private mode does not conceal your IP, and explicitly downloaded files remain in the ordinary download list.
- Media support is direct accessible URLs and handoff, not a built-in universal YouTube/X/Instagram extractor. No DRM bypass, protected-stream extraction or HLS/DASH remux.
- Google login uses Google's own page, which may reject embedded WebViews. External-browser logins do not sync into SpectraDown. No account is required for downloads.
- Not every site, device, folder provider or notification setting is supported. Android controls system permission dialogs, custom notification channels and sound playback. Browser filtering does not guarantee all ads are blocked.
- Use the app to download files and media you have permission to access. Upstream desktop features are not all implemented.

## Release assets & integrity

| File | Purpose |
| :--- | :--- |
| [Signed ARM64 APK](https://github.com/TechLearner007/Prism-Mobile/releases/download/v1.0.0-beta.9/SpectraDown-1.0.0-beta.9-arm64.apk) | Install/update |
| [Full source ZIP](https://github.com/TechLearner007/Prism-Mobile/releases/download/v1.0.0-beta.9/SpectraDown-1.0.0-beta.9-source.zip) | Android, Rust, React UI, build scripts, extension, tests and licenses |
| [Test report](https://github.com/TechLearner007/Prism-Mobile/releases/download/v1.0.0-beta.9/SpectraDown-1.0.0-beta.9-TEST-REPORT.txt) | Build verification and limitations, recorded during the private test phase |
| [SHA-256 checksums](https://github.com/TechLearner007/Prism-Mobile/releases/download/v1.0.0-beta.9/SpectraDown-1.0.0-beta.9-SHA256SUMS.txt) | Verify downloads |

APK SHA-256:

```
15e9ce8e32f725cb667e89fac54ccb14041a249d6f8d53e4dce08c92fb285840
```

The published APK, complete source archive and test report match the saved SHA-256 checksums. The recorded pre-release checks passed APK v2/v3 signatures, 16 KiB alignment, matching native download-engine libraries from Beta 8, 20 external-handoff input validation cases, existing preference and JVM rule tests, and mocked UI regression checks. The test report predates the maintainer's successful phone test; external browser compatibility across devices is not guaranteed. The [update manifest](update.json) points to this release and checksum.

## Build from source

Download and extract the **[full Beta 9 source archive](https://github.com/TechLearner007/Prism-Mobile/releases/download/v1.0.0-beta.9/SpectraDown-1.0.0-beta.9-source.zip)**. Use Linux, Rust with the aarch64-linux-android target, JDK 17+, Node/npm, Android SDK 35/36, Android build-tools 35 and the NDK. Follow the source's README to configure tool paths.

```sh
cd ui && npm ci && npm run build && cd ..
./build-native.sh
./build-apk.sh
```

The APK script fetches and verifies pinned libtorrent4j and AndroidX dependencies. Set your own private keystore and signing password through the documented environment variables. The original signing key is **not** distributed, so independently signed builds cannot update the published app in place.

## Community contributors & acknowledgments

Thank you to everyone who helps improve SpectraDown through feature requests, testing, feedback and bug reports.

| Contributor | Contribution |
| :--- | :--- |
| [@peerkaiser8-create](https://github.com/peerkaiser8-create) | Proposed external download-manager integration for Firefox and Vivaldi in [issue #1](https://github.com/TechLearner007/Prism-Mobile/issues/1), implemented in the published Beta 9 release. |

## Developer credits

**Original developer:** Jan Sechovec and Prism contributors — [FortoGraphy/prism-download-manager](https://github.com/FortoGraphy/prism-download-manager), original MIT-licensed source, based on [Prism 1.4.6 revision 106dc8f](https://github.com/FortoGraphy/prism-download-manager/tree/106dc8f027d18613f52f035e5fb86046e57429c0).

**Tharan Brad (TechLearner007)** — project developer and maintainer  
**ChatGPT** — AI development assistance  
**DeepSeek** — Liquid Glass design assistance  

SpectraDown (formerly Prism Mobile) is an independent, unofficial Android adaptation, not an official upstream release. The original native download engine remains credited to its original contributors.

[MIT License](LICENSE) · [Licensing, provenance, fonts and sound notices](LICENSE-DETAILS.md) · [Third-party inventory](THIRD_PARTY-UPSTREAM.md) · [Changelog](CHANGELOG.md).

---

Have feedback? Open an [issue](https://github.com/TechLearner007/Prism-Mobile/issues) with Android version, WebView version, app version and steps to reproduce. Please do not share credentials, personal download links or private data.
