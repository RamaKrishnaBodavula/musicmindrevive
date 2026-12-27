# Music Mind — Figma Design System & Screen Blueprint

> **Goal:** Lock the visual direction and component tokens in Figma so Jetpack Compose (`ui/theme/`) mirrors the design 1:1.

````carousel
![Spotlight — Vinyl Lounge Dark](/home/antigravity/.gemini/jetski/brain/v1/default/jetski_remote_agents_3p_devbox/a53c8278-081f-4b3f-9815-1ff10094a61c/spotlight_vinyl_dark_1798384877952.jpg)
<!-- slide -->
![Spotlight — Editorial Paper Light](/home/antigravity/.gemini/jetski/brain/v1/default/jetski_remote_agents_3p_devbox/a53c8278-081f-4b3f-9815-1ff10094a61c/spotlight_editorial_light_1798384904639.jpg)
<!-- slide -->
![Solo Vinyl Player — Vinyl Lounge Dark](/home/antigravity/.gemini/jetski/brain/v1/default/jetski_remote_agents_3p_devbox/a53c8278-081f-4b3f-9815-1ff10094a61c/vinyl_player_dark_1798384873032.jpg)
````

---

## 1. Figma File Structure (Recommended Pages)
1. `01 · Foundations` — Color Variables (`Dark Vinyl` / `Light Editorial`), Typography, Spacing, Radii, Elevation
2. `02 · Components` — Buttons, Chips, Nav Bar, Album Card, Editorial Callout, Track Row, Vinyl Disc, Mini-Player
3. `03 · Phase 1 Flows` — `Spotlight`, `Album Detail`, `Credits Sheet`, `Lyrics Viewer`, `Explore`, `Lists`, `Settings`, `Vinyl Player`
4. `04 · Prototypes` — Clickable tab switching, Skip transition, Save sheet, Cover → Album Detail shared-element feel
5. `05 · Archive / Later` — Phase 2 Crate Builder & Phase 3 Vinyl Cafe concepts

**Frame baseline:** Android `412 × 915` (Material 3 standard phone width), 20px horizontal page margins, 8pt spacing grid (4pt fine adjustments).

---

## 2. Color Variables (1:1 with `Color.kt`)

Create a Figma Variable Collection called **`Color`** with two modes: **`Vinyl Dark`** and **`Editorial Light`**.

| Token | Vinyl Dark | Editorial Light | Usage |
| :--- | :--- | :--- | :--- |
| `bg/canvas` | `#14110F` | `#FAF7F2` | Screen background (base behind artwork tint) |
| `bg/surface` | `#1E1A17` | `#FFFFFF` | Editorial cards, bottom sheets, list items |
| `bg/surfaceVariant` | `#2B2520` | `#EDE6DA` | Genre chips, input fields, album placeholders |
| `text/primary` | `#F5EFE6` | `#1D1916` | Headlines, album titles, primary copy |
| `text/secondary` | `#C4B8A8` | `#63584E` | Artist names, years, metadata, notes |
| `accent/primary` | `#D99B52` | `#9A5B1F` | Primary CTAs, active tab indicator, turntable needle accent |
| `accent/onPrimary` | `#281705` | `#FFF8F1` | Text/icons on primary buttons |
| `border/subtle` | `#473E36` | `#D6CCBF` | Outlined buttons, hairline dividers |

### Artwork-Driven Dynamic Tint Rule
On `Spotlight`, `Album Detail`, and `Vinyl Player`:
- Extract the **dominant muted** color from the album cover.
- Place a radial/vertical gradient from **dominant color at 28–35% opacity** (behind the cover hero) fading smoothly to `bg/canvas` at 100%.
- Keep text always on `text/primary` / `text/secondary` with ≥ 4.5:1 contrast.

---

## 3. Importable Design Tokens JSON (Tokens Studio / Variables)

```json
{
  "color": {
    "dark": {
      "canvas": { "value": "#14110F" },
      "surface": { "value": "#1E1A17" },
      "surfaceVariant": { "value": "#2B2520" },
      "textPrimary": { "value": "#F5EFE6" },
      "textSecondary": { "value": "#C4B8A8" },
      "accent": { "value": "#D99B52" },
      "onAccent": { "value": "#281705" },
      "outline": { "value": "#473E36" }
    },
    "light": {
      "canvas": { "value": "#FAF7F2" },
      "surface": { "value": "#FFFFFF" },
      "surfaceVariant": { "value": "#EDE6DA" },
      "textPrimary": { "value": "#1D1916" },
      "textSecondary": { "value": "#63584E" },
      "accent": { "value": "#9A5B1F" },
      "onAccent": { "value": "#FFF8F1" },
      "outline": { "value": "#D6CCBF" }
    }
  },
  "radius": {
    "chip": { "value": "999px" },
    "button": { "value": "14px" },
    "card": { "value": "16px" },
    "coverHero": { "value": "20px" },
    "sheet": { "value": "28px" }
  },
  "space": {
    "xs": { "value": "4px" },
    "sm": { "value": "8px" },
    "md": { "value": "12px" },
    "lg": { "value": "16px" },
    "xl": { "value": "20px" },
    "2xl": { "value": "28px" }
  }
}
```

---

## 4. Typography (Google Fonts Pairing)

Pair an expressive editorial serif with a clean neo-grotesque sans-serif (both free on Google Fonts and easy to bundle in Compose `res/font/`):

- **Display / Editorial Serif:** **`Fraunces`** (or `Instrument Serif` / `Playfair Display`)
- **UI / Metadata Sans:** **`Inter`** (or `DM Sans`)

| Text Style | Font | Weight | Size / Line Height | Tracking | Usage |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Display Small` | Fraunces | SemiBold | 32 / 38 | -0.5% | Album hero title, tab headings |
| `Headline Medium` | Fraunces | Medium | 26 / 32 | -0.2% | Section headers, artist name |
| `Title Large` | Fraunces | Medium | 20 / 26 | 0% | List & card titles |
| `Title Medium` | Inter | SemiBold | 16 / 22 | 0% | Artist subtitle, card headers |
| `Body Large` | Inter | Regular | 15 / 22 | 0% | Editorial blurb, lyrics lines |
| `Body Medium` | Inter | Regular | 14 / 20 | 0% | Secondary descriptions, credits |
| `Label Large` | Inter | Medium | 13 / 18 | +0.2% | Button labels, counts |
| `Label Small` | Inter | Medium | 11 / 16 | +0.4% | Eyebrow (`TODAY'S SPOTLIGHT`), genre chips |

---

## 5. Core Components to Build in Figma

1. **Bottom Navigation Bar** — 4 tabs: `Spotlight`, `Explore`, `Lists`, `Settings` (with optional slim floating **Mini-Player** docked just above when a local track is loaded).
2. **Artwork Hero** — `1:1` square, `20px` radius, subtle ambient shadow + soft tinted glow behind.
3. **Action Row** — Primary pill/rounded button (`Save`), Secondary outlined button (`Skip`), Icon button (`Listen / Share`).
4. **Genre Chip** — `999px` pill, `bg/surfaceVariant`, `12px × 6px` padding, `Label Small`.
5. **Editorial Card** — `16px` radius, `bg/surface`, `16px` padding, optional subtle `1px` `border/subtle`.
6. **Track Row** — Track number (`tabular-nums`), title, subtle duration, optional lyrics badge/icon.
7. **Vinyl Disc & Tonearm** — Concentric subtle groove rings, centered `1:1` circular album art label, minimalist brass/amber tonearm pivoted from top-right.

---

## 6. Screen-by-Screen Layout Blueprint

### A. Spotlight (Home Tab)
- **Top:** Eyebrow `TODAY'S SPOTLIGHT` (`accent/primary`, uppercase) + subtle date (`DEC 27`).
- **Hero:** Full-width `1:1` album cover (`20px` radius) floating over dynamic artwork-tinted gradient.
- **Identity:** Album title (`Display Small`), `Artist · Year` (`Title Medium`, `text/secondary`), horizontal wrap of genre chips.
- **Primary Actions:** `Save` (filled amber), `Skip` (outlined), `Open in Streaming` icon button.
- **Editorial Scroll Below:**
  - *About the Album* card (curator note + editorial summary)
  - *About the Artist* preview card (tappable → `Artist Detail`)
  - Quick links row: `Tracklist & Credits` · `Share / Threads`

### B. Album Detail
- Collapsing top cover hero with back button + Save + Streaming redirect menu.
- Metadata header + genre chips + *About the Album* expandable text.
- **Tracklist** (tap track → `Lyrics Viewer`).
- **Full Credits** button → opens modal bottom sheet grouped by `Production`, `Writing`, `Performance`, `Engineering`, `Artwork`.
- *Explore Artist* card at bottom.

### C. Lyrics Viewer (Full-Screen Modal)
- Soft artwork-tinted backdrop, centered track title + artist at top, close icon.
- Generous vertical line spacing (`Body Large` or `Title Large` serif for editorial warmth).
- Subtle toggle if synced lyrics are available.

### D. Explore
- Screen title (`Explore`) + rounded search bar (`Albums, songs, artists`).
- Quick genre filter chips row.
- Editorial card grid/list for matching albums, artists, and tracks.

### E. Lists ("Crates")
- Screen title + Floating Action Button (`+ New List`).
- Pinned **Saved** list at top (distinct subtle accent border or icon).
- Custom lists below showing cover mosaic thumbnail (2×2 mini covers), list name, short description, and album count.

### F. Vinyl Player (Expandable Sheet)
- Drag handle + *Now Spinning* eyebrow + room/solo badge (future Phase 3 hook).
- Large rotating circular vinyl disc with album cover as the center label + animated tonearm.
- Track title, artist, album, thin brass scrubber bar, elapsed/remaining timestamps.
- Tactile Play/Pause, Previous, Next, File Picker icon, and optional subtle **Crackle** toggle.

### G. Settings
- **Appearance:** 3-way segmented chips (`Vinyl Dark` / `Editorial Light` / `System`).
- **Experience:** `Artwork tinting` toggle, `Vinyl crackle` toggle, `Preferred streaming app` selector.
- **Data & Info:** `Refresh seed catalog`, `Clear local cache`, `About Music Mind & Credits`.
