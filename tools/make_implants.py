"""The implants in all five finishes, the medicine, the afterimage, and their sounds and screen effects."""
import math, random
import numpy as np
from make_assets import *
from make_machines import chrome, key, path, noise, highpass, chime

# Metal, light and trim of each tier: copper, iron, gold, diamond, netherite
TIERS = [((192, 106, 68), (255, 158, 84), (96, 196, 164)), ((190, 199, 214), (140, 214, 255), (84, 150, 214)), ((226, 172, 66), (255, 232, 96), (255, 246, 206)),
         ((62, 170, 180), (92, 255, 236), (220, 252, 255)), ((88, 78, 106), (222, 96, 255), (206, 158, 104))]
GRAPHITE, STEEL, CERAMIC = (38, 42, 56), (150, 159, 180), (232, 237, 245)


def plated(base, trim):
    """An armour plate: satin metal with a set-in panel, and a short accent mark on the larger ones."""
    m = panelled(base)
    def paint(x, y, w, h, r):
        if w >= 26 and h >= 22 and h - 11 <= y < h - 9 and 10 <= x < 10 + w // 4: return lift(trim, 1.1)
        return m(x, y, w, h, r)
    return paint
def spin(p, deg, c=(8, 8)):
    """Turns a point around the line that runs from front to back through c."""
    a = math.radians(deg); x, y = p[0] - c[0], p[1] - c[1]
    return (c[0] + x * math.cos(a) - y * math.sin(a), c[1] + x * math.sin(a) + y * math.cos(a), p[2])
def solid(m, bone, a, b, colour, deg=0, c=(8, 8), glow=False, faces="north south east west up down", density=None):
    """A box painted by where each pixel is in space, so a pattern runs on smoothly over many boxes."""
    def face(f):
        def paint(x, y, w, h, r):
            u, v = (x + .5) / w, (y + .5) / h; X = b[0] + (a[0] - b[0]) * u; Y = b[1] + (a[1] - b[1]) * v
            q = {"north": (X, Y, a[2]), "south": (a[0] + b[0] - X, Y, b[2]), "west": (a[0], Y, a[2] + (b[2] - a[2]) * u), "east": (b[0], Y, b[2] + (a[2] - b[2]) * u), "up": (X, b[1], b[2] + (a[2] - b[2]) * v), "down": (X, a[1], a[2] + (b[2] - a[2]) * v)}[f]
            return colour(spin(q, deg, c), r)
        return paint
    m.box(bone, a, b, None, glow, True, density, faces, only={f: face(f) for f in faces.split()}, turn=((c[0], c[1], 8), [0, 0, deg]) if deg else None)
def drum(m, bone, radius, z0, z1, colour, c=(8, 8), glow=False, ends="north south", n=6, density=None):
    """A round drum lying from front to back, with 2 times n sides: long boxes, each turned a bit further."""
    half = radius * math.tan(math.pi / 2 / n)
    for i in range(n): solid(m, bone, (c[0] - half, c[1] - radius, z0 - .008 * i), (c[0] + half, c[1] + radius, z1 + .008 * i), colour, i * 180 / n, c, glow, f"up down {ends}".strip(), density)
def pipe(m, bone, radius, wall, z0, z1, colour, c=(8, 8), glow=False, skip=(), n=6):
    """A hollow pipe with 2 times n wall plates around the middle."""
    half = radius * math.tan(math.pi / 2 / n)
    for i in range(2 * n):
        if i not in skip: solid(m, bone, (c[0] - half, c[1] + radius - wall, z0), (c[0] + half, c[1] + radius, z1), colour, i * 180 / n, c, glow, "north south up down")


def ball(m, bone, centre, radius, front, back, colour, n=8, step=13, density=8):
    """A round ball made of small flat tiles, each facing straight out. front and back are how far it reaches, in degrees from its middle."""
    rows = max(1, round((back - front) / step)); step = (back - front) / rows; half_long = radius * math.tan(math.radians(step / 2)) + .02
    for i in range(rows):
        lean = front + step * (i + .5); wide = radius * math.cos(math.radians(max(0, abs(lean) - step / 2))) * math.tan(math.pi / 2 / n) + .01
        for k in range(2 * n):
            turn = [-lean, 0, k * 180 / n]; mat = turned(turn)
            def paint(x, y, w, h, r): q = mat @ np.array([wide - 2 * wide * (x + .5) / w, radius, half_long - 2 * half_long * (y + .5) / h]); return colour(tuple(q + centre), r)
            m.box(bone, (centre[0] - wide, centre[1] + radius - .1, centre[2] - half_long), (centre[0] + wide, centre[1] + radius, centre[2] + half_long), paint, faces="up", density=density, turn=(centre, turn))


def around(p, c=(8, 8)): return math.degrees(math.atan2(p[1] - c[1], p[0] - c[0])) % 360
def ceramic(light):
    """The eyeball: glossy white, cooler towards the back, with one fine ring and thin glowing nerves running into the socket."""
    def colour(p, r):
        d = (p[2] + 2.2) / 5.6; c = blend(CERAMIC, (164, 176, 200), (d - .35) * 1.3); k = .86 + .24 * (p[1] - 4.5) / 7; a = around(p) % 45
        if abs(p[2] - .15) < .07: return tint(c, .55 * k)
        if p[2] > 1.0 and min(a, 45 - a) < 2.2 + .6 * math.sin(p[2] * 3): return blend(c, light, .85)
        return lift(c, k)
    return colour
def iris(light):
    """A dark rim, glowing fibres, a ring of fine marks, a second light ring around the pupil, and two reflections."""
    def paint(x, y, w, h, r):
        dx, dy = (x + .5) / w * 2 - 1, (y + .5) / h * 2 - 1; d = math.hypot(dx, dy); a = math.atan2(dy, dx); near = lambda at, wide: max(0, min(1, (wide - abs(d - at)) * w / 2.4 + .5))
        if d > 1: return (0, 0, 0, 0)
        c = tint(light, .34 + .42 * (1 - d) + .30 * (.5 + .5 * math.sin(a * 26 + 2.2 * math.sin(a * 7))) * band(d, .66, .16)); c = blend(c, tint(light, .16), near(.95, .05)); c = blend(c, light, near(.84, .018) * (1 if math.degrees(a) % 30 < 20 else .25))
        c = blend(c, blend(light, (255, 255, 255), .45), near(.44, .035)); c = blend(c, (4, 6, 12), max(0, min(1, (.36 - d) * w / 2.4 + .5)))
        c = blend(c, (255, 255, 255), max(0, min(1, (.17 - math.hypot(dx + .40, dy + .40)) * w / 3 + .5))); c = blend(c, (255, 255, 255), .55 * max(0, min(1, (.09 - math.hypot(dx - .44, dy - .38)) * w / 3 + .5))); return c + (255,)
    return paint
def shell(base, trim, front=6.6):
    """Satin metal by position: brighter on top with one long reflection, a bright lip, and two fine seams."""
    def colour(p, r):
        a = around(p); k = .80 + .30 * (p[1] - 4) / 8 + .26 * band(a, 62, 13) + .10 * band(a, 205, 16)
        if p[2] < front + .22: return lift(base, 1.45 * k)
        if abs(p[2] - 8.95) < .07 or abs(p[2] - 10.1) < .07: return tint(base, .42)
        if 9.15 < p[2] < 9.45: return lift(trim, k)
        return lift(base, k)
    return colour
def even(c, k=1): return lambda p, r: lift(c, k * (.86 + .26 * max(0, min(1, (p[1] - 4.5) / 7))))
def light_of(c): return lambda p, r: blend(c, (255, 255, 255), .22)


def kiroshi(t):
    """One eye, slid out of its opened shell on a dark core, with two nerve cables trailing behind."""
    base, light, trim = TIERS[t]; m = GeoModel("kiroshi", seed=31); m.bone("root"); hull = shell(base, trim); dark, lit = even(GRAPHITE), light_of(light)
    # The shell: a hollow cup, a stepped back and a plug
    pipe(m, "root", 3.75, .5, 6.6, 7.25, hull); pipe(m, "root", 3.58, .5, 7.25, 10.1, hull); pipe(m, "root", 3.05, .9, 10.1, 11.0, hull); drum(m, "root", 2.35, 10.9, 11.5, dark); drum(m, "root", 1.9, 11.4, 12.0, hull); drum(m, "root", 3.05, 9.7, 10.1, dark, ends="north")
    pipe(m, "root", 3.66, .2, 7.62, 7.8, lit, glow=True, skip=(0, 3, 6, 9))
    for i, deg in enumerate((45, 135, 225, 315)):                                                       # four guard petals that open around the rim
        x, y, _ = spin((8, 11.6, 0), deg); n = f"petal_{i}"; m.bone(n, "root", (x, y, 6.7)); solid(m, n, (6.9, 11.2, 5.2), (9.1, 11.58, 6.7), hull, deg); solid(m, n, (7.3, 11.15, 4.5), (8.7, 11.5, 5.2), hull, deg); solid(m, n, (7.75, 11.55, 4.8), (8.25, 11.66, 6.3), lit, deg, glow=True)
    for deg in (90, 270): solid(m, "root", (7.2, 11.4, 7.95), (8.8, 11.95, 9.75), even(base, .7), deg); solid(m, "root", (7.55, 11.9, 8.25), (8.45, 12.05, 8.6), lit, deg, glow=True)
    # The part that slides: core, struts and collar, and on it the eye, which looks around
    m.bone("slide", "root", (8, 8, 8)); drum(m, "slide", 1.25, 3.4, 9.9, dark, ends=""); drum(m, "slide", 1.42, 5.25, 5.5, lit, glow=True); drum(m, "slide", 1.42, 7.35, 7.6, lit, glow=True)
    for deg in (30, 120, 210, 300): solid(m, "slide", (7.75, 10.1, 3.6), (8.25, 10.6, 9.6), even(STEEL), deg); solid(m, "slide", (7.55, 9.95, 5.9), (8.45, 10.75, 6.4), dark, deg)
    drum(m, "slide", 2.95, 3.55, 4.15, dark); pipe(m, "slide", 3.1, .3, 3.7, 3.95, even(base, 1.05))
    m.bone("eye", "slide", (8, 8, 1.2)); ball(m, "eye", (8, 8, 1.2), 3.45, -54, 45, ceramic(light))
    drum(m, "eye", 2.24, -2.2, -1.2, even((58, 64, 84)), ends="north", n=8); drum(m, "eye", 2.6, 3.2, 3.7, even(GRAPHITE), ends="south", n=8)
    m.bone("iris", "eye", (8, 8, -2.29)); m.box("iris", (5.9, 5.9, -2.29), (10.1, 10.1, -2.29), iris(light), True, False, density=20, faces="north")
    # Two cables, each a chain of flat links that sways, ending in a split plug
    bones = {}
    for side, x, y, droop in (("a", 9.7, 9.2, 9), ("b", 6.4, 6.7, -5)):
        parent = "root"; z = 11.4
        for i, long in enumerate((1.7, 2.1, 2.1, 2.1)):
            n = f"cable_{side}{i}"; m.bone(n, parent, (x, y, z)); w = .82 - .05 * i
            drum(m, n, w * .82, z, z + long + .15, even(GRAPHITE, .95), (x, y), ends="", n=4); drum(m, n, w, z + long - .32, z + long + .08, even(STEEL, .8) if i % 2 else hull, (x, y), n=4)
            solid(m, n, (x - w * .22, y + w * .78, z + .25), (x + w * .22, y + w * .92, z + long - .4), lit if i % 2 else dark, glow=bool(i % 2))
            bones[n] = {"rotation": path([(q, droop * (.5 if i else 1) + 3 * math.sin(q / 6 * math.tau - i * .9), (2.5 if side == "a" else -2.5) + 2.5 * math.cos(q / 6 * math.tau - i * .7 + (side == "b")), 0) for q in (0, 1, 2, 3, 4, 5, 6)])}
            parent = n; z += long
        for s in (-1, 1): drum(m, parent, .24, z, z + 1.0 + .3 * s, dark, (x + s * .34, y), n=2); m.box(parent, (x + s * .34 - .1, y - .1, z + .9 + .3 * s), (x + s * .34 + .1, y + .1, z + 1.5 + .3 * s), metal(GOLD))
    glance = [(0, 0, 0, 0), (1.5, 0, 0, 0), (1.62, -7, 15, 0), (2.5, -7, 15, 0), (2.64, 6, -13, 0), (3.6, 6, -13, 0), (3.8, 0, 0, 0), (6, 0, 0, 0)]
    ease = lambda keys: {f"{q:.2f}": key(v, *e) for q, v, *e in keys}; shut, out = [0, 0, 2.3], [0, 0, 0]
    bones |= {"slide": {"position": ease([(0, out), (4.4, out), (4.75, shut, "easeInOutSine"), (5.05, shut), (5.5, out, "easeOutBack"), (6, out)])}, "eye": {"rotation": path(glance)},
              "iris": {"scale": ease([(0, [1, 1, 1]), (1.6, [1, 1, 1]), (1.75, [.74, .74, 1], "easeOutSine"), (2.6, [.8, .8, 1]), (2.75, [1.1, 1.1, 1], "easeOutBack"), (3.8, [1, 1, 1], "easeInOutSine"), (6, [1, 1, 1])])}}
    for i, deg in enumerate((45, 135, 225, 315)):
        d = math.radians(deg); wide, closed = [34 * math.cos(d), 34 * math.sin(d), 0], [-4 * math.cos(d), -4 * math.sin(d), 0]
        bones[f"petal_{i}"] = {"rotation": ease([(0, wide), (4.45, wide), (4.8, closed, "easeInOutSine"), (5.05, closed), (5.4, wide, "easeOutBack"), (6, wide)])}
    m.save({"idle": {"loop": True, "animation_length": 6, "bones": bones}}, {
        "gui": {"rotation": [20, 146, 0], "translation": [-.2, -1.2, 0], "scale": [.96, .96, .96]}, "ground": {"translation": [0, 2, 0], "scale": [.5, .5, .5]}, "fixed": {"rotation": [0, 135, 0], "scale": [.8, .8, .8]}, **hands(.34, [-24, 132, 0], [-1, 4.6, -2])}, f"kiroshi_{t + 1}")


def sandevistan(t):
    """A slim spine: a long neck with a ball joint, five vertebrae with light blocks between them, and a thin tail."""
    base, light, trim = TIERS[t]; m = GeoModel("sandevistan", seed=37); body, dark, mid, edge, lit = plated(base, trim), metal(GRAPHITE), metal(MID), polished(STEEL), flat(light); bones = {}; rod = lambda bone, at, *a, **k: rounded(m.box, bone, at, *a, **k); cut = lambda *a, **k: bevelled(m.box, *a, **k)
    m.bone("root", None, (8, 15, 8)); b = lambda *a, **k: m.box("root", *a, **k)
    # Neck: a rod with rings, a light seam, and the joint that plugs in under the skull
    rod("root", (8, 8.1), .72, 12.2, 19.0, mid); b((7.8, 12.7, 7.28), (8.2, 18.5, 7.42), lit, True)
    for y in (13.4, 15.3, 17.2): rod("root", (8, 8.1), .98, y, y + .42, edge)
    cut("root", (6.75, 11.35, 6.95), (9.25, 12.45, 9.25), body, .45); rod("root", (8, 8.1), .95, 19.0, 19.4, edge)
    for y, r in ((19.3, 1.12), (19.5, 1.42), (19.85, 1.5), (20.2, 1.38), (20.5, 1.0)): rod("root", (8, 8.1), r, y, y + .36, metal(base))
    b((7.45, 19.75, 6.52), (8.55, 20.15, 6.62), lit, True)
    for s in (-1, 1): rod("root", (20.02, 8.1), .42, 8 + s * 1.62 - .22, 8 + s * 1.62 + .22, dark, axis="x"); rod("root", (8 + s * .5, 8.1), .17, 20.8, 21.9, metal(GOLD), n=2)
    # Vertebrae hang from each other, so a wave can run down the whole spine
    parent, y = "root", 11.4; swing = lambda i, amp=2.6: path([(q, amp * math.sin(q / 4 * math.tau - i * .75) + (3, 1, -2, -3, -1, 1, 2)[i], 0, amp * .8 * math.cos(q / 4 * math.tau - i * .75)) for q in (0, 1, 2, 3, 4)])
    def pulse(i): a = i * .16; lo, hi = [.82, .9, .9], [1.22, 1.06, 1.18]; return {"scale": {"0.0": key(lo), **{f"{o + a + d:.2f}": key(v, *e) for o in (0, 2) for d, v, e in ((.2, lo, ()), (.35, hi, ("easeOutSine",)), (1.1, lo, ("easeInOutSine",)))}, "4.0": key(lo)}}
    for i in range(5):
        v, led = f"bone_{i}", f"led_{i}"; w = (1.75, 2.0, 2.1, 1.95, 1.7)[i]; m.bone(v, parent, (8, y, 8.1)); q = lambda *a, **k: m.box(v, *a, **k)
        rod(v, (8, 8.15), .5, y - 1.2, y + .1, dark, n=3); m.bone(led, v, (8, y - .55, 7.9)); cut(led, (7.0, y - 1.0, 6.98), (9.0, y - .12, 8.9), lit, .4, glow=True, edge=lit)                 # the light block above this vertebra
        for s in (-1, 1): rod(v, (8 + s * 1.22, 7.5), .15, y - 1.2, y + .1, edge, n=2, ends=False)                                                                     # thin rods beside it
        top, low = y - 1.1, y - 2.75
        cut(v, (8 - w * .82, low, 6.85), (8 + w * .82, top, 9.3), body, .5); cut(v, (8 - w * .46, low + .28, 6.5), (8 + w * .46, top - .28, 7.0), dark, .2, "z"); q((8 - w * .28, low + .68, 6.4), (8 + w * .28, top - .68, 6.52), flat(trim))
        for s in (-1, 1):                                                                                                                                              # side nubs on short arms
            x = 8 + s * (w + .72); rod(v, (low + .82, 8), .24, *sorted((8 + s * w * .7, x)), edge, axis="x", n=2, ends=False); cut(v, (x - .46, low + .16, 7.4), (x + .46, low + 1.48, 8.6), metal(base), .28); q((x - .14, low + .5, 7.3), (x + .14, low + 1.14, 7.42), lit, True)
        m.box(v, (7.72, low - .5, 9.1), (8.28, top - .2, 10.7), polished(STEEL), turn=((8, top - .3, 9.2), [-24, 0, 0]))                                                # a fin at the back
        bones[v] = {"rotation": swing(i)}; bones[led] = pulse(i); parent, y = v, low
    for i, (long, r) in enumerate(((2.0, .75), (2.4, .45))):                                                                                                              # the tail gets thinner
        n = f"tail_{i}"; m.bone(n, parent, (8, y, 8.1)); rod(n, (8, 8.1), r, y - long, y, mid if i else dark); rod(n, (8, 8.1), r + .16, y - long - .1, y - long + .36, metal(base)); rod(n, (8, 8.1), r + .1, y - long * .55, y - long * .55 + .16, edge)
        if i: rod(n, (8, 8.1), .2, y - long - .9, y - long, lit, n=2, glow=True)
        bones[n] = {"rotation": swing(5 + i, 4)}; parent, y = n, y - long
    m.save({"idle": {"loop": True, "animation_length": 4, "bones": bones}}, {
        "gui": {"rotation": [0, 200, -45], "translation": [-.75, .85, 0], "scale": [.74, .74, .74]}, "ground": {"translation": [0, 2, 0], "scale": [.45, .45, .45]}, "fixed": {"rotation": [0, 180, 0], "scale": [.62, .62, .62]}, **hands(.3, [0, 172, 16], [-.5, 4.6, -2])}, f"sandevistan_{t + 1}")


def neuroblocker():
    """An inhaler: a smooth white body, a graphite collar, and a glass vial of green light."""
    m = GeoModel("neuroblocker", seed=41); m.bone("root"); b = lambda *a, **k: m.box("root", *a, **k); GREEN = (96, 255, 150); cut = lambda *a, **k: bevelled(m.box, "root", *a, **k); rod = lambda bone, *a, **k: rounded(m.box, bone, *a, **k)
    cut((5.5, 1.4, 6.1), (10.5, 9.2, 9.9), panelled(CERAMIC, 5), .8); cut((5.4, 2.4, 6.0), (10.6, 2.9, 10.0), flat(MAGENTA), .8, glow=True, edge=flat(MAGENTA)); cut((5.25, 8.3, 5.85), (10.75, 9.8, 10.15), metal(GRAPHITE), .85)
    cut((6.5, 4.3, 5.9), (9.5, 7.3, 6.3), matte((20, 24, 36)), .35, "z"); b((6.95, 5.6, 5.82), (9.05, 6.0, 5.9), flat(GREEN), True); b((7.8, 4.75, 5.82), (8.2, 6.85, 5.9), flat(GREEN), True)      # a small display with a cross
    cut((6.4, .6, 2.8), (9.6, 3.5, 6.4), metal(GRAPHITE), .5, "z"); cut((6.75, .95, 1.6), (9.25, 3.15, 2.9), metal(CERAMIC), .45, "z"); b((7.3, 1.45, 1.5), (8.7, 2.65, 1.62), matte((12, 14, 22)))                       # mouthpiece
    m.bone("vial", "root", (8, 9.8, 8)); glass = lambda x, y, w, h, r: blend((52, 92, 96), blend(GREEN, (255, 255, 255), .35 * band(x / w, .3, .2)), (y / h - .16) * 14)
    rod("vial", (8, 8), 1.55, 9, 14, glass, glow=True, n=6, ends=False); rod("vial", (8, 8), 1.75, 13.7, 14.6, metal(GOLD), n=6); rod("vial", (8, 8), .85, 14.6, 15.2, polished(STEEL)); rod("vial", (8, 8), 1.7, 9.6, 9.95, polished(STEEL), n=6)
    for x in (6.32, 9.4): m.box("vial", (x, 9.8, 7.8), (x + .28, 13.8, 8.2), polished(STEEL))
    m.bone("bubble", "vial"); m.box("bubble", (7.3, 10, 6.38), (7.7, 10.4, 6.5), flat(WHITE), True); m.box("bubble", (8.4, 10.9, 6.38), (8.7, 11.2, 6.5), flat(WHITE), True)
    rise = {"position": {"0.0": key([0, 0, 0]), "2.4": key([0, 2.4, 0], "easeInOutSine"), "2.41": key([0, 0, 0])}}
    m.save({"idle": {"loop": True, "animation_length": 2.41, "bones": {"bubble": rise}},
            "use": {"animation_length": 1.5, "bones": {"vial": {"position": {"0.0": key([0, 0, 0]), "0.25": key([0, .7, 0], "easeOutSine"), "0.5": key([0, -3.2, 0], "easeInBack"), "1.2": key([0, -3.2, 0]), "1.45": key([0, 0, 0], "easeOutBack")},
                    "rotation": {"0.0": key([0, 0, 0]), "0.5": key([0, 90, 0], "easeInOutSine"), "1.5": key([0, 180, 0], "easeInOutSine")}}, "root": {"rotation": path([(0, 0, 0, 0), (.5, -6, 0, 0), (.62, 5, 0, 0), (1.2, 0, 0, 2), (1.5, 0, 0, 0)])}}}}, {
        "gui": {"rotation": [14, 212, 0], "translation": [0, 0, 0], "scale": [1.02, 1.02, 1.02]}, "ground": {"translation": [0, 2, 0], "scale": [.5, .5, .5]}, "fixed": {"rotation": [0, 180, 0], "scale": [.95, .95, .95]},
        **{k: {**v, "rotation": [0, 195, 0]} if k.startswith("first") else v for k, v in hands(.45).items()}})

def hands(size, turn=(4, 168, 0), move=(1.2, 1.8, -1)):
    return {**{f"firstperson_{s}hand": {"rotation": list(turn), "translation": list(move), "scale": [size] * 3} for s in ("right", "left")},
            **{f"thirdperson_{s}hand": {"rotation": [10, 0, 0], "translation": [0, 3, 1], "scale": [size] * 3} for s in ("right", "left")}}


def afterimage():
    """A pale figure made of light: bright at the edges of each face, see-through in the middle. The game tints it."""
    im = Image.new("RGBA", (64, 64)); px = im.load()
    for u, v, w, h, d in ((0, 0, 8, 8, 8), (16, 16, 8, 12, 4), (40, 16, 4, 12, 4), (32, 48, 4, 12, 4), (0, 16, 4, 12, 4), (16, 48, 4, 12, 4)):
        for fx, fy, fw, fh in ((u + d, v, w, d), (u + d + w, v, w, d), (u, v + d, d, h), (u + d, v + d, w, h), (u + d + w, v + d, d, h), (u + 2 * d + w, v + d, w, h)):
            for y in range(fh):
                for x in range(fw):
                    edge = min(x, y, fw - 1 - x, fh - 1 - y); px[fx + x, fy + y] = (255, 255, 255, 235 if edge == 0 else 150 if (y % 3) else 175)
    im.save(f"{ROOT}/textures/entity/afterimage.png")


def sounds():
    t = lambda s: np.arange(int(SR * s)) / SR
    q = t(1.9); n = len(q); x = np.zeros(n)                                                # time slams to a crawl
    x += .9 * np.exp(-q * 2.1) * tone(34 + 190 * np.exp(-q * 6)); x += .55 * sweep_noise(n, 6800, 120, .5, 11) * np.exp(-q * 2.4)
    for f, g in ((622, .2), (932, .14), (1397, .1)): x += g * np.exp(-q * 2.6) * tone(f * (.25 + .75 * np.exp(-q * 2.8)))
    x[:int(SR * .05)] += .8 * highpass(noise(int(SR * .05), 2)) * np.linspace(1, 0, int(SR * .05)); k = int(SR * .19); x[k:] += .3 * x[:-k]; save_sound("implant/sandevistan_start", x, .95)
    q = t(.9); n = len(q); u = q / .9; x = .5 * u * tone(60 + 900 * u ** 3) * (q < .62) + .5 * sweep_noise(n, 200, 5200, .6, 12)[::1] * u ** 2 * (q < .62)   # and snaps back
    h = np.maximum(0, q - .62); x += (q >= .62) * np.exp(-h * 14) * (.9 * tone(np.full(n, 110.)) + .4 * noise(n, 3)); save_sound("implant/sandevistan_end", x, .8)
    q = t(.55); x = chime(q, 0, 988, 11, .4) + chime(q, .09, 1480, 9, .5) + chime(q, .18, 1976, 8, .35); save_sound("implant/ready", x, .6)
    q = t(.5); n = len(q); x = .4 * np.exp(-q * 7) * tone(300 + 2400 * (1 - np.exp(-q * 9))) + .15 * highpass(noise(n, 4)) * np.exp(-q * 22); save_sound("implant/optics_on", x, .55)
    x = .4 * np.exp(-q * 8) * tone(240 + 2000 * np.exp(-q * 9)) + .15 * highpass(noise(n, 5)) * np.exp(-q * 26); save_sound("implant/optics_off", x, .5)
    def surgery(rising, seed):                                                              # drill, servo and a click home
        q = t(1.7); n = len(q); on = np.clip(np.minimum(q / .12, (1.15 - q) / .2), 0, 1); f = 420 + (260 if rising else -200) * q + 40 * np.sin(q * 60)
        x = on * (.22 * np.sign(tone(f)) + .2 * tone(f * 2.02) + .16 * highpass(noise(n, seed))); h = np.maximum(0, q - 1.18); x += (q >= 1.18) * (np.exp(-h * 30) * .9 * noise(n, seed + 1) * .5 + np.exp(-h * 12) * .8 * tone(np.full(n, 150.)))
        return x + (chime(q, 1.3, 1318, 8, .3) if rising else chime(q, 1.3, 660, 8, .3))
    save_sound("implant/fit", surgery(True, 6), .75); save_sound("implant/remove", surgery(False, 8), .7)
    q = t(1.5); n = len(q); x = np.zeros(n); h = np.maximum(0, q - .5); x += (q >= .5) * .6 * highpass(noise(n, 9), .7) * np.exp(-h * 3.2) + (q >= .5) * .25 * tone(np.full(n, 70.)) * np.exp(-h * 6)       # click, hiss, calm chord
    x += np.exp(-q * 60) * .6 * noise(n, 10) + (chime(q, .85, 523, 4, .16) + chime(q, .95, 784, 4, .14)); save_sound("item/neuroblocker_use", x, .7)
    q = t(3.0); n = len(q); x = .7 * np.exp(-q * .9) * np.tanh(3 * tone(46 + 14 * np.sin(q * 3))) * .5; rng = np.random.default_rng(13)                    # your mind breaking
    for i in range(26): s = int(rng.uniform(0, 2.3) * SR); L = int(rng.uniform(.02, .11) * SR); x[s:s + L] += rng.uniform(.2, .55) * np.sign(np.sin(2 * np.pi * rng.uniform(90, 2600) * np.arange(L) / SR))
    x += .35 * np.exp(-q * 1.3) * tone(1400 * np.exp(-q * 1.1) + 60); save_sound("implant/psychosis", x, .9)
    q = t(.6); n = len(q); x = np.zeros(n)
    for i in range(9): s = int(rng.uniform(0, .48) * SR); L = int(rng.uniform(.015, .07) * SR); x[s:s + L] += rng.uniform(.3, .6) * np.sign(np.sin(2 * np.pi * rng.uniform(120, 1900) * np.arange(L) / SR)) + .2 * rng.normal(size=L)
    save_sound("implant/glitch", x, .55)


def effects():
    """Screen effects. Every file uses the same shader with different strengths."""
    def effect(name, slow=0, glitch=0, calm=0):
        dump({"targets": {"swap": {}}, "passes": [
            {"vertex_shader": "minecraft:core/screentriangle", "fragment_shader": "chromeneon:post/cyber", "inputs": [{"sampler_name": "In", "target": "minecraft:main", "bilinear": True}], "output": "swap",
             "uniforms": {"CyberConfig": [{"name": n, "type": "float", "value": float(v)} for n, v in (("Slow", slow), ("Glitch", glitch), ("Calm", calm))]}},
            {"vertex_shader": "minecraft:core/screentriangle", "fragment_shader": "minecraft:post/blit", "inputs": [{"sampler_name": "In", "target": "swap"}], "output": "minecraft:main",
             "uniforms": {"BlitConfig": [{"name": "ColorModulate", "type": "vec4", "value": [1.0, 1.0, 1.0, 1.0]}]}}]}, f"post_effect/{name}.json")
    for i, s in enumerate((.35, .7, 1)): effect(f"sandevistan_{i + 1}", slow=s)
    effect("sandevistan_calm", slow=.6, calm=1); effect("glitch_calm", glitch=.6, calm=1)
    for i, s in enumerate((.35, .65, 1)): effect(f"glitch_{i + 1}", glitch=s)


def main():
    for t in range(5): kiroshi(t); sandevistan(t)
    neuroblocker(); afterimage(); sounds(); effects()
    special = lambda model: {"model": {"type": "minecraft:special", "base": f"chromeneon:item/{model}", "model": {"type": "geckolib:geckolib"}}}
    for t in range(1, 6):
        for n in ("kiroshi", "sandevistan"): dump(special(n), f"items/{n}_{t}.json")
    dump(special("neuroblocker"), "items/neuroblocker.json")
