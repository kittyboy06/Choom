# Feature: Android Notifications, Widgets, Lock Screen, and Headsets

## Media notification and lock screen

Expose title, artist, artwork, playback state, and appropriate transport actions through MediaSession/MediaStyle notification. Respect notification permission/channel behavior on supported Android versions. Lock-screen controls derive from the same session state.

## Widgets

Provide compact and expanded home-screen widgets with artwork/title and play/pause/next (previous if space allows). Widget actions connect to the media session/service, display stale/unavailable states, and refresh on meaningful playback/metadata changes. Avoid high-frequency updates.

## Headphones and external controls

Honor standard media button events, Bluetooth controls, Android Auto compatibility only if separately scoped, and audio becoming noisy behavior. Do not assume every headset supplies identical button events.

## Acceptance criteria

- Controls operate while app UI is absent and state converges after reconnect.
- Notification is removed/updated correctly when playback stops or session ends.
- Widget actions do not start duplicate players or services.
