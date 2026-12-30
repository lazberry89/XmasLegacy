"""What the world looks like through Frozen's eyes: a sky blue film, frost creeping in from the edges, a crack.
Stretched over the whole screen by the client. Usage: python sight.py"""
import math
import random
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

W, H = 480, 270
OUT = Path(__file__).parent / "../../../XmasResourcePack/oraxen/pack/textures/xmaslegacy/frozen_sight.png"
rnd = random.Random(11)
rng = np.random.default_rng(11)

y, x = np.mgrid[0:H, 0:W]
u, v = (x + .5) / W * 2 - 1, (y + .5) / H * 2 - 1
edge = (np.abs(u) ** 3.2 + np.abs(v) ** 3.2) ** (1 / 3.2)  # 0 in the middle, 1 at the border


def noise(cell):
    small = Image.fromarray((rng.random((H // cell + 2, W // cell + 2)) * 255).astype("uint8"))
    return np.asarray(small.resize((W, H), Image.BICUBIC), float) / 255


rough = noise(40) * .5 + noise(14) * .3 + noise(5) * .2
frost = np.clip((edge + (rough - .5) * .55 - .72) / .34, 0, 1)

# needles of frost growing inwards from the border, each with side branches
lines = Image.new("L", (W * 2, H * 2), 0)
draw = ImageDraw.Draw(lines)


def needle(px, py, angle, length, light, depth=0):
    steps = max(3, int(length / 7))
    for i in range(steps):
        qx, qy = px + math.cos(angle) * length / steps, py + math.sin(angle) * length / steps
        draw.line((px, py, qx, qy), fill=int(light * (1 - .6 * i / steps)), width=3 if depth == 0 and i < steps / 3 else 2 if depth < 2 else 1)
        if depth < 2 and i:
            for side in (-1, 1):
                if rnd.random() < .8:
                    needle(qx, qy, angle + side * math.radians(60), length * (1 - i / steps) * rnd.uniform(.25, .5), light * .8, depth + 1)
        px, py, angle = qx, qy, angle + rnd.uniform(-.08, .08)


for _ in range(74):
    t = rnd.random() * (W + H) * 2
    side = 0 if t < W else 1 if t < W * 2 else 2 if t < W * 2 + H else 3
    px, py = [(rnd.uniform(0, W * 2), 0), (rnd.uniform(0, W * 2), H * 2), (0, rnd.uniform(0, H * 2)), (W * 2, rnd.uniform(0, H * 2))][side]
    corner = (abs(px / W - 1) + abs(py / H - 1)) / 2  # longer in the corners
    needle(px, py, math.atan2(H - py, W - px) + rnd.uniform(-.5, .5), rnd.uniform(40, 90) + 110 * max(0, corner - .55) * 2, 235)


def crack(px, py, angle, length, light):
    while length > 0:
        step = rnd.uniform(8, 24)
        qx, qy = px + math.cos(angle) * step, py + math.sin(angle) * step
        draw.line((px, py, qx, qy), fill=int(light), width=2)
        if rnd.random() < .3: crack(qx, qy, angle + rnd.choice((-1, 1)) * rnd.uniform(.5, 1), length * .4, light * .75)
        px, py, angle, length = qx, qy, angle + rnd.uniform(-.35, .35), length - step


crack(W * 2, H * .25, math.radians(158), 330, 190)
crack(0, H * 1.75, math.radians(-24), 230, 165)

lines = np.asarray(lines.resize((W, H), Image.LANCZOS), float) / 255
glow = np.asarray(Image.fromarray((lines * 255).astype("uint8")).filter(ImageFilter.GaussianBlur(2)), float) / 255

film, deep, white = (np.array(c, float) for c in ((96, 200, 255), (58, 140, 214), (232, 248, 255)))
color = film + (deep - film) * np.clip(edge - .35, 0, 1)[..., None]
ice = np.clip(frost * (.45 + .5 * rough) + lines * .85 + glow * .35, 0, 1)
color = color + (white - color) * ice[..., None]
alpha = np.clip(.38 + .14 * np.clip(edge - .3, 0, 1) + ice * .62, 0, .93)
Image.fromarray(np.dstack([color, alpha * 255]).round().astype("uint8"), "RGBA").save(OUT, optimize=True)
