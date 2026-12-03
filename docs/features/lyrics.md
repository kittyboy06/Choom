# Feature: Lyrics

## Sources and formats

- Embedded lyrics in supported tags, both synchronized and unsynchronized.
- Sidecar `.lrc` files, including standard timestamped lines and plain-text fallback.
- App-managed lyrics entered or imported by the user.

No online lyrics service is assumed. Preserve source and format provenance.

## Display

Show timed lines synchronized to playback position, highlight current line, allow line tap to seek when timestamped, and provide scrolling plain-text view otherwise. Handle multiple timestamps on a line, offset metadata where supported, malformed lines, missing timestamps, and encoding issues. Follow user font scaling and contrast settings.

## Editing

Allow user edits to app-managed lyrics. Writing lyrics into audio tags is part of the explicit metadata editor transaction, not an implicit side effect of lyric edits.

## Acceptance criteria

- Unsynchronized lyrics remain readable and do not pretend to be timed.
- Timed lyrics update from player position without excessive UI work.
- Missing/malformed lyrics show a useful empty or parse-warning state without affecting playback.
