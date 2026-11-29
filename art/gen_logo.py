# Regenerate the wordmark vectors: python3 gen_logo.py
# Font source (OFL): https://github.com/google/fonts/raw/main/ofl/ebgaramond/EBGaramond%5Bwght%5D.ttf
# (the repo's bundled ebgaramond.ttf is the latin subset — no Greek glyphs).

"""Generate the Hermes wordmark as Android VectorDrawables (spec v2.2).

The logo: the Greek wordmark "λογο" / "φιλία" (two lines) set in the app's
own EB Garamond at weight 500 (Medium), upright, centered horizontally and
vertically in a square canvas. Light = black ink, dark = white ink.

Pipeline: HarfBuzz shapes each line (kerning + mark attachment for the
tonos), fontTools extracts the outlines of the wght=500 instance, and the
paths are transformed into the y-down viewport of a VectorDrawable.
"""
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.pens.boundsPen import BoundsPen
import uharfbuzz as hb

FONT = "/tmp/opencode/EBGaramond-full.ttf"
OUT_LIGHT = "/home/Ed/Nextcloud-Logophilia/Logophilia.eu/hermes/app/src/main/res/drawable/app_logo_light.xml"
OUT_DARK = "/home/Ed/Nextcloud-Logophilia/Logophilia.eu/hermes/app/src/main/res/drawable/app_logo_dark.xml"
# The Prince revival palette (user-specified 2026-11-28): light mode wears
# Pantone PMS 265 — the Purple Rain purple (#9063cd, 4.33:1 on white); dark
# mode wears Rich Gold (#c8b273, 8.22:1 on the dark surface).
FILL_LIGHT = "#9063cd"
FILL_DARK = "#c8b273"
VIEWPORT = 480  # square viewport; displayed at 120 dp on every density
INK_FRACTION = 0.80  # the ink block spans this share of the viewport
LINE_GAP_EM = 0.14  # clear ink gap between line 1 descenders and line 2 accents

lines = ["λογο", "φιλία"]

font = TTFont(FONT)
upm = font["head"].unitsPerEm
instanced = instantiateVariableFont(font, {"wght": 500}, inplace=False)
glyph_order = instanced.getGlyphOrder()
glyph_set = instanced.getGlyphSet()

blob = hb.Blob.from_file_path(FONT)
face = hb.Face(blob)
hbfont = hb.Font(face)
hbfont.set_variations({"wght": 500})

def shape(text):
    buf = hb.Buffer()
    buf.add_str(text)
    buf.guess_segment_properties()
    hb.shape(hbfont, buf)
    out = []
    x = 0
    for info, pos in zip(buf.glyph_infos, buf.glyph_positions):
        name = glyph_order[info.codepoint]
        out.append((name, x + pos.x_offset, pos.y_offset))
        x += pos.x_advance
    return out

def line_fragments(line):
    """Per-glyph path fragments and the line's ink bounds, font units,
    baseline at y=0, pen starting at x=0."""
    glyphs = shape(line)
    frags = []
    bounds = [None, None, None, None]
    for name, gx, gy in glyphs:
        pen = SVGPathPen(glyph_set, ntos=lambda v: f"{v:.2f}")
        glyph_set[name].draw(TransformPen(pen, (1, 0, 0, 1, gx, gy)))
        frags.append(pen.getCommands())
        bp = BoundsPen(glyph_set)
        glyph_set[name].draw(bp)
        if bp.bounds:
            x1, y1, x2, y2 = bp.bounds
            bounds[0] = gx + x1 if bounds[0] is None else min(bounds[0], gx + x1)
            bounds[1] = y1 if bounds[1] is None else min(bounds[1], y1)
            bounds[2] = gx + x2 if bounds[2] is None else max(bounds[2], gx + x2)
            bounds[3] = y2 if bounds[3] is None else max(bounds[3], y2)
    return frags, bounds

f1, b1 = line_fragments(lines[0])
f2, b2 = line_fragments(lines[1])

# Baseline distance: line 1's lowest ink clears line 2's highest ink
# (the tonos) by LINE_GAP_EM.
d_line = b1[1] - LINE_GAP_EM * upm - b2[3]  # line 2 sits BELOW line 1 (negative in y-up units)

block_top = max(b1[3], b2[3] + d_line)
block_bottom = min(b1[1], b2[1] + d_line)
block_h = block_top - block_bottom

scale = VIEWPORT * INK_FRACTION / block_h
ink = VIEWPORT * INK_FRACTION

def emit(glyphs, bounds, baseline_y):
    """Transform one line into viewport coordinates: the line's ink is
    centered horizontally, its baseline sits at baseline_y (font units,
    block coordinates y-up, block bottom = block_bottom)."""
    center_x = (bounds[0] + bounds[2]) / 2
    tx = VIEWPORT / 2 - scale * center_x
    ty = VIEWPORT / 2 + (ink / 2) - scale * (baseline_y - block_bottom)
    paths = []
    for name, gx, gy in glyphs:
        pen = SVGPathPen(glyph_set, ntos=lambda v: f"{v:.2f}")
        t = (scale, 0, 0, -scale, tx + scale * gx, ty - scale * gy)
        glyph_set[name].draw(TransformPen(pen, t))
        paths.append(pen.getCommands())
    return paths

paths1 = emit(shape(lines[0]), b1, 0)
paths2 = emit(shape(lines[1]), b2, d_line)

def xml(fill):
    parts = []
    for d in paths1 + paths2:
        if d.strip():
            parts.append(
                f'    <path\n        android:fillColor="{fill}"\n'
                f'        android:fillType="nonZero"\n'
                f'        android:pathData="{d}" />'
            )
    body = "\n".join(parts)
    return f'''<!-- The Hermes wordmark (§ Visual identity): "λογο" / "φιλία" in the
     app's own EB Garamond at weight 500 (Medium), upright, centered —
     generated from res/font/ebgaramond.ttf (HarfBuzz shaping, fontTools
     outlines). Resolution-independent; the dark variant is the same paths
     with white ink. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="120dp"
    android:height="120dp"
    android:viewportWidth="{VIEWPORT}"
    android:viewportHeight="{VIEWPORT}">
{body}
</vector>
'''

with open(OUT_LIGHT, "w") as f:
    f.write(xml(FILL_LIGHT))
with open(OUT_DARK, "w") as f:
    f.write(xml(FILL_DARK))

print("line1 paths:", len([p for p in paths1 if p.strip()]))
print("line2 paths:", len([p for p in paths2 if p.strip()]))
print("ink widths px:", round(scale * (b1[2] - b1[0])), round(scale * (b2[2] - b2[0])))
print("baseline distance px:", round(scale * d_line), "; block h px:", round(scale * block_h))
print("wrote", OUT_LIGHT, "and", OUT_DARK)
