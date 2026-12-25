"""The Tech Bench and the Ripperdoc Chair: models, animations and sounds."""
import math, random
import numpy as np
from make_assets import *

STEEL, RUST, LEATHER, CHROME = (150, 159, 180), (128, 72, 44), (142, 28, 48), (206, 214, 228)
GRAPHITE, CERAMIC, AMBER = (38, 42, 56), (226, 232, 242), (240, 186, 44)
chrome = polished(CHROME)


def leather(x, y, w, h, r):
    """A smooth cushion: full in the middle, falling away to a neat seam around it."""
    dx, dy = min(x, w - 1 - x), min(y, h - 1 - y); u, v = (x + .5) / w * 2 - 1, (y + .5) / h * 2 - 1; k = 1.16 - .34 * max(abs(u), abs(v)) ** 4 - .16 * v + .18 * band(v + .25 * u, -.42, .2)
    if w > 30 and h > 20 and (dx == 4 and dy >= 4 or dy == 4 and dx >= 4): return tint(LEATHER, .55)
    if w > 30 and h > 20 and (dx == 5 and dy >= 5 or dy == 5 and dx >= 5): return lift(LEATHER, k * 1.18)
    return lift(LEATHER, k)
def cutting_mat(x, y, w, h, r):
    line = max(1 if x % 40 == 0 or y % 40 == 0 else 0, .45 if x % 8 == 0 or y % 8 == 0 else 0); return blend(tint((18, 58, 66), 1.1 - .25 * y / h), CYAN, .42 * line)
def pegboard(x, y, w, h, r):
    d = math.hypot(x % 12 - 5.5, y % 12 - 5.5); c = metal((52, 57, 76))(x, y, w, h, r); return tint(c, .42) if d < 1.7 else lift(c, 1.12) if d < 2.6 and y % 12 > 5 else c
def waveform(colour, seed, bars=False):
    """A dark screen with a fine grid, a glowing curve and a few level bars."""
    rnd = random.Random(seed); heights = [.35 + .65 * rnd.random() for _ in range(64)]
    def paint(x, y, w, h, r):
        u, v = (x + .5) / w, (y + .5) / h; c = tint(colour, .10 + .05 * (1 - v)); c = blend(c, colour, .10 if x % 8 == 0 or y % 8 == 0 else 0)
        if bars and .05 < u < .32 and .08 < v < .92: row = int((v - .08) / .84 * 9); return blend(c, colour, .85) if ((v - .08) / .84 * 9) % 1 < .5 and (u - .05) / .27 < heights[row] else c
        mid = .5 + .28 * math.sin(u * 34 + seed) * math.exp(-((u - .66) / .17) ** 2); d = abs(v - mid) * h; return blend(blend(c, colour, .45 * math.exp(-(d / 5) ** 2)), (225, 255, 252), max(0, 1.4 - d))
    return paint
def body_scan(x, y, w, h, r):
    """A figure made of light, with a scan line across it."""
    u, v = abs((x + .5) / w * 2 - 1), (y + .5) / h; box = lambda x0, x1, y0, y1: max(x0 - u, u - x1, (y0 - v) * 1.6, (v - y1) * 1.6)
    d = min(math.hypot(u, (v - .15) * 1.7) - .19, box(-1, .30, .28, .60), box(.38, .54, .29, .62), box(.05, .27, .60, .95)); c = blend(tint(CYAN, .09), CYAN, .10 if x % 8 == 0 or y % 8 == 0 else 0)
    if d < 0: c = blend(tint(CYAN, .30), tint(CYAN, .55), v)
    c = blend(c, (190, 255, 250), max(0, 1 - abs(d) * w / 3.2)); return blend(c, (255, 255, 255), max(0, 1 - abs(v - .38) * h / 1.6))


def key(v, e=None): return {"vector": v, **({"easing": e} if e else {})}
def path(points, loop=True):
    """Smooth movement through (time, x, y, z) points."""
    return {str(t): key([x, y, z], "easeInOutSine") for t, x, y, z in points}
def flicker(times, big=1.0):
    """A flash that jumps between hidden and shown at the given times."""
    out = {"0.0": key([.001] * 3)}
    for t in times:
        out[f"{t:.2f}"] = key([big] * 3); out[f"{t + .06:.2f}"] = key([.55 * big] * 3); out[f"{t + .1:.2f}"] = key([.001] * 3)
    return out


def reach(x, z, y=13.0, tilt=0):
    """Angles (yaw, upper, lower, head) that put the welder's tip at this spot over the bench, tool pointing down."""
    f, up, a, b = math.hypot(x - 4.4, 11.8 - z) - .4, y + 3.8 - 15.3, 6.1, 6.2; d = min(math.hypot(f, up), a + b - .01)
    line, bend = math.atan2(up, f), math.acos((a * a + d * d - b * b) / (2 * a * d)); u = math.pi / 2 - (line + bend)
    low = -math.atan2(up - a * math.cos(u), f - a * math.sin(u)); deg = math.degrees
    return deg(math.atan2(x - 4.4, 11.8 - z)), deg(u), deg(low - u), deg(-low) + tilt
def arm(stops, ease="easeInOutSine"):
    """Bone animations for the bench's arm, moving through (time, x, z, height, tilt)."""
    out = {n: {"rotation": {}} for n in ("arm_yaw", "arm_upper", "arm_lower", "arm_head")}
    for t, x, z, y, tilt in stops:
        yaw, u, l, h = reach(x, z, y, tilt); t = str(float(t))
        for n, v in (("arm_yaw", [0, yaw, 0]), ("arm_upper", [u, 0, 0]), ("arm_lower", [l, 0, 0]), ("arm_head", [h, 0, 0])): out[n]["rotation"][t] = key([round(q, 2) for q in v], ease)
    return out


def tech_bench():
    m = GeoModel("tech_bench", kind="block", seed=11)
    m.bone("root", pivot=(8, 0, 8))
    b = lambda *a, **k: m.box("root", *a, **k); cut = lambda *a, **k: bevelled(m.box, *a, **k); rod = lambda *a, **k: rounded(m.box, *a, **k); dark, frame, plate = metal(GRAPHITE), metal(EDGE), panelled(MID)
    # Cabinet: three drawers with lit handles, and a vented door
    cut("root", (1, 1, 3), (15, 11, 15), panelled(GRAPHITE, 8), .6, skip="up"); cut("root", (1.6, 0, 3.6), (14.4, 1.05, 14.4), matte((20, 22, 30)), .5, skip="up"); b((1.7, .45, 3.52), (14.3, .7, 3.62), flat(CYAN), True)
    for i in range(3): y = 1.6 + i * 3.05; cut("root", (1.7, y, 2.55), (8, y + 2.8, 3.1), metal(MID), .25, "x"); b((3.4, y + 1.95, 2.46), (6.3, y + 2.2, 2.58), flat(CYAN if i < 2 else MAGENTA), True)
    cut("root", (8.5, 1.6, 2.55), (14.3, 7.45, 3.1), metal(MID), .4, "z", only={"north": vents(MID)}); cut("root", (8.5, 7.75, 2.55), (14.3, 10.5, 3.1), metal(MID), .4, "z")
    for i, c in enumerate((CYAN, MAGENTA, YELLOW)): rod("root", (9.9 + i * 1.5, 9.1), .42, 2.42, 2.6, flat(c), axis="z", glow=True)
    # Worktop: one clean slab with a line of light along its front
    cut("root", (0, 11, .5), (16, 12.6, 16), metal((92, 100, 122)), .45, "x"); b((.5, 11.65, .42), (15.5, 11.95, .54), flat(CYAN), True)
    b((1.6, 12.6, 2), (10.4, 12.72, 10.6), matte(DARK), only={"up": cutting_mat})
    # Tool wall with a neon tube
    cut("root", (0, 12.6, 14.4), (16, 22, 15.6), dark, .5, "z", only={"north": pegboard, "south": panelled(GRAPHITE)}); rod("root", (22.55, 14.6), .34, .9, 15.1, flat(MAGENTA), axis="x", glow=True)
    for x in (.2, 15.1): cut("root", (x, 22, 14), (x + .7, 23.1, 15.2), frame, .25, "x")
    b((1.3, 15, 14), (1.8, 20.4, 14.4), chrome); rod("root", (1.55, 20.6), .85, 13.95, 14.4, chrome, axis="z", n=3)                                              # spanner
    for x, c in ((3.45, (232, 62, 74)), (5.05, YELLOW)): rod("root", (x, 14.1), .36, 17.5, 20.8, matte(c), n=3); rod("root", (x, 14.1), .14, 14.8, 17.5, chrome, n=2)  # screwdrivers
    for i, c in enumerate((CYAN, MAGENTA, GOLD)): rod("root", (7.1, 16 + i * 1.9), .8, 13.5, 14.4, matte(tint(c, .72)), axis="z"); rod("root", (7.1, 16 + i * 1.9), .32, 13.42, 13.6, dark, axis="z", n=3)   # cable reels
    # A soldering iron in its holder, and a small stack of circuit boards
    cut("root", (11.2, 12.6, 1.8), (12, 13.2, 4.6), dark, .2, "z"); rod("root", (11.6, 12.9), .15, .9, 1.8, flat((255, 150, 60)), axis="z", n=2, glow=True)
    for i in range(2): b((.9, 12.6 + i * .5, 11.5), (3.3, 12.85 + i * .5, 13.8), matte((24, 86, 78))); b((1.5, 12.85 + i * .5, 12.1), (2.7, 13.05 + i * .5, 13.2), dark)
    # Tilted monitor
    m.bone("monitor", "root", (12, 14, 12.6), [-8, 14, 0])
    rod("monitor", (12, 12.7), .45, 12.6, 15, frame); cut("monitor", (8.7, 14.5, 12.1), (15.5, 20.5, 12.9), dark, .5, "z")
    m.box("monitor", (9.05, 14.85, 11.98), (15.15, 20.15, 12.12), matte(DARK), True, density=10, faces="north", only={"north": waveform(CYAN, 3, True)})
    m.bone("scanline", "monitor"); m.box("scanline", (9.05, 15.0, 11.93), (15.15, 15.15, 11.97), flat(WHITE), True, faces="north")
    # Hologram plate, with the item being made floating above it
    rod("root", (13, 7.7), 2.15, 12.6, 13.0, frame, n=8); rod("root", (13, 7.7), 1.85, 12.95, 13.1, dark, n=8)
    m.bone("plate", "root", (13, 13.2, 7.7)); m.box("plate", (11.2, 13.15, 5.9), (14.8, 13.15, 9.5), hologram_ring, True, False, density=16, faces="up down")
    m.bone("holo_beam", "root", (13, 13.2, 7.7))
    beam = lambda x, y, w, h, r: CYAN + (int(140 * (y / h) ** 1.2 * (1 - abs((x + .5) / w * 2 - 1) ** 2)),)
    m.box("holo_beam", (11.2, 13.2, 7.7), (14.8, 19, 7.7), beam, True, False, faces="north south"); m.box("holo_beam", (13, 13.2, 5.9), (13, 19, 9.5), beam, True, False, faces="east west")
    m.bone("holo_item", "root", (13, 14.6, 7.7))
    # Robot arm: round joints, slim amber links and a lit seam
    amber = metal(AMBER); m.bone("arm_yaw", "root", (4.4, 13, 11.8)); rod("arm_yaw", (4.4, 11.8), 1.8, 12.6, 13.7, dark, n=8); rod("arm_yaw", (4.4, 11.8), 1.5, 13.65, 14.0, flat(AMBER), n=8, glow=True); rod("arm_yaw", (4.4, 11.8), 1.35, 13.9, 14.6, frame, n=8)
    for x in (3.3, 4.9): cut("arm_yaw", (x, 14.3, 11), (x + .6, 16.1, 12.6), dark, .4, "x")
    m.bone("arm_upper", "arm_yaw", (4.4, 15.3, 11.8)); cut("arm_upper", (3.9, 14.8, 11.25), (4.9, 21.2, 12.35), amber, .3); b2 = lambda *a, **k: m.box("arm_upper", *a, **k); b2((4.25, 16.4, 11.14), (4.55, 20, 11.27), flat(CYAN), True); rod("arm_upper", (15.3, 11.8), .95, 3.85, 4.95, frame, axis="x"); rod("arm_upper", (21.4, 11.8), 1.0, 3.5, 5.3, dark, axis="x"); rod("arm_upper", (21.4, 11.8), .45, 3.42, 5.38, flat(CYAN), axis="x", glow=True)
    m.bone("arm_lower", "arm_upper", (4.4, 21.4, 11.8)); cut("arm_lower", (3.95, 20.95, 5.6), (4.85, 21.85, 11), amber, .25, "z"); rod("arm_lower", (4.4, 22.0), .18, 6.4, 10.6, matte(DARK), axis="z", n=2)
    m.bone("arm_head", "arm_lower", (4.4, 21.4, 5.6)); rod("arm_head", (21.3, 5.2), .95, 3.55, 5.25, dark, axis="x"); rod("arm_head", (21.3, 5.2), .42, 3.47, 5.33, flat(MAGENTA), axis="x", glow=True); rod("arm_head", (4.4, 5.2), .42, 18.6, 20.6, chrome, n=3); rod("arm_head", (4.4, 5.2), .2, 17.8, 18.6, flat((255, 190, 110)), n=2, glow=True)
    m.bone("flash", "arm_head", (4.4, 17.6, 5.2))
    spark = lambda x, y, w, h, r: WHITE + (int(255 * max(0, 1 - math.hypot((x + .5) / w * 2 - 1, (y + .5) / h * 2 - 1)) ** 1.6),)
    for f, a, c in (("north south", (2.6, 15.8, 5.2), (6.2, 19.4, 5.2)), ("east west", (4.4, 15.8, 3.4), (4.4, 19.4, 7)), ("up down", (2.6, 17.6, 3.4), (6.2, 17.6, 7))):
        m.box("flash", a, c, spark, True, False, density=8, faces=f)

    hide, show = [.001] * 3, [1, 1, 1]
    scan = {"position": {"0.0": key([0, 0, 0]), "1.5": key([0, 4.6, 0], "easeInOutSine"), "3.0": key([0, 0, 0], "easeInOutSine")}}
    idle = {"loop": True, "animation_length": 6, "bones": {
        "scanline": {"position": {**scan["position"], "4.5": key([0, 4.6, 0], "easeInOutSine"), "6.0": key([0, 0, 0], "easeInOutSine")}},
        **arm([(0, 5.4, 7.4, 15.4, -12), (3, 6.8, 6.6, 16, -6), (6, 5.4, 7.4, 15.4, -12)]),
        "flash": {"scale": hide}, "holo_beam": {"scale": hide}, "plate": {"rotation": {"0.0": key([0, 0, 0]), "6.0": key([0, 90, 0])}}}}
    work = {"loop": True, "animation_length": 2, "bones": {
        "scanline": {"position": {"0.0": key([0, 0, 0]), "0.5": key([0, 4.6, 0]), "1.0": key([0, 0, 0]), "1.5": key([0, 4.6, 0]), "2.0": key([0, 0, 0])}},
        # Welds at one spot, lifts, welds at the next. WELDS in TechBenchEntity.java uses the same two spots.
        **arm([(0, 4.2, 7.6, 13, 6), (.45, 4.9, 7.0, 13, 6), (.75, 6.4, 6.2, 15, -8), (1, 7.8, 5.0, 13, -6), (1.45, 7.0, 4.4, 13, -6), (1.75, 5.4, 6.2, 15, 8), (2, 4.2, 7.6, 13, 6)]),
        "flash": {"scale": flicker([.02, .14, .26, .40, 1.02, 1.13, 1.27, 1.38])},
        "holo_beam": {"scale": {"0.0": key(show), "1.0": key([1.08, 1, 1.08], "easeInOutSine"), "2.0": key(show, "easeInOutSine")}},
        "holo_item": {"position": {"0.0": key([0, 0, 0]), "1.0": key([0, .7, 0], "easeInOutSine"), "2.0": key([0, 0, 0], "easeInOutSine")}},
        "plate": {"rotation": {"0.0": key([0, 0, 0]), "2.0": key([0, 180, 0])}}}}
    m.save({"idle": idle, "work": work}, {
        "gui": {"rotation": [25, 215, 0], "translation": [0, -5.5, 0], "scale": [.56, .56, .56]},
        "ground": {"translation": [0, 0, 0], "scale": [.3, .3, .3]}, "fixed": {"rotation": [0, 180, 0], "translation": [0, -5, 0], "scale": [.5, .5, .5]},
        **{f"thirdperson_{s}hand": {"rotation": [65, 45, 0], "translation": [0, 0, 0], "scale": [.36, .36, .36]} for s in ("right", "left")},
        **{f"firstperson_{s}hand": {"rotation": [0, 215, 0], "translation": [0, -2, 0], "scale": [.4, .4, .4]} for s in ("right", "left")}})



def ripperdoc_chair():
    m = GeoModel("ripperdoc_chair", density=7, kind="block", seed=23)
    m.bone("root", pivot=(8, 0, 0)); b = lambda *a, **k: m.box("root", *a, **k); cut = lambda *a, **k: bevelled(m.box, *a, **k); rod = lambda *a, **k: rounded(m.box, *a, **k); dark, frame, mid = metal(GRAPHITE), metal(EDGE), metal(MID)
    # Floor plate with a ring of light, and a round pedestal
    cut("root", (2, 0, -12), (14, .8, 11.3), dark, 1.6, skip="down"); cut("root", (2.6, .78, -11.4), (13.4, .92, 10.7), panelled(MID), 1.4, skip="down"); cut("root", (1.94, .3, -12.06), (14.06, .5, 11.36), flat(MAGENTA), 1.6, glow=True, edge=flat(MAGENTA), ends=False)
    rod("root", (8, 1), 4.0, .9, 2.2, mid, n=8); rod("root", (8, 1), 3.4, 2.15, 2.5, flat(MAGENTA), n=8, glow=True); rod("root", (8, 1), 3.1, 2.45, 3.6, dark, n=8); rod("root", (8, 1), 1.5, 3.6, 5.9, chrome, n=6)
    for x in (5.6, 10.4): rod("root", (x, 3.8), .42, 3.4, 5.9, chrome, n=3)
    # Seat
    cut("root", (2.8, 5.8, -4), (13.2, 7.1, 9), frame, .45, "z")
    for x in (2.7, 13.18): b((x, 6.3, -3.4), (x + .12, 6.6, 8.4), flat(CYAN), True, faces="east west")
    cut("root", (3.4, 7.1, -3.6), (12.6, 8.9, 2.6), leather, .4, "x"); cut("root", (3.4, 7.1, 2.8), (12.6, 8.9, 8.8), leather, .4, "x")
    for x in (2.3, 12.6): cut("root", (x, 7, -3.6), (x + 1.1, 9.7, 8.6), leather, .35, "z")
    # Leg rest
    m.bone("legrest", "root", (8, 7.6, 8.8), [16, 0, 0]); l = lambda *a, **k: m.box("legrest", *a, **k)
    cut("legrest", (3.8, 6, 8.8), (12.2, 7, 15.6), dark, .3, "z"); cut("legrest", (3.6, 7, 8.9), (12.4, 8.5, 12), leather, .35, "x"); cut("legrest", (3.6, 7, 12.2), (12.4, 8.5, 15.2), leather, .35, "x")
    cut("legrest", (3.4, 6, 15.2), (12.6, 9.6, 16), frame, .35, "x"); l((4.2, 8.9, 15.1), (11.8, 9.15, 15.24), flat(CYAN), True)
    # Back rest, head rest and neural halo
    m.bone("back", "root", (8, 8, -3.4), [-9, 0, 0]); k = lambda *a, **q: m.box("back", *a, **q)
    cut("back", (2.8, 7.6, -7), (13.2, 23, -5.4), dark, .7, "z")
    for lo, hi, x in ((8.6, 13, 3.4), (13.2, 17.8, 3.4), (18, 22.4, 3.8)): cut("back", (x, lo, -5.4), (16 - x, hi, -3.7), leather, .4, "x")
    for x in (2.4, 12.6): cut("back", (x, 9, -5.6), (x + 1, 17.4, -3), leather, .35)
    for i in range(6): y = 9 + i * 2.2; cut("back", (6.9, y, -7.9), (9.1, y + 1.5, -7), frame, .35, "x"); k((7.4, y + .55, -8.02), (8.6, y + .95, -7.88), flat(MAGENTA), True)
    for x in (7.3, 8.7): rod("back", (x, -6.2), .3, 23, 24.4, chrome, n=3)
    cut("back", (5, 23.6, -6.4), (11, 27.2, -4.6), leather, .5, "x")
    m.bone("halo", "back", (8, 26, -5)); h = lambda *a, **q: m.box("halo", *a, **q); white = metal(CERAMIC)
    cut("halo", (3, 25.6, -7), (13, 26.8, -6.2), white, .3, "x"); cut("halo", (3, 25.6, -6.4), (3.8, 26.8, -1), white, .25, "z"); cut("halo", (12.2, 25.6, -6.4), (13, 26.8, -1), white, .25, "z")
    h((3.9, 26.05, -6.22), (12.1, 26.35, -6.1), flat(CYAN), True); h((3.78, 26.05, -6), (3.9, 26.35, -1.3), flat(CYAN), True); h((12.1, 26.05, -6), (12.22, 26.35, -1.3), flat(CYAN), True)
    for x in (3.4, 12.6): rod("halo", (x, 26.2), .75, -1.3, -.6, dark, axis="z"); rod("halo", (x, 26.2), .38, -.66, -.5, flat(MAGENTA), axis="z", glow=True)
    # Arm rests with cuffs
    for x in (.4, 13.4):
        rod("root", (x + 1.1, .8), .6, 6.4, 10.2, chrome, n=4); cut("root", (x, 10.2, -4), (x + 2.2, 11.1, 6.4), frame, .3, "z"); cut("root", (x + .1, 11.1, -3.6), (x + 2.1, 11.8, 5.8), leather, .3, "z")
        cut("root", (x - .1, 11.0, 3), (x + 2.3, 12.5, 4.4), dark, .4, "z"); cut("root", (x - .16, 10.95, 3.55), (x + 2.36, 12.56, 3.85), flat(YELLOW), .42, "z", glow=True, edge=flat(YELLOW))
    # Equipment column and boom
    cut("root", (12.3, 0, -15.7), (15.7, 1.4, -12.3), frame, .7); cut("root", (13, 1.4, -15), (15, 29, -13), dark, .45, only={"north": vents(GRAPHITE)}); b((12.92, 8, -14.2), (13.04, 27, -13.8), flat(CYAN), True)
    for z, c in ((-13.55, (196, 40, 82)), (-14.45, (46, 122, 176))): rod("root", (15.15, z), .26, 4, 27, matte(c), n=3, ends=False)
    cut("root", (3.6, 28.6, -15.2), (15.4, 30.4, -12.8), mid, .5, "x"); b((4, 29.35, -12.86), (12.6, 29.6, -12.74), flat(CYAN), True)
    cut("root", (7, 28.8, -12.8), (9, 30, -1), mid, .35, "z"); rod("root", (8, 30.1), .3, -12.8, -2, matte(DARK), axis="z", n=3)
    # Ring lamp
    m.bone("lamp", "root", (8, 28.8, -1)); rod("lamp", (8, -.8), 4.6, 27.75, 28.9, white, n=8); rod("lamp", (8, -.8), 4.1, 27.45, 27.8, flat((232, 250, 255)), n=8, glow=True); rod("lamp", (8, -.8), 1.7, 27.3, 27.5, dark, n=8); rod("lamp", (8, -.8), 1.2, 28.9, 29.4, frame, n=6)
    # Two surgical arms
    for n, x, c in (("a", 4.6, MAGENTA), ("b", 11.4, CYAN)):
        m.bone(f"{n}_upper", "root", (x, 29, -8)); rod(f"{n}_upper", (29, -8), 1.15, x - 1.0, x + 1.0, dark, axis="x"); rod(f"{n}_upper", (x, -8), .62, 21.6, 28.4, white, n=4); rod(f"{n}_upper", (x, -8), .7, 24.4, 25.0, flat(c), n=4, glow=True)
        m.bone(f"{n}_lower", f"{n}_upper", (x, 21.6, -8)); rod(f"{n}_lower", (21.6, -8), .95, x - .9, x + .9, dark, axis="x"); rod(f"{n}_lower", (21.6, -8), .4, x - .97, x + .97, flat(c), axis="x", glow=True); rod(f"{n}_lower", (x, -8), .45, 15.6, 21, chrome, n=4)
        m.bone(f"{n}_tool", f"{n}_lower", (x, 15.6, -8)); rod(f"{n}_tool", (x, -8), .92, 14.6, 16, dark)
        if n == "a":
            for i in range(3): q = i * math.tau / 3; rod("a_tool", (x + .6 * math.cos(q), -8 + .6 * math.sin(q)), .15, 12.5, 14.7, chrome, n=2)
            rod("a_tool", (x, -8), .2, 13.2, 14.6, flat(MAGENTA), n=3, glow=True)
        else: rod("b_tool", (x, -8), .55, 12.7, 14.6, flat(CYAN), n=4, glow=True); rod("b_tool", (x, -8), .7, 12.4, 12.75, frame, n=4); rod("b_tool", (x, -8), .1, 10.8, 12.4, chrome, n=2)
    # Body monitor on a swing arm
    rod("root", (14, 18.4), .4, -13, -5.4, frame, axis="z", n=4)
    m.bone("monitor", "root", (14, 18.4, -5.4), [0, 24, 0]); cut("monitor", (13.75, 14.4, -5.8), (14.65, 23.4, .4), dark, .5, "x"); m.box("monitor", (13.63, 14.8, -5.4), (14.77, 23, 0), matte(DARK), True, density=11, faces="east west", only={"east": body_scan, "west": body_scan})
    # Tray of tools and vials
    rod("root", (2.4, -10.6), .4, .8, 14, chrome, n=4); cut("root", (.3, 14, -13.4), (4.5, 14.45, -7.8), white, .4)
    for i, c in enumerate((MAGENTA, CYAN, (120, 255, 120))): rod("root", (1.15 + i * 1.1, -12.25), .38, 14.4, 16.2, flat(c), n=4, glow=True); rod("root", (1.15 + i * 1.1, -12.25), .44, 16.15, 16.55, dark, n=4)
    for z, x in ((-10.85, 3.9), (-10.05, 3.4)): rod("root", (14.6, z), .14, .9, x, chrome, axis="x", n=2)
    cut("root", (1.2, 14.4, -9.3), (3.0, 14.75, -8.4), matte((24, 86, 78)), .15)

    fold = {"a_upper": (-62, 0, -14), "a_lower": (118, 0, 0), "a_tool": (-20, 0, 0), "b_upper": (-62, 0, 14), "b_lower": (118, 0, 0), "b_tool": (-20, 0, 0)}
    ready = {"a_upper": (-34, 0, -6), "a_lower": (14, 0, 6), "a_tool": (12, 0, 0), "b_upper": (-30, 0, 6), "b_lower": (10, 0, -6), "b_tool": (14, 0, 0)}
    add = lambda v, d: [a + e for a, e in zip(v, d)]
    idle = {n: {"rotation": path([(0, *v), (2.5, *add(v, (2, 0, 0))), (5, *v)])} for n, v in fold.items()}
    lower = {n: {"rotation": {"0.0": key(list(v)), "0.35": key(add(v, (-6, 0, 0)), "easeOutSine"), "1.4": key(list(ready[n]), "easeInOutBack")}} for n, v in fold.items()}
    moves = {"a_upper": [(0, 0, 0), (7, 5, 3), (-4, 2, 6), (6, -4, 0)], "a_lower": [(0, 0, 0), (-10, 0, 4), (12, 0, 0), (-6, 0, -4)], "a_tool": [(0, 0, 0), (0, 70, 0), (0, -50, 0), (0, 90, 0)],
             "b_upper": [(0, 0, 0), (-5, -4, -4), (6, 3, 0), (-3, -5, -6)], "b_lower": [(0, 0, 0), (12, 0, 0), (-8, 0, -4), (9, 0, 3)], "b_tool": [(0, 0, 0), (14, 0, 0), (-8, 0, 0), (10, 0, 0)]}
    operate = {n: {"rotation": path([(round(i * 1.25, 2), *add(ready[n], (d + [d[0]])[i])) for i in range(5)])} for n, d in moves.items()}
    halo = lambda y: {"position": {"0.0": key([0, y, 0]), "2.5": key([0, y + .25, 0], "easeInOutSine"), "5.0": key([0, y, 0], "easeInOutSine")}}
    m.save({"idle": {"loop": True, "animation_length": 5, "bones": {**idle, "halo": halo(1.6)}},
            "lower": {"animation_length": 1.4, "bones": {**lower, "halo": {"position": {"0.0": key([0, 1.6, 0]), "0.9": key([0, .3, 0], "easeInOutSine")}}, "lamp": {"rotation": {"0.0": key([0, 0, 0]), "0.8": key([10, 0, 0], "easeOutBack")}}}},
            "operate": {"loop": True, "animation_length": 5, "bones": {**operate, "halo": halo(.3), "lamp": {"rotation": path([(0, 10, 0, 0), (2.5, 6, 0, 4), (5, 10, 0, 0)])}}}}, {
        "gui": {"rotation": [22, 35, 0], "translation": [2, -6, 0], "scale": [.42, .42, .42]},
        "ground": {"scale": [.22, .22, .22]}, "fixed": {"rotation": [0, 90, 0], "translation": [-2, -5, 0], "scale": [.34, .34, .34]},
        **{f"thirdperson_{s}hand": {"rotation": [65, 45, 0], "scale": [.24, .24, .24]} for s in ("right", "left")},
        **{f"firstperson_{s}hand": {"rotation": [0, 215, 0], "translation": [0, -2, 0], "scale": [.27, .27, .27]} for s in ("right", "left")}})


def noise(n, seed): return np.random.default_rng(seed).normal(size=n)
def highpass(x, a=.85): return np.concatenate([[0], x[1:] - a * x[:-1]])
def chime(t, start, f, decay=9, amp=.5):
    u = np.maximum(0, t - start); return (t >= start) * amp * np.minimum(1, u / .004) * np.exp(-u * decay) * (np.sin(2 * np.pi * f * u) + .3 * np.sin(4 * np.pi * f * u))

def sounds():
    n = int(SR * 2.05); t = np.arange(n) / SR                                    # two seconds of welding and motors
    x = .10 * tone(np.full(n, 100.)) + .06 * tone(np.full(n, 200.)); rng = random.Random(8); hiss = highpass(noise(n, 5))
    motor = 330 + 90 * np.sin(2 * np.pi * t) + 40 * np.sin(2 * np.pi * 2.3 * t); move = np.clip(np.sin(2 * np.pi * (t - .45)) * 1.6, 0, 1)
    x += .10 * move * (tone(motor) + .5 * np.sign(tone(motor * .5)))
    for s, e in ((.02, .46), (1.02, 1.46)):
        gate = ((t > s) & (t < e)).astype(float); crackle = np.repeat([rng.random() ** 3 for _ in range(n // 90 + 1)], 90)[:n]
        x += gate * (.16 * hiss * (.35 + 1.6 * crackle) + .10 * np.sign(tone(np.full(n, 120.))) * crackle)
    x *= np.minimum(1, t / .02); save_sound("block/bench_work", x, .6)
    n = int(SR * 1.1); t = np.arange(n) / SR; x = chime(t, 0, 988) + chime(t, .09, 1319) + chime(t, .18, 1976, 6)
    x += .16 * highpass(noise(n, 9)) * np.exp(-np.maximum(0, t - .02) * 16) * (t > .02); save_sound("block/bench_done", x, .7)
    n = int(SR * 1.9); t = np.arange(n) / SR; drop = 210 - 120 * np.minimum(1, t / 1.2)   # hydraulics, a clunk, then two beeps
    x = .22 * highpass(noise(n, 12), .6) * np.exp(-((t - .18) / .16) ** 2) + .13 * (t < 1.25) * np.minimum(1, t / .1) * (tone(drop) + .4 * np.sign(tone(drop * 2)))
    u = np.maximum(0, t - 1.22); x += (t > 1.22) * .8 * np.exp(-u * 26) * np.sin(2 * np.pi * 85 * u) + (t > 1.22) * .25 * np.exp(-u * 60) * noise(n, 13)
    x += chime(t, 1.42, 1568, 22, .28) + chime(t, 1.56, 1568, 22, .28); save_sound("block/chair_sit", x, .75)
    n = int(SR * .09); t = np.arange(n) / SR; save_sound("ui_click", np.exp(-t * 70) * (tone(1500 + 900 * np.exp(-t * 90)) + .4 * tone(np.full(n, 3100.))), .6)


def main(): tech_bench(); ripperdoc_chair(); sounds()
