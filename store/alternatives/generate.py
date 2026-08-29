#!/usr/bin/env python3
"""
Generate 10 app-icon variants (512x512) and 10 feature-graphic variants
(1024x500) for the Vault store listing. Outputs SVG sources alongside
PNGs (PNGs produced by the companion bash script that calls
ImageMagick's `convert`).

All variants share the warm cream/sand/gold palette from the in-app
build so the store-listing assets feel like one family.
"""
import os
import math
import textwrap

C = {
    "bg":         "#E6E0D4",
    "bg_dark":    "#C4BFB4",
    "bg_light":   "#FFF8E8",
    "text":       "#5A4A36",
    "text_soft":  "#A89878",
    "text_muted": "#7A6A52",
    "accent":     "#D4AF37",
    "accent_lt":  "#FBE17B",
    "accent_dk":  "#A08038",
    "accent_ink": "#3A2C00",
    "white":      "#FFFFFF",
}

OUT = os.path.dirname(os.path.abspath(__file__))


# ──────────────────────────────────────────────────────────────────────
# shared SVG fragments
# ──────────────────────────────────────────────────────────────────────

def gradient_defs(extra=""):
    return f"""
  <defs>
    <linearGradient id="bgGrad" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="{C['bg_light']}"/>
      <stop offset="1" stop-color="{C['bg']}"/>
    </linearGradient>
    <linearGradient id="bodyGrad" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="{C['bg_light']}"/>
      <stop offset="1" stop-color="{C['bg_dark']}"/>
    </linearGradient>
    <radialGradient id="dialGrad" cx="38%" cy="32%">
      <stop offset="0" stop-color="{C['accent_lt']}"/>
      <stop offset="0.55" stop-color="{C['accent']}"/>
      <stop offset="1" stop-color="{C['accent_dk']}"/>
    </radialGradient>
    <radialGradient id="dialInnerGrad" cx="40%" cy="35%">
      <stop offset="0" stop-color="#FFF1B1"/>
      <stop offset="1" stop-color="{C['accent']}"/>
    </radialGradient>
    <linearGradient id="goldText" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="{C['text']}"/>
      <stop offset="1" stop-color="{C['accent_dk']}"/>
    </linearGradient>
    <linearGradient id="goldShine" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="{C['accent_lt']}"/>
      <stop offset="0.5" stop-color="{C['accent']}"/>
      <stop offset="1" stop-color="{C['accent_dk']}"/>
    </linearGradient>
    <filter id="soft" x="-20%" y="-20%" width="140%" height="140%">
      <feGaussianBlur in="SourceAlpha" stdDeviation="6"/>
      <feOffset dx="6" dy="8" result="off"/>
      <feComponentTransfer><feFuncA type="linear" slope="0.4"/></feComponentTransfer>
      <feMerge><feMergeNode/><feMergeNode in="SourceGraphic"/></feMerge>
    </filter>
    {extra}
  </defs>
"""


def vault_dial(size=200, ticks=True, pointer_angle=-30):
    """Return a <g> that draws a complete dial (no body) centered at 0,0."""
    r = size / 2
    inner = r * 0.22
    pointer_len = r * 0.68
    tick_lines = []
    if ticks:
        for i in range(24):
            a = (i / 24) * 2 * math.pi
            x1, y1 = math.cos(a) * (r * 0.84), math.sin(a) * (r * 0.84)
            x2, y2 = math.cos(a) * (r * 0.96), math.sin(a) * (r * 0.96)
            w = 2.5 if i % 6 == 0 else 1.4
            tick_lines.append(
                f'<line x1="{x1:.2f}" y1="{y1:.2f}" x2="{x2:.2f}" y2="{y2:.2f}" '
                f'stroke="{C["accent_ink"]}" stroke-width="{w}" '
                f'stroke-linecap="round" opacity="0.85"/>'
            )
    return f'''
    <g>
      <circle r="{r}" fill="url(#dialGrad)"/>
      {''.join(tick_lines)}
      <g transform="rotate({pointer_angle})">
        <line x1="0" y1="0" x2="0" y2="-{pointer_len:.2f}" stroke="{C['accent_ink']}"
              stroke-width="{r * 0.06:.2f}" stroke-linecap="round"/>
        <circle cx="0" cy="-{pointer_len:.2f}" r="{r * 0.06:.2f}" fill="{C['accent_ink']}"/>
      </g>
      <circle r="{inner:.2f}" fill="url(#dialInnerGrad)"/>
      <circle r="{inner * 0.45:.2f}" fill="{C['accent_ink']}"/>
    </g>
    '''


def vault_body(w, h, rx=46, bolts=True, handle=True, opening=False):
    """Vault rectangle with inner panel + optional bolts and handle."""
    inner_x = w * 0.10
    inner_y = h * 0.13
    inner_w = w - inner_x * 2
    inner_h = h - inner_y * 2
    bolt_inset = w * 0.07
    bolt_circles = ""
    if bolts:
        for x, y in [(bolt_inset, bolt_inset),
                     (w - bolt_inset, bolt_inset),
                     (bolt_inset, h - bolt_inset),
                     (w - bolt_inset, h - bolt_inset)]:
            bolt_circles += (
                f'<circle cx="{x:.2f}" cy="{y:.2f}" r="{w * 0.013:.2f}" '
                f'fill="{C["accent_dk"]}" opacity="0.55"/>'
            )
    handle_g = ""
    if handle and not opening:
        cy = h - bolt_inset * 0.6
        bar_w = w * 0.23
        handle_g = f'''
        <g transform="translate({w/2:.2f} {cy:.2f})">
          <rect x="-{bar_w:.2f}" y="-{w*0.018:.2f}" width="{2*bar_w:.2f}"
                height="{w*0.036:.2f}" rx="{w*0.02:.2f}" fill="{C['bg_light']}"
                stroke="{C['accent_dk']}" stroke-opacity="0.25"/>
          <circle cx="-{bar_w:.2f}" cy="0" r="{w*0.022:.2f}"
                  fill="{C['bg_light']}" stroke="{C['accent_dk']}" stroke-opacity="0.25"/>
          <circle cx="{bar_w:.2f}" cy="0" r="{w*0.022:.2f}"
                  fill="{C['bg_light']}" stroke="{C['accent_dk']}" stroke-opacity="0.25"/>
        </g>
        '''
    return f'''
    <g filter="url(#soft)">
      <rect x="0" y="0" width="{w:.2f}" height="{h:.2f}" rx="{rx}" fill="url(#bodyGrad)"/>
      <rect x="{inner_x:.2f}" y="{inner_y:.2f}" width="{inner_w:.2f}" height="{inner_h:.2f}"
            rx="{rx*0.7:.2f}" fill="{C['bg']}"/>
    </g>
    {bolt_circles}
    {handle_g}
    '''


def write(path, body):
    full = os.path.join(OUT, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, "w") as f:
        f.write(body)


# ──────────────────────────────────────────────────────────────────────
# 10 ICON VARIANTS — 512×512
# ──────────────────────────────────────────────────────────────────────

def icon_svg(content, with_bg=True):
    bg = f'<rect width="512" height="512" fill="url(#bgGrad)"/>' if with_bg else ""
    return f'''<?xml version="1.0" encoding="UTF-8"?>
<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="0 0 512 512">
{gradient_defs()}
  {bg}
  {content}
</svg>
'''


def icon_01_classic():
    """Refined classic — vault body + dial + handle."""
    body_w, body_h = 340, 320
    bx, by = (512 - body_w) / 2, (512 - body_h) / 2
    return icon_svg(f'''
  <g transform="translate({bx} {by})">
    {vault_body(body_w, body_h, rx=56)}
  </g>
  <g transform="translate(256 250)">{vault_dial(180)}</g>
  <circle cx="378" cy="118" r="6" fill="#5A9D3A" opacity="0.7"/>
  ''')


def icon_02_big_dial():
    """Dial only, fills most of the canvas."""
    return icon_svg(f'''
  <g transform="translate(256 256)">{vault_dial(440)}</g>
  ''')


def icon_03_v_monogram():
    """Bold gold V letterform on cream."""
    return icon_svg(f'''
  <g filter="url(#soft)">
    <rect x="48" y="48" width="416" height="416" rx="92" fill="url(#bodyGrad)"/>
  </g>
  <text x="256" y="370" text-anchor="middle"
        font-family="Inter,system-ui,sans-serif" font-weight="900"
        font-size="380" letter-spacing="-20" fill="url(#goldShine)">V</text>
  <circle cx="256" cy="406" r="14" fill="{C['accent_ink']}"/>
  ''')


def icon_04_combo_wheels():
    """Three stacked tumbler wheels showing 7-3-1."""
    return icon_svg(f'''
  <g filter="url(#soft)">
    <rect x="60" y="60" width="392" height="392" rx="72" fill="url(#bodyGrad)"/>
    <rect x="100" y="100" width="312" height="312" rx="44" fill="{C['bg']}"/>
  </g>
  <g font-family="Inter,system-ui,sans-serif" font-weight="900"
     font-size="120" text-anchor="middle" fill="url(#goldShine)">
    <g transform="translate(176 176)">
      <circle r="60" fill="url(#dialGrad)"/>
      <text y="40">7</text>
    </g>
    <g transform="translate(336 176)">
      <circle r="60" fill="url(#dialGrad)"/>
      <text y="40">3</text>
    </g>
    <g transform="translate(256 336)">
      <circle r="60" fill="url(#dialGrad)"/>
      <text y="40">1</text>
    </g>
  </g>
  ''')


def icon_05_padlock():
    """Combination padlock silhouette."""
    return icon_svg(f'''
  <g filter="url(#soft)">
    <!-- Shackle -->
    <path d="M 176,176 Q 176,80 256,80 Q 336,80 336,176 L 336,210 L 296,210 L 296,180
             Q 296,120 256,120 Q 216,120 216,180 L 216,210 L 176,210 Z"
          fill="url(#bodyGrad)"/>
    <!-- Body -->
    <rect x="120" y="200" width="272" height="272" rx="50" fill="url(#bodyGrad)"/>
  </g>
  <g transform="translate(256 336)">{vault_dial(200)}</g>
  ''')


def icon_06_numpad():
    """3x3 + 0 numeric keypad like the in-game pad."""
    btns = ""
    for i, n in enumerate([1,2,3,4,5,6,7,8,9]):
        col = i % 3
        row = i // 3
        x = 130 + col * 84
        y = 140 + row * 84
        btns += f'''
        <circle cx="{x}" cy="{y}" r="34" fill="url(#dialGrad)"/>
        <text x="{x}" y="{y+12}" text-anchor="middle" font-family="Inter,system-ui,sans-serif"
              font-weight="900" font-size="36" fill="{C['accent_ink']}">{n}</text>
        '''
    btns += f'''
    <circle cx="214" cy="392" r="34" fill="url(#dialGrad)"/>
    <text x="214" y="404" text-anchor="middle" font-family="Inter,system-ui,sans-serif"
          font-weight="900" font-size="36" fill="{C['accent_ink']}">0</text>
    '''
    return icon_svg(f'''
  <g filter="url(#soft)">
    <rect x="48" y="48" width="416" height="416" rx="84" fill="url(#bodyGrad)"/>
  </g>
  {btns}
  ''')


def icon_07_coin():
    """Big oz coin."""
    return icon_svg(f'''
  <g filter="url(#soft)">
    <circle cx="256" cy="256" r="200" fill="url(#dialGrad)"/>
    <circle cx="256" cy="256" r="200" fill="none" stroke="{C['accent_dk']}" stroke-width="4"/>
    <circle cx="256" cy="256" r="160" fill="none" stroke="{C['accent_dk']}" stroke-width="2" opacity="0.5"/>
  </g>
  <text x="256" y="262" text-anchor="middle" dominant-baseline="middle"
        font-family="Inter,system-ui,sans-serif" font-weight="900" font-size="160"
        fill="{C['accent_ink']}" letter-spacing="-6">oz</text>
  <circle cx="200" cy="200" r="22" fill="{C['accent_lt']}" opacity="0.55"/>
  ''')


def icon_08_open_vault():
    """Vault with door slightly open and gold light spilling."""
    return icon_svg(f'''
  <defs>
    <radialGradient id="lightBeam" cx="30%" cy="50%">
      <stop offset="0" stop-color="{C['accent_lt']}" stop-opacity="0.8"/>
      <stop offset="1" stop-color="{C['accent_lt']}" stop-opacity="0"/>
    </radialGradient>
  </defs>
  <g filter="url(#soft)">
    <rect x="86" y="100" width="340" height="320" rx="56" fill="url(#bodyGrad)"/>
    <rect x="116" y="130" width="280" height="260" rx="40" fill="{C['accent_ink']}"/>
  </g>
  <!-- Light spill -->
  <path d="M 116,130 L 396,130 L 396,390 L 116,390 Z" fill="url(#lightBeam)"/>
  <!-- Open door (rotated open) -->
  <g transform="translate(116 260) rotate(-25)">
    <rect x="-100" y="-130" width="200" height="260" rx="36" fill="url(#bodyGrad)"
          stroke="{C['accent_dk']}" stroke-opacity="0.3"/>
    <g transform="translate(0 0)">{vault_dial(120)}</g>
  </g>
  <!-- Coins inside -->
  <g transform="translate(310 260)">
    <circle r="36" fill="url(#dialGrad)"/>
    <text y="14" text-anchor="middle" font-family="Inter,system-ui,sans-serif"
          font-weight="900" font-size="34" fill="{C['accent_ink']}">$</text>
  </g>
  ''')


def icon_09_circle_digits():
    """0-9 in a ring with three highlighted (the secret)."""
    nodes = ""
    secret = {2, 5, 7}
    for i in range(10):
        a = -math.pi / 2 + (i / 10) * 2 * math.pi
        x = 256 + math.cos(a) * 160
        y = 256 + math.sin(a) * 160
        if i in secret:
            nodes += f'''
            <circle cx="{x:.2f}" cy="{y:.2f}" r="40" fill="url(#dialGrad)"/>
            <text x="{x:.2f}" y="{y+14:.2f}" text-anchor="middle"
                  font-family="Inter,system-ui,sans-serif" font-weight="900" font-size="40"
                  fill="{C['accent_ink']}">{i}</text>
            '''
        else:
            nodes += f'''
            <circle cx="{x:.2f}" cy="{y:.2f}" r="32" fill="{C['bg']}"
                    stroke="{C['accent_dk']}" stroke-opacity="0.3"/>
            <text x="{x:.2f}" y="{y+12:.2f}" text-anchor="middle"
                  font-family="Inter,system-ui,sans-serif" font-weight="900" font-size="34"
                  fill="{C['text_soft']}">{i}</text>
            '''
    return icon_svg(f'''
  <g filter="url(#soft)">
    <rect x="48" y="48" width="416" height="416" rx="84" fill="url(#bodyGrad)"/>
  </g>
  {nodes}
  ''')


def icon_10_minimal_v():
    """Flat modern: V mark with a tiny dial dot."""
    return icon_svg(f'''
  <rect width="512" height="512" fill="{C['accent']}"/>
  <path d="M 130,140 L 256,400 L 382,140 L 326,140 L 256,290 L 186,140 Z"
        fill="{C['accent_ink']}"/>
  <circle cx="256" cy="395" r="22" fill="{C['accent_lt']}"/>
  <circle cx="256" cy="395" r="9" fill="{C['accent_ink']}"/>
  ''', with_bg=False)


ICONS = [
    ("icon_01_classic.svg",       icon_01_classic),
    ("icon_02_big_dial.svg",      icon_02_big_dial),
    ("icon_03_v_monogram.svg",    icon_03_v_monogram),
    ("icon_04_combo_wheels.svg",  icon_04_combo_wheels),
    ("icon_05_padlock.svg",       icon_05_padlock),
    ("icon_06_numpad.svg",        icon_06_numpad),
    ("icon_07_coin.svg",          icon_07_coin),
    ("icon_08_open_vault.svg",    icon_08_open_vault),
    ("icon_09_circle_digits.svg", icon_09_circle_digits),
    ("icon_10_minimal_v.svg",     icon_10_minimal_v),
]


# ──────────────────────────────────────────────────────────────────────
# 10 FEATURE GRAPHIC VARIANTS — 1024×500
# (No "OFFLINE" or "NO ADS" copy anywhere.)
# ──────────────────────────────────────────────────────────────────────

def feature_svg(content, with_bg=True, bg_grad=True):
    if with_bg:
        bg = (f'<rect width="1024" height="500" fill="url(#bgGrad)"/>'
              if bg_grad
              else f'<rect width="1024" height="500" fill="{C["bg"]}"/>')
    else:
        bg = ""
    return f'''<?xml version="1.0" encoding="UTF-8"?>
<svg xmlns="http://www.w3.org/2000/svg" width="1024" height="500" viewBox="0 0 1024 500">
{gradient_defs()}
  {bg}
  {content}
</svg>
'''


# Helper: render the wordmark "VAULT" + tagline in a controlled position.
def wordmark(x, y, size=120, anchor="start", tagline_top="THE HEIST GAME", tagline_under=None):
    tagline_top_el = ""
    tagline_under_el = ""
    if tagline_top:
        tagline_top_el = f'''<text x="{x}" y="{y - size*0.7:.0f}" text-anchor="{anchor}"
            font-family="Inter,system-ui,sans-serif" font-weight="900" font-size="{size*0.18:.0f}"
            fill="{C['text_soft']}" letter-spacing="{size*0.05:.0f}">{tagline_top}</text>'''
    if tagline_under:
        tagline_under_el = f'''<text x="{x}" y="{y + size*0.30:.0f}" text-anchor="{anchor}"
            font-family="Inter,system-ui,sans-serif" font-weight="700" font-size="{size*0.16:.0f}"
            fill="{C['text_muted']}" letter-spacing="{size*0.025:.0f}">{tagline_under}</text>'''
    return f'''
    {tagline_top_el}
    <text x="{x}" y="{y}" text-anchor="{anchor}"
          font-family="Inter,system-ui,sans-serif" font-weight="900" font-size="{size}"
          letter-spacing="-{size*0.05:.0f}" fill="url(#goldText)">VAULT</text>
    {tagline_under_el}
    '''


def feat_01_title_left_vault_right():
    body_w, body_h = 280, 280
    return feature_svg(f'''
  <g transform="translate(680 110)">
    {vault_body(body_w, body_h, rx=42)}
  </g>
  <g transform="translate({680 + body_w/2} {110 + body_h/2 - 30})">
    {vault_dial(160)}
  </g>
  {wordmark(72, 280, size=140, tagline_top="CRACK THE CODE", tagline_under="THE HEIST GAME")}
  ''')


def feat_02_centered_title_dial_behind():
    return feature_svg(f'''
  <g transform="translate(512 270)" opacity="0.18">
    {vault_dial(420)}
  </g>
  <g>
    <text x="512" y="200" text-anchor="middle"
          font-family="Inter,system-ui,sans-serif" font-weight="900" font-size="32"
          fill="{C['text_soft']}" letter-spacing="10">CRACK THE CODE</text>
    <text x="512" y="310" text-anchor="middle"
          font-family="Inter,system-ui,sans-serif" font-weight="900" font-size="180"
          letter-spacing="-9" fill="url(#goldText)">VAULT</text>
    <text x="512" y="370" text-anchor="middle"
          font-family="Inter,system-ui,sans-serif" font-weight="700" font-size="22"
          fill="{C['text_muted']}" letter-spacing="6">THE HEIST GAME</text>
  </g>
  ''')


def feat_03_diagonal_split():
    return feature_svg(f'''
  <defs>
    <linearGradient id="goldFill" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="{C['accent_lt']}"/>
      <stop offset="1" stop-color="{C['accent_dk']}"/>
    </linearGradient>
  </defs>
  <polygon points="540,0 1024,0 1024,500 460,500" fill="url(#goldFill)"/>
  <g transform="translate(770 250)">
    {vault_dial(280)}
  </g>
  {wordmark(64, 280, size=140, tagline_top="CRACK THE CODE", tagline_under="THE HEIST GAME")}
  ''', bg_grad=True)


def feat_04_three_vaults():
    out = ""
    for i, x in enumerate([180, 512, 844]):
        out += f'''
        <g transform="translate({x-90} 180)">
          {vault_body(180, 180, rx=28)}
        </g>
        <g transform="translate({x} {180 + 90 - 12})">
          {vault_dial(110, pointer_angle=-30 + i*40)}
        </g>
        '''
    return feature_svg(f'''
  {out}
  <text x="512" y="60" text-anchor="middle"
        font-family="Inter,system-ui,sans-serif" font-weight="900" font-size="22"
        fill="{C['text_soft']}" letter-spacing="8">TEN LEVELS · ONE HEIST</text>
  <text x="512" y="450" text-anchor="middle"
        font-family="Inter,system-ui,sans-serif" font-weight="900" font-size="64"
        letter-spacing="-3" fill="url(#goldText)">VAULT</text>
  ''')


def feat_05_title_only():
    return feature_svg(f'''
  <text x="512" y="290" text-anchor="middle"
        font-family="Inter,system-ui,sans-serif" font-weight="900" font-size="240"
        letter-spacing="-12" fill="url(#goldText)">VAULT</text>
  <text x="512" y="345" text-anchor="middle"
        font-family="Inter,system-ui,sans-serif" font-weight="700" font-size="22"
        fill="{C['text_muted']}" letter-spacing="14">THE HEIST GAME</text>
  ''')


def feat_06_dial_closeup():
    return feature_svg(f'''
  <g transform="translate(800 250)">
    {vault_dial(540)}
  </g>
  {wordmark(64, 260, size=130, tagline_top="CRACK THE CODE", tagline_under="THE HEIST GAME")}
  ''')


def feat_07_coin_shower():
    coins = ""
    import random
    rng = random.Random(7)
    for _ in range(14):
        x = rng.randint(20, 1004)
        y = rng.randint(20, 480)
        r = rng.randint(18, 36)
        rot = rng.randint(-30, 30)
        coins += f'''
        <g transform="translate({x} {y}) rotate({rot})" opacity="0.85">
          <circle r="{r}" fill="url(#dialGrad)"/>
          <text y="{r*0.35:.0f}" text-anchor="middle" font-family="Inter,system-ui,sans-serif"
                font-weight="900" font-size="{r*0.9:.0f}" fill="{C['accent_ink']}">oz</text>
        </g>
        '''
    return feature_svg(f'''
  {coins}
  <rect x="240" y="170" width="544" height="160" rx="22" fill="{C['bg_light']}"
        opacity="0.92" stroke="{C['bg_dark']}" stroke-width="1"/>
  <text x="512" y="240" text-anchor="middle"
        font-family="Inter,system-ui,sans-serif" font-weight="900" font-size="28"
        fill="{C['text_soft']}" letter-spacing="9">CRACK THE CODE</text>
  <text x="512" y="305" text-anchor="middle"
        font-family="Inter,system-ui,sans-serif" font-weight="900" font-size="78"
        letter-spacing="-4" fill="url(#goldText)">VAULT</text>
  ''')


def feat_08_tumblers():
    """Slot-style number tumblers."""
    secret = [3, 7, 1, 9, 5]
    digits = ""
    for i, n in enumerate(secret):
        x = 260 + i * 100
        digits += f'''
        <rect x="{x-38}" y="200" width="76" height="120" rx="14"
              fill="url(#dialGrad)" stroke="{C['accent_dk']}" stroke-opacity="0.3"/>
        <text x="{x}" y="288" text-anchor="middle" font-family="Inter,system-ui,sans-serif"
              font-weight="900" font-size="76" fill="{C['accent_ink']}">{n}</text>
        '''
    return feature_svg(f'''
  <text x="512" y="120" text-anchor="middle"
        font-family="Inter,system-ui,sans-serif" font-weight="900" font-size="72"
        letter-spacing="-3" fill="url(#goldText)">VAULT</text>
  <text x="512" y="160" text-anchor="middle"
        font-family="Inter,system-ui,sans-serif" font-weight="700" font-size="18"
        fill="{C['text_muted']}" letter-spacing="6">THE HEIST GAME</text>
  {digits}
  <text x="512" y="380" text-anchor="middle"
        font-family="Inter,system-ui,sans-serif" font-weight="700" font-size="18"
        fill="{C['text_soft']}" letter-spacing="6">CAN YOU CRACK IT?</text>
  ''')


def feat_09_padlock_wide():
    return feature_svg(f'''
  <g transform="translate(820 260)" filter="url(#soft)">
    <!-- Shackle -->
    <path d="M -70,-110 Q -70,-180 0,-180 Q 70,-180 70,-110 L 70,-90 L 50,-90
             L 50,-110 Q 50,-160 0,-160 Q -50,-160 -50,-110 L -50,-90 L -70,-90 Z"
          fill="url(#bodyGrad)"/>
    <!-- Body -->
    <rect x="-110" y="-100" width="220" height="220" rx="34" fill="url(#bodyGrad)"/>
    <g transform="translate(0 10)">{vault_dial(150)}</g>
  </g>
  {wordmark(72, 260, size=140, tagline_top="CRACK THE CODE", tagline_under="THE HEIST GAME")}
  ''')


def feat_10_emblem_minimal():
    return feature_svg(f'''
  <g transform="translate(180 250)">
    <circle r="120" fill="url(#dialGrad)" filter="url(#soft)"/>
    <text y="40" text-anchor="middle"
          font-family="Inter,system-ui,sans-serif" font-weight="900" font-size="160"
          fill="{C['accent_ink']}" letter-spacing="-8">V</text>
  </g>
  <g>
    <text x="360" y="240" text-anchor="start"
          font-family="Inter,system-ui,sans-serif" font-weight="900" font-size="120"
          letter-spacing="-6" fill="url(#goldText)">VAULT</text>
    <line x1="360" y1="265" x2="540" y2="265" stroke="{C['accent_dk']}" stroke-width="3"/>
    <text x="360" y="305" text-anchor="start"
          font-family="Inter,system-ui,sans-serif" font-weight="700" font-size="22"
          fill="{C['text_muted']}" letter-spacing="6">THE HEIST GAME</text>
  </g>
  ''')


FEATURES = [
    ("feature_01_title_vault.svg",    feat_01_title_left_vault_right),
    ("feature_02_centered_dial.svg",  feat_02_centered_title_dial_behind),
    ("feature_03_diagonal.svg",       feat_03_diagonal_split),
    ("feature_04_three_vaults.svg",   feat_04_three_vaults),
    ("feature_05_title_only.svg",     feat_05_title_only),
    ("feature_06_dial_closeup.svg",   feat_06_dial_closeup),
    ("feature_07_coin_shower.svg",    feat_07_coin_shower),
    ("feature_08_tumblers.svg",       feat_08_tumblers),
    ("feature_09_padlock.svg",        feat_09_padlock_wide),
    ("feature_10_emblem.svg",         feat_10_emblem_minimal),
]


# ──────────────────────────────────────────────────────────────────────
# Main
# ──────────────────────────────────────────────────────────────────────

def main():
    for name, fn in ICONS:
        write(name, fn())
    for name, fn in FEATURES:
        write(name, fn())
    print(f"Wrote {len(ICONS)} icon SVGs and {len(FEATURES)} feature SVGs to {OUT}")


if __name__ == "__main__":
    main()
