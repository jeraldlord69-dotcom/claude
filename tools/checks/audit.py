"""Looks for things that are missing or left over: textures, models, names, sounds, recipes, loot. Run: python3 tools/checks/audit.py"""
import glob, json, os, re
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src/main"); A = R + "/resources/assets/chromeneon"; D = R + "/resources/data/chromeneon"; bad = []
def rel(p, base): return os.path.relpath(p, base).rsplit(".", 1)[0]
lang = json.load(open(A + "/lang/en_us.json")); items = {rel(p, A + "/items") for p in glob.glob(A + "/items/**/*.json", recursive=True)}
models = {rel(p, A + "/models") for p in glob.glob(A + "/models/**/*.json", recursive=True)}; textures = {rel(p, A + "/textures") for p in glob.glob(A + "/textures/**/*.png", recursive=True)}; blocks = {rel(p, A + "/blockstates") for p in glob.glob(A + "/blockstates/*.json")}
def walk(v, key=None):
    if isinstance(v, dict):
        for k, x in v.items(): yield from walk(x, k)
    elif isinstance(v, list):
        for x in v: yield from walk(x, key)
    else: yield key, v
def ours(v): return v[11:] if isinstance(v, str) and v.startswith("chromeneon:") else None
used_t, used_m = set(), set()
for p in glob.glob(A + "/items/**/*.json", recursive=True) + glob.glob(A + "/blockstates/*.json") + glob.glob(A + "/models/**/*.json", recursive=True):
    d = json.load(open(p)); inside = "/models/" in p
    if inside:
        for v in (d.get("textures") or {}).values():
            if isinstance(v, str) and ours(v):
                used_t.add(ours(v))
                if ours(v) not in textures: bad.append(f"texture {v} for {rel(p, A)}")
    for k, v in walk(d):
        if (k == "parent" and inside or k == "model" and not inside) and ours(v):
            used_m.add(ours(v))
            if ours(v) not in models: bad.append(f"model {v} for {rel(p, A)}")
for n in items:
    if not ({f"item.chromeneon.{n}", f"block.chromeneon.{n}"} & set(lang)): bad.append(f"no name for {n}")
for b in blocks:
    if f"block.chromeneon.{b}" not in lang: bad.append(f"no name for block {b}")
    if not os.path.exists(f"{D}/loot_table/blocks/{b}.json"): bad.append(f"block {b} drops nothing")
sounds = json.load(open(A + "/sounds.json"))
for n, s in sounds.items():
    for f in s["sounds"]:
        f = f if isinstance(f, str) else f["name"]
        if ours(f) and not os.path.exists(f"{A}/sounds/{ours(f)}.ogg"): bad.append(f"sound file {f} for {n}")
    if s.get("subtitle") and s["subtitle"] not in lang: bad.append(f"no subtitle text for {n}")
goals = {rel(p, D + "/advancement") for p in glob.glob(D + "/advancement/main/*.json")}
for p in glob.glob(D + "/advancement/main/*.json"):
    d = json.load(open(p))
    if d.get("parent") and ours(d["parent"]) not in goals: bad.append(f"goal {rel(p, D)} hangs from nothing")
    for k, v in walk(d["display"]):
        if k == "translate" and v not in lang: bad.append(f"no text {v}")
made = set()
for p in glob.glob(D + "/recipe/**/*.json", recursive=True):
    d = json.load(open(p)); made.add(ours(d.get("result", {}).get("id", "")) or "")
    for k, v in walk({k: v for k, v in d.items() if k not in ("type", "station", "tab")}):
        if ours(v) and ours(v) not in items: bad.append(f"recipe {rel(p, D)} uses {v}")
tables = {rel(p, D + "/loot_table") for p in glob.glob(D + "/loot_table/**/*.json", recursive=True)}
for p in glob.glob(D + "/loot_table/**/*.json", recursive=True):
    raw = open(p).read(); d = json.loads(raw)
    if '"conditions"' in raw: bad.append(f'{rel(p, D)} says "conditions", which is ignored')
    for k, v in walk(d):
        if k == "name" and ours(v) and ours(v) not in items: bad.append(f"loot {rel(p, D)} gives {v}")
code = "".join(open(p).read() for p in glob.glob(R + "/java/**/*.java", recursive=True))
for k in set(re.findall(r'translatable\("([a-z_.]*chromeneon[a-z_.0-9]*[a-z0-9_])"[,)]', code)):
    if k not in lang: bad.append(f"no text {k}")
print(len(items), "items,", len(blocks), "blocks,", len(textures), "textures,", len(sounds), "sounds,", len(goals), "goals,", len(tables), "loot tables,", len(made), "things to make")
print("not craftable:", sorted(n for n in items if n not in made and "spawn_egg" not in n))
print("models nothing uses:", sorted(m for m in models - used_m if m.startswith("block/city") or m.startswith("item/"))[:20])
print("\n".join(sorted(set(bad))) or "nothing missing")
