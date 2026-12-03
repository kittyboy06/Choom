# Feature: Queues and Playlists

## Distinction

The **queue** is the current playback session: ordered upcoming items, current item, position, shuffle order, and repeat state. A **playlist** is a named, persistent user collection that can be loaded into or appended to the queue. Editing a playlist does not silently mutate an already-loaded queue.

## Queue actions

Play next, add to end, remove, reorder, clear upcoming, save queue as playlist, and inspect upcoming items. Define what happens when the current item is removed (playback continues until transition, then advance safely).

## Playlist actions

Create, rename, reorder tracks, remove tracks, delete playlist, play, shuffle-play, append, and export through backup. Confirm destructive deletion; playlist membership should survive temporarily unavailable source tracks.

## Shuffle/repeat

Shuffle uses a reproducible permutation for the current queue, avoids immediate repetition when possible, and preserves a coherent current index when toggled. Repeat-one repeats current item; repeat-all wraps; off stops at end unless user has configured continuous behavior.

## Acceptance criteria

- Queue edits do not accidentally modify source playlists.
- Queue restoration recovers item order and current position when referenced sources remain accessible.
- Missing items remain represented and can be skipped or retried.
