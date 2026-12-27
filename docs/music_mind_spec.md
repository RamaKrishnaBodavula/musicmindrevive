# Music Mind — PRD & Technical Specification

> **Status:** Planning Complete (Ready for Figma & Repo Setup)  
> **Working Title:** Music Mind  
> **Platform:** Native Android (Kotlin + Jetpack Compose)  
> **Distribution:** GitHub Releases (portfolio), Play Store–ready structure  
> **Future Blueprint:** Movies and Books will ship as separate apps reusing the same core concept and architectural pattern.

---

## 1. Product Vision & Principles

**Music Mind** is a human-first music recommendation and discovery app designed for like-minded listeners to slow down and spend real time with albums.

- **Human touch first:** Editorial storytelling, liner-note warmth, and curated picks stay front and center. Any future on-device AI works quietly behind the scenes — never marketed as a gimmick.
- **UI craft as the primary focus:** Artwork is the hero. Every screen should feel like holding a vinyl sleeve or reading an editorial music magazine, not browsing a generic CRUD app.
- **Offline-first & frictionless:** Phase 1 runs completely locally with no login wall.

---

## 2. Locked Baseline & Tech Stack

| Area | Decision |
| :--- | :--- |
| **Platform** | Native Android (Kotlin + Jetpack Compose) |
| **SDKs** | `minSdk = 33`, `targetSdk = latest` |
| **Build Config** | Gradle Version Catalog (`libs.versions.toml`), `dev` & `prod` build flavors |
| **Architecture** | Pragmatic Clean Architecture, Single Activity + Type-safe Compose Navigation, UDF (`UiState` + `StateFlow`) |
| **Structure** | Package-by-feature inside `:app` (split into modules only if scope warrants) |
| **DI** | Manual DI (`AppContainer` + constructor injection) |
| **Networking** | **Retrofit** + `kotlinx.serialization` + OkHttp |
| **Local Storage** | **Room** (offline cache, lists, history) + **DataStore** (user preferences) |
| **Images** | **Coil** |
| **Audio Playback** | **Media3 / ExoPlayer** (local files for solo Vinyl Player) |
| **Observability** | **Firebase Crashlytics** |
| **Design** | **Figma** with Material 3 variables & tokens |
| **Docs & QA** | **Notion** (PRD, flows, manual QA) + `/docs` in Git (ADRs, README) + automated tests |
| **CI & Quality** | GitHub Actions (build, unit tests, `ktlint` / `detekt`) |
| **Git Workflow** | Protected `main`, short-lived `feat/*` & `fix/*` branches, PRs, Conventional Commits |

---

## 3. Architecture & Package Structure

```text
com.raincoatmouse.musicmind/
├── di/                     # AppContainer, manual factory wiring
├── ui/
│   ├── theme/              # Warm Dark & Crisp Light M3 themes, dynamic tinting, typography
│   ├── components/         # Shared editorial UI (ArtworkHero, GenreChip, VinylDisc, etc.)
│   └── navigation/         # Type-safe NavHost, bottom bar routes
├── core/
│   ├── network/            # Retrofit clients, rate-limiter interceptor (MusicBrainz 1 req/s)
│   ├── database/           # Room DB, DAOs, entities, type converters
│   ├── datastore/          # Preferences DataStore wrapper & models
│   ├── player/             # Media3 controller, local file metadata reader
│   └── common/             # Result wrapper, dispatchers, date/format helpers
├── feature/
│   ├── spotlight/          # Daily album recommendation & editorial hero
│   ├── album/              # Album detail, tracklist, credits, lyrics, streaming links
│   ├── artist/             # Artist bio, discography, similar artists
│   ├── explore/            # Search (albums, songs, artists) & browse
│   ├── lists/              # Saved list + custom lists ("Crates") & Phase 2 Crate Builder
│   ├── player/             # Solo Vinyl Player (Phase 1) & Vinyl Cafe rooms (Phase 3)
│   └── settings/           # Theme, preferred streaming app, spotlight prefs, About
└── domain/                 # Shared domain models, repository interfaces (skip trivial UseCases)
```

> **Note on Clean Architecture:** Keep clear separation between `ui`, `domain`, and `data`. Skip pass-through `UseCase` classes for simple 1:1 repository calls; introduce them only when combining multiple sources or encoding non-trivial logic (e.g., daily Spotlight selection, composite album enrichment, Crate Builder scoring).

---

## 4. Design Direction (Figma)

- **Dual Themes:**
  - **Warm Dark ("Vinyl Lounge"):** Deep charcoal/espresso surfaces, warm off-white text, subtle amber/brass accents.
  - **Crisp Light ("Editorial Paper"):** Off-white paper canvas, rich ink typography, generous whitespace.
- **Artwork-Driven Dynamic Tinting:** Extract dominant/muted palette colors from the active album cover to softly tint backgrounds, gradients, and highlights on `Spotlight`, `Album Detail`, and `Vinyl Player`.
- **Typography:** Characterful serif/display font for album & editorial headlines paired with a clean sans-serif for metadata, credits, and lyrics.
- **Motion & Tactility:**
  - Shared-element transitions from cover art cards into `Album Detail`.
  - Smooth skip gesture/transition on `Spotlight`.
  - Rotating vinyl disc, tonearm engagement animation, and subtle haptics in the `Vinyl Player`.

---

## 5. Navigation & Screen Map

### Primary Bottom Navigation (4 Tabs)
1. **Spotlight** — Today's curated album recommendation.
   - Cover art hero + dynamic tint backdrop
   - Primary actions: **Skip**, **Save to List**, **Open in Streaming / Thread**
   - Editorial sections: *About the Album*, *About the Artist*, *Genres / Tags*
   - Quick jump to full tracklist, credits, lyrics, and artist page
2. **Explore** — Discovery & search.
   - Unified search across **Albums**, **Songs**, and **Artists**
   - Browse by genre/tag or recently viewed/curated picks
3. **Lists** — Personal collections ("Crates").
   - Default **Saved** list + user-created custom lists (create, rename, reorder, delete)
   - *(Phase 2)* **Auto-Create List / Crate Builder** based on mood, era, genre, and vibe choices
4. **Settings** — App preferences & info.
   - Theme mode (System / Vinyl Lounge Dark / Editorial Light)
   - Preferred streaming service for redirects
   - Spotlight preferences & local cache management
   - About, open-source credits, version info

### Secondary / Modal Screens
- **Album Detail** — Full editorial view: cover hero, about, artist summary, genres, streaming/social redirects, tracklist, credits link, notes.
- **Lyrics Viewer** — Full-screen distraction-free plain (and synced when available) lyrics for a selected track.
- **Album Credits Sheet** — Grouped credits (production, writing, performance, engineering, artwork).
- **Artist Detail** — Bio, tags, key albums, similar artists.
- **Vinyl Player** — Mini-player bar + expandable turntable UI for playing local audio files (MP3/FLAC/M4A/etc.).
- ***(Phase 3)* Vinyl Cafe Room** — Shared listen-together room with friend invites, same-song verification, synced playback state, and light reactions.

---

## 6. Data Sources & API Matrix

A **Composite Repository** merges these sources and caches results in Room to stay fast, offline-ready, and respectful of rate limits.

| Purpose | Source | Auth / Limits | Notes |
| :--- | :--- | :--- | :--- |
| **Curated Spotlight Seed** | Remote static JSON (GitHub) + bundled local fallback | None | Lets you update recommendations without shipping an APK. |
| **Albums, Tracks, Artists, Credits** | [MusicBrainz API](https://musicbrainz.org/doc/MusicBrainz_API) | No key; ~1 req/s, requires custom `User-Agent` | Enforce rate limit via OkHttp interceptor + aggressive Room caching. |
| **High-Res Cover Art** | [Cover Art Archive](https://coverartarchive.org/) | No key | Pairs directly with MusicBrainz Release/Release-Group IDs. |
| **Artist Bio, Tags, Similar Artists** | [Last.fm API](https://www.last.fm/api) | Free API key | Store key outside Git (`local.properties` / BuildConfig). |
| **Album "About" Summary** | Wikipedia / Wikidata REST API | No key | Provides human-written editorial summaries. |
| **Lyrics (Plain & Synced)** | [LRCLIB](https://lrclib.net/) | No key | Open-source lyrics lookup by track, artist, album, and duration. |
| **Streaming Redirects** | [Odesli / Songlink](https://odesli.co/) | Free tier / public endpoint | Resolves one release/track into Spotify, Apple Music, YouTube Music, Tidal, etc. |

### Seed Catalog JSON Sketch (Remote + Fallback)
```json
{
  "version": 1,
  "updatedAt": "2026-12-27",
  "albums": [
    {
      "id": "mbid-release-group-id",
      "title": "Kind of Blue",
      "artist": "Miles Davis",
      "year": 1959,
      "tags": ["jazz", "modal", "late-night"],
      "curatorNote": "Optional short human note on why this belongs in Spotlight.",
      "streamingUrl": "https://..."
    }
  ]
}
```

---

## 7. Core Domain Models

Designed cleanly so the **vertical-agnostic shell** (`Spotlight`, `Collection`, `Creator`, `Item`) maps easily to separate Movies and Books apps later.

| Domain Model | Key Fields |
| :--- | :--- |
| **`Album`** | `id` (MBID), `title`, `artistId`, `artistName`, `releaseYear`, `coverUrl`, `about`, `genres`, `curatorNote`, `tracks`, `credits`, `streamingLinks`, `lastFetchedAt` |
| **`Artist`** | `id` (MBID), `name`, `bio`, `imageUrl`, `genres`, `similarArtists`, `topAlbums` |
| **`Track`** | `id`, `albumId`, `number`, `title`, `durationMs`, `hasLyrics` |
| **`Credit`** | `role` (Producer, Vocals, Engineer, etc.), `personName`, `artistId?` |
| **`Lyrics`** | `trackId`, `plainLyrics?`, `syncedLyrics?`, `source` |
| **`StreamingLink`** | `platform` (`SPOTIFY`, `APPLE_MUSIC`, `YOUTUBE_MUSIC`, `TIDAL`, `BANDCAMP`), `url` |
| **`SpotlightEntry`** | `dateKey`, `albumId`, `status` (`ACTIVE`, `SKIPPED`, `SAVED`) |
| **`UserList`** ("Crate") | `id`, `name`, `description`, `isDefault`, `createdAt`, `updatedAt`, `itemCount` |
| **`UserListItem`** | `listId`, `albumId`, `position`, `addedAt`, `personalNote?` |
| **`LocalTrack`** | `contentUri`, `title`, `artist`, `album`, `durationMs`, `albumArtUri?`, `fingerprint?` (Phase 3) |

---

## 8. Local Persistence Outline

### Room Database (`MusicMindDatabase`)
- `albums` — Cached album metadata, editorial blurb, cover URL, `lastFetchedAt`.
- `artists` — Cached artist bios & metadata.
- `tracks` — Tracks linked to `albums.id`.
- `credits` — Credits linked to `albums.id`.
- `lyrics` — Cached lyrics linked to `tracks.id`.
- `streaming_links` — Platform redirect links linked to `albums.id`.
- `spotlight_history` — Tracks daily picks and skipped albums so Spotlight doesn't repeat too soon.
- `seed_albums` — Cached copy of the latest remote seed JSON.
- `user_lists` & `user_list_items` — Saved & custom lists (many-to-many with ordering).

### DataStore (`UserPreferences`)
- `themeMode`: `SYSTEM` | `DARK_VINYL` | `LIGHT_EDITORIAL`
- `preferredStreamingPlatform`: `SPOTIFY` | `APPLE_MUSIC` | `YOUTUBE_MUSIC` | `TIDAL` | `ASK`
- `dynamicArtworkTintEnabled`: `Boolean`
- `lastSpotlightDate`: `String` (`YYYY-MM-DD`)
- `vinylCrackleEnabled`: `Boolean` *(optional fun toggle)*

---

## 9. Phased Roadmap

### Phase 1 — Editorial Core + Solo Vinyl Player (No Backend)
- [ ] Project setup: Version Catalog, `dev`/`prod` flavors, `ktlint`/`detekt`, GitHub Actions, Crashlytics
- [ ] Figma tokens → Compose theme (Warm Dark + Crisp Light + dynamic palette tinting)
- [ ] Seed catalog loader (remote GitHub JSON + bundled asset fallback)
- [ ] Retrofit clients + MusicBrainz rate-limit interceptor + Room cache
- [ ] **Spotlight** tab (daily pick, skip, save, streaming/social redirect, editorial layout)
- [ ] **Album Detail** (about, artist, genres, tracklist, credits sheet, lyrics viewer)
- [ ] **Artist Detail** screen
- [ ] **Explore** tab (search albums, tracks, artists)
- [ ] **Lists** tab (Saved default list + create/edit/delete custom lists)
- [ ] **Solo Vinyl Player** (Media3 local file playback + animated Compose turntable UI)
- [ ] **Settings** tab (DataStore prefs, cache clear, About)
- [ ] Unit tests (repositories, Spotlight selector, list logic) + Compose UI smoke tests
- [ ] GitHub Release APK (`v0.1.0` / `v1.0.0`)

### Phase 2 — Smart Discovery & Quiet On-Device AI
- [ ] Rule-based **Crate Builder** (auto-create lists from mood, era, genre, energy, length)
- [ ] Local taste profile from saved/skipped albums & ratings
- [ ] Subtle on-device AI integration (e.g., Gemini Nano / AICore where supported) with deterministic fallback for universal support

### Phase 3 — Social & Vinyl Cafe
- [ ] Backend setup: **Firebase** (Spark no-cost plan — Auth, Firestore, Realtime DB)
- [ ] User profiles, friend requests, and shared lists
- [ ] **Vinyl Cafe** listen-together rooms (host/join, synced play/pause/seek, reactions)
- [ ] **Same-song verification** for local files:
  - Tier 1: Metadata (title/artist/album) + duration tolerance (handles MP3 vs. FLAC)
  - Tier 2 (optional): On-device audio fingerprinting (Chromaprint / AcoustID) for untagged files without uploading audio

---

## 10. Locked Final Decisions
- **Package name / `applicationId`:** `com.raincoatmouse.musicmind`
- **Serialization converter:** `kotlinx.serialization` with Retrofit
- **Initial seed catalog size:** 50–100 curated albums for v1 (expandable via GitHub PRs)
- **Phase 3 backend:** **Firebase (Spark no-cost plan)**
  - **Auth** (Google / email-password / anonymous — skip SMS phone auth to stay free)
  - **Realtime Database** for **Vinyl Cafe** low-latency playback sync and presence (`onDisconnect()`)
  - **Firestore** for user profiles, friends, and shared lists
  - Avoid Cloud Storage & Cloud Functions to remain on the free Spark plan (no credit card required)
