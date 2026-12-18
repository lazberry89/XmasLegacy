"""Cosmetics menu (HMCCosmetics, 6-row chest) on the plain vanilla window, 1 texture px per GUI px.
cosmetics_menu.png (176x125): transparent except the top row (slots 0-1, 7-8) and bottom row (45-53), painted
over with the vanilla panel grey so only the 5 category slots (2-6) and the 9x4 item grid stay as slots.
cosmetics_prev.png / cosmetics_next.png (18x18): arrow buttons pixelated from button_ref.png for slots 45 / 53, added to a
menu title only on pages that have that page.
cosmetics_tab.png (11x10): selected-category marker on top of slot 2/3/5/6 (window x slot+4, y 5: middle of the free title row y 3-16).
paged_menu.png (176x125): bottom row only, for paged windows without categories (칭호관리).
Usage: python cosmetics_panel.py   -> the five glyph PNGs and cosmetics_preview.png"""
from PIL import Image, ImageDraw

PANEL, LIGHT = (198, 198, 198), (255, 255, 255)


def slot_x(c):
    return 7 + 18 * c  # vanilla slot frame (18 px) left edge


def menu():
    img = Image.new("RGBA", (176, 125), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    for x0, x1, y in ((slot_x(0), slot_x(2), 17), (slot_x(7), slot_x(9), 17), (slot_x(0), slot_x(9), 107)):
        d.rectangle((x0, y, x1 - 1, y + 17), fill=PANEL)
    return img


def paged_menu():
    """Same as menu() but only the bottom row is covered: for paged windows whose top 5 rows are all item slots
    (칭호관리, PrefixInterface)."""
    img = Image.new("RGBA", (176, 125), (0, 0, 0, 0))
    ImageDraw.Draw(img).rectangle((slot_x(0), 107, slot_x(9) - 1, 124), fill=PANEL)
    return img


def button(left):
    """Redrawn by hand from button_ref.png (a ~2.6x screenshot, so it can't be sampled cleanly): colours and layout
    taken from it, arrow centred with equal space above/below and left/right. Bevel light stays top-left on both."""
    img = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle((1, 0, 16, 17), fill=(11, 11, 11))  # outline, corners left out
    d.rectangle((0, 1, 17, 16), fill=(11, 11, 11))
    d.rectangle((1, 1, 16, 8), fill=(133, 133, 133))  # upper face
    d.rectangle((1, 9, 16, 16), fill=(90, 90, 90))  # lower face
    d.line((1, 1, 15, 1), fill=(206, 206, 206)); d.line((1, 1, 1, 15), fill=(206, 206, 206))  # highlight
    d.line((16, 2, 16, 16), fill=(52, 52, 52)); d.line((2, 16, 16, 16), fill=(52, 52, 52))  # shade
    # arrow: outline cols 4-13, rows 3-14; tip 2 px tall at rows 8-9, 1:1 stair to full height at col 9
    span = {c: (8 - (c - 4), 9 + (c - 4)) for c in range(4, 9)} | {c: (3, 14) for c in range(9, 14)}
    for c, (y0, y1) in span.items():
        x = c if left else 17 - c
        d.line((x, y0, x, y1), fill=(17, 17, 17))
    for c, (y0, y1) in span.items():  # fill inside the outline; inner right column and bottom row shaded
        if 4 < c < 13 and y1 - y0 > 2:
            x = c if left else 17 - c
            d.line((x, y0 + 1, x, y1 - 1), fill=(200, 200, 200) if c == 12 else (236, 236, 236))
            d.point((x, y1 - 1), fill=(200, 200, 200))
    return img


def tab_marker():
    """11x10 button (about 0.6x the page buttons) in the title row above the selected category slot, centred both ways.
    Same colours as the page buttons; small down arrow (no tail)."""
    img = Image.new("RGBA", (11, 10), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle((1, 0, 9, 9), fill=(11, 11, 11))
    d.rectangle((0, 1, 10, 8), fill=(11, 11, 11))
    d.rectangle((1, 1, 9, 4), fill=(133, 133, 133))
    d.rectangle((1, 5, 9, 8), fill=(90, 90, 90))
    d.line((1, 1, 8, 1), fill=(206, 206, 206)); d.line((1, 1, 1, 7), fill=(206, 206, 206))
    d.line((9, 2, 9, 8), fill=(52, 52, 52)); d.line((2, 8, 9, 8), fill=(52, 52, 52))
    # arrow head only, rows 3-5 (5/3/1 wide) + shadow row 6 -> one free row above and below inside the bevel
    shape = {(x, y) for y in range(3, 6) for x in range(3 + y - 3, 8 - (y - 3))}
    for x, y in shape:  # too small for an outline: solid arrow with a 1 px shadow to the right and below
        for sx, sy in ((x + 1, y), (x, y + 1)):
            if (sx, sy) not in shape:
                img.putpixel((sx, sy), (30, 30, 30, 255))
    for x, y in shape:
        img.putpixel((x, y), (236, 236, 236, 255))
    return img


def preview(m, prev, nxt, tab):
    S = 3
    p = Image.new("RGBA", (176, 222), (0, 0, 0, 255))
    pd = ImageDraw.Draw(p)
    pd.rectangle((1, 1, 174, 220), fill=PANEL)
    for row in range(10):
        y = 17 + row * 18 if row < 6 else (139 + (row - 6) * 18 if row < 9 else 197)
        for c in range(9):
            x = slot_x(c)
            pd.rectangle((x, y, x + 17, y + 17), fill=LIGHT)
            pd.rectangle((x, y, x + 16, y + 16), fill=(55, 55, 55))
            pd.rectangle((x + 1, y + 1, x + 16, y + 16), fill=(139, 139, 139))
    p.alpha_composite(m)
    p.alpha_composite(tab, (slot_x(3) + 4, 5))
    p.alpha_composite(prev, (slot_x(0), 107))
    p.alpha_composite(nxt, (slot_x(8), 107))
    p.resize((176 * S, 222 * S), Image.NEAREST).save("cosmetics_preview.png")


m, prev, nxt, tab = menu(), button(True), button(False), tab_marker()
tab.save("cosmetics_tab.png")
paged_menu().save("paged_menu.png")
m.save("cosmetics_menu.png")
prev.save("cosmetics_prev.png")
nxt.save("cosmetics_next.png")
preview(m, prev, nxt, tab)
