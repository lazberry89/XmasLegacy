"""Lists the model parts the client refuses and draws purple: an item model may only reach from -16 to 32.
Usage: python pack_check.py <plugins/BetterModel/build.zip or Oraxen's pack.zip>"""
import json
import sys
import zipfile

z = zipfile.ZipFile(sys.argv[1])
names = [n for n in z.namelist() if n.startswith("assets/bettermodel/models/") and n.endswith(".json")]
assert names, "no BetterModel models in this zip"
owner = {}
for n in z.namelist():
    if n.startswith("assets/bettermodel/items/"):
        text = z.read(n).decode()
        owner |= {part.split('"')[0]: n.split("/")[-1][:-5] for part in text.split('"bettermodel:')[1:]}
bad = 0
for n in names:
    reach = [c for e in json.loads(z.read(n)).get("elements", []) for c in e["from"] + e["to"]]
    if reach and (min(reach) < -16 or max(reach) > 32):
        bad += 1
        print("too far:", owner.get(n[len("assets/bettermodel/models/"):-5], n), min(reach), max(reach))
print(len(names), "models,", bad, "bad")
sys.exit(bad > 0)
