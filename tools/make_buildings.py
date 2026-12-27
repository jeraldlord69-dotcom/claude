"""The buildings of the city, block by block. Writes the files the game places them from. Run: python3 tools/make_buildings.py
x goes to the right, y up, z away from the street: the front looks north (z = 0). y = 0 is the ground itself."""
import gzip, math, os, random, struct
from city import NAMES, PICTURES
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources/data/chromeneon/structure")
VERSION = 5141   # the data version of Minecraft 26.4.1

# ---- Minecraft's own file format -------------------------------------------------------------------------------------
class B(int): pass
def kind(v): return 1 if isinstance(v, (B, bool)) else 3 if isinstance(v, int) else 6 if isinstance(v, float) else 8 if isinstance(v, str) else 9 if isinstance(v, list) else 10
def text(s): s = s.encode(); return struct.pack(">H", len(s)) + s
def body(v):
    k = kind(v)
    if k == 1: return struct.pack(">b", v)
    if k == 3: return struct.pack(">i", v)
    if k == 6: return struct.pack(">d", v)
    if k == 8: return text(v)
    if k == 9: return struct.pack(">bi", kind(v[0]) if v else 0, len(v)) + b"".join(map(body, v))
    return b"".join(struct.pack(">b", kind(x)) + text(n) + body(x) for n, x in v.items()) + b"\0"

SIDES = {"north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0)}
def parse(s):
    """'pipe[axis=x]' becomes its full name and its states."""
    name, _, rest = s.partition("["); return (name if ":" in name else ("chromeneon:" if name in NAMES or name in ("tech_bench", "ripperdoc_chair") else "minecraft:") + name), dict(p.split("=") for p in rest[:-1].split(",")) if rest else {}

SOLID = set("""coal_block gravel dirt grass_block podzol moss_block mossy_cobblestone polished_andesite polished_blackstone smooth_stone blast_furnace waxed_exposed_copper waxed_exposed_cut_copper
    waxed_oxidized_cut_copper waxed_weathered_copper dark_oak_planks spruce_planks stripped_dark_oak_log stripped_mangrove_log cherry_log jigsaw""".split())   # more full blocks that bars and walls hold on to
class Building:
    def __init__(self, name, *size): self.name, self.size, self.blocks, self.data, self.people = name, size, {}, {}, []
    def set(self, x, y, z, block, **data):
        assert all(0 <= v < s for v, s in zip((x, y, z), self.size)), (self.name, x, y, z, block)
        self.blocks[x, y, z] = parse(block); self.data.pop((x, y, z), None)
        if data: self.data[x, y, z] = data
    def fill(self, x0, y0, z0, x1, y1, z1, block):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1): self.set(x, y, z, block(x, y, z) if callable(block) else block)
    def walls(self, x0, y0, z0, x1, y1, z1, block):
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                if x in (x0, x1) or z in (z0, z1): self.fill(x, y0, z, x, y1, z, block)
    def air(self, *box): self.fill(*box, "air")
    def tube(self, color, x, y, z, facing, across=False): self.set(x, y, z, f"{color}_neon_tube[facing={facing},across={str(across).lower()}]")
    def line(self, color, x0, y0, z0, x1, y1, z1, facing):
        across = (x0 != x1) if facing in ("up", "down") else y0 == y1
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1): self.tube(color, x, y, z, facing, across)
    def sign(self, color, picture, x, y, z, facing="north"): self.set(x, y, z, f"{color}_neon_sign[facing={facing},picture={PICTURES.index(picture)}]")
    def chest(self, x, y, z, table, facing="north", what="chest"): self.set(x, y, z, f"{what}[facing={facing}]", id=f"minecraft:{what}", LootTable=f"chromeneon:chests/{table}")
    def person(self, who, x, y, z, turned=180.0, **more): self.people.append((x + .5, float(y), z + .5, {"id": f"chromeneon:{who}", "PersistenceRequired": B(1), **more}))
    def stairs(self, name, x, y, z, facing, half="bottom"): self.set(x, y, z, f"{name}_stairs[facing={facing},half={half}]")
    def ladder(self, x, y0, y1, z, facing): self.fill(x, y0, z, x, y1, z, f"ladder[facing={facing}]")
    def joint(self, x, z, facing, name, pool="minecraft:empty", becomes="wet_asphalt", first=0):
        """A connector on the ground: the game puts a piece from the pool against it, one whose own connector has this name.
        A connector with an empty pool is the way in: only that one carries the name, so no piece is ever put on backwards."""
        self.set(x, 0, z, f"jigsaw[orientation={facing}_up]", id="minecraft:jigsaw", name=f"chromeneon:{name}" if pool == "minecraft:empty" else "chromeneon:out", target=f"chromeneon:{name}", pool=pool, final_state=f"chromeneon:{becomes}", joint="aligned", placement_priority=first, selection_priority=first)
    def pavement(self, x0, z0, x1, z1): self.fill(x0, 0, z0, x1, 0, z1, "wet_asphalt")

    def joined(self, at):
        """Bars and walls have to be told which neighbours they reach out to."""
        name, props = self.blocks[at]
        thin, wall = name == "minecraft:iron_bars", name.endswith("_wall")
        if not thin and not wall: return props
        props = dict(props); hits = {}
        for side, (dx, dy, dz) in SIDES.items():
            other = self.blocks.get((at[0] + dx, at[1] + dy, at[2] + dz), ("minecraft:air", {}))[0].split(":")[1]
            hits[side] = other == "iron_bars" or other.endswith("_wall") or other in SOLID or other in ("dark_panel", "concrete_panel", "shutter", "vent", "warm_window", "cold_window", "wet_asphalt", "steel_grate", "redstone_lamp", "redstone_block", "iron_block", "gold_block", "bookshelf", "barrel", "note_block", "jukebox", "smooth_quartz", "sea_lantern") or other.endswith("_concrete") or other.endswith("_wool")
            props[side] = str(hits[side]).lower() if thin else "low" if hits[side] else "none"
        if wall: props["up"] = str(not (hits["north"] and hits["south"] and not hits["east"] and not hits["west"] or hits["east"] and hits["west"] and not hits["north"] and not hits["south"]) or at[1] + 1 < self.size[1] and self.blocks.get((at[0], at[1] + 1, at[2]), ("minecraft:air",))[0] != "minecraft:air").lower()
        return props

    def write(self):
        palette, blocks = [], []
        for at in sorted(self.blocks, key=lambda a: (a[1], a[2], a[0])):
            name, _ = self.blocks[at]; props = self.joined(at); entry = {"id": name, **({"properties": props} if props else {})}
            if entry not in palette: palette.append(entry)
            blocks.append({"pos": list(at), "state": palette.index(entry), **({"nbt": self.data[at]} if at in self.data else {})})
        people = [{"pos": [x, y, z], "blockPos": [int(x), int(y), int(z)], "nbt": nbt} for x, y, z, nbt in self.people]
        whole = {"size": list(self.size), "entities": people, "blocks": blocks, "palette": palette, "DataVersion": VERSION}
        os.makedirs(OUT, exist_ok=True)
        with open(f"{OUT}/{self.name}.nbt", "wb") as f: f.write(gzip.compress(b"\x0a" + text("") + body(whole), mtime=0))
        print(f"{self.name}: {self.size[0]} x {self.size[1]} x {self.size[2]}, {len(blocks)} blocks, {len(palette)} kinds, {len(people)} people")

# ---- Things that come back -------------------------------------------------------------------------------------------
def lamp(b, x, z, color, facing="north", high=4):
    """A street light with an arm of neon."""
    dx, _, dz = SIDES[facing]; b.fill(x, 1, z, x, high, z, "pipe[axis=y]"); b.set(x, high + 1, z, "dark_panel_slab[type=bottom]")
    b.set(x + dx, high + 1, z + dz, "dark_panel_slab[type=bottom]"); b.tube(color, x + dx, high, z + dz, "down", facing in ("east", "west"))
def board(b, x0, y0, x1, y1, z, block="dark_panel"): b.fill(x0, y0, z, x1, y1, z, block)
def window(rng, off=.3): return rng.choice(["warm", "warm", "cold"]) + f"_window[lit={'false' if rng.random() < off else 'true'}]"

def noodle_bar():
    b = Building("noodle_bar", 11, 8, 9); b.pavement(0, 0, 10, 8); b.air(0, 1, 0, 10, 6, 8); b.fill(1, 0, 4, 9, 0, 7, "dark_panel")
    b.fill(1, 1, 7, 9, 3, 7, "concrete_panel"); b.fill(1, 1, 5, 1, 3, 6, "concrete_panel"); b.fill(9, 1, 5, 9, 3, 6, "concrete_panel"); b.set(3, 2, 7, "warm_window"); b.set(7, 2, 7, "vent")
    for x in (1, 9): b.fill(x, 1, 3, x, 3, 3, "pipe[axis=y]")
    b.fill(2, 1, 4, 8, 1, 4, "dark_panel"); b.fill(2, 2, 4, 8, 2, 4, "smooth_quartz_slab[type=bottom]"); b.set(1, 1, 4, "dark_panel"); b.set(9, 1, 4, "iron_trapdoor[facing=north,half=top,open=false]")
    for x in (3, 5, 7): b.set(x, 1, 3, "dark_panel_slab[type=bottom]")
    b.set(4, 1, 6, "smoker[facing=north,lit=true]"); b.set(5, 1, 6, "water_cauldron[level=3]"); b.set(6, 1, 6, "furnace[facing=north,lit=false]"); b.chest(3, 1, 6, "noodle_bar", what="barrel"); b.set(7, 1, 6, "crafting_table"); b.set(2, 1, 6, "barrel[facing=up]"); b.set(8, 2, 6, "potted_bamboo"); b.set(8, 1, 6, "barrel[facing=up]")
    b.fill(0, 4, 2, 10, 4, 8, "dark_panel_slab[type=bottom]"); b.fill(1, 4, 3, 9, 4, 7, "dark_panel"); b.line("orange", 0, 3, 2, 10, 3, 2, "down"); b.line("magenta", 2, 3, 5, 8, 3, 5, "down")
    board(b, 3, 5, 7, 6, 4); b.sign("orange", "bowl", 4, 5, 3); b.sign("cyan", "open", 6, 5, 3); b.line("magenta", 3, 6, 3, 7, 6, 3, "north"); b.set(1, 5, 6, "vent"); b.set(2, 5, 6, "pipe[axis=y]"); b.set(9, 5, 7, "antenna"); b.set(9, 6, 7, "antenna")
    b.set(0, 1, 5, "snack_machine[facing=west]"); b.set(10, 1, 6, "barrel[facing=up]"); b.set(10, 1, 5, "dark_panel_slab[type=bottom]"); b.set(10, 2, 6, "lantern")
    b.person("fixer", 5, 1, 1, stays=2000000000); b.joint(5, 0, "north", "lot"); return b

def clinic():
    b = Building("clinic", 13, 9, 13); b.pavement(0, 0, 12, 12); b.air(0, 1, 0, 12, 8, 12); b.fill(1, 0, 3, 11, 0, 11, "concrete_panel"); b.walls(1, 1, 3, 11, 4, 11, "dark_panel"); b.fill(1, 5, 3, 11, 5, 11, "dark_panel"); b.fill(2, 0, 4, 10, 0, 10, "smooth_quartz")
    for x in (1, 4, 8, 11): b.fill(x, 1, 3, x, 4, 3, "concrete_panel")
    for x in (2, 3): b.fill(x, 2, 3, x, 3, 3, "cold_window")
    for x in (9, 10): b.fill(x, 1, 3, x, 3, 3, "shutter")
    b.fill(5, 1, 3, 5, 3, 3, "dark_panel"); b.fill(7, 1, 3, 7, 3, 3, "dark_panel"); b.air(6, 1, 3, 6, 2, 3); b.line("green", 5, 1, 2, 5, 3, 2, "north"); b.line("green", 7, 1, 2, 7, 3, 2, "north"); b.tube("green", 6, 3, 2, "north", True)
    board(b, 4, 6, 8, 7, 4); b.sign("green", "cross", 5, 6, 3); b.sign("cyan", "eye", 7, 6, 3); b.line("green", 4, 7, 3, 8, 7, 3, "north"); b.sign("magenta", "heart", 10, 4, 2); b.sign("cyan", "chip", 2, 4, 2)
    # Inside: a waiting room, and behind a wall the chair
    b.fill(2, 1, 7, 10, 4, 7, "concrete_panel"); b.air(6, 1, 7, 7, 3, 7); b.line("cyan", 3, 4, 5, 9, 4, 5, "down"); b.line("magenta", 3, 4, 9, 9, 4, 9, "down")
    for x in (2, 3, 4): b.stairs("quartz", x, 1, 6, "south")
    b.set(10, 1, 5, "snack_machine[facing=west]"); b.set(10, 1, 6, "potted_fern"); b.fill(8, 1, 6, 9, 1, 6, "dark_panel_slab[type=top]"); b.set(8, 2, 6, "lantern")
    b.set(5, 1, 9, "ripperdoc_chair[facing=south,part=foot,occupied=false]", id="chromeneon:ripperdoc_chair"); b.set(5, 1, 10, "ripperdoc_chair[facing=south,part=head,occupied=false]"); b.set(9, 1, 10, "tech_bench[facing=north]", id="chromeneon:tech_bench"); b.chest(2, 1, 10, "clinic"); b.set(3, 1, 10, "brewing_stand", id="minecraft:brewing_stand"); b.set(2, 1, 9, "water_cauldron[level=2]"); b.set(10, 1, 8, "bookshelf"); b.set(10, 2, 8, "bookshelf"); b.set(7, 2, 11, "vent"); b.set(4, 2, 11, "cold_window"); b.set(6, 2, 11, "cold_window")
    for z in (5, 9): b.set(1, 2, z, "cold_window"); b.set(11, 2, z, "cold_window")
    b.fill(1, 6, 3, 1, 6, 3, "dark_panel_wall"); b.set(9, 6, 9, "vent"); b.set(9, 6, 8, "pipe[axis=z]"); b.set(9, 6, 7, "pipe[axis=z]"); b.set(2, 6, 10, "antenna"); b.set(2, 7, 10, "antenna")
    lamp(b, 0, 1, "cyan", "east"); b.set(12, 1, 8, "barrel[facing=up]"); b.set(12, 1, 9, "barrel[facing=east]"); b.set(12, 2, 8, "dark_panel_slab[type=bottom]")
    b.person("security_drone", 6, 3, 1); b.person("ganger", 9, 1, 8, gang=1); b.person("ganger", 4, 1, 5, gang=1); b.joint(6, 0, "north", "lot"); return b

def relay():
    b = Building("relay", 11, 21, 11); b.pavement(0, 0, 10, 10); b.air(0, 1, 0, 10, 18, 10); b.fill(1, 0, 1, 9, 0, 9, "concrete_panel")
    for x, z in ((2, 2), (8, 2), (2, 8), (8, 8)): b.fill(x, 1, z, x, 13, z, "pipe[axis=y]"); b.set(x, 1, z, "concrete_panel")
    b.fill(5, 1, 5, 5, 14, 5, "dark_panel"); b.ladder(5, 1, 14, 4, "north")
    for y in (5, 9, 14):
        top = y == 14; b.fill(2, y, 2, 8, y, 8, "steel_grate"); b.fill(2, y, 2, 8, y, 2, "dark_panel"); b.fill(2, y, 8, 8, y, 8, "dark_panel"); b.fill(2, y, 2, 2, y, 8, "dark_panel"); b.fill(8, y, 2, 8, y, 8, "dark_panel")
        b.set(5, y, 5, "dark_panel"); b.set(5, y, 4, "ladder[facing=north]")
        if top: b.walls(2, y + 1, 2, 8, y + 1, 8, "iron_bars")
        for color, box, face in (("violet", (2, y, 1, 8, y, 1), "north"), ("violet", (2, y, 9, 8, y, 9), "south"), ("cyan", (1, y, 2, 1, y, 8), "west"), ("cyan", (9, y, 2, 9, y, 8), "east")): b.line(color, *box, face)
    for y0, y1 in ((1, 4), (6, 8), (10, 13)): b.line("violet", 5, y0, 6, 5, y1, 6, "south"); b.line("cyan", 4, y0, 5, 4, y1, 5, "west"); b.line("cyan", 6, y0, 5, 6, y1, 5, "east")
    b.fill(5, 15, 5, 5, 16, 5, "dark_panel"); b.fill(5, 17, 5, 5, 20, 5, "antenna"); b.sign("violet", "bolt", 5, 16, 4); b.sign("violet", "chip", 5, 16, 6, "south"); b.set(4, 16, 5, "concrete_panel_slab[type=top]"); b.set(6, 16, 5, "concrete_panel_slab[type=top]")
    b.chest(3, 15, 7, "relay"); b.set(7, 15, 7, "redstone_lamp[lit=true]"); b.set(7, 15, 3, "vent"); b.set(3, 6, 3, "barrel[facing=up]"); b.set(7, 6, 7, "vent"); b.set(3, 10, 7, "vent"); b.set(7, 10, 3, "barrel[facing=up]")
    b.walls(3, 1, 7, 4, 2, 7, "vent"); b.set(7, 1, 7, "redstone_block"); b.set(7, 1, 6, "vent"); lamp(b, 10, 0, "violet", "west")
    b.person("security_drone", 3, 7, 6); b.person("security_drone", 7, 11, 6); b.person("security_drone", 6, 17, 3); b.joint(5, 0, "north", "lot"); return b

def hideout():
    b = Building("hideout", 17, 10, 17); b.pavement(0, 0, 16, 16); b.air(0, 1, 0, 16, 9, 16); b.fill(1, 0, 6, 15, 0, 15, "dark_panel"); b.fill(2, 0, 7, 14, 0, 14, "polished_andesite")
    b.fill(4, 0, 0, 4, 0, 5, "road_line[axis=z]")
    for y, block in ((1, "dark_panel"), (2, "concrete_panel"), (3, "concrete_panel"), (4, "concrete_panel"), (5, "dark_panel")): b.walls(1, y, 6, 15, y, 15, block)
    b.fill(2, 5, 7, 14, 5, 14, "dark_panel"); b.walls(1, 6, 6, 15, 6, 15, "dark_panel_wall")
    b.fill(3, 1, 6, 6, 3, 6, "shutter"); b.air(5, 1, 6, 5, 2, 6); b.set(4, 1, 6, "shutter"); b.fill(3, 4, 6, 6, 4, 6, "dark_panel"); b.air(10, 1, 6, 10, 2, 6)
    for x in (12, 13): b.fill(x, 2, 6, x, 3, 6, "warm_window")
    for z in (9, 12): b.fill(1, 3, z, 1, 3, z, "warm_window"); b.set(15, 3, z, "cold_window"); b.set(15, 2, z, "vent")
    # The big sign over the shutter, and a frame of neon
    board(b, 2, 6, 7, 8, 7); b.sign("magenta", "skull", 3, 7, 6); b.sign("magenta", "skull", 6, 7, 6); b.sign("yellow", "bolt", 4, 7, 6); b.sign("yellow", "bolt", 5, 7, 6); b.line("magenta", 2, 8, 6, 7, 8, 6, "north"); b.line("magenta", 2, 4, 5, 7, 4, 5, "north"); b.line("magenta", 2, 1, 5, 2, 3, 5, "north"); b.line("magenta", 7, 1, 5, 7, 3, 5, "north")
    b.sign("cyan", "arrow", 9, 3, 5); b.line("yellow", 9, 5, 5, 15, 5, 5, "north"); b.sign("orange", "cat", 14, 2, 5)
    # Yard: a fire, crates and a fence with a gap
    for x in range(17):
        if x not in (4, 5, 6, 10, 11): b.set(x, 1, 1, "concrete_panel_wall" if x % 4 == 0 else "iron_bars"); b.set(x, 2, 1, "iron_bars") if x % 4 else b.set(x, 2, 1, "dark_panel_slab[type=bottom]")
    b.set(13, 1, 3, "campfire[lit=true,signal_fire=true]", id="minecraft:campfire"); b.stairs("dark_panel", 15, 1, 3, "east"); b.set(1, 1, 3, "barrel[facing=up]"); b.set(1, 1, 4, "barrel[facing=east]"); b.set(1, 2, 3, "barrel[facing=up]"); b.set(2, 1, 3, "shutter"); lamp(b, 8, 3, "yellow", "west")
    # Inside: a garage on the left, their room on the right
    b.fill(8, 1, 7, 8, 4, 14, "concrete_panel"); b.air(8, 1, 10, 8, 2, 11); b.line("magenta", 3, 4, 10, 6, 4, 10, "down"); b.line("cyan", 10, 4, 9, 13, 4, 9, "down"); b.line("cyan", 10, 4, 12, 13, 4, 12, "down")
    b.fill(3, 1, 12, 5, 1, 13, "dark_panel_slab[type=top]"); b.set(3, 2, 13, "lantern"); b.set(2, 1, 14, "anvil[facing=north]"); b.set(7, 1, 14, "barrel[facing=up]"); b.set(7, 2, 14, "barrel[facing=up]"); b.chest(6, 1, 14, "hideout_garage", what="barrel"); b.set(7, 1, 13, "iron_block"); b.set(2, 1, 8, "smithing_table"); b.set(2, 1, 9, "vent")
    b.chest(14, 1, 14, "hideout"); b.set(13, 1, 14, "barrel[facing=up]"); b.set(13, 2, 14, "yellow_candle[candles=3,lit=true]")
    for x, c in ((9, "black"), (11, "red")): b.set(x, 1, 14, f"{c}_bed[facing=south,part=head]"); b.set(x, 1, 13, f"{c}_bed[facing=south,part=foot]")
    b.fill(11, 1, 9, 12, 1, 9, "dark_panel_slab[type=top]"); b.stairs("dark_panel", 11, 1, 10, "south"); b.stairs("dark_panel", 12, 1, 8, "north"); b.set(14, 1, 7, "snack_machine[facing=west]"); b.sign("magenta", "glass", 14, 3, 10, "west"); b.sign("magenta", "skull", 11, 3, 14)
    b.fill(16, 1, 13, 16, 5, 13, "ladder[facing=east]"); b.set(15, 6, 13, "air"); b.set(4, 6, 12, "vent"); b.set(5, 6, 12, "pipe[axis=x]"); b.set(6, 6, 12, "pipe[axis=x]"); b.set(7, 6, 12, "vent"); b.fill(14, 6, 7, 14, 8, 7, "antenna")
    for x, y, z in ((5, 1, 3), (11, 1, 3), (5, 1, 9), (11, 1, 11), (12, 6, 10)): b.person("ganger", x, y, z, gang=2)
    b.joint(8, 0, "north", "lot"); return b

def flats():
    rng = random.Random(8); b = Building("flats", 14, 25, 14); b.pavement(0, 0, 13, 13); b.air(0, 1, 0, 13, 22, 13)
    for floor in range(4):
        y = 1 + floor * 5; b.walls(2, y, 2, 11, y + 3, 11, "concrete_panel"); b.fill(2, y + 4, 2, 11, y + 4, 11, "dark_panel")
        for x, z in ((2, 2), (11, 2), (2, 11), (11, 11)): b.fill(x, y, z, x, y + 4, z, "dark_panel")
        if floor:
            for i in (4, 5, 8, 9):
                for h in (1, 2):
                    for at in ((i, 2), (i, 11), (2, i), (11, i)): b.set(at[0], y + h, at[1], window(rng))
            for x in (6, 7): b.set(x, y + 1, 2, "vent")
        b.line(("magenta", "cyan", "violet", "magenta")[floor], 5, y + 3, 6, 8, y + 3, 6, "down")
    b.fill(2, 0, 2, 11, 0, 11, "dark_panel"); b.fill(3, 0, 3, 10, 0, 10, "polished_andesite")
    # The way in, and a ladder all the way up
    b.air(6, 1, 2, 7, 2, 2); b.fill(5, 3, 1, 8, 3, 1, "dark_panel_slab[type=top]"); b.line("cyan", 5, 1, 1, 5, 2, 1, "north"); b.line("cyan", 8, 1, 1, 8, 2, 1, "north"); b.set(3, 2, 2, "warm_window"); b.set(4, 2, 2, "warm_window"); b.set(9, 2, 2, "cold_window"); b.set(10, 2, 2, "cold_window")
    b.ladder(10, 1, 20, 10, "north")
    # Neon up the corners and a sign that sticks out over the street
    for x in (2, 11): b.line("magenta", x, 1, 1, x, 20, 1, "north")
    for z, c in ((2, "violet"), (11, "cyan")): b.line(c, 1, 6, z, 1, 20, z, "west"); b.line(c, 12, 6, z, 12, 20, z, "east")
    b.fill(12, 7, 3, 13, 14, 3, "dark_panel")
    for y, c, p in ((13, "yellow", "moon"), (11, "magenta", "cat"), (9, "cyan", "glass"), (7, "orange", "arrow")): b.sign(c, p, 13, y, 2); b.sign(c, p, 13, y, 4, "south")
    b.set(3, 1, 10, "snack_machine[facing=north]"); b.set(4, 1, 10, "barrel[facing=up]"); b.stairs("dark_panel", 3, 1, 5, "west"); b.stairs("dark_panel", 3, 1, 6, "west"); b.set(3, 1, 4, "potted_bamboo"); b.fill(9, 1, 4, 9, 1, 5, "dark_panel_slab[type=top]"); b.set(9, 2, 4, "lantern")
    for floor, bed in ((1, "cyan"), (2, "purple"), (3, "black")):
        y = 1 + floor * 5; b.set(3, y, 10, f"{bed}_bed[facing=south,part=head]"); b.set(3, y, 9, f"{bed}_bed[facing=south,part=foot]"); b.set(4, y, 10, "barrel[facing=up]"); b.set(4, y + 1, 10, "lantern"); b.set(3, y, 3, "bookshelf"); b.set(3, y + 1, 3, "bookshelf"); b.set(4, y, 3, ("crafting_table", "furnace[facing=south]", "smoker[facing=south]")[floor - 1]); b.set(10, y, 4, "dark_panel_slab[type=top]"); b.stairs("dark_panel", 9, y, 4, "west")
        b.set(6, y, 8, f"{bed}_carpet"); b.set(7, y, 8, f"{bed}_carpet"); b.set(6, y, 7, f"{bed}_carpet"); b.set(7, y, 7, f"{bed}_carpet")
    b.chest(3, 6, 6, "flat", "east"); b.chest(3, 16, 6, "flat_top", "east"); b.walls(2, 21, 2, 11, 21, 11, "dark_panel_wall")
    board(b, 4, 21, 9, 23, 4); b.sign("violet", "moon", 5, 22, 3); b.sign("violet", "open", 6, 22, 3); b.sign("cyan", "glass", 7, 22, 3); b.sign("cyan", "cat", 8, 22, 3); b.line("violet", 4, 23, 3, 9, 23, 3, "north"); b.line("violet", 4, 21, 3, 9, 21, 3, "north"); b.set(4, 21, 9, "vent"); b.set(5, 21, 9, "vent"); b.set(4, 22, 9, "pipe[axis=y]"); b.fill(7, 21, 9, 7, 24, 9, "antenna"); b.set(10, 21, 10, "air")
    b.person("ganger", 6, 1, 6, gang=0); b.person("ganger", 6, 11, 5, gang=0); b.person("ganger", 7, 16, 8, gang=0); b.person("security_drone", 6, 23, 7); b.joint(7, 0, "north", "lot"); return b

def corner():
    b = Building("street_corner", 13, 7, 13); b.pavement(0, 0, 12, 12); b.air(0, 1, 0, 12, 6, 12)
    b.fill(4, 0, 0, 4, 0, 3, "road_line[axis=z]"); b.fill(4, 0, 9, 4, 0, 12, "road_line[axis=z]"); b.fill(0, 0, 6, 1, 0, 6, "road_line[axis=x]")
    b.fill(8, 0, 0, 12, 0, 12, "concrete_panel"); b.fill(8, 1, 7, 12, 3, 7, "dark_panel"); b.fill(8, 4, 7, 12, 4, 7, "dark_panel_slab[type=bottom]"); b.fill(12, 1, 4, 12, 3, 6, "dark_panel"); b.fill(8, 4, 4, 12, 4, 6, "dark_panel_slab[type=bottom]"); b.set(8, 1, 4, "iron_bars"); b.set(8, 2, 4, "iron_bars"); b.set(8, 3, 4, "iron_bars")
    b.stairs("dark_panel", 9, 1, 6, "south"); b.stairs("dark_panel", 10, 1, 6, "south"); b.set(11, 1, 6, "snack_machine[facing=north]"); b.sign("cyan", "arrow", 9, 3, 6); b.sign("yellow", "moon", 10, 3, 6); b.line("cyan", 9, 3, 5, 11, 3, 5, "down"); b.line("magenta", 8, 3, 8, 12, 3, 8, "south"); b.sign("magenta", "cat", 9, 2, 8, "south"); b.sign("orange", "bowl", 11, 2, 8, "south"); b.sign("yellow", "eye", 10, 2, 8, "south")
    lamp(b, 7, 1, "yellow", "west"); lamp(b, 7, 11, "magenta", "west"); b.chest(12, 1, 9, "street", what="barrel", facing="up"); b.set(12, 1, 10, "barrel[facing=up]"); b.set(11, 1, 10, "vent"); b.set(12, 2, 10, "dark_panel_slab[type=bottom]"); b.fill(12, 1, 1, 12, 1, 1, "potted_bamboo"); return b

# ---- Downtown: pieces that the game puts together, a different way every time ------------------------------------------
def car(b, x, z, color, glass="black"):
    """Five long, along z, with its nose to the north."""
    for i, side in ((0, "west"), (1, "east")):
        b.set(x + i, 1, z, f"{color}_concrete_stairs[facing=south,half=bottom]"); b.fill(x + i, 1, z + 1, x + i, 1, z + 3, f"{color}_concrete"); b.set(x + i, 1, z + 4, f"{color}_concrete_slab[type=bottom]"); b.set(x + i, 2, z + 1, f"{glass}_stained_glass"); b.set(x + i, 2, z + 2, f"{color}_concrete_slab[type=bottom]"); b.set(x + i, 2, z + 3, f"{glass}_stained_glass")
def road(b, x0, x1, z0, z1, along="z"):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1): b.set(x, 0, z, "wet_asphalt")
    if along == "z": [b.set((x0 + x1) // 2, 0, z, "road_line[axis=z]") for z in range(z0, z1 + 1) if z % 4 < 2]
    else: [b.set(x, 0, (z0 + z1) // 2, "road_line[axis=x]") for x in range(x0, x1 + 1) if x % 4 < 2]
def crossroad():
    b = Building("crossroad", 15, 9, 15); b.fill(0, 0, 0, 14, 0, 14, "concrete_panel"); b.air(0, 1, 0, 14, 8, 14); road(b, 4, 10, 0, 14); b.fill(0, 0, 4, 14, 0, 10, "wet_asphalt"); b.fill(4, 0, 4, 10, 0, 10, "wet_asphalt")
    for i in range(4, 11, 2):   # crossings
        for x, z in ((i, 1), (i, 2), (i, 12), (i, 13), (1, i), (2, i), (12, i), (13, i)): b.set(x, 0, z, "smooth_quartz")
    for x, z, c, f in ((3, 3, "cyan", "east"), (11, 3, "magenta", "west"), (3, 11, "violet", "east"), (11, 11, "yellow", "west")): lamp(b, x, z, c, f, 5)
    b.set(1, 1, 1, "snack_machine[facing=south]"); b.set(13, 1, 13, "snack_machine[facing=north]"); b.fill(13, 1, 0, 13, 3, 0, "dark_panel"); b.fill(12, 1, 0, 12, 3, 0, "dark_panel"); b.sign("cyan", "arrow", 13, 3, 1, "south"); b.sign("magenta", "cat", 12, 3, 1, "south"); b.sign("yellow", "open", 13, 2, 1, "south"); b.sign("violet", "moon", 12, 2, 1, "south"); b.set(0, 1, 14, "barrel[facing=up]"); b.set(1, 1, 14, "dark_panel_slab[type=bottom]")
    b.joint(7, 0, "north", "street", "chromeneon:downtown/avenue", first=90)
    for x, z, f in ((14, 7, "east"), (7, 14, "south"), (0, 7, "west")): b.joint(x, z, f, "street", "chromeneon:downtown/street", first=50)
    b.person("fixer", 2, 1, 2, stays=2000000000); return b
def street(name, on, target="street", end=False, long=18):
    """A road with a pavement on both sides, and a place for a building on each. It starts at the south."""
    rng = random.Random(name); b = Building(name, 15, 9, long); b.fill(0, 0, 0, 14, 0, long - 1, "concrete_panel"); b.air(0, 1, 0, 14, 8, long - 1); road(b, 4, 10, 0, long - 1); c1, c2 = rng.sample(["cyan", "magenta", "yellow", "orange", "green", "violet"], 2)
    lamp(b, 3, 2, c1, "east", 5); lamp(b, 11, long - 3, c2, "west", 5)
    for z in range(long):
        if z % 6 == 5 and z != 9: b.set(2, 1, z, "dark_panel_slab[type=top]"); b.set(2, 2, z, rng.choice(["potted_bamboo", "potted_fern", "lantern"]))
    if end:   # nothing goes on: a barrier and an arch
        b.fill(4, 1, 0, 10, 1, 0, "concrete_panel_wall"); b.fill(3, 1, 0, 3, 6, 0, "dark_panel"); b.fill(11, 1, 0, 11, 6, 0, "dark_panel"); b.fill(4, 6, 0, 10, 7, 0, "dark_panel"); b.fill(3, 7, 0, 11, 7, 0, "dark_panel")
        for i, p in enumerate(("cat", "eye", "bowl", "moon", "glass")): b.sign([c1, c2][i % 2], p, 5 + i, 6, 1, "south")
        b.line(c1, 3, 1, 1, 3, 5, 1, "south"); b.line(c1, 11, 1, 1, 11, 5, 1, "south"); b.line(c2, 3, 7, 1, 11, 7, 1, "south"); car(b, 8, 8, rng.choice(["red", "yellow", "white"]))
    else:
        car(b, 5, 6, rng.choice(["red", "light_blue", "white", "purple"])); b.joint(7, 0, "north", target, on, first=80)
    b.set(13, 1, long - 1, "barrel[facing=up]"); b.set(12, 1, long - 1, "snack_machine[facing=west]"); b.person("security_drone", 7, 5, 4); b.joint(7, long - 1, "south", "street", first=5)
    b.joint(0, long // 2, "west", "lot", "chromeneon:downtown/lot", "concrete_panel"); b.joint(14, long // 2, "east", "lot", "chromeneon:downtown/lot", "concrete_panel"); return b
def club():
    b = Building("club", 17, 11, 17); b.pavement(0, 0, 16, 16); b.air(0, 1, 0, 16, 10, 16); b.walls(1, 1, 2, 15, 6, 15, "dark_panel"); b.fill(1, 7, 2, 15, 7, 15, "dark_panel"); b.fill(1, 0, 2, 15, 0, 15, "dark_panel"); b.air(7, 1, 2, 9, 3, 2)
    floor = ["magenta", "cyan", "purple", "pink", "blue"]
    for x in range(4, 13):
        for z in range(6, 13): b.set(x, 0, z, floor[(x * 2 + z) % 5] + "_concrete" if (x + z) % 2 else "sea_lantern")
    for x in range(4, 13):
        for z in range(6, 13): b.set(x, 1, z, floor[(x + z * 2) % 5] + "_carpet") if (x + z) % 2 else None
    for x, c in ((3, "magenta"), (5, "cyan"), (11, "cyan"), (13, "magenta")): b.line(c, x, 1, 1, x, 6, 1, "north")
    b.line("violet", 1, 7, 1, 15, 7, 1, "north"); board(b, 4, 8, 12, 10, 3); b.line("magenta", 4, 10, 2, 12, 10, 2, "north"); b.line("magenta", 4, 8, 2, 12, 8, 2, "north")
    for i, (c, p) in enumerate((("magenta", "heart"), ("cyan", "glass"), ("violet", "cat"), ("cyan", "glass"), ("magenta", "heart"))): b.sign(c, p, 6 + i, 9, 2)
    b.fill(6, 4, 1, 10, 4, 1, "dark_panel_slab[type=bottom]"); b.sign("cyan", "open", 8, 5, 1)
    # Stage, bar, sofas
    b.fill(5, 1, 14, 11, 1, 14, "dark_panel"); b.set(7, 2, 14, "note_block"); b.set(8, 2, 14, "jukebox", id="minecraft:jukebox"); b.set(9, 2, 14, "note_block"); b.set(5, 2, 14, "vent"); b.set(5, 3, 14, "vent"); b.set(11, 2, 14, "vent"); b.set(11, 3, 14, "vent"); b.sign("magenta", "bolt", 7, 5, 14); b.sign("cyan", "eye", 8, 5, 14); b.sign("magenta", "bolt", 9, 5, 14)
    b.fill(13, 1, 5, 13, 1, 11, "dark_panel"); b.fill(13, 2, 5, 13, 2, 11, "smooth_quartz_slab[type=bottom]"); b.set(14, 1, 11, "barrel[facing=up]"); b.fill(14, 3, 5, 14, 3, 10, "dark_panel_slab[type=top]"); [b.set(14, 4, z, "brewing_stand", id="minecraft:brewing_stand") for z in (6, 8)]; b.line("orange", 14, 2, 5, 14, 2, 10, "west"); b.set(14, 1, 13, "snack_machine[facing=north]")
    for z in (6, 8, 10): b.stairs("dark_panel", 2, 1, z, "west"); b.stairs("dark_panel", 2, 1, z + 1, "west")
    b.set(3, 1, 7, "dark_panel_slab[type=bottom]"); b.chest(2, 1, 14, "club"); b.set(3, 1, 14, "barrel[facing=up]")
    for z, c in ((5, "magenta"), (8, "cyan"), (11, "violet")): b.line(c, 4, 6, z, 12, 6, z, "down")
    for x, y, z in ((8, 1, 8), (4, 1, 4), (12, 1, 7), (7, 1, 12)): b.person("ganger", x, y, z, gang=1)
    b.joint(8, 0, "north", "lot"); return b
def market():
    b = Building("market", 17, 7, 13); b.pavement(0, 0, 16, 12); b.air(0, 1, 0, 16, 6, 12)
    for i, (x, wool, c, p) in enumerate(((1, "red", "magenta", "chip"), (6, "yellow", "orange", "bowl"), (11, "cyan", "cyan", "eye"))):
        for z in (4, 7): b.fill(x, 1, z, x, 3, z, "pipe[axis=y]"); b.fill(x + 4, 1, z, x + 4, 3, z, "pipe[axis=y]")
        for k in range(5): b.fill(x + k, 4, 3, x + k, 4, 8, f"{wool if k % 2 == 0 else 'white'}_wool")
        b.fill(x + 1, 1, 4, x + 3, 1, 4, "dark_panel"); b.fill(x + 1, 2, 4, x + 3, 2, 4, "smooth_quartz_slab[type=bottom]"); b.fill(x + 1, 1, 8, x + 3, 3, 8, "dark_panel"); b.sign(c, p, x + 2, 3, 7); b.line(c, x + 1, 3, 5, x + 3, 3, 5, "down"); b.set(x + 1, 1, 7, "barrel[facing=up]"); b.set(x + 3, 1, 7, ("smithing_table", "smoker[facing=north]", "cartography_table")[i])
    b.chest(3, 1, 7, "street", what="barrel"); b.chest(8, 1, 7, "noodle_bar", what="barrel"); b.set(1, 1, 11, "snack_machine[facing=north]"); b.set(2, 1, 11, "snack_machine[facing=north]"); lamp(b, 15, 10, "yellow", "west"); b.stairs("dark_panel", 7, 1, 11, "south"); b.stairs("dark_panel", 8, 1, 11, "south"); b.stairs("dark_panel", 9, 1, 11, "south"); b.person("fixer", 13, 1, 1, stays=2000000000); b.joint(8, 0, "north", "lot"); return b
def parking():
    b = Building("parking", 17, 6, 13); b.pavement(0, 0, 16, 12); b.air(0, 1, 0, 16, 5, 12)
    for x in (0, 4, 8, 12, 16): b.fill(x, 0, 5, x, 0, 11, "road_line[axis=z]")
    for x, c in ((1, "red"), (9, "light_blue"), (13, "black")): car(b, x + 1, 6, c, "cyan" if c == "black" else "black")
    b.walls(0, 1, 12, 16, 1, 12, "concrete_panel_wall"); lamp(b, 8, 3, "cyan", "south", 4); lamp(b, 16, 3, "magenta", "west", 4); b.chest(6, 1, 11, "street", what="barrel", facing="up"); b.set(5, 1, 11, "vent"); b.person("security_drone", 7, 4, 7); b.joint(7, 0, "north", "lot"); return b
def warehouse():
    b = Building("warehouse", 17, 9, 17); b.pavement(0, 0, 16, 16); b.air(0, 1, 0, 16, 8, 16); b.fill(1, 0, 3, 15, 0, 15, "polished_andesite"); b.walls(1, 1, 3, 15, 5, 15, "shutter"); b.fill(1, 6, 3, 15, 6, 15, "dark_panel")
    for x in (1, 8, 15): b.fill(x, 1, 3, x, 5, 3, "concrete_panel"); b.fill(x, 1, 15, x, 5, 15, "concrete_panel")
    b.air(3, 1, 3, 6, 3, 3); b.line("yellow", 3, 4, 2, 6, 4, 2, "north"); b.sign("yellow", "chip", 8, 4, 2); b.sign("orange", "arrow", 10, 3, 2, "north"); b.line("orange", 9, 6, 2, 15, 6, 2, "north"); rng = random.Random(3)
    for x in (3, 7, 11):
        for z in (6, 9, 12):
            for i in range(3):
                for y in range(1, rng.randint(2, 5)): b.set(x + i, y, z, rng.choice(["barrel[facing=up]", "barrel[facing=north]", "vent", "dark_panel", "shutter"]))
    b.chest(14, 1, 14, "hideout_garage"); b.chest(2, 1, 14, "hideout_garage"); b.set(12, 1, 14, "iron_block")
    for z in (5, 8, 11, 14): b.line("yellow", 4, 5, z, 12, 5, z, "down")
    for x, z in ((4, 5), (10, 8), (6, 11)): b.person("ganger", x, 1, z, gang=0)
    b.joint(8, 0, "north", "lot"); return b

def tower():
    """Nine floors, one ladder, and the best chest of the city at the top."""
    b = Building("tower", 19, 58, 19); b.pavement(0, 0, 18, 18); b.air(0, 1, 0, 18, 57, 18); b.fill(2, 0, 3, 16, 0, 17, "polished_andesite"); rng = random.Random(77); F = 9
    for f in range(F):
        y, tall = 1 + f * 5, 7 if f == F - 1 else 4; b.walls(2, y, 3, 16, y + tall - 1, 17, "dark_panel"); b.fill(2, y + tall, 3, 16, y + tall, 17, "dark_panel")
        for k in (4, 5, 7, 8, 10, 11, 13, 14):
            for h in range(1, tall - 1):
                lit = lambda: f"cold_window[lit={'true' if rng.random() < .62 else 'false'}]"
                if f: b.set(k, y + h, 3, lit())
                if f and k != 8 and k != 10: b.set(k, y + h, 17, lit())
                b.set(2, y + h, k + 1, lit()); b.set(16, y + h, k + 1, lit())
        [b.line("violet" if f == F - 1 else "cyan", 3, y + tall - 1, z, 15, y + tall - 1, z, "down") for z in (5, 9, 13)]
        if 0 < f < F - 1: b.fill(3, y - 1, 4, 15, y - 1, 16, ("concrete_panel", "concrete_panel", "polished_andesite", "smooth_quartz", "polished_andesite", "concrete_panel", "polished_andesite")[f - 1])
    top = 1 + 8 * 5 + 7   # the roof
    b.fill(9, 1, 17, 9, top, 17, "dark_panel"); b.ladder(9, 1, top, 16, "north")
    for x in (2, 6, 9, 12, 16): b.fill(x, 1, 3, x, top, 3, "concrete_panel")
    for x, c in ((2, "violet"), (6, "cyan"), (12, "cyan"), (16, "violet")): b.line(c, x, 1, 2, x, top, 2, "north")
    for z, c in ((3, "violet"), (17, "violet")): b.line(c, 1, 1, z, 1, top, z, "west"); b.line(c, 17, 1, z, 17, top, z, "east")
    b.line("violet", 2, top - 7, 18, 16, top - 7, 18, "south"); b.air(8, 1, 3, 10, 3, 3); b.fill(6, 4, 2, 12, 4, 2, "dark_panel_slab[type=bottom]"); b.tube("cyan", 7, 1, 2, "north"); b.tube("cyan", 7, 2, 2, "north"); b.tube("cyan", 7, 3, 2, "north"); b.fill(7, 1, 3, 7, 3, 3, "dark_panel"); b.fill(11, 1, 3, 11, 3, 3, "dark_panel"); b.line("cyan", 11, 1, 2, 11, 3, 2, "north")
    # The roof: a crown of signs and a mast
    b.walls(2, top + 1, 3, 16, top + 1, 17, "dark_panel_wall"); board(b, 4, top + 1, 14, top + 5, 5); b.line("violet", 4, top + 5, 4, 14, top + 5, 4, "north"); b.line("violet", 4, top + 1, 4, 14, top + 1, 4, "north"); b.fill(9, top + 1, 12, 9, 57, 12, "antenna"); b.set(9, top + 1, 16, "air"); b.fill(13, top + 1, 12, 14, top + 2, 13, "vent"); b.fill(4, top + 1, 12, 5, top + 1, 13, "vent")
    for i, p in enumerate(("eye", "chip", "eye", "chip", "eye")): b.sign("violet" if i % 2 else "cyan", p, 5 + i * 2, top + 3, 4); b.sign("cyan" if i % 2 else "violet", p, 5 + i * 2, top + 3, 6, "south")
    Y = lambda f: 1 + f * 5
    b.fill(6, 1, 9, 12, 1, 9, "dark_panel"); b.fill(6, 2, 9, 12, 2, 9, "smooth_quartz_slab[type=bottom]"); b.set(3, 1, 15, "snack_machine[facing=east]"); b.set(3, 1, 14, "snack_machine[facing=east]"); [b.stairs("quartz", 15, 1, z, "east") for z in (6, 7, 8)]; b.set(15, 1, 5, "potted_bamboo"); b.set(3, 1, 5, "potted_bamboo")
    for f in (1, 2):   # desks
        for x in (4, 7, 11, 14):
            for z in (6, 10): b.set(x, Y(f), z, "dark_panel_slab[type=top]"); b.stairs("dark_panel", x, Y(f), z + 1, "south"); b.set(x, Y(f) + 1, z, rng.choice(["lantern", "potted_fern", "white_candle[candles=2,lit=true]"]))
        b.fill(3, Y(f), 15, 5, Y(f) + 1, 15, "bookshelf")
    b.chest(14, Y(2), 15, "tower_office"); b.fill(4, Y(3), 5, 14, Y(3), 15, "air")
    for x in (4, 6, 12, 14): b.fill(x, Y(3), 6, x, Y(3) + 2, 13, "vent"); b.line("green", x - 1, Y(3) + 1, 6, x - 1, Y(3) + 1, 13, "west") if x in (4, 12) else b.line("green", x + 1, Y(3) + 1, 6, x + 1, Y(3) + 1, 13, "east") if x == 6 else None   # servers
    b.chest(15, Y(3), 15, "tower_servers"); y = Y(4)   # the lab
    for x in (5, 9, 13): b.set(x, y, 8, "ripperdoc_chair[facing=south,part=foot,occupied=false]", id="chromeneon:ripperdoc_chair"); b.set(x, y, 9, "ripperdoc_chair[facing=south,part=head,occupied=false]")
    b.set(4, y, 15, "tech_bench[facing=north]", id="chromeneon:tech_bench"); b.set(5, y, 15, "brewing_stand", id="minecraft:brewing_stand"); b.set(6, y, 15, "water_cauldron[level=3]"); b.chest(14, y, 15, "tower_lab"); y = Y(5)   # where they sleep and arm themselves
    for x in (4, 6, 12, 14): b.set(x, y, 14, "light_blue_bed[facing=south,part=foot]"); b.set(x, y, 15, "light_blue_bed[facing=south,part=head]")
    b.chest(4, y, 5, "tower_armoury", "south"); b.set(5, y, 5, "anvil[facing=north]"); b.set(6, y, 5, "grindstone[face=floor,facing=north]"); b.fill(13, y, 5, 15, y + 1, 5, "iron_bars"); y = Y(6)
    b.fill(5, y, 8, 13, y, 10, "dark_panel_slab[type=top]"); [b.stairs("dark_panel", x, y, 11, "south") for x in (6, 8, 10, 12)]; [b.stairs("dark_panel", x, y, 7, "north") for x in (6, 8, 10, 12)]; b.set(9, y + 1, 9, "lantern"); y = Y(7); b.walls(5, y, 6, 13, y + 3, 13, "iron_bars"); b.air(9, y, 13, 9, y + 2, 13); b.air(9, y, 6, 9, y + 2, 6); b.chest(12, y, 7, "tower_armoury", "south"); y = Y(8)
    b.fill(3, y - 1, 4, 15, y - 1, 15, "polished_blackstone"); b.set(9, y - 1, 16, "ladder[facing=north]"); b.fill(4, y, 5, 4, y + 5, 5, "concrete_panel"); b.fill(14, y, 5, 14, y + 5, 5, "concrete_panel"); b.fill(4, y, 14, 4, y + 5, 14, "concrete_panel"); b.fill(14, y, 14, 14, y + 5, 14, "concrete_panel"); b.set(9, y, 5, "dark_panel"); b.chest(9, y + 1, 5, "tower_vault", "south"); b.set(8, y, 5, "gold_block"); b.set(10, y, 5, "gold_block"); b.sign("magenta", "skull", 8, y + 3, 4, "south"); b.sign("magenta", "skull", 10, y + 3, 4, "south")
    for f in range(1, F): b.set(9, Y(f) - 1, 16, "ladder[facing=north]")
    G = {"gang": 3}; b.person("ganger", 7, 1, 7, **G); b.person("ganger", 11, 1, 7, **G); b.person("security_drone", 9, 3, 12)
    for f, spots in ((1, ((5, 8), (12, 12))), (2, ((12, 8), (6, 13), (9, 6))), (3, ((9, 8), (9, 12))), (4, ((7, 12), (11, 6))), (5, ((8, 10), (10, 7), (13, 10))), (6, ((4, 6), (14, 12))), (7, ((9, 9), (7, 9), (11, 9)))):
        for x, z in spots: b.person("ganger", x, Y(f), z, **G)
    b.person("security_drone", 9, Y(6) + 2, 6); b.person("security_drone", 4, Y(7) + 2, 10); b.person("cyberpsycho", 9, Y(8), 9); b.joint(9, 0, "north", "tower"); return b

# ---- Places with a boss ----------------------------------------------------------------------------------------------
def spread(b, rng, x0, z0, x1, z1, y, names):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1): b.set(x, y, z, rng.choice(names))
SCRAP = ["waxed_exposed_copper", "waxed_weathered_copper", "waxed_oxidized_cut_copper", "waxed_exposed_cut_copper", "iron_block", "dark_panel", "vent", "shutter", "steel_grate", "coal_block", "concrete_panel"]
def heap(b, rng, x, z, r, high):
    """A pile of what is left of other things."""
    for dx in range(-r, r + 1):
        for dz in range(-r, r + 1):
            tall = round(high * (1 - math.hypot(dx, dz) / (r + .8)) + rng.uniform(-.6, .5))
            if tall > 0 and 0 <= x + dx < b.size[0] and 0 <= z + dz < b.size[2]: b.fill(x + dx, 1, z + dz, x + dx, tall, z + dz, lambda *a: rng.choice(SCRAP))

def scrapyard():
    """Grist's yard: a round of flat ground between heaps of scrap, under a crane."""
    rng = random.Random(41); b = Building("scrapyard", 25, 17, 25); b.air(0, 1, 0, 24, 14, 24); spread(b, rng, 0, 0, 24, 24, 0, ["concrete_panel"] * 4 + ["gravel", "wet_asphalt", "polished_andesite", "steel_grate"])
    for x in range(4, 21):
        for z in range(4, 21):
            r = math.hypot(x - 12, z - 12)
            if 6.4 < r < 7.4: b.set(x, 0, z, "yellow_concrete" if (int(math.degrees(math.atan2(z - 12, x - 12)) + 360) // 15) % 2 else "black_concrete")
    # The fence: panels, bars and shutters, whatever there was
    for i in range(25):
        for x, z in ((i, 0), (i, 24), (0, i), (24, i)):
            if z == 0 and 10 <= x <= 14: continue
            kind = "dark_panel" if i % 6 == 0 else ("shutter", "waxed_weathered_copper", "iron_bars")[(i // 6 + (x == 0) + (z == 0) * 2) % 3]
            b.fill(x, 1, z, x, 3 if i % 6 else 4, z, kind)
    for x in (10, 14): b.fill(x, 1, 0, x, 5, 0, "dark_panel"); b.set(x, 6, 0, "redstone_lamp[lit=true]")
    b.fill(9, 6, 0, 15, 6, 0, "dark_panel"); b.fill(10, 7, 0, 14, 8, 0, "dark_panel"); b.fill(11, 1, 0, 13, 5, 0, "air"); b.fill(11, 1, 1, 13, 4, 1, "air")
    b.line("orange", 9, 5, 1, 15, 5, 1, "south"); b.sign("orange", "skull", 11, 7, 1, "south"); b.sign("orange", "skull", 13, 7, 1, "south")
    for x, p in ((3, "arrow"), (21, "bolt")): b.fill(x - 1, 1, 0, x + 1, 3, 0, "dark_panel"); b.sign("yellow", p, x, 2, 1, "south")
    for x, z, r, h in ((3, 6, 3, 5), (4, 19, 4, 7), (20, 20, 4, 6), (21, 9, 3, 6), (12, 22, 3, 4), (21, 3, 2, 3)): heap(b, rng, x, z, r, h)
    # The crane: a tower in the corner and an arm with a magnet over the middle
    b.fill(19, 1, 15, 20, 14, 16, "steel_grate"); b.fill(19, 1, 15, 19, 14, 15, "pipe[axis=y]"); b.fill(20, 1, 16, 20, 14, 16, "pipe[axis=y]"); b.fill(18, 12, 14, 21, 12, 17, "dark_panel"); b.fill(18, 13, 14, 21, 14, 17, "warm_window[lit=true]"); b.fill(18, 15, 14, 21, 15, 17, "dark_panel_slab[type=bottom]")
    for k in range(9): b.set(18 - k if 18 - k >= 11 else 11, 12, 14 - k // 3, "dark_panel"); b.set(18 - k if 18 - k >= 11 else 11, 11, 14 - k // 3, "yellow_neon_tube[facing=down,across=false]")
    b.fill(11, 8, 12, 11, 11, 12, "iron_chain[axis=y]"); b.fill(10, 7, 11, 12, 7, 13, "iron_block"); b.fill(10, 6, 11, 12, 6, 13, "redstone_block"); b.fill(11, 6, 12, 11, 6, 12, "iron_block")
    # Where he works: a furnace, an anvil and his chest
    b.fill(9, 1, 21, 15, 1, 23, "steel_grate"); b.set(9, 2, 23, "blast_furnace[facing=north,lit=true]"); b.set(10, 2, 23, "blast_furnace[facing=north,lit=true]"); b.set(15, 2, 23, "anvil[facing=north]"); b.set(14, 2, 23, "barrel[facing=up]"); b.fill(9, 3, 23, 10, 6, 23, "pipe[axis=y]"); b.fill(11, 2, 23, 13, 4, 23, "dark_panel"); b.sign("orange", "bolt", 11, 4, 22); b.sign("orange", "bolt", 13, 4, 22); b.sign("yellow", "skull", 12, 4, 22)
    b.air(11, 3, 21, 13, 4, 22); b.fill(11, 2, 21, 13, 2, 22, lambda x, y, z: "air" if (x, z) != (12, 22) else "chest[facing=north]"); b.chest(12, 2, 22, "lair_grist"); [b.stairs("concrete_panel", x, 1, 20, "south") for x in (11, 12, 13)]
    for x, z in ((7, 3), (17, 4)): b.set(x, 1, z, "campfire[lit=true]", id="minecraft:campfire")
    lamp(b, 8, 1, "orange", "south"); lamp(b, 16, 1, "orange", "south"); b.person("grist", 12, 1, 13); b.joint(12, 0, "north", "lair"); return b

def crypt():
    """Vesper's servers: a bunker with no windows. The racks inside are good to hide behind."""
    b = Building("crypt", 23, 14, 25); b.pavement(0, 0, 22, 24); b.air(0, 1, 0, 22, 12, 24); b.fill(1, 0, 4, 21, 0, 24, "polished_blackstone"); b.walls(1, 1, 4, 21, 7, 24, "dark_panel"); b.fill(1, 8, 4, 21, 8, 24, "dark_panel")
    for x in (1, 6, 11, 16, 21):
        for z in (4, 24): b.fill(x, 1, z, x, 9, z, "concrete_panel")
    for z in (9, 14, 19):
        for x in (1, 21): b.fill(x, 1, z, x, 9, z, "concrete_panel")
    for x in range(2, 21):
        for z in range(5, 24):
            if (x - 11) % 6 == 0 or (z - 14) % 6 == 0: b.set(x, 0, z, "steel_grate")
    # The front: one heavy door with an eye over it
    b.fill(8, 1, 3, 14, 6, 4, "concrete_panel"); b.air(10, 1, 3, 12, 3, 4); b.fill(9, 7, 4, 13, 9, 4, "dark_panel"); b.sign("violet", "eye", 11, 5, 2); b.sign("violet", "chip", 9, 5, 2); b.sign("violet", "chip", 13, 5, 2); b.line("violet", 9, 1, 2, 9, 3, 2, "north"); b.line("violet", 13, 1, 2, 13, 3, 2, "north"); b.line("violet", 9, 4, 2, 13, 4, 2, "north")
    # Racks: two rows of three, lights on every side
    for x in (5, 16):
        for z in (8, 13, 18):
            b.fill(x, 1, z, x + 1, 4, z + 1, "vent"); b.fill(x, 5, z, x + 1, 7, z + 1, "pipe[axis=y]"); c = "violet" if (x + z) % 2 else "cyan"
            b.line(c, x - 1, 1, z, x - 1, 4, z, "west"); b.line(c, x + 2, 1, z + 1, x + 2, 4, z + 1, "east"); b.line(c, x, 1, z - 1, x, 4, z - 1, "north"); b.line(c, x + 1, 1, z + 2, x + 1, 4, z + 2, "south")
    for z in (7, 11, 16, 20): b.line("violet", 8, 7, z, 14, 7, z, "down")
    for z in (9, 14, 19): b.set(1, 4, z, "concrete_panel"); b.sign("cyan", "chip", 2, 4, z, "east"); b.sign("cyan", "chip", 20, 4, z, "west")
    # Her seat at the back, with everything running into it
    b.fill(8, 1, 21, 14, 1, 23, "polished_blackstone"); [b.stairs("polished_blackstone", x, 1, 20, "south") for x in range(9, 14)]; b.set(11, 2, 22, "ripperdoc_chair[facing=north,part=foot,occupied=false]", id="chromeneon:ripperdoc_chair"); b.set(11, 2, 23, "ripperdoc_chair[facing=north,part=head,occupied=false]")
    for x in (9, 13): b.fill(x, 2, 23, x, 6, 23, "vent"); b.line("violet", x, 2, 22, x, 6, 22, "north")
    b.sign("violet", "eye", 11, 6, 23); b.chest(8, 2, 22, "lair_vesper"); b.set(14, 2, 22, "tech_bench[facing=north]", id="chromeneon:tech_bench"); b.fill(10, 7, 22, 12, 7, 23, "iron_chain[axis=y]")
    b.walls(1, 9, 4, 21, 9, 24, "dark_panel_wall"); b.fill(4, 9, 8, 6, 10, 10, "vent"); b.fill(16, 9, 16, 18, 10, 18, "vent"); b.fill(11, 9, 18, 11, 13, 18, "antenna"); b.fill(5, 9, 20, 5, 11, 20, "antenna"); b.line("violet", 2, 8, 3, 7, 8, 3, "north"); b.line("violet", 15, 8, 3, 20, 8, 3, "north")
    lamp(b, 6, 1, "violet", "south"); lamp(b, 16, 1, "violet", "south"); b.person("vesper", 11, 1, 16); b.person("security_drone", 7, 4, 15); b.person("security_drone", 15, 4, 15); b.joint(11, 0, "north", "lair"); return b

def shrine():
    """Kessa's shrine: a floor of dark wood in a quiet garden, behind a tall gate."""
    rng = random.Random(7); b = Building("shrine", 25, 15, 27); b.air(0, 1, 0, 24, 14, 26); spread(b, rng, 0, 0, 24, 26, 0, ["moss_block"] * 3 + ["grass_block", "gravel", "podzol"])
    for z in range(0, 7): b.fill(11, 0, z, 13, 0, z, "polished_andesite" if z % 2 else "smooth_stone")
    # A low wall, open at the front
    for i in range(25):
        if not 9 <= i <= 15: b.set(i, 1, 2, "polished_blackstone_wall")
        b.set(i, 1, 26, "polished_blackstone_wall")
    for z in range(2, 27):
        for x in (0, 24): b.set(x, 1, z, "polished_blackstone_wall")
    # The gate: two posts, two beams, and a thin line of light
    for x in (9, 15): b.fill(x, 1, 3, x, 7, 3, "stripped_mangrove_log[axis=y]"); b.set(x, 1, 3, "polished_blackstone")
    b.fill(8, 6, 3, 16, 6, 3, "stripped_mangrove_log[axis=x]"); b.fill(7, 8, 3, 17, 8, 3, "stripped_mangrove_log[axis=x]"); b.fill(6, 9, 3, 18, 9, 3, "blackstone_slab[type=bottom]"); b.set(12, 7, 3, "stripped_mangrove_log[axis=y]"); b.line("magenta", 10, 5, 3, 14, 5, 3, "down"); b.sign("magenta", "moon", 12, 6, 2)
    # The floor she fights on: one step up, with a rim you can see
    b.fill(4, 0, 7, 20, 0, 21, "polished_blackstone"); b.fill(5, 1, 8, 19, 1, 20, "dark_oak_planks"); b.walls(4, 1, 7, 20, 1, 21, "polished_blackstone_slab[type=bottom]"); b.walls(5, 1, 8, 19, 1, 20, "stripped_dark_oak_log[axis=x]"); b.fill(8, 1, 11, 16, 1, 17, lambda x, y, z: "spruce_planks" if (x + z) % 2 else "dark_oak_planks")
    for x, z in ((5, 8), (19, 8), (5, 20), (19, 20)): b.fill(x, 1, z, x, 4, z, "stripped_dark_oak_log[axis=y]"); b.set(x, 5, z, "lantern"); 
    # Behind it a small hall with a roof
    b.fill(8, 1, 22, 16, 1, 25, "polished_blackstone"); b.fill(8, 2, 25, 16, 5, 25, "dark_oak_planks"); [b.fill(x, 2, z, x, 5, z, "stripped_mangrove_log[axis=y]") for x in (8, 16) for z in (22, 25)]; b.fill(7, 6, 21, 17, 6, 26, "dark_oak_slab[type=bottom]"); b.fill(8, 6, 22, 16, 6, 25, "dark_oak_planks"); b.fill(9, 7, 23, 15, 7, 24, "dark_oak_slab[type=bottom]")
    b.line("magenta", 9, 5, 22, 15, 5, 22, "down"); b.sign("magenta", "moon", 12, 4, 24); b.chest(12, 2, 24, "lair_kessa"); b.set(10, 2, 24, "red_candle[candles=4,lit=true]"); b.set(14, 2, 24, "red_candle[candles=3,lit=true]"); b.set(9, 2, 24, "potted_bamboo"); b.set(15, 2, 24, "potted_bamboo"); b.set(11, 2, 24, "decorated_pot", id="minecraft:decorated_pot"); b.set(13, 2, 24, "decorated_pot", id="minecraft:decorated_pot")
    # Two trees in flower, stones, and lamps along the way in
    for x, z, h in ((2, 11, 5), (22, 17, 6), (21, 5, 4)):
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                for dy in range(-1, 2):
                    if math.hypot(dx, dz) + abs(dy) * .9 < 2.5 and 0 <= x + dx < 25 and 0 <= z + dz < 27 and rng.random() < .92: b.set(x + dx, h + 1 + dy, z + dz, "cherry_leaves[persistent=true]")
        b.set(x, 0, z, "dirt"); b.fill(x, 1, z, x, h, z, "cherry_log[axis=y]")
    for x, z in ((3, 6), (22, 22), (2, 22), (21, 12)): b.set(x, 1, z, "mossy_cobblestone"); b.set(min(23, x + 1), 1, z, "mossy_cobblestone_slab[type=bottom]")
    for x in (10, 14):
        for z in (0, 5): b.set(x, 1, z, "polished_blackstone_wall"); b.set(x, 2, z, "lantern")
    for x in range(1, 24):
        for z in range(3, 26):
            if (x, 1, z) in b.blocks and b.blocks[x, 1, z][0] == "minecraft:air" and b.blocks[x, 0, z][0] in ("minecraft:moss_block", "minecraft:grass_block") and rng.random() < .16: b.set(x, 1, z, rng.choice(["moss_carpet", "azalea", "pink_petals[facing=north,flower_amount=3]", "pink_petals[facing=east,flower_amount=4]", "fern"]))
    b.person("kessa", 12, 2, 15); b.joint(12, 0, "north", "lair", becomes="wet_asphalt"); return b

def nest():
    """The Matron's nest: a landing pad inside a cage of beams, with her unfinished children hanging in it."""
    rng = random.Random(19); b = Building("nest", 27, 16, 27); b.air(0, 1, 0, 26, 15, 26); b.fill(0, 0, 0, 26, 0, 26, "concrete_panel"); c = 13
    for x in range(27):
        for z in range(27):
            r = math.hypot(x - c, z - c)
            if r < 11.3: b.set(x, 0, z, "steel_grate" if 9.4 < r else "polished_andesite" if r > 3.2 and (x + z) % 7 else "dark_panel")
            if 5.4 < r < 6.4: b.set(x, 0, z, "light_blue_concrete" if (int(math.degrees(math.atan2(z - c, x - c)) + 360) // 18) % 2 else "dark_panel")
            if r > 12.6 and rng.random() < .3: b.set(x, 0, z, "gravel")
    # Eight ribs that bend inwards, with light along them
    for k in range(8):
        a = math.radians(k * 45 + 22.5); last = None
        for y in range(1, 14):
            r = 11.6 - max(0, y - 6) ** 1.75 * .18; x, z = round(c + r * math.cos(a)), round(c + r * math.sin(a)); b.set(x, y, z, "dark_panel" if y % 4 else "concrete_panel")
            if last and last != (x, z): b.set(last[0], y, last[1], "dark_panel")
            last = (x, z)
        x, z = round(c + 11.6 * math.cos(a)), round(c + 11.6 * math.sin(a)); face = ("west" if x > c else "east"); dx = -1 if x > c else 1
        for y in range(1, 6): b.tube("cyan", x + dx, y, z, face)
    # What she is building: shells in frames, each on its chain
    for x, z, y in ((7, 9, 8), (19, 9, 9), (8, 18, 9), (18, 18, 8)): b.set(x, y, z, "vent"); b.set(x, y - 1, z, "cyan_neon_tube[facing=down,across=true]"); b.fill(x, y + 1, z, x, y + 3, z, "iron_chain[axis=y]"); b.set(x - 1, y, z, "steel_grate"); b.set(x + 1, y, z, "steel_grate"); b.set(x, y + 4, z, "dark_panel")
    # Things to stand behind
    for x, z in ((6, 12), (20, 14), (12, 20), (14, 6)): b.fill(x, 1, z, x, 2, z, "concrete_panel"); b.set(x, 3, z, "concrete_panel_slab[type=bottom]"); b.fill(x + (z in (20, 6)), 1, z + (z in (12, 14)), x + (z in (20, 6)), 2, z + (z in (12, 14)), "concrete_panel")
    # Her workshop at the back
    b.fill(9, 1, 23, 17, 1, 25, "steel_grate"); b.fill(9, 2, 25, 17, 5, 25, "dark_panel"); [b.sign("cyan", p, x, 4, 24) for x, p in ((10, "chip"), (13, "eye"), (16, "chip"))]; b.line("cyan", 9, 5, 24, 17, 5, 24, "north"); b.chest(13, 2, 24, "lair_matron"); b.set(11, 2, 24, "tech_bench[facing=north]", id="chromeneon:tech_bench"); b.set(15, 2, 24, "smithing_table"); b.set(9, 2, 24, "vent"); b.set(17, 2, 24, "vent"); [b.stairs("concrete_panel", x, 1, 22, "south") for x in (12, 13, 14)]
    b.fill(13, 6, 25, 13, 12, 25, "antenna"); lamp(b, 9, 0, "cyan", "south"); lamp(b, 17, 0, "cyan", "south"); b.fill(12, 0, 0, 14, 0, 2, "road_line[axis=z]"); b.person("matron", 13, 1, 13); b.joint(13, 0, "north", "lair"); return b

LAIRS = [scrapyard, crypt, shrine, nest]
DOWNTOWN = [crossroad, lambda: street("street_1", "chromeneon:downtown/end"), lambda: street("street_2", "chromeneon:downtown/end"), lambda: street("avenue", "chromeneon:downtown/tower", "tower"), lambda: street("end_1", "", end=True), lambda: street("end_2", "", end=True), club, market, parking, warehouse, tower]
ALL = [noodle_bar, clinic, relay, hideout, flats, corner] + DOWNTOWN + LAIRS
if __name__ == "__main__":
    for make in ALL: make().write()
