# CHOOM Documentation

CHOOM is a local-first native Android music player. This directory contains its product and engineering specifications. The documents are planning artifacts; implementation details such as exact dependency versions and Android API targets must be confirmed during project setup.

## Product

- [Product vision and scope](product/vision-and-scope.md)
- [Information architecture and UX flows](product/ux-flows.md)

## Shared technical foundations

- [Architecture and technology stack](engineering/architecture.md)
- [Data model](engineering/data-model.md)
- [Privacy, permissions, and offline behavior](engineering/privacy-permissions.md)
- [Testing strategy and quality gates](engineering/testing.md)
- [Platform limitations and risk register](engineering/risks.md)
- [Phased roadmap and acceptance criteria](engineering/roadmap.md)
- [Open technical decisions](engineering/open-decisions.md)
- [Phase 0 foundation design](engineering/phase-0-foundation-design.md)

## Feature specifications

- [Music library and scanning](features/library-and-scanning.md)
- [Playback and Media3 service](features/playback.md)
- [Queues and playlists](features/queues-and-playlists.md)
- [Search and commands](features/search-and-commands.md)
- [Lyrics](features/lyrics.md)
- [Embedded metadata editing](features/metadata-editing.md)
- [Audio effects and output profiles](features/audio-effects.md)
- [Notifications, widgets, lock screen, and headset controls](features/android-integrations.md)
- [Listening history and statistics](features/statistics.md)
- [Backup and restore](features/backup-restore.md)

## Product identity

- Name: **CHOOM**
- Positioning: personal, local-first music player
- Tagline: **Your music. Your space.**
- Visual direction: dark surfaces, crisp typography, restrained audio motion; support system light/dark preference and accessible contrast.

## How to read these documents

Feature documents define user-visible behavior, edge cases, and feature acceptance criteria. Engineering documents define shared constraints used by multiple features. Where a decision is not confirmed by the available project conversation, it is marked **Proposed** or recorded in [open decisions](engineering/open-decisions.md), rather than presented as an already-approved requirement.
