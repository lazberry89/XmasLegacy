"""frozen_boss_preview.png: on guard from the front and the back, ready to fight, and the face. Usage: python boss_shot.py"""
from PIL import Image

import boss_motion as BM

if __name__ == "__main__":
    size = (620, 820)
    shots = [BM.frame(j) for j in (("guard", 0, -22, size, 5.4, (0, 58, -4)), ("guard", 0, 200, size, 5.4, (0, 58, 0)), ("idle", 0, 35, size, 5.4, (0, 58, -8)), ("guard", 0, -14, size, 13, (0, 92, 0)))]
    im = Image.new("RGB", (size[0] * len(shots), size[1]))
    for i, s in enumerate(shots): im.paste(s, (i * size[0], 0))
    im.save(BM.HERE / "frozen_boss_preview.png")
