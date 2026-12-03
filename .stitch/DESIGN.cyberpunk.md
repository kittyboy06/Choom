# Design System: CHOOM — Cyberpunk

## 1. Visual Theme & Atmosphere
A quiet, nocturnal, technical audio console interface for a local-first Android music player. Deep blue-black surfaces and crisp 1dp hairline borders keep the chrome calm and readable while reserving selective cyan (`#00E5FF`) and magenta (`#FF3D9A`) highlights strictly for active playback, focus, and restrained artwork ambience.

## 2. Color Palette & Roles
- **Void Obsidian** (`#07090F`) — Deepest background layer and navigation rail/bar base
- **Nocturnal Canvas** (`#0B1019`) — Primary screen background
- **Console Panel** (`#111A27`) — Standard cards and track containers
- **Elevated Slate** (`#172536`) — Secondary panels and inactive chips
- **Raised Control** (`#1C2B3D`) — Bottom sheets, dialogs, and raised controls
- **Cool White** (`#F1F5F9`) — Primary headings and track titles
- **Muted Steel** (`#A3B0C0`) — Artist names and secondary descriptions
- **Subtle Slate** (`#718096`) — Timestamps, codecs, and tertiary metadata
- **Electric Cyan** (`#00E5FF`) — Signature active playback state, progress line, and focus indicator
- **Neon Magenta** (`#FF3D9A`) — Restrained secondary accent and subtle Now Playing artwork ambience
- **Attention Yellow** (`#F5D547`) — Warnings and partial-availability markers
- **Hairline Border** (`#2B3B4F`) — Standard 1dp panel borders (`#426078` emphasized)
- **Semantic Status** — Success (`#36D399`), Warning (`#F5C451`), Error (`#FF5C6C`)

## 3. Typography Rules
- **Display & Headings:** `Space Grotesk` — Medium/Bold, structured compact hierarchy, sentence case
- **Body:** `Plus Jakarta Sans` — Regular/Medium, crisp contrast on dark panels
- **Mono Technical Labels:** `JetBrains Mono` — Tabular numerals (`tnum`) for timestamps, bitrates, sample rates, and track numbers (never used for long lyrics or prose)
- **Banned:** `Inter`, pure black (`#000000`), glowing text blocks, flickering/glitching scanlines, emoji icons

## 4. Component Stylings
- **Buttons:** 6dp radius. Primary uses `#00E5FF` cyan or dark surface with 1dp cyan border and high-contrast label; secondary uses `#1C2B3D` with 1dp `#2B3B4F` border.
- **Cards:** 8dp–10dp radius, `#111A27` fill, 1dp `#2B3B4F` border. Quiet depth via surface steps, never neon glows around every card.
- **Inputs:** 6dp radius, 1dp `#2B3B4F` border, 2dp `#00E5FF` border on focus.
- **Artwork Frames:** Original embedded artwork kept sharp and color-faithful inside 8dp muted metallic/cyan frame; optional heavily dimmed ambient blur layer clipped strictly behind Now Playing cover.

## 5. Layout & Motion Principles
- Strict 4dp spacing scale (`16dp` horizontal margins, `20–24dp` section gaps).
- Quiet chrome around the Now Playing hero artwork stage; dense, scannable track rows with aligned left cyan active-bar indicators.
- Smooth ease-in-out transitions; zero continuous scanline flicker or strobing.
