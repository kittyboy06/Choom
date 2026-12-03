# Testing Strategy and Quality Gates

## Unit tests

Cover command parsing/resolution, queue transitions and shuffle invariants, LRC parsing/timing, metadata validation, scan reconciliation/deduplication, statistics aggregation, and backup manifest validation.

## Integration tests

Room relations/migrations, repository reconciliation, MediaSession controller/service interaction, SAF permission persistence and revocation, metadata write/read-back using representative formats/providers, and backup/restore conflict handling.

## UI tests

First-run permission and empty states, browsing/search, queue editing, Now Playing, lyrics, metadata confirmation/error flow, and accessibility semantics/font scaling.

## Device matrix

Test multiple Android versions around permission/foreground-service changes; at least one emulator and physical devices. Include internal storage, SD, USB where available, Bluetooth/headset route changes, screen-off playback, low storage, process death, and large libraries.

## Release gate

No crashes in core flows, playback state consistency, migration coverage, accessibility review, permission review, and no unverified metadata success. Keep test media synthetic or licensed and avoid committing personal audio.
