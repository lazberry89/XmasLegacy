"""Second batch of cosmetics, balloons included. Same rules and coordinates as build.py, which does the work.
Usage: python winter_set.py [id ...]"""
import math, sys

from build import BERRY, CLOTH, FUR, GOLD, ICE, LEAF, auto, build, cube, pal, straps

LEATHER = auto("#6b4a35", *CLOTH)
RED = auto("#b8323a", *CLOTH)
WICKER = auto("#b98a52", "--contrast", "0.35", "--pattern", "checker", "--pattern-scale", "2", "--pattern-color", "#94683a", "--ao", "0.4")
FIRE = pal("#fff2b0,#ffd055,#ff9c36")


def mirror(c):
    """The same cube on the other side of x = 8; _l in its name becomes _r."""
    m = c | {"name": c["name"].replace("_l", "_r"), "from": [16 - c["to"][0], *c["from"][1:]], "to": [16 - c["from"][0], *c["to"][1:]]}
    if "rotation" in c:
        x, y, z = c["rotation"]
        m |= {"rotation": [x, -y, -z], "origin": [16 - c["origin"][0], *c["origin"][1:]]}
    return m


def ball(name, c, r, a, b):
    """Round shape: a core of half size a and three slabs reaching r, each b wide."""
    def at(n, h, d=(0, 0, 0)):
        return cube(f"{name}_{n}", [c[k] - h[k] + d[k] for k in range(3)], [c[k] + h[k] + d[k] for k in range(3)])
    return [at("core", (a, a, a)), at("x", (r, b, b)), at("y", (b, r, b), (.05, 0, .05)), at("z", (b, b, r), (-.05, .05, 0))]


# Animated textures: draw(px, rects, i, n) paints frame i of n; rects is {cube: {face: (x0, y0, x1, y1)}} of the anim_* cubes.

def fall_snow(px, rects, i, n):
    for c, name in enumerate(sorted(rects)):
        for x0, y0, x1, y1 in rects[name].values(): px[y0:y1, x0:x1] = 0
        for f in ("north", "south") if name[-1] in "ns" else ("west", "east"):
            x0, y0, x1, y1 = rects[name][f]
            w, h = x1 - x0, y1 - y0
            assert h == n, "one texture px per frame, so the loop closes"
            for k in range(11):
                x, y, big = (k * 7 + c * 5) % (w - 1), (k * 11 + c * 3 + i) % h, k % 3 == 0
                for dx in range(1 + big):
                    for dy in range(1 + big): px[y0 + (y + dy) % h, x0 + x + dx] = (250, 252, 255, 255)


def pulse_core(px, rects, i, n):
    ramp = [(158, 46, 24), (214, 84, 32), (245, 138, 46), (255, 196, 92), (255, 240, 178)]
    for name, faces in rects.items():
        for x0, y0, x1, y1 in faces.values():
            for y in range(y0, y1):
                for x in range(x0, x1):
                    if name == "anim_core":  # glowing bands rise through the tank
                        v = .5 + .35 * math.sin(2 * math.pi * ((y - y0) / (y1 - y0) * 2 + i / n)) + .15 * math.sin(2 * math.pi * i / n + x * 1.7)
                    else:  # the three lamps take turns
                        v = float(i * 3 // n == int(name[-1]) - 1)
                    px[y, x] = (*ramp[min(4, max(0, int(v * 5)))], 255)


def snow_cloud():
    return [
        cube("cloud_base", [2.5, 19, 3.5], [13.5, 22.5, 12.5]), cube("cloud_l", [0, 19.5, 5], [4, 22, 11]), cube("cloud_r", [12.5, 19.4, 4.5], [16, 21.9, 10]),
        cube("cloud_f", [4.5, 19.3, 1.8], [10, 21.8, 5.3]), cube("cloud_b", [6, 19.45, 11], [12, 21.95, 14]),
        cube("cloud_top1", [4, 21.5, 5], [9.5, 25.5, 11]), cube("cloud_top2", [8.5, 21.4, 4.4], [12.5, 24.4, 9.4]), cube("cloud_top3", [1.6, 21.3, 6.2], [5.1, 23.3, 9.7]), cube("cloud_top4", [5, 25, 6.3], [8, 26.5, 9.3]),
        cube("dark1", [3.6, 18, 4.4], [12.6, 19.5, 11.4]), cube("dark2", [1.3, 18.5, 6.1], [14.8, 20, 9.6]),
        # sheets the snow falls on
        cube("anim_n", [2, 7, 1.5], [14, 19, 2]), cube("anim_s", [2, 7, 14], [14, 19, 14.5]),
        cube("anim_w", [1.5, 7, 2.5], [2, 19, 13.5]), cube("anim_e", [14, 7, 2.5], [14.5, 19, 13.5]),
        cube("snow1", [4.5, 11.7, 4.5], [11.5, 13.2, 11.5]), cube("snow2", [6, 12.5, 6.5], [10, 14, 10.5]),
    ], [
        ("cloud_*", pal("#f6f9fc,#e3e9f0,#cdd6e1,#b4c0cf", "--contrast", "0.35", "--gradient", "0.2", "--highlight", "0.3")),
        ("dark*", pal("#b4c0cf,#9dabbd,#8796ab", "--ao", "0.4")), ("snow*", FUR), ("anim_*", ["--color", "#ffffff"]),
    ], {"anim": (fall_snow, 24, 2)}


def igloo_hat():
    return [
        cube("ice_base", [2.5, 10, 2.5], [13.5, 13.5, 13.5]), cube("ice_x", [2, 10.05, 4], [14, 13.05, 12]), cube("ice_z", [4, 9.95, 2], [12, 12.95, 14]),
        cube("ice_mid", [3.5, 13, 3.5], [12.5, 16, 12.5]), cube("ice_top", [5, 15.5, 5], [11, 17.5, 11]),
        cube("ice_door1", [5.5, 9.9, .2], [10.5, 13.4, 3.2]), cube("ice_door2", [6.2, 13, .4], [9.8, 14.5, 3.4]),
        cube("hole", [6.5, 9.8, -.1], [9.5, 12.8, .9]), cube("warm", [7, 9.75, -.3], [9, 11.75, .7]),
        cube("pole", [10, 16, 9], [10.5, 21.5, 9.5]), cube("flag", [10.4, 18.9, 9.1], [14.4, 21.4, 9.6], 22.5, [10.4, 20, 9.3], "y"),
        cube("snow1", [4.2, 15.2, 8.2], [8.2, 16.7, 12.9]), cube("snow2", [5.6, 16.8, 5.7], [10.1, 18.3, 10.2]),
        cube("icicle1", [3, 8.4, 2.3], [4, 10.4, 3.3]), cube("icicle2", [12.2, 8, 2.35], [13.2, 10.4, 3.35]),
    ], [
        ("ice_*", pal("#f1f8fc,#dcebf5,#c3dbeb,#a6c6dd", "--contrast", "0.3", "--pattern", "bricks", "--pattern-scale", "5", "--pattern-color", "#9dbdd6", "--ao", "0.3", "--highlight", "0.3")),
        ("hole", ["--color", "#39465c"]), ("warm", pal("#ffe08a,#ffb855,#f0903a")), ("pole", auto("#7a5233")), ("flag", RED), ("snow*", FUR), ("icicle*", ICE),
    ], {"glow": {"warm": 12}}


def candle_wreath():
    ops = [cube("leaf_n", [2.5, 10, 2.2], [13.5, 12.5, 4.2]), cube("leaf_s", [2.5, 10, 11.8], [13.5, 12.5, 13.8]),
           cube("leaf_w", [2.2, 10.05, 4], [4.2, 12.55, 12]), cube("leaf_e", [11.8, 10.05, 4], [13.8, 12.55, 12])]
    for i, (x, z, d) in enumerate(((4, 2.4, 22.5), (8, 1.9, -22.5), (12, 2.4, 22.5), (5, 13.6, -22.5), (10.5, 13.7, 22.5))):
        ops.append(cube(f"sprig{i}", [x - 1.75, 10.5, z - .75], [x + 1.75, 12, z + .75], d, [x, 11.2, z]))
    for i, (z, d) in enumerate(((5, 22.5), (10.5, -22.5))):
        ops += [cube(f"sprig_w{i}", [1.4, 10.5, z - 1.75], [2.9, 12, z + 1.75], d, [2.2, 11.2, z], "x"),
                cube(f"sprig_e{i}", [13.1, 10.5, z - 1.75], [14.6, 12, z + 1.75], -d, [13.8, 11.2, z], "x")]
    for i, (x, z, h) in enumerate(((8, 3.2, 4.5), (3.3, 5.5, 3), (12.7, 5.5, 3.5), (3.3, 10.5, 3.5), (12.7, 10.5, 2.5), (8, 12.8, 4))):
        ops += [cube(f"gold{i}", [x - 1.25, 12.2, z - 1.25], [x + 1.25, 12.9, z + 1.25]), cube(f"wax{i}", [x - .75, 12.6, z - .75], [x + .75, 12.6 + h, z + .75]),
                cube(f"flame{i}", [x - .5, 12.8 + h, z - .5], [x + .5, 14.8 + h, z + .5]), cube(f"drip{i}", [x - .95, 11.1 + h, z - .4], [x + .05, 12.4 + h, z + .95])]
    ops += [cube(f"berry{i}", [x, y, z], [x + 1.5, y + 1.5, z + 1.5]) for i, (x, y, z) in enumerate(
        ((5.6, 10.2, 1.1), (9.4, 10.9, 1.25), (1, 10.6, 7.3), (13.6, 10.2, 7.6), (7.3, 10.4, 13.6)))]
    return ops, [
        ("leaf_*", auto("#3a7d48", "--contrast", "0.5", "--ao", "0.4", "--highlight", "0.3")), ("sprig*", LEAF), ("gold*", GOLD), ("berry*", BERRY),
        ("wax*", pal("#fbf3e2,#f0e3c9,#e0cfae", "--highlight", "0.4")), ("drip*", pal("#fffaf0,#f6ecd8")), ("flame*", FIRE),
    ], {"glow": {"flame*": 15}}


def gingerbread_house():
    L, R = (45, [8, 20.5, 8]), (-45, [8, 20.5, 8])
    return [
        cube("snow_base", [2.5, 10, 2.5], [13.5, 11.5, 13.5]), cube("snow_base2", [2, 9.6, 4], [14, 11.1, 12]),
        cube("bread_wall", [3.5, 11, 3.5], [12.5, 16, 12.5]), cube("bread_g1", [4.8, 15.5, 3.6], [11.3, 17.5, 12.6]), cube("bread_g2", [6.3, 17, 3.7], [9.8, 19, 12.7]),
        cube("roof_l", [.5, 19.5, 2.6], [8, 20.5, 13.6], *L), cube("roof_r", [8, 19.55, 2.65], [15.5, 20.55, 13.65], *R),
        cube("icing_l", [.2, 20.2, 2.3], [4.7, 21.2, 13.8], *L), cube("icing_r", [10.8, 20.2, 2.35], [15.8, 21.2, 13.85], *R), cube("icing_top", [6.7, 20, 2.2], [9.2, 21, 14.2]),
        cube("door", [6.75, 11.05, 2.9], [9.25, 14.55, 3.9]), cube("icing_door", [6.3, 14.2, 2.75], [9.7, 15, 3.75]), cube("knob", [8.5, 12.5, 2.6], [9, 13, 3.1]),
        cube("window_n1", [4.2, 12.7, 3.1], [5.9, 14.4, 4.1]), cube("window_n2", [10.1, 12.7, 3.1], [11.8, 14.4, 4.1]),
        cube("window_w", [3.1, 12.5, 6.5], [4.1, 14.5, 9.5]), cube("window_e", [11.9, 12.5, 6.5], [12.9, 14.5, 9.5]),
        cube("red1", [7.25, 16.2, 2.95], [8.75, 17.7, 3.95]), cube("green1", [4.3, 11.2, 2.7], [5.5, 12.4, 3.7]), cube("red2", [10.4, 11.2, 2.7], [11.6, 12.4, 3.7]),
        cube("chimney", [10.3, 18, 9], [12.3, 22, 11]), cube("icing_chimney", [10, 21.5, 8.7], [12.6, 22.7, 11.3]),
        cube("cane1", [2.2, 11, 3], [3, 15.5, 3.8]), cube("cane2", [13, 11, 3], [13.8, 15.5, 3.8]),
    ], [
        ("bread_*", auto("#b0713c", "--contrast", "0.35", "--ao", "0.35", "--highlight", "0.2")), ("chimney", auto("#a3613a", "--pattern", "bricks", "--pattern-scale", "3")),
        ("roof_*", auto("#8a4e2b", "--contrast", "0.35", "--pattern", "scales", "--pattern-scale", "4")), ("icing_*", FUR), ("snow_*", FUR),
        ("door", auto("#7a3b2a", "--pattern", "planks", "--pattern-scale", "2")), ("knob", GOLD),
        ("window_*", pal("#fff0b0,#ffd968", "--border", "1", "--border-color", "#f7f2ea")), ("red*", BERRY), ("green1", auto("#4f9a4a", "--highlight", "0.6")),
        ("cane*", ["--color", "#f3eeea", "--pattern", "stripes", "--pattern-scale", "2", "--pattern-color", "#c8353d"]),
    ], {"glow": {"window_*": 8}}


def winter_earmuffs():
    left = [cube("band_l", [2.8, 8, 7.1], [3.8, 13, 8.9]), cube("muff_l1", [1.4, 5.5, 5.5], [3.9, 10.5, 10.5]), cube("muff_l2", [1.65, 5, 6.5], [3.65, 11, 9.5]),
            cube("muff_l3", [1.7, 6.5, 5], [3.7, 9.5, 11]), cube("gold_l", [.9, 7, 7], [1.9, 9, 9])]
    return [
        *left, *map(mirror, left), cube("band_top", [2.7, 12.5, 7], [13.3, 13.5, 9]), cube("band_pad", [5, 12.2, 6.5], [11, 13.2, 9.5]),
        cube("bow_l", [4.9, 13, 7.4], [7.9, 15.5, 8.9], -22.5, [7.9, 14, 8]), cube("bow_r", [8.1, 13, 7.45], [11.1, 15.5, 8.95], 22.5, [8.1, 14, 8]),
        cube("gold_knot", [7.25, 13.2, 6.9], [8.75, 14.7, 9.2]),
    ], [("muff_*", FUR), ("band_*", RED), ("bow_*", RED), ("gold_*", GOLD)], {}


def gift_box_head():
    return [
        cube("box", [3, 3.5, 3], [13, 12, 13]), cube("lid", [2.4, 11.5, 2.4], [13.4, 14, 13.4]),
        cube("gold_v1", [7, 3.4, 2.8], [9, 11.9, 13.3]), cube("gold_v2", [2.8, 3.45, 7], [13.3, 11.95, 9]),
        cube("gold_t1", [7.05, 11.3, 2.2], [9.05, 14.3, 13.7]), cube("gold_t2", [2.2, 11.35, 7.05], [13.7, 14.35, 9.05]),
        cube("gold_bow_l", [3.5, 14.5, 7], [8, 17.5, 9], -22.5, [8, 14.5, 8]), cube("gold_bow_r", [8, 14.5, 7.05], [12.5, 17.5, 9.05], 22.5, [8, 14.5, 8]), cube("gold_knot", [7, 14, 6.5], [9, 16.5, 9.5]),
        cube("gold_tail_l", [5.5, 14.2, 4], [7, 15, 8], 22.5, [7, 14.5, 8], "y"), cube("gold_tail_r", [9, 14.2, 4], [10.5, 15, 8], -22.5, [9, 14.5, 8], "y"),
        cube("eye_l", [4.5, 7, 2.75], [6.5, 9, 3.75]), cube("eye_r", [9.5, 7, 2.75], [11.5, 9, 3.75]),
        cube("shine_l", [4.4, 8.1, 2.6], [5.4, 9.1, 3.6]), cube("shine_r", [9.4, 8.1, 2.6], [10.4, 9.1, 3.6]),
        cube("tag", [11.6, 8.2, 2.1], [14.1, 11.7, 2.6], 22.5, [12.5, 11.5, 2.3]), cube("snow", [2.7, 13.4, 9.7], [6.7, 14.9, 13.7]),
    ], [
        ("box", auto("#5b9bd0", *CLOTH, "--pattern", "spots", "--pattern-scale", "5", "--pattern-color", "#dcecf7")), ("lid", auto("#4a86bd", *CLOTH)), ("gold_*", GOLD),
        ("eye_*", ["--color", "#26323f"]), ("shine_*", ["--color", "#f4fbff"]), ("tag", pal("#f7efdd,#eadfc6")), ("snow", FUR),
    ], {}


def ancient_core():
    return [
        cube("iron_back", [3, -5, 5.5], [13, 8, 7.5]), cube("iron_bot", [4, -5.5, 7], [12, -3, 14]), cube("iron_top", [4.05, 5.5, 7], [12.05, 8.05, 14.05]),
        cube("anim_core", [5.5, -3.5, 8], [10.5, 6, 13]), cube("rust_cap1", [4.6, -3.2, 7.2], [11.4, -2, 13.8]), cube("rust_cap2", [4.6, 4.6, 7.2], [11.4, 5.8, 13.8]),
        *(cube(f"iron_rod{i}", [x, -3.5, z], [x + 1, 6, z + 1]) for i, (x, z) in enumerate(((4.2, 12.6), (10.8, 12.6), (4.2, 8), (10.8, 8)))),
        cube("gold_pipe_l1", [1.3, -2, 8.5], [2.8, 6, 10]), cube("gold_pipe_l2", [1.35, 5, 8.55], [5, 6.5, 10.05]), cube("gold_pipe_l3", [1.35, -3, 8.55], [5, -1.5, 10.05]),
        cube("gold_pipe_r1", [13.2, -3.5, 8.5], [14.7, 3.5, 10]), cube("gold_pipe_r2", [11, 2.5, 8.55], [14.65, 4, 10.05]), cube("gold_pipe_r3", [11, -4.6, 8.55], [14.65, -3.1, 10.05]),
        cube("rust_vent1", [5, 7.5, 9], [7, 11, 11]), cube("rust_vent2", [9, 7.5, 9], [11, 12.5, 11]), cube("iron_cap1", [4.6, 10.5, 8.6], [7.4, 11.5, 11.4]), cube("iron_cap2", [8.6, 12, 8.6], [11.4, 13, 11.4]),
        cube("gauge", [6.75, 5.75, 13.6], [9.25, 8.25, 14.6]), cube("needle", [7.9, 6.9, 14], [8.4, 8.1, 14.8], -22.5, [8.1, 7, 14.4]),
        *(cube(f"anim_lamp{i + 1}", [4.5 + 1.5 * i, -4.8, 13.5], [5.5 + 1.5 * i, -3.8, 14.5]) for i in range(3)),
        cube("ice1", [9.8, -6.4, 11.8], [12.8, -3.9, 14.8]), cube("ice2", [2.4, 6.8, 6], [5.4, 9, 8.6]), cube("icicle1", [10.4, -8.4, 12.6], [11.4, -6, 13.6]), cube("icicle2", [5.2, -7.4, 12.5], [6.2, -5.2, 13.45]),
        *straps(),
    ], [
        ("iron_*", auto("#5d6673", "--contrast", "0.4", "--highlight", "0.5", "--ao", "0.4")), ("rust_*", auto("#9a6a4a", "--contrast", "0.55", "--highlight", "0.4", "--ao", "0.4")),
        ("gold_*", auto("#b98243", "--contrast", "0.3", "--highlight", "0.6", "--ao", "0.3")), ("gauge", pal("#f7f0dc,#e8dec2", "--border", "1", "--border-color", "#8a6a3a")), ("needle", ["--color", "#b8323a"]),
        ("anim_*", ["--color", "#ff9c36"]), ("ice*", ICE), ("icicle*", ICE), ("strap_*", LEATHER),
    ], {"slot": "back", "glow": {"anim_core": 12, "anim_lamp*": 8}, "anim": (pulse_core, 20, 2)}


def candy_cane_back():
    ops = []
    for s, k, z in (("a", 1, 7), ("b", -1, 9.1)):  # two canes crossed at 8, 2
        for n, x0, x1, y0, y1, d in (("shaft", -1.25, 1.25, -9, 11, 0), ("top", -1.2, 4.8, 10.5, 13, .05), ("hook", 2.75, 5.25, 7, 11.5, 0)):
            a, b = sorted((8 - k * x0, 8 - k * x1))
            ops.append(cube(f"cane_{s}_{n}", [a, y0, z + d], [b, y1, z + 2 + d], 22.5 * k, [8, 2, z]))
    return [
        *ops, cube("leather", [5, -2, 5.5], [11, 6, 7.2]),
        cube("bow_l", [3, .8, 11], [7.5, 4.3, 12.5], -22.5, [7.5, 2.5, 11.7]), cube("bow_r", [8.5, .8, 11.05], [13, 4.3, 12.55], 22.5, [8.5, 2.5, 11.7]), cube("gold_knot", [6.75, 1.2, 10.9], [9.25, 3.7, 13]),
        cube("bow_tail_l", [5.5, -3.5, 11.2], [7.2, 1.5, 12.2], -22.5, [7, 1.5, 11.7]), cube("bow_tail_r", [8.8, -3, 11.2], [10.5, 1.5, 12.2], 22.5, [9, 1.5, 11.7]),
        cube("leaf_l", [4.5, 4, 11.3], [8, 6, 12.3], -22.5, [8, 4.5, 11.8]), cube("leaf_r", [8, 4, 11.25], [11.5, 6, 12.25], 22.5, [8, 4.5, 11.8]), cube("berry1", [7.3, 4.2, 11.8], [8.8, 5.7, 13.3]),
        *straps(),
    ], [
        ("cane_*", ["--color", "#f3eeea", "--pattern", "stripes", "--pattern-scale", "4", "--pattern-color", "#c8353d", "--ao", "0.2", "--highlight", "0.4"]), ("leather", LEATHER),
        ("bow_*", auto("#3c8a4a", *CLOTH)), ("gold_knot", GOLD), ("leaf_*", LEAF), ("berry1", BERRY), ("strap_*", LEATHER),
    ], {"slot": "back"}


def lantern_pole():
    def lantern(s, x, y, z):
        return [cube(f"iron_{s}chain", [x - .25, y + 5.5, z - .25], [x + .25, 12.2, z + .25]), cube(f"iron_{s}top", [x - 1.5, y + 4.6, z - 1.5], [x + 1.5, y + 5.6, z + 1.5]),
                cube(f"iron_{s}bot", [x - 2, y - 1, z - 2], [x + 2, y, z + 2]), cube(f"iron_{s}lid", [x - 2.05, y + 3.9, z - 2.05], [x + 1.95, y + 4.9, z + 1.95]),
                cube(f"glow_{s}", [x - 1.5, y - .2, z - 1.5], [x + 1.5, y + 4.3, z + 1.5]),
                *(cube(f"iron_{s}bar{i}", [x + a, y - .1, z + b], [x + a + .5, y + 4, z + b + .5]) for i, (a, b) in enumerate(((-1.9, -1.9), (1.4, -1.9), (-1.9, 1.4), (1.4, 1.4))))]
    return [
        cube("leather", [5, -4, 5.5], [11, 6, 7.5]), cube("wood_pole", [7.2, -7, 7.4], [8.8, 15, 9]), cube("wood_bar", [-1.5, 12, 7.5], [17.5, 13.5, 8.9]),
        cube("rope1", [6.9, 11.2, 7.1], [9.1, 14.2, 9.3]), cube("rope2", [6.9, -1, 7.15], [9.1, 1, 9.3]), *lantern("l", 0, 4, 8.8), *lantern("r", 16, 2.5, 8.8),
        cube("snow1", [1.5, 13, 7.2], [5.5, 14, 9.2]), cube("snow2", [11, 13, 7.1], [14.5, 14.2, 9.2]), cube("snow3", [6.85, 14.7, 7], [9.15, 15.8, 9.4]),
        cube("leaf_l", [4.7, 9.9, 9], [8, 11.9, 10], -22.5, [8, 10.8, 9.5]), cube("leaf_r", [8, 9.9, 9.05], [11.3, 11.9, 10.05], 22.5, [8, 10.8, 9.5]), cube("berry1", [7.25, 10, 9.5], [8.75, 11.5, 11]),
        cube("icicle1", [4.5, 9.8, 7.7], [5.5, 12.2, 8.7]), cube("icicle2", [12.4, 9, 7.7], [13.4, 12.2, 8.7]), *straps(),
    ], [
        ("wood_*", auto("#8a5f3c", "--contrast", "0.4", "--pattern", "grain", "--pattern-scale", "2", "--highlight", "0.3")), ("iron_*", auto("#4d545f", "--contrast", "0.35", "--highlight", "0.5")),
        ("rope*", auto("#d9c08a", "--pattern", "stripes", "--pattern-scale", "2")), ("glow_*", pal("#fff2b8,#ffd871,#ffb545", "--contrast", "0.4")), ("leather", LEATHER),
        ("snow*", FUR), ("leaf_*", LEAF), ("berry1", BERRY), ("icicle*", ICE), ("strap_*", LEATHER),
    ], {"slot": "back", "glow": {"glow_*": 14}}


def fish_basket():
    ops = [
        cube("wicker1", [3, -6, 5.6], [13, 4, 13.1]), cube("wicker2", [2.5, -5, 6.5], [13.5, 2.5, 12]), cube("wicker3", [4, -4.95, 6], [12, 2.45, 13.6]), cube("rim", [2.7, 3.5, 5.5], [13.2, 5, 13.5]),
        cube("lid", [2.8, 5, 5.6], [13.3, 6, 13.1], -45, [8, 5, 6], "x"), cube("ice1", [3.8, 4, 9.5], [6.8, 6.3, 12.5]), cube("ice2", [9.6, 4, 10.3], [12.1, 5.8, 12.8]), cube("snow", [4, 4.2, 6.5], [12, 5.5, 12.4]),
        cube("belt", [6.5, -6.2, 5.8], [9.5, 3.6, 13.9]), cube("gold_buckle", [6.9, -2, 13.3], [9.1, .5, 14.4]),
        cube("line", [12.9, -1, 11.3], [13.4, 4.2, 11.8]), cube("float_red", [12.4, -2.4, 10.8], [13.9, -.9, 12.3]), cube("float_white", [12.35, -3.4, 10.75], [13.85, -2.4, 12.25]),
    ]
    for i, (x, z, d, h) in enumerate(((5.6, 8.6, 22.5, 4), (8.2, 10.2, -22.5, 5), (10.6, 8.4, -22.5, 3.5))):  # fish, head down in the ice
        o = [x, 5, z]
        ops += [cube(f"fish{i}", [x - .75, 3.5, z - 1.5], [x + .75, 5 + h, z + 1.5], d, o), cube(f"tail{i}a", [x - .4, 4.5 + h, z - 2], [x + .6, 7.5 + h, z - .5], d, o),
                cube(f"tail{i}b", [x - .45, 4.5 + h, z + .5], [x + .55, 7 + h, z + 2], d, o)]
    return ops + straps(), [
        ("wicker*", WICKER), ("lid", WICKER), ("rim", auto("#94683a", "--pattern", "stripes-v", "--pattern-scale", "2")), ("ice*", ICE), ("snow", FUR), ("belt", LEATHER), ("gold_buckle", GOLD),
        ("line", ["--color", "#e6ebf0"]), ("float_red", BERRY), ("float_white", FUR), ("tail*", auto("#d88055", "--highlight", "0.4")), ("strap_*", LEATHER),
        ("fish*", pal("#9cc3da,#79aac9,#5a8bb0,#446c92", "--contrast", "0.35", "--pattern", "scales", "--pattern-scale", "3", "--pattern-color", "#527fa5")),
    ], {"slot": "back"}


def mini_tree_pot():
    ops = [cube("pot", [5.5, 4, 5.5], [10.5, 8, 10.5]), cube("pot_rim", [5, 7.5, 5], [11, 9, 11]), cube("snow_soil", [5.5, 8.5, 5.5], [10.5, 9.5, 10.5]),
           cube("trunk", [7.25, 9, 7.25], [8.75, 11, 8.75]), cube("gold_tag", [7, 5, 5.1], [9, 7, 5.9])]
    for i, (w, y) in enumerate(((8, 10.5), (6, 13.5), (4, 16))):
        ops += [cube(f"tree{i}a", [8 - w / 2, y, 8 - w / 2], [8 + w / 2, y + 1.5, 8 + w / 2]), cube(f"tree{i}b", [9.5 - w / 2, y + 1.2, 9.5 - w / 2], [6.5 + w / 2, y + 3.2, 6.5 + w / 2])]
    ops += [cube("star1", [7, 18.7, 7.4], [9, 20.7, 8.4]), cube("star2", [7, 18.7, 7.35], [9, 20.7, 8.35], 45, [8, 19.7, 8]),
            cube("snow1", [3.8, 11.25, 8], [7.3, 12.4, 12.2]), cube("snow2", [8.3, 14.25, 4.8], [11.2, 15.3, 8.3])]
    ops += [cube(n, [x, y, z], [x + 1, y + 1, z + 1]) for n, x, y, z in (
        ("red1", 5, 10.8, 3.4), ("blue1", 9.6, 11.1, 3.45), ("red2", 11.6, 10.9, 8.6), ("gold1", 6.3, 13.8, 4.4), ("blue2", 4.4, 13.9, 8.2), ("red3", 9, 13.7, 10.6), ("gold2", 5.2, 10.9, 11.6), ("gold3", 3.4, 10.9, 5.6))]
    return ops, [
        ("pot*", RED), ("gold*", GOLD), ("snow*", FUR), ("trunk", auto("#7a5233")), ("tree*", auto("#2f7a48", "--contrast", "0.5", "--ao", "0.5", "--highlight", "0.35")),
        ("star*", pal("#fff6c2,#ffe17a,#f5c542", "--highlight", "0.4")), ("red*", BERRY), ("blue*", auto("#4f9ad8", "--contrast", "0.2", "--highlight", "0.7")),
    ], {"slot": "hand", "hold": "cup", "glow": {"star*": 10}}


def ornament_balloon():
    flakes = [cube(f"flake_{f}{i}", a, b, *rest) for f, z in (("n", 1.3), ("s", 13.7)) for i, (a, b, *rest) in enumerate((
        ([7.5, 4.5, z], [8.5, 9.5, z + 1]), ([5.5, 6.5, z + .05], [10.5, 7.5, z + 1.05]), ([7.5, 5, z + .1], [8.5, 9, z + 1.1], 45, [8, 7, z]), ([7.5, 5, z + .15], [8.5, 9, z + 1.15], -45, [8, 7, z])))]
    return [
        *ball("red", [8, 7, 8], 6, 4.5, 4), cube("gold_band", [3.2, 6.2, 3.2], [12.8, 7.8, 12.8]), cube("gold_bx", [1.8, 6.25, 3.8], [14.2, 7.75, 12.2]), cube("gold_bz", [3.85, 6.3, 1.8], [12.15, 7.7, 14.2]), *flakes,
        cube("gold_cap", [6.5, 12.7, 6.5], [9.5, 14.7, 9.5]), cube("gold_ring1", [7.2, 14.5, 7.7], [8.8, 15, 8.3]), cube("gold_ring2", [6.7, 14.6, 7.65], [7.3, 16.6, 8.35]),
        cube("gold_ring3", [8.7, 14.6, 7.65], [9.3, 16.6, 8.35]), cube("gold_ring4", [6.75, 16.3, 7.7], [9.25, 16.9, 8.3]),
        cube("snow1", [4.6, 11, 5.2], [8.6, 12.4, 9.7]), cube("snow2", [8, 10.9, 7.4], [11.9, 12, 11.4]), cube("shine", [3.2, 9.1, 3.2], [5.2, 11.1, 4.2]),
    ], [
        ("red_*", auto("#b8323a", "--contrast", "0.2", "--highlight", "0.6", "--gradient", "0.25")), ("gold_*", GOLD), ("flake_*", FUR), ("snow*", FUR), ("shine", pal("#f4b8ae,#e79a92")),
    ], {"slot": "balloon", "scale": 2.5, "lift": -10}


def gift_balloon():
    return [
        *ball("red", [8, 19, 8], 8, 6, 5),
        cube("white_a", [1.6, 17.5, 1.6], [14.4, 20.5, 14.4]), cube("white_c", [-.4, 17.6, 2.6], [16.4, 20.4, 13.4]), cube("white_d", [2.65, 17.65, -.4], [13.45, 20.45, 16.4]),
        cube("gold_skirt", [5.5, 9.9, 5.5], [10.5, 11.9, 10.5]), cube("gold_top", [6.5, 26.5, 6.5], [9.5, 28, 9.5]), cube("snow_top", [5, 25, 4.6], [10, 27.2, 9.6]),
        *(cube(f"rope{i}", [x, 3.5, z], [x + .5, 10.5, z + .5]) for i, (x, z) in enumerate(((5.3, 5.3), (10.2, 5.3), (5.3, 10.2), (10.2, 10.2)))),
        cube("wicker", [5, 0, 5], [11, 4, 11]), cube("wicker_rim", [4.6, 3.6, 4.6], [11.4, 4.6, 11.4]), cube("flame", [7.25, 7.5, 7.25], [8.75, 10.2, 8.75]), cube("iron", [7, 6.6, 7], [9, 7.6, 9]),
        cube("green_gift", [5.6, 3.7, 5.6], [8.2, 6.1, 8.2]), cube("gold_gr", [6.6, 3.4, 5.5], [7.2, 6.2, 8.3]), cube("blue_gift", [8.2, 3.5, 7.9], [10.4, 5.7, 10.1]), cube("gold_br", [9, 3.4, 7.8], [9.6, 5.8, 10.2]),
        cube("sand1", [3.9, .5, 6], [5.4, 2.5, 7.5]), cube("sand2", [10.6, .8, 8.3], [12.1, 2.8, 9.8]),
    ], [
        ("red_*", auto("#b8323a", "--contrast", "0.25", "--highlight", "0.4", "--gradient", "0.25")), ("white_*", FUR), ("gold_*", GOLD), ("snow_top", FUR), ("rope*", auto("#d9c08a")), ("iron", auto("#5d6673")),
        ("wicker*", WICKER), ("flame", FIRE), ("green_gift", auto("#3f8a4c", *CLOTH)), ("blue_gift", auto("#4f8fcb", *CLOTH)), ("sand*", auto("#a58a62", *CLOTH)),
    ], {"slot": "balloon", "scale": 2, "lift": -14, "glow": {"flame": 15}}


ITEMS = [snow_cloud, igloo_hat, candle_wreath, gingerbread_house, winter_earmuffs, gift_box_head, ancient_core,
         candy_cane_back, lantern_pole, fish_basket, mini_tree_pot, ornament_balloon, gift_balloon]

if __name__ == "__main__":
    for it in ITEMS:
        if len(sys.argv) < 2 or it.__name__ in sys.argv[1:]: build(it)
