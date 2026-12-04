"""Role poster: covers the top (176x125 GUI px) of a 6-row chest. Drawn at 2 texture px per GUI px (352x250),
which is over the 256 px glyph limit, so it is exported as a left and a right half.
Usage: python role_poster.py farmer"""
import sys
from PIL import Image, ImageDraw, ImageFont

ROLES = {
    "farmer": dict(name="농부", accent=(151, 214, 96), line=["얼어붙은 땅에", "다시 씨앗을 심는 사람"],
                   abilities=["수확 추가 획득", "작물 빠른 성장", "밟아도 멀쩡한 밭"], crop=0),
}
W, H = 352, 250
INK, GOLD, PALE = (9, 16, 30), (242, 196, 92), (226, 236, 246)
key = sys.argv[1]
role = ROLES[key]


def font(size):
    return ImageFont.truetype("C:/Windows/Fonts/gulim.ttc", size)


def text(d, xy, s, size, fill, bold=False):
    x, y = xy
    for dx, dy in ((2, 2), (1, 1)) if bold else ((1, 1),):
        d.text((x + dx, y + dy), s, font=font(size), fill=INK)
    d.text((x, y), s, font=font(size), fill=fill)
    if bold:
        d.text((x + 1, y), s, font=font(size), fill=fill)


def bevel(d, box, fill, light, dark):
    x0, y0, x1, y1 = box
    d.rectangle(box, fill=INK)
    d.rectangle((x0 + 2, y0 + 2, x1 - 2, y1 - 2), fill=fill)
    d.rectangle((x0 + 2, y0 + 2, x1 - 2, y0 + 3), fill=light)
    d.rectangle((x0 + 2, y0 + 2, x0 + 3, y1 - 2), fill=light)
    d.rectangle((x0 + 2, y1 - 3, x1 - 2, y1 - 2), fill=dark)
    d.rectangle((x1 - 3, y0 + 2, x1 - 2, y1 - 2), fill=dark)


src = Image.open(f"{key}_source.png").convert("RGB")
cw = round(src.height * W / H)
art = src.crop((role["crop"], 0, role["crop"] + cw, src.height)).resize((W, H), Image.LANCZOS)
DROP = 22  # moves the figure below the X button; the sky above is mirrored
sky = art.crop((0, 0, W, DROP)).transpose(Image.Transpose.FLIP_TOP_BOTTOM)
moved = Image.new("RGB", (W, H))
moved.paste(art, (0, DROP))
moved.paste(sky, (0, 0))
art = moved
# calm the picture behind the text
shade = Image.new("L", (W, 1))
for x in range(W):
    shade.putpixel((x, 0), max(0, min(190, (x - 160) * 6)))
art.paste(Image.new("RGB", (W, H), (11, 32, 46)), (0, 0), shade.resize((W, H)))
d = ImageDraw.Draw(art)
d.fontmode = "1"

# window frame
for i, c in enumerate([(0, 0, 0), (0, 0, 0), (126, 178, 218), (126, 178, 218), (40, 70, 108), (40, 70, 108)]):
    d.rectangle((i, i, W - 1 - i, H - 1 - i), outline=c)

# text block (right side, kept dark in the art)
X = 198
text(d, (X, 36), role["name"], 32, role["accent"], bold=True)
for i, l in enumerate(role["line"]):
    text(d, (X, 78 + i * 16), l, 12, (176, 198, 222))
d.rectangle((X, 116, 334, 117), fill=GOLD)
for i, a in enumerate(role["abilities"]):
    y = 128 + i * 25
    for r in range(4):  # small diamond bullet
        d.line((X + 4 - r, y + 4 + r, X + 4 + r, y + 4 + r), fill=GOLD)
        d.line((X + 4 - r, y + 11 - r, X + 4 + r, y + 11 - r), fill=GOLD)
    text(d, (X + 16, y), a, 16, PALE)

# X button = slot 0 (GUI 8..23, 18..33)
bx, by = 16, 36
bevel(d, (bx, by, bx + 31, by + 31), (178, 40, 44), (238, 108, 104), (104, 18, 28))
X8 = ["XX....XX", "XXX..XXX", ".XXXXXX.", "..XXXX..", "..XXXX..", ".XXXXXX.", "XXX..XXX", "XX....XX"]
for dx, col in ((2, (84, 10, 20)), (0, (255, 244, 238))):
    for j, row in enumerate(X8):
        for i, c in enumerate(row):
            if c == "X":
                px, py = bx + 8 + i * 2, by + 8 + j * 2
                d.rectangle((px + dx, py + dx, px + dx + 1, py + dx + 1), fill=col)

# select button = slots 49..53 (GUI 80..167, 108..123)
box = (160, 214, 335, 247 - 4)
bevel(d, box, (46, 112, 50), (126, 196, 92), (22, 62, 34))
label = "직업 선택하기"
w = d.textlength(label, font=font(16))
text(d, ((box[0] + box[2] - w) // 2, (box[1] + box[3] - 16) // 2 + 1), label, 16, (255, 250, 226), bold=True)

# vanilla window corners
out = art.convert("RGBA")
for x, y in ((0, 0), (1, 0), (0, 1), (1, 1), (2, 0), (3, 0), (0, 2), (0, 3), (2, 1), (3, 1), (1, 2), (1, 3)):
    out.putpixel((x, y), (0, 0, 0, 0))
    out.putpixel((W - 1 - x, y), (0, 0, 0, 0))
out.crop((0, 0, 176, H)).save(f"{key}_poster_left.png")
out.crop((176, 0, 352, H)).save(f"{key}_poster_right.png")
out.save(f"{key}_poster.png")

# preview in a chest window, 4 px per GUI px
S = 4
p = Image.new("RGBA", (200 * S, 246 * S), (30, 31, 36, 255))
pd = ImageDraw.Draw(p)
ox, oy = 12 * S, 12 * S


def r(x0, y0, x1, y1, c):
    pd.rectangle((ox + x0 * S, oy + y0 * S, ox + x1 * S - 1, oy + y1 * S - 1), fill=c)


r(0, 1, 176, 221, (0, 0, 0)); r(1, 0, 175, 222, (0, 0, 0)); r(1, 1, 175, 221, (198, 198, 198)); r(1, 218, 175, 221, (85, 85, 85))
for row in range(4):
    for c in range(9):
        x, y = 7 + c * 18, (139 + row * 18) if row < 3 else 197
        r(x, y, x + 18, y + 18, (255, 255, 255)); r(x, y, x + 17, y + 17, (55, 55, 55)); r(x + 1, y + 1, x + 17, y + 17, (139, 139, 139))
p.alpha_composite(out.resize((W * 2, H * 2), Image.NEAREST), (ox, oy))
p.save(f"{key}_preview.png")
