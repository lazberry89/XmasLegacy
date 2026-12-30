"""The ender eye as a dragon's eye frozen into an ice crystal: the item (also what flies when it is thrown) the eye in the end portal frame, and the frame itself.
Usage: python build.py   (writes into XmasResourcePack/oraxen/pack/textures, over the vanilla ones)"""
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path(__file__).parent / "../../../XmasResourcePack/oraxen/pack/textures"
N = 64
ICE = np.array([[int(h[i:i + 2], 16) for i in (0, 2, 4)] for h in ("0b1238", "15246b", "1f3fa6", "2f6be0", "4a9bf5", "7cc6ff", "b4e6ff", "e6f9ff", "ffffff")], float)
STONE = np.array([[int(h[i:i + 2], 16) for i in (0, 2, 4)] for h in ("141a33", "202a4a", "2f3d63", "43557f", "5d739c", "8099bd")], float)
LIGHT = np.array([-.6, -.8])
rng = np.random.default_rng(4)
Y, X = np.mgrid[:N, :N] + .5 - N / 2


def put(img, mask, tone): img[mask] = np.append(ICE[int(np.clip(round(tone), 0, 8))], 255)


def outline(img):
    """A dark rim around whatever has been drawn."""
    a = np.pad(img[..., 3] > 0, 1)
    near = a[:-2, 1:-1] | a[2:, 1:-1] | a[1:-1, :-2] | a[1:-1, 2:]
    put(img, near & (img[..., 3] == 0), 0)


def shards(img):
    """Spikes of ice behind the ball, each with a lit and a shaded side."""
    count = 9
    for i in rng.permutation(count):
        a = (i + rng.uniform(-.2, .2)) * 2 * np.pi / count - np.pi / 2
        d, side = np.array([np.cos(a), np.sin(a)]), np.array([-np.sin(a), np.cos(a)])
        tip, wide = (31 if i % 2 == 0 else 26) + rng.uniform(-1.5, .5), rng.uniform(7, 8.6)
        along, off = X * d[0] + Y * d[1], X * side[0] + Y * side[1]
        inside = (along > 8) & (np.abs(off) < wide * np.clip((tip - along) / (tip - 19), 0, 1))
        rim = inside & (np.abs(off) > wide * np.clip((tip - along) / (tip - 19), 0, 1) - 1.1)
        for s in (-1, 1):
            tone = 4.2 + 2.2 * (side * s) @ LIGHT + 1.2 * d @ LIGHT
            put(img, inside & (off * s >= 0), tone)
        put(img, rim, 3.4 + 2 * d @ LIGHT)


def ball(img, r):
    """Cut ice around the iris, a slit pupil that glows at its edge."""
    dist, ang = np.hypot(X, Y), np.arctan2(Y, X)
    cuts = 8
    edge = np.max([X * np.cos(a) + Y * np.sin(a) for a in (np.arange(cuts) + .7) * 2 * np.pi / cuts], 0)
    put(img, edge < r + 1, 0)
    turn = (ang / (2 * np.pi) * cuts - .2) % cuts
    for i in range(cuts):
        a = (i + .7) * 2 * np.pi / cuts
        lit = np.array([np.cos(a), np.sin(a)]) @ LIGHT
        facet = (turn.astype(int) == i) & (edge < r)
        put(img, facet, 4 + 2.4 * lit)
        put(img, facet & (edge > r * .86), 5 + 2.4 * lit)
        put(img, facet & (turn % 1 < .09 * r / np.maximum(dist, 1)), 6 + 1.4 * lit)
    iris = r * .66
    put(img, dist < iris + 1, 1)
    ray = np.sin(ang * 17) + .7 * np.sin(ang * 7 + 1)
    for t in range(3, 8): put(img, (dist < iris) & (8.4 - dist / iris * 4.6 + ray * .7 >= t) if t > 3 else dist < iris, t)
    slit = np.abs(X) / (r * .2) + (np.abs(Y) / (iris * .98)) ** 2
    put(img, (slit < 1.5) & (dist < iris), 7)
    put(img, slit < 1, 0)
    put(img, (slit < .55) & (X > 0) & (Y > 0), 1)
    glint = (X + r * .34) ** 2 + (Y + r * .36) ** 2
    put(img, glint < (r * .11) ** 2, 8)
    put(img, (X - r * .36) ** 2 + (Y - r * .34) ** 2 < (r * .07) ** 2, 8)


def item():
    img = np.zeros((N, N, 4))
    shards(img)
    outline(img)
    ball(img, 18)
    return img


def frame():
    """Only the middle 8x8 (its top) and the strip of 8x3 above it (its sides) of the 16x16 are used."""
    img = np.zeros((N, N, 4))
    img[16:48, 16:48] = np.append(ICE[1], 255)
    for (x, y) in ((16, 16), (40, 16), (16, 40), (40, 40)):  # frost in the corners
        yy, xx = np.mgrid[y:y + 8, x:x + 8]
        put_at = np.hypot(xx - (16 if x == 16 else 47), yy - (16 if y == 16 else 47))
        img[y:y + 8, x:x + 8, :3] = ICE[np.clip(np.round(7 - put_at * .6), 2, 7).astype(int)]
    ball(img, 14)
    y, x = np.mgrid[:12, :32]
    tooth = np.abs((x + 4) % 8 - 4)
    img[:12, 16:48, :3] = ICE[np.clip(np.round(6.5 - y * .4 - tooth * .55 + (y < 1) * 2), 1, 8).astype(int)]
    img[:12, 16:48, 3] = 255
    return img



def noise(cell, seed):
    """Smooth and seamless, 0 to 1."""
    k = N // cell
    g = np.random.default_rng(seed).random((k, k))
    y, x = np.mgrid[:N, :N] / cell
    i, j = y.astype(int), x.astype(int)
    fy, fx = (3 * f ** 2 - 2 * f ** 3 for f in (y - i, x - j))
    at = lambda a, b: g[(i + a) % k, (j + b) % k]
    return (at(0, 0) * (1 - fx) + at(0, 1) * fx) * (1 - fy) + (at(1, 0) * (1 - fx) + at(1, 1) * fx) * fy


def stone(seed): return np.clip(np.round(2.2 + (noise(8, seed) - .5) * 3 + (noise(4, seed + 1) - .5) * 2.4), 1, 4).astype(int)


def frame_top():
    """Frosted stone around the socket: a dark hole with a snowflake in it, so an empty one is seen at once."""
    x, y = np.abs(X), np.abs(Y)
    far, near = np.maximum(x, y), np.minimum(x, y)
    img = np.dstack([STONE[stone(11)], np.full((N, N), 255.)])
    rime = 32 - far < 2.5 + 3 * noise(8, 5) + np.clip(near - 19, 0, 13) * .8
    tone = np.clip(np.round(7.6 - (32 - far) * .42 + (noise(4, 8) - .5) * 2.4), 3, 8).astype(int)
    img[rime, :3] = ICE[tone[rime]]
    img[far > 31, :3] = ICE[5]
    groove = (np.abs(far - 21.5) < 1) & (near < 15)
    img[groove, :3] = ICE[4]
    img[groove & (near % 6 < 1.5), :3] = ICE[7]
    img[(far < 18) & (far >= 16), :3] = STONE[5]
    img[(far < 18) & (far >= 16) & ((X > 16) | (Y > 16)), :3] = STONE[3]
    hole = far < 16
    img[hole, :3] = ICE[0]
    img[hole & ((X < -13) | (Y < -13)), :3] = STONE[0] * .6
    rad, ang = np.hypot(X, Y), np.arctan2(Y, X)
    a = np.abs((ang + np.pi / 8) % (np.pi / 4) - np.pi / 8)
    along, off = rad * np.cos(a), rad * np.sin(a)
    flake = (off < .8) & (rad < 11.5) | (np.abs(off - (along - 6) * .8) < .8) & (along > 6) & (along < 9)
    img[hole & flake, :3] = ICE[2]
    img[hole & flake & (rad < 4), :3] = ICE[3]
    return img


def frame_side():
    """Rime on the lip with icicles hanging from it, over blocks of frozen stone with a line of light. The top 3 of 16 are never seen."""
    img = np.dstack([STONE[stone(21)], np.full((N, N), 255.)])
    y, x = np.mgrid[:N, :N]
    for top, low, shift in ((34, 49, 0), (49, 64, 16)):  # two courses of blocks under the band
        row = (y >= top) & (y < low)
        joint = row & ((y == low - 1) | ((x + shift) % 32 == 31))
        img[joint, :3] = STONE[0]
        img[row & ~joint & ((y == top) | ((x + shift) % 32 == 0)), :3] = STONE[4]
    band = (y >= 20) & (y < 34)
    img[band, :3] = STONE[1]
    img[band & ((y == 33) | (y == 20)), :3] = STONE[0]
    img[(y == 29) | (y == 30), :3] = ICE[4]
    img[((y == 29) | (y == 30)) & (x % 8 == 3), :3] = ICE[7]
    length = 5 + 2.5 * noise(8, 31)[0]
    for at, wide, long in ((5, 3.5, 17), (13, 2.5, 10), (22, 3.5, 13), (33, 4, 20), (42, 2.5, 11), (50, 3.5, 15), (59, 3, 12)):
        length = np.maximum(length, long * (1 - np.abs(np.arange(N) - at) / wide))
    ice = (y >= 12) & (y < 12 + length)
    tone = np.clip(np.round(8 - (y - 12) * .26 + (noise(4, 33) - .5) * 1.6), 3, 8).astype(int)
    img[ice, :3] = ICE[tone[ice]]
    under = np.roll(ice, 1, 0) & ~ice & (y > 12)
    img[under, :3] = ICE[1]
    snow = y > 62 - 4 * noise(8, 41)
    img[snow, :3] = ICE[np.where(y > 61, 6, 5)[snow]]
    return img


if __name__ == "__main__":
    for name, img in (("item/ender_eye", item()), ("block/end_portal_frame_eye", frame()), ("block/end_portal_frame_top", frame_top()), ("block/end_portal_frame_side", frame_side())):
        path = OUT / f"{name}.png"
        path.parent.mkdir(parents=True, exist_ok=True)
        Image.fromarray(img.clip(0, 255).round().astype(np.uint8), "RGBA").save(path)
        print(name, img.shape)
