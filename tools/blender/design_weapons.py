"""The guns, the katana and what guns throw out. Every gun points to low z. A side view is drawn as (z, y)."""
import math
from kit import Model
import designs


def barrel(m, bone, x, y, z0, z1, r, hole, mat, n=16, flare=0, deep=1.4):
    """A pipe you can look into, from its mouth at z0 back to z1."""
    m.lathe(bone, (x, y, z0), (x, y, z1), [(0, deep), (hole, deep), (hole, .06), (hole + .05, 0), (r + flare - .07, 0), (r + flare, .07), (r + flare, .55 if flare else .2), (r, .62 if flare else .3), (r, z1 - z0), (0, z1 - z0)], mat, n)
def grooves(m, target, xs, z0, z1, y0, y1, count, lean=.35, deep=.09, wide=.5):
    """Cuts slanted grooves into both sides of a part, for a hand to pull on."""
    step = (z1 - z0) / count; cuts = []
    for x, s in xs:
        for i in range(count):
            z = z0 + step * (i + .25); w = step * wide; a = m.prism(m.parts[target]["bone"], [(z, y0), (z + w, y0), (z + w + lean, y1), (z + lean, y1)], "zy", *sorted((x - s * deep, x + s * .5)), "dark", 0); cuts.append(a)
    m.cut(target, *cuts)
def strip(m, bone, x, s, z0, z1, y, tall=.09, mat="lit:amber_light", lean=0):
    """A hair-thin line of light set into a side."""
    m.prism(bone, [(z0, y), (z1, y), (z1 + lean, y + tall), (z0 + lean, y + tall)], "zy", *sorted((x - s * .06, x + s * .025)), mat, 0)
def rail(m, bone, z0, z1, y, count, wide=.62, mat="dark"):
    """A sight rail: a low bar with teeth."""
    m.prism(bone, [(8 - wide * .7, y - .1), (8 + wide * .7, y - .1), (8 + wide * .7, y + .1), (8 + wide, y + .18), (8 + wide, y + .24), (8 - wide, y + .24), (8 - wide, y + .18), (8 - wide * .7, y + .1)], "xy", z0, z1, mat, 0); step = (z1 - z0) / count
    for i in range(count): m.box(bone, (8 - wide, y + .2, z0 + step * (i + .22)), (8 + wide, y + .44, z0 + step * (i + .78)), mat, .05, limit=lambda e: abs((e.verts[0].co - e.verts[1].co).normalized().x) > .9)
def trigger(m, bone, z, y0, y1): m.prism(bone, [(z + .05, y1), (z - .32, y1), (z - .30, (y0 + y1) / 2 + .1), (z - .52, y0 + .18), (z - .44, y0), (z - .14, y0 + .12), (z + .08, (y0 + y1) / 2)], "zy", 7.74, 8.26, "soft", .07)
def guard(m, bone, z0, z1, y0, y1, wide=.42, t=.26):
    out = [(z0, y1), (z0 + .08, y0 + .75), (z0 + .5, y0 + .1), (z0 + 1.0, y0), (z1 - .5, y0), (z1, y0 + .3), (z1, y0 + .3 + t), (z1 - .55, y0 + t), (z0 + 1.05, y0 + t), (z0 + .62, y0 + .32), (z0 + t + .08, y0 + .85), (z0 + t, y1)]; m.prism(bone, out, "zy", 8 - wide, 8 + wide, "dark", .07)
def grip(m, y0, y1, z0, z1, wide=1.0, floor=None):
    """A shaped pistol grip with soft rubber sides. Drawn upright; its bone leans it back."""
    z = lambda t: z0 + (z1 - z0) * t; y = lambda t: y0 + (y1 - y0) * t
    m.prism("grip", [(z(.06), y(0)), (z(.0), y(.10)), (z(.10), y(.30)), (z(.02), y(.50)), (z(.12), y(.68)), (z(.06), y(.86)), (z(.12), y(1)), (z(.96), y(1)), (z(.92), y(.84)), (z(1.04), y(.60)), (z(1.05), y(.34)), (z(.98), y(.10)), (z(.98), y(0))], "zy", 8 - wide, 8 + wide, "polymer", .10, inset=(.42, .30))
    pad = [(z(.24), y(.10)), (z(.20), y(.16)), (z(.27), y(.34)), (z(.22), y(.50)), (z(.30), y(.68)), (z(.30), y(.76)), (z(.80), y(.80)), (z(.86), y(.62)), (z(.88), y(.36)), (z(.82), y(.12))]
    m.mirror(lambda: m.prism("grip", pad, "zy", 8 + wide - .16, 8 + wide + .07, "rubber", .06, inset=(.08, .10))); m.mirror(lambda: [m.bolt("grip", (8 + wide - .02, y(t), z(q)), "x", .19, .07) for t, q in ((.88, .52),)])


@designs.model
def pistol():
    m = Model("pistol", size=1024); m.away = {"slide": (0, 14, 0), "magazine": (0, -15, 0)}; lamp = "lit:amber_light"
    # Slide: a long wedge-sided block with slanted grooves, a cut-out for cases, and a line of light
    s = m.prism("slide", [(1.55, 9.62), (1.55, 10.7), (1.95, 11.42), (2.3, 11.55), (12.5, 11.55), (13.0, 11.2), (13.0, 9.32), (2.6, 9.32), (2.0, 9.42)], "zy", 6.93, 9.07, "gun", .07, inset=(.42, .26), seams=(("z", 4.05), ("z", 9.62)))
    grooves(m, s, ((6.93, -1), (9.07, 1)), 9.95, 12.55, 9.62, 11.0, 6); grooves(m, s, ((6.93, -1), (9.07, 1)), 2.25, 3.75, 9.72, 10.9, 4)
    m.cut(s, m.box("slide", (8.35, 10.62, 6.1), (9.6, 12.2, 8.75), "dark", 0)); m.box("slide", (8.1, 10.2, 6.0), (8.86, 11.3, 8.85), "steel", .16); m.cyl("slide", (8.42, 10.78, 6.12), (8.42, 10.78, 7.4), .5, "steel", n=12); m.box("slide", (8.8, 11.05, 8.2), (9.0, 11.36, 9.4), "soft", .04)
    for x, d in ((6.93, -1), (9.07, 1)): strip(m, "slide", x, d, 4.35, 9.3, 9.86, .08, lamp, .12)
    m.prism("slide", [(2.2, 11.5), (12.6, 11.5), (12.4, 11.74), (2.5, 11.74)], "zy", 7.45, 8.55, "dark", .06, seams=[("z", 4 + i * 1.3) for i in range(6)])
    m.prism("slide", [(2.3, 11.6), (3.15, 11.6), (3.05, 12.16), (2.75, 12.16)], "zy", 7.78, 8.22, "dark", .05); m.cyl("slide", (8, 11.98, 3.04), (8, 11.98, 3.10), .10, lamp, n=8)
    for x in (7.2, 8.36): m.prism("slide", [(11.35, 11.6), (12.6, 11.6), (12.5, 12.2), (11.9, 12.2)], "zy", x, x + .44, "dark", .06); m.cyl("slide", (x + .22, 12.0, 12.52), (x + .22, 12.0, 12.6), .09, lamp, n=8)
    m.prism("slide", [(12.95, 9.9), (13.35, 10.0), (13.5, 10.6), (13.3, 11.0), (12.95, 11.0)], "zy", 7.6, 8.4, "soft", .08)                                              # hammer
    # Barrel
    barrel(m, "frame", 8, 10.36, .95, 5, .47, .28, "steel", 16); m.ring("frame", (8, 10.36, 0), "z", .62, .16, 1.0, 1.62, "dark", 16, .05)
    # Frame, with a light under the barrel
    m.prism("frame", [(2.35, 8.3), (2.35, 9.36), (12.9, 9.36), (13.5, 9.75), (14.05, 9.72), (13.85, 9.25), (13.0, 8.6), (12.4, 8.0), (6.6, 8.0), (6.3, 8.3)], "zy", 7.05, 8.95, "dark", .08, inset=(.3, .16), seams=(("z", 6.75),))
    m.prism("frame", [(2.0, 7.35), (2.2, 6.95), (5.7, 6.95), (6.25, 7.4), (6.3, 8.36), (2.35, 8.36), (2.0, 8.1)], "zy", 7.08, 8.92, "dark", .08, inset=(.34, .24), seams=(("z", 5.35),))
    barrel(m, "frame", 8, 7.62, 1.72, 2.4, .56, .42, "soft", 16, deep=.3); m.cyl("frame", (8, 7.62, 1.98), (8, 7.62, 2.06), .40, lamp, n=14)
    m.mirror(lambda: (strip(m, "frame", 8.92, 1, 3.1, 5.0, 7.56, .08, lamp), m.bolt("frame", (8.9, 7.7, 5.75), "x", .2), m.bolt("frame", (8.93, 8.66, 11.6), "x", .22), m.bolt("frame", (8.93, 8.66, 7.6), "x", .22), m.box("frame", (8.86, 8.8, 9.3), (9.12, 9.08, 10.5), "soft", .06)))
    for i in range(4): m.box("frame", (7.2, 8.2, 2.75 + i * .8), (8.8, 8.45, 3.15 + i * .8), "soft", .05)
    guard(m, "frame", 6.25, 10.0, 5.72, 8.2); trigger(m, "trigger", 8.35, 6.3, 8.2)
    # Grip and magazine
    grip(m, 1.7, 8.7, 9.65, 12.95, 1.06); m.mirror(lambda: strip(m, "grip", 9.06, 1, 10.5, 12.3, 7.98, .08, lamp))
    m.box("magazine", (7.36, 1.2, 10.2), (8.64, 7.9, 12.4), "soft", .12); m.prism("magazine", [(9.55, .75), (9.5, 1.25), (9.75, 1.7), (12.85, 1.7), (13.1, 1.3), (13.0, .5), (12.6, .4), (9.9, .55)], "zy", 6.95, 9.05, "gun", .1, inset=(.3, .2), seams=(("y", 1.08),)); m.cyl("magazine", (8, 8.1, 9.9), (8, 8.1, 11.4), .4, "brass", n=12); m.cyl("magazine", (8, 8.1, 9.3), (8, 8.1, 9.95), .02, "brass", r2=.38, n=12)
    for i in range(5): m.cyl("magazine", (8.6, 2.6 + i * .95, 11.3), (8.67, 2.6 + i * .95, 11.3), .15, lamp, n=8)
    return m


@designs.model
def shotgun():
    m = Model("shotgun", size=1024); m.away = {"shell": (0, -12, 0)}; lamp = "lit:ember"
    # Receiver
    r = m.prism("body", [(7.4, 8.3), (7.4, 11.0), (7.9, 11.45), (14.9, 11.45), (15.7, 10.9), (15.9, 9.2), (15.2, 8.2), (14.6, 7.95), (8.0, 7.95)], "zy", 6.78, 9.22, "gun", .09, inset=(.45, .3), seams=(("z", 8.45), ("z", 14.55)))
    m.cut(r, m.box("body", (8.9, 9.55, 9.35), (10, 11.05, 12.3), "dark", 0), m.box("body", (7.3, 7.5, 8.5), (8.7, 8.35, 12.7), "dark", 0)); m.cyl("body", (8.5, 10.3, 9.3), (8.5, 10.3, 12.4), .62, "steel", n=14); m.box("body", (9.0, 9.7, 9.5), (9.12, 9.95, 12.1), "soft", .03)
    m.mirror(lambda: (strip(m, "body", 9.22, 1, 9.1, 14.2, 8.92, .08, lamp), m.bolt("body", (9.2, 8.6, 14.2), "x", .24), m.bolt("body", (9.2, 10.9, 14.2), "x", .24), m.bolt("body", (9.2, 8.5, 8.0), "x", .24))); rail(m, "body", 7.6, 15.2, 11.42, 11)
    # Two tubes and a slotted shroud
    barrel(m, "body", 8, 10.5, -5.45, 8, .74, .52, "dark", 18, .22, 2); m.spin(6, lambda: m.box("body", (7.82, 11.36, -5.25), (8.18, 11.5, -4.3), "soft", .05), "z", (8, 10.5, 8)); barrel(m, "body", 8, 8.75, -3.6, 8, .72, .3, "gun", 16, .12, .3); m.torus("body", (8, 8.75, -2.7), "z", .72, .07, "soft", 16, 6)
    hood = m.prism("body", [(6.98, 10.2), (6.86, 10.9), (7.15, 11.55), (7.6, 11.86), (8.4, 11.86), (8.85, 11.55), (9.14, 10.9), (9.02, 10.2), (8.78, 10.2), (8.86, 10.9), (8.66, 11.38), (8.3, 11.6), (7.7, 11.6), (7.34, 11.38), (7.14, 10.9), (7.22, 10.2)], "xy", -3.5, 7.45, "dark", 0)
    m.cut(hood, *[m.prism("body", [(z, 10.5), (z + .7, 10.5), (z + 1.0, 11.15), (z + .3, 11.15)], "zy", 5, 11, "dark", 0) for z in (-2.7, -1.2, .3, 1.8, 3.3, 4.8)]); m.box("body", (7.74, 11.8, -3.4), (8.26, 11.98, 7.4), "soft", .06)
    m.prism("body", [(-2.35, 8.0), (-2.35, 11.1), (-1.5, 11.1), (-1.5, 8.0)], "zy", 7.1, 8.9, "gun", .14); m.mirror(lambda: m.bolt("body", (8.88, 9.62, -1.92), "x", .2)); m.prism("body", [(-5.05, 11.35), (-4.3, 11.35), (-4.45, 12.2), (-4.75, 12.2)], "zy", 7.86, 8.14, "dark", .05); m.ball("body", (8, 12.24, -4.62), .16, lamp, 10, 6)
    # Spare shells in a carrier on the left
    m.box("body", (6.42, 8.55, 8.55), (6.86, 10.0, 14.7), "polymer", .08)
    for i in range(4):
        z = 9.3 + i * 1.52; m.lathe("body", (6.28, 8.15, z), (6.28, 10.6, z), [(0, 0), (.44, 0), (.5, .06), (.5, .14), (.44, .2), (.45, .75), (.46, .78), (.46, 2.2), (.40, 2.36), (.18, 2.42), (0, 2.36)], "shellred", 12); m.lathe("body", (6.28, 8.13, z), (6.28, 8.9, z), [(0, 0), (.46, 0), (.53, .06), (.53, .16), (.485, .22), (.485, .76), (.3, .78)], "brass", 12); m.box("body", (5.9, 9.2, z - .56), (6.8, 9.55, z + .56), "dark", .1)
    # Open stock
    m.prism("body", [(15.3, 9.5), (15.3, 11.1), (16.2, 11.1), (21.6, 10.75), (21.6, 9.95), (16.6, 9.6)], "zy", 7.32, 8.68, "dark", .1, inset=(.25, .16), seams=(("z", 17.6),)); m.prism("body", [(20.9, 5.6), (20.95, 11.1), (21.3, 11.4), (22.1, 11.4), (22.35, 10.6), (22.35, 6.0), (22.0, 5.4), (21.3, 5.3)], "zy", 7.12, 8.88, "gun", .1, inset=(.3, .2)); m.prism("body", [(22.3, 5.5), (22.3, 11.2), (22.62, 10.9), (22.72, 8.4), (22.62, 5.8)], "zy", 7.2, 8.8, "rubber", .1)
    m.cable("body", [(8, 8.3, 15.6), (8, 7.6, 17.2), (8, 6.6, 19.6), (8, 6.2, 21.2)], .34, "dark", 10); m.mirror(lambda: m.bolt("body", (8.86, 7.0, 21.6), "x", .22))
    guard(m, "body", 11.2, 14.7, 5.85, 8.2); trigger(m, "trigger", 13.15, 6.4, 8.1); grip(m, 2.6, 8.9, 13.6, 16.55, 1.02)
    # Pump: a ribbed sleeve
    p = m.prism("pump", [(6.8, 8.1), (6.62, 8.8), (6.85, 9.7), (7.3, 9.95), (8.7, 9.95), (9.15, 9.7), (9.38, 8.8), (9.2, 8.1), (8.6, 7.5), (7.4, 7.5)], "xy", .2, 6.0, "polymer", .12); m.cut(p, *[m.torus("pump", (8, 8.75, .95 + i * .62), "z", 1.62, .17, "dark", 20, 4) for i in range(8)]); m.ring("pump", (8, 8.75, 0), "z", 1.02, .28, -.12, .3, "soft", 16); m.mirror(lambda: strip(m, "pump", 9.24, 1, .7, 5.5, 9.42, .08, lamp))
    # The shell a hand pushes in
    m.lathe("shell", (8, 7.2, 12.2), (8, 7.2, 8.6), [(0, 0), (.6, 0), (.68, .08), (.68, .22), (.61, .3), (.61, 3.3), (.5, 3.52), (0, 3.46)], "shellred", 14); m.lathe("shell", (8, 7.2, 12.22), (8, 7.2, 11.2), [(0, 0), (.62, 0), (.71, .08), (.71, .24), (.64, .32), (.64, 1.0), (.4, 1.02)], "brass", 14)
    return m


@designs.model
def smart_rifle():
    m = Model("smart_rifle", size=1024); m.away = {"magazine": (0, -14, 0)}; lamp = "lit:teal"
    # Receiver
    r = m.prism("body", [(3.4, 8.5), (3.4, 10.9), (4.0, 11.35), (15.2, 11.35), (16.3, 10.7), (16.5, 9.4), (15.6, 8.1), (9.4, 7.6), (9.0, 8.0), (4.0, 8.0)], "zy", 6.82, 9.18, "gun", .09, inset=(.42, .28), seams=(("z", 5.1), ("z", 12.7)))
    grooves(m, r, ((6.82, -1), (9.18, 1)), 13.2, 15.2, 8.9, 10.4, 4, -.4); m.cut(r, m.box("body", (8.86, 10.35, 6.2), (10, 11.2, 9.7), "dark", 0)); m.mirror(lambda: (strip(m, "body", 9.18, 1, 5.5, 12.2, 9.66, .075, lamp, .1), m.bolt("body", (9.16, 8.45, 4.4), "x", .2), m.bolt("body", (9.16, 8.3, 12.0), "x", .2), m.bolt("body", (9.0, 10.95, 15.0), "x", .2)))
    # Two rails, and the coil of light between them
    m.prism("body", [(-7.7, 10.5), (-7.2, 11.3), (4.3, 11.3), (4.3, 10.35), (-7.3, 10.35)], "zy", 7.0, 9.0, "gun", .08, inset=(.32, .22), seams=(("z", -4.4), ("z", -1.4), ("z", 1.6))); m.prism("body", [(-6.7, 9.25), (4.3, 9.25), (4.3, 8.25), (-5.6, 8.25), (-6.5, 8.6)], "zy", 7.0, 9.0, "gun", .08, inset=(.32, .22), seams=(("z", -1.4), ("z", 1.6)))
    m.cyl("body", (8, 9.82, -6.9), (8, 9.82, 3.9), .26, lamp, n=10); [m.torus("body", (8, 9.82, -6.2 + i * .62), "z", .40, .10, "soft" if i % 3 else "dark", 12, 5) for i in range(17)]
    for z in (-5.7, -2.8, .1, 2.8): m.prism("body", [(z, 9.05), (z, 10.6), (z + .46, 10.6), (z + .46, 9.05)], "zy", 7.2, 8.8, "dark", .1)
    m.lathe("body", (8, 9.86, -8.25), (8, 9.86, -6.8), [(0, 1.3), (.42, 1.3), (.5, .2), (.62, 0), (.95, 0), (1.12, .16), (1.12, 1.0), (.95, 1.3), (.3, 1.45)], "dark", 18); m.spin(6, lambda: m.box("body", (7.86, 10.93, -8.1), (8.14, 11.1, -7.2), "soft", .04), "z", (8, 9.86, 8)); m.torus("body", (8, 9.86, -8.22), "z", .78, .05, lamp, 20, 5)
    # Sensor under the front
    m.prism("body", [(-5.7, 7.3), (-5.4, 6.85), (-3.0, 6.85), (-2.4, 7.4), (-2.3, 8.4), (-5.7, 8.4)], "zy", 7.2, 8.8, "dark", .08, inset=(.28, .2)); barrel(m, "body", 8, 7.6, -6.0, -5.5, .5, .36, "soft", 14, deep=.3); m.ball("body", (8, 7.6, -5.62), .34, lamp, 12, 8, (1, 1, .5))
    # An open sight: a frame you look through
    rail(m, "body", 4.4, 14.6, 11.3, 13); m.prism("body", [(7.0, 11.6), (7.0, 12.2), (11.9, 12.2), (11.9, 11.6)], "zy", 7.2, 8.8, "dark", .1); m.mirror(lambda: m.bolt("body", (8.78, 11.92, 9.4), "x", .2, .16))
    a = [(6.66, 12.1), (6.66, 14.1), (7.0, 14.48), (9.0, 14.48), (9.34, 14.1), (9.34, 12.1), (9.06, 12.1), (9.06, 14.0), (8.88, 14.2), (7.12, 14.2), (6.94, 14.0), (6.94, 12.1)]; m.prism("body", a, "xy", 8.5, 10.7, "dark", .05); m.box("body", (7.9, 14.44, 8.8), (8.1, 14.52, 10.4), lamp, 0)
    m.decal("body", ((7.05, 14.2, 9.4), (8.95, 14.2, 9.4), (7.05, 12.3, 9.4)), "reticle", dens=3)
    # Stock
    m.prism("body", [(15.6, 9.4), (15.6, 11.0), (20.8, 10.95), (20.8, 9.7), (17.0, 9.4)], "zy", 7.34, 8.66, "dark", .1, inset=(.24, .16), seams=(("z", 17.8),)); m.prism("body", [(20.2, 5.4), (20.0, 7.0), (20.3, 11.1), (20.8, 11.35), (21.7, 11.35), (21.95, 10.6), (21.95, 5.8), (21.6, 5.15), (20.7, 5.1)], "zy", 7.08, 8.92, "gun", .1, inset=(.3, .2)); m.prism("body", [(21.9, 5.3), (21.9, 11.2), (22.2, 10.9), (22.3, 8.2), (22.2, 5.6)], "zy", 7.18, 8.82, "rubber", .1)
    m.cable("body", [(8, 8.0, 15.4), (8, 7.5, 17), (8, 6.9, 19), (8, 6.6, 20.6)], .3, "dark", 10); m.mirror(lambda: strip(m, "body", 8.92, 1, 20.5, 21.6, 8.2, .1, lamp))
    guard(m, "body", 9.5, 13.1, 5.55, 7.9); trigger(m, "trigger", 11.45, 6.1, 7.7); grip(m, 2.2, 8.3, 12.2, 15.25, 1.02)
    # Magazine, with a window
    m.prism("magazine", [(5.35, 2.4), (5.35, 9.0), (8.85, 9.0), (8.85, 2.4)], "zy", 7.08, 8.92, "soft", .1, inset=(.3, .22), seams=(("y", 7.9), ("y", 3.2))); m.prism("magazine", [(5.1, 2.0), (5.2, 2.75), (9.0, 2.75), (9.1, 2.0), (8.8, 1.75), (5.4, 1.75)], "zy", 6.92, 9.08, "dark", .1)
    m.mirror(lambda: (m.prism("magazine", [(6.7, 3.7), (6.7, 7.3), (7.5, 7.3), (7.5, 3.7)], "zy", 8.84, 8.99, "dark", .05), strip(m, "magazine", 8.99, 1, 6.94, 7.26, 3.95, 3.1, lamp)))
    m.prism("bolt", [(8.5, 10.5), (8.5, 11.1), (9.4, 11.1), (9.4, 10.5)], "zy", 8.95, 10.0, "soft", .14); m.box("bolt", (8.9, 10.42, 6.3), (9.14, 11.12, 9.5), "steel", .06)
    m.mirror(lambda: (m.prism("fins", [(-1.9, 9.6), (-1.5, 11.0), (1.9, 11.0), (2.3, 9.6)], "zy", 9.04, 9.2, "dark", .04), strip(m, "fins", 9.2, 1, -1.3, 1.7, 10.12, .09, lamp)))
    return m


HILT, GUARD, TIP = -2.4, 5.2, 27.5
def bend(y): u = max(0, (y - GUARD) / (TIP - GUARD)); return 1.9 * u ** 2
@designs.model
def katana(): return sword("katana", "crimson", "wrap", "gun", "lit:pale")
@designs.model
def still_blade(): return sword("still_blade", "bone", "leather", "brass", "lit:red")
def sword(name, under, cord, fittings, lamp):
    m = Model(name, size=1024)
    # Grip: an oval, wrapped in crossing cord
    oval = lambda y, a, b, n=16: [(8 + a * math.cos(math.tau * i / n), y, 8 + b * math.sin(math.tau * i / n)) for i in range(n)]; rows = [(HILT + .4, .50, .88), (HILT + 1.6, .56, .96), (1.4, .53, .90), (GUARD - 1.6, .56, .95), (GUARD - .3, .60, 1.0)]
    m.loft("hilt", [oval(*r) for r in rows], under, sharp=70); size = lambda y: next((a0 + (a1 - a0) * (y - y0) / (y1 - y0), b0 + (b1 - b0) * (y - y0) / (y1 - y0)) for (y0, a0, b0), (y1, a1, b1) in zip(rows, rows[1:]) if y <= y1 + 1e-6)
    for s in (0, math.pi):
        for d in (-1, 1):
            pts = [(8 + (a + .035 + .02 * d * math.sin(2 * t)) * math.cos(t), y, 8 + (b + .035 + .02 * d * math.sin(2 * t)) * math.sin(t)) for i in range(61) for y in [HILT + .7 + (GUARD - 1.35 - HILT) * i / 60] for a, b in [size(y)] for t in [s + d * math.pi * 5 * i / 60]]
            m.loft("hilt", [[(8 + (p[0] - 8) * k, p[1] + h, 8 + (p[2] - 8) * k) for k, h in ((.94, -.30), (1.04, -.26), (1.07, 0), (1.04, .26), (.94, .30))] for p in pts], cord, sharp=70)
    m.lathe("hilt", (8, HILT - .15, 8), (8, HILT + .8, 8), [(0, 0), (.62, 0), (.78, .1), (.78, .85), (.6, .95), (0, .95)], fittings, 16); parts = m.parts[-1]["bm"]
    for v in parts.verts: v.co.z = 8 + (v.co.z - 8) * 1.32; v.co.x = 8 + (v.co.x - 8) * .86
    m.lathe("hilt", (8, GUARD - .95, 8), (8, GUARD - .05, 8), [(0, 0), (.72, 0), (.8, .1), (.8, .9), (0, .9)], fittings, 16)
    for v in m.parts[-1]["bm"].verts: v.co.z = 8 + (v.co.z - 8) * 1.32; v.co.x = 8 + (v.co.x - 8) * .84
    # Guard: an open steel ring with a hair of light in its rim
    g = m.lathe("hilt", (8, GUARD - .12, 8), (8, GUARD + .28, 8), [(0, 0), (1.86, 0), (1.96, .1), (1.96, .15), (1.90, .17), (1.90, .23), (1.96, .25), (1.96, .30), (1.86, .40), (0, .40)], fittings, 28); m.cut(g, *[m.lathe("hilt", (8, GUARD - 1, 8), (8, GUARD + 1, 8), [(1.02, 0), (1.62, 0), (1.62, 2), (1.02, 2)], "dark", 8, True, 52, a) for a in (19, 109, 199, 289)])
    m.torus("hilt", (8, GUARD + .08, 8), "y", 1.90, .045, lamp, 28, 5); m.prism("blade", [(7.1, GUARD + .26), (7.1, GUARD + 1.25), (7.35, GUARD + 1.45), (8.6, GUARD + 1.45), (8.8, GUARD + 1.25), (8.8, GUARD + .26)], "zy", 7.62, 8.38, "brass", .08)
    # Blade: thick back, ground sides, a groove, and a point swept back
    n = 26; lo = GUARD + 1.2; rows = []; line = []
    for i in range(n + 1):
        u = i / n; y = lo + (TIP - lo) * u; late = max(0, u - .88) / .12; w = 1.42 - .34 * u; t = .155 * (1 - .35 * u); back = 8 + bend(y) + w / 2; front = back - w * (1 - late ** 1.7 * .97); lean = 3.8 * bend(y) / max(.1, y - GUARD) if y > GUARD else 0; mid = back - (back - front) * .30; tt = t * (1 - .75 * late ** 2)
        rows.append([(8, y, front), (8 + tt * .92, y, front + (mid - front) * .62), (8 + tt, y, mid), (8 + tt * .7, y, back - .02), (8, y, back + .05 * (1 - late)), (8 - tt * .7, y, back - .02), (8 - tt, y, mid), (8 - tt * .92, y, front + (mid - front) * .62)]); line.append((y, back - (back - front) * .20, tt))
    m.loft("blade", rows, "blade", sharp=24); keep = [q for i, q in enumerate(line) if i < n - 4]
    for s in (-1, 1): m.loft("blade", [[(8 + s * (t * .80), y, z - .035), (8 + s * (t * .92 + .02), y, z - .03), (8 + s * (t * .92 + .02), y, z + .03), (8 + s * (t * .80), y, z + .035)] for y, z, t in keep], lamp, sharp=80)
    return m


@designs.model
def casing():
    m = Model("casing", size=256); m.away = {"shotgun": (4, 0, 0), "smart_rifle": (8, 0, 0)}
    m.lathe("pistol", (8, 6.6, 8), (8, 9.4, 8), [(0, 0), (.62, 0), (.70, .08), (.70, .22), (.58, .34), (.66, .46), (.66, 2.8), (.52, 2.8), (.52, .7), (0, .7)], "brass", 14)
    m.lathe("shotgun", (8, 5.9, 8), (8, 10.1, 8), [(0, 0), (.9, 0), (1.0, .1), (1.0, .3), (.9, .42), (.9, 4.0), (.74, 4.2), (.7, 3.2), (0, 3.2)], "shellred", 14); m.lathe("shotgun", (8, 5.86, 8), (8, 7.2, 8), [(0, 0), (.94, 0), (1.05, .1), (1.05, .32), (.94, .44), (.94, 1.3), (.8, 1.34)], "brass", 14)
    m.prism("smart_rifle", [(7.1, 6.8), (7.1, 9.2), (8.9, 9.2), (8.9, 6.8)], "zy", 7.55, 8.45, "dark", .14); m.mirror(lambda: strip(m, "smart_rifle", 8.45, 1, 7.4, 8.6, 7.9, .3, "lit:teal"))
    return m
