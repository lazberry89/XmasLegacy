"""Christmas / frozen-world cosmetics. Builds <id>/<id>.bbmodel with bbcli and exports it to XmasResourcePack/oraxen.
1 unit = 1 skin px at head scale 1.6. Hats: the head is 4..12, front = -z. Back items: the player's back is at z 5.5,
shoulders at y 8. Hand items: the grip is at 8,8,8. More items are in winter_set.py.
The .05 shifts avoid z-fighting.
Usage: python build.py [id ...]"""
import json, math, shutil, subprocess, sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

HERE = Path(__file__).parent
PACK = HERE / "../../XmasResourcePack/oraxen/pack"
BB = shutil.which("bbcli")


def bb(*a):
    r = json.loads(subprocess.run([BB, *map(str, a)], capture_output=True, text=True, encoding="utf-8").stdout)
    assert r["ok"], r
    if r.get("warnings"): print(a[0], r["warnings"])
    return r


def cube(name, a, b, rot=0, origin=None, axis="z"):
    op = {"op": "add-cube", "name": name, "parent": "hat", "from": a, "to": b}
    return op | ({"rotation": [rot * (axis == k) for k in "xyz"], "origin": origin} if rot else {})


def pal(colors, *more):
    return ["--palette", colors, "--cluster", "2", *more]


def auto(color, *more):
    return ["--color", color, *pal("auto", *more)]


CLOTH = ["--contrast", "0.3", "--ao", "0.35", "--highlight", "0.3"]
FUR = pal("#fbfaf5,#eef1f3,#dde4ec,#c9d4e2", "--contrast", "0.35", "--ao", "0.25", "--highlight", "0.2")
ICE = pal("#d5f1fb,#a3d9f2,#6fb9e2,#4690c8", "--contrast", "0.4", "--highlight", "0.6", "--gradient", "0.15")
LEAF = ["--color", "#3f8a4c", "--palette", "auto", "--contrast", "0.4", "--border", "1", "--border-color", "#2b6340"]
BERRY = ["--color", "#d8434a", "--palette", "auto", "--contrast", "0.2", "--highlight", "0.7", "--ao", "0.4"]
GOLD = auto("#e0b040", "--contrast", "0.2", "--highlight", "0.6", "--ao", "0.3")


def straps():
    return [cube(f"strap_{s}{i}", [x, *a], [x + 2, *b]) for s, x in (("a", 4), ("b", 10)) for i, (a, b) in enumerate(
        [((-3, .75), (8.5, 1.25)), ((-3.05, 1.25), (-2.55, 5.75)), ((8, 1.25), (8.45, 6))])]


def christmas_hat():
    PX, PY = 18.25, 14  # pom-pom centre
    return [
        cube("brim_core", [2.5, 9.5, 2.5], [13.5, 13, 13.5]),
        cube("brim_x", [2, 10, 3.5], [14, 12.5, 12.5]),
        cube("brim_z", [3.5, 9.95, 2], [12.5, 12.45, 14]),
        cube("cloth1", [3.5, 12.5, 3.5], [12.5, 17, 12.5]),
        cube("cloth2", [4.5, 16, 4.5], [12, 19.5, 11.5], -22.5, [8, 16, 8]),
        cube("cloth3", [6.5, 18, 5.25], [12, 22, 10.75], -45, [9.25, 18, 8]),
        cube("cloth4", [11, 18, 6], [16.5, 22, 10], -22.5, [12, 20, 8]),
        cube("cloth5", [14.75, 14, 6.5], [17.75, 19.5, 9.5], 22.5, [16.25, 18.5, 8]),
        cube("pom_core", [PX - 2, PY - 2, 6], [PX + 2, PY + 2, 10]),
        cube("pom_x", [PX - 2.5, PY - 1.5, 6.55], [PX + 2.5, PY + 1.5, 9.55]),
        cube("pom_y", [PX - 1.45, PY - 2.5, 6.5], [PX + 1.55, PY + 2.5, 9.5]),
        cube("pom_z", [PX - 1.5, PY - 1.45, 5.5], [PX + 1.5, PY + 1.55, 10.5]),
        cube("leaf_a", [2.5, 11, 1.5], [6, 13, 2.5], -22.5, [6, 12, 2]),
        cube("leaf_b", [6, 11, 1.4], [9.5, 13, 2.4], 22.5, [6, 12, 2]),
        cube("berry_a", [4.75, 11.5, 0.75], [6.25, 13, 2.25]),
        cube("berry_b", [6, 10.75, 1], [7.5, 12.25, 2.5]),
    ], [
        ("cloth*", ["--color", "#b8323a", "--gradient", "0.2", "--palette", "auto", "--cluster", "2", *CLOTH]),
        ("brim_*", FUR), ("pom_*", FUR), ("leaf_*", LEAF), ("berry_*", BERRY),
    ], {}


def miner_helmet():
    return [
        cube("brim", [2.5, 10, 0.5], [13.5, 11, 13.5]),
        cube("dome1", [3, 10.5, 3], [13, 14, 13]),
        cube("dome2", [4, 14, 4], [12, 15.5, 12]),
        cube("ridge", [7, 10.6, 2.5], [9, 16, 13.4]),
        cube("strap", [2.75, 11.5, 2.75], [13.25, 12.5, 13.25]),
        cube("lamp", [6, 11.55, 1.5], [10, 15.05, 3.5]),
        cube("lens", [6.5, 12, 0.95], [9.5, 14.5, 1.95]),
        cube("snow1", [3.7, 14.8, 7.5], [9.2, 16.3, 12.5]),
        cube("snow2", [8.5, 13.2, 9.3], [13.5, 14.7, 13.3]),
        cube("snow3", [2.2, 10.4, 8.7], [3.7, 11.4, 13.7]),
        cube("icicle1", [3.5, 8.5, 0.7], [4.5, 10.5, 1.7]),
        cube("icicle2", [5, 9, 0.75], [6, 10.5, 1.75]),
        cube("icicle3", [11.5, 8, 0.7], [12.5, 10.5, 1.7]),
    ], [
        *((t, auto("#d99a2b", "--contrast", "0.25", "--ao", "0.4", "--highlight", "0.5")) for t in ("brim", "dome*", "ridge")),
        ("strap", auto("#5b4636", "--contrast", "0.3")),
        ("lamp", auto("#6f7885", "--contrast", "0.2", "--highlight", "0.6", "--ao", "0.5")),
        ("lens", pal("#fffbe0,#ffeea6,#ffd866", "--border", "1", "--border-color", "#f0b840")),
        ("snow*", FUR), ("icicle*", ICE),
    ], {"glow": {"lens": 15}}


def winter_ushanka():
    return [
        cube("cloth1", [3.25, 11, 3.25], [12.75, 15, 12.75]),
        cube("cloth2", [4.25, 15, 4.25], [11.75, 16.5, 11.75]),
        cube("fur_front", [2.5, 10.5, 1.75], [13.5, 14.5, 3.75], 22.5, [8, 10.5, 3.25], "x"),
        cube("fur_back", [3, 8, 12.25], [13, 13, 13.75]),
        cube("fur_r", [12.4, 4, 5], [13.9, 12.5, 11]),
        cube("fur_l", [2.1, 4, 5], [3.6, 12.5, 11]),
                cube("string_r", [12.9, 1.5, 7.5], [13.4, 4.5, 8.5]),
        cube("bead_r", [12.4, 0.2, 7.2], [13.9, 1.7, 8.7]),
        cube("badge", [7, 11.5, 1.2], [9, 13.5, 2.2], 22.5, [8, 10.5, 3.25], "x"),
        cube("snow", [6.2, 15.8, 6.2], [11.2, 17.3, 11.2]),
    ], [
        ("cloth*", auto("#41618a", *CLOTH)),
        ("fur_*", pal("#f3e7d3,#e3d0b2,#cfb693,#b3977a", "--contrast", "0.45", "--ao", "0.35", "--highlight", "0.2", "--pattern", "grain", "--pattern-scale", "2", "--pattern-color", "#b89c78")),
        ("string_r", auto("#5b4636")), ("bead_r", BERRY), ("badge", GOLD), ("snow", FUR),
    ], {}


def tree_hat():
    ops = []
    y = 9.5
    for i, (w, h) in enumerate([(12, 4), (9.5, 4), (7, 3.5), (4.5, 3)]):  # each tier: wide skirt + narrower top
        a, b = 8 - w / 2, 8 + w / 2
        ops += [cube(f"tree{i}a", [a, y, a], [b, y + 2, b]), cube(f"tree{i}b", [a + 1, y + 1.5, a + 1], [b - 1, y + h + .2, b - 1])]
        y += h
    ops += [
        cube("star1", [6.5, y - .5, 7.5], [9.5, y + 2.5, 8.5]),
        cube("star2", [6.5, y - .5, 7.45], [9.5, y + 2.5, 8.45], 45, [8, y + 1, 8]),
        cube("snow1", [1.7, 10.4, 7.7], [6.2, 11.9, 14.3]), cube("snow2", [9.2, 14.4, 2.9], [13.2, 15.9, 7.4]),
        cube("snow3", [4.1, 18.4, 7.6], [7.1, 19.9, 11.9]),
        cube("red1", [3.57, 9.87, 1.07], [5.07, 11.37, 2.57]), cube("gold1", [10.07, 10.27, 1.07], [11.57, 11.77, 2.57]),
        cube("blue1", [6.57, 14.07, 2.37], [8.07, 15.57, 3.87]), cube("red2", [8.37, 17.87, 3.57], [9.87, 19.37, 5.07]),
        cube("gold2", [13.47, 10.07, 8.07], [14.97, 11.57, 9.57]), cube("blue2", [12.27, 13.87, 9.07], [13.77, 15.37, 10.57]),
        cube("blue3", [1.17, 10.07, 4.57], [2.67, 11.57, 6.07]), cube("red3", [2.37, 14.07, 6.57], [3.87, 15.57, 8.07]),
        cube("red4", [5.07, 10.07, 13.57], [6.57, 11.57, 15.07]), cube("gold3", [9.07, 14.07, 12.27], [10.57, 15.57, 13.77]),
    ]
    return ops, [
        ("tree*", auto("#2f7a48", "--contrast", "0.5", "--ao", "0.5", "--highlight", "0.35", "--gradient", "0.15")),
        ("star*", pal("#fff6c2,#ffe17a,#f5c542", "--highlight", "0.4")), ("snow*", FUR),
        ("red*", BERRY), ("gold*", GOLD), ("blue*", auto("#4f9ad8", "--contrast", "0.2", "--highlight", "0.7")),
    ], {"glow": {"star*": 15, "red*": 6, "gold*": 6, "blue*": 6}}


def santa_sack():
    o1, o2 = [6, 8, 11], [10.5, 8, 11]
    return [
        cube("sack1", [2.5, -6, 5.5], [13.5, 4.5, 14.5]),
        cube("sack2", [1.5, -5, 6.5], [14.5, 2.5, 13.5]),
        cube("sack3", [3.5, -5.05, 6], [12.5, 2.45, 15.5]),
        cube("sack4", [4, 4, 6.2], [12, 7.5, 13.2]),
        cube("rope", [3.7, 4.6, 5.9], [12.3, 5.6, 13.5]),
        cube("knot", [6.8, 4.1, 13.2], [9.3, 6.1, 14.7]),
        cube("trim", [3.25, 6.5, 5.6], [12.75, 8.5, 14.1]),
        cube("patch", [8, -3.5, 15.1], [11, -.5, 15.6]),
        cube("green_box", [3.5, 7, 8.5], [8, 11.5, 13], 22.5, o1), cube("gold_r1", [5.25, 6.9, 8.4], [6.25, 11.6, 13.1], 22.5, o1),
        cube("gold_r2", [3.4, 6.95, 10.25], [8.1, 11.65, 11.25], 22.5, o1),
        cube("gold_bow", [4.75, 11.6, 9.75], [6.75, 12.6, 11.75], 22.5, o1),
        cube("blue_box", [8.75, 7, 9], [12.25, 10.5, 12.5], -22.5, o2), cube("white_r1", [10, 6.9, 8.9], [11, 10.6, 12.6], -22.5, o2),
        cube("white_r2", [8.65, 6.95, 10.25], [12.35, 10.65, 11.25], -22.5, o2),
        *straps(),
    ], [
        ("sack*", auto("#a8343a", "--contrast", "0.35", "--ao", "0.4", "--highlight", "0.2", "--gradient", "0.25")),
        ("patch", ["--color", "#3f7a4c", "--palette", "auto", "--border", "1", "--border-color", "#d9c08a"]),
        ("rope", GOLD), ("knot", GOLD), ("trim", FUR), ("gold_*", GOLD), ("white_*", FUR),
        ("green_box", auto("#3f8a4c", *CLOTH)), ("blue_box", auto("#4f8fcb", *CLOTH)), ("strap_*", auto("#6b4a35", *CLOTH)),
    ], {"slot": "back"}


def frozen_fish():
    return [
        cube("body1", [6.5, 12, 4.5], [9.5, 20, 11]),
        cube("body2", [6.8, 9.5, 6], [9.2, 12.5, 9.7]),
        cube("body3", [6.75, 13.5, 10.5], [9.25, 18.5, 12]),
        cube("head1", [6.7, 19.5, 5], [9.3, 22.5, 10.5]),
        cube("lip_top", [7, 22, 7.8], [9, 24, 10.3], 22.5, [8, 22, 9], "x"),
        cube("lip_low", [7.05, 22, 5.2], [9.05, 23.5, 7.2], -22.5, [8, 22, 6], "x"),
        cube("belly", [6.75, 12.55, 3.8], [9.25, 20.55, 5.8]),
        cube("fin_tail1", [7.5, 4.5, 7.5], [8.5, 10, 10], 22.5, [8, 10, 8], "x"),
        cube("fin_tail2", [7.45, 4.5, 6], [8.45, 10, 8.5], -22.5, [8, 10, 8], "x"),
        cube("fin_back", [7.5, 14, 11.5], [8.5, 18, 13.5], -22.5, [8, 14, 11.5], "x"),
        cube("fin_side", [5.9, 15, 6.5], [10.1, 17, 9]),
        cube("white_eye", [6.4, 19.9, 7.2], [9.6, 21.9, 9.2]),
        cube("pupil", [6.3, 20.4, 7.7], [9.7, 21.4, 8.7]),
        cube("ice_a", [5.5, 10.6, 4.9], [10.5, 13.1, 8.9]),
        cube("ice_b", [6, 11.2, 8.4], [10, 14.2, 11.4]),
        cube("ice_c", [5.95, 17.4, 9.8], [10.05, 19.4, 12.3]),
        cube("icicle1", [6, 8.1, 5.3], [7, 11.1, 6.3]), cube("icicle2", [9.2, 8.6, 6.8], [10.2, 11.1, 7.8]),
        cube("icicle3", [7.5, 15.5, 11.2], [8.6, 17.5, 12.2]),
    ], [
        ("body*", pal("#9cc3da,#79aac9,#5a8bb0,#446c92", "--contrast", "0.35", "--highlight", "0.3", "--pattern", "scales", "--pattern-scale", "4", "--pattern-color", "#527fa5")),
        ("head*", auto("#6b9abb", "--contrast", "0.3", "--highlight", "0.4")), ("lip_*", auto("#d88d76", "--contrast", "0.25")),
        ("belly", pal("#f2ece2,#e2d9d0,#cfc6c4")),
        ("fin_*", auto("#d88055", "--contrast", "0.35", "--highlight", "0.4")),
        ("white_eye", pal("#f7f5ea,#ebe8dc")), ("pupil", ["--color", "#26323f"]),
        ("ice_*", ICE), ("icicle*", ICE),
    ], {"slot": "hand"}


def elf_hat():
    ops = [
        cube("cloth1", [3.5, 11, 3.5], [12.5, 14, 12.5]),
        cube("cloth2", [4.5, 13, 4.5], [11.5, 17, 11.5], 22.5, [8, 13.5, 8], "x"),
        cube("cloth3", [5.5, 16, 6.5], [10.5, 20, 11.5], 22.5, [8, 16, 9], "x"),
        cube("cloth4", [6.5, 18.5, 9.5], [9.5, 23, 12.5], 45, [8, 19, 11], "x"),
        cube("band", [3, 9.5, 3], [13, 11.5, 13]),
        cube("bell", [6.75, 20.6, 13.4], [9.25, 23.1, 15.9]), cube("clapper", [7.5, 19.9, 14.2], [8.5, 20.9, 15.2]),
        cube("buckle", [6.5, 9.4, 2.4], [9.5, 11.9, 3.4]), cube("buckle_in", [7.25, 10.1, 2.2], [8.75, 11.1, 3.2]),
    ]
    for i, v in enumerate((4.5, 11.5)):  # zigzag hem
        ops.append(cube(f"hem_n{i}", [v - 1, 8.7, 2.7], [v + 1, 10.7, 3.7], 45, [v, 9.7, 3], "z"))
    for i, v in enumerate((4.5, 8, 11.5)):
        ops.append(cube(f"hem_s{i}", [v - 1, 8.7, 12.3], [v + 1, 10.7, 13.3], 45, [v, 9.7, 13], "z"))
    for i, v in enumerate((4.4, 11.6)):
        ops += [cube(f"hem_w{i}", [2.7, 8.7, v - 1], [3.7, 10.7, v + 1], 45, [3, 9.7, v], "x"),
                cube(f"hem_e{i}", [12.3, 8.7, v - 1], [13.3, 10.7, v + 1], 45, [13, 9.7, v], "x")]
    for side, x, k in (("l", 4, -1), ("r", 12, 1)):
        a, t = sorted((x - .4 * k, x + 3.1 * k)), sorted((x + 2.1 * k, x + 5.6 * k))
        ops += [cube(f"ear_{side}", [a[0], 6, 7], [a[1], 9, 8.5], 22.5 * k, [x, 7, 8]),
                cube(f"ear_tip_{side}", [t[0], 7, 7.2], [t[1], 8.5, 8.2], 22.5 * k, [x, 7, 8])]
    return ops, [
        ("cloth*", auto("#3c8a4a", "--gradient", "0.2", *CLOTH)), ("band", auto("#b8323a", *CLOTH)), ("hem_*", auto("#b8323a", *CLOTH)),
        ("bell", GOLD), ("clapper", auto("#6b4a35")), ("buckle", GOLD), ("buckle_in", auto("#5b4636")),
        ("ear_*", auto("#e3b08e", "--contrast", "0.2", "--ao", "0.3")),
    ], {}


def snowy_straw_hat():
    return [
        cube("straw_a", [0, 10.5, 2], [16, 11.5, 14]), cube("straw_b", [2, 10.45, 0], [14, 11.45, 16]),
        cube("straw_c", [1, 10.55, 1], [15, 11.55, 15]),
        cube("straw_d", [3.5, 11, 3.5], [12.5, 15, 12.5]), cube("straw_e", [4.5, 14.5, 4.5], [11.5, 16, 11.5]),
        cube("ribbon", [3.2, 11.6, 3.2], [12.8, 13.1, 12.8]),
        cube("ribbon_tail", [12.2, 11.2, 10.5], [13.2, 12.7, 15], 22.5, [12.7, 12, 11], "y"),
        cube("snow1", [4.2, 15.2, 6.2], [9.7, 16.7, 11.7]), cube("snow2", [-.3, 10.8, 5.3], [3.2, 12.3, 11.3]),
        cube("snow3", [8.2, 10.8, 11.7], [13.2, 12.3, 16.2]), cube("snow4", [11.3, 10.8, .8], [14.8, 11.8, 3.8]),
        cube("carrot1", [4, 12, 1.6], [9, 14, 3.6], 22.5, [6, 13, 2.6]), cube("carrot2", [2, 12.4, 2], [4.5, 13.4, 3], 22.5, [6, 13, 2.6]),
        cube("leaf1", [8.7, 12.3, 2.1], [11.2, 13.3, 3.1], 45, [8.7, 13, 2.6]), cube("leaf2", [8.7, 12.9, 1.9], [11.7, 13.9, 2.9], 22.5, [8.7, 13, 2.6]),
        cube("icicle1", [.6, 8.5, 3.2], [1.6, 10.9, 4.2]), cube("icicle2", [10.2, 8, .5], [11.2, 10.8, 1.5]), cube("icicle3", [12, 9, .55], [13, 10.8, 1.55]),
    ], [
        ("straw_*", auto("#d9b65f", "--contrast", "0.45", "--ao", "0.35", "--highlight", "0.3", "--pattern", "grain", "--pattern-scale", "2", "--pattern-color", "#b58f3f")),
        ("ribbon*", auto("#b8323a", *CLOTH)), ("snow*", FUR), ("carrot*", auto("#e0812f", "--contrast", "0.3", "--highlight", "0.4")),
        ("leaf*", auto("#4f9a4a", "--contrast", "0.4")), ("icicle*", ICE),
    ], {}


def forge_mask():
    o, R = [8, 10.5, 3], (22.5, [8, 10.5, 3], "x")  # visor flipped up over the forehead
    return [
        cube("leather1", [3, 9.5, 3], [13, 11.5, 13]), cube("leather2", [3.4, 11, 3.4], [12.6, 14, 12.6]),
        cube("leather3", [4.5, 13.5, 4.5], [11.5, 15, 11.5]),
        cube("plate1", [3, 10.5, 1], [13, 17, 3], *R), cube("plate2", [4.5, 16.5, 1.2], [11.5, 18.5, 2.7], *R),
        cube("jaw", [5, 9.5, .7], [11, 11.5, 2.7], *R),
        cube("window", [4.5, 12.5, .5], [11.5, 15.5, 1.5], *R), cube("hot", [5.1, 13.1, .2], [10.9, 14.9, 1.2], *R),
        cube("gold_rivet1", [3.4, 16, .6], [4.4, 17, 1.6], *R), cube("gold_rivet2", [11.6, 16, .6], [12.6, 17, 1.6], *R),
        cube("gold_rivet3", [3.4, 11, .6], [4.4, 12, 1.6], *R), cube("gold_rivet4", [11.6, 11, .6], [12.6, 12, 1.6], *R),
        cube("bolt_l", [1.6, 9.2, 4.5], [3.6, 12.2, 7.5]), cube("bolt_r", [12.4, 9.2, 4.5], [14.4, 12.2, 7.5]),
        cube("gold_bolt_l", [1.2, 10.2, 5.5], [2.2, 11.2, 6.5]), cube("gold_bolt_r", [13.8, 10.2, 5.5], [14.8, 11.2, 6.5]),
        cube("snow", [6.2, 14.4, 7.2], [11.8, 15.6, 12.2]), cube("icicle1", [3.6, 7.5, 12.2], [4.6, 10, 13.2]), cube("icicle2", [5.2, 8.2, 12.3], [6.2, 10, 13.3]),
    ], [
        ("leather*", auto("#6b4a35", *CLOTH)),
        *((t, auto("#5d6673", "--contrast", "0.35", "--highlight", "0.6", "--ao", "0.4")) for t in ("plate*", "jaw", "bolt_*")),
        ("window", auto("#333a45", "--contrast", "0.2")), ("hot", pal("#ffd27a,#ff9a3c,#f0702a", "--contrast", "0.4")),
        ("gold_*", GOLD), ("snow", FUR), ("icicle*", ICE),
    ], {"glow": {"hot": 9}}


def baby_penguin():
    return [
        cube("snow1", [3.5, 11.5, 3.5], [12.5, 13, 12.5]), cube("snow2", [2.8, 11, 5], [13.2, 12.5, 11]), cube("snow3", [5.05, 10.95, 2.8], [11.05, 12.45, 13.2]),
        cube("navy_body", [4.5, 12.5, 5.5], [11.5, 18, 11.5]), cube("white_belly", [5.25, 12.8, 5], [10.75, 17.3, 6.5]),
        cube("navy_head", [4.75, 17.5, 5.25], [11.25, 22.5, 11.25]), cube("navy_tuft", [7, 22, 7], [9, 23.5, 8], 22.5, [8, 22, 7.5]),
        cube("white_cheek_l", [5.2, 18.6, 4.8], [7.7, 21.1, 6.3]), cube("white_cheek_r", [8.3, 18.6, 4.8], [10.8, 21.1, 6.3]),
        cube("eye_l", [6, 19.6, 4.6], [7, 20.6, 5.6]), cube("eye_r", [9, 19.6, 4.6], [10, 20.6, 5.6]),
        cube("beak", [7.25, 18.4, 3.5], [8.75, 19.4, 5.5]),
        cube("foot_l", [5, 12.3, 3.4], [7.5, 13.3, 6.4]), cube("foot_r", [8.5, 12.3, 3.4], [11, 13.3, 6.4]),
        cube("navy_wing_l", [3.4, 13, 7], [4.9, 17.5, 10], -22.5, [4.5, 17.5, 8.5]), cube("navy_wing_r", [11.1, 13, 7], [12.6, 17.5, 10], 45, [11.5, 17.5, 8.5]),
        cube("scarf", [4.3, 16.7, 4.6], [11.7, 18.2, 11.7]), cube("scarf_tail", [9.2, 14.2, 4.3], [10.7, 17.2, 5.3]),
        cube("tail", [7, 12.8, 11], [9, 14.3, 13]),
    ], [
        ("snow*", FUR), ("white_*", FUR), ("navy_*", auto("#3c4f70", *CLOTH)), ("tail", auto("#3c4f70", *CLOTH)), ("eye_*", ["--color", "#26323f"]),
        ("beak", auto("#e0933a", "--contrast", "0.2")), ("foot_*", auto("#e0933a", "--contrast", "0.2")), ("scarf*", auto("#b8323a", *CLOTH)),
    ], {}


def snowflake_halo():
    cx, cy, z, ops = 8, 14, 13.5, []
    for i, deg in enumerate((0, 45, -45)):  # vertical arm and diagonals; the horizontal one is its own cube
        d, o = z + i * .05, [cx, cy, z]
        n, bar, w = (5.5, 3, 1.25) if deg else (9, 5.5, 2)  # short diagonals, or the bars join into a wheel
        ops.append(cube(f"ice_arm{i}", [cx - .75, cy - n, d], [cx + .75, cy + n, d + 1], deg, o))
        for j, y in enumerate((bar, -bar - 1)):
            ops.append(cube(f"ice_bar{i}{j}", [cx - w, cy + y, d - .3], [cx + w, cy + y + 1, d + .7], deg, o))
    ops += [
        cube("ice_arm3", [cx - 9, cy - .75, z + .15], [cx + 9, cy + .75, z + 1.15]),
        cube("ice_bar30", [cx + 5.5, cy - 2, z - .2], [cx + 6.5, cy + 2, z + .8]), cube("ice_bar31", [cx - 6.5, cy - 2, z - .2], [cx - 5.5, cy + 2, z + .8]),
        cube("core1", [cx - 1.5, cy - 1.5, z - .5], [cx + 1.5, cy + 1.5, z + 1.5]), cube("core2", [cx - 1.5, cy - 1.5, z - .4], [cx + 1.5, cy + 1.5, z + 1.6], 45, [cx, cy, z]),
        cube("gem", [cx - 1, cy - 1, z + 1], [cx + 1, cy + 1, z + 2]), cube("gold_clip", [7, 9.5, 12.1], [9, 11, 14.1]),
    ]
    return ops, [("ice_*", ICE), ("core*", pal("#f4fbff,#d9f0fb,#b5def3", "--highlight", "0.4")), ("gem", auto("#3f7fd0", "--highlight", "0.7")), ("gold_clip", GOLD)], \
        {"glow": {"ice_*": 2, "core*": 2, "gem": 5}}


def stove_pack():
    return [
        cube("wood_l", [3.05, -6.95, 5.5], [4.55, 9.05, 7]), cube("wood_r", [11.45, -6.95, 5.5], [12.95, 9.05, 7]),
        cube("wood_top", [2.5, 6.5, 5.75], [13.5, 8, 6.75]), cube("wood_shelf", [2.5, -7, 6], [13.5, -5.5, 15]),
        cube("iron_body", [3.5, -4.5, 7], [12.5, 4, 14.5]), cube("iron_top", [3, 3.8, 6.8], [13, 5.3, 15]),
        *(cube(f"iron_leg{i}", [x, -5.6, y], [x + 1, -4.1, y + 1]) for i, (x, y) in enumerate(((3.6, 7.2), (11.4, 7.2), (3.6, 13.4), (11.4, 13.4)))),
        cube("iron_door", [5, -3.5, 14.2], [11, 2.5, 15.2]), cube("hot", [5.7, -2.8, 14.5], [10.3, 1.7, 15.5]),
        *(cube(f"iron_bar{i}", [x, -3.2, 14.8], [x + .5, 2.2, 15.8]) for i, x in enumerate((6.5, 7.75, 9))),
        cube("iron_pipe", [9, 5, 9.2], [11, 12, 11.2]), cube("iron_cap", [8.5, 11.5, 8.7], [11.5, 13, 11.7]),
        cube("gold_kettle", [4.2, 5.2, 9.5], [7.7, 8.2, 13]), cube("gold_lid", [5.2, 8, 10.5], [6.7, 9, 12]), cube("gold_spout", [6, 6.2, 12.7], [7, 7.7, 14.2]),
        cube("log1", [1.2, -5.5, 8.2], [3.2, -3.5, 14.2]), cube("log2", [1.4, -3.6, 8.8], [3.4, -1.6, 13.8]), cube("log3", [12.8, -5.5, 8], [14.8, -3.5, 13.5]),
        *straps(),
    ], [
        ("wood_*", auto("#8a5f3c", "--pattern", "planks", "--pattern-scale", "4", "--ao", "0.3", "--highlight", "0.3")),
        ("iron_*", auto("#4d545f", "--contrast", "0.35", "--highlight", "0.5", "--ao", "0.4")),
        ("hot", pal("#ffe08a,#ffb04a,#f57a2c", "--contrast", "0.5")), ("gold_*", auto("#c8803f", "--contrast", "0.25", "--highlight", "0.6", "--ao", "0.3")),
        ("log*", auto("#7a5233", "--contrast", "0.4", "--pattern", "grain", "--pattern-scale", "2")), ("strap_*", auto("#6b4a35", *CLOTH)),
    ], {"slot": "back", "glow": {"hot": 13}}


def energy_crystals():
    ops = [cube("rock1", [5, -3, 5.6], [11, 6, 8.1]), cube("rock2", [6, -5, 5.8], [10, 8, 7.8]), cube("gold_ring1", [4.6, 4, 5.5], [11.4, 5, 8.5]),
           cube("gold_ring2", [4.6, -2, 5.45], [11.4, -1, 8.45])]
    for i, (x, y, h, w, deg) in enumerate([(8, 1, 10, 3, 0), (6, 1.5, 9, 2.5, 22.5), (10, 1, 8, 2.5, -22.5), (5.5, 0, 7, 2, 45), (10.5, .5, 8, 2, -45),
                                           (6.5, -1, -6, 2, -22.5), (9.5, -1, -5, 2, 22.5)]):
        o, z, n = [x, y, 9], 7.5 + .07 * i + (i == 0), w / 2 - .5
        lo, hi = sorted((y, y + h)); t = sorted((y + h, y + h + (1.5 if h > 0 else -1.5)))
        ops += [cube(f"ki{i}", [x - w / 2, lo, z], [x + w / 2, hi, z + w], deg, o), cube(f"ki{i}t", [x - n, t[0], z + .5], [x + n, t[1], z + w - .5], deg, o)]
    return ops + straps(), [
        ("rock*", auto("#5a6275", "--contrast", "0.5", "--ao", "0.4", "--highlight", "0.3")), ("gold_*", GOLD),
        ("ki*", pal("#b9adf5,#8d7fe6,#6a5cd0,#4a40aa", "--contrast", "0.4", "--highlight", "0.6", "--gradient", "0.15")), ("strap_*", auto("#6b4a35", *CLOTH)),
    ], {"slot": "back", "glow": {"ki*": 2}}


def sled_pack():
    return [
        *(cube(f"wood{i}", [x, a, 7], [x + 2.5, b, 8]) for i, (x, a, b) in enumerate(((3.5, -7, 12), (6.75, -8, 13), (10, -7, 12)))),
        cube("wood_bar1", [3, -4.5, 6], [13, -3, 7.2]), cube("wood_bar2", [3, 2, 6], [13, 3.5, 7.2]), cube("wood_bar3", [3, 9, 8.2], [13, 10.5, 9.2]),
        *(cube(f"red_{s}{n}", [x, a, 8 + d], [x + 1, b, 10 + d], *rest) for s, x in (("l", 2.5), ("r", 12.5)) for n, a, b, d, *rest in (
            ("run", -8, 11, 1.5), ("curl", 10, 14, 1.5, 45, [x, 11, 10.5], "x"))),
        *(cube(f"iron_{s}{i}", [x, y, 7.4], [x + .9, y + 1.5, 10]) for s, x in (("l", 2.55), ("r", 12.55)) for i, y in enumerate((-5.5, 1, 7))),
        cube("rope1", [3.2, -1, 7.8], [12.8, 0, 11.8]), cube("rope2", [3.2, 5, 7.85], [12.8, 6, 11.85]),
        cube("blanket1", [4, -2.5, 8], [12, 7.5, 11.5]), cube("blanket2", [4.5, -2, 8.5], [11.5, 7, 12.2]),
        cube("pine1", [5, 7, 8.7], [7, 11.5, 10.7], 22.5, [6, 7, 9.5]), cube("pine2", [7, 7, 8.8], [8.5, 12.5, 10.3]), cube("berry", [6.2, 7.2, 10.4], [7.7, 8.7, 11.9]),
        cube("snow1", [3.2, 11.3, 6.7], [6.2, 12.8, 8.2]), cube("snow2", [9.5, 6.8, 8.3], [12.3, 8, 11.8]),
        *straps(),
    ], [
        ("wood*", auto("#a3754a", "--contrast", "0.4", "--pattern", "grain", "--pattern-scale", "2", "--ao", "0.3", "--highlight", "0.3")),
        ("red_*", auto("#b8323a", "--contrast", "0.25", "--highlight", "0.5")), ("iron_*", auto("#6f7885", "--highlight", "0.5")), ("rope*", auto("#d9c08a", "--pattern", "stripes-v", "--pattern-scale", "2")),
        ("blanket1", auto("#41618a", *CLOTH, "--pattern", "stripes", "--pattern-scale", "4", "--pattern-color", "#dfe7ee")), ("blanket2", auto("#41618a", *CLOTH, "--pattern", "stripes", "--pattern-scale", "4", "--pattern-color", "#dfe7ee")),
        ("pine*", LEAF), ("berry", BERRY), ("snow*", FUR), ("strap_*", auto("#6b4a35", *CLOTH)),
    ], {"slot": "back"}


def warm_cocoa():
    return [
        cube("mug_base", [5, 5, 5], [11, 6, 11]),
        cube("mug_n", [5, 6, 5], [11, 12, 6]), cube("mug_s", [5, 6, 10], [11, 12, 11]), cube("mug_w", [5, 6, 6], [6, 12, 10]), cube("mug_e", [10, 6, 6], [11, 12, 10]),
        cube("cocoa", [6, 10, 6], [10, 11, 10]),
        cube("knit1", [4.6, 6.5, 4.6], [11.4, 10, 11.4]), cube("knit2", [4.4, 7.6, 4.4], [11.6, 8.9, 11.6]),
        cube("mug_h1", [7.3, 10, 11.3], [8.8, 11, 13.3]), cube("mug_h2", [7.35, 6.5, 12.8], [8.75, 10.5, 13.8]), cube("mug_h3", [7.3, 6, 11.3], [8.8, 7, 13.3]),
        cube("marsh1", [6.3, 10.5, 6.4], [8, 12, 8.1]), cube("marsh2", [8, 10.6, 7.9], [9.6, 11.9, 9.5]), cube("marsh3", [6.4, 10.4, 8.3], [7.6, 11.6, 9.5]),
        cube("cane1", [8.6, 8, 6.2], [9.6, 16, 7.2], -22.5, [9, 10, 6.7]), cube("cane2", [8.65, 15.2, 6.9], [9.55, 16.2, 9.2], -22.5, [9, 10, 6.7]),
    ], [
        ("mug_*", auto("#e9e4da", "--contrast", "0.2", "--highlight", "0.4", "--ao", "0.3")), ("cocoa", auto("#7a4a30", "--contrast", "0.4")),
        ("knit1", auto("#b8323a", *CLOTH, "--pattern", "checker", "--pattern-scale", "1", "--pattern-color", "#9f2a33")), ("knit2", FUR),
        ("marsh*", pal("#fffaf2,#f5ebe2,#ead9d0")), ("cane*", ["--color", "#f3eeea", "--pattern", "stripes", "--pattern-scale", "2", "--pattern-color", "#c8353d"]),
    ], {"slot": "hand", "hold": "cup"}


ITEMS = [christmas_hat, miner_helmet, winter_ushanka, tree_hat, santa_sack, frozen_fish, elf_hat, snowy_straw_hat,
         forge_mask, baby_penguin, snowflake_halo, stove_pack, energy_crystals, sled_pack, warm_cocoa]


def turn(p, o, deg):
    """Rotate a point around o, x then y then z (the order of a Minecraft display rotation is the reverse: z, y, x)."""
    q = [a - b for a, b in zip(p, o)]
    for k in (2, 1, 0):
        a, (i, j) = math.radians(deg[k]), ((1, 2), (2, 0), (0, 1))[k]
        q[i], q[j] = q[i] * math.cos(a) - q[j] * math.sin(a), q[i] * math.sin(a) + q[j] * math.cos(a)
    return [a + b for a, b in zip(q, o)]


def fit(ops, rotation, box):
    """Translation and scale that centre the rotated model in a box of that many GUI px."""
    pts = [turn([(c["from"], c["to"])[n >> k & 1][k] for k in range(3)], c.get("origin", [0] * 3), c.get("rotation", [0] * 3))
           for c in ops for n in range(8)]
    pts = [turn([v - 8 for v in p], [0] * 3, rotation) for p in pts]
    lo, hi = ([f(p[k] for p in pts) for k in range(2)] for f in (min, max))
    s = min(box / max(h - l for l, h in zip(lo, hi)), 1)
    return [*(round(-(l + h) / 2 * s, 2) for l, h in zip(lo, hi)), 0], round(s, 3)


def first_person(model, out):
    """The back item as its wearer sees it, in F5 too, so it must be the whole model in the same place.
    HMCCosmetics lifts this one 40 px, so it is out of view in first person; the head offset takes those 40 px back.
    Half size at double scale keeps that offset inside Minecraft's -80..80."""
    def at(p): return [p[0] / 2 + 4, p[1] / 2 - 8, p[2] / 2 + 4]
    els = []
    for e in model["elements"]:
        e = e | {"from": at(e["from"]), "to": at(e["to"])}
        if "rotation" in e: e["rotation"] = e["rotation"] | {"origin": at(e["rotation"]["origin"])}
        assert all(-16 <= v <= 32 for v in e["from"] + e["to"]), e
        els.append(e)
    head = {"rotation": [0, 0, 0], "translation": [0, -78.6, 7], "scale": [3.2] * 3}
    out.write_text(json.dumps({k: v for k, v in model.items() if k != "groups"} | {"elements": els, "display": model["display"] | {"head": head}}), encoding="utf-8")


def animate(m, name, model, yaw, draw, n, time):
    """Let draw paint the anim_* cubes in n frames, stack them in the texture and write the .mcmeta that plays them.
    Minecraft item models cannot move, so this is what animates a cosmetic. time is in ticks per frame."""
    import numpy as np
    from PIL import Image
    png, plain = PACK / f"textures/xmaslegacy/cosmetics/{name}.png", m.with_name("frame.bbmodel")
    shutil.copy(m, plain)
    bb("set", plain, "*", "--light-emission", 0, "--all")  # the renderer's bloom would wash the colours out of the gif
    base = np.array(Image.open(png).convert("RGBA"))
    h, w = base.shape[:2]
    rects = {e["name"]: {f: tuple(round(v * k / 16) for v, k in zip((min(u[0::2]), min(u[1::2]), max(u[0::2]), max(u[1::2])), (w, h, w, h)))
                         for f, u in ((f, d["uv"]) for f, d in e["faces"].items())} for e in model["elements"] if e["name"].startswith("anim_")}
    frames = []
    for i in range(n):
        frames.append(base.copy())
        draw(frames[-1], rects, i, n)

    def shoot(i):  # the renders are slow, so they run side by side on their own copies
        one, tmp = m.with_name(f"frame{i}.bbmodel"), m.with_name(f"frame{i}.png")
        shutil.copy(plain, one)
        Image.fromarray(frames[i]).save(tmp)
        bb("texture-replace", one, 0, tmp)
        bb("render", one, "--yaw", yaw, "--pitch", 12, "--size", 384, "--out", tmp)
        with Image.open(tmp) as shot: img = shot.convert("RGB")
        tmp.unlink()
        one.unlink()
        return img

    with ThreadPoolExecutor(8) as pool: shots = list(pool.map(shoot, range(n)))
    plain.unlink()
    Image.fromarray(np.concatenate(frames)).save(png)
    png.with_name(png.name + ".mcmeta").write_text(json.dumps({"animation": {"frametime": time, "width": w, "height": h}}), encoding="utf-8")
    shots[0].save(m.with_name(f"{name}_preview.gif"), save_all=True, append_images=shots[1:], duration=time * 50, loop=0)


def unfight(ops):
    """Push faces that share a plane .03 apart, so they do not flicker. Only cubes turned the same way can share one."""
    key = lambda c: str((c.get("rotation"), c.get("rotation") and c["origin"]))
    ops = [c | {"from": [*c["from"]], "to": [*c["to"]]} for c in ops]
    for _ in range(9):
        moved = False
        for j, b in enumerate(ops):
            for a in ops[:j]:
                if key(a) != key(b) or (a["name"].startswith("anim_") and b["name"].startswith("anim_")): continue
                c = a if b["name"].startswith("anim_") else b  # animated sheets keep their size: one px per half unit
                for k in range(3):
                    if any(min(a["to"][m], b["to"][m]) - max(a["from"][m], b["from"][m]) < .02 for m in range(3) if m != k): continue
                    for side, d in (("from", -.03), ("to", .03)):
                        if abs(a[side][k] - b[side][k]) < .008: c[side][k], moved = round(c[side][k] + d, 3), True
        if not moved: break
    return ops


def build(item):
    name = item.__name__
    ops, paints, opt = item()
    ops = unfight(ops)
    d = HERE / name
    d.mkdir(exist_ok=True)
    m = d / f"{name}.bbmodel"
    slot = opt.get("slot", "head")
    bb("new", m, "--format", "java_block", "--name", name, "--force")
    batch = d / "ops.json"  # a big model does not fit on a Windows command line
    batch.write_text(json.dumps([{"op": "add-group", "name": "hat", "origin": [8, 12, 8]}, *ops]), encoding="utf-8")
    bb("batch", m, batch)
    batch.unlink()
    bb("uv-pack", m, "--ppu", "2")
    for target, args in paints: bb("paint", m, target, *args)
    for target, level in opt.get("glow", {}).items(): bb("set", m, target, "--light-emission", level, "--all")

    def show(s, rot, pos, scale):
        bb("display", m, s, "--rotation", ",".join(map(str, rot)), "--translation", ",".join(map(str, pos)), "--scale", scale)

    if name == "christmas_hat":  # already live with these values
        show("gui", [20, -155, 0], [1.25, -5, 0], 0.75)
        show("fixed", [0, 180, 0], [1.5, -5, 0], 0.75)
    else:
        for s, rot in (("gui", {"head": [20, -155, 0], "back": [20, 25, 0], "hand": [15, -155 if opt.get("hold") == "cup" and name != "warm_cocoa" else -110, 0], "balloon": [20, -155, 0]}[slot]), ("fixed", {"head": [0, 180, 0], "back": [0, 0, 0], "hand": [0, 90, 0], "balloon": [0, 180, 0]}[slot])):
            show(s, rot, *fit(ops, rot, 15))
    show("head", [0, 0, 0], [0, -53, 7] if slot == "back" else [0, opt.get("lift", 0), 0], opt.get("scale", 1.6))
    show("ground", [0, 0, 0], [0, 3 if slot == "back" else 0, 0], 0.4)
    for side in ("righthand", "lefthand"):
        if slot == "hand":
            # x rotation 0 points the model's top forward out of the fist, 90 points it up; the raised arm adds about 18
            third, first = {"club": (([15, 0, 0], [0, -1, 0.5], 0.8), ([10, 70, 0], [1, 0.5, 0.5], 0.5)),
                            "cup": (([72, 0, 0], [0, 1.5, 1], 0.8), ([0, 35, 0], [1, 2, 0], 0.6))}[opt.get("hold", "club")]
            show(f"thirdperson_{side}", *third)
            show(f"firstperson_{side}", *first)
        else:
            show(f"thirdperson_{side}", [75, 45, 0], [0, 2.5, 1.5], 0.3)
            show(f"firstperson_{side}", [0, 120, 0], [0, 0, 0], 0.3)

    key = f"xmaslegacy/cosmetics/{name}"
    out = PACK / f"models/{key}.json"
    bb("export", m, out)
    bb("texture-export", m, 0, PACK / f"textures/{key}.png")
    model = json.loads(out.read_text(encoding="utf-8"))
    model["textures"] = dict.fromkeys(model["textures"], key)  # bbcli only writes the texture's bare name
    out.write_text(json.dumps(model), encoding="utf-8")
    if slot == "back": first_person(model, PACK / f"models/{key}_firstperson.json")
    yaw = {"head": 25, "back": 205, "hand": 115, "balloon": 25}[slot]
    if "anim" in opt: animate(m, name, model, yaw, *opt["anim"])
    bb("render", m, "--yaw", yaw, "--pitch", 15, "--size", 512, "--out", d / f"{name}_preview.png")
    bad = bb("validate", m)["issues"] + [i for i in bb("critique", m)["issues"] if i["level"] == "warn"]
    print(name, "ok" if not bad else json.dumps(bad, ensure_ascii=False, indent=1))


if __name__ == "__main__":
  for it in ITEMS:
    if len(sys.argv) < 2 or it.__name__ in sys.argv[1:]: build(it)
