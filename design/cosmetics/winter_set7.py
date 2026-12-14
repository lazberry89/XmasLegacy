"""Eighth batch of cosmetics. Same rules and coordinates as build.py, which does the work.
Usage: python winter_set7.py [id ...]"""
import math, random, sys

from build import BERRY, CLOTH, FUR, GOLD, ICE, LEAF, auto, build, cube, pal, straps
from winter_set import LEATHER, RED, WICKER, ball
from winter_set2 import DARK, PINK, SHINE, WHITE_FUR, both
from winter_set4 import BLUE, GREEN, IRON, LAMP
from winter_set5 import OAK, STONE, ring
from winter_set6 import CREAM


def broadcast(px, rects, i, n):
    """The evening cartoon: a snowman waves while snow falls over a lit cottage."""
    for faces in rects.values():
        for f, (x0, y0, x1, y1) in faces.items():
            w, h = x1 - x0, y1 - y0
            if f != "north":
                px[y0:y1, x0:x1] = (30, 36, 70, 255)
                continue

            def dot(x, y, c):
                if 0 <= x < w and 0 <= y < h: px[y0 + y, x0 + x] = (*c, 255)

            def rect(a, b, c, d, col): [dot(x, y, col) for x in range(a, c) for y in range(b, d)]
            for y in range(h): rect(0, y, w, y + 1, ((34, 42, 98), (48, 62, 130), (74, 98, 170))[min(2, y * 3 // (h - 4))])
            rect(w - 5, 1, w - 2, 4, (255, 240, 180))
            rect(0, h - 4, w, h, (236, 244, 252))
            rect(1, h - 5, 6, h - 4, (214, 228, 244))
            # cottage
            rect(w - 8, h - 8, w - 2, h - 3, (150, 78, 58))
            rect(w - 9, h - 9, w - 1, h - 8, (250, 252, 255))
            rect(w - 7, h - 10, w - 3, h - 9, (250, 252, 255))
            rect(w - 6, h - 7, w - 4, h - 5, (255, 214, 96) if i % 12 < 9 else (240, 176, 70))
            # snowman, hopping a little
            o = h - 4 - (i % 8 in (2, 3, 4))
            rect(3, o - 4, 9, o + 1, (250, 252, 255))
            rect(4, o - 8, 8, o - 4, (250, 252, 255))
            rect(4, o - 5, 8, o - 4, (206, 48, 60))
            rect(4, o - 10, 8, o - 8, (44, 50, 72))
            rect(3, o - 8, 9, o - 7, (44, 50, 72))
            dot(5, o - 7, (30, 34, 50)); dot(7, o - 7, (30, 34, 50)); dot(6, o - 6, (240, 140, 50)); dot(6, o - 2, (30, 34, 50))
            up = i % 8 < 4
            dot(9, o - 3, (120, 80, 50)); dot(10, o - 4 - up, (120, 80, 50)); dot(10 + up, o - 5 - up, (120, 80, 50)); dot(2, o - 3, (120, 80, 50)); dot(1, o - 2, (120, 80, 50))
            for k in range(9): dot((k * 7 + 3) % w, (k * 11 + i * h // n) % h, (255, 255, 255))
            rect(0, (i * h // n * 2) % h, w, (i * h // n * 2) % h + 1, (150, 170, 220)) if i in (0, 1) else None


def vend(px, rects, i, n):
    """The price lamps run along each shelf and the sign breathes."""
    for name, faces in rects.items():
        for x0, y0, x1, y1 in faces.values():
            if name == "anim_sign":
                v = .5 + .5 * math.sin(2 * math.pi * i / n)
                for y in range(y0, y1):
                    for x in range(x0, x1):
                        edge = y in (y0, y1 - 1)
                        px[y, x] = (255, int(226 + 26 * v), int(150 + 70 * v), 255) if edge else (int(200 + 40 * v), int(52 + 22 * v), int(58 + 14 * v), 255) if (x - x0 + i // 4) % 6 < 3 else (255, 246, int(214 + 30 * v), 255)
            else:
                r, k = int(name[5]), int(name[6])
                on = (i // 3 + r * 3) % 8 == k
                px[y0:y1, x0:x1] = ((255, 240, 130, 255) if on else (240, 240, 244, 255)) if name[-1] == "t" else (150, 255, 130, 255) if on else (170, 40, 44, 255)


def bingsu_hat():
    """Shaved ice with sweet red beans, rice cakes and a strawberry."""
    ops = [*ring("bowl_foot", 10.2, .9, 4.6), *ring("bowl_a", 10.9, 1.6, 6.2), *ring("bowl_b", 12.3, 1.6, 7.2), *ring("bowl_rim", 13.7, .9, 7.7), *ring("ice_a", 14.2, 1.7, 6.8), *ring("ice_b", 15.7, 1.9, 5.8), *ring("ice_c", 17.4, 1.8, 4.5), *ring("ice_d", 19, 1.5, 3.1)]
    ops += [cube("bean_a", [5, 19.6, 4.6], [10.6, 21.4, 10.2]), cube("bean_b", [5.8, 21.2, 5.4], [9.8, 22.4, 9.4]), cube("bean_c", [3.6, 17.2, 2.6], [7.4, 19.8, 5.4]), cube("bean_d", [4.4, 15, 1.4], [6.2, 17.6, 3.4]),
            *(cube(f"dot{k}", [x, y, z], [x + .9, y + .9, z + .9]) for k, (x, y, z) in enumerate(((4.4, 18.6, 2.1), (6, 17.6, 2), (5.6, 20.6, 4.2), (8.6, 20.4, 4.2), (4.8, 16, 1), (9.6, 21, 6), (6.4, 22, 5.2)))),
            # condensed milk, strawberry, rice cakes, jelly, wafer, cherry
            cube("milk1", [8.4, 18.6, 3], [9.6, 21, 4.8]), cube("milk2", [9.2, 16.4, 1.8], [10.4, 19, 4]), cube("milk3", [7.4, 21.6, 4.8], [9, 22.8, 8]), cube("milk4", [12.4, 16, 6.6], [14.2, 17.8, 8]),
            cube("straw_1", [10.4, 15.6, 1.6], [13.2, 18.6, 4.2], -22.5, [11.8, 16, 3]), cube("straw_2", [10.9, 18.4, 2], [12.7, 19.4, 3.8], -22.5, [11.8, 16, 3]), *(cube(f"seed{k}", [10.8 + k % 2 * 1.2, 16.2 + k * .7, 1.45], [11.2 + k % 2 * 1.2, 16.6 + k * .7, 1.8], -22.5, [11.8, 16, 3]) for k in range(3)), cube("leaf_s", [10.8, 19.2, 1.9], [12.8, 19.8, 3.9], -22.5, [11.8, 16, 3]),
            cube("cake1", [2.4, 15.6, 5.6], [4.8, 17.4, 8]), cube("cake2", [2.8, 15.5, 8.4], [5, 17.6, 10.8], 22.5, [4, 16, 9.6], "y"), cube("pinkcake", [10.8, 15.6, 11], [13.2, 17.6, 13.2], 22.5, [12, 16, 12], "y"), cube("greencake", [6.8, 15.5, 12.4], [9.2, 17.4, 14.6]),
            cube("wafer1", [11.4, 15.4, 7.6], [13, 25, 9.2], -22.5, [12.2, 16, 8.4]), cube("wafer2", [4.4, 17, 9.8], [5.8, 25.4, 11.2], 22.5, [5.1, 17, 10.5]),
            cube("berry", [6.6, 22.2, 6.2], [9, 24.4, 8.6]), cube("stem", [7.6, 24.2, 7.2], [8, 26.6, 7.6], -22.5, [7.8, 24.2, 7.4]),
            cube("spoon1", [.6, 13.6, 10.4], [1.4, 14.4, 11.2], 0, None), cube("spoon2", [-1.4, 14, 10.2], [2.4, 14.7, 11.4], -22.5, [2, 14.2, 10.8]), cube("spoon3", [-3.6, 13.8, 9.8], [-1, 14.9, 11.8], -22.5, [2, 14.2, 10.8]),
            *(cube(f"blue_w{k}", [x - .6, 12.5, z - .6], [x + .6, 13.7, z + .6]) for k, (x, z) in enumerate(((8, 1.1), (5, 1.1), (11, 1.1), (8, 14.9), (1.1, 8), (14.9, 8), (1.1, 5), (14.9, 11))))]
    return ops, [
        ("bowl_*", pal("#f4fafe,#dcebf5,#bdd5e6", "--contrast", "0.3", "--highlight", "0.6", "--ao", "0.3")), ("blue_*", auto("#4f7fc8", "--highlight", "0.5")), ("ice_*", pal("#ffffff,#eef8fe,#d6ecf8,#b9dcf0", "--contrast", "0.5", "--ao", "0.2")), ("bean_*", pal("#8a3a3c,#6e2a30,#521d26", "--contrast", "0.6", "--highlight", "0.4")), ("dot*", auto("#7a3036", "--highlight", "0.8")), ("milk*", pal("#fffdf2,#fbf3dc")), ("straw_*", BERRY), ("seed*", ["--color", "#ffe9a8"]), ("leaf_s", LEAF),
        ("cake*", pal("#fffdf8,#f4ede0,#e4d8c6")), ("pinkcake", pal("#fbd3da,#f2b4c0,#e697a8")), ("greencake", pal("#cfe8b0,#b2d68c,#93bf6c")), ("wafer*", auto("#d9a35c", "--pattern", "checker", "--pattern-scale", "1", "--pattern-color", "#bd843f")), ("berry", BERRY), ("stem", auto("#5b7a3a")), ("spoon*", GOLD),
    ], {}


def retro_tv_head():
    return [
        cube("wood_box", [1.4, 5.4, 2.2], [14.6, 17, 13.4]), cube("wood_box_y", [2.2, 4.8, 2.8], [13.8, 17.8, 12.8]), cube("back", [3, 6, 13.2], [13, 16, 15.2]), *(cube(f"dark_v{k}", [4.4, 8 + k * 2, 14.8], [11.6, 8.8 + k * 2, 15.4]) for k in range(4)),
        cube("cream_fr1", [2, 15.2, 1.4], [12.2, 16.4, 2.6]), cube("cream_fr2", [2, 6, 1.4], [12.2, 7.2, 2.6]), cube("cream_fr3", [2, 6.5, 1.45], [3.2, 16, 2.65]), cube("cream_fr4", [11, 6.5, 1.45], [12.2, 16, 2.65]),
        cube("anim_screen", [3, 7, 1.8], [11.2, 15.4, 2.4]), cube("shine1", [3.6, 13.8, 1.7], [4.8, 14.4, 1.85]), cube("shine2", [3.6, 12.8, 1.7], [4.2, 13.4, 1.85]),
        cube("panel", [12, 6.2, 1.7], [14.2, 16.2, 2.6]), cube("gold_k1", [12.4, 13.6, .9], [13.9, 15.1, 2]), cube("gold_k2", [12.4, 11.4, .9], [13.9, 12.9, 2]), cube("dark_k1", [13, 14.6, .8], [13.3, 15.1, 1.2]), cube("dark_k2", [13.4, 12, .8], [13.9, 12.3, 1.2]), *(cube(f"dark_g{k}", [12.4, 7 + k * 1.1, 1.5], [13.9, 7.5 + k * 1.1, 2]) for k in range(3)), cube("lit_power", [12.8, 10.4, 1.4], [13.5, 11, 2]),
        cube("iron_ab", [6.4, 17.6, 7], [9.6, 18.8, 10]), cube("iron_l", [7, 18.4, 8], [7.5, 26, 8.5], 45, [7.4, 18.6, 8.2]), cube("iron_r", [8.5, 18.4, 8], [9, 25, 8.5], -22.5, [8.6, 18.6, 8.2]), cube("red_l", [6.7, 25.8, 7.7], [7.8, 27, 8.8], 45, [7.4, 18.6, 8.2]), cube("gold_r", [8.2, 24.8, 7.7], [9.3, 26, 8.8], -22.5, [8.6, 18.6, 8.2]),
        # a string of lights over the top, snow, a knitted mat
        cube("snow1", [1.2, 17, 9.6], [5.4, 18.6, 13.6]), cube("snow2", [10.4, 17.2, 3], [14.8, 18.4, 7]), cube("snow3", [1, 15.6, 11], [2.2, 17.8, 13.8]), cube("mat", [3.6, 17.3, 2.4], [10, 18.2, 6.8]), cube("mat_t", [3.6, 16.6, 2], [10, 18, 2.6]),
        cube("gold_cup", [4.4, 18, 3.6], [6.4, 20, 5.6]), cube("bear_b", [7, 18, 3.4], [9.2, 19.8, 5.2]), cube("bear_h", [6.9, 19.6, 3.2], [9.3, 21.6, 5.4]), cube("bear_e1", [6.6, 21.2, 4], [7.5, 22.2, 4.8]), cube("bear_e2", [8.7, 21.2, 4], [9.6, 22.2, 4.8]), cube("cream_m", [7.6, 19.8, 2.8], [8.6, 20.7, 3.5]), cube("dark_e1", [7.3, 20.7, 3], [7.7, 21.2, 3.5]), cube("dark_e2", [8.5, 20.7, 3], [8.9, 21.2, 3.5]),
        *both(cube("oak_foot_l", [2.2, 3.6, 3.4], [3.6, 5.2, 4.8]), cube("oak_foot2_l", [2.2, 3.6, 10.8], [3.6, 5.2, 12.2]), cube("drop_l", [1.6, 3.4, 2.4], [2.2, 5.6, 3])),
    ], [
        ("wood_*", auto("#a3663a", "--contrast", "0.4", "--pattern", "grain", "--pattern-scale", "2", "--ao", "0.3", "--highlight", "0.4")), ("back", auto("#6b4228")), ("dark_*", DARK), ("cream_*", CREAM), ("anim_*", ["--color", "#4a62a8"]), ("shine*", SHINE), ("panel", auto("#6b4228", "--highlight", "0.3")), ("gold_*", GOLD), ("lit_power", LAMP), ("iron_*", IRON), ("red_l", BERRY), ("snow*", FUR), ("mat*", auto("#b8323a", *CLOTH, "--pattern", "checker", "--pattern-scale", "1", "--pattern-color", "#f1e6cf")), ("bear_*", auto("#a87246", "--contrast", "0.35")), ("oak_*", OAK), ("drop_*", ICE),
    ], {"glow": {"anim_*": 9, "lit_*": 14}, "anim": (broadcast, 24, 3)}


def capybara_hat():
    """A capybara soaks with a yuzu on its head."""
    return [
        cube("fur_body", [3, 11.2, 4.6], [13, 17.6, 13.4]), cube("fur_body_x", [2.1, 11.4, 5.6], [13.9, 16.6, 12.6]), cube("fur_back", [4.4, 17.2, 5.6], [11.6, 18.6, 12.4]), cube("fur_rump", [4.2, 11.6, 13], [11.8, 16.2, 15]),
        cube("fur_head", [4, 13.8, -.4], [12, 20.4, 7]), cube("fur_head_x", [3.4, 14.6, .8], [12.6, 19.6, 6.4]), cube("muzzle", [4.6, 13.4, -3.4], [11.4, 18.2, .2]), cube("muzzle_x", [4, 14, -2.6], [12, 17.4, .4]), cube("snout", [5.6, 15.9, -3.9], [10.4, 18.5, -2.4]), cube("chin", [5.4, 12.9, -2.8], [10.6, 14, .6]),
        cube("dark_mouth", [6.6, 14.7, -3.6], [9.4, 15.1, -3]), cube("dark_m2", [7.8, 14.9, -3.62], [8.2, 16, -3]),
        *both(cube("dark_n_l", [6, 17, -4.1], [7, 17.7, -3]), cube("lid_l", [3.15, 17.9, .9], [4.1, 18.5, 3.7]), cube("dark_eye_l", [3.1, 17.1, 1.2], [4.2, 17.9, 3.4]), cube("pink_l", [3.2, 15.8, .4], [4.2, 16.7, 2]), cube("dark_f_l", [4.3, 18.45, -.75], [6.3, 19.25, .2]), cube("lid_f_l", [4.2, 19.2, -.85], [6.4, 19.7, .2]),
              cube("fur_ear_l", [3.4, 19.6, 4.6], [5.4, 21.8, 6], 22.5, [4.6, 20, 5.2]), cube("pink_ear_l", [3.9, 20, 4.3], [4.9, 21.2, 4.9], 22.5, [4.6, 20, 5.2]), cube("paw_l", [2.8, 9, 1.4], [5.4, 13, 4.8]), cube("paw_f_l", [2.6, 8.4, .6], [5.6, 9.8, 4.2]), cube("paw_h_l", [1.4, 9.2, 10], [3.8, 12.6, 13.6])),
        # yuzu on the head, two more on the back beside a towel
        cube("yuzu_a", [6, 20.2, 1.4], [10, 23.6, 5.4]), cube("yuzu_b", [5.5, 20.8, 2], [10.5, 23, 4.8]), cube("yuzu_c", [6.6, 20.75, .9], [9.4, 23.05, 5.9]), cube("leaf1", [8, 23.4, 3], [10.8, 24.2, 4.4], 22.5, [8, 23.6, 3.6]), cube("stem", [7.6, 23.4, 3], [8.3, 24.6, 3.7]),
        cube("towel", [1.9, 13.4, 7.2], [14.1, 17.3, 10.6]), cube("towel_t", [4.2, 17, 7.15], [11.8, 19, 10.55]), cube("blue_s1", [1.85, 13.4, 7.9], [14.15, 17.2, 8.5]), cube("blue_s2", [1.85, 13.4, 9.3], [14.15, 17.2, 9.9]), cube("blue_s3", [4.1, 17, 7.9], [11.9, 19.1, 8.5]), cube("blue_s4", [4.1, 17, 9.3], [11.9, 19.1, 9.9]),
        cube("yuzu_d", [6.4, 18.8, 7.6], [9.2, 21.2, 10.2]), cube("yuzu_e", [6, 19.2, 8], [9.6, 20.8, 9.8]), cube("leaf2", [7.8, 21, 8.4], [9.6, 21.7, 9.6], 22.5, [7.8, 21.1, 9]),
        cube("snow1", [4.6, 18.3, 11], [8.6, 19.3, 13.6]), cube("snow2", [9.4, 15.6, 12.6], [12.4, 16.8, 15.2]), cube("red_col", [3.2, 13, 4.6], [12.8, 14.6, 7.4]), cube("gold_bell", [7, 11.8, 3.6], [9, 13.6, 5.2]),
    ], [
        ("fur_*", pal("#b98655,#a06f43,#845834,#674227", "--contrast", "0.45", "--ao", "0.35", "--highlight", "0.2", "--pattern", "grain", "--pattern-scale", "2", "--pattern-color", "#8c5f39")), ("muzzle*", pal("#a87a50,#946740,#7a5232", "--contrast", "0.35", "--ao", "0.3")), ("snout", auto("#5f4230", "--contrast", "0.3", "--highlight", "0.3")), ("chin", pal("#c99a68,#b5855a")), ("dark_*", ["--color", "#2c211c"]), ("lid_*", auto("#7a5232")), ("pink_*", PINK), ("paw_*", auto("#6b4a35", "--contrast", "0.35")),
        ("yuzu_*", pal("#ffe26a,#fccb3c,#eeae28", "--contrast", "0.35", "--highlight", "0.5", "--ao", "0.2")), ("leaf*", LEAF), ("stem", auto("#5b7a3a")), ("towel*", FUR), ("blue_*", BLUE), ("snow*", FUR), ("red_col", RED), ("gold_*", GOLD),
    ], {}


def frost_knight_helm():
    return [
        cube("steel_core", [3, 3.8, 3], [13, 13.4, 13]), cube("steel_x", [2.5, 5, 4], [13.5, 12.6, 12]), cube("steel_top", [3.8, 13, 3.8], [12.2, 15, 12.2]), cube("steel_top2", [5, 14.8, 5], [11, 16, 11]),
        cube("blue_crest", [7.2, 14, 2.2], [8.8, 17.4, 13.6]), cube("blue_crest2", [7.25, 9, 12.6], [8.75, 15, 14.4]), cube("trim_brow", [2.8, 11, 1.9], [13.2, 12.8, 3.2]), cube("trim_nose", [7, 4.6, 1.3], [9, 12.9, 3.1]), cube("gem_b", [7.1, 12.6, 1.1], [8.9, 14.8, 2.8], 45, [8, 13.7, 2]), cube("gem", [7.4, 13, .8], [8.6, 14.4, 2.2], 45, [8, 13.7, 2]),
        cube("dark_slit", [3.8, 8.8, 2.5], [12.2, 11.2, 3.1]), cube("steel_f1", [3.4, 3.8, 2], [7.2, 8.9, 3.2]), cube("steel_f2", [8.8, 3.8, 2], [12.6, 8.9, 3.2]), cube("trim_chin", [3.2, 3.2, 1.9], [12.8, 4.4, 3.4]), cube("trim_ring", [2.7, 3.1, 3.2], [13.3, 4.3, 13.3]),
        *both(cube("glow_l", [4.6, 9.4, 2.2], [6.6, 10.6, 2.9]), cube("glow2_l", [4, 10, 2.25], [5, 11, 2.85]), *(cube(f"dark_h{k}_l", [4.2 + k * 1, 5, 1.8], [4.7 + k * 1, 7.8, 2.4]) for k in range(3)),
              cube("trim_side_l", [2, 7.4, 6], [2.9, 13, 10]), cube("gold_rv_l", [1.7, 9.4, 7.4], [2.4, 10.8, 8.8]),
              # ice antler horns
              cube("ice_h1_l", [-1.6, 11, 6.6], [2.6, 13.4, 9.2], -22.5, [2.4, 12, 8]), cube("ice_h2_l", [-2.8, 12.4, 6.8], [-.6, 18.4, 9]), cube("ice_h3_l", [-2.4, 18, 7.1], [-.8, 21.6, 8.7]), cube("ice_h4_l", [-5.4, 14.4, 7.2], [-2.4, 15.8, 8.6], -22.5, [-2.4, 15, 8]), cube("ice_h5_l", [-5.8, 15, 7.3], [-4.6, 18, 8.5]), cube("ice_h6_l", [-1.2, 15.4, 7.15], [1.4, 16.6, 8.65], 22.5, [-1, 16, 8]), cube("ice_tip_l", [-2.1, 21.4, 7.4], [-1.1, 23.4, 8.4]),
              cube("snow_l", [2.8, 13.2, 8.4], [6, 14.6, 12.6]), cube("drop_l", [3.4, 1.4, 4], [4.1, 3.4, 4.7]), cube("drop2_l", [2.9, 1.8, 9.6], [3.6, 3.4, 10.3])),
        *(cube(f"red_p{k}", [6.8, 16 - k * 1.6, 13 + k * .9], [9.2, 18.6 - k * 1.6, 16 + k * .9], 22.5, [8, 16, 14], "x") for k in range(4)), cube("snow_c", [6.8, 17.2, 4.6], [9.2, 18, 8.6]),
    ], [
        ("steel_*", pal("#b9c9dc,#94a8c2,#7086a4,#526682", "--contrast", "0.4", "--ao", "0.4", "--highlight", "0.6")), ("blue_*", auto("#3f62b8", "--contrast", "0.3", "--highlight", "0.5")), ("trim_*", GOLD), ("gold_*", GOLD), ("gem_b", GOLD), ("gem", pal("#a8f4ff,#54d0f6,#2ea4e4", "--highlight", "0.6")), ("dark_*", ["--color", "#141a2a"]), ("glow*", pal("#d8fbff,#86ecff,#46c4f6")), ("ice_*", ICE), ("snow_*", FUR), ("drop*", ICE), ("red_*", RED),
    ], {"glow": {"glow*": 15, "gem": 8}}


def vending_machine_pack():
    ops = [cube("red_body", [2.4, -8, 5.7], [13.6, 12, 12]), cube("iron_base", [2, -8.8, 5.6], [14, -7.4, 12.8]), cube("red_top", [2, 11.4, 5.65], [14, 13, 13]), cube("anim_sign", [3, 9.6, 12], [13, 11.8, 12.8]), cube("window", [3.2, -1.6, 11.6], [12.8, 9, 12.2])]
    for s, a, b in (("l", [2.6, -2.2, 11.8], [3.4, 9.6, 13]), ("r", [12.6, -2.2, 11.8], [13.4, 9.6, 13]), ("t", [2.7, 9, 11.85], [13.3, 9.7, 12.95]), ("b", [2.7, -2.4, 11.85], [13.3, -1.4, 13.2])): ops.append(cube(f"cream_f{s}", a, b))
    for r in range(3):
        y = -1.2 + r * 3.5
        ops.append(cube(f"iron_s{r}", [3.3, y - .3, 12], [12.7, y + .1, 13]))
        for k in range(5):
            x, c = 3.8 + k * 1.75, ("red", "gold", "blue", "green", "cocoa")[(k + r * 2) % 5]
            ops += [cube(f"{c}_can{r}{k}", [x, y + .5, 12], [x + 1.3, y + 2.7, 13]), cube(f"top_{r}{k}", [x + .15, y + 2.6, 12.05], [x + 1.15, y + 2.95, 12.9]), cube(f"anim_{r}{k}t", [x + .15, y + 1, 12.9], [x + 1.15, y + 2, 13.1]), cube(f"anim_{r}{k}", [x + .05, y - .5, 12.9], [x + 1.25, y + .3, 13.3])]
    return ops + [
        cube("iron_pan", [9.6, -6.6, 11.8], [13, -2.8, 12.5]), cube("dark_coin", [10.8, -3.8, 12.3], [11.1, -3, 12.7]), cube("lit_btn", [11.8, -3.9, 12.3], [12.5, -3.2, 12.8]), cube("gold_coin", [10.2, -5.8, 12.3], [11.6, -4.4, 12.8]), cube("dark_slot", [3.2, -6.8, 11.7], [9, -3.8, 12.2]), cube("iron_lip", [3, -7.2, 11.8], [9.2, -6.4, 13.2]), cube("iron_lip2", [3, -4, 11.8], [9.2, -3.4, 12.8]), cube("gold_out", [4.6, -6.5, 11.9], [7, -5.1, 13.6]), cube("top_out", [6.9, -6.4, 12], [7.3, -5.2, 13.5]),
        cube("snow_t1", [2.4, 12.8, 6], [11, 14.4, 12.6]), cube("snow_t2", [9.6, 12.8, 7], [13.8, 13.8, 13.2]), cube("snow_b", [1.6, -8.9, 12], [6, -7.8, 14.2]), *(cube(f"drop{k}", [x, 11.6 - h, 12.9], [x + .7, 11.9, 13.5]) for k, (x, h) in enumerate(((2.6, 2.4), (4.4, 1.2), (12.2, 1.8)))),
        # a robin waits for its cocoa
        cube("robin_b", [9.8, 14, 8.6], [12.4, 16.2, 11.8]), cube("robin_h", [9.9, 15.6, 10], [12.3, 17.8, 12.4]), cube("orange_c", [10.2, 14.2, 11.4], [12, 16.4, 12.6]), cube("gold_bk", [10.8, 16.2, 12.3], [11.4, 16.8, 13.2]), cube("dark_e1", [10.1, 16.6, 12.1], [10.6, 17.1, 12.6]), cube("dark_e2", [11.6, 16.6, 12.1], [12.1, 17.1, 12.6]), cube("robin_t", [10.6, 14.6, 6.6], [11.6, 15.4, 8.8], -22.5, [11, 15, 8.6], "x"),
        cube("cream_side", [2.2, -4, 7], [2.6, 8, 11]), cube("blue_mug", [2.05, 1, 7.8], [2.5, 4, 10.2]), cube("cream_side2", [13.4, -4, 7], [13.8, 8, 11]), cube("blue_mug2", [13.5, 1, 7.8], [13.95, 4, 10.2]), *straps(),
    ], [
        ("red_*", auto("#c2343c", "--contrast", "0.25", "--highlight", "0.5", "--ao", "0.3")), ("iron_*", IRON), ("anim_*", SHINE), ("window", pal("#fdf6dc,#f6eac0,#ecdca6")), ("cream_*", CREAM), ("gold_*", GOLD), ("blue_*", auto("#4f8fcb", "--highlight", "0.5")), ("green_*", auto("#3c8a4a", "--highlight", "0.5")), ("cocoa_*", auto("#7a4a30", "--highlight", "0.5")), ("top_*", auto("#c3cfdc", "--highlight", "0.6")), ("dark_*", DARK), ("lit_*", LAMP), ("snow_*", FUR), ("drop*", ICE), ("robin_*", auto("#8a6a4c", "--contrast", "0.35")), ("orange_c", auto("#e8753a")), ("strap_*", LEATHER),
    ], {"slot": "back", "glow": {"anim_*": 10, "window": 8, "lit_*": 14}, "anim": (vend, 24, 2)}


def dragon_egg_pack():
    """A frost dragon's egg, just cracking, in a nest of branches and ice."""
    egg = [(-4.4, 2, 3.6), (-2.6, 2.4, 4.6), (-.4, 3.2, 5.2), (2.6, 2.4, 4.8), (4.8, 1.8, 4)]
    ops = [c for k, (y, h, r) in enumerate(egg) for c in ring(f"egg{k}", y, h, r, 8)]
    for c in ops: c["from"][2] += 3.4; c["to"][2] += 3.4
    shards = [cube(f"egg_s{k}", [x - .9, 6, z - .9], [x + .9, 6 + h, z + .9]) for k, (x, z, h) in enumerate(((5, 9.6, 2.4), (4.8, 12.4, 1.6), (6.6, 14.4, 2.6), (9.4, 14.6, 1.4), (11.2, 12.6, 2.4), (11.2, 9.8, 1.4), (8, 8, 2)))]
    branch = []
    for k in range(8):
        a = k * math.pi / 4; x, z = 8 + 5.6 * math.cos(a), 11 + 4.6 * math.sin(a)
        branch += [cube(f"oak_n{k}", [x - 2.6, -5.2 + k % 3 * .5, z - .8], [x + 2.6, -3.6 + k % 3 * .5, z + .8], 22.5 * (-1) ** k, [x, -4.4, z]), cube(f"wood_n{k}", [x - .8, -4.4 + k % 2 * .6, z - 2.2], [x + .8, -3 + k % 2 * .6, z + 2.2], 22.5 * (-1) ** k, [x, -3.8, z], "x")]
    return ops + shards + branch + [
        cube("oak_floor", [3, -7, 6], [13, -4.6, 15]), cube("snow_n1", [1.4, -3.6, 12.4], [6, -2, 16.2]), cube("snow_n2", [10.4, -3.5, 11.6], [14.6, -2.2, 15.6]),
        # glowing cracks
        *(cube(f"hot{k}", [x, y, 16.35], [x + w, y + h, 16.7]) for k, (x, y, w, h) in enumerate(((7.4, 1.6, .6, 1.6), (6.8, .6, .6, 1.4), (7.4, -.2, 1.4, .6), (8.6, -1, .6, 1.2), (9, .2, 1.2, .5), (6, 1.6, 1, .5)))),
        # the hatchling peeks out
        cube("skin_h", [5.4, 6, 8.8], [10.6, 10.6, 13.6]), cube("skin_hx", [4.9, 6.8, 9.6], [11.1, 10, 13]), cube("skin_sn", [6.2, 6.4, 13.2], [9.8, 8.4, 15.2]), cube("shell_cap", [5.6, 10.4, 9], [10.2, 12, 13.2]), cube("shell_cap2", [6.4, 11.8, 9.8], [9.4, 12.8, 12.4]),
        *both(cube("eye_l", [5.5, 8, 13], [6.9, 9.8, 13.9]), cube("shine_l", [5.7, 9, 13.5], [6.3, 9.6, 14.1]), cube("dark_n_l", [6.9, 7.6, 15], [7.3, 8, 15.4]), cube("pink_l", [5.1, 7.2, 12.8], [6, 8, 13.7]), cube("ice_horn_l", [3.6, 9.6, 10.4], [5.4, 12.6, 11.8], 22.5, [5, 9.8, 11]), cube("skin_paw_l", [5, 5, 14.4], [6.8, 7, 16.6])),
        *(cube(f"ice_c{k}", [x - w, y, z - w], [x + w, y + h, z + w], d, [x, y, z]) for k, (x, y, z, w, h, d) in enumerate(((2.4, -4, 14, .9, 5, 22.5), (13.8, -4, 14.4, 1, 6, -22.5), (1.8, -4, 9, .8, 6.4, 22.5), (14.4, -4, 9.4, .8, 4.6, -22.5), (4.4, -4.4, 16, .7, 3, 0)))),
        *(cube(f"drop{k}", [x, -7 - h, z], [x + .8, -6, z + .8]) for k, (x, z, h) in enumerate(((4, 13, 2), (7.4, 14, 3), (11, 12.6, 2.2)))), *straps(),
    ], [
        ("egg*", pal("#d9e8fb,#aecbee,#7fa6da,#5c82c2", "--contrast", "0.4", "--ao", "0.3", "--highlight", "0.35", "--pattern", "scales", "--pattern-scale", "4", "--pattern-color", "#92b6e4")), ("shell_*", pal("#e6f0fc,#c4d9f3,#9cbce4")), ("oak_*", OAK), ("wood_*", auto("#6b4a35", "--contrast", "0.4", "--pattern", "grain", "--pattern-scale", "2")), ("snow_*", FUR), ("hot*", pal("#e6ffff,#9af0ff,#56ccf8")),
        ("skin_*", pal("#b4f0e6,#86d8d0,#5cb6b8,#3f949e", "--contrast", "0.35", "--ao", "0.3", "--highlight", "0.35")), ("eye_*", ["--color", "#1f2f58"]), ("shine_*", SHINE), ("dark_*", ["--color", "#2f6a78"]), ("pink_*", PINK), ("ice_*", ICE), ("drop*", ICE), ("strap_*", LEATHER),
    ], {"slot": "back", "glow": {"hot*": 14}}


def cloud_sheep_balloon():
    puffs = [((8, 9, 9), 7, 5.6, 4.6), ((3.6, 11.6, 6), 3, 2.4, 2), ((12.4, 11.6, 6), 3, 2.4, 2), ((3.4, 11, 12.4), 3.2, 2.6, 2), ((12.6, 11, 12.4), 3.2, 2.6, 2), ((8, 14.4, 11), 3.6, 2.8, 2.4), ((3, 6, 9), 2.6, 2, 1.6), ((13, 6, 9), 2.6, 2, 1.6), ((8, 9.6, 16), 2.4, 1.9, 1.5)]
    return [
        *(c for k, p in enumerate(puffs) for c in ball(f"wool{k}", *p)),
        cube("face", [4.6, 7.2, -1.4], [11.4, 13.4, 4]), cube("face_x", [4.1, 8, -.6], [11.9, 12.6, 3.4]), cube("snout", [5.8, 7, -2.2], [10.2, 9.8, .4]), *ball("wool_top", (8, 14.4, 1.6), 3, 2.3, 1.8), cube("wool_t1", [5, 12.6, -1.6], [7.4, 14.4, .4]), cube("wool_t2", [8.4, 12.8, -1.7], [11, 14.6, .4]),
        cube("nose", [7.2, 8.9, -2.5], [8.8, 9.7, -1.6]), cube("dark_m", [7.8, 7.8, -2.4], [8.2, 9, -1.8]),
        *both(cube("dark_lash_l", [4.9, 10.2, -1.75], [6.9, 10.75, -1]), cube("dark_l2_l", [4.5, 10.6, -1.7], [5.1, 11.2, -1]), cube("pink_l", [4.5, 8.6, -1.75], [5.9, 9.6, -1]), cube("face_ear_l", [.8, 10.6, .6], [4.6, 12.4, 2.6], 22.5, [4.4, 11.6, 1.6]), cube("pink_e_l", [1.4, 10.9, .3], [3.8, 12, .9], 22.5, [4.4, 11.6, 1.6]),
              cube("horn1_l", [2.2, 12.2, 1.8], [4.6, 14.8, 4.4]), cube("horn2_l", [1.2, 10.8, 3.6], [3.4, 13.6, 5.8]), cube("leg1_l", [4, -.6, 4.4], [6.2, 4.4, 6.6]), cube("leg2_l", [4, -.6, 11.4], [6.2, 4.4, 13.6]), cube("hoof1_l", [3.9, -1.4, 4.3], [6.3, .2, 6.7]), cube("hoof2_l", [3.9, -1.4, 11.3], [6.3, .2, 13.7])),
        cube("red_rib", [4, 5.6, 1.6], [12, 7.6, 4.6]), cube("gold_bell", [6.8, 3.8, .8], [9.2, 6.2, 3.2]), cube("dark_b", [7.7, 4, .6], [8.3, 4.8, 1.2]), cube("leaf1", [8.6, 16.2, .2], [11, 17.2, 1.6], 22.5, [8.6, 16.6, 1]), cube("leaf2", [5.4, 16.2, .3], [7.8, 17.15, 1.7], -22.5, [7.8, 16.6, 1]), cube("berry", [7.5, 16.3, -.2], [8.9, 17.7, 1.2]),
        *(c for k, (x, y, z) in enumerate(((1, 1, 4), (15, .4, 12), (8, -3.4, 9))) for c in (cube(f"star{k}", [x - .8, y - .8, z - .4], [x + .8, y + .8, z + .4], 45, [x, y, z]), cube(f"thread{k}", [x - .08, y + .8, z - .08], [x + .08, y + 5.4, z + .08]))),
    ], [
        ("wool*", WHITE_FUR), ("face*", pal("#f7dcc4,#eac6a8,#d4a98a", "--contrast", "0.3", "--ao", "0.3")), ("snout", pal("#fbe8d6,#f0d4bc")), ("nose", auto("#c0707c")), ("dark_*", ["--color", "#4a3530"]), ("pink_*", PINK), ("horn*", pal("#e0c08c,#c9a46c,#a98350", "--pattern", "stripes", "--pattern-scale", "2", "--pattern-color", "#b48c56")), ("leg*", pal("#eac6a8,#d4a98a")), ("hoof*", auto("#6b4a3c")), ("red_rib", RED), ("gold_*", GOLD), ("leaf*", LEAF), ("berry", BERRY), ("star*", pal("#fff6c2,#ffe17a,#f5c542")), ("thread*", SHINE),
    ], {"slot": "balloon", "scale": 2, "lift": -12, "glow": {"star*": 12}}


def penguin_ufo_balloon():
    rim = [(8 + 8.6 * math.cos(k * math.pi / 4), 8 + 8.6 * math.sin(k * math.pi / 4)) for k in range(8)]
    return [
        *ring("steel_low", 2.4, 1.6, 5), *ring("steel_mid", 3.8, 1.6, 8), *ring("red_band", 5.2, 1.5, 10), *ring("steel_up", 6.6, 1.4, 8.2), *ring("trim_collar", 7.8, .9, 5.8), *ring("lit_eng", 1.4, 1.2, 3.2),
        *(cube(f"{'lit' if k % 2 else 'green'}_b{k}", [x - .9, 6.4, z - .9], [x + .9, 7.6, z + .9]) for k, (x, z) in enumerate(rim)),
        *both(cube("steel_leg_l", [1.4, -1.6, 7.3], [2.8, 4.4, 8.7], -22.5, [2.2, 4, 8]), cube("trim_foot_l", [-1.6, -2.4, 6.6], [1.6, -1.2, 9.4])), cube("steel_leg3", [7.3, -1.6, 12.6], [8.7, 4.2, 14], -22.5, [8, 4, 13], "x"), cube("trim_foot3", [6.6, -2.4, 14], [9.4, -1.2, 17]),
        # the pilot, under an open glass dome
        cube("navy_b", [5.4, 8, 5.6], [10.6, 12, 10.4]), cube("white_b", [6, 8.2, 5], [10, 11.6, 6.4]), cube("navy_h", [4.8, 11.6, 5], [11.2, 17, 11]), cube("white_f1", [5.4, 12.4, 4.5], [7.8, 15.6, 5.6]), cube("white_f2", [8.2, 12.4, 4.5], [10.6, 15.6, 5.6]), cube("white_f3", [6.8, 12, 4.55], [9.2, 13.8, 5.6]),
        *both(cube("eye_l", [6.2, 13.4, 4.2], [7.4, 14.9, 5.2]), cube("shine_l", [6.3, 14.2, 4], [6.8, 14.7, 5]), cube("navy_w_l", [3.4, 9, 6.6], [5.6, 10.6, 9.4], -22.5, [5.4, 10.4, 8])), cube("orange_bk", [7.2, 12.5, 3.2], [8.8, 13.5, 5]), cube("red_scarf", [4.9, 11, 4.9], [11.1, 12.4, 10.9]),
        cube("leather_cap", [4.4, 15.4, 5.2], [11.6, 17.8, 11.4]), cube("leather_cap2", [5.4, 17.6, 6], [10.6, 18.8, 10.6]), cube("gold_g1", [5, 15.6, 4.2], [7.8, 17.6, 5.6]), cube("gold_g2", [8.2, 15.6, 4.2], [11, 17.6, 5.6]), cube("glass_g1", [5.5, 16, 4], [7.3, 17.2, 5]), cube("glass_g2", [8.7, 16, 4], [10.5, 17.2, 5]), cube("gold_g3", [7.6, 16.2, 4.5], [8.4, 17, 5.5]),
        # four ribs of the dome meet under the antenna
        *both(cube("glass_r1_l", [2.4, 8.4, 2.4], [3.2, 18.4, 3.2]), cube("glass_r2_l", [2.4, 8.4, 12.8], [3.2, 18.4, 13.6])), cube("glass_t1", [2.4, 18.2, 2.4], [13.6, 19.2, 13.6]), cube("glass_t2", [3.6, 19, 3.6], [12.4, 20, 12.4]), cube("trim_t", [6.4, 19.8, 6.4], [9.6, 20.8, 9.6]), cube("steel_ant", [7.7, 20.6, 7.7], [8.3, 24, 8.3]), cube("lit_ant", [7, 23.8, 7], [9, 25.8, 9]),
        cube("stick", [10.4, 8.6, 4.2], [10.9, 11, 4.7]), cube("berry_s", [10.1, 10.8, 3.9], [11.2, 11.9, 5]), cube("snow1", [1.4, 7.8, 8.4], [5, 8.8, 12.4]), cube("snow2", [10, 7.8, 11.4], [13.4, 8.7, 14]), cube("snow3", [4, 19.8, 8], [7.4, 20.8, 12]),
        *(cube(f"drop{k}", [x - .4, 5.4 - h, z - .4], [x + .4, 5.6, z + .4]) for k, (x, z, h) in enumerate(((0, 5.6, 2.2), (16, 10, 2.6), (5.6, 16.6, 2), (10.6, -.8, 1.6)))),
    ], [
        ("steel_*", pal("#dfe8f2,#bccadb,#93a6bd", "--contrast", "0.3", "--highlight", "0.6", "--ao", "0.35")), ("red_*", auto("#c2343c", "--highlight", "0.5", "--ao", "0.3")), ("trim_*", GOLD), ("lit_*", LAMP), ("green_*", auto("#5fd08a", "--highlight", "0.6")), ("navy_*", auto("#3c4f70", *CLOTH)), ("white_*", FUR), ("eye_*", DARK), ("shine_*", SHINE), ("orange_*", auto("#ee9a34")), ("leather_*", LEATHER), ("gold_*", GOLD), ("glass_*", pal("#e8fbff,#bfeaf8,#92d0ec", "--highlight", "0.6")), ("stick", IRON), ("berry_s", BERRY), ("snow*", FUR), ("drop*", ICE),
    ], {"slot": "balloon", "scale": 2, "lift": -12, "glow": {"lit_*": 14, "green_*": 10}}


def stocking_cat_balloon():
    """A kitten in a Christmas stocking."""
    return [
        cube("red_leg", [4, -2, 4.4], [12, 9, 12]), cube("red_leg_x", [3.4, -1.4, 5.2], [12.6, 8.6, 11.2]), cube("red_foot", [4.05, -6.6, -2.6], [11.95, -.2, 11.4]), cube("red_foot_x", [3.4, -6, -1.4], [12.6, -1.2, 10.6]), cube("green_toe", [3.8, -6.7, -4], [12.2, -.8, -1]), cube("green_heel", [3.7, -6.75, 8.6], [12.3, -2, 12.3]),
        cube("white_cuff", [2.8, 7.6, 3.4], [13.2, 11, 13]), cube("white_cuff_x", [2.2, 8, 4.4], [13.8, 10.6, 12]), *(cube(f"white_st{k}", [3.3, y, 4.3], [12.7, y + .9, 12.1]) for k, y in enumerate((.6, 4.2))), cube("gold_star1", [6.6, 1.6, 3.7], [9.4, 4.4, 4.6]), cube("gold_star2", [6.6, 1.6, 3.75], [9.4, 4.4, 4.65], 45, [8, 3, 4.2]),
        # kitten
        cube("fur_chest", [5, 10, 5], [11, 13, 11]), cube("fur_head", [3.4, 11.6, 3.2], [12.6, 18.8, 10.8]), cube("fur_head_x", [2.7, 12.6, 4.2], [13.3, 17.8, 10]), cube("fur_head_y", [4.6, 18.4, 4.2], [11.4, 19.6, 10]), cube("cream_muz", [6, 12, 2.4], [10, 14.2, 4]), cube("cream_ch", [5.4, 10, 4.4], [10.6, 12.2, 6]), cube("pink_nose", [7.4, 13.6, 2.1], [8.6, 14.4, 3]), cube("dark_m", [7.8, 12.8, 2.2], [8.2, 13.7, 3]),
        *(cube(f"stripe{k}", [x, 17.2 + (k == 1) * .2, 3], [x + 1, 19.8, 7.4]) for k, x in enumerate((5.4, 7.5, 9.6))),
        *both(cube("eye_l", [4.4, 13.8, 2.8], [6.6, 16.6, 3.8]), cube("dark_p_l", [5.1, 13.9, 2.6], [6.2, 16.4, 3.4]), cube("shine_l", [5, 15.4, 2.4], [5.7, 16.2, 3.2]), cube("pink_c_l", [3.6, 12.6, 2.9], [5, 13.5, 3.8]), cube("fur_ear_l", [3, 18, 5.6], [6, 21, 7.4], 22.5, [4.6, 18.4, 6.5]), cube("fur_ear2_l", [3.8, 20.8, 5.8], [5.4, 22.6, 7.2], 22.5, [4.6, 18.4, 6.5]), cube("pink_e_l", [3.8, 18.4, 5.2], [5.2, 20.8, 5.9], 22.5, [4.6, 18.4, 6.5]),
              cube("cream_paw_l", [3.6, 9.4, 1.8], [6.4, 12, 4.6]), cube("dark_t1_l", [4.3, 9.35, 1.65], [4.55, 10.6, 2.2]), cube("dark_t2_l", [5.4, 9.35, 1.65], [5.65, 10.6, 2.2]), cube("stripe_s_l", [2.55, 14, 5.4], [3.4, 14.9, 8.4]), cube("stripe_s2_l", [2.55, 15.8, 5.4], [3.4, 16.7, 8]), cube("hair_l", [1, 13.3, 3.4], [3.8, 13.6, 3.7])),
        cube("fur_tail", [11.4, 10, 10], [13.4, 17, 12], -22.5, [12.4, 10.4, 11]), cube("stripe_t", [11.3, 14, 9.9], [13.5, 15.2, 12.1], -22.5, [12.4, 10.4, 11]), cube("cream_tt", [14, 16, 9.9], [16, 19, 12.1]),
        cube("green_col", [4.6, 10.8, 4.6], [11.4, 12, 11.4]), cube("gold_bell", [7, 9.8, 2.8], [9, 11.8, 4.8]),
        # more presents in the sock
        cube("cane1", [4.4, 9, 10.8], [5.4, 19, 11.8], 22.5, [5, 10, 11.4]), cube("cane2", [4.45, 18.2, 10.85], [7.6, 19.2, 11.75], 22.5, [5, 10, 11.4]), cube("blue_gift", [6.8, 10.4, 10.8], [10.6, 14, 13.6]), cube("white_rb", [8.3, 10.3, 10.7], [9.1, 14.1, 13.7]), cube("loop", [7.2, 8, 13], [8.8, 9.2, 15]), cube("snow1", [3.8, -.4, -2.4], [8.6, .7, 2]), cube("snow2", [6.4, 19.3, 5.6], [9.6, 20.4, 9]),
        *(cube(f"drop{k}", [x, -6.6 - h, z], [x + .8, -6.2, z + .8]) for k, (x, z, h) in enumerate(((5, 0, 1.8), (9.8, 4, 2.6), (6.4, 9.4, 2)))),
    ], [
        ("red_*", auto("#b8323a", *CLOTH, "--pattern", "checker", "--pattern-scale", "1", "--pattern-color", "#a52c35")), ("green_*", GREEN), ("white_*", FUR), ("gold_*", GOLD), ("fur_*", pal("#f0b068,#e09a50,#c67f3a,#a4642a", "--contrast", "0.4", "--ao", "0.3", "--highlight", "0.25", "--pattern", "grain", "--pattern-scale", "2", "--pattern-color", "#cd8840")), ("stripe*", auto("#b5652a", "--contrast", "0.3")), ("cream_*", pal("#fffaf0,#f7ead4,#e6d1b2")), ("pink_*", PINK), ("dark_*", ["--color", "#33241c"]), ("eye_*", pal("#b8f0a0,#86d47c,#5cb464")), ("shine_*", SHINE), ("hair_*", SHINE),
        ("cane*", ["--color", "#f3eeea", "--pattern", "stripes", "--pattern-scale", "2", "--pattern-color", "#c8353d"]), ("blue_gift", BLUE), ("loop", LEATHER), ("snow*", FUR), ("drop*", ICE),
    ], {"slot": "balloon", "scale": 2, "lift": -12}


def gift_rocket_balloon():
    body = [c | {"name": f"{'red' if c['name'][-1] == 'x' else 'cream'}_{c['name']}"} for k, (y, h, r) in enumerate(((1, 2, 4.4), (2.9, 3, 5.4), (5.8, 4, 5.8), (9.7, 3, 5.4), (12.6, 2, 4.6))) for c in ring(f"b{k}", y, h, r)]
    return [
        *body, *ring("green_belt", 2.4, 1, 5.9), *ring("gold_belt", 12.2, .9, 5.3), *ring("red_n1", 14.5, 1.8, 4.2), *ring("red_n2", 16.2, 1.8, 3.2), *ring("red_n3", 17.9, 1.6, 2.1), cube("red_n4", [7, 19.4, 7], [9, 21, 9]), *ball("snow_pom", (8, 22, 8), 1.9, 1.5, 1.1), *ring("snow_hem", 13.8, 1.1, 5),
        # the porthole and who looks out of it
        cube("gold_p1", [5, 6.2, 1.2], [11, 11, 2.8]), cube("gold_p2", [5.8, 5.4, 1.25], [10.2, 11.8, 2.75]), cube("glass", [5.8, 6.4, .9], [10.2, 10.8, 2.4]), cube("deer_h", [6.5, 6.5, .2], [9.5, 9.7, 2]), cube("deer_e1", [5.7, 8.8, .5], [6.8, 9.6, 1.4]), cube("deer_e2", [9.2, 8.8, .5], [10.3, 9.6, 1.4]), cube("tan_s", [6.9, 6.4, -.4], [9.1, 7.8, .8]), cube("berry_n", [7.4, 7.2, -1], [8.6, 8.3, .2]), cube("dark_1", [6.9, 8.2, 0], [7.4, 9, .8]), cube("dark_2", [8.6, 8.2, 0], [9.1, 9, .8]),
        *both(cube("horn1_l", [6.5, 9.5, .6], [7, 11.8, 1.1]), cube("horn2_l", [5.6, 10.6, .62], [6.6, 11.1, 1.08]),
              cube("green_fin_l", [-1.6, -1.4, 7.2], [3.4, 4.6, 8.8], 22.5, [3, 4, 8]), cube("green_fin2_l", [-2.8, -3.4, 7.25], [0, .4, 8.75], 22.5, [3, 4, 8]), cube("gold_tip_l", [-2.9, -4.4, 7], [-.6, -3, 9], 22.5, [3, 4, 8]), cube("glass_w_l", [1.8, 6.6, 6.8], [2.8, 9.4, 9.2]), cube("gold_w_l", [2, 6, 6.2], [2.6, 10, 9.8])),
        cube("green_fb", [7.2, -1.4, 12.6], [8.8, 4.6, 17.6], 22.5, [8, 4, 13], "x"), cube("gold_fb", [7, -2.6, 15.6], [9, -1, 18], 22.5, [8, 4, 13], "x"),
        *ring("iron_noz", -.6, 1.8, 3.2), *ring("iron_noz2", -1.6, 1.2, 3.8), cube("hot1", [5.6, -4.6, 5.6], [10.4, -1.2, 10.4]), cube("hot2", [6.2, -7, 6.2], [9.8, -4.4, 9.8]), cube("hot3", [7, -9.4, 7], [9, -6.8, 9]), *(cube(f"puff{k}", [x - r, y - r, z - r], [x + r, y + r, z + r]) for k, (x, y, z, r) in enumerate(((4.6, -5.4, 8, 1.6), (11.2, -6.4, 9, 1.8), (8, -8.4, 5, 1.4), (7, -8.6, 10, 1.6)))),
        # presents strapped on
        cube("blue_gift", [9.6, 8, 11.6], [13.4, 11.6, 15.2]), cube("white_r1", [11.1, 7.9, 11.5], [11.9, 11.7, 15.3]), cube("white_r2", [9.5, 7.95, 13], [13.5, 11.65, 13.8]), cube("violet_gift", [3, 5.6, 12], [7, 9.2, 15.4]), cube("gold_r1", [4.6, 5.5, 11.9], [5.4, 9.3, 15.5]), cube("gold_r2", [2.9, 5.55, 13.3], [7.1, 9.25, 14.1]), cube("gold_bow", [4, 9.2, 12.9], [6, 10.2, 14.5]), cube("white_bow", [10.6, 11.6, 12.6], [12.4, 12.6, 14.2]),
        cube("snow1", [9.8, 16, 5.4], [11.2, 17, 9.4]),
    ], [
        ("cream_*", CREAM), ("red_*", auto("#c2343c", "--contrast", "0.3", "--ao", "0.3", "--highlight", "0.4")), ("green_*", auto("#3c8a4a", "--contrast", "0.3", "--ao", "0.3", "--highlight", "0.4")), ("gold_*", GOLD), ("snow*", FUR), ("glass*", pal("#d4f1fb,#9fd8f0,#6cb8e0", "--highlight", "0.6")), ("deer_*", auto("#a87246", "--contrast", "0.35")), ("tan_s", CREAM), ("berry_n", BERRY), ("dark_*", DARK), ("horn*", auto("#6b4a35")), ("iron_*", IRON), ("hot*", pal("#fff6b8,#ffd055,#ff9436")), ("puff*", FUR), ("blue_*", BLUE), ("white_*", FUR), ("violet_*", auto("#7a5ab8", *CLOTH)),
    ], {"slot": "balloon", "scale": 2, "lift": -12, "glow": {"hot*": 14}}


ITEMS = [bingsu_hat, retro_tv_head, capybara_hat, frost_knight_helm, vending_machine_pack, dragon_egg_pack, cloud_sheep_balloon, penguin_ufo_balloon, stocking_cat_balloon, gift_rocket_balloon]

if __name__ == "__main__":
    for it in ITEMS:
        if len(sys.argv) < 2 or it.__name__ in sys.argv[1:]: build(it)
