# Data Model

This is a proposed logical model; exact Room schema and migrations are implementation decisions.

## Entities

- **Track**: stable app ID, source ID, URI, display name, title, album/artist/album artist, track/disc number, duration, MIME/codec when known, size, modified time, artwork reference, availability, and last indexed time.
- **Source**: ID, source type (MediaStore, SAF tree, removable volume), user-visible label, URI/grant reference, enabled state, last scan, and availability.
- **Album / Artist**: normalized identity and display metadata, with relationship tables for many-to-many artist credits.
- **Playlist**: ID, name, created/updated timestamps, ordered track membership, and optional description/artwork.
- **QueueSnapshot**: ordered track references, current index, position, shuffle order/state, repeat mode, and update time.
- **PlayEvent**: track ID, start/end timestamps, listened duration, completion classification, and source context.
- **Lyrics**: track ID, format (plain, timed LRC, embedded), language if known, content or source reference, and content hash.
- **AudioProfile**: user-defined output/effect configuration; persist only controls supported by the chosen implementation.
- **AppPreferences**: small settings in DataStore where relational querying is unnecessary.

## Identity and consistency

URI can change or become inaccessible. Keep an app-generated identity and source identity; reconcile using URI plus available metadata and file attributes, avoiding title-only merges. Preserve user-edited values separately or mark provenance so a rescan does not overwrite intentional edits without policy.

## Relationships and deletion

Removing a file from a scan marks it missing/unavailable first. Do not erase playlist membership or history immediately. A deliberate purge policy may remove stale records after user confirmation. Referential cleanup is transactional.

## Migrations and backup

Use explicit, tested schema migrations. Backup format is versioned and portable, contains app-owned data/settings and optional playlists/history, and references media rather than copying audio by default. See [backup and restore](../features/backup-restore.md).
