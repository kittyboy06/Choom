# Feature: Embedded Metadata Editing

## Scope

Edit common tags: title, artist, album artist, album, track/disc number, year/date, genre, composer, comment, and embedded lyrics/artwork where the format and library support safe writes. Keep unsupported fields visible as read-only or explain why unavailable.

## Safety transaction

1. Confirm the selected track, target URI/source, and fields to change.
2. Read current tags and file attributes; validate values and write capability.
3. Create a recoverable temporary/backup copy or equivalent transaction strategy appropriate to provider capabilities; never truncate the only copy before a successful replacement is prepared.
4. Write to a temporary document when supported, flush, and verify by reopening and comparing requested fields.
5. Replace the original only when the provider supports a safe replacement strategy; otherwise use a clearly disclosed export/new-file flow.
6. Refresh MediaStore/app metadata and preserve a recoverable prior version until success is confirmed.
7. Report success per field and provide recovery instructions on failure.

## Constraints

SAF providers vary in seek, rename, delete, and atomic-replace support. A universal atomic in-place write cannot be promised. Never report success before read-back verification. Preserve audio payload where possible and compare size/duration or checksum strategy as appropriate. Avoid silently changing file extension or encoding.

## Acceptance criteria

- Cancel leaves the source untouched.
- A failed write retains either the original or a recoverable backup.
- Verification detects missing/altered requested tags and reports partial results.
- The library reflects successful changes without requiring app restart.
