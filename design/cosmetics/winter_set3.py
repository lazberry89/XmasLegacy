"""Fourth batch of cosmetics. Same rules and coordinates as build.py, which does the work.
Usage: python winter_set3.py [id ...]"""
import math, sys

from build import BERRY, CLOTH, FUR, GOLD, ICE, LEAF, auto, build, cube, pal, straps
from winter_set import LEATHER, RED, ball
from winter_set2 import DARK, PINK, SHINE, WHITE_FUR, both

STONE = auto("#7f8792", "--contrast", "0.5", "--ao", "0.4", "--highlight", "0.3")
FLAME = [(196, 52, 24), (240, 104, 32), (255, 158, 48), (255, 208, 92), (255, 246, 190)]


def burn(px, rects, i, n):
    """Flame tongues climb the sheets; 2 and 3 whole waves per loop, so it closes."""
    for c, name in enumerate(sorted(rects)):
        for x0, y0, x1, y1 in rects[name].values(): px[y0:y1, x0:x1] = 0
        for f in ("north", "south") if name[-1] in "ns" else ("west", "east"):
            x0, y0, x1, y1 = rects[name][f]
            w, h = x1 - x0, y1 - y0
            for y in range(h):
                for x in range(w):
                    t, u = 1 - (y + .5) / h, (x + .5) / w * 2 - 1
                    v = 1 - u * u * 1.05 - t * 1.05 + t * (.42 * math.sin(2 * math.pi * (t * 1.3 - 2 * i / n) + u * 3 + c * 2) + .25 * math.sin(2 * math.pi * (t * 2.6 - 3 * i / n) - u * 6 + c))
                    if v > .06: px[y0 + y, x0 + x] = (*FLAME[min(4, int(v * 5.5))], 255)


def drift_jelly(px, rects, i, n):
    """Light runs down the bell and the tentacles wave."""
    ramp = [(122, 112, 220), (134, 142, 240), (140, 178, 250), (160, 214, 252), (206, 240, 255)]
    for c, name in enumerate(sorted(rects)):
        for f, (x0, y0, x1, y1) in rects[name].items():
            w, h = x1 - x0, y1 - y0
            if name.startswith("anim_bell"):
                k = int(name[-1])
                for y in range(h):
                    for x in range(w):
                        v = .5 + .5 * math.sin(2 * math.pi * ((y / 2 + k * 5) / 14 - i / n)) if f not in ("up", "down") else .5 + .5 * math.sin(2 * math.pi * (k * 5 / 14 - i / n))
                        px[y0 + y, x0 + x] = (*ramp[min(4, int(v * 4) + ((x * 5 + y * 3) % 17 == 0))], 255)
                continue
            px[y0:y1, x0:x1] = 0
            if f not in (("north", "south") if name[-1] in "ns" else ("west", "east")): continue
            for s in range(3):
                for y in range(h):
                    t = y / h
                    if t > 1 - .16 * ((s + c) % 3): break
                    x = round(w * (s + .5) / 3 + 2.4 * t * math.sin(2 * math.pi * (t * 1.1 - i / n) + s * 2 + c))
                    for dx in range(2 if t < .55 else 1):
                        if 0 <= x + dx < w: px[y0 + y, x0 + x + dx] = (*ramp[4 - min(4, int(t * 3) + (y + s) % 5 // 4)], 255)


def baby_seal():
    return [
        cube("snow_a", [3, 11, 3], [13, 12.3, 13.4]), cube("snow_b", [2.3, 10.9, 4.65], [13.7, 12.1, 11.6]),
        cube("fur_body", [3.6, 11.9, 4.4], [12.4, 16.4, 12.6]), cube("fur_body_x", [2.9, 12, 5.4], [13.1, 15.4, 11.55]), cube("fur_back", [4.8, 16, 5], [11.2, 17.1, 11.2]), cube("fur_rump", [4.7, 11.95, 12.2], [11.3, 15, 14.8]),
        cube("fur_head", [3.8, 13.4, -.6], [12.2, 19.8, 5.8]), cube("fur_head_x", [3.1, 14.2, .4], [12.9, 18.8, 5]), cube("fur_head_top", [4.9, 19.3, .5], [11.1, 20.6, 4.9]),
        *both(cube("grey_fluke_l", [3.2, 12.5, 14], [7.4, 13.7, 17.8], 22.5, [7, 13, 14.4], "y"), cube("grey_flip_l", [-.2, 12, 5.8], [3.7, 13.1, 9.4], 22.5, [3.4, 12.5, 7.4]),
              cube("muzzle_l", [5.5, 14, -1.9], [8, 16.2, -.02]), cube("eye_l", [4.5, 15.9, -1.15], [6.5, 18.2, .1]), cube("shine_l", [4.7, 17.2, -1.35], [5.5, 18, -.4]), cube("shine2_l", [5.8, 16.2, -1.3], [6.2, 16.6, -.4]),
              cube("grey_brow_l", [5.5, 18.8, -.8], [6.3, 19.4, .2]), cube("blush_l", [3.7, 14.5, -.85], [5.2, 15.5, .2]), cube("grey_dot_l", [5.9, 15, -2], [6.3, 15.4, -1])),
        cube("nose", [7.1, 15.8, -2.3], [8.9, 17, -1]), cube("mouth", [7.75, 14.6, -2.05], [8.25, 15.8, -1.2]),
        cube("blue_scarf", [3.2, 12.6, 3.3], [12.8, 14.6, 6.5]), cube("blue_tail", [10.25, 11.2, 1.9], [12.25, 14.1, 3.6]), cube("white_stripe", [10.1, 11.8, 1.8], [12.3, 12.6, 3.7]),
        cube("red_fish", [3.2, 12.2, 1.6], [6.4, 13.6, 2.4], 22.5, [5, 12.8, 2], "y"), cube("red_fin", [2, 12, 1.7], [3.4, 13.8, 2.3], 22.5, [5, 12.8, 2], "y"),
    ], [
        ("snow_*", FUR), ("fur_*", WHITE_FUR), ("grey_*", auto("#aebaca", "--contrast", "0.3", "--ao", "0.3")), ("muzzle_*", pal("#ffffff,#f3f5f7,#e3e9ef")), ("eye_*", DARK), ("nose", DARK), ("mouth", DARK), ("shine*", SHINE), ("blush_*", PINK),
        ("blue_*", auto("#3f78b8", *CLOTH)), ("white_stripe", FUR), ("red_*", auto("#e07a5a", "--highlight", "0.5")),
    ], {}


def campfire_hat():
    ops = [cube("snow_a", [2.6, 10.6, 2.6], [13.4, 12, 13.4]), cube("snow_x", [1.8, 10.65, 4.2], [14.2, 11.9, 11.8]), cube("snow_z", [4.2, 10.55, 1.8], [11.8, 11.85, 14.2]), cube("ash", [4.6, 11.6, 4.6], [11.4, 12.4, 11.4])]
    for i, (x, z, w, h) in enumerate(((3.8, 4.4, 2.5, 2.2), (7.9, 3.2, 3, 1.9), (12, 4.2, 2.6, 2.4), (13, 8, 2.3, 1.9), (12, 11.9, 2.7, 2.2), (8.1, 12.9, 2.9, 2.5), (4.1, 11.8, 2.5, 2), (3, 8.1, 2.2, 2.4))):
        ops.append(cube(f"stone{i}", [x - w / 2, 11.5 + i * .01, z - w / 2], [x + w / 2, 11.5 + h, z + w / 2]))
        if i % 3 == 0: ops.append(cube(f"snow_s{i}", [x - w / 2 + .2, 11.3 + h, z - w / 2 + .2], [x + w / 2 - .4, 12 + h, z + w / 2 - .3]))
    for i, (ax, k) in enumerate((("z", 1), ("z", -1), ("x", 1), ("x", -1))):  # logs leaning on each other
        a, b = ([7.3 + k * 1.2, 11.4, 7.3], [8.7 + k * 1.2, 17.6, 8.7]) if ax == "z" else ([7.3, 11.45, 7.3 + k * 1.2], [8.7, 17.4, 8.7 + k * 1.2])
        ops.append(cube(f"log{i}", a, b, (1 if ax == "z" else -1) * k * 45 / 2, [8, 17, 8], ax))
        c, d = [v + .3 for v in a], [v - .3 for v in b]
        ops.append(cube(f"ember{i}", [c[0] - .5, 12.2, c[2] - .5], [d[0] + .5, 13.2, d[2] + .5], (1 if ax == "z" else -1) * k * 45 / 2, [8, 17, 8], ax))
    ops += [
        cube("anim_s", [3.5, 12.4, 7.95], [12.5, 24.4, 8.05]), cube("anim_w", [7.95, 12.45, 3.5], [8.05, 24.45, 12.5]),
        cube("stick1", [1.4, 11.6, 7.4], [2, 21, 8], -22.5, [1.7, 12, 7.7]), cube("marsh1", [.7, 18.8, 6.7], [2.7, 21.2, 8.7], -22.5, [1.7, 12, 7.7]), cube("toast1", [.6, 20.4, 6.6], [2.8, 21.3, 8.8], -22.5, [1.7, 12, 7.7]),
        cube("stick2", [14, 11.6, 8], [14.6, 19.5, 8.6], 22.5, [14.3, 12, 8.3]), cube("marsh2", [13.3, 17.3, 7.3], [15.3, 19.7, 9.3], 22.5, [14.3, 12, 8.3]), cube("toast2", [13.2, 18.9, 7.2], [15.4, 19.8, 9.4], 22.5, [14.3, 12, 8.3]),
        cube("mug", [10.6, 11.6, .8], [12.8, 13.8, 3]), cube("cocoa", [11, 13.1, 1.2], [12.4, 13.95, 2.6]), cube("mug_h", [12.7, 12.2, 1.6], [13.6, 13.4, 2.2]),
    ]
    return ops, [
        ("snow_*", FUR), ("ash", auto("#4a4148", "--contrast", "0.5")), ("stone*", STONE), ("log*", auto("#7a5233", "--contrast", "0.5", "--pattern", "grain", "--pattern-scale", "2", "--ao", "0.3")), ("ember*", pal("#ffd27a,#ff9a3c,#f0602a", "--contrast", "0.5")),
        ("anim_*", SHINE), ("stick*", auto("#8a5f3c")), ("marsh*", pal("#fffaf2,#f7ede4,#ead9d0")), ("toast*", auto("#d09a58", "--contrast", "0.4")), ("mug", RED), ("mug_h", RED), ("cocoa", auto("#7a4a30")),
    ], {"glow": {"anim_*": 15, "ember*": 13}, "anim": (burn, 24, 2)}


def snow_bunny():
    """A snow rabbit: leaves for ears, berries for eyes, on a lacquer tray."""
    o = [10.2, 18, 5.6]
    return [
        cube("tray", [1.8, 10.6, 1.4], [14.2, 11.5, 14.6]), *both(cube("rim_l", [1.2, 10.5, .8], [2.3, 12.2, 15.2]), cube("gold_l", [1.1, 11.4, 7], [2.4, 12.3, 9])), cube("rim_n", [2.2, 10.45, .75], [13.8, 12.15, 1.8]), cube("rim_s", [2.2, 10.45, 14.2], [13.8, 12.15, 15.25]),
        cube("snow_a", [3.4, 11.4, 3.2], [12.6, 18, 12.8]), cube("snow_x", [2.6, 11.45, 4.2], [13.4, 16.8, 11.8]), cube("snow_z", [4.2, 11.35, 2.4], [11.8, 17, 13.6]), cube("snow_top", [4.4, 17.6, 4.2], [11.6, 19, 11.8]), cube("snow_top2", [5.6, 18.8, 5.6], [10.4, 19.6, 10.6]),
        cube("snow_tail", [6.6, 13, 13.2], [9.4, 15.6, 15]),
        *both(cube("leaf_l", [4.4, 17.6, 5.2], [7.2, 24.4, 6], 22.5, [16 - o[0], *o[1:]]), cube("leaf_tip_l", [5, 24.2, 5.25], [6.6, 26, 5.95], 22.5, [16 - o[0], *o[1:]]), cube("vein_l", [5.65, 18, 5], [5.95, 25, 5.5], 22.5, [16 - o[0], *o[1:]]),
              cube("berry_l", [4.7, 14.1, 1.8], [6.5, 15.9, 3]), cube("shine_l", [4.85, 15.1, 1.65], [5.4, 15.7, 2.4]), cube("pink_l", [4.3, 12.7, 2.15], [5.8, 13.6, 3])),
        cube("pink_nose", [7.5, 13.6, 2.1], [8.5, 14.3, 3]),
        # a mandarin and a pine sprig beside it
        cube("orange", [10.9, 11.42, 1.6], [13.7, 13.65, 4.4]), cube("orange_y", [11.3, 11.3, 2.1], [13.3, 14, 4.1]), cube("leaf_o", [12, 13.8, 2.7], [13.4, 14.4, 3.6], 22.5, [12.3, 14, 3]),
        cube("pine1", [2.4, 11.5, 2], [5.4, 12.4, 3.2], 22.5, [3, 12, 2.6], "y"), cube("pine2", [2.4, 11.45, 2.4], [5.4, 12.5, 3.4], -22.5, [3, 12, 2.6], "y"), cube("berry_t", [2.5, 11.8, 1.95], [3.7, 13, 3.15]),
    ], [
        ("tray", auto("#8f2730")), ("rim_*", auto("#a8323a", "--highlight", "0.5", "--ao", "0.3")), ("gold_*", GOLD), ("snow_*", FUR), ("leaf_*", auto("#4f9a52", "--contrast", "0.35", "--highlight", "0.4")), ("vein_*", ["--color", "#a9d49a"]),
        ("berry_*", BERRY), ("shine_*", SHINE), ("pink_*", PINK), ("orange*", auto("#f0932f", "--contrast", "0.25", "--highlight", "0.5")), ("pine*", LEAF),
    ], {}


def bungeoppang_pack():
    """A giant fish-shaped pastry, seen from its side, in a paper sleeve."""
    o = [8, 1, 8]
    def c(n, a, b, d=0): return cube(n, a, b, -22.5 + d, o)
    cols = ((-3.4, -1.9, -1.2, 3.2), (-2, .2, -3, 5.2), (.1, 9, -4, 6.2), (8.9, 11.6, -3, 5.2), (11.5, 13.6, -1.6, 3.8))  # x0, x1, y0, y1, nose first
    return [
        *(c(f"bread_{i}", [a, l, 6.2 - (i % 2) * .05], [b, h, 10.6 + (i % 2) * .05]) for i, (a, b, l, h) in enumerate(cols)), c("bread_mid", [1, -2.6, 6], [10.4, 4.8, 11.4]),
        *(c(f"crust_rim{i}", [a - .5, l - .6, 7.8 + i * .02], [b + .5, h + .6, 8.9 + i * .02]) for i, (a, b, l, h) in enumerate(cols)),
        c("bread_tail1", [13.3, -.6, 6.8], [15.4, 2.8, 10]), c("bread_tail2", [15.2, 1.2, 6.9], [18.4, 5.4, 9.9]), c("bread_tail3", [15.2, -3.2, 6.95], [18.4, 1, 9.85]), *(c(f"crust_t{i}", [15.8, y, 9.6], [18, y + .5, 10.3]) for i, y in enumerate((-2.4, -1, 2.6, 4))),
        c("bread_top", [3, 6, 7], [9.4, 8, 9.8]), *(c(f"crust_top{i}", [3.8 + i * 1.8, 6.1, 9.4], [4.3 + i * 1.8, 7.6, 10.2]) for i in range(3)), c("bread_fin", [4.6, -6, 7.1], [7.6, -3.8, 9.7]),
        # moulded details: eye, smile, gill, scales
        c("crust_eye", [-.6, 1.2, 10.3], [2.2, 4, 11.6]), c("bread_eye", [0, 1.8, 10.4], [1.6, 3.4, 11.9]), c("dark_eye", [.4, 2.2, 10.5], [1.2, 3, 12.1]), c("dark_mouth", [-3.6, .2, 10], [-1.4, .7, 10.9]), c("dark_mouth2", [-1.6, .6, 10], [-1.1, 1.2, 10.95]),
        c("crust_gill1", [3, -1.4, 11], [3.6, 3.6, 11.8]), c("crust_gill2", [2.5, 3.2, 11], [3.1, 4.5, 11.75]), c("crust_gill3", [2.5, -2.4, 11], [3.1, -1, 11.75]),
        *(c(f"crust_s{i}{j}", [x, y, 11], [x + .5, y + 1.6, 11.75]) for i, x in enumerate((5.2, 7, 8.8)) for j, y in enumerate((-1.9, .4, 2.7) if i % 2 == 0 else (-.8, 1.5))),
        # sweet bean filling where somebody took a bite
        c("bean1", [9.4, 5, 7], [11.4, 6.2, 10]), c("bean2", [10, 5.6, 7.6], [11, 6.8, 9.4]),
        c("paper", [5.2, -7.2, 5.7], [13, -1.6, 12]), c("paper_red", [5.1, -2.8, 5.65], [13.1, -2.1, 12.1]), c("paper_red2", [5.1, -6.4, 5.65], [13.1, -5.8, 12.1]), c("paper_p1", [7.6, -5.2, 11.8], [9.8, -3.4, 12.2]), c("paper_p2", [9.6, -5, 11.8], [10.6, -3.6, 12.25]),
        *straps(),
    ], [
        ("bread_*", pal("#eeb565,#dd9c49,#c88237", "--contrast", "0.3", "--ao", "0.3", "--highlight", "0.35")), ("crust_*", auto("#a8642a", "--contrast", "0.25", "--highlight", "0.45")), ("dark_*", ["--color", "#5a3014"]), ("bean*", auto("#6a2f34", "--contrast", "0.5")), ("paper", pal("#fbf5e6,#f0e6cf,#ddcfb2", "--contrast", "0.35", "--ao", "0.3")), ("paper_*", auto("#c8353d")), ("strap_*", LEATHER),
    ], {"slot": "back"}


def mailbox_pack():
    return [
        cube("red_body", [3.2, -6, 5.8], [12.8, 7, 14]), cube("red_top1", [3.6, 6.9, 6], [12.4, 8.8, 13.6]), cube("red_top2", [4.6, 8.6, 6.4], [11.4, 10, 13]), cube("iron_foot", [2.8, -7.4, 5.7], [13.2, -5.7, 14.4]),
        cube("red_cap", [2.8, 6.2, 5.7], [13.2, 7.2, 14.4]), cube("red_hood", [4, 4.9, 13.4], [12, 5.8, 15.6], 22.5, [8, 5.4, 13.8], "x"), cube("slot", [4.6, 3.2, 13.6], [11.4, 4.9, 14.15]),
        cube("gold_f1", [4.2, -4.8, 13.7], [11.8, -4.3, 14.25]), cube("gold_f2", [4.2, 2, 13.7], [11.8, 2.5, 14.25]), cube("gold_f3", [4.25, -4.4, 13.65], [4.75, 2.1, 14.2]), cube("gold_f4", [11.25, -4.4, 13.65], [11.75, 2.1, 14.2]),
        cube("letter_big", [5.6, -3.2, 13.8], [10.4, .4, 14.6]), cube("flap_a", [5.7, -1.2, 14], [8.2, -.7, 14.75], -22.5, [8, -1.6, 14]), cube("flap_b", [7.8, -1.2, 14], [10.3, -.7, 14.75], 22.5, [8, -1.6, 14]), cube("seal", [7.3, -2.2, 14.1], [8.7, -.8, 15.1], 45, [8, -1.5, 14.5]),
        cube("letter_1", [5, 2.6, 13], [8, 5, 16.4], 22.5, [6.5, 4, 14], "y"), cube("letter_2", [8.2, 3.2, 13], [10.8, 3.6, 17], -22.5, [9.5, 3.4, 14], "y"), cube("seal_1", [8.9, 3.1, 15.4], [10, 3.75, 16.5], -22.5, [9.5, 3.4, 14], "y"),
        cube("snow1", [4, 9.4, 6.2], [12, 10.8, 12.6]), cube("snow2", [3, 7, 8.6], [5, 8.1, 14.3]), cube("snow3", [10.6, 6.95, 10], [13, 8.6, 14.5]), cube("snow4", [5.4, 10.4, 7.6], [10, 11.6, 11.6]),
        *both(cube("leaf_l", [4.9, 7.2, 13.5], [8, 9, 14.4], 22.5, [8, 8, 14])), cube("berry1", [7.1, 7.3, 13.9], [8.3, 8.5, 15.1]), cube("berry2", [8, 7.9, 13.8], [9.1, 9, 14.9]),
        # parcels and letters strapped to the sides
        cube("parcel", [.6, -5, 7.2], [3.4, .6, 12.4]), cube("green_r1", [.5, -2.8, 7.1], [3.5, -1.8, 12.5]), cube("green_r2", [.45, -5.1, 9.4], [3.45, .7, 10.4]), cube("letter_3", [12.6, -5, 7.4], [13.7, 1.2, 11.6], 22.5, [13, -2, 9.5], "x"), cube("letter_4", [13.5, -5.4, 8.4], [14.4, .2, 12.4], -22.5, [14, -2, 10], "x"), cube("seal_3", [14.2, -3, 9.8], [14.8, -1.8, 11], -22.5, [14, -2, 10], "x"),
        cube("ice1", [4.2, 3.4, 15], [4.9, 5.2, 15.7]), cube("ice2", [10.8, 2.8, 15], [11.6, 5.2, 15.7]), *straps(),
    ], [
        ("red_*", auto("#c02f38", "--contrast", "0.3", "--ao", "0.4", "--highlight", "0.5", "--gradient", "0.15")), ("iron_*", auto("#59616d", "--highlight", "0.5")), ("slot", ["--color", "#3a1418"]), ("gold_*", GOLD), ("letter_*", pal("#fffdf5,#f5eddc,#e6dac2")), ("flap_*", auto("#cbb98f")), ("seal*", BERRY),
        ("snow*", FUR), ("leaf_*", LEAF), ("berry*", BERRY), ("parcel", auto("#c39a66", *CLOTH)), ("green_*", auto("#3c8a4a")), ("ice*", ICE), ("strap_*", LEATHER),
    ], {"slot": "back"}


def ice_turtle_pack():
    """A baby turtle with an ice shell holding on to the wearer's back."""
    shell = [cube("rim_a", [2.6, -5.4, 6.6], [13.4, 5.4, 8.4]), cube("rim_x", [1.6, -3.8, 6.65], [14.4, 3.8, 8.35]), cube("rim_y", [4.2, -6.4, 6.7], [11.8, 6.4, 8.3]),
             cube("shell_1", [3, -4.8, 8], [13, 4.8, 10.4]), cube("shell_1x", [2.4, -3.2, 8.05], [13.6, 3.2, 10.2]), cube("shell_1y", [4.6, -5.6, 8.1], [11.4, 5.6, 10.3]), cube("shell_2", [4, -3.8, 10.2], [12, 3.8, 12.2]), cube("shell_3", [5.4, -2.4, 12], [10.6, 2.4, 13.4])]
    for i, (x, y, r, z) in enumerate(((8, 0, 1.7, 13), (5.2, 2.9, 1.4, 11.6), (10.8, 2.9, 1.4, 11.6), (5.2, -2.9, 1.4, 11.6), (10.8, -2.9, 1.4, 11.6), (3.7, 0, 1.3, 11.3), (12.3, 0, 1.3, 11.3), (8, 4.6, 1.3, 10), (8, -4.6, 1.3, 10))):
        shell += [cube(f"ice_s{i}", [x - r, y - r * .55, z], [x + r, y + r * .55, z + 1.1]), cube(f"ice_t{i}", [x - r * .6, y - r, z + .04], [x + r * .6, y + r, z + 1.05])]
    return [
        cube("skin_belly", [3.4, -4.6, 5.6], [12.6, 4.6, 7]), *shell,
        cube("skin_neck", [6.2, 5, 6.4], [9.8, 8.4, 9.4]), cube("skin_head", [4.8, 7.4, 6.8], [11.2, 12.4, 12.4]), cube("skin_head_x", [4.3, 8.2, 7.6], [11.7, 11.6, 11.6]), cube("skin_head_y", [5.6, 12.2, 7.6], [10.4, 13.2, 11.4]), cube("skin_snout", [5.8, 7.8, 12.2], [10.2, 10, 13.4]),
        *both(cube("eye_l", [4.9, 9.2, 11.8], [6.4, 11.2, 12.8]), cube("shine_l", [5, 10.4, 12.2], [5.6, 11, 13]), cube("blush_l", [4.6, 8, 11.7], [5.7, 8.9, 12.7]), cube("dark_l", [7, 9, 13], [7.4, 9.4, 13.6]),
              cube("skin_arm_l", [-.6, 2.4, 6.2], [4, 5.4, 8], -45, [3.4, 4, 7]), cube("skin_hand_l", [-2, 2.8, 6.25], [-.4, 5, 7.95], -45, [3.4, 4, 7]), cube("skin_leg_l", [.4, -6.4, 6.2], [4.4, -3.8, 8], 45, [3.8, -4.8, 7])),
        cube("dark_mouth", [7.2, 8.3, 13.1], [8.8, 8.7, 13.6]), cube("skin_tail", [7.2, -8.4, 6.8], [8.8, -5.8, 8.2]),
        cube("red_scarf", [5.4, 6, 5.9], [10.6, 7.6, 10.2]), cube("red_tail", [9.4, 3.4, 9.6], [10.9, 7, 11.4], 22.5, [10, 6.8, 10]),
        cube("snow1", [5.2, 12.9, 7.4], [9.6, 14, 10.8]), cube("snow2", [4.4, 5.1, 8], [11, 6.15, 10.9]), *straps(),
    ], [
        ("skin_*", pal("#a6e3d4,#7fcdbe,#5bb0a6,#43918c", "--contrast", "0.4", "--ao", "0.35", "--highlight", "0.3", "--pattern", "spots", "--pattern-scale", "4", "--pattern-color", "#58a89e")), ("rim_*", auto("#e9dcc0", "--contrast", "0.3", "--ao", "0.3")), ("shell_*", auto("#3a6fa0", "--contrast", "0.35", "--ao", "0.4", "--highlight", "0.3")), ("ice_*", ICE),
        ("eye_*", DARK), ("dark_*", DARK), ("shine_*", SHINE), ("blush_*", PINK), ("red_*", RED), ("snow*", FUR), ("strap_*", LEATHER),
    ], {"slot": "back"}


def snowman_lollipop():
    ops = [cube("stick", [7.4, -1, 7.4], [8.6, 13, 8.6]), *ball("snow_low", [8, 15, 8], 3.6, 2.9, 2.2), *ball("snow_head", [8, 20.4, 8], 2.9, 2.3, 1.8),
           cube("red_scarf", [5.3, 17.2, 5.3], [10.7, 18.5, 10.7]), cube("red_tail", [9.1, 14.6, 4.3], [10.4, 17.8, 5.6]), cube("red_tail2", [5.6, 14.6, 10.4], [6.9, 17.8, 11.7]),
           cube("hat_brim", [5, 22.4, 5], [11, 23.2, 11]), cube("hat_top", [5.9, 23, 5.9], [10.1, 26.4, 10.1]), cube("gold_band", [5.8, 23.2, 5.8], [10.2, 24.1, 10.2]), cube("leaf1", [8.2, 23.6, 5.2], [10, 24.8, 5.95], 22.5, [8.6, 24, 5.6]), cube("berry", [7.6, 23.5, 5], [8.6, 24.5, 6]),
           cube("green_bow1", [5.4, 10.2, 7], [7.6, 12, 9], 22.5, [7.6, 11, 8]), cube("green_bow2", [8.4, 10.2, 7.05], [10.6, 12, 8.95], -22.5, [8.4, 11, 8]), cube("green_knot", [7.1, 10.3, 7.1], [8.9, 11.9, 8.9]),
           *both(cube("arm_l", [1.8, 15.6, 7.7], [5, 16.2, 8.3], -22.5, [5, 15.8, 8]), cube("twig_l", [2.2, 16, 7.75], [2.8, 17.6, 8.25], -22.5, [5, 15.8, 8]))]
    for s, f in (("n", lambda a, b: (a, b)), ("s", lambda a, b: (16 - b, 16 - a))):  # a face on both sides: the holder sees the back
        def c(n, x0, y0, x1, y1, a, b): return cube(f"{n}_{s}", [x0, y0, f(a, b)[0]], [x1, y1, f(a, b)[1]])
        ops += [c("eye1", 6.5, 20.8, 7.3, 21.8, 4.9, 6), c("eye2", 8.7, 20.8, 9.5, 21.8, 4.9, 6), c("carrot", 7.5, 19.8, 8.5, 20.7, 3.6, 6), c("pink1", 6, 19.6, 6.9, 20.3, 4.95, 6), c("pink2", 9.1, 19.6, 10, 20.3, 4.95, 6),
                c("button1", 7.6, 15.8, 8.4, 16.6, 4.1, 5), c("button2", 7.6, 13.8, 8.4, 14.6, 4.1, 5)]
    return ops, [
        ("stick", ["--color", "#f3eeea", "--pattern", "stripes", "--pattern-scale", "2", "--pattern-color", "#c8353d"]), ("snow_*", FUR), ("red_*", RED), ("hat_*", auto("#3b4356", *CLOTH)), ("gold_band", GOLD), ("leaf1", LEAF), ("berry", BERRY), ("green_*", auto("#3c8a4a", *CLOTH)),
        ("arm_*", auto("#6e4c36")), ("twig_*", auto("#6e4c36")), ("eye*", DARK), ("button*", DARK), ("carrot_*", auto("#ee8a34")), ("pink*", PINK),
    ], {"slot": "hand", "hold": "cup"}


def jellyfish_balloon():
    return [
        cube("anim_bell0", [5, 18.4, 5], [11, 19.6, 11]), cube("anim_bell1", [3.4, 16.4, 3.4], [12.6, 18.6, 12.6]), cube("anim_bell2", [2, 11, 2], [14, 16.6, 14]), cube("anim_bell3", [1, 11.6, 3.6], [15, 15.6, 12.4]), cube("anim_bell4", [3.6, 11.55, 1], [12.4, 15.55, 15]),
        *(cube(f"frill_{i}", [x - 1.3, 9.9, z - .9 if abs(x - 8) < 6 else z - 1.3], [x + 1.3, 11.8, z + .9 if abs(x - 8) < 6 else z + 1.3]) for i, (x, z) in enumerate(((4, 2.4), (8, 2), (12, 2.4), (4, 13.6), (8, 14), (12, 13.6), (2, 5.6), (2, 10.4), (14, 5.6), (14, 10.4)))),
        cube("inner", [4, 9.6, 4], [12, 11.2, 12]), cube("arm1", [6, 2.5, 6], [7.6, 10, 7.6]), cube("arm2", [8.6, 1, 8.4], [10.2, 10, 10]), cube("arm3", [8.5, 4, 5.8], [9.9, 10, 7.2]), cube("arm4", [5.8, 3.4, 8.9], [7.2, 10, 10.3]),
        cube("anim_n", [3.4, -6, 3.6], [12.6, 10, 3.7]), cube("anim_s", [3.4, -6.05, 12.3], [12.6, 9.95, 12.4]), cube("anim_w", [3.5, -6, 3.8], [3.6, 10, 12.2]), cube("anim_e", [12.4, -6.05, 3.8], [12.5, 9.95, 12.2]),
        *both(cube("eye_l", [4.6, 12.7, .6], [6.1, 14.7, 1.6]), cube("shine_l", [4.65, 13.85, .45], [5.35, 14.65, 1.3]), cube("blush_l", [3.8, 11.9, .75], [5.3, 12.7, 1.6])), cube("mouth1", [7.4, 12.6, .7], [8.6, 13.1, 1.6]),
        cube("snow1", [4.6, 19.2, 4.8], [11.2, 20.6, 11.1]), cube("snow2", [6.2, 20.3, 6.2], [9.8, 21.3, 9.8]),
        # a snowflake hair clip
        *(cube(f"flake{i}", [12.2, 17.6, 1.9 + i * .05], [12.9, 21.6, 2.6 + i * .05], d, [12.55, 19.6, 2.3]) for i, d in enumerate((0, 45, -45))), cube("flake3", [10.55, 19.25, 2.1], [14.55, 19.95, 2.75]), cube("gold_dot", [12, 19.05, 1.6], [13.1, 20.15, 2.7]),
    ], [
        ("anim_*", ["--color", "#9ab4fa"]), ("frill_*", pal("#f3f7ff,#d8e2ff,#b9c4fa", "--highlight", "0.4")), ("inner", auto("#8a80dc")), ("arm*", pal("#f7e9ff,#e0c8fa,#bfa4ee", "--gradient", "0.2")), ("eye_*", ["--color", "#2c2f5a"]), ("shine_*", SHINE), ("blush_*", PINK), ("mouth1", ["--color", "#2c2f5a"]),
        ("snow*", FUR), ("flake*", pal("#ffffff,#e3f6ff")), ("gold_dot", GOLD),
    ], {"slot": "balloon", "scale": 2, "lift": -12, "glow": {"anim_*": 10, "arm*": 6, "frill_*": 5}, "anim": (drift_jelly, 24, 3)}


def sky_island_balloon():
    ops = [
        cube("snow_a", [0, 7, 1.4], [16, 9, 14.6]), cube("snow_z", [1.6, 7.05, 0], [14.4, 8.95, 16]), cube("dirt_a", [.8, 5, 1.2], [15.2, 7.2, 14.8]), cube("dirt_b", [2.4, 2.8, 2.6], [13.8, 5.2, 13.2]), cube("stone_c", [4, .4, 4.2], [12.2, 3, 12]), cube("stone_d", [5.6, -2, 5.6], [10.4, .6, 10]), cube("stone_e", [6.8, -4, 6.8], [9.2, -1.8, 9]),
        *(cube(f"ice_d{i}", [x - .6, y, z - .6], [x + .6, y + 3.4, z + .6]) for i, (x, y, z) in enumerate(((3.2, .6, 4), (12.6, .2, 10.6), (4.65, -2.1, 10.75), (11, -2.4, 5.2), (1.8, 2.8, 11), (14, 2.9, 5)))),
        # cabin
        cube("wall", [1.8, 8.8, 7], [8, 13, 13]), *(cube(f"log{i}", [1.5, 9.4 + i * 1.3, 6.7], [8.3, 10 + i * 1.3, 13.3]) for i in range(3)), cube("gable", [2.9, 12.8, 7.02], [6.9, 14.6, 12.98]), cube("gable2", [3.9, 14.4, 7.05], [5.9, 15.6, 12.95]),
        cube("roof_l", [-.6, 15.2, 6.2], [5.4, 16.2, 13.8], 45, [4.9, 15.7, 10]), cube("roof_r", [4.4, 15.15, 6.25], [10.4, 16.15, 13.75], -45, [4.9, 15.7, 10]),
        cube("door", [3.1, 8.9, 6.5], [5, 11.9, 7.2]), cube("gold_knob", [4.4, 10.2, 6.3], [4.8, 10.7, 6.8]), cube("window1", [5.9, 10, 6.45], [7.5, 11.7, 7.1]), cube("window2", [7.9, 10, 9], [8.45, 11.8, 11.2]),
        cube("chimney", [6, 13, 10.5], [7.8, 18.6, 12.3]), cube("snow_ch", [5.8, 18.2, 10.3], [8, 19.2, 12.5]),
        # tree, pond, snowman, lamp
        cube("trunk", [11.4, 8.8, 10.4], [12.6, 10.6, 11.6]), cube("tree1", [9.4, 10.2, 8.4], [14.6, 12.4, 13.6]), cube("tree2", [10.2, 12.3, 9.2], [13.8, 14.6, 12.8]), cube("tree3", [11, 14.5, 10], [13, 16.8, 12]), cube("star", [11.5, 16.6, 10.5], [12.5, 18, 11.5]),
        cube("snow_t1", [9.2, 11.8, 8.2], [12.4, 12.8, 11.2]), cube("snow_t2", [11.6, 14, 10.8], [14, 15, 13]), cube("red_o1", [13.9, 10.8, 8.8], [14.9, 11.8, 9.8]), cube("gold_o2", [10.6, 12.9, 8.8], [11.5, 13.8, 9.7]),
        cube("pond", [9, 8.72, 2.2], [14, 9.15, 6.4]), cube("pond2", [10, 8.75, 1.45], [13, 9.1, 7.2]), cube("snow_m1", [5.8, 8.9, 2.2], [8.2, 11, 4.6]), cube("snow_m2", [6.1, 10.9, 2.55], [7.9, 12.6, 4.3]), cube("red_m", [5.9, 10.6, 2.3], [8.1, 11.2, 4.5]), cube("carrot", [6.7, 11.4, 1.6], [7.3, 11.9, 2.7]), cube("eye1", [6.4, 11.9, 2.3], [6.8, 12.3, 2.8]), cube("eye2", [7.2, 11.9, 2.3], [7.6, 12.3, 2.8]),
        cube("iron_post", [1.4, 8.8, 2.4], [2, 13.4, 3]), cube("lamp", [.9, 13.2, 1.9], [2.5, 15, 3.5]), cube("iron_cap", [.7, 14.9, 1.7], [2.7, 15.6, 3.7]),
        cube("path", [3.2, 8.75, 2.6], [4.9, 9.1, 6.6]),
    ]
    return ops, [
        ("snow_*", FUR), ("dirt_*", auto("#8a6a4c", "--contrast", "0.5", "--ao", "0.3")), ("stone_*", STONE), ("ice_*", ICE), ("wall", auto("#9a6b42", "--contrast", "0.35")), ("gable*", auto("#9a6b42", "--contrast", "0.35")), ("log*", auto("#7c5433", "--highlight", "0.4")), ("roof_*", FUR), ("door", auto("#a8323a")), ("gold_*", GOLD),
        ("window*", pal("#fff2b0,#ffd866,#ffbf48")), ("chimney", auto("#a0584a", "--pattern", "bricks", "--pattern-scale", "2")), ("trunk", auto("#6e4c36")), ("tree*", auto("#2f7a48", "--contrast", "0.5", "--ao", "0.4")), ("star", pal("#fff6c2,#ffe17a,#f5c542")), ("red_*", BERRY), ("pond*", ICE), ("carrot", auto("#ee8a34")), ("eye*", DARK),
        ("iron_*", auto("#3f4652", "--highlight", "0.5")), ("lamp", pal("#fff6cf,#ffe48a,#ffcf5a")), ("path", STONE),
    ], {"slot": "balloon", "scale": 2, "lift": -12, "glow": {"window*": 14, "lamp": 15, "star": 12}}


def snow_tit_balloon():
    return [
        cube("fluff_core", [2, 2, 2], [14, 13.6, 14]), cube("fluff_x", [1, 3.4, 3.25], [15, 12.2, 12.85]), cube("fluff_z", [3, 3.2, 1], [13, 12.4, 15]), cube("fluff_y", [3.2, 1, 3.2], [12.8, 14.8, 12.8]), cube("fluff_crown", [4.4, 14.4, 4.4], [11.6, 15.8, 11.6]),
        *both(cube("wing_l", [.2, 5, 5.4], [1.7, 10.4, 11.6]), cube("wing_w_l", [-.1, 6, 7.4], [1.5, 7, 13.4]), cube("wing_tip_l", [.4, 4.4, 10.6], [1.6, 7.6, 15]), cube("wing_pink_l", [.3, 9.8, 5.8], [1.6, 11.2, 10]),
              cube("eye_l", [4.2, 7.6, .55], [5.9, 9.4, 1.6]), cube("shine_l", [4.35, 8.6, .4], [5, 9.25, 1.3]), cube("blush_l", [3.2, 6, .8], [4.9, 7.1, 1.6]), cube("foot_l", [5, -.4, 5.6], [6.6, 1.2, 8.2])),
        cube("beak", [7.3, 7, -.4], [8.7, 8, 1.4]), cube("beak_low", [7.45, 6.4, .05], [8.55, 7.1, 1.35]), cube("fluff_belly", [4.4, 2.4, .7], [11.6, 5.4, 2]),
        cube("tail_a", [6.6, 5.4, 14.4], [9.4, 6.8, 23], 22.5, [8, 6, 14.6], "x"), cube("tail_w", [5.9, 5.3, 14.6], [10.1, 6.3, 20.6], 22.5, [8, 6, 14.6], "x"),
        cube("knit_brim", [4, 14.8, 4], [12, 16.8, 12]), cube("knit_cap", [4.7, 16.6, 4.7], [11.3, 19.4, 11.3]), cube("knit_top", [6, 19.2, 6], [10, 20.6, 10]), *ball("pom", [8, 21.9, 8], 1.9, 1.5, 1.1),
        cube("leaf_h1", [7.8, 15.2, 3.1], [10.8, 16.7, 4], 22.5, [8, 16, 3.6]), cube("leaf_h2", [5.2, 15.2, 3.15], [8.2, 16.7, 4.05], -22.5, [8, 16, 3.6]), cube("berry_h1", [7.1, 15.4, 2.7], [8.4, 16.7, 4]), cube("berry_h2", [8.2, 14.9, 2.8], [9.3, 16, 4.1]),
    ], [
        ("fluff_*", pal("#ffffff,#f6f7f9,#e8edf3,#d6dfe9", "--contrast", "0.3", "--ao", "0.25", "--highlight", "0.2")), ("wing_*", auto("#4a4650", "--contrast", "0.4", "--highlight", "0.4")), ("wing_w_*", pal("#f5f3f0,#ded6d0")), ("wing_pink_*", auto("#c79a96", "--contrast", "0.3")), ("eye_*", DARK), ("shine_*", SHINE), ("blush_*", PINK), ("foot_*", auto("#5a4a44")), ("beak*", auto("#45413f", "--highlight", "0.5")),
        ("tail_a", auto("#3f3c46", "--contrast", "0.4")), ("tail_w", pal("#f5f3f0,#ded6d0")), ("leaf_*", LEAF), ("berry_*", BERRY), ("knit_brim", FUR), ("knit_cap", auto("#3f8f93", *CLOTH, "--pattern", "checker", "--pattern-scale", "2", "--pattern-color", "#357d82")), ("knit_top", auto("#3f8f93", *CLOTH)), ("pom_*", FUR),
    ], {"slot": "balloon", "scale": 2, "lift": -12}


ITEMS = [baby_seal, campfire_hat, snow_bunny, bungeoppang_pack, mailbox_pack, ice_turtle_pack, snowman_lollipop, jellyfish_balloon, sky_island_balloon, snow_tit_balloon]

if __name__ == "__main__":
    for it in ITEMS:
        if len(sys.argv) < 2 or it.__name__ in sys.argv[1:]: build(it)
