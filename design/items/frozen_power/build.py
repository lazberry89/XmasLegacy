"""Saves source.png, without its soft glow, as the 128x128 item texture frozen_power.
Usage: python build.py"""
from pathlib import Path

import numpy as np
from PIL import Image

HERE = Path(__file__).parent
OUT = HERE / "../../../XmasResourcePack/oraxen/pack/textures/xmaslegacy/materials/frozen_power.png"
SIZE = 128

src = np.asarray(Image.open(HERE / "source.png").convert("RGBA"), float)
a = (src[..., 3] > 200).astype(float)
a[140:180, 592:626] = 0  # a stray smudge on the background
ys, xs = np.nonzero(a)
box = slice(ys.min(), ys.max() + 1), slice(xs.min(), xs.max() + 1)
a, c = a[box], src[box][..., :3]
side = max(a.shape)
big = np.zeros((side, side, 4))
y, x = (side - a.shape[0]) // 2, (side - a.shape[1]) // 2
big[y:y + a.shape[0], x:x + a.shape[1]] = np.dstack([c * a[..., None], a * 255])  # premultiplied, or the edges turn grey
small = np.dstack([np.asarray(Image.fromarray(big[..., i].astype(np.float32)).resize((SIZE, SIZE), Image.BOX)) for i in range(4)])
share = small[..., 3:] / 255
pic = np.where(share > 0.5, np.dstack([small[..., :3] / np.maximum(share, 0.01), np.full(share.shape, 255)]), 0)
Image.fromarray(pic.clip(0, 255).round().astype(np.uint8)).save(OUT)
print(a.shape, int((pic[..., 3] > 0).sum()), "pixels")
