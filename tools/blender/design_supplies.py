"""Grenades, medicine, boosters and street food. What they do is in weapon/Grenade.java and item/Supply.java."""
import math
import designs
from kit import Model


# ---- Grenades --------------------------------------------------------------------------------------------------------
def head(m, y, lamp, r=1.15):
    """The fuse on top: a neck, a lever along the side, a ring to pull, and a light that says which kind it is."""
    m.lathe("root", (8, y, 8), (8, y + 3, 8), [(0, 0), (r, 0), (r, .5), (r - .25, .7), (r - .25, 1.5), (r - .05, 1.7), (r - .05, 2.3), (r - .4, 2.6), (0, 2.6)], "gun", 14); m.torus("root", (8, y + 1.1, 8), "y", r - .2, .10, lamp, 18, 5)
    m.prism("root", [(8 - .2, y + 2.35), (8 + .6, y + 2.95), (8 + 1.9, y + 2.55), (8 + 3.1, y + .7), (8 + 3.45, y - 2.7), (8 + 3.1, y - 2.8), (8 + 2.7, y + .5), (8 + 1.6, y + 2.05), (8, y + 1.9)], "xy", 7.45, 8.55, "steel", .07)
    m.torus("root", (6.1, y + 1.75, 8), "z", .78, .13, "steel", 18, 6); m.cyl("root", (6.8, y + 1.95, 8), (7.7, y + 1.95, 8), .14, "steel", n=8)

@designs.model
def frag_grenade():
    """A ball of steel segments with red light between them."""
    m = Model("frag_grenade", size=512); lamp = "lit:red"; m.ball("root", (8, 6.6, 8), 2.75, lamp, 20, 14)
    for k, (y0, y1, r0, r1) in enumerate(((3.35, 4.55, 1.55, 2.62), (4.85, 6.4, 2.85, 3.15), (6.75, 8.3, 3.15, 2.85), (8.6, 9.8, 2.62, 1.55))):
        def plate(): m.loft("root", [[(8 + r * math.cos(t), y, 8 + r * math.sin(t)) for r, y, t in ((r0, y0, -.34), (r0 - .75, y0 + .05, -.34), (r0 - .75, y0 + .05, .34), (r0, y0, .34))], [(8 + r * math.cos(t), y, 8 + r * math.sin(t)) for r, y, t in ((r1, y1, -.34), (r1 - .75, y1 - .05, -.34), (r1 - .75, y1 - .05, .34), (r1, y1, .34))]], "gun", bevel=.07)
        m.spin(8, plate, "y", (8, 8, 8), 22.5 * (k % 2))
    m.lathe("root", (8, 3.0, 8), (8, 4, 8), [(0, 0), (1.3, 0), (1.55, .3), (1.55, .7), (0, .7)], "dark", 14); head(m, 9.5, lamp); return m

@designs.model
def flash_grenade():
    """A slim can full of holes, with white light inside."""
    m = Model("flash_grenade", size=512); lamp = "lit:white"; m.cyl("root", (8, 3.2, 8), (8, 10.2, 8), 1.55, lamp, n=18)
    c = m.lathe("root", (8, 2.6, 8), (8, 10.6, 8), [(1.7, .5), (1.95, .5), (1.95, 7.5), (1.7, 7.5)], "ceramic", 24, True)
    m.cut(c, *[m.cyl("root", (8, y, 8), (8 + 4 * math.cos(t), y, 8 + 4 * math.sin(t)), .42, "dark", n=12) for y in (4.8, 6.6, 8.4) for t in (math.tau * i / 6 + (.52 if y == 6.6 else 0) for i in range(6))])
    for y in (2.6, 9.7): m.lathe("root", (8, y, 8), (8, y + 1, 8), [(0, 0), (1.9, 0), (2.15, .25), (2.15, .75), (1.9, 1), (0, 1)], "dark", 24)
    head(m, 10.5, lamp); return m

@designs.model
def emp_grenade():
    """Two halves held apart, with a ring of charge between them."""
    m = Model("emp_grenade", size=512); lamp = "lit:cyan"; m.cyl("root", (8, 4, 8), (8, 9.4, 8), 1.0, "brass", n=16); m.torus("root", (8, 6.7, 8), "y", 1.9, .30, lamp, 28, 8, glow=.3)
    for i in range(7): m.torus("root", (8, 5.5 + i * .4, 8), "y", 1.08, .14, "gold", 18, 5)
    m.cyl("root", (8, 3.0, 8), (8, 4.4, 8), 1.6, "gun", r2=2.9, n=8, start=22.5); m.cyl("root", (8, 4.3, 8), (8, 5.35, 8), 3.0, "gun", n=8, bev=.12, start=22.5); m.lathe("root", (8, 8.05, 8), (8, 11, 8), [(0, 0), (2.85, 0), (3.0, .45), (2.7, 1.55), (1.6, 2.35), (0, 2.35)], "gun", 8, start=22.5)
    m.spin(4, lambda: (m.box("root", (7.6, 4.6, 10.4), (8.4, 8.8, 11.0), "steel", .12), m.box("root", (7.88, 5.4, 10.98), (8.12, 8.0, 11.06), lamp, 0)), "y", (8, 8, 8), 0); head(m, 10.2, lamp); return m

@designs.model
def fire_grenade():
    """A flask of burning gel in a cage."""
    m = Model("fire_grenade", size=512); lamp = "lit:hot"; m.lathe("root", (8, 3.4, 8), (8, 10.4, 8), [(0, 0), (1.7, 0), (2.15, .6), (2.15, 5.2), (1.5, 6.4), (0, 6.4)], "liquid:hot", 22)
    m.lathe("root", (8, 2.6, 8), (8, 4, 8), [(0, 0), (2.2, 0), (2.5, .3), (2.5, 1.2), (2.3, 1.5), (0, 1.5)], "dark", 16); m.spin(5, lambda: m.prism("root", [(2.35, 3.6), (2.35, 8.6), (1.6, 10.0), (1.2, 10.0), (1.2, 9.6), (2.0, 8.3), (2.0, 3.6)] and [(10.2, 3.6), (10.55, 3.8), (10.55, 8.5), (9.7, 9.9), (9.2, 9.9), (9.2, 9.5), (10.2, 8.3)], "xy", 7.72, 8.28, "steel", .08), "y", (8, 8, 8), 18)
    m.torus("root", (8, 6.4, 8), "y", 2.42, .16, "steel", 26, 6); m.lathe("root", (8, 9.5, 8), (8, 10.6, 8), [(0, 0), (1.6, 0), (1.7, .2), (1.4, 1), (0, 1)], "dark", 16); m.mirror(lambda: m.prism("root", [(6.9, 4.4), (8, 6.0), (9.1, 4.4)], "xy", 5.44, 5.56, "matred", .02), "z"); head(m, 10.3, lamp); return m

@designs.model
def smoke_grenade():
    """A tall can with a band of colour and vents on top."""
    m = Model("smoke_grenade", size=512); lamp = "lit:pale"; m.lathe("root", (8, 2.4, 8), (8, 10.4, 8), [(0, 0), (2.0, 0), (2.2, .2), (2.2, 6.9), (2.0, 7.2), (0, 7.2)], "mid", 26); m.lathe("root", (8, 4.4, 8), (8, 8, 8), [(2.1, 0), (2.27, 0), (2.27, 1.5), (2.1, 1.5)], "ceramic", 26, True); m.torus("root", (8, 6.35, 8), "y", 2.22, .06, lamp, 26, 5)
    c = m.lathe("root", (8, 9.4, 8), (8, 11, 8), [(0, 0), (2.3, 0), (2.4, .15), (2.4, 1.0), (1.9, 1.4), (0, 1.4)], "dark", 26); m.cut(c, *[m.cyl("root", (8 + 1.55 * math.cos(t), 10, 8 + 1.55 * math.sin(t)), (8 + 1.55 * math.cos(t), 12, 8 + 1.55 * math.sin(t)), .32, "dark", n=10) for t in (math.tau * i / 6 + .52 for i in range(6))])
    for y in (3.1, 3.5): m.torus("root", (8, y, 8), "y", 2.2, .07, "dark", 26, 5)
    head(m, 10.7, lamp, 1.0); return m

@designs.model
def seeker_grenade():
    """It has an eye, and little wings."""
    m = Model("seeker_grenade", size=512); lamp = "lit:magenta"; m.lathe("root", (8, 8, 3.2), (8, 8, 13), [(0, .5), (.9, .5), (1.0, .1), (1.6, 0), (2.3, .9), (2.6, 2.2), (2.6, 5.6), (2.1, 7.4), (1.2, 8.3), (0, 8.3)], "gun", 10, start=18)
    m.cyl("root", (8, 8, 3.55), (8, 8, 3.75), 1.0, "void", n=20); m.torus("root", (8, 8, 3.5), "z", .98, .10, lamp, 22, 6); m.ball("root", (8, 8, 3.85), .5, lamp, 14, 8); m.torus("root", (8, 8, 7.0), "z", 2.6, .09, lamp, 10, 5)
    m.spin(4, lambda: (m.prism("root", [(6.6, 10.3), (9.4, 13.2), (11.6, 13.2), (11.0, 10.0)], "zy", 7.8, 8.2, "steel", .08), m.box("root", (7.76, 13.1, 9.6), (8.24, 13.32, 11.5), lamp, 0)), "z", (8, 8, 8), 45); m.lathe("root", (8, 8, 11.2), (8, 8, 12.8), [(0, 0), (1.1, 0), (1.4, 1.1), (1.2, 1.2), (.9, .7), (0, .7)], "dark", 14); m.cyl("root", (8, 8, 11.9), (8, 8, 12.0), .85, lamp, n=14); return m


# ---- Medicine --------------------------------------------------------------------------------------------------------
@designs.model
def first_aid():
    """An inhaler: press the red cartridge down and breathe in."""
    m = Model("first_aid", size=512); m.prism("root", [(6.0, 2.6), (6.0, 9.6), (6.5, 10.2), (10.0, 10.2), (10.6, 9.6), (10.6, 3.2), (10.0, 2.6)], "zy", 6.2, 9.8, "ceramic", .22, inset=(.5, .3), seams=(("y", 8.8),))
    m.prism("root", [(6.4, 2.6), (6.4, 5.6), (4.0, 5.0), (2.4, 4.5), (2.4, 2.4), (4.4, 2.2)], "zy", 6.6, 9.4, "ceramic", .22); m.box("root", (6.9, 2.6, 2.3), (9.1, 4.3, 2.5), "void", .06); m.prism("root", [(2.5, 2.2), (2.5, 4.75), (3.0, 4.9), (3.0, 2.1)], "zy", 6.45, 9.55, "rubber", .1)
    m.lathe("root", (8, 9.8, 8.3), (8, 14, 8.3), [(0, 0), (1.35, 0), (1.35, 3.0), (1.15, 3.5), (0, 3.5)], "liquid:red", 20); m.lathe("root", (8, 12.4, 8.3), (8, 14.2, 8.3), [(0, 0), (1.5, 0), (1.55, .15), (1.55, 1.2), (1.3, 1.5), (0, 1.5)], "steel", 20); m.torus("root", (8, 10.35, 8.3), "y", 1.4, .16, "dark", 22, 6)
    for s in (0, 1):
        x = 9.78 if s else 6.12; [m.prism("root", [(6.9, y), (8.4, y + .9), (9.9, y), (9.9, y + .45), (8.4, y + 1.35), (6.9, y + .45)], "zy", x, x + .1, "lit:red", 0) for y in (5.6, 6.7)]
    return m

@designs.model
def slow_fix():
    """A pen with a green window. It works slowly, but for a long time."""
    m = Model("slow_fix", size=512); m.lathe("root", (8, 1.2, 8), (8, 15, 8), [(0, 0), (.16, 0), (.16, 1.4), (.5, 1.5), (.6, 2.1), (1.0, 2.6), (1.25, 3.4), (1.25, 5.0), (0, 5.0)], "steel", 18); m.cyl("root", (8, 6.0, 8), (8, 10.4, 8), 1.0, "liquid:green", n=20)
    c = m.lathe("root", (8, 5.8, 8), (8, 11, 8), [(1.05, 0), (1.35, 0), (1.35, 4.8), (1.05, 4.8)], "ceramic", 24, True); m.cut(c, *[m.box("root", (8 + s * .5, 6.7, 5), (8 + s * .5 + .01, 6.8, 5.1), "dark", 0) for s in (0,)], m.box("root", (7.3, 6.7, 5), (8.7, 9.7, 11), "dark", 0), m.box("root", (5, 6.7, 7.3), (11, 9.7, 8.7), "dark", 0))
    m.lathe("root", (8, 10.4, 8), (8, 15, 8), [(0, 0), (1.45, 0), (1.5, .15), (1.5, 1.1), (1.2, 1.4), (.55, 1.5), (.55, 2.8), (0, 2.8)], "gun", 20); m.lathe("root", (8, 13.0, 8), (8, 14.2, 8), [(0, 0), (1.2, 0), (1.3, .12), (1.3, .5), (1.2, .62), (0, .62)], "gun", 20); m.torus("root", (8, 11.0, 8), "y", 1.5, .07, "lit:green", 22, 5); return m


# ---- Boosters: the same flat pack, each with its own light and a sign on it ----------------------------------------------
def booster(name, lamp, sign):
    m = Model(name, size=512); m.prism("root", [(4.6, 3.4), (4.6, 11.4), (5.4, 12.2), (10.6, 12.2), (11.4, 11.4), (11.4, 3.4), (10.6, 2.6), (5.4, 2.6)], "xy", 6.7, 9.3, "polymer", .16, inset=(.4, .3)); m.prism("root", [(5.3, 9.0), (5.3, 11.1), (5.8, 11.6), (10.2, 11.6), (10.7, 11.1), (10.7, 9.0)], "xy", 6.5, 9.5, "gun", .1, inset=(.2, .18))
    for x in (6.35, 8.0, 9.65): m.lathe("root", (x, 11.9, 8), (x, 15, 8), [(0, 0), (.62, 0), (.62, 1.9), (.5, 2.2), (0, 2.2)], "liquid:" + lamp, 14); m.lathe("root", (x, 11.7, 8), (x, 12.6, 8), [(0, 0), (.78, 0), (.82, .1), (.82, .55), (.74, .65), (0, .65)], "steel", 14); m.lathe("root", (x, 13.7, 8), (x, 14.6, 8), [(0, 0), (.7, 0), (.7, .5), (.3, .8), (0, .8)], "steel", 14)
    for z in (6.62, 9.38): m.prism("root", [(5.5, 3.7), (5.5, 8.1), (5.9, 8.5), (10.1, 8.5), (10.5, 8.1), (10.5, 3.7), (10.1, 3.3), (5.9, 3.3)], "xy", z - .06, z + .06, "void", .03)
    for z in (6.5, 9.42): sign(m, "lit:" + lamp, z, z + .08)
    m.box("root", (5.8, 10.0, 6.44), (10.2, 10.25, 6.56), "lit:" + lamp, 0); return m
@designs.model
def health_booster(): return booster("health_booster", "green", lambda m, l, a, b: (m.box("root", (7.55, 4.3, a), (8.45, 7.5, b), l, 0), m.box("root", (6.4, 5.45, a), (9.6, 6.35, b), l, 0)))
@designs.model
def ram_jolt(): return booster("ram_jolt", "cyan", lambda m, l, a, b: (m.box("root", (6.8, 4.8, a), (9.2, 7.0, b), l, 0), [m.box("root", (6.95 + i * .75, y, a), (7.25 + i * .75, y + .45, b), l, 0) for i in range(3) for y in (4.15, 7.2)]))
@designs.model
def sprint_booster(): return booster("sprint_booster", "yellow", lambda m, l, a, b: m.prism("root", [(8.7, 7.9), (6.6, 5.7), (7.8, 5.7), (7.2, 3.9), (9.4, 6.2), (8.2, 6.2)], "xy", a, b, l, 0))
@designs.model
def red_haze(): return booster("red_haze", "ember", lambda m, l, a, b: [m.prism("root", [(8 + 1.9 * math.cos(t + d) if r else 8 + .75 * math.cos(t + d), 5.9 + (1.9 if r else .75) * math.sin(t + d)) for r, d in ((0, -.6), (1, 0), (0, .6))], "xy", a, b, l, 0) for t in (math.tau * i / 5 + math.pi / 2 for i in range(5))])


# ---- Street food -----------------------------------------------------------------------------------------------------
@designs.model
def noodle_cup():
    m = Model("noodle_cup", size=512); m.lathe("root", (8, 2.6, 8), (8, 9.4, 8), [(0, 0), (2.4, 0), (2.5, .15), (3.55, 5.9), (3.75, 6.1), (3.75, 6.4), (3.3, 6.4), (3.2, 5.6), (0, 5.4)], "paper", 28); m.lathe("root", (8, 4.6, 8), (8, 7.4, 8), [(2.80, 0), (3.02, 0), (3.36, 1.9), (3.14, 1.9)], "ink", 28, True); m.cyl("root", (8, 7.9, 8), (8, 8.35, 8), 3.2, "broth", n=26)
    for i in range(9): t = i * 2.4; r = .5 + (i % 4) * .62; m.torus("root", (8 + .8 * math.cos(t), 8.4 + (i % 3) * .16, 8 + .8 * math.sin(t)), (.12 * math.sin(t), 1, .12 * math.cos(t)), 1.0 + r * .5, .19, "noodle", 20, 6)
    m.ball("root", (6.5, 8.9, 6.9), .95, "ceramic", 14, 8, (1, .5, 1)); m.ball("root", (6.5, 9.25, 6.9), .5, "cheese", 12, 7, (1, .5, 1))
    for i in range(3): m.box("root", (8.6 + i * .5, 8.7 + i * .1, 9.0 - i * .4), (9.0 + i * .5, 9.2 + i * .1, 9.4 - i * .4), "leaf", .06)
    m.cyl("root", (9.6, 8.2, 7.4), (12.6, 14.2, 5.4), .2, "wood", r2=.15, n=8); m.cyl("root", (9.0, 8.2, 6.8), (11.6, 14.4, 4.4), .2, "wood", r2=.15, n=8); return m

@designs.model
def street_burger():
    m = Model("street_burger", size=512); m.lathe("root", (8, 3.0, 8), (8, 5, 8), [(0, 0), (3.2, 0), (3.6, .4), (3.6, 1.1), (3.3, 1.5), (0, 1.5)], "bun", 24); m.lathe("root", (8, 4.6, 8), (8, 6, 8), [(0, 0), (3.5, 0), (3.75, .3), (3.75, .8), (3.5, 1.1), (0, 1.1)], "meat", 20); m.box("root", (4.9, 5.75, 4.9), (11.1, 6.05, 11.1), "cheese", .1, turn=((8, 6, 8), (0, 20, 0)))
    m.lathe("root", (8, 6.0, 8), (8, 7, 8), [(0, .1), (3.4, 0), (3.95, .15), (3.95, .4), (3.4, .5), (0, .5)], "leaf", 13); m.lathe("root", (8, 6.45, 8), (8, 8, 8), [(0, 0), (3.4, 0), (3.65, .25), (3.65, .7), (3.4, .9), (0, .9)], "meat", 20); m.lathe("root", (8, 7.3, 8), (8, 11, 8), [(0, 0), (3.4, 0), (3.7, .4), (3.5, 1.5), (2.7, 2.5), (1.5, 3.05), (0, 3.2)], "bun", 24)
    for i in range(16): t = i * 2.4; r = .55 * math.sqrt(i + .5); m.ball("root", (8 + r * math.cos(t), 10.45 - r * r * .155, 8 + r * math.sin(t)), .2, "paper", 8, 5, (1, .6, 1))
    return m

@designs.model
def volt_cola():
    m = Model("volt_cola", size=512); m.lathe("root", (8, 2.6, 8), (8, 12, 8), [(0, .25), (1.6, .25), (1.75, 0), (1.95, 0), (2.35, .6), (2.35, 8.3), (1.95, 9.1), (1.95, 9.3), (1.8, 9.3), (1.75, 9.1), (0, 9.1)], "gun", 28); m.lathe("root", (8, 4.0, 8), (8, 11, 8), [(2.25, 0), (2.39, 0), (2.39, 5.8), (2.25, 5.8)], "ink", 28, True); m.torus("root", (8, 4.0, 8), "y", 2.38, .06, "lit:yellow", 28, 5); m.torus("root", (8, 9.8, 8), "y", 2.38, .06, "lit:yellow", 28, 5)
    for z, s in ((5.52, 1), (10.48, -1)): m.prism("root", [(8 + s * .75, 9.0), (8 - s * 1.15, 6.7), (8 - s * .1, 6.7), (8 - s * .65, 4.8), (8 + s * 1.25, 7.2), (8 + s * .2, 7.2)], "xy", z - .12, z + .12, "lit:yellow", .02)
    m.box("root", (7.5, 11.7, 6.6), (8.5, 11.85, 8.5), "steel", .05); m.cyl("root", (8, 11.6, 8.2), (8, 11.95, 8.2), .22, "steel", n=10); return m

@designs.model
def street_skewer():
    m = Model("street_skewer", size=512); m.cyl("root", (8, 1.2, 8), (8, 14.8, 8), .2, "wood", r2=.1, n=8)
    for i, (y, h, r, k) in enumerate(((4.6, 1.5, 1.5, "meat"), (6.2, .8, 1.35, "leaf"), (7.1, 1.5, 1.55, "meat"), (8.7, .8, 1.3, "cheese"), (9.6, 1.5, 1.5, "meat"), (11.2, .8, 1.25, "leaf"), (12.1, 1.3, 1.3, "meat"))): m.box("root", (8 - r, y, 8 - r * .85), (8 + r, y + h, 8 + r * .85), k, .28, seg=2, turn=((8, y, 8), (0, 17 * i, 0)))
    return m
