# Music Mind

A human-first music recommendation and editorial discovery app for Android.

## Baseline Stack
- **Language / UI:** Kotlin, Jetpack Compose, Material 3 (Warm Dark "Vinyl Lounge" + Crisp Light "Editorial Paper")
- **Architecture:** Pragmatic Clean Architecture, Single Activity + Type-safe Navigation Compose, Manual DI (`AppContainer`)
- **Build:** Gradle Version Catalog (`gradle/libs.versions.toml`), `dev` & `prod` flavors, `minSdk = 33`, `targetSdk = 35`
- **Networking:** Retrofit + `kotlinx.serialization` + OkHttp (MusicBrainz rate limiter)
- **Local Persistence:** Room (offline cache, lists, spotlight history) + Preferences DataStore
- **Images & Audio:** Coil + Media3 / ExoPlayer (for upcoming solo Vinyl Player)
- **Quality:** `ktlint` + GitHub Actions CI
- **Observability / Future Backend:** Firebase Crashlytics (Phase 1 when `google-services.json` is added) + Firebase Spark no-cost plan (Phase 3 Social & Vinyl Cafe)

## Project Layout
- `app/src/main/java/com/raincoatmouse/musicmind/`
  - `di/` — `AppContainer` manual dependency graph
  - `domain/` — Core models and repository interfaces
  - `core/` — Room database, Preferences DataStore, Retrofit APIs, rate limiter
  - `data/` — Repository implementations (`SeedCatalog`, `Spotlight`, `UserList`)
  - `ui/` — Dual themes, shared components, type-safe navigation host
  - `feature/` — `spotlight`, `explore`, `lists`, `settings`, `album`, `artist`
- `app/src/main/assets/seed_albums.json` — Bundled fallback catalog for offline Spotlight
- `docs/` — PRD/spec and Architecture Decision Records (ADRs)

## Local Setup
1. Open `/MusicMind` in Android Studio (Koala Feature Drop / Ladybug or newer).
2. Ensure `local.properties` points to your Android SDK (`sdk.dir=...`).
3. Run the `devDebug` variant.
4. *(Optional)* Add your `google-services.json` into `app/` and uncomment the Firebase plugins in `app/build.gradle.kts` to enable Crashlytics.
