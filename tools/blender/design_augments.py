"""Augments: small cartridges that slot into an implant. They share one case, and each has its own works behind the window.
The ones with a price have a hot light and two warning horns, the free ones a cool light."""
import math
import designs
from kit import Model
from design_more import slab, polar

PRICED = ("endless_loop", "overclock", "blood_edge", "light_frame", "cracked_firmware", "redline", "hot_wire", "big_warhead", "blood_debt", "heavy_plate")
FREE = ("quick_relay", "fine_edge", "soft_lining", "long_coil", "light_step", "backing_plate", "spare_ram", "warm_blood", "wide_lens", "steady_grip")
Y = 9.0; Z = 6.6   # the middle of the window

def case(name):
    m = Model(name, size=256); m.prism("root", [(4.0, 3.4), (4.0, 13.4), (5.2, 14.6), (12.0, 14.6), (12.0, 4.6), (10.8, 3.4)], "xy", 7.2, 9.2, "own", .2, inset=(.35, .35), seams=(("y", 4.9),)); slab(m, "root", 4.8, 5.6, 11.2, 12.6, 6.9, 7.3, "void", .8, .05)
    for a, b in (((4.7, 5.5), (11.3, 5.8)), ((4.7, 12.4), (11.3, 12.7)), ((4.7, 5.5), (5.0, 12.7)), ((11.0, 5.5), (11.3, 12.7))): m.box("root", (*a, 6.6), (*b, 7.25), "soft", .06)
    m.box("root", (6.4, 13.4, 7.08), (10.6, 13.7, 7.3), "lit", 0); [m.box("root", (5.1 + i * 1.0, 1.9, 7.8), (5.7 + i * 1.0, 3.6, 8.6), "gold", .04) for i in range(6)]; slab(m, "root", 4.7, 2.7, 11.1, 3.5, 7.4, 9.0, "dark", .2, .06)
    if name in PRICED: [m.loft("root", [[(x + s * o + sx * w, y, 8.2 + sz * w * 1.4) for sx, sz in ((-1, -1), (1, -1), (1, 1), (-1, 1))] for y, w, o in ((13.8, .5, 0), (15.0, .36, .3), (15.8, .1, .9))], "gun", sharp=40) for x, s in ((5.4, -1), (10.9, 1))]
    return m
ring = lambda m, r, mat="steel", w=.16, z=Z, b="core": m.torus(b, (8, Y, z), "z", r, w, mat, 30, 7)

def endless_loop(m):
    n = 40; m.cable("core", [(8 + 2.5 * math.cos(t) / (1 + math.sin(t) ** 2), Y + 2.9 * math.sin(t) * math.cos(t) / (1 + math.sin(t) ** 2) * 1.25, Z - .25 * math.sin(t)) for t in (math.tau * i / n for i in range(n + 1))], .36, "lit", 10, 1); ring(m, 3.1, "steel", .14, 6.95, "root")
def overclock(m): m.lathe("core", (8, Y, 7.0), (8, Y, 6.0), [(0, 0), (.8, 0), (.8, .8), (.5, 1), (0, 1)], "gold", 18); m.spin(7, lambda: m.loft("core", [[(8 + sx * w + o, y, Z + sz * .1 + sx * .25) for sx, sz in ((-1, -1), (1, -1), (1, 1), (-1, 1))] for y, w, o in ((Y + .7, .3, 0), (Y + 1.8, .6, .15), (Y + 2.7, .5, .5))], "steel", sharp=45), centre=(8, Y, 8)); ring(m, 2.95, "lit", .12, 6.6, "root")
def blood_edge(m): m.prism("core", [(7.0, 6.2), (7.0, 10.4), (8.9, 12.2), (9.0, 6.2)], "xy", Z - .2, Z + .2, "blade", .1); m.prism("core", [(7.5, 6.6), (7.5, 10.0), (8.0, 10.5), (8.0, 6.6)], "xy", Z - .34, Z - .1, "lit", .02); m.box("core", (6.4, 5.9, Z - .4), (9.6, 6.6, Z + .4), "gun", .1)
def light_frame(m):
    for a, b in (((5.6, 6.4), (10.4, 11.8)), ((10.4, 6.4), (5.6, 11.8)), ((5.6, 6.4), (5.6, 11.8)), ((10.4, 6.4), (10.4, 11.8)), ((5.6, 11.8), (10.4, 11.8)), ((5.6, 6.4), (10.4, 6.4))): m.cyl("core", (*a, Z), (*b, Z), .2, "steel", n=10)
    m.ball("core", (8, 9.1, Z), .62, "lit", 16, 10); [m.ball("core", (x, y, Z), .36, "gun", 12, 8) for x in (5.6, 10.4) for y in (6.4, 11.8)]
def cracked_firmware(m): m.prism("core", [(5.7, 6.4), (5.7, 11.8), (7.4, 11.8), (8.0, 10.2), (7.2, 9.0), (7.9, 7.8), (7.2, 6.4)], "xy", Z - .3, Z + .3, "board", .06); m.prism("core", [(8.0, 6.4), (8.7, 7.8), (8.0, 9.0), (8.8, 10.2), (8.2, 11.8), (10.3, 11.8), (10.3, 6.4)], "xy", Z - .55, Z + .05, "board", .06); m.cable("core", [(7.6, 6.2, Z), (8.3, 7.8, Z), (7.6, 9.0, Z), (8.4, 10.2, Z), (7.8, 12.0, Z)], .2, "lit", 8, 1); [m.box("core", (x, y, z), (x + .9, y + .9, z + .3), "dark", .04) for x, y, z in ((6.0, 7.0, Z - .5), (6.0, 10.2, Z - .5), (9.1, 8.4, Z - .75))]
def redline(m): ring(m, 2.8, "steel", .2, 6.8, "root"); m.cable("root", [(8 + 2.2 * math.cos(math.radians(a)), Y + 2.2 * math.sin(math.radians(a)), 6.75) for a in range(-40, 71, 10)], .26, "lit", 8, 1); [m.cyl("root", (*[c + 1.95 * f(math.radians(a)) for c, f in ((8, math.cos), (Y, math.sin))], 6.8), (*[c + 2.5 * f(math.radians(a)) for c, f in ((8, math.cos), (Y, math.sin))], 6.8), .09, "soft", n=6) for a in range(90, 221, 26)]; m.prism("core", [(7.75, Y - .2), (9.9, Y + 1.0), (8.1, Y + .3)], "xy", 6.3, 6.5, "gold", .02); m.cyl("core", (8, Y, 6.8), (8, Y, 6.15), .5, "gun", n=16, bev=.08)
def hot_wire(m): m.cable("core", [(5.8, 6.6, Z)] + [(5.8 + i * .11, 9.1 + 1.9 * math.sin(i * .78), Z - .5 * math.cos(i * .78)) for i in range(41)] + [(10.3, 11.6, Z)], .2, "lit", 7, 1); [m.box("root", (x - .5, y - .4, 6.3), (x + .5, y + .4, 7.0), "gold", .08) for x, y in ((5.8, 6.5), (10.2, 11.7))]
def big_warhead(m): m.lathe("core", (8, 6.0, Z), (8, 12.4, Z), [(0, 0), (.9, 0), (1.0, .4), (1.0, 1.2), (1.5, 1.8), (1.55, 3.4), (1.25, 4.8), (.55, 6.0), (0, 6.4)], "gun", 24, seams=(("y", 9.4),)); m.torus("core", (8, 8.6, Z), "y", 1.56, .12, "lit", 26, 6); m.spin(4, lambda: m.box("core", (7.88, 6.0, Z - 2.0), (8.12, 7.4, Z - .8), "soft", .04), axis="y", centre=(8, Y, Z), first=45)
def blood_debt(m): m.lathe("core", (8, 6.4, Z), (8, 12.2, Z), [(0, 0), (1.0, .1), (1.75, .9), (1.95, 1.9), (1.6, 3.2), (.8, 4.6), (.2, 5.5), (0, 5.8)], "liquid:red", 26); m.torus("root", (8, 8.2, Z), "y", 2.05, .14, "steel", 28, 6); [m.cyl("root", (8 + s * 2.05, 6.0, Z), (8 + s * 2.05, 11.6, Z), .16, "steel", n=8) for s in (-1, 1)]; m.box("root", (7.0, 12.0, 6.3), (9.0, 12.35, 6.9), "lit", 0)
def heavy_plate(m): [m.prism("core", [(8 - w, y), (8 - w, y + 2.0), (8 - w + .5, y + 2.5), (8 + w, y + 2.5), (8 + w, y + .5), (8 + w - .5, y)], "xy", z, z + .6, mat, .1) for w, y, z, mat in ((2.5, 6.1, 6.0, "gun"), (2.5, 8.0, 6.25, "soft"), (2.5, 9.9, 6.5, "gun"))]; [m.bolt("core", (x, y, z), "-z", .26) for x in (6.2, 9.8) for y, z in ((7.2, 6.0), (11.3, 6.5))]; m.box("core", (7.0, 7.1, 5.92), (9.0, 7.35, 6.1), "lit", 0)

def quick_relay(m): slab(m, "root", 5.7, 6.4, 10.3, 9.2, 6.3, 7.1, "gun", .3, .08); m.cyl("root", (6.4, 9.0, Z), (6.4, 11.8, Z), .2, "gold", n=10); m.cyl("root", (9.6, 9.0, Z), (9.6, 11.8, Z), .2, "gold", n=10); m.box("core", (6.0, 10.9, Z - .2), (9.8, 11.3, Z + .2), "steel", .06); m.ball("core", (9.6, 11.1, Z - .2), .42, "lit", 14, 8); m.box("root", (6.4, 7.6, 6.2), (9.6, 7.9, 6.4), "lit", 0)
def fine_edge(m): m.prism("core", [(7.4, 6.3), (7.4, 11.0), (8.6, 12.0), (8.6, 6.3)], "xy", Z - .18, Z + .18, "blade", .08); m.box("root", (5.8, 6.2, 6.6), (6.7, 11.8, 7.1), "ceramic", .08); m.box("core", (8.45, 6.6, Z - .1), (8.7, 11.7, Z + .1), "lit", 0)
def soft_lining(m): [m.ball("core", (6.4 + i * 1.6, 7.0 + j * 1.75, 6.9), .92, "coat" if (i + j) % 2 else "cloth", 16, 10, (1, 1, .55)) for i in range(3) for j in range(3)]; [m.ball("root", (7.2 + i * 1.6, 7.9 + j * 1.75, 6.75), .17, "lit", 8, 6) for i in range(2) for j in range(2)]
def long_coil(m): m.cyl("core", (8, 6.0, Z), (8, 12.2, Z), .8, "gun", n=20, bev=.08); m.cable("core", [(8 + 1.35 * math.cos(i * .55), 6.6 + i * .049, Z + 1.35 * math.sin(i * .55) * .8) for i in range(104)], .19, "gold", 7, 1); [m.torus("core", (8, y, Z), "y", 1.0, .16, "lit", 22, 6) for y in (6.2, 12.0)]
def light_step(m): [m.prism("core", [(5.7 + i * .2, 6.5 + i * 1.7), (9.2 - i * .3, 6.9 + i * 1.7), (10.6 - i * .2, 8.6 + i * 1.6), (7.0, 7.7 + i * 1.7)], "xy", Z - .15 - i * .12, Z + .1 - i * .12, "lit" if i == 1 else "steel", .05) for i in range(3)]
def backing_plate(m): m.prism("core", [(x, y + 1) for x, y in (polar(30 + 60 * i, 2.75) for i in range(6))], "xy", 6.3, 7.0, "soft", .1, inset=(.2, .3)); m.torus("core", (8, Y, 6.3), "z", 1.3, .1, "lit", 6, 5); m.bolt("core", (8, Y, 6.3), "-z", .4)
def spare_ram(m): [(m.box("core", (5.9 + i * 1.55, 6.5, 6.2), (6.9 + i * 1.55, 11.7, 7.0), "gun", .1), m.box("core", (6.1 + i * 1.55, 10.9, 6.1), (6.7 + i * 1.55, 11.3, 6.3), "lit", 0), [m.box("core", (6.05 + i * 1.55, 7.0 + k * 1.2, 6.05), (6.75 + i * 1.55, 7.8 + k * 1.2, 6.3), "board", .03) for k in range(3)]) for i in range(3)]
def warm_blood(m): m.prism("core", [(8, 6.6), (5.9, 8.8), (5.7, 10.2), (6.4, 11.3), (7.4, 11.3), (8, 10.6), (8.6, 11.3), (9.6, 11.3), (10.3, 10.2), (10.1, 8.8)], "xy", 6.2, 7.0, "shellred", .14, inset=(.25, .25)); m.box("core", (7.8, 8.2, 6.0), (8.2, 10.0, 6.2), "lit", 0); m.box("core", (7.1, 8.9, 6.0), (8.9, 9.3, 6.2), "lit", 0)
def wide_lens(m): m.lathe("root", (8, Y, 7.1), (8, Y, 5.9), [(1.9, 0), (2.7, 0), (2.8, .15), (2.8, .9), (2.4, 1.2), (2.0, 1.2), (1.9, .8)], "gun", 34, True); m.ball("core", (8, Y, 6.7), 1.95, "lit", 26, 14, (1, 1, .4)); m.ball("core", (8, Y, 6.05), .75, "void", 18, 10, (1, 1, .4)); m.spin(3, lambda: m.bolt("root", (8, Y + 2.4, 5.95), "-z", .2), centre=(8, Y, 8))
def steady_grip(m): m.cyl("root", (5.9, 9.8, Z), (10.1, 9.8, Z), .75, "liquid", n=20, bev=.1); m.ball("core", (8, 9.95, Z - .35), .55, "white" if False else "ceramic", 16, 10, (1.3, .8, .8)); [m.torus("root", (x, 9.8, Z), "x", .8, .13, "steel", 20, 6) for x in (6.0, 7.2, 8.8, 10.0)]; slab(m, "root", 5.8, 6.4, 10.2, 8.4, 6.4, 7.0, "rubber", .3, .1); [m.box("root", (6.3 + i * .9, 6.8, 6.25), (6.7 + i * .9, 8.0, 6.45), "soft", .04) for i in range(4)]

def _make(name, core):
    def make(): m = case(name); core(m); return m
    make.__name__ = name; return designs.model(make)
for _n in PRICED + FREE: _make(_n, globals()[_n])
