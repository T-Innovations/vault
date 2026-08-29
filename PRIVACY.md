# Vault — Privacy Policy

**Effective:** 14 June 2026
**Developer:** T-Innovations · t-innovations@outlook.com

Vault respects your privacy. This policy explains how the app handles
information across single-player **and** online multiplayer play.

## Single-player data

In single-player and the offline duels (vs. Computer, Pass & Play), Vault does
**not** collect, transmit, or share any personal information. The following is
stored **locally on your device only** and is never sent anywhere:

* Highest level you have unlocked
* Your oz balance
* Number of wins per level

You can clear this at any time using **Reset Progress** in the About screen, or
by uninstalling the app.

## Online multiplayer data

The online modes (Round-by-round, Sprint, Group Heist), in-duel chat, and the
global leaderboard are **opt-in** — they only run when you sign in. They are
powered by **Google Firebase** (Firebase Authentication + Cloud Firestore).
When you sign in, the following is processed:

* **Google account identity.** Sign-in uses Google / Firebase Authentication.
  Your Google display name and an account identifier are processed under the
  [Google Privacy Policy](https://policies.google.com/privacy). We never receive
  your password.
* **Display name.** Your Google account name is shown to the players you're
  matched with, alongside your chat messages and results.
* **Gameplay moves.** Your guesses, the hit/close/miss feedback, and your secret
  combination (only once a duel ends) are synced to your opponent's device
  through Cloud Firestore.
* **Chat messages.** Text you send in a duel is delivered through Firestore for
  the duration of the match.
* **Leaderboard.** Your total oz balance (peak) is stored with your Google
  account name so players can compare ranks.

There are **no** advertising SDKs, analytics SDKs, or third-party trackers.
Online traffic flows over HTTPS/TLS to Google Firebase.

## Permissions

* `INTERNET` and `ACCESS_NETWORK_STATE` — used **only** by the optional online
  features above. No location, contacts, storage, phone, advertising ID, or
  notification permissions are requested. Verify in
  `app/src/main/AndroidManifest.xml`.

## Children's privacy

Online Duel mode and in-game chat are intended for players aged **13 and over**.
Single-player gameplay is suitable for all ages and collects no personal
information. To keep a device single-player only, simply don't sign in. The app
complies with applicable children's-privacy laws including **COPPA** (US) and
**GDPR-K** (EU).

## Opting out of online features

Don't sign in. Without signing in, no account data leaves the device, the
leaderboard is empty for you, and only single-player + offline duels are
available. Your local progress is unaffected.

## Deleting your online data

If you have signed in for online play, you can permanently delete your online
data at any time from **About → Delete my online data** in the app. This removes
your leaderboard entry and deletes your Google sign-in account from our Firebase
backend. It does not affect single-player progress stored on your device (use
**Reset Progress** for that). You can also email **t-innovations@outlook.com** to
request deletion.

## Data sharing

Online features rely on Google Firebase under Google's privacy terms. We do not
sell or share your data with any other third parties.

## Changes to this policy

If we update this policy, we will revise the effective date above and update the
in-app About screen. Continued use after changes are posted constitutes
acceptance of the updated policy.

## Contact

Questions? Email **t-innovations@outlook.com**.
