# Feature: Search and Commands

## Library search

Search tracks, artists, albums, playlists, and optionally folders. Match normalized text while preserving original display names; tolerate case and common diacritics. Show empty, loading, and no-result states and allow clearing the query.

## Text commands

Proposed examples: “play [track/artist/album]”, “pause”, “resume”, “next”, “play my [playlist]”, “add [track] to queue”, “shuffle this album”. Resolve entities against the local library and present choices for ambiguous matches. Destructive actions such as clearing a queue require confirmation.

## Voice commands

Voice is an optional input method that maps to the same validated intent/action layer as text. Request microphone permission only when invoked. Show listening state, transcript/recognized intent, and a cancel path. Fall back to text if recognition is unavailable or declined. Do not continuously listen.

## Safety and acceptance

Commands cannot bypass ordinary permissions or mutate embedded tags without an explicit metadata-edit flow. A command either executes a resolved action or asks for clarification; it never silently guesses between materially different targets.
