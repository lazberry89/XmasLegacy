"""Slow and fast versions of the blows, so that nobody can count them: attack_slow, attack_fast, slam_slow, slam_fast.
BetterModel's own speed setting only knows whole ticks per key, and with a key every tick 1.25 does nothing at all."""
import json, sys, uuid

PACES = {"slow": 0.8, "fast": 1.25}  # as in FrozenFight
MOVES = ("attack", "slam")


def at(keys, t, rotation):
    """The value of one channel at time t, linear between its keys."""
    if t <= keys[0][0]: return keys[0][1]
    for (t0, a), (t1, b) in zip(keys, keys[1:]):
        if t > t1: continue
        u = (t - t0) / (t1 - t0)
        way = [y - x for x, y in zip(a, b)]
        if rotation:
            way = [(d + 180) % 360 - 180 for d in way]
            if max(map(abs, way)) > 60: return a if u < 0.5 else b  # the same pose written with other angles
        return [x + d * u for x, d in zip(a, way)]
    return keys[-1][1]


def paced(animation, name, pace):
    ticks = int(animation["length"] * 20 / pace + 0.5)  # Math.round
    ids = lambda *what: str(uuid.uuid5(uuid.NAMESPACE_URL, "/".join(map(str, (animation["uuid"], name, *what)))))
    out = {**animation, "uuid": ids(), "name": f"{animation['name']}_{name}", "length": ticks / 20, "animators": {}}
    for bone, animator in animation["animators"].items():
        channels = {}
        for k in animator["keyframes"]:
            p = k["data_points"][0]
            channels.setdefault(k["channel"], []).append((k["time"], [float(p[c]) for c in "xyz"]))
        frames = []
        for channel, keys in channels.items():
            keys.sort(key=lambda k: k[0])
            for i in range(ticks + 1) if len(keys) > 1 else (0,):
                v = at(keys, i / 20 * pace, channel == "rotation")
                frames.append({"channel": channel, "data_points": [{c: round(x, 3) for c, x in zip("xyz", v)}], "uuid": ids(bone, channel, i), "time": i / 20, "color": -1, "interpolation": "linear"})
        out["animators"][bone] = {**animator, "keyframes": frames}
    return out


def add(path):
    with open(path, encoding="utf-8") as f: model = json.load(f)
    drawn = [a for a in model["animations"] if not a["name"].endswith(tuple("_" + p for p in PACES))]
    model["animations"] = drawn + [paced(a, n, p) for a in drawn if a["name"] in MOVES for n, p in PACES.items()]
    with open(path, "w", encoding="utf-8") as f: json.dump(model, f, separators=(",", ":"))


if __name__ == "__main__":
    for path in sys.argv[1:] or ("frozen_boss.bbmodel", "frozen_boss_ice.bbmodel"): add(path)
