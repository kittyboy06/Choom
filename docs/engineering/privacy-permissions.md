# Privacy, Permissions, and Offline Behavior

## Permission principles

Ask in context and explain the user-visible benefit. Request the narrowest access available for the selected feature. Android media permissions differ by OS version; implementation must map the runtime permission model to the configured target SDK. Do not request microphone access until voice input is invoked and clearly explained.

## Storage

Use MediaStore for indexed shared audio when available and authorized. Use SAF document/tree selection for user-chosen folders, SD cards, and USB storage as supported by the device. Persist URI grants where supported and handle revocation or detach. Avoid legacy all-files access unless a separately justified product requirement and platform policy review approve it.

## Microphone and voice

Voice command capture is opt-in, foreground, visibly indicated, and stops after the utterance. Prefer on-device recognition when available; if a platform recognizer sends audio externally, disclose that behavior and offer text input. Never keep listening in the background.

## Network and telemetry

Core playback, library browsing, queues, lyrics already stored locally, and metadata editing must function offline. Any optional online lookup or telemetry requires explicit scope, disclosure, and an opt-out; neither is required by the current product vision.

## User data controls

Offer controls to clear play history, remove saved lyrics, revoke/remove sources, and export or restore app data. Backup destinations are selected by the user. Do not include audio files unless a user explicitly chooses a workflow that copies them.
