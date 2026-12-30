"""The end crystal itself as a heart of ice, everywhere it is seen: frost_crystal (effects.py) grows around the ones on the pillars.
Its look has no half transparent pixels in the game, so the frost is drawn as single pixels.
Usage: python end_crystal.py   (writes the entity and the item into XmasResourcePack/oraxen/pack/textures)"""
import io, zipfile
from pathlib import Path

import numpy as np
from PIL import Image

import build as B

JAR = Path.home() / "AppData/Roaming/.minecraft/versions/1.21.11/1.21.11.jar"
OUT = B.HERE.parents[2] / "XmasResourcePack/oraxen/pack/textures"
K = 4  # pixels for one of the 64 x 32 of the entity
SHADES = np.concatenate([B.R["deep"][2:4], B.R["ice"], B.R["glow"][3:4]])


def vanilla(name): return np.array(Image.open(io.BytesIO(zipfile.ZipFile(JAR).read(f"assets/minecraft/textures/{name}.png"))).convert("RGBA"), float)
def faces(u, v, w, h, d): return [(u + d, v, w, d), (u + d + w, v, w, d), (u, v + d, d, h), (u + d, v + d, w, h), (u + d + w, v + d, d, h), (u + 2 * d + w, v + d, w, h)]


def grid(w, h, seed):
    x, y = np.meshgrid(np.arange(w * K) + .5, np.arange(h * K) + .5)
    p = np.stack([x + seed * 91, y, np.full_like(x, seed * 37.)], -1)
    return x, y, p


def frame(w, h, seed):
    """A pane of frost: thick rime on the edges, feathers in the corners, open in the middle."""
    x, y, p = grid(w, h, seed)
    edge = np.minimum(np.minimum(x, w * K - x), np.minimum(y, h * K - y))
    corner = np.minimum(np.minimum(x, w * K - x) + np.minimum(y, h * K - y), 99)
    reach = 2.2 + 3.2 * B.noise(p, 4, 3) + np.clip(11 - corner, 0, 11) * 0.55 * (B.noise(p, 2.2, 5) > 0.42)
    t = np.clip(np.round(6.6 - edge * 0.55 + (B.noise(p, 3, 9) - 0.5) * 2.5), 2, 7).astype(int)
    return np.concatenate([SHADES[t], np.where(edge < reach, 255., 0)[..., None]], -1)


def heart(w, h, seed):
    """Deep ice with a snowflake that shines in it."""
    x, y, p = grid(w, h, seed)
    cx, cy = x - w * K / 2, y - h * K / 2
    r, a = np.hypot(cx, cy), np.arctan2(cy, cx)
    a = np.abs((a + np.pi / 6) % (np.pi / 3) - np.pi / 6)
    along, off = r * np.cos(a), r * np.sin(a)
    flake = (off < 0.75) & (r < 13) | (np.abs(off - (along - 7) * 0.9) < 0.8) & (along > 7) & (along < 10.5) | (np.abs(off - (along - 3.6) * 0.9) < 0.7) & (along > 3.6) & (along < 6) | (r < 2)
    edge = np.minimum(np.minimum(x, w * K - x), np.minimum(y, h * K - y))
    t = 3.4 - r * 0.1 + (B.noise(p, 6, 2) - 0.5) * 2.6 + (np.abs(B.noise(p, 9, 7) - 0.5) < 0.03) * 1.4 + (edge < 1) * 2
    col = SHADES[np.clip(np.round(t), 0, 6).astype(int)]
    return np.concatenate([np.where(flake[..., None], B.R["glow"][3], col), np.full((h * K, w * K, 1), 255.)], -1)


def slab(w, h, seed):
    x, y, p = grid(w, h, seed)
    t = 2.4 + (B.noise(p, 5, 4) - 0.5) * 4 + (y < 2) * 2
    return np.concatenate([SHADES[np.clip(np.round(t), 0, 6).astype(int)], np.full((h * K, w * K, 1), 255.)], -1)


def entity():
    img = np.zeros((32 * K, 64 * K, 4))
    for paint, box in ((frame, (0, 0, 8, 8, 8)), (heart, (32, 0, 8, 8, 8)), (slab, (0, 16, 12, 4, 12))):
        for i, (u, v, w, h) in enumerate(faces(*box)): img[v * K:(v + h) * K, u * K:(u + w) * K] = paint(w, h, i + 1)
    return img


def item():
    img = vanilla("item/end_crystal")
    rgb, seen = img[..., :3], img[..., 3] > 0
    red = (rgb[..., 0] > 150) & (rgb[..., 1] < 60)
    light = rgb.mean(-1)
    t = np.clip(np.round((light - 60) / 170 * 5.5), 0, 6).astype(int)
    img[..., :3] = np.where(red[..., None], [255, 255, 255], SHADES[t])
    img[..., 3] = seen * 255
    return img


if __name__ == "__main__":
    for name, img in (("entity/end_crystal/end_crystal", entity()), ("item/end_crystal", item())):
        path = OUT / f"{name}.png"
        path.parent.mkdir(parents=True, exist_ok=True)
        Image.fromarray(img.clip(0, 255).round().astype(np.uint8), "RGBA").save(path)
        print(path.relative_to(B.HERE.parents[2]))
