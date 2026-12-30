"""Finds models the game refuses to load, which look() does not show: python pack.py <plugins/BetterModel/build.zip>
Minecraft drops a whole model when one cube reaches out of -16..32. Usual cause: a cube turned about a pivot far from it; turn it about its own middle."""
import json, sys, zipfile
z = zipfile.ZipFile(sys.argv[1])
items = {n: z.read(n).decode() for n in z.namelist() if "/items/" in n}
bad, seen = {}, 0
for n in z.namelist():
    if "/models/" not in n or not n.endswith(".json"): continue
    seen += 1
    if any(not -16 <= v <= 32 for e in json.loads(z.read(n)).get("elements", []) for v in e["from"] + e["to"]):
        name = '"bettermodel:' + n.split("models/")[1][:-5] + '"'
        for i, text in items.items():
            if name in text: bad[i.split("/")[-1][:-5]] = bad.get(i.split("/")[-1][:-5], 0) + 1
print(seen, "models,", "too far out:", bad or "none")
sys.exit(bool(bad))
