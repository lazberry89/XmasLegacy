"""Looks at a boss while it is being animated. <folder> is design/mobs/<boss>; its <name>_motion.py brings SCENES, VIEW, CAPTIONS, HERE, FILES, S.SCALE, main, film and frame.
python look.py <folder> [-o <folder for pictures>] <job> ...      bake jobs run first; pictures are named after the scene
  bake:<move,move|all>                          write these animations into the model again
  <scene>[/yaw[/pitch[/zoom]]]=<from>-<to>-<step>    strip_<scene>.png, six frames in a row: how it moves
  still:<yaw,yaw>:<scene>@<t>[:zoom[:height]]   still_<scene>_<t>.png, large and from several sides: how it looks
  reel[:<scene,scene>]                          gifs of these scenes; without names all of them and preview.mp4 with captions"""
import subprocess, sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

FOLDER = Path(sys.argv[1] if len(sys.argv) > 1 else ".").resolve()
sys.path.insert(0, str(FOLDER))
W = __import__(next(FOLDER.glob("*_motion.py")).stem)


def travelled(scene, t):
    """How far the boss has moved by itself, for the camera to follow."""
    for move, a, b in W.SCENES[scene][0]:
        if t <= b - a + 1e-6: break
        t -= b - a
    spec = W.moves()[move]
    return float(W.smooth(spec["travel"], t + a)[0]) * W.S.SCALE if "travel" in spec else 0


def strip(pool, job, out, q=330, cols=6):
    scene, span = job.split("=")
    scene, *cam = scene.split("/")
    yaw, pitch, zoom = [float(c) for c in cam] + [(-30, 9, 2.6)[i] for i in range(len(cam), 3)]
    t0, t1, dt = map(float, span.split("-"))
    times = [round(t, 3) for t in np.arange(t0, t1 + 1e-6, dt)]
    shots = list(pool.map(W.frame, [(scene, t, yaw, (q, q), zoom, (0, 50, -8 + travelled(scene, t)), pitch) for t in times]))
    im = Image.new("RGB", (q * cols, q * -(-len(shots) // cols)))
    for i, p in enumerate(shots):
        ImageDraw.Draw(p).text((6, 4), f"{times[i]:.2f}", fill="white")
        im.paste(p, (i % cols * q, i // cols * q))
    im.save(out / f"strip_{scene}.png")


def still(pool, job, out):
    _, yaws, what, *cam = job.split(":")
    scene, t = what.split("@")
    zoom, high = [float(c) for c in cam] + [(6.2, 52)[i] for i in range(len(cam), 2)]
    shots = list(pool.map(W.frame, [(scene, float(t), float(y), (560, 760), zoom, (0, high, 0)) for y in yaws.split(",")]))
    im = Image.new("RGB", (560 * len(shots), 760))
    for i, p in enumerate(shots): im.paste(p, (i * 560, 0))
    im.save(out / f"still_{scene}_{t}.png")


def reel(pool, scenes):
    movie = None
    if not scenes:
        font = ImageFont.truetype("malgun.ttf", 24)
        movie = subprocess.Popen(["ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", "880x480", "-r", "20", "-i", "-", "-c:v", "libx264", "-pix_fmt", "yuv420p", "-crf", "19", str(W.HERE / "preview.mp4")], stdin=subprocess.PIPE)
    for scene in scenes or W.CAPTIONS:
        f = W.film(pool, scene, **W.VIEW.get(scene, {}))
        f[0].save(W.HERE / f"{scene}.gif", save_all=True, append_images=f[1:], duration=50, loop=0)
        for im in f * (2 if len(f) < 30 else 1) if movie else ():
            im = im.copy()
            ImageDraw.Draw(im).text((18, 438), W.CAPTIONS[scene], font=font, fill=(235, 242, 250))
            movie.stdin.write(im.tobytes())
        print(scene, len(f), "frames", flush=True)
    if movie:
        movie.stdin.close()
        if movie.wait(): sys.exit("ffmpeg failed")


if __name__ == "__main__":
    jobs, out = sys.argv[2:], Path.cwd()
    if not jobs: sys.exit(__doc__)
    if jobs[0] == "-o": out, jobs = Path(jobs[1]), jobs[2:]
    bakes = [j[5:] for j in jobs if j.startswith("bake:")]
    if bakes:
        with ProcessPoolExecutor() as pool:
            for b in bakes: W.main(pool, None if b == "all" else b.split(","))
        W.FILES.clear()
    with ProcessPoolExecutor() as pool:  # a new pool: the old one has the old models in its memory
        for j in jobs:
            if j.startswith("bake:"): continue
            if j.startswith("still:"): still(pool, j, out)
            elif j.startswith("reel"): reel(pool, [s for s in j[5:].split(",") if s])
            else: strip(pool, j, out)
