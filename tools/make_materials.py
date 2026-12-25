"""Scrap, circuits, chrome and the ores: 3D item models, glowing ore blocks."""
import math, random
from PIL import Image, ImageDraw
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

    def cut(self, a, b, paint, c=.5, axis="x", glow=0, edge=None, **o): bevelled(self.piece, None, a, b, paint, c, axis, glow, edge, **o)
    def rod(self, middle, radius, lo, hi, paint, axis="y", n=4, glow=0, **o): rounded(self.piece, None, middle, radius, lo, hi, paint, axis, n, glow, **o)
    def piece(self, bone, a, b, paint, glow=0, turn=None, **o): self.box(a, b, paint, glow, turn and (turn[0], (-turn[1][0], -turn[1][1], turn[1][2])), **o)   # ordinary models count two of the angles the other way

    def save(self, gui=(28, 32, 0), scale=1.0, lift=0):
        self.pack()
        hand = {"rotation": [0, 90, 25], "translation": [1.1, 3, 1.1], "scale": [.46, .46, .46]}; third = {"translation": [0, 3, 1], "scale": [.5, .5, .5]}
        dump({"gui_light": "front", "textures": {"main": f"chromeneon:item/{self.name}", "particle": "#main"}, "elements": self.elements, "display": {
            "gui": {"rotation": list(gui), "translation": [0, lift, 0], "scale": [scale] * 3}, "ground": {"translation": [0, 2, 0], "scale": [.5, .5, .5]},
            "fixed": {"rotation": [-90, 0, 0] if gui[0] > 50 else [0, 180, 0], "scale": [.9, .9, .9]}, "thirdperson_righthand": third, "thirdperson_lefthand": third, "firstperson_righthand": hand, "firstperson_lefthand": hand}},
            f"models/item/{self.name}.json")
        self.img.save(f"{ROOT}/textures/item/{self.name}.png")
        dump({"model": {"type": "minecraft:model", "model": f"chromeneon:item/{self.name}"}}, f"items/{self.name}.json")


def worn(base):
    """Metal with a few soft patches of rust."""
    m = metal(base)
    def paint(x, y, w, h, r):
        spot = math.sin(x * .38 + 1.3) * math.sin(y * .31 + .4) + .35 * math.sin(x * .21 - y * .27); return blend(m(x, y, w, h, r), lift(RUST, 1.05), max(0, min(.85, (spot - .55) * 3)))
    return paint
def board(x, y, w, h, r): return lift((22, 78, 74), (1.08 - .2 * y / h) * rim(x, y, w, h, 1.7, .7))
def traces(seed):
    """Neat glowing lines that only turn by 45 degrees, on a clear background."""
    def paint(x, y, w, h, r, cache={}):
        if (seed, w, h) not in cache:
            rnd = random.Random(seed); g = {}
            for t in range(9):
                px, py = 4 + (t * 7) % (w - 8), rnd.randrange(3, h // 2); c = CYAN if t % 3 else MAGENTA; side = rnd.choice((-1, 1)); first, turn, last = rnd.randrange(6, 16), rnd.randrange(3, 9), rnd.randrange(6, 18); g[px, py - 1] = g[px + 1, py - 1] = WHITE
                for dx, dy, n in ((0, 1, first), (side, 1, turn), (0, 1, last)):
                    for _ in range(n):
                        if 1 < px < w - 2 and 1 < py < h - 2: g[px, py] = tint(c, .92)
                        px, py = px + dx, py + dy
            cache[seed, w, h] = g
        return cache[seed, w, h].get((x, y), (0, 0, 0, 0))
    return paint
chip = matte((40, 44, 58))
def pins(x, y, w, h, r): return lift(GOLD, 1.15 - .4 * y / h) if x % 4 < 2 else tint(DARK, .8)
def irid(x, y, w, h, r):
    """Raw chrome: mirror bright, sliding from pink to cyan."""
    t = (x + .5) / w * .7 + (y + .5) / h * .3; return blend(chrome(x, y, w, h, r), blend(MAGENTA, CYAN, (t - .25) * 2), .30)
def rock(x, y, w, h, r): return lift((82, 84, 100), 1.05 - .35 * y / h + .10 * math.sin(x * .5) * math.sin(y * .43))


def scrap():
    """A tidy handful: a torn plate, a cog, a bolt, two cut wires and a dead chip."""
    m = BakedModel("scrap", seed=5)
    m.box((3, 2.4, 3), (13, 3.1, 12), worn((142, 150, 172)), turn=((8, 3, 8), (0, 18, 4))); m.box((2.6, 3.4, 5.4), (9.6, 4.0, 13.4), worn((92, 100, 124)), turn=((6, 4, 9), (8, -24, -9)))
    brass, hub = metal((206, 152, 70)), ((10.2, 5.2, 6.3))
    for a in range(0, 180, 30): m.box((7.3, 4.7, 5.85), (13.1, 5.7, 6.75), brass, turn=(hub, (14, a, 0)))            # cog
    for a in range(0, 90, 30): m.box((8.2, 4.6, 5.7), (12.2, 5.8, 6.9), brass, turn=(hub, (14, a + 15, 0)))
    m.box((9.5, 4.5, 5.6), (10.9, 6.0, 7.0), metal(DARK), turn=(hub, (14, 20, 0)))
    m.box((3.4, 4.6, 8.4), (8.4, 5.2, 9.0), matte(MAGENTA), turn=((6, 5, 9), (0, 22, 10))); m.box((2.4, 4.7, 8.5), (3.4, 5.1, 8.9), metal((236, 150, 78)), turn=((6, 5, 9), (0, 22, 10)))
    m.box((4, 4.8, 10.4), (10, 5.4, 11.0), matte(CYAN), turn=((7, 5, 10.8), (0, -14, 6)))
    for a in (0, 60, 120): m.box((4.1, 4.5, 4.45), (6.3, 5.7, 5.55), chrome, turn=((5.2, 5.5, 5), (24, 30 + a, 12)))      # bolt
    m.box((4.75, 5.6, 4.55), (5.65, 9, 5.45), chrome, turn=((5.2, 5.5, 5), (24, 30, 12)))
    m.box((9.6, 4.2, 10), (12.6, 5, 12.4), chip, turn=((11, 4.6, 11), (6, 34, 0))); m.box((10.7, 5, 10.8), (11.5, 5.2, 11.5), flat(YELLOW), 12, turn=((11, 4.6, 11), (6, 34, 0)))
    m.save(gui=(42, 30, 0), scale=1.15, lift=2.4)

def circuit():
    m = BakedModel("circuit", size=256, density=5, seed=9)
    m.cut((2, 7.4, 2.6), (14, 8.1, 13.4), board, .8, "y", only={"north": pins, "south": pins})
    m.box((2.4, 8.14, 3), (13.6, 8.14, 13), traces(4), 15, faces="up"); m.box((2.4, 7.36, 3), (13.6, 7.36, 13), traces(6), 15, faces="down")
    m.cut((5.4, 8.1, 5.6), (10, 9.2, 10.2), chip, .4, "y"); m.box((6.1, 9.2, 6.3), (9.3, 9.45, 9.5), chrome); m.box((7, 9.46, 7.2), (8.4, 9.6, 8.6), flat(CYAN), 15)   # processor
    for i in range(3): m.rod((12.1, 4.7 + i * 2), .75, 8.1, 10.1, matte((44, 60, 118) if i != 1 else tint(MAGENTA, .8))); m.rod((12.1, 4.7 + i * 2), .6, 10.08, 10.25, chrome)      # capacitors
    m.box((2.8, 8.1, 3.8), (4.3, 8.9, 7.6), chip); m.box((2.8, 8.1, 8.4), (4.3, 8.9, 12.2), chip)
    for i, c in enumerate((CYAN, YELLOW, MAGENTA)): m.box((6 + i * 1.5, 8.1, 11.6), (6.9 + i * 1.5, 8.5, 12.2), flat(c), 15)
    m.box((5.4, 8.1, 3.3), (10.6, 8.7, 4.2), metal(GOLD))
    m.save(gui=(48, 35, 0), scale=1.12)

def raw_chrome():
    m = BakedModel("raw_chrome", seed=13)
    m.cut((4.2, 2.6, 4.2), (11.8, 6.6, 11.4), rock, 1.4, "y")
    for (x, z), low, high, wide, t in (((7.1, 6.8), 4.4, 11.8, 1.5, (12, 24, -14)), ((9.9, 8.3), 4, 10, 1.35, (-10, 40, 22)), ((6.1, 9.6), 3.6, 8.8, 1.2, (-16, 10, 16)), ((9.4, 5.8), 3.6, 8, 1.0, (18, 60, 10))):
        at = ((low + high) / 2,); mid = (x, at[0], z)
        for a in (0, 60, 120): half = wide * math.tan(math.pi / 6); m.box((x - half, low, z - wide), (x + half, high, z + wide), irid, turn=(mid, (t[0], t[1] + a, t[2])), faces="north south up")
    for a, b in (((6.3, 6.2, 4.7), (7.0, 6.7, 5.3)), ((10.4, 6.2, 9.7), (11.1, 6.7, 10.3))): m.box(a, b, flat(MAGENTA if a[0] < 8 else CYAN), 12)
    m.save(gui=(26, 32, 0), scale=1.12, lift=.8)

def ingot(name, body, seams):
    m = BakedModel(name, seed=17)
    m.cut((2, 4.8, 4.2), (14, 7.0, 11.8), body, .7); m.cut((2.7, 6.9, 5.0), (13.3, 9.2, 11.0), body, .9)
    if seams:
        m.cut((1.94, 5.75, 4.14), (14.06, 6.0, 11.86), flat(CYAN), .1, glow=15, edge=flat(CYAN)); m.box((3.4, 9.2, 7.75), (12.6, 9.28, 8.25), flat(CYAN), 15)
        m.cut((6.6, 9.1, 6.4), (9.4, 9.6, 9.6), metal(DARK), .3, "y"); m.box((7.3, 9.6, 7.6), (8.7, 9.68, 8.4), flat(MAGENTA), 15)
    else: m.cut((5.2, 9.15, 6.9), (10.8, 9.4, 9.1), metal((166, 176, 198)), .3, "y")
    m.save(gui=(34, 38, 0), scale=1.12, lift=.6)

def alloy_body(x, y, w, h, r): return lift(tint(irid(x, y, w, h, r), .74), rim(x, y, w, h, 1.3, .7))


def ore(name, seed, chrome_ore):
    """Clear textures laid over the game's own stone: one for the metal, one for the parts that glow."""
    n, r, big = 32, random.Random(seed), 8; solid, glow = Image.new("RGBA", (n * big, n * big)), Image.new("RGBA", (n * big, n * big)); d, g = ImageDraw.Draw(solid), ImageDraw.Draw(glow)
    spots = [(7, 8), (22, 6), (15, 17), (5, 25), (25, 23)] if chrome_ore else [(8, 7), (23, 9), (14, 19), (6, 26), (26, 25)]
    def poly(draw, pts, c): draw.polygon([(x * big, y * big) for x, y in pts], fill=tuple(c) + (255,))
    for i, (cx, cy) in enumerate(spots):
        if chrome_ore:                                           # a cluster of cut crystals, light on one side and dark on the other
            for k, (turn, long, wide) in enumerate(((-.62, 5.2, 1.15), (.70, 4.6, 1.15), (.06, 7.2, 1.45))):
                a = turn + r.uniform(-.12, .12) - math.pi / 2; ux, uy = math.cos(a), math.sin(a); vx, vy = -uy, ux; at = lambda f, s: (cx + (-1.5, 1.6, 0)[k] + ux * f + vx * s, cy + 3.4 + uy * f + vy * s)
                poly(d, [at(-.6, -wide - .7), at(long * .72, -wide - .7), at(long + .9, 0), at(long * .72, wide + .7), at(-.6, wide + .7)], (34, 36, 50)); poly(d, [at(0, -wide), at(long * .7, -wide), at(long, 0), at(0, 0)], (238, 244, 252)); poly(d, [at(0, 0), at(long, 0), at(long * .7, wide), at(0, wide)], blend((146, 156, 184), MAGENTA if i % 2 else CYAN, .28))
            c = MAGENTA if i % 2 else CYAN; poly(g, [(cx, cy + 3), (cx, cy - 1), (cx + 1, cy - 1), (cx + 1, cy + 3)], c)
        else:                                                    # a small panel with a bolt, a wire and a light
            w, h = r.uniform(3.4, 4.4), r.uniform(2.6, 3.4); poly(d, [(cx - w - .6, cy - h + 1), (cx - w + 1, cy - h - .6), (cx + w + .6, cy - h - .6), (cx + w + .6, cy + h - 1), (cx + w - 1, cy + h + .6), (cx - w - .6, cy + h + .6)], (38, 40, 52)); poly(d, [(cx - w, cy - h + 1.2), (cx - w + 1.2, cy - h), (cx + w, cy - h), (cx + w, cy + h - 1.2), (cx + w - 1.2, cy + h), (cx - w, cy + h)], (134, 142, 164) if i % 2 else (166, 112, 76)); poly(d, [(cx - w + 1.2, cy - h), (cx + w, cy - h), (cx + w, cy - h + .9), (cx - w + .4, cy - h + .9)], (196, 204, 222) if i % 2 else (222, 164, 118))
            c = (CYAN, MAGENTA, YELLOW)[i % 3]; poly(d, [(cx - w + 1, cy + .9), (cx + w - 1.4, cy + .9), (cx + w - 1.4, cy + 1.9), (cx - w + 1, cy + 1.9)], (30, 32, 44)); poly(g, [(cx - w + 1.4, cy + .95), (cx + w - 2.4, cy + .95), (cx + w - 2.4, cy + 1.95), (cx - w + 1.4, cy + 1.95)], c)
    def small(im): q = np.asarray(im).reshape(n, big, n, big, 4).astype(float); a = q[..., 3:].sum((1, 3)); c = (q[..., :3] * q[..., 3:]).sum((1, 3)) / np.maximum(a, 1); return Image.fromarray(np.concatenate([c, (a / big ** 2 > 127) * 255.], 2).astype("uint8"))
    small(solid).save(f"{ROOT}/textures/block/{name}_metal.png"); glow = small(glow)
    if chrome_ore:                                              # the glow breathes: eight blended frames
        strip = Image.new("RGBA", (n, n * 8)); a = np.asarray(glow).astype(float)
        for f in range(8): q = a.copy(); q[..., :3] *= .45 + .55 * (.5 + .5 * math.cos(f / 8 * math.tau)); strip.paste(Image.fromarray(q.astype("uint8")), (0, n * f))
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
