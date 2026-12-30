"""The white boss bar out of the blue one: the same frame and snowflakes in silver, filled with white frost.
Usage: python white.py"""
from pathlib import Path

import numpy as np
from PIL import Image

BARS = Path(__file__).parent / "../../XmasResourcePack/assets/minecraft/textures/gui/sprites/boss_bar"
FILL = slice(9, 173)  # the frame is outside of it, and above and below


def ramp(light, *stops): return np.stack([np.interp(light, np.linspace(0, 1, len(stops)), [int(h[i:i + 2], 16) for h in stops]) for i in (0, 2, 4)], -1)


for name, stops in (("background", ("12161f", "2a3140", "4a5468")), ("progress", ("a9c3e2", "d9e8f8", "ffffff", "ffffff"))):
    px = np.array(Image.open(BARS / f"blue_{name}.png").convert("RGBA"), float)
    light = px[..., :3] @ [.299, .587, .114] / 255
    spread = lambda a: (a - a.min()) / (a.max() - a.min())
    frame = np.ones(light.shape, bool)
    frame[1:4, FILL] = False
    out = np.zeros(px[..., :3].shape)
    out[frame] = ramp(spread(light[frame]), "232c3b", "4d5b72", "8294ae", "dfe9f5")  # darker than the fill, or the two run together
    out[1:4, FILL] = ramp(spread(light[1:4, FILL]), *stops)
    px[..., :3] = out
    Image.fromarray(px.round().astype(np.uint8), "RGBA").save(BARS / f"white_{name}.png")
