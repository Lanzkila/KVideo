# KVideo Engine Decision Log

## 2026-12-08 — Media3 selected for local playback prototype
Status: Implemented in the Android app as an initial prototype; device acceptance is still pending.

- Pin AndroidX Media3 1.11.1, the latest stable release selected from the official AndroidX release notes on 2026-12-08. Media3 1.12.0-rc01 is not used because it is a release candidate.
- Use `media3-exoplayer` for playback and `media3-ui` for the initial PlayerView controller surface.
- Local files are opened with Android's system document picker. KVideo does not request broad media/storage access for this flow.
- A selected content URI is granted persistable read access when the provider supports it.
- Validate device codec/container coverage before adding LibVLC or native decoder extensions.


## 2026-12-08 — Planning direction approved for roadmap
Status: Accepted as the architecture plan only. Not an implementation or dependency lock.

### Playback
- AndroidX Media3 / ExoPlayer: primary playback backend.
- LibVLC: optional secondary backend; adopt only if compatibility tests show a real gap that justifies APK size, ABI, performance and license costs.

### Source extraction
- yt-dlp: include in the planned stack as a resolver for supported sources and as an optional download worker. It is not a playback engine or decoder.
- yt-dlp-ejs: include in the plan for compatible YouTube extraction.
- JavaScript runtime: required by EJS. Deno is the first candidate to evaluate because upstream recommends it, but Android packaging/runtime selection remains open until a working prototype passes ABI, security, update, size and compatibility checks.
- yt-dlp Android integration: the Python runtime/embedding approach must be proven before implementation is selected.

### Media processing
- FFmpeg: include as a planned native media-processing tool for merge, remux and post-processing, especially for downloaded separate audio/video tracks. It is not the default playback backend.
- FFprobe: include as the companion inspection and output-validation tool.
- Exact binaries, builds, ABIs, versions and LGPL/GPL configuration remain subject to license and provenance review.

### Supporting services
- OkHttp: planned central HTTP client.
- Cookie/session vault: user-controlled; encrypt persisted sensitive values where practical.
- Subtitle manager: full plan for embedded and external SRT, ASS/SSA and WebVTT; discovery, permitted retrieval, track selection and delay.
- MediaSession: notification, headset, Bluetooth and system media controls.
- Cache manager and bounded network recovery.
- Download Manager: optional, isolated module. It must not be required by the player core.

### Explicit exclusions for the initial plan
- GStreamer: not planned unless a measured requirement justifies its native build/runtime cost.
- aria2: not planned; add only if download tests show a concrete need.
- gallery-dl: not a video player backend and not required for the initial stack.

### Decision gates
Before adopting or bundling any component, compare compatibility, Android integration feasibility, performance, APK size, ABI coverage, security, maintenance, provenance and licensing. Pin exact versions only after the prototype phase.

All site support and downloads must obey provider restrictions and user authorization. No DRM, paywall or access-control bypass is allowed.
