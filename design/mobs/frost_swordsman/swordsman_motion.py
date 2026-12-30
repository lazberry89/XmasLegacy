"""Animations of the frost swordsman, in the units of swordsman_model.py. Spines are keyed as angles, hands and feet as places the limbs are solved to reach, the
sword by where it points and where its edge looks; cloth is simulated and trails of light are laid into the plane the blade really moves in.
Baked every 0.05 s. +x leans the body back, +y turns the front to -X (its left), -Z is the front.

Moves:  arrive (his whirl at its end) | idle walk | attack_1 attack_2 | whirl (red) | wave_1 wave_2 wave_3 (blue) | draw (gold) | change (into phase 2) | vanish ambush deflect | death
        <move>_frost is the same move with light-blue trails, for phase 2. wave_2 starts in the pose wave_1 holds from LINK on, wave_3 in that of wave_2,
        attack_2 in that of attack_1: start the next one then to chain them, or let the move play out to its end.
Auras:  aura_<red|blue|gold>_<1|2|3> (how full the blade is) and aura_frost move only the light on blade and body. They have to loop ABOVE the moves
        (higher priority, as every move hides the light) and be stopped at the start of vanish.
Grave:  swordsman_grave has one animation, drag, that starts together with death: the circle and the arms that pull him under.
Usage: python swordsman_motion.py [scene ...]   (writes the animations into the models, then a gif of each scene)"""
import json, sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import numpy as np
from PIL import Image

import swordsman_model as S  # first: it finds the modules of design/mobs/frozen
import boss_motion as BM
import effects as E
import motion as M
from boss_motion import axe_turn, hand, rot, slerp, smooth, unit
from shot import faces, shoot, turn

HERE = Path(__file__).parent
BM.HERE = HERE
STEP, SIDE = M.STEP, S.SIDE
GRIP = rot(-90, 0, 0)
LINK = {"attack_1": 0.85, "wave_1": 0.95, "wave_2": 0.75}  # from here to the end of the hold the next move of the chain fits on
CUT = {"attack_1": 0.5, "attack_2": 0.4, "whirl": 1.45, "wave_1": 0.55, "wave_2": 0.35, "wave_3": 0.5, "draw": 1.4, "ambush": 0.6}  # when the blade lands or the wave leaves
# The moves are drawn at a calm pace and written faster: (tick drawn, tick in the game). The warning shrinks a little, what comes after the blow a lot. As in SwordsmanFight.
TEMPO = {"attack_1": ((0, 0), (10, 8), (17, 13), (27, 21)), "attack_2": ((0, 0), (8, 7), (25, 19)), "whirl": ((0, 0), (29, 24), (72, 50)), "draw": ((0, 0), (28, 22), (40, 32), (56, 43)),
         "wave_1": ((0, 0), (11, 9), (19, 16), (29, 24)), "wave_2": ((0, 0), (7, 6), (15, 13), (25, 21)), "wave_3": ((0, 0), (10, 8), (34, 25)), "ambush": ((0, 0), (12, 12), (36, 27))}
LIGHTS = [f"{k}_{c}" for c in S.AURA for k in ("flame", "aura", "arc", "gather")] + ["breath", "splay_r"]


def game(name, t, back=False):
    """When in the game a drawn moment comes, in seconds; back: the other way round."""
    drawn, played = zip(*TEMPO.get(name.removesuffix("_frost"), ((0, 0), (999, 999))))
    return float(np.interp(t * 20, *((played, drawn) if back else (drawn, played)))) / 20


def paced(name, frames):
    out = []
    for i in range(round(game(name, (len(frames) - 1) * STEP) / STEP) + 1):
        x = game(name, i * STEP, True) / STEP
        a, b, u = frames[int(x)], frames[min(int(x) + 1, len(frames) - 1)], x - int(x)
        f = {}
        for n in a:
            (p, q, s), (p1, q1, s1) = a[n], b.get(n, a[n])
            way = (np.asarray(q1) - q + 180) % 360 - 180
            f[n] = [p + (p1 - p) * u, q + way * u if np.abs(way).max() <= 90 else q if u < 0.5 else q1, s + (np.asarray(s1) - s) * u]  # over 90 it is the same pose written with other angles
        out.append(f)
    return out


# --- poses -------------------------------------------------------------------------------------------------------------------------------------
def sole(yaw=0, pitch=0): return rot(0, yaw, 0) @ rot(pitch, 0, 0)
def sword(at, way, edge): return (*at, *unit(way), *unit(edge))
def free(at, palm, fingers): return (*at, *unit(palm), *unit(fingers))


def swing(at, blade, way, tilt=0, centre=(1, 35, -2), r=14, up=0):
    """The right hand on a circle around the chest at `at` degrees (0 front, + its right), the blade pointing to `blade` degrees; way: +1 cuts to its right, -1 to its left."""
    T, a, b = rot(0, 0, tilt), np.radians(at), np.radians(blade)
    return sword(np.array(centre) + T @ (np.sin(a) * r, up, -np.cos(a) * r), T @ (np.sin(b), up / 20, -np.cos(b)), T @ (np.cos(b) * way, 0, np.sin(b) * way))


READY = dict(root=(0, -3.6, 0), yaw=0, body=(-5, -12, 0), chest=(-9, -10, 0), neck=(-3, 4, 0), head=(10, 19, 3), r=sword((14, 22, -2), (0.6, -0.42, 0.6), (0.1, -1, -0.5)), l=free((-9, 28, -5), (1, 0, 0), (0, -0.4, -1)),
             rf=((6, 2, -6.5), sole(-10)), lf=((-6.5, 2, 6), sole(32)), grab=1, both=0, case=(0, 0), tip=(0, 0, 0), er=(0.6, -0.3, 1), el=(-0.8, -0.2, 0.8))
LUNGE_L = dict(rf=((6, 3, 11), sole(-34, -24)), lf=((-6, 2, -11), sole(6)))
LUNGE_R = dict(rf=((5, 2, -13), sole(-4)), lf=((-7, 3, 11), sole(34, -24)))
KNEEL = dict(root=(0, -13, 0), rf=((6, 4.6, 11), sole(-10, -72)), lf=((-7, 2, -10.5), sole(16)))
KNEES = dict(root=(0, -15.2, 0), rf=((4.8, 4.4, 7.5), sole(-8, -76)), lf=((-4.8, 4.4, 7.5), sole(8, -76)))
HELD_1 = dict(READY, root=(0, -5.5, -3), body=(-8, 22, 0), chest=(-12, 26, 0), head=(12, -36, 0), r=swing(-62, -118, -1, 24, r=13), grab=1, er=(0.7, -0.6, 0.2), **LUNGE_L)
WAVED_1 = dict(READY, root=(0, -6, -3), body=(-6, 24, 0), chest=(-8, 28, 0), head=(8, -40, 0), r=swing(-64, -112, -1, -28, r=13), grab=1, er=(0.7, -0.6, 0.2), **LUNGE_L)
WAVED_2 = dict(READY, root=(0, -5, -5), body=(-6, -20, 0), chest=(-6, -24, 0), head=(8, 34, 0), r=swing(80, 118, 1, 28, r=16), er=(0.6, -0.5, 0.7), **LUNGE_R)
STAB = dict(r=sword((0.6, 26, -13), (0, -1, -0.05), (0.8, 0, -0.6)), l=free((-1, 31, -13), (1, 0, 0), (0, 0, -1)), both=1, grab=0, er=(0.8, -0.9, 0.4), el=(-0.8, -0.9, 0.4))
BOWED = dict(KNEES, body=(-10, 0, 0), chest=(-13, 0, 0), neck=(-5, 0, 0), head=(5, 0, 0), **STAB)


FALL, HILT = unit((-0.1, -1, -0.3)), (3.4, 34.3, 5.3)  # how the blade comes down, and where its hilt stops: it stands in the ground at the place he was called to
EMERGE = [("hand_r", None, 1.1), ("forearm_r", "hand_r", 1.3), ("arm_r", "forearm_r", 1.55), ("pauldron_r", None, 1.8), ("chest", "arm_r", 1.85), ("neck", None, 2.05), ("head", None, 2.1), ("scarf", None, 2.1), ("arm_l", None, 2.2), ("pauldron_l", None, 2.25), ("body", "chest", 2.2),
          ("forearm_l", None, 2.4), ("leg_r", None, 2.4), ("leg_l", None, 2.45), ("hand_l", None, 2.6), ("shin_r", None, 2.6), ("shin_l", None, 2.65), ("foot_r", None, 2.8), ("foot_l", None, 2.85)]  # (bone, the joint it grows from if not its own, when)


def moves():
    out = {}
    out["idle"] = dict(length=4, keys=[(0, READY), (1.2, dict(head=(9, 23, 3), chest=(-9, -11, 1), r=sword((14.2, 22.6, -2), (0.62, -0.4, 0.58), (0.1, -1, -0.5)))), (2.3, dict(head=(10, 8, -2), chest=(-9, -8, -1))), (3.1, dict(head=(10, 10, -1))), (4, READY)], heave=lambda t: 1.3 * np.sin(np.pi * t))

    # the blade trails at his side; the planted foot goes back at an even pace
    n, keys = 14, []
    for i in range(n + 1):
        t, k = 1.4 * i / n, {}
        for s, off in (("rf", 0), ("lf", 0.5)):
            p = (i / n + off) % 1
            x = 4.2 if s == "rf" else -4.2
            if p < 0.5: k[s] = ((x, 2, -9 + 36 * p), sole(-x * 3, -30 * max(0, p - 0.36) / 0.14))
            else:
                u = (p - 0.5) * 2
                k[s] = ((x, 2 + 5.5 * np.sin(np.pi * u) ** 1.2, 9 - 18 * u * u * (3 - 2 * u)), sole(-x * 3, -30 * (1 - u) ** 2 + 16 * u * u))
        q = 2 * np.pi * i / n
        k |= dict(root=(1.1 * np.sin(q), -4 + 1.1 * np.cos(2 * q + 2.4), 0), body=(-11, 9 * np.cos(q), 2 * np.sin(q)), chest=(-11, -10 - 11 * np.cos(q), -1.5 * np.sin(q)), neck=(-4, 4, 0), head=(19, 6 + 4 * np.cos(q), 0),
                  r=sword((13.5, 22.5 + 0.6 * np.cos(2 * q), -1 + 3 * np.cos(q)), (0.5, -0.42, 0.75), (0.1, -1, -0.4)))
        keys.append((t, dict(READY, **k)))
    out["walk"] = dict(length=1.4, keys=keys, wind=(0, 0, 14))

    # plain cuts: down across to its left, and back up along the same line
    out["attack_1"] = dict(length=1.35, colour="white", arcs=[(0.45, 0.62)], keys=[(0, READY),
        (0.36, dict(root=(0, -1.4, 2.5), body=(6, -24, 0), chest=(8, -28, 0), head=(-6, 46, 0), r=sword((13, 46, 3), (0.55, 0.6, 0.65), (0.3, 0.6, -0.8)), er=(1, 0.2, 0.6), lf=((-5.6, 5, -2), sole(10, 10)), rf=((6, 2, 3), sole(-30)))),
        (0.43, dict(root=(0, -1.6, 2), chest=(8, -26, 0), r=sword((14, 47, 0), (0.75, 0.6, 0.5), (0.1, 0.4, -0.9)))), (0.48, dict(r=swing(62, 88, -1, 24, r=17), root=(0, -3, 0))), (0.53, dict(r=swing(22, 26, -1, 24, r=17), body=(-6, 10, 0), chest=(-10, 6, 0), head=(12, -8, 0))),
        (0.58, dict(r=swing(-24, -48, -1, 24, r=15), lf=LUNGE_L["lf"], rf=LUNGE_L["rf"])), (0.66, HELD_1 | dict(root=(0, -6.6, -3.6), chest=(-15, 31, 0), r=swing(-68, -127, -1, 24, r=13))), (0.82, HELD_1), (0.95, HELD_1), (1.35, READY)])
    out["attack_2"] = dict(length=1.25, colour="white", arcs=[(0.35, 0.52)], keys=[(0, HELD_1),
        (0.2, dict(root=(0, -7, -2), body=(-12, 26, 0), chest=(-18, 32, 0), r=swing(-66, -132, 1, 30, r=13), head=(18, -42, 0))), (0.32, dict(r=swing(-60, -112, 1, 30, r=13.5), rf=((5.5, 5, 0), sole(-10, 6)))), (0.38, dict(r=swing(-26, -44, 1, 30, r=16))),
        (0.43, dict(r=swing(18, 24, 1, 30, r=17.5), body=(-6, 0, 0), chest=(-4, -4, 0), head=(10, 4, 0))), (0.49, dict(r=swing(58, 82, 1, 30, r=17.5), rf=((5, 2, -13), sole(-4)))), (0.6, dict(root=(0, -5.6, -5.4), body=(-2, -22, 0), chest=(2, -26, 0), head=(4, 42, 0), r=swing(84, 122, 1, 30, r=16), **LUNGE_R)),
        (0.85, dict(root=(0, -5.6, -5.4), body=(-2, -22, 0), chest=(2, -26, 0), head=(4, 42, 0), r=swing(86, 126, 1, 30, r=16), **LUNGE_R)), (1.25, READY)])

    # red: the blade held high draws energy in, then he turns once all the way round and sinks onto one knee as he cuts
    high = dict(root=(0, -2.6, 1), body=(3, 0, 0), chest=(8, 0, 0), neck=(4, 0, 0), head=(8, 0, 0), r=sword((3, 55, -1), (0, 1, 0.1), (0, 0.1, -1)), both=1, grab=0, er=(1, 0.3, -0.5), el=(-1, 0.3, -0.5), rf=((8, 2, 3.5), sole(-30)), lf=((-8, 2, -3), sole(20)))
    down = dict(KNEEL, yaw=360, body=(-14, 12, 0), chest=(-16, 16, 0), neck=(-4, 0, 0), head=(16, -18, 0), r=swing(14, -14, -1, 0, (3, 27, -3), 16, -5), both=0, grab=0, l=free((-15, 19, 7), (0.2, -1, 0), (-0.8, -0.2, 0.6)), er=(0.8, 0.4, 0.4))
    out["whirl"] = dict(length=3.6, colour="red", flat=True, heave=lambda t: -2.2 * np.sin(np.clip((t - 2.05) / 0.85, 0, 1) * np.pi) ** 2, gather=(0.42, 1.34), arcs=[(1.42, 1.86)], shake=[(0.6, 1.34, 0.8)], keys=[(0, READY), (0.2, dict(r=sword((11, 38, -13), (0.2, 0.9, -0.4), (0, -0.3, -1)), er=(1, -0.3, 0.3), grab=0, both=0, l=free((-4, 40, -14), (1, 0, 0), (0, 0.5, -1)))),
        (0.42, high), (1.24, high | dict(root=(0, -3.6, 1.6), chest=(11, 0, 0), r=sword((3, 56, 0.5), (0, 1, 0.18), (0, 0.18, -1)))), (1.36, dict(yaw=-34, both=0.6, root=(0, -4, 0), body=(-4, -20, 0), chest=(-4, -26, 0), head=(4, 30, 0), r=sword((13, 44, 2), (0.8, 0.45, 0.5), (0.3, 0, -1)))),
        (1.42, dict(yaw=0, both=0, r=swing(84, 108, -1, 0, (2, 36, 0), 17, -4), l=free((-15, 33, 4), (0, -1, 0), (-1, 0, 0.3)), er=(0.7, -0.4, 0.8), el=(-0.6, -0.8, 0.4), rf=((6, 3, 4), sole(-20, -10)), lf=((-6, 2, -3), sole(14)))),
        (1.62, dict(yaw=180, root=(0, -8, 0), r=swing(80, 92, -1, 0, (2, 32, 0), 17.5, -6))), (1.82, dict(yaw=346, root=(0, -12.6, 0), r=swing(52, 46, -1, 0, (3, 27, -2), 17, -5))), (1.98, down), (2.8, down | dict(root=(0, -13.5, 0), chest=(-19, 16, 0))),
        (3.15, dict(yaw=360, root=(0, -8, 0), rf=((5, 5, 2), sole(-10, 4)), r=sword((14, 24, -6), (0.7, -0.3, -0.4), (0.1, -1, 0)))), (3.6, READY | dict(yaw=360))])

    # he comes: his blade falls out of the sky, he grows from the hand that holds it, pulls it out as he lands and goes straight into the whirl
    hang, late = dict(READY, root=(-0.6, 15.6, 25), body=(-42, 12, 5), chest=(-8, 6, 2), neck=(4, 0, 0), head=(36, -14, -4), r=sword(HILT, FALL, (0.2, 0.28, -1)), both=0, grab=0, l=free((-20, 50, 29), (0.2, -1, 0.1), (-0.8, -0.1, 0.6)),
                      rf=((4.8, 33, 22), sole(-8, -40)), lf=((-4.4, 31, 49), sole(6, -78)), er=(1, 0.1, 0.6), el=(-0.5, -0.6, 0.8)), 3.4
    w = out["whirl"]
    out["arrive"] = dict(length=w["length"] + late, colour="red", flat=True, heave=lambda t: w["heave"](t - late), stuck=3.5, flight=0.6, emerge=EMERGE, puff=0.6, gather=(3.9, 4.74), shake=[(4.2, 4.74, 0.8)], arcs=[(a + late, b + late) for a, b in w["arcs"]], wind=(0, 7, 0), keys=[
        (0, hang | dict(root=(-0.6, 15.6, 25))), (1.1, hang | dict(root=(-0.6, 15.6, 25), head=(28, -14, -4))), (2.3, hang | dict(root=(-0.3, 14.4, 24.4), lf=((-4.8, 29, 50), sole(8, -82)))), (2.9, hang | dict(root=(-0.6, 15.8, 25), head=(40, -10, -4), l=free((-20, 52, 28), (0.2, -1, 0.1), (-0.8, 0.1, 0.6)))),
        (3.35, hang | dict(root=(-1, 13.5, 23), body=(-44, 14, 4), chest=(-18, 8, 2), rf=((5, 28, 16), sole(-8, -24)), lf=((-4.4, 25, 41), sole(6, -66)))),
        (3.62, dict(root=(0, 17, 13), body=(-14, 0, 0), chest=(4, -6, 0), head=(14, 2, 0), r=sword((7, 49, 0), (0.12, -1, -0.42), (0.1, 0.4, -1)), rf=((7, 24, 9), sole(-14, -16)), lf=((-6, 21, 23), sole(12, -40)), l=free((-18, 48, 8), (0.2, -1, 0), (-0.9, 0.3, 0.2)))),
        (3.76, dict(root=(0, 9, 7), body=(-16, -8, 0), chest=(-10, -12, 0), head=(20, 14, 0), r=sword((11, 41, -13), (0.45, -0.1, -1), (0.1, 1, -0.1)), rf=((8, 13, 6), sole(-26, -6)), lf=((-7.6, 11, 7), sole(18, -16)), l=free((-17, 45, -2), (0.2, -1, 0), (-0.9, 0.3, -0.2)))),
        (3.9, dict(root=(0, -8.5, 1.5), body=(-14, -4, 0), chest=(-14, -8, 0), head=(24, 8, 0), r=sword((10, 42, -12), (0.25, 0.75, -0.7), (0, -0.7, -0.75)), rf=((8, 2, 3.5), sole(-30)), lf=((-8, 2, -3), sole(20)), l=free((-10, 34, -12), (0.8, -0.4, 0), (0, 0.4, -1)))),
        (4.0, dict(root=(0, -9, 1.5))), (4.22, high), *((t + late, k) for t, k in w["keys"] if t > 1.2)])

    # blue: three crescents, each cut starting where the last one ended
    out["wave_1"] = dict(length=1.45, colour="blue", arcs=[(0.48, 0.65)], keys=[(0, READY),
        (0.38, dict(root=(0, -5, 3), body=(-2, -30, 0), chest=(-2, -36, 0), head=(4, 58, 0), r=swing(112, 168, -1, -28, r=15), er=(0.5, -0.5, 1), rf=((6, 2, 5), sole(-40)), lf=((-5.5, 4.6, -3), sole(8, 8)))), (0.46, dict(root=(0, -5, 1), r=swing(96, 138, -1, -28, r=16), chest=(-2, -32, 0))),
        (0.52, dict(r=swing(50, 58, -1, -28, r=18))), (0.57, dict(r=swing(8, -8, -1, -28, r=18), body=(-6, 4, 0), chest=(-8, 4, 0), head=(10, -2, 0), lf=LUNGE_L["lf"], rf=LUNGE_L["rf"])), (0.62, dict(r=swing(-32, -66, -1, -28, r=15.5))), (0.7, WAVED_1 | dict(root=(0, -7, -3.6), chest=(-10, 33, 0), r=swing(-70, -122, -1, -28, r=13))), (0.9, WAVED_1), (1.05, WAVED_1), (1.45, READY)])
    out["wave_2"] = dict(length=1.25, colour="blue", arcs=[(0.3, 0.47)], keys=[(0, WAVED_1),
        (0.2, dict(r=swing(-68, -150, 1, 28, r=13), body=(-8, 28, 0), chest=(-10, 34, 0), root=(0, -7, -1), rf=((5.6, 5, 2), sole(-14, 6)))), (0.28, dict(r=swing(-62, -124, 1, 28, r=13.5))), (0.34, dict(r=swing(-26, -44, 1, 28, r=16.5), body=(-6, 10, 0), chest=(-8, 8, 0))),
        (0.39, dict(r=swing(14, 20, 1, 28, r=18), head=(8, 0, 0), rf=LUNGE_R["rf"])), (0.44, dict(r=swing(50, 72, 1, 28, r=18))), (0.54, WAVED_2 | dict(root=(0, -6, -5.6), chest=(-6, -29, 0), r=swing(84, 128, 1, 28, r=16))), (0.72, WAVED_2), (0.85, WAVED_2), (1.25, READY)])
    low = dict(root=(0, -9.5, -6), body=(-18, 4, 0), chest=(-20, 4, 0), neck=(-4, 0, 0), head=(26, -6, 0), r=sword((3, 20, -20), (0, -0.28, -1), (0, -1, 0.28)), both=1, grab=0, er=(1, -0.2, 0.4), el=(-1, -0.2, 0.4), **LUNGE_L)
    out["wave_3"] = dict(length=1.7, colour="blue", arcs=[(0.43, 0.6)], keys=[(0, WAVED_2),
        (0.22, dict(r=sword((13, 47, 1), (0.5, 0.8, 0.4), (0, 0.4, -1)), body=(2, -10, 0), chest=(6, -12, 0), head=(0, 20, 0), er=(1, 0.2, 0), l=free((-3, 46, -8), (1, 0, 0), (0, 1, -0.3)), grab=0, both=0, lf=((-6, 5, 0), sole(14, 4)), root=(0, -2, 0))),
        (0.4, dict(r=sword((3, 55, 4), (0, 0.55, 1), (0, 1, -0.55)), both=1, body=(8, 0, 0), chest=(14, 0, 0), head=(-8, 0, 0), root=(0, -1.2, 1), er=(1, 0.3, -0.4), el=(-1, 0.3, -0.4), lf=((-6, 7, -5), sole(8, 14)), rf=LUNGE_L["rf"])),
        (0.46, dict(r=sword((3, 55, -8), (0, 1, 0.05), (0, 0.05, -1)))), (0.51, dict(r=sword((3, 44, -18), (0, 0.55, -1), (0, -1, -0.55)), chest=(-4, 0, 0), lf=((-6, 2, -11), sole(6)))), (0.57, low), (1.15, low), (1.7, READY)])

    # gold: the blade goes home, he kneels, and leaves the sheath with the whole body behind it
    coil = dict(KNEEL, body=(-16, 14, 0), chest=(-20, 16, 0), neck=(-2, 0, 0), head=(26, -28, 0), case=(1, 0), tip=(24, 0, 0), grab=1, er=(0.6, 0.5, -0.8), r=READY["r"])
    done = dict(root=(0, -11, -4), body=(-10, -18, 0), chest=(-10, -26, 0), neck=(0, 0, 0), head=(14, 42, 0), r=swing(84, 104, 1, -4, (3, 32, 0), 17.5), er=(0.5, -0.6, 0.8), grab=1, tip=(10, 0, 0), rf=((5, 2, -16), sole(-2)), lf=((-7, 4, 15), sole(26, -46)))
    out["draw"] = dict(length=2.8, colour="gold", arcs=[(1.4, 1.62)], shake=[(1.05, 1.38, 0.5)], travel=[(0, 0), (1.38, 0), (1.45, -22), (1.6, -76), (1.75, -92), (2.0, -98), (2.8, -98)],
        keys=[(0, READY), (0.25, dict(r=sword((8, 38, -17), (-0.4, 0.75, -0.3), (0.3, 0, -1)), body=(-4, 6, 0), chest=(-8, 8, 0), head=(10, -8, 0), er=(1, 0, 0), case=(0, 19))), (0.42, dict(case=(1, 19), tip=(14, 0, 0), chest=(-10, 0, 0))), (0.5, dict(case=(1, 17))), (0.78, dict(case=(1, 0), root=(0, -5, 0), rf=((5, 4, 3), sole(-10, -10)))),
              (1.0, coil), (1.36, coil | dict(root=(0, -14, 1.4), body=(-19, 18, 0))), (1.4, dict(case=(1, 6), root=(0, -13, -3))), (1.45, dict(case=(0, 20), r=swing(-24, -62, 1, -4, (2, 30, -2), 17), root=(0, -11, -7), body=(-20, 10, 0), chest=(-18, 6, 0), rf=((5, 7, -4), sole(-2, 20)), lf=((-6, 4, 12), sole(16, -40)), er=(0.8, -0.2, 0.4))),
              (1.5, dict(r=swing(12, 4, 1, -4, (2, 31, -1), 18.5), body=(-16, -4, 0), chest=(-14, -8, 0), head=(18, 10, 0))), (1.55, dict(r=swing(48, 62, 1, -4, (3, 32, 0), 18.5), rf=((5, 2, -16), sole(-2, 6)))), (1.68, done), (2.2, done | dict(root=(0, -10.4, -4))), (2.8, READY)])

    # into phase 2: down on both knees behind the blade, breath by breath up again, and the cold breaks out
    gasps = [(1.75, 0.62), (2.4, 0.66), (3.1, 0.75), (3.9, 0.9), (4.85, 1.0)]

    def panting(t): return sum((-4.6 + 0.4 * i) * np.sin(np.clip((t - a) / l, 0, 1) * np.pi) ** 2 * (1 if i < 4 else -0.4) for i, (a, l) in enumerate(gasps))
    burst = dict(root=(0, -1.8, 0), body=(4, 0, 0), chest=(14, -6, 0), neck=(4, 0, 0), head=(10, 4, 0), r=sword((17, 27, -6), (0.75, -0.35, -0.35), (0.1, -1, 0)), l=free((-17, 28, -5), (0.3, 0, -1), (-0.4, -1, -0.2)), both=0, grab=0, rf=((7, 2, -4), sole(-22)), lf=((-7, 2, 3), sole(26)), er=(0.7, -0.2, 0.9), el=(-0.8, -0.2, 0.9))
    out["change"] = dict(length=7.6, colour="frost", heave=panting, breath=[a + l * 0.45 for a, l in gasps], shake=[(1.3, 4.6, 0.35), (5.95, 6.7, 1.0)], rise=(5.7, 6.15), keys=[(0, READY), (0.3, dict(root=(0, -5, 4), body=(-16, 12, 6), chest=(-20, 10, 4), head=(-8, 4, 8), r=sword((14, 22, -6), (0.5, -0.7, -0.2), (0, -0.3, -1)), rf=((6, 2, 3), sole(-20)), lf=((-6, 2, 8), sole(30)), grab=0.5)),
        (0.62, dict(root=(0, -4, 1), body=(-2, 0, -3), chest=(2, -4, 0), head=(0, 4, -4), r=sword((4, 46, -13), (0, -1, -0.15), (0, -0.15, -1)), l=free((-3, 48, -13), (1, 0, 0), (0, 0, -1)), both=1, grab=0, er=(1, 0.3, 0), el=(-1, 0.3, 0))), (0.82, STAB | dict(root=(0, -9, 0), body=(-14, 0, 0), chest=(-16, 0, 0), rf=((5, 3, 3), sole(-8, -30)), lf=((-5, 2, -4), sole(8)))),
        (1.1, BOWED | dict(root=(0, -15.8, 0), chest=(-19, 0, 0), head=(-6, 0, 0))), (1.4, BOWED), (4.7, BOWED | dict(head=(8, 0, 0))), (5.05, BOWED | dict(root=(0, -14.4, 0), chest=(-12, 0, 0), neck=(-2, 0, 0), head=(12, 0, 0))), (5.35, STAB | dict(root=(0, -13, 0), body=(-12, 0, 0), chest=(-14, 0, 0), head=(20, 0, 0), lf=((-5.4, 2, -8), sole(10)), rf=KNEELR)),
        (5.75, STAB | dict(root=(0, -4, 0), body=(-10, 0, 0), chest=(-14, 0, 0), head=(18, 0, 0), rf=((6, 2, 3), sole(-20)), lf=((-5.6, 2, -6), sole(12)))), (5.95, dict(r=sword((4, 48, -11), (0.1, -1, -0.2), (0, -0.2, -1)), body=(2, 0, 0), chest=(4, 0, 0), head=(8, 0, 0), both=0.7, root=(0, -1, 1))),
        (6.15, burst), (6.8, burst | dict(chest=(17, -6, 0), root=(0, -1.2, 0))), (7.6, READY)])

    # phase 2
    sign = dict(root=(0, -4.5, 0), body=(-4, 0, 0), chest=(-6, 0, 0), head=(8, 0, 0), r=sword((3.5, 36, -15), (0, 1, 0), (0, 0, -1)), l=free((-2.5, 37, -14.5), (1, 0, 0), (0, 1, -0.2)), grab=0, er=(1, -0.5, 0.2), el=(-1, -0.5, 0.2), rf=((4, 2, -2), sole(-10)), lf=((-4, 2, 2), sole(16)))
    out["vanish"] = dict(length=3, keys=[(0, READY), (0.28, sign), (0.5, sign | dict(root=(0, -6, 0), chest=(-10, 0, 0))), (3, sign)], gone=(0.5, 0.55), puff=0.45, end=(2.8, 3.0), loose=[(0.6, (0, 0, 0)), (1.0, (-1, 3, 2)), (1.6, (3, -3, 4)), (2.2, (-3, -7, 6)), (2.8, (2, -14, 10)), (3.0, (3, -15, 14))])
    leap = dict(root=(0, 5, 5), body=(8, -16, 0), chest=(14, -20, 0), head=(-12, 32, 0), r=sword((11, 53, 4), (0.35, 0.7, 0.7), (0.1, 0.7, -0.8)), er=(1, 0.3, 0.3), grab=0, l=free((-13, 40, -12), (0, -1, -0.4), (-0.3, 0.2, -1)), rf=((6, 8, 8), sole(-20, -30)), lf=((-6, 12, -6), sole(6, 10)), both=0)
    out["ambush"] = dict(length=1.8, colour="frost", arcs=[(0.55, 0.74)], born=(0, 0.05), puff=0, keys=[(0, leap), (0.42, leap | dict(root=(0, 6.5, 3), chest=(18, -22, 0))), (0.53, dict(root=(0, 1, 0), r=sword((13, 48, -2), (0.7, 0.75, 0.3), (0.1, 0.4, -0.9)), lf=((-6, 6, -9), sole(6, 12)))), (0.59, dict(r=swing(48, 64, -1, 38, r=17.5))), (0.64, dict(r=swing(6, -2, -1, 38, r=17), body=(-10, 8, 0), chest=(-14, 8, 0), head=(16, -8, 0), root=(0, -5, -2), **LUNGE_L)),
        (0.7, dict(r=swing(-34, -62, -1, 34, r=14.5))), (0.8, HELD_1 | dict(root=(0, -9, -4))), (1.3, HELD_1 | dict(root=(0, -8.4, -4))), (1.8, READY)])
    out["deflect"] = dict(length=0.6, colour="frost", arcs=[(0.1, 0.25)], keys=[(0, READY), (0.08, dict(r=swing(70, 74, -1, -25, r=16), er=(1, -0.2, 0.4))), (0.13, dict(r=swing(34, 20, -1, -25, r=17), chest=(-4, 4, 0))), (0.18, dict(r=swing(-6, -42, -1, -25, r=16), chest=(-4, 14, 0), body=(-3, 4, 0), head=(6, -8, 0))), (0.3, dict(r=swing(-20, -64, -1, -25, r=15), chest=(-4, 17, 0))), (0.6, READY)])

    # he gives in on his knees, and what lies below comes for him: first his left hand is torn off the blade, then his right one. The blade stays (see dig)
    def sunk(d, **k): return dict(KNEES, root=(0, -15.2 - d, 0), rf=((4.8, 4.4 - d, 7.5), KNEES["rf"][1]), lf=((-4.8, 4.4 - d, 7.5), KNEES["lf"][1]), neck=(-3, 0, 0), **k)
    torn = dict(both=0, l=free((-17, 21, 1), (0, -1, -0.3), (-0.8, 0.5, -0.3)), el=(-0.6, -0.8, 0.5))
    out["death"] = dict(length=11, heave=lambda t: -1.6 * np.sin(np.clip((t - 1.4) / 0.9, 0, 1) * np.pi) ** 2, breath=[1.8, 3.55], hold=True, gone=(6.95, 7), planted=1.0, slip=(5.12, 5.27), hole=3.9,
        shake=[(0.05, 0.5, 2.5), (2.95, 4.05, 1.6), (4.1, 5.2, 2.2), (5.2, 6.4, 1.2)], keys=[(0, READY), (0.3, dict(root=(0, -4, 5), body=(8, 14, 6), chest=(12, 10, 6), head=(-16, 6, 10), r=sword((15, 24, -4), (0.6, -0.6, -0.2), (0, -0.3, -1)), grab=0, l=free((-7, 34, -9), (0.2, 0, 1), (1, 0.3, 0)), rf=((6, 2, 4), sole(-20)), lf=((-6, 2, 9), sole(30)))),
        (0.75, dict(root=(0, -6, 1), body=(-8, 0, -3), chest=(-10, 0, 0), head=(-4, 0, -4), r=sword((3, 42, -13), (0, -1, -0.12), (0, -0.12, -1)), both=1, l=free((-2, 45, -13), (1, 0, 0), (0, 0, -1)), er=(1, 0.3, 0), el=(-1, 0.3, 0))), (1.0, STAB | dict(root=(0, -10, 0), body=(-14, 0, 0), chest=(-16, 0, 0), rf=((5, 3, 4), sole(-8, -30)), lf=((-5, 2, -4), sole(8)))),
        (1.35, BOWED), (2.0, BOWED | dict(head=(-10, 0, 0))), (2.35, BOWED | dict(head=(6, 34, 0), chest=(-10, 6, 0))), (2.7, BOWED | dict(head=(8, -34, 0), chest=(-8, -6, 0))), (2.95, BOWED | dict(head=(4, -10, 0), chest=(-6, 0, 0))),
        (3.1, BOWED | dict(root=(0, -16.6, 1.5), body=(-4, 0, 3), chest=(2, 0, 4), head=(16, 0, -4))), (3.6, STAB | dict(root=(0, -11.5, 0), body=(-10, 0, 0), chest=(-12, 0, 0), head=(22, 0, 0), neck=(0, 0, 0))), (3.92, STAB | dict(root=(0, -11, 0), chest=(-14, 0, 0))),
        (4.1, sunk(8, body=(0, 10, 4), chest=(6, 12, 6), head=(14, -14, -6), **torn)), (4.35, sunk(6.5, body=(-10, 8, 0), chest=(-12, 10, 0), head=(26, -14, 0), **torn)), (4.95, sunk(9, body=(-12, 10, 0), chest=(-14, 12, 0), head=(30, -16, 0), **torn)), (5.12, sunk(11, body=(-12, 10, 0), chest=(-14, 14, 0), head=(30, -16, 0), **torn)),
        (5.3, sunk(19, body=(4, 6, 0), chest=(10, 8, 0), head=(20, -10, 0), **torn | dict(l=free((-15, 14, 2), (0, -1, -0.3), (-0.5, 0.8, -0.3)), rh=free((4, 24, -9), (0, -0.4, -1), (0, 1, -0.5))))), (5.75, sunk(28, body=(2, 6, 0), chest=(8, 8, 0), head=(24, -10, 0), l=free((-13, 6, 3), (0, -1, -0.3), (-0.4, 1, 0)), rh=free((8, 19, -9), (0, -0.5, -1), (0, 1, -0.4)), er=(1, -0.2, 0.5))),
        (6.2, sunk(38, body=(-4, 0, 8), chest=(-4, 0, 10), head=(-24, 0, 0), l=free((-9, -10, 3), (0, -1, -0.3), (-0.4, 1, 0)), rh=free((9.5, 15.5, -7), (-0.5, -0.2, -1), (-0.35, 1, -0.3)))), (6.52, sunk(39, rh=free((9.5, 13.5, -7), (-0.5, -0.2, -1), (-0.2, 1, -0.55)))), (6.9, sunk(68, l=free((-9, -36, 3), (0, -1, -0.3), (-0.4, 1, 0)), rh=free((7, -20, -5), (0, -0.3, -1), (0, 1, -0.3)))), (11, sunk(68))])
    for n in ("attack_1", "attack_2", "whirl", "wave_1", "wave_2", "wave_3", "draw"): out[n + "_frost"] = out[n] | dict(colour="frost")
    return out


KNEELR = KNEEL["rf"]


# --- from keys to bones ------------------------------------------------------------------------------------------------------------------------
def ease(a, b, t):
    u = np.clip((t - a) / (b - a), 0, 1)
    return u * u * (3 - 2 * u)


def held(way, edge): return axe_turn(way, -np.asarray(edge)) @ GRIP.T


def at(m, p): return (m @ np.append(p, 1))[:3]


def placed(rig, f, bone, turned, where):
    """Puts a bone without a rest turn at a place of the world, whatever its parent does."""
    P = rig.world(rig.up[bone], f)
    f[bone] = [at(np.linalg.inv(P), where) - rig.at[bone], M.euler(P[:3, :3].T @ turned) - rig.rest[bone], np.ones(3)]


def bake(rig, name, spec, loop):
    ch, frames, missed = {}, [], (0.6, 0, "")
    for t, k in spec["keys"]:
        for c, v in k.items(): ch.setdefault(c, []).append((t, v))

    def get(c, t): return smooth(ch[c], t)
    for i in range(round(spec["length"] / STEP) + 1):
        t, f = i * STEP, {}

        def put(b, ang=(0, 0, 0), pos=(0, 0, 0)): f[b] = [np.array(pos, float), np.array(ang, float), np.ones(3)]
        heave = spec["heave"](t) if "heave" in spec else 0
        put("root", pos=(get("root", t)) + (0, heave * 0.45, 0))
        root = f["root"][0].copy()
        f["root"][0] = np.zeros(3)  # legs hang on root: it stays on the ground and hips and thighs carry the height
        for b in ("body", "chest", "neck", "head"):
            a = get(b, t) + {"chest": (heave * 2.6, 0, 0), "head": (-heave * 1.5, 0, 0)}.get(b, (0, 0, 0))
            for s, e, k in spec.get("shake", ()):
                if s < t < e: a = a + np.sin(np.array([41, 57, 49]) * t + len(b) * 2.1) * k * min(1, (t - s) * 5, (e - t) * 5)
            put(b, a, root if b == "body" else (0, 0, 0))

        def reach(top, mid, end, place, facing, pole, fold, shift=(0, 0, 0)):
            nonlocal missed
            up = rig.world(rig.up[top], f)
            o, L1, L2 = at(up, rig.at[top] + shift), np.linalg.norm(rig.at[mid] - rig.at[top]), np.linalg.norm(rig.at[end] - rig.at[mid])
            far = np.linalg.norm(place - o)
            if t > (spec["emerge"][0][2] if "emerge" in spec else -1): missed = max(missed, (far - L1 - L2, round(t, 2), end))
            D, u = np.clip(far, abs(L1 - L2) + 0.3, L1 + L2 - 0.05), unit(place - o)
            e = unit(np.asarray(pole, float) - u * (np.asarray(pole, float) @ u))
            a = (L1 * L1 - L2 * L2 + D * D) / (2 * D)
            knee = o + a * u + np.sqrt(max(L1 * L1 - a * a, 0)) * e
            hinge = np.cross(e, u) * fold

            def limb(d): return np.stack([hinge, -d, np.cross(hinge, -d)], 1)
            W1, W2 = limb(unit(knee - o)), limb(unit(o + D * u - knee))
            put(top, M.euler(up[:3, :3].T @ W1), shift), put(mid, M.euler(W1.T @ W2)), put(end, M.euler(W2.T @ facing))
            return o + D * u

        for s, k in SIDE.items():
            F = ch[s + "f"]
            reach("leg_" + s, "shin_" + s, "foot_" + s, smooth([(q, v[0]) for q, v in F], t), BM.turned([(q, v[1]) for q, v in F], t), (k * 0.3, 0, -1), -1, tuple(root + rot(*f["body"][1]) @ (k * 2.8, 0, 0) - (k * 2.8, 0, 0)))
        put("sheath", get("tip", t))
        R, (share, out) = get("r", t), get("case", t)
        place, facing = R[:3], held(R[3:6], R[6:])
        W = rig.world("sheath", f)
        if share > 0:  # the blade in its sheath, the edge up
            home = np.stack([W[:3, 0], -W[:3, 1], -W[:3, 2]], 1) @ GRIP.T
            place, facing = place + (W[:3, 3] * 0 + at(W, rig.at["sheath"]) + W[:3, 1] * (4 + out) - place) * share, slerp(facing, home, share)
        if t < spec.get("flight", 0): place = place - FALL * 330 * (spec["flight"] - t)
        elif "flight" in spec:  # it quivers in the ground
            q = t - spec["flight"]
            place, facing = place + np.array([0, 0, 1.0]) * 3.2 * np.exp(-6 * q) * np.sin(38 * q), rot(5 * np.exp(-6 * q) * np.sin(38 * q), 0, 0) @ facing
        grip = facing @ GRIP
        if "slip" in spec and t > spec["slip"][0]:  # his hand comes off, the blade stays where it is
            H, share = get("rh", t), ease(*spec["slip"], t)
            lost, facing = place + (H[:3] - place) * share, slerp(facing, hand("r", H[3:6], H[6:]), share)
        else: lost = place
        wrist = reach("arm_r", "forearm_r", "hand_r", lost, facing, get("er", t), 1, (0, 6.5 * ease(5.8, 6.15, t) if "slip" in spec else 0, 0))  # out of sight the arm may leave its shoulder
        if "slip" in spec: put("splay_r"), f["splay_r"].__setitem__(2, np.ones(3) * ease(*spec["slip"], t))
        put("sword"), placed(rig, f, "sword", grip, place if t >= spec.get("planted", 99) or t < spec.get("stuck", 0) else wrist)
        A = rig.world("sword", f)
        L, both, grab = get("l", t), float(get("both", t)[0]), float(get("grab", t)[0])
        place, facing = L[:3], hand("l", L[3:6], L[6:])
        if grab > 0: place, facing = place + (at(W, rig.at["sheath"] + (-0.6, -3.2, 0)) - place) * grab, slerp(facing, hand("l", (1, 0, 0), W[:3, 2] * (-1, -1, -1)), grab)
        if both > 0: place, facing = place + (at(A, rig.at["sword"] - (0, 4.4, 0)) - place) * both, slerp(facing, hand("l", A[:3, 0], -A[:3, 2]), both)
        reach("arm_l", "forearm_l", "hand_l", place, facing, get("el", t), 1)
        for s in SIDE: put("pauldron_" + s, M.euler(slerp(np.eye(3), rot(*f["arm_" + s][1]), 0.4)))
        f["root"][1] = np.array([0, float(get("yaw", t)[0]), 0])
        for b in LIGHTS:
            if b not in f: put(b), f[b].__setitem__(2, np.zeros(3))
        frames.append(f)
    cloth(rig, frames, spec, loop)
    lights(rig, frames, spec)
    for i, f in enumerate(frames):  # the body goes and comes; its parts are named one by one, so it does not matter whether a bone hands its size down
        t = i * STEP
        size = 1 - ease(*spec["gone"], t) if "gone" in spec else ease(*spec["born"], t) if "born" in spec else 1
        if size < 1:
            for b in rig.at:
                if b in (("root", "sword") if "planted" in spec else ("root", "scarf")) or b.startswith("scarf_") and "planted" not in spec or b == "aura_frost" and "puff" in spec: continue
                f.setdefault(b, [np.zeros(3), np.zeros(3), np.ones(3)])[2] = f[b][2] * (size if size < 0.02 or rig.up[b] == "root" else 1)
        if "end" in spec:
            for b in ("scarf", *(b for b in rig.at if b.startswith("scarf_"))): f[b][2] = np.ones(3) * ((1 - ease(*spec["end"], t)) if b == "scarf" or t >= spec["end"][1] - 1e-6 else 1)
    if "emerge" in spec: emerge(rig, frames, spec["emerge"])
    if missed[2]: print(f"  {name}: {missed[2]} is {missed[0]:.1f} short at {missed[1]}")
    return frames


def emerge(rig, frames, order):
    """Lets bones grow one after the other, whatever they hang on. A bone hands its size down (in BetterModel too), so what is not there yet is only very small, and what hangs on it is made larger and moved out by as much."""
    grows, none = {b: (come, t) for b, come, t in order}, 0.03
    holds = [order[0][0]]
    while rig.up[holds[-1]]: holds.append(rig.up[holds[-1]])  # what the first one hangs on
    for i, f in enumerate(frames):
        t = i * STEP
        if t >= max(q for _, _, q in order) + 0.5: break
        W = {b: rig.world(b, f) for b in rig.at}
        J, size, joint = {b: at(W[b], rig.at[b]) for b in rig.at}, {}, {}
        for b in rig.at:  # parents come first
            up = rig.up[b]
            if b not in grows:
                size[b] = size.get(up, 1)
                continue
            come, t0 = grows[b]
            u = np.clip((t - t0) / 0.5, 0, 1)
            v = size[b] = none ** (1 - u) if b in holds[1:] else max(0.001, ease(0, 1, u))  # those by a like share every step: between two keys what hangs on them would swell otherwise
            joint[b] = J[b] if come is None else J[come] + (J[b] - J[come]) * v
            if up in joint: f[b][0] = W[up][:3, :3].T @ (joint[b] - joint[up]) / size[up] - rig.at[b] + rig.at[up]
            elif come: f[b][0] = f[b][0] + W[up][:3, :3].T @ (joint[b] - J[b])
            f[b][2] = f[b][2] * v / size.get(up, 1)


CLOTH = {"scarf": (-140, 6, 1.0), "hair": (-300, 3.2, 1.2), "coat": (-240, 3.2, 0.9)}  # weight, hold of the air, share of the wind
WIND = np.array([-9.0, 3.0, 21.0])


def cloth(rig, frames, spec, loop):
    """Chains of points that hang, trail and flutter; bones are laid along them afterwards."""
    n, length = len(frames), spec["length"]
    trip = [np.array([0, 0, float(smooth(spec["travel"], i * STEP)[0]) * 0.4]) if "travel" in spec else np.zeros(3) for i in range(n)]
    for i, f in enumerate(frames):  # the collar rides on the neck until it is let loose
        W, off, let = rig.world("chest", f), np.zeros(3), 0
        if "loose" in spec:
            off, let = smooth(spec["loose"], i * STEP), ease(spec["loose"][0][0], spec["loose"][0][0] + 1.2, i * STEP)
        loose = rot(-24, 26 * np.sin(i * 0.12), 16 * np.sin(i * 0.17))
        placed(rig, f, "scarf", slerp(W[:3, :3], loose, let) if let else W[:3, :3], at(W, rig.at["scarf"]) + off)
    legs = [[(at(rig.world(a + s, f), rig.at[a + s]), at(rig.world(b + s, f), rig.at[b + s])) for s in SIDE for a, b in (("leg_", "shin_"), ("shin_", "foot_"))] for f in frames]
    chests = [rig.world("chest", f) for f in frames]
    spin = np.gradient([np.radians(f["root"][1][1]) for f in frames], STEP) if n > 1 else [0]
    for c, (on, _, m, l, *_) in S.CHAINS.items():
        kind = c.split("_")[0]
        g, drag, share = CLOTH[kind]
        if c == "scarf_b": share = 0.7  # hangs lower than the other end
        base = [at(rig.world(on, f), rig.at[c + "1"]) + trip[i] for i, f in enumerate(frames)]
        out = unit(rig.at[c + "1"] * (1, 0, 1)) if kind == "coat" else np.array([0, 0, 1.0])
        flow = unit(WIND + np.array(spec.get("wind", (0, 0, 0))))
        p = np.array([base[0] + (flow * (0.9 if kind == "scarf" else 0.25) - np.array([0, 0.3 if kind == "scarf" else 1, 0])) * l * j / 1.1 for j in range(m + 1)])
        v, laps, sub = np.zeros_like(p), 4 if loop else 1, 5
        settle = [0] * (0 if loop else 30)  # let it hang before the move starts
        for lap in range(laps):
            path = []
            for q, i in enumerate(settle + list(range(n))):
                t, h = i * STEP, STEP / sub
                a = base[i]
                b = p[0].copy()
                turned = rig.world(on, frames[i])[:3, :3]
                for z in range(sub):
                    w = q * STEP if settle else t
                    j = np.arange(m + 1)[:, None]
                    phase = 2 * np.pi * (round(1.1 * length) if loop else 1.1 * length) * w / length
                    gust = np.concatenate([np.sin(phase - j * 1.1) * 12, np.cos(phase - j * 1.25 + 1) * 24, np.sin(phase - j * 0.9 + 2) * 6], 1) * (1 if kind == "scarf" else 0.5)
                    air = (WIND + np.array(spec.get("wind", (0, 0, 0)))) * share + gust * share
                    if "loose" in spec: air = air * (1 - spec.get("still", 0.1) * ease(spec["loose"][0][0], spec["loose"][0][0] + 1, t))
                    if spin[i]: air = air + np.cross((0, spin[i], 0), p - trip[i]) * {"scarf": 0.5, "hair": 0.15, "coat": 0.8}[kind]  # the air he turns with him
                    acc = np.array([0, g, 0]) + drag * (air - v) + (turned @ out * 26 if kind == "coat" else 0)
                    v = v + acc * h
                    old, p = p.copy(), p + np.clip(v, -400, 400) * h
                    p[0] = b + (a - b) * (z + 1) / sub
                    for _ in range(6):
                        for j in range(m):
                            d = p[j + 1] - p[j]
                            e = d * (1 - l / max(np.linalg.norm(d), 1e-6))
                            if j == 0: p[1] -= e
                            else: p[j] += e / 2; p[j + 1] -= e / 2
                        for j in range(m - 1):
                            d = p[j + 2] - p[j]
                            e = d * max(0, 1.6 * l / max(np.linalg.norm(d), 1e-6) - 1)
                            p[j + 2] += e if j == 0 else e / 2
                            if j: p[j] -= e / 2
                        if kind != "coat" and "loose" not in spec:  # stays behind his back
                            C = chests[i]
                            q3 = (p[1:] - trip[i] - C[:3, 3]) @ C[:3, :3] - rig.at["chest"]
                            inside = (np.abs(q3[:, 0]) < 7) & (q3[:, 1] > -16) & (q3[:, 1] < 13) & (q3[:, 2] < 4) & (q3[:, 2] > -7)
                            p[1:] += np.outer(np.where(inside, 4 - q3[:, 2], 0), C[:3, 2])
                        if kind == "coat":  # knees push it aside
                            for s, e in legs[i]:
                                s, e = s + trip[i], e + trip[i]
                                for j in range(1, m + 1):
                                    u = np.clip((p[j] - s) @ (e - s) / ((e - s) @ (e - s)), 0, 1)
                                    d = p[j] - s - (e - s) * u
                                    if np.linalg.norm(d) < 3.6: p[j] += unit(d) * (3.6 - np.linalg.norm(d))
                        solid = np.hypot(p[1:, 0], p[1:, 2]) > 14 if t > spec.get("hole", 99) else True
                        p[1:, 1] = np.where(solid & (p[1:, 1] > -6), np.maximum(p[1:, 1], 0.7), p[1:, 1])
                        if kind == "hair": p[1:, 1] = np.minimum(p[1:, 1], p[0, 1] + 1.5)  # never stands on end
                    v = (p - old) / h
                    v *= 0.995
                if q >= len(settle): path.append(p.copy() - trip[i])
        if loop:  # the last bit runs into the first
            for i in range(n):
                u = ease(n - 9, n - 1, i)
                path[i] = path[i] * (1 - u) + path[0] * u if i else path[i]
        for i, f in enumerate(frames):
            P = rig.world(on, f)[:3, :3]
            wide = np.array([0.35, 0.95, 0.1]) if c == "scarf_a" else np.array([-0.45, 0.8, 0.3]) if c == "scarf_b" else P[:, 0]
            for j in range(m):
                y = -unit(path[i][j + 1] - path[i][j])
                x = unit(wide - y * (wide @ y))
                placed(rig, f, f"{c}{j + 1}", np.stack([x, y, np.cross(x, y)], 1), path[i][j])


def lights(rig, frames, spec):
    colour, tip = spec.get("colour"), rig.at["sword"] + (0, 46, 2.6)
    for t0, t1 in spec.get("arcs", ()):  # the head of the trail sits on the blade, in the plane it sweeps
        a, b = round(t0 / STEP), round(t1 / STEP)
        rows, turnedby = [], 0
        for i in range(a, b + 1):
            c = at(rig.world("chest", frames[i]), (0, 39, 0))
            if spec.get("flat"): c[1] = at(rig.world("sword", frames[i]), tip)[1]  # a blade held down cuts a cone: the trail lies where its point goes
            way, was = (unit(at(rig.world("sword", frames[k]), tip) - at(rig.world("sword", frames[k]), rig.at["sword"]) * 0 - c) for k in (i, max(i - 1, 0)))
            turnedby += np.degrees(np.arccos(np.clip(way @ was, -1, 1)))
            rows.append((i, c, way, np.cross(was, way), np.linalg.norm(at(rig.world("sword", frames[i]), tip) - c), turnedby))
        for k, (i, c, way, _, far, turnedby) in enumerate(rows):
            nearby = unit(sum(r[3] for r in rows[max(0, k - 1):k + 2]))
            y = unit(nearby - way * (nearby @ way))
            R = np.stack([np.cross(y, -way), y, -way], 1)
            placed(rig, frames[i], "arc_" + colour, R, c)
            frames[i]["arc_" + colour][2] = np.array([1, 1, 1]) * far * 1.04 / S.ARC * (turnedby > 75)  # never light where the blade has not been yet
        for extra, grown in ((1, 1.05), (2, 1.09)):  # hangs in the air for a moment
            if b + extra >= len(frames): break
            placed(rig, frames[b + extra], "arc_" + colour, R @ rot(0, 9 * extra, 0), c)
            frames[b + extra]["arc_" + colour][2] = np.array([grown, 1, grown]) * far * 1.04 / S.ARC
    if "flight" in spec:
        for i, f in enumerate(frames): f["flame_frost"][2] = np.array([1.2, 1.25, 1.2]) * (1 - ease(spec["flight"], spec["flight"] + 0.5, i * STEP))
    if "gather" in spec:
        t0, t1 = spec["gather"]
        for i, f in enumerate(frames):
            t = i * STEP
            if not t0 <= t <= t1: continue
            A, u = rig.world("sword", f), ((t - t0) / (t1 - t0) * 3) % 1  # three pulls, each closing in on the blade
            placed(rig, f, "gather_" + colour, A[:3, :3] @ rot(0, 300 * (t - t0), 0), at(A, rig.at["sword"] + (0, 26, 1)))
            k = np.sin(np.pi * min(u * 1.6 + 0.12, 1) / 2)
            f["gather_" + colour][2] = np.array([2.1 - 1.9 * u ** 0.8, 1.25 - 0.5 * u, 2.1 - 1.9 * u ** 0.8]) * k
    for i, f in enumerate(frames):
        t = i * STEP
        for b in spec.get("breath", ()):
            u = (t - b) / 0.55
            if 0 < u < 1: f["breath"] = [np.array([0, 1.5 * u, -7 * u]), np.array([0, 0, 40 * u]), np.ones(3) * np.sin(np.pi * u ** 0.6) * (0.5 + 1.1 * u)]
        if "puff" in spec and 0 <= t - spec["puff"] <= 0.45:  # a gust of cold where he goes or comes
            u = (t - spec["puff"]) / 0.45
            f["aura_frost"] = [np.zeros(3), np.array([0, 120 * u, 0]), np.array([1 + 0.7 * u, 1.25 - 0.4 * u, 1 + 0.7 * u]) * min(1, u * 4 + 0.3) * (1 - ease(0.45, 1, u))]
        if "rise" in spec:
            a, b = spec["rise"]
            f["flame_frost"][2] = np.array([1.1, 1, 1.1]) * ease(a, b, t) * (1 + 0.5 * np.sin(np.pi * ease(b - 0.05, b + 0.4, t)))
            pop = ease(b - 0.15, b + 0.05, t)
            f["aura_frost"] = [np.zeros(3), np.array([0, 50 * t, 0]), np.array([1, 1.15, 1]) * pop * (1 + 1.1 * (1 - ease(b, b + 0.7, t)))]


def auras(rig):
    """Loops of the light alone: how far it has climbed the blade, and how much of it is around him."""
    for col in ("red", "blue", "gold", "frost"):
        for level in (1, 2, 3) if col != "frost" else (3,):
            frames, tall, wide = [], (0.36, 0.7, 1)[level - 1], (0, 0.55, 1)[level - 1]
            for i in range(41):
                q = 2 * np.pi * i / 40
                frames.append({f"flame_{col}": [np.zeros(3), np.array([0, 6 * np.sin(2 * q), 0]), np.array([1 + 0.12 * np.sin(3 * q), tall * (1 + 0.05 * np.sin(4 * q + 1)), 1 + 0.12 * np.cos(3 * q)])],
                               f"aura_{col}": [np.zeros(3), np.array([0, 360 * i / 40 / (5 if col == "frost" else 4) * 2, 0]), np.array([1 + 0.05 * np.sin(q), 1 + 0.13 * np.sin(3 * q), 1 + 0.05 * np.sin(q)]) * wide]})
            name = f"aura_{col}" + (f"_{level}" if col != "frost" else "")
            rig.write(name, frames, True)
            rig.d["animations"][-1]["override"] = True  # leaves every other bone to the moves below


# what an arm takes hold of: (bone, place on it, from which side in degrees (0 behind, + its right), how far out its shoulder is, when it breaks out, when it grips, over the top or around)
HOLDS = [("leg_l", (-1, -9, 1), -62, 17, 2.2, 2.95, 0), ("leg_r", (1, -9, 1), 58, 17, 2.35, 3.05, 0), ("body", (-4.6, 1.5, 1), -100, 19, 2.3, 3.05, 0), ("body", (4.6, 2, 1), 96, 19, 2.5, 3.15, 0),
         ("chest", (-6.4, 11.5, 1), -28, 15, 2.45, 3.1, 1), ("chest", (6, 12, 2), 24, 15, 2.6, 3.2, 1), ("forearm_l", (0, -5, 0), -132, 20, 2.75, 3.7, 0), ("head", (0, 5.5, 1.5), 4, 13, 3.3, 4.02, 1), ("forearm_r", (0, -6, 0), 128, 19, 4.4, 5.36, 0)]
CLAWING = [(-160, 21, 2.3), (155, 24, 2.55), (-80, 27, 2.7), (76, 26, 2.45), (-18, 26, 2.65), (36, 25, 2.85), (122, 27, 3.0)]  # the short ones: (side, how far out, when)


def dig(death):
    """The circle and the arms, laid onto the baked frames of his death."""
    him, rig, frames = BM.Rig("frost_swordsman", S.SCALE), BM.Rig("swordsman_grave", S.SCALE), []
    up, L1, L2 = np.array([0, 1.0, 0]), S.UPPER, S.FORE

    def laid(f, bone, x, d, where):
        """d: which way the bone runs; x: roughly its own right side."""
        y = -unit(d)
        x = unit(x - y * (x @ y))
        placed(rig, f, bone, np.stack([x, y, np.cross(x, y)], 1), where)
        f[bone][2] = np.ones(3)
    for i, g in enumerate(death[:round(7.6 / STEP) + 1]):
        t, f = i * STEP, {"root": [np.zeros(3), np.zeros(3), np.ones(3)]}
        for k, (kind, turns, late) in enumerate((("rim", 26, 0), ("runes", -44, 0.18), ("star", 70, 0.36), ("abyss", 10, 0.45))):
            size = ease(1.4 + late, 2.05 + late, t) * (1 + 0.14 * np.sin(np.pi * ease(1.75 + late, 2.2 + late, t))) * (1 - ease(6.95 + late * 0.3, 7.4 + late * 0.3, t))
            f[kind] = [np.zeros(3), np.array([0, turns * t, 0]), np.array([size, 1, size])]
        drop = max(0, -15.2 - (g["body"][0][1]))
        for n in range(S.HOLDERS + S.CLAWS):
            names = [f"{b}_{n}" for b in ("upper", "fore", "hand", "fingers")]
            holds = n < S.HOLDERS
            side, far, t0 = HOLDS[n][2:5] if holds else CLAWING[n - S.HOLDERS]
            q = np.radians(side)
            out = np.array([np.sin(q), 0, np.cos(q)])
            across = np.cross(up, out)
            come = ease(t0, t0 + 0.38, t)
            if not come or t > 7:
                for b in names if holds else names[1:]: f[b] = [np.zeros(3), np.zeros(3), np.zeros(3)]
                continue
            w = np.sin(np.array([5.1, 6.3, 7.7]) * t + n * 1.9)  # never quite still
            if holds:
                bone, off, _, _, _, tg, over = HOLDS[n]
                shoulder = out * far + up * (-46 + 40 * come - max(0, drop - 10) * 1.05)
                W = him.world(bone, g)
                aimed = at(W, him.at[bone] + off)
                palm, point = (unit(-up * 0.9 - out * 0.35), unit(-out + up * 0.12)) if over else (-out, unit(up * 0.8 - out * 0.35 + across * (0.35 if n % 2 else -0.35)))
                grip = aimed - palm * (2.6 if bone in ("body", "leg_l", "leg_r") else 2) - point * 3.4
                wait = shoulder + up * (31 + 2 * w[1]) + out * (2 + 2 * w[0]) + across * 3 * w[2]
                go = ease(t0 + 0.36, tg, t)
                wrist = wait + (grip - wait) * go + (up * 7 + out * 3) * np.sin(np.pi * go)
                d = wrist - shoulder
                D = np.clip(np.linalg.norm(d), 6, L1 + L2 - 0.1)
                if t > tg and np.linalg.norm(d) > L1 + L2: shoulder = wrist - unit(d) * (L1 + L2 - 0.1)  # it never lets go
                d = unit(wrist - shoulder)
                pole = unit(out + up * 0.5 + across * (0.5 if n % 2 else -0.5))
                pole = unit(pole - d * (pole @ d))
                a = (L1 * L1 - L2 * L2 + D * D) / (2 * D)
                elbow = shoulder + d * a + pole * np.sqrt(max(L1 * L1 - a * a, 0))
                wrist = shoulder + d * D
                laid(f, names[0], across, elbow - shoulder, shoulder)
                laid(f, names[1], across, wrist - elbow, elbow)
                palm, point = unit(-out * (1 - go) + palm * go + w * 0.12 * (1 - go)), unit(up * (1 - go) + point * go + w * 0.16 * (1 - go))
                curl = -14 * (1 - ease(tg - 0.12, tg + 0.06, t)) + 46 * ease(tg - 0.12, tg + 0.06, t) + 12 * w[0] * (1 - go)
            else:
                high = 9 + (n * 5) % 7 + 3 * w[1]
                wrist = out * (far - 3) + up * (high - 34 * (1 - come) - 40 * ease(5.45 + n % 4 * 0.13, 6.05 + n % 4 * 0.13, t)) + (across * w[0] + out * w[2]) * 2.6
                elbow = out * far * 1.04 + up * (wrist[1] - L2 * 0.97)
                elbow = wrist + unit(elbow - wrist) * L2
                laid(f, names[1], across, wrist - elbow, elbow)
                palm, point = unit(-out + w * 0.3), unit(up - out * (0.35 + 0.3 * w[1]) + across * 0.3 * w[2])
                curl = 18 + 34 * np.sin(t * 6.5 + n * 2.3)
            laid(f, names[2], np.cross(-point, -palm), point, wrist)
            f[names[3]] = [np.zeros(3), np.array([curl, 0, 0]), np.ones(3)]
        frames.append(f)
    rig.write("drag", frames)
    rig.save()


def fly(model):
    def move(roll):
        def f(t):
            q = 2 * np.pi * t / 0.4
            return (0, 0, 0), (0, 0, roll), (1 + 0.04 * np.sin(q), 1, 1 + 0.06 * np.cos(q))
        return f
    BM.HERE = HERE
    E.animate(model, {f"fly_{i}": (0.4, True, {"wave": move(r), "wake": lambda t: ((0, 0, 5 * np.sin(2 * np.pi * t / 0.4)), (0, 0, 0), 1)}) for i, r in ((1, -28), (2, 28), (3, 90))})


def burst(model):
    """The blow stands at 9 blocks at once, the shock runs from there to 16 in 7 ticks: WHIRL_REACH and SHOCK_REACH in SwordsmanFight."""
    BM.HERE, two = HERE, S.RING / 16
    wide = lambda t: np.interp(t, (0, 0.35, 0.7), (9, 16, 17.5)) / two

    def gone(f, end): return lambda t: f(t) if t < end - 1e-6 else ((0, 0, 0), (0, 0, 0), 0)  # flat is not gone: it would lie there as a drawing

    def slash(t): return (0, 0, 0), (0, -300 * E.ease(0, 0.35, t) - 60 * t, 0), (w := np.interp(t, (0, 0.05, 0.3), (5, 9, 9.6)) / two, max(0.001, 1.5 * (1 - E.ease(0.15, 0.4, t))), w)

    def low(tall, spin): return lambda t: ((0, 0, 0), (0, spin * t, 0), (wide(t), max(0.001, tall * np.interp(t, (0, 0.1, 0.35, 0.65), (0.5, 1, 1, 0))), wide(t)))
    E.animate(model, {"burst": (0.7, False, {"slash": gone(slash, 0.4), "shock": gone(low(1.2, -40), 0.6), "teeth": gone(low(1.3, -40), 0.6),
                                             "flare": gone(lambda t: ((0, 0, 0), (0, -200 * t, 0), (w := 1 + 2.2 * E.ease(0, 0.4, t), np.interp(t, (0, 0.1, 0.45), (0.4, 1.3, 0)), w)), 0.45)})})


LOOPS = {"idle", "walk"}


def one(job):
    name, spec = job
    return name, bake(BM.Rig("frost_swordsman", S.SCALE), name, moves()[name], name in LOOPS)


def main(pool, only=None):
    """only: names of the moves to do again, the others stay as they are in the file."""
    kept = [a for a in model("frost_swordsman").get("animations", []) if only and a["name"] not in only and not a["name"].startswith("aura_")]
    rig, names = BM.Rig("frost_swordsman", S.SCALE), only or list(moves())
    rig.d["animations"] = kept
    for name, frames in pool.map(one, [(n, None) for n in names]):
        rig.write(name, paced(name, frames), name in LOOPS)
        if name == "death": dig(frames)
        if moves()[name].get("hold"): rig.d["animations"][-1]["loop"] = "hold"
    auras(rig)
    rig.save()
    for m in ("swordsman_wave", "swordsman_wave_frost"): fly(m)
    for m in ("swordsman_ring", "swordsman_ring_frost"): burst(m)


# --- pictures ----------------------------------------------------------------------------------------------------------------------------------
SCENES = {"arrive": ([("arrive", 0, 7)], None),  # what follows what: (move, from, to), the aura over it, the wave that flies, and the camera
    "idle": ([("idle", 0, 4)], None), "walk": ([("walk", 0, 1.4)] * 2, None), "attack": ([("attack_1", 0, 0.85), ("attack_2", 0, 1.25)], "charge"),
    "whirl": ([("whirl", 0, 3.6)], "aura_red_3"), "wave": ([("wave_1", 0, 0.95), ("wave_2", 0, 0.75), ("wave_3", 0, 1.7)], "aura_blue_3"), "draw": ([("draw", 0, 2.8)], "aura_gold_3"),
    "change": ([("change", 0, 7.6)], None), "vanish": ([("vanish", 0, 3), ("ambush", 0, 1.8)], None), "deflect": ([("deflect", 0, 0.6), ("idle", 0, 0.6)], "aura_frost"), "death": ([("death", 0, 9)], None),
    "phase2": ([("attack_1_frost", 0, 0.85), ("attack_2_frost", 0, 1.25), ("whirl_frost", 0, 3.6), ("draw_frost", 0, 2.8)], "aura_frost")}
SCENES = {s: ([(n, game(n, a), game(n, b)) for n, a, b in clips], aura) for s, (clips, aura) in SCENES.items()}
VIEW = {"arrive": dict(yaws=(-40, 60), zoom=3.1, look=(0, 56, 8)), "death": dict(yaws=(-35, 40), zoom=4, look=(0, 34, 0)), "draw": dict(yaws=(-62, 28), zoom=2.4, look=(0, 50, -76)), "wave": dict(yaws=(-50, 30), zoom=3.3, look=(0, 50, -30)), "whirl": dict(zoom=3.5), "phase2": dict(yaws=(-40, 30), zoom=3.1, look=(0, 50, -30))}
CAPTIONS = {"arrive": "등장: 꽂힌 칼에서 나타나 바로 가로베기", "idle": "대기", "walk": "걷기", "attack": "평타 2연속 (칠 때마다 검기가 차오름)", "whirl": "가로베기 (붉은 검기)", "wave": "검기 3연속 (푸른 검기)", "draw": "발도 (금색 검기)", "change": "2페이즈 전환",
            "phase2": "2페이즈: 평타, 가로베기, 발도", "deflect": "튕겨내기", "vanish": "사라지기와 기습", "death": "쓰러짐: 해골 팔에 끌려가고 검만 남음"}  # the scenes of preview.mp4, in this order
FILES = {}


def model(name):
    if name not in FILES: FILES[name] = json.loads((HERE / f"{name}.bbmodel").read_text(encoding="utf-8"))
    return FILES[name]


def frame(job):
    scene, T, yaw, size, zoom, look, *pitch = job
    clips, aura = SCENES[scene]
    start = 0
    for name, a, b in clips:
        if T < start + b - a - 1e-6 or (name, a, b) == clips[-1] and start + b - a >= T - 1e-6: break
        start += b - a
    t, g = T - start + a, 200
    out = [([np.array(p, float) for p in ((-g, 0, -g), (g, 0, -g), (-g, 0, g))], BM.ground(), 0, "ground")]
    d = model("frost_swordsman")
    poses = M.read(d, name, t)
    if aura == "charge": aura = f"aura_red_{min(3, 1 + int(T / 0.62))}"
    if scene == "vanish": aura = "aura_frost" if name == "ambush" and t > 0.1 or name == "vanish" and t < 0.45 else None
    if scene == "change" and t > 6.9: aura = "aura_frost"
    if scene == "arrive" and t > 3.3: aura = "aura_red_3"
    if aura: poses |= M.read(d, aura, T % 2)
    move, off = moves()[name], 0
    if "travel" in move: off = float(smooth(move["travel"], game(name, t, True))[0]) * S.SCALE
    out += [([p + (0, 0, off) for p in pts], pic, l, n) for pts, pic, l, n in faces(d, poses)]
    if scene == "death" and t <= 7.6: out += faces(model("swordsman_grave"), M.read(model("swordsman_grave"), "drag", t))
    if name.startswith(("whirl", "arrive")) and 0 <= (since := t - (4.85 if name == "arrive" else game(name, CUT["whirl"]))) < 0.7:
        w = model("swordsman_ring" + "_frost" * name.endswith("frost"))
        out += faces(w, M.read(w, "burst", since))
    if scene == "wave":
        began = 0
        for k, (n, a, b) in enumerate(clips, 1):
            since = T - began - game(n, CUT[n])
            if 0 <= since < 0.6:
                w = model("swordsman_wave")
                out += [([p * (1, 1, 1) + (0, 50 if k < 3 else 46, -60 - since * 420) for p in pts], pic, l, q) for pts, pic, l, q in faces(w, M.read(w, f"fly_{k}", since % 0.4))]
            began += b - a
    return shoot(out, yaw, *(pitch or (9,)), size, zoom, look, 1)


def film(pool, scene, yaws=(-30, 50), size=(440, 480), zoom=3.6, look=(0, 50, -8), times=None):
    total = sum(b - a for _, a, b in SCENES[scene][0])
    times = [i * STEP for i in range(round(total / STEP))] if times is None else times
    shots, out = [pool.map(frame, [(scene, t, y, size, zoom, look) for t in times]) for y in yaws], []
    for row in zip(*shots):
        im = Image.new("RGB", (size[0] * len(row), size[1]))
        for i, p in enumerate(row): im.paste(p, (i * size[0], 0))
        out.append(im)
    return out


def strip(pool, scene, times, out, cols=6, **view):
    """Frames side by side, to look at a move while working on it."""
    f = film(pool, scene, times=times, **view)
    w, h = f[0].size
    im = Image.new("RGB", (w * cols, h * -(-len(f) // cols)))
    for i, p in enumerate(f): im.paste(p, (i % cols * w, i // cols * h))
    im.save(HERE / out)


if __name__ == "__main__":
    with ProcessPoolExecutor() as pool:
        main(pool)
        if "none" not in sys.argv:
            for s in sys.argv[1:] or SCENES:
                f = film(pool, s, **VIEW.get(s, {}))
                f[0].save(HERE / f"{s}.gif", save_all=True, append_images=f[1:], duration=50, loop=0)
                print(s, len(f), "frames")
