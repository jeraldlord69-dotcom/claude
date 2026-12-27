"""Ashwing, the moth made of light that lives on a shard, and the Lampguard armour she builds. What they do is in cyberware/Guest.java. All of it is our own design."""
import math
import designs
from kit import Model
from design_limbs import cuff, plate, piston
LAMP = "lit:amber_light"

@designs.model
def ashwing_shard():
    """A smoked glass slip in a brass frame, with a folded moth of light in it."""
    m = Model("ashwing_shard", size=512)
    m.prism("root", [(5.0, 2.6), (5.0, 12.0), (6.4, 13.6), (9.6, 13.6), (11.0, 12.0), (11.0, 2.6)], "xy", 7.45, 8.55, "dark", .12, inset=(.25, .2)); m.prism("root", [(5.7, 4.6), (5.7, 11.7), (6.7, 12.9), (9.3, 12.9), (10.3, 11.7), (10.3, 4.6)], "xy", 7.3, 8.7, "void", .06)
    for x0, x1 in ((4.75, 5.15), (10.85, 11.25)): m.box("root", (x0, 3.0, 7.2), (x1, 11.8, 8.8), "brass", .08)
    m.box("root", (5.2, 3.5, 7.25), (10.8, 4.0, 8.75), "brass", .08)
    for z in (7.2, 8.72):
        for s in (-1, 1): m.prism("root", [(8 + s * .3, 11.0), (8 + s * 1.5, 10.0), (8 + s * 1.95, 7.6), (8 + s * 1.5, 5.9), (8 + s * .55, 5.4), (8 + s * .22, 7.4)], "xy", z, z + .08, LAMP, 0)
        m.box("root", (7.9, 5.6, z), (8.1, 11.4, z + .08), "lit:white", 0)
        for s in (-1, 1): m.prism("root", [(8 + s * .1, 11.2), (8 + s * .95, 12.3), (8 + s * 1.05, 12.2), (8 + s * .2, 11.05)], "xy", z, z + .08, LAMP, 0)
    for i in range(5): m.box("root", (5.6 + i * 1.0, 1.5, 7.62), (6.2 + i * 1.0, 2.8, 8.38), "gold", .06)
    return m

@designs.model
def ashwing():
    """Two pairs of broad pale wings with lit veins and an eye spot, a soft round body, and feathered feelers."""
    m = Model("ashwing", size=512)
    for z, r, y in ((6.2, 1.15, 8.15), (7.6, 1.3, 8.2), (9.0, 1.1, 8.0), (10.2, .9, 7.9), (11.3, .62, 7.8)): m.ball("root", (8, y, z), r, "paper", 14, 9, (1, .9, .95))
    for z in (8.4, 9.65, 10.8): m.torus("root", (8, 7.95, z), "z", .82 if z < 10 else .6, .1, LAMP, 18, 5)
    m.ball("root", (8, 8.3, 4.95), .82, "bone", 14, 9)
    for s in (-1, 1):
        m.ball("root", (8 + s * .55, 8.45, 4.45), .3, LAMP, 10, 7); m.cable("root", [(8 + s * .3, 8.9, 4.5), (8 + s * 1.0, 10.0, 3.6), (8 + s * 2.1, 10.6, 3.2)], .07, "brass", 6, 3)
        for k in range(5): t = k / 4; x, y, z = 8 + s * (.75 + 1.25 * t), 9.6 + .95 * t, 3.85 - .6 * t; m.box("root", (min(x, x + s * .05), y - .42 + .2 * t, z - .04), (max(x, x + s * .05), y + .42 - .2 * t, z + .04), "bone", 0)
    def wing(bone, s, points, veins, spot):
        X = lambda x: 8 + s * x; m.prism(bone, [(X(x), z) for x, z in points], "xz", 8.0, 8.14, "lit:amber_light", 0)
        inner = [(x * .93 + .25, z * .93 + spot[1] * .07) for x, z in points]; m.prism(bone, [(X(x), z) for x, z in inner], "xz", 7.96, 8.18, "bun", 0)
        for a, b in veins:
            dx, dz = b[0] - a[0], b[1] - a[1]; l = math.hypot(dx, dz); nx, nz = -dz / l * .07, dx / l * .07
            m.prism(bone, [(X(a[0] + nx), a[1] + nz), (X(b[0] + nx * .4), b[1] + nz * .4), (X(b[0] - nx * .4), b[1] - nz * .4), (X(a[0] - nx), a[1] - nz)], "xz", 7.9, 8.24, LAMP, 0)
        m.cyl(bone, (X(spot[0]), 7.88, spot[1]), (X(spot[0]), 8.26, spot[1]), spot[2], "void", n=18); m.cyl(bone, (X(spot[0]), 7.84, spot[1]), (X(spot[0]), 8.30, spot[1]), spot[2] * .55, LAMP, n=16)
    for s, e in ((-1, "l"), (1, "r")):
        wing("wing_" + e, s, [(.7, 6.4), (3.4, 3.2), (7.0, 1.6), (9.6, 2.0), (9.9, 3.6), (9.0, 5.8), (7.6, 7.6), (4.6, 8.8), (1.0, 8.6)], [((.9, 7.0), (8.9, 2.6)), ((.9, 7.4), (8.6, 5.4)), ((.9, 7.8), (6.6, 7.7))], (6.3, 4.6, .8))
        wing("tail_" + e, s, [(.7, 8.4), (4.4, 9.0), (6.6, 10.4), (6.9, 12.4), (5.6, 14.2), (3.6, 14.4), (2.2, 12.6), (.9, 10.4)], [((.9, 8.9), (5.9, 11.0)), ((.9, 9.2), (5.0, 13.4)), ((.9, 9.6), (3.2, 13.4))], (4.6, 11.6, .6))
    return m


# ---- The Lampguard: a lamplighter's armour grown to the size of a house front ----------------------------------------------
@designs.model
def lamp_chest():
    m = Model("lamp_chest", "body", 512)
    m.prism("part", [(3.2, 9.4), (2.4, 14.0), (2.2, 18.8), (3.4, 20.9), (12.6, 20.9), (13.8, 18.8), (13.6, 14.0), (12.8, 9.4)], "xy", 4.6, 11.4, "mid", .3, inset=(1.0, .8), seams=(("y", 12.6),))
    m.cyl("part", (8, 15.6, 5.2), (8, 15.6, 3.5), 3.0, "dark", n=8, start=22.5, bev=.15); m.cyl("part", (8, 15.6, 3.7), (8, 15.6, 3.3), 2.25, LAMP, n=24); m.torus("part", (8, 15.6, 3.3), "z", 2.45, .28, "brass", 26, 8)
    for k in range(4): a = math.pi * k / 4; m.cyl("part", (8 + 2.4 * math.cos(a), 15.6 + 2.4 * math.sin(a), 3.05), (8 - 2.4 * math.cos(a), 15.6 - 2.4 * math.sin(a), 3.05), .13, "brass", n=6)
    for i in range(3): m.mirror(lambda i=i: plate(m, "part", [(8.3, 9.0 + i * 1.15), (8.3, 10.3 + i * 1.15), (12.7 + i * .2, 10.6 + i * 1.15), (12.5 + i * .2, 9.3 + i * 1.15)], "xy", 4.0 - i * .12, 4.9, "slab", .08, (.15, .15)))
    m.mirror(lambda: (plate(m, "part", [(10.9, 17.4), (11.0, 20.4), (13.4, 20.6), (14.0, 18.6), (13.7, 16.8)], "xy", 3.7, 4.8, "slab", .1, (.25, .25)), m.box("part", (11.6, 18.55, 3.62), (13.4, 18.75, 3.74), LAMP, 0)))
    m.box("part", (4.4, 11.0, 11.2), (11.6, 20.0, 13.2), "dark", .3, seams=(("y", 14.0), ("y", 17.0)))      # a stove on the back, with two chimneys
    for x in (5.6, 10.4): m.cyl("part", (x, 18.5, 12.6), (x, 24.4, 13.2), .95, "gun", n=14); m.lathe("part", (x, 24.2, 13.2), (x, 25.4, 13.2), [(0, .3), (.7, .3), (.7, 0), (1.25, 0), (1.25, .9), (.8, 1.0), (.8, .5), (0, .5)], "brass", 14); m.cyl("part", (x, 24.7, 13.2), (x, 24.95, 13.2), .72, "lit:hot", n=14)
    for i in range(4): m.box("part", (5.4, 12.0 + i * .8, 13.1), (10.6, 12.35 + i * .8, 13.3), LAMP, 0)
    return m

@designs.model
def lamp_head():
    m = Model("lamp_head", "body", 512)
    m.lathe("part", (8, 19.6, 8), (8, 30, 8), [(0, 0), (4.6, 0), (5.5, .7), (5.6, 5.6), (5.0, 7.4), (3.2, 8.7), (0, 9.2)], "mid", 8, start=22.5); m.lathe("part", (8, 19.2, 8), (8, 21, 8), [(4.8, 0), (6.3, 0), (6.5, .5), (6.2, 1.2), (4.9, 1.2)], "brass", 8, True, start=22.5)
    m.prism("part", [(3.6, 23.4), (3.9, 25.6), (12.1, 25.6), (12.4, 23.4), (10.2, 22.9), (5.8, 22.9)], "xy", 2.35, 3.6, "void", .06); m.prism("part", [(4.3, 24.1), (4.4, 24.9), (11.6, 24.9), (11.7, 24.1)], "xy", 2.2, 2.5, LAMP, 0)
    m.prism("part", [(1.6, 25.6), (3.6, 27.2), (7.6, 27.4), (7.6, 26.6), (3.4, 25.2)], "zy", 3.2, 12.8, "slab", .1); m.lathe("part", (8, 28.4, 8), (8, 32, 8), [(0, 0), (1.5, 0), (1.5, .4), (1.0, .7), (1.0, 2.2), (1.4, 2.4), (.6, 3.1), (0, 3.1)], "brass", 12); m.cyl("part", (8, 29.3, 8), (8, 30.3, 8), 1.08, LAMP, n=12); return m

@designs.model
def lamp_arm():
    m = Model("lamp_arm", "body", 512)
    m.box("part", (6.4, 9.0, 5.4), (11.8, 19.0, 10.6), "dark", .4); m.lathe("part", (9.4, 17.6, 8), (9.4, 24.2, 8), [(0, 0), (4.0, 0), (4.5, .8), (4.4, 3.2), (3.2, 5.2), (0, 6.0)], "mid", 8, start=22.5)
    m.torus("part", (9.4, 18.6, 8), "y", 4.1, .26, "brass", 8, 8); m.cyl("part", (12.8, 20.4, 8), (14.1, 20.4, 8), 1.1, LAMP, n=16); m.torus("part", (13.6, 20.4, 8), "x", 1.2, .24, "brass", 18, 6)
    for z in (5.1, 10.9): piston(m, "part", (9.2, 17.8, z), (9.2, 13.4, z), .42, .5)
    m.box("part", (5.2, 8.0, 4.2), (13.0, 14.4, 11.8), "mid", .55, seams=(("y", 12.8),)); m.box("part", (5.0, 12.7, 4.0), (13.2, 12.95, 12.0), LAMP, .02)
    for z in (4.05, 11.75): plate(m, "part", [(6.4, 9.4), (6.4, 11.8), (7.0, 12.3), (11.2, 12.3), (11.8, 11.8), (11.8, 9.4)], "xy", z, z + .25, "slab", .05, (.08, .1))
    for i in range(4): z = 4.4 + i * 1.85; m.box("part", (5.6, 6.4, z), (12.4, 8.4, z + 1.6), "gun", .3)
    m.box("part", (4.2, 8.2, 5.6), (5.8, 11.0, 7.6), "gun", .3); return m

@designs.model
def lamp_leg():
    m = Model("lamp_leg", "body", 512)
    m.box("part", (5.4, 13.6, 5.2), (10.6, 20.0, 10.8), "dark", .5); plate(m, "part", [(5.4, 14.6), (5.2, 19.4), (10.8, 19.4), (10.6, 14.6), (9.4, 13.6), (6.6, 13.6)], "xy", 4.3, 5.4, "mid", .15, (.3, .25))
    m.cyl("part", (8, 13.6, 5.0), (8, 13.6, 3.8), 1.5, "brass", n=12, bev=.12); m.cyl("part", (8, 13.6, 3.9), (8, 13.6, 3.65), .85, LAMP, n=14)
    m.prism("part", [(4.6, 9.6), (5.0, 13.0), (11.0, 13.0), (11.4, 9.6)], "xy", 4.2, 11.8, "mid", .35, seams=(("y", 11.4),)); m.box("part", (4.4, 9.9, 4.0), (11.6, 10.15, 12.0), LAMP, .02)
    m.prism("part", [(1.8, 7.8), (1.8, 9.0), (4.2, 10.0), (12.4, 10.0), (12.8, 9.2), (12.8, 7.8)], "zy", 4.4, 11.6, "slab", .25)
    for x in (5.6, 8, 10.4): m.box("part", (x - .8, 7.9, 1.4), (x + .8, 9.1, 2.6), "gun", .2)
    return m
