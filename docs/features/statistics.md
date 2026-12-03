# Feature: Listening History and Statistics

## Data captured

Record playback start, stop/skip/completion, listened duration, track, and optional source context locally. Define completion threshold as an open product tuning decision; retain raw enough data to revise aggregate calculations without overcounting seeks or retries.

## Views

Recently played, most played tracks/artists/albums, listening time over selectable periods, and per-track play history. Offer clear-history controls. Exclude sessions below a minimum meaningful duration from “play count” while retaining diagnostic events only if needed.

## Privacy and reliability

Statistics stay on device by default and are included in backup only according to user-selected backup contents. Batch event writes and ensure process death does not create duplicate completion events.

## Acceptance criteria

- Skip, seek, repeat, and retry do not inflate counts incorrectly.
- User can clear history and see the effect immediately.
