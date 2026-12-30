"""Animations of the boss, in the units of boss.py. Spines and heads are keyed as angles; hands and feet are keyed as places in the world and the
arms and legs are solved to reach them, so palms stay on the ground, soles do not slide and both hands stay on the axe.
Cape, hair and tabard follow by themselves. Baked every 0.05 s as in motion.py. +x leans the body back, -Z is the front, +X its right side.
Usage: python boss_motion.py [scene ...]   (writes the animations into frozen_boss.bbmodel and a gif of each; boss_ice.py has his change into ice)"""
import json, sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import numpy as np
from PIL import Image

import motion as M
from shot import faces, shoot, turn

HERE, STEP = Path(__file__).parent, M.STEP
X, Y, Z = np.eye(3)
SIDE = {"r": 1, "l": -1}


def rot(*a): return turn(a, (0, 0, 0))[:3, :3]
def unit(v): return np.asarray(v, float) / max(np.linalg.norm(v), 1e-9)


def hand(side, palm, fingers):
    """Turn of a hand whose palm and fingers look these ways."""
    y = -unit(fingers)
    x = -SIDE[side] * np.asarray(palm, float)
    x = unit(x - y * (x @ y))
    return np.stack([x, y, np.cross(x, y)], 1)


def axe_turn(head, edge):
    y = unit(head)
    z = unit(np.asarray(edge, float) - y * (np.asarray(edge, float) @ y))
    return np.stack([np.cross(y, z), y, z], 1)


def holding(head, edge):
    """Turn of the right hand when the axe points at `head` and one of its edges at `edge`."""
    return axe_turn(head, edge) @ rot(-90, 0, 0).T


def smooth(keys, t):
    """Through every key without stopping at it, and without shooting past one (monotone cubic)."""
    T, V = np.array([k[0] for k in keys], float), np.array([k[1] for k in keys], float).reshape(len(keys), -1)
    if len(T) == 1 or t <= T[0]: return V[0]
    if t >= T[-1]: return V[-1]
    h, d = np.diff(T), np.diff(V, axis=0) / np.diff(T)[:, None]
    m = np.zeros_like(V)
    for i in range(1, len(T) - 1):
        a, b = 2 * h[i] + h[i - 1], h[i] + 2 * h[i - 1]
        ok = d[i - 1] * d[i] > 0
        m[i] = np.where(ok, (a + b) / (a / np.where(ok, d[i - 1], 1) + b / np.where(ok, d[i], 1)), 0)
    i = np.searchsorted(T, t, "right") - 1
    u = (t - T[i]) / h[i]
    return V[i] * (1 + 2 * u) * (1 - u) ** 2 + m[i] * h[i] * u * (1 - u) ** 2 + V[i + 1] * u * u * (3 - 2 * u) + m[i + 1] * h[i] * u * u * (u - 1)


def slerp(a, b, u):
    r = a.T @ b
    ang = np.arccos(np.clip((np.trace(r) - 1) / 2, -1, 1))
    if ang < 1e-5: return b
    if ang > np.pi - 1e-3:
        r = r @ rot(0.2, 0.1, 0)
        ang = np.arccos(np.clip((np.trace(r) - 1) / 2, -1, 1))
    k = np.array([r[2, 1] - r[1, 2], r[0, 2] - r[2, 0], r[1, 0] - r[0, 1]]) / (2 * np.sin(ang))
    K = np.array([[0, -k[2], k[1]], [k[2], 0, -k[0]], [-k[1], k[0], 0]])
    return a @ (np.eye(3) + np.sin(ang * u) * K + (1 - np.cos(ang * u)) * K @ K)


def turned(keys, t):
    if t <= keys[0][0]: return keys[0][1]
    for a, b in zip(keys, keys[1:]):
        if t <= b[0]:
            u = (t - a[0]) / (b[0] - a[0])
            return slerp(a[1], b[1], u * u * (3 - 2 * u))
    return keys[-1][1]


def fling(rig, frames, name, at, push, spin, gone):
    """As motion.throw, for bones whose parents fly as well: from time `at` it tumbles through the world by itself, lies down and shrinks away until `gone`.
    Parents have to be flung before their children."""
    i0, rest, last = round(at / STEP), rig.rest[name], None
    start, o = rig.world(name, frames[i0]), rig.at[name]
    c = (start @ rig.middle(name))[:3]
    floor = min(1.5, c[1])
    lands = (push[1] + np.sqrt(push[1] ** 2 + 4 * 90 * (c[1] - floor))) / 180
    for i in range(i0, len(frames)):
        t = (i - i0) * STEP
        k, size = min(t, lands), np.clip((gone - i * STEP) / 0.5, 0.02, 1)
        m, back = np.eye(4), np.eye(4)
        m[:3, :3] = rot(*(np.array(spin) * k)) * size
        m[:3, 3] = [c[0] + push[0] * k, c[1] + push[1] * k - 90 * k * k, c[2] + push[2] * k]
        back[:3, 3] = -c
        l = np.linalg.inv(rig.world(rig.up[name], frames[i])) @ m @ back @ start
        s = np.cbrt(np.linalg.det(l[:3, :3]))
        ang = M.euler(l[:3, :3] / s) - rest
        if last is not None: ang = last + (ang - last + 180) % 360 - 180
        last = ang
        frames[i][name] = [(l @ np.append(o, 1))[:3] - o, ang, np.full(3, float(s))]


class Rig(M.Rig):
    """The skeleton in drawing units; `d` stays as it is in the file."""
    def __init__(self, name, scale):
        self.file, self.scale = HERE / f"{name}.bbmodel", scale
        super().__init__(json.loads(self.file.read_text(encoding="utf-8")))
        self.d["animations"] = []
        self.groups = {n: g | {"origin": [v / scale for v in g["origin"]]} for n, g in self.groups.items()}
        self.at = {n: np.array(g["origin"], float) for n, g in self.groups.items()}
        self.rest = {n: np.array(g.get("rotation") or (0, 0, 0), float) for n, g in self.groups.items()}
        self.weapon = next((n for n in ("axe", "sword") if n in self.at), None)
        self.grip = self.at[self.weapon] - self.at["hand_r"] if self.weapon else np.array([-1.5, -4.6, 0])

    def corners(self, name):
        for c in super().corners(name): yield np.append(c[:3] / self.scale, 1)

    def write(self, name, frames, loop=False):
        done = [{n: [p * self.scale, a.copy(), s] for n, (p, a, s) in f.items() if n in self.at} for f in frames]
        for n in {n for f in done for n in f}:
            for f in done: f.setdefault(n, [np.zeros(3), np.zeros(3), np.ones(3)])
        for a, b in zip(done, done[1:]):  # no jumps of a whole turn between two keys
            for n in b: b[n][1] = a[n][1] + (b[n][1] - a[n][1] + 180) % 360 - 180
        M.write(self, name, "loop" if loop else "once", done)

    def animate(self, specs, loops):
        for n, s in specs.items(): self.write(n, build(self, s | {"name": n}, n in loops), n in loops)

    def save(self): self.file.write_text(json.dumps(self.d), encoding="utf-8")


def rolled(keys, t):
    return float(smooth(keys, t)[0])


FIST, OPEN, CLAW = 1.0, 0.0, 0.45
MAGIC = ("orb", "sigil", "sigil_in", "sigil_far", "sigil_arm") + tuple(f"dust_{i}" for i in range(10))  # at size 0 unless an animation says otherwise


def build(rig, spec, loop=False):
    """spec: length, root [(t, place)], spine {bone: [(t, angles)]}, hands / feet {side: [(t, place, turn)]} for wrists and ankles in the world,
    curl {side: [(t, amount)]}, elbow {side: [(t, direction)]}, size {bone: [(t, size)]}, shake [(from, to, degrees)],
    haft [(t, share)]: how far the left hand has taken hold of the haft below the right one."""
    frames, missed = [], (0, 0, "")
    for i in range(round(spec["length"] / STEP) + 1):
        t, f = i * STEP, {}

        def put(bone, pos=(0, 0, 0), ang=(0, 0, 0), size=1): f[bone] = [np.array(pos, float), np.array(ang, float), np.full(3, float(size))]
        put("root", smooth(spec["root"], t))
        for b in ("body", "chest", "neck", "head"):
            a = smooth(spec["spine"][b], t)
            for s, e, k in spec.get("shake", ()):
                if s < t < e: a = a + np.sin(np.array([41, 57, 49]) * t + len(b) * 2.1) * k * min(1, (t - s) * 5, (e - t) * 5)
            put(b, ang=a)

        def reach(top, mid, end, place, facing, pole, fold):
            nonlocal missed
            up = rig.world(rig.up[top], f)
            o, L1, L2 = (up @ np.append(rig.at[top], 1))[:3], np.linalg.norm(rig.at[mid] - rig.at[top]), np.linalg.norm(rig.at[end] - rig.at[mid])
            v = place - o
            far = np.linalg.norm(v)
            slack = np.zeros(3)
            if t < spec.get("strict", 0) and far > L1 + L2 - 0.5:  # out of sight in the ground the arm may leave its shoulder
                slack = unit(v) * (far - L1 - L2 + 0.5)
                o, v, far = o + slack, v - slack, L1 + L2 - 0.5
            D = np.clip(far, abs(L1 - L2) + 0.3, L1 + L2 - 0.02)
            missed = max(missed, (far - L1 - L2, round(t, 2), end))
            u = unit(v)
            e = unit(np.asarray(pole, float) - u * (np.asarray(pole, float) @ u))
            a = (L1 * L1 - L2 * L2 + D * D) / (2 * D)
            knee = o + a * u + np.sqrt(max(L1 * L1 - a * a, 0)) * e
            hinge = np.cross(e, u) * fold

            def limb(d): return np.stack([hinge, -d, np.cross(hinge, -d)], 1)
            W1, W2 = limb(unit(knee - o)), limb(unit(o + D * u - knee))
            put(top, up[:3, :3].T @ slack, M.euler(up[:3, :3].T @ W1)), put(mid, ang=M.euler(W1.T @ W2))
            put(end, ang=M.euler(W2.T @ facing) - rig.rest[end])

        for b in MAGIC + (rig.weapon,): put(b, size=max(rolled(spec.get("size", {}).get(b, [(0, b not in MAGIC)]), t), 0))
        for s, k in SIDE.items():
            F = spec["feet"][s]
            reach(f"leg_{s}", f"shin_{s}", f"foot_{s}", smooth([(q[0], q[1]) for q in F], t), turned([(q[0], q[2]) for q in F], t), smooth(spec.get("knee", {}).get(s, [(0, (k * 0.25, 0, -1))]), t), -1)
            H = spec["hands"][s]
            place, facing = smooth([(q[0], q[1]) for q in H], t), turned([(q[0], q[2]) for q in H], t)
            if s == "l" and "haft" in spec:
                share = float(smooth(spec["haft"], t)[0])
                if share > 0:
                    A = rig.world(rig.weapon, f)
                    lh = hand("l", A[:3, 0], -A[:3, 2] if A[:3, 2] @ (0, 1, 0.3) < 0 else A[:3, 2])
                    grip = (A @ np.append(rig.at[rig.weapon] - 4.6 * Y, 1))[:3]
                    place, facing = place + (grip - lh @ np.array([1.5, -4.6, 0]) - place) * share, slerp(facing, lh, share)
            reach(f"arm_{s}", f"forearm_{s}", f"hand_{s}", place, facing, smooth(spec.get("elbow", {}).get(s, [(0, (k * 0.55, -0.35, 1))]), t), 1)
            put(f"pauldron_{s}", ang=M.euler(slerp(np.eye(3), rot(*f[f"arm_{s}"][1]), 0.38)))
            c = rolled(spec.get("curl", {}).get(s, [(0, 1)]), t)
            for j in range(1, 5):
                spread = (j - 2.5) * -7 * max(0, 1 - c * 2.2)
                put(f"finger_{s}{j}", ang=(spread, 0, -k * (4 + 82 * c + (j - 2.5) * 3 * (0.1 < c < 0.9)))), put(f"tip_{s}{j}", ang=(0, 0, -k * (6 + 92 * c)))
            put(f"finger_{s}5", ang=(-20 * c, 0, -k * 62 * c)), put(f"tip_{s}5", ang=(0, 0, -k * 50 * c))
        if f["orb"][2][0]: f["orb"][1] = np.array([t * 140, t * 260, 0])
        for b, turns in (("sigil", (40, 0, 0)), ("sigil_in", (-130, 0, 0)), ("sigil_far", (80, 0, 0)), ("sigil_arm", (0, 150, 0))):
            if f[b][2][0]: f[b][1] = np.array(turns) * t
        for b in set(f) - set(rig.at): del f[b]
        for b, move in spec.get("extra", {}).items():
            f[b] = [np.array(v, float) for v in move(t)]
        frames.append(f)
    follow(rig, frames, loop)
    if missed[0] > 0.6: print(f"  {spec['name']}: {missed[2]} is {missed[0]:.1f} short at {missed[1]}")
    return frames


CLOTH = {  # hangs on, leans out by itself, share of the turn it makes up for, stiffness
    "cape": ("chest", -6, 0.8, 90), "cape_mid": ("chest", -3, 0.2, 55), "cape_low": ("chest", -2, 0.05, 38), "hair": ("head", -2, 0.85, 80), "tabard": ("body", 3, 0.85, 80)}


def follow(rig, frames, loop):
    """Cloth and hair hang down whatever the body does, lag behind it and trail when it moves."""
    places = [{c: rig.world(on, f) for c, (on, *_) in CLOTH.items() if c in rig.at} for f in frames]
    for c, (_, out, share, k) in CLOTH.items():
        if c not in rig.at: continue
        q, path = None, []
        for lap in range(3 if loop else 1):
            path = []
            for i, w in enumerate(places):
                before = places[i - 1 if i else (-2 if loop else 0)]
                at, was = ((m[c] @ np.append(rig.at[c], 1))[:3] for m in (w, before))
                v, up = w[c][:3, :3].T @ (at - was) / STEP, w[c][:3, 1]
                pitch, roll = np.degrees(np.arctan2(up[2], up[1])), np.degrees(np.arctan2(up[0], up[1]))
                goal = np.array([out - pitch * share + np.clip(v[2] * 0.3, -24, 12), np.clip(roll * share - v[0] * 0.25, -22, 22)])
                goal[0] = np.clip(goal[0], 2, 60) if c == "tabard" else np.clip(goal[0], -40, 6 + max(0, -pitch) * 0.7)
                if q is None: q = np.append(goal, (0, 0))
                for _ in range(4):
                    q[2:] += ((goal - q[:2]) * k - q[2:] * 1.1 * np.sqrt(k)) * STEP / 4
                    q[:2] += q[2:] * STEP / 4
                path.append(q[:2].copy())
        gap = path[0] - path[-1] if loop else np.zeros(2)
        for i, f in enumerate(frames):
            a = path[i] + gap * i / (len(frames) - 1)
            f[c] = [np.zeros(3), np.array([a[0], 0, a[1]]), np.ones(3)]


# --- stances -----------------------------------------------------------------------------------------------------------------------------------
def sole(yaw=0, pitch=0): return rot(0, yaw, 0) @ rot(pitch, 0, 0)


# On guard: the axe stands head down before him, the right hand on its grip, the left resting on its end.
AXE_AT = np.array([0, 0, -13.5])
G_HAND_R = holding((0, -1, 0), (1, 0, 0.12))
G_HAND_L = hand("l", (0.2, -1, -0.1), (1, -0.1, -0.5))
GUARD_SPINE = {"body": (-2, 0, 0), "chest": (-6, 0, 0), "neck": (-4, 0, 0), "head": (2, 6, -2)}
FEET = {"r": ((5.8, 1.8, 0.5), sole(-16)), "l": ((-5.8, 1.8, -0.5), sole(16))}
# Ready to fight: weight low, the axe slanting down past his right foot, the free hand a claw.
READY = {"root": (0, -1.6, 0), "spine": {"body": (-8, -10, 0), "chest": (-10, -8, 2), "neck": (-6, 4, 0), "head": (14, 14, -4)},
         "r": ((13.5, 17.5, -6), holding((0.32, -0.62, -0.72), (0.5, -0.6, 0.5))), "l": ((-13.4, 18.5, -8.5), hand("l", (0.7, -0.2, 0.4), (0.25, -0.8, -0.6))),
         "r_foot": ((6.2, 1.8, 3.6), sole(-26)), "l_foot": ((-5.6, 1.8, -3.4), sole(10))}
BONES = ("body", "chest", "neck", "head")


def specs(rig):
    R, out = READY, {}
    top = AXE_AT + np.array([0, 24.2, 0])  # the grip, with the axe driven into the ground up to its blades
    gr, gl = top - G_HAND_R @ rig.grip, top + np.array([0, 7.2, 0]) - G_HAND_L @ np.array([0.9, -2.6, 0])
    G, GL, RR, RL = (gr, G_HAND_R), (gl, G_HAND_L), R["r"], R["l"]

    def arc(first, last, **mid): return {b: [(0, first[b])] + mid.get(b, []) + [(mid["end"], last[b])] for b in BONES}
    down = {s: hand(s, (0, -1, 0), (SIDE[s] * 0.25, 0, -1)) for s in "rl"}
    sky = {s: hand(s, (0, 0, -1), (SIDE[s] * 0.15, 1, 0)) for s in "rl"}
    pr, pl = np.array([13.5, 2.0, -8.0]), np.array([-13.5, 2.0, -8.0])

    # rises: one hand, the other hand, the head, a knee, and then all of him; draws the axe out of the cold and plants it
    out["arrive"] = dict(length=6.6, strict=2.7,
        root=[(0, (0, -76, 2)), (0.75, (1, -69, 0)), (1.35, (-1, -67, 0)), (1.7, (0, -66, 0)), (2.2, (0, -40, -1)), (2.45, (0, -40.5, -1)), (2.95, (0, -18, 0)), (3.15, (0, -16.5, 0)), (3.6, (0, -9, 1)), (4.0, (0, -8.6, 1)), (4.6, (0, 0, 0)), (6.6, (0, 0, 0))],
        spine={"body": [(0, (0, 0, 0)), (1.7, (-4, 0, 0)), (2.2, (-16, 0, 4)), (2.45, (-20, 0, 4)), (2.95, (-26, 0, -4)), (3.6, (-34, 6, 0)), (4.0, (-34, 6, 0)), (4.6, (2, 0, 0)), (4.85, (10, 0, 0)), (5.35, (9, 0, 0)), (5.9, (-4, 0, 0)), (6.6, GUARD_SPINE["body"])],
               "chest": [(0, (0, 0, 0)), (0.7, (0, 14, -8)), (1.35, (0, -14, 8)), (1.75, (-8, 0, 0)), (2.2, (-16, 0, 6)), (2.95, (-22, 0, -6)), (3.6, (-26, 0, 0)), (4.0, (-28, 0, 0)), (4.6, (2, 0, 0)), (4.85, (16, 0, 0)), (5.35, (14, 0, 0)), (5.9, (-12, 0, 0)), (6.6, GUARD_SPINE["chest"])],
               "neck": [(0, (0, 0, 0)), (2.2, (-6, 0, 0)), (3.8, (-6, 0, 0)), (4.85, (12, 0, 0)), (5.35, (10, 0, 0)), (6.6, GUARD_SPINE["neck"])],
               "head": [(0, (-20, 0, 0)), (1.9, (-24, 0, 6)), (2.3, (4, 0, 10)), (2.6, (22, -14, -4)), (3.0, (26, 12, 4)), (3.6, (30, 0, 0)), (4.0, (34, 0, 0)), (4.5, (0, 0, 0)), (4.85, (24, 0, 5)), (5.35, (22, 0, -5)), (5.9, (0, 0, 0)), (6.6, GUARD_SPINE["head"])]},
        hands={"r": [(0, (9, -22, -4), sky["r"]), (0.35, (12, -8, -5), sky["r"]), (0.62, (13, 9, -6), sky["r"]), (0.75, (13.4, 9.6, -6.6), sky["r"]), (0.92, pr, down["r"]), (3.75, pr, down["r"]), (4.15, (14.5, 9, -7), hand("r", (0, -0.6, 1), (0.3, -1, -0.3))), (4.6, (20, 26, -5), hand("r", (0, 0.5, -1), (0.6, -0.3, -0.7))), (4.9, (25, 31, -4), hand("r", (0, 1, -0.4), (1, 0.1, -0.5))), (5.35, (22, 36, -7), holding((0.25, 1, -0.1), (0, 0, 1))), (5.75, gr + [3, 9, 0], holding((0.1, 0.0, -1), (1, 0, 0))), (6.0, gr + [0.3, 1.6, 0], G_HAND_R), (6.1, *G), (6.6, *G)],
               "l": [(0, (-9, -24, -4), sky["l"]), (0.9, (-11, -14, -5), sky["l"]), (1.22, (-13, 9, -6), sky["l"]), (1.36, (-13.4, 9.6, -6.6), sky["l"]), (1.53, pl, down["l"]), (3.6, pl, down["l"]), (4.05, (-14.5, 9, -7), hand("l", (0, -0.6, 1), (-0.3, -1, -0.3))), (4.6, (-20, 24, -5), hand("l", (0, 0.5, -1), (-0.6, -0.3, -0.7))), (4.9, (-25, 30, -4), hand("l", (0, 1, -0.4), (-1, 0.1, -0.5))), (5.4, (-23, 29, -5), hand("l", (0, 1, -0.4), (-1, 0, -0.6))), (6.35, *GL), (6.6, *GL)]},
        feet={"r": [(0, (4.5, -74, 2), sole(0, -40)), (1.7, (4.5, -64, 2), sole(0, -40)), (2.2, (4.5, -37, 6), sole(0, -50)), (2.95, (5, -11, 10), sole(0, -55)), (3.5, (5.6, 2.8, 9), sole(-8, -55)), (4.1, (5.6, 2.8, 8), sole(-8, -50)), (4.5, *FEET["r"]), (6.6, *FEET["r"])],
              "l": [(0, (-4.5, -74, 2), sole(0, -40)), (1.7, (-4.5, -64, 2), sole(0, -40)), (2.2, (-4.5, -37, 5), sole(0, -40)), (2.75, (-5, -8, -2), sole(0, -20)), (3.05, (-6, 5, -7), sole(8, 12)), (3.25, (-6, 1.8, -7), sole(12)), (4.2, (-6, 1.8, -7), sole(12)), (4.45, (-5.8, 4, -4), sole(12, -8)), (4.7, *FEET["l"]), (6.6, *FEET["l"])]},
        curl={"r": [(0, CLAW), (0.7, 0.15), (0.92, OPEN), (1.0, 0.2), (3.7, 0.22), (4.6, CLAW), (4.95, 0.1), (5.2, FIST), (6.6, FIST)], "l": [(0, CLAW), (1.3, 0.15), (1.53, OPEN), (1.62, 0.2), (3.6, 0.22), (4.6, CLAW), (5.4, 0.3), (6.3, 0.35), (6.6, 0.35)]},
        elbow={s: [(0, (k, 0, 0.6)), (0.95 if k > 0 else 1.55, (k, 0.5, 0.6)), (3.6, (k, 0.6, 0.5)), (4.6, (k * 0.4, -0.5, 1)), (6.6, (k, -0.4, 0.6))] for s, k in SIDE.items()},
        size={"axe": [(0, 0), (4.95, 0), (5.15, 0.8), (5.28, 1.06), (5.4, 1), (6.6, 1)]}, shake=[(1.9, 2.5, 2.2), (2.6, 3.1, 1.6), (4.75, 5.4, 1.5)])

    wide = {s: [(0, (k, -0.4, 0.6))] for s, k in SIDE.items()}
    feet = {s: [(0, *FEET[s])] for s in "rl"}
    out["guard"] = dict(length=4.0, root=[(0, (0, 0, 0)), (2, (0, -0.35, 0)), (4, (0, 0, 0))],
        spine=arc(GUARD_SPINE, GUARD_SPINE, end=4, chest=[(1.8, (-3, 0, 0))], head=[(1.3, (0, 10, -2)), (2.4, (3, -12, 4)), (3.2, (3, -10, 3))]),
        hands={"r": [(0, *G)], "l": [(0, *GL)]}, feet=feet, curl={"r": [(0, FIST)], "l": [(0, 0.35), (2, 0.28), (4, 0.35)]}, elbow=wide)

    # calls the icicles without leaving his place: the hand goes up with the circles, closes, and comes down with the ice
    up, press = hand("l", (0.1, 1, -0.1), (-0.35, 0.25, -1)), hand("l", (0.2, -1, 0), (0.1, -0.2, -1))
    out["icicle"] = dict(length=2.8, root=[(0, (0, 0, 0)), (0.7, (0, 0.2, 0)), (1.75, (0, -1.4, 0)), (2.1, (0, -1.2, 0)), (2.8, (0, 0, 0))],
        spine=arc(GUARD_SPINE, GUARD_SPINE, end=2.8, body=[(0.7, (5, 8, 0)), (1.5, (6, 9, 0)), (1.72, (-10, -8, 0)), (2.1, (-9, -7, 0))], chest=[(0.7, (8, 8, 3)), (1.5, (10, 9, 4)), (1.72, (-14, -8, -2)), (2.1, (-13, -7, -2))],
                  neck=[(0.8, (6, 0, 0)), (1.5, (6, 0, 0)), (1.75, (-4, 0, 0))], head=[(0.7, (14, -8, 4)), (1.5, (16, -8, 5)), (1.74, (18, 8, -4)), (2.2, (16, 8, -4))]),
        hands={"r": [(0, *G)], "l": [(0, *GL), (0.3, (-16, 32, -12), hand("l", (0.3, 0.6, -0.4), (0, -0.2, -1))), (0.75, (-24.5, 42, -4), up), (1.1, (-24.5, 43, -3.5), up), (1.45, (-24, 44, -2.5), hand("l", (0.2, 0.8, -0.5), (0, 0.8, -0.4))), (1.72, (-14, 22, -16), press), (2.05, (-14, 21.5, -15.5), press), (2.8, *GL)]},
        feet=feet, curl={"r": [(0, FIST)], "l": [(0, 0.35), (0.7, 0.12), (1.2, 0.18), (1.42, FIST), (1.62, 0.9), (1.74, OPEN), (2.1, 0.08), (2.8, 0.35)]},
        elbow={"r": wide["r"], "l": [(0, (-1, -0.4, 0.6)), (0.7, (-1, 0, 0.3)), (2.8, (-1, -0.4, 0.6))]}, size={"orb": [(0, 0), (0.6, 0), (0.95, 0.75), (1.35, 0.95), (1.45, 0), (2.8, 0)]}, shake=[(1.0, 1.5, 1.0)])

    # the guard is over: tears the axe out of the ground and roars
    out["awaken"] = dict(length=2.6, root=[(0, (0, 0, 0)), (0.35, (0, -2.4, 0)), (0.7, (0, 0.2, 0)), (1.6, (0, 0, 0)), (2.6, R["root"])],
        spine=arc(GUARD_SPINE, R["spine"], end=2.6, body=[(0.35, (-12, 8, 0)), (0.8, (9, 0, 0)), (1.7, (8, 0, 0))], chest=[(0.35, (-16, 8, 0)), (0.8, (17, 0, 0)), (1.7, (15, 0, 0))],
                  neck=[(0.35, (-4, 0, 0)), (0.8, (12, 0, 0)), (1.7, (10, 0, 0))], head=[(0.35, (16, 0, 0)), (0.8, (24, 0, -6)), (1.7, (20, 0, 6))]),
        hands={"r": [(0, *G), (0.3, gr + [0, -1, 0.4], G_HAND_R), (0.55, (18, 30, -14), holding((0.5, -0.1, -1), (0, 1, 0))), (0.85, (23, 40, -3), holding((0.55, 1, 0.1), (0, 0, 1))), (1.7, (22.5, 39, -3), holding((0.5, 1, 0.15), (0, 0, 1))), (2.6, *RR)],
               "l": [(0, *GL), (0.35, (-10, 26, -10), hand("l", (0.6, -0.6, 0), (0.2, -0.6, -1))), (0.85, (-25, 27, -4), hand("l", (0, 1, -0.5), (-1, -0.1, -0.5))), (1.7, (-24, 26, -5), hand("l", (0, 1, -0.5), (-1, -0.2, -0.6))), (2.6, *RL)]},
        feet={"r": [(0, *FEET["r"]), (1.75, *FEET["r"]), (2.05, (6, 4.4, 2.4), sole(-20, -10)), (2.3, *R["r_foot"])], "l": [(0, *FEET["l"]), (0.4, *FEET["l"]), (0.55, (-6.4, 4.6, -3), sole(14, 8)), (0.72, *R["l_foot"])]},
        curl={"r": [(0, FIST)], "l": [(0, 0.35), (0.85, 0.3), (1.7, 0.4), (2.6, CLAW)]}, elbow={s: [(0, (k, -0.4, 0.6)), (2.6, (k * 0.55, -0.35, 1))] for s, k in SIDE.items()}, shake=[(0.75, 1.75, 1.8)])

    planted = {s: [(0, *R[s + "_foot"])] for s in "rl"}
    out["idle"] = dict(length=3.0, root=[(0, R["root"]), (1.5, (0, -2.2, 0)), (3, R["root"])],
        spine=arc(R["spine"], R["spine"], end=3, body=[(1.5, (-9.5, -9, 0))], chest=[(1.5, (-7, -8, 3))], head=[(1.1, (11, 18, -7)), (2.2, (14, 8, 1))]),
        hands={"r": [(0, *RR), (1.6, np.add(RR[0], (0.3, -0.5, 0.2)), RR[1]), (3, *RR)], "l": [(0, *RL), (1.4, np.add(RL[0], (-0.5, 0.8, 0)), RL[1]), (3, *RL)]}, feet=planted, curl={"r": [(0, FIST)], "l": [(0, CLAW), (1.3, 0.3), (3, CLAW)]})

    # heavy steps; the axe is dragged behind
    W, stride = 1.8, 8.5

    def step(s, phase):
        keys = {u + o: (z, y, p) for o in (-2, -1, 0, 1) for u, z, y, p in ((0, -stride, 1.8, 14), (0.07, -stride * 0.8, 1.8, 0), (0.52, stride * 0.86, 1.8, 0), (0.62, stride, 3.2, -28), (0.76, 2, 6.2, -24), (0.9, -stride * 0.9, 4.2, 12))}
        return [((u + phase) * W, (SIDE[s] * 4.8, y, z), sole(-SIDE[s] * 9, p)) for u, (z, y, p) in sorted(keys.items())]

    def beat(*v): return [(i * W / (len(v) - 1), a) for i, a in enumerate(v)]
    def swing(facing, *v): return [(t, a, facing) for t, a in beat(*v)]
    out["walk"] = dict(length=W, root=beat((-1.4, -3.4, 0), (-1.8, -1.6, 0), (0, -2.2, 0), (1.4, -3.4, 0), (1.8, -1.6, 0), (0, -2.2, 0), (-1.4, -3.4, 0)),
        spine={"body": beat((-9, -9, -3), (-7, 0, 0), (-9, 9, 3), (-7, 0, 0), (-9, -9, -3)), "chest": beat((-8, 10, 4), (-11, 0, 0), (-8, -12, -4), (-11, 0, 0), (-8, 10, 4)), "neck": [(0, (-6, 0, 0))], "head": beat((15, 0, -3), (11, 0, 0), (15, 0, 3), (11, 0, 0), (15, 0, -3))},
        hands={"r": swing(holding((0.3, -0.62, 0.78), (0.1, 0.7, 0.6)), (13.6, 17.4, 3.4), (13.8, 18.6, 1), (13.6, 17.4, -0.4), (13.8, 18.4, 1.4), (13.6, 17.4, 3.4)), "l": swing(hand("l", (0.9, 0, 0.3), (0, -1, -0.35)), (-13, 17.5, -9), (-13.6, 15.6, -2), (-13, 17, 5), (-13.6, 15.6, -2), (-13, 17.5, -9))},
        feet={"r": step("r", 0.5), "l": step("l", 0)}, curl={"r": [(0, FIST)], "l": [(0, CLAW)]})

    # a cut from right to left at the height of a man, with a step
    swept, guard_l = hand("l", (0, -0.5, 1), (-0.8, -0.5, 0.35)), hand("l", (0.3, -0.4, -1), (0.4, 0.7, -0.5))
    out["attack"] = dict(length=1.8, root=[(0, R["root"]), (0.6, (2.4, -3, 2.6)), (0.78, (2.4, -3.2, 2)), (0.98, (-1.6, -4.6, -4.5)), (1.25, (-1.8, -4.4, -4.6)), (1.8, R["root"])],
        spine=arc(R["spine"], R["spine"], end=1.8, body=[(0.6, (-4, -30, 0)), (0.78, (-5, -33, 0)), (0.98, (-14, 26, 0)), (1.2, (-14, 34, 0))], chest=[(0.6, (0, -28, -6)), (0.78, (0, -32, -7)), (0.98, (-16, 26, 4)), (1.2, (-14, 32, 4))],
                  head=[(0.6, (6, 50, 0)), (0.78, (6, 54, 0)), (0.98, (20, -40, 0)), (1.2, (18, -46, 0))]),
        hands={"r": [(0, *RR), (0.35, (20, 24, 3), holding((0.9, 0, 0.5), (0.2, 0, -1))), (0.62, (19, 29, 10), holding((0.45, 0.25, 1), (1, 0, -0.45))), (0.78, (18, 29.5, 11), holding((0.3, 0.3, 1), (1, 0, -0.3))), (0.87, (20, 23, -6), holding((1, -0.1, -0.25), (-0.25, 0, -1))), (0.93, (10, 19, -21), holding((0.45, -0.25, -1), (-1, 0, -0.4))), (1.0, (-7, 17.5, -21), holding((-0.75, -0.25, -0.75), (-0.7, 0, 0.7))), (1.2, (-11, 18.5, -17), holding((-1, -0.12, 0.1), (0, 0, 1))), (1.45, (4, 20, -17), holding((-0.2, -0.5, -1), (0.6, -0.4, 0))), (1.8, *RR)],
               "l": [(0, *RL), (0.62, (-6, 26, -17), guard_l), (0.78, (-6, 26.5, -17), guard_l), (0.98, (-21, 21, 1), swept), (1.2, (-20, 21, 5), swept), (1.8, *RL)]},
        feet={"r": [(0, *R["r_foot"]), (0.62, *R["r_foot"]), (0.98, (6.4, 2.8, 4.6), sole(-34, -24)), (1.25, (6.4, 2.8, 4.6), sole(-34, -24)), (1.8, *R["r_foot"])], "l": [(0, *R["l_foot"]), (0.6, (-5.6, 4.4, -2.4), sole(6, 8)), (0.8, (-6, 5, -7), sole(6, 10)), (0.95, (-6.4, 1.8, -10.4), sole(8)), (1.35, (-6.4, 1.8, -10.4), sole(8)), (1.55, (-6, 3.4, -7), sole(8, 6)), (1.8, *R["l_foot"])]},
        curl={"r": [(0, FIST)], "l": [(0, CLAW), (0.7, 0.2), (1.8, CLAW)]}, elbow={"r": [(0, (0.55, -0.35, 1)), (0.7, (1, 0.1, 0.3)), (1, (1, -0.3, 0.5)), (1.8, (0.55, -0.35, 1))]})

    # both hands over the head, and the axe into the ground
    out["slam"] = dict(length=2.4, root=[(0, R["root"]), (0.6, (0, 0.2, 1.5)), (0.95, (0, 0.4, 2.4)), (1.17, (0, -6.4, -5)), (1.5, (0, -6.8, -5)), (1.8, (0, -5, -3.6)), (2.4, R["root"])],
        spine=arc(R["spine"], R["spine"], end=2.4, body=[(0.6, (10, 0, 0)), (0.95, (14, 0, 0)), (1.17, (-30, 0, 0)), (1.5, (-32, 0, 0))], chest=[(0.6, (14, 0, 0)), (0.95, (20, 0, 0)), (1.17, (-26, 0, 0)), (1.5, (-28, 0, 0))],
                  head=[(0.6, (-12, 0, 0)), (0.95, (-18, 0, 0)), (1.17, (34, 0, 0)), (1.5, (36, 0, 0))]),
        hands={"r": [(0, *RR), (0.3, (15, 32, -8), holding((0.3, 0.8, -0.5), (0, 0.5, 1))), (0.6, (7, 48, 5), holding((0.05, 0.5, 1), (0, 1, -0.5))), (0.95, (6, 48.5, 6), holding((0.05, 0.25, 1), (0, 1, -0.25))), (1.08, (5, 47, -10), holding((0, 0.6, -1), (0, -1, -0.6))), (1.17, (4, 21, -22), holding((0, -0.45, -1), (0, -1, 0.45))), (1.5, (4, 20.4, -22), holding((0, -0.47, -1), (0, -1, 0.47))), (1.85, (9, 22, -17), holding((0.1, -0.5, -1), (0.2, -1, 0.4))), (2.4, *RR)],
               "l": [(0, *RL), (0.3, (-7, 34, -13), hand("l", (0.6, 0.2, 0), (0.1, 1, -0.4))), (0.55, (-4, 48, 0), hand("l", (0.6, 0.2, 0), (0.1, 1, -0.4))), (1.5, (-6, 24, -18), hand("l", (0.7, -0.3, 0), (0.3, -0.5, -1))), (1.8, (-9, 23, -15), hand("l", (0.7, -0.3, 0), (0.3, -0.5, -1))), (2.4, *RL)]}, haft=[(0, 0), (0.3, 0), (0.55, 1), (1.5, 1), (1.75, 0), (2.4, 0)],
        feet={"r": [(0, *R["r_foot"]), (0.95, *R["r_foot"]), (1.17, (6.2, 2.8, 5), sole(-20, -30)), (1.6, (6.2, 2.8, 5), sole(-20, -30)), (2.4, *R["r_foot"])], "l": [(0, *R["l_foot"]), (0.6, (-5.8, 5.5, -3.6), sole(8, 10)), (0.95, (-6, 7, -5), sole(8, 14)), (1.12, (-6.2, 1.8, -10.5), sole(8)), (1.7, (-6.2, 1.8, -10.5), sole(8)), (2.0, (-6, 3.6, -7), sole(8, 6)), (2.3, *R["l_foot"])]},
        curl={"r": [(0, FIST)], "l": [(0, CLAW), (0.35, 0.2), (0.55, FIST), (1.55, FIST), (1.75, 0.3), (2.4, CLAW)]}, elbow={s: [(0, (k * 0.55, -0.35, 1)), (0.6, (k, 0.2, -0.5)), (1.0, (k, 0.2, -0.4)), (1.17, (k, -0.2, 0.6)), (2.4, (k * 0.55, -0.35, 1))] for s, k in SIDE.items()}, shake=[(1.17, 1.5, 1.4)])

    # the palm stands before the target and the circles open on it; the hand turns them like a dial to wind up the cold, and pushes the beam out
    def dial(angle): return hand("l", (0, -0.05, -1), (-np.sin(np.radians(angle)), np.cos(np.radians(angle)), -0.1))
    near, far = np.array([-10.5, 31.5, -20]), np.array([-7.5, 32.5, -25.5])
    back = ((17, 18.5, 6), holding((0.5, -0.6, 0.75), (0.1, 0.7, 0.6)))
    turns = [(0.55, -25), (0.8, -25), (1.0, -8), (1.15, 8), (1.3, 28), (1.45, 48), (1.6, 66), (1.75, 78), (1.95, 84)]
    out["beam"] = dict(length=4.2, root=[(0, R["root"]), (0.55, (0, -2, 0)), (1.8, (0, -2.8, 1.8)), (2.0, (0, -3.6, -2.4)), (2.15, (0, -3.4, -1.4)), (3.5, (0, -3.4, -1.2)), (4.2, R["root"])],
        spine=arc(R["spine"], R["spine"], end=4.2, body=[(0.55, (-7, -14, 0)), (1.8, (-2, -4, 0)), (2.0, (-12, -22, 0)), (2.15, (-7, -19, 0)), (3.5, (-8, -19, 0))], chest=[(0.55, (-6, -12, 0)), (1.8, (0, -4, 3)), (2.0, (-13, -20, -2)), (2.15, (-5, -17, -2)), (3.5, (-7, -17, -2))],
                  head=[(0.55, (12, 26, 0)), (1.8, (4, 8, 3)), (2.0, (22, 38, -4)), (3.5, (17, 34, -4))]),
        hands={"r": [(0, *RR), (0.6, (16, 18, 0), holding((0.45, -0.66, 0.3), (0.4, 0.4, -0.4))), (1.9, *back), (3.5, *back), (4.2, *RR)],
               "l": [(0, *RL), (0.3, (-13, 26, -15), dial(-25))] + [(t, near + np.array([0.6 * np.sin(np.radians(q)), 0.6 * np.cos(np.radians(q)), min(max(0, t - 0.8), 1) * 2.6]), dial(q)) for t, q in turns] + [(2.03, far, dial(4)), (2.15, far + [0, 0, 2.6], dial(0)), (3.5, far + [0, 0, 2.2], dial(0)), (3.8, (-10, 26, -17), hand("l", (0.3, -0.6, -0.4), (0, 0.2, -1))), (4.2, *RL)]},
        feet={"r": [(0, *R["r_foot"]), (1.7, *R["r_foot"]), (2.0, (6.6, 1.8, 5.4), sole(-34)), (3.6, (6.6, 1.8, 5.4), sole(-34)), (4.2, *R["r_foot"])], "l": [(0, *R["l_foot"]), (1.75, *R["l_foot"]), (1.87, (-5.6, 4, -6), sole(8, 8)), (2.0, (-5.8, 1.8, -8), sole(8)), (3.6, (-5.8, 1.8, -8), sole(8)), (3.85, (-5.6, 3.4, -5.4), sole(8, 6)), (4.15, *R["l_foot"])]},
        curl={"r": [(0, FIST)], "l": [(0, CLAW), (0.45, 0.06), (0.9, 0.12), (1.75, 0.3), (1.92, 0.34), (2.03, OPEN), (3.5, 0.02), (4.2, CLAW)]},
        elbow={"l": [(0, (-0.55, -0.35, 1)), (0.5, (-0.9, -0.7, 0.2)), (3.5, (-0.9, -0.7, 0.2)), (4.2, (-0.55, -0.35, 1))]},
        size={"sigil": [(0, 0), (0.45, 0), (0.65, 0.95), (0.72, 0.85), (1.9, 1), (2.05, 1.35), (2.2, 1.2), (3.45, 1.2), (3.65, 0), (4.2, 0)], "sigil_in": [(0, 0), (0.7, 0), (0.88, 1), (1.9, 0.75), (2.05, 1.5), (2.2, 1.3), (3.4, 1.3), (3.55, 0), (4.2, 0)],
              "sigil_far": [(0, 0), (0.95, 0), (1.15, 1), (1.9, 0.8), (2.05, 1.7), (2.2, 1.45), (3.35, 1.45), (3.5, 0), (4.2, 0)], "sigil_arm": [(0, 0), (0.8, 0), (1.0, 1), (3.4, 1), (3.6, 0), (4.2, 0)],
              "orb": [(0, 0), (1.0, 0), (1.9, 0.85), (2.0, 1.1), (2.06, 0), (4.2, 0)]}, shake=[(1.3, 1.95, 0.9), (2.0, 3.45, 1.1)])
    return out


LOOPS = {"guard", "idle", "walk"}


# --- pictures ----------------------------------------------------------------------------------------------------------------------------------
def ground():
    """Snow, only for the pictures."""
    n = 160
    v, u = np.mgrid[0:n, 0:n]
    c = np.array([150, 170, 194]) + (np.random.default_rng(1).random((n // 2, n // 2)).repeat(2, 0).repeat(2, 1)[..., None] - 0.5) * 16
    c = c * np.clip(0.8 - np.hypot(u - n / 2, v - n / 2)[..., None] / n * 1.1, 0.2, 1)
    return np.concatenate([c, np.full((n, n, 1), 255.0)], -1)


def frame(job):
    scene, t, yaw, size, zoom, look = job
    q = 200
    snow = [([np.array(p, float) for p in ((-q, 0, -q), (q, 0, -q), (-q, 0, q))], ground(), 0, "ground")]
    for part in scene.split("+"):  # model:animation, all from the same moment
        model, name = part.split(":") if ":" in part else ("frozen_boss", part)
        d = json.loads((HERE / f"{model}.bbmodel").read_text(encoding="utf-8"))
        snow += faces(d, M.read(d, name, t))
    return shoot(snow, yaw, 9, size, zoom, look, 1)


def film(pool, scene, yaws=(-30, 50), fps=20, size=(460, 560), zoom=3.5, look=(0, 56, -8)):
    model, name = scene.split("+")[0].split(":") if ":" in scene else ("frozen_boss", scene)
    d = json.loads((HERE / f"{model}.bbmodel").read_text(encoding="utf-8"))
    n = round(next(a for a in d["animations"] if a["name"] == name)["length"] * fps)
    shots, out = [pool.map(frame, [(scene, i / fps, y, size, zoom, look) for i in range(n)]) for y in yaws], []
    for row in zip(*shots):
        im = Image.new("RGB", (size[0] * len(row), size[1]))
        for i, p in enumerate(row): im.paste(p, (i * size[0], 0))
        out.append(im)
    return out


def gif(pool, scene, out, **view):
    f = film(pool, scene, **view)
    f[0].save(HERE / f"{out}.gif", save_all=True, append_images=f[1:], duration=50, loop=0)
    print(out, len(f), "frames")


VIEW = {"beam": (55, -35), "attack": (-20, 40), "slam": (-35, 70), "walk": (-35, 60)}


def main():
    rig = Rig("frozen_boss", 2)
    rig.animate(specs(rig), LOOPS)
    return rig


if __name__ == "__main__":
    import boss_ice, tempo
    boss_ice.shed(main()).save()
    tempo.add("frozen_boss.bbmodel")
    with ProcessPoolExecutor() as pool:
        for s in sys.argv[1:] or ("arrive", "guard", "icicle", "awaken", "idle", "walk", "attack", "slam", "beam"): gif(pool, s, f"boss_{s}", yaws=VIEW.get(s, (-30, 50)))
