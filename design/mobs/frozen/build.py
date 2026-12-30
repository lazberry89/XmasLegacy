"""Frozen: a rotten humanoid, half flesh and half bone with ice horns, and the ice body it rises again in.
Front is north (-Z), the bone half is its right side (+X). Horns: the shapes of the icicle_horns cosmetic.
Usage: python build.py   (writes frozen.bbmodel, frozen_ice.bbmodel and previews)"""
import base64, io, json, subprocess, sys
from pathlib import Path

import numpy as np
from PIL import Image

import shot

HERE = Path(__file__).parent
HORNS = HERE / "../../../XmasResourcePack/oraxen/pack/models/xmaslegacy/cosmetics/icicle_horns.json"
PPU = 2


def ramp(*c): return np.array([[int(x[i:i + 2], 16) for i in (1, 3, 5)] for x in c], float)


# dark -> light
R = {
    "flesh": ramp("#1f252d", "#333c45", "#48535a", "#606c6e", "#7b8782"),
    "deep": ramp("#08162c", "#0f2e52", "#1b5285", "#3c8bbd", "#9fe4ff"),
    "gore": ramp("#23141f", "#3d1d2b", "#5c2a38", "#7a3c48", "#93565c"),
    "bone": ramp("#35353f", "#5f5d61", "#8d887f", "#b5ae9d", "#d8d2c0"),
    "ice": ramp("#1d5fae", "#2f86d6", "#57aeee", "#8ad4ff", "#c4efff"),
    "cloth": ramp("#0a0c15", "#111624", "#1a2133", "#263045", "#364259"),
    "hair": ramp("#5d6878", "#7f8c9c", "#a3b0bd", "#c5d0d9", "#e6edf1"),
    "stone": ramp("#3a3d44", "#555961", "#72767d", "#8f9398", "#b3b7ba"),
    "wood": ramp("#2c1d16", "#432d20", "#5c402c", "#76543a", "#8f6c4d"),
    "glow": ramp("#4fc3ff", "#86dcff", "#b5eeff", "#dcf9ff", "#ffffff"),
    "socket": ramp("#07090f", "#0b0f18", "#101624", "#161f30", "#1d293d"),
    "snow": ramp("#9db9d6", "#bcd3e8", "#d8e7f3", "#eef6fb", "#ffffff"),
    "eye": ramp("#8d99a3", "#aab5bb", "#c6cfd1", "#dde3e2", "#f3f6f4"),
}
LIT = ("ice", "glow")  # full bright in the dark; the ice body is lit as a whole
ALPHA = {"ice": 190, "shell": 120, "shard": 185}


def h3(p, seed):
    """Hash noise in 0..1 for integer 3D cells."""
    n = np.sin(p[..., 0] * 127.1 + p[..., 1] * 311.7 + p[..., 2] * 74.7 + seed * 53.3) * 43758.5453
    return n - np.floor(n)


def noise(p, size, seed):
    """Smooth value noise over cells of the given size."""
    q = p / size
    i, f = np.floor(q), q - np.floor(q)
    f = f * f * (3 - 2 * f)
    out = 0
    for c in np.ndindex(2, 2, 2):
        c = np.array(c, float)
        out = out + h3(i + c, seed) * np.prod(np.where(c == 1, f, 1 - f), axis=-1)
    return out


def paint(mat, p, uvn, face, seed):
    """p: positions, uvn: 0..1 on the face (v down), returns rgba."""
    base, n = mat.split(":")[0], noise(p, 2.3, seed)
    fine = h3(np.floor(p * 2), seed + 9)
    light = {"up": 0.95, "down": -0.95, "north": 0.12, "south": -0.1, "east": -0.02, "west": -0.12}[face]
    edge = (uvn[..., 1] < 0.12) * 0.4 - (uvn[..., 1] > 0.85) * 0.45 if face not in ("up", "down") else 0 * n
    key = {"shell": "deep", "shard": "deep"}.get(base, base)
    t = 2 + light + edge + (n - 0.5) * 3 + (fine - 0.5) * 0.7
    if base in ("ice", "shell", "shard"):
        t = 2 + light * 0.8 + edge + (noise(p, 4.2, seed + 2) - 0.5) * 2.6 + (noise(p, 1.6, seed + 4) - 0.5) * 0.7
    if base in ("ice", "shell", "shard"):  # veins of light across the ice
        vein = np.abs(noise(p * [1, 0.6, 1], 3.1, seed + 3) - 0.5)
        t = t + (vein < 0.03) * 1.5 + 0.25
    if base == "wood": t = 2 + light + (h3(np.floor(p * [2, 0.7, 2]), seed) - 0.5) * 2.4
    if base == "cloth": t = t + ((np.floor(p[..., 1] * 2) + np.floor(p[..., 0] * 2)) % 2) * 0.35
    col = R[key][np.clip(np.round(t), 0, 4).astype(int)]
    a = np.full(n.shape, ALPHA.get(base, 255), float)
    if base in ("ice", "shell", "shard"): a = np.clip(a + (t - 2) * 22, 60, 235)
    if base == "flesh":
        rot = noise(p, 2.0, seed + 21)
        wound = rot > 0.66
        col = np.where(wound[..., None], R["gore"][np.clip(np.round(t - 0.6), 0, 4).astype(int)], col)
        col = np.where((rot > 0.80)[..., None], R["bone"][np.clip(np.round(t), 0, 4).astype(int)], col)
        bruise = (noise(p, 3.3, seed + 33) > 0.64) & ~wound
        col = np.where(bruise[..., None], col * [0.82, 0.84, 0.93], col)
    if base == "bone":
        crack = np.abs(noise(p, 2.4, seed + 41) - 0.5) < 0.022
        col = np.where(crack[..., None], R["bone"][0], col)
        ice = noise(p, 2.2, seed + 51) > 0.69
        col = np.where(ice[..., None], R["ice"][np.clip(np.round(t + 0.4), 0, 4).astype(int)], col)
    if base in ("flesh", "bone", "stone") or base == "cloth" and face == "up":  # rime on what faces up
        frost = (noise(p, 1.5, seed + 61) > (0.5 if face == "up" else 0.86))
        col = np.where(frost[..., None], R["snow"][np.clip(np.round(t), 1, 4).astype(int)] * 0.97, col)
    if ":rag" in mat:  # torn lower hem
        cut = 0.58 + 0.42 * h3(np.floor(np.stack([p[..., 0] * 1.0, 0 * n, p[..., 2] * 1.0], -1)), seed + 71)
        if face not in ("up", "down"): a = np.where(uvn[..., 1] > cut, 0, a)
        else: a = a * (face == "up")
    if base == "mist":
        u, v = uvn[..., 0] * 2 - 1, uvn[..., 1] * 2 - 1
        puff = noise(p * [1, 1.8, 1], 4.0, seed) * 0.55 + noise(p, 1.3, seed + 5) * 0.45
        fade = np.clip(1 - np.abs(u) ** 2.2, 0, 1) * np.clip(1 - np.abs(v) ** 2.2, 0, 1)
        k = np.clip((puff - 0.42) * 2.6, 0, 1) * fade
        a = np.round(k * 5) / 5 * 85 * (face in ("north", "south"))
        col = R["snow"][2] * 0.95 + np.zeros(n.shape + (3,))
    return np.concatenate([col, np.broadcast_to(a[..., None], col.shape[:-1] + (1,))], -1)


R["mist"], R["rim"] = R["snow"], R["deep"]


LAYER = {"flesh": "skin", "gore": "skin", "hair": "hair", "cloth": "cloth", "shard": "plate", "shell": "plate"}
WHOLE = ("axe", "cape", "mist")


class Model:
    def __init__(self, name): self.name, self.ops, self.mat, self.n, self.layer, self.boxes = name, [], {}, 0, None, {}

    def group(self, name, origin, parent=None, rot=None):
        self.ops.append({"op": "add-group", "name": name, "origin": list(origin)} | ({"parent": parent} if parent else {}) | ({"rotation": rot} if rot else {}))

    def cube(self, parent, mat, a, b, rot=None, origin=None):
        self.n += 1
        name = f"{parent}_{self.n}"
        self.mat[name] = mat
        o = origin or [(x + y) / 2 for x, y in zip(a, b)]
        if parent not in WHOLE:  # each joint holds its materials in bones of their own, so they can come off or grow alone
            layer = self.layer or LAYER.get(mat.split(":")[0], "core")
            if layer == "skin" and self.n % 2: layer = "skin2"  # skin comes off in two pieces per joint
            joint, parent = parent, f"{parent}_{layer}"
            if parent not in self.boxes: self.group(parent, next(g["origin"] for g in self.ops if g["op"] == "add-group" and g["name"] == joint), joint)
            self.boxes.setdefault(parent, []).append((a, b))
        self.ops.append({"op": "add-cube", "name": name, "parent": parent, "from": list(a), "to": list(b), "origin": o} | ({"rotation": rot} if rot else {}))

    def save(self):
        path = HERE / f"{self.name}.bbmodel"
        for g in self.ops:  # what falls off turns around its middle
            if g["name"].endswith(("_skin", "_skin2", "_hair", "_cloth")):
                q = np.array(self.boxes[g["name"]], float)
                g["origin"] = ((q[:, 0].min(0) + q[:, 1].max(0)) / 2).round(3).tolist()
        path.unlink(missing_ok=True)
        run("new", path, "--format", "free", "--name", self.name)
        ops = HERE / f"_{self.name}_ops.json"
        ops.write_text(json.dumps(self.ops))
        run("batch", path, ops)
        ops.unlink()
        run("uv-pack", path, "--ppu", PPU)
        d = json.loads(path.read_text(encoding="utf-8"))
        tex = d["textures"][0]
        w, h = tex.get("width") or d["resolution"]["width"], tex.get("height") or d["resolution"]["height"]
        sx, sy = w / (tex.get("uv_width") or d["resolution"]["width"]), h / (tex.get("uv_height") or d["resolution"]["height"])
        img = np.zeros((h, w, 4))
        for e in d["elements"]:
            mat = self.mat[e["name"]]
            if mat.split(":")[0] in LIT or self.name.endswith("_ice") and mat != "mist": e["light_emission"] = 15
            a, b = np.array(e["from"], float), np.array(e["to"], float)
            for face, f in e["faces"].items():
                u1, v1, u2, v2 = f["uv"]
                x0, x1, y0, y1 = (int(round(min(u1, u2) * sx)), int(round(max(u1, u2) * sx)), int(round(min(v1, v2) * sy)), int(round(max(v1, v2) * sy)))
                if x1 <= x0 or y1 <= y0: continue
                u, v = np.meshgrid((np.arange(x1 - x0) + .5) / (x1 - x0), (np.arange(y1 - y0) + .5) / (y1 - y0))
                X, Y, Z = (lambda s: a[0] + (b[0] - a[0]) * s), (lambda s: a[1] + (b[1] - a[1]) * s), (lambda s: a[2] + (b[2] - a[2]) * s)
                one = np.ones_like(u)
                p = {"north": (X(1 - u), Y(1 - v), a[2] * one), "south": (X(u), Y(1 - v), b[2] * one), "east": (b[0] * one, Y(1 - v), Z(1 - u)),
                     "west": (a[0] * one, Y(1 - v), Z(u)), "up": (X(u), b[1] * one, Z(v)), "down": (X(u), a[1] * one, Z(1 - v))}[face]
                img[y0:y1, x0:x1] = paint(mat, np.stack(p, -1), np.stack([u, v], -1), face, 4 if not mat.startswith("mist") else sum(map(ord, e["name"])))
        low = min(q[1] for pts, pic, _, n in shot.faces(d) if n.startswith("foot") for q in (*pts, pts[1] + pts[2] - pts[0]))
        for e in d["elements"] + d.get("groups", []):
            for k in ("from", "to", "origin"):
                if k in e: e[k][1] = round(e[k][1] - low, 3)
        def walk(n):
            if isinstance(n, dict):
                if "origin" in n and not any(g["uuid"] == n["uuid"] for g in d.get("groups", [])): n["origin"][1] = round(n["origin"][1] - low, 3)
                for x in n["children"]: walk(x)
        for n in d["outliner"]: walk(n)
        buf = io.BytesIO()
        Image.fromarray(np.clip(img, 0, 255).round().astype(np.uint8), "RGBA").save(buf, "PNG")
        tex["source"] = "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode()
        path.write_text(json.dumps(d), encoding="utf-8")
        print(self.name, len(d["elements"]), "cubes", (w, h))


def run(*a):
    r = subprocess.run(["bbcli", *map(str, a)], capture_output=True, text=True, encoding="utf-8", shell=sys.platform == "win32")
    if '"ok":true' not in r.stdout.replace(" ", ""): sys.exit(f"{a[0]}: {r.stdout}{r.stderr}")


def horns(m, parent, scale, y, mat, broken=False):
    """The cosmetic's horns without its fur band: its head is centred on x=z=8."""
    for e in json.loads(HORNS.read_text(encoding="utf-8"))["elements"]:
        if not e["name"].startswith("ice") or (6 < e["from"][0] < 8) or (broken and e["from"][0] < 6 and e["from"][1] > 15): continue
        at = lambda p: [round((p[0] - 8) * scale, 3), round((p[1] - 10.6) * scale + y, 3), round((p[2] - 8) * scale, 3)]
        r = e.get("rotation")
        m.cube(parent, "glow" if e["name"] == "ice_e" else mat, at(e["from"]), at(e["to"]), [0, 0, r["angle"]] if r else None, at(r["origin"]) if r else None)


def spike(m, g, mat, at, length, w, rot=(0, 0, 0), steps=3, tip="glow"):
    """A tapering crystal that grows from `at` along +y, turned by rot."""
    x, y, z = at
    m.layer = "spike" if mat == "shard" else None
    for i in range(steps):
        k, last = w * (1 - i / steps) ** 0.8 / 2, i == steps - 1
        m.cube(g, tip if last and tip else mat, (x - k, y + length * (i / steps) ** 0.9 - 0.15, z - k * 0.8), (x + k, y + length * ((i + 1) / steps) ** 0.9, z + k * 0.8), list(rot), at)
    m.layer = None


def rig(m):
    """Tall and bent: the chest hangs over the hips, the head is pushed out in front of it."""
    g = m.group
    g("root", (0, 0, 0))
    g("body", (0, 19, 0), "root", [-12, 0, 0])
    g("chest", (0, 25, 0), "body", [-18, 0, 3])
    g("neck", (0, 34.5, 0), "chest", [-26, 0, 0])
    g("head", (0, 38, 0), "neck", [44, 7, -7])
    g("horns", (0, 43.6, 0), "head", [22, 0, 0])
    g("arm_r", (7.4, 33.5, 0), "chest", [38, 0, 10])
    g("forearm_r", (7.4, 23.5, 0), "arm_r", [16, 0, -8])
    g("arm_l", (-7.4, 33.5, 0), "chest", [26, 0, -13])
    g("forearm_l", (-7.4, 23.5, 0), "arm_l", [34, 0, 9])
    g("leg_r", (2.6, 19, 0), "root", [17, 0, 5])
    g("shin_r", (2.6, 10, 0), "leg_r", [-31, 0, -3])
    g("foot_r", (2.6, 1.5, 0), "shin_r", [14, 0, -2])
    g("leg_l", (-2.6, 19, 0), "root", [-5, 0, -6])
    g("shin_l", (-2.6, 10, 0), "leg_l", [-18, 0, 4])
    g("foot_l", (-2.6, 1.5, 0), "shin_l", [23, 0, 2])


def skeleton(m, bone, ice, both=False):
    c = m.cube
    for i in range(3): c("body", ice if i == 1 else bone, (-0.9, 19.6 + i * 1.9, 0.6), (0.9, 21 + i * 1.9, 2.4)), c("body", bone, (-0.35, 20 + i * 1.9, 2.3), (0.35, 20.8 + i * 1.9, 3.9), [-24, 0, 0])
    c("body", bone, (-0.5, 19, 1), (0.5, 25.5, 1.9))
    c("body", bone, (-3.9, 18.6, -1), (3.9, 20.2, 1.8)), c("body", bone, (2.2, 19.6, -1.6), (4.6, 21.6, 1.4), [0, 0, -16]), c("body", bone, (-4.6, 19.6, -1.6), (-2.2, 21.6, 1.4), [0, 0, 16])
    for i in range(5): c("chest", ice if i == 2 else bone, (-0.9, 25.2 + i * 2, 1.4), (0.9, 26.7 + i * 2, 3.2)), c("chest", bone, (-0.35, 25.7 + i * 2, 3.1), (0.35, 26.6 + i * 2, 5.2 + (i in (2, 3)) * 0.8), [-28, 0, 0])
    c("chest", bone, (-0.5, 25, 1.8), (0.5, 35, 2.6))
    for s in (1, -1) if both else (1,):
        x = lambda a, b: (min(s * a, s * b), max(s * a, s * b))
        for i, (y, w, mat) in enumerate(((32.6, 5.3, bone), (30.7, 6.0, ice), (28.8, 6.0, bone), (26.9, 5.2, bone), (25.1, 4.0, ice))):
            (a, b), (p, q) = x(0.8, w), x(w - 0.8, w)
            c("chest", mat, (a, y + 0.3, 1.9), (b, y + 1.1, 2.7), [0, 0, -6 * s])
            c("chest", mat, (p, y - 0.7, -2.3), (q, y + 0.2, 2.5), [-9, 0, 0])
            (a, b) = x((0.5, 0.5, 0.9, 2.2, 3)[i], w - 0.2)
            c("chest", mat, (a, y - 1.1, -3), (b, y - 0.3, -2.2), [0, 0, 13 * s])
        (a, b) = x(0.4, 7.4)
        c("chest", bone, (a, 33.8, -2.2), (b, 34.7, -1.3), [0, 0, 5 * s])
        (a, b) = x(2.2, 6)
        c("chest", bone, (a, 28.5, 2.9), (b, 34, 3.5), [0, 0, 9 * s])
    c("chest", bone, (-0.7, 27.4, -3.3), (0.6, 33.8, -2.5))
    for i in range(3): c("neck", ice if i == 1 else bone, (-0.9, 34.3 + i * 1.4, -0.7), (0.9, 35.4 + i * 1.4, 1.1)), c("neck", bone, (-0.35, 34.7 + i * 1.4, 1), (0.35, 35.3 + i * 1.4, 2.3), [-20, 0, 0])
    for s, S in ((1, "r"), (-1, "l")) if both else ((1, "r"),):
        def k(g, mat, a, b, rot=None): c(g + S, mat, (min(s * a[0], s * b[0]), a[1], a[2]), (max(s * a[0], s * b[0]), b[1], b[2]), rot)
        k("arm_", bone, (6.3, 32.4, -1.2), (8.5, 34.6, 1.2)), k("arm_", bone, (6.9, 24, -0.6), (7.9, 33, 0.5)), k("arm_", ice, (6.4, 22.7, -1), (8.4, 24.8, 1))
        k("forearm_", bone, (6.4, 13.4, -0.5), (7.3, 23.2, 0.5)), k("forearm_", ice, (7.8, 13.4, -0.3), (8.5, 23, 0.5)), k("forearm_", bone, (6.2, 11.6, -1.2), (8.7, 13.6, 1))
        k("leg_", bone, (2, 10.4, -0.6), (3.2, 19, 0.7)), k("shin_", ice, (1.5, 9, -1.2), (3.7, 11.2, 1)), k("shin_", bone, (1.9, 1.5, -0.6), (3, 9.4, 0.5)), k("shin_", bone, (3.3, 1.5, 0), (3.8, 9.4, 0.5))


def skull(m, bone, cover, brow):
    """A human skull without a mouth and with one eye, on the bone side; `cover` has grown over the other socket.
    High forehead, flat face, long narrow chin: a muzzle or a heavy brow turns it into an ape."""
    c = m.cube
    c("head", bone, (-3.1, 42.7, -3.2), (3.1, 45.5, 3.1)), c("head", bone, (-2.6, 45.3, -2.6), (2.6, 46.5, 2.5)), c("head", bone, (-2.4, 39.4, -1), (2.4, 42.9, 2.6))
    c("head", bone, (-0.5, 40.9, -3.45), (0.5, 43, -2.5))
    c("head", "socket", (-0.6, 39.5, -3.1), (0.6, 40.6, -2.4)), c("head", "socket", (-0.3, 40.5, -3.48), (0.3, 41.2, -2.6))
    c("head", bone, (-1.75, 38.3, -3.3), (1.75, 39.6, -1.2)), c("head", bone, (-2.3, 38.2, -2.5), (2.3, 40, 0.8)), c("head", bone, (-1.4, 37.5, -3.25), (1.4, 38.5, -0.8)), c("head", bone, (-0.85, 36.9, -3.15), (0.85, 37.7, -1.6))  # closed down to the chin
    for s in (1, -1):
        x = lambda a, b: (min(s * a, s * b), max(s * a, s * b))
        (a, b) = x(2.5, 3.1)
        c("head", brow if s > 0 else bone, (a, 40.4, -3.1), (b, 43, -0.6))
        (a, b) = x(0.3, 3.15)
        c("head", brow if s > 0 else cover, (a, 42.3, -3.45), (b, 42.95, -2.6))
        (a, b) = x(0.9, 2.95)
        c("head", brow if s > 0 else cover, (a, 39.75, -3.35), (b, 40.5, -1.4))
        (a, b) = x(0.55, 1.1)
        c("head", bone, (a, 39.2, -3.3), (b, 40.5, -2.4), [0, 0, 9 * s])
    c("head", "socket", (0.45, 40.5, -2.7), (2.7, 42.8, -1)), c("head", "glow", (0.95, 41.15, -2.95), (2.25, 41.75, -2.65))
    c("head", cover, (-2.85, 40.1, -3.3), (-0.35, 43, -1)), c("head", cover, (-2.3, 41.1, -3.5), (-0.8, 42.3, -3), [0, 0, -14])


def frozen():
    m = Model("frozen")
    rig(m)
    c = m.cube
    skeleton(m, "bone", "ice")
    for r, s in ((45, 1.2), (10, 1.0)): c("chest", "glow", (1.6 - s, 29.8 - s * 1.5, -0.4 - s), (1.6 + s, 29.8 + s * 1.5, -0.4 + s), [r, r, 24])  # the frozen heart
    # the half that still has skin: stretched over the ribs, hollow below them
    c("chest", "flesh", (-5.7, 31, -2.9), (-0.3, 35, 2.9)), c("chest", "flesh", (-5.4, 27, -2.6), (-0.7, 31.2, 2.7)), c("chest", "flesh", (-4.6, 24.8, -2.1), (-1.2, 27.2, 2.4)), c("chest", "gore", (-0.9, 25.4, -2), (-0.2, 34, 1.8))
    for y, w in ((32.2, 5.8), (30.1, 5.7), (28.1, 5.4), (26.2, 4.7)): c("chest", "bone", (-w, y, -3.1), (-1.2, y + 0.65, -2.5), [0, 0, -12])
    c("body", "flesh", (-2.9, 20, -0.9), (-0.3, 25.6, 1.9)), c("body", "gore", (-0.5, 20.5, -0.6), (0.1, 25, 1.4)), c("neck", "flesh", (-1.5, 34, -1), (0.2, 38.4, 1.4))
    for x, y0 in ((0.6, 21.4), (1.3, 22.6), (-0.4, 20.6)): c("body", "gore", (x, y0, -0.9), (x + 0.4, 26, -0.5), [0, 0, 6])  # strings where the belly was
    # head
    skull(m, "bone", "flesh", "bone")
    c("head", "flesh", (-3.4, 41.6, -2.4), (-2.8, 45.4, 2.8)), c("head", "flesh", (-3.25, 43.6, -3.35), (-0.4, 46.7, 2.8)), c("head", "flesh", (-2.5, 38.7, -3.5), (-1, 39.7, -1.6), [0, 0, -24])
    c("head", "flesh", (-2.45, 37.8, -3.45), (-0.5, 39.5, 0.4)), c("head", "gore", (-0.7, 37.5, -3.4), (-0.2, 39.3, -2.4), [0, 0, 5])  # skin down to the jaw
    for x, z, h, r, a in ((-3.6, -2.2, 15, -5, 0), (-3.55, 0.2, 18, -2, 0), (-3, 3, 19, 0, 1), (-0.6, 3.05, 14, 2, 1)): c("head", "hair:rag", (x, 45.8 - h, z), (x + (2.5 if a else 0.2), 45.8, z + (0.2 if a else 2.5)), [-6, 0, r], (x, 44.8, z))
    horns(m, "horns", 0.98, 43.6, "ice", broken=True)
    spike(m, "horns", "ice", (-9.4, 47.6, 0.9), 2.2, 1.7, (0, 0, 24), 2), spike(m, "horns", "ice", (-8.5, 47.6, 0.8), 1.3, 1.1, (0, 0, -22), 2)
    # ice breaking out of the bone shoulder
    for at, L, w, rot in (((7.6, 34, 0), 9.5, 2.5, (6, 0, -26)), ((8.4, 33.6, -1), 6, 1.9, (-18, 0, -52)), ((6, 34.2, 0.8), 6.5, 1.9, (20, 0, -6)), ((8.2, 33, 1), 5, 1.6, (24, 0, -70))): spike(m, "arm_r", "ice", at, L, w, rot)
    c("arm_r", "ice", (6.1, 31.8, -1.6), (9, 34.8, 1.6), [0, 8, -10])
    # cloak: a mantle over the skin shoulder, strips down the back
    c("chest", "cloth", (-8.9, 33.9, -2.4), (-1.5, 35.7, 3.8), [0, 0, 5]), c("chest", "cloth", (0.5, 33.4, 1.5), (6.4, 35.2, 4), [0, 0, -5])
    m.group("cape", (0, 34.5, 3.8), "chest", [35, 0, -3])
    for x, w, L, rx, rz in ((-9, 3.6, 25, 5, -5), (-6, 3.8, 31, 2, -2), (-2.8, 3.6, 28, 4, 0), (0.3, 3.4, 32, 1, 2), (3.3, 3, 21, 6, 5)): c("cape", "cloth:rag", (x, 34.8 - L, 3.8 + abs(x) * 0.02), (x + w, 35, 4.1 + abs(x) * 0.02), [rx, 0, rz], (x + w / 2, 35, 4))
    c("arm_l", "cloth:rag", (-9.6, 25.5, -2.3), (-6, 34.6, 2.3), [0, 0, -2])
    c("body", "cloth", (-4.2, 18.2, -1.9), (4.2, 20.4, 2.4))
    for x, w, L, z, r in ((-3.6, 3.2, 12, -2.2, 14), (-0.6, 2.2, 8, -2.1, 12), (-4, 4, 13, 2.4, 5), (0.2, 3.8, 10, 2.5, 8)): c("body", "cloth:rag", (x, 20 - L, z), (x + w, 20, z + 0.25), [r, 0, 0], (x, 20, z))
    # arms: too long, ending in claws
    c("arm_l", "flesh", (-8.8, 23.6, -1.5), (-6.1, 34, 1.4)), c("forearm_l", "flesh", (-8.5, 17.5, -1.3), (-6.3, 24.2, 1.1)), c("forearm_l", "gore", (-8.2, 16.6, -1), (-6.6, 18, 0.8))
    c("forearm_l", "bone", (-7.2, 13, -0.4), (-6.5, 18, 0.4)), c("forearm_l", "ice", (-8.4, 13, -0.3), (-7.8, 18, 0.4)), c("forearm_l", "flesh", (-8.7, 11, -1.5), (-6.2, 13.6, 1.2))
    for z, L, rx in ((-1.5, 3.2, 12), (-0.6, 3.8, 3), (0.4, 3.4, -8)): c("forearm_l", "flesh", (-8.5, 11.3 - L, z), (-7.6, 11.4, z + 0.75), [rx, 0, -8], (-8, 11.4, z)), c("forearm_l", "bone", (-8.3, 9.2 - L, z + 0.15), (-7.8, 11.6 - L, z + 0.6), [rx, 0, 4], (-8, 11.4, z))
    c("forearm_l", "flesh", (-6.6, 9, -1.7), (-5.9, 12, -0.9), [10, 0, 22]), c("forearm_l", "bone", (-6, 7.4, -1.6), (-5.6, 9.4, -1.1), [10, 0, 14])
    for z in (-1.4, -0.6, 0.25): c("forearm_r", "bone", (5.9, 10.4, z), (8.9, 11.6, z + 0.6))
    m.group("axe", (7.4, 11.2, 0), "forearm_r", [44, 0, 6])
    c("axe", "wood", (6.9, -4, -0.5), (7.9, 18, 0.5), [0, 45, 0]), c("axe", "cloth", (6.7, 8.6, -0.7), (8.1, 13.6, 0.7)), c("axe", "cloth:rag", (6.75, 12, 0.6), (7.6, 18, 0.75), [12, 0, 0])
    c("axe", "stone", (6.4, -3.4, -2), (8.4, 1.6, 1.6)), c("axe", "stone", (6.7, -4.6, -5), (8.1, 2.2, -1.9)), c("axe", "stone", (7, -6, -7.2), (7.8, 2.6, -4.9)), c("axe", "stone", (6.9, -2.2, 1.5), (7.9, 0.2, 4), [14, 0, 0])
    c("axe", "gore", (6.95, -4.4, -7.6), (7.85, 0.4, -6.7)), c("axe", "ice", (7.1, -7.4, -7), (7.7, -4.8, -4.4), [10, 0, 0]), c("axe", "ice", (6.6, 1.2, -3.6), (8.2, 3, -1.2), [0, 0, 12])
    # legs
    c("leg_l", "cloth", (-4.5, 9.6, -1.9), (-0.9, 19.6, 1.9)), c("leg_l", "cloth:rag", (-4.65, 6, -2.05), (-0.75, 12, 2.05)), c("shin_l", "flesh", (-3.9, 1.4, -1.3), (-1.4, 10.6, 1.3)), c("foot_l", "flesh", (-4, 0, -3.8), (-1.3, 1.8, 1.6))
    c("leg_r", "cloth:rag", (0.9, 12, -1.9), (4.5, 19.6, 1.9))
    c("foot_r", "bone", (1.6, 0, -3.4), (3.8, 1.4, 1.2)), c("foot_r", "ice", (1, 0, -2.4), (4.4, 2.4, 1.8), [0, 9, 0])
    for s, f in ((1, "foot_r"), (-1, "foot_l")):
        for x in (1.5, 2.4, 3.3): c(f, "bone", (s * x - 0.3 + s * 0.2, 0, -4.8), (s * x + 0.3 + s * 0.2, 0.8, -3.2), [-6, 0, 0])
    for at, L, rot in (((3.8, 1.6, 0.6), 4.4, (14, 0, -20)), ((1.6, 1.6, 1.2), 3.2, (24, 0, 12))): spike(m, "foot_r", "ice", at, L, 1.3, rot, 2)
    for g, x, y, z, h in (("arm_r", 7.2, 22.9, -0.4, 3), ("head", 0.2, 37, -3, 1.3), ("head", -0.6, 37, -2.9, 0.7), ("chest", 4.5, 24.6, -2.2, 2.4), ("chest", 3, 25.2, -2.6, 1.6), ("forearm_r", 8, 11.8, 0.4, 2.4)): c(g, "ice", (x, y - h, z), (x + 0.6, y, z + 0.6))
    m.group("mist", (0, 0, 0), "root")
    for a, b, r in (((-13, -0.5, -5), (13, 8, -4.98), 0), ((-13, -0.5, 5), (13, 9, 5.02), 24), ((-13, -0.5, 0), (13, 7, 0.02), -62)): c("mist", "mist", a, b, [0, r, 0], (0, 0, 0))
    m.save()


def frozen_ice():
    m = Model("frozen_ice")
    rig(m)
    c = m.cube
    skeleton(m, "ice", "glow", True)
    for s, r in ((2.4, 45), (2.0, 12)): c("chest", "glow", (-s, 29.4 - s * 1.4, -1 - s), (s, 29.4 + s * 1.4, -1 + s), [r, r, 30])
    skull(m, "ice", "shard", "rim")
    c("head", "shard", (-3.4, 40.6, -0.6), (3.4, 46, 3.4)), c("head", "shard", (-2.2, 45.6, -2.6), (2.2, 47.2, 2.4), [10, 0, 0])
    horns(m, "horns", 1.05, 43.4, "ice")
    for x, L, r in ((0, 6, 0), (-1.7, 4.4, 12), (1.7, 4.4, -12)): spike(m, "head", "shard", (x, 46, -1.6), L, 1.4, (14, 0, r))
    # plates of dark ice over the light, the chest torn open in the middle
    for s, S in ((1, "r"), (-1, "l")):
        def k(g, mat, a, b, rot=None): c(g, mat, (min(s * a[0], s * b[0]), a[1], a[2]), (max(s * a[0], s * b[0]), b[1], b[2]), [rot[0], rot[1] * s, rot[2] * s] if rot else None)
        def sp(g, at, L, w, rot, steps=3, mat="shard"): spike(m, g, mat, (s * at[0], at[1], at[2]), L, w, (rot[0], rot[1] * s, rot[2] * s), steps)
        k("chest", "shard", (3.9, 31, -3.4), (7, 35.6, 3.2), (0, 0, -9)), k("chest", "shell", (4.4, 26, -2.2), (6.4, 31, 3), (0, 0, 8)), k("chest", "shell", (0.3, 27, 1.6), (4, 34.6, 3.6))
        k("body", "shell", (0.6, 19.6, -1.3), (2.9, 25.6, 2), (0, 0, -5)), k("body", "shard", (1.6, 17.4, -2.2), (5, 21.2, 2.4), (0, 0, 14)), k("body", "shard", (0.3, 13.2, -2.4), (2.2, 19.6, -1.4), (8, 0, 4))
        k("arm_" + S, "shell", (6, 24.4, -1.7), (8.9, 34, 1.7)), k("arm_" + S, "shard", (5.6, 32, -2.6), (10, 35.8, 2.6), (0, 0, -20))
        big = 1.25 if s > 0 else 1
        sp("arm_" + S, (8.4, 34.6, 0), 11 * big, 2.9 * big, (8, 0, -24)), sp("arm_" + S, (9.6, 33.4, -1), 7.5 * big, 2.1, (-12, 0, -52)), sp("arm_" + S, (7, 35, 1.4), 7, 2, (26, 0, -6))
        k("forearm_" + S, "shell", (5.8, 12.6, -2), (9, 24, 1.9)), k("forearm_" + S, "shard", (6.2, 11, -2.2), (8.9, 14.6, 1.8)), sp("forearm_" + S, (8.4, 17, 0.8), 10 * big, 2, (20, 0, -13)), sp("forearm_" + S, (8.2, 14, 1), 6.5, 1.6, (34, 0, -20))
        for z, L, rx in ((-2, 6, 12), (-0.8, 7.2, 4), (0.5, 6.4, -6)): spike(m, "forearm_" + S, "shard", (s * 8.1, 11.6, z + 0.4), L * big, 1.15, (180 + rx, 0, 5 * s), 3)
        spike(m, "forearm_" + S, "shard", (s * 6.3, 12.4, -1.6), 4.6 * big, 1.1, (195, 0, -24 * s), 3)
        k("leg_" + S, "shell", (1.1, 10.6, -1.8), (4.3, 19.4, 1.8)), k("shin_" + S, "shell", (1.4, 1.4, -1.5), (4, 10.4, 1.5)), sp("shin_" + S, (2.6, 8.6, -1.6), 5, 2, (-14, 0, -4), 2), k("foot_" + S, "shard", (1.2, 0, -3.4), (4.1, 2.2, 1.8))
        for x in (1.5, 2.6, 3.7): spike(m, "foot_" + S, "shard", (s * x, 0.7, -3), 2.6, 0.9, (-92, 0, 0), 2)
        sp("shin_" + S, (3.8, 4, 0.8), 4.6, 1.4, (28, 0, -18), 2)
    for y, z, L, rx in ((34.5, 3.2, 10, 42), (32, 3.4, 9, 54), (29.5, 3.2, 7.4, 64), (27, 3, 6, 72)): spike(m, "chest", "shard", (0, y, z), L, 2.1, (rx, 0, 0))
    m.group("mist", (0, 0, 0), "root")
    for a, b, r in (((-15, -0.5, -6), (15, 11, -5.98), 0), ((-15, -0.5, 5), (15, 12, 5.02), 24), ((-15, -0.5, 0), (15, 10, 0.02), -62)): c("mist", "mist", a, b, [0, r, 0], (0, 0, 0))
    m.save()


if __name__ == "__main__":
    frozen(), frozen_ice()
    import motion
    motion.main()
    from shot import sheet
    from concurrent.futures import ProcessPoolExecutor
    with ProcessPoolExecutor(2) as pool: list(pool.map(sheet, *zip(*((HERE / f"{n}.bbmodel", HERE / f"{n}_preview.png", z) for n, z in (("frozen", 12.5), ("frozen_ice", 12))))))
