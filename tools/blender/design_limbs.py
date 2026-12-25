"""Arms, legs and the spine. Each arm and leg is built twice: as an item, and as a part of the player's body."""
import math
from kit import Model
import designs
from design_weapons import barrel
P = lambda a, r: (r * math.cos(math.radians(a)), r * math.sin(math.radians(a)))


def cuff(m, bone, c, y0, y1, hx, hz, mat, thick=.35, corner=.75, bev=.09, **o):
    """A band around an arm or leg, with cut corners. It is hollow, so an arm fits in it."""
    x, z = c; loop = lambda g: [(x - hx + corner - g * .4, z - hz + g), (x + hx - corner + g * .4, z - hz + g), (x + hx - g, z - hz + corner - g * .4), (x + hx - g, z + hz - corner + g * .4), (x + hx - corner + g * .4, z + hz - g), (x - hx + corner - g * .4, z + hz - g), (x - hx + g, z + hz - corner + g * .4), (x - hx + g, z - hz + corner - g * .4)]
    a, b, k = loop(0), loop(bev), loop(thick); at = lambda l, y: [(p, y, q) for p, q in l]
    m.loft(bone, [at(k, y0), at(b, y0), at(a, y0 + bev), at(a, y1 - bev), at(b, y1), at(k, y1)], mat, caps=False, **o)
def plate(m, bone, outline, plane, lo, hi, mat="own", bev=.09, inset=(.18, .16), **o): m.prism(bone, outline, plane, lo, hi, mat, bev, inset=inset, **o)
def lens(m, bone, a, b, r, lamp="lit", ring="soft"):
    """A round light in a metal ring, standing on a surface at a and facing b."""
    from mathutils import Vector
    d = (Vector(b) - Vector(a)); m.lathe(bone, a, b, [(0, 0), (r + .14, 0), (r + .14, d.length * .75), (r + .06, d.length), (r, d.length), (r, d.length * .6), (0, d.length * .6)], ring, 14); m.cyl(bone, Vector(a) + d * .3, Vector(a) + d * .78, r * .98, lamp, n=14)
def piston(m, bone, a, b, r, share=.55, body="dark", rod="steel", n=10):
    """A cylinder with a bright rod sliding out of it."""
    from mathutils import Vector
    a, b = Vector(a), Vector(b); c = a.lerp(b, share); m.lathe(bone, a, c, [(0, 0), (r * .8, 0), (r, .1), (r, (c - a).length - .22), (r * 1.18, (c - a).length - .18), (r * 1.18, (c - a).length - .02), (r * .6, (c - a).length)], body, n); m.cyl(bone, c, b, r * .55, rod, n=n)


# ---- Gorilla Arms ----
def gorilla(m, item=False):
    """Heavy, but in slim layers: a shoulder shell, long muscles, pistons, a gauntlet that works like a ram, and jointed knuckles."""
    m.box("arm", (6.72, 9.8, 5.72), (11.28, 18.9, 10.28), "fibre", .5, limit=lambda e: abs((e.verts[0].co - e.verts[1].co).normalized().y) > .9)
    # Shoulder
    plate(m, "arm", [(7.0, 18.5), (6.95, 22.4), (7.6, 23.2), (10.9, 23.3), (12.2, 22.4), (12.65, 20.4), (12.2, 18.2), (10.6, 17.6), (8.4, 17.9)], "xy", 5.05, 10.95, "own", .14, (.75, .5), seams=(("y", 19.35),)); plate(m, "arm", [(5.95, 19.4), (5.95, 22.4), (6.6, 22.9), (9.4, 22.9), (10.05, 22.4), (10.05, 19.4), (9.2, 18.6), (6.8, 18.6)], "zy", 12.1, 12.95, "dark", .1, (.3, .28)); m.box("arm", (12.9, 20.85, 6.9), (12.99, 20.97, 9.1), "lit", 0); m.bolt("arm", (12.92, 22.2, 8), "x", .24)
    for z, d in ((5.05, -1), (10.95, 1)): m.box("arm", (8.2, 20.5, z - .06), (10.8, 20.6, z + .06), "lit", 0); m.bolt("arm", (8.3, 21.9, z), "z" if d > 0 else "-z", .24); m.bolt("arm", (10.7, 21.9, z), "z" if d > 0 else "-z", .24)
    m.lathe("arm", (9.2, 23.1, 8), (9.2, 23.75, 8), [(0, 0), (1.9, 0), (1.9, .3), (1.6, .55), (1.0, .55), (.9, .35), (0, .35)], "dark", 18)
    # Pistons and cables along the upper arm
    for z in (5.3, 10.7): [piston(m, "arm", (x, 18.6, z), (x, 14.2, z), .46, .5) for x in (8.0, 10.2)]; m.cable("arm", [(6.9, 18.2, z), (6.55, 16.6, z * .98 + .16), (7.0, 14.6, z)], .2, "cable")
    plate(m, "arm", [(6.7, 15.2), (6.7, 18.8), (7.4, 19.3), (8.6, 19.3), (9.3, 18.8), (9.3, 15.2)], "zy", 11.2, 12.0, "gun", .08, (.2, .18)); [m.box("arm", (11.9, 15.75 + i * .55, 7.1), (12.06, 16.02 + i * .55, 8.9), "dark", .05) for i in range(6)]
    cuff(m, "arm", (9.1, 8), 14.6, 15.9, 2.62, 2.62, "dark", .5, .8); cuff(m, "arm", (9.1, 8), 15.35, 15.5, 2.68, 2.68, "trim", .3, .8, .03)
    # The gauntlet
    cuff(m, "ram", (9.4, 8), 10.9, 15.0, 3.08, 3.2, "own", .55, 1.05, .22, seams=(("y", 11.75), ("y", 13.85))); cuff(m, "ram", (9.4, 8), 14.25, 14.36, 3.13, 3.25, "lit", .3, 1.05, .02); cuff(m, "ram", (9.4, 8), 14.85, 15.35, 2.82, 2.94, "dark", .4, .95)
    plate(m, "ram", [(5.9, 11.9), (5.9, 13.6), (6.4, 14.1), (9.6, 14.1), (10.1, 13.6), (10.1, 11.9), (9.6, 11.3), (6.4, 11.3)], "zy", 12.4, 13.15, "gun", .08, (.28, .25)); m.box("ram", (13.1, 12.74, 6.6), (13.19, 12.86, 9.4), "lit", 0); [m.bolt("ram", (13.12, y, z), "x", .2) for y in (11.95, 13.45) for z in (6.5, 9.5)]
    for z, d in ((4.8, "-z"), (11.2, "z")): plate(m, "ram", [(7.6, 11.6), (7.6, 13.4), (8.0, 13.7), (10.6, 13.7), (11.0, 13.4), (11.0, 11.6)], "xy", *sorted((z, z + (-.22 if d == "-z" else .22))), "gun", .05, (.08, .12)); [m.box("ram", (8.1 + i * .62, 11.95, z - .28), (8.4 + i * .62, 13.3, z + .28), "dark", .05) for i in range(5)]
    for z in (6.2, 9.8): m.lathe("ram", (8.4, 15.1, z), (8.4, 16.5, z), [(0, 0), (.62, 0), (.62, 1.0), (.78, 1.1), (.78, 1.35), (.42, 1.4), (.38, .9), (0, .9)], "soft", 12)
    # The fist
    m.box("fist", (6.8, 8.9, 5.3), (11.8, 11.5, 10.7), "polymer", .45); plate(m, "fist", [(5.9, 9.5), (5.9, 11.0), (6.3, 11.4), (9.7, 11.4), (10.1, 11.0), (10.1, 9.5), (9.6, 9.1), (6.4, 9.1)], "zy", 11.6, 12.2, "own", .08, (.2, .2))
    for i in range(4):
        z = 5.22 + i * 1.42; m.prism("fist", [(7.1, 8.2), (7.0, 9.2), (7.3, 9.7), (11.3, 9.7), (11.85, 9.1), (11.85, 8.2), (11.3, 7.65), (7.6, 7.65)], "xy", z, z + 1.32, "gun", .12, inset=(.25, .2)); m.box("fist", (8.1, 7.5, z + .36), (10.9, 7.75, z + .96), "steel", .08); m.cyl("fist", (11.75, 8.7, z + .66), (11.98, 8.7, z + .66), .22, "lit", n=10); m.cyl("fist", (9.4, 9.72, z + .1), (9.4, 9.72, z + 1.22), .3, "soft", n=10)
    m.prism("fist", [(5.1, 9.0), (5.0, 10.6), (5.5, 11.2), (6.7, 11.2), (7.2, 10.4), (7.0, 9.0), (6.4, 8.6), (5.6, 8.6)], "zy", 6.15, 7.1, "gun", .14, inset=(.2, .15))


# ---- Mantis Blades ----
H, J, T, E = 12.9, 5.6, -4.6, -9.6
def mantis(m, item=False):
    """A slim frame around the forearm, and a very long thin blade in three parts: a spar, a curved tip and a point that slides out."""
    half = 1.62 if item else 2.38; x0, x1, z0, z1 = 9 - half, 9 + half, 8 - half, 8 + half; stout = 1.7 if item else 1
    if item: m.cyl("arm", (9, 10.9, 8), (9, 19.3, 8), 1.32, "fibre", n=16); m.lathe("arm", (9, 19.0, 8), (9, 19.75, 8), [(0, 0), (1.5, 0), (1.62, .12), (1.62, .5), (1.4, .72), (.8, .72), (.7, .5), (0, .5)], "gun", 18); m.lathe("arm", (9, 11.3, 8), (9, 10.5, 8), [(0, 0), (1.46, 0), (1.52, .1), (1.52, .55), (1.3, .75), (0, .7)], "dark", 18)
    for y, tall in ((11.65, .72), (14.8, .3), (17.7, .72)): cuff(m, "arm", (9, 8), y, y + tall, half, half, "gun" if tall > .5 else "dark", .24, .62, .07)
    cuff(m, "arm", (9, 8), 18.02, 18.11, half + .03, half + .03, "trim", .2, .62, .02)
    # Rails before and behind
    m.prism("arm", [(8.35, 11.9), (8.35, 17.6), (8.65, 18.2), (9.35, 18.2), (9.65, 17.6), (9.65, 11.9)], "xy", z0 - .22, z0 + .2, "gun", .06, inset=(.1, .12)); m.box("arm", (8.95, 12.9, z0 - .26), (9.05, 14.7, z0 - .1), "lit", 0); m.box("arm", (8.45, 12.1, z1 - .2), (9.55, 18.0, z1 + .18), "dark", .1); [m.box("arm", (8.6, 12.6 + i * .8, z1 + .1), (9.4, 12.95 + i * .8, z1 + .26), "soft", .05) for i in range(6)]
    for x in (8.35, 9.65): m.cable("arm", [(x, 11.5, z1 - .1), (x + (x - 9) * .5, 13.2, z1 + .05), (x + (x - 9) * .3, 16, z1 + .05), (x, 18.3, z1 - .15)], .11, "cable", 6)
    # The channel the blade folds into
    m.box("arm", (x1 - .1, 12.0, 7.25), (x1 + .08, 18.3, 8.75), "dark", 0)
    for z in (6.98, 8.74): m.prism("arm", [(11.7, x1 - .15), (11.9, x1 + .5), (18.1, x1 + .5), (18.5, x1 - .15)], "yx", z, z + .28, "gun", .06)
    m.lathe("arm", (x1 - .1, H, 8), (x1 + .06, H, 8), [(0, 0), (.95, 0), (.95, .12), (.8, .16), (0, .16)], "soft", 18)
    m.prism("flap", [(7.05, 14.4), (7.05, 18.1), (7.3, 18.4), (8.7, 18.4), (8.95, 18.1), (8.95, 14.4), (8.6, 13.9), (7.4, 13.9)], "zy", x1 + .70, x1 + .88, "gun", .05, inset=(.05, .1)); m.box("flap", (x1 + .85, 14.7, 7.95), (x1 + .92, 17.3, 8.05), "lit", 0); [m.bolt("flap", (x1 + .86, 17.9, z), "x", .12, .05) for z in (7.4, 8.6)]
    # The spar
    m.lathe("blade", (x1 - .02, H, 8), (x1 + .92, H, 8), [(0, 0), (.62, 0), (.66, .08), (.66, .62), (.56, .74), (.40, .74), (.40, .86), (.32, .92), (.2, .92), (.2, .84), (0, .84)], "gun", 18); m.cyl("blade", (x1 + .82, H, 8), (x1 + .9, H, 8), .19, "lit", n=10)
    a, b = H - .3, J; w = lambda y: (.44 + .10 * (y - b) / (a - b)) * stout ** .6; rows = []
    for i in range(8): y = a + (b - a) * i / 7; k = w(y); rows.append([(x1 + .21, y, 8 - k), (x1 + .32, y, 8 - k * .55), (x1 + .34, y, 8 + k * .55), (x1 + .21, y, 8 + k), (x1 + .08, y, 8 + k * .55), (x1 + .10, y, 8 - k * .55)])
    m.loft("blade", rows, "blade", sharp=24); [m.prism("blade", [(8 - .13 * stout, y0), (8 - .13 * stout, y0 + 1.7), (8 + .13 * stout, y0 + 1.7), (8 + .13 * stout, y0)], "zy", x1 + .03, x1 + .39, "void", .02) for y0 in (6.5, 8.6, 10.7)]
    # The tip and its sliding point
    m.lathe("tip", (x1 + .02, J, 8), (x1 + .9, J, 8), [(0, 0), (.56, 0), (.60, .06), (.60, .66), (.5, .78), (.34, .78), (.34, .86), (0, .86)], "gun", 16); m.cyl("tip", (x1 + .84, J, 8), (x1 + .92, J, 8), .16, "trim", n=10)
    whole = J - E; curve = lambda u: (J - whole * u, 8.0 - 2.7 * u ** 2.1); wide = lambda u: 1.06 * stout * (1 - u ** 2.3) + .03
    def blade(bone, u0, u1, n, thick, narrow, spine):
        rows, edge = [], []
        for i in range(n + 1):
            u = u0 + (u1 - u0) * i / n; y, z = curve(u); v = 1e-3; (ya, za), (yb, zb) = curve(max(0, u - v)), curve(u + v); l = math.hypot(yb - ya, zb - za); dy, dz = (yb - ya) / l, (zb - za) / l; ny, nz = dz, -dy; ny, nz = (-ny, -nz) if nz > 0 else (ny, nz); w = wide(u) * (1 - narrow) / 2; t = thick / 2 * (1 - .7 * max(0, (u - .8) / .2) ** 2); at = lambda s, x: (x1 + .55 + x, y + ny * s, z + nz * s)
            rows.append([at(w, 0), at(w * .15, t), at(-w * .8, t * .8), at(-w, 0), at(-w * .8, -t * .8), at(w * .15, -t)]); f = (.16 if item else .055) * min(1, w * 4); edge.append([at(w + f, 0), at(w - .02, t * .22 + .012), at(w - .02, -t * .22 - .012)])
        m.loft(bone, rows, "blade", sharp=22); m.loft(bone, edge, "lit", sharp=80)
        if spine: m.loft(bone, [[(p[3][0] + dx, p[3][1] + (p[3][1] - p[0][1]) * dn, p[3][2] + (p[3][2] - p[0][2]) * dn) for dx, dn in ((-t2, -.10), (-t2, .03), (t2, .03), (t2, -.10))] for p in rows for t2 in [thick / 2 * .9 + .02]], "dark", sharp=40)
    share = (J - T) / whole; blade("tip", 0, share, 14, .24, 0, True); blade("point", share - .06, 1, 9, .13, .10, False)


# ---- Monowire ----
def wire(m):
    cuff(m, "arm", (9, 8), 10.5, 11.5, 2.5, 2.5, "dark", .3, .62); cuff(m, "arm", (9, 8), 13.3, 14.2, 2.46, 2.46, "dark", .3, .62); cuff(m, "arm", (9, 8), 10.94, 11.03, 2.54, 2.54, "lit", .2, .62, .02); cuff(m, "arm", (9, 8), 13.9, 13.99, 2.49, 2.49, "trim", .2, .62, .02)
    m.prism("arm", [(8.2, 10.8), (8.2, 13.7), (8.5, 14.1), (9.5, 14.1), (9.8, 13.7), (9.8, 10.8)], "xy", 5.25, 5.75, "gun", .07, inset=(.12, .12)); m.box("arm", (8.6, 11.3, 10.2), (9.4, 13.8, 10.7), "gun", .1); [m.cable("arm", [(x, 11.3, 5.5), (x * 1.0 + (x - 9) * .25, 12.4, 5.35), (x, 13.7, 5.5)], .12, "cable", 6) for x in (7.7, 10.3)]
    m.lathe("arm", (11.3, 12.4, 8), (11.62, 12.4, 8), [(0, 0), (1.5, 0), (1.5, .2), (1.3, .32), (0, .32)], "dark", 20); m.prism("arm", [(11.3, 9.5), (11.3, 11.3), (12.0, 11.3), (12.35, 10.8), (12.3, 9.9), (11.9, 9.4)], "xy", 7.35, 8.65, "gun", .1, inset=(.15, .12)); m.lathe("arm", (11.75, 9.7, 8), (11.75, 9.15, 8), [(0, 0), (.32, 0), (.32, .35), (.24, .5), (.12, .5), (.12, .2), (0, .2)], "steel", 12); m.cyl("arm", (11.75, 9.4, 8), (11.75, 9.0, 8), .05, "lit", n=6)
    m.lathe("reel", (11.62, 12.4, 8), (12.62, 12.4, 8), [(0, 0), (1.66, 0), (1.72, .06), (1.72, .17), (1.66, .22), (1.22, .22), (1.22, .64), (1.66, .64), (1.72, .70), (1.72, .82), (1.62, .90), (1.2, .90), (1.1, 1.0), (.5, 1.0), (.4, .9), (0, .9)], "own", 22); m.ring("reel", (0, 12.4, 8), "x", 1.36, .16, 11.86, 12.24, "lit", 20, .05); m.spin(5, lambda: m.cyl("reel", (12.48, 13.55, 8), (12.58, 13.55, 8), .17, "dark", n=8), "x", (12, 12.4, 8)); m.box("reel", (12.6, 12.34, 7.2), (12.68, 12.46, 8.8), "lit", 0)


# ---- Reinforced Tendons ----
def tendons(m, item=False):
    """A brace of thin shells around the leg, round knee joints, and one big shining tendon down the back."""
    if item: m.cyl("leg", (8, 9.0, 8), (8, 19.0, 8), 1.9, "fibre", n=18); m.prism("leg", [(4.2, 7.2), (4.1, 7.9), (5.0, 8.5), (7.0, 9.1), (9.9, 9.1), (10.2, 7.9), (10.0, 7.2)], "zy", 6.1, 9.9, "polymer", .12, inset=(.45, .3)); m.box("leg", (6.9, 7.75, 4.0), (9.1, 7.87, 4.3), "lit", 0); m.lathe("leg", (8, 18.6, 8), (8, 19.4, 8), [(0, 0), (2.05, 0), (2.12, .1), (2.12, .5), (1.9, .75), (1.1, .8), (1, .6), (0, .6)], "gun", 20)
    c = (8, 8); cuff(m, "leg", c, 17.2, 18.6, 2.46, 2.46, "dark", .34, .62); cuff(m, "leg", c, 17.8, 17.91, 2.51, 2.51, "trim", .2, .62, .02); cuff(m, "leg", c, 14.1, 15.1, 2.44, 2.44, "dark", .34, .62); cuff(m, "leg", c, 8.4, 10.0, 2.52, 2.52, "own", .34, .66, .12, seams=(("y", 9.2),))
    for s in (-1, 1):
        x = lambda q: 8 + s * q; m.lathe("leg", (x(2.35), 14.6, 8), (x(3.0), 14.6, 8), [(0, 0), (1.0, 0), (1.08, .08), (1.08, .34), (.92, .48), (.62, .48), (.56, .42), (0, .42)], "own", 20); lens(m, "leg", (x(2.72), 14.6, 8), (x(3.0), 14.6, 8), .34); m.spin(6, lambda: m.cyl("leg", (x(2.8), 15.38, 8), (x(2.86), 15.38, 8), .10, "dark", n=6), "x", (8, 14.6, 8))
        m.lathe("leg", (x(2.35), 17.9, 8), (x(2.85), 17.9, 8), [(0, 0), (.7, 0), (.74, .06), (.74, .3), (.6, .42), (0, .36)], "gun", 16)
        for a, b in ((13.7, 9.9), (15.5, 17.3)): m.prism("leg", [(7.62, min(a, b)), (7.72, max(a, b)), (8.28, max(a, b)), (8.38, min(a, b))], "zy", *sorted((x(2.45), x(2.72))), "steel", .06)
        m.cable("leg", [(x(2.3), 17.0, 9.6), (x(2.75), 15.6, 9.9), (x(2.7), 13, 9.8), (x(2.35), 10, 9.6)], .16, "cable", 7)
    # Shin guard and knee cap
    m.loft("leg", [[(8 + px * k, y, 5.62 - pz * d) for px, pz in ((-1.7, -.2), (-1.35, .55), (0, .95), (1.35, .55), (1.7, -.2), (1.2, .05), (0, .5), (-1.2, .05))] for y, k, d in ((9.5, .72, .8), (10.2, .92, 1), (11.6, 1, 1), (12.8, .96, 1), (13.2, .8, .85))], "own", sharp=32, seams=(("y", 11.1),)); m.box("leg", (7.94, 10.3, 4.6), (8.06, 12.6, 4.75), "lit", 0)
    m.loft("leg", [[(8 + px * k, y, 5.5 - pz * d) for px, pz in ((-1.6, -.2), (-1.2, .8), (0, 1.15), (1.2, .8), (1.6, -.2), (1.0, .1), (0, .5), (-1.0, .1))] for y, k, d in ((13.35, .7, .7), (14.0, 1, 1), (15.2, 1, 1), (15.95, .66, .7))], "own", sharp=32); m.box("leg", (7.3, 14.55, 4.25), (8.7, 14.66, 4.7), "lit", 0)
    # The tendon
    m.lathe("leg", (8, 16.6, 10.9), (8, 11.8, 10.9), [(0, 0), (.62, 0), (.8, .14), (.95, .5), (.95, 3.9), (1.06, 4.0), (1.06, 4.4), (.8, 4.6), (.5, 4.7), (0, 4.7)], "gun", 18, seams=(("y", 15.4), ("y", 13.4))); m.cyl("leg", (8, 12.0, 10.95), (8, 9.2, 10.95), .46, "steel", n=14); m.prism("leg", [(10.2, 8.1), (10.2, 9.8), (11.5, 9.6), (11.9, 9.0), (11.6, 8.1)], "zy", 7.0, 9.0, "dark", .1, inset=(.25, .2)); m.box("leg", (7.94, 12.9, 11.8), (8.06, 15.5, 11.92), "lit", 0); m.cable("leg", [(8, 16.4, 10.9), (8, 17.3, 10.6), (8, 18.2, 10.2)], .3, "cable")
    for s in (-1, 1):
        m.cable("leg", [(8 + s * 1.45, 17.6, 10.4), (8 + s * 1.7, 15.5, 10.75), (8 + s * 1.62, 12, 10.7), (8 + s * 1.3, 9.6, 10.45)], .27, "fibre", 8)
        for i in range(4): y = 11.1 + i * 1.6; m.torus("leg", (8 + s * (1.66 - abs(i - 1.8) * .03), y, 10.74), "y", .29, .07, "lit" if i % 2 else "soft", 10, 5)


# ---- Fortified Ankles ----
def ankles(m, item=False):
    if item: m.prism("leg", [(3.0, 7.2), (2.9, 7.9), (3.6, 8.6), (6.0, 9.1), (10.0, 9.1), (10.5, 8.0), (10.2, 7.2)], "zy", 6.0, 10.0, "polymer", .12, inset=(.5, .34), seams=(("z", 4.6),)); m.cyl("leg", (8, 8.8, 8), (8, 15.2, 8), 1.55, "fibre", n=16); m.lathe("leg", (8, 14.7, 8), (8, 15.5, 8), [(0, 0), (1.72, 0), (1.8, .1), (1.8, .5), (1.6, .75), (.9, .8), (.8, .6), (0, .6)], "gun", 18)
    c = (8, 8); cuff(m, "leg", (8, 7.95), 7.95, 9.35, 2.5, 2.6, "dark", .34, .62, .12); cuff(m, "leg", (8, 7.95), 8.58, 8.67, 2.55, 2.65, "lit", .2, .62, .02); cuff(m, "cuff", c, 12.1, 13.9, 2.52, 2.52, "own", .34, .66, .14, seams=(("y", 12.6),)); cuff(m, "cuff", c, 13.85, 14.5, 2.4, 2.4, "dark", .34, .6); cuff(m, "cuff", c, 12.98, 13.07, 2.57, 2.57, "lit", .2, .66, .02)
    for s in (-1, 1):
        x = lambda q: 8 + s * q; piston(m, "leg", (x(2.72), 8.9, 8), (x(2.72), 11.0, 8), .5, .96); m.cyl("cuff", (x(2.72), 10.0, 8), (x(2.72), 12.8, 8), .28, "steel", n=12); m.lathe("leg", (x(2.3), 8.7, 8), (x(3.35), 8.7, 8), [(0, 0), (.8, 0), (.86, .08), (.86, .74), (.7, .9), (.44, .9), (.4, .8), (0, .8)], "own", 18); m.lathe("cuff", (x(2.3), 13.0, 8), (x(3.3), 13.0, 8), [(0, 0), (.7, 0), (.76, .08), (.76, .68), (.6, .84), (0, .8)], "gun", 16); m.cyl("cuff", (x(3.08), 13, 8), (x(3.16), 13, 8), .2, "lit", n=10)
    # A spring at the heel
    m.cyl("leg", (8, 8.4, 11.0), (8, 13.2, 11.0), .34, "steel", n=12); m.loft("leg", [[(q[0] + u * math.cos(t), q[1] + v, q[2] + u * math.sin(t)) for u, v in ((.13, 0), (.09, .09), (0, .13), (-.09, .09), (-.13, 0), (0, -.13))] for i in range(61) for t in [math.tau * 5 * i / 60] for q in [(8 + .74 * math.cos(t), 9.15 + 3.5 * i / 60, 11.0 + .74 * math.sin(t))]], "own", sharp=80)
    m.lathe("leg", (8, 8.95, 11.0), (8, 9.15, 11.0), [(0, 0), (1.0, 0), (1.0, .14), (.9, .2), (0, .2)], "gun", 16); m.lathe("cuff", (8, 12.7, 11.0), (8, 13.3, 11.0), [(0, 0), (.95, 0), (1.0, .06), (1.0, .4), (.8, .6), (0, .6)], "gun", 16); m.prism("leg", [(10.2, 7.9), (10.2, 9.0), (11.9, 9.0), (12.2, 8.6), (11.9, 7.9)], "zy", 6.85, 9.15, "dark", .1, inset=(.25, .2)); m.box("leg", (7.5, 8.36, 12.0), (8.5, 8.48, 12.16), "lit", 0)


def both(name, body, build, shift=(0, 0, 0), scale=1.0, size=512, body_size=512):
    def item():
        m = Model(name, size=size); from mathutils import Vector; m.shift, m.scale = Vector(shift), scale; build(m, True); return m
    def worn(): m = Model(body, "body", body_size); build(m, False); return m
    designs.ALL[name] = item; designs.ALL[body] = worn
both("gorilla_arms", "gorilla_arm", gorilla, (-1.3, -7.4, 0), .92, 512, 1024)
both("mantis_blades", "mantis_arm", mantis, (-1.6, 2.95, 0), .92, 512, 512)
both("reinforced_tendons", "tendon_leg", tendons, (0, -5.4, 0), 1, 512, 512)
both("fortified_ankles", "ankle_leg", ankles, (0, -3.4, 0), 1.15, 512, 512)
@designs.model
def wire_arm(): m = Model("wire_arm", "body", 512); wire(m); return m


@designs.model
def sandevistan():
    """A slim steel spine: a jointed neck, five vertebrae with light between them, and a thin tail."""
    m = Model("sandevistan", size=512)
    m.lathe("root", (8, 12.0, 8.1), (8, 19.4, 8.1), [(0, 0), (.62, 0), (.62, 7.2), (.4, 7.4), (0, 7.4)], "dark", 14); m.box("root", (7.93, 12.7, 7.36), (8.07, 18.6, 7.55), "lit", 0)
    for i in range(9): y = 12.75 + i * .68; m.ring("root", (8, y, 8.1), "y", .92 - (.0 if i % 2 else .1), .34, y, y + .3, "soft" if i % 3 == 0 else "gun", 16, .06, sweep=300, start=-60) if False else m.torus("root", (8, y, 8.1), "y", .74, .15 if i % 2 else .11, "soft" if i % 3 == 0 else "gun", 12, 5)
    m.lathe("root", (8, 19.1, 8.1), (8, 21.0, 8.1), [(0, 0), (.9, 0), (1.12, .16), (1.12, .3), (1.42, .5), (1.52, .8), (1.42, 1.2), (1.1, 1.52), (.8, 1.66), (.74, 1.5), (0, 1.5)], "own", 20, seams=(("y", 19.62),)); m.torus("root", (8, 19.92, 8.1), "y", 1.5, .05, "lit", 24, 5)
    for s in (-1, 1): m.lathe("root", (8 + s * 1.35, 20.02, 8.1), (8 + s * 1.9, 20.02, 8.1), [(0, 0), (.42, 0), (.46, .06), (.46, .4), (.3, .55), (0, .5)], "dark", 14); m.cyl("root", (8 + s * .42, 20.6, 8.1), (8 + s * .42, 22.0, 8.1), .15, "gold", n=8, bev=.04)
    m.prism("root", [(6.9, 11.3), (6.75, 11.7), (6.95, 12.5), (9.05, 12.5), (9.25, 11.7), (9.1, 11.3)], "xy", 6.95, 9.3, "own", .1, inset=(.45, .35))
    y = 11.4
    for i in range(5):
        v, led = f"bone_{i}", f"led_{i}"; w = (1.72, 1.98, 2.08, 1.92, 1.66)[i]; top, low = y - 1.1, y - 2.75; mid = (top + low) / 2
        m.cyl(v, (8, y - 1.3, 8.15), (8, y + .1, 8.15), .5, "dark", n=12); m.loft(led, [[(8 + a * math.cos(math.tau * k / 16), q, 7.95 + a * .92 * math.sin(math.tau * k / 16)) for k in range(16)] for q, a in ((y - 1.0, .56), (y - .84, .80), (y - .28, .80), (y - .12, .56))], "lit", sharp=60)
        for s in (-1, 1): m.cyl(v, (8 + s * 1.2, y - 1.3, 7.62), (8 + s * 1.2, y + .12, 7.62), .13, "steel", n=8); m.cyl(v, (8 + s * .78, y - 1.3, 9.0), (8 + s * .78, y + .12, 9.0), .11, "cablered" if s > 0 else "cable", n=7)
        # A vertebra: a waisted body with wings swept back
        m.loft(v, [[(8 + px * w * k, q, 8.05 + pz * d) for px, pz in ((-.5, -1.42), (.5, -1.42), (.80, -.95), (.84, .3), (.62, 1.15), (.25, 1.4), (-.25, 1.4), (-.62, 1.15), (-.84, .3), (-.80, -.95))] for q, k, d in ((low, .80, .82), (low + .16, .97, .97), (mid - .2, .90, .92), (mid + .2, .90, .92), (top - .16, 1, 1), (top, .84, .85))], "own", sharp=34)
        m.prism(v, [(8 - w * .40, low + .34), (8 - w * .46, mid), (8 - w * .36, top - .3), (8 + w * .36, top - .3), (8 + w * .46, mid), (8 + w * .40, low + .34)], "xy", 6.42, 6.95, "dark", .06, inset=(.12, .12)); m.box(v, (8 - w * .20, mid - .06, 6.36), (8 + w * .20, mid + .06, 6.5), "trim", 0)
        for s in (-1, 1):
            x = 8 + s * (w + .72); m.cyl(v, (8 + s * w * .7, low + .82, 8), (x, low + .82, 8), .2, "steel", n=10); m.prism(v, [(x - s * .34, low + .22), (x - s * .44, low + .8), (x - s * .30, low + 1.42), (x + s * .26, low + 1.5), (x + s * .5, low + .95), (x + s * .36, low + .3)], "xy", 7.42, 8.58, "own", .1, inset=(.2, .16)); m.box(v, (x - .05, low + .5, 7.34), (x + .05, low + 1.16, 7.5), "lit", 0)
        m.prism(v, [(9.2, top - .1), (9.2, low + .6), (10.1, low - .15), (10.75, low - .55), (10.6, low + .1), (10.0, top - .5)], "zy", 7.78, 8.22, "steel", .07, inset=(.08, .1)); y = low
    for i, (long, r) in enumerate(((2.0, .72), (2.4, .44))):
        n = f"tail_{i}"; m.lathe(n, (8, y, 8.1), (8, y - long, 8.1), [(0, 0), (r, 0), (r, long * .4), (r * 1.22, long * .44), (r * 1.22, long * .54), (r * .92, long * .58), (r * .86, long - .4), (r + .16, long - .36), (r + .16, long + .02), (r * .6, long + .1), (0, long + .1)], "own" if i else "gun", 14)
        for k in range(3): m.torus(n, (8, y - .25 - k * .26, 8.1), "y", r, .06, "soft", 10, 4)
        if i: m.lathe(n, (8, y - long, 8.1), (8, y - long - 1.0, 8.1), [(0, 0), (.22, 0), (.2, .6), (.08, 1.0), (0, 1.0)], "lit", 10)
        y -= long
    return m
