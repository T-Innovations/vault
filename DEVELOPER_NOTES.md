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
* **Status:** Manifest declares **zero** `<uses-permission>` elements
  and the file contains a comment stating that fact, so a reviewer can
  audit it in seconds.
* **Sensitive permissions form:** Not applicable — no sensitive
  permission is requested.
* **AD_ID permission:** *Not declared.* targetSdk is 35 and we ship no
  ads SDK; Play will not flag the missing permission.

### Data Safety form (Play Console → App content → Data safety)

| Question                                                     | Answer                |
| ------------------------------------------------------------ | --------------------- |
| Does your app collect or share any of the required user data | **No**                |
| Is all of the user data collected by your app encrypted in transit | N/A (no collection) |
| Do you provide a way for users to request that their data is deleted | N/A (no collection) |
| Does your app comply with the Families Policy                | Yes                   |

### Target audience and content

* **Target age group:** *Everyone* (5+).
* **Apps designed for children:** Eligible (no ads, no IAPs, no data
  collection, no third-party SDKs).
* **Ads:** No.
* **In-app purchases:** No. The "oz" currency is virtual-only and is
  declared as such in the in-app Terms.
* **Content rating questionnaire (IARC):** Answer No to every question
  (no violence, no profanity, no controlled substances, no scary
  themes, no user-generated content, no sharing, no location, no
  digital purchases). Expected outcome: ESRB *Everyone*, PEGI 3,
  USK 0, ACB G.

### Account creation / app access

The reviewer will ask "How do users access your app?" The answer is
**App functionality is not restricted**. No login, no gating, no
external services to provide credentials for.

### Privacy Policy URL

Host `PRIVACY.md` at a stable URL (GitHub Pages, your own site, etc.)
and paste that URL into Play Console → App content → Privacy policy.
Suggested URL pattern:

```
https://t-innovations.github.io/vault/privacy.html
```

### News apps / COVID-19 / Government / Financial / Medical

All "No". Vault is a single-player puzzle game with no real-world
finance, health, or news content.

## US export controls

The app contains **no encryption functionality**:

* No `javax.crypto.*` is referenced.
* No TLS / HTTPS / SSL — there is no `INTERNET` permission, so no
  socket can be opened.
* No native cryptographic libraries are bundled.
* No DRM, no signed assets, no licence-check call.

That puts Vault outside the scope of the US Export Administration
Regulations (EAR) Category 5, Part 2 (Information Security). It is
**EAR99 / not subject to the EAR's encryption controls**, and no
encryption registration or self-classification report is required.

Google Play does not currently surface a separate "encryption export
compliance" form (the way Apple's App Store does), but for completeness
the manifest carries an in-source declaration:

```xml
<meta-data
    android:name="com.tinnovations.vault.EXPORT_COMPLIANCE"
    android:value="no_encryption_used" />
```

If you later add **any** code that encrypts user data — even a Room
database with `SQLCipher`, or `EncryptedSharedPreferences` — re-evaluate
this section before shipping. The current "no encryption" answer is what
makes the export side trivial.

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
