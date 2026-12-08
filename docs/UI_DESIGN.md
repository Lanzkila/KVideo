# KVideo UI / UX Roadmap

## Product direction
A focused, modern video player. The player surface is the primary experience; library, online sources, queue, optional downloads and settings support playback rather than competing with it. Design for Android phones first and tablets through adaptive layouts.

## Navigation model
Bottom navigation:
1. **Library** — local videos, folders, recent, continue watching.
2. **Online** — open a URL, browse configured sources, recent online sessions.
3. **Queue** — current playlist, next items, saved playback queue.
4. **More** — history, optional downloads, settings, about.

The navigation bar may hide while immersive playback is active and return predictably on exit. Do not hide controls during ordinary browsing.

## Screen roadmap

### Library
- Top app bar: title, search, sort/filter, overflow.
- Tabs or filters: All videos, Folders, Recent, Continue watching.
- Grid/list toggle with thumbnail, duration, resolution (when known), file size, and last played.
- Empty state with a clear folder/file picker action.
- Multi-select actions: add to queue, details, delete only with confirmation, share/open with.
- Permission-denied and restricted-folder states must explain the Android system limitation.

### Online
- URL input with paste, validation, and clear error states.
- Source catalogue grouped by supported capability, not a misleading claim of universal compatibility.
- Source status: supported, needs sign-in, unsupported, temporarily unavailable.
- Recent URLs and pinned sources.
- A site page may open an embedded web view only when allowed and technically appropriate; playback must use a supported media handoff, not silently scrape arbitrary page content.

### Player
- Full-screen video canvas with auto-hiding controls.
- Top overlay: back, title, cast/route action only when implemented, overflow.
- Center controls: play/pause, seek backward/forward.
- Bottom controls: timeline, elapsed/remaining time, audio/subtitle tracks, playback speed, aspect ratio, playlist.
- Gesture zones: left brightness, right volume, horizontal seek; gestures configurable and disabled when conflicting with accessibility.
- Long-press speed boost only if stable and clearly indicated.
- Lock controls, screen rotation, fit/fill/crop, subtitle delay, audio delay, and decoder selection only when supported by backend.
- Buffering, reconnecting, unsupported codec, expired URL, and network error states must be visually distinct.

### Queue / History
- Queue supports reorder, remove, clear, repeat, shuffle, and play-next.
- History supports resume, remove one, clear all, and privacy/incognito behavior.
- Resume position is stored locally and reset when playback completes or user clears history.

### Downloads (optional module)
- Dedicated download list with queued, resolving, downloading, processing, completed, paused, canceled and failed states.
- Show source/title, progress, size when known, destination, and clear error details.
- Job detail actions: pause/resume when supported, cancel, retry, open completed file, and remove record.
- Queue/concurrency controls and download destination settings.
- Distinguish a media file that is ready to play from a download that has passed final validation.
- Downloads must remain optional; disabling/removing the module must not affect local or online playback.

### Settings
- Playback: default speed, seek interval, orientation, aspect ratio, auto-play next, resume behavior.
- Decoder: automatic default; expose advanced choices only if validated.
- Subtitles: language preference, size, style, encoding and delay.
- Network: buffering policy, data saver, and legitimate request-header policy.
- Downloads: enable/disable optional module, concurrent jobs, destination and storage handling.
- Appearance: theme, dynamic color, thumbnail density, player control timeout.
- Privacy: clear history, cookie/session management, diagnostics opt-in.
- About: app version, engine versions, licenses, changelog, diagnostics export.

## Visual system
- Material 3 foundation with restrained surfaces and clear hierarchy.
- Dark theme optimized for video viewing; light theme remains supported.
- Use consistent spacing, typography, iconography, and motion.
- Avoid oversized cards and unnecessary dashboard decoration.
- Loading states use skeletons only for content lists; playback uses a compact progress/buffering indicator.
- Motion must be short, interruptible, and respect Android animation settings.

## Accessibility and device behavior
- TalkBack labels for every control; meaningful focus order.
- Minimum touch target 48dp.
- Keyboard, headset, Bluetooth, and MediaSession controls.
- Handle cutouts, landscape, foldables/tablets, multi-window, PiP, and external displays.
- Restore player state after process recreation without retaining Activity or View references.

## UI acceptance checks
- Every screen has loading, empty, error, and content states where applicable.
- Back navigation returns to the prior logical screen and preserves playback when intended.
- No control is decorative/inert; all visible actions work.
- UI tests cover navigation, player controls, orientation changes, accessibility labels, permission denial, and download job states.
- Player controls remain usable on small screens and with system gesture navigation.
