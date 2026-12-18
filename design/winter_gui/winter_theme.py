"""Winter theme concept for the vanilla GUI: ESC (game) menu and the player inventory, 1 px = 1 GUI px, shown at 3x.
Only a mockup to agree on the look; the text font here is not Minecraft's. Real textures would replace
gui/sprites/widget/button*.png and gui/container/inventory.png (and generic_54.png) in XmasResourcePack.
Usage: python winter_theme.py   -> winter_esc_preview.png, winter_inventory_preview.png"""
import random
from PIL import Image, ImageDraw, ImageFont

S = 3
OUT = (16, 24, 38)
# panel: cold blue-grey instead of the vanilla #C6C6C6
PANEL, PANEL_HI, PANEL_LO = (200, 214, 228), (248, 252, 255), (112, 132, 158)
SLOT, SLOT_LO, SLOT_HI = (128, 146, 170), (62, 76, 100), (240, 248, 255)
SNOW, SNOW_SH = (255, 255, 255), (206, 226, 242)
ICE = (168, 214, 240)
# buttons: deep ice blue, brighter with a frost outline on hover
BTN, BTN_HI, BTN_LO = (70, 104, 146), (138, 182, 222), (38, 56, 86)
HOV, HOV_HI, HOV_LO = (96, 146, 196), (190, 228, 250), (52, 84, 124)

rng = random.Random(3)


def font(size):
    f = ImageFont.truetype("C:/Windows/Fonts/NotoSansKR-VF.ttf", size)  # OFL, mockup only
    f.set_variation_by_axes([600])
    return f


def snow_cap(d, x0, x1, y, depth=3):
    """Snow lying along a top edge inside the window (a texture can't draw above it): a solid band, then
    rounded lumps of uneven depth with a pale blue underside and the odd drip."""
    d.rectangle((x0, y - 1, x1, y), fill=SNOW)
    x = x0
    while x < x1:
        w = rng.randint(5, 11)
        h = rng.randint(1, depth)
        xe = min(x + w, x1)
        for i in range(x, xe + 1):  # lump: deepest in the middle, tapering to the ends
            t = 1 - abs((i - x) / max(w, 1) * 2 - 1)
            dy = max(0, round(h * t))
            d.line((i, y, i, y + dy), fill=SNOW)
            d.point((i, y + dy + 1), fill=SNOW_SH)
        if h == depth and w > 8:
            d.point(((x + xe) // 2, y + h + 2), fill=ICE)  # drip
        x = xe + 1


def icicles(d, x0, x1, y, every=9):
    for x in range(x0 + 4, x1 - 3, every):
        n = rng.randint(2, 5)
        for i in range(n):
            d.point((x, y + i), fill=ICE if i < n - 1 else SNOW)
        d.point((x + 1, y), fill=ICE)


def panel(d, x0, y0, x1, y1):
    """Vanilla-shaped window (black outline, light top-left, dark bottom-right) in winter colours."""
    d.rectangle((x0 + 1, y0, x1 - 1, y1), fill=OUT)
    d.rectangle((x0, y0 + 1, x1, y1 - 1), fill=OUT)
    d.rectangle((x0 + 1, y0 + 1, x1 - 1, y1 - 1), fill=PANEL)
    d.rectangle((x0 + 1, y0 + 1, x1 - 3, y0 + 2), fill=PANEL_HI)
    d.rectangle((x0 + 1, y0 + 1, x0 + 2, y1 - 3), fill=PANEL_HI)
    d.rectangle((x1 - 2, y0 + 3, x1 - 1, y1 - 1), fill=PANEL_LO)
    d.rectangle((x0 + 3, y1 - 2, x1 - 1, y1 - 1), fill=PANEL_LO)
    snow_cap(d, x0 + 1, x1 - 1, y0 + 2, depth=5)


def slot(d, x, y, w=18, h=18):
    d.rectangle((x, y, x + w - 1, y + h - 1), fill=SLOT_HI)
    d.rectangle((x, y, x + w - 2, y + h - 2), fill=SLOT_LO)
    d.rectangle((x + 1, y + 1, x + w - 2, y + h - 2), fill=SLOT)
    d.point((x + w - 3, y + 2), fill=(176, 196, 218))  # tiny frost glint


def button(d, x, y, w, label, hover=False):
    face, hi, lo = (HOV, HOV_HI, HOV_LO) if hover else (BTN, BTN_HI, BTN_LO)
    d.rectangle((x, y, x + w - 1, y + 19), fill=SNOW if hover else OUT)
    d.rectangle((x + 1, y + 1, x + w - 2, y + 18), fill=face)
    d.line((x + 1, y + 1, x + w - 2, y + 1), fill=hi)
    d.line((x + 1, y + 1, x + 1, y + 17), fill=hi)
    d.line((x + 1, y + 18, x + w - 2, y + 18), fill=lo)
    d.line((x + w - 2, y + 2, x + w - 2, y + 18), fill=lo)
    for i in range(x + 3, x + w - 3, 5):  # a thin line of snow on the top edge
        d.line((i, y + 1, i + rng.randint(1, 3), y + 1), fill=SNOW)
    return (x + w / 2, y + 10, label)


def text_layer(img, labels, size, color=(255, 255, 255), shadow=(30, 44, 66)):
    """Labels drawn at 3x after scaling so they stay readable in the mockup."""
    big = img.resize((img.width * S, img.height * S), Image.NEAREST)
    d = ImageDraw.Draw(big)
    f = font(size)
    for x, y, t, *c in labels:
        d.text((x * S + 3, y * S + 3), t, font=f, fill=shadow, anchor="mm")
        d.text((x * S, y * S), t, font=f, fill=c[0] if c else color, anchor="mm")
    return big


def night(w, h):
    img = Image.new("RGB", (w, h))
    d = ImageDraw.Draw(img)
    for y in range(h):  # dimmed world behind the menu: night-sky gradient
        t = y / h
        d.line((0, y, w, y), fill=(int(14 + 20 * t), int(22 + 30 * t), int(40 + 40 * t)))
    for _ in range(140):
        x, y = rng.randrange(w), rng.randrange(h)
        d.point((x, y), fill=rng.choice([(90, 110, 140), (150, 175, 205), (230, 240, 255)]))
    return img, d


def esc_menu():
    w, h = 320, 220
    img, d = night(w, h)
    logo = Image.open("../menu/menu_logo.png").convert("RGBA")
    img.paste(logo, ((w - logo.width) // 2, 8), logo)
    cx, y, labels = w // 2, 62, []
    labels.append(button(d, cx - 102, y, 204, "게임으로 돌아가기", hover=True))  # hovered: frost outline
    rows = [("발전 과제", "통계"), ("피드백 보내기", "버그 신고"), ("설정...", "서버 링크...")]
    for i, (a, b) in enumerate(rows):
        yy = y + 24 * (i + 1)
        labels.append(button(d, cx - 102, yy, 98, a))
        labels.append(button(d, cx + 4, yy, 98, b))
    labels.append(button(d, cx - 102, y + 24 * 4 + 8, 204, "연결 끊기"))
    text_layer(img, labels, 20).save("winter_esc_preview.png")


def inventory():
    w, h = 176, 166
    img = Image.new("RGB", (w + 16, h + 16), (34, 44, 60))
    d = ImageDraw.Draw(img)
    ox, oy = 8, 8
    panel(d, ox, oy, ox + w - 1, oy + h - 1)
    for i in range(4):  # armour
        slot(d, ox + 7, oy + 7 + 18 * i)
    d.rectangle((ox + 25, oy + 7, ox + 75, oy + 77), fill=OUT)  # player preview
    d.rectangle((ox + 26, oy + 8, ox + 74, oy + 76), fill=(24, 36, 56))
    for _ in range(18):
        d.point((ox + rng.randint(27, 73), oy + rng.randint(9, 75)), fill=(200, 220, 240))
    slot(d, ox + 76, oy + 61)  # offhand
    for r in range(2):
        for c in range(2):
            slot(d, ox + 97 + 18 * c, oy + 17 + 18 * r)
    d.polygon(((ox + 133, oy + 31), (ox + 139, oy + 31), (ox + 139, oy + 28), (ox + 143, oy + 34),
               (ox + 139, oy + 40), (ox + 139, oy + 37), (ox + 133, oy + 37)), fill=PANEL_LO)  # crafting arrow
    slot(d, ox + 146, oy + 21, 26, 26)  # result
    for r in range(3):
        for c in range(9):
            slot(d, ox + 7 + 18 * c, oy + 83 + 18 * r)
    for c in range(9):
        slot(d, ox + 7 + 18 * c, oy + 141)
    icicles(d, ox + 8, ox + w - 8, oy + 80, every=17)  # between the top part and the main inventory
    text_layer(img, [(ox + 120, oy + 10, "제작", (52, 70, 98))], 16, shadow=(232, 240, 250)).save("winter_inventory_preview.png")


esc_menu()
inventory()
