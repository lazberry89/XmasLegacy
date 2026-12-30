"""Transcendence window art, laid out like the enchanting table: gear and stone slots under a crystal in its shrine, three bars to choose from.
transcend_window: the still window, 176x84 (the top of a 3-row chest and the strip above the player's inventory, last column empty). Everything in it is unlit.
transcend_crystal: the crystal alone, 16 frames for an Oraxen animated glyph, drawn over the shrine.
Items light the window up, each covering the unlit art of its slot (nothing may lie in the 2px between two slots):
  transcend_name_<option>_<cell>  what a bar offers, two letters per cell; bar i = slots 9i+4 to 9i+6. Also the NOTES, in the middle bar
  transcend_grade_<grade>_<cell>  one to three gems; slots 9i+7, 9i+8
  transcend_beam_<bar>            the light from the shrine to a bar, and its gleam over that bar; slot 9i+2, but drawn 128 wide (oversized_in_gui)
  transcend_ring_<0..10>          finished steps around the crystal, clockwise from the top; slot 0, but drawn 32x32 over the whole shrine (oversized_in_gui)
Usage: python build.py  -> everything under XmasResourcePack/oraxen, plus the previews here. Needs the 1.21.11 client (letters, preview)."""
import io
import json
import sys
import zipfile
from pathlib import Path

import numpy as np
from PIL import Image

HERE = Path(__file__).parent
sys.path.append(str(HERE / "../items"))
from transcendence_stone import stone

PACK = HERE / "../../XmasResourcePack/oraxen"
TEX = PACK / "pack/textures/xmaslegacy"
DEFINITIONS = PACK / "pack/assets/xmaslegacy/items"  # Oraxen can't write oversized_in_gui itself
MINECRAFT = Path.home() / "AppData/Roaming/.minecraft"
VANILLA = MINECRAFT / "versions/1.21.11/1.21.11.jar"
W, H, N = 176, 84, 16
CX, CY, CW, CH = 8, 18, 35, 34  # where the crystal picture lies in the window; its last column is empty
GEAR, STONE = 18, 19
PANEL, SLOT, DARK, LIGHT = 198, 139, 55, 255  # the greys of the vanilla windows
PURPLE, BLUE = np.array((200, 34, 255), float), np.array((0, 122, 225), float)
# TranscendOption, without spaces: two letters fit in a cell
NAMES = {"damage": "공격력", "mob_damage": "몬스터피해", "attack_speed": "공격속도", "health": "최대체력", "reduction": "피해감소",
         "move_speed": "이동속도", "mining_speed": "채굴속도", "durability": "내구소모감소", "experience": "채굴경험치"}
# what the middle bar says when there is nothing to choose
NOTES = {"need_gear": "장비필요", "need_stone": "초월석필요", "complete": "완전초월"}
GRADES = {"common": ((120, 206, 255), 1), "advanced": ((226, 112, 255), 2), "rare": ((255, 200, 64), 3)}
STONE_ART = stone()


def shape(text):
    return np.array([[c == "#" for c in row] for row in text.split()])


RUNES = [shape(s) for s in (
    "#..# #.#. ##.. #... #...", ".##. #..# ..#. .... ..#.", "#.#. #.#. ###. ..#. ..#.", "###. ..#. .##. #... ####", ".#.. #.#. .#.. .#.. ###.",
    "#... ##.. #.#. ##.. #...", "#.## ..#. .#.. #... ##.#", ".#.. ###. .#.. #.#. #.#.", "##.. .#.. .##. ..#. ..##")]
GEM = shape("...#... ..###.. .#####. ####### .#####. ..###.. ...#...")
SWORD = shape("""................ .............##. ............###. ...........###.. ..........###... .........###.... ........###..... ..#....###......
                 ..##..###....... ...#####........ ....###......... ....####........ ...##.##........ ..##............ .##............. ................""")


def corner(slot):
    """Top left of the 16x16 item in a slot."""
    return 8 + 18 * (slot % 9), 18 + 18 * (slot // 9)


def bevel(img, x0, y0, x1, y1, fill, top, bottom):
    img[y0:y1, x0:x1] = fill
    img[y0, x0:x1 - 1] = img[y0:y1 - 1, x0] = top
    img[y1 - 1, x0 + 1:x1] = img[y0 + 1:y1, x1 - 1] = bottom


def gradient(t):
    t = np.asarray(t, float)[..., None]
    return PURPLE * (1 - t) + BLUE * t


def beam(bar):
    """The light from the shrine to one bar, 16x16: out of the shrine beside the middle bar, then up or down."""
    m = np.zeros((16, 16), bool)
    if bar == 1: m[7:9] = True
    else: m[7:9, 7:] = True
    if bar < 2: m[8:, 7:9] = True
    if bar > 0: m[:8, 7:9] = True
    return m


def segments():
    """The ring around the crystal, 32x32 from (9, 19): 0 to 9 for its ten steps, clockwise from the top, -1 elsewhere. Also how far around each pixel lies, in steps."""
    y, x = np.mgrid[0:32, 0:32] - 15.5
    turn = np.degrees(np.arctan2(x, -y)) % 360 / 36
    r = np.hypot(x, y)
    on = (r > 12.4) & (r < 15.1) & (abs(turn % 1 - 0.5) < 0.5 - 0.9 / (r * np.radians(36)))  # a pixel free on both sides
    pad = np.pad(on, 1).astype(int)
    on &= pad[:-2, 1:-1] + pad[2:, 1:-1] + pad[1:-1, :-2] + pad[1:-1, 2:] > 1  # no lone pixels sticking out
    return np.where(on, turn.astype(int), -1), turn


def gems(n):
    """The first n of three gems, right-aligned over two cells (34 wide with the gap between them)."""
    m = np.zeros((16, 34), bool)
    for i in range(3):
        if i < n: m[4:11, (9, 18, 27)[i]:(9, 18, 27)[i] + 7] = GEM
    return m


def engrave(img, x, y, mask, dark, light):
    """Cuts a shape into the art: dark inside, a light edge below it."""
    h, w = mask.shape
    below = np.zeros_like(mask)
    below[1:] = mask[:-1]
    img[y:y + h, x:x + w][below & ~mask] += light
    img[y:y + h, x:x + w][mask] *= dark


def ring(yy, xx, radius):
    """A one pixel circle around the crystal."""
    return abs(np.hypot(xx - 24.5, yy - 34.5) - radius) < 0.5


def window():
    img = np.full((H, W, 3), PANEL, float)
    for s in (GEAR, STONE):
        x, y = corner(s)
        bevel(img, x - 1, y - 1, x + 17, y + 17, SLOT, DARK, LIGHT)
    # what goes where: a faint sword, as any gear must hide it, and the stone in greys
    x, y = corner(GEAR)
    img[y:y + 16, x:x + 16][SWORD] = 126
    x, y = corner(STONE)
    covered = np.asarray(STONE_ART)[..., 3].reshape(16, 2, 16, 2).min((1, 3)) > 127  # only what the real stone hides completely
    v, u = np.mgrid[0:16, 0:16] - 7.5
    quarter = [(u < 0) & (v < 0), v < 0, u < 0]
    grey = np.where(abs(u) / 6 + abs(v) / 8 < 0.55, np.select(quarter, [128, 112, 100], 88), np.select(quarter, [158, 128, 114], 100))
    img[y:y + 16, x:x + 16][covered] = grey[covered][:, None]

    # the shrine: a dark well over four slots, brightest behind the crystal, with a magic circle on its back wall
    bevel(img, 7, 17, 43, 53, 0, DARK, LIGHT)
    yy, xx = np.mgrid[18:52, 8:42]
    glow = np.exp(-(((xx - 24.5) / 12) ** 2 + ((yy - 34.5) / 12) ** 2))
    glow = np.round(glow * 5) / 5  # steps, like shading by hand
    img[18:52, 8:42] = np.array((24, 16, 44)) + gradient((xx - 8) / 33) * 0.34 * glow[..., None]
    angle = np.degrees(np.arctan2(yy - 34.5, xx - 24.5)) % 45
    img[18:52, 8:42][ring(yy, xx, 10.4) & (angle > 9) & (angle < 36)] += 26
    # its corners, set in crystal
    for fx, fy in ((0, 0), (1, 0), (0, 1), (1, 1)):
        for i, j, v in ((0, 0, 1.25), (1, 0, 1.0), (2, 0, 0.8), (0, 1, 1.0), (0, 2, 0.8)):
            px, py = (41 - i if fx else 8 + i), (51 - j if fy else 18 + j)
            img[py, px] = (gradient(fx) * 0.55 + 50) * v
    engrave(img, 9, 19, segments()[0] >= 0, 0.5, 26)
    img[19:51, 9:41][segments()[0] >= 0] += (50, 42, 76)

    # the channels the light runs through: cut into the panel, clamped where two slots meet
    cut = np.zeros((H, W), bool)
    for bar in range(3):
        x, y = corner(9 * bar + 2)
        cut[y:y + 16, x:x + 16] = beam(bar)
    cut[34:36, 51:53] = cut[52:54, 51:53] = cut[43:45, 43] = cut[25:27, 60] = cut[43:45, 60] = cut[61:63, 60] = True
    lip = np.zeros_like(cut)
    lip[1:, 1:] = cut[:-1, :-1]
    img[lip] = 232
    img[cut] = 104
    for y0 in (33, 51):
        img[y0 - 1:y0 + 5, 49:55] = 85
        bevel(img, 50, y0, 54, y0 + 4, 158, 236, 112)

    # the bars: dark crystal, cut in facets, one block of 6x3 slots
    rows, cols = np.mgrid[0:18, 0:108]
    base = gradient(cols / 107) * 0.24 + 30
    for row in range(3):
        y0 = 17 + 18 * row
        bar = base.copy()
        slant = cols + rows * 1.1 + row * 23
        bar *= np.select([slant % 41 < 9, slant % 41 < 12, slant % 67 > 55], [1.16, 1.32, 0.86], 1.0)[..., None]
        bar[1] = base[1] * 1.45 + 18
        bar[16] = base[16] * 0.66
        bar[0], bar[17] = (base[0] * 0.35, base[17] * 0.35)
        well = bar[1:17, 1:17]
        well[:] = base[1:17, 1:17] * 0.8
        well[0], well[:, 0] = well[0] * 0.55, well[:, 0] * 0.55
        bar[1:17, 17] = base[0, 17] * 1.35 + 20
        for i in range(9):
            r = RUNES[(i * 2 + row * 4) % 9]
            bar[11:16, 19 + 6 * i:23 + 6 * i][r] = base[0, 19 + 6 * i] * 1.25 + 34
        engrave(bar, 73, 1, gems(3), 0.42, 22)
        img[y0:y0 + 18, 61:169] = bar
    img[17, 61:168] = img[17:70, 61] = DARK
    img[70, 62:169] = img[18:71, 168] = LIGHT

    forge = np.asarray(Image.open(TEX / "enchant_forge.png").convert("RGBA"))
    out = np.vstack([forge[:40], np.repeat(forge[40:41], H - 40, 0)])  # the window border
    out[4:, 4:171, :3], out[4:, 4:171, 3] = img[4:, 4:171].clip(0, 255).round(), 255
    assert not out[:, W - 1, 3].any()
    return Image.fromarray(out)


rng = np.random.default_rng(5)
# sparks drawn into the crystal: angle, distance, start frame
MOTES = [(a + rng.uniform(-0.3, 0.3), rng.uniform(10.5, 12), int(k * 5 % N)) for k, a in enumerate(np.linspace(0, 2 * np.pi, 9, endpoint=False))]


def crystal(f):
    out = np.zeros((CH, CW, 4))
    y, x = np.mgrid[0:CH, 0:CW]
    cx, cy = 16.5, 16.5 + round(1.2 * np.sin(2 * np.pi * f / N))
    pulse = 0.5 + 0.5 * np.cos(2 * np.pi * f / N)
    for a, far, start in MOTES:
        t = ((f + start) % N) / N
        turn = a + 1.5 * t  # they spiral in
        px, py = int(round(cx + np.cos(turn) * far * (1 - t))), int(round(cy + np.sin(turn) * far * 0.8 * (1 - t)))
        if 0 <= px < CW - 1 and 0 <= py < CH:
            out[py, px] = (*(gradient(px / 33) * 0.5 + 128), 90 + 165 * np.sin(np.pi * t))
    dx, dy = x - cx, y - cy
    half = 6.8 * (1 - abs(dy) / 11.5)
    body = (abs(dx) <= half) & (abs(dy) < 11)
    pad = np.pad(body, 1)
    edge = body & ~(pad[:-2, 1:-1] & pad[2:, 1:-1] & pad[1:-1, :-2] & pad[1:-1, 2:])
    # four facets, light from the upper left, each a step of one ramp from violet to blue
    facet = np.select([(dy < 0) & (dx < -half * 0.3), (dy < 0) & (dx <= half * 0.35), dy < 0, dx < -half * 0.3, dx <= half * 0.35], [0, 1, 2, 3, 4], 5)
    ramp = np.array([(196, 104, 255), (232, 200, 255), (104, 122, 255), (126, 44, 214), (112, 92, 246), (34, 74, 196)], float)
    color = ramp[facet] * (0.94 + 0.1 * pulse)
    color = np.where(edge[..., None], np.where((dy < 0)[..., None], gradient((dx + 8) / 16) * 0.45 + 96, gradient((dx + 8) / 16) * 0.5 + 10), color)
    out[body] = np.dstack([color, np.full((CH, CW), 255.0)])[body]
    glint = int((f / N) * 40) - 6  # a light runs down the crystal once per loop
    out[body & ~edge & (abs(dx + dy + 10 - glint) < 1)] = (255, 250, 255, 255)
    out[0, CW - 2] = (24, 16, 44, 1)  # the game measures a frame up to its last pixel: without this (invisible) one the frames would jump sideways
    assert not out[:, CW - 1, 3].any()
    return Image.fromarray(out.clip(0, 255).round().astype(np.uint8))


def letters():
    index = json.loads((MINECRAFT / "assets/indexes/29.json").read_text())["objects"]["minecraft/font/unifont.zip"]["hash"]
    with zipfile.ZipFile(MINECRAFT / f"assets/objects/{index[:2]}/{index}") as z:
        lines = z.read(next(n for n in z.namelist() if n.endswith(".hex"))).decode().splitlines()
    wanted = {f"{ord(c):04X}": c for c in "".join((NAMES | NOTES).values()) + "장비초월보관함"}
    return {wanted[k]: np.array([[int(v[r * 4:r * 4 + 4], 16) >> (15 - b) & 1 for b in range(16)] for r in range(16)], bool)
            for k, v in (line.split(":") for line in lines) if k in wanted}


HANGUL = letters()  # 16x16 at half size: the size the game writes them in


def lit(mask, color, scale=1):
    """A shape in light with its shadow, as a transparent item texture."""
    out = np.zeros((*mask.shape, 4))
    shadow = np.zeros_like(mask)
    shadow[scale:, scale:] = mask[:-scale, :-scale]
    out[shadow] = (14, 6, 32, 190)
    out[mask] = np.dstack([np.broadcast_to(color, (*mask.shape, 3)), np.full(mask.shape, 255.0)])[mask]
    return out


def picture(a):
    return Image.fromarray(a.clip(0, 255).round().astype(np.uint8))


def name_cell(text, cell, color):
    """Up to two letters, 9px apart so that the gap between two slots falls between letters. Twice the size of the slot, as letters are half pixels."""
    mask = np.zeros((32, 32), bool)
    for i, c in enumerate(text[2 * cell:2 * cell + 2]):
        used = np.flatnonzero(HANGUL[c].any(0))
        at = min(max(18 * i - 1, -used[0]), 31 - used[-1])
        mask[1:17, at + used[0]:at + used[-1] + 1] = HANGUL[c][:, used[0]:used[-1] + 1]
    return picture(lit(mask, color))


def twinkle(cell, frames):
    """An animated item texture: its frames below each other."""
    return Image.fromarray(np.vstack([np.asarray(picture(cell(f))) for f in range(frames)]))


def grade_cells(grade):
    color, n = np.array(GRADES[grade][0], float), GRADES[grade][1]

    def both(f):
        out = lit(gems(n), color)
        for i in range(n):
            x = (9, 18, 27)[i]
            out[4:7, x:x + 7][GEM[:3], :3] = color * 0.55 + 115  # the upper facets
            out[8:11, x:x + 7][GEM[4:], :3] = color * 0.72
            out[6, x + 2] = (255, 255, 255, 255)
            if grade == "rare" and f - i * 2 in (1, 2, 3):  # a glint walks over the three gems
                size = 2 if f - i * 2 == 2 else 1
                out[7 - size:8 + size, x + 3] = out[7, x + 3 - size:x + 4 + size] = (255, 255, 235, 255)
        return out
    frames = 16 if grade == "rare" else 1
    return [twinkle(lambda f: both(f)[:, :16], frames), twinkle(lambda f: both(f)[:, 18:], frames)]


BEAM_W, BEAM_N = 128, 48  # a power of two, or the whole item atlas loses mipmaps; one frame per game tick
BAR_X = 18  # where the inside of a bar starts in a beam picture (its slot starts at 0)


def beam_strip(bar):
    """The light runs out of the shrine, and each third pulse goes on as a gleam over the bar, waking its runes."""
    m = beam(bar)
    y, x = np.mgrid[0:16, 0:16]
    far = abs(x) + abs(y - (26, 8, -10)[bar])  # how far the light has run from the shrine
    pad = np.pad(m, 1)
    halo = (pad[:-2, 1:-1] | pad[2:, 1:-1] | pad[1:-1, :-2] | pad[1:-1, 2:]) & ~m
    runes = np.zeros((16, 106), bool)
    for i in range(9):
        runes[10:15, 18 + 6 * i:22 + 6 * i] = RUNES[(i * 2 + bar * 4) % 9]  # as window() cuts them
    by, bx = np.mgrid[0:16, 0:106]
    tint = gradient(bx / 105)
    start = (far[m].max() - 3) / 1.5  # the tick at which the pulse leaves the channel

    def frame(t):
        out = np.zeros((16, BEAM_W, 4))
        wave = np.clip(1 - abs((far - t * 1.5) % 24 - 3) / 4, 0, 1)[..., None]
        color = gradient(np.clip(far / 34, 0, 1)) * 0.8 + 36
        out[:, :16][halo] = np.dstack([gradient(np.clip(far / 34, 0, 1)), 70 + 50 * wave[..., 0]])[halo]
        out[:, :16][m] = np.dstack([color + (255 - color) * wave * 0.8, np.full((16, 16), 255.0)])[m]

        head = ((t - start) % BEAM_N) * 6 - 8
        behind = head - (bx + (by - 8) * 0.9)  # slanted as the facets are; positive where the light has been
        core, thin = abs(behind) < 3, (behind >= 8) & (behind < 10)
        alpha = np.select([core, thin, abs(behind) < 6, (behind > 0) & (behind < 26)], [175, 120, 80, 36], 0).astype(float)
        light = np.where((core | thin)[..., None], tint * 0.2 + 204, tint * 0.6 + 100)
        alpha[[0, 15]] *= 1.35  # the edges of the crystal catch more of it
        glow = np.where(behind > -4, np.clip(1 - behind / 64, 0, 1), 0)  # the runes stay lit a while
        lit_rune = runes & (glow > 0.12)
        light[lit_rune] = (tint * 0.45 + 140)[lit_rune]
        alpha[lit_rune] = 235 * glow[lit_rune]
        out[:, BAR_X:BAR_X + 106] = np.dstack([light, alpha])
        return out
    return twinkle(frame, BEAM_N)


RING_N = 24


def ring_strip(n):
    """n finished steps. A light runs along them, and the next one breathes."""
    seg, turn = segments()
    y, x = np.mgrid[0:32, 0:32] - 15.5
    outer = np.hypot(x, y) > 14.5

    def frame(f):
        out = np.zeros((32, 32, 4))
        done = (seg >= 0) & (seg < n)
        color = gradient(turn / 10) * 0.75 + 62
        color = np.where(outer[..., None], color * 1.12 + 20, color)
        behind = f / RING_N * (n + 2) - turn  # past the last step it rests a moment
        shine = np.clip(1 - abs(behind - 0.4) / 0.9, 0, 1)[..., None]
        out[done] = np.dstack([color + (255 - color) * shine * 0.85, np.full((32, 32), 255.0)])[done]
        out[seg == n] = (*(gradient(n / 10) * 0.6 + 80), 120 + 80 * np.cos(2 * np.pi * f / RING_N))
        return out
    return twinkle(frame, RING_N)


def build_items():
    items = {"transcendence_stone": STONE_ART}
    for option, text in (NAMES | NOTES).items():
        color = (218, 208, 244) if option.startswith("need") else (255, 226, 140) if option == "complete" else (255, 255, 255)
        items |= {f"transcend_name_{option}_{c}": name_cell(text, c, color) for c in range((len(text) + 1) // 2)}
    for grade in GRADES:
        items |= {f"transcend_grade_{grade}_{c}": img for c, img in enumerate(grade_cells(grade))}
    for bar in range(3):
        items[f"transcend_beam_{bar}"] = beam_strip(bar)
    items |= {f"transcend_ring_{n}": ring_strip(n) for n in range(11)}
    return items


def title(img, text, scale, x=8, y=6):
    """The window title as the game writes it. Only for the previews."""
    for c in text:
        if c != " ":
            for r, b in np.argwhere(HANGUL[c]):
                px, py = int((x + (b - 1) / 2) * scale), int((y + r / 2) * scale)
                img.paste((64, 64, 64), (px, py, px + scale // 2, py + scale // 2))
        x += 4 if c == " " else 8  # the game gives a Korean letter 15 / 2 + 1 = 8


def main():
    art, frames, items = window(), [crystal(f) for f in range(N)], build_items()
    art.save(TEX / "transcend_window.png", optimize=True)
    sheet = Image.new("RGBA", (CW, CH * N))
    for f, img in enumerate(frames):
        sheet.paste(img, (0, CH * f))
    sheet.save(TEX / "transcend_crystal.png", optimize=True)

    models = PACK / "pack/models/xmaslegacy/transcend"
    for folder in (TEX / "transcend", models, DEFINITIONS):
        folder.mkdir(parents=True, exist_ok=True)
        for old in folder.glob("transcend_*"): old.unlink()
    yml = ["# design/transcend_gui/build.py가 만든 파일. 초월석과 초월 창에 켜지는 그림(능력 이름, 등급 보석, 빛줄기, 원형 진행도)"]
    for item, img in items.items():
        img.save(TEX / f"transcend/{item}.png")
        model = {"parent": "item/generated", "textures": {"layer0": f"xmaslegacy/transcend/{item}"}}
        big = "_beam_" in item or "_ring_" in item
        if big:
            beams = "_beam_" in item
            w, h, scale = (BEAM_W, 16, 4) if beams else (32, 32, 1)
            (TEX / f"transcend/{item}.png.mcmeta").write_text(json.dumps({"animation": {"frametime": 1 if beams else 2, "width": w, "height": h}}) + "\n")
            # a plate as big as the picture, moved from the middle of its slot to where the picture belongs
            model = {"gui_light": "front", "textures": {"light": f"xmaslegacy/transcend/{item}"},
                     "elements": [{"from": [8 - w / scale / 2, 8 - h / scale / 2, 8], "to": [8 + w / scale / 2, 8 + h / scale / 2, 8],
                                   "faces": {"south": {"uv": [0, 0, 16, 16], "texture": "#light"}}}],
                     "display": {"gui": {"translation": [(BEAM_W - 16) / 2, 0, 0] if beams else [9, -9, 0], "scale": [scale, scale, 1]}}}
            (DEFINITIONS / f"{item}.json").write_text(json.dumps({"model": {"type": "minecraft:model", "model": f"xmaslegacy/transcend/{item}"}, "oversized_in_gui": True}) + "\n")
        elif img.height > img.width:
            (TEX / f"transcend/{item}.png.mcmeta").write_text('{"animation": {"frametime": 2}}\n')
        (models / f"{item}.json").write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8")
        hidden = "" if item == "transcendence_stone" else "  excludeFromInventory: true\n"
        yml.append(f"{item}:\n  itemname: \"<white>{'초월 창' if hidden else '초월석'}\"\n  material: PAPER\n{hidden}  Pack:\n    generate_model: false\n    model: xmaslegacy/transcend/{item}\n")
    (PACK / "items/xmaslegacy_transcend.yml").write_text("\n".join(yml), encoding="utf-8")

    with zipfile.ZipFile(VANILLA) as jar:
        def vanilla(name):
            return Image.open(io.BytesIO(jar.read(f"assets/minecraft/textures/{name}.png"))).convert("RGBA")
        generic = vanilla("gui/container/generic_54")
        chest = Image.new("RGBA", (W, 168))
        chest.paste(generic.crop((0, 0, W, 71)), (0, 0))
        chest.paste(generic.crop((0, 126, W, 222)), (0, 71))

        def note(name):
            return {13 + c: items.get(f"transcend_name_{name}_{c}") for c in range(3)}

        def filled(gear, stage, offers):
            slots = {GEAR: vanilla(f"item/{gear}")}
            slots[0] = items[f"transcend_ring_{stage}"]
            if offers: slots[STONE] = STONE_ART
            if stage == 10: slots |= {9 * b + 2: items[f"transcend_beam_{b}"] for b in range(3)} | {9 * b + 7 + c: items[f"transcend_grade_rare_{c}"] for b in range(3) for c in range(2)} | note("complete")
            elif not offers: slots |= {12: STONE_ART} | note("need_stone")
            for bar, (icon, option, grade) in enumerate(offers):
                slots[9 * bar + 2], slots[9 * bar + 3] = items[f"transcend_beam_{bar}"], vanilla(f"item/{icon}")
                for c in range(3): slots[9 * bar + 4 + c] = items.get(f"transcend_name_{option}_{c}")
                for c in range(2): slots[9 * bar + 7 + c] = items[f"transcend_grade_{grade}_{c}"]
            return slots
        states = (note("need_gear"), filled("netherite_sword", 3, (("iron_sword", "damage", "common"), ("bone", "mob_damage", "rare"), ("feather", "attack_speed", "advanced"))),
                  filled("netherite_chestplate", 7, (("golden_apple", "health", "rare"), ("iron_chestplate", "reduction", "common"), ("iron_boots", "move_speed", "common"))),
                  filled("netherite_pickaxe", 9, (("golden_pickaxe", "mining_speed", "advanced"), ("iron_ingot", "durability", "common"), ("experience_bottle", "experience", "rare"))),
                  filled("netherite_axe", 6, ()), filled("netherite_sword", 10, ()))

    def shot(state, tick, scale):
        """The window at a game tick: the crystal moves at 8 frames a second, items every tick or two."""
        size = (W * scale, 168 * scale)
        one = chest.copy()
        one.alpha_composite(art)
        one.alpha_composite(frames[int(tick * 0.4) % N], (CX, CY))
        big = one.resize(size, Image.NEAREST)
        for slot, item in state.items():
            if item is None: continue
            wide = item.width == BEAM_W
            side, wait = (16, 1) if wide else (item.width, 2)
            at = tick // wait % (item.height // side) * side
            item = item.crop((0, at, item.width, at + side))
            x, y = corner(slot)
            size, (x, y) = ((BEAM_W, 16), (x, y)) if wide else ((32, 32), (9, 19)) if slot == 0 else ((16, 16), (x, y))
            big.alpha_composite(item.resize((size[0] * scale, size[1] * scale), Image.NEAREST), (x * scale, y * scale))
        title(big, "장비 초월", scale)
        title(big, "보관함", scale, y=73)
        return big

    def board(shots, columns):
        w, h = shots[0].size
        rows = -(-len(shots) // columns)
        out = Image.new("RGB", (columns * (w + 24) + 24, rows * (h + 24) + 24), (30, 30, 36))
        for i, s in enumerate(shots): out.paste(s, (24 + i % columns * (w + 24), 24 + i // columns * (h + 24)), s)
        return out
    board([shot(s, 14, 4) for s in states], 2).save(HERE / "preview.png")
    moving = [board([shot(s, f, 4) for s in (states[1], states[5])], 2) for f in range(0, 5 * BEAM_N, 2)]
    palette = board([shot(s, f, 2) for s in states for f in (14, 28)], 2).quantize(256, Image.Quantize.MAXCOVERAGE)
    moving = [m.quantize(palette=palette, dither=Image.Dither.NONE) for m in moving]
    moving[0].save(HERE / "preview.gif", save_all=True, append_images=moving[1:], duration=100, loop=0)


if __name__ == "__main__":
    main()
