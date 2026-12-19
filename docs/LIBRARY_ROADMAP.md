# KVideo Library — Dedicated Roadmap

**Scope:** Android local-media Library only  
**Current status:** L1–L11 are [WIP]; L12 is [TODO]  
**Rule:** This document owns the Library work breakdown. The master roadmap tracks the overall project; this file tracks Library details.

---

## 1. Goal and boundaries

Build a dependable local video library that lets users import, browse, organize, search, inspect and start playing videos stored on their device or in user-selected document providers.

The Library is the first complete product area to finish. Online sources, site extraction, download management, history screens and general Settings are outside this plan. The existing Queue is only touched where Library actions hand videos to it.

### Non-negotiable behaviour

- The **Keluarkan daripada Library** action must never delete or modify an original phone file. Permanent deletion is a separate, explicitly confirmed action.
- Permanent deletion must use Android's consent flow for MediaStore items when required, and SAF deletion only when the selected document provider permits it.
- Ask Android for access through the Storage Access Framework (SAF). Do not request broad storage access for ordinary Library use.
- For automatic device-video discovery, show an in-app explanation before requesting Android's video-only runtime permission. Never request `MANAGE_EXTERNAL_STORAGE` for the video Library.
- Use `READ_EXTERNAL_STORAGE` on Android 12L and older, `READ_MEDIA_VIDEO` on Android 13, and `READ_MEDIA_VIDEO` plus `READ_MEDIA_VISUAL_USER_SELECTED` on Android 14 and newer.
- Support full, selected-video and denied access as distinct states. Re-check the actual grant when the app resumes; do not persist permission state as an application preference.
- Import and folder selection through SAF remain available when runtime media permission is denied.
- Scan MediaStore off the main thread, preserve user playback progress, bound the scan, and never purge stale records after a partial/limited or truncated result.
- Treat each document URI and each SAF tree URI as the identity of a selected source. A folder display name is not a unique identifier.
- Explain missing, revoked or temporary permissions. Never silently replace an existing source when Android returns a different tree URI.
- Never remove old Library records after an incomplete, truncated or partially inaccessible folder scan.
- Keep file inspection, folder scanning and thumbnail decoding off the main thread.
- Bound traversal, decoding, caching and work concurrency. Every long-running operation must support cancellation where practical.
- Preserve the currently working local playback path while Library code is reorganized.
- Code being present does not make a phase [DONE]. Required automated checks and device acceptance must pass.

## 2. Existing baseline on `main`

The following capabilities already exist in code and must be preserved while being audited:

| Area | Existing implementation | Remaining acceptance / work |
|---|---|---|
| App shell | Compose + Material 3; Library is a primary destination | Final hierarchy, polish and responsive review |
| Individual import | Android multi-document picker for video files | Verify provider edge cases, duplicate handling and permission recovery |
| Folder import | SAF tree picker and recursive folder scanner | Verify limits, cancellation, partial failures and source recovery |
| Folder browsing | Root and nested folder entries derived from imported paths | Improve navigation clarity and large-library efficiency |
| Metadata | Display name, MIME type, size, duration and dimensions | Add robust unavailable/stale states and refresh rules |
| Thumbnail | Framework frame extraction, one decoder at a time, 16 MB LRU | Failure placeholder, invalidation, lifecycle and performance tests |
| Browsing | All, Recent, Continue Watching and Folders filters | Define precise semantics and add useful filters only when justified |
| Sorting | Name, last played, size and duration | Add deterministic tie-breaks and optional date-added sorting |
| Layout | List and adaptive grid | Verify density, small-screen fit and layout-state persistence |
| Details | Format, size, duration, resolution, folder, last-played and resume position | Improve presentation and missing-field states |
| Multi-select | Select visible items, queue in bulk, remove records in bulk | Selection edge cases, clearer actions and accessibility |
| Removal | **Keluarkan daripada Library** removes only KVideo records; **Padam permanent dari peranti** is a separate destructive action | Verify Android confirmation/permission flows, SAF provider support, and permission cleanup |
| Playback handoff | Local selection starts Media3 playback; resume position is saved | Regression-test Library/player lifecycle and state refresh |
| Persistence | JSON records in app-private SharedPreferences | Define migration path before the Library becomes large |

Relevant current implementation:
- `app/src/main/java/com/lanzkila/kvideo/ui/KVideoApp.kt`
- `app/src/main/java/com/lanzkila/kvideo/model/LocalVideo.kt`
- `app/src/main/java/com/lanzkila/kvideo/data/local/LocalFolderScanner.kt`
- `app/src/main/java/com/lanzkila/kvideo/data/local/LocalLibraryStore.kt`
- `app/src/main/java/com/lanzkila/kvideo/data/local/LocalVideoInspector.kt`
- `app/src/main/java/com/lanzkila/kvideo/data/local/LocalVideoThumbnailLoader.kt`

The current scanner is deliberately bounded to depth 16, 500 directories and 2,000 videos per scan. The thumbnail loader currently allows one active decode and keeps a 16 MB in-memory LRU cache. These are existing safety limits, not promises of unlimited scanning.

## 3. Screen blueprint — top to bottom

### 3.0 Library collection tabs

Library has two separate collections:

1. **Local Files** — videos imported from device storage or user-selected SAF documents/folders. This tab owns local import, folder browsing, local metadata, thumbnails, search, filters, sorting, selection and removal.
2. **Online** — a collection of online videos the user saves or adds from the future **Network** destination. This tab is not the Network browser, site catalogue or resolver.

The future Network destination owns source discovery and online playback handoff. When a supported item is explicitly saved/added there, its Library record will appear in Library > Online. Do not mix online records into Local Files, its folder scanner, or its storage permissions. Until Network is implemented, Online must show a clear empty state explaining where its future items will come from.

The selected Library tab is independent from the app's primary navigation destination and should be restored when the user leaves Library and returns. Local Files state such as its filter, search, folder and scroll position must remain stable when switching between the two Library tabs.

The finished Library screen should follow this visual and interaction order. Controls must remain functional; do not add decorative buttons without behaviour.

### 3.1 Top app bar and library summary

- Show the Library title and a concise item count.
- Show the count for the current view separately from the total local-library count when a filter or folder is active.
- Keep primary actions easy to reach: **Add videos**, **Add folder**, and **Select**.
- On narrow screens, avoid forcing all actions into one crowded row. Use an overflow menu or compact icon buttons with accessible labels.
- During a folder scan, show an unmistakable active state and prevent starting a second scan.

### 3.2 Search

- Search by video display name first.
- Later extend search to folder name/path, file extension or MIME type, and other indexed metadata only when the experience remains fast.
- Search must combine predictably with the selected filter and active folder.
- Provide a clear-search action and a proper no-results state.
- Search must not reset the user's current folder unexpectedly.
- Debounce expensive matching only if profiling shows it is needed; simple in-memory filtering should remain immediate for ordinary library sizes.

### 3.3 Main filters

The core filters remain implemented in the model and filtering logic, but their visible chip row is temporarily hidden in the current APK review build. Reintroduce and rearrange the controls after the user reviews the test APK.

When restored, keep the core filters visible and understandable:

1. **All** — every valid item currently registered in KVideo.
2. **Recent** — recently played items, ordered by last-played time. Do not label newly imported items as recently played.
3. **Continue Watching** — items with a meaningful saved position that have not reached the completion threshold.
4. **Folders** — source roots and their nested directory groups.

Future filters such as Unplayed, Favorites or file-type filters are optional and must not delay finishing the core experience.

### 3.4 Folder breadcrumb and folder index

When Folders is selected:

- Show all registered folder roots, with a video count and source-access status.
- Distinguish roots with the same display name using a short, readable secondary label.
- Opening a root shows its nested folders and videos.
- Opening a nested folder shows a breadcrumb and a clear way to return to its parent or folder index.
- Keep the source tree URI as the identity; never merge roots merely because their names match.
- Empty folders, inaccessible folders and folders with zero supported videos need distinct explanatory states.
- Rescan and Remove Source actions belong to the root source, not every nested folder.
- Do not show root-only actions on a nested directory row.

### 3.5 Sort and layout controls

Initial supported sorting:
- Name A–Z.
- Last played, newest first.
- File size, largest first.
- Duration, longest first.

Planned refinements:
- Add date added when the metadata is trustworthy.
- Define stable secondary sorting so items do not jump unpredictably when primary values are equal or unknown.
- Put sort choices in a compact menu or bottom sheet.
- Keep List/Grid switching visible but secondary to browsing.
- Persist the selected layout and sort preference.

### 3.6 Video cards — List mode

Each row should provide:
- A thumbnail with a fixed, consistent aspect ratio.
- The complete video title, truncated only when necessary.
- Duration and useful metadata (resolution and file size where available).
- A clear playing or continue-watching indicator.
- One obvious primary action to play.
- Secondary actions for Queue, Details and Remove, placed in a menu or a compact action area.
- A selection checkbox only while multi-select mode is active.

Avoid showing every possible action as a full-width button. The row should remain readable on compact phones.

### 3.7 Video cards — Grid mode

Each card should provide:
- A 16:9 preview thumbnail or a consistent placeholder.
- A readable title, preferably up to two lines.
- Duration overlay or a nearby duration label.
- One concise metadata line.
- A clear play action.
- A details/overflow action and a selection affordance when relevant.

Grid columns must adapt to available width. Do not force a fixed number of columns on every phone or tablet.

### 3.8 Now Playing integration

- Keep playback state visible in Library without turning the entire Library into a player dashboard.
- The active item must be identifiable and its current state must not be lost when the user changes filters or opens a folder.
- The eventual full-screen player route is owned by the Playback plan. Library must provide a stable handoff and return path.
- Returning from playback should restore the previous Library filter, search, folder and scroll position.

### 3.9 Details panel

Show:
- Title and thumbnail.
- File/provider name and source folder.
- Format/MIME type.
- File size.
- Duration.
- Resolution.
- Date added when known.
- Last played time.
- Resume position and playback completion state.
- Availability/access status when the URI can no longer be opened.

Unknown metadata must be shown as unknown or omitted; never fabricate values. The panel should use a dialog or bottom sheet that works on small screens and supports scrolling.

### 3.10 Empty, loading, error and partial states

Provide distinct states for:
- First launch with no videos.
- No results for the current search.
- A filter with no matching videos.
- An empty selected folder.
- Folder scan in progress, including counts and Cancel.
- Folder scan completed with no videos.
- Folder scan partially completed because some directories were inaccessible or a safety limit was reached.
- A saved source whose permission was revoked.
- A video record whose file was moved, deleted or is no longer accessible.
- Metadata or thumbnail extraction failure.

A partial scan must explain that its results may be incomplete and must not be presented as a fully synchronized source.

## 4. Import and source-management flows

### 4.1 Import individual videos

- Open the Android multi-document picker with the video MIME filter.
- Accept zero, one or multiple selected documents without crashing.
- Retain read access only when Android grants a persistable permission.
- Inspect metadata on an IO dispatcher.
- Deduplicate by canonical document URI; repeated import must update the existing record rather than create duplicates.
- Preserve existing last-played and resume information when refreshing metadata.
- Report files that could not be inspected and still keep successfully imported files.
- Do not block Library rendering while a large selection is inspected.

### 4.2 Import a folder tree

- Let Android's SAF picker grant access to one selected tree.
- Persist the tree URI and read permission when available.
- Scan recursively with explicit limits and cancellation checks.
- Skip non-video files and apply the documented supported-extension/MIME policy.
- Keep a stable relative folder path for each discovered video.
- Prevent the same document URI from being inserted twice.
- Display progress using directories visited, videos found and inaccessible directories.
- Clearly report truncation and inaccessible paths.
- Do not treat an incomplete scan as authoritative.

### 4.3 Rescan and permission recovery

- If the saved tree permission remains valid, open the picker at the saved location when Android supports it.
- If permission is missing, ask the user to choose the source again.
- If Android returns a different tree URI, retain the old source and add the new one separately. Never silently overwrite the original source.
- Only reconcile stale records after a complete scan of the same tree URI.
- Keep previous data if scanning fails, is cancelled, is truncated or has inaccessible directories.
- Ensure cancellation does not leave the source marked as successfully synchronized.

### 4.4 Remove video and remove source

Keep these as separate actions:

**Remove video from Library**
- Remove its KVideo record and the matching Queue entry.
- Release a standalone document permission only when it is no longer referenced.
- Do not release a parent tree permission for one child item.
- Never delete the original file through this Library-only action; use the separate permanent-delete action only after explicit confirmation.

**Remove folder source**
- Show the source name and the number of affected Library/Queue records.
- Remove records belonging to that exact tree URI.
- Release that tree's persisted permission after confirmation.
- Do not affect another source with the same display name.
- Removing a source never deletes files or folders from the phone. Permanent deletion must be a separate item-level action with explicit confirmation.

## 5. Catalog, metadata and data rules

### 5.1 Identity and duplicate rules

- Use document URI as the item identity.
- Use SAF tree URI plus relative path for source grouping.
- Treat display names as labels, not identities.
- Do not deduplicate different files solely because their names, sizes or durations match.
- Handle a URI that becomes inaccessible without crashing or silently deleting its record.

### 5.2 Metadata policy

Required fields:
- Display name.
- MIME type when provided.
- Size when provided.
- Duration when extractable.
- Width and height when extractable.
- Added timestamp.
- Last-played timestamp.
- Resume position.
- Source tree URI and relative folder path where applicable.

Rules:
- Missing metadata is valid and must not block import.
- Keep metadata inspection off the main thread.
- Do not repeatedly inspect unchanged media on every recomposition.
- Add an explicit refresh/reinspect path for stale metadata.
- Handle providers that return null, unknown size, slow queries or runtime exceptions.

### 5.3 Persistence and migration

Current records use JSON strings in app-private SharedPreferences. Preserve compatibility with existing installs.

Planned work:
- Add schema/version identification to stored data before expanding the model.
- Validate malformed, missing and older fields during load.
- Avoid silently replacing corrupted data with an empty Library without recovery or a useful diagnostic.
- Measure startup and save time with larger collections.
- Evaluate Room for indexed queries and transactional updates once JSON storage becomes a measurable bottleneck.
- If migrating to Room, provide a one-time, idempotent migration from the current SharedPreferences format.
- Do not remove the old data until the new database has been written, checked and proven readable.
- Persist filter, sort and layout preferences separately from media records.

## 6. Thumbnail and performance plan

- Keep thumbnail decode on IO and concurrency bounded.
- Preserve a memory-bounded cache; never hold decoded full-resolution frames for every item.
- Use a stable cache key based on URI plus a version signal such as modification time/size when available.
- Show a placeholder immediately while a thumbnail loads.
- Show a distinct fallback for unsupported or inaccessible media.
- Cancel work for items that leave the visible window when possible.
- Prevent duplicate in-flight decodes for the same item.
- Release retriever/bitmap resources on success, failure and cancellation.
- Do not decode thumbnails for the entire library at once.
- Profile scroll performance and memory on a low-memory phone and on a large collection.
- Optimize folder-entry generation and filtering to avoid repeatedly scanning the full video list for each folder.

## 7. Accessibility, responsive behaviour and visual polish

- Every icon-only action needs a meaningful TalkBack label.
- Keep touch targets at least 48 dp.
- Maintain logical focus order in cards, menus, dialogs and selection mode.
- Do not rely on color alone to communicate playing, selected, inaccessible or error states.
- Respect system font scaling and display size.
- Support compact phones, landscape, tablets and expanded layouts.
- Use a bottom navigation destination on compact layouts and an appropriate navigation rail on expanded layouts.
- Prevent header, filter chips, sort controls and action rows from pushing the video list into an unusably small area.
- Keep empty/error/loading designs consistent with Material 3 and the app's theme.
- Avoid excessive cards, oversized action buttons and unnecessary decoration.

## 8. Implementation phases and status tracking

The phases below are ordered. Work on a later phase must not hide a regression in an earlier one.

### L0 — Baseline audit and scope [DONE]
- [x] Inventory current Library screens, models, scanner, storage and thumbnail code.
- [x] Separate existing implementation from missing acceptance work.
- [x] Define Library scope and non-negotiable storage/permission rules.
- [x] Create this dedicated plan.

### L1 — Screen hierarchy and navigation [WIP]
- [x] Library destination exists with header, import actions, search, filters and sort/layout controls.
- [x] Library is split into Local Files and Online collection tabs; Online is reserved for items added from the future Network destination.
- [x] Preserve Library tabs and destination screen state when switching primary destinations; verify on device.
- [x] List, Grid and folder-index views exist.
- [x] Reflow Library header and import actions for compact phone widths.
- [x] Navigate root and nested folders with parent breadcrumbs.
- [x] Save Library destination state and list/grid scroll state across primary-navigation changes.
- [ ] Verify no controls are crowded, clipped or hidden by system/navigation insets.

### L2 — Individual import and permissions [WIP]
- [x] In-app Local Files permission explanation before the Android system prompt.
- [x] Video-only runtime permission declarations for Android 7–12L, Android 13, and Android 14+ selected-video access.
- [x] Full, selected-video and denied access states are rechecked when the app resumes.
- [x] MediaStore video scan populates the device Library and virtual device-folder hierarchy.
- [x] SAF video/folder import remains available without runtime media permission.
- [x] Multi-document video picker.
- [x] Best-effort persistable read permission.
- [x] Metadata inspection off the main thread.
- [x] Report partial metadata-inspection failures after batch import.
- [ ] Test zero/single/multiple selection and provider-specific failures.
- [ ] Harden duplicate import and permission cleanup.
- [ ] Show actionable partial-import results.

### L3 — Folder source and scanner reliability [WIP]
- [x] SAF tree picker and recursive scanner.
- [x] Folder source identity uses tree URI.
- [x] Bounded traversal, progress and cancellation.
- [x] Incomplete scans preserve previous records.
- [ ] Test revoked grants, changed tree URI, inaccessible folders, cancellation and truncation.
- [x] Aggregate nested folder counts and test immediate-child paths and breadcrumbs.
- [ ] Audit permission release when items/sources are removed.

### L4 — Catalog and metadata [WIP]
- [x] Local video model contains the core metadata and playback fields.
- [x] Metadata inspector handles optional values.
- [x] Details show source type, folder, added date, favorite status, last-played and resume position.
- [ ] Add stale/unavailable states and a safe reinspection action.
- [ ] Verify malformed provider results and metadata failures.
- [ ] Confirm stable ordering for unknown/equal metadata values.

### L5 — Search, filters and sorting [WIP]
- [x] Search by display name, folder path and MIME/format.
- [WIP] All, Recent, Continue Watching, Favorites and Folders filter logic remains implemented; the visible chip row is temporarily removed pending phone APK review and the user's next layout direction.
- [x] Name, last-played, size, duration and added-date sorting.
- [x] Deterministic tie-break rules for equal sort values.
- [ ] Verify exact semantics for Recent and Continue Watching on device.
- [ ] Verify search/filter/folder combinations and no-result states.

### L6 — List, Grid and details [WIP]
- [x] List and adaptive Grid.
- [x] Thumbnail cards and metadata line.
- [x] Media details dialog includes source, added date and favorite status.
- [x] Distinguish thumbnail loading from unavailable-media fallback; show duration and favorite overlays.
- [x] Highlight playing/selected cards and unify List/Grid card surfaces, spacing and action styling.
- [x] Provide separate empty, no-result, empty-folder and Online collection states with useful next actions.
- [x] Add a clearly labelled Online card design preview in Library > Online with Main, Queue and Download actions; actual online items and download execution remain deferred until Network is implemented.
- [x] Apply a consistent Light/Dark color system and rounded Material 3 shape scale.
- [x] Combine Add video and Add folder under one Material-style Add media header icon and one popup; keep selection as a header action and remove the count badge.
- [WIP] Replace the header refresh action with Material 3 pull-to-refresh in Local Files List/Grid and empty results.
- [WIP] Add an icon-only Back to top FAB after scrolling in Local Files List/Grid.
- [WIP] Use icon-only Sort, Grid and List controls in one row in Local Files.
- [WIP] Make Local Files List Main and Queue buttons use equal widths.
- [TODO] After Local Files phone layout approval, copy its List/Grid layout to Online and add Download only to Online.
- [x] Keep the permission panel focused on access status and permission management; refresh is a dedicated header action.
- [x] Open the Local Files search prompt from a header icon in a focused popup.
- [x] Keep Main and Queue visible on video cards; move favorite, share, details and remove into a three-dot overflow menu.
- [x] Add TalkBack descriptions/state to details, selection, favorite, share, remove, search, sort and layout actions.
- [x] Persist user display preferences.
- [ ] Verify compact-screen card density and tablet columns on physical devices.

### L7 — Selection and Library actions [WIP]
- [x] Multi-select visible videos.
- [x] Bulk Queue and bulk removal with confirmation.
- [x] Individual removal with confirmation.
- [x] Original phone files are retained.
- [x] Favorite state is persisted and kept in sync with Queue entries.
- [x] Share one or multiple Local Files videos through Android Sharesheet with read-only URI grants.
- [x] Restore action is available for device videos hidden from Local Files.
- [ ] Test selection after search/filter/folder changes and after data refresh.
- [ ] Improve action feedback and failure handling.
- [ ] Verify Queue remains consistent after every Library removal path.

### L8 — Persistence and migration [WIP]
- [x] Persist Library tab, search, filter, sort, layout and active-folder preferences.
- [x] Keep the current SharedPreferences JSON format compatible with existing installs.
- [x] Keep a previous valid JSON backup for the Local Files catalog, Queue and folder sources; restore it when the active value is malformed.
- [ ] Add explicit stored-data schema version and field-by-field validation.
- [ ] Add automated tests for backup recovery and malformed records.
- [ ] Benchmark current SharedPreferences JSON with large libraries.
- [ ] Decide whether and when Room is justified.
- [ ] If migrating, implement and test idempotent migration without data loss.
- [ ] Persist Library presentation preferences.

### L9 — Thumbnail and large-library performance [WIP]
- [x] Bounded thumbnail decode and 16 MB LRU cache.
- [x] Aggregate folder counts in one pass per source instead of rescanning the full catalog for every folder.
- [ ] Add reliable in-flight request deduplication and cancellation.
- [ ] Add cache invalidation for changed or replaced media.
- [ ] Profile 500, 1,000 and 2,000-item libraries.
- [ ] Optimize folder aggregation and filtering if profiling identifies repeated full scans.
- [ ] Confirm memory remains bounded during rapid scrolling and navigation.

### L10 — Accessibility and responsive layout [WIP]
- [x] Add item-specific TalkBack descriptions and selected/favorite state for Library item actions.
- [x] Add semantic descriptions for search clearing, sort selection and List/Grid switching.
- [ ] Audit every interactive control with TalkBack.
- [ ] Verify 48 dp targets, focus order and font scaling.
- [ ] Test portrait, landscape, compact width and tablet width.
- [ ] Verify dialogs, menus and progress states remain usable with system navigation.

### L11 — Automated tests and device acceptance [WIP]
- [x] Existing unit tests cover local-video filtering and version metadata.
- [x] Add unit tests for Favorites, metadata search, deterministic sorting, folder hierarchy, child labels and folder-count aggregation.
- [ ] Add tests for persistence backup recovery, scanner failures and permission lifecycle.
- [ ] Add persistence serialization, corrupted-data and migration tests.
- [ ] Add scanner tests for duplicate URIs, depth/count limits, partial failures and cancellation.
- [ ] Add UI tests for import entry points, filters, sorting, List/Grid, folders, selection and confirmations.
- [ ] Test permission denial, revoked access and a provider that returns incomplete metadata.
- [ ] Run build, unit tests and lint after every meaningful change.
- [ ] Perform real-device acceptance on Android API 24+ where available, including a low-memory phone.
- [ ] Record test evidence before changing a phase to [DONE].

### L12 — Library completion gate [TODO]
- [ ] Every visible Library action works and has an accessible label.
- [ ] Import, folder scan, rescan, permission recovery and removal preserve original files and existing records correctly.
- [ ] No incomplete scan can purge a source's previous data.
- [ ] Search, filters, sort, folder navigation and List/Grid behave consistently.
- [ ] Thumbnail failure never blocks browsing or crashes the app.
- [ ] Library state survives app restart and playback round trips.
- [ ] Queue stays synchronized with Library actions.
- [ ] Large-library and low-memory tests pass without unbounded work or memory growth.
- [ ] Build, unit tests, lint and device acceptance pass.
- [ ] No known critical or high-severity Library defects remain.

## 9. Required regression commands

Run from the repository root:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

Run focused tests for the changed component first, followed by the full commands above. A green build alone does not replace real-device tests for SAF, document providers, permissions, codecs and thumbnail behaviour.

## 10. Definition of done

Library is complete only when:
1. All L0–L12 acceptance items are either passed or explicitly moved out of scope with a documented reason.
2. The master roadmap and this document show matching status.
3. Automated checks and device acceptance evidence are recorded.
4. No original media file is deleted by a Library-only removal action; permanent deletion is available only through its separate explicit action and platform authorization.
5. No unresolved critical/high-severity Library bug, crash, data-loss path or permission leak is known.

Until then, Library remains [WIP].
