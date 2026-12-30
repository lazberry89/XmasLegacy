"""frost_dragon_dust: the dead dragon in the last picture of its `death`, broken into pieces that the wind takes, from the ends of tail and wings to the
heart. The heart stays alone, rises, draws together and bursts. Taking away joint by joint instead would let whole legs vanish at once.
Usage: python frost_dragon_dust.py   (after frost_dragon_motion.py)"""
import json, uuid

import numpy as np

import motion as M
import shot

HERE, NAME, SOURCE = M.HERE, "frost_dragon_dust", "frost_dragon"
PIECE, COUNT = 8, 170  # largest side of a cube, and how many pieces fly
WAVE, ALIVE, HEART, LENGTH = (0.6, 7.0), (2.4, 3.4), 10.0, 11.0  # seconds: first and last piece to leave, how long one flies, when the heart bursts
UNUSED = ("orb", "breath", "gleam", "hit")


def uid(n): return str(uuid.uuid5(uuid.NAMESPACE_OID, NAME + n))


def split(e, m):
    """The parts of one cube with their place in the world: from, to, faces, middle, matrix."""
    a, b = np.array(e["from"], float), np.array(e["to"], float)
    R = m[:3, :3] / np.linalg.norm(m[:3, :3], axis=0)
    size, n = np.linalg.norm(m[:3, :3], axis=0) * (b - a), np.maximum(1, np.ceil(np.abs(b - a) / PIECE - 0.2)).astype(int)
    for i in np.ndindex(*n):
        lo, hi = np.array(i) / n, (np.array(i) + 1) / n
        mid = (m @ np.append(a + (b - a) * (lo + hi) / 2, 1))[:3]
        faces = {}
        for side, f in e["faces"].items():
            u1, v1, u2, v2 = f["uv"]
            tl, tr, bl = (np.array(c) for c in shot.CORNERS[side])
            ku, kv = int(np.abs(tr - tl).argmax()), int(np.abs(bl - tl).argmax())
            def span(k, one, p, q): return (p + (q - p) * lo[k], p + (q - p) * hi[k]) if one > 0 else (p + (q - p) * (1 - hi[k]), p + (q - p) * (1 - lo[k]))
            (x1, x2), (y1, y2) = span(ku, (tr - tl)[ku], u1, u2), span(kv, (bl - tl)[kv], v1, v2)
            faces[side] = {"uv": [round(x, 3) for x in (x1, y1, x2, y2)], "texture": 0}
        yield mid, size / n, M.euler(R), faces, e


def groups(points, count):
    """k-means: pieces of about the same size all over the body."""
    rng = np.random.default_rng(4)
    mids = points[rng.choice(len(points), count, replace=False)]
    for _ in range(25):
        near = np.linalg.norm(points[:, None] - mids[None], axis=-1).argmin(1)
        mids = np.array([points[near == k].mean(0) if (near == k).any() else points[rng.integers(len(points))] for k in range(count)])
    return near


def main():
    d = json.loads((HERE / f"{SOURCE}.bbmodel").read_text(encoding="utf-8"))
    pose = M.read(d, "death", 99)
    els, names = {e["uuid"]: e for e in d["elements"]}, {g["uuid"]: g for g in d["groups"]}
    parts, heart = [], []

    def walk(node, m, bone):
        if isinstance(node, str):
            e = els[node]
            (heart if bone == "core" else parts).extend(split(e, m @ shot.turn(e.get("rotation") or (0, 0, 0), e["origin"])))
            return
        g = names[node["uuid"]]
        if g["name"].startswith(UNUSED): return
        for c in node["children"]: walk(c, m @ shot.local(g, pose.get(g["name"])), g["name"])
    for n in d["outliner"]: walk(n, np.eye(4), None)
    near = groups(np.array([p[0] for p in parts]), COUNT)
    middle = np.mean([p[0] for p in heart], 0)
    small = pose["core"][2][0]  # how far the heart has shrunk

    out = {"elements": [], "groups": [], "outliner": []}
    def bone(name, at, cubes):
        ids = []
        for i, (mid, size, rot, faces, e) in enumerate(cubes):
            ids.append(uid(f"{name}_{i}"))
            out["elements"].append({k: e[k] for k in ("box_uv", "render_order", "rescale", "locked", "allow_mirror_modeling", "autouv", "color", "type", "light_emission") if k in e} | {
                "name": f"{name}_{i}", "from": (mid - size / 2).round(3).tolist(), "to": (mid + size / 2).round(3).tolist(), "origin": mid.round(3).tolist(), "rotation": rot.round(3).tolist(), "faces": faces, "uuid": ids[-1]})
        g = {"name": name, "origin": np.round(at, 3).tolist(), "color": 0, "uuid": uid(name), "export": True, "mirror_uv": False, "isOpen": True, "locked": False, "visibility": True, "autouv": 0, "rotation": [0, 0, 0]}
        out["groups"].append(g)
        out["outliner"].append({"uuid": g["uuid"], "children": ids})
    clusters = [[p for p, k in zip(parts, near) if k == c] for c in range(COUNT)]
    clusters = [(np.mean([p[0] for p in c], 0), c) for c in clusters if c]
    for i, (at, c) in enumerate(clusters): bone(f"piece_{i}", at, c)
    bone("heart", middle, [(middle + (p[0] - middle) / small, p[1] / small, *p[2:]) for p in heart])
    bright = max(heart, key=lambda p: p[1].prod())
    bone("ray", middle, [(middle, np.array([w, 10.0, w]), np.array([0, a, 0.0]), bright[3], bright[4]) for w, a in ((3, 0), (3, 45))])

    anim = {k: v for k, v in d["animations"][0].items() if k != "animators"} | {"uuid": uid("scatter"), "name": "scatter", "loop": "once", "length": LENGTH, "animators": {}}
    def keys(name, tracks):
        ks = []
        for ch, k in tracks.items():
            ks += [{"channel": ch, "data_points": [dict(zip("xyz", (float(round(x, 3)) for x in np.ones(3) * v)))], "uuid": uid(f"{name}{ch}{t}"), "time": round(round(t * 20) / 20, 3), "color": -1, "interpolation": "linear"} for t, v in k]
        anim["animators"][uid(name)] = {"name": name, "type": "bone", "keyframes": ks}

    rng = np.random.default_rng(9)
    far = np.array([np.linalg.norm((at - middle) * [1, 1.6, 1]) for at, _ in clusters])
    order = far.argsort().argsort() / (len(far) - 1)  # 1 is farthest away
    for i, (at, _) in enumerate(clusters):
        start = WAVE[0] + (WAVE[1] - WAVE[0]) * (1 - order[i]) ** 0.8 + rng.uniform(-0.35, 0.35)
        life, away, spin = rng.uniform(*ALIVE), (at - middle) * [1, 0, 1], rng.uniform(-60, 60, 3)
        out_ = away / max(np.linalg.norm(away), 1)
        side, high, wide = np.array([-out_[2], 0, out_[0]]), rng.uniform(75, 135), rng.uniform(16, 46)
        move, turn, size = [(0, np.zeros(3)), (start, np.zeros(3))], [(0, np.zeros(3)), (start, np.zeros(3))], [(0, 1), (start + life * 0.35, 1)]
        for u in np.linspace(0, 1, 9)[1:]:  # it comes loose, and then the wind has it: up and around the heart
            v = u ** 1.9
            t = start + life * u
            move.append((t, side * wide * np.sin(1.9 * v) + out_ * wide * 0.7 * v + np.array([0, high * v, 0]) + np.array([26, 0, -10]) * v * v))
            turn.append((t, spin * life * v))
        size += [(start + life * 0.7, 0.62), (start + life, 0.001)]
        keys(f"piece_{i}", {"position": move, "rotation": turn, "scale": size})
    up = np.array([0, 1, 0])
    beats = [(0, small), (0.5, small)]
    for t, k in ((1.0, 0.8), (2.6, 0.85), (4.2, 0.9), (5.6, 1.0), (6.8, 1.1), (7.6, 1.2), (8.2, 1.3)): beats += [(t, k), (t + 0.15, k * 1.45), (t + 0.45, k)]
    keys("heart", {"position": [(0, 0 * up), (6.4, 0 * up), (7.2, 5 * up), (8.0, 17 * up), (8.8, 25 * up), (9.4, 27 * up), (HEART, 27 * up)], "rotation": [(0, 0 * up), (6.4, 0 * up), (7.4, 40 * up), (8.2, 95 * up), (8.8, 150 * up), (9.4, 205 * up), (HEART, 260 * up)],
                   "scale": beats + [(8.8, 1.5), (9.3, 0.3), (9.95, 0.22), (HEART, 0.5), (HEART + 0.1, 3), (HEART + 0.25, 0.001)]})
    keys("ray", {"position": [(0, 27 * up)], "scale": [(0, 0.001), (HEART - 0.05, 0.001), (HEART + 0.1, np.array([5, 90, 5])), (HEART + 0.45, np.array([1.6, 90, 1.6])), (LENGTH - 0.05, np.array([0.02, 90, 0.02])), (LENGTH, 0.001)]})
    d = {k: v for k, v in d.items() if k not in ("elements", "groups", "outliner", "animations", "name")} | {"name": NAME} | out | {"animations": [anim]}
    (HERE / f"{NAME}.bbmodel").write_text(json.dumps(d), encoding="utf-8")
    print(NAME, len(out["elements"]), "cubes", len(out["groups"]), "pieces, heart", (middle * 3.5 / 16).round(1), "reach", ((np.array([p[0] for p in parts]).max(0) - np.array([p[0] for p in parts]).min(0)) * 3.5 / 16).round(1))


if __name__ == "__main__":
    main()
