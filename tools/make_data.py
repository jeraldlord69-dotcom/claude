"""Recipes, drops, world generation, loot and goals. This is the file to edit for balance. Run: python3 tools/make_data.py"""
import json, os, re
import city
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
def blueprint(name, tab, seconds, costs, result, count=1, station="tech_bench", order=[0]):
    """Blueprints are listed in the order they are written here."""
    assert 1 <= len(costs) <= 6, name; order[0] += 10
    cn(f"recipe/{station}/{name}", {"type": "chromeneon:station", "station": CN + station, "tab": tab, "order": order[0], "ticks": seconds * 20,
        "costs": [{"item": mc(i), "count": n} for i, n in costs.items()], "result": {"id": mc(result), "count": count}})

# The mod has no materials of its own: everything is made from vanilla ones
shaped("tech_bench", ["CRC", "IWI", "III"], {"C": "copper_ingot", "R": "redstone", "I": "iron_ingot", "W": "crafting_table"})
shaped("neuroblocker", [" A ", "RCR", " B "], {"A": "amethyst_shard", "R": "redstone", "C": "golden_carrot", "B": "glass_bottle"}, unlock="amethyst_shard")
# Rounds can be made anywhere, so you never have to run home for them. A Tech Bench makes more at once
shaped("pistol_rounds", ["C", "G"], {"C": "copper_ingot", "G": "gunpowder"}, 8, "gunpowder", "equipment")
shaped("shotgun_shells", ["N", "P", "G"], {"N": "iron_nugget", "P": "paper", "G": "gunpowder"}, 4, "gunpowder", "equipment")
shaped("smart_rounds", ["QR", "CG"], {"Q": "quartz", "R": "redstone", "C": "copper_ingot", "G": "gunpowder"}, 12, "gunpowder", "equipment")
shaped("heavy_rounds", ["I", "C", "G"], {"I": "iron_ingot", "C": "copper_ingot", "G": "gunpowder"}, 4, "gunpowder", "equipment")
blueprint("ripperdoc_chair", "gear", 12, {"iron_ingot": 8, "copper_ingot": 8, "redstone": 8, "leather": 4, "diamond": 2}, CN + "ripperdoc_chair")
blueprint("neuroblocker", "gear", 6, {"glass_bottle": 3, "golden_carrot": 2, "amethyst_shard": 2, "redstone": 4}, CN + "neuroblocker", 3)
# Grenades, medicine and boosters: what they do is in weapon/Grenade.java and item/SupplyItem.java. Name, text, seconds, price, how many
GRENADES = {
    "frag_grenade": ("Frag Grenade", "Up to 16 damage within 4 blocks", 5, {"iron_ingot": 4, "gunpowder": 4, "flint": 2}, 3), "flash_grenade": ("Flash Grenade", "Stuns and blinds everyone within 8 blocks for 4 seconds", 5, {"iron_ingot": 3, "gunpowder": 2, "glowstone_dust": 4}, 3),
    "emp_grenade": ("EMP Grenade", "Shuts down drones and people with implants for a moment, and burns their circuits", 7, {"copper_ingot": 6, "gunpowder": 2, "redstone": 8, "amethyst_shard": 1}, 3), "fire_grenade": ("Fire Grenade", "Breaks where it lands and burns there for 6 seconds", 6, {"glass_bottle": 3, "coal": 6, "gunpowder": 2, "blaze_powder": 1}, 3),
    "smoke_grenade": ("Smoke Grenade", "Nobody can see you in the cloud from more than 3 blocks away. Lasts 10 seconds", 5, {"iron_ingot": 2, "coal": 4, "paper": 3, "sugar": 3}, 3), "seeker_grenade": ("Seeker Grenade", "Flies to the closest enemy by itself. Up to 14 damage", 9, {"iron_ingot": 4, "gunpowder": 4, "redstone": 6, "ender_pearl": 1}, 2)}
SUPPLIES = {
    "first_aid": ("First Aid Inhaler", "4 hearts at once", 5, {"glass_bottle": 2, "sweet_berries": 6, "glistering_melon_slice": 1, "iron_nugget": 4}, 2), "slow_fix": ("Slow Fix", "Heals you bit by bit for 10 seconds", 5, {"glass_bottle": 2, "apple": 3, "golden_carrot": 1, "slime_ball": 1}, 2),
    "health_booster": ("Health Booster", "4 extra hearts for 3 minutes, or until they are gone", 8, {"glass_bottle": 3, "golden_apple": 1, "honey_bottle": 1}, 2), "ram_jolt": ("RAM Jolt", "Fills the RAM of your Cyberdeck", 6, {"glass_bottle": 3, "redstone": 8, "lapis_lazuli": 4, "amethyst_shard": 1}, 2),
    "sprint_booster": ("Sprint Booster", "Faster feet and hands for 3 minutes", 6, {"glass_bottle": 3, "sugar": 10, "feather": 4, "cocoa_beans": 4}, 2), "red_haze": ("Red Haze", "25% more damage for 30 seconds. Costs 15 Humanity", 10, {"glass_bottle": 3, "blaze_powder": 2, "nether_wart": 4, "fermented_spider_eye": 1}, 2)}
for name, (_, _, seconds, price, many) in (*GRENADES.items(), *SUPPLIES.items()): blueprint(name, "gear", seconds, price, CN + name, many)
shaped("noodle_cup", ["KEM", "WWW", " B "], {"K": "dried_kelp", "E": "egg", "M": "brown_mushroom", "W": "wheat", "B": "paper"}, 2, "wheat")
shaped("street_burger", ["B", "M", "B"], {"B": "bread", "M": "cooked_beef"}, 2, "cooked_beef")
shaped("street_skewer", ["C", "V", "S"], {"C": "cooked_chicken", "V": "carrot", "S": "stick"}, 2, "cooked_chicken")
shaped("volt_cola", ["SSS", "NBN", " G "], {"S": "sugar", "N": "iron_nugget", "B": "sweet_berries", "G": "glowstone_dust"}, 3, "sweet_berries")
blueprint("burner_phone", "gear", 8, {"iron_ingot": 4, "gold_ingot": 2, "redstone": 8, "amethyst_shard": 2, "paper": 1}, CN + "burner_phone")

# The city: paving, panels, neon. Slabs, stairs and walls are cut from the full block, like all others
B_ = "building"
shaped("wet_asphalt", ["GGG", "GCG", "GGG"], {"G": "gravel", "C": "coal"}, 8, "gravel", B_); shaped("road_line", ["GYG", "GCG", "GYG"], {"G": "gravel", "C": "coal", "Y": "yellow_dye"}, 6, "yellow_dye", B_)
shaped("concrete_panel", ["SSS", "SNS", "SSS"], {"S": "smooth_stone", "N": "iron_nugget"}, 8, "smooth_stone", B_); shaped("dark_panel", ["DDD", "DND", "DDD"], {"D": "cobbled_deepslate", "N": "iron_nugget"}, 8, "cobbled_deepslate", B_)
shaped("shutter", ["NNN", "SSS", "NNN"], {"N": "iron_nugget", "S": "smooth_stone"}, 6, "smooth_stone", B_); shaped("vent", ["NBN", "BSB", "NBN"], {"N": "iron_nugget", "B": "iron_bars", "S": "smooth_stone"}, 6, "iron_bars", B_)
shaped("steel_grate", ["BB", "BB"], {"B": "iron_bars"}, 4, "iron_bars", B_); shaped("pipe", ["NCN", "NCN", "NCN"], {"N": "iron_nugget", "C": "copper_ingot"}, 8, "copper_ingot", B_); shaped("antenna", ["R", "B", "I"], {"R": "redstone", "B": "iron_bars", "I": "iron_ingot"}, 3, "iron_bars", B_)
for tone, dye in (("warm", "orange_dye"), ("cold", "light_blue_dye")): shaped(tone + "_window", ["NGN", "GTG", "NDN"], {"N": "iron_nugget", "G": "glass_pane", "T": "torch", "D": dye}, 4, "glass_pane", B_)
shaped("snack_machine", ["IGI", "ICI", "IRI"], {"I": "iron_ingot", "G": "glass_pane", "C": "chest", "R": "redstone"}, 1, "iron_ingot", B_)
for colour, (_, _, dye) in city.NEON.items(): shaped(colour + "_neon_tube", ["PPP", "GDG", "PPP"], {"P": "glass_pane", "G": "glowstone_dust", "D": dye}, 8, "glowstone_dust", B_); shaped(colour + "_neon_sign", ["PPP", "GDG", "NNN"], {"P": "glass_pane", "G": "glowstone_dust", "D": dye, "N": "iron_nugget"}, 2, "glowstone_dust", B_)
for full, (_, wall) in city.FAMILIES.items():
    for kind, pattern, count in (("slab", ["###"], 6), ("stairs", ["#  ", "## ", "###"], 4)) + ((("wall", ["###", "###"], 6),) if wall else ()):
        shaped(f"{full}_{kind}", pattern, {"#": CN + full}, count, CN + full, B_)
        cn(f"recipe/{full}_{kind}_cut", {"type": "minecraft:stonecutting", "ingredient": CN + full, "result": {"id": f"{CN}{full}_{kind}", **({"count": 2} if kind == "slab" else {})}})

for colour, (_, _, dye) in city.NEON.items(): blueprint(f"{colour}_bike", "gear", 20, {"iron_ingot": 24, "copper_ingot": 16, "redstone": 16, "leather": 4, "diamond": 3, dye: 1}, f"{CN}{colour}_bike")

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

# From the brain down to the feet
tiers("newton_module", [
    {"copper_ingot": 8, "redstone": 6, "clock": 1, "string": 4},
    {"iron_ingot": 10, "redstone": 10, "clock": 1, "amethyst_shard": 4},
    {"gold_ingot": 10, "quartz": 10, "clock": 2, "ender_pearl": 2},
    {"diamond": 6, "ender_eye": 3, "quartz": 16, "breeze_rod": 1},
    {"netherite_ingot": 1, "diamond": 8, "ender_eye": 6, "echo_shard": 2}], [6, 8, 10, 14, 20])
tiers("berserk", [
    {"copper_ingot": 16, "redstone": 16, "rotten_flesh": 12, "spider_eye": 4},
    {"iron_ingot": 16, "redstone": 24, "magma_cream": 2, "spider_eye": 6},
    {"gold_ingot": 20, "magma_cream": 6, "blaze_rod": 4, "nether_wart": 8},
    {"diamond": 10, "blaze_rod": 6, "magma_cream": 8, "ghast_tear": 2},
    {"netherite_ingot": 2, "diamond": 12, "wither_skeleton_skull": 1, "echo_shard": 3}], [10, 12, 15, 20, 30])
tiers("second_heart", [
    {"copper_ingot": 12, "redstone": 16, "golden_apple": 1, "leather": 4},
    {"iron_ingot": 14, "redstone": 20, "golden_apple": 2, "slime_ball": 2},
    {"gold_ingot": 24, "quartz": 12, "ghast_tear": 1, "golden_apple": 2},
    {"diamond": 10, "ghast_tear": 2, "golden_apple": 4, "ender_eye": 3},
    {"netherite_ingot": 2, "diamond": 10, "totem_of_undying": 1, "echo_shard": 2}], [10, 12, 15, 20, 30])
tiers("blood_pump", [
    {"copper_ingot": 10, "redstone": 8, "glass": 4, "glistering_melon_slice": 2},
    {"iron_ingot": 10, "redstone": 12, "glass": 4, "glistering_melon_slice": 4},
    {"gold_ingot": 12, "piston": 1, "glistering_melon_slice": 6, "quartz": 6},
    {"diamond": 6, "ghast_tear": 1, "glistering_melon_slice": 8, "gold_ingot": 6},
    {"netherite_ingot": 1, "diamond": 8, "ghast_tear": 2, "echo_shard": 1}], [6, 8, 10, 14, 20])
tiers("heal_on_kill", [
    {"copper_ingot": 8, "redstone": 4, "apple": 4, "bone": 4},
    {"iron_ingot": 8, "redstone": 8, "honey_bottle": 1, "bone": 8},
    {"gold_ingot": 10, "golden_carrot": 4, "quartz": 6, "blaze_powder": 2},
    {"diamond": 5, "golden_apple": 1, "ghast_tear": 1, "gold_ingot": 6},
    {"netherite_ingot": 1, "diamond": 7, "golden_apple": 2, "ghast_tear": 1}], [6, 8, 10, 14, 20])
tiers("detoxifier", [
    {"copper_ingot": 8, "charcoal": 8, "milk_bucket": 1, "glass": 2},
    {"iron_ingot": 8, "charcoal": 12, "honey_bottle": 2, "redstone": 6},
    {"gold_ingot": 8, "fermented_spider_eye": 2, "honey_bottle": 3, "quartz": 6},
    {"diamond": 5, "ghast_tear": 1, "phantom_membrane": 2, "gold_ingot": 6},
    {"netherite_ingot": 1, "diamond": 6, "wither_rose": 1, "ghast_tear": 1}], [6, 8, 10, 14, 20])
tiers("kerenzikov", [
    {"copper_ingot": 12, "redstone": 12, "clock": 1, "rabbit_hide": 4},
    {"iron_ingot": 12, "redstone": 18, "clock": 1, "ender_pearl": 2},
    {"gold_ingot": 14, "quartz": 12, "clock": 2, "ender_pearl": 4},
    {"diamond": 8, "ender_eye": 4, "breeze_rod": 2, "blaze_rod": 2},
    {"netherite_ingot": 1, "diamond": 10, "breeze_rod": 4, "echo_shard": 2}], [8, 10, 12, 16, 24])
tiers("adreno_trigger", [
    {"copper_ingot": 8, "redstone": 6, "sugar": 12, "glass": 2},
    {"iron_ingot": 8, "redstone": 10, "sugar": 16, "cocoa_beans": 8},
    {"gold_ingot": 10, "glowstone_dust": 12, "sugar": 24, "blaze_powder": 2},
    {"diamond": 5, "breeze_rod": 1, "glowstone_dust": 24, "blaze_rod": 2},
    {"netherite_ingot": 1, "diamond": 7, "breeze_rod": 3, "blaze_rod": 4}], [6, 8, 10, 14, 20])
tiers("subdermal_armor", [
    {"copper_ingot": 20, "leather": 6, "redstone": 6, "flint": 4},
    {"iron_ingot": 24, "leather": 6, "redstone": 10, "turtle_scute": 1},
    {"gold_ingot": 16, "iron_ingot": 16, "obsidian": 4, "quartz": 8},
    {"diamond": 12, "obsidian": 8, "turtle_scute": 2, "shulker_shell": 1},
    {"netherite_ingot": 2, "diamond": 14, "shulker_shell": 2, "crying_obsidian": 6}], [8, 10, 12, 16, 24])
tiers("optical_camo", [
    {"copper_ingot": 14, "redstone": 14, "glass": 16, "amethyst_shard": 6},
    {"iron_ingot": 14, "tinted_glass": 4, "amethyst_shard": 10, "redstone": 16},
    {"gold_ingot": 16, "phantom_membrane": 3, "tinted_glass": 6, "quartz": 12},
    {"diamond": 10, "phantom_membrane": 6, "ender_eye": 4, "prismarine_crystals": 8},
    {"netherite_ingot": 2, "diamond": 10, "echo_shard": 3, "ender_eye": 6}], [10, 12, 15, 20, 30])
tiers("shock_n_awe", [
    {"copper_ingot": 24, "redstone": 12, "lightning_rod": 1, "string": 4},
    {"copper_ingot": 32, "iron_ingot": 10, "redstone": 20, "lightning_rod": 2},
    {"gold_ingot": 14, "copper_block": 4, "quartz": 10, "blaze_powder": 4},
    {"diamond": 8, "blaze_rod": 3, "breeze_rod": 1, "copper_block": 6},
    {"netherite_ingot": 1, "diamond": 9, "breeze_rod": 4, "echo_shard": 1}], [8, 10, 12, 16, 24])
tiers("titanium_bones", [
    {"copper_ingot": 14, "bone": 12, "redstone": 6, "iron_nugget": 12},
    {"iron_ingot": 18, "bone": 16, "redstone": 8, "slime_ball": 2},
    {"gold_ingot": 12, "iron_ingot": 16, "bone_block": 6, "quartz": 8},
    {"diamond": 8, "bone_block": 10, "obsidian": 4, "gold_ingot": 8},
    {"netherite_ingot": 1, "diamond": 10, "bone_block": 16, "nautilus_shell": 1}], [8, 10, 12, 16, 24])
tiers("dense_marrow", [
    {"copper_ingot": 10, "bone_meal": 24, "redstone": 6, "leather": 2},
    {"iron_ingot": 12, "bone_block": 4, "redstone": 10, "iron_block": 1},
    {"gold_ingot": 12, "bone_block": 6, "magma_cream": 3, "quartz": 8},
    {"diamond": 7, "bone_block": 8, "magma_cream": 6, "blaze_rod": 3},
    {"netherite_ingot": 1, "diamond": 9, "wither_skeleton_skull": 1, "bone_block": 12}], [8, 10, 12, 16, 24])
tiers("ballistic_coprocessor", [
    {"copper_ingot": 10, "redstone": 8, "flint": 6, "slime_ball": 2},
    {"iron_ingot": 12, "redstone": 12, "comparator": 1, "slime_ball": 4},
    {"gold_ingot": 12, "quartz": 14, "comparator": 2, "slime_block": 1},
    {"diamond": 7, "ender_eye": 2, "comparator": 3, "slime_block": 2},
    {"netherite_ingot": 1, "diamond": 8, "ender_eye": 4, "echo_shard": 1}], [6, 8, 10, 14, 20])
tiers("smart_link", [
    {"copper_ingot": 10, "redstone": 10, "compass": 1, "glass": 2},
    {"iron_ingot": 12, "redstone": 14, "compass": 1, "ender_pearl": 1},
    {"gold_ingot": 12, "quartz": 14, "observer": 2, "ender_pearl": 3},
    {"diamond": 7, "ender_eye": 4, "observer": 3, "glowstone": 3},
    {"netherite_ingot": 1, "diamond": 8, "ender_eye": 6, "echo_shard": 1}], [6, 8, 10, 14, 20])
tiers("monowire", [
    {"copper_ingot": 18, "redstone": 12, "string": 16, "flint": 4},
    {"iron_ingot": 20, "redstone": 16, "string": 24, "amethyst_shard": 6},
    {"gold_ingot": 18, "quartz": 16, "blaze_powder": 6, "tripwire_hook": 2},
    {"diamond": 12, "blaze_rod": 5, "breeze_rod": 1, "ender_eye": 3},
    {"netherite_ingot": 2, "diamond": 12, "breeze_rod": 3, "echo_shard": 3}], [10, 12, 15, 20, 30])
tiers("fortified_ankles", [
    {"copper_ingot": 10, "redstone": 4, "slime_ball": 3, "leather": 3},
    {"iron_ingot": 12, "redstone": 8, "slime_ball": 5, "rabbit_foot": 1},
    {"gold_ingot": 12, "piston": 3, "slime_block": 1, "quartz": 8},
    {"diamond": 7, "piston": 4, "slime_block": 2, "phantom_membrane": 2},
    {"netherite_ingot": 1, "diamond": 8, "breeze_rod": 3, "slime_block": 3}], [6, 8, 10, 14, 20])

tiers("cyberdeck", [
    {"copper_ingot": 16, "redstone": 24, "comparator": 1, "ender_pearl": 2},
    {"iron_ingot": 16, "redstone": 32, "comparator": 2, "ender_pearl": 4},
    {"gold_ingot": 20, "quartz": 20, "comparator": 4, "ender_eye": 2},
    {"diamond": 10, "ender_eye": 6, "observer": 4, "blaze_rod": 4},
    {"netherite_ingot": 2, "diamond": 12, "ender_eye": 8, "echo_shard": 4}], [10, 12, 15, 20, 30])
tiers("projectile_launcher", [
    {"copper_ingot": 18, "redstone": 12, "gunpowder": 8, "piston": 1},
    {"iron_ingot": 22, "redstone": 16, "gunpowder": 12, "dispenser": 1},
    {"gold_ingot": 18, "quartz": 14, "tnt": 2, "dispenser": 2},
    {"diamond": 12, "tnt": 4, "blaze_rod": 5, "fire_charge": 6},
    {"netherite_ingot": 2, "diamond": 12, "breeze_rod": 3, "tnt": 8}], [10, 12, 15, 20, 30])
tiers("self_ice", [
    {"copper_ingot": 8, "redstone": 8, "snowball": 8, "amethyst_shard": 2},
    {"iron_ingot": 8, "redstone": 12, "ice": 6, "amethyst_shard": 4},
    {"gold_ingot": 10, "quartz": 8, "packed_ice": 6, "ender_pearl": 2},
    {"diamond": 5, "packed_ice": 12, "ender_eye": 2, "prismarine_crystals": 6},
    {"netherite_ingot": 1, "diamond": 7, "blue_ice": 6, "echo_shard": 2}], [6, 8, 10, 14, 20])
tiers("ex_disk", [
    {"copper_ingot": 8, "redstone": 6, "lapis_lazuli": 8, "book": 1},
    {"iron_ingot": 8, "redstone": 10, "lapis_lazuli": 12, "book": 2},
    {"gold_ingot": 10, "quartz": 8, "lapis_lazuli": 16, "bookshelf": 1},
    {"diamond": 5, "lapis_block": 3, "ender_eye": 2, "experience_bottle": 2},
    {"netherite_ingot": 1, "diamond": 7, "lapis_block": 5, "sculk_catalyst": 1}], [6, 8, 10, 14, 20])
tiers("biomonitor", [
    {"copper_ingot": 8, "redstone": 10, "clock": 1, "apple": 2},
    {"iron_ingot": 10, "redstone": 12, "clock": 1, "glistering_melon_slice": 2},
    {"gold_ingot": 12, "quartz": 8, "golden_carrot": 4, "observer": 1},
    {"diamond": 6, "ghast_tear": 1, "golden_apple": 1, "observer": 2},
    {"netherite_ingot": 1, "diamond": 8, "ghast_tear": 2, "golden_apple": 3}], [6, 8, 10, 14, 20])
tiers("microrotors", [
    {"copper_ingot": 12, "redstone": 6, "feather": 6, "string": 4},
    {"iron_ingot": 12, "redstone": 10, "feather": 8, "iron_nugget": 8},
    {"gold_ingot": 12, "quartz": 8, "piston": 2, "sugar": 12},
    {"diamond": 6, "breeze_rod": 1, "piston": 3, "blaze_powder": 4},
    {"netherite_ingot": 1, "diamond": 8, "breeze_rod": 4, "wind_charge": 8}], [6, 8, 10, 14, 20])
tiers("pain_editor", [
    {"copper_ingot": 12, "redstone": 8, "poppy": 6, "honey_bottle": 1},
    {"iron_ingot": 14, "redstone": 12, "honey_bottle": 2, "nether_wart": 2},
    {"gold_ingot": 14, "quartz": 10, "nether_wart": 8, "ghast_tear": 1},
    {"diamond": 8, "ghast_tear": 2, "honey_block": 2, "turtle_scute": 1},
    {"netherite_ingot": 1, "diamond": 10, "wither_rose": 1, "ghast_tear": 3}], [8, 10, 12, 16, 24])
tiers("reflex_tuner", [
    {"copper_ingot": 12, "redstone": 12, "clock": 1, "note_block": 1},
    {"iron_ingot": 12, "redstone": 16, "clock": 2, "bell": 1},
    {"gold_ingot": 16, "quartz": 12, "clock": 2, "ender_pearl": 3},
    {"diamond": 8, "ender_eye": 3, "breeze_rod": 1, "amethyst_shard": 12},
    {"netherite_ingot": 1, "diamond": 10, "breeze_rod": 2, "echo_shard": 3}], [8, 10, 12, 16, 24])
tiers("neofiber", [
    {"copper_ingot": 10, "redstone": 8, "glass": 8, "string": 8},
    {"iron_ingot": 12, "redstone": 10, "glass": 12, "phantom_membrane": 1},
    {"gold_ingot": 12, "quartz": 14, "phantom_membrane": 2, "glowstone_dust": 8},
    {"diamond": 7, "phantom_membrane": 4, "end_rod": 4, "ender_eye": 2},
    {"netherite_ingot": 1, "diamond": 9, "end_rod": 8, "echo_shard": 2}], [8, 10, 12, 16, 24])
tiers("nano_plating", [
    {"copper_ingot": 18, "redstone": 8, "flint": 6, "leather": 3},
    {"iron_ingot": 20, "redstone": 12, "obsidian": 2, "leather": 4},
    {"gold_ingot": 14, "iron_ingot": 14, "obsidian": 6, "quartz": 8},
    {"diamond": 10, "shulker_shell": 1, "obsidian": 8, "prismarine_shard": 8},
    {"netherite_ingot": 1, "diamond": 12, "shulker_shell": 2, "breeze_rod": 2}], [8, 10, 12, 16, 24])
tiers("scar_coalescer", [
    {"copper_ingot": 12, "bone": 10, "redstone": 6, "rotten_flesh": 8},
    {"iron_ingot": 14, "bone": 16, "redstone": 10, "honey_bottle": 1},
    {"gold_ingot": 12, "bone_block": 5, "quartz": 8, "magma_cream": 3},
    {"diamond": 7, "bone_block": 8, "ghast_tear": 1, "crying_obsidian": 4},
    {"netherite_ingot": 1, "diamond": 9, "bone_block": 12, "ghast_tear": 2}], [8, 10, 12, 16, 24])
tiers("shock_absorber", [
    {"copper_ingot": 10, "redstone": 6, "slime_ball": 3, "leather": 2},
    {"iron_ingot": 12, "redstone": 8, "slime_ball": 5, "piston": 1},
    {"gold_ingot": 10, "quartz": 8, "slime_block": 1, "piston": 2},
    {"diamond": 6, "slime_block": 2, "honey_block": 1, "piston": 3},
    {"netherite_ingot": 1, "diamond": 7, "slime_block": 3, "breeze_rod": 2}], [6, 8, 10, 14, 20])
tiers("lynx_paws", [
    {"copper_ingot": 8, "redstone": 4, "white_wool": 6, "leather": 3},
    {"iron_ingot": 10, "redstone": 8, "white_wool": 8, "rabbit_hide": 4},
    {"gold_ingot": 10, "quartz": 8, "rabbit_foot": 1, "slime_ball": 6},
    {"diamond": 6, "phantom_membrane": 3, "sculk": 4, "rabbit_foot": 1},
    {"netherite_ingot": 1, "diamond": 8, "sculk_sensor": 2, "echo_shard": 2}], [6, 8, 10, 14, 20])

tiers("limbic_system", [
    {"copper_ingot": 10, "redstone": 10, "amethyst_shard": 4, "spider_eye": 3},
    {"iron_ingot": 12, "redstone": 14, "amethyst_shard": 8, "fermented_spider_eye": 1},
    {"gold_ingot": 14, "quartz": 10, "ender_pearl": 3, "nether_wart": 6},
    {"diamond": 7, "ender_eye": 4, "ghast_tear": 1, "glowstone": 4},
    {"netherite_ingot": 1, "diamond": 9, "ender_eye": 6, "echo_shard": 2}], [8, 10, 12, 16, 24])
tiers("mechatronic_core", [
    {"copper_ingot": 12, "redstone": 8, "iron_nugget": 12, "flint": 4},
    {"iron_ingot": 14, "redstone": 12, "piston": 1, "copper_ingot": 8},
    {"gold_ingot": 10, "quartz": 10, "piston": 2, "observer": 1},
    {"diamond": 6, "iron_block": 3, "comparator": 3, "blaze_rod": 2},
    {"netherite_ingot": 1, "diamond": 8, "iron_block": 5, "breeze_rod": 2}], [6, 8, 10, 14, 20])
tiers("synthetic_lungs", [
    {"copper_ingot": 8, "redstone": 4, "leather": 4, "kelp": 8},
    {"iron_ingot": 10, "redstone": 8, "leather": 6, "pufferfish": 1},
    {"gold_ingot": 10, "quartz": 6, "sponge": 1, "phantom_membrane": 1},
    {"diamond": 5, "prismarine_crystals": 8, "phantom_membrane": 3, "nautilus_shell": 1},
    {"netherite_ingot": 1, "diamond": 7, "nautilus_shell": 2, "breeze_rod": 3}], [6, 8, 10, 14, 20])
tiers("cataresist", [
    {"copper_ingot": 10, "charcoal": 12, "clay_ball": 8, "glass": 4},
    {"iron_ingot": 10, "charcoal": 16, "magma_cream": 1, "glass": 6},
    {"gold_ingot": 12, "magma_cream": 4, "obsidian": 4, "quartz": 8},
    {"diamond": 7, "magma_cream": 8, "blaze_rod": 3, "packed_ice": 6},
    {"netherite_ingot": 1, "diamond": 9, "crying_obsidian": 6, "ghast_tear": 2}], [8, 10, 12, 16, 24])
tiers("painducer", [
    {"copper_ingot": 12, "redstone": 10, "sand": 16, "glass": 4},
    {"iron_ingot": 14, "redstone": 14, "soul_sand": 6, "glass": 6},
    {"gold_ingot": 14, "quartz": 10, "soul_sand": 10, "clock": 1},
    {"diamond": 8, "ghast_tear": 1, "soul_sand": 16, "honey_block": 1},
    {"netherite_ingot": 1, "diamond": 10, "ghast_tear": 2, "echo_shard": 2}], [8, 10, 12, 16, 24])
tiers("tyrosine_injector", [
    {"copper_ingot": 8, "redstone": 6, "sugar": 10, "glass_bottle": 3},
    {"iron_ingot": 10, "redstone": 10, "sugar": 14, "cocoa_beans": 6},
    {"gold_ingot": 10, "glowstone_dust": 10, "sugar": 20, "quartz": 6},
    {"diamond": 5, "glowstone_dust": 20, "blaze_powder": 6, "amethyst_shard": 8},
    {"netherite_ingot": 1, "diamond": 7, "breeze_rod": 2, "blaze_rod": 4}], [6, 8, 10, 14, 20])
tiers("rangeguard", [
    {"copper_ingot": 14, "redstone": 6, "feather": 6, "leather": 3},
    {"iron_ingot": 16, "redstone": 10, "shield": 1, "feather": 8},
    {"gold_ingot": 12, "iron_ingot": 12, "quartz": 8, "observer": 1},
    {"diamond": 8, "shulker_shell": 1, "observer": 2, "obsidian": 4},
    {"netherite_ingot": 1, "diamond": 10, "shulker_shell": 2, "ender_eye": 3}], [8, 10, 12, 16, 24])
tiers("proxishield", [
    {"copper_ingot": 16, "redstone": 8, "cactus": 6, "leather": 3},
    {"iron_ingot": 18, "redstone": 12, "cactus": 10, "slime_ball": 3},
    {"gold_ingot": 14, "quartz": 10, "slime_block": 1, "prismarine_shard": 8},
    {"diamond": 9, "prismarine_crystals": 8, "slime_block": 2, "obsidian": 6},
    {"netherite_ingot": 1, "diamond": 11, "breeze_rod": 3, "shulker_shell": 1}], [8, 10, 12, 16, 24])
tiers("spring_joints", [
    {"copper_ingot": 12, "redstone": 4, "slime_ball": 3, "bone": 6},
    {"iron_ingot": 14, "redstone": 8, "slime_ball": 5, "bone": 10},
    {"gold_ingot": 12, "slime_block": 1, "bone_block": 4, "quartz": 6},
    {"diamond": 7, "slime_block": 2, "bone_block": 6, "piston": 3},
    {"netherite_ingot": 1, "diamond": 9, "slime_block": 4, "breeze_rod": 2}], [6, 8, 10, 14, 20])
tiers("microgenerator", [
    {"copper_ingot": 20, "redstone": 10, "lightning_rod": 1, "iron_nugget": 8},
    {"copper_ingot": 28, "iron_ingot": 8, "redstone": 16, "gunpowder": 4},
    {"gold_ingot": 12, "copper_block": 3, "quartz": 10, "glowstone_dust": 8},
    {"diamond": 7, "copper_block": 5, "blaze_rod": 3, "comparator": 2},
    {"netherite_ingot": 1, "diamond": 8, "breeze_rod": 3, "copper_block": 8}], [6, 8, 10, 14, 20])
tiers("ligament_system", [
    {"copper_ingot": 10, "redstone": 6, "string": 8, "sugar": 6},
    {"iron_ingot": 12, "redstone": 10, "string": 12, "rabbit_hide": 4},
    {"gold_ingot": 12, "quartz": 8, "sugar": 16, "slime_ball": 6},
    {"diamond": 7, "breeze_rod": 1, "phantom_membrane": 2, "piston": 3},
    {"netherite_ingot": 1, "diamond": 8, "breeze_rod": 4, "echo_shard": 1}], [6, 8, 10, 14, 20])

# Augments: name, price at the bench, what it does, what that costs you (None is free), where it fits. What they do is in Augment.java
AUGMENTS = {
    "endless_loop": ("Endless Loop", 24, {"netherite_scrap": 2, "clock": 4, "echo_shard": 2}, "Your Sandevistan lasts until you switch it off", "Past its normal time it costs half a heart every second", "Sandevistan"),
    "overclock": ("Overclock", 16, {"redstone_block": 4, "blaze_powder": 6, "diamond": 3}, "Ready again 40% sooner", "Every use costs a whole heart", "implants you use with a key"),
    "blood_edge": ("Blood Edge", 16, {"diamond": 3, "ghast_tear": 1, "fermented_spider_eye": 3}, "Your implanted arms hit 30% harder", "Every full hit costs a quarter of a heart", "arms, but not the Projectile Launcher"),
    "light_frame": ("Hollow Frame", 14, {"phantom_membrane": 3, "feather": 16, "diamond": 2}, "You run 14% faster", "You have two hearts less", "legs"),
    "cracked_firmware": ("Cracked Firmware", 18, {"ender_eye": 4, "comparator": 4, "diamond": 4}, "The implant works one tier better", "It takes 10 more Humanity", "any implant below tier V"),
    "redline": ("Redline", 14, {"magma_cream": 6, "blaze_rod": 3, "diamond": 2}, "Berserk lasts 60% longer", "Afterwards you are weak and slow for 6 seconds", "Berserk"),
    "hot_wire": ("Hot Wire", 14, {"copper_block": 4, "blaze_rod": 4, "ender_eye": 2}, "RAM comes back twice as fast", "Every hack costs half a heart", "Cyberdeck"),
    "big_warhead": ("Heavy Warhead", 14, {"tnt": 4, "fire_charge": 4, "diamond": 2}, "Rockets do 35% more damage and reach a block further", "The launcher rests 40% longer", "Projectile Launcher"),
    "blood_debt": ("Blood Debt", 14, {"golden_apple": 1, "nether_wart": 8, "diamond": 2}, "The implant heals 50% more", "You have one heart less", "Blood Pump, Heal-On-Kill and Biomonitor"),
    "heavy_plate": ("Dead Weight", 14, {"iron_block": 4, "obsidian": 6, "diamond": 2}, "+4 armour", "You run 8% slower", "armour under your skin, and Titanium Bones"),
    "quick_relay": ("Quick Relay", 8, {"redstone": 16, "gold_ingot": 6, "clock": 1}, "Ready again 12% sooner", None, "implants that have to rest"),
    "fine_edge": ("Fine Edge", 8, {"iron_ingot": 8, "flint": 8, "amethyst_shard": 4}, "Your implanted arms hit 8% harder", None, "arms"),
    "soft_lining": ("Soft Lining", 8, {"white_wool": 8, "slime_ball": 4, "honey_bottle": 1}, "Takes 3 less Humanity", None, "any implant"),
    "long_coil": ("Long Coil", 8, {"copper_ingot": 24, "redstone": 12, "quartz": 8}, "Lasts 15% longer", None, "implants that run for a while"),
    "light_step": ("Light Step", 8, {"sugar": 16, "rabbit_hide": 4, "gold_ingot": 4}, "You run 4% faster", None, "legs"),
    "backing_plate": ("Backing Plate", 8, {"iron_ingot": 12, "leather": 4, "flint": 4}, "+1 armour", None, "skin and skeleton"),
    "spare_ram": ("Spare RAM", 8, {"lapis_lazuli": 12, "gold_ingot": 4, "comparator": 1}, "+1 RAM", None, "Cyberdeck and Ex-Disk"),
    "warm_blood": ("Warm Blood", 8, {"glistering_melon_slice": 4, "gold_ingot": 6, "apple": 4}, "One more heart", None, "heart"),
    "wide_lens": ("Wide Lens", 8, {"spyglass": 1, "amethyst_shard": 6, "glass": 6}, "Outlines enemies 5 blocks further away", None, "Kiroshi Optics"),
    "steady_grip": ("Steady Grip", 8, {"iron_ingot": 8, "slime_ball": 4, "leather": 4}, "10% less recoil and spread", None, "hands")}
for name, (_, seconds, price, *_) in AUGMENTS.items(): blueprint(name, "augments", seconds, price, CN + name)

# Quickhacks: name, seconds at the bench, price, what it does. Their group, RAM and numbers are in Hack.java
HACKS = {
    "overheat": ("Overheat", 6, {"redstone": 8, "copper_ingot": 6, "blaze_powder": 1}, "Sets someone's implants on fire. Burns for 5 seconds"),
    "short_circuit": ("Short Circuit", 6, {"redstone": 10, "copper_ingot": 8, "lightning_rod": 1}, "A hard shock that also slows and weakens for a moment. Twice as strong on drones"),
    "cryo_flush": ("Cryo Flush", 8, {"redstone": 10, "gold_ingot": 3, "snow_block": 8}, "Freezes someone from the inside. They are very slow and take cold damage for 6 seconds"),
    "brain_worm": ("Brain Worm", 8, {"redstone": 10, "gold_ingot": 3, "fermented_spider_eye": 2}, "Eats away at someone for 12 seconds. Slow, but it adds up"),
    "feedback_loop": ("Feedback Loop", 8, {"comparator": 2, "gold_ingot": 4, "cactus": 8}, "For 10 seconds, every hit someone lands hurts them too"),
    "contagion": ("Contagion", 10, {"comparator": 2, "slime_ball": 6, "spider_eye": 8}, "Poison that hurts for 5 seconds and jumps to others nearby"),
    "deadfall": ("Deadfall", 10, {"comparator": 2, "phantom_membrane": 2, "obsidian": 4}, "Lifts someone into the air and slams them down"),
    "leech": ("Leech", 10, {"comparator": 2, "ghast_tear": 1, "diamond": 1}, "Drains someone for 5 seconds. Half of it heals you"),
    "synapse_burnout": ("Synapse Burnout", 12, {"comparator": 2, "blaze_rod": 3, "diamond": 2}, "Fries someone's brain. The more they are hurt already, the harder it hits"),
    "chain_lightning": ("Chain Lightning", 12, {"copper_block": 3, "lightning_rod": 4, "diamond": 2}, "A shock that jumps on to as many as four others"),
    "detonate_grenade": ("Detonate Grenade", 14, {"tnt": 4, "ender_eye": 2, "diamond": 3}, "Something they carry blows up and hurts everyone around them, but never you"),
    "cripple_movement": ("Cripple Movement", 6, {"redstone": 8, "iron_ingot": 6, "cobweb": 1}, "Locks someone's legs for 8 seconds. They can still attack"),
    "weapon_glitch": ("Weapon Glitch", 6, {"redstone": 8, "iron_ingot": 6, "gunpowder": 4}, "For 6 seconds nothing they do can hurt anyone"),
    "repulse": ("Repulse", 6, {"redstone": 8, "slime_ball": 3, "piston": 1}, "Throws someone, and everyone beside them, away from you"),
    "sonic_shock": ("Sonic Shock", 6, {"redstone": 10, "note_block": 2, "amethyst_shard": 4}, "Stuns someone and everyone beside them for 2 seconds"),
    "reboot_optics": ("Reboot Optics", 8, {"redstone": 10, "gold_ingot": 3, "ink_sac": 6}, "Switches someone's eyes off. They lose you and can't find anyone"),
    "magnet": ("Magnet Pull", 8, {"redstone": 8, "iron_block": 1, "ender_pearl": 1}, "Pulls someone right to you"),
    "lag_spike": ("Lag Spike", 8, {"redstone": 10, "clock": 2, "soul_sand": 4}, "Someone moves at less than half speed and hits half as hard for 8 seconds"),
    "soft_target": ("Soft Target", 8, {"redstone": 10, "gold_ingot": 4, "spectral_arrow": 8}, "They and everyone near them take 25% more damage from everything for 10 seconds"),
    "cyberware_malfunction": ("Cyberware Malfunction", 10, {"comparator": 3, "ender_eye": 1, "diamond": 1}, "Switches off someone's implants for 10 seconds: no big powers, and 25% more damage taken"),
    "shutdown": ("System Shutdown", 14, {"comparator": 4, "ender_eye": 2, "diamond": 3}, "Knocks someone out for 8 seconds. Any hit wakes them, but the first one hits 50% harder"),
    "ping": ("Ping", 6, {"redstone": 8, "amethyst_shard": 3, "compass": 1}, "Shows you every enemy within 40 blocks through walls, for 15 seconds. Needs no target"),
    "whistle": ("Whistle", 6, {"redstone": 6, "note_block": 1, "copper_ingot": 6}, "Someone forgets what they were doing and walks to where you stood"),
    "distract_enemies": ("Distract Enemies", 6, {"redstone": 8, "firework_rocket": 3, "copper_ingot": 6}, "Everyone near your target walks off to look at a noise further away"),
    "memory_wipe": ("Memory Wipe", 8, {"redstone": 10, "gold_ingot": 4, "ender_pearl": 2}, "Someone forgets you and won't notice you for 15 seconds, unless you hurt them"),
    "datamine": ("Datamine", 8, {"lapis_lazuli": 12, "gold_ingot": 4, "book": 2}, "Take them down within 15 seconds for twice the experience"),
    "memory_tap": ("Memory Tap", 10, {"comparator": 2, "lapis_lazuli": 12, "diamond": 1}, "Take them down within 10 seconds and you get 5 RAM back"),
    "request_backup": ("Request Backup", 10, {"comparator": 2, "goat_horn": 1, "diamond": 1}, "Everyone within 20 blocks runs to your target and forgets you. Good before an explosion"),
    "white_flag": ("White Flag", 10, {"comparator": 2, "golden_carrot": 6, "diamond": 2}, "Someone won't attack any player for 12 seconds, whatever you do to them"),
    "overclock": ("Overclock", 14, {"redstone_block": 6, "blaze_rod": 4, "diamond": 3}, "For 10 seconds you can hack without enough RAM. Every missing RAM costs half a heart"),
    "system_collapse": ("System Collapse", 18, {"wither_skeleton_skull": 1, "ender_eye": 3, "diamond": 4}, "Ends anyone below 40% health. Anyone else, and any boss, is knocked out"),
    "meltdown": ("Meltdown", 18, {"magma_cream": 8, "tnt": 6, "diamond": 4}, "Someone overheats for 4 seconds and then blows up. It goes off early if they fall before that"),
    "cyberpsychosis": ("Cyberpsychosis", 20, {"wither_skeleton_skull": 1, "echo_shard": 2, "diamond": 5}, "Someone attacks their own side for 12 seconds"),
    "take_control": ("Take Control", 22, {"ender_eye": 6, "echo_shard": 3, "diamond": 6}, "Someone fights for you for 20 seconds and stays by your side"),
    "blackout": ("Blackout", 22, {"netherite_scrap": 1, "echo_shard": 2, "diamond": 5}, "Knocks out your target and everyone within 8 blocks for 4 seconds"),
    "blackwall_gateway": ("Blackwall Gateway", 30, {"netherite_ingot": 1, "echo_shard": 6, "nether_star": 1}, "Something tears at your target and everyone near them. It costs you two hearts")}
for name, (_, seconds, price, _) in HACKS.items(): assert len(price) == 3; blueprint("hack_" + name, "quickhacks", seconds, price, CN + "hack_" + name)
HACK_FROM = dict((n.lower(), int(t)) for n, t in re.findall(r"([A-Z_]+)\(Group\.[A-Z]+, (\d)", open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../src/main/java/com/chromeneon/cyberware/Hack.java")).read())); assert set(HACK_FROM) == set(HACKS)

blueprint("pistol", "weapons", 8, {"iron_ingot": 10, "copper_ingot": 6, "redstone": 4, "flint": 2}, CN + "pistol")
blueprint("shotgun", "weapons", 12, {"iron_ingot": 16, "gold_ingot": 6, "piston": 2, "redstone": 8}, CN + "shotgun")
blueprint("smart_rifle", "weapons", 20, {"iron_ingot": 12, "gold_ingot": 8, "diamond": 4, "quartz": 8, "ender_eye": 2, "spyglass": 1}, CN + "smart_rifle")
blueprint("katana", "weapons", 20, {"diamond": 5, "iron_ingot": 8, "blaze_rod": 2, "leather": 4, "netherite_scrap": 1}, CN + "katana")
blueprint("smg", "weapons", 14, {"iron_ingot": 14, "copper_ingot": 8, "redstone": 10, "gold_ingot": 3, "piston": 1}, CN + "smg")
blueprint("revolver", "weapons", 12, {"iron_ingot": 14, "gold_ingot": 4, "copper_ingot": 4, "flint": 4, "leather": 2}, CN + "revolver")
blueprint("sniper", "weapons", 24, {"iron_ingot": 18, "gold_ingot": 6, "diamond": 5, "quartz": 8, "spyglass": 1, "netherite_scrap": 1}, CN + "sniper")
blueprint("pistol_rounds", "weapons", 3, {"gunpowder": 2, "copper_ingot": 2}, CN + "pistol_rounds", 24)
blueprint("shotgun_shells", "weapons", 3, {"gunpowder": 2, "paper": 2, "iron_nugget": 2}, CN + "shotgun_shells", 10)
blueprint("smart_rounds", "weapons", 4, {"gunpowder": 2, "copper_ingot": 2, "quartz": 2, "redstone": 2}, CN + "smart_rounds", 32)
blueprint("heavy_rounds", "weapons", 3, {"gunpowder": 3, "copper_ingot": 2, "iron_ingot": 1}, CN + "heavy_rounds", 10)
# What can be fitted to guns: title, seconds, price, what it does, what that costs you. The numbers are in weapon/Build.java
ATTACHMENTS = {
    "red_dot": ("Red Dot Sight", 6, {"iron_ingot": 4, "glass_pane": 2, "redstone": 4}, "Shots stray 40% less while you aim", "No downside"),
    "long_scope": ("Long Scope", 9, {"iron_ingot": 4, "copper_ingot": 4, "spyglass": 1, "amethyst_shard": 2}, "Zooms in 3 times, and rounds stay strong 20% further", "You see little of what is around you"),
    "silencer": ("Silencer", 9, {"iron_ingot": 6, "leather": 2, "copper_ingot": 2}, "Quiet. Keeps you hidden, and 40% more to someone who isn't after you", "10% less damage"),
    "muzzle_brake": ("Muzzle Brake", 7, {"iron_ingot": 6, "flint": 4, "gold_ingot": 1}, "40% less recoil, and shots stray 20% less", "No downside"),
    "long_barrel": ("Long Barrel", 9, {"iron_ingot": 8, "gold_ingot": 2, "quartz": 2}, "10% more damage, and rounds stay strong 40% further", "Shots from the hip stray 25% more"),
    "big_magazine": ("Big Magazine", 8, {"iron_ingot": 6, "copper_ingot": 4, "piston": 1}, "Holds half as many rounds again", "Reloading takes 20% longer"),
    "quick_magazine": ("Quick Magazine", 8, {"iron_ingot": 4, "slime_ball": 2, "redstone": 4}, "Reloading takes 35% less time", "No downside"),
    "laser_pointer": ("Laser Pointer", 6, {"iron_ingot": 3, "redstone": 6, "amethyst_shard": 2}, "Shots from the hip stray 45% less", "No downside"),
    "foregrip": ("Foregrip", 5, {"iron_ingot": 3, "leather": 3, "stick": 2}, "25% less recoil, and your aim holds longer when you keep shooting", "No downside"),
    "hot_chamber": ("Hot Chamber", 14, {"blaze_powder": 6, "magma_cream": 2, "iron_ingot": 4, "diamond": 1}, "Every hit sets fire for 4 seconds", "15% less damage"),
    "cold_chamber": ("Cold Chamber", 14, {"packed_ice": 4, "amethyst_shard": 4, "iron_ingot": 4, "diamond": 1}, "Every hit slows down for 2.5 seconds", "15% less damage"),
    "live_wire": ("Live Wire", 14, {"lightning_rod": 1, "copper_ingot": 8, "redstone": 8, "diamond": 2}, "A spark jumps to one more enemy within 5 blocks", "15% less damage")}
# These can't be made. Each one belongs to the boss of a small place
RARE = {"wrecker": ("Wrecker", "30% more damage, and every hit throws them back", "60% more recoil"), "jammer": ("Jammer", "Whoever you hit does 40% less damage for 4 seconds", "No downside"), "hive_link": ("Hive Link", "Rounds of any gun steer towards the enemy you point near", "20% less damage")}
for name, (_, seconds, price, _, _) in ATTACHMENTS.items(): blueprint(name, "weapons", seconds, price, CN + name)

# ---- What blocks drop ----------------------------------------------------------------------------------------------
def drops_self(name, condition=None):
    entry = {"type": "minecraft:item", "name": CN + name}
    pool = {"rolls": 1, "entries": [entry], "condition": {"type": "minecraft:survives_explosion"}}
    if condition: pool["condition"] = {"type": "minecraft:all_of", "terms": [pool["condition"], condition]}
    cn(f"loot_table/blocks/{name}", {"type": "minecraft:block", "pools": [pool], "random_sequence": f"chromeneon:blocks/{name}"})
drops_self("tech_bench")
for n in city.NAMES:
    if not n.endswith("_slab"): drops_self(n)
    else: cn(f"loot_table/blocks/{n}", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": CN + n, "modifier": [{"type": "minecraft:set_count", "condition": {"type": "minecraft:match_block", "blocks": CN + n, "state": {"type": "double"}}, "count": 2}, {"type": "minecraft:explosion_decay"}]}]}], "random_sequence": f"chromeneon:blocks/{n}"})
drops_self("ripperdoc_chair", {"type": "minecraft:match_block", "blocks": CN + "ripperdoc_chair", "state": {"part": "foot"}})

# ---- Tags ----------------------------------------------------------------------------------------------------------
def tag(space, kind, name, values): dump(f"data/{space}/tags/{kind}/{name}.json", {"values": values})
tag("minecraft", "block", "mineable/pickaxe", [CN + b for b in ("tech_bench", "ripperdoc_chair")] + [CN + n for n in city.NAMES if "neon" not in n])
for kind in ("slab", "stairs", "wall"):
    for of in ("block", "item"): tag("minecraft", of, kind if kind == "stairs" else kind + "s", [CN + n for n in city.NAMES if n.endswith("_" + kind)])
tag("chromeneon", "block", "good_roads", [CN + n for n in ("wet_asphalt", "wet_asphalt_slab", "wet_asphalt_stairs", "road_line", "concrete_panel", "concrete_panel_slab", "concrete_panel_stairs", "dark_panel", "dark_panel_slab")] + [MC + b for b in ("dirt_path", "smooth_stone", "smooth_stone_slab", "stone_bricks", "polished_andesite", "polished_deepslate", "smooth_quartz", "bricks", "cobblestone", "cobbled_deepslate")] + ["#minecraft:planks", "#minecraft:wooden_slabs"])   # a bike goes faster on these
tag("chromeneon", "block", "bad_roads", ["#minecraft:sand", "#minecraft:snow", "#minecraft:leaves"] + [MC + b for b in ("gravel", "mud", "soul_sand", "soul_soil", "farmland", "clay")])   # and slower on these
tag("minecraft", "damage_type", "bypasses_armor", [CN + k for k in ("cyberpsychosis", "surgery", "bleeding", "painducer")])
tag("minecraft", "damage_type", "bypasses_effects", [CN + "painducer"])   # armour and potions already had their say about the hit itself
for kind in ("cyberpsychosis", "surgery", "bleeding", "painducer"): cn(f"damage_type/{kind}", {"exhaustion": 0.0, "message_id": f"chromeneon.{kind}", "scaling": "never"})
cn("damage_type/bullet", {"exhaustion": 0.1, "message_id": "chromeneon.bullet", "scaling": "when_caused_by_living_non_player"})
for kind in ("is_projectile", "bypasses_cooldown", "no_knockback"): tag("minecraft", "damage_type", kind, [CN + k for k in (["cyberpsychosis", "surgery", "bleeding", "painducer"] if kind == "no_knockback" else []) + ["bullet"]])   # Bullet.java pushes things back itself
GUNS = [CN + g for g in ("pistol", "shotgun", "smart_rifle", "smg", "revolver", "sniper")]
tag("minecraft", "item", "swords", [CN + "katana", CN + "still_blade"])
for kind in ("durability", "vanishing"): tag("minecraft", "item", f"enchantable/{kind}", GUNS)
tag("chromeneon", "entity_type", "resists_slowed_time", [MC + b for b in ("ender_dragon", "wither", "warden", "elder_guardian")] + [CN + b for b in ("cyberpsycho", "kiln", "rook", "grist", "vesper", "kessa", "matron")])

tag("chromeneon", "entity_type", "has_chrome", [CN + b for b in ("ganger", "security_drone", "cyberpsycho", "kiln", "rook", "grist", "vesper", "kessa", "matron")] + [MC + "iron_golem"])   # a Mechatronic Core hits these harder

# ---- The people of the city: where they appear, and what they carry -------------------------------------------------
# For comparison: a zombie or a skeleton has a weight of 90 to 100. Ganger.java adds that they need the open sky, and skips the first day
cn("forge/biome_modifier/gangers", {"type": "forge:add_spawns", "biomes": "#minecraft:is_overworld", "spawners": [
    {"weight": 40, "type": CN + "ganger", "count": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 4}}, {"weight": 12, "type": CN + "security_drone", "count": 1}]})
def carries(name, *pools): cn(f"loot_table/entities/{name}", {"type": "minecraft:entity", "pools": [p for p in pools]})
def only(when): return {} if not when else {"condition": when[0] if len(when) == 1 else {"type": "minecraft:all_of", "terms": when}}   # loot tables know "condition", never "conditions": that one is silently ignored
def drop(item, low, high, chance=1.0, killed=True, looting=True, extra=.04):
    """One thing it may drop. Looting adds up to one more of it for each level, and a little chance."""
    n = {"type": "minecraft:uniform", "min": low, "max": high}; mods = [{"type": "minecraft:set_count", "count": n}] + ([{"type": "minecraft:enchanted_count_increase", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}, "enchantment": "minecraft:looting"}] if looting else [])
    when = ([{"type": "minecraft:killed_by_player"}] if killed else []) + ([{"type": "minecraft:random_chance_with_enchanted_bonus", "unenchanted_chance": chance, "enchanted_chance": {"type": "minecraft:linear", "base": chance + extra, "per_level_above_first": extra}, "enchantment": "minecraft:looting"}] if chance < 1 else [])
    return {"rolls": 1, "entries": [{"type": "minecraft:item", "name": mc(item), "modifier": mods}], **only(when)}
carries("ganger", drop("gunpowder", 0, 2, killed=False), drop("iron_nugget", 1, 4), drop("emerald", 1, 1, .22, looting=False, extra=.05), drop(CN + "pistol_rounds", 3, 8, .25, looting=False), drop("gold_ingot", 1, 1, .08, looting=False), drop(CN + "first_aid", 1, 1, .04, looting=False, extra=.01), drop(CN + "neuroblocker", 1, 1, .03, looting=False, extra=.01),
    {"rolls": 1, "entries": [{"type": "minecraft:item", "name": CN + n} for n, a in AUGMENTS.items() if not a[4]], **only([{"type": "minecraft:killed_by_player"}, {"type": "minecraft:random_chance", "chance": .03}])},
    {"rolls": 1, "entries": [{"type": "minecraft:item", "name": CN + "hack_" + n} for n, t in HACK_FROM.items() if t <= 2], **only([{"type": "minecraft:killed_by_player"}, {"type": "minecraft:random_chance", "chance": .04}])},
    {"rolls": 1, "entries": [{"type": "minecraft:item", "name": CN + n} for n in ATTACHMENTS if not n.endswith(("chamber", "wire"))], **only([{"type": "minecraft:killed_by_player"}, {"type": "minecraft:random_chance", "chance": .03}])})
carries("security_drone", drop("redstone", 1, 3, killed=False), drop("iron_nugget", 2, 5), drop("copper_ingot", 1, 3), drop("quartz", 1, 2, .4, looting=False, extra=.1))
# It also drops one of the implants it was wearing: see Cyberpsycho.java
carries("cyberpsycho", drop("netherite_scrap", 1, 1, looting=False), drop("diamond", 1, 3), drop("gold_ingot", 4, 8), drop("emerald", 6, 12), drop(CN + "smart_rounds", 16, 32), {"rolls": 1, "entries": [{"type": "minecraft:item", "name": CN + n} for n, a in AUGMENTS.items() if a[4]]}, {"rolls": 1, "entries": [{"type": "minecraft:item", "name": CN + "hack_" + n} for n, t in HACK_FROM.items() if 3 <= t <= 4]})
# The parts of his frame are in Kiln.java
carries("kiln", drop("netherite_ingot", 1, 1, looting=False), drop("netherite_scrap", 2, 3), drop("diamond", 6, 10), drop("emerald", 20, 32), drop("magma_cream", 4, 8))
# His second pair of arms is in Rook.java
carries("rook", drop("netherite_ingot", 2, 3, looting=False), drop("nether_star", 1, 1, looting=False), drop("echo_shard", 4, 7), drop("diamond", 10, 16), drop("emerald", 28, 44), {"rolls": 1, "entries": [{"type": "minecraft:item", "name": CN + "hack_" + n} for n, t in HACK_FROM.items() if t >= 4 and n != "blackwall_gateway"]})

# The bosses of the small places. Each one also leaves something of its own behind: see mob/Keeper.java
for who in ("grist", "vesper", "kessa", "matron"): carries(who, drop("netherite_scrap", 1, 2, looting=False), drop("diamond", 3, 6), drop("emerald", 10, 18), drop("gold_ingot", 4, 9), {"rolls": 1, "entries": [{"type": "minecraft:item", "name": CN + n} for n, a in AUGMENTS.items() if a[4]]})

# ---- The buildings: where they stand, and what is in their chests. How they are built is in make_buildings.py ----------
# spacing: one place to look in every 18 x 18 chunks, and never closer than 7 chunks. A village has 34 and 8.
# reach and steepest: how far around it the ground has to be dry, with at most this many blocks of difference. See CityStructure.java
PLACES = {"noodle_bar": 5, "street_corner": 4, "clinic": 3, "relay": 3, "hideout": 4, "flats": 3}
tag("chromeneon", "worldgen/biome", "has_buildings", [MC + b for b in ("plains", "sunflower_plains", "snowy_plains", "desert", "savanna", "savanna_plateau", "meadow", "forest", "birch_forest", "flower_forest", "taiga", "snowy_taiga", "badlands", "cherry_grove", "pale_garden", "dark_forest")])
for n in PLACES:
    cn(f"worldgen/template_pool/{n}", {"elements": [{"weight": 1, "element": {"element_type": "minecraft:single_pool_element", "location": CN + n, "processors": {"processors": []}, "projection": "rigid"}}], "fallback": "minecraft:empty"})
    cn(f"worldgen/structure/{n}", {"type": "chromeneon:city", "reach": 7, "steepest": 7, "biomes": "#chromeneon:has_buildings", "step": "surface_structures", "terrain_adaptation": "beard_thin", "spawn_overrides": {}, "start_pool": CN + n, "size": 1, "start_height": {"absolute": 0}, "project_start_to_heightmap": "WORLD_SURFACE_WG", "max_distance_from_center": 80, "use_expansion_hack": False})
cn("worldgen/structure_set/city", {"placement": {"type": "minecraft:random_spread", "spacing": 18, "separation": 7, "salt": 207720771, "exclusion_zone": {"chunk_count": 5, "other_set": "minecraft:villages"}}, "structures": [{"structure": CN + n, "weight": w} for n, w in PLACES.items()]})
# The places with a boss. They are further apart, and never right beside one of the others
LAIRS = {"scrapyard": ("Scrapyard", "grist"), "crypt": ("Server Crypt", "vesper"), "shrine": ("Quiet Shrine", "kessa"), "nest": ("Drone Nest", "matron")}
for n in LAIRS:
    cn(f"worldgen/template_pool/{n}", {"elements": [{"weight": 1, "element": {"element_type": "minecraft:single_pool_element", "location": CN + n, "processors": {"processors": []}, "projection": "rigid"}}], "fallback": "minecraft:empty"})
    cn(f"worldgen/structure/{n}", {"type": "chromeneon:city", "reach": 11, "steepest": 9, "biomes": "#chromeneon:has_buildings", "step": "surface_structures", "terrain_adaptation": "beard_thin", "spawn_overrides": {}, "start_pool": CN + n, "size": 1, "start_height": {"absolute": 0}, "project_start_to_heightmap": "WORLD_SURFACE_WG", "max_distance_from_center": 80, "use_expansion_hack": False})
cn("worldgen/structure_set/lairs", {"placement": {"type": "minecraft:random_spread", "spacing": 20, "separation": 8, "salt": 118340277, "exclusion_zone": {"chunk_count": 4, "other_set": CN + "city"}}, "structures": [{"structure": CN + n, "weight": 1} for n in LAIRS]})
tag("chromeneon", "worldgen/structure", "lairs", [CN + n for n in LAIRS])
MAP = [{"type": "minecraft:exploration_map", "destination": "#chromeneon:lairs", "decoration": "minecraft:red_x", "zoom": 2, "search_radius": 40, "skip_existing_chunks": False}, {"type": "minecraft:set_name", "name": {"translate": "item.chromeneon.lair_map", "italic": False}, "target": "item_name"}, {"type": "minecraft:filtered", "item_filter": {"predicates": {"minecraft:map_id": {}}}, "on_fail": {"type": "minecraft:discard"}}]
def lair_map(chance): return {"rolls": 1, **only([{"type": "minecraft:random_chance", "chance": chance}]), "entries": [{"type": "minecraft:item", "name": "minecraft:filled_map", "modifier": MAP}]}
# Downtown was a whole city, in 0.15.0 only
PIECES = {"crossroad": {"crossroad": 1}, "street": {"street_1": 1, "street_2": 1}, "avenue": {"avenue": 1}, "end": {"end_1": 1, "end_2": 1}, "tower": {"tower": 1},
          "lot": {"flats": 5, "club": 3, "market": 3, "warehouse": 3, "hideout": 3, "noodle_bar": 3, "clinic": 2, "parking": 2, "relay": 2}}
for n, pieces in PIECES.items(): cn(f"worldgen/template_pool/downtown/{n}", {"elements": [{"weight": w, "element": {"element_type": "minecraft:single_pool_element", "location": CN + p, "processors": {"processors": []}, "projection": "rigid"}} for p, w in pieces.items()], "fallback": "minecraft:empty"})
tag("chromeneon", "worldgen/biome", "has_downtown", [MC + b for b in ("plains", "sunflower_plains", "snowy_plains", "desert", "savanna", "badlands", "meadow", "forest", "birch_forest", "flower_forest", "taiga", "snowy_taiga")])
cn("worldgen/structure/downtown", {"type": "chromeneon:city", "reach": 30, "steepest": 16, "biomes": "#chromeneon:has_downtown", "step": "surface_structures", "terrain_adaptation": "beard_thin", "spawn_overrides": {}, "start_pool": CN + "downtown/crossroad", "size": 5, "start_height": {"absolute": 0}, "project_start_to_heightmap": "WORLD_SURFACE_WG", "max_distance_from_center": 112, "use_expansion_hack": False})
# It isn't in any structure set, so the world makes no new ones. The pieces are still here for worlds that have one already
tag("chromeneon", "worldgen/structure", "city", [CN + n for n in PLACES])
def one(item, low=1, high=1, weight=10): return {"type": "minecraft:item", "name": mc(item), "weight": weight, **({"modifier": {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}} if high > 1 else {})}
def pool(low, high, *entries, chance=None): return {"rolls": low if low == high else {"type": "minecraft:uniform", "min": low, "max": high}, "entries": list(entries), **only([{"type": "minecraft:random_chance", "chance": chance}] if chance else [])}
THROWN = lambda: [one(CN + n, 1, 3, 4 if n == "seeker_grenade" else 10) for n in GRENADES]
MEDICINE = lambda *names: [one(CN + n, 1, 2) for n in (names or ("first_aid", "slow_fix", "health_booster", "ram_jolt", "sprint_booster"))]
STREET_FOOD = lambda: [one(CN + "noodle_cup", 1, 3), one(CN + "street_burger", 1, 2), one(CN + "street_skewer", 1, 3), one(CN + "volt_cola", 1, 3)]
def holds(name, *pools): cn(f"loot_table/chests/{name}", {"type": "minecraft:chest", "pools": list(pools)})
fits = lambda tiers_, names: [one(f"{CN}{n}_{t}", weight=w) for t, w in tiers_.items() for n in names]
hacks = lambda low, high: [one(f"{CN}hack_{n}") for n, t in HACK_FROM.items() if low <= t <= high]
augments = lambda pricey: [one(CN + n) for n, a in AUGMENTS.items() if bool(a[4]) == pricey]
PARTS = lambda chambers: [one(CN + n) for n in ATTACHMENTS if n in ("hot_chamber", "cold_chamber", "live_wire") or not chambers]
AMMO = [one(CN + "pistol_rounds", 8, 20), one(CN + "heavy_rounds", 4, 9, 5), one(CN + "shotgun_shells", 4, 10, 7), one(CN + "smart_rounds", 6, 14, 4)]; TRADE = [one("emerald", 2, 5), one("gold_ingot", 1, 4), one("iron_ingot", 2, 6, 14), one("copper_ingot", 4, 10, 14), one("redstone", 4, 12, 14), one("quartz", 3, 8), one("amethyst_shard", 2, 5, 7)]
SMALL = ("kiroshi", "reinforced_tendons", "titanium_bones", "biomonitor", "subdermal_armor", "smart_link", "lynx_paws", "detoxifier")
holds("noodle_bar", pool(2, 4, *STREET_FOOD()), pool(1, 3, one("bread", 1, 3), one("cooked_chicken", 1, 3), one("baked_potato", 2, 5), one("dried_kelp", 3, 8), one("cooked_cod", 1, 3), one("golden_carrot", 1, 2, 4), one("mushroom_stew", weight=6)), pool(1, 1, one("emerald", 1, 3)), pool(1, 1, one(CN + "neuroblocker"), chance=.2), lair_map(.6))
holds("street", pool(1, 2, *STREET_FOOD(), chance=.6), pool(2, 4, *TRADE), pool(1, 1, *AMMO, chance=.5), pool(1, 1, one(CN + "cyan_neon_sign"), one(CN + "magenta_neon_sign"), one(CN + "yellow_neon_sign"), chance=.4))
holds("clinic", pool(1, 1, one(CN + "neuroblocker", 1, 3)), pool(2, 3, *MEDICINE()), pool(3, 5, one("glass_bottle", 2, 4), one("golden_carrot", 1, 3), one("golden_apple", weight=4), *TRADE), pool(1, 1, *fits({1: 10, 2: 4}, SMALL), chance=.55), pool(1, 1, *augments(False), chance=.3))
holds("relay", pool(3, 5, one("redstone", 6, 16, 16), one("copper_ingot", 5, 12), one("quartz", 4, 10), one("gold_ingot", 2, 5), one("diamond", 1, 2, 4)), pool(1, 1, *hacks(1, 3), chance=.8), pool(1, 1, *hacks(2, 4), chance=.25), pool(1, 1, *fits({1: 10, 2: 4}, ("cyberdeck", "self_ice", "ex_disk")), chance=.3))
holds("hideout_garage", pool(1, 2, *THROWN(), chance=.7), pool(3, 5, *TRADE, one("gunpowder", 3, 8, 14)), pool(1, 2, *AMMO), pool(1, 1, *PARTS(False), chance=.2))
holds("hideout", pool(1, 1, *THROWN()), pool(1, 1, *MEDICINE("first_aid", "slow_fix", "red_haze"), chance=.5), pool(2, 2, *AMMO), pool(3, 5, *TRADE, one("diamond", 1, 3, 6)), pool(1, 1, one(CN + "pistol", weight=6), one(CN + "shotgun", weight=4), one(CN + "smg", weight=4), one(CN + "revolver", weight=3), one(CN + "katana", weight=2), chance=.35), pool(1, 1, *PARTS(False), chance=.4), lair_map(.5), pool(1, 1, *fits({1: 10, 2: 6, 3: 1}, ("gorilla_arms", "mantis_blades", "monowire", "berserk", *SMALL)), chance=.4), pool(1, 1, *augments(False), chance=.35))
holds("flat", pool(1, 2, *STREET_FOOD()), pool(1, 1, *MEDICINE(), chance=.25), lair_map(.25), pool(2, 4, *TRADE), pool(1, 2, one("bread", 1, 3), one("book", 1, 2), one("leather", 1, 3)), pool(1, 1, *hacks(1, 2), chance=.35))
holds("flat_top", pool(3, 5, *TRADE, one("diamond", 1, 3, 8)), pool(1, 1, one(CN + "neuroblocker", 1, 2), chance=.6), pool(1, 1, *fits({2: 10, 3: 3}, ("kerenzikov", "blood_pump", "second_heart", *SMALL)), chance=.35), pool(1, 1, *hacks(2, 4), chance=.4), pool(1, 1, *augments(True), chance=.12))

holds("club", pool(1, 2, one(CN + "volt_cola", 1, 3), one(CN + "red_haze")), pool(3, 5, *TRADE, one("honey_bottle", 1, 3), one("music_disc_pigstep", weight=1), one("music_disc_otherside", weight=1)), pool(1, 1, *augments(False), chance=.45), pool(1, 1, *fits({1: 8, 2: 6, 3: 2}, ("adreno_trigger", "optical_camo", "kerenzikov", "lynx_paws")), chance=.35))
# Every boss has a chest behind it, with more of what it is about. What it always drops itself is in its own class
RICH = pool(3, 5, one("diamond", 2, 5), one("emerald", 6, 14), one("gold_ingot", 6, 14), one("golden_apple", 1, 2, 7), one("netherite_scrap", 1, 1, 4), one("enchanted_golden_apple", weight=1))
holds("lair_grist", RICH, pool(1, 1, *THROWN()), pool(1, 1, *fits({3: 10, 4: 5, 5: 1}, ("gorilla_arms", "berserk", "titanium_bones", "subdermal_armor", "nano_plating", "dense_marrow"))), pool(1, 1, one(CN + "shotgun"), one(CN + "revolver"), chance=.7), pool(1, 2, *PARTS(False)), pool(2, 3, *AMMO, one("iron_ingot", 8, 18)), pool(1, 1, *augments(True), chance=.4))
holds("lair_vesper", RICH, pool(1, 1, *fits({3: 10, 4: 5, 5: 1}, ("cyberdeck", "self_ice", "ex_disk", "optical_camo", "limbic_system"))), pool(2, 3, *hacks(3, 5)), pool(1, 1, *augments(True), chance=.5), pool(1, 1, one(CN + "neuroblocker", 2, 4)))
holds("lair_kessa", RICH, pool(1, 1, *fits({3: 10, 4: 5, 5: 1}, ("sandevistan", "kerenzikov", "mantis_blades", "monowire", "lynx_paws", "reflex_tuner"))), pool(1, 1, *augments(True), chance=.5), pool(1, 1, one("experience_bottle", 8, 16)), pool(1, 1, one("echo_shard", 1, 2), one("music_disc_otherside")))
holds("lair_matron", RICH, pool(1, 1, *fits({3: 10, 4: 5, 5: 1}, ("smart_link", "ballistic_coprocessor", "projectile_launcher", "mechatronic_core", "proxishield"))), pool(1, 1, one(CN + "smart_rifle"), one(CN + "sniper", weight=5), one(CN + "smg"), chance=.7), pool(1, 2, *PARTS(True)), pool(2, 3, one("redstone", 12, 28), one("quartz", 8, 18), one(CN + "smart_rounds", 16, 36)))
# The tower gets better with every floor
CORP = ("sandevistan", "berserk", "cyberdeck", "optical_camo", "kerenzikov", "second_heart", "nano_plating", "reflex_tuner", "mechatronic_core", "projectile_launcher")
holds("tower_office", pool(3, 5, *TRADE, one("diamond", 1, 2, 8)), pool(1, 1, *hacks(1, 3), chance=.6), pool(1, 1, *fits({2: 10, 3: 3}, SMALL), chance=.4))
holds("tower_servers", pool(2, 3, *hacks(3, 4)), pool(3, 5, one("redstone", 10, 24), one("quartz", 6, 16), one("gold_ingot", 3, 8), one("diamond", 1, 3)), pool(1, 1, *fits({3: 10, 4: 3}, ("cyberdeck", "self_ice", "ex_disk", "ballistic_coprocessor")), chance=.5))
holds("tower_lab", pool(2, 3, one(CN + "neuroblocker", 2, 4)), pool(1, 1, *fits({3: 10, 4: 4}, CORP + SMALL)), pool(1, 2, *augments(False)), pool(1, 1, *augments(True), chance=.3))
holds("tower_armoury", pool(3, 4, one(CN + "pistol_rounds", 16, 40), one(CN + "shotgun_shells", 8, 20), one(CN + "smart_rounds", 12, 30), one(CN + "heavy_rounds", 8, 16)), pool(1, 1, *PARTS(False)), pool(1, 1, one(CN + "sniper", weight=3), one(CN + "smg"), one(CN + "revolver"), one(CN + "shotgun"), one(CN + "smart_rifle", weight=6), one(CN + "katana", weight=6), chance=.6), pool(2, 3, one("iron_ingot", 6, 14), one("diamond", 1, 3), one("golden_apple", 1, 2)))
holds("tower_vault", pool(1, 1, *fits({4: 10, 5: 4}, CORP)), pool(1, 1, *augments(True)), pool(1, 2, *hacks(4, 5)), pool(1, 1, one("netherite_ingot", 1, 2)), pool(4, 6, one("diamond", 4, 9), one("emerald", 8, 20), one("gold_ingot", 8, 20), one("enchanted_golden_apple", weight=2), one("netherite_scrap", 1, 3), one("ancient_debris", 1, 2)))

# ---- Loot added to chests and mobs ----------------------------------------------------------------------------------
LOOT = []
def loot(name, item, low, high, chance, tables, killed=False):
    where = {"type": "minecraft:any_of", "terms": [{"type": "forge:loot_table_id", "loot_table_id": MC + t} for t in tables]}
    cn(f"loot_modifiers/{name}", {"type": "chromeneon:add_item", "conditions": [where] + ([{"type": "minecraft:killed_by_player"}] if killed else []), "item": {"id": item}, "min": low, "max": high, "chance": chance}); LOOT.append(CN + name)
ARMED = ["chests/" + c for c in ("simple_dungeon", "abandoned_mineshaft", "pillager_outpost", "stronghold_corridor", "woodland_mansion", "village/village_weaponsmith")]
loot("chest_pistol_rounds", CN + "pistol_rounds", 6, 16, .25, ARMED); loot("chest_shotgun_shells", CN + "shotgun_shells", 3, 8, .15, ARMED)
dump("data/forge/loot_modifiers/global_loot_modifiers.json", {"replace": False, "entries": LOOT})

NEW = {"newton_module": "Newton Module", "berserk": "Berserk", "second_heart": "Second Heart", "blood_pump": "Blood Pump", "heal_on_kill": "Heal-On-Kill", "detoxifier": "Detoxifier", "kerenzikov": "Kerenzikov", "adreno_trigger": "Adreno-Trigger",
       "subdermal_armor": "Subdermal Armor", "optical_camo": "Optical Camo", "shock_n_awe": "Shock-n-Awe", "titanium_bones": "Titanium Bones", "dense_marrow": "Dense Marrow", "ballistic_coprocessor": "Ballistic Coprocessor", "smart_link": "Smart Link", "monowire": "Monowire", "fortified_ankles": "Fortified Ankles",
       "cyberdeck": "Cyberdeck", "projectile_launcher": "Projectile Launcher", "self_ice": "Self-ICE", "ex_disk": "Ex-Disk", "biomonitor": "Biomonitor", "microrotors": "Microrotors", "pain_editor": "Pain Editor", "reflex_tuner": "Reflex Tuner",
       "neofiber": "Neofiber", "nano_plating": "Nano-Plating", "scar_coalescer": "Scar Coalescer", "shock_absorber": "Shock Absorber", "lynx_paws": "Lynx Paws",
       "limbic_system": "Limbic System", "mechatronic_core": "Mechatronic Core", "synthetic_lungs": "Synthetic Lungs", "cataresist": "Cataresist", "painducer": "Painducer", "tyrosine_injector": "Tyrosine Injector",
       "rangeguard": "Rangeguard", "proxishield": "Proxishield", "spring_joints": "Spring Joints", "microgenerator": "Microgenerator", "ligament_system": "Ligament System"}

# ---- Goals: a page in the Advancements screen that walks you through the mod ------------------------------------------
LANG = {}
def goal(name, icon, parent, title, text, item=None, frame="task", when=None, got="got"):
    data = {"display": {"icon": {"id": CN + icon}, "title": {"translate": f"advancements.chromeneon.{name}.title"}, "description": {"translate": f"advancements.chromeneon.{name}.text"}, "frame": frame},
            "criteria": {got: when or {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": CN + (item or icon)}]}}}, "requirements": [[got]]}
    if parent: data["parent"] = f"chromeneon:main/{parent}"
    else: data["display"].update(background="minecraft:gui/advancements/backgrounds/stone", announce_to_chat=False)
    cn(f"advancement/main/{name}", data); LANG[f"advancements.chromeneon.{name}.title"] = title; LANG[f"advancements.chromeneon.{name}.text"] = text
any_of = lambda *items: {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": [mc(i) for i in items]}]}}
# ---- Skills and perks. What they do is in cyberware/Skills.java, so the numbers here have to match ----
SKILLS = {"body": ("Body", "Fists, axes, shotguns and taking hits train it"), "reflexes": ("Reflexes", "Swords, katanas, blades and submachine guns train it"), "tech": ("Tech", "Making things at the Tech Bench, rockets and fitting implants train it"),
    "intelligence": ("Intel", "Quickhacks, smart rounds and scanning train it"), "cool": ("Cool", "Pistols, bows, long shots and headshots train it")}
PERKS = {
    "thick_skin": ("Thick Skin", "You take 6% less damage"), "second_wind": ("Second Wind", "Beating an enemy gives back a heart, once every 3 seconds"), "hard_knuckles": ("Hard Knuckles", "Fists, implanted arms, axes and maces do 12% more damage"),
    "buckshot": ("Buckshot", "Shotguns do 15% more damage"), "stubborn": ("Stubborn", "Below a third of your health you take 25% less damage"), "heavyweight": ("Heavyweight", "Three extra hearts"),
    "light_feet": ("Light Feet", "You are 6% faster on foot"), "cat_landing": ("Cat Landing", "Falling hurts half as much"), "momentum": ("Momentum", "Beating an enemy with a blade makes you much faster for 5 seconds"),
    "rhythm": ("Rhythm", "With submachine guns and smart rifles every sixth hit does double damage"), "sidestep": ("Sidestep", "Every eighth shot or arrow misses you, on average"), "quick_recovery": ("Quick Recovery", "All implants are ready again 20% sooner"),
    "fast_hands": ("Fast Hands", "The Tech Bench works twice as fast for you"), "scavenger": ("Scavenger", "Every fifth enemy drops something useful on top: metal, redstone, quartz or gunpowder"), "spare_rounds": ("Spare Rounds", "Rounds you make at the Tech Bench come out half as many again"),
    "steady_surgeon": ("Steady Surgeon", "Fitting and removing implants doesn't hurt any more"), "lucky_salvage": ("Lucky Salvage", "One time in five the Tech Bench gives half of the materials back"), "built_for_chrome": ("Built for Chrome", "Your implants strain you less: up to 12 more Humanity"),
    "spare_memory": ("Spare Memory", "Your Cyberdeck has 2 more RAM"), "fast_bus": ("Fast Bus", "RAM comes back 20% faster"), "salvaged_code": ("Salvaged Code", "Beating someone while your quickhack works on them gives 2 RAM back"),
    "long_look": ("Long Look", "Kiroshi Optics outline enemies 8 blocks further, and scan again 40% sooner"), "deep_roots": ("Deep Roots", "Your quickhacks last 25% longer"), "root_access": ("Root Access", "Your quickhacks are 20% stronger"),
    "soft_steps": ("Soft Steps", "While you sneak, enemies notice you from only half as far"), "steady_breath": ("Steady Breath", "20% less recoil, and shots stray 20% less"), "headhunter": ("Headhunter", "Headshots do 12% more damage"),
    "cold_blood": ("Cold Blood", "For 10 seconds after beating an enemy you take 4% less damage, up to five times over"), "finisher": ("Finisher", "20% more damage to enemies below 30% health"), "first_strike": ("First Strike", "40% more damage to anyone who isn't after you yet")}

goal("root", "sandevistan_5", None, "Chrome & Neon", "Dig up some redstone. Every edgerunner starts small", when=any_of("redstone"))
goal("tech_bench", "tech_bench", "root", "Open for Business", "Build a Tech Bench")
goal("kiroshi", "kiroshi_1", "tech_bench", "Second Sight", "Make a pair of Kiroshi Optics", when=any_of(*[CN + f"kiroshi_{t}" for t in range(1, 6)]))
goal("ripperdoc_chair", "ripperdoc_chair", "tech_bench", "bout time i chromed the f*** up", "Sit in a Ripperdoc Chair",
     when={"trigger": "minecraft:started_riding", "conditions": {"player": {"type": "minecraft:entity_properties", "entity": "this", "predicate": {"minecraft:vehicle": {"minecraft:entity_type": CN + "chair_seat"}}}}})
goal("sandevistan", "sandevistan_1", "ripperdoc_chair", "A rudimentary implant", "Get a Sandevistan fitted in a Ripperdoc Chair", when={"trigger": "minecraft:impossible"}, got="fitted")  # given by Cyberware.java
goal("reinforced_tendons", "reinforced_tendons_1", "ripperdoc_chair", "Spring in Your Step", "Get Reinforced Tendons fitted in a Ripperdoc Chair", when={"trigger": "minecraft:impossible"}, got="fitted")
goal("gorilla_arms", "gorilla_arms_1", "ripperdoc_chair", "Firm Handshake", "Get Gorilla Arms fitted in a Ripperdoc Chair", when={"trigger": "minecraft:impossible"}, got="fitted")
goal("mantis_blades", "mantis_blades_1", "ripperdoc_chair", "Something Up Your Sleeve", "Get Mantis Blades fitted in a Ripperdoc Chair", when={"trigger": "minecraft:impossible"}, got="fitted")
fitted = lambda name, parent, title, text: goal(name, f"{name}_1", parent, title, text, when={"trigger": "minecraft:impossible"}, got="fitted")
fitted("berserk", "sandevistan", "Seeing Red", "Get a Berserk fitted in a Ripperdoc Chair")
fitted("monowire", "mantis_blades", "Loose Thread", "Get a Monowire fitted in a Ripperdoc Chair")
fitted("optical_camo", "kiroshi", "Now You See Me", "Get Optical Camo fitted in a Ripperdoc Chair")
goal("second_heart", "second_heart_1", "ripperdoc_chair", "Not Today", "Let a Second Heart bring you back", when={"trigger": "minecraft:impossible"}, got="saved")  # given by Quiet.java
goal("full_body", "newton_module_5", "second_heart", "How Much of You Is Left?", "Have eight implants fitted at the same time", frame="goal", when={"trigger": "minecraft:impossible"}, got="fitted")  # given by Cyberware.java
goal("neuroblocker", "neuroblocker", "ripperdoc_chair", "Stay Human", "Make a Neuroblocker before you need one")
goal("best_implant", "kiroshi_5", "sandevistan", "Legend of the City", "Make any implant at tier 5", frame="challenge", when=any_of(*[CN + f"{n}_5" for n in ("kiroshi", "sandevistan", "reinforced_tendons", "gorilla_arms", "mantis_blades", *NEW)]))
goal("pistol", "pistol", "tech_bench", "Say Hello", "Make a Pistol. Don't forget the rounds")
goal("shotgun", "shotgun", "pistol", "Mind the Door", "Make a Shotgun")
goal("smart_rifle", "smart_rifle", "pistol", "Point and Relax", "Make a Smart Rifle, and let the rounds do the aiming")
goal("grenade", "frag_grenade", "pistol", "Think Fast", "Get a grenade of any kind", when=any_of(*[CN + n for n in GRENADES]))
goal("street_food", "noodle_cup", "root", "Extra Noodles", "Get a Noodle Cup, and eat it while it's hot", when=any_of(CN + "noodle_cup"))
goal("smg", "smg", "pistol", "Quantity Over Quality", "Make a Submachine Gun")
goal("revolver", "revolver", "pistol", "Six Good Reasons", "Make a Revolver")
goal("sniper", "sniper", "smart_rifle", "From Another Postcode", "Make a Sniper Rifle", frame="goal")
goal("gun_part", "red_dot", "pistol", "Bolted On", "Get something you can fit to a gun", when=any_of(*[CN + n for n in ATTACHMENTS]))
beaten = lambda name, icon, title, text: goal(name, icon, "gun_part", title, text, frame="challenge", when={"trigger": "minecraft:impossible"}, got="beaten")  # given by mob/Keeper.java
beaten("grist", "wrecker", "Scrapped", "Beat Grist in his scrapyard. Noodle bars and hideouts sometimes have a map to a place like that")
beaten("vesper", "jammer", "Pulled the Plug", "Beat Vesper Null in her server crypt")
beaten("kessa", "still_blade", "Second Fastest", "Beat Kessa Vale at her quiet shrine")
beaten("matron", "hive_link", "Production Halted", "Beat the Matron in her nest")
by_hand = {"trigger": "minecraft:impossible"}  # these four are given by Skills.java
goal("perk", "kiroshi_1", "root", "Learning by Doing", "Learn your first perk", when=by_hand, got="learned")
goal("cred", "burner_phone", "perk", "They Know Your Name", "Reach Street Cred 5", when=by_hand, got="earned")
goal("legend", "black_contract", "cred", "Talk of the Town", "Reach Street Cred 25", frame="challenge", when=by_hand, got="earned")
goal("mastered", "gorilla_arms_5", "perk", "Ten Thousand Hours", "Get any skill to level 20", frame="challenge", when=by_hand, got="learned")
goal("katana", "katana", "tech_bench", "Cutting Edge", "Make a Katana")
goal("deflect", "katana", "katana", "Return to Sender", "Send an arrow or a bullet back with a Katana", when={"trigger": "minecraft:impossible"}, got="deflected")  # given by KatanaItem.java
fitted("cyberdeck", "sandevistan", "Read the Manual", "Get a Cyberdeck fitted in a Ripperdoc Chair")
fitted("projectile_launcher", "gorilla_arms", "Handheld Problem Solver", "Get a Projectile Launcher fitted in a Ripperdoc Chair")
goal("augment", "quick_relay", "ripperdoc_chair", "Aftermarket Parts", "Slot an augment into one of your implants, in a Ripperdoc Chair", when={"trigger": "minecraft:impossible"}, got="slotted")  # given by Cyberware.java
goal("quickhack", "hack_ping", "cyberdeck", "Script Kiddie", "Slot a quickhack of your own into your Cyberdeck", when={"trigger": "minecraft:impossible"}, got="slotted")
goal("netrunner", "cyberdeck_5", "quickhack", "Netrunner", "Fill all eight slots of a Cyberdeck V", frame="goal", when={"trigger": "minecraft:impossible"}, got="slotted")
goal("blackwall", "hack_blackwall_gateway", "netrunner", "Something Looked Back", "Open the Blackwall Gateway", frame="challenge", when={"trigger": "minecraft:impossible"}, got="opened")
goal("endless_loop", "endless_loop", "augment", "Time Is Expensive", "Slot an Endless Loop into your Sandevistan", frame="goal", when={"trigger": "minecraft:impossible"}, got="slotted")

slain = lambda who: {"trigger": "minecraft:player_killed_entity", "conditions": {"entity": {"type": "minecraft:entity_properties", "entity": "this", "predicate": {"minecraft:entity_type": CN + who}}}}
goal("ganger", "pistol", "tech_bench", "Wrong Neighbourhood", "Win a fight against a ganger", when=slain("ganger"))
goal("security_drone", "smart_rounds", "ganger", "Out of Signal", "Knock a security drone out of the sky", when=slain("security_drone"))
goal("fixer", "burner_phone", "tech_bench", "I Know a Guy", "Finish a job for the fixer", when={"trigger": "minecraft:impossible"}, got="dealt")  # given by Fixer.java
goal("trusted", "contract", "fixer", "On Speed Dial", "Finish ten jobs. The fixer pays people he trusts a lot better", frame="goal", when={"trigger": "minecraft:impossible"}, got="trusted")  # given by Jobs.java
goal("kiln", "kiln_heart", "cyberpsycho", "Put Out the Fire", "Bring down Magnus Kiln. One cyberpsycho in a thousand is him", frame="challenge", when={"trigger": "minecraft:impossible"}, got="beaten")  # given by Kiln.java
goal("rook", "black_contract", "trusted", "Checkmate", "Bring down Sable Rook", frame="challenge", when={"trigger": "minecraft:impossible"}, got="beaten")  # given by Rook.java
goal("cyberpsycho", "contract", "fixer", "Flatlined", "Bring down a cyberpsycho", frame="challenge", when={"trigger": "minecraft:impossible"}, got="beaten")  # given by Cyberpsycho.java

goal("bike", "cyan_bike", "tech_bench", "Own the Road", "Make a motorbike, in any colour you like", frame="goal", when=any_of(*[f"{CN}{c}_bike" for c in city.NEON]))
goal("city", "cyan_neon_sign", "tech_bench", "The Lights Are On", "Find a neon building out in the world", when={"trigger": "minecraft:location", "conditions": {"player": {"type": "minecraft:entity_properties", "entity": "this", "predicate": {"minecraft:location": {"structures": "#chromeneon:city"}}}}}, got="found")
goal("hideout", "magenta_neon_sign", "city", "Unwelcome Guest", "Walk into a gang hideout", when={"trigger": "minecraft:location", "conditions": {"player": {"type": "minecraft:entity_properties", "entity": "this", "predicate": {"minecraft:location": {"structures": CN + "hideout"}}}}}, got="found")
goal("snack", "snack_machine", "city", "Dinner Is Served", "Buy something from a Snack Machine", when={"trigger": "minecraft:impossible"}, got="bought")  # given by SnackMachineBlock.java

SYSTEMS = {"cortex": ("Cortex", "Focus and memory"), "eyes": ("Eyes", "Sight and scanning"), "heart": ("Heart", "Blood and healing"), "immune": ("Immune System", "Fighting off poison"),
           "nerves": ("Nervous System", "Reflexes"), "skin": ("Skin", "Armour under the armour"), "operating_system": ("Operating System", "One big power, like a Sandevistan"), "skeleton": ("Skeleton", "Tougher bones"),
           "hands": ("Hands", "Grip and aim"), "arms": ("Arms", "Built-in weapons"), "legs": ("Legs", "Jumping and running")}

# What the fixer asks for: the name, and what to do. How often and what it pays is in Jobs.java
JOBS = {"gangers": ("Clean Streets", "Take down %s gangers. They come out at night"), "drones": ("No-Fly Zone", "Knock %s security drones out of the sky"), "guns": ("Loud and Clear", "Take down %s monsters with a gun"), "headshots": ("Steady Hand", "Land %s headshots on monsters"),
        "katana": ("The Old Way", "Cut down %s monsters with a Katana"), "deflect": ("Return to Sender", "Send %s arrows or bullets back with a Katana"), "bring": ("Special Delivery", "Bring me %s x %s"), "scan": ("Eyes Everywhere", "Find %s enemies with a Kiroshi scan"),
        "arms": ("Bare Knuckle", "Take down %s monsters with your implanted arms"), "slowed": ("Blink and You Miss It", "Take down %s monsters while your Sandevistan runs"), "hacks": ("Remote Work", "Use %s hacks on someone"), "rockets": ("Special Effects", "Blow up %s monsters with rockets"),
        "rage": ("Anger Management", "Take down %s monsters while Berserk runs"), "cyberpsycho": ("Cyberpsycho Sighting", "Use the contract outside and end it. Come prepared"), "rook": ("Sable Rook", "The one who closes accounts. Use the black contract outside, with your best gear")}

# ---- Text -----------------------------------------------------------------------------------------------------------
path = f"{ROOT}/assets/chromeneon/lang/en_us.json"; text = json.load(open(path)); text = {k: v for k, v in text.items() if not k.startswith(("gui.chromeneon.", "block.chromeneon.", "item.chromeneon.", "advancements.", "item.chromeneon.datashard", "hud.chromeneon.missing", "hud.chromeneon.scan"))}; text.update(LANG); text.update({
    "entity.chromeneon.ganger": "Ganger", "entity.chromeneon.security_drone": "Security Drone", "entity.chromeneon.cyberpsycho": "Cyberpsycho", "entity.chromeneon.fixer": "Fixer", "entity.chromeneon.fixer.insulted": "The fixer remembers that. He is gone",
    **{f"item.chromeneon.{k}_spawn_egg": f"{v} Spawn Egg" for k, v in (("ganger", "Ganger"), ("security_drone", "Security Drone"), ("cyberpsycho", "Cyberpsycho"), ("fixer", "Fixer"), ("kiln", "Magnus Kiln"), ("rook", "Sable Rook"))},
    "item.chromeneon.burner_phone": "Burner Phone", "item.chromeneon.burner_phone.about": "Right click to call the fixer. He picks up once every 2 minutes", "item.chromeneon.burner_phone.calling": "It rings. Someone is on their way", "item.chromeneon.burner_phone.already": "The fixer is already nearby",
    "item.chromeneon.burner_phone.here": "The fixer is here", "item.chromeneon.burner_phone.no_room": "There is no room here for the fixer. Try somewhere more open",
    "item.chromeneon.contract": "Cyberpsycho Contract", "item.chromeneon.contract.about": "Right click outside to start the hunt. Come prepared: it will find you", "item.chromeneon.contract.peaceful": "Nobody is hunting on Peaceful", "item.chromeneon.contract.inside": "Start this one outside, under the open sky",
    "item.chromeneon.contract.already": "There is already a cyberpsycho around here", "item.chromeneon.contract.no_room": "There is no room for this fight here", "item.chromeneon.contract.found": "It has found you. Coming from the %s", **{f"way.chromeneon.{w}": w for w in ("north", "east", "south", "west")},
    "hud.chromeneon.jammed": "Implants jammed",
    **{f"item.chromeneon.{k}": a[0] for k, a in AUGMENTS.items()}, **{f"augment.chromeneon.{k}": a[3] for k, a in AUGMENTS.items()}, **{f"augment.chromeneon.{k}.price": a[4] for k, a in AUGMENTS.items() if a[4]}, **{f"augment.chromeneon.{k}.where": a[5] for k, a in AUGMENTS.items()},
    "augment.chromeneon.kind": "Augment, fits: %s", "augment.chromeneon.free": "No price", "augment.chromeneon.how": "Slot it into an implant in a Ripperdoc Chair", "implant.chromeneon.slots": "Places for augments: %s",
    "gui.chromeneon.tech_bench.tab.augments": "Augments", "gui.chromeneon.chair.tab.implants": "Implants", "gui.chromeneon.chair.tab.augments": "Augments", "gui.chromeneon.chair.place": "Free place",
    "gui.chromeneon.chair.first": "Fit an implant here first. Then you can slot augments into it", "gui.chromeneon.chair.no_augment": "You carry no augment for this implant. Make some at a Tech Bench", "gui.chromeneon.chair.no_place": "No place left",
    "implant.chromeneon.about.limbic_system": "Now and then a hit of yours is a lucky one", "implant.chromeneon.limbic": "%s%% chance to do %s%% more damage", "implant.chromeneon.about.mechatronic_core": "It knows where chrome breaks", "implant.chromeneon.core_power": "%s%% more damage to gangers, drones, cyberpsychos and iron golems",
    "implant.chromeneon.about.synthetic_lungs": "More air, and longer runs", "implant.chromeneon.air": "Your breath lasts %s times as long under water", "implant.chromeneon.sprint_hunger": "Sprinting makes you %s%% less hungry", "implant.chromeneon.about.cataresist": "Filters fire, cold, magic, lightning and explosions", "implant.chromeneon.less": "They do %s%% less damage",
    "implant.chromeneon.about.painducer": "Part of every hit comes later, so you have time to heal", "implant.chromeneon.later": "%s%% of a hit is spread over the next %s s", "implant.chromeneon.about.tyrosine_injector": "Busy hands", "implant.chromeneon.dig": "You dig and chop %s%% faster",
    "implant.chromeneon.about.rangeguard": "Guards you from arrows and bullets shot from more than %s blocks away", "implant.chromeneon.about.proxishield": "The more enemies around you, the less hurts you", "implant.chromeneon.proxi": "%s%% less damage for each enemy within %s blocks, up to %s%%",
    "implant.chromeneon.about.spring_joints": "You stand your ground, and land softly", "implant.chromeneon.stand": "Stops %s%% of all knockback", "implant.chromeneon.less_fall": "Falling hurts %s%% less", "implant.chromeneon.about.microgenerator": "The first round after a full reload shocks whoever it hits, and everyone beside them",
    "implant.chromeneon.about.ligament_system": "Longer steps", "implant.chromeneon.run_up": "You run up whole blocks without jumping",
    "death.attack.chromeneon.painducer": "%1$s couldn't put it off any longer", "death.attack.chromeneon.painducer.player": "%1$s couldn't put it off any longer while fighting %2$s",
    "subtitles.chromeneon.augment": "Something clicks into place", "subtitles.chromeneon.generator": "A charge goes off",
    "gui.chromeneon.fixer.tab.offered": "Jobs on offer", "gui.chromeneon.fixer.tab.active": "Your jobs", "gui.chromeneon.fixer.finished": "Jobs done: %s", "gui.chromeneon.fixer.pays": "It pays", "gui.chromeneon.fixer.take": "Take job", "gui.chromeneon.fixer.collect": "Get paid", "gui.chromeneon.fixer.drop": "Give up",
    "gui.chromeneon.fixer.full": "You can have three jobs at a time", "gui.chromeneon.fixer.unfinished": "Not finished yet", "gui.chromeneon.fixer.empty.offered": "Nothing right now. Call again later", "gui.chromeneon.fixer.empty.active": "You have no jobs. Pick one from the first page",
    "gui.chromeneon.fixer.mood.deal": "Pleasure", "gui.chromeneon.fixer.mood.ready": "Nice work", "gui.chromeneon.fixer.mood.busy": "Finish something first", "gui.chromeneon.fixer.mood.hello": "Looking for work?",
    "hud.chromeneon.job": "%s: %s / %s", "hud.chromeneon.job.done": "%s: done. Get paid at the fixer",
    **{f"job.chromeneon.{k}": t for k, (t, _) in JOBS.items()}, **{f"job.chromeneon.{k}.text": x for k, (_, x) in JOBS.items()},
    **{f"hack.chromeneon.{k}": h[0] for k, h in HACKS.items()}, **{f"item.chromeneon.hack_{k}": h[0] for k, h in HACKS.items()}, **{f"hack.chromeneon.{k}.about": h[3] for k, h in HACKS.items()}, **{f"hack.chromeneon.group.{k}": k.title() for k in ("combat", "control", "covert", "ultimate")},
    "hack.chromeneon.facts": "%s, %s RAM", "hack.chromeneon.facts.time": "%s, %s RAM, %s s", "hack.chromeneon.needs": "Needs a Cyberdeck %s", "hack.chromeneon.any": "Fits every Cyberdeck", "hack.chromeneon.how": "Slot it into your Cyberdeck with %s",
    "gui.chromeneon.hacks.title": "Quickhacks", "gui.chromeneon.hacks.head": "Cyberdeck %s    %s of %s slots    %s RAM", "gui.chromeneon.hacks.empty": "Free slot", "gui.chromeneon.hacks.closed": "Better decks have more slots", "gui.chromeneon.hacks.out": "Take out",
    "gui.chromeneon.hacks.active": "In use", "gui.chromeneon.hacks.slotted": "Slotted. Click to use it, right click its slot to take it out", "gui.chromeneon.hacks.deck": "Needs a Cyberdeck %s", "gui.chromeneon.hacks.slot": "Click to slot it in", "gui.chromeneon.hacks.swap": "Your deck is full. Click to swap it with the one in use", "gui.chromeneon.hacks.make": "Make it at a Tech Bench",
    "gui.chromeneon.tech_bench.tab.quickhacks": "Quickhacks", "gui.chromeneon.tech_bench.hack": "%s RAM, from Cyberdeck %s", "key.chromeneon.quickhacks": "Quickhacks (Cyberdeck)", "key.chromeneon.hack_wheel": "Hold and scroll: choose a quickhack", "key.chromeneon.see_in_the_dark": "Night vision (Kiroshi Optics)",
    "hud.chromeneon.hack.none": "No quickhacks in your deck. Press %s", "hud.chromeneon.hack.you": "%s hacked you: %s", "hud.chromeneon.hack.tough": "%s doesn't work on them", "implant.chromeneon.deck_menu": "%s: slot in quickhacks", "implant.chromeneon.deck_slots": "Quickhacks: %s of %s",
    "subtitles.chromeneon.hack.blast": "Something blows up", "subtitles.chromeneon.hack.beep": "Something beeps", "subtitles.chromeneon.hack.slot": "A chip clicks into place",
    "hud.chromeneon.hack.nobody": "Nobody to hack. Look at someone", "hud.chromeneon.hack.ram": "Not enough RAM for %s", "hud.chromeneon.ice": "Self-ICE stopped an attack", "hud.chromeneon.hacked": "Your implants overheat",
    "entity.chromeneon.kiln": "Magnus Kiln", "entity.chromeneon.rook": "Sable Rook", "item.chromeneon.rook_arms": "Rook's Second Pair", "item.chromeneon.black_contract": "Black Contract", "item.chromeneon.black_contract.about": "Right click outside, and Sable Rook comes for you. Bring your best gear", "item.chromeneon.black_contract.found": "Sable Rook accepts. Coming from the %s", "implant.chromeneon.unique.rook": "Taken from Sable Rook, goes in: %s", "implant.chromeneon.about.rook_arms": "Two arms on your back that cut the closest enemy by themselves",
    "subtitles.chromeneon.rook": "Sable Rook speaks", "subtitles.chromeneon.rook.arrives": "A cold bell rings", "subtitles.chromeneon.rook.aim": "Something takes aim", "subtitles.chromeneon.rook.shot": "A lance fires", "subtitles.chromeneon.rook.castle": "Three notes ring", "subtitles.chromeneon.rook.swap": "Two places change", "subtitles.chromeneon.rook.lanes": "The ground lights up", "entity.chromeneon.rocket": "Rocket", "item.chromeneon.kiln_heart": "Kiln Heart", "item.chromeneon.kiln_fists": "Kiln Fists", "item.chromeneon.kiln_striders": "Kiln Striders",
    **{f"implant.chromeneon.name.{k}": v for k, v in (("rook_arms", "Rook's Second Pair"), ("kiln_heart", "Kiln Heart"), ("kiln_fists", "Kiln Fists"), ("kiln_striders", "Kiln Striders"))}, "implant.chromeneon.unique": "Part of the Kiln Frame, goes in: %s", "implant.chromeneon.about.kiln_heart": "%s: opens the furnace and burns everyone around you. Fire doesn't hurt you",
    "implant.chromeneon.about.kiln_fists": "Slow, burning punches that knock down a crowd. They need empty hands", "implant.chromeneon.about.kiln_striders": "You climb a whole block without jumping, and long falls end in a shockwave", "implant.chromeneon.furnace": "Up to %s damage within %s blocks",
    "implant.chromeneon.about.cyberdeck": "%s: hack the enemy you look at", "implant.chromeneon.deck_next": "%s + %s: choose the next hack", "implant.chromeneon.ram": "%s RAM, %s comes back every second", "implant.chromeneon.hack_power": "Hacks at %s%% power", "implant.chromeneon.has_hack": "  %s (%s RAM)",
    "implant.chromeneon.about.projectile_launcher": "%s with an empty hand: fires a rocket. It never breaks blocks", "implant.chromeneon.rocket": "%s damage within %s blocks", "implant.chromeneon.about.self_ice": "Stops one hack, pulse or bad effect", "implant.chromeneon.rests": "Ready again after %s s",
    "implant.chromeneon.about.ex_disk": "You learn more from everything you kill", "implant.chromeneon.xp": "%s%% more experience", "implant.chromeneon.more_ram": "+%s RAM for a Cyberdeck", "implant.chromeneon.about.biomonitor": "Heals you by itself below %s%% health",
    "implant.chromeneon.about.microrotors": "Your arms move faster", "implant.chromeneon.faster_hits": "%s%% faster attacks up close", "implant.chromeneon.about.pain_editor": "Pain is only a number", "implant.chromeneon.about.reflex_tuner": "Slows time by itself when a hit leaves you below %s%% health",
    "implant.chromeneon.about.neofiber": "Sometimes you are simply not there when a hit arrives", "implant.chromeneon.avoid": "%s%% chance to avoid a hit", "implant.chromeneon.about.nano_plating": "Stops an arrow or a bullet completely", "implant.chromeneon.about.scar_coalescer": "The worse you are hurt, the less hurts you",
    "implant.chromeneon.guard_most": "Stops up to %s%% of all damage", "implant.chromeneon.about.shock_absorber": "Keeps your hand steady when you shoot", "implant.chromeneon.recoil": "%s%% less recoil and spread", "implant.chromeneon.about.lynx_paws": "Soft steps. Enemies notice you much later",
    "implant.chromeneon.unseen": "Seen from %s%% less far away", "implant.chromeneon.sneak": "You sneak %s%% faster", "hud.chromeneon.missing.cyberdeck": "You need a Cyberdeck for that", "hud.chromeneon.missing.kiln_heart": "You need a Kiln Heart for that",
    "subtitles.chromeneon.job": "Job finished", "subtitles.chromeneon.hack": "Something gets hacked", "subtitles.chromeneon.hack.fail": "Hack fails", "subtitles.chromeneon.rocket": "Rocket launches", "subtitles.chromeneon.rocket.blast": "Rocket explodes", "subtitles.chromeneon.ice": "Shield rings", "subtitles.chromeneon.plating": "Plating rings", "subtitles.chromeneon.kiln.punch": "Hammer falls", "subtitles.chromeneon.kiln.blast": "Furnace roars",
    "subtitles.chromeneon.ganger": "Ganger mutters", "subtitles.chromeneon.ganger.alert": "Ganger shouts", "subtitles.chromeneon.ganger.death": "Ganger goes down", "subtitles.chromeneon.chrome_hurt": "Chrome gets hit", "subtitles.chromeneon.drone": "Drone hums", "subtitles.chromeneon.drone.charge": "Drone takes aim", "subtitles.chromeneon.drone.fire": "Drone fires", "subtitles.chromeneon.drone.down": "Drone breaks",
    "subtitles.chromeneon.psycho": "Cyberpsycho whispers", "subtitles.chromeneon.psycho.roar": "Cyberpsycho screams", "subtitles.chromeneon.psycho.swing": "Long blade swings", "subtitles.chromeneon.psycho.charge": "Something charges up", "subtitles.chromeneon.psycho.pulse": "Signal bursts", "subtitles.chromeneon.psycho.slam": "Ground shakes", "subtitles.chromeneon.fixer": "Fixer speaks", "subtitles.chromeneon.phone": "Phone rings",
    "block.chromeneon.tech_bench": "Tech Bench", "block.chromeneon.ripperdoc_chair": "Ripperdoc Chair", "block.chromeneon.ripperdoc_chair.taken": "Someone is already in the chair",
    "gui.chromeneon.tech_bench.make": "Fabricate", "gui.chromeneon.tech_bench.working": "Working", "gui.chromeneon.tech_bench.full": "Output full", "gui.chromeneon.tech_bench.makes": "%s s, makes %s",
    "gui.chromeneon.tech_bench.have": "You have %s of %s", "gui.chromeneon.tech_bench.tab.implants": "Implants", "gui.chromeneon.tech_bench.tab.weapons": "Weapons", "gui.chromeneon.tech_bench.tab.gear": "Gear",
    "item.chromeneon.datashard": "Datashard", "item.chromeneon.datashard.tooltip": "An old scanner. Kiroshi Optics do its job now", "item.chromeneon.datashard.retired": "Scanning is built into Kiroshi Optics now. Fit a pair in a Ripperdoc Chair",
    "item.chromeneon.pistol": "Pistol", "item.chromeneon.shotgun": "Shotgun", "item.chromeneon.smart_rifle": "Smart Rifle", "item.chromeneon.katana": "Katana",
    "item.chromeneon.smg": "Submachine Gun", "item.chromeneon.revolver": "Revolver", "item.chromeneon.sniper": "Sniper Rifle", "item.chromeneon.heavy_rounds": "Heavy Rounds",
    "weapon.chromeneon.about.smg": "Hold to spray. Strong up close, and always hungry", "weapon.chromeneon.about.revolver": "Six slow, heavy shots. Aim for the head", "weapon.chromeneon.about.sniper": "Goes through one enemy and into the next. Useless without aiming",
    "weapon.chromeneon.fit": "%s: fit sights, silencers and more", "key.chromeneon.gun_parts": "Fit parts to a gun", "hud.chromeneon.no_gun": "Hold a gun first",
    "attachment.chromeneon.kind": "Gun part, %s", "attachment.chromeneon.how": "Hold a gun and press %s to fit it", **{k: v for n, (title, _, _, about, price) in ATTACHMENTS.items() for k, v in ((f"item.chromeneon.{n}", title), (f"attachment.chromeneon.{n}", about), (f"attachment.chromeneon.{n}.price", price))},
    **{k: v for n, (title, about, price) in RARE.items() for k, v in ((f"item.chromeneon.{n}", title), (f"attachment.chromeneon.{n}", about), (f"attachment.chromeneon.{n}.price", price))}, "attachment.chromeneon.rare": "Only a boss leaves one behind", "gui.chromeneon.gun.rare": "Only a boss leaves one behind",
    "item.chromeneon.still_blade": "The Still Blade", "weapon.chromeneon.about.still_blade": "Kessa Vale's sword. Hold %s to guard: arrows and bullets fly back where you look", "item.chromeneon.lair_map": "Marked Map", "hud.chromeneon.shielded": "Her drones shield her. Shoot them first",
    **{k: v for n, title in (("grist", "Grist"), ("vesper", "Vesper Null"), ("kessa", "Kessa Vale"), ("matron", "The Matron")) for k, v in ((f"entity.chromeneon.{n}", title), (f"item.chromeneon.{n}_spawn_egg", f"{title} Spawn Egg"), (f"subtitles.chromeneon.{n}", f"{title} is close"), (f"subtitles.chromeneon.{n}.death", f"{title} falls"))},
    **{f"subtitles.chromeneon.keeper.{k}": v for k, v in (("quake", "A hammer hits the ground"), ("magnet", "A magnet hums"), ("marked", "The ground lights up"), ("blast", "The ground goes off"), ("jolt", "Current cracks"), ("iai", "A sword is about to be drawn"), ("stance", "Someone stands perfectly still"), ("sweep", "A beam burns"), ("shielded", "A shield holds"))},
    "gui.chromeneon.gun.title": "Gun parts", **{f"gui.chromeneon.gun.place.{k}": v for k, v in (("sight", "Sight"), ("muzzle", "Muzzle"), ("magazine", "Magazine"), ("below", "Below"), ("chamber", "Chamber"))}, "gui.chromeneon.gun.none": "Nothing fits",
    **{f"gui.chromeneon.gun.{k}": v for k, v in (("damage", "Damage"), ("rounds", "Rounds"), ("range", "Range"), ("reload", "Reload"), ("recoil", "Recoil"), ("hip", "Spread, hip"), ("aimed", "Spread, aimed"), ("on", "Fitted. Click to take it off"), ("fit", "Click to fit it"), ("wrong", "Doesn't fit this gun"), ("make", "You have none. Make it at a Tech Bench, Weapons"))},
    "subtitles.chromeneon.silenced": "Silenced gun fires", "subtitles.chromeneon.fit": "Part clicks into place",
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
    **{f"item.chromeneon.{n}_{t + 1}": f"{title} {'I II III IV V'.split()[t]}" for n, title in (("kiroshi", "Kiroshi Optics"), ("sandevistan", "Sandevistan"), ("reinforced_tendons", "Reinforced Tendons"), ("gorilla_arms", "Gorilla Arms"), ("mantis_blades", "Mantis Blades"), *NEW.items()) for t in range(5)},
    **{f"tier.chromeneon.{n}": n.capitalize() for n in ("copper", "iron", "gold", "diamond", "netherite")},
    "implant.chromeneon.tier": "Tier %s of 5 (%s), goes in: %s", "implant.chromeneon.strain": "Takes %s Humanity while fitted", "implant.chromeneon.cost": "Each use costs up to %s Humanity",
    "implant.chromeneon.scan_range": "Outlines enemies within %s blocks, even through walls", "implant.chromeneon.scan_time": "%s: scan to see names for %s s", "implant.chromeneon.scan_wait": "Scan again after %s s",
    **{f"implant.chromeneon.name.{k}": v for k, v in (("kiroshi", "Kiroshi Optics"), ("sandevistan", "Sandevistan"), ("reinforced_tendons", "Reinforced Tendons"), ("gorilla_arms", "Gorilla Arms"), ("mantis_blades", "Mantis Blades"), *NEW.items())},
    "implant.chromeneon.about.berserk": "%s: a fit of rage. You hit harder and take less damage", "implant.chromeneon.about.newton_module": "Every kill makes your other implants ready sooner",
    "implant.chromeneon.about.second_heart": "Brings you back when you would die", "implant.chromeneon.about.blood_pump": "%s: heals you over 3 seconds", "implant.chromeneon.about.heal_on_kill": "Every kill heals you a little",
    "implant.chromeneon.about.detoxifier": "Bad effects end sooner", "implant.chromeneon.about.kerenzikov": "%s: dodge where you are walking, and slow time around you for a moment",
    "implant.chromeneon.about.adreno_trigger": "You run faster when a fight begins", "implant.chromeneon.about.subdermal_armor": "Plates under your skin. They work together with the armour you wear",
    "implant.chromeneon.about.optical_camo": "%s: enemies lose sight of you. Attacking gives you away", "implant.chromeneon.about.shock_n_awe": "Sometimes shocks everyone around you when you get hit",
    "implant.chromeneon.about.titanium_bones": "Stronger bones, more hearts", "implant.chromeneon.about.dense_marrow": "Heavier bones hit harder, and make you a bit hungrier",
    "implant.chromeneon.about.ballistic_coprocessor": "Pistol and shotgun rounds bounce off walls towards enemies", "implant.chromeneon.about.smart_link": "Joins your hand to a Smart Rifle",
    "implant.chromeneon.about.monowire": "A wire that cuts everything in front of you. It needs an empty hand", "implant.chromeneon.about.fortified_ankles": "%s and %s together: a very high jump",
    "implant.chromeneon.guard": "Stops %s%% of all damage", "implant.chromeneon.power": "Hits up close do %s%% more damage", "implant.chromeneon.kill_heals": "Each kill heals %s health", "implant.chromeneon.newton": "Takes %s s off every waiting time",
    "implant.chromeneon.revive": "You come back with %s%% health", "implant.chromeneon.cooldown_minutes": "Cooldown: %s minutes", "implant.chromeneon.pump": "Heals %s health", "implant.chromeneon.detox": "Bad effects are %s%% shorter",
    "implant.chromeneon.no_poison": "Poison doesn't work on you", "implant.chromeneon.no_wither": "Wither doesn't work on you", "implant.chromeneon.armor": "+%s armour", "implant.chromeneon.toughness": "+%s armour toughness",
    "implant.chromeneon.chance": "%s%% chance, at most once every 2 s", "implant.chromeneon.shock": "The shock does %s damage and slows", "implant.chromeneon.health": "+%s hearts",
    "implant.chromeneon.bounces": "Rounds can bounce %s times", "implant.chromeneon.bounce_angle": "They bounce at angles up to %s degrees", "implant.chromeneon.bounce_power": "%s%% more damage after a bounce",
    "implant.chromeneon.link_range": "Finds targets %s blocks further away", "implant.chromeneon.link_cone": "And %s degrees further from your crosshair", "implant.chromeneon.link_power": "Smart rounds do %s%% more damage",
    "implant.chromeneon.wire_reach": "Reaches %s blocks", "implant.chromeneon.leap_height": "Jumps %s blocks high",
    "key.chromeneon.blood_pump": "Blood Pump", "key.chromeneon.kerenzikov": "Dodge (Kerenzikov)", "key.chromeneon.optical_camo": "Optical Camo", "gui.chromeneon.tech_bench.takes": "%s s",
    **{f"hud.chromeneon.missing.{k}": f"You need {v} for that" for k, v in (("blood_pump", "a Blood Pump"), ("kerenzikov", "a Kerenzikov"), ("optical_camo", "Optical Camo"), ("berserk", "a Berserk"))},
    "settings.chromeneon.damage_counter": "Damage counter", "settings.chromeneon.damage_counter.about": "Shows next to an enemy how much damage you did to it",
    "subtitles.chromeneon.berserk": "Someone goes berserk", "subtitles.chromeneon.heart": "Heart beats", "subtitles.chromeneon.pump": "Blood Pump hisses", "subtitles.chromeneon.dodge": "Someone dodges", "subtitles.chromeneon.camo": "Air bends", "subtitles.chromeneon.shock": "Electricity crackles", "subtitles.chromeneon.wire": "Wire cracks", "subtitles.chromeneon.high_jump": "Springs release",
    "implant.chromeneon.toggle": "%s: switches it on and off", "implant.chromeneon.cooldown": "Cooldown: %s s", "implant.chromeneon.night": "Night vision for %s s per charge",
    "implant.chromeneon.night_always": "Night vision never runs out", "implant.chromeneon.shows_health": "Scans also show health", "implant.chromeneon.world_speed": "The world runs at %s%% speed", "implant.chromeneon.run": "You run %s%% faster",
    "implant.chromeneon.lasts": "Lasts up to %s s", "implant.chromeneon.reach": "Reaches %s blocks",
    "implant.chromeneon.air_jump": "%s in mid-air: jump once more", "implant.chromeneon.air_jumps": "%s in mid-air: jump twice more", "implant.chromeneon.jump_height": "Lifts you another %s blocks", "implant.chromeneon.soft_landing": "You can fall %s blocks further unhurt",
    "implant.chromeneon.fall_limit": "Won't work after falling more than %s blocks", "implant.chromeneon.empty_hand": "Punch with an empty hand", "implant.chromeneon.damage": "%s attack damage", "implant.chromeneon.speed": "%s attack speed", "implant.chromeneon.knockback": "%s knockback",
    "implant.chromeneon.wave": "Full punches also hit everything within %s blocks", "implant.chromeneon.blades": "%s: blades out or in. They need an empty hand", "implant.chromeneon.bleed": "Full hits cause bleeding for %s s", "implant.chromeneon.leap": "%s: leap at an enemy up to %s blocks away, every %s s",
    "effect.chromeneon.bleeding": "Bleeding", "death.attack.chromeneon.bleeding": "%1$s bled out", "death.attack.chromeneon.bleeding.player": "%1$s bled out while fighting %2$s", "key.chromeneon.blades": "Mantis Blades", "hud.chromeneon.slowed_by": "%s is using a Sandevistan",
    "hud.chromeneon.missing.reinforced_tendons": "You need Reinforced Tendons for that", "hud.chromeneon.missing.gorilla_arms": "You need Gorilla Arms for that", "hud.chromeneon.missing.mantis_blades": "You need Mantis Blades for that",
    "subtitles.chromeneon.tendons": "Tendons snap", "subtitles.chromeneon.gorilla": "Steel fist slams", "subtitles.chromeneon.blades": "Blades unfold", "subtitles.chromeneon.blades.in": "Blades fold away", "subtitles.chromeneon.cut": "Blades cut", "subtitles.chromeneon.leap": "Someone leaps",
    "key.category.chromeneon.implants": "Chrome & Neon", "key.chromeneon.scan": "Scan (Kiroshi Optics)", "key.chromeneon.night_vision": "Night vision (Kiroshi Optics)", "key.chromeneon.sandevistan": "Sandevistan, Berserk, Cyberdeck", "key.chromeneon.settings": "Effect settings",
    "settings.chromeneon.tab.effects": "Effects", "settings.chromeneon.tab.display": "Display", "settings.chromeneon.tab.world": "This world",
    "settings.chromeneon.hud": "Implant display", "settings.chromeneon.hud.about": "Shows your implants, how ready they are, and your Humanity", "settings.chromeneon.hud_corner": "Corner", "settings.chromeneon.hud_corner.about": "Where the implant display sits on your screen",
    "settings.chromeneon.hud_corner.bottom_left": "Bottom left", "settings.chromeneon.hud_corner.top_left": "Top left", "settings.chromeneon.hud_corner.top_right": "Top right", "settings.chromeneon.hud_corner.bottom_right": "Bottom right",
    "settings.chromeneon.hud_size": "Size", "settings.chromeneon.hud_size.about": "How big the implant display is", "settings.chromeneon.hud_keys": "Show keys", "settings.chromeneon.hud_keys.about": "Shows in each box which key uses that implant",
    "settings.chromeneon.enemies": "Enemies", "settings.chromeneon.enemies.about": "How tough gangers, drones, cyberpsychos and bosses are", "settings.chromeneon.enemies.easy": "Easy", "settings.chromeneon.enemies.normal": "Normal", "settings.chromeneon.enemies.hard": "Hard",
    "settings.chromeneon.nights": "Nights", "settings.chromeneon.nights.about": "How many gangers and drones come out at night", "settings.chromeneon.nights.off": "None", "settings.chromeneon.nights.few": "Few", "settings.chromeneon.nights.normal": "Normal",
    "settings.chromeneon.psychosis_hurts": "Cyberpsychosis hurts", "settings.chromeneon.psychosis_hurts.about": "When off, losing your mind no longer costs health",
    "settings.chromeneon.world.none": "Open a world first. These settings are kept for each world separately", "settings.chromeneon.world.mine": "These count for everyone who plays in this world", "settings.chromeneon.world.theirs": "Only the owner of this server can change these, in its chromeneon-server.toml file",
    "settings.chromeneon.title": "Chrome & Neon settings", "settings.chromeneon.reduce_flashing": "Reduce flashing", "settings.chromeneon.reduce_flashing.about": "Removes flicker, glitches, shaking and zoom kicks. Colours stay, but nothing jumps around",
    "settings.chromeneon.effects": "Effect detail", "settings.chromeneon.effects.about": "How many lights and sparks to draw. Lower it if the game feels slow", "settings.chromeneon.effects.full": "Full", "settings.chromeneon.effects.reduced": "Reduced", "settings.chromeneon.effects.minimal": "Minimal",
    "settings.chromeneon.screen_effects": "Screen effects", "settings.chromeneon.screen_effects.about": "Colour, blur and glitch effects over the whole screen, and the frame around a scan",
    "hud.chromeneon.missing.kiroshi": "You need Kiroshi Optics for that", "hud.chromeneon.missing.sandevistan": "You need a Sandevistan or a Berserk for that",
    "hud.chromeneon.scan.found": "Enemies found: %s", "hud.chromeneon.scan.clear": "No enemies in range", "hud.chromeneon.psychosis": "Cyberpsychosis", "hud.chromeneon.psychosis.help": "Use a Neuroblocker",
    "death.attack.chromeneon.cyberpsychosis": "%1$s lost their mind to the chrome", "death.attack.chromeneon.cyberpsychosis.player": "%1$s lost their mind to the chrome while fighting %2$s",
    "death.attack.chromeneon.surgery": "%1$s didn't survive the ripperdoc", "death.attack.chromeneon.surgery.player": "%1$s didn't survive the ripperdoc while fighting %2$s",
    **{f"skill.chromeneon.{n}": title for n, (title, _) in SKILLS.items()}, **{f"skill.chromeneon.{n}.about": about for n, (_, about) in SKILLS.items()}, **{f"perk.chromeneon.{n}": title for n, (title, _) in PERKS.items()}, **{f"perk.chromeneon.{n}.about": about for n, (_, about) in PERKS.items()},
    "key.chromeneon.skills": "Skills and Street Cred", "gui.chromeneon.skills.title": "Skills", "gui.chromeneon.skills.cred": "Street Cred", "gui.chromeneon.skills.point": "%s point to spend", "gui.chromeneon.skills.points": "%s points to spend", "gui.chromeneon.skills.bonus": "+%s%% power",
    "gui.chromeneon.skills.known": "Learned", "gui.chromeneon.skills.needs": "Needs %s %s. %s", "gui.chromeneon.skills.learn": "Click it again to learn it for 1 point", "gui.chromeneon.skills.learn2": "Click it again to learn it for 2 points",
    "gui.chromeneon.skills.poor": "Costs 1 point. Win fights and finish jobs for more Street Cred", "gui.chromeneon.skills.poor2": "Costs 2 points. Win fights and finish jobs for more Street Cred", "gui.chromeneon.skills.forget": "Start over: %s levels", "gui.chromeneon.skills.sure": "Click again to forget all",
    "hud.chromeneon.skill": "%s is now %s", "hud.chromeneon.skill.opens": "%s is now %s. A new perk is open", "hud.chromeneon.cred": "Street Cred %s. Points to spend: %s (%s)", "commands.chromeneon.skills": "All skills are now %s, Street Cred %s",
    "subtitles.chromeneon.skill": "Skill improves", "subtitles.chromeneon.cred": "Street Cred rises", "subtitles.chromeneon.perk": "Perk learned",
    **{f"item.chromeneon.{n}": v[0] for n, v in (*GRENADES.items(), *SUPPLIES.items())}, **{f"item.chromeneon.{n}.about": v[1] for n, v in (*GRENADES.items(), *SUPPLIES.items())}, "effect.chromeneon.red_haze": "Red Haze", "entity.chromeneon.grenade": "Grenade",
    "item.chromeneon.noodle_cup": "Noodle Cup", "item.chromeneon.noodle_cup.about": "Hot, salty, and gone in a minute", "item.chromeneon.street_burger": "Street Burger", "item.chromeneon.street_burger.about": "Don't ask what kind of meat", "item.chromeneon.street_skewer": "Street Skewer", "item.chromeneon.street_skewer.about": "Grilled on an engine block", "item.chromeneon.volt_cola": "Volt Cola", "item.chromeneon.volt_cola.about": "Quicker feet for 30 seconds",
    "hud.chromeneon.useless.first_aid": "You are not hurt", "hud.chromeneon.useless.ram_jolt": "You need a Cyberdeck for this", "subtitles.chromeneon.grenade.pin": "Grenade pin clicks", "subtitles.chromeneon.grenade.bounce": "Grenade bounces", "subtitles.chromeneon.grenade.flash": "Flash grenade bangs", "subtitles.chromeneon.grenade.emp": "EMP hums", "subtitles.chromeneon.grenade.fire": "Bottle breaks", "subtitles.chromeneon.grenade.smoke": "Smoke hisses", "subtitles.chromeneon.grenade.seek": "Seeker beeps",
    "subtitles.chromeneon.inhale": "Someone breathes in", "subtitles.chromeneon.inject": "Injector clicks", "subtitles.chromeneon.boost": "Heart beats faster",
    "commands.chromeneon.humanity": "Humanity is now %s (your limit is %s)", "commands.chromeneon.refresh": "All implants are ready and your Humanity is full", "entity.chromeneon.time_field": "Slowed Time",
    "gui.chromeneon.chair.remove": "Remove", "gui.chromeneon.chair.none": "You are not carrying an implant for this", "gui.chromeneon.chair.make": "Make one at a Tech Bench", "gui.chromeneon.chair.soon": "No implants for this yet",
    "gui.chromeneon.chair.too_much": "Your mind can't take that much", "gui.chromeneon.chair.humanity": "Humanity",
    "subtitles.chromeneon.sandevistan.start": "Time slows down", "subtitles.chromeneon.sandevistan.end": "Time speeds up", "subtitles.chromeneon.ready": "Implant ready", "subtitles.chromeneon.optics": "Optics switch", "subtitles.chromeneon.surgery": "Surgery",
    "subtitles.chromeneon.neuroblocker": "Neuroblocker hisses", "subtitles.chromeneon.psychosis": "A mind breaks", "subtitles.chromeneon.glitch": "Static crackles",
    "gui.chromeneon.chair.title": "Cyberware", "gui.chromeneon.chair.empty": "Empty", "gui.chromeneon.chair.hint": "Drag to turn", **{k: v for name, (title, about) in SYSTEMS.items() for k, v in ((f"cyberware.chromeneon.{name}", title), (f"cyberware.chromeneon.{name}.about", about))},
    **{f"block.chromeneon.{n}": t for n, t in city.NAMES.items()}, "block.chromeneon.snack_machine.price": "One emerald, please. Hold it and right click",
    **{f"item.chromeneon.{c}_bike": f"{c.capitalize()} Motorbike" for c in city.NEON}, "item.chromeneon.bike.about": "Place it on the ground and ride. Hit it to pick it up again", "entity.chromeneon.bike": "Motorbike", "entity.chromeneon.bike.charge": "Battery: %s%%", "entity.chromeneon.bike.low": "Battery low. Feed it redstone", "entity.chromeneon.bike.empty": "Battery empty. Feed it redstone", "hud.chromeneon.bike.speed": "km/h",
    "subtitles.chromeneon.bike.start": "Motorbike starts", "subtitles.chromeneon.bike.boost": "Motorbike boosts", "subtitles.chromeneon.bike.charge": "Battery charges", "subtitles.chromeneon.bike.hit": "Motorbike crashes",
    "entity.chromeneon.chair_seat": "Ripperdoc Chair", "entity.chromeneon.ganger.corporate": "Corporate Guard",
    "subtitles.chromeneon.bench.work": "Tech Bench welds", "subtitles.chromeneon.bench.done": "Tech Bench finishes", "subtitles.chromeneon.chair.sit": "Ripperdoc Chair lowers"})
json.dump(text, open(path, "w"), indent=2)
path = f"{ROOT}/assets/chromeneon/sounds.json"; s = json.load(open(path)); one = lambda f, sub=None: {**({"subtitle": f"subtitles.chromeneon.{sub}"} if sub else {}), "sounds": [CN + f]}
s.update({"block.tech_bench.work": one("block/bench_work", "bench.work"), "block.tech_bench.done": one("block/bench_done", "bench.done"), "block.ripperdoc_chair.sit": one("block/chair_sit", "chair.sit"), "ui.click": one("ui_click"),
    "implant.sandevistan.start": one("implant/sandevistan_start", "sandevistan.start"), "implant.sandevistan.end": one("implant/sandevistan_end", "sandevistan.end"), "implant.ready": one("implant/ready", "ready"),
    "implant.tendons.jump": one("implant/tendon_jump", "tendons"), "implant.gorilla.punch": one("implant/gorilla_punch", "gorilla"), "implant.mantis.out": one("implant/mantis_out", "blades"), "implant.mantis.in": one("implant/mantis_in", "blades.in"), "implant.mantis.cut": one("implant/mantis_cut", "cut"), "implant.mantis.leap": one("implant/mantis_leap", "leap"),
    "implant.optics.on": one("implant/optics_on", "optics"), "implant.optics.off": one("implant/optics_off", "optics"), "implant.fit": one("implant/fit", "surgery"), "implant.remove": one("implant/remove", "surgery"),
    "item.neuroblocker.use": one("item/neuroblocker_use", "neuroblocker"), "humanity.psychosis": one("implant/psychosis", "psychosis"), "humanity.glitch": one("implant/glitch", "glitch")})
s.update({"weapon.pistol.fire": one("weapon/pistol_fire", "gunshot"), "weapon.shotgun.fire": one("weapon/shotgun_fire", "gunshot"), "weapon.smart_rifle.fire": one("weapon/smart_fire", "gunshot"), "weapon.smg.fire": one("weapon/smg_fire", "gunshot"), "weapon.revolver.fire": one("weapon/revolver_fire", "gunshot"), "weapon.sniper.fire": one("weapon/sniper_fire", "gunshot"), "weapon.silenced": one("weapon/silenced", "silenced"), "weapon.bolt": one("weapon/bolt", "reload"), "weapon.cylinder": one("weapon/cylinder", "reload"), "weapon.fit": one("weapon/fit", "fit"), "weapon.dry": one("weapon/dry", "dry"), "weapon.smart_rifle.lock": one("weapon/smart_lock"),
    "weapon.magazine.out": one("weapon/mag_out", "reload"), "weapon.magazine.in": one("weapon/mag_in", "reload"), "weapon.rack": one("weapon/rack", "reload"), "weapon.shell": one("weapon/shell_in", "reload"), "weapon.pump": one("weapon/pump", "reload"),
    "weapon.bullet.hit": one("weapon/bullet_hit", "bullet"), "weapon.bullet.ricochet": one("weapon/ricochet", "ricochet"), "weapon.hit": one("weapon/hit"), "weapon.headshot": one("weapon/headshot"),
    "weapon.katana.swing": one("weapon/katana_swing", "katana"), "weapon.katana.cut": one("weapon/katana_cut", "katana.hit"), "weapon.katana.block": one("weapon/katana_block", "katana.block"), "weapon.katana.deflect": one("weapon/katana_deflect", "katana.block"), "weapon.katana.draw": one("weapon/katana_draw", "katana.draw")})
s.update({"implant.berserk.start": one("implant/berserk_start", "berserk"), "implant.berserk.end": one("implant/berserk_end", "berserk"), "implant.second_heart": one("implant/second_heart", "heart"), "implant.blood_pump": one("implant/blood_pump", "pump"), "implant.heal_on_kill": one("implant/heal_on_kill"),
    "implant.kerenzikov": one("implant/kerenzikov", "dodge"), "implant.adreno_trigger": one("implant/adreno_trigger", "heart"), "implant.optical_camo.on": one("implant/camo_on", "camo"), "implant.optical_camo.off": one("implant/camo_off", "camo"), "implant.shock_n_awe": one("implant/shock", "shock"),
    "implant.monowire.swing": one("implant/wire_swing", "wire"), "implant.monowire.hit": one("implant/wire_hit", "wire"), "implant.fortified_ankles": one("implant/high_jump", "high_jump")})
json.dump(s, open(path, "w"), indent=2); print("data made")
