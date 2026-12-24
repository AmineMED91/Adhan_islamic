"""Ajoute à Amiri Quran un caractère par numéro de verset (U+E001 à U+E11E, soit 1 à 286).

Certains téléphones n'assemblent pas le signe U+06DD avec les chiffres qui le suivent. Un caractère
unique par numéro s'affiche partout de la même façon.

Usage : python3 number_marks.py entree.ttf sortie.ttf   (demande fonttools)
"""
import sys

from fontTools.pens.boundsPen import BoundsPen
from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.ttLib import TTFont

FIRST = 0xE000
LAST_AYAH = 286
GAP = 40
HEIGHT = 430
MAX_WIDTH = 640

font = TTFont(sys.argv[1])
glyphs = font.getGlyphSet()
cmap = font.getBestCmap()
sign = cmap[0x06DD]


def bounds(name):
    pen = BoundsPen(glyphs)
    glyphs[name].draw(pen)
    return pen.bounds


left, bottom, right, top = bounds(sign)
center_x, center_y = (left + right) / 2, (bottom + top) / 2
digits = [cmap[0x0660 + d] for d in range(10)]
boxes = [bounds(d) for d in digits]
tallest = max(b[3] - b[1] for b in boxes)
middle = (min(b[1] for b in boxes) + max(b[3] for b in boxes)) / 2

for number in range(1, LAST_AYAH + 1):
    chosen = [int(c) for c in str(number)]
    width = sum(boxes[d][2] - boxes[d][0] for d in chosen) + GAP * (len(chosen) - 1)
    scale = min(HEIGHT / tallest, MAX_WIDTH / width)
    pen = TTGlyphPen(glyphs)
    pen.addComponent(sign, (1, 0, 0, 1, 0, 0))
    x = center_x - width * scale / 2
    for d in chosen:
        x0, _, x1, _ = boxes[d]
        pen.addComponent(digits[d], (scale, 0, 0, scale, round(x - x0 * scale), round(center_y - middle * scale)))
        x += (x1 - x0 + GAP) * scale
    name = f"ayah{number}"
    font.setGlyphOrder(font.getGlyphOrder() + [name])
    font["glyf"][name] = pen.glyph()
    font["hmtx"][name] = (font["hmtx"][sign][0], left)
    for table in font["cmap"].tables:
        if table.isUnicode():
            table.cmap[FIRST + number] = name

font.save(sys.argv[2])
