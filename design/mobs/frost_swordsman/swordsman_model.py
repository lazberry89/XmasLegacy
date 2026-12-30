"""The frost swordsman (서리 검객), the boss before Frozen, as a model for BetterModel. Look: ../bellkeeper/swordsman.py.
Drawn in the units of that picture (8 to a block of Frozen) and written SCALE times as big, about 5 blocks tall. Front is north (-Z), +X its right side.
At rest it stands straight with cloth and scarf hanging down; every stance comes from swordsman_motion.py.
Sword and scarf hang on `root`, not on the body: they stay behind when the body is gone.
Usage: python swordsman_model.py   (writes frost_swordsman.bbmodel, the flying blades swordsman_wave(_frost).bbmodel and swordsman_grave.bbmodel, which drags him off, without animations)"""
import sys
from pathlib import Path

import numpy as np

HERE = Path(__file__).parent
sys.path[:0] = [str(HERE.parent / "bellkeeper"), str(HERE.parent / "frozen")]
import concept as C
from concept import B, K, aim, noise, ramp
from effects import Effect, strip
from motion import euler
from shot import turn

SCALE = 1.6
B.HERE = HERE
AURA = {"red": ramp("#5e030c", "#a80a16", "#ea1f24", "#ff5236", "#ffb48c"), "blue": ramp("#0a1f7a", "#1c46d0", "#3f7bff", "#86b2ff", "#dbe8ff"),
        "gold": ramp("#6b3d05", "#b87410", "#f0ae25", "#ffd86a", "#fff6cf"), "frost": ramp("#0f6fa8", "#2ba4de", "#5fcaff", "#a4e6ff", "#effcff"),
        "white": ramp("#8fa3b5", "#b7c6d3", "#d6e0e8", "#eef4f8", "#ffffff")}
ARC = 30  # radius of the drawn trail; the animations bring it to the length of the blade
B.LIT = ("ice", "glow", "flame", "arc", "core", "spark", "sigil")


def paint(mat, p, uvn, face, seed):
    base, *more = mat.split(":")
    if base == "abyss":  # a hole without a bottom, torn at its edge
        d = np.hypot(uvn[..., 0] * 2 - 1, uvn[..., 1] * 2 - 1) + (noise(p, 7, seed) - 0.5) * 0.22
        return np.concatenate([np.where((d > 0.8)[..., None], B.R["deep"][0], (4, 7, 15)), ((d < 0.9) * 255.0 * (face == "up"))[..., None]], -1)
    if base not in ("flame", "arc", "core", "spark"): return C.paint(mat, p / SCALE, uvn, "north" if ":bare" in mat and face == "up" else face, seed)  # bare: no snow on top
    col, u, v = AURA[more[0]], uvn[..., 0] * 2 - 1, uvn[..., 1]
    if base == "flame":  # tongues that thin out upwards
        k = (1 - np.abs(u) ** 1.6) * 1.1 + (noise(p * [1, 0.42, 1], 4.5, seed) - 0.5) * 1.7 - (1 - v) * 1.05 + 0.1
        if ":body" in mat: k = np.clip(k - 0.12, 0, 0.8) * np.clip((1 - v) * 7, 0.15, 1)
        t, a = np.clip(np.round(k * 3.4 + 0.6), 0, 4).astype(int), np.clip(np.round(k * 5) / 5, 0, 1) * 165 * (face not in ("up", "down"))
        if min(u.shape) < 3: a = a * 0
        return np.concatenate([col[t], a[..., None]], -1)
    if base == "arc":  # the way of a blade: its head looks north, its tail thins out towards east
        z = (v * 2 - 1) * (1 if face == "up" else -1)
        d, a = np.hypot(u, z), np.degrees(np.arctan2(u, -z))
        t = np.clip(1 - a / 125, 0, 1)
        inner = 0.97 - 0.46 * np.sin(np.pi * t ** 1.5) ** 0.8
        edge = np.clip((d - inner) / np.maximum(0.97 - inner, 0.01), 0, 1)
        alpha = (a > 0) & (a < 125) & (d < 0.97) & (d > inner)
        shade = np.clip(np.round(edge * 3.4 + t * 1.2), 0, 4).astype(int)
        return np.concatenate([col[shade], (alpha * np.round((0.2 + 0.8 * edge ** 1.4) * (0.35 + 0.65 * t) * 6) / 6 * 235 * (face in ("up", "down")))[..., None]], -1)
    t = np.clip(np.round((2.2 if base == "core" else 3) + (noise(p, 2, seed) - 0.5) * 2.4), 0, 4).astype(int)
    return np.concatenate([col[t], np.full(t.shape + (1,), 105.0 if base == "core" else 235.0)], -1)


B.paint = paint

SIDE = {"r": 1, "l": -1}
COATS = {"coat_b": 0, "coat_br": 42, "coat_bl": -42, "coat_r": 88, "coat_l": -88}  # degrees from straight behind
CHAINS = {  # cloth: (bone it hangs on, where, how many pieces, length of one, width, material)
    "scarf_a": ("scarf", (-2.2, 43.4, 3.6), 6, 7.6, 4.6, "ribbon"), "scarf_b": ("scarf", (1.4, 42.8, 3.6), 5, 7, 3.8, "ribbon"),
    "hair": ("head", (0, 51.4, 3), 4, 6, 3.4, "hair")} | {
    c: ("body", (np.sin(np.radians(a)) * 5, 30.4, np.cos(np.radians(a)) * 3.5), 2, 11.5 if abs(a) < 80 else 9.5, 5.4, "robe") for c, a in COATS.items()}


class Swordsman(K.Boss):
    scale = SCALE

    def group(self, name, origin, parent=None, rot=None):
        super().group(name, tuple(float(v) for v in origin), parent, rot)
        self.home[name] = np.array(origin, float)

    def __init__(self, name):
        self.home = {}
        super().__init__(name)

    def put(self, bone, mat, a, b, rot=None, origin=None, frame=None):
        """A cube in units measured from the joint of its bone; frame: a matrix it is drawn in."""
        a, b = np.minimum(a, b).astype(float), np.maximum(a, b).astype(float)
        if frame is not None:
            m = frame @ (turn(rot, (a + b) / 2 if origin is None else origin) if rot is not None else np.eye(4))
            mid, half = (m @ np.append((a + b) / 2, 1))[:3], (b - a) / 2
            a, b, rot, origin = mid - half, mid + half, euler(m[:3, :3]), None
        o = self.home[bone]
        self.cube(bone, mat, tuple((a + o).tolist()), tuple((b + o).tolist()), tuple(float(v) for v in rot) if rot is not None else None, tuple((np.array(origin, float) + o).tolist()) if origin is not None else None)

    def spike(self, bone, at, length, w, rot=(0, 0, 0), steps=3):
        x, y, z = at
        s = np.sign(length)
        for i in range(steps):
            k = w * (1 - i / steps) ** 0.8 / 2
            self.put(bone, "glow" if i == steps - 1 else "ice", (x - k, y + length * i / steps - 0.1 * s, z - k * 0.8), (x + k, y + length * (i + 1) / steps, z + k * 0.8), rot, at)


def curve(y, length=46): return 2.6 * (max(y - 4, 0) / (length - 4)) ** 2  # the blade bends towards its back


def rig(m):
    g = m.group
    g("root", (0, 0, 0)), g("body", (0, 29, 0), "root"), g("chest", (0, 31, 0), "body"), g("neck", (0, 43.6, -0.3), "chest"), g("head", (0, 44, -0.6), "neck")
    for S, s in SIDE.items():
        g("pauldron_" + S, (s * 6.8, 42.6, 0), "chest"), g("arm_" + S, (s * 6.8, 41.6, 0), "chest"), g("forearm_" + S, (s * 6.8, 31.6, 0), "arm_" + S), g("hand_" + S, (s * 6.8, 21.2, 0), "forearm_" + S)
        g("leg_" + S, (s * 2.8, 29, 0), "root"), g("shin_" + S, (s * 2.8, 15.2, 0), "leg_" + S), g("foot_" + S, (s * 2.8, 2, 0), "shin_" + S)
    g("sword", (6.8, 21.2, 0), "root", [-90, 0, 0])  # drawn along +y, its edge looks to -z
    g("sheath", (-6, 30.6, -4), "body", euler(aim(np.zeros(3), (-0.2, -0.42, 1.0))[:3, :3]).tolist())  # drawn along -y from its mouth
    g("scarf", (0, 43.4, 0), "root")
    for c, (on, at, n, l, *_) in CHAINS.items():
        for i in range(n): g(f"{c}{i + 1}", np.array(at) - (0, l * i, 0), on if i == 0 else f"{c}{i}")
    for c in AURA:
        if c != "white": g("flame_" + c, (6.8, 21.2, 0), "sword"), g("aura_" + c, (0, 0, 0), "root")
        g("arc_" + c, (0, 0, 0), "root")
        if c in ("red", "frost"): g("gather_" + c, (0, 0, 0), "root")
    g("breath", (0, 47, -4.6), "head"), g("splay_r", (6.8, 20.4, 0), "hand_r")


def legs(m):
    for S, s in SIDE.items():
        t, h, f = "leg_" + S, "shin_" + S, "foot_" + S
        c = m.put
        c(t, "robe", (-2.7, -14.4, -2.8), (2.7, 1.5, 2.8)), c(t, "steel", (s * 1.4, -10.4, -3.1), (s * 3.3, 0, 2.6)), c(t, "trim", (s * 1.3, -11, -3.2), (s * 3.4, -9.8, 2.7))
        c(h, "robe", (-2.5, -6.6, -2.4), (2.5, 0.6, 2.7)), c(h, "robe", (-1.7, -13, -1.7), (1.7, 0, 1.9))
        for i in range(3): c(h, "wrap", (-1.85, -11.9 + i * 2.1, -1.85), (1.85, -11 + i * 2.1, 2.05), (0, 0, s * (5 - i * 4)))
        c(h, "steel", (-1.9, -6.6, -2.7), (1.9, -0.6, -1.5)), c(h, "steel", (-1.5, -12.2, -2.5), (1.5, -6.2, -1.5)), c(h, "trim", (-0.4, -11.6, -3), (0.4, -1.6, -2.3)), c(h, "trim", (-2, -6.9, -2.9), (2, -6.2, -1.4))
        c(h, "steel", (-2.1, -1.6, -3.3), (2.1, 1.9, -1.7)), c(h, "trim", (-1.1, -0.9, -3.7), (1.1, 1.2, -2.9), (0, 0, 45))
        c(f, "socket", (-1.9, -2, -4.6), (1.9, 0.2, 2.2)), c(f, "wrap", (-2, -0.6, -2), (2, 1, 2.3)), c(f, "ice", (-1.6, -0.1, -4.2), (0.8, 0.6, -2))


def torso(m):
    c, h, b = m.put, "body", "chest"
    c(h, "robe", (-4.6, -1.6, -3), (4.6, 3, 3)), c(h, "ribbon", (-4.9, 1, -3.4), (4.9, 3.4, 3.4)), c(h, "wrap", (-5, 1.8, -3.6), (5, 2.5, 3.6)), c(h, "trim", (-1.3, 0.8, -4), (1.3, 3.6, -3.2)), c(h, "glow", (-0.6, 1.5, -4.2), (0.6, 2.8, -3.8))
    for s in (1, -1):
        for i in range(3): c(h, "steel", (s * 2, -1.8 - i * 2, -3.9 + i * 0.1), (s * 5.4, 0.8 - i * 2, -3.1 + i * 0.1), (6, 0, s * 5)), c(h, "trim", (s * 2, -1.9 - i * 2, -4 + i * 0.1), (s * 5.4, -1.4 - i * 2, -3.2 + i * 0.1), (6, 0, s * 5))
    c(b, "robe", (-4.4, -1, -2.8), (4.4, 6, 2.8)), c(b, "robe", (-6.2, 4.6, -3.2), (6.2, 12.4, 3.4)), c(b, "steel", (-4.9, 4.2, -3.8), (4.9, 10.4, -2.8)), c(b, "steel", (-3.8, 1, -3.5), (3.8, 4.6, -2.6)), c(b, "trim", (-4.5, 4, -4), (4.5, 4.7, -3))
    c(b, "velvet", (-5.2, 4, -4.2), (-3.2, 13, -3), (0, 0, -24)), c(b, "robe", (3, 4, -4.3), (5, 13, -3.1), (0, 0, 24)), c(b, "ribbon", (-0.8, -1, -4.1), (0.8, 12.4, -3.4), (0, 0, 33), (0, 6, -3.8))
    c(b, "ice", (0.6, 6.4, -4.3), (3.2, 9, -3.4), (0, 0, 40))
    for i in range(3): m.spike(b, (-0.6 + i * 1.8, 5.8 + i % 2 * 2.8, -3.6), 2.6 + i, 1, (-70, 0, i * 30 - 40), 2)
    for x, y, z, w, l, r in ((-6, 12.2, -2.4, 2.4, 4.4, (-14, 0, -30)), (-7.8, 12.3, -1.6, 2.6, 5.4, (-12, 20, -44)), (-8.4, 12, 0.6, 2.6, 5.8, (4, 0, -52)), (-7.2, 12.3, 3, 2.6, 5.6, (20, -20, -40)), (-4.6, 12.8, 3.6, 2.8, 6, (24, 0, -18)), (-1.6, 12.8, 3.9, 2.8, 5, (22, 0, 4)), (1.6, 12.8, 3.8, 2.6, 3.8, (20, 0, 14))):
        c(b, "fur:rag", (x - w / 2, y - l, z - 0.9), (x + w / 2, y, z + 0.9), r, (x, y, z)), c(b, "fur", (x - w / 2 - 0.2, y - l * 0.55, z - 1.1), (x + w / 2 + 0.2, y + 0.3, z + 1.1), r, (x, y, z))  # mantle of matted fur over one shoulder and the nape
    for i, (x, y, l) in enumerate(((2.6, 9.4, 3.4), (4, 7.6, 4.6), (3.2, 5.4, 3))): m.spike(b, (x, y, 3.2), l, 1.2, (62, 0, -12 - i * 14), 2)
    p = "pauldron_r"  # great shoulder plate in overlapping scales
    for i in range(4): c(p, "steel", (-1.8 + i * 1.3, 0 - i * 1.7, -3.8), (3.2 + i * 0.9, 1.4 - i * 1.7, 3.8), (0, 0, -20 - i * 7)), c(p, "trim", (2.6 + i * 0.9, -0.6 - i * 1.9, -3.9), (3.5 + i * 0.9, 0.8 - i * 1.9, 3.9), (0, 0, -20 - i * 7))
    for z in (-2, 0.4, 2.6): m.spike(p, (1.6, 0.8, z), 6.5 - abs(z) - (z < 0), 1.8, (z * 8, 0, -30))
    for S, s in SIDE.items():
        a, f, g = "arm_" + S, "forearm_" + S, "hand_" + S
        c(a, "robe", (-2.2, -10, -2.2), (2.2, 1, 2.2)), c(a, "robe", (-2.6, -8.6, -2.6), (2.6, -3.6, 2.6)), c(a, "ribbon", (-2.7, -8.9, -2.7), (2.7, -8.2, 2.7)), c(a, "robe:rag", (-2.4, -10.6, -2.4), (2.4, -8.4, 2.4)), c(f, "wrap", (-1.5, -10, -1.5), (1.5, 0.4, 1.5)), c(f, "steel", (-1.9, -8.6, -2), (1.9, -2.4, -0.6)), c(f, "trim", (-2, -3.2, -2.1), (2, -2.2, 1.7))
        c(g, "socket", (-1.5, -1.6, -1.6), (1.5, 1.4, 1.6)), c(g, "wrap", (-1.7, -0.7, -1.8), (1.7, 0.5, 1.8)), c(g, "socket", (-s * 2, -1, -1.4), (-s * 1.2, 0.8, -0.2))


def splay(m):
    """The fingers of the hand that has lost the blade, at size 0 like the lights: any other time it is a fist."""
    for k in range(4):
        x, l = -1.5 + k, (2.8, 3.4, 3.2, 2.5)[k]
        f = turn((8 + k * 4, 0, (k - 1.5) * 11), (x, 0, 0))
        m.put("splay_r", "socket", (x - 0.42, -l, -0.42), (x + 0.42, 0.4, 0.42), frame=f), m.put("splay_r", "flesh", (x - 0.34, -l - 2, -0.34), (x + 0.34, -l + 0.2, 0.34), frame=f @ turn((26, 0, 0), (x, -l, 0)))
    m.put("splay_r", "socket", (-1.9, -2.6, -0.5), (-1.1, 0.8, 0.4), (18, 0, -46), (-1.5, 0.4, 0))


def head(m):
    c, d = m.put, "head"
    c(d, "robe", (-1.8, -2, -1.6), (1.8, 1.4, 1.8)), c(d, "flesh", (-2.9, 0.6, -3), (2.9, 7.4, 2.8)), c(d, "ribbon", (-3.1, -0.2, -3.3), (3.1, 3.4, 3)), c(d, "ribbon", (-0.9, 1.6, -3.9), (0.9, 3.9, -3))
    c(d, "socket", (-2.8, 4.1, -3.2), (2.8, 5.6, -2.7)), c(d, "hair", (-3.3, 5.8, -3.4), (3.3, 8.6, 3.3)), c(d, "hair", (-3.4, 0.8, 0), (3.4, 7, 3.4))
    for s in (1, -1):
        c(d, "glow", (s * 0.6, 4.3, -3.5), (s * 2.3, 5.2, -3), (0, 0, s * 12)), c(d, "hair", (s * 2.6, -1.6 - (s > 0), -3.5), (s * 3.7, 7, -2), (0, 0, s * 3)), c(d, "hair", (s * 0.9, 5.4 + (s > 0) * 0.5, -3.9), (s * 2.8, 7.8, -3.2), (0, 0, s * 20))
        c(d, "ribbon", (s * 3.3, -1, -1.4), (s * 3.7, 8, -0.8))
    n, at = 16, np.eye(4)
    at[:3, 3] = m.home[d] * 0
    for ring, (r0, r1, y0, y1) in enumerate(((6.4, 10.2, 7.6, 6.2), (3.2, 6.6, 9.8, 7.5), (0, 3.4, 12.6, 9.6))):  # hat of split bamboo under snow, one bite cut out of the brim
        slope, run = np.degrees(np.arctan2(y0 - y1, r1 - r0)), np.hypot(y0 - y1, r1 - r0)
        for i in range(n):
            if ring == 0 and i == 7: continue
            cut, w = 1.6 if ring == 0 and i % 5 == 1 else 0, r1 * np.tan(np.pi / n) + 0.12
            f = turn((9, 0, -5), (0, 7, 0)) @ turn((0, i * 360 / n, 0), (0, 0, 0)) @ turn((slope, 0, 0), (0, y0 + 0.8, r0))
            c(d, "wood" if (i + ring) % 4 else "log", (-w, y0 + 0.3, r0 - 0.4 * (ring < 2)), (w, y0 + 0.9, r0 + run - cut), frame=f)
            k = (0.18 + i * 7 % 5 * 0.13, 1.04, 1.04)[ring]  # one cap of snow with a ragged edge
            c(d, "snow", (-w * (0.8 if ring == 0 else 1), y0 + 0.85, r0 - 0.3 * (ring < 2)), (w * (0.8 if ring == 0 else 1), y0 + 1.6 - 0.25 * (i % 2), r0 + run * k), frame=f)
            if ring == 0 and i % 3 == 0: m.spike(d, (f @ (0, y0 + 0.4, r0 + run - 0.5 - cut, 1))[:3], -(1.8 + i % 4 * 0.8), 0.9, steps=2)
    for i, (x, y, z, r) in enumerate(((0, 0, 0, 1.4), (1.3, 0.7, -2, 1.1), (-1.2, 0.4, -3.2, 1.6))): c("breath", "spark:white" if i > 2 else "core:white", (x - r, y - r, z - r), (x + r, y + r, z + r), (20 * i, 45, 10))


def cloth(m):
    c = m.put
    for i in range(10):  # a loop, not a block: it is seen alone when he is gone
        for r, y, t in ((3.9, 0.9 if i % 2 else 1.1, 2.4), (4.2, -0.4, 1.9)):
            w = r * np.tan(np.pi / 10) + 0.25
            c("scarf", "ribbon:bare", (-w, y - t / 2, r - 0.7), (w, y + t / 2, r + 0.25), frame=turn((0, i * 36, 0), (0, 0, 0)) @ turn((-10 + i % 3 * 6, 0, 5 - i % 2 * 9), (0, y, r)))
    c("scarf", "ribbon:bare", (-2.2, -2.2, 3), (2.4, 1.8, 5), (12, 0, 14))  # the knot the ends hang from
    for name, (_, _, n, l, w, mat) in CHAINS.items():
        for i in range(n):
            bone, last, k = f"{name}{i + 1}", i == n - 1, w / 2 * (1 - 0.28 * i / n)
            if name.startswith("coat"):
                c(bone, "robe" + (":rag" if last else ""), (-k, -l * (1.2 if last else 1.03), 0), (k, 0.4, 0.5), (0, COATS[name], 0), (0, 0, 0))
                if abs(COATS[name]) < 80: c(bone, "velvet" + (":rag" if last else ""), (-k * 0.9, -l * (0.9 if last else 1.03), -0.6), (k * 0.9, 0.2, -0.1), (0, COATS[name], 0), (0, 0, 0))
            elif name == "hair":
                for q in (-1, 0, 1): c(bone, mat + (":rag" if last else ""), (q * k * 0.62 - k * 0.42, -l * 1.08 + abs(q) * 0.8, -0.4 - q * 0.2), (q * k * 0.62 + k * 0.42, 0.3, 0.4 - q * 0.2))
            else: c(bone, mat + (":rag" if last else ""), (-k, -l * (1.25 if last else 1.05), -0.25), (k, 0.3, 0.25))


def blade(m):
    c, b, n, L = m.put, "sword", 9, 46
    c(b, "ribbon", (-0.8, -8, -1), (0.8, 3, 1)), c(b, "trim", (-1, -9, -1.2), (1, -7.8, 1.2))
    for y in range(-7, 3, 2): c(b, "trim", (-0.9, y, -1.1), (0.9, y + 0.6, 1.1))
    c(b, "trim", (-1.1, 3, -2.8), (1.1, 4, 2.8)), c(b, "bronze", (-1.3, 2.6, -1.8), (1.3, 4.4, 1.8))
    for i in range(n):
        y, d = 4 + (L - 4) * i / n, (L - 4) / n
        z, w = curve(y), 1.35 if i < n - 1 else 0.85
        c(b, "trim", (-0.5, y, z - w * 0.7), (0.5, y + d + 0.2, z + w * 0.4)), c(b, "steel", (-0.6, y, z + w * 0.3), (0.6, y + d + 0.2, z + w)), c(b, "glow" if i > 4 else "trim", (-0.3, y, z - w - 0.45), (0.3, y + d + 0.2, z - w * 0.6))
    s = "sheath"
    for i in range(7): c(s, "socket", (-0.9, -(i + 1) * 6.2, -curve(4 + i * 6.2) - 1.9), (0.9, -i * 6.2 + 0.2, -curve(4 + i * 6.2) + 1.9))
    c(s, "bronze", (-1.1, -0.8, -2), (1.1, 0.6, 2)), c(s, "ribbon", (-1.2, -9, -2.2), (1.2, -6.6, 2.1)), [m.spike(s, (0.5 - i % 2, -19 - i * 3.1, -curve(19 + i * 3.1) + 1.2), 3 + i * 5 % 3 * 1.3, 1.5, (72 + i % 2 * 24, 0, i * 34 - 60), 2) for i in range(5)], c(s, "trim", (-1.2, -44.6, -4.6), (1.2, -41, -0.3))


def light(m):
    """Everything here has size 0 unless an animation says otherwise."""
    c = m.put
    for col in AURA:
        for tilt in (-4, 0, 4): c("arc_" + col, f"arc:{col}", (-ARC, 0, -ARC), (ARC, 0.02, ARC), (tilt, 0, 0), (0, 0, 0))
        if col == "white": continue
        f, a = "flame_" + col, "aura_" + col
        for i in range(6):
            y = 4.5 + i * 7
            c(f, f"core:{col}", (-0.95, y, curve(y + 3) - 2.3), (0.95, y + 7.05, curve(y + 3) + 2))
        for w, z, r in ((5.2, 0.6, 90), (3.6, 0.6, 0), (4.6, 0.6, 45)): c(f, f"flame:{col}", (-w, 3, z), (w, 55, z + 0.02), (0, r, 0), (0, 3, z))
        for i in range(14):  # tongues all around him, the cold ones taller
            h, w, r = (34 if col == "frost" else 25) + i * 5 % 7 * 3, 2.6 + i % 3 * 0.7, 10 + i % 2 * 3.5
            c(a, f"flame:{col}:body", (-w, 1.4, r), (w, h, r + 0.02), (5 + i % 3 * 3, i * 360 / 14, 0), (0, 0, 0))
        for i in range(9):  # sparks on their way up
            q, y = i * 2.4, 7 + i * 5.2
            c(a, f"spark:{col}", (np.sin(q) * 13 - 0.45, y, np.cos(q) * 13 - 0.45), (np.sin(q) * 13 + 0.45, y + 1.5, np.cos(q) * 13 + 0.45), (0, 45, 20))
    for col in ("red", "frost"):  # splinters of energy, drawn in towards the blade
        for i in range(12):
            q, y = i * 2.0944 + i // 3 * 0.5, (i // 3 - 1.5) * 11
            x, z = np.sin(q) * 15, np.cos(q) * 15
            c("gather_" + col, f"spark:{col}", (x - 0.6, y - 2.6, z - 0.6), (x + 0.6, y + 2.6, z + 0.6), (np.cos(q) * 62, 0, -np.sin(q) * 62))


def swordsman():
    m = Swordsman("frost_swordsman")
    rig(m), legs(m), torso(m), head(m), cloth(m), blade(m), light(m), splay(m)
    m.save()


def wave(name, col):
    """A crescent of light that flies to -Z, flat; its animations roll it into the plane of the cut."""
    m = Effect(name, 1)
    m.group("wave", (0, 0, 0)), m.group("wake", (0, 0, 0), "wave")  # the wake flickers behind the edge
    n, r = 19, 44
    for i in range(n):
        a = -82 + 164 * i / (n - 1)
        t = np.cos(np.radians(a) * 1.05) ** 0.8
        l = r * np.radians(164 / (n - 1)) / 2 + 0.4
        for bone, mat, z0, z1, h in (("wave", f"spark:{col}", -1.4, 1.6 * t + 0.4, 0.8), ("wave", f"core:{col}", -0.4, 2 + 7 * t, 1.7 * t + 0.4), ("wake", f"core:{col}", 0, 2 + 14 * t, 0.7 * t + 0.2)):
            # Turned about its own middle: about the middle of the circle BetterModel writes it out of the -16..32 the game loads.
            # The middle of the arc is at 0, so that this is what flies through the target.
            z = -r + (z0 + z1) / 2
            x, z = z * np.sin(np.radians(a)), z * np.cos(np.radians(a)) + r
            m.cube(bone, mat, (x - l, -h, z - (z1 - z0) / 2), (x + l, h, z + (z1 - z0) / 2), (0, float(a), 0), (x, 0, z))
    m.save()


RING = 32  # units: two blocks, which the animation widens


def ring(name, col):
    """What breaks out of his whirl: the blow itself (slash), the shock that runs on over the ground (shock, teeth) and a burst around him (flare)."""
    m = Effect(name, 1)
    for b in ("slash", "shock", "teeth", "flare"): m.group(b, (0, 0, 0))

    def bar(bone, mat, a, r0, r1, y0, y1, l, tilt=0):
        """A piece of a circle, turned about its own middle as in wave()."""
        r, h = (r0 + r1) / 2, (r1 - r0) / 2
        x, z = -np.sin(np.radians(a)) * r, -np.cos(np.radians(a)) * r
        m.cube(bone, mat, (x - l, y0, z - h), (x + l, y1, z + h), (tilt, float(a), 0), (x, (y0 + y1) / 2, z))
    n = 32
    for i in range(n):
        a, l = 360 * i / n, RING * np.pi / n + 0.12
        t = (i % (n // 2)) / (n // 2)  # two crescents, each thin where it begins
        bar("slash", f"core:{col}", a, RING - 1.5 - 14 * t, RING - 0.6, 21, 23.4, l * (0.92 - 0.2 * t))
        bar("slash", f"core:{col}", a, RING - 1.5 - 6 * t, RING - 0.6, 19, 25.4, l * (0.95 - 0.1 * t))
        if t > 0.25: bar("slash", f"spark:{col}", a, RING * 0.66, RING * 0.66 + 1.4 * t, 21.6, 22.8, l * 0.68)  # a second edge that trails inside
        bar("slash", f"spark:{col}", a, RING - 0.8, RING, 21.4, 23, l)
        bar("shock", f"core:{col}", a, RING - 3.4, RING - 0.5, 0.6, 5, l), bar("shock", f"spark:{col}", a, RING - 0.6, RING, 0.8, 3, l)
    for i in range(72):  # flames: broad and pale at the foot, a bright narrow tip
        k, a = noise_of(i), 5 * i + 3 * noise_of(i + 31)
        tall = 16 + 26 * noise_of(i + 77) ** 1.5
        bar("teeth", f"core:{col}", a, RING - 2 + k, RING - 1.3 + k, 0, tall * 0.62, 0.62 + 0.3 * k, 10)
        bar("teeth", f"spark:{col}", a, RING - 1.8 + k, RING - 1.5 + k, 0, tall, 0.2 + 0.1 * k, 10)
    for i in range(20):
        k = noise_of(i + 200)
        bar("flare", f"{'spark' if i % 3 == 0 else 'core'}:{col}", 18 * i, 13 + 7 * k, 14.2 + 7 * k, 0, 34 + 34 * k, 0.6 + 0.6 * k, -10)
    m.save()


def noise_of(i): return float(np.sin(i * 12.9898) * 43758.5453 % 1)


HOLDERS, CLAWS = 9, 7  # arms that take hold of him, and shorter ones that only claw at the air
UPPER, FORE = 19, 18


def grave():
    """What comes for him when he dies: a circle on the ground, a hole in it, and arms of bone. Arms hang down from their shoulder and are laid out by the animation."""
    m = Swordsman("swordsman_grave")
    c = m.put
    m.group("foot_none", (0, 0, 0)), c("foot_none", "none", (0, 0, 0), (0.1, 0.1, 0.1))  # as in Effect
    m.group("root", (0, 0, 0))
    for kind, r, y in (("rim", 35, 0.35), ("runes", 31, 0.55), ("abyss", 25, 0.8), ("star", 17, 1.05)):
        m.group(kind, (0, 0, 0), "root"), c(kind, "abyss" if kind == "abyss" else f"sigil:{kind}:y", (-r, y, -r), (r, y + 0.02, r))
    for i in range(HOLDERS + CLAWS):
        up, fore, hand, fingers = (f"{n}_{i}" for n in ("upper", "fore", "hand", "fingers"))
        holds, y = i < HOLDERS, 0
        if holds:
            m.group(up, (0, 0, 0), "root")
            c(up, "bone", (-0.8, -UPPER + 1, -0.8), (0.8, 0, 0.8)), c(up, "bone", (-1.6, -UPPER - 0.6, -1.1), (1.6, -UPPER + 1.6, 1.1)), c(up, "bone", (-1.1, -UPPER + 1.2, -0.95), (1.1, -UPPER + 3.4, 0.95))
            if i % 3 == 0: m.spike(up, (0.3, -9, 0.6), 3.4, 1.3, (62, 0, 20), 2)
            y = -UPPER
        m.group(fore, (0, y, 0), up if holds else "root")
        for x, w in ((-0.75, 0.62), (0.8, 0.5)): c(fore, "bone", (x - w, -FORE + 1, -w), (x + w, 0.2, w), (0, 0, -x * 1.6), (x, 0, 0))
        c(fore, "bone", (-1.5, -1.5, -1), (1.5, 0.9, 1)), c(fore, "bone", (-1.6, -FORE + 0.2, -0.95), (1.6, -FORE + 2.2, 0.95))
        if i % 3 == 1: c(fore, "robe:rag", (-1.9, -9, -1.5), (1.9, -1, 1.5)), c(fore, "wrap", (-2, -2.2, -1.6), (2, -1, 1.6))  # the sleeve he died in
        if i % 4 == 2: c(fore, "bronze", (-2.1, -FORE + 2.4, -1.7), (2.1, -FORE + 4.2, 1.7))
        if i % 3 == 2: c(fore, "ice", (-1.4, -11, -0.9), (1.6, -6.4, 1.1), (0, 20, 4))
        m.group(hand, (0, y - FORE, 0), fore), m.group(fingers, (0, y - FORE - 4.6, 0), hand)  # the palm looks to -z
        c(hand, "bone", (-1.3, -1.6, -0.8), (1.3, 0.3, 0.8))
        for k in range(4):
            x, l = -1.8 + k * 1.2, (2.6, 3.1, 3, 2.4)[k]
            c(hand, "bone", (x - 0.42, -4.9, -0.4), (x + 0.42, -1, 0.45), (0, 0, (k - 1.5) * 3), (x * 0.5, -1, 0))
            f = turn((0, 0, (k - 1.5) * 5), (x, 0, 0))
            c(fingers, "bone", (x - 0.45, -l, -0.45), (x + 0.45, 0.2, 0.4), frame=f)
            f = f @ turn((38, 0, 0), (x, -l, 0))
            c(fingers, "bone", (x - 0.38, -l - 2.3, -0.38), (x + 0.38, -l + 0.2, 0.34), frame=f)
            f = f @ turn((30, 0, 0), (x, -l - 2.2, 0))
            c(fingers, "trim", (x - 0.26, -l - 4, -0.28), (x + 0.26, -l - 2.1, 0.24), frame=f)
        for a, b, w, t in ((0, -2.6, 0.5, 20), (-2.4, -4.6, 0.42, 48)): c(hand, "bone", (-1.6 - w, -1 + b, -0.6 - w), (-1.6 + w, -1 + a, -0.6 + w), (t, 0, -34), (-1.6, -1, -0.6))
    m.save()
    strip(HERE / "swordsman_grave.bbmodel")


def main(): swordsman(), grave(), wave("swordsman_wave", "blue"), wave("swordsman_wave_frost", "frost"), ring("swordsman_ring", "red"), ring("swordsman_ring_frost", "frost")


if __name__ == "__main__":
    main()
    from shot import faces, shoot
    import json
    f = [q for q in faces(json.loads((HERE / "frost_swordsman.bbmodel").read_text(encoding="utf-8"))) if not q[3].startswith(("arc", "flame", "aura", "gather"))]
    from PIL import Image
    im = Image.new("RGB", (1500, 760))
    for i, y in enumerate((-25, 40, 200)): im.paste(shoot(f, y, 6, (500, 760), 7.5, (0, 44, 0), 1), (i * 500, 0))
    im.save(HERE / "_check.png")
