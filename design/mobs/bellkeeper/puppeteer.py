"""Concept art of the ice puppeteer, the third candidate for the boss before Frozen. Usage: python puppeteer.py [pose ...]"""
import sys

import numpy as np

from concept import COLD, MAN, Keeper, aim, check, joint, lineup, picture, sheet
from shot import turn

POSE = {  # hands: upper right, upper left, lower right, lower left. puppets: place, turn, hands
    "idle": dict(chest=(-10, 0, 3), head=(8, -8, 14), hands=((27, 52, -13), (-28, 57, -10), (13, 35, -21), (-15, 33, -19)),
                 men=(((25, 1, -19), (4, 18, -7), (5, 9)), ((-28, 5, -17), (-6, -20, 9), (10, 6)), ((-1, 0, -29), (10, 0, 4), (4, 5)))),
    "swing": dict(chest=(-16, -24, -8), head=(12, 20, -16), hands=((22, 62, 0), (-28, 46, -25), (20, 38, -12), (-20, 30, -14)),
                  men=(((25, 8, 6), (10, 30, 12), (12, 12)), ((-28, 11, -40), (-50, 30, 20), (11, 13)), ((-13, 0, -24), (14, 0, -6), (5, 8)))),
    "rage": dict(chest=(-4, 0, -6), head=(-10, 6, -20), hands=((31, 63, -6), (-31, 60, -8), (18, 45, -19), (-20, 42, -17)),
                 men=(((30, 13, -12), (-14, 24, -14), (12, 11)), ((-32, 10, -14), (8, -24, 16), (13, 10)), ((0, 2, -31), (16, 0, 6), (9, 12)))),
}


def thread(k, p, q, w=0.16):
    k.at["thread"] = aim(np.array(p, float), q)
    k.cube("thread", "glow", (-w, -np.linalg.norm(np.array(q) - p), -w), (w, 0, w))


def man(k, kind, at, rot, lift):
    """A frozen adventurer on strings, as big as a player. Returns where the strings are tied: head, right and left hand."""
    u = MAN / 32 / 0.8  # he is shown at 0.8 of this drawing
    m = f"man{kind}"
    k.at[m] = np.eye(4) @ turn(rot, (0, 0, 0))
    k.at[m][:3, 3] = at
    c = lambda b, mat, x, y, *r: k.cube(b, mat, np.array(x) * u, np.array(y) * u, *r)
    coat, trim = (("steel", "trim"), ("robe", "wrap"), ("cloth", "log"))[kind]
    for s in (1, -1):
        k.at["leg"] = k.at[m] @ turn((s * 11, 0, s * 4), (s * 2 * u, 12 * u, 0))
        c("leg", coat, (s * 0.2, 1, -2), (s * 4, 12.4, 2)), c("leg", trim, (s * 0, 0, -2.4), (s * 4.3, 4, 2.3)), c("leg", "ice", (s * 0.6, 5.6, -2.5), (s * 3.6, 7, 2.5))
    c(m, coat, (-4, 12, -2), (4, 24, 2)), c(m, trim, (-4.4, 12, -2.5), (4.4, 14, 2.5)), c(m, trim, (-1, 14, -2.6), (1, 24, -2)), c(m, "ice", (-4.5, 18, -2.4), (-0.6, 23, 2.4))
    k.at["skull"] = k.at[m] @ turn((-20, 12, (18, -16, 10)[kind]), (0, 24 * u, 0))
    c("skull", "flesh", (-4, 24, -4), (4, 32, 4))
    for x in (-2.6, 1): c("skull", "socket", (x, 27, -4.25), (x + 1.7, 28.8, -3.9))
    c("skull", "socket", (-1.4, 25, -4.25), (1.4, 26, -3.9))
    if kind == 0: c("skull", "steel", (-4.6, 28.8, -4.6), (4.6, 33, 4.6)), c("skull", "steel", (-0.8, 26.4, -4.8), (0.8, 29, -4)), c("skull", "ribbon", (-0.7, 33, -2), (0.7, 36, 4.6))
    if kind == 1: c("skull", "robe", (-4.7, 30, -4.7), (4.7, 33.4, 4.7)), c("skull", "robe", (-4.7, 24, 0), (4.7, 31, 4.8))
    if kind == 2: c("skull", "bronze", (-4.6, 30, -4.6), (4.6, 33, 4.6)), c("skull", "bronze", (-5.2, 29.4, -6), (5.2, 30.3, 5.2)), c("skull", "ember", (-1.2, 30.5, -5.6), (1.2, 32.6, -4.5))
    tied = [(k.at["skull"] @ (0, 33 * u, 0, 1))[:3]]
    for s, h in zip((1, -1), lift):
        p = (k.at[m] @ (s * 6 * u, 22.5 * u, 0, 1))[:3]
        elbow, hand = joint(p, p + np.array((s * 3.4, h - 6, -4)), 5.6 * u, 5.6 * u, (s, -0.4, 0.3))
        for n, (a, b) in enumerate(((p, elbow), (elbow, hand))):
            k.at["limb"] = aim(a, b)
            c("limb", coat, (-1.9, -5.8, -1.9), (1.9, 1, 1.9)), c("limb", "log" if not n else trim, (-2.2, -6.4, -2.2), (2.2, -4.6, 2.2))
        tied.append(hand)
        if s > 0:
            k.at["tool"] = np.eye(4) @ turn(((-60, 0, -20), (0, 20, 12), (-48, 0, 24))[kind], (0, 0, 0))
            k.at["tool"][:3, 3] = hand
            if kind == 0: c("tool", "wood", (-0.7, -3, -0.7), (0.7, 2, 0.7)), c("tool", "trim", (-3, 2, -0.9), (3, 3.2, 0.9)), c("tool", "steel", (-1.2, 3, -0.5), (1.2, 19, 0.5)), c("tool", "ice", (-1.5, 9, -0.8), (1.5, 21, 0.8))
            if kind == 1:
                for d in (1, -1): c("tool", "wood", (-0.7, 0, -0.8), (0.7, d * 7, 0.8), (d * 14, 0, 0), (0, 0, 0)), c("tool", "wood", (-0.7, d * 6, 0.8), (0.7, d * 11, 2.4), (d * 30, 0, 0), (0, d * 6 * u, u))
            if kind == 2: c("tool", "wood", (-0.7, -6, -0.7), (0.7, 13, 0.7)), c("tool", "steel", (-0.9, 11, -6), (0.9, 13.4, 6)), c("tool", "ice", (-0.8, 9.6, -8), (0.8, 12, -5)), c("tool", "ice", (-0.8, 9.6, 5), (0.8, 12, 8))
    return tied


def puppeteer(name, broken=False):
    q, k = POSE[name], Keeper()
    c = k.cube
    k.bone("chest", "root", (0, 33, 0), q["chest"])
    b = "chest"
    # a thin body of bone and ice in a coat like a stage curtain, open at the front
    c(b, "bone", (-0.9, -14, 0), (0.9, 14, 1.8)), c(b, "glow" if broken else "ice", (-1.9, 3, -2.2), (1.9, 9, 1))
    for i in range(6):
        for s in (1, -1): c(b, "bone", (s * 0.6, 1.6 + i * 2, -3.4), (s * (3.6 + i * 0.35), 2.5 + i * 2, -2.5), (0, s * 14, s * -8)), c(b, "bone", (s * (3.3 + i * 0.3), 1.6 + i * 2, -3), (s * (4.2 + i * 0.3), 2.6 + i * 2, 2))
    c(b, "velvet", (-5.6, 1, 1.6), (5.6, 15, 4.4)), c(b, "velvet", (-7.6, 11.4, -2.6), (7.6, 15, 4))
    for s in (1, -1):
        c(b, "velvet", (s * 4.6, 0, -3.4), (s * 6.6, 14, 3)), c(b, "ribbon", (s * 3.4, 0, -4), (s * 5, 14, -3), (0, 0, s * 6)), c(b, "trim", (s * 4.6, 13.4, -4), (s * 9.6, 15.8, 4), (0, 0, -s * 12))
        c(b, "velvet", (s * 1.6, 13, 2), (s * 6.4, 22, 3.4), (18, 0, -s * 16)), c(b, "ribbon", (s * 1.4, 13, 1.4), (s * 5.6, 21, 2.1), (18, 0, -s * 16))
        for z in (-3, 0, 3): k.spike(b, (s * 8.4, 15, z), 4.6 - abs(z) * 0.4, 1.6, (z * 6, 0, -s * 36))
    for ring, (r, low, flare, mat) in enumerate(((5, -30, 15, "ribbon:rag"), (6, -31, 20, "velvet:rag"), (6.8, -20, 17, "velvet:rag"))):
        for i in range(14):
            a = (i + ring * 0.5) * 360 / 14
            if abs(a - 180) < (34 if ring < 2 else 52): continue
            k.at["curtain"] = k.at["root"].copy()
            k.at["curtain"][:3, 3] = (0, 35, 0)
            c("curtain", mat, (-2.6, low - (i * 5 % 4), r - 0.5), (2.6, 1, r + 0.5), (-flare * (1 + 0.2 * (i % 3)), a, 0), (0, 1, 0))
            if ring == 2 and i % 2: k.at["hem"] = k.at["curtain"] @ turn((-flare * (1 + 0.2 * (i % 3)), a, 0), (0, 1, 0)); c("hem", "trim", (-2.7, -3, r + 0.3), (2.7, -1.6, r + 0.9))
    for i in range(7):  # the spine goes on below, in ice
        k.spike("chest", (0, -12 - i * 0.6, 0.6), -(9 + i), 2 - i * 0.2, (i * 5 - 14, 0, (i % 3 - 1) * 12))
    # head: a smiling mask, long black hair, and the control bar of a puppet: he is one himself
    k.bone("neck", "chest", (0, 15, -0.5))
    c("neck", "bone", (-0.9, -1, -0.9), (0.9, 6, 0.9)), c("neck", "log", (-1.6, 1.4, -1.6), (1.6, 3.4, 1.6))
    k.bone("head", "neck", (0, 5.6, 0), q["head"])
    h = "head"
    c(h, "socket", (-3.4, 0.4, -3), (3.4, 9.6, 3.6)), c(h, "socket", (-3.8, 6, -2.6), (3.8, 10.4, 4))
    for i, x in enumerate((-3.6, -2.2, 0, 2.2, 3.6)): c(h, "cloth:rag", (x - 1.1, -14 - i * 3 % 5, 2.8), (x + 1.1, 8, 4.2), (6 + i % 2 * 5, 0, x), (x, 8, 3))
    for s in (1, -1): c(h, "cloth:rag", (s * 3.5, -11 - s, -2.4), (s * 4.5, 9, 0.6), (0, 0, s * 4))
    for x0, x1 in ((-3.6, 0), (0, 3.6)):
        if broken and x0 < 0:  # half of the smile is gone: ice, one eye, a jaw that hangs
            c(h, "ice", (-3.1, 4.4, -3.5), (0, 9.4, -2.6)), c(h, "socket", (-2.6, 5.4, -3.8), (-0.5, 7.4, -3.2)), c(h, "glow", (-2, 5.8, -4.1), (-1, 6.8, -3.4)), c(h, "ice", (-2.6, -0.4, -3.6), (0, 1.4, -2.4))
            for x in (-2.3, -1.4, -0.5): k.spike(h, (x, 4.6, -3.2), -1.9, 0.7), k.spike(h, (x, 1.2, -3.2), 1.3, 0.6)
            c(h, "mask", (-3.6, 8.2, -4.2), (0, 10.2, -3), (0, 0, 7))
            continue
        c(h, "mask", (x0, 1.4, -4.2), (x1, 10.2, -3)), c(h, "mask", (x0 * 0.72, -0.4, -4.1), (x1 * 0.72, 1.6, -3))
    c(h, "mask", (-0.55, 3.6, -5), (0.55, 6.6, -4))
    for s in (1, -1):
        if broken and s < 0: continue
        c(h, "socket", (s * 0.9, 6, -4.35), (s * 2.9, 6.9, -4), (0, 0, s * 13)), c(h, "socket", (s * 0.9, 8, -4.3), (s * 2.8, 8.4, -4), (0, 0, s * 20))
        c(h, "ribbon", (s * 1.9, 3.7, -4.35), (s * 3.1, 4.9, -4)), c(h, "ribbon", (s * 1.6, 1.9, -4.34), (s * 3, 2.5, -4), (0, 0, s * 32))
        if s > 0 or not broken: c(h, "ribbon", (0, 1.3, -4.4), (s * 1.9, 2, -4))
    c(h, "log", (-10, 11, -0.9), (10, 12.6, 0.9)), c(h, "log", (-0.9, 11.2, -8.4), (0.9, 12.8, 8.4)), c(h, "log", (-1.4, 10, -1.4), (1.4, 14, 1.4)), c(h, "snow", (-8, 12.5, -0.9), (4, 13.2, 0.9))
    bar = [(k.at[h] @ (*p, 1))[:3] for p in ((9.4, 11.4, 0), (-9.4, 11.4, 0), (0, 11.6, -8), (0, 11.6, 8))]
    for i, p in enumerate((*bar[:2], bar[3]) if not broken else ()): thread(k, p, p + np.array((0, -7 - i * 3 % 5, 0)), 0.12)  # cut long ago
    # four arms
    tips = []
    for i, target in enumerate(q["hands"]):
        s, low = (1, -1)[i % 2], i > 1
        p = (k.at[b] @ (s * (5.6 if low else 7.6), 8 if low else 13, -0.6, 1))[:3]
        elbow, hand = joint(p, target, 15 if low else 18, 15 if low else 19, (s, 0.9 if not low else -0.7, 0.5))
        k.at["arm"], k.at["fore"] = aim(p, elbow), aim(elbow, hand)
        la, lf = np.linalg.norm(elbow - p), np.linalg.norm(hand - elbow)
        c("arm", "bone", (-1, -la, -1), (1, 0.6, 1)), c("arm", "velvet:rag", (-2.1, -la * 0.92, -2.1), (2.1, 1.4, 2.1)), c("arm", "trim", (-2.3, -3, -2.3), (2.3, -2, 2.3))
        c("fore", "bone", (-0.85, -lf, -0.85), (0.85, 0, 0.85)), c("fore", "log", (-1.5, -1.5, -1.5), (1.5, 1.5, 1.5)), c("fore", "ice", (-1.2, -lf * 0.7, -1.2), (1.2, -lf * 0.35, 1.2)), c("fore", "wrap", (-1.4, -lf - 0.4, -1.4), (1.4, -lf + 3, 1.4))
        k.spike("fore", (0, 0.4, 0), 4.5, 1.5)
        k.at["palm"] = np.eye(4) @ turn((0, 0, -s * 14), (0, 0, 0))
        k.at["palm"][:3, 3] = hand
        c("palm", "bone", (-1.9, -1.6, -1.9), (1.9, 0.6, 1.9))
        for f in range(4):
            k.at["finger"] = k.at["palm"] @ turn((-62 + f * 9, -s * (50 - f * 34), 0), (0, 0, 0))
            c("finger", "bone", (-0.45, -5, -0.45), (0.45, 0, 0.45))
            k.at["tip"] = k.at["finger"] @ turn((44, 0, 0), (0, -5, 0))
            c("tip", "bone", (-0.4, -9, -0.4), (0.4, -4.8, 0.4)), c("tip", "ice", (-0.45, -10, -0.45), (0.45, -8, 0.45))
            tips.append((k.at["tip"] @ (0, -9.8, 0, 1))[:3])
    for i, (at, rot, lift) in enumerate(q["men"]):  # the lower hands share the third one
        tied = man(k, i, at, rot, lift)
        mine = [tips[i * 4 + f] for f in (1, 0, 3)] if i < 2 else (tips[9], tips[8], tips[13])
        for a, z in zip(mine, tied): thread(k, a, z)
    if broken:  # Frozen's hand holds the strings that he hangs from
        k.at["king"] = np.eye(4) @ turn((0, 14, -7), (0, 0, 0))
        k.at["king"][:3, 3] = (2, 90, 3)
        g = "king"
        c(g, "log", (-27, -1.6, -1.6), (27, 1.6, 1.6)), c(g, "log", (-1.6, -1.4, -15), (1.6, 1.8, 15))
        for x in (-25, 25): c(g, "steel", (x - 1.2, -2, -2), (x + 1.2, 2, 2))
        c(g, "ice", (-9, 4, -5), (9, 14, 7)), c(g, "steel", (-8, 13, -5), (8, 24, 6)), c(g, "trim", (-9.4, 15, -6.4), (9.4, 18, 7.4))
        for i, x in enumerate((-7.4, -2.6, 2.2, 7)): c(g, "ice", (x - 1.9, 2, -8.6), (x + 1.9, 10.4 + (i in (1, 2)), -4)), c(g, "ice", (x - 1.7, -4, -7.6), (x + 1.7, 3, -3.4), (16, 0, 0)), k.spike(g, (x, -3, -5), -4.4, 2.4, (-26, 0, 0)), k.spike(g, (x, 10, -7.6), 6, 2.6, (-40, 0, 0))
        c(g, "ice", (8, 0, -2), (12, 9, 3), (0, 0, 14))
        ends = [(k.at[g] @ (*p, 1))[:3] for p in ((24, -1.6, 0), (-24, -1.6, 0), (0, -1.4, -14), (0, -1.4, 14))]
        for a, z in zip(ends, (np.array(q["hands"][0]), np.array(q["hands"][1]), bar[2], bar[3])): thread(k, a, z, 0.26)
    return k.out, (0, 8, -16), COLD if broken else (190, 60, 80)


PANELS = [
    ((0, 0), "", (picture, (puppeteer, "idle", False, -16, 6, (1100, 1640), 14.6, (0, 40, -8), 2))),
    ((1110, 0), "인형 던지기: 실을 끊으면 인형이 멈춘다", (picture, (puppeteer, "swing", False, 24, 7, (740, 815), 6.3, (-12, 35, -12), 2))),
    ((1860, 0), "2페이즈: 그를 매단 것은 프로즌의 손", (picture, (puppeteer, "rage", True, -14, 4, (740, 815), 6.6, (0, 54, 0), 2))),
    ((1110, 825), "크기 비교: 유저, 인형사, 프로즌", (lineup, (puppeteer, 0.8, (940, 815), 7.2, (-8, 32, 0)))),
    ((2060, 825), "얼굴: 웃는 가면과 머리 위 조종대", (picture, (puppeteer, "idle", False, -8, 2, (540, 815), 25, (0, 57, -6), 1))),
]

if __name__ == "__main__":
    if not sys.argv[1:]: sys.exit(sheet(PANELS, "얼음 인형사", "puppeteer.png"))
    check(puppeteer, sys.argv[1:])
