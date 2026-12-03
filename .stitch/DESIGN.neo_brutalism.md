# Design System: CHOOM — Neo-Brutalism

## 1. Visual Theme & Atmosphere
A bright, tactile, graphic-poster interface built for a personal local-first Android music player. High-contrast warm off-white surfaces meet sharp 2dp solid ink borders and zero-blur hard offset shadows. The mood is confident, playful, direct, and unhurried—like physical vinyl sleeves, liner notes, and studio patch cards on a sunlit desk.

## 2. Color Palette & Roles
- **Warm Paper Canvas** (`#F5F0E6`) — Primary application background
- **Crisp Card Surface** (`#FFFDF7`) — Primary cards, track containers, and sheets
- **Warm Sand Panel** (`#E9E2D5`) — Secondary grouped areas and filter bars
- **Graphite Ink** (`#171717`) — Primary text, 2dp–3dp structural outlines, icons, and hard offset shadows
- **Muted Charcoal** (`#55514B`) — Secondary metadata, artist subtitles, and inactive labels
- **Electric Yellow** (`#FFE347`) — Signature primary action fill, active selection, and playing indicator
- **Coral Punch** (`#FF684A`) — Secondary accent for featured artwork plates and alternate CTAs
- **Lime Highlight** (`#B7F36B`) — Tertiary accent for selected multi-row highlights
- **Cobalt Focus** (`#6D63E8`) — Keyboard/accessibility focus ring
- **Semantic Status** — Success (`#286B35`), Warning (`#A34B00`), Error (`#B42318`)

## 3. Typography Rules
- **Display & Headings:** `Space Grotesk` — Bold/ExtraBold, tight tracking on large titles, sentence case
- **Body:** `Plus Jakarta Sans` — Regular/Medium, relaxed leading, high legibility
- **Mono Metadata:** `JetBrains Mono` — Tabular numerals (`tnum`) for track indices, durations, timestamps, and file sizes
- **Banned:** `Inter`, generic serifs, pure black (`#000000`), emoji icons, all-caps tracked chrome labels

## 4. Component Stylings
- **Buttons:** 6dp radius, 2dp solid `#171717` outline, hard offset shadow (`4dp, 4dp`, 0dp blur). Electric Yellow `#FFE347` fill for primary; `#FFFDF7` for secondary.
- **Cards:** 8dp–12dp radius, `#FFFDF7` fill, 2dp `#171717` outline, `4dp` hard offset shadow only for featured/hero hierarchy. Track rows remain compact with aligned columns and 1dp `#B9B1A4` dividers.
- **Inputs:** 6dp radius, 2dp `#171717` outline, clear label above or inline icon, bright focus fill.
- **Artwork Frames:** Original embedded artwork preserved intact; 6–10dp frame with 2dp `#171717` border, hard offset shadow, and optional flat coral/yellow backing plate.

## 5. Layout & Motion Principles
- Strict 4dp spacing scale (`16dp` screen padding, `12–16dp` card padding, `24dp` section spacing).
- Consistent bottom navigation + persistent mini-player bar above it.
- Tactile press displacement toward shadow; no looping pulse/shimmer; reduced-motion friendly.
