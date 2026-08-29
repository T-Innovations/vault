# Vault — Developer Compliance Notes

This file is the long-form companion to `PRIVACY.md` / `TERMS.md`. It
records the answers you'll be asked to give Google Play Console and any
US-export reviewer who looks at the app, and points to the source of
truth for each answer.

## Google Play — Developer Programme Policies

The following sections of the Play developer policy were checked against
this build. Cite this file in any policy review reply.

### Permissions and APIs that access sensitive information

* **Source of truth:** `app/src/main/AndroidManifest.xml`.
* **Status:** Declares `INTERNET` and `ACCESS_NETWORK_STATE` — both
  *normal* (non-sensitive) permissions, used **only** by the optional
  online features (Firebase Auth + Cloud Firestore). No runtime-prompt or
  sensitive permission (location, contacts, storage, phone, camera, mic)
  is requested.
* **Sensitive permissions form:** Not applicable — no sensitive
  permission is requested.
* **AD_ID permission:** *Not declared.* targetSdk is 36 and we ship no
  ads SDK; Play will not flag the missing permission.
* **v1.2 change:** earlier builds shipped with zero permissions. v1.2 adds
  the two network permissions above for online multiplayer + leaderboard.

### Data Safety form (Play Console → App content → Data safety)

Single-player collects nothing. The **online** modes (opt-in, only when the
player signs in) process data via Google Firebase. Declare the online data:

| Question                                                     | Answer                                   |
| ------------------------------------------------------------ | ---------------------------------------- |
| Does your app collect or share any of the required user data | **Yes** — for online play (opt-in)       |
| Data types collected                                         | App activity (gameplay), in-app messages (chat), and a user/account identifier + name via Google sign-in |
| Purpose                                                      | App functionality (multiplayer, leaderboard) |
| Is all of the user data collected encrypted in transit       | **Yes** (Firebase HTTPS/TLS)             |
| Do you provide a way for users to request data deletion      | Yes — don't sign in, or contact us; local progress resets in-app |
| Does your app comply with the Families Policy                | Single-player yes; online is gated to 13+ |

### Target audience and content

* **Target age group:** **13+** because online play includes free-form
  chat between strangers. (Single-player itself is all-ages.)
* **Apps designed for children:** **Not** enrolled in Designed for
  Families — the in-duel chat is user-generated content shared with
  strangers, which disqualifies the Families programme.
* **Ads:** No.
* **In-app purchases:** No. The "oz" currency is virtual-only and is
  declared as such in the in-app Terms.
* **Content rating questionnaire (IARC):** Answer **Yes** to "users can
  interact / share content or info" and "in-app user-generated content /
  chat" (online chat). No violence, profanity, controlled substances, or
  digital purchases. Expect a low rating bumped by the
  social/interactivity disclosure (e.g. ESRB *Everyone*, PEGI 3 with the
  "users interact" interactive-elements label).

### Account creation / app access

The reviewer will ask "How do users access your app?" Answer: **all core
functionality (single-player + offline duels) is available with no
account**. Online multiplayer and the leaderboard are optional and use
**Google Sign-In** (no app-specific username/password is created). If the
reviewer needs to exercise online play, point them at Google sign-in;
otherwise note that login is not required to review the app.

### Privacy Policy URL

Host `PRIVACY.md` at a stable URL (GitHub Pages, your own site, etc.)
and paste that URL into Play Console → App content → Privacy policy.
Suggested URL pattern:

```
https://t-innovations.github.io/vault-support/privacy-android.html
```

### News apps / COVID-19 / Government / Financial / Medical

All "No". Vault is a single-player puzzle game with no real-world
finance, health, or news content.

## US export controls

Vault implements **no proprietary cryptography**. The only encryption it
uses is the standard **HTTPS/TLS** that the Google Play Services / Firebase
SDKs use to reach Google's servers for the optional online features:

* No `javax.crypto.*` is referenced in app code.
* No custom/native cryptographic libraries are bundled.
* No DRM, no signed assets, no licence-check call.
* Network traffic is limited to Firebase Auth + Cloud Firestore over TLS.

Apps whose only cryptography is standard, platform-provided TLS used to
secure network connections are treated as using exempt/ancillary encryption
under EAR §740.17(b)(1) (mass-market). No encryption registration or
self-classification report is required for this use. The manifest carries an
in-source declaration for reviewers:

```xml
<meta-data
    android:name="com.tinnovations.vault.EXPORT_COMPLIANCE"
    android:value="standard_https_only" />
```

If you later add **proprietary** encryption (e.g. `SQLCipher`,
`EncryptedSharedPreferences`, or your own crypto), re-evaluate this section
before shipping.

### Sanctioned destinations

The App is distributed through Google Play and inherits Google Play's
country-level distribution controls. We additionally exclude any country
identified on the OFAC Specially Designated Nationals list at the time
of release via Play Console → Pricing & distribution → Available
countries.

## Accessibility

* All interactive controls are at least 30dp on the smallest axis.
* Color is not the sole carrier of meaning — feedback dots also use
  shape (filled vs hollow) and ordering (exact pegs first).
* No autoplay sound; the app is silent on launch and only chirps in
  response to a user tap.
* The launcher icon ships a `monochrome` layer for the themed-icon
  feature on Android 13+.

## What to update before each release

1. `app/build.gradle.kts` → `versionCode` and `versionName`.
2. `app/src/main/java/com/tinnovations/vault/ui/screens/AboutScreen.kt`
   → `APP_VERSION` and `EFFECTIVE_DATE` if the policy changed.
3. `PRIVACY.md` and `TERMS.md` headers.
4. Re-run the Play Pre-Launch Report and Lint:
   `./gradlew :app:lintRelease`.
