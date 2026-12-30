"""What the boss casts: frozen_circle (magic on the ground, two blocks around its middle, scaled by the plugin), frozen_icicle (falls from the sky into
such a circle), frozen_beam (four blocks of the beam towards -Z, set one after the other by the plugin) and frozen_wall (a sixth of the seal, front to its
middle 24 blocks away; six of them make the ring). frost_crystal grows around an end crystal, which stays its heart (see end_crystal.py).
Usage: python effects.py [scene ...]   (writes the models and a gif of each scene)"""
import json, sys
from concurrent.futures import ProcessPoolExecutor

import numpy as np

import boss as K
import boss_motion as BM
import build as B
import motion as M

STEP = M.STEP


RING, FOOT = 384, -128  # the seal: its radius, and how deep the wall starts below the ground, for slopes
SIDE = 10  # degrees between two corners of the ring
plain = B.paint


def paint(mat, p, uvn, face, seed):
    x, y, z = p[..., 0], p[..., 1], p[..., 2]
    if mat == "pane":  # clear in the middle, frozen over at the ground, torn at the top
        n, fine = B.noise(p, 26, 3), B.noise(p, 7, 8)
        frost = np.clip((46 - y) / 60, 0, 1) + (n - 0.5) * 0.7 + (fine - 0.5) * 0.45
        vein = np.minimum(np.abs(B.noise(p * [1, 0.45, 1], 30, 11) - 0.5), np.abs(B.noise(p * [1.4, 0.8, 1], 19, 17) - 0.5) * 1.5) < 0.014
        t = np.clip(np.round(1.2 + frost * 2.6 + vein * 2), 0, 4).astype(int)
        a = np.clip(74 + frost.clip(0) * 130, 62, 205) + vein * 90
        top = 176 + B.noise(p * [1, 0, 1], 17, 5) * 90 + B.noise(p * [1, 0, 1], 5, 6) * 22  # icy teeth
        a = np.where((y > top - 3) & (y < top), 170, a * np.clip((top + 60 - y) / 110, 0.55, 1)) * (y < top) * (face in ("north", "south"))
        return np.concatenate([B.R["ice"][t], a[..., None]], -1)
    if mat.startswith("spire"):  # dark at the foot, light at the tip, with the long grain of a crystal
        up = np.clip(y / float(mat.split(":")[1]), 0, 1)
        grain = B.noise(p * [1, 0.16, 1], 3.4, seed) - 0.5
        t = up * 5.2 + 0.7 + grain * 2.6 + (B.noise(p, 9, seed + 2) - 0.5) * 1.6 + (uvn[..., 0] < 0.12) * 0.9 - (uvn[..., 0] > 0.88) * 0.7
        t = t + (np.abs(B.noise(p * [1, 0.35, 1], 11, seed + 3) - 0.5) < 0.018) * 1.6
        shades = np.concatenate([B.R["deep"][2:4], B.R["ice"], B.R["glow"][3:4]])
        return np.concatenate([shades[np.clip(np.round(t), 0, 7).astype(int)], np.clip(238 - up * 60 + grain * 40, 150, 245)[..., None]], -1)
    if mat.startswith("facet"):  # cut like a gem: every side has its own tone, its edges catch the light, flat breaks run through it
        low, high, turned = map(float, mat.split(":")[1:])
        up = np.clip((y - low) / high, 0, 1)
        breaks = B.h3(np.stack([np.floor((y + x * 0.9 + z * 0.4) / 7), np.floor((y - x * 1.3 + z) / 12), np.zeros_like(x)], -1), int(high))
        edge = (uvn[..., 0] < 0.13) | (uvn[..., 0] > 0.9)
        tone = {"north": 0.9, "east": -0.5, "south": 0.2, "west": 1.7, "up": 2.5, "down": -1}[face] - turned * 0.7
        t = 1.2 + up * 3.6 + tone + (breaks - 0.5) * 1.7 + edge * 1.6
        shades = np.concatenate([B.R["deep"][2:4], B.R["ice"], B.R["glow"][3:4]])
        return np.concatenate([shades[np.clip(np.round(t), 0, 7).astype(int)], np.where(edge, 240, 176 + up * 40 + breaks * 24)[..., None]], -1)
    if mat == "band":  # the runes of the circles, written around the ring
        y0 = y - y.mean()
        cell, inside = np.floor(x / 13), np.floor((x / 13 % 1) * 13)
        on = (np.abs(np.abs(y0) - 17.5) < 1) | (np.abs(np.abs(y0) - 13.5) < 0.6)
        code = B.h3(np.stack([cell, np.floor(y0 / 3), np.floor(np.abs(inside - 6) / 2)], -1), 5)
        on = on | (np.abs(y0) < 10) & (np.abs(inside - 6) < 5) & (code > 0.5)
        a = np.where(on, 235, np.where(np.abs(y0) < 17, 120, 0)) * (face in ("north", "south"))
        return np.concatenate([np.where(on[..., None], B.R["glow"][3], B.R["deep"][1]), a[..., None].astype(float)], -1)
    return plain(mat, p, uvn, face, seed)


B.paint = paint
B.LIT += ("pane", "band", "spire", "facet")


def strip(path):
    """Takes foot_none out again."""
    d = json.loads(path.read_text(encoding="utf-8"))
    gone = {e["uuid"] for e in d["elements"] if e["name"].startswith("foot_none")} | {g["uuid"] for g in d["groups"] if g["name"] == "foot_none"}
    d["elements"], d["groups"] = [e for e in d["elements"] if e["uuid"] not in gone], [g for g in d["groups"] if g["uuid"] not in gone]
    d["outliner"] = [n for n in d["outliner"] if n["uuid"] not in gone]
    path.write_text(json.dumps(d), encoding="utf-8")


class Effect(K.Boss):
    def __init__(self, name, ppu):
        super().__init__(name)
        self.ppu = ppu
        self.group("foot_none", (0, 0, 0))
        self.cube("foot_none", "none", (0, 0, 0), (0.1, 0.1, 0.1))  # build.py sets a model down on its feet; this keeps it where it is

    def save(self):
        old, B.PPU, K.Boss.scale = (B.PPU, K.Boss.scale), self.ppu, 1
        super().save()
        B.PPU, K.Boss.scale = old
        strip(B.HERE / f"{self.name}.bbmodel")


def animate(name, scenes):
    """scenes: {name: (length, loops, {bone: t -> (position, angles, size)})}"""
    rig = BM.Rig(name, 1)
    for scene, (length, loops, bones) in scenes.items():
        rig.write(scene, [{n: [np.array(a, float) for a in (p, r, np.ones(3) * s)] for n, f in bones.items() for p, r, s in [f(i * STEP)]} for i in range(round(length / STEP) + 1)], loops)
    rig.save()


def ease(a, b, t):
    u = np.clip((t - a) / (b - a), 0, 1)
    return u * u * (3 - 2 * u)


def circle():
    m = Effect("frozen_circle", 2)
    for i, (kind, r, y) in enumerate((("rim", 32, 0.8), ("runes", 28.4, 1.2), ("star", 17.5, 1.6))):
        m.group(kind, (0, y, 0))
        m.cube(kind, f"sigil:{kind}:y", (-r, y, -r), (r, y + 0.02, r))
    m.save()
    turns = {"rim": 60, "runes": -120, "star": 180}  # each brings its drawing back onto itself in one loop

    def spin(k, size): return lambda t: ((0, 0, 0), (0, turns[k] * t / 6, 0), size(t))
    late = {"rim": 0, "runes": 0.15, "star": 0.3}
    animate("frozen_circle", {
        "idle": (6, True, {k: spin(k, lambda t: 1) for k in turns}),
        "open": (0.8, False, {k: (lambda k: lambda t: ((0, 0, 0), (0, turns[k] * (1 - ease(0, 0.8, t)) * -1.5, 0), max(ease(late[k], late[k] + 0.4, t) * (1 + 0.12 * np.sin(np.pi * ease(late[k] + 0.2, 0.8, t))), 0.001)))(k) for k in turns}),
        "close": (0.4, False, {k: spin(k, lambda t: max((1 + 0.25 * ease(0, 0.15, t)) * (1 - ease(0.1, 0.4, t)), 0.001)) for k in turns})})


def icicle():
    m = Effect("frozen_icicle", 1)
    m.group("ice", (0, 0, 0)), m.group("splinters", (0, 0, 0))
    rng = np.random.default_rng(2)
    for y0, y1, w, mat in ((-10, -2, 2.4, "glow"), (-3, 8, 5.4, "ice"), (7, 20, 8.6, "ice"), (19, 33, 11.6, "shard"), (32, 43, 13.2, "shard"), (42, 49, 9, "shard"), (48, 54, 5, "ice")):
        for turned in (0, 45): m.cube("ice", mat, (-w / 2, y0, -w / 2), (w / 2, y1 - turned / 45, w / 2), (0, turned + 8, 0))
    m.cube("ice", "glow", (-2, 0, -2), (2, 46, 2), (0, 22, 0))
    for y, a, L in ((40, 20, 15), (38, 140, 12), (41, 260, 17), (26, 80, 9), (24, 200, 10)): B.spike(m, "ice", "ice", (float(np.sin(np.radians(a)) * 5), y, float(np.cos(np.radians(a)) * 5)), L, 4.4, (float(np.cos(np.radians(a)) * 38), 0, float(-np.sin(np.radians(a)) * 38)), 3)
    for i in range(9):
        a = i * 40 + rng.uniform(-9, 9)
        q = np.radians(a)
        B.spike(m, "splinters", "ice" if i % 2 else "shard", (float(np.sin(q) * 7), -1, float(np.cos(q) * 7)), float(rng.uniform(11, 21)), 4.2, (float(np.cos(q) * 44), 0, float(-np.sin(q) * 44)), 3)
    m.save()

    def ice(t):
        high = 260 * (1 - min(t / 0.35, 1) ** 1.6)
        jolt = np.exp(-(t - 0.35) * 9) * np.sin((t - 0.35) * 60) * 5 if t > 0.35 else 0
        return (0, high - 30 * ease(1.9, 2.5, t), 0), (jolt + 4 * (t > 0.35), 0, jolt * 0.6 - 5 * (t > 0.35)), max(ease(-0.05, 0.12, t) * (1 - ease(2.1, 2.5, t)), 0.001)
    animate("frozen_icicle", {"fall": (2.5, False, {"ice": ice, "splinters": lambda t: ((0, 0, 0), (0, 0, 0), max(float(M.grow(0.33, 0.5)(t)) * (1 - ease(1.8, 2.3, t)), 0.001))})})


def beam():
    m = Effect("frozen_beam", 1)
    for g in ("core", "shell", "coil"): m.group(g, (0, 0, 0))
    for r, a in ((3, 0), (3, 45)): m.cube("core", "glow", (-r, -r, -64.2), (r, r, 0), (0, 0, a))
    for r, a in ((6.4, 22), (6.4, 67)): m.cube("shell", "shell", (-r, -r, -64), (r, r, -0.2), (0, 0, a))
    for i in range(16):
        q = np.radians(i * 45)
        x, y, z = float(np.sin(q) * 8.6), float(np.cos(q) * 8.6), -i * 4 - 2
        m.cube("coil", "ice" if i % 2 else "glow", (x - 1.1, y - 1.1, z - 3.4), (x + 1.1, y + 1.1, z + 3.4), (0, 0, float(-np.degrees(q))))
    m.group("end", (0, 0, -64))  # closes the last piece, and tells the plugin's test where the beam points
    m.cube("end", "glow", (-2.6, -2.6, -66), (2.6, 2.6, -62), (0, 0, 20))
    m.save()

    def size(t): return 1 + 0.1 * np.sin(2 * np.pi * t / 0.4)
    animate("frozen_beam", {"idle": (0.8, True, {"core": lambda t: ((0, 0, 0), (0, 0, 90 * t / 0.8), size(t)), "shell": lambda t: ((0, 0, 0), (0, 0, -180 * t / 0.8), size(t + 0.2)), "coil": lambda t: ((0, 0, 0), (0, 0, 360 * t / 0.8), 1)})})


def wall():
    m = Effect("frozen_wall", 1)
    rng = np.random.default_rng(11)
    corners = range(-3, 3)

    def spot(deg, r): return float(r * np.sin(np.radians(deg))), float(r * np.cos(np.radians(deg)) - RING)

    def sheets(bone, mat, r, y0, y1):
        w = r * np.tan(np.radians(SIDE / 2))
        for i in corners:
            deg = (i + 0.5) * SIDE
            x, z = spot(deg, r)
            m.cube(bone, mat, (x - w, y0, z - 0.1), (x + w, y1, z + 0.1), (0, deg, 0))

    def crystal(bone, x, z, high, w, lean, deg):
        rot = (float(lean[0]), deg, float(lean[1]))
        steps = (0, 0.24, 0.44, 0.61, 0.75, 0.86, 0.95, 1) if high > 200 else (0, 0.35, 0.62, 0.84, 1)
        for i, (a, b) in enumerate(zip(steps, steps[1:])):
            k = w / 2 * (1 - a) ** 0.72
            for turned in (0, 45): m.cube(bone, f"spire:{high:.0f}", (x - k, a * high - 1 if i else FOOT, z - k), (x + k, b * high - turned / 9, z + k), (rot[0], deg + turned, rot[2]), (x, 0, z))
    m.group("pane", (0, FOOT, 0))
    sheets("pane", "pane", RING, FOOT, 290)
    for i, high in zip(corners, (372, 150, 300, 120, 336, 170)):
        deg = i * SIDE
        x, z = spot(deg, RING + 8)
        m.group(f"crystal_{i + 3}", (x, FOOT, z))
        big = high > 200
        crystal(f"crystal_{i + 3}", x, z, high, 34 if big else 22, (rng.uniform(-2, 2), rng.uniform(-3, 3)), deg)
        for side in (-1, 1):  # smaller ones lean away from it
            a, b = spot(deg + side * (3.2 if big else 2.4), RING + 6 + rng.uniform(-3, 6))
            crystal(f"crystal_{i + 3}", a, b, high * rng.uniform(0.34, 0.6), (20 if big else 14), (rng.uniform(-4, 5), -side * rng.uniform(5, 13)), deg + 20)
    x, z = 0, -10
    m.group("runes", (0, 88, 0)), sheets("runes", "band", RING - 8, 68, 108)
    for bone, kind, r, back in (("seal", "runes", 70, 0), ("star", "star", 46, 2)):
        m.group(bone, (x, 205, z - back))
        m.cube(bone, f"sigil:{kind}:z", (x - r, 205 - r, z - back - 0.05), (x + r, 205 + r, z - back + 0.05))
    m.save()

    def along(t):  # the writing walks around the ring: straight pieces of two seconds, which a client can follow with few packets
        a, b = 2 * np.floor(t / 2), 2 * np.floor(t / 2) + 2
        ends = [np.array([RING * np.sin(np.radians(k)), 0, RING * np.cos(np.radians(k)) - RING]) for k in (a, b)]
        return ends[0] + (ends[1] - ends[0]) * (t - a) / 2

    def shown(t, a, b): return np.array([1, max(ease(a, b, t) * (1 + 0.16 * np.sin(np.pi * ease(b - 0.25, b + 0.2, t))), 0.001), 1])
    late = {n: 0.09 * k for k, n in enumerate(("crystal_0", "crystal_4", "crystal_2", "crystal_5", "crystal_1", "crystal_3"))}
    still = lambda size: lambda t: ((0, 0, 0), (0, 0, 0), size(t))
    big = lambda size: lambda t: ((0, 0, 0), (0, 0, 0), max(size(t), 0.001))
    animate("frozen_wall", {
        "idle": (60, True, {"runes": lambda t: (along(t), (0, t, 0), 1), "seal": lambda t: ((0, 0, 0), (0, 0, 6 * t), 1), "star": lambda t: ((0, 0, 0), (0, 0, -12 * t), 1)}),
        "rise": (1.5, False, {n: (lambda a: still(lambda t: shown(t, a, a + 0.6)))(a) for n, a in late.items()} | {
            "pane": still(lambda t: shown(t, 0.35, 1.25)), "runes": still(lambda t: np.array([1, max(ease(1, 1.4, t), 0.001), 1])),
            "seal": big(lambda t: ease(0.95, 1.4, t)), "star": big(lambda t: ease(1.1, 1.5, t))}),
        "fall": (1, False, {n: (lambda a: still(lambda t: np.array([1, max(1 - ease(a, a + 0.5, t), 0.001), 1])))(a) for n, a in late.items()} | {
            "pane": still(lambda t: np.array([1, max(1 - ease(0.1, 0.7, t), 0.001), 1])), "runes": still(lambda t: np.array([1, max(1 - ease(0, 0.25, t), 0.001), 1])),
            "seal": big(lambda t: 1 - ease(0, 0.3, t)), "star": big(lambda t: 1 - ease(0, 0.2, t))})})


def prism():
    """Around an end crystal: its middle bobs 9.6 to 22.4 above the ground and its corners reach 14 out, so that room stays open."""
    m = Effect("frost_crystal", 2)
    rng = np.random.default_rng(5)

    def gem(bone, at, high, w, rot, shaft=0.6):
        """A straight shaft that runs to a point."""
        x, y, z = at
        steps = [(0, shaft, 1), (shaft, shaft + (1 - shaft) * 0.38, 0.76), (shaft + (1 - shaft) * 0.38, shaft + (1 - shaft) * 0.72, 0.48), (shaft + (1 - shaft) * 0.72, 1, 0.22)]
        for a, b, k in steps:
            k *= w / 2
            for turned in (0, 1): m.cube(bone, f"facet:{y}:{high}:{turned}", (x - k, y + a * high - 0.3, z - k), (x + k, y + b * high - turned * 0.6, z + k), (rot[0], rot[1] + turned * 45, rot[2]), at)
    m.group("foot", (0, -10, 0))  # BetterModel scales a bone by its reach from here; from 0 the turned tips passed the 32 the client allows and the bone went purple
    for i in range(9):  # grown out of the bedrock, leaning away from the heart
        a = i * 40 + rng.uniform(-9, 9)
        q, far = np.radians(a), (13, 19, 16)[i % 3]
        gem("foot", (float(np.sin(q) * far), -4, float(np.cos(q) * far)), float((13, 22, 16)[i % 3] + rng.uniform(-2, 3)), float((4, 5.4, 4.6)[i % 3]), (float((24, 40, 30)[i % 3] + rng.uniform(-4, 4)), float(a), 0), 0.5)
    for i in range(6):  # six blades around the heart, three of them tall
        a = i * 60
        q, tall = np.radians(a), i % 2 == 0
        m.group(f"blade_{i}", (float(np.sin(q) * 20), 20, float(np.cos(q) * 20)))
        at = (float(np.sin(q) * 21), 16, float(np.cos(q) * 21))
        gem(f"blade_{i}", at, 44 if tall else 24, 7 if tall else 5.4, (-17 if tall else -9, a, 0))
        gem(f"blade_{i}", at, 13 if tall else 10, 7 if tall else 5.4, (163 if tall else 171, a, 0), 0.25)
    m.group("crown", (0, 66, 0))
    gem("crown", (0, 60, 0), 36, 11, (0, 20, 0), 0.4), gem("crown", (0, 60.4, 0), 19, 11, (180, 20, 0), 0.05)
    m.group("shards", (0, 34, 0))
    for i in range(3):
        q = np.radians(i * 120 + 30)
        at = (float(np.sin(q) * 31), 34 + i * 5 - 5, float(np.cos(q) * 31))
        gem("shards", at, 9, 4, (0, i * 40, 8), 0.2), gem("shards", at, 7, 4, (180, i * 40, 8), 0.1)
    for bone, kind, r, y in (("runes", "runes", 40, 16), ("star", "star", 27, 1.5)):
        m.group(bone, (0, y, 0))
        m.cube(bone, f"sigil:{kind}:y", (-r, y, -r), (r, y + 0.02, r))
    m.save()

    out = {f"blade_{i}": np.array([np.sin(np.radians(i * 60)), 0, np.cos(np.radians(i * 60))]) for i in range(6)}
    blades = {n: (lambda d, k: lambda t: (d * (0.9 + 0.9 * np.sin(2 * np.pi * (t / 4 + k))), (0, 0, 0), 1))(d, i % 2 * 0.5) for i, (n, d) in enumerate(out.items())}  # they breathe

    def grown(a, b): return lambda t: ((0, 0, 0), (0, 0, 0), max(ease(a, b, t) * (1 + 0.14 * np.sin(np.pi * ease(b - 0.2, b + 0.2, t))), 0.001))

    def flung(d, up, turn, a=0.0):
        def f(t):
            u = max(t - a, 0)
            return d * 62 * (1 - np.exp(-3.2 * u)) + np.array([0, up * u - 58 * u * u, 0]), np.array(turn, float) * u, max(1 - ease(0.55, 1.4, t), 0.001)
        return f
    rng = np.random.default_rng(8)
    animate("frost_crystal", {
        "idle": (8, True, blades | {"crown": lambda t: ((0, 1.6 * np.sin(2 * np.pi * t / 4), 0), (0, 90 * t / 8, 0), 1), "shards": lambda t: ((0, 1.5 * np.sin(2 * np.pi * t / 4 + 2), 0), (0, -120 * t / 8, 0), 1),
                                    "runes": lambda t: ((0, 0, 0), (0, 120 * t / 8, 0), 1), "star": lambda t: ((0, 0, 0), (0, -60 * t / 8, 0), 1)}),
        "grow": (1.4, False, {"foot": grown(0, 0.6), "crown": grown(0.6, 1.1), "shards": grown(0.8, 1.2), "star": grown(0, 0.4), "runes": grown(0.7, 1.2)} | {n: grown(0.25 + 0.07 * i, 0.75 + 0.07 * i) for i, n in enumerate(out)}),
        "shatter": (1.5, False, {n: flung(d, rng.uniform(30, 70), rng.uniform(-300, 300, 3)) for n, d in out.items()} | {
            "crown": flung(np.array([0.12, 0, 0.1]), 95, (150, 220, 60)), "foot": lambda t: ((0, 0, 0), (0, 0, 0), max(1 - ease(0.5, 1.3, t), 0.001)),
            "shards": lambda t: ((0, 10 * t, 0), (0, -260 * t, 0), max((1 + 2 * ease(0, 0.5, t)) * (1 - ease(0.3, 0.9, t)), 0.001)),
            "runes": lambda t: ((0, 0, 0), (0, 200 * t, 0), max((1 + 0.9 * ease(0, 0.45, t)) * (1 - ease(0.35, 0.6, t)), 0.001)), "star": lambda t: ((0, 0, 0), (0, 0, 0), max(1 - ease(0, 0.3, t), 0.001))})})


SCENES = {"frozen_circle:open": (3, 25), "frozen_circle:idle": (3, 25), "frozen_icicle:fall": (3, 60), "frozen_beam:idle": (4, 0)}

if __name__ == "__main__":
    circle(), icicle(), beam(), wall(), prism()
    with ProcessPoolExecutor() as pool:
        for s in sys.argv[1:] or SCENES: BM.gif(pool, s, s.replace(":", "_").replace("frozen_", "effect_"), yaws=(-30,), size=(420, 360), zoom=SCENES[s][0], look=(0, SCENES[s][1], 0))
