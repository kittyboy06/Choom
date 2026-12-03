# Information Architecture and UX Flows

## Navigation

Proposed primary destinations: Home/Recently played, Songs, Albums, Artists, Playlists, Folders, Search, and Settings. A persistent mini-player opens Now Playing. Library destinations expose sort, filter, selection, and contextual actions appropriate to the item.

## First launch and permission

1. Explain that access is used to find and play audio on the device.
2. Request only the Android media permissions appropriate to OS version and feature.
3. Offer a system document picker for user-selected folders or removable storage when broad media access is unavailable or declined.
4. Show scan progress, discovered tracks, skipped files, and a useful empty state.
5. Continue to a usable library if access is partial or denied.

## Play a track

From any track list, tapping a row starts that track and establishes a queue from the current context. Now Playing exposes play/pause, previous/next, seek, repeat, shuffle, queue, lyrics, and item actions. Queue behavior is specified separately.

## Search and commands

Search returns matching library entities and supports explicit action phrases. Text and voice inputs use the same intent model; ambiguous destructive or queue-replacing commands require a preview/confirmation. See [search and commands](../features/search-and-commands.md).

## Edit metadata

Open track details, edit selected fields, review the target file and proposed changes, save, verify the result, then refresh the library record. Errors preserve the prior file where recovery is possible and report fields that could not be written.

## Removable storage

On device attach or access restoration, show the source as available/unavailable and allow scanning. Never treat an inaccessible mount as deletion. If the currently playing item disappears, continue gracefully until the decoder can no longer read it, then offer skip/retry.

## Accessibility and responsive behavior

All actions have labels and touch targets, playback state is not conveyed by color alone, text respects font scaling, and layouts adapt to compact and expanded windows. Provide confirmation and undo for destructive library actions.
