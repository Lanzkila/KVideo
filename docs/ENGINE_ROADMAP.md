# KVideo Engine and Service Roadmap

## Architecture principles
- The player core is independent of websites, extractors, and download jobs.
- Source adapters resolve a URL into a typed playback result; they do not decode media.
- Playback backends consume typed media items through one common session contract.
- Downloading is optional and isolated from playback.
- Every external engine is isolated behind an interface, pinned/versioned, license-audited, integrity-checked, and tested before update.
- No DRM, paywall, authentication, or access-control bypass. Protected streams remain unsupported unless the provider supplies a permitted integration.

## Planned root modules

| Root path | Responsibility |
|---|---|
| app/ | Android UI, navigation, lifecycle, permissions |
| core/player/ | Playback controller and session contract |
| core/resolver/ | Resolver coordination and typed outcomes |
| core/network/ | HTTP transport, request policy, cancellation |
| core/model/ | Shared media/source/session models |
| core/download/ | Optional download contracts and orchestration |
| engine/media3/ | Primary playback backend |
| engine/libvlc/ | Optional compatibility backend evaluation |
| engine/ytdlp/ | yt-dlp runtime/bridge and resolver integration |
| engine/yt-dlp-ejs/ | EJS challenge-solver component |
| engine/javascript-runtime/ | Supported JS runtime integration |
| engine/ffmpeg/ | Media merge, remux and post-processing |
| engine/ffprobe/ | Media metadata and stream inspection |
| source/ | Direct and site-specific adapters |
| data/ | Library, history, cookies, subtitles, cache and downloads |

These directories initially contain planning README files only. Actual Gradle modules, Kotlin sources, native binaries, and runtime packages are deferred until the foundation and feasibility gates are approved.

## Playback backend

### Primary: AndroidX Media3 / ExoPlayer
Planned as the default playback backend because it is Android-native and modular.

Evaluation and implementation targets:
- Local files and supported HTTP progressive media.
- HLS and DASH VOD/live where manifest and device support permit.
- Embedded and external subtitles, audio/video track selection.
- Seeking, playback speed, aspect ratio, buffering and error reporting.
- Audio focus, MediaSession, notification/headset controls, PiP and lifecycle handling.
- Device-decoder capability checks and deterministic release of player resources.

### Optional compatibility backend: LibVLC
Keep the integration seam ready, but do not ship LibVLC by default.
Adopt it only if Media3 tests identify meaningful codec/container/protocol gaps and LibVLC passes comparative checks for:
- Codec and stream compatibility.
- Startup latency, APK size, ABI coverage, memory, battery and thermal use.
- Subtitle and track behavior.
- LGPL distribution obligations and dependency provenance.

No duplicate player UI or engine-specific logic may leak into the application layer.

## Source resolution and extraction

### Direct source resolver
- Validate URL scheme and reject malformed or unsupported destinations.
- Detect MIME type and HLS/DASH manifests without assuming a webpage URL is a media URL.
- Apply bounded redirects, response sizes and timeouts.
- Treat expiring signed URLs as sensitive values; never log them.
- Return a typed playback result with optional request headers, expiry, subtitle metadata and live capability.

### yt-dlp integration
yt-dlp is planned as a source resolver and optional download worker for supported sites. It is not a decoder and does not replace Media3/LibVLC playback.

Design requirements:
- Isolate it behind a YtDlpResolver / YtDlpDownloadWorker bridge.
- Evaluate the Python runtime/embedding route on Android before choosing libraries or packaging.
- Keep resolver and download APIs separate: playback resolution should return stream metadata/URL; download jobs should write to an app-managed destination.
- Use only supported public media or user-authorized authenticated sessions.
- Expose extractor version, source capability, structured errors and an explicit disable/rollback switch.
- Bound concurrency, runtime duration, output size and subprocess/native resource use.
- Keep cookies and headers in a controlled session vault; redact them from logs and diagnostics.

### yt-dlp-ejs and JavaScript runtime
Plan both components for compatible YouTube extraction.
- yt-dlp-ejs supplies the external JavaScript challenge-solving scripts expected by current yt-dlp YouTube extraction.
- A supported JavaScript runtime is required for EJS execution.
- Evaluate Deno first as the upstream-recommended candidate, but do not lock the Android runtime until ABI support, sandbox permissions, packaging, size, startup, updates and compatibility are proven.
- Compare bundled, managed-update and hybrid distribution strategies. Any downloaded component must be version-pinned, signature/hash-verified, stored safely, and rollback-capable.
- Runtime or EJS failure must produce a clear unsupported/temporary failure, not an app crash.

## Media processing tools

### FFmpeg
Planned as a media-processing utility, not the default playback engine.
Responsibilities:
- Merge separate audio/video tracks produced by supported download workflows.
- Remux compatible containers without unnecessary re-encoding.
- Perform permitted post-processing and optional format conversion only when explicitly requested.
- Run bounded tasks with progress, cancellation, temporary-file cleanup, and disk-space checks.
- Use a controlled Android native build/binary strategy; do not assume desktop binaries are usable on Android.

### FFprobe
Planned companion utility for:
- Container, duration, codec, bitrate, resolution and stream inspection.
- Audio, video and subtitle stream enumeration.
- Validating the completed output after merge/remux.
- Structured machine-readable output; avoid parsing unstable human-readable console text.

### FFmpeg/FFprobe release gates
- Record exact upstream version/commit, build flags, ABI coverage and binary checksum.
- Review LGPL/GPL configuration and all enabled optional components.
- Verify source/binary provenance, reproducible or auditable build process, notices and redistribution obligations.
- Test on target Android versions and supported ABIs.
- Track total APK size and update/rollback behavior.
- Never bundle a binary with unknown origin or license.

## Network and session services

### HTTP client
Plan OkHttp as the app-level network transport for direct sources, adapter requests, manifests and metadata.
- Central request policy, TLS defaults, bounded connect/read/call timeouts, redirect limits and structured cancellation.
- Do not weaken TLS validation to work around provider errors.
- Redact cookies, authorization headers, query tokens and signed URLs from logs.

### Cookie and session vault
- User-controlled session/cookie management.
- Encrypt persisted sensitive values using Android Keystore-backed keys where practical.
- Scope cookies to source/provider; support clear-one and clear-all.
- Do not silently import browser credentials or sync sessions externally.

### Subtitle manager
Plan full subtitle support:
- Embedded subtitle tracks and external SRT, ASS/SSA, and WebVTT files.
- Discover and load local subtitle files.
- Download remote subtitles only where the source permits it.
- Track selection, language preference, encoding handling, font/size/style, and subtitle delay.
- Keep subtitle retrieval separate from video resolution and playback session state.

### MediaSession
- Integrate Android media session for notification, lock-screen, wired headset and Bluetooth controls.
- Handle audio focus, noisy-route events, headset disconnect, foreground/background transitions and media-button commands.
- PiP is a playback UI feature and must restore state safely.

### Cache and recovery
- Bounded cache with size limits, eviction policy and clear-cache controls.
- Network state observation and recoverable error mapping.
- Reconnect with bounded exponential backoff and jitter.
- Cancel retries when playback is stopped, replaced or released.

## Optional download module

The Download Manager is a separate optional product area. It must not become a dependency of normal playback.

Planned responsibilities:
- Direct URL downloads for supported files.
- yt-dlp-backed jobs for supported sources, subject to source permissions.
- Queue, concurrent-job limit, progress, pause/resume when the underlying operation supports it, cancel, retry and job history.
- Destination selection through Android Storage Access Framework or an app-managed location.
- Storage-space checks, duplicate-job policy, temporary/partial-file cleanup and safe finalization.
- FFmpeg merge/remux for compatible separate tracks; FFprobe validation of final output.
- Background execution through Android-supported scheduling/foreground-service patterns, respecting current platform restrictions.
- Clear status for unsupported, expired, authentication-required, canceled and failed jobs.

Download safety:
- Never bypass DRM, paywalls, private access controls or source restrictions.
- Do not save protected media merely because a resolver can identify a URL.
- Do not retry indefinitely; retries must be bounded and user-cancelable.
- Avoid overwriting an existing file without an explicit conflict policy.
- Keep partial files separate from completed library entries until validation succeeds.

## Typed source contract (design target)

Each resolver returns one of:
- DirectMedia(url, mimeType?, headers?, expiry?, subtitles?, live?)
- HlsManifest(url, headers?, expiry?, subtitles?)
- DashManifest(url, headers?, expiry?, subtitles?)
- EmbeddedPlayback(provider, embedUri, allowedOrigins)
- Unsupported(reasonCode, userMessage, retryable)

Requirements:
- HTTPS preferred; allow HTTP only when explicitly supported and user-visible.
- Restrict redirects and reject local/private network targets unless the user explicitly selected a local resource.
- Cancellation propagates from UI through resolver and network stack.
- Expiring URLs may be refreshed only by the same permitted source adapter.
- A resolver result must not be assumed safe or valid after its expiry time.

## Session state and resource safety
- Explicit state machine: Idle → Resolving → Preparing → Buffering → Ready/Playing ↔ Paused → Ended/Error → Released.
- One owner for each player instance; release deterministically on session end.
- No Activity, Fragment, View, or Compose references inside engine repositories.
- Every coroutine, process and network operation has structured cancellation and bounded retry.
- Never spin/poll indefinitely; use event-driven callbacks and lifecycle-aware flows.
- Prevent stale resolver results or download callbacks from replacing a newer playback request.

## Acceptance gates
1. Unit tests for URL validation, resolver selection, capability matching, state transitions, retry policy, download state machine and error mapping.
2. Instrumentation tests for local MP4, network MP4, HLS VOD/live, DASH VOD/live, subtitles, audio tracks, MediaSession, PiP and lifecycle.
3. Download tests for direct files, yt-dlp fixtures, separate audio/video merge, final FFprobe validation, cancellation, interruption, low storage, duplicate jobs and cleanup.
4. Security tests for redirect policy, private-network rejection, credential redaction, cookie isolation and downloaded component integrity.
5. Long-run tests and memory/resource profiling; player/process release counts must match creation counts.
6. Regression matrix across API levels and physical devices before engine updates.
7. Every adapter declares capabilities, fixtures, expected failures and a disable switch.
