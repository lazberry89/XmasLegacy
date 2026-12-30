"""Ruins for the frozen mist. python designs.py <out folder> [name ...] [--fast]"""
import math, os, subprocess, sys

from vox import *

SLATE = ['deepslate_tiles'] * 5 + ['cracked_deepslate_tiles'] * 2 + ['cobbled_deepslate']
RUBBLE = ['cobbled_deepslate', 'tuff', 'andesite', 'cobblestone', 'stone']
STAIR = {'deepslate_tiles': 'deepslate_tile', 'cracked_deepslate_tiles': 'deepslate_tile', 'stone_bricks': 'stone_brick', 'tuff_bricks': 'tuff_brick'}


def stair(mat, facing, half='bottom'): return '%s_stairs[facing=%s,half=%s,shape=straight]' % (STAIR.get(mat, mat.replace('_planks', '')), facing, half)


def slab(mat, type='bottom'): return '%s_slab[type=%s]' % (STAIR.get(mat, mat.replace('_planks', '')), type)


def pick(w, mats): return mats[w.rng.integers(len(mats))]


def turn(axis):
    """u across the ridge, v along it -> x, z; and the facings of a slope rising towards +u / -u."""
    return ((lambda u, v: (u, v)), 'east', 'west') if axis == 'z' else ((lambda u, v: (v, u)), 'south', 'north')


def gable(w, a, v0, v1, y0, mats, wall=None, axis='z', cx=0, cz=0, rise=2, inset=1):
    """A pitched roof: half width a at y0, ridge above the middle; wall fills both ends."""
    m, plus, minus = turn(axis)
    for i in range(a + 1):
        u, y = a - i, y0 + i * rise
        for v in range(v0, v1 + 1):
            for sg, f in ((-1, plus), (1, minus)):
                if u == 0 and sg == 1: continue
                x, z = m(sg * u, v); x += cx; z += cz
                mat = pick(w, mats)
                for j in range(rise - 1): w.set(x, y + j, z, mat)
                if u == 0: w.set(x, y + rise - 1, z, mat); continue
                w.set(x, y + rise - 1, z, stair(mat, f))
                x, z = m(sg * (u - 1), v); w.set(x + cx, y + rise - 1, z + cz, pick(w, mats))
        if wall:
            for v in (v0 + inset, v1 - inset):
                for k in range(-u + 1, u):
                    for j in range(rise):
                        x, z = m(k, v); w.set(x + cx, y + j, z + cz, wall)


def ring(w, a, b, y0, n, mats, rise=2, cx=0, cz=0):
    """A roof sloping up and in from all four sides of a rectangle."""
    for i in range(n):
        p, q, y = a - i, b - i, y0 + i * rise
        for x in range(-p, p + 1):
            for z in range(-q, q + 1):
                if abs(x) < p and abs(z) < q: continue
                mat = pick(w, mats)
                for j in range(rise - 1): w.set(cx + x, y + j, cz + z, mat)
                f = 'west' if x == p else 'east' if x == -p else 'north' if z == q else 'south'
                w.set(cx + x, y + rise - 1, cz + z, stair(mat, f))
                if rise > 1:
                    w.set(cx + max(1 - p, min(p - 1, x)), y + rise - 1, cz + max(1 - q, min(q - 1, z)), pick(w, mats), True)


def walls(w, a, b, y0, y1, st, cx=0, cz=0, post=None, every=0):
    for x in range(-a, a + 1):
        for z in range(-b, b + 1):
            if abs(x) < a and abs(z) < b: continue
            corner = abs(x) == a and abs(z) == b
            on = post and (corner or (every and (z if abs(x) == a else x) % every == 0))
            for y in range(y0, y1 + 1): w.set(cx + x, y, cz + z, post if on else st)


def near(p, a, b):
    """Distance of p from the segment a-b."""
    p, a, b = (np.array(i, float) for i in (p, a, b))
    d = b - a; t = max(0, min(1, (p - a) @ d / (d @ d)))
    return np.linalg.norm(p - a - d * t)


def arch(u, y, hw, y0, spring):
    """Inside a pointed arch?"""
    if y < y0 or abs(u) > hw: return False
    return y <= spring or (abs(u) + hw) ** 2 + (y - spring) ** 2 <= (2 * hw + .4) ** 2


def man(w, x, y, z): w.set(x, y, z, 'person'); w.set(x, y + 1, z, 'person_top')


def grave(w, x, z):
    k = w.rng.integers(4)
    m = pick(w, ['stone_brick', 'cobbled_deepslate', 'andesite'])
    if k == 0: w.set(x, 0, z, m + '_wall'); w.set(x, 1, z, m + '_wall')
    elif k == 1: w.set(x, 0, z, 'polished_andesite'); w.set(x, 1, z, 'andesite_slab[type=bottom]')
    elif k == 2: w.set(x, 0, z, stair('cobbled_deepslate', pick(w, ['north', 'south'])))
    else:
        w.set(x, 0, z, 'pale_oak_fence'); w.set(x, 1, z, 'pale_oak_fence'); w.set(x - 1, 1, z, 'pale_oak_fence'); w.set(x + 1, 1, z, 'pale_oak_fence'); w.set(x, 2, z, 'pale_oak_fence')


# ------------------------------------------------------------------ 1
def church(w):
    """Stave church with a fallen ice splinter through its roof."""
    wood = ['dark_oak_planks', 'dark_oak_planks', 'spruce_planks']
    post, pale = 'dark_oak_log[axis=y]', 'pale_oak_planks'
    w.box(-11, 0, -15, 11, 0, 15, RUBBLE); w.box(-10, 0, -14, 10, 0, 14, ['spruce_planks', 'spruce_planks', 'dark_oak_planks'])
    # gallery around it
    walls(w, 10, 14, 1, 1, wood); walls(w, 10, 14, 2, 2, 'dark_oak_fence')
    for x in range(-10, 11):
        for z in range(-14, 15):
            if abs(x) < 10 and abs(z) < 14: continue
            k = z if abs(x) == 10 else x
            if (abs(x) == 10 and abs(z) == 14) or k % 4 == 0: w.box(x, 1, z, x, 4, z, post)
            else:
                w.set(x, 3, z, 'air')
                f = None if k % 4 == 2 else (('south' if k % 4 == 3 else 'north') if abs(x) == 10 else ('east' if k % 4 == 3 else 'west'))
                w.set(x, 4, z, stair('pale_oak_planks', f, 'top') if f else slab(pale, 'top'))
    ring(w, 11, 15, 5, 5, SLATE, rise=1)
    # nave, clerestory, main roof
    walls(w, 6, 10, 1, 13, wood, post=post, every=3); w.box(-5, 1, -9, 5, 13, 9, 'air')
    for z in (-8, -5, -2, 2, 5, 8):
        for x in (-6, 6): w.set(x, 11, z, 'white_stained_glass_pane')
    ring(w, 8, 12, 12, 4, SLATE)
    walls(w, 4, 8, 18, 22, wood, post=post, every=4); w.box(-3, 12, -7, 3, 22, 7, 'air')
    for z in (-6, -2, 2, 6):
        for x in (-4, 4): w.set(x, 20, z, 'white_stained_glass_pane'); w.set(x, 21, z, 'white_stained_glass_pane')
    gable(w, 6, -10, 10, 21, SLATE, wood)
    for z in (-9, 9):
        for k in range(6): w.set(0, 24 + k, z, pale)
        for k in (-2, -1, 1, 2): w.set(k, 26, z, pale)
    # dragon heads looking out from every ridge
    def dragon(x, y, z, dz):
        f = 'north' if dz > 0 else 'south'; g = 'south' if dz > 0 else 'north'
        w.set(x, y, z, pale); w.set(x, y + 1, z + dz, pale); w.set(x, y, z + dz, stair(pale, f, 'top')); w.set(x, y + 2, z + dz, stair(pale, g))
        w.set(x, y + 2, z + 2 * dz, pale); w.set(x, y + 1, z + 2 * dz, stair(pale, f, 'top')); w.set(x, y + 3, z + 2 * dz, slab(pale)); w.set(x, y + 2, z + 3 * dz, stair(pale, f))
    for dz in (-1, 1): dragon(0, 34, 10 * dz, dz)
    # turret on the ridge
    walls(w, 2, 2, 31, 38, wood, post=post); w.box(-1, 33, -1, 1, 38, 1, 'air')
    for a in (-2, 2):
        for k in (-1, 0, 1):
            for y in (35, 36): w.set(a, y, k, 'dark_oak_fence'); w.set(k, y, a, 'dark_oak_fence')
    w.set(0, 37, 0, 'bell[attachment=ceiling,facing=north]')
    ring(w, 4, 4, 38, 2, SLATE, rise=1); ring(w, 2, 2, 40, 2, SLATE, rise=3); w.box(0, 46, 0, 0, 48, 0, SLATE); w.box(0, 49, 0, 0, 51, 0, 'pale_oak_fence')
    # porch
    w.box(-3, 1, 13, 3, 4, 14, 'air'); w.box(-3, 0, 15, 3, 0, 18, RUBBLE)
    for x in (-3, 3): w.box(x, 1, 18, x, 5, 18, post); w.box(x, 1, 14, x, 6, 14, post)
    gable(w, 4, 13, 19, 5, SLATE, wood); dragon(0, 14, 19, 1); w.box(-1, 5, 14, 1, 6, 18, 'air')
    w.box(-1, 1, 10, 1, 4, 10, 'air'); w.set(-2, 5, 10, pale); w.set(2, 5, 10, pale); w.box(-1, 5, 10, 1, 5, 10, pale)
    for x in (-2, 2): w.box(x, 1, 10, x, 4, 10, pale)
    w.box(-2, 0, 19, 2, 0, 19, stair('cobbled_deepslate', 'north'))
    # choir behind it
    walls(w, 4, 4, 1, 9, wood, cz=-17, post=post, every=4); w.box(-3, 1, -20, 3, 9, -10, 'air'); w.box(-4, 0, -21, 4, 0, -16, RUBBLE)
    gable(w, 5, -22, -14, 9, SLATE, wood); dragon(0, 20, -22, -1)
    # inside
    for z in range(-5, 7, 2):
        for x in (-4, -3, -2, 2, 3, 4): w.set(x, 1, z, stair('spruce_planks', 'south')) if w.r() < .8 else None
    w.box(-1, 1, -18, 1, 1, -18, 'polished_tuff'); w.set(0, 2, -18, 'soul_lantern[hanging=false]'); w.set(2, 1, -19, 'barrel[facing=up]')
    w.set(0, 10, -6, 'soul_lantern[hanging=true]'); w.box(0, 11, -6, 0, 22, -6, 'iron_chain[axis=y]')
    # decay
    a, b = (1, -1, 5), (25, 41, -3)
    w.erode(lambda x, y, z: y > 1 and near((x, y, z), a, b) < 3.2 + 4 * noise(x, y, z, 3, 3) + (1.5 if y > 14 else 0))
    w.erode(lambda x, y, z: y > 1 and x > 4 and z > 2 and noise(x, y, z, 4, 8) * 14 + 3 < y + x * .25 and y < 20)
    w.erode(lambda x, y, z: 4 < y < 34 and noise(x, y, z, 3.2, 12) > .8)
    w.settle(['deepslate_tiles', 'cracked_deepslate_tiles', 'dark_oak_planks', 'spruce_planks', 'spruce_slab[type=bottom]'], .4, 4)
    w.shard(b, a, 3.9, butt=.3)
    w.spikes(13, 12, 7, 5, 9); w.spikes(3, 5, 5, 3, 6, .1)
    w.grow(.16, .03, .05, .02)
    for x, z in ((-16, 14), (-19, 17), (-15, 19), (-20, 11), (-17, 22), (-21, 21), (16, 22), (19, 18)): grave(w, x, z)
    man(w, -6, 0, 22)
    w.tree(-24, -12, 10)
    return 26, [(-31, 12, 53), (3, 21.5, 0), 52, 7.5], [(37, 24, -44), (2, 19, -3), 52, 7.5]


# ------------------------------------------------------------------ 2
def ship(w):
    """Exploration ship heeled over and squeezed out of the ice."""
    heel, pitch = math.radians(17), math.radians(7)
    ch, sh, cp, sp = math.cos(heel), math.sin(heel), math.cos(pitch), math.sin(pitch)
    up = 7

    def out(s, h, t):  # ship -> world: s to the bow (+x), h up, t to the near side (+z)
        y, z = h * ch - t * sh, h * sh + t * ch
        return s * cp - y * sp, s * sp + y * cp + up, z

    def into(x, y, z):
        y -= up; s, v = x * cp + y * sp, -x * sp + y * cp
        return s, v * ch + z * sh, z * ch - v * sh

    def beam(s):
        if s > 0: return 6.2 * max(0, 1 - (s / 25) ** 2.4)
        return 6.2 * (1 - .3 * (-s / 24) ** 3) if s > -23 else 0

    def half(s, h):
        k = max(0, (h + 7 + max(0, s - 14) * -.35) / 9)
        return beam(s) * min(1.04, k ** .42) if k > 0 else 0

    hull = ['dark_oak_planks', 'dark_oak_planks', 'spruce_planks', 'dark_oak_planks']
    # ice field first
    for x in range(-44, 47):
        for z in range(-28, 29):
            d = math.hypot(x / 44, z / 27) + (noise(x, 0, z, 6, 4) - .5) * .5
            if d < 1: w.set(x, -1, z, 'packed_ice' if noise(x, 1, z, 5, 7) < .74 else 'snow_block')
            if d < .8 and noise(x, 2, z, 1.7, 9) > .8: w.set(x, -1, z, 'blue_ice')
    for x in range(-30, 31):
        for y in range(-9, 19):
            for z in range(-14, 15):
                s, h, t = into(x, y, z)
                top = 6.6 if s < -12 else 5.2 if s > 17 else 3.9
                if h > top or h < -7: continue
                b = half(s, h)
                if abs(t) > b: continue
                shell = abs(t) > b - 1.15 or h < -5.9 or s < -21.9 or half(s + 1.2, h) < abs(t)
                deck = (4.4 if s < -12 else 3.2 if s > 17 else 1.8)
                hole = t > 0 and 1 < s < 13 and -5.5 < h < 1.2 + noise(x, y, z, 3, 2) and noise(x, y, z, 5, 6) < .82  # stove in on the near side
                if shell:
                    if hole:
                        w.set(x, y, z, 'stripped_pale_oak_log[axis=y]' if int(s) % 3 == 0 else 'air')
                    elif h > top - .95: w.set(x, y, z, 'spruce_slab[type=bottom]' if h > top - .45 else 'spruce_planks')
                    elif 0 < h < 1.05: w.set(x, y, z, 'pale_oak_planks')
                    else: w.set(x, y, z, hull)
                elif deck - 1 < h <= deck:
                    hatch = abs(t) < 1.6 and (4 < s < 8 or -8 < s < -5)
                    w.set(x, y, z, 'air' if hatch or noise(x, 3, z, 2.6, 5) > .84 else ['spruce_planks', 'spruce_planks', 'spruce_planks', 'stripped_spruce_log[axis=x]'])
                elif -3.6 < h <= -2.7 and noise(x, 3, z, 3, 15) < .62: w.set(x, y, z, 'spruce_planks')
                else: w.set(x, y, z, 'air')
    # wall of the cabin, its windows and the stern lantern
    for t in range(-4, 5):
        for h in (2.5, 3.4):
            w.set(*out(-12, h, t), 'spruce_planks' if t % 3 else 'white_stained_glass_pane')
    for t in (-3, -1.5, 0, 1.5, 3):
        for h in (2, 2.9): w.set(*out(-22.4, h, t), 'light_blue_stained_glass')
    x, y, z = out(-22, 7.4, 0); w.set(x, y, z, 'dark_oak_fence'); w.set(x, y + 1, z, 'soul_lantern[hanging=false]')
    # masts, yards, torn sails
    def mast(s, h0, h1, st='spruce_log[axis=y]'): w.line(out(s, h0, 0), out(s, h1, 0), st)
    def yard(s, h, n, sail=0, skew=0):
        w.line(out(s + .8, h + skew * n, -n), out(s + .8, h - skew * n, n), 'stripped_spruce_log[axis=z]')
        for t in range(-n + 1, n):
            for d in range(1, sail + 1):
                if noise(t * 1. + 50, d, s + 50, 2.6, 3) * 1.25 < 1.02 - d / sail * .62: w.set(*out(s + 1 + .6 * math.sin(d / max(sail, 1) * 3.1), h - d - skew * t, t), ['white_wool', 'white_wool', 'light_gray_wool'], True)
    mast(13, -5, 29); yard(13, 26, 5, 4); yard(13, 18, 8, 7, .08)
    mast(-1, -5, 16); mast(-15, 3, 26); yard(-15, 21, 5, 5, -.1); yard(-15, 13, 6)
    w.line(out(13, 29, 0), out(13, 33, 0), 'spruce_fence'); w.line(out(-15, 26, 0), out(-15, 29, 0), 'spruce_fence')
    a = out(-1, 16, 0)  # the main mast broke and lies over the near rail
    w.line((a[0], a[1] - 1, a[2]), (a[0] - 12, 0, 23), 'spruce_log[axis=y]'); w.line((a[0] - 15, 3, 14), (a[0] - 3, 6, 18), 'stripped_spruce_log[axis=x]')
    for i in range(12):
        for k in range(1, 8):
            if noise(i + 30, k, 4, 2.4, 8) > .4: w.set(a[0] - 15 + i, max(0, 3 + i // 4 - k), 14 + i // 3 + max(0, k - 3 - i // 4) + 1, ['white_wool', 'light_gray_wool'], True)
    for s0, hh in ((13, 17), (-15, 12)):  # shrouds
        for t in (-1, 1):
            for q in (-2, 0, 2): w.line(out(s0 + q, 4, t * half(s0 + q, 3)), out(s0 + q * .2, hh, t * .6), 'dark_oak_fence', True)
    w.line(out(22, 5, 0), out(35, 10, 0), 'spruce_log[axis=x]')
    # ice pushed up around her
    def plate(cx, cz, yaw, tilt, l, b, th):
        c, n, ct, st = math.cos(yaw), math.sin(yaw), math.cos(tilt), math.sin(tilt)
        for x in range(-l - 4, l + 5):
            for y in range(-5, l + 3):
                for z in range(-l - 4, l + 5):
                    u, v = x * c + z * n, -x * n + z * c
                    p, q = u * ct + y * st, -u * st + y * ct
                    if abs(q) < th / 2 and abs(p) < l * (1 - .25 * noise(v + 9, 0, 0, 2, 3)) and abs(v) < b * (1 - .5 * max(0, p) / l):
                        if w.get(cx + x, y, cz + z) in ('air', 'packed_ice', 'snow_block', 'blue_ice', 'grass_block', 'dirt', 'pale_moss_block'): w.set(cx + x, y, cz + z, ICE if q < th / 2 - 1 else ['packed_ice', 'snow_block'])
    for x, z, yaw, tilt, l, b, th in ((-20, 11, 1.4, .75, 6, 4, 2.4), (27, 5, .5, .8, 8, 4, 2.6), (24, -9, -1, .7, 7, 5, 2.4), (6, -12, -1.5, .8, 8, 5, 2.8),
                                      (-8, -12, -1.7, .65, 7, 5, 2.6), (-27, -5, -2.6, .7, 7, 5, 2.6), (-29, 6, 2.6, .5, 6, 4, 2.2), (30, 18, .9, .35, 5, 4, 2), (-32, 17, 2.2, .3, 5, 4, 2)): plate(x, z, yaw, tilt, l, b, th)
    w.spikes(24, 6, 4, 3, 9, .35); w.spikes(-24, 10, 5, 4, 8, .3); w.spikes(0, -14, 8, 9, 10, .3)
    w.grow(.1, .0, .07, .02, lambda x, y, z: y > 0)
    w.set(*out(6, -2, -1), 'soul_lantern[hanging=false]'); w.set(*out(10, -2, 1), 'soul_lantern[hanging=false]'); w.set(*out(-16, 5, 2), 'barrel[facing=up]')
    for x, z in ((8, 22), (10, 23), (9, 25)): w.set(x, 0, z, 'barrel[facing=%s]' % pick(w, ['up', 'east', 'south']))
    man(w, 15, 0, 22)
    return 46, [(22, 13, 60), (3, 16, 0), 52, 7], [(-54, 19, 37), (-5, 15, 0), 52, 7]


# ------------------------------------------------------------------ 3
def mine(w):
    """Timber headframe, the trestle that carried the coal off, and ropeway pylons running into the mist."""
    log, strip = 'spruce_log[axis=y]', 'stripped_spruce_log[axis=y]'
    plank = ['spruce_planks', 'spruce_planks', 'dark_oak_planks']
    hx = -16
    # shaft
    for x in range(-4, 5):
        for z in range(-4, 5):
            if max(abs(x), abs(z)) == 4: w.box(hx + x, -12, z, hx + x, 0, z, RUBBLE)
            elif max(abs(x), abs(z)) < 4: w.box(hx + x, -12, z, hx + x, 0, z, 'air')
    w.box(hx - 3, -14, -3, hx + 3, -12, 3, ICE); w.spikes(hx - 2, -2, 3, 1, 2); w.set(hx + 2, -11, 2, 'soul_lantern[hanging=false]')
    H = 24
    def leg(sx, sz, y): k = y / H; return hx + sx * (6 - 3.2 * k), y, sz * (6 - 3.2 * k)
    for sx in (-1, 1):
        for sz in (-1, 1): w.line(leg(sx, sz, 0), leg(sx, sz, H), log)
    lv = (0, 7, 13, 19, 24)
    for i, y in enumerate(lv):
        for a, b in (((-1, -1), (1, -1)), ((-1, 1), (1, 1)), ((-1, -1), (-1, 1)), ((1, -1), (1, 1))):
            if y: w.line(leg(*a, y), leg(*b, y), 'stripped_spruce_log[axis=%s]' % ('x' if a[1] == b[1] else 'z'))
            if i < 4: w.line(leg(*(a if i % 2 else b), y), leg(*(b if i % 2 else a), lv[i + 1]), strip, True)
    for sz in (-1, 1): w.line((hx - 17, 0, sz * 4), (hx - 3, H - 1, sz * 2.6), log)  # raking legs against the pull of the rope
    for k in (.25, .5, .75): w.line((hx - 17 + 14 * k, (H - 1) * k, -4 + 1.4 * k), (hx - 17 + 14 * k, (H - 1) * k, 4 - 1.4 * k), 'stripped_spruce_log[axis=z]')
    w.box(hx - 5, H, -4, hx + 5, H, 4, plank); w.box(hx - 2, H, -1, hx + 2, H, 1, 'air')
    for x in range(-5, 6):
        for z in (-4, 4): w.set(hx + x, H + 1, z, 'spruce_fence')
    for z in range(-3, 4): w.set(hx + 5, H + 1, z, 'spruce_fence')
    # the wheel
    for x in range(-5, 6):
        for y in range(-5, 6):
            d = math.hypot(x, y)
            if 3.9 < d < 5.1: w.set(hx + x, H + 6 + y, 0, ['polished_blackstone', 'blackstone', 'polished_blackstone'])
            elif d < .6: w.set(hx, H + 6, 0, 'iron_block')
            elif d < 3.9 and (x == 0 or y == 0 or abs(x) == abs(y)): w.set(hx + x, H + 6 + y, 0, 'iron_bars')
    for z in (-2, 2):
        w.line((hx - 4, H + 1, z), (hx, H + 6, z), log); w.line((hx + 4, H + 1, z), (hx, H + 6, z), log)
    w.box(hx, H + 6, -2, hx, H + 6, 2, 'stripped_spruce_log[axis=z]'); w.set(hx, H + 6, 0, 'iron_block')
    w.box(hx + 4, -9, 0, hx + 4, H + 5, 0, 'iron_chain[axis=y]', True); w.box(hx + 3, -11, -1, hx + 5, -10, 1, 'iron_bars')
    # winding house
    cx, cz = hx - 1, 12
    walls(w, 6, 4, 0, 5, plank, cx, cz, log, 3); w.box(cx - 5, 0, cz - 3, cx + 5, 5, cz + 3, 'air'); gable(w, 5, -8, 6, 6, SLATE, plank, 'x', cx + 1, cz, 1)
    w.box(cx - 1, 0, cz + 4, cx + 1, 3, cz + 4, 'air'); w.box(cx - 5, 2, cz + 4, cx - 4, 3, cz + 4, 'white_stained_glass_pane'); w.box(cx + 4, 2, cz + 4, cx + 5, 3, cz + 4, 'white_stained_glass_pane')
    w.box(cx - 5, 6, cz - 3, cx - 4, 14, cz - 2, ['bricks', 'cobbled_deepslate', 'tuff_bricks', 'tuff_bricks'])
    w.set(cx + 3, 0, cz - 2, 'barrel[facing=up]'); w.set(cx + 3, 0, cz - 1, 'barrel[facing=south]')
    # trestle to the tip
    x0, x1 = hx + 5, 34
    def deck(x): return 13 - (x - x0) * .14
    gap = range(11, 17)
    for x in range(x0, x1 + 1):
        y = round(deck(x))
        if x in gap: continue
        for z in range(-2, 3): w.set(x, y, z, plank) if w.r() < .94 else None
        same = round(deck(x + 1)) == y
        w.set(x, y + 1, 0, 'rail[shape=east_west]' if same else 'air')
        for z in (-2, 2):
            if w.r() < .8: w.set(x, y + 1, z, 'spruce_fence')
    for x in range(x0 + 3, x1 + 1, 6):
        y = round(deck(x)) - 1
        broken = x in gap or x + 1 in gap
        for sz in (-1, 1): w.line((x, 0, sz * 4), (x, y if not broken else y - 4, sz * (2 if not broken else 2.7)), log)
        if broken: continue
        w.box(x, y, -3, x, y, 3, 'stripped_spruce_log[axis=z]'); w.line((x, 0, -4), (x, y, 2), strip, True); w.line((x, 0, 4), (x, y, -2), strip, True)
    for x in range(x0 + 1, x0 + 11):  # the part next to the shaft still has its roof
        y = round(deck(x))
        for z in (-2, 2): w.box(x, y + 1, z, x, y + 3, z, plank if x % 4 else 'white_stained_glass_pane')
        for z, f in ((-3, 'south'), (3, 'north'), (-2, 'south'), (2, 'north')): w.set(x, y + 4 + (abs(z) < 3), z, stair(pick(w, SLATE), f))
        w.box(x, y + 6, -1, x, y + 6, 1, SLATE)
    w.line((11, 11, -2), (16, 1, 0), 'stripped_spruce_log[axis=x]'); w.line((12, 10, 1), (17, 0, 3), plank); w.line((16, 8, 1), (13, 2, 2), strip)
    # tip with coal
    for i in range(3): w.box(x1 - 1, round(deck(x1)) - 1 - i, -2 + i, x1 + 3 - i, round(deck(x1)) - 1 - i, 2 - i, plank)
    coal = ['coal_block', 'coal_block', 'black_concrete_powder', 'blackstone', 'gravel']
    w.heap(x1 + 4, 1, 7, 5, coal); w.heap(x1 - 6, 9, 5, 3, coal); w.heap(hx + 12, 12, 4, 2, coal)
    # ropeway
    def pylon(x, z, h, lean=0):
        for sx in (-1, 1):
            for sz in (-1, 1): w.line((x + sx * 3, 0, z + sz * 2.4), (x + sx * .6 + lean, h, z + sz * .6), log)
        for k in (.3, .62): w.box(x - 3 + 2.4 * k + lean * k, h * k, z, x + 3 - 2.4 * k + lean * k, h * k, z, strip); w.line((x + lean * k, h * k, z - 2), (x + lean * k, h * k, z + 2), 'stripped_spruce_log[axis=z]')
        w.box(x + lean, h + 1, z - 5, x + lean, h + 1, z + 5, 'stripped_spruce_log[axis=z]'); w.box(x + lean, h + 2, z - 2, x + lean, h + 2, z + 2, 'spruce_slab[type=bottom]')
        for sz in (-4, 4):
            if w.r() < .75: w.box(x + lean, h - 2, z + sz, x + lean, h, z + sz, 'iron_chain[axis=y]'); w.set(x + lean, h - 3, z + sz, 'cauldron')
    pylon(20, -24, 14); pylon(-4, -32, 14, 2); pylon(44, -17, 13, -1)
    w.erode(lambda x, y, z: z > 12 and x > -16 and y > 2 and noise(x, y, z, 3.5, 4) > .42)  # the winding house is falling in
    w.erode(lambda x, y, z: y > 3 and noise(x, y, z, 2.2, 14) > .88)
    w.settle(['spruce_planks', 'pale_oak_planks', 'spruce_slab[type=bottom]', 'cobbled_deepslate'], .4)
    w.spikes(hx - 9, -8, 7, 5, 10); w.spikes(13, -5, 6, 3, 7); w.spikes(hx + 2, 5, 4, 2, 5)
    w.grow(.12, .03, .05, .01)
    man(w, 3, 0, 12)
    return 40, [(24, 14, 56), (3, 14, 0), 54, 7], [(-53, 20, -34), (-8, 14, 0), 52, 8]


# ------------------------------------------------------------------ 4
def broch(w):
    """Double-walled stone tower burst open by the ice that grew inside."""
    H = 21
    def top(a):  # highest towards the back left, gone towards the front right
        d = abs((a - .75 + math.pi) % (2 * math.pi) - math.pi)
        return 3 + (H - 3) * max(0, min(1, (d - .35) / 1.5)) ** .8 + 3 * (noise(math.cos(a) * 9 + 20, 0, math.sin(a) * 9 + 20, 2.2, 5) - .5)
    courses = [['cobbled_deepslate', 'tuff', 'cobbled_deepslate'], ['tuff', 'andesite', 'cobblestone'], ['cobblestone', 'stone', 'andesite'], ['andesite', 'stone', 'tuff']]
    for x in range(-12, 13):
        for z in range(-12, 13):
            r, a = math.hypot(x, z), math.atan2(z, x)
            for y in range(int(top(a)) + 1):
                ro, ri = 10.6 - .13 * y, 4.9 + .02 * y
                if ri < r <= ro:
                    gallery = y > 2 and ri + 1.6 < r < ro - 1.6
                    if gallery and y % 5 != 0: w.set(x, y, z, 'air'); continue
                    c = courses[min(3, int(y / H * 3 + noise(x + 40, y, z + 40, 3, 6) * 1.6))]
                    w.set(x, y, z, ['smooth_stone_slab[type=top]', 'smooth_stone_slab[type=top]'] if gallery else c)
                elif r <= ri and y == 0: w.set(x, -1, z, RUBBLE)
    # door, with a triangular lintel
    for d in range(4, 12):
        for k in (-1, 0, 1):
            for y in (0, 1, 2): w.set(k - 3, y, d, 'air')
        w.set(-3, 3, d, 'air')
    for k in (-5, -1): w.box(k, 0, 10, k, 2, 10, 'polished_deepslate')
    w.box(-5, 4, 10, -1, 4, 10, 'polished_deepslate'); w.set(-4, 3, 10, stair('polished_deepslate', 'west', 'top')); w.set(-2, 3, 10, stair('polished_deepslate', 'east', 'top'))
    # slits into the hollow wall
    for a in (2.4, 3.1, 3.8, 4.5, 5.2):
        for y in (4, 8, 12, 16):
            for r in (4, 5, 6):
                w.set(math.cos(a) * r, y, math.sin(a) * r, 'air'); w.set(math.cos(a) * r, y + 1, math.sin(a) * r, 'air')
    w.erode(lambda x, y, z: y > 2 and noise(x, y, z, 2.6, 3) > .86)
    w.settle(RUBBLE, .3)
    for x, z, r, h in ((10, 9, 7, 5), (15, 12, 4, 2.5), (6, 13, 4, 2.5), (13, 3, 4, 3)): w.heap(x, z, r, h, RUBBLE, ['cobbled_deepslate_slab[type=bottom]', 'andesite_slab[type=bottom]', 'cobblestone_slab[type=bottom]'])
    for b, t, r in (((0, -2, 0), (2, 29, -1), 3.1), ((1, -2, 1), (13, 18, 9), 2.6), ((-1, -2, -1), (-6, 24, -5), 2.2), ((1, -2, 2), (7, 14, 14), 2.0), ((2, -2, -1), (15, 14, -1), 2.0), ((-1, -2, 1), (-4, 13, 4), 1.5)): w.shard(b, t, r, butt=.3)
    w.spikes(12, 11, 7, 6, 6, .4)
    w.grow(.22, .05, .03, .01)
    w.set(-3, 0, 8, 'soul_lantern[hanging=false]'); w.set(-7, 1 + 5, -2, 'barrel[facing=up]')
    for i in range(6): w.set(-3 + (i % 2) * .6, -1, 12 + i, RUBBLE); w.set(-4, -1, 12 + i, 'gravel')
    man(w, -6, 0, 15); w.tree(-19, -10, 8)
    return 22, [(20, 14, 41), (3, 12, 0), 50, 9], [(26, 38, 27), (2, 7, 0), 46, 9]


# ------------------------------------------------------------------ 5
def hut(w):
    """Log store on living stumps, the one behind the tales of the hut on legs."""
    bark = 'pale_oak_wood[axis=y]'
    F = 9
    for lx, lz, dx, dz in ((-3, 2, -1.5, 1), (3, 2, 1.8, .8), (0, -3, 0, -1.6)):
        pts = [(lx, F - 1, lz), (lx + dx * .9, F - 4, lz + dz), (lx + dx * .5, 2, lz + dz * .5)]
        for a, b in zip(pts, pts[1:]):
            for i, k in ((0, 0), (1, 0), (0, 1), (-1, 0), (0, -1)): w.line((a[0] + i, a[1], a[2] + k), (b[0] + i, b[1], b[2] + k), bark)
        c = pts[2]
        for n in range(7):  # roots
            t = n * 2 * math.pi / 7 + w.r(-.2, .2); L = w.r(3, 5.5)
            p = (c[0] + math.cos(t) * L * .5, 1.4, c[2] + math.sin(t) * L * .5)
            w.line(c, p, bark); w.line(p, (c[0] + math.cos(t) * L, -1, c[2] + math.sin(t) * L), bark)
    # floor beams and cabin
    for z in (-4, 0, 4): w.box(-6, F, z, 6, F, z, 'spruce_log[axis=x]')
    w.box(-5, F + 1, -5, 5, F + 1, 5, ['spruce_planks', 'spruce_planks', 'dark_oak_planks'])
    for y in range(F + 2, F + 7):
        for k in range(-4, 5):
            even = y % 2 == 0
            for s in (-3, 3):
                if even or abs(k) < 4: w.set(k, y, s, 'dark_oak_log[axis=x]')
                if not even or abs(k) < 4: w.set(s, y, k, 'dark_oak_log[axis=z]')
                if abs(k) == 3 and not even: w.set(s, y, k, 'dark_oak_log[axis=z]')
                if abs(k) == 3 and even: w.set(k, y, s, 'dark_oak_log[axis=x]')
    w.box(-2, F + 2, -2, 2, F + 6, 2, 'air')
    w.box(-3, F + 7, -3, 3, F + 7, 3, 'spruce_planks')
    gable(w, 6, -6, 6, F + 6, SLATE, 'spruce_planks', rise=1, inset=3)
    for z in (-6, 6):
        for i in range(6):
            for sg, f in ((-1, 'east'), (1, 'west')): w.set(sg * (6 - i), F + 6 + i, z, stair('pale_oak_planks', f)); w.set(sg * (5 - i), F + 6 + i, z, 'pale_oak_planks' if i < 5 else 'air')
        w.set(0, F + 12, z, 'pale_oak_planks'); w.set(0, F + 11, z, 'pale_oak_planks')
        for sg, f in ((-1, 'east'), (1, 'west')): w.set(sg, F + 13, z, 'pale_oak_fence'); w.set(sg, F + 12, z, 'pale_oak_fence')
    w.box(0, F + 2, 3, 0, F + 3, 3, 'air'); w.set(0, F + 2, 3, 'spruce_door[facing=north,half=lower,hinge=left,open=true]'); w.set(0, F + 3, 3, 'spruce_door[facing=north,half=upper,hinge=left,open=true]')
    w.set(0, F + 9, 3, 'iron_bars')
    for z in (-1, 0, 1): w.set(3, F + 4, z, 'light_blue_stained_glass' if z == 0 else 'dark_oak_log[axis=z]')
    w.set(2, F + 4, 0, 'soul_lantern[hanging=false]')
    w.box(-3, F + 8, -2, -3, F + 14, -2, ['cobbled_deepslate', 'tuff', 'cobblestone']); w.set(-3, F + 15, -2, 'cobbled_deepslate_wall')
    for k in range(-5, 6):
        if abs(k) > 1: w.set(k, F + 2, 5, 'spruce_fence')
    # broken ladder, charms under the floor
    for y in range(F - 4, F + 1): w.set(0, y, 6, 'ladder[facing=south]')
    w.box(0, F - 2, 5, 0, F, 5, 'spruce_log[axis=y]')
    for x, z, n in ((-4, 5, 2), (4, 5, 3), (-5, -2, 2), (5, -3, 3), (2, 0, 2)):
        w.box(x, F - n, z, x, F, z, 'iron_chain[axis=y]', True); w.set(x, F - n - 1, z, pick(w, ['soul_lantern[hanging=true]', 'bone_block[axis=y]', 'bone_block[axis=x]']))
    w.set(-1, F + 2, -2, 'barrel[facing=up]'); w.set(0, F + 2, -2, 'barrel[facing=south]')
    w.erode(lambda x, y, z: y > F + 7 and x < -1 and z < 3 and noise(x, y, z, 2.6, 7) > .6)
    w.settle(['spruce_slab[type=bottom]', 'spruce_planks'], .3)
    for x, y, z in w.cells():
        if y > F + 6 and w.solid(x, y, z) and w.air(x, y + 1, z) and noise(x, y, z, 4, 2) > .52: w.set(x, y + 1, z, CARPET)
    w.grow(.12, .22, .05, .01, lambda x, y, z: y > 3)
    # ring of posts with skulls of bone
    for i in range(16):
        t = i * 2 * math.pi / 16
        if i in (4, 9, 12): continue
        x, z = math.cos(t) * 13, math.sin(t) * 13; h = 1 + int(w.r(0, 2.4))
        w.box(x, 0, z, x, h, z, 'pale_oak_fence')
        if w.r() < .55: w.set(x, h + 1, z, 'bone_block[axis=y]')
    w.spikes(-9, -9, 5, 3, 6); w.tree(-19, -14, 11); w.tree(19, -17, 9); man(w, 4, 0, 12)
    return 20, [(15, 6, 31), (0, 11, 0), 50, 10], [(-24, 20, 20), (0, 10, 0), 50, 10]


# ------------------------------------------------------------------ 6
def farm(w):
    """Row of turf houses sinking back into the ground."""
    turf = 'pale_moss_block'
    board, dark = ['pale_oak_planks'] * 5 + ['stripped_pale_oak_log[axis=y]'] * 3 + ['spruce_planks', 'air'], 'dark_oak_log[axis=y]'
    # the turf body: one mound with the houses cut into it
    for x in range(-17, 18):
        for z in range(-15, 6):
            e = max(0, abs(x) - 12) / 4 + max(0, -8 - z) / 6
            n = 5.2 * (1 - e) + (noise(x, 0, z, 4, 3) - .5) * 1.4 if e > 0 or z < -7 else 4
            for y in range(int(n)):
                core = y < 2
                w.set(x, y, z, (['cobblestone', 'cobbled_deepslate', 'tuff', 'andesite'] if z >= 3 or abs(x) > 11 else 'dirt') if core else turf)
    for cx, a, y0, gone in ((-8, 3, 4, False), (0, 4, 4, False), (8, 3, 4, True)):
        w.box(cx - a + 1, 0, -6, cx + a - 1, 4 + a, 5, 'air')
        for i in range(a + 2):  # turf roof, one block thick over rafters
            u = a + 1 - i; y = y0 + i
            for z in range(-8, 6):
                for s in (-1, 1):
                    w.set(cx + s * u, y, z, turf)
                    if u and z % 3 == 0 and -7 < z < 5: w.set(cx + s * (u - 1), y, z, 'spruce_log[axis=x]', True)
            for k in range(-u, u + 1): w.set(cx + k, y, -7, 'dirt', True)
        for k in range(-a, a + 1):  # gable front
            for y in range(0, y0 + a - abs(k) + 1): w.set(cx + k, y, 5, board)
            w.set(cx + k, y0 + a - abs(k) + 1, 6, stair('dark_oak_planks', 'east' if k < 0 else 'west') if k else 'dark_oak_planks')
            w.set(cx + k, y0 + a - abs(k), 6, stair('dark_oak_planks', 'west' if k < 0 else 'east', 'top') if k else 'dark_oak_fence')
        for k in (-a, a): w.box(cx + k, 0, 5, cx + k, y0, 5, dark)
        w.set(cx, y0 + a + 2, 6, 'dark_oak_fence'); w.box(cx - 1, y0 + 1, 5, cx + 1, y0 + 1, 5, 'dark_oak_planks')
        w.set(cx, y0 + 2, 5, 'white_stained_glass_pane')
        if cx == 0:
            w.box(0, 0, 5, 0, 1, 5, 'air'); w.box(-1, 0, 5, -1, 2, 5, dark); w.box(1, 0, 5, 1, 2, 5, dark); w.set(0, 2, 5, 'dark_oak_planks')
            w.set(0, 0, 5, 'dark_oak_door[facing=north,half=lower,hinge=left,open=true]'); w.set(0, 1, 5, 'dark_oak_door[facing=north,half=upper,hinge=left,open=true]')
        else: w.box(cx - 1, 1, 5, cx + 1, 2, 5, 'white_stained_glass_pane'); w.set(cx, 1, 5, 'dark_oak_planks'); w.set(cx, 2, 5, 'dark_oak_planks')
        w.box(cx - a + 1, -1, -6, cx + a - 1, -1, 4, ['spruce_planks', 'gravel', 'spruce_planks'])
        if gone:  # fell in; the rafters stay
            w.erode(lambda x, y, z: abs(x - cx) < 5 and y > 3 and -6 < z < 6 and parse(w.get(x, y, z))[0] != 'spruce_log' and noise(x, y, z, 3.5, 9) + (5 - z) * .03 > .34)
            for z in (-5, -2, 1, 4):
                for i in range(a + 1): w.set(cx - a + i, y0 + i, z, 'spruce_log[axis=x]'); (w.set(cx + a - i, y0 + i, z, 'spruce_log[axis=x]') if z != 1 or i < 2 else None)
            w.heap(cx, -1, 3, 2, ['pale_moss_block', 'tuff', 'pale_moss_block'])
    w.box(-4, 6, -4, -4, 10, -4, ['cobblestone', 'cobbled_deepslate']); w.set(-4, 11, -4, 'cobblestone_wall')
    w.set(-1, 0, -5, 'barrel[facing=up]'); w.set(0, 0, -2, 'soul_lantern[hanging=false]'); w.set(1, 0, -5, 'smoker[facing=south]'); w.set(-8, 0, 0, 'soul_lantern[hanging=false]')
    # flagstones, wall, graves, boat
    for x in range(-13, 14):
        for z in (6, 7, 8):
            if noise(x, 2, z, 2, 4) > .4: w.set(x, -1, z, RUBBLE)
    for x in range(-20, 21):
        z = 17 + round(1.5 * math.sin(x / 6))
        if abs(x) > 2 and noise(x, 1, 3, 2.5, 4) > .32: w.set(x, 0, z, RUBBLE); (w.set(x, 1, z, 'cobblestone_slab[type=bottom]') if w.r() < .5 else None)
    for x, z in ((14, 12), (17, 13), (20, 11), (16, 9), (19, 8)): grave(w, x, z)
    w.erode(lambda x, y, z: y > 1 and z == 6 and w.r() < .12)
    for x, y, z in w.cells():
        if y > 2 and w.get(x, y, z) == 'pale_moss_block' and w.air(x, y + 1, z) and w.r() < .3: w.set(x, y + 1, z, CARPET)
    w.spikes(-18, -6, 6, 4, 8, .3); w.spikes(9, -3, 4, 2, 9, .2)
    w.grow(.05, .03, .12, .02, lambda x, y, z: z > 3)
    w.tree(21, -9, 9); man(w, 3, 0, 10)
    return 24, [(17, 8, 34), (1, 4, 0), 48, 10], [(25, 19, 22), (2, 2, -2), 50, 10]


# ------------------------------------------------------------------ 7
def abbey(w):
    """Gothic abbey without its roof; the rose window froze over."""
    st = ['stone_bricks'] * 9 + ['cracked_stone_bricks'] * 4 + ['andesite', 'tuff_bricks', 'tuff_bricks', 'tuff_bricks', 'stone']
    L = 21
    def end(z, out, rose):
        """A gable wall across the nave; out = direction away from the nave."""
        for x in range(-8, 9):
            for y in range(0, 37):
                if y > 24 and abs(x) > (36 - y) * .62: continue
                if rose:
                    hole = any(arch(x - c, y, 1.1, 3, 11 if c else 13) for c in (-4, 0, 4))
                    d = math.hypot(x, y - 21)
                    for k in (0, 1): w.set(x, y, z - k * out, 'air' if hole or d < 5.2 else st)
                    if d < 5.2:
                        q = y - 21; spoke = x == 0 or q == 0 or abs(x) == abs(q)
                        w.set(x, y, z, 'calcite' if d > 4.4 or spoke and d > 1.2 else ['blue_ice', 'light_blue_stained_glass', 'packed_ice'])
                    elif hole and abs(x) % 4 == 0 and y > 8: w.set(x, y, z, 'iron_bars')
                else:
                    big, door = arch(x, y, 4.2, 10, 18), arch(x, y, 2.2, 0, 4)
                    for k in (0, 1): w.set(x, y, z - k * out, 'air' if big or door else st)
                    if big and (abs(x) == 2 and y < 20 or y == 19 and abs(x) < 4 and x % 4 != 0 or 1.6 < math.hypot(x, y - 21.5) < 2.4 or x == 0 and y < 18): w.set(x, y, z, 'calcite')
                    elif big and y < 18 and noise(x + 9, y, 3, 2.4, 5) > .66: w.set(x, y, z, 'iron_bars')
                    rim = (arch(x, y, 3.2, 0, 4) and not door) or (arch(x, y, 5.2, 9, 18) and not big)
                    if rim: w.set(x, y, z + out, 'calcite')
        for x in (-9, 9):  # corner turrets
            h = 33 if x < 0 or rose else 22
            for i in (-1, 0, 1):
                for k in (-1, 0, 1):
                    for y in range(h):
                        w.set(x + i, y, z + k, 'polished_tuff' if y % 9 == 8 else st)
            if h > 30:
                ring(w, 1, 1, h, 1, ['stone_bricks'], 1, x, z); w.box(x, h, z, x, h + 4, z, 'stone_bricks'); w.set(x, h + 5, z, 'stone_brick_wall'); w.set(x, h + 6, z, 'stone_brick_wall')
    end(L, 1, False); end(-L, -1, True)
    # nave arcades with a wall of windows over them, aisle walls
    piers = range(-L + 6, L, 6)
    for sx in (-1, 1):
        for z in range(-L + 1, L):
            k = (z + L) % 6; u = k - 3
            for y in range(0, 22):
                if not arch(u, y, 2.2, 0, 7) and not arch(u, y, 1.1, 13, 17): w.set(sx * 7, y, z, st)
            w.set(sx * 8, 11, z, slab('stone_bricks', 'top')); w.set(sx * 6, 11, z, slab('stone_bricks', 'top'))
            for y in range(0, 9):
                if not arch(u, y, 1.1, 2, 5): w.set(sx * 13, y, z, st)
        for z in piers:
            for y in range(0, 20):
                for i, k in ((1, 0), (-1, 0), (0, 1), (0, -1)): w.set(sx * 7 + i, y, z + k, st if y > 8 else 'polished_tuff' if y in (0, 8) else st, y > 8)
            for y in range(0, 12): w.set(sx * 14, y, z, st); w.set(sx * 15, y, z, st) if y < 8 else None
            w.set(sx * 14, 12, z, stair('stone_bricks', 'west' if sx > 0 else 'east'))
            for i in range(5): w.set(sx * (13 - i), 12 + i, z, 'stone_bricks'); w.set(sx * (13 - i), 13 + i, z, stair('stone_bricks', 'west' if sx > 0 else 'east'))  # flying buttress
    for x in range(-12, 13):
        for z in range(-L, L + 1):
            n = noise(x, 0, z, 4, 6)
            if n < .62: w.set(x, -1, z, ['polished_andesite', 'stone_bricks', 'cracked_stone_bricks', 'andesite'])
    # decay: the side to the viewer went down first
    def lost(x, y, z):
        n = noise(x, y, z, 5, 11) * .7 + noise(x, y, z, 2.2, 12) * .3
        if z >= L - 1 and z <= L + 2 or z <= 1 - L:
            e = 40 if z < 0 else 37 if x < 4 else 31 - (x - 4) * 1.6
            return y > e + (n - .5) * 12 and abs(x) < 8 or (n > .84 and 2 < y)
        if x > 5: return y > 4 + 15 * n * (.35 + abs(z + 2) / 26) - (5 if x > 10 else 0)
        if x < -5: return y > 30 * n + 6 + (6 if z < 0 else -2)
        return False
    w.erode(lost)
    w.settle(['stone_bricks', 'cracked_stone_bricks', 'stone_brick_slab[type=bottom]', 'andesite', stair('stone_bricks', 'east')], .5, 3)
    for x, z, r, h in ((9, 4, 4, 3), (12, 12, 4, 2.5), (6, -6, 3, 2), (11, -12, 4, 2.5), (7, 23, 3, 2), (-9, 9, 3, 1.6)): w.heap(x, z, r, h, ['stone_bricks', 'cracked_stone_bricks', 'andesite', 'cobblestone'], ['stone_brick_slab[type=bottom]', 'andesite_slab[type=bottom]'])
    # altar
    w.box(-4, 0, -19, 4, 0, -15, 'polished_tuff'); w.box(-4, 0, -14, 4, 0, -14, stair('tuff_bricks', 'north')); w.box(-1, 1, -18, 1, 1, -18, 'chiseled_tuff'); w.set(0, 2, -18, 'soul_lantern[hanging=false]')
    for x in (-3, 3): w.box(x, 1, -17, x, 2, -17, 'stone_brick_wall'); w.set(x, 3, -17, 'soul_lantern[hanging=false]')
    w.set(2, 1, -19, 'barrel[facing=up]')
    w.spikes(-4, -19, 4, 2, 9, .15); w.spikes(5, -20, 5, 2, 12, .1); w.spikes(14, -20, 8, 5, 12); w.spikes(-13, -18, 5, 3, 9)
    w.grow(.24, .05, .035, 0)
    for x, z in ((14, 26), (17, 29), (12, 30), (19, 25), (16, 33), (-13, 27), (-16, 30), (-12, 32), (-18, 26), (-15, 35), (21, 31)): grave(w, x, z)
    w.tree(-22, 18, 9); w.tree(25, -16, 10); man(w, 2, 0, 27)
    return 34, [(38, 15, 62), (0, 17.5, 0), 50, 6.5], [(0, 7, 14), (0, 14, -20), 70, 7]


# ------------------------------------------------------------------ 8
def small(w):
    """Small things to scatter: way cairn, stone man, last camp."""
    # way cairn
    cx, cz = -13, 0
    for y in range(6):
        r = 2.7 - y * .36
        for x in range(-3, 4):
            for z in range(-3, 4):
                if math.hypot(x, z) < r + (noise(x, y, z, 1.6, 4) - .5) * .9: w.set(cx + x, y, cz + z, RUBBLE)
    w.box(cx, 5, cz, cx, 10, cz, 'pale_oak_fence'); w.box(cx + 1, 10, cz, cx + 1, 10, cz, 'pale_oak_fence'); w.set(cx + 1, 9, cz, 'soul_lantern[hanging=true]')
    for x, z, m in ((-3, 1, 'cobblestone'), (2, 3, 'andesite'), (-1, 3, 'tuff')): w.set(cx + x, 0, cz + z, m + '_slab[type=bottom]')
    w.set(cx, 1, cz + 2, 'air'); w.set(cx, 1, cz + 1, 'barrel[facing=south]')
    # stone man
    for x in (-2, 2): w.box(x, 0, 0, x, 2, 1, ['cobbled_deepslate', 'tuff']); w.set(x, 1, 1, 'tuff')
    w.box(-3, 3, 0, 3, 3, 1, ['andesite', 'polished_andesite']); w.box(-1, 4, 0, 1, 5, 1, ['tuff', 'cobbled_deepslate', 'stone'])
    w.box(-5, 6, 0, 4, 6, 1, ['andesite', 'polished_andesite']); w.box(-5, 5, 0, -5, 5, 0, 'andesite_slab[type=top]'); w.box(-1, 7, 0, 1, 7, 1, ['cobbled_deepslate', 'tuff']); w.box(0, 8, 0, 0, 8, 1, 'tuff'); w.set(0, 9, 0, 'andesite_slab[type=bottom]')
    w.spikes(3, -2, 3, 1.5, 5)
    # last camp
    cx, cz = 14, 0
    for z in range(-4, 4):
        for i in range(5):
            for s in (-1, 1):
                if s > 0 and z > 0 and noise(i, 0, z + 9, 2, 3) > .45: continue
                w.set(cx + s * (4 - i), i, cz + z, ['white_wool', 'light_gray_wool', 'white_wool'])
                if i < 4: w.set(cx + s * (3 - i), i, cz + z, 'air')
    for z in (-5, 4): w.box(cx, 0, cz + z, cx, 6, cz + z, 'spruce_fence')
    w.box(cx, 5, cz - 5, cx, 5, cz + 4, 'stripped_spruce_log[axis=z]')
    w.box(cx - 2, 0, cz - 3, cx - 2, 0, cz, 'light_gray_carpet'); w.box(cx + 1, 0, cz - 3, cx + 1, 0, cz - 1, 'light_gray_carpet'); w.set(cx, 0, cz - 4, 'barrel[facing=up]'); w.set(cx - 1, 0, cz - 4, 'soul_lantern[hanging=false]')
    w.set(cx - 2, 0, cz + 8, 'campfire[facing=north,lit=false]'); w.set(cx - 4, 0, cz + 9, 'stripped_spruce_log[axis=z]'); w.set(cx - 4, 0, cz + 8, 'stripped_spruce_log[axis=z]'); w.set(cx - 1, 0, cz + 10, 'stripped_spruce_log[axis=x]')
    for x in range(5, 10):  # sledge
        for z in (6, 7, 8): w.set(cx + x, 0, cz + z - 2, 'spruce_slab[type=top]' if z == 7 else 'dark_oak_trapdoor[facing=north,half=bottom,open=false]')
    w.set(cx + 6, 1, cz + 5, 'barrel[facing=east]'); w.set(cx + 8, 1, cz + 5, 'white_wool'); w.set(cx + 7, 1, cz + 5, 'spruce_slab[type=bottom]')
    w.spikes(cx + 4, -6, 6, 2.5, 7, .3); w.spikes(cx + 7, 1, 4, 2, 4, .4)
    w.grow(.2, .0, .0, 0)
    for k in range(4):  # the way on: cairns fading into the mist
        x, z = -22 - k * 9, -14 - k * 13
        for y in range(4): w.box(x - (y < 2), y, z - (y < 2), x + (y < 2), y, z + (y < 2), RUBBLE)
        w.box(x, 4, z, x, 7, z, 'pale_oak_fence'); w.set(x, 8, z, 'soul_lantern[hanging=false]')
    man(w, -7, 0, 6)
    return 24, [(3, 6, 30), (1, 4, 0), 50, 12], [(29, 8, 18), (14, 2, 0), 45, 12]


ALL = {'church': church, 'ship': ship, 'mine': mine, 'broch': broch, 'hut': hut, 'farm': farm, 'abbey': abbey, 'small': small}


def build(name, out, fast):
    w = World(seed=list(ALL).index(name) + 3)
    clear, *views = ALL[name](w)
    cells = [c for c in w.cells() if 'person' not in w.get(*c)]
    core = [c for c in cells if c[1] >= 0]
    size = [max(c[i] for c in core) - min(c[i] for c in core) + 1 for i in range(3)]
    print(name, 'size', size, 'blocks', len(cells), w.used()[:12], flush=True)
    w.scene(clear, [v[0] for v in views]); w.connect()
    b = os.path.join(out, name + '.bin'); w.save(b)
    W, H, spp = (800, 500, 6) if fast else (1600, 1000, 40)
    with open(b + '.txt', 'w') as f:
        for i, (pos, look, fov, fog) in enumerate(views):
            f.write(' '.join(map(str, [os.path.join(out, '%s_%d.png' % (name, i + 1)).replace('\\', '/'), W, H, spp, fov, fog / 1000, *w.cam(pos, look)])) + '\n')
    return b


if __name__ == '__main__':
    out, names = sys.argv[1], [a for a in sys.argv[2:] if a in ALL] or list(ALL)
    for n in names:
        b = build(n, out, '--fast' in sys.argv)
        subprocess.run(['java', os.path.join(os.path.dirname(os.path.abspath(__file__)), 'Trace.java'), b, b + '.txt'], check=True, stdout=subprocess.DEVNULL)
        os.remove(b); os.remove(b + '.txt')
