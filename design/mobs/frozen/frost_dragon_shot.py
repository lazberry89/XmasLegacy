"""Pictures of the dragon as a player in the End sees it: in perspective, in its real size, with people next to it.
Usage: python frost_dragon_shot.py [scene ... | stills]   (writes frost_dragon_preview.png and dragon_<scene>.gif)"""
import io, json, sys, zipfile
from concurrent.futures import ProcessPoolExecutor
from functools import lru_cache
from pathlib import Path

import numpy as np
from PIL import Image, ImageFilter

import motion as M
import shot

HERE, NAME, SHOWN = Path(__file__).parent, "frost_dragon", 3.5
JAR = Path.home() / "AppData/Roaming/.minecraft/versions/1.21.11/1.21.11.jar"
SUN = np.array([-0.45, 0.8, -0.4]) / np.linalg.norm([-0.45, 0.8, -0.4])
NIGHT = np.array([26, 20, 36], float)


@lru_cache(None)
def block(name): return np.array(Image.open(io.BytesIO(zipfile.ZipFile(JAR).read(f"assets/minecraft/textures/block/{name}.png"))).convert("RGBA"), float)
@lru_cache(None)
def dragon(): return json.loads((HERE / f"{NAME}.bbmodel").read_text(encoding="utf-8"))


def box(at, a, b, col):
    pic = np.array([[[*col, 255.0]]]) if len(col) == 3 else col
    for cs in shot.CORNERS.values(): yield [np.where(np.array(c) == 1, b, a) + np.array(at, float) for c in cs], pic, 0, "box"


def person(x, z, shirt):
    at = (x, 0, z)
    for a, b, col in (((-.25, 0, -.13), (.25, .72, .13), (58, 62, 120)), ((-.26, .72, -.14), (.26, 1.42, .14), shirt), ((-.48, .74, -.12), (-.26, 1.4, .12), (196, 150, 120)), ((.26, .74, -.12), (.48, 1.4, .12), (196, 150, 120)), ((-.24, 1.42, -.24), (.24, 1.9, .24), (196, 150, 120)), ((-.26, 1.7, -.26), (.26, 1.93, .26), (70, 45, 30))): yield from box(at, np.array(a), np.array(b), col)


def scene(name, t, high):
    out = [([p * SHOWN / 16 + [0, high, 0] for p in pts], pic, l, n) for pts, pic, l, n in shot.faces(dragon(), M.read(dragon(), name, t))]
    return out + [*person(-8.5, -9, (60, 150, 160)), *person(-10.2, -7.6, (165, 70, 60)), *person(7.5, -12, (90, 150, 80))]


def view(job):
    name, t, eye, at, fov, high, speed, (W, H) = job
    eye, at = np.array(eye, float), np.array(at, float)
    f = (at - eye) / np.linalg.norm(at - eye)
    r = np.cross(f, [0, 1, 0]) / np.linalg.norm(np.cross(f, [0, 1, 0]))
    cam, k = np.array([r, np.cross(r, f), f]), np.tan(np.radians(fov / 2))
    X, Y = np.meshgrid((np.arange(W) + .5 - W / 2) / (H / 2) * k, -(np.arange(H) + .5 - H / 2) / (H / 2) * k)
    D = np.stack([X, Y, np.ones_like(X)], -1)
    ray, far = D @ cam, np.linalg.norm(D, axis=-1)
    stars = np.random.default_rng(3).random((H, W))
    rgb = NIGHT + (np.clip(ray[..., 1] / far, 0, 1)[..., None]) * [-10, -9, -8] + ((stars > 0.9985) * 90)[..., None]
    depth, glow = np.full((H, W), 1e9), np.zeros((H, W, 3))

    def misted(c, z): return c + (NIGHT + 8 - c) * np.clip((z - 18) / 95, 0, 0.8)[..., None]
    with np.errstate(all="ignore"): d = -eye[1] / ray[..., 1]
    g = (ray[..., 1] < 0) & (d * far < 160)
    px, pz = np.where(g, eye[0] + ray[..., 0] * d, 0), np.where(g, eye[2] + ray[..., 2] * d - speed * t, 0)
    stone = block("end_stone")
    c, mean = stone[(np.floor(pz * 16) % 16).astype(int), (np.floor(px * 16) % 16).astype(int)][..., :3], stone[..., :3].mean((0, 1))
    soft = np.clip(d / 30, 0, 1)[..., None]
    shadow = np.clip(1.15 - np.hypot(px / 9, (pz + speed * t) / 11), 0, 0.75)[..., None] * (0.75 if high < 3 else 0.4)
    rgb = np.where(g[..., None], misted((c * (1 - soft) + mean * soft) * 0.62 * (1 - shadow), np.where(g, d * far, 0)), rgb)
    depth = np.where(g, d, depth)
    items = []
    for pts, pic, l, n in scene(name, t, high):
        q = [cam @ (p - eye) for p in pts]
        U, V = q[1] - q[0], q[2] - q[0]
        N = np.cross(V, U)
        if not np.linalg.norm(N) or N @ q[0] >= 0: continue
        sun = max(0, (N / np.linalg.norm(N)) @ cam @ SUN)
        items.append(((q[1] + q[2])[2] / 2, q[0], U, V, pic, l, 1 if l else 0.5 + 0.62 * sun))
    items.sort(key=lambda i: -i[0])
    for solid in (True, False):
        for _, o, U, V, pic, l, light in items:
            cn = np.array([o, o + U, o + V, o + U + V])
            if (cn[:, 2] <= .05).any(): continue
            q = cn[:, :2] / cn[:, 2:] / k
            x0, x1 = np.clip([(q[:, 0].min() * H + W) / 2 - 1, (q[:, 0].max() * H + W) / 2 + 2], 0, W).astype(int)
            y0, y1 = np.clip([(H - q[:, 1].max() * H) / 2 - 1, (H - q[:, 1].min() * H) / 2 + 2], 0, H).astype(int)
            if x1 <= x0 or y1 <= y0: continue
            part, N = D[y0:y1, x0:x1], np.cross(U, V)
            with np.errstate(all="ignore"): z = (o @ N) / (part @ N)
            z = np.where(np.isfinite(z), z, -1)
            p = part * z[..., None] - o
            uu, vv, uv = U @ U, V @ V, U @ V
            pu, pv, dt = p @ U, p @ V, uu * vv - uv * uv
            if dt < 1e-12: continue
            a, b = (pu * vv - pv * uv) / dt, (pv * uu - pu * uv) / dt
            ok = (z > .05) & (a >= 0) & (a < 1) & (b >= 0) & (b < 1) & (z < depth[y0:y1, x0:x1])
            if not ok.any(): continue
            s = pic[(np.clip(b, 0, .9999) * pic.shape[0]).astype(int), (np.clip(a, 0, .9999) * pic.shape[1]).astype(int)]
            al = s[..., 3] / 255
            ok &= (al > .02) & ((al >= .99) == solid)
            al = np.where(ok, al, 0)[..., None]
            rgb[y0:y1, x0:x1] = rgb[y0:y1, x0:x1] * (1 - al) + misted(np.minimum(s[..., :3] * light, 255), z * far[y0:y1, x0:x1]) * al
            glow[y0:y1, x0:x1] = glow[y0:y1, x0:x1] * (1 - al) + s[..., :3] * al * l / 15
            if solid: depth[y0:y1, x0:x1] = np.where(ok, z, depth[y0:y1, x0:x1])
    halo = np.asarray(Image.fromarray(glow.clip(0, 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(H / 45)), float)
    return Image.fromarray((255 - (255 - rgb.clip(0, 255)) * (1 - halo * 0.4 / 255)).clip(0, 255).astype(np.uint8))


# where the player stands and looks, how wide, how high the dragon flies and how fast the ground passes (blocks a second)
FRONT = ((-17, 1.7, -23), (2, 9, -1), 68, 0, 0)
CAMS = {"fly": ((-23, 5, -23), (2, 14, 0), 76, 10, 10), "glide": ((-23, 4, -23), (2, 13.5, 0), 78, 9, 12), "dive": ((-18, 3, -18), (0, 8, 0), 64, 3, 20), "land": ((-25, 2, -27), (2, 11, 0), 74, 0, 0), "takeoff": ((-25, 2, -27), (2, 13, 0), 76, 0, 0),
        "breath": ((-20, 6.5, -20), (0, 5.5, -8), 68, 0, 0), "gust": ((-8, 1.7, -33), (0, 11, 0), 76, 0, 0), "roar": ((-11, 1.7, -27), (1, 11, 0), 76, 0, 0), "zero": ((-9, 1.7, -33), (0, 9.5, 0), 72, 0, 0), "death": ((-20, 4.5, -23), (1, 6, -2), 70, 0, 0)}
SIZE = (720, 480)


def job(name, t, size=SIZE, cam=None): return name, t, *(cam or CAMS.get(name, FRONT)), size
def length(name): return next(a["length"] for a in dragon()["animations"] if a["name"] == name)


def gif(pool, name):
    n = round(length(name) * 20)
    f = [x.quantize(160, dither=Image.Dither.NONE) for x in pool.map(view, [job(name, i / 20) for i in range(n)])]
    f[0].save(HERE / f"dragon_{name}.gif", save_all=True, append_images=f[1:], duration=50, loop=0)
    print(name, n, "frames")


def sheet(pool, jobs, across, out):
    shots = list(pool.map(view, jobs))
    w, h = shots[0].size
    im = Image.new("RGB", (w * across, h * -(-len(shots) // across)))
    for i, s in enumerate(shots): im.paste(s, (i % across * w, i // across * h))
    im.save(out)


def stills(pool):
    big = (960, 640)
    sheet(pool, [job("idle", 0, big), job("fly", 0.15, big), job("roar", 1.9, big), job("idle", 0, big, ((-30, 6, 2), (0, 8.4, 2), 60, 0, 0)), job("glide", 1, big, ((9, 36, 25), (0, 9, 0), 76, 9, 0)), job("idle", 0, big, ((-8, 8.5, -19), (-0.5, 9.8, -9.5), 40, 0, 0))], 3, HERE / f"{NAME}_preview.png")


if __name__ == "__main__":
    with ProcessPoolExecutor(7) as pool:
        for s in sys.argv[1:] or ("stills", *(a["name"] for a in dragon()["animations"])): stills(pool) if s == "stills" else gif(pool, s)
