# Phase 0 Foundation Design

**Status:** Approved  
**Date:** 2026-12-03

## 1. Understanding Summary

- **What is being built**: The Phase 0 foundation for **CHOOM**, a local-first native Android music player (`Kotlin`, `Jetpack Compose`, `Material 3`, `Media3`, `Room`, `DataStore`, `Hilt`).
- **Why it exists**: To give listeners a dependable, offline-capable home for local music files with reliable background playback, library management, lyrics, and user-controlled metadata.
- **Who it is for**: Android listeners with local, SD card, or USB music libraries (1,000–25,000+ tracks) who want immediate playback plus power-user organization.
- **Phase Boundaries**:
  - **Phase 0**: Project foundation, architecture, dependencies, DI, database foundation, permissions, and test infrastructure.
  - **Phase 1**: Music discovery, MediaStore/SAF integration, scanning, and metadata extraction.
  - **Phase 2**: Playback engine, background service, and media session.
  - **Later phases**: Queues, playlists, lyrics, metadata editing, audio effects, commands, widgets, and backup.
- **Explicit non-goals**: Streaming catalogs, mandatory accounts, cloud uploads, social features, DRM circumvention, and automatic/silent modification of audio files.

## 2. Assumptions & Non-Functional Requirements

- **Scale & Performance**: Optimized for **1,000–25,000+ local tracks** using Room paging, incremental/diff scans, bounded coroutine concurrency, and fast cold-start playback restore.
- **Reliability & Availability**: 100% offline-first; playback in Phase 2 will be service-owned (`MediaSessionService` + foreground notification); scans and writes report partial failures without silent data loss.
- **Security & Privacy**: Zero network or telemetry required for core use; narrowest OS-mapped runtime storage permissions (`READ_MEDIA_AUDIO` on API 33+, `READ_EXTERNAL_STORAGE` on API 26–32) + persisted SAF URI grants; no `MANAGE_EXTERNAL_STORAGE`; local diagnostics exclude audio content and lyric text.
- **Maintenance & Ownership**: Single `:app` Gradle module with Kotlin DSL (`build.gradle.kts`), version catalog (`libs.versions.toml`), explicit Room migrations, and unit/integration test baselines before Phase 1 feature work.

## 3. Decision Log

| Decision | Chosen Option | Alternatives Considered | Rationale |
|---|---|---|---|
| **Android SDK Policy** | `minSdk = 26`, `targetSdk` planned `35/36` (verified at release) | `minSdk 24`, `minSdk 29`, hardcoded `targetSdk` | Covers ~95%+ devices with clean notification channels while keeping release `targetSdk` compliant with Play/Android policy at release time. |
| **Module Structure** | Single `:app` module with feature-oriented packages (`core`, `domain`, `library`, `playback`, `ui`) | Multi-module day-one; strict layer-first packages | Avoids premature Gradle overhead while preserving clean seams for future modularization. |
| **Dependency Injection** | Hilt | Koin, Manual DI | Compile-time safety and first-class `ViewModel` + `MediaSessionService` support. |
| **Track Identity** | Immutable app-generated `TrackId` + separate `track_locations` table | URI as primary key; single `tracks` table with mutable URI | Prevents losing playlists, favorites, and history when files relocate or overlap across MediaStore and SAF. |
| **Storage Scope** | Dual-source `MediaStore` + `SAF` + explicit `TrackReconciler`; no `MANAGE_EXTERNAL_STORAGE` | `MediaStore`-only; `MANAGE_EXTERNAL_STORAGE` | Respects scoped storage privacy while supporting user folders and eligible SD/USB document providers without overpromising universal USB support. |
| **Format Baseline** | Core Media3 (`MP3`, `FLAC`, `M4A/AAC`, `OGG/Opus`, `WAV`) | FFmpeg lossless expansion in MVP; MP3-only | Covers standard local libraries without native FFmpeg build complexity in Phase 0/1. |

## 4. Final Phase 0 Design

### 4.1 Build, SDK & Package Boundaries

- Single `:app` Gradle module using Kotlin DSL (`build.gradle.kts`) and centralized version catalog (`gradle/libs.versions.toml`).
- `minSdk = 26`; `targetSdk` and `compileSdk` configured in `libs.versions.toml` targeting `35/36` for development, verified against release requirements before shipping.
- Core dependencies wired in Phase 0: Kotlin Coroutines/Flow, Jetpack Compose + Material 3, Navigation Compose, Hilt (`@HiltAndroidApp`, `@AndroidEntryPoint`, `@HiltViewModel`), Room (KSP + `exportSchema = true`), DataStore Preferences, and JUnit/Turbine/Room-testing.

Package layout under `com.choom.app`:
- `core/` — `di/` (dispatcher qualifiers `@IoDispatcher`/`@DefaultDispatcher`, Room/DataStore modules), `database/` (Room DB, TypeConverters, migrations), `datastore/` (`AppPreferences`), `permissions/` (`StoragePermissionHelper`), `model/` (`UiState`, `TrackId`).
- `domain/` — Pure Kotlin contracts: `StorageSource`, `TrackReconciler`, and `TrackIdentity` signal definitions.
- `library/` — Reserved for Phase 1 MediaStore/SAF readers, scanner, and reconciliation.
- `playback/` — Reserved for Phase 2 Media3 `MediaSessionService` and controller.
- `ui/` — Compose theme (dark-first + system light/dark + accessible contrast), top-level `NavHost` shell, placeholder routes (Library, Now Playing, Settings/Sources), and onboarding/permission gate.

### 4.2 Core Data Model & Storage Seams

- **`TrackId`**: App-generated immutable UUID string stored in `tracks.id`. URIs are storage references, never primary keys or foreign keys for playlists, favorites, or history.
- **Room v1 Schema**:
  - `tracks`: `id` (PK), `title`, `artist`, `album`, `album_artist`, `track_number`, `disc_number`, `duration_ms`, `mime_type`, `file_size_bytes`, `last_modified_ms`, `content_fingerprint` (nullable), `availability` (`AVAILABLE`, `MISSING`), `created_at`, `updated_at`.
  - `sources`: `id` (PK), `type` (`MEDIA_STORE`, `SAF_TREE`), `label`, `tree_uri` (nullable), `volume_id` (nullable), `is_enabled`, `availability` (`AVAILABLE`, `DETACHED`, `REVOKED`), `last_scan_ms`.
  - `track_locations`: `id` (PK), `track_id` (FK -> `tracks.id`), `source_id` (FK -> `sources.id`), `content_uri`, `relative_path` (nullable), `is_primary`, `last_seen_ms`.
- **`AppPreferences` (DataStore)**: Non-relational preferences (`theme_mode`, `onboarding_seen`, `restore_queue_on_launch`).
- **Phase 1 Domain Seams (Contracts Only in Phase 0)**:
  - `StorageSource`: Emits `DiscoveredAudioItem` records with capability/error status.
  - `TrackReconciler`: Matches discovered items against existing `tracks`/`track_locations` by (1) `source_id + content_uri`, (2) `file_size + duration_ms + relative_path/display_name + core tags` for relocated files, or (3) new `TrackId` creation. Unmatched tracks transition to `MISSING` without deleting user relations.

### 4.3 Permissions, Error Handling & Edge Cases

- **OS-Versioned Permission Mapping (`StoragePermissionHelper`)**:
  - API 26–32: `READ_EXTERNAL_STORAGE`.
  - API 33+: `READ_MEDIA_AUDIO` only.
  - `POST_NOTIFICATIONS` (API 33+): Deferred to Phase 2 when foreground playback is introduced.
  - SAF folder/SD/USB access uses `Intent.ACTION_OPEN_DOCUMENT_TREE` + `takePersistableUriPermission`.
- **Partial Availability**: `SourceAvailability` (`AVAILABLE`, `PERMISSION_REQUIRED`, `REVOKED`, `DETACHED`) ensures one unavailable source never blocks others.
- **SAF Revocation / Detach**: Validate `contentResolver.persistedUriPermissions` before scanning/reading; on failure, mark source `REVOKED`/`DETACHED` and prompt user to reconnect without purging tracks.
- **USB Limitations**: Only USB devices exposing an Android `DocumentsProvider` are accessible via SAF; UI copy states this honestly.
- **UI State Model**: Sealed `UiState` (`Loading`, `Empty`, `Content`, `PartialError`, `FatalError`).

### 4.4 Testing Strategy & Phase 0 Exit Gates

- **Unit Tests (`src/test/`)**: `StoragePermissionHelperTest` (API 26–32 vs. 33+), `AppPreferencesTest`, and `TrackIdentityContractTest` (deterministic reconciliation fixtures for Phase 1).
- **Integration & UI Tests (`src/androidTest/`)**: Room `exportSchema = true` with `schemas/1.json` committed and `MigrationTestHelper` configured; Hilt DI graph resolution check; Compose `NavHost` shell smoke test.
- **Exit Gates**: Passing `./gradlew assembleDebug`, `./gradlew testDebugUnitTest`, clean Android Lint on Phase 0 code, and exported Room schema JSON.
