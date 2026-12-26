"""The security drone, and the small things that belong to the fixer. The people themselves are made by make_npcs.py. Feet at y 0, the neck at y 24, the front at low z."""
import math
from mathutils import Vector
import designs
from kit import Model
from design_limbs import cuff, plate, lens, piston


def skin(m, bone, rows, mat, n=16, p=2.6, caps=True, **o):
    """A soft body shape: rows of rounded boxes (y, middle x, middle z, half width, half depth) with a skin over them."""
    def ring(y, cx, cz, hx, hz):
        out = []
        for i in range(n):
            t = math.tau * (i + .5) / n; c, s = math.cos(t), math.sin(t); out.append((cx + hx * math.copysign(abs(c) ** (2 / p), c), y, cz + hz * math.copysign(abs(s) ** (2 / p), s)))
        return out
    return m.loft(bone, [ring(*r) for r in rows], mat, caps, sharp=o.pop("sharp", 60), **o)
def pair(m, make):
    """Builds something for the right side, then its mirror image for the left side, on the left bones."""
    first = len(m.parts); make()
    for p in m.parts[first:]:
        bm = p["bm"].copy()
        for v in bm.verts: v.co.x = 16 - v.co.x
        import bmesh; bmesh.ops.reverse_faces(bm, faces=bm.faces)
        m.parts.append({**p, "bm": bm, "bone": p["bone"][:-2] + "_l" if p["bone"].endswith("_r") else p["bone"], "seams": [s if s[0] else (0, 16 - s[1], *s[2:]) for s in p["seams"]]})
def shell(m, bone, rows, mat, thick=.3, start=0, sweep=360, n=18, p=2.6, **o):
    """Cloth around a body: hollow, and it can be open on one side. start and sweep are in degrees; 270 is the front."""
    steps = n if sweep == 360 else n + 1
    def line(g): return [[(lambda c, s: (cx + (hx - g) * math.copysign(abs(c) ** (2 / p), c), y, cz + (hz - g) * math.copysign(abs(s) ** (2 / p), s)))(math.cos(t), math.sin(t)) for t in (math.radians(start + sweep * i / n) for i in range(steps))] for y, cx, cz, hx, hz in rows]
    import bmesh
    bm = bmesh.new(); out, inn = ([[bm.verts.new(q) for q in l] for l in line(g)] for g in (0, thick)); k = len(rows)
    for i in range(n):
        j = (i + 1) % steps
        for a, b in zip(range(k - 1), range(1, k)): bm.faces.new((out[a][i], out[a][j], out[b][j], out[b][i])); bm.faces.new((inn[a][j], inn[a][i], inn[b][i], inn[b][j]))
        bm.faces.new((out[0][j], out[0][i], inn[0][i], inn[0][j])); bm.faces.new((out[-1][i], out[-1][j], inn[-1][j], inn[-1][i]))
    if sweep != 360:
        for i in (0, steps - 1):
            for a in range(k - 1): bm.faces.new((out[a][i], out[a + 1][i], inn[a + 1][i], inn[a][i]))
    return m.add(bone, bm, mat, sharp=o.pop("sharp", 55), **o)
def boot(m, sole="rubber", upper="coat", lamp=None, hip=9.9):
    """A slim boot with a thick sole and a plate over the toes."""
    skin(m, "shin_r", [(1.0, hip, 7.7, 1.55, 2.2), (2.2, hip, 7.9, 1.5, 1.95), (3.4, hip, 8.1, 1.35, 1.6), (5.2, hip, 8.1, 1.42, 1.6)], upper, 14, 3.2)
    m.prism("shin_r", [(4.6, .25), (5.0, 0), (10.4, 0), (10.6, .3), (10.5, 1.15), (5.0, 1.15), (4.5, .8)], "zy", hip - 1.68, hip + 1.68, sole, .12); skin(m, "shin_r", [(1.05, hip, 6.0, 1.5, 1.5), (1.9, hip, 6.15, 1.4, 1.3), (2.35, hip, 6.5, 1.0, .9)], "gun", 14, 3)
    for y in (3.1, 4.4): cuff(m, "shin_r", (hip, 8.05), y, y + .42, 1.62, 1.86, "dark", .22, .6, .05); m.box("shin_r", (hip + 1.5, y - .02, 7.5), (hip + 1.78, y + .44, 8.6), "soft", .06)
    if lamp: m.box("shin_r", (hip + 1.63, .52, 5.4), (hip + 1.72, .64, 9.8), lamp, 0)
def leg(m, mat="cloth", hip=9.9, loose=1.0, knee=True, thigh=6.6):
    """Trousers in two parts, with a pad over the knee."""
    k = loose; skin(m, "leg_r", [(thigh - .7, hip, 8, 1.35 * k, 1.5 * k), (thigh + .6, hip, 7.95, 1.62 * k, 1.75 * k), (9.4, hip + .05, 8, 1.85 * k, 2.0 * k), (11.6, hip + .02, 8.05, 1.95 * k, 2.1 * k), (13.2, hip - .15, 8.1, 1.8, 1.95)], mat, 16, 2.7)
    skin(m, "shin_r", [(4.0, hip, 8.1, 1.5 * k, 1.62 * k), (4.7, hip, 8.12, 1.72 * k, 1.85 * k), (5.6, hip, 8.1, 1.55 * k, 1.7 * k), (thigh + .5, hip, 8, 1.4 * k, 1.55 * k)], mat, 16, 2.7)
    if knee: plate(m, "shin_r", [(hip - 1.2, 5.3), (hip - 1.35, 6.7), (hip - .8, 7.9), (hip + .8, 7.9), (hip + 1.35, 6.7), (hip + 1.2, 5.3), (hip + .5, 4.6), (hip - .5, 4.6)], "xy", 5.75, 6.5, "gun", .08, (.3, .32)); m.box("shin_r", (hip - .5, 5.2, 5.68), (hip + .5, 5.32, 5.8), "dark", .02)
def hand(m, bone="fore_r", x=12.7, mat="polymer", y=12.2):
    """A closed hand around something that points forwards."""
    m.box(bone, (x - 1.05, y - .5, 6.9), (x + 1.0, y + 1.5, 9.2), mat, .32)
    for i in range(4): m.box(bone, (x - 1.2, y - .95, 6.95 + i * .56), (x + .9, y + .15, 7.42 + i * .56), mat, .16)
    m.box(bone, (x - 1.35, y + .1, 6.5), (x - .75, y + 1.0, 7.9), mat, .2)
def torso(m, mat, waist=2.75, chest=3.9, deep=2.05, top=23.2, low=13.0):
    skin(m, "body", [(low, 8, 8.05, waist + .15, 1.75), (14.8, 8, 8.0, waist, 1.7), (17.4, 8, 7.95, waist + .5, 1.9), (20.0, 8, 7.95, chest, deep), (22.0, 8, 8.05, chest + .15, deep), (top, 8, 8.2, chest - .7, 1.65), (top + .55, 8, 8.3, 1.9, 1.3)], mat, 20, 2.7)
def belt(m, y=12.9, hx=3.35, hz=2.4, lamp="lit"):
    cuff(m, "hips", (8, 8.05), y - .55, y + .6, hx, hz, "coat", .4, 1.0, .1); m.box("hips", (7.1, y - .5, 5.3), (8.9, y + .55, 5.75), "soft", .12); m.box("hips", (7.4, y - .05, 5.24), (8.6, y + .1, 5.34), lamp, 0)
def neck(m, mat, y=22.8, r=1.35): m.lathe("body", (8, y, 8.2), (8, 25.4, 8.0), [(0, 0), (r + .2, 0), (r, .8), (r, 2.6), (0, 2.6)], mat, 14)


# ---- Gangers: dark street clothes, faces swapped for machines ----
@designs.model
def security_drone():
    """A slim armoured pod with one eye, four thin arms with ringed rotors, and two barrels underneath."""
    m = Model("security_drone", "mob", 1024); top = [(5.6, 8, 8.2, 1.7, 2.6), (6.4, 8, 8.1, 2.9, 4.1), (7.6, 8, 8.0, 3.5, 4.9), (8.6, 8, 8.05, 3.5, 4.9), (9.7, 8, 8.4, 2.7, 3.9), (10.4, 8, 8.9, 1.5, 2.4)]
    skin(m, "pod", top[:4] + [(8.75, 8, 8.05, 3.35, 4.75)], "dark", 22, 2.6); skin(m, "pod", [(8.7, 8, 8.05, 3.55, 4.95), *top[4:]], "own", 22, 2.6, seams=(("x", 8, .06), ("z", 9.6, .05))); cuff(m, "pod", (8, 8.05), 8.2, 8.75, 3.62, 5.0, "gun", .4, 1.7, .08); cuff(m, "pod", (8, 8.05), 8.42, 8.53, 3.68, 5.06, "lit", .3, 1.7, .01)
    m.prism("pod", [(9.6, 9.6), (13.4, 13.0), (13.9, 13.0), (12.4, 9.0)], "zy", 7.8, 8.2, "gun", .08, inset=(.1, .2)); m.box("pod", (7.9, 12.75, 13.35), (8.1, 12.95, 13.95), "lit", 0); m.cyl("pod", (6.6, 9.9, 10.4), (6.4, 13.2, 11.2), .07, "soft", n=6); [m.box("pod", (6.6 + i * .7, 7.0, 12.55), (6.95 + i * .7, 8.0, 12.9), "gun", .05) for i in range(5)]
    m.ball("eye", (8, 7.4, 3.9), 1.75, "polymer", 20, 14); m.lathe("eye", (8, 7.4, 2.9), (8, 7.4, 1.0), [(0, 0), (1.5, 0), (1.5, .9), (1.3, 1.5), (1.12, 1.6), (1.05, 1.1), (0, 1.1)], "gun", 22); m.cyl("eye", (8, 7.4, 1.9), (8, 7.4, 1.62), 1.0, "lit", n=22); m.lathe("eye", (8, 7.4, 1.66), (8, 7.4, 1.4), [(0, 0), (.4, 0), (.34, .16), (0, .22)], "void", 14); m.lathe("pod", (8, 7.4, 4.4), (8, 7.4, 3.5), [(1.9, 0), (2.15, 0), (2.1, .7), (1.95, .9), (1.8, .8)], "gun", 22, True)
    m.box("gun", (7.0, 4.5, 5.2), (9.0, 5.7, 8.8), "gun", .22); [(m.cyl("gun", (x, 5.0, 5.4), (x, 5.0, 1.6), .32, "dark", n=12), m.lathe("gun", (x, 5.0, 2.4), (x, 5.0, .9), [(0, 0), (.46, 0), (.46, 1.2), (.36, 1.4), (.22, 1.3), (0, 1.1)], "soft", 12)) for x in (7.45, 8.55)]; m.box("gun", (7.9, 4.42, 5.6), (8.1, 4.54, 8.4), "lit", 0)
    for i, (x, z) in enumerate(((15.6, 2.2), (.4, 2.2), (15.6, 13.8), (.4, 13.8))):
        s = 1 if x > 8 else -1; a, b = Vector((8 + s * 2.6, 8.2, 8 + (z - 8) * .4)), Vector((x - s * 2.9, 8.75, z - (z - 8) * .44)); m.cable(f"wing_{i}", [a, a.lerp(b, .5) + Vector((0, .5, 0)), b], lambda t: .62 - .2 * t, "gun", 10, 4); m.cable(f"wing_{i}", [a + Vector((0, .5, 0)), a.lerp(b, .5) + Vector((0, 1.05, 0)), b + Vector((0, .35, 0))], .12, "cable", 6, 3)
        m.ring(f"wing_{i}", (x, 0, z), "y", 3.15, .34, 8.3, 9.5, "dark", 28, .12); m.ring(f"wing_{i}", (x, 0, z), "y", 3.2, .2, 8.84, 8.94, "lit", 28, .0); m.box(f"wing_{i}", (x - 2.9, 8.35, z - .16), (x + 2.9, 8.6, z + .16), "gun", .06); m.lathe(f"wing_{i}", (x, 8.1, z), (x, 9.1, z), [(0, 0), (.4, 0), (.62, .2), (.62, .8), (.5, .95), (0, .95)], "gun", 14)
        m.lathe(f"rotor_{i}", (x, 9.05, z), (x, 9.6, z), [(0, 0), (.45, 0), (.4, .3), (0, .45)], "soft", 12)
        for k in range(3): m.box(f"rotor_{i}", (x + .3, 9.12, z - .26), (x + 2.7, 9.2, z + .26), "polymer", .03, turn=((x, 9.16, z), (12, 120 * k, 0)))
    return m


# ---- The cyberpsycho ----
@designs.model
def burner_phone():
    """A cheap folding phone. Its screen stands up as a small hologram."""
    m = Model("burner_phone", size=512); body = [(5.0, 1.6), (4.8, 2.4), (4.8, 7.6), (5.2, 8.2), (10.8, 8.2), (11.2, 7.6), (11.2, 2.4), (11.0, 1.6), (10.2, 1.2), (5.8, 1.2)]; m.prism("root", body, "xy", 7.0, 8.8, "dark", .14, inset=(.4, .3), seams=(("y", 2.6),)); m.box("root", (5.5, 2.9, 6.92), (10.5, 7.6, 7.1), "polymer", .06)
    for r in range(4): [m.box("root", (5.8 + c * 1.5, 3.2 + r * 1.05, 6.78), (6.9 + c * 1.5, 3.9 + r * 1.05, 7.0), "gun" if (r, c) != (0, 1) else "lit", .08) for c in range(3)]
    for x in (5.2, 9.4): m.cyl("root", (x, 8.5, 7.6), (x + 1.4, 8.5, 7.6), .55, "soft", n=14, bev=.06)
    m.cyl("lid", (6.7, 8.5, 7.6), (9.3, 8.5, 7.6), .5, "gun", n=14, bev=.05); m.prism("lid", [(5.0, 8.9), (4.8, 9.4), (4.8, 13.8), (5.4, 14.6), (10.6, 14.6), (11.2, 13.8), (11.2, 9.4), (11.0, 8.9)], "xy", 7.3, 8.5, "own", .12, inset=(.25, .25)); m.box("lid", (5.4, 9.5, 7.2), (10.6, 13.9, 7.4), "void", .05); m.box("lid", (5.3, 14.1, 7.18), (10.7, 14.2, 7.34), "lit", 0); m.cyl("lid", (10.4, 14.3, 8.0), (10.4, 15.9, 8.0), .16, "soft", n=8); m.ball("lid", (10.4, 15.95, 8.0), .26, "lit", 10, 8); m.decal("lid", [(10.4, 13.7, 7.16), (5.6, 13.7, 7.16), (10.4, 9.7, 7.16)], "call", dens=2.6)
    return m
@designs.model
def contract():
    """A job on a chip: a slim black card with a red mark and gold teeth."""
    m = Model("contract", size=512); m.prism("root", [(3.6, 2.4), (3.6, 12.2), (5.2, 13.8), (12.4, 13.8), (12.4, 2.4), (11.6, 1.8), (4.4, 1.8)], "xy", 7.3, 8.7, "dark", .16, inset=(.35, .3), seams=(("y", 4.0),)); m.prism("root", [(4.3, 4.6), (4.3, 11.9), (5.5, 13.1), (11.7, 13.1), (11.7, 4.6)], "xy", 7.05, 7.4, "gun", .08, inset=(.12, .15)); m.decal("root", [(11.4, 12.7, 7.02), (4.7, 12.7, 7.02), (11.4, 5.0, 7.02)], "wanted", dens=2.6)
    [m.box("root", (4.7 + i * 1.02, 2.1, 7.0), (5.35 + i * 1.02, 3.6, 7.36), "gold", .06) for i in range(7)]; m.box("root", (12.36, 5.0, 7.7), (12.5, 12.0, 8.0), "lit", 0); m.box("root", (3.5, 5.0, 7.7), (3.64, 11.4, 8.0), "lit", 0); m.cyl("core", (5.0, 12.9, 7.1), (5.0, 12.9, 6.9), .3, "lit", n=12)
    return m
