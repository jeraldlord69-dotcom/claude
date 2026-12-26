"""The implants of 0.12.0. The front of an item is at low z."""
import math
import designs
from kit import Model
from design_more import slab

@designs.model
def synthetic_lungs():
    """Two bellows on a windpipe, with a filter on each side."""
    m = Model("synthetic_lungs", size=512); m.lathe("root", (8, 8.0, 8), (8, 14.6, 8), [(0, 0), (.95, 0), (.95, 5.2), (1.3, 5.5), (1.3, 6.4), (.8, 6.4), (.8, 4), (0, 4)], "gun", 22); [m.torus("root", (8, 9.2 + i * .8, 8), "y", .98, .16, "steel", 22, 6) for i in range(5)]; m.torus("root", (8, 14.0, 8), "y", 1.3, .07, "lit", 24, 5)
    for b, s in (("lobe_0", -1), ("lobe_1", 1)):
        x = lambda y: 8 + s * (2.9 + .35 * math.sin((y - 1.6) * .33)); prof = [(1.5, .7), (2.0, 1.7), (3.2, 2.25), (5.2, 2.35), (7.6, 2.05), (9.4, 1.4), (10.4, .6)]
        m.loft(b, [[(x(y) + r * .92 * math.cos(math.tau * i / 18), y, 8 + r * .95 * math.sin(math.tau * i / 18)) for i in range(18)] for y, r in prof], "own", sharp=70)
        for y, r in ((2.7, 2.12), (4.0, 2.38), (5.3, 2.40), (6.6, 2.26), (7.9, 2.0)): m.cable(b, [(x(y) + (r + .02) * .95 * math.cos(math.tau * i / 20), y, 8 + (r + .02) * .98 * math.sin(math.tau * i / 20)) for i in range(21)], .17, "dark", 6, 1)
        m.cable("root", [(8, 8.6, 8), (8 + s * 1.2, 9.6, 8), (8 + s * 2.4, 10.3, 8), (8 + s * 3.0, 9.6, 8)], .55, "gun", 12, 5)
        m.lathe(b, (x(4.6) + s * .4, 4.6, 5.9), (x(4.6) + s * .4, 4.6, 5.2), [(0, 0), (.95, 0), (.95, .45), (.7, .7), (0, .7)], "soft", 20); m.torus(b, (x(4.6) + s * .4, 4.6, 5.22), "z", .52, .07, "lit", 18, 5)
    return m

@designs.model
def ligament_system():
    """A springy running blade: layered fibre bent like a heel, with two cords that pull it back."""
    m = Model("ligament_system", size=512); line = [(9.8, 14.2), (9.7, 11.4), (10.6, 8.9), (11.6, 6.6), (11.0, 4.3), (8.8, 2.9), (6.0, 2.4), (3.6, 2.7), (2.4, 3.3)]
    def band(o, w0, w1, mat, bone="root", th=.32):
        pts = []
        for i, (z, y) in enumerate(line):
            a, b = line[max(0, i - 1)], line[min(len(line) - 1, i + 1)]; d = math.hypot(b[0] - a[0], b[1] - a[1]); pts.append((z, y, -(b[1] - a[1]) / d, (b[0] - a[0]) / d))
        loops = [[(8 + sx * (w0 + (w1 - w0) * i / 8), y + (o + sy * th) * ny, z + (o + sy * th) * nz) for sx, sy in ((-1, -1), (1, -1), (1, 1), (-1, 1))] for i, (z, y, nz, ny) in enumerate(pts)]; m.loft(bone, loops, mat, sharp=50, bevel=.08)
    band(0, 1.7, 2.5, "own"); band(.62, 1.35, 2.0, "fibre"); band(-.62, 1.2, 1.8, "dark")
    m.lathe("root", (8, 12.4, 9.8), (8, 15.4, 9.8), [(0, 0), (1.9, 0), (2.2, .3), (2.2, 2.2), (1.8, 2.7), (0, 2.7)], "gun", 24, seams=(("y", 13.7),)); m.torus("root", (8, 13.0, 9.8), "y", 2.2, .08, "lit", 28, 5)
    for s in (-1, 1):
        m.cable("cord", [(8 + s * 1.5, 13.6, 11.3), (8 + s * 2.2, 9.4, 13.4), (8 + s * 2.3, 6.2, 13.2), (8 + s * 2.2, 4.4, 11.6)], .3, "steel", 10, 5); [m.lathe("cord", (8 + s * 2.2, y - .4, z), (8 + s * 2.2, y + .4, z), [(0, 0), (.6, 0), (.6, .8), (0, .8)], "gold", 14) for y, z in ((9.6, 13.35),)]
        m.cyl("root", (8 + s * 1.6, 4.3, 11.4), (8 + s * 2.8, 4.3, 11.4), .55, "soft", n=16, bev=.08); m.box("root", (8 + s * 1.2 - .1, 2.86, 4.0), (8 + s * 1.2 + .1, 3.12, 8.0), "lit", 0)
    [m.box("root", (6.0 + i * 1.5, 1.9, 2.4), (7.0 + i * 1.5, 2.6, 4.2), "rubber", .12) for i in range(3)]
    return m

@designs.model
def proxishield():
    """A flat emitter: a bright eye, a ring that turns, and eight fins that push things away."""
    m = Model("proxishield", size=512); m.lathe("root", (8, 8, 9.6), (8, 8, 7.0), [(0, 0), (3.4, 0), (3.8, .3), (3.8, 1.6), (3.2, 2.1), (1.9, 2.6), (0, 2.6)], "gun", 36, seams=(("z", 8.6),)); m.ball("root", (8, 8, 7.0), 1.15, "lit", 24, 14, (1, 1, .6)); m.torus("root", (8, 8, 6.95), "z", 1.5, .2, "steel", 30, 8)
    m.lathe("ring", (8, 8, 8.4), (8, 8, 7.4), [(4.2, 0), (4.9, 0), (5.0, .15), (5.0, .85), (4.9, 1), (4.2, 1)], "own", 48, True); m.spin(6, lambda: m.box("ring", (7.7, 12.3, 7.2), (8.3, 12.8, 7.5), "lit", 0)); m.torus("ring", (8, 8, 7.42), "z", 4.55, .05, "lit", 48, 4)
    m.spin(8, lambda: m.loft("root", [[(8 + sx * w, y, 8.4 + sz * t) for sx, sz in ((-1, -1), (1, -1), (1, 1), (-1, 1))] for y, w, t in ((11.4, .5, .5), (13.0, .95, .42), (14.2, .8, .25), (14.7, .3, .12))], "dark", sharp=45, bevel=.06), first=22.5); m.spin(4, lambda: m.bolt("root", (8, 11.1, 7.6), "-z", .24), first=45)
    return m

@designs.model
def rangeguard():
    """A bent plate with a lens that looks out for whoever is far away."""
    m = Model("rangeguard", size=512); curve = lambda x: 7.2 + .045 * (x - 8) ** 2
    for y0, y1, w, mat in ((2.0, 5.0, 3.6, "gun"), (5.3, 10.7, 5.4, "own"), (11.0, 14.0, 4.2, "gun")):
        xs = [8 - w + 2 * w * i / 10 for i in range(11)]; m.loft("root", [[(x, y0 + .35 * abs(x - 8) / w, curve(x)), (x, y1 - .35 * abs(x - 8) / w, curve(x)), (x, y1 - .5 - .35 * abs(x - 8) / w, curve(x) + 1.2), (x, y0 + .5 + .35 * abs(x - 8) / w, curve(x) + 1.2)] for x in xs], mat, sharp=40, bevel=.1)
    for x in (5.6, 10.4): m.box("root", (x - .5, 3.0, 7.9), (x + .5, 13.0, 9.0), "dark", .14)
    m.lathe("root", (8, 8, 7.4), (8, 8, 5.6), [(0, 0), (2.2, 0), (2.4, .2), (2.4, 1.0), (2.0, 1.5), (1.6, 1.5), (1.5, 1.1), (0, 1.1)], "dark", 32); m.ball("lens", (8, 8, 6.4), 1.35, "lit", 24, 14, (1, 1, .55)); m.torus("lens", (8, 8, 5.9), "z", 1.62, .1, "steel", 30, 6)
    for a in range(4): t = math.tau * a / 4; c, s = math.cos(t), math.sin(t); m.box("root", (8 + c * 3.0 - .1 - .45 * abs(c), 8 + s * 2.2 - .1 - .3 * abs(s), 6.9), (8 + c * 3.0 + .1 + .45 * abs(c), 8 + s * 2.2 + .1 + .3 * abs(s), 7.3), "lit", 0)
    for x in (3.6, 12.4): m.bolt("root", (x, 8, curve(x) - .05), "-z", .34); m.box("root", (x - .12, 9.0, curve(x) - .1), (x + .12, 10.0, curve(x) + .1), "gold", 0)
    [m.box("root", (6.4 + i * .8, 3.2, 7.1), (6.8 + i * .8, 4.0, 7.4), "void", .02) for i in range(5)]
    return m

@designs.model
def spring_joints():
    """A knee: a ball in a cup, and a spring that takes the blow."""
    m = Model("spring_joints", size=512); m.lathe("root", (8, 1.4, 8), (8, 6.8, 8), [(0, 0), (1.6, 0), (1.9, .25), (1.9, 1.2), (1.3, 1.7), (1.3, 2.7), (2.4, 3.6), (2.9, 4.6), (2.9, 5.4), (2.4, 5.4), (2.0, 4.6), (0, 3.9)], "own", 30, seams=(("y", 5.6),)); m.ball("top", (8, 7.4, 8), 2.05, "chrome", 28, 18); m.torus("root", (8, 6.8, 8), "y", 2.66, .1, "lit", 34, 5)
    m.cyl("top", (8, 9.0, 8), (8, 14.0, 8), .85, "steel", n=18, bev=.06); m.lathe("top", (8, 12.6, 8), (8, 14.8, 8), [(0, 0), (2.3, 0), (2.6, .25), (2.6, 1.1), (1.9, 1.7), (1.9, 2.2), (0, 2.2)], "gun", 30, seams=(("y", 13.3),)); n = 62
    m.cable("top", [(8 + 1.75 * math.cos(math.tau * i / 13), 9.3 + i * .053, 8 + 1.75 * math.sin(math.tau * i / 13)) for i in range(n)], .27, "gold", 8, 1)
    for s in (-1, 1): m.cyl("root", (8 + s * 3.3, 4.4, 8), (8 + s * 3.3, 9.2, 8), .42, "dark", n=14, bev=.06); m.cyl("top", (8 + s * 3.3, 8.6, 8), (8 + s * 3.3, 13.0, 8), .24, "steel", n=10); m.box("root", (min(8 + s * 2.5, 8 + s * 3.5), 4.6, 7.6), (max(8 + s * 2.5, 8 + s * 3.5), 5.4, 8.4), "gun", .08); m.box("top", (min(8 + s * 2.2, 8 + s * 3.6), 12.8, 7.6), (max(8 + s * 2.2, 8 + s * 3.6), 13.5, 8.4), "gun", .08)
    return m

@designs.model
def painducer():
    """An hourglass for pain: it still arrives, only later."""
    m = Model("painducer", size=512); m.lathe("root", (8, 3.0, 8), (8, 13.0, 8), [(0, 0), (2.5, 0), (2.7, .5), (2.6, 2.2), (1.4, 4.0), (.5, 4.7), (.5, 5.3), (1.4, 6.0), (2.6, 7.8), (2.7, 9.5), (2.5, 10), (0, 10)], "liquid:red", 44, sharp=89)
    for y, s in ((1.4, 1), (14.6, -1)): m.lathe("root", (8, y, 8), (8, y + s * 1.9, 8), [(0, 0), (3.2, 0), (3.6, .3), (3.6, 1.2), (3.1, 1.7), (2.6, 1.9), (0, 1.9)], "own", 34); m.torus("root", (8, y + s * .75, 8), "y", 3.58, .08, "lit", 36, 5)
    for i in range(3): t = math.tau * i / 3 + .5; x, z = 8 + 3.05 * math.cos(t), 8 + 3.05 * math.sin(t); m.cyl("root", (x, 2.6, z), (x, 13.4, z), .3, "gun", n=12); m.lathe("root", (x, 7.4, z), (x, 8.6, z), [(0, 0), (.5, 0), (.5, 1.2), (0, 1.2)], "gold", 12)
    m.lathe("valve", (8, 7.7, 8), (8, 8.3, 8), [(.55, 0), (1.35, 0), (1.45, .1), (1.45, .5), (1.35, .6), (.55, .6)], "steel", 24, True); m.spin(6, lambda: m.box("valve", (7.8, 7.75, 6.2), (8.2, 8.25, 6.75), "dark", .05), axis="y")
    return m

@designs.model
def cataresist():
    """Three little filters in one block: one for heat, one for poison, one for shocks."""
    m = Model("cataresist", size=512); slab(m, "root", 2.6, 2.4, 13.4, 5.6, 6.0, 10.4, "own", .8, .18, inset=(.35, .3), seams=(("x", 6.1), ("x", 9.9))); m.box("root", (3.6, 3.6, 5.85), (12.4, 3.9, 6.1), "lit", 0); slab(m, "root", 2.6, 12.0, 13.4, 13.6, 6.4, 10.0, "gun", .6, .14)
    for i, (x, mat) in enumerate(((4.3, "liquid:hot"), (8.0, "liquid:lime"), (11.7, "liquid:cyan"))):
        m.cyl("root", (x, 5.9, 8.2), (x, 11.8, 8.2), 1.12, mat, n=22, bev=.1); [m.lathe("root", (x, y, 8.2), (x, y + .7, 8.2), [(0, 0), (1.35, 0), (1.45, .1), (1.45, .6), (1.35, .7), (0, .7)], "steel" if k else "dark", 22) for k, y in enumerate((5.5, 11.4))]; m.cyl("root", (x, 13.4, 8.2), (x, 14.6, 8.2), .42, "gold", n=12, bev=.05)
        for a in (.6, 2.5): m.cyl("root", (x + 1.25 * math.cos(a), 6.0, 8.2 - 1.25 * math.sin(a)), (x + 1.25 * math.cos(a), 11.6, 8.2 - 1.25 * math.sin(a)), .11, "soft", n=6)
    [m.bolt("root", (x, 12.8, 6.4), "-z", .24) for x in (6.1, 9.9)]
    return m

@designs.model
def limbic_system():
    """A curl of the old brain, held by golden rings that listen to it."""
    m = Model("limbic_system", size=512); at = lambda t: (8 + (4.6 - 2.5 * t) * math.cos(-.9 + t * 4.7), 8 + (4.8 - 2.5 * t) * math.sin(-.9 + t * 4.7) + .2, 8.4 - 1.0 * t); pts = [at(i / 16) for i in range(17)]
    m.cable("root", pts, 1.15, "crimson", 18, 3); m.ball("root", pts[-1], 1.55, "crimson", 22, 14); m.ball("root", pts[0], 1.15, "crimson", 18, 12)
    for i in (2, 5, 8, 11): a, b = pts[i], pts[i + 1]; d = [q - p for p, q in zip(a, b)]; l = math.sqrt(sum(v * v for v in d)); m.lathe("root", a, tuple(p + v / l * .8 for p, v in zip(a, d)), [(1.05, 0), (1.45, 0), (1.55, .1), (1.55, .7), (1.45, .8), (1.05, .8)], "own", 24, True)
    m.ball("node", (pts[-1][0], pts[-1][1], pts[-1][2] - 1.25), .55, "lit", 16, 10); m.torus("root", (pts[-1][0], pts[-1][1], pts[-1][2] - 1.2), "z", .85, .12, "gold", 22, 6)
    for i in (2, 5, 8, 11): x, y, z = pts[i]; m.cable("root", [(x, y, z - 1.5), (8 + (x - 8) * .6, 8 + (y - 8) * .6, 5.9), (8, 8, 6.4)], .11, "cable", 6, 4); m.ball("root", (x, y, z - 1.5), .24, "lit", 10, 6)
    return m

@designs.model
def mechatronic_core():
    """Two gears in a cage: a machine that knows how machines break."""
    m = Model("mechatronic_core", size=512)
    def gear(b, cx, cy, r, teeth, z0, z1, mat): m.prism(b, [(cx + (r + (.75 if k in (1, 2) else 0)) * math.cos(math.tau * (i + (k - 1.5) * .25) / teeth), cy + (r + (.75 if k in (1, 2) else 0)) * math.sin(math.tau * (i + (k - 1.5) * .25) / teeth)) for i in range(teeth) for k in range(4)], "xy", z0, z1, mat, .08); m.lathe(b, (cx, cy, z0 + .1), (cx, cy, z0 - .7), [(0, 0), (r * .5, 0), (r * .5, .5), (r * .36, .8), (0, .8)], "gold", 20); m.torus(b, (cx, cy, z0), "z", r * .76, .07, "lit", 30, 5)
    slab(m, "root", 2.2, 2.2, 13.8, 13.8, 9.2, 10.4, "dark", 1.4, .18); gear("gear_0", 6.7, 6.9, 2.9, 12, 7.0, 8.6, "own"); gear("gear_1", 10.9, 10.9, 1.75, 8, 7.0, 8.6, "steel")
    for x, y in ((3.2, 3.2), (12.8, 3.2), (3.2, 12.8), (12.8, 12.8)): m.cyl("root", (x, y, 9.4), (x, y, 5.9), .5, "gun", n=14, bev=.06); m.bolt("root", (x, y, 5.95), "-z", .3)
    for a, b in (((3.2, 3.2), (12.8, 3.2)), ((3.2, 12.8), (12.8, 12.8)), ((3.2, 3.2), (3.2, 12.8)), ((12.8, 3.2), (12.8, 12.8))): m.box("root", (min(a[0], b[0]) - .22, min(a[1], b[1]) - .22, 6.2), (max(a[0], b[0]) + .22, max(a[1], b[1]) + .22, 6.7), "soft", .08)
    return m

@designs.model
def microgenerator():
    """A dynamo as big as a thumb: a wound ring, a fast little rotor and two prongs."""
    m = Model("microgenerator", size=512); m.torus("root", (8, 7.2, 8), "z", 3.7, 1.05, "gun", 44, 14)
    m.spin(18, lambda: m.torus("root", (8, 10.9, 8), "x", 1.22, .2, "brass", 16, 6), centre=(8, 7.2, 8)); m.lathe("rotor", (8, 7.2, 9.3), (8, 7.2, 6.6), [(0, 0), (1.2, 0), (1.2, 1.9), (.8, 2.4), (.5, 2.7), (0, 2.7)], "steel", 22); m.spin(3, lambda: m.box("rotor", (7.55, 7.2, 7.2), (8.45, 9.4, 8.8), "own", .14), centre=(8, 7.2, 8)); m.ball("rotor", (8, 7.2, 6.6), .5, "lit", 14, 8)
    slab(m, "root", 4.4, 1.0, 11.6, 3.0, 6.2, 9.8, "own", .5, .14); m.box("root", (5.2, 1.8, 6.05), (10.8, 2.1, 6.3), "lit", 0)
    for s in (-1, 1): m.lathe("root", (8 + s * 2.0, 11.4, 8), (8 + s * 2.0, 15.0, 8), [(0, 0), (.75, 0), (.75, .9), (.4, 1.3), (.3, 3.2), (.12, 3.6), (0, 3.6)], "gold", 16); m.torus("root", (8 + s * 2.0, 12.0, 8), "y", .78, .08, "lit", 18, 5)
    return m

@designs.model
def tyrosine_injector():
    """Three ampoules side by side behind one plunger."""
    m = Model("tyrosine_injector", size=512); slab(m, "root", 3.0, 3.8, 13.0, 6.2, 6.0, 10.0, "own", .7, .18, inset=(.35, .3), seams=(("x", 6.4), ("x", 9.6))); slab(m, "root", 3.4, 11.4, 12.6, 12.4, 6.4, 9.6, "gun", .4, .12)
    for x in (4.9, 8.0, 11.1): m.cyl("root", (x, 6.1, 8), (x, 11.6, 8), .98, "liquid", n=20, bev=.08); m.lathe("root", (x, 5.9, 8), (x, 6.7, 8), [(0, 0), (1.25, 0), (1.25, .6), (1.1, .8), (0, .8)], "dark", 20); m.cyl("root", (x, 3.9, 8), (x, 2.4, 8), .3, "gold", n=12); m.cyl("root", (x, 2.5, 8), (x, .8, 8), .11, "steel", r2=.02, n=8); m.cyl("plunger", (x, 11.0, 8), (x, 14.0, 8), .34, "steel", n=12); m.cyl("plunger", (x, 9.9, 8), (x, 10.7, 8), .9, "rubber", n=18, bev=.08)
    slab(m, "plunger", 3.8, 13.7, 12.2, 14.9, 6.8, 9.2, "own", .4, .14); m.box("plunger", (5.0, 14.2, 6.65), (11.0, 14.45, 6.9), "lit", 0); m.box("root", (4.0, 4.9, 5.85), (12.0, 5.1, 6.1), "lit", 0)
    return m
