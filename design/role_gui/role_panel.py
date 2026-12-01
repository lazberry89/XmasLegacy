"""Text-first role panel for the top (176x125 GUI px) of a 6-row chest. 2 texture px per GUI px (352x250), exported as
left/right halves because a glyph may be 256 px at most. Everything clickable sits exactly on the slot grid.
Usage: python role_panel.py farmer"""
import sys
from PIL import Image, ImageDraw, ImageFont

from role_icons import *

WHEAT = ["......w.w.......", ".....wewew......", "..w..wwwww..w...", ".wew..wWw..wew..", ".wwww.wWw.wwww..", "..wWww.W.wwWw...",
         "...wWw.W.wWw....", "..w..wWWWw..w...", "..ww..wWw..ww...", "...wW..W..Ww....", "....wW.W.Ww.....", ".....wWWWw......",
         "......gGg.......", ".......G........", ".......G........", "................"]
SPROUT = ["................", "..ggg...........", ".gggggg....ggg..", ".gGgggGg..ggggg.", "..gGGggG.gggGgg.", "...gggGGgGgGGg..",
          ".......GgGggg...", "........GG......", "........GG......", "........GG......", "....bbbbGGbbbb..", "..bbBbbbbbbBbbb.",
          ".bBbbbbBbbbbbbBb", ".bbbbBbbbbBbbbbb", "..BBbbbbBbbbBBb.", "................"]
BOOT = ["................", "....hhhhhh......", "....hbbbbh......", "....hbbbbh......", "....hbbbbh......", "....hbbbbh......",
        "....hbbbbhh.....", "....hbbbbbhhh...", "....hbbbbbbbbh..", "....hbbbbbbbbh..", "....BBBBBBBBBB..", "................",
        ".gg.gg.gg.gg.gg.", ".bbbbbbbbbbbbbb.", ".bBbbBbbBbbBbbB.", "................"]
HOE = ["................", "....ssssss......", "...sSSSSSSsh....", "...S......hh....", ".........hhW....", "........hh......",
       ".......hh.......", "......hh........", ".....hh.........", "....hh..........", "...hh...........", "..hh............",
       "................"]

ROLES = {
    "farmer": dict(name="농부", accent=(143, 208, 90), icon=HOE, line="얼어붙은 땅에 다시 씨앗을 심는 사람", abilities=[
        (WHEAT, "풍성한 수확", "작물과 경험치를 더 얻습니다"),
        (SPROUT, "빠른 성장", "심은 작물이 가끔 더 빨리 자랍니다"),
        (BOOT, "조심스러운 발걸음", "밭을 밟아도 망가지지 않습니다")]),
    "miner": dict(name="광부", accent=(200, 208, 218), icon=PICKAXE, line="얼음 아래 묻힌 빛을 찾는 사람", abilities=[
        (STONE, "덤으로 얻는 돌", "광물을 캐면 돌이 더 나옵니다"),
        (GEM, "귀한 광물의 경험", "귀한 광물일수록 경험치가 많습니다"),
        (GLOW_ORE, "광맥 탐지", "가끔 주변 광물이 빛나 보입니다")]),
    "fisherman": dict(name="어부", accent=(111, 200, 240), icon=ROD, line="깨진 얼음 사이에서 기다리는 사람", abilities=[
        (COOKED_FISH, "갓 구운 생선", "낚은 생선이 가끔 구워져 나옵니다"),
        (COIN, "바다의 벌이", "쓰레기는 돈으로, 보물은 바로 팝니다"),
        (BOBBER, "입질 알림", "입질이 오면 찌가 빛납니다")]),
    "hunter": dict(name="사냥꾼", accent=(236, 120, 112), icon=SWORD, line="눈보라 속 짐승과 맞서는 사람", abilities=[
        (CRIT, "급소 공략", "몹을 때리면 30% 확률로 추가 피해"),
        (BAG, "사냥 보수", "몬스터를 잡으면 돈을 받습니다"),
        (SKULL, "강적의 경험", "강한 몬스터일수록 보상이 큽니다")]),
    "blacksmith": dict(name="대장장이", accent=(239, 166, 70), icon=ANVIL, line="꺼져 가는 불씨를 지키는 사람", abilities=[
        (HAMMER, "이동식 대장간", "전용 도구로 어디서든 강화합니다"),
        (STAR, "숙련된 손길", "강화할 때 경험치를 얻습니다"),
        (ESSENCE, "정수 추출", "10% 확률로 강화 정수를 얻습니다")]),
}
W, H = 352, 250
BG, ROW, EDGE = (24, 32, 44), (33, 43, 58), (58, 74, 96)
WHITE, MUTED, FAINT = (240, 244, 248), (164, 180, 198), (118, 134, 154)
key = sys.argv[1]
role = ROLES[key]


def font(size, weight):
    f = ImageFont.truetype("C:/Windows/Fonts/NotoSansKR-VF.ttf", size)  # OFL
    f.set_variation_by_axes([weight])
    return f


def icon(img, art, gx, gy):
    """16x16 GUI px icon at GUI coordinates."""
    d = ImageDraw.Draw(img)
    for j, line in enumerate(art):
        for i, c in enumerate(line):
            if c in PAL:
                x, y = (gx + i) * 2, (gy + j) * 2
                d.rectangle((x, y, x + 1, y + 1), fill="#" + PAL[c])


img = Image.new("RGB", (W, H), BG)
d = ImageDraw.Draw(img)
for i, c in enumerate([(0, 0, 0)] * 2 + [EDGE] * 2):
    d.rectangle((i, i, W - 1 - i, H - 1 - i), outline=c)

# header: icon and name centered as one block, tagline below
f = font(24, 800)
w = d.textlength(role["name"], font=f)
x0 = (W - (32 + 6 + w)) / 2
icon(img, role["icon"], round(x0 / 2), 6)
d.text((x0 + 38, 25), role["name"], font=f, fill=role["accent"], anchor="lm")
d.text((W / 2, 51), role["line"], font=font(13, 500), fill=MUTED, anchor="mm")

# abilities: nothing to click here, so free of the slot grid
for n, (art, title, desc) in enumerate(role["abilities"]):
    top = 32 + n * 18
    d.rounded_rectangle((32, top * 2, W - 33, top * 2 + 31), 4, fill=ROW)
    icon(img, art, 20, top)
    d.text((80, top * 2 + 9), title, font=font(14, 700), fill=WHITE, anchor="lm")
    d.text((80, top * 2 + 24), desc, font=font(12, 500), fill=MUTED, anchor="lm")

# button: slots 39..41 (row 4, columns 3..5) = GUI 61..114 (slot borders included), 90..105, exactly centered
box = (122, 180, 229, 211)
d.rounded_rectangle(box, 5, fill=tuple(c * 7 // 10 for c in role["accent"]))
d.rounded_rectangle((box[0], box[1], box[2], box[3] - 3), 5, fill=role["accent"])
d.text((W / 2, 194), "직업 선택하기", font=font(15, 800), fill=(20, 26, 34), anchor="mm")
# arrows: slots 38 and 42 (either side of the button), drawn a little narrower than the slot to leave a gap
for x, way in ((88, -1), (236, 1)):
    d.rounded_rectangle((x, 180, x + 27, 211), 5, fill=EDGE)
    d.rounded_rectangle((x, 180, x + 27, 208), 5, fill=(80, 100, 128))
    for i in range(8):  # triangle in 2 px steps
        h = i + 1
        px = x + (6 + 2 * i if way < 0 else 20 - 2 * i)
        d.rectangle((px, 194 - h, px + 1, 193 + h), fill=WHITE)

# which of the five jobs this is
order = ["farmer", "miner", "fisherman", "hunter", "blacksmith"]
for i, k in enumerate(order):
    x = W // 2 - (len(order) * 14 - 8) // 2 + i * 14
    d.rectangle((x, 219, x + 5, 224), fill=role["accent"] if k == key else EDGE)
d.text((W / 2, 235), "한번 정한 직업은 바꾸기 어렵습니다", font=font(12, 500), fill=FAINT, anchor="mm")

out = img.convert("RGBA")
for x, y in ((0, 0), (1, 0), (0, 1), (1, 1), (2, 0), (3, 0), (0, 2), (0, 3), (2, 1), (3, 1), (1, 2), (1, 3)):
    out.putpixel((x, y), (0, 0, 0, 0))
    out.putpixel((W - 1 - x, y), (0, 0, 0, 0))
out.crop((0, 0, 176, H)).save(f"{key}_panel_left.png")
out.crop((176, 0, 352, H)).save(f"{key}_panel_right.png")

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
p.save(f"{key}_panel_preview.png")
