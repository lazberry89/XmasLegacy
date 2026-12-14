"""The top ice cosmetics, the horns, the rose and the crown, in the style of the frost tools (../equipment/frost.py):
light runs through the ice, and cold mist sinks from it. One animated sheet holds every face.
Usage: python frost_set.py [id ...]"""
import json, sys
from pathlib import Path

import numpy as np
from PIL import Image

HERE = Path(__file__).parent
sys.path.insert(0, str(HERE / "../equipment"))
from frost import AURA, FLIP, FRAMES, ICE, RIME, SIDES, TICKS, film_of, light, pack, ramp, rand, rgb, rim, smooth, texels, turned, wheel
from build import PACK, cube, fit

FUR = rgb("#56637a", "#8593a6", "#a5b1c0", "#c5ced9", "#e6ebf1")
SILVER, SNOW = rgb("#414d60", "#6d7c92", "#9cadc2", "#ccd9e6", "#f4f9fd"), rgb("#b4c9df", "#dbe7f2", "#ffffff")
GREEN = rgb("#0b2a30", "#15464a", "#24676a", "#3f8f8d", "#7cc4c0")


def mirror(op):
    a, b = op["from"], op["to"]
    return op | {"from": [16 - b[0], *a[1:]], "to": [16 - a[0], *b[1:]]} | ({"rotation": [op["rotation"][0], -op["rotation"][1], -op["rotation"][2]], "origin": [16 - op["origin"][0], *op["origin"][1:]]} if "rotation" in op else {})


def twins(ops):
    """The left side: it shows the pictures of the right one, mirrored."""
    return [mirror(op) | {"twin": id(op)} for op in ops]


# ---- shapes ----
def icicle_horns():
    """Plain ice horns on a fur headband: out, up, in, and a tip that turns up again."""
    x, y = 11.6, 10.6
    side = []
    for i, (angle, length, w, z) in enumerate(((22.5, 3.4, 3.52, 8.3), (45, 2.5, 3.12, 8.72), (67.5, 2.6, 2.75, 9), (90, 2.6, 2.32, 9.12), (112.5, 2.5, 1.88, 9.02), (112.5, 2, 1.48, 8.85), (90, 1.9, 1.06, 8.68), (67.5, 1.6, 0.64, 8.6))):
        flat = angle <= 45  # lies along x, the others stand along y; a cube may turn 45 degrees at most
        def piece(name, a, b, across, deep):
            lo, hi = (x + a, y - across / 2), (x + b, y + across / 2)
            if not flat: lo, hi = (x - across / 2, y + a), (x + across / 2, y + b)
            return cube(name, [*lo, z - deep / 2], [*hi, z + deep / 2], angle - (0 if flat else 90), [x, y, z])
        side += [piece("ice_m", -w * 0.2, length + w * 0.12, w, w * 0.68), piece("ice_c", -w * 0.22, length + w * 0.1, w * 0.66, w)]
        if i < 5: side.append(piece("ice_e", length * 0.42, length * 0.42 + 0.55, w * 1.09, w * 0.8))  # growth rings
        x, y = x + length * np.cos(np.radians(angle)), y + length * np.sin(np.radians(angle))
    side += [
        cube("ice_c", [11.4, 8.7, 6.3], [12.9, 12.4, 10.4]), cube("ice_m", [10.2, 11.6, 6.8], [12.6, 13, 9.9]),  # the crust at the root
        cube("ice_e", [10.9, 12.2, 6.1], [11.9, 14.9, 7.1], -22.5, [11.4, 12.2, 6.6]), cube("ice_m", [10.8, 12.3, 9.4], [11.7, 14.1, 10.3], -22.5, [11.2, 12.2, 9.8]),
        cube("ice_m", [12.6, 7.4, 7.2], [13.4, 9.8, 8]), cube("ice_e", [12.75, 6.1, 7.35], [13.25, 7.6, 7.85]), cube("ice_m", [14.2, 9.2, 8.6], [14.9, 11.2, 9.3]), cube("ice_e", [14.35, 8.2, 8.75], [14.75, 9.4, 9.15]),
    ]
    band = [  # a ring, so the hair shows on top
        *(cube("fur", [2.95, 9.7, z], [13.05, 11.8, z + 0.9]) for z in (2.95, 12.15)), *(cube("fur", [x, 9.72, 3.5], [x + 0.9, 11.78, 12.5]) for x in (2.97, 12.13)),
        cube("fur", [4.6, 9.45, 2.7], [11.4, 12.05, 3.8]), cube("fur", [5.2, 9.5, 12.2], [10.8, 12, 13.3]),  # thicker at the front and the back
        cube("ice_c", [7, 9.75, 2.25], [9, 11.75, 3.2], 45, [8, 10.75, 2.7]), cube("ice_e", [7.4, 10.15, 2.05], [8.6, 11.35, 3.1], 45, [8, 10.75, 2.7]),
    ]
    rime = cube("aura_rime", [3.4, 5.5, 3.4], [12.6, 12.6, 12.6])  # frost creeping over the head
    mist = [cube("aura", [-6, 3, 8.49], [22, 27, 8.51]), cube("aura", [14.99, 3, 2], [15.01, 27, 15])]
    return [*side, *twins(side), *band], [rime, *mist, *twins(mist[1:])]


def petal(ring, r, w, h, tilt, flare=0.0, y=17.0):
    """Four petals around the middle. Tilted ones stand to the four sides; the others stand at the corners and step outwards,
    as a cube cannot turn around two axes."""
    out = []
    tone = (-0.2, -0.12, -0.06, 0)[ring - 1]
    for q, (axis, s) in enumerate((("x", -1), ("x", 1), ("z", -1), ("z", 1))):
        for j, (name, half, lo, hi, t) in enumerate((("ice_c", 0.34, -0.3, 0.4, 0.3), ("ice_m", 0.5, 0.32, 0.8, 0.25), ("ice_e", 0.37, 0.76, 1, 0.2), ("ice_e", 0.22, 0.97, 1.1, 0.15))):
            e = 0.01 * ring + 0.02 * (axis == "z")
            m = r + flare * j + (0.12 * j if tilt else 0)
            a, b = [8 - w * half, y + h * lo + e, 8 + s * m - t], [8 + w * half, y + h * hi + e, 8 + s * m + t]
            shade = {"tone": tone + (-0.06, -0.12, 0, 0.12)[j]}
            if axis == "z": a, b = [a[2], a[1], a[0]], [b[2], b[1], b[0]]
            if tilt: out.append(cube(name, a, b, tilt * s * (1 if axis == "x" else -1), [8, y, 8 + s * r] if axis == "x" else [8 + s * r, y, 8], axis) | shade)
            else: out.append(cube(name, a, b, 45, [8, 8, 8], "y") | shade)
    return out


def frozen_rose():
    T = 17
    bud = [cube("ice_e", [7.2, T, 7.2], [8.8, T + 5.5, 8.8], 22.5, [8, T, 8], "y")]
    for k, (a, b) in enumerate((((6.7, 6.35), (8.9, 6.85)), ((9.15, 6.7), (9.65, 8.9)), ((7.1, 9.15), (9.3, 9.65)), ((6.35, 7.1), (6.85, 9.3)))):  # wound like a pinwheel
        dx, dz = (0.05, 0.3) if k % 2 else (0.3, 0.05)
        bud += [cube("ice_m", [a[0], T, a[1]], [b[0], T + 4.6 + 0.2 * k, b[1]]) | {"tone": -0.28}, cube("ice_e", [a[0] + dx, T + 4.5 + 0.2 * k, a[1] + dz], [b[0] - dx, T + 5.2 + 0.2 * k, b[1] - dz])]
    leaf = [cube("leaf", [8.3, 10.7, 7.3], [10, 11.1, 8.7], 22.5, [8.4, 11, 8]), cube("leaf", [9.8, 10.72, 6.6], [12.6, 11.12, 9.4], 22.5, [8.4, 11, 8]), cube("leaf", [12.4, 10.71, 7.1], [13.7, 11.11, 8.9], 22.5, [8.4, 11, 8]), cube("ice_e", [13.5, 10.74, 7.6], [14.7, 11.08, 8.4], 22.5, [8.4, 11, 8])]
    low = [mirror(c) | {"from": mirror(c)["from"], "to": mirror(c)["to"]} for c in leaf]
    for c in low:
        for k in ("from", "to", "origin"): c[k] = [c[k][0], round(c[k][1] - 3.2, 3), c[k][2]]
    return [
        cube("stem", [7.45, -1, 7.45], [8.55, T - 0.4, 8.55]), cube("stem", [6.7, T - 1.5, 6.7], [9.3, T - 0.3, 9.3]), cube("stem", [6.2, T - 0.9, 7.2], [9.8, T - 0.1, 8.8]), cube("stem", [7.2, T - 0.92, 6.2], [8.8, T - 0.12, 9.8]),
        *bud, *petal(1, 2, 3.4, 4.9, 22.5), *petal(2, 2.5, 3.7, 4.3, 0, 0.55), *petal(3, 2.7, 4.7, 4.6, 45), *petal(4, 3.7, 4.2, 2.6, 0, 0.75, T + 0.1),
        *leaf, *low,
        cube("ice_m", [7.3, 11.9, 7.35], [8.1, 15.6, 8.2]), cube("ice_e", [7.95, 13.2, 7.9], [8.7, 15.8, 8.7]), cube("ice_m", [8, 4.2, 7.3], [8.7, 7.1, 8.1]),  # ice on the stem
        cube("ice_e", [8.4, 5, 7.7], [9.7, 5.6, 8.3], 22.5, [8.5, 5.3, 8]), cube("ice_e", [6.3, 2.5, 7.7], [7.6, 3.1, 8.3], -22.5, [7.5, 2.8, 8]),
        cube("ice_m", [11.3, 9.9, 8], [11.9, 12.2, 8.6]), cube("ice_e", [11.45, 9.1, 8.15], [11.75, 10.1, 8.45]), cube("ice_m", [4.6, 7.2, 7.5], [5.1, 9, 8]),
    ], [cube("aura", [-1, 3, 7.99], [17, 26, 8.01]), cube("aura", [7.99, 3, -1], [8.01, 26, 17]), cube("aura", [-1, 3, 7.98], [17, 26, 8.02], 45, [8, 8, 8], "y"), cube("aura", [7.98, 3, -1], [8.02, 26, 17], 45, [8, 8, 8], "y")]


def crystal(side, at, w, h, i):
    """A spike of ice in the band, w wide and h high: leaning outwards at a side, upright at a corner. i keeps its planes apart from the others'."""
    out = []
    for name, half, lo, hi, t, tone in (("ice_m", 0.5, -0.5, 0.58, 0.5, -0.1), ("ice_c", 0.3, -0.75, 0.5, 0.78, 0), ("ice_m", 0.38, 0.54, 0.76, 0.42, 0.02), ("ice_e", 0.25, 0.73, 0.91, 0.32, -0.02), ("ice_e", 0.12, 0.89, 1.04, 0.2, 0.15)):
        lo, hi, t = 12 + (lo if lo < 0 else h * lo) + 0.011 * i, 12 + h * hi + 0.011 * i, t + 0.007 * i
        m = {"front": 3.1, "back": 12.9, "east": 12.9, "front_corner": 1.75, "back_corner": 14.25}[side]
        a, b = [at - w * half, lo, m - t], [at + w * half, hi, m + t]
        if side == "east": out.append(cube(name, a[::-1], b[::-1], -22.5, [m, 12, at]) | {"tone": tone})
        elif "corner" in side: out.append(cube(name, a, b, -45 if side[0] == "f" else 45, [8, 8, 8], "y") | {"tone": tone})
        else: out.append(cube(name, a, b, -22.5 if side == "front" else 22.5, [at, 12, m], "x") | {"tone": tone})
    return out


def ice_crown():
    """Ice crystals grown around a frosted silver band, tallest at the front."""
    half = [c for i, k in enumerate((("front", 10.8, 1.6, 4.4), ("front_corner", 8, 2.2, 7.8), ("east", 5.9, 1.5, 3.4), ("east", 8.2, 2.3, 6.4), ("east", 10.5, 1.4, 3.1), ("back_corner", 8, 2, 5.6), ("back", 10.4, 1.5, 3))) for c in crystal(*k, i)]
    half += [
        cube("silver", [12.4, 9.9, 3.6], [13.3, 12.2, 12.4]), cube("silver", [12.3, 9.6, 2.5], [13.5, 10.3, 13.5]), cube("silver", [12.32, 11.75, 2.52], [13.48, 12.4, 13.48]),  # the band and its two rims
        cube("snow", [9.3, 12.1, 2.35], [12.2, 12.75, 3.75]), cube("snow", [9.8, 12.5, 2.6], [11.4, 13.1, 3.6]), cube("snow", [12.15, 12.15, 9.2], [13.65, 12.8, 12.3]), cube("snow", [12.3, 12.6, 9.9], [13.5, 13.15, 11.4]),  # settled between the crystals
        cube("ice_m", [12.9, 8.1, 6.2], [13.6, 10.1, 6.95]), cube("ice_e", [13.05, 7.1, 6.4], [13.45, 8.3, 6.8]), cube("ice_m", [12.95, 8.8, 7.3], [13.55, 10.05, 7.9]), cube("ice_m", [9.9, 8, 12.95], [10.6, 10.1, 13.65]), cube("ice_e", [10.05, 7, 13.1], [10.45, 8.2, 13.5]),
        cube("ice_e", [11.75, 8.9, 2.4], [12.4, 10.1, 3.05]),  # short at the front, to keep the face clear
    ]
    middle = [
        *crystal("front", 8, 2.9, 11, 7), *crystal("back", 8, 2.3, 5.6, 8),
        *(cube("silver", [2.7, 9.91, z], [13.3, 12.19, z + 0.9]) for z in (2.7, 12.4)), *(cube("silver", [2.56, y + 0.01, z], [13.44, y + h, z + 1.1]) for z in (2.48, 12.42) for y, h in ((9.6, 0.69), (11.76, 0.63))),
        cube("ice_c", [6.9, 10, 1.9], [9.1, 12.2, 3], 45, [8, 11.1, 2.4]), cube("ice_e", [7.35, 10.45, 1.7], [8.65, 11.75, 2.9], 45, [8, 11.1, 2.4]),
    ]
    corner = cube("aura", [-3, 3, 7.98], [19, 25, 8.02], 45, [8, 8, 8], "y")
    return [*middle, *half, *twins(half)], [cube("aura", [-3, 3, 7.99], [19, 25, 8.01]), cube("aura", [7.99, 3, -3], [8.01, 25, 19]), corner, *twins([corner])]


# where the light starts, the mist comes from, how wide it is and how fast the glow fades, the poses of the hand slots, and how the preview looks at it
ITEMS = {
    "icicle_horns": (icicle_horns, (12, 11, 8.4), (14.5, 15, 8.4, 4.8, 0), [20, -155, 0], [0, 180, 0], ([75, 45, 0], [0, 2.5, 1.5], 0.3), ([0, 120, 0], [0, 0, 0], 0.3), (8, 14.5, 8)),
    "ice_crown": (ice_crown, (8, 11, 2.4), (8, 14, 8, 8.5, 0), [20, -155, 0], [0, 180, 0], ([75, 45, 0], [0, 2.5, 1.5], 0.3), ([0, 120, 0], [0, 0, 0], 0.3), (8, 13.5, 8)),
    "frozen_rose": (frozen_rose, (8, 18, 8), (8, 17, 8, 5.4, 1 / 8), [15, -110, 0], [0, 90, 0], ([15, 0, 0], [0, -1, 0.5], 0.8), ([10, 70, 0], [1, 0.5, 0.5], 0.5), (8, 12, 8)),
}


# ---- painting ----
def paint(e, side, w, h, t, centre, ppu):
    p = texels(e, side, w, h)
    at = turned(p, e)
    x, y, z = 8 + np.abs(at[..., 0] - 8) if centre[0] != 8 else at[..., 0], at[..., 1], at[..., 2]  # both horns alike
    s = 0.8 * z + 0.6 * x
    lit = light(e, p, side) if side in ("up", "down") else 0.6 * (p[..., 1] - e["from"][1]) / (e["to"][1] - e["from"][1]) - 0.3 + {"north": 0.2, "south": -0.1, "east": 0.05, "west": 0.05}[side]
    cell = [np.floor(k * ppu) for k in (y, z, x)]
    grain, edge, r = rand(*cell) - 0.5, rim(w, h), np.sqrt((x - centre[0]) ** 2 + (y - centre[1]) ** 2 + (z - centre[2]) ** 2)
    kind, *layer = e["name"].split("_")
    if kind != "ice":
        if kind == "stem": v, cold = 0.36 + 0.2 * lit + 0.12 * edge + 0.4 * (smooth(y * 0.4, s * 3) - 0.5) + 0.08 * grain, np.clip((y - 5) / 11, 0.12, 0.85)
        elif kind == "silver": v, cold = 0.46 + 0.3 * lit + 0.2 * edge + 0.25 * (smooth(y * 2, s * 0.7) - 0.5) + 0.1 * grain, np.clip((y - 9.6) / 3.6, 0.1, 0.75)
        elif kind == "snow": v, cold = 0.6 + 0.35 * lit + 0.25 * grain, np.zeros(y.shape)
        elif kind == "fur": v, cold = 0.52 + 0.3 * lit + 0.1 * edge + 0.5 * (smooth(y * 0.9 + 4, (x + z) * 2.4) - 0.5) + 0.22 * grain, np.clip(1.1 - r / 5, 0, 0.9)  # short strands, frozen near the horns
        else:
            vein = np.minimum(np.abs(z - 8), np.abs((np.abs(z - 8) + x * 0.8) % 1.3 - 0.65) + 0.08) < 0.17
            v, cold = 0.5 + 0.15 * lit - 0.2 * vein + 0.1 * grain, np.clip(np.abs(z - 8) / 1.9, 0.2, 0.9)
        cold = 0.85 * (smooth(y * 1.3 + 5, s * 1.7) > 1.05 - 0.75 * cold)
        return ramp({"fur": FUR, "silver": SILVER, "snow": SNOW}.get(kind, GREEN), v) * (1 - cold[..., None]) + ramp(RIME, 0.5 + 0.4 * lit + grain) * cold[..., None]
    pulse = (0.5 + 0.5 * np.cos(2 * np.pi * (r / 8.5 - t + 0.35 * smooth(y * 0.45, s * 0.45 + 7)))) ** 2.2
    glow = wheel(AURA, r / 15 - t + 0.25 * smooth(y * 0.3 + 3, s * 0.3))
    plane = rand(np.floor((y + s * 0.8) / 1.5), np.floor((y - s * 1.3) / 2.3)) - 0.5
    v = {"e": 0.8, "m": 0.54, "c": 0.32}[layer[0]] + 0.2 * lit + 0.2 * plane + 0.14 * edge + 0.22 * (np.abs(smooth(y * 0.8 + 11, s * 1.3 + 2) - 0.5) < 0.035)
    v = np.round((v + e.get("tone", 0) + (0.22 * lit if "tone" in e else 0)) * 14) / 14
    c = ramp(ICE, v)
    c = c + (glow * (0.72 + 0.4 * v[..., None]) - c) * ({"e": 0.4, "m": 0.75, "c": 0.9}[layer[0]] * pulse)[..., None]
    sweep = np.exp(-((((y - 0.6 * s) / 26 - t) % 1 - 0.5) / 0.03) ** 2)
    star = (rand(cell[0] + 91, cell[1], cell[2]) > 0.985) * np.maximum(0, np.cos(2 * np.pi * (t - rand(cell[0], cell[1] + 37, cell[2])))) ** 8
    return c + (255 - c) * np.clip(0.6 * sweep + star, 0, 1)[..., None]


def rime(e, side, w, h, t, centre):
    """Frost on the skin around the root of each horn, thinning out in feathers."""
    p = texels(e, side, w, h)
    x, y, z = 8 + np.abs(p[..., 0] - 8), p[..., 1], p[..., 2]
    r = np.sqrt((x - centre[0]) ** 2 + (y - centre[1]) ** 2 + (z - centre[2]) ** 2)
    feather = 0.8 * smooth(y * 0.9 + x * 0.5, z * 1.1 + x * 0.8) + 0.2 * smooth(y * 2.3 + x, z * 2.3 + x * 1.9)
    near = 1.12 - r / 5.6 + 0.6 * (feather - 0.5)
    shine = 0.5 + 0.5 * np.cos(2 * np.pi * (r / 8.5 - t))
    return np.dstack([ramp(RIME, 0.35 + near + 0.3 * shine), np.where(near > 0.16, np.clip(np.round(6 * near) / 6 * 300 + 60, 0, 235), 0)])


def distance(p, ice):
    """How far each point is from the nearest ice."""
    best = np.full(p.shape[:2], 99.0)
    for e in ice:
        q = turned(p, e, True)
        best = np.minimum(best, np.linalg.norm(np.maximum(np.maximum(np.array(e["from"]) - q, q - np.array(e["to"])), 0), axis=-1))
    return best


def haze(e, side, w, h, t, centre, mist, d):
    """A glow close to the ice, cold mist that sinks from it and widens, and glints of snow falling through."""
    p = turned(texels(e, side, w, h), e)
    x, y, z = p[..., 0], p[..., 1], p[..., 2]
    u = x if np.ptp(x) > 0.1 else z
    if np.ptp(x) > 0.1 and np.ptp(z) > 0.1: u = (x - 8) * 1.414 + 40
    if centre[0] != 8: x = 8 + np.abs(x - 8)
    r = np.sqrt((x - centre[0]) ** 2 + (y - centre[1]) ** 2 + (z - centre[2]) ** 2)
    a = 2 * np.pi * t
    near = np.clip(1.5 - r * mist[4], 0.35, 1)  # the rose glows, its thorns hardly
    flick = 0.5 + 0.25 * np.sin(1.5 * y + 1.1 * u - 2 * a + 3 * smooth(y * 0.5, u * 0.5)) + 0.25 * np.sin(0.9 * y - 1.4 * u - a + 2)
    halo = np.clip(1 - d / (0.9 + 1.3 * flick), 0, 1) ** 1.3 * near * (0.65 + 0.35 * np.cos(2 * np.pi * (r / 8.5 - t)))

    def puffs(k):  # noise that moved down by k rounds
        yy = y + 7 * k
        return 0.6 * smooth(yy * 0.33, u * 0.36 + 0.5 * np.sin(yy * 0.5)) + 0.4 * smooth(yy * 0.8 + 9, u * 0.75)
    noise = puffs(t) * (1 - t) + puffs(t - 1) * t  # fades into itself one round earlier, so it loops
    noise = (noise - 0.5) / np.sqrt(t * t + (1 - t) ** 2) + 0.5  # the blend is flatter in the middle
    below = mist[1] - y
    spread = mist[3] * (0.75 + 0.05 * np.clip(below, 0, 12))
    off = np.hypot(x - mist[0], z - mist[2])
    body = np.exp(-(off / spread) ** 4) * np.clip(1 + below / 5, 0, 1) * np.clip((y - 3.4) / 6, 0, 1)
    v = np.maximum(halo, 0.75 * body * np.clip((noise - 0.34) * 2.6, 0, 1))
    alpha = np.round(v * 10) / 10 * 185
    colour = wheel(AURA, r / 15 - t + 0.06) * 0.6 + 102
    cols, rows = np.arange(w), np.arange(h)
    for i in range(w * h // 260):
        k = np.array([i, int(u.min() * 10)])
        col, start, phase = (int(rand(np.array(k[0] + n), np.array(k[1]), np.array(5)) * m) for n, m in ((0, w), (300, h), (600, 1000)))
        live = (t + phase / 1000) % 1
        row = start + int(live * h * 0.3)
        if row < h and 2 < col < w - 2 and body[row, col] > 0.12:
            s = np.sin(np.pi * live)
            alpha[row, col], colour[row, col] = max(alpha[row, col], 235 * s), 245
    return np.dstack([colour, np.where(alpha < 22, 0, alpha)])


# ---- building ----
def shown(ops):
    """Pairs of cubes that share a visible plane, which would flicker."""
    bad = []
    for i, a in enumerate(ops):
        for side, (u, v, n, far) in SIDES.items():
            p = texels(a, side, 9, 9)
            at, out = turned(p, a), turned(p + np.eye(3)[n] * (0.01 if far else -0.01), a)
            hit = {}
            for j, b in enumerate(ops):
                if j == i: continue
                lo, hi = np.array(b["from"]) , np.array(b["to"])
                qi, qo = turned(at, b, True), turned(out, b, True)
                hidden = np.all((qo > lo + 1e-6) & (qo < hi - 1e-6), -1)
                at[hidden] = out[hidden] = 1e3
                for k in range(3):
                    rest = [m for m in range(3) if m != k]
                    for face, s in ((lo, -1), (hi, 1)):
                        same = (np.abs(qi[..., k] - face[k]) < 0.004) & (np.abs(qo[..., k] - qi[..., k] - 0.01 * s) < 1e-4) & np.all((qi[..., rest] > lo[rest] + 0.01) & (qi[..., rest] < hi[rest] - 0.01), -1)
                        if same.any() and j > i: hit[j] = same
            bad += [(a["name"], a["from"], b["name"], b["from"], side) for j, same in hit.items() for b in [ops[j]] if (same & (at[..., 0] < 900)).any()]
    return bad


def build(name):
    make, centre, mist, icon, wall, third, first, middle = ITEMS[name]
    solid, veils = make()
    ice = [e for e in solid if e["name"].startswith("ice")]
    jobs = []
    for e in solid + veils:
        size, veil = np.array(e["to"], float) - e["from"], e["name"] == "aura"
        ppu = 3 if veil else 4
        for side, (u, v, n, _) in SIDES.items():
            if size[n] < 0.1 or not veil: jobs.append((e, side, max(1, round(size[u] * ppu)), max(1, round(size[v] * ppu))))
    kept = {"aura": ("west", "south"), "aura_rime": ("east", "west", "up")}  # the back of the mist is its picture mirrored; no rime on the face
    jobs = [j for j in jobs if "twin" not in j[0] and j[1] in kept.get(j[0]["name"], SIDES)]
    W, H, spots = pack(jobs)
    film = np.zeros((FRAMES, H, W, 4))
    faces = {}
    for (e, side, w, h), (x, y) in zip(jobs, spots):
        d = distance(turned(texels(e, side, w, h), e), ice) if e["name"] == "aura" else None
        for f in range(FRAMES):
            t = f / FRAMES
            if d is not None: patch = haze(e, side, w, h, t, centre, mist, d)
            elif e["name"] == "aura_rime": patch = rime(e, side, w, h, t, centre)
            else: patch = np.dstack([paint(e, side, w, h, t, centre, 4), np.full((h, w), 255)])
            film[f, y - 1:y + h + 1, x - 1:x + w + 1] = np.pad(patch, ((1, 1), (1, 1), (0, 0)), "edge")
        uv = [round(k, 4) for k in (x * 16 / W, y * 16 / H, (x + w) * 16 / W, (y + h) * 16 / H)]
        got = faces.setdefault(id(e), {})
        got[side] = {"uv": uv, "texture": "#ice"}
        if d is not None: got[{"west": "east", "south": "north"}[side]] = {"uv": [uv[k] for k in (2, 1, 0, 3)], "texture": "#ice"}
    for e in solid + veils:
        if "twin" in e: faces[id(e)] = {{"east": "west", "west": "east"}.get(k, k): f | {"uv": [f["uv"][n] for n in (2, 1, 0, 3)]} for k, f in faces[e["twin"]].items()}
    film = np.clip(np.round(film), 0, 255).astype(np.uint8)

    els = []
    for e in solid + veils:
        el = {"name": e["name"], "from": [round(float(k), 3) for k in e["from"]], "to": [round(float(k), 3) for k in e["to"]], "faces": faces[id(e)]}
        assert all(-16 <= k <= 32 for k in el["from"] + el["to"]), el
        if "rotation" in e:
            k = next(i for i in range(3) if e["rotation"][i])
            el["rotation"] = {"angle": float(e["rotation"][k]), "axis": "xyz"[k], "origin": [round(float(o), 3) for o in e["origin"]]}
        if e["name"].startswith(("ice", "aura")): el |= {"shade": False, "light_emission": {"ice": 12, "aura": 15, "aura_rime": 4}[e["name"] if e["name"].startswith("aura") else "ice"]}
        els.append(el)

    def slot(rot, pos, scale): return {"rotation": rot, "translation": [float(k) for k in pos], "scale": [float(scale)] * 3}
    display = {"gui": slot(icon, *fit(solid, icon, 15)), "fixed": slot(wall, *fit(solid, wall, 15)), "head": slot([0, 0, 0], [0, 0, 0], 1.6), "ground": slot([0, 0, 0], [0, 0, 0], 0.4)}
    display |= {f"{p}_{s}": slot(*v) for s in ("righthand", "lefthand") for p, v in (("thirdperson", third), ("firstperson", first))}
    key = f"xmaslegacy/cosmetics/{name}"
    model = {"gui_light": "front", "textures": {"ice": key, "particle": key}, "elements": els, "display": display}
    (PACK / f"models/{key}.json").write_text(json.dumps(model), encoding="utf-8")
    Image.fromarray(film.reshape(-1, W, 4)).save(PACK / f"textures/{key}.png", optimize=True)
    (PACK / f"textures/{key}.png.mcmeta").write_text(json.dumps({"animation": {"frametime": TICKS, "interpolate": True, "width": W, "height": H}}), encoding="utf-8")
    for pair in shown(solid): print("  flickers:", *pair)
    print(name, len(els), "cubes, sheet", W, H)
    return model, film, middle


def preview(name, model, film, middle):
    """The head items are shown on a plain head."""
    skin = np.full((1, 1, 1, 4), (176, 132, 104, 255), np.uint8)
    if name != "frozen_rose": model = model | {"elements": model["elements"] + [{"name": "head", "from": [4, 4, 4], "to": [12, 12, 12], "faces": {s: {"uv": [0, 0, 16, 16], "texture": "#0"} for s in SIDES}}]}
    shots = [film_of(model, {True: film, False: skin}, turn, 420, 15, middle) for turn in ((12, 155), (10, 180), (12, 100), (35, 200))]
    strip = [Image.fromarray(f) for f in np.concatenate([np.array(s) for s in shots], axis=2)]
    d = HERE / name
    strip[0].save(d / f"{name}_preview.png")
    strip[0].save(d / f"{name}_preview.webp", save_all=True, append_images=strip[1:], duration=TICKS * 50, loop=0, quality=88)


if __name__ == "__main__":
    for n in sys.argv[1:] or ITEMS: preview(n, *build(n))
