# KVideo Root Directory Blueprint

This is the planned repository layout. Folders currently contain README-only placeholders so GitHub can display the intended structure. These files do not implement features, create Gradle modules, or bundle any engine.

## Planned layout

- app/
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
- docs/
- scripts/
- tests/
- release-notes/

## Ownership boundaries

- app/: Android screens, navigation, user interaction, permission prompts and lifecycle coordination.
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
- docs/: roadmap, architecture, QA, decisions and license records.
- scripts/: repository automation and maintenance scripts.
- tests/: deterministic unit, integration and regression suites.
- release-notes/: manually curated release notes aligned with version metadata.

## Rules before implementation

1. Do not add Kotlin sources, Gradle modules, native binaries, extractor runtimes or generated APKs as part of this planning scaffold.
2. Add implementation dependencies in stages, only after the corresponding design and feasibility gate is reviewed.
3. Keep download services optional and isolate them from player lifecycle/resource ownership.
4. Record exact third-party versions, ABIs, checksums, licenses and update/rollback strategy before bundling.
5. Keep this blueprint synchronized with actual module boundaries once Android project setup begins.
