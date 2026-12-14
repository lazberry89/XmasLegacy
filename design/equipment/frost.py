"""The frost set, the one for the top gacha box: plain dark wooden tools whose ore has turned to ice with light flowing through it.
Every face gets its own patch of texture, coloured by where its pixels are on the tool, so the light runs on from cube to
cube. The ice and the aura around it go on an animated sheet, the wood on a still one.
Usage: python frost.py [id ...]; build.py runs it too."""
import json, sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageColor

HERE = Path(__file__).parent
sys.path.insert(0, str(HERE / "../cosmetics"))
from build import PACK, cube, fit

FRAMES, TICKS = 20, 3  # three seconds a round, blended by the game in between
PPU = 3  # texture pixels a unit
MOVING = ("ice", "aura")


def part(name, t, y, z, rot=0, o=None):
    """A cube t thick to both sides of the flat plane x = 8, turned around x at o = (y, z); a negative turn tips its top to the front."""
    return cube(name, [8 - t, y[0], z[0]], [8 + t, y[1], z[1]], rot, o and [8, *o], "x")


def diamond(name, t, y, z, side): return part(name, t, (y - side / 2, y + side / 2), (z - side / 2, z + side / 2), 45, (y, z))


def both(*ops):
    """The parts at the front and their mirror images at the back."""
    out = []
    for op in ops:
        a, b = op["from"], op["to"]
        out += [op, op | {"name": op["name"] + "_b", "from": [a[0], a[1], 16 - b[2]], "to": [b[0], b[1], 16 - a[2]]}
                | ({"rotation": [-op["rotation"][0], 0, 0], "origin": [8, op["origin"][1], 16 - op["origin"][2]]} if "rotation" in op else {})]
    return out


def bevel(y0, y1, w, i=0, t=1.0):
    """A slice of blade, w to both sides of the middle: a thin bright edge, the body and a thick deep core."""
    k = t * (1 - 0.016 * i)
    return [part("ice_e", 0.3 * k, (y0, y1), (8 - w, 8 + w)), part("ice_m", 0.56 * k, (y0 + 0.02, y1 + 0.03), (8 - w * 0.7, 8 + w * 0.7)), part("ice_c", 0.8 * k, (y0 + 0.04, y1 + 0.06), (8 - w * 0.36, 8 + w * 0.36))]


def icicle(y, z, length, w, t):
    """Ice hanging down from (y, z), thinner at its tip."""
    return [part("ice_m", t, (y - length * 0.55, y), (z - w / 2, z + w / 2)), part("ice_e", t * 0.65, (y - length, y - length * 0.5), (z - w * 0.28, z + w * 0.28))]


def stick(top, frost=1):
    """A plain dark wooden handle with a worn leather grip; below the head the frost has crept down the wood."""
    return [part("wood", 0.8, (1, top), (7.2, 8.8)), part("leather", 0.98, (5.2, 10.2), (7.02, 8.98)), part("ice_m", 0.9, (top - 2 - 3.6 * frost, top - 2), (8.15, 8.94)), part("ice_m", 0.91, (top - 2 - 2.6 * frost, top - 2), (7.07, 8.2)), part("ice_e", 0.88, (top - 2 - 4.8 * frost, top - 2 - 3.5 * frost), (8.45, 8.92))]


def frost_sword():
    blade = [(12, 14.6, 1.95), (14.4, 20.2, 1.8), (20, 25.8, 1.7), (25.6, 30.6, 1.55), (30.4, 33.2, 1.2), (33, 35, 0.75)]
    return [
        part("wood", 1.05, (1.2, 2.8), (6.95, 9.05)), part("wood", 0.8, (2.6, 10.8), (7.2, 8.8)), part("leather", 0.98, (3.8, 9), (7.02, 8.98)),
        part("ice_c", 1.2, (10.4, 12.5), (6.2, 9.8)), *both(part("ice_m", 0.98, (10.7, 12.1), (3.4, 6.4)), part("ice_e", 0.8, (11, 13.1), (2.5, 3.8))), part("ice_m", 0.92, (9, 10.6), (7.07, 8.1)), *icicle(10.8, 10.9, 1.7, 0.8, 0.5), *icicle(10.8, 4.6, 1.1, 0.7, 0.45),
        *[p for i, s in enumerate(blade) for p in bevel(*s, i)], diamond("ice_e", 0.25, 35, 8, 1.05),
    ]


def frost_axe():
    return [
        *stick(23), part("ice_c", 1.22, (17, 22), (6.2, 9.8)), part("ice_m", 0.95, (17.8, 21.2), (9.6, 11.2)), part("ice_c", 1, (17.3, 21.9), (4.2, 6.4)), part("ice_m", 0.76, (16.7, 22.3), (2.5, 4.4)), part("ice_m", 0.52, (15.8, 22.8), (1.2, 2.7)), part("ice_e", 0.28, (15.1, 23.3), (0, 1.4)),
        *icicle(17.2, 5.3, 2, 0.85, 0.5), *icicle(16.8, 3.4, 1.3, 0.7, 0.42), *icicle(17.9, 10.4, 1.4, 0.75, 0.45),
    ]


def frost_pickaxe():
    a, b = (20, 6), (18.8, 2)
    return [
        *stick(22.4), part("ice_c", 1.22, (18.5, 21.6), (6, 10)), *both(part("ice_e", 0.7, (18.4, 21.5), (1.4, 6.4), -22.5, a), part("ice_c", 1, (18.9, 21), (1.5, 6.5), -22.5, a), part("ice_m", 0.82, (17.6, 19.4), (-0.6, 2.4), -45, b), part("ice_e", 0.62, (17.9, 19.1), (-2, -0.5), -45, b), part("ice_e", 0.42, (18.2, 18.8), (-3, -1.9), -45, b)),
        *icicle(18.4, 4.6, 1.9, 0.8, 0.5), *icicle(18.6, 10.8, 1.4, 0.75, 0.45),
    ]


def frost_shovel():
    scoop = [(18.6, 19.8, 2.5), (19.6, 24.4, 3.2), (24.2, 25.7, 2.6), (25.5, 26.8, 1.6)]
    return [*stick(19, 0.6), part("ice_c", 1.15, (17.4, 19.6), (6.6, 9.4)), *[p for i, s in enumerate(scoop) for p in bevel(*s, i)], *icicle(18.8, 5.9, 1.3, 0.7, 0.28)]


def frost_hoe():
    o = (20, 2)
    return [
        *stick(22.4), part("ice_c", 1.22, (18.5, 21.6), (6.2, 9.8)), part("ice_m", 0.95, (18.9, 21.3), (2.2, 6.4)), part("ice_c", 1.04, (19.5, 20.7), (2.1, 6.4)), part("ice_m", 0.8, (19.1, 20.9), (9.6, 11)),
        part("ice_m", 0.9, (17.2, 21.2), (0, 2.7), -22.5, o), part("ice_e", 0.6, (16, 17.4), (0.1, 2.6), -22.5, o), part("ice_e", 0.36, (14.9, 16.2), (0.3, 2.4), -22.5, o), *icicle(19, 4.6, 1.7, 0.8, 0.48),
    ]


# where the light starts, whether a second aura stands across the tool (for straight ones), and how far the model is lowered:
# the sword is longer than what fits above the hand, so it is stored lower and lifted back by its display
TOOLS = {"frost_sword": (frost_sword, (11.5, 8), True, 8), "frost_axe": (frost_axe, (19.5, 8), False, 0), "frost_pickaxe": (frost_pickaxe, (20, 8), False, 0), "frost_shovel": (frost_shovel, (18, 8), True, 0), "frost_hoe": (frost_hoe, (20, 8), False, 0)}


# ---- painting ----
def rgb(*hexes): return np.array([ImageColor.getrgb(h)[:3] for h in hexes], float)


ICE, AURA = rgb("#143a86", "#2470cc", "#4fb0f2", "#a2e4ff", "#f6feff"), rgb("#6cf0f4", "#38cbff", "#4f9cff", "#c8f4ff", "#8aeaff")
RAMPS = {"wood": rgb("#1c110b", "#352015", "#4f3322", "#6b4932", "#8c6749"), "leather": rgb("#140e0d", "#241a18", "#362825", "#4b3933", "#675047")}
RIME = rgb("#7fa9cc", "#cfe9f8")


def ramp(colours, v):
    v = np.clip(v, 0, 1) * (len(colours) - 1)
    i = np.minimum(v.astype(int), len(colours) - 2)
    return colours[i] + (colours[i + 1] - colours[i]) * (v - i)[..., None]


def wheel(colours, v): return ramp(np.vstack([colours, colours[:1]]), v % 1)


def rand(*cells):
    h = np.zeros(np.broadcast(*cells).shape, np.int64)
    for c, k in zip(cells, (374761393, 668265263, 2147483647 // 7)): h = (h + c.astype(np.int64) * k) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535


def smooth(y, z):
    """Value noise, 0 to 1, one bump a unit."""
    a, b = np.floor(y), np.floor(z)
    f, g = (np.array(3 * k * k - 2 * k ** 3) for k in (y - a, z - b))
    return (rand(a, b) * (1 - f) + rand(a + 1, b) * f) * (1 - g) + (rand(a, b + 1) * (1 - f) + rand(a + 1, b + 1) * f) * g


def turned(p, e, back=False):
    """Points on the element as they are after its rotation, or back again."""
    if "rotation" not in e: return p
    k = next(i for i in range(3) if e["rotation"][i])
    i, j = (k + 1) % 3, (k + 2) % 3
    a = np.radians(e["rotation"][k]) * (-1 if back else 1)
    d = p - e["origin"]
    q = d.copy()
    q[..., i], q[..., j] = d[..., i] * np.cos(a) - d[..., j] * np.sin(a), d[..., i] * np.sin(a) + d[..., j] * np.cos(a)
    return q + e["origin"]


SIDES = {"east": (2, 1, 0, 1), "west": (2, 1, 0, 0), "south": (0, 1, 2, 1), "north": (0, 1, 2, 0), "up": (0, 2, 1, 1), "down": (0, 2, 1, 0)}  # axis across, axis down, axis facing, at its far end
FLIP = {"east": (1, 1), "west": (0, 1), "south": (0, 1), "north": (1, 1), "up": (0, 0), "down": (0, 1)}  # whether the picture runs against the axis


def texels(e, side, w, h):
    """The place on the element of each pixel of a w by h picture of that side."""
    u, v, n, far = SIDES[side]
    a, b = np.array(e["from"], float), np.array(e["to"], float)
    x, y = np.meshgrid((np.arange(w) + 0.5) / w, (np.arange(h) + 0.5) / h)
    if FLIP[side][0]: x = 1 - x
    if FLIP[side][1]: y = 1 - y
    p = np.zeros((h, w, 3))
    p[..., u], p[..., v], p[..., n] = a[u] + x * (b - a)[u], a[v] + y * (b - a)[v], (b if far else a)[n]
    return p


def light(e, p, side):
    """Painted light from above and the front: -1 to 1 over the face, plus the side's own brightness."""
    a, b = np.array(e["from"], float), np.array(e["to"], float)
    k = (p - (a + b) / 2) / np.maximum((b - a) / 2, 0.01)
    if side in ("east", "west"): return 0.55 * k[..., 1] - 0.45 * k[..., 2]
    return np.full(p.shape[:2], {"up": 0.9, "down": -0.9, "north": 0.35, "south": -0.35}[side]) + 0.2 * k[..., 1] * (side in ("north", "south"))


def rim(w, h):
    """1 on the top and left pixels of a face, -1 on the bottom and right ones."""
    r = np.zeros((h, w))
    if h > 3: r[-1], r[0] = -1, 1
    if w > 3: r[:, -1] = np.minimum(r[:, -1], -0.6); r[:, 0] = np.maximum(r[:, 0], 0.7)
    return r


def paint(e, side, w, h, t, centre):
    """The colours of one face at time t (0 to 1, where 1 is 0 again)."""
    kind, p = e["name"].split("_")[0], texels(e, side, w, h)
    at = turned(p, e)
    y, z, lit, edge = at[..., 1], at[..., 2], light(e, p, side), rim(w, h)
    grain = rand(np.floor(y * PPU), np.floor(z * PPU), np.floor(at[..., 0] * PPU)) - 0.5
    if kind in RAMPS:
        if kind == "wood": v = 0.42 + 0.17 * lit + 0.12 * edge + 0.5 * (smooth(y * 0.35 + 3, z * 2.6 + at[..., 0] * 2.6) - 0.5) + 0.08 * grain  # long grain
        else: v = 0.45 + 0.15 * lit + 0.22 * np.where((y + (z - 8) * 0.5) % 1.25 < 0.4, -1, 0.3) + 0.08 * grain  # a strap wound around
        cold = np.clip((y - centre[0] + 8) / 7, 0, 1) * 0.75 * (smooth(y * 1.3 + 5, z * 1.6 + at[..., 0]) > 1.02 - 0.62 * np.clip((y - centre[0] + 8) / 7, 0, 1))  # rime, thicker towards the ice
        return ramp(RAMPS[kind], v) * (1 - cold[..., None]) + ramp(RIME, 0.5 + 0.4 * lit + grain) * cold[..., None]

    r = np.hypot(y - centre[0], z - centre[1])
    wave = r / 8.5 - t + 0.35 * smooth(y * 0.45, z * 0.45 + 7)
    pulse = (0.5 + 0.5 * np.cos(2 * np.pi * wave)) ** 2.2
    glow = wheel(AURA, r / 15 - t + 0.25 * smooth(y * 0.3 + 3, z * 0.3))
    layer = e["name"].split("_")[1]
    plane = rand(np.floor((y + z * 0.8) / 1.5), np.floor((y - z * 1.3) / 2.3)) - 0.5  # flat faces inside the crystal
    v = {"e": 0.78, "m": 0.52, "c": 0.3}[layer] + 0.13 * lit + 0.22 * plane + 0.14 * edge
    crack = np.abs(smooth(y * 0.8 + 11, z * 1.3 + 2) - 0.5) < 0.035
    v = np.round((v + 0.22 * crack) * 14) / 14
    mix = {"e": 0.5, "m": 0.82, "c": 0.95}[layer] * pulse
    c = ramp(ICE, v)
    c = c + (glow * (0.72 + 0.4 * v[..., None]) - c) * mix[..., None]
    sweep = np.exp(-((((y - 0.6 * z) / 26 - t) % 1 - 0.5) / 0.03) ** 2)  # one glint a round
    star = (rand(np.floor(y * PPU) + 91, np.floor(z * PPU), np.floor(at[..., 0])) > 0.982) * np.maximum(0, np.cos(2 * np.pi * (t - rand(np.floor(y * PPU), np.floor(z * PPU) + 37)))) ** 8
    return c + (255 - c) * np.clip(0.6 * sweep + star, 0, 1)[..., None]


def distance(y, z, ops, flat):
    """How far each point is from the ice, seen from the flat side, or from the front when flat is false."""
    best = np.full(y.shape, 99.0)
    for e in ops:
        if not e["name"].startswith("ice"): continue
        a, b = e["from"], e["to"]
        if flat: q = turned(np.stack([np.full(y.shape, 8.0), y, z], -1), e, True)
        else:
            if "rotation" in e: continue
            q = np.stack([z, y, np.full(y.shape, 8.0)], -1)
        k = 2 if flat else 0
        dy, dz = np.maximum(np.maximum(a[1] - q[..., 1], q[..., 1] - b[1]), 0), np.maximum(np.maximum(a[k] - q[..., k], q[..., k] - b[k]), 0)
        best = np.minimum(best, np.hypot(dy, dz))
    return best


def haze(e, side, w, h, t, centre, ops):
    """The see-through aura: strongest at the ice, licking outwards like a cold flame."""
    p = texels(e, side, w, h)
    flat = side in ("east", "west")
    y, z = p[..., 1], p[..., 2 if flat else 0]
    d = distance(y, z, ops, flat)
    r = np.hypot(y - centre[0], z - centre[1])
    a = 2 * np.pi * t
    flick = 0.5 + 0.25 * np.sin(1.5 * y + 1.1 * z - a * 2 + 3 * smooth(y * 0.5, z * 0.5)) + 0.25 * np.sin(0.9 * y - 1.4 * z - a + 2)
    reach = (1.2 + 1.5 * flick) * (1 if flat else 0.75)
    v = np.clip(1 - d / reach, 0, 1) ** 1.3 * (0.6 + 0.4 * np.cos(2 * np.pi * (r / 8.5 - t)))
    alpha = np.round(v * 9) / 9 * 190
    colour = wheel(AURA, r / 15 - t + 0.06) * 0.8 + 51
    return np.dstack([colour, np.where(alpha < 30, 0, alpha)])


def aura(ops, cross):
    ice = [e for e in ops if e["name"].startswith("ice")]
    pts = np.array([turned(np.array([8, e[a][1], e[b][2]], float), e) for e in ice for a in ("from", "to") for b in ("from", "to")])
    lo, hi = np.floor(pts.min(0) - 2.5), np.ceil(pts.max(0) + 2.5)
    out = [cube("aura", [7.99, lo[1], lo[2]], [8.01, hi[1], hi[2]])]
    return out + ([cube("aura", [4.5, lo[1], 7.99], [11.5, hi[1], 8.01])] if cross else [])


def pack(jobs):
    """The smallest sheet for the faces (element, side, width, height), sorted in place, and where each one goes."""
    jobs.sort(key=lambda j: (-j[3], -j[2]))
    for W, H in ((64, 64), (128, 64), (128, 128), (256, 128), (256, 256)):
        x = y = row = 0
        spots = []
        for *_, w, h in jobs:
            if x + w + 2 > W: x, y, row = 0, y + row, 0
            spots.append((x + 1, y + 1)); x += w + 2; row = max(row, h + 2)
        if y + row <= H and max(j[2] for j in jobs) + 2 <= W: return W, H, spots
    raise ValueError("the faces do not fit on one sheet")


def build(name):
    make, centre, cross, low = TOOLS[name]
    solid = make()
    ops = solid + aura(solid, cross)
    sheets = {False: [], True: []}  # still and moving faces: (element, side, width, height)
    for e in ops:
        size = np.array(e["to"], float) - e["from"]
        for side in (("west",) if size[0] < 0.1 else ("south",) if size[2] < 0.1 else ("west", "south", "up", "down")):  # east and north reuse west and south, mirrored
            u, v = SIDES[side][:2]
            sheets[e["name"].startswith(MOVING)].append((e, side, max(1, round(size[u] * PPU)), max(1, round(size[v] * PPU))))
            if not e["name"].startswith("ice") or side != "south": continue
            e["split"] = True  # the front and back edge of the ice differ, as the light runs outwards
            sheets[True].append((e, "north", *sheets[True][-1][2:]))
    faces, textures = {}, {}
    for moving, jobs in sheets.items():
        W, H, spots = pack(jobs)
        film = np.zeros((FRAMES if moving else 1, H, W, 4))
        for (e, side, w, h), (x, y) in zip(jobs, spots):
            for f in range(len(film)):
                t = f / FRAMES
                patch = haze(e, side, w, h, t, centre, solid) if e["name"] == "aura" else np.dstack([paint(e, side, w, h, t, centre), np.full((h, w), 255)])
                film[f, y - 1:y + h + 1, x - 1:x + w + 1] = np.pad(patch, ((1, 1), (1, 1), (0, 0)), "edge")  # the margin repeats the edge, so neighbours never bleed in
            uv = [x * 16 / W, y * 16 / H, (x + w) * 16 / W, (y + h) * 16 / H]
            got = faces.setdefault(id(e), {})
            got[side] = {"uv": [round(k, 4) for k in uv], "texture": "#ice" if moving else "#0"}
            other = {"west": "east", "south": "north"}.get(side)
            if other and not (side == "south" and e.get("split")): got[other] = got[side] | {"uv": [got[side]["uv"][k] for k in (2, 1, 0, 3)]}
        textures[moving] = np.clip(np.round(film), 0, 255).astype(np.uint8)

    def lowered(p): return [round(p[0], 3), round(p[1] - low, 3), round(p[2], 3)]
    els = []
    for e in ops:
        kind = e["name"].split("_")[0]
        el = {"name": e["name"], "from": lowered(e["from"]), "to": lowered(e["to"]), "faces": faces[id(e)]}
        assert all(-16 <= v <= 32 for v in el["from"] + el["to"]), el
        if "rotation" in e: el["rotation"] = {"angle": e["rotation"][0], "axis": "x", "origin": lowered(e["origin"])}
        if kind in MOVING: el |= {"shade": False, "light_emission": 10 if kind == "ice" else 15}
        els.append(el)

    def lifted(rot, pos, scale):
        a = np.radians(rot[0])  # every pose that needs it only tips around x
        return [pos[0], round(pos[1] + low * scale * np.cos(a), 3), round(pos[2] + low * scale * np.sin(a), 3)]
    def slot(rot, pos, scale): return {"rotation": rot, "translation": pos, "scale": [scale] * 3}
    third, first = (0.85, 0.63) if name.endswith("_sword") else (0.75, 0.56)
    icon = [90, 45, -90]
    pos, scale = fit([e | {k: lowered(e[k]) for k in ("from", "to", "origin") if k in e} for e in solid], icon, 16)
    display = {f"{p}_{s}": slot(v[0], lifted(*v), v[2]) for s in ("righthand", "lefthand") for p, v in (("thirdperson", ([-10, 0, 0], [0, -1.25, 1.25], third)), ("firstperson", ([20, 0, 0], [1.13, -0.9, -0.35], first)))}
    display |= {s: slot(icon, pos, scale) for s in ("gui", "fixed")} | {"ground": slot([0, 0, 0], lifted([0, 0, 0], [0, 0, 0], 0.4), 0.4)}

    key = f"xmaslegacy/equipment/{name}"
    model = {"gui_light": "front", "textures": {"0": key, "ice": key + "_ice", "particle": key}, "elements": els, "display": display}
    (PACK / f"models/{key}.json").write_text(json.dumps(model), encoding="utf-8")
    Image.fromarray(textures[False][0]).save(PACK / f"textures/{key}.png", optimize=True)
    film = textures[True]
    Image.fromarray(film.reshape(-1, *film.shape[2:])).save(PACK / f"textures/{key}_ice.png", optimize=True)
    (PACK / f"textures/{key}_ice.png.mcmeta").write_text(json.dumps({"animation": {"frametime": TICKS, "interpolate": True, "width": film.shape[2], "height": film.shape[1]}}), encoding="utf-8")
    print(name, len(els), "cubes, sheets", textures[False].shape[1:3], film.shape[1:3])
    return model, textures


# ---- preview ----
def film_of(model, textures, turn=(12, -62), size=420, unit=10.5, middle=(8, 16, 6.5)):
    """The tool as frames, seen turned by (pitch, yaw) without perspective."""
    rx, ry = np.radians(turn)
    rot = np.array([[1, 0, 0], [0, np.cos(rx), -np.sin(rx)], [0, np.sin(rx), np.cos(rx)]]) @ np.array([[np.cos(ry), 0, np.sin(ry)], [0, 1, 0], [-np.sin(ry), 0, np.cos(ry)]])
    ys, xs = np.mgrid[0:size, 0:size]
    start = np.stack([(xs - size / 2) / unit, (size / 2 - ys) / unit, np.full(xs.shape, 60.0)], -1) @ rot + middle
    ray = np.array([0, 0, -1.0]) @ rot
    best, pick = np.full(xs.shape, np.inf), np.zeros((size, size, 4), int)  # sheet (1 still, 2 moving), x, y, brightness
    veils = []
    for e in model["elements"]:
        old = {"rotation": [e["rotation"]["angle"] * (e["rotation"]["axis"] == k) for k in "xyz"], "origin": e["rotation"]["origin"]} if "rotation" in e else {}
        s, d = turned(start, old, True), turned(ray + np.array(old.get("origin", [0, 0, 0])), old, True) - np.array(old.get("origin", [0, 0, 0]))
        for side, f in e["faces"].items():
            u, v, n, far = SIDES[side]
            if d[n] * (1 if far else -1) >= -1e-6: continue
            t = (e["to" if far else "from"][n] - s[..., n]) / d[n]
            p = s + t[..., None] * d
            a, b = ((p[..., k] - e["from"][k]) / (e["to"][k] - e["from"][k]) for k in (u, v))
            a, b = 1 - a if FLIP[side][0] else a, 1 - b if FLIP[side][1] else b
            hit = (a >= 0) & (a < 1) & (b >= 0) & (b < 1)
            moving = f["texture"] == "#ice"
            H, W = textures[moving].shape[1:3]
            q = f["uv"]
            tx, ty = (np.clip(np.floor((q[i] + k * (q[i + 2] - q[i])) / 16 * m + 1e-6).astype(int), 0, m - 1) for i, k, m in ((0, a, W), (1, b, H)))
            lit = 100 if e.get("shade") is False else {1: 100 if far else 60, 2: 85, 0: 92}[n]
            if e["name"].startswith("aura"): veils.append((t, hit, tx, ty)); continue
            hit &= t < best
            best[hit] = t[hit]
            pick[hit] = np.stack([np.full(tx.shape, 1 + moving), tx, ty, np.full(tx.shape, lit)], -1)[hit]
    back = np.linspace((46, 52, 70), (24, 26, 38), size)[:, None].repeat(size, 1)
    out = []
    for f in range(FRAMES):
        im = back.copy()
        for sheet in (1, 2):
            m = pick[..., 0] == sheet
            im[m] = textures[sheet == 2][f if sheet == 2 else 0][pick[m][:, 2], pick[m][:, 1], :3] * pick[m][:, 3:] / 100
        for t, hit, tx, ty in veils:
            m = hit & (t < best)
            c = textures[True][f][ty[m], tx[m]].astype(float)
            im[m] += (c[:, :3] - im[m]) * c[:, 3:] / 255
        out.append(im.astype(np.uint8))
    return out


def flickers(ops):
    """Pairs of flat sides in one plane that overlap where they can be seen."""
    ops = [e for e in ops if e["name"] != "aura"]
    bad = []
    for i, a in enumerate(ops):
        y, z = np.meshgrid(*(np.linspace(a["from"][k], a["to"][k], 14)[1:-1] for k in (1, 2)))
        p = turned(np.stack([np.full(y.shape, 8.0), y, z], -1), a)
        def over(b):
            q = turned(p, b, True)
            return np.all([(q[..., k] > b["from"][k] + 0.01) & (q[..., k] < b["to"][k] - 0.01) for k in (1, 2)], 0)
        near = [b for b in ops[i + 1:] if abs(b["to"][0] - a["to"][0]) < 0.004]
        seen = np.ones(y.shape, bool)
        for b in ops:
            if near and b["to"][0] > a["to"][0] + 0.004: seen &= ~over(b)
        bad += [(a["name"], b["name"], round(a["to"][0] - 8, 3), [round(float(v), 1) for v in p[over(b) & seen][0][1:]]) for b in near if (over(b) & seen).any()]
    return bad


def main(names):
    films = []
    for n in names:
        model, textures = build(n)
        for pair in flickers(TOOLS[n][0]()): print("  flickers:", *pair)
        frames = film_of(model, textures, middle=(8, 18 - TOOLS[n][3], 6.5))
        Image.fromarray(frames[0]).save(HERE / f"{n}_preview.png")
        films.append(np.array(frames))
    if names == list(TOOLS):
        strip = np.concatenate(films, axis=2)
        shots = [Image.fromarray(f) for f in strip]
        shots[0].save(HERE / "preview_frost.webp", save_all=True, append_images=shots[1:], duration=TICKS * 50, loop=0, quality=88)
        shots[0].save(HERE / "preview_frost.png")


if __name__ == "__main__":
    main(sys.argv[1:] or list(TOOLS))
