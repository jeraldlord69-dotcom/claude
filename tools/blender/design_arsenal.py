"""The guns of 0.17.0 and what can be fitted to any gun. Every gun points to low z. A side view is drawn as (z, y).

Attachments are drawn at the size they have on a gun, around the spot where they touch it: (8, 8, 8). A sight stands on it, a muzzle part
starts there and goes to low z, and a grip hangs below it."""
import math
from kit import Model
import designs
from design_weapons import barrel, grooves, strip, rail, trigger, guard, grip


@designs.model
def smg():
    m = Model("smg", size=1024); m.away = {"magazine": (0, -14, 0)}; lamp = "lit:magenta"
    # Receiver: a slim box with a slanted nose
    r = m.prism("body", [(1.0, 8.55), (.6, 9.2), (.6, 10.9), (1.3, 11.45), (13.6, 11.45), (14.5, 10.9), (14.7, 9.2), (14.0, 8.15), (7.4, 7.75), (2.6, 7.75)], "zy", 6.86, 9.14, "gun", .09, inset=(.44, .30), seams=(("z", 3.1), ("z", 7.05), ("z", 12.3)))
    m.cut(r, m.box("body", (8.8, 10.0, 7.7), (10, 10.95, 11.4), "dark", 0)); m.cyl("body", (8.55, 10.45, 7.6), (8.55, 10.45, 11.5), .46, "steel", n=12); grooves(m, r, ((6.86, -1), (9.14, 1)), 12.7, 14.1, 8.8, 10.5, 3, -.3)
    m.mirror(lambda: (strip(m, "body", 9.14, 1, 3.5, 6.7, 9.05, .08, lamp, .1), m.bolt("body", (9.12, 8.35, 7.9), "x", .2), m.bolt("body", (9.12, 8.6, 13.3), "x", .2), m.bolt("body", (9.0, 11.1, 1.9), "x", .18)))
    # Cooling jacket: a six-sided sleeve with slanted openings, and a short barrel
    a = [(7.05, 8.75), (6.75, 9.75), (7.05, 10.75), (7.6, 11.1), (8.4, 11.1), (8.95, 10.75), (9.25, 9.75), (8.95, 8.75), (8.4, 8.4), (7.6, 8.4)]
    s = m.prism("body", a, "xy", -3.0, 1.2, "dark", .09); m.cut(s, m.cyl("body", (8, 9.75, -4), (8, 9.75, .7), .92, "dark", n=16), *[m.prism("body", [(z, 9.1), (z + .5, 9.1), (z + .85, 10.4), (z + .35, 10.4)], "zy", 5, 11, "dark", 0) for z in (-2.5, -1.55, -.6)])
    barrel(m, "body", 8, 9.75, -4.35, 2, .56, .34, "steel", 16, .16, 1.6); m.torus("body", (8, 9.75, -2.92), "z", 1.02, .05, lamp, 20, 5); m.cyl("body", (8, 9.75, -2.6), (8, 9.75, .6), .60, "soft", n=14)
    # Top: a full rail and two folding sights
    rail(m, "body", 1.4, 13.6, 11.42, 12)
    m.prism("body", [(1.7, 11.8), (3.1, 11.8), (2.7, 12.95), (2.3, 12.95)], "zy", 7.86, 8.14, "dark", .05); m.mirror(lambda: m.prism("body", [(1.7, 11.8), (3.1, 11.8), (2.75, 13.15), (2.15, 13.15)], "zy", 8.5, 8.74, "dark", .06)); m.ball("body", (8, 12.95, 2.26), .1, lamp, 8, 5)
    m.mirror(lambda: m.prism("body", [(11.6, 11.8), (13.0, 11.8), (12.8, 13.15), (12.1, 13.15)], "zy", 8.22, 8.74, "dark", .07))
    # A hand stop below the front. It makes way when something is fitted there
    m.prism("stop", [(-2.4, 8.5), (1.5, 8.5), (1.5, 7.75), (-1.0, 7.5), (-1.9, 6.4), (-2.6, 6.3), (-2.75, 7.6)], "zy", 7.35, 8.65, "polymer", .12, inset=(.24, .16))
    # Folding stock: two bars and a slim pad
    m.mirror(lambda: m.prism("body", [(13.8, 10.0), (13.8, 10.75), (18.7, 10.75), (19.2, 10.5), (19.2, 10.0)], "zy", 8.62, 9.02, "dark", .09)); m.cyl("body", (6.8, 10.4, 14.45), (9.2, 10.4, 14.45), .42, "soft", n=14)
    m.prism("body", [(18.4, 5.9), (18.2, 7.3), (18.6, 10.7), (19.0, 11.0), (19.9, 11.0), (20.1, 10.4), (20.1, 6.1), (19.8, 5.6), (18.8, 5.5)], "zy", 7.16, 8.84, "gun", .1, inset=(.28, .18)); m.prism("body", [(20.05, 5.7), (20.05, 10.9), (20.3, 10.6), (20.4, 8.2), (20.3, 5.9)], "zy", 7.24, 8.76, "rubber", .09)
    m.prism("body", [(14.2, 8.4), (14.5, 9.0), (18.6, 7.3), (18.5, 6.7)], "zy", 7.74, 8.26, "dark", .1)
    # Trigger, grip, magazine
    guard(m, "body", 7.15, 10.6, 5.5, 7.95); trigger(m, "trigger", 8.95, 6.0, 7.8); grip(m, 1.9, 8.3, 10.0, 13.05, 1.0); m.mirror(lambda: strip(m, "grip", 9.0, 1, 10.9, 12.4, 7.7, .07, lamp))
    m.prism("body", [(2.7, 6.9), (2.7, 8.3), (6.9, 8.3), (6.7, 6.9)], "zy", 7.0, 9.0, "dark", .12, inset=(.26, .18))
    m.prism("magazine", [(3.2, .4), (3.2, 8.9), (6.2, 8.9), (6.2, .4)], "zy", 7.24, 8.76, "soft", .1, inset=(.26, .2), seams=(("y", 6.4), ("y", 1.3))); m.prism("magazine", [(2.95, .1), (3.05, .75), (6.35, .75), (6.45, .1), (6.2, -.15), (3.2, -.15)], "zy", 7.08, 8.92, "dark", .09)
    m.mirror(lambda: [m.box("magazine", (8.70, 1.7 + i * .72, 4.35), (8.80, 2.0 + i * .72, 5.05), lamp if i < 6 else "dark", 0) for i in range(6)])
    # The handle that cocks it
    m.prism("bolt", [(9.0, 10.2), (9.0, 10.75), (9.8, 10.75), (9.8, 10.2)], "zy", 8.85, 9.95, "soft", .12); m.box("bolt", (8.86, 10.05, 7.8), (9.08, 10.88, 11.2), "steel", .06)
    return m


@designs.model
def revolver():
    m = Model("revolver", size=1024); m.away = {"cylinder": (-9, 0, 0), "shell": (0, -14, 0)}; lamp = "lit:ember"
    # Barrel: a tall ribbed block with a pipe in it
    b = m.prism("frame", [(-4.6, 8.35), (-4.9, 8.9), (-4.9, 11.3), (-4.5, 11.75), (4.6, 11.75), (4.6, 7.9), (.4, 7.9), (-.4, 8.35)], "zy", 7.02, 8.98, "gun", .10, inset=(.46, .34), seams=(("z", -3.5), ("z", 2.9)))
    m.cut(b, m.cyl("frame", (8, 10.4, -6), (8, 10.4, -3.0), .62, "dark", n=16), *[m.prism("frame", [(z, 11.1), (z + 1.0, 11.1), (z + 1.0, 11.45), (z, 11.45)], "zy", 5, 11, "dark", 0) for z in (-2.9, -1.3, .3, 1.9)]); barrel(m, "frame", 8, 10.4, -5.2, 4.8, .60, .40, "steel", 18, .12, 2.4)
    m.mirror(lambda: (strip(m, "frame", 8.98, 1, -2.8, 3.8, 9.2, .08, lamp), m.bolt("frame", (8.95, 8.6, 3.7), "x", .22), m.bolt("frame", (8.8, 8.95, -4.0), "x", .18)))
    m.prism("frame", [(-4.6, 11.7), (12.0, 11.7), (11.8, 12.0), (-4.2, 12.0)], "zy", 7.62, 8.38, "dark", .06, seams=[("z", -3 + i * 1.4) for i in range(10)])
    m.prism("frame", [(-4.4, 11.9), (-3.2, 11.9), (-3.5, 12.75), (-3.9, 12.75)], "zy", 7.84, 8.16, "dark", .05); m.cyl("frame", (8, 12.5, -3.66), (8, 12.5, -3.58), .11, lamp, n=8)
    # Frame: a window around the cylinder
    f = m.prism("frame", [(4.4, 7.1), (4.4, 11.75), (12.4, 11.75), (13.3, 10.9), (13.4, 9.9), (12.6, 9.2), (12.5, 8.0), (11.9, 7.4), (9.9, 7.1)], "zy", 7.06, 8.94, "gun", .08, inset=(.36, .22), seams=(("z", 10.5),)); m.cut(f, m.box("frame", (5, 7.62, 5.2), (11, 11.32, 9.25), "dark", 0))
    m.mirror(lambda: (m.bolt("frame", (8.92, 8.2, 10.6), "x", .24), m.bolt("frame", (8.92, 10.9, 10.0), "x", .18), strip(m, "frame", 8.94, 1, 9.9, 12.0, 9.7, .08, lamp, .1))); m.prism("frame", [(9.7, 9.9), (9.7, 10.8), (10.4, 10.8), (10.6, 9.9)], "zy", 6.72, 7.1, "soft", .1)
    for x in (7.3, 8.3): m.prism("frame", [(11.0, 11.9), (12.2, 11.9), (12.1, 12.75), (11.5, 12.75)], "zy", x, x + .4, "dark", .06); m.cyl("frame", (x + .2, 12.52, 12.1), (x + .2, 12.52, 12.17), .09, lamp, n=8)
    # Cylinder: six chambers, with flutes between them
    c = (8, 9.25, 0); drum = m.cyl("cylinder", (8, 9.25, 5.3), (8, 9.25, 9.1), 1.92, "steel", n=30, bev=.10)
    m.cut(drum, *[m.cyl("cylinder", (8 + 2.12 * math.cos(math.tau * (i + .5) / 6 + math.pi / 2), 9.25 + 2.12 * math.sin(math.tau * (i + .5) / 6 + math.pi / 2), 4.8), (8 + 2.12 * math.cos(math.tau * (i + .5) / 6 + math.pi / 2), 9.25 + 2.12 * math.sin(math.tau * (i + .5) / 6 + math.pi / 2), 7.5), .5, "dark", n=10) for i in range(6)])
    for i in range(6):
        t = math.tau * i / 6 + math.pi / 2; x, y = 8 + 1.15 * math.cos(t), 9.25 + 1.15 * math.sin(t); m.lathe("cylinder", (x, y, 9.24), (x, y, 8.4), [(0, .05), (.22, .05), (.24, 0), (.5, 0), (.53, .05), (.53, .14), (.4, .16), (.4, .8), (0, .8)], "brass", 12); m.cyl("cylinder", (x, y, 5.24), (x, y, 5.5), .40, "void", n=12)
    m.torus("cylinder", (8, 9.25, 8.62), "z", 1.94, .045, lamp, 30, 5); m.cyl("cylinder", (8, 9.25, 4.75), (8, 9.25, 5.4), .5, "soft", n=12); m.cyl("cylinder", (8, 9.25, 9.0), (8, 9.25, 9.32), .42, "soft", r2=.3, n=6)
    # The arm it swings on
    m.prism("crane", [(6.9, 7.1), (6.95, 7.9), (7.6, 8.5), (7.7, 9.4), (8.3, 9.4), (8.5, 8.4), (7.9, 7.3)], "xy", 4.62, 5.14, "soft", .07)
    # Hammer, trigger, grip
    m.prism("hammer", [(11.7, 9.6), (12.0, 11.2), (12.5, 12.2), (13.5, 12.5), (13.7, 12.1), (13.0, 11.6), (12.9, 10.4), (12.8, 9.6)], "zy", 7.62, 8.38, "steel", .08)
    guard(m, "frame", 6.6, 10.4, 4.9, 7.4); trigger(m, "trigger", 8.8, 5.4, 7.3)
    m.prism("grip", [(10.1, 8.4), (10.3, 6.6), (9.9, 5.2), (10.2, 3.2), (10.0, 1.4), (10.6, .7), (13.4, .5), (13.9, 1.2), (13.5, 3.2), (13.3, 5.2), (13.7, 6.8), (13.4, 8.6), (12.2, 9.2)], "zy", 7.1, 8.9, "gun", .12, inset=(.4, .28))
    m.mirror(lambda: (m.prism("grip", [(10.55, 7.4), (10.6, 6.4), (10.3, 5.1), (10.6, 3.2), (10.5, 1.7), (13.2, 1.5), (13.1, 3.2), (12.9, 5.2), (13.25, 6.8), (12.9, 7.8)], "zy", 8.72, 9.14, "leather", .12, inset=(.14, .16)), m.bolt("grip", (9.1, 4.6, 11.7), "x", .3, .07, mat="brass")))
    # Six rounds in a clip, as a hand puts them in
    m.cyl("shell", (8, 9.25, 12.1), (8, 9.25, 12.9), 1.25, "dark", n=18, bev=.08); m.cyl("shell", (8, 9.25, 12.8), (8, 9.25, 13.6), .45, "soft", n=12)
    for i in range(6):
        t = math.tau * i / 6 + math.pi / 2; x, y = 8 + 1.0 * math.cos(t), 9.25 + 1.0 * math.sin(t); m.lathe("shell", (x, y, 12.2), (x, y, 9.4), [(0, 0), (.38, 0), (.38, 1.8), (.34, 2.0), (.2, 2.6), (0, 2.75)], "brass", 10)
    return m


@designs.model
def sniper():
    m = Model("sniper", size=1024); m.away = {"magazine": (0, -12, 0), "bolt": (6, 0, 0)}; lamp = "lit:pale"
    # Barrel: long and slim, between two thin rails that carry the light
    barrel(m, "body", 8, 9.9, -17.6, 3, .60, .36, "steel", 18, 0, 2); m.lathe("body", (8, 9.9, -19.3), (8, 9.9, -16.6), [(0, 1.6), (.40, 1.6), (.46, .1), (.6, 0), (1.0, 0), (1.12, .14), (1.12, 2.3), (.95, 2.7), (.3, 2.7)], "dark", 8, start=22.5)
    k = len(m.parts) - 1; m.cut(k, *[m.box("body", (6, 9.55, z), (10, 10.25, z + .42), "dark", 0) for z in (-18.8, -18.05, -17.3)])
    m.mirror(lambda: m.prism("body", [(-12.8, 9.45), (-12.2, 10.3), (3, 10.3), (3, 9.45)], "zy", 8.78, 9.02, "dark", .06)); m.mirror(lambda: strip(m, "body", 9.02, 1, -11.6, -1.2, 9.84, .07, lamp))
    for z in (-12.4, -9.4, -6.4): m.prism("body", [(7.0, 9.35), (7.0, 10.45), (7.4, 10.8), (8.6, 10.8), (9.0, 10.45), (9.0, 9.35), (8.6, 9.0), (7.4, 9.0)], "xy", z, z + .5, "soft", .08)
    # Hand guard
    h = m.prism("body", [(-6.2, 8.3), (-6.6, 9.0), (-6.4, 9.6), (3.4, 9.6), (3.4, 7.5), (-4.8, 7.7)], "zy", 6.92, 9.08, "polymer", .12, inset=(.40, .30), seams=(("z", -1.6),)); m.cut(h, *[m.prism("body", [(z, 8.15), (z + 1.25, 8.15), (z + 1.6, 8.95), (z + .35, 8.95)], "zy", 5, 11, "dark", 0) for z in (-5.0, -2.9, -.8, 1.3)])
    # Two legs, folded forward
    m.mirror(lambda: (m.cyl("body", (8.62, 7.45, -3.4), (8.62, 7.7, -9.8), .24, "soft", n=8), m.cyl("body", (8.62, 7.7, -9.6), (8.62, 7.72, -10.6), .34, "rubber", n=8))); m.box("body", (7.2, 7.1, -3.9), (8.8, 7.9, -2.9), "dark", .12)
    # Receiver
    r = m.prism("body", [(2.6, 8.0), (2.6, 10.7), (3.2, 11.3), (14.8, 11.3), (15.8, 10.5), (15.9, 9.2), (15.0, 8.0), (9.6, 7.6), (3.6, 7.6)], "zy", 6.88, 9.12, "gun", .09, inset=(.42, .30), seams=(("z", 4.0), ("z", 13.6)))
    m.cut(r, m.box("body", (8.7, 9.75, 6.0), (10, 10.9, 13.0), "dark", 0)); m.mirror(lambda: (m.bolt("body", (9.1, 8.2, 3.6), "x", .22), m.bolt("body", (9.1, 8.4, 14.2), "x", .22), strip(m, "body", 9.12, 1, 5.0, 9.4, 8.75, .07, lamp, .1)))
    rail(m, "body", 3.4, 14.4, 11.26, 11)
    # Bolt, with a handle that turns up
    m.cyl("bolt", (8.35, 10.3, 5.4), (8.35, 10.3, 13.2), .52, "steel", n=16, bev=.05); m.cyl("bolt", (8.6, 10.2, 11.9), (10.5, 8.9, 12.3), .24, "steel", n=10); m.ball("bolt", (10.7, 8.75, 12.35), .5, "dark", 14, 10); [m.torus("bolt", (8.35, 10.3, 6.4 + i * .5), "z", .52, .05, "soft", 16, 4) for i in range(4)]
    # Scope: two rings, a tube, a wide front glass
    for z in (5.0, 10.6): m.prism("body", [(z, 11.6), (z, 12.6), (z + 1.0, 12.6), (z + 1.0, 11.6)], "zy", 7.3, 8.7, "dark", .1); m.ring("body", (8, 13.45, 0), "z", 1.12, .26, z, z + 1.0, "dark", 20); m.mirror(lambda: m.bolt("body", (9.08, 13.45, z + .5), "x", .18))
    m.lathe("body", (8, 13.45, .4), (8, 13.45, 14.6), [(0, .5), (1.22, .5), (1.30, 0), (1.50, 0), (1.56, .1), (1.56, 2.4), (1.0, 3.7), (.9, 3.8), (.9, 10.6), (1.0, 10.8), (1.26, 11.6), (1.26, 13.9), (1.16, 14.2), (.98, 14.2), (.92, 13.7), (0, 13.7)], "gun", 26)
    m.cyl("body", (8, 13.45, .84), (8, 13.45, .93), 1.23, "void", n=24); m.torus("body", (8, 13.45, .56), "z", 1.24, .045, lamp, 26, 5); m.cyl("body", (8, 13.45, 14.02), (8, 13.45, 14.08), .93, "void", n=20)
    m.cyl("body", (8, 14.2, 8.0), (8, 15.0, 8.0), .52, "soft", n=16, bev=.07); m.cyl("body", (8.8, 13.45, 8.0), (9.6, 13.45, 8.0), .5, "soft", n=16, bev=.07); m.torus("body", (8, 13.45, 13.1), "z", 1.27, .07, "rubber", 24, 5)
    # Stock with a hole for the thumb, a raised cheek rest and a thick pad
    s = m.prism("body", [(15.0, 8.2), (15.2, 10.9), (16.2, 11.2), (22.8, 11.1), (23.2, 10.6), (23.0, 5.4), (22.2, 4.8), (20.4, 5.2), (17.4, 6.4), (16.0, 6.2), (15.2, 7.0)], "zy", 7.1, 8.9, "polymer", .13, inset=(.42, .32), seams=(("z", 21.6),))
    m.cut(s, m.prism("body", [(16.6, 7.6), (16.4, 9.2), (17.2, 9.9), (20.6, 9.6), (20.8, 8.4), (20.0, 7.3), (18.0, 7.1)], "zy", 5, 11, "dark", 0)); m.prism("body", [(16.9, 11.0), (17.3, 11.75), (21.2, 11.75), (21.7, 11.0)], "zy", 7.3, 8.7, "rubber", .16); m.prism("body", [(23.05, 5.1), (23.05, 11.1), (23.5, 10.8), (23.7, 8.0), (23.5, 5.4)], "zy", 7.2, 8.8, "rubber", .1); m.mirror(lambda: strip(m, "body", 8.9, 1, 21.9, 22.7, 7.2, .1, lamp))
    # Trigger, grip, magazine
    guard(m, "body", 9.9, 13.2, 5.5, 7.8); trigger(m, "trigger", 11.7, 6.0, 7.7); grip(m, 2.4, 8.2, 12.6, 15.6, 1.0)
    m.prism("magazine", [(5.2, 4.7), (5.2, 9.0), (9.3, 9.0), (9.3, 4.7)], "zy", 7.14, 8.86, "soft", .1, inset=(.28, .22), seams=(("y", 7.1),)); m.prism("magazine", [(4.95, 4.35), (5.05, 5.0), (9.45, 5.0), (9.55, 4.35), (9.3, 4.1), (5.2, 4.1)], "zy", 6.98, 9.02, "dark", .09); m.mirror(lambda: strip(m, "magazine", 8.86, 1, 5.8, 8.7, 5.7, .08, lamp))
    return m


# ---- Sights ----------------------------------------------------------------------------------------------------------
def clamp(m, z0, z1, h=.55):
    """A foot that holds on to a rail."""
    m.prism("root", [(7.0, 7.9), (6.92, 8.35), (7.25, 8 + h), (8.75, 8 + h), (9.08, 8.35), (9.0, 7.9), (8.72, 7.78), (7.28, 7.78)], "xy", z0, z1, "dark", .07); m.bolt("root", (9.06, 8.2, (z0 + z1) / 2), "x", .24, .14)

@designs.model
def red_dot():
    m = Model("red_dot", size=512); clamp(m, 6.2, 10.2); lamp = "lit:red"
    m.prism("root", [(6.0, 8.5), (6.2, 9.1), (10.2, 9.1), (10.4, 8.5)], "zy", 7.05, 8.95, "gun", .09, inset=(.24, .18))
    a = [(6.62, 8.9), (6.62, 11.0), (7.0, 11.45), (9.0, 11.45), (9.38, 11.0), (9.38, 8.9), (9.08, 8.9), (9.08, 10.9), (8.86, 11.16), (7.14, 11.16), (6.92, 10.9), (6.92, 8.9)]; m.prism("root", a, "xy", 6.3, 7.9, "gun", .06)
    m.mirror(lambda: m.prism("root", [(6.2, 8.9), (6.4, 11.1), (7.2, 11.3), (8.0, 10.6), (9.8, 9.3), (9.8, 8.9)], "zy", 9.12, 9.42, "dark", .07)); m.box("root", (7.6, 9.05, 9.0), (8.4, 9.4, 9.9), "soft", .08); m.cyl("root", (8, 9.42, 9.4), (8, 9.46, 9.4), .16, lamp, n=10)
    m.mirror(lambda: strip(m, "root", 9.42, 1, 6.7, 8.0, 9.6, .08, lamp)); m.decal("root", ((7.0, 11.1, 7.1), (9.0, 11.1, 7.1), (7.0, 9.1, 7.1)), "reticle", dens=3)
    return m

@designs.model
def long_scope():
    m = Model("long_scope", size=512); lamp = "lit:cyan"
    for z in (4.6, 9.6): clamp(m, z, z + 1.2, .6); m.prism("root", [(z + .1, 8.5), (z + .1, 9.3), (z + 1.1, 9.3), (z + 1.1, 8.5)], "zy", 7.4, 8.6, "dark", .08); m.ring("root", (8, 10.1, 0), "z", 1.06, .24, z + .1, z + 1.1, "dark", 20)
    m.lathe("root", (8, 10.1, .8), (8, 10.1, 14.0), [(0, .5), (1.12, .5), (1.18, 0), (1.38, 0), (1.44, .1), (1.44, 2.0), (.95, 3.2), (.86, 3.3), (.86, 9.6), (.95, 9.8), (1.16, 10.5), (1.16, 12.8), (1.08, 13.2), (.92, 13.2), (.86, 12.7), (0, 12.7)], "gun", 26)
    m.cyl("root", (8, 10.1, 1.24), (8, 10.1, 1.33), 1.13, "void", n=24); m.torus("root", (8, 10.1, .95), "z", 1.14, .045, lamp, 26, 5); m.cyl("root", (8, 10.1, 13.42), (8, 10.1, 13.48), .87, "void", n=20)
    m.cyl("root", (8, 10.9, 7.4), (8, 11.6, 7.4), .48, "soft", n=16, bev=.07); m.cyl("root", (8.8, 10.1, 7.4), (9.5, 10.1, 7.4), .46, "soft", n=16, bev=.07); m.torus("root", (8, 10.1, 12.4), "z", 1.17, .07, "rubber", 24, 5)
    return m


# ---- Muzzles: they start at z = 8 and go forward ----------------------------------------------------------------------
@designs.model
def silencer():
    m = Model("silencer", size=512); m.lathe("root", (8, 8, .6), (8, 8, 8.3), [(0, 1.6), (.42, 1.6), (.46, .06), (.55, 0), (1.05, 0), (1.2, .15), (1.2, 7.2), (1.0, 7.5), (.8, 7.7), (.3, 7.7)], "dark", 22)
    for z in (1.5, 5.9, 6.5): m.torus("root", (8, 8, z), "z", 1.2, .06, "soft", 22, 5)
    m.spin(8, lambda: m.box("root", (7.86, 9.14, 2.2), (8.14, 9.28, 5.4), "gun", .05), "z", (8, 8, 8)); m.torus("root", (8, 8, 7.2), "z", 1.18, .04, "lit:teal", 22, 5)
    return m

@designs.model
def muzzle_brake():
    m = Model("muzzle_brake", size=512); b = m.lathe("root", (8, 8, 4.4), (8, 8, 8.3), [(0, 1.4), (.44, 1.4), (.5, .1), (.62, 0), (1.12, 0), (1.3, .2), (1.3, 3.0), (1.05, 3.5), (.8, 3.9), (.3, 3.9)], "steel", 8, start=22.5)
    m.cut(b, *[m.prism("root", [(z, 7.45), (z + .5, 7.45), (z + .85, 8.55), (z + .35, 8.55)], "zy", 5, 11, "dark", 0) for z in (4.8, 5.75, 6.7)], *[m.box("root", (7.6, 8.6, z), (8.4, 11, z + .4), "dark", 0) for z in (5.0, 6.0)]); m.torus("root", (8, 8, 7.55), "z", 1.16, .05, "lit:ember", 20, 5); m.cyl("root", (8, 8, 5.4), (8, 8, 7.6), .5, "void", n=12)
    return m

@designs.model
def long_barrel():
    m = Model("long_barrel", size=512); barrel(m, "root", 8, 8, -.4, 8.3, .56, .36, "steel", 18, .14, 2); m.lathe("root", (8, 8, 5.6), (8, 8, 8.3), [(0, 0), (.6, 0), (.95, .3), (1.05, .5), (1.05, 2.1), (.9, 2.4), (.7, 2.7), (.3, 2.7)], "dark", 20)
    m.spin(3, lambda: m.prism("root", [(1.4, 8.5), (1.8, 8.95), (5.4, 8.95), (5.8, 8.5)], "zy", 7.88, 8.12, "soft", .05), "z", (8, 8, 8), 60); m.torus("root", (8, 8, 1.2), "z", .62, .09, "dark", 18, 6); m.torus("root", (8, 8, 6.9), "z", 1.05, .045, "lit:sun", 20, 5)
    return m


# ---- Below the barrel -------------------------------------------------------------------------------------------------
@designs.model
def laser_pointer():
    m = Model("laser_pointer", size=512); lamp = "lit:red"
    m.prism("root", [(5.0, 6.7), (4.8, 7.2), (5.0, 7.9), (10.2, 7.9), (10.6, 7.4), (10.4, 6.6), (5.4, 6.4)], "zy", 7.1, 8.9, "gun", .09, inset=(.3, .22), seams=(("z", 8.9),)); m.prism("root", [(7.1, 7.8), (7.1, 8.1), (8.9, 8.1), (8.9, 7.8)], "xy", 6.0, 9.6, "dark", .06)
    barrel(m, "root", 8.35, 7.15, 4.3, 5.2, .44, .28, "steel", 14, deep=.3); m.ball("root", (8.35, 7.15, 4.66), .24, lamp, 10, 6, (1, 1, .5)); barrel(m, "root", 7.4, 7.15, 4.5, 5.2, .34, .22, "soft", 12, deep=.25); m.cyl("root", (7.4, 7.15, 4.7), (7.4, 7.15, 4.76), .2, "void", n=10)
    m.mirror(lambda: (strip(m, "root", 8.9, 1, 6.0, 8.5, 7.1, .08, lamp), m.bolt("root", (8.88, 7.0, 9.6), "x", .18)))
    return m

@designs.model
def foregrip():
    m = Model("foregrip", size=512); m.prism("root", [(7.1, 7.5), (6.95, 7.9), (7.1, 8.1), (8.9, 8.1), (9.05, 7.9), (8.9, 7.5)], "xy", 5.6, 10.4, "dark", .07); m.mirror(lambda: m.bolt("root", (9.0, 7.82, 8), "x", .22))
    m.prism("root", [(6.4, 7.7), (9.6, 7.7), (9.7, 6.8), (9.3, 5.4), (9.5, 3.6), (9.2, 2.2), (8.4, 1.8), (7.4, 1.9), (6.8, 2.4), (6.9, 3.8), (6.6, 5.4), (6.3, 6.8)], "zy", 7.2, 8.8, "polymer", .16, inset=(.36, .26)); m.mirror(lambda: m.prism("root", [(7.0, 6.6), (9.1, 6.6), (8.8, 5.3), (9.0, 3.6), (8.8, 2.8), (7.3, 2.7), (7.3, 3.8), (7.1, 5.3)], "zy", 8.68, 8.87, "rubber", .06)); m.mirror(lambda: strip(m, "root", 8.8, 1, 7.2, 9.1, 7.1, .08, "lit:sun"))
    return m


# ---- Magazines and chambers: small things to look at in the hand --------------------------------------------------------
@designs.model
def big_magazine():
    m = Model("big_magazine", size=512); lean = lambda y: .06 * (y - 8) ** 2 * (1 if y < 8 else .3)
    left = [(6.1 + lean(y), y) for y in (1.4, 3, 5, 7, 9, 11, 13)]; right = [(10.0 + lean(y), y) for y in (13, 11, 9, 7, 5, 3, 1.4)]; m.prism("root", left + right, "zy", 7.05, 8.95, "soft", .1, inset=(.3, .22)); m.mirror(lambda: [m.prism("root", [(6.9 + lean(y), y), (6.9 + lean(y + 1), y + 1), (9.2 + lean(y + 1), y + 1), (9.2 + lean(y), y)], "zy", 8.9, 9.03, "dark", .05) for y in (2.6, 4.4, 6.2, 8.0, 9.8)])
    z = lean(1.2); m.prism("root", [(5.8 + z, .8), (5.9 + z, 1.6), (10.2 + z, 1.6), (10.3 + z, .8), (10.0 + z, .5), (6.1 + z, .5)], "zy", 6.85, 9.15, "dark", .1); m.lathe("root", (8, 13.5, 6.4), (8, 13.5, 9.8), [(0, 0), (.16, 0), (.42, .8), (.44, 1.0), (.56, 1.1), (.56, 3.3), (0, 3.4)], "brass", 14); m.mirror(lambda: strip(m, "root", 8.95, 1, 7.0 + lean(11.8), 9.2 + lean(11.8), 11.7, .1, "lit:amber_light"))
    return m

@designs.model
def quick_magazine():
    m = Model("quick_magazine", size=512); f = m.prism("root", [(6.0, 3.4), (6.0, 12.2), (10.0, 12.2), (10.0, 3.4)], "zy", 7.1, 8.9, "gun", .1, inset=(.3, .22), seams=(("y", 5.0), ("y", 10.8))); m.cut(f, *[m.prism("root", [(6.9, y), (9.1, y + .5), (9.1, y + 1.4), (6.9, y + .9)], "zy", 5, 11, "dark", 0) for y in (5.6, 7.3, 9.0)]); m.box("root", (7.4, 4, 6.5), (8.6, 12, 9.5), "steel", .05)
    m.torus("root", (8, 2.5, 8), "x", 1.35, .26, "matred", 24, 8); m.prism("root", [(5.8, 3.0), (5.9, 3.7), (10.1, 3.7), (10.2, 3.0), (9.9, 2.7), (6.1, 2.7)], "zy", 6.95, 9.05, "dark", .1); m.lathe("root", (8, 12.7, 6.4), (8, 12.7, 9.8), [(0, 0), (.16, 0), (.42, .8), (.44, 1.0), (.56, 1.1), (.56, 3.3), (0, 3.4)], "brass", 14); m.mirror(lambda: strip(m, "root", 8.9, 1, 6.8, 9.2, 11.3, .1, "lit:ember"))
    return m

def chamber(name, lamp, inside):
    """A cell the size of a thumb, with something alive in its window."""
    m = Model(name, size=512); m.lathe("root", (8, 3.4, 8), (8, 5.4, 8), [(0, 0), (1.7, 0), (2.0, .3), (2.0, 1.4), (1.7, 2.0), (0, 2.0)], "gun", 8, start=22.5); m.lathe("root", (8, 10.6, 8), (8, 12.6, 8), [(0, 0), (1.7, 0), (2.0, .6), (2.0, 1.7), (1.7, 2.0), (0, 2.0)], "gun", 8, start=22.5)
    m.spin(4, lambda: m.box("root", (7.72, 5.0, 9.35), (8.28, 11.0, 9.85), "dark", .1), "y", (8, 8, 8), 45); m.cyl("root", (8, 12.5, 8), (8, 13.4, 8), .7, "brass", n=14, bev=.08); m.cyl("root", (8, 2.6, 8), (8, 3.5, 8), .7, "brass", n=14, bev=.08); m.torus("root", (8, 5.35, 8), "y", 1.52, .14, "soft", 20, 6); m.torus("root", (8, 10.65, 8), "y", 1.52, .14, "soft", 20, 6); inside(m, lamp); return m

@designs.model
def hot_chamber():
    return chamber("hot_chamber", "lit:hot", lambda m, l: (m.lathe("root", (8, 5.2, 8), (8, 10.8, 8), [(0, 0), (.95, 0), (1.05, 1.2), (.72, 2.8), (1.05, 4.4), (.95, 5.6), (0, 5.6)], l, 16), [m.torus("root", (8, 6.0 + i * .8, 8), "y", 1.16, .10, "dark", 18, 5) for i in range(6)]))
@designs.model
def cold_chamber():
    def ice(m, l):
        for i, (x, z, h, r) in enumerate(((8, 8, 5.4, .62), (7.3, 8.5, 4.0, .4), (8.7, 7.5, 4.4, .42), (8.5, 8.7, 3.2, .34), (7.4, 7.4, 3.6, .36))): m.cyl("root", (x, 5.2 if i % 2 == 0 else 10.8 - h, z), (x, 5.2 + h if i % 2 == 0 else 10.8, z), r, l, r2=.12 if i % 2 == 0 else r, n=6)
    return chamber("cold_chamber", "lit:pale", ice)
@designs.model
def live_wire():
    def spark(m, l):
        pts = [(8 + .85 * math.cos(i * 1.3), 5.3 + i * .38, 8 + .85 * math.sin(i * 1.3)) for i in range(15)]; m.cable("root", pts, .16, l, 6, 3); m.cyl("root", (8, 5.2, 8), (8, 10.8, 8), .34, "steel", n=12)
    return chamber("live_wire", "lit:cyan", spark)


# ---- What the bosses of the small places leave behind -------------------------------------------------------------------
@designs.model
def wrecker():
    return chamber("wrecker", "lit:hot", lambda m, l: (m.cyl("root", (8, 5.2, 8), (8, 6.6, 8), .95, "steel", n=6), m.cyl("root", (8, 9.4, 8), (8, 10.8, 8), .95, "steel", n=6), m.ball("root", (8, 8, 8), .82, l, 14, 10), [m.torus("root", (8, 6.9 + i * .72, 8), "y", 1.08, .13, "matred", 18, 5) for i in range(4)]))
@designs.model
def jammer():
    return chamber("jammer", "lit:magenta", lambda m, l: [m.box("root", (8 - r, 5.35 + i * .8, 8 - r), (8 + r, 5.75 + i * .8, 8 + r), l if i % 2 == 0 else "dark", .06, turn=((8, 8, 8), (0, i * 24, 0))) for i in range(7) for r in [.92 - .12 * (i % 3)]])
@designs.model
def hive_link():
    def cells(m, l):
        for y in (5.9, 7.3, 8.7, 10.1):
            for a in (0, 120, 240): t = math.radians(a + y * 40); m.cyl("root", (8 + .55 * math.cos(t), y - .52, 8 + .55 * math.sin(t)), (8 + .55 * math.cos(t), y + .52, 8 + .55 * math.sin(t)), .46, l, n=6, bev=.05)
        m.cyl("root", (8, 5.2, 8), (8, 10.8, 8), .16, "steel", n=8)
    return chamber("hive_link", "lit:cyan", cells)
