"""frozen_wraith: somebody who froze to death in the mist. A torn shroud with nothing below it, a face stuck in its last scream and,
behind the ribs, a splinter of the king's heart, which is what gives the light seen from afar.
Usage: python wraith.py [scene ...]   (writes the model, a preview and a gif of each scene)"""
import sys
from concurrent.futures import ProcessPoolExecutor

import numpy as np
from PIL import Image

import boss as K
import boss_motion as BM
import build as B
import effects as E
from boss_motion import smooth

NAME = "frozen_wraith"
B.R["shroud"] = B.ramp("#17202b", "#2b3846", "#4a5b6b", "#7d909f", "#bccbd4")
B.R["pale"] = B.ramp("#4b5a66", "#71828c", "#97a7ae", "#bccacf", "#e2ebee")  # skin without blood, drawn tight
plain = B.paint


def paint(mat, p, uvn, face, seed):
    base = mat.split(":")[0]
    if base != "shroud": return plain(mat, p, uvn, face, seed)
    y, v = p[..., 1], uvn[..., 1]  # heavy folds, stiff with rime and thinner the lower it hangs
    turn = p[..., 0] + p[..., 2] * 0.8
    t = 1.6 + np.sin(turn * 1.7 + B.noise(p * [1, 0.35, 1], 5, seed) * 4) * 0.95 + (B.noise(p, 2.2, seed + 1) - 0.5) * 1.1
    t = t + np.clip((14 - y) / 12, 0, 1) * 1.5 + {"up": 0.9, "down": -1, "north": 0.2}.get(face, 0)
    t = t + (B.noise(p * [1, 0.6, 1], 1.8, seed + 5) > 0.82) * 1.2
    a = np.clip(120 + y * 6.5, 120, 250)
    if ":in" in mat: t = t * 0 + 0.2 * (B.noise(p, 2, seed) > 0.6)
    if ":rag" in mat:
        teeth = B.h3(np.floor(np.stack([turn * 1.0, 0 * y, 0 * y], -1)), seed + 71) * 0.6 + B.h3(np.floor(np.stack([turn * 2, 0 * y, 0 * y], -1)), seed + 12) * 0.2
        a = np.where((v > 1.02 - teeth) | (B.noise(p, 1.9, seed + 31) > 0.86) & (v > 0.35), 0, a) if face not in ("up", "down") else a * (face == "up")
    return np.concatenate([B.R["shroud"][np.clip(np.round(t), 0, 4).astype(int)], a[..., None]], -1)


B.paint = paint
CLOTH = {}  # strip -> (how far around it hangs, in degrees; 0 is the front)


def model():
    m = E.Effect(NAME, 2)
    g, own = m.group, {"chest": "torso", "body": "waist"}  # what these two show has bones of its own, or it could not vanish without the heart

    def c(bone, *a): m.cube(own.get(bone, bone), *a)
    g("root", (0, 0, 0)), g("body", (0, 20, 0), "root"), g("chest", (0, 24, 0), "body"), g("neck", (0, 32.5, 0.5), "chest"), g("head", (0, 34.5, 0), "neck"), g("jaw", (0, 35.6, -0.6), "head")
    g("heart", (0, 27.6, -0.6), "chest"), g("torso", (0, 28, 1), "chest"), g("waist", (0, 20, 1), "body")

    def both(name, mat, a, b, rot=None):
        for s, S in ((1, "r"), (-1, "l")): c(name.replace("*", S), mat, (min(s * a[0], s * b[0]), a[1], a[2]), (max(s * a[0], s * b[0]), b[1], b[2]), (rot[0], rot[1] * s, rot[2] * s) if rot else None)
    # spine down to nothing
    for i in range(7): c("body" if i < 3 else "chest", "ice" if i % 3 == 1 else "bone", (-0.8, 17.4 + i * 2.2, 1.2), (0.8, 18.9 + i * 2.2, 2.7)), c("body" if i < 3 else "chest", "bone", (-0.3, 17.8 + i * 2.2, 2.5), (0.3, 18.6 + i * 2.2, 3.7), (-22, 0, 0))
    g("tail", (0, 17.6, 1.6), "body"), g("tail_low", (0, 11.5, 2), "tail")
    for i in range(3): c("tail", "bone" if i % 2 else "ice", (-0.7 + i * 0.1, 15.6 - i * 2, 1.3), (0.7 - i * 0.1, 17 - i * 2, 2.5))
    B.spike(m, "tail_low", "ice", (0, 11.4, 2), 7.5, 1.3, (180, 0, 0), 4)
    # ribs in two halves which can open like a gate
    for s, S in ((1, "r"), (-1, "l")):
        g("rib_" + S, (s * 3.9, 28, 1.8), "chest")
        for i, (y, w) in enumerate(((31, 4.3), (29.3, 4.9), (27.6, 5), (25.9, 4.5), (24.3, 3.6))):
            x = lambda a, b: (min(s * a, s * b), max(s * a, s * b))
            (a, b), (p, q), (u, v) = x(w - 0.65, w), x(0.5 + i * 0.25, w - 0.2), x(0.5, w)
            c("rib_" + S, "bone", (a, y - 0.7, -2.9), (b, y + 0.1, 2.2), (-7, 0, 0)), c("rib_" + S, "ice" if (i + (s > 0)) % 3 == 0 else "bone", (p, y - 1.2, -3.5), (q, y - 0.45, -2.8), (0, 0, 9 * s))
            c("chest", "bone", (u, y, 1.7), (v, y + 0.7, 2.4), (0, 0, -5 * s))
    # the splinter
    for r, L, rot in ((1.25, 3, (8, 20, 12)), (0.95, 3.6, (-6, 62, -14))): c("heart", "glow", (-r, 27.6 - L, -0.6 - r), (r, 27.6 + L, -0.6 + r), rot)
    for at, L, w, rot in (((0.6, 28.6, -0.6), 3.8, 1.3, (0, 0, -42)), ((-0.6, 27, -0.4), 3.4, 1.2, (12, 0, 128)), ((0.3, 26.6, -1), 2.8, 1, (-40, 0, -140))): B.spike(m, "heart", "ice", at, L, w, rot, 2)
    # face: long, hollow and all mouth
    c("head", "pale", (-2.7, 38.4, -2.9), (2.7, 42, 2.4)), c("head", "pale", (-2.3, 36.6, -2.6), (2.3, 38.8, 1.6)), c("head", "socket", (-1.7, 34.6, -2.2), (1.7, 37, 1.2))
    c("head", "pale", (-0.35, 38, -3.2), (0.35, 40.4, -2.8)), both("head", "pale", (0.2, 40.7, -3.35), (2.8, 41.3, -2.7), (0, 0, -17)), both("head", "pale", (1.75, 35.4, -2.9), (2.45, 38.6, -1), (0, 0, 3)), both("head", "pale", (1.9, 37.9, -3.1), (2.75, 38.6, -2), (0, 0, 12))
    both("head", "socket", (0.45, 38, -3.02), (2.2, 40.7, -2.6)), both("head", "socket", (0.9, 36.9, -2.95), (1.4, 38.2, -2.5)), both("head", "glow", (1.1, 39.2, -3.12), (1.6, 39.7, -2.9))
    for x, L in ((-1.35, 1.3), (-0.55, 0.6), (0.4, 0.8), (1.3, 1.6)): c("head", "pale", (x - 0.14, 36.8 - L, -2.6), (x + 0.14, 36.9, -2.3))
    c("jaw", "pale", (-1.5, 30.2, -2.9), (1.5, 31.2, -0.6)), both("jaw", "pale", (1.35, 30.6, -2.7), (2, 35.8, -0.9), (0, 0, 4)), c("jaw", "socket", (-1.4, 31, -2), (1.4, 35.4, -0.8)), c("jaw", "pale", (-0.9, 29.5, -3), (0.9, 30.6, -1.4))
    for x, L in ((-1.05, 1), (-0.3, 0.5), (0.5, 0.8), (1.1, 1.2)): c("jaw", "pale", (x - 0.14, 31, -2.7), (x + 0.14, 31.2 + L, -2.4))
    c("jaw", "ice", (-0.5, 27.8, -2.7), (0.5, 29.8, -1.9), (0, 0, 4))  # what froze running out of it
    for x, z, L in ((-2.95, -2, 11), (2.95, -1.8, 13), (-3.05, 0.2, 13), (3.05, 0.4, 10)): c("head", "hair:rag", (x - 0.12, 41.4 - L, z), (x + 0.12, 41.4, z + 1.9), (0, 0, x * -1.2), (x, 41.4, z))
    # hood
    c("head", "shroud", (-3.6, 41.6, -4), (3.6, 43.6, 3.4)), c("head", "shroud", (-2.5, 43.2, -2.8), (2.5, 45, 3.8)), c("head", "shroud", (-3.6, 34.6, 2.4), (3.6, 42.6, 4.2)), c("head", "shroud", (-1.7, 42, 3), (1.7, 44.6, 6), (-24, 0, 0))
    both("head", "shroud", (3.2, 35, -3.4), (4.3, 42.6, 3.6), (0, 0, 4)), both("head", "shroud", (2.6, 40.6, -4.6), (4, 43.2, -3), (0, 0, 24)), c("head", "shroud", (-2.8, 42.2, -5.4), (2.8, 43.5, -3.4), (14, 0, 0)), c("head", "shroud", (-1.5, 43, -5.6), (1.5, 44.3, -2), (12, 0, 0))
    both("head", "shroud:rag", (3.1, 31.5, -3.7), (3.9, 37, 0.6), (0, 0, 5))
    for x, L in ((-3.6, 3), (3.7, 4.2), (3, 2)): B.spike(m, "head", "ice", (x, 41.4, -4.2), L, 0.7, (180, 0, 0), 2)
    # collar and shoulders of the shroud
    for i, a in enumerate(np.arange(-160, 161, 40)):
        q = np.radians(a)
        x, z = float(np.sin(q) * 5.2), float(1 - np.cos(q) * 3)
        if abs(a) < 30: continue
        c("chest", "shroud", (x - 1.9, 29.6 + (i % 2), z - 0.9), (x + 1.9, 34.4, z + 0.9), (float(np.cos(q) * 14), 0, float(np.sin(q) * 22)))
    c("chest", "shroud:rag", (-4.8, 21, 2.9), (4.8, 33.4, 3.6), (-4, 0, 0))
    # arms: far too long, the sleeves in strips
    for s, S in ((1, "r"), (-1, "l")):
        x = lambda a, b: (min(s * a, s * b), max(s * a, s * b))
        g("arm_" + S, (s * 6, 31.4, 0.6), "chest"), g("forearm_" + S, (s * 6, 21.8, 0.6), "arm_" + S), g("hand_" + S, (s * 6, 11.8, 0.6), "forearm_" + S)

        def k(bone, mat, a, b, rot=None, o=None): (p, q) = x(a[0], b[0]); c(bone + S, mat, (p, a[1], a[2]), (q, b[1], b[2]), (rot[0], rot[1] * s, rot[2] * s) if rot else None, (o[0] * s, *o[1:]) if o else None)
        k("arm_", "shroud", (4.4, 27.4, -1.5), (7.8, 32.8, 2.7), (0, 0, -8)), k("arm_", "shroud:rag", (4.3, 20.6, -1.7), (7.7, 29, 2.9), (0, 0, -3)), k("arm_", "bone", (5.5, 21.6, 0.1), (6.5, 31, 1.1))
        k("forearm_", "bone", (5.3, 12, 0.1), (6, 21.8, 0.9)), k("forearm_", "ice", (6.2, 12, 0.3), (6.7, 21.6, 0.9)), k("forearm_", "ice", (5.1, 20.8, -0.2), (6.9, 22.6, 1.4))
        k("forearm_", "shroud:rag", (4.6, 11.5, 1.7), (7.4, 22, 1.95), (-9, 0, 0), (6, 22, 1.8)), k("forearm_", "shroud:rag", (7.3, 13, -0.8), (7.5, 21.6, 1.9), (0, 0, -7), (7.4, 21.6, 0.6))
        for z, L, w in ((-0.4, 3.2, 0.8), (1.2, 2.4, 0.7)): B.spike(m, "forearm_" + S, "ice", (s * 6.5, 20, z), L, w, (0, 0, -120 * s), 2)
        k("hand_", "bone", (5, 10.2, -0.7), (7, 12.2, 1.9))
        for z, L, rx in ((-0.9, 3.4, 9), (0.1, 4, 3), (1.1, 3.8, -3), (2, 3.1, -10)):
            k("hand_", "bone", (5.7, 10.6 - L * 0.55, z - 0.25), (6.3, 10.8, z + 0.3), (rx, 0, 6), (6, 10.6, z)), B.spike(m, "hand_" + S, "ice", (s * (5.8 - L * 0.04), 10.8 - L * 0.5, z + rx * -0.03), L * 0.95, 0.75, (180 + rx, 0, 10 * s), 3)
        k("hand_", "bone", (4.4, 8.4, -1.3), (5, 11.4, -0.7), (14, 0, 24))
    # the shroud below: strips in two lengths around the waist, shortest in front of the ribs
    for i, a in enumerate(range(0, 360, 45)):
        q, name = np.radians(a), f"strip_{i}"
        x, z, out = float(np.sin(q) * 4), float(0.8 - np.cos(q) * 2.7), 2.3 if a % 90 else 2.5
        front, long = a in (0, 45, 315), (4.6, 7, 3.6, 6, 2.4, 5, 4, 7.6)[i]
        top, mid = 21.5 if front else 25, 13
        CLOTH[name] = a
        g(name, (x, top, z), "body"), g(name + "_low", (x, mid, z), name)
        turn = (0, -a, 0)
        c(name, "shroud", (x - out, mid - 0.3, z - 0.3), (x + out, top, z + 0.3), turn), c(name + "_low", "shroud:rag", (x - out - 0.2, long - 1.5, z - 0.35), (x + out + 0.2, mid, z + 0.35), turn)
        if a % 90: B.spike(m, name + "_low", "ice", (x * 1.05, long + 4, z * 1.05), 4.4, 0.8, (180, 0, 0), 2)
    c("body", "shroud", (-3.6, 18.6, -1.6), (3.6, 21.6, 3.2)), c("body", "shroud:rag", (-4.4, 19.6, -2.3), (4.4, 22.4, -1.9), (0, 0, 7))
    m.save()


# --- animations --------------------------------------------------------------------------------------------------------------------------------
TAU = 2 * np.pi
HANG = {"body": (-6, 0, 0), "chest": (-14, 0, 0), "neck": (-4, 0, 0), "head": (20, 0, -7), "jaw": (-8, 0, 0), "arm_r": (26, 0, 9), "arm_l": (18, 0, -12), "forearm_r": (30, 0, -8), "forearm_l": (40, 0, 9), "hand_r": (-24, 0, 0), "hand_l": (-34, 0, 0)}


def pose(length, bend={}, move={}, size={}, wind=((0, 6),), flare=((0, 8),), sway=1.0, beat=None):
    """bend, move and size: bone -> keys. wind: how far the strips stream backwards, flare: how far they stand off, both in degrees.
    Cloth swings `length / n` seconds long, so that loops close."""
    waves = max(1, round(length / 1.5))

    def at(bone):
        def f(t):
            p, s = smooth(move.get(bone, [(0, (0, 0, 0))]), t), smooth(size[bone], t) if bone in size else np.ones(1)
            r = smooth(bend[bone], t) if bone in bend else np.array(HANG.get(bone, (0, 0, 0)), float)
            strip = bone.removesuffix("_low")
            if strip in CLOTH or bone.startswith("tail"):
                low, q = bone.endswith("_low"), np.radians(CLOTH.get(strip, 180))
                swing = np.sin(TAU * waves * t / length - q * 1.0 - low * 1.1) * (7 if low else 4) * sway
                back, off = float(smooth(wind, t)[0]) * (1.25 if low else 1), (float(smooth(flare, t)[0]) + swing) * (0.8 if low else 1) if strip in CLOTH else swing
                r = np.array([-back + np.cos(q) * off, 0, np.sin(q) * off])
            if bone == "root": p = p + [0, np.sin(TAU * waves * t / length) * 1.1 * min(sway, 1), 0]
            if bone == "heart" and beat: s = s * (1 + 0.16 * max(0, np.sin(TAU * beat * t / length)) ** 6)
            return p, r, np.maximum(s, 0.001)
        return f
    names = ["root", "heart", "tail", "tail_low", *CLOTH, *(n + "_low" for n in CLOTH), *HANG]
    return length, None, {n: at(n) for n in dict.fromkeys([*names, *bend, *move, *size])}


def scenes():
    H = HANG
    def keys(bone, *k, end=None): return [(0, H.get(bone, (0, 0, 0))), *k] + ([(end, H.get(bone, (0, 0, 0)))] if end else [])
    out = {}
    out["idle"] = pose(3, beat=2, bend={"chest": keys("chest", (1.5, (-10, 0, 3)), end=3), "head": keys("head", (0.9, (18, 8, -12)), (1.05, (22, -6, 12)), (2.2, (20, -4, 9)), end=3),
        "jaw": keys("jaw", (1.5, (-13, 0, 0)), end=3), "arm_r": keys("arm_r", (1.6, (21, 0, 13)), end=3), "arm_l": keys("arm_l", (1.3, (24, 0, -8)), end=3), "hand_r": keys("hand_r", (1.8, (-14, 0, 0)), end=3)})
    # comes closer: bent low, the arms dragged along like something it has forgotten
    lean = {"body": (-13, 0, 0), "chest": (-14, 0, 0), "head": (28, 0, -5)}
    out["walk"] = pose(3, beat=2, wind=[(0, (24,))], flare=[(0, (5,))], sway=1.3, bend={b: [(0, v), (1.5, np.add(v, (0, 4, 5) if b == "head" else (-3, 0, 2))), (3, v)] for b, v in lean.items()} | {
        "arm_r": [(0, (-2, 0, 10)), (0.9, (-9, 0, 14)), (2.1, (5, 0, 8)), (3, (-2, 0, 10))], "arm_l": [(0, (22, 0, -10)), (1.2, (30, 0, -7)), (2.3, (13, 0, -14)), (3, (22, 0, -10))],
        "forearm_r": [(0, (10, 0, 0)), (1.1, (4, 0, 0)), (2.3, (18, 0, 0)), (3, (10, 0, 0))], "forearm_l": [(0, (42, 0, 12)), (1.4, (54, 0, 16)), (2.5, (32, 0, 8)), (3, (42, 0, 12))],
        "hand_r": [(0, (-18, 0, 0)), (1.3, (-28, 0, 0)), (2.5, (-8, 0, 0)), (3, (-18, 0, 0))], "hand_l": [(0, (-36, 0, 0)), (1.6, (-22, 0, 0)), (2.7, (-46, 0, 0)), (3, (-36, 0, 0))]})
    # looked at: stands dead still with its head on one side, only the heart goes on
    still = {"head": (12, 0, 26), "neck": (-2, 0, 6), "arm_r": (10, 0, 4), "arm_l": (10, 0, -4), "forearm_r": (14, 0, 0), "forearm_l": (14, 0, 0), "chest": (-6, 0, 0), "body": (-2, 0, 0)}
    out["watched"] = pose(3, beat=2, sway=0.12, wind=[(0, (2,))], flare=[(0, (4,))], bend={b: [(0, v)] for b, v in still.items()})
    # draws itself up, screams, shoots forward and claws: the right hand down across, then the left
    up = {"body": (12, 0, 0), "chest": (22, 0, 0), "neck": (8, 0, 0), "head": (14, 0, 0), "jaw": (-46, 0, 0), "arm_r": (30, 0, 78), "arm_l": (30, 0, -78), "forearm_r": (30, 0, 10), "forearm_l": (30, 0, -10), "hand_r": (-30, 0, 0), "hand_l": (-30, 0, 0)}
    shake = lambda k: np.add(up["head"], (0, k, k * 0.6))
    claw = {  # from the end of the scream: right hand up, right through, left through, hanging
        "body": ((-22, -14, 0), (-36, 16, 0), (-36, -16, 0), (-30, -8, 0)), "chest": ((-6, -24, 0), (-22, 24, 0), (-22, -26, 0), (-18, -10, 0)), "neck": ((6, 0, 0), (10, 0, 0), (10, 0, 0), (6, 0, 0)), "head": ((24, 30, 8), (42, -30, -10), (42, 32, 10), (36, 10, 4)),
        "jaw": ((-42, 0, 0), (-34, 0, 0), (-42, 0, 0), (-20, 0, 0)), "arm_r": ((176, 0, 38), (58, 0, -34), (26, 0, 10), (24, 0, 8)), "forearm_r": ((58, 0, 0), (12, 0, -14), (30, 0, 0), (22, 0, 0)), "hand_r": ((-46, 0, 0), (38, 0, 0), (4, 0, 0), (-18, 0, 0)),
        "arm_l": ((24, 0, -40), (172, 0, -38), (56, 0, 34), (34, 0, 4)), "forearm_l": ((40, 0, 0), (60, 0, 0), (12, 0, 14), (28, 0, 6)), "hand_l": ((-30, 0, 0), (-46, 0, 0), (38, 0, 0), (-10, 0, 0))}
    out["charge"] = pose(2.2, wind=[(0, (6,)), (0.4, (-14,)), (0.85, (-10,)), (1, (56,)), (1.4, (48,)), (2.2, (6,))], flare=[(0, (8,)), (0.45, (34,)), (0.85, (30,)), (1, (6,)), (1.6, (6,)), (2.2, (8,))],
        bend={b: [(0, H[b]), (0.4, up[b]), *(((0.5, shake(7)), (0.58, shake(-7)), (0.66, shake(6)), (0.72, shake(-6))) if b == "head" else ()), (0.8, up[b]), *zip((0.96, 1.1, 1.3, 1.6), claw[b]), (2.2, H[b])] for b in H},
        move={"root": [(0, (0, 0, 0)), (0.4, (0, 5, 3)), (0.8, (0, 6, 4)), (0.98, (0, 2, -4)), (1.6, (0, 1, -4)), (2.2, (0, 0, 0))]}, size={"heart": [(0, (1,)), (0.45, (1.25,)), (0.85, (1.3,)), (1.1, (1.1,)), (2.2, (1,))]})
    # missed: hangs there with its ribs open
    limp = {"body": (-10, 0, 5), "chest": (16, 0, -4), "neck": (18, 0, 0), "head": (18, 12, 24), "jaw": (-30, 0, 0), "arm_r": (-14, 0, 22), "arm_l": (-20, 0, -26), "forearm_r": (10, 0, 0), "forearm_l": (6, 0, 0), "hand_r": (-10, 0, 0), "hand_l": (-10, 0, 0)}
    out["exposed"] = pose(2.4, beat=6, sway=0.6, flare=[(0, (4,)), (0.3, (22,)), (2.1, (14,)), (2.4, (8,))], bend={b: [(0, H[b]), (0.28, limp[b]), (1.1, np.add(limp[b], (-4, 0, -4))), (1.95, limp[b]), (2.4, H[b])] for b in H}
        | {"rib_r": [(0, (0, 0, 0)), (0.24, (0, -112, 0)), (0.36, (0, -98, 0)), (2, (0, -100, 0)), (2.25, (0, 0, 0))], "rib_l": [(0, (0, 0, 0)), (0.24, (0, 112, 0)), (0.36, (0, 98, 0)), (2, (0, 100, 0)), (2.25, (0, 0, 0))]},
        move={"root": [(0, (0, 0, 0)), (0.3, (0, -3, 2)), (2, (0, -2.6, 1)), (2.4, (0, 0, 0))], "heart": [(0, (0, 0, 0)), (0.35, (0, 0, -3)), (1.95, (0, 0, -3)), (2.2, (0, 0, 0))]}, size={"heart": [(0, (1,)), (0.35, (1.15,)), (1.95, (1.15,)), (2.2, (1,))]})
    # the light is torn out and drops; what it held together blows away from below
    gone = {n: [(0, (1,)), (a, (1,)), (a + 0.45, (0.001,))] for n, a in {**{f"strip_{i}": 0.55 + (i * 3 % 8) * 0.06 for i in range(8)}, "tail": 0.5, "arm_r": 0.95, "arm_l": 0.85, "waist": 0.8, "rib_r": 1.05, "rib_l": 1.1, "torso": 1.15, "head": 1.3}.items()}
    drift = {n: [(0, (0, 0, 0)), (k[1][0], (0, 0, 0)), (k[2][0], (((i * 5) % 7 - 3) * 1.6, 7, 6))] for i, (n, k) in enumerate(gone.items())}
    out["death"] = pose(2.2, wind=[(0, (6,)), (0.25, (-20,)), (0.9, (46,))], flare=[(0, (8,)), (0.25, (44,)), (0.9, (20,))], bend={b: [(0, H[b]), (0.22, up[b]), (0.5, up[b]), (1.1, limp[b])] for b in H} | {"heart": [(0, (0, 0, 0)), (0.5, (0, 0, 0)), (1.3, (70, 200, 20))]},
        move=drift | {"heart": [(0, (0, 0, 0)), (0.3, (0, 1, -4)), (0.6, (0, 2, -5)), (0.95, (0, -14, -6)), (1.12, (0, -25.5, -6)), (1.24, (0, -23, -6.4)), (1.36, (0, -25.5, -6.6))]},
        size=gone | {"heart": [(0, (1,)), (0.3, (1.35,)), (0.6, (1.1,)), (1.9, (1,)), (2.2, (0.001,))]})
    # gathers out of the mist: the light first
    late = {**{f"strip_{i}": 0.35 + (i * 3 % 8) * 0.05 for i in range(8)}, "tail": 0.3, "arm_r": 0.7, "arm_l": 0.62, "waist": 0.35, "torso": 0.3, "rib_r": 0.3, "rib_l": 0.3, "head": 0.75}
    out["spawn"] = pose(1.6, sway=0.8, wind=[(0, (40,)), (1.6, (6,))], flare=[(0, (50,)), (1.1, (4,)), (1.6, (8,))], bend={"body": [(0, (-34, 40, 0)), (1, (-24, 8, 0)), (1.6, H["body"])], "head": [(0, (-20, 0, 0)), (1.1, (-16, 0, 0)), (1.6, H["head"])]},
        size={n: [(0, (0.001,)), (a, (0.001,)), (a + 0.45, (1,))] for n, a in late.items()} | {"heart": [(0, (0.001,)), (0.3, (1.5,)), (1, (1,))]})
    return {n: (l, n in ("idle", "walk", "watched"), b) for n, (l, _, b) in out.items()}


VIEW = dict(size=(400, 460), zoom=8.6, look=(0, 24, -2))

if __name__ == "__main__":
    model()
    E.animate(NAME, scenes())
    size = (520, 720)
    with ProcessPoolExecutor() as pool:
        shots = list(pool.map(BM.frame, [(f"{NAME}:idle", 0, y, size, 13.5, (0, 24, 0)) for y in (-25, 40, 200)] + [(f"{NAME}:exposed", 1, -12, size, 13.5, (0, 24, 0)), (f"{NAME}:idle", 0, -10, size, 34, (0, 33, 0))]))
        im = Image.new("RGB", (size[0] * len(shots), size[1]))
        for i, s in enumerate(shots): im.paste(s, (i * size[0], 0))
        im.save(B.HERE / "frozen_wraith_preview.png")
        for s in sys.argv[1:] or ("spawn", "idle", "walk", "watched", "charge", "exposed", "death"): s == "none" or BM.gif(pool, f"{NAME}:{s}", f"wraith_{s}", **VIEW | (dict(size=(560, 520), zoom=8, look=(0, 25, -4)) if s in ("charge", "walk", "death") else {}))
