# KVideo Playback Engine Roadmap

## Architecture principles
- Player core is independent of any website or extractor.
- Source adapters resolve a user-provided URL into a typed playback result; they do not own playback.
- Playback backends consume typed media items and expose a common session contract.
- Local media, online direct media, and live streams share session controls where possible.
- Every external engine is isolated behind an interface, pinned/versioned, license-audited, and tested before update.
- No DRM, paywall, authentication, or access-control bypass. Protected streams remain unsupported unless the provider offers a permitted playback integration.

## Proposed layers

`app/`
- Compose UI, navigation, app lifecycle, permissions, presentation state.

`core/model/`
- MediaItem, MediaSource, TrackInfo, PlaybackState, SourceCapability, PlaybackError.

`core/player-api/`
- PlayerController, PlayerSession, PlayerEvent, PlayerConfiguration, PlaybackBackend interface.

`engine/media3/`
- Primary Android playback backend using AndroidX Media3 ExoPlayer.
- Local progressive files, HTTP progressive, HLS, DASH, subtitles, audio/video track selection, caching only where permitted.
- MediaSession integration, audio focus, notification controls, PiP integration.

`engine/compat/`
- Optional secondary backend evaluation (e.g. libVLC) for codec/container compatibility gaps.
- Not included by default; only adopt if measured tests demonstrate a real coverage benefit without unacceptable APK size, ABI burden, or licensing complexity.

`source/direct/`
- Direct URL resolver and MIME/manifest detection with safe timeouts and bounded redirects.

`source/adapters/`
- Site-specific adapter interfaces and isolated implementations.
- Use documented provider APIs, official embeds, or maintained upstream extractors where lawful and technically permitted.
- No hard-coded assumption that a website page URL is a playable media URL.

`source/registry/`
- Capability registry, adapter selection, version compatibility, diagnostics, fallback policy.

`data/local/`
- MediaStore and Storage Access Framework repositories, local metadata, bookmarks, history, queue, resume positions.

`data/network/`
- HTTP client, request policy, cancellation, cookies/session vault, network status.

`data/settings/`
- DataStore preferences and migration.

## Engine choices and evaluation

### Primary: AndroidX Media3 / ExoPlayer
Evaluate as default because it is Android-native and supports common progressive, HLS, and DASH playback paths with a modular extension ecosystem.
Required evaluation:
- H.264/H.265/VP9/AV1 support depends on device decoder capability.
- HLS and DASH live/VOD manifests.
- Subtitle formats and external subtitle selection.
- Track switching, seek behavior, buffering, retry, audio focus, PiP, background session.
- Resource release and lifecycle correctness.

### Optional compatibility backend: libVLC
Evaluate only after Media3 test coverage exposes concrete gaps. Compare codec coverage, ABI size, startup time, memory, battery, subtitle behavior, and license obligations. Do not ship both engines without a documented reason.

### Site extraction / source adapters
- Prefer official APIs or provider-supported playback endpoints.
- Evaluate maintained extractor libraries individually; do not blindly embed a downloader stack as the playback engine.
- yt-dlp may be considered as a URL-resolution adapter for compatible public sources, not as a decoder/player.
- gallery-dl is not a video playback engine and is not part of the initial player stack.
- FFmpeg is not the default playback backend; evaluate only for a specific unsupported format/transcode requirement, with ABI and LGPL/GPL compliance reviewed.
- Do not add GStreamer unless a verified requirement justifies its additional native build/runtime complexity.
- Do not add aria2: it is a downloader and not required for playback.

## Typed source contract (design target)
Each resolver returns one of:
- DirectMedia(url, mimeType?, headers?, expiry?, subtitles?, live?)
- HlsManifest(url, headers?, expiry?, subtitles?)
- DashManifest(url, headers?, expiry?, subtitles?)
- EmbeddedPlayback(provider, embedUri, allowedOrigins)
- Unsupported(reasonCode, userMessage, retryable)

Requirements:
- Validate scheme (HTTPS preferred; HTTP only where explicitly allowed).
- Restrict redirects and reject local/private network targets unless user explicitly selected a local resource.
- Never log cookies, authorization headers, signed URLs, or personal tokens.
- Bound resolver timeouts, response sizes, redirect counts, and retries.
- Cancellation must propagate from UI through adapter and network stack.
- Expiring URLs may be refreshed only by the same permitted source adapter.

## Live-stream behavior
- Support HLS and DASH live streams when manifest and server behavior are compatible.
- Live window indicator and live-edge seek action.
- Reconnect with bounded exponential backoff and jitter.
- Distinguish network loss, expired URL, server rejection, malformed manifest, unsupported codec, and end-of-stream.
- Cancel retries when user exits or switches media.
- Test long-running playback, manifest refresh, discontinuities, segment gaps, timestamp drift, and device sleep/wake.

## State and resource safety
- Explicit state machine: Idle → Resolving → Preparing → Buffering → Ready/Playing ↔ Paused → Ended/Error → Released.
- One owner for each player instance; release deterministically on session end.
- No Activity, Fragment, View, or Compose references inside engine repositories.
- Every coroutine/network operation has structured cancellation and bounded retry.
- Never spin/poll indefinitely; use event-driven callbacks and lifecycle-aware flows.
- Ensure stale resolver results cannot replace a newer playback request.

## Engine acceptance gates
1. Unit tests for URL validation, resolver selection, capability matching, state transitions, retry policy, and error mapping.
2. Instrumentation tests for local MP4, network MP4, HLS VOD/live, DASH VOD/live, subtitles, audio tracks, and PiP.
3. Lifecycle tests: rotate, background/foreground, process recreation, headphone disconnect, audio focus loss, network change, and rapid media switching.
4. Long-run tests and memory/resource profiling; player release count must match creation count.
5. Regression matrix across API levels and physical devices before updating any engine version.
6. Every source adapter has deterministic fixtures, expected capability metadata, failure cases, and a disable switch.
