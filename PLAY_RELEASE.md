# Vault — Google Play release packet

Everything below is paste-ready for Play Console. App: **com.tinnovations.vault**,
version **1.2.1 (versionCode 4)** — targets Android 16 (API 36) per Play's
target-API policy (deadline 31 Aug 2026).

---

## 1. Store listing

**App name** (≤30 chars)
```
Vault — The Heist Game
```

**Short description** (≤80 chars)
```
Crack the secret code. 10 vaults, live online duels, and a gold leaderboard.
```

**Full description** (≤4000 chars)
```
Pull off the perfect heist — one cracked code at a time.

VAULT is a code-cracking puzzle with a warm, tactile design. Read each vault's
hit / close / miss clues, deduce the secret combination, and climb from petty
thief to kingpin across 10 single-player levels.

SINGLE-PLAYER
• 10 vaults, from a 1-digit piggy bank to the 10-digit Federal Reserve.
• Tag digits, track your logic, and beat the alarm before your attempts run out.
• Earn gold (oz) for every crack — the bigger the vault, the bigger the haul.

DUELS — OFFLINE & ONLINE
• vs. Computer and Pass & Play, right on your device, no internet needed.
• Online: Round-by-round and Sprint 1-v-1 matches, plus Group Heist for 2–4
  players racing to crack one shared code.
• Optional in-duel chat to taunt or congratulate your rivals.

LEADERBOARD
• Crack vaults and win duels to climb a global gold leaderboard.

No ads. No in-app purchases. The "oz" currency is virtual and has no real-world
value. Online play and chat are intended for players 13+; single-player suits
all ages.
```

**Category:** Games → **Puzzle**
**Tags:** code breaker, logic, brain, multiplayer, puzzle
**Contact email:** t-innovations@outlook.com

---

## 2. Graphics (already in this repo, under `store/`)

| Asset | Spec | File |
|-------|------|------|
| App icon | 512×512 PNG | `store/icon_512.png` |
| Feature graphic | 1024×500 PNG | `store/feature_graphic.png` |
| Phone screenshots | 2–8, PNG/JPG | `store/screenshots/` |

⚠️ Make sure the phone screenshots are **Android** captures (not iOS). Easiest:
take fresh ones from your Pixel 10 Pro emulator (Home, a game in progress, the
duel hub, Your Balance/leaderboard). Play needs at least 2.

---

## 3. App content declarations

**Privacy policy URL**
```
https://t-innovations.github.io/vault-support/privacy-android.html
```
This is the **Android-specific** privacy policy (Firebase), published as a separate
page so the iOS `privacy.html` (Game Center) stays untouched. Allow ~1 minute after
the commit for GitHub Pages to serve it.

**Ads:** No, the app does not contain ads.

**App access:** Some functionality is restricted. Instructions for reviewers:
```
Single-player and offline duels (vs. Computer, Pass & Play) are fully available
with no sign-in. Online multiplayer (Round-by-round, Sprint, Group Heist), in-duel
chat, and the global leaderboard require Google Sign-In: from the home screen tap
"Duel mode" → choose any online mode → "Sign in with Google". Any Google account
works; no special test credentials are required.
```

**Content rating (IARC questionnaire) — answers**
- Category: **Game**
- Violence / blood / scary content: **None**
- Sexual content / nudity: **None**
- Profanity / crude humor: **None**
- Controlled substances (drugs/alcohol/tobacco): **None**
- Gambling / simulated gambling: **No** (oz is virtual, not wagered for real value)
- Users can **interact / communicate** (chat, multiplayer): **Yes**
- App shares user-provided content with other users (chat, guesses): **Yes**
- Shares user location: **No**
- Digital purchases: **No**
- Expected outcome: ESRB Everyone / PEGI 3 with a "Users Interact" label.

**Target audience & content**
- Target age groups: **13–15, 16–17, 18+** (not under 13, because of chat).
- Appeals to children / Designed for Families: **No**.

**Other declarations:** Not a news app, not COVID/contact-tracing, not a
government app, not financial, not health/medical.

---

## 4. Data Safety form

**Does your app collect or share user data?** **Yes** (only for the optional,
sign-in-gated online features). Single-player collects nothing.

**Is all collected data encrypted in transit?** **Yes** (Firebase HTTPS/TLS).
**Can users request that data is deleted?** **Yes** — in-app (About → "Delete my
online data") and by email.

**Data types — collect = Yes, share = No, purpose = App functionality, optional:**

| Data type | Category | Notes |
|-----------|----------|-------|
| Name | Personal info | Google account display name shown to opponents & on the leaderboard |
| User IDs | Personal info | Firebase/Google account identifier |
| Other in-app messages | Messages | In-duel chat text |
| Other user-generated content | App activity | Guesses / gameplay relayed to opponents |

Notes for the "shared" question: data is processed by **Google Firebase** acting
as your service provider (declare as *collected*, not *shared*), and gameplay/chat
travels to other **players** (other users, not third parties) — so "shared with
third parties" = **No**.

---

## 5. Release

- **Track:** start with **Internal testing**, smoke-test sign-in + a duel, then
  promote to **Production**.
- **Release artifact:** `app/build/outputs/bundle/release/app-release.aab`
- **Release name:** `2 (1.2.0)`
- **Release notes (en-US):**
```
First release of Vault for Android: 10 single-player code-cracking levels,
offline duels (vs. Computer, Pass & Play), online duels (Round-by-round, Sprint,
Group Heist) with chat, and a global gold leaderboard.
```

---

## 6. ⚠️ Play App Signing + Google Sign-In (don't skip)

When you upload the first AAB, Google enrolls **Play App Signing** and re-signs
the installed app with **Google's own key** — so the certificate end users get is
*not* your release keystore. The release SHA-1 already in Firebase
(`BD:9B:57:…:DE:20`) is only your **upload key**.

For Google Sign-In to work in the published (Play-signed) build you must also add
the **App signing key** SHA-1 to Firebase:

1. Play Console → your app → **Test and release → Setup → App signing**.
2. Copy the **SHA-1 certificate fingerprint** under "App signing key certificate".
3. Add it in Firebase → Project settings → Your apps → Add fingerprint.

(Send that SHA-1 to Claude and it'll add it for you.)
