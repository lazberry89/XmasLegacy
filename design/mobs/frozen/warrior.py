"""The king's soldiers: dead men in rusted ice, raised again by his magic. A great helm with light behind the slits, a torn cape and a sword of ice.
Same skeleton and solver as the boss, narrower and at three quarters of the drawing size, which makes them a little taller than a player.
Usage: python warrior.py [scene ...]   (writes frozen_warrior.bbmodel and a gif of each)"""
import sys
from concurrent.futures import ProcessPoolExecutor

import numpy as np

import boss as K
import boss_motion as BM
import build as B
import motion as M
from boss_motion import SIDE, hand, holding, sole

NAME, SCALE = "frozen_warrior", 0.75
ARM, LEG = 7.4, 2.6


# --- model -------------------------------------------------------------------------------------------------------------------------------------
def rig(m):
    g = m.group
    g("root", (0, 0, 0)), g("body", (0, 19, 0), "root"), g("chest", (0, 25, 0), "body"), g("neck", (0, 34.5, 0), "chest"), g("head", (0, 37, 0), "neck")
    g("cape", (0, 34.6, 3.4), "chest"), g("cape_low", (0, 20, 3.8), "cape")
    for s, S in ((1, "r"), (-1, "l")):
        g("arm_" + S, (s * ARM, 33.5, 0), "chest"), g("forearm_" + S, (s * ARM, 23.5, 0), "arm_" + S), g("hand_" + S, (s * ARM, 13.4, 0), "forearm_" + S)
        g("leg_" + S, (s * LEG, 19, 0), "root"), g("shin_" + S, (s * LEG, 10, 0), "leg_" + S), g("foot_" + S, (s * LEG, 1.8, 0), "shin_" + S)


def model():
    ppu, B.PPU = B.PPU, 2
    K.Boss.scale = SCALE
    m = K.Boss(NAME)
    rig(m)
    c = m.cube
    B.skeleton(m, "bone", "ice", True)
    m.ops = [o for o in m.ops if not (o["op"] == "add-cube" and (o["parent"].startswith("forearm") and o["origin"][1] < 13.6 or o["parent"] == "neck" and o["origin"][1] > 38))]

    def both(g, mat, a, b, rot=None):
        for s, S in ((1, "r"), (-1, "l")): c(g.replace("*", S), mat, (min(s * a[0], s * b[0]), a[1], a[2]), (max(s * a[0], s * b[0]), b[1], b[2]), (rot[0], rot[1] * s, rot[2] * s) if rot else None)
    # great helm: flat top, a cross of light for a face, one broken horn of ice
    c("head", "steel", (-4.2, 37.6, -4.2), (4.2, 46.4, 4.2)), c("head", "steel", (-3.6, 46.2, -3.6), (3.6, 47.6, 3.6)), c("head", "steel", (-3.4, 36, -4.4), (3.4, 38.4, 2))
    c("head", "trim", (-0.6, 36.2, -4.9), (0.6, 47, -4.1)), both("head", "trim", (0, 43, -4.8), (4.5, 44.1, -4)), c("head", "trim", (-4.5, 45.6, -4.5), (4.5, 46.6, 4.5)), c("head", "trim", (-4.45, 37, -4.4), (4.45, 37.9, 4.4))
    both("head", "socket", (0.7, 41.5, -4.35), (3.9, 42.9, -4)), both("head", "glow", (1, 41.8, -4.5), (3.2, 42.6, -4.1))
    for y in (39, 40.2): both("head", "socket", (1.2, y, -4.3), (2.8, y + 0.5, -4.05))
    B.spike(m, "head", "ice", (4, 44.6, 0), 7.5, 2.4, (0, 0, -34), 3), B.spike(m, "head", "ice", (-4, 44.6, 0), 3.4, 2.3, (0, 0, 40), 2, tip=None), B.spike(m, "head", "ice", (-1.6, 47, 1), 3, 1.4, (-8, 0, 14), 2)
    # half a cuirass over the ribs
    c("chest", "steel", (-6, 30.4, -3.7), (6, 35, 3.4)), c("chest", "steel", (-5.4, 26.6, -3.4), (0.6, 31, 3.1)), c("chest", "steel", (3, 28.4, -3.2), (5.6, 31, 3)), c("chest", "trim", (-5.6, 29.8, -3.9), (1.4, 30.7, -2.8), (0, 0, 5)), c("chest", "trim", (-6.2, 34.2, -3.9), (6.2, 35.2, 3.6))
    c("chest", "glow", (1, 27.4, -2), (3.4, 30, 0.4), (30, 45, 20)), B.spike(m, "chest", "ice", (3.4, 29, -2.4), 3.6, 1.3, (-60, 0, -28))
    for i, a in enumerate(np.linspace(-120, 120, 9)):
        q = np.radians(a + 180)
        x, z = np.sin(q) * 5.8, 0.4 + np.cos(q) * 3.4
        c("chest", "fur", (float(x - 1.4), 33.4 - i % 2 * 0.8, float(z - 1.1)), (float(x + 1.4), 36.6, float(z + 1.1)), (float(-np.cos(q) * -14), 0, float(np.sin(q) * 16)))
    c("body", "mail", (-3.8, 20.6, -2.2), (3.8, 26.6, 2.4)), c("body", "steel", (-4.4, 18.6, -2.8), (4.4, 20.8, 2.9)), c("body", "trim", (-1.2, 18.8, -3.2), (1.2, 21, -2.6))
    c("body", "cape:rag", (-2, 9, -2.9), (2.2, 19.4, -2.6), (4, 0, 0)), c("body", "cape:rag", (-4, 8, 2.6), (4, 19.4, 2.9), (-4, 0, 0))
    # arms, the left shoulder bare to the bone
    both("arm_*", "steel", (5.8, 31.6, -2.8), (10.2, 35.4, 2.8), (0, 0, -14)), c("arm_r", "steel", (6.6, 29.4, -2.4), (10.4, 32.2, 2.4), (0, 0, -6)), both("arm_*", "trim", (9.4, 31.4, -3), (10.6, 32.4, 3), (0, 0, -14)), c("arm_r", "mail", (5.9, 23.6, -1.7), (9, 30, 1.7))
    B.spike(m, "arm_r", "ice", (8.6, 34.8, 0), 5.4, 1.9, (4, 0, -28)), B.spike(m, "arm_r", "ice", (9.6, 33.8, 1), 3.6, 1.4, (18, 0, -52)), B.spike(m, "arm_l", "ice", (-8.4, 34.8, 0), 3.6, 1.6, (0, 0, 30))
    both("forearm_*", "steel", (5.6, 14.4, -2), (9.3, 21.8, 2)), both("forearm_*", "trim", (5.4, 13.6, -2.2), (9.5, 14.9, 2.2))
    both("hand_*", "steel", (6.2, 9.6, -2.1), (8.8, 13.8, 2.1)), both("hand_*", "bone", (5.2, 8.6, -2), (8.4, 11.4, 2.2)), both("hand_*", "bone", (5, 10.6, -2.4), (6.6, 12.6, -1.2))
    # legs
    both("leg_*", "mail", (0.8, 10, -2), (4.5, 19.2, 2)), both("leg_*", "steel", (2.6, 13, -2.5), (5.2, 19.6, 2.5), (0, 0, 7))
    both("shin_*", "steel", (0.9, 1.6, -2), (4.3, 9.4, 1.9)), both("shin_*", "trim", (1.1, 8.6, -2.6), (4.1, 11.2, -0.8)), both("foot_*", "steel", (0.8, 0, -4.6), (4.4, 2.3, 2.1)), both("foot_*", "ice", (1.6, 0, -5.6), (3.6, 1.2, -4.2))
    B.spike(m, "shin_l", "ice", (-3.8, 7, 0.4), 3.4, 1.2, (26, 0, 22), 2), B.spike(m, "foot_r", "ice", (4, 1.4, 0.8), 3, 1.2, (18, 0, -26), 2)
    # cape
    for bone, y1, y0, z, w, last in (("cape", 34.6, 19.6, 3.4, 6.4, 0), ("cape_low", 20.4, 5, 3.8, 8, 1)):
        for i in range(4):
            a, b = -w + w * i / 2, -w + w * (i + 1) / 2
            c(bone, "cape:rag" if last else "cape", (a - 0.15, y0 + (i % 2) * 1.6 * last, z - (i % 2) * 0.2), (b + 0.15, y1, z + 0.4 - (i % 2) * 0.2), (0, 0, (i - 1.5) * 1.8), ((a + b) / 2, y1, z))
    # sword: a splinter of ice in an old hilt
    x, y = ARM - 1.2, 10
    m.group("sword", (x, y, 0), "hand_r", [-90, 0, 0])
    def s(mat, a, b, rot=None): c("sword", mat, (x + a[0], y + a[1], a[2]), (x + b[0], y + b[1], b[2]), rot)
    s("cloth", (-0.55, -3, -0.55), (0.55, 3.4, 0.55)), s("trim", (-0.9, -4.6, -0.9), (0.9, -2.8, 0.9)), s("trim", (-0.9, 3, -4.2), (0.9, 4.4, 4.2)), s("ice", (-0.7, 2.6, -5), (0.7, 4.8, -3.8)), s("ice", (-0.7, 2.6, 3.8), (0.7, 4.8, 5)), s("rune", (-1.1, 2.9, -0.8), (1.1, 4.5, 0.8), (45, 0, 0))
    s("ice", (-0.5, 4.2, -1.9), (0.5, 13, 1.9)), s("ice", (-0.45, 12.6, -1.6), (0.45, 21, 1.6)), s("ice", (-0.4, 20.6, -1.1), (0.4, 25, 1.1)), s("glow", (-0.3, 24.6, -0.5), (0.3, 27.6, 0.5)), s("glow", (-0.6, 5, -0.4), (0.6, 21, 0.4)), s("glow", (-0.2, 5, -2.3), (0.2, 19, -1.8)), s("ice", (-0.4, 9, 1.4), (0.4, 11.4, 3), (-30, 0, 0))
    m.save()
    B.PPU, K.Boss.scale = ppu, K.SCALE


# --- animations --------------------------------------------------------------------------------------------------------------------------------
READY = {"root": (0, -1, 0), "spine": {"body": (-8, -14, 0), "chest": (-8, -8, 2), "neck": (-6, 6, 0), "head": (12, 16, -4)},
         "r": ((10.5, 20, -9), holding((-0.25, 0.75, -0.65), (0, -0.6, -0.8))), "l": ((-10, 18, -5), hand("l", (0.8, -0.2, 0.2), (0, -0.9, -0.5))), "r_foot": ((3.6, 1.8, 3), sole(-24)), "l_foot": ((-3.2, 1.8, -3), sole(8))}


def specs():
    R, out = READY, {}
    RR, RL = R["r"], R["l"]

    def arc(end, **mid): return {b: [(0, R["spine"][b])] + mid.get(b, []) + [(end, R["spine"][b])] for b in BM.BONES}
    stand = {s: [(0, *R[s + "_foot"])] for s in "rl"}
    sky, flat = holding((0, 1, 0.1), (0, 0, 1)), hand("l", (0, -1, 0), (-0.2, 0, -1))

    # the sword comes out of the snow first, a hand after it, and then the dead man
    out["spawn"] = dict(length=2.4, strict=1.0, root=[(0, (0, -52, 0)), (0.7, (0, -46, 0)), (1.1, (0, -26, 0)), (1.5, (0, -9, 0)), (1.75, (0, -8, 0)), (2.1, (0, 0, 0)), (2.4, R["root"])],
        spine={b: k + [(2.4, R["spine"][b])] for b, k in (("body", [(0, (0, 0, 0)), (1.1, (-14, 0, 5)), (1.6, (-30, 0, 0)), (2.1, (2, 0, 0))]), ("chest", [(0, (0, 0, 0)), (1.1, (-14, 0, 4)), (1.6, (-22, 0, 0)), (2.1, (4, 0, 0))]), ("neck", [(0, (0, 0, 0))]), ("head", [(0, (-24, 0, 0)), (1.0, (-16, 0, 14)), (1.3, (10, -12, -12)), (1.6, (26, 0, 0)), (2.1, (8, 10, 8))]))},
        hands={"r": [(0, (8, -30, -5), sky), (0.25, (9, -10, -6), sky), (0.5, (9.5, 11, -7), sky), (0.9, (9.5, 9, -7), sky), (1.3, (11, 13, -9), holding((-0.2, 1, -0.2), (0, 0, 1))), (1.75, (12, 14, -9), holding((-0.2, 0.9, -0.5), (0, -0.5, -1))), (2.4, *RR)], "l": [(0, (-8, -30, -5), hand("l", (0, 0, -1), (0, 1, 0))), (0.55, (-9, 7, -7), hand("l", (0, 0, -1), (0, 1, 0))), (0.75, (-9.5, 2, -8), flat), (1.55, (-9.5, 2, -8), flat), (1.9, (-10, 12, -7), RL[1]), (2.4, *RL)]},
        feet={"r": [(0, (2.6, -50, 0), sole(0, -30)), (1.0, (3, -26, 4), sole(0, -50)), (1.45, (3.4, 2.6, 6), sole(-8, -50)), (1.8, (3.4, 2.6, 6), sole(-8, -50)), (2.2, *R["r_foot"])], "l": [(0, (-2.6, -50, 0), sole(0, -30)), (1.0, (-3, -20, -2), sole(0, -20)), (1.3, (-3.2, 4, -5), sole(6, 10)), (1.45, *R["l_foot"])]},
        elbow={s: [(0, (k, 0.2, 0.6)), (1.7, (k, 0.4, 0.5)), (2.4, (k * 0.55, -0.35, 1))] for s, k in SIDE.items()}, shake=[(0.9, 1.4, 2)])

    out["idle"] = dict(length=2.6, root=[(0, R["root"]), (1.3, (0, -1.5, 0)), (2.6, R["root"])], spine=arc(2.6, chest=[(1.3, (-5, -8, 3))], head=[(0.8, (10, 18, -8)), (1.05, (14, 0, 9)), (2, (12, 4, 6))]),
        hands={"r": [(0, *RR), (1.4, np.add(RR[0], (0.3, -0.7, 0)), RR[1]), (2.6, *RR)], "l": [(0, *RL), (1.2, np.add(RL[0], (-0.4, 0.6, 0)), RL[1]), (2.6, *RL)]}, feet=stand)

    W, stride = 1.2, 7

    def step(s, phase):
        keys = {u + o: (z, y, p) for o in (-2, -1, 0, 1) for u, z, y, p in ((0, -stride, 1.8, 14), (0.07, -stride * 0.8, 1.8, 0), (0.5, stride * 0.86, 1.8, 0), (0.6, stride, 3, -30), (0.76, 1, 5.4, -24), (0.9, -stride * 0.92, 3.4, 12))}
        return [((u + phase) * W, (SIDE[s] * 3, y, z), sole(-SIDE[s] * 7, p)) for u, (z, y, p) in sorted(keys.items())]

    def beat(*v): return [(i * W / (len(v) - 1), a) for i, a in enumerate(v)]
    out["walk"] = dict(length=W, root=beat((-0.8, -2, 0), (-1, -0.8, 0), (0, -1.2, 0), (0.8, -2, 0), (1, -0.8, 0), (0, -1.2, 0), (-0.8, -2, 0)),
        spine={"body": beat((-9, -14, -3), (-8, -4, 0), (-9, 4, 3), (-8, -4, 0), (-9, -14, -3)), "chest": beat((-8, 8, 4), (-10, 0, 0), (-8, -8, -4), (-10, 0, 0), (-8, 8, 4)), "neck": [(0, (-5, 0, 0))], "head": beat((13, 4, 8), (11, 4, 2), (13, 4, -7), (11, 4, 0), (13, 4, 8))},
        hands={"r": [(t, a, RR[1]) for t, a in beat((11, 19.5, -4), (11, 20.5, -7), (10.5, 19.5, -10), (11, 20.5, -7), (11, 19.5, -4))], "l": [(t, a, RL[1]) for t, a in beat((-9.6, 17.5, -8), (-10, 16.5, -2), (-9.6, 17.5, 4), (-10, 16.5, -2), (-9.6, 17.5, -8))]}, feet={"r": step("r", 0.5), "l": step("l", 0)})

    # a cut down across the body from the right shoulder
    out["attack"] = dict(length=1.2, root=[(0, R["root"]), (0.35, (1, -0.6, 2)), (0.45, (1, -0.6, 2)), (0.6, (-0.6, -3, -4)), (0.8, (-0.8, -3, -4)), (1.2, R["root"])],
        spine=arc(1.2, body=[(0.35, (6, -26, 0)), (0.45, (7, -28, 0)), (0.6, (-20, 22, 0)), (0.8, (-20, 26, 0))], chest=[(0.35, (8, -18, -5)), (0.45, (9, -20, -6)), (0.6, (-18, 18, 3)), (0.8, (-17, 20, 3))], head=[(0.45, (2, 40, 0)), (0.6, (26, -28, 0)), (0.8, (24, -32, 0))]),
        hands={"r": [(0, *RR), (0.35, (13, 42, 4), holding((0.1, 0.6, 1), (0, 1, -0.5))), (0.45, (12.5, 43, 5), holding((0.1, 0.45, 1), (0, 1, -0.4))), (0.53, (11, 38, -13), holding((0.2, 0.7, -1), (-0.4, -1, -0.6))), (0.6, (0, 22, -20), holding((-0.35, -0.4, -1), (-0.6, -1, 0.5))), (0.8, (-6, 17, -14), holding((-0.7, -0.6, -0.3), (-0.4, -0.3, 1))), (1.2, *RR)], "l": [(0, *RL), (0.45, (-6, 25, -15), hand("l", (0.4, -0.3, -1), (0.3, 0.8, -0.5))), (0.6, (-14, 20, 0), RL[1]), (0.8, (-14, 20, 3), RL[1]), (1.2, *RL)]},
        feet={"r": [(0, *R["r_foot"]), (0.45, *R["r_foot"]), (0.62, (3.8, 2.6, 4), sole(-22, -24)), (0.85, (3.8, 2.6, 4), sole(-22, -24)), (1.2, *R["r_foot"])], "l": [(0, *R["l_foot"]), (0.4, (-3.2, 4, -4), sole(6, 8)), (0.57, (-3.4, 1.8, -8.6), sole(6)), (0.9, (-3.4, 1.8, -8.6), sole(6)), (1.15, *R["l_foot"])]},
        elbow={"r": [(0, (0.55, -0.35, 1)), (0.4, (1, 0.1, -0.2)), (0.6, (1, 0, 0.4)), (1.2, (0.55, -0.35, 1))]})
    return out


def death(r):
    """The magic leaves him: the light goes out, he drops to his knees and falls apart."""
    R, last = READY, 0.95
    spec = dict(length=2.2, name="death", root=[(0, R["root"]), (0.15, (0, 0, 2)), (0.55, (0, -7.6, 1)), (0.95, (0, -8.4, 0.4))],
        spine={b: [(0, R["spine"][b])] + k for b, k in (("body", [(0.15, (12, 14, 0)), (0.6, (-6, 0, 4)), (0.95, (-24, 0, 8))]), ("chest", [(0.15, (12, 10, 0)), (0.6, (-8, 0, 0)), (0.95, (-22, 0, 6))]), ("neck", [(0.6, (-4, 0, 0))]), ("head", [(0.15, (20, 10, 8)), (0.6, (-10, 0, -10)), (0.95, (-26, 0, -14))]))},
        hands={"r": [(0, *R["r"]), (0.2, (15, 24, -4), holding((0.6, 0.6, -0.4), (0, 0, 1))), (0.6, (12, 7, -9), holding((0.5, -0.05, -1), (1, 0, 0.5)))], "l": [(0, *R["l"]), (0.2, (-14, 24, -5), R["l"][1]), (0.6, (-10, 8, -6), R["l"][1])]},
        feet={"r": [(0, *R["r_foot"]), (0.5, (3.6, 2.6, 7), sole(-10, -56))], "l": [(0, *R["l_foot"]), (0.5, (-3.4, 2.6, 6), sole(10, -56))]})
    frames, rng = BM.build(r, spec), np.random.default_rng(4)
    heart = (r.world("chest", frames[round(last / M.STEP)]) @ [0, 28, 0, 1])[:3]
    for n in ("cape", "body", "chest", "head", "arm_r", "arm_l", "forearm_r", "forearm_l", "hand_r", "hand_l", "sword", "leg_r", "leg_l", "shin_r", "shin_l", "foot_r", "foot_l"):
        out = (r.world(n, frames[round(last / M.STEP)]) @ r.middle(n))[:3] - heart
        out = out / (np.linalg.norm(out) + 2) + rng.uniform(-0.3, 0.3, 3)
        BM.fling(r, frames, n, last, (out[0] * 38, 14 + abs(out[1]) * 14, out[2] * 38), rng.uniform(-150, 150, 3), rng.uniform(1.8, 2.15))
    r.write("death", frames)


def main():
    r = BM.Rig(NAME, SCALE)
    r.animate(specs(), {"idle", "walk"})
    death(r)
    r.save()


if __name__ == "__main__":
    model(), main()
    with ProcessPoolExecutor() as pool:
        for s in sys.argv[1:] or ("spawn", "idle", "walk", "attack", "death"): BM.gif(pool, f"{NAME}:{s}", f"warrior_{s}", size=(360, 400), zoom=6.4, look=(0, 21, -3))
