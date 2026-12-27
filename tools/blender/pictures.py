"""Small flat pictures that go on the models as they are: screens, an iris, holograms. Drawn by the older tools, which already do these well."""
import math, random, sys, os
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
from PIL import Image
import make_assets as A, make_machines as M, make_implants as P, make_weapons as W
KEEP = {}
def draw(w, h, f):
    im = Image.new("RGBA", (w, h)); px = im.load(); r = random.Random(4)
    for y in range(h):
        for x in range(w): c = f(x, y, w, h, r); px[x, y] = tuple(int(v) for v in c) if len(c) == 4 else tuple(int(v) for v in c) + (255,)
    return im
beam = lambda k: lambda x, y, w, h, r: A.CYAN + (int(k * (y / h) ** 1.25 * (1 - abs((x + .5) / w * 2 - 1) ** 1.6)),)
spark = lambda x, y, w, h, r: A.WHITE + (int(255 * max(0, 1 - math.hypot((x + .5) / w * 2 - 1, (y + .5) / h * 2 - 1)) ** 1.6),)
def pane(t):
    light = P.TIERS[t][1]
    def f(x, y, w, h, r):
        u, v = (x + .5) / w * 2 - 1, (y + .5) / h * 2 - 1; d = math.hypot(u, v)
        if d > .97: return (0, 0, 0, 0)
        gx, gy = u * 5.2, v * 5.2; best = sorted(math.hypot(gx - (c + .5 * (q % 2)), gy - q * .866) for q in range(-7, 8) for c in range(-7, 8))[:2]; line = max(0, 1 - (best[1] - best[0]) / .10); sweep = .5 + .5 * math.sin((u + v * .6) * 5); return A.blend(light, (200, 120, 255), sweep * .6) + (int(255 * min(1, .06 + .12 * sweep + .55 * line + .35 * A.band(d, .9, .06))),)
    return f
def comb(t):
    light = P.TIERS[t][1]
    def f(x, y, w, h, r):
        u, v = (x + .5) / w * 2 - 1, (y + .5) / h * 2 - 1; gx, gy = u * 3.4, v * 3.4
        if math.hypot(u, v) > .99: return (0, 0, 0, 0)
        best = sorted(math.hypot(gx - (c + .5 * (q % 2)), gy - q * .866) for q in range(-5, 6) for c in range(-5, 6))[:2]; return A.tint(light, .16) if best[1] - best[0] < .20 else A.blend(A.tint(light, .8), (255, 255, 255), .6 * max(0, 1 - best[0] * 2.2))
    return f
def chart(x, y, w, h, r):
    line = max(1 if x % 40 == 0 or y % 40 == 0 else 0, .4 if x % 8 == 0 or y % 8 == 0 else 0); return A.blend((14, 44, 52), A.CYAN, .42 * line)
def lettering(w, h, f):
    """Screens with made-up signs instead of letters, drawn large and made smaller."""
    from PIL import ImageDraw
    im = Image.new("RGBA", (w * 3, h * 3), (0, 0, 0, 0)); f(ImageDraw.Draw(im), w * 3, h * 3, random.Random(11)); return im.resize((w, h), Image.LANCZOS)
def glyphs(d, r, x, y, size, count, colour):
    """A row of little angular signs that mean nothing."""
    for i in range(count):
        X = x + i * size * .82; p = [(X + size * .6 * a, y + size * b) for a in (0, .5, 1) for b in (0, .5, 1)]
        for _ in range(3): a, b = r.sample(range(9), 2); d.line([p[a], p[b]], fill=colour, width=max(2, int(size * .13)))
def prices(d, w, h, r):
    warm, pale = (255, 190, 96, 255), (255, 232, 190, 255); d.rectangle([0, 0, w, h], fill=(28, 20, 14, 235)); d.rectangle([w * .04, h * .03, w * .96, h * .10], fill=warm); glyphs(d, r, w * .07, h * .045, h * .042, 6, (28, 20, 14, 255))
    for i in range(6): y = h * (.15 + i * .135); d.rectangle([w * .06, y, w * .24, y + h * .095], outline=warm, width=5); d.line([w * .1, y + h * .07, w * .15, y + h * .03, w * .2, y + h * .07], fill=pale, width=6); glyphs(d, r, w * .29, y + h * .01, h * .036, 5 + i % 3, pale); d.rectangle([w * .29, y + h * .062, w * (.5 + .07 * (i * 5 % 4)), y + h * .078], fill=(255, 190, 96, 150)); glyphs(d, r, w * .78, y + h * .03, h * .042, 3, warm)
def call(d, w, h, r):
    c, p = (92, 255, 236), (228, 255, 250); d.rectangle([0, 0, w, h], fill=(8, 34, 38, 245)); d.ellipse([w * .31, h * .10, w * .69, h * .10 + w * .38], outline=c, width=7); d.ellipse([w * .43, h * .17, w * .57, h * .17 + w * .14], fill=p); d.pieslice([w * .37, h * .31, w * .63, h * .31 + w * .26], 180, 360, fill=p); glyphs(d, r, w * .22, h * .58, h * .09, 6, p)
    for i in range(15): k = abs(math.sin(i * 1.7)) * .09 + .015; x = w * (.14 + i * .051); d.line([x, h * (.80 - k), x, h * (.80 + k)], fill=c, width=8)
def wanted(d, w, h, r):
    c, p = (255, 52, 72), (255, 214, 214); d.rectangle([0, 0, w, h], fill=(30, 8, 14, 245)); m = (w * .5, h * .38); R = w * .27
    for k in (1, .72): d.ellipse([m[0] - R * k, m[1] - R * k, m[0] + R * k, m[1] + R * k], outline=c, width=7)
    for a in range(4): t = math.radians(45 + 90 * a); d.line([m[0] + R * .72 * math.cos(t), m[1] + R * .72 * math.sin(t), m[0] + R * 1.3 * math.cos(t), m[1] + R * 1.3 * math.sin(t)], fill=c, width=12)
    d.polygon([(m[0] - R * .4, m[1] - R * .2), (m[0] - R * .05, m[1] + R * .02), (m[0] - R * .38, m[1] + R * .1)], fill=p); d.polygon([(m[0] + R * .4, m[1] - R * .2), (m[0] + R * .05, m[1] + R * .02), (m[0] + R * .38, m[1] + R * .1)], fill=p); d.line([m[0] - R * .26, m[1] + R * .36, m[0] + R * .26, m[1] + R * .36], fill=p, width=7)
    glyphs(d, r, w * .12, h * .74, h * .085, 9, p); d.rectangle([w * .12, h * .88, w * .7, h * .90], fill=c); d.rectangle([w * .74, h * .88, w * .88, h * .90], fill=p)
MAKE = {"prices": lambda t: lettering(260, 380, prices), "call": lambda t: lettering(280, 230, call), "wanted": lambda t: lettering(300, 340, wanted), "iris": lambda t: draw(180, 180, P.iris(P.TIERS[t][1])), "reticle": lambda t: draw(150, 150, W.reticle(W.TEAL)), "waveform": lambda t: draw(244, 212, M.waveform(A.CYAN, 3, True)), "body_scan": lambda t: draw(216, 328, M.body_scan), "holo_ring": lambda t: draw(160, 160, A.hologram_ring), "holo_disc": lambda t: draw(160, 160, A.hologram_disc),
        "beam": lambda t: draw(60, 90, beam(140)), "spark": lambda t: draw(64, 64, spark), "pane": lambda t: draw(300, 300, pane(t)), "comb": lambda t: draw(220, 220, comb(t)), "circuit": lambda t: draw(126, 126, A.circuit_painter(126, 21)), "mat": lambda t: draw(200, 196, chart), "line": lambda t: draw(8, 4, lambda *q: (230, 255, 252))}
GROUP_LIGHT = {"combat": (255, 77, 94), "control": (255, 194, 58), "covert": (63, 224, 212), "ultimate": (200, 107, 255)}
def screen(name):
    """The screen of a quickhack: its sign, glowing on dark glass with a fine grid."""
    import re, cairocffi as cairo, numpy as np, hack_icons
    from PIL import ImageFilter
    groups = dict(re.findall(r"([A-Z_]+)\(Group\.([A-Z]+), \d", open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../src/main/java/com/chromeneon/cyberware/Hack.java")).read())); light = (255, 16, 48) if name == "blackwall_gateway" else GROUP_LIGHT[groups[name.upper()].lower()] if name else (90, 110, 130); n = 220
    def draw(*parts):
        s = cairo.ImageSurface(cairo.FORMAT_ARGB32, n, n); c = cairo.Context(s); c.scale(n / 20, n / 20); c.translate(2, 2); [p(c) for p in parts]; return np.frombuffer(bytes(s.get_data()), np.uint8).reshape(n, n, 4)[..., 3].astype(float) / 255
    def sign(c): c.set_source_rgba(1, 1, 1, 1); name and hack_icons.paint(c, name, 1.15)
    mark = draw(sign); soft = np.asarray(Image.fromarray((mark * 255).astype("uint8")).filter(ImageFilter.GaussianBlur(9))).astype(float) / 255; yy, xx = np.mgrid[0:n, 0:n]; line = ((xx % 22 == 0) | (yy % 22 == 0)) * .10 + (yy % 4 < 2) * .03; edge = np.clip(1 - np.minimum(np.minimum(xx, n - 1 - xx), np.minimum(yy, n - 1 - yy)) / 5, 0, 1)
    a = np.array(light, float); out = np.array((9, 12, 20), float) + a * (.10 + line + .55 * soft + .7 * edge)[..., None]; out = out * (1 - mark[..., None]) + (a * .72 + 255 * .28) * mark[..., None]; return Image.fromarray(np.concatenate([np.clip(out, 0, 255), np.full((n, n, 1), 255.)], 2).astype("uint8"), "RGBA")
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")); import hack_icons
def tower(d, w, h, r):
    """The mark on the black contract: a tower with two narrow windows, on a board."""
    c, p = (206, 226, 255, 255), (238, 242, 250, 255); d.rectangle([0, 0, w, h], fill=(12, 13, 20, 250)); n = w / 6
    for i in range(6):
        for j in range(7):
            if (i + j) % 2: d.rectangle([i * n, j * n, (i + 1) * n, (j + 1) * n], fill=(22, 24, 34, 255))
    x0, x1 = w * .28, w * .72; t = h * .16; d.polygon([(x0, t), (x0 + w * .1, t), (x0 + w * .1, t + h * .06), (w * .45, t + h * .06), (w * .45, t), (w * .55, t), (w * .55, t + h * .06), (x1 - w * .1, t + h * .06), (x1 - w * .1, t), (x1, t), (x1, t + h * .17), (w * .65, t + h * .22), (w * .68, h * .62), (w * .76, h * .70), (w * .24, h * .70), (w * .32, h * .62), (w * .35, t + h * .22), (x0, t + h * .17)], fill=p)
    for x in (.42, .55): d.rectangle([w * x, h * .42, w * (x + .035), h * .54], fill=(12, 13, 20, 255))
    d.rectangle([w * .12, h * .78, w * .88, h * .79], fill=c); glyphs(d, r, w * .14, h * .83, h * .08, 8, c)
MAKE["rook"] = lambda t: lettering(300, 340, tower)
MAKE.update({"screen": lambda t: screen(None), **{f"hack_{k}": (lambda t, k=k: screen(k)) for k in hack_icons.ICONS}})
tiered = lambda n: n in ("iris", "pane", "comb")
def make(name, t):
    k = (name, t if tiered(name) else 0)
    if k not in KEEP: KEEP[k] = MAKE[name](t)
    return KEEP[k]
