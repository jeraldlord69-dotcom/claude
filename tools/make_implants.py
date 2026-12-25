"""The implants in all five finishes, the medicine, the afterimage, and their sounds and screen effects."""
import math, random
import numpy as np
from make_assets import *
from make_machines import chrome, key, path, noise, highpass, chime

# Metal, light and trim of each tier: copper, iron, gold, diamond, netherite
TIERS = [((186, 104, 66), (255, 158, 84), (74, 160, 132)), ((176, 184, 198), (140, 214, 255), (96, 104, 122)), ((222, 172, 62), (255, 236, 96), (150, 96, 34)),
         ((66, 168, 176), (92, 255, 236), (214, 250, 255)), ((66, 56, 72), (222, 96, 255), (150, 112, 74))]


def plated(base, trim):
    """Metal with a bright top edge, a dark bottom edge and thin trim lines."""
    m = metal(base)
    def paint(x, y, w, h, r):
        c = m(x, y, w, h, r)
        if y == 0: return tint(c, 1.35)
        if y == h - 1: return tint(c, .6)
        return tint(trim, r.uniform(.9, 1.1)) if h > 6 and y == h // 2 and 1 < x < w - 2 else c
    return paint
def spin(p, deg, c=(8, 8)):
    """Turns a point around the line that runs from front to back through c."""
    a = math.radians(deg); x, y = p[0] - c[0], p[1] - c[1]
    return (c[0] + x * math.cos(a) - y * math.sin(a), c[1] + x * math.sin(a) + y * math.cos(a), p[2])
def solid(m, bone, a, b, colour, deg=0, c=(8, 8), glow=False, faces="north south east west up down"):
    """A box painted by where each pixel is in space, so a pattern runs on smoothly over many boxes."""
    def face(f):
        def paint(x, y, w, h, r):
            u, v = (x + .5) / w, (y + .5) / h; X = b[0] + (a[0] - b[0]) * u; Y = b[1] + (a[1] - b[1]) * v
            q = {"north": (X, Y, a[2]), "south": (a[0] + b[0] - X, Y, b[2]), "west": (a[0], Y, a[2] + (b[2] - a[2]) * u), "east": (b[0], Y, b[2] + (a[2] - b[2]) * u), "up": (X, b[1], b[2] + (a[2] - b[2]) * v), "down": (X, a[1], a[2] + (b[2] - a[2]) * v)}[f]
            return colour(spin(q, deg, c), r)
        return paint
    m.box(bone, a, b, None, glow, True, faces=faces, only={f: face(f) for f in faces.split()}, turn=((c[0], c[1], 8), [0, 0, deg]) if deg else None)
def drum(m, bone, radius, z0, z1, colour, c=(8, 8), glow=False, ends="north south"):
    """A solid eight-sided drum lying from front to back: four long boxes, each turned a bit further."""
    half = radius * math.tan(math.pi / 8)
    for i in range(4): solid(m, bone, (c[0] - half, c[1] - radius, z0 - .012 * i), (c[0] + half, c[1] + radius, z1 + .012 * i), colour, i * 45, c, glow, f"up down {ends}".strip())
def pipe(m, bone, radius, wall, z0, z1, colour, c=(8, 8), glow=False, skip=()):
    """A hollow eight-sided pipe: eight wall plates around the middle."""
    half = radius * math.tan(math.pi / 8)
    for i in range(8):
        if i not in skip: solid(m, bone, (c[0] - half, c[1] + radius - wall, z0), (c[0] + half, c[1] + radius, z1), colour, i * 45, c, glow)


def flesh(p, r):
    """The eyeball: white in front, warmer and bloodshot towards the back."""
    d = (p[2] + 1.2) / 5.4; a = math.atan2(p[1] - 8, p[0] - 8); vein = abs(math.sin(a * 5 + math.sin(p[2] * 2.1) * 1.1)) < .16 + .1 * d and d > .24
    back = max(0, min(1, (d - .3) * 1.7)); c = tuple(int(u + (v - u) * back) for u, v in zip((240, 240, 236), (206, 122, 96)))
    return tint((190, 66, 62) if vein and r.random() < .62 else c, r.uniform(.93, 1.05) * (1.06 if p[1] > 9 else .84 if p[1] < 5.6 else .96))
def iris(light):
    """A dark rim, glowing fibres, a second light ring around the pupil, and two reflections."""
    def paint(x, y, w, h, r):
        dx, dy = (x + .5) / w * 2 - 1, (y + .5) / h * 2 - 1; d = math.hypot(dx, dy); a = math.atan2(dy, dx)
        if d > 1: return (0, 0, 0, 0)
        if math.hypot(dx + .42, dy + .42) < .2: return WHITE + (255,)
        if math.hypot(dx - .44, dy - .36) < .13: return tint(light, 1.6) + (255,)
        if d < .3: return (6, 8, 14, 255)
        if d < .46: return tint(light, 1.35) + (255,)
        if d > .86: return tint(light, .3) + (255,)
        return tint(light, .98 if math.sin(a * 11) > .1 else .55) + (255,)
    return paint
def armour(base, trim):
    """Shell metal by position: a bright rim, dark seams, a trim band and scuffs, darker underneath."""
    def colour(p, r):
        k = r.uniform(.93, 1.06) * (1.16 if p[1] > 9.6 else .66 if p[1] < 6 else .94); a = (math.degrees(math.atan2(p[1] - 8, p[0] - 8)) + 360) % 90
        if p[2] < 7.0: return tint(base, 1.42 * k)
        if 8.9 < p[2] < 9.2 or (abs(a - 45) < 4 and p[2] > 7.6): return tint(base, .42)
        if 10.4 < p[2] < 10.8: return tint(trim, k * 1.1)
        return tint(base, k * (1.35 if r.random() < .03 else 1))
    return colour
def rubber(p, r): return tint((40, 46, 74), r.uniform(.8, 1.1) * (1.5 if p[1] % 1.1 > .85 else 1))


def kiroshi(t):
    """One eye, slid out of its opened shell on a dark core, with two nerve cables trailing behind."""
    base, light, trim = TIERS[t]; m = GeoModel("kiroshi", seed=31); m.bone("root"); shell = armour(base, trim); steel, dark = metal(EDGE), lambda p, r: tint((30, 33, 46), r.uniform(.8, 1.15)); lit = lambda p, r: tint(light, r.uniform(.94, 1.08))
    # The shell: a hollow cup, a stepped back and a plug
    pipe(m, "root", 3.75, .55, 6.6, 7.2, shell); pipe(m, "root", 3.6, .5, 7.2, 10.1, shell); pipe(m, "root", 3.05, .9, 10.1, 11.2, shell); drum(m, "root", 2.2, 10.7, 11.9, shell); drum(m, "root", 3.05, 9.7, 10.1, dark, ends="north")
    pipe(m, "root", 3.86, .2, 7.35, 7.6, lit, glow=True, skip=(1, 3, 5, 7))
    for i, deg in enumerate((45, 135, 225, 315)):                                                       # four guard petals that open around the rim
        x, y, _ = spin((8, 11.6, 0), deg); n = f"petal_{i}"; m.bone(n, "root", (x, y, 6.7)); solid(m, n, (7.0, 11.15, 5.0), (9.0, 11.6, 6.7), shell, deg); solid(m, n, (7.45, 11.1, 4.4), (8.55, 11.5, 5.0), lambda p, r: tint(trim, r.uniform(.9, 1.1)), deg)
    for deg in (90, 270): solid(m, "root", (7.1, 11.4, 7.9), (8.9, 12.1, 9.7), lambda p, r: tint(base, .6 * r.uniform(.9, 1.1)), deg); solid(m, "root", (7.5, 11.9, 8.3), (8.5, 12.25, 8.7), lit, deg, glow=True)
    # The part that slides: core, struts and collar, and on it the eye, which looks around
    m.bone("slide", "root", (8, 8, 8)); drum(m, "slide", 1.25, 3.4, 9.9, dark, ends=""); drum(m, "slide", 1.45, 5.2, 5.6, lit, glow=True); drum(m, "slide", 1.45, 7.3, 7.7, lit, glow=True)
    for deg in (22, 112, 202, 292): solid(m, "slide", (7.7, 10.1, 3.6), (8.3, 10.7, 9.6), lambda p, r: tint((112, 120, 142), r.uniform(.8, 1.2)), deg); solid(m, "slide", (7.5, 9.9, 5.9), (8.5, 10.9, 6.5), dark, deg)
    pipe(m, "slide", 3.05, 1.2, 3.5, 4.2, dark); drum(m, "slide", 2.7, 3.2, 3.6, lambda p, r: tint(base, .5 * r.uniform(.9, 1.1)))
    m.bone("eye", "slide", (8, 8, 1.2)); R = 3.45; cut = [-3.2, -2.75, -2.1, -1.2, .1, 1.3, 2.1]
    for z0, z1 in zip(cut, cut[1:]): drum(m, "eye", math.sqrt(R * R - (min(abs(z0), abs(z1)) if z0 * z1 > 0 else 0) ** 2 * .94), 1.2 + z0, 1.2 + z1, flesh)
    for deg, long in ((0, .9), (45, .5), (90, 1.1), (180, .7), (225, 1.2), (315, .8)): solid(m, "eye", (7.2, 10.2, 3.1), (8.8, 11.0, 3.2 + long), lambda p, r: tint((172, 74, 62), r.uniform(.8, 1.15)), deg)      # torn edge at the back
    drum(m, "eye", 2.15, -2.16, -1.9, lambda p, r: (26, 22, 32), ends="north")
    m.bone("iris", "eye", (8, 8, -2.26)); m.box("iris", (5.95, 5.95, -2.26), (10.05, 10.05, -2.26), iris(light), True, False, density=5, faces="north")
    # Two cables, each a chain of flat links that sways, ending in a split plug
    bones = {}
    for side, x, y, droop in (("a", 9.7, 9.2, 9), ("b", 6.4, 6.7, -5)):
        parent = "root"; z = 11.4
        for i, long in enumerate((1.7, 2.1, 2.1, 2.1)):
            n = f"cable_{side}{i}"; m.bone(n, parent, (x, y, z)); w = 1.05 if i == 0 else .85 - .05 * i
            solid(m, n, (x - w, y - .5, z), (x + w, y + .5, z + long + .15), rubber); solid(m, n, (x - w * .3, y + .5, z + .3), (x + w * .3, y + .62, z + long - .2), lit if i % 2 else dark, glow=bool(i % 2))
            solid(m, n, (x - w - .14, y - .62, z + long - .3), (x + w + .14, y + .62, z + long + .1), lambda p, r: tint((86, 94, 122), r.uniform(.85, 1.15)))
            bones[n] = {"rotation": path([(q, droop * (.5 if i else 1) + 3 * math.sin(q / 6 * math.tau - i * .9), (2.5 if side == "a" else -2.5) + 2.5 * math.cos(q / 6 * math.tau - i * .7 + (side == "b")), 0) for q in (0, 1, 2, 3, 4, 5, 6)])}
            parent = n; z += long
        for s in (-1, 1): solid(m, parent, (x + s * .5 - .22, y - .35, z), (x + s * .5 + .22, y + .35, z + 1.0 + .3 * s), rubber); m.box(parent, (x + s * .5 - .1, y - .1, z + .9 + .3 * s), (x + s * .5 + .1, y + .1, z + 1.5 + .3 * s), metal(GOLD))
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
    base, light, trim = TIERS[t]; m = GeoModel("sandevistan", seed=37); body = plated(base, trim); dark, mid, edge, lit = metal(DARK), metal(MID), metal(EDGE), flat(light); bones = {}
    m.bone("root", None, (8, 15, 8)); b = lambda *a, **k: m.box("root", *a, **k)
    # Neck: a rod with rings, a light seam, and the joint that plugs in under the skull
    b((7.3, 12.2, 7.4), (8.7, 19.0, 8.8), mid); b((7.7, 12.6, 7.2), (8.3, 18.6, 7.4), lit, True); b((7.05, 13.4, 7.15), (8.95, 14.0, 9.05), edge); b((7.05, 17.2, 7.15), (8.95, 17.8, 9.05), edge); b((6.8, 11.4, 7), (9.2, 12.4, 9.2), body)
    for dy, r in ((19.0, .95), (19.45, 1.45), (20.6, 1.0)): b((8 - r, dy, 8.1 - r), (8 + r, dy + (1.15 if r > 1.2 else .5), 8.1 + r), body if r > 1.2 else edge)
    for s in (-1, 1): b((8 + s * 1.65 - .3, 19.55, 7.6), (8 + s * 1.65 + .3, 20.4, 8.6), dark); b((8 + s * .6 - .2, 21.1, 7.9), (8 + s * .6 + .2, 21.9, 8.3), metal(GOLD))
    b((7.5, 19.75, 6.45), (8.5, 20.3, 6.7), lit, True)
    # Vertebrae hang from each other, so a wave can run down the whole spine
    parent, y = "root", 11.4; swing = lambda i, amp=2.6: path([(q, amp * math.sin(q / 4 * math.tau - i * .75) + (3, 1, -2, -3, -1, 1, 2)[i], 0, amp * .8 * math.cos(q / 4 * math.tau - i * .75)) for q in (0, 1, 2, 3, 4)])
    def pulse(i): a = i * .16; lo, hi = [.82, .9, .9], [1.22, 1.06, 1.18]; return {"scale": {"0.0": key(lo), **{f"{o + a + d:.2f}": key(v, *e) for o in (0, 2) for d, v, e in ((.2, lo, ()), (.35, hi, ("easeOutSine",)), (1.1, lo, ("easeInOutSine",)))}, "4.0": key(lo)}}
    for i in range(5):
        v, led = f"bone_{i}", f"led_{i}"; w = (1.75, 2.0, 2.1, 1.95, 1.7)[i]; m.bone(v, parent, (8, y, 8.1)); q = lambda *a, **k: m.box(v, *a, **k)
        q((7.5, y - 1.2, 7.7), (8.5, y + .1, 8.6), dark); m.bone(led, v, (8, y - .55, 7.9)); m.box(led, (7.0, y - 1.02, 6.95), (9.0, y - .1, 8.9), lit, True)                       # the light block above this vertebra
        for s in (-1, 1): q((8 + s * 1.15 - .16, y - 1.2, 7.3), (8 + s * 1.15 + .16, y + .1, 7.7), edge)                                                                    # thin rods beside it
        top, low = y - 1.1, y - 2.75
        q((8 - w * .8, low, 6.9), (8 + w * .8, top, 9.3), body); q((8 - w * .5, low + .3, 6.45), (8 + w * .5, top - .3, 6.95), dark); q((8 - .3, low + .5, 6.3), (8 + .3, top - .5, 6.5), flat(trim)); q((8 - w * .62, low - .15, 7.2), (8 + w * .62, top + .15, 9), mid)
        for s in (-1, 1):                                                                                                                                                 # side nubs on short arms
            q((8 + min(s * w * .75, s * (w + .6)), low + .55, 7.6), (8 + max(s * w * .75, s * (w + .6)), low + 1.1, 8.4), mid); x = 8 + s * (w + .85)
            q((x - .5, low + .2, 7.35), (x + .5, low + 1.45, 8.65), body); q((x - .28, low + .55, 7.2), (x + .28, low + 1.1, 7.36), flat(trim))
        m.box(v, (7.65, low - .5, 9.1), (8.35, top - .2, 10.7), edge, turn=((8, top - .3, 9.2), [-24, 0, 0]))                                                                 # a fin at the back
        bones[v] = {"rotation": swing(i)}; bones[led] = pulse(i); parent, y = v, low
    for i, (long, r) in enumerate(((2.0, .75), (2.4, .45))):                                                                                                                 # the tail gets thinner
        n = f"tail_{i}"; m.bone(n, parent, (8, y, 8.1)); m.box(n, (8 - r, y - long, 8.1 - r), (8 + r, y, 8.1 + r), mid if i else dark); m.box(n, (8 - r - .15, y - long - .1, 8 - r), (8 + r + .15, y - long + .4, 8.2 + r), edge)
        if i: m.box(n, (7.8, y - long - .9, 7.9), (8.2, y - long, 8.3), lit, True)
        bones[n] = {"rotation": swing(5 + i, 4)}; parent, y = n, y - long
    m.save({"idle": {"loop": True, "animation_length": 4, "bones": bones}}, {
        "gui": {"rotation": [0, 200, -45], "translation": [-.75, .85, 0], "scale": [.74, .74, .74]}, "ground": {"translation": [0, 2, 0], "scale": [.45, .45, .45]}, "fixed": {"rotation": [0, 180, 0], "scale": [.62, .62, .62]}, **hands(.3, [0, 172, 16], [-.5, 4.6, -2])}, f"sandevistan_{t + 1}")


def neuroblocker():
    m = GeoModel("neuroblocker", seed=41); m.bone("root"); b = lambda *a, **k: m.box("root", *a, **k); GREEN, SHELL = (96, 255, 150), (206, 214, 226)
    b((5.6, 1.4, 6.2), (10.4, 9.4, 9.8), metal(SHELL)); b((5.4, 2.2, 6), (10.6, 3.4, 10), flat(tint(MAGENTA, .85))); b((5.2, 8.2, 5.9), (10.8, 9.8, 10.1), metal(DARK))
    b((6.4, 4.4, 5.9), (9.6, 7.2, 6.2), flat((16, 22, 34))); b((6.7, 5.2, 5.8), (9.3, 5.7, 5.95), flat(GREEN), True); b((7.7, 4.7, 5.8), (8.3, 6.2, 5.95), flat(GREEN), True)       # a small display with a cross
    b((6.3, .6, 2.8), (9.7, 3.6, 6.4), metal(DARK)); b((6.7, 1, 1.6), (9.3, 3.2, 2.9), metal(SHELL)); b((7.1, 1.4, 1.5), (8.9, 2.8, 1.65), flat((10, 12, 20)))                      # mouthpiece
    m.bone("vial", "root", (8, 9.8, 8)); v = lambda *a, **k: m.box("vial", *a, **k)
    v((6.5, 9, 6.6), (9.5, 14, 9.4), lambda x, y, w, h, r: tint(GREEN, .55 + .45 * (y / h)) if y > h * .2 else (40, 60, 70), True); v((6.3, 13.6, 6.4), (9.7, 14.6, 9.6), metal(GOLD)); v((7.2, 14.6, 7.2), (8.8, 15.2, 8.8), metal(EDGE))
    for x in (6.35, 9.4): v((x, 9.6, 6.45), (x + .25, 13.6, 6.7), metal(EDGE))
    m.bone("bubble", "vial"); m.box("bubble", (7.3, 10, 6.45), (7.8, 10.5, 6.6), flat(WHITE), True); m.box("bubble", (8.4, 10.9, 6.45), (8.8, 11.3, 6.6), flat(WHITE), True)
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
