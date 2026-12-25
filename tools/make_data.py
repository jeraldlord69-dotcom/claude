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
def blueprint(name, tab, seconds, costs, result, count=1, station="tech_bench", order=[0]):
    """Blueprints are listed in the order they are written here."""
    assert 1 <= len(costs) <= 6, name; order[0] += 10
    cn(f"recipe/{station}/{name}", {"type": "chromeneon:station", "station": CN + station, "tab": tab, "order": order[0], "ticks": seconds * 20,
        "costs": [{"item": mc(i), "count": n} for i, n in costs.items()], "result": {"id": mc(result), "count": count}})

SCRAP, CIRCUIT, INGOT, ALLOY = CN + "scrap", CN + "circuit", CN + "chrome_ingot", CN + "chrome_alloy"
# Everything you need is made from vanilla materials
shaped("tech_bench", ["CRC", "IWI", "III"], {"C": "copper_ingot", "R": "redstone", "I": "iron_ingot", "W": "crafting_table"})
shaped("neuroblocker", [" A ", "RCR", " B "], {"A": "amethyst_shard", "R": "redstone", "C": "golden_carrot", "B": "glass_bottle"}, unlock="amethyst_shard")
# Rounds can be made anywhere, so you never have to run home for them. A Tech Bench makes more at once
shaped("pistol_rounds", ["C", "G"], {"C": "copper_ingot", "G": "gunpowder"}, 8, "gunpowder", "equipment")
shaped("shotgun_shells", ["N", "P", "G"], {"N": "iron_nugget", "P": "paper", "G": "gunpowder"}, 4, "gunpowder", "equipment")
shaped("smart_rounds", ["QR", "CG"], {"Q": "quartz", "R": "redstone", "C": "copper_ingot", "G": "gunpowder"}, 12, "gunpowder", "equipment")
smelt("chrome_ingot", "raw_chrome", "chrome_ingot", 1.2, 200)
for o in ("chrome_ore", "deepslate_chrome_ore"): smelt(f"chrome_ingot_{o}", o, "chrome_ingot", 1.2, 200)

blueprint("ripperdoc_chair", "gear", 12, {"iron_ingot": 8, "copper_ingot": 8, "redstone": 8, "leather": 4, "diamond": 2}, CN + "ripperdoc_chair")
blueprint("neuroblocker", "gear", 6, {"glass_bottle": 3, "golden_carrot": 2, "amethyst_shard": 2, "redstone": 4}, CN + "neuroblocker", 3)

# Each tier is an upgrade: it uses up the tier below it
def tiers(name, prices, seconds):
    for t, price in enumerate(prices): blueprint(f"{name}_{t + 1}", "implants", seconds[t], {**({CN + f"{name}_{t}": 1} if t else {}), **price}, CN + f"{name}_{t + 1}")
tiers("kiroshi", [
    {"copper_ingot": 8, "redstone": 4, "glass": 2, "amethyst_shard": 2},
    {"iron_ingot": 8, "redstone": 8, "glass": 4, "ender_pearl": 2},
    {"gold_ingot": 10, "redstone": 12, "quartz": 8, "spyglass": 1},
    {"diamond": 6, "ender_eye": 4, "glowstone": 4, "gold_ingot": 4},
    {"netherite_ingot": 1, "diamond": 8, "ender_eye": 6, "echo_shard": 1}], [6, 8, 10, 14, 20])
tiers("sandevistan", [
    {"copper_ingot": 16, "redstone": 16, "clock": 2, "ender_pearl": 2, "sugar": 8},
    {"iron_ingot": 16, "redstone": 24, "clock": 2, "ender_pearl": 4},
    {"gold_ingot": 20, "quartz": 16, "clock": 4, "blaze_rod": 4},
    {"diamond": 10, "blaze_rod": 6, "ender_eye": 6, "ghast_tear": 2},
    {"netherite_ingot": 2, "diamond": 12, "ender_eye": 8, "echo_shard": 4}], [10, 12, 15, 20, 30])
tiers("reinforced_tendons", [
    {"copper_ingot": 8, "redstone": 4, "string": 6, "slime_ball": 2},
    {"iron_ingot": 10, "redstone": 8, "slime_ball": 4, "feather": 6},
    {"gold_ingot": 12, "quartz": 8, "piston": 2, "slime_ball": 6},
    {"diamond": 6, "gold_ingot": 6, "blaze_rod": 3, "phantom_membrane": 3},
    {"netherite_ingot": 1, "diamond": 8, "breeze_rod": 4, "echo_shard": 1}], [6, 8, 10, 14, 20])
tiers("gorilla_arms", [
    {"copper_ingot": 20, "redstone": 12, "piston": 2, "leather": 4},
    {"iron_ingot": 24, "redstone": 16, "piston": 4},
    {"gold_ingot": 20, "quartz": 12, "piston": 6, "magma_cream": 4},
    {"diamond": 12, "obsidian": 8, "blaze_rod": 5, "piston": 8},
    {"netherite_ingot": 2, "diamond": 12, "crying_obsidian": 8, "echo_shard": 2}], [10, 12, 15, 20, 30])
tiers("mantis_blades", [
    {"copper_ingot": 16, "redstone": 12, "flint": 8, "spider_eye": 4},
    {"iron_ingot": 20, "redstone": 16, "spider_eye": 6, "ender_pearl": 2},
    {"gold_ingot": 18, "quartz": 16, "blaze_rod": 3, "ender_pearl": 4},
    {"diamond": 12, "blaze_rod": 5, "ender_eye": 4, "ghast_tear": 1},
    {"netherite_ingot": 2, "diamond": 12, "ender_eye": 6, "echo_shard": 3}], [10, 12, 15, 20, 30])

blueprint("pistol", "weapons", 8, {"iron_ingot": 10, "copper_ingot": 6, "redstone": 4, "flint": 2}, CN + "pistol")
blueprint("shotgun", "weapons", 12, {"iron_ingot": 16, "gold_ingot": 6, "piston": 2, "redstone": 8}, CN + "shotgun")
blueprint("smart_rifle", "weapons", 20, {"iron_ingot": 12, "gold_ingot": 8, "diamond": 4, "quartz": 8, "ender_eye": 2, "spyglass": 1}, CN + "smart_rifle")
blueprint("katana", "weapons", 20, {"diamond": 5, "iron_ingot": 8, "blaze_rod": 2, "leather": 4, "netherite_scrap": 1}, CN + "katana")
blueprint("pistol_rounds", "weapons", 3, {"gunpowder": 2, "copper_ingot": 2}, CN + "pistol_rounds", 24)
blueprint("shotgun_shells", "weapons", 3, {"gunpowder": 2, "paper": 2, "iron_nugget": 2}, CN + "shotgun_shells", 10)
blueprint("smart_rounds", "weapons", 4, {"gunpowder": 2, "copper_ingot": 2, "quartz": 2, "redstone": 2}, CN + "smart_rounds", 32)

# Scrap, circuits and chrome are bonus loot: they turn into vanilla materials
blueprint("iron_ingot", "recycle", 2, {SCRAP: 5}, "iron_ingot")
blueprint("copper_ingot", "recycle", 2, {SCRAP: 3}, "copper_ingot")
blueprint("gold_ingot", "recycle", 3, {CIRCUIT: 2}, "gold_ingot")
blueprint("diamond", "recycle", 5, {INGOT: 1}, "diamond")
blueprint("netherite_scrap", "recycle", 8, {ALLOY: 1}, "netherite_scrap")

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

tag("minecraft", "damage_type", "bypasses_armor", [CN + k for k in ("cyberpsychosis", "surgery", "bleeding")])
for kind in ("cyberpsychosis", "surgery", "bleeding"): cn(f"damage_type/{kind}", {"exhaustion": 0.0, "message_id": f"chromeneon.{kind}", "scaling": "never"})
cn("damage_type/bullet", {"exhaustion": 0.1, "message_id": "chromeneon.bullet", "scaling": "when_caused_by_living_non_player"})
for kind in ("is_projectile", "bypasses_cooldown", "no_knockback"): tag("minecraft", "damage_type", kind, [CN + k for k in (["cyberpsychosis", "surgery", "bleeding"] if kind == "no_knockback" else []) + ["bullet"]])   # Bullet.java pushes things back itself
GUNS = [CN + g for g in ("pistol", "shotgun", "smart_rifle")]
tag("minecraft", "item", "swords", [CN + "katana"])
for kind in ("durability", "vanishing"): tag("minecraft", "item", f"enchantable/{kind}", GUNS)
tag("chromeneon", "entity_type", "resists_slowed_time", [MC + b for b in ("ender_dragon", "wither", "warden", "elder_guardian")])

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
ARMED = ["chests/" + c for c in ("simple_dungeon", "abandoned_mineshaft", "pillager_outpost", "stronghold_corridor", "woodland_mansion", "village/village_weaponsmith")]
loot("chest_pistol_rounds", CN + "pistol_rounds", 6, 16, .25, ARMED); loot("chest_shotgun_shells", CN + "shotgun_shells", 3, 8, .15, ARMED)
dump("data/forge/loot_modifiers/global_loot_modifiers.json", {"replace": False, "entries": LOOT})

# ---- Goals: a page in the Advancements screen that walks you through the mod ------------------------------------------
LANG = {}
def goal(name, icon, parent, title, text, item=None, frame="task", when=None, got="got"):
    data = {"display": {"icon": {"id": CN + icon}, "title": {"translate": f"advancements.chromeneon.{name}.title"}, "description": {"translate": f"advancements.chromeneon.{name}.text"}, "frame": frame},
            "criteria": {got: when or {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": CN + (item or icon)}]}}}, "requirements": [[got]]}
    if parent: data["parent"] = f"chromeneon:main/{parent}"
    else: data["display"].update(background="minecraft:gui/advancements/backgrounds/stone", announce_to_chat=False)
    cn(f"advancement/main/{name}", data); LANG[f"advancements.chromeneon.{name}.title"] = title; LANG[f"advancements.chromeneon.{name}.text"] = text
any_of = lambda *items: {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": [mc(i) for i in items]}]}}
goal("root", "sandevistan_5", None, "Chrome & Neon", "Dig up some redstone. Every edgerunner starts small", when=any_of("redstone"))
goal("tech_bench", "tech_bench", "root", "Open for Business", "Build a Tech Bench")
goal("kiroshi", "kiroshi_1", "tech_bench", "Second Sight", "Make a pair of Kiroshi Optics", when=any_of(*[CN + f"kiroshi_{t}" for t in range(1, 6)]))
goal("ripperdoc_chair", "ripperdoc_chair", "tech_bench", "bout time i chromed the f*** up", "Sit in a Ripperdoc Chair",
     when={"trigger": "minecraft:started_riding", "conditions": {"player": {"type": "minecraft:entity_properties", "entity": "this", "predicate": {"minecraft:vehicle": {"minecraft:entity_type": CN + "chair_seat"}}}}})
goal("sandevistan", "sandevistan_1", "ripperdoc_chair", "A rudimentary implant", "Get a Sandevistan fitted in a Ripperdoc Chair", when={"trigger": "minecraft:impossible"}, got="fitted")  # given by Cyberware.java
goal("reinforced_tendons", "reinforced_tendons_1", "ripperdoc_chair", "Spring in Your Step", "Get Reinforced Tendons fitted in a Ripperdoc Chair", when={"trigger": "minecraft:impossible"}, got="fitted")
goal("gorilla_arms", "gorilla_arms_1", "ripperdoc_chair", "Firm Handshake", "Get Gorilla Arms fitted in a Ripperdoc Chair", when={"trigger": "minecraft:impossible"}, got="fitted")
goal("mantis_blades", "mantis_blades_1", "ripperdoc_chair", "Something Up Your Sleeve", "Get Mantis Blades fitted in a Ripperdoc Chair", when={"trigger": "minecraft:impossible"}, got="fitted")
goal("neuroblocker", "neuroblocker", "ripperdoc_chair", "Stay Human", "Make a Neuroblocker before you need one")
goal("best_implant", "kiroshi_5", "sandevistan", "Legend of the City", "Make any implant at tier 5", frame="challenge", when=any_of(*[CN + f"{n}_5" for n in ("kiroshi", "sandevistan", "reinforced_tendons", "gorilla_arms", "mantis_blades")]))
goal("pistol", "pistol", "tech_bench", "Say Hello", "Make a Pistol. Don't forget the rounds")
goal("shotgun", "shotgun", "pistol", "Mind the Door", "Make a Shotgun")
goal("smart_rifle", "smart_rifle", "pistol", "Point and Relax", "Make a Smart Rifle, and let the rounds do the aiming")
goal("katana", "katana", "tech_bench", "Cutting Edge", "Make a Katana")
goal("deflect", "katana", "katana", "Return to Sender", "Send an arrow or a bullet back with a Katana", when={"trigger": "minecraft:impossible"}, got="deflected")  # given by KatanaItem.java
goal("raw_chrome", "raw_chrome", "tech_bench", "Something Shiny", "Mine chrome near the bottom of the world. It recycles into diamonds")

SYSTEMS = {"cortex": ("Cortex", "Focus and memory"), "eyes": ("Eyes", "Sight and scanning"), "heart": ("Heart", "Blood and healing"), "immune": ("Immune System", "Fighting off poison"),
           "nerves": ("Nervous System", "Reflexes"), "skin": ("Skin", "Armour under the armour"), "operating_system": ("Operating System", "One big power, like a Sandevistan"), "skeleton": ("Skeleton", "Tougher bones"),
           "hands": ("Hands", "Grip and aim"), "arms": ("Arms", "Built-in weapons"), "legs": ("Legs", "Jumping and running")}

# ---- Text -----------------------------------------------------------------------------------------------------------
path = f"{ROOT}/assets/chromeneon/lang/en_us.json"; text = json.load(open(path)); text = {k: v for k, v in text.items() if not k.startswith(("gui.chromeneon.", "advancements.", "item.chromeneon.datashard", "hud.chromeneon.missing", "hud.chromeneon.scan"))}; text.update(LANG); text.update({
    "item.chromeneon.scrap": "Scrap", "item.chromeneon.circuit": "Circuit Board", "item.chromeneon.raw_chrome": "Raw Chrome", "item.chromeneon.chrome_ingot": "Chrome Ingot", "item.chromeneon.chrome_alloy": "Chrome Alloy",
    "block.chromeneon.scrap_ore": "Scrap Ore", "block.chromeneon.deepslate_scrap_ore": "Deepslate Scrap Ore", "block.chromeneon.chrome_ore": "Chrome Ore", "block.chromeneon.deepslate_chrome_ore": "Deepslate Chrome Ore",
    "block.chromeneon.tech_bench": "Tech Bench", "block.chromeneon.ripperdoc_chair": "Ripperdoc Chair", "block.chromeneon.ripperdoc_chair.taken": "Someone is already in the chair",
    "gui.chromeneon.tech_bench.make": "Fabricate", "gui.chromeneon.tech_bench.working": "Working", "gui.chromeneon.tech_bench.full": "Output full", "gui.chromeneon.tech_bench.makes": "%s s, makes %s",
    "gui.chromeneon.tech_bench.have": "You have %s of %s", "gui.chromeneon.tech_bench.tab.implants": "Implants", "gui.chromeneon.tech_bench.tab.weapons": "Weapons", "gui.chromeneon.tech_bench.tab.gear": "Gear", "gui.chromeneon.tech_bench.tab.recycle": "Recycle scrap and chrome",
    "item.chromeneon.datashard": "Datashard", "item.chromeneon.datashard.tooltip": "An old scanner. Kiroshi Optics do its job now", "item.chromeneon.datashard.retired": "Scanning is built into Kiroshi Optics now. Fit a pair in a Ripperdoc Chair",
    "item.chromeneon.pistol": "Pistol", "item.chromeneon.shotgun": "Shotgun", "item.chromeneon.smart_rifle": "Smart Rifle", "item.chromeneon.katana": "Katana",
    "item.chromeneon.pistol_rounds": "Pistol Rounds", "item.chromeneon.shotgun_shells": "Shotgun Shells", "item.chromeneon.smart_rounds": "Smart Rounds", "entity.chromeneon.bullet": "Bullet",
    "weapon.chromeneon.about.pistol": "Steady and simple. Rounds skip off walls at flat angles", "weapon.chromeneon.about.shotgun": "Deadly up close, harmless far away. You can shoot before it is full", "weapon.chromeneon.about.smart_rifle": "Its rounds steer towards the enemy in the brackets",
    "weapon.chromeneon.about.katana": "Hold %s to guard: arrows and bullets fly back where you look", "weapon.chromeneon.guard": "Guarding blocks %s%% of damage from the front",
    "weapon.chromeneon.loaded": "%s of %s rounds loaded", "weapon.chromeneon.damage": "%s damage", "weapon.chromeneon.pellets": "%s pellets, %s damage each", "weapon.chromeneon.rate": "%s shots a second", "weapon.chromeneon.range": "Full damage within %s blocks",
    "weapon.chromeneon.headshot": "Headshots do %s%% more", "weapon.chromeneon.uses": "Uses: %s", "weapon.chromeneon.keys": "%s: shoot, %s: aim, %s: reload",
    "key.chromeneon.reload": "Reload a gun", "hud.chromeneon.no_ammo": "Out of %s", "hud.chromeneon.reloading": "Reloading", "hud.chromeneon.reload": "%s to reload",
    "death.attack.chromeneon.bullet": "%1$s was shot by %2$s", "death.attack.chromeneon.bullet.item": "%1$s was shot by %2$s using %3$s", "death.attack.chromeneon.bullet.player": "%1$s was shot by %2$s",
    "subtitles.chromeneon.gunshot": "Gun fires", "subtitles.chromeneon.dry": "Gun clicks", "subtitles.chromeneon.reload": "Gun reloads", "subtitles.chromeneon.bullet": "Bullet hits", "subtitles.chromeneon.ricochet": "Bullet bounces off",
    "subtitles.chromeneon.katana": "Katana swings", "subtitles.chromeneon.katana.hit": "Katana cuts", "subtitles.chromeneon.katana.block": "Katana blocks", "subtitles.chromeneon.katana.draw": "Katana comes out",
    "item.chromeneon.neuroblocker": "Neuroblocker", "item.chromeneon.neuroblocker.restores": "Restores %s Humanity", "item.chromeneon.neuroblocker.cures": "Ends cyberpsychosis",
    **{f"item.chromeneon.{n}_{t + 1}": f"{title} {'I II III IV V'.split()[t]}" for n, title in (("kiroshi", "Kiroshi Optics"), ("sandevistan", "Sandevistan"), ("reinforced_tendons", "Reinforced Tendons"), ("gorilla_arms", "Gorilla Arms"), ("mantis_blades", "Mantis Blades")) for t in range(5)},
    **{f"tier.chromeneon.{n}": n.capitalize() for n in ("copper", "iron", "gold", "diamond", "netherite")},
    "implant.chromeneon.tier": "Tier %s of 5 (%s), goes in: %s", "implant.chromeneon.strain": "Takes %s Humanity while fitted", "implant.chromeneon.cost": "Each use costs up to %s Humanity",
    "implant.chromeneon.scan_range": "Outlines enemies within %s blocks, even through walls", "implant.chromeneon.scan_time": "%s: scan to see names for %s s", "implant.chromeneon.scan_wait": "Scan again after %s s",
    "implant.chromeneon.toggle": "%s: switches it on and off", "implant.chromeneon.cooldown": "Cooldown: %s s", "implant.chromeneon.night": "Night vision for %s s per charge",
    "implant.chromeneon.night_always": "Night vision never runs out", "implant.chromeneon.shows_health": "Scans also show health", "implant.chromeneon.world_speed": "The world runs at %s%% speed", "implant.chromeneon.run": "You run %s%% faster",
    "implant.chromeneon.lasts": "Lasts up to %s s", "implant.chromeneon.reach": "Reaches %s blocks",
    "implant.chromeneon.air_jump": "%s in mid-air: jump once more", "implant.chromeneon.air_jumps": "%s in mid-air: jump twice more", "implant.chromeneon.jump_height": "Lifts you another %s blocks", "implant.chromeneon.soft_landing": "You can fall %s blocks further unhurt",
    "implant.chromeneon.fall_limit": "Won't work after falling more than %s blocks", "implant.chromeneon.empty_hand": "Punch with an empty hand", "implant.chromeneon.damage": "%s attack damage", "implant.chromeneon.speed": "%s attack speed", "implant.chromeneon.knockback": "%s knockback",
    "implant.chromeneon.wave": "Full punches also hit everything within %s blocks", "implant.chromeneon.blades": "%s: blades out or in. They need an empty hand", "implant.chromeneon.bleed": "Full hits cause bleeding for %s s", "implant.chromeneon.leap": "%s: leap at an enemy up to %s blocks away, every %s s",
    "effect.chromeneon.bleeding": "Bleeding", "death.attack.chromeneon.bleeding": "%1$s bled out", "death.attack.chromeneon.bleeding.player": "%1$s bled out while fighting %2$s", "key.chromeneon.blades": "Mantis Blades", "hud.chromeneon.slowed_by": "%s is using a Sandevistan",
    "hud.chromeneon.missing.reinforced_tendons": "You need Reinforced Tendons for that", "hud.chromeneon.missing.gorilla_arms": "You need Gorilla Arms for that", "hud.chromeneon.missing.mantis_blades": "You need Mantis Blades for that",
    "subtitles.chromeneon.tendons": "Tendons snap", "subtitles.chromeneon.gorilla": "Steel fist slams", "subtitles.chromeneon.blades": "Blades unfold", "subtitles.chromeneon.blades.in": "Blades fold away", "subtitles.chromeneon.cut": "Blades cut", "subtitles.chromeneon.leap": "Someone leaps",
    "key.category.chromeneon.implants": "Chrome & Neon", "key.chromeneon.scan": "Scan (Kiroshi Optics)", "key.chromeneon.night_vision": "Night vision (Kiroshi Optics)", "key.chromeneon.sandevistan": "Sandevistan", "key.chromeneon.settings": "Effect settings",
    "settings.chromeneon.title": "Chrome & Neon settings", "settings.chromeneon.reduce_flashing": "Reduce flashing", "settings.chromeneon.reduce_flashing.about": "Removes flicker, glitches, shaking and zoom kicks. Colours stay, but nothing jumps around",
    "settings.chromeneon.effects": "Effect detail", "settings.chromeneon.effects.about": "How many afterimages, sparks and lights to draw. Lower it if the game feels slow", "settings.chromeneon.effects.full": "Full", "settings.chromeneon.effects.reduced": "Reduced", "settings.chromeneon.effects.minimal": "Minimal",
    "settings.chromeneon.screen_effects": "Screen effects", "settings.chromeneon.screen_effects.about": "Colour, blur and glitch effects over the whole screen, and the frame around a scan",
    "hud.chromeneon.missing.kiroshi": "You need Kiroshi Optics for that", "hud.chromeneon.missing.sandevistan": "You need a Sandevistan for that",
    "hud.chromeneon.scan.found": "Enemies found: %s", "hud.chromeneon.scan.clear": "No enemies in range", "hud.chromeneon.psychosis": "Cyberpsychosis", "hud.chromeneon.psychosis.help": "Use a Neuroblocker",
    "death.attack.chromeneon.cyberpsychosis": "%1$s lost their mind to the chrome", "death.attack.chromeneon.cyberpsychosis.player": "%1$s lost their mind to the chrome while fighting %2$s",
    "death.attack.chromeneon.surgery": "%1$s didn't survive the ripperdoc", "death.attack.chromeneon.surgery.player": "%1$s didn't survive the ripperdoc while fighting %2$s",
    "commands.chromeneon.humanity": "Humanity is now %s (your limit is %s)", "commands.chromeneon.refresh": "All implants are ready and your Humanity is full", "entity.chromeneon.time_field": "Slowed Time",
    "gui.chromeneon.chair.remove": "Remove", "gui.chromeneon.chair.none": "You are not carrying an implant for this", "gui.chromeneon.chair.make": "Make one at a Tech Bench", "gui.chromeneon.chair.soon": "No implants for this yet",
    "gui.chromeneon.chair.too_much": "Your mind can't take that much", "gui.chromeneon.chair.humanity": "Humanity",
    "subtitles.chromeneon.sandevistan.start": "Time slows down", "subtitles.chromeneon.sandevistan.end": "Time speeds up", "subtitles.chromeneon.ready": "Implant ready", "subtitles.chromeneon.optics": "Optics switch", "subtitles.chromeneon.surgery": "Surgery",
    "subtitles.chromeneon.neuroblocker": "Neuroblocker hisses", "subtitles.chromeneon.psychosis": "A mind breaks", "subtitles.chromeneon.glitch": "Static crackles",
    "gui.chromeneon.chair.title": "Cyberware", "gui.chromeneon.chair.empty": "Empty", "gui.chromeneon.chair.hint": "Drag to turn", **{k: v for name, (title, about) in SYSTEMS.items() for k, v in ((f"cyberware.chromeneon.{name}", title), (f"cyberware.chromeneon.{name}.about", about))},
    "entity.chromeneon.chair_seat": "Ripperdoc Chair",
    "subtitles.chromeneon.bench.work": "Tech Bench welds", "subtitles.chromeneon.bench.done": "Tech Bench finishes", "subtitles.chromeneon.chair.sit": "Ripperdoc Chair lowers"})
json.dump(text, open(path, "w"), indent=2)
path = f"{ROOT}/assets/chromeneon/sounds.json"; s = json.load(open(path)); one = lambda f, sub=None: {**({"subtitle": f"subtitles.chromeneon.{sub}"} if sub else {}), "sounds": [CN + f]}
s.update({"block.tech_bench.work": one("block/bench_work", "bench.work"), "block.tech_bench.done": one("block/bench_done", "bench.done"), "block.ripperdoc_chair.sit": one("block/chair_sit", "chair.sit"), "ui.click": one("ui_click"),
    "implant.sandevistan.start": one("implant/sandevistan_start", "sandevistan.start"), "implant.sandevistan.end": one("implant/sandevistan_end", "sandevistan.end"), "implant.ready": one("implant/ready", "ready"),
    "implant.tendons.jump": one("implant/tendon_jump", "tendons"), "implant.gorilla.punch": one("implant/gorilla_punch", "gorilla"), "implant.mantis.out": one("implant/mantis_out", "blades"), "implant.mantis.in": one("implant/mantis_in", "blades.in"), "implant.mantis.cut": one("implant/mantis_cut", "cut"), "implant.mantis.leap": one("implant/mantis_leap", "leap"),
    "implant.optics.on": one("implant/optics_on", "optics"), "implant.optics.off": one("implant/optics_off", "optics"), "implant.fit": one("implant/fit", "surgery"), "implant.remove": one("implant/remove", "surgery"),
    "item.neuroblocker.use": one("item/neuroblocker_use", "neuroblocker"), "humanity.psychosis": one("implant/psychosis", "psychosis"), "humanity.glitch": one("implant/glitch", "glitch")})
s.update({"weapon.pistol.fire": one("weapon/pistol_fire", "gunshot"), "weapon.shotgun.fire": one("weapon/shotgun_fire", "gunshot"), "weapon.smart_rifle.fire": one("weapon/smart_fire", "gunshot"), "weapon.dry": one("weapon/dry", "dry"), "weapon.smart_rifle.lock": one("weapon/smart_lock"),
    "weapon.magazine.out": one("weapon/mag_out", "reload"), "weapon.magazine.in": one("weapon/mag_in", "reload"), "weapon.rack": one("weapon/rack", "reload"), "weapon.shell": one("weapon/shell_in", "reload"), "weapon.pump": one("weapon/pump", "reload"),
    "weapon.bullet.hit": one("weapon/bullet_hit", "bullet"), "weapon.bullet.ricochet": one("weapon/ricochet", "ricochet"), "weapon.hit": one("weapon/hit"), "weapon.headshot": one("weapon/headshot"),
    "weapon.katana.swing": one("weapon/katana_swing", "katana"), "weapon.katana.cut": one("weapon/katana_cut", "katana.hit"), "weapon.katana.block": one("weapon/katana_block", "katana.block"), "weapon.katana.deflect": one("weapon/katana_deflect", "katana.block"), "weapon.katana.draw": one("weapon/katana_draw", "katana.draw")})
json.dump(s, open(path, "w"), indent=2); print("data made")
