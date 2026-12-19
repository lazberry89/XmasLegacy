"""Still pictures of a .bbmodel with see-through faces, which bbcli's renderer does not blend."""
import base64, io, json

import numpy as np
from PIL import Image, ImageFilter

CORNERS = {  # top left, top right, bottom left of the picture on each face, as 0/1 of from/to
    "north": ((1, 1, 0), (0, 1, 0), (1, 0, 0)), "south": ((0, 1, 1), (1, 1, 1), (0, 0, 1)), "east": ((1, 1, 1), (1, 1, 0), (1, 0, 1)),
    "west": ((0, 1, 0), (0, 1, 1), (0, 0, 0)), "up": ((0, 1, 0), (1, 1, 0), (0, 1, 1)), "down": ((0, 0, 1), (1, 0, 1), (0, 0, 0))}


def turn(rot, o):
    x, y, z = np.radians(rot)
    rx = np.array([[1, 0, 0], [0, np.cos(x), -np.sin(x)], [0, np.sin(x), np.cos(x)]])
    ry = np.array([[np.cos(y), 0, np.sin(y)], [0, 1, 0], [-np.sin(y), 0, np.cos(y)]])
    rz = np.array([[np.cos(z), -np.sin(z), 0], [np.sin(z), np.cos(z), 0], [0, 0, 1]])
    m = np.eye(4)
    m[:3, :3] = rz @ ry @ rx
    m[:3, 3] = np.array(o) - m[:3, :3] @ np.array(o)
    return m


def local(g, pose):
    """The matrix of one bone, with pose = (position, rotation, scale) of an animation on top of its rest."""
    pos, rot, scale = pose or ((0, 0, 0), (0, 0, 0), (1, 1, 1))
    o = np.array(g["origin"], float)
    m = turn(np.add(g.get("rotation") or (0, 0, 0), rot), o)
    m[:3, :3] = m[:3, :3] * scale
    m[:3, 3] = o + pos - m[:3, :3] @ o
    return m


def faces(d, poses={}):
    els = {e["uuid"]: e for e in d["elements"]}
    groups = {g["uuid"]: g for g in d.get("groups", [])}
    tex = d["textures"][0]
    img = np.asarray(Image.open(io.BytesIO(base64.b64decode(tex["source"].split(",")[1]))).convert("RGBA"), float)
    s = img.shape[1] / (tex.get("uv_width") or d["resolution"]["width"])

    def walk(node, m):
        if isinstance(node, str):
            e = els[node]
            m = m @ turn(e.get("rotation") or (0, 0, 0), e["origin"])
            a, b = np.array(e["from"], float), np.array(e["to"], float)
            for side, f in e["faces"].items():
                u1, v1, u2, v2 = (int(round(k * s)) for k in f["uv"])
                pic = img[min(v1, v2):max(v1, v2), min(u1, u2):max(u1, u2)]
                if not pic.size: continue
                pts = [(m @ np.append(np.where(np.array(c) == 1, b, a), 1))[:3] for c in CORNERS[side]]
                yield pts, pic, e.get("light_emission", 0), e["name"]
            return
        g = groups.get(node["uuid"], node)
        m = m @ local(g, poses.get(g["name"]))
        if abs(np.linalg.det(m[:3, :3])) < 1e-6: return
        for c in node["children"]: yield from walk(c, m)

    for n in d["outliner"]: yield from walk(n, np.eye(4))


def shoot(scene, yaw, pitch=10, size=(620, 820), zoom=12.5, look=(0, 29, -3), ss=2):
    w, h = size[0] * ss, size[1] * ss
    cam = turn((pitch, 0, 0), (0, 0, 0))[:3, :3] @ turn((0, yaw + 180, 0), (0, 0, 0))[:3, :3]  # front (-Z) faces the viewer (+Z)
    sun = np.array([-0.35, 0.75, 0.55]) / np.linalg.norm([-0.35, 0.75, 0.55])
    top = np.linspace(0, 1, h)[:, None, None]
    rgb = (np.array([45, 52, 70]) * (1 - top) + np.array([20, 23, 33]) * top) * np.ones((h, w, 1))
    depth, glow = np.full((h, w), -1e9), np.zeros((h, w, 3))
    items = []
    if not isinstance(scene, list): scene = list(faces(json.loads(scene.read_text(encoding="utf-8"))))
    for pts, pic, light, name in scene:
        p = [cam @ (q - np.array(look)) for q in pts]
        n = np.cross(p[2] - p[0], p[1] - p[0])
        if not np.linalg.norm(n): continue
        n /= np.linalg.norm(n)
        if n[2] < 1e-3 and not name.startswith(("mist",)): continue
        shade = 1 if light or "mist" in name else (0.82 + 0.22 * max(0, n @ sun)) if (pic[..., 3] < 250).mean() > 0.5 else 0.62 + 0.42 * max(0, n @ sun)
        items.append((sum(p[1:])[2] / 2, p, pic, light, shade))
    items.sort(key=lambda i: i[0])
    for solid in (True, False):
        for _, p, pic, light, shade in items:
            q = [np.array([w / 2 + k[0] * zoom * ss, h / 2 - k[1] * zoom * ss]) for k in p]
            U, V = q[1] - q[0], q[2] - q[0]
            det = U[0] * V[1] - U[1] * V[0]
            if abs(det) < 1e-6: continue
            quad = np.array([q[0], q[1], q[2], q[1] + V])
            x0, y0 = np.maximum(np.floor(quad.min(0)), 0).astype(int)
            x1, y1 = np.minimum(np.ceil(quad.max(0)), (w, h)).astype(int)
            if x1 <= x0 or y1 <= y0: continue
            X, Y = np.meshgrid(np.arange(x0, x1) + .5 - q[0][0], np.arange(y0, y1) + .5 - q[0][1])
            u, v = (X * V[1] - Y * V[0]) / det, (U[0] * Y - U[1] * X) / det
            inside = (u >= 0) & (u < 1) & (v >= 0) & (v < 1)
            z = p[0][2] + u * (p[1][2] - p[0][2]) + v * (p[2][2] - p[0][2])
            t = pic[np.clip((v * pic.shape[0]).astype(int), 0, pic.shape[0] - 1), np.clip((u * pic.shape[1]).astype(int), 0, pic.shape[1] - 1)]
            a = t[..., 3] / 255
            see = inside & (a > 0.02) & ((a >= 0.99) == solid) & (z > depth[y0:y1, x0:x1])
            a = np.where(see, a, 0)[..., None]
            rgb[y0:y1, x0:x1] = rgb[y0:y1, x0:x1] * (1 - a) + np.minimum(t[..., :3] * shade, 255) * a
            glow[y0:y1, x0:x1] = glow[y0:y1, x0:x1] * (1 - a) + t[..., :3] * a * light / 15
            if solid: depth[y0:y1, x0:x1] = np.where(see, z, depth[y0:y1, x0:x1])
    halo = np.asarray(Image.fromarray(glow.clip(0, 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(9 * ss)), float)
    return Image.fromarray((255 - (255 - rgb) * (1 - halo * 0.42 / 255)).clip(0, 255).astype(np.uint8)).resize(size, Image.LANCZOS)


def sheet(path, out, zoom):
    """Front, side, back and the face."""
    head = np.mean([q for pts, _, _, n in faces(json.loads(path.read_text(encoding="utf-8"))) if n.startswith("head") for q in pts], axis=0)
    shots = [shoot(path, y, zoom=zoom, look=(0, 14 + 190 / zoom, -3)) for y in (-28, 35, 205)] + [shoot(path, -12, 2, zoom=38, look=head)]
    im = Image.new("RGB", (sum(s.width for s in shots), shots[0].height))
    for i, s in enumerate(shots): im.paste(s, (i * s.width, 0))
    im.save(out)
