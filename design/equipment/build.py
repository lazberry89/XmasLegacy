"""Equipment skins: one set is a sword, axe, pickaxe, shovel and hoe. Builds <id>/<id>.bbmodel with bbcli and exports it to
XmasResourcePack/oraxen. The tool stands on y with its grip at 8,8,8 and its working edge facing -z; the flat side faces x.
Usage: python build.py [id ...]"""
import json, sys
from fnmatch import fnmatch
from math import cos, radians, sin
from pathlib import Path

from PIL import Image, ImageColor, ImageDraw

sys.path.insert(0, str(Path(__file__).parent / "../cosmetics"))
from build import BERRY, FUR, GOLD, ICE, PACK, auto, bb, cube, fit, pal

import frost

HERE = Path(__file__).parent
def part(name, t, y, z, rot=0, o=None):
    """A cube t thick to both sides of the flat plane x = 8, turned around x at o = (y, z); a negative turn tips its top to the front.
    Parts that overlap need different t, or their flat sides flicker."""
    return cube(name, [8 - t, y[0], z[0]], [8 + t, y[1], z[1]], rot, o and [8, *o], "x")


def pair(name, t, y, z, rot=0, o=None):
    """The part at the front edge and its mirror image at the back."""
    return [part(name + "_f", t, y, z, rot, o), part(name + "_b", t, y, (16 - z[1], 16 - z[0]), -rot, o and (o[0], 16 - o[1]))]


def diamond(name, t, y, z, side):
    return part(name, t, (y - side / 2, y + side / 2), (z - side / 2, z + side / 2), 45, (y, z))


BLADE = [(12, 14.4, 1.9), (14.2, 20, 1.75), (19.8, 25.4, 1.65), (25.2, 29.4, 1.5), (29.2, 31.4, 1.15), (31.2, 32.8, 0.72)]
SCOOP = [(18.6, 19.8, 2.7), (19.6, 24.6, 3.4), (24.4, 26, 2.8), (25.8, 27.2, 1.75)]


def bevel(slices, edge, body, core, t=1):
    """Slices (from, to, half width) of a blade lying on z = 8: a thin edge, the body and a thicker core. A material can be a list, one a slice."""
    def of(m, i): return m if isinstance(m, str) else m[i % len(m)]
    out = []
    for i, (a, b, w) in enumerate(slices):
        k = t * (1 - 0.016 * i)
        out += [part(f"{of(edge, i)}_e{i}", 0.32 * k, (a, b), (8 - w, 8 + w)), part(f"{of(body, i)}_m{i}", 0.58 * k, (a + 0.02, b + 0.03), (8 - w * 0.72, 8 + w * 0.72)), part(f"{of(core, i)}_c{i}", 0.76 * k, (a + 0.04, b + 0.05), (8 - w * 0.26, 8 + w * 0.26))]
    return out


def sword(shaft, grip, guard, end, edge, body, core, tip=None, blade=BLADE):
    top, w = blade[-1][1], blade[-1][2]
    return [part(f"{shaft}_pommel", 1.05, (1.2, 2.8), (6.95, 9.05)), part(f"{shaft}_grip", 0.8, (2.6, 10.8), (7.2, 8.8)), part(grip, 0.98, (3.8, 9), (7.02, 8.98)),
            part(f"{guard}_guard", 1.2, (10.4, 12.4), (6.2, 9.8)), *pair(f"{guard}_arm", 0.98, (10.7, 12.1), (3.4, 6.4)), *pair(f"{end}_end", 0.86, (10.9, 12.9), (2.6, 3.6)),
            *bevel(blade, edge, body, core), diamond(f"{tip or edge}_point", 0.27, top, 8, w * 1.38)]


def axe(head, neck, b1, b2, edge, back=None):
    """head is None where a plush head stands in for the block."""
    block = [part(f"{head}_head", 1.22, (16.95, 22), (6.2, 9.8)), part(f"{back or head}_back", 0.95, (17.8, 21.2), (9.6, 11))] if head else []
    return [*block, part(f"{neck}_neck", 1, (17.3, 21.9), (4.2, 6.4)), part(f"{b1}_b1", 0.76, (16.7, 22.3), (2.5, 4.4)), part(f"{b2}_b2", 0.52, (15.8, 22.8), (1.2, 2.7)), part(f"{edge}_edge", 0.3, (15.1, 23.3), (0, 1.4))]


def shovel(socket, edge, body, core, scoop=SCOOP): return [part(f"{socket}_socket", 1.15, (16.4, 19.6), (6.6, 9.4)), *bevel(scoop, edge, body, core)]


def hoe(head, arm, blade, edge, back=None):
    o = (20, 2)
    block = [part(f"{head}_head", 1.22, (18.45, 21.6), (6.2, 9.8)), part(f"{back or head}_back", 0.85, (19.1, 20.9), (9.6, 11))] if head else []
    return [*block, part(f"{arm}_arm", 0.95, (18.9, 21.3), (2.2, 6.4)), part(f"{blade}_blade", 1.1, (17.2, 21.2), (0, 2.7), -22.5, o), part(f"{edge}_edge", 0.72, (15.9, 17.4), (0.1, 2.6), -22.5, o), part(f"{edge}_tip", 0.42, (14.8, 16.1), (0.3, 2.4), -22.5, o)]


def thin(ops, k):
    """The same parts, k times as thick."""
    return [op | {"from": [8 - (8 - op["from"][0]) * k, *op["from"][1:]], "to": [8 + (op["to"][0] - 8) * k, *op["to"][1:]]} for op in ops]


def paw(t, y, z, s=1):
    """Pads of a paw, flat on the surface."""
    return [part("pinkpad_palm", t, (y - 1.1 * s, y + 0.5 * s), (z - 1.1 * s, z + 1.1 * s)), *[part(f"pinkpad_toe{i}", t - 0.01, (y + (1 + 0.35 * (i == 1)) * s, y + (1.9 + 0.35 * (i == 1)) * s), (z + (d - 0.4) * s, z + (d + 0.4) * s)) for i, d in enumerate((-1.2, 0, 1.2))]]


CANDY = [("red_*", auto("#d0303c", "--contrast", "0.2", "--highlight", "0.5", "--ao", "0.2")), ("white_*", FUR), ("green_*", auto("#2f8f55", "--contrast", "0.25", "--highlight", "0.5", "--ao", "0.3"))]


def cane(top):
    """A striped candy stick with a green grip."""
    stick = [part(f"{('red', 'white')[i % 2]}_stick{i}", 0.8, (2 + 1.5 * i, min(3.5 + 1.5 * i, top)), (7.2, 8.8)) for i in range(int((top - 2) / 1.5 + 0.99))]
    return [*stick, part("green_wrap", 1, (5.5, 10), (7, 9)), part("red_pommel", 1.1, (0.8, 2.4), (6.9, 9.1))]


def candy_sword():
    stripes = [part(f"red_stripe{i}", 0.8 - 0.012 * i, (13.4 + 3 * i, 14.7 + 3 * i), (6.35 + 0.05 * i, 9.65 - 0.05 * i), 22.5, (14 + 3 * i, 8)) for i in range(6)]
    return [*sword("white", "green_wrap", "red", "white", "white", "white", "white", "red"), *stripes]


def candy_axe(): return [*cane(23), *axe("white", "red", "white", "red", "white", "red")]


def candy_pickaxe():
    return [
        *cane(22.4), part("white_head", 1.2, (18.45, 21.6), (6, 10)), part("red_gem", 1.5, (19.1, 20.9), (7.1, 8.9)),
        *pair("red_arm", 1, (18.9, 21.2), (3.6, 6.4), -22.5, (20, 6)), *pair("white_arm", 0.95, (18.95, 21.1), (1.2, 3.7), -22.5, (20, 6)),
        *pair("red_tip", 0.85, (17.5, 19.2), (-0.2, 2.1), -45, (18.8, 2)), *pair("white_tip", 0.7, (17.7, 18.9), (-2.2, -0.1), -45, (18.8, 2)),
    ]


def candy_shovel(): return [*cane(18), *shovel("red", "white", "white", "white"), *[part(f"red_stripe{i}", 0.82 - 0.012 * i, (20 + 2.1 * i, 21 + 2.1 * i), (5.9 + 0.3 * i * (i > 1), 10.1 - 0.3 * i * (i > 1)), 22.5, (20.5 + 2.1 * i, 8)) for i in range(3)]]


def candy_hoe(): return [*cane(22.4), *hoe("white", "red", "white", "red", "red")]


LAVA = pal("#ffe08a,#ffb13b,#f5741f,#c93a12", "--contrast", "0.5")
MAGMA = [("char*", auto("#4a3530", "--contrast", "0.4", "--pattern", "grain", "--pattern-scale", "2")), ("wrap", auto("#7c3325", "--pattern", "stripes", "--pattern-scale", "2")),
         ("obs_*", pal("#5d5068,#40374d,#2c2537,#1d1826", "--contrast", "0.45", "--highlight", "0.5", "--ao", "0.3")), ("lava_*", LAVA)]


def charred(top):
    return [part("char", 0.75, (2, top), (7.25, 8.75)), part("wrap", 1, (5.5, 10), (7, 9)), part("obs_pommel", 1.1, (0.8, 2.6), (6.9, 9.1))]


def magma_sword():
    cracks = [part(f"lava_crack{i}", 0.82 - 0.01 * i, y, (z, z + 0.5)) for i, (y, z) in enumerate((((12.6, 17.4), 7.7), ((17, 20.6), 8.1), ((20.2, 24.8), 7.6), ((24.4, 28.8), 7.9)))]
    return [*sword("char", "wrap", "obs", "obs", "obs", "obs", "obs"), *cracks, *[part(f"lava_branch{i}", 0.84, (y, y + 0.5), z) for i, (y, z) in enumerate(((16.8, (8, 9.1)), (20.3, (7, 8.2)), (24.5, (7.95, 8.9))))]]


def magma_axe(): return [*charred(23), *axe("obs", "obs", "obs", "obs", "lava"), part("lava_crack1", 1.26, (19.2, 19.8), (6.6, 9)), part("lava_crack2", 1.05, (18.9, 19.5), (4.3, 6.7)), part("lava_crack3", 0.8, (19.2, 20.6), (3.4, 3.9)), part("lava_crack4", 0.81, (19.05, 19.55), (1.8, 4.35))]


def magma_pickaxe():
    return [
        *charred(21), part("obs_band", 1.4, (17.2, 18.4), (6.8, 9.2)), part("obs_head", 1.3, (18.3, 21.6), (5.9, 10.1)), part("lava_gem", 1.65, (19.1, 20.9), (7.1, 8.9)),
        *pair("obs_arm", 1.05, (18.7, 21.2), (1.4, 6.4), -22.5, (20, 6)), *pair("lava_ridge", 0.6, (20.6, 21.9), (1.8, 5.8), -22.5, (20, 6)), *pair("lava_tip", 0.75, (17.5, 19.1), (-2.4, 2.1), -45, (18.8, 2)),
    ]


def magma_shovel(): return [*charred(18), *shovel("obs", "obs", "obs", "obs"), part("lava_crack1", 0.81, (19, 22.4), (7.6, 8.1)), part("lava_crack2", 0.8, (22, 25), (8, 8.5)), part("lava_crack3", 0.79, (21.85, 22.35), (6.4, 8.45)), part("lava_crack4", 0.78, (21, 22.3), (6.2, 6.7))]


def magma_hoe(): return [*charred(22.4), *hoe("obs", "obs", "obs", "lava"), part("lava_crack1", 1.26, (19.8, 20.4), (6.6, 9)), part("lava_crack2", 1, (19.7, 20.2), (3, 6.6))]


HOLLY = [("bark*", auto("#80573a", "--contrast", "0.45", "--pattern", "grain", "--pattern-scale", "2")), ("wrap", auto("#b8323a", "--pattern", "stripes", "--pattern-scale", "2")),
         ("leaf_*", auto("#58ab62", "--contrast", "0.4", "--border", "1", "--border-color", "#34764a")), ("berry_*", BERRY), ("gold_*", GOLD)]


def branch(top):
    return [part("bark", 0.75, (2, top), (7.25, 8.75)), part("wrap", 1, (5.5, 10), (7, 9)), part("bark_knob", 1.05, (0.8, 2.6), (6.95, 9.05))]


def berries(y):
    return [part("berry_a", 1.45, (y, y + 1.2), (6.9, 8.1)), part("berry_b", 1.4, (y + 0.4, y + 1.6), (8, 9.2))]


def holly_sword():
    leaf = [(12, 13.6, 1.5), (13.4, 15.6, 2.2), (15.4, 17.4, 1.6), (17.2, 19.6, 2.15), (19.4, 21.4, 1.5), (21.2, 23.6, 2), (23.4, 25.4, 1.35), (25.2, 27.4, 1.75), (27.2, 29.6, 1.15), (29.4, 31.4, 0.75)]  # its spiky outline
    return [*sword("bark", "wrap", "bark", "leaf", "leaf", "leaf", "gold", blade=leaf), *berries(10.6)]


def holly_axe(): return [*branch(23), *axe("bark", "leaf", "leaf", "leaf", "leaf"), part("gold_rib", 1.06, (19.3, 19.9), (1.3, 6.45)), *berries(18.7)]


def holly_pickaxe():
    return [
        *branch(21.6), part("bark_head", 1.2, (18.3, 21.4), (6, 10)), *berries(18.6), *pair("leaf_arm", 0.9, (18.7, 21.3), (1.6, 6.4), -22.5, (20, 6)),
        *pair("gold_tip", 0.7, (17.6, 19), (-2.4, 2.1), -45, (18.8, 2)), *pair("gold_rib", 1, (19.7, 20.3), (1.8, 6.3), -22.5, (20, 6)),
    ]


def holly_shovel(): return [*branch(18), *shovel("bark", "leaf", "leaf", "gold", [(18.6, 19.8, 1.9), (19.6, 21.4, 3.2), (21.2, 22.4, 2.6), (22.2, 24, 3.1), (23.8, 25.3, 2.2), (25.1, 26.8, 1.3)]), *berries(17.2)]


def holly_hoe(): return [*branch(22.4), *hoe("bark", "leaf", "leaf", "leaf"), part("gold_rib", 1, (19.8, 20.4), (2.3, 6.5)), *berries(19.2)]


MOON = [("night_*", pal("#5566ad,#3d4b8a,#2c3769,#1f284f", "--contrast", "0.4", "--highlight", "0.5", "--ao", "0.3")), ("wrap", auto("#6d56a6", "--pattern", "stripes", "--pattern-scale", "2")),
        ("gold_*", GOLD), ("moon_*", pal("#fff4cc,#f8e2a0,#e9c877,#c9a357", "--contrast", "0.35", "--highlight", "0.5"))]


def wand(top):
    return [part("night_shaft", 0.75, (2, top), (7.25, 8.75)), part("wrap", 1, (5.5, 10), (7, 9)), part("gold_pommel", 1.1, (1, 2.4), (6.9, 9.1))]


def moon_sword(): return [*sword("night", "wrap", "gold", "gold", "moon", "night", "night"), diamond("moon_gem", 1.35, 11.4, 8, 1.3)]


def moon_axe():
    return [*wand(23), part("night_head", 1.22, (17, 22), (6.2, 9.8)), part("night_back", 0.95, (17.8, 21.2), (9.6, 11)), diamond("moon_gem", 1.35, 19.5, 8, 1.7), part("night_neck", 1, (17.9, 21.1), (4, 6.4)),
            part("moon_c1", 0.76, (17.2, 21.8), (2.6, 4.2)), part("moon_c2", 0.6, (15.8, 23.2), (1.3, 2.8)), part("moon_c3", 0.4, (14.6, 24.4), (0.4, 1.6)), *[part(f"moon_horn{i}", 0.38, y, (1, 2.4)) for i, y in enumerate(((23.6, 25.4), (13.6, 15.4)))]]


def moon_pickaxe():
    return [
        *wand(21.8), part("gold_band", 1.35, (17, 18.2), (6.8, 9.2)), part("night_head", 1.2, (18.3, 21.5), (6, 10)), diamond("moon_gem", 1.55, 19.9, 8, 1.9), *pair("moon_arm", 0.95, (18.7, 21.2), (1.4, 6.4), -22.5, (20, 6)),
        *pair("gold_rim", 0.6, (20.8, 21.8), (1.8, 6), -22.5, (20, 6)), *pair("moon_tip", 0.75, (17.4, 19.1), (-1.6, 2.1), -45, (18.8, 2)), *pair("moon_end", 0.55, (17.7, 18.7), (-3, -1.5), -45, (18.8, 2)),
    ]


def moon_shovel():
    disc = [(18.8, 20, 2), (19.8, 21.4, 2.9), (21.2, 24.6, 3.4), (24.4, 26, 2.9), (25.8, 27, 2)]
    return [*wand(18), *shovel("night", "moon", "moon", "moon", disc), part("gold_crater1", 0.8, (22.8, 24), (6.4, 7.6)), part("gold_crater2", 0.79, (21, 21.8), (8.8, 9.6)), part("gold_crater3", 0.78, (24.6, 25.2), (8.4, 9))]


def moon_hoe(): return [*wand(22.4), *hoe("night", "night", "moon", "moon"), diamond("moon_gem", 1.35, 20, 8, 1.5)]


GINGER = [("cookie_*", pal("#dda066,#c5854a,#ab6c37,#8d552b", "--contrast", "0.4", "--ao", "0.25", "--highlight", "0.3")), ("icing_*", FUR), ("wrap", auto("#c9363f", "--pattern", "stripes", "--pattern-scale", "2")),
          ("red_*", BERRY), ("green_*", auto("#3fa05c", "--contrast", "0.2", "--highlight", "0.6"))]


def biscuit(top):
    return [part("cookie_shaft", 0.75, (2, top), (7.25, 8.75)), part("wrap", 1, (5.5, 10), (7, 9)), part("icing_pommel", 1.1, (0.9, 2.6), (6.9, 9.1))]


def ginger_sword():
    zigzag = [part(f"icing_zig{i}", 0.82 - 0.01 * i, (14.2 + 2.2 * i, 14.7 + 2.2 * i), (6.9, 9.1), (22.5, -22.5)[i % 2], (14.45 + 2.2 * i, 8)) for i in range(7)]
    return [*sword("cookie", "wrap", "cookie", "icing", "icing", "cookie", "cookie"), part("red_button", 1.35, (10.9, 11.9), (7.5, 8.5)), *zigzag]


def ginger_axe(): return [*biscuit(23), *axe("cookie", "cookie", "cookie", "cookie", "icing"), part("icing_top", 1.3, (21.2, 22.15), (6.1, 9.9)), part("icing_drip1", 1.29, (20.2, 21.4), (6.6, 7.5)), part("icing_drip2", 1.28, (20.6, 21.4), (8.4, 9.2)), part("red_button", 1.1, (18.8, 19.8), (4.9, 5.9)), part("green_button", 0.86, (18.8, 19.8), (2.9, 3.9))]


def ginger_pickaxe():
    return [
        *biscuit(20), part("cookie_head", 1.6, (17.8, 22.4), (5.7, 10.3)), *pair("icing_eye", 1.75, (20.2, 21.2), (6.5, 7.4)), part("icing_smile", 1.75, (18.7, 19.2), (7, 9)), *pair("icing_smirk", 1.74, (19.1, 19.7), (6.6, 7.1)),
        part("red_nose", 1.85, (19.5, 20.2), (7.6, 8.4)), part("icing_hair", 1.7, (22, 22.9), (6.1, 9.9)),
        *pair("cookie_arm", 1, (18.8, 21.2), (1.6, 6.2), -22.5, (20, 6)), *pair("icing_drip", 1.1, (20.5, 21.6), (2, 5.8), -22.5, (20, 6)), *pair("icing_tip", 0.8, (17.5, 19.2), (-1.8, 2.1), -45, (18.8, 2)),
        *pair("green_dot", 1.15, (19.4, 20.3), (3.4, 4.3), -22.5, (20, 6)), part("red_scarf", 1.45, (16.6, 17.9), (6.6, 9.4)),
    ]


def ginger_shovel(): return [*biscuit(18), *shovel("cookie", "icing", "cookie", "cookie"), *pair("icing_eye", 0.84, (23, 23.9), (6.5, 7.3)), part("icing_smile", 0.84, (21.2, 21.7), (7, 9)), *pair("icing_smirk", 0.83, (21.5, 22.2), (6.4, 7.1)), part("red_button", 1.25, (17.5, 18.4), (7.5, 8.5))]


def ginger_hoe(): return [*biscuit(22.4), *hoe("cookie", "cookie", "cookie", "icing"), part("icing_top", 1.3, (20.9, 21.75), (6.1, 9.9)), part("icing_drip1", 1.29, (20, 21), (6.7, 7.5)), part("icing_drip2", 1.28, (20.3, 21), (8.5, 9.2)), part("red_button", 1.04, (19.6, 20.5), (3.9, 4.8))]


def glow_ramp(light, *more): return pal(light, "--contrast", "0.4", "--highlight", "0.4", *more)


AURORA = [("frost_*", pal("#eef4fc,#d3dfee,#b3c3da,#8fa1c0", "--contrast", "0.35", "--ao", "0.3", "--highlight", "0.4")), ("wrap", auto("#3c4c8c", "--pattern", "stripes", "--pattern-scale", "2")),
          ("a_green*", glow_ramp("#c9ffd9,#7ff0ab,#45d38c,#2bab78")), ("a_teal*", glow_ramp("#bdfcf3,#6fe8dd,#3cc4cb,#2a9bb0")), ("a_blue*", glow_ramp("#c4dcff,#86b2fa,#5c87ea,#4364c6")),
          ("a_violet*", glow_ramp("#e2ccff,#bd96f8,#9869e4,#774bc0")), ("a_pink*", glow_ramp("#ffd0ee,#fa9bd6,#e46bb9,#bd4b98"))]
BANDS = ["green", "teal", "blue", "violet", "pink"]


def staff(top):
    return [part("frost_shaft", 0.75, (2, top), (7.25, 8.75)), part("wrap", 1, (5.5, 10), (7, 9)), part("frost_pommel", 1.1, (1, 2.6), (6.9, 9.1))]


def aurora_sword():
    c = [f"a_{b}" for b in ("green", "green", "teal", "blue", "violet", "pink")]
    return [*sword("frost", "wrap", "frost", "frost", c, c, c, "a_pink"), diamond("a_green_gem", 1.35, 11.4, 8, 1.3)]


def aurora_axe(): return [*staff(23), *axe("frost", "a_green", "a_teal", "a_blue", "a_violet"), diamond("a_green_gem", 1.35, 19.5, 8, 1.6)]


def aurora_pickaxe():
    return [
        *staff(21.4), part("frost_band", 1.35, (17, 18.2), (6.8, 9.2)), part("frost_head", 1.2, (18.3, 21.5), (6, 10)), diamond("a_green_gem", 1.55, 19.9, 8, 1.9),
        *pair("a_green_arm", 1, (18.7, 21.3), (4.2, 6.4), -22.5, (20, 6)), *pair("a_teal_arm", 0.95, (18.8, 21.2), (2.6, 4.4), -22.5, (20, 6)), *pair("a_blue_arm", 0.9, (18.9, 21), (1, 2.8), -22.5, (20, 6)),
        *pair("a_violet_tip", 0.8, (17.4, 19.2), (-0.8, 1.9), -45, (18.8, 2)), *pair("a_pink_tip", 0.65, (17.7, 18.9), (-2.6, -0.6), -45, (18.8, 2)),
    ]


def aurora_shovel():
    c = ["a_green", "a_teal", "a_blue", "a_violet", "a_pink"]
    return [*staff(18), *shovel("frost", c, c, c, [(18.6, 19.8, 2.5), (19.6, 22, 3.1), (21.8, 24.2, 3.15), (24, 25.5, 2.55), (25.3, 26.6, 1.6)])]


def aurora_hoe(): return [*staff(22.4), *hoe("frost", "a_green", "a_teal", "a_blue"), diamond("a_green_gem", 1.35, 20, 8, 1.5)]


PINK = pal("#ffd9e8,#ffb3d1,#f78bb6,#df6a9b", "--contrast", "0.35", "--highlight", "0.5", "--ao", "0.2")
HEART = [("pink_*", PINK), ("rose_*", auto("#ec4f8b", "--contrast", "0.25", "--highlight", "0.6", "--ao", "0.2")), ("pearl_*", pal("#ffffff,#fdf3f8,#f3e0ec,#e2c8da", "--contrast", "0.3", "--highlight", "0.4", "--ao", "0.2")),
         ("wrap", auto("#f59ac0", "--pattern", "stripes", "--pattern-scale", "2")), ("gold_*", GOLD)]


def heart(name, t, y, z, u, up=1):
    """A 7 by 6 pixel heart of unit u around (y, z); up = -1 turns its point to the top."""
    rows = [(0, 2, 3.5), (-1, 0, 2.5), (-2, -1, 1.5), (-3, -2, 0.5)]
    box = [(a, b, -w, w) for a, b, w in rows] + [(2, 3, -2.5, -0.5), (2, 3, 0.5, 2.5)]
    return [part(f"{name}{i}", t, sorted((y + up * a * u, y + up * b * u)), (z + c * u, z + d * u)) for i, (a, b, c, d) in enumerate(box)]


def wand_pink(top):
    return [part("pearl_shaft", 0.75, (2.4, top), (7.25, 8.75)), part("wrap", 1, (5.5, 10), (7, 9)), part("gold_pommel", 1.05, (2.6, 3.5), (7, 9)), *heart("rose_pom", 0.9, 1.5, 8, 0.42)]


def heart_sword(): return [*sword("pearl", "wrap", "pearl", "rose", "pearl", "pink", "pink", "pink"), *heart("rose_guard", 1.35, 11.4, 8, 0.4)]


def heart_axe(): return [*wand_pink(23), *axe("pearl", "pink", "pink", "pink", "rose"), *heart("rose_gem", 1.36, 19.5, 8, 0.45)]


def heart_pickaxe():
    return [
        *wand_pink(22.4), part("pearl_head", 1.22, (18.5, 21.6), (6, 10)), *heart("rose_gem", 1.36, 20, 8, 0.42), *pair("pink_arm", 1, (18.8, 21.2), (1.4, 6.4), -22.5, (20, 6)),
        *pair("pink_tip", 0.82, (17.5, 19.3), (-0.8, 2.3), -45, (18.8, 2)), *pair("rose_end", 0.62, (17.9, 18.9), (-2.4, -0.7), -45, (18.8, 2)),
    ]


def heart_shovel(): return [*wand_pink(18), *shovel("pearl", "rose", "pink", "pink"), *heart("pearl_gem", 0.86, 22.2, 8, 0.5)]


def heart_hoe(): return [*wand_pink(22.4), *hoe("pearl", "pink", "pink", "rose"), *heart("rose_gem", 1.36, 20, 8, 0.42)]


def face(fur, y, z, s=1):
    """A plush head seen from both flat sides: fur, muzzle, nose, eyes and blush. Ears are added by the animal."""
    def mirrored(name, t, ys, a, b): return [part(f"{name}_f", t, ys, (z - b, z - a)), part(f"{name}_b", t, ys, (z + a, z + b))]
    return [part(f"{fur}_head", 1.9, (y - 2 * s, y + 2 * s), (z - 2.5 * s, z + 2.5 * s)), part(f"{fur}_top", 1.75, (y + 1.9 * s, y + 2.5 * s), (z - 1.9 * s, z + 1.9 * s)), part(f"{fur}_chin", 1.75, (y - 2.5 * s, y - 1.9 * s), (z - 1.9 * s, z + 1.9 * s)),
            part("cream_muzzle", 2.3, (y - 1.5 * s, y + 0.1 * s), (z - 1.05 * s, z + 1.05 * s)), part("black_nose", 2.45, (y - 0.5 * s, y + 0.15 * s), (z - 0.45 * s, z + 0.45 * s)),
            *mirrored("black_eye", 2, (y + 0.2 * s, y + 1.05 * s), 1.05 * s, 1.8 * s), *mirrored("blush", 1.98, (y - 0.8 * s, y - 0.2 * s), 1.4 * s, 2.25 * s)]


PLUSH = [("cream_*", pal("#fff6e6,#fbe9cf,#f0d7b4,#dcbd94", "--contrast", "0.3", "--ao", "0.2")), ("black_*", auto("#33262a", "--contrast", "0.15", "--highlight", "0.5")), ("blush*", auto("#f79bb0", "--contrast", "0.15")),
         ("pinkpad_*", auto("#f7a3b8", "--contrast", "0.2", "--highlight", "0.4"))]
TEDDY = [*PLUSH, ("bear_*", pal("#dcae80,#c99563,#b17d4d,#946339", "--contrast", "0.4", "--ao", "0.25")), ("wrap", auto("#e2788f", "--pattern", "stripes", "--pattern-scale", "2")),
         ("honey_*", pal("#ffe596,#ffcb4d,#f5ab2b,#d9871c", "--contrast", "0.35", "--highlight", "0.7"))]


def bear(y, s=1, z=8):
    ears = [part(f"bear_ear{i}", 1.2, (y + 1.5 * s, y + 3.4 * s), (z + a * s, z + (a + 1.8) * s)) for i, a in enumerate((-2.9, 1.1))]
    inner = [part(f"pinkpad_ear{i}", 1.3, (y + 1.95 * s, y + 2.9 * s), (z + (a + 0.45) * s, z + (a + 1.35) * s)) for i, a in enumerate((-2.9, 1.1))]
    return [*face("bear", y, z, s), *ears, *inner]


def cuddly(top, pommel="bear"):
    return [part("cream_shaft", 0.75, (2, top), (7.25, 8.75)), part("wrap", 1, (5.5, 10), (7, 9)), part(f"{pommel}_pommel", 1.2, (0.6, 2.8), (6.8, 9.2)), part("pinkpad_pommel", 1.3, (1.2, 2.2), (7.4, 8.6))]


def teddy_sword(): return [*sword("cream", "wrap", "bear", "bear", "honey", "honey", "honey"), *thin(bear(11.7, 0.74), 0.75)]


def teddy_axe(): return [*cuddly(18), *bear(19.5), *axe(None, "honey", "honey", "honey", "cream")]


def teddy_pickaxe():
    return [
        *cuddly(18.4), *bear(19.6), *pair("bear_arm", 1.1, (18.4, 20.8), (1.6, 5.8), -22.5, (20, 6)), *pair("cream_cuff", 1.2, (18.2, 21), (2.2, 3.2), -22.5, (20, 6)), *pair("bear_paw", 1, (16.9, 19.2), (-1.8, 2), -45, (18.6, 2)),
        *pair("pinkpad_paw", 1.1, (17.5, 18.6), (-1.2, 0), -45, (18.6, 2)),
    ]


def teddy_shovel(): return [*cuddly(18), *shovel("cream", "bear", "bear", "bear"), *paw(0.86, 21.8, 8)]


def teddy_hoe(): return [*cuddly(18.4), *bear(20), *hoe(None, "bear", "bear", "cream"), part("pinkpad_paw", 1.2, (18.2, 19.6), (0.7, 2), -22.5, (20, 2))]


BUNNY = [*PLUSH, ("bunny_*", pal("#ffffff,#f8f2f8,#eae0ee,#d3c5dc", "--contrast", "0.3", "--ao", "0.25")), ("wrap", auto("#b79ae0", "--pattern", "stripes", "--pattern-scale", "2")),
         ("carrot_*", pal("#ffb866,#ff9838,#ee7a22,#cc5d14", "--contrast", "0.35", "--highlight", "0.5")), ("leaf_*", auto("#6cc46a", "--contrast", "0.35", "--highlight", "0.4"))]


def bunny(y, s=1, z=8):
    return face("bunny", y, z, s)


def ears(y, length=3.6):
    """Short ears standing straight up from a head whose top is at y."""
    return [*pair("bunny_ear", 0.9, (y - 0.5, y + length), (6, 7.5)), *pair("pinkpad_ear", 1, (y, y + length - 0.7), (6.4, 7.1))]


def bunny_sword():
    carrot = [(12.6, 16.6, 1.9), (16.4, 20.6, 1.7), (20.4, 24.4, 1.45), (24.2, 27.6, 1.15), (27.4, 30.4, 0.85), (30.2, 32, 0.5)]
    return [*sword("cream", "wrap", "bunny", "pinkpad", "carrot", "carrot", "carrot", blade=carrot), part("leaf_base", 0.95, (12.2, 13.4), (6.3, 9.7)), *[part(f"cream_line{i}", 0.8 - 0.012 * i, (y, y + 0.45), z) for i, (y, z) in enumerate(((15.6, (7.9, 9.3)), (18.8, (6.6, 7.9)), (22.2, (8, 9.1))))]]


def bunny_axe(): return [*cuddly(18, "bunny"), *bunny(19.5), *ears(22), *axe(None, "carrot", "carrot", "carrot", "cream")]


def bunny_pickaxe():
    return [
        *cuddly(18.4, "bunny"), *bunny(19.2), *pair("bunny_ear", 0.95, (19.4, 21.9), (1.4, 6.6), -22.5, (20.8, 6.4)), *pair("pinkpad_ear", 1.05, (20, 21.2), (1.6, 5.6), -22.5, (20.8, 6.4)),
        *pair("bunny_tip", 0.85, (17.8, 20), (-2, 1.9), -45, (19.4, 1.8)), *pair("pinkpad_tip", 0.95, (18.4, 19.4), (-1.2, 1.4), -45, (19.4, 1.8)),
    ]


def bunny_shovel():
    carrot = [(18.8, 20, 2.6), (19.8, 22.4, 3), (22.2, 24.2, 2.4), (24, 25.8, 1.7), (25.6, 27.2, 0.95)]
    return [*cuddly(18, "bunny"), *shovel("leaf", "carrot", "carrot", "carrot", carrot), *[part(f"cream_line{i}", 0.84 - 0.012 * i, (y, y + 0.45), z) for i, (y, z) in enumerate(((20.8, (8.4, 10.1)), (22.6, (6.4, 7.8))))]]


def bunny_hoe(): return [*cuddly(18.4, "bunny"), *bunny(20), *ears(22.5, 2.8), *hoe(None, "bunny", "bunny", "pinkpad")]


PETAL = pal("#fff2f7,#ffd6e6,#ffb3d0,#ee8ab3", "--contrast", "0.35", "--highlight", "0.5", "--ao", "0.2")
LEAF = auto("#6cb85f", "--contrast", "0.35", "--highlight", "0.4")
SAKURA = [("bark_*", auto("#6a473c", "--contrast", "0.4", "--pattern", "grain", "--pattern-scale", "2")), ("petal_*", PETAL), ("deep_*", auto("#ea6f9f", "--contrast", "0.25", "--highlight", "0.5")), ("core_*", auto("#f9d65c", "--highlight", "0.6")),
          ("leaf_*", LEAF), ("wrap", auto("#b8406a", "--pattern", "stripes", "--pattern-scale", "2"))]


def blossom(name, t, y, z, u):
    """A five-petalled flower around (y, z)."""
    sides = (-0.3, 1.5, 0.75, 2.7), (-2.3, -0.2, 0.15, 2)
    return [part(f"petal_{name}t", t, (y + 0.5 * u, y + 2.7 * u), (z - 0.95 * u, z + 0.95 * u)),
            *[part(f"petal_{name}{i}{k}", t - 0.06 * (i + 1) - 0.02 * (k == "b"), (y + a * u, y + b * u), (z + c * u, z + d * u) if k == "b" else (z - d * u, z - c * u)) for i, (a, b, c, d) in enumerate(sides) for k in "fb"],
            part(f"deep_{name}", t + 0.08, (y - 0.8 * u, y + 0.9 * u), (z - 0.85 * u, z + 0.85 * u)), part(f"core_{name}", t + 0.18, (y - 0.4 * u, y + 0.5 * u), (z - 0.45 * u, z + 0.45 * u))]


def cherry(top):
    return [part("bark_shaft", 0.75, (2, top), (7.25, 8.75)), part("wrap", 1, (5.5, 10), (7, 9)), part("bark_pommel", 1.1, (1, 2.6), (6.9, 9.1))]


def sakura_sword(): return [*sword("bark", "wrap", "bark", "leaf", "petal", "petal", "deep"), *blossom("guard", 1.4, 11.5, 8, 0.68)]


def sakura_axe(): return [*cherry(23), *axe("bark", "petal", "petal", "petal", "deep"), *blossom("gem", 1.42, 19.4, 8, 0.75)]


def sakura_pickaxe():
    return [
        *cherry(21.4), part("bark_head", 1.1, (18.6, 21.3), (6.1, 9.9)), *blossom("gem", 1.5, 20, 8, 0.8), *pair("bark_arm", 0.9, (19, 21), (1.6, 6.4), -22.5, (20, 6)), *pair("deep_cuff", 1, (18.6, 21.2), (1, 2.2), -22.5, (20, 6)),
        *pair("petal_tip", 0.8, (17.2, 19.3), (-0.6, 2), -45, (18.8, 2)), *pair("petal_end", 0.65, (17.6, 18.9), (-2.5, -0.4), -45, (18.8, 2)),
    ]


def sakura_shovel(): return [*cherry(18), *shovel("bark", "petal", "petal", "deep", [(18.6, 19.8, 1.8), (19.6, 21.6, 2.6), (21.4, 25, 3.1)]), *pair("petal_lobe", 0.45, (24.8, 26.2), (5.2, 7.6))]


def sakura_hoe(): return [*cherry(22.4), *hoe("bark", "bark", "petal", "deep"), *blossom("gem", 1.42, 20, 8, 0.7)]


CAT = [*PLUSH, ("cat_*", pal("#ffd9a0,#fbbd74,#ee9c4f,#cb7833", "--contrast", "0.3", "--ao", "0.25")), ("stripe_*", auto("#c96f2c", "--contrast", "0.2")), ("wrap", auto("#3fa9a0", "--pattern", "stripes", "--pattern-scale", "2"))]


def cat(y, s=1, z=8):
    def two(name, t, ys, a, b): return [part(f"{name}_f", t, (y + ys[0] * s, y + ys[1] * s), (z - b * s, z - a * s)), part(f"{name}_b", t, (y + ys[0] * s, y + ys[1] * s), (z + a * s, z + b * s))]
    return [*face("cat", y, z, s), *two("cat_ear", 1.2, (1.6, 3.2), 0.8, 2.6), *two("cat_eartip", 1.1, (3.1, 4.1), 1.5, 2.55), *two("pinkpad_ear", 1.3, (2.1, 3.1), 1.25, 2.1), part("stripe_m", 1.96, (y + 1.2 * s, y + 2.55 * s), (z - 0.22 * s, z + 0.22 * s)),
            *two("stripe_s", 1.95, (1.5, 2.55), 0.65, 1.05)]


def cat_sword():
    """The blade is a tabby's tail, striped and with a cream tip."""
    body = ["cat", "stripe", "cat", "stripe", "cat", "stripe", "cat", "stripe", "cream", "cream"]
    tail = [(12, 15, 1.75), (14.8, 16, 1.8), (15.8, 19, 1.75), (18.8, 20, 1.78), (19.8, 23, 1.7), (22.8, 24, 1.72), (23.8, 26.6, 1.6), (26.4, 27.6, 1.64), (27.4, 30.2, 1.4), (30, 32, 0.95)]
    return [*sword("cream", "wrap", "cat", "cream", body, body, body, "cream", tail), *thin(cat(11.7, 0.74), 0.75)]


def cat_axe(): return [*cuddly(18, "cat"), *cat(19.5), *axe(None, "cat", "stripe", "cat", "cream")]


def cat_pickaxe():
    return [
        *cuddly(18.4, "cat"), *cat(19.6), *pair("cat_arm", 1.1, (18.4, 20.8), (1.6, 5.8), -22.5, (20, 6)), *pair("stripe_arm", 1.18, (18.3, 20.9), (3.6, 4.4), -22.5, (20, 6)), *pair("stripe_arm2", 1.17, (18.3, 20.9), (2.2, 3), -22.5, (20, 6)),
        *pair("cream_paw", 1, (16.9, 19.2), (-1.8, 2), -45, (18.6, 2)), *pair("pinkpad_paw", 1.1, (17.4, 18.7), (-0.6, 0.8), -45, (18.6, 2)), *pair("pinkpad_toe", 1.09, (17.4, 18.7), (-1.5, -0.95), -45, (18.6, 2)),
    ]


def cat_shovel(): return [*cuddly(18, "cat"), *shovel("stripe", "cat", "cat", "cat"), *paw(0.86, 21.8, 8)]


def cat_hoe(): return [*cuddly(18.4, "cat"), *cat(20), *hoe(None, "cat", "stripe", "cream")]


RUDOLPH = [*PLUSH, ("deer_*", pal("#c8925e,#ae7444,#8f5a34,#6f4227", "--contrast", "0.35", "--ao", "0.25")), ("antler_*", pal("#f3dfb6,#dfc08a,#c19a62,#987247", "--contrast", "0.35", "--highlight", "0.4")), ("nose", auto("#ff3838", "--contrast", "0.2", "--highlight", "0.8")),
           ("red_*", auto("#cf2f3c", "--contrast", "0.25", "--highlight", "0.5", "--ao", "0.2")), ("white_*", FUR), ("wrap", auto("#2f7f4d", "--pattern", "stripes", "--pattern-scale", "2"))]


def deer(y, s=1, antlers=1):
    """The reindeer's head; antlers scales them, 0 leaves them out."""
    a, top = antlers * s, y + 2.2 * s
    head = [p for p in face("deer", y, 8, s) if p["name"] != "black_nose"]
    out = [*head, part("nose", 2.75, (y - 0.75 * s, y + 0.45 * s), (8 - 0.65 * s, 8 + 0.65 * s)), *pair("deer_ear", 1, (y + 0.9 * s, y + 2.1 * s), (8 - 4.3 * s, 8 - 2.2 * s), 22.5, (y + 1.4 * s, 8 - 2.3 * s))]
    if antlers: out += [*pair("antler_stem", 0.6, (top - 0.4, top + 4.4 * a), (8 - 1.9 * s, 8 - 1.9 * s + 0.95 * a), -22.5, (top, 8 - 1.4 * s)), *pair("antler_tine", 0.5, (top + 1.5 * a, top + 2.3 * a), (8 - 1.9 * s - 2 * a, 8 - 1.7 * s), -22.5, (top, 8 - 1.4 * s)),
                        *pair("antler_up", 0.45, (top + 2 * a, top + 3.5 * a), (8 - 1.9 * s - 2 * a, 8 - 1.9 * s - 1.2 * a), -22.5, (top, 8 - 1.4 * s)), *pair("antler_in", 0.46, (top + 2.9 * a, top + 3.6 * a), (8 - 1.2 * s, 8 - 1.2 * s + 1.3 * a), -22.5, (top, 8 - 1.4 * s))]
    return out


def rudolph_sword(): return [*sword("deer", "wrap", "red", "white", "white", "antler", "antler"), *thin(deer(11.7, 0.74, 0), 0.75)]


def rudolph_axe(): return [*cuddly(18, "deer"), *deer(19.5, 1, 0.65), *axe(None, "red", "antler", "antler", "white")]


def rudolph_pickaxe():
    return [
        *cuddly(18, "deer"), *deer(18.4, 1, 0), *pair("antler_arm", 1, (19.6, 21.5), (2, 7), -22.5, (20.6, 6.8)), *pair("antler_tip", 0.8, (18.4, 20), (-1.8, 2.4), -45, (19.6, 2.2)), *pair("antler_up1", 0.7, (21.2, 24.2), (5, 6.1), -22.5, (20.6, 6.8)), *pair("antler_up2", 0.65, (21.2, 23.6), (2.6, 3.6), -22.5, (20.6, 6.8)),
    ]


def rudolph_shovel(): return [*cuddly(18, "deer"), *shovel("red", "deer", "deer", "deer"), *pair("black_eye", 0.84, (22.8, 23.8), (6.1, 6.9)), part("nose", 1.1, (20.8, 22.2), (7.3, 8.7))]


def rudolph_hoe(): return [*cuddly(18.4, "deer"), *deer(20, 1, 0.65), *hoe(None, "deer", "antler", "white")]


MERMAID = [("shell_*", pal("#fff0ea,#ffd2c6,#fbaea5,#df8488", "--contrast", "0.35", "--highlight", "0.5", "--ao", "0.2")), ("pearl_*", pal("#ffffff,#f6f3fb,#e5dff0,#c8bfdb", "--contrast", "0.3", "--highlight", "0.7")), ("sea_*", pal("#a8f5e6,#62dccf,#35b4b8,#24859a", "--contrast", "0.4", "--highlight", "0.5", "--pattern", "scales", "--pattern-scale", "2")),
           ("fin_*", pal("#e6d0ff,#c3a2f7,#9c78df,#7653b8", "--contrast", "0.4", "--highlight", "0.6")), ("foam_*", pal("#ffffff,#e4fbff,#bdeef7,#8fd3e6", "--contrast", "0.3", "--highlight", "0.5")), ("wrap", auto("#7a5cc4", "--pattern", "stripes", "--pattern-scale", "2")), ("gold_*", GOLD)]


def scallop(name, t, y, z, u):
    """A fan shell opening upwards, its hinge at y."""
    fan = [(0.6, 2, 1.5), (1.9, 3.4, 2.5), (3.3, 5, 3.2), (4.9, 5.8, 2.5), (5.7, 6.3, 1.4)]
    return [part(f"gold_{name}hinge", t - 0.1, (y, y + 0.8 * u), (z - 0.9 * u, z + 0.9 * u)), *[part(f"shell_{name}{i}", t - 0.02 * i, (y + a * u, y + b * u), (z - w * u, z + w * u)) for i, (a, b, w) in enumerate(fan)],
            part(f"pearl_{name}rib", t + 0.12, (y + 0.8 * u, y + 5.7 * u), (z - 0.25 * u, z + 0.25 * u)), part(f"pearl_{name}rib_f", t + 0.1, (y + 0.9 * u, y + 5.1 * u), (z - 0.25 * u, z + 0.25 * u), -22.5, (y + 0.6 * u, z)), part(f"pearl_{name}rib_b", t + 0.1, (y + 0.9 * u, y + 5.1 * u), (z - 0.25 * u, z + 0.25 * u), 22.5, (y + 0.6 * u, z))]


def trident(top): return [part("foam_shaft", 0.75, (2, top), (7.25, 8.75)), part("wrap", 1, (5.5, 10), (7, 9)), part("gold_pommel", 1, (1.8, 2.9), (7, 9)), part("pearl_pommel", 1.15, (0.2, 2), (6.95, 9.05))]


def mermaid_sword(): return [*sword("foam", "wrap", "fin", "fin", "foam", "sea", "sea"), diamond("pearl_gem", 1.4, 11.4, 8, 1.4)]


def mermaid_axe(): return [*trident(23), *axe("sea", "shell", "shell", "shell", "pearl", "fin"), part("pearl_rib1", 1.06, (19.35, 19.8), (1.3, 6.2)), part("pearl_rib2", 1.05, (19.35, 19.8), (1.6, 6), 22.5, (19.55, 6.2)), part("pearl_rib3", 1.04, (19.35, 19.8), (1.6, 6), -22.5, (19.55, 6.2)), diamond("pearl_gem", 1.4, 19.5, 8, 1.6)]


def mermaid_pickaxe():
    return [
        *trident(21), part("sea_head", 1.25, (18.2, 21.4), (6, 10)), diamond("pearl_gem", 1.6, 19.8, 8, 1.9), *pair("sea_arm", 1.05, (18.7, 21.2), (2.6, 6.4), -22.5, (20, 6)), *pair("gold_cuff", 1.12, (18.6, 21.3), (2.2, 2.9), -22.5, (20, 6)), *pair("sea_arm2", 0.85, (17.6, 19.3), (0.2, 2.6), -45, (18.8, 2)),
        *pair("fin_fluke", 0.6, (18.6, 20.4), (-2.4, 0.6), -45, (18.8, 2)), *pair("fin_fluke2", 0.59, (16.4, 18.2), (-2.4, 0.6), -45, (18.8, 2)),
    ]


def mermaid_shovel(): return [*trident(18), part("sea_socket", 1.15, (16.4, 19.4), (6.6, 9.4)), *scallop("s", 0.8, 18.8, 8, 1.28)]


def mermaid_hoe(): return [*trident(22.4), *hoe("sea", "sea", "sea", "foam", "fin"), diamond("pearl_gem", 1.4, 20, 8, 1.5)]


CAKE = [("sponge_*", pal("#ffe9ae,#fbd283,#eab45d,#c98f3f", "--contrast", "0.35", "--ao", "0.2")), ("whip_*", pal("#ffffff,#fff6f2,#f7e6e2,#e2c8c8", "--contrast", "0.3", "--highlight", "0.5", "--ao", "0.2")), ("straw_*", auto("#e8334a", "--contrast", "0.25", "--highlight", "0.7", "--ao", "0.2")), ("seed_*", auto("#ffe08a", "--contrast", "0.1")),
        ("jam_*", auto("#f2708c", "--contrast", "0.25", "--highlight", "0.6")), ("leaf_*", LEAF), ("choco_*", auto("#6b3f2a", "--contrast", "0.3", "--highlight", "0.5")), ("wrap", auto("#f08aa6", "--pattern", "stripes", "--pattern-scale", "2"))]


def berry(name, t, y, z, u, up=1):
    """A strawberry around (y, z), leaves on top; up = -1 points it upwards."""
    rows = [(0.2, 1.6, 1.7), (-1.1, 0.3, 1.35), (-2.1, -1, 0.75)]
    def span(a, b): return sorted((y + up * a * u, y + up * b * u))
    return [*[part(f"straw_{name}{i}", t - 0.05 * i, span(a, b), (z - w * u, z + w * u)) for i, (a, b, w) in enumerate(rows)], part(f"leaf_{name}", t + 0.08, span(1.4, 2.1), (z - 1.2 * u, z + 1.2 * u)), part(f"leaf_{name}s", t * 0.5, span(2, 2.8), (z - 0.3 * u, z + 0.3 * u)),
            *[part(f"seed_{name}{i}", t + 0.07, span(a, a + 0.4), (z + b * u, z + (b + 0.4) * u)) for i, (a, b) in enumerate(((0.6, -1.1), (0.6, 0.6), (-0.2, -0.25), (-0.9, 0.45)))]]


def fork(top): return [part("whip_shaft", 0.75, (2.2, top), (7.25, 8.75)), part("wrap", 1, (5.5, 10), (7, 9)), part("choco_pommel", 1.15, (0.8, 2.8), (6.8, 9.2)), part("whip_pommel", 1.23, (2, 2.9), (6.7, 9.3))]


def cake_sword(): return [*sword("whip", "wrap", "choco", "choco", "whip", "sponge", "jam", "straw")]


def cake_axe():
    layers = [("sponge", 17, 18.5), ("jam", 18.4, 18.9), ("sponge", 18.8, 20.3), ("whip", 20.2, 21), ("straw", 20.9, 22)]
    return [*fork(23), *[part(f"{m}_layer{i}", 1.22 + (0.05 if m in ("whip", "jam") else 0.01 * i), y, (6.2 - 0.02 * i, 9.8 + 0.02 * i)) for i, (m, *y) in enumerate(layers)], part("sponge_back", 0.95, (17.6, 20.4), (9.6, 11)), *axe(None, "choco", "choco", "choco", "whip")]


def cake_pickaxe():
    return [
        *fork(19.4), part("whip_head", 1.4, (18.2, 19.6), (5.6, 10.4)), *berry("head", 1.6, 20.8, 8, 1.35), *pair("sponge_arm", 1.05, (18.6, 20.9), (1.6, 6.4), -22.5, (20, 6)), *pair("choco_arm", 1.15, (20, 21.4), (1.4, 6.2), -22.5, (20, 6)), *pair("whip_arm", 1.23, (20.9, 21.8), (3, 4.4), -22.5, (20, 6)),
        *pair("whip_cuff", 1.1, (17.2, 19.4), (0.6, 2), -45, (18.8, 2)), *pair("straw_tip", 0.9, (17.4, 19.2), (-1.4, 0.7), -45, (18.8, 2)), *pair("straw_end", 0.75, (17.8, 18.8), (-2.6, -1.3), -45, (18.8, 2)), *pair("seed_tip", 0.97, (18.2, 18.6), (-0.7, -0.3), -45, (18.8, 2)),
    ]


def cake_shovel():
    """The scoop is a strawberry."""
    body = [(18.8, 20, 2.4), (19.8, 22.6, 3.1), (22.4, 24.4, 2.6), (24.2, 25.8, 1.8), (25.6, 26.8, 0.95)]
    return [*fork(18), *shovel("leaf", "straw", "straw", "straw", body), *[part(f"seed_{i}", 0.84 - 0.01 * i, (y, y + 0.55), (z, z + 0.5)) for i, (y, z) in enumerate(((20.8, 6.2), (20.6, 8.9), (22, 7.6), (23.2, 6.4), (23, 9), (24.6, 7.8)))]]


def cake_hoe(): return [*fork(22.4), *hoe("sponge", "choco", "choco", "whip"), part("whip_swirl", 1.3, (19.1, 21), (7, 9)), part("jam_swirl", 1.38, (19.6, 20.5), (7.5, 8.5))]


TOOLS = {"sword": "검", "axe": "도끼", "pickaxe": "곡괭이", "shovel": "삽", "hoe": "괭이"}
# name, then for the ticket: paper, border, emblem and the emblem's 7 by 7 pixels, one hex byte a row
TICKETS = {
    "frost": ("서리", "#bfe6f7", "#3f83b8", "#3f7fd0", "49 2a 1c 7f 1c 2a 49"), "candy": ("캔디케인", "#fbeeee", "#b8283a", "#d0303c", "1c 22 22 02 02 02 02"),
    "magma": ("마그마", "#40374d", "#17131f", "#ffa030", "08 0c 1c 3e 7f 7f 3e"), "holly": ("호랑가시", "#d3ebc8", "#b8323a", "#2f7a40", "08 1c 3e 1c 3e 7f 08"),
    "moon": ("달빛", "#3d4b8a", "#1a2142", "#f8e2a0", "1c 38 70 70 70 38 1c"), "ginger": ("진저브레드", "#d99a5c", "#7a4522", "#fffaf0", "1c 1c 7f 1c 1c 36 63"),
    "aurora": ("오로라", "#8be8dd", "#5a49a8", "#b45be0", "08 08 1c 7f 1c 08 08"), "heart": ("핑크 하트", "#ffd0e2", "#d65a90", "#ec4f8b", "36 7f 7f 7f 3e 1c 08"),
    "teddy": ("곰인형", "#f6dcb4", "#94633a", "#8c5a34", "63 7f 3e 2a 3e 36 1c"), "bunny": ("토끼 인형", "#f1e6f7", "#8f72c0", "#f08ba8", "36 36 36 3e 2a 3e 1c"),
    "sakura": ("벚꽃", "#fff0f5", "#8a5a4a", "#f283ae", "1c 1c 77 6b 77 1c 1c"), "cat": ("고양이 인형", "#ffe3b8", "#c96f2c", "#37a89c", "41 63 7f 5d 7f 77 3e"),
    "rudolph": ("루돌프", "#c9986a", "#5f3a22", "#e02f35", "36 1c 7f 00 77 77 77"), "mermaid": ("인어", "#b5f2ea", "#2f8fa0", "#8f6bd8", "1c 3e 55 55 2a 1c 1c"),
    "cake": ("딸기 케이크", "#fffaf5", "#f08aa6", "#e8334a", "08 1c 1c 7f 00 7f 7f"),
}

# the ticket's name in the set's colours, light enough for the dark tooltip; more than one makes a gradient
NAME_COLOURS = {
    "frost": ["#6ff2e6", "#eafaff", "#6fb4ff"], "candy": ["#ff4d5e", "#ffffff", "#ff4d5e"], "magma": ["#ff4a1f", "#ff9a2e", "#ffe066"], "holly": ["#4fc46a", "#e9ffe6", "#ff5560"],
    "moon": ["#8fa2ff", "#cfd6ff", "#ffe9a3"], "ginger": ["#e0a163"], "aurora": ["#6df2c0", "#5fc8ff", "#a77bff", "#f07be0"], "heart": ["#ff7fb5"],
    "teddy": ["#d9a878"], "bunny": ["#c9a8ff", "#ffb3cf"],
    "sakura": ["#ffc4dc", "#ff8fbd"], "cat": ["#ffbf75"], "rudolph": ["#d9a26c", "#ff5a52"], "mermaid": ["#6fe8d8", "#8fb8ff", "#c79bff"], "cake": ["#ff6b80", "#fff3ee", "#ffd98a"],
}


def ticket(set_id):
    """The 16 by 16 item texture of a set's ticket: a stub with notches and the set's emblem."""
    _, paper, border, emblem, rows = TICKETS[set_id]
    im = Image.new("RGBA", (16, 16))
    px = ImageDraw.Draw(im)
    px.rectangle((0, 3, 15, 13), paper, border)
    light = tuple(min(255, c + 34) for c in ImageColor.getrgb(paper))
    px.line((1, 4, 14, 4), light)
    for y in range(5, 13, 2): px.point((11, y), border)  # tear line
    for x in (0, 15):
        px.rectangle((x, 7, x, 9), (0, 0, 0, 0))
        px.line((abs(x - 1), 7, abs(x - 1), 9), border)
    for y, row in enumerate(rows.split()):
        for x in range(7):
            if int(row, 16) >> (6 - x) & 1: px.point((3 + x, 5 + y), emblem)
    px.rectangle((12, 7, 13, 9), emblem)
    im.save(PACK / f"textures/xmaslegacy/equipment/ticket_{set_id}.png")


def register():
    """Oraxen items: every skin, and one ticket a set. The tag is read by EquipmentSkinListener, which needs the ids to be <set>_<tool>."""
    out = ['''gacha_equipment:
  itemname: "<white>gacha_equipment"
  material: PAPER
  Pack:
    generate_model: false
    model: gacha/gacha_equipment
''']  # the look of /gacha's equipment skin box, made by skin_box.py
    for set_id, (_, _, items) in SETS.items():
        name, colours = TICKETS[set_id][0], NAME_COLOURS[set_id]
        colour = f"gradient:{':'.join(colours)}" if len(colours) > 1 else colours[0]
        for it in items:
            out.append(f'''{it.__name__}:
  itemname: "<white>{name} {TOOLS[it.__name__.split("_")[1]]}"
  material: PAPER
  Pack:
    generate_model: false
    model: xmaslegacy/equipment/{it.__name__}
''')
        out.append(f'''{set_id}_equipment_ticket:
  itemname: "<{colour}><bold>{name} 장비 획득권"
  lore:
    - "<!i><gray>인벤토리에서 획득권을 들고 도구 위에 클릭하면"
    - "<!i><gray>그 도구가 <white>{name}<gray> 스킨으로 바뀌어요."
    - "<!i><dark_gray>검, 도끼, 곡괭이, 삽, 괭이에 쓸 수 있어요."
  material: PAPER
  PersistentData:
    - type: STRING
      key: "xmaslegacy:equipment_skin"
      value: {set_id}
  Pack:
    generate_model: true
    parent_model: item/generated
    textures:
      - xmaslegacy/equipment/ticket_{set_id}
''')
        ticket(set_id)
    (PACK / "../items/xmaslegacy_equipment.yml").write_text("\n".join(out), encoding="utf-8", newline="\n")


# paints, glow, tools
SETS = {
    "frost": (None, {}, [make for make, *_ in frost.TOOLS.values()]),  # built by frost.py
    "candy": (CANDY, {}, [candy_sword, candy_axe, candy_pickaxe, candy_shovel, candy_hoe]),
    "magma": (MAGMA, {"lava_*": 9}, [magma_sword, magma_axe, magma_pickaxe, magma_shovel, magma_hoe]),
    "holly": (HOLLY, {}, [holly_sword, holly_axe, holly_pickaxe, holly_shovel, holly_hoe]),
    "moon": (MOON, {"moon_*": 2}, [moon_sword, moon_axe, moon_pickaxe, moon_shovel, moon_hoe]),
    "ginger": (GINGER, {}, [ginger_sword, ginger_axe, ginger_pickaxe, ginger_shovel, ginger_hoe]),
    "aurora": (AURORA, {"a_*": 5}, [aurora_sword, aurora_axe, aurora_pickaxe, aurora_shovel, aurora_hoe]),
    "heart": (HEART, {}, [heart_sword, heart_axe, heart_pickaxe, heart_shovel, heart_hoe]),
    "teddy": (TEDDY, {}, [teddy_sword, teddy_axe, teddy_pickaxe, teddy_shovel, teddy_hoe]),
    "bunny": (BUNNY, {}, [bunny_sword, bunny_axe, bunny_pickaxe, bunny_shovel, bunny_hoe]),
    "sakura": (SAKURA, {}, [sakura_sword, sakura_axe, sakura_pickaxe, sakura_shovel, sakura_hoe]),
    "cat": (CAT, {}, [cat_sword, cat_axe, cat_pickaxe, cat_shovel, cat_hoe]),
    "rudolph": (RUDOLPH, {"nose": 6}, [rudolph_sword, rudolph_axe, rudolph_pickaxe, rudolph_shovel, rudolph_hoe]),
    "mermaid": (MERMAID, {}, [mermaid_sword, mermaid_axe, mermaid_pickaxe, mermaid_shovel, mermaid_hoe]),
    "cake": (CAKE, {}, [cake_sword, cake_axe, cake_pickaxe, cake_shovel, cake_hoe]),
}


def build(item, paints, glow):
    name, ops = item.__name__, item()
    low = max(0, round(max(op["to"][1] for op in ops) - 30))  # what would not fit above the hand is stored lower and lifted back by the display
    ops = [op | {k: [op[k][0], op[k][1] - low, op[k][2]] for k in ("from", "to", "origin") if k in op} for op in ops]
    d = HERE / name
    d.mkdir(exist_ok=True)
    m = d / f"{name}.bbmodel"
    bb("new", m, "--format", "java_block", "--name", name, "--force")
    batch = d / "ops.json"  # a file, as Windows caps the length of a command line
    batch.write_text(json.dumps([{"op": "add-group", "name": "hat", "origin": [8, 12, 8]}, *ops]), encoding="utf-8")
    bb("batch", m, batch)
    batch.unlink()
    bb("uv-pack", m, "--ppu", "2")
    for target, args in paints:
        if any(fnmatch(op["name"], target) for op in ops): bb("paint", m, target, *args)
    for target, level in glow.items(): bb("set", m, target, "--light-emission", level, "--all")

    def show(s, rot, pos, scale, lift=low):
        a = radians(rot[0])
        pos = [pos[0], round(pos[1] + lift * scale * cos(a), 3), round(pos[2] + lift * scale * sin(a), 3)]
        bb("display", m, s, "--rotation", ",".join(map(str, rot)), "--translation", ",".join(map(str, pos)), "--scale", scale)

    # the vanilla item/handheld pose, turned for a tool that stands on y instead of lying on the sprite's diagonal
    third, first = (0.85, 0.63) if name.endswith("_sword") else (0.75, 0.56)
    for side in ("righthand", "lefthand"):
        show(f"thirdperson_{side}", [-10, 0, 0], [0, -1.25, 1.25], third)
        show(f"firstperson_{side}", [20, 0, 0], [1.13, -0.9, -0.35], first)
    icon = [90, 45, -90]  # head to the upper right like a vanilla tool icon
    for s in ("gui", "fixed"): show(s, icon, *fit(ops, icon, 16), 0)
    show("ground", [0, 0, 0], [0, 0, 0], 0.4)

    key = f"xmaslegacy/equipment/{name}"
    out = PACK / f"models/{key}.json"
    bb("export", m, out)
    bb("texture-export", m, 0, PACK / f"textures/{key}.png")
    model = json.loads(out.read_text(encoding="utf-8"))
    model["textures"] = dict.fromkeys(model["textures"], key)  # bbcli only writes the texture's bare name
    model["gui_light"] = "front"  # the default side light leaves the flat side of the icon dark
    out.write_text(json.dumps(model), encoding="utf-8")
    bb("render", m, "--yaw", 115, "--pitch", 15, "--size", 512, "--out", d / f"{name}_preview.png")
    bad = bb("validate", m)["issues"] + [i for i in bb("critique", m)["issues"] if i["level"] == "warn"]
    print(name, "ok" if not bad else json.dumps(bad, ensure_ascii=False, indent=1))


if __name__ == "__main__":
    register()
    wanted = [it.__name__ for *_, items in SETS.values() for it in items if len(sys.argv) < 2 or it.__name__ in sys.argv[1:]]
    for paints, glow, items in SETS.values():
        for it in items:
            if paints and it.__name__ in wanted: build(it, paints, glow)
    if todo := [n for n in wanted if n in frost.TOOLS]: frost.main(todo)
