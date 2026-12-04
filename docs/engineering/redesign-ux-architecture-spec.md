# CHOOM UX Redesign, Multi-Queue, Adaptive Color & Auto-Backup Design Spec

**Date:** 2026-12-04  
**Status:** Validated (Brainstorming Complete)

---

## 1. Understanding Summary

- **3-Step Onboarding (`OnboardingScreen.kt`):** `Welcome & Theme` (Neo-Brutalism default) -> `All Permissions` (Storage, Notifications, and Unrestricted Battery on one unified screen with zero `"optional"` labels) -> `Automatic Backup` (schedule selector; `"Restore queue"` toggle removed and always enabled).
- **Automatic Backups:** Scheduled background exports written automatically without prompts to an app-managed folder (`Documents/CHOOM`) via `MediaStore`, retaining manual export/inspect/restore in Settings.
- **Smooth Theme Switching:** Eliminate transition lag/stiffness caused by 44 parallel Compose state animations and per-frame system-bar updates (`SideEffect`), replacing them with a single-driver transition and `LaunchedEffect` system bars.
- **6-Tab Bottom Navigation:**
  1. `Playing` (Currently Playing Song tab — default post-onboarding root)
  2. `Queue` (multi-queue management + drag-and-drop)
  3. `Browse` (Artist & Album with two switchable tabs; multi-artists split on commas)
  4. `Playlists` (includes `All Songs` options, Favorites, and user playlists)
  5. `Search` (instant local search)
  6. `Menu` (3-column grid hub: `Equalizer`, `Sleep timer`, `Scan`, `Settings`, `Folders`, `Help & Info`)
- **Playing Tab Cover-Color Adaptation:** In Neo-Brutalism, accents/highlights and the `Playing` tab background adapt to an adjacent (analogous) hue extracted from the active cover image while keeping black borders and primary text high-contrast. Plus direct **Add to playlist** and live **Volume** control.
- **Explicit Non-Goals:** No cloud sync, accounts, telemetry, text/voice command parser, or `MANAGE_EXTERNAL_STORAGE`.

---

## 2. Non-Functional Requirements & Assumptions

### Non-Functional Requirements
- **Performance:** Theme switches and cover-art color adaptation target 60+ fps (`< 16 ms` UI frames). Bitmap color sampling executes on `Dispatchers.Default` with caching; system bars update once per theme transition.
- **Scale:** Drag-and-drop queue ordering, comma-split artist grouping, and local search remain responsive across libraries of 10,000+ local tracks without blocking the main thread.
- **Privacy & Security:** 100% offline. Automated MediaStore backups write only app-owned JSON archives (`<= 16 MB` safety cap) into `Documents/CHOOM` without requiring `MANAGE_EXTERNAL_STORAGE`.
- **Reliability:** Named queues, active queue snapshot (`restoreQueueOnLaunch` always `true`), sleep timer countdown, and scheduled periodic backups survive process restart via Room v5, DataStore, and `WorkManager`.

### Key Assumptions
1. MediaStore `MediaStore.Files` relative-path writes (`Environment.DIRECTORY_DOCUMENTS + "/CHOOM"`) require zero runtime storage permissions on Android 10+ (API 29+); Android 8.0–9 (API 26–28) gracefully falls back to `context.getExternalFilesDir("backups")` if needed.
2. Switching a queue in the `Queue` dropdown opens it for inspection and reordering without interrupting current playback until the user taps `"Play this queue"` or clicks a track.
3. New auto-created queues pick the next unused uppercase letter (`A`, `B`, `C`, ..., `Z`, `Queue 27`) unless customized by the user.
4. Comma splitting trims whitespace around `,` and drops empty segments, falling back to `"Unknown Artist"` when blank, without altering underlying embedded audio file tags.
5. Volume control on `NowPlayingScreen` reads/writes `AudioManager.STREAM_MUSIC` and stays synchronized with hardware volume buttons.
6. Multi-agent review escalation note: the design stays cleanly within existing offline MVVM + Room + Hilt + Media3 boundaries (`Option 1: Lean Clean-Native`).

### Key Risks & Mitigations
- **6-tab crowding on narrow screens:** Keep labels single-word (`Playing`, `Queue`, `Browse`, `Playlists`, `Search`, `Menu`), compact font/padding, and single-line clipping (`maxLines = 1`).
- **Low-contrast adaptive cover colors:** Shift extracted hue to analogous `+35°` and clamp saturation/value with deterministic luminance contrast checks against `#121212` and `#FFFFFF`.
- **Room v4 -> v5 migration safety:** Migrate existing `queue_snapshot` row seamlessly into `named_queues` as active Queue `"A"`, verified by `ChoomDatabaseMigrationTest`.

---

## 3. Decision Log

| # | Decision | Alternatives Considered | Rationale |
|---|----------|-------------------------|-----------|
| 1 | 3-step onboarding: Welcome -> Combined Permissions -> Auto Backup | Separate permission steps; 2-step flow | Groups all 3 permissions (`Storage`, `Notifications`, `Battery`) onto one screen per user request while keeping theme selection and backup setup uncrowded. |
| 2 | `WorkManager` + `MediaStore` (`Documents/CHOOM`) for auto-backups | Foreground-only timer; SAF folder prompt on onboarding | Survives app closure and works zero-prompt on API 29+. |
| 3 | Single-driver float `lerp` + `LaunchedEffect` system bars + snapped shapes/elevation | 44 parallel `animateColorAsState`s; instant `Crossfade` | Eliminates 60Hz `SideEffect` churn and concurrent coroutine overhead while keeping smooth visual transitions. |
| 4 | Pure-Kotlin `32x32` HSV analogous-hue (`+35°`) extractor with contrast clamping | `androidx.palette`; unscoped full-theme tinting | Avoids extra dependency overhead and ensures Neo-Brutalism text/borders remain crisp on `Playing`. |
| 5 | `Playing` as post-onboarding root; `All Songs` inside `Playlists`; `Scan`/`Folders` in 3-column `Menu` | Keeping `Home` tab; squeezing 8+ tabs into bottom nav | Preserves access to every workflow inside exact 6-tab bottom bar constraint. |
| 6 | Non-destructive comma-split artist grouping in UI/repository aggregation | Rewriting ID3/Vorbis tags or ignoring multi-artists | Organizes multi-artist tracks cleanly under each artist without mutating user files. |
| 7 | Room v5 `NamedQueueEntity` + native Compose drag handle reordering | DataStore JSON string; third-party `reorderable` library | SQLite persistence scales better across large queues and removes external gesture library risk. |
| 8 | Live `AudioManager.STREAM_MUSIC` slider in `Playing` | Internal ExoPlayer gain only | Keeps in-app volume bar aligned with device media volume and hardware keys. |

---

## 4. Final Architecture & Design

### 4.1 Onboarding, Always-On Queue Restore & Automatic Backups
- **Onboarding (`OnboardingScreen.kt`):**
  - Step 1 (`WELCOME`): CHOOM mark, offline intro, Neo-Brutalism default theme cards.
  - Step 2 (`PERMISSIONS`): Three unified permission cards (**MediaStore Audio** + direct SAF folder button, **Notifications**, **Unrestricted Battery Access**) with status badges (`Required` / `Granted` / `Unrestricted`) and no `"optional"` labels.
  - Step 3 (`BACKUP`): Automatic backup schedule selector (`Daily`, `Weekly`, `Monthly`, `Manual`) explaining automated exports to `Documents/CHOOM`. No restore-queue toggle.
- **Preferences (`AppPreferences.kt`):** `restoreQueueOnLaunch` permanently `true` (removed from Onboarding and Settings playback controls).
- **Backup Automation (`ChoomBackupWorker.kt`, `ChoomBackupManager.kt`):**
  - Selecting a `BackupFrequency` (or completing onboarding / export settings) schedules a unique periodic `WorkManager` job (`MANUAL` cancels periodic work).
  - `exportAutomaticBackup()` builds the JSON archive from `BackupSelection` and writes `choom-auto-backup-<timestamp>.json` into `Documents/CHOOM` (`MediaStore.Files` on API 29+, app external files fallback on API 26–28), pruning beyond the 10 newest CHOOM auto-archives.

### 4.2 Smooth Theme Transitions & Neo-Brutalism Cover Color
- **Optimization (`ChoomTheme.kt`, `ThemeTransition.kt`, `MainActivity.kt`):**
  - Move `enableEdgeToEdge(...)` into `LaunchedEffect(themeId, tokens.isDark)`.
  - Memoize `Typography` and `Shapes` per `themeId`.
  - Animate color tokens via a single `animateFloatAsState` / `Animatable` driver (`220ms`) and `lerp`, bypassing `44` separate animation coroutines.
- **Adaptive Neo-Brutalism Color (`CoverColorExtractor.kt`):**
  - On track change, decode/reuse `32x32` bitmap from `AlbumArtCache` on `Dispatchers.Default`, extract dominant chromatic color (ignoring grayscale extremes), compute adjacent hue `(H + 35f) % 360f`, and derive:
    - Vivid accent (`actionPrimary`, highlights/chips) with contrast-checked ink (`onActionPrimary`).
    - Soft high-luminance `Playing` tab tint (`S ~ 0.16`, `V ~ 0.96`).
  - Pass an effective `playingBackgroundColor` / accent override down only to Neo-Brutalism active highlights & `NowPlayingScreen` while maintaining `#121212` borders and ink.

### 4.3 Bottom Navigation (6 Tabs), Artist Splitting & 3-Column Menu
- **Tabs (`ChoomNavHost.kt`, `ChoomRoute.kt`):**
  1. `NOW_PLAYING` (`"Playing"`) — hides bottom mini-player when active.
  2. `QUEUE` (`"Queue"`)
  3. `BROWSE` (`"Browse"`) — segmented `Albums` / `Artists` sub-tab switches with drilldown into `AlbumDetailView` and `ArtistDetailView`.
  4. `PLAYLISTS` (`"Playlists"`) — contains `"All Songs"` card/section (with sort, favorites filter, shuffle all, track list), `"Favorites"` smart list, and user playlists + creation/editing.
  5. `SEARCH` (`"Search"`)
  6. `MORE` (`"Menu"`) — 3-column grid (`GridCells.Fixed(3)`) with `Equalizer`, `Sleep timer`, `Scan` (triggers permission-guarded library scan + shows progress), `Settings`, `Folders` (source folders & SAF add/exclude), and `Help & Info`.
- **Comma-Split Artists (`ChoomUiViewModel.kt`):** Split `track.artist` on `,`, trim segments, deduplicate case-insensitively per track, and group albums/track counts per individual artist token.
- **Sleep Timer & Help Screen (`SleepTimerSheet`, `HelpInfoScreen.kt`):** Interactive countdown (`15m`, `30m`, `45m`, `60m`, `End of track`, `Cancel`) driven by a coroutine timer pausing playback when remaining reaches zero; Help & Info renders offline privacy guarantees, version info, and quick usage reference.

### 4.4 Playing Tab, Multi-Queue Schema (v5) & Drag-and-Drop
- **Playing Tab (`NowPlayingScreen.kt`):**
  - Cover art, favorite button, **Add to playlist** button (`AddToPlaylistDialog`), metadata/info button, lyrics button, seeker + timestamps, speed badge, shuffle, previous/play-pause/next, repeat, equalizer shortcut, and **Media Volume slider** synced with `AudioManager.STREAM_MUSIC`.
  - Graceful empty state with `"Open All Songs"` / `"Shuffle Library"` CTA when queue is empty.
- **Room v5 Multi-Queue (`ChoomDatabase.kt`, `QueueEntity.kt`, `QueueDao.kt`):**
  - Table `named_queues`: `id`, `name`, `track_ids_serialized`, `current_index`, `is_active`, `updated_at`.
  - `MIGRATION_4_5` creates `named_queues` and migrates `queue_snapshot("active")` into active Queue `"A"` (keeping `queue_snapshot` intact for existing position/shuffle/repeat persistence or synced cleanly).
- **Queue Tab (`QueueScreen.kt`):**
  - Dropdown menu displaying all named queues (`"A"`, `"B"`, ...) + `"New queue"` + `"Rename queue"` + `"Delete queue"` (when `> 1` queue).
  - Header summary shows total tracks (`X tracks`) and total duration (`Y min`), plus `"Play this queue"` when viewing an inactive queue, `"Save"` (as playlist), and `"Clear"`.
  - Each row provides a drag handle with Compose vertical drag gestures updating visual offset and swapping items smoothly, plus quick remove button.
