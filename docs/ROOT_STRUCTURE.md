# KVideo Root Directory Blueprint

This is the planned repository layout. Existing engine/source/data directories contain README-only placeholders. Release tooling directories now contain the version source, Ruby/Fastlane metadata validation, and a release-note template; they do not implement the Android player or APK publisher.

## Planned layout

- app/
- buildSrc/
  - build.gradle.kts
  - src/main/kotlin/Version.kt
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

## Ownership boundaries

- app/: Android screens, navigation, user interaction, permission prompts and lifecycle coordination.
- buildSrc/: shared build logic and the sole Version.kt definition used by app builds.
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
- fastlane/: Ruby automation and metadata validation; release/publishing lanes are deferred until the Android build exists.
- docs/: roadmap, architecture, QA, decisions and license records.
- scripts/: repository automation and maintenance scripts.
- tests/: deterministic unit, integration and regression suites, including Ruby tooling tests.
- release-notes/: manually curated release notes aligned with Version.kt.
- Gemfile and .ruby-version: pinned Fastlane dependency and selected Ruby toolchain.

## Rules before implementation

1. Do not add Kotlin app sources, native binaries, extractor runtimes or generated APKs as part of this planning scaffold.
2. Add implementation dependencies in stages, only after the corresponding design and feasibility gate is reviewed.
3. Keep download services optional and isolate them from player lifecycle/resource ownership.
4. Record exact third-party versions, ABIs, checksums, licenses and update/rollback strategy before bundling.
5. Keep this blueprint synchronized with actual module boundaries once Android project setup begins.
