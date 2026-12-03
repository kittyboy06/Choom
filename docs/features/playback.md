# Feature: Playback and Media3 Service

## Behavior

Play, pause, seek, previous/next, skip interval where enabled, playback speed where supported, shuffle, repeat off/all/one, and queue navigation. Define previous-track behavior near the beginning of a track consistently. Restore the last session according to user preference.

## Engine and service

Use Media3 ExoPlayer behind a MediaSessionService. The UI connects via MediaController and observes MediaSession/player state. Service owns player, audio attributes, focus handling, noisy-output handling, and queue transitions. Use a foreground media playback notification as required by Android lifecycle rules.

## Resilience

Handle decoder/format errors, missing files, URI permission loss, source removal, audio focus loss/ducking, Bluetooth route changes, headset unplug, process death, and service reconnection. Retry only bounded transient failures; expose skip/retry and error context. Persist queue and position without writing on every playback tick.

## Queue policy

Starting playback from a list creates a contextual queue. Adding to queue does not replace it. Queue persistence, reorder, and shuffle semantics are specified in [queues and playlists](queues-and-playlists.md).

## Acceptance criteria

- Audio continues with screen off and while the app is backgrounded under normal system policy.
- UI, notification, lock screen, and headset controls reflect one authoritative session state.
- Focus loss and noisy route changes follow the configured policy and never leave stale playing UI.
- Unsupported or inaccessible media produces an actionable error and does not crash the session.
