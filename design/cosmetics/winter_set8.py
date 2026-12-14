"""Ninth batch of cosmetics. Same rules and coordinates as build.py, which does the work.
Usage: python winter_set8.py [id ...]"""
import math, sys

from build import BERRY, CLOTH, FUR, GOLD, ICE, LEAF, auto, build, cube, pal, straps
from winter_set import LEATHER, RED, WICKER, ball
from winter_set2 import DARK, PINK, SHINE, WHITE_FUR, both
from winter_set4 import BLUE, GREEN, LAMP
from winter_set5 import OAK, ring
from winter_set6 import CREAM

CLOWN = """...kk......
..oowoo...k
.oowwoowook
okowwoowooo
ooowwoowook
.kowoowook.
...kk.....""".split("\n")
TANG = """...yy....
..bbbb..y
.bbbkkbyy
bkbkbbkyy
.bbbkkbyy
..bbbb..y""".split("\n")
SCALE = {"o": (255, 138, 44), "w": (255, 252, 244), "k": (28, 34, 60), "b": (72, 150, 250), "y": (255, 222, 84)}


def swim(px, rects, i, n):
    """Two fish circle the tank in opposite directions while weeds sway and bubbles rise."""
    for name, faces in rects.items():
        for f, (x0, y0, x1, y1) in faces.items():
            w, h = x1 - x0, y1 - y0
            if name == "anim_water":
                if f in ("up", "down"): px[y0:y1, x0:x1] = (120, 206, 240, 255); continue
                for y in range(h):
                    for x in range(w):
                        c = ((92, 190, 232), (66, 160, 216), (46, 130, 196), (34, 102, 170))[min(3, y * 4 // h)]
                        if (x + y // 2 + round(1.6 * math.sin(2 * math.pi * i / n))) % 9 < 2 and y < h * .7: c = tuple(min(255, v + 26) for v in c)
                        if y >= h - 3: c = ((246, 222, 164), (226, 194, 132))[(x * 7 + y * 3) % 5 == 0]
                        px[y0 + y, x0 + x] = (*c, 255)
                for k, (x, t, c) in enumerate(((2, 7, (64, 176, 96)), (4, 5, (44, 140, 80)), (w - 4, 8, (64, 176, 96)), (w - 6, 4, (226, 92, 120)))):
                    for j in range(t): px[y1 - 3 - j, x0 + max(0, min(w - 1, x + round(j / t * 1.6 * math.sin(2 * math.pi * (i / n + k / 4) + j * .7))))] = (*c, 255)
                for k in range(3): px[y0 + (h - 4 - (i * (h - 3) // n + k * 5) % (h - 3)), x0 + (w // 2 + k * 3 - 2) % w] = (226, 248, 255, 255)
                continue
            px[y0:y1, x0:x1] = 0
            if f != {"n": "north", "s": "south", "w": "west", "e": "east"}[name[-1]]: continue
            assert w == n, "one texture px per frame, so the loop closes"
            for art, top, flip in ((CLOWN, 1, 0), (TANG, 9, 1)):
                dy = round(math.sin(2 * math.pi * (i / n + flip * .4)))
                for v, row in enumerate(art):
                    for u, c in enumerate(row):
                        if c != ".":
                            x = (u - i) % w
                            px[y0 + top + dy + v, x0 + (w - 1 - x if flip else x)] = (*SCALE[c], 255)


def pop(px, rects, i, n):
    """Corn leaps off the heap and falls back; the sign bulbs chase."""
    for name, faces in rects.items():
        for f, (x0, y0, x1, y1) in faces.items():
            w, h = x1 - x0, y1 - y0
            if name.startswith("anim_bulb"):
                px[y0:y1, x0:x1] = (255, 244, 170, 255) if (int(name[9:]) + i // 4) % 3 == 0 else (226, 132, 48, 255)
                continue

            def dot(x, y, c):
                if 0 <= x < w and 0 <= y < h: px[y0 + y, x0 + x] = (*c, 255)
            for y in range(h):
                for x in range(w): dot(x, y, (112, 36, 40) if y < h * .3 else (140, 50, 42) if y < h * .6 else (176, 78, 46))
            if f in ("up", "down"): continue
            for k in range(6):  # flying corn
                t = (i / n + k * .37) % 1
                x, y = (k * 7 + 2) % (w - 3) + round((t - .5) * 4 * (-1) ** k), h - 4 - round((.55 + .4 * (k * 3 % 5) / 4) * (h - 5) * 4 * t * (1 - t))
                for a, b, c in ((0, 0, (255, 253, 240)), (1, 0, (255, 246, 214)), (0, 1, (255, 250, 230)), (1, 1, (250, 214, 112)), (2, 0, (255, 253, 240))): dot(x + a, y + b, c)
            for x in range(w):  # the heap
                top = h - 5 - round(1.5 * math.sin(math.pi * x / w)) - (x * 5 + i // 6) % 2
                for y in range(top, h): dot(x, y, ((255, 252, 236), (255, 240, 196), (246, 208, 108), (255, 252, 236))[(x * 3 + y * 5 + x * y) % 4])


def aquarium_hat():
    ops = [*ring("oak_foot", 9.8, 1, 7.6), cube("gold_base", [1.2, 10.6, 1.2], [14.8, 12, 14.8]), cube("gold_top", [1.2, 20.6, 1.2], [14.8, 21.6, 14.8]), cube("anim_water", [3.4, 11.9, 3.4], [12.6, 20.7, 12.6])]
    for s, a, b in (("n", [2, 12, 1.97], [14, 20.5, 2.03]), ("s", [2, 12, 13.97], [14, 20.5, 14.03]), ("w", [1.97, 12, 2], [2.03, 20.5, 14]), ("e", [13.97, 12, 2], [14.03, 20.5, 14])): ops.append(cube(f"anim_{s}", a, b))
    ops += [cube(f"gold_post{k}", [x, 11.8, z], [x + 1, 20.8, z + 1]) for k, (x, z) in enumerate(((1.4, 1.4), (13.6, 1.4), (1.4, 13.6), (13.6, 13.6)))]
    ops += [cube("sand_a", [2.2, 11.8, 2.2], [13.8, 12.4, 13.8]),
            # shells and coral stand between the water and the glass
            cube("coral1", [3, 12.2, 2.3], [3.8, 15, 3.1]), cube("coral2", [3.7, 13.4, 2.35], [4.8, 14.1, 3.05]), cube("coral3", [4.2, 14, 2.4], [4.8, 15.4, 3]), cube("coral4", [12.8, 12.2, 10], [13.6, 14.6, 10.8]), cube("coral5", [12.85, 13.3, 10.7], [13.55, 14, 12]), cube("pearl_s", [10.6, 12.2, 2.3], [12.4, 13.2, 3.3]), cube("pearl_b", [11.1, 13.1, 2.4], [11.9, 13.7, 3.1]), cube("castle_a", [2.3, 12.2, 8.6], [3.3, 14.6, 11]), cube("castle_b", [2.35, 14.4, 8.6], [3.25, 15.3, 9.3]), cube("castle_c", [2.35, 14.4, 10.3], [3.25, 15.3, 11]),
            # ice has closed over the top, but for one hole
            cube("ice_a", [1.8, 21.4, 1.8], [14.2, 22.4, 14.2]), cube("snow_a", [1.6, 22.2, 7.6], [9.4, 23.2, 14.4]), cube("snow_b", [8.6, 22.2, 9], [14.4, 22.9, 14.2]), cube("snow_c", [1.5, 22.2, 1.6], [4.6, 22.9, 8]), cube("snow_d", [2.4, 23, 9.4], [7, 24, 13.6]),
            cube("water_h", [6, 22.3, 2.6], [11.4, 22.6, 7]),
            # a seal pops up through it
            cube("seal_b", [6.8, 22, 3], [10.8, 25, 6.8]), cube("seal_h", [6.2, 24.4, 2.4], [11.4, 28.4, 7]), cube("seal_hx", [5.7, 25.2, 3.2], [11.9, 27.6, 6.4]), cube("seal_hy", [7, 28.2, 3.2], [10.6, 29, 6.4]), cube("white_m1", [7.1, 24.6, 1.6], [8.8, 26, 3]), cube("white_m2", [8.8, 24.6, 1.65], [10.5, 26, 3]), cube("dark_n", [8.2, 25.7, 1.2], [9.4, 26.6, 2.4]), cube("dark_e1", [6.7, 26, 2.1], [7.9, 27.4, 3]), cube("dark_e2", [9.7, 26, 2.1], [10.9, 27.4, 3]), cube("shine_1", [6.8, 26.8, 1.9], [7.3, 27.3, 2.8]), cube("shine_2", [9.8, 26.8, 1.9], [10.3, 27.3, 2.8]), cube("pink_1", [6.1, 25, 2.2], [7, 25.7, 3]), cube("pink_2", [10.6, 25, 2.2], [11.5, 25.7, 3]),
            cube("seal_f1", [4.9, 22.4, 2.4], [7, 23.4, 4.8]), cube("seal_f2", [10.6, 22.4, 2.4], [12.7, 23.4, 4.8]), cube("red_scarf", [6.5, 23.6, 2.7], [11.1, 24.8, 7.1]), cube("gold_lamp1", [12.6, 22.2, 10.6], [13.8, 23.4, 11.8]), cube("lit_lamp", [12.7, 23.2, 10.7], [13.7, 24.8, 11.7]), cube("gold_lamp2", [12.5, 24.6, 10.5], [13.9, 25.4, 11.9]),
            *(cube(f"ice_d{k}", [x, 20.8 - h, z], [x + .7, 21, z + .7]) for k, (x, z, h) in enumerate(((.8, 4, 2), (14.6, 6, 2.6), (6, 14.6, 1.8), (10, 14.6, 2.6), (.8, 11, 1.4))))]
    return ops, [
        ("oak_*", OAK), ("gold_*", GOLD), ("anim_*", ["--color", "#3f90cc"]), ("sand_a", pal("#f6dea4,#e2c284")), ("coral*", auto("#ec6a86", "--highlight", "0.5")), ("pearl_*", pal("#fde6ee,#f2c4d4,#dfa2ba")), ("castle_*", auto("#b7a9d6", "--contrast", "0.3")), ("ice_*", ICE), ("snow_*", FUR), ("water_h", pal("#3f7fb8,#2d639c")),
        ("seal_*", pal("#dbe4ee,#bccadb,#98a9c0", "--contrast", "0.4", "--ao", "0.3", "--pattern", "spots", "--pattern-scale", "5", "--pattern-color", "#8c9db6")), ("white_*", FUR), ("dark_*", DARK), ("shine_*", SHINE), ("pink_*", PINK), ("red_scarf", RED), ("lit_*", LAMP),
    ], {"glow": {"anim_water": 6, "anim_?": 6, "lit_*": 14}, "anim": (swim, 24, 3)}


def chimney_santa_hat():
    """Santa went in head first and is stuck."""
    L = (22.5, [5.6, 20, 8])
    return [
        cube("brick_a", [2.6, 9.6, 2.6], [13.4, 16.6, 13.4]), cube("brick_cap", [1.8, 16, 1.8], [14.2, 17.8, 14.2]), cube("brick_foot", [2, 9.2, 2], [14, 10.8, 14]), *(cube(f"stone_{k}", [x, y, z], [x + 2.4, y + 1.4, z + .8]) for k, (x, y, z) in enumerate(((3.2, 12.4, 2.2), (10.2, 13.8, 2.2), (3.6, 14.6, 13), (9.6, 12.2, 13)))),
        cube("snow_a", [1.5, 17.4, 1.5], [14.5, 18.7, 5]), cube("snow_b", [1.4, 17.4, 11], [14.4, 18.8, 14.5]), cube("snow_c", [1.45, 17.4, 4.4], [4.6, 18.5, 11.6]), cube("snow_d", [11.4, 17.4, 4.4], [14.45, 18.6, 11.6]), cube("snow_e", [2, 16.6, 1.2], [5.4, 18, 2.4]), cube("snow_f", [10.6, 15.6, 1.2], [12.8, 18, 2.3]), cube("snow_g", [13.8, 16, 6], [14.9, 18, 10]), cube("snow_h", [1.1, 9, 1.2], [6, 10.2, 4]), cube("snow_i", [10, 9, 11], [14.9, 10.3, 14.8]),
        # what is left of Santa
        cube("coat_b", [4.2, 17, 4.6], [11.8, 21, 11.6]), cube("coat_bx", [3.6, 17.2, 5.4], [12.4, 20, 10.8]), cube("white_hem", [3.4, 17.6, 4.2], [12.6, 19, 11.9]), cube("coat_bum", [4.8, 20.4, 5], [11.2, 22, 11.2]), cube("belt", [4, 19, 4.4], [12, 20.1, 11.8]), cube("gold_bk", [7, 18.8, 4], [9, 20.3, 5]),
        # the legs wave apart
        *both(cube("coat_leg_l", [4, 20.4, 6], [7.4, 25, 9.8], *L), cube("white_cuff_l", [3.6, 24.2, 5.6], [7.8, 26, 10.2], *L), cube("boot_l", [4, 25.6, 6], [7.4, 28.4, 9.8], *L), cube("boot_toe_l", [3.8, 28, 2.8], [7.6, 30.4, 10], *L), cube("sole_l", [3.7, 30, 2.6], [7.7, 30.9, 10.1], *L), cube("gold_b_l", [4.9, 26.2, 5.4], [6.5, 27.6, 6.4], *L)),
        # his sack and a lost hat, a wreath on the bricks
        cube("sack", [10.8, 18.2, 9.6], [15.2, 22.4, 14.2]), cube("sack_x", [10.4, 18.4, 10.4], [15.6, 21.4, 13.4]), cube("sack_n", [12, 22, 10.8], [14.2, 23.2, 13]), cube("sack_t", [11.4, 23, 10.4], [14.8, 24.2, 13.4]), cube("gold_rope", [11.8, 22.1, 10.6], [14.4, 22.8, 13.2]),
        cube("red_hat1", [1.4, 18.2, 9.8], [5, 20.4, 13.4]), cube("red_hat2", [1.8, 20.2, 10.2], [4.4, 21.8, 12.8]), cube("red_hat3", [.6, 21.2, 10.8], [3, 22.6, 12.2]), cube("white_hh", [1.1, 18, 9.5], [5.3, 19.2, 13.7]), cube("white_hp", [-.6, 20.8, 10.6], [1, 22.4, 12.4]),
        *(cube(f"leaf_w{j}", [8 + 2.2 * math.cos(j * math.pi / 4) - .8, 13.4 + 2.2 * math.sin(j * math.pi / 4) - .8, 1.5 - (j % 2) * .1], [8 + 2.2 * math.cos(j * math.pi / 4) + .8, 13.4 + 2.2 * math.sin(j * math.pi / 4) + .8, 2.6]) for j in range(8)), cube("red_bow1", [6.2, 10.4, 1.1], [7.8, 11.8, 2.2]), cube("red_bow2", [8.2, 10.4, 1.1], [9.8, 11.8, 2.2]), cube("gold_kn", [7.5, 10.6, .9], [8.5, 11.6, 2.2]), cube("berry1", [5.8, 14.6, 1.1], [6.8, 15.6, 2]), cube("berry2", [9.4, 14.2, 1.1], [10.4, 15.2, 2]),
        *(cube(f"ice_d{k}", [x, 16.2 - h, z], [x + .8, 16.6, z + .8]) for k, (x, z, h) in enumerate(((1.2, 6, 2.6), (1.2, 9.4, 1.6), (14, 4, 2), (14, 11, 2.8), (4.6, 14, 2.2), (8.8, 14, 1.4)))),
    ], [
        ("brick_*", auto("#9c4334", "--contrast", "0.4", "--ao", "0.3", "--highlight", "0.3", "--pattern", "bricks", "--pattern-scale", "3", "--pattern-color", "#6e2c24")), ("stone_*", auto("#c46a52")), ("snow_*", FUR), ("coat_*", RED), ("white_*", FUR), ("belt", DARK), ("gold_*", GOLD), ("boot_*", auto("#3a3f4e", "--contrast", "0.3", "--highlight", "0.5")), ("sole*", auto("#6b4a35")), ("sack*", WICKER), ("red_*", RED), ("leaf_*", LEAF), ("berry*", BERRY), ("ice_*", ICE),
    ], {}


def snow_leopard_hat():
    spot = []
    for k, (x, z) in enumerate(((4.6, 7.6), (7.2, 9), (9.8, 7.4), (5.4, 11), (9.4, 11.2))): spot += [cube(f"spot_a{k}", [x, 17.3, z], [x + 1.6, 17.75, z + 1.6]), cube(f"grey_i{k}", [x + .5, 17.4, z + .5], [x + 1.1, 17.85, z + 1.1])]
    side = [cube(f"spot_s{k}_l", [2.3, y, z], [2.9, y + 1.5, z + 1.6]) for k, (y, z) in enumerate(((14, 6.4), (12, 8), (14.2, 9.4), (12.4, 11)))]
    E = (22.5, [4.4, 19.4, 2.5])
    return [
        cube("fur_body", [3.4, 11, 4.6], [12.6, 16.4, 13.2]), cube("fur_body_x", [2.6, 11.1, 5.6], [13.4, 15.8, 12.2]), cube("fur_back", [4.2, 16, 5.4], [11.8, 17.4, 12.6]), *spot,
        cube("fur_head", [3.6, 13.4, -.8], [12.4, 20.2, 6]), cube("fur_head_x", [2.8, 14.4, .2], [13.2, 19, 5.2]), cube("fur_head_y", [4.8, 19.8, .2], [11.2, 21, 5]), cube("white_mz1", [5.6, 13.4, -2.4], [8, 15.8, -.4]), cube("white_mz2", [8, 13.4, -2.35], [10.4, 15.8, -.4]), cube("white_ch", [5.8, 12.7, -1.4], [10.2, 14, .2]), cube("nose", [7, 15.2, -2.9], [9, 16.4, -1.4]), cube("spot_mouth", [7.8, 13.8, -2.6], [8.2, 15.4, -2]), cube("white_bridge", [7.2, 16.2, -1.3], [8.8, 18.2, 0]),
        *(cube(f"spot_h{k}", [x, y, z], [x + w, y + h, z + d]) for k, (x, y, z, w, h, d) in enumerate(((7.5, 19, -1, 1, 1.4, 1.2), (5.8, 19.2, -1, .9, 1.2, 1.2), (9.3, 19.2, -1, .9, 1.2, 1.2), (5.8, 20.8, 1.2, 1.2, .5, 1.4), (9, 20.8, 1.2, 1.2, .5, 1.4), (7.4, 20.8, 3, 1.2, .5, 1.4)))),
        *both(*side, cube("eye_l", [4.5, 16, -1.2], [6.7, 18.4, 0]), cube("dark_p_l", [5.2, 16.1, -1.4], [6.3, 18.2, -.2]), cube("shine_l", [5.1, 17.4, -1.55], [5.7, 18.05, -.8]), cube("spot_lid_l", [4.2, 18.2, -1.3], [6.8, 18.8, 0]), cube("pink_l", [3.9, 14.6, -1.05], [5.2, 15.5, 0]), cube("spot_c_l", [2.6, 15, 1.4], [3.3, 16, 3.6]), cube("spot_c2_l", [2.6, 17, 1], [3.3, 17.9, 2.8]),
              cube("fur_ear_l", [2.8, 18.8, 2], [5.8, 21.8, 3.8], *E), cube("pink_ear_l", [3.5, 19.2, 1.6], [5, 21, 2.4], *E), cube("spot_ear_l", [2.75, 21.4, 2.2], [5.4, 22.2, 3.85], *E), cube("hair_l", [.6, 14.4, -1.6], [4.6, 14.65, -1.35]),
              cube("fur_arm_l", [2.8, 9.4, 1], [5.8, 13.6, 4.6]), cube("white_paw_l", [2.6, 8.4, .4], [6, 10.2, 4.2]), cube("dark_t1_l", [3.5, 8.5, .2], [3.8, 9.4, .8]), cube("dark_t2_l", [4.7, 8.5, .2], [5, 9.4, .8]), cube("spot_arm_l", [2.6, 11.4, 1.6], [3.2, 12.6, 3.2]), cube("fur_leg_l", [1.5, 9.4, 9.4], [4.2, 13.4, 13.2]), cube("white_lp_l", [1.4, 8.6, 8], [4.3, 10.2, 11])),
        # a very long tail hugs the side
        cube("tail_0", [8.6, 11.2, 12.8], [12.4, 15, 16.2]), cube("spot_t1", [11.8, 11, 12.6], [13.4, 15.2, 16.4]), cube("tail_2", [13, 11.1, 11], [17, 15.1, 16]), cube("spot_t3", [12.9, 10.9, 9.6], [17.1, 15.2, 11.2]), cube("tail_4", [13.1, 11, 6.4], [17, 15, 9.8]), cube("spot_t5", [13, 10.9, 5], [17.1, 15.1, 6.6]), cube("tail_6", [13.2, 11.2, 2.4], [16.9, 15.2, 5.2]), cube("spot_t7", [13.4, 13.4, .8], [16.7, 17, 3.6]), cube("tail_8", [13.6, 16.4, .9], [16.5, 18.4, 3.4]), cube("spot_t9", [13.8, 18, 1], [16.3, 19.4, 3.2]),
        cube("blue_scarf", [3.2, 12.4, 3.4], [12.8, 14, 7]), cube("gold_bell", [7.1, 10.6, -.6], [8.9, 12.5, 3.6]),
        cube("snow_1", [5, 20.7, 2.6], [7.2, 21.8, 5.2]), cube("snow_2", [8.6, 17.2, 8.4], [12, 18.3, 12.4]),
    ], [
        ("fur_*", pal("#f4f3f0,#e2e2e4,#cccfd6,#adb3bf", "--contrast", "0.45", "--ao", "0.3", "--highlight", "0.2", "--pattern", "grain", "--pattern-scale", "2", "--pattern-color", "#d3d5db")), ("tail_*", pal("#f0efec,#dcdde0,#c2c6cf", "--contrast", "0.4", "--ao", "0.3")), ("white_*", FUR), ("spot_*", auto("#4d5361", "--contrast", "0.35")), ("grey_*", auto("#a3a8b4")), ("nose", auto("#d98a94")), ("eye_*", pal("#9af0e0,#62d0d0,#3faebe")), ("dark_*", ["--color", "#1d2330"]), ("shine_*", SHINE), ("hair_*", SHINE), ("pink_*", PINK), ("blue_*", BLUE), ("gold_*", GOLD), ("snow_*", FUR),
    ], {}


def popcorn_pack():
    ops = [cube("red_cart", [2.6, -6.4, 5.7], [13.4, 0, 12.6]), *(cube(f"cream_v{k}", [3 + k * 2.2, -6.2, 5.8], [4.1 + k * 2.2, -.2, 12.75]) for k in range(5)), cube("gold_shelf", [2, -.6, 5.6], [14, .6, 13.4]), cube("gold_base", [2.2, -7, 5.6], [13.8, -6, 13]),
           cube("anim_glass", [3, .5, 5.9], [13, 9.5, 12.5]), cube("gold_rim", [2.2, 9.2, 5.6], [13.8, 10.2, 13.2]), *(cube(f"gold_p{k}", [x, .4, z], [x + .9, 9.4, z + .9]) for k, (x, z) in enumerate(((2.5, 5.7), (12.6, 5.7), (2.5, 12.1), (12.6, 12.1)))),
           # the striped roof and its sign
           *(cube(f"{'red' if k % 2 else 'cream'}_r{k}", [1.8 + k * 1.378, 10, 5.65 - k % 2 * .02], [3.18 + k * 1.378, 11.8, 14.4 + k % 2 * .05]) for k in range(9)), *(cube(f"{'red' if k % 2 else 'cream'}_f{k}", [1.8 + k * 1.378, 8.8 + k % 2 * .4, 13.5], [3.18 + k * 1.378, 10.4, 14.5]) for k in range(9)), cube("red_r2", [3, 11.6, 6], [13, 13, 12.6]), cube("cream_r3", [4.6, 12.8, 7], [11.4, 14, 11.8]),
           cube("red_sign", [3.4, 12, 12.6], [12.6, 15.4, 13.6]), cube("cream_sign", [4.4, 12.8, 13.2], [11.6, 14.6, 13.9]), *(cube(f"gold_s{k}", [x, 13.2, 13.6], [x + .9, 14.2, 14.15]) for k, x in enumerate((5.1, 6.7, 8.4, 10)))]
    bulbs = [(3.4 + k * 1.533, 15.4) for k in range(7)] + [(3.4, 13.7), (12.6, 13.7), (3.4, 12.2), (12.6, 12.2)]
    ops += [cube(f"anim_bulb{k}", [x - .45, y - .45, 13.3], [x + .45, y + .45, 14.2]) for k, (x, y) in enumerate(bulbs)]
    for s, x in (("l", 1.2), ("r", 13.6)):  # wheels
        ops += [cube(f"gold_w1{s}", [x, -9.4, 7.8], [x + 1.2, -2.6, 10.6]), cube(f"gold_w2{s}", [x + .02, -7.4, 5.8], [x + 1.18, -4.6, 12.6]), cube(f"gold_w3{s}", [x + .05, -8.4, 6.8], [x + 1.15, -3.6, 11.6]), cube(f"red_wh{s}", [x - .2, -7, 8.2], [x + 1.4, -5, 10.2])]
    return ops + [
        # a tub runs over on the shelf
        *(cube(f"{'red' if k % 2 else 'cream'}_t{k}", [8.6 + k * .9, .5, 13], [9.5 + k * .9, 4, 16 - k % 2 * .05]) for k in range(5)), *ball("corn_a", (10.8, 4.6, 14.4), 2.2, 1.7, 1.2), *ball("corn_b", (9.6, 5.4, 14.8), 1.2, .9, .6), *ball("corn_c", (12, 5.6, 14.2), 1.2, .9, .6), *ball("corn_d", (6.4, 1.2, 14), .9, .7, .45), *ball("corn_e", (4.6, 1.1, 13.8), .9, .7, .45),
        cube("gold_shelf2", [3, -.5, 13], [13.6, .5, 16.2]), cube("butter1", [10.2, 6.1, 13.8], [11.4, 6.7, 15]), cube("red_heart1", [5.8, -3.7, 12.7], [7.6, -2.2, 13.2]), cube("red_heart2", [8.4, -3.7, 12.7], [10.2, -2.2, 13.2]), cube("red_heart3", [6.3, -4.4, 12.65], [9.7, -2.9, 13.25]), cube("red_heart4", [7.2, -5.2, 12.68], [8.8, -4.2, 13.22]), cube("gold_pl", [4.6, -5.6, 12.6], [11.4, -1.8, 13]),
        cube("snow_a", [4, 13.8, 6.6], [9.4, 15, 10.6]), cube("snow_b", [1.6, 11.6, 5.8], [5, 12.8, 10]), cube("snow_c", [10.4, 11.7, 8], [14.4, 12.7, 13.4]), *(cube(f"ice_d{k}", [x, 9 - h, 13.8], [x + .7, 9.4, 14.5]) for k, (x, h) in enumerate(((2, 2.6), (4.8, 1.4), (13.2, 2)))), *straps(),
    ], [
        ("red_*", auto("#c2343c", "--contrast", "0.25", "--highlight", "0.45", "--ao", "0.25")), ("cream_*", CREAM), ("gold_*", GOLD), ("anim_*", ["--color", "#ffc86a"]), ("corn_*", pal("#fffdf2,#fff2cc,#f7dd98", "--contrast", "0.45", "--highlight", "0.3")), ("butter1", auto("#ffd75a")), ("snow_*", FUR), ("ice_*", ICE), ("strap_*", LEATHER),
    ], {"slot": "back", "glow": {"anim_glass": 9, "anim_bulb*": 14}, "anim": (pop, 24, 2)}


def stained_glass_wings():
    """Cathedral windows for feathers: every pane sits in lead."""
    tone = {"ruby": "#e23a48", "amber": "#ffb52e", "jade": "#2fb872", "blue": "#3a86ee", "violet": "#9a5cf0", "rose": "#ff7eb0"}
    T = [*tone]
    side = []
    for i, (x, top, bot) in enumerate(((4.2, 6.4, -1), (1.6, 9.6, -4.4), (-1, 12.6, -6.6), (-3.6, 14.8, -5.4), (-6.2, 16, -1.6), (-8.8, 16.2, 4))):
        o, z, n = [x + 1.2, top, 9], 8.4 + i % 2 * .4, max(2, round((top - bot) / 4.2))
        cut = [bot + (top - bot) * j / n for j in range(n + 1)]
        side += [cube(f"{T[(i + j * 2) % 6]}_{i}{j}_l", [x, cut[j], z], [x + 2.6, cut[j + 1], z + .8], -22.5, o) for j in range(n)]
        side += [cube(f"{T[(i + 4) % 6]}_t{i}_l", [x + .6, bot - 1.6, z + .05], [x + 2, bot, z + .75], -22.5, o), cube(f"gold_tip{i}_l", [x + .9, bot - 2.4, z + .1], [x + 1.7, bot - 1.5, z + .7], -22.5, o)]
    side += [cube(f"lead_a{i}_l", [x, y, 8], [x + 3.6, y + 1.8, 10], -45 if i < 3 else -22.5, [x + 1.8, y + .9, 9]) for i, (x, y) in enumerate(((3.6, 5.6), (1, 8.8), (-1.6, 11.6), (-4.2, 13.8), (-6.8, 15), (-9.2, 15.4)))]
    side += [cube("gold_f1_l", [-10.4, 15.6, 8.2], [-8.6, 17.4, 9.8], 45, [-9.5, 16.5, 9]), cube("gold_joint_l", [4.4, 3.6, 7.4], [6.6, 6.4, 10])]
    petal = [cube(f"{T[k % 6]}_p{k}", [8 + 2.9 * math.cos(k * math.pi / 4) - .95, 3 + 2.9 * math.sin(k * math.pi / 4) - .95, 9.4], [8 + 2.9 * math.cos(k * math.pi / 4) + .95, 3 + 2.9 * math.sin(k * math.pi / 4) + .95, 10.5]) for k in range(8)]
    return [
        *both(*side), *petal,
        # the rose window in the middle
        cube("lead_r1", [4.6, .6, 8.2], [11.4, 5.4, 10]), cube("lead_r2", [5.6, -.4, 8.22], [10.4, 6.4, 9.98]), cube("lead_r3", [3.6, 1.6, 8.24], [12.4, 4.4, 9.96]), cube("lead_r4", [6.6, -1.4, 8.26], [9.4, 7.4, 9.94]), cube("gold_hub", [6.7, 1.7, 9.6], [9.3, 4.3, 11]), cube("gem_hub", [7.1, 2.1, 10.2], [8.9, 3.9, 11.6], 45, [8, 3, 10.8]),
        cube("lead_arch", [6.8, 7.2, 8.4], [9.2, 9.4, 9.9]), cube("gold_star1", [6.8, 9.6, 8.8], [9.2, 12, 9.6]), cube("gold_star2", [6.8, 9.6, 8.85], [9.2, 12, 9.55], 45, [8, 10.8, 9.2]), cube("leather", [5.2, -2.4, 5.5], [10.8, 7.2, 8.4]), cube("snow_1", [4.4, 6.2, 8], [7, 7.2, 10.2]), cube("snow_2", [8.8, 6.6, 8.1], [11.2, 7.5, 10.1]), cube("blue_drop", [7.2, -4.6, 8.8], [8.8, -1.4, 9.6]), cube("gold_drop", [7.6, -5.8, 8.9], [8.4, -4.4, 9.5]), *straps(),
    ], [
        *((f"{t}_*", ["--color", c, *pal("auto", "--contrast", "0.5", "--highlight", "0.4", "--border", "1", "--border-color", "#262a38")]) for t, c in tone.items()),
        ("lead_*", auto("#3b4152", "--contrast", "0.3", "--highlight", "0.5")), ("gold_*", GOLD), ("gem_hub", pal("#ffffff,#fff0b0,#ffd868")), ("leather", LEATHER), ("snow_*", FUR), ("strap_*", LEATHER),
    ], {"slot": "back", "glow": {f"{t}_*": 5 for t in tone} | {"gem_hub": 12}}


def tanghulu():
    """Sugar-glazed fruit on a stick."""
    ops = [cube("stick", [7.6, -2, 7.6], [8.4, 27.4, 8.4]), cube("cream_paper", [6.6, 1, 6.6], [9.4, 6, 9.4]), cube("red_band", [6.5, 2.6, 6.5], [9.5, 4, 9.5])]
    # every fruit is a stack of slabs (height, radius), pointed end down
    shape = {"straw": ((.9, 1.5), (1.1, 2.35), (1.3, 3), (1.1, 2.7)), "orange": ((.8, 2.4), (1.6, 3.4), (.8, 2.5)), "grape": ((.7, 1.6), (2, 2.4), (.7, 1.6))}
    y = 6.6
    for k, n in enumerate(("straw", "orange", "grape", "grape", "straw")):
        y0 = y
        for j, (h, r) in enumerate(shape[n]): ops += ring(f"{'plum' if k == 3 else n}{k}{j}", y, h + .08, r); y += h
        m = y0 + (y - y0) * .62; r = max(s[1] for s in shape[n])
        for s, d in (("n", -1), ("s", 1)):  # glints on both sides
            z = sorted((8 + d * (r - .2), 8 + d * (r + .16)))
            ops += [cube(f"shine_a{k}{s}", [8 + d * .35 * r - .4, m - .3, z[0]], [8 + d * .35 * r + .4, m + .6, z[1]]), cube(f"sugar_d{k}{s}", [8 - d * .3 * r - .3, y0 - .9, 8 + d * 1.2 - .35], [8 - d * .3 * r + .3, y0 + .7, 8 + d * 1.2 + .35])]
            if n == "straw": ops += [cube(f"seed{k}{s}{q}", [8 + a - .2, m + b, z[0]], [8 + a + .2, m + b + .45, z[1] - .04 * d]) for q, (a, b) in enumerate(((-1, .3), (-.3, -.6), (.9, -.5)))]
        if n in ("straw", "orange"): ops += [cube(f"leaf{k}a", [6.3, y - .05, 7.3], [9.7, y + .5, 8.7]), cube(f"leaf{k}b", [7.3, y - .02, 6.3], [8.7, y + .45, 9.7])]
        y += .55
    return ops + [cube("green_b1", [4.8, 4.2, 7.2], [7, 6, 8.8], 22.5, [7, 5, 8]), cube("green_b2", [9, 4.2, 7.25], [11.2, 6, 8.75], -22.5, [9, 5, 8]), cube("gold_kn", [7.2, 4.2, 6.2], [8.8, 5.8, 9.8])], [
        ("stick", auto("#d9b27c")), ("cream_*", CREAM), ("red_*", auto("#c8353d", "--highlight", "0.4")), ("straw*", pal("#ff6b6b,#ec3a48,#c8243a,#9c1830", "--contrast", "0.35", "--highlight", "0.6", "--ao", "0.3")), ("orange*", pal("#ffc252,#ff9f2c,#ea7c18", "--contrast", "0.35", "--highlight", "0.6", "--ao", "0.3")), ("grape*", pal("#d6f27c,#aad84c,#7cb434", "--contrast", "0.35", "--highlight", "0.6", "--ao", "0.3")), ("plum*", pal("#9a8cf4,#6f5cd8,#4a3aac", "--contrast", "0.35", "--highlight", "0.6", "--ao", "0.3")),
        ("shine_*", SHINE), ("sugar_*", pal("#fff6dc,#ffe6a8,#f8d07c", "--highlight", "0.6")), ("seed*", ["--color", "#ffe9a8"]), ("leaf*", LEAF), ("green_*", GREEN), ("gold_*", GOLD),
    ], {"slot": "hand", "hold": "cup"}


def snow_duck():
    """A duck pressed out of snow, with a duckling on its back."""
    return [
        cube("snow_mitt", [4.6, 5.6, 3.4], [11.4, 7.2, 13]), cube("snow_body", [3.6, 7, 3], [12.4, 12.4, 13]), cube("snow_body_x", [2.8, 7.8, 4.2], [13.2, 11.6, 12]), cube("snow_body_y", [4.6, 12, 4], [11.4, 13.4, 12]), cube("snow_tail1", [5.4, 10.6, 12.4], [10.6, 13.4, 14.6]), cube("snow_tail2", [6.4, 12.8, 13.4], [9.6, 15, 15.4]), cube("snow_chest", [4.8, 7.6, 1.8], [11.2, 12, 3.6]),
        cube("snow_neck", [5.2, 11.8, 2], [10.8, 14.4, 7.4]), cube("snow_head", [4.2, 13.8, .8], [11.8, 20, 8]), cube("snow_head_x", [3.6, 14.8, 1.8], [12.4, 19, 7]), cube("snow_head_y", [5.2, 19.8, 1.8], [10.8, 20.8, 7]),
        cube("bill_1", [5.8, 15.2, -1.6], [10.2, 16.4, 1.2]), cube("bill_2", [6.2, 14.5, -1], [9.8, 15.3, 1.2]), cube("bill_3", [6.6, 16.2, -.6], [9.4, 17, 1.2]),
        *both(cube("dark_e_l", [4.9, 16.6, .3], [6.3, 18.6, 1.4]), cube("shine_l", [5, 17.7, .1], [5.6, 18.3, .8]), cube("pink_l", [4.1, 15.2, .5], [5.4, 16.1, 1.4]), cube("snow_wing_l", [1.9, 8.4, 5], [3.4, 11.8, 11.4]), cube("snow_wing2_l", [1.6, 9.4, 9.4], [3, 12.4, 13.2]), cube("bill_foot_l", [4.4, 4.8, 2], [7, 5.8, 6])),
        cube("red_scarf", [4.5, 12.4, 1.2], [11.5, 14.2, 8]), cube("red_tail", [9.6, 9, .9], [11.2, 13, 2.2]), cube("cream_st", [9.5, 9.8, .8], [11.3, 10.6, 2.3]), cube("red_hat1", [4.8, 20.2, 1.6], [11.2, 22, 7.4]), cube("red_hat2", [5.8, 21.8, 2.4], [10.4, 23.6, 6.8]), cube("red_hat3", [7.4, 23.2, 3], [11.6, 24.8, 6]), cube("white_hem", [4.3, 19.6, 1.1], [11.7, 21, 7.9]), cube("white_pom", [10.8, 22.2, 3.2], [13.2, 24.6, 5.6]),
        # the duckling
        cube("yolk_b", [6, 13, 8.6], [10, 15.6, 12.4]), cube("yolk_h", [6.2, 15.2, 7.8], [9.8, 18.4, 11.2]), cube("yolk_t", [7.2, 18.2, 9], [8.8, 19, 10.4]), cube("bill_d", [7.2, 16, 7], [8.8, 16.8, 8.2]), cube("dark_d1", [6.1, 16.8, 8.2], [6.6, 17.6, 9]), cube("dark_d2", [9.4, 16.8, 8.2], [9.9, 17.6, 9]), cube("yolk_w1", [5.4, 13.6, 9.4], [6.4, 15, 11.8]), cube("yolk_w2", [9.6, 13.6, 9.4], [10.6, 15, 11.8]),
    ], [
        ("snow_*", WHITE_FUR), ("bill_*", auto("#f29a34", "--contrast", "0.3", "--highlight", "0.4")), ("dark_*", DARK), ("shine_*", SHINE), ("pink_*", PINK), ("red_*", RED), ("cream_*", CREAM), ("white_*", FUR), ("yolk_*", pal("#fff09a,#fcdc5e,#eec040", "--contrast", "0.35", "--ao", "0.25")),
    ], {"slot": "hand", "hold": "cup"}


def bear_iceberg_balloon():
    """A polar bear cub drifts along on its own little iceberg."""
    return [
        *ring("ice_f1", 1.6, 2.4, 8.6), *ring("ice_f2", -.8, 2.6, 7), *ring("ice_f3", -3.2, 2.6, 5), *ring("ice_f4", -5.6, 2.6, 3), cube("ice_f5", [7, -7.6, 7], [9, -5.4, 9]), *ring("snow_f", 3.8, 1, 8),
        # peak behind the cub
        cube("ice_p1", [1, 4.4, 9.6], [8, 12, 15]), cube("ice_p2", [2, 11.6, 10.4], [6.8, 17, 14.2]), cube("ice_p3", [3, 16.6, 11], [5.8, 20.6, 13.4]), cube("snow_p1", [.8, 11, 9.4], [5.4, 12.6, 13]), cube("snow_p2", [2.8, 19.8, 10.8], [6, 21.4, 13.6]), cube("snow_p3", [4.4, 16, 10.2], [7, 17.6, 14.4]), cube("ice_p4", [12, 4.4, 10.6], [15, 8.6, 13.8]), cube("snow_p4", [11.8, 8.2, 10.4], [15.2, 9.4, 14]),
        # the cub
        cube("fur_body", [5, 4.8, 3], [13, 11.4, 10]), cube("fur_body_x", [4.4, 5, 4], [13.6, 9.8, 9.2]), cube("fur_belly", [6, 5.2, 2.4], [12, 9.8, 4]), cube("fur_head", [4.4, 10.8, .6], [13.6, 17.8, 8]), cube("fur_head_x", [3.8, 11.8, 1.6], [14.2, 16.8, 7]), cube("fur_head_y", [5.6, 17.4, 1.6], [12.4, 18.8, 7]), cube("cream_mz", [6.8, 11, -1], [11.2, 14, 1.4]), cube("dark_nose", [7.9, 12.9, -1.6], [10.1, 14.4, 0]), cube("dark_m", [8.8, 11.5, -1.2], [9.2, 13, -.6]),
        *(cube(f"{n}{k}", [a, *b], [a + w, *c]) for n, w, b, c, xs in (("dark_e", 1.3, (13.8, .2), (15.6, 1.4), (5.6, 11.1)), ("shine_", .6, (14.8, 0), (15.5, .8), (5.7, 11.2)), ("pink_c", 1.5, (12.2, .3), (13.1, 1.4), (4.9, 11.6)), ("pink_e", 1.6, (17.4, 2.9), (19.1, 3.8), (4.6, 11.8)), ("fur_e", 3, (16.6, 3.4), (20, 5.4), (3.8, 11.2)), ("fur_l", 3, (4.6, -1), (7.6, 4.6), (4.2, 10.8)), ("cream_f", 2, (5, -1.5), (7, -.6), (4.7, 11.3))) for k, a in enumerate(xs)),
        # its paws hold a fish
        cube("fur_a1", [3.6, 7, .8], [6.4, 9.8, 6]), cube("fur_a2", [11.6, 7, .8], [14.4, 9.8, 6]), cube("fish_b", [5.8, 7.2, -.6], [11.4, 9.8, 1.6]), cube("fish_b2", [6.6, 6.7, -.3], [10.4, 10.3, 1.3]), cube("fish_t1", [11, 7.8, -.1], [12.6, 9.2, 1.1]), cube("fish_t2", [12.2, 6.8, -.05], [13.6, 10.2, 1.05]), cube("shine_f", [6.4, 8.6, -.9], [7.4, 9.6, 0]), cube("dark_f", [6.6, 8.8, -1], [7.1, 9.3, -.5]), cube("pink_f", [8, 7.4, -.75], [8.4, 9.4, 0]),
        cube("red_scarf", [4.6, 10, 1.6], [13.4, 11.6, 8.4]), cube("red_tail", [13, 6.6, 5.6], [14.4, 11, 7.4]), cube("white_st", [12.9, 7.4, 5.5], [14.5, 8.2, 7.5]), cube("green_h1", [5.4, 18, 1.4], [12.6, 19.8, 7.2]), cube("green_h2", [6.6, 19.6, 2.4], [11.4, 21.2, 6.2]), cube("white_hem", [5.2, 17.7, 1.2], [12.8, 18.8, 7.4]), cube("white_pom", [7.8, 21, 3.2], [10.2, 23.2, 5.4]),
        # a flag, a penguin chick and some icicles
        cube("oak_pole", [1.6, 4.6, 2.8], [2.2, 13, 3.4]), cube("red_flag1", [-1.6, 10.4, 2.9], [1.7, 12.8, 3.3]), cube("white_flag", [-.6, 11.2, 2.8], [.4, 12.2, 3.4]), cube("navy_c", [.4, 4.6, 4.8], [2.8, 8.4, 7.2]), cube("white_c", [.8, 4.8, 4.5], [2.4, 7, 5.2]), cube("orange_c", [1.3, 6.8, 4], [1.9, 7.4, 5]), cube("dark_c1", [.8, 7.3, 4.6], [1.2, 7.8, 5]), cube("dark_c2", [2, 7.3, 4.6], [2.4, 7.8, 5]),
        *(cube(f"ice_d{k}", [x, 2 - h, z], [x + .9, 2.4, z + .9]) for k, (x, z, h) in enumerate(((0, 6, 3), (15.2, 8, 3.6), (4.6, .2, 2.6), (10, 0, 3.4), (6, 15.4, 3), (11, 15, 2.4)))),
    ], [
        ("ice_*", ICE), ("snow_*", FUR), ("fur_*", WHITE_FUR), ("cream_*", pal("#fbeede,#f0dcc2,#dcc0a0")), ("dark_*", DARK), ("shine_*", SHINE), ("pink_*", PINK), ("fish_*", auto("#f08a5c", "--contrast", "0.35", "--highlight", "0.5")), ("red_*", RED), ("white_*", FUR), ("green_*", GREEN), ("oak_*", OAK), ("navy_*", auto("#3c4f70", *CLOTH)), ("orange_*", auto("#ee9a34")),
    ], {"slot": "balloon", "scale": 2, "lift": -12}


def popup_book_balloon():
    """Open the book and the Christmas village stands up."""
    L = (-22.5, [8, 2, 8])
    tree = [cube(f"tree_{k}", [8 - r, y, 9.5], [8 + r, y + 2.6, 10.5]) for k, (y, r) in enumerate(((6, 4.4), (8.2, 3.6), (10.4, 2.8), (12.6, 2), (14.8, 1.2)))] + [cube(f"tree_s{k}", [7.5, y + .05, 10 - r], [8.5, y + 2.55, 10 + r]) for k, (y, r) in enumerate(((6, 4), (8.2, 3.2), (10.4, 2.4), (12.6, 1.7), (14.8, 1)))]
    return [
        *both(cube("cover_l", [-2.4, .6, .4], [8, 1.6, 17], *L), cube("page1_l", [-1.6, 1.5, 1], [8, 2.3, 16.4], *L), cube("page2_l", [-1.1, 2.2, 1.3], [8, 2.9, 16.1], *L), cube("snow_pg_l", [-.4, 2.8, 2], [7.6, 3.2, 15.6], *L), cube("gold_c1_l", [-2.6, .5, .2], [-.6, 1.7, 2.2], *L), cube("gold_c2_l", [-2.6, .5, 15.2], [-.6, 1.7, 17.2], *L)),
        cube("cover_sp", [6.8, 0, .5], [9.2, 1.6, 16.9]), cube("red_rib", [7.4, -3.4, .3], [8.6, 2.4, 1]), cube("red_rib2", [7.6, -4.4, .35], [8.4, -3.2, .95]),
        # back drop: paper mountains and the moon
        cube("mount_1", [-1, 5, 13.6], [5, 11, 14.2]), cube("mount_2", [.4, 10.6, 13.6], [3.8, 13.4, 14.2]), cube("snow_m1", [1.2, 13, 13.5], [3.2, 14.6, 14.3]), cube("snow_m2", [.2, 12, 13.45], [4, 13.2, 14.25]), cube("mount_3", [10.4, 5, 13.65], [17, 10, 14.25]), cube("mount_4", [11.8, 9.6, 13.65], [15.6, 12.2, 14.25]), cube("snow_m3", [12.4, 11.6, 13.5], [15, 13.2, 14.35]), cube("moon1", [11, 16.4, 13.4], [14.4, 19.8, 14.2]), cube("moon2", [10.4, 17, 13.45], [15, 19.2, 14.15]), cube("thread_m", [12.6, 12, 13.75], [12.8, 17, 13.9]),
        *tree, cube("oak_tr", [7.2, 2.6, 9.4], [8.8, 6.2, 10.6]), cube("star1", [7, 16.8, 9.5], [9, 18.8, 10.5]), cube("star2", [7, 16.8, 9.45], [9, 18.8, 10.45], 45, [8, 17.8, 10]),
        *(cube(f"{c}_o{k}", [x - .5, y, 9.1], [x + .5, y + 1, 9.6]) for k, (x, y, c) in enumerate(((5.2, 6.6, "red"), (9.6, 7, "gold"), (7.2, 7.4, "blue"), (6.2, 9, "gold"), (9.8, 9.4, "red"), (8, 11, "blue"), (6.8, 12.8, "red"), (8.6, 13.4, "gold")))),
        # two houses
        cube("wall_a", [-.4, 5, 5.6], [4.4, 9.6, 9.4]), cube("roof_a1", [-1.2, 9.2, 5.2], [5.2, 10.6, 9.8]), cube("roof_a2", [.2, 10.4, 5.3], [3.8, 12, 9.7]), cube("snow_r1", [1, 11.8, 5.1], [3, 12.8, 9.9]), cube("lit_w1", [.4, 6.6, 5.3], [1.8, 8.4, 6]), cube("oak_d1", [2.4, 5, 5.25], [3.8, 7.8, 6]), cube("brick_c", [3.4, 11, 7.4], [4.6, 14, 8.6]), cube("snow_ch", [3.2, 13.8, 7.2], [4.8, 14.6, 8.8]),
        cube("wall_b", [11.8, 5, 6], [16, 11, 9.6]), cube("roofb_1", [11, 10.6, 5.6], [16.8, 12, 10]), cube("roofb_2", [12.2, 11.8, 5.7], [15.6, 13.6, 9.9]), cube("roofb_3", [13.2, 13.4, 5.8], [14.6, 15.4, 9.8]), cube("snow_r2", [13, 15, 5.6], [14.8, 16, 10]), cube("lit_w2", [12.6, 8, 5.7], [13.8, 9.8, 6.4]), cube("lit_w3", [14.2, 8, 5.7], [15.4, 9.8, 6.4]), cube("oak_d2", [13.2, 5, 5.65], [14.8, 7.4, 6.4]),
        # snowman, reindeer
        cube("snow_s1", [5, 3, 3], [8, 5.6, 5.8]), cube("snow_s2", [5.4, 5.4, 3.3], [7.6, 7.4, 5.5]), cube("dark_hat1", [5.1, 7.3, 3], [7.9, 7.8, 5.8]), cube("dark_hat2", [5.7, 7.7, 3.5], [7.3, 9.2, 5.3]), cube("orange_n", [6.3, 6.2, 2.4], [6.7, 6.6, 3.5]), cube("dark_e1", [5.9, 6.7, 3.15], [6.2, 7, 3.5]), cube("dark_e2", [6.8, 6.7, 3.15], [7.1, 7, 3.5]), cube("red_sc", [5.2, 5.1, 3.1], [7.8, 5.8, 5.7]),
        cube("deer_b", [9.6, 5.6, 3.2], [13, 7.6, 5]), *(cube(f"deer_l{k}", [x, 3.4, z], [x + .6, 5.8, z + .6]) for k, (x, z) in enumerate(((9.8, 3.4), (9.8, 4.3), (12.2, 3.4), (12.2, 4.3)))), cube("deer_h", [8.8, 7.2, 3.2], [11, 9.2, 5]), cube("berry_n", [8.4, 7.5, 3.8], [9, 8.1, 4.4]), cube("horn_1", [10, 9, 3.3], [10.4, 11, 3.7]), cube("horn_2", [10, 9, 4.5], [10.4, 11, 4.9]), cube("horn_3", [9.3, 10, 3.32], [10.2, 10.4, 3.68]), cube("horn_4", [9.3, 10, 4.52], [10.2, 10.4, 4.88]),
        *(cube(f"star_f{k}", [x - .7, y - .7, z - .3], [x + .7, y + .7, z + .3], 45, [x, y, z]) for k, (x, y, z) in enumerate(((1.4, 18, 8), (5, 21, 11), (15.6, 22, 8), (10.8, 22.6, 11)))),
    ], [
        ("cover_*", auto("#a8323c", "--contrast", "0.3", "--highlight", "0.4")), ("page*", CREAM), ("snow_*", FUR), ("gold_*", GOLD), ("red_*", RED), ("mount_*", pal("#9fc0e6,#7fa3d2,#6286ba", "--ao", "0.3")), ("moon*", pal("#fff6cf,#ffe9a0")), ("thread_m", SHINE), ("tree_*", auto("#358a4a", "--contrast", "0.4", "--ao", "0.4", "--highlight", "0.4")), ("oak_*", OAK), ("star*", pal("#fff6c2,#ffe17a,#f5c542")), ("blue_*", auto("#4f8fcb", "--highlight", "0.6")), ("wall_*", CREAM), ("roof_*", auto("#b8323a", "--contrast", "0.35", "--ao", "0.3")), ("roofb_*", auto("#3f6fb0", "--contrast", "0.35", "--ao", "0.3")), ("lit_*", LAMP), ("brick_c", auto("#9c4334", "--pattern", "bricks", "--pattern-scale", "2")), ("dark_*", DARK), ("orange_n", auto("#ee8a34")), ("deer_*", auto("#a87246", "--contrast", "0.35")), ("berry_n", BERRY), ("horn_*", auto("#6b4a35")),
    ], {"slot": "balloon", "scale": 2, "lift": -12, "glow": {"lit_*": 14, "star*": 10, "moon*": 8}}


def frost_phoenix_balloon():
    wing = []
    for k, (x, y, l) in enumerate(((2.6, 10, 5), (.2, 11.6, 7), (-2.2, 13.2, 8.4), (-4.6, 14.8, 9), (-7, 16.4, 8.4), (-9.4, 18, 7))):  # each feather hangs from the raised arm
        o, z = [x + 1.4, y, 7], 6.4 + k % 2 * .4
        wing += [cube(f"arm_{k}_l", [x - .2, y - .8, 5.6], [x + 3, y + 1.6, 8.6], -22.5, o), cube(f"plume_{k}_l", [x, y - l * .6, z], [x + 2.7, y - .6, z + 1.1], -22.5, o), cube(f"tip_{k}_l", [x + .3, y - l, z + .1], [x + 2.4, y - l * .6, z + 1], -22.5, o)]
    T = (22.5, [8, 6, 13], "x")
    tail = []
    for k, (x, l) in enumerate(((8, 11), (5, 8.6), (11, 8.6), (2.6, 6), (13.4, 6))):
        w, y = (1.1, 1.4)[k == 0], 5 - k * .12
        tail += [cube(f"plume_t{k}", [x - w, y, 13], [x + w, y + 1, 13 + l], *T), cube(f"tip_t{k}", [x - w - .5, y - .2, 13 + l], [x + w + .5, y + 1.2, 15.6 + l], *T), cube(f"gem_t{k}", [x - .6, y + .9, 13.6 + l], [x + .6, y + 1.6, 14.9 + l], *T)]
    C = [(.4, 6.4), (2, 7.4), (3.6, 6)]
    return [
        cube("body_c", [4.6, 3.6, 2.6], [11.4, 11, 12]), cube("body_x", [3.8, 4.8, 3.8], [12.2, 10, 10.8]), cube("body_y", [5.4, 2.8, 4], [10.6, 11.6, 10.6]), cube("body_r", [5.4, 4.4, 11.6], [10.6, 8.6, 14.4]), cube("chest_1", [5, 4, 1.4], [11, 9, 3.2]), cube("chest_2", [5.8, 3.2, 1.8], [10.2, 4.6, 3.6]),
        cube("body_n", [5.6, 10, .8], [10.4, 14, 6]), cube("body_h", [4.6, 12.8, -1], [11.4, 18.6, 5.6]), cube("body_hx", [4, 13.8, 0], [12, 17.8, 4.8]), cube("chest_face", [5.4, 13, -1.6], [10.6, 15, .4]), cube("gold_b1", [7, 14.2, -3.4], [9, 15.8, -1]), cube("gold_b2", [7.3, 13.4, -3], [8.7, 14.4, -1]), cube("gold_b3", [7.4, 13, -3.6], [8.6, 14.6, -2.8]),
        *both(cube("eye_l", [4.9, 15.2, -1.35], [6.7, 17.2, 0]), cube("shine_l", [5, 16.3, -1.55], [5.7, 17, -.6]), cube("brow_l", [4.5, 17.1, -1.5], [6.9, 17.9, 0]), cube("tip_ch_l", [3.2, 14, 1], [4.4, 15.6, 5.4]), *wing, cube("gold_leg_l", [5.6, .6, 7], [6.6, 3.4, 8]), cube("gold_toe_l", [5, -.2, 5.2], [7.2, .8, 8.4])),
        # the crest
        *(cube(f"plume_c{k}", [7.3, 18, z], [8.7, 18 + h * .65, z + 1.4], 22.5, [8, 18, z + .7], "x") for k, (z, h) in enumerate(C)), *(cube(f"tip_c{k}", [7.1, 18 + h * .65, z - .1], [8.9, 18 + h, z + 1.5], 22.5, [8, 18, z + .7], "x") for k, (z, h) in enumerate(C)),
        cube("gem_f", [7.2, 17.2, -1.8], [8.8, 18.8, -.4], 45, [8, 18, -1]), *tail,
        *(cube(f"flake{k}", [x - .6, y - .6, z - .25], [x + .6, y + .6, z + .25], 45, [x, y, z]) for k, (x, y, z) in enumerate(((1, 21, 2), (15, 22.6, 4), (-1, 2, 4), (17, 1, 8), (4, -1.6, 12)))),
    ], [
        ("body_*", pal("#dff5fd,#b2e2f6,#82c4ea,#5a9fd6", "--contrast", "0.4", "--ao", "0.3", "--highlight", "0.4", "--pattern", "scales", "--pattern-scale", "4", "--pattern-color", "#97d2f0")), ("chest_*", FUR), ("arm_*", pal("#f6fcff,#d6eefa,#acd8f0", "--contrast", "0.35", "--highlight", "0.5")), ("plume_*", pal("#a6dcf6,#74bdea,#4c97da,#356fc0", "--contrast", "0.4", "--gradient", "0.2", "--highlight", "0.5")), ("tip_*", pal("#b9a4fa,#8f78ee,#6c56d4", "--contrast", "0.4", "--highlight", "0.5")),
        ("gold_*", GOLD), ("eye_*", ["--color", "#1c2c5c"]), ("shine_*", SHINE), ("brow_*", pal("#8f78ee,#6c56d4")), ("gem_*", pal("#ffffff,#b8f6ff,#62dcf8")), ("flake*", pal("#ffffff,#d6f4ff")),
    ], {"slot": "balloon", "scale": 2, "lift": -12, "glow": {"gem_*": 13, "flake*": 10}}


ITEMS = [aquarium_hat, chimney_santa_hat, snow_leopard_hat, popcorn_pack, stained_glass_wings, tanghulu, snow_duck, bear_iceberg_balloon, popup_book_balloon, frost_phoenix_balloon]

if __name__ == "__main__":
    for it in ITEMS:
        if len(sys.argv) < 2 or it.__name__ in sys.argv[1:]: build(it)
