"""The BetterModel mobs of design/mobs/frozen as Bedrock entities. convert.py calls build(); the proxy's XmasModels extension puts them in front of phones.

The variant of an entity says what it plays: 2 * place of the animation among the sorted names, + 1 every other time so that the same one can start anew (PhoneModel.java counts the same way).
"""
import base64, io, json, os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
MODELS = ["frozen_boss", "frozen_boss_ice", "frozen_warrior", "frozen_wraith", "frozen_circle", "frozen_icicle", "frozen_beam", "frozen_wall", "frost_crystal", "frost_dragon", "frost_dragon_dust", "frost_swordsman", "swordsman_wave", "swordsman_wave_frost", "swordsman_ring", "swordsman_ring_frost", "swordsman_grave"]
n3 = lambda v: round(float(v), 3) + 0.0


def cube(e):
    f, t = e["from"], e["to"]
    c = {"origin": [n3(-t[0]), n3(f[1]), n3(f[2])], "size": [n3(t[i] - f[i]) for i in range(3)], "uv": {}}
    r = e.get("rotation") or [0, 0, 0]
    if any(r): c["pivot"], c["rotation"] = [n3(-e["origin"][0]), n3(e["origin"][1]), n3(e["origin"][2])], [n3(-r[0]), n3(-r[1]), n3(r[2])]
    if e.get("inflate"): c["inflate"] = e["inflate"]
    for d, q in e["faces"].items():
        if q.get("texture") is None: continue
        u0, v0, u1, v1 = q["uv"]
        if d in ("up", "down"): u0, v0, u1, v1 = u1, v1, u0, v0
        c["uv"][d] = {"uv": [n3(u0), n3(v0)], "uv_size": [n3(u1 - u0), n3(v1 - v0)]}
        if q.get("rotation"): c["uv"][d]["uv_rotation"] = q["rotation"]
    return c


def soft(e, pic, s):
    """Whether any of its pixels lets something through."""
    for f in e["faces"].values():
        u0, v0, u1, v1 = (round(q * s) for q in f["uv"])
        if any(2 < a < 250 for a in pic.crop((min(u0, u1), min(v0, v1), max(u0, u1), max(v0, v1))).getchannel("A").getdata()): return True
    return False


def mob(name, put):
    d = json.load(open(os.path.join(HERE, "../../design/mobs", "frost_swordsman" if "swordsman" in name else "frozen", name + ".bbmodel"), encoding="utf-8"))
    els, groups = {e["uuid"]: e for e in d["elements"] if e.get("type", "cube") == "cube"}, {g["uuid"]: g for g in d["groups"]}
    pic = Image.open(io.BytesIO(base64.b64decode(d["textures"][0]["source"].split(",", 1)[1]))).convert("RGBA")
    clear, bones = [], [{"name": "xmas_turn", "pivot": [0, 0, 0]}]

    def walk(node, up):
        g = groups[node["uuid"]]; b = {"name": g["name"], "parent": up, "pivot": [n3(-g["origin"][0]), n3(g["origin"][1]), n3(g["origin"][2])]}
        r = g.get("rotation") or [0, 0, 0]
        if any(r): b["rotation"] = [n3(-r[0]), n3(-r[1]), n3(r[2])]
        own = [els[c] for c in node["children"] if isinstance(c, str) and c in els]
        if own and not g["name"].startswith("hit_"): # hit_ bones are only there to be hit
            b["cubes"] = [cube(e) for e in own]
            if all(soft(e, pic, pic.width / d["resolution"]["width"]) for e in own): clear.append(g["name"])
        bones.append(b)
        for c in node["children"]:
            if not isinstance(c, str): walk(c, g["name"])
    for node in d["outliner"]: walk(node, "xmas_turn")
    res = d["resolution"]
    put(f"models/entity/xmas/{name}.geo.json", {"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": f"geometry.xmas.mob.{name}",
        "texture_width": res["width"], "texture_height": res["height"], "visible_bounds_width": 40, "visible_bounds_height": 40, "visible_bounds_offset": [0, 5, 0]}, "bones": bones}]})
    put(f"textures/xmas/mob/{name}.png", pic)

    anims, order = {}, sorted(a["name"] for a in d["animations"])
    for a in d["animations"]:
        out = {}
        for u, w in a["animators"].items():
            if u not in groups: continue
            b = out.setdefault(groups[u]["name"], {})
            for k in w["keyframes"]:
                p = k["data_points"][0]; x, y, z = (float(p[c]) for c in "xyz")
                b.setdefault(k["channel"], {})[f"{k['time']:.3f}"] = [n3(-x), n3(-y), n3(z)] if k["channel"] == "rotation" else [n3(-x), n3(y), n3(z)] if k["channel"] == "position" else [n3(x), n3(y), n3(z)]
        anims[f"animation.xmas.{name}.{a['name']}"] = {"loop": True if a["loop"] == "loop" else "hold_on_last_frame", "animation_length": n3(a["length"]), "bones": out}
    put(f"animations/xmas/{name}.json", {"format_version": "1.8.0", "animations": {f"animation.xmas.{name}.turn": {"loop": True, "bones": {"xmas_turn": {"rotation": ["q.target_x_rotation", 0, 0]}}}, **anims}})

    states = {}
    for i, a in enumerate(order):
        for v in (2 * i, 2 * i + 1):
            states[f"s{v}"] = {"animations": [a], "blend_transition": 0.1, "transitions": [{f"s{w}": f"q.variant == {w}"} for w in range(2 * len(order)) if w != v]}
    put(f"animation_controllers/xmas/{name}.json", {"format_version": "1.10.0", "animation_controllers": {f"controller.animation.xmas.{name}": {"initial_state": "s0", "states": states}}})
    put(f"entity/xmas_{name}.entity.json", {"format_version": "1.10.0", "minecraft:client_entity": {"description": {"identifier": f"xmas:{name}", "materials": {"default": "entity_alphatest", "clear": "entity_alphablend"},
        "textures": {"default": f"textures/xmas/mob/{name}"}, "geometry": {"default": f"geometry.xmas.mob.{name}"},
        "animations": {"turn": f"animation.xmas.{name}.turn", "play": f"controller.animation.xmas.{name}", **{a: f"animation.xmas.{name}.{a}" for a in order}},
        "scripts": {"animate": ["turn", "play"]}, "render_controllers": [f"controller.render.xmas.{name}"]}}})
    # What is see-through as a whole blends; in all other parts only its holes are, or the back would show through the front.
    put(f"render_controllers/xmas/{name}.json", {"format_version": "1.8.0", "render_controllers": {f"controller.render.xmas.{name}": {"geometry": "Geometry.default",
        "materials": [{"*": "Material.default"}] + [{b: "Material.clear"} for b in clear], "textures": ["Texture.default"]}}})


def build(put):
    for name in MODELS: mob(name, put)
