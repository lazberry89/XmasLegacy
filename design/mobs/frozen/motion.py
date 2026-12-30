"""Animations of both bodies. Poses are degrees on top of the rest pose, as (time, x, y, z), and are baked to linear keys every 0.05 s,
so Blockbench, the game and the previews here all show the same movement.
+x swings an arm or leg forward and leans the body back; +z moves a hanging limb to +X (its right side); +y turns the front to -X.
frozen `shed` and frozen_ice `emerge` are one scene: start both at the same time, on the same spot.
Usage: python motion.py   (after build.py wrote the models; writes the animations into them and a gif of each)"""
import json, sys, uuid
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import numpy as np

from shot import faces, local, shoot, turn

HERE = Path(__file__).parent
STEP = 0.05
SWAP, BURST = 1.0, 1.25  # the bones turn to ice / the ice body blows up
CREAK = ("body", "chest", "neck", "arm_r", "arm_l", "forearm_l")  # these joints move in clicks


def track(keys, t, creak=False):
    if t <= keys[0][0]: return np.array(keys[0][1:], float)
    for a, b in zip(keys, keys[1:]):
        if t <= b[0]:
            u = (t - a[0]) / (b[0] - a[0])
            if creak and b[0] - a[0] > 0.3: u = u - 0.85 * np.sin(6 * np.pi * u) / (6 * np.pi)
            else: u = u * u * (3 - 2 * u)
            return np.array(a[1:]) + (np.array(b[1:]) - a[1:]) * u
    return np.array(keys[-1][1:], float)


WALK = (2.0, {
    "leg_r": [(0, 6, 0, 0), (1, -36, 0, 0), (1.25, -33, 0, 4), (1.65, 10, 0, 7), (2, 6, 0, 0)],  # the bone leg is stiff and gets dragged
    "shin_r": [(0, 14, 0, 0), (1, 10, 0, 0), (1.35, 2, 0, 0), (1.7, 14, 0, 0), (2, 14, 0, 0)],
    "leg_l": [(0, -24, 0, 0), (0.2, -27, 0, 0), (0.55, 22, 0, -4), (0.75, 34, 0, -5), (1, 26, 0, 0), (2, -24, 0, 0)],
    "shin_l": [(0, -2, 0, 0), (0.35, -46, 0, 0), (0.6, -34, 0, 0), (0.85, 2, 0, 0), (1, 4, 0, 0), (2, -2, 0, 0)],
    "body": [(0, 0, -6, 2), (0.3, -4, -9, -12), (0.75, -9, 4, -9), (1, -19, 10, 7), (1.3, -3, 9, 15), (1.65, -6, 0, 8), (2, 0, -6, 2)],
    "chest": [(0, 3, 5, -3), (0.45, -4, 8, 6), (1.05, 8, -8, -4), (1.2, -7, -8, -8), (1.7, 2, -2, -3), (2, 3, 5, -3)],
    "neck": [(0, 0, 0, 0), (0.9, 4, 0, 5), (1.1, -9, 0, -4), (1.6, 2, 0, -5), (2, 0, 0, 0)],
    "head": [(0, 0, 0, 0), (0.15, 4, -6, 10), (0.9, 2, -4, 8), (1.02, 16, 5, -10), (1.15, -8, 6, -15), (1.7, 0, 3, -10), (1.82, 2, 12, 6), (2, 0, 0, 0)],
    "arm_r": [(0, -12, 0, 0), (0.6, 8, 0, 3), (1.05, 14, 0, 8), (1.25, 4, 0, 4), (2, -12, 0, 0)],
    "forearm_r": [(0, 0, 0, 0), (1.05, -8, 0, 0), (1.25, 6, 0, 0), (2, 0, 0, 0)],
    "arm_l": [(0, 24, 0, -4), (0.6, -4, 0, -14), (1.05, -24, 0, -22), (1.25, -14, 0, -12), (2, 24, 0, -4)],
    "forearm_l": [(0, 8, 0, 0), (0.7, -10, 0, 0), (1.15, 24, 0, 0), (1.4, 4, 0, 0), (2, 8, 0, 0)],
    "cape": [(0, 4, 0, 2), (0.5, -8, 0, 6), (1.1, 12, 0, -4), (1.4, -4, 0, -6), (2, 4, 0, 2)]},
    [(0, 0.4, 0), (0.4, 2.2, 0), (0.95, 0.9, -1.2), (1.25, -2.8, 0), (1.7, -1.6, 0), (2, 0.4, 0)])

ATTACK = (1.3, {  # up over its right shoulder, down across to its left
    "arm_r": [(0, 0, 0, 0), (0.45, 112, 0, -50), (0.6, 120, 0, -56), (0.72, 10, 0, -40), (0.85, -8, 0, -36), (1.3, 0, 0, 0)],
    "forearm_r": [(0, 0, 0, 0), (0.45, 6, 0, 0), (0.6, 12, 0, 0), (0.72, 2, 0, 0), (0.85, 0, 0, 0), (1.3, 0, 0, 0)],
    "axe": [(0, 0, 0, 0), (0.5, -18, 0, 0), (0.6, -10, 0, 0), (0.72, 30, 0, 0), (0.9, 26, 0, 0), (1.3, 0, 0, 0)],
    "body": [(0, 0, 0, 0), (0.45, 12, -8, -8), (0.6, 15, -10, -11), (0.74, -20, 20, 4), (0.9, -25, 22, 4), (1.3, 0, 0, 0)],
    "chest": [(0, 0, 0, 0), (0.5, 14, -4, -5), (0.6, 16, -5, -7), (0.74, -14, 12, 0), (0.9, -16, 12, 0), (1.3, 0, 0, 0)],
    "head": [(0, 0, 0, 0), (0.5, -20, 8, 8), (0.6, -22, 10, 12), (0.76, 24, -20, -4), (0.9, 20, -18, -4), (1.3, 0, 0, 0)],
    "arm_l": [(0, 0, 0, 0), (0.5, 40, 0, -18), (0.6, 44, 0, -20), (0.76, -46, 0, -18), (0.95, -40, 0, -16), (1.3, 0, 0, 0)],
    "forearm_l": [(0, 0, 0, 0), (0.6, -14, 0, 0), (0.8, 20, 0, 0), (1.3, 0, 0, 0)],
    "leg_l": [(0, 0, 0, 0), (0.45, -6, 0, 0), (0.6, 22, 0, 0), (0.74, 36, 0, 0), (0.95, 34, 0, 0), (1.3, 0, 0, 0)],
    "shin_l": [(0, 0, 0, 0), (0.45, 4, 0, 0), (0.6, -32, 0, 0), (0.74, -18, 0, 0), (0.95, -20, 0, 0), (1.3, 0, 0, 0)],
    "leg_r": [(0, 0, 0, 0), (0.5, -6, 0, 0), (0.74, -44, 0, 0), (0.95, -42, 0, 0), (1.3, 0, 0, 0)],
    "shin_r": [(0, 0, 0, 0), (0.5, 0, 0, 0), (0.74, 4, 0, 0), (0.95, 2, 0, 0), (1.3, 0, 0, 0)],
    "cape": [(0, 0, 0, 0), (0.5, -14, 0, 0), (0.8, 26, 0, 0), (1, 14, 0, 0), (1.3, 0, 0, 0)]},
    [(0, 0, 0), (0.5, 0.6, 1.2), (0.74, -0.6, -2.4), (0.95, -0.6, -2.4), (1.3, 0, 0)])

IDLE = (3.0, {
    "body": [(0, 0, 0, 0), (1.5, -2, 2, 2), (3, 0, 0, 0)], "chest": [(0, 0, 0, 0), (1.6, 4, -1, -2), (3, 0, 0, 0)],
    "head": [(0, 0, 0, 0), (1.2, -3, 4, 4), (1.95, -3, 4, 5), (2.05, 3, -10, -14), (2.5, 2, -8, -12), (3, 0, 0, 0)],
    "arm_r": [(0, 0, 0, 0), (1.7, -4, 0, 2), (3, 0, 0, 0)], "arm_l": [(0, 0, 0, 0), (1.4, 5, 0, -3), (3, 0, 0, 0)], "forearm_l": [(0, 0, 0, 0), (1.8, -7, 0, 0), (3, 0, 0, 0)],
    "cape": [(0, 0, 0, 0), (1.8, 4, 0, 2), (3, 0, 0, 0)]}, [(0, 0, 0)])

CHANGE = (2.8, {  # doubles over, shakes itself out of its skin, rears up
    "body": [(0, 0, 0, 0), (0.18, 14, 10, 0), (0.5, -28, -6, 6), (1.4, -32, -6, 4), (1.95, 26, 0, 0), (2.3, 22, 0, 0), (2.8, 0, 0, 0)],
    "chest": [(0, 0, 0, 0), (0.18, 8, 6, 0), (0.5, -18, 0, 0), (1.4, -22, 0, 0), (1.95, 24, 0, 0), (2.3, 20, 0, 0), (2.8, 0, 0, 0)],
    "head": [(0, 0, 0, 0), (0.2, -18, 10, 12), (0.5, -8, 0, 8), (1.4, -14, 0, -6), (1.95, 26, 0, 8), (2.3, 18, 0, 4), (2.8, 0, 0, 0)],
    "arm_r": [(0, 0, 0, 0), (0.2, -20, 0, 20), (0.5, 22, 0, -10), (1.4, 26, 0, -12), (1.95, -24, 0, 44), (2.3, -16, 0, 36), (2.8, 0, 0, 0)],
    "arm_l": [(0, 0, 0, 0), (0.2, -10, 0, -24), (0.5, 34, 0, 10), (1.4, 38, 0, 12), (1.95, -14, 0, -44), (2.3, -8, 0, -36), (2.8, 0, 0, 0)],
    "forearm_r": [(0, 0, 0, 0), (0.5, 84, 0, 0), (1.4, 92, 0, 0), (1.95, 22, 0, 0), (2.8, 0, 0, 0)], "forearm_l": [(0, 0, 0, 0), (0.5, 66, 0, 0), (1.4, 74, 0, 0), (1.95, 8, 0, 0), (2.8, 0, 0, 0)],
    "leg_r": [(0, 0, 0, 0), (0.5, 22, 0, 4), (1.4, 26, 0, 6), (1.95, -4, 0, 6), (2.8, 0, 0, 0)], "shin_r": [(0, 0, 0, 0), (0.5, -30, 0, 0), (1.4, -38, 0, 0), (1.95, 12, 0, 0), (2.8, 0, 0, 0)],
    "leg_l": [(0, 0, 0, 0), (0.5, 36, 0, -4), (1.4, 42, 0, -6), (1.95, 8, 0, -6), (2.8, 0, 0, 0)], "shin_l": [(0, 0, 0, 0), (0.5, -44, 0, 0), (1.4, -52, 0, 0), (1.95, 2, 0, 0), (2.8, 0, 0, 0)]},
    [(0, 0, 0)])

CRUMBLE = (2.3, {
    "body": [(0, 0, 0, 0), (0.15, 14, 12, 0), (0.55, -14, 0, 12), (1.05, -46, -8, 16), (1.25, -44, -8, 14)],
    "chest": [(0, 0, 0, 0), (0.15, 10, 6, 0), (0.6, -10, 0, 8), (1.1, -22, -6, 8), (1.25, -16, 0, 4)],
    "head": [(0, 0, 0, 0), (0.18, -20, 8, 14), (0.6, 8, 0, -16), (1.1, -30, 8, -22), (1.25, 6, 0, -8)],
    "arm_r": [(0, 0, 0, 0), (0.2, -16, 0, 22), (0.7, 20, 0, 4), (1.1, 46, 0, 34), (1.25, 40, 0, 40)], "arm_l": [(0, 0, 0, 0), (0.2, -10, 0, -22), (0.6, -14, 0, -6), (1.1, 40, 0, -34), (1.25, 34, 0, -42)],
    "forearm_r": [(0, 0, 0, 0), (0.6, 10, 0, 0), (1.1, 58, 0, 0)], "forearm_l": [(0, 0, 0, 0), (0.6, -10, 0, 0), (1.1, 44, 0, 0)],
    "leg_r": [(0, 0, 0, 0), (0.5, 24, 0, 4), (1.05, 46, 0, 12)], "shin_r": [(0, 0, 0, 0), (0.5, -36, 0, 0), (1.05, -92, 0, 0)],
    "leg_l": [(0, 0, 0, 0), (0.5, 14, 0, -4), (1.05, 24, 0, -14)], "shin_l": [(0, 0, 0, 0), (0.5, -34, 0, 0), (1.05, -98, 0, 0)]},
    [(0, 0, 0)])


class Rig:
    def __init__(self, d):
        self.d, self.groups = d, {g["name"]: g for g in d["groups"]}
        names, self.up = {g["uuid"]: g["name"] for g in d["groups"]}, {}

        def walk(n, up):
            if isinstance(n, str): return
            self.up[names[n["uuid"]]] = up
            for c in n["children"]: walk(c, names[n["uuid"]])
        for n in d["outliner"]: walk(n, None)
        self.cubes = {}
        els = {e["uuid"]: e for e in d["elements"]}

        def find(n):
            own = [els[c] for c in n["children"] if isinstance(c, str)]
            if own: self.cubes[names[n["uuid"]]] = own
            for c in n["children"]: isinstance(c, str) or find(c)
        for n in d["outliner"]: find(n)

    def world(self, name, poses):
        return np.eye(4) if name is None else self.world(self.up[name], poses) @ local(self.groups[name], poses.get(name))

    def corners(self, name):
        for e in self.cubes[name]:
            m = turn(e.get("rotation") or (0, 0, 0), e["origin"])
            for i in np.ndindex(2, 2, 2): yield m @ np.append(np.where(np.array(i) == 1, e["to"], e["from"]), 1)

    def middle(self, name): return np.mean(list(self.corners(name)), 0)


def pose(rig, spec, shake=(), creak=()):
    """Frames of the joints, with the body set down on its lowest leg."""
    length, joints, sway = spec
    joints = dict(joints)
    feet = [(n, np.array(list(rig.corners(n))).T) for n in rig.cubes if n.startswith(("foot", "shin")) and n.endswith("core")]
    frames = []
    for i in range(round(length / STEP) + 1):
        t, f = i * STEP, {}
        for n, keys in joints.items():
            if n not in rig.groups: continue
            rot = track(keys, t, n in creak)
            for a, b, amount in shake:
                if a < t < b: rot = rot + np.sin(np.array([41, 57, 49]) * t + len(n) * 2.1 + ord(n[-1])) * amount * min(1, (t - a) * 4)
            f[n] = [np.zeros(3), rot, np.ones(3)]
        for s in "rl":  # soles stay level while on the ground
            bend = sum(track(joints[k + s], t)[0] for k in ("leg_", "shin_") if k + s in joints)
            f["foot_" + s] = [np.zeros(3), np.array([-bend * 0.85, 0, 0]), np.ones(3)]
        low = min((rig.world(n, f) @ c)[1].min() for n, c in feet)
        x, z = track(sway, t)
        f["root"] = [np.array([x, -low, z]), np.zeros(3), np.ones(3)]
        frames.append(f)
    return frames


def euler(m):
    return np.degrees([np.arctan2(m[2, 1], m[2, 2]), np.arcsin(np.clip(-m[2, 0], -1, 1)), np.arctan2(m[1, 0], m[0, 0])])


def throw(rig, frames, name, at, push, spin, gone, peel=0.0):
    """Let a bone go at time `at`: it falls in world space whatever its parent does, lies down and has shrunk away at `gone`."""
    i0, g = round(at / STEP), rig.groups[name]
    start, o = rig.world(name, frames[i0]), np.array(g["origin"], float)
    c, rest, last = (start @ rig.middle(name))[:3], np.array(g.get("rotation") or (0, 0, 0), float), None
    for i in range(i0, len(frames)):
        t = (i - i0) * STEP
        fall = max(0, t - peel)
        y = c[1] + push[1] * t - 45 * fall * fall * 2
        floor = min(1.2, c[1])
        land = y < floor
        k = min(t, np.sqrt(max(c[1] - floor, 0) / 90) + peel + max(push[1], 0) / 90) if land else t
        size = np.clip((gone - i * STEP) / 0.35, 0, 1)
        m = np.eye(4)
        m[:3, :3] = turn(np.array(spin) * k, (0, 0, 0))[:3, :3] * max(size, 1e-3)
        m[:3, 3] = [c[0] + push[0] * k, max(y, floor), c[2] + push[2] * k]
        back = np.eye(4)
        back[:3, 3] = -c
        l = np.linalg.inv(rig.world(rig.up[name], frames[i])) @ m @ back @ start
        rot = euler(l[:3, :3] / max(size, 1e-3)) - rest
        if last is not None: rot = last + (rot - last + 180) % 360 - 180
        last = rot
        frames[i][name] = [(l @ np.append(o, 1))[:3] - o, rot, np.full(3, float(size))]


def scale(frames, name, f):
    for i, fr in enumerate(frames): fr.setdefault(name, [np.zeros(3), np.zeros(3), np.ones(3)])[2] = np.full(3, float(f(i * STEP)))


def grow(a, b):
    def f(t):
        u = np.clip((t - a) / (b - a), 0, 1)
        return 1 + 2.4 * (u - 1) ** 3 + 1.4 * (u - 1) ** 2 if u > 0 else 0  # overshoots like a crack of ice
    return f


def shed(rig):
    frames = pose(rig, CHANGE, [(0.45, 1.9, 2.2)])
    side = lambda n: np.sign((rig.world(n, {}) @ rig.middle(n))[0]) or 1
    throw(rig, frames, "axe", 0.1, (9, 4, -4), (50, 20, 0), 2.3)
    order = {"cape": 0.75, "chest_cloth": 0.9, "arm_l_cloth": 1.0, "body_cloth": 1.15, "leg_l_cloth": 1.25, "leg_r_cloth": 1.2, "head_skin": 1.1, "head_hair": 1.0, "neck_skin": 1.2, "chest_skin": 1.05, "body_skin": 1.25,
             "arm_l_skin": 1.1, "forearm_l_skin": 1.2, "shin_l_skin": 1.35, "foot_l_skin": 1.4}
    for n in rig.cubes:
        if not n.endswith("_core") and n not in ("axe", "mist"):
            s, back = side(n), n == "cape" or n.endswith(("cloth", "hair"))
            throw(rig, frames, n, order.get(n.removesuffix("2"), 1.2) + 0.15 * n.endswith("2"), (s * (7 if back else 16 - 9 * n.endswith("2")), 5, 12 if back else -6 - 9 * n.endswith("2")), (145, 0, 0) if n == "cape" else (55 if back else -60, 20 * s, -45 * s), 2.45, 0.12)
    for n in rig.cubes:
        if n.endswith("_core"): scale(frames, n, lambda t: t < SWAP - 1e-6)
    scale(frames, "mist", lambda t: np.clip((2.4 - t) / 0.4, 0, 1))
    return frames


def emerge(rig, ground):
    frames = pose(rig, CHANGE, [(0.45, 1.9, 2.2)])
    for f, g in zip(frames, ground): f["root"] = g["root"]
    late = {"chest": 0, "body": 0.05, "arm": 0.15, "leg": 0.15, "neck": 0.15, "forearm": 0.3, "shin": 0.3, "head": 0.4, "foot": 0.4}
    for n in rig.cubes:
        k = late.get(n.split("_")[0], 0)
        if n.endswith("_core"): scale(frames, n, lambda t: t >= SWAP - 1e-6)
        if n.endswith("_plate"): scale(frames, n, grow(1.2 + k, 1.5 + k))
        if n.endswith("_spike"): scale(frames, n, grow(1.65 + k * 0.5, 1.85 + k * 0.5))
    scale(frames, "mist", lambda t: np.clip((t - SWAP) / 0.6, 0, 1))
    return frames


def burst(rig):
    frames = pose(rig, CRUMBLE, [(0.75, 1.3, 4)])
    heart, rng = (rig.world("chest", frames[round(BURST / STEP)]) @ [0, 29, 0, 1])[:3], np.random.default_rng(7)
    early = {"arm_l_spike": 0.35, "forearm_l_plate": 0.5, "head_spike": 0.55, "chest_spike": 0.65, "arm_r_plate": 0.75, "leg_l_plate": 0.85}  # slides off while it goes down
    for n in rig.cubes:
        if n == "mist": continue
        at = early.get(n, BURST)
        out = (rig.world(n, frames[round(at / STEP)]) @ rig.middle(n))[:3] - heart
        out = out / (np.linalg.norm(out) + 1) + rng.uniform(-0.35, 0.35, 3)
        if n in early: throw(rig, frames, n, at, (out[0] * 8, 2, out[2] * 8), rng.uniform(-70, 70, 3), 1.75)
        else: throw(rig, frames, n, at, (out[0] * 85, 34 + abs(out[1]) * 40, out[2] * 85), rng.uniform(-170, 170, 3), rng.uniform(1.8, 2.2))
    scale(frames, "mist", lambda t: 1 + 0.7 * np.clip((t - BURST) / 0.15, 0, 1) if t < 1.7 else np.clip((2.2 - t) / 0.5, 0, 1) * 1.7)
    return frames


def write(rig, name, loop, frames):
    anim = {"uuid": str(uuid.uuid5(uuid.NAMESPACE_OID, name)), "name": name, "loop": loop, "override": False, "length": round((len(frames) - 1) * STEP, 3), "snapping": 20, "selected": False,
            "anim_time_update": "", "blend_weight": "", "start_delay": "", "loop_delay": "", "animators": {}}
    for n in sorted({n for f in frames for n in f}):
        keys = []
        for ch, (label, rest) in enumerate((("position", 0), ("rotation", 0), ("scale", 1))):
            v = np.array([f[n][ch] if n in f else np.full(3, rest) for f in frames]).round(3) + 0.0
            if np.abs(v - rest).max() < 0.02: continue
            keep = [0]
            for i in range(1, len(v)):  # a client turns the short way from key to key: never more than a sixth of a turn at once
                if i == len(v) - 1 or np.abs(v[i - 1] + v[i + 1] - 2 * v[i]).max() > 0.004 or label == "rotation" and np.abs(v[i + 1] - v[keep[-1]]).max() > 60: keep.append(i)
            keys += [{"channel": label, "data_points": [dict(zip("xyz", v[i].tolist()))], "uuid": str(uuid.uuid5(uuid.NAMESPACE_OID, f"{name}{n}{label}{i}")), "time": round(i * STEP, 3), "color": -1, "interpolation": "linear"} for i in keep]
        if keys: anim["animators"][rig.groups[n]["uuid"]] = {"name": n, "type": "bone", "keyframes": keys}
    rig.d.setdefault("animations", []).append(anim)


def read(d, name, t):
    """Poses from the keys in the file, so that previews show what was written."""
    anim, names, out = next(a for a in d["animations"] if a["name"] == name), {g["uuid"]: g["name"] for g in d["groups"]}, {}
    for u, a in anim["animators"].items():
        p = [np.zeros(3), np.zeros(3), np.ones(3)]
        for ch, label in enumerate(("position", "rotation", "scale")):
            k = [(q["time"], *(q["data_points"][0][c] for c in "xyz")) for q in a["keyframes"] if q["channel"] == label]
            if k: p[ch] = np.array([np.interp(t, [q[0] for q in k], [q[j] for q in k]) for j in (1, 2, 3)])
        out[names[u]] = p
    return out


SCENES = {"frozen_idle": (("frozen", "idle"),), "frozen_walk": (("frozen", "walk"),), "frozen_attack": (("frozen", "attack"),), "change": (("frozen", "shed"), ("frozen_ice", "emerge")),
          "ice_walk": (("frozen_ice", "walk"),), "ice_attack": (("frozen_ice", "attack"),), "ice_death": (("frozen_ice", "death"),)}


def frame(job):
    scene, t, yaw, size, zoom = job
    out = []
    for model, anim in SCENES[scene]:
        d = json.loads((HERE / f"{model}.bbmodel").read_text(encoding="utf-8"))
        out += list(faces(d, read(d, anim, t)))
    return shoot(out, yaw, 8, size, zoom, (0, 26, -3), 1)


def film(pool, scene, yaws=(-35,), fps=20, size=(420, 520), zoom=7.6):
    d = json.loads((HERE / f"{SCENES[scene][0][0]}.bbmodel").read_text(encoding="utf-8"))
    anim = next(a for a in d["animations"] if a["name"] == SCENES[scene][0][1])
    n = round(anim["length"] * fps)
    return [list(pool.map(frame, [(scene, i / fps, y, size, zoom) for i in range(n)])) for y in yaws]


def main():
    rigs = {n: Rig(json.loads((HERE / f"{n}.bbmodel").read_text(encoding="utf-8"))) for n in ("frozen", "frozen_ice")}
    for r in rigs.values():
        r.d["animations"] = []
        write(r, "idle", "loop", pose(r, IDLE)), write(r, "walk", "loop", pose(r, WALK, creak=CREAK)), write(r, "attack", "once", pose(r, ATTACK))
    old, ice = rigs["frozen"], rigs["frozen_ice"]
    write(old, "shed", "hold", shed(old)), write(ice, "emerge", "once", emerge(ice, pose(old, CHANGE, [(0.45, 1.9, 2.2)]))), write(ice, "death", "hold", burst(ice))
    for n, r in rigs.items(): (HERE / f"{n}.bbmodel").write_text(json.dumps(r.d), encoding="utf-8")


if __name__ == "__main__":
    main()
    with ProcessPoolExecutor() as pool:
        for s in sys.argv[1:] or SCENES:
            a, b = film(pool, s, (-35, 60))
            from PIL import Image
            both = []
            for p, q in zip(a, b):
                im = Image.new("RGB", (p.width * 2, p.height))
                im.paste(p, (0, 0)), im.paste(q, (p.width, 0))
                both.append(im)
            both[0].save(HERE / f"{s}.gif", save_all=True, append_images=both[1:], duration=50, loop=0)
            print(s, len(both), "frames")
