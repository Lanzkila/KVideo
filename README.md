# KVideo

**Android video player · Local media · Online video · Live streams**

KVideo is planned as a native Android player for local video files, direct online media, and supported live streams from multiple websites. Playback is the core product; source integrations resolve supported media and hand it to the player engine.

> **Project status: Planning / Foundation**
>
> This repository currently contains project roadmaps and architecture decisions only. App implementation has not started. See [Master Roadmap](docs/ROADMAP.txt).

## Planning documents

- [UI / UX Design Roadmap](docs/UI_DESIGN.md)
- [Playback Engine Roadmap](docs/ENGINE_ROADMAP.md)
- [Workflow, Release and QA Plan](docs/WORKFLOW_AND_QA.md)
- [Engine Decision Log](docs/ENGINE_DECISIONS.md)
- [Third-party License Review](docs/THIRD_PARTY_NOTICES.md)

## Product scope

- Local library using Android MediaStore and Storage Access Framework.
- Online playback for supported direct media URLs and permitted site integrations.
- Live playback for compatible HLS and DASH streams.
- Playback queue, history, resume position, subtitles, audio tracks, speed and aspect-ratio controls.
- Adaptive phone and tablet UI.

Site compatibility depends on provider behavior, supported formats, authentication, region, DRM, and upstream integration health. KVideo will not bypass DRM, paywalls, access controls, or provider restrictions. Only play or save media that the user is authorized to access.

## Proposed technology direction

- Kotlin and Jetpack Compose with Material 3.
- AndroidX Media3 / ExoPlayer as the primary playback candidate.
- Optional libVLC evaluation only if compatibility tests demonstrate a concrete need.
- Isolated source adapters; extraction is not coupled to decoding.
- Room / DataStore for local metadata and preferences, subject to implementation review.

No playback engine or external extractor has been adopted in this planning-only phase. Decisions are tracked in [Engine Decision Log](docs/ENGINE_DECISIONS.md).

## Build and release policy

The Android release pipeline will follow the proven KirinDL workflow pattern: validated version and release notes, CI gates, signed multi-ABI APK builds where applicable, signature/checksum verification, and GitHub prerelease publication first. Stable promotion remains a manual step after user testing.

A separate ADL4D2-style automation will maintain the repository changelog/dashboard from Git history. Details and acceptance gates are documented in [Workflow and QA](docs/WORKFLOW_AND_QA.md).

## Quality rule

Every logic change must have tests. Run focused regression tests first, then the full relevant suite. A failed required check blocks merge and release. No phase is marked **DONE** until its acceptance criteria and test evidence pass.

