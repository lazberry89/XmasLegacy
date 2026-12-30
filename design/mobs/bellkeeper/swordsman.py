"""Concept art of the frost swordsman, the fourth candidate for the boss before Frozen. Usage: python swordsman.py [pose ...]"""
import sys

import numpy as np

from concept import B, COLD, Keeper, aim, check, joint, lineup, picture, sheet
from shot import turn

POSE = {  # hands, where the blade points, hips, feet (right, left), wind that carries scarf and coat
    "idle": dict(r=(14, 23, -5), l=(-8.5, 29, -5), blade=(0.55, -0.42, 0.45), hip=(0, 27, 0), chest=(-4, -10, 0), head=(-2, 12, 4), feet=((4.6, 0, -4), (-4.6, 0, 3)), wind=(-0.75, 0.1, 0.65)),
    "slash": dict(r=(19, 27, -13), l=(-15, 25, 6), blade=(0.9, 0.12, 0.42), hip=(0, 15.5, 0), chest=(-30, -34, 4), head=(16, 28, 0), feet=((6, 0, -17), (-7, 0, 17)), wind=(-0.5, 0.15, 1)),
    "rage": dict(r=(17, 42, -7), l=(-15, 35, -13), blade=(0.35, 0.9, 0.2), hip=(0, 25.5, 0), chest=(-8, 14, 0), head=(-4, -16, -5), feet=((7, 0, -5), (-7, 0, 5)), wind=(-0.8, 0.35, 0.6)),
}


def sword(k, bone, ice=False, length=46, grip="ribbon"):
    """Grip at the origin, blade along +y with a slight curve."""
    c = k.cube
    c(bone, grip, (-0.7, -8, -0.9), (0.7, 3, 0.9)), c(bone, "trim", (-0.9, -9, -1.1), (0.9, -7.8, 1.1))
    for y in range(-7, 3, 2): c(bone, "trim", (-0.8, y, -1), (0.8, y + 0.6, 1))
    c(bone, "trim", (-1, 3, -2.8), (1, 4, 2.8)), c(bone, "bronze", (-1.2, 2.6, -1.8), (1.2, 4.4, 1.8))
    n = 9
    for i in range(n):
        y, d = 4 + (length - 4) * i / n, (length - 4) / n
        z = 2.6 * (i / n) ** 2
        w = 1.35 if i < n - 1 else 0.85
        c(bone, "ice" if ice else "steel", (-0.42, y, z - w * 0.7), (0.42, y + d + 0.2, z + w))
        c(bone, "glow" if ice or i > 4 else "trim", (-0.24, y, z - w - 0.35), (0.24, y + d + 0.2, z - w * 0.6))
        if ice and i in (2, 4, 6): k.spike(bone, (0, y, z + w * 0.8), 4.5, 1.3, (52, 0, 0))


def flow(k, p, way, wind, n, length, width, mat, roll, bend=0.32, last=True, wave=0.12):
    """Cloth as a chain of flat pieces that turns from `way` into the wind."""
    p, way = np.array(p, float), np.array(way, float) / np.linalg.norm(way)
    for i in range(n):
        w = width * (1 - 0.35 * i / n) / 2
        q = p + way * length / n
        k.at["flow"] = aim(p, q, roll)
        l = length / n
        k.cube("flow", mat + (":rag" if last and i == n - 1 else ""), (-w, -l * (1.25 if i == n - 1 else 1.04), -0.2), (w, 0.2, 0.2))
        p, way = q, way * (1 - bend) + np.array(wind) * bend + (0, wave * np.sin(i * 1.5 + roll), 0)
        way /= np.linalg.norm(way)


def crescent(r, start, end, tilt, y, at=(0, 0)):
    """The path of a blade as a disc of light, seen from both sides."""
    n = 300
    v, u = np.mgrid[0:n, 0:n]
    x, z = (u + .5) / n * 2 - 1, (v + .5) / n * 2 - 1
    d, a = np.hypot(x, z), np.degrees(np.arctan2(x, -z))  # 0 is the front, + the right hand
    t = np.clip((a - start) / (end - start), 0, 1)
    inner = 0.97 - 0.5 * np.sin(np.pi * t ** 0.75)
    inside = (a > start) & (a < end) & (d < 0.97) & (d > inner)
    edge = np.clip((d - inner) / np.maximum(0.97 - inner, 0.01), 0, 1)
    alpha = inside * (0.25 + 0.75 * edge ** 1.6) * (0.55 + 0.45 * t) * 250
    pic = np.concatenate([B.R["glow"][np.clip((edge * 4).astype(int), 0, 3)], alpha[..., None]], -1)
    m = turn(tilt, (0, 0, 0))
    pts = [(m @ np.array((*p, 1)))[:3] + (at[0], y, at[1]) for p in ((-r, 0, -r), (r, 0, -r), (-r, 0, r))]
    return [(pts, pic, 15, "wave"), ([pts[2], pts[2] + pts[1] - pts[0], pts[0]], pic[::-1], 15, "wave")]


def swordsman(name, broken=False):
    q, k = POSE[name], Keeper()
    c, wind = k.cube, np.array(q["wind"])
    # legs: wide trousers bound at the shin, greaves
    hip = np.array(q["hip"], float)
    for s, foot in zip((1, -1), q["feet"]):
        top, foot = hip + (s * 2.8, 0, 0), np.array(foot, float)
        knee, ankle = joint(top, foot + (0, 2, 0), 13.8, 13.2, (s * 0.35, 0, -1))
        k.at["thigh"], k.at["shin"] = aim(top, knee), aim(knee, ankle)
        a, b = np.linalg.norm(knee - top), np.linalg.norm(ankle - knee)
        c("thigh", "robe", (-2.7, -a - 0.8, -2.8), (2.7, 1.5, 2.8)), c("thigh", "steel", (s * 1.4, -a * 0.75, -3.1), (s * 3.3, 0, 2.6)), c("thigh", "trim", (s * 1.3, -a * 0.8, -3.2), (s * 3.4, -a * 0.7, 2.7))
        c("shin", "robe", (-2.5, -b * 0.5, -2.4), (2.5, 0.6, 2.7)), c("shin", "wrap", (-1.8, -b, -1.8), (1.8, 0, 1.9)), c("shin", "steel", (-1.9, -b + 0.6, -2.6), (1.9, -0.8, -1.4)), c("shin", "trim", (-1.4, -1.8, -3), (1.4, 1.4, -1.8))
        k.at["foot"] = np.eye(4) @ turn((0, -s * 12, 0), (0, 0, 0))
        k.at["foot"][:3, 3] = ankle - (0, 2, 0)
        c("foot", "socket", (-1.9, 0, -4.6), (1.9, 2.2, 2.2)), c("foot", "wrap", (-2, 1.4, -2), (2, 3, 2.3)), c("foot", "ice", (-1.6, 1.9, -4.2), (0.8, 2.6, -2))
    k.bone("hips", "root", hip, (0, q["chest"][1] * 0.4, 0))
    k.bone("chest", "root", hip + (0, 2, 0), q["chest"])
    h, b = "hips", "chest"
    c(h, "robe", (-4.6, -1.6, -3), (4.6, 3, 3)), c(h, "ribbon", (-4.9, 1, -3.4), (4.9, 3.4, 3.4)), c(h, "wrap", (-5, 1.8, -3.6), (5, 2.5, 3.6)), c(h, "trim", (-1.3, 0.8, -4), (1.3, 3.6, -3.2)), c(h, "glow", (-0.5, 1.6, -4.2), (0.5, 2.8, -3.8))
    for s in (1, -1):  # knotted cord and scales over the hips
        for i in range(3): c(h, "steel", (s * 2, -1.8 - i * 2, -3.9 + i * 0.1), (s * 5.4, 0.8 - i * 2, -3.1 + i * 0.1), (6, 0, s * 5)), c(h, "trim", (s * 2, -1.9 - i * 2, -4 + i * 0.1), (s * 5.4, -1.4 - i * 2, -3.2 + i * 0.1), (6, 0, s * 5))
    # torso: crossed collar over a breastplate, wide shoulders, narrow waist
    c(b, "robe", (-4.4, -1, -2.8), (4.4, 6, 2.8)), c(b, "robe", (-6.2, 4.6, -3.2), (6.2, 12.4, 3.4)), c(b, "steel", (-4.9, 4.2, -3.8), (4.9, 10.4, -2.8)), c(b, "steel", (-3.8, 1, -3.5), (3.8, 4.6, -2.6)), c(b, "trim", (-4.5, 4, -4), (4.5, 4.7, -3))
    c(b, "velvet", (-5.2, 4, -4.2), (-3.2, 13, -3), (0, 0, -24)), c(b, "robe", (3, 4, -4.3), (5, 13, -3.1), (0, 0, 24)), c(b, "ribbon", (-0.8, -1, -4.1), (0.8, 12.4, -3.4), (0, 0, 33), (0, 6, -3.8))
    c(b, "glow" if broken else "ice", (0.6, 6.4, -4.3), (3.2, 9, -3.4), (0, 0, 40))
    for i in range(4): k.spike(b, (-1 + i * 1.5, 5.8 + i % 2 * 2.8, -3.6), 2.6 + i % 3, 0.9, (-70, 0, i * 25 - 40))
    # coat tails, longer behind
    for i in range(11):
        a = np.radians(-128 + i * 25.6)
        out = np.array((np.sin(a), 0, np.cos(a)))
        base = hip + out * (4.6, 0, 3.2) + (0, 1.6, 0)
        back = np.cos(a) > 0.2
        flow(k, base, (out[0] * 0.45, -1, out[2] * 0.45), wind + (out[0] * 0.5, -0.75, out[2] * 0.3), 4, (24 if back else 19) - i % 3 * 1.5, 3.6, "robe", a, 0.3)
        if back: flow(k, base - out * 0.7, (out[0] * 0.35, -1, out[2] * 0.35), wind + (out[0] * 0.4, -0.95, out[2] * 0.3), 4, 20, 3.4, "velvet", a, 0.26)
    # arms: one side in armour, the other bare and bandaged
    for S, s in (("r", 1), ("l", -1)):
        k.limb(S, (s * 6.8, 10.6, 0), q[S], 10, 10.4, (s, -0.6, 0.7))
        a, f, g = "arm_" + S, "fore_" + S, "hand_" + S
        cold = broken and s > 0
        if cold:
            c(a, "ice", (-1.9, -10.6, -1.9), (1.9, 1, 1.9)), c(f, "ice", (-1.7, -10, -1.7), (1.7, 0.8, 1.7)), c(f, "glow", (-0.7, -9.6, -1.95), (0.7, -1, 1.95)), c(g, "ice", (-1.7, -1.8, -1.7), (1.7, 1.4, 1.7))
            for i in range(5): k.spike(a if i < 2 else f, (0.6, -3 - i * 3 % 8, 1), 5 + i % 3 * 1.6, 1.7, (58, 0, -30 + i * 17))
        else:
            c(a, "robe", (-2.2, -10, -2.2), (2.2, 1, 2.2)), c(a, "robe:rag", (-2.8, -12.5, -2.7), (2.8, -4, 2.7)), c(f, "wrap", (-1.5, -10, -1.5), (1.5, 0.4, 1.5)), c(f, "steel", (-1.9, -8.6, -2), (1.9, -2.4, -0.6)), c(f, "trim", (-2, -3.2, -2.1), (2, -2.2, 1.7)), c(g, "socket", (-1.4, -1.6, -1.5), (1.4, 1.2, 1.5))
            for i in range(4): c(g, "wrap", (-1.6, -1.5 + i * 0.8, -1.8), (1.5, -0.9 + i * 0.8, -0.9))
        if s > 0:  # great shoulder plate in overlapping scales
            for i in range(4): c(b, "steel", (5 + i * 1.3, 11.6 - i * 1.7, -3.8), (10 + i * 0.9, 13 - i * 1.7, 3.8), (0, 0, -20 - i * 7)), c(b, "trim", (9.4 + i * 0.9, 11 - i * 1.9, -3.9), (10.3 + i * 0.9, 12.4 - i * 1.9, 3.9), (0, 0, -20 - i * 7))
            for z in (-2, 0.4, 2.6): k.spike(b, (8.4, 12.4, z), 6.5 - abs(z) - (z < 0), 1.8, (z * 8, 0, -30))
        else: c(b, "fur", (-9, 9.6, -3.4), (-4.4, 13.2, 3.6), (0, 0, 14))
    # head: white hair tied high, cloth over the mouth, eyes under the brim
    k.bone("head", "chest", (0, 13, -0.6), q["head"])
    d = "head"
    c(d, "robe", (-1.8, -2, -1.6), (1.8, 1.4, 1.8)), c(d, "flesh", (-2.9, 0.6, -3), (2.9, 7.4, 2.8)), c(d, "ribbon", (-3.1, -0.2, -3.3), (3.1, 3.4, 3)), c(d, "ribbon", (-0.9, 1.6, -3.9), (0.9, 3.9, -3))
    c(d, "socket", (-2.8, 4.1, -3.2), (2.8, 5.6, -2.7)), c(d, "hair", (-3.3, 5.8, -3.4), (3.3, 8.6, 3.3)), c(d, "hair", (-3.4, 0.8, 0), (3.4, 7, 3.4))
    for s in (1, -1):
        c(d, "glow", (s * 0.7, 4.5, -3.45), (s * 2.1, 5.2, -3), (0, 0, s * 12)), c(d, "hair", (s * 2.6, -1.6 - (s > 0), -3.5), (s * 3.7, 7, -2), (0, 0, s * 3)), c(d, "hair", (s * 0.9, 5.2 + (s > 0) * 0.5, -3.9), (s * 2.8, 7.8, -3.2), (0, 0, s * 20))
    if broken: c(d, "glow", (1, 3.4, -3.5), (1.5, 8, -3.1), (0, 0, -8)), c(d, "ice", (1.8, 2, -3.6), (3.5, 6.8, 1)), [k.spike(d, (3, 3 + i * 1.6, -1 + i), 4.5 + i, 1.4, (20 * i - 10, 0, -58 + i * 14)) for i in range(3)]
    tie = (k.at[d] @ (0, 7.4, 3.4, 1))[:3]
    for i in range(5): flow(k, tie + ((i - 2) * 0.8, -abs(i - 2) * 0.5, 0), (0.1 * (i - 2), -0.5, 1), wind + (0, -0.35 + i * 0.05, 0), 6, 24 - i % 3 * 4, 1.9, "hair", 0.4, 0.3)
    if not broken:  # hat of split bamboo, one bite cut out of the brim
        m = 20
        for ring, (r0, r1, y0, y1) in enumerate(((6.4, 10.2, 7.6, 6.2), (3.2, 6.6, 9.8, 7.5), (0, 3.4, 12.6, 9.6))):
            slope, run = np.degrees(np.arctan2(y0 - y1, r1 - r0)), np.hypot(y0 - y1, r1 - r0)
            for i in range(m):
                if ring == 0 and i in (8, 13): continue
                cut = 1.6 if ring == 0 and i % 5 == 1 else 0
                w = r1 * np.tan(np.pi / m) + 0.12
                k.at["brim"] = k.at[d] @ turn((9, 0, -5), (0, 7, 0)) @ turn((0, i * 360 / m, 0), (0, 0, 0)) @ turn((slope, 0, 0), (0, y0 + 0.8, r0))
                c("brim", "tile" if (i + ring) % 4 else "wood", (-w, y0 + 0.3, r0), (w, y0 + 0.9, r0 + run - cut))
                if ring == 2 or (i * 7 + ring * 3) % 5 < 2: c("brim", "snow", (-w * 0.95, y0 + 0.85, r0), (w * 0.95, y0 + 1.5, r0 + run * (0.55 + i % 3 * 0.15)))
                if ring == 0 and i % 3 == 0: k.at["drip"] = np.eye(4); k.at["drip"][:3, 3] = (k.at["brim"] @ (0, y0 + 0.4, r0 + run - 0.5 - cut, 1))[:3]; k.spike("drip", (0, 0, 0), -(1.6 + i % 4 * 0.7), 0.7)
        for s in (1, -1): c(d, "ribbon", (s * 3.3, -1, -1.4), (s * 3.7, 8, -0.8))
    # the red scarf
    c(b, "ribbon", (-4, 11.4, -3.8), (4, 14.2, 3.6)), c(b, "ribbon", (-4.4, 12.6, -3), (4.2, 15, 3.9), (8, 0, 5))
    knot = (k.at[b] @ (-3, 13, 3, 1))[:3]
    for i, l in enumerate((46, 36)): flow(k, knot - (0, i * 1.5, 0), (-0.4, 0.15 - i * 0.4, 1), wind + (0, 0.12 - i * 0.3, i * 0.3), 16 - i * 3, l, 4.4 - i, "ribbon", 0.2 + i * 1.3, 0.3, wave=0.34)
    # sword, and its sheath at the left hip
    hand = k.at["hand_r"][:3, 3]
    k.at["sword"] = aim(hand, hand - np.array(q["blade"]), 1.75)
    sword(k, "sword", broken)
    if broken: k.spike("sword", (0, 44, 2.4), 9, 2)
    mouth = (k.at[h] @ (-6, 1.6, -4, 1))[:3]
    k.at["sheath"] = aim(mouth, mouth + k.at[h][:3, :3] @ np.array((-0.25, -0.42, 1.0)))
    c("sheath", "socket", (-0.9, -34, -1.6), (0.9, 2, 1.6)), c("sheath", "trim", (-1.1, -0.6, -1.8), (1.1, 2.2, 1.8)), c("sheath", "trim", (-1.1, -36, -1.8), (1.1, -32, 1.8)), c("sheath", "ribbon", (-1.2, -9, -1.9), (1.2, -6.6, 1.9)), c("sheath", "ice", (-1.1, -28, -1.8), (1.1, -20, 0.6))
    if name == "idle":  # the blades of everyone who failed his test
        for i, (x, z, rot, l) in enumerate(((15, 24, (8, 40, -14), 30), (-20, 17, (-10, 10, 12), 34), (30, -4, (12, 80, 10), 22), (-28, 2, (4, -30, -16), 26), (9, 24, (-6, 0, 7), 32))):
            k.at["grave"] = np.eye(4) @ turn(np.add(rot, (180, 0, 0)), (0, 0, 0))
            k.at["grave"][:3, 3] = (x, l - 5, z)
            sword(k, "grave", False, l, ("wrap", "cloth", "log")[i % 3])
            k.at["mound"] = np.eye(4)
            k.at["mound"][:3, 3] = (k.at["grave"] @ (0, l - 5, 1.5, 1))[:3] * (1, 0, 1)
            for a in (0, 45): c("mound", "snow", (-2.4, 0, -2.4), (2.4, 0.9, 2.4), (0, a, 0))
            k.spike("mound", (1.4, 0, -1), 4, 1.5, (0, 0, -18))
            if i % 2 == 0: flow(k, (x, l - 3, z), (-0.6, -0.6, 0.3), wind, 5, 11, 1.8, "ribbon", 0.2)
    if name == "slash":
        k.out += crescent(52, -110, 76, (-20, 0, 9), 27, (4, -8))
        for i in range(14):  # ice bursts along the cut
            a = np.radians(-95 + i * 11)
            k.at["burst"] = np.eye(4)
            k.at["burst"][:3, 3] = (4 + np.sin(a) * 50, 0, -8 - np.cos(a) * 50)
            k.spike("burst", (0, 0, 0), 4 + i * 0.55 + i % 3 * 2, 2.6, (-np.cos(a) * 28, 0, -np.sin(a) * 28))
    if broken:  # seven blades of ice open behind him like a wing
        for i in range(7):
            a = np.radians(-72 + i * 24)
            way = np.array((np.sin(a), np.cos(a), 0.12))
            at = hip + (0, 14, 11) + way * (17 + (i % 2) * 3)
            k.at["wing"] = aim(at, at - way, 1.57)
            sword(k, "wing", True, 27)
    return k.out, (0, 0, 0) if broken else (2, 0, -12), COLD if broken else (120, 150, 185)


PANELS = [
    ((0, 0), "", (picture, (swordsman, "idle", False, -24, 6, (1100, 1640), 15.6, (0, 34, 0), 2))),
    ((1110, 0), "발도: 자세를 낮춘 뒤 한 번에 벤다", (picture, (swordsman, "slash", False, -20, 16, (740, 815), 5.8, (5, 25, -8), 2))),
    ((1860, 0), "2페이즈: 삿갓이 갈라지고 얼음 검이 열린다", (picture, (swordsman, "rage", True, -14, 4, (740, 815), 6.8, (0, 45, 0), 2))),
    ((1110, 825), "크기 비교: 유저, 검객, 프로즌", (lineup, (swordsman, 0.8, (940, 815), 7.2, (-8, 32, 0)))),
    ((2060, 825), "얼굴: 삿갓 아래의 눈", (picture, (swordsman, "idle", False, -14, -4, (540, 815), 30, (0, 48, -4), 1))),
]

if __name__ == "__main__":
    if not sys.argv[1:]: sys.exit(sheet(PANELS, "서리 검객", "swordsman.png"))
    check(swordsman, sys.argv[1:])
