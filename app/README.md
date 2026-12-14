# KVideo Android Application

**Status:** G2 Library browsing / G3 local playback — WIP.

## Implemented

- Import multiple videos through Android's system document picker.
- Import a folder tree through the Storage Access Framework and scan nested video folders with live progress and cancellation.
- Re-scan a saved source at its original folder location when permission remains available, or reselect the folder if its persisted grant was revoked. A different tree URI is saved as a separate source until the user removes the old entry.
- A complete re-scan of the same tree URI reconciles stale KVideo records; an incomplete/truncated scan keeps prior entries. A reselected folder with a different URI is kept separately instead of replacing the original source.
- Manage multiple folder sources independently by SAF tree URI; identically named sources stay distinct and can be removed without deleting their phone files.
- Persist selected folder roots, local video metadata and relative folder paths in app-private storage.
- Inspect display name, MIME type, file size, duration and resolution off the main thread when available.
- Browse All, Recent, Continue Watching and Folder views.
- Search videos; sort by name, last-played time, size or duration.
- Switch between list and grid presentation.
- Generate local video-frame thumbnails with a 16 MB LRU cache and one active thumbnail decode at a time.
- View media details including format, size, duration, resolution, folder, last-played time and resume position.
- Select multiple videos, queue them in one batch, or remove their Library/Queue records after confirmation.
- Persist queue entries and playback resume position.
- Play selected local files using AndroidX Media3 ExoPlayer and its standard controls.

## Current boundaries

- Folder scanning is bounded to depth 16, 500 directories and 2,000 video files per scan; progress reports visited folders/video count and supports cancellation between entries.
- Thumbnail retrieval uses the Android framework. Scaled frame extraction is used on API 27+; API 24–26 retrieve one frame and downscale it before caching.
- Removing a video or folder source from Library does not delete source files from the phone; confirmation removes only app records and, for a source folder, its persisted SAF grant.
- Compatibility remains dependent on provider URI access, media container and device codec support.
- Online URLs, provider extraction, HLS/DASH playback, full history management, downloads, subtitles and MediaSession notifications are not implemented yet.
- No code bypasses DRM, paywalls, provider access controls or Android storage permissions.
- Optional downloads remain separate from normal playback.

## Android playback and media stack

- AndroidX Media3 ExoPlayer 1.11.1 is the primary local playback engine.
- AndroidX Media3 UI PlayerView provides standard playback controls.
- AndroidX DocumentFile 1.1.0 provides access to user-selected folder trees.
- MediaMetadataRetriever generates metadata and local thumbnails; no thumbnail service or extra image-loading dependency is used.
- Dependencies are pinned through the Gradle version catalog.

## Device acceptance

On 2026-12-08, the user confirmed that an earlier functional APK installed cleanly and played a local offline video. The current Library, folder, thumbnail and multi-select expansion remains pending its later phone acceptance pass, as scheduled in docs/ROADMAP.txt.

## Build validation

When the deferred validation pass begins, run:

- ./gradlew :app:assembleDebug
- ./gradlew :app:testDebugUnitTest
- ./gradlew :app:lintDebug

The testing APK workflow must also verify package ID and version metadata before replacing the fixed testing prerelease.
