"""frost_dragon: the Ender Dragon frozen over. Pale scales, a crown of ice horns, wings of clear ice and the cold burning in its chest.
Drawn in units of its own: 1 is 1 in the file and the plugin shows it SHOWN times as big (about 51 blocks from wing to wing).
Front is north (-Z), its right side +X. At rest it is stretched out straight with its wings spread;
every stance comes from frost_dragon_motion.py.
Usage: python frost_dragon.py   (writes the model with its animations; frost_dragon_shot.py makes the pictures)"""
import json

import numpy as np

import boss as K
import build as B
import effects as E

NAME, SHOWN = "frost_dragon", 3.5
B.R["scale"] = B.ramp("#13233b", "#223f63", "#3a648f", "#6596bd", "#a9d0e8")
B.R["belly"] = B.ramp("#46617c", "#7694ad", "#a7c2d4", "#cfe2ee", "#f2faff")
B.R["web"] = B.ramp("#0c2f66", "#144b93", "#2272c4", "#4fa6ea", "#a6e2ff")
B.LIT += ("gale", "eye")
UPPER, FORE, FINGER, FAN = 21, 31, (56, 54, 48), (0, 32, 64)  # wing: lengths of the bones, and where the fingers point when it is spread
NEAR, BACK, WRIST = 30, 40, 42  # how deep the skin of the wing hangs behind the shoulder, the elbow and the wrist
NECK, LINK, TAIL, JOINT = 7, 4.6, 9, 6  # bones of the neck and the tail and how long each is
plain = B.paint


def paint(mat, p, uvn, face, seed):
    base = mat.split(":")[0]
    u, v = uvn[..., 0], uvn[..., 1]
    flat = face in ("up", "down")
    if base == "scale":
        a, b = (p[..., 0], p[..., 2]) if flat else (p[..., 0], -p[..., 1]) if face in ("north", "south") else (p[..., 2], -p[..., 1])
        row = np.floor(b / 2)
        col, y = np.floor((a / 1.2 + row % 2) / 2), b / 2 % 1
        x = (a / 1.2 + row % 2) / 2 % 1
        one = B.h3(np.stack([col, row, 0 * row], -1), 3)
        k = 0.3 if ":face" in mat else 0.75  # smooth on the head
        t = 2.1 + {"up": 1.0, "down": -0.6, "north": 0.2}.get(face, 0) + ((one - 0.5) * 1.1 + (y < 0.34) * 0.5 - (y > 0.66) * 0.8 - (x < 0.25) * 0.4) * k + (B.noise(p, 8, 5) - 0.5) * 2 + (B.noise(p, 2.4, 8) - 0.5) * 0.8
        out = B.R["scale"][np.clip(np.round(t), 0, 4).astype(int)]
        rime = B.noise(p, 4.4, 61) > (0.55 if face == "up" else 0.86)
        out = np.where(rime[..., None], B.R["snow"][np.clip(np.round(t), 1, 4).astype(int)], out)
        return np.concatenate([out, np.full(t.shape + (1,), 255.0)], -1)
    if base == "hit": return np.zeros(u.shape + (4,))
    if base == "eye":  # nothing but light, with a slit
        slit = (np.abs(u - 0.45) < 0.09) if face in ("east", "west") else 0 * u > 1
        return np.concatenate([np.where(slit[..., None], B.R["deep"][1], B.R["glow"][2 + (v < 0.5)]), np.full(u.shape + (1,), 255.0)], -1)
    if base == "belly":  # broad plates across
        y = (p[..., 2] if ":z" in mat else p[..., 1]) / 2.5 % 1
        t = 2.6 + {"up": 0.8, "down": -0.5}.get(face, 0) - (y > 0.74) * 2 + (y < 0.26) * 0.8 + (B.noise(p, 3, seed) - 0.5) * 1.6
        return np.concatenate([B.R["belly"][np.clip(np.round(t), 0, 4).astype(int)], np.full(t.shape + (1,), 255.0)], -1)
    if base == "web":  # web:<part>:<side>, cut out of a flat piece; x runs out along the bone, z behind it
        part, side, *half = mat.split(":")[1:]
        X, Z = (u if side == "r" else 1 - u), (v if face == "up" else 1 - v)
        if part in ("0", "1", "2"):  # a finger, in two halves
            i, X = int(part), X / 2 + (half == ["b"]) / 2
            L, end, wide = FINGER[i], (*FINGER, WRIST)[i + 1], np.radians((*FAN, 92)[i + 1] - FAN[i])
            x, z = X * L, Z * L * np.sin(wide)
            r, q = np.hypot(x, z), np.arctan2(z, x) / wide
            edge = (L + (end - L) * q) * (1 - 0.2 * np.sin(np.pi * np.clip(q, 0, 1)) ** 0.8)
            on, deep = (q < 1.03) & (r < edge), r / edge
            vein = np.minimum(np.abs(q - 0.33 - 0.05 * np.sin(r / 9)), np.abs(q - 0.68 - 0.05 * np.cos(r / 10))) * r < 0.5
        else:
            L, near, far = (UPPER, NEAR, BACK) if part == "arm" else (FORE, BACK, WRIST)
            x, z = X * L, Z * (max(near, far) + 1)
            edge = (near + (far - near) * X) * (1 - 0.13 * np.sin(np.pi * X))
            on, deep = z < edge, z / edge
            vein = np.abs((X * 3 + z / 60) % 1 - 0.5) * L / 3 < 0.45
        q = np.stack([x, 0 * x, z], -1)
        t = 0.8 + deep * 1.9 + (B.noise(q, 10, 7 + len(part)) - 0.5) * 2.2 + vein * 1.5 + (deep > 0.93) * 1.4
        hole = (deep > 0.62) & (B.noise(q, 4.6, 31 + len(part)) > 0.84)
        a = np.where(on & ~hole, np.clip(205 - deep * 60 + vein * 40 + (deep > 0.93) * 40, 120, 240), 0) * flat
        return np.concatenate([B.R["web"][np.clip(np.round(t), 0, 4).astype(int)], a[..., None].astype(float)], -1)
    if base == "gale":  # the breath: a widening stream of frost towards -Z
        z = np.clip(-(p[..., 2] - p[..., 2].max()) / 46, 0, 1)
        across = np.abs(p[..., 0] - p[..., 0].mean() if flat else p[..., 1] - p[..., 1].mean()) / (1.3 + z * 8.5)
        n = B.noise(p * [1, 1, 0.28], 2.6, seed) * 0.6 + B.noise(p * [1, 1, 0.5], 1.2, seed + 3) * 0.4
        k = np.clip((n - 0.33 - across ** 3 * 0.35 - z * 0.08) * 4.2, 0, 1) * (across < 1) * (1 - z ** 5)
        a = np.round(k * 5) / 5 * 205 * (flat if ":y" in mat else face in ("east", "west"))
        return np.concatenate([B.R["glow"][np.clip(np.round(4 - across * 2.4 - z), 0, 4).astype(int)], a[..., None]], -1)
    return plain(mat, p, uvn, face, seed)


B.paint = paint


def facing(d):
    """The angles which turn something that points up into this direction."""
    d = np.asarray(d, float) / np.linalg.norm(d)
    return float(np.degrees(np.arcsin(np.clip(d[2], -1, 1)))), 0, float(np.degrees(np.arctan2(-d[0], d[1])))


def model():
    m = E.Effect(NAME, 2)
    g, c = m.group, m.cube

    def spike(bone, at, d, L, w, steps=3, mat="ice"):  # a needle of ice from `at` towards d
        x, y, z = at
        for i in range(steps):
            k = w * (1 - 0.82 * i / (steps - 1)) / 2
            c(bone, "glow" if i == steps - 1 else mat, (x - k, y + L * (i / steps) ** 0.8 - 0.15, z - k), (x + k, y + L * ((i + 1) / steps) ** 0.8, z + k), facing(d), at)

    def one(s, name, mat, a, b, rot=None): c(name, mat, (min(s * a[0], s * b[0]), a[1], a[2]), (max(s * a[0], s * b[0]), b[1], b[2]), (rot[0], rot[1] * s, rot[2] * s) if rot else None)

    def both(name, mat, a, b, rot=None):
        for s in (1, -1): one(s, name, mat, a, b, rot)

    def spikes(name, at, d, L, w, steps=3):
        for s in (1, -1): spike(name, (at[0] * s, *at[1:]), (d[0] * s, *d[1:]), L, w, steps)

    def barrel(bone, y, w, h, z0, z1):  # eight-sided, so that it does not look like a crate
        k = (w + h) / 2 * 0.41
        c(bone, "scale", (-w / 2, y - h / 2, z0), (w / 2, y + h / 2, z1)), c(bone, "scale", (-k, y - k, z0 + 0.3), (k, y + k, z1 - 0.3), (0, 0, 45))

    def horn(points, wide, narrow):  # boxes from point to point, thinner and thinner
        for s in (1, -1):
            q = [np.array((x * s, y, z), float) for x, y, z in points]
            for i, (a, b) in enumerate(zip(q, q[1:])):
                L, k = float(np.linalg.norm(b - a)), (wide + (narrow - wide) * i / max(1, len(q) - 2)) / 2
                x, y, z = a.tolist()
                c("head", "glow" if i == len(q) - 2 else "ice", (x - k, y - 0.4, z - k), (x + k, y + L + 0.4, z + k), facing(b - a), (x, y, z))

    w0 = 8  # where the wings begin
    g("root", (0, 0, 0)), g("body", (0, 27, 13), "root"), g("chest", (0, 28, -2), "body"), g("ribs", (0, 27, -7), "chest"), g("core", (0, 23.5, -20.5), "chest")
    # trunk: a chest like a ship, a narrow waist, heavy hips
    barrel("body", 26.6, 12, 11.5, -3, 9), barrel("body", 26.8, 15.4, 13, 7, 19), barrel("body", 26.8, 10.4, 10, 18, 23.5), c("body", "belly:z", (-4.4, 19.4, -3), (4.4, 21.4, 18))
    barrel("ribs", 26.8, 18, 17, -16, 0), barrel("ribs", 26.6, 15, 14.4, -1, 6), barrel("ribs", 27.6, 13.6, 13.4, -20, -15)
    c("ribs", "belly:z", (-6.2, 16.6, -15.6), (6.2, 19.6, 5)), c("chest", "belly", (-5.2, 18.6, -21.2), (5.2, 30.6, -18.4), (10, 0, 0)), c("chest", "scale", (-5.4, 33.6, -15), (5.4, 37.4, 3))
    both("chest", "scale", (7.4, 25, -16), (12, 36.6, -3), (0, 0, 12)), both("body", "scale", (6, 19.6, 8), (9.6, 30, 18), (0, 0, -5))
    for i, z in enumerate((-13.4, -9.8, -6.2, -2.6, 1)): both("ribs", "belly", (8.7 - (i == 4) * 1.4, 18.6 + i * 0.6, z), (9.8 - (i == 4) * 1.4, 27 - i * 0.4, z + 1.3), (0, 0, 7))
    # the cold inside, seen through a wound in the breast
    for r, L, rot in ((2.9, 4.8, (12, 45, 8)), (2.2, 6, (-8, 20, -16))): c("core", "glow", (-r, 23.5 - L, -20.5 - r), (r, 23.5 + L, -20.5 + r), rot)
    for x, y, d, L, w in ((2.6, 26, (0.6, 0.5, -0.9), 8, 2.6), (-2.6, 26.4, (-0.7, 0.6, -0.8), 9, 2.8), (3, 21, (0.8, -0.4, -0.8), 7, 2.4), (-3, 20.8, (-0.7, -0.5, -0.8), 6.4, 2.2), (0, 28.2, (0.05, 0.9, -0.8), 8, 2.4), (0.3, 19, (0.1, -0.9, -0.7), 6, 2)): spike("chest", (x, y, -21), d, L, w)
    for x, z0, z1, y, bone in ((9.1, -14.6, -6, 24.6, "chest"), (7.7, -5, 3, 26.4, "chest"), (6.2, 1, 9, 25, "body")): both(bone, "glow", (x - 0.3, y, z0), (x + 0.5, y + 0.8, z1), (12 if z1 < 0 else -9, 0, 0))  # veins of light
    # mane: ice standing out behind the shoulders in two rows
    for row, (z, r, L, n) in enumerate(((-17.6, 7, 11, 9), (-12, 8.6, 15, 7))):
        for i, a in enumerate(np.linspace(-96, 96, n)):
            q = np.radians(a)
            x, y = float(np.sin(q)), float(np.cos(q))
            spike("chest", (x * r, 28 + y * r, z), (x * 0.75, y * 0.75 + 0.1, 0.85 - row * 0.1), L * (1 - abs(a) / 300) * (1 if i % 2 else 0.8), 2.6 + row * 0.4)
    # ridge down the back
    for z, L, w, bone, y in ((-8, 17, 4.4, "chest", 36.4), (-2.6, 15, 4.2, "chest", 36), (2.6, 12.6, 3.8, "chest", 34), (7.4, 10.6, 3.4, "body", 32), (12, 11.4, 3.6, "body", 32.4), (17, 9.4, 3.1, "body", 32), (21.4, 7.6, 2.7, "body", 31)):
        spike(bone, (0, y, z), (0, 0.8, 0.62), L, w, 4), spike(bone, (2.6, y - 0.8, z + 1.8), (0.45, 0.7, 0.62), L * 0.55, w * 0.62), spike(bone, (-2.6, y - 0.8, z + 1.4), (-0.45, 0.7, 0.66), L * 0.5, w * 0.62)
    # neck
    z, up, y = -18.0, "chest", 28.6
    for i in range(1, NECK + 1):
        k = 6.3 - i * 0.42
        g(f"neck_{i}", (0, y, z), up)
        up = f"neck_{i}"
        barrel(up, y, k * 2, k * 2, z - LINK - 0.6, z + 1.5), c(up, "belly:z", (-k * 0.7, y - k * 1.2, z - LINK - 0.4), (k * 0.7, y - k * 0.7, z + 1.2))
        g(f"gleam_{i}", (0, y - k, z - LINK / 2), up), c(f"gleam_{i}", "glow", (-k * 0.5, y - k * 1.27, z - LINK), (k * 0.5, y - k * 0.75, z + 0.2)), both(f"gleam_{i}", "glow", (k * 0.8, y - k * 0.3, z - LINK), (k * 1.13, y + k * 0.1, z - 0.6))
        spike(up, (0, y + k * 0.95, z - 2), (0, 0.72, 0.7), 9.4 - i * 0.5, 2.9 - i * 0.12, 4), spikes(up, (k * 0.55, y + k * 0.8, z - 2.6), (0.5, 0.6, 0.72), 5.6 - i * 0.25, 1.9)
        z -= LINK
    # head, in its own measure around the joint
    H, K = z, 1.3
    def at(p): return p[0] * K, y + p[1] * K, H + p[2] * K
    def h(mat, a, b, rot=None, bone="head", pair=False): (both if pair else c)(bone, mat, at(a), at(b), rot)
    def hs(bone, p, d, L, w, steps=3, pair=False): (spikes if pair else spike)(bone, at(p), d, L * K, w * K, steps)
    g("head", at((0, 0, 0)), up), g("jaw", at((0, -1.6, -2.4)), "head"), g("tongue", at((0, -1.9, -4)), "jaw")
    h("scale:face", (-3.5, -1.8, -7), (3.5, 3.2, 1)), h("scale:face", (-2.9, 2.8, -6), (2.9, 4, 0.4)), h("scale:face", (-2.5, -1.6, -12.6), (2.5, 1.9, -6.6)), h("scale:face", (-2, -1.5, -16), (2, 1.1, -12.2)), h("scale:face", (-1.3, 1.5, -12.4), (1.3, 2.7, -6), (-7, 0, 0))
    h("belly", (-1.5, 0.5, -16.4), (1.5, 1.5, -13.8)), h("socket", (0.7, 0.35, -16.55), (1.35, 0.9, -15.8), pair=True), h("socket", (-1.7, -1.9, -14.5), (1.7, -1.3, -3))
    h("scale:face", (1.3, 2.05, -9.2), (4.5, 3.5, -3), (15, 6, -15), pair=True), h("ice", (2.2, 3.1, -9), (4.7, 3.9, -4), (17, 6, -18), pair=True), h("scale:face", (2.8, -1.6, -5.4), (4.2, 1.2, -0.6), (0, -8, 0), pair=True), h("scale:face", (1.5, 1.2, -13), (2.7, 2.3, -7.4), (6, 5, 0), pair=True)  # brows, cheeks, ridges of the snout
    h("socket", (2.2, 0.1, -7.75), (3.75, 2.3, -3.6), pair=True), h("eye", (2.5, 0.75, -8), (3.95, 1.75, -4.6), (10, 0, 0), pair=True), h("eye", (3.7, 1.25, -4.8), (4.05, 1.6, -1.8), (24, 0, 0), pair=True)
    g("lids", at((0, 1.2, -6)), "head"), h("scale:face", (2.45, 0.1, -8.15), (4.15, 2.2, -4.2), (6, 0, 0), "lids", True)
    horn([at(p) for p in ((2.4, 3, -1.6), (4.4, 5.6, 1.8), (6, 7.2, 6), (6.6, 8.6, 10.8), (6.2, 11, 15.2), (5.4, 14.6, 18.2), (4.6, 18.6, 19.6))], 3.7, 1.3)  # the great ones
    horn([at(p) for p in ((3.4, 1.8, -0.6), (6.4, 2.8, 2.4), (8.6, 3, 6.4), (9.6, 4.8, 10.4))], 2.6, 1.1), horn([at(p) for p in ((3.6, -0.6, -0.8), (6.2, -1.6, 2), (7.4, -2.2, 5.6))], 2.1, 1)
    for x, L, dx in ((0, 7.4, 0), (1.5, 6, 0.22), (-1.5, 6, -0.22), (2.6, 4.2, 0.5), (-2.6, 4.2, -0.5)): hs("head", (x, 3.6, -3.6 + abs(x) * 0.4), (dx, 0.82, 0.55), L, 1.6)  # the crown
    hs("head", (0, 1, -14.4), (0, 0.9, 0.44), 4, 1.5), hs("head", (0, 2.2, -10.4), (0, 0.85, 0.5), 3.2, 1.2), hs("head", (2, 1.6, -11), (0.5, 0.65, 0.6), 2.6, 1, 2, True)
    for i in range(6): h("belly", (1.75 if i < 2 else 2.2, -2.9 + (i % 2) * 0.5, -15.4 + i * 1.6), (2.15 if i < 2 else 2.6, -1.3, -14.7 + i * 1.6), pair=True)
    h("ice", (1.1, -3.9, -15.9), (1.75, -1.3, -15.2), pair=True), h("ice", (1.9, -3.4, -12.6), (2.45, -1.3, -12), pair=True)  # fangs
    h("scale:face", (-2.9, -3.6, -7.4), (2.9, -1.9, -1), bone="jaw"), h("scale:face", (-2, -3.4, -14.8), (2, -2.2, -7), bone="jaw"), h("belly:z", (-1.7, -4, -13.6), (1.7, -3.2, -2), bone="jaw"), h("socket", (-1.6, -2.3, -14), (1.6, -2, -3), bone="jaw")
    h("deep", (-0.9, -2, -9), (0.9, -1.6, -3.6), bone="tongue"), h("ice", (-0.6, -1.95, -12.4), (0.6, -1.65, -8.6), bone="tongue")
    for i in range(5): h("belly", (1.5, -2.4, -14.4 + i * 1.7), (1.9, -1.2 + (i % 2) * 0.4, -13.7 + i * 1.7), bone="jaw", pair=True)
    for x, z1, L in ((0, -12.6, 6.4), (1, -10, 4.4), (-1, -9.4, 5.4), (0.4, -6.6, 4), (-0.6, -4, 3)): hs("jaw", (x, -3.5, z1), (0, -1, 0.3), L, 1.2, 2)  # a beard of icicles
    hs("jaw", (2.6, -2.8, -3), (0.6, -0.35, 0.7), 4.4, 1.3, 3, True)
    g("orb", at((0, -3.6, -9.4)), "head"), g("breath", at((0, -3.7, -8)), "head", (-23, 0, 0))  # between the open jaws, halfway from one to the other
    mx, my, mz = at((0, -3.6, -9.4))
    for r in ((45, 0, 45), (10, 30, 20)): c("orb", "glow", (-2, my - 2, mz - 2), (2, my + 2, mz + 2), r)
    mx, my, mz = mouth = at((0, -3.7, -8))
    c("breath", "gale:x", (-0.05, my - 9.8, mz - 46), (0.05, my + 9.8, mz))
    for r in (0, 45, -45): c("breath", "gale:y", (-9.8, my - 0.05, mz - 46), (9.8, my + 0.05, mz), (0, 0, r), mouth)
    # tail
    z, up, y = 22.5, "body", 27
    for i in range(1, TAIL + 1):
        k = 5.4 - i * 0.42
        g(f"tail_{i}", (0, y, z), up)
        up = f"tail_{i}"
        barrel(up, y, k * 2, k * 2, z - 1.4, z + JOINT + 0.4), c(up, "belly:z", (-k * 0.7, y - k * 1.15, z - 1), (k * 0.7, y - k * 0.7, z + JOINT))
        for j in (1, 4): spike(up, (0, y + k * 0.9, z + j), (0, 0.66, 0.75), 7.6 - i * 0.45, 2.6 - i * 0.14)
        spikes(up, (k * 0.9, y + 0.4, z + 3), (0.8, 0.1, 0.62), 5 - i * 0.2, 1.7)
        z += JOINT
    for d, L, w in (((0, 0, 1), 20, 4.4), ((0.45, 0, 0.9), 14, 3.4), ((-0.45, 0, 0.9), 14, 3.4), ((0, 0.5, 0.87), 12, 3), ((0, -0.42, 0.9), 11, 2.8), ((0.85, 0.1, 0.52), 9, 2.4), ((-0.85, 0.1, 0.52), 9, 2.4)): spike(up, (0, y, z - 1), d, L, w, 4)
    # legs, straight down at rest
    for s, S in ((1, "r"), (-1, "l")):
        def k(bone, mat, a, b, rot=None): one(s, bone + S, mat, a, b, rot)
        def sp(bone, p, d, *a): spike(bone + S, (s * p[0], *p[1:]), (s * d[0], *d[1:]), *a)
        g("thigh_" + S, (s * 8, 27, 13), "body"), g("shin_" + S, (s * 8.4, 15.5, 13), "thigh_" + S), g("paw_" + S, (s * 8.4, 5, 13), "shin_" + S), g("toes_" + S, (s * 8.4, 2, 8), "paw_" + S)
        k("thigh_", "scale", (4.4, 19, 7), (12.4, 31, 19)), k("thigh_", "scale", (5.4, 14, 9), (11.6, 20, 17)), k("shin_", "scale", (5.6, 9, 10), (11.2, 17, 16.4)), k("shin_", "scale", (6, 4, 10.8), (10.8, 9.6, 15.4)), k("shin_", "belly", (6.6, 5, 10.2), (10.2, 14.6, 11.4))
        g("arm_" + S, (s * 9, 26.5, -10), "chest"), g("fore_" + S, (s * 9.4, 15.5, -10), "arm_" + S), g("claw_" + S, (s * 9.4, 5, -10), "fore_" + S), g("digits_" + S, (s * 9.4, 2, -15), "claw_" + S)
        k("arm_", "scale", (5.8, 14, -14.4), (12.8, 29.6, -5)), k("fore_", "scale", (6.6, 9, -13), (12.2, 17, -7)), k("fore_", "scale", (7, 4, -12.4), (11.8, 9.6, -7.8)), k("fore_", "belly", (7.6, 5, -13.4), (11.2, 14.6, -12.2))
        for bone, toes, x, z0 in (("paw_", "toes_", 8.4, 13), ("claw_", "digits_", 9.4, -10)):
            k(bone, "scale", (x - 3.6, 0.8, z0 - 5.4), (x + 3.6, 6, z0 + 3.6)), sp(bone, (x, 2, z0 + 3), (0, -0.25, 1), 4, 1.6, 2)
            for dx in (-2.5, 0, 2.5): k(toes, "scale", (x + dx - 1.15, 0.3, z0 - 9), (x + dx + 1.15, 3.2, z0 - 5)), sp(toes, (x + dx, 1.8, z0 - 8.6), (dx * 0.05, -0.3, -1), 5, 1.6)
        sp("shin_", (8.4, 14.6, 15.4), (0.1, 0.6, 0.8), 7.4, 2.4), sp("fore_", (9.6, 14.6, -7.6), (0.15, 0.6, 0.8), 7.4, 2.4), sp("thigh_", (11.8, 25, 11), (0.9, 0.5, 0.4), 7.6, 2.8), sp("arm_", (12, 25, -11), (0.9, 0.5, 0.35), 9, 3.2)
        # wings
        w, wy, wz = w0, 34, -8
        x1, x2 = w + UPPER, w + UPPER + FORE
        g("wing_" + S, (s * w, wy, wz), "chest"), g("web_" + S, (s * w, wy, wz), "wing_" + S), g("elbow_" + S, (s * x1, wy, wz), "wing_" + S), g("skin_" + S, (s * x1, wy, wz), "elbow_" + S), g("wrist_" + S, (s * x2, wy, wz), "elbow_" + S)
        k("wing_", "scale", (w - 4, wy - 4, wz - 4), (w + 11, wy + 4, wz + 4.4)), k("wing_", "scale", (w + 10, wy - 3, wz - 3), (x1 + 1.8, wy + 3, wz + 3.2)), k("elbow_", "scale", (x1 - 1.8, wy - 2.6, wz - 2.6), (x1 + 16, wy + 2.6, wz + 2.6)), k("elbow_", "scale", (x1 + 15, wy - 2, wz - 2), (x2 + 1.4, wy + 2, wz + 2))
        sp("elbow_", (x1, wy, wz - 1.6), (0.1, 0.2, -1), 14, 3.6), sp("elbow_", (x1 + 14, wy + 0.8, wz - 1.6), (0.25, 0.4, -0.9), 8, 2.6), sp("wing_", (w + 4, wy + 3.2, wz), (0.35, 0.85, 0.4), 13, 4), sp("wing_", (w + 11, wy + 2.6, wz), (0.45, 0.8, 0.35), 10, 3.2), sp("wing_", (w + 17, wy + 2.4, wz), (0.5, 0.8, 0.3), 7, 2.6)
        sp("wrist_", (x2, wy, wz - 0.8), (0.35, 0.1, -0.95), 14, 3.4), sp("wrist_", (x2, wy + 0.8, wz - 0.6), (0.4, 0.5, -0.8), 10, 2.8), sp("wrist_", (x2, wy - 0.6, wz - 0.4), (0.6, -0.5, -0.7), 7.4, 2.4)
        k("web_", f"web:arm:{S}", (w, wy - 0.04, wz), (x1, wy + 0.04, wz + BACK + 1)), k("skin_", f"web:fore:{S}", (x1, wy - 0.04, wz), (x2, wy + 0.04, wz + WRIST + 1))
        for i, L in enumerate(FINGER):
            bone, tip, dy, mid = f"finger{i}_", f"tip{i}_", -0.16 * i, x2 + L / 2
            deep = L * float(np.sin(np.radians((*FAN, 92)[i + 1] - FAN[i])))
            g(bone + S, (s * x2, wy, wz), "wrist_" + S, (0, -s * FAN[i], 0)), g(tip + S, (s * mid, wy, wz), bone + S)
            k(bone, f"web:{i}:{S}:a", (x2, wy - 0.04 + dy, wz), (mid, wy + 0.04 + dy, wz + deep)), k(tip, f"web:{i}:{S}:b", (mid, wy - 0.04 + dy, wz), (x2 + L, wy + 0.04 + dy, wz + deep))
            k(bone, "belly", (x2 - 0.8, wy - 1.3, wz - 1.3), (mid + 0.7, wy + 1.3, wz + 1.3)), k(tip, "ice", (mid - 0.7, wy - 0.95, wz - 0.95), (x2 + L * 0.8, wy + 0.95, wz + 0.95)), k(tip, "glow", (x2 + L * 0.78, wy - 0.55, wz - 0.55), (x2 + L + 3, wy + 0.55, wz + 0.55))
            sp(bone, (x2 + L * 0.25, wy + 0.8, wz), (0.5, 0.85, -0.2), 5, 1.8, 2)
    # what can be struck: cubes nobody sees, because the boxes of the server do not turn with the body
    def hit(name, parent, at, wide, high=None):
        g(f"hit_{name}", at, parent), c(f"hit_{name}", "hit", (at[0] - wide / 2, at[1] - (high or wide) / 2, at[2] - wide / 2), (at[0] + wide / 2, at[1] + (high or wide) / 2, at[2] + wide / 2))
    hit("head", "head", at((0, 0.8, -3)), 11.5), hit("snout", "head", at((0, -0.6, -11.6)), 9), hit("chest", "chest", (0, 27, -8.5), 19), hit("body", "body", (0, 26.6, 11), 17)
    for i, w in ((2, 11), (4, 10), (6, 9)): hit(f"neck_{i}", f"neck_{i}", (0, 28.6, -18 - LINK * (i - 0.5)), w)
    for i, w in ((2, 11.5), (4, 10), (6, 9), (8, 9)): hit(f"tail_{i}", f"tail_{i}", (0, 27, 22.5 + JOINT * (i - 1)), w)
    for s, S in ((1, "r"), (-1, "l")):
        for bone, x, z in (("thigh", 8.4, 13), ("arm", 9.3, -10)): hit(f"{bone}_{S}", f"{bone}_{S}", (s * x, 21.5, z), 10.5, 14)
        for bone, x, z in (("shin", 8.4, 13), ("fore", 9.4, -10)): hit(f"{bone}_{S}", f"{bone}_{S}", (s * x, 9.5, z), 8, 12)
        for bone, x, z in (("paw", 8.4, 9.5), ("claw", 9.4, -13.5)): hit(f"{bone}_{S}", f"{bone}_{S}", (s * x, 3, z), 10, 6)
        hit(f"wing_{S}", f"wing_{S}", (s * (w0 + UPPER / 2), 34, -7), 14, 9), hit(f"elbow_{S}", f"elbow_{S}", (s * (w0 + UPPER + FORE / 2), 34, -7), 14, 8)
    m.save()
    path = B.HERE / f"{NAME}.bbmodel"
    d = json.loads(path.read_text(encoding="utf-8"))
    for e in d["elements"]:
        if e["name"].startswith("hit_"):
            for f in e["faces"].values(): f["texture"] = None
    path.write_text(json.dumps(d), encoding="utf-8")


if __name__ == "__main__":
    model()
    import frost_dragon_motion
    frost_dragon_motion.main()
