"""Backgrounds for the mod's screens. Drawn at double size so they stay sharp."""
import math, random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from make_assets import *

S, BG, INNER = 2, (13, 17, 29, 250), (8, 11, 20, 255)


class Panel:
    def __init__(self, w, h, seed):
        self.w, self.h = w, h; self.img = Image.new("RGBA", (512, 512)); self.d = ImageDraw.Draw(self.img); r = random.Random(seed)
        cut = 16; W, H = w * S, h * S; shape = [(cut, 0), (W - 1, 0), (W - 1, H - 1 - cut), (W - 1 - cut, H - 1), (0, H - 1), (0, cut)]
        self.d.polygon(shape, fill=BG)
        for y in range(0, H, 4): self.d.line([(0 if cut < y else cut - y, y), (W - 1 if y < H - cut else W - 1 - (y - H + cut), y)], fill=(17, 22, 37, 250))
        for _ in range(26):                                     # faint circuit lines in the background
            x, y = r.randrange(20, W - 60), r.randrange(40, H - 30); l = r.randrange(14, 60); q = r.choice((-1, 1)) * r.randrange(6, 18)
            self.d.line([(x, y), (x + l, y), (x + l + abs(q), y + q)], fill=(24, 34, 56, 255), width=1); self.d.rectangle([x - 1, y - 1, x + 1, y + 1], fill=(30, 48, 76, 255))
        self.d.line(shape + [shape[0]], fill=(40, 58, 88, 255), width=2)
        glow = Image.new("RGBA", (512, 512)); g = ImageDraw.Draw(glow)
        for p in ([(0, cut + 50), (0, cut), (cut, 0), (cut + 90, 0)], [(W - 1, H - cut - 50), (W - 1, H - cut), (W - cut, H - 1), (W - cut - 90, H - 1)]): g.line(p, fill=CYAN + (255,), width=3)
        g.line([(W - 70, 0), (W - 1, 0), (W - 1, 40)], fill=MAGENTA + (255,), width=3)
        self.img.alpha_composite(glow)
        self.d.rectangle([8 * S, 19 * S, W - 8 * S, 19 * S], fill=CYAN + (110,))
        for i in range(7): self.d.polygon([(W - 60 + i * 7, 14), (W - 56 + i * 7, 14), (W - 60 + i * 7, 26), (W - 64 + i * 7, 26)], fill=YELLOW + (255,))

    def well(self, x, y, w, h, line=(38, 56, 86)):
        """A dark inset area with small corner marks."""
        x0, y0, x1, y1 = x * S, y * S, (x + w) * S - 1, (y + h) * S - 1
        self.d.rectangle([x0, y0, x1, y1], fill=INNER, outline=line + (255,))
        for cx, dx in ((x0, 1), (x1, -1)):
            for cy, dy in ((y0, 1), (y1, -1)): self.d.line([(cx + dx * 9, cy), (cx, cy), (cx, cy + dy * 9)], fill=CYAN + (255,), width=1)

    def slot(self, x, y, line=(46, 66, 100)):
        """x and y are where the item is drawn."""
        self.d.rectangle([(x - 1) * S, (y - 1) * S, (x + 17) * S - 1, (y + 17) * S - 1], fill=(6, 8, 15, 255), outline=line + (255,))

    def save(self, name): self.img.save(f"{ROOT}/textures/gui/{name}.png")


def tech_bench():
    p = Panel(256, 222, 4); p.well(8, 21, 118, 104); p.well(130, 21, 118, 104); p.well(136, 24, 36, 36)
    p.d.rectangle([136 * S, 60 * S + 1, 242 * S, 60 * S + 1], fill=(38, 56, 86, 255)); p.slot(225, 104, YELLOW)
    for i in range(3): p.d.polygon([((218 + i * 2) * S, 109 * S), ((220 + i * 2) * S, 112 * S), ((218 + i * 2) * S, 115 * S)], fill=YELLOW + (90 + 60 * i,))
    for r in range(3):
        for c in range(9): p.slot(48 + c * 18, 140 + r * 18)
    for c in range(9): p.slot(48 + c * 18, 198, (30, 96, 104))
    p.save("tech_bench")

# ---- The Ripperdoc Chair: red, blocky and pixel-sharp ------------------------------------------------------------------
BLOOD, EMBER, BONE, CORAL = (58, 10, 20), (255, 84, 72), (255, 176, 96), (255, 110, 120)
ICONS = {
"cortex": """
...###...###....
..#...#.#...#...
.#..#..#..#..#..
.#.#...#...#.#..
#...##.#.##...#.
#.#....#....#.#.
#..#.#.#.#.#..#.
#...#..#..#...#.
.#.#...#...#.#..
.#..##.#.##..#..
..#....#....#...
...##.#.#.##....
.....#...#......
.....##.##......""",
"eyes": """


.....#####......
...##.....##....
..#...###...#...
.#...#####...#..
#...##.####...#.
#...#..####...#.
#...#######...#.
.#...#####...#..
..#...###...#...
...##.....##....
.....#####......""",
"heart": """
......##.#......
.....#..##......
...###...###....
..#...#.#...#...
.#..#..#.....#..
.#.#.........#..
.#.....#.....#..
.####.##.#####..
.#...#.##....#..
..#.........#...
...#.......#....
....#.....#.....
.....#...#......
......###.......""",
"immune": """
......###.......
...###...###....
.##.........##..
.#.....#.....#..
.#....###....#..
.#....###....#..
.#..#######..#..
.#..#######..#..
.#....###....#..
.#....###....#..
..#....#....#...
...#.......#....
....##...##.....
......###.......""",
"nerves": """
.#...#...#...#..
..#..#...#..#...
...#..#.#..#....
#...#.#.#.#...#.
.##..#####..##..
...##.....##....
.....#.#.#......
####.#...#.####.
.....#.#.#......
......###.......
.......#........
......#.#.......
.....#...#......
....#.....#.....
....#.....#.....""",
"skin": """
.######.######..
.#....#.#....#..
.#.##.#.#.##.#..
.#....#.#....#..
.######.######..
................
####.######.###.
...#.#....#.#...
.#.#.#.##.#.#.#.
...#.#....#.#...
####.######.###.
................
.######.######..
.#....#.#....#..
.######.######..""",
"operating_system": """
...#..#..#..#...
...#..#..#..#...
.#############..
.#...........#..
##.#########.##.
.#.#.......#.#..
.#.#..###..#.#..
##.#.#...#.#.##.
.#.#..###..#.#..
.#.#.......#.#..
##.#########.##.
.#...........#..
.#############..
...#..#..#..#...
...#..#..#..#...""",
"skeleton": """
..........##....
.........#..##..
.........#....#.
........#....#..
.......#....#...
......#..##.....
.....#..#.......
....#..#........
.##...#.........
#....#..........
#...#...........
.##.#...........
...##...........""",
"hands": """
.....#.#........
...#.#.#.#......
...#.#.#.#......
...#.#.#.#......
...#.#.#.#......
...#######......
.#.#.....#......
.#.#.#.#.#......
..#......#......
..#..###.#......
...#.....#......
....#...#.......
....#####.......
....#...#.......
....#####.......""",
"arms": """
............##..
...........#.#..
..........#..#..
.........#..#...
........#..#....
.......#..#.....
......#..#......
.....#..#.......
..#.#..#........
.#.#..#.........
.#..##..........
..#..#..........
.#.##...........
#.#.............
##..............""",
"legs": """
....#####.......
....#...#.......
....#...#.......
....#...#.......
....#####.......
....#.#.#.......
....#####.......
....#...#.......
....#...#.......
....#....###....
....#.......##..
....#.........#.
....###########.
....#.#.#.#.#.#.
....###########."""}


def cyberware():
    """Slots and icons, drawn one to one with the game's own pixels. Icons are white so the screen can tint them."""
    im = Image.new("RGBA", (256, 64)); d = ImageDraw.Draw(im)
    for n, (edge, light, dark, fill, rivet) in enumerate((((122, 30, 42), (168, 48, 58), (54, 10, 20), (30, 8, 15), (196, 70, 74)),      # resting
                                                          ((255, 96, 84), (255, 168, 140), (132, 30, 40), (66, 14, 24), (255, 226, 160)))):  # pointed at
        x = n * 20; r = random.Random(n + 3)
        d.rectangle([x, 0, x + 19, 19], fill=edge + (255,)); d.rectangle([x + 1, 1, x + 18, 18], fill=light + (255,)); d.rectangle([x + 1, 1, x + 17, 17], fill=dark + (255,)); d.rectangle([x + 2, 2, x + 17, 17], fill=fill + (255,))
        for yy in range(2, 18):
            for xx in range(2, 18):
                if r.random() < .18: im.putpixel((x + xx, yy), tuple(int(c * 1.35) for c in fill) + (255,))
        for cx, cy in ((0, 0), (19, 0), (0, 19), (19, 19)): im.putpixel((x + cx, cy), (0, 0, 0, 0))                       # clipped corners
        for cx, cy in ((1, 1), (18, 1), (1, 18), (18, 18)): im.putpixel((x + cx, cy), rivet + (255,))
        for k in range(3): d.line([(x + 14 + k, 17), (x + 17, 14 + k)], fill=edge + (255,))                                 # a worn, cut corner inside
    for n, art in enumerate(ICONS.values()):
        for y, row in enumerate(art.split("\n")[1:]):
            for x, c in enumerate(row):
                if c == "#": im.putpixel((n * 16 + x, 24 + y), (255, 255, 255, 255))
    im.save(f"{ROOT}/textures/gui/cyberware.png")


def ring():
    """A blocky dial that turns behind the body and on the floor."""
    n = 96; im = Image.new("RGBA", (n, n)); c = (n - 1) / 2
    for y in range(n):
        for x in range(n):
            r, a = math.hypot(x - c, y - c), math.degrees(math.atan2(y - c, x - c)) % 360; v = 0
            if 45.6 < r < 46.9: v = 150 if a % 90 > 12 else 0
            elif 41 < r < 44.4 and a % 15 < 4: v = 235 if a % 90 < 4 else 130
            elif 36.2 < r < 38.8 and not 30 < a % 120 < 58: v = 215
            elif 33 < r < 34.1: v = 80
            elif 22.4 < r < 23.6 and int(a / 9) % 2: v = 120
            if v: im.putpixel((x, y), (255, 255, 255, v))
    im.save(f"{ROOT}/textures/gui/cyberware_ring.png")


def backdrop():
    """A dark red operating room wall made of big soft pixels, with circuit tracks fading into the edges."""
    w, h = 640, 360; r = random.Random(77); a = np.zeros((h // 4, w // 4, 3)); yy, xx = np.mgrid[0:h // 4, 0:w // 4]
    glow = np.exp(-(((xx - w / 8) / 46) ** 2 + ((yy - h / 8) / 36) ** 2)); side = np.exp(-((xx - w / 8) / 80) ** 2)
    a[:] = np.array((13, 6, 12)); a += glow[..., None] * np.array((40, 8, 16)) + side[..., None] * np.array((18, 4, 9))
    dither = np.array(((0, 8, 2, 10), (12, 4, 14, 6), (3, 11, 1, 9), (15, 7, 13, 5))) / 16 - .5; a += np.tile(dither, (h // 16 + 1, w // 16 + 1))[:h // 4, :w // 4, None] * 5; a = np.round(a / 5) * 5
    im = Image.fromarray(np.clip(a, 0, 255).astype("uint8")).resize((w, h), Image.NEAREST).convert("RGBA"); d = ImageDraw.Draw(im)
    for _ in range(90):
        x, y = r.randrange(0, w, 4), r.randrange(0, h, 4); far = min(1, abs(x - w / 2) / 190); c = (int(38 + 34 * far), int(12 + 6 * far), int(20 + 8 * far), 255); l = r.randrange(12, 80, 4); q = r.choice((-1, 1)) * r.randrange(8, 32, 4)
        d.line([(x, y), (x + l, y)], fill=c); d.line([(x + l, y), (x + l, y + q)], fill=c); d.rectangle([x - 1, y - 1, x + 1, y + 1], fill=c); d.rectangle([x + l - 1, y + q - 1, x + l + 1, y + q + 1], fill=c)
    im.putalpha(244); im.save(f"{ROOT}/textures/gui/cyberware_backdrop.png")


def xray(slim):
    """What shows through your skin: bones, wires, a heart and a brain. Laid out like a player skin at double detail, so it fits everyone."""
    im = Image.new("RGBA", (128, 128)); px = im.load(); arm = 3 if slim else 4; r = random.Random(5)
    WIRE, HOT = (255, 60, 110), (255, 236, 170)
    def box(u, v, w, h, dd):
        """The faces of one body part: where each starts and its size, in detail pixels."""
        return {k: tuple(2 * q for q in f) for k, f in {"top": (u + dd, v, w, dd), "bottom": (u + dd + w, v, w, dd), "right": (u, v + dd, dd, h), "front": (u + dd, v + dd, w, h), "left": (u + dd + w, v + dd, dd, h), "back": (u + 2 * dd + w, v + dd, w, h)}.items()}
    def put(f, x, y, c, a=255):
        if 0 <= x < f[2] and 0 <= y < f[3]: px[f[0] + int(x), f[1] + int(y)] = c + (a,)
    def line(f, pts, c, a=255):
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
            n = max(abs(x1 - x0), abs(y1 - y0), 1)
            for i in range(n + 1): put(f, round(x0 + (x1 - x0) * i / n), round(y0 + (y1 - y0) * i / n), c, a)
    def edges(faces):
        for f in faces.values():
            for x in range(f[2]): put(f, x, 0, EMBER, 120); put(f, x, f[3] - 1, EMBER, 120)
            for y in range(f[3]): put(f, 0, y, EMBER, 120); put(f, f[2] - 1, y, EMBER, 120)
    def brain(f, y0, y1):
        for y in range(y0, y1):
            for x in range(1, f[2] - 1):
                fold = math.sin(x * 1.5 + math.sin(y * 1.9) * 1.7) + math.sin(y * 1.7 + x * .6); put(f, x, y, CORAL if fold > .15 else (150, 34, 66), 215 if fold > .15 else 140)
    head, body, legs = box(0, 0, 8, 8, 8), box(16, 16, 8, 12, 4), [box(0, 16, 4, 12, 4), box(16, 48, 4, 12, 4)]; arms = [box(40, 16, arm, 12, 4), box(32, 48, arm, 12, 4)]
    for p in [head, body, *legs, *arms]: edges(p)
    # Head: brain, optic nerves, eyes, jaw, and a port at the back of the neck
    brain(head["front"], 1, 5); brain(head["right"], 1, 8); brain(head["left"], 1, 8); brain(head["back"], 1, 9)
    brain(head["top"], 1, 15); line(head["top"], [(8, 1), (8, 14)], (90, 14, 40)); line(head["top"], [(7, 1), (7, 14)], (90, 14, 40))
    f = head["front"]
    for s in (0, 1):
        q = lambda x: 15 - x if s else x
        line(f, [(q(3), 7), (q(3), 6), (q(6), 6)], WIRE)
        for x in range(2, 6):
            for y in (8, 9): put(f, q(x), y, CYAN)
        put(f, q(4), 8, WHITE); put(f, q(4), 9, WHITE); line(f, [(q(1), 9), (q(1), 12), (q(4), 15)], BONE, 150)
    for side in ("right", "left"):
        f = head[side]; line(f, [(6, 9), (9, 9), (9, 12), (6, 12), (6, 9)], YELLOW); put(f, 7, 10, WHITE); put(f, 8, 11, WHITE); line(f, [(8, 12), (8, 15)], WIRE)
    f = head["back"]; line(f, [(7, 9), (7, 15)], BONE); line(f, [(8, 9), (8, 15)], BONE); line(f, [(5, 11), (10, 11), (10, 13), (5, 13), (5, 11)], YELLOW)
    # Chest: ribs, spine, heart and wiring
    f = body["front"]
    for y in range(1, 24, 2): put(f, 7, y, BONE, 150); put(f, 8, y, BONE, 150)
    line(f, [(1, 1), (6, 2)], BONE); line(f, [(14, 1), (9, 2)], BONE)
    for i in range(4):                                  # ribs, shorter towards the bottom
        y = 4 + i * 3; far = 1 + i // 2; line(f, [(6, y), (far, y)], BONE, 225); put(f, far, y + 1, BONE, 225); line(f, [(9, y), (15 - far, y)], BONE, 225); put(f, 15 - far, y + 1, BONE, 225)
    for x, y in ((9, 6), (11, 6), (8, 7), (9, 7), (10, 7), (11, 7), (12, 7), (8, 8), (9, 8), (10, 8), (11, 8), (12, 8), (9, 9), (10, 9), (11, 9), (10, 10)): put(f, x, y, MAGENTA)
    put(f, 9, 7, HOT); put(f, 10, 8, HOT)
    line(f, [(10, 10), (10, 15), (12, 17), (12, 23)], WIRE); line(f, [(7, 15), (5, 17), (5, 20), (3, 22), (3, 23)], CYAN, 220); line(f, [(8, 17), (8, 19), (10, 21)], WIRE, 200)
    line(f, [(2, 21), (5, 23)], BONE); line(f, [(13, 21), (10, 23)], BONE)
    f = body["back"]
    for i in range(4):
        y = 3 + i * 3; line(f, [(5, y), (1, y)], BONE, 210); put(f, 1, y + 1, BONE, 210); line(f, [(10, y), (14, y)], BONE, 210); put(f, 14, y + 1, BONE, 210)
    for y in range(24):
        if y % 3 != 2:
            for x in (7, 8): put(f, x, y, YELLOW)
            if y % 3 == 0: put(f, 6, y, HOT); put(f, 9, y, HOT)
    line(f, [(4, 1), (4, 18), (6, 20)], CYAN, 220); line(f, [(11, 1), (11, 18), (9, 20)], WIRE)
    for side in ("right", "left"):
        f = body[side]
        for i in range(4): line(f, [(0, 5 + i * 3), (7, 5 + i * 3)], BONE, 190)
        line(f, [(3, 15), (3, 19), (5, 21), (5, 23)], WIRE)
    # Limbs: bones with joints, one wire down each side, glowing fingertips and heels
    for part, w, is_arm in [(p, arm * 2, True) for p in arms] + [(p, 8, False) for p in legs]:
        for name in ("front", "back", "right", "left"):
            f = part[name]; m = f[2] // 2
            for y in range(1, 22): put(f, m - 1, y, BONE, 235); put(f, m, y, BONE, 150)
            for y in (0, 11, 12): line(f, [(m - 2, y), (m + 1, y)], HOT)
            line(f, [(1, 1), (1, 8), (2, 9), (2, 14), (1, 15), (1, 20)], WIRE if name in ("front", "left") else CYAN, 230)
            put(f, 1, 8, WHITE); put(f, 1, 15, WHITE)
            if is_arm:
                line(f, [(0, 19), (f[2] - 1, 19)], YELLOW)
                for x in range(1, f[2] - 1, 2): line(f, [(x, 20), (x, 23)], CYAN)
            else: line(f, [(0, 20), (f[2] - 1, 20)], YELLOW); line(f, [(1, 22), (f[2] - 2, 22)], BONE)
    im.save(f"{ROOT}/textures/gui/xray{'_slim' if slim else ''}.png")


def main(): tech_bench(); cyberware(); ring(); backdrop(); xray(False); xray(True)
