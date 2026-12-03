# Roadmap and Acceptance Criteria

## Phase 0: Foundation

Confirm app identity, supported Android range, dependency versions, storage strategy, and sample media formats. Establish Compose shell, persistence, architecture boundaries, and CI.

**Exit:** reproducible build, navigation shell, documented decisions, migration/test baseline.

## Phase 1: Library and reliable playback

Permission/onboarding, MediaStore and SAF sources, scanning, browsing/search, Media3 service, queue, notification/lock screen, persistence and error states.

**Exit:** offline user can scan accessible music and play continuously with system controls; source loss is handled without corrupting user data.

## Phase 2: Personal organization

Playlists, favorites, lyrics parsing/display, recent history, sorting/filtering, widgets.

**Exit:** queue and playlist semantics are distinct and tested; lyrics and controls remain coherent through background playback.

## Phase 3: Editing and personalization

Verified embedded metadata editing, app-managed lyrics, eligible audio effects/output profiles, richer statistics.

**Exit:** edits are read-back verified with recovery; unsupported device capabilities are clearly reported.

## Phase 4: Backup and polish

Versioned backup/restore, accessibility, large-library/performance work, device compatibility, release readiness.

**Exit:** restore validation and conflict handling pass; privacy, permission, accessibility, and release checks are complete.

## Cross-phase acceptance

- Kotlin/Compose native Android product; no network required for core use.
- Playback remains service-owned and controllable from Android surfaces.
- Internal, removable, and USB access is capability-aware and user-granted.
- Queue, playlist, command, lyric, metadata, effects, statistics, and backup requirements are met as defined in feature documents.
- Every phase has automated tests for critical logic and manual device checks for OS-dependent behavior.
