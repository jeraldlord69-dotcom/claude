"""The implants of 0.11.0, and the parts of the Kiln Frame. The front of an item is at low z."""
import math
import designs
from kit import Model

def polar(a, r, c=8): t = math.radians(a); return c + r * math.cos(t), c + r * math.sin(t)
def slab(m, bone, x0, y0, x1, y1, z0, z1, mat, cut=.6, bev=.1, **o): return m.prism(bone, [(x0 + cut, y0), (x0, y0 + cut), (x0, y1 - cut), (x0 + cut, y1), (x1 - cut, y1), (x1, y1 - cut), (x1, y0 + cut), (x1 - cut, y0)], "xy", z0, z1, mat, bev, **o)

@designs.model
def cyberdeck():
    """A slim deck that plugs in behind the ear: a tray of memory sticks behind a glowing bus, and a coiled lead."""
    m = Model("cyberdeck", size=512); slab(m, "root", 2.4, 4.2, 13.6, 11.8, 7.0, 9.2, "dark", 1.0, .16, inset=(.4, .35), seams=(("x", 4.4), ("x", 11.6))); slab(m, "root", 3.2, 4.9, 12.8, 11.1, 6.5, 7.1, "gun", .7, .08, inset=(.2, .2))
    slab(m, "root", 4.0, 5.6, 10.6, 10.4, 6.3, 6.6, "void", .3, .04)
    for i in range(5): m.box("root", (4.3 + i * 1.26, 5.8, 5.9), (5.25 + i * 1.26, 10.2, 6.5), "own", .08); m.box("root", (4.45 + i * 1.26, 9.5, 5.82), (5.1 + i * 1.26, 9.75, 5.96), "lit", 0); [m.box("root", (4.5 + i * 1.26, 6.1 + k * .8, 5.84), (5.05 + i * 1.26, 6.6 + k * .8, 5.95), "board", .02) for k in range(4)]
    m.lathe("dial", (11.8, 9.4, 6.6), (11.8, 9.4, 5.7), [(0, 0), (.95, 0), (.95, .5), (.75, .8), (0, .8)], "soft", 20); m.box("dial", (11.7, 9.5, 5.6), (11.9, 10.2, 5.95), "lit", 0)
    for i in range(3): m.ball("root", (11.8, 7.9 - i * .8, 6.5), .2, "lit", 8, 6)
    m.box("root", (3.4, 11.7, 7.6), (12.6, 11.9, 8.0), "lit", 0); m.cable("root", [(13.4, 6.0, 8.1), (14.6, 5.8, 8.1), (14.9, 4.2, 8.1), (13.8, 3.0, 8.1), (11.8, 2.9, 8.1), (10.4, 2.3, 8.1)], .3, "cable", 9, 5); m.lathe("root", (10.6, 2.35, 8.1), (8.2, 1.7, 8.1), [(0, 0), (.42, 0), (.5, .1), (.5, 1.3), (.3, 1.5), (.3, 2.3), (0, 2.4)], "gold", 14)
    return m

@designs.model
def projectile_launcher():
    """A forearm that opens into a short launcher: barrel on top, rockets in a drum below."""
    m = Model("projectile_launcher", size=512); m.lathe("root", (8, 9.6, 13.6), (8, 9.6, 3.0), [(0, 0), (1.9, 0), (2.1, .2), (2.1, 3.2), (1.75, 3.5), (1.75, 8.6), (2.0, 8.9), (2.0, 10.3), (1.8, 10.6), (1.25, 10.6), (1.25, 6), (0, 6)], "own", 26, seams=(("z", 7.4),)); m.torus("root", (8, 9.6, 3.05), "z", 1.52, .07, "lit", 26, 5); m.cyl("root", (8, 9.6, 4.0), (8, 9.6, 3.6), .8, "gold", r2=.1, n=16)
    m.prism("root", [(5.8, 4.0), (5.4, 5.0), (5.4, 8.2), (6.4, 9.2), (9.6, 9.2), (10.6, 8.2), (10.6, 5.0), (10.2, 4.0)], "xy", 6.8, 13.4, "gun", .16, inset=(.35, .3), seams=(("z", 10.4),))
    m.lathe("drum", (8, 5.8, 6.9), (8, 5.8, 3.9), [(0, 0), (2.05, 0), (2.2, .15), (2.2, 2.4), (1.9, 2.8), (0, 2.8)], "dark", 24)
    for i in range(5): x, y = 8 + 1.25 * math.cos(math.tau * i / 5), 5.8 + 1.25 * math.sin(math.tau * i / 5); m.cyl("drum", (x, y, 4.3), (x, y, 3.7), .44, "gold", r2=.16, n=12); m.torus("drum", (x, y, 4.08), "z", .5, .06, "soft", 14, 5)
    for x in (5.3, 10.7): m.box("root", (x - .08, 5.6, 8.0), (x + .08, 7.6, 12.6), "lit", 0); m.cyl("root", (x, 8.7, 6.4), (x, 8.7, 13.0), .24, "steel", n=9)
    m.prism("root", [(7.4, 11.5), (7.4, 12.5), (8.6, 12.5), (8.6, 11.5)], "xy", 7.0, 11.0, "gun", .08); m.box("root", (7.75, 12.45, 7.2), (8.25, 12.6, 7.6), "lit", 0)
    return m

@designs.model
def self_ice():
    """A small shield generator: a crystal held between three fins."""
    m = Model("self_ice", size=512); m.lathe("root", (8, 2.4, 8), (8, 4.6, 8), [(0, 0), (3.2, 0), (3.6, .3), (3.6, 1.1), (2.9, 1.5), (2.0, 2.0), (0, 2.0)], "gun", 30, seams=(("y", 3.2),)); m.torus("root", (8, 3.6, 8), "y", 3.55, .07, "lit", 34, 5)
    m.loft("core", [[(8 + r * math.cos(math.tau * i / 6), y, 8 + r * math.sin(math.tau * i / 6)) for i in range(6)] for y, r in ((5.2, .3), (6.4, 1.5), (10.4, 1.5), (12.4, .2))], "lit", sharp=20)
    for a in (90, 210, 330):
        t = math.radians(a); c, s = math.cos(t), math.sin(t); m.loft("root", [[(8 + (r + dr) * c - w * s, y, 8 + (r + dr) * s + w * c) for dr, w in ((0, -.5), (0, .5), (.7, .32), (.7, -.32))] for y, r in ((3.8, 2.3), (6.0, 2.5), (9.6, 2.35), (12.2, 1.5), (13.6, .7))], "own", sharp=40)
        m.cyl("root", (8 + 2.95 * c, 6.0, 8 + 2.95 * s), (8 + 2.9 * c, 9.4, 8 + 2.9 * s), .09, "lit", n=6)
    m.torus("ring", (8, 8.4, 8), "y", 2.05, .12, "steel", 32, 6)
    return m

@designs.model
def ex_disk():
    """A memory disk in a caddy, with its arm resting on it."""
    m = Model("ex_disk", size=512); slab(m, "root", 2.8, 2.8, 13.2, 13.2, 7.4, 9.0, "dark", 1.2, .16, inset=(.4, .3)); m.lathe("disk", (8.4, 8, 7.5), (8.4, 8, 6.9), [(1.0, 0), (4.3, 0), (4.4, .1), (4.4, .3), (1.0, .3)], "own", 44, True); [m.torus("disk", (8.4, 8, 6.98), "z", r, .035, "lit" if r == 3.0 else "soft", 44, 4) for r in (1.8, 2.4, 3.0, 3.6, 4.05)]
    m.lathe("disk", (8.4, 8, 7.4), (8.4, 8, 6.5), [(0, 0), (1.05, 0), (1.05, .6), (.8, .8), (0, .8)], "gun", 20); m.spin(6, lambda: m.cyl("disk", (8.4, 8.6, 6.62), (8.4, 8.6, 6.5), .13, "soft", n=8), centre=(8.4, 8, 8))
    m.lathe("root", (4.0, 12.0, 7.4), (4.0, 12.0, 6.2), [(0, 0), (.85, 0), (.85, .9), (.6, 1.1), (0, 1.1)], "steel", 18); m.prism("root", [(3.7, 11.8), (6.2, 8.6), (6.7, 8.9), (4.5, 12.4)], "xy", 6.35, 6.7, "gun", .06); m.box("root", (6.1, 8.4, 6.3), (6.8, 9.0, 6.85), "lit", .04)
    m.box("root", (4.2, 2.7, 7.9), (11.8, 2.9, 8.4), "gold", 0); [m.bolt("root", (x, y, 7.42), "-z", .24) for x, y in ((4.1, 4.1), (12.0, 4.1), (12.0, 11.9))]
    return m

@designs.model
def biomonitor():
    """A watch for the heart: a round screen with a pulse on it, and two leads that end in pads."""
    m = Model("biomonitor", size=512); m.lathe("root", (8, 8.6, 9.4), (8, 8.6, 6.6), [(0, 0), (3.9, 0), (4.4, .3), (4.4, 1.8), (4.1, 2.3), (3.7, 2.6), (3.3, 2.6), (3.2, 2.2), (0, 2.2)], "own", 36, seams=(("z", 8.2),)); m.cyl("root", (8, 8.6, 7.3), (8, 8.6, 7.1), 3.2, "void", n=36); m.torus("root", (8, 8.6, 6.86), "z", 3.45, .06, "lit", 40, 5)
    line = [(5.2, 8.6), (6.6, 8.6), (7.0, 9.2), (7.4, 8.0), (7.9, 10.7), (8.5, 6.8), (8.9, 9.0), (9.3, 8.6), (10.8, 8.6)]; [m.cyl("root", (*a, 6.98), (*b, 6.98), .1, "lit:red", n=6) for a, b in zip(line, line[1:])]
    for s in (-1, 1): x = 8 + s * 3.0; m.cable("root", [(x, 5.2, 8), (x + s * .9, 3.6, 8), (x + s * .2, 2.2, 8), (x - s * .2, 1.6, 8)], .22, "cable", 8, 4); m.lathe("root", (x - s * .2, 1.7, 8.5), (x - s * .2, 1.7, 7.4), [(0, 0), (1.0, 0), (1.1, .15), (1.1, .5), (.7, .9), (0, .9)], "soft", 18); m.cyl("root", (x - s * .2, 1.7, 7.65), (x - s * .2, 1.7, 7.45), .35, "gold", n=12)
    slab(m, "root", 6.9, 12.7, 9.1, 14.0, 7.2, 8.8, "gun", .3, .1); m.ball("beat", (8, 13.4, 7.1), .32, "lit:red", 12, 8)
    return m

@designs.model
def microrotors():
    """Three tiny turbines on one shaft."""
    m = Model("microrotors", size=512); m.cyl("root", (2.0, 8, 8), (14.0, 8, 8), .42, "steel", n=14, bev=.08)
    for i, x in enumerate((4.4, 8, 11.6)):
        r = 3.6 if i == 1 else 2.9; m.lathe("root", (x - 1.0, 8, 8), (x + 1.0, 8, 8), [(r, 0), (r + .5, .15), (r + .5, 1.85), (r, 2.0), (r - .15, 1.8), (r - .15, .2)], "own" if i == 1 else "gun", 32, True); m.torus("root", (x, 8, 8), "x", r + .5, .06, "lit", 36, 5); m.lathe(f"rotor_{i}", (x - .7, 8, 8), (x + .7, 8, 8), [(0, 0), (.6, 0), (.85, .3), (.85, 1.1), (.6, 1.4), (0, 1.4)], "gold", 16)
        for k in range(9):
            t = math.tau * k / 9; c, s = math.cos(t), math.sin(t); m.loft(f"rotor_{i}", [[(x - .5 * e, 8 + q * c - w * s, 8 + q * s + w * c), (x + .1, 8 + q * c - (w + .1) * s, 8 + q * s + (w + .1) * c), (x + .5 * e, 8 + q * c - (w + .35) * s, 8 + q * s + (w + .35) * c), (x, 8 + q * c - (w + .22) * s, 8 + q * s + (w + .22) * c)] for q, w, e in ((.7, -.2, .8), (1.7, 0, 1), (r - .25, .35, 1))], "steel", sharp=50)
    for s in (-1, 1): m.lathe("root", (8 + s * 5.4, 8, 8), (8 + s * 6.8, 8, 8), [(0, 0), (1.0, 0), (1.1, .1), (1.1, .8), (.7, 1.2), (0, 1.2)], "dark", 18)
    return m

@designs.model
def pain_editor():
    """A strip of switches for the nerves, with one slider pulled all the way down."""
    m = Model("pain_editor", size=512); slab(m, "root", 4.0, 1.8, 12.0, 14.2, 7.2, 9.0, "own", 1.3, .16, inset=(.4, .3), seams=(("y", 4.4), ("y", 11.8))); slab(m, "root", 5.0, 4.9, 11.0, 11.4, 6.9, 7.3, "void", .4, .05)
    for i in range(4): x = 5.8 + i * 1.47; m.box("root", (x - .1, 5.4, 6.75), (x + .1, 10.9, 6.95), "soft", .03); y = (9.6, 8.4, 9.0, 6.0)[i]; m.box("slide", (x - .45, y - .4, 6.2), (x + .45, y + .4, 6.9), "gun" if i < 3 else "gold", .1); m.box("slide", (x - .35, y - .05, 6.14), (x + .35, y + .05, 6.24), "lit", 0); m.box("root", (x - .1, 5.4, 6.7), (x + .1, y - .4, 6.8), "lit", 0)
    m.lathe("root", (8, 13.0, 7.3), (8, 13.0, 6.6), [(0, 0), (.9, 0), (.9, .4), (.6, .6), (0, .6)], "soft", 18); m.ball("root", (8, 13.0, 6.75), .4, "lit", 14, 8, (1, 1, .5)); [m.cyl("root", (6.2 + i * .9, 2.0, 8), (6.2 + i * .9, .7, 8), .16, "gold", n=8) for i in range(5)]
    return m

@designs.model
def reflex_tuner():
    """A tuning fork between two coils, always about to ring."""
    m = Model("reflex_tuner", size=512); m.lathe("root", (8, 1.6, 8), (8, 4.8, 8), [(0, 0), (1.9, 0), (2.2, .2), (2.2, 1.6), (1.5, 2.2), (.8, 3.1), (0, 3.1)], "gun", 26, seams=(("y", 2.8),)); m.torus("root", (8, 2.6, 8), "y", 2.2, .07, "lit", 28, 5)
    m.cable("fork", [(5.9, 14.2, 8), (5.9, 9.0, 8), (6.2, 7.0, 8), (8, 5.8, 8), (9.8, 7.0, 8), (10.1, 9.0, 8), (10.1, 14.2, 8)], .55, "own", 14, 6); m.cyl("fork", (8, 4.6, 8), (8, 6.0, 8), .5, "own", n=14)
    for x in (5.9, 10.1): m.cyl("fork", (x, 14.1, 8), (x, 14.6, 8), .66, "steel", n=14, bev=.12); [m.torus("root", (x, 9.4 + k * .42, 8), "y", 1.05, .17, "gold" if k % 2 else "brass", 20, 6) for k in range(7)]
    for x in (4.4, 11.6): m.prism("root", [(x - .35, 3.4), (x - .35, 13.0), (x + .35, 13.0), (x + .35, 3.4)], "xy", 7.4, 8.6, "dark", .1); m.box("root", (x - .06, 5.0, 7.3), (x + .06, 12.4, 7.42), "lit", 0); m.box("root", (min(x, 8), 3.2, 7.5), (max(x, 8), 3.9, 8.5), "dark", .1)
    return m

@designs.model
def neofiber():
    """A bundle of glass fibres between two clamps."""
    m = Model("neofiber", size=512)
    for y, s in ((2.2, 1), (13.8, -1)): m.lathe("root", (8, y, 8), (8, y + s * 2.6, 8), [(0, 0), (1.7, 0), (2.1, .3), (2.1, 1.9), (1.8, 2.4), (0, 2.4)], "own", 26); m.torus("root", (8, y + s * 1.2, 8), "y", 2.12, .08, "lit", 28, 5); m.spin(6, lambda y=y, s=s: m.cyl("root", (8, y + s * 1.8, 6.0), (8, y + s * 1.8, 5.75), .24, "soft", n=8), axis="y")
    for i in range(16):
        ring = 0 if i < 5 else 1; n = 5 if ring == 0 else 11; t = math.tau * (i - 5 * ring) / n; r = .55 + ring * .8; b = 1.0 + ring * .95 + .25 * (i % 3); m.cable("root", [(8 + r * math.cos(t + k * .5) * f, 4.4 + k * 1.2, 8 + r * math.sin(t + k * .5) * f) for k, f in enumerate((1, b * .85, b * 1.05, b * 1.1, b * .95, 1, 1))], .15, "lit" if i % 4 == 0 else "steel" if i % 2 else "soft", 6, 3)
    return m

@designs.model
def nano_plating():
    """A patch of skin made of small plates that lock into each other."""
    m = Model("nano_plating", size=512)
    for q in range(-2, 3):
        for r in range(-2, 3):
            if abs(q + r) > 2: continue
            x, y = 8 + 2.62 * (q + r / 2), 8 + 2.27 * r; z = 7.2 + .16 * (q * q + r * r + q * r); hexa = [polar(30 + 60 * i, 1.42) for i in range(6)]; own = (q + 2 * r) % 3 == 0; m.prism("root", [(px - 8 + x, py - 8 + y) for px, py in hexa], "xy", z, z + 1.2, "own" if own else "gun", .16, inset=(.3, .2))
            if own: m.torus("root", (x, y, z + .02), "z", .62, .05, "lit", 6, 4)
    m.lathe("root", (8, 8, 9.2), (8, 8, 9.9), [(0, 0), (5.6, 0), (5.7, .15), (5.4, .5), (0, .5)], "dark", 6)
    return m

@designs.model
def scar_coalescer():
    """Clamps that pull a broken bone together, with a seam of light where it healed."""
    m = Model("scar_coalescer", size=512); rows = lambda a, b, x: [[(x + 1.35 * k * math.cos(math.tau * i / 16), y, 8 + 1.25 * k * math.sin(math.tau * i / 16)) for i in range(16)] for y, k in ((a, 1.25), (a + (b - a) * .3, 1), (b, 1))]
    m.loft("root", rows(1.6, 7.7, 7.9), "bone", sharp=70); m.loft("root", rows(14.4, 8.3, 8.1), "bone", sharp=70); m.cyl("root", (8, 7.4, 8), (8, 8.6, 8), 1.22, "lit", n=18)
    for y in (4.6, 6.4, 9.6, 11.4): m.lathe("root", (8, y - .45, 8), (8, y + .45, 8), [(1.35, 0), (1.85, 0), (2.0, .12), (2.0, .78), (1.85, .9), (1.35, .9)], "own", 22, True); m.bolt("root", (8, y, 5.95), "-z", .26)
    for s in (-1, 1): m.cyl("root", (8 + s * 2.5, 3.8, 8), (8 + s * 2.5, 12.2, 8), .34, "steel", n=12, bev=.06); [m.box("root", (min(8 + s * 1.7, 8 + s * 2.9), y - .3, 7.5), (max(8 + s * 1.7, 8 + s * 2.9), y + .3, 8.5), "gun", .08) for y in (4.6, 6.4, 9.6, 11.4)]; m.lathe("root", (8 + s * 2.5, 7.3, 8), (8 + s * 2.5, 8.7, 8), [(0, 0), (.7, 0), (.7, 1.4), (0, 1.4)], "dark", 6)
    return m

@designs.model
def shock_absorber():
    """A short damper with a spring around it, for the wrist."""
    m = Model("shock_absorber", size=512); m.cyl("root", (8, 1.8, 8), (8, 9.0, 8), 1.7, "gun", n=26, bev=.18, seams=(("y", 4.0),)); m.cyl("arm", (8, 8.6, 8), (8, 14.0, 8), .8, "steel", n=18, bev=.06)
    n = 90; m.cable("arm", [(8 + 2.35 * math.cos(math.tau * i / 15), 3.6 + i * .098, 8 + 2.35 * math.sin(math.tau * i / 15)) for i in range(n)], .3, "own", 8, 1)
    for y in (3.0, 12.8): m.lathe("root" if y < 8 else "arm", (8, y - .35, 8), (8, y + .35, 8), [(0, 0), (2.7, 0), (2.85, .12), (2.85, .58), (2.7, .7), (0, .7)], "dark", 30); m.torus("root" if y < 8 else "arm", (8, y, 8), "y", 2.86, .07, "lit", 32, 5)
    for y, b in ((1.4, "root"), (14.5, "arm")): m.torus(b, (8, y, 8), "z", .8, .38, "gun", 20, 8); m.cyl(b, (8, y, 7.2), (8, y, 8.8), .45, "gold", n=14, bev=.05)
    return m

@designs.model
def lynx_paws():
    """A soft sole with four springy toes: nobody hears it land."""
    m = Model("lynx_paws", size=512); pad = lambda n, x, y, r, sq, mat="polymer": m.ball(n, (x, y, 7.2), r, mat, 22, 12, sq); pad("root", 8, 5.4, 3.0, (1.12, .84, .5)); m.lathe("root", (8, 5.4, 9.4), (8, 5.4, 8.0), [(0, 0), (3.5, 0), (3.8, .3), (3.8, 1.0), (3.3, 1.4), (0, 1.4)], "own", 30); m.torus("root", (8, 5.4, 8.35), "z", 3.75, .07, "lit", 34, 5)
    for i, (x, y) in enumerate(((3.7, 9.2), (6.5, 11.4), (9.5, 11.4), (12.3, 9.2))): pad(f"toe_{i}", x, y, 1.45, (.92, 1.1, .5)); m.lathe(f"toe_{i}", (x, y, 9.0), (x, y, 7.8), [(0, 0), (1.6, 0), (1.75, .2), (1.75, .8), (1.4, 1.1), (0, 1.1)], "gun", 20); m.torus(f"toe_{i}", (x, y, 8.2), "z", 1.74, .05, "lit", 22, 5); m.cable("root", [(8 + (x - 8) * .45, 5.4 + (y - 5.4) * .5, 8.8), (8 + (x - 8) * .75, 5.4 + (y - 5.4) * .78, 9.1), (x, y, 8.8)], .32, "steel", 8, 3); m.cyl(f"toe_{i}", (x, y + 1.3, 8.2), (x, y + 2.5, 7.6), .22, "own", r2=.05, n=8)
    return m

# ---- The Kiln Frame -------------------------------------------------------------------------------------------------
@designs.model
def kiln_heart():
    """A small furnace that beats: bars over a fire, two stacks and a flywheel."""
    m = Model("kiln_heart", size=512); slab(m, "root", 3.0, 2.8, 13.0, 11.4, 6.2, 10.2, "own", 1.4, .2, inset=(.4, .35), seams=(("x", 4.6), ("x", 11.4))); slab(m, "root", 4.4, 4.0, 11.6, 10.2, 5.7, 6.4, "dark", .9, .12); slab(m, "core", 5.1, 4.7, 10.9, 9.5, 5.6, 5.9, "lit", .5, .04)
    for i in range(5): m.cyl("root", (5.4 + i * 1.3, 4.3, 5.4), (5.4 + i * 1.3, 9.9, 5.4), .22, "gun", n=9)
    for x in (5.0, 11.0): m.lathe("root", (x, 11.2, 8.6), (x, 15.0, 8.6), [(0, 0), (1.0, 0), (1.0, .4), (.75, .7), (.75, 3.0), (.95, 3.2), (.95, 3.7), (.6, 3.7), (.6, 2.2), (0, 2.2)], "gun", 20); m.cyl("root", (x, 13.6, 8.6), (x, 13.8, 8.6), .6, "lit", n=14)
    m.torus("wheel", (8, 7.1, 11.0), "z", 2.6, .4, "steel", 30, 8); m.spin(5, lambda: m.box("wheel", (7.75, 7.1, 10.8), (8.25, 9.6, 11.2), "gun", .08), centre=(8, 7.1, 8)); m.cyl("wheel", (8, 7.1, 10.2), (8, 7.1, 11.5), .6, "gold", n=16, bev=.08); [m.bolt("root", (x, y, 6.2), "-z", .32) for x in (3.9, 12.1) for y in (4.0, 10.2)]
    return m

@designs.model
def kiln_fists():
    """A gauntlet like a drop hammer."""
    m = Model("kiln_fists", size=512); slab(m, "fist", 3.4, 1.6, 12.6, 6.6, 4.6, 11.4, "own", 1.2, .24, inset=(.45, .4)); [m.box("fist", (3.9 + i * 2.15, 1.1, 5.2), (5.7 + i * 2.15, 2.2, 10.8), "gun", .2) for i in range(4)]; [m.box("fist", (4.6 + i * 2.15, 1.0, 6.0), (5.0 + i * 2.15, 1.14, 10.0), "lit", 0) for i in range(4)]
    m.lathe("root", (8, 6.4, 8), (8, 14.2, 8), [(0, 0), (2.9, 0), (3.2, .3), (3.2, 2.0), (2.7, 2.4), (2.7, 5.2), (3.3, 5.6), (3.3, 7.2), (2.9, 7.6), (0, 7.6)], "gun", 30, seams=(("y", 10.2),)); m.torus("root", (8, 9.0, 8), "y", 2.76, .1, "lit", 34, 5); m.torus("root", (8, 11.4, 8), "y", 2.76, .1, "lit", 34, 5)
    for x in (3.6, 12.4): m.cyl("root", (x, 9.6, 8), (x, 14.0, 8), .85, "own", n=16, bev=.12); m.cyl("fist", (x, 5.6, 8), (x, 10.0, 8), .45, "steel", n=12)
    m.box("fist", (4.6, 4.0, 4.44), (11.4, 4.5, 4.7), "lit", 0)
    return m

@designs.model
def kiln_striders():
    """An iron boot on two springs."""
    m = Model("kiln_striders", size=512); m.prism("root", [(1.8, 1.4), (1.6, 2.6), (3.2, 4.4), (6.4, 5.6), (6.4, 8.0), (12.6, 8.0), (13.2, 5.0), (13.2, 1.4)], "zy", 4.6, 11.4, "own", .26, inset=(.4, .35)); m.box("root", (4.3, .8, 1.9), (11.7, 1.7, 13.4), "gun", .2); m.box("root", (4.52, 3.0, 7.4), (4.66, 3.5, 12.0), "lit", 0); m.box("root", (11.34, 3.0, 7.4), (11.48, 3.5, 12.0), "lit", 0)
    m.lathe("shaft", (8, 7.6, 9.4), (8, 14.8, 9.4), [(0, 0), (2.2, 0), (2.2, 1.2), (1.9, 1.5), (2.5, 3.6), (2.9, 6.4), (2.6, 7.0), (0, 7.0)], "gun", 26, seams=(("y", 11.6),)); m.torus("shaft", (8, 13.4, 9.4), "y", 2.85, .1, "lit", 30, 5)
    for x in (4.9, 11.1): m.cyl("root", (x, 6.8, 9.4), (x, 13.2, 9.4), .3, "steel", n=10); [m.torus("shaft", (x, 7.6 + k * .75, 9.4), "y", .62, .17, "own" if k % 2 else "gold", 16, 6) for k in range(7)]
    [m.box("root", (5.2 + i * 2.0, .5, 2.4), (6.6 + i * 2.0, .9, 3.6), "dark", .1) for i in range(3)]
    return m
