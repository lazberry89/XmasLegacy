"""Tenth batch of cosmetics. Same rules and coordinates as build.py, which does the work.
Usage: python winter_set9.py [id ...]"""
import math, sys

from build import BERRY, CLOTH, FUR, GOLD, ICE, LEAF, auto, build, cube, pal, straps
from winter_set import LEATHER, RED, ball
from winter_set2 import DARK, PINK, SHINE, WHITE_FUR, both
from winter_set4 import BLUE, GREEN, IRON, LAMP
from winter_set5 import OAK, ring
from winter_set6 import CREAM


def twinkle(px, rects, i, n):
    """A night sky wraps the cone: an aurora wanders round it and the stars blink in turn."""
    night = ((30, 32, 84), (38, 38, 100), (50, 44, 120), (64, 52, 142), (82, 62, 164), (98, 72, 184), (112, 84, 200))
    for name, faces in rects.items():
        k = int(name[6])
        for x0, y0, x1, y1 in faces.values():
            for y in range(y0, y1):
                for x in range(x0, x1):
                    u, v = x - x0, y - y0
                    c = night[min(6, k + (v < 1))]
                    a = math.sin(2 * math.pi * (u / 16 + i / n) + k * 1.3) + .5 * math.sin(2 * math.pi * (u / 8 - i / n) + v)
                    if a > .75: c = tuple(round(p + (q - p) * min(.75, (a - .75) * 1.1)) for p, q in zip(c, (92, 240, 208)))
                    s = (u * 7 + v * 13 + k * 5 + u * v * 3) % 23
                    if s == 0:
                        b = .5 + .5 * math.sin(2 * math.pi * (i / n + (u * 5 + v * 3 + k) % 8 / 8))
                        c = tuple(round(p + (q - p) * (.25 + .75 * b)) for p, q in zip(c, (255, 248, 206)))
                    px[y, x] = (*c, 255)


def turn_wheel(px, rects, i, n):
    """A quarter turn per loop: the eight cabins have two colours, so the loop closes."""
    for faces in rects.values():
        for x0, y0, x1, y1 in faces.values(): px[y0:y1, x0:x1] = 0
        for f in ("north", "south"):
            x0, y0, x1, y1 = faces[f]
            w = x1 - x0
            mid, spin = (w - 1) / 2, math.pi / 2 * i / n * (1 if f == "south" else -1)

            def dot(x, y, c):
                if 0 <= x < w and 0 <= y < y1 - y0: px[y0 + y, x0 + x] = (*c, 255)
            for y in range(y1 - y0):
                for x in range(w):
                    a, b = x - mid, y - mid
                    r, t = math.hypot(a, b), math.atan2(b, a) - spin
                    if min(abs(r * math.sin(t - k * math.pi / 4)) for k in range(4)) < .62 and r < 15: dot(x, y, (222, 234, 248))
                    if abs(r - 9) < .6: dot(x, y, (120, 176, 226))
                    if abs(r - 14.6) < .9: dot(x, y, (238, 190, 84))
            for k in range(16):
                t = spin + (k + .5) * math.pi / 8
                dot(round(mid + 14.6 * math.cos(t)), round(mid + 14.6 * math.sin(t)), (255, 250, 206) if (k + i // 3) % 2 else (232, 92, 80))
            for k in range(8):
                t = spin + k * math.pi / 4
                cx, cy = round(mid + 15 * math.cos(t)), round(mid + 15 * math.sin(t))
                roof, body = ((206, 48, 60), (255, 240, 214)) if k % 2 else ((52, 140, 84), (214, 236, 250))
                for a in range(-2, 3):
                    for b in range(-2, 4): dot(cx + a, cy + b, (250, 252, 255) if b == -2 and abs(a) < 2 else roof if b < 0 or b == 3 else (255, 214, 96) if abs(a) < 2 and b < 2 else body)


def frost_wizard_hat():
    cone = [(11.8, 2.8, 6.4, 8, 8), (14.4, 2.8, 5.3, 8, 8), (17, 2.6, 4.2, 8.2, 8.2), (19.4, 2.4, 3.2, 8.8, 8.6), (21.6, 2.2, 2.4, 9.8, 9.2), (23.6, 1.9, 1.7, 11.2, 9.8), (24.6, 1.5, 1.1, 13, 10.2)]
    ops = []
    for k, (y, h, r, cx, cz) in enumerate(cone):
        ops += [cube(f"anim_c{k}{n}", [cx - a, y + d, cz - b], [cx + a, y + h - d, cz + b]) for n, a, b, d in (("a", r * .8, r * .8, 0), ("x", r, r * .55, .03), ("z", r * .55, r, .06))]
    return ops + [
        *ring("navy_brim", 10.2, 1.1, 9.4), *ring("gold_brim", 10.4, .6, 9.75), *ring("navy_up", 11.1, .9, 7), *ring("gold_band", 12.2, 1.7, 6.75),
        # the clasp: a crescent with a star in its arms
        cube("gold_cl", [5.6, 11.6, .6], [10.4, 15.4, 1.7]), cube("gold_cl2", [6.4, 10.9, .65], [9.6, 16.1, 1.65]), cube("navy_in", [6.6, 12, .4], [9.4, 15, 1.4]), cube("gem_s1", [7.1, 12.6, 0], [8.9, 14.4, 1]), cube("gem_s2", [7.1, 12.6, .05], [8.9, 14.4, .95], 45, [8, 13.5, .5]),
        # crystals and a feather at the side
        *(cube(f"ice_c{k}", [x - w, 11, z - w], [x + w, 11 + h, z + w], d, [x, 11, z]) for k, (x, z, w, h, d) in enumerate(((14.2, 5.4, 1, 6.4, -22.5), (15, 7.8, .8, 4.6, -22.5), (13.6, 3.2, .7, 4, -22.5), (14.8, 9.8, .65, 3.2, -22.5)))),
        cube("feather1", [.2, 12, 5.6], [1.8, 18, 7.6], 22.5, [1, 12, 6.6]), cube("feather2", [-.1, 17.8, 5.2], [2.1, 22, 8], 22.5, [1, 12, 6.6]), cube("feather3", [.3, 21.8, 5.8], [1.7, 23.6, 7.4], 22.5, [1, 12, 6.6]), cube("gold_q", [.75, 11.6, 5.2], [1.25, 20, 5.8], 22.5, [1, 12, 6.6]),
        cube("snow_1", [2, 11.2, 11.4], [7, 12.4, 16]), cube("snow_2", [10, 11.2, .2], [14, 12, 3.4]), cube("snow_3", [-.8, 11.2, 7.8], [2.4, 12.1, 11.8]), cube("snow_4", [10.4, 11.15, 11.2], [14.6, 12.3, 15]), cube("snow_5", [6.6, 19, 10.6], [10, 20.2, 12.4]),
        # a star hangs from the bent tip
        cube("gold_th", [14.1, 21.6, 10.05], [14.35, 25, 10.3]), cube("lit_s1", [13, 19.4, 9.7], [15.4, 21.8, 10.7]), cube("lit_s2", [13, 19.4, 9.75], [15.4, 21.8, 10.65], 45, [14.2, 20.6, 10.2]),
    ], [
        ("anim_*", ["--color", "#32306e"]), ("navy_*", auto("#333a86", *CLOTH)), ("gold_*", GOLD), ("gem_*", pal("#e8fdff,#9ceaff,#5cc8f6")), ("ice_*", ICE), ("feather*", pal("#f7fbff,#d8e8f8,#b0cdec", "--contrast", "0.4")), ("snow_*", FUR), ("lit_*", LAMP),
    ], {"glow": {"anim_*": 4, "gem_*": 12, "lit_*": 14}, "anim": (twinkle, 24, 3)}


def camellia(n, p, s, side="n"):
    """A five-petalled flower centred on p, facing out of the given side."""
    def c(name, a, b, d0, d1, rot=0):
        x, y, z = p
        if side == "n": return cube(name, [x - a, y - b, z - d1], [x + a, y + b, z - d0], rot, list(p), "z")
        lo, hi = (x - d1, x - d0) if side == "w" else (x + d0, x + d1)
        return cube(name, [lo, y - b, z - a], [hi, y + b, z + a], rot, list(p), "x")
    tint = "petal" if n in "acdeh" else "white"
    ops = []
    for k in range(8):  # four petals behind, four in front between them
        far, (u, v) = k < 4, [(1, 0), (-1, 0), (0, 1), (0, -1), (.5, .5), (-.5, .5), (.5, -.5), (-.5, -.5)][k]
        o = c(f"{tint}{'out' if far else ''}_{n}{k}", s * .4, s * .4, 0 if far else .4, (.8 if far else 1.2) + k % 2 * .1)
        for e in ("from", "to"): o[e][0 if side == "n" else 2] += u * s * (.68 if far else .86); o[e][1] += v * s * (.68 if far else .86)
        ops.append(o)
    return ops + [c(f"{tint}in_{n}", s * .4, s * .4, .6, 1.6, 45), c(f"yolk_{n}", s * .24, s * .24, 1, 2.1)]


def camellia_crown():
    ops = []
    for k in range(16):
        t = k * math.pi / 8; x, z, y = 8 + 5.7 * math.cos(t), 8 + 5.7 * math.sin(t), 11.4 + k % 2 * .7
        ops += [cube(f"leaf_{k}", [x - 1.7, y - .9, z - 1.1], [x + 1.7, y + .9, z + 1.1], 22.5 * (-1) ** k, [x, y, z], "xz"[k % 2]), cube(f"dleaf_{k}", [x - 1, y + .3, z - 1.5], [x + 1, y + 1.7, z + 1.5], 22.5 * (-1) ** (k // 2), [x, y, z], "zx"[k % 2])]
    ops += [cube("wood_n", [3, 10.7, 2.6], [13, 11.9, 3.4]), cube("wood_s", [3, 10.7, 12.6], [13, 11.9, 13.4]), cube("wood_w", [2.6, 10.72, 3], [3.4, 11.88, 13]), cube("wood_e", [12.6, 10.72, 3], [13.4, 11.88, 13])]
    ops += camellia("a", [8, 13, 2], 2.8) + camellia("b", [3.6, 12, 2.3], 1.9) + camellia("g", [12.4, 12, 2.3], 1.9) + camellia("d", [2, 12.8, 7.2], 2.4, "w") + camellia("e", [14, 12.8, 7.2], 2.4, "e") + camellia("f", [2.2, 12, 11.8], 1.8, "w") + camellia("i", [13.8, 12, 11.8], 1.8, "e")
    return ops + [
        *(cube(f"snow_{k}", a, b) for k, (a, b) in enumerate((([6.4, 15.5, 1.3], [9.8, 16.4, 3]), ([2.6, 13.8, 1.7], [4.6, 14.5, 3.4]), ([11.4, 13.8, 1.6], [13.4, 14.5, 3.4]), ([1, 15, 6.2], [3, 15.8, 9]), ([13, 15, 6], [15, 15.8, 8.8]), ([5, 12.8, 12.2], [9.4, 13.9, 14.6])))),
        *(cube(f"berry_{k}", [x - .6, y - .6, z - .6], [x + .6, y + .6, z + .6]) for k, (x, y, z) in enumerate(((5.7, 14.4, 1.9), (10.4, 14.5, 1.9), (6, 10.4, 1.6), (10.2, 10.3, 1.6), (1.8, 11, 4.7), (14.2, 11, 4.7), (10.6, 13.4, 13.6), (4, 13.2, 13.4)))),
        *(cube(f"ice_{k}", [x - .35, 10.6 - h, z - .35], [x + .35, 10.9, z + .35]) for k, (x, z, h) in enumerate(((1.9, 6.4, 3), (14.1, 6.4, 3), (1.9, 9.6, 1.8), (14.1, 9.6, 1.8)))),
        # a ribbon bow trails behind
        cube("red_kn", [7, 10.6, 13.4], [9, 12.4, 15.2]), cube("red_b1", [3.6, 10.4, 13.6], [7.2, 13, 14.9], 22.5, [7.2, 11.5, 14.2]), cube("red_b2", [8.8, 10.4, 13.65], [12.4, 13, 14.85], -22.5, [8.8, 11.5, 14.2]), cube("red_t1", [5, 3.8, 13.7], [7, 11, 14.4], -22.5, [7.4, 11, 14]), cube("red_t2", [9, 3.2, 13.75], [11, 11, 14.35], 22.5, [8.6, 11, 14]),
        cube("gold_e1", [5, 3, 13.65], [7, 4, 14.45], -22.5, [7.4, 11, 14]), cube("gold_e2", [9, 2.4, 13.7], [11, 3.4, 14.4], 22.5, [8.6, 11, 14]),
    ], [
        ("leaf_*", LEAF), ("dleaf_*", auto("#2f6e44", "--contrast", "0.4", "--highlight", "0.5")), ("wood_*", auto("#6b4a35")), ("petal_*", pal("#f0546a,#d8344e,#b8233f,#8f1832", "--contrast", "0.35", "--ao", "0.2", "--highlight", "0.5")), ("petalout_*", pal("#c22a44,#a01c36,#7c1229", "--contrast", "0.35", "--highlight", "0.4")), ("whiteout_*", pal("#f2c6d0,#e0a4b2,#c98496", "--contrast", "0.35", "--highlight", "0.4")), ("petalin_*", pal("#ff8d9c,#f0647a,#d8445e", "--highlight", "0.5")), ("white_*", pal("#fff6f6,#fbdfe4,#f0c0ca", "--contrast", "0.35", "--highlight", "0.4")), ("whitein_*", pal("#ffffff,#ffe9ec", "--highlight", "0.4")), ("yolk_*", pal("#fff2a0,#ffd84e,#f0b62e", "--highlight", "0.4")), ("snow_*", FUR), ("berry_*", BERRY), ("ice_*", ICE), ("red_*", RED), ("gold_*", GOLD),
    ], {}


def hedgehog_hat():
    quill = []
    rows = ((5.4, 14.4, 3), (7.2, 16.4, 3.6), (9.2, 17.2, 3.9), (11.2, 16.4, 3.6), (13, 14.4, 2.8))
    for r, (z, y, half) in enumerate(rows):
        for k in range(5):
            x = 8 + half * (k - 2) / 2 * 1.12; drop = abs(k - 2) ** 2 * .7
            quill.append(cube(f"{('tan', 'quill')[(k + r) % 2]}_{r}{k}", [x - .75, y - drop - 1, z - .7], [x + .75, y - drop + 2.4, z + .7], 22.5 if r < 4 else 45, [x, y - drop, z], "x"))
    flank = [cube(f"{('quill', 'tan')[(r + k) % 2]}_f{r}{k}_l", [.9 + r * .5, 11.4 + r * 2 + k % 2 * .4, 5.6 + k * 2], [3.2 + r * .6, 13 + r * 2 + k % 2 * .4, 7.2 + k * 2], -22.5, [3.4, 12 + r * 2, 6]) for r in range(2) for k in range(4)]
    rear = [cube(f"{('tan', 'quill')[(r + k) % 2]}_b{r}{k}", [4.1 + k * 2, 11.2 + r * 2, 13], [5.6 + k * 2, 12.8 + r * 2, 15.6], 22.5, [5 + k * 2, 12 + r * 2, 13], "x") for r in range(2) for k in range(4)]
    return [
        cube("quill_body", [3.4, 10.4, 4.4], [12.6, 15.8, 13]), cube("quill_x", [2.6, 10.6, 5.4], [13.4, 14.6, 12.2]), cube("quill_y", [4.4, 15.4, 5], [11.6, 17.2, 12]), *quill, *both(*flank), *rear,
        cube("fur_face", [4, 10.6, -.2], [12, 16.6, 5.4]), cube("fur_face_x", [3.3, 11.2, .8], [12.7, 15.6, 5]), cube("fur_belly", [4.2, 9.8, 1.4], [11.8, 11.4, 12]), cube("fur_sn1", [5.8, 11, -2], [10.2, 14, .2]), cube("fur_sn2", [6.7, 11.5, -3.4], [9.3, 13.6, -1.8]), cube("dark_nose", [7.1, 12.4, -4.4], [8.9, 14, -3]), cube("dark_m", [7.8, 11.3, -3.5], [8.2, 12.4, -3.2]),
        cube("quill_fr", [4.6, 16.2, .2], [11.4, 17.8, 5]), *(cube(f"{('quill', 'tan')[k % 2]}_h{k}", [4.5 + k * 1.45, 16.6 + (k in (1, 2, 3)) * .6, -.3], [5.7 + k * 1.45, 18.8 + (k in (1, 2, 3)) * .6, 1], 22.5, [8, 17, .4], "x") for k in range(5)),
        *both(cube("dark_e_l", [4.5, 13.2, -.6], [5.8, 15.1, .4]), cube("shine_l", [4.6, 14.2, -.8], [5.2, 14.9, 0]), cube("pink_l", [3.8, 11.9, -.5], [5.1, 12.8, .4]), cube("ear_l", [2.6, 15.4, 1.6], [5, 18, 3]), cube("pink_e_l", [3.1, 15.9, 1.3], [4.5, 17.4, 2]), cube("paw_l", [3.8, 8.6, .4], [6.2, 10.4, 3]), cube("paw_b_l", [3.4, 8.6, 9.6], [6, 10.6, 12.6])),
        # the tree lost some things in there
        cube("red_o", [4, 17.6, 7.2], [6.4, 20, 9.6]), cube("gold_o", [4.8, 19.9, 8], [5.6, 20.6, 8.8]), cube("blue_o", [10.2, 17.4, 9.4], [12.4, 19.6, 11.6]), cube("gold_o2", [10.9, 19.5, 10.1], [11.7, 20.2, 10.9]), cube("star_1", [6.9, 20, 5.6], [9.3, 22.4, 6.6]), cube("star_2", [6.9, 20, 5.65], [9.3, 22.4, 6.55], 45, [8.1, 21.2, 6.1]), cube("cane_1", [11.2, 16.4, 5.6], [12, 21.2, 6.4], -22.5, [11.6, 17, 6]), cube("cane_2", [11.25, 20.4, 5.65], [13.8, 21.2, 6.35], -22.5, [11.6, 17, 6]),
        cube("leaf_1", [1.6, 14.6, 8.4], [4.2, 15.6, 10], 22.5, [3, 15, 9]), cube("berry_1", [2.2, 15.2, 8.8], [3.4, 16.4, 10]), cube("snow_1", [6.4, 18.4, 9.6], [9.8, 19.6, 12.4]), cube("snow_2", [9.6, 18, 5.4], [11.4, 19, 8.2]),
        cube("green_sc", [3.5, 9.9, 2.8], [12.5, 11.6, 6]),
    ], [
        ("quill_*", auto("#6a4a38", "--contrast", "0.45", "--ao", "0.3", "--pattern", "stripes-v", "--pattern-scale", "2", "--pattern-color", "#4f3528")), ("tan_*", auto("#b08d68", "--contrast", "0.4", "--highlight", "0.5")), ("fur_*", pal("#fbe9cf,#f0d6b2,#dcbb90", "--contrast", "0.35", "--ao", "0.3", "--highlight", "0.25")), ("dark_*", ["--color", "#2a211f"]), ("shine_*", SHINE), ("pink_*", PINK), ("ear_*", auto("#a5795a")), ("paw_*", auto("#c99a76", "--contrast", "0.3")),
        ("red_o", BERRY), ("blue_o", auto("#4f8fcb", "--highlight", "0.7")), ("gold_*", GOLD), ("star_*", pal("#fff6c2,#ffe17a,#f5c542")), ("cane_*", ["--color", "#f3eeea", "--pattern", "stripes", "--pattern-scale", "2", "--pattern-color", "#c8353d"]), ("leaf_1", LEAF), ("berry_1", BERRY), ("snow_*", FUR), ("green_*", GREEN),
    ], {}


def ferris_wheel_pack():
    H = [8, 5, 10]
    def leg(n, z): return [cube(f"red_{n}1", [7.3, -8, z], [8.7, 5.4, z + .9], 22.5, [8, 5, z]), cube(f"red_{n}2", [7.3, -8, z + .02], [8.7, 5.4, z + .88], -22.5, [8, 5, z]), cube(f"cream_{n}b", [4.9, -2.4, z + .1], [11.1, -1.4, z + .8]), cube(f"gold_{n}h", [6.6, 3.6, z - .25], [9.4, 6.4, z + 1.15]), cube(f"lit_{n}h", [7.3, 4.3, z - .45], [8.7, 5.7, z + 1.35])]
    return [
        cube("anim_a", [-2, -5, 9.6], [18, 15, 9.66]), cube("anim_b", [-2, -5, 11.8], [18, 15, 11.86]), cube("iron_axle", [7.4, 4.4, 7.4], [8.6, 5.6, 14.4]), *leg("f", 13.2), *leg("k", 7.6),
        # a rim between the two sheets, so the wheel is solid from the side
        *(cube(f"gold_x{k}", [8 + 7.3 * math.cos(k * math.pi / 12) - .55, 5 + 7.3 * math.sin(k * math.pi / 12) - .55, 9.7], [8 + 7.3 * math.cos(k * math.pi / 12) + .55, 5 + 7.3 * math.sin(k * math.pi / 12) + .55, 11.76]) for k in range(24)),
        cube("leather", [5, -6, 5.5], [11, 6.8, 7.2]), cube("oak_base", [.6, -10, 6], [15.4, -7.4, 15.6]), cube("snow_b", [.4, -7.6, 5.9], [15.6, -6.9, 15.8]), cube("red_sk", [.5, -9.2, 15.4], [15.5, -8.2, 15.9]), cube("snow_b2", [1.2, -7, 12.6], [5, -6, 15.4]),
        # ticket booth, a tiny tree and a queue of one
        cube("cream_bt", [10.8, -7, 14], [14.4, -3.4, 17]), cube("lit_w", [11.5, -5.8, 16.8], [13.7, -4, 17.2]), cube("red_rf", [10.2, -3.6, 13.6], [15, -2.6, 17.6]), cube("cream_rf", [11, -2.7, 14.2], [14.2, -1.8, 17]), cube("red_rf2", [12, -1.9, 15], [13.2, -1, 16.2]), cube("snow_rf", [10.2, -2.8, 13.8], [12.4, -2.2, 16]),
        cube("tree_1", [1.4, -6.6, 13.6], [5, -4.8, 17.2]), cube("tree_2", [1.9, -5, 14.1], [4.5, -3.2, 16.7]), cube("tree_3", [2.5, -3.4, 14.7], [3.9, -1.8, 16.1]), cube("star_t", [2.7, -2, 14.9], [3.7, -1, 15.9]), cube("red_t1", [2, -5.8, 17], [2.7, -5.1, 17.5]), cube("gold_t2", [3.6, -5.4, 17], [4.3, -4.7, 17.5]),
        cube("navy_p", [6.8, -7, 15.2], [9.2, -3.8, 17.2]), cube("white_p", [7.2, -6.8, 16.8], [8.8, -4.6, 17.5]), cube("orange_p", [7.6, -5, 17.1], [8.4, -4.4, 18]), cube("dark_p1", [7.1, -4.6, 16.9], [7.5, -4.1, 17.4]), cube("dark_p2", [8.5, -4.6, 16.9], [8.9, -4.1, 17.4]), cube("red_pc", [6.7, -4, 15.1], [9.3, -3.1, 17.3]), cube("white_pp", [7.5, -3.2, 15.8], [8.5, -2.2, 16.8]),
        *(cube(f"drop{k}", [x, -10 - h, 15], [x + .7, -9.6, 15.7]) for k, (x, h) in enumerate(((1.4, 1.8), (5.2, 2.6), (9.6, 1.4), (13.8, 2.4)))), *straps(),
    ], [
        ("anim_*", SHINE), ("red_*", auto("#c2343c", "--contrast", "0.25", "--highlight", "0.45", "--ao", "0.25")), ("cream_*", CREAM), ("gold_*", GOLD), ("lit_*", LAMP), ("iron_*", IRON), ("leather", LEATHER), ("oak_*", OAK), ("snow_*", FUR), ("tree_*", auto("#358a4a", "--contrast", "0.4", "--ao", "0.4", "--highlight", "0.4")), ("star_t", pal("#fff6c2,#ffe17a")), ("navy_*", auto("#3c4f70", *CLOTH)), ("white_*", FUR), ("orange_*", auto("#ee9a34")), ("dark_*", DARK), ("drop*", ICE), ("strap_*", LEATHER),
    ], {"slot": "back", "glow": {"anim_*": 7, "lit_*": 14, "star_t": 10}, "anim": (turn_wheel, 24, 3)}


def snow_queen_cape():
    ops = []
    for r in range(7):  # folds that widen downward
        half, y = 4.6 + r * .55 + r * r * .03, 5.4 - r * 2.8
        for k in range(9):
            w = half * 2 / 9; x = 8 - half + k * w
            ops.append(cube(f"cloth_{'aabbccc'[r]}{r}{k}", [x, y, 5.6], [x + w, y + 2.86, 6.5 + r * .2 + k % 2 * .7 + (4 - abs(k - 4)) * .1]))
        for s, x in (("l", 8 - half), ("r", 8 + half)): ops.append(cube(f"white_e{r}{s}", [x - .6, y, 5.45], [x + .6, y + 2.84, 7.2 + r * .2]))
    half = 4.6 + 7 * .55 + 49 * .03
    for k in range(9):
        w = half * 2 / 9; x = 8 - half + k * w; z = 8.2 + k % 2 * .7
        ops += [cube(f"white_hem{k}", [x, -13, 5.4], [x + w, -11, z]), cube(f"dark_s{k}", [x + w / 2 - .25, -12.4 + k % 2 * .4, z - .1], [x + w / 2 + .25, -11.6 + k % 2 * .4, z + .2])]
    def bar(n, a, b, d): return cube(f"flake_{n}", [8 - a, -1 - b, 8.1], [8 + a, -1 + b, 8.7 + (d == 0) * .06], d, [8, -1, 8.4])
    return ops + [
        # fur collar and the crystal crown behind the neck
        cube("white_c1", [2.4, 6.6, 5.2], [13.6, 9.4, 8.6]), cube("white_c2", [3.4, 6, 5.6], [12.6, 10, 9]), *both(cube("white_c3_l", [1.6, 6.4, 1.6], [4.2, 9, 7.4])),
        *(cube(f"ice_k{k}", [x - w, 8.6, 6.4], [x + w, 8.6 + h, 7.8], d, [x, 8.6, 7]) for k, (x, w, h, d) in enumerate(((8, 1.3, 9, 0), (5.4, 1.1, 8, 22.5), (10.6, 1.1, 8, -22.5), (3.4, .9, 5.6, 22.5), (12.6, .9, 5.6, -22.5)))), *(cube(f"ice_t{k}", [x - w, 8.6 + h, 6.7], [x + w, 10.4 + h, 7.5], d, [x, 8.6, 7]) for k, (x, w, h, d) in enumerate(((8, .7, 9, 0), (5.4, .6, 8, 22.5), (10.6, .6, 8, -22.5)))),
        cube("gem_k", [7.1, 11.6, 7.6], [8.9, 13.4, 8.4], 45, [8, 12.5, 8]),
        # the snowflake
        bar("a", 4.4, .45, 0), bar("b", .45, 4.4, 0), bar("c", 3.6, .42, 45), bar("d", .42, 3.6, 45), *(cube(f"flake_e{k}", [8 + a - w, -1 + b - h, 8.2], [8 + a + w, -1 + b + h, 8.85]) for k, (a, b, w, h) in enumerate(((3, 0, .4, 1.2), (-3, 0, .4, 1.2), (0, 3, 1.2, .4), (0, -3, 1.2, .4)))), cube("gem_c", [6.9, -2.1, 8.3], [9.1, .1, 9.5], 45, [8, -1, 8.9]),
        *both(cube("gold_br_l", [3, 5, 8], [4.8, 6.8, 9.4]), cube("gem_br_l", [3.4, 5.4, 9], [4.4, 6.4, 9.8]), cube("gold_ch_l", [4.6, 4.4, 8.3], [6.4, 5, 8.9], -22.5, [4.6, 5, 8.6]), cube("drop_l", [3.6, 3.2, 8.5], [4.2, 5.2, 9.1])), cube("gold_ch", [6, 3.6, 8.3], [10, 4.2, 8.92]),
        *(cube(f"star_{k}", [x, y, 7], [x + .6, y + .6, 8.6]) for k, (x, y) in enumerate(((2.8, -4), (12.6, -3.6), (1.8, -8.6), (4.6, -9.6), (7.7, -7.8), (10.8, -9.4), (13.6, -8)))),
    ], [
        ("cloth_a*", pal("#bfe6fa,#93cdf0,#6db0e2", "--contrast", "0.4", "--ao", "0.2", "--highlight", "0.2")), ("cloth_b*", pal("#86bfec,#5f9fdc,#4682c8", "--contrast", "0.4", "--ao", "0.2")), ("cloth_c*", pal("#5a8fd6,#3f6fbe,#3157a0", "--contrast", "0.4", "--ao", "0.3")), ("white_*", WHITE_FUR), ("dark_*", ["--color", "#39435c"]), ("ice_*", pal("#f4fcff,#cdf0fc,#9cd8f4,#6cb8e6", "--contrast", "0.4", "--highlight", "0.6")), ("gem_*", pal("#f0feff,#a0f0ff,#58cff8")), ("flake_*", pal("#ffffff,#e4f6ff,#c4e8fa")), ("gold_*", auto("#d3deec", "--contrast", "0.35", "--highlight", "0.7")), ("drop_*", ICE), ("star_*", SHINE),
    ], {"slot": "back", "glow": {"gem_*": 13}}


def snow_monkey_pack():
    stave = []
    for k in range(6): stave += [cube(f"oak_s{k}", [2.2 + k * 1.934, -7.6, 14 - k % 2 * .08], [4.134 + k * 1.934, .2 + k % 2 * .4, 15.2 + k % 2 * .1])]
    for k in range(5): stave += [cube(f"oak_w{k}_l", [1.2 - k % 2 * .1, -7.6, 5.7 + k * 1.7], [2.4, .2 + k % 2 * .4, 7.4 + k * 1.7])]
    side = [c for c in stave if c["name"].endswith("_l")]
    return [
        *stave[:6], *both(*side), cube("oak_bk", [2, -7.6, 5.7], [14, .4, 6.8]), cube("oak_fl", [2, -8.2, 6], [14, -7, 14.8]), cube("gold_h1", [1, -6.4, 5.65], [15, -5.2, 15.5]), cube("gold_h2", [1.02, -2, 5.67], [14.98, -.8, 15.48]), cube("water", [2.2, -2, 6.6], [13.8, -.6, 14.2]), *(cube(f"shine_w{k}", [x, -.65, z], [x + w, -.5, z + .5]) for k, (x, z, w) in enumerate(((3, 12.4, 2), (11, 13, 1.6), (11.6, 8, 1.6), (2.8, 8.4, 1.4)))),
        # the monkey soaks with its arms on the rim
        cube("fur_b", [4.4, -2, 7], [11.6, 4, 12.4]), cube("fur_bx", [3.8, -1.6, 8], [12.2, 3, 12]), cube("cream_b", [5.8, -1.6, 12], [10.2, 2.8, 13]), cube("fur_h", [3.6, 3.4, 7], [12.4, 11, 13.4]), cube("fur_hx", [2.8, 4.4, 8], [13.2, 9.8, 12.6]), cube("fur_hy", [4.8, 10.6, 8], [11.2, 12, 12.4]), *both(cube("fur_ch_l", [2.6, 3.6, 10.6], [5, 7.4, 13.8]), cube("fur_ch2_l", [3.4, 2.8, 11], [5.6, 5, 13.6])),
        cube("face_1", [5, 4.4, 13], [11, 9.2, 14.2]), cube("face_2", [4.6, 6.4, 13.05], [11.4, 9.6, 14]), cube("face_m", [6, 4, 13.6], [10, 6.4, 15.2]), cube("dark_n1", [7.2, 6.1, 14.9], [7.7, 6.6, 15.4]), cube("dark_n2", [8.3, 6.1, 14.9], [8.8, 6.6, 15.4]), cube("dark_m", [6.8, 4.9, 15], [9.2, 5.3, 15.4]), *both(cube("dark_e_l", [5.2, 7.2, 14], [7.2, 7.7, 14.5]), cube("dark_e2_l", [5.2, 6.8, 13.95], [5.7, 7.3, 14.45]), cube("dark_e3_l", [6.7, 6.8, 13.95], [7.2, 7.3, 14.45]), cube("pink_l", [4.8, 5.4, 13.9], [6.1, 6.3, 14.5]), cube("face_e_l", [1.9, 6, 9.6], [3.4, 8.6, 11.4]),
              cube("fur_arm_l", [2, -1, 11.4], [4.6, 1.6, 15]), cube("face_hand_l", [2.2, -1.4, 14.6], [4.8, 1.2, 16.4]), cube("dark_f_l", [3.2, -1.3, 16.2], [3.45, 0, 16.55])),
        # folded towel, a yuzu and a duck float by
        cube("white_t", [4.6, 11.8, 8.2], [11.4, 13.4, 12.8]), cube("white_t2", [5, 13.2, 8.6], [11, 14.6, 12.4]), cube("blue_t", [6, 11.9, 8.1], [6.9, 14.7, 12.9]), cube("blue_t2", [9.2, 11.9, 8.1], [10.1, 14.7, 12.9]), cube("yuzu_1", [11.4, -1, 9.2], [13.6, 1, 11.4]), cube("leaf_y", [12.2, .9, 10], [13.4, 1.5, 10.8]), cube("duck_b", [2.4, -1, 8.4], [4.6, .8, 11]), cube("duck_h", [2.6, .6, 9.4], [4.2, 2.2, 11]), cube("orange_d", [3, .9, 10.9], [3.8, 1.5, 11.6]),
        cube("snow_1", [.8, .2, 5.6], [4, 1.5, 8.4]), cube("snow_2", [11.8, .3, 12.2], [15.2, 1.4, 15.5]), cube("snow_3", [7, -8.8, 12.8], [12.6, -7.6, 16]), cube("snow_4", [.8, -8.6, 10.6], [3.8, -7.4, 15.4]), cube("snow_h", [5.6, 14.4, 9], [8.6, 15.2, 11.6]),
        *straps(),
    ], [
        ("oak_*", OAK), ("gold_*", GOLD), ("water", pal("#bff0f0,#92dce4,#6cc4d8", "--contrast", "0.4")), ("shine_*", SHINE), ("fur_*", pal("#cdb79c,#b69c7e,#957b60,#745d48", "--contrast", "0.45", "--ao", "0.3", "--highlight", "0.25", "--pattern", "grain", "--pattern-scale", "2", "--pattern-color", "#a2886a")), ("cream_*", CREAM), ("face_*", pal("#f2a08e,#e2806f,#c86658", "--contrast", "0.3", "--ao", "0.25")), ("dark_*", ["--color", "#3a2722"]), ("pink_*", auto("#f0606a")), ("white_*", FUR), ("blue_*", BLUE), ("yuzu_*", pal("#ffe26a,#fccb3c,#eeae28", "--highlight", "0.5")), ("leaf_*", LEAF), ("duck_*", pal("#ffe67a,#f8cc48")), ("orange_*", auto("#ee8a34")), ("snow_*", FUR), ("strap_*", LEATHER),
    ], {"slot": "back"}


def music_box():
    """A penguin dancer turns on a snowflake music box."""
    L = (-22.5, [8, 9.6, 13], "x")
    return [
        cube("blue_box", [2.8, 5, 3], [13.2, 9.2, 13]), cube("gold_r1", [2.5, 4.6, 2.7], [13.5, 5.6, 13.3]), cube("gold_r2", [2.5, 8.6, 2.7], [13.5, 9.6, 13.3]), *(cube(f"gold_f{k}", [x, 3.6, z], [x + 1.6, 4.8, z + 1.6]) for k, (x, z) in enumerate(((2.6, 2.8), (11.8, 2.8), (2.6, 11.6), (11.8, 11.6)))), cube("velvet", [3.4, 9.4, 3.6], [12.6, 9.9, 12.4]),
        cube("flake_1", [5.4, 6.8, 2.6], [10.6, 7.4, 3.2]), cube("flake_2", [7.7, 5.6, 2.62], [8.3, 8.6, 3.18]), cube("flake_3", [6.6, 6.8, 2.5], [9.4, 7.4, 3.1], 45, [8, 7.1, 2.8]), cube("flake_4", [6.6, 6.8, 2.48], [9.4, 7.4, 3.08], -45, [8, 7.1, 2.8]),
        # the lid stands open with a mirror in it
        cube("blue_lid", [2.8, 9.6, 12.4], [13.2, 19, 13.6], *L), cube("gold_l1", [2.4, 18.4, 12.2], [13.6, 19.4, 13.8], *L), cube("gold_l2", [2.4, 9.6, 12.25], [3.4, 19, 13.75], *L), cube("gold_l3", [12.6, 9.6, 12.25], [13.6, 19, 13.75], *L), cube("mirror", [4, 10.4, 12], [12, 17.8, 12.6], *L), cube("shine_1", [4.8, 15.6, 11.85], [6.4, 16.4, 12.2], *L), cube("shine_2", [4.8, 14.4, 11.85], [5.6, 15.2, 12.2], *L), cube("gold_heart", [7, 13, 13.4], [9, 15, 14.2], *L),
        # stage and dancer
        cube("gold_st", [5.2, 9.8, 5], [10.8, 10.6, 10.6]), cube("gold_st2", [5.8, 9.82, 4.4], [10.2, 10.55, 11.2]), cube("gold_pin", [7.7, 10.4, 7.5], [8.3, 12, 8.1]), cube("pink_tu1", [4.9, 12.4, 4.8], [11.1, 13.4, 10.8]), cube("pink_tu2", [5.5, 12.9, 4.2], [10.5, 13.8, 11.4]), cube("rose_tu", [5.8, 13.5, 5.6], [10.2, 14.4, 10]), cube("orange_f", [7.1, 11.5, 6.8], [8.9, 12.5, 8.8]),
        cube("navy_b", [6, 13.8, 6], [10, 16.6, 9.8]), cube("white_b", [6.5, 14, 5.6], [9.5, 16.4, 6.4]), cube("navy_h", [5.4, 16.4, 5.4], [10.6, 21, 10.2]), cube("white_f1", [5.9, 17, 5], [7.9, 19.6, 5.8]), cube("white_f2", [8.1, 17, 5], [10.1, 19.6, 5.8]), cube("dark_e1", [6.5, 17.9, 4.8], [7.3, 19, 5.4]), cube("dark_e2", [8.7, 17.9, 4.8], [9.5, 19, 5.4]), cube("shine_e1", [6.5, 18.5, 4.65], [6.9, 18.95, 5.2]), cube("shine_e2", [8.7, 18.5, 4.65], [9.1, 18.95, 5.2]), cube("orange_b", [7.3, 17, 4], [8.7, 17.8, 5.4]), cube("cheek_1", [5.8, 16.9, 4.9], [6.6, 17.5, 5.5]), cube("cheek_2", [9.4, 16.9, 4.9], [10.2, 17.5, 5.5]),
        *both(cube("navy_w_l", [3.4, 15.6, 7], [6.4, 16.8, 9], -45, [6.2, 16, 8]), cube("gold_c_l", [5.6, 20.8, 6], [6.6, 22.6, 7])), cube("gold_c", [5.5, 20.4, 5.3], [10.5, 21.3, 10.3]), cube("gold_c2", [7.4, 20.8, 5.2], [8.6, 23.2, 6.4]), cube("ruby", [7.6, 21.2, 4.9], [8.4, 22, 5.5]),
        # the key, notes on the air, snow on the corners
        cube("gold_k1", [13, 6.6, 7.6], [15.4, 7.4, 8.4]), cube("gold_k2", [15, 5.4, 6.4], [15.8, 8.6, 9.6]), cube("blue_k", [14.95, 6.4, 7.4], [15.85, 7.6, 8.6]),
        *(c for k, (x, y, z) in enumerate(((3.6, 15.4, 5.4), (12.6, 17.6, 5), (3, 21, 8))) for c in (cube(f"note_{k}a", [x - .8, y, z], [x + .3, y + .9, z + .7]), cube(f"note_{k}b", [x + .1, y + .2, z + .1], [x + .4, y + 2.8, z + .6]), cube(f"note_{k}c", [x + .3, y + 2, z + .12], [x + 1.3, y + 2.75, z + .58]))),
        cube("snow_1", [2.2, 9.5, 2.5], [4.4, 10.4, 5]), cube("snow_2", [11.4, 9.5, 9.8], [13.8, 10.3, 12]), cube("snow_3", [8.6, 19.2, 12.1], [13, 20.2, 13.9], *L),
    ], [
        ("blue_*", auto("#3f6fb8", "--contrast", "0.3", "--highlight", "0.5", "--ao", "0.3")), ("gold_*", GOLD), ("velvet", auto("#a8323c", *CLOTH)), ("flake_*", pal("#ffffff,#d8f0fc")), ("mirror", pal("#eefaff,#c8e8f6,#a2d2ec", "--contrast", "0.4")), ("shine_*", SHINE), ("pink_*", pal("#ffdbe6,#f8bcd0,#ea9cb8", "--contrast", "0.35")), ("rose_tu", auto("#e0688c")), ("orange_*", auto("#ee9a34")), ("navy_*", auto("#3c4f70", *CLOTH)), ("white_*", FUR), ("dark_*", DARK), ("cheek_*", PINK), ("ruby", BERRY), ("note_*", pal("#fff2b0,#ffd868")), ("snow_*", FUR),
    ], {"slot": "hand", "hold": "cup", "glow": {"note_*": 11}}


def moon_rabbit_balloon():
    """The rabbit in the moon pounds rice cakes."""
    def at(y): return math.sqrt(9.2 ** 2 - (y - 2.6) ** 2)
    moon = [c for k in range(9) for c in ring(f"moon_{k}", -6.6 + k * 2.05, 2.1, at(min(max(-5.6 + k * 2.05, -5), 10)))]
    M = (22.5, [5.6, 16, 5])
    return [
        *moon, *(cube(f"dim_{k}", [x - a, y - a, 8 - at(y) - .25], [x + a, y + a, 8 - at(y) + 2]) for k, (x, y, a) in enumerate(((5.4, 4.6, 1.5), (10.4, 1, 1.9), (6, -1.4, 1), (9.4, 6, .9), (9.6, -3.4, .8)))), *(cube(f"dim_b{k}", [x - a, y - a, 6 + at(y)], [x + a, y + a, 8.25 + at(y)]) for k, (x, y, a) in enumerate(((5.6, 4.4, 1.7), (10, .4, 1.4), (9.6, 6, .9)))), *both(cube("dim_s_l", [-1.3, 2, 6.6], [1, 5, 9.6]), cube("dim_s2_l", [-.9, -1.8, 8.8], [1, .2, 10.8])),
        cube("snow_m1", [2.4, 10.6, 3.4], [13.6, 12.2, 13.8]), cube("snow_m2", [4.4, 12, 8.6], [11.6, 12.9, 13]),
        # mortar with dough
        cube("oak_m1", [1.8, 12, 2.2], [7, 13.4, 7.4]), cube("oak_m2", [2.4, 13.2, 2.8], [6.4, 15, 6.8]), cube("oak_m3", [1.6, 14.8, 2], [7.2, 17, 7.6]), cube("dough_1", [2.2, 16.6, 2.6], [6.6, 17.8, 7]), cube("dough_2", [3, 17.6, 3.4], [5.8, 18.5, 6.2]),
        # rabbit
        cube("fur_b", [8.2, 12, 4.4], [13.8, 17, 9.8]), cube("fur_bx", [7.8, 12.2, 5.4], [14.2, 15.8, 9.2]), cube("red_v", [7.9, 14, 4.2], [14.1, 17.2, 10]), cube("gold_v", [10.6, 14.6, 3.9], [11.4, 16.8, 4.5]), cube("fur_h", [7.4, 16.8, 3], [14.6, 22.6, 9.4]), cube("fur_hx", [6.9, 17.6, 4], [15.1, 21.8, 8.6]), cube("white_mz", [9.4, 17, 2.2], [12.6, 19.2, 3.6]), cube("nose", [10.5, 18.5, 1.9], [11.5, 19.2, 2.8]),
        *(cube(f"{n}{k}", [a, *b], [a + w, *c]) for n, w, b, c, xs in (("dark_e", 1.2, (18.8, 2.6), (20.8, 3.6), (8.4, 12.4)), ("shine_", .55, (20, 2.4), (20.6, 3), (8.5, 12.5)), ("pink_c", 1.3, (17.5, 2.7), (18.4, 3.6), (7.8, 12.9)), ("fur_e", 2.2, (22, 5), (29, 6.8), (8, 11.8)), ("pink_e", 1.2, (22.8, 4.7), (28.2, 5.4), (8.5, 12.3)), ("fur_f", 2.4, (11.6, 2.6), (13.2, 6), (8.2, 11.4)))  for k, a in enumerate(xs)),
        cube("fur_tail", [9.8, 12.4, 9.4], [12.4, 15, 11.6]), cube("fur_a1", [5.8, 14.6, 4], [8.8, 16.4, 6], 22.5, [8.6, 15.4, 5]), cube("fur_a2", [13.2, 14.2, 3.2], [15, 16, 6.6]),
        # mallet
        cube("pole_1", [5.2, 14.4, 4.6], [6, 23, 5.4], *M), cube("pole_h", [3.8, 22.4, 2.6], [7.4, 25.8, 7.4], *M), cube("gold_hb", [3.7, 23.6, 2.5], [7.5, 24.6, 7.5], *M),
        # a plate of rice cakes, stars
        cube("plate", [9.6, 12.1, -.4], [14.4, 12.9, 3]), *(cube(f"cake{k}_{n}", [x - .9, y, z - .9], [x + .9, y + 1.3, z + .9]) for k, (n, x, y, z) in enumerate((("w", 10.8, 12.8, 1.2), ("p", 13, 12.8, 1.3), ("g", 11.9, 14, 1.3)))),
        *(c for k, (x, y, z) in enumerate(((-1, 13, 4), (17, 14, 9), (0, -5, 5), (16, -4.6, 8))) for c in (cube(f"star_{k}a", [x - .9, y - .9, z - .35], [x + .9, y + .9, z + .35]), cube(f"star_{k}b", [x - .9, y - .9, z - .33], [x + .9, y + .9, z + .33], 45, [x, y, z]))),
    ], [
        ("moon_*", pal("#fff3b8,#ffe48a,#f8cf66,#e8b64c", "--contrast", "0.4", "--ao", "0.2")), ("dim_*", auto("#e6b552", "--contrast", "0.3")), ("snow_*", FUR), ("oak_*", OAK), ("dough_*", pal("#fffdf6,#f2e8dc")), ("fur_*", WHITE_FUR), ("red_v", RED), ("gold_*", GOLD), ("white_*", FUR), ("nose", auto("#d9707c")), ("dark_*", ["--color", "#3a2030"]), ("shine_*", SHINE), ("pink_*", PINK), ("pole_*", auto("#b98452", "--contrast", "0.35", "--highlight", "0.4")), ("plate", BLUE), ("cake?_w", pal("#fffdf8,#ece2d4")), ("cake?_p", pal("#fbd0da,#eeaebc")), ("cake?_g", pal("#cfe8b0,#a8cc80")), ("star_*", pal("#fff6c2,#ffe17a,#f5c542")),
    ], {"slot": "balloon", "scale": 2, "lift": -12, "glow": {"star_*": 12}}


def santa_airship_balloon():
    hull = []
    for k, (z0, z1, r) in enumerate(((-7, -4.8, 2.2), (-5, -2.4, 4), (-2.6, 1, 5.4), (.8, 5, 6.2), (4.8, 10, 6.6), (9.8, 14, 6), (13.8, 17.4, 4.8), (17.2, 20, 3.2))):
        hull += [cube(f"{n}_h{k}{s}", [8 - a, 14 - b, z0 + d], [8 + a, 14 + b, z1 - d]) for n, s, a, b, d in (("red", "a", r * .8, r * .8, 0), ("cream", "x", r, r * .5, .03), ("cream", "z", r * .5, r, .06))]
    T = (22.5, [8, 14, 16], "x")
    return [
        *hull, cube("gold_nose", [7.2, 13.2, -8.4], [8.8, 14.8, -6.8]), *(c for s, z, r in (("a", 1.8, 6.45), ("b", 8.4, 6.85)) for c in (cube(f"gold_b{s}1", [8 - r * .8, 14 - r * .8, z], [8 + r * .8, 14 + r * .8, z + .9]), cube(f"gold_b{s}2", [8 - r, 14 - r * .5, z + .02], [8 + r, 14 + r * .5, z + .88]), cube(f"gold_b{s}3", [8 - r * .5, 14 - r, z + .04], [8 + r * .5, 14 + r, z + .86]))),
        # fins
        cube("green_f1", [7.3, 16, 16.2], [8.7, 22.4, 21.4]), cube("gold_f1", [7.2, 21.8, 16], [8.8, 22.8, 21.8]), *both(cube("green_f2_l", [.4, 13.4, 16.2], [6, 14.7, 21.2]), cube("gold_f2_l", [-.4, 13.3, 16], [.8, 14.8, 21.6])), cube("green_f3", [7.35, 7.4, 16.2], [8.65, 12, 20.6]),
        # wreath emblem both sides
        *both(*(cube(f"leaf_{k}_l", [1, 14 + 2.2 * math.sin(k * math.pi / 4) - .8, 6 + 2.2 * math.cos(k * math.pi / 4) - .8], [1.8 - k % 2 * .1, 14 + 2.2 * math.sin(k * math.pi / 4) + .8, 6 + 2.2 * math.cos(k * math.pi / 4) + .8]) for k in range(8)), cube("berry_w_l", [.8, 11.2, 5.3], [1.6, 12.6, 6.7])),
        # gondola
        cube("oak_g", [4.8, 1, 1.6], [11.2, 5, 12.4]), cube("oak_gx", [4.2, 4.2, 1], [11.8, 5.4, 13]), cube("oak_gb", [5.6, .2, 2.6], [10.4, 1.4, 11.4]), cube("gold_gl", [4.6, 2.6, 1.4], [11.4, 3.2, 12.6]), *(cube(f"iron_r{k}", [x, 5, z], [x + .4, 9.6, z + .4]) for k, (x, z) in enumerate(((4.6, 2), (11, 2), (4.6, 11.6), (11, 11.6)))), *both(*(cube(f"lit_w{k}_l", [4.5, 1.5, 3 + k * 3], [5, 2.5, 4.6 + k * 3]) for k in range(3))),
        # Santa at the helm, a deer behind
        cube("red_sb", [6, 5, 3], [10, 7.6, 6.4]), cube("skin", [6.2, 7.2, 2.6], [9.8, 10, 6.2]), cube("white_bd", [5.8, 5.8, 1.8], [10.2, 8.2, 3.6]), cube("white_bd2", [6.8, 5, 1.7], [9.2, 6.2, 3.2]), cube("pink_n", [7.6, 7.9, 1.6], [8.4, 8.6, 2.8]), cube("dark_s1", [6.7, 8.6, 2.4], [7.2, 9.2, 3]), cube("dark_s2", [8.8, 8.6, 2.4], [9.3, 9.2, 3]), cube("white_hh", [5.9, 9.5, 2.3], [10.1, 10.6, 6.5]),
        cube("deer_h", [6.4, 5.4, 8], [9.6, 8.4, 11]), cube("berry_n", [7.5, 6.2, 7.3], [8.5, 7, 8.2]), cube("dark_d1", [6.7, 7.2, 7.8], [7.2, 7.8, 8.4]), cube("dark_d2", [8.8, 7.2, 7.8], [9.3, 7.8, 8.4]),
        cube("iron_p1", [7.5, 2, 12.4], [8.5, 3, 14.4]), cube("gold_p2", [7.2, -.6, 14.2], [8.8, 5.6, 14.8], 22.5, [8, 2.5, 14.5]), cube("gold_p3", [4.9, 1.7, 14.22], [11.1, 3.3, 14.78], 22.5, [8, 2.5, 14.5]),
        # presents hang from ropes, snow on top
        *(c for k, (n, x, y, z) in enumerate((("blue", 2, -3.4, 4), ("violet", 11.4, -4.4, 5), ("green", 7, -5.4, 10))) for c in (cube(f"{n}_g{k}", [x, y, z], [x + 2.8, y + 2.8, z + 2.8]), cube(f"gold_g{k}", [x + 1, y - .06, z - .06], [x + 1.8, y + 2.86, z + 2.86]), cube(f"iron_s{k}", [x + 1.3, y + 2.8, z + 1.3], [x + 1.5, [4.4, 4.4, .6][k], z + 1.5]))),
        cube("snow_1", [5.2, 20.2, 3], [10.8, 21.4, 9.6]), cube("snow_2", [6, 19.4, 10], [10, 20.6, 13.4]), cube("snow_3", [6.4, 18.6, -1.6], [9.4, 20, 1.6]),
        *both(*(cube(f"{c}_l{k}_l", [1.9 + k % 2 * .2, 9.2 - k % 2 * .6, 1 + k * 2.2], [2.9 + k % 2 * .2, 10.2 - k % 2 * .6, 2 + k * 2.2]) for k, c in enumerate(("lit", "ruby", "lit", "jade", "lit")))),
    ], [
        ("red_*", auto("#c2343c", "--contrast", "0.3", "--ao", "0.25", "--highlight", "0.4")), ("cream_*", CREAM), ("gold_*", GOLD), ("green_*", auto("#3c8a4a", "--contrast", "0.3", "--highlight", "0.4")), ("leaf_*", LEAF), ("berry_*", BERRY), ("oak_*", OAK), ("iron_*", IRON), ("lit_*", LAMP), ("skin", pal("#f7d2b4,#eabd9a")), ("white_*", FUR), ("pink_n", PINK), ("dark_*", DARK), ("deer_*", auto("#a87246", "--contrast", "0.35")), ("blue_*", BLUE), ("violet_*", auto("#7a5ab8", *CLOTH)), ("snow_*", FUR), ("ruby_*", auto("#ff5a5a", "--highlight", "0.6")), ("jade_*", auto("#5fd08a", "--highlight", "0.6")),
    ], {"slot": "balloon", "scale": 2, "lift": -12, "glow": {"lit_*": 14, "ruby_*": 9, "jade_*": 9}}


def axolotl_balloon():
    T = (22.5, [8, 6, 13], "x")
    gill = []
    for k, (y, d, l) in enumerate(((13, -22.5, 6.4), (10.2, 0, 7), (7.4, 22.5, 5.8))):  # three feathery gills a side
        o = [2.6, y, 4.4]
        gill += [cube(f"gill_{k}_l", [2.8 - l, y - .6, 3.8], [3, y + .6, 5], d, o), *(cube(f"frill_{k}{j}_l", [2.8 - l + j * 1.5, y - 1.5, 3.9], [3.7 - l + j * 1.5, y + 1.6, 4.9], d, o) for j in range(int(l // 1.7)))]
    return [
        cube("skin_h", [2.8, 5.6, -1], [13.2, 14, 7.4]), cube("skin_hx", [2, 6.8, 0], [14, 12.8, 6.6]), cube("skin_hy", [4, 13.6, .2], [12, 15, 6.6]), cube("skin_hz", [3.8, 6.4, -1.8], [12.2, 12.8, 0]), cube("belly_j", [4.2, 5, -.8], [11.8, 6.4, 6]), cube("skin_b", [4.4, 4.4, 6.4], [11.6, 10.6, 14]), cube("skin_bx", [3.8, 5, 7.4], [12.2, 9.4, 13]), cube("belly_b", [5.2, 3.8, 6.6], [10.8, 5, 13.4]),
        cube("skin_t1", [5.8, 5, 13], [10.2, 8.8, 18], *T), cube("skin_t2", [6.6, 5.4, 17.6], [9.4, 8.2, 22], *T), cube("fin_t1", [7.5, 8, 10.6], [8.5, 11.4, 20], *T), cube("fin_t2", [7.45, 3.6, 16], [8.55, 10, 24], *T), cube("fin_b", [7.4, 10.4, 8], [8.6, 12.2, 13]),
        *both(*gill, cube("dark_e_l", [3.9, 9.2, -2.15], [5.7, 11.4, -1.2]), cube("shine_l", [4, 10.4, -2.35], [4.7, 11.2, -1.6]), cube("blush_l", [3.2, 7.4, -2.05], [5, 8.6, -1]), cube("dark_m_l", [6, 8.2, -2.1], [6.6, 8.8, -1.6]), cube("spot_1_l", [3.6, 14.3, 3.6], [4.8, 14.8, 4.8]),
              cube("skin_a_l", [2.6, 3, 1.6], [5, 6.4, 4.4]), cube("skin_f_l", [1.9, 1.9, .4], [5.1, 3.4, 4]), cube("skin_l_l", [2.4, 2.8, 10.6], [4.8, 6, 13.2]), cube("skin_lf_l", [1.6, 1.9, 9.4], [4.8, 3.2, 12.8])),
        cube("dark_m", [6.5, 7.8, -2.1], [9.5, 8.35, -1.6]),
        *(cube(f"spot_{k}b", [x, 10.5, z], [x + 1.2, 10.95, z + 1.2]) for k, (x, z) in enumerate(((5.2, 8), (9.4, 9.4), (5.6, 11.6)))),
        # a star fish friend in its paws
        cube("star_a", [6.4, 2, -2.4], [9.6, 5.2, -1.2]), cube("star_b", [6.4, 2, -2.35], [9.6, 5.2, -1.25], 45, [8, 3.6, -1.8]), cube("dark_s1", [7.2, 3.8, -2.65], [7.6, 4.4, -2.2]), cube("dark_s2", [8.4, 3.8, -2.65], [8.8, 4.4, -2.2]),
        # bobble hat and scarf
        cube("blue_h1", [4.2, 14.4, .4], [11.8, 17, 7]), cube("blue_h2", [5.2, 16.8, 1.4], [10.8, 18.8, 6]), cube("white_h", [3.8, 14, 0], [12.2, 15.6, 7.4]), cube("white_pm", [6.6, 18.6, 2.3], [9.4, 21.2, 5.1]), *(cube(f"white_z{k}", [4.6 + k * 1.9, 15.9 + k % 2 * .5, .2], [5.5 + k * 1.9, 16.6 + k % 2 * .5, .8]) for k in range(4)),
        cube("red_s", [3.6, 4.6, 5.8], [12.4, 10.8, 8]), cube("red_st", [2.4, 3.4, 6.2], [4, 8.2, 7.6]), cube("white_st", [2.3, 4.2, 6.1], [4.1, 5, 7.7]),
        *(cube(f"bub_{k}", [x - r, y - r, z - r], [x + r, y + r, z + r]) for k, (x, y, z, r) in enumerate(((1, 1, -1, .7), (14.8, 2.4, -2, .9), (15.6, 5, -1.4, .5), (13, 20, 1, .7), (14.4, 21.8, 2, .45)))),
    ], [
        ("skin_*", pal("#ffd9e4,#fbc0d2,#f0a4bc,#de88a6", "--contrast", "0.35", "--ao", "0.25", "--highlight", "0.35")), ("belly_*", pal("#fff0f2,#fbdce4")), ("gill_*", auto("#e26a98", "--contrast", "0.3")), ("frill_*", pal("#f58cb4,#dd5f94,#c04480", "--contrast", "0.4", "--highlight", "0.4")), ("fin_*", pal("#f9a8c6,#ea82ac,#d4648f", "--contrast", "0.35")), ("dark_*", ["--color", "#3a2438"]), ("shine_*", SHINE), ("blush_*", auto("#f5789c")), ("spot_*", auto("#ec8fb0")), ("star_*", pal("#ffe58c,#fccb54,#eeac34", "--highlight", "0.4")), ("blue_*", BLUE), ("white_*", FUR), ("red_*", RED), ("bub_*", pal("#f2fcff,#c8ecfa,#a0daf4", "--highlight", "0.6")),
    ], {"slot": "balloon", "scale": 2, "lift": -12}


ITEMS = [frost_wizard_hat, camellia_crown, hedgehog_hat, ferris_wheel_pack, snow_queen_cape, snow_monkey_pack, music_box, moon_rabbit_balloon, santa_airship_balloon, axolotl_balloon]

if __name__ == "__main__":
    for it in ITEMS:
        if len(sys.argv) < 2 or it.__name__ in sys.argv[1:]: build(it)
