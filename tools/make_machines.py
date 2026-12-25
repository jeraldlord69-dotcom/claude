"""The Tech Bench and the Ripperdoc Chair: models, animations and sounds."""
import math, random
import numpy as np
from make_assets import *

STEEL, RUST, LEATHER, CHROME = (112, 118, 140), (128, 72, 44), (118, 26, 40), (196, 206, 222)


def chrome(x, y, w, h, r):
    """Polished metal: a bright sky, a dark horizon and a lit floor."""
    t = y / max(1, h - 1)
    k = .95 - .35 * t if t < .42 else .30 + .1 * r.random() if t < .56 else .50 + .55 * (t - .56) / .44
    if x == 0: k *= 1.2
    return tint(CHROME, k * r.uniform(.97, 1.03))
def vents(base):
    m = metal(base)
    return lambda x, y, w, h, r: tint(base, .28) if 3 < x < w - 4 and 3 < y < h - 4 and y % 4 < 2 else m(x, y, w, h, r)
def leather(x, y, w, h, r):
    """Padded leather with a stitched border."""
    dx, dy = abs(x / max(1, w - 1) * 2 - 1), abs(y / max(1, h - 1) * 2 - 1); k = 1.12 - .38 * max(dx, dy) ** 3
    if w > 12 and h > 10:
        if (x in (2, w - 3) and y % 3 == 0 and 1 < y < h - 2) or (y in (2, h - 3) and x % 3 == 0 and 1 < x < w - 2): return tint((224, 150, 120), .8)
        if x % 13 == 6 and 3 < y < h - 4: k *= .72         # seams
    return tint(LEATHER, k * r.uniform(.94, 1.05))
def drawer(x, y, w, h, r):
    if x in (0, w - 1) or y in (0, h - 1): return tint(DARK, .5)
    if h * .36 < y < h * .62 and w * .32 < x < w * .68: return tint(CHROME, .95 if y < h * .48 else .45)
    return metal(MID)(x, y, w, h, r)
def cutting_mat(x, y, w, h, r):
    if x % 8 == 0 or y % 8 == 0: return tint(CYAN, .55 if (x % 16 == 0 or y % 16 == 0) else .32)
    return tint((14, 60, 66), r.uniform(.9, 1.1))
def pegboard(x, y, w, h, r):
    return tint(DARK, .45) if x % 6 == 3 and y % 6 == 3 else metal((54, 57, 78))(x, y, w, h, r)
def waveform(colour, seed, bars=False):
    rnd = random.Random(seed); heights = [rnd.random() for _ in range(64)]
    def paint(x, y, w, h, r):
        if bars and x < w * .34 and 2 < y < h - 3:
            return tint(colour, .9) if y % 5 < 2 and x > 2 and x / (w * .34) < heights[y // 5 % 64] else tint(colour, .10)
        mid = h * (.5 + .3 * math.sin(x * .55 + seed) * math.exp(-((x - w * .62) / (w * .2)) ** 2) * (1 if x % 2 else -.6))
        if abs(y - mid) < 1.1: return tint(colour, 1)
        return tint(colour, .17 if (x % 7 == 0 or y % 7 == 0) else .08)
    return paint
def body_scan(x, y, w, h, r):
    u, v = (x + .5) / w * 2 - 1, (y + .5) / h
    inside = (u * u * 6 + (v - .14) ** 2 * 90 < 1) or (.25 < v < .58 and abs(u) < .34) or (.27 < v < .6 and .42 < abs(u) < .6) or (.58 <= v < .95 and .06 < abs(u) < .32)
    if y == int(h * .38): return WHITE
    return tint(CYAN, .85 if inside and (x + y) % 2 else .5 if inside else .16 if x % 6 == 0 or y % 6 == 0 else .07)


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
    m = GeoModel("tech_bench", size=512, kind="block", seed=11)
    m.bone("root", pivot=(8, 0, 8))
    b = lambda *a, **k: m.box("root", *a, **k)
    # Cabinet with drawers, vents and feet
    b((1, 1, 3), (15, 11, 15), metal(DARK), only={"east": vents(DARK), "west": vents(DARK)})
    for x in (1.2, 12.8):
        for z in (3.2, 12.8): b((x, 0, z), (x + 2, 1, z + 2), metal(EDGE))
    b((1.6, 7.6, 2.5), (8, 10.4, 3.1), drawer); b((1.6, 4.5, 2.5), (8, 7.3, 3.1), drawer); b((1.6, 1.4, 2.5), (8, 4.2, 3.1), drawer)
    b((8.7, 1.4, 2.6), (14.4, 7.4, 3.1), metal((50, 52, 72)), front=vents((50, 52, 72)))
    b((8.7, 7.8, 2.6), (14.4, 10.4, 3.1), hazard)
    for i, c in enumerate((CYAN, MAGENTA, YELLOW)): b((9.4 + i * 1.6, 5.9, 2.4), (10.2 + i * 1.6, 6.6, 2.7), flat(c), True)
    # Worktop
    b((0, 11, .6), (16, 12.6, 16), metal(STEEL)); b((0, 11.2, .3), (16, 12.3, .7), hazard)
    b((.6, 11.4, .2), (15.4, 11.7, .4), flat(CYAN), True)
    b((1.6, 12.6, 2), (10.4, 12.8, 10.6), cutting_mat, density=5)
    # Tool wall with a neon tube
    b((0, 12.6, 14.4), (16, 22, 15.6), metal(DARK), only={"north": pegboard})
    b((.8, 22.2, 14.2), (15.2, 22.9, 14.9), flat(MAGENTA), True); b((.2, 22, 14), (.9, 23.1, 15.2), metal(EDGE)); b((15.1, 22, 14), (15.8, 23.1, 15.2), metal(EDGE))
    b((1.2, 15, 13.9), (1.9, 20.6, 14.4), chrome); b((.8, 19.8, 13.8), (2.3, 21.2, 14.4), chrome)                     # spanner
    b((3.1, 17.4, 13.8), (3.8, 20.8, 14.4), flat(RED := (220, 50, 50))); b((3.3, 14.6, 14), (3.6, 17.4, 14.3), chrome)   # screwdrivers
    b((4.7, 17.4, 13.8), (5.4, 20.8, 14.4), flat(YELLOW)); b((4.9, 15, 14), (5.2, 17.4, 14.3), chrome)
    for i, c in enumerate((CYAN, MAGENTA, GOLD)): b((6.2, 15.2 + i * 1.9, 13.4), (7.9, 16.7 + i * 1.9, 14.4), flat(tint(c, .7)))   # cable reels
    # Clutter: circuit boards, a mug, a soldering iron
    for i in range(3): b((.7 + i * .25, 12.6 + i * .5, 11.6), (3.4 + i * .25, 13 + i * .5, 13.8), flat((20, 74, 62)) if i % 2 else metal((30, 40, 60)))
    b((13.4, 12.6, 1.6), (15, 14.4, 3.2), flat((190, 62, 50))); b((13.7, 14.3, 1.9), (14.7, 14.5, 2.9), flat((44, 24, 16))); b((15, 13, 2.1), (15.5, 14, 2.7), flat((160, 50, 42)))
    b((11.2, 12.6, 1.8), (12, 13.2, 4.6), metal(DARK)); b((11.45, 12.75, .9), (11.75, 13.05, 1.8), flat((255, 150, 60)), True)
    # Tilted monitor
    m.bone("monitor", "root", (12, 14, 12.6), [-8, 14, 0])
    m.box("monitor", (11.4, 12.6, 12.2), (12.6, 15, 13), metal(EDGE)); m.box("monitor", (8.8, 14.6, 12), (15.4, 20.4, 13), metal(DARK))
    m.box("monitor", (9.2, 15, 11.85), (15, 20, 12.1), flat(tint(CYAN, .1)), True, density=7, only={"north": waveform(CYAN, 3, True)})
    m.bone("scanline", "monitor"); m.box("scanline", (9.2, 15.1, 11.75), (15, 15.35, 11.9), flat(WHITE), True)
    # Hologram plate, with the item being made floating above it
    b((10.9, 12.6, 5.6), (15.1, 13.1, 9.8), metal(MID))
    m.bone("plate", "root", (13, 13.2, 7.7)); m.box("plate", (11.2, 13.15, 5.9), (14.8, 13.15, 9.5), hologram_ring, True, False, density=9, faces="up down")
    m.bone("holo_beam", "root", (13, 13.2, 7.7))
    beam = lambda x, y, w, h, r: CYAN + (int(140 * (y / h) ** 1.2 * (1 - abs(x / w * 2 - 1) * .8)),)
    m.box("holo_beam", (11.2, 13.2, 7.7), (14.8, 19, 7.7), beam, True, False, faces="north south"); m.box("holo_beam", (13, 13.2, 5.9), (13, 19, 9.5), beam, True, False, faces="east west")
    m.bone("holo_item", "root", (13, 14.6, 7.7))
    # Robot arm
    m.bone("arm_yaw", "root", (4.4, 13, 11.8)); m.box("arm_yaw", (2.6, 12.6, 10), (6.2, 13.8, 13.6), metal(MID)); m.box("arm_yaw", (3, 13.8, 10.4), (5.8, 14.3, 13.2), flat(YELLOW))
    m.box("arm_yaw", (3.2, 14.3, 11), (5.6, 16, 12.6), metal(EDGE))
    m.bone("arm_upper", "arm_yaw", (4.4, 15.3, 11.8)); m.box("arm_upper", (3.8, 14.8, 11.2), (5, 21.4, 12.4), metal((226, 178, 40)))
    m.box("arm_upper", (3.55, 16.2, 11.6), (3.85, 20.4, 12), flat(CYAN), True); m.box("arm_upper", (3.4, 20.4, 10.9), (5.4, 22.4, 12.7), metal(DARK))
    m.bone("arm_lower", "arm_upper", (4.4, 21.4, 11.8)); m.box("arm_lower", (3.9, 20.9, 5.6), (4.9, 21.9, 11), metal((226, 178, 40)))
    m.box("arm_lower", (4.2, 21.9, 6.4), (4.6, 22.3, 10.6), flat(DARK))
    m.bone("arm_head", "arm_lower", (4.4, 21.4, 5.6)); m.box("arm_head", (3.5, 20.4, 4.3), (5.3, 22.3, 6.1), metal(DARK))
    m.box("arm_head", (3.4, 21, 4.8), (5.4, 21.4, 5.6), flat(MAGENTA), True); m.box("arm_head", (4, 18.6, 4.8), (4.8, 20.4, 5.6), chrome)
    m.box("arm_head", (4.2, 17.8, 5), (4.6, 18.6, 5.4), flat((255, 190, 110)), True)
    m.bone("flash", "arm_head", (4.4, 17.6, 5.2))
    spark = lambda x, y, w, h, r: WHITE + (int(255 * max(0, 1 - math.hypot(x / w * 2 - 1 + 1 / w, y / h * 2 - 1 + 1 / h)) ** 1.6),)
    for f, a, c in (("north south", (2.6, 15.8, 5.2), (6.2, 19.4, 5.2)), ("east west", (4.4, 15.8, 3.4), (4.4, 19.4, 7)), ("up down", (2.6, 17.6, 3.4), (6.2, 17.6, 7))):
        m.box("flash", a, c, spark, True, False, density=6, faces=f)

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
    m = GeoModel("ripperdoc_chair", size=512, kind="block", seed=23)
    m.bone("root", pivot=(8, 0, 0)); b = lambda *a, **k: m.box("root", *a, **k)
    # Floor plate, pedestal and lift
    b((2, 0, -12), (14, .9, 11), metal(DARK)); b((1.8, .2, 10.8), (14.2, .8, 11.3), hazard); b((2.6, .95, -11), (13.4, 1, 10.4), vents((38, 40, 58)), faces="up")
    b((5, .9, -3.5), (11, 3.6, 5.5), metal(MID)); b((4.9, 2, -3.6), (11.1, 2.4, 5.6), flat(MAGENTA), True)
    b((6.6, 3.6, -1), (9.4, 5.8, 3), chrome); b((5.2, 3.6, 3.4), (6, 5.8, 4.2), chrome); b((10, 3.6, 3.4), (10.8, 5.8, 4.2), chrome)
    # Seat
    b((2.8, 5.8, -4), (13.2, 7.1, 9), metal(EDGE)); b((2.6, 6.1, -3.6), (13.4, 6.5, 8.6), flat(CYAN), True, faces="east west")
    b((3.4, 7.1, -3.6), (12.6, 8.9, 2.6), leather); b((3.4, 7.1, 2.8), (12.6, 8.9, 8.8), leather)
    b((2.3, 7, -3.6), (3.4, 9.7, 8.6), leather); b((12.6, 7, -3.6), (13.7, 9.7, 8.6), leather)
    # Leg rest
    m.bone("legrest", "root", (8, 7.6, 8.8), [16, 0, 0]); l = lambda *a, **k: m.box("legrest", *a, **k)
    l((3.8, 6, 8.8), (12.2, 7, 15.6), metal(DARK)); l((3.6, 7, 8.9), (12.4, 8.5, 12), leather); l((3.6, 7, 12.2), (12.4, 8.5, 15.2), leather)
    l((3.4, 6, 15.2), (12.6, 9.6, 16), metal(EDGE)); l((4, 8.9, 15), (12, 9.3, 15.3), flat(CYAN), True)
    # Back rest, head rest and neural halo
    m.bone("back", "root", (8, 8, -3.4), [-9, 0, 0]); k = lambda *a, **q: m.box("back", *a, **q)
    k((2.8, 7.6, -7), (13.2, 23, -5.4), metal(DARK)); k((3.4, 8.6, -5.4), (12.6, 13, -3.6), leather); k((3.4, 13.2, -5.4), (12.6, 17.8, -3.6), leather); k((3.8, 18, -5.4), (12.2, 22.4, -3.8), leather)
    k((2.4, 9, -5.6), (3.4, 17.4, -3), leather); k((12.6, 9, -5.6), (13.6, 17.4, -3), leather)
    for i in range(6): k((7, 9 + i * 2.2, -7.9), (9, 10.4 + i * 2.2, -7), metal(EDGE)); k((7.5, 9.4 + i * 2.2, -8.1), (8.5, 10 + i * 2.2, -7.8), flat(MAGENTA), True)
    k((7, 23, -6.6), (9, 24.4, -5.8), chrome); k((5, 23.6, -6.4), (11, 27.2, -4.6), leather)
    m.bone("halo", "back", (8, 26, -5)); h = lambda *a, **q: m.box("halo", *a, **q)
    h((3, 25.6, -7), (13, 26.8, -6.2), metal(EDGE)); h((3, 25.6, -6.2), (3.8, 26.8, -1), metal(EDGE)); h((12.2, 25.6, -6.2), (13, 26.8, -1), metal(EDGE))
    h((3.8, 26, -6.3), (12.2, 26.4, -6.05), flat(CYAN), True); h((3.75, 26, -6), (3.95, 26.4, -1.2), flat(CYAN), True); h((12.05, 26, -6), (12.25, 26.4, -1.2), flat(CYAN), True)
    for x in (3.1, 12.1): h((x, 25.3, -1.4), (x + .8, 27.1, -.6), flat(MAGENTA), True)
    # Arm rests with cuffs
    for x in (.4, 13.4):
        b((x + .5, 6.4, 0), (x + 1.7, 10.2, 1.6), metal(MID)); b((x, 10.2, -4), (x + 2.2, 11.1, 6.4), metal(EDGE)); b((x + .1, 11.1, -3.6), (x + 2.1, 11.8, 5.8), leather)
        b((x - .1, 11.7, 3), (x + 2.3, 12.6, 4.4), metal(DARK)); b((x - .15, 12, 3.4), (x + 2.35, 12.3, 4), flat(YELLOW), True)
    # Equipment column and boom
    b((12.4, 0, -15.6), (15.6, 1.4, -12.4), metal(EDGE)); b((13, 1.4, -15), (15, 29, -13), metal(DARK), only={"north": vents(DARK)}); b((12.85, 8, -14.4), (13.05, 27, -13.6), flat(CYAN), True)
    b((13.3, 4, -13.1), (13.9, 26, -12.5), flat((150, 30, 60))); b((14.2, 4, -13.1), (14.8, 26, -12.5), flat((30, 90, 130)))
    b((3.6, 28.6, -15.2), (15.4, 30.4, -12.8), metal(MID)); b((3.6, 29.2, -12.9), (12.8, 29.6, -12.6), hazard)
    b((7, 28.8, -12.8), (9, 30, -1), metal(MID)); b((7.7, 30, -12.8), (8.3, 30.5, -2), flat((40, 42, 60)))
    # Ring lamp
    m.bone("lamp", "root", (8, 28.8, -1)); p = lambda *a, **q: m.box("lamp", *a, **q)
    p((3.6, 27.6, -5), (12.4, 28.9, 3.4), metal(EDGE)); p((4.2, 27.4, -4.4), (11.8, 27.65, 2.8), flat((232, 250, 255)), True, faces="down north south east west"); p((6.6, 27.2, -2.2), (9.4, 27.5, .6), metal(DARK))
    # Two surgical arms
    for n, x, c in (("a", 4.6, MAGENTA), ("b", 11.4, CYAN)):
        m.bone(f"{n}_upper", "root", (x, 29, -8)); m.box(f"{n}_upper", (x - 1.1, 28, -9.1), (x + 1.1, 30.2, -6.9), metal(DARK)); m.box(f"{n}_upper", (x - .6, 21.6, -8.6), (x + .6, 28.4, -7.4), chrome)
        m.box(f"{n}_upper", (x - .75, 23, -8.2), (x + .75, 27, -7.8), flat(c), True)
        m.bone(f"{n}_lower", f"{n}_upper", (x, 21.6, -8)); m.box(f"{n}_lower", (x - .95, 20.7, -8.95), (x + .95, 22.5, -7.05), metal(EDGE)); m.box(f"{n}_lower", (x - .45, 15.6, -8.45), (x + .45, 21, -7.55), metal(STEEL))
        m.bone(f"{n}_tool", f"{n}_lower", (x, 15.6, -8)); m.box(f"{n}_tool", (x - .9, 14.6, -8.9), (x + .9, 16, -7.1), metal(DARK))
        if n == "a":
            for dx, dz in ((-.8, -.2), (.5, -.2), (-.15, -.9), (-.15, .5)): m.box("a_tool", (x + dx, 12.6, -8 + dz), (x + dx + .3, 14.6, -8 + dz + .4), chrome)
            m.box("a_tool", (x - .2, 13.2, -8.2), (x + .2, 14.6, -7.8), flat(MAGENTA), True)
        else:
            m.box("b_tool", (x - .55, 12.6, -8.55), (x + .55, 14.6, -7.45), flat(CYAN), True); m.box("b_tool", (x - .7, 12.4, -8.7), (x + .7, 12.7, -7.3), metal(EDGE)); m.box("b_tool", (x - .1, 10.8, -8.1), (x + .1, 12.4, -7.9), chrome)
    # Body monitor on a swing arm
    b((13.6, 18, -13), (14.4, 18.8, -5.4), metal(EDGE))
    m.bone("monitor", "root", (14, 18.4, -5.4), [0, 24, 0]); v = lambda *a, **q: m.box("monitor", *a, **q)
    v((13.7, 14.4, -5.8), (14.7, 23.4, .4), metal(DARK)); v((13.55, 14.8, -5.4), (14.85, 23, 0), flat(tint(CYAN, .1)), True, density=7, only={"east": body_scan, "west": body_scan})
    # Tray of tools and vials
    b((2, .9, -11), (2.8, 14, -10.2), chrome); b((.3, 14, -13.4), (4.5, 14.5, -7.8), chrome); b((.3, 14.5, -13.4), (4.5, 14.9, -13.1), metal(EDGE)); b((.3, 14.5, -8.1), (4.5, 14.9, -7.8), metal(EDGE))
    for i, c in enumerate((MAGENTA, CYAN, (120, 255, 120))): b((.8 + i * 1.1, 14.5, -12.6), (1.5 + i * 1.1, 16.2, -11.9), flat(c), True); b((.7 + i * 1.1, 16.2, -12.7), (1.6 + i * 1.1, 16.6, -11.8), metal(DARK))
    b((.9, 14.5, -11), (3.9, 14.75, -10.7), chrome); b((.9, 14.5, -10.2), (3.4, 14.75, -9.9), chrome); b((1.2, 14.5, -9.4), (2.6, 14.8, -8.5), flat((20, 74, 62)))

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
