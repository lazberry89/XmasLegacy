"""Cosmetics menu background for the top (176x125 GUI px) of a 6-row chest, one image per tab.
2 texture px per GUI px (352x250), exported as left/right halves (a glyph may be 256 px at most), like role_panel.py.
Slot wells sit exactly on the vanilla slot grid; the HMCCosmetics menus (defaultmenu_*.yml) put their items on them.
Usage: python cosmetics_panel.py   -> cosmetics_<tab>_l.png / _r.png and cosmetics_preview.png"""
import random
from PIL import Image, ImageDraw, ImageFont

W, H = 352, 250
BG, BG2, EDGE = (22, 30, 44), (30, 41, 58), (64, 84, 110)
WELL, WELL_RIM, WELL_HI = (14, 20, 30), (78, 104, 134), (110, 150, 186)
ICE, GOLD, WHITE, MUTED = (126, 200, 242), (255, 211, 110), (240, 246, 252), (150, 170, 192)
RED, RED_D = (214, 74, 74), (150, 40, 48)

TABS = [("hats", "모자", 2), ("backpacks", "등 장식", 3), ("hands", "손", 5), ("balloons", "풍선", 6)]
GRID = [r * 9 + c for r in (1, 2, 3, 4) for c in range(1, 8)]
BUTTONS = [49, 53]

TREE = [".......y........", ".......g........", "......ggg.......", ".....gGgGg......", "......ggg.......", ".....ggrgg......",
        "....gGgggGg.....", "...ggggggbgg....", ".....ggggg......", "....gggyggGg....", "...gGgggggggg...", "..ggggrgggggGg..",
        ".......hh.......", ".......hh.......", "......hhhh......", "................"]
GIFT = ["................", ".....y....y.....", "......y..y......", ".......yy.......", "..rrrrryyrrrrr..", "..rRrrryyrrrRr..",
        "..yyyyyyyyyyyy..", "..rrrrryyrrrrr..", "..rrrrryyrrrrr..", "..rrrrryyrrrrr..", "..rRrrryyrrrRr..", "..rrrrryyrrrrr..",
        "..RRRRRyyRRRRR..", "................", "................", "................"]
PAL = {"g": (88, 170, 96), "G": (50, 112, 70), "y": (255, 211, 110), "r": RED, "R": RED_D, "b": ICE, "h": (122, 82, 50)}


def font(size, weight):
    f = ImageFont.truetype("C:/Windows/Fonts/NotoSansKR-VF.ttf", size)  # OFL
    f.set_variation_by_axes([weight])
    return f


def slot_box(slot):
    """Texture-px box of a slot's 18x18 GUI px frame (vanilla: x 7+18c, y 17+18r)."""
    c, r = slot % 9, slot // 9
    x, y = (7 + 18 * c) * 2, (17 + 18 * r) * 2
    return x, y, x + 35, y + 35


def well(d, slot, rim=WELL_RIM):
    x0, y0, x1, y1 = slot_box(slot)
    d.rounded_rectangle((x0 + 1, y0 + 1, x1 - 1, y1 - 1), 4, fill=rim)
    d.rounded_rectangle((x0 + 3, y0 + 3, x1 - 3, y1 - 3), 3, fill=WELL)
    d.line((x0 + 5, y1 - 4, x1 - 5, y1 - 4), fill=(24, 33, 48), width=2)  # inner shadow at the bottom


def sprite(img, art, slot):
    x0, y0, _, _ = slot_box(slot)
    d = ImageDraw.Draw(img)
    for j, line in enumerate(art):
        for i, ch in enumerate(line):
            if ch in PAL:
                x, y = x0 + 2 + i * 2, y0 + 2 + j * 2
                d.rectangle((x, y, x + 1, y + 1), fill=PAL[ch])


def candy_pillar(img, col):
    d = ImageDraw.Draw(img)
    x0, y0, _, _ = slot_box(9 + col)
    _, _, x1, y1 = slot_box(36 + col)
    x0, x1 = x0 + 8, x1 - 8
    d.rounded_rectangle((x0 - 2, y0 - 2, x1 + 2, y1 + 2), 6, fill=(40, 52, 70))
    cane = Image.new("RGB", (x1 - x0 + 1, y1 - y0 + 1), WHITE)
    cd = ImageDraw.Draw(cane)
    for k in range(-cane.width, cane.height, 14):  # diagonal red stripes
        cd.polygon(((0, k), (0, k + 6), (cane.width, k + 6 + cane.width), (cane.width, k + cane.width)), fill=RED)
    mask = Image.new("L", cane.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, cane.width - 1, cane.height - 1), 5, fill=255)
    img.paste(cane, (x0, y0), mask)
    d.rounded_rectangle((x0, y0, x1, y1), 5, outline=(200, 210, 222), width=1)


def snow(d, rng, boxes):
    for _ in range(140):
        x, y = rng.randrange(4, W - 6, 2), rng.randrange(4, H - 6, 2)
        if any(b[0] - 2 <= x <= b[2] + 2 and b[1] - 2 <= y <= b[3] + 2 for b in boxes):
            continue
        s = rng.choice((0, 0, 0, 1))
        d.rectangle((x, y, x + 1 + s, y + 1 + s), fill=(200, 220, 240) if s else (120, 144, 170))


def draw(tab_key, label):
    img = Image.new("RGB", (W, H), BG)
    d = ImageDraw.Draw(img)
    rng = random.Random(7)
    # window border, like role_panel
    for i, c in enumerate([(0, 0, 0)] * 2 + [EDGE] * 2):
        d.rectangle((i, i, W - 1 - i, H - 1 - i), outline=c)
    # showcase area behind the 7x4 cosmetic grid
    gx0, gy0, _, _ = slot_box(10)
    _, _, gx1, gy1 = slot_box(43)
    d.rounded_rectangle((gx0 - 4, gy0 - 4, gx1 + 4, gy1 + 4), 8, fill=BG2, outline=EDGE)

    boxes = [slot_box(s) for s in GRID + BUTTONS + [t[2] for t in TABS] + [0, 1, 4, 7, 8]]
    boxes += [(gx0 - 6, gy0 - 6, gx1 + 6, gy1 + 6), (4, 4, W - 5, 33)]
    for col in (0, 8):
        x0, y0, _, _ = slot_box(9 + col)
        _, _, x1, y1 = slot_box(36 + col)
        boxes.append((x0, y0 - 4, x1, y1 + 4))
    snow(d, rng, boxes)

    # header in the title row: snowflake + 치장품 + current tab
    f_big, f_tab = font(17, 800), font(14, 600)
    head, sep = "치장품", "  ·  "
    w = d.textlength(head, font=f_big) + d.textlength(sep, font=f_tab) + d.textlength(label, font=f_tab)
    x = (W - w) / 2
    d.text((x, 18), head, font=f_big, fill=WHITE, anchor="lm")
    x += d.textlength(head, font=f_big)
    d.text((x, 19), sep, font=f_tab, fill=MUTED, anchor="lm")
    x += d.textlength(sep, font=f_tab)
    d.text((x, 19), label, font=f_tab, fill=ICE, anchor="lm")
    for sx in (W / 2 - w / 2 - 16, W / 2 + w / 2 + 8):  # small pixel snowflakes either side
        sx = int(sx) // 2 * 2
        for dx, dy in ((0, -6), (0, -4), (0, -2), (0, 0), (0, 2), (0, 4), (-6, 0), (-4, 0), (-2, 0), (2, 0), (4, 0),
                       (-4, -4), (4, -4), (-4, 4), (4, 4)):
            d.rectangle((sx + 4 + dx, 18 + dy, sx + 5 + dx, 19 + dy), fill=ICE)

    # top row: tabs, guide, decorations
    for key, _, slot in TABS:
        if key == tab_key:
            x0, y0, x1, y1 = slot_box(slot)
            d.rounded_rectangle((x0 - 1, y0 - 1, x1 + 1, y1 + 1), 5, fill=GOLD)
            well(d, slot, rim=GOLD)
            d.polygon(((x0 + 13, y1 + 2), (x1 - 13, y1 + 2), ((x0 + x1) // 2, y1 + 7)), fill=GOLD)
        else:
            well(d, slot)
    well(d, 4, rim=WELL_HI)
    sprite(img, TREE, 0); sprite(img, GIFT, 1); sprite(img, GIFT, 7); sprite(img, TREE, 8)

    for col in (0, 8):
        candy_pillar(img, col)
    for s in GRID:
        well(d, s)

    # bottom row: hint on the left, unequip and close wells
    d.text((slot_box(45)[0] + 4, slot_box(45)[1] + 18), "보유한 치장품만 보여요", font=font(11, 500), fill=MUTED, anchor="lm")
    well(d, 49, rim=(170, 90, 90))
    well(d, 53, rim=WELL_HI)

    out = img.convert("RGBA")
    for x, y in ((0, 0), (1, 0), (0, 1), (1, 1), (2, 0), (3, 0), (0, 2), (0, 3), (2, 1), (3, 1), (1, 2), (1, 3)):
        out.putpixel((x, y), (0, 0, 0, 0))
        out.putpixel((W - 1 - x, y), (0, 0, 0, 0))
    out.crop((0, 0, 176, H)).save(f"cosmetics_{tab_key}_l.png")
    out.crop((176, 0, 352, H)).save(f"cosmetics_{tab_key}_r.png")
    return out


def preview(panels):
    """All four panels in a chest window, 2 px per GUI px."""
    S = 2
    sheet = Image.new("RGBA", (len(panels) * 192 * S, 236 * S), (30, 31, 36, 255))
    for n, out in enumerate(panels):
        p = Image.new("RGBA", (180 * S, 226 * S), (30, 31, 36, 255))
        pd = ImageDraw.Draw(p)
        ox, oy = 2 * S, 2 * S

        def r(x0, y0, x1, y1, c):
            pd.rectangle((ox + x0 * S, oy + y0 * S, ox + x1 * S - 1, oy + y1 * S - 1), fill=c)

        r(0, 1, 176, 221, (0, 0, 0)); r(1, 0, 175, 222, (0, 0, 0)); r(1, 1, 175, 221, (198, 198, 198))
        for row in range(4):
            for c in range(9):
                x, y = 7 + c * 18, (139 + row * 18) if row < 3 else 197
                r(x, y, x + 18, y + 18, (255, 255, 255)); r(x, y, x + 17, y + 17, (55, 55, 55)); r(x + 1, y + 1, x + 17, y + 17, (139, 139, 139))
        p.alpha_composite(out.resize((176 * S, 125 * S), Image.NEAREST), (ox, oy))
        sheet.alpha_composite(p, (n * 192 * S + 6 * S, 5 * S))
    sheet.save("cosmetics_preview.png")


preview([draw(k, label) for k, label, _ in TABS])
