"""Turns the Java pack Oraxen builds into a Bedrock pack plus Geyser mappings, so phones see the custom items too.

python convert.py <pack.zip> <Oraxen/items> <ExecutableItems/items> <out folder>
"""
import collections, glob, hashlib, io, json, math, os, re, sys, zipfile
import numpy as np, yaml
from PIL import Image

PACK, ORAXEN, EI, OUT = sys.argv[1:5]
VANILLA = os.path.expanduser("~/AppData/Roaming/.minecraft/versions/1.21.11/1.21.11.jar")
Z, V = zipfile.ZipFile(PACK), zipfile.ZipFile(VANILLA)
ZN, VN = set(Z.namelist()), set(V.namelist())
TIERS = ["wooden", "stone", "copper", "iron", "golden", "diamond", "netherite"]
ICON = 64
SIDES = ("north", "south", "east", "west", "up", "down")


def raw(path):
    return Z.read(path) if path in ZN else V.read(path) if path in VN else None


def where(ref, kind, ext):
    ns, p = ref.split(":", 1) if ":" in ref else ("minecraft", ref)
    return f"assets/{ns}/{kind}/{p}{ext}"


def load(path):
    b = raw(path)
    return None if b is None else json.loads(b.decode("utf-8-sig"))


def model(ref):
    """The model with everything its parents give it."""
    d = load(where(ref, "models", ".json"))
    if d is None: return {"root": ref, "textures": {}, "display": {}, "chain": [ref]}
    up = model(d["parent"]) if "parent" in d else {"root": ref, "textures": {}, "display": {}, "chain": []}
    out = dict(up)
    out.update({k: v for k, v in d.items() if k not in ("textures", "display", "parent")})
    out["textures"] = {**up["textures"], **d.get("textures", {})}
    out["display"] = {**up["display"], **d.get("display", {})}
    out["chain"] = [ref] + up["chain"]
    return out


def first(d):
    """The model an item shows at rest."""
    if not isinstance(d, dict): return None
    if d.get("type", "").split(":")[-1] == "model" and isinstance(d.get("model"), str): return d
    for k in ("on_false", "fallback", "model", "models", "cases", "entries"):
        for v in d[k] if isinstance(d.get(k), list) else [d.get(k)]:
            r = first(v)
            if r: return r


_tex = {}
def texture(ref):
    """First frame of the texture as RGBA."""
    if isinstance(ref, dict): ref = ref.get("sprite", "")
    if ref not in _tex:
        p = where(ref, "textures", ".png"); b = raw(p)
        if b is None:
            print("missing texture", ref); im = Image.new("RGBA", (16, 16))
        else:
            im = Image.open(io.BytesIO(b)).convert("RGBA"); meta = load(p + ".mcmeta")
            if meta and "animation" in meta:
                a = meta["animation"]; w = a.get("width", min(im.size)); h = a.get("height", w)
                im = im.crop((0, 0, w, h))
        _tex[ref] = im
    return _tex[ref]


def short(name):
    """Some phones cannot open a pack file whose path is 80 letters or longer."""
    name = re.sub(r"[^a-z0-9_]", "_", name.lower())
    return name if len(name) <= 40 else name[:32] + "_" + hashlib.sha1(name.encode()).hexdigest()[:7]


def follow(m, name):
    for _ in range(9):
        if isinstance(name, dict): name = name.get("sprite", "")
        if not name.startswith("#"): return name
        name = m["textures"].get(name[1:], "missing")
    return "missing"


def tinted(im, color):
    a = np.asarray(im).astype(float)
    for i, s in enumerate((16, 8, 0)): a[..., i] *= ((color >> s) & 255) / 255
    return Image.fromarray(a.astype("uint8"))


def tint_of(item, index):
    t = item.get("tints") or []
    if 0 <= index < len(t):
        c = t[index].get("default", t[index].get("value"))
        if isinstance(c, int): return c & 0xFFFFFF
        if isinstance(c, list): return sum(int(x * 255) << s for x, s in zip(c, (16, 8, 0)))
    return None


def default_uv(d, f, t):
    return {"down": [f[0], 16 - t[2], t[0], 16 - f[2]], "up": [f[0], f[2], t[0], t[2]],
            "north": [16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1]], "south": [f[0], 16 - t[1], t[0], 16 - f[1]],
            "west": [f[2], 16 - t[1], t[2], 16 - f[1]], "east": [16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1]]}[d]


def sheet(m, item):
    """One image with every texture the model uses, and where each (texture, tint) sits in it as x, y, w, h."""
    keys = []
    for e in m["elements"]:
        for d, f in e.get("faces", {}).items():
            k = (follow(m, f.get("texture", "#missing")), tint_of(item, f["tintindex"]) if "tintindex" in f else None)
            if k not in keys: keys.append(k)
    ims = [texture(r) if c is None else tinted(texture(r), c) for r, c in keys]
    if not ims: return None, {}
    w, h, spot = max(i.width for i in ims), 0, {}
    for k, i in zip(keys, ims): spot[k] = (0, h, i.width, i.height); h += i.height
    out = Image.new("RGBA", (w, h))
    for k, i in zip(keys, ims): out.paste(i, spot[k][:2])
    return out, spot


def turn(e):
    """Pivot and x, y, z degrees of an element."""
    r = e.get("rotation")
    if not r: return None
    if "axis" in r: a = [float(r.get("angle", 0)) if r["axis"] == x else 0.0 for x in "xyz"]
    else: a = [float(r.get(x, 0)) for x in "xyz"]
    return (r.get("origin", [8, 8, 8]), a) if any(a) else None


n4 = lambda v: round(float(v), 4)


def cubes(m, item, size, spot, scale=1.0):
    out = []
    for e in m["elements"]:
        f, t = e["from"], e["to"]
        c = {"origin": [n4(8 - t[0]), n4(f[1]), n4(f[2] - 8)], "size": [n4(t[i] - f[i]) for i in range(3)], "uv": {}}
        r = turn(e)
        if r:
            c["pivot"] = [n4(8 - r[0][0]), n4(r[0][1]), n4(r[0][2] - 8)]
            c["rotation"] = [n4(-r[1][0]), n4(-r[1][1]), n4(r[1][2])]
        for d, face in e.get("faces", {}).items():
            k = (follow(m, face.get("texture", "#missing")), tint_of(item, face["tintindex"]) if "tintindex" in face else None)
            x, y, w, h = spot[k]; u = face.get("uv") or default_uv(d, f, t)
            u0, v0, u1, v1 = [q / 16 * s + o for q, s, o in zip(u, (w, h, w, h), (x, y, x, y))]
            if d in ("up", "down"): u0, v0, u1, v1 = u1, v1, u0, v0
            c["uv"][d] = {"uv": [n4(u0), n4(v0)], "uv_size": [n4(u1 - u0), n4(v1 - v0)]}
            if face.get("rotation"): c["uv"][d]["uv_rotation"] = face["rotation"]
        for k in ("origin", "size", "pivot"):
            if scale != 1 and k in c: c[k] = [n4(v * scale) for v in c[k]]
        if c["uv"]: out.append(c)
    return out


CORNERS = {"down": ((0,0,1),(0,0,0),(1,0,0),(1,0,1)), "up": ((0,1,0),(0,1,1),(1,1,1),(1,1,0)),
           "north": ((1,1,0),(1,0,0),(0,0,0),(0,1,0)), "south": ((0,1,1),(0,0,1),(1,0,1),(1,1,1)),
           "west": ((0,1,0),(0,0,0),(0,0,1),(0,1,1)), "east": ((1,1,1),(1,0,1),(1,0,0),(1,1,0))}


def spin(x, y, z):
    x, y, z = np.radians([x, y, z]); cx, sx, cy, sy, cz, sz = np.cos(x), np.sin(x), np.cos(y), np.sin(y), np.cos(z), np.sin(z)
    return (np.array([[1,0,0],[0,cx,-sx],[0,sx,cx]]), np.array([[cy,0,sy],[0,1,0],[-sy,0,cy]]), np.array([[cz,-sz,0],[sz,cz,0],[0,0,1]]))


def icon(m, img, spot, item):
    """The model as the inventory shows it: Bedrock can only show pictures there."""
    N = ICON * 2; tex = np.asarray(img).astype(float); g = m["display"].get("gui", {})
    x, y, z = spin(*g.get("rotation", [0, 0, 0])); R = x @ y @ z
    sc = np.array(g.get("scale", [1, 1, 1]), float); tr = np.array(g.get("translation", [0, 0, 0]), float)
    quads = []
    for e in m["elements"]:
        f, t, r = np.array(e["from"], float), np.array(e["to"], float), turn(e)
        for d, face in e.get("faces", {}).items():
            p = np.array([[(f, t)[c[i]][i] for i in range(3)] for c in CORNERS[d]])
            if r:
                a, b, c = spin(*r[1]); o = np.array(r[0], float); p = (p - o) @ (c @ b @ a).T + o
            p = ((p - 8) * sc) @ R.T + tr
            k = (follow(m, face.get("texture", "#missing")), tint_of(item, face["tintindex"]) if "tintindex" in face else None)
            ox, oy, w, h = spot[k]; u = face.get("uv") or default_uv(d, f, t)
            uv = [(u[0], u[1]), (u[0], u[3]), (u[2], u[3]), (u[2], u[1])]; s = int(face.get("rotation", 0)) // 90
            uv = np.array([uv[(i + s) % 4] for i in range(4)], float) / 16 * (w, h) + (ox, oy)
            quads.append((p, uv, (ox, oy, w, h)))
    if not quads: return Image.new("RGBA", (ICON, ICON))
    allp = np.concatenate([q[0] for q in quads]); span = np.abs(allp[:, :2]).max()
    fit = min(1.0, 8 / span) if span > 0 else 1.0
    if span * fit < 5: fit = 6.5 / max(span, .01)
    col = np.zeros((N, N, 4)); dep = np.full((N, N), -1e9); soft = []
    for p, uv, box in quads:
        s = p[:, :2] * fit * (1, -1) * N / 16 + N / 2
        a, b, c = s[0], s[1] - s[0], s[3] - s[0]; det = b[0] * c[1] - b[1] * c[0]
        if abs(det) < 1e-6: continue
        lo = np.maximum(np.floor(s.min(0)), 0).astype(int); hi = np.minimum(np.ceil(s.max(0)), N).astype(int)
        if (hi <= lo).any(): continue
        gx, gy = np.meshgrid(np.arange(lo[0], hi[0]) + .5 - a[0], np.arange(lo[1], hi[1]) + .5 - a[1])
        i, j = (gx * c[1] - gy * c[0]) / det, (gy * b[0] - gx * b[1]) / det
        ok = (i >= 0) & (i <= 1) & (j >= 0) & (j <= 1)
        q = uv[0] + i[..., None] * (uv[1] - uv[0]) + j[..., None] * (uv[3] - uv[0])
        tx = np.clip(np.floor(q[..., 0]), box[0], box[0] + box[2] - 1).astype(int); ty = np.clip(np.floor(q[..., 1]), box[1], box[1] + box[3] - 1).astype(int)
        px = tex[ty, tx].copy(); depth = p[0, 2] + i * (p[1, 2] - p[0, 2]) + j * (p[3, 2] - p[0, 2])
        nrm = np.cross(p[1] - p[0], p[3] - p[0]); nrm = nrm / (np.linalg.norm(nrm) or 1); nrm = nrm if nrm[2] >= 0 else -nrm
        px[..., :3] *= min(1, .62 + .38 * max(0, float(nrm @ np.array([-.25, .75, .61]))))
        sl = (slice(lo[1], hi[1]), slice(lo[0], hi[0])); full = ok & (px[..., 3] > 250) & (depth > dep[sl])
        dep[sl] = np.where(full, depth, dep[sl]); col[sl] = np.where(full[..., None], px, col[sl])
        if (ok & (px[..., 3] > 8) & (px[..., 3] <= 250)).any(): soft.append((float(p[:, 2].mean()), sl, ok, px, depth))
    for _, sl, ok, px, depth in sorted(soft, key=lambda q: q[0]):
        al = np.where(ok & (depth > dep[sl]) & (px[..., 3] > 8) & (px[..., 3] <= 250), px[..., 3] / 255, 0)[..., None]
        under = col[sl]; oa = al + under[..., 3:] / 255 * (1 - al)
        rgb = np.where(oa > 0, (px[..., :3] * al + under[..., :3] * under[..., 3:] / 255 * (1 - al)) / np.maximum(oa, 1e-6), 0)
        col[sl] = np.concatenate([rgb, oa * 255], -1)
    c = col.reshape(ICON, 2, ICON, 2, 4); w = c[..., 3:]; a = w.sum((1, 3))
    return Image.fromarray(np.concatenate([(c[..., :3] * w).sum((1, 3)) / np.maximum(a, 1), a / 4], -1).clip(0, 255).astype("uint8"))


def animations(gid, disp):
    third, first_ = disp.get("thirdperson_righthand", {}), disp.get("firstperson_righthand", {})
    sets = {"thirdperson_main_hand": (third, 1), "thirdperson_off_hand": (disp.get("thirdperson_lefthand", third), -1),
            "firstperson_main_hand": (first_, 1), "firstperson_off_hand": (disp.get("firstperson_lefthand", first_), -1), "head": (disp.get("head", {}), 1)}
    out = {}
    for name, (d, side) in sets.items():
        r, t, s = (d.get(k, v) for k, v in (("rotation", [0, 0, 0]), ("translation", [0, 0, 0]), ("scale", [1, 1, 1])))
        k = .625 if name == "head" else 1; depth = -1 if name.startswith("first") else 1
        base = ({"position": [0, 19.9, 0]} if name == "head" else {"rotation": [90, 0, 0], "position": [0, 13, -3]} if name.startswith("third")
                else {"rotation": [90, 60, -40], "position": [4, 10, 4], "scale": 1.5})
        # Java turns a left hand's y and z around itself; Bedrock does not.
        out[f"animation.xmas.{gid}.{name}"] = {"loop": True, "bones": {"xmas": base,
            "xmas_x": {"rotation": [n4(-r[0]), 0, 0], "position": [n4(-t[0] * k * side), n4(t[1] * k), n4(t[2] * k * depth)], "scale": [n4(v * k) for v in s]},
            "xmas_y": {"rotation": [0, n4(-r[1] * side), 0]}, "xmas_z": {"rotation": [0, 0, n4(r[2] * side)]}}}
    return out


files = {}
def put(path, data):
    assert len(path) < 80, path
    if isinstance(data, Image.Image):
        b = io.BytesIO(); data.save(b, "PNG", optimize=True); data = b.getvalue()
    elif not isinstance(data, bytes): data = json.dumps(data, ensure_ascii=False, separators=(",", ":")).encode()
    files[path] = data


def geometry(name, m, item, img, spot, bones, scale=1.0):
    put(f"models/{'blocks' if bones is None else 'entity'}/{name}.geo.json", {"format_version": "1.21.0", "minecraft:geometry": [{
        "description": {"identifier": f"geometry.xmas.{name}", "texture_width": img.width, "texture_height": img.height,
                        "visible_bounds_width": 6, "visible_bounds_height": 6, "visible_bounds_offset": [0, 1, 0]},
        "bones": (bones or [{"name": "xmas", "pivot": [0, 0, 0]}])[:-1] + [{**(bones or [{"name": "xmas", "pivot": [0, 0, 0]}])[-1], "cubes": cubes(m, item, img.size, spot, scale)}]}]})


HAND = [{"name": "xmas", "binding": "c.item_slot == 'head' ? 'head' : q.item_slot_to_bone_name(c.item_slot)", "pivot": [0, 8, 0]},
        {"name": "xmas_x", "parent": "xmas", "pivot": [0, 8, 0]}, {"name": "xmas_y", "parent": "xmas_x", "pivot": [0, 8, 0]},
        {"name": "xmas_z", "parent": "xmas_y", "pivot": [0, 8, 0]}]


def attachable(ident, gid, see_through):
    mat = "entity_alphablend" if see_through else "entity_alphatest"
    return {"format_version": "1.10.0", "minecraft:attachable": {"description": {"identifier": ident,
        "materials": {"default": mat, "enchanted": mat}, "textures": {"default": f"textures/xmas/model/{gid}", "enchanted": "textures/misc/enchanted_item_glint"},
        "geometry": {"default": f"geometry.xmas.{gid}"},
        "scripts": {"pre_animation": ["v.main_hand = c.item_slot == 'main_hand';", "v.off_hand = c.item_slot == 'off_hand';", "v.head = c.item_slot == 'head';"],
                    "animate": [{"third_main": "v.main_hand && !c.is_first_person"}, {"third_off": "v.off_hand && !c.is_first_person"},
                                {"head": "v.head && !c.is_first_person"}, {"first_main": "v.main_hand && c.is_first_person"},
                                {"first_off": "v.off_hand && c.is_first_person"}, {"hide": "v.head && c.is_first_person"}]},
        "animations": {"third_main": f"animation.xmas.{gid}.thirdperson_main_hand", "third_off": f"animation.xmas.{gid}.thirdperson_off_hand",
                       "first_main": f"animation.xmas.{gid}.firstperson_main_hand", "first_off": f"animation.xmas.{gid}.firstperson_off_hand",
                       "head": f"animation.xmas.{gid}.head", "hide": "animation.xmas.hide"},
        "render_controllers": ["controller.render.item_default"]}}}


def armor(ident, slot, texture_ref):
    legs = slot == "legs"; name = re.sub(r"\W", "_", texture_ref) + ("_2" if legs else "_1")
    put(f"textures/xmas/armor/{name}.png", texture(texture_ref.replace(":", ":entity/equipment/humanoid_leggings/" if legs else ":entity/equipment/humanoid/")))
    part = {"head": "helmet", "chest": "chestplate", "legs": "leggings", "feet": "boots"}[slot]
    layer = {"head": "helmet", "chest": "chest", "legs": "leg", "feet": "boot"}[slot]
    return {"format_version": "1.8.0", "minecraft:attachable": {"description": {"identifier": ident, "materials": {"default": "armor", "enchanted": "armor_enchanted"},
        "textures": {"default": f"textures/xmas/armor/{name}", "enchanted": "textures/misc/enchanted_item_glint"}, "geometry": {"default": f"geometry.humanoid.armor.{part}"},
        "scripts": {"parent_setup": f"variable.{layer}_layer_visible = 0.0;"}, "render_controllers": ["controller.render.armor"]}}}


# ---- which Java item carries which model
uses = collections.defaultdict(set); worn = {}
for f in glob.glob(ORAXEN + "/**/*.yml", recursive=True):
    for k, v in (yaml.safe_load(open(f, encoding="utf-8")) or {}).items():
        if not isinstance(v, dict) or "material" not in v: continue
        uses[f"oraxen:{k}"].add(str(v["material"]).lower())
        eq = (v.get("Components") or {}).get("equippable")
        if eq: worn[f"oraxen:{k}"] = (str(eq.get("slot")).lower(), eq.get("model"))
sets = {k.split(":")[1][:-len("_equipment_ticket")] for k in uses if k.endswith("_equipment_ticket")}
for k in list(uses):
    s, _, tool = k.split(":")[1].rpartition("_")
    if s in sets and tool in ("sword", "pickaxe", "axe", "shovel", "hoe"): uses[k].update(f"{t}_{tool}" for t in TIERS)
for f in glob.glob(EI + "/**/*.yml", recursive=True):
    try: d = yaml.safe_load(open(f, encoding="utf-8"))
    except yaml.YAMLError: continue
    if isinstance(d, dict) and d.get("itemModel") and d.get("material"): uses[d["itemModel"]].add(str(d["material"]).lower())

items, icons, done = collections.defaultdict(list), {}, collections.Counter()
for ref in sorted(uses):
    d = load(where(ref, "items", ".json"))
    item = first(d["model"]) if d else None
    if not item: print("no model for", ref); continue
    m = model(item["model"]); gid = short(ref); flat = not m.get("elements")
    if flat:
        layers = [texture(follow(m, m["textures"][k])) if tint_of(item, n) is None else tinted(texture(follow(m, m["textures"][k])), tint_of(item, n))
                  for n in range(5) if (k := f"layer{n}") in m["textures"]] or [texture(follow(m, t)) for t in list(m["textures"].values())[:1]]
        if not layers: print("nothing to draw for", ref); continue
        w = max(i.width for i in layers); pic = Image.new("RGBA", (w, w))
        for i in layers: pic.alpha_composite(i.resize((w, w), 0))
    else:
        img, spot = sheet(m, item)
        if img is None: print("no faces in", ref); continue
        pic = icon(m, img, spot, item); a = np.asarray(img)[..., 3]; soft = ((a > 25) & (a < 230)).mean() > .02
        put(f"textures/xmas/model/{gid}.png", img); geometry(gid, m, item, img, spot, HAND)
        put(f"animations/xmas/{gid}.json", {"format_version": "1.8.0", "animations": animations(gid, m["display"])})
    done["flat" if flat else "3d"] += 1
    put(f"textures/xmas/icon/{gid}.png", pic); icons[f"xmas.{gid}"] = {"textures": f"textures/xmas/icon/{gid}"}
    for base in sorted(uses[ref]):
        ident = f"xmas:{gid}" + ("" if len(uses[ref]) == 1 else "." + base.split("_")[0])
        opt = {"icon": f"xmas.{gid}", "allow_offhand": True}
        if any("handheld" in c for c in m["chain"]): opt["display_handheld"] = True
        items["minecraft:" + base].append({"type": "definition", "model": ref, "bedrock_identifier": ident, "display_name": ref.split(":")[1], "bedrock_options": opt})
        if ref in worn and worn[ref][1]: put(f"attachables/xmas/{ident.split(':')[1]}.json", armor(ident, *worn[ref]))
        elif not flat: put(f"attachables/xmas/{ident.split(':')[1]}.json", attachable(ident, gid, soft))
put("animations/xmas/hide.json", {"format_version": "1.8.0", "animations": {"animation.xmas.hide": {"loop": True, "bones": {"xmas": {"scale": 0}}}}})

# ---- crops and pots live on unused string and note block states
blocks, terrain = {}, {}
for name in ("note_block", "tripwire"):
    over = {}
    for state, v in load(f"assets/minecraft/blockstates/{name}.json")["variants"].items():
        v = v[0] if isinstance(v, list) else v; m = model(v["model"])
        if v["model"] in ("block/note_block", "block/barrier") or not m.get("elements"): continue
        gid = short("block_" + v["model"].split("/", 1)[-1]); img, spot = sheet(m, {}); cs = cubes(m, {}, img.size, spot)
        lo = [min(c["origin"][i] for c in cs) for i in range(3)]; hi = [max(c["origin"][i] + c["size"][i] for c in cs) for i in range(3)]
        entry = {"geometry": f"geometry.xmas.{gid}", "material_instances": {"*": {"texture": f"xmas.{gid}", "render_method": "alpha_test", "face_dimming": False, "ambient_occlusion": False}}}
        # Bedrock refuses block models that reach further than this.
        big = max(max(-lo[0], hi[0], -lo[2], hi[2]) / 15, (hi[1] - min(lo[1], 0)) / 30)
        put(f"textures/xmas/block/{gid}.png", img); geometry(gid, m, {}, img, spot, None, 1 / max(big, 1)); terrain[f"xmas.{gid}"] = {"textures": f"textures/xmas/block/{gid}"}
        over[",".join(sorted(state.split(",")))] = entry; done["block"] += 1
    if over: blocks["minecraft:" + name] = {"name": f"xmas_{name}", "geometry": "minecraft:geometry.full_block", "included_in_creative_inventory": False, "only_override_states": True, "state_overrides": over}

# ---- vanilla looks we changed
for java, bedrock in {"item/ender_eye": "items/ender_eye", "item/end_crystal": "items/end_crystal", "block/end_portal_frame_top": "blocks/endframe_top",
                      "block/end_portal_frame_side": "blocks/endframe_side", "block/end_portal_frame_eye": "blocks/endframe_eye"}.items():
    if where(java, "textures", ".png") in ZN: put(f"textures/{bedrock}.png", texture(java))

# ---- pictures inside text: Bedrock reads one 16x16 sheet per block of 256 letters
glyphs = {}
for font in ("minecraft/font/default", "minecraft/font/customcrops", "chat_background/font/default"):
    for p in load(f"assets/{font}.json")["providers"]:
        if p["type"] != "bitmap" or p.get("height", 8) > 16 or p.get("height", 8) < 0: continue
        im = texture(p["file"][:-4])
        for r, row in enumerate(p["chars"]):
            for c, ch in enumerate(row):
                if ord(ch) > 0x2000: w, h = im.width // len(row), im.height // len(p["chars"]); glyphs[ord(ch)] = im.crop((c * w, r * h, c * w + w, r * h + h))
for page in sorted({c >> 8 for c in glyphs}):
    s = Image.new("RGBA", (512, 512))
    for c, im in glyphs.items():
        if c >> 8 == page:
            k = 32 / max(im.size); im = im.resize((max(1, round(im.width * k)), max(1, round(im.height * k))), 0 if k >= 1 else 1)
            s.paste(im, ((c & 15) * 32, (c >> 4 & 15) * 32 + 32 - im.height))
    put(f"font/glyph_{page:02X}.png", s)

put("textures/item_texture.json", {"resource_pack_name": "xmas", "texture_name": "atlas.items", "texture_data": icons})
put("textures/terrain_texture.json", {"resource_pack_name": "xmas", "texture_name": "atlas.terrain", "padding": 8, "num_mip_levels": 4, "texture_data": terrain})
put("pack_icon.png", Image.open(io.BytesIO(Z.read("pack.png"))).convert("RGBA").resize((128, 128)))
put("textures/entity/endercrystal/endercrystal.png", Image.open(io.BytesIO(Z.read("assets/minecraft/textures/entity/end_crystal/end_crystal.png"))).convert("RGBA"))
import mobs
mobs.build(put)
extra = os.path.join(os.path.dirname(os.path.abspath(__file__)), "extra")
for f in glob.glob(extra + "/**/*", recursive=True):
    if os.path.isfile(f): put(os.path.relpath(f, extra).replace("\\", "/"), open(f, "rb").read())

# Phones keep a pack until its version changes, so the version follows the contents.
h = int(hashlib.sha1(b"".join(k.encode() + files[k] for k in sorted(files))).hexdigest()[:12], 16)
ver = [1, h % 30000, h // 30000 % 30000]
put("manifest.json", {"format_version": 2, "header": {"name": "XmasLegacy", "description": "XmasLegacy", "uuid": "6f3a1c52-7d0e-4b86-9a4b-2f8f5f0f8d11", "version": ver, "min_engine_version": [1, 21, 0]},
                      "modules": [{"type": "resources", "uuid": "0b8f0f7e-3f0d-4f57-8d7e-5d2f7c1f4a22", "version": ver}]})
os.makedirs(OUT, exist_ok=True)
with zipfile.ZipFile(os.path.join(OUT, "xmaslegacy.mcpack"), "w", zipfile.ZIP_DEFLATED) as z:
    for k in sorted(files): z.writestr(zipfile.ZipInfo(k, (2026, 1, 1, 0, 0, 0)), files[k], zipfile.ZIP_DEFLATED)
json.dump({"format_version": 2, "items": items}, open(os.path.join(OUT, "xmaslegacy_items.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
json.dump({"format_version": 1, "blocks": blocks}, open(os.path.join(OUT, "xmaslegacy_blocks.json"), "w", encoding="utf-8"), indent=1)
idents = [x["bedrock_identifier"] for v in items.values() for x in v]
assert len(idents) == len(set(idents)), "two items share a Bedrock id"
print(dict(done), "definitions", len(idents), "files", len(files), "version", ver, "size", os.path.getsize(os.path.join(OUT, "xmaslegacy.mcpack")))
