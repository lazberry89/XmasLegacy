"""Minecraft's own sounds as the client plays them, read from this computer's game files."""
import json, os, random, subprocess
from functools import lru_cache
from pathlib import Path
import numpy as np
R = 44100
A = Path(os.environ["APPDATA"]) / ".minecraft/assets"
OBJECTS = json.loads((A / "indexes/29.json").read_text())["objects"]       # 1.21.11
def file(name): h = OBJECTS["minecraft/" + name]["hash"]; return A / "objects" / h[:2] / h
EVENTS = json.loads(file("sounds.json").read_text(encoding="utf-8"))

@lru_cache(None)
def decode(name):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", str(file(f"sounds/{name}.ogg")), "-ac", "1", "-ar", str(R), "-f", "f32le", "-"], capture_output=True, check=True).stdout
    return np.frombuffer(raw, "<f4").astype(float)

def variants(event):
    return [x if isinstance(x, dict) else {"name": x} for x in EVENTS[event]["sounds"]]

def play(event, volume, pitch, pick=random):
    """What a player next to it hears: over 1 a volume only carries further, and pitch is speed, held within 0.5 to 2."""
    v = pick.choice(variants(event)); x = decode(v["name"].removeprefix("minecraft:"))
    speed = min(2, max(0.5, pitch * v.get("pitch", 1)))
    return np.interp(np.arange(0, len(x), speed), np.arange(len(x)), x) * min(1, volume * v.get("volume", 1))
