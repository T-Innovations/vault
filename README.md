# Vault — Android

Native Android port of *Vault — The Heist Game* (the React build lives in
`vault.jsx`). Same rules, same look, same warm gold neumorphism.

* **Package:** `com.tinnovations.vault`
* **Min SDK:** 24 (Android 7.0) · **Target SDK:** 35 (Android 15)
* **Stack:** Kotlin 2.1, Jetpack Compose, Material 3, AndroidX DataStore
* **Permissions requested:** *none*
* **Third-party SDKs:** *none*
* **Network access:** *none* — there is no `INTERNET` permission

## Build

```bash
# From the project root:
./gradlew :app:assembleDebug          # debug APK
./gradlew :app:bundleRelease          # release AAB for Play Console
```

If `./gradlew` is missing on first checkout (the wrapper jar is not
committed for binary-cleanliness reasons), generate it once:

```bash
gradle wrapper --gradle-version 8.11.1
```

Or just open the project in Android Studio Hedgehog or newer — it will
sync the wrapper automatically.

## Sign for release

Generate a release keystore once and keep it offline:

```bash
keytool -genkey -v \
  -keystore ~/keystores/vault-release.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias vault
```

Add a `keystore.properties` file at the repo root (it's gitignored):

```
storeFile=/Users/you/keystores/vault-release.jks
storePassword=...
keyAlias=vault
keyPassword=...
```

Then wire it into `app/build.gradle.kts` `signingConfigs { … }` and
build:

```bash
./gradlew :app:bundleRelease
```

The signed AAB lands at `app/build/outputs/bundle/release/app-release.aab`.
Upload that to Google Play Console → Production → Create release.

## Project layout

```
app/src/main/
├── AndroidManifest.xml              ← no <uses-permission>, anywhere
├── java/com/tinnovations/vault/
│   ├── MainActivity.kt              ← Compose host
│   ├── VaultApplication.kt
│   ├── audio/SoundEngine.kt         ← procedural PCM via AudioTrack
│   ├── game/                        ← pure-Kotlin game logic, no Android
│   │   ├── GameLogic.kt
│   │   ├── DuelAi.kt
│   │   ├── Progress.kt
│   │   └── ProgressStore.kt         ← DataStore Preferences
│   └── ui/
│       ├── Neumorphic.kt            ← raised / recessed shadow modifier
│       ├── theme/
│       ├── components/
│       └── screens/                 ← Home, Game, Duel, Balance, About
└── res/
    ├── drawable/                    ← VectorDrawable launcher + splash
    ├── mipmap-anydpi-v26/           ← adaptive launcher icon
    ├── values/                      ← strings, colors, themes
    └── xml/                         ← backup + extraction rules (deny-all)
```

## Compliance at a glance

See `DEVELOPER_NOTES.md` for the long form. Short version:

| Question                                      | Answer                          |
| --------------------------------------------- | ------------------------------- |
| Data collected (Play Data Safety)             | None                            |
| Data shared                                   | None                            |
| Encrypted in transit                          | N/A — no network                |
| US export classification (EAR)                | No encryption — exempt          |
| Ads / advertising ID                          | None                            |
| In-app purchases                              | None                            |
| Target audience age (Play)                    | Everyone                        |
| Permissions requested                         | None                            |
| Privacy Policy                                | In-app + `PRIVACY.md`           |

## Where to find things

* **Privacy policy** — `PRIVACY.md` (and rendered in-app under About)
* **Terms of use** — `TERMS.md` (and rendered in-app under About)
* **Compliance writeup** — `DEVELOPER_NOTES.md`
* **License** — proprietary, © 2026 T-Innovations. All rights reserved.
