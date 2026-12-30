"""The boss's second body: bare light and dark ice under a turning halo of blades, with claws instead of the axe.
`shed` of frozen_boss and `emerge` of frozen_boss_ice are one scene: start both at the same time, on the same spot.
Usage: python boss_ice.py [scene ...]   (writes frozen_boss_ice.bbmodel and a gif of each; boss.py must have run before)"""
import sys
from concurrent.futures import ProcessPoolExecutor

import numpy as np

import boss as K
import boss_motion as BM
import build as B
import motion as M
from boss_motion import CLAW, FIST, OPEN, SIDE, hand, sole

NAME = "frozen_boss_ice"
BURST = 2.6  # the king's body flies apart and the ice stands in its place
BONES = BM.BONES
DARK = B.ramp("#050d1e", "#0a1f3d", "#12396a", "#2468a6", "#8fdcff")  # deep ice, so that the light inside shows


# --- model -------------------------------------------------------------------------------------------------------------------------------------
def model():
    m = K.Boss(NAME)
    made, m.save, m.shifting = (B.Model, B.rig), lambda: None, True
    B.Model, B.rig = (lambda name: m), lambda m: (K.rig(m), m.group("horns", (0, 43.6, 0), "head"))
    try: B.frozen_ice()
    finally: B.Model, B.rig = made
    del m.save
    m.shifting = False
    old = {o["name"] for o in m.ops if o["op"] == "add-cube" and (o["parent"].startswith("forearm") and o["origin"][1] < 13.2 or o["parent"] == "mist")}
    m.ops = [o for o in m.ops if o["name"] not in old and o["name"] != "mist"]
    c = m.cube
    for k, S in ((1, "r"), (-1, "l")):
        x = k * K.ARM
        def box(g, mat, a, b, rot=None): c(g, mat, (min(k * a[0], k * b[0]), a[1], a[2]), (max(k * a[0], k * b[0]), b[1], b[2]), (rot[0], rot[1] * k, rot[2] * k) if rot else None)
        def spike(g, at, L, w, rot, steps=4, mat="shard"): B.spike(m, g, mat, (k * at[0], at[1], at[2]), L, w, (rot[0], rot[1] * k, rot[2] * k), steps)
        # shoulders like a broken glacier
        box("pauldron_" + S, "shell", (6.4, 31.4, -4), (13.4, 36.4, 4), (0, 0, -18)), box("pauldron_" + S, "shard", (8.6, 28.6, -3.4), (13.6, 32.8, 3.4), (0, 0, -8))
        for at, L, w, rot in (((9.4, 35.4, 0), 16, 3.6, (6, 0, -20)), ((11.8, 34.6, -1.4), 12, 3, (-14, 0, -42)), ((8, 36, 2), 12, 2.8, (24, 0, -6)), ((13, 32.6, 1.2), 9, 2.4, (18, 0, -68)), ((9.6, 35, -3), 7, 2, (-36, 0, -16))): spike("pauldron_" + S, at, L * (1 if k > 0 else 0.85), w, rot)
        # claws
        c("hand_" + S, "ice", (x - 1.1, 8.6, -2.5), (x + 1.1, 13.4, 2.5)), c("hand_" + S, "glow", (x - k * 1.2 - 0.15, 9.8, -1.3), (x - k * 1.2 + 0.15, 12, 1.3)), c("hand_" + S, "shell", (x + k * 0.9 - 0.4, 9, -2.7), (x + k * 0.9 + 0.5, 13, 2.7))
        for i, z in enumerate((-1.75, -0.6, 0.55, 1.7), 1):
            c(f"finger_{S}{i}", "ice", (x - 0.65, 6.2, z - 0.52), (x + 0.65, 9.2, z + 0.52)), c(f"tip_{S}{i}", "shard", (x - 0.55, 3.6, z - 0.45), (x + 0.55, 6.7, z + 0.45)), c(f"tip_{S}{i}", "glow", (x - 0.28, 0.6, z - 0.26), (x + 0.28, 3.8, z + 0.26))
        c(f"finger_{S}5", "ice", (x - 0.65, 9, -2.6), (x + 0.65, 12, -1.3)), c(f"tip_{S}5", "shard", (x - 0.5, 6.4, -2.4), (x + 0.5, 9.4, -1.4)), c(f"tip_{S}5", "glow", (x - 0.28, 3.8, -2.2), (x + 0.28, 6.6, -1.6))
        box("shin_" + S, "shard", (1.9, 8.4, -3.2), (5.7, 11.8, -0.6), (0, 0, 0))
        spike("shin_" + S, (3.8, 9.6, -2), 5.4, 1.9, (-16, 0, -4), 3), spike("leg_" + S, (6, 16.6, 0), 7, 2, (10, 0, -38), 3)
    for x, z, L, w, rx, rz in ((0, -3, 11, 2, 6, 0), (-2, -2.8, 7.6, 1.6, 6, 11), (2, -2.8, 7.6, 1.6, 6, -11)): B.spike(m, "head", "ice", (x, 45.6, z), L, w, (rx, 0, rz), 4)
    c("head", "glow", (-2.2, 41.1, -3.7), (-0.9, 41.8, -3.2), (0, 0, -8))  # the second eye opens
    for o in m.ops:
        if o.get("parent") in ("head", "horns", "hair") or o["name"] in ("hair", "horns"):
            for f in ("from", "to", "origin"):
                if f in o: o[f] = [q + (v - q) * 1.2 for q, v in zip((0, 37.4, 0.6), o[f])]
    # what is left of the cape: a veil of thin ice
    n = len(m.ops)
    K.cape(m)
    m.ops[n:] = [o for o in m.ops[n:] if m.mat[o["name"]] != "rune"]
    for o in m.ops[n:]: m.mat[o["name"]] = m.mat[o["name"]].replace("cape", "veil").replace("trim", "shard")
    c("tabard", "veil:rag", (-3.4, 3, -3.5), (3.4, 20.6, -3.2))
    # the halo stands behind his back and turns by itself
    y, z = 40, 10.5
    m.group("halo", (0, y, z), "chest"), m.group("halo_blades", (0, y, z), "halo")
    c("halo", "sigil:rim:z", (-15, y - 15, z), (15, y + 15, z + 0.02))
    for i in range(12):
        a, L = np.radians(i * 30), 9 if i % 3 == 0 else 5.5
        B.spike(m, "halo_blades", "shard" if i % 3 else "ice", (float(np.sin(a) * 15.4), float(y + np.cos(a) * 15.4), z), L, 2.6 if i % 3 == 0 else 1.7, (0, 0, -i * 30), 3)
    K.magic(m), K.mist(m)
    rng = np.random.default_rng(11)
    for i in range(10):  # clouds of dust, only seen when he dies
        m.group(f"dust_{i}", (0, 20, 0), "root")
        for k in range(16):
            p, r = np.array([0, 20, 0]) + rng.normal(0, 1, 3) * (4.6, 4, 4.6), rng.uniform(0.25, 0.6)
            c(f"dust_{i}", "glow" if k % 3 else "ice", tuple((p - r).tolist()), tuple((p + r).tolist()), tuple(rng.uniform(-45, 45, 3).tolist()))
    keep, B.R["deep"], B.ALPHA["shell"], B.ALPHA["shard"] = (B.R["deep"], B.ALPHA["shell"], B.ALPHA["shard"]), DARK, 190, 228
    m.save()
    B.R["deep"], B.ALPHA["shell"], B.ALPHA["shard"] = keep


# --- change ------------------------------------------------------------------------------------------------------------------------------------
KNEEL = {"r": ((5.8, 2.8, 8), sole(-10, -52)), "l": ((-6, 1.8, -7), sole(12))}
READY = BM.READY


def scene(first, rest):
    """He breaks down on one knee, holds his cracking chest, and rises. `first` and `rest` are the stances before and after."""
    pose = lambda b, *k: [(0, first["spine"][b])] + list(k) + [(5.2, rest["spine"][b])]
    clutch, floor = hand("l", (0.7, 0.1, 0.8), (0.9, 0.3, -0.1)), hand("r", (0, -1, 0), (0.3, 0, -1))
    wide = {s: hand(s, (0, 0.8, -0.6), (k, 0.1, -0.4)) for s, k in SIDE.items()}
    return dict(length=5.2, root=[(0, first["root"]), (0.3, (1, -1, 2)), (0.9, (0, -8.6, 0)), (2.4, (0, -9.4, 0)), (3.0, (0, -8.4, 0)), (3.8, (0, -0.4, 0)), (4.6, (0, 0, 0)), (5.2, rest["root"])],
        spine={"body": pose("body", (0.3, (10, 12, 0)), (0.9, (-22, 0, 4)), (2.4, (-32, 0, 4)), (3.0, (-30, 0, 0)), (3.8, (10, 0, 0)), (4.6, (9, 0, 0))), "chest": pose("chest", (0.3, (12, 8, 0)), (0.9, (-16, 0, 2)), (2.4, (-30, 0, 4)), (3.0, (-28, 0, 0)), (3.8, (18, 0, 0)), (4.6, (16, 0, 0))),
               "neck": pose("neck", (0.9, (-8, 0, 0)), (2.4, (-14, 0, 0)), (3.8, (12, 0, 0)), (4.6, (10, 0, 0))), "head": pose("head", (0.3, (16, 10, 8)), (0.9, (6, 0, 8)), (1.7, (0, 0, -10)), (2.4, (-6, 0, 6)), (3.8, (26, 0, 5)), (4.2, (26, 0, -5)), (4.6, (22, 0, 3)))},
        hands={"r": [(0, *first["r"]), (0.4, (18, 24, -6), hand("r", (0, -0.4, -1), (0.5, -0.4, -1))), (0.9, (11, 2, -14), floor), (2.9, (11, 2, -14), floor), (3.8, (24, 28, -4), wide["r"]), (4.6, (23.5, 28, -5), wide["r"]), (5.2, *rest["r"])],
               "l": [(0, *first["l"]), (0.35, (-13, 27, -13), hand("l", (0.6, 0, 0.6), (0.5, 0.6, -0.4))), (0.9, (-6.5, 16, -18), clutch), (2.6, (-6, 12, -19), clutch), (3.0, (-10, 12, -18), clutch), (3.8, (-24, 27, -4), wide["l"]), (4.6, (-23.5, 27, -5), wide["l"]), (5.2, *rest["l"])]},
        feet={s: [(0, *READY[s + "_foot"]), (0.4, *READY[s + "_foot"]), (0.9, *KNEEL[s]), (3.1, *KNEEL[s]), (3.8, *READY[s + "_foot"])] for s in "rl"},
        curl={"r": [(0, FIST), (0.25, FIST), (0.4, 0.1), (0.9, 0.25), (3, 0.3), (3.8, 0.3), (5.2, CLAW)], "l": [(0, CLAW), (0.9, 0.35), (2.6, 0.55), (3.8, 0.3), (5.2, CLAW)]},
        elbow={s: [(0, (k * 0.55, -0.35, 1)), (0.9, (k, 0.3, 0.6)), (3, (k, 0.3, 0.6)), (3.8, (k * 0.4, -0.5, 1)), (5.2, (k * 0.55, -0.35, 1))] for s, k in SIDE.items()}, shake=[(0.9, 1.6, 0.9), (1.6, 2.6, 2.4), (3.6, 4.6, 1.5)])


def shed(rig):
    """The king: his axe drops, light breaks out of him, and every piece of him is thrown off the ice below."""
    frames = BM.build(rig, scene(READY, STANCE) | {"name": "shed"})
    heart, rng = (rig.world("chest", frames[round(BURST / M.STEP)]) @ [0, 30, 0, 1])[:3], np.random.default_rng(5)
    BM.fling(rig, frames, "axe", 0.3, (10, 6, -8), (60, 40, 10), 4.6)
    for n in ("cape", "tabard", "body", "chest", "pauldron_r", "pauldron_l", "head", "arm_r", "arm_l", "forearm_r", "forearm_l", "hand_r", "hand_l", "leg_r", "leg_l", "shin_r", "shin_l", "foot_r", "foot_l"):
        out = (rig.world(n, frames[round(BURST / M.STEP)]) @ rig.middle(n))[:3] - heart
        out = out / (np.linalg.norm(out) + 2) + rng.uniform(-0.3, 0.3, 3)
        BM.fling(rig, frames, n, BURST, (out[0] * 95, 40 + abs(out[1]) * 45, out[2] * 95), rng.uniform(-190, 190, 3), rng.uniform(3.7, 4.4))
    M.scale(frames, "mist", lambda t: float(np.clip((BURST - t) / 0.3, 0, 1)))
    rig.write("shed", frames)
    return rig


def emerge(rig):
    frames = BM.build(rig, scene(READY, STANCE) | {"name": "emerge", "extra": {}})
    there = lambda t: t >= BURST - 1e-6
    for n in rig.at:
        if n in BM.MAGIC or n == "root" or n.startswith("dust"): continue
        if n == "halo": M.scale(frames, n, M.grow(3.5, 4.0))
        elif n.startswith("pauldron"): M.scale(frames, n, M.grow(BURST + 0.35, BURST + 0.7))
        elif n == "horns": M.scale(frames, n, M.grow(BURST + 0.6, BURST + 0.95))
        elif n in ("cape", "tabard"): M.scale(frames, n, M.grow(BURST + 0.8, BURST + 1.3))
        elif rig.up[n] == "root" or n == "mist": M.scale(frames, n, lambda t: float(there(t)))
    rig.write("emerge", frames)


# --- what the ice does ---------------------------------------------------------------------------------------------------------------------------
STANCE = {"root": (0, -2.6, 0), "spine": {"body": (-14, 6, 0), "chest": (-14, 6, 0), "neck": (-10, 0, 0), "head": (28, -8, 0)},
          "r": ((14.5, 17, -10), hand("r", (-0.7, -0.4, 0.4), (-0.1, -0.7, -0.7))), "l": ((-14.5, 17.5, -8), hand("l", (0.7, -0.4, 0.4), (0.1, -0.7, -0.7))), "r_foot": READY["r_foot"], "l_foot": READY["l_foot"]}


def turning(length, turns):
    """The halo makes whole twelfths or full turns, so that loops close."""
    return {"halo": lambda t: ((0, 0.8 * np.sin(2 * np.pi * t / length), 0), (0, 0, -90 * t / length * turns), (1, 1, 1)), "halo_blades": lambda t: ((0, 0, 0), (0, 0, 180 * t / length * turns), (1, 1, 1))}


def specs(rig):
    R, out = STANCE, {}
    RR, RL = R["r"], R["l"]

    def arc(end, **mid): return {b: [(0, R["spine"][b])] + mid.get(b, []) + [(end, R["spine"][b])] for b in BONES}
    stand = {s: [(0, *R[s + "_foot"])] for s in "rl"}
    claws = {s: [(0, CLAW)] for s in "rl"}
    out["idle"] = dict(length=3.0, root=[(0, R["root"]), (1.5, (0, -3.6, 0)), (3, R["root"])], spine=arc(3, body=[(1.5, (-16, 7, 0))], chest=[(1.4, (-10, 5, 2))], head=[(0.9, (26, -20, 8)), (1.15, (24, 12, -10)), (2.2, (27, 8, -6))]),
        hands={"r": [(0, *RR), (1.6, np.add(RR[0], (0.6, -1, 0)), RR[1]), (3, *RR)], "l": [(0, *RL), (1.3, np.add(RL[0], (-0.8, 1, 0)), RL[1]), (3, *RL)]}, feet=stand, curl={"r": [(0, CLAW), (1.3, 0.2), (3, CLAW)], "l": [(0, CLAW), (1.7, 0.2), (3, CLAW)]}, extra=turning(3, 1))

    W, stride = 1.1, 10.5  # a prowl, faster than the king's march

    def step(s, phase):
        keys = {u + o: (z, y, p) for o in (-2, -1, 0, 1) for u, z, y, p in ((0, -stride, 1.8, 16), (0.07, -stride * 0.8, 1.8, 0), (0.48, stride * 0.86, 1.8, 0), (0.58, stride, 3.6, -34), (0.74, 1, 7.6, -30), (0.9, -stride * 0.95, 4.6, 14))}
        return [((u + phase) * W, (SIDE[s] * 5, y, z), sole(-SIDE[s] * 6, p)) for u, (z, y, p) in sorted(keys.items())]

    def beat(*v): return [(i * W / (len(v) - 1), a) for i, a in enumerate(v)]
    arms = {s: [(t, a, R[s][1]) for t, a in beat(*v)] for s, v in (("r", ((15, 18, 4), (15.5, 16, -5), (15, 18.5, -14), (15.5, 16, -5), (15, 18, 4))), ("l", ((-15, 18.5, -14), (-15.5, 16, -5), (-15, 18, 4), (-15.5, 16, -5), (-15, 18.5, -14))))}
    out["walk"] = dict(length=W, root=beat((-1, -4.6, 0), (-1.2, -2.4, 0), (0, -3.4, 0), (1, -4.6, 0), (1.2, -2.4, 0), (0, -3.4, 0), (-1, -4.6, 0)),
        spine={"body": beat((-22, 12, -3), (-19, 0, 0), (-22, -12, 3), (-19, 0, 0), (-22, 12, -3)), "chest": beat((-16, 12, 4), (-20, 0, 0), (-16, -12, -4), (-20, 0, 0), (-16, 12, 4)), "neck": [(0, (-10, 0, 0))], "head": beat((38, -12, -2), (36, 0, 0), (38, 12, 2), (36, 0, 0), (38, -12, -2))},
        hands=arms, feet={"r": step("r", 0.5), "l": step("l", 0)}, curl=claws, extra=turning(W, 1))

    # two rakes, right and then left
    def rake(s, side, down, ahead): return hand(s, (side, down * 0.3, ahead), (0, 0.1, -1))
    out["attack"] = dict(length=1.6, root=[(0, R["root"]), (0.3, (1, -3, 2)), (0.5, (-0.5, -5, -5)), (0.75, (-1, -5, -5)), (0.95, (0.8, -5.6, -9)), (1.15, (1, -5.4, -9)), (1.6, R["root"])],
        spine=arc(1.6, body=[(0.3, (-6, -22, 0)), (0.5, (-20, 20, 0)), (0.75, (-16, 30, 0)), (0.95, (-22, -20, 0)), (1.15, (-21, -30, 0))], chest=[(0.3, (0, -22, -6)), (0.5, (-20, 22, 4)), (0.75, (-10, 28, 6)), (0.95, (-22, -22, -4)), (1.15, (-20, -28, -4))], head=[(0.3, (14, 34, 0)), (0.5, (34, -34, 0)), (0.75, (24, -44, 0)), (0.95, (36, 32, 0)), (1.15, (34, 44, 0))]),
        hands={"r": [(0, *RR), (0.3, (23, 35, 1), hand("r", (-0.4, 0, -1), (0.5, 1, -0.3))), (0.42, (18, 28, -16), hand("r", (-1, -0.3, -0.2), (0.2, 0.2, -1))), (0.52, (-1, 17, -24), hand("r", (-0.8, -0.4, 0.5), (-0.6, -0.3, -0.8))), (0.75, (-6, 15, -17), hand("r", (-0.4, -0.4, 1), (-1, -0.4, -0.2))), (1.1, (14, 20, 2), hand("r", (-0.7, -0.4, 0.4), (0, -0.8, -0.6))), (1.6, *RR)],
               "l": [(0, *RL), (0.5, (-18, 25, 4), hand("l", (0.4, 0, -1), (-0.5, 0.6, -0.3))), (0.76, (-23, 35, 1), hand("l", (0.4, 0, -1), (-0.5, 1, -0.3))), (0.88, (-18, 27, -20), hand("l", (1, -0.3, -0.2), (-0.2, 0.2, -1))), (0.97, (1, 16, -28), hand("l", (0.8, -0.4, 0.5), (0.6, -0.3, -0.8))), (1.18, (6, 14, -21), hand("l", (0.4, -0.4, 1), (1, -0.4, -0.2))), (1.6, *RL)]},
        feet={"r": [(0, *R["r_foot"]), (0.55, *R["r_foot"]), (0.72, (6, 5, -3), sole(-8, 8)), (0.92, (6, 1.8, -12), sole(-6)), (1.25, (6, 1.8, -12), sole(-6)), (1.42, (6, 4, -4), sole(-14)), (1.6, *R["r_foot"])], "l": [(0, *R["l_foot"]), (0.25, (-5.8, 4.4, -5), sole(8, 8)), (0.46, (-6, 1.8, -10), sole(8)), (0.8, (-6, 1.8, -10), sole(8)), (0.95, (-6, 2.8, -7), sole(12, -26)), (1.2, (-6, 2.8, -7), sole(12, -26)), (1.6, *R["l_foot"])]},
        curl={s: [(0, CLAW), (0.3, 0.15), (0.6, 0.35), (0.9, 0.2), (1.6, CLAW)] for s in "rl"}, elbow={s: [(0, (k * 0.55, -0.35, 1)), (0.4, (k, 0, 0.3)), (1, (k, 0, 0.3)), (1.6, (k * 0.55, -0.35, 1))] for s, k in SIDE.items()}, extra=turning(1.6, 1))

    # rears up with both fists and brings them down: the ground answers with ice all around
    lift = {s: hand(s, (-k * 0.8, 0, -0.5), (0, 1, -0.1)) for s, k in SIDE.items()}
    pound = {s: hand(s, (-k, 0, 0.2), (0, -1, -0.2)) for s, k in SIDE.items()}
    out["slam"] = dict(length=2.2, root=[(0, R["root"]), (0.55, (0, 0.2, 2)), (0.85, (0, 0.6, 2.6)), (1.05, (0, -10.5, -4)), (1.45, (0, -11, -4)), (2.2, R["root"])],
        spine=arc(2.2, body=[(0.55, (12, 0, 0)), (0.85, (16, 0, 0)), (1.05, (-40, 0, 0)), (1.45, (-42, 0, 0))], chest=[(0.55, (16, 0, 0)), (0.85, (22, 0, 0)), (1.05, (-34, 0, 0)), (1.45, (-35, 0, 0))], head=[(0.55, (2, 0, 0)), (0.85, (-4, 0, 0)), (1.05, (46, 0, 0)), (1.45, (48, 0, 0))]),
        hands={s: [(0, *R[s]), (0.55, (k * 11, 50, 2), lift[s]), (0.85, (k * 10.5, 51.5, 4), lift[s]), (0.96, (k * 9.5, 40, -20), hand(s, (-k * 0.8, -0.6, -0.4), (0, 0.4, -1))), (1.05, (k * 8, 6.6, -24), pound[s]), (1.5, (k * 8, 6.2, -24), pound[s]), (1.8, (k * 12, 13, -17), R[s][1]), (2.2, *R[s])] for s, k in SIDE.items()},
        feet={"r": [(0, *R["r_foot"]), (0.9, *R["r_foot"]), (1.05, (6.4, 2.8, 5), sole(-18, -36)), (1.55, (6.4, 2.8, 5), sole(-18, -36)), (2.2, *R["r_foot"])], "l": [(0, *R["l_foot"]), (0.6, (-5.8, 5, -4), sole(8, 10)), (0.88, (-6, 6, -6), sole(8, 12)), (1.02, (-6.4, 1.8, -10), sole(8)), (1.6, (-6.4, 1.8, -10), sole(8)), (2.1, *R["l_foot"])]},
        curl={s: [(0, CLAW), (0.4, FIST), (1.5, FIST), (1.8, 0.3), (2.2, CLAW)] for s in "rl"}, elbow={s: [(0, (k * 0.55, -0.35, 1)), (0.55, (k, 0.1, -0.5)), (0.95, (k, 0.1, -0.3)), (1.05, (k, 0.2, 0.6)), (2.2, (k * 0.55, -0.35, 1))] for s, k in SIDE.items()}, shake=[(1.05, 1.45, 1.6)], extra=turning(2.2, 1))

    # the king's beam, from this body's own stance
    king = BM.specs(rig)["beam"]
    swap = lambda keys, a: [(t, a) if t in (0, 4.2) else (t, *k) for t, *k in keys]
    beam = king | {"root": swap(king["root"], R["root"]), "spine": {b: swap(king["spine"][b], R["spine"][b]) for b in BONES}, "extra": turning(4.2, 3)}
    low = hand("r", (-0.4, -0.5, 0.6), (0.6, -0.7, 0.3))
    beam["hands"] = {"r": [(0, *RR), (0.6, (17, 18, -2), low), (1.9, (20, 20, 7), low), (3.5, (20, 20, 7), low), (4.2, *RR)], "l": [(0, *RL)] + king["hands"]["l"][1:-1] + [(4.2, *RL)]}
    beam["curl"] = king["curl"] | {"r": [(0, CLAW), (1.9, 0.2), (3.5, 0.25), (4.2, CLAW)]}
    out["beam"] = beam
    return out


DUST = {  # when each part turns to dust, from the ground up to the crown, and the clouds that part leaves
    "foot": 3.3, "shin": 3.35, "leg": 3.5, "tabard": 3.5, "hand": 3.55, "body": 3.7, "forearm": 3.75, "cape": 3.9, "arm": 4.0, "chest": 4.15, "pauldron": 4.2, "neck": 4.45, "head": 4.75, "horns": 5.0}
CLOUDS = (("shin_r", 3.35), ("shin_l", 3.45), ("body", 3.7), ("forearm_r", 3.75), ("forearm_l", 3.85), ("chest", 4.15), ("pauldron_r", 4.25), ("pauldron_l", 4.35), ("head", 4.75), ("horns", 5.0))
END = 6.2


def death(rig):
    """One knee, the other knee, the strength leaves his arms and his neck; then he drifts away as ice dust, the body first and the head last."""
    R = STANCE
    both = {"r": KNEEL["r"], "l": ((-5.8, 2.8, 8), sole(10, -52))}
    knee, limp = {s: hand(s, (-k * 0.3, -1, 0), (-k * 0.1, -0.35, -1)) for s, k in SIDE.items()}, {s: hand(s, (-k * 0.2, 0.9, -0.3), (k * 0.35, -0.3, -1)) for s, k in SIDE.items()}
    spec = dict(length=END, name="death", root=[(0, R["root"]), (0.25, (0, -0.6, 3)), (0.45, (0, -1, 2.6)), (0.95, (1, -8.4, 0)), (1.05, (1, -9, 0)), (1.6, (0.8, -8.6, 0)), (2.0, (0, -9.2, 1)), (2.1, (0, -9.8, 1)), (3.0, (0, -10.4, 1.6))],
        spine={b: [(0, R["spine"][b])] + k for b, k in (
            ("body", [(0.25, (12, 12, 0)), (0.45, (11, 10, 0)), (1.0, (-18, 0, 7)), (1.6, (-10, 0, 5)), (2.05, (-14, 0, -3)), (2.4, (-8, 0, 0)), (3.0, (-16, 0, 2))]), ("chest", [(0.25, (14, 10, 0)), (1.0, (-20, 0, 6)), (1.6, (-8, 0, 3)), (2.05, (-16, 0, -4)), (2.4, (-8, 0, 0)), (3.0, (-20, 0, 3))]),
            ("neck", [(1.0, (-10, 0, 0)), (1.6, (-4, 0, 0)), (2.4, (-4, 0, 0)), (3.0, (-14, 0, 3))]), ("head", [(0.25, (20, 12, 10)), (1.0, (4, 0, -8)), (1.6, (24, -6, -4)), (2.05, (8, 0, 5)), (2.45, (26, 0, 0)), (3.0, (-8, 0, 8)), (3.1, (-5, 0, 8))]))},
        hands={s: [(0, *R[s]), (0.3, (k * 21, 27, -2), R[s][1])] + ([(0.95, (13, 6, -13), knee[s]), (1.7, (13, 8, -12), knee[s])] if s == "r" else [(1.0, (-12, 14, -16), knee[s]), (1.7, (-12, 14, -15), knee[s]), (2.05, (-13, 7, -11), knee[s])]) + [(2.4, (k * 13, 9, -10), knee[s]), (2.85, (k * 12.5, 3.4, -7.5), limp[s]), (2.95, (k * 12.6, 4, -7.5), limp[s]), (3.1, (k * 12.5, 3.4, -7.5), limp[s])] for s, k in SIDE.items()},
        feet={"r": [(0, *R["r_foot"]), (0.45, *R["r_foot"]), (0.95, *both["r"])], "l": [(0, *R["l_foot"]), (0.5, *R["l_foot"]), (0.9, *KNEEL["l"]), (1.6, *KNEEL["l"]), (2.0, *both["l"])]},
        curl={s: [(0, CLAW), (0.3, 0.1), (1.0, 0.6), (2.4, 0.4), (2.9, 0.22)] for s in "rl"}, elbow={s: [(0, (k * 0.55, -0.35, 1)), (0.95, (k, 0, 0.5)), (3, (k, 0, 0.7))] for s, k in SIDE.items()}, shake=[(0.95, 1.5, 1.3), (1.6, 1.95, 1), (2.05, 2.5, 1.2)],
        extra={"halo": lambda t: ((0, -10 * M.track([(0, 0), (2.4, 0), (3.1, 1)], t)[0], 0), (0, 0, -60 * min(t, 2.4)), np.full(3, max(1 - M.track([(0, 0), (2.2, 0), (3.0, 1)], t)[0], 1e-3))), "halo_blades": lambda t: ((0, 0, 0), (0, 0, 90 * min(t, 2.4)), np.ones(3))})
    frames = BM.build(rig, spec)
    still = round(3.2 / M.STEP)
    for n in [n for n in rig.at if n.split("_")[0] in DUST and n in rig.cubes]:  # parents come first
        start, c, rest = rig.world(n, frames[still]), (rig.world(n, frames[still]) @ rig.middle(n))[:3], rig.rest[n]
        at = DUST[n.split("_")[0]] + 0.08 * n.endswith("_l")
        for i in range(still, len(frames)):
            u = np.clip((i * M.STEP - at) / 0.55, 0, 1)
            m, back = np.eye(4), np.eye(4)
            m[:3, :3] *= max(1 - u ** 1.5, 0.02)
            m[:3, 3], back[:3, 3] = c + np.array([5, 3, 3]) * u * u, -c
            l = np.linalg.inv(rig.world(rig.up[n], frames[i])) @ m @ back @ start
            size = np.cbrt(np.linalg.det(l[:3, :3]))
            frames[i][n] = [(l @ np.append(rig.at[n], 1))[:3] - rig.at[n], M.euler(l[:3, :3] / size) - rest, np.full(3, float(size))]
    for i, (n, at) in enumerate(CLOUDS):
        c, o = (rig.world(n, frames[still]) @ rig.middle(n))[:3], rig.at[f"dust_{i}"]
        root = np.array([f["root"][0] for f in frames])
        for j, f in enumerate(frames):
            t = j * M.STEP - at
            u = np.clip(t / 1.15, 0, 1)
            drift = np.array([20 * u * u, 7 * u + 7 * u * u, 9 * u * u + 2 * np.sin(5 * u)])
            f[f"dust_{i}"] = [c + drift - o - root[j], np.array([0, 60 * u, 25 * u]), np.full(3, float(max(np.clip(t / 0.25, 0, 1) * (0.55 + 0.9 * u) * (1 - u ** 4), 1e-3)))]
    M.scale(frames, "mist", lambda t: 1 + 0.5 * float(np.clip((t - 3.3) / 0.6, 0, 1)) if t < 5 else float(np.clip((END - t) / 1.2, 0, 1)) * 1.5)
    rig.write("death", frames)


def main():
    rig = BM.Rig(NAME, 2)
    rig.animate(specs(rig), BM.LOOPS)
    emerge(rig), death(rig)
    rig.save()


SCENES = {"shed": f"frozen_boss:shed+{NAME}:emerge", "ice_idle": f"{NAME}:idle", "ice_walk": f"{NAME}:walk", "ice_attack": f"{NAME}:attack", "ice_slam": f"{NAME}:slam", "ice_beam": f"{NAME}:beam", "ice_death": f"{NAME}:death"}

if __name__ == "__main__":
    import tempo
    model(), main()
    tempo.add(f"{NAME}.bbmodel")
    with ProcessPoolExecutor() as pool:
        for s in sys.argv[1:] or SCENES: BM.gif(pool, SCENES[s], f"boss_{s}", yaws=(-30, 55))
