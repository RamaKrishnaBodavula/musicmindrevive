# Music Mind — Design System (`design-system.md`)

> **Status:** Approved (v2 — Full-Bleed Listening Room)  
> Single source of truth for **Music Mind** UI tokens, ergonomics, and component rules.  
> Visual reference: [`prototype_v2.html`](prototype_v2.html)

---

## 1. Visual World & Intent

Music Mind feels like a **quiet, modern listening room**: neutral obsidian or gallery-white chrome recedes so **real album photography drives 100% of the color and mood**.

- **Mode:** *Experience* (Spotlight, Album Detail, Lyrics, Vinyl Player) paired with clean *Operate* clarity (Explore, Lists, Settings).
- **Dual Themes (both first-class):**
  - **Obsidian Dark (`#0A0A0C`)** — true deep neutral dark canvas, crisp `#F5F5F7` ink, frosted dark glass surfaces, high-contrast `#F5F5F7` primary pill CTA.
  - **Gallery Light (`#F5F4F1`)** — soft warm gallery-white canvas, deep `#111113` ink, frosted white glass surfaces, high-contrast `#111113` primary pill CTA.
- **Anti-Default Discipline:**
  - **No** muddy brown/amber chrome competing with album artwork.
  - **No** fake CSS/Compose gradients pretending to be album covers.
  - **No** kickers/eyebrows above headings.
  - **No** emoji or Unicode glyphs as UI icons — use Material Rounded vector icons in Compose and crisp inline SVGs in prototypes.
  - **No** hardcoded hex colors or magic spacing literals inside feature screens.

---

## 2. Color Tokens (1:1 with `ui/theme/Color.kt` & `Theme.kt`)

| Material 3 / Semantic Role | Obsidian Dark | Gallery Light | Usage |
| :--- | :--- | :--- | :--- |
| `background` | `#0A0A0C` | `#F5F4F1` | Primary screen canvas |
| `onBackground` | `#F5F5F7` | `#111113` | Primary headlines & body copy (≥ 4.5:1) |
| `surface` | `#16161A` | `#FFFFFF` | Frosted/translucent glass surfaces & nav bar |
| `onSurface` | `#F5F5F7` | `#111113` | Text/icons on surfaces |
| `surfaceVariant` | `#222228` | `#E8E6E1` | Genre pills, subtle chips, empty cover slots |
| `onSurfaceVariant` | `#A6A6AE` | `#5C5C63` | Secondary metadata, artists, durations (≥ 4.5:1) |
| `primary` | `#F5F5F7` | `#111113` | High-contrast primary CTA (`Listen`, `Save`) |
| `onPrimary` | `#0A0A0C` | `#F5F4F1` | Text & icons on `primary` |
| `primaryContainer` | `#2A2A31` | `#E4E2DD` | Selected nav/chip container |
| `onPrimaryContainer` | `#F5F5F7` | `#111113` | Content on `primaryContainer` |
| `outline` | `#3A3A42` | `#CBC8C2` | Focused inputs & subtle borders |
| `outlineVariant` | `#26262C` | `#E2E0DB` | Hairline row dividers (`1dp`) |
| `error` | `#FF6961` | `#B3261E` | Error / destructive feedback |
| `onError` | `#1F0504` | `#FFFFFF` | Text on error surface |

### Atmospheric Cover-Art Wash Rule
When `dynamicArtworkTintEnabled` is on, sample/layer a blurred cover-art wash behind the upper hero and overlays (`~38–44%` opacity in Dark, `~22–28%` opacity in Light), dissolving smoothly into `background` so typography stays crisp and readable.

---

## 3. Spacing, Radii & Touch Tokens (`ui/theme/Tokens.kt`)

Strict **4dp / 8dp** rhythm exposed via `MusicMindTheme.spacing`, `MusicMindTheme.radius`, and `MusicMindTheme.touch`.

| Token | Value | Usage |
| :--- | :--- | :--- |
| `Spacing.xxs` | `4.dp` | Tight title-to-subtitle coupling |
| `Spacing.xs` | `8.dp` | Chip gaps, minimum gap between touch targets |
| `Spacing.sm` | `12.dp` | Icon-to-text gap, grid gutter |
| `Spacing.md` | `16.dp` | Standard card/sheet padding |
| `Spacing.lg` | `20.dp` | Screen horizontal margin |
| `Spacing.xl` | `24.dp` | Section separation |
| `Spacing.xxl` | `32.dp` | Major vertical breathing room |

| Token | Value | Usage |
| :--- | :--- | :--- |
| `Radius.control` | `14.dp` | Search inputs, mini sleeves |
| `Radius.card` | `16.dp` | Frosted Liner Notes & settings panels |
| `Radius.coverHero` | `20.dp` | Explore tiles & album detail cover |
| `Radius.pill` | `999.dp` | Action pills (`Listen`, `Save`, `Skip`) & genre chips |

| Token | Value | Rule |
| :--- | :--- | :--- |
| `TouchTarget.min` | `48.dp` | Minimum interactive target size |
| `TouchTarget.listRowMin` | `56.dp` | Minimum height for list & settings rows |
| `TouchTarget.primaryButtonHeight` | `50.dp` | Thumb-zone primary pill actions |
| `TouchTarget.gap` | `8.dp` | Minimum spacing between adjacent controls |

---

## 4. Typography (`ui/theme/Type.kt`)

Clean modern grotesque sans-serif (`FontFamily.SansSerif`, ready to swap for bundled `Inter` / `SF Pro`-inspired variable font) with tight display tracking and generous line-height:

| Role | Weight | Size / Line Height | Tracking | Usage |
| :--- | :--- | :--- | :--- | :--- |
| `displaySmall` | Bold | `34.sp / 38.sp` | `-0.8.sp` | Full-bleed Spotlight & tab titles |
| `headlineMedium` | Bold | `26.sp / 32.sp` | `-0.5.sp` | Album/Artist detail headings |
| `titleLarge` | SemiBold | `20.sp / 26.sp` | `-0.2.sp` | Section headings, crate titles |
| `titleMedium` | SemiBold | `16.sp / 22.sp` | `0.sp` | Subtitles, row titles |
| `bodyLarge` | Normal | `16.sp / 24.sp` | `0.sp` | Editorial prose & lyrics |
| `bodyMedium` | Normal | `14.sp / 20.sp` | `0.sp` | Supporting metadata & notes |
| `labelLarge` | SemiBold | `14.sp / 20.sp` | `0.sp` | Pill CTA buttons |
| `labelSmall` | Medium | `12.sp / 16.sp` | `0.2.sp` | Chips, timestamps, captions (min `12.sp`) |

---

## 5. Signature v2 Screen Patterns

- **Spotlight:** Full-bleed edge-to-edge album photograph filling top ~50% of screen → seamless bottom dissolve into `background` → bold title/artist/year → thumb-zone action row (`Listen` high-contrast pill, `Save` frosted pill, `Skip` circular icon pill) → genre chips → frosted **About the album** panel → horizontal **More in rotation** sleeve strip.
- **Explore:** Translucent search bar + **2-column visual square cover grid** with bottom dark vignette for titles + clean empty search state.
- **Lists:** **Stacked peeking record sleeves** per crate inside frosted panels + quick create FAB.
- **Settings:** Grouped translucent surfaces (`Appearance`, `Experience` toggles, `About`).
- **Mini-Player & Vinyl Player:** Docked floating glass mini-player above the translucent bottom navigation bar; expanding opens a full-bleed blurred **Now Spinning** turntable with real cover art on the spinning label.
