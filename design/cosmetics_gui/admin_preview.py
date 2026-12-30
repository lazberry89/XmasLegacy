"""Preview of the admin windows that use the paged look (/특수지급, /복구). Usage: python admin_preview.py -> admin_preview.png"""
import io, zipfile
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

J = zipfile.ZipFile(Path.home() / "AppData/Roaming/.minecraft/versions/1.21.11/1.21.11.jar")
S, PANEL = 3, (198, 198, 198)
FONT = ImageFont.truetype("malgun.ttf", 24)


def tex(n):
    im = Image.open(io.BytesIO(J.read(f"assets/minecraft/textures/{n}.png"))).convert("RGBA")
    return im.crop((0, 0, im.width, im.width)) if im.height > im.width else im


def cube(top, side, size=48):
    """Inventory-style isometric block."""
    a, b, c = size / 2, size / 4, size / 2
    out = Image.new("RGBA", (size, size))
    for im, org, u, v, k in ((top, (a, 0), (a, b), (-a, b), 1), (side, (0, b), (a, b), (0, c), .8), (side, (a, 2 * b), (a, -b), (0, c), .6)):
        im = im.resize((64, 64), 0)
        im = Image.merge("RGBA", [ch.point(lambda p, k=k: int(p * k)) for ch in im.split()[:3]] + [im.split()[3]])
        d = u[0] * v[1] - u[1] * v[0]
        A, B, D, E = v[1] / d * 64, -v[0] / d * 64, -u[1] / d * 64, u[0] / d * 64
        w = im.transform((size, size), Image.AFFINE, (A, B, -A * org[0] - B * org[1], D, E, -D * org[0] - E * org[1]))
        out.alpha_composite(w)
    return out


def item(n): return tex("item/" + n).resize((48, 48), 0)


def head(i):
    s = tex("entity/player/wide/" + ("steve", "alex", "ari", "efe", "kai", "makena", "noor", "sunny", "zuri")[i % 9])
    return cube(s.crop((8, 0, 16, 8)), s.crop((8, 8, 16, 16)), 42)


LIME = cube(tex("block/lime_concrete"), tex("block/lime_concrete"), 42)
CHEST = item("chest_minecart")


def window(title, slots, prev, nxt):
    p = Image.new("RGBA", (176, 222), (0, 0, 0, 255)); d = ImageDraw.Draw(p)
    d.rectangle((1, 1, 174, 220), fill=PANEL)
    for row in range(10):
        y = 17 + row * 18 if row < 6 else (139 + (row - 6) * 18 if row < 9 else 197)
        for c in range(9):
            x = 7 + 18 * c
            d.rectangle((x, y, x + 17, y + 17), fill=(255, 255, 255)); d.rectangle((x, y, x + 16, y + 16), fill=(55, 55, 55)); d.rectangle((x + 1, y + 1, x + 16, y + 16), fill=(139, 139, 139))
    p.alpha_composite(Image.open("paged_menu.png").convert("RGBA"))
    if prev: p.alpha_composite(Image.open("cosmetics_prev.png").convert("RGBA"), (7, 107))
    if nxt: p.alpha_composite(Image.open("cosmetics_next.png").convert("RGBA"), (151, 107))
    p = p.resize((176 * S, 222 * S), 0); d = ImageDraw.Draw(p)
    d.text((8 * S, 3 * S), title, font=FONT, fill=(64, 64, 64))
    for s, im in slots.items():
        p.alpha_composite(im, ((8 + 18 * (s % 9)) * S + (48 - im.width) // 2, (18 + 18 * (s // 9)) * S + (48 - im.height) // 2))
    return p


items = {0: item("diamond"), 1: item("golden_apple"), 2: item("netherite_sword"), 45: item("barrier"), 49: item("book")}
targets = {i: LIME if i in (1, 4, 11) else head(i * 5 + i // 9) for i in range(45)} | {47: item("gray_dye"), 48: item("barrier"), 49: CHEST, 51: item("emerald")}
restore = {i: item(n) for i, n in enumerate(("netherite_sword", "netherite_pickaxe", "golden_apple", "ender_pearl", "cooked_beef", "diamond", "iron_ingot"))} | {46: CHEST, 47: item("ender_eye"), 48: item("bundle"), 49: head(0), 51: item("iron_chestplate"), 52: item("name_tag"), 53: item("totem_of_undying")}
W = Image.new("RGBA", (176 * S * 3 + 120, 222 * S + 90), (43, 45, 49, 255)); D = ImageDraw.Draw(W)
for i, (cap, w) in enumerate((("1. 아이템 올리기 (오른쪽 화살표 = 등록)", window("특수지급 - 아이템 올리기", items, False, True)),
                              ("2. 받을 사람 고르기 (화살표 = 페이지)", window("특수지급 - 받을 사람 고르기", targets, False, True)),
                              ("복구 화면 (왼쪽 화살표 = 목록으로)", window("유저 복구 - Alice", restore, True, False)))):
    x = 30 + i * (176 * S + 30); W.alpha_composite(w, (x, 60)); D.text((x, 14), cap, font=FONT, fill="white")
W.convert("RGB").save("admin_preview.png")
