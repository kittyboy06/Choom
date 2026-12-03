# Architecture and Technology Stack

## Proposed stack

- Kotlin and native Android application.
- Jetpack Compose, Material 3, Navigation Compose, lifecycle-aware state collection.
- AndroidX Media3 ExoPlayer with MediaSessionService for background playback and system media integration.
- Room for normalized library, playlists, queues, history, and preferences that benefit from relational queries.
- DataStore for small settings and user preferences.
- Coroutines and Flow for asynchronous work and observable state.
- Storage Access Framework (SAF) for user-granted document trees; MediaStore for indexed shared audio where permitted.

Versions, min/target SDK, DI framework, and module boundaries remain decisions recorded in [open decisions](open-decisions.md).

## Suggested boundaries

```text
Compose UI -> ViewModels/use cases -> repositories -> Room/DataStore/platform adapters
                                              |-> MediaStore / SAF
MediaController -> MediaSessionService -> ExoPlayer -> Android audio output
```

UI observes immutable state and issues intents. The service owns player lifecycle and session commands. Repositories reconcile indexed metadata and user edits. Long-running scans and backup jobs report progress and cancellation.

## Suggested package/module areas

Start with a single app module if the repository remains small, with packages for `core`, `data`, `domain`, `playback`, `library`, `lyrics`, `metadata`, `audio`, `backup`, and `ui`. Split Gradle modules when build ownership or dependency isolation justifies the cost.

## State and error handling

Represent loading, empty, available, partially available, and failed states explicitly. Use stable IDs for app entities; treat content URIs as access handles, not universal durable paths. Persist queue snapshots and playback position at meaningful transitions and periodically without excessive writes.

## Background work

Playback belongs in a media playback service, not a generic worker. Scanning and backup use cancellable bounded work and resumable/progress reporting where practical. UI lifecycle does not own ongoing audio.

## Observability

Provide privacy-preserving structured diagnostics for playback failures, scan results, and metadata transaction outcomes. Diagnostics remain local by default and exclude audio contents and lyric text.
