# Music Mind — Design System (`design-system.md`)

> Single source of truth for **Music Mind** UI tokens, ergonomics, and component rules.  
> Derived from our installed skills in `.agents/skills/`: `ui-ux-pro-max`, `impeccable`, and `mobile-design`.

---

## 1. Visual Direction & Intent

Music Mind feels like **handling a well-loved record sleeve in a quiet room** — calm, editorial, human-first, and unhurried.

- **Mode:** *Experience* (Spotlight, Album Detail, Lyrics, Vinyl Player) paired with *Operate* restraint (Explore, Lists, Settings).
- **Dual Themes (both first-class):**
  - **Vinyl Dark** — Warm espresso-charcoal OLED-friendly surfaces, bone-white ink, muted brushed brass accent.
  - **Editorial Light** — Warm archival paper canvas, deep espresso ink, burnt amber accent.
- **Anti-Default Discipline (`impeccable` craft floor):**
  - **No** kickers/eyebrows above headings (`TODAY'S SPOTLIGHT`, etc.) — let scale, weight, and whitespace lead.
  - **No** repetitive card grids or nested cards. Use open layouts, typographic rhythm, and `1dp` hairline dividers.
  - **No** one-sided colored accent bars on rounded boxes.
  - **No** emoji or Unicode glyphs as UI icons — use Material Rounded vector icons (Compose) / crisp single-stroke SVGs (prototype).
  - **No** hardcoded hex colors, magic padding numbers, or font sizes inside feature screens.

---

## 2. Color Tokens (1:1 with `ui/theme/Color.kt` & `Theme.kt`)

All UI reads strictly from `MaterialTheme.colorScheme` (never raw `Color(0x...)` inside screens).

| Material 3 Role | Vinyl Dark | Editorial Light | Usage |
| :--- | :--- | :--- | :--- |
| `background` | `#12100E` | `#F8F4ED` | Primary screen canvas |
| `onBackground` | `#F4EDE2` | `#1C1814` | Primary headlines & body copy (≥ 4.5:1) |
| `surface` | `#1A1613` | `#FFFCF7` | Bottom navigation bar, modal sheets, inputs |
| `onSurface` | `#F4EDE2` | `#1C1814` | Primary text on surfaces |
| `surfaceVariant` | `#26211D` | `#ECE5D9` | Chips, subtle fills, sleeve placeholders |
| `onSurfaceVariant` | `#BEB2A2` | `#5F554B` | Secondary metadata, artists, durations (≥ 4.5:1) |
| `primary` | `#D89A52` | `#8F511A` | Primary actions (`Save`), active tab, highlights |
| `onPrimary` | `#241404` | `#FFF9F2` | Text & icons on `primary` |
| `primaryContainer` | `#3A2815` | `#F2DEC6` | Active navigation pill, subtle selected state |
| `onPrimaryContainer` | `#F5D8B3` | `#3B2007` | Text/icon on `primaryContainer` |
| `outline` | `#4A4037` | `#C7BCB0` | Outlined buttons & focused inputs |
| `outlineVariant` | `#2E2722` | `#E1D9CD` | Hairline section & row dividers (`1dp`) |
| `error` | `#F2B8B5` | `#B3261E` | Destructive/error feedback |
| `onError` | `#601410` | `#FFFFFF` | Text on error surface |

### Artwork-Driven Dynamic Tint Rule
When enabled in Settings, extract the dominant muted color from the album cover and blend softly behind the hero sleeve (`<= 28%` opacity in Dark, `<= 16%` in Light) fading cleanly to `background`. Never compromise text contrast.

---

## 3. Spacing, Radii & Touch Tokens (`ui/theme/Tokens.kt`)

Strict **4dp / 8dp** spatial rhythm accessed via `MusicMindTheme.spacing`, `MusicMindTheme.radius`, and `MusicMindTheme.touch`.

| Token | Value | Usage |
| :--- | :--- | :--- |
| `Spacing.xxs` | `4.dp` | Tight label-to-subtitle coupling |
| `Spacing.xs` | `8.dp` | Gap between adjacent touch targets & chips |
| `Spacing.sm` | `12.dp` | Icon-to-text gap, compact row spacing |
| `Spacing.md` | `16.dp` | Standard horizontal section padding & vertical item padding |
| `Spacing.lg` | `20.dp` | Primary screen horizontal safe margin |
| `Spacing.xl` | `24.dp` | Separation between distinct sections |
| `Spacing.xxl` | `32.dp` | Major editorial breathing room above headings |

| Token | Value | Usage |
| :--- | :--- | :--- |
| `Radius.chip` | `999.dp` | Genre tags & pill controls |
| `Radius.control` | `14.dp` | Buttons & search input |
| `Radius.card` | `16.dp` | Rare contained surfaces (dialogs/sheets/artwork thumbnails) |
| `Radius.coverHero` | `20.dp` | Primary Spotlight & Album Detail sleeve |

| Token | Value | Rule |
| :--- | :--- | :--- |
| `TouchTarget.min` | `48.dp` | Android Material 3 minimum (`>= 44pt` iOS) for every interactive element |
| `TouchTarget.listRowMin` | `56.dp` | Minimum height for list & settings rows |
| `TouchTarget.primaryButtonHeight` | `50.dp` | Primary thumb-zone CTAs (`Save`, `Skip`) |
| `TouchTarget.gap` | `8.dp` | Minimum spacing between adjacent tappable controls |

---

## 4. Typography Scale (`ui/theme/Type.kt`)

Expressive serif headings paired with clean, legible sans-serif body & UI controls. All sizes use `sp` so Android font scaling works cleanly.

| Role | Family | Weight | Size / Line Height | Tracking | Usage |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `displaySmall` | Serif | SemiBold | `32.sp / 38.sp` | `-0.5.sp` | Album hero & tab titles |
| `headlineMedium` | Serif | Medium | `26.sp / 32.sp` | `-0.2.sp` | Artist & detail headings |
| `titleLarge` | Serif | Medium | `20.sp / 26.sp` | `0.sp` | Editorial row & section titles |
| `titleMedium` | Sans | SemiBold | `16.sp / 22.sp` | `0.sp` | Artist subtitle, list titles |
| `bodyLarge` | Sans | Normal | `16.sp / 24.sp` | `0.sp` | Primary editorial prose & lyrics |
| `bodyMedium` | Sans | Normal | `14.sp / 20.sp` | `0.15.sp` | Supporting metadata & descriptions |
| `labelLarge` | Sans | Medium | `14.sp / 20.sp` | `0.1.sp` | Buttons, row counts, actions |
| `labelSmall` | Sans | Medium | `12.sp / 16.sp` | `0.3.sp` | Genre tags & timestamps (min floor `12sp`) |

---

## 5. Mobile Ergonomics & Layout Rules

1. **Edge-to-Edge & Safe Areas:** Use `Scaffold` `contentWindowInsets = WindowInsets.safeDrawing` (or `navigationBarsPadding()` / `statusBarsPadding()` on overlays) so controls never collide with status bar, camera cutout, or gesture bar.
2. **Thumb Zone:** Primary actions (`Save`, `Skip`, bottom navigation tabs, `New List` FAB) sit within the lower comfortable reach area. Back navigation sits cleanly top-left with `48.dp` target.
3. **One Primary Focus Per Screen:** Spotlight leads with cover art + title + metadata + `Save`/`Skip`. Everything deeper unfolds cleanly below with hairline dividers.
4. **All UI States Designed:** Loading, Empty (with clear recovery CTA), Populated, Error (with retry action), Offline-cached.
5. **Accessibility:** Contrast `>= 4.5:1` for body/muted text, descriptive `contentDescription` on all icon buttons, `null` for decorative icons, `maxLines` + ellipsis safety on titles.
6. **List Performance:** Use `LazyColumn` with stable `key = { it.id }`, never `Column` with `forEach` for unbounded collections.

---

## 6. Audit Summary (Before → After)

| Area | Before (Audit Finding) | After (Refactored) |
| :--- | :--- | :--- |
| **Eyebrows / Kickers** | `TODAY'S SPOTLIGHT` label above hero | Removed; album artwork, scale, and title lead cleanly |
| **Card Repetition** | Every screen wrapped rows in boxed `Card`s | Open editorial layout with `1dp` `outlineVariant` hairline dividers |
| **Magic Numbers** | Hardcoded `20.dp`, `16.dp`, `12.dp`, `8.dp`, `100.dp` | Centralized `Spacing`, `Radius`, `TouchTarget` via `MusicMindTheme` |
| **Missing Color Roles** | No `primaryContainer`, `outlineVariant`, `error` | Full M3 semantic roles across Dark & Light schemes |
| **Touch Targets** | Implicit heights, `Spacer(padding(start = 6.dp))` | Explicit `heightIn(min = 48.dp / 50.dp / 56.dp)`, `>= 8.dp` gaps |
| **Min Text Size** | `11.sp` on `labelSmall` chips | Raised floor to `12.sp` for readability |
| **Icons (Prototype)** | Unicode glyphs (`✦`, `◎`, `☰`, `⚙`, `↻`) | Crisp single-stroke inline SVG icons (and Material Rounded in Compose) |
| **Empty & Search States** | Blank screen when search finds 0 albums | Clear empty state + one-tap "Clear search" recovery |
| **Settings Rows** | 3 stacked boxed cards, non-tappable labels | Full-row tappable `>= 56.dp` sections separated by hairlines |
| **Bottom Nav & Safe Areas** | Default insets | Explicit `WindowInsets.safeDrawing` & themed `NavigationBar` colors |
