# Draft Request for Packaging — SpectraDown (NOT SUBMITTED)

- App: SpectraDown (formerly Prism Mobile)
- Android package: dev.prism.mobile
- Maintainer: Tharan Brad (TechLearner007); original Prism authors credited.
- License: MIT port and original application; dependency license notices retained.
- Source and issue tracker: https://github.com/TechLearner007/Prism-Mobile
- Preparation branch: https://github.com/TechLearner007/Prism-Mobile/tree/fdroid-preparation
- Candidate: 1.0.0-beta.5, versionCode 10005, ARM64, Android 8+ (target 35).
- Candidate code commit: f61068e444d4b656580b29e7f98984c0cf6480a6
- Existing releases: https://github.com/TechLearner007/Prism-Mobile/releases (Beta 4 stays published; Beta 5 is not yet published).

SpectraDown is an independent Android port of the MIT-licensed Prism Download
Manager. It supports HTTP(S)/FTP(S) segmented downloads, pause/resume, Android
Share capture, optional browser with full-screen mode and address bar, and
experimental BitTorrent via libtorrent4j. No account, bundled advertising or
telemetry. Peer sharing, user-chosen network content and a manual external
update-manifest check are disclosed; the app downloads an update only after
user review and does not silently install it.

The branch provides actual extracted source, pinned Rust/npm dependencies,
SHA-256-pinned libtorrent4j Maven Central libraries, Fastlane metadata and an
unsigned build recipe. Build metadata is deliberately disabled. The maintainer
reported successful torrent and deletion tests on Beta 4 on Android. The
Beta 5 correction addresses a reproduced long-press click-through in the
mocked browser UI; Beta 5 device testing, detailed storage tests, native
dependency review and official F-Droid buildserver verification remain open.
Two independently compiled unsigned APKs matched byte for byte, and F-Droid
signature-copy verification produced an identical signed candidate locally.
Signed APK SHA-256: 484e7130d81e4813e172c1c703a7c3d53ed0297de99f5839e39e2e11427b8d57.
See F-DROID-READINESS.txt for local test results. Mocked screenshots are not
device screenshots.

For signing continuity, request verification of the developer-signed
reproducible APK once a version-specific release URL exists. The original
public certificate SHA-256 is
fac1f1cb8c7ef4aa1680120d273171b4c7b83adc52d0cb397b0d2f11246657aa.
Do not publish any signing credentials.

The project's public development period is short. Request guidance on the
three-month public-development inclusion expectation; no exception is assumed.
The project is maintained by the Android port's maintainer; upstream attribution
and notices are preserved.

## Submission procedure (after gates are resolved)

1. Push the candidate commits to the preparation branch; verify the commit.
2. Test the candidate on a phone and approve a distinct release/tag v1.0.0-beta.5
   pointing at the exact candidate code commit; publish the matching signed APK
   without replacing Beta 4 or changing the existing manifest.
3. Ask F-Droid for official build/dependency review. When a real public APK URL
   exists, configure Binaries with that actual version-specific URL (or a
   validated template) and AllowedAPKSigningKeys with the certificate above.
   Remove disable only when the recipe is ready; leave auto-updates off during
   review. The upstream update checker and dependency acceptance are for review.
4. Fork fdroiddata on GitLab, copy metadata/dev.prism.mobile.yml into its
   metadata/ directory, run fdroid lint and an isolated build/verification,
   then open a merge request to fdroid/fdroiddata. Alternative: submit a request
   for packaging at https://gitlab.com/fdroid/rfp/-/issues.
5. Track the reviewers' feedback; publication is their decision.

Official docs:
https://f-droid.org/docs/Inclusion_Policy/
https://f-droid.org/docs/Submitting_to_F-Droid_Quick_Start_Guide/
https://f-droid.org/docs/Reproducible_Builds/
