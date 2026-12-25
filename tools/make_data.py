"""Recipes, drops, world generation, loot and goals. This is the file to edit for balance. Run: python3 tools/make_data.py"""
import json, os
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources")
CN, MC = "chromeneon:", "minecraft:"
def dump(path, data):
    os.makedirs(os.path.dirname(f"{ROOT}/{path}"), exist_ok=True)
    with open(f"{ROOT}/{path}", "w") as f: json.dump(data, f, indent=2)
def cn(path, data): dump(f"data/chromeneon/{path}.json", data)
def mc(item): return item if ":" in item else MC + item

# ---- Recipes -------------------------------------------------------------------------------------------------------
def shaped(name, pattern, key, count=1, unlock="redstone", category="misc"):
    cn(f"recipe/{name}", {"type": "minecraft:crafting_shaped", "category": category, "pattern": pattern, "key": {k: mc(v) for k, v in key.items()}, "result": {"id": CN + name, "count": count}})
    unlocks(name, unlock)
def unlocks(recipe, item):
    cn(f"advancement/recipes/{recipe}", {"parent": "minecraft:recipes/root", "criteria": {
        "has_item": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": mc(item)}]}},
        "has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipes": CN + recipe}}},
        "requirements": [["has_the_recipe", "has_item"]], "rewards": {"recipes": [CN + recipe]}})
def smelt(name, ingredient, result, xp, time):
    for kind, t in (("smelting", time), ("blasting", time // 2)):
        cn(f"recipe/{name}_from_{kind}", {"type": MC + kind, "category": "misc", "group": result, "ingredient": CN + ingredient, "result": {"id": CN + result}, "experience": xp, "cookingtime": t})
        unlocks(f"{name}_from_{kind}", CN + ingredient)
def blueprint(name, order, seconds, costs, result, count=1, station="tech_bench"):
    """Made at the Tech Bench. costs is {item: how many}, at most 6 kinds."""
    cn(f"recipe/{station}/{name}", {"type": "chromeneon:station", "station": CN + station, "order": order, "ticks": seconds * 20,
        "costs": [{"item": mc(i), "count": n} for i, n in costs.items()], "result": {"id": mc(result), "count": count}})

SCRAP, CIRCUIT, INGOT, ALLOY = CN + "scrap", CN + "circuit", CN + "chrome_ingot", CN + "chrome_alloy"
shaped("circuit", ["SRS", "CGC", "SRS"], {"S": SCRAP, "R": "redstone", "C": "copper_ingot", "G": "gold_ingot"}, unlock=SCRAP)
shaped("tech_bench", ["CIC", "SWS", "SSS"], {"C": CIRCUIT, "I": "iron_ingot", "S": SCRAP, "W": "crafting_table"}, unlock=CIRCUIT)
smelt("chrome_ingot", "raw_chrome", "chrome_ingot", 1.2, 200)
for o in ("chrome_ore", "deepslate_chrome_ore"): smelt(f"chrome_ingot_{o}", o, "chrome_ingot", 1.2, 200)
blueprint("circuit", 10, 3, {SCRAP: 3, "redstone": 1, "copper_ingot": 1, "gold_ingot": 1}, CIRCUIT, 2)      # twice the output of the crafting table
blueprint("iron_ingot", 20, 2, {SCRAP: 5}, "iron_ingot")
blueprint("copper_ingot", 30, 2, {SCRAP: 3}, "copper_ingot")
blueprint("ripperdoc_chair", 40, 12, {SCRAP: 12, CIRCUIT: 4, "iron_ingot": 6, "leather": 4, "diamond": 2}, CN + "ripperdoc_chair")
blueprint("chrome_alloy", 50, 10, {INGOT: 2, "netherite_scrap": 1, CIRCUIT: 1}, ALLOY)

# ---- What blocks drop ----------------------------------------------------------------------------------------------
def drops_self(name, condition=None):
    entry = {"type": "minecraft:item", "name": CN + name}
    pool = {"rolls": 1, "entries": [entry], "condition": {"type": "minecraft:survives_explosion"}}
    if condition: pool["condition"] = {"type": "minecraft:all_of", "terms": [pool["condition"], condition]}
    cn(f"loot_table/blocks/{name}", {"type": "minecraft:block", "pools": [pool], "random_sequence": f"chromeneon:blocks/{name}"})
def drops_ore(name, item, low, high):
    count = [{"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}] if high > 1 else []
    cn(f"loot_table/blocks/{name}", {"type": "minecraft:block", "random_sequence": f"chromeneon:blocks/{name}", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
        {"type": "minecraft:item", "name": CN + name, "condition": "minecraft:tool/can_silk_touch"},
        {"type": "minecraft:item", "name": CN + item, "modifier": count + [{"type": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}, {"type": "minecraft:explosion_decay"}]}]}]}]})
for prefix in ("", "deepslate_"):
    drops_ore(prefix + "scrap_ore", "scrap", 1, 3); drops_ore(prefix + "chrome_ore", "raw_chrome", 1, 1)
drops_self("tech_bench")
drops_self("ripperdoc_chair", {"type": "minecraft:match_block", "blocks": CN + "ripperdoc_chair", "state": {"part": "foot"}})

# ---- Tools needed, and shared tags so other mods recognise our ores -------------------------------------------------
def tag(space, kind, name, values): dump(f"data/{space}/tags/{kind}/{name}.json", {"values": values})
ORES = ["scrap_ore", "deepslate_scrap_ore", "chrome_ore", "deepslate_chrome_ore"]
tag("minecraft", "block", "mineable/pickaxe", [CN + b for b in ORES + ["tech_bench", "ripperdoc_chair"]])
tag("minecraft", "block", "needs_stone_tool", [CN + b for b in ORES[:2]])
tag("minecraft", "block", "needs_diamond_tool", [CN + b for b in ORES[2:]])
for kind in ("block", "item"):
    tag("c", kind, "ores", [f"#c:ores/{m}" for m in ("scrap", "chrome")])
    tag("c", kind, "ores/scrap", [CN + b for b in ORES[:2]]); tag("c", kind, "ores/chrome", [CN + b for b in ORES[2:]])
tag("c", "item", "ingots", ["#c:ingots/chrome"]); tag("c", "item", "ingots/chrome", [INGOT])
tag("c", "item", "raw_materials", ["#c:raw_materials/chrome"]); tag("c", "item", "raw_materials/chrome", [CN + "raw_chrome"])

# ---- Ore generation (only in newly explored land) -------------------------------------------------------------------
def vein(name, size, per_chunk, height, hide):
    """size is the most blocks in a vein, hide is the chance to skip blocks next to air."""
    match = lambda t: {"predicate_type": "minecraft:tag_match", "tag": MC + t}
    low, high = {"state": CN + "deepslate_" + name}, {"state": CN + name}
    cn(f"worldgen/feature/{name}", {"type": "minecraft:ore", "size": size, "discard_chance_on_air_exposure": hide, "targets": [
        {**high, "target": match("stone_ore_replaceables")}, {**low, "target": match("deepslate_ore_replaceables")},
        {**high, "target": {"predicate_type": "minecraft:all_of", "rules": [{"predicate_type": "minecraft:height_match", "min_inclusive": 4, "max_inclusive": 2031}, match("height_specific_ore_replaceables")]}},
        {**low, "target": match("height_specific_ore_replaceables")}]})
    cn(f"worldgen/placed_feature/{name}", {"feature": CN + name, "placement": [{"type": "minecraft:count", "count": per_chunk}, {"type": "minecraft:in_square"}, {"type": "minecraft:height_range", "height": height}, {"type": "minecraft:biome"}]})
    cn(f"forge/biome_modifier/{name}", {"type": "forge:add_features", "biomes": "#minecraft:is_overworld", "features": CN + name, "step": "underground_ores"})
vein("scrap_ore", 7, 9, {"type": "minecraft:trapezoid", "min_inclusive": {"absolute": -16}, "max_inclusive": {"absolute": 80}}, 0)
vein("chrome_ore", 4, 8, {"type": "minecraft:trapezoid", "min_inclusive": {"above_bottom": -56}, "max_inclusive": {"above_bottom": 56}}, .5)

# ---- Loot added to chests and mobs ----------------------------------------------------------------------------------
LOOT = []
def loot(name, item, low, high, chance, tables, killed=False):
    where = {"type": "minecraft:any_of", "terms": [{"type": "forge:loot_table_id", "loot_table_id": MC + t} for t in tables]}
    cn(f"loot_modifiers/{name}", {"type": "chromeneon:add_item", "conditions": [where] + ([{"type": "minecraft:killed_by_player"}] if killed else []), "item": {"id": item}, "min": low, "max": high, "chance": chance}); LOOT.append(CN + name)
JUNK = ["chests/" + c for c in ("simple_dungeon", "abandoned_mineshaft", "stronghold_corridor", "stronghold_crossing", "shipwreck_supply", "pillager_outpost", "nether_bridge", "bastion_other", "woodland_mansion", "village/village_toolsmith", "village/village_weaponsmith")]
RICH = ["chests/" + c for c in ("ancient_city", "end_city_treasure", "bastion_treasure", "stronghold_library", "woodland_mansion")]
loot("chest_scrap", SCRAP, 3, 8, .60, JUNK); loot("chest_circuit", CIRCUIT, 1, 3, .30, JUNK + RICH); loot("chest_chrome", CN + "raw_chrome", 1, 2, .20, RICH)
loot("mob_scrap", SCRAP, 1, 2, .15, ["entities/" + m for m in ("zombie", "husk", "drowned", "zombie_villager", "skeleton", "stray", "bogged", "pillager", "vindicator")], True)
loot("mob_circuit", CIRCUIT, 1, 1, .06, ["entities/" + m for m in ("pillager", "vindicator", "evoker", "witch")], True)
dump("data/forge/loot_modifiers/global_loot_modifiers.json", {"replace": False, "entries": LOOT})

# ---- Goals: a page in the Advancements screen that walks you through the mod ------------------------------------------
LANG = {}
def goal(name, icon, parent, title, text, item=None, frame="task", when=None):
    data = {"display": {"icon": {"id": CN + icon}, "title": {"translate": f"advancements.chromeneon.{name}.title"}, "description": {"translate": f"advancements.chromeneon.{name}.text"}, "frame": frame},
            "criteria": {"got": when or {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": CN + (item or icon)}]}}}, "requirements": [["got"]]}
    if parent: data["parent"] = f"chromeneon:main/{parent}"
    else: data["display"].update(background="minecraft:gui/advancements/backgrounds/stone", announce_to_chat=False)
    cn(f"advancement/main/{name}", data); LANG[f"advancements.chromeneon.{name}.title"] = title; LANG[f"advancements.chromeneon.{name}.text"] = text
goal("root", "scrap", None, "Chrome & Neon", "Find scrap: mine it, loot it, or take it off someone")
goal("circuit", "circuit", "root", "Wired", "Turn scrap, copper, redstone and gold into a circuit")
goal("tech_bench", "tech_bench", "circuit", "Open for Business", "Build a Tech Bench")
goal("raw_chrome", "raw_chrome", "tech_bench", "Something Shiny", "Mine chrome near the bottom of the world with a diamond pickaxe")
goal("ripperdoc_chair", "ripperdoc_chair", "tech_bench", "bout time i chromed the f*** up", "Sit in a Ripperdoc Chair",
     when={"trigger": "minecraft:started_riding", "conditions": {"player": {"type": "minecraft:entity_properties", "entity": "this", "predicate": {"minecraft:vehicle": {"minecraft:entity_type": CN + "chair_seat"}}}}})
goal("chrome_alloy", "chrome_alloy", "raw_chrome", "More Metal Than Most", "Forge chrome alloy from chrome, netherite scrap and a circuit", frame="goal")

SYSTEMS = {"cortex": ("Cortex", "Focus and memory"), "eyes": ("Eyes", "Sight and scanning"), "heart": ("Heart", "Blood and healing"), "immune": ("Immune System", "Fighting off poison"),
           "nerves": ("Nervous System", "Reflexes"), "skin": ("Skin", "Armour under the armour"), "operating_system": ("Operating System", "One big power, like a Sandevistan"), "skeleton": ("Skeleton", "Tougher bones"),
           "hands": ("Hands", "Grip and aim"), "arms": ("Arms", "Built-in weapons"), "legs": ("Legs", "Jumping and running")}

# ---- Text -----------------------------------------------------------------------------------------------------------
path = f"{ROOT}/assets/chromeneon/lang/en_us.json"; text = json.load(open(path)); text = {k: v for k, v in text.items() if not k.startswith("gui.chromeneon.chair")}; text.update(LANG); text.update({
    "item.chromeneon.scrap": "Scrap", "item.chromeneon.circuit": "Circuit Board", "item.chromeneon.raw_chrome": "Raw Chrome", "item.chromeneon.chrome_ingot": "Chrome Ingot", "item.chromeneon.chrome_alloy": "Chrome Alloy",
    "block.chromeneon.scrap_ore": "Scrap Ore", "block.chromeneon.deepslate_scrap_ore": "Deepslate Scrap Ore", "block.chromeneon.chrome_ore": "Chrome Ore", "block.chromeneon.deepslate_chrome_ore": "Deepslate Chrome Ore",
    "block.chromeneon.tech_bench": "Tech Bench", "block.chromeneon.ripperdoc_chair": "Ripperdoc Chair", "block.chromeneon.ripperdoc_chair.taken": "Someone is already in the chair",
    "gui.chromeneon.tech_bench.make": "FABRICATE", "gui.chromeneon.tech_bench.working": "WORKING", "gui.chromeneon.tech_bench.full": "OUTPUT FULL", "gui.chromeneon.tech_bench.makes": "x%s  %ss",
    "gui.chromeneon.chair.title": "CYBERWARE", "gui.chromeneon.chair.empty": "Empty", "gui.chromeneon.chair.hint": "Drag to turn", **{k: v for name, (title, about) in SYSTEMS.items() for k, v in ((f"cyberware.chromeneon.{name}", title), (f"cyberware.chromeneon.{name}.about", about))},
    "entity.chromeneon.chair_seat": "Ripperdoc Chair",
    "subtitles.chromeneon.bench.work": "Tech Bench welds", "subtitles.chromeneon.bench.done": "Tech Bench finishes", "subtitles.chromeneon.chair.sit": "Ripperdoc Chair lowers"})
json.dump(text, open(path, "w"), indent=2)
path = f"{ROOT}/assets/chromeneon/sounds.json"; s = json.load(open(path)); one = lambda f, sub=None: {**({"subtitle": f"subtitles.chromeneon.{sub}"} if sub else {}), "sounds": [CN + f]}
s.update({"block.tech_bench.work": one("block/bench_work", "bench.work"), "block.tech_bench.done": one("block/bench_done", "bench.done"), "block.ripperdoc_chair.sit": one("block/chair_sit", "chair.sit"), "ui.click": one("ui_click")})
json.dump(s, open(path, "w"), indent=2); print("data made")
