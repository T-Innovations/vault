# Vault — Default Store Listing

Everything you need to fill in **Play Console → Main store listing**.
Copy/paste each block into the matching field. Image files are next to
this one in `store/`.

## App details

| Field | Value | Char count |
| --- | --- | --- |
| **App name** | `Vault` | 5 / 30 |
| **Short description** | `Crack the safe. 10 levels of deduction. Zero ads, zero tracking, fully offline.` | 79 / 80 |

### Full description

Paste verbatim. 1,520 characters / 4,000 max. Newlines preserved.

```
Welcome to VAULT — the heist game.

Each vault hides a secret combination of unique digits 0–9. You have 10 attempts to crack it. Every guess gets feedback: green for the right number in the right slot, gold for the right number in the wrong slot. The bigger the vault, the bigger the haul.

TEN LEVELS OF ESCALATING DIFFICULTY
• 1-digit piggy bank — easy warm-up
• 4-digit classic vault
• 7-digit ghost-tier safe
• All the way up to a 10-digit Federal Reserve heist

DUEL MODE
Race a bot opponent in real time, or pass-and-play with a friend on one device. First to crack the other's combo wins.

DESIGNED FOR FOCUS
• Long-press any digit to color-tag it (yellow, red, green, grey) as a memory aid
• Warm gold-on-cream neumorphic look — easy on the eyes
• Procedural sound effects respond to every guess
• Earn "oz" for every crack — diminishing rewards mean each level pays less per replay, no infinite grind

PRIVACY YOU CAN AUDIT
Vault contains no ads, no in-app purchases, no analytics, no third-party SDKs, and zero Android permissions. The app does not request internet access — your progress lives on your device and nowhere else. The source manifest declares all of this; nothing is hidden.

Made with care by T-Innovations.
Bug reports & ideas: t-innovations@outlook.com
```

## Categorization

| Field | Value |
| --- | --- |
| App or game | **Game** |
| Category | **Puzzle** |
| Tags (up to 5) | **Logic**, **Brain Games**, **Single-player**, **Offline**, **Family-friendly** |

## Contact details

| Field | Value |
| --- | --- |
| Email *(required)* | `t-innovations@outlook.com` |
| Phone | *leave blank* |
| Website | `https://t-innovations.github.io/vault-support/` |

## External marketing

| Field | Value |
| --- | --- |
| Show this app on Play Store | **Yes** |
| Marketing opt-out | **leave on default** |

## Graphic assets

All images are pre-rendered next to this file. Drag them into the
matching upload tile in Play Console.

| Asset | File | Dimensions | Format | Notes |
| --- | --- | --- | --- | --- |
| **App icon** | `icon_512.png` | 512 × 512 | PNG, no alpha | Adaptive-style vault dial. Matches the in-app launcher. |
| **Feature graphic** | `feature_graphic.png` | 1024 × 500 | PNG, no alpha | Used at the top of your store listing and in featured spots. |
| **Phone screenshots** | *(see "Screenshots" below)* | min 320px on the short edge, 16:9 or 9:16 | PNG or JPEG | 2-8 required. |
| Tablet screenshots (7" / 10") | *(optional)* | — | — | Skip for v1.0; phone-only is fine. |
| Promo video | *(optional)* | YouTube URL | — | Skip. |

### Screenshots — what to capture

Boot the release build on a phone or emulator (1080×1920 portrait is
ideal), and capture these five screens. Two is the minimum, eight is
the maximum.

1. **Home screen** — title, balance card, level list. This is your
   "hero" shot; put it first.
2. **Game in progress** — a 6-digit vault with three or four guess
   rows visible (mix of hits, closes, and misses). Shows the core
   mechanic.
3. **Vault Opened celebration** — the gold-shimmer "+5 oz" moment.
   Sells the satisfaction.
4. **Duel mode race** — score panel showing "YOU 3/10  vs  BOT 4/10"
   with at least one guess each. Sells the multiplayer angle.
5. **Balance / treasure screen** — gold bars and the heist stats.
   Sells the meta-progress.

Quick tip: in Android Studio's emulator, **Cmd + S** captures a
screenshot at native resolution into `~/Desktop`. Crop them to remove
the OS status bar if you'd rather show a clean game-only frame.

## Quick paste-checklist

When the form goes green, you've completed:

- [ ] App name
- [ ] Short description
- [ ] Full description
- [ ] App icon (512×512 PNG)
- [ ] Feature graphic (1024×500 PNG)
- [ ] At least 2 phone screenshots
- [ ] App or Game = Game
- [ ] Category = Puzzle
- [ ] Tags (up to 5)
- [ ] Contact email
- [ ] Privacy policy URL *(once GitHub Pages is live)*
- [ ] **Save**

## Where the privacy policy URL goes

Two places — same URL in both:

1. Main store listing → **Privacy policy URL**
2. App content → **Privacy policy** (separate sub-page)

URL pattern after Pages is live:
```
https://t-innovations.github.io/vault-support/privacy-android.html
```
