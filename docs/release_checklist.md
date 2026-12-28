# Music Mind — Release Readiness & Play Store Checklist

## 1. One-time: Generate an upload keystore (locally)

> **Never commit** your `.jks`/`.keystore` file, passwords, or `google-services.json` to Git. Keep a secure backup outside this repository (e.g., password manager + encrypted cloud backup).

```bash
keytool -genkeypair -v \
  -keystore musicmind-upload.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias musicmind
```

## 2. One-time: Configure GitHub Actions signing secrets

Encode the keystore to a single-line base64 string:

```bash
# macOS
base64 -i musicmind-upload.jks | tr -d '\n'

# Linux
base64 -w 0 musicmind-upload.jks
```

Add these 4 repository secrets under **GitHub → Settings → Secrets and variables → Actions**:

| Secret Name | Value |
|---|---|
| `RELEASE_KEYSTORE_BASE64` | Base64 output from the command above |
| `RELEASE_STORE_PASSWORD` | Keystore password chosen in step 1 |
| `RELEASE_KEY_ALIAS` | `musicmind` (or the alias you chose) |
| `RELEASE_KEY_PASSWORD` | Key password chosen in step 1 |

> When `RELEASE_KEYSTORE_BASE64` is not set, CI automatically falls back to debug signing so PR and `main` builds stay green.

## 3. Cut a release

1. Bump `versionCode`, `versionName`, and `MUSICBRAINZ_USER_AGENT` in `app/build.gradle.kts`.
2. Commit and push to `main`.
3. Create and push a version tag:
   ```bash
   git tag v0.14.0
   git push origin main v0.14.0
   ```
4. GitHub Actions (`.github/workflows/ci.yml`) runs `ktlintCheck`, `testDevDebugUnitTest`, `assembleProdRelease`, and `bundleProdRelease`, then attaches all 3 artifacts to the GitHub Pre-Release:
   - `app-prod-release.apk` — direct sideload testing
   - `app-prod-release.aab` — Google Play Console upload bundle
   - `mapping.txt` — R8 deobfuscation mapping (upload to Play Console / Crashlytics)

## 4. Google Play Console checklist

- [ ] **App signing:** Enroll in **Play App Signing** and upload `musicmind-upload.jks` certificate as the upload key.
- [ ] **Package name:** `com.raincoatmouse.musicmind` (`minSdk = 33`, `targetSdk = 35`).
- [ ] **Permissions audit:** Only `INTERNET`, `FOREGROUND_SERVICE`, and `FOREGROUND_SERVICE_MEDIA_PLAYBACK` are declared (`READ_MEDIA_AUDIO` removed; local files use Android's Storage Access Framework picker).
- [ ] **Foreground service declaration:** Declare `mediaPlayback` type with a short screen recording of local vinyl playback + notification controls.
- [ ] **Store assets:** 512×512 app icon, 1024×500 feature graphic, and phone screenshots (Spotlight, Living Covers player, Explore, Lists).
- [ ] **Privacy & Data Safety:** Provide a hosted privacy policy URL and declare what data is collected (currently none; update once Firebase Auth/Firestore/Crashlytics are connected).
- [ ] **Internal testing track:** Upload `app-prod-release.aab` + `mapping.txt` to Internal Testing first before promoting to Closed/Production.

## 5. Optional: Enable Last.fm enrichment

The app works cleanly with zero API keys. To unlock richer artist bios, tags, similar artists, and fallback album summaries:

1. Create a free API account at https://www.last.fm/api/account/create.
2. **Local builds:** add `lastfm.api.key=YOUR_KEY` to `local.properties` (already gitignored).
3. **CI / Release builds:** add a GitHub Actions secret named `LASTFM_API_KEY`.

## 6. Firebase setup (`GOOGLE_SERVICES_JSON_BASE64`)

1. Encode your downloaded `google-services.json` to a single-line base64 string:
   - **Windows (PowerShell):** `[Convert]::ToBase64String([IO.File]::ReadAllBytes("google-services.json")) | Set-Clipboard`
   - **macOS:** `base64 -i google-services.json | tr -d '\n' | pbcopy`
   - **Linux:** `base64 -w 0 google-services.json`
2. Add it as a GitHub Actions secret named **`GOOGLE_SERVICES_JSON_BASE64`**.
3. For local Android Studio builds, place `google-services.json` inside `app/` (already gitignored).

When `app/google-services.json` is present, Gradle automatically activates the Google Services and Firebase Crashlytics plugins; when absent, builds still succeed without Firebase.

### Firestore Security Rules (paste in Firebase Console → Firestore → Rules)

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{userId}/lists/{listId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }
  }
}
```

### Realtime Database Rules (paste in Firebase Console → Realtime Database → Rules)

```json
{
  "rules": {
    "rooms": {
      ".read": "auth != null",
      "$roomCode": {
        ".read": "auth != null",
        ".write": "auth != null"
      }
    }
  }
}
```




