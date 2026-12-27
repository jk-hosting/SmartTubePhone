"""Generates the launcher and adaptive-foreground icons into src/main/res (RotateButton style)."""
import os
import sys
from PIL import Image, ImageDraw

RES = sys.argv[1] if len(sys.argv) > 1 and not sys.argv[1].startswith("--") else os.path.join(os.path.dirname(__file__), "..", "src", "main", "res")
SS = 8  # supersampling factor
DENSITIES = {"mdpi": 1.0, "hdpi": 1.5, "xhdpi": 2.0, "xxhdpi": 3.0, "xxxhdpi": 4.0}
BG = (27, 34, 48, 255)        # #1B2230
TEXT = (236, 239, 244, 255)   # #ECEFF4
ACCENT = (110, 168, 254, 255) # #6EA8FE


def glyph(d, cx, cy, r, stroke):
    """A rounded screen outline with an accent play triangle. r = half width of the screen."""
    w, h = r * 2, r * 1.42
    d.rounded_rectangle([cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2],
                        radius=h * 0.26, outline=TEXT, width=int(stroke))
    t = h * 0.40  # triangle height
    tri = [(cx - t * 0.42, cy - t / 2), (cx - t * 0.42, cy + t / 2), (cx + t * 0.58, cy)]
    d.polygon(tri, fill=ACCENT)
    # small stand under the screen
    sw = w * 0.30
    d.rounded_rectangle([cx - sw / 2, cy + h / 2 + stroke * 1.1, cx + sw / 2, cy + h / 2 + stroke * 2.1],
                        radius=stroke * 0.5, fill=TEXT)


def render(size_px, fn):
    big = Image.new("RGBA", (size_px * SS, size_px * SS), (0, 0, 0, 0))
    fn(ImageDraw.Draw(big), size_px * SS)
    return big.resize((size_px, size_px), Image.LANCZOS)


def legacy(d, s):
    d.rounded_rectangle([0, 0, s - 1, s - 1], radius=s * 0.23, fill=BG)
    glyph(d, s / 2, s / 2 - s * 0.03, s * 0.30, s * 0.062)


def round_legacy(d, s):
    d.ellipse([0, 0, s - 1, s - 1], fill=BG)
    glyph(d, s / 2, s / 2 - s * 0.03, s * 0.28, s * 0.058)


def foreground(d, s):  # 108dp canvas, keep inside the 66dp safe zone
    glyph(d, s / 2, s / 2 - s * 0.02, s * 0.20, s * 0.042)


for name, scale in DENSITIES.items():
    mip = os.path.join(RES, "mipmap-" + name)
    os.makedirs(mip, exist_ok=True)
    render(int(48 * scale), legacy).save(os.path.join(mip, "ic_launcher.png"))
    render(int(48 * scale), round_legacy).save(os.path.join(mip, "ic_launcher_round.png"))
    render(int(108 * scale), foreground).save(os.path.join(mip, "ic_launcher_fg.png"))

anydpi = os.path.join(RES, "mipmap-anydpi-v26")
os.makedirs(anydpi, exist_ok=True)
xml = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/stp_icon_bg" />
    <foreground android:drawable="@mipmap/ic_launcher_fg" />
    <monochrome android:drawable="@mipmap/ic_launcher_fg" />
</adaptive-icon>
"""
for n in ("ic_launcher.xml", "ic_launcher_round.xml"):
    with open(os.path.join(anydpi, n), "w") as f:
        f.write(xml)

if "--preview" in sys.argv:
    render(512, legacy).save("icon-preview.png")
print("icons written")
