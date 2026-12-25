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
MAKE = {"iris": lambda t: draw(180, 180, P.iris(P.TIERS[t][1])), "reticle": lambda t: draw(150, 150, W.reticle(W.TEAL)), "waveform": lambda t: draw(244, 212, M.waveform(A.CYAN, 3, True)), "body_scan": lambda t: draw(216, 328, M.body_scan), "holo_ring": lambda t: draw(160, 160, A.hologram_ring), "holo_disc": lambda t: draw(160, 160, A.hologram_disc),
        "beam": lambda t: draw(60, 90, beam(140)), "spark": lambda t: draw(64, 64, spark), "pane": lambda t: draw(300, 300, pane(t)), "comb": lambda t: draw(220, 220, comb(t)), "circuit": lambda t: draw(126, 126, A.circuit_painter(126, 21)), "mat": lambda t: draw(200, 196, chart), "line": lambda t: draw(8, 4, lambda *q: (230, 255, 252))}
tiered = lambda n: n in ("iris", "pane", "comb")
def make(name, t):
    k = (name, t if tiered(name) else 0)
    if k not in KEEP: KEEP[k] = MAKE[name](t)
    return KEEP[k]
