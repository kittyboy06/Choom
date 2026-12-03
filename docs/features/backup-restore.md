# Feature: Backup and Restore

## Backup contents

Offer user-selectable app data such as playlists, settings, queue snapshot, lyrics created in-app, and history. Audio files are excluded by default; the archive records references and explains that restoring references requires the media to remain accessible.

## Destination and format

Use SAF create-document/folder flows. Proposed format: versioned archive with manifest, checksums, schema version, and bounded entry sizes. Encrypt only if a well-defined key/recovery UX is approved; do not invent an unrecoverable password flow.

## Restore

Inspect and validate archive before applying. Preview contents and conflicts. Restore transactionally where possible, merge or replace according to explicit user choice, remap IDs safely, preserve existing data on failure, and report unresolved media references.

## Acceptance criteria

- Corrupt, unsupported, or oversized archives are rejected before data mutation.
- Interrupted restore leaves existing data usable.
- A backup can be inspected for contents before restore.
- Restored records with unavailable media remain identifiable and relinkable.
