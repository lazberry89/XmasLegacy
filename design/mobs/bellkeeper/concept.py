"""Concept art of the bell keeper, the boss before Frozen: pictures only, not a .bbmodel yet.
Same units, materials and renderer as design/mobs/frozen, so it can become a model later. Front is north (-Z).
Usage: python concept.py [pose ...]   (pictures of single poses for checking; without arguments the finished sheet)"""
import sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

HERE = Path(__file__).parent
sys.path.insert(0, str(HERE.parent / "frozen"))
import boss as K
import boss_motion as BM
import build as B
from build import h3, noise, ramp
from shot import CORNERS, shoot, turn

B.R |= {
    "bronze": ramp("#1d1713", "#3a2a1d", "#5f4529", "#8c683a", "#c39a5a"),
    "patina": ramp("#1a2b2c", "#2b4746", "#476a64", "#6f948a", "#a6c4b8"),
    "log": ramp("#3d3a39", "#5d5753", "#827a72", "#a89f93", "#cfc8bb"),
    "tile": ramp("#0e1219", "#1a212c", "#2a3442", "#414f60", "#64768a"),
    "robe": ramp("#15161c", "#23252e", "#353843", "#4c505c", "#6b707b"),
    "wrap": ramp("#4a4540", "#6d665d", "#948b7e", "#b9b0a1", "#dad3c6"),
    "ember": ramp("#d2571a", "#f0822a", "#ffab45", "#ffd07a", "#fff0c4"),
    "hide": ramp("#2b2f38", "#4d525c", "#767b83", "#a0a3a7", "#cfd0ce"),
    "ribbon": ramp("#2e0a12", "#54101c", "#821a28", "#b02c36", "#d9584f"),
    "velvet": ramp("#16060f", "#2b0c1c", "#48142b", "#6c213c", "#96384f"),
    "mask": ramp("#73757f", "#a4a5aa", "#cfcdca", "#ebe7df", "#fffdf6"),
}
MINE = ("bronze", "log", "tile", "robe", "wrap", "ember", "hide", "ribbon", "velvet", "mask")
LIT = ("ice", "glow", "ember")


def paint(mat, p, uvn, face, seed):
    base = mat.split(":")[0]
    if base not in MINE: return K.paint(mat, p * K.Boss.scale, uvn, face, seed)
    v = uvn[..., 1]
    n, fine = noise(p, 2.6, seed), h3(np.floor(p * 2), seed + 9)
    light = {"up": 1.0, "down": -1.1, "north": 0.15, "south": -0.1, "east": 0, "west": -0.1}[face]
    side = face not in ("up", "down")
    rim = ((v < 0.12) * 0.8 - (v > 0.88) * 0.6) * side
    t = 1.9 + light + rim + (n - 0.5) * 1.7 + (fine - 0.5) * 0.5
    a = np.full(n.shape, 255.0)
    if base == "log": t = 2.0 + light * 0.7 + (h3(np.floor(p * [2, 0.4, 2]), seed) - 0.5) * 2.0 + (n - 0.5)
    if base in ("robe", "ribbon", "velvet"): t = 1.7 + light * 0.6 + np.sin(p[..., 0] * 1.7 + noise(p, 6, seed) * 4) * 0.7 + (n - 0.5) * 1.2 + np.clip((7 - p[..., 1]) / 6, 0, 1) * 1.3
    if base == "hide": t = 2.1 + light * 0.7 + (h3(np.floor(p * [2, 0.7, 1.2]), seed) - 0.5) * 1.5 + (n - 0.5) * 1.6
    if base == "mask": t = 2.9 + light * 0.5 + (n - 0.5) * 1.1 - (np.abs(noise(p, 2.6, seed + 41) - 0.5) < 0.02) * 2.5
    if base == "wrap": t = 2.2 + light * 0.6 + ((np.floor(p[..., 1] * 1.0) % 2) - 0.5) * 0.9 + (n - 0.5) * 1.3
    if base == "ember": t = 2.2 + (noise(p, 1.6, seed) - 0.5) * 3 + (1 - np.abs(v - 0.55) * 2) * 1.1
    k = np.clip(np.round(t), 0, 4).astype(int)
    col = B.R[base][k]
    if base == "bronze":
        run = noise(p * [1, 0.28, 1], 2.4, seed + 13)
        col = np.where((run > 0.53)[..., None], B.R["patina"][k], col)
    if base not in ("ember", "mask"):
        frost = noise(p, 1.6, seed + 61) > (0.5 if face == "up" else 0.86)
        col = np.where(frost[..., None], B.R["snow"][np.clip(k, 1, 4)] * 0.96, col)
    if ":rag" in mat:
        cut = 0.55 + 0.45 * h3(np.floor(np.stack([p[..., 0] + p[..., 2], 0 * n, 0 * n], -1)), seed + 71)
        a = np.where(v > cut, 0, a) if side else a * (face == "up")
    return np.concatenate([col, a[..., None]], -1)


def aim(at, to, roll=0):
    """A bone at `at` whose -y points to `to`."""
    y = -(np.array(to, float) - at)
    y /= np.linalg.norm(y)
    x = np.cross(y, (np.sin(roll), 0, np.cos(roll)))
    x /= np.linalg.norm(x)
    m = np.eye(4)
    m[:3, :3] = np.stack([x, y, np.cross(x, y)], 1)
    m[:3, 3] = at
    return m


def joint(p, target, a, b, bend):
    """Where the elbow and the hand are, for two bones of length a and b from p; the elbow goes towards bend."""
    d = np.array(target, float) - p
    far = min(np.linalg.norm(d), (a + b) * 0.995)
    d /= np.linalg.norm(d)
    side = np.array(bend, float) - d * np.dot(bend, d)
    side /= np.linalg.norm(side)
    c = (a * a + far * far - b * b) / (2 * a * far)
    return p + d * a * c + side * a * np.sqrt(max(0, 1 - c * c)), p + d * far


class Keeper:
    def __init__(self): self.at, self.out, self.n = {"root": np.eye(4)}, [], 0

    def bone(self, name, parent, origin, rot=(0, 0, 0), level=False):
        """Bones hold cubes in units measured from their own joint. level: the rotation is that of the world, for what hangs."""
        p = self.at[parent]
        m = p @ np.block([[np.eye(3), np.array(origin, float)[:, None]], [np.zeros((1, 3)), 1]])
        r = turn(rot, (0, 0, 0))[:3, :3]
        m[:3, :3] = r if level else m[:3, :3] @ r
        self.at[name] = m

    def cube(self, bone, mat, a, b, rot=None, origin=None):
        self.n += 1
        a, b = np.minimum(a, b).astype(float) - 0.004 * (self.n % 11), np.maximum(a, b).astype(float) + 0.004 * (self.n % 11)
        m = self.at[bone]
        if rot is not None: m = m @ turn(rot, (a + b) / 2 if origin is None else origin)
        for face, c in CORNERS.items():
            c = [np.where(np.array(k) == 1, b, a) for k in c]
            w, h = (max(1, round(np.linalg.norm(c[i] - c[0]) * 2)) for i in (1, 2))
            u, v = np.meshgrid((np.arange(w) + .5) / w, (np.arange(h) + .5) / h)
            pos = c[0] + (c[1] - c[0]) * u[..., None] + (c[2] - c[0]) * v[..., None]
            seed = 4 if mat.split(":")[0] in ("bronze", "robe", "tile") else 4 + self.n % 7
            self.out.append(([(m @ np.append(q, 1))[:3] for q in c], paint(mat, pos, np.stack([u, v], -1), face, seed), 15 if mat.split(":")[0] in LIT else 0, f"{bone}_{self.n}"))

    def spike(self, bone, at, length, w, rot=(0, 0, 0), mat="ice", steps=3):
        x, y, z = at
        s = np.sign(length)
        for i in range(steps):
            k = w * (1 - i / steps) ** 0.8 / 2
            self.cube(bone, "glow" if i == steps - 1 else mat, (x - k, y + length * i / steps - 0.1 * s, z - k * 0.8), (x + k, y + length * (i + 1) / steps, z + k * 0.8), rot, at)

    def limb(self, S, shoulder, target, a, b, bend):
        p = (self.at["chest"] @ np.append(shoulder, 1))[:3]
        elbow, hand = joint(p, target, a, b, bend)
        self.at["arm_" + S], self.at["fore_" + S] = aim(p, elbow), aim(elbow, hand)
        self.at["hand_" + S] = self.at["fore_" + S].copy()
        self.at["hand_" + S][:3, 3] = hand


POSE = {  # right and left hand, the log's turn, lean of body, chest and head
    "idle": dict(r=(17, 25, -13), l=(-17, 29, -15), log=(4, 0, -4), slide=2, body=(-10, 0, 0), chest=(-24, 4, 2), head=(16, -10, 6)),
    "ring": dict(r=(25, 47, 0), l=(-15, 36, -13), log=(90, -46, 0), slide=-6, body=(-4, -14, 0), chest=(-12, -16, -3), head=(-6, 14, 8), sway=(-3, 0, -9)),
    "slam": dict(r=(10, 20, -24), l=(-21, 33, -2), log=(-82, -12, 0), slide=-13, body=(-24, 10, 0), chest=(-28, 8, 0), head=(34, -10, 0), step=8),
    "rage": dict(r=(23, 25, -9), l=(-23, 24, -14), log=(38, -30, -6), slide=-6, body=(-16, 0, 0), chest=(-28, 0, -3), head=(38, 0, -9), step=5),
}


def bell(k, g, broken):
    """A Korean temple bell, mouth down: shoulder band, four panels of nine knobs, striking seat, lip."""
    n = 16
    profile = [(0, 2, 6.2), (2, 5.2, 7.9), (5.2, 9, 8.8), (9, 13, 9.4), (13, 17, 9.8), (17, 20, 10), (20, 22.6, 10.5)]
    for i in range(n):
        gone = broken and i in (8, 9, 10)  # the front left breaks out
        turned = (0, i * 360 / n, 0)
        for j, (y0, y1, r) in enumerate(profile):
            if gone and j >= (3, 1, 4)[i - 8]: continue
            w = r * np.tan(np.pi / n) + 0.12
            mat = "bronze"
            k.cube(g, mat, (-w, -y1, r - 1.5), (w, -y0, r), turned, (0, 0, 0))
            if j in (1, 6): k.cube(g, "trim" if j == 1 else "bronze", (-w, -y0 - (1.3 if j == 1 else 2.6), r), (w, -y0 - (0.2 if j == 1 else 1.9), r + 0.45), turned, (0, 0, 0))
            if j in (2, 3) and i % 4 != 0:
                for q in (0.9, 2.6): k.cube(g, "bronze", (-0.55, -y0 - q - 0.9, r), (0.55, -y0 - q, r + 1.0), turned, (0, 0, 0))
            if j == 4 and i % 4 == 0: k.cube(g, "glow" if broken else "trim", (-1.5, -y0 - 3.4, r), (1.5, -y0 - 0.4, r + 0.35), turned, (0, 0, 0))
        if i % 2 == 0 and not gone: k.spike(g, (np.sin(i * 2 * np.pi / n) * 9.7, -22.4, np.cos(i * 2 * np.pi / n) * 9.7), -(2.5 + 4 * h3(np.array([i, 3., 1.]), 2)), 1.3)
    for a in (0, 22.5, 45, 67.5): k.cube(g, "bronze", (-5.6, -0.6, -5.6), (5.6, 0.9, 5.6), (0, a, 0), (0, 0, 0))
    for q, rot in ((-2.2, 24), (2.2, -24)): k.cube(g, "bronze", (q - 0.9, 0.6, -1), (q + 0.9, 5, 1), (0, 0, rot))
    k.cube(g, "bronze", (-2.4, 4, -1.2), (2.4, 5.6, 1.2))
    for a in (0, 45): k.cube(g, "glow" if broken else "deep", (-5, -20 if broken else -21.4, -5), (5, -3 if broken else -20.8, 5), (0, a, 0), (0, 0, 0))
    if broken:
        for x, y, l, z in ((-8, -5, 4, 30), (-9, -12, 5, 55), (-3, -4, 4, 8), (-10, -18, 4, 75)): k.spike(g, (x, y, -5), l, 1.8, (-38, 0, z))
        for x, y in ((-8.9, -9), (2.4, -10), (3.2, -13), (2.2, -16), (3.6, -7)): k.cube(g, "glow", (x - 0.35, y - 2, -9.7), (x + 0.35, y + 1.4, -9.3), (0, 0, x * 11))


def belfry(k, broken, sway):
    c = k.cube
    k.bone("tower", "chest", (0, 9, 5), (20, 0, 5 if not broken else -4))
    for s in (1, -1):
        for z in (0, 17):
            top = 25 if not (broken and s < 0 and z == 0) else 11
            c("tower", "log", (s * 12.6 - 1.2, -9, z - 1.2), (s * 12.6 + 1.2, top, z + 1.2), (0, 0, s * 2))
            c("tower", "steel", (s * 12.6 - 1.6, 2, z - 1.6), (s * 12.6 + 1.6, 3.4, z + 1.6), (0, 0, s * 2))
        c("tower", "log", (s * 12.6 - 1, -6, 0), (s * 12.6 + 1, -4, 17)), c("tower", "log", (s * 12.4 - 0.9, 21, -3), (s * 12.4 + 0.9, 23.2, 20))
        c("tower", "wrap", (s * 7 - 1.1, -9, -9.4), (s * 7 + 1.1, 2.6, -8.4), (0, 0, s * 5)), c("tower", "wrap", (s * 7 - 1.1, 1.8, -9), (s * 7 + 1.1, 3, 1))
    c("tower", "log", (-16, 1.2, -1.6), (16, 3.8, 1.2), (0, 0, 1))
    c("tower", "log", (-15.5, 23, 7), (15.5, 25.6, 10))
    if not broken: c("tower", "log", (-16, 21.5, -1.4), (16, 23.8, 1.2))
    k.bone("bell", "tower", (0, 17.6, 8.5), sway)
    bell(k, "bell", broken)
    for s in (1, -1):  # the roof: tiles in rows, snow on them, eaves that turn up
        k.bone("roof" + str(s), "tower", (0, 33.4, 8.5), (30 * s, 0, 0))
        r = "roof" + str(s)
        z0, z1 = (0, 17) if s > 0 else (-17, 0)
        lost = lambda x: broken and s < 0 and x < 1
        for x in range(-18, 18, 3):
            if lost(x):
                if x > -8: c(r, "log", (x + 0.6, -0.9, z0 + 6 + x % 5), (x + 1.8, 0, z1))
                continue
            out = 0 if abs(x + 1.5) < 13 else 0.9
            c(r, "tile", (x, -1 + out, z0), (x + 3, 0.2 + out, z1))
            c(r, "tile", (x + 0.9, 0.2 + out, z0 - (s < 0) * 0.6), (x + 2.1, 1 + out, z1 + (s > 0) * 0.6))
            depth = 2.5 + 9 * h3(np.array([x, s, 2.]), 6)
            if x % 2: c(r, "snow", (x - 0.4, 0.4 + out, min(0, s * depth)), (x + 3.4, 1.7 + out, max(0, s * depth)))
            else: c(r, "snow", (x, 0.3 + out, min(s * 3, s * (depth - 1))), (x + 3, 1.4 + out, max(s * 3, s * (depth - 1))))
            e = z1 if s > 0 else z0
            if h3(np.array([x, s, 7.]), 3) > 0.35: k.spike(r, (x + 1.5, -0.8, e - s * 0.8), -(2 + 5 * h3(np.array([x, s, 9.]), 4)), 1.1, (-30 * s, 0, 0))
        for x in (-18.2, 18.2):
            if lost(x): continue
            c(r, "tile", (x - 1, 0.6, z1 - 5 if s > 0 else z0 - 2.6), (x + 1, 2.2, z1 + 2.6 if s > 0 else z0 + 5), (-16 * s, 0, 0))
            tip = (k.at[r] @ (x, 0, s * 17.5, 1))[:3]  # a wind chime on each corner
            k.at["chime"] = np.eye(4)
            k.at["chime"][:3, 3] = tip
            c("chime", "steel", (-0.2, -3, -0.2), (0.2, 0.6, 0.2)), c("chime", "bronze", (-1.1, -5.2, -1.1), (1.1, -3, 1.1)), c("chime", "bronze", (-0.7, -3.2, -0.7), (0.7, -2.4, 0.7)), c("chime", "ice", (-0.6, -8, -0.15), (0.6, -6, 0.15))
    k.bone("ridge", "tower", (0, 33.4, 8.5))
    c("ridge", "tile", (-19 if not broken else -3, -0.6, -1.5), (19, 2, 1.5)), c("ridge", "snow", (-15 if not broken else 0, 1.8, -1.8), (16, 3, 1.6))
    for x in (-19, 19) if not broken else (19,): c("ridge", "tile", (x - 1.2, -0.4, -1.2), (x + 1.2, 4.4, 1.2), (0, 0, -np.sign(x) * 18))


WARM, COLD = (255, 150, 60), (90, 170, 235)  # light on the snow
MAN = 14.4  # a player in these units: 1.8 blocks, 8 units to a block as Frozen is drawn


def keeper(name, broken=False):
    q = POSE[name]
    step = q.get("step", 2)
    k, soul = Keeper(), "glow" if broken else "ember"
    c = k.cube
    k.bone("body", "root", (0, 17 - step * 0.15, 0), q["body"])
    k.bone("chest", "body", (0, 8, 0), q["chest"])
    k.bone("head", "chest", (0, 13, -5.5), q["head"])
    for s, z in ((1, step * 0.7), (-1, -step)):  # wrapped feet under the hem
        k.at["foot"] = np.eye(4)
        k.at["foot"][:3, 3] = (s * 4.6, 0, z)
        c("foot", "wrap", (-2.2, 0.6, -2), (2.2, 10, 2.2), (0, 0, s * 3)), c("foot", "wrap", (-2.5, 0, -5), (2.5, 2.6, 2.4)), c("foot", "ice", (-2, 2.2, -4.4), (1.2, 3, -1))
    # robe: overlapping panels that fall from the belt, frozen stiff at the hem
    for ring, (r, y0, y1, flare) in enumerate(((6.8, -14.6, 2, 13), (7.6, -11.5, 2.6, 9))):
        for i in range(12):
            a = (i + ring * 0.5) * 30
            if ring and i in (6, 5): continue
            k.at["skirt"] = k.at["root"] @ turn((0, 0, 0), (0, 0, 0))
            k.at["skirt"][:3, 3] = (0, 17 - step * 0.15, step * -0.15)
            c("skirt", "robe:rag", (-2.4, y0 - (i * 7 % 5) * 0.5 * ring, r * 0.82 - 0.5), (2.4, y1, r * 0.82 + 0.5), (-flare * (1 + 0.25 * ((i * 5) % 3)), a, 0), (0, y1, 0))
    c("body", "robe", (-6.4, -1, -4.4), (6.4, 9, 4.8))
    c("body", "wrap", (-6.9, 0.4, -4.9), (6.9, 3, 5.3)), c("body", "log", (-1.6, -0.2, -5.6), (1.6, 3.6, -4.8))
    k.at["sash"] = np.eye(4)
    k.at["sash"][:3, 3] = (k.at["body"] @ (0, 1.6, -5.4, 1))[:3]
    c("sash", "wrap:rag", (-2, -14, -0.8), (0.4, 0, -0.2), (4, 0, -3), (0, 0, 0)), c("sash", "wrap:rag", (0.2, -10.5, -1), (2.2, 0, -0.5), (5, 0, 5), (0, 0, 0))
    for x, l in ((-5.4, 3), (-3.4, 5), (3.8, 4), (5.6, 2.4)):  # one small bell for each of the lost
        c("sash", "steel", (x - 0.15, -l, -0.2), (x + 0.15, 0, 0.2)), c("sash", "bronze", (x - 0.95, -l - 2, -0.95), (x + 0.95, -l, 0.95)), c("sash", "glow" if broken else "deep", (x - 0.35, -l - 2.5, -0.35), (x + 0.35, -l - 1.9, 0.35))
    # chest: a hunched back under furs, crossed straps, large wooden prayer beads
    c("chest", "robe", (-8, -1, -4.8), (8, 8, 5)), c("chest", "robe", (-9.6, 5, -4.4), (9.6, 13, 6)), c("chest", "robe", (-1.3, -1, -5.5), (1.3, 11, -4.7), (0, 0, 22))
    for s in (1, -1):
        c("chest", "fur", (s * 5, 9.6, -5.4), (s * 11.6, 14.4, 6), (0, 0, -s * 14)), c("chest", "fur", (s * 8.4, 6.8, -4.6), (s * 13, 11.4, 5), (0, 0, -s * 30))
        k.spike("chest", (s * 10.6, 12.6, 1), 5.5 if s > 0 else 8, 2.4, (12, 0, -s * 34)), k.spike("chest", (s * 8.4, 13.6, -1), 4, 1.8, (-14, 0, -s * 16))
    c("chest", "fur", (-6, 11.6, 0), (6, 15.4, 7))
    for i in range(11):
        a = (i - 5) * 0.27
        x, y = np.sin(a) * 6.6, 11.6 - np.cos(a) * 9.4 + abs(i - 5) * 0.45
        c("chest", "ice" if i in (3, 8) else "log", (x - 1.05, y - 1.05, -7.3), (x + 1.05, y + 1.05, -5.2), (0, 0, i * 17))
    # head: hood, blindfold, ice grown out of the ears, a beard of icicles
    h = "head"
    c(h, "socket", (-3.4, -1, -4.6), (3.4, 7, 3)), c(h, "bone", (-3.3, 5, -5), (3.3, 7.4, -3.4)), c(h, "bone", (-0.7, 0.9, -5.9), (0.7, 3.6, -4.4)), c(h, "wrap", (-3, 0.9, -5.1), (-1, 3, -4)), c(h, "wrap", (1, 0.9, -5.1), (3, 3, -4))
    c(h, "wrap", (-3.9, 3, -5.5), (3.9, 5.6, 3.4), (0, 0, 3)), c(h, "wrap", (-3.8, 4.8, -5.3), (3.8, 5.8, 3), (0, 0, -6))
    if broken: c(h, "glow", (-2.6, 3.7, -5.75), (-1, 4.6, -5.4)), c(h, "glow", (1, 3.8, -5.75), (2.6, 4.7, -5.4)), c(h, "glow", (-1.9, 0.2, -5.75), (-1.5, 3.7, -5.3)), c(h, "glow", (1.7, 1, -5.75), (2.1, 3.8, -5.3))
    jaw = -1.4 if broken else 0
    c(h, "bone", (-2.7, -2.6 + jaw, -5), (2.7, -0.9 + jaw, -1.5))
    for i, x in enumerate((-2.2, -0.75, 0.75, 2.2)):
        c(h, "bone", (x - 0.4, -0.2, -5), (x + 0.4, 0.7, -4.2)), c(h, "bone", (x - 0.4, -1 + jaw, -5), (x + 0.4, -0.3 + jaw, -4.2))
        k.at["beard"] = np.eye(4)
        k.at["beard"][:3, 3] = (k.at[h] @ (x, -2.2 + jaw, -4.2, 1))[:3]
        k.spike("beard", (0, 0, 0), -(5.5, 8.5, 7.5, 4.6)[i], 1.7, (4, 0, (x * 3)))
    c(h, "robe", (-4.8, 6.6, -5.6), (4.8, 9.6, 5)), c(h, "robe", (-3.9, 9, -3.6), (3.9, 11, 5.6)), c(h, "robe", (-4.6, -3, 2), (4.6, 8, 5.6)), c(h, "snow", (-3.4, 10.7, -2.6), (3, 11.5, 4))
    for s in (1, -1):
        c(h, "robe", (s * 3.7, -3.4, -5), (s * 5.3, 7.6, 4), (0, 0, s * 4)), c(h, "robe:rag", (s * 3.8, -7, -4.4), (s * 5.4, -2, 3.4), (0, 0, s * 9))
        k.spike(h, (s * 4.8, 4, -1.5), 7 if s > 0 else 5, 2, (0, 0, -s * 72)), k.spike(h, (s * 4.8, 5, 0), 4.5, 1.5, (20, 0, -s * 42)), k.spike(h, (s * 4.8, 2.8, -2), 3.5, 1.3, (-20, 0, -s * 100))
    # arms
    for S, s, bend in (("r", 1, (0.9, -0.3, 0.7)), ("l", -1, (-0.9, -0.5, 0.6))):
        k.limb(S, (s * 10.4, 9.6, -0.5), q[S], 12, 12.5, bend)
        a, f, g = "arm_" + S, "fore_" + S, "hand_" + S
        c(a, "robe", (-3, -11.6, -3), (3, 1.6, 3)), c(a, "robe:rag", (-3.6, -15, -3.5), (3.6, -7, 3.5))
        c(f, "wrap", (-2, -10.8, -2), (2, 0.5, 2)), c(f, "steel", (-2.5, -9.6, -2.5), (2.5, -7.6, 2.5)), c(f, "steel", (-2.4, -4, -2.4), (2.4, -2.8, 2.4)), k.spike(f, (0, -5, 1.6), 5, 2, (70, 0, 0))
        c(g, "bone", (-1.9, -1.4, -2), (1.9, 2, 2))
    # the striker, a log bound with iron whose head is one lump of ice
    k.bone("log", "hand_r", (0, 0, 0), q["log"], True)
    o = q["slide"]
    for a in (0, 45): c("log", "log", (-2.1, o - 25, -2.1), (2.1, o + 19, 2.1), (0, a, 0), (0, 0, 0))
    for y in (-22, -13, 9, 16):
        for a in (0, 45): c("log", "steel", (-2.5, o + y, -2.5), (2.5, o + y + 1.8, 2.5), (0, a, 0), (0, 0, 0))
    for a in (0, 45): c("log", "ice", (-3, o + 18.6, -3), (3, o + 24, 3), (0, a, 0), (0, 0, 0))
    for i in range(7): k.spike("log", (np.cos(i * 0.9) * 2.4, o + 21, np.sin(i * 0.9) * 2.4), 6 + i % 3 * 1.6, 2.2, (np.sin(i * 0.9) * 34, 0, -np.cos(i * 0.9) * 34))
    for i in range(4):
        k.at["finger"] = k.at["log"]
        c("finger", "bone", (-2.7, -2 + i * 1.15, -2.7), (2.7, -1.1 + i * 1.15, 2.7), (0, 20 + i * 3, 0), (0, 0, 0))
    # the lantern that called people home
    k.bone("lamp", "hand_l", (0, 0, 0), (4, 20, -5 if not broken else 12), True)
    for y in range(-6, 0): c("lamp", "steel", (-0.55, y, -0.2) if y % 2 else (-0.2, y, -0.55), (0.55, y + 0.9, 0.2) if y % 2 else (0.2, y + 0.9, 0.55))
    c("lamp", "tile", (-1.6, -7.4, -1.6), (1.6, -6, 1.6)), c("lamp", "tile", (-3.7, -8.8, -3.7), (3.7, -7.4, 3.7)), c("lamp", "snow", (-3, -7.6, -3), (2, -7, 3)), c("lamp", "tile", (-3.2, -17, -3.2), (3.2, -15.8, 3.2))
    for x in (-2.7, 2.7):
        for z in (-2.7, 2.7): c("lamp", "log", (x - 0.45, -16, z - 0.45), (x + 0.45, -8.6, z + 0.45))
    c("lamp", soul, (-2.2, -15.8, -2.2), (2.2, -8.8, 2.2))
    for x in (-1.6, 1.8): k.spike("lamp", (x, -17, 0), -3.4, 1)
    belfry(k, broken, q.get("sway", (0, 0, 0)))
    lamp = (k.at["lamp"] @ (0, -12, 0, 1))[:3]
    if name == "ring": k.out += [wave(30), wave(46, 0.5, 0.75), wave(64, 0.4, 0.5)]
    return k.out, lamp, COLD if broken else WARM


def snow(lamp, tint, reach=30):
    """Ground with the lantern's light on it."""
    n, q = 200, 150
    v, u = np.mgrid[0:n, 0:n]
    x, z = (u + .5) / n * 2 * q - q, (v + .5) / n * 2 * q - q
    c = np.array([150, 170, 194]) + (np.random.default_rng(1).random((n // 2, n // 2)).repeat(2, 0).repeat(2, 1)[..., None] - 0.5) * 16
    c = c * np.clip(0.8 - np.hypot(x, z)[..., None] / q * 0.7, 0.16, 1)
    c = c + np.array(tint) * np.clip(1 - np.hypot(x - lamp[0], z - lamp[2]) / reach, 0, 1)[..., None] ** 1.5 * 0.55
    return ([np.array(p, float) for p in ((-q, 0, -q), (q, 0, -q), (-q, 0, q))], np.concatenate([c.clip(0, 255), np.full((n, n, 1), 255.0)], -1), 0, "ground")


def wave(r, y=0.6, power=1.0, n=240):
    """One toll of the bell as a ring of light on the ground."""
    v, u = np.mgrid[0:n, 0:n]
    x, z = (u + .5) / n * 2 - 1, (v + .5) / n * 2 - 1
    d, a = np.hypot(x, z), np.arctan2(z, x)
    line = np.clip(1 - np.abs(d - 0.95) / 0.014, 0, 1) + np.clip(1 - np.abs(d - 0.87) / 0.008, 0, 1) * 0.8
    rune = (np.abs(d - 0.91) < 0.022) & (h3(np.stack([np.floor(a * 40), np.floor(d * 90), 0 * a], -1), 5) > 0.55)
    trail = np.clip((d - 0.45) / 0.5, 0, 1) ** 3 * (d < 0.95) * 0.3
    alpha = np.clip(line + rune * 0.8 + trail, 0, 0.97) * power * 255
    pic = np.concatenate([np.broadcast_to(B.R["glow"][1], (n, n, 3)), alpha[..., None]], -1)
    return ([np.array(p, float) for p in ((-r, y, -r), (r, y, -r), (-r, y, r))], pic, 15, "wave")


def lineup(job):
    """A boss at `by` of its drawing between a player and Frozen, all in blocks of the game."""
    import json
    import motion as M
    from shot import faces
    make, by, *view = job
    out, lamp, tint = make("idle", False)
    move = lambda items, k, x: [([np.array(q) * k + (x, 0, 0) for q in pts], pic, l, n) for pts, pic, l, n in items]
    d = json.loads((B.HERE / "frozen_boss.bbmodel").read_text(encoding="utf-8"))
    king = move(faces(d, M.read(d, "idle", 0)), 0.5, -58)
    k = Keeper()
    k.at["man"] = np.eye(4)
    k.at["man"][:3, 3] = (46, 0, 0)
    u = MAN / 32
    for a, b in (((-4, 24, -4), (4, 32, 4)), ((-4, 12, -2), (4, 24, 2)), ((-8, 12, -2), (-4, 24, 2)), ((4, 12, -2), (8, 24, 2)), ((-4, 0, -2), (0, 12, 2)), ((0, 0, -2), (4, 12, 2))):
        k.cube("man", "wrap", np.array(a) * u, np.array(b) * u)
    return shoot([snow(lamp, tint)] + move(out, by, 0) + king + k.out, 0, 5, *view, 1)


def picture(job):
    make, name, broken, yaw, pitch, size, zoom, look, ss = job
    out, lamp, tint = make(name, broken)
    return shoot([snow(lamp, tint)] + out, yaw, pitch, size, zoom, look, ss)


PANELS = [  # place on the sheet, caption, picture
    ((0, 0), "", (picture, (keeper, "idle", False, -26, 6, (1100, 1640), 17.5, (0, 37, 0), 2))),
    ((1110, 0), "종 울리기: 당목으로 등 뒤의 종을 친다", (picture, (keeper, "ring", False, 62, 9, (740, 815), 9.6, (0, 35, 0), 2))),
    ((1860, 0), "2페이즈: 종이 깨지고 등불이 식는다", (picture, (keeper, "rage", True, -24, 6, (740, 815), 10, (0, 35, 0), 2))),
    ((1110, 825), "크기 비교: 유저, 종지기, 프로즌", (lineup, (keeper, 0.8, (940, 815), 7.2, (-8, 32, 0)))),
    ((2060, 825), "얼굴: 가린 눈, 얼어붙은 귀", (picture, (keeper, "idle", False, -8, 2, (540, 815), 27, (0, 38, -14), 1))),
]


def weather(im, seed):
    """Mist near the ground and falling snow."""
    w, h = im.size
    rng = np.random.default_rng(seed)
    a = np.asarray(im, float)
    y = np.linspace(0, 1, h)[:, None]
    small = Image.fromarray((rng.random((7, 9)) * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC)
    mist = np.clip(1 - np.abs(y - 0.74) / 0.3, 0, 1) * (np.asarray(small, float) / 255) * 0.3
    im = Image.fromarray((a * (1 - mist[..., None]) + np.array([150, 168, 190]) * mist[..., None]).astype(np.uint8))
    flakes = Image.new("RGBA", (w, h))
    d = ImageDraw.Draw(flakes)
    for _ in range(w * h // 9000):
        x, y, r = rng.random() * w, rng.random() * h, rng.choice((1, 1, 2, 3))
        d.rectangle((x, y, x + r, y + r), fill=(225, 238, 250, int(rng.integers(60, 190))))
    im.paste(flakes, (0, 0), flakes)
    return im


def run(panel): return panel[2][0](panel[2][1])


def sheet(panels, title, name):
    with ProcessPoolExecutor(5) as pool: shots = list(pool.map(run, panels))
    im = Image.new("RGB", (2600, 1640), (10, 12, 18))
    font = lambda size, name="malgunbd.ttf": ImageFont.truetype(name, size)
    for i, (shot, (at, text, _)) in enumerate(zip(shots, panels)):
        im.paste(weather(shot, i), at)
        if text:  # a dark foot, so that the caption reads on snow too
            y = np.clip((np.arange(shot.height) - shot.height + 130) / 90, 0, 1) * 200
            im.paste((10, 12, 18), at, Image.fromarray(np.repeat(y[:, None], shot.width, 1).astype(np.uint8)))
        d = ImageDraw.Draw(im)
        d.text((at[0] + 26, at[1] + shot.height - 54), text, (222, 233, 244), font(27, "malgun.ttf"))
    d.text((44, 1510), title, (238, 244, 250), font(74))
    im.save(HERE / name)


def check(make, poses, yaws={}):
    """Poses, each from three sides, in _check.png."""
    jobs = [(make, p, p == "rage", y, 7, (620, 760), 7.6, (0, 34, 0), 1) for p in poses for y in yaws.get(p, (-28, 40, 205))]
    with ProcessPoolExecutor(6) as pool: shots = list(pool.map(picture, jobs))
    im = Image.new("RGB", (620 * 3, 760 * (len(shots) // 3)))
    for i, s in enumerate(shots): im.paste(s, (i % 3 * 620, i // 3 * 760))
    im.save(HERE / "_check.png")


if __name__ == "__main__":
    if not sys.argv[1:]: sys.exit(sheet(PANELS, "안개 종지기", "concept.png"))
    check(keeper, sys.argv[1:], {"ring": (20, 60, 110)})
