# KVideo Android Application

**Status:** G2 Library browsing / G3 local playback — WIP.

## Implemented

- Import multiple videos through Android's system document picker.
- Import a folder tree through the Storage Access Framework and scan video files in nested folders.
- Persist the user's selected folder roots and local video metadata in app-private storage.
- Inspect display name, MIME type, file size, duration and resolution off the main thread when available.
- Browse All, Recent, Continue Watching and Folder views.
- Search videos; sort by name, last-played time, size or duration.
- Switch between list and grid presentation.
- Generate local video-frame thumbnails with a bounded 16 MB LRU cache and one active thumbnail decode at a time.
- Persist queue entries and playback resume position.
- Play selected local files using AndroidX Media3 ExoPlayer and its standard controls.

## Current boundaries

- The folder scanner is intentionally bounded: depth 16, 500 directories and 2,000 video files per scan. A truncated scan is reported to the Library UI.
- Thumbnail retrieval uses the Android framework. getScaledFrameAtTime is used on API 27+; API 24–26 retrieve one frame and downscale it before caching.
- Compatibility remains dependent on provider URI access, file container and device codec support.
- Online URLs, provider extraction, HLS/DASH playback, history management, downloads, subtitles and MediaSession notifications are not implemented yet.
- No code bypasses DRM, paywalls, provider access controls or Android storage permissions.
- Optional downloads remain separate from normal playback.

## Android playback and media stack

- AndroidX Media3 ExoPlayer 1.11.1 is the primary local playback engine.
- AndroidX Media3 UI PlayerView provides standard playback controls.
- AndroidX DocumentFile 1.1.0 provides access to user-selected folder trees.
- MediaMetadataRetriever generates metadata and local thumbnails; no thumbnail service or extra image-loading dependency is used.
- Dependencies are pinned through the Gradle version catalog.

## Device acceptance

On 2026-12-08, the user confirmed that an earlier functional APK installed cleanly and played a local offline video. The current Library/folder/thumbnail expansion remains pending its later phone acceptance pass, as scheduled in docs/ROADMAP.txt.

## Build validation

Run the following Gradle tasks when the deferred validation pass begins:

- ./gradlew :app:assembleDebug
- ./gradlew :app:testDebugUnitTest
- ./gradlew :app:lintDebug

The testing APK workflow must also verify package ID and version metadata before replacing the fixed testing prerelease.
