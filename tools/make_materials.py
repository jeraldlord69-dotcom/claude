"""Scrap, circuits, chrome and the ores: 3D item models, glowing ore blocks."""
import math, random
from PIL import Image
from make_assets import *
from make_machines import chrome, CHROME, STEEL, RUST


class BakedModel:
    """An ordinary (not animated) item model built from boxes, each with its own painted patch of texture."""
    def __init__(self, name, size=256, density=4, seed=3):
        self.name, self.size, self.density = name, size, density; self.img = Image.new("RGBA", (size, size))
        self.faces = []; self.rng = random.Random(seed); self.elements = []

    def patch(self, w, h, paint, density):
        w, h = max(1, round(w * density)), max(1, round(h * density)); img = Image.new("RGBA", (w, h)); px = img.load()
        for y in range(h):
            for x in range(w):
                c = paint(x, y, w, h, self.rng); px[x, y] = c if len(c) == 4 else c + (255,)
        uv = [0, 0, 0, 0]; self.faces.append((img, uv)); return uv

    def pack(self):
        x = y = row = 0; k = 16 / self.size
        for img, uv in sorted(self.faces, key=lambda f: (-f[0].height, -f[0].width)):
            if x + img.width > self.size: x, y, row = 0, y + row, 0
            assert y + img.height <= self.size, f"{self.name}: texture sheet full"
            self.img.paste(img, (x, y)); uv[:] = [x * k, y * k, (x + img.width) * k, (y + img.height) * k]; x += img.width; row = max(row, img.height)

    def box(self, a, b, paint, glow=0, turn=None, only=None, density=None, faces="north south east west up down"):
        """turn is (centre point, (x, y, z) degrees)."""
        dx, dy, dz = (b[i] - a[i] for i in range(3))
        sizes = dict(north=(dx, dy), south=(dx, dy), east=(dz, dy), west=(dz, dy), up=(dx, dz), down=(dx, dz))
        e = {"from": [round(v, 3) for v in a], "to": [round(v, 3) for v in b],
             "faces": {f: {"uv": self.patch(*sizes[f], (only or {}).get(f, paint), density or self.density), "texture": "#main"} for f in faces.split()}}
        if glow: e["light_emission"] = glow; e["shade_direction_override"] = "up"
        if turn: e["rotation"] = {"origin": list(turn[0]), **dict(zip("xyz", turn[1]))}
        self.elements.append(e)

    def save(self, gui=(28, 32, 0), scale=1.0, lift=0):
        self.pack()
        hand = {"rotation": [0, 90, 25], "translation": [1.1, 3, 1.1], "scale": [.46, .46, .46]}; third = {"translation": [0, 3, 1], "scale": [.5, .5, .5]}
        dump({"gui_light": "front", "textures": {"main": f"chromeneon:item/{self.name}", "particle": "#main"}, "elements": self.elements, "display": {
            "gui": {"rotation": list(gui), "translation": [0, lift, 0], "scale": [scale] * 3}, "ground": {"translation": [0, 2, 0], "scale": [.5, .5, .5]},
            "fixed": {"rotation": [-90, 0, 0] if gui[0] > 50 else [0, 180, 0], "scale": [.9, .9, .9]}, "thirdperson_righthand": third, "thirdperson_lefthand": third, "firstperson_righthand": hand, "firstperson_lefthand": hand}},
            f"models/item/{self.name}.json")
        self.img.save(f"{ROOT}/textures/item/{self.name}.png")
        dump({"model": {"type": "minecraft:model", "model": f"chromeneon:item/{self.name}"}}, f"items/{self.name}.json")


def rusty(base):
    m = metal(base)
    def paint(x, y, w, h, r):
        spot = math.sin(x * .9 + y * .35) + math.sin(y * 1.1 - x * .4) + r.random()
        return tint(RUST, r.uniform(.75, 1.15)) if spot > 1.25 else m(x, y, w, h, r)
    return paint
def board(x, y, w, h, r):
    if x in (0, w - 1) or y in (0, h - 1): return (30, 104, 88)
    return tint((14, 58, 56), r.uniform(.92, 1.08))
def traces(seed):
    """Glowing copper-coloured lines on a clear background."""
    def paint(x, y, w, h, r, cache={}):
        if (seed, w, h) not in cache:
            rnd = random.Random(seed); g = {}
            for t in range(13):
                px, py = rnd.randrange(2, w - 2), rnd.randrange(2, h - 2); c = CYAN if t % 3 else MAGENTA
                for _ in range(3):
                    dx, dy = rnd.choice([(1, 0), (-1, 0), (0, 1), (0, -1)])
                    for _ in range(rnd.randrange(4, 12)): g[px, py] = tint(c, .9); px, py = max(1, min(w - 2, px + dx)), max(1, min(h - 2, py + dy))
                g[px, py] = WHITE
            cache[seed, w, h] = g
        return cache[seed, w, h].get((x, y), (0, 0, 0, 0))
    return paint
def chip(x, y, w, h, r): return tint((34, 36, 48), 1.7 if (x, y) == (1, 1) else 1.25 if y == 0 or x == 0 else r.uniform(.9, 1.1))
def pins(x, y, w, h, r): return tint(GOLD, 1.05) if x % 2 == 0 else tint(DARK, .7)
def irid(x, y, w, h, r):
    """Raw chrome: mirror bright, with pink and cyan reflections."""
    c = chrome(x, y, w, h, r); t = (x * .7 + y) / max(1, w + h); mixc = MAGENTA if t < .35 else CYAN if t > .62 else CHROME
    return tuple(int(a * .72 + b * .28 * (sum(c) / 600)) for a, b in zip(c, mixc))
def rock(x, y, w, h, r): return tint((74, 74, 88), r.uniform(.7, 1.15))


def scrap():
    m = BakedModel("scrap", seed=5)
    m.box((3, 2.4, 3), (13, 3.2, 12), rusty(STEEL), turn=((8, 3, 8), (0, 18, 4)))                       # torn plate
    m.box((2.6, 3.4, 5.4), (9.6, 4.1, 13.4), rusty((92, 96, 118)), turn=((6, 4, 9), (8, -24, -9)))
    for a in (0, 45): m.box((7.4, 4.6, 5.4), (13, 5.8, 7.2), metal((168, 118, 52)), turn=((10.2, 5.2, 6.3), (14, a, 0)))  # cog
    for a in (0, 45): m.box((9.3, 4.6, 3.5), (11.1, 5.8, 9.1), metal((168, 118, 52)), turn=((10.2, 5.2, 6.3), (14, a, 0)))
    m.box((9.2, 4.4, 5.3), (11.2, 6.1, 7.3), metal(DARK), turn=((10.2, 5.2, 6.3), (14, 20, 0)))
    m.box((3.4, 4.6, 8.4), (8.4, 5.3, 9.1), flat(MAGENTA), turn=((6, 5, 9), (0, 22, 10)))              # cut wires
    m.box((2.2, 4.4, 8.5), (3.4, 5.1, 9), flat((230, 140, 70)), turn=((6, 5, 9), (0, 22, 10)))
    m.box((4, 4.8, 10.4), (10, 5.5, 11.1), flat(CYAN), turn=((7, 5, 10.8), (0, -14, 6)))
    m.box((4.2, 4.5, 4), (6.2, 6.6, 6), metal(EDGE), turn=((5.2, 5.5, 5), (24, 30, 12)))                # bolt
    m.box((4.7, 6.6, 4.5), (5.7, 9, 5.5), metal(STEEL), turn=((5.2, 5.5, 5), (24, 30, 12)))
    m.box((9.6, 4.2, 10), (12.6, 5, 12.4), chip, turn=((11, 4.6, 11), (6, 34, 0))); m.box((10.8, 5, 10.8), (11.5, 5.3, 11.5), flat(YELLOW), 12, turn=((11, 4.6, 11), (6, 34, 0)))
    m.save(gui=(42, 30, 0), scale=1.15, lift=2.4)

def circuit():
    m = BakedModel("circuit", size=256, density=6, seed=9)
    m.box((2, 7.4, 2.6), (14, 8.2, 13.4), board, only={"north": pins, "south": pins})
    m.box((2.2, 8.24, 2.8), (13.8, 8.24, 13.2), traces(4), 15, faces="up"); m.box((2.2, 7.36, 2.8), (13.8, 7.36, 13.2), traces(6), 15, faces="down")
    m.box((5.4, 8.2, 5.6), (10, 9.5, 10.2), chip); m.box((6.1, 9.5, 6.3), (9.3, 9.75, 9.5), metal(STEEL)); m.box((7, 9.76, 7.2), (8.4, 9.95, 8.6), flat(CYAN), 15)   # processor
    for i in range(5): m.box((5, 8.2, 5.8 + i * .9), (5.4, 8.6, 6.2 + i * .9), flat(GOLD)); m.box((10, 8.2, 5.8 + i * .9), (10.4, 8.6, 6.2 + i * .9), flat(GOLD))
    for i in range(3): m.box((11.4, 8.2, 4 + i * 2), (12.8, 10.3, 5.4 + i * 2), flat(tint(MAGENTA, .75) if i == 1 else (60, 76, 130))); m.box((11.5, 10.3, 4.1 + i * 2), (12.7, 10.45, 5.3 + i * 2), metal(STEEL))   # capacitors
    m.box((2.8, 8.2, 3.6), (4.3, 9, 7.6), chip); m.box((2.8, 8.2, 8.6), (4.3, 9, 12.4), chip)
    for i, c in enumerate((CYAN, YELLOW, MAGENTA)): m.box((6 + i * 1.5, 8.2, 11.6), (6.8 + i * 1.5, 8.8, 12.4), flat(c), 15)
    m.box((5.4, 8.2, 3.2), (10.6, 8.9, 4.3), metal(GOLD))
    m.save(gui=(48, 35, 0), scale=1.12)

def raw_chrome():
    m = BakedModel("raw_chrome", seed=13)
    m.box((4.2, 2.6, 4.2), (11.8, 7.4, 11.4), rock, turn=((8, 5, 8), (6, 20, 5)))
    for a, b, t in (((5.2, 5, 5), (9, 11.6, 8.6), (12, 24, -14)), ((8.2, 4.6, 6.6), (11.6, 9.8, 10), (-10, 40, 22)), ((4.4, 4, 8), (7.8, 8.6, 11.2), (24, -18, 16)),
                    ((9.4, 3.6, 3.8), (12.2, 7, 6.6), (14, 52, 8)), ((3.4, 3.4, 5), (6, 6.4, 7.4), (-12, 12, 28))):
        c = tuple((p + q) / 2 for p, q in zip(a, b)); m.box(a, b, irid, turn=(c, t))
    m.box((7, 6.2, 8.4), (8, 8.4, 9.4), flat(CYAN), 15, turn=((7.5, 7, 9), (20, 30, 40))); m.box((8.8, 5.2, 5), (9.6, 6.8, 5.8), flat(MAGENTA), 15, turn=((9.2, 6, 5.4), (30, 10, 30)))
    m.save(gui=(24, 35, 0), scale=1.25, lift=.8)

def ingot(name, body, seams):
    m = BakedModel(name, seed=17)
    m.box((2, 5, 4.4), (14, 6.6, 11.6), body); m.box((2.5, 6.6, 4.9), (13.5, 8.2, 11.1), body); m.box((3, 8.2, 5.4), (13, 9.6, 10.6), body)
    if seams:
        m.box((1.95, 6.45, 4.35), (14.05, 6.8, 11.65), flat(CYAN), 15); m.box((2.9, 9.62, 7.5), (13.1, 9.7, 8.5), flat(CYAN), 15)
        for x in (4.4, 10.6): m.box((x, 9.6, 5.9), (x + 1, 9.85, 7), flat(MAGENTA), 15); m.box((x, 9.6, 9), (x + 1, 9.85, 10.1), flat(MAGENTA), 15)
        m.box((7, 9.6, 6), (9, 9.95, 10), metal(DARK)); m.box((7.4, 9.96, 6.6), (8.6, 10.05, 9.4), flat(YELLOW), 15)
    else:
        m.box((5.5, 9.6, 7), (10.5, 9.75, 9), metal((150, 158, 176)))
    m.save(gui=(34, 38, 0), scale=1.12, lift=.6)

def alloy_body(x, y, w, h, r):
    c = irid(x, y, w, h, r); return tint(c, .62 if (x + 2 * y) % 9 < 1 else .82)


def ore(name, seed, chrome_ore):
    """Clear textures laid over the game's own stone: one for the metal, one for the parts that glow."""
    n, r = 32, random.Random(seed); solid, glow = Image.new("RGBA", (n, n)), Image.new("RGBA", (n, n))
    spots = [(7, 8), (22, 6), (15, 17), (5, 24), (25, 22)] if chrome_ore else [(8, 7), (23, 9), (14, 19), (5, 26), (26, 25)]
    for i, (cx, cy) in enumerate(spots):
        size = r.uniform(3.2, 4.6); wob = [r.uniform(.7, 1.25) for _ in range(12)]
        for y in range(n):
            for x in range(n):
                dx, dy = x - cx, y - cy; d = math.hypot(dx, dy) / (size * wob[int((math.atan2(dy, dx) + math.pi) / math.tau * 11.99)])
                if d > 1: continue
                light = (-dx - dy) / (size * 1.6)
                if chrome_ore:
                    facet = ((x * 2 + y) // 3 + (y - x) // 4) % 3; base = (CHROME, (150, 160, 190), (232, 240, 250))[facet]; c = tint(base, .82 + .3 * light)
                    if facet == 1: c = tuple(int(a * .7 + b * .3) for a, b in zip(c, MAGENTA if i % 2 else CYAN))
                else: c = tint(RUST if (x * 3 + y * 5 + i) % 7 < 3 else (138, 144, 166), .85 + .32 * light)
                if d > .78: c = tint(c, .42)
                solid.putpixel((x, y), c + (255,))
                if chrome_ore and .30 < d < .62 and (x + y + i) % 5 == 0: glow.putpixel((x, y), (MAGENTA if i % 2 else CYAN) + (255,))
        if not chrome_ore:                                       # a cut wire and a tiny light in each lump
            c = (CYAN, MAGENTA, YELLOW)[i % 3]
            for k in range(5): solid.putpixel((min(31, cx - 2 + k), cy + (k % 3 == 1)), tint(c, .8) + (255,))
            glow.putpixel((cx, cy - 1), c + (255,)); glow.putpixel((min(31, cx + 1), cy - 1), WHITE + (255,))
    solid.save(f"{ROOT}/textures/block/{name}_metal.png")
    if chrome_ore:                                              # the glow breathes: eight blended frames
        strip = Image.new("RGBA", (n, n * 8))
        for f in range(8): strip.paste(glow.point(lambda v: v) if f == 0 else Image.merge("RGBA", [*glow.split()[:3], glow.getchannel("A").point(lambda v, k=.35 + .65 * (.5 + .5 * math.cos(f / 8 * math.tau)): 255 if v else 0)]).point(lambda v: v), (0, n * f))
        px = strip.load()
        for f in range(8):
            k = .45 + .55 * (.5 + .5 * math.cos(f / 8 * math.tau))
            for y in range(n):
                for x in range(n):
                    p = px[x, y + f * n]
                    if p[3]: px[x, y + f * n] = tint(p[:3], k) + (255,)
        strip.save(f"{ROOT}/textures/block/{name}_glow.png"); dump({"animation": {"frametime": 4, "interpolate": True}}, f"textures/block/{name}_glow.png.mcmeta")
    else: glow.save(f"{ROOT}/textures/block/{name}_glow.png")
    cube = lambda tex, extra: {"from": [0, 0, 0], "to": [16, 16, 16], **extra, "faces": {f: {"texture": tex, "cullface": f} for f in ("down", "up", "north", "south", "west", "east")}}
    for deep in (False, True):
        full = ("deepslate_" if deep else "") + name; stone = "minecraft:block/deepslate" if deep else "minecraft:block/stone"
        dump({"parent": "minecraft:block/block", "textures": {"particle": stone, "stone": stone, "metal": f"chromeneon:block/{name}_metal", "glow": f"chromeneon:block/{name}_glow"},
              "elements": [cube("#stone", {}), cube("#metal", {}), cube("#glow", {"light_emission": 15, "shade_direction_override": "up"})]}, f"models/block/{full}.json")
        dump({"variants": {"": {"model": f"chromeneon:block/{full}"}}}, f"blockstates/{full}.json")
        dump({"model": {"type": "minecraft:model", "model": f"chromeneon:block/{full}"}}, f"items/{full}.json")


def machine_files(name):
    dump({"variants": {"": {"model": f"chromeneon:block/{name}"}}}, f"blockstates/{name}.json")
    dump({"textures": {"particle": "minecraft:block/iron_block"}}, f"models/block/{name}.json")   # GeckoLib draws the block; this is for break particles
    dump({"model": {"type": "minecraft:special", "base": f"chromeneon:item/{name}", "model": {"type": "geckolib:geckolib"}}}, f"items/{name}.json")


def main():
    scrap(); circuit(); raw_chrome(); ingot("chrome_ingot", chrome, False); ingot("chrome_alloy", alloy_body, True)
    ore("scrap_ore", 31, False); ore("chrome_ore", 42, True); machine_files("tech_bench"); machine_files("ripperdoc_chair")
