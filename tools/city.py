"""The names of the city blocks, shared by make_city.py (how they look, and the buildings) and make_data.py (recipes, drops, texts)."""
NEON = {"cyan": ("#19e6ff", "#ff2fb4", "cyan_dye"), "magenta": ("#ff2fb4", "#19e6ff", "magenta_dye"), "yellow": ("#ffd21f", "#ff4b3a", "yellow_dye"),
        "orange": ("#ff7a1a", "#ffe08a", "orange_dye"), "green": ("#3dff7c", "#e8ff5a", "lime_dye"), "violet": ("#a45bff", "#3ad9ff", "purple_dye")}   # its colour, the second colour in its signs, the dye it's made with
PICTURES = ["bowl", "eye", "skull", "bolt", "heart", "cross", "glass", "cat", "chip", "arrow", "moon", "open"]   # NeonSignBlock.PICTURES counts them
FAMILIES = {"wet_asphalt": ("Wet Asphalt", False), "concrete_panel": ("Concrete Panel", True), "dark_panel": ("Dark Panel", True)}   # True: also has a wall
SINGLE = {"road_line": "Road Line", "shutter": "Shop Shutter", "vent": "Vent", "steel_grate": "Steel Grate", "pipe": "Pipe", "antenna": "Antenna", "warm_window": "Warm City Window", "cold_window": "Cold City Window", "snack_machine": "Snack Machine"}
NAMES = dict(SINGLE)
for n, (title, wall) in FAMILIES.items():
    NAMES |= {n: title, n + "_stairs": title + " Stairs", n + "_slab": title + " Slab"}
    if wall: NAMES[n + "_wall"] = title + " Wall"
for c in NEON: NAMES |= {f"{c}_neon_tube": f"{c.capitalize()} Neon Tube", f"{c}_neon_sign": f"{c.capitalize()} Neon Sign"}
