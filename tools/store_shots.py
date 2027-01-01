"""Builds the Play Store shots in release/phone-screenshots/ (1080 x 1920) and copies them to fastlane.

Laid out as Asusual's (user, 2026-12-10: "the images are like Uber"): a bold two-line headline, centred,
saying plainly what the feature does (no slogans or brags), with its key phrase in pale rose; then the
app's screen, wide, running off the bottom edge with round top corners. No subtitle, phone frame,
shadow or tilt. The page is the logo's burgundy #A3294A; the dark-theme shot sits on a dark page.
The status bar (raw rows 0–110) never shows; a shot can start lower so what matters shows.

usage: python3 tools/store_shots.py <folder with the raw shots> [out folder]
Raw shots are 1080 x 2400, named today.png, capture.png, review.png, activity.png, bills.png,
insights.png, rules.png and today-dark.png; made by `python3 tools/capture.py`. A missing one is skipped.
Needs Pillow."""
import os
import shutil
import sys

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RAW = sys.argv[1]
OUT = sys.argv[2] if len(sys.argv) > 2 else os.path.join(ROOT, "release", "phone-screenshots")
FASTLANE = os.path.join(ROOT, "fastlane", "metadata", "android", "en-US", "images", "phoneScreenshots")
os.makedirs(OUT, exist_ok=True)
FONT = os.path.join(ROOT, "app", "src", "main", "res", "font", "lexend.ttf")

# raw name, out file, headline (two lines; *the key phrase* in pale rose), first raw row shown, dark page
shots = [
    ("today", "01-today.png", ["Your money", "*at a glance*"], 110, False),
    ("capture", "02-capture.png", ["Payments", "*record themselves*"], 110, False),
    ("review", "03-review.png", ["Check, then", "*save in one tap*"], 110, False),
    ("activity", "04-activity.png", ["Every payment,", "*easy to find*"], 110, False),
    ("bills", "05-bills.png", ["See every bill", "*before it is due*"], 110, False),
    ("insights", "06-insights.png", ["See where", "*your money goes*"], 110, False),
    ("rules", "07-rules.png", ["A new message?", "*Check it once*"], 110, False),
    ("today-dark", "08-today-dark.png", ["Your data", "*stays on your phone*"], 110, True),
]

W, H = 1080, 1920
HEAD_Y, HEAD_SIZE, HEAD_LINE = 118, 92, 106           # first line's top, size, line step
SCREEN_TOP, SCREEN_W, SCREEN_R = 400, 900, 52         # the screen runs from here off the bottom edge
RAW_W, RAW_H = 1080, 2400                             # emulator shot

PAGE = (0xA3, 0x29, 0x4A)                             # the logo's burgundy
PAGE_DARK = (0x3A, 0x12, 0x1E)                        # the same hue, dark, for the dark-theme shot
TITLE = (0xFF, 0xFF, 0xFF)
KEY = (0xFC, 0xD4, 0xDE)                              # the key phrase: pale rose


def font(size, weight):
    f = ImageFont.truetype(FONT, size)
    f.set_variation_by_axes([weight])
    return f


def headline(d, lines, f):
    """Centred lines; the parts between * are in [KEY]."""
    y = HEAD_Y
    for line in lines:
        parts = [(t, i % 2 == 1) for i, t in enumerate(line.split("*")) if t]
        width = sum(d.textlength(t, font=f) for t, _ in parts)
        assert width <= W - 120, f"headline line too long: {line!r}"
        x = (W - width) / 2
        for t, key in parts:
            d.text((x, y), t, font=f, fill=KEY if key else TITLE, anchor="lt")
            x += d.textlength(t, font=f)
        y += HEAD_LINE


hf = font(HEAD_SIZE, 600)
SH = H - SCREEN_TOP
SX = (W - SCREEN_W) // 2
k_scale = SCREEN_W / RAW_W

for n, (raw, out, lines, first_row, dark) in enumerate(shots, start=1):
    if not os.path.exists(os.path.join(RAW, raw + ".png")):
        print(f"skip {out}: no {raw}.png")
        continue
    img = Image.new("RGB", (W, H), PAGE_DARK if dark else PAGE)
    d = ImageDraw.Draw(img)
    headline(d, lines, hf)

    # The screen from [first_row] down, as much as fits.
    rows = round(SH / k_scale)
    src = Image.open(f"{RAW}/{raw}.png").convert("RGB").crop((0, first_row, RAW_W, min(RAW_H, first_row + rows)))
    scr = src.resize((SCREEN_W, round(src.height * k_scale)), Image.LANCZOS)
    # Round top corners only; drawn 4x for smooth edges.
    q = 4
    m = Image.new("L", (SCREEN_W * q, (scr.height + SCREEN_R) * q), 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, SCREEN_W * q - 1, (scr.height + SCREEN_R) * q - 1), SCREEN_R * q, fill=255)
    m = m.resize((SCREEN_W, scr.height + SCREEN_R), Image.LANCZOS).crop((0, 0, SCREEN_W, scr.height))
    img.paste(scr, (SX, SCREEN_TOP), m)
    img.save(f"{OUT}/{out}", optimize=True)
    if OUT == os.path.join(ROOT, "release", "phone-screenshots") and os.path.isdir(FASTLANE):
        shutil.copy(f"{OUT}/{out}", f"{FASTLANE}/{n}.png")
    print(out)
