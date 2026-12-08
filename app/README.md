# KVideo Android Application

**Status:** G2 UI / G3 local playback prototype / WIP.

The app now has a usable local-playback test path:
- Select a video using Android's system document picker.
- Play, pause, seek and use the standard Media3 controller.
- Replace or close the selected video.
- Preserve the selected document URI across normal Activity recreation when the provider grants persistable access.
- Pause playback when the Activity leaves the foreground and release the player when the screen is disposed.

## Current boundaries

- This is an early local-player prototype, not the finished KVideo interface or full media library.
- Playback compatibility depends on the device decoder and media container/codec.
- Online URLs, website extraction, HLS/DASH network playback, queue/history, downloads, subtitles and MediaSession notifications are not implemented in this prototype.
- Website extraction and source adapters do not belong in Activity or UI code.
- Optional download orchestration must remain separate from normal playback.
- Do not add engine binaries, cookies, source credentials or signing keys to this module.

## Android playback stack

- AndroidX Media3 ExoPlayer is the primary local playback engine.
- AndroidX Media3 UI PlayerView provides the standard playback controls.
- Media3 dependencies are pinned together through the version catalog.
- The system document picker provides access to user-selected video files without broad storage permissions.

## Device smoke test

On 2026-12-08, the user confirmed the testing APK installed cleanly and played a local offline video. This validates the basic local playback path on that device only; it does not establish compatibility with every codec or Android device.

## Validation

Run the following Gradle tasks:

- ./gradlew :app:assembleDebug
- ./gradlew :app:testDebugUnitTest
- ./gradlew :app:lintDebug

The dedicated testing APK workflow publishes only after these tasks and APK package/version validation pass. A physical-device test is still required for codec compatibility, audio/video output and lifecycle behavior.
