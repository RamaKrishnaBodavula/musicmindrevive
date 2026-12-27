# ADR 0001: Music Mind Architecture Baseline

- **Status:** Accepted
- **Date:** 2026-12-27

## Context
Music Mind is a human-first music discovery and editorial album recommendation app targeting Android first, built as a personal/portfolio project with future Play Store readiness.

## Decisions
1. **Native Android (Kotlin + Jetpack Compose)** with `minSdk = 33`, `targetSdk = 35` (ready to bump to 36 with AGP 8.9+ / build-tools 36).
2. **Single Activity + Type-safe Compose Navigation** across 4 primary tabs (`Spotlight`, `Explore`, `Lists`, `Settings`) plus secondary detail screens.
3. **Pragmatic Clean Architecture** (`domain`, `data`, `core`, `feature`, `ui`), package-by-feature inside `:app`. Skip pass-through `UseCase` boilerplate.
4. **Manual DI** via `AppContainer` for transparency and zero framework overhead.
5. **Networking:** Retrofit + `kotlinx.serialization` + OkHttp, with a synchronized `RateLimiterInterceptor` for MusicBrainz etiquette.
6. **Local Storage:** Room for offline caching/lists/spotlight history, Preferences DataStore for user settings.
7. **Backend (Phase 3):** Firebase Spark (no-cost plan) — Auth (Google/email/anonymous), Firestore, Realtime DB. Avoid SMS auth, Cloud Storage, and Cloud Functions to stay at \$0.
