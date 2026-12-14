"""도감 배경: 27칸 상자 창의 위쪽(도감 칸 + 아래 인벤토리로 넘어가는 연결부, 176x84)을 덮는 Oraxen 글리프 5장.
각 슬롯에 등록할 아이템의 실루엣을 그려 두고, 등록하면 플러그인이 실제 아이템을 그 칸에 올려 실루엣을 가린다.
좌표는 바닐라 3줄 상자와 같다:
  도감 칸       테두리 x=7+18c, y=17+18r (r=0..2)
  "인벤토리" 글자 x=8, y=74~80
  플레이어 칸   테두리 y=84부터 -> 여기부터는 덮지 않고 바닐라 창이 그대로 보인다
y=71~83 은 바탕색 판 -> 선반 -> 바닐라 회색으로 단계적으로 바뀌는 연결부.
마지막 열(x=175)은 투명: 아래 깔린 바닐라 창의 검은 테두리가 그대로 보인다.
items/ 의 png는 서버 plugins/Oraxen/pack/textures/item/customcrops/crop/*, sunflower_bread 에서 복사한 원본.
바닐라 아이템 실루엣은 설치된 마인크래프트 jar에서 읽는다.
슬롯 순서는 플러그인 CatalogDefaults.java와 같아야 한다."""
import io
import os
import zipfile
from pathlib import Path
from PIL import Image

HERE = Path(__file__).parent
OUT_DIR = HERE.parent.parent / "XmasResourcePack/oraxen/pack/textures/xmaslegacy"
JAR = zipfile.ZipFile(Path(os.environ["APPDATA"]) / ".minecraft/versions/1.21.11/1.21.11.jar")
W, H = 176, 84
VANILLA_H = 168  # 3줄 상자 창 전체 높이 (미리보기용)
GRAY, SHADOW = (198, 198, 198), (85, 85, 85)

CROPS = ["cabbage", "chinese_cabbage", "corn", "pineapple", "eggplant", "hop",
         "garlic", "tomato", "pepper", "grape", "pitaya"]


def rows(first, second, special):
    """1줄(0~8), 2줄(9~17), 3줄 가운데 3칸(21~23)."""
    return ({i: (n, "normal") for i, n in enumerate(first.split())}
            | {9 + i: (n, "gold") for i, n in enumerate(second.split())}
            | {21 + i: (n, "special") for i, n in enumerate(special.split())})


# slots: 슬롯 번호 -> (아이템 id, 칸 종류). 칸 종류 색: (테두리 어두운쪽, 테두리 밝은쪽, 칸 안쪽, 실루엣)
# bg/plank/grass: 바탕, 선반, 선반 위아래 장식의 (기본, 밝은, 어두운) 색. 제목 글자가 #404040이라 바탕은 밝아야 한다.
THEMES = {
    "farm": dict(
        slots={i: (c, "normal") for i, c in enumerate(CROPS)}                        # 0~10  일반 작물
              | {11 + i: (c + "_golden_star", "gold") for i, c in enumerate(CROPS)}  # 11~21 골드스타
              | {23: ("golden_tomato", "special"), 24: ("redpacket", "special"),
                 25: ("sunflower_bread", "special")},                                # 23~25 특수
        bg=((226, 208, 164), (214, 194, 148)),
        plank=((150, 104, 60), (178, 128, 78), (112, 74, 40)),
        grass=((92, 160, 70), (134, 196, 92), (54, 110, 46)),
        normal=((110, 84, 48), (250, 240, 214), (196, 172, 124), (124, 98, 62)),
        gold=((150, 106, 20), (255, 240, 170), (226, 190, 96), (160, 112, 26)),
        special=((70, 112, 52), (226, 246, 200), (160, 196, 124), (82, 122, 60)),
    ),
    "fish": dict(
        slots=rows("cod cooked_cod salmon cooked_salmon tropical_fish pufferfish kelp dried_kelp seagrass",
                   "sea_pickle lily_pad ink_sac glow_ink_sac prismarine_shard prismarine_crystals turtle_scute turtle_egg nautilus_shell",
                   "name_tag saddle heart_of_the_sea"),
        bg=((184, 216, 230), (168, 203, 220)),
        plank=((62, 124, 166), (110, 172, 206), (36, 82, 122)),
        grass=((226, 244, 250), (255, 255, 255), (148, 200, 222)),
        hang=((58, 140, 112), (34, 100, 84)),
        normal=((62, 108, 136), (228, 244, 250), (140, 184, 204), (70, 114, 142)),
        gold=((34, 100, 104), (204, 244, 236), (112, 182, 178), (44, 108, 110)),
        special=((140, 108, 52), (255, 244, 206), (226, 204, 148), (150, 116, 58)),
    ),
    "mine": dict(
        slots=rows("coal raw_copper copper_ingot raw_iron iron_nugget iron_ingot raw_gold gold_nugget gold_ingot",
                   "flint clay_ball redstone lapis_lazuli quartz glowstone_dust amethyst_shard emerald diamond",
                   "echo_shard netherite_scrap netherite_ingot"),
        bg=((190, 188, 192), (176, 174, 180)),
        plank=((96, 96, 104), (130, 130, 138), (60, 60, 68)),
        grass=((112, 112, 120), (150, 150, 158), (78, 78, 86)),
        normal=((78, 78, 86), (226, 226, 232), (152, 152, 160), (88, 88, 96)),
        gold=((46, 104, 124), (210, 244, 250), (134, 186, 200), (56, 110, 130)),
        special=((74, 46, 92), (226, 206, 240), (160, 132, 180), (84, 56, 104)),
    ),
    "hunt": dict(
        slots=rows("rotten_flesh bone arrow string spider_eye gunpowder slime_ball feather leather",
                   "rabbit_hide rabbit_foot armadillo_scute phantom_membrane ender_pearl magma_cream blaze_rod breeze_rod ghast_tear",
                   "wither_skeleton_skull shulker_shell nether_star"),
        bg=((218, 194, 176), (205, 179, 160)),
        plank=((112, 60, 46), (148, 86, 66), (74, 36, 30)),
        grass=((150, 44, 40), (190, 74, 62), (104, 26, 28)),
        normal=((100, 70, 56), (244, 228, 214), (184, 152, 132), (110, 80, 66)),
        gold=((116, 36, 34), (246, 206, 194), (200, 130, 116), (124, 46, 42)),
        special=((50, 44, 56), (206, 200, 214), (134, 126, 144), (60, 54, 68)),
    ),
    "xmas": dict(
        slots={},  # 내용 미정. 정해지면 채우고 다시 실행
        bg=((238, 230, 218), (226, 215, 200)),
        plank=((176, 44, 48), (214, 82, 80), (124, 26, 34)),
        grass=((244, 250, 255), (255, 255, 255), (206, 224, 238)),
        normal=((130, 40, 42), (255, 236, 230), (220, 160, 150), (146, 58, 58)),
        gold=((34, 88, 54), (218, 244, 220), (140, 188, 146), (46, 100, 64)),
        special=((160, 116, 28), (255, 246, 196), (240, 208, 116), (170, 124, 36)),
    ),
}


def mix(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def silhouette(item):
    """16x16 알파: items/의 커스텀 텍스처 -> 바닐라 item -> 바닐라 block 순서로 찾는다."""
    custom = HERE / "items" / f"{item}.png"
    if custom.exists():
        return Image.open(custom).convert("RGBA")
    if item == "wither_skeleton_skull":  # 3D 모델이라 아이템 텍스처가 없다: 인벤토리에 보이는 비스듬한 머리 모양
        skull = Image.new("RGBA", (16, 16))
        for y, (x0, x1) in enumerate([(6, 9), (4, 11), (2, 13), (2, 13), (2, 13), (2, 13), (2, 13), (2, 13), (4, 11), (6, 9)]):
            for x in range(x0, x1 + 1): skull.putpixel((x, y + 3), (0, 0, 0, 255))
        return skull
    names = JAR.namelist()
    for path in (f"item/{item}", f"item/{item}_00", f"block/{item}"):
        path = f"assets/minecraft/textures/{path}.png"
        if path in names:
            return Image.open(io.BytesIO(JAR.read(path))).convert("RGBA").crop((0, 0, 16, 16))  # 애니메이션은 첫 장만
    raise FileNotFoundError(item)


def draw(name, t):
    bg, bg_dot = t["bg"]
    plank, plank_hi, plank_lo = t["plank"]
    grass, grass_hi, grass_lo = t["grass"]
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))

    # 테두리: 강화창 첫 프레임에서 그대로 가져옴 (바닐라와 같은 테두리라 아래 바닐라 창과 이어짐)
    forge = Image.open(OUT_DIR / "enchant_forge.png").convert("RGBA").crop((0, 0, W, 71))  # 첫 프레임만
    img.paste(forge, (0, 0))
    for y in range(71, H):  # 프레임 높이(71) 아래는 마지막 줄 테두리를 그대로 늘림
        img.paste(forge.crop((0, 70, W, 71)), (0, y))
    px = img.load()

    def put(x, y, c):
        if 0 <= x < W - 1 and 0 <= y < H: px[x, y] = (*c, 255)

    def sprite(x0, y0, art, colors):
        for dy, line in enumerate(art):
            for dx, ch in enumerate(line):
                if ch != ".": put(x0 + dx, y0 + dy, colors[ch])

    # 안쪽 바탕: y=3~70 바탕색, 71~83 연결부
    for y in range(3, H):
        for x in range(3, 173):
            put(x, y, bg_dot if (x * 7 + y * 13) % 23 == 0 else bg)

    # 제목 글자(y=6~12) 아래, 도감 칸(y=17) 바로 위의 선반(y=14~16). 위로 솟는 장식은 x=120부터(제목 글자를 피함)
    for x in range(3, 173):
        put(x, 14, plank_hi); put(x, 15, plank); put(x, 16, plank_lo)
        if x % 29 == 0: put(x, 15, plank_lo)
        put(x, 13, grass if x % 3 else grass_lo)
        if x >= 120 and x % 5 == 1: put(x, 12, grass_hi)

    # 오른쪽 위 장식(y=4~12)
    if name == "farm":
        for sx in (150, 158, 166):
            for dy in range(4): put(sx, 12 - dy, grass_lo)
            put(sx - 1, 9, grass); put(sx - 2, 8, grass_hi); put(sx - 1, 8, grass_hi)
            put(sx + 1, 10, grass); put(sx + 2, 9, grass_hi); put(sx + 1, 9, grass_hi)
    elif name == "fish":
        colors = {"a": (236, 140, 70), "b": (255, 190, 120), "k": (40, 40, 50), "o": (255, 255, 255)}
        sprite(150, 5, ["..aaa..a", ".abbbaaa", "akbbbba.", ".abbbaaa", "..aaa..a"], colors)
        for x, y in ((146, 6), (143, 9), (147, 10), (163, 5), (167, 8)): put(x, y, grass_hi)
    elif name == "mine":
        for x0, c in ((145, (96, 210, 222)), (154, (96, 200, 120)), (163, (176, 124, 214))):
            sprite(x0, 5, ["..h..", ".hcd.", ".hcd.", "hccdd", "hccdd", "hccdd", "hccdd", ".ccd."],
                   {"h": mix(c, (255, 255, 255), .55), "c": c, "d": mix(c, (0, 0, 0), .35)})
    elif name == "hunt":
        colors = {"w": (240, 234, 220), "s": (190, 178, 160), "k": (52, 40, 40)}
        sprite(152, 4, [".wwwwww.", "wwwwwwws", "wkkwwkks", "wkkwwkks", "wwwkwwws", ".wwwwws.", ".wkwkws."], colors)
        for x0 in (141, 163):
            sprite(x0, 7, ["w.....w", "wwwwwww", "w.....s"], colors)
    elif name == "xmas":
        colors = {"y": (250, 206, 70), "g": (46, 118, 66), "l": (84, 160, 92), "r": (206, 52, 54), "b": (112, 74, 46)}
        for x0 in (143, 160):
            sprite(x0, 4, ["....y....", "....g....", "...lgg...", "..lgrgg..", "...lgg...", "..lrggg..", ".lgggrgg.", "....b....", "....b...."], colors)
        for x, y in ((137, 6), (140, 10), (155, 5), (156, 9), (139, 4)): put(x, y, (255, 255, 255))

    # 연결부: 도감 칸 아래 선반(y=71~72) + 바탕색이 회색으로 4단계로 바뀜(y=73~83)
    steps = [(73, 0.25), (76, 0.5), (79, 0.75), (82, 1.0)]  # (시작 y, 회색 비율)
    for y in range(73, H):
        ratio = max(s for y0, s in steps if y >= y0)
        for x in range(3, 173): put(x, y, mix(bg, GRAY, ratio))
    for x in range(3, 173):
        put(x, 71, plank_hi); put(x, 72, plank_lo)
        if x % 29 == 0: put(x, 71, plank)
    # 선반 아래로 늘어진 장식. "인벤토리" 글자 자리(x<64)는 피함
    if name == "xmas":  # 꼬마전구
        bulbs = [(214, 60, 58), (250, 206, 70), (70, 150, 84), (84, 150, 214)]
        for x in range(66, 172):
            sag = (0, 1, 1, 2, 2, 2, 1, 1)[x % 8]
            put(x, 73 + sag, (70, 84, 70))
            if x % 8 == 4:
                for dx, dy in ((0, 1), (0, 2), (1, 1), (1, 2)): put(x + dx, 73 + sag + dy, bulbs[x // 8 % 4])
    else:
        hang, hang_lo = t.get("hang", (grass, grass_lo))
        for x in range(64, 172):
            n = (x * 37) % 11
            if n < 3:
                for dy in range(n + 1): put(x, 73 + dy, hang if dy < n else hang_lo)

    for i, (item, kind) in t["slots"].items():   # 빈 번호는 칸을 그리지 않음
        x0, y0 = 7 + 18 * (i % 9), 17 + 18 * (i // 9)
        dark, light, fill, sil = t[kind]
        for y in range(y0, y0 + 18):
            for x in range(x0, x0 + 18): put(x, y, fill)
        for k in range(17):
            put(x0 + k, y0, dark); put(x0, y0 + k, dark)
            put(x0 + 1 + k, y0 + 17, light); put(x0 + 17, y0 + 1 + k, light)
        tex = silhouette(item)
        for ty in range(16):
            for tx in range(16):
                if tex.getpixel((tx, ty))[3] > 0: put(x0 + 1 + tx, y0 + 1 + ty, sil)
    return img


def preview(img):
    """바닐라 3줄 상자 창을 흉내 내 그리고 그 위에 글리프를 얹음. 진한 선은 제목/"인벤토리" 글자 자리."""
    prev = Image.new("RGBA", (W, VANILLA_H), (*GRAY, 255))
    vp = prev.load()
    for y in range(VANILLA_H):
        vp[0, y] = vp[175, y] = (0, 0, 0, 255); vp[1, y] = vp[2, y] = (255, 255, 255, 255)
        vp[173, y] = vp[174, y] = (*SHADOW, 255)
    for x in range(W):
        vp[x, VANILLA_H - 1] = (0, 0, 0, 255); vp[x, VANILLA_H - 2] = vp[x, VANILLA_H - 3] = (*SHADOW, 255)
    def vslot(x0, y0):
        for y in range(y0, y0 + 18):
            for x in range(x0, x0 + 18): vp[x, y] = (139, 139, 139, 255)
        for k in range(17):
            vp[x0 + k, y0] = vp[x0, y0 + k] = (55, 55, 55, 255)
            vp[x0 + 1 + k, y0 + 17] = vp[x0 + 17, y0 + 1 + k] = (255, 255, 255, 255)
    for r in range(3):
        for c in range(9): vslot(7 + 18 * c, 84 + 18 * r)
    for c in range(9): vslot(7 + 18 * c, 142)
    prev.paste(img, (0, 0), img)
    for x in range(8, 48): vp[x, 9] = vp[x, 77] = (64, 64, 64, 255)
    return prev.resize((W * 4, VANILLA_H * 4), Image.NEAREST)


if __name__ == "__main__":
    for name, theme in THEMES.items():
        art = draw(name, theme)
        art.save(OUT_DIR / f"catalog_{name}.png")
        preview(art).save(HERE / f"catalog_{name}_preview.png")
        print("saved", name)
