"""Animations of the frost dragon. Poses say where the weight is and what the spine and the wings do; the rest follows from that:
its feet stay where they stand while the body moves over them, the neck and the wings arrive joint by joint, the fingers of the wings bend in the air
and the tail is a chain with weight of its own, which swings on and lies down on the ground.
Baked every 0.05 s as in motion.py. +x lifts what points forward, +z lifts the right wing, +y turns to its left. `*` is both sides, mirrored on the left.
Usage: python frost_dragon_motion.py   (after frost_dragon.py wrote the model)"""
import numpy as np

import boss_motion as BM
import frost_dragon as F
import motion as M
from boss_motion import rot, slerp, smooth, unit

STEP, TAU, NONE = M.STEP, 2 * np.pi, (0, 0, 0)
SPAN = tuple(f"neck_{i}" for i in range(1, F.NECK + 1))
WINGS = ("wing_*", "elbow_*", "wrist_*", "finger1_*", "finger2_*")
LATE = {n: 0.03 * i for i, n in enumerate(SPAN, 1)} | {"head": 0.23, "tongue": 0.12, "elbow": 0.05, "wrist": 0.1, "finger1": 0.13, "finger2": 0.15}  # seconds behind the body
PLACES = {"front": (10.5, 5, -12), "hind": (9.8, 5, 15)}  # where the ankles stand


def neck(*bends, head=0.0, yaw=0.0, roll=0.0):
    """Bends of the seven bones, and a turn which they share with the head."""
    return {n: (b, yaw / 8, 0) for n, b in zip(SPAN, bends)} | {"head": (head, yaw / 8, roll)}


def wing(a, b, c, fold=0.0): return dict(zip(WINGS, (a, b, c, (0, 14 * fold, 0), (0, 28 * fold, 0))))


STAND = {"at": (0, -2.6, 0), "roll": NONE, "body": NONE, "chest": (3, 0, 0), "jaw": NONE, "tongue": NONE, "front_*": (0, 0, 0, 0), "hind_*": (0, 0, 0, 0), "air_f": (0,), "air_h": (0,), "toes_*": NONE, "digits_*": NONE,
         **neck(34, 20, 6, -8, -16, -18, -14, head=-14), **wing((0, -26, 58), (0, 12, -8), (0, -14, -100), 1),
         **{f"tail_{i}": (x, y, 0) for i, (x, y) in enumerate(((20, 4), (14, 5), (4, 6), (-6, 7), (-10, 8), (-10, 8), (-8, 8), (-4, 8), (0, 8)), 1)}}
FLY = STAND | {"at": NONE, "chest": NONE, "air_f": (1,), "air_h": (1,), "toes_*": (-34, 0, 0), "digits_*": (-42, 0, 0), **neck(12, 5, 0, -5, -6, -5, -3, head=-8), **{w: NONE for w in WINGS}, **{f"tail_{i}": (x, 0, 0) for i, x in enumerate((-2, 1, 2, 1, 0, -1, -2, -2, -2), 1)}}
WIDE = wing((4, 0, 42), (0, -2, 6), (0, 6, 12))


def beating(n):
    """The wings after n beats: down with the front edge first, drawn in on the way up."""
    q = TAU * n
    q = q - 0.3 * np.cos(q) + 0.3
    def up(lag): return max(0, -np.sin(q - lag))
    return {"wing": (-13 * np.sin(q), -8 * np.cos(q) - 16 * up(0), 10 + 44 * np.cos(q)), "elbow": (0, 32 * up(0.2), 24 * np.cos(q - 0.7) - 6), "wrist": (0, -46 * up(0.35), 26 * np.cos(q - 1.2) - 4), "finger1": (0, 15 * up(0.5), 0), "finger2": (0, 30 * up(0.5), 0)}, -np.cos(q - 1) * 3.6, np.sin(q) * 3.5


class Scene:
    def __init__(self, length, poses, base=STAND, loop=False, flap=None, shake=(), size={}, sway=(3, 1), breaths=(1, 0.03), floor=True):
        """poses: [(t, {channel: value})], what one does not name is as in `base`. flap: t -> (beats so far, strength). sway: (degrees, waves) that run down the tail."""
        self.length, self.loop, self.flap, self.shake, self.size, self.sway, self.breaths, self.floor = length, loop, flap, shake, size, sway, breaths, floor
        def value(name, p):  # by its own name, or by the one for both sides
            both = name[:-1] + "*" if name.endswith(("_r", "_l")) else name
            if name in p: return p[name]
            v = p.get(both, base.get(both, NONE))
            return v if both == name or name[-1] == "r" else (-v[0], *v[1:]) if len(v) == 4 else (v[0], -v[1], -v[2])
        names = {n for ch in {*base, *(c for _, p in poses for c in p)} for n in ((ch.replace("*", "r"), ch.replace("*", "l")) if "*" in ch else (ch,))}
        self.keys = {n: [(t, value(n, p)) for t, p in poses] for n in names}

    def __call__(self, ch, t):
        part, _, side = ch.rpartition("_")
        late = LATE.get(ch, LATE.get(part, 0)) + (0.03 if side == "l" and part in ("wing", "elbow", "wrist", "finger1", "finger2") else 0)
        t = (t - late) % self.length if self.loop else max(0, t - late * np.clip((self.length - t) / 0.5, 0, 1))
        return smooth(self.keys[ch], t)


class Dragon(BM.Rig):
    def __init__(self):
        super().__init__(F.NAME, 1)
        self.parts = {"front": ("arm_", "fore_", "claw_", 1, (0, -13, 5), -70), "hind": ("thigh_", "shin_", "paw_", -1, (0.6, -7, 19), -110)}  # joints, which way the knee goes, and where the foot is in the air

    def pose(self, sc, t):
        f = {}
        def put(b, ang=NONE, pos=NONE, size=1.0): f[b] = [np.array(pos, float), np.array(ang, float), np.maximum(np.ones(3) * size, 0.001)]
        beat, heave, nod, k = {}, 0, 0, 0
        if sc.flap:
            n, k = sc.flap(t)
            beat, heave, nod = beating(n)
        put("root", sc("roll", t), sc("at", t) + [0, heave * k, 0])
        for ch in sc.keys:
            part = ch.rpartition("_")[0]
            if ch in ("at", "roll") or part in ("air", "front", "hind", "tail"): continue
            a = sc(ch, t)
            if part in beat: a = a + np.array(beat[part]) * k * ((1, 1, 1) if ch[-1] == "r" else (1, -1, -1))
            put(ch, a)
        f["body"][1][0] += nod * k
        f["neck_2"][1][0] -= nod * k + heave * k * 0.9  # the head stays level over the beating body
        f["head"][1][0] += heave * k * 0.9
        for a, b, by in sc.shake:
            if a < t < b:
                for n in ("chest", "neck_2", "neck_5", "head", "jaw", "wing_r", "wing_l", "elbow_r", "elbow_l", "tongue"): f[n][1] += np.sin(np.array([41, 57, 49]) * t + len(n) * 2.1 + ord(n[-1])) * by * (0.4 if n[-2] == "_" and n[-1] in "rl" else 1) * min(1, (t - a) * 5, (b - t) * 5)
        for n in ("core", "orb", "breath", "lids", "ribs", *(f"gleam_{i}" for i in range(1, F.NECK + 1))): put(n, size=0 if n not in ("core", "ribs") else 1)
        for n, keys in sc.size.items(): f.setdefault(n, [np.zeros(3), np.zeros(3), np.ones(3)])[2] = np.maximum(np.ones(3) * smooth(keys, t), 0.001)
        count, deep = sc.breaths
        f["ribs"][2] = f["ribs"][2] * (1 + np.array([1, 0.8, 0]) * deep * np.sin(TAU * count * t / sc.length))
        for name, (top, mid, end, fold, hang, limp) in self.parts.items():
            for s, S in ((1, "r"), (-1, "l")): self.step(f, sc, t, name, top + S, mid + S, end + S, s, S, fold, hang, limp)
        return f

    def step(self, f, sc, t, name, top, mid, end, s, S, fold, hang, limp):
        """Two bones that carry a foot to its place on the ground, or to where it hangs in the air."""
        up = self.world(self.up[top], f)
        R = up[:3, :3]
        o, L1, L2 = (up @ np.append(self.at[top], 1))[:3], np.linalg.norm(self.at[mid] - self.at[top]), np.linalg.norm(self.at[end] - self.at[mid])
        dx, lift, dz, pitch = sc(f"{name}_{S}", t)
        air = float(np.clip(sc("air_" + name[0], t)[0], 0, 1))
        x, y, z = PLACES[name]
        ground, hung = np.array([s * x + dx, y + lift, z + dz]), o + R @ np.array([s * hang[0], *hang[1:]])
        goal = ground * (1 - air) + hung * air
        v = goal - o
        D = float(np.clip(np.linalg.norm(v), abs(L1 - L2) + 0.5, L1 + L2 - 0.05))
        u = unit(v)
        pole = R @ np.array([s * 0.22, 0.12 if fold < 0 else 0, fold])
        e = unit(pole - u * (pole @ u))
        a = (L1 * L1 - L2 * L2 + D * D) / (2 * D)
        knee, hinge = o + a * u + np.sqrt(max(L1 * L1 - a * a, 0)) * e, np.cross(e, u) * fold

        def limb(d): return np.stack([hinge, -d, np.cross(hinge, -d)], 1)
        W1, W2 = limb(unit(knee - o)), limb(unit(o + D * u - knee))
        W3 = slerp(rot(pitch, -s * 7, 0), R @ rot(limp, 0, 0), air)
        for bone, P, W in ((top, R, W1), (mid, W1, W2), (end, W2, W3)): f[bone] = [np.zeros(3), M.euler(P.T @ W), np.ones(3)]

    # --- what follows by itself -----------------------------------------------------------------------------------------------------------
    def rounds(self, sc, n):
        """Frame numbers in the order they are lived through; a loop is run in for two rounds first."""
        return [i % (n - 1) for i in range((n - 1) * 3 + 1)] if sc.loop else list(range(n))

    def fingers(self, sc, frames):
        n = len(frames)
        for s, S in ((1, "r"), (-1, "l")):
            for j in range(3):
                spot = np.append(self.at[f"tip{j}_{S}"], 1)
                W = [self.world(f"finger{j}_{S}", f) for f in frames]
                p = np.array([(w @ spot)[:3] for w in W])
                v = (np.roll(p[:-1], -1, 0) - np.roll(p[:-1], 1, 0)) / (2 * STEP) if sc.loop else np.gradient(p, STEP, axis=0)
                push = [float(v[i % len(v)] @ W[i][:3, 1]) for i in range(n)]
                a = w = 0.0
                for i in self.rounds(sc, n):
                    for _ in range(5):
                        w += (24 ** 2 * (np.clip(-0.065 * push[i], -36, 36) - a) - 2 * 0.42 * 24 * w) * STEP / 5
                        a += w * STEP / 5
                    frames[i][f"finger{j}_{S}"] = [np.zeros(3), frames[i].get(f"finger{j}_{S}", [0, np.zeros(3)])[1] * [1, 1, 0] + [0, 0, s * a * 0.4], np.ones(3)]
                    frames[i][f"tip{j}_{S}"] = [np.zeros(3), np.array([0, 0, s * a]), np.ones(3)]

    def tail(self, sc, frames):
        n, N, L = len(frames), F.TAIL, F.JOINT
        base = [self.world("body", f) for f in frames]
        want = np.zeros((n, N + 1, 3))
        for i, W in enumerate(base):
            R = W[:3, :3]
            want[i, 0] = (W @ np.append(self.at["tail_1"], 1))[:3]
            for j in range(1, N + 1):
                q = TAU * sc.sway[1] * i * STEP / sc.length - j * 0.62
                R = R @ rot(*(sc(f"tail_{j}", i * STEP) + np.array([0.5 * np.sin(q + 1.1), np.sin(q), 0]) * sc.sway[0]))
                want[i, j] = want[i, j - 1] + R[:, 2] * L
        p, v, h = want[0].copy(), np.zeros((N + 1, 3)), STEP / 5
        stiff = np.linspace(14, 5.5, N + 1)[:, None]
        order = self.rounds(sc, n)
        for a, i in zip([order[0]] + order, order):
            for k in range(1, 6):
                goal = want[a] + (want[i] - want[a]) * k / 5
                v = v + (stiff ** 2 * (goal - p) - 2 * 0.3 * stiff * v) * h
                q = p + v * h
                q[0] = goal[0]
                back = unit((base[i])[:3, 2])
                for j in range(1, N + 1):
                    if sc.floor:
                        low = 5.2 - j * 0.42
                        if q[j, 1] < low: q[j] = [*(p[j] + (q[j] - p[j]) * 0.5)[[0]], low, *(p[j] + (q[j] - p[j]) * 0.5)[[2]]]
                    d = unit(q[j] - q[j - 1])
                    c = d @ back
                    if c < np.cos(np.radians(30)): d = unit(back * np.cos(np.radians(30)) + unit(d - back * c) * np.sin(np.radians(30)))
                    if sc.floor and j == N: d = unit([d[0], max(d[1], -q[j - 1, 1] / 28), d[2]])  # the blade as well
                    q[j], back = q[j - 1] + d * L, d
                v, p = (q - p) / h, q
            rest = 0 if sc.loop else np.clip(1 - (sc.length - i * STEP) / 0.4, 0, 1)
            show = p * (1 - rest) + want[i] * rest
            R = base[i][:3, :3]
            for j in range(1, N + 1):
                x, y = R[:, 2], unit(show[j] - show[j - 1])
                axis, c = np.cross(x, y), float(np.clip(x @ y, -1, 1))
                K = np.array([[0, -axis[2], axis[1]], [axis[2], 0, -axis[0]], [-axis[1], axis[0], 0]])
                Q = (np.eye(3) + K + K @ K / (1 + c)) @ R
                frames[i][f"tail_{j}"] = [np.zeros(3), M.euler(R.T @ Q), frames[i].get(f"tail_{j}", [0, 0, np.ones(3)])[2]]
                R = Q

    def above(self, frames, points, bend, most):
        """Bends by just as much as it takes to keep these points out of the ground, and starts a little before it has to."""
        need = []
        for f in frames:
            def low(k):
                g = f | bend(f, k)
                return min((self.world(b, g) @ np.append(p, 1))[1] for b, p in points)
            a, b = 0.0, 0.0
            if low(0) < 0.4:
                b = max(np.linspace(0, most, 12), key=lambda k: min(low(k), 0.4 - k * 1e-3))  # as far as helps
                for _ in range(9): a, b = ((a + b) / 2, b) if low((a + b) / 2) < 0.4 else (a, (a + b) / 2)
            need.append(b)
        if not max(need): return
        need = np.pad(need, 6, "edge")
        need = np.max([np.roll(need, i) for i in range(-3, 4)], 0)
        need = np.mean([np.roll(need, i) for i in range(-3, 4)], 0)[6:-6]
        for f, k in zip(frames, need): f.update(bend(f, k))

    def ground(self, frames):
        o, K = self.at["head"], 1.3
        chin = [(b, o + np.array(p) * K) for b, p in (("head", (0, -1.6, -16)), ("head", (0, 1.4, -16)), ("head", (0, -1.8, 0)), ("jaw", (0, -4, -14.8)), ("jaw", (0, -4, -2)))]
        def turned(f, b, x, z=0.0): return {b: [f[b][0], f[b][1] + [x, 0, z], f[b][2]]}
        self.above(frames, chin, lambda f, k: turned(f, "neck_1", k * 0.4) | turned(f, "neck_3", k * 0.3) | turned(f, "neck_6", k * 0.3) | turned(f, "head", k * 0.4), 90)
        for s, S in ((1, "r"), (-1, "l")):
            ends = [(f"tip{i}_{S}", self.at[f"tip{i}_{S}"] + [s * (L / 2 + 3), 0, 0]) for i, L in enumerate(F.FINGER)]
            self.above(frames, ends, lambda f, k: turned(f, "wing_" + S, 0, s * k * 0.45) | turned(f, "elbow_" + S, 0, s * k * 0.25) | turned(f, "wrist_" + S, 0, s * k * 0.3), 90)

    def play(self, name, sc):
        frames = [self.pose(sc, i * STEP) for i in range(round(sc.length / STEP) + 1)]
        self.tail(sc, frames), self.fingers(sc, frames)
        if sc.floor: self.ground(frames)
        if sc.loop: frames[-1] = {b: [q.copy() for q in v] for b, v in frames[0].items()}
        for n, keys in sc.size.items():  # what follows by itself also shrinks away
            if n.startswith(("tail", "finger", "tip")):
                for i, f in enumerate(frames): f[n][2] = np.maximum(np.ones(3) * smooth(keys, i * STEP), 0.001)
        self.write(name, frames, sc.loop)


def blink(*times): return [(0, (0,))] + [k for t in times for k in ((t, (0,)), (t + 0.05, (1,)), (t + 0.15, (1,)), (t + 0.2, (0,)))]


def scenes():
    out = {}
    # --- in the air
    out["fly"] = Scene(2.8, [(0, {}), (2.8, {})], FLY, True, lambda t: (t / 2.8, 1), sway=(4, 1), size={"lids": blink(1.3)}, floor=False)
    spread = wing((2, 2, 9), (0, -2, -9), (0, 2, 13))
    out["glide"] = Scene(5, [(0, spread), (1.2, spread | {"roll": (0, 5, 9), "wing_r": (-2, 2, 14), "wing_l": (4, -2, -4), **neck(4, 0, -4, -8, -8, -6, -4, head=-12, yaw=34, roll=8)}), (2.4, spread | {"roll": (2, 0, 0), "at": (0, 2, 0)}),
        (3.7, spread | {"roll": (0, -5, -9), "wing_r": (4, 2, 4), "wing_l": (-2, -2, -14), **neck(4, 0, -4, -8, -8, -6, -4, head=-12, yaw=-34, roll=-8)}), (5, spread)], FLY, True, sway=(5, 1), size={"lids": blink(0.4, 2.9)}, floor=False)
    swept = wing((-8, -46, 12), (0, 40, -4), (0, -66, 6), 1.3)
    stoop = swept | {"jaw": (-26, 0, 0), "tongue": (6, 0, 0), **neck(-2, -2, 0, 1, 2, 2, 2, head=4)}
    out["dive"] = Scene(1.2, [(0, stoop), (0.3, stoop | {"roll": (0, 0, 5), "wrist_*": (0, -62, 11)}), (0.6, stoop | {"at": (0, 1, 0)}), (0.9, stoop | {"roll": (0, 0, -5), "wrist_*": (0, -69, 2)}), (1.2, stoop)], FLY, True, sway=(5, 1), shake=((0, 1.2, 0.7),), floor=False)

    # comes down on beating wings, hits the ground with its hind legs, falls onto the front ones and shakes it off
    low = neck(14, 14, 4, -8, -12, -12, -8, head=-8)
    out["land"] = Scene(3.8, [(0, FLY | {"at": (0, 40, 18)}), (0.8, FLY | {"at": (0, 24, 11), "body": (34, 0, 0), "chest": (4, 0, 0), "toes_*": (10, 0, 0), "digits_*": (14, 0, 0), "air_h": (0.75,), **neck(24, 0, -14, -22, -22, -14, -8, head=-10)}),
        (1.5, FLY | {"at": (0, 7, 5), "body": (30, 0, 0), "chest": (6, 0, 0), "toes_*": (18, 0, 0), "digits_*": (18, 0, 0), "air_h": (0.15,), **neck(26, 0, -14, -22, -22, -14, -8, head=-12)}), (1.72, {"at": (0, -1, 4), "body": (26, 0, 0), "air_f": (1,), **{w: NONE for w in WINGS}, **neck(26, 4, -10, -20, -22, -16, -10, head=-8)}),
        (1.9, {"at": (0, -8, 3), "body": (18, 0, 0), "air_f": (0.8,), "jaw": (-14, 0, 0), **{w: NONE for w in WINGS}, **neck(18, 0, -10, -18, -18, -12, -8, head=-6)}), (2.15, {"at": (0, -8.6, -2), "body": (-5, 0, 0), "chest": (-6, 0, 0), "jaw": (-24, 0, 0), "digits_*": (8, 0, 0), **low, **wing((-6, 6, 6), (0, 4, 4), (0, 6, 4))}),
        (2.5, {"at": (0, -1.4, 0.6), "chest": (6, 0, 0), **neck(42, 22, 4, -12, -20, -20, -14, head=-10), **wing((0, -6, 34), (0, 2, 6), (0, 0, 2))}), (2.85, {"at": (0, -3.4, 0), "jaw": (-8, 0, 0), **neck(36, 20, 6, -8, -16, -18, -14, head=-16, yaw=-16, roll=-10), **wing((0, -18, 62), (0, 6, 4), (0, -10, -50), 0.6)}), (3.8, {})],
        flap=lambda t: (float(smooth([(0, (0,)), (0.8, (1,)), (1.45, (2,)), (2.05, (2.55,))], t)[0]), float(1 - F.E.ease(1.62, 2.1, t))), size={"lids": blink(2.12, 2.9)})
    # gathers itself, jumps and beats itself up
    crouch = {"at": (0, -9.4, 3), "body": (3, 0, 0), "chest": (-2, 0, 0), **neck(18, 14, 2, -8, -12, -10, -8, head=-8), **wing((4, -14, 60), (0, 0, 12), (0, 0, 8))}
    out["takeoff"] = Scene(2.6, [(0, {}), (0.5, crouch), (0.72, crouch | {"at": (0, -11, 3.4)}), (0.94, {"at": (0, 0.5, 0), "body": (24, 0, 0), "air_f": (1,), "hind_*": (0, 2.6, 0.6, -36), "toes_*": (34, 0, 0), "digits_*": (-30, 0, 0), "jaw": (-20, 0, 0), **neck(16, 6, 0, -8, -10, -10, -6, head=-6), **wing((2, -7, 26), (0, 0, 6), (0, 0, 4))}),
        (1.25, FLY | {"at": (0, 11, -3), "body": (26, 0, 0), "air_h": (0.85,), **neck(4, 0, -4, -8, -8, -6, -4, head=-8)}), (1.8, FLY | {"at": (0, 25, -7), "body": (15, 0, 0)}), (2.6, FLY | {"at": (0, 40, -10)})], base=STAND, flap=lambda t: (float(smooth([(0, (0,)), (0.72, (0,)), (1.35, (1,)), (2.6, (2,))], t)[0]), float(0.7 * F.E.ease(0.72, 1.15, t) + 0.3 * F.E.ease(1.2, 1.9, t))))

    # --- on the ground
    out["idle"] = Scene(7, [(0, {}), (0.9, {"at": (-1.3, -2.1, 0), "roll": (0, 0, -1), **neck(35, 21, 6, -8, -17, -18, -14, head=-12, yaw=30, roll=4)}), (1.9, {"at": (-1.5, -2.7, 0), **neck(33, 20, 6, -8, -16, -18, -14, head=-16, yaw=36, roll=7)}),
        (2.25, {"at": (-1.2, -2.6, 0), **neck(37, 21, 5, -10, -18, -19, -14, head=-13, yaw=-26, roll=-6)}), (3.2, {"at": (-1.9, -3, 0.6), "roll": (0, 0, -1.6), **neck(32, 20, 6, -8, -16, -18, -14, head=-19, yaw=-30, roll=-9)}),
        (3.5, {"at": (-2.2, -3.1, 0.6), "roll": (0, 0, -2), "front_r": (0.4, 5.6, -3.4, -34), "digits_r": (-30, 0, 0), **neck(28, 18, 6, -8, -14, -18, -14, head=-22, yaw=-24)}), (3.75, {"at": (-1.8, -3.3, -0.2), "front_r": (0.6, 0, -5.4, 0), "digits_r": (14, 0, 0), **neck(26, 18, 6, -8, -14, -18, -14, head=-24, yaw=-18)}), (4.15, {"at": (-1, -3.2, 0.3), "front_r": (0, 0.3, 0, -4), "digits_r": (-16, 0, 0), **neck(30, 19, 6, -8, -15, -18, -14, head=-20, yaw=-10)}),
        (4.7, {"at": (1, -1.7, 0.8), "chest": (7, 0, 0), "jaw": (-5, 0, 0), **neck(42, 24, 5, -12, -22, -22, -14, head=-10, yaw=8), **wing((0, -20, 72), (0, 6, 2), (0, -10, -84), 0.7)}), (5.15, {"at": (1.2, -3.6, -0.4), "chest": (0, 0, 0), "jaw": (-19, 0, 0), "tongue": (5, 0, 0), **neck(26, 17, 6, -6, -14, -18, -16, head=-26, yaw=5), **wing((0, -30, 52), (0, 14, -10), (0, -16, -108), 1.1)}),
        (5.6, {"at": (0.6, -2.7, 0), "jaw": (-3, 0, 0), **neck(35, 20, 6, -8, -16, -18, -14, head=-12, roll=5)}), (7, {})], loop=True, sway=(5, 1), breaths=(2, 0.045), size={"lids": blink(0.7, 2.15, 4.5)})
    coil = {"at": (0, -5, 4), "body": (-3, 0, 0), "chest": (-4, 0, 0), **neck(20, 34, 26, -2, -34, -42, -26, head=-10), **wing((4, -36, 38), (0, 26, -6), (0, -30, -96), 1.2)}
    rear = {"at": (0, 1, 3), "body": (24, 0, 0), "chest": (9, 0, 0), "air_f": (1,), "digits_*": (20, 0, 0)}
    shout = rear | {"jaw": (-50, 0, 0), "tongue": (14, 0, 0), **neck(30, 8, -8, -16, -18, -16, -12, head=-6), **WIDE}
    def crash(at=(0, -8.4, -2)): return {"at": at, "body": (-5, 0, 0), "chest": (-6, 0, 0), "digits_*": (9, 0, 0), **low}
    up = {"at": (0, -1.2, 0.6), "chest": (6, 0, 0), **neck(42, 22, 4, -12, -20, -20, -14, head=-10)}
    out["roar"] = Scene(4.4, [(0, {}), (0.55, coil), (0.9, coil | {"at": (0, -6.4, 5)}), (1.2, shout | wing((-4, 10, 54), (0, -6, 12), (0, 12, 22), -0.4)), (1.4, shout | {"at": (0, 0.2, 2.4)}), (2.1, shout | {"body": (21, 0, 0), "at": (0, 0.6, 2), **neck(24, 4, -8, -14, -16, -14, -12, head=-4, yaw=38, roll=8)}), (2.8, shout | {"body": (19, 0, 0), "at": (0, 0.4, 1.4), **neck(24, 4, -8, -14, -16, -14, -12, head=-4, yaw=-36, roll=-8)}),
        (3.1, crash() | {"jaw": (-26, 0, 0), **wing((-6, 12, 10), (0, 6, -4), (0, 8, -6))}), (3.42, up | wing((0, -16, 60), (0, 4, 6), (0, -6, -40), 0.4)), (3.75, {"at": (0, -3.4, 0), "jaw": (-6, 0, 0), **neck(33, 20, 6, -8, -16, -18, -14, head=-18, roll=6)}), (4.4, {})],
        shake=((1.15, 2.95, 2.2),), sway=(5, 1), breaths=(1, 0.05), size={"core": [(0, (1,)), (0.9, (0.7,)), (1.2, (1.5,)), (2.8, (1.3,)), (4.4, (1,))], "lids": [(0, (0,)), (0.5, (0,)), (0.6, (1,)), (1.05, (1,)), (1.12, (0,)), (3.05, (0,)), (3.1, (1,)), (3.2, (1,)), (3.25, (0,))]})
    # breath: the light climbs its neck, then it throws itself down and sweeps the ground from its left to its right
    drawn = {"at": (0, -2.2, 5), "body": (3, 0, 0), "chest": (6, 0, 0), "jaw": (-8, 0, 0), **neck(52, 36, 8, -30, -44, -40, -22, head=-12), **wing((0, -18, 70), (0, 8, 4), (0, -10, -70), 0.6)}
    def sweep(yaw, down=0.0, lean=0.0): return {"at": (lean, -7.4 - down, -5), "roll": (0, 0, -lean), "body": (-5, yaw * 0.05, 0), "chest": (-6, yaw * 0.1, 0), "jaw": (-46, 0, 0), "tongue": (10, 0, 0), "digits_*": (7, 0, 0), **neck(44, 24, 2, -16, -24, -20, -14, head=8 - down * 2, yaw=yaw, roll=yaw * 0.16), **wing((-4, -30, 46), (0, 14, 0), (0, -14, -62), 0.6)}
    off = (0, 0, 0)
    out["breath"] = Scene(5.6, [(0, {}), (0.6, drawn), (1.35, drawn | {"at": (0, -1.4, 6), "jaw": (-20, 0, 0), **neck(54, 40, 10, -32, -48, -44, -24, head=-10)}), (1.6, sweep(58, 1, -1.4)), (1.8, sweep(68, 0, -1.8)), (2.9, sweep(4, 2.4, 0)), (4.0, sweep(-66, 0, 1.8)), (4.2, sweep(-62, -1, 1.6) | {"jaw": (-6, 0, 0)}),
        (4.55, up | {"jaw": (-14, 0, 0), **neck(40, 22, 4, -12, -20, -20, -14, head=-8, yaw=-22, roll=-10)}), (4.85, {"at": (0, -3.4, 0), "jaw": (-3, 0, 0), **neck(33, 20, 6, -8, -16, -18, -14, head=-18, yaw=-6, roll=8)}), (5.6, {})], shake=((1.5, 4.05, 0.8),), sway=(5, 1), breaths=(1, 0.05),
        size={"orb": [(0, (0,)), (1.1, (0,)), (1.4, (0.55,)), (1.62, (1.35,)), (4, (1.1,)), (4.12, (0,))], "breath": [(0, off), (1.6, off), (1.8, (1.6, 1.6, 1.5)), (4, (1.6, 1.6, 1.5)), (4.12, (0.7, 0.7, 1.5)), (4.2, off)], "core": [(0, (1,)), (0.9, (1.6,)), (4, (1.1,)), (5.6, (1,))], "lids": blink(1.0, 4.6),
              **{f"gleam_{i}": [(0, (0,)), (0.35 + i * 0.11, (0,)), (0.55 + i * 0.11, (1.08,)), (0.8 + i * 0.11, (1,)), (3.6 + i * 0.06, (1,)), (3.85 + i * 0.06, (0,))] for i in range(1, F.NECK + 1)}})
    # gust: throws both wings forward from its hind legs, then once more with its whole weight
    back, fore = wing((20, -46, 66), (0, -6, 12), (0, -4, 14)), wing((62, 40, -4), (0, 22, -8), (0, 24, -6))
    calm = neck(28, 6, -10, -20, -22, -18, -12, head=-8)
    out["gust"] = Scene(4, [(0, {}), (0.5, crouch | wing((0, -30, 34), (0, 20, -4), (0, -30, -70), 1)), (0.95, rear | calm | back), (1.1, rear | calm | back | {"body": (27, 0, 0), "at": (0, 1.2, 4)}), (1.36, rear | calm | fore | {"body": (17, 0, 0), "at": (0, 0.4, -0.6), "jaw": (-34, 0, 0)}), (1.52, rear | calm | {"body": (16, 0, 0), "at": (0, 0, -0.6), "jaw": (-30, 0, 0)} | wing((70, 52, -10), (0, 30, -12), (0, 34, -10))),
        (1.9, rear | calm | {"body": (23, 0, 0)} | wing((26, -4, 36), (0, 44, 2), (0, -70, -8), 1.2)), (2.25, rear | calm | back | {"body": (29, 0, 0), "at": (0, 1.2, 4.4)}), (2.4, rear | calm | back | {"body": (30, 0, 0), "at": (0, 1.2, 4.8)}), (2.66, crash((0, -7, -5)) | fore | {"wing_*": (54, 40, 16)} | {"jaw": (-48, 0, 0)}), (2.84, crash((0, -7.6, -4.6)) | {"jaw": (-40, 0, 0)} | wing((52, 46, 17), (0, 26, -7), (0, 28, -5))),
        (3.25, up | wing((4, -14, 52), (0, 20, 4), (0, -26, -40), 0.8)), (3.55, {"at": (0, -3.3, 0), "jaw": (-6, 0, 0), **neck(33, 20, 6, -8, -16, -18, -14, head=-18, roll=-5)}), (4, {})], sway=(4, 1), size={"lids": blink(0.6, 2.64)})
    # absolute zero: kneels, closes its wings around the light in its chest, which beats faster and faster until it throws them open
    shut = {"at": (0, -10.4, 2), "body": (-3, 0, 0), "chest": (-2, 0, 0), **neck(40, -4, -30, -42, -40, -28, -12, head=-16), **wing((0, 46, 52), (0, 50, -14), (0, 46, -16), 1.3)}
    burst = shout | {"jaw": (-54, 0, 0)}
    pulse = [(0, (1,)), (1.2, (1,))]
    t, gap = 1.6, 0.62
    while t < 5.3:
        grown = 1 + (t - 1.2) / 4.1 * 1.0
        pulse += [(t, (grown * 0.92,)), (t + gap * 0.25, (grown * 1.22,))]
        t, gap = t + gap, max(0.16, gap * 0.87)
    out["zero"] = Scene(8.4, [(0, {}), (0.8, shut | {"at": (0, -8, 2), **neck(36, 8, -16, -30, -32, -26, -14, head=-16)}), (1.3, shut), (3.2, shut | {"at": (0, -11, 2.4), **neck(42, -4, -31, -43, -41, -29, -12, head=-18)}), (5.3, shut | {"at": (0, -12, 3), **neck(44, -4, -32, -44, -42, -30, -12, head=-20)}), (5.5, shut | {"at": (0, -13, 3.4), **wing((0, 50, 54), (0, 54, -14), (0, 50, -16), 1.4)}),
        (5.75, burst | wing((-6, 12, 52), (0, -6, 12), (0, 14, 22), -0.4)), (5.95, burst | {"at": (0, 0.2, 2.2)}), (6.8, burst | {"at": (0, 0.4, 1.8), "body": (21, 0, 0), **neck(26, 6, -8, -15, -17, -15, -12, head=-2, roll=8)}), (7.1, crash() | {"jaw": (-20, 0, 0), **wing((-6, 12, 10), (0, 6, -4), (0, 8, -6))}), (7.45, up | {"jaw": (-14, 0, 0)} | wing((0, -16, 60), (0, 4, 6), (0, -6, -40), 0.4)), (7.85, {"at": (0, -3.8, 0), "jaw": (-9, 0, 0), **neck(30, 19, 6, -8, -16, -18, -14, head=-22)}), (8.4, {})],
        shake=((3.4, 5.6, 1.1), (5.7, 6.9, 2.6)), sway=(4, 2), breaths=(4, 0.05), size={"core": pulse + [(5.55, (1.2,)), (5.75, (2.4,)), (6.1, (1.7,)), (6.9, (1.2,)), (8.4, (1,))], "lids": [(0, (0,)), (1.1, (0,)), (1.4, (1,)), (5.55, (1,)), (5.62, (0,))], **{f"gleam_{i}": [(0, (0,)), (4 + i * 0.12, (0,)), (4.6 + i * 0.12, (1,)), (6.6, (1,)), (7.2, (0,))] for i in range(1, F.NECK + 1)}})
    # death: struck, one more cry, the left leg gives in and then the rest; the neck comes down last. Once more it lifts its head to the sky, and then its
    # heart stands still. What is left of it blows away in frost_dragon_dust.py, which starts from the last picture of this
    lying = neck(-6, -8, 0, 8, 10, 6, 4, head=4, yaw=26)
    flat = wing((0, -8, -12), (0, 6, -8), (0, 0, 2), 0.3)
    out["death"] = Scene(8.2, [(0, {}), (0.25, {"at": (1.4, -2, 5), "roll": (0, 0, -5), "chest": (10, 0, 0), "jaw": (-44, 0, 0), **neck(50, 26, 4, -14, -22, -20, -12, head=10, yaw=-24, roll=-16), **wing((0, -14, 74), (0, 0, 10), (0, 0, -30), 0.4)}), (0.7, {"at": (-2.4, -5, 2.4), "roll": (0, 0, 4), "jaw": (-14, 0, 0), "front_l": (-3, 0, 1.6, 0), **neck(20, 14, 2, -8, -14, -16, -14, head=-24, yaw=18, roll=10), **wing((0, -24, 44), (0, 14, -8), (0, -14, -84), 1)}),
        (1.35, {"at": (-1, -1.6, 2), "body": (6, 0, 0), "chest": (9, 0, 0), "front_l": (-3, 0, 1.6, 0), "jaw": (-52, 0, 0), "tongue": (12, 0, 0), **neck(38, 14, -4, -14, -18, -16, -12, head=0, yaw=-10), **WIDE}), (1.9, {"at": (-0.6, -2.4, 1.6), "body": (4, 0, 0), "chest": (7, 0, 0), "front_l": (-3, 0, 1.6, 0), "jaw": (-40, 0, 0), **neck(32, 12, -4, -12, -16, -16, -12, head=-8, yaw=12), **wing((0, -6, 30), (0, 2, 2), (0, 0, -8))}),
        (2.35, {"at": (-3, -8.4, -1), "roll": (0, 0, 9), "body": (-7, 0, 0), "front_l": (-5, 0, 3, 0), "jaw": (-22, 0, 0), **neck(14, 8, -2, -8, -10, -10, -8, head=-16, yaw=26, roll=12), "wing_l": (0, 0, 16), "elbow_l": (0, -10, 14), "wrist_l": (0, 0, 8), "wing_r": (0, -4, 46), "elbow_r": (0, 0, 8), "wrist_r": (0, 0, 4)}), (2.75, {"at": (-2.6, -7.4, -1), "roll": (0, 0, 7), "body": (-5, 0, 0), "front_l": (-5, 0, 3, 0), "jaw": (-12, 0, 0), **neck(20, 10, -2, -8, -12, -10, -8, head=-14, yaw=20), **wing((0, -4, 18), (0, 2, 4), (0, 0, -4))}),
        (3.1, {"at": (-1.6, -15.4, -3), "roll": (0, 0, 3), "body": (-3, 0, 0), "chest": (-2, 0, 0), "front_*": (4, 0, -3, 0), "hind_*": (4, 0, 0, 0), "jaw": (-20, 0, 0), **neck(16, 6, -4, -8, -8, -6, -4, head=-8, yaw=20), **wing((0, -6, -4), (0, 4, 6), (0, 0, 10))}), (3.3, {"at": (-1.6, -13.8, -3), "roll": (0, 0, 2.4), "body": (-2, 0, 0), "chest": (0, 0, 0), "front_*": (4, 0, -3, 0), "hind_*": (4, 0, 0, 0), "jaw": (-10, 0, 0), **neck(6, 0, -2, 0, 0, 0, 0, head=-2, yaw=24), **flat}),
        (3.55, {"at": (-1.6, -15.6, -3), "roll": (0, 0, 2), "body": (-3, 0, 0), "chest": (-1, 0, 0), "front_*": (4, 0, -3, 0), "hind_*": (4, 0, 0, 0), "jaw": (-14, 0, 0), **lying, **flat}), (4.1, {"at": (-1.6, -15.2, -3), "roll": (0, 0, 2), "body": (-3, 0, 0), "chest": (1, 0, 0), "front_*": (4, 0, -3, 0), "hind_*": (4, 0, 0, 0), "jaw": (-10, 0, 0), **lying, **flat}), (4.6, {"at": (-1.6, -15.8, -3), "roll": (0, 0, 2), "body": (-3, 0, 0), "front_*": (4, 0, -3, 0), "hind_*": (4, 0, 0, 0), "chest": (-2, 0, 0), "jaw": (-4, 0, 0), **lying, **flat}),
        (5.7, {"at": (-1.6, -14.8, -3), "roll": (0, 0, 2), "body": (-3, 0, 0), "front_*": (4, 0, -3, 0), "hind_*": (4, 0, 0, 0), "chest": (4, 0, 0), "jaw": (-18, 0, 0), **neck(16, 12, 6, 0, -4, -4, 0, head=16, yaw=16, roll=-4), **flat}), (6.2, {"at": (-1.6, -14.6, -3), "roll": (0, 0, 2), "body": (-3, 0, 0), "front_*": (4, 0, -3, 0), "hind_*": (4, 0, 0, 0), "chest": (4.6, 0, 0), "jaw": (-24, 0, 0), **neck(18, 13, 6, 0, -4, -4, 1, head=19, yaw=14, roll=-5), **flat}),
        (6.75, {"at": (-1.6, -16, -3), "roll": (0, 0, 2), "body": (-3, 0, 0), "front_*": (4, 0, -3, 0), "hind_*": (4, 0, 0, 0), "chest": (-3, 0, 0), "jaw": (-8, 0, 0), **lying, **flat}), (6.95, {"at": (-1.6, -15.9, -3), "roll": (0, 0, 2), "body": (-3, 0, 0), "front_*": (4, 0, -3, 0), "hind_*": (4, 0, 0, 0), "chest": (-2.6, 0, 0), "jaw": (-11, 0, 0), **lying, "head": (7, 3, 2), **flat}), (7.2, {"at": (-1.6, -16, -3), "roll": (0, 0, 2), "body": (-3, 0, 0), "front_*": (4, 0, -3, 0), "hind_*": (4, 0, 0, 0), "chest": (-3, 0, 0), "jaw": (-6, 0, 0), **lying, **flat})],
        shake=((1.2, 1.9, 2.4), (0.1, 0.5, 2), (5.6, 6.3, 0.7)), sway=(1.5, 1), breaths=(3, 0.0), size={"core": [(0, (1,)), (1.4, (1.5,)), (3.2, (0.7,)), (4.1, (0.6,)), (4.25, (1.1,)), (4.6, (0.55,)), (5.3, (0.5,)), (5.45, (0.95,)), (5.9, (0.45,)), (6.9, (0.4,)), (7.05, (0.7,)), (7.6, (0.3,))], "lids": blink(0.2) + [(6.6, (0,)), (7.3, (1,))]})
    return out


def main():
    d = Dragon()
    for name, sc in scenes().items(): d.play(name, sc)
    d.save()


if __name__ == "__main__":
    main()
