# KVideo

**Android video player · Local media · Online video · Live streams · Optional downloads**

KVideo is planned as a native Android video player for local files, direct online media, and supported live streams from multiple websites. Playback remains the core product. Downloading is an optional, separately isolated feature and is never required for playback.

> **Project status: Planning / Foundation**
>
> This repository currently contains roadmaps, architecture decisions, and directory placeholders. Android app implementation, dependency integration, engine binaries, and APK builds have **not** started. See [Master Roadmap](docs/ROADMAP.txt).

## Planning documents

- [UI / UX Design Roadmap](docs/UI_DESIGN.md)
- [Playback Engine Roadmap](docs/ENGINE_ROADMAP.md)
- [Workflow, Release and QA Plan](docs/WORKFLOW_AND_QA.md)
- [Engine Decision Log](docs/ENGINE_DECISIONS.md)
- [Root Directory Blueprint](docs/ROOT_STRUCTURE.md)
- [Third-party License Review](docs/THIRD_PARTY_NOTICES.md)

## Product scope

- Local library using Android MediaStore and Storage Access Framework.
- Online playback for supported direct media URLs and permitted site integrations.
- Live playback for compatible HLS and DASH streams.
- Playback queue, history, resume position, audio/subtitle tracks, speed and aspect-ratio controls.
- Optional download queue for media the user is authorized to save.
- Adaptive phone and tablet UI.

Site compatibility depends on provider behavior, supported formats, authentication, region, DRM, and upstream extractor health. KVideo will not bypass DRM, paywalls, access controls, or provider restrictions. Only play or save media that the user is authorized to access.

## Proposed technology direction

| Area | Planned role |
|---|---|
| AndroidX Media3 / ExoPlayer | Primary playback backend |
| LibVLC | Optional compatibility backend, only if measured tests justify it |
| yt-dlp | Source resolver and optional download engine for supported sites; not a decoder |
| yt-dlp-ejs + JavaScript runtime | Supporting components for compatible YouTube extraction; runtime packaging remains a feasibility decision |
| FFmpeg | Merge, remux and post-process supported media/download outputs |
| FFprobe | Inspect media/container/stream metadata |
| OkHttp | Network transport for direct sources, adapters and app services |
| MediaSession | Android notification, headset and Bluetooth playback controls |
| Room / DataStore | Local metadata, history, queue and preferences, subject to implementation review |

The optional Download Manager will be isolated from the playback core. It will handle permitted direct downloads and supported yt-dlp jobs, with progress, pause/resume where supported, cancellation, destination management, and FFmpeg post-processing where required.

No engine dependency, native binary, extractor runtime, or site adapter is bundled yet. Versions, ABI packaging, runtime distribution, and exact integration methods must pass prototype, security, size, performance, and license reviews first.

## Root directory

The top-level folders are being prepared as documented placeholders. See [Root Directory Blueprint](docs/ROOT_STRUCTURE.md). No application source implementation is included at this stage.

## Build and release policy

The Android release pipeline will follow the KirinDL workflow pattern: validated version and release notes, CI gates, signed multi-ABI APK builds where applicable, signature/checksum verification, and GitHub prerelease publication first. Stable promotion remains a manual step after user testing.

A separate ADL4D2-style automation will maintain the repository changelog/dashboard from Git history. Details and acceptance gates are documented in [Workflow and QA](docs/WORKFLOW_AND_QA.md).

## Quality rule

Every logic change must have tests. Run focused regression tests first, then the full relevant suite. A failed required check blocks merge and release. No phase is marked **DONE** until its acceptance criteria and test evidence pass.
