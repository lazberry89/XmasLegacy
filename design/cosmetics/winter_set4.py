"""Fifth batch of cosmetics. Same rules and coordinates as build.py, which does the work.
Usage: python winter_set4.py [id ...]"""
import math, random, sys

from build import BERRY, CLOTH, FUR, GOLD, ICE, LEAF, auto, build, cube, pal, straps
from winter_set import LEATHER, RED
from winter_set2 import DARK, PINK, SHINE, WHITE_FUR, both

GREEN, BLUE = auto("#3c8a4a", *CLOTH), auto("#4f8fcb", *CLOTH)
IRON = auto("#59616d", "--contrast", "0.3", "--highlight", "0.5")
LAMP = pal("#fff6cf,#ffe48a,#ffcf5a")
CANE = ["--color", "#f3eeea", "--pattern", "stripes", "--pattern-scale", "2", "--pattern-color", "#c8353d"]


def starry(px, rects, i, n):
    """A night sky whose stars twinkle out of step, with one shooting star per loop."""
    rnd = random.Random(7)
    for name, faces in sorted(rects.items()):
        for f, (x0, y0, x1, y1) in sorted(faces.items()):
            w, h = x1 - x0, y1 - y0
            for y in range(h):
                t = y / h
                for x in range(w):
                    a, b = ((24, 28, 74), (58, 52, 132)) if t < .5 else ((58, 52, 132), (86, 128, 190))
                    k = round((t * 2 % 1 + (x + y) % 2 * .08) * 5) / 5
                    px[y0 + y, x0 + x] = (*(int(p + (q - p) * k) for p, q in zip(a, b)), 255)
            for _ in range(max(1, w * h // 26)):
                x, y, p, big = rnd.randrange(w), rnd.randrange(h), rnd.random(), rnd.random() < .25
                v = .5 + .5 * math.sin(2 * math.pi * (i / n + p))
                if v > .25: px[y0 + y, x0 + x] = (int(150 + 105 * v), int(160 + 90 * v), int(200 + 20 * v), 255)
                if big and v > .7:
                    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                        if 0 <= x + dx < w and 0 <= y + dy < h: px[y0 + y + dy, x0 + x + dx] = (190, 190, 220, 255)
            if f == "south" and w > 12 and i < 9:
                for k in range(6):
                    x, y = 2 + (i - 1) * 2 - k, 2 + i - 1 - k // 2
                    if 0 <= x < w and 0 <= y < h: px[y0 + y, x0 + x] = (255 - k * 22, 250 - k * 22, 230 - k * 8, 255)


def crackle(px, rects, i, n):
    """Sparks fly out of the middle of each sheet; every spark starts over once per loop."""
    ramp = [(255, 255, 236), (255, 238, 160), (255, 202, 84), (250, 146, 44), (206, 84, 30)]
    for c, name in enumerate(sorted(rects)):
        for x0, y0, x1, y1 in rects[name].values(): px[y0:y1, x0:x1] = 0
        for f in ("north", "south") if name[-1] in "ns" else ("west", "east"):
            x0, y0, x1, y1 = rects[name][f]
            w, h = x1 - x0, y1 - y0
            rnd = random.Random(c)

            def dot(x, y, col):
                x, y = int(w / 2 + x), int(h / 2 + y)
                if 0 <= x < w and 0 <= y < h: px[y0 + y, x0 + x] = (*col, 255)

            for s in range(20):
                a, reach, t = math.radians(s * 18 + rnd.uniform(-8, 8)), rnd.uniform(.65, 1) * w / 2, (i / n + rnd.random()) % 1
                for k in range(5):  # head and a fading tail
                    r = reach * t ** .7 - k * .9
                    if r > 1: dot(math.cos(a) * r, math.sin(a) * r + 1.6 * t * t, ramp[min(4, int(t * 3) + k // 2)])
                if t > .8:
                    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)): dot(math.cos(a) * reach * t ** .7 + dx, math.sin(a) * reach * t ** .7 + 1.6 * t * t + dy, ramp[2 + (t > .9)])


def frost_dragon_head():
    return [
        cube("skin_core", [3.3, 3.4, 3.2], [12.7, 13.2, 13]), cube("skin_x", [2.7, 4.6, 4.6], [13.3, 12, 12.2]), cube("skin_top", [4.2, 13, 4.2], [11.8, 14.4, 12.2]),
        cube("skin_snout", [4.9, 5.2, -3.6], [11.1, 9, 3.6]), cube("skin_bridge", [5.8, 8.8, -2.6], [10.2, 10.2, 3.6]), cube("belly_jaw", [5.3, 2.4, -2.8], [10.7, 4.5, 3.6]), cube("mouth", [5.2, 4.2, -2.4], [10.8, 5.4, 3.4]),
        *both(cube("skin_nose_l", [5, 8.4, -3.9], [7.2, 10, -1.8]), cube("dark_nose_l", [5.6, 8.8, -4.1], [6.6, 9.5, -3.4]), cube("glow_eye_l", [3.6, 8.4, 2.3], [5.9, 10.6, 3.6]), cube("dark_eye_l", [4.8, 8.5, 2.1], [5.3, 10.5, 2.9]),
              cube("ice_brow_l", [3, 10.3, 1.7], [6.4, 11.7, 4.4], 22.5, [6.2, 10.8, 3]), cube("tooth_l", [4.8, 3.9, -3.5], [5.7, 5.6, -2.6]), cube("tooth_l2", [4.75, 4.2, -1.4], [5.5, 5.5, -.6]), cube("tooth_l3", [4.8, 4.2, .6], [5.5, 5.5, 1.4]),
              cube("horn_l1", [3, 12.4, 8.4], [5.4, 18, 10.8], 22.5, [4.2, 13, 9.6], "x"), cube("horn_l2", [3.4, 17, 11.2], [5, 22.4, 12.8], 45, [4.2, 17.6, 12], "x"), cube("ice_horn_l", [3.7, 20.4, 15.6], [4.7, 23.8, 16.6], 22.5, [4.2, 21, 16], "x"),
              cube("ice_frill_l1", [-.4, 9, 7.6], [3.6, 11.8, 8.6], -22.5, [3.2, 10, 8]), cube("ice_frill_l2", [-1, 6.4, 8.2], [3.4, 8.6, 9.2]), cube("ice_frill_l3", [.2, 3.8, 8.8], [3.6, 5.8, 9.8], 22.5, [3.2, 5, 9]),
              cube("ice_chin_l", [6, .6, -1.6], [7, 2.8, -.6])),
        *(cube(f"ice_spine{i}", [7.3, 13.4 - i * .6, z], [8.7, 17.6 - i, z + 2], -22.5, [8, 14, z + 1], "x") for i, z in enumerate((4.2, 7.2, 10.2))), cube("ice_chin", [7.4, -.4, 0], [8.6, 2.8, 1.2]),
        cube("snow1", [4.8, 14, 5], [7.6, 15, 9.6]), cube("snow2", [8.4, 9.9, -2], [10.4, 10.8, 1]),
    ], [
        ("skin_*", pal("#8fc4e4,#659fcd,#477db4,#325f96", "--contrast", "0.4", "--ao", "0.35", "--highlight", "0.35", "--pattern", "scales", "--pattern-scale", "4", "--pattern-color", "#4274ab")), ("belly_*", pal("#e8f4fa,#c9dfee,#a9c8df")), ("mouth", ["--color", "#26345c"]), ("dark_*", ["--color", "#1c2747"]),
        ("glow_*", pal("#dffcff,#8ef0fb,#4fd4ee")), ("tooth_*", pal("#fffdf2,#efe7d2")), ("horn_*", auto("#e3ecf4", "--contrast", "0.35", "--pattern", "stripes", "--pattern-scale", "3", "--pattern-color", "#b4c8da")), ("ice_*", ICE), ("snow*", FUR),
    ], {"glow": {"glow_*": 12}}


def arctic_fox_hat():
    return [
        cube("fur_body", [3, 11.4, 4.6], [12.6, 15.6, 13]), cube("fur_body_x", [2.2, 11.5, 5.8], [13.4, 14.8, 12]), cube("fur_body_z", [4.4, 11.45, 4], [11.4, 15.2, 13.8]), cube("fur_back", [4.2, 15.2, 5.8], [11.4, 16.7, 12]),
        # the tail comes round to the front and makes the pillow
        cube("fur_tail1", [1, 11.3, 7], [4, 14.6, 12.4]), cube("fur_tail2", [.6, 11.35, 2.6], [4.4, 14.8, 8]), cube("fur_tail3", [1.6, 11.25, .8], [8, 14.5, 4.6]), cube("grey_tip", [7.4, 11.4, 1], [10.4, 13.9, 4]),
        cube("fur_head", [6.2, 13.2, .6], [13.2, 18.4, 6.6]), cube("fur_head_x", [5.6, 13.8, 1.4], [13.8, 17.2, 5.8]), cube("fur_snout", [8.1, 13.3, -1.6], [11.3, 15.4, 1]), cube("nose", [9.1, 14.7, -2], [10.3, 15.6, -1]),
        cube("fur_ear1", [5.8, 17.6, 3], [8.6, 21, 4.6], 22.5, [7.4, 18, 3.8]), cube("fur_ear2", [10.8, 17.6, 3], [13.6, 21, 4.6], -22.5, [12, 18, 3.8]), cube("pink_ear1", [6.4, 18, 2.8], [8, 20.2, 3.4], 22.5, [7.4, 18, 3.8]), cube("pink_ear2", [11.4, 18, 2.8], [13, 20.2, 3.4], -22.5, [12, 18, 3.8]),
        # closed eyes
        cube("eye1", [6.9, 15.4, .4], [8.6, 15.85, 1.2]), cube("eye1a", [6.6, 15.8, .42], [7, 16.3, 1.2]), cube("eye1b", [8.5, 15.8, .42], [8.9, 16.3, 1.2]), cube("eye2", [10.8, 15.4, .4], [12.5, 15.85, 1.2]), cube("eye2a", [10.5, 15.8, .42], [10.9, 16.3, 1.2]), cube("eye2b", [12.4, 15.8, .42], [12.8, 16.3, 1.2]),
        cube("pink1", [6.3, 14.1, .45], [7.7, 15, 1.2]), cube("pink2", [11.7, 14.1, .45], [13, 15, 1.2]), cube("paw", [10.8, 11.5, .4], [13, 13.2, 4.4]), cube("paw2", [13, 11.45, 2.4], [14.6, 12.9, 5.4]),
        cube("red_collar", [6, 12.7, 5.6], [13.4, 15.4, 7.4]), cube("gold_bell", [12.8, 12.4, 5.8], [14.3, 13.9, 7.3]), cube("snow", [5.6, 16.3, 8], [9.6, 17.4, 11.4]),
    ], [
        ("fur_*", WHITE_FUR), ("grey_*", auto("#aebaca", "--contrast", "0.3")), ("paw*", pal("#ffffff,#f1f3f5,#dfe5ec")), ("nose", DARK), ("eye*", ["--color", "#3b3f52"]), ("pink*", PINK), ("red_collar", RED), ("gold_bell", GOLD), ("snow", FUR),
    ], {}


def toy_train_hat():
    ops = [cube("snow_a", [1.6, 10.6, 1.6], [14.4, 11.9, 14.4]), cube("snow_x", [.6, 10.55, 3.4], [15.4, 11.85, 12.6]), cube("snow_z", [3.4, 10.5, .6], [12.6, 11.8, 15.4])]
    for i, (a, b) in enumerate((([1.4, 1.4], [14.6, 1.9]), ([1.4, 14.1], [14.6, 14.6]), ([1.45, 1.9], [1.95, 14.1]), ([14.05, 1.9], [14.55, 14.1]), ([4, 4], [12, 4.5]), ([4, 11.5], [12, 12]), ([4.05, 4.5], [4.55, 11.5]), ([11.45, 4.5], [11.95, 11.5]))):
        ops.append(cube(f"iron_rail{i}", [a[0], 11.8, a[1]], [b[0], 12.35, b[1]]))
    for i in range(5):
        v = 2.4 + i * 2.5
        ops += [cube(f"wood_n{i}", [v, 11.75, 1], [v + .9, 12.1, 4.8]), cube(f"wood_s{i}", [v, 11.75, 11.2], [v + .9, 12.1, 15]), cube(f"wood_w{i}", [1, 11.72, v], [4.8, 12.08, v + .9]), cube(f"wood_e{i}", [11.2, 11.72, v], [15, 12.08, v + .9])]
    ops += [
        cube("trunk", [7.2, 11.8, 7.2], [8.8, 13.4, 8.8]), cube("tree1", [5, 13, 5], [11, 15.6, 11]), cube("tree2", [5.8, 15.5, 5.8], [10.2, 18, 10.2]), cube("tree3", [6.6, 17.9, 6.6], [9.4, 20.2, 9.4]), cube("star", [7.2, 20, 7.5], [8.8, 22, 8.5]), cube("star2", [7.2, 20, 7.45], [8.8, 22, 8.45], 45, [8, 21, 8]),
        cube("snow_t1", [4.8, 15, 6.6], [8, 15.9, 11.2]), cube("snow_t2", [7.6, 17.4, 5.6], [10.4, 18.3, 8.4]), cube("red_o1", [5.4, 13.8, 4.5], [6.5, 14.9, 5.6]), cube("gold_o2", [8.6, 14.2, 4.5], [9.7, 15.3, 5.6]), cube("blue_o3", [7, 16.2, 5.3], [8, 17.2, 6.3]), cube("red_o4", [10.6, 13.8, 8.4], [11.5, 14.8, 9.4]),
        # the engine on the front stretch
        cube("green_boiler", [2.2, 13.2, 1.8], [7.6, 15.8, 4.2]), cube("green_boiler_y", [2.3, 13.6, 1.5], [7.5, 15.4, 4.5]), cube("red_frame", [1.6, 12.6, 1.4], [10.6, 13.4, 4.6]), cube("red_cab", [7.4, 13.25, 1.3], [10.4, 16.8, 4.7]), cube("gold_roof", [7, 16.6, .9], [10.8, 17.4, 5.1]), cube("lit_win", [8, 14.8, 1.1], [9.8, 16.2, 4.9]),
        cube("gold_band1", [3.4, 13.1, 1.35], [3.9, 15.9, 4.65]), cube("gold_band2", [5.6, 13.1, 1.35], [6.1, 15.9, 4.65]), cube("iron_stack", [3, 15.6, 2.4], [4.2, 17.6, 3.6]), cube("iron_stack2", [2.7, 17.4, 2.1], [4.5, 18.3, 3.9]), cube("gold_dome", [5.2, 15.6, 2.4], [6.4, 16.6, 3.6]),
        cube("smoke1", [3, 18.2, 2.3], [5, 20, 4]), cube("smoke2", [4.2, 19.6, 2.6], [6.8, 21.8, 4.8]), cube("smoke3", [6, 21.2, 3], [8, 23, 5]), cube("lit_lamp", [1.4, 14.2, 2.4], [2.4, 15.4, 3.6]), cube("red_plow", [.7, 12.2, 1.6], [2, 13.2, 4.45]),
        *(cube(f"wheel{i}", [x, 12, 1.05], [x + 1.7, 13.7, 4.95]) for i, x in enumerate((2.4, 4.8, 8.2))), *(cube(f"gold_hub{i}", [x + .5, 12.5, .85], [x + 1.2, 13.2, 5.15]) for i, x in enumerate((2.4, 4.8, 8.2))),
        # a wagon of presents and one of candy
        cube("blue_car", [11.4, 12.7, 5.4], [14.6, 14.6, 10.4]), cube("gold_car", [11.2, 14.3, 5.2], [14.8, 14.9, 10.6]), cube("red_gift", [11.8, 14.6, 5.8], [14, 16.8, 8]), cube("white_r", [12.6, 14.55, 5.7], [13.2, 16.9, 8.1]), cube("green_gift", [12, 14.6, 8.2], [14.2, 16.2, 10.1]), cube("white_r2", [11.9, 14.65, 8.9], [14.3, 16.3, 9.4]),
        *(cube(f"wheel_e{i}", [11.05, 12, z], [14.95, 13.4, z + 1.4]) for i, z in enumerate((5.9, 8.5))),
        cube("green_car", [4.2, 12.7, 11.4], [10.4, 14.6, 14.7]), cube("gold_car2", [4, 14.3, 11.25], [10.6, 14.9, 14.85]), cube("cane1", [5, 14.4, 12.4], [5.9, 18, 13.3], 22.5, [5.5, 14.5, 13]), cube("cane2", [8.4, 14.4, 12.6], [9.3, 18.2, 13.5], -22.5, [8.8, 14.5, 13]), cube("snow_car", [5, 14.6, 11.8], [9.8, 15.4, 14.2]),
        *(cube(f"wheel_s{i}", [x, 12, 11.05], [x + 1.4, 13.4, 14.95]) for i, x in enumerate((5, 8.2))),
    ]
    return ops, [
        ("snow_*", FUR), ("smoke*", FUR), ("iron_*", IRON), ("wood_*", auto("#7a5233", "--contrast", "0.4")), ("trunk", auto("#6e4c36")), ("tree*", auto("#2f7a48", "--contrast", "0.5", "--ao", "0.4")), ("star*", pal("#fff6c2,#ffe17a,#f5c542")), ("green_*", GREEN), ("red_*", auto("#b8323a", "--contrast", "0.25", "--highlight", "0.5")), ("blue_*", BLUE),
        ("gold_*", GOLD), ("lit_*", LAMP), ("wheel*", auto("#343a46", "--highlight", "0.4")), ("white_*", FUR), ("cane*", CANE),
    ], {"glow": {"lit_*": 14, "star*": 12}}


def snow_mushroom_hat():
    ops = [cube("gill", [2.6, 10.2, 2.6], [13.4, 11.8, 13.4]), cube("gill_x", [1, 10.6, 4], [15, 11.75, 12]), cube("gill_z", [4, 10.65, 1], [12, 11.7, 15])]
    for i, (y, h, r) in enumerate(((11.3, 2.8, 8.4), (13.9, 2.4, 7.4), (16.1, 2, 6), (17.9, 1.5, 4.2))):  # a dome of eight-sided rings
        for n, x, z, d in (("a", r * .8, r * .8, 0), ("x", r, r * .55, .03), ("z", r * .55, r, .06)): ops.append(cube(f"cap_{i}{n}", [8 - x, y + d, 8 - z], [8 + x, y + h - d, 8 + z]))
    for i, (x, y, r, f) in enumerate(((5.4, 12.7, 1.1, "n"), (10, 12.6, .8, "n"), (8.2, 15.1, 1.2, "n"), (6, 17.1, .8, "n"), (6, 12.7, 1.2, "w"), (10.4, 12.5, .8, "w"), (8, 15.2, 1.1, "w"), (6.2, 12.6, .9, "e"), (9.8, 12.7, 1.2, "e"), (7.6, 15.1, 1, "e"), (6, 12.6, 1.2, "s"), (10.6, 12.7, .9, "s"), (8, 15.1, 1.2, "s"))):
        e = (-.4 if y < 14 else .6 if y < 16.5 else 2) if f in "nw" else (16.4 if y < 14 else 15.4)
        for t, u, v, d in (("", r, r, .4), ("b", r + .4, r * .55, .35)):
            ops.append(cube(f"dot{i}{t}", [x - u, y - v, e - d], [x + u, y + v, e + d]) if f in "ns" else cube(f"dot{i}{t}", [e - d, y - v, x - u], [e + d, y + v, x + u]))
    for i, (x, z) in enumerate(((2.4, 2.4), (13.6, 2.4), (2.4, 13.6), (13.6, 13.6))): ops.append(cube(f"dot_c{i}", [x - 1.1, 12, z - 1.1], [x + 1.1, 13.6, z + 1.1]))
    ops += [cube("snow_top", [5, 19, 5], [11.4, 20.3, 11.6]), cube("snow_top2", [6.4, 20.1, 6.2], [10, 21, 10]), cube("snow_c1", [8.6, 17.6, 8.4], [13.4, 18.7, 13]), cube("snow_c2", [1.4, 15.8, 7], [5, 16.9, 12.4]), cube("snow_c3", [8.8, 13.6, 10.8], [13.9, 14.7, 15.2])]
    for n, x, y, z, s in (("a", 12.6, 15.8, 4, 1), ("b", 14, 13.6, 2, .7), ("c", 2.6, 13.6, 3, .9)):  # little glowing ones growing on the cap
        ops += [cube(f"stem_{n}", [x - .6 * s, y, z - .6 * s], [x + .6 * s, y + 2.4 * s, z + .6 * s]), cube(f"mini_{n}1", [x - 1.8 * s, y + 2 * s, z - 1.8 * s], [x + 1.8 * s, y + 3.3 * s, z + 1.8 * s]), cube(f"mini_{n}2", [x - 1.1 * s, y + 3.2 * s, z - 1.1 * s], [x + 1.1 * s, y + 4.2 * s, z + 1.1 * s])]
    ops += [cube(f"ice{i}", [x - .5, 11.8 - h, z - .5], [x + .5, 12, z + .5]) for i, (x, z, h) in enumerate(((1.6, 1.8, 2.4), (6.6, .4, 1.8), (13.6, 1.6, 3), (.6, 8, 2), (14.8, 11.6, 2.4), (8, 15, 2.2)))]
    return ops, [
        ("gill", pal("#f6ead2,#e5d2b0,#ccb48c", "--pattern", "stripes-v", "--pattern-scale", "2", "--pattern-color", "#c9ae83", "--ao", "0.3")), ("cap_*", auto("#c2343c", "--contrast", "0.35", "--ao", "0.35", "--highlight", "0.4")), ("dot*", pal("#fffaf0,#f3e9d8,#e3d5bf")),
        ("snow_*", FUR), ("stem_*", pal("#f6ead2,#e5d2b0")), ("mini_*", pal("#a8f0ee,#6fd2dc,#4aaec8", "--highlight", "0.5")), ("ice*", ICE),
    ], {"glow": {"mini_*": 5}}


def snowboard_pack():
    def c(n, a, b): return cube(n, a, b, 22.5, [8, 2, 8])
    ops = [c("board_a", [4.6, -8, 7.4], [11.4, 12, 8.6]), c("board_b1", [5.2, 11.8, 7.45], [10.8, 14.2, 8.55]), c("board_b2", [6.2, 14, 7.5], [9.8, 15.4, 8.5]), c("board_c1", [5.2, -10.2, 7.45], [10.8, -7.8, 8.55]), c("board_c2", [6.2, -11.4, 7.5], [9.8, -10, 8.5]),
           c("edge_l", [4.3, -8.2, 7.7], [4.75, 12.2, 8.3]), c("edge_r", [11.25, -8.2, 7.7], [11.7, 12.2, 8.3])]
    for i, (y, w) in enumerate(((-2.4, 3.3), (-1.4, 3), (-.4, 2.6), (.6, 2.1), (1.6, 1.6), (2.6, 1), (3.6, .5))):  # a mountain with a white peak
        ops.append(c(f"{'peak' if i > 2 else 'hill'}{i}", [8 - w, y, 8.3 + i * .005], [8 + w, y + 1.05, 8.8 + i * .005]))
    ops += [c("moon", [9.2, 3, 8.35], [10.8, 4.6, 8.8]), c("star1", [7.6, -8.6, 8.3], [8.2, -8, 8.75]), c("star2", [5.5, 3.6, 8.3], [6, 4.1, 8.75]), c("star3", [6.4, 4.8, 8.3], [6.9, 5.3, 8.75]), c("star4", [7.4, 13.8, 8.3], [7.9, 14.3, 8.75])]
    for i, y in enumerate((-6, 6)):  # bindings
        ops += [c(f"iron_plate{i}", [5.2, y, 8.5], [10.8, y + 3, 9.4]), c(f"band{i}a", [4.8, y + .3, 9.2], [11.2, y + 1.2, 11.2]), c(f"band{i}b", [4.85, y + 1.8, 9.2], [11.15, y + 2.6, 10.8]), c(f"red_back{i}", [5.4, y - .6, 9], [10.6, y + .4, 12]), c(f"gold_buckle{i}", [7.2, y + .4, 10.9], [8.8, y + 1.1, 11.5])]
    return ops + [
        c("lens", [4.6, 10.2, 9.2], [11.4, 12.8, 10.2]), c("frame1", [4.2, 9.8, 8.4], [11.8, 13.2, 9.6]), c("glint", [5.4, 11.2, 9.8], [7, 12.2, 10.4]),  # goggles round the board
        c("snow1", [5.8, 14.8, 7.2], [9.2, 16.2, 8.9]), c("snow2", [4.2, -7.8, 7.2], [6.4, -6.6, 9]), c("drop1", [5.6, -12.6, 7.6], [6.5, -10, 8.4]), c("drop2", [9, -13.4, 7.6], [9.9, -11, 8.4]),
        cube("leather_pad", [4, -3, 5.5], [12, 6, 7.5]), *straps(),
    ], [
        ("board_*", pal("#4a6fc0,#3a59a6,#2d4588,#22356c", "--contrast", "0.3", "--gradient", "0.3")), ("edge_*", auto("#c3cfdc", "--highlight", "0.6")), ("hill*", auto("#7fa7d8", "--contrast", "0.3")), ("peak*", FUR), ("moon", LAMP), ("star*", SHINE), ("iron_*", IRON), ("band*", auto("#2f3542", "--highlight", "0.4")), ("red_*", RED), ("gold_*", GOLD),
        ("lens", pal("#ffd98a,#ff9d5c,#e8608a,#9a4fc0", "--gradient", "0.5", "--highlight", "0.5")), ("frame1", auto("#f0f3f6", "--contrast", "0.2")), ("glint", SHINE), ("snow*", FUR), ("drop*", ICE), ("leather_*", LEATHER), ("strap_*", LEATHER),
    ], {"slot": "back", "glow": {"moon": 8}}


def star_jar_pack():
    return [
        cube("anim_0", [3, -5.4, 6], [13, 5.4, 14.4]), cube("anim_1", [2.2, -4.4, 6.8], [13.8, 4.4, 13.6]), cube("anim_2", [4, -5.35, 6.4], [12, 5.35, 15.2]), cube("base", [3.6, -6.4, 6.4], [12.4, -5.2, 14.4]), cube("base2", [2.8, -7.2, 5.8], [13.2, -6.2, 15]),
        cube("glass_sh", [4, 5.2, 7], [12, 6.6, 14]), cube("glass_neck", [5, 6.4, 8], [11, 8, 13]), cube("gold_neck", [4.8, 6.9, 7.8], [11.2, 7.5, 13.2]), cube("cork", [5.4, 7.8, 8.4], [10.6, 10, 12.6]), cube("cork2", [4.9, 9.6, 7.9], [11.1, 10.8, 13.1]), cube("snow_c", [5.6, 10.6, 8.6], [10.2, 11.6, 12.2]),
        # a snowy village along the bottom of the glass
        cube("snow_h1", [2, -4.8, 12.8], [7.6, -2.8, 15.6]), cube("snow_h2", [6.6, -4.9, 13], [13.8, -3.4, 15.7]), cube("snow_h3", [1.9, -4.7, 6.6], [4, -3, 13]), cube("snow_h4", [12.2, -4.75, 6.7], [14.2, -3.2, 13.2]),
        cube("house1", [3.4, -2.9, 14.4], [5.6, -.7, 15.7]), cube("snow_r1", [3, -.9, 14.2], [6, -.1, 15.9]), cube("snow_r1b", [3.7, -.2, 14.3], [5.3, .6, 15.8]), cube("lit_w1", [4.1, -2.2, 15.3], [4.9, -1.3, 15.85]),
        cube("house2", [8.8, -3.5, 14.5], [10.6, -.1, 15.75]), cube("red_r2", [8.5, -.3, 14.3], [10.9, .5, 15.95]), cube("red_r2b", [9.1, .4, 14.4], [10.3, 1.5, 15.85]), cube("lit_w2", [9.3, -1.6, 15.3], [10.1, -.7, 15.9]), cube("tree_a", [11.2, -3.5, 14.5], [12.8, -2, 15.6]), cube("tree_b", [11.5, -2.1, 14.6], [12.5, -.8, 15.5]), cube("tree_c", [6.6, -3.5, 14.5], [7.9, -2.2, 15.6]), cube("tree_d", [6.9, -2.3, 14.6], [7.6, -1.1, 15.5]),
        cube("moon1", [9.6, 1.9, 14.6], [12, 4.3, 15.6]), cube("moon2", [9.2, 2.4, 14.65], [12.4, 3.8, 15.55]),
        cube("glint1", [2.8, 2.2, 13.2], [3.4, 4.8, 14.7]), cube("glint2", [2.8, .6, 13.25], [3.35, 1.6, 14.7]), cube("red_rib", [4.7, 6.3, 7.7], [11.3, 7, 13.3]), cube("red_bow1", [8.2, 5.4, 13], [10.4, 7, 14.2], -22.5, [8.2, 6.6, 13.6]), cube("red_bow2", [5.6, 5.4, 13], [7.8, 7, 14.2], 22.5, [7.8, 6.6, 13.6]), cube("gold_star1", [7, 5.4, 13.6], [9, 7.4, 14.6]), cube("gold_star2", [7, 5.4, 13.55], [9, 7.4, 14.55], 45, [8, 6.4, 14]),
        *straps(),
    ], [
        ("anim_*", ["--color", "#3a3484"]), ("base*", auto("#8a5f3c", "--highlight", "0.4")), ("glass_*", pal("#e3f6fd,#bfe4f4,#97cbe6", "--highlight", "0.6")), ("gold_*", GOLD), ("cork*", auto("#c39a66", "--contrast", "0.5")), ("snow_*", FUR), ("house*", auto("#8a5f4a")), ("lit_*", LAMP), ("red_*", RED), ("tree_*", auto("#2f7a5a")), ("moon*", pal("#fff8da,#ffeeb0,#fbdc86")), ("glint*", SHINE),
        ("strap_*", LEATHER),
    ], {"slot": "back", "glow": {"anim_*": 9, "lit_*": 14, "moon*": 8}, "anim": (starry, 24, 3)}


def gramophone_pack():
    R = (-22.5, [8, 3, 9], "x")  # the horn looks up and back

    def ring(n, z, l, w, k=0):
        return [cube(n, [8 - w, 5 - w, z], [8 + w, 5 + w, z + l], *R), cube(f"{n}x", [8 - w - k, 5 - w * .6, z + .05], [8 + w + k, 5 + w * .6, z + l - .05], *R), cube(f"{n}y", [8 - w * .6, 5 - w - k, z + .04], [8 + w * .6, 5 + w + k, z + l - .04], *R)]

    return [
        cube("wood_box", [2.8, -6.6, 5.8], [13.2, -1.6, 14.2]), cube("wood_low", [2.2, -7.4, 5.6], [13.8, -6.2, 14.8]), cube("wood_lid", [2.4, -2, 5.7], [13.6, -.8, 14.6]), cube("gold_l1", [2.7, -5.6, 14], [13.3, -5.2, 14.4]), cube("gold_l2", [2.7, -3, 14], [13.3, -2.6, 14.4]),
        cube("gold_n1", [5.2, -4.9, 14], [6.4, -4.1, 14.6]), cube("gold_n2", [6, -4.6, 14], [6.4, -2.9, 14.55]), cube("gold_n3", [8.6, -5, 14], [9.8, -4.2, 14.6]), cube("gold_n4", [9.4, -4.7, 14], [9.8, -2.95, 14.55]), cube("gold_n5", [9.4, -3.3, 14], [10.8, -2.85, 14.6]),
        cube("disc", [3.2, -.9, 6.2], [12.8, -.2, 13.8]), cube("disc_x", [2.6, -.85, 7.4], [13.4, -.25, 12.6]), cube("red_label", [6.6, -.4, 8.6], [9.4, 0, 11.4]), cube("gold_pin", [7.7, -.2, 9.7], [8.3, .6, 10.3]),
        cube("gold_arm1", [12, -1, 6.2], [13, 3, 7.2]), cube("gold_arm2", [8.2, 2.2, 6.3], [12.6, 3.1, 7.1]), cube("gold_head", [11.9, -.2, 7], [12.9, .6, 10.4]),
        cube("gold_elbow", [7.1, 2, 6], [8.9, 5.4, 7.8]), *ring("gold_h1", 7, 2.2, 1.1), *ring("gold_h2", 9, 2, 1.9, .3), *ring("gold_h3", 10.8, 1.8, 2.9, .5), *ring("red_h4", 12.4, 1.5, 4.1, .7), *ring("gold_h5", 13.6, .8, 5, .9), cube("red_in", [4, 1, 13.8], [12, 9, 14.5], *R), cube("dark_in", [5, 2, 13.9], [11, 8, 14.6], *R), cube("black_in", [6.4, 3.4, 14], [9.6, 6.6, 14.7], *R),
        cube("iron_crank", [13.4, -4.4, 9.6], [15.4, -3.6, 10.4]), cube("iron_crank2", [14.8, -4.4, 9.7], [15.6, -1.6, 10.3]), cube("wood_knob", [14.6, -2, 9.4], [16.6, -1, 10.6]),
        cube("snow1", [2.2, -1, 11.4], [4.8, .1, 14.8]), cube("leaf1", [3, -2.6, 14.2], [5.4, -1.2, 15.1], 22.5, [4.4, -2, 14.6]), cube("leaf2", [4.4, -2.6, 14.2], [6.8, -1.2, 15.15], -22.5, [5.2, -2, 14.6]), cube("berry", [4.2, -2.6, 14.4], [5.4, -1.4, 15.6]), *straps(),
    ], [
        ("wood_*", auto("#7c4a2c", "--contrast", "0.4", "--pattern", "grain", "--pattern-scale", "2", "--ao", "0.3", "--highlight", "0.4")), ("gold_*", GOLD), ("disc*", auto("#2a2c36", "--contrast", "0.25", "--highlight", "0.4")), ("red_*", auto("#a82f3a", "--contrast", "0.3", "--highlight", "0.4")), ("dark_in", auto("#7c1f2c")), ("black_in", ["--color", "#3a1018"]), ("iron_*", IRON), ("snow1", FUR), ("leaf*", LEAF), ("berry", BERRY), ("strap_*", LEATHER),
    ], {"slot": "back"}


def sparkler():
    Y = 19  # where it burns
    return [
        cube("grip", [7.2, 2, 7.2], [8.8, 10, 8.8]), cube("gold_cap", [7, 9.6, 7], [9, 10.6, 9]), cube("gold_end", [7, 1.4, 7], [9, 2.4, 9]), cube("wire", [7.6, 10.4, 7.6], [8.4, 16, 8.4]), cube("ash", [7.35, 14.6, 7.35], [8.65, Y, 8.65]), cube("hot", [7, Y - 1.2, 7], [9, Y + 1, 9]), cube("hot2", [7.3, Y + .8, 7.3], [8.7, Y + 1.8, 8.7]),
        cube("red_bow1", [4.8, 10, 7.2], [7.4, 12, 8.8], 22.5, [7.4, 10.8, 8]), cube("red_bow2", [8.6, 10, 7.25], [11.2, 12, 8.75], -22.5, [8.6, 10.8, 8]), cube("red_knot", [7.1, 10.3, 6.8], [8.9, 11.9, 9.2]), cube("red_t1", [6, 7.4, 6.9], [7.1, 10.6, 7.6], -22.5, [7.2, 10.4, 7.2]), cube("red_t2", [8.9, 7.4, 6.9], [10, 10.6, 7.6], 22.5, [8.8, 10.4, 7.2]),
        cube("anim_s", [0, Y - 8, 7.97], [16, Y + 8, 8.03]), cube("anim_w", [7.97, Y - 8, 0], [8.03, Y + 8, 16]), cube("anim_ds", [0, Y - 8, 7.97], [16, Y + 8, 8.03], 45, [8, Y, 8], "y"), cube("anim_dw", [7.97, Y - 8, 0], [8.03, Y + 8, 16], 45, [8, Y, 8], "y"),
    ], [
        ("grip", [*CANE[:5], "3", *CANE[6:]]), ("gold_*", GOLD), ("wire", IRON), ("ash", auto("#8d8f98", "--contrast", "0.4")), ("hot*", pal("#fffbe0,#ffe890,#ffc24a")), ("red_*", RED), ("anim_*", SHINE),
    ], {"slot": "hand", "hold": "cup", "glow": {"anim_*": 15, "hot*": 15}, "anim": (crackle, 16, 2)}


def santa_sleigh_balloon():
    return [
        cube("red_floor", [3, 4.6, 0], [13, 6.4, 14.4]), cube("red_front", [3.2, 6, -1.6], [12.8, 9.4, .8]), cube("red_front2", [3.2, 9, -2.8], [12.8, 11.4, -.8]), cube("gold_front", [3, 11.2, -3.2], [13, 12.2, -.6]), cube("red_back", [3.2, 6, 12.6], [12.8, 15, 14.8]), cube("gold_back", [2.8, 14.6, 12.2], [13.2, 15.8, 15.2]), cube("wood_seat", [3.4, 7, 9.4], [12.6, 8.6, 12.8]), cube("seat", [3.6, 8.4, 9.6], [12.4, 9.4, 12.7]), cube("seat_b", [3.6, 9.2, 11.8], [12.4, 14, 12.9]),
        *both(cube("red_side_l", [2.2, 5.2, -.6], [3.6, 9.2, 14]), cube("red_side_lb", [2.25, 9, 8.4], [3.55, 12.6, 14.2]), cube("red_side_lm", [2.3, 9, 5.4], [3.5, 10.4, 8.6]), cube("gold_rim_l1", [1.9, 12.3, 8.2], [3.8, 13.2, 14.6]), cube("gold_rim_l2", [1.9, 10.2, 5.2], [3.75, 11, 8.6]), cube("gold_rim_l3", [1.9, 9, -1.2], [3.8, 9.8, 5.6]), cube("gold_sw_l1", [1.9, 6.4, 2.4], [2.6, 7, 6]), cube("gold_sw_l2", [1.85, 6.8, 5.4], [2.6, 8.4, 6.05]), cube("gold_sw_l3", [1.9, 7, 9.6], [2.6, 7.6, 12.8]), cube("gold_sw_l4", [1.85, 7.4, 9.4], [2.6, 10.4, 10]),
              cube("gold_run_l", [1.6, .8, -1.6], [2.8, 2, 15.6]), cube("gold_run_l2", [1.62, 1.2, -4.4], [2.78, 2.4, -1], 22.5, [2.2, 1.4, -1.4], "x"), cube("gold_run_l3", [1.6, 2.4, -5.4], [2.8, 6, -4.2]), cube("gold_run_l4", [1.62, 5.4, -4.8], [2.78, 6.65, -2.8]), cube("iron_leg_l1", [1.9, 1.8, 1.6], [2.75, 5.4, 2.8]), cube("iron_leg_l2", [1.9, 1.8, 10.8], [2.75, 5.4, 12])),
        # the sack and what is in it
        cube("sack1", [4, 6.2, 1.6], [12, 12.4, 8.8]), cube("sack2", [4.8, 12, 2.4], [11.2, 14, 8]), cube("gold_rope", [4.6, 12.5, 2.2], [11.4, 13.2, 8.2]), cube("sack3", [4.2, 13.8, 1.8], [11.8, 15.2, 8.6]),
        cube("green_gift", [4.6, 14.6, 4.4], [8, 18, 7.8], 22.5, [6.3, 15, 6], "y"), cube("gold_g1", [6, 14.5, 4.3], [6.7, 18.1, 7.9], 22.5, [6.3, 15, 6], "y"), cube("blue_gift", [8.4, 14.6, 3], [11.2, 17.2, 5.8], -22.5, [9.8, 15, 4.4], "y"), cube("white_g2", [9.5, 14.5, 2.9], [10.1, 17.3, 5.9], -22.5, [9.8, 15, 4.4], "y"), cube("cane1", [9, 14.6, 6.4], [9.9, 20, 7.3], -22.5, [9.4, 15, 7]), cube("cane2", [9.05, 19.4, 6.45], [12, 20.3, 7.25], -22.5, [9.4, 15, 7]),
        cube("bear", [5.6, 14.6, 2], [8, 17, 4.2]), cube("bear_e1", [5.2, 16.5, 2.6], [6.2, 17.7, 3.6]), cube("bear_e2", [7.4, 16.5, 2.6], [8.4, 17.7, 3.6]), cube("dark_1", [6, 15.8, 1.8], [6.4, 16.3, 2.4]), cube("dark_2", [7.2, 15.8, 1.8], [7.6, 16.3, 2.4]), cube("dark_3", [6.6, 15.2, 1.7], [7, 15.6, 2.4]),
        cube("iron_hook", [7.6, 11.8, -5], [8.4, 12.6, -1]), cube("lit_lamp", [7, 9, -5.4], [9, 11.4, -3.6]), cube("gold_lamp", [6.8, 11.25, -5.6], [9.2, 12, -3.4]), cube("gold_lamp2", [6.8, 8.4, -5.6], [9.2, 9.1, -3.4]),
        cube("snow1", [3.4, 15.6, 12.4], [9, 16.6, 15]), cube("snow2", [2.4, 9.6, .4], [3.7, 10.4, 4.2]), cube("snow3", [12.4, 13, 9.6], [14, 13.9, 13.6]), cube("drop1", [4.2, 2.4, 13.2], [5.2, 4.8, 14.2]), cube("drop2", [10.4, 1.6, .6], [11.4, 4.8, 1.6]), cube("drop3", [7.4, 3, 6], [8.4, 4.8, 7]),
    ], [
        ("red_*", auto("#b8323a", "--contrast", "0.3", "--ao", "0.35", "--highlight", "0.45")), ("gold_*", GOLD), ("wood_seat", auto("#7c4a2c")), ("seat*", auto("#e9dcc0", *CLOTH)), ("iron_*", IRON), ("sack*", auto("#4a7a52", "--contrast", "0.35", "--ao", "0.4")), ("green_gift", GREEN), ("blue_gift", BLUE), ("white_g2", FUR), ("cane*", CANE),
        ("bear*", auto("#a87246", "--contrast", "0.35")), ("dark_*", DARK), ("lit_lamp", LAMP), ("snow*", FUR), ("drop*", ICE),
    ], {"slot": "balloon", "scale": 2, "lift": -12, "glow": {"lit_lamp": 15}}


def snow_ghost_balloon():
    return [
        cube("veil_a", [3, 3.6, 3], [13, 14, 13]), cube("veil_x", [2, 4.4, 4.2], [14, 12.6, 11.8]), cube("veil_z", [4.2, 4.3, 2], [11.8, 12.5, 14]), cube("veil_top", [4.2, 13.6, 4.2], [11.8, 15.6, 11.8]),
        *(cube(f"veil_h{i}", [x - 1.4, 3.8 - h, z - 1.4], [x + 1.4, 4.6, z + 1.4]) for i, (x, z, h) in enumerate(((4.45, 4.45, 2.6), (8, 3.6, 1.6), (11.55, 4.45, 3), (12.4, 8, 1.8), (11.55, 11.55, 2.6), (8, 12.4, 2), (4.45, 11.55, 3.2), (3.6, 8, 1.6)))),
        cube("veil_tail1", [6, .6, 6.4], [10, 3.8, 10.4]), cube("veil_tail2", [6.8, -1.6, 8], [9.6, 1, 11]), cube("veil_tail3", [7.2, -2.8, 10], [9, -.8, 13]),
        *both(cube("eye_l", [4.7, 8, 1.6], [6.5, 11, 2.6]), cube("shine_l", [4.8, 9.8, 1.45], [5.5, 10.7, 2.2]), cube("shine2_l", [5.8, 8.4, 1.45], [6.2, 8.9, 2.2]), cube("blush_l", [4.25, 6.6, 1.75], [5.8, 7.6, 2.6]), cube("veil_arm_l", [-.6, 6.2, 2.6], [2.8, 8.6, 5.4], 22.5, [2.4, 7.4, 4])),
        cube("mouth", [7.2, 6.8, 1.7], [8.8, 8.4, 2.6]), cube("tongue", [7.5, 6.9, 1.6], [8.5, 7.5, 2.4]),
        # santa hat, and a lantern in its hand
        cube("white_brim", [3.6, 15, 3.6], [12.4, 17, 12.4]), cube("red_cap1", [4.4, 16.8, 4.4], [11.6, 19.4, 11.6]), cube("red_cap2", [5.6, 18.6, 5.4], [11, 21.8, 10.6], -22.5, [8, 19, 8]), cube("red_cap3", [9.4, 19.4, 6.2], [14.4, 22, 9.8], -45, [10, 20.6, 8]), cube("white_pom", [12.8, 14.8, 6.4], [16, 18, 9.6]),
        cube("iron_h", [-.6, 4.6, 1.6], [0, 7.2, 2.2]), cube("iron_top", [-1.8, 4, .4], [1.2, 4.8, 3.4]), cube("lit_lamp", [-1.4, 1.6, .8], [.8, 4.2, 3]), cube("iron_low", [-1.8, 1, .4], [1.2, 1.8, 3.4]),
        cube("leaf1", [8.2, 15.2, 2.8], [11, 16.7, 3.8], 22.5, [8.4, 16, 3.4]), cube("leaf2", [5.6, 15.2, 2.85], [8.4, 16.7, 3.85], -22.5, [8.2, 16, 3.4]), cube("berry", [7.6, 15.4, 2.4], [9, 16.8, 3.8]),
        cube("flake1", [10.6, 4.4, 1.75], [11.1, 6.4, 2.6]), cube("flake2", [9.85, 5.15, 1.7], [11.85, 5.65, 2.55]),
    ], [
        ("veil_*", pal("#f6fcff,#e2f1fb,#c6e0f4,#a8cbea", "--contrast", "0.35", "--ao", "0.25", "--highlight", "0.3", "--gradient", "0.25")), ("eye_*", ["--color", "#2c3a5e"]), ("mouth", ["--color", "#3a4268"]), ("tongue", PINK), ("shine*", SHINE), ("blush_*", PINK), ("white_*", FUR), ("red_*", RED), ("iron_*", IRON), ("lit_lamp", LAMP),
        ("leaf*", LEAF), ("berry", BERRY), ("flake*", auto("#7fb4e4")),
    ], {"slot": "balloon", "scale": 2, "lift": -12, "glow": {"veil_*": 2, "lit_lamp": 15}}


ITEMS = [frost_dragon_head, arctic_fox_hat, toy_train_hat, snow_mushroom_hat, snowboard_pack, star_jar_pack, gramophone_pack, sparkler, santa_sleigh_balloon, snow_ghost_balloon]

if __name__ == "__main__":
    for it in ITEMS:
        if len(sys.argv) < 2 or it.__name__ in sys.argv[1:]: build(it)
