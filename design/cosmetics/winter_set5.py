"""Sixth batch of cosmetics. Same rules and coordinates as build.py, which does the work.
Usage: python winter_set5.py [id ...]"""
import math, sys

from build import BERRY, CLOTH, FUR, GOLD, ICE, LEAF, auto, build, cube, pal, straps
from winter_set import LEATHER, RED, WICKER
from winter_set2 import DARK, PINK, SHINE, both
from winter_set4 import BLUE, IRON, LAMP

STONE = auto("#7f8792", "--contrast", "0.5", "--ao", "0.4", "--highlight", "0.3")
OAK = auto("#8a5f3c", "--contrast", "0.4", "--pattern", "grain", "--pattern-scale", "2", "--ao", "0.3", "--highlight", "0.35")


def ring(name, y, h, r, c=8):
    """An eight-sided slab: three boxes of slightly different height."""
    return [cube(f"{name}{n}", [c - x, y + d, c - z], [c + x, y + h - d, c + z]) for n, x, z, d in (("a", r * .8, r * .8, 0), ("x", r, r * .55, .03), ("z", r * .55, r, .06))]


def sweep(px, rects, i, n):
    """The lamp turns: its four panes and the four beams light up one after the other."""
    def lit(k): return max(0, math.cos(2 * math.pi * (i / n - k / 4))) ** 1.5
    side = {"e": 0, "s": 1, "w": 2, "n": 3}
    for name, faces in rects.items():
        for f, (x0, y0, x1, y1) in faces.items():
            if name == "anim_lamp":
                v = lit(side.get(f[0], 0)) if f not in ("up", "down") else .5
                for y in range(y0, y1):
                    for x in range(x0, x1): px[y, x] = (255, int(196 + 56 * v), int(96 + 130 * v), 255) if (x - x0) % 4 or v > .6 else (236, 170, 70, 255)
                continue
            px[y0:y1, x0:x1] = 0
            d, w, h = name[-1], x1 - x0, y1 - y0
            if f not in (("north", "south") if d in "ew" else ("west", "east")): continue
            v, far_left = lit(side[d]), (d, f) in (("e", "north"), ("w", "south"), ("n", "west"), ("s", "east"))
            for y in range(h):
                for x in range(w):
                    t = ((w - 1 - x) if far_left else x) / w  # 0 at the lamp, 1 at the far end
                    if abs(y + .5 - h / 2) > h / 2 * (.35 + .65 * t): continue
                    if v * 1.15 - t * .85 > ((x % 2) * 2 + (x + y) % 2) / 4: px[y0 + y, x0 + x] = (255, 246, int(196 - 40 * t), 255)


def swing(px, rects, i, n):
    """A pendulum: rod and leaf-shaped bob."""
    a = math.radians(26) * math.sin(2 * math.pi * i / n)
    for faces in rects.values():
        for f, (x0, y0, x1, y1) in faces.items():
            px[y0:y1, x0:x1] = 0
            if f not in ("north", "south"): continue
            w, h, s = x1 - x0, y1 - y0, 1 if f == "south" else -1
            L = h - 4
            for k in range(L * 2):
                x, y = int(w / 2 + s * math.sin(a) * k / 2), int(math.cos(a) * k / 2)
                if 0 <= x < w: px[y0 + y, x0 + x] = (150, 104, 52, 255)
            cx, cy = w / 2 + s * math.sin(a) * L, math.cos(a) * L
            for y in range(h):
                for x in range(w):
                    r = math.hypot(x + .5 - cx, y + .5 - cy)
                    if r < 3.4: px[y0 + y, x0 + x] = (255, 236, 150, 255) if r < 1.2 else (236, 184, 70, 255) if r < 2.6 else (176, 122, 36, 255)


def lighthouse_hat():
    ops = [cube("snow_a", [2.4, 10.6, 2.4], [13.6, 12, 13.6]), cube("snow_x", [1.2, 10.55, 4], [14.8, 11.9, 12]), cube("snow_z", [4, 10.5, 1.2], [12, 11.85, 14.8]),
           cube("rock1", [2.6, 11.4, 3], [6.4, 13.6, 6.6]), cube("rock2", [9.8, 11.4, 2.6], [13.4, 13, 6]), cube("rock3", [3, 11.4, 9.8], [6.4, 13.2, 13.4]), cube("rock4", [9.6, 11.4, 9.6], [13.2, 14, 13]), cube("snow_r1", [2.8, 13.4, 3.2], [5.8, 14.2, 6]), cube("snow_r4", [9.8, 13.8, 9.8], [12.6, 14.6, 12.6])]
    for i, r in enumerate((3.9, 3.6, 3.3, 3.05)): ops += ring(f"{'white' if i % 2 == 0 else 'red'}_t{i}_", 11.8 + i * 2, 2.05, r)
    ops += [
        *ring("iron_deck", 19.8, .7, 4.1), *(cube(f"iron_post{i}", [x - .25, 20.4, z - .25], [x + .25, 22, z + .25]) for i, (x, z) in enumerate(((4.4, 8), (11.6, 8), (8, 4.4), (8, 11.6), (5.2, 5.2), (10.8, 5.2), (5.2, 10.8), (10.8, 10.8)))),
        cube("iron_h1", [4.2, 21.6, 5.4], [4.7, 22.1, 10.6]), cube("iron_h2", [11.3, 21.6, 5.4], [11.8, 22.1, 10.6]), cube("iron_h3", [5.4, 21.6, 4.2], [10.6, 22.1, 4.7]), cube("iron_h4", [5.4, 21.6, 11.3], [10.6, 22.1, 11.8]),
        cube("anim_lamp", [6, 20.4, 6], [10, 23.4, 10]), *ring("red_roof", 23.2, 1.1, 3.2), cube("red_roof2", [6, 24.2, 6], [10, 25.4, 10]), cube("gold_tip", [7.3, 25.2, 7.3], [8.7, 27, 8.7]), cube("snow_top", [5.6, 24.1, 7], [8.6, 25, 10.6]),
        cube("anim_beam_e", [10, 20, 7.97], [20, 24, 8.03]), cube("anim_beam_w", [-4, 20, 7.97], [6, 24, 8.03]), cube("anim_beam_s", [7.97, 20, 10], [8.03, 24, 20]), cube("anim_beam_n", [7.97, 20, -4], [8.03, 24, 6]),
        cube("oak_door", [6.9, 11.9, 3.7], [9.1, 14.6, 4.5]), cube("gold_knob", [8.4, 13, 3.5], [8.8, 13.4, 4]), cube("lit_w1", [7.3, 16, 4.2], [8.7, 17.5, 5.2]), cube("lit_w2", [11, 14.2, 7.3], [11.8, 15.6, 8.7]), cube("lit_w3", [4.4, 17.8, 7.3], [5.2, 19, 8.7]),
        # a little boat frozen in at the front
        cube("blue_boat", [10.4, 11.8, .6], [14, 13, 2.6]), cube("blue_boat2", [9.6, 12.3, 1], [14.8, 13.1, 2.2]), cube("oak_mast", [12, 12.8, 1.4], [12.4, 16.4, 1.8]), cube("white_sail", [12.4, 13.4, 1.5], [14.2, 15.8, 1.75]), cube("ice_f1", [1, 11.7, 1.4], [4, 12.4, 3.2]), cube("ice_f2", [5.4, 11.7, .6], [7.4, 12.3, 2]),
    ]
    return ops, [
        ("snow_*", FUR), ("rock*", STONE), ("white_*", pal("#fbfaf5,#eef0f2,#d9e0e8", "--contrast", "0.3", "--ao", "0.3")), ("red_*", auto("#c2343c", "--contrast", "0.3", "--highlight", "0.4", "--ao", "0.3")), ("iron_*", IRON), ("gold_*", GOLD), ("oak_*", OAK), ("lit_*", LAMP), ("blue_*", BLUE), ("ice_*", ICE), ("anim_*", SHINE),
    ], {"glow": {"anim_*": 15, "lit_*": 12}, "anim": (sweep, 24, 3)}


def hoppang_hat():
    """A bamboo steamer full of steamed buns."""
    ops = [*ring("bam_low", 10.6, 2.6, 7), *ring("rim_low", 12.9, .7, 7.3), *ring("bam_up", 13.5, 2.2, 6.8), *ring("rim_up", 15.4, .8, 7.2), *ring("rim_base", 10.3, .7, 7.2), *ring("cloth", 15.8, .6, 6)]
    for i, (x, z, r, y) in enumerate(((5, 4.9, 2.5, 16.2), (11, 4.8, 2.5, 16.2), (5, 10.9, 2.4, 16.2), (11, 11, 2.4, 16.2), (8, 7.8, 2.9, 18))):
        ops += [cube(f"bun{i}a", [x - r, y, z - r * .8], [x + r, y + r * .95, z + r * .8]), cube(f"bun{i}b", [x - r * .8, y + .03, z - r], [x + r * .8, y + r * .92, z + r]), cube(f"bun{i}c", [x - r * .7, y + r * .85, z - r * .7], [x + r * .7, y + r * 1.25, z + r * .7])]
        if i < 4: ops.append(cube(f"fill{i}", [x - .7, y + r * 1.2, z - .7], [x + .7, y + r * 1.38, z + .7]))
    for i, (x, y, z) in enumerate(((5, 17, 2.4), (11, 17, 2.3), (8, 19, 4.9))):  # sleepy faces
        ops += [cube(f"eye{i}a", [x - 1.25, y + .6, z - .25], [x - .65, y + 1.25, z + .6]), cube(f"eye{i}b", [x + .65, y + .6, z - .25], [x + 1.25, y + 1.25, z + .6]), cube(f"eye{i}m", [x - .35, y + .25, z - .22], [x + .35, y + .6, z + .6]), cube(f"pink{i}a", [x - 1.75, y - .05, z - .2], [x - .95, y + .45, z + .6]), cube(f"pink{i}b", [x + .95, y - .05, z - .2], [x + 1.75, y + .45, z + .6])]
    R = (22.5, [8, 16, 14.6], "x")  # the lid leans on the back
    ops += [cube("lid_a", [2.6, 15.6, 14], [13.4, 24.4, 15.4], *R), cube("lid_x", [1.4, 17.2, 14.05], [14.6, 22.8, 15.35], *R), cube("lid_y", [4.4, 14.8, 14.1], [11.6, 25.4, 15.3], *R), cube("rim_l1", [3.4, 19.2, 15.2], [12.6, 20.8, 15.9], *R), cube("rim_l2", [7.2, 16, 15.2], [8.8, 24, 15.85], *R), cube("gold_knob", [7, 19, 15.6], [9, 21, 17], *R),
            cube("leaf1", [7.2, 21.6, 6.8], [10, 22.4, 8.2], 22.5, [8, 22, 7.6]), cube("leaf2", [6, 21.6, 7.2], [8.6, 22.35, 8.6], -22.5, [8, 22, 7.6]), cube("berry", [7.3, 21.7, 7.1], [8.6, 23, 8.4]), cube("snow1", [1.2, 16, 8.8], [3.4, 17, 13]), cube("snow2", [12.8, 16, 7], [14.8, 16.9, 10.4])]
    return ops, [
        ("bam_*", auto("#d8b06c", "--contrast", "0.4", "--pattern", "stripes-v", "--pattern-scale", "4", "--pattern-color", "#b58a48", "--ao", "0.3")), ("rim_*", auto("#b98a4a", "--contrast", "0.35", "--highlight", "0.4")), ("lid_*", auto("#d8b06c", "--contrast", "0.4", "--pattern", "checker", "--pattern-scale", "2", "--pattern-color", "#c09850")), ("cloth*", pal("#fffdf5,#f1ead8,#ddd2b8")),
        ("bun*", pal("#fffdf8,#f8f1e6,#ebdfce,#dccbb4", "--contrast", "0.3", "--ao", "0.3", "--highlight", "0.3")), ("fill*", auto("#7a3038")), ("eye*", ["--color", "#4a3530"]), ("pink*", PINK), ("gold_knob", GOLD), ("leaf*", LEAF), ("berry", BERRY), ("snow*", FUR),
    ], {}


def walrus_hat():
    return [
        cube("ice_a", [2.6, 10.7, 2.6], [13.4, 12.2, 13.6]), cube("ice_x", [1.6, 10.8, 4.8], [14.4, 12.1, 12]), cube("snow_i", [8.8, 12, 9.6], [13.2, 12.7, 13.4]),
        cube("skin_body", [3.2, 11.9, 4.8], [12.8, 17, 13.2]), cube("skin_body_x", [2.4, 12, 5.8], [13.6, 16, 12.2]), cube("skin_back", [4.4, 16.6, 5.2], [11.6, 18, 11.8]), cube("skin_rump", [4.6, 11.95, 12.8], [11.4, 15, 15.4]),
        cube("skin_head", [3.8, 14, -.4], [12.2, 20.4, 6.4]), cube("skin_head_x", [3.1, 14.8, .6], [12.9, 19.4, 5.6]), cube("skin_head_y", [4.9, 20, .6], [11.1, 21.3, 5.4]),
        *both(cube("skin_fluke_l", [3, 12.4, 14.8], [7.4, 13.6, 18.4], 22.5, [7, 13, 15], "y"), cube("skin_flip_l", [-.8, 12, 5.2], [3.5, 13.3, 9.2], 22.5, [3.2, 12.6, 7]),
              cube("muzzle_l", [4.6, 14.2, -2.6], [8, 17.2, -.2]), cube("muzzle_lb", [5, 13.9, -2.3], [7.8, 14.4, -.4]), cube("tusk_l", [5.2, 9.8, -2.2], [6.5, 14.4, -1]), cube("tusk_tip_l", [5.4, 8.8, -2], [6.3, 10, -1.2]), cube("eye_l", [4.5, 17.4, -.9], [6, 19.2, .2]), cube("shine_l", [4.65, 18.4, -1.05], [5.25, 19, 0]), cube("pink_l", [3.7, 16, -.65], [4.7, 17, .3]),
              *(cube(f"whisk{i}_l", [5.1 + i * .9, 15 + (i % 2) * .9, -2.8], [5.5 + i * .9, 15.4 + (i % 2) * .9, -2.2]) for i in range(3)), cube("hair_l", [2.6, 15.6, -2], [4.8, 16, -1.6]), cube("hair2_l", [2.8, 14.8, -1.9], [4.8, 15.2, -1.5])),
        cube("nose", [6.9, 16.6, -3], [9.1, 17.9, -1]),
        cube("red_scarf", [3, 12.9, 4], [13, 15, 7]), cube("red_tail", [10.2, 10.6, 3.2], [12.2, 14.4, 4.4]), cube("white_s", [10.1, 11.4, 3.1], [12.3, 12.2, 4.5]),
        cube("hat_brim", [5, 20.9, .4], [11.4, 21.7, 6.4]), cube("hat_top", [6, 21.5, 1.2], [10.4, 24.6, 5.6]), cube("gold_band", [5.9, 21.6, 1.1], [10.5, 22.5, 5.7]), cube("leaf1", [8.4, 22.2, .6], [10.2, 23.5, 1.4], 22.5, [8.6, 22.6, 1]), cube("berry", [7.7, 22.1, .4], [8.8, 23.2, 1.4]),
        cube("blue_fish", [12.4, 12.1, .6], [15, 13.4, 1.8], 22.5, [13, 12.7, 1.2], "y"), cube("blue_fin", [14.8, 11.9, .7], [16, 13.6, 1.7], 22.5, [13, 12.7, 1.2], "y"),
    ], [
        ("ice_*", ICE), ("snow_i", FUR), ("skin_*", pal("#b98d7c,#9f7364,#835a4e,#68453c", "--contrast", "0.4", "--ao", "0.35", "--highlight", "0.25", "--pattern", "grain", "--pattern-scale", "3", "--pattern-color", "#8c6356")), ("muzzle_*", pal("#ecd2bf,#dcbaa4,#c79f88")), ("tusk_*", pal("#fffdf0,#f3e9cf,#ddd0b0")), ("eye_*", DARK), ("nose", DARK), ("whisk*", ["--color", "#7a5548"]), ("hair*", ["--color", "#f3e9d8"]), ("shine_*", SHINE), ("pink_*", PINK),
        ("red_*", RED), ("white_s", FUR), ("hat_*", auto("#3b4356", *CLOTH)), ("gold_band", GOLD), ("leaf1", LEAF), ("berry", BERRY), ("blue_*", auto("#6fa8d0", "--highlight", "0.5")),
    ], {}


def ice_castle_hat():
    def tower(n, x, z, r, y, h):
        ops = [cube(f"ice_{n}", [x - r, y, z - r], [x + r, y + h, z + r]), cube(f"ice_{n}t", [x - r - .4, y + h - .5, z - r - .4], [x + r + .4, y + h + .6, z + r + .4])]
        for i in range(3): ops.append(cube(f"roof_{n}{i}", [x - r * (1.1 - i * .36), y + h + .5 + i * 1.3, z - r * (1.1 - i * .36)], [x + r * (1.1 - i * .36), y + h + 1.9 + i * 1.3, z + r * (1.1 - i * .36)]))
        return ops + [cube(f"gold_{n}", [x - .25, y + h + 4.3, z - .25], [x + .25, y + h + 5.6, z + .25]), cube(f"lit_{n}", [x - .5, y + h * .55, z - r - .15], [x + .5, y + h * .55 + 1.5, z + r + .15]), cube(f"lit_{n}x", [x - r - .15, y + h * .55, z - .5], [x + r + .15, y + h * .55 + 1.5, z + .5])]
    return [
        cube("snow_a", [1.6, 10.6, 1.6], [14.4, 12, 14.4]), cube("snow_x", [.6, 10.55, 4], [15.4, 11.9, 12]), cube("snow_z", [4, 10.5, .6], [12, 11.85, 15.4]),
        *tower("a", 3.6, 3.6, 1.5, 11.8, 4.6), *tower("b", 12.4, 3.6, 1.5, 11.8, 4.6), *tower("c", 3.6, 12.4, 1.5, 11.8, 5.6), *tower("d", 12.4, 12.4, 1.5, 11.8, 5.6), *tower("keep", 8, 8.6, 2.3, 12, 8.6),
        cube("wall_n", [4.6, 11.8, 2.9], [11.4, 14.6, 4.3]), cube("wall_s", [4.6, 11.8, 11.7], [11.4, 15.4, 13.1]), cube("wall_w", [2.9, 11.8, 4.6], [4.3, 15, 11.4]), cube("wall_e", [11.7, 11.8, 4.6], [13.1, 15, 11.4]), cube("wall_hall", [4.8, 11.9, 5.6], [11.2, 16.4, 11.4]), cube("roof_hall", [4.6, 16.2, 5.4], [11.4, 17.2, 11.6]),
        *(cube(f"wall_m{i}", [v, 14.4, 2.85], [v + .9, 15.4, 4.35]) for i, v in enumerate((5, 6.6, 8.5, 10.1))), *(cube(f"wall_s{i}", [v, 15.2, 11.65], [v + .9, 16.2, 13.15]) for i, v in enumerate((5, 6.6, 8.5, 10.1))),
        cube("gate", [6.8, 11.9, 2.5], [9.2, 14, 3.2]), cube("gold_gate1", [6.4, 11.9, 2.4], [6.9, 14.4, 3.3]), cube("gold_gate2", [9.1, 11.9, 2.4], [9.6, 14.4, 3.3]), cube("gold_gate3", [6.4, 13.9, 2.35], [9.6, 14.5, 3.35]), cube("lit_hall1", [5.4, 13.8, 5.3], [6.4, 15.4, 6]), cube("lit_hall2", [9.6, 13.8, 5.3], [10.6, 15.4, 6]),
        cube("red_flag", [8.2, 25.2, 8.45], [11, 26.6, 8.75]), cube("snow_k", [5.4, 17, 9], [8.2, 17.9, 11.8]), cube("snow_w", [2.6, 14.8, 7], [4.4, 15.6, 10]), cube("snow_p", [6.6, 11.8, .4], [9.4, 12.3, 2.6]),
        cube("tree1", [1.4, 11.8, 7], [3, 13.2, 8.6]), cube("tree1b", [1.7, 13.1, 7.3], [2.7, 14.4, 8.3]), cube("tree2", [13.4, 11.8, 7.6], [15, 13.2, 9.2]), cube("tree2b", [13.7, 13.1, 7.9], [14.7, 14.4, 8.9]),
        *(cube(f"drop{i}", [x - .4, 10.6 - h, z - .4], [x + .4, 10.8, z + .4]) for i, (x, z, h) in enumerate(((2.4, 2, 2), (13.8, 2.2, 1.6), (1.2, 10, 2.4), (14.8, 6, 2), (5.6, 14.8, 2.2), (11, 14.8, 1.8)))),
    ], [
        ("snow_*", FUR), ("ice_*", pal("#eefaff,#cdebf8,#a5d6ef,#7dbce0", "--contrast", "0.4", "--highlight", "0.5", "--pattern", "bricks", "--pattern-scale", "2", "--pattern-color", "#8fc6e6")), ("wall_*", pal("#d9f1fb,#b3def2,#8ac5e6,#68aad4", "--contrast", "0.4", "--highlight", "0.4", "--pattern", "bricks", "--pattern-scale", "2", "--pattern-color", "#78b6dc")),
        ("roof_*", auto("#3f62b8", "--contrast", "0.35", "--highlight", "0.5")), ("gold_*", GOLD), ("lit_*", LAMP), ("gate", auto("#6b4a35")), ("red_flag", RED), ("tree*", auto("#2f7a5a")), ("drop*", ICE),
    ], {"glow": {"lit_*": 14}}


def cuckoo_clock_pack():
    def dial(n, r, z): return [cube(f"{n}a", [8 - r, 1 - r * .6, z], [8 + r, 1 + r * .6, z + .5]), cube(f"{n}b", [8 - r * .6, 1 - r, z + .02], [8 + r * .6, 1 + r, z + .48]), cube(f"{n}c", [8 - r * .82, 1 - r * .82, z + .04], [8 + r * .82, 1 + r * .82, z + .46])]
    return [
        cube("oak_body", [3, -3, 5.8], [13, 6.4, 12.4]), cube("oak_gable1", [4.4, 6.2, 5.85], [11.6, 8.2, 12.35]), cube("oak_gable2", [5.8, 8, 5.9], [10.2, 9.8, 12.3]), cube("oak_gable3", [7, 9.6, 5.95], [9, 11.2, 12.25]), cube("trim_low", [2.4, -3.8, 5.7], [13.6, -2.6, 13.2]),
        cube("roof_l", [-.4, 9.4, 5.7], [8.5, 10.8, 14], 45, [8, 10.8, 9.8]), cube("roof_r", [7.5, 9.35, 5.75], [16.4, 10.75, 13.95], -45, [8, 10.8, 9.8]), cube("snow_l", [.2, 10.6, 6.2], [7, 11.5, 13.6], 45, [8, 10.8, 9.8]), cube("snow_r", [9.8, 10.55, 6.6], [15.4, 11.4, 13.4], -45, [8, 10.8, 9.8]),
        *dial("trim_d", 3.8, 12.2), *dial("face", 3.2, 12.4), *(cube(f"tick{i}", [8 + 2.6 * math.sin(i * math.pi / 2) - .25, 1 + 2.6 * math.cos(i * math.pi / 2) - .25, 12.6], [8 + 2.6 * math.sin(i * math.pi / 2) + .25, 1 + 2.6 * math.cos(i * math.pi / 2) + .25, 13.1]) for i in range(4)),
        cube("hand1", [7.75, 1, 12.7], [8.25, 3.4, 13.2]), cube("hand2", [7.7, .8, 12.75], [8.3, 2.8, 13.25], -45, [8, 1, 13]), cube("gold_pin", [7.5, .5, 12.8], [8.5, 1.5, 13.5]),
        # the bird looks out
        cube("hole", [6.4, 5.4, 12.1], [9.6, 8.8, 12.6]), cube("trim_h1", [5.9, 5, 12.2], [6.5, 9.2, 12.9]), cube("trim_h2", [9.5, 5, 12.2], [10.1, 9.2, 12.9]), cube("trim_h3", [5.9, 4.8, 12.15], [10.1, 5.4, 14.2]), cube("blue_bird", [7, 5.4, 12.4], [9, 7.4, 15.2]), cube("blue_head", [6.9, 6.8, 13.6], [9.1, 8.6, 15.6]), cube("white_chest", [7.2, 5.3, 14.8], [8.8, 6.8, 15.5]), cube("beak", [7.6, 7.2, 15.4], [8.4, 7.8, 16.6]), cube("eye1", [6.8, 7.6, 14.7], [7.2, 8.1, 15.2]), cube("eye2", [8.8, 7.6, 14.7], [9.2, 8.1, 15.2]), cube("red_cap", [7.1, 8.4, 13.8], [8.9, 9.4, 15.3]),
        *both(cube("leaf_l1", [2.6, 3.6, 12.1], [5.4, 5.4, 13], 22.5, [4, 4.6, 12.6]), cube("leaf_l2", [2.2, -1.6, 12.1], [4.4, .6, 13], -22.5, [3.4, -.4, 12.6]), cube("berry_l", [3.1, 3.2, 12.3], [4.3, 4.4, 13.5]), cube("chain_l", [4.3, -8, 12.4], [4.7, -3.4, 12.8]), cube("cone_l", [3.7, -11, 11.8], [5.3, -7.8, 13.4]), cube("cone_l2", [3.9, -11.8, 12], [5.1, -10.8, 13.2])),
        cube("anim_s", [4.8, -12, 11], [11.2, -3.4, 11.1]),
        cube("drop1", [2.8, 2.6, 13], [3.5, 4.4, 13.8]), cube("drop2", [12.6, 1.8, 13], [13.3, 4.4, 13.7]), *straps(),
    ], [
        ("oak_*", OAK), ("trim_*", auto("#5f3d24", "--contrast", "0.35", "--highlight", "0.4")), ("roof_*", auto("#8a3a30", "--contrast", "0.4", "--pattern", "bricks", "--pattern-scale", "2")), ("snow_*", FUR), ("face*", pal("#fffdf2,#f4ecd6,#e6dabc")), ("tick*", DARK), ("hand*", DARK), ("gold_*", GOLD), ("hole", ["--color", "#2c1a12"]), ("blue_*", auto("#5b9bd0", "--highlight", "0.4")), ("white_*", FUR), ("beak", auto("#ee9a34")), ("eye*", DARK), ("red_cap", RED),
        ("leaf_*", LEAF), ("berry_*", BERRY), ("chain_*", GOLD), ("cone_*", auto("#7a5233", "--contrast", "0.5", "--pattern", "scales", "--pattern-scale", "3")), ("anim_*", SHINE), ("drop*", ICE), ("strap_*", LEATHER),
    ], {"slot": "back", "anim": (swing, 24, 2)}


def sweet_potato_oven():
    """The drum oven that roasted sweet potatoes are sold from in winter."""
    def spud(n, a, b, d, o): return [cube(f"spud_{n}", a, b, d, o), cube(f"spud_{n}x", [a[0] + .5, a[1] - .3, a[2] + .3], [b[0] - .5, b[1] + .3, b[2] - .3], d, o)]
    return [
        cube("iron_drum", [3, -5, 6.2], [13, 4, 14]), cube("iron_drum_x", [2, -5.02, 7.4], [14, 3.98, 12.8]), cube("iron_drum_z", [4.6, -4.98, 5.7], [11.4, 3.96, 15]), *(cube(f"band{i}", [2.8, y, 6], [13.2, y + .7, 14.2]) for i, y in enumerate((-4.4, 2.7))), *(cube(f"band{i}z", [4.4, y + .02, 5.6], [11.6, y + .68, 15.2]) for i, y in enumerate((-4.4, 2.7))),
        # two open drawers with embers and potatoes
        *(c for i, (x, y) in enumerate(((5, -.6), (9, -.6), (5, -3.4), (9, -3.4))) for c in (cube(f"frame{i}", [x - .3, y - .3, 14.6], [x + 2.3, y + 2.3, 15.4]), cube(f"hot{i}", [x, y, 14.8], [x + 2, y + 2, 15.6]))), *spud("a", [5.2, -.4, 14.8], [6.8, 1, 17], 0, None), *spud("b", [9.2, -3.2, 14.8], [10.8, -1.8, 17.2], 0, None),
        cube("iron_top", [2.6, 3.9, 6], [13.4, 4.8, 14.4]), cube("iron_pipe", [3.6, 4.6, 7], [6, 12, 9.4]), cube("iron_pipe2", [3.65, 11.8, 7.05], [5.95, 14, 11.4]), cube("iron_cap", [3.2, 11, 6.6], [6.4, 12, 9.8]),
        # potatoes on top, one broken open, and a paper bag
        *spud("c", [7, 4.8, 8], [12.4, 6.8, 10], 22.5, [9.6, 5.8, 9]), *spud("d", [7.4, 4.7, 11], [12.6, 6.6, 13], 0, None), cube("gold_meat", [7, 6.7, 10.2], [10, 8.6, 12.4], -22.5, [8.6, 7.4, 11.2]), cube("spud_e", [9.8, 6.6, 10.1], [12.8, 8.7, 12.5], -22.5, [8.6, 7.4, 11.2]),
        cube("bag", [12.6, -3.4, 8], [15.8, 1.6, 12]), cube("bag_top", [12.4, 1.2, 7.8], [16, 2.2, 12.2]), cube("red_mark", [15.6, -2, 9], [16, 0, 11]), *spud("f", [13.2, 1, 8.6], [14.8, 4.2, 10.2], -22.5, [14, 2, 9.4]), *spud("g", [13.6, 1, 10], [15.2, 3.6, 11.6], 22.5, [14.4, 2, 10.8]),
        cube("log1", [.2, -5, 7.4], [2.2, -3, 13.4]), cube("log2", [.4, -3.1, 8], [2.4, -1.2, 13]), cube("oak_shelf", [.6, -6.6, 6], [15.4, -5, 14.8]), cube("snow1", [8.6, 4.7, 13.2], [13, 5.6, 14.6]), cube("snow2", [3.3, 13.8, 7.2], [6.2, 14.8, 10.6]), cube("snow3", [12.4, 4.6, 6.1], [13.6, 5.5, 10]), *straps(),
    ], [
        ("iron_*", auto("#5a6069", "--contrast", "0.4", "--ao", "0.4", "--highlight", "0.45", "--pattern", "grain", "--pattern-scale", "3", "--pattern-color", "#7a5a48")), ("band*", auto("#3d434d", "--highlight", "0.4")), ("frame*", auto("#343a44", "--highlight", "0.4")), ("hot*", pal("#ffe08a,#ffae4a,#f36c28", "--contrast", "0.5")), ("spud_*", auto("#a0446a", "--contrast", "0.4", "--ao", "0.3", "--highlight", "0.3", "--pattern", "grain", "--pattern-scale", "3", "--pattern-color", "#823254")), ("gold_meat", pal("#ffe79a,#ffd060,#f5b53c")),
        ("bag*", auto("#c9a06a", *CLOTH)), ("red_mark", RED), ("log*", OAK), ("oak_*", OAK), ("snow*", FUR), ("strap_*", LEATHER),
    ], {"slot": "back", "glow": {"hot*": 13}}


def poinsettia_pack():
    ops = [cube("wicker_a", [3, -7, 5.8], [13, 2, 13.4]), cube("wicker_x", [2.2, -6, 6.8], [13.8, 2.04, 12.4]), cube("wicker_z", [4.4, -6.05, 5.7], [11.6, 2.02, 14.4]), cube("rim_a", [2.4, 1.4, 5.65], [13.6, 2.8, 14]), cube("rim_x", [1.6, 1.45, 6.6], [14.4, 2.75, 13]), cube("rim_z", [4, 1.5, 5.6], [12, 2.7, 15]),
           cube("ribbon_a", [2.8, -3.6, 5.75], [13.2, -2, 13.7]), cube("ribbon_x", [2, -3.55, 6.7], [14, -2.05, 12.6]), cube("ribbon_z", [4.2, -3.5, 5.65], [11.8, -2.1, 14.7]), cube("gold_b1", [4.6, -4, 14.3], [7.6, -1.4, 15.6], 22.5, [7.4, -2.8, 15]), cube("gold_b2", [8.4, -4, 14.3], [11.4, -1.4, 15.6], -22.5, [8.6, -2.8, 15]), cube("gold_b3", [7.1, -3.7, 14.4], [8.9, -1.8, 16]),
           cube("green_bush", [3, 2.4, 6.2], [13, 6, 13]), cube("green_bush2", [4.4, 5.6, 6.6], [11.6, 10.6, 11.6])]
    for i, (x, y, z, s) in enumerate(((5, 4.4, 14, 1), (11, 4.2, 14.2, 1), (8, 8.2, 13.2, 1.15), (3.6, 8.6, 11.2, .85), (12.6, 8.4, 11.4, .85), (8, 12.2, 10.6, .95))):  # flowers face backwards
        o = [x, y, z]
        for j, d in enumerate((0, 45, -45)):
            ops += [cube(f"green_f{i}{j}", [x - .8 * s, y - 3.7 * s, z - .9 + j * .06], [x + .8 * s, y + 3.7 * s, z - .5 + j * .06], d + 22.5 if d < 45 else 22.5, o)] if j < 2 else []
            ops.append(cube(f"bract{i}{j}", [x - .95 * s, y - 2.9 * s, z + j * .07], [x + .95 * s, y + 2.9 * s, z + .5 + j * .07], d, o))
        ops += [cube(f"bract{i}3", [x - 2.9 * s, y - .95 * s, z + .21], [x + 2.9 * s, y + .95 * s, z + .71]), cube(f"inner{i}a", [x - .7 * s, y - 1.7 * s, z + .5], [x + .7 * s, y + 1.7 * s, z + 1], 22.5, o), cube(f"inner{i}b", [x - 1.7 * s, y - .7 * s, z + .55], [x + 1.7 * s, y + .7 * s, z + 1.05], 22.5, o), cube(f"gold_c{i}", [x - .65 * s, y - .65 * s, z + .8], [x + .65 * s, y + .65 * s, z + 1.5])]
    return ops + [cube("snow1", [2.2, 2.5, 6.4], [5, 3.4, 10]), cube("snow2", [11.4, 2.5, 6.2], [14, 3.3, 9.6]), cube("pine1", [12.4, 2, 12], [13.6, 7.4, 13.2], -22.5, [13, 2.4, 12.6]), cube("pine2", [2.4, 2, 12], [3.6, 7.4, 13.2], 22.5, [3, 2.4, 12.6]), cube("berry1", [7.2, 1.8, 14.8], [8.4, 3, 16]), cube("berry2", [8.2, 2.4, 14.7], [9.2, 3.4, 15.8]), *straps()], [
        ("wicker_*", WICKER), ("rim_*", auto("#94683a", "--contrast", "0.4", "--pattern", "stripes-v", "--pattern-scale", "2", "--pattern-color", "#7a5430")), ("ribbon_*", auto("#b8323a", *CLOTH)), ("gold_*", GOLD), ("green_*", auto("#2f7a48", "--contrast", "0.5", "--ao", "0.4")), ("bract*", auto("#cf2f3c", "--contrast", "0.35", "--highlight", "0.5")), ("inner*", auto("#e8505a", "--highlight", "0.5")), ("snow*", FUR), ("pine*", LEAF), ("berry*", BERRY), ("strap_*", LEATHER),
    ], {"slot": "back"}


def eomuk_cup():
    """Fish cake skewers in a paper cup of hot broth."""
    ops = [cube("cup_base", [5.4, 4, 5.4], [10.6, 5, 10.6]), cube("cup_n", [5, 4.6, 4.8], [11, 11, 5.8]), cube("cup_s", [5, 4.6, 10.2], [11, 11, 11.2]), cube("cup_w", [4.8, 4.62, 5.2], [5.8, 10.98, 10.8]), cube("cup_e", [10.2, 4.62, 5.2], [11.2, 10.98, 10.8]),
           cube("red_n", [4.95, 6.4, 4.7], [11.05, 8.6, 11.3]), cube("red_w", [4.7, 6.45, 5.1], [11.3, 8.55, 10.9]), cube("white_rim1", [4.7, 10.6, 4.5], [11.3, 11.4, 5.5]), cube("white_rim2", [4.7, 10.6, 10.5], [11.3, 11.4, 11.5]), cube("white_rim3", [4.5, 10.65, 5], [5.5, 11.35, 11]), cube("white_rim4", [10.5, 10.65, 5], [11.5, 11.35, 11]), cube("broth", [5.6, 9.4, 5.6], [10.4, 10.3, 10.4]),
           cube("white_f1", [7.2, 6.8, 4.5], [8.8, 8.2, 11.5]), cube("white_f2", [6.5, 7.1, 4.55], [9.5, 7.9, 11.45])]
    for n, x, z, d, ax, top in (("a", 6.6, 7, 22.5, "z", 22.4), ("b", 9.4, 7.4, -22.5, "z", 21.6), ("c", 8, 9.2, 22.5, "x", 23)):
        o = [x, 10, z]
        ops += [cube(f"stick_{n}", [x - .25, 9, z - .25], [x + .25, top, z + .25], d, o, ax)]
        for i in range(5):  # the folded sheet zigzags up the stick
            y = 10.6 + i * 1.85
            s = .5 if i % 2 else -.5
            ops += [cube(f"cake_{n}{i}", [x - 1.5 + s, y, z - .9], [x + 1.5 + s, y + 1.3, z + .9], d, o, ax), cube(f"fold_{n}{i}", [x + (1 if s > 0 else -2), y + 1.1, z - .85], [x + (2 if s > 0 else -1), y + 2, z + .85], d, o, ax)] if i < 4 else [cube(f"cake_{n}{i}", [x - 1.3, y, z - .9], [x + 1.3, y + 1.1, z + .9], d, o, ax)]
    return ops + [cube("onion1", [6.2, 10.1, 8.8], [7, 10.6, 9.6]), cube("onion2", [9.2, 10.1, 9], [10, 10.6, 9.8]), cube("onion3", [7.8, 10.1, 6], [8.6, 10.6, 6.8])], [
        ("cup_*", pal("#fbf8f0,#eee8da,#dcd3c0", "--contrast", "0.25", "--ao", "0.3")), ("red_*", auto("#c8353d", "--highlight", "0.4")), ("white_*", FUR), ("broth", pal("#f0cc84,#deb062,#c79448")), ("stick_*", auto("#c9a06a")), ("cake_*", pal("#f3d59a,#e4b870,#cf9a50,#b47c38", "--contrast", "0.35", "--ao", "0.3", "--highlight", "0.3")), ("fold_*", auto("#c98f48", "--contrast", "0.35")), ("onion*", auto("#5fae4a", "--highlight", "0.5")),
    ], {"slot": "hand", "hold": "cup"}


def hot_air_balloon():
    ops = []
    for i, (y, h, r) in enumerate(((4.6, 1.8, 3.4), (6.2, 2.2, 5.4), (8.2, 2.4, 7), (10.4, 3.4, 8), (13.6, 3, 7.6), (16.4, 2.4, 6.4), (18.6, 1.8, 4.6))):
        ops += [c | {"name": f"{n}_{i}{c['name'][-1]}"} for c, n in zip(ring("r", y, h, r), ("cream", "red", "green"))]
    ops += [
        cube("snow_t1", [4.8, 20.2, 4.6], [11, 21.4, 11.2]), cube("snow_t2", [6.2, 21.2, 6.2], [9.8, 22.2, 9.8]), cube("star1", [7, 22, 7.5], [9, 24, 8.5]), cube("star2", [7, 22, 7.45], [9, 24, 8.45], 45, [8, 23, 8]),
        cube("gold_belt_n", [3.4, 11.4, -.25], [12.6, 12.4, 16.25]), cube("gold_belt_w", [-.25, 11.45, 3.4], [16.25, 12.35, 12.6]),
        # a wreath on the front
        *(cube(f"leaf_w{j}", [8 + 2.6 * math.cos(j * math.pi / 4) - .9, 12 + 2.6 * math.sin(j * math.pi / 4) - .9, -1 - (j % 2) * .1], [8 + 2.6 * math.cos(j * math.pi / 4) + .9, 12 + 2.6 * math.sin(j * math.pi / 4) + .9, 0]) for j in range(8)), cube("red_bow", [6.6, 8.6, -1.4], [9.4, 10, -.4]), cube("berry1", [5.4, 13.2, -1.5], [6.5, 14.3, -.5]), cube("berry2", [9.6, 13, -1.5], [10.7, 14.1, -.5]),
        *(cube(f"rope{i}", [x - .25, -1, z - .25], [x + .25, 5.4, z + .25]) for i, (x, z) in enumerate(((5.4, 5.4), (10.6, 5.4), (5.4, 10.6), (10.6, 10.6)))), cube("gold_burner", [7, 1.6, 7], [9, 2.8, 9]), cube("gold_bar1", [5.4, 1.9, 5.3], [10.6, 2.4, 5.7]), cube("gold_bar2", [5.4, 1.9, 10.3], [10.6, 2.4, 10.7]), cube("gold_bar3", [7.7, 1.95, 5.5], [8.3, 2.35, 10.5]), cube("hot1", [7.2, 2.8, 7.2], [8.8, 4.4, 8.8]), cube("hot2", [7.5, 4.2, 7.5], [8.5, 5.6, 8.5]),
        cube("wicker", [4.8, -5.6, 4.8], [11.2, -1.2, 11.2]), cube("wicker_rim", [4.4, -1.6, 4.4], [11.6, -.7, 11.6]), cube("wicker_low", [4.5, -6.2, 4.5], [11.5, -5.4, 11.5]),
        *both(cube("sack_l", [3.2, -4.4, 6.4], [4.9, -2, 8.4]), cube("gold_s_l", [3.6, -2.2, 6.8], [4.6, -1.6, 8])),
        # the passenger
        cube("bear_h", [6.4, -1, 5], [9.6, 1.5, 7.6]), cube("bear_e1", [6, .9, 5.8], [7.2, 2.1, 6.8]), cube("bear_e2", [8.8, .9, 5.8], [10, 2.1, 6.8]), cube("tan_m", [7.3, -.7, 4.5], [8.7, .3, 5.3]), cube("dark_1", [6.9, .3, 4.8], [7.4, .8, 5.3]), cube("dark_2", [8.6, .3, 4.8], [9.1, .8, 5.3]), cube("dark_3", [7.7, 0, 4.35], [8.3, .4, 5]), cube("red_sc", [6.3, -1.4, 4.9], [9.7, -.6, 7.7]),
        cube("blue_gift", [8.6, -1.2, 8.4], [11, 1, 10.6]), cube("white_rb", [9.5, -1.25, 8.35], [10.1, 1.05, 10.65]), cube("drop1", [5.2, -8, 5.2], [6, -6, 6]), cube("drop2", [9.8, -8.6, 9.6], [10.6, -6, 10.4]), cube("drop3", [9.4, -7.6, 5], [10.1, -6, 5.7]),
    ]
    return ops, [
        ("cream_*", pal("#fffaf0,#f3ead8,#e2d4bc", "--contrast", "0.3", "--ao", "0.25")), ("red_*", auto("#c2343c", "--contrast", "0.3", "--ao", "0.3", "--highlight", "0.35")), ("green_*", auto("#3c8a4a", "--contrast", "0.3", "--ao", "0.3", "--highlight", "0.35")), ("snow_*", FUR), ("star*", pal("#fff6c2,#ffe17a,#f5c542")), ("gold_*", GOLD), ("leaf_*", LEAF), ("berry*", BERRY), ("rope*", auto("#b09060")), ("hot*", pal("#fff6b8,#ffd055,#ff9436")), ("wicker*", WICKER),
        ("sack_*", auto("#a98a5c", *CLOTH)), ("bear_*", auto("#a87246", "--contrast", "0.35")), ("tan_m", pal("#ecd3ae,#dcbd92")), ("dark_*", DARK), ("blue_gift", BLUE), ("white_rb", FUR), ("drop*", ICE),
    ], {"slot": "balloon", "scale": 2, "lift": -12, "glow": {"hot*": 15, "star*": 10}}


def baby_dragon_balloon():
    T = (22.5, [8, 4, 13], "x")
    return [
        cube("skin_body", [4.2, 1, 5.4], [11.8, 8.4, 12.6]), cube("skin_body_x", [3.6, 1.8, 6.4], [12.4, 7, 11.8]), cube("belly1", [5.2, 1.2, 4.9], [10.8, 7.6, 6.4]), *(cube(f"line{i}", [5.15, 2.4 + i * 1.6, 4.8], [10.85, 2.75 + i * 1.6, 6.3]) for i in range(3)),
        cube("skin_head", [2.8, 7.8, 1.4], [13.2, 16.2, 10.8]), cube("skin_head_x", [2, 8.8, 2.8], [14, 14.8, 9.8]), cube("skin_head_y", [4, 15.8, 2.8], [12, 17.2, 9.6]), cube("skin_snout", [4.8, 8.2, -.8], [11.2, 11.6, 2]), cube("belly_jaw", [5, 7.4, -.5], [11, 8.4, 2.4]),
        *both(cube("eye_l", [3.6, 11.2, .7], [6, 14.4, 2]), cube("glow_l", [3.9, 11.4, .6], [5.6, 12.6, 1.8]), cube("shine_l", [3.8, 13.2, .5], [4.7, 14.1, 1.6]), cube("pink_l", [3, 9.4, 1], [4.6, 10.6, 2]), cube("dark_n_l", [6, 10.4, -1], [6.7, 11, 0]), cube("fang_l", [5.5, 7.6, -.95], [6.2, 8.5, -.2]),
              cube("horn_l", [3.6, 16.4, 6.4], [5.4, 19.8, 8.2], 22.5, [4.5, 16.6, 7.3], "x"), cube("horn_tip_l", [3.9, 19.4, 7.6], [5.1, 21.6, 8.8], 22.5, [4.5, 16.6, 7.3], "x"), cube("ice_ear_l", [-.6, 11, 6], [2.6, 14.4, 7], -22.5, [2.4, 12.4, 6.5]), cube("ice_ear2_l", [-1.6, 13, 6.1], [.6, 15.8, 6.9], -22.5, [2.4, 12.4, 6.5]),
              cube("skin_arm_l", [2.8, 4.2, 3.4], [5, 6.2, 7.2]), cube("skin_leg_l", [3, -.6, 4.2], [6.2, 2.6, 8.8]), cube("claw1_l", [3.3, -.6, 3.7], [4.1, .2, 4.6]), cube("claw2_l", [5, -.6, 3.7], [5.8, .2, 4.6]),
              cube("bone_l", [-5, 10.4, 11.6], [5, 11.6, 12.6], -22.5, [5, 8, 12]), cube("bone2_l", [-5, 4.6, 11.65], [-3.8, 11, 12.55], -22.5, [5, 8, 12]), cube("wing1_l", [-4.2, 6.4, 11.9], [-1.2, 10.8, 12.3], -22.5, [5, 8, 12]), cube("wing2_l", [-1.3, 5, 11.95], [1.8, 10.75, 12.35], -22.5, [5, 8, 12]), cube("wing3_l", [1.7, 6.6, 11.92], [4.8, 10.7, 12.32], -22.5, [5, 8, 12])),
        *(cube(f"ice_s{i}", [7.3, y, z], [8.7, y + 2.4, z + 1.8], -22.5, [8, y, z], "x") for i, (y, z) in enumerate(((16.8, 3.4), (16.6, 6.4), (14.4, 10.2), (7.8, 12)))),
        cube("skin_tail1", [6, 1.6, 12], [10, 5.4, 16.4], *T), cube("skin_tail2", [6.7, 2.2, 16], [9.3, 4.6, 20], *T), cube("ice_t1", [5.4, 2.8, 19.4], [10.6, 4, 22], *T), cube("ice_t2", [6.8, 2.75, 21.6], [9.2, 3.95, 23.4], *T),
        cube("red_scarf", [3.9, 7, 4.6], [12.1, 8.8, 12.2]), cube("red_tail", [9.2, 3.4, 4], [11.2, 7.8, 5.4]), cube("white_s", [9.1, 4.2, 3.9], [11.3, 5, 5.5]), cube("gold_bell", [7.1, 6.2, 3.8], [8.9, 8, 5.4]), cube("snow1", [5, 16.9, 4.4], [8.4, 17.9, 8.6]), cube("snow2", [7, 11.4, -.6], [9.4, 12, 1.6]),
    ], [
        ("skin_*", pal("#b4e4f6,#8bcbea,#66acd8,#4a8cc0", "--contrast", "0.35", "--ao", "0.3", "--highlight", "0.35", "--pattern", "scales", "--pattern-scale", "4", "--pattern-color", "#72b6de")), ("belly*", pal("#fbfdf6,#eaf2ee,#d3e2e6")), ("line*", auto("#b9d0da")), ("eye_*", ["--color", "#1f2f58"]), ("glow_*", pal("#7fe6f5,#4fb8e6")), ("shine_*", SHINE), ("pink_*", PINK), ("dark_*", ["--color", "#3a6a98"]), ("fang_*", SHINE), ("horn_*", pal("#fdf8ea,#ece0c4,#d4c39c")), ("claw*", pal("#fdf8ea,#ece0c4")),
        ("ice_*", ICE), ("bone*", auto("#5a9ccc", "--highlight", "0.4")), ("wing*", pal("#e6f6fe,#c3e4f8,#9fd0f0", "--highlight", "0.4")), ("red_*", RED), ("white_s", FUR), ("gold_bell", GOLD), ("snow*", FUR),
    ], {"slot": "balloon", "scale": 2, "lift": -12}


ITEMS = [lighthouse_hat, hoppang_hat, walrus_hat, ice_castle_hat, cuckoo_clock_pack, sweet_potato_oven, poinsettia_pack, eomuk_cup, hot_air_balloon, baby_dragon_balloon]

if __name__ == "__main__":
    for it in ITEMS:
        if len(sys.argv) < 2 or it.__name__ in sys.argv[1:]: build(it)
