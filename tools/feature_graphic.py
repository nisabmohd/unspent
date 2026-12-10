"""Builds the Play Store feature graphic (1024 x 500) in the look of the phone shots (tools/store_shots.py)
and of Asusual's (user, 2026-12-10: plain and type-led like the big ride and delivery apps' store pages,
not a centred tile): the logo's burgundy as the page; on the left the mark and the name small, then
the line large, left-aligned, saying what the app does; on the right the Today screen rising from the
bottom edge with round top corners. No frame, shadow or tilt.

usage: python3 tools/feature_graphic.py <folder with the raw shots> [out file]
Takes today.png from the raw shots (`python3 tools/capture.py`, build/shots/). Writes
release/feature-graphic-1024x500.png, the fastlane copy and design/logo/play-feature-graphic-1024x500.png.
Needs Pillow; the mark is taken from release/icon-512.png (tools/unspent_mark.py), so it is the store
icon's drawing."""
import os
import sys

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RAW = sys.argv[1]
OUTS = [sys.argv[2]] if len(sys.argv) > 2 else [
    os.path.join(ROOT, "release", "feature-graphic-1024x500.png"),
    os.path.join(ROOT, "fastlane", "metadata", "android", "en-US", "images", "featureGraphic.png"),
    os.path.join(ROOT, "design", "logo", "play-feature-graphic-1024x500.png"),
]
FONT = os.path.join(ROOT, "app", "src", "main", "res", "font", "lexend.ttf")
W, H = 1024, 500
SS = 2                                  # drawn at twice the size, then scaled down

BURGUNDY = (0xA3, 0x29, 0x4A)           # the logo's tile (burrow-icon.zip)
WHITE = (0xFF, 0xFF, 0xFF)
PALE = (0xFC, 0xD4, 0xDE)

SIDE = 72                               # text inset
MARK_W = 48                             # the mound beside the name (wide and low)
HEAD = ["Track spending.", "Pay bills on time."]
HEAD_SIZE, HEAD_LINE = 54, 64
SUB = "Reads your bank messages. Data stays on your phone."
SUB_SIZE = 20
SCREEN_X, SCREEN_TOP, SCREEN_W, SCREEN_R = 640, 64, 312, 26
RAW_W, RAW_H, RAW_BAR = 1080, 2400, 110


def font(size, weight):
    f = ImageFont.truetype(FONT, size * SS)
    f.set_variation_by_axes([weight])
    return f


def mark(px, color):
    """The mark from release/icon-512.png, `px` wide, in [color], cropped to their own box."""
    icon = Image.open(os.path.join(ROOT, "release", "icon-512.png")).convert("L")
    lo, hi = icon.getpixel((4, 4)), icon.getextrema()[1]
    m = icon.point(lambda v: max(0, min(255, round((v - lo) * 255 / (hi - lo)))))
    m = m.crop(m.getbbox())
    m = m.resize((px, round(px * m.height / m.width)), Image.LANCZOS)
    out = Image.new("RGBA", m.size, color + (0,))
    out.putalpha(m)
    return out


img = Image.new("RGBA", (W * SS, H * SS), BURGUNDY + (255,))
d = ImageDraw.Draw(img)

# The mark and the name, small, on one line.
name_f = font(30, 600)
logo = mark(MARK_W * SS, WHITE)
name_y = 96
img.alpha_composite(logo, (SIDE * SS, name_y * SS - logo.height // 2))
d.text(((SIDE + MARK_W + 14) * SS, name_y * SS), "Unspent", font=name_f, fill=WHITE, anchor="lm")

# The line, large; it must stay clear of the screen.
y = 170
for line in HEAD:
    assert SIDE + d.textlength(line, font=font(HEAD_SIZE, 600)) / SS <= SCREEN_X - 32, f"too long: {line!r}"
    d.text((SIDE * SS, y * SS), line, font=font(HEAD_SIZE, 600), fill=WHITE, anchor="lt")
    y += HEAD_LINE
assert SIDE + d.textlength(SUB, font=font(SUB_SIZE, 400)) / SS <= SCREEN_X - 32, "sub too long"
d.text((SIDE * SS, (y + 22) * SS), SUB, font=font(SUB_SIZE, 400), fill=PALE, anchor="lt")

# The Today screen, without its status bar, running off the bottom edge.
raw = Image.open(os.path.join(RAW, "today.png")).convert("RGB").crop((0, RAW_BAR, RAW_W, RAW_H))
sw = SCREEN_W * SS
sh = round(sw * raw.height / raw.width)
visible = (H - SCREEN_TOP) * SS
scr = raw.resize((sw, sh), Image.LANCZOS).crop((0, 0, sw, visible))
r = SCREEN_R * SS
m = Image.new("L", (sw, visible + r), 0)
ImageDraw.Draw(m).rounded_rectangle((0, 0, sw - 1, visible + r - 1), r, fill=255)
img.paste(scr, (SCREEN_X * SS, SCREEN_TOP * SS), m.crop((0, 0, sw, visible)))

final = img.convert("RGB").resize((W, H), Image.LANCZOS)
for out in OUTS:
    final.save(out, optimize=True)
    print(os.path.relpath(out, ROOT))
