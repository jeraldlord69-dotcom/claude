"""Backgrounds for the mod's screens. Drawn at double size so they stay sharp."""
import math, random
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


def body(p, x, y, w, h):
    """The scan of a person: an outline of light with nerves inside. My own drawing, made from simple shapes."""
    k = 4; big = Image.new("RGBA", (w * S * k, h * S * k)); d = ImageDraw.Draw(big); u = lambda a, b: (a / 84 * big.width, b / 156 * big.height); mask = Image.new("L", big.size); m = ImageDraw.Draw(mask)
    m.ellipse([*u(35, 6), *u(49, 26)], fill=255); m.rectangle([*u(39, 22), *u(45, 32)], fill=255)
    m.polygon([u(26, 32), u(58, 32), u(61, 38), u(54, 66), u(53, 80), u(31, 80), u(30, 66), u(23, 38)], fill=255)
    for s in (-1, 1):
        q = lambda a, b: u(42 + s * a, b)
        m.polygon([q(15, 32), q(20, 36), q(24, 58), q(26, 82), q(22, 83), q(18, 60), q(13, 42)], fill=255); m.ellipse([min(q(21, 80)[0], q(28, 80)[0]), u(0, 80)[1], max(q(21, 80)[0], q(28, 80)[0]), u(0, 90)[1]], fill=255)
        m.polygon([q(1, 78), q(11.5, 78), q(12, 100), q(9.5, 120), q(9, 146), q(13, 151), q(3.5, 151), q(4, 122), q(2, 100)], fill=255)
    inside = Image.new("RGBA", big.size, CYAN + (46,)); big.paste(inside, (0, 0), mask)
    for yy in range(0, big.height, 6 * k): ImageDraw.Draw(big).line([(0, yy), (big.width, yy)], fill=CYAN + (0,), width=k)
    edge = Image.eval(mask.filter(ImageFilter.GaussianBlur(1.2 * k)), lambda v: 255 if 40 < v < 215 else 0); big.paste(Image.new("RGBA", big.size, CYAN + (255,)), (0, 0), edge)
    n = ImageDraw.Draw(big); nerve = MAGENTA + (190,)
    n.line([u(42, 18), u(42, 78)], fill=nerve, width=3 * k // 2)
    for s in (-1, 1):
        q = lambda a, b: u(42 + s * a, b)
        n.line([q(0, 36), q(17, 40), q(21, 60), q(24, 82)], fill=nerve, width=k); n.line([q(0, 76), q(6, 84), q(7, 112), q(6, 146)], fill=nerve, width=k)
        for yy in (44, 52, 60): n.line([q(0, yy), q(9, yy + 3)], fill=nerve, width=k)
        n.ellipse([*map(lambda a: a, (min(q(2, 15)[0], q(5, 15)[0]), u(0, 14)[1], max(q(2, 15)[0], q(5, 15)[0]), u(0, 17)[1]))], fill=YELLOW + (255,))
    small = big.resize((w * S, h * S), Image.LANCZOS); halo = small.filter(ImageFilter.GaussianBlur(5)); p.img.alpha_composite(halo, (x * S, y * S)); p.img.alpha_composite(small, (x * S, y * S))


def tech_bench():
    p = Panel(256, 222, 4); p.well(8, 21, 118, 104); p.well(130, 21, 118, 104); p.well(136, 24, 36, 36)
    p.d.rectangle([136 * S, 60 * S + 1, 242 * S, 60 * S + 1], fill=(38, 56, 86, 255)); p.slot(225, 104, YELLOW)
    for i in range(3): p.d.polygon([((218 + i * 2) * S, 109 * S), ((220 + i * 2) * S, 112 * S), ((218 + i * 2) * S, 115 * S)], fill=YELLOW + (90 + 60 * i,))
    for r in range(3):
        for c in range(9): p.slot(48 + c * 18, 140 + r * 18)
    for c in range(9): p.slot(48 + c * 18, 198, (30, 96, 104))
    p.save("tech_bench")

def chair():
    p = Panel(236, 190, 6); p.well(8, 22, 88, 160); body(p, 10, 24, 84, 156)
    for i in range(4): p.well(104, 25 + i * 27, 124, 25); p.slot(109, 30 + i * 27, MAGENTA)
    p.well(104, 134, 124, 48); p.save("ripperdoc_chair")

def main(): tech_bench(); chair()
