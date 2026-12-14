"""Third batch of cosmetics. Same rules and coordinates as build.py, which does the work.
Usage: python winter_set2.py [id ...]"""
import math, sys

from build import BERRY, CLOTH, FUR, GOLD, ICE, LEAF, auto, build, cube, pal, straps
from winter_set import FIRE, LEATHER, RED, mirror

DARK = ["--color", "#2b2f3a"]
SHINE = ["--color", "#ffffff"]
PINK = auto("#e79aa0", "--contrast", "0.2")
WOOD = auto("#8a5f3c", "--contrast", "0.4", "--pattern", "stripes-v", "--pattern-scale", "4", "--pattern-color", "#6b452b", "--highlight", "0.3", "--ao", "0.3")
WHITE_FUR = pal("#fdfcf8,#eef0f2,#dbe2ea,#c2cddb", "--contrast", "0.45", "--ao", "0.35", "--highlight", "0.2", "--pattern", "grain", "--pattern-scale", "2", "--pattern-color", "#cdd7e2")


def both(*cubes):
    return [*cubes, *map(mirror, cubes)]


def rise_steam(px, rects, i, n):
    """Puffs drift up and thin out; every puff travels the sheet once per loop."""
    for c, name in enumerate(sorted(rects)):
        for x0, y0, x1, y1 in rects[name].values(): px[y0:y1, x0:x1] = 0
        for f in ("north", "south") if name[-1] in "ns" else ("west", "east"):
            x0, y0, x1, y1 = rects[name][f]
            w, h = x1 - x0, y1 - y0
            for k in range(4):
                t = (i / n + k / 4 + c * .13) % 1  # 0 at the water, 1 at the top
                r = 2 if t < .6 else 1
                cx, cy = (k * 5 + c * 3) % max(1, w - 4) + 2 + round(1.5 * math.sin(2 * math.pi * (t + k / 4))), round((h - 1) * (1 - t))
                for y in range(max(0, cy - r + 1), min(h, cy + r)):
                    for x in range(max(0, cx - r), min(w, cx + r)):
                        if abs(x - cx + .5) + abs(y - cy) <= r + .5: px[y0 + y, x0 + x] = (250, 252, 255, int(200 - 120 * t))


def flow_aurora(px, rects, i, n):
    """Aurora colours run from the top of the wing to the tips, one full cycle per loop."""
    ramp = [(96, 240, 176), (84, 226, 214), (92, 176, 246), (146, 128, 250), (214, 132, 238), (146, 128, 250), (92, 176, 246), (84, 226, 214)]
    for name, faces in rects.items():
        k = int(name[-1])
        for x0, y0, x1, y1 in faces.values():
            for y in range(y0, y1):
                for x in range(x0, x1):
                    v = ((y - y0) // 2 * .018 + k * .07 - i / n + .02 * math.sin(x * 2.1 + y * .7)) % 1 * len(ramp)
                    a, b, t = ramp[int(v)], ramp[(int(v) + 1) % len(ramp)], round(v % 1 * 3) / 3
                    lit = .22 if x in (x0, x1 - 1) or (x * 7 + y * 3) % 23 == 0 else 0  # pale feather edges and sparkles
                    px[y, x] = (*(int((p + (q - p) * t) * (1 - lit) + 255 * lit) for p, q in zip(a, b)), 255)


def polar_bear_hat():
    return [
        cube("fur_top", [3, 11.6, 3], [13, 14.2, 13]), cube("fur_back", [3.2, 3.5, 11.9], [12.8, 12, 13.3]),
        *both(cube("fur_side_l", [2.7, 4.5, 5.5], [3.95, 12.1, 12.6]), cube("fur_paw_l", [2.2, 1.5, 4.4], [4.2, 6.5, 7.4]), cube("pad_l", [2.6, 2, 4.1], [3.8, 3.4, 5]),
              cube("fur_ear_l", [2.9, 17.6, 6], [6, 20.8, 8]), cube("pink_ear_l", [3.6, 18, 5.7], [5.3, 20, 6.5]),
              cube("eye_l", [4.9, 16.3, 1.9], [6.2, 17.8, 3]), cube("shine_l", [4.8, 17.2, 1.75], [5.4, 17.9, 2.5]), cube("blush_l", [3.9, 14.9, 2.05], [5.2, 15.9, 3])),
        cube("fur_head", [3.5, 13.8, 2.3], [12.5, 19, 11.3]), cube("fur_head_x", [3, 14.4, 3.4], [13, 18.2, 10.4]), cube("fur_crown", [4.6, 18.5, 3.8], [11.4, 19.8, 10]),
        cube("muzzle", [5.6, 13.9, .2], [10.4, 16.6, 2.8]), cube("nose", [7, 15.6, -.4], [9, 17, 1]), cube("mouth", [7.7, 14.3, 0], [8.3, 15.4, .8]),
        cube("scarf", [2.6, 12.4, 2], [13.4, 14, 13.5]), cube("scarf_tail", [9.6, 8.6, 1.5], [11.8, 13.3, 2.6]), cube("white_stripe", [9.5, 9.6, 1.4], [11.9, 10.6, 2.7]),
        cube("snow", [6.5, 19.3, 5.6], [10.2, 20.7, 9]),
    ], [
        ("fur_*", WHITE_FUR), ("muzzle", pal("#fffdf6,#f5efe2,#e6dccb")), ("pink_*", PINK), ("blush_*", PINK), ("nose", DARK), ("mouth", DARK), ("eye_*", DARK), ("shine_*", SHINE),
        ("pad_*", auto("#6d7482")), ("scarf*", RED), ("white_stripe", FUR), ("snow", FUR),
    ], {}


def snowy_owl():
    return [
        cube("twig_a", [3, 11, 3], [13, 12.8, 13]), cube("twig_b", [2.4, 11.4, 4.6], [13.6, 12.7, 11.4]), cube("twig_c", [4.6, 11.35, 2.4], [11.4, 12.65, 13.6]),
        cube("twig_d", [1.6, 12.2, 3.6], [6.6, 12.9, 4.3], 22.5, [4, 12.5, 4], "y"), cube("twig_e", [9, 12.2, 12], [14.4, 12.95, 12.7], 22.5, [12, 12.5, 12.4], "y"),
        cube("snow_nest", [3.8, 12, 3.9], [12.1, 13.2, 12.2]),
        cube("owl_body", [5, 12.8, 5.2], [11, 18, 10.6]), cube("owl_chest", [5.6, 13, 4.6], [10.4, 17.4, 6]), cube("owl_tail", [6.3, 13, 10], [9.7, 14.4, 13.8], 22.5, [8, 13.6, 10.4], "x"),
        cube("owl_head", [4.4, 17.3, 4.4], [11.6, 22.2, 10.8]), cube("owl_head_x", [4, 18, 5.3], [12, 21.5, 10]),
        *both(cube("wing_l", [3.9, 13.2, 6], [5.3, 17.6, 11.6]), cube("wing_tip_l", [4.1, 12.5, 9.8], [5.2, 15, 13.1]), cube("disc_l", [4.9, 17.8, 3.9], [7.9, 21.4, 4.9]),
              cube("gold_eye_l", [5.4, 18.7, 3.6], [7.2, 20.5, 4.5]), cube("pupil_l", [5.9, 19, 3.4], [6.8, 20.2, 4.2]), cube("shine_l", [5.75, 19.8, 3.25], [6.25, 20.35, 4]),
              cube("owl_brow_l", [4.7, 20.6, 3.3], [7.8, 21.5, 4.6], 22.5, [7.8, 20.8, 4]), cube("foot_l", [5.9, 12.6, 3.7], [7.4, 13.5, 5.4])),
        cube("beak", [7.4, 18, 3.1], [8.6, 19.5, 4.4]),
        cube("brim", [5.2, 21.7, 5.2], [10.8, 23, 10.4]), cube("cap1", [5.8, 22.8, 5.7], [10.2, 24.8, 9.9]), cube("cap2", [6.6, 24.4, 6.4], [10, 26.4, 9.2], -22.5, [8, 24.6, 8]), cube("cap3", [9, 24.3, 6.9], [12, 25.9, 8.7], -22.5, [9.5, 25.5, 8]),
        cube("pom", [11.3, 22.9, 6.8], [13.3, 24.9, 8.8]),
    ], [
        ("twig_*", auto("#7c5a3e", "--contrast", "0.6", "--pattern", "grain", "--pattern-scale", "2", "--ao", "0.4")), ("snow_nest", FUR),
        ("owl_*", WHITE_FUR), ("owl_body", pal("#fdfcf8,#eef0f2,#dbe2ea", "--pattern", "spots", "--pattern-scale", "3", "--pattern-color", "#8d98a8", "--ao", "0.3")),
        ("owl_chest", pal("#ffffff,#f1f3f5,#dfe5ec", "--pattern", "spots", "--pattern-scale", "3", "--pattern-color", "#9aa5b5")),
        ("wing_*", pal("#f3f5f7,#dde4eb,#c6d0dc", "--pattern", "spots", "--pattern-scale", "3", "--pattern-color", "#7f8b9c", "--ao", "0.3")), ("disc_*", pal("#ffffff,#f1f3f5,#dfe5ec")),
        ("gold_eye_*", pal("#ffe26a,#f8c437,#e0a020")), ("pupil_*", DARK), ("shine_*", SHINE), ("beak", auto("#4d4a50", "--highlight", "0.5")), ("foot_*", auto("#d99a3a")),
        ("brim", FUR), ("pom", FUR), ("cap*", RED),
    ], {}


def christmas_cake_hat():
    ops = [
        cube("plate", [1.6, 10, 1.6], [14.4, 10.8, 14.4]), cube("sponge_a", [3, 10.7, 3], [13, 14.4, 13]), cube("sponge_x", [2.5, 10.75, 4.4], [13.5, 14.35, 11.6]), cube("sponge_z", [4.4, 10.65, 2.5], [11.6, 14.3, 13.5]),
        cube("jam_a", [2.9, 12.1, 2.9], [13.1, 13, 13.1]), cube("jam_x", [2.4, 12.15, 4.3], [13.6, 12.95, 11.7]), cube("jam_z", [4.3, 12.05, 2.4], [11.7, 12.9, 13.6]),
        cube("cream_a", [2.7, 14, 2.7], [13.3, 15.2, 13.3]), cube("cream_x", [2.2, 14.05, 4.1], [13.8, 15.1, 11.9]), cube("cream_z", [4.1, 13.95, 2.2], [11.9, 15.05, 13.8]),
        cube("sponge_top", [4.8, 15, 4.8], [11.2, 18, 11.2]), cube("jam_top", [4.7, 16.1, 4.7], [11.3, 16.9, 11.3]), cube("cream_top", [4.4, 17.6, 4.4], [11.6, 18.7, 11.6]),
        cube("choco", [5.6, 15.2, 3.2], [10.4, 17.6, 3.9], -22.5, [8, 15.2, 3.5], "x"), cube("gold_text", [6.3, 16, 3], [9.7, 16.8, 3.6], -22.5, [8, 15.2, 3.5], "x"),
        cube("red_big", [6.7, 18.5, 6.7], [9.3, 21, 9.3]), cube("red_tip", [7.3, 20.8, 7.3], [8.7, 21.8, 8.7]), cube("white_hat", [6.4, 18.4, 6.4], [9.6, 19.2, 9.6]),
        cube("holly_a", [4.6, 18.5, 5], [7.2, 19.3, 6.6], 22.5, [6, 19, 6], "y"), cube("holly_b", [9, 18.5, 4.9], [11.4, 19.35, 6.5], -22.5, [10, 19, 6], "y"), cube("berry", [7.5, 18.5, 4.9], [8.8, 19.8, 6.2]),
    ]
    for i, (x, z) in enumerate(((3.8, 2.6), (12.2, 2.6), (3.3, 8), (12.7, 8), (3.8, 12.7), (8, 13), (12.2, 12.7))):  # whipped cream with strawberries
        ops += [cube(f"cream_dot{i}", [x - 1.2, 14.9, z - 1.2], [x + 1.2, 16, z + 1.2]), cube(f"red_dot{i}", [x - .8, 15.8, z - .8], [x + .8, 17.3, z + .8])]
    for i, (x, z, y) in enumerate(((4.9, 2.35, 12.6), (7.4, 2.3, 13), (10, 2.35, 12.3), (2.35, 6, 12.7), (2.3, 9.5, 12.9), (13.1, 5.4, 12.4), (13.15, 9.3, 12.9))):  # cream running down
        ops.append(cube(f"cream_drip{i}", [x, y, z - .3], [x + .9, 14.2, z + .6]))
    for i, (x, z) in enumerate(((5.5, 10.2), (10.4, 10.2))):
        ops += [cube(f"candle{i}", [x - .4, 18.5, z - .4], [x + .4, 21.5, z + .4]), cube(f"flame{i}", [x - .45, 21.4, z - .45], [x + .45, 23, z + .45])]
    return ops, [
        ("plate", pal("#f4f8fb,#dfe8f0,#c6d4e1", "--border", "1", "--border-color", "#e0b040")), ("sponge_*", auto("#e6b76c", "--contrast", "0.35", "--ao", "0.25")), ("jam_*", auto("#c43a44", "--highlight", "0.4")),
        ("cream_*", pal("#fffdf7,#fbf3e6,#f0e4d2", "--contrast", "0.3", "--ao", "0.2", "--highlight", "0.3")), ("white_hat", FUR), ("choco", auto("#5b3626", "--highlight", "0.4")), ("gold_text", GOLD),
        ("red_*", ["--color", "#d93a42", "--palette", "auto", "--cluster", "1", "--pattern", "spots", "--pattern-scale", "2", "--pattern-color", "#f2a08a", "--highlight", "0.4"]), ("holly_*", LEAF), ("berry", BERRY),
        ("candle*", ["--color", "#f3eeea", "--pattern", "stripes", "--pattern-scale", "2", "--pattern-color", "#5aa0d8"]), ("flame*", FIRE),
    ], {"glow": {"flame*": 15}}


def yeti_head():
    return [
        cube("fur_core", [3.1, 3.2, 3.6], [12.9, 13.6, 13]), cube("fur_x", [2.4, 4.4, 5], [13.6, 12.4, 12]), cube("fur_top", [4.2, 13, 4.2], [11.8, 15, 11.8]),
        cube("face", [4.1, 4.6, 2.6], [11.9, 11, 4]), cube("fur_brow", [3.5, 9.9, 1.7], [12.5, 12.2, 4.2]), cube("fur_fringe", [5.6, 11.6, 2.1], [10.4, 14, 5]),
        cube("fur_chin", [4, 1.9, 2.4], [12, 4.9, 6]), cube("fur_beard", [5.6, .3, 2.7], [10.4, 2.9, 5.3]), cube("nose", [6.8, 7, 1.7], [9.2, 8.5, 3]), cube("mouth", [5.4, 5.1, 2.35], [10.6, 6.4, 3]),
        *both(cube("eye_l", [4.9, 8.2, 2.2], [6.7, 9.8, 3]), cube("pupil_l", [5.7, 8.3, 2], [6.5, 9.4, 2.7]), cube("fang_l", [5.6, 5.2, 1.9], [6.5, 7.1, 2.8]),
              cube("fur_cheek_l", [2.2, 4.2, 3], [4.7, 9, 5.6], -22.5, [4, 7, 4]), cube("fur_tuft_l", [1.4, 9, 6.5], [3.5, 11.4, 9.5], 22.5, [3, 10, 8]),
              cube("horn_l1", [.8, 11.3, 6.6], [4.2, 13.6, 9], -22.5, [4, 12.4, 8]), cube("horn_l2", [-.2, 12.7, 6.9], [1.8, 16.4, 8.8]), cube("horn_l3", [.2, 16, 7.3], [1.5, 18.6, 8.5], -22.5, [.8, 16, 8]),
              cube("ice_l", [4.6, .2, 2.6], [5.5, 2.4, 3.5])),
        cube("ice_mid", [7.2, -1.6, 3], [8.4, .8, 4.2]), cube("snow", [6.4, 14.5, 6.6], [10.4, 15.8, 10.6]),
    ], [
        ("fur_*", WHITE_FUR), ("face", auto("#6f9cc4", "--contrast", "0.3", "--ao", "0.4")), ("nose", auto("#4a7199", "--highlight", "0.4")), ("mouth", ["--color", "#2c3a52"]),
        ("eye_*", pal("#f7fdff,#d6f3ff")), ("pupil_*", ["--color", "#1f3550"]), ("fang_*", pal("#fffdf2,#efe7d2")), ("horn_*", auto("#5a6579", "--contrast", "0.4", "--highlight", "0.5", "--pattern", "stripes", "--pattern-scale", "3")),
        ("ice_*", ICE), ("snow", FUR),
    ], {"glow": {"eye_*": 8}}


def hot_spring_hat():
    walls = [cube("tub_n", [3.6, 10.6, 2.6], [12.4, 15.4, 3.8]), cube("tub_s", [3.6, 10.6, 12.2], [12.4, 15.4, 13.4]), cube("tub_w", [2.6, 10.55, 3.6], [3.8, 15.35, 12.4]), cube("tub_e", [12.2, 10.55, 3.6], [13.4, 15.35, 12.4])]
    return [
        *walls, cube("tub_in", [3.1, 10.5, 3.1], [12.9, 14.9, 12.9]), cube("water", [3.7, 14, 3.7], [12.3, 15.05, 12.3]),
        cube("iron_n", [3.4, 13, 2.4], [12.6, 13.7, 13.6]), cube("iron_w", [2.4, 13.05, 3.4], [13.6, 13.75, 12.6]), cube("iron_n2", [3.4, 11, 2.4], [12.6, 11.6, 13.6]), cube("iron_w2", [2.4, 11.05, 3.4], [13.6, 11.65, 12.6]),
        cube("stone1", [1, 9.8, 1.4], [4.4, 11.9, 4.4]), cube("stone2", [4.7, 9.7, .9], [7.6, 11.3, 3]), cube("stone3", [11.4, 9.8, 1.2], [14.7, 12.2, 4.4]), cube("stone4", [1.3, 9.7, 10.6], [4, 11.75, 14.2]), cube("stone5", [11.8, 9.75, 11], [14.8, 11.7, 14.5]),
        cube("snow1", [1.2, 11.5, 1.6], [4.1, 12.6, 4]), cube("snow2", [11.7, 11.8, 1.5], [14.4, 12.9, 4]), cube("snow3", [12.1, 11.3, 11.4], [14.5, 12.4, 14.2]), cube("snow4", [8.6, 15, 12], [12.6, 16, 13.7]),
        # a snow monkey having a soak
        cube("ape_body", [6, 14.5, 7], [11, 16.5, 10.6]), cube("ape_head", [5.9, 16.1, 5.6], [11.1, 20.6, 10.2]), cube("ape_x", [5.2, 17, 6.6], [11.8, 19.6, 9.6]),
        cube("skin_face", [6.6, 16.4, 5.1], [10.4, 19.4, 6.2]), cube("skin_nose", [7.7, 17, 4.7], [9.3, 18.1, 5.6]), cube("eye_a", [6.9, 18.3, 4.9], [8, 18.7, 5.6]), cube("eye_b", [9, 18.3, 4.9], [10.1, 18.7, 5.6]),
        cube("towel", [6.3, 20.3, 6], [10.7, 21.4, 9.4]), cube("blue_line", [6.2, 20.5, 8], [10.8, 21.5, 8.6]),
        cube("ape_arm1", [4.7, 14.6, 4.2], [6.4, 15.9, 8]), cube("ape_arm2", [10.6, 14.6, 4.2], [12.2, 15.9, 8]),
        cube("duck", [4.4, 14.8, 9.6], [6.4, 16, 11.8]), cube("duck_head", [4.6, 15.7, 9.2], [6, 17.1, 10.5]), cube("bill", [4.9, 15.9, 8.7], [5.7, 16.4, 9.6]),
        cube("anim_s", [3.6, 15.2, 11.2], [12.4, 26.2, 11.3]), cube("anim_w", [4, 15.25, 4.6], [4.1, 26.25, 11.1]), cube("anim_e", [11.9, 15.25, 4.6], [12, 26.25, 11.1]),
    ], [
        ("tub_*", WOOD), ("water", pal("#c4f1f2,#93dde6,#68c3d8", "--contrast", "0.35")), ("iron_*", auto("#59616d", "--highlight", "0.5")), ("stone*", auto("#7f8792", "--contrast", "0.5", "--ao", "0.4", "--highlight", "0.3")), ("snow*", FUR),
        ("ape_*", pal("#d8cbb8,#bfae97,#a08d76,#857460", "--contrast", "0.45", "--ao", "0.3", "--pattern", "grain", "--pattern-scale", "2")), ("skin_*", auto("#e08a7c", "--contrast", "0.25")), ("eye_*", ["--color", "#4a2c28"]),
        ("towel", FUR), ("blue_line", ["--color", "#5b9bd0"]), ("duck*", auto("#f6cf45", "--contrast", "0.2", "--highlight", "0.4")), ("bill", ["--color", "#ee8a34"]), ("anim_*", SHINE),
    ], {"anim": (rise_steam, 30, 2)}


def aurora_wings():
    ops = []
    for i, (x, top, bot) in enumerate(((4.6, 6.5, 0), (2.4, 9, -3), (.2, 11.5, -5.5), (-2, 13.5, -6), (-4.2, 15, -4.5), (-6.4, 16, -1), (-8.4, 16, 4))):
        o, z = [x + 1, top, 9], 8.6 + (i % 2) * .35
        ops += [cube(f"anim_l{i}", [x, bot, z], [x + 2.5, top, z + .9], -22.5, o), cube(f"anim_lt{i}", [x + .6, bot - 2, z + .1], [x + 1.9, bot, z + .8], -22.5, o)]
    for i, (x, y) in enumerate(((4.4, 5.2), (1.8, 8), (-.8, 10.8), (-3.4, 13), (-6, 14.6), (-8.7, 15.3))):  # leading edge
        ops.append(cube(f"ice_l{i}", [x, y, 8.2], [x + 3.4, y + 2.2, 10.2], -45 if i < 4 else -22.5, [x + 1.7, y + 1, 9.2]))
    return [
        *both(*ops, cube("gold_l", [4.6, 3.2, 7], [6.8, 5.4, 9.8])),
        cube("ice_core", [5.8, 0, 6], [10.2, 6.5, 9]), cube("gold_core", [6.4, 1.6, 8.4], [9.6, 4.8, 9.95]), cube("gem", [7, 2.2, 9], [9, 4.2, 10.6], 45, [8, 3.2, 9.6]),
        cube("leather", [5.2, -1.6, 5.5], [10.8, 7.2, 6.8]), cube("ice_drop", [7.3, -3, 6.9], [8.7, .5, 8.3]), *straps(),
    ], [
        ("anim_*", ["--color", "#5ce8d0"]), ("ice_*", pal("#f4fcff,#d5f1fb,#a9dcf2,#7cc0e4", "--highlight", "0.6")), ("gold_*", GOLD), ("gem", auto("#8f7bf5", "--highlight", "0.7")), ("leather", LEATHER), ("strap_*", LEATHER),
    ], {"slot": "back", "glow": {"anim_*": 12, "gem": 10}, "anim": (flow_aurora, 24, 3)}


def teddy_pack():
    return [
        cube("bear_body", [4.5, -6, 5.6], [11.5, 2.5, 11.5]), cube("bear_hip", [4, -5.5, 6.4], [12, -1, 11.8]), cube("belly", [5.6, -4.8, 11.2], [10.4, .9, 12.4]),
        cube("bear_head", [4, 1.8, 7.8], [12, 8.6, 13.4]), cube("bear_head_x", [3.4, 2.7, 8.6], [12.6, 7.6, 12.7]),
        *both(cube("bear_ear_l", [2.9, 7, 9.6], [6, 10, 11.4]), cube("tan_ear_l", [3.6, 7.4, 11], [5.3, 9.2, 11.8]), cube("eye_l", [5.2, 5.2, 12.8], [6.4, 6.6, 13.8]), cube("shine_l", [5.1, 6, 13.2], [5.7, 6.7, 14]),
              cube("bear_arm_l", [2.2, -3.8, 8.4], [4.9, 1.6, 11.4], -22.5, [4.6, 1, 10]), cube("bear_leg_l", [3.2, -7, 9.6], [6.4, -3.8, 15]), cube("tan_pad_l", [3.8, -6.4, 14.6], [5.8, -4.4, 15.4]), cube("blush_l", [4.1, 3.5, 12.9], [5.3, 4.5, 13.6])),
        cube("tan_muzzle", [6, 2.4, 13], [10, 5.2, 14.8]), cube("nose", [7.2, 4.2, 14.3], [8.8, 5.5, 15.3]), cube("mouth", [7.75, 2.9, 14.5], [8.25, 4.1, 15]),
        cube("scarf", [3.8, .9, 6.4], [12.2, 2.6, 13.2]), cube("scarf_tail", [8.8, -3.2, 12], [10.9, 1.9, 13.6]), cube("white_stripe", [8.7, -2.2, 11.9], [11, -1.2, 13.7]),
        cube("patch", [5, 6.6, 12.9], [6.8, 8.3, 13.7]), cube("gold_button", [6.9, -1.4, 12], [8.1, -.2, 12.9]), cube("snow", [6.4, 8.2, 8.9], [10.2, 9.5, 12.4]), *straps(),
    ], [
        ("bear_*", pal("#c08a58,#a87246,#8d5c37,#74492b", "--contrast", "0.45", "--ao", "0.35", "--highlight", "0.2", "--pattern", "grain", "--pattern-scale", "2")), ("belly", pal("#ecd3ae,#dcbd92,#c9a67a")), ("tan_*", pal("#ecd3ae,#dcbd92,#c9a67a")),
        ("eye_*", DARK), ("nose", DARK), ("mouth", DARK), ("shine_*", SHINE), ("blush_*", PINK), ("scarf*", RED), ("white_stripe", FUR), ("gold_button", GOLD), ("snow", FUR),
        ("patch", ["--color", "#5b9bd0", "--palette", "auto", "--border", "1", "--border-color", "#f1e6cf"]), ("strap_*", LEATHER),
    ], {"slot": "back"}


def ice_guitar():
    def c(n, a, b): return cube(n, a, b, 22.5, [8, 1, 8])
    return [
        cube("leather", [5.5, -2, 5.5], [10.5, 5, 6.5]),
        c("ice_low", [3.6, -8, 6.2], [12.4, 0, 8.8]), c("ice_low_x", [2.6, -7, 6.25], [13.4, -1.2, 8.75]), c("ice_low_y", [5, -8.8, 6.3], [11, -7, 8.7]), c("ice_waist", [4.6, -.6, 6.3], [11.4, 1.8, 8.7]),
        c("ice_up", [4, 1.4, 6.2], [12, 5.4, 8.8]), c("ice_up_x", [3.3, 2.1, 6.25], [12.7, 4.7, 8.75]), c("ice_up_y", [5.4, 5, 6.3], [10.6, 6.2, 8.7]),
        c("gold_ring", [5.9, -1.6, 8.3], [10.1, 2.4, 9]), c("hole", [6.4, -1.1, 8.4], [9.6, 1.9, 9.15]), c("gold_bridge", [5.5, -5.6, 8.5], [10.5, -4.5, 9.4]),
        c("neck", [7, 4.5, 7.9], [9, 18, 9.1]), c("board", [7.05, 2.2, 8.7], [8.95, 17.9, 9.3]), *(c(f"gold_fret{i}", [6.95, 5 + i * 2.6, 8.9], [9.05, 5.35 + i * 2.6, 9.4]) for i in range(5)),
        *(c(f"string{i}", [7.35 + i * .55, -5, 9.1], [7.55 + i * .55, 18.5, 9.6]) for i in range(3)),
        c("ice_head", [6.4, 17.6, 7.8], [9.6, 21.8, 9.2]), c("ice_head_tip", [7.1, 21.4, 7.9], [8.9, 23, 9.1]),
        *(c(f"gold_peg{i}", [x, y, 8.1], [x + 1.4, y + .9, 9]) for i, (x, y) in enumerate(((5.2, 18.4), (5.2, 20.3), (9.4, 18.4), (9.4, 20.3)))),
        c("snow1", [2.9, -1.9, 6.1], [5.6, -.4, 9]), c("snow2", [9.4, 4.6, 6.1], [12.3, 6, 9]), c("flake1", [10.6, -5.2, 8.5], [11.1, -2.4, 9.1]), c("flake2", [9.45, -4.05, 8.55], [12.25, -3.55, 9.15]),
        c("drop1", [4.4, -10.4, 7], [5.4, -7.6, 8]), c("drop2", [9.8, -11, 7], [10.8, -8.4, 8]), *straps(),
    ], [
        ("ice_*", ICE), ("drop*", ICE), ("gold_*", GOLD), ("hole", ["--color", "#24406a"]), ("neck", auto("#6e4c36", "--highlight", "0.3")), ("board", auto("#3f4a63", "--contrast", "0.25")),
        ("string*", ["--color", "#f2f8fc"]), ("snow*", FUR), ("flake*", SHINE), ("leather", LEATHER), ("strap_*", LEATHER),
    ], {"slot": "back", "glow": {"ice_*": 3}}


def christmas_stocking():
    return [
        cube("sock_leg", [5.7, 7, 6], [10.3, 14.5, 10]), cube("sock_foot", [5.75, 3.8, 6.05], [12.6, 8, 9.95]), cube("sock_round", [5.2, 4.6, 6.5], [10.6, 7.4, 9.5]),
        cube("white_toe", [11.6, 4, 6.2], [14, 7.6, 9.8]), cube("white_heel", [4.9, 3.5, 6.7], [7.6, 6, 9.3]), cube("white_cuff", [5, 13.5, 5.3], [11, 16.6, 10.7]), cube("white_cuff2", [4.7, 14.1, 6.1], [11.3, 16, 9.9]),
        cube("green_s1", [5.6, 11.4, 5.9], [10.4, 12.4, 10.1]), cube("green_s2", [5.6, 9, 5.9], [10.4, 10, 10.1]),
        cube("gold_star1", [10.2, 4.9, 5.7], [11.2, 6.9, 10.3]), cube("gold_star2", [9.7, 5.4, 5.75], [11.7, 6.4, 10.25]),
        # gifts looking out of the top
        cube("blue_gift", [5.8, 15.5, 6.3], [8.6, 18.8, 9.1], 22.5, [7, 16, 8]), cube("gold_rib", [6.8, 15.4, 6.2], [7.6, 18.9, 9.2], 22.5, [7, 16, 8]), cube("gold_bow", [6.4, 18.7, 7], [8, 19.6, 8.4], 22.5, [7, 16, 8]),
        cube("cane1", [9, 15, 7.4], [10, 21, 8.4], -22.5, [9.5, 16, 8]), cube("cane2", [9.05, 20.4, 7.45], [12.4, 21.4, 8.45], -22.5, [9.5, 16, 8]), cube("cane3", [11.4, 19, 7.5], [12.4, 20.6, 8.5], -22.5, [9.5, 16, 8]),
        cube("bear_head", [7.6, 16, 5.8], [10.2, 18.4, 7.6]), cube("bear_ear1", [7.3, 18, 6.3], [8.3, 19.1, 7.2]), cube("bear_ear2", [9.5, 18, 6.3], [10.5, 19.1, 7.2]), cube("eye1", [8, 17.2, 5.6], [8.5, 17.8, 6.1]), cube("eye2", [9.3, 17.2, 5.6], [9.8, 17.8, 6.1]), cube("tan_nose", [8.4, 16.3, 5.4], [9.4, 17.1, 6.2]),
        cube("loop1", [4.2, 16, 7.6], [4.8, 18.6, 8.4]), cube("loop2", [4.25, 15.4, 7.65], [5.6, 16.1, 8.35]), cube("leaf1", [6, 13.9, 4.6], [8.4, 15.4, 5.6], 22.5, [8, 14.6, 5]), cube("leaf2", [8.1, 13.9, 4.65], [10.5, 15.4, 5.65], -22.5, [8, 14.6, 5]), cube("berry1", [7.4, 14, 4.2], [8.7, 15.3, 5.5]),
    ], [
        ("sock_*", RED), ("white_*", FUR), ("green_*", auto("#3c8a4a", *CLOTH)), ("gold_*", GOLD), ("blue_gift", auto("#4f8fcb", *CLOTH)), ("cane*", ["--color", "#f3eeea", "--pattern", "stripes", "--pattern-scale", "2", "--pattern-color", "#c8353d"]),
        ("bear_*", auto("#a87246", "--contrast", "0.35")), ("eye*", DARK), ("tan_nose", pal("#ecd3ae,#dcbd92")), ("loop*", GOLD), ("leaf*", LEAF), ("berry1", BERRY),
    ], {"slot": "hand", "hold": "cup"}


def narwhal_balloon():
    H = (22.5, [8, 8.5, -1], "x")
    T = (-22.5, [8, 7, 12], "x")
    return [
        cube("skin_body", [3.6, 3.4, 0], [12.4, 11, 12]), cube("skin_x", [2.8, 4.4, 1.4], [13.2, 9.8, 10.8]), cube("skin_top", [4.8, 10.6, 1.6], [11.2, 11.8, 9.8]), cube("skin_face", [4.4, 4.2, -1.4], [11.6, 9.8, 1]),
        cube("belly1", [4.2, 2.6, .6], [11.8, 4.6, 11.4]), cube("belly2", [4.9, 3.6, -1.8], [11.1, 5.8, .8]),
        cube("skin_tail1", [4.8, 4.2, 11.4], [11.2, 9.6, 15.4], *T), cube("skin_tail2", [6, 5.2, 15], [10, 8.6, 18.6], *T),
        cube("horn1", [7, 8, -4.4], [9, 10, -.8], *H), cube("horn2", [7.3, 8.3, -7.6], [8.7, 9.7, -4.2], *H), cube("horn3", [7.6, 8.6, -10.6], [8.4, 9.4, -7.4], *H), cube("gold_ring", [6.7, 7.7, -2.2], [9.3, 10.3, -1.2], *H),
        *both(cube("fluke_l", [2, 10.6, 17.4], [8, 11.8, 21], 22.5, [8, 11, 18.5], "y"), cube("fluke_tip_l", [.4, 10.65, 18.6], [2.6, 11.75, 21.8], 22.5, [8, 11, 18.5], "y"), cube("fin_l", [-.6, 3.6, 3.4], [3.4, 4.8, 7], 22.5, [3.2, 4.2, 5]),
              cube("eye_l", [4.2, 6.6, -1.9], [5.6, 8.4, -.8]), cube("shine_l", [4.1, 7.7, -2.05], [4.8, 8.5, -1.2]), cube("pink_l", [4, 5.1, -1.65], [5.5, 6.1, -.6])),
        cube("mouth", [7.2, 5.5, -2.05], [8.8, 5.9, -1.2]),
        cube("red_scarf1", [2.4, 4, 1.6], [13.6, 10.2, 3.2]), cube("red_scarf2", [3.2, 3, 1.65], [12.8, 11.35, 3.25]), cube("red_scarf3", [4.4, 2.2, 1.7], [11.6, 12.2, 3.3]), cube("red_tail", [10, 11.8, 1.9], [12, 12.7, 6.6], 22.5, [11, 12.2, 2.4], "y"), cube("white_stripe", [9.9, 11.7, 4.8], [12.1, 12.8, 5.6], 22.5, [11, 12.2, 2.4], "y"),
        cube("snow1", [5.8, 11.4, 5], [10, 12.8, 9]), cube("snow2", [6.4, 12.4, 5.8], [9, 13.6, 8]),
        cube("spot1", [2.6, 8, 7], [3.6, 9.4, 8.6]), cube("spot2", [12.4, 7, 8], [13.4, 8.6, 9.6]), cube("spot3", [2.6, 6.4, 9.2], [3.6, 7.4, 10.4]), cube("spot4", [12.4, 8.4, 5], [13.4, 9.5, 6.4]),
    ], [
        ("skin_*", auto("#6ea3cf", "--contrast", "0.35", "--ao", "0.3", "--highlight", "0.3", "--gradient", "0.2")), ("fluke_*", auto("#5c90c0", "--highlight", "0.4")), ("fin_*", auto("#5c90c0", "--highlight", "0.4")), ("spot*", auto("#4a78a8")),
        ("belly*", pal("#f7fbfd,#e4eef5,#cddeea")), ("horn*", pal("#fffbe8,#f3e6c0,#dcc68f", "--pattern", "stripes", "--pattern-scale", "2", "--pattern-color", "#cdb277")), ("gold_ring", GOLD),
        ("eye_*", DARK), ("shine_*", SHINE), ("pink_*", PINK), ("mouth", DARK), ("red_*", RED), ("white_stripe", FUR), ("snow*", FUR),
    ], {"slot": "balloon", "scale": 2, "lift": -12}


def crescent_balloon():
    ops = []
    for i in range(10):  # rows of a disc with a smaller disc cut out of its right side
        y, m = -2 + 2 * i, -1 + 2 * i
        out = math.sqrt(max(0, 100 - (m - 8) ** 2))
        cut = 12 - math.sqrt(max(0, 64 - (m - 8.5) ** 2)) if abs(m - 8.5) < 8 else 99
        a, b = round(8 - out, 1), round(min(8 + out * .9, cut), 1)
        d = 2.6 if 1 < i < 8 else 2
        ops.append(cube(f"moon{i}", [a, y, 8 - d], [b, y + 2, 8 + d]))
        if 1 < i < 8: ops.append(cube(f"moon_mid{i}", [a + .8, y + .02, 8 - d - .7], [b - 1, y + 1.98, 8 + d + .7]))
    return [
        *ops,
        cube("eye1", [1, 9.2, 4.1], [3.05, 9.75, 5]), cube("eye2", [.6, 9.6, 4.15], [1.2, 10.2, 5.05]), cube("eye3", [2.85, 9.6, 4.15], [3.45, 10.15, 5.05]), cube("pink", [.4, 6.8, 4.2], [2, 8, 5]), cube("mouth", [2.6, 6.5, 4.2], [3.8, 7, 5]),
        cube("white_brim", [2.2, 15.9, 4.6], [13.6, 18.4, 11.4]), cube("cap1", [3, 18, 5.2], [10.6, 20.6, 10.8]), cube("cap2", [1.4, 19.6, 5.8], [8, 22.2, 10.2], 22.5, [5, 20, 8]), cube("cap3", [-2.2, 19.4, 6.4], [2.6, 21.6, 9.6], 45, [1.8, 20.8, 8]), cube("white_pom", [-4.6, 14.6, 6.4], [-1.4, 17.8, 9.6]),
        cube("string", [12.7, 8.6, 7.8], [13, 16.4, 8.2]), cube("star1", [11.2, 5.5, 7.3], [14.5, 8.8, 8.7]), cube("star2", [11.2, 5.5, 7.2], [14.5, 8.8, 8.6], 45, [12.85, 7.15, 8]),
        cube("snow1", [4.4, -.4, 5.2], [9.6, .9, 10.7]), cube("snow2", [8.8, .9, 5.75], [12, 2.1, 10.2]),
        cube("ice1", [4.6, -4, 7.4], [5.8, -1.6, 8.6]), cube("ice2", [8, -5, 7.4], [9.2, -1.6, 8.6]), cube("ice3", [10.6, -3.4, 7.5], [11.5, -1.6, 8.5]),
    ], [
        ("moon*", pal("#fff6cf,#ffe9a0,#fbd672,#edbd55", "--contrast", "0.35", "--highlight", "0.3")), ("eye*", ["--color", "#6b4a35"]), ("mouth", ["--color", "#6b4a35"]), ("pink", PINK), ("white_*", FUR), ("cap*", auto("#3f6fb5", *CLOTH)),
        ("string", ["--color", "#e6ebf0"]), ("star*", pal("#fffbe0,#ffec9a,#ffd75a", "--highlight", "0.5")), ("snow*", FUR), ("ice*", ICE),
    ], {"slot": "balloon", "scale": 2, "lift": -12, "glow": {"moon*": 7, "star*": 14}}


ITEMS = [polar_bear_hat, snowy_owl, christmas_cake_hat, yeti_head, hot_spring_hat, aurora_wings, teddy_pack, ice_guitar,
         christmas_stocking, narwhal_balloon, crescent_balloon]

if __name__ == "__main__":
    for it in ITEMS:
        if len(sys.argv) < 2 or it.__name__ in sys.argv[1:]: build(it)
