# Feature: Music Library and Scanning

## Goal

Build a browsable local catalog from sources the user can access, while preserving source provenance and tolerating removable media.

## Sources

1. MediaStore indexed audio on internal/shared storage.
2. User-selected SAF folders, including supported external SD and USB document providers.
3. Optional folder exclusions and inclusion rules.

Storage access is permission- and provider-dependent. USB mass storage may not be exposed as a browseable document provider on every device; explain limitations and offer available sources.

## Scan behavior

- First scan and incremental reconciliation both show progress and can be canceled.
- Filter non-audio files; inspect supported audio metadata without decoding entire files where possible.
- Deduplicate within and across sources using source identity and available file attributes; do not merge solely by title.
- Handle malformed tags, unreadable files, duplicate tracks, provider errors, and revoked access as per-item/source outcomes.
- Preserve user corrections and app-owned records when media temporarily disappears.
- Trigger refresh on explicit request and relevant platform change signals; avoid continuous polling.

## Browsing

Songs, albums, artists, folders, favorites, recently added, and unavailable items (if useful). Sorting and filtering should be deterministic, locale-aware, and stable for equal values. Album art falls back to generated initials/placeholder.

## Acceptance criteria

- Partial permission yields a usable, accurately scoped library.
- A SAF grant survives process restart when platform grants remain valid.
- Detaching a source marks its tracks unavailable without erasing playlists/history.
- A failed item does not abort the remainder of the scan.
