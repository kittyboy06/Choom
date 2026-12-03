# Product Vision and Scope

## Vision

CHOOM gives listeners a dependable, expressive home for music files they own or can access locally. It should make listening immediate while giving power users control over library organization, playback, lyrics, and metadata.

## Principles

1. Local-first: playback and core library features work without an account or network.
2. User control: scanning locations, queue changes, metadata writes, and backup destinations are visible and reversible where possible.
3. Playback reliability: transport controls, audio focus, service lifecycle, and recovery take priority over decorative features.
4. Progressive disclosure: simple play flows remain easy; advanced editing and routing are available when needed.
5. Honest capability: unsupported formats, unavailable storage, and device-dependent effects are explained without claiming success.

## Target users

- Listeners with locally stored music who want a focused Android player.
- Listeners with removable SD/USB libraries.
- Users who want to maintain tags and lyrics in their audio files.
- Users who value queues, playlists, history, and playback controls across Android surfaces.

## MVP scope

- Scan and browse audio reachable through Android media access and user-selected document trees.
- Play supported local audio in a persistent Media3-backed playback service.
- Search, queues, playlists, favorites, lyrics display, basic metadata display/editing, Android media controls, and resilient library persistence.
- Explicit permission handling, offline operation, and core tests.

## Later scope

- Voice command input, expanded audio processing, rich statistics, advanced output profiles, and comprehensive backup/restore.
- Additional form factors or integrations only after phone playback and storage behavior are stable.

## Out of scope unless separately approved

Streaming catalog, social network, mandatory account, cloud upload, DRM circumvention, and automatic modification of audio files without an explicit user action.

## Success measures

- A user can grant access, find local tracks, and start playback without network access.
- Playback survives screen-off and ordinary app backgrounding with coherent system controls.
- Scans and edits report partial failures accurately and do not silently lose user data.
- Backup can be restored with understandable conflict handling.
