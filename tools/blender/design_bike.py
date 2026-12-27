"""The motorbike. Drawn at item size: 16 units long here are a bit over two blocks in the world (see Bike.SCALE). Front at low z, the ground at y = 1."""
import designs
from kit import Model
from design_machines import cushion
from design_limbs import piston

R, Y, FRONT, BACK = 3.3, 4.3, 1.5, 14.5   # wheel size, axle height, and where the axles are

def section(z, low, high, wl, wm, wt, waist=.45, crown=.28):
    """An outline across the bike at z: how wide it is at the bottom, the waist and the shoulders."""
    w = low + (high - low) * waist; return [(8 - wl, low, z), (8 + wl, low, z), (8 + wm, w, z), (8 + wt, high - crown, z), (8 + wt * .5, high, z), (8 - wt * .5, high, z), (8 - wt, high - crown, z), (8 - wm, w, z)]

def wheel(m, bone, z, half):
    c = (8, Y, z); lo, hi = 8 - half, 8 + half
    m.lathe(bone, (lo, Y, z), (hi, Y, z), [(R - .82, 0), (R - .3, .0), (R - .06, half * .45), (R, half), (R - .06, half * 1.55), (R - .3, half * 2), (R - .82, half * 2)], "rubber", 44, True)
    for s in (-1, 1): m.spin(22, lambda: m.box(bone, (8 + s * half * .52 - .16, Y + R - .1, z - .10), (8 + s * half * .52 + .16, Y + R + .02, z + .10), "void", 0, turn=((8 + s * half * .52, Y + R, z), (0, s * 28, 0))), "x", c, 8 if s > 0 else 0)
    m.ring(bone, c, "x", R - .80, .30, lo + .08, hi - .08, "gun", 44, .06)
    for s in (-1, 1): a = 8 + s * (half - .02); m.ring(bone, c, "x", R - .92, .13, min(a, a + s * .09), max(a, a + s * .09), "lit", 44, .02)
    m.spin(7, lambda: m.loft(bone, [[(8 - .34, Y + .55, z - .30), (8 + .34, Y + .55, z - .05), (8 + .30, Y + .55, z + .22), (8 - .38, Y + .55, z - .04)], [(8 - half * .72, Y + R - 1.02, z + .10), (8 + half * .72, Y + R - 1.02, z + .62), (8 + half * .66, Y + R - 1.02, z + .86), (8 - half * .78, Y + R - 1.02, z + .32)]], "steel"), "x", c)
    m.cyl(bone, (8 - half * .8, Y, z), (8 + half * .8, Y, z), .72, "dark", n=26, bev=.1); m.cyl(bone, (8 - half * .86, Y, z), (8 + half * .86, Y, z), .34, "lit", n=20); m.spin(6, lambda: [m.bolt(bone, (8 + s * half * .8, Y + .54, z), "x" if s > 0 else "-x", .09, .05) for s in (-1, 1)], "x", c)

@designs.model
def bike():
    m = Model("bike", size=1024); wheel(m, "wheel_r", BACK, 1.05); wheel(m, "wheel_f", FRONT, .82)
    # ---- What it stands on: a battery block between two frame plates
    m.box("root", (6.55, 2.35, 5.5), (9.45, 6.7, 10.5), "dark", .22)
    for i in range(6): m.box("root", (6.3, 2.95 + i * .58, 5.8), (9.7, 3.27 + i * .58, 10.2), "gun", .06)
    m.mirror(lambda: (m.prism("root", [(5.7, 3.1), (6.3, 2.55), (9.6, 2.55), (10.3, 3.2), (10.3, 5.8), (9.7, 6.35), (6.4, 6.35), (5.7, 5.7)], "zy", 9.7, 9.95, "polymer", .07, inset=(.1, .12)),
        [m.lathe("root", (9.93, 4.45, z), (10.2, 4.45, z), [(0, 0), (.62, 0), (.68, .06), (.68, .16), (.56, .22), (.5, .14), (0, .14)], "steel", 26) for z in (6.75, 8.15, 9.55)], [m.cyl("root", (9.95, 4.45, z), (10.13, 4.45, z), .42, "lit", n=22) for z in (6.75, 8.15, 9.55)], [m.bolt("root", (9.95, y, z), "x", .1) for y, z in ((3.0, 6.2), (5.9, 6.2), (3.0, 9.9), (5.9, 9.9))]))
    m.prism("root", [(5.0, 2.6), (5.7, 1.95), (10.4, 1.95), (11.0, 2.6), (10.4, 2.75), (5.6, 2.75)], "zy", 6.7, 9.3, "own", .1, inset=(.25, .1)); m.box("root", (6.9, 1.86, 6.0), (9.1, 1.98, 10.1), "lit", .02)
    m.mirror(lambda: m.prism("root", [(3.75, 8.9), (4.6, 9.3), (8.6, 7.75), (11.7, 7.25), (12.3, 6.5), (11.2, 5.35), (10.55, 5.1), (10.55, 6.3), (9.6, 6.95), (7.4, 7.2), (5.4, 7.7), (4.9, 5.4), (5.5, 3.3), (4.9, 3.1), (4.0, 5.4)], "zy", 9.15, 9.6, "mid", .09, inset=(.12, .08), seams=(("z", 5.3), ("z", 10.6))))
    # ---- Bodywork: one long skin from the nose of the tank to the seat
    m.loft("root", [section(3.55, 8.35, 9.45, .35, .75, .55), section(4.3, 7.75, 10.05, .7, 1.45, 1.05), section(5.4, 7.35, 10.42, .95, 2.0, 1.4), section(6.7, 7.2, 10.35, 1.0, 2.1, 1.4), section(7.9, 7.2, 9.75, 1.0, 1.75, 1.15), section(8.9, 7.3, 8.75, .95, 1.35, .95)], "own", bevel=.05, sharp=34, seams=(("z", 4.75), ("z", 7.5)))
    m.box("root", (7.62, 10.18, 4.6), (8.38, 10.47, 7.0), "dark", .08); m.box("root", (7.78, 10.4, 4.8), (8.22, 10.52, 6.8), "lit", .03)
    m.mirror(lambda: (m.prism("root", [(4.2, 8.7), (5.6, 9.0), (7.9, 8.35), (7.6, 7.95), (5.6, 8.35), (4.4, 8.25)], "zy", 9.55, 10.02, "trim", .06, inset=(.1, .06)), m.box("root", (9.96, 8.42, 4.9), (10.07, 8.55, 7.2), "lit", 0, turn=((10, 8.5, 6), (9, 0, 0)))))
    # Air scoops in front of the battery
    m.mirror(lambda: (m.prism("root", [(3.9, 7.5), (5.2, 7.9), (5.6, 6.4), (5.2, 3.6), (4.6, 3.4), (4.1, 5.4)], "zy", 9.35, 10.3, "own", .1, inset=(.3, .22)), [m.box("root", (9.3, 4.4 + i * .75, 4.05 - i * .02), (10.1, 4.72 + i * .75, 4.6), "void", .03) for i in range(4)]))
    # ---- Seats and a split tail
    cushion(m, "root", (6.95, 8.05, 8.7), (9.05, 8.95, 12.25), .12, mat="coat"); cushion(m, "root", (7.1, 8.75, 12.2), (8.9, 9.65, 14.55), .12, mat="coat"); m.box("root", (7.0, 7.4, 8.8), (9.0, 8.3, 12.4), "polymer", .15)
    m.mirror(lambda: (m.prism("root", [(8.4, 7.55), (11.6, 7.35), (13.4, 8.15), (16.9, 9.65), (17.1, 9.95), (16.2, 9.95), (12.6, 8.95), (11.4, 8.25), (8.6, 8.3)], "zy", 9.05, 9.5, "own", .08, inset=(.14, .1), seams=(("z", 12.2),)), m.prism("root", [(12.6, 7.5), (15.9, 8.75), (16.3, 9.15), (15.3, 9.0), (12.6, 8.1)], "zy", 8.75, 9.1, "trim", .05), m.box("root", (9.02, 9.7, 15.2), (9.53, 9.86, 17.18), "lit:red", .03, turn=((9.2, 9.8, 16.5), (-10, 0, 0)))))
    m.box("root", (7.2, 8.35, 12.3), (8.8, 8.8, 14.6), "dark", .1); m.box("root", (7.0, 8.55, 14.5), (9.0, 8.72, 14.75), "lit:red", .03)
    # Rear arm, spring and mudguard
    m.mirror(lambda: (m.prism("root", [(10.0, 5.5), (10.9, 5.75), (13.2, 4.95), (15.1, 4.75), (15.3, 4.3), (15.0, 3.85), (13.0, 3.95), (10.4, 4.2)], "zy", 9.25, 9.72, "gun", .1, inset=(.12, .12)), m.lathe("root", (9.7, Y, BACK), (10.0, Y, BACK), [(0, 0), (.5, 0), (.55, .08), (.42, .28), (0, .28)], "steel", 20), m.box("root", (9.7, 4.42, 11.0), (9.8, 4.55, 13.6), "lit", 0)))
    piston(m, "root", (8, 5.6, 10.9), (8, 7.6, 12.2), .24, .5); m.loft("root", [[(8 - w, y, z), (8 + w, y, z), (8 + w * .9, y + .16, z + .02), (8 - w * .9, y + .16, z + .02)] for y, z, w in ((6.7, 11.65, .95), (7.55, 12.7, 1.1), (7.95, 14.0, 1.12), (7.85, 15.3, 1.05), (7.3, 16.5, .8))], "polymer")
    # ---- The front turns: fork, lamp, screen and bars
    m.mirror(lambda: (m.prism("fork", [(3.55, 9.15), (4.35, 8.95), (2.35, 3.95), (1.9, 3.65), (1.15, 3.8), (1.0, 4.4), (1.45, 4.75)], "zy", 9.0, 9.45, "gun", .1, inset=(.12, .1)), m.prism("fork", [(3.35, 8.6), (3.75, 8.4), (2.2, 4.9), (1.85, 5.0)], "zy", 9.43, 9.56, "trim", .03), m.lathe("fork", (9.42, Y, FRONT), (9.75, Y, FRONT), [(0, 0), (.52, 0), (.56, .08), (.4, .3), (0, .3)], "steel", 20)))
    m.cyl("fork", (8, 8.1, 3.55), (8, 10.0, 4.35), .5, "steel", n=22, bev=.08); m.box("fork", (6.7, 8.75, 3.1), (9.3, 9.25, 4.4), "dark", .12); m.loft("fork", [[(8 - w, y, z), (8 + w, y, z), (8 + w * .9, y + .14, z - .02), (8 - w * .9, y + .14, z - .02)] for y, z, w in ((6.4, -1.1, .5), (7.4, -.1, .8), (7.85, 1.2, .86), (7.6, 2.6, .82))], "own")
    m.loft("fork", [section(1.0, 8.0, 8.75, .5, 1.15, .8), section(1.7, 7.75, 9.65, .8, 1.75, 1.15), section(2.8, 7.9, 10.45, .8, 1.7, 1.05), section(3.5, 8.6, 10.75, .6, 1.2, .8)], "own", bevel=.05, sharp=34)
    m.mirror(lambda: (m.prism("fork", [(8.35, 8.45), (9.6, 8.72), (9.45, 8.46), (8.35, 8.22)], "xy", .82, 1.5, "lit:white", .02), m.box("fork", (9.45, 8.75, 1.2), (9.62, 8.86, 2.7), "lit", 0, turn=((9.5, 8.8, 1.9), (0, 12, 0)))))
    m.box("fork", (7.2, 8.02, .95), (8.8, 8.14, 1.3), "dark", .03); m.prism("fork", [(2.55, 10.35), (3.45, 10.72), (4.05, 11.75), (3.8, 11.8), (3.0, 10.85)], "zy", 7.1, 8.9, "void", .05); m.box("fork", (7.15, 10.2, 3.6), (8.85, 10.95, 3.85), "dark", .08, turn=((8, 10.5, 3.7), (-32, 0, 0))); m.box("fork", (7.3, 10.3, 3.82), (8.7, 10.85, 3.93), "lit", .02, turn=((8, 10.5, 3.7), (-32, 0, 0)))
    m.mirror(lambda: (m.cable("fork", [(8.2, 9.9, 4.25), (9.4, 10.0, 4.2), (10.7, 9.95, 4.7), (11.6, 9.75, 5.35)], .19, "steel", 10), m.cyl("fork", (10.75, 9.94, 4.74), (11.95, 9.65, 5.62), .31, "rubber", n=18, bev=.05), m.cyl("fork", (11.9, 9.66, 5.58), (12.05, 9.62, 5.70), .34, "lit", n=18), m.box("fork", (10.5, 9.9, 3.9), (11.8, 10.0, 4.1), "dark", .04, turn=((11.1, 9.95, 4.2), (0, -28, 8))), m.cable("fork", [(9.9, 9.9, 4.4), (9.7, 9.3, 3.7), (9.5, 7.6, 3.1), (9.6, 5.0, 2.0)], .09, "cable", 6)))
    m.mirror(lambda: (m.box("root", (9.6, 3.5, 10.0), (11.1, 3.75, 10.55), "steel", .08), m.box("root", (9.6, 5.4, 12.6), (10.9, 5.62, 13.1), "steel", .08)))
    return m
