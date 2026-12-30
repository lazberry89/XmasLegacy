"""Frozen as a boss: the same half-bone, half-flesh body, now a crowned king of ice in broken plate with a double axe.
Drawn in the units of build.py and written SCALE times as big. Front is north (-Z), the bone half is its right side (+X).
At rest it stands straight with its arms down; every stance comes from boss_motion.py.
Usage: python boss.py   (writes frozen_boss.bbmodel with its animations)"""
import json

import numpy as np

import build as B
from build import noise, h3, ramp

SCALE = 2
WIDE = {f"{part}_{S}": s * by for part, by in (("arm", 2), ("forearm", 2), ("leg", 1.2), ("shin", 1.2), ("foot", 1.2)) for s, S in ((1, "r"), (-1, "l"))}  # shoulders and stance are wider than Frozen's
ARM, LEG = 9.4, 3.8

B.PPU = 1  # at twice the size this keeps the pixels as big as the vanilla ones
B.R |= {
    "steel": ramp("#10151f", "#1d2636", "#2f3c51", "#4c5e78", "#8299b3"),
    "trim": ramp("#3f4f66", "#6a8099", "#9db3c7", "#cbdce9", "#f6fcff"),
    "fur": ramp("#66788f", "#8ea2b8", "#b7c8d8", "#dbe6ef", "#fbfdff"),
    "cape": ramp("#0a1226", "#101d3a", "#182b52", "#23406f", "#365d94"),
    "mail": ramp("#0d1017", "#181e29", "#262f3e", "#3a4658", "#56667b"),
}
B.LIT = ("ice", "glow", "sigil", "rune")
B.R["none"] = B.R["bone"]
plain = B.paint


def glyph(kind, x, y):
    """Magic drawn in light, for x and y in -1..1: `full` is a circle by itself, `rim`, `runes` and `star` are its parts for circles that turn against each other."""
    r, a = np.hypot(x, y), np.arctan2(y, x)
    line = (1.05 if x.shape[1] < 100 else 2.1) / x.shape[1]  # one pixel, or two on a large one

    def ring(at, w=line): return np.abs(r - at) < w
    def rays(n, w=line, turn=0):
        fold = np.abs((a + turn + np.pi / n) % (2 * np.pi / n) - np.pi / n)
        return r * np.sin(fold) < w, r * np.sin(fold), r * np.cos(fold)
    def polygon(n, at, turn=0, w=line): return np.abs(rays(n, turn=turn)[2] - at) < w
    ray, across, along = rays(6)
    flake = ray & (r < 0.72) | (np.abs(across - (along - 0.36)) < line * 1.3) & (across < 0.17) & (r < 0.7) | (np.abs(across - (along - 0.2)) < line * 1.3) & (across < 0.1) & (r < 0.4)
    if kind == "full": on = ring(0.93, line * 1.3) | ring(0.76) | flake | (np.abs(r - 0.845) < 0.05) & (np.floor(a * 24 / np.pi) % 3 == 0) | (r < 0.12)
    if kind == "star": on = flake | ring(0.86) | ring(0.94) | (r < 0.1) | ring(0.2)
    if kind == "runes":
        cell, inside = np.floor((a + np.pi) * 14 / np.pi), ((a + np.pi) * 14 / np.pi) % 1
        code = h3(np.stack([cell, np.floor((r - 0.72) * 22), np.floor(inside * 5)], -1), 5)
        on = ring(0.96) | ring(0.66) | (r > 0.72) & (r < 0.9) & (inside > 0.15) & (inside < 0.85) & (code > 0.45)
    if kind == "rim":
        on = ring(0.97, line * 1.4) | ring(0.9) | polygon(3, 0.45, np.pi / 2) & (r < 0.9) | polygon(3, 0.45, -np.pi / 2) & (r < 0.9) | ring(0.45)
        for i in range(6):
            q = np.hypot(x - 0.9 * np.sin(i * np.pi / 3), y - 0.9 * np.cos(i * np.pi / 3))
            on = on & (q > 0.075) | (np.abs(q - 0.075) < line) | (q < 0.03)
    return on, r < 0.93, r < 0.5


def paint(mat, p, uvn, face, seed):
    p, base = p / Boss.scale, mat.split(":")[0]
    u, v = uvn[..., 0], uvn[..., 1]
    if base == "sigil":  # sigil:<kind>:<axis it looks along>
        kind, axis = mat.split(":")[1:]
        on, faint, core = glyph(kind, u * 2 - 1, v * 2 - 1)
        col = np.where(core[..., None], B.R["glow"][3], B.R["glow"][1])
        alpha = np.where(on, 235, np.where(faint, 34, 0)) * (face in {"x": ("east", "west"), "y": ("up", "down"), "z": ("north", "south")}[axis])
        return np.concatenate([col, alpha[..., None].astype(float)], -1)
    if base == "rune": base = mat = "glow"
    if base in ("steel", "trim", "mail", "cape", "fur"):
        n, fine = noise(p, 2.6, seed), h3(np.floor(p * 2), seed + 9)
        light = {"up": 1.0, "down": -1.1, "north": 0.15, "south": -0.1, "east": 0, "west": -0.1}[face]
        rim = (v < 0.14) * 0.9 - (v > 0.86) * 0.6 if face not in ("up", "down") else 0 * n
        if base in ("steel", "trim"):
            scratch = np.abs(noise(p * [1, 0.45, 1], 2.2, seed + 7) - 0.5) < 0.018
            t = 1.75 + light + rim + (n - 0.5) * 1.5 + (fine - 0.5) * 0.35 + scratch * 1.3
        elif base == "mail": t = 1.8 + light * 0.6 + ((np.floor(p[..., 0] * 2) + np.floor(p[..., 1] * 2) + np.floor(p[..., 2] * 2)) % 2) * 1.1 + (n - 0.5) * 1.6
        elif base == "cape":  # long folds, frozen stiff and pale at the bottom
            t = 1.7 + light * 0.5 + np.sin(p[..., 0] * 1.9 + noise(p, 6, seed) * 3) * 0.75 + (n - 0.5) + np.clip((9 - p[..., 1]) / 7, 0, 1) * 1.4
        else: t = 2.3 + light * 0.8 + (h3(np.floor(p * [2, 0.8, 2]), seed + 3) - 0.5) * 2.2 - v * 1.0 * (face not in ("up", "down"))
        col = B.R[base][np.clip(np.round(t), 0, 4).astype(int)]
        a = np.full(n.shape, 255.0)
        if base in ("steel", "cape", "mail"):
            frost = noise(p, 1.7, seed + 61) > (0.56 if face == "up" else 0.84)
            col = np.where(frost[..., None], B.R["snow"][np.clip(np.round(t), 1, 4).astype(int)] * 0.96, col)
        if ":rag" in mat:
            cut = 0.5 + 0.5 * h3(np.floor(np.stack([p[..., 0], 0 * n, 0 * n], -1)), seed + 71)
            a = np.where(v > cut, 0, a) if face not in ("up", "down") else a * (face == "up")
        return np.concatenate([col, a[..., None]], -1)
    if base == "veil":  # thin ice with the folds of the cape
        t = 2.2 + np.sin(p[..., 0] * 1.9 + noise(p, 6, seed) * 3) * 0.9 + (noise(p, 2.4, seed) - 0.5) * 2
        a = np.clip(120 + t * 18 - (v * 60 if ":rag" in mat else 0), 60, 200)
        if ":rag" in mat: a = np.where(v > 0.45 + 0.55 * h3(np.floor(np.stack([p[..., 0], 0 * u, 0 * u], -1)), seed + 71), 0, a) if face not in ("up", "down") else a * 0
        return np.concatenate([B.R["ice"][np.clip(np.round(t), 0, 4).astype(int)], np.broadcast_to(a[..., None], a.shape + (1,))], -1)
    if base == "orb":
        out = plain("ice", p, uvn, face, seed)
        out[..., 3] = 110
        return out
    return plain(mat, p, uvn, face, seed)


B.paint = paint


class Boss(B.Model):
    def cube(self, parent, mat, a, b, rot=None, origin=None):
        """One bone per joint: unlike Frozen's, this skin does not come off."""
        self.n += 1
        dx = WIDE.get(parent, 0) if self.shifting else 0
        a, b = (a[0] + dx, *a[1:]), (b[0] + dx, *b[1:])
        name = f"{parent}_{self.n}"
        self.mat[name] = mat
        o = origin or [(x + y) / 2 for x, y in zip(a, b)]
        self.ops.append({"op": "add-cube", "name": name, "parent": parent, "from": list(a), "to": list(b), "origin": list(o)} | ({"rotation": list(rot)} if rot else {}))

    shifting, scale = False, SCALE

    def save(self):
        for o in self.ops:
            for k in ("from", "to", "origin"):
                if k in o: o[k] = [round(x * self.scale, 3) for x in o[k]]
        super().save()
        path = B.HERE / f"{self.name}.bbmodel"
        d = json.loads(path.read_text(encoding="utf-8"))
        for i, e in enumerate(d["elements"]):  # a hair's breadth apart, or faces in one plane flicker
            k = 0.012 * (i % 11)
            e["from"], e["to"] = [round(v - k, 3) for v in e["from"]], [round(v + k, 3) for v in e["to"]]
        path.write_text(json.dumps(d), encoding="utf-8")


def rig(m):
    g = m.group
    g("root", (0, 0, 0)), g("body", (0, 19, 0), "root"), g("chest", (0, 25, 0), "body"), g("neck", (0, 34.5, 0), "chest"), g("head", (0, 38, 0), "neck")
    g("hair", (0, 44.5, 3), "head")
    g("cape", (0, 35, 4.4), "chest"), g("cape_mid", (0, 23.5, 4.9), "cape"), g("cape_low", (0, 12.5, 5.3), "cape_mid")
    g("tabard", (0, 20.5, -3), "body")
    for s, S in ((1, "r"), (-1, "l")):
        g("pauldron_" + S, (s * 7.6, 34, 0), "chest")
        g("arm_" + S, (s * ARM, 33.5, 0), "chest"), g("forearm_" + S, (s * ARM, 23.5, 0), "arm_" + S), g("hand_" + S, (s * ARM, 12.8, 0), "forearm_" + S)
        for i, z in enumerate((-1.75, -0.6, 0.55, 1.7), 1):
            g(f"finger_{S}{i}", (s * ARM, 9, z), "hand_" + S), g(f"tip_{S}{i}", (s * ARM, 6.5, z), f"finger_{S}{i}")
        g(f"finger_{S}5", (s * ARM, 11.6, -1.9), "hand_" + S, [42, 0, 0]), g(f"tip_{S}5", (s * ARM, 9.2, -1.9), f"finger_{S}5")
        g("leg_" + S, (s * LEG, 19, 0), "root"), g("shin_" + S, (s * LEG, 10, 0), "leg_" + S), g("foot_" + S, (s * LEG, 1.8, 0), "shin_" + S)


def armour(m):
    c = m.cube
    def both(g, mat, a, b, rot=None):  # mirrored on both sides
        for s, S in ((1, "r"), (-1, "l")):
            c(g.replace("*", S), mat, (min(s * a[0], s * b[0]), a[1], a[2]), (max(s * a[0], s * b[0]), b[1], b[2]), (rot[0], rot[1] * s, rot[2] * s) if rot else None)
    def left(g, mat, a, b, rot=None): c(g, mat, (-b[0], a[1], a[2]), (-a[0], b[1], b[2]), (rot[0], -rot[1], -rot[2]) if rot else None)
    # breastplate: whole over the flesh, burst open over the frozen heart
    left("chest", "steel", (0.2, 30.4, -4.6), (4.2, 35, -1), (4, -6, 0)), left("chest", "steel", (3.4, 30, -4), (7.6, 35.2, 2.4), (0, 0, 5)), left("chest", "steel", (0.3, 27.4, -4.1), (6.4, 30.8, 1.8), (-5, 0, 4)), left("chest", "steel", (0.4, 24.8, -3.4), (5.2, 27.9, 1.8), (-7, 0, 4))
    left("chest", "trim", (0, 29.9, -4.75), (6.9, 30.7, -3.4), (0, 0, 6)), left("chest", "trim", (0.1, 27.1, -4.3), (5.8, 27.8, -3), (0, 0, 6)), left("chest", "trim", (0, 25, -4.55), (0.8, 35.2, -3.4))
    c("chest", "steel", (0.6, 33.2, -4.3), (6.8, 35.4, -1.4), (6, 0, -9)), c("chest", "steel", (5.2, 29.6, -3.4), (7.4, 34.4, 2.6), (0, 0, -7)), c("chest", "steel", (0.5, 31.8, -4.4), (2.2, 33.8, -2.8), (0, 0, 24)), c("chest", "steel", (4, 25, -3.1), (5.6, 27.6, 1.8), (0, 0, -16))
    c("chest", "trim", (0.4, 34.7, -4.5), (7, 35.5, -2.6), (6, 0, -9))
    c("chest", "steel", (-7, 26.4, 1.9), (7, 35.2, 4.2)), c("chest", "steel", (-5.4, 24.6, 1.7), (5.4, 27, 3.7))
    for at, L, w, rot in (((5.4, 31, -3), 4.6, 1.5, (-58, 0, -38)), ((4.8, 28, -2.6), 3.6, 1.3, (-70, 0, -62)), ((1.4, 27, -2.6), 3.2, 1.1, (-82, 0, 28))): B.spike(m, "chest", "ice", at, L, w, rot)
    # gorget and a mantle of frozen fur
    rng = np.random.default_rng(3)
    for i, a in enumerate(np.linspace(-150, 150, 17)):
        q = np.radians(a + 180)
        x, z, L = np.sin(q) * 7.6, 0.6 - np.cos(q) * -4.2, 3.4 + rng.uniform(-0.5, 1.4) + (abs(a) < 80) * 0.8
        c("chest", "fur", (x - 1.55, 37 - L - abs(x) * 0.12, z - 1.2), (x + 1.55, 37.6 - abs(x) * 0.16, z + 1.2), (float(-np.cos(q) * -16), 0, float(np.sin(q) * 20 + rng.uniform(-7, 7))), (x, 37, z))
    both("chest", "fur", (1.5, 35.2, -1.8), (7, 37.2, 4.6), (0, 0, -8))
    # pauldrons
    both("pauldron_*", "steel", (6.6, 32.6, -4), (13.2, 36.2, 4), (0, 0, -17)), both("pauldron_*", "steel", (8, 30.4, -3.6), (13.6, 33.6, 3.6), (0, 0, -9)), both("pauldron_*", "steel", (9.6, 28.4, -3.1), (13.5, 31.2, 3.1), (0, 0, -4))
    both("pauldron_*", "trim", (6.6, 35.6, -4.25), (13.5, 36.6, -3.2), (0, 0, -17)), both("pauldron_*", "trim", (6.6, 35.6, 3.2), (13.5, 36.6, 4.25), (0, 0, -17)), both("pauldron_*", "trim", (12.6, 32.4, -4.25), (13.9, 33.4, 4.25), (0, 0, -17)), both("pauldron_*", "trim", (12.9, 28.2, -3.4), (13.9, 29.2, 3.4))
    both("pauldron_*", "rune", (9.4, 32.2, -4.2), (10.6, 34.6, -3.8), (0, 0, -17))
    for at, L, w, rot in (((9.6, 35.4, 0), 13, 3.2, (4, 0, -22)), ((11.8, 34.4, -1.6), 9, 2.5, (-16, 0, -46)), ((8, 36, 1.8), 9, 2.4, (22, 0, -8)), ((12.6, 33, 1.4), 7, 2, (22, 0, -66)), ((9.4, 35.6, -2.8), 5.5, 1.8, (-34, 0, -14))): B.spike(m, "pauldron_r", "ice", at, L, w, rot, 4)
    for x, y, L, r in ((-8.6, 36, 6.5, 14), (-10.8, 35.4, 8, 32), (-12.8, 33.8, 6, 54)): B.spike(m, "pauldron_l", "trim", (x, y, 0), L, 1.9, (0, 0, r), 3, tip="ice")
    # belt, tabard, tassets
    c("body", "steel", (-4.8, 18, -2.8), (4.8, 20.6, 3)), c("body", "trim", (-5.2, 20.2, -3.2), (5.2, 21.8, 3.3)), c("body", "trim", (-1.7, 19.2, -3.8), (1.7, 22.6, -3), (0, 0, 45)), c("body", "rune", (-0.9, 20, -4.1), (0.9, 21.8, -3.4), (0, 0, 45))
    left("body", "mail", (0.1, 21.4, -2.2), (4.2, 26, 2.4)), left("body", "trim", (0.1, 23.2, -2.5), (4.4, 24, 2.6), (0, 0, -3))
    c("tabard", "cape", (-2.2, 6, -3.5), (2.2, 20.6, -3.1)), c("tabard", "cape:rag", (-2.2, 1.6, -3.5), (2.2, 6, -3.1)), both("tabard", "trim", (1.8, 6, -3.7), (2.5, 20.6, -2.95))
    for z, w in ((9, 1.8), (12.5, 1.4)): c("tabard", "rune", (-w / 2, z, -3.75), (w / 2, z + w, -3.4), (0, 0, 45))
    both("leg_*", "steel", (4.2, 13.4, -2.9), (6.9, 20.2, 2.9), (0, 0, 8)), both("leg_*", "steel", (4.8, 10.8, -2.5), (7.1, 14.6, 2.5), (0, 0, 5)), both("leg_*", "trim", (4.9, 10.5, -2.8), (7.5, 11.4, 2.8), (0, 0, 5)), both("leg_*", "trim", (4.5, 13.4, -3.2), (7.3, 14.3, 3.2), (0, 0, 8))
    # legs
    left("leg_l", "mail", (1.8, 9.6, -2.3), (5.8, 19.4, 2.3)), c("leg_r", "cape:rag", (1.8, 11, -2.2), (5.8, 19.6, 2.2))
    both("shin_*", "trim", (2.1, 8.8, -3.2), (5.5, 11.6, -1), (0, 0, 0)), both("shin_*", "steel", (3, 11, -3.4), (4.6, 13, -1.6), (-14, 0, 0))
    left("shin_l", "steel", (1.7, 1.6, -2.4), (5.9, 9.6, 2.3)), left("shin_l", "trim", (3.3, 2, -2.8), (4.3, 9, -2.2))
    c("shin_r", "steel", (1.7, 1.6, -2.4), (5.9, 5.6, 2.3), (0, 0, 3)), c("shin_r", "steel", (4.2, 5, -2.2), (5.9, 9.6, 2.2)), c("shin_r", "ice", (2.4, 5, -1.7), (4.6, 7, 1.5), (0, 12, 0))
    both("foot_*", "steel", (1.7, 0, -4.2), (5.9, 2.6, 2.6)), both("foot_*", "steel", (2.2, 0, -6.4), (5.4, 1.7, -4)), both("foot_*", "trim", (3, 0, -7.8), (4.6, 1.2, -6)), both("foot_*", "trim", (1.5, 1.9, -3.4), (6.1, 2.9, 2.8))
    for s, L in ((1, 5), (-1, 3.6)): B.spike(m, "shin_r" if s > 0 else "shin_l", "ice", (s * 5.6, 8.6, 0.6), L, 1.5, (24, 0, -24 * s), 3)
    # arms: plate on the flesh, ice on the bone
    left("arm_l", "mail", (7.6, 23.4, -2), (11.2, 33.6, 2)), left("arm_l", "steel", (7.3, 21.8, -2.4), (11.7, 25, 2.5)), left("arm_l", "trim", (8.6, 22.2, 2), (10.4, 24.6, 3.6), (-18, 0, 0))
    left("forearm_l", "steel", (7.5, 13.4, -2.3), (11.5, 22, 2.2)), left("forearm_l", "steel", (10.6, 14.6, -2.7), (12.4, 21.8, 2.6), (0, 0, 7)), left("forearm_l", "trim", (7.2, 12.6, -2.6), (11.9, 13.9, 2.6)), left("forearm_l", "trim", (7.2, 20.8, -2.6), (11.9, 21.7, 2.6)), left("forearm_l", "rune", (12, 16, -0.6), (12.7, 20, 0.6), (0, 0, 7))
    for z in (-1.6, 1.6): B.spike(m, "forearm_l", "trim", (-11.9, 17.5 + z, z), 4, 1.2, (z * 6, 0, 26), 2, tip="ice")
    c("arm_r", "ice", (7.7, 22, -1.9), (11.1, 25.4, 1.9), (0, 12, 0)), c("arm_r", "ice", (8.2, 26.6, -1.3), (10.6, 29, 1.2), (0, 20, 8))
    c("forearm_r", "steel", (9.6, 13.6, -2.4), (11.9, 20.4, 2.4), (0, 0, -4)), c("forearm_r", "trim", (7.3, 12.6, -2.5), (11.8, 13.9, 2.5)), c("forearm_r", "ice", (8, 14.6, -1.5), (10.4, 18.4, 1.4), (0, 16, 0))
    for at, L, w, rot in (((11.4, 17, 0.8), 8, 2, (20, 0, -20)), ((11, 14.6, 0.4), 5, 1.5, (28, 0, -34)), ((11, 20, -0.8), 5.5, 1.5, (-8, 0, -30))): B.spike(m, "forearm_r", "ice", at, L, w, rot)
    # hands
    for s, S, palm, finger in ((1, "r", "bone", "bone"), (-1, "l", "steel", "steel")):
        x = s * ARM
        c("hand_" + S, palm, (x - 0.9, 8.6, -2.3), (x + 0.9, 13, 2.3)), c("hand_" + S, "ice" if s > 0 else "trim", (x + (0.6 if s > 0 else -1.2), 9.4, -2), (x + (1.2 if s > 0 else -0.6), 12, 2))
        c("hand_" + S, "gore" if s < 0 else "ice", (x - s * 1 - 0.1, 9.6, -1.4), (x - s * 1 + 0.1, 12.2, 1.4))
        for i, z in enumerate((-1.75, -0.6, 0.55, 1.7), 1):
            d = (0, 0.5, 0.35, -0.5)[i - 1]
            c(f"finger_{S}{i}", finger, (x - 0.55, 6.3 - d * 0.4, z - 0.5), (x + 0.55, 9.2, z + 0.5)), c(f"tip_{S}{i}", finger, (x - 0.45, 4.4 - d, z - 0.42), (x + 0.45, 6.7, z + 0.42)), c(f"tip_{S}{i}", "ice", (x - 0.3, 2.6 - d, z - 0.28), (x + 0.3, 4.7 - d, z + 0.28))
        c(f"finger_{S}5", finger, (x - 0.6, 9, -2.5), (x + 0.6, 12, -1.3)), c(f"tip_{S}5", finger, (x - 0.45, 7.2, -2.35), (x + 0.45, 9.4, -1.45)), c(f"tip_{S}5", "ice", (x - 0.3, 5.6, -2.2), (x + 0.3, 7.5, -1.6))


def crown(m):
    c = m.cube
    c("head", "trim", (-3.7, 44.6, -3.8), (3.7, 46.1, -2.8)), c("head", "trim", (-3.8, 44.6, -3.4), (-2.8, 46.1, 3.6)), c("head", "trim", (2.8, 44.6, -3.4), (3.8, 46.1, 3.6)), c("head", "trim", (-3.4, 44.6, 2.8), (3.4, 46.1, 3.8))
    c("head", "trim", (-1.1, 44, -4.3), (1.1, 46.2, -3.5), (0, 0, 45)), c("head", "rune", (-0.6, 44.5, -4.55), (0.6, 45.7, -3.9), (0, 0, 45))
    for x, z, L, w, rx, rz in ((0, -3.3, 9.5, 1.8, 5, 0), (-2, -3.2, 6.6, 1.4, 6, 9), (2, -3.2, 6.6, 1.4, 6, -9), (-3.4, -1.2, 5, 1.2, 0, 16), (3.4, -1.2, 5, 1.2, 0, -16), (-3.3, 1.6, 5.6, 1.2, -8, 14), (3.3, 1.6, 5.6, 1.2, -8, -14), (0, 3.3, 6.6, 1.4, -12, 0)):
        B.spike(m, "head", "ice", (x, 45.6, z), L, w, (rx, 0, rz), 4)
    B.horns(m, "head", 1.02, 43.6, "ice")
    # long white hair and the last of a beard
    for x, z, w, h, r in ((-3.7, 2.2, 2.6, 15, 5), (-1.4, 3.1, 2.8, 18, 1), (1.2, 3, 2.4, 14, -4)): c("hair", "hair:rag", (x, 45 - h, z), (x + w, 45, z + 0.5), (0, 0, r), (x + w / 2, 45, z))
    c("head", "hair:rag", (-3.75, 34, -2.4), (-3.35, 45, 1.6), (0, 0, 2)), c("head", "hair:rag", (-2.3, 31.6, -3.5), (0.3, 38.4, -3.1), (-7, 0, 3))
    for x, h in ((0.5, 1.8), (1.2, 1.1)): c("head", "ice", (x, 37.2 - h, -3), (x + 0.5, 37.4, -2.5))


def cape(m):
    c = m.cube
    def half(y): return 6.4 + (35 - y) * 0.17
    for bone, y1, y0, z, last in (("cape", 35, 23.2, 4.4, 0), ("cape_mid", 23.8, 12.2, 4.9, 0), ("cape_low", 12.8, 0.6, 5.3, 1)):
        n = 5
        for i in range(n):
            w = half((y0 + y1) / 2)
            a, b = -w + 2 * w * i / n, -w + 2 * w * (i + 1) / n
            c(bone, "cape:rag" if last else "cape", (a - 0.25, y0 + (i % 2) * 1.2 * last, z - (i % 2) * 0.25), (b + 0.25, y1, z + 0.5 - (i % 2) * 0.25), (0, 0, (i - 2) * 1.6), ((a + b) / 2, y1, z))
        for s in (-1, 1): c(bone, "trim:rag" if last else "trim", (s * half((y0 + y1) / 2) - 0.45, y0, z - 0.15), (s * half((y0 + y1) / 2) + 0.45, y1, z + 0.75), (0, 0, s * 3.4), (s * half((y0 + y1) / 2), y1, z))
    for a in (0, 60, 120):  # the snowflake it rules under
        c("cape", "rune", (-0.4, 24.6, 4.95), (0.4, 34.4, 5.15), (0, 0, a), (0, 29.5, 5))
    for a in range(0, 360, 60):
        for r in (38, -38): c("cape", "rune", (-0.3, 32.2, 4.97), (0.3, 34, 5.17), (0, 0, a + r), (float(-np.sin(np.radians(a)) * 2.7 + np.sin(np.radians(a + r)) * 2.7), 29.5 + float(np.cos(np.radians(a)) * 2.7 - np.cos(np.radians(a + r)) * 2.7), 5))


def axe(m):
    """Along +y from the grip; the two blades lie in the y-z plane, so a swing of the arm leads with an edge."""
    x, y = ARM - 1.5, 8.2
    m.group("axe", (x, y, 0), "hand_r", [-90, 0, 0])
    def c(mat, a, b, rot=None, o=None): m.cube("axe", mat, (x + a[0], y + a[1], a[2]), (x + b[0], y + b[1], b[2]), rot, (x + o[0], y + o[1], o[2]) if o else None)
    c("wood", (-0.7, -5.5, -0.7), (0.7, 24, 0.7)), c("cloth", (-0.9, -3.4, -0.9), (0.9, 3.4, 0.9)), c("trim", (-1, -7, -1), (1, -5.4, 1)), c("ice", (-0.6, -7.8, -0.6), (0.6, -6.8, 0.6), (0, 45, 0))
    for k in (4, 8.6, 12.4): c("trim", (-0.95, k, -0.95), (0.95, k + 0.8, 0.95))
    c("steel", (-1.7, 15.4, -2.2), (1.7, 23.4, 2.2)), c("trim", (-1.9, 14.8, -1.5), (1.9, 16, 1.5)), c("trim", (-1.9, 22.8, -1.5), (1.9, 24, 1.5)), c("rune", (-2.1, 18, -1.2), (2.1, 20.8, 1.2), (45, 0, 0))
    for s in (1, -1):
        def b(mat, y0, y1, z0, z1, t, rot=0): c(mat, (-t, 19.4 + y0, min(s * z0, s * z1)), (t, 19.4 + y1, max(s * z0, s * z1)), (rot * s, 0, 0) if rot else None)
        b("steel", -2.6, 2.6, 2, 4, 1.25), b("steel", -3.6, 3.6, 3.8, 5.6, 1.05), b("steel", -5, 5, 5.4, 7.2, 0.85), b("steel", -6.6, 6.6, 7, 8.6, 0.65)
        b("ice", -7.8, 7.8, 8.5, 9.6, 0.45), b("glow", -6, 6, 9.5, 10.2, 0.25)
        b("ice", 7, 10.2, 7.3, 8.9, 0.42, -16), b("ice", -10.2, -7, 7.3, 8.9, 0.42, 16), b("trim", 3.4, 4.3, 3.6, 7.4, 1.1, -38), b("trim", -4.3, -3.4, 3.6, 7.4, 1.1, 38)
        b("rune", -0.5, 0.5, 3.4, 7.8, 1.12), b("rune", -1.8, 1.8, 5.8, 6.5, 1)
    for mat, w, h0, h1 in (("steel", 1, 24, 26), ("ice", 0.75, 26, 28.6), ("glow", 0.4, 28.6, 30.4)): c(mat, (-w * 0.7, h0, -w), (w * 0.7, h1, w))


def magic(m):
    """What gathers in the open left hand; the animations keep both bones at size 0 until then."""
    x, y = -ARM + 4.2, 7.6
    m.group("orb", (x, y, 0), "hand_l")
    for r, mat, rot in ((1.1, "glow", (45, 0, 35)), (1.1, "glow", (0, 45, 10)), (1.75, "orb", (30, 20, 45)), (1.75, "orb", (70, 45, 0))): m.cube("orb", mat, (x - r, y - r, -r), (x + r, y + r, r), rot)
    for i in range(6):
        a = np.radians(i * 60)
        m.cube("orb", "ice", (x - 0.35, y + 2.6, -0.35), (x + 0.35, y + 4.4, 0.35), (i * 60, 0, (i % 2) * 24 - 12), (x, y, 0))
    for name, kind, out, r in (("sigil", "runes", 5.2, 8), ("sigil_in", "star", 6.8, 5), ("sigil_far", "star", 8.8, 2.6)):  # one behind the other before the palm
        m.group(name, (-ARM + out, 9.5, 0), "hand_l")
        m.cube(name, f"sigil:{kind}:x", (-ARM + out, 9.5 - r, -r), (-ARM + out + 0.02, 9.5 + r, r))
    m.group("sigil_arm", (-ARM, 15.5, 0), "forearm_l")
    m.cube("sigil_arm", "sigil:runes:y", (-ARM - 5, 15.5, -5), (-ARM + 5, 15.52, 5))


def mist(m):
    m.group("mist", (0, 0, 0), "root")
    for a, b, r in (((-17, -0.5, -6), (17, 9, -5.98), 0), ((-17, -0.5, 6), (17, 10, 6.02), 24), ((-17, -0.5, 0), (17, 8, 0.02), -62)): m.cube("mist", "mist", a, b, [0, r, 0], (0, 0, 0))


def frozen_boss():
    m = Boss("frozen_boss")
    rig(m)
    m.shifting = True
    B.skeleton(m, "bone", "ice")
    m.ops = [o for o in m.ops if not (o["op"] == "add-cube" and o["parent"] == "forearm_r" and o["to"][1] < 14)]  # that hand is replaced
    m.shifting = False
    for r, s in ((45, 1.7), (10, 1.4)): m.cube("chest", "glow", (2 - s, 29.8 - s * 1.5, -0.6 - s), (2 + s, 29.8 + s * 1.5, -0.6 + s), [r, r, 24])
    m.cube("chest", "gore", (-0.7, 25, -3), (0.1, 34, 1.8)), m.cube("neck", "flesh", (-1.6, 33.6, -1.2), (0.2, 38.6, 1.5))
    B.skull(m, "bone", "flesh", "bone")
    c = m.cube
    c("head", "flesh", (-3.4, 41.6, -2.4), (-2.8, 45.4, 2.8)), c("head", "flesh", (-3.25, 43.6, -3.35), (-0.4, 46.7, 2.8)), c("head", "flesh", (-2.45, 37.8, -3.45), (-0.5, 39.5, 0.4)), c("head", "gore", (-0.7, 37.5, -3.4), (-0.2, 39.3, -2.4), [0, 0, 5])
    crown(m)
    for o in m.ops:  # a king's head, a little too big for the neck
        if o.get("parent") in ("head", "hair") or o["name"] == "hair":
            for k in ("from", "to", "origin"):
                if k in o: o[k] = [q + (v - q) * 1.2 for q, v in zip((0, 37.4, 0.6), o[k])]
    armour(m), cape(m), axe(m), magic(m)
    mist(m)
    m.save()


if __name__ == "__main__":
    frozen_boss()
    import boss_ice, boss_motion
    boss_ice.shed(boss_motion.main()).save()
