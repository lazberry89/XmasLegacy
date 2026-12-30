"""The transcendence stone: a flat cut gem, a rhombus a little taller than wide. Ice blue on the left, violet on the right.
Usage: python transcendence_stone.py  -> transcendence_stone.png (32x32) and its preview"""
from pathlib import Path

import numpy as np
from PIL import Image


def ramp(*colors):
    return np.array([[int(c[i:i + 2], 16) for i in (0, 2, 4)] for c in colors], float)


# dark to light, in few steps, as pixel art has them
ICE = ramp("0c2a9c", "1450d8", "2a86fa", "5cbcff", "a4eaff", "ecfdff")
DEEP = ramp("0d0a52", "17148a", "2522c4", "3f38ea", "6a5cff", "a99cff")
VIOLET = ramp("2a0f86", "4a1abc", "7226e6", "9b40fa", "c56cff", "f4b4ff")


def stone(width=24, height=32):
    y, x = np.mgrid[0:32, 0:32] - 15.5
    far = abs(x) / (width / 2) + abs(y) / (height / 2)  # 0 in the middle, 1 at the outline
    body = far <= 1.0
    pad = np.pad(body, 1)
    edge = body & ~(pad[:-2, 1:-1] & pad[2:, 1:-1] & pad[1:-1, :-2] & pad[1:-1, 2:])
    left, upper = x < 0, y < 0
    out = np.zeros((32, 32, 4))
    out[body, 3] = 255

    def paint(where, tl, tr, bl, br):
        for (colors, step), quarter in zip((tl, tr, bl, br), (left & upper, ~left & upper, left & ~upper, ~left & ~upper)):
            out[where & quarter, :3] = colors[step]
    paint(body, (ICE, 3), (DEEP, 3), (ICE, 1), (VIOLET, 2))  # the cut around the table
    paint(far <= 0.62, (ICE, 2), (DEEP, 2), (DEEP, 1), (VIOLET, 0))  # the table
    paint(far <= 0.27, (ICE, 4), (DEEP, 4), (DEEP, 3), (VIOLET, 3))  # light caught in the middle
    paint(edge, (ICE, 4), (VIOLET, 3), (ICE, 2), (VIOLET, 4))
    cut = (far <= 0.70) & (far > 0.62)
    paint(cut, (ICE, 5), (DEEP, 5), (ICE, 2), (VIOLET, 3))  # the lit edge of the table
    shine = body & ~edge & (far > 0.70) & left & upper & (abs(y + 6) < 2.1)
    out[shine, :3] = ICE[5]
    glow = body & ~edge & (far > 0.70) & ~left & ~upper & (abs(y - 7) < 2.1)
    out[glow, :3] = VIOLET[5]
    return Image.fromarray(out.astype(np.uint8))


if __name__ == "__main__":
    here = Path(__file__).parent
    stone().save(here / "transcendence_stone.png", optimize=True)
    stone().resize((256, 256), Image.NEAREST).save(here / "transcendence_stone_preview.png", optimize=True)
