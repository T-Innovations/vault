# Vault — Android

Native Android port of *Vault — The Heist Game*, matching the iOS build
(`../iOS`) feature-for-feature: single-player progression, offline duels, and
**online** multiplayer (Round-by-round, Sprint, Group Heist) with in-duel chat
and a global oz leaderboard. Same rules, same look, same warm gold neumorphism.

* **Package:** `com.tinnovations.vault`
* **Version:** 1.2.1 (versionCode 4)
* **Min SDK:** 24 (Android 7.0) · **Target SDK:** 36 (Android 16)
* **Stack:** Kotlin 2.1, Jetpack Compose, Material 3, AndroidX DataStore
* **Online stack:** Firebase Authentication (Google Sign-In) + Cloud Firestore
* **Permissions:** `INTERNET`, `ACCESS_NETWORK_STATE` — used **only** by the
  optional online features. Single-player and offline duels never touch the
  network.

## Build

```bash
./gradlew :app:assembleDebug          # debug APK
./gradlew :app:bundleRelease          # release AAB for Play Console
```

The project **compiles and runs out of the box** for single-player + offline
duels using a placeholder `app/google-services.json`. To enable the online
modes + leaderboard, follow **[`FIREBASE_SETUP.md`](FIREBASE_SETUP.md)** (create
a Firebase project, enable Google sign-in, add your SHA-1, drop in the real
`google-services.json`, publish `firestore.rules`). Until then, online screens
show a graceful "sign in / unavailable" state.

If `./gradlew` is missing on first checkout, generate it once:

```bash
gradle wrapper --gradle-version 8.11.1
```

Or open the project in Android Studio Hedgehog or newer.

## Sign for release

```bash
keytool -genkey -v -keystore ~/keystores/vault-release.jks \
  -keyalg RSA -keysize 2048 -validity 10000 -alias vault
```

Add a gitignored `keystore.properties`, wire it into `app/build.gradle.kts`
`signingConfigs { … }`, then `./gradlew :app:bundleRelease`. The signed AAB
lands at `app/build/outputs/bundle/release/app-release.aab`. Remember to add the
release SHA-1 to Firebase (see `FIREBASE_SETUP.md`) so sign-in works in release.

## Project layout

```
app/src/main/
├── AndroidManifest.xml              ← INTERNET + ACCESS_NETWORK_STATE (online only)
├── google-services.json            ← PLACEHOLDER — replace with your own
├── java/com/tinnovations/vault/
│   ├── MainActivity.kt              ← Compose host + screen router + auth wiring
│   ├── VaultApplication.kt
│   ├── audio/SoundEngine.kt         ← procedural PCM via AudioTrack (+ siren)
│   ├── game/                        ← pure-Kotlin game logic, no Android
│   │   ├── GameLogic.kt             ← maxGuesses(), generate/evaluate, reward
│   │   ├── Pad.kt                   ← cursor-based keypad input model
│   │   ├── DuelAi.kt                ← offline bot (random, matches iOS)
│   │   ├── Progress.kt
│   │   └── ProgressStore.kt         ← DataStore Preferences
│   ├── net/                         ← online play (Firebase)
│   │   ├── OnlineModels.kt          ← enums, UI state, Firestore field names
│   │   ├── AuthManager.kt           ← Google Sign-In + Firebase Auth
│   │   ├── MultiplayerManager.kt    ← 1-v-1 matchmaking, turn-based + sprint, chat
│   │   ├── GroupHeistManager.kt     ← 2–4 player shared-code (host authority)
│   │   └── LeaderboardManager.kt    ← global oz board (top 10 + me)
│   └── ui/
│       ├── Neumorphic.kt            ← raised / recessed shadow modifiers
│       ├── theme/                   ← palette, brushes, typography
│       ├── components/              ← wordmark, numpad, vault icon, overlays…
│       └── screens/                 ← Home, Game, Duel, OnlineDuel, GroupHeist,
│                                       Balance, About, ChatPanel, Dialogs
└── res/
    ├── drawable/  mipmap-anydpi-v26/  values/  xml/
```

## Compliance at a glance

See `DEVELOPER_NOTES.md` for the long form.

| Question                          | Answer                                                        |
| --------------------------------- | ------------------------------------------------------------- |
| Data collected (Play Data Safety) | **Single-player:** none. **Online (opt-in):** Google account ID + display name, gameplay & chat. |
| Data shared                       | Processed by Google Firebase for online play only             |
| Encrypted in transit              | Yes — Firebase uses HTTPS/TLS                                 |
| Ads / advertising ID              | None                                                          |
| In-app purchases                  | None (oz is virtual, no real value)                           |
| Target audience age (Play)        | Online chat → **13+**; single-player suits all ages           |
| Permissions requested             | `INTERNET`, `ACCESS_NETWORK_STATE` (online only)              |
| Privacy Policy                    | In-app + `PRIVACY.md`                                         |

## Where to find things

* **Firebase setup** — `FIREBASE_SETUP.md` + `firestore.rules`
* **Privacy policy** — `PRIVACY.md` (and in-app under About)
* **Terms of use** — `TERMS.md` (and in-app under About)
* **Compliance writeup** — `DEVELOPER_NOTES.md`
* **License** — proprietary, © 2026 T-Innovations. All rights reserved.
