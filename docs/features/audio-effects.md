# Feature: Audio Effects and Output Profiles

## Proposed controls

Equalizer bands, presets, bass enhancement, balance, and replay gain/volume normalization may be considered. Each control is conditional on a stable supported implementation and must state whether it is unavailable on the current route/device.

## Output profiles

Allow named profiles for headphones, speaker, car, or user-defined routes. Apply on route change only with clear status; do not promise device-specific DSP control that Android or the selected audio session does not expose.

## Technical constraints

Android audio effects and routing APIs vary by device, OS, output, and player session. Avoid double-processing; handle effect creation/release with session lifecycle. Presets and user controls must be persisted separately per profile. Reset and bypass are available.

## Acceptance criteria

- Unsupported controls are disabled with explanation, not silently ignored.
- Bypass restores unprocessed output.
- Profile switching cannot interrupt playback or leak effects across sessions.
- No clipping claims or loudness guarantees without measurement and implementation evidence.
