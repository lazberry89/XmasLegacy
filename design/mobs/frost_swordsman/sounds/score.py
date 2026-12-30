"""The swordsman's sounds, all Minecraft's own: python score.py puts them under ../preview.mp4 -> preview_sound.mp4.
A cue is (tick of the move, event, volume, pitch), as playSound takes them. Under 1 a volume makes it quieter, over 1 only carries it further."""
import random, subprocess, sys
import numpy as np
from vanilla import R, play

def late(ticks, cues): return [(t + ticks, *c) for t, *c in cues]
def cut(t, pitch=0.7, frost=False):
    return [(t, "entity.player.attack.sweep", 2, pitch), (t, "item.spear.attack", 0.8, pitch + 0.2)] + ([(t, "block.glass.break", 0.3, 1.6)] if frost else [])

ATTACK = {n: lambda frost=False, n=n: cut((10, 8)[n], (0.7, 0.85)[n], frost) + [((12, 11)[n], "block.snow.step", 2, 0.7), (1, "item.armor.equip_chain", 0.6, 0.8)] for n in (0, 1)}
def turned(frost=False):                                                     # from the blow of the whirl on
    return cut(0, 0.5, frost) + [(0, "entity.breeze.wind_burst", 2, 0.6), (0, "item.firecharge.use" if not frost else "block.respawn_anchor.deplete", 0.6, 0.6), (0, "item.trident.riptide_2", 0.7, 1.1),
                                 (10, "item.mace.smash_ground", 0.6, 0.8), (11, "item.armor.equip_netherite", 1, 0.7)]
def whirl(frost=False):
    return [(0, "item.armor.equip_chain", 1, 0.7), (4, "item.firecharge.use" if not frost else "block.respawn_anchor.deplete", 0.5, 0.5), (0, "entity.warden.sonic_charge", 0.55, 1.03)] + late(29, turned(frost))
def wave(step):
    at, pitch = (11, 7, 10)[step], (1, 1.15, 0.75)[step]
    return ([(0, "entity.breeze.inhale", 2, 1.4)] if step != 1 else []) + [(at, "entity.breeze.shoot", 2, pitch), (at, "item.trident.throw", 0.9, pitch + 0.2), (at, "block.amethyst_cluster.break", 2, pitch + 0.4)] + cut(at, pitch - 0.2)[:1] \
        + ([(at + 1, "item.trident.hit_ground", 0.8, 0.6)] if step == 2 else [])
def draw(frost=False):
    return [(4, "item.armor.equip_chain", 1, 0.8), (8, "item.spear.use", 1, 0.8), (15, "item.shield.block", 0.35, 2), (20, "item.armor.equip_netherite", 0.8, 0.6),
            (20, "block.bell.use", 0.045, 2) if not frost else (20, "block.glass.break", 0.4, 0.7), (17, "entity.breeze.inhale", 1, 1.3)] + cut(28, 0.5, frost) \
        + [(28, "item.trident.riptide_3", 1, 1.4), (28, "entity.breeze.wind_burst", 1.6, 1.2), (36, "block.snow.break", 2, 0.6), (37, "item.armor.equip_chain", 0.8, 0.7)]

ARRIVE = [(0, "entity.breeze.inhale", 2, 1.2), (4, "item.trident.riptide_1", 0.5, 1.3),
          (12, "item.trident.hit_ground", 2, 0.5), (12, "item.mace.smash_ground_heavy", 1, 0.8), (12, "block.anvil.land", 2, 1.3), (12, "entity.breeze.wind_burst", 0.7, 0.6), (13, "block.glass.break", 0.4, 0.6),
          (22, "entity.illusioner.prepare_mirror", 1, 0.8), (22, "entity.warden.heartbeat", 0.6, 0.8), (42, "entity.warden.heartbeat", 0.8, 0.9), (30, "block.respawn_anchor.deplete", 0.5, 0.8),
          (34, "item.armor.equip_chain", 0.8, 0.7), (44, "item.armor.equip_leather", 1, 0.7), (54, "item.armor.equip_netherite", 1, 0.8),
          (66, "item.firecharge.use", 0.6, 0.5), (67, "entity.warden.sonic_charge", 0.55, 1), (70, "item.spear.use", 1, 0.7), (71, "item.trident.hit_ground", 0.6, 1.3),
          (78, "entity.iron_golem.step", 2, 0.6), (78, "block.snow.break", 2, 0.5), (78, "item.armor.equip_netherite", 1, 0.7)] + late(97, turned())
CHANGE = [(3, "item.armor.equip_chain", 1, 0.6), (16, "item.trident.hit_ground", 2, 0.5), (16, "block.anvil.land", 0.5, 0.8), (23, "block.heavy_core.place", 1, 0.6), (23, "item.armor.equip_netherite", 1, 0.6)] \
    + [(t, "entity.player.breath", 2, 0.6 + 0.03 * i) for i, t in enumerate((35, 48, 62, 78, 97))] + [(t, "entity.warden.heartbeat", v, 0.7 + v / 4) for t, v in ((30, 0.3), (52, 0.4), (72, 0.55), (88, 0.7), (102, 0.9))] \
    + [(85, "entity.warden.sonic_charge", 1, 1), (112, "item.spear.use", 1, 0.8), (114, "block.glass.break", 1, 0.5), (114, "entity.breeze.wind_burst", 3, 0.5), (114, "item.mace.smash_ground_heavy", 1, 0.7),
       (124, "block.respawn_anchor.deplete", 1, 0.6), (138, "block.beacon.power_select", 0.4, 1.3)]
VANISH = [(4, "item.armor.equip_leather", 1, 1.2), (6, "entity.illusioner.mirror_move", 0.8, 0.6), (10, "entity.breeze.wind_burst", 1, 0.8)] + [(t, "entity.phantom.flap", 2, 0.8) for t in (18, 32, 46)] \
    + [(24, "entity.warden.heartbeat", 0.4, 0.8), (40, "entity.warden.heartbeat", 0.7, 0.9)]
AMBUSH = [(0, "entity.illusioner.mirror_move", 0.7, 1.4), (0, "entity.breeze.wind_burst", 0.8, 1.3), (1, "item.armor.equip_chain", 1, 1)] + cut(12, 0.6, True) + [(12, "item.trident.throw", 1, 0.9), (15, "block.snow.break", 2, 0.6)]
DEFLECT = [(2, "item.shield.block", 0.7, 1.7), (2, "entity.breeze.deflect", 1, 1.2), (2, "block.anvil.land", 0.5, 1.9)]
DEATH = [(1, "item.armor.equip_chain", 1, 0.6), (5, "entity.player.breath", 2, 0.6), (20, "item.trident.hit_ground", 2, 0.5), (20, "block.anvil.land", 0.5, 0.8), (27, "block.heavy_core.place", 1, 0.6),
         (28, "block.beacon.activate", 2, 0.6), (28, "entity.evoker.prepare_summon", 0.6, 0.5)] \
    + [(t, "block.bone_block.break", 1, 0.6 + 0.07 * i) for i, t in enumerate(range(43, 60, 2))] + [(t, "block.soul_sand.break", 2, 0.6) for t in range(44, 60, 4)] \
    + [(46, "entity.skeleton.ambient", 2, 0.5), (54, "entity.wither_skeleton.ambient", 2, 0.6), (62, "entity.skeleton.hurt", 0.9, 0.5), (63, "item.armor.equip_netherite", 1, 0.7), (70, "entity.player.breath", 2, 0.55),
       (74, "entity.warden.heartbeat", 0.8, 0.8), (82, "entity.wither_skeleton.hurt", 1, 0.5), (82, "item.trident.throw", 0.6, 0.6), (92, "entity.warden.heartbeat", 1, 0.9),
       (103, "entity.wither_skeleton.death", 1, 0.5), (103, "item.trident.hit_ground", 0.8, 0.8)] + [(t, "block.soul_sand.break", 2, 0.5) for t in range(108, 138, 4)] + [(t, "block.bone_block.break", 0.6, 0.5) for t in range(110, 138, 7)] \
    + [(138, "block.heavy_core.place", 1, 0.5), (138, "entity.warden.heartbeat", 1, 0.5), (140, "block.beacon.deactivate", 2, 0.5)]
WALK = [(0, "block.snow.step", 2, 0.7), (0, "item.armor.equip_chain", 0.3, 0.8), (14, "block.snow.step", 2, 0.8), (14, "item.armor.equip_leather", 0.3, 0.8)]
CHARGED = [(12, "item.firecharge.use", 0.3, 1.2), (25, "item.firecharge.use", 0.4, 0.9)]                                                   # the red energy grows a step
FILM = [("arrive", 140, ARRIVE), ("idle", 80, []), ("walk", 56, WALK + late(28, WALK)), ("attack", 42, ATTACK[0]() + late(17, ATTACK[1]()) + CHARGED), ("whirl", 72, whirl()),
        ("wave", 68, wave(0) + late(19, wave(1)) + late(34, wave(2))), ("draw", 56, draw()), ("change", 152, CHANGE),
        ("phase2", 170, ATTACK[0](True) + late(17, ATTACK[1](True)) + late(42, whirl(True)) + late(114, draw(True))), ("deflect", 48, DEFLECT + late(24, DEFLECT)), ("vanish", 96, VANISH + late(60, AMBUSH)), ("death", 180, DEATH)]

if __name__ == "__main__":
    total = sum(n for _, n, _ in FILM); assert total == 58 * 20, total
    mix, began, pick = np.zeros((total + 100) * R // 20), 0, random.Random(3)
    for name, ticks, cues in FILM:
        for t, event, volume, pitch in cues:
            assert 0 <= t < ticks and 0.5 <= pitch <= 2, (name, t, event, pitch)
            x = play(event, volume, pitch, pick); a = (began + t) * R // 20
            mix[a:a + len(x)] += x[:len(mix) - a]
        began += ticks
    mix, began = mix[:total * R // 20], 0
    print(f"peak before limiting {abs(mix).max():.2f}")
    mix = np.tanh(mix * 0.8) / np.tanh(max(1, abs(mix).max() * 0.8)) * 0.9
    for name, ticks, cues in FILM:                                           # loudness of every fifth of a second, 0-99
        part = mix[began * R // 20:(began + ticks) * R // 20]
        print(f"{name:8}", *(f"{100 * np.sqrt(np.mean(part[i:i + R // 5] ** 2)):.0f}" for i in range(0, len(part), R // 5))); began += ticks
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", "../preview.mp4", "-f", "f32le", "-ar", str(R), "-ac", "1", "-i", "-", "-map", "0:v", "-map", "1:a", "-c:v", "copy", "-c:a", "aac", "-b:a", "192k",
                    "-movflags", "+faststart", "preview_sound.mp4"], input=mix.astype("<f4").tobytes(), check=True)
