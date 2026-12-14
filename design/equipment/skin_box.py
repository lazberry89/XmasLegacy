"""The equipment skin gacha box in 3D, after tool_skin_box.png. Draws one texture sheet, maps every cube to it by its place
on the box (so raised parts continue the picture behind them) and writes the model to XmasResourcePack/oraxen.
Front = +z. Usage: python skin_box.py"""
import json
from pathlib import Path

import numpy as np
from PIL import Image, ImageColor, ImageDraw

HERE = Path(__file__).parent
PACK = HERE / "../../XmasResourcePack/oraxen/pack"
KEY = "gacha/gacha_equipment"
# silver light to dark, panel light to dark, outline, red light to dark, sparkle
C = {"W": "#fbf8ff", "L": "#ddd4ee", "M": "#b9add2", "D": "#85799f", "k": "#40384f", "K": "#2b2538", "O": "#17121f",
     "P": "#f8566a", "R": "#dc1c34", "r": "#b10f24", "s": "#7a0815", "G": "#f3dccb"}
HANGER = """......#####......
.....##...##.....
.....##...##.....
.........##......
........##.......
........##.......
.......####......
.....###..###....
...###......###..
.###..........###
##.............##
#################
#################""".split("\n")


class Face:
    def __init__(self, w, h, fill):
        self.im = Image.new("RGBA", (w, h), C[fill])
        self.px = ImageDraw.Draw(self.im)

    def box(self, c, x0, y0, x1, y1): self.px.rectangle((x0, y0, x1, y1), C[c]); return self
    def both(self, c, x0, y0, x1, y1): return self.box(c, x0, y0, x1, y1).box(c, 35 - x1, y0, 35 - x0, y1)  # mirrored left and right
    def dots(self, c, *points):
        for p in points: self.px.point(p, C[c])
        return self

    def plus(self, c, x, y, r=1): return self.box(c, x - r, y, x + r, y).box(c, x, y - r, x, y + r)

    def hanger(self, x, y):
        for j, row in enumerate(HANGER):
            for i, c in enumerate(row):
                if c == "#": self.dots("O", (x + i, y + j + 1))
        for j, row in enumerate(HANGER):
            for i, c in enumerate(row):
                if c == "#": self.dots("M" if j == 12 else "L" if j > 8 or (i + j) % 5 == 0 else "W", (x + i, y + j))
        return self


def lid_top():
    f = Face(36, 36, "W")
    for y in (0, 35): f.box("L", 0, y, 35, y)
    f.both("L", 4, 4, 10, 10).both("L", 4, 25, 10, 31).both("M", 6, 6, 11, 11).both("M", 6, 24, 11, 29)  # corners
    f.both("K", 10, 0, 12, 35).box("K", 0, 10, 35, 12).box("K", 0, 23, 35, 25)
    f.box("R", 13, 0, 22, 35).box("P", 13, 0, 15, 35).box("r", 21, 0, 22, 35)  # ribbons
    f.box("R", 0, 13, 35, 22).box("P", 0, 13, 35, 14).box("r", 0, 21, 35, 22).box("P", 1, 16, 3, 18).box("P", 31, 16, 33, 18)
    f.both("s", 5, 5, 6, 30).box("s", 5, 5, 30, 6).box("s", 5, 29, 30, 30)  # red under the plate
    f.box("O", 7, 7, 28, 28).box("K", 8, 8, 27, 27).box("k", 8, 8, 12, 14).box("k", 21, 9, 27, 12).box("k", 24, 14, 27, 18)  # plate
    return f.hanger(9, 12)


def lid_side():
    f = Face(36, 8, "M").box("W", 0, 0, 35, 0).both("L", 1, 1, 3, 6).both("L", 10, 1, 11, 6).both("D", 7, 3, 9, 6).both("O", 12, 0, 12, 7)
    f.plus("W", 4, 3, 2).plus("W", 31, 3, 2)
    return f.box("D", 0, 7, 35, 7).box("R", 13, 0, 22, 3).box("r", 13, 4, 22, 7).box("P", 14, 0, 18, 0).box("s", 13, 0, 13, 7).box("s", 22, 0, 22, 7).box("r", 18, 1, 19, 3)


def body_front():
    f = Face(36, 24, "K").box("s", 0, 0, 35, 0).box("k", 13, 2, 18, 6).box("k", 21, 4, 24, 9)
    f.both("R", 0, 0, 7, 9).both("P", 0, 0, 7, 0).both("r", 2, 1, 2, 8).both("r", 5, 1, 6, 7).both("O", 8, 0, 8, 7)  # cloth over the corners
    for i, (x, y) in enumerate(((0, 10), (2, 9), (4, 8), (6, 7))):
        f.both("R", x, 5, x + 1, y + 1).both("W", x, y + 1, x + 1, y + 2).both("M", x, y + 3, x + 1, y + 4)
    f.both("W", 2, 6, 2, 6).both("W", 3, 5, 3, 5).both("W", 4, 4, 4, 4).both("W", 5, 3, 5, 3)
    f.both("W", 9, 1, 10, 2).both("M", 9, 3, 10, 3)
    for x, y in ((0, 15), (2, 14), (4, 13)): f.both("D", x, y, x + 1, 17)
    f.both("O", 6, 12, 7, 16).both("W", 0, 17, 7, 18).both("W", 3, 15, 5, 16).both("L", 0, 19, 8, 22).both("M", 5, 19, 6, 20).both("M", 8, 17, 10, 22).both("O", 9, 15, 10, 16)  # silver feet
    f.box("R", 11, 19, 24, 22).box("r", 11, 21, 24, 22).box("P", 13, 19, 16, 19).box("r", 18, 19, 19, 22).box("s", 11, 19, 11, 22).box("s", 24, 19, 24, 22).box("O", 9, 18, 26, 18)
    f.box("O", 0, 23, 35, 23).plus("G", 11, 7).plus("G", 25, 8)
    return f.hanger(9, 3)


def body_side():
    f = Face(36, 24, "K").both("M", 0, 0, 9, 2).both("D", 0, 2, 9, 2).both("M", 1, 4, 6, 17).both("D", 1, 4, 1, 17).both("L", 4, 5, 5, 9).both("O", 7, 3, 7, 17).both("K", 5, 13, 6, 17)
    f.both("k", 8, 5, 9, 12).box("D", 8, 20, 27, 21).box("M", 12, 20, 22, 20)
    f.both("W", 0, 17, 7, 17).both("L", 0, 18, 7, 21).both("M", 0, 20, 7, 22).both("O", 8, 17, 8, 22).box("O", 0, 23, 35, 23)
    f.box("s", 10, 0, 25, 11).box("R", 11, 0, 24, 11).box("r", 14, 0, 16, 11).box("r", 20, 0, 21, 11).box("P", 12, 2, 12, 8).box("P", 22, 4, 23, 6)  # hanging cloth
    f.box("R", 15, 11, 20, 14).box("r", 17, 11, 18, 14).box("W", 11, 11, 14, 12).box("W", 21, 11, 24, 12).box("W", 14, 13, 21, 14).box("L", 15, 15, 20, 15).box("R", 15, 11, 20, 12)
    return f.plus("M", 9, 15).plus("M", 28, 14)


def plain(c): return Face(4, 4, c)


# sheet position of each picture, and the part of the box it covers: x or z range, then y range (z range for the top)
L0, L1, B0, B1 = 1, 15, 1.6, 14.4  # lid and body, from and to
MID, TOP = 9.6, 13.2
FACES = {"top": (lid_top, (0, 0), (L0, L1), (L0, L1)), "lid": (lid_side, (0, 36), (L0, L1), (MID, TOP)), "front": (body_front, (0, 44), (B0, B1), (0, MID)),
         "side": (body_side, (36, 0), (B0, B1), (0, MID)), "dark": (lambda: plain("O"), (36, 24), None, None), "red": (lambda: plain("r"), (40, 24), None, None), "silver": (lambda: plain("L"), (44, 24), None, None)}
SHEET = 80


def uv(pic, face, a, b):
    draw, (px, py), hr, vr = FACES[pic]
    w, h = draw().im.size
    if hr is None: return [round(v * 16 / SHEET, 4) for v in (px + 1, py + 1, px + 3, py + 3)]

    def place(v, r, n): return min(max((v - r[0]) / (r[1] - r[0]), 0), 1) * n
    if face == "up": u0, u1, v0, v1 = place(a[0], hr, w), place(b[0], hr, w), place(a[2], vr, h), place(b[2], vr, h)
    else:
        u0, u1 = {"south": (a[0], b[0]), "north": (16 - b[0], 16 - a[0]), "east": (16 - b[2], 16 - a[2]), "west": (a[2], b[2])}[face]
        u0, u1, v0, v1 = place(u0, hr, w), place(u1, hr, w), h - place(b[1], vr, h), h - place(a[1], vr, h)
    return [round(v * 16 / SHEET, 4) for v in (px + u0, py + v0, px + u1, py + v1)]


def box(a, b, up, ns, ew, down="dark"):
    pics = {"up": up, "down": down, "north": ns, "south": ns, "east": ew, "west": ew}
    return {"from": a, "to": b, "faces": {f: {"uv": uv(p, f, a, b), "texture": "#0"} for f, p in pics.items()}}


def model():
    def at(px, r=(L0, L1)): return round(r[0] + px * (r[1] - r[0]) / 36, 3)
    def hang(x0, x1, y):  # a strip of the cloth, on both sides at once
        return box([B0 - 0.35, y, at(x0, (B0, B1))], [B1 + 0.35, MID, at(x1, (B0, B1))], "red", "red", "side")
    els = [
        box([B0, 0, B0], [B1, MID, B1], "dark", "front", "side"), box([L0, MID, L0], [L1, TOP, L1], "top", "lid", "lid"),
        box([at(13), MID - 0.15, L0 - 0.3], [at(23), TOP + 0.25, L1 + 0.3], "top", "lid", "red", "red"), box([L0 - 0.3, MID - 0.1, at(13)], [L1 + 0.3, TOP + 0.2, at(23)], "top", "red", "lid", "red"),  # ribbons
        box([at(7), TOP - 0.1, at(7)], [at(29), TOP + 0.4, at(29)], "top", "dark", "dark"),
        box([B0 - 0.2, MID - 0.6, B0 - 0.2], [B1 + 0.2, MID, B1 + 0.2], "dark", "red", "red", "red"),
        hang(10, 15, 9.6 * 11 / 24), hang(21, 26, 9.6 * 11 / 24 + 0.01), hang(15, 21, 9.6 * 8 / 24),
    ]
    lo, hi = B0 - 0.4, B1 + 0.4
    foot = at(8, (B0, B1)) - B0 + 0.4
    for x in (lo, hi - foot):
        for z in (lo, hi - foot): els.append(box([round(x, 3), -0.1, round(z, 3)], [round(x + foot, 3), 2.8, round(z + foot, 3)], "silver", "front", "side"))
    hand = {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.42] * 3}
    first = {"rotation": [0, 35, 0], "translation": [0, 1, 0], "scale": [0.45] * 3}
    return {"gui_light": "front", "textures": {"0": KEY, "particle": KEY}, "elements": els, "display": {
        "gui": {"rotation": [30, -28, 0], "translation": [0, 0.9, 0], "scale": [0.68] * 3}, "fixed": {"rotation": [0, 0, 0], "translation": [0, 1, 0], "scale": [0.8] * 3},
        "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.4] * 3}, "head": {"rotation": [0, 180, 0], "translation": [0, 13, 0], "scale": [1, 1, 1]},
        "thirdperson_righthand": hand, "thirdperson_lefthand": hand, "firstperson_righthand": first, "firstperson_lefthand": first}}


def render(m, sheet, rotation, size=512, unit=21):
    """The model as the inventory shows it (orthographic), to compare with the picture."""
    rx, ry = np.radians(rotation[0]), np.radians(rotation[1])
    rot = np.array([[1, 0, 0], [0, np.cos(rx), -np.sin(rx)], [0, np.sin(rx), np.cos(rx)]]) @ np.array([[np.cos(ry), 0, np.sin(ry)], [0, 1, 0], [-np.sin(ry), 0, np.cos(ry)]])
    tex = np.array(sheet)
    ys, xs = np.mgrid[0:size, 0:size]
    start = np.stack([(xs - size / 2) / unit, (size / 2 - ys) / unit, np.full(xs.shape, 60.)], -1) @ rot + [8, 6.6, 8]
    ray = np.array([0, 0, -1.]) @ rot
    best, out = np.full(xs.shape, np.inf), np.zeros((size, size, 4), np.uint8)
    for e in m["elements"]:
        for f, d in e["faces"].items():
            ax, side = {"east": (0, "to"), "west": (0, "from"), "up": (1, "to"), "down": (1, "from"), "south": (2, "to"), "north": (2, "from")}[f]
            if ray[ax] * (1 if side == "to" else -1) >= 0: continue
            t = (e[side][ax] - start[..., ax]) / ray[ax]
            p = start + t[..., None] * ray
            s = [(p[..., k] - e["from"][k]) / (e["to"][k] - e["from"][k]) for k in range(3)]
            u, v = {"south": (s[0], 1 - s[1]), "north": (1 - s[0], 1 - s[1]), "east": (1 - s[2], 1 - s[1]), "west": (s[2], 1 - s[1]), "up": (s[0], s[2]), "down": (s[0], 1 - s[2])}[f]
            hit = (u >= 0) & (u < 1) & (v >= 0) & (v < 1) & (t < best)
            a = np.array(d["uv"]) * SHEET / 16
            col = tex[np.clip((a[1] + v * (a[3] - a[1])).astype(int), 0, SHEET - 1), np.clip((a[0] + u * (a[2] - a[0])).astype(int), 0, SHEET - 1)].copy()
            col[..., :3] = col[..., :3] * {1: 1.0, 2: 0.9, 0: 0.72}[ax]
            out[hit], best[hit] = col[hit], t[hit]
    return Image.fromarray(out)


if __name__ == "__main__":
    sheet = Image.new("RGBA", (SHEET, SHEET))
    for draw, at, *_ in FACES.values(): sheet.paste(draw().im, at)
    m = model()
    assert all(-16 <= v <= 32 for e in m["elements"] for v in e["from"] + e["to"])
    for path, save in ((PACK / f"textures/{KEY}.png", sheet.save), (PACK / f"models/{KEY}.json", lambda p: p.write_text(json.dumps(m), encoding="utf-8"))):
        path.parent.mkdir(parents=True, exist_ok=True)
        save(path)
    shots = [render(m, sheet, r) for r in ((30, -28), (12, 35), (20, 152))]
    view = Image.new("RGB", (512 * 4, 512), "#3c4049")
    art = Image.open(HERE / "tool_skin_box.png").convert("RGBA").resize((600, 600)).crop((44, 44, 556, 556))
    for i, shot in enumerate([art, *shots]): view.paste(shot, (i * 512, 0), shot)
    view.save(HERE / "skin_box_preview.png")
