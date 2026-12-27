"""The guns, the katana, their ammunition and their sounds. Every gun points towards low z, and stands upright."""
import json, math, os, random
import numpy as np
from make_assets import *
from make_machines import key, noise, highpass
from make_implants import GRAPHITE, STEEL
from make_arms import facing
from make_boxes import BakedModel

BLACK, GUN, SOFT = (36, 39, 51), (66, 72, 90), (98, 106, 127)           # dark parts, bodies, edges that catch the light
BRASS, RED = (214, 160, 78), (150, 34, 46)
AMBER, EMBER, TEAL, PALE = (255, 196, 104), (255, 112, 74), (84, 240, 222), (214, 236, 255)  # the thin light of each weapon


def stipple(base):
    """Rubber grip: fine crossed grooves inside a smooth border."""
    m = matte(base)
    def paint(x, y, w, h, r):
        c = m(x, y, w, h, r)
        if min(x, w - 1 - x) < 3 or min(y, h - 1 - y) < 3: return lift(c, 1.12)
        a, b = (x + y) % 6, (x - y) % 6; return tint(c, .70) if a == 0 or b == 0 else lift(c, 1.16) if a == 1 and b in (1, 5) else c
    return paint
def ribs(base, step=6, along="x"):
    """Cut grooves, for the places a hand pulls on."""
    m = metal(base)
    def paint(x, y, w, h, r): q = (x if along == "x" else y) % step; c = m(x, y, w, h, r); return tint(c, .42) if q < 2 else lift(c, 1.25) if q == 2 else c
    return paint
def bore(x, y, w, h, r):
    """Looking into a barrel."""
    d = math.hypot((x + .5) / w * 2 - 1, (y + .5) / h * 2 - 1); return (8, 9, 13) if d < .62 else lift(SOFT, 1.25 - .4 * d)
def reticle(light):
    """Drawn in the air inside the smart rifle's sight: a thin ring with four gaps, a dot, and two level bars."""
    def paint(x, y, w, h, r):
        u, v = (x + .5) / w * 2 - 1, (y + .5) / h * 2 - 1; d = math.hypot(u, v); px = 2 / w; soft = lambda q: max(0, min(1, q / px + .5)); a = abs((math.degrees(math.atan2(v, u)) + 45) % 90 - 45)
        k = max(soft(.035 - abs(d - .62)) * (a > 14), soft(.09 - d), .75 * soft(.03 - abs(abs(u) - .86)) * (abs(v) < .34) * (int((v + 1) * 14) % 2)); return light + (int(255 * k),)
    return paint


class Weapon(GeoModel):
    def __init__(self, name, seed): super().__init__(name, seed=seed); self.cut = lambda *a, **k: bevelled(self.box, *a, **k); self.rod = lambda *a, **k: rounded(self.box, *a, **k)
    def tube(self, bone, at, radius, z0, z1, paint, **o): self.rod(bone, at, radius, z0, z1, paint, axis="z", **o)
    def muzzle(self, bone, at, radius, z):
        """The dark hole at the end of a barrel."""
        self.box(bone, (at[0] - radius, at[1] - radius, z - .02), (at[0] + radius, at[1] + radius, z + .05), bore, faces="north", density=14)


def pistol():
    """A slim, heavy pistol: a long flat slide with cut grooves, a square rail with a light under the barrel, and a raked grip."""
    m = Weapon("pistol", 61); cut, rod, box, tube = m.cut, m.rod, m.box, m.tube; gun, dark, soft, lit = metal(GUN), metal(BLACK), metal(SOFT), flat(AMBER)
    m.bone("frame", None, (8, 8, 9))
    cut("frame", (7.02, 8.0, 2.4), (8.98, 9.3, 12.9), dark, .25, "z"); cut("frame", (7.1, 6.95, 2.2), (8.9, 8.1, 6.3), panelled(BLACK, 3), .35, "z")                       # frame, and the block under the barrel
    box("frame", (7.3, 7.3, 2.12), (8.7, 7.75, 2.24), lit, True); box("frame", (7.02, 7.44, 3.0), (8.98, 7.56, 5.4), lit, True)                                              # its light
    tube("frame", (8, 10.35), .46, .95, 5, soft, ends=False); m.muzzle("frame", (8, 10.35), .5, .95); tube("frame", (8, 10.35), .6, 1.0, 1.7, dark, ends=False)
    for a, b in (((7.55, 5.75, 6.5), (8.45, 6.05, 9.6)), ((7.55, 5.95, 6.3), (8.45, 8.1, 6.62))): cut("frame", a, b, dark, .1, "x")                                        # trigger guard
    cut("frame", (7.3, 8.9, 12.4), (8.7, 9.9, 13.8), dark, .3, "z")                                                                                                       # beaver tail over the hand
    m.bone("slide", "frame", (8, 10, 8))
    cut("slide", (6.92, 9.3, 1.6), (9.08, 11.5, 13.0), gun, .42, "z"); cut("slide", (7.35, 11.42, 1.9), (8.65, 11.74, 12.8), dark, .14, "z")
    for x, s in ((6.86, "west"), (9.02, "east")):
        box("slide", (x, 9.5, 10.3), (x + .12, 11.0, 12.6), ribs(GUN), faces=s + " up down"); box("slide", (x, 9.6, 2.2), (x + .12, 10.8, 3.6), ribs(GUN), faces=s + " up down")
        box("slide", (x + .02, 9.86, 4.2), (x + .1, 9.98, 9.7), lit, True)
    box("slide", (8.62, 10.55, 6.0), (9.12, 11.52, 8.7), metal((20, 22, 30))); box("slide", (8.66, 10.62, 6.2), (9.15, 11.3, 8.5), metal((120, 128, 148)))              # the opening that cases fly out of
    cut("slide", (7.7, 11.7, 2.2), (8.3, 12.2, 2.9), dark, .12, "x"); box("slide", (7.86, 12.0, 2.88), (8.14, 12.16, 2.94), lit, True, faces="south up")
    for x in (7.2, 8.35): cut("slide", (x, 11.7, 11.6), (x + .45, 12.25, 12.6), dark, .1, "x"); box("slide", (x + .12, 11.98, 12.58), (x + .33, 12.14, 12.64), lit, True, faces="south")
    m.bone("trigger", "frame", (8, 8, 8.3)); cut("trigger", (7.72, 6.3, 7.9), (8.28, 8.1, 8.3), soft, .1, "x")
    m.bone("grip", "frame", (8, 8.4, 11), [16, 0, 0])
    cut("grip", (7.0, 1.6, 9.7), (9.0, 8.6, 12.9), dark, .5, "y"); cut("grip", (6.86, 2.4, 10.1), (9.14, 7.7, 12.5), stipple((40, 43, 55)), .4, "y"); box("grip", (6.84, 7.86, 10.3), (9.16, 7.98, 12.2), lit, True)
    m.bone("magazine", "grip", (8, 5, 11.3))
    cut("magazine", (7.3, .9, 10.1), (8.7, 7.9, 12.5), metal((70, 76, 92)), .2, "y"); cut("magazine", (6.95, .55, 9.75), (9.05, 1.65, 12.95), gun, .3, "y"); box("magazine", (7.26, 2.2, 11.1), (8.74, 7.2, 11.4), lit, True); rod("magazine", (8, 8.2), .42, 9.9, 12.2, metal(BRASS), axis="z")
    third = {"rotation": [0, 0, 0], "translation": [0, 1.7, -1.4], "scale": [.6] * 3}
    m.save({"idle": {"loop": True, "animation_length": 1, "bones": {}}}, {"gui": {"rotation": facing(90, 0, 24), "translation": [-.7, -.2, 0], "scale": [1.05] * 3}, "ground": {"translation": [0, 2, 0], "scale": [.55] * 3}, "fixed": {"rotation": [0, 90, 0], "scale": [1.0] * 3},
            "thirdperson_righthand": third, "thirdperson_lefthand": third, "firstperson_righthand": third, "firstperson_lefthand": third})


def shotgun():
    """A short pump shotgun: two stacked tubes, a slotted shroud, a ribbed pump and an open stock, with spare shells on its side."""
    m = Weapon("shotgun", 62); cut, rod, box, tube = m.cut, m.rod, m.box, m.tube; gun, dark, soft, lit = metal(GUN), metal(BLACK), metal(SOFT), flat(EMBER)
    m.bone("body", None, (8, 8, 9))
    cut("body", (6.8, 8.0, 7.6), (9.2, 11.4, 15.8), gun, .5, "z"); box("body", (6.76, 8.7, 8.4), (9.24, 10.5, 15.0), panelled(GUN, 4), faces="east west"); cut("body", (7.3, 11.3, 7.0), (8.7, 11.85, 15.4), ribs(BLACK), .16, "z")
    tube("body", (8, 10.5), .78, -5.4, 8, dark, n=5); m.muzzle("body", (8, 10.5), .74, -5.42); tube("body", (8, 10.5), .98, -5.3, -3.9, gun, n=5); tube("body", (8, 8.75), .72, -3.4, 8, gun, n=5); tube("body", (8, 8.75), .82, -3.6, -2.9, soft, n=5)
    cut("body", (7.0, 10.95, -3.4), (9.0, 11.75, 7.4), vents(BLACK), .3, "z"); cut("body", (7.35, 8.4, -2.2), (8.65, 10.9, -1.5), dark, .2, "z")                             # shroud over the barrel, and the clamp that joins the tubes
    for x in (6.74, 9.16): box("body", (x, 9.02, 9.0), (x + .1, 9.16, 14.4), lit, True)
    box("body", (7.9, 11.7, -5.0), (8.1, 12.3, -4.5), lit, True)
    box("body", (9.0, 9.6, 9.4), (9.32, 11.1, 12.2), metal((20, 22, 30))); box("body", (9.02, 9.75, 9.6), (9.35, 10.95, 12.0), metal((126, 134, 154)))
    box("body", (7.35, 7.92, 8.6), (8.65, 8.06, 12.6), metal((16, 18, 24)), faces="down north south")                                                                     # the gap that shells go in through
    for a, b in (((7.55, 5.9, 11.6), (8.45, 6.2, 14.4)), ((7.55, 6.1, 11.4), (8.45, 8.1, 11.72))): cut("body", a, b, dark, .1, "x")
    for i in range(4):                                                                                                                                                  # spare shells on the left
        z = 9.3 + i * 1.5; rod("body", (6.45, z), .5, 8.7, 10.4, metal(RED)); rod("body", (6.45, z), .54, 8.3, 8.85, metal(BRASS))
    cut("body", (6.3, 9.1, 8.7), (6.85, 9.7, 14.5), dark, .1, "x")
    cut("body", (7.3, 9.6, 15.6), (8.7, 11.0, 21.6), dark, .4, "z"); cut("body", (7.15, 5.6, 21.2), (8.85, 11.3, 22.4), gun, .4, "x"); box("body", (7.3, 5.8, 22.38), (8.7, 11.0, 22.6), stipple(BLACK))        # open stock
    m.box("body", (7.5, 6.0, 18.4), (8.5, 7.0, 22.0), dark, turn=((8, 8, 18), [-20, 0, 0]))
    m.bone("trigger", "body", (8, 8, 13)); cut("trigger", (7.72, 6.4, 12.7), (8.28, 8.1, 13.1), soft, .1, "x")
    m.bone("grip", "body", (8, 8.4, 15), [22, 0, 0]); cut("grip", (7.05, 2.6, 13.7), (8.95, 8.8, 16.5), dark, .5, "y"); cut("grip", (6.92, 3.3, 14.1), (9.08, 8.0, 16.1), stipple((40, 43, 55)), .4, "y")
    m.bone("pump", "body", (8, 8.75, 3))
    cut("pump", (6.75, 7.5, .2), (9.25, 9.9, 6.0), gun, .7, "z"); cut("pump", (6.6, 7.35, .9), (9.4, 9.6, 5.3), ribs((44, 48, 61), 7), .75, "z"); box("pump", (6.68, 9.66, .6), (9.32, 9.78, 5.6), lit, True)
    m.bone("shell", "body", (8, 7.2, 10.4)); tube("shell", (8, 7.2), .62, 8.7, 11.4, metal(RED)); tube("shell", (8, 7.2), .68, 11.2, 12.2, metal(BRASS))
    third = {"rotation": [0, 0, 0], "translation": [0, .8, 1.6], "scale": [.72] * 3}
    m.save({"idle": {"loop": True, "animation_length": 1, "bones": {"shell": {"scale": [.001] * 3}}}}, {"gui": {"rotation": facing(90, 0, 38), "translation": [0, -.4, 0], "scale": [.68] * 3}, "ground": {"translation": [0, 2, 0], "scale": [.5] * 3}, "fixed": {"rotation": [0, 90, 0], "scale": [.8] * 3},
            "thirdperson_righthand": third, "thirdperson_lefthand": third, "firstperson_righthand": third, "firstperson_lefthand": third})


def smart_rifle():
    """A long thin rifle built around two rails with light between them, with a small screen on top and a sensor at the front."""
    m = Weapon("smart_rifle", 63); cut, rod, box, tube = m.cut, m.rod, m.box, m.tube; gun, dark, soft, lit = metal(GUN), metal(BLACK), metal(SOFT), flat(TEAL)
    m.bone("body", None, (8, 8, 9))
    cut("body", (6.85, 8.1, 3.6), (9.15, 11.3, 16.4), gun, .6, "z"); box("body", (6.8, 8.75, 5.0), (9.2, 10.6, 15.4), panelled(GUN, 5), faces="east west"); cut("body", (7.2, 7.5, 9.6), (8.8, 8.3, 15.4), dark, .3, "z")
    for x in (6.74, 9.16): box("body", (x, 9.62, 5.6), (x + .1, 9.72, 12.4), lit, True); box("body", (x - .02, 8.95, 13.2), (x + .12, 10.3, 14.8), vents(BLACK), faces="east west")
    cut("body", (7.0, 10.35, -7.4), (9.0, 11.35, 4.2), gun, .35, "z"); cut("body", (7.0, 8.35, -6.4), (9.0, 9.3, 4.2), gun, .35, "z")                                       # the two rails
    box("body", (7.62, 9.2, -7.0), (8.38, 10.45, 4.0), dark, faces="east west"); tube("body", (8, 9.82), .44, -6.9, 3.8, lit, n=3, glow=True, ends=False)                                       # and what glows between them
    for z in (-5.8, -2.9, 0, 2.7): cut("body", (7.25, 9.1, z), (8.75, 10.55, z + .5), dark, .15, "z")
    cut("body", (6.9, 9.1, -8.0), (9.1, 11.5, -6.9), dark, .5, "z"); m.muzzle("body", (8, 9.85), .62, -8.02)
    cut("body", (7.3, 6.9, -5.6), (8.7, 8.45, -2.6), dark, .4, "z"); box("body", (7.65, 7.3, -5.68), (8.35, 8.0, -5.56), lit, True)                                        # the sensor
    cut("body", (7.35, 11.2, 4.4), (8.65, 11.7, 14.6), ribs(BLACK), .14, "z")
    for z in (7.4, 11.4): cut("body", (7.55, 11.6, z), (8.45, 12.4, z + .7), dark, .15, "z")
    cut("body", (7.1, 12.0, 7.2), (8.9, 12.35, 11.8), dark, .12, "z")                                                                                                  # an open sight: a frame you look through
    for x in (6.72, 8.98): cut("body", (x, 12.0, 8.6), (x + .3, 14.3, 10.6), dark, .1, "y")
    cut("body", (6.72, 14.15, 8.4), (9.28, 14.42, 10.8), dark, .1, "x"); box("body", (7.9, 14.4, 8.8), (8.1, 14.46, 10.4), lit, True)
    box("body", (7.05, 12.3, 9.4), (8.95, 14.2, 9.4), reticle(TEAL), True, False, faces="south", density=26)
    for a, b in (((7.55, 5.6, 9.9), (8.45, 5.9, 12.9)), ((7.55, 5.8, 9.7), (8.45, 7.7, 10.02))): cut("body", a, b, dark, .1, "x")
    cut("body", (7.35, 9.5, 16.2), (8.65, 10.9, 20.8), dark, .4, "z"); cut("body", (7.1, 5.4, 20.4), (8.9, 11.2, 21.9), gun, .5, "x"); box("body", (7.3, 5.7, 21.86), (8.7, 10.9, 22.1), stipple(BLACK)); m.box("body", (7.55, 6.6, 18.0), (8.45, 7.5, 21.0), dark, turn=((8, 8, 18), [-14, 0, 0]))
    box("body", (7.06, 8.2, 20.9), (8.94, 8.32, 21.5), lit, True)
    m.bone("trigger", "body", (8, 7.6, 11.4)); cut("trigger", (7.72, 6.1, 11.0), (8.28, 7.7, 11.4), soft, .1, "x")
    m.bone("grip", "body", (8, 8, 13.6), [18, 0, 0]); cut("grip", (7.05, 2.2, 12.3), (8.95, 8.2, 15.2), dark, .5, "y"); cut("grip", (6.92, 2.9, 12.7), (9.08, 7.4, 14.8), stipple((40, 43, 55)), .4, "y")
    m.bone("magazine", "body", (8, 8, 7), [-8, 0, 0])
    cut("magazine", (7.1, 2.4, 5.4), (8.9, 9.0, 8.8), panelled((62, 68, 84), 4), .35, "y"); cut("magazine", (6.95, 1.9, 5.2), (9.05, 2.8, 9.0), dark, .4, "y")
    for x in (7.02, 8.88): box("magazine", (x, 3.3, 6.95), (x + .1, 7.4, 7.2), lit, True)
    m.bone("bolt", "body", (9, 10.8, 9)); cut("bolt", (9.0, 10.55, 8.6), (9.95, 11.05, 9.3), soft, .15, "x"); box("bolt", (9.06, 10.5, 6.4), (9.26, 11.1, 9.4), metal((126, 134, 154)))
    m.bone("fins", "body", (8, 10.8, 1))
    for x in (6.75, 9.1): cut("fins", (x, 9.5, -1.8), (x + .15, 11.0, 2.2), dark, .05, "x"); box("fins", (x + (.13 if x > 8 else -.03), 10.1, -1.4), (x + (.18 if x > 8 else .02), 10.22, 1.8), lit, True)
    third = {"rotation": [0, 0, 0], "translation": [0, .8, .9], "scale": [.72] * 3}
    m.save({"idle": {"loop": True, "animation_length": 1, "bones": {}}}, {"gui": {"rotation": facing(90, 0, 38), "translation": [0, -.5, 0], "scale": [.64] * 3}, "ground": {"translation": [0, 2, 0], "scale": [.5] * 3}, "fixed": {"rotation": [0, 90, 0], "scale": [.76] * 3},
            "thirdperson_righthand": third, "thirdperson_lefthand": third, "firstperson_righthand": third, "firstperson_lefthand": third})


HILT, GUARD, TIP = -2.4, 5.2, 27.5                      # heights along the katana: end of the grip, the guard, and the point
def bend(y): u = max(0, (y - GUARD) / (TIP - GUARD)); return 1.9 * u ** 2                 # the blade curves back a little, more and more towards its point
def katana():
    """A long thin sword. The steel is dark at its back and bright along its edge, with the wavy line of a tempered blade between them."""
    m = Weapon("katana", 64); cut, rod, box = m.cut, m.rod, m.box; dark, gun, lit = metal(BLACK), metal((74, 80, 97)), flat(PALE)
    def wrap(x, y, w, h, r):
        """A cord crossing over itself, leaving small diamonds."""
        u, v = (x + .5) / w * 2 - 1, (y % 11) / 11 * 2 - 1; d = abs(u) + abs(v); return lift((112, 26, 40), 1.1 - .3 * abs(u)) if d < .58 else tint((24, 26, 35), .7) if d < .74 else lift((40, 43, 55), 1.15 - .35 * abs(u) + .12 * (y % 11 == 0))
    m.bone("hilt", None, (8, 2, 8))
    cut("hilt", (7.42, HILT + .5, 7.05), (8.58, GUARD - .5, 8.95), metal((26, 28, 37)), .4); box("hilt", (7.36, HILT + .7, 7.4), (8.64, GUARD - .7, 8.6), wrap, faces="east west", density=10); box("hilt", (7.6, HILT + .7, 6.98), (8.4, GUARD - .7, 9.02), wrap, faces="north south", density=10)
    cut("hilt", (7.34, HILT - .1, 6.95), (8.66, HILT + .75, 9.05), gun, .42); box("hilt", (7.3, HILT + .3, 7.7), (8.7, HILT + .42, 8.3), lit, True); cut("hilt", (7.34, GUARD - .9, 6.95), (8.66, GUARD - .1, 9.05), gun, .42)
    for i in range(4): box("hilt", (7.55, GUARD - .12, 6.05), (8.45, GUARD + .3, 9.95), gun, turn=((8, GUARD, 8), [0, i * 45, 0])) if i % 2 == 0 else None
    rod("hilt", (8, 8), 1.95, GUARD - .1, GUARD + .26, gun, n=6); rod("hilt", (8, 8), 1.7, GUARD - .16, GUARD + .32, dark, n=6); rod("hilt", (8, 8), 1.98, GUARD + .04, GUARD + .1, lit, n=6, glow=True, ends=False)                        # the round guard, with a hair of light in its rim
    m.bone("blade", "hilt", (8, GUARD, 8)); cut("blade", (7.66, GUARD + .3, 7.2), (8.34, GUARD + 1.35, 8.75), metal(BRASS), .14)
    n = 26; lo = GUARD + 1.2
    def steel(i):
        def paint(x, y, w, h, r, flip=False):
            u = (x + .5) / w; at = i + 1 - (y + .5) / h; edge = .34 + .05 * math.sin(at * 2.1) + .03 * math.sin(at * 5.3)
            bright, back = lift((206, 214, 228), 1.02 + .2 * band(u, .02, .06)), lift((92, 99, 118), .8 + .55 * band(u, .62, .08) - .3 * band(u, .78, .05)); return blend(blend(bright, back, (u - edge) * w / 2 + .5), (240, 246, 253), band(u, edge, .05) * .8)
        return paint
    for i in range(n):
        a, b = lo + (TIP - lo) * i / n, lo + (TIP - lo) * (i + 1) / n; late = max(0, (i + .5) / n - .9) / .1; wide = 1.42 - .34 * (i + .5) / n; za, zb = 8 + bend(a), 8 + bend(b); mid = (8, (a + b) / 2, (za + zb) / 2)
        lean = math.degrees(math.atan2(zb - za, b - a)); long = math.hypot(b - a, zb - za) / 2 + .04; front, back = -wide / 2 * (1 - 1.55 * late ** 1.5), wide / 2                                                            # near the point the edge sweeps back to the spine
        east = lambda x, y, w, h, r, p=steel(i): p(w - 1 - x, y, w, h, r)                                                                                    # both sides show the same steel, with the edge at the front
        t = .13 * (1 - .35 * i / n); m.box("blade", (8 - t, mid[1] - long, mid[2] + front), (8 + t, mid[1] + long, mid[2] + back), gun, only={"west": steel(i), "east": east, "north": flat((238, 244, 252))}, turn=(mid, [-lean, 0, 0]), density=10)
        if i < n - 3: m.box("blade", (8 - t - .02, mid[1] - long, mid[2] + wide * .20), (8 + t + .02, mid[1] + long, mid[2] + wide * .25), lit, True, turn=(mid, [-lean, 0, 0]), faces="east west")                                    # a single thin line of light in its groove
    third = {"rotation": [-62, 0, 0], "translation": [0, 3.1, 0], "scale": [.82] * 3}
    m.save({"idle": {"loop": True, "animation_length": 1, "bones": {}}}, {"gui": {"rotation": facing(90, 0, 45), "translation": [-3.0, -3.1, 0], "scale": [.68] * 3}, "ground": {"translation": [0, 2, 0], "scale": [.5] * 3}, "fixed": {"rotation": facing(90, 0, 45), "translation": [-3.2, -3.2, 0], "scale": [.74] * 3},
            "thirdperson_righthand": third, "thirdperson_lefthand": third, "firstperson_righthand": third, "firstperson_lefthand": third})


def casing():
    """What flies out of a gun: a brass case, a red shell and a smart round's clip."""
    m = Weapon("casing", 65)
    m.bone("pistol", None, (8, 8, 8)); m.tube("pistol", (8, 8), .42, 7.2, 8.8, metal(BRASS), n=3)
    m.bone("shotgun", None, (8, 8, 8)); m.tube("shotgun", (8, 8), .6, 6.8, 8.6, metal(RED), n=3); m.tube("shotgun", (8, 8), .66, 8.5, 9.3, metal(BRASS), n=3)
    m.bone("smart_rifle", None, (8, 8, 8)); m.tube("smart_rifle", (8, 8), .3, 7.0, 9.0, metal(SOFT), n=3)
    m.pack(); dump(m.shape(), "geckolib/models/item/casing.geo.json"); m.pictures("item", "casing")


def flashes():
    """The burst of light at a muzzle: a white hot middle, ragged tongues around it, and a coloured edge. Two shapes for every gun."""
    n = 96; yy, xx = np.mgrid[0:n, 0:n]; u, v = (xx + .5) / n * 2 - 1, (yy + .5) / n * 2 - 1; d, a = np.hypot(u, v), np.arctan2(v, u)
    for name, light, tongues in (("pistol", (255, 190, 84), 5), ("shotgun", (255, 146, 58), 8), ("smart_rifle", (70, 240, 222), 4), ("smg", (255, 120, 190), 5), ("revolver", (255, 160, 70), 7), ("sniper", (205, 228, 255), 6)):
        for k in range(2):
            rnd = np.random.default_rng(len(name) * 7 + k); reach = np.full((n, n), .26)
            for i in range(tongues):
                at = (i + rnd.uniform(-.25, .25)) * 2 * np.pi / tongues + k * .5; off = np.abs((a - at + np.pi) % (2 * np.pi) - np.pi); reach = np.maximum(reach, .24 + rnd.uniform(.42, .72) * np.exp(-(off / rnd.uniform(.10, .17)) ** 1.3))
            hot = np.clip((reach - d) / (reach * .55), 0, 1); alpha = np.clip((reach - d) / (reach * .30), 0, 1) ** 1.2; mix = hot[..., None] ** .8; rgb = np.array(light) * (1 - mix) + np.array((255, 252, 240)) * mix; img = np.dstack([rgb, alpha * 255]).astype("uint8")
            Image.fromarray(img).save(f"{ROOT}/textures/entity/flash_{name}_{k}.png"); dump({"texture": {"blur": True, "clamp": True}}, f"textures/entity/flash_{name}_{k}.png.mcmeta")


def ammunition():
    for name, spots in (("pistol_rounds", ((5.0, 9.6), (8.2, 7.2), (11.2, 9.9))), ("shotgun_shells", ((5.0, 9.4), (10.6, 8.4))), ("smart_rounds", ((4.6, 9.4), (8.0, 7.4), (11.4, 9.4))), ("heavy_rounds", ((5.4, 9.6), (10.2, 8.0)))):
        m = BakedModel(name, seed=71, density=6)
        for i, (x, z) in enumerate(spots):
            if name == "pistol_rounds": m.rod((x, z), 1.35, 1.6, 2.1, metal(BRASS), n=5); m.rod((x, z), 1.15, 2.1, 2.5, metal(tint(BRASS, .6)), n=5); m.rod((x, z), 1.3, 2.5, 9.2, metal(BRASS), n=5); m.rod((x, z), 1.12, 9.2, 11.0, metal((206, 128, 84)), n=5); m.rod((x, z), .78, 11.0, 12.3, metal((216, 140, 96)), n=5)
            elif name == "shotgun_shells": m.rod((x, z), 2.35, 1.4, 1.9, metal(BRASS), n=6); m.rod((x, z), 2.15, 1.9, 4.8, metal(BRASS), n=6); m.rod((x, z), 2.05, 4.8, 12.4, metal(RED), n=6); m.rod((x, z), 1.7, 12.35, 12.6, metal(tint(RED, .6)), n=6); m.rod((x, z), 2.08, 6.6, 6.9, flat(EMBER), n=6, glow=12)
            elif name == "heavy_rounds": m.rod((x, z), 1.9, 1.2, 1.8, metal(BRASS), n=6); m.rod((x, z), 1.6, 1.8, 2.3, metal(tint(BRASS, .6)), n=6); m.rod((x, z), 1.85, 2.3, 9.4, metal(BRASS), n=6); m.rod((x, z), 1.4, 9.4, 10.4, metal(BRASS), n=6); m.rod((x, z), 1.3, 10.4, 12.6, metal(SOFT), n=6); m.rod((x, z), .8, 12.6, 14.2, metal(SOFT), n=6); m.rod((x, z), 1.88, 3.4, 3.8, flat(EMBER), n=6, glow=12)
            else:
                m.rod((x, z), 1.2, 1.6, 7.0, metal(GUN), n=5); m.rod((x, z), 1.0, 7.0, 7.5, flat(TEAL), n=5, glow=15); m.rod((x, z), 1.12, 7.5, 10.4, metal(SOFT), n=5); m.rod((x, z), .72, 10.4, 12.0, metal(SOFT), n=5); m.rod((x, z), .34, 12.0, 12.9, flat(TEAL), n=3, glow=15)
                for a in (0, 90): m.box((x - 1.7, 1.8, z - .12), (x + 1.7, 4.2, z + .12), metal(BLACK), turn=((x, 3, z), (0, a + 20, 0)))
        m.save(gui=(26, 28, 0), scale=1.12, lift=.7)


# ---- Sounds ----------------------------------------------------------------------------------------------------------
def T(s): return np.arange(int(SR * s)) / SR
def after(q, at, k): return (q >= at) * np.exp(-np.maximum(0, q - at) * k)
def low(x, f):
    """Keeps only the deep part of a sound."""
    a = 1 - math.exp(-2 * math.pi * f / SR); out = np.empty_like(x); v = 0.0
    for i in range(len(x)): v += a * (x[i] - v); out[i] = v
    return out
def room(x, taps, dull=2400):
    """The echo of a street: a few late, duller copies."""
    out = x.copy(); wet = low(x, dull)
    for d, g in taps: k = int(SR * d); out[k:] += g * wet[:-k]
    return out
def clicks(q, seed, *hits):
    """Small metal parts knocking together: (time, pitch, loudness)."""
    x = np.zeros(len(q)); n = highpass(noise(len(q), seed))
    for at, f, g in hits: e = after(q, at, 85); x += g * (.8 * after(q, at, 160) * n + e * np.sin(2 * np.pi * f * q) * .6 + after(q, at, 60) * np.sin(2 * np.pi * f * 1.47 * q) * .35 + after(q, at, 120) * np.sin(2 * np.pi * f * .31 * q) * .5)
    return x
def shot(seconds, seed, body, crack, tail, deep):
    """A gunshot: a crack, a thump that falls in pitch, and the air rushing back."""
    q = T(seconds); n = len(q); air = noise(n, seed); x = crack * highpass(air) * np.exp(-q * 95) + 1.2 * body * low(air, 1500) * np.exp(-q * 26) * 3 + deep * np.exp(-q * 15) * tone(44 + 210 * np.exp(-q * 34)); x += tail * low(noise(n, seed + 1), 900) * np.exp(-q * 7) * 3
    return q, np.tanh(2.4 * x)
def sounds():
    q, x = shot(.75, 81, .9, 1.0, .20, .9); x += .35 * clicks(q, 82, (.05, 2600, 1), (.075, 1900, .8)); save_sound("weapon/pistol_fire", room(x, ((.083, .20), (.171, .10))), .86)
    q, x = shot(1.2, 83, 1.3, .9, .5, 1.5); x = np.tanh(1.3 * x + .5 * np.exp(-q * 9) * tone(36 + 70 * np.exp(-q * 12))); save_sound("weapon/shotgun_fire", room(x, ((.097, .28), (.211, .16), (.34, .08)), 1500), .95)
    q, x = shot(.42, 85, .45, .6, .10, .55); x += .55 * np.exp(-q * 17) * tone(420 + 2600 * np.exp(-q * 30)) + .3 * after(q, .02, 14) * sweep_noise(len(q), 5200, 700, .5, 86); save_sound("weapon/smart_fire", room(x, ((.071, .14),)), .72)
    q = T(.16); save_sound("weapon/dry", clicks(q, 87, (.0, 1900, 1), (.035, 1300, .5)), .55)
    q = T(.34); n = len(q); save_sound("weapon/mag_out", clicks(q, 88, (.0, 1500, .9), (.17, 700, .5)) + .4 * highpass(noise(n, 89)) * np.exp(-((q - .09) / .045) ** 2), .55)
    q = T(.34); n = len(q); save_sound("weapon/mag_in", clicks(q, 90, (.10, 900, 1), (.125, 1700, .8)) + .35 * highpass(noise(n, 91)) * np.exp(-((q - .05) / .03) ** 2) + .8 * after(q, .10, 40) * np.sin(2 * np.pi * 150 * q), .7)
    q = T(.36); n = len(q); save_sound("weapon/rack", clicks(q, 92, (.01, 1500, .7), (.09, 1100, .7), (.17, 2100, 1), (.195, 1300, .8)) + .4 * highpass(noise(n, 93)) * (np.exp(-((q - .05) / .03) ** 2) + np.exp(-((q - .14) / .02) ** 2)), .68)
    q = T(.26); n = len(q); save_sound("weapon/shell_in", clicks(q, 94, (.02, 760, .7), (.10, 1350, 1)) + .3 * highpass(noise(n, 95)) * np.exp(-((q - .06) / .03) ** 2) + .5 * after(q, .1, 50) * np.sin(2 * np.pi * 190 * q), .6)
    q = T(.46); n = len(q); save_sound("weapon/pump", clicks(q, 96, (.02, 620, .9), (.10, 900, .9), (.24, 700, 1), (.265, 1250, .9)) + .5 * highpass(noise(n, 97)) * (np.exp(-((q - .06) / .035) ** 2) + np.exp(-((q - .19) / .035) ** 2)) + .7 * after(q, .24, 38) * np.sin(2 * np.pi * 130 * q), .78)
    q = T(.28); x = sum(after(q, at, 24) * np.sin(2 * np.pi * f * q) * g for at, f, g in ((0, 1480, .6), (.06, 1480, .5), (.12, 2217, .9))); save_sound("weapon/smart_lock", x, .5)
    q = T(.2); n = len(q); save_sound("weapon/bullet_hit", highpass(noise(n, 98)) * np.exp(-q * 70) + .8 * low(noise(n, 99), 1200) * np.exp(-q * 40) * 3, .6)
    q = T(.5); n = len(q); f = 3300 * np.exp(-q * 2.6) + 90 * np.sin(q * 160); save_sound("weapon/ricochet", .8 * np.exp(-q * 8) * tone(f) + .3 * np.exp(-q * 9) * tone(f * 1.52) + .6 * highpass(noise(n, 100)) * np.exp(-q * 80), .55)
    q = T(.1); save_sound("weapon/hit", np.exp(-q * 70) * np.sin(2 * np.pi * 1250 * q) + .5 * np.exp(-q * 90) * np.sin(2 * np.pi * 2100 * q), .5)
    q = T(.3); save_sound("weapon/headshot", np.exp(-q * 22) * (np.sin(2 * np.pi * 1760 * q) + .7 * np.sin(2 * np.pi * 2637 * q) + .4 * np.sin(2 * np.pi * 4186 * q)), .6)
    ring = lambda q, at, k, *fs: sum(after(q, at, k * (1 + i * .35)) * np.sin(2 * np.pi * f * q + i) / (1 + i * .5) for i, f in enumerate(fs))
    q = T(.4); n = len(q); save_sound("weapon/katana_swing", .9 * sweep_noise(n, 900, 6400, .45, 101) * np.exp(-((q - .10) / .055) ** 2) + .10 * ring(q, .08, 14, 3900, 5870), .6)
    q = T(.5); n = len(q); save_sound("weapon/katana_cut", .8 * highpass(noise(n, 102)) * np.exp(-((q - .03) / .02) ** 2) + .8 * low(noise(n, 103), 900) * after(q, .03, 30) * 3 + .28 * ring(q, .03, 11, 3140, 4710, 6920), .7)
    q = T(.6); n = len(q); save_sound("weapon/katana_block", .8 * highpass(noise(n, 104)) * np.exp(-q * 90) + .6 * ring(q, 0, 13, 1480, 2330, 3710, 5120) + .6 * np.exp(-q * 40) * np.sin(2 * np.pi * 170 * q), .7)
    q = T(.9); n = len(q); save_sound("weapon/katana_deflect", .9 * highpass(noise(n, 105)) * np.exp(-q * 110) + .7 * ring(q, 0, 6.5, 2790, 4180, 5630, 7450) + .3 * np.exp(-q * 11) * tone(5200 * np.exp(-q * 1.8)), .72)
    q = T(.7); n = len(q); u = np.minimum(1, q / .3); save_sound("weapon/katana_draw", .5 * highpass(noise(n, 106)) * np.sin(np.pi * u) ** 2 * (q < .3) + .3 * np.sin(np.pi * u) * (q < .3) * tone(1900 + 2600 * u) + .45 * ring(q, .27, 7, 3620, 5410, 7230), .55)


def fit(name, turn, size=15.4):
    """Turns a weapon for its picture in a slot, and sizes and moves it so it fills the slot."""
    import sys; sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "checks")); import preview
    file = f"{ROOT}/models/item/{name}.json"; data = json.load(open(file)); r = preview.seen(*turn); hidden = {"shotgun": 12}.get(name, 0); quads = preview.quads(name)[0]; quads = quads[:-hidden] if hidden else quads
    p = np.array([r @ q for corners, *_ in quads for q in (*corners, corners[1] + corners[2] - corners[0])])[:, :2]; lo, hi = p.min(0), p.max(0); k = min(1.1, size / max(hi - lo)); move = -(lo + hi) / 2 * k
    for place, grow in (("gui", 1), ("fixed", 1)): data["display"][place] = {"rotation": turn, "translation": [round(float(v), 2) for v in move] + [0], "scale": [round(k * grow, 3)] * 3}
    json.dump(data, open(file, "w"), indent=1)


def main():
    import os; os.makedirs(f"{ROOT}/sounds/weapon", exist_ok=True)
    pistol(); shotgun(); smart_rifle(); katana(); casing(); flashes(); ammunition(); sounds()
    for n, turn in (("pistol", facing(90, 0, 24)), ("shotgun", facing(90, 0, 38)), ("smart_rifle", facing(90, 0, 38)), ("katana", facing(-90, 0, -45))): fit(n, turn)
    for n in ("pistol", "shotgun", "smart_rifle", "katana"): dump({"model": {"type": "minecraft:special", "base": f"chromeneon:item/{n}", "model": {"type": "geckolib:geckolib"}}}, f"items/{n}.json")


if __name__ == "__main__": main()
