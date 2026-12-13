# Stillspace

A calm, private Android emotional wellness sanctuary built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Firebase**. Stillspace brings together daily mood check-ins, private journaling with ambient soundscapes, guided 4-7-8 breathing, author-attributed affirmations, weekly/monthly Mood Sheet reports, and **Chikara AI** emotional support.

---

## Features

- **Home Sanctuary**
  - Quick daily mood check-in (*Grounded*, *Drifting*, *Overwhelmed*, *Softly happy*, *Running on E*, *Quietly hopeful*) with streak tracking.
  - Guided **4-7-8 breathing exercise** modal with smooth phase countdowns.
  - Ambient soundscape mini-player and monthly mood recap banner.
- **Daily Mood Tracker & Affirmations**
  - Calendar/history view, context tags (*Need quiet*, *Overthinking*, *Good music*, *Proud of myself*), and monthly trend overview.
  - Curated, **author-attributed literary and philosophical quotes** matched to your current mood, with save and shuffle support.
- **Weekly & Monthly Mood Sheets (CSV + Direct Gmail)**
  - On-demand **Weekly** and **Monthly** mood reports showing check-in totals, steadiness percentages, top moods/tags, and period-over-period comparisons.
  - Optional **Chikara reflection** summary generated from your period metrics.
  - **Direct Gmail delivery** (via Google Identity OAuth `gmail.send` scope) to send the formatted Mood Sheet `.csv` directly to your registered email, alongside local CSV share/export and automatic new-month delivery when enabled.
- **Journal Corner**
  - Distraction-free reflective writing with rotating prompts, font-style toggle (*Sweet Serif* / clean sans), and saved entries list.
  - Built-in synthesized ambient soundscapes (**Midnight Matcha Lo-Fi**, **Gentle ASMR Whisper**, **Warm Hearth Crackle**) with optional auto-play.
- **Chikara AI Companion**
  - Three supportive personas—**The Mentor**, **The Friend**, and **The Sister**—backed by **Firebase AI Logic** (Gemini), per-persona conversation history, quick-reply chips, and rate limiting.
- **Liquid-Glass Sliding Navigation Bar**
  - Floating translucent capsule bottom bar with discrete drag-snap areas: slide smoothly across tabs to preview your destination and release to switch screens.
- **Privacy, Security & Personalization**
  - **Google Sign-In** via Jetpack `CredentialManager` and **Firebase Authentication**.
  - Owner-scoped **Cloud Firestore security rules** (`users/{userId}/...`).
  - Optional **4-digit Privacy PIN lock** (salted PBKDF2 verification with lockout protection) paired with `FLAG_SECURE` to mask app previews in Recents and screenshots.
  - Formula-injection-safe CSV exports, HTTPS-only `network_security_config`, disabled cloud backups (`allowBackup="false"`), and full **JSON data export** + **account/data deletion** in Settings.
  - Customizable Light/Dark/System theme and nature-inspired accent palettes.

---

## Tech Stack

- **UI:** Jetpack Compose, Material Design 3, Navigation Compose, Edge-to-Edge (`enableEdgeToEdge()`)
- **State & Storage:** MVVM (`ViewModel` + `StateFlow`), Jetpack DataStore Preferences
- **Backend & AI:**
  - Firebase Authentication + Jetpack Credential Manager (`googleid`)
  - Cloud Firestore (`firebase.firestore`)
  - Firebase AI Logic (`firebase.ai`) + Firebase App Check
- **Email & Networking:** Google Play Services Identity (`AuthorizationClient` for `gmail.send`), OkHttp

---

## Project Structure

```text
.
├── .github/workflows/
│   └── build-apk.yml                # GitHub Actions workflow for Debug & Release APKs
├── app/
│   ├── build.gradle.kts             # App module dependencies, Secrets plugin & signing configs
│   ├── google-services.json         # Firebase project configuration
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/example/
│       │   │   ├── MainActivity.kt
│       │   │   ├── audio/           # AmbientSoundPlayer.kt
│       │   │   ├── auth/            # Credential Manager & Firebase Auth helpers
│       │   │   ├── data/            # Repositories, ChikaraAiService, GmailMoodSheetSender,
│       │   │   │                    # MoodReportGenerator, AppCheckInitializer, models/
│       │   │   └── ui/
│       │   │       ├── components/  # StillspaceChrome.kt, MoodReportModal.kt
│       │   │       ├── screens/     # Home, DailyMoodTracker, JournalCorner,
│       │   │       │                # ChikaraAi, Circle, Settings, Auth & Legal screens
│       │   │       ├── theme/       # Color, Typography, Shapes, Theme
│       │   │       └── viewmodel/   # StillspaceViewModel.kt
│       │   └── res/                 # Adaptive icons, strings, themes, file_paths, network config
│       └── test/                    # JVM unit tests (ExampleUnitTest.kt)
├── firestore.rules                  # Strict owner-only Firestore security rules
├── firebase.json                    # Firebase project & rules configuration
├── gradle/
│   ├── libs.versions.toml           # Centralized Gradle Version Catalog
│   └── wrapper/                     # Gradle 9.3.1 wrapper
├── build.gradle.kts                 # Root Gradle configuration
├── gradle.properties                # JVM & Gradle build flags
└── settings.gradle.kts              # Module settings
```

---

## Building the APK

### Prerequisites

- **JDK 17+**
- **Android SDK** (Compile SDK `36`, Min SDK `24`, Target SDK `36`)
- A Firebase project configured in `app/google-services.json` (with Authentication, Firestore, App Check, and Firebase AI Logic enabled)

### Local Build

1. Ensure `.env.example` (or `.env`) exists in the project root for the Secrets Gradle Plugin.
2. Ensure `debug.keystore` exists in the project root (or decode `debug.keystore.base64` if present):
   ```bash
   base64 --decode debug.keystore.base64 > debug.keystore
   ```
3. Build the Debug APK or run JVM unit tests:
   ```bash
   ./gradlew :app:assembleDebug
   ./gradlew :app:testDebugUnitTest --tests com.example.ExampleUnitTest
   ```
   The compiled APK will be output to `app/build/outputs/apk/debug/`.

### GitHub Actions CI (`.github/workflows/build-apk.yml`)

- Automatically builds and uploads `stillspace-debug-apk` on every push or pull request to `main` / `master`.
- Supports manual runs via **Actions → Build Android APK → Run workflow** for either `debug` or `release`.
- To build a signed **release** APK via `workflow_dispatch`, add the following **GitHub Repository Secrets**:
  - `RELEASE_KEYSTORE_BASE64` — Base64-encoded upload keystore (`.jks`, key alias `upload`)
  - `STORE_PASSWORD` — Keystore password
  - `KEY_PASSWORD` — Key password

---

## Privacy & Data Controls

- All personal journal entries, mood logs, saved affirmations, and Chikara chat messages are isolated under the signed-in user's UID in Cloud Firestore and cannot be read or modified by other accounts.
- Users can export all stored data as JSON or permanently delete their account data directly from **Settings**.

## Developed with <3 by [Atixshay][https://github.com/Atixshay]
