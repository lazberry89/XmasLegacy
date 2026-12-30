"""Concept art of the frost-antlered stag, the second candidate for the boss before Frozen. Usage: python stag.py [pose ...]"""
import sys

import numpy as np

from concept import COLD, Keeper, aim, check, joint, lineup, picture, sheet
from shot import turn

POSE = {  # feet: fore right, fore left, hind right, hind left. x is mirrored for the left
    "idle": dict(at=(0, 31, 0), body=(3, 0, 0), neck=(0, 48, -23), head=(-14, 10, 4), feet=((5, 0, -11), (5, 0, -7), (5.4, 0, 15), (5.4, 0, 10))),
    "charge": dict(at=(0, 28, 0), body=(-9, 0, 0), neck=(0, 28, -28), head=(-62, 6, 0), feet=((5, 10, -25), (5, 4, -17), (5.4, 0, 30), (5.4, 5, 25))),
    "rage": dict(at=(0, 33, 2), body=(16, 0, 0), neck=(-2, 56, -17), head=(6, 14, -8), feet=((5.5, 15, -20), (5, 0, -8), (6, 0, 14), (6.4, 0, 8))),
}


def antler(k, s, broken):
    """A dead pale tree: one beam that forks again and again. Broken, the left one goes on in ice."""
    rng = np.random.default_rng(7 if s > 0 else 11)
    head = k.at["head"]
    tips = []

    def branch(p, q, w, mat, depth):
        a, b = ((head @ np.append(np.array(v) * (s, 1, 1), 1))[:3] for v in (p, q))
        k.at["twig"] = aim(a, b)
        l = np.linalg.norm(b - a)
        k.cube("twig", mat, (-w / 2, -l - w * 0.3, -w / 2), (w / 2, w * 0.3, w / 2))
        if mat == "log" and depth < 2:  # snow lies along the upper side
            k.at["lie"] = np.eye(4)
            k.at["lie"][:3, 3] = (a + b) / 2
            k.cube("lie", "snow", (-w * 0.55, w * 0.35, -w * 0.55), (w * 0.55, w * 0.75, w * 0.55))
        return b

    def tine(p, way, length, w, mat, depth):
        p, way = np.array(p, float), np.array(way, float) / np.linalg.norm(way)
        for i in range(2):
            q = p + way * length / 2
            end = branch(p, q, w * (1 - 0.25 * i), mat, depth)
            p, way = q, way + (rng.random(3) - 0.5) * 0.5 + (0, 0.22, 0)
            way /= np.linalg.norm(way)
            if depth < 2: tine(p, way + (rng.random(3) - (0.35, 0.2, 0.5)) * 1.5, length * 0.55, w * 0.55, mat, depth + 1)
        tips.append((end, mat))

    beam = [(2, 4, 1), (6, 9, 5), (12.5, 14, 8), (18, 21, 7), (20, 29, 3), (18, 37, -2)]
    for i, (p, q) in enumerate(zip(beam, beam[1:])):
        ice = broken and s < 0 and i >= 2
        mat = "ice" if ice else "log"
        branch(p, q, 3.6 - i * 0.45 + ice * 0.5, mat, 0)
        tine(q, ((0.15, 0.7, -1), (0.6, 0.9, -0.5), (0.9, 0.7, 0.1), (0.3, 1, -0.6), (-0.4, 1, -0.4))[i], (11, 10, 11, 10, 8)[i] * (1.35 if ice else 1), 2.1, mat, 1)
        if ice and i == 2:
            for a in range(6): tine(p, (np.sin(a), np.cos(a), np.sin(a * 2)), 4, 1.6, "glow", 2)
    for i, (p, mat) in enumerate(tips):  # icicles, and red cloth torn from those it carried off
        k.at["hang"] = np.eye(4)
        k.at["hang"][:3, 3] = p
        if mat == "log" and i % 3 == 0: k.cube("hang", "ribbon:rag", (-0.8, -9 - i % 5, -0.12), (0.8, 0.3, 0.12), (6, i * 40, 5), (0, 0, 0))
        elif i % 3 == 1: k.spike("hang", (0, 0, 0), -(2.5 + i % 4), 1)


def stag(name, broken=False):
    q, k = POSE[name], Keeper()
    c = k.cube
    k.bone("trunk", "root", q["at"], q["body"])
    t = "trunk"
    # chest cage with the cold inside showing between the ribs, a starved belly, hips
    c(t, "hide", (-3.6, 4.4, -13), (3.6, 7, 4)), c(t, "hide", (-3.2, 2, 3), (3.2, 6.4, 11)), c(t, "hide", (-5.4, -2, 9), (5.4, 7.2, 17)), c(t, "hide", (-3, -5.5, -14), (3, 4, -9.5)), c(t, "hide", (-2.4, -6.6, -12), (2.4, -4.6, 0))
    c(t, "glow" if broken else "ice", (-3.2, -3.4, -8.4), (3.2, 4, 2.4))
    for z in range(-5, 7):
        c(t, "bone", (-0.6, 6.4, z * 2.6 - 0.6), (0.6, 8.6 + (z % 2) * 0.7, z * 2.6 + 0.9), (-18, 0, 0))
    for s in (1, -1):
        for i in range(6):
            z, l = -9 + i * 2.5, (8.6, 9.2, 9, 8, 6.4, 4.6)[i]
            c(t, "bone", (s * 4.5, 4.6 - l * 0.66, z), (s * 5.7, 5.4, z + 1.2), (-9, 0, s * 4)), c(t, "bone", (s * 2, 3.6 - l, z - 0.4), (s * 5, 4.8 - l, z + 0.6), (-9, 0, s * 28))
        c(t, "hide", (s * 3.4, -3, -14), (s * 6.4, 6, -9.8), (0, 0, s * 4)), c(t, "hide", (s * 3.4, -4, 10.5), (s * 7, 6, 16.4), (0, 0, s * 5))
        for z, l in ((-11, 6), (-6, 4), (11, 5)): k.spike(t, (s * 4.4, 6, z), l, 1.8, (18, 0, -s * 32))
    for i in range(9): c(t, "fur" if i % 2 else "snow", (-4.6 + i % 3, 6.6, -13 + i * 3.1), (4.2 - i % 2, 8 - i * 0.08, -9.4 + i * 3.1), (0, i * 7, (i % 3 - 1) * 5))
    for i in range(5): c(t, "fur:rag", (-1.8 + i * 0.2, 1 - i * 1.2, 16.6 + i * 0.7), (1.8 - i * 0.2, 6.6 - i * 1.2, 17.6 + i * 0.7), (-18, 0, 0))
    # neck: thick mane that hangs in frozen tufts
    chest = (k.at[t] @ (0, 3, -12, 1))[:3]
    neck = np.array(q["neck"], float)
    k.at["neck"] = aim(neck, chest)
    l = np.linalg.norm(neck - chest)
    c("neck", "hide", (-2.8, -l - 3, -3.4), (2.8, 1, 3.4))
    for i in range(18):
        a, y = i * 137.5, -l * (i + 1) / 18
        k.at["tuft"] = k.at["neck"] @ turn((0, a, 0), (0, 0, 0))
        c("tuft", "fur:rag" if i % 3 else "ice", (-1.9, y - 6 - i * 0.12, 2.8), (1.9, y + 1.5, 3.9), (-14 - i % 3 * 5, 0, 0), (0, y, 3))
    # head: a bare skull
    k.at["head"] = np.eye(4) @ turn(q["head"], (0, 0, 0))
    k.at["head"][:3, 3] = neck
    h = "head"
    c(h, "bone", (-3, -1.4, -4.4), (3, 4.6, 3)), c(h, "bone", (-2.2, -0.6, -10), (2.2, 3, -4)), c(h, "bone", (-1.7, -0.8, -14.4), (1.7, 1.8, -9.6)), c(h, "bone", (-1.3, 2.4, -12), (1.3, 3.4, -3.4), (-7, 0, 0))
    c(h, "socket", (-1.2, 0.2, -14.7), (1.2, 1.6, -13.6)), c(h, "bone", (-1.6, -3 - broken * 1.6, -12.6), (1.6, -1.6 - broken * 1.6, -3), (6 + broken * 9, 0, 0), (0, -1, -3))
    for x in (-1.4, -0.5, 0.5, 1.4): c(h, "bone", (x - 0.3, -1.6, -13.8 + abs(x)), (x + 0.3, -0.6, -13.2 + abs(x)))
    for s in (1, -1):
        c(h, "socket", (s * 2.2, 0.8, -4.7), (s * 3.25, 3.4, -1.6)), c(h, "glow", (s * 2.7, 1.5, -4.2), (s * 3.4, 2.7, -2.7)), c(h, "bone", (s * 2.2, 3.2, -5), (s * 3.6, 4.2, -1.2), (0, 0, s * -8)), c(h, "hide", (s * 3, 2.4, 0.4), (s * 7.6, 4, 1.8), (0, s * 20, s * -14))
        if broken: c(h, "glow", (s * 3, -1, -3.6), (s * 3.3, 1.6, -3.1))
        antler(k, s, broken)
    for i in range(5): k.at["beard"] = np.eye(4); k.at["beard"][:3, 3] = (k.at[h] @ (0, -1.6, -3 - i * 2, 1))[:3]; k.spike("beard", (0, 0, 0), -(7 - i), 1.7 - i * 0.15)
    # legs
    for i, foot in enumerate(q["feet"]):
        s, hind = (1, -1)[i % 2], i > 1
        foot = np.array(foot, float) * (s, 1, 1)
        top = (k.at[t] @ (s * 5.4, -1 if hind else -2, 12.5 if hind else -11, 1))[:3]
        lift = foot[1] > 2
        hock = foot + ((0, 10.5, 5.5) if hind else (0, 4.5, 2.4 if lift else 0.6))
        knee, hock = joint(top, hock, 12.5 if hind else 14, 12.5 if hind else 13.5, (s * 0.15, 0, -1))
        foot = hock + (foot - hock) / np.linalg.norm(foot - hock) * (11.6 if hind else 4.6)
        for n, (p, r, w, mat) in enumerate(((top, knee, 5 if hind else 4.2, "hide"), (knee, hock, 2.9, "hide"), (hock, foot, 2.2, "bone"))):
            k.at["leg"] = aim(p, r)
            d = np.linalg.norm(r - p)
            half = 0.5 if n == 0 else 1  # the thigh narrows towards the knee
            c("leg", mat, (-w / 2, -d * half - 0.6, -w / 2), (w / 2, 1.2, w / 2)), c("leg", mat, (-w * 0.36, -d - 0.6, -w * 0.36), (w * 0.36, 0, w * 0.36)), c("leg", "ice" if n else "hide", (-w * (0.62 if n else 0.44), -d - 0.9, -w * (0.62 if n else 0.44)), (w * (0.62 if n else 0.44), -d + 1, w * (0.62 if n else 0.44)))
            if n == 1:
                for a in (0, 120, 240): c("leg", "fur:rag", (-1.4, -d * 0.95, w / 2), (1.4, -d * 0.3, w / 2 + 0.6), (0, a, 0), (0, 0, 0))
        k.at["hoof"] = np.eye(4) @ turn((35 if lift else 0, 0, 0), (0, 0, 0))
        k.at["hoof"][:3, 3] = foot
        for x in (-1, 1): c("hoof", "socket", (x * 0.1, -0.2, -2.8), (x * 2, 2.4, 1.4)), c("hoof", "ice", (x * 0.2, -0.1, -3.2), (x * 1.7, 0.9, -2))
    if name == "charge":  # the pillar he runs his antlers into
        k.at["pillar"] = np.eye(4)
        k.at["pillar"][:3, 3] = (0, 0, -69)
        for i in range(7): k.spike("pillar", (np.cos(i * 2.4) * (i and 5.5), 0, np.sin(i * 2.4) * (i and 5)), (52, 36, 30, 25, 22, 17, 13)[i], (13, 9, 8, 8, 7, 6, 5)[i], (np.sin(i * 2.4) * i * 3, 0, -np.cos(i * 2.4) * i * 3), "ice", 5)
        for f in (6, 20, 32):  # snow thrown up behind
            for i in range(9):
                k.at["dust"] = np.eye(4) @ turn((i * 31, i * 47, 0), (0, 0, 0))
                k.at["dust"][:3, 3] = (np.sin(i * 2.1) * (5 + f * 0.2), 1 + (i * 5 % 7) * f * 0.045, f + i * 1.7)
                e = 0.6 + i % 3 * 0.5
                c("dust", "snow", (-e, -e, -e), (e, e, e))
    return k.out, k.at["head"][:3, 3], COLD if broken else (110, 150, 190)


PANELS = [
    ((0, 0), "", (picture, (stag, "idle", False, -38, 6, (1100, 1640), 14, (5, 43, -8), 2))),
    ((1110, 0), "돌진: 얼음 기둥으로 유도하면 뿔이 박힌다", (picture, (stag, "charge", False, -68, 8, (740, 815), 6.4, (0, 33, -20), 2))),
    ((1860, 0), "2페이즈: 부러진 뿔이 얼음으로 다시 자란다", (picture, (stag, "rage", True, -34, 5, (740, 815), 6.9, (0, 51, -4), 2))),
    ((1110, 825), "크기 비교: 유저, 사슴, 프로즌", (lineup, (stag, 0.8, (940, 815), 7.2, (-8, 32, 0)))),
    ((2060, 825), "얼굴: 살이 없는 두개골", (picture, (stag, "idle", False, -30, 3, (540, 815), 20, (0, 51, -26), 1))),
]

if __name__ == "__main__":
    if not sys.argv[1:]: sys.exit(sheet(PANELS, "서리뿔 사슴", "stag.png"))
    check(stag, sys.argv[1:])
