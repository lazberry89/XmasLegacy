"""Seventh batch of cosmetics. Same rules and coordinates as build.py, which does the work.
Usage: python winter_set6.py [id ...]"""
import math, sys

from build import BERRY, CLOTH, FUR, GOLD, ICE, LEAF, auto, build, cube, pal, straps
from winter_set import LEATHER, RED, ball
from winter_set2 import DARK, PINK, SHINE, both
from winter_set3 import burn
from winter_set4 import BLUE, CANE, GREEN, IRON, LAMP
from winter_set5 import OAK, STONE, ring

CREAM = pal("#fffaf0,#f3ead8,#e2d4bc", "--contrast", "0.3", "--ao", "0.25")
HORSE = """......g......
.ww...g......
wwwm..g......
wwwwm.g......
w.wwwrrr..m..
...wwyyywwwm.
...wwwwwwww.m
...wwwwwwww.m
...w.w..w.w..
..w..w..w..w.
......g......
......g......""".split("\n")
COAT = {"w": (255, 252, 246), "m": (226, 150, 84), "r": (206, 48, 60), "y": (70, 120, 200), "g": (232, 186, 74)}


def trot(px, rects, i, n):
    """One horse per side walks round the corner to the next side, bobbing on its pole. The bulbs chase each other."""
    for name, faces in rects.items():
        for f, (x0, y0, x1, y1) in faces.items():
            if name.startswith("anim_bulb"):
                px[y0:y1, x0:x1] = (255, 236, 150, 255) if (int(name[9:]) + i // 5) % 2 else (214, 120, 52, 255)
                continue
            px[y0:y1, x0:x1] = 0
            w, h = x1 - x0, y1 - y0
            d = {"n": ("north", "south"), "s": ("south", "north"), "w": ("west", "east"), "e": ("east", "west")}[name[-1]]
            if f not in d: continue
            assert w == n, "one texture px per frame, so the loop closes"
            bob = round(math.sin(2 * math.pi * i / n))
            for y in range(h):
                for x in range(w):
                    u = ((x if f == d[0] else w - 1 - x) + i) % w  # the far side is seen from inside, so mirrored
                    if u >= 13: continue
                    v = y + bob
                    c = HORSE[v][u] if 0 <= v < 12 else "."
                    if c in ".g": c = "g" if u == 6 and (c == "g" or v < 0 or v > 11) else "."
                    if c != ".": px[y0 + y, x0 + x] = (*COAT[c], 255)


def red_panda_hat():
    return [
        cube("rust_body", [3.4, 11, 4.6], [12.6, 16, 13.2]), cube("rust_body_x", [2.7, 11.1, 5.6], [13.3, 15, 12.2]), cube("rust_back", [4.6, 15.6, 5.4], [11.4, 17, 12]),
        cube("rust_head", [3.4, 13.4, -.8], [12.6, 20.2, 6]), cube("rust_head_x", [2.6, 14.4, .2], [13.4, 18.8, 5.2]), cube("rust_head_y", [4.6, 19.8, .2], [11.4, 21, 5]),
        cube("cream_muzzle", [5.8, 13.6, -2.4], [10.2, 16.3, -.4]), cube("cream_chin", [5, 13.1, -1.4], [11, 14.6, .2]), cube("nose", [7.1, 15.5, -2.8], [8.9, 16.7, -1.4]), cube("mouth", [7.75, 14.3, -2.6], [8.25, 15.6, -2]),
        *both(cube("cream_cheek_l", [2.3, 13.9, -1.1], [4.9, 16.7, 1]), cube("cream_cheek2_l", [1.7, 14.6, .2], [3, 16.2, 2.6]), cube("cream_brow_l", [4, 18.5, -1.1], [6.6, 19.7, 0]), cube("tear_l", [4.7, 14.2, -1.3], [5.9, 17.2, 0]),
              cube("eye_l", [4.7, 16.5, -1.45], [6.4, 18.4, -.2]), cube("shine_l", [4.9, 17.6, -1.6], [5.5, 18.2, -1]),
              cube("cream_ear_l", [1.8, 18.6, 1.6], [5.4, 22.4, 3.4], 22.5, [4.4, 19.4, 2.5]), cube("tear_ear_l", [2.6, 19.2, 1.2], [4.6, 21.5, 2], 22.5, [4.4, 19.4, 2.5]),
              cube("paw_arm_l", [2.8, 9.4, 1.2], [5.6, 13.6, 4.4]), cube("paw_hand_l", [2.6, 8.4, .6], [5.8, 10, 4]), cube("paw_leg_l", [1.6, 9.6, 9.6], [4.2, 13, 13])),
        # the ringed tail curls round the side
        cube("rust_t0", [8.6, 11.4, 12.8], [12.2, 15, 16]), cube("cream_t1", [11.8, 11.2, 12.4], [14.6, 15.2, 16.2]), cube("rust_t2", [13.2, 11, 9.8], [17, 15, 13.8]), cube("cream_t3", [13.4, 10.8, 7.8], [17.2, 14.9, 10]), cube("rust_t4", [13.3, 10.6, 5.2], [17, 14.7, 8]), cube("cream_t5", [13.5, 10.7, 3.4], [16.8, 14.4, 5.4]), cube("tear_tip", [13.9, 11, 1.6], [16.3, 13.9, 3.6]),
        cube("green_scarf", [3, 12.3, 3.6], [13, 14.2, 7]), cube("green_tail", [9.6, 9.6, 2.6], [11.6, 13.4, 4]), cube("white_s", [9.5, 10.4, 2.5], [11.7, 11.2, 4.1]),
        cube("snow1", [6.2, 20.8, 1], [9.8, 21.8, 4.2]), cube("leaf1", [7.8, 21.3, .6], [10.4, 22.2, 2], 22.5, [8, 21.6, 1.2]), cube("leaf2", [5.4, 21.3, .8], [8, 22.15, 2.2], -22.5, [7.8, 21.6, 1.2]), cube("berry", [7.2, 21.4, .4], [8.5, 22.7, 1.7]),
        cube("snow2", [5.4, 16.7, 7.6], [9.6, 17.7, 11.4]),
    ], [
        ("rust_*", pal("#d9773c,#c05f2c,#a24a22,#7f371b", "--contrast", "0.45", "--ao", "0.35", "--highlight", "0.25", "--pattern", "grain", "--pattern-scale", "2", "--pattern-color", "#a84d24")), ("cream_*", pal("#fffaf0,#f7ead4,#e6d1b2", "--contrast", "0.3", "--ao", "0.25")),
        ("tear_*", auto("#8a3d20", "--contrast", "0.3")), ("paw_*", auto("#4a2c26", "--contrast", "0.4", "--highlight", "0.2")), ("eye_*", DARK), ("nose", DARK), ("mouth", DARK), ("shine_*", SHINE),
        ("green_*", GREEN), ("white_s", FUR), ("snow*", FUR), ("leaf*", LEAF), ("berry", BERRY),
    ], {}


def carousel_hat():
    ops = [*ring("red_base", 10.6, 1.4, 7.4), *ring("gold_base", 11.8, .7, 7.1), *ring("floor", 12.3, .5, 6.6), *ring("blue_drum", 12.7, 6, 2.5), cube("gold_mir1", [7, 13.6, 5.3], [9, 17.4, 10.7]), cube("gold_mir2", [5.3, 13.6, 7], [10.7, 17.4, 9])]
    for s, a, b in (("n", [3, 12.7, 2.97], [13, 18.7, 3.03]), ("s", [3, 12.7, 12.97], [13, 18.7, 13.03]), ("w", [2.97, 12.7, 3], [3.03, 18.7, 13]), ("e", [12.97, 12.7, 3], [13.03, 18.7, 13])): ops.append(cube(f"anim_{s}", a, b))
    ops += [cube(f"cane{i}", [x - .4, 12.4, z - .4], [x + .4, 18.9, z + .4]) for i, (x, z) in enumerate(((2.7, 2.7), (13.3, 2.7), (2.7, 13.3), (13.3, 13.3)))]
    ops += [c | {"name": ("red" if c["name"][-1] == "a" else "cream" if c["name"][-1] == "x" else "red") + "_" + c["name"]} for k, (y, h, r) in enumerate(((19.5, 1.5, 7.4), (20.8, 1.5, 5.8), (22.1, 1.5, 4.2), (23.4, 1.5, 2.7))) for c in ring(f"top{k}", y, h, r)]
    ops += ring("gold_rim", 18.6, 1, 7.8)
    r, pts = 7.9, []
    for k in range(3): pts += [(5 + 3 * k, 8 - r), (5 + 3 * k, 8 + r), (8 - r, 5 + 3 * k), (8 + r, 5 + 3 * k)]
    ops += [cube(f"anim_bulb{(i // 4)}{i % 4}", [x - .45, 18.6, z - .45], [x + .45, 19.5, z + .45]) for i, (x, z) in enumerate(pts)]
    ops += [cube(f"gem{i}", [x - .6, 10.9, z - .6], [x + .6, 11.7, z + .6]) for i, (x, z) in enumerate(((8, .8), (8, 15.2), (.8, 8), (15.2, 8), (4.8, .9), (11.2, .9)))]
    return ops + [cube("gold_ball", [7, 24.7, 7], [9, 26.5, 9]), cube("gold_pole", [7.75, 26.4, 7.75], [8.25, 29.4, 8.25]), cube("blue_flag", [8.2, 27.6, 7.85], [11.2, 29.2, 8.15]), cube("snow1", [3, 20.9, 8.4], [6.6, 21.8, 12.6]), cube("snow2", [8.6, 22.2, 4.6], [11.4, 23, 7.4]), cube("snow3", [1, 10.3, 9], [3, 11.2, 13])], [
        ("red_*", auto("#c2343c", "--contrast", "0.3", "--ao", "0.3", "--highlight", "0.4")), ("cream_*", CREAM), ("gold_*", GOLD), ("floor*", OAK), ("blue_*", BLUE), ("cane*", CANE), ("gem*", auto("#4fb0e0", "--highlight", "0.7")), ("snow*", FUR), ("anim_*", SHINE),
    ], {"glow": {"anim_bulb*": 14, "anim_?": 5}, "anim": (trot, 20, 2)}


def ice_fishing_hat():
    """A penguin fishes through the ice in front of its tent."""
    ops = [*ring("ice_slab", 10.6, 1.6, 7.4), *ring("snow_low", 10.2, .8, 6.8)]
    ops += [cube("snow_p1", [1.2, 12, 5.4], [8.4, 12.7, 12.6]), cube("snow_p2", [4.2, 11.95, 11.4], [12, 12.8, 15]), cube("snow_p3", [8.4, 12, 7.6], [14.4, 12.6, 12.2]),
            cube("water", [8.2, 12.05, 1.6], [12, 12.35, 4.8]), cube("snow_r1", [7.6, 12, 1.2], [8.6, 12.9, 5.2]), cube("snow_r2", [11.6, 12, 1.4], [12.6, 12.8, 5]), cube("snow_r3", [8, 12.02, 4.4], [12.2, 12.95, 5.4]), cube("snow_r4", [8.2, 12.02, .9], [12, 12.6, 1.9])]
    L, R = (-22.5, [1.8, 12.3, 10]), (22.5, [8, 12.3, 10])
    ops += [cube("red_tent_l", [1.4, 12.2, 5.8], [2.2, 20.4, 13.2], *L), cube("red_tent_r", [7.6, 12.2, 5.85], [8.4, 20.4, 13.15], *R), cube("cream_e_l", [1.25, 12.2, 5.6], [2.35, 20.5, 6.4], *L), cube("cream_e_r", [7.45, 12.2, 5.65], [8.55, 20.45, 6.45], *R),
            *(cube(f"red_fill{i}", [2 + i * .72, 12.3 + i * 1.7, 6.6], [7.8 - i * .72, 14.1 + i * 1.7, 12.8]) for i in range(4)), cube("lit_door", [3.7, 12.6, 6.3], [6.1, 15.2, 7]), cube("lit_door2", [4.3, 15.1, 6.32], [5.5, 16.5, 7]), cube("oak_pole", [4.65, 18.8, 5.4], [5.15, 21.4, 5.9]), cube("blue_flag", [5.1, 20, 5.5], [7.2, 21.3, 5.8]),
            cube("snow_t1", [4, 19.3, 8], [5.8, 20.6, 12.2]), cube("snow_t2", [1.9, 16, 9.4], [3.6, 17.2, 12.4])]
    ops += [cube("oak_crate", [9.4, 12.4, 8.6], [13.4, 14, 12.2]), cube("navy_body", [9.6, 13.8, 8.4], [13.2, 17.4, 12]), cube("white_belly", [10, 13.9, 7.9], [12.8, 17, 8.8]), cube("navy_head", [9.5, 17.2, 8], [13.3, 20.6, 11.8]), cube("white_f1", [9.9, 17.7, 7.6], [11.3, 19.5, 8.4]), cube("white_f2", [11.5, 17.7, 7.6], [12.9, 19.5, 8.4]), cube("white_f3", [10.8, 17.4, 7.55], [12, 18.6, 8.35]),
            cube("eye1", [10.4, 18.6, 7.4], [11, 19.3, 8]), cube("eye2", [11.8, 18.6, 7.4], [12.4, 19.3, 8]), cube("orange_beak", [10.8, 17.9, 6.6], [12, 18.6, 7.8]), cube("orange_foot1", [9.8, 13.2, 6.8], [11.1, 13.9, 8.8]), cube("orange_foot2", [11.7, 13.2, 6.8], [13, 13.9, 8.8]),
            cube("red_scarf", [9.4, 16.6, 7.8], [13.4, 17.6, 12.1]), cube("red_tail", [12.2, 14.4, 7.5], [13.2, 17, 8.2]), cube("green_hat", [9.3, 20, 7.8], [13.5, 21.2, 12]), cube("green_hat2", [9.9, 21, 8.4], [12.9, 22.4, 11.4]), cube("white_pom", [10.7, 22.2, 9.2], [12.1, 23.6, 10.6]), cube("white_hem", [9.2, 19.8, 7.7], [13.6, 20.6, 12.1]),
            cube("navy_arm1", [8.8, 14.6, 7], [9.9, 16, 10.6], 22.5, [9.4, 15.4, 10], "x"), cube("navy_arm2", [12.9, 14.4, 9], [14, 16.8, 11]),
            cube("oak_rod", [9.1, 15.2, .8], [9.6, 15.7, 8.6], 22.5, [9.4, 15.4, 8.4], "x"), cube("line", [9.28, 12.4, 1.5], [9.42, 18.2, 1.64]), cube("red_float", [9, 12.3, 1.9 - .7], [9.7, 13.1, 1.9]),
            cube("iron_bucket", [13, 12.2, 4.8], [15.2, 14.4, 7]), cube("iron_rim", [12.8, 14.2, 4.6], [15.4, 14.8, 7.2]), cube("fish1", [13.4, 14, 5.2], [14.2, 16.6, 6.2], 22.5, [13.8, 14.4, 5.7]), cube("fish1t", [13.1, 16.4, 5.1], [14.5, 17.4, 6.3], 22.5, [13.8, 14.4, 5.7]), cube("fish2", [14, 14, 5.8], [14.7, 16, 6.7], -22.5, [14.3, 14.4, 6.2]), cube("fish2t", [13.8, 15.8, 5.7], [14.9, 16.7, 6.8], -22.5, [14.3, 14.4, 6.2]),
            cube("oak_post", [2.8, 12, 2.6], [3.4, 17, 3.2]), cube("oak_bar", [2.8, 16.4, 1], [3.4, 17, 3.2]), cube("iron_l1", [2.5, 15.8, .5], [3.7, 16.4, 1.7]), cube("lit_lamp", [2.6, 14.4, .6], [3.6, 15.9, 1.6]), cube("iron_l2", [2.5, 14, .5], [3.7, 14.5, 1.7]), cube("snow_post", [2.2, 12, 2], [4.4, 13, 4])]
    ops += [cube(f"ice_d{i}", [x - .4, 10.4 - h, z - .4], [x + .4, 10.8, z + .4]) for i, (x, z, h) in enumerate(((5, 1.4, 1.8), (1.6, 6, 2.4), (14.4, 9.6, 2.2), (14.2, 5.4, 1.4), (6.6, 14.4, 2), (10.6, 14.6, 2.6)))]
    return ops, [
        ("ice_*", ICE), ("snow_*", FUR), ("water", pal("#3f7fb8,#2d639c,#214c80", "--contrast", "0.5")), ("red_*", RED), ("cream_*", CREAM), ("lit_*", LAMP), ("oak_*", OAK), ("blue_*", BLUE), ("navy_*", auto("#37496a", *CLOTH)), ("white_*", FUR), ("eye*", DARK), ("orange_*", auto("#ee9a34")), ("green_*", GREEN), ("line", SHINE), ("iron_*", IRON), ("fish*", auto("#7fb2d2", "--highlight", "0.5")),
    ], {"glow": {"lit_*": 14}}


def mammoth_hat():
    hair = [cube(f"dark_h{i}_l", [2 - i % 2 * .3, 9.6 + i % 3 * .7, 5 + i * 1.5], [3.2, 12.6, 6.3 + i * 1.5]) for i in range(5)]
    return [
        cube("wool_body", [3.2, 11.2, 4.8], [12.8, 18, 13.2]), cube("wool_body_x", [2.3, 11.6, 5.6], [13.7, 17, 12.4]), cube("wool_hump", [4.6, 17.6, 5.4], [11.4, 19.4, 10.6]), cube("wool_rump", [4.4, 11.8, 12.6], [11.6, 16.6, 14.6]),
        cube("wool_head", [3.8, 13.6, -.6], [12.2, 20.6, 6.2]), cube("wool_head_x", [3, 14.4, .4], [13, 19.6, 5.4]), cube("wool_dome", [5, 20.2, .4], [11, 22.6, 5.4]),
        cube("dark_tuft", [5.8, 22.2, .8], [10.2, 23.8, 4.6]), cube("dark_fr1", [4.6, 19.4, -1.2], [6.8, 21.2, .6]), cube("dark_fr2", [6.6, 18.8, -1.3], [9.4, 21.4, .6]), cube("dark_fr3", [9.2, 19.5, -1.2], [11.4, 21.2, .6]), cube("dark_t2", [7, 23.4, 1.6], [9, 24.8, 3.6]),
        cube("skin_t1", [6.5, 13.2, -2.2], [9.5, 17.8, 0]), cube("skin_t2", [6.7, 11.4, -3.6], [9.3, 14.2, -1.2]), cube("skin_t3", [6.9, 10.8, -5.4], [9.1, 12.8, -3]), cube("skin_t4", [7, 11.4, -6.4], [9, 14.6, -4.6]), cube("pink_tip", [7.3, 14.3, -6.2], [8.7, 15, -4.8]), *(cube(f"line{i}", [6.45, 14.2 + i * 1.3, -2.3], [9.55, 14.55 + i * 1.3, -.4]) for i in range(2)),
        *both(cube("tusk1_l", [4.5, 12.6, -1.8], [5.9, 15.2, 0]), cube("tusk2_l", [4.2, 11.8, -4], [5.6, 13.3, -1.2]), cube("tusk3_l", [4.3, 12.4, -5.2], [5.5, 14.8, -3.8]), cube("tusk4_l", [4.6, 14.4, -5], [5.4, 16, -4.2]),
              cube("eye_l", [4.2, 16.6, -1], [5.9, 18.6, .2]), cube("shine_l", [4.4, 17.7, -1.15], [5, 18.3, 0]), cube("pink_b_l", [3.3, 15.2, -.8], [4.5, 16.1, .3]),
              cube("wool_ear_l", [.2, 14.2, 2.6], [3.4, 19, 4.2], 22.5, [3.2, 18, 3.4]), cube("pink_ear_l", [.8, 14.9, 2.2], [2.9, 18.2, 2.9], 22.5, [3.2, 18, 3.4]),
              cube("wool_leg_l", [2.4, 8.6, 1.8], [5.4, 13.4, 5]), cube("claw1_l", [2.7, 8.5, 1.5], [3.7, 9.3, 2.1]), cube("claw2_l", [4.1, 8.5, 1.5], [5.1, 9.3, 2.1]), cube("wool_hind_l", [2.2, 8.8, 10.4], [4.6, 13, 13.8]), *hair),
        cube("dark_tail", [7.4, 12.6, 14.2], [8.6, 16, 15.4], -22.5, [8, 15.8, 14.8], "x"),
        # a festive saddle cloth
        cube("red_cloth", [2.1, 13.4, 7.2], [13.9, 17.6, 10.8]), cube("red_cloth_t", [4.4, 17.4, 7.15], [11.6, 19.8, 10.75]), cube("gold_tr", [2, 13, 7], [14, 13.8, 11]), cube("gold_tr2_l", [4.3, 18.6, 7], [4.9, 19.4, 11]), cube("blue_gift", [6, 19.6, 7.4], [10, 22.4, 10.6]), cube("white_rb", [7.6, 19.55, 7.3], [8.4, 22.5, 10.7]), cube("white_bow1", [6.4, 22.3, 8.4], [8, 23.5, 9.6], -22.5, [8, 22.6, 9]), cube("white_bow2", [8, 22.3, 8.4], [9.6, 23.5, 9.6], 22.5, [8, 22.6, 9]),
        cube("snow1", [4.6, 16.3, 11.8], [9, 17.4, 14.2]),
    ], [
        ("wool_*", pal("#a8744c,#8e5d3b,#734830,#553324", "--contrast", "0.5", "--ao", "0.4", "--highlight", "0.25", "--pattern", "stripes-v", "--pattern-scale", "3", "--pattern-color", "#7f5136")), ("dark_*", pal("#7a4c31,#613a26,#4a2b1d", "--contrast", "0.5", "--highlight", "0.2")), ("skin_*", pal("#d3a782,#bd8e69,#9c7050", "--contrast", "0.35", "--ao", "0.3")), ("line*", auto("#805539")), ("pink_*", PINK),
        ("tusk*", pal("#fffdf0,#f5ecd2,#dfd2b0", "--highlight", "0.3")), ("claw*", pal("#f5ecd2,#dfd2b0")), ("eye_*", DARK), ("shine_*", SHINE), ("red_*", RED), ("gold_*", GOLD), ("blue_*", BLUE), ("white_*", FUR), ("snow1", FUR),
    ], {}


def fireplace_pack():
    def sock(n, x, w=1.5):
        return [cube(f"{n}_leg", [x, .6, 13.2], [x + w, 4.2, 14.8]), cube(f"{n}_foot", [x, -.6, 13.2], [x + w, 1.2, 16.2]), cube(f"white_{n}", [x - .25, 3.8, 13], [x + w + .25, 5, 15.1])]
    return [
        cube("stone_base", [.8, -8.6, 5.6], [15.2, -7, 15.6]), cube("brick_l", [1.8, -7.1, 5.8], [5, 5, 13]), cube("brick_r", [11, -7.1, 5.8], [14.2, 5, 13]), cube("brick_top", [4.9, 1.6, 5.85], [11.1, 5, 12.95]), cube("soot", [4.8, -7.05, 5.9], [11.2, 1.7, 8.4]),
        cube("stone_a1", [4.6, .9, 12.5], [6.6, 2.5, 13.4]), cube("stone_a2", [9.4, .9, 12.5], [11.4, 2.5, 13.4]), cube("stone_key", [6.8, 1.3, 12.5], [9.2, 3.3, 13.6]),
        cube("log1", [5.2, -6.6, 10], [10.8, -5.2, 11.4]), cube("log2", [5.4, -6.7, 11.8], [10.6, -5.4, 13.1]), cube("log3", [5.6, -5.4, 10.8], [10.4, -4.2, 12], 22.5, [8, -4.8, 11.4]), cube("hot", [5.2, -7, 9.4], [10.8, -6.4, 13]),
        cube("anim_a_s", [5, -5.6, 10.6], [11, 1, 10.66]), cube("anim_b_s", [5.5, -5.4, 12.5], [10.5, -.4, 12.56]), cube("iron_g1", [5.4, -6.9, 13.3], [5.9, -4.6, 13.8]), cube("iron_g2", [10.1, -6.9, 13.3], [10.6, -4.6, 13.8]), cube("iron_g3", [5, -5.6, 13.35], [11, -5.1, 13.75]),
        cube("oak_mantel", [.8, 4.8, 5.65], [15.2, 6.4, 14.8]), cube("oak_mantel2", [1.4, 4.2, 5.75], [14.6, 5, 13.8]), cube("brick_ch", [3.8, 6.3, 5.8], [12.2, 14.4, 10.4]), cube("stone_cap", [3.2, 14.2, 5.7], [12.8, 15.4, 11]), cube("snow_cap", [3.6, 15.2, 6], [12.2, 16.4, 10.6]), cube("snow_b", [1, -7.2, 13.4], [4.4, -6.3, 15.4]),
        # garland with fairy lights
        *(cube(f"leaf{i}", [1.2 + i * 1.75, 5.6 - abs(i - 3.5) % 2 * .6, 14.3], [3.1 + i * 1.75, 7 - abs(i - 3.5) % 2 * .6, 15.6], 22.5 * (-1) ** i, [2.1 + i * 1.75, 6, 15]) for i in range(8)), *(cube(f"{'lit' if i % 2 else 'berry'}_g{i}", [2.6 + i * 1.75, 5.5, 15.2], [3.4 + i * 1.75, 6.3, 16]) for i in range(6)),
        *sock("red", 2.6), *sock("green", 11.9),
        # a wreath on the chimney
        *(cube(f"leaf_w{j}", [8 + 2.4 * math.cos(j * math.pi / 4) - .85, 10.6 + 2.4 * math.sin(j * math.pi / 4) - .85, 10.2 - j * .04], [8 + 2.4 * math.cos(j * math.pi / 4) + .85, 10.6 + 2.4 * math.sin(j * math.pi / 4) + .85, 11.2 + j * .04]) for j in range(8)), cube("red_bow1", [5.9, 7.4, 10.8], [8, 8.9, 11.8], 22.5, [8, 8.2, 11.3]), cube("red_bow2", [8, 7.4, 10.8], [10.1, 8.9, 11.8], -22.5, [8, 8.2, 11.3]), cube("gold_bell", [7.3, 7.2, 10.9], [8.7, 8.6, 12.1]), cube("berry_w1", [6, 11.9, 10.9], [6.9, 12.8, 11.8]), cube("berry_w2", [9.3, 12, 10.9], [10.2, 12.9, 11.8]),
        # on the mantel
        cube("cream_c1", [1.8, 6.3, 10.6], [3, 9, 11.8]), cube("lit_c1", [2.15, 9, 10.95], [2.65, 10.2, 11.45]), cube("cream_c2", [3, 6.3, 12], [4, 8, 13]), cube("lit_c2", [3.3, 8, 12.3], [3.7, 9, 12.7]), cube("blue_gift", [11.8, 6.3, 11], [14.4, 8.6, 13.6]), cube("white_rb", [12.8, 6.25, 10.9], [13.4, 8.7, 13.7]), cube("gold_bow", [12.4, 8.6, 11.8], [13.8, 9.3, 12.8]), *straps(),
    ], [
        ("stone_*", STONE), ("brick_*", pal("#b5523f,#9c4334,#80342b", "--contrast", "0.4", "--ao", "0.35", "--highlight", "0.25", "--pattern", "bricks", "--pattern-scale", "2", "--pattern-color", "#7c3a30")), ("soot", ["--color", "#2a1d1b"]), ("log*", OAK), ("hot", pal("#ffd27a,#ff9a3c,#f0602a", "--contrast", "0.6")), ("anim_*", SHINE), ("iron_*", IRON), ("oak_*", OAK), ("snow_*", FUR), ("leaf*", LEAF), ("lit_*", LAMP), ("berry_*", BERRY), ("red_*", RED), ("green_*", GREEN), ("blue_*", BLUE), ("white_*", FUR), ("gold_*", GOLD), ("cream_*", CREAM), ("strap_*", LEATHER),
    ], {"slot": "back", "glow": {"anim_*": 15, "lit_*": 14, "hot": 13}, "anim": (burn, 24, 2)}


def advent_house_pack():
    """An advent calendar shaped like a house: sixteen drawers, one pulled open."""
    ops, hues = [cube("oak_body", [1.8, -7.4, 5.7], [14.2, 6.2, 11.8]), cube("oak_base", [1, -8.4, 5.6], [15, -7.2, 14])], ("red", "cream", "green", "blue")
    for j in range(4):
        for i in range(4):
            x, y, c, out = 2.5 + i * 2.8, -6.8 + j * 3.2, hues[(i + j * 3) % 4], 3.6 if (i, j) == (2, 1) else 0
            ops += [cube(f"{c}_d{i}{j}", [x, y, 11.4], [x + 2.6, y + 2.9, 12.5 + out]), cube(f"gold_k{i}{j}", [x + .95, y + .4, 12.4 + out], [x + 1.65, y + 1.1, 13.1 + out])]
            if not out: ops.append(cube(f"tag_{i}{j}", [x + .7, y + 1.5, 12.4], [x + 1.9, y + 2.4, 12.7]))
    S = (8, 12.4, 9.6)
    ops += [
        cube("dark_in", [8.5, -1.2, 11.9], [10.3, -.6, 15.7]), cube("cane1", [8.6, -1.4, 13.2], [9.2, 1.8, 13.8]), cube("cane2", [8.6, 1.4, 13.22], [10.4, 2, 13.78]), cube("star_c", [9.4, -1, 14.4], [10.4, .6, 15.3]),
        cube("oak_g1", [3.2, 6, 5.75], [12.8, 7.8, 11.75]), cube("oak_g2", [4.9, 7.6, 5.8], [11.1, 9.4, 11.7]), cube("oak_g3", [6.5, 9.2, 5.85], [9.5, 11.2, 11.65]),
        cube("red_roof_l", [-2.4, 11, 5.6], [8.5, 12.4, 13.4], 45, S), cube("red_roof_r", [7.5, 10.95, 5.65], [18.4, 12.35, 13.35], -45, S), cube("snow_l", [-2, 12.2, 6], [7.4, 13.3, 13], 45, S), cube("snow_r", [8.8, 12.15, 6.3], [17.8, 13.2, 13.2], -45, S), cube("snow_top", [6.8, 12, 5.9], [9.2, 13.8, 13.1]),
        *(cube(f"snow_dr{i}", [x, y - h, 12.7], [x + .9, y + .6, 13.5]) for i, (x, y, h) in enumerate(((1.6, 5.4, 1.6), (3.6, 7.2, 1), (11.6, 7.2, 1.4), (13.4, 5.4, 1.8)))),
        *both(*(cube(f"{'lit' if k % 2 else 'berry'}_r{k}_l", [1.6 + k * 1.55, 5.9 + k * 1.55, 13.2], [2.5 + k * 1.55, 6.8 + k * 1.55, 14.1]) for k in range(4)), cube("leaf1_l", [5.2, 5.6, 12], [8, 7, 13], 22.5, [8, 6.2, 12.5]), cube("leaf2_l", [3.4, 5.3, 11.9], [5.8, 6.5, 12.9], -22.5, [5, 5.8, 12.4])),
        cube("berry_c1", [7.2, 5.6, 12.4], [8.3, 6.7, 13.5]), cube("berry_c2", [8, 6.1, 12.3], [9, 7.1, 13.3]), cube("gold_win", [6.5, 7.6, 11.5], [9.5, 10.4, 12]), cube("lit_win", [6.9, 8, 11.6], [9.1, 10, 12.2]), cube("gold_w1", [7.8, 7.7, 11.7], [8.2, 10.3, 12.35]), cube("gold_w2", [6.6, 8.8, 11.7], [9.4, 9.2, 12.3]),
        cube("brick_ch", [11.2, 9.6, 7], [13.6, 14.6, 9.4]), cube("snow_ch", [10.9, 14.2, 6.7], [13.9, 15.5, 9.7]),
        # what has come out so far
        cube("bear_b", [1.4, -7.3, 12.8], [3.6, -5, 14.4]), cube("bear_h", [1.3, -5.2, 12.7], [3.7, -3.2, 14.6]), cube("bear_e1", [1, -3.8, 13.2], [1.9, -2.8, 14]), cube("bear_e2", [3.1, -3.8, 13.2], [4, -2.8, 14]), cube("tan_m", [2, -5, 14.4], [3, -4.1, 15]), cube("dark_e1", [1.7, -4.2, 14.4], [2.1, -3.7, 14.8]), cube("dark_e2", [2.9, -4.2, 14.4], [3.3, -3.7, 14.8]), cube("green_gift", [12, -7.3, 12.6], [14.6, -5, 14.8]), cube("gold_rb", [13, -7.35, 12.5], [13.6, -4.9, 14.9]), cube("snow_b", [4.6, -7.4, 12.6], [8, -6.7, 14.2]), *straps(),
    ]
    return ops, [
        ("oak_*", OAK), ("red_d*", auto("#c2343c", "--highlight", "0.5", "--border", "1", "--border-color", "#8c2430")), ("green_d*", auto("#3c8a4a", "--highlight", "0.5", "--border", "1", "--border-color", "#286236")), ("blue_d*", auto("#4f8fcb", "--highlight", "0.5", "--border", "1", "--border-color", "#34689c")), ("cream_d*", auto("#f3e6cc", "--highlight", "0.4", "--border", "1", "--border-color", "#c9ac7c")),
        ("red_roof*", auto("#a8343a", "--contrast", "0.4", "--pattern", "bricks", "--pattern-scale", "2")), ("green_gift", GREEN), ("gold_*", GOLD), ("tag_*", CREAM), ("dark_*", DARK), ("cane*", CANE), ("star_c", pal("#fff6c2,#ffe17a,#f5c542")), ("snow_*", FUR), ("lit_*", LAMP), ("berry_*", BERRY), ("leaf*", LEAF), ("brick_*", auto("#9c4334", "--pattern", "bricks", "--pattern-scale", "2")), ("bear_*", auto("#a87246", "--contrast", "0.35")), ("tan_m", CREAM), ("strap_*", LEATHER),
    ], {"slot": "back", "glow": {"lit_*": 14}}


def husky_pack():
    """A husky pup looks out over the rim of a knapsack."""
    return [
        cube("blue_sack", [3, -7.4, 5.7], [13, 1.6, 13]), cube("blue_sack_x", [2.2, -6.6, 6.6], [13.8, .8, 12.2]), cube("blue_sack_z", [4.2, -6.8, 5.65], [11.8, .6, 14]), cube("rim", [2.4, 1, 5.6], [13.6, 2.8, 13.6]), cube("rim_x", [1.8, 1.1, 6.6], [14.2, 2.7, 12.8]),
        cube("pocket", [4.8, -6, 13.6], [11.2, -1.8, 15.2]), cube("flap", [4.5, -2.8, 13.5], [11.5, -1, 15.5]), cube("gold_clasp", [7.3, -3.4, 15.2], [8.7, -2, 15.9]), cube("paw_a", [7.2, -5.4, 15], [8.8, -4.2, 15.5]), *(cube(f"paw_b{i}", [6.6 + i * 1.05, -4.1, 15], [7.3 + i * 1.05, -3.5, 15.5]) for i in range(3)),
        *both(cube("flap_s_l", [1.2, -5.8, 7.4], [2.6, -1.4, 11.4]), cube("strap_b_l", [4.2, -.9, 13.3], [5.2, 1.8, 14.5]), cube("gold_b_l", [4, 0, 13.8], [5.4, .9, 14.8])),
        # the pup
        cube("grey_body", [4.6, 2, 6.4], [11.4, 5, 11.4]), cube("grey_head", [3.8, 4, 6.8], [12.2, 11.2, 13.2]), cube("grey_head_x", [3, 5, 7.8], [13, 10, 12.4]), cube("grey_head_y", [5, 10.8, 7.8], [11, 12.2, 12.2]),
        cube("white_chest", [5.4, 1.8, 10.8], [10.6, 4.8, 13.4]), cube("white_muzzle", [6, 4.4, 13], [10, 7, 15.4]), cube("white_jaw", [5, 3.9, 12.4], [11, 5.8, 14]), cube("white_blaze", [7.4, 8.2, 12.9], [8.6, 10.8, 13.6]), cube("nose", [7.2, 6.2, 14.9], [8.8, 7.4, 16]), cube("tongue", [7.3, 2.9, 14.2], [8.7, 4.7, 15.6]), cube("dark_m", [6.6, 4.5, 14.9], [9.4, 4.9, 15.55]),
        *both(cube("white_cheek_l", [3.4, 4.4, 11.6], [6.2, 7.4, 13.7]), cube("white_brow_l", [5, 9, 12.7], [6.8, 10.2, 13.6]), cube("ice_eye_l", [4.8, 7, 12.8], [6.7, 9.1, 13.8]), cube("dark_p_l", [5.3, 7.2, 13.3], [6.3, 8.7, 14]), cube("shine_l", [5.2, 8.2, 13.5], [5.7, 8.8, 14.1]),
              cube("grey_ear_l", [3.6, 10.4, 8.6], [6.4, 13.2, 10.4], 22.5, [5, 10.8, 9.5]), cube("grey_ear2_l", [4.2, 13, 8.8], [5.8, 14.8, 10.2], 22.5, [5, 10.8, 9.5]), cube("pink_ear_l", [4.3, 10.8, 10.1], [5.7, 13.2, 10.8], 22.5, [5, 10.8, 9.5]),
              cube("white_paw_l", [3.4, 1.4, 12], [6.2, 3.8, 15]), cube("toe1_l", [4.1, 1.35, 14.7], [4.4, 2.6, 15.15]), cube("toe2_l", [5.1, 1.35, 14.7], [5.4, 2.6, 15.15])),
        cube("grey_tail", [12.6, 1.6, 7], [15.2, 7, 9.8], -22.5, [13.4, 2, 8.4]), cube("grey_tail2", [13, 6.4, 6.8], [15.8, 9.8, 10], 0, None), cube("white_tail", [11.9, 9.2, 7.2], [14.9, 11.6, 9.6]),
        cube("red_scarf", [4, 2.8, 6.6], [12, 4.4, 13.2]), cube("snow1", [5.8, 11.9, 8.4], [9.4, 13, 11.6]), cube("snow2", [8.4, 2.3, 6.2], [12.8, 3.4, 8.2]), cube("drop1", [3.2, -1.4, 13], [4, .9, 13.8]), cube("drop2", [11.9, -2, 13], [12.6, .9, 13.7]), *straps(),
    ], [
        ("blue_*", auto("#3f5f8e", *CLOTH, "--pattern", "grain", "--pattern-scale", "2")), ("rim*", pal("#f3e7d3,#e3d0b2,#cfb693", "--contrast", "0.45", "--highlight", "0.2")), ("pocket", auto("#34507a", *CLOTH)), ("flap*", LEATHER), ("paw_*", CREAM), ("gold_*", GOLD), ("grey_*", pal("#8d97a8,#737e91,#5a6478,#434b5e", "--contrast", "0.45", "--ao", "0.35", "--highlight", "0.25", "--pattern", "grain", "--pattern-scale", "2", "--pattern-color", "#667085")),
        ("white_*", FUR), ("nose", DARK), ("dark_*", DARK), ("toe*", ["--color", "#b8c2d0"]), ("tongue", PINK), ("pink_*", PINK), ("ice_*", pal("#a8ecff,#63c8f2,#3f9fdc")), ("shine_*", SHINE), ("red_scarf", RED), ("snow*", FUR), ("drop*", ICE), ("strap_*", LEATHER),
    ], {"slot": "back"}


def orca_balloon():
    T = (22.5, [8, 5, 12], "x")
    return [
        cube("black_core", [3.2, 2.4, -.2], [12.8, 10.8, 12.4]), cube("black_x", [2.4, 3.6, 1.4], [13.6, 9.6, 11.4]), cube("black_y", [4.4, 10.6, 1], [11.6, 12.2, 11.6]), cube("black_z", [4.2, 4.6, -1.6], [11.8, 9.8, 1]), cube("black_top", [4.4, 10, -1], [11.6, 11.6, 2]), cube("white_belly", [4, 1.4, .4], [12, 3.4, 12]), cube("white_jaw", [4.2, 2.2, -2], [11.8, 5.4, 1]), cube("white_jaw2", [3, 2.2, -.6], [13, 4.8, 2.6]), cube("white_side1", [2.2, 2.6, 2], [3.6, 4.6, 10.6]), cube("white_side2", [12.4, 2.6, 2], [13.8, 4.6, 10.6]),
        cube("black_t1", [5, 3.4, 11.6], [11, 9.2, 16.6], *T), cube("white_t1", [5.4, 2.6, 11.4], [10.6, 4, 15.8], *T), cube("black_t2", [6.2, 4.4, 16.2], [9.8, 8, 20.4], *T), cube("black_n", [7.2, 5, 20], [8.8, 7.2, 22.4], *T),
        *both(cube("black_fl1_l", [2.6, 5.4, 20.6], [7.4, 6.8, 23.4], 22.5, [7.2, 6, 21], "y"), cube("black_fl2_l", [.4, 5.5, 21.2], [3, 6.7, 23], 22.5, [7.2, 6, 21], "y"),
              cube("white_patch_l", [2.15, 7.9, 1.8], [3, 9.6, 5.6]), cube("white_patch2_l", [2.1, 7.5, 2.6], [3, 8.8, 4.8]), cube("blue_ring_l", [3.9, 5.6, -1.9], [6.3, 8.5, .4]), cube("eye_l", [4.2, 5.8, -2.05], [6, 8.2, .4]), cube("shine_l", [4.4, 7.1, -2.2], [5.1, 7.9, -1]), cube("pink_l", [4.3, 4.3, -2.2], [5.5, 5.2, -1]),
              cube("black_flip_l", [-1.6, 1.4, 4.2], [3.2, 2.8, 8.2], 22.5, [3, 2.4, 6]), cube("black_flip2_l", [-3.4, 1.5, 5], [-1.2, 2.7, 8], 22.5, [3, 2.4, 6])),
        cube("mouth1", [6.4, 4.5, -2.2], [9.6, 5, -1.4]), cube("mouth2", [5.8, 4.8, -2.15], [6.5, 5.5, -1.4]), cube("mouth3", [9.5, 4.8, -2.15], [10.2, 5.5, -1.4]),
        cube("black_fin1", [7.2, 11.6, 7.6], [8.8, 15, 11.4], 22.5, [8, 12, 9.5], "x"), cube("black_fin2", [7.3, 14.6, 8.4], [8.7, 17.6, 11], 22.5, [8, 12, 9.5], "x"), cube("grey_sad", [5.4, 11.8, 9.8], [10.6, 12.6, 12]),
        # a penguin chick rides along
        cube("navy_b", [6, 12, 2.6], [10, 15.6, 6.4]), cube("white_b", [6.5, 12.2, 2.1], [9.5, 15.2, 3.2]), cube("navy_h", [5.8, 15.4, 2.2], [10.2, 19.2, 6.4]), cube("white_h1", [6.2, 16, 1.8], [7.8, 18.1, 2.8]), cube("white_h2", [8.2, 16, 1.8], [9.8, 18.1, 2.8]), cube("eye1", [6.8, 17, 1.6], [7.4, 17.7, 2.4]), cube("eye2", [8.6, 17, 1.6], [9.2, 17.7, 2.4]), cube("orange_bk", [7.4, 16, .8], [8.6, 16.8, 2.2]), cube("orange_f1", [5.4, 11.9, 1.6], [7, 12.7, 3.6]), cube("orange_f2", [9, 11.9, 1.6], [10.6, 12.7, 3.6]),
        cube("navy_w1", [4.2, 13.6, 3.6], [6.2, 14.8, 5.6], -22.5, [6, 14.6, 4.6]), cube("navy_w2", [9.8, 13.6, 3.6], [11.8, 14.8, 5.6], 22.5, [10, 14.6, 4.6]), cube("red_scarf", [5.7, 14.8, 2], [10.3, 16, 6.6]), cube("red_tail", [8.8, 14.4, 6.2], [10, 15.6, 9.4], 22.5, [9.4, 15, 6.4], "x"), cube("red_cap", [5.6, 18.8, 2], [10.4, 20, 6.6]), cube("red_cap2", [6.4, 19.8, 2.8], [9.6, 21.4, 5.8]), cube("white_pom", [7.2, 21.2, 3.6], [8.8, 22.8, 5.2]), cube("white_hem", [5.5, 18.5, 1.9], [10.5, 19.4, 6.7]),
    ], [
        ("black_*", pal("#465069,#333c53,#252c40,#1b2030", "--contrast", "0.4", "--ao", "0.3", "--highlight", "0.45")), ("white_*", FUR), ("grey_*", auto("#8f9bb0")), ("blue_ring*", pal("#8fb4dc,#6f97c6")), ("eye*", ["--color", "#0f131d"]), ("shine_*", SHINE), ("pink_*", PINK), ("mouth*", ["--color", "#4a5468"]), ("navy_*", auto("#4a6490", *CLOTH)), ("orange_*", auto("#ee9a34")), ("red_*", RED),
    ], {"slot": "balloon", "scale": 2, "lift": -12}


def sea_angel_balloon():
    """Clione, the little sea angel of the drift ice."""
    W = (-22.5, [5, 9, 8])
    halo = [(8 + 4 * math.cos(k * math.pi / 4), 8 + 4 * math.sin(k * math.pi / 4)) for k in range(8)]
    return [
        *ball("jelly_head", (8, 13, 7.6), 5, 4, 3), cube("jelly_body", [4.6, 2.6, 4.6], [11.4, 9.4, 10.8]), cube("jelly_body_x", [4, 3.8, 5.6], [12, 8.4, 9.8]), cube("jelly_b2", [5.4, -1, 5.2], [10.6, 3, 10.2]), cube("jelly_b3", [6.2, -4, 6], [9.8, -.6, 9.6]), cube("jelly_b4", [7, -6.6, 6.8], [9, -3.8, 8.8]),
        # the red heart that shows through
        cube("core_1", [6, 5.4, 4.2], [7.9, 8.2, 5.2]), cube("core_2", [8.1, 5.4, 4.2], [10, 8.2, 5.2]), cube("core_3", [6.5, 4.2, 4.18], [9.5, 7.4, 5.1]), cube("core_4", [7.2, 3.2, 4.15], [8.8, 5, 5.1]), cube("shine_h", [6.4, 7, 4], [7.2, 7.8, 4.6]),
        *both(cube("wing1_l", [-.4, 6.4, 7], [5, 10.6, 8.2], *W), cube("wing2_l", [-4.6, 5.8, 7.1], [0, 10.2, 8.1], *W), cube("wing3_l", [-7.4, 6.4, 7.2], [-4.2, 9.4, 8], *W), cube("wing4_l", [-5.6, 4.6, 7.25], [-2, 6.2, 7.95], *W), cube("edge1_l", [-7.2, 9.2, 6.9], [.4, 10.3, 8.3], *W), cube("core_v_l", [-3.6, 7.6, 6.8], [4.6, 8.3, 8.4], *W),
              cube("horn_l", [4.6, 17, 6.8], [6.2, 20, 8.4], 22.5, [5.6, 17, 7.6]), cube("core_tip_l", [4.8, 19.8, 7], [6, 21, 8.2], 22.5, [5.6, 17, 7.6]),
              cube("eye_l", [4.6, 12, 2.2], [6.8, 14.8, 4.2]), cube("shine_l", [4.9, 13.7, 2], [5.7, 14.5, 3.6]), cube("shine2_l", [6, 12.3, 2.05], [6.5, 12.8, 3.6]), cube("pink_l", [4, 10.7, 2.3], [5.6, 11.7, 4.2])),
        cube("mouth", [7.4, 11.4, 2.2], [8.6, 12.1, 3.4]),
        *(cube(f"gold_h{k}", [x - 1.1, 21.4, z - 1.1], [x + 1.1, 22.4, z + 1.1]) for k, (x, z) in enumerate(halo)),
        # bubbles and ice
        *(cube(f"ice_b{i}", [x - r, y - r, z - r], [x + r, y + r, z + r], 45 * (i % 2), [x, y, z]) for i, (x, y, z, r) in enumerate(((1.4, 1.6, 5, .9), (14.8, 2.4, 10, 1.1), (13.2, -2.4, 6, .7), (3, -3.4, 9, .8), (15.4, 17, 7, .8), (.6, 18, 9, .6)))),
    ], [
        ("jelly_*", pal("#e2f7ff,#bfe8fb,#97d2f2,#72b6e4", "--contrast", "0.3", "--ao", "0.25", "--highlight", "0.5")), ("core_*", pal("#ffb08a,#fb8674,#ee6a70", "--contrast", "0.25", "--highlight", "0.3")), ("wing*", pal("#f0fbff,#cfeefd,#a9dbf6", "--highlight", "0.5")), ("edge*", pal("#b4b8f6,#9aa4ee,#8291e0")), ("horn_*", pal("#e2f7ff,#bfe8fb,#97d2f2")), ("eye_*", ["--color", "#24305a"]), ("shine*", SHINE), ("pink_*", PINK), ("mouth", ["--color", "#c2607a"]), ("gold_*", pal("#fff6c2,#ffe17a,#f5c542")), ("ice_*", ICE),
    ], {"slot": "balloon", "scale": 2, "lift": -12, "glow": {"gold_*": 9}}


def sleepy_star_balloon():
    def star(n, R, d):  # one box per px row and run of a five-pointed star
        pts = [(8 + (R if k % 2 == 0 else R * .56) * math.sin(k * math.pi / 5), 8.4 + (R if k % 2 == 0 else R * .56) * math.cos(k * math.pi / 5)) for k in range(10)]
        out, y = [], 8.4 - R
        while y < 8.4 + R:
            xs = sorted(a[0] + (y + .5 - a[1]) / (b[1] - a[1]) * (b[0] - a[0]) for a, b in zip(pts, pts[1:] + pts[:1]) if (a[1] <= y + .5) != (b[1] <= y + .5))
            out += [cube(f"star_{n}{len(out)}_{j}", [round(l * 2) / 2 - .25, y, 8 - d], [round(r * 2) / 2 + .25, y + 1, 8 + d]) for j, (l, r) in enumerate(zip(xs[::2], xs[1::2]))]
            y += 1
        return out
    C = (-22.5, [8, 16.4, 8])
    return [
        *star("a", 11, 2.2), *star("b", 8.5, 3.2), *star("c", 6, 4),
        *both(cube("lash1_l", [4.5, 9.4, 3.6], [6.9, 9.95, 4.3]), cube("lash2_l", [4, 9.9, 3.65], [4.7, 10.5, 4.3]), cube("lash3_l", [6.7, 9.9, 3.65], [7.2, 10.4, 4.3]), cube("pink_l", [3.9, 7.8, 3.7], [5.5, 8.9, 4.5])),
        cube("mouth", [7.3, 7.6, 3.6], [8.7, 8.6, 4.4]), cube("bubble", [8.4, 6.4, 2.2], [10.4, 8.4, 4.2]), cube("shine_b", [8.7, 7.6, 2], [9.3, 8.1, 2.8]),
        # nightcap
        cube("white_hem", [5.2, 14.8, 4.8], [10.8, 16.8, 11.2], *C), cube("white_hem_x", [4.7, 15.1, 5.6], [11.3, 16.5, 10.4], *C), cube("blue_c1", [5.7, 16.6, 5.4], [10.5, 19.4, 10.6], *C), cube("blue_c2", [6, 19.2, 5.8], [11, 21.6, 10.2], -45, [9, 19.4, 8]), cube("blue_c3", [11.2, 18.8, 6.4], [14.2, 21.6, 9.6]), cube("blue_c4", [13, 15.4, 6.8], [15.2, 20, 9.2]), *ball("white_pom", (14.1, 14.2, 8), 2, 1.6, 1.2), cube("gold_s1", [6.4, 17.4, 4.9], [7.4, 18.4, 5.5], 45, [6.9, 17.9, 5.2]), cube("gold_s2", [9, 18.2, 4.9], [9.8, 19, 5.5], 45, [9.4, 18.6, 5.2]),
        # on a cloud
        cube("cloud1", [1, -5.6, 4], [15, -2.4, 12]), cube("cloud2", [-2, -5.2, 5.2], [3, -1.4, 10.8]), cube("cloud3", [12.4, -5.2, 5], [18, -1, 11]), cube("cloud4", [3.6, -6.4, 3], [11, -3.4, 13]), cube("cloud5", [8.6, -4.4, 2.4], [13, -2, 6]), cube("cloud6", [3, -4.6, 10], [8, -1.6, 13.4]),
        cube("tiny1", [1, 17, 7.4], [2.6, 18.6, 8.6], 45, [1.8, 17.8, 8]), cube("tiny2", [15.6, 4.6, 7.5], [16.8, 5.8, 8.5], 45, [16.2, 5.2, 8]), cube("string1", [4.4, -8.6, 7.9], [4.6, -6, 8.1]), cube("tiny3", [3.8, -10, 7.5], [5.2, -8.6, 8.5], 45, [4.5, -9.3, 8]), cube("string2", [11, -9.8, 7.9], [11.2, -5.4, 8.1]), cube("tiny4", [10.4, -11.2, 7.5], [11.8, -9.8, 8.5], 45, [11.1, -10.5, 8]),
    ], [
        ("star_*", pal("#ffe078,#fcd664,#f8cc56", "--contrast", "0.1", "--ao", "0", "--highlight", "0", "--gradient", "0")), ("lash*", ["--color", "#7a4a2a"]), ("pink_*", auto("#f59a7c")), ("mouth", ["--color", "#a8483c"]), ("bubble", pal("#e8f8ff,#c4e8f8,#a0d4ee")), ("shine_b", SHINE), ("white_*", FUR), ("blue_*", auto("#4a68b8", *CLOTH)), ("gold_*", pal("#fff6c2,#ffe17a")), ("cloud*", FUR), ("tiny*", pal("#fff6c2,#ffe17a,#f5c542")), ("string*", SHINE),
    ], {"slot": "balloon", "scale": 2, "lift": -12, "glow": {"tiny*": 12, "gold_*": 8}}


ITEMS = [red_panda_hat, carousel_hat, ice_fishing_hat, mammoth_hat, fireplace_pack, advent_house_pack, husky_pack, orca_balloon, sea_angel_balloon, sleepy_star_balloon]

if __name__ == "__main__":
    for it in ITEMS:
        if len(sys.argv) < 2 or it.__name__ in sys.argv[1:]: build(it)
