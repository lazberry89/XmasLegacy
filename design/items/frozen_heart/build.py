"""Cuts frozen_heart and frozen_heart_shard out of source.png, whose checkerboard is painted on, and saves them as 128x128 item textures.
Usage: python build.py"""
from collections import deque
from pathlib import Path

import numpy as np
from PIL import Image

HERE = Path(__file__).parent
OUT = HERE / "../../../XmasResourcePack/oraxen/pack/textures/xmaslegacy/materials"
SIZE = 128

rgb = np.asarray(Image.open(HERE / "source.png").convert("RGB"), int)
grey = (rgb.max(-1) - rgb.min(-1) < 9) & (rgb.min(-1) > 195)  # the ice is never this colourless


def pieces(mask):
    """Connected areas as lists of (y, x)."""
    left = mask.copy()
    for start in zip(*np.nonzero(mask)):
        if not left[start]: continue
        left[start], todo, area = False, deque([start]), []
        while todo:
            y, x = todo.popleft()
            area.append((y, x))
            for q in ((y + 1, x), (y - 1, x), (y, x + 1), (y, x - 1)):
                if 0 <= q[0] < mask.shape[0] and 0 <= q[1] < mask.shape[1] and left[q]: left[q] = False; todo.append(q)
        yield np.array(area)


clear = np.zeros(grey.shape, bool)
for area in pieces(grey):  # around the items, and what shows through the links of the chain
    y, x = area.T
    if len(area) > 20 and rgb[y, x].min(-1).min() < 226 and rgb[y, x].min(-1).max() > 240: clear[y, x] = True
solid = ~clear
for area in pieces(solid.copy()):  # specks the picture's compression left on the background
    if len(area) < 150: solid[tuple(area.T)] = False

OUT.mkdir(parents=True, exist_ok=True)
for name, half in (("frozen_heart", slice(0, 885)), ("frozen_heart_shard", slice(885, None))):
    a, c = solid[:, half].astype(float), rgb[:, half]
    ys, xs = np.nonzero(a)
    a, c = a[ys.min():ys.max() + 1, xs.min():xs.max() + 1], c[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    side = max(a.shape)
    big = np.zeros((side, side, 4))
    y, x = (side - a.shape[0]) // 2, (side - a.shape[1]) // 2
    big[y:y + a.shape[0], x:x + a.shape[1]] = np.dstack([c * a[..., None], a * 255])  # premultiplied, or the edges turn grey
    Image.fromarray(np.dstack([np.where(big[..., 3:] > 0, big[..., :3], 0), big[..., 3]]).astype(np.uint8)).save(HERE / f"{name}.png")
    small = np.dstack([np.asarray(Image.fromarray(big[..., i].astype(np.float32)).resize((SIZE, SIZE), Image.BOX)) for i in range(4)])
    share = small[..., 3:] / 255
    pic = np.where(share > 0.42, np.dstack([small[..., :3] / np.maximum(share, 0.01), np.full(share.shape, 255)]), 0)
    Image.fromarray(pic.clip(0, 255).round().astype(np.uint8)).save(OUT / f"{name}.png")
    print(name, a.shape, int((pic[..., 3] > 0).sum()), "pixels")
