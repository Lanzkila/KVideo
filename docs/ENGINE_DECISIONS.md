# KVideo Engine Decision Log

## 2026-12-08 — Initial proposal (not final implementation)
Status: Proposed; pending evaluation.

- Primary playback candidate: AndroidX Media3 / ExoPlayer.
- Optional compatibility candidate: libVLC, only if test evidence justifies it.
- Direct stream and manifest resolution are separate from decoding/playback.
- yt-dlp is considered only as an optional source resolver for supported public URLs; it is not the player engine.
- FFmpeg is not included by default. Add only for a documented conversion or codec gap after native size and license review.
- GStreamer is not planned for the initial stack unless a measured requirement appears.
- gallery-dl and aria2 are out of scope for playback.
- Initial support target: local MediaStore/SAF files, direct progressive media, HLS, and DASH where device/backend capabilities permit.
- DRM-protected or access-controlled streams are not bypassed.

Decision rule: each candidate must pass a prototype matrix for compatibility, performance, APK size, ABI burden, maintainability, security, and licensing before adoption.
