"""Voxel canvas for structure designs: real block states, drawn with the models and textures of the local 1.21.11 client."""
import io, json, math, os, struct, zipfile
from collections import Counter, deque

import numpy as np
from PIL import Image

JAR = os.path.join(os.environ['APPDATA'], '.minecraft/versions/1.21.11/1.21.11.jar')
_z = zipfile.ZipFile(JAR)
G = 20                      # y of the top ground block
GRASS = (0xB4, 0xBA, 0xBA)  # colours of the frozen mist biome
LEAF = (0xA9, 0xAF, 0xAE)
LIGHT = {'soul_lantern': (.35, .8, 1), 'soul_campfire': (.35, .8, 1.1), 'lantern': (1.1, .7, .35), 'campfire': (1.2, .75, .35)}
DIRS = {'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0)}
H4 = ('north', 'east', 'south', 'west')


def _path(ref, kind): return 'assets/minecraft/%s/%s' % (kind, ref.replace('minecraft:', ''))


def parse(state):
    if '[' not in state: return state, {}
    n, p = state[:-1].split('[')
    return n, dict(x.split('=') for x in p.split(','))


_PART = ('_stairs', '_slab', '_fence', '_wall', '_pane', '_bars', 'lantern', 'chain', 'carpet', 'hanging_moss', 'cobweb', 'campfire', 'short_grass',
         'trapdoor', '_door', 'ladder', 'candle', 'rail', 'bush', 'person', 'rod', 'sapling', 'anvil', 'grindstone', 'bell', 'lectern', 'cauldron', 'button')


def full(st):
    if st == 'air': return False
    n = parse(st)[0]
    return not any(k in n for k in _PART)


# ---------- block states -> quads ----------
class Assets:
    def __init__(s): s.tex, s.texid, s.models = [], {}, {}

    def texture(s, ref):
        if ref not in s.texid:
            im = Image.open(io.BytesIO(_z.read(_path(ref, 'textures') + '.png'))).convert('RGBA')
            s.texid[ref] = len(s.tex)
            s.tex.append(np.asarray(im.crop((0, 0, 16, 16))))
        return s.texid[ref]

    def model(s, ref):
        if ref in s.models: return s.models[ref]
        m = json.loads(_z.read(_path(ref, 'models') + '.json'))
        tex, el = dict(m.get('textures', {})), m.get('elements')
        if 'parent' in m and not m['parent'].startswith('builtin'):
            pt, pe = s.model(m['parent'])
            tex = {**pt, **tex}
            el = el or pe
        s.models[ref] = (tex, el)
        return tex, el

    def quads(s, state):
        name, props = parse(state)
        if name in ('person', 'person_top'): return person(s, name)
        bs = json.loads(_z.read('assets/minecraft/blockstates/%s.json' % name))
        if 'variants' in bs:
            best = None
            for k, v in bs['variants'].items():
                cond = dict(c.split('=') for c in k.split(',') if c)
                if all(props.get(a, b) == b for a, b in cond.items()):
                    miss = sum(a not in props for a in cond)
                    if best is None or miss < best[0]: best = (miss, v)
            assert best, state
            parts = [best[1]]
        else:
            def ok(w):
                if 'OR' in w: return any(ok(x) for x in w['OR'])
                if 'AND' in w: return all(ok(x) for x in w['AND'])
                return all(props.get(a, 'false') in str(b).lower().split('|') for a, b in w.items())
            parts = [p['apply'] for p in bs['multipart'] if 'when' not in p or ok(p['when'])]
        out = []
        for p in parts: out += s.bake(p[0] if isinstance(p, list) else p, name)
        return out

    def bake(s, v, name):
        tex, els = s.model(v['model'])
        out = []
        for e in els or []:
            x0, y0, z0 = e['from']; x1, y1, z1 = e['to']
            for face, f in e['faces'].items():
                # corners as seen from outside: top-left, bottom-left, top-right; and the uv used when none is given
                c, duv = {
                    'up': (((x0, y1, z0), (x0, y1, z1), (x1, y1, z0)), (x0, z0, x1, z1)),
                    'down': (((x0, y0, z1), (x0, y0, z0), (x1, y0, z1)), (x0, 16 - z1, x1, 16 - z0)),
                    'north': (((x1, y1, z0), (x1, y0, z0), (x0, y1, z0)), (16 - x1, 16 - y1, 16 - x0, 16 - y0)),
                    'south': (((x0, y1, z1), (x0, y0, z1), (x1, y1, z1)), (x0, 16 - y1, x1, 16 - y0)),
                    'west': (((x0, y1, z0), (x0, y0, z0), (x0, y1, z1)), (z0, 16 - y1, z1, 16 - y0)),
                    'east': (((x1, y1, z1), (x1, y0, z1), (x1, y1, z0)), (16 - z1, 16 - y1, 16 - z0, 16 - y0)),
                }[face]
                u0, v0, u1, v1 = f.get('uv', duv)
                uv = [(u0, v0), (u0, v1), (u1, v1), (u1, v0)]
                r = f.get('rotation', 0) // 90
                uv = [uv[(i + r) % 4] for i in range(4)]
                P = np.array(c, float) / 16
                if 'rotation' in e: P = rot_el(P, e['rotation'])
                P = rot(P, v.get('x', 0), v.get('y', 0))
                t = f['texture']
                while t.startswith('#'):
                    t = tex[t[1:]]
                    if isinstance(t, dict): t = t['sprite']
                tint = (LEAF if 'leaves' in name else GRASS) if 'tintindex' in f else (255, 255, 255)
                out.append((P, uv[0], uv[1], uv[3], s.texture(t), tint))
        return out


def rot_el(P, r):
    if 'angle' not in r: return P
    o = np.array(r['origin'], float) / 16
    a = math.radians(r['angle']); c, n = math.cos(a), math.sin(a)
    q = P - o
    i, j = {'x': (1, 2), 'y': (2, 0), 'z': (0, 1)}[r['axis']]
    qi, qj = q[:, i].copy(), q[:, j].copy()
    q[:, i], q[:, j] = qi * c - qj * n, qi * n + qj * c
    if r.get('rescale'): q[:, i] /= c; q[:, j] /= c
    return q + o


def rot(P, x, y):
    q = P - .5
    for _ in range(x // 90 % 4): q = np.stack([q[:, 0], q[:, 2], -q[:, 1]], 1)
    for _ in range(y // 90 % 4): q = np.stack([-q[:, 2], q[:, 1], q[:, 0]], 1)
    return q + .5


def person(s, name):
    """A 1.8-block figure, only there to show the scale."""
    t, out, low = s.texture('block/white_concrete'), [], name == 'person'
    for (x0, y0, z0), (x1, y1, z1), col in (((4, 0, 6), (7.8, 12, 10), (60, 62, 78)), ((8.2, 0, 6), (12, 12, 10), (60, 62, 78)), ((4, 12, 6), (12, 23, 10), (150, 48, 42)),
                                            ((1, 12, 6), (3.8, 23, 10), (135, 42, 38)), ((12.2, 12, 6), (15, 23, 10), (135, 42, 38)), ((4.5, 23.2, 4.5), (11.5, 29, 11.5), (214, 170, 140))):
        if (y0 if low else -y1) > (15 if low else -16): continue
        y0, y1 = (y0, min(y1, 16)) if low else (max(y0, 16) - 16, y1 - 16)
        for c in (((x0, y1, z0), (x0, y1, z1), (x1, y1, z0)), ((x1, y1, z0), (x1, y0, z0), (x0, y1, z0)), ((x0, y1, z1), (x0, y0, z1), (x1, y1, z1)),
                  ((x0, y1, z0), (x0, y0, z0), (x0, y1, z1)), ((x1, y1, z1), (x1, y0, z1), (x1, y1, z0))):
            out.append((np.array(c, float) / 16, (0, 0), (0, 16), (16, 0), t, col))
    return out


# ---------- noise ----------
def _h(x, y, z, s):
    n = (x * 374761393 + y * 668265263 + z * 1442695041 + s * 1274126177) & 0xffffffff
    n = ((n ^ (n >> 13)) * 1274126177) & 0xffffffff
    return ((n ^ (n >> 16)) & 0xffff) / 65535


def noise(x, y, z, scale, seed=0):
    x, y, z = x / scale, y / scale, z / scale
    a, b, c = math.floor(x), math.floor(y), math.floor(z)
    f = [(t - k) ** 2 * (3 - 2 * (t - k)) for t, k in ((x, a), (y, b), (z, c))]
    r = 0
    for i in (0, 1):
        for j in (0, 1):
            for k in (0, 1):
                r += _h(a + i, b + j, c + k, seed) * (f[0] if i else 1 - f[0]) * (f[1] if j else 1 - f[1]) * (f[2] if k else 1 - f[2])
    return r


CARPET = 'pale_moss_carpet[bottom=true,north=none,east=none,south=none,west=none]'
ICE = ('packed_ice', 'packed_ice', 'packed_ice', 'blue_ice')


class World:
    """0, 0, 0 in every call is the first block above the ground in the middle of the map."""

    def __init__(s, w=190, h=100, d=190, seed=1):
        s.w, s.h, s.d, s.seed = w, h, d, seed
        s.pal, s.ids = ['air'], {'air': 0}
        s.g = np.zeros((w, h, d), np.int16)
        s.mark = np.zeros((w, h, d), bool)  # what the design put there, as opposed to the land
        s.rng = np.random.default_rng(seed)
        s.cx, s.cz = w // 2, d // 2
        for n in ('stone', 'dirt', 'grass_block', 'pale_moss_block'): s.ids[n] = len(s.pal); s.pal.append(n)
        s.g[:, :G - 2] = s.ids['stone']; s.g[:, G - 2:G] = s.ids['dirt']
        for x in range(w):
            for z in range(d):
                n = noise(x, 0, z, 9, seed) * .7 + noise(x, 5, z, 3, seed) * .3
                s.g[x, G, z] = s.ids['pale_moss_block' if n > .72 else 'grass_block']

    def at(s, x, y, z): return round(float(x)) + s.cx, round(float(y)) + G + 1, round(float(z)) + s.cz

    def inside(s, a): return 0 <= a[0] < s.w and 0 <= a[1] < s.h and 0 <= a[2] < s.d

    def set(s, x, y, z, st, keep=False):
        a = s.at(x, y, z)
        if not s.inside(a) or (keep and s.g[a]): return
        if isinstance(st, (list, tuple)): st = st[s.rng.integers(len(st))]
        if st not in s.ids: s.ids[st] = len(s.pal); s.pal.append(st)
        s.g[a] = s.ids[st]; s.mark[a] = st != 'air'

    def get(s, x, y, z):
        a = s.at(x, y, z)
        return s.pal[s.g[a]] if s.inside(a) else 'air'

    def air(s, x, y, z): return s.get(x, y, z) == 'air'

    def solid(s, x, y, z): return full(s.get(x, y, z))

    def box(s, x0, y0, z0, x1, y1, z1, st, keep=False):
        x0, y0, z0, x1, y1, z1 = (round(float(i)) for i in (x0, y0, z0, x1, y1, z1))
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1): s.set(x, y, z, st, keep)

    def line(s, a, b, st, keep=False):
        """Every block shares a face with the next one, so a leaning post does not fall apart into dots."""
        n, last = int(max(abs(b[i] - a[i]) for i in range(3))) or 1, None
        for i in range(n + 1):
            p = [round(float(a[k] + (b[k] - a[k]) * i / n)) for k in range(3)]
            if last:
                q = list(last)
                for k in (1, 0, 2):
                    if q[k] != p[k]: q[k] = p[k]; s.set(*q, st, keep)
            s.set(*p, st, keep); last = p

    def r(s, a=0., b=1.): return a + (b - a) * s.rng.random()

    def height(s, x, z):
        """Highest full block; -1 is the bare ground."""
        for y in range(s.h - G - 2, -G - 1, -1):
            if s.solid(x, y, z): return y
        return -G

    def cells(s): return [(int(a) - s.cx, int(b) - G - 1, int(c) - s.cz) for a, b, c in zip(*np.nonzero(s.mark))]

    # ---------- decay ----------
    def erode(s, f):
        """Takes out every design block for which f(x, y, z) is true."""
        for x, y, z in s.cells():
            if f(x, y, z): s.set(x, y, z, 'air')

    def settle(s, rubble=None, share=.35, spread=3):
        """Drops what hangs in the air after something was taken out; part of it lands as rubble."""
        left = {c: 1 for c in s.cells()}
        q = deque(c for c in left if c[1] <= 0 or s.get(c[0], c[1] - 1, c[2]) in ('stone', 'dirt', 'grass_block'))
        for c in q: left.pop(c, None)
        while q:
            x, y, z = q.popleft()
            for i in (-1, 0, 1):
                for j in (-1, 0, 1):
                    for k in (-1, 0, 1):
                        if abs(i) + abs(j) + abs(k) in (1, 2) and left.pop((x + i, y + j, z + k), 0): q.append((x + i, y + j, z + k))
        for x, y, z in left: s.set(x, y, z, 'air')
        for x, y, z in left:
            if rubble and s.r() < share: s.drop(x + s.r(-spread, spread), z + s.r(-spread, spread), rubble)

    def drop(s, x, z, st, top=4):
        y = s.height(x, z) + 1
        if 0 <= y <= top and s.get(x, y, z) in ('air', 'short_grass', 'pale_moss_carpet'): s.set(x, y, z, st)

    def heap(s, x, z, r, h, st, loose=None):
        for i in range(-int(r) - 2, int(r) + 3):
            for k in range(-int(r) - 2, int(r) + 3):
                n = int((1 - math.hypot(i, k) / r - (noise(x + i, 3, z + k, 2.2, s.seed + 5) - .5) * .9) * h + .5)
                for y in range(n): s.set(x + i, y, z + k, st, True)
                if loose and n > 0 and s.r() < .5: s.set(x + i, n, z + k, loose, True)

    def swap(s, table):
        """table: {block: [(chance, other), ...]}; the state properties stay."""
        for x, y, z in s.cells():
            n, p = parse(s.get(x, y, z))
            t = s.r()
            for c, o in table.get(n, ()):
                t -= c
                if t < 0: s.set(x, y, z, o + ('[' + ','.join('%s=%s' % i for i in p.items()) + ']' if p else '')); break

    def grow(s, moss=.2, hang=.08, ice=0., web=0., inside=None):
        """Pale moss on top; hanging moss, thin ice (white glass panes) and cobwebs below."""
        for x, y, z in s.cells():
            if (inside and not inside(x, y, z)) or not s.solid(x, y, z) or 'ice' in s.get(x, y, z): continue
            if s.air(x, y + 1, z) and noise(x, y, z, 4, s.seed + 9) < moss * 1.6 and s.r() < .75: s.set(x, y + 1, z, CARPET)
            if not s.air(x, y - 1, z) or y < 3: continue
            t = s.r()
            if t < hang:
                n = 1 + int(s.r(0, 2.6))
                for i in range(1, n + 1):
                    if s.air(x, y - i, z): s.set(x, y - i, z, 'pale_hanging_moss[tip=%s]' % ('true' if i == n or not s.air(x, y - i - 1, z) else 'false'))
            elif t < hang + ice:
                for i in range(1, 2 + int(s.r(0, 3))):
                    if s.air(x, y - i, z) and y - i > 0: s.set(x, y - i, z, 'white_stained_glass_pane')
            elif t < hang + ice + web: s.set(x, y - 1, z, 'cobweb')

    # ---------- ice, trees, surroundings ----------
    def shard(s, base, tip, r, st=ICE, butt=.25):
        """A long uneven splinter from base to tip; butt = where it is thickest."""
        a, b = np.array(base, float), np.array(tip, float)
        ax = b - a; L = np.linalg.norm(ax); ax /= L
        u = np.cross(ax, (.3, .2, .9)); u /= np.linalg.norm(u); v = np.cross(ax, u)
        sides = [(math.cos(t), math.sin(t), s.r(.65, 1)) for t in (i * 2 * math.pi / 5 + s.r(-.3, .3) for i in range(5))]
        lo, hi = np.floor(np.minimum(a, b) - r - 1).astype(int), np.ceil(np.maximum(a, b) + r + 1).astype(int)
        for x in range(lo[0], hi[0] + 1):
            for y in range(lo[1], hi[1] + 1):
                for z in range(lo[2], hi[2] + 1):
                    p = np.array((x, y, z)) - a; t = p @ ax / L
                    if not 0 <= t <= 1: continue
                    w = r * (t / butt * .5 + .5 if t < butt else (1 - t) / (1 - butt))
                    i, j = p @ u, p @ v
                    if math.hypot(i, j) < .75 or all(i * c + j * n < w * k for c, n, k in sides): s.set(x, y, z, st)

    def spikes(s, x, z, n, r, h, lean=.25):
        for _ in range(n):
            t, d = s.r(0, 6.3), s.r(0, r)
            hh = h * s.r(.4, 1) * (1 - .4 * d / max(r, 1))
            i, k = x + math.cos(t) * d, z + math.sin(t) * d
            s.shard((i, -2, k), (i + math.cos(t) * hh * lean, hh, k + math.sin(t) * hh * lean), max(1, hh * .16), butt=.2)

    def tree(s, x, z, h=9):
        for y in range(h): s.set(x, y, z, 'pale_oak_log[axis=y]')
        for i in range(-4, 5):
            for j in range(-2, 3):
                for k in range(-4, 5):
                    if (i * i + k * k) / 14 + j * j / 4 + s.r(0, .35) < 1.05:
                        s.set(x + i, h + j, z + k, 'pale_oak_leaves', True)
                        if s.r() < .2:
                            for q in (1, 2): s.set(x + i, h + j - q, z + k, 'pale_hanging_moss[tip=%s]' % ('true' if q == 2 else 'false'), True)

    def scene(s, clear, eyes=(), n=22, far=85):
        """What the biome itself puts around: ground icicles, though not in front of the cameras."""
        keep = s.mark.copy()
        for _ in range(n):
            t, d = s.r(0, 6.3), s.r(clear, far)
            x, z = math.cos(t) * d, math.sin(t) * d
            if all(math.hypot(x - e[0] * k, z - e[2] * k) > 13 for e in eyes for k in (1.2, 1, .75, .5)): s.spikes(x, z, 4, 3.5, s.r(4, 9), .15)
        s.mark = keep

    # ---------- shapes that depend on neighbours ----------
    def connect(s):
        for x, y, z in s.cells():
            n = parse(s.get(x, y, z))[0]
            kind = 'fence' if n.endswith('_fence') else 'wall' if n.endswith('_wall') else 'pane' if n.endswith('_pane') or n == 'iron_bars' else None
            if not kind: continue
            link = {}
            for d in H4:
                o = s.get(x + DIRS[d][0], y, z + DIRS[d][2]); on = parse(o)[0]
                link[d] = {'fence': on.endswith('_fence'), 'wall': on.endswith('_wall') or on == 'iron_bars',
                           'pane': on.endswith('_pane') or on == 'iron_bars' or on.endswith('_wall')}[kind] or (full(o) and 'leaves' not in on)
            if kind == 'wall':
                up = not s.air(x, y + 1, z)
                a, b = link['north'] and link['south'], link['east'] and link['west']
                straight = (a and not link['east'] and not link['west']) or (b and not link['north'] and not link['south'])
                ps = {d: ('tall' if s.solid(x, y + 1, z) else 'low') if link[d] else 'none' for d in H4}
                ps['up'] = str(not straight or up).lower()
            else: ps = {d: str(link[d]).lower() for d in H4}
            s.set(x, y, z, n + '[' + ','.join('%s=%s' % i for i in sorted(ps.items())) + ']')

    def save(s, path):
        A, out = Assets(), io.BytesIO()
        Q = [[] if st == 'air' else A.quads(st) for st in s.pal]
        out.write(struct.pack('>iiii', s.w, s.h, s.d, len(A.tex)))
        for t in A.tex:
            t = t.astype(np.uint32)
            out.write(((t[..., 3] << 24) | (t[..., 0] << 16) | (t[..., 1] << 8) | t[..., 2]).astype('>u4').tobytes())
        out.write(struct.pack('>i', len(s.pal)))
        for st, q in zip(s.pal, Q):
            lit = LIGHT.get(parse(st)[0], (0, 0, 0)) if 'lit=false' not in st else (0, 0, 0)
            out.write(struct.pack('>?fffi', full(st), *lit, len(q)))
            for P, a, b, c, t, tint in q:
                out.write(struct.pack('>9f6fi3f', *P.ravel(), *a, *b, *c, t, *[i / 255 for i in tint]))
        out.write(s.g.astype('>i2').tobytes())
        with open(path, 'wb') as f: f.write(out.getvalue())

    def used(s):
        """Blocks the builder needs, most first."""
        return Counter(parse(s.get(*c))[0] for c in s.cells()).most_common()

    def cam(s, pos, look): return [pos[0] + s.cx, pos[1] + G + 1, pos[2] + s.cz, look[0] + s.cx, look[1] + G + 1, look[2] + s.cz]
