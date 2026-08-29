# Firebase setup — Vault online play

The single-player game and the **offline** duels (vs. Computer, Pass & Play)
work with **no setup**. The **online** features — Round-by-round, Sprint, Group
Heist, in-duel chat, and the global oz leaderboard — need a Firebase project.

The real `app/google-services.json` is **git-ignored** (this is a public repo).
A placeholder ships as `app/google-services.json.example` — copy it to
`app/google-services.json` so the project compiles out of the box. Until you
replace it with the real file, online play shows a graceful
"Online play unavailable / sign in" state (just like iOS when Game Center isn't
signed in). Follow the steps below to turn online play on.

---

## ✅ Already provisioned (project `vault-2850a`)

The Firebase side is **done** — set up via the console:

- **Project:** Vault — id `vault-2850a`, number `397759708532` (Spark / no-cost).
- **Android app** registered: package `com.tinnovations.vault`.
- **Authentication → Google** enabled (support email set).
- **Cloud Firestore** created in **eur3 (Europe)**, with `firestore.rules` published.
- **`app/google-services.json`** written with the real project config.
- The `.debug` applicationId suffix was removed so the debug build matches this app.

### ⏳ One step left — add your signing SHA-1

Google Sign-In needs your app's signing certificate fingerprint, which can't be
read off your machine remotely. Run this locally:

```bash
keytool -list -v -keystore ~/.android/debug.keystore \
  -alias androiddebugkey -storepass android -keypass android | grep "SHA1:"
```

Paste the value in **Firebase Console → Project settings → Your apps → Vault
(Android) → Add fingerprint** (or send it to me and I'll add it). Adding a SHA-1
does **not** change `google-services.json`. Add your **release** keystore's SHA-1
the same way when you publish.

---

## 1. Create a Firebase project

1. Go to <https://console.firebase.google.com> → **Add project**.
2. Add an **Android app** with package name **`com.tinnovations.vault`**.
   - If you also run debug builds, add a second Android app for
     **`com.tinnovations.vault.debug`** (the debug variant uses that suffix),
     or remove `applicationIdSuffix = ".debug"` from `app/build.gradle.kts`.

## 2. Add your signing SHA-1 (required for Google Sign-In)

Google Sign-In needs your app's SHA-1 certificate fingerprint.

```bash
# Debug keystore (every dev machine has one):
keytool -list -v -keystore ~/.android/debug.keystore \
  -alias androiddebugkey -storepass android -keypass android | grep SHA1

# Release keystore (when you publish):
keytool -list -v -keystore /path/to/vault-release.jks -alias vault | grep SHA1
```

In Firebase Console → **Project settings → Your apps → Android app → Add
fingerprint**, paste each SHA-1 (debug + release).

## 3. Download the real `google-services.json`

Download it from the Console and **replace** `app/google-services.json` with it.
(The placeholder values all contain `REPLACE-ME` / `replaceme`.)

## 4. Enable Authentication

Firebase Console → **Build → Authentication → Sign-in method → Google → Enable**.
Set a support email and save. This also provisions the OAuth web client whose ID
the build turns into the `default_web_client_id` string the app reads.

## 5. Enable Cloud Firestore

Firebase Console → **Build → Firestore Database → Create database** (Production
mode is fine). Then publish the security rules from `firestore.rules`:

```bash
# Option A — Firebase CLI:
npm install -g firebase-tools
firebase login
firebase use <your-project-id>
firebase deploy --only firestore:rules     # uses ./firestore.rules

# Option B — paste firestore.rules into Console → Firestore → Rules → Publish.
```

> **Indexes:** the app's queries use equality filters only (matchmaking) and a
> single `orderBy(oz)` (leaderboard), so no composite indexes are required. If
> Firestore ever asks for one, the error in Logcat includes a one-click link to
> create it.

## 6. Build & run

```bash
./gradlew :app:assembleDebug
```

Sign in with Google from any online Duel screen or the leaderboard. You're live.

---

## Data model (for reference)

| Collection        | Purpose                                                        |
| ----------------- | ------------------------------------------------------------- |
| `leaderboard/{uid}` | One row per player: `name`, `oz` (peak), `updatedAt`.        |
| `matchmaking/{id}`  | Open 1-v-1 tickets: `uid`, `mode`, `codeLength`, `open`, `matchId`. |
| `duels/{id}`        | A 1-v-1 match. Subcollections `guesses/`, `chat/`.          |
| `groupHeists/{id}`  | A Group Heist lobby/match. Subcollection `guesses/`.        |

**Trust model.** Mirroring the iOS Game Center build, each client is
authoritative for its own secret: when an opponent submits a guess against your
code, *your* device scores it and writes the feedback. In Group Heist the lobby
creator is the host — it holds the shared code in memory and scores every guess.
Secrets are written into the match document only once the match ends (the
reveal). This avoids ever exposing an in-play secret through the database.

## Privacy / Play Console note

With online play enabled, signing in processes a Google account identifier +
display name, plus gameplay/chat messages (via Firebase). Declare this on the
Play **Data Safety** form. Single-player still collects nothing. See `PRIVACY.md`
and the in-app About → Privacy Policy.
