# Draft request for packaging — SpectraDown (NOT SUBMITTED)

Application: SpectraDown (formerly Prism Mobile)
Package: dev.prism.mobile
Maintainer: Tharan Brad (TechLearner007)
License: MIT, with third-party component licenses retained
Website/source: https://github.com/TechLearner007/Prism-Mobile
Issues: https://github.com/TechLearner007/Prism-Mobile/issues
Releases: https://github.com/TechLearner007/Prism-Mobile/releases
Description: Independent ARM64 Android download manager based on the original
MIT-licensed Prism Download Manager by Jan Sechovec and contributors. It supports
HTTP(S)/FTP(S), segmented downloads, pause/resume, an optional browser, Android
Share capture, and experimental BitTorrent via libtorrent4j. No account,
in-app advertisements or telemetry are required.

Build: The preparation branch includes the extracted source, lockfiles, Rust
Android compilation, React UI build, Java/aapt2/D8 build, unsigned APK
assembly and F-Droid metadata. The original signing certificate is retained.
Two clean local builds were identical, but official buildserver verification,
actual Android torrent testing and a delete-dialog regression remain pending.
The existing published Beta 4 APK was built using a different packaging recipe.

Do not post this draft as a ready-for-inclusion request yet. Replace the build
candidate/version references with a tested new release, verify the official
recipe/dependencies and disclose any limitations. F-Droid's inclusion policy
and development-age expectation apply.

When ready, submit to:
https://gitlab.com/fdroid/rfp/-/issues
or https://gitlab.com/fdroid/fdroiddata/-/merge_requests

Official references:
https://f-droid.org/docs/Inclusion_Policy/
https://f-droid.org/docs/Submitting_to_F-Droid_Quick_Start_Guide/
https://f-droid.org/docs/Reproducible_Builds/
