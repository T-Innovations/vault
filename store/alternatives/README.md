# Vault — store-asset alternatives

20 alternates total — 10 app icons (512×512 PNG) and 10 feature
graphics (1024×500 PNG). All RGB sRGB, alpha removed, ready to upload
to Play Console as-is.

Regenerate any of them with `python3 generate.py` then re-run the
`convert` loop in this folder; SVG sources sit alongside the PNGs.

## App icons (512 × 512)

| # | File | Concept |
| - | --- | --- |
| 1 | `icon_01_classic.png` | Refined classic — vault body, dial, handle, neumorphic. Most "obvious" Vault. |
| 2 | `icon_02_big_dial.png` | Just the dial, fills the canvas. Bold, instantly readable at small sizes. |
| 3 | `icon_03_v_monogram.png` | Giant gold V letterform on cream. Strong type-led identity. |
| 4 | `icon_04_combo_wheels.png` | Three tumbler wheels showing 7-3-1. Hints at gameplay. |
| 5 | `icon_05_padlock.png` | Padlock silhouette with combination dial as the body. |
| 6 | `icon_06_numpad.png` | 0–9 numeric keypad in gold. Mirrors the in-game numpad. |
| 7 | `icon_07_coin.png` | Big oz coin. Plays up the heist-loot angle. |
| 8 | `icon_08_open_vault.png` | Vault with door swung open and gold light spilling out. |
| 9 | `icon_09_circle_digits.png` | 0–9 in a ring with three digits highlighted (the "secret"). |
| 10 | `icon_10_minimal_v.png` | Flat modern: gold V on solid gold, tiny dial dot. Most modern feel. |

## Feature graphics (1024 × 500) — no "OFFLINE" / "NO ADS" copy

| # | File | Concept |
| - | --- | --- |
| 1 | `feature_01_title_vault.png` | Refined original: title block left, vault on the right. |
| 2 | `feature_02_centered_dial.png` | Big centered "VAULT" with a softly faded dial behind it. |
| 3 | `feature_03_diagonal.png` | Diagonal split — cream/title left, gold field with dial right. |
| 4 | `feature_04_three_vaults.png` | Three vaults in a row above a small wordmark. "Ten levels · one heist". |
| 5 | `feature_05_title_only.png` | Pure typography: massive "VAULT" + tagline, no imagery. Cleanest. |
| 6 | `feature_06_dial_closeup.png` | Extreme dial close-up filling the right 60%, title on the left. |
| 7 | `feature_07_coin_shower.png` | Scattered oz coins behind a centered title card. |
| 8 | `feature_08_tumblers.png` | Slot-style number tumblers showing 3-7-1-9-5 with title above. |
| 9 | `feature_09_padlock.png` | Big padlock-with-dial on the right, title block on the left. |
| 10 | `feature_10_emblem.png` | Minimalist editorial: V emblem + thin rule + wordmark. Lots of negative space. |

## How to pick

For the **icon**: at a 48 dp launcher size most of the detail in #1 / #5
/ #8 will disappear — they look great at full size but read as a blob
on a busy home screen. The strongest candidates for legibility on a
real phone are **#2 (big dial), #3 (V monogram), #7 (coin), and #10
(minimal V)**. If you want maximum recognisability that something
lock-related is happening, go with **#2**. If you want the strongest
brand identity, **#3** or **#10**.

For the **feature graphic**: Play crops it differently across surfaces
(banner, search result thumbnail, store-listing hero). Layouts with the
title weighted to one side survive that cropping best. **#1, #3, #5,
#6, #9** all do well there. **#5** is the safest bet if you're
unsure — it's all type, nothing to crop awkwardly.
