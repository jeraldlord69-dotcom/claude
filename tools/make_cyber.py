"""The implants for brain, heart, blood, nerves, skin, bones and hands, plus the Monowire and Fortified Ankles: models, sounds and screen effects.
All are dark steel with fine lines of light. The tier shows in one metal part and in the colour of the light."""
import json, math, os, sys
import numpy as np
from PIL import Image
from make_assets import *
from make_machines import key, path, noise, highpass, chime
from make_implants import TIERS, CERAMIC, STEEL, ball, drum, pipe, solid, light_of, even
from make_arms import BodyModel, placed, tools, facing, fibre
from make_weapons import T, after, clicks, low, ribs, stipple

BLACK, GUN, SOFT, RED, GREEN = (36, 39, 51), (66, 72, 90), (98, 106, 127), (255, 60, 84), (96, 255, 150)
dark, gun, soft, steel, gold = metal(BLACK), metal(GUN), metal(SOFT), polished(STEEL), metal(GOLD)
ease = lambda keys: {f"{q:.2f}": key(v, *e) for q, v, *e in keys}
IN, OUT, BACK = "easeInOutSine", "easeOutCubic", "easeOutBack"


class Part(GeoModel):
    """One implant in one tier, with short names for its materials and shapes."""
    def __init__(self, name, t, seed):
        super().__init__(name, seed=seed); base, self.light, self.trim = TIERS[t]; self.t = t; self.own = metal(blend(base, (104, 110, 128), .30)); self.colour = blend(base, (104, 110, 128), .30); self.lit = flat(self.light)
        self.cut = lambda *a, **k: bevelled(self.box, *a, **k); self.rod = lambda *a, **k: rounded(self.box, *a, **k)
    def orb(self, bone, c, r, paint, n=4, rows=5, squash=1, glow=False):
        """A ball made of round slices."""
        for i in range(rows):
            a = -90 + 180 * (i + .5) / rows; h = r * math.sin(math.radians(90 / rows)) * 1.02 * squash; y = c[1] + r * math.sin(math.radians(a)) * squash; self.rod(bone, (c[0], c[2]), max(.15, r * math.cos(math.radians(a))), y - h, y + h, paint, n=n, glow=glow)
    def globe(self, bone, c, r, colour, n=6, step=24):
        """A smooth ball, shiny at its upper left."""
        def shade(p, rnd): d = (np.array(p) - c) / r; hot = max(0, float(d @ np.array([-.45, .62, -.64]))); return lift(colour, .62 + .30 * (d[1] + 1) / 2 + .42 * hot ** 3 + .5 * hot ** 24)
        ball(self, bone, tuple(c), r, -90, 90, shade, n=n, step=step, density=6)
    def line(self, bone, a, b, w, paint, glow=True, z=8):
        """A thin straight bar between two points on the front."""
        mid = ((a[0] + b[0]) / 2, (a[1] + b[1]) / 2, z); long = math.hypot(b[0] - a[0], b[1] - a[1]) / 2 + w / 2; self.box(bone, (mid[0] - w / 2, mid[1] - long, z - w / 2), (mid[0] + w / 2, mid[1] + long, z + w / 2), paint, glow, turn=(mid, [0, 0, -math.degrees(math.atan2(b[0] - a[0], b[1] - a[1]))]))
    def done(self, seconds, bones, turn, size=14.6):
        hold = lambda k, m, r: {"rotation": r, "translation": m, "scale": [k] * 3}
        self.save({"idle": {"loop": True, "animation_length": seconds, "bones": bones}}, {"gui": hold(1, [0, 0, 0], turn), "fixed": hold(1, [0, 0, 0], [0, 180, 0]), "ground": hold(.45, [0, 2, 0], [0, 0, 0]),
                   **{f"firstperson_{s}hand": hold(.4, [.6, 3.4, -1.4], [4, 168, 0]) for s in ("right", "left")}, **{f"thirdperson_{s}hand": hold(.4, [0, 3, 1], [10, 0, 0]) for s in ("right", "left")}}, f"{self.name}_{self.t + 1}")
        fit(self.name, turn, size)


def fit(name, turn, size):
    """Sizes and moves the picture in a slot so it fills it."""
    sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "checks")); import preview
    file = f"{ROOT}/models/item/{name}.json"; data = json.load(open(file)); r = preview.seen(*turn)
    p = np.array([r @ q for corners, *_ in preview.quads(name)[0] for q in (*corners, corners[1] + corners[2] - corners[0])])[:, :2]; lo, hi = p.min(0), p.max(0); k = min(1.25, size / max(hi - lo)); move = -(lo + hi) / 2 * k
    data["display"]["gui"] = {"rotation": turn, "translation": [round(float(v), 2) for v in move] + [0], "scale": [round(k, 3)] * 3}; json.dump(data, open(file, "w"), indent=1)
def pulse(seconds, big=1.12, small=.94, late=0.0):
    a, b = late % seconds, (late + seconds * .25) % seconds; keys = {0.0: small, a: small, b: big, (late + seconds * .6) % seconds: small, seconds: small}; return {"scale": ease([(q, [v] * 3, IN) for q, v in sorted(keys.items())])}


def newton_module(t):
    """A tiny row of swinging steel balls in a frame: every hit passes its push on to the next."""
    m = Part("newton_module", t, 81); m.bone("root")
    m.cut("root", (2.4, 2.6, 4.6), (13.6, 4.0, 11.4), dark, .5, "x"); m.cut("root", (3.2, 3.9, 5.4), (12.8, 4.35, 10.6), gun, .3, "x"); m.box("root", (4.0, 3.1, 4.52), (12.0, 3.35, 4.64), m.lit, True)
    for x in (3.0, 13.0):
        for z in (5.4, 10.6): m.rod("root", (x, z), .34, 4, 13.0, m.own, n=3)
        m.rod("root", (13.0, x), .3, 5.4, 10.6, m.own, axis="z", n=3)
    for z in (5.4, 10.6): m.rod("root", (13.0, z), .34, 2.8, 13.2, m.own, axis="x", n=3); m.box("root", (3.6, 13.26, z - .1), (12.4, 13.36, z + .1), m.lit, True)
    swing = {}
    for i in range(5):
        x, n = 8 + (i - 2) * 1.86, f"ball_{i}"; m.bone(n, "root", (x, 13, 8)); m.globe(n, (x, 6.6, 8), .95, (150, 159, 180), 4, 30)
        for s in (-1, 1): m.box(n, (x - .06, 6.9, 7.94), (x + .06, 13.35, 8.06), soft, turn=((x, 6.9, 8), [s * 23, 0, 0]))
        if i == 2: m.rod(n, (x, 8), 1.03, 6.5, 6.72, m.lit, glow=True, ends=False)
    up = lambda d, a: {"rotation": ease([(0, [0, 0, 0]), *[(a + q, [0, 0, v], e) for q, v, e in ((0, 0, IN), (.32, d, "easeOutSine"), (.64, 0, "easeInSine"))], (1.4, [0, 0, 0])])}
    m.done(1.4, {"ball_0": up(-34, 0), "ball_4": up(34, .7)}, facing(28, 14, 0))


def berserk(t):
    """A heavy core for the spine: three claws around a burning heart."""
    m = Part("berserk", t, 82); m.bone("root"); z = "z"
    m.rod("root", (8, 8), 5.0, 6.9, 9.1, dark, axis=z, n=6); m.rod("root", (8, 8), 4.4, 6.5, 9.5, m.own, axis=z, n=6); m.rod("root", (8, 8), 3.5, 6.2, 9.8, dark, axis=z, n=6); m.rod("root", (8, 8), 4.62, 6.42, 6.58, m.lit, axis=z, n=6, glow=True, ends=False)
    m.bone("core", "root", (8, 8, 8)); m.rod("core", (8, 8), 2.3, 5.9, 10.1, m.lit, axis=z, n=6, glow=True); m.rod("core", (8, 8), .9, 5.7, 10.3, dark, axis=z, n=3)
    for y0, y1 in ((12.4, 14.8), (1.2, 3.6)): m.cut("root", (6.7, y0, 6.9), (9.3, y1, 9.1), gun, .4); m.box("root", (7.2, (y0 + y1) / 2 - .1, 6.8), (8.8, (y0 + y1) / 2 + .1, 6.94), m.lit, True)
    for y0, y1 in ((14.7, 15.6), (.4, 1.3)):
        for x in (7.3, 8.7): m.rod("root", (x, 8), .3, y0, y1, gold, n=2)
    bones = {"core": pulse(1.2, 1.14, .9)}
    for i, deg in enumerate((0, 120, 240)):
        n = f"claw_{i}"; m.bone(n, "root", (8, 8, 8), [0, 0, deg]); m.cut(n, (6.9, 11.2, 5.7), (9.1, 13.4, 7.3), gun, .4, "x"); m.cut(n, (7.3, 9.4, 5.1), (8.7, 12.2, 6.1), m.own, .3, "x"); m.box(n, (7.7, 8.7, 5.2), (8.3, 9.6, 5.8), steel); m.box(n, (7.86, 10.0, 5.02), (8.14, 11.6, 5.14), m.lit, True)
        a = math.radians(deg); away = [round(v, 3) for v in (1.0 * math.sin(a), 1.0 * math.cos(a), 0)]; bones[n] = {"position": ease([(0, [0, 0, 0]), (.35, away, OUT), (.8, [0, 0, 0], IN), (1.2, [0, 0, 0])])}
    m.done(1.2, bones, [14, 150, 0])


def second_heart(t):
    """A steel heart: two chambers, thick vessels and seams that glow with every beat."""
    m = Part("second_heart", t, 83); m.bone("root"); m.bone("heart", "root", (8, 7.4, 8))
    crimson = (128, 26, 44); m.globe("heart", (6.7, 7.4, 8), 3.4, crimson, 7, 18); m.globe("heart", (9.9, 8.3, 8.1), 2.7, GUN, 6, 20); m.globe("heart", (7.9, 4.6, 8), 2.3, crimson, 6, 24)
    for y, r in ((8.9, 3.14), (6.1, 3.24)): m.rod("heart", (6.7, 8), r + .12, y - .22, y + .38, m.own, n=8, ends=False); m.rod("heart", (6.7, 8), r + .16, y, y + .16, m.lit, n=8, glow=True, ends=False)
    m.rod("heart", (9.9, 8.1), 2.72, 7.9, 8.6, m.own, n=8, ends=False); m.rod("heart", (9.9, 8.1), 2.78, 8.15, 8.32, m.lit, n=8, glow=True, ends=False); m.cut("heart", (6.2, 6.2, 4.3), (7.9, 7.9, 5.2), dark, .3, "z"); m.box("heart", (6.6, 6.95, 4.2), (7.5, 7.15, 4.34), m.lit, True); m.box("heart", (6.95, 6.6, 4.2), (7.15, 7.5, 4.34), m.lit, True)
    for x, z, r, y0, y1 in ((7.7, 8, 1.0, 9.6, 13.2), (9.9, 7.4, .75, 10.4, 12.9), (6.1, 9.2, .7, 10.0, 12.2)): m.rod("root", (x, z), r, y0, y1, dark, n=5); m.rod("root", (x, z), r + .2, y1 - .5, y1, m.own, n=5); m.rod("root", (x, z), r + .12, y0 + .9, y0 + 1.2, soft, n=5)
    m.rod("root", (12.6, 8), .95, 7.7, 11.6, dark, axis="x", n=5); m.rod("root", (12.6, 8), 1.15, 11.2, 11.8, m.own, axis="x", n=5); m.rod("root", (6.6, 8), .6, 1.9, 4.0, dark, axis="x", n=4)
    m.done(1.1, {"heart": {"scale": ease([(0, [1, 1, 1]), (.10, [1.10] * 3, OUT), (.26, [.98] * 3, IN), (.36, [1.06] * 3, OUT), (.58, [1, 1, 1], IN), (1.1, [1, 1, 1])])}}, [10, 158, 0])


def blood_pump(t):
    """A glass cylinder of dark red blood with a steel piston, held in a slim frame."""
    m = Part("blood_pump", t, 84); m.bone("root"); glass = lambda x, y, w, h, r: blend((74, 14, 26), blend(RED, (255, 220, 220), .30 * band(x / w, .3, .16)), .55 + .45 * y / h)
    m.rod("root", (8, 8), 2.0, 4.4, 11.4, glass, n=6, glow=True, ends=False); m.rod("root", (8, 8), 2.7, 3.2, 4.6, m.own, n=6); m.rod("root", (8, 8), 2.7, 11.2, 12.4, m.own, n=6); m.rod("root", (8, 8), 2.76, 3.8, 3.96, m.lit, n=6, glow=True, ends=False)
    for a in (30, 150, 270): x, z = 8 + 2.45 * math.cos(math.radians(a)), 8 + 2.45 * math.sin(math.radians(a)); m.rod("root", (x, z), .26, 4.4, 11.4, steel, n=2, ends=False)
    m.rod("root", (8, 8), 1.3, 1.6, 3.3, dark, n=5); m.rod("root", (8, 8), .5, .6, 1.7, steel, n=3); m.bone("piston", "root", (8, 8, 8)); m.rod("piston", (8, 8), 1.86, 9.2, 10.0, steel, n=6); m.rod("piston", (8, 8), .42, 9.8, 14.6, soft, n=3); m.cut("piston", (6.4, 14.4, 7.2), (9.6, 15.3, 8.8), dark, .3, "x")
    for s, y in ((-1, 5.6), (1, 10.2)): a, b = sorted((8 + s * 2.0, 8 + s * 4.4)); m.rod("root", (y, 8), .7, a, b, dark, axis="x", n=4); a, b = sorted((8 + s * 4.2, 8 + s * 4.8)); m.rod("root", (y, 8), .95, a, b, m.own, axis="x", n=4)
    m.done(2.4, {"piston": {"position": ease([(0, [0, 0, 0]), (.9, [0, -3.6, 0], IN), (1.2, [0, -3.6, 0]), (2.2, [0, 0, 0], IN), (2.4, [0, 0, 0])])}}, facing(200, 14, -24))


def heal_on_kill(t):
    """A small first-aid module: a cross of light in a steel frame with four vials."""
    m = Part("heal_on_kill", t, 85); m.bone("root")
    for a, b in (((2.8, 6.0, 6.8), (13.2, 10.0, 9.2)), ((6.0, 2.8, 6.8), (10.0, 13.2, 9.2))): m.cut("root", a, b, gun, .5, "z")
    for a, b in (((3.5, 6.7, 6.5), (12.5, 9.3, 9.5)), ((6.7, 3.5, 6.5), (9.3, 12.5, 9.5))): m.cut("root", a, b, dark, .35, "z")
    m.bone("cross", "root", (8, 8, 8)); m.box("cross", (4.5, 7.68, 6.3), (11.5, 8.32, 6.56), m.lit, True); m.box("cross", (7.68, 4.5, 6.3), (8.32, 11.5, 6.56), m.lit, True); bones = {"cross": pulse(1.8, 1.08, .92)}
    for i, (sx, sy) in enumerate(((-1, -1), (1, -1), (1, 1), (-1, 1))):
        x, y = 8 + sx * 3.9, 8 + sy * 3.9; m.rod("root", (x, y), 1.0, 6.9, 9.1, m.own, axis="z", n=5); m.rod("root", (x, y), .68, 6.4, 9.6, flat(GREEN), axis="z", n=4, glow=True); m.rod("root", (x, y), 1.08, 7.8, 8.2, soft, axis="z", n=5)
    m.done(1.8, bones, [12, 152, 0])


def detoxifier(t):
    """A filter: a fan behind a grille, a window with clean green liquid, and two inlets."""
    m = Part("detoxifier", t, 86); m.bone("root"); z = "z"
    m.rod("root", (8, 8), 4.8, 6.6, 11.2, dark, axis=z, n=8); pipe(m, "root", 5.0, 1.1, 4.6, 7.0, even(m.colour), n=8); m.rod("root", (8, 8), 5.06, 8.6, 8.8, m.lit, axis=z, n=8, glow=True, ends=False); m.rod("root", (8, 8), 5.0, 10.2, 11.0, m.own, axis=z, n=8)
    m.bone("fan", "root", (8, 8, 6)); m.rod("fan", (8, 8), 1.1, 5.0, 6.8, soft, axis=z, n=4); m.rod("fan", (8, 8), .5, 4.8, 5.1, m.lit, axis=z, n=3, glow=True)
    for a in range(0, 360, 60): c, s = math.cos(math.radians(a)), math.sin(math.radians(a)); m.box("fan", (7.35, 8.9, 5.7), (8.65, 11.7, 5.95), steel, turn=((8, 8, 5.8), [0, 0, a]))
    for a in (0, 90): m.box("root", (3.4, 7.86, 4.7), (12.6, 8.14, 4.95), soft, turn=((8, 8, 4.8), [0, 0, a + 45]))
    m.cut("root", (5.6, 12.4, 7.2), (10.4, 13.6, 10.4), gun, .35, "x"); m.box("root", (6.1, 12.8, 7.05), (9.9, 13.25, 7.25), flat(GREEN), True)
    for x in (5.4, 10.6): m.rod("root", (x, 9.0), .85, 1.4, 4.0, dark, n=5); m.rod("root", (x, 9.0), 1.05, 1.0, 1.7, m.own, n=5)
    m.done(2, {"fan": {"rotation": {"0.0": key([0, 0, 0]), "2.0": key([0, 0, 360])}}}, [14, 150, 0])


def kerenzikov(t):
    """A collar of nerve boosters. Light runs along it from one end to the other."""
    m = Part("kerenzikov", t, 87); m.bone("root"); bones = {}
    for i in range(7):
        deg = -96 + 32 * i; n, led = f"node_{i}", f"led_{i}"; m.bone(n, "root", (8, 7, 8), [0, 0, -deg]); big = i in (0, 3, 6)
        m.cut(n, (6.9, 11.0, 6.7), (9.1, 13.0 + .5 * big, 9.3), m.own if big else gun, .4, "x"); m.cut(n, (7.2, 10.7, 7.0), (8.8, 11.2, 9.0), dark, .2, "x")
        m.bone(led, n, (8, 12.2, 6.6)); m.cut(led, (7.45, 11.6, 6.5), (8.55, 12.7, 6.85), m.lit, .2, "z", glow=True, edge=m.lit); bones[led] = {"scale": ease([(0, [.62] * 3), (.12 * i + .02, [.62] * 3), (.12 * i + .16, [1.25] * 3, OUT), (min(1.58, .12 * i + .7), [.62] * 3, IN), (1.6, [.62] * 3)])}
        if i < 6: m.rod(n, (12.0, 8), .42, 8.6, 11.6, dark, axis="x", n=3); m.rod(n, (12.0, 8), .54, 9.6, 10.2, soft, axis="x", n=3)
    for deg, s in ((-96, -1), (96, 1)): n = "node_0" if s < 0 else "node_6"; m.rod(n, (12.1, 8), .5, *sorted((8 + s * 1.1, 8 + s * 2.6)), steel, axis="x", n=3); m.rod(n, (12.1, 8), .22, *sorted((8 + s * 2.5, 8 + s * 3.6)), gold, axis="x", n=2)
    m.done(1.6, bones, [16, 156, 0])


def adreno_trigger(t):
    """An injector pen: a thin needle, a window of bright liquid, and a plunger that fires by itself."""
    m = Part("adreno_trigger", t, 88); m.bone("root"); LIME = (214, 255, 74); fluid = lambda x, y, w, h, r: blend((70, 88, 20), blend(LIME, (255, 255, 255), .4 * band(x / w, .3, .18)), .5 + .5 * y / h)
    m.rod("root", (8, 8), 1.7, 4.4, 6.0, m.own, n=6); m.rod("root", (8, 8), 1.45, 5.9, 10.2, fluid, n=6, glow=True, ends=False); m.rod("root", (8, 8), 1.75, 10.0, 11.8, m.own, n=6); m.rod("root", (8, 8), 1.8, 10.8, 10.98, m.lit, n=6, glow=True, ends=False)
    for a in (45, 165, 285): x, z = 8 + 1.6 * math.cos(math.radians(a)), 8 + 1.6 * math.sin(math.radians(a)); m.rod("root", (x, z), .22, 5.9, 10.2, dark, n=2, ends=False)
    m.rod("root", (8, 8), 1.0, 3.2, 4.5, dark, n=5); m.rod("root", (8, 8), .45, 2.4, 3.3, soft, n=3); m.box("root", (7.92, -.6, 7.92), (8.08, 2.5, 8.08), steel); m.cut("root", (4.6, 11.5, 7.1), (11.4, 12.2, 8.9), gun, .3, "x")
    m.bone("plunger", "root", (8, 12, 8)); m.rod("plunger", (8, 8), .5, 11.8, 15.0, soft, n=3); m.rod("plunger", (8, 8), 1.4, 14.9, 15.7, dark, n=6); m.rod("plunger", (8, 8), .8, 15.6, 15.85, m.lit, n=4, glow=True)
    m.done(2.6, {"plunger": {"position": ease([(0, [0, 0, 0]), (1.0, [0, 0, 0]), (1.12, [0, -2.4, 0], OUT), (1.6, [0, -2.4, 0]), (2.4, [0, 0, 0], IN), (2.6, [0, 0, 0])])}}, facing(20, 12, -42))


def subdermal_armor(t):
    """Three thin six-sided plates that slide over each other."""
    m = Part("subdermal_armor", t, 89); m.bone("root"); bones = {}
    for i, (x, y, z) in enumerate(((5.0, 10.0, 8.4), (11.0, 10.0, 7.6), (8.0, 4.9, 8.0))):
        n = f"plate_{i}"; m.bone(n, "root", (8, 8, 8)); hexa = dict(axis="z", n=3)
        m.rod(n, (x, y), 3.05, z - .35, z + .35, m.own, **hexa); m.rod(n, (x, y), 2.62, z - .6, z + .6, dark, **hexa); m.rod(n, (x, y), 3.10, z - .10, z + .06, m.lit, glow=True, ends=False, **hexa); m.rod(n, (x, y), 1.5, z - .78, z + .7, gun, **hexa); m.rod(n, (x, y), .5, z - .9, z + .8, m.lit, glow=True, **hexa)
        for a in (30, 150, 270): px, py = x + 2.05 * math.cos(math.radians(a)), y + 2.05 * math.sin(math.radians(a)); m.rod(n, (px, py), .22, z - .72, z + .7, soft, axis="z", n=2)
        d = math.hypot(x - 8, y - 8); away = [round(-(x - 8) / d * .8, 3), round((y - 8) / d * .8, 3), 0]; bones[n] = {"position": ease([(0, [0, 0, 0]), (.2 * i + .3, [0, 0, 0]), (.2 * i + .9, away, IN), (.2 * i + 1.9, [0, 0, 0], BACK), (3, [0, 0, 0])])}
    m.done(3, bones, [16, 150, 0])


def optical_camo(t):
    """A projector ring with a pane of bent light in it."""
    m = Part("optical_camo", t, 90); m.bone("root"); m.bone("pane", "root", (8, 8, 8))
    def pane(x, y, w, h, r):
        u, v = (x + .5) / w * 2 - 1, (y + .5) / h * 2 - 1; d = math.hypot(u, v)
        if d > .97: return (0, 0, 0, 0)
        gx, gy = u * 5.2, v * 5.2; best = sorted(math.hypot(gx - (c + .5 * (q % 2)), gy - q * .866) for q in range(-7, 8) for c in range(-7, 8))[:2]; line = max(0, 1 - (best[1] - best[0]) / .10); sweep = .5 + .5 * math.sin((u + v * .6) * 5); c = blend(m.light, (200, 120, 255), sweep * .6); return c + (int(255 * min(1, .10 + .16 * sweep + .75 * line + .35 * band(d, .9, .06))),)
    m.box("pane", (3.6, 3.6, 8), (12.4, 12.4, 8), pane, True, False, density=16, faces="north south")
    pipe(m, "root", 5.5, 1.0, 7.1, 8.9, even(BLACK, 1.15), n=8); pipe(m, "root", 5.7, .35, 7.7, 8.3, even(m.colour), n=8)
    m.bone("ring", "root", (8, 8, 8)); pipe(m, "ring", 4.7, .22, 7.3, 8.7, light_of(m.light), n=8, glow=True, skip=(0, 1, 4, 5, 8, 9, 12, 13))
    for a in (45, 135, 225, 315): m.bone(f"eye_{a}", "root", (8, 8, 8), [0, 0, a]); m.cut(f"eye_{a}", (6.8, 12.7, 6.7), (9.2, 14.4, 9.3), gun, .45, "x"); m.box(f"eye_{a}", (7.6, 13.2, 6.58), (8.4, 13.8, 6.74), m.lit, True)
    m.done(4, {"ring": {"rotation": {"0.0": key([0, 0, 0]), "4.0": key([0, 0, 360])}}, "pane": pulse(4, 1.0, .985)}, [12, 152, 0])


def shock_n_awe(t):
    """A coil between two prongs, with sparks jumping across."""
    m = Part("shock_n_awe", t, 91); m.bone("root")
    m.cut("root", (3.0, 2.0, 5.0), (13.0, 4.4, 11.0), dark, .6, "x"); m.cut("root", (3.8, 4.3, 5.8), (12.2, 4.9, 10.2), gun, .3, "x"); m.box("root", (4.4, 2.9, 4.92), (11.6, 3.15, 5.04), m.lit, True); m.rod("root", (8, 8), 1.0, 4.8, 11.4, dark, n=5)
    for i in range(8): m.rod("root", (8, 8), 1.85 - .05 * i, 5.2 + i * .74, 5.66 + i * .74, m.own, n=6)
    m.globe("root", (8, 12.6, 8), 1.7, STEEL, 6, 26); m.rod("root", (8, 8), 1.78, 12.5, 12.68, m.lit, n=6, glow=True, ends=False)
    for s in (-1, 1): x = 8 + s * 4.2; m.cut("root", (x - .6, 4.6, 7.2), (x + .6, 10.6, 8.8), gun, .3); m.box("root", (x - .3, 10.4, 7.6), (x + .3, 12.4, 8.4), steel, turn=((x, 10.5, 8), [0, 0, -s * 22])); m.orb("root", (x + s * -.75, 12.7, 8), .5, m.lit, n=3, rows=3, glow=True)
    bones = {}
    for k, s in enumerate((-1, 1)):
        n = f"arc_{k}"; m.bone(n, "root", (8 + s * 2.4, 12.7, 8)); pts = [(8 + s * 1.5, 12.7), (8 + s * 2.1, 13.5), (8 + s * 2.5, 12.4), (8 + s * 3.4, 12.9)]
        for a, b in zip(pts, pts[1:]): m.line(n, a, b, .16, flat((232, 248, 255)))
        on, off = [1, 1, 1], [.001] * 3; times = [(0, off)] + [(round(q + .02 * f, 2), v) for q in ((.2, .7, 1.5) if k else (.45, 1.1, 1.65)) for f, v in ((0, off), (1, on), (4, [1, -1, 1]), (7, on), (9, off))] + [(2, off)]; bones[n] = {"scale": ease(times)}
    m.done(2, bones, facing(28, 14, 0))


def titanium_bones(t):
    """A thigh bone rebuilt in metal, with a thin rod of light down its length."""
    m = Part("titanium_bones", t, 92); m.bone("root")
    m.rod("root", (8, 8), 1.05, 3.6, 12.6, m.own, n=6); 
    for y, s in ((13.1, 1), (2.9, -1)):
        for x in (6.7, 9.4): m.globe("root", (x, y, 8), 1.75, m.colour, 5, 30)
        m.cut("root", (6.8, y - s * 2.4 - .5, 6.8), (9.2, y - s * 2.4 + .5, 9.2), dark, .5); m.rod("root", (y, 8), .55, 4.6, 11.4, dark, axis="x", n=4)
    for a in (0, 90, 180, 270): x, z = 8 + 1.55 * math.cos(math.radians(a)), 8 + 1.55 * math.sin(math.radians(a)); m.rod("root", (x, z), .2, 5.2, 10.8, steel, n=2, ends=False)
    for z in (6.88, 9.0): m.box("root", (7.88, 5.6, z), (8.12, 10.4, z + .12), m.lit, True)
    m.bone("collar", "root", (8, 8, 8)); m.rod("collar", (8, 8), 1.95, 7.5, 8.5, dark, n=6); m.rod("collar", (8, 8), 2.02, 7.9, 8.1, m.lit, n=6, glow=True, ends=False)
    m.done(3, {"collar": {"position": ease([(0, [0, -1.7, 0]), (1.5, [0, 1.7, 0], IN), (3, [0, -1.7, 0], IN)])}}, facing(24, 10, -42))


def dense_marrow(t):
    """A slice of bone with a glowing honeycomb inside, held by three steel clamps."""
    m = Part("dense_marrow", t, 93); m.bone("root"); bone = even((206, 210, 220))
    pipe(m, "root", 4.9, 1.5, 5.6, 10.4, bone, n=8); pipe(m, "root", 5.0, .3, 7.8, 8.2, even(BLACK), n=8); m.bone("core", "root", (8, 8, 8))
    def comb(x, y, w, h, r):
        u, v = (x + .5) / w * 2 - 1, (y + .5) / h * 2 - 1; gx, gy = u * 3.4, v * 3.4
        if math.hypot(u, v) > .98: return (0, 0, 0, 0)
        best = sorted(math.hypot(gx - (c + .5 * (q % 2)), gy - q * .866) for q in range(-5, 6) for c in range(-5, 6))[:2]; return tint(m.light, .22) if best[1] - best[0] < .22 else blend(m.light, (255, 255, 255), .5 * max(0, 1 - best[0] * 2.4))
    m.rod("core", (8, 8), 3.45, 6.4, 9.6, metal(tint(m.light, .25)), axis="z", n=8); m.box("core", (4.5, 4.5, 6.3), (11.5, 11.5, 9.7), comb, True, False, density=16, faces="north south")
    for a in (90, 210, 330): n = f"clamp_{a}"; m.bone(n, "root", (8, 8, 8), [0, 0, a - 90]); m.cut(n, (6.6, 11.6, 5.0), (9.4, 13.8, 11.0), m.own, .5, "x"); m.cut(n, (7.0, 10.6, 4.8), (9.0, 12.2, 5.8), dark, .25, "x"); m.box(n, (7.4, 13.72, 6.6), (8.6, 13.86, 9.4), m.lit, True)
    m.done(2.2, {"core": pulse(2.2, 1.03, .96)}, [14, 148, 0])


def ballistic_coprocessor(t):
    """A chip for the palm, with the path of a bouncing bullet lit up on it."""
    m = Part("ballistic_coprocessor", t, 94); m.bone("root")
    m.cut("root", (2.6, 2.6, 7.2), (13.4, 13.4, 8.6), dark, .9, "z"); m.cut("root", (3.8, 3.8, 6.7), (12.2, 12.2, 7.4), m.own, .6, "z"); m.cut("root", (4.5, 4.5, 6.45), (11.5, 11.5, 6.9), dark, .4, "z")
    for i in range(6):
        q = 3.9 + i * 1.64
        for a, b in (((q - .28, 1.5, 7.6), (q + .28, 2.7, 8.2)), ((q - .28, 13.3, 7.6), (q + .28, 14.5, 8.2)), ((1.5, q - .28, 7.6), (2.7, q + .28, 8.2)), ((13.3, q - .28, 7.6), (14.5, q + .28, 8.2))): m.box("root", a, b, gold)
    way = [(5.2, 9.6), (7.4, 5.4), (10.8, 10.6)]; [m.line("root", a, b, .22, m.lit, z=6.38) for a, b in zip(way, way[1:])]; m.box("root", (5.6, 4.9, 6.3), (9.2, 5.15, 6.5), soft)
    m.bone("round", "root", (5.2, 9.6, 6.2)); m.rod("round", (5.2, 9.6), .55, 5.95, 6.4, flat(WHITE), axis="z", n=4, glow=True); d = lambda p: [round(-(p[0] - 5.2), 3), round(p[1] - 9.6, 3), 0]
    m.done(1.6, {"round": {"position": ease([(0, d(way[0])), (.45, d(way[1])), (.95, d(way[2])), (1.3, d(way[2])), (1.31, d(way[0])), (1.6, d(way[0]))]), "scale": ease([(0, [1] * 3), (.95, [1] * 3), (1.2, [.01] * 3), (1.35, [.01] * 3), (1.6, [1] * 3)])}}, [14, 150, 0])


def smart_link(t):
    """A disc for the palm with a target finder on it, and three plugs for the wrist."""
    m = Part("smart_link", t, 95); m.bone("root"); z = "z"; at = (8, 9)
    m.rod("root", at, 5.0, 7.3, 8.7, dark, axis=z, n=8); m.rod("root", at, 4.6, 6.95, 9.0, m.own, axis=z, n=8); m.rod("root", at, 4.0, 6.75, 9.1, dark, axis=z, n=8); m.rod("root", at, .55, 6.4, 6.9, m.lit, axis=z, n=4, glow=True)
    m.bone("finder", "root", (8, 9, 6.6))
    for a in range(0, 360, 90): m.bone(f"arm_{a}", "finder", (8, 9, 6.6), [0, 0, a]); m.box(f"arm_{a}", (7.88, 10.6, 6.5), (8.12, 12.4, 6.72), m.lit, True)
    for a in range(45, 405, 90):
        for d in (-22, 0, 22): p, q = (math.radians(a + d - 11), math.radians(a + d + 11)); m.line("finder", (8 + 2.75 * math.cos(p), 9 + 2.75 * math.sin(p)), (8 + 2.75 * math.cos(q), 9 + 2.75 * math.sin(q)), .2, m.lit, z=6.62)
    for x, y in ((5.6, 1.6), (8, .8), (10.4, 1.6)): m.rod("root", (x, 8), .5, y + 1.0, 5.2, dark, n=4); m.rod("root", (x, 8), .68, y + .5, y + 1.4, soft, n=4); m.rod("root", (x, 8), .28, y - .4, y + .6, gold, n=2)
    m.done(3, {"finder": {"rotation": ease([(0, [0, 0, 0]), (1.1, [0, 0, 90], IN), (1.5, [0, 0, 90]), (2.6, [0, 0, 180], IN), (3, [0, 0, 180])]), "scale": ease([(0, [1, 1, 1]), (1.1, [1.22, 1.22, 1], IN), (1.35, [.92, .92, 1], BACK), (2.4, [1, 1, 1], IN), (3, [1, 1, 1])])}}, [14, 152, 0])


def wound(light):
    """Thread wound tightly on a reel."""
    return lambda x, y, w, h, r: blend(tint(light, .62), blend(light, (255, 255, 255), .5), abs(math.sin(math.pi * (x + .5) / 4)))
def monowire(t):
    """A reel of glowing thread with a sharp weight at its end."""
    m = Part("monowire", t, 96); m.bone("root"); x = "x"; at = (9.2, 8)
    m.bone("reel", "root", (8, 9.2, 8)); m.rod("reel", at, 2.5, 6.3, 9.7, wound(m.light), axis=x, n=8, glow=True, ends=False)
    for a, b in ((5.5, 6.4), (9.6, 10.5)): m.rod("reel", at, 3.8, a, b, m.own, axis=x, n=8); m.rod("reel", at, 2.9, a - .14, b + .14, dark, axis=x, n=8)
    for a in range(0, 360, 60): c, s = 2.1 * math.cos(math.radians(a)), 2.1 * math.sin(math.radians(a)); m.rod("reel", (9.2 + c, 8 + s), .3, 5.24, 10.76, m.lit, axis=x, n=2, glow=True)
    m.rod("root", at, .7, 4.0, 12.0, steel, axis=x, n=4); [m.cut("root", (q, 7.8, 6.8), (q + .9, 14.4, 9.2), gun, .4, "x") for q in (4.1, 11.0)]; m.cut("root", (4.1, 13.6, 6.6), (11.9, 14.8, 9.4), dark, .4, "x"); m.box("root", (5.4, 14.1, 6.5), (10.6, 14.3, 6.64), m.lit, True)
    parent, y = "root", 6.8; bones = {"reel": {"rotation": ease([(0, [0, 0, 0]), (1.6, [30, 0, 0], IN), (2.0, [330, 0, 0], OUT), (3, [360, 0, 0], IN)])}}
    for i in range(3): n = f"thread_{i}"; m.bone(n, parent, (8, y, 5.6)); m.box(n, (7.93, y - 1.9, 5.53), (8.07, y, 5.67), flat(blend(m.light, (255, 255, 255), .4)), True); bones[n] = {"rotation": path([(q, 7 * math.sin(q / 3 * math.tau - i * .9), 0, 6 * math.cos(q / 3 * math.tau - i * .9)) for q in (0, .75, 1.5, 2.25, 3)])}; parent, y = n, y - 1.9
    m.rod(parent, (8, 5.6), .42, y - .5, y + .2, dark, n=3); m.box(parent, (7.72, y - 1.7, 5.32), (8.28, y - .4, 5.88), steel, turn=((8, y - 1, 5.6), [0, 45, 0]))
    m.done(3, bones, facing(-36, 16, 0))


def ankles(m, t, dx=0, dy=0, k=1, item=False):
    """A brace for the foot: a cuff on two pistons over a sprung heel."""
    base, light, trim = TIERS[t]; own, lit = metal(blend(base, (104, 110, 128), .30)), flat(light); b, bone = placed(m, dx, dy, k); cut, rod = tools(m, b); bone("leg", None, (8, 20, 8)); bone("cuff", "leg", (8, 13, 8))
    if item: cut("leg", (6.0, 7.2, 3.0), (10.0, 8.6, 10.2), stipple(BLACK), .5, "x"); cut("leg", (6.4, 8.4, 4.0), (9.6, 9.0, 9.8), gun, .3, "x"); rod("leg", (8, 8), 1.5, 8.8, 15.2, fibre, ends=False)
    cut("leg", (5.55, 8.0, 5.4), (10.45, 9.3, 10.5), dark, .5); cut("leg", (5.48, 8.55, 5.32), (10.52, 8.72, 10.58), lit, .5, glow=True, edge=lit)
    cut("cuff", (5.5, 12.2, 5.5), (10.5, 13.9, 10.5), own, .55); cut("cuff", (5.6, 13.8, 5.6), (10.4, 14.4, 10.4), dark, .5); cut("cuff", (5.44, 12.9, 5.44), (10.56, 13.06, 10.56), lit, .55, glow=True, edge=lit)
    for s in (-1, 1):
        x = 8 + s * 2.72; rod("leg", (x, 8), .55, 9.0, 11.0, gun, n=4); rod("cuff", (x, 8), .32, 10.2, 12.6, steel, n=3, ends=False); lo, hi = sorted((8 + s * 2.3, 8 + s * 3.2)); rod("leg", (8.7, 8), .85, lo, hi, own, axis="x", n=5); rod("cuff", (13.0, 8), .75, lo, hi, dark, axis="x", n=5)
    rod("leg", (8, 10.9), .36, 8.4, 13.2, steel, n=3)
    for i in range(5): rod("leg", (8, 10.9), .82, 9.1 + i * .78, 9.5 + i * .78, own if i % 2 else dark, n=5)
    cut("leg", (6.9, 7.9, 10.2), (9.1, 9.0, 12.0), gun, .35, "x"); b("leg", (7.5, 8.3, 11.95), (8.5, 8.6, 12.08), lit, True)
def fortified_ankles(t):
    m = Part("fortified_ankles", t, 97); ankles(m, t, 0, -3.4, 1.15, True)
    m.done(2.4, {"cuff": {"position": ease([(0, [0, 0, 0]), (.9, [0, -1.5, 0], IN), (1.3, [0, -1.5, 0]), (1.42, [0, .5, 0], OUT), (1.8, [0, 0, 0], IN), (2.4, [0, 0, 0])])}}, facing(36, 14, 0))


def body(t):
    m = BodyModel("ankle_leg", 97); ankles(m, t); m.save(f"ankle_leg_{t + 1}")
    m = BodyModel("wire_arm", 96); base, light, trim = TIERS[t]; own, lit = metal(blend(base, (104, 110, 128), .30)), flat(light); cut, rod = tools(m, m.box); m.bone("arm", None, (9, 20, 8))
    cut("arm", (6.55, 10.6, 5.55), (11.45, 11.3, 10.45), dark, .55); cut("arm", (6.6, 13.4, 5.6), (11.4, 14.1, 10.4), dark, .55); cut("arm", (6.5, 10.9, 5.5), (11.5, 11.02, 10.5), lit, .55, glow=True, edge=lit); cut("arm", (8.2, 10.8, 5.3), (9.8, 14.0, 5.75), gun, .25, "z")
    m.bone("reel", "arm", (11.9, 12.4, 8)); rod("reel", (12.4, 8), 1.25, 11.6, 12.3, wound(light), axis="x", n=6, glow=True, ends=False); rod("reel", (12.4, 8), 1.7, 11.35, 11.65, own, axis="x", n=6); rod("reel", (12.4, 8), 1.7, 12.25, 12.5, own, axis="x", n=6); rod("reel", (12.4, 8), 1.0, 12.4, 12.62, dark, axis="x", n=6); m.box("reel", (12.55, 12.3, 7.1), (12.7, 12.5, 8.9), lit, True)
    cut("arm", (11.3, 9.7, 7.3), (12.2, 11.2, 8.7), gun, .25, "x"); m.box("arm", (11.6, 9.5, 7.86), (11.9, 9.8, 8.14), lit, True); m.save(f"wire_arm_{t + 1}")


def films():
    """See-through layers of moving light for a whole body. Dark means clear. They repeat without a seam."""
    n = 64; yy, xx = np.mgrid[0:n, 0:n]; wave = lambda a, b, p=0: np.sin((xx * a + yy * b) / n * 2 * np.pi + p)
    k = np.clip(np.abs(wave(1, 3) + .6 * wave(2, -5, 1)) ** 6, 0, 1) * .7 + .10 * (yy % 4 == 0) + .06; Image.fromarray(np.dstack([k * 120, k * 235, k * 255, np.full((n, n), 255)]).clip(0, 255).astype("uint8")).save(f"{ROOT}/textures/entity/shimmer.png")
    k = np.clip(1 - np.abs(wave(2, 1) + .8 * wave(-1, 3, 2) + .4 * wave(5, -4, 4)) * 1.5, 0, 1) ** 2 * .9 + .10; Image.fromarray(np.dstack([k * 255, k * 34, k * 30, np.full((n, n), 255)]).clip(0, 255).astype("uint8")).save(f"{ROOT}/textures/entity/fury.png")


def sounds():
    s = save_sound
    q = T(1.4); n = len(q); growl = np.tanh(3 * (tone(52 + 60 * np.exp(-q * 3)) + .5 * tone(78 + 40 * np.exp(-q * 2)))); s("implant/berserk_start", .8 * growl * np.exp(-q * 2.2) + .5 * sweep_noise(n, 300, 4200, .6, 121) * np.exp(-((q - .12) / .1) ** 2) + sum(.9 * after(q, a, 18) * np.sin(2 * np.pi * 56 * q) for a in (.02, .34, .56)), .9)
    q = T(.9); n = len(q); s("implant/berserk_end", .6 * np.exp(-q * 4) * np.tanh(2 * tone(150 * np.exp(-q * 1.8) + 34)) + .3 * low(noise(n, 122), 700) * 3 * np.sin(np.pi * q / .9) ** 2, .6)
    q = T(2.2); n = len(q); beat = sum(g * after(q, a, 15) * tone(np.full(n, 46.) + 60 * after(q, a, 40)) for a, g in ((.05, 1.0), (.27, .75), (.95, 1.0), (1.17, .75))); s("implant/second_heart", beat + .5 * after(q, .02, 9) * highpass(noise(n, 123)) * .8 + chime(q, .32, 523, 3, .16) + chime(q, .44, 784, 3, .16) + chime(q, .56, 1046, 3, .14), .95)
    q = T(1.1); n = len(q); s("implant/blood_pump", clicks(q, 124, (.0, 900, .8), (.42, 700, .5)) + .5 * sweep_noise(n, 2600, 500, .5, 125) * np.exp(-((q - .2) / .13) ** 2) + sum(.6 * after(q, a, 22) * np.sin(2 * np.pi * 62 * q) for a in (.45, .62, .85)), .7)
    q = T(.5); s("implant/heal_on_kill", chime(q, 0, 880, 9, .4) + chime(q, .07, 1318, 9, .4), .45)
    q = T(.6); n = len(q); s("implant/kerenzikov", .9 * sweep_noise(n, 5200, 500, .5, 126) * np.exp(-((q - .09) / .07) ** 2) + .5 * np.exp(-q * 9) * tone(90 + 700 * np.exp(-q * 14)), .75)
    q = T(.7); n = len(q); s("implant/adreno_trigger", clicks(q, 127, (.0, 1700, .6)) + .3 * highpass(noise(n, 128)) * np.exp(-((q - .08) / .05) ** 2) + sum(.7 * after(q, a, 20) * np.sin(2 * np.pi * 64 * q) for a in (.12, .26, .42)), .55)
    q = T(.9); n = len(q); u = q / .9; s("implant/camo_on", .35 * np.sin(np.pi * u) * tone(300 + 1500 * u ** 2) * (.6 + .4 * np.sin(q * 90)) + .4 * sweep_noise(n, 700, 6200, .5, 129) * np.sin(np.pi * u) ** 2, .55); s("implant/camo_off", .35 * np.sin(np.pi * u) * tone(1700 - 1400 * u) * (.6 + .4 * np.sin(q * 90)) + .35 * sweep_noise(n, 6200, 500, .5, 130) * np.sin(np.pi * u) ** 2, .5)
    q = T(.8); n = len(q); rnd = np.random.default_rng(131); x = np.zeros(n)
    for i in range(22): a = int(rnd.uniform(0, .42) * SR); L = int(rnd.uniform(.008, .04) * SR); x[a:a + L] += rnd.uniform(.4, 1) * np.sign(np.sin(2 * np.pi * rnd.uniform(90, 1500) * np.arange(L) / SR)) * np.linspace(1, .2, L)
    s("implant/shock", .6 * x * np.exp(-q * 3) + .7 * highpass(noise(n, 132)) * np.exp(-q * 16) + .5 * np.exp(-q * 8) * np.sign(tone(np.full(n, 100.))) * .6, .85)
    q = T(.45); n = len(q); s("implant/wire_swing", .8 * sweep_noise(n, 1200, 8200, .4, 133) * np.exp(-((q - .13) / .06) ** 2) + .18 * np.exp(-q * 7) * tone(2600 + 2200 * np.sin(np.pi * np.minimum(1, q / .3))), .6); s("implant/wire_hit", .9 * highpass(noise(n, 134)) * np.exp(-q * 55) + .4 * np.exp(-q * 16) * (tone(np.full(n, 3900.)) + .6 * tone(np.full(n, 5900.))) + .5 * np.exp(-q * 30) * np.sign(tone(np.full(n, 120.))) * .5, .7)
    q = T(.8); n = len(q); s("implant/high_jump", clicks(q, 135, (.0, 520, 1), (.03, 900, .6)) + .9 * np.exp(-q * 8) * tone(64 + 420 * (1 - np.exp(-q * 12))) + .5 * sweep_noise(n, 900, 4200, .5, 136) * np.exp(-((q - .12) / .09) ** 2), .8)


def effects():
    """Two more screen effects from the same shader. The values for time and glitches are filled in here too."""
    import make_implants
    for name in ("sandevistan_1", "sandevistan_2", "sandevistan_3", "sandevistan_calm", "glitch_1", "glitch_2", "glitch_3", "glitch_calm"):
        file = f"{ROOT}/post_effect/{name}.json"; d = json.load(open(file)); u = d["passes"][0]["uniforms"]["CyberConfig"]; u[:] = [v for v in u if v["name"] in ("Slow", "Glitch", "Calm")] + [{"name": k, "type": "float", "value": 0.0} for k in ("Rage", "Hide")]; dump(d, f"post_effect/{name}.json")
    for name, calm, rage, hide in (("berserk", 0, 1, 0), ("berserk_calm", 1, .6, 0), ("optical_camo", 1, 0, 1)):
        for v in u: v["value"] = float({"Calm": calm, "Rage": rage, "Hide": hide}.get(v["name"], 0))
        dump(d, f"post_effect/{name}.json")


ALL = [newton_module, berserk, second_heart, blood_pump, heal_on_kill, detoxifier, kerenzikov, adreno_trigger, subdermal_armor, optical_camo, shock_n_awe, titanium_bones, dense_marrow, ballistic_coprocessor, smart_link, monowire, fortified_ankles]
def main(only=None):
    for make in ALL:
        n = make.__name__
        if only and n not in only: continue
        for t in range(5): make(t); dump({"model": {"type": "minecraft:special", "base": f"chromeneon:item/{n}", "model": {"type": "geckolib:geckolib"}}}, f"items/{n}_{t + 1}.json")
    if not only:
        for t in range(5): body(t)
        films(); sounds(); effects()


if __name__ == "__main__": main(sys.argv[1:])
