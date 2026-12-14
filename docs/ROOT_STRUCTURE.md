# KVideo Root Directory Blueprint

This blueprint reflects the current repository. The Android app and Gradle build scaffold are now real files; engine/source/data directories remain staged placeholders until their roadmap phases begin. Release tooling contains version metadata, Ruby/Fastlane validation and a release-note template, but no APK publisher.

## Current layout

- app/
  - build.gradle.kts
  - src/main/
  - src/test/
- buildSrc/
  - build.gradle.kts
  - src/main/kotlin/Version.kt
- gradle/
  - libs.versions.toml
  - wrapper/
    - gradle-wrapper.properties
    - gradle-wrapper.jar.base64
- core/
  - player/
  - resolver/
  - network/
  - model/
  - download/
- engine/
  - media3/
  - libvlc/
  - ytdlp/
  - yt-dlp-ejs/
  - javascript-runtime/
  - ffmpeg/
  - ffprobe/
- source/
  - direct/
  - youtube/
  - social/
  - streaming/
  - registry/
- data/
  - library/
  - history/
  - cookies/
  - subtitles/
  - cache/
  - downloads/
- fastlane/
  - Fastfile
  - Appfile
  - lib/release_metadata.rb
- docs/
- scripts/
- tests/
  - ruby/
- release-notes/
  - _TEMPLATE.md
- Gemfile
- .ruby-version
- settings.gradle.kts
- build.gradle.kts
- gradle.properties
- gradlew
- gradlew.bat

## Ownership boundaries

- app/: Android application entry point, screens, navigation, user interaction, permission prompts and lifecycle coordination.
- app/src/main/java/.../data/local/: private local-library/queue/folder persistence, SAF video inspection, bounded folder scanning and thumbnail caching.
- app/src/main/java/.../ui/: Compose destinations, Library browsing, thumbnail presentation and Media3 player surface.
- buildSrc/: shared build logic and the sole Version.kt definition used by app builds.
- gradle/: version catalog and pinned Gradle wrapper configuration; generated wrapper JAR is decoded and SHA-256 verified by the launcher.
- core/player/: player controller/session API; must not know about website-specific extractors.
- core/resolver/: resolver orchestration and typed source outcomes.
- core/network/: shared HTTP policies, timeouts, cancellation, redirect and TLS behavior.
- core/model/: stable models shared by player, sources, downloads and UI.
- core/download/: optional download job contracts and orchestration; it must not be a dependency of normal playback.
- engine/media3/: primary playback backend.
- engine/libvlc/: optional backend, enabled only after measured compatibility gaps.
- engine/ytdlp/: Android bridge/runtime integration for yt-dlp.
- engine/yt-dlp-ejs/ and engine/javascript-runtime/: EJS challenge scripts and their supported runtime.
- engine/ffmpeg/ and engine/ffprobe/: processing and media inspection tools.
- source/: direct URL and isolated provider adapters; source resolution remains separate from decoding.
- data/: local library, history, encrypted session storage, subtitles, cache and optional download records/files.
- fastlane/: Ruby automation and metadata validation; release/publishing lanes are deferred until signing and release setup exist.
- docs/: roadmap, architecture, QA, decisions and license records.
- scripts/: repository automation and maintenance scripts.
- tests/: deterministic unit, integration and regression suites, including Ruby tooling tests.
- release-notes/: manually curated release notes aligned with Version.kt.

## Implementation rules

1. Implement one roadmap phase at a time; keep each module limited to its documented responsibility.
2. Add implementation dependencies only when their corresponding phase begins and feasibility has been reviewed.
3. Keep download services optional and isolate them from player lifecycle/resource ownership.
4. Record exact third-party versions, ABIs, checksums, licenses and update/rollback strategy before bundling.
5. Keep this blueprint synchronized with actual module boundaries as modules are added.
