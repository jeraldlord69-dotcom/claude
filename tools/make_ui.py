"""The clean, sharp parts all screens are built from: one sheet of white shapes that the game tints, the fonts, and two backdrops.
Everything is drawn at four times the size of the game's own interface pixels and smoothed when shown."""
import json, math, os, shutil
import cairocffi as cairo
import numpy as np
from PIL import Image, ImageFilter
from make_assets import ROOT, dump
import hack_icons, perk_icons

K = 4; SIZE = 2048
GUI = f"{ROOT}/textures/gui"


def canvas(w, h):
    s = cairo.ImageSurface(cairo.FORMAT_ARGB32, w, h); c = cairo.Context(s); c.set_antialias(cairo.ANTIALIAS_BEST); return s, c
def picture(s):
    a = np.frombuffer(bytes(s.get_data()), np.uint8).reshape(s.get_height(), s.get_width(), 4).astype(float); al = a[..., 3:] / 255
    rgb = np.where(al > 0, a[..., 2::-1] / np.maximum(al, 1e-6), 255); return Image.fromarray(np.concatenate([np.clip(rgb, 0, 255), a[..., 3:]], 2).astype("uint8"), "RGBA")
def smooth_file(name): dump({"texture": {"blur": True, "clamp": True}}, f"textures/gui/{name}.png.mcmeta")


def outline(c, x, y, w, h, cut, r=1.5):
    """A box with its top right and bottom left corners cut off, and the other two slightly rounded. In interface pixels."""
    c.new_path(); c.arc(x + r, y + r, r, math.pi, 1.5 * math.pi)
    if cut: c.line_to(x + w - cut, y); c.line_to(x + w, y + cut)
    else: c.arc(x + w - r, y + r, r, 1.5 * math.pi, 2 * math.pi)
    c.arc(x + w - r, y + h - r, r, 0, math.pi / 2)
    if cut: c.line_to(x + cut, y + h); c.line_to(x, y + h - cut)
    else: c.arc(x + r, y + h - r, r, math.pi / 2, math.pi)
    c.close_path()


class Sheet:
    def __init__(self): self.im = Image.new("RGBA", (SIZE, SIZE), (255, 255, 255, 0)); self.x = self.y = self.row = 0; self.places = {}
    def add(self, name, im, edge=0):
        if self.x + im.width + 8 > SIZE: self.x, self.y, self.row = 0, self.y + self.row, 0
        self.im.paste(im, (self.x + 4, self.y + 4)); self.places[name] = (self.x + 4, self.y + 4, im.width, im.height, edge); self.x += im.width + 8; self.row = max(self.row, im.height + 8); assert self.y + self.row <= SIZE, "sheet full"
    def draw(self, name, w, h, art, edge=0):
        s, c = canvas(int(w * K), int(h * K)); c.scale(K, K); c.set_source_rgba(1, 1, 1, 1); c.set_line_cap(cairo.LINE_CAP_ROUND); c.set_line_join(cairo.LINE_JOIN_ROUND); art(c); self.add(name, picture(s), edge)


def shapes(sheet):
    def fill(cut, r):
        def art(c):
            g = cairo.LinearGradient(0, 0, 0, 40); g.add_color_stop_rgba(0, 1, 1, 1, 1); g.add_color_stop_rgba(1, .72, .72, .78, 1); c.set_source(g); outline(c, 0, 0, 40, 40, cut, r); c.fill()
        return art
    def edge(cut, r, wide=.5):
        def art(c): outline(c, wide / 2, wide / 2, 40 - wide, 40 - wide, cut, r); c.set_line_width(wide); c.stroke()
        return art
    for name, cut, r in (("panel", 9, 1.5), ("chip", 4, 1), ("slot", 0, 1.5)):
        sheet.draw(name, 40, 40, fill(cut, r), 12); sheet.draw(name + "_edge", 40, 40, edge(cut, r), 12)
        s, c = canvas(64 * K, 64 * K); c.scale(K, K); c.set_source_rgba(1, 1, 1, 1); outline(c, 12, 12, 40, 40, cut, r); c.set_line_width(1.6); c.stroke()     # a soft light around the outside
        a = np.asarray(picture(s).split()[3]).astype(float); b = sum(np.asarray(Image.fromarray(a.astype("uint8")).filter(ImageFilter.GaussianBlur(q * K))).astype(float) * g for q, g in ((1.2, 1.1), (4, 1.6))); im = Image.new("RGBA", (64 * K, 64 * K), (255, 255, 255, 0)); im.putalpha(Image.fromarray(np.clip(b, 0, 255).astype("uint8"))); sheet.add(name + "_glow", im, 24)
    n = 128; yy, xx = np.mgrid[0:n, 0:n]; d = np.hypot(xx - n / 2 + .5, yy - n / 2 + .5) / (n / 2)
    def white(a): im = Image.new("RGBA", (a.shape[1], a.shape[0]), (255, 255, 255, 0)); im.putalpha(Image.fromarray(np.clip(a * 255, 0, 255).astype("uint8"))); return im
    sheet.add("radial", white(np.clip(1 - d, 0, 1) ** 1.7)); sheet.add("fade", white(np.tile(np.linspace(1, 0, 128) ** 1.3, (16, 1)))); sheet.add("shade", white(np.tile(np.linspace(1, 0, 64)[:, None], (1, 16))))
    line = np.clip((5.2 - np.abs(np.arange(16) - 7.5)) / 2.4, 0, 1); sheet.add("line", white(np.tile(line[:, None], (1, 32)))); sheet.add("solid", white(np.ones((16, 16))))
    sheet.draw("dot", 8, 8, lambda c: (c.arc(4, 4, 3.4, 0, 7), c.fill())); sheet.draw("ring", 12, 12, lambda c: (c.arc(6, 6, 5, 0, 7), c.set_line_width(1), c.stroke()))
    sheet.draw("arrow", 8, 8, lambda c: (c.move_to(2.6, 1.4), c.line_to(5.4, 4), c.line_to(2.6, 6.6), c.set_line_width(1.1), c.stroke())); sheet.draw("bracket", 16, 16, lambda c: (c.move_to(.5, 15), c.line_to(.5, 4), c.line_to(4, .5), c.line_to(15, .5), c.set_line_width(1), c.stroke()))


def icons(sheet):
    """Thin line pictures on a grid of 16 by 16."""
    def icon(name, *strokes, dots=(), wide=1.05):
        def art(c):
            c.set_line_width(wide)
            for p in strokes:
                c.new_path()
                if callable(p): p(c); c.stroke(); continue
                c.move_to(*p[0]); [c.curve_to(*q) if len(q) == 6 else c.line_to(*q) for q in p[1:]]; c.stroke()
            for x, y, r in dots: c.new_path(); c.arc(x, y, r, 0, 7); c.fill()
        sheet.draw("icon_" + name, 16, 16, art)
    circle = lambda x, y, r, a=0, b=7: (lambda c: c.arc(x, y, r, a, b)); box = lambda x, y, w, h: ((x, y), (x + w, y), (x + w, y + h), (x, y + h), (x, y)); hexa = lambda x, y, r: tuple((x + r * math.sin(i * math.pi / 3), y - r * math.cos(i * math.pi / 3)) for i in range(7))
    lobe = lambda s: ((8, 2.6), (8 - s * .6, 1.5, 8 - s * 3, 1.5, 8 - s * 3.4, 3.2), (8 - s * 5.4, 3.3, 8 - s * 6, 5.4, 8 - s * 5.1, 6.7), (8 - s * 6.6, 8, 8 - s * 6, 10.4, 8 - s * 4.5, 10.9), (8 - s * 4.4, 13, 8 - s * 1.6, 13.8, 8, 12.3))
    icon("cortex", lobe(1), lobe(-1), ((8, 2.6), (8, 14.4)), ((5.6, 5.2), (6.9, 5.4, 6.8, 7, 5.4, 7.4)), ((10.4, 5.2), (9.1, 5.4, 9.2, 7, 10.6, 7.4)), ((5, 10.2), (6.2, 9.4)), ((11, 10.2), (9.8, 9.4)))
    icon("eyes", ((1.2, 8), (4, 3.4, 12, 3.4, 14.8, 8), (12, 12.6, 4, 12.6, 1.2, 8)), circle(8, 8, 2.7), dots=((8, 8, 1),))
    icon("heart", ((8, 13.8), (.2, 8.6, 1.6, 2.6, 5, 2.6), (6.6, 2.6, 7.6, 3.6, 8, 4.8), (8.4, 3.6, 9.4, 2.6, 11, 2.6), (14.4, 2.6, 15.8, 8.6, 8, 13.8)), ((3.6, 8), (6.2, 8), (7.2, 6), (8.8, 10), (9.8, 8), (12.4, 8)))
    icon("immune", ((8, 1.4), (13.6, 3.4), (13.6, 8), (13.4, 11.4, 10.6, 13.6, 8, 14.6), (5.4, 13.6, 2.6, 11.4, 2.4, 8), (2.4, 3.4), (8, 1.4)), ((8, 5.4), (8, 10.4)), ((5.5, 7.9), (10.5, 7.9)))
    icon("nerves", ((8, 8), (8, 2.4)), ((8, 8), (3, 4.6)), ((8, 8), (13, 4.6)), ((8, 8), (3.4, 12.2)), ((8, 8), (12.6, 12.2)), ((8, 8), (8, 13.8)), circle(8, 8, 1.9), dots=((8, 1.9, 1.05), (2.5, 4.3, 1.05), (13.5, 4.3, 1.05), (2.9, 12.6, 1.05), (13.1, 12.6, 1.05), (8, 14.1, 1.05)))
    icon("skin", hexa(8, 4.6, 3.1), hexa(5.2, 10.1, 3.1), hexa(10.8, 10.1, 3.1)); icon("operating_system", box(4, 4, 8, 8), box(6.4, 6.4, 3.2, 3.2), *[((x, 1.6), (x, 4)) for x in (6, 8, 10)], *[((x, 12), (x, 14.4)) for x in (6, 8, 10)], *[((1.6, y), (4, y)) for y in (6, 8, 10)], *[((12, y), (14.4, y)) for y in (6, 8, 10)])
    icon("skeleton", ((5.6, 11.8), (11.8, 5.6)), ((4.2, 10.4), (10.4, 4.2)), lambda c: c.arc(3.4, 11, 1.7, .6, 5.4), lambda c: c.arc(5, 12.6, 1.7, -.7, 4), lambda c: c.arc(12.6, 5, 1.7, -2.6, 2.3), lambda c: c.arc(11, 3.4, 1.7, 2.4, 7.2))
    icon("hands", ((4.2, 9.6), (4.2, 5)), ((6.6, 8), (6.6, 2.6)), ((9, 8), (9, 2.2)), ((11.4, 8.4), (11.4, 3.6)), ((4.2, 9.4), (4.2, 12.6, 5.4, 14.4, 8, 14.4), (10.8, 14.4, 11.6, 12.8, 13.8, 8.4)), dots=((8, 11, .9),))
    icon("arms", circle(4, 3.8, 1.9), circle(11.4, 7.6, 1.6), ((5.8, 4.6), (10, 6.8)), ((4.4, 5.8), (9.9, 8.4)), ((10.4, 8.9), (5.4, 14.4)), ((12.2, 9.1), (7.4, 14.4)), ((3.6, 14.4), (9, 14.4)))
    icon("legs", circle(8.6, 3, 1.7), circle(6.4, 8.4, 1.4), ((7.4, 4.3), (5.6, 7.1)), ((9.6, 4.5), (7.7, 8)), ((6, 9.8), (7.4, 13.6)), ((7.8, 9), (9, 12.4), (12.4, 14.4), (5.6, 14.4)))
    icon("implants", ((8, 1.6), (13.6, 4.8), (13.6, 11.2), (8, 14.4), (2.4, 11.2), (2.4, 4.8), (8, 1.6)), ((8, 5.2), (8, 10.8)), ((5.2, 8), (10.8, 8))); icon("gear", circle(8, 8, 2.3), circle(8, 8, 4.7), *[((8 + 4.7 * math.cos(a), 8 + 4.7 * math.sin(a)), (8 + 6.6 * math.cos(a), 8 + 6.6 * math.sin(a))) for a in (i * math.pi / 4 for i in range(8))])
    icon("weapons", ((1.6, 5), (13.6, 5), (14.4, 5.8), (14.4, 8), (11.8, 8), (13.4, 13.4), (10.2, 13.4), (8.8, 8), (1.6, 8), (1.6, 5)), ((8.9, 10.6), (6.6, 10.6), (6.2, 8)), ((10.4, 5), (10.4, 6.6)), ((12, 5), (12, 6.6)))
    def turn(i): a = i * 2 * math.pi / 3 - 1.2; p = (8 + 5.4 * math.cos(a + 1.45), 8 + 5.4 * math.sin(a + 1.45)); t = a + 1.45 + math.pi / 2; return [circle(8, 8, 5.4, a, a + 1.45), ((p[0] + 2.4 * math.cos(t + 2.4), p[1] + 2.4 * math.sin(t + 2.4)), p, (p[0] + 2.4 * math.cos(t - 2.4), p[1] + 2.4 * math.sin(t - 2.4)))]
    icon("recycle", *[s for i in range(3) for s in turn(i)]); icon("time", circle(8, 8, 5.8), ((8, 4.6), (8, 8), (10.6, 9.6))); icon("food", ((4.4, 1.8), (4.4, 14.2)), ((2.4, 1.8), (2.4, 5), (2.6, 7.2, 6.2, 7.2, 6.4, 5), (6.4, 1.8)), ((11, 14.2), (11, 1.8), (13.8, 3.6, 13.8, 7.4, 11, 8.6)))

    icon("augments", ((3.4, 1.8), (10.4, 1.8), (12.8, 4.2), (12.8, 12), (3.4, 12), (3.4, 1.8)), ((8.1, 4.6), (8.1, 9.2)), ((5.8, 6.9), (10.4, 6.9)), *[((x, 12), (x, 14.4)) for x in (5, 7.1, 9.2, 11.3)])
    icon("lock", ((3.6, 7.4), (12.4, 7.4), (12.4, 13.8), (3.6, 13.8), (3.6, 7.4)), ((5.4, 7.4), (5.4, 1.6, 10.6, 1.6, 10.6, 7.4)), dots=((8, 10.6, 1),)); icon("quickhacks", ((2, 2.4), (14, 2.4), (14, 13.6), (2, 13.6), (2, 2.4)), ((4.4, 5.6), (7, 8), (4.4, 10.4)), ((8.4, 10.6), (11.6, 10.6)))
    moth = lambda s: ((8 + s * .5, 6.2), (8 + s * 2.4, 2.6, 8 + s * 5.4, 1.4, 8 + s * 7, 2.4), (8 + s * 7.4, 5, 8 + s * 6, 8.2, 8 + s * .6, 8.9)); lower = lambda s: ((8 + s * .6, 8.9), (8 + s * 3, 8.9, 8 + s * 5.2, 10, 8 + s * 4.9, 12.2), (8 + s * 4.4, 14.6, 8 + s * 2, 13.6, 8 + s * .5, 10.4)); feeler = lambda s: ((8 + s * .3, 4.6), (8 + s * .5, 2.8, 8 + s * 1.2, 1.4, 8 + s * 2.2, .9))
    icon("guest", *[f(s) for f in (moth, lower, feeler) for s in (-1, 1)], ((8, 4.8), (8, 11.8)), *[((8 + s * 1.2, 7.2), (8 + s * 5.6, 3.8)) for s in (-1, 1)], dots=((4, 5.4, .75), (12, 5.4, .75), (8, 5, .8)), wide=.62)
    icon("guest_spark", ((3.4, 14), (3.4, 2), (10.4, 2), (10.4, 14), (3.4, 14)), ((3.4, 2), (7.4, 4), (7.4, 15.2), (3.4, 14)), *[((11.8, y), (14.6, y + d)) for y, d in ((5, -1.6), (8, 0), (11, 1.6))], dots=((6, 9.4, .7),))
    icon("guest_overdrive", circle(8, 9, 5.6, 2.5, 6.92), ((8, 9), (11.4, 5.6)), *[((8 + 4 * math.cos(a), 9 + 4 * math.sin(a)), (8 + 5.4 * math.cos(a), 9 + 5.4 * math.sin(a))) for a in (-3.14, -2.36, -1.57, -.78, 0)], ((5.8, 13.8), (10.2, 13.8)), dots=((8, 9, 1),))
    icon("guest_pull", ((3.6, 2), (3.6, 7.4), (3.6, 13.2, 12.4, 13.2, 12.4, 7.4), (12.4, 2), (9.6, 2), (9.6, 7.4), (9.6, 9.8, 6.4, 9.8, 6.4, 7.4), (6.4, 2), (3.6, 2)), ((3.6, 4.4), (6.4, 4.4)), ((9.6, 4.4), (12.4, 4.4)), ((8, 1.4), (8, 3.6)), ((8, 5), (8, 6)))
    icon("guest_volley", *[((x, y), (x + 2.4, y - 1), (x + 4, y + .8), (x + 2.8, y + 3), (x + .6, y + 2.6), (x, y)) for x, y in ((9.6, 3), (5.6, 7), (10, 10.4))], *[((x - 1.2, y), (x - 4, y)) for x, y in ((9, 4.4), (5.2, 8.4), (9.4, 11.8))])
    icon("guest_threefold", *[((2.2 + i * 4.2, 13.4), (5.4 + i * 4.2, 2.6)) for i in range(3)], ((1.6, 9.4), (5, 6.4), (8, 9.6), (11.4, 6.4), (14.4, 8.8)))
    icon("guest_takeover", circle(8, 8.6, 4.6), circle(8, 8.6, 1.7), *[((x, 1.2), (x, 3.4)) for x in (4, 8, 12)], ((4, 1.2), (12, 1.2)), ((8, 13.2), (8, 15)), dots=((8, 8.6, .8),))
    icon("guest_lampguard", ((5.4, 1.4), (10.6, 1.4), (11, 4.6), (5, 4.6), (5.4, 1.4)), ((6.2, 3), (9.8, 3)), ((3.4, 5.6), (12.6, 5.6), (11.6, 11), (4.4, 11), (3.4, 5.6)), circle(8, 8.2, 1.5), ((2.8, 6), (1.4, 11.6), (3, 12)), ((13.2, 6), (14.6, 11.6), (13, 12)), ((6, 11), (5.4, 15), (7.2, 15)), ((10, 11), (10.6, 15), (8.8, 15)))
    for name in hack_icons.ICONS: sheet.draw("hack_" + name, 16, 16, lambda c, n=name: hack_icons.paint(c, n))
    for name in perk_icons.TRAITS: sheet.draw("trait_" + name, 16, 16, lambda c, n=name: perk_icons.trait(c, n))
    for name in perk_icons.PERKS: sheet.draw("perk_" + name, 16, 16, lambda c, n=name: perk_icons.paint(c, n))

def dial():
    """The thin measuring ring behind the body and on the floor."""
    n = 768; s, c = canvas(n, n); c.translate(n / 2, n / 2); k = n / 100; c.scale(k, k); c.set_source_rgba(1, 1, 1, 1); arc = lambda r, a, b, w, al: (c.set_source_rgba(1, 1, 1, al), c.set_line_width(w), c.new_path(), c.arc(0, 0, r, math.radians(a), math.radians(b)), c.stroke())
    arc(48, 0, 360, .25, .45); [arc(48, a, a + 16, .9, .95) for a in (0, 120, 240)]; arc(38, 0, 360, .2, .3); [arc(38, a, a + 70, .55, .7) for a in (40, 220)]; arc(27, 0, 360, .2, .25); [arc(27, a, a + 5, .9, .6) for a in range(0, 360, 15)]
    for i in range(120): a = math.radians(i * 3); r = 43 if i % 5 else 41.4; c.set_source_rgba(1, 1, 1, .75 if i % 5 == 0 else .35); c.set_line_width(.22); c.move_to(r * math.cos(a), r * math.sin(a)); c.line_to(45 * math.cos(a), 45 * math.sin(a)); c.stroke()
    picture(s).save(f"{GUI}/cyberware_ring.png"); smooth_file("cyberware_ring")


def backdrop():
    """A dark operating room in deep red: soft light from behind the body, a fine dot grid and thin tracks that fade towards the middle."""
    w, h = 1280, 720; yy, xx = np.mgrid[0:h, 0:w]; u, v = (xx - w / 2) / w, (yy - h / 2) / h; a = np.zeros((h, w, 3)) + (9, 6, 11)
    a += np.exp(-((u / .20) ** 2 + ((v + .02) / .42) ** 2))[..., None] * (74, 14, 28); a += np.exp(-((u / .55) ** 2 + (v / .9) ** 2))[..., None] * (20, 5, 11); a += (np.exp(-((v - .5) / .10) ** 2) * np.exp(-(u / .3) ** 2))[..., None] * (52, 10, 20)
    a += np.random.default_rng(3).normal(0, .8, (h, w, 1)); im = Image.fromarray(np.clip(a, 0, 255).astype("uint8")).convert("RGBA")
    s, c = canvas(w, h); import random; r = random.Random(9)
    for y in range(12, h, 24):
        for x in range(8, w, 24): f = min(1, abs(x - w / 2) / 480); c.set_source_rgba(1, .36, .34, .05 + .13 * f); c.arc(x, y, .9, 0, 7); c.fill()
    for _ in range(46):
        x, y = r.randrange(0, w, 24) + 8, r.randrange(0, h, 24) + 12; f = min(1, abs(x - w / 2) / 520) ** 1.6; l, q = r.randrange(48, 260, 24), r.choice((-1, 1)) * r.randrange(24, 96, 24); d = 1 if x < w / 2 else -1; c.set_source_rgba(1, .30, .32, .26 * f); c.set_line_width(1.1); c.move_to(x, y); c.line_to(x - d * l, y); c.line_to(x - d * (l + abs(q)), y + q); c.stroke(); c.arc(x, y, 2.4, 0, 7); c.fill()
    im.alpha_composite(picture(s)); im.putalpha(246); im.save(f"{GUI}/cyberware_backdrop.png"); smooth_file("cyberware_backdrop")


def fonts():
    """Saira Semi Condensed, under its own name here as its licence asks for changed copies. The game does not smooth letters, so each interface size gets letters made exactly for it."""
    from fontTools.ttLib import TTFont
    here = os.path.join(os.path.dirname(os.path.abspath(__file__)), "fonts"); out = f"{ROOT}/font"; os.makedirs(out, exist_ok=True)
    for weight in ("medium", "semibold"):
        f = TTFont(f"{here}/{weight}.woff2"); f.flavor = None
        for r in f["name"].names:
            if r.nameID in (1, 3, 4, 6, 16): r.string = f"ChromeNeonUI-{weight}"
        f.save(f"{out}/ui_{weight}.ttf")
    shutil.copy(f"{here}/OFL.txt", f"{out}/ui_licence.txt")
    for name, weight, size, down in (("small", "medium", 7.6, 0), ("body", "medium", 9.4, 0), ("title", "semibold", 10.6, 0), ("big", "semibold", 15, 0), ("huge", "semibold", 27, 0)):
        for scale in range(1, 9): dump({"providers": [{"type": "ttf", "file": f"chromeneon:ui_{weight}.ttf", "size": size, "oversample": scale, "shift": [0, down], "skip": ""}]}, f"font/ui_{name}_{scale}.json")


def tooltip():
    """The box behind the names and notes of this mod's items."""
    n = 100; m = 9; box = (m, m, n - m - 1, n - m - 1)
    back = Image.new("RGBA", (n, n)); a = np.asarray(back).copy()
    for y in range(m, n - m): a[y, m:n - m] = (12 - (y - m) // 12, 16 - (y - m) // 12, 27 - (y - m) // 9, 246)
    for k in range(3): a[m + k, n - m - 3 + k:n - m] = 0; a[n - m - 1 - k, m:m + 3 - k] = 0
    Image.fromarray(a).save(f"{GUI}/sprites/tooltip/neon_background.png"); f = np.zeros((n, n, 4), np.uint8); line = (46, 200, 200)
    for i in range(m, n - m):
        t = (i - m) / (n - 2 * m); c = tuple(int(p + (q - p) * t) for p, q in zip(line, (52, 66, 96)))
        f[i, m] = c + (255,); f[i, n - m - 1] = tuple(int(v * .75) for v in c) + (255,)
    f[m, m:n - m] = line + (255,); f[n - m - 1, m:n - m] = (52, 66, 96, 255)
    for k in range(4): f[m + k, n - m - 4 + k:n - m] = 0; f[n - m - 1 - k, m:m + 4 - k] = 0
    for k in range(4): f[m + k, n - m - 4 + k] = (255, 61, 139, 255); f[n - m - 1 - k, m + 3 - k] = (52, 66, 96, 255)
    Image.fromarray(f).save(f"{GUI}/sprites/tooltip/neon_frame.png")
    for part in ("background", "frame"): dump({"gui": {"scaling": {"type": "nine_slice", "width": n, "height": n, "border": 14, "stretch_inner": True}}}, f"textures/gui/sprites/tooltip/neon_{part}.png.mcmeta")


def main():
    os.makedirs(f"{GUI}/sprites/tooltip", exist_ok=True); tooltip(); sheet = Sheet(); shapes(sheet); icons(sheet); sheet.im.save(f"{GUI}/ui.png"); smooth_file("ui"); dial(); backdrop(); fonts()
    lines = ",\n    ".join(f"{n.upper()}({x}, {y}, {w}, {h}, {e})" for n, (x, y, w, h, e) in sheet.places.items())
    java = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/java/com/chromeneon/client/screen/Shape.java")
    open(java, "w").write(f'''package com.chromeneon.client.screen;

/**
 * Where each shape sits on the interface sheet. Made by tools/make_ui.py, so change it there.
 * The sheet has {K} pixels for every interface pixel. Edge is how much of a shape's border keeps its size when it is stretched.
 */
public enum Shape {{
    {lines};

    public static final int DETAIL = {K}, SHEET = {SIZE};
    final int u, v, w, h, edge;

    Shape(int u, int v, int w, int h, int edge) {{
        this.u = u;
        this.v = v;
        this.w = w;
        this.h = h;
        this.edge = edge;
    }}
}}
''')
if __name__ == "__main__": main()
