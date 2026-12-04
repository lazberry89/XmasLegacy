"""HMCColor dye window art (top 176x125 GUI px of a 6-row chest) plus the paint-dab item that replaces the horse armor.
Slots follow plugins/HMCColor/config.yml: input 10, output 16, base colors 3..5/12..14/21..23, shades 37..43/46..52.
2 texture px per GUI px (352x250), split into left/right halves like role_panel.py.
Usage: python dye_panel.py  -> dye_panel_l.png, dye_panel_r.png, paint_dab.png, paint_dab_shine.png, dye_preview.png"""
from PIL import Image, ImageDraw

W, H = 352, 250
BG, EDGE = (22, 30, 44), (64, 84, 110)
WELL, WELL_RIM, WELL_HI = (14, 20, 30), (78, 104, 134), (110, 150, 186)
ICE, GOLD, WHITE, MUTED = (126, 200, 242), (255, 211, 110), (240, 246, 252), (150, 170, 192)
BASE = [3, 4, 5, 12, 13, 14, 21, 22, 23]
SHADES = list(range(37, 44)) + list(range(46, 53))


def slot_box(slot):
    c, r = slot % 9, slot // 9
    x, y = (7 + 18 * c) * 2, (17 + 18 * r) * 2
    return x, y, x + 35, y + 35


def well(d, slot, rim=WELL_RIM):
    x0, y0, x1, y1 = slot_box(slot)
    d.rounded_rectangle((x0 + 1, y0 + 1, x1 - 1, y1 - 1), 4, fill=rim)
    d.rounded_rectangle((x0 + 3, y0 + 3, x1 - 3, y1 - 3), 3, fill=WELL)


def cup(d, slot, rim=WELL_RIM):
    """Round paint well: the color dab sits in it."""
    x0, y0, x1, y1 = slot_box(slot)
    d.ellipse((x0 + 1, y0 + 1, x1 - 1, y1 - 1), fill=rim)
    d.ellipse((x0 + 3, y0 + 3, x1 - 3, y1 - 3), fill=WELL)


def group(d, first, last):
    """Soft rounded plate behind a block of slots."""
    x0, y0, _, _ = slot_box(first)
    _, _, x1, y1 = slot_box(last)
    d.rounded_rectangle((x0 - 4, y0 - 4, x1 + 4, min(y1 + 4, H - 6)), 10, fill=(30, 41, 58), outline=EDGE)


def chevron(d, slot, color):
    """Arrow centered in an empty slot, pointing right."""
    x0, y0, x1, y1 = slot_box(slot)
    cx, cy = (x0 + x1) // 2, (y0 + y1) // 2
    for i in range(3):
        x = cx - 9 + i * 7
        d.line((x, cy - 6, x + 6, cy), fill=color, width=3)
        d.line((x + 6, cy, x, cy + 6), fill=color, width=3)


def panel():
    img = Image.new("RGB", (W, H), BG)
    d = ImageDraw.Draw(img)
    for i, c in enumerate([(0, 0, 0)] * 2 + [EDGE] * 2):
        d.rectangle((i, i, W - 1 - i, H - 1 - i), outline=c)

    group(d, 3, 23)
    for s in BASE:
        cup(d, s)
    group(d, 37, 52)
    for s in SHADES:
        cup(d, s)

    well(d, 10, rim=WELL_HI)
    chevron(d, 11, MUTED)
    chevron(d, 15, GOLD)
    well(d, 16, rim=GOLD)

    out = img.convert("RGBA")
    for x, y in ((0, 0), (1, 0), (0, 1), (1, 1), (2, 0), (3, 0), (0, 2), (0, 3), (2, 1), (3, 1), (1, 2), (1, 3)):
        out.putpixel((x, y), (0, 0, 0, 0))
        out.putpixel((W - 1 - x, y), (0, 0, 0, 0))
    out.crop((0, 0, 176, H)).save("dye_panel_l.png")
    out.crop((176, 0, 352, H)).save("dye_panel_r.png")
    return out


# paint dab: layer0 is gray-scale and gets the dye color, layer1 is an untinted shine
DAB = ["................", "......####......", "....########....", "...##########.#.", "..############..", "..#############.",
       ".##############.", ".###############", ".##############.", "..#############.", "..############...", "...###########..",
       "....#########...", "..#..#######....", "........##......", "................"]


def dab():
    base = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    shine = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(DAB):
        for x, ch in enumerate(row):
            if ch != "#":
                continue
            edge = any(not (0 <= x + dx < 16 and 0 <= y + dy < 16) or DAB[y + dy][x + dx] != "#"
                       for dx, dy in ((1, 0), (0, 1)))
            v = 255 - (x + y) * 3  # light from the top-left
            base.putpixel((x, y), (v - 70, v - 70, v - 70, 255) if edge else (v, v, v, 255))
    for x, y in ((4, 4), (5, 4), (4, 5), (6, 3), (7, 3)):
        shine.putpixel((x, y), (255, 255, 255, 200))
    base.save("paint_dab.png")
    shine.save("paint_dab_shine.png")
    return base, shine


def preview(out, base, shine):
    S = 3
    p = Image.new("RGBA", (180 * S, 226 * S), (30, 31, 36, 255))
    pd = ImageDraw.Draw(p)
    pd.rectangle((2 * S, 2 * S, 178 * S, 224 * S), fill=(198, 198, 198))
    p.alpha_composite(out.resize((176 * S, 125 * S), Image.NEAREST), (2 * S, 2 * S))
    colors = ["D23635", "EA5C2B", "3731B5", "32ECE8", "FFC900", "FC35FA", "FFFFFF", "A3DA8D", "8946A6"]
    for slot, hexc in list(zip(BASE, colors)) + [(s, "%02X%02X%02X" % tuple(int(c * (0.35 + i * 0.05)) for c in (210, 54, 53)))
                                                 for i, s in enumerate(SHADES)]:
        rgb = tuple(int(hexc[i:i + 2], 16) for i in (0, 2, 4))
        t = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                r, g, b, a = base.getpixel((x, y))
                if a:
                    t.putpixel((x, y), (r * rgb[0] // 255, g * rgb[1] // 255, b * rgb[2] // 255, a))
        t.alpha_composite(shine)
        c, r = slot % 9, slot // 9
        p.alpha_composite(t.resize((16 * S, 16 * S), Image.NEAREST), ((2 + 8 + 18 * c) * S, (2 + 18 + 18 * r) * S))
    p.save("dye_preview.png")


preview(panel(), *dab())
