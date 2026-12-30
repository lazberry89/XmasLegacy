"""Checks what the plugin will count on in frost_swordsman.bbmodel. Usage: python check.py"""
import numpy as np

import swordsman_motion as W

d = W.model("frost_swordsman")
anims = {a["name"]: a for a in d["animations"]}
moves = W.moves()
assert set(anims) == set(moves) | {f"aura_{c}_{i}" for c in ("red", "blue", "gold") for i in (1, 2, 3)} | {"aura_frost"}


def gap(a, t, b, u, skip=("scarf", "hair", "coat", "arc", "gather")):
    """How far two moments are apart: the largest shift of a joint in model units."""
    rig = W.BM.Rig("frost_swordsman", 1)
    p, q = W.M.read(d, a, t), W.M.read(d, b, u)
    return max(np.abs(W.at(rig.world(n, p), rig.at[n]) - W.at(rig.world(n, q), rig.at[n])).max() for n in rig.at if not n.startswith(skip))


for name, spec in moves.items():
    assert abs(anims[name]["length"] - W.game(name, spec["length"])) < 1e-6, name
    for bone in anims[name]["animators"].values():  # a client turns the short way
        for ch in ("rotation",):
            k = [[q["data_points"][0][c] for c in "xyz"] for q in bone["keyframes"] if q["channel"] == ch]
            jump = np.abs(np.diff(np.array(k), axis=0)).max() if len(k) > 1 else 0
            if jump > 180: print("  large turn:", name, bone["name"], round(jump))
for a, b in (("attack_1", "attack_2"), ("wave_1", "wave_2"), ("wave_2", "wave_3")): assert gap(a, W.game(a, W.LINK[a]), b, 0) < 0.5, (a, b, gap(a, W.game(a, W.LINK[a]), b, 0))
for n in moves:
    if n not in ("death", "vanish", "idle", "walk"): assert gap(n, anims[n]["length"], "idle", 0) < 0.5, (n, "does not end ready")
for n in W.LOOPS: assert gap(n, 0, n, moves[n]["length"], ()) < 0.5, n
size = lambda n, t, b: W.M.read(d, n, t)[b][2].max()
for n in ("idle", "attack_1", "whirl", "draw"): assert all(size(n, 0.6, f"{k}_{c}") == 0 for k in ("flame", "aura") for c in ("red", "blue", "gold", "frost"))  # the light belongs to the auras
assert size("vanish", 1.5, "body") == size("vanish", 1.5, "sword") == size("vanish", 1.5, "leg_r") == 0 < size("vanish", 1.5, "scarf")
assert size("death", 7.1, "body") == size("death", 7.1, "scarf") == 0 < size("death", 11, "sword")  # all of him goes, the blade stays
him, arms, dead = W.BM.Rig("frost_swordsman", 1), W.BM.Rig("swordsman_grave", 1), W.model("swordsman_grave")
for t in (3.8, 4.5, 5.0, 5.8, 6.4):  # the hands stay on what they hold
    p, q = W.M.read(d, "death", t), W.M.read(dead, "drag", t)
    for i, (bone, off, *_, grip, _) in enumerate(W.HOLDS):
        apart = np.linalg.norm(W.at(him.world(bone, p), him.at[bone] + np.array(off) * W.S.SCALE) - W.at(arms.world(f"hand_{i}", q), arms.at[f"hand_{i}"])) / W.S.SCALE
        assert t < grip or apart < 6, ("lets go", i, bone, t, round(apart, 1))
for t in np.arange(1.65, 4.2, 0.0125):  # he arrives by the hand: it stays whole and on the hilt while the rest of him grows, between the keys as well
    p = W.M.read(d, "arrive", t)
    palm = him.world("hand_r", p)
    big, off = np.linalg.norm(palm[:3, 0]), np.linalg.norm(W.at(palm, him.at["hand_r"]) - W.at(him.world("sword", p), him.at["sword"])) / W.S.SCALE
    assert abs(big - 1) < 0.12 and off < 1.5, ("the hand", round(t, 3), round(big, 2), round(off, 1))
assert size("arrive", 0.9, "body") < 0.05 and size("arrive", 0.9, "leg_r") < 0.02 and size("arrive", 3.4, "foot_l") == 1
for a in anims.values():
    if a["name"].startswith("aura_"): assert a["override"] and all(b["name"].startswith(("flame_", "aura_")) for b in a["animators"].values())
print(len(d["groups"]), "bones,", len(d["elements"]), "cubes")
print({n: round(a["length"] * 20) for n, a in anims.items()})
