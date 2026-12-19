# KVideo UI / UX Roadmap

## Product direction
A focused, modern video player. The player surface is the primary experience; library, online sources, queue, optional downloads and settings support playback rather than competing with it. Design for Android phones first and tablets through adaptive layouts.

## Navigation model
Bottom navigation on compact screens and a navigation rail on expanded screens:
1. **Library** — a destination with two inner collection tabs: **Local Files** and **Online**.
2. **Network** — future source discovery, URL entry and supported online providers (G4). Items explicitly saved/added from Network will appear in Library > Online.
3. **Queue** — current playlist and saved playback queue.
4. **More** — history, optional downloads, settings and about.

Library collection tabs are not primary navigation destinations. Local Files owns device/SAF imports and local folder browsing. Online is a saved-item collection, not a second Network browser; its empty state remains until the Network destination can provide saved items.

The navigation bar may hide while immersive playback is active and return predictably on exit. Do not hide controls during ordinary browsing.

## Library implementation order
1. Multi-file video import through Android's Storage Access Framework.
2. Keep a private app library index with persistent document URI permissions when offered.
3. Query display name, MIME type and file size; inspect duration/resolution without blocking the UI thread.
4. Provide All, Recent, Continue Watching, Favorites and hierarchical Folder filters.
5. Provide search across video names, folder paths and MIME/format metadata.
6. Provide name, last-played, file-size, duration and added-date sorting with stable tie-breaks.
7. Provide adaptive List/Grid cards with responsive compact-phone actions.
8. Persist Library tab, search, filters, sort, layout, active folder, favorites and playback progress.
9. Add folder tree import/grouping with bounded SAF scanning and persisted relative paths.
10. Show scan progress and cancellation; manage folder sources by SAF tree URI, reselect revoked grants and keep a changed tree URI as a separate source until the user removes the old one.
11. Generate thumbnails from local video URIs with bounded decode concurrency and a memory-limited cache.
12. Multi-select mode supports bulk queue and confirmed Library removal; favorites and media details are available per item.
13. Complete revoked-permission recovery, full accessibility labels/focus order, responsive layout review and phone acceptance.

## Screen roadmap

### Library
- Top app bar: title, search, sort/filter and import action.
- Filters: All, Recent, Continue Watching, Favorites and hierarchical Folders.
- Grid/list toggle with a consistent selected/playing state, title, duration badge, resolution (when known), file size and playback status.
- Thumbnail loading, ready and unavailable states are visually distinct; favorite and duration overlays remain legible on both themes.
- The Library header contains Material-style vector actions for video import, folder import, MediaStore refresh and selection; cards show Main and Queue with secondary actions in a three-dot menu.
- Empty states distinguish an empty library from an empty filter/search result and provide a clear next action.
- Multi-select actions: add to queue, share, and remove Library entries only with confirmation; per-item details and share are available in List/Grid. Never delete the underlying user file.
- Permission-denied or revoked document URI states must explain the Android system limitation; users can reselect the folder to restore a missing grant. Never silently replace a saved folder source when Android returns a different tree URI.

### Online
- URL input with paste, validation and clear error states.
- Source catalogue grouped by supported capability, not a misleading claim of universal compatibility.
- Source status: supported, needs sign-in, unsupported or temporarily unavailable.
- Recent URLs and pinned sources.
- A site page may open an embedded web view only when allowed and technically appropriate; playback must use a supported media handoff, not silently scrape arbitrary page content.

### Player
- Full-screen video canvas with auto-hiding controls.
- Top overlay: back, title, cast/route action only when implemented, overflow.
- Center controls: play/pause and seek backward/forward.
- Bottom controls: timeline, elapsed/remaining time, audio/subtitle tracks, playback speed, aspect ratio and playlist.
- Gesture zones: left brightness, right volume and horizontal seek; gestures configurable and disabled when conflicting with accessibility.
- Long-press speed boost only if stable and clearly indicated.
- Lock controls, screen rotation, fit/fill/crop, subtitle delay, audio delay and decoder selection only when supported by backend.
- Buffering, reconnecting, unsupported codec, expired URL and network error states must be visually distinct.

### Queue / History
- Queue supports reorder, remove, clear, repeat, shuffle and play-next.
- History supports resume, remove one, clear all and privacy/incognito behavior.
- Resume position is stored locally and reset when playback completes or user clears history.

### Downloads (optional module)
- Dedicated download list with queued, resolving, downloading, processing, completed, paused, canceled and failed states.
- Show source/title, progress, size when known, destination and clear error details.
- Job detail actions: pause/resume when supported, cancel, retry, open completed file and remove record.
- Queue/concurrency controls and download destination settings.
- Distinguish a media file that is ready to play from a download that has passed final validation.
- Downloads must remain optional; disabling/removing the module must not affect local or online playback.

### Settings
- Playback: default speed, seek interval, orientation, aspect ratio, auto-play next and resume behavior.
- Decoder: automatic default; expose advanced choices only if validated.
- Subtitles: language preference, size, style, encoding and delay.
- Network: buffering policy, data saver and legitimate request-header policy.
- Downloads: enable/disable optional module, concurrent jobs, destination and storage handling.
- Appearance: theme, dynamic color, thumbnail density and player control timeout.
- Privacy: clear history, cookie/session management and diagnostics opt-in.
- About: app version, engine versions, licenses, changelog and diagnostics export.

## Visual system
- Material 3 foundation with a restrained blue-cyan media palette, consistent rounded shapes and clear hierarchy.
- Dark theme optimized for video viewing; light theme remains supported with matched contrast and surface roles.
- Use consistent spacing, typography, iconography and motion.
- Avoid oversized cards and unnecessary dashboard decoration.
- Loading states use skeletons only for content lists; playback uses a compact progress/buffering indicator.
- Motion must be short, interruptible and respect Android animation settings.

## Accessibility and device behavior
- TalkBack labels for every control; meaningful focus order.
- Minimum touch target 48dp.
- Keyboard, headset, Bluetooth and MediaSession controls.
- Handle cutouts, landscape, foldables/tablets, multi-window, PiP and external displays.
- Restore player state after process recreation without retaining Activity or View references.

## UI acceptance checks
- Every screen has loading, empty, error and content states where applicable.
- Back navigation returns to the prior logical screen and preserves playback when intended.
- No control is decorative/inert; all visible actions work.
- UI tests cover navigation, player controls, orientation changes, accessibility labels, permission denial and download job states.
- Player controls remain usable on small screens and with system gesture navigation.
