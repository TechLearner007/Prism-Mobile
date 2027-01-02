# Changelog

## 1.0.0-beta.9 — External browser integration

- Implements the Firefox and Vivaldi external download-manager feature requested by [@peerkaiser8-create](https://github.com/peerkaiser8-create) in [issue #1](https://github.com/TechLearner007/Prism-Mobile/issues/1).
- Compatible Android browsers can hand off typed HTTP(S) download links and an optional filename to the existing confirmation screen.
- Review the URL, filename, destination, connections and optional checksum before starting; no download begins automatically.
- Android Share, manual URL entry, built-in browser capture and torrent entry points remain available.
- Browser login cookies, request headers, POST requests and blob URLs are not transferred. External handler support varies by browser and file type.
- Same app package and signing identity; version code 10009. Maintainer reports the app works on his device. Signed build, full source and verification files are [published](https://github.com/TechLearner007/Prism-Mobile/releases/tag/v1.0.0-beta.9) as a pre-release; previous releases remain available.
- SPECTRA PULSE is not included in this focused integration update.

## 1.0.0-beta.8 — Liquid Glass & Browser

- Integrated Beta 7's Settings Plus: searchable groups, transfer policies, storage statistics, backup and restore, browser settings.
- Modern glass confirmation sheets, logo splash, clipboard review after splash, browser-origin download glow.
- AMOLED appearance, six typefaces, three switch designs, spring wobble toggle and immersive full-app mode.
- Up to eight tabs, history, bookmarks, optional normal-tab restoration and isolated private browser profiles on supported WebView.
- Media link review, accessible direct-page media discovery and external platform handoff.
- Permission center, four CC0 interface sounds and Android notification channel settings.
- Maintainer tested the Android app successfully; artifact, rule and mocked shell tests passed. Full platform extraction and protected-stream downloading are not included.
- Unchanged package, signing identity and native engines; earlier releases remain available.

## 1.0.0-beta.6 — Liquid Glass Edition

- Liquid Glass theme, animated splash, press feedback and navigation transitions from DeepSeek-assisted source.
- Retain beta.5 deletion protection, original download engines, app identity, signing certificate and own-repository updater.
- Maintainer reported successful installation and operation. Pre-release; see beta.6 verification report.
- Prior releases remain available.

## 1.0.0-beta.4

- Experimental magnet links and .torrent document import using libtorrent4j; torrent peer/seed stats, progress, pause/resume, file listing and export.
- Full-screen browser toggle with address/search bar retained.
- Manifest-based own-repo update checks with cache, backoff, APK checksum and manual fallback.
- Same signing identity and package; beta 3 and earlier releases preserved.
- Device acceptance testing pending; see test report.

## 1.0.0-beta.3

- SpectraDown rebrand and selected logo A across launcher and app.
- Persistent folder picker, public Downloads/SpectraDown, visible save errors and retries.
- Long-press download card deletion with keep-file option for published files.
- Browser keyboard focus handling and stable overlay through navigation.
- Retain app package/signing identity and upstream credits. Published following maintainer approval.

## 1.0.0-beta.2

- Refine glass materials and press animations; keep glass toggle.
- Add touch swipe navigation, spring tab indicator and sliding page changes.
- Add one-time welcome, upstream developer attribution and GPT / Tharan port credits.
- Add optional, theme-matched browser, off by default, with link capture and host/cosmetic filtering.
- Add Android-port GitHub release checker and manual APK download review.
- Replace duplicate header Settings with clipboard-link shortcut.
- Keep original package identity, signing certificate and Rust download engine.
