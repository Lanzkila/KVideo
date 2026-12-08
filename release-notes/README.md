# KVideo Release Notes

Each APK release must have one manually curated release note named from the version source.

Example version path:

- Version.kt currentVersion: 0.1.0-alpha.1
- Release note: release-notes/v0.1.0-alpha.1.md

The single source of truth is buildSrc/src/main/kotlin/Version.kt.

The future APK workflow and Fastlane metadata-validation lane must both read this file. They must not independently increment or hardcode versionName/versionCode.

Before a release build:
1. Copy _TEMPLATE.md to v<version>.md.
2. Replace every placeholder with the actual changes included in that build.
3. Make the first H1 heading exactly # KVideo v<version>.
4. List only changes actually present in the release candidate.
5. Confirm verification results; never state a test passed unless it ran.

If the version-specific file is missing, empty, or has the wrong heading, the release preflight must stop. The template itself is not accepted as release notes.

Current version source is a planned alpha version; no release notes or APK release have been published yet.
