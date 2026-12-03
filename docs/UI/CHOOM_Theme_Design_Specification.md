# CHOOM Theme Design Specification
## Neo-Brutalism & Cyberpunk

**Document type:** Product design specification  
**Product:** CHOOM — local-first native Android music player  
**Platform:** Android  
**UI technology:** Kotlin, Jetpack Compose, Material 3  
**Status:** Approved visual direction; values below are proposed implementation tokens  
**Version:** 1.0

---

## 1. Purpose

CHOOM has exactly two primary visual identities:

1. **Neo-Brutalism** — bright, expressive, high-contrast, tactile and unapologetically graphic.
2. **Cyberpunk** — dark, atmospheric, technical and immersive, using restrained neon highlights.

These are not two accent-colour presets. They are two complete visual systems. Each theme must style the entire application consistently while sharing the same navigation, business logic, data, playback engine and feature behaviour.

The user can switch between themes at runtime. Switching is animated and must not require an application restart.

Album artwork remains original. CHOOM may add theme-specific framing, lighting, shadows, blur ambience and motion around artwork, but must not destructively recolour, crop, overwrite or otherwise alter the embedded source image.

### 1.1 Design principles

- **One product, two identities:** functionality and information architecture remain consistent.
- **Theme completeness:** every core screen, dialog, sheet, empty state and supporting flow uses the selected theme.
- **Semantic tokens first:** screens must not hardcode theme colours.
- **Readable before decorative:** contrast and legibility take priority over visual effects.
- **Artwork integrity:** effects are presentation layers, never edits to the source artwork.
- **Motion with purpose:** transitions communicate state changes; they must not slow down playback or navigation.
- **Local-first:** theme selection and preferences are stored locally.

---

## 2. Scope

### 2.1 Core screens

Both themes must cover all twelve core screens:

1. Home / Recently Played
2. Songs
3. Albums
4. Artists
5. Playlists
6. Folders
7. Search
8. Now Playing
9. Queue
10. Lyrics
11. Track Details / Metadata Editor
12. Settings

### 2.2 Supporting flows

The theme system must also cover:

- First-run onboarding
- Permission education and permission prompts
- Initial scan and scan progress
- Empty library and no-results states
- Loading, progress and error states
- Backup and restore
- File and metadata write confirmations
- Destructive-action confirmations
- Snackbars and transient feedback
- Bottom sheets, menus, popovers and dialogs
- Playback notification and Android media controls, within platform styling limits
- Home-screen widgets, where the widget framework permits equivalent styling

---

## 3. Theme selection and runtime behaviour

### 3.1 Theme identifiers

Use stable identifiers rather than display names as persistence values:

| Display name | Suggested stable ID |
|---|---|
| Neo-Brutalism | `neo_brutalism` |
| Cyberpunk | `cyberpunk` |

Do not store palette values as the selected theme. Store the theme ID; resolve the current token set from that ID.

### 3.2 Persistence

- Persist the selected theme using Jetpack DataStore.
- Apply the saved theme during application startup before presenting the main content, avoiding a visible flash of the wrong theme.
- Theme changes apply immediately without restarting the Activity or process.
- A theme change must not reset navigation, playback, queue position, scroll position, search query or in-progress metadata edits.
- The selected theme must be used by all Compose destinations.

### 3.3 Animated switching

The transition should feel like the interface is changing visual identity, not like every element is independently flashing.

**Recommended transition sequence:**

1. User selects the other theme.
2. Capture the current visual state without blocking interaction for an extended period.
3. Animate large surface/background tokens first.
4. Transition text, borders, shapes, shadows and component treatments together.
5. Apply the new theme's component styling.
6. Finish with stable final token values.

**Motion guidance:**

| Property | Recommended duration |
|---|---:|
| Main background and large surfaces | 280–380 ms |
| Component colour and border transition | 220–320 ms |
| Shadow / glow transition | 250–350 ms |
| Small icon or state transition | 160–220 ms |
| Optional artwork ambience transition | 300–450 ms |

Use a smooth ease-in-out curve for broad theme transitions. Avoid spring/bounce motion for the global transition; it can make a serious interface feel unstable. Small Neo-Brutalist interactions may use a restrained, tactile press response.

**Implementation guidance:**

- Use Compose animation APIs such as `updateTransition`, `animateColorAsState`, `AnimatedContent` or a coordinated transition state where appropriate.
- Do not animate every individual pixel or create expensive full-screen blur effects during the transition.
- Avoid recomposing or recreating the playback service when theme state changes.
- Keep the transition interruptible or safely settle to the latest requested theme if the user changes selection rapidly.
- Do not animate system UI in a way that causes status/navigation bar flicker.

### 3.4 Reduced motion and accessibility

- Respect Android animator duration scale and reduced-motion preferences where available.
- Under reduced motion, use a short crossfade or immediate theme swap.
- Do not communicate selected, playing, error or warning states through colour alone.
- Maintain readable text contrast, large touch targets and clear focus indicators.
- Neon glow must never be the only indicator of focus or selection.

---

# PART I — NEO-BRUTALISM

## 4. Neo-Brutalism identity

**Personality:** bold, playful, direct, graphic, tactile and energetic.

The interface should feel like a carefully composed graphic poster translated into a functional music application. It uses bright highlight colours, thick outlines, visible structure, hard shadows and expressive typography.

It must not look like a generic pastel Material You app.

### 4.1 Core palette

The following HEX values are the proposed canonical palette. Keep them centralized in the design system so they can be tuned globally.

| Token | HEX | Intended use |
|---|---|---|
| `nb.canvas` | `#F5F0E6` | Main warm off-white background |
| `nb.surface` | `#FFFDF7` | Main cards and elevated surfaces |
| `nb.surfaceAlt` | `#E9E2D5` | Secondary panels and grouped areas |
| `nb.ink` | `#171717` | Primary text and outlines |
| `nb.inkMuted` | `#55514B` | Secondary text |
| `nb.primary` | `#FFE347` | Signature electric yellow |
| `nb.secondary` | `#FF684A` | Coral/orange highlight |
| `nb.tertiary` | `#B7F36B` | Lime highlight |
| `nb.accentCool` | `#6D63E8` | Cobalt-violet contrast accent |
| `nb.accentBlue` | `#70C8F2` | Secondary cool accent |
| `nb.border` | `#171717` | Strong outlines |
| `nb.divider` | `#B9B1A4` | Low-emphasis separators |
| `nb.success` | `#286B35` | Success text/icon |
| `nb.warning` | `#A34B00` | Warning text/icon |
| `nb.error` | `#B42318` | Error text/icon |
| `nb.disabled` | `#BDB7AD` | Disabled surface |
| `nb.disabledText` | `#6F6A62` | Disabled content |

**Colour usage rules:**

- Warm off-white is the default canvas.
- Black/ink is the structural colour: text, outlines and iconography.
- Electric yellow is the primary action and selection highlight.
- Coral, lime and violet are supporting accents; do not use all accents at full strength in every component.
- Use one dominant highlight per component or visual group.
- Error, warning and success states must remain semantically recognizable and must not be replaced by decorative theme colours.

### 4.2 Semantic colour mapping

| Semantic role | Token |
|---|---|
| App background | `nb.canvas` |
| Primary surface | `nb.surface` |
| Secondary surface | `nb.surfaceAlt` |
| Primary text | `nb.ink` |
| Secondary text | `nb.inkMuted` |
| Primary action | `nb.primary` |
| Secondary action | `nb.secondary` |
| Selected item | `nb.primary` |
| Selected item outline | `nb.border` |
| Focus ring | `nb.accentCool` |
| Divider | `nb.divider` |
| Strong outline | `nb.border` |
| Scrim | `#171717` at approximately 48% opacity |
| Success | `nb.success` |
| Warning | `nb.warning` |
| Error | `nb.error` |

### 4.3 Gradients

Neo-Brutalism should primarily use flat colour fields. Gradients are optional and rare.

Permitted examples:

- Yellow to coral for a special featured banner.
- Lime to yellow for a playful progress accent.

Rules:

- Do not use gradients as the default card background.
- Avoid glossy, glass-like gradients.
- Never sacrifice text contrast over a gradient.
- Keep most surfaces flat and sharply defined.

### 4.4 Typography

**Character:** heavy, expressive, editorial and highly legible.

Recommended font direction:

- Display: a bold geometric or grotesk sans-serif.
- Headings: heavy weight, compact line height.
- Body: neutral sans-serif with excellent readability.
- Metadata: medium weight; avoid excessively tiny text.
- Numeric track numbers and durations: tabular numerals where possible.

Suggested hierarchy:

| Style | Suggested size | Weight | Use |
|---|---:|---|---|
| Display Large | 32 sp | ExtraBold | Hero headings |
| Display Medium | 28 sp | ExtraBold | Featured sections |
| Headline Large | 24 sp | Bold | Screen titles |
| Headline Medium | 20 sp | Bold | Card headings |
| Title Large | 18 sp | Bold | Track/album titles |
| Title Medium | 16 sp | SemiBold | List titles |
| Body Large | 16 sp | Normal | Main body |
| Body Medium | 14 sp | Normal | Supporting copy |
| Label Large | 14 sp | Bold | Buttons |
| Label Small | 12 sp | SemiBold | Compact metadata |

Do not use all-caps for every label. Reserve uppercase for small section labels, tags and occasional editorial emphasis.

### 4.5 Shapes and geometry

Neo-Brutalism uses defined geometry and visible edges.

| Component | Suggested radius |
|---|---:|
| Large feature card | 12 dp |
| Standard card | 8 dp |
| Button | 6 dp |
| Input | 6 dp |
| Chip | 6 dp |
| Dialog | 10 dp |
| Artwork frame | 6–10 dp |
| Bottom sheet top corners | 14 dp |

Avoid pill-shaped controls as the default. Rounded corners should be deliberate, not overly soft.

### 4.6 Borders

- Standard card outline: 2 dp solid `nb.border`.
- Emphasized card outline: 3 dp.
- Inputs: 2 dp.
- Buttons: 2 dp.
- Dividers: 1 dp in `nb.divider`.
- Selected controls may use a 2 dp ink outline plus a bright fill.
- Do not apply thick borders to every nested element; preserve visual hierarchy.

### 4.7 Shadows

Use hard offset shadows rather than diffuse elevation.

Suggested presets:

| Preset | Offset | Blur | Spread | Colour |
|---|---|---:|---:|---|
| `nb.shadowSmall` | 2 dp, 2 dp | 0 dp | 0 dp | Ink |
| `nb.shadowMedium` | 4 dp, 4 dp | 0 dp | 0 dp | Ink |
| `nb.shadowLarge` | 6 dp, 6 dp | 0 dp | 0 dp | Ink |

- Use shadow sparingly to communicate physical hierarchy.
- Pressed buttons can shift down/right and reduce the shadow.
- Avoid soft Material elevation as the dominant visual treatment.
- Ensure shadows do not reduce text clarity or cause clipped content.

### 4.8 Patterns and textures

Permitted visual motifs:

- Sparse halftone dots.
- Simple diagonal stripes.
- Checkerboard fragments.
- Bold geometric blocks.
- Offset outline shapes.
- Small starbursts or burst marks used as decorative accents.

Rules:

- Patterns belong in decorative regions, featured banners or empty states.
- Do not put dense patterns behind long text, lyrics or track lists.
- Pattern opacity should remain low enough to preserve legibility.
- Avoid random decoration on every card.
- Patterns must be vector or lightweight drawable elements where practical; do not require network assets.

### 4.9 Buttons and controls

**Primary button:**

- Yellow fill.
- 2 dp black outline.
- Hard offset shadow.
- Bold dark label.
- Press state: slight translation toward the shadow and reduced shadow depth.

**Secondary button:**

- White/off-white fill.
- Black outline.
- Same tactile press response.

**Destructive button:**

- Error red or coral fill with dark text/outline.
- Confirmation required for destructive file/library operations.

**Icon button:**

- Clear hit target.
- Simple dark icon.
- Optional square outlined container for high-priority actions.

### 4.10 Cards and lists

- Cards use flat colour surfaces, strong outlines and deliberate shadow.
- Track rows should remain compact and scannable.
- Use colour blocks to distinguish sections, not to decorate every row.
- Selected rows may use yellow or lime fill with dark text.
- Playing rows should include a clear icon or equalizer indicator in addition to colour.
- Album and artist cards may use asymmetric layouts, but titles and actions must remain predictable.

---

# PART II — CYBERPUNK

## 5. Cyberpunk identity

**Personality:** dark, technical, atmospheric, industrial, immersive and precise.

The theme takes broad inspiration from futuristic neon-noir environments and high-tech interfaces. It must not reproduce Cyberpunk 2077's proprietary logos, fonts, icons, screen layouts, artwork, branding or game assets.

The visual language should feel like a sophisticated audio console: deep blue-black surfaces, cool white typography, cyan and magenta highlights, restrained warning yellow, thin technical borders and subtle atmospheric lighting.

### 5.1 Core palette

| Token | HEX | Intended use |
|---|---|---|
| `cp.void` | `#07090F` | Deepest app background |
| `cp.canvas` | `#0B1019` | Main screen background |
| `cp.surface` | `#111A27` | Primary cards/panels |
| `cp.surfaceAlt` | `#172536` | Secondary panels |
| `cp.surfaceRaised` | `#1C2B3D` | Raised controls and sheets |
| `cp.text` | `#F1F5F9` | Primary text |
| `cp.textMuted` | `#A3B0C0` | Secondary text |
| `cp.textSubtle` | `#718096` | Tertiary metadata |
| `cp.cyan` | `#00E5FF` | Signature active highlight |
| `cp.cyanDeep` | `#00AFC4` | Darker cyan for controlled emphasis |
| `cp.magenta` | `#FF3D9A` | Secondary neon accent |
| `cp.magentaDeep` | `#C72D78` | Darker magenta |
| `cp.yellow` | `#F5D547` | Warning/attention accent |
| `cp.border` | `#2B3B4F` | Standard panel border |
| `cp.borderStrong` | `#426078` | Emphasized border |
| `cp.divider` | `#263447` | Low-emphasis separator |
| `cp.success` | `#36D399` | Success |
| `cp.warning` | `#F5C451` | Warning |
| `cp.error` | `#FF5C6C` | Error |
| `cp.disabled` | `#263140` | Disabled surface |
| `cp.disabledText` | `#667487` | Disabled content |

### 5.2 Semantic colour mapping

| Semantic role | Token |
|---|---|
| App background | `cp.canvas` |
| Deep background | `cp.void` |
| Primary surface | `cp.surface` |
| Secondary surface | `cp.surfaceAlt` |
| Raised surface | `cp.surfaceRaised` |
| Primary text | `cp.text` |
| Secondary text | `cp.textMuted` |
| Tertiary text | `cp.textSubtle` |
| Primary action | `cp.cyan` |
| Secondary action | `cp.magenta` |
| Selected item | `cp.surfaceAlt` with cyan indicator |
| Focus ring | `cp.cyan` |
| Standard border | `cp.border` |
| Strong border | `cp.borderStrong` |
| Divider | `cp.divider` |
| Warning | `cp.warning` |
| Error | `cp.error` |
| Success | `cp.success` |
| Scrim | `#02040A` at approximately 72% opacity |

### 5.3 Accent hierarchy

- Cyan is the primary interaction and playback colour.
- Magenta is a secondary accent for alternate actions, selected decorative states or artwork ambience.
- Yellow is reserved for warnings, special indicators and limited attention points.
- Do not make every component glow.
- Avoid simultaneous cyan and magenta glow on every surface.
- Most of the UI should remain dark and quiet; neon is valuable because it is selective.

### 5.4 Gradients and lighting

Recommended gradients:

- Deep navy to blue-black for large atmospheric backgrounds.
- Cyan-to-transparent for a focused active glow.
- Magenta-to-transparent for a secondary artwork ambience.
- Very subtle cyan/magenta blend in rare featured areas.

Rules:

- Gradients should be low contrast and restrained.
- Never put small text over a busy gradient.
- Avoid full-screen saturated neon gradients.
- Do not use animated gradients continuously behind lists or lyrics.
- Keep glow effects clipped to the component or artwork region.

### 5.5 Typography

**Character:** technical, condensed where useful, precise and readable.

Recommended font direction:

- Display: modern geometric sans-serif, medium or bold.
- Headings: bold, compact and structured.
- Body: neutral sans-serif with high legibility.
- Metadata: medium or regular weight.
- Technical labels: optional monospaced style for short system-like labels, timestamps and diagnostic metadata.

Suggested hierarchy:

| Style | Suggested size | Weight | Use |
|---|---:|---|---|
| Display Large | 32 sp | Bold | Featured Now Playing title |
| Display Medium | 28 sp | Bold | Hero heading |
| Headline Large | 24 sp | Bold | Screen title |
| Headline Medium | 20 sp | SemiBold | Section title |
| Title Large | 18 sp | SemiBold | Track/album title |
| Title Medium | 16 sp | Medium | List title |
| Body Large | 16 sp | Normal | Main body |
| Body Medium | 14 sp | Normal | Supporting copy |
| Label Large | 14 sp | SemiBold | Buttons |
| Label Small | 11–12 sp | Medium | Technical labels |

Use monospaced typography only where it reinforces meaning. Do not make lyrics or long descriptions monospaced.

### 5.6 Shapes and geometry

Cyberpunk uses more angular, restrained geometry than Neo-Brutalism.

| Component | Suggested radius |
|---|---:|
| Large panel | 10 dp |
| Standard card | 8 dp |
| Button | 6 dp |
| Input | 6 dp |
| Chip | 4 dp |
| Dialog | 10 dp |
| Artwork frame | 8 dp |
| Bottom sheet top corners | 12 dp |

Angular corner cuts may be used as decorative shapes, but must not reduce touch target size or clip content.

### 5.7 Borders

- Standard panel: 1 dp `cp.border`.
- Emphasized panel: 1–1.5 dp `cp.borderStrong`.
- Active panel: 1 dp cyan or a cyan side indicator.
- Inputs: 1 dp standard border; 2 dp cyan focus border.
- Dividers: 1 dp `cp.divider`.
- Avoid bright neon borders around every card.

### 5.8 Glow and shadows

Use controlled light emission rather than hard black shadows.

Suggested presets:

| Preset | Colour | Approximate treatment | Use |
|---|---|---|---|
| `cp.glowSubtle` | Cyan | Low opacity, 6–10 dp blur | Focused icon |
| `cp.glowMedium` | Cyan | Moderate opacity, 12–18 dp blur | Active playback |
| `cp.glowMagenta` | Magenta | Low opacity, 10–16 dp blur | Secondary artwork ambience |
| `cp.shadowPanel` | Black | Soft 8–12 dp blur | Panel separation |

- Glow should be a supporting effect, not a substitute for a border or focus indicator.
- Avoid large glowing text blocks.
- Keep glow static except for small, purposeful active states.
- Consider battery/GPU cost on lower-end devices.

### 5.9 Patterns and textures

Permitted motifs:

- Very subtle grid lines.
- Sparse technical ticks and separators.
- Fine scanline texture in selected decorative areas.
- Small waveform or frequency motifs.
- Restrained diagonal panel cuts.
- Tiny status labels and section markers.

Rules:

- Never place strong scanlines over lyrics or long text.
- Avoid flicker, glitch distortion and rapid strobing.
- Do not use noise textures that reduce text clarity.
- Patterns should be decorative and optional.
- The interface must remain attractive with all textures disabled.

### 5.10 Buttons and controls

**Primary button:**

- Dark or cyan-filled treatment depending on prominence.
- Cyan border or restrained glow.
- High-contrast label.
- Clear pressed and focused states.

**Secondary button:**

- Dark raised surface.
- Thin muted border.
- Cool-white label.

**Alternate action:**

- Magenta used sparingly for a distinct secondary action.

**Destructive action:**

- Error red with explicit label and confirmation for destructive file operations.

**Icon button:**

- Thin-line icon.
- Cyan highlight for active state.
- Minimum touch target remains accessible even if the visible icon is small.

### 5.11 Cards and lists

- Dark layered surfaces.
- Thin borders.
- Subtle section separators.
- Cyan active/playing indicator.
- Magenta reserved for secondary emphasis.
- Keep list rows dense but readable.
- Avoid excessive glow around each row.

---

# PART III — SHARED DESIGN SYSTEM

## 6. Shared layout and interaction foundations

Although the themes look different, they share a common layout system and interaction model.

### 6.1 Spacing scale

Use a consistent 4 dp base scale:

| Token | Value |
|---|---:|
| `space.0` | 0 dp |
| `space.1` | 4 dp |
| `space.2` | 8 dp |
| `space.3` | 12 dp |
| `space.4` | 16 dp |
| `space.5` | 20 dp |
| `space.6` | 24 dp |
| `space.8` | 32 dp |
| `space.10` | 40 dp |
| `space.12` | 48 dp |

- Standard screen horizontal padding: 16–20 dp.
- Standard card internal padding: 12–16 dp.
- Section spacing: 20–24 dp.
- Compact list row height: follow content and touch-target requirements; do not shrink interactive targets below accessible dimensions.
- Support font scaling and display size changes.

### 6.2 Navigation

The app navigation structure must remain identical in both themes.

Theme-specific treatment may change:

- Background and selected indicator
- Icon stroke/fill treatment
- Label typography
- Borders, shadows and glow
- Mini-player surface

Do not change navigation order or hide core destinations based on theme.

### 6.3 Inputs

All text fields must provide:

- Clearly visible label and input value
- Focus state
- Error state
- Disabled state
- Cursor and selection colours matching the theme
- Accessible error text
- Sufficient contrast for hint text

Neo-Brutalism uses bold outlines and bright focus fills. Cyberpunk uses dark surfaces and a clear cyan focus border.

### 6.4 Dialogs and bottom sheets

- Use theme-specific surfaces, borders, typography and buttons.
- Keep destructive actions visually distinct.
- Dialogs must not rely on colour alone to explain consequences.
- Bottom sheets must preserve system gesture navigation and safe insets.
- Scrims must maintain sufficient separation from the underlying screen.

### 6.5 Empty, loading and error states

**Neo-Brutalism:**

- Bold empty-state illustration or geometric motif.
- Direct, friendly copy.
- Strong outlined call-to-action.

**Cyberpunk:**

- Minimal technical illustration or waveform motif.
- Calm status-oriented copy.
- Restrained cyan action treatment.

Loading indicators should be clear and not excessively animated. Error states must explain what happened and what the user can do next.

---

## 7. Album artwork presentation and effects

### 7.1 Source artwork integrity

- Display the original embedded or selected artwork.
- Do not write visual effects back into the audio file.
- Do not alter the source bitmap in storage.
- Effects must be composed as separate presentation layers.
- Any generated blur or palette extraction must be cached separately and be safe to discard.
- If artwork is missing, use a theme-specific placeholder.

### 7.2 Neo-Brutalist artwork treatment

- Strong dark outline around artwork.
- Hard offset shadow.
- Optional coloured backing plate, chosen from a restrained palette derived from artwork or a fixed accent.
- Square or slightly rounded frame.
- Small offset or scale response on interaction.
- Avoid applying halftone filters directly to the original artwork; if used, it must be a separate optional overlay and must not obscure the cover.

### 7.3 Cyberpunk artwork treatment

- Dark ambient surface behind artwork.
- Optional blurred duplicate layer behind the original image, heavily dimmed and clipped.
- Thin cyan or muted metallic frame.
- Optional magenta ambient glow on secondary edges.
- Slow, subtle ambient light transition on Now Playing only.
- Keep the actual cover image sharp and colour-faithful.

### 7.4 Artwork extraction and caching

- Derive optional dominant/secondary colours from artwork for presentation only.
- Clamp derived colours to accessible ranges.
- Never let extracted artwork colours override text contrast or semantic status colours.
- Cache derived palettes and blurred layers independently from source artwork.
- Recalculate when artwork changes.
- Provide a fallback when image decoding fails.

---

# PART IV — SCREEN-BY-SCREEN SPECIFICATION

## 8. Home / Recently Played

**Neo-Brutalism:**
- Warm canvas.
- Large editorial greeting or section heading.
- Recently played content in outlined cards.
- Bright featured card for a recently played album or playlist.
- Strong, clear mini-player with yellow primary action.
- Use accent blocks to separate sections, not every item.

**Cyberpunk:**
- Deep canvas with layered dark panels.
- Compact status-like section labels.
- Recently played rows with thin dividers.
- Cyan active playback marker.
- Subtle artwork ambience in the featured section.
- Mini-player uses dark surface and cyan progress.

## 9. Songs

**Neo-Brutalism:**
- High-contrast track rows.
- Strong title hierarchy.
- Track index or play state in a coloured block.
- Outlined filter and sort controls.
- Selected rows use yellow/lime highlights.

**Cyberpunk:**
- Dense but legible technical list.
- Dark rows with subtle separators.
- Cyan playback state.
- Secondary metadata in muted cool grey.
- Filters use dark outlined chips.

## 10. Albums

**Neo-Brutalism:**
- Grid of framed artwork cards.
- Hard shadows and bright backing plates.
- Album title and artist use strong typography.
- Avoid excessive card decoration.

**Cyberpunk:**
- Dark artwork cards with thin borders.
- Restrained glow around selected or playing album.
- Artwork ambience may use blurred background layers.
- Keep titles and artist metadata readable.

## 11. Artists

**Neo-Brutalism:**
- Bold artist profile cards.
- Geometric artwork or portrait frames.
- Album count and track count presented as compact graphic labels.
- Strong section dividers.

**Cyberpunk:**
- Dark profile surfaces.
- Artwork or artist image presented with controlled ambient lighting.
- Compact discography information.
- Cyan active selection.

## 12. Playlists

**Neo-Brutalism:**
- Playlists can have distinct accent blocks.
- Custom playlist artwork inside thick outlined frames.
- Large, tactile create button.
- Playlist actions in clearly visible menus.

**Cyberpunk:**
- Dark playlist panels.
- Cyan progress or playback indicator.
- Magenta reserved for selected secondary actions.
- Compact playlist metadata and track counts.

## 13. Folders

**Neo-Brutalism:**
- Folder rows/cards with bold folder icons.
- Strong directory hierarchy and indentation.
- Clear storage-source labels.
- Bright but restrained status markers for unavailable storage.

**Cyberpunk:**
- Technical directory-list appearance.
- Thin separators and path labels.
- Distinct icons for internal, removable and USB sources.
- Clear unavailable/disconnected status that does not rely only on colour.

## 14. Search

**Neo-Brutalism:**
- Large outlined search field.
- Bright focus state.
- Bold category filters.
- Search history shown as simple graphic chips.

**Cyberpunk:**
- Dark search field with cyan focus border.
- Technical category tabs.
- Results grouped with subtle separators.
- Clear empty and no-results states.

## 15. Now Playing

This is the most expressive screen and should receive the highest visual-design attention.

**Neo-Brutalism:**
- Large artwork in a bold frame.
- Hard offset shadow.
- Contrasting colour plate behind artwork.
- Strong track and artist typography.
- Chunky playback controls.
- Thick, clear progress slider.
- Queue and lyrics entry points as outlined controls.

**Cyberpunk:**
- Large sharp artwork over a dark ambient background.
- Optional blurred artwork layer behind the cover.
- Restrained cyan/magenta edge lighting.
- Track title in high-contrast cool white.
- Minimal, technical playback controls.
- Cyan progress line with clear thumb.
- Avoid constant flashing or animated scanlines.

## 16. Queue

**Neo-Brutalism:**
- Bold numbered track rows.
- Current track with yellow fill and ink outline.
- Drag handle clearly visible.
- Queue actions in outlined controls.

**Cyberpunk:**
- Dark compact queue rows.
- Current track with cyan edge indicator.
- Subtle drag affordance.
- Shuffle/repeat states clearly indicated.

## 17. Lyrics

Lyrics are content-first. Decorative effects must never compromise reading.

**Neo-Brutalism:**
- Large, high-contrast lyrics.
- Current line highlighted with a bold colour block or underline.
- Clear inactive-line contrast.
- Strong seek affordance for timestamped lines.
- Avoid busy patterns behind lyrics.

**Cyberpunk:**
- Dark, quiet reading surface.
- Current line in bright cyan or a restrained highlight panel.
- Previous/next lines in muted but readable text.
- Optional subtle glow around the current line.
- No flicker, glitching or moving background texture.
- Word-level highlighting only when word timestamps exist.

Both themes must preserve manual scrolling, auto-follow, tap-to-seek and synchronization behaviour.

## 18. Track Details / Metadata Editor

This screen edits actual embedded metadata, so clarity and safety matter more than decoration.

**Neo-Brutalism:**
- Clearly grouped outlined form sections.
- Bright focus state.
- Visible Save and Cancel actions.
- Unsaved-change warning uses strong, explicit wording.
- File-write progress and verification state are obvious.

**Cyberpunk:**
- Dark structured editor panels.
- Cyan focus outlines.
- Technical file information in compact metadata rows.
- Explicit write/verification status.
- Error and recovery states must be prominent.

Do not hide file-write consequences behind decorative interactions. Always distinguish library-only changes from embedded file metadata writes.

## 19. Settings

**Neo-Brutalism:**
- Group settings into outlined blocks.
- Bold category headers.
- Bright toggles and clear selection states.
- Theme preview cards should show the two complete identities.

**Cyberpunk:**
- Dark control panels.
- Thin borders and concise labels.
- Cyan selected state.
- Advanced settings may use technical grouping, but must remain understandable.

The theme selector should preview both themes and identify the currently active one.

---

# PART V — SUPPORTING FLOWS

## 20. Onboarding

- Explain local-first operation and storage access in clear language.
- Use the selected initial theme.
- Show both theme previews before or after the first library scan.
- Do not require account creation.
- Do not make theme selection block onboarding.

## 21. Scan progress

**Neo-Brutalism:** bold progress bar with clear count and a high-contrast card.  
**Cyberpunk:** dark progress panel with cyan progress line and restrained technical status labels.

Both must display progress, scanned count, skipped/error count where available, and a clear cancel/pause action if supported.

## 22. Backup and restore

- Use the selected theme for all screens and dialogs.
- Clearly distinguish backup creation, restore preview, conflict resolution and completion.
- Use explicit confirmations for overwrite/merge decisions.
- Never use colour alone to indicate whether data will be replaced.

## 23. Confirmation and error dialogs

- Use consistent action placement.
- Destructive actions must be clearly labelled.
- Show the consequences in plain language.
- Preserve a safe cancel action.
- File-write failures must explain whether the original file remains intact and whether recovery is possible.

## 24. Notifications and widgets

Android controls parts of notification and widget rendering. CHOOM should apply theme identity where the platform allows, while respecting system contrast, dynamic colour restrictions and widget rendering constraints.

- In-app mini-player follows the full theme.
- Notification artwork remains original.
- Notification controls should remain recognizably standard Android media controls.
- Widgets should use simplified versions of the theme palettes and typography.
- Avoid relying on complex blur, animation or unsupported effects in RemoteViews/Glance.
- If Android forces system styling, prioritize clarity and platform compliance over exact visual matching.

---

# PART VI — IMPLEMENTATION GUIDANCE

## 25. Compose design-system structure

Suggested package structure within the single `:app` module:

```text
core/
└── design/
    ├── theme/
    │   ├── ChoomTheme.kt
    │   ├── ThemeId.kt
    │   ├── ThemeState.kt
    │   ├── ThemeTokens.kt
    │   ├── ThemeTransition.kt
    │   ├── Typography.kt
    │   ├── Shapes.kt
    │   ├── Spacing.kt
    │   ├── neo/
    │   │   ├── NeoColors.kt
    │   │   ├── NeoTypography.kt
    │   │   ├── NeoShapes.kt
    │   │   ├── NeoEffects.kt
    │   │   └── NeoTokens.kt
    │   └── cyberpunk/
    │       ├── CyberColors.kt
    │       ├── CyberTypography.kt
    │       ├── CyberShapes.kt
    │       ├── CyberEffects.kt
    │       └── CyberTokens.kt
    └── components/
        ├── ChoomButton.kt
        ├── ChoomCard.kt
        ├── ChoomTrackRow.kt
        ├── ChoomArtwork.kt
        ├── ChoomTextField.kt
        ├── ChoomDialog.kt
        └── ChoomMiniPlayer.kt
```

This is a logical package proposal, not a requirement to create a separate Gradle module.

### 25.1 Token model

Components should consume semantic roles such as:

- `background`
- `surface`
- `surfaceRaised`
- `textPrimary`
- `textSecondary`
- `actionPrimary`
- `actionSecondary`
- `border`
- `borderStrong`
- `divider`
- `selected`
- `focus`
- `success`
- `warning`
- `error`
- `artworkFrame`
- `artworkAmbient`

Do not let a feature screen directly depend on `#FFE347` or `#00E5FF`. It should request a semantic token; the active theme resolves it.

### 25.2 Material 3 relationship

Material 3 can provide foundational semantics and accessibility-aware components, but CHOOM's visual identity must not be reduced to default Material 3 styling.

- Define theme-specific `ColorScheme` values for compatible Material components.
- Override shapes and typography intentionally.
- Build custom CHOOM components where the two identities require different visuals.
- Keep interaction semantics, accessibility semantics and state behaviour shared.
- Do not fork business logic or duplicate screens for each theme.

### 25.3 Theme state flow

Recommended high-level flow:

```text
Settings / Theme Picker
        |
        v
Theme ViewModel
        |
        v
Theme Repository
        |
        +---- DataStore persistence
        |
        v
Application theme state
        |
        v
ChoomTheme(themeId)
        |
        +---- Neo-Brutalism tokens/components
        |
        +---- Cyberpunk tokens/components
```

The selected theme is application-wide state. It must not be stored separately by each screen.

### 25.4 Theme preview

The Settings screen should include preview cards showing:

- A sample background and surface
- Heading and body text
- Primary and secondary buttons
- A sample track row
- Artwork frame treatment
- Selected/playing indicator

Previews should accurately represent the actual theme tokens and components, not static mockups that drift from implementation.

---

# PART VII — ACCESSIBILITY, PERFORMANCE AND TESTING

## 26. Accessibility requirements

- Verify text contrast for all semantic text/background combinations.
- Use icons, labels or shapes in addition to colour for playback, selection, error and warning states.
- Maintain accessible touch targets.
- Support system font scaling.
- Ensure focus indicators are visible in both themes.
- Ensure lyrics remain readable in all states.
- Avoid flashing, strobing and rapid glitch animations.
- Provide reduced-motion behaviour.
- Test with TalkBack and Android accessibility settings.
- Avoid excessive glow that blurs icon edges or text.

## 27. Performance requirements

- Theme switching must not interrupt audio playback.
- Theme switching must not recreate the player or media session.
- Avoid expensive blur/shader work on every list item.
- Use artwork blur/ambient layers only where they add meaningful value.
- Cache derived artwork presentation assets and invalidate them when the artwork changes.
- Avoid continuous animation when the screen is not visible.
- Keep scrolling smooth with large libraries.
- Ensure low-memory devices can fall back to simpler artwork effects.
- Avoid large bitmap copies solely for decorative effects.

## 28. Testing checklist

### Theme correctness

- [ ] Neo-Brutalism tokens resolve correctly.
- [ ] Cyberpunk tokens resolve correctly.
- [ ] All twelve core screens render in both themes.
- [ ] Dialogs, sheets, menus and empty states use the selected theme.
- [ ] System bars and navigation contrast remain acceptable.
- [ ] Theme choice persists after process death and device restart.

### Transition correctness

- [ ] Switching theme does not restart the app.
- [ ] Switching theme does not interrupt playback.
- [ ] Queue, playback position and navigation state remain intact.
- [ ] No flash of the default theme at startup.
- [ ] Rapid repeated theme changes settle to the latest selection.
- [ ] Reduced-motion mode uses a simplified transition.

### Artwork correctness

- [ ] Original artwork remains unchanged.
- [ ] Artwork effects are separate presentation layers.
- [ ] Missing artwork has theme-specific placeholders.
- [ ] Large artwork does not cause excessive memory use.
- [ ] Theme changes update surrounding effects without rewriting artwork.
- [ ] Artwork-derived colours cannot break text contrast.

### Accessibility

- [ ] Text contrast checked.
- [ ] Touch targets checked.
- [ ] Font scaling checked.
- [ ] TalkBack labels checked.
- [ ] Focus and selected states are not colour-only.
- [ ] Lyrics remain legible.
- [ ] No flashing or strobing effects.

### Performance

- [ ] Scrolling remains smooth in both themes.
- [ ] Theme transition does not cause noticeable dropped frames.
- [ ] No playback interruption during theme change.
- [ ] Effects are disabled or simplified on constrained devices where needed.
- [ ] Background animations stop when not visible.

## 29. Acceptance criteria

The theme system is ready when:

1. CHOOM offers exactly two primary visual identities: Neo-Brutalism and Cyberpunk.
2. Both themes have complete, documented semantic token sets.
3. All twelve core screens and supporting flows use the active theme.
4. Theme switching is animated, immediate in effect and requires no restart.
5. Theme selection persists locally through DataStore.
6. The selected theme is applied before the main UI becomes visible.
7. Theme switching does not affect playback, queue, navigation or user-entered data.
8. Album artwork remains original while its surrounding presentation changes by theme.
9. Reduced-motion and accessibility requirements are met.
10. Visual effects remain performant on supported Android devices.
11. No screen uses hardcoded theme-specific colours outside the design system.
12. The two themes remain recognizably different without duplicating feature logic.

---

## 30. Deferred design decisions

The following details can be refined during implementation and visual testing. They are not blockers for the two-theme direction:

- Exact font family selection and font licensing.
- Final icon family and any custom icon assets.
- Exact theme transition choreography after device testing.
- Whether users can adjust accent intensity within either theme.
- Whether artwork-derived ambient colours are enabled by default.
- Exact widget styling permitted by the selected widget implementation.
- Optional texture intensity controls.
- Additional player-layout variants within each theme.

Do not add more primary themes without an explicit product decision. The approved product direction is two complete identities.

---

## 31. Final design lock

**CHOOM has two visual identities:**

- **Neo-Brutalism:** warm off-white canvas, electric yellow, coral, lime and violet highlights; bold typography; thick ink borders; hard offset shadows; geometric patterns and tactile controls.
- **Cyberpunk:** deep black/navy surfaces, cool-white text, cyan primary highlights, magenta secondary highlights and restrained yellow warnings; technical typography; thin borders; controlled neon glow; subtle grids and atmospheric artwork lighting.

**Shared decisions:**

- Same application features, navigation and business logic.
- All twelve core screens support both themes.
- Animated theme switching.
- DataStore persistence.
- Original album artwork preserved with theme-specific surrounding effects.
- Accessibility and performance take priority over decoration.

**Design principle:** Two radically different visual experiences. One dependable local music player.
