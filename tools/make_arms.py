"""Implants for arms and legs. Each design is built twice: as an item, and as a part of a player's body."""
import math, random
import numpy as np
from PIL import Image
from make_assets import *
from make_machines import key, path, noise, highpass, chime
from make_implants import TIERS, GRAPHITE, STEEL, plated, hands

CORE = (30, 33, 46)


class BodyModel(GeoModel):
    """A part worn on the right arm or leg. y is 20 at the shoulder or hip and goes down from there; the outside is at high x."""
    def __init__(self, name, seed): super().__init__(name, seed=seed, kind="body"); self.floor = 20
    def save(self, texture): self.pack(); dump(self.shape(), f"geckolib/models/body/{self.name}.geo.json"); self.pictures("body", texture)


def placed(m, dx, dy, k=1):
    """Lets one design be put anywhere: shifts every part, and optionally scales it around the middle."""
    at = lambda p: tuple(8 + (v + d - 8) * k for v, d in zip(p, (dx, dy, 0)))
    def box(bone, a, b, paint, glow=False, **o):
        if "turn" in o: o["turn"] = (at(o["turn"][0]), o["turn"][1])
        m.box(bone, at(a), at(b), paint, glow, **o)
    return box, (lambda name, parent=None, pivot=(8, 8, 8): m.bone(name, parent, at(pivot)))
def fibre(x, y, w, h, r):
    """Dark artificial muscle: smooth strands side by side, held by thin bands."""
    k = .72 + .95 * abs(math.sin(math.pi * (x + .5) / 6)) ** 1.6 * (.8 + .2 * math.sin(y * .12)); d = y % 22; return tint(CORE, .5) if d == 0 else lift(CORE, 1.9) if d == 1 else lift(CORE, k)
def tools(m, bone_box):
    """Short names for the shapes every implant is built from."""
    return (lambda *a, **k: bevelled(bone_box, *a, **k)), (lambda *a, **k: rounded(bone_box, *a, **k))


def gorilla(m, tier, dx=0, dy=0, k=1):
    """A heavy arm: a round shoulder, pistons, a gauntlet that slides like a ram, and a graphite fist with lit knuckles."""
    base, light, trim = TIERS[tier]; b, bone = placed(m, dx, dy, k); cut, rod = tools(m, b); armour, lit, steel, dark, plate = plated(base, trim), flat(light), polished(STEEL), metal(GRAPHITE), metal(base)
    bone("arm", None, (9, 20, 8)); b("arm", (6.7, 14.6, 5.7), (11.3, 22.28, 10.3), fibre); b("arm", (6.72, 9.72, 5.72), (11.28, 14.7, 10.28), dark)
    cut("arm", (6.9, 18.7, 5.0), (12.3, 22.9, 11.0), armour, .7); cut("arm", (8.0, 22.8, 5.9), (11.9, 23.65, 10.1), plate, .6, edge=plate); cut("arm", (12.1, 19.5, 6.2), (12.75, 22.3, 9.8), dark, .4, "x"); b("arm", (12.7, 20.6, 6.9), (12.86, 21.0, 9.1), lit, True)
    for z in (4.86, 10.98): b("arm", (8.3, 19.5, z), (10.9, 19.8, z + .16), lit, True)
    for z in (5.35, 10.65): rod("arm", (9.0, z), .56, 17.0, 18.9, dark); rod("arm", (9.0, z), .32, 14.2, 17.1, steel, n=3, ends=False)                                         # pistons in front and behind
    cut("arm", (11.2, 15.5, 6.9), (12.0, 18.8, 9.1), vents(GRAPHITE), .3, "x", only={"east": vents(GRAPHITE)}); cut("arm", (6.55, 14.9, 5.45), (11.65, 16.1, 10.55), dark, .5); b("arm", (6.5, 15.4, 5.4), (11.7, 15.6, 10.6), flat(trim))
    bone("ram", "arm", (9, 13, 8))                                                                                                                                    # the gauntlet that shoots forward in a punch
    cut("ram", (6.4, 11.2, 4.8), (12.4, 15.2, 11.2), armour, .8); cut("ram", (6.32, 14.3, 4.72), (12.48, 14.62, 11.28), lit, .8, glow=True, edge=lit); cut("ram", (12.3, 11.7, 5.8), (13.05, 14.1, 10.2), dark, .45, "x"); b("ram", (13.0, 12.75, 6.7), (13.16, 13.1, 9.3), lit, True)
    for z in (5.7, 8.9): cut("ram", (7.3, 15.1, z), (9.7, 16.2, z + 1.4), vents(tint(base, .8)), .3)
    bone("fist", "arm", (9, 11, 8)); cut("fist", (6.6, 8.9, 5.2), (11.9, 11.6, 10.8), dark, .5); cut("fist", (11.7, 9.3, 5.9), (12.2, 11.2, 10.1), plate, .3, "x")
    for i in range(4): z = 5.2 + i * 1.42; cut("fist", (7.0, 7.7, z), (11.7, 9.2, z + 1.34), metal(tint(base, .92)), .3, "x", edge=metal(tint(base, .92))); b("fist", (8.2, 7.6, z + .4), (11.0, 7.75, z + .94), steel); b("fist", (11.66, 8.1, z + .42), (11.82, 8.5, z + .92), lit, True)
    cut("fist", (6.1, 8.8, 5.0), (7.1, 11.0, 7.0), metal(tint(base, .85)), .3)


def edged(steel):
    """Blade steel: dark along the middle, with a bright ground edge on both sides. The same at every height, so it runs on over many pieces."""
    def paint(x, y, w, h, r): u = abs((x + .5) / w * 2 - 1); return lift(steel, .58 + .34 * u + .62 * band(u, .93, .09) - .22 * band(u, 0, .16))
    return paint


BLADE = dict(hinge=12.9, joint=5.6, tip=-4.6, end=-9.6)                 # heights of the hinge, the fold, the end of the tip, and the end of the part that slides out
def mantis(m, tier, dx=0, dy=0, k=1, item=False):
    """A slim frame of dark steel around the forearm, with a long thin blade folded along it. Tiers only show in a few fine lines.
    The blade has three parts: a spar on a hinge, a curved tip that folds back along it, and a point that slides out of the tip."""
    base, light, trim = TIERS[tier]; b, bone = placed(m, dx, dy, k); cut, rod = tools(m, b); lit, dark, gun, tint_metal = flat(light), metal((36, 39, 51)), metal((70, 76, 93)), metal(blend(base, (112, 118, 134), .30)); steel = edged(blend((164, 172, 190), base, .10)); fine, stout = (.3, 1.7) if item else (.11, 1)   # icons need a wider line to show it at all
    half = 1.62 if item else 2.38; x0, x1, z0, z1 = 9 - half, 9 + half, 8 - half, 8 + half; H, J, T, E = BLADE["hinge"], BLADE["joint"], BLADE["tip"], BLADE["end"]
    bone("arm", None, (9, 20, 8))
    if item: rod("arm", (9, 8), 1.32, 10.9, 19.3, fibre, ends=False); rod("arm", (9, 8), 1.5, 19.1, 19.7, gun); rod("arm", (9, 8), 1.46, 10.6, 11.2, dark)
    for y, tall in ((11.7, .62), (14.75, .34), (17.75, .62)): cut("arm", (x0, y, z0), (x1, y + tall, z1), gun if tall > .5 else dark, .62)                               # three thin bands hold the frame
    cut("arm", (x0 - .04, 18.0, z0 - .04), (x1 + .04, 18.12, z1 + .04), tint_metal, .62, edge=tint_metal)
    cut("arm", (8.35, 11.95, z0 - .2), (9.65, 18.1, z0 + .25), gun, .22, "z"); b("arm", (8.94, 13.0, z0 - .26), (9.06, 14.6, z0 - .18), lit, True)                       # a rail along the top of the arm
    cut("arm", (8.45, 12.1, z1 - .25), (9.55, 18.0, z1 + .16), vents((44, 48, 60)), .2, "z")
    # The channel on the outside that the blade folds into, between two rails
    b("arm", (x1 - .12, 12.0, 7.25), (x1 + .1, 18.3, 8.75), dark)
    for z in (6.98, 8.74): cut("arm", (x1 - .15, 11.8, z), (x1 + .52, 18.4, z + .28), gun, .1, "z")
    bone("flap", "arm", (x1 + .78, 18.4, 8)); cut("flap", (x1 + .7, 14.2, 7.05), (x1 + .88, 18.4, 8.95), metal((46, 50, 63)), .3, "x"); b("flap", (x1 + .86, 14.8, 7.94), (x1 + .92, 17.2, 8.06), lit, True)     # its cover
    # The spar, from the hinge to the fold
    bone("blade", "arm", (x1 + .3, H, 8)); rod("blade", (H, 8), .62, x1 - .02, x1 + .74, gun, axis="x"); rod("blade", (H, 8), .36, x1 + .7, x1 + .84, tint_metal, axis="x"); rod("blade", (H, 8), .15, x1 + .82, x1 + .9, lit, axis="x", n=3, glow=True)
    parts = 5
    for i in range(parts):
        y1, y0 = H - .3 - (H - .3 - J) * i / parts, H - .3 - (H - .3 - J) * (i + 1) / parts; w = (1.04 - .16 * (i + .5) / parts) * stout ** .6
        b("blade", (x1 + .1, y0, 8 - w / 2), (x1 + .32, y1 + .02, 8 + w / 2), steel)
    b("blade", (x1 + .05, J + .9, 7.86), (x1 + .37, H - 1.1, 8.14), dark)
    # The tip: many short pieces along one curve. Its point is a thinner blade inside it
    bone("tip", "blade", (x1 + .55, J, 8)); rod("tip", (J, 8), .56, x1 + .02, x1 + .8, gun, axis="x"); rod("tip", (J, 8), .32, x1 + .76, x1 + .88, tint_metal, axis="x"); bone("point", "tip", (x1 + .55, T, 8))
    whole = J - E; curve = lambda u: (J - whole * u, 8.0 - 2.7 * u ** 2.1); wide = lambda u: 1.06 * stout * (1 - u ** 2.3) + .05
    def piece(name, u0, u1, thick, narrower=0, spine=True):
        (ya, za), (yb, zb) = curve(u0), curve(u1); w = wide((u0 + u1) / 2) * (1 - narrower); mid = (x1 + .55, (ya + yb) / 2, (za + zb) / 2); long = math.hypot(ya - yb, za - zb) / 2 + .05; bend = (mid, [-math.degrees(math.atan2(zb - za, yb - ya)) + 180, 0, 0])
        part = lambda t, lo, hi, paint, **o: b(name, (mid[0] - t / 2, mid[1] - long, mid[2] + lo), (mid[0] + t / 2, mid[1] + long, mid[2] + hi), paint, turn=bend, **o)
        part(thick, -w / 2, w / 2, steel); part(thick * .45, -w / 2 - fine, -w / 2 + .02, lit, glow=True)
        if spine: part(thick + .08, w / 2 - .16, w / 2 + .03, dark)
    share = (J - T) / whole; n, more = 11, 7
    for i in range(n): piece("tip", share * i / n, share * (i + 1) / n, .24)
    for i in range(more): u = lambda q: share - .06 + (1 - share + .06) * q / more; piece("point", u(i), u(i + 1), .13, .10, False)


def tendons(m, tier, dx=0, dy=0, k=1, item=False):
    """A leg brace: a shin guard, a knee with round joints, and one big shining tendon down the back between two bundles of cable."""
    base, light, trim = TIERS[tier]; b, bone = placed(m, dx, dy, k); cut, rod = tools(m, b); armour, lit, steel, dark, plate = plated(base, trim), flat(light), polished(STEEL), metal(GRAPHITE), metal(base)
    bone("leg", None, (8, 20, 8))
    if item: rod("leg", (8, 8), 1.85, 9.0, 19.2, fibre, ends=False); cut("leg", (6.0, 7.2, 4.2), (10.0, 8.5, 10.0), dark, .5); cut("leg", (6.3, 8.4, 5.2), (9.7, 9.2, 9.8), plate, .5); b("leg", (6.8, 7.7, 4.12), (9.2, 7.95, 4.25), lit, True)
    cut("leg", (5.6, 17.3, 5.6), (10.4, 18.5, 10.4), dark, .5); cut("leg", (5.52, 17.75, 5.52), (10.48, 17.98, 10.48), flat(trim), .5, edge=flat(trim)); cut("leg", (5.6, 14.0, 5.6), (10.4, 15.2, 10.4), dark, .5); cut("leg", (5.5, 8.4, 5.5), (10.5, 10.0, 10.5), armour, .6)
    for s in (-1, 1):
        side = lambda lo, hi: sorted((8 + s * lo, 8 + s * hi)); lo, hi = side(2.35, 2.8); rod("leg", (17.9, 8), .72, lo, hi, plate, axis="x"); rod("leg", (14.6, 8), 1.05, lo, hi, plate, axis="x", n=6); lo, hi = side(2.75, 2.88); rod("leg", (14.6, 8), .44, lo, hi, lit, axis="x", glow=True)
        x = 8 + s * 2.55; rod("leg", (x, 8), .2, 10.0, 13.7, steel, n=2, ends=False); rod("leg", (x, 8), .2, 15.5, 17.3, steel, n=2, ends=False)
    cut("leg", (6.4, 13.3, 5.0), (9.6, 15.9, 5.8), armour, .5, "z"); b("leg", (7.1, 14.45, 4.88), (8.9, 14.75, 5.02), lit, True)
    cut("leg", (6.6, 9.6, 5.1), (9.4, 13.1, 5.75), armour, .4, "z"); b("leg", (7.85, 9.95, 4.98), (8.15, 12.75, 5.12), lit, True)
    rod("leg", (8, 10.8), .95, 12.0, 16.2, plate); rod("leg", (8, 10.95), .5, 9.6, 12.2, steel); cut("leg", (6.9, 8.2, 10.3), (9.1, 9.7, 11.7), dark, .4); b("leg", (7.8, 12.6, 11.68), (8.2, 15.6, 11.82), lit, True)       # the big tendon at the back
    for x in (6.25, 9.75):
        rod("leg", (x, 10.65), .3, 9.8, 17.3, metal(CORE), n=3, ends=False)
        for i in range(5): y = 10.9 + i * 1.5; rod("leg", (x, 10.65), .38, y, y + .32, lit if i % 2 else metal(trim), n=3, glow=bool(i % 2))


def facing(yaw, tilt, roll):
    """The three angles the game wants for: turn around the model's own height, then tilt towards you, then roll like the hand of a clock."""
    x, y, z = (math.radians(v) for v in (tilt, yaw, roll)); c, s = math.cos, math.sin; X = np.array([[1, 0, 0], [0, c(x), -s(x)], [0, s(x), c(x)]]); Y = np.array([[c(y), 0, s(y)], [0, 1, 0], [-s(y), 0, c(y)]]); Z = np.array([[c(z), -s(z), 0], [s(z), c(z), 0], [0, 0, 1]])
    m = Z @ X @ Y; return [round(math.degrees(v), 2) for v in (math.atan2(-m[1, 2], m[2, 2]), math.asin(max(-1, min(1, m[0, 2]))), math.atan2(-m[0, 1], m[0, 0]))]
def items(t):
    stand = lambda turn, move, size: {"gui": {"rotation": turn, "translation": move, "scale": [size] * 3}, "ground": {"translation": [0, 2, 0], "scale": [.45] * 3}, "fixed": {"rotation": [0, 180, 0], "scale": [.8] * 3}}
    ease = lambda keys: {f"{q:.2f}": key(v, *e) for q, v, *e in keys}
    m = GeoModel("gorilla_arms", seed=51); gorilla(m, t, -1.3, -7.4, .92)
    m.save({"idle": {"loop": True, "animation_length": 4, "bones": {"ram": {"position": ease([(0, [0, 1.1, 0]), (2.2, [0, 1.6, 0], "easeInOutSine"), (2.32, [0, -2.6, 0], "easeOutExpo"), (2.9, [0, -2.6, 0]), (3.6, [0, 1.1, 0], "easeInOutSine"), (4, [0, 1.1, 0])])},
            "fist": {"position": ease([(0, [0, 0, 0]), (2.2, [0, .3, 0], "easeInOutSine"), (2.32, [0, -.8, 0], "easeOutExpo"), (3.4, [0, 0, 0], "easeInOutSine"), (4, [0, 0, 0])])}}}},
           {**stand([14, 152, -38], [0, 0, 0], .92), **hands(.4, (10, 160, -20), (-.5, 4, -2))}, f"gorilla_arms_{t + 1}")
    m = GeoModel("mantis_blades", seed=53); mantis(m, t, -1.6, 2.95, .92, True); slid = [0, 2.2, 0]
    m.save({"idle": {"loop": True, "animation_length": 6, "bones": {                                                            # mostly still, so it stays easy to recognise in a slot: now and then the point slides in and snaps out again
            "point": {"position": ease([(0, [0, 0, 0]), (3.6, [0, 0, 0]), (4.3, slid, "easeInOutSine"), (4.7, slid), (4.84, [0, -.35, 0], "easeOutExpo"), (5.1, [0, 0, 0], "easeInOutSine"), (6, [0, 0, 0])])},
            "tip": {"rotation": ease([(0, [0, 0, 0]), (1.6, [-2.5, 0, 0], "easeInOutSine"), (3.2, [0, 0, 0], "easeInOutSine"), (4.3, [-12, 0, 0], "easeInOutSine"), (4.7, [-12, 0, 0]), (4.86, [4, 0, 0], "easeOutCubic"), (5.2, [0, 0, 0], "easeInOutSine"), (6, [0, 0, 0])])},
            "blade": {"rotation": ease([(0, [0, 0, 0]), (3.6, [0, 0, 0]), (4.3, [8, 0, 0], "easeInOutSine"), (4.7, [8, 0, 0]), (4.88, [-2, 0, 0], "easeOutCubic"), (5.2, [0, 0, 0], "easeInOutSine"), (6, [0, 0, 0])])}}}},
           {**stand(facing(-68, 14, -45), [.3, .3, 0], .74), **hands(.36, facing(-62, 8, 148), (.2, 4.2, -1.6))}, f"mantis_blades_{t + 1}")
    m = GeoModel("reinforced_tendons", seed=57); tendons(m, t, 0, -5.4, 1, True)
    m.save({"idle": {"loop": True, "animation_length": 4, "bones": {"leg": {"position": ease([(0, [0, 0, 0]), (2, [0, .5, 0], "easeInOutSine"), (4, [0, 0, 0], "easeInOutSine")])}}}},
           {**stand([14, 40, 0], [0, .4, 0], .98), **hands(.4, (6, 40, 0), (-.5, 4, -2))}, f"reinforced_tendons_{t + 1}")


def body(t):
    m = BodyModel("gorilla_arm", 51); gorilla(m, t); m.save(f"gorilla_arm_{t + 1}")
    m = BodyModel("mantis_arm", 53); mantis(m, t); m.save(f"mantis_arm_{t + 1}")
    m = BodyModel("tendon_leg", 57); tendons(m, t); m.save(f"tendon_leg_{t + 1}")


def bleeding_icon():
    im = Image.new("RGBA", (18, 18)); px = im.load(); drop = lambda cx, cy, r, c: [px.__setitem__((x, y), tint(c, 1.25 if x < cx and y > cy - 1 else .85) + (255,)) for x in range(18) for y in range(18) if (x - cx) ** 2 + (y - cy) ** 2 <= r * r or cy - 2.2 * r < y < cy and abs(x - cx) < (y - cy + 2.2 * r) * .42]
    drop(7, 11, 4, (200, 26, 48)); drop(13, 6, 2, (230, 50, 70)); os.makedirs(f"{ROOT}/textures/mob_effect", exist_ok=True); im.save(f"{ROOT}/textures/mob_effect/bleeding.png")


def sounds():
    t = lambda s: np.arange(int(SR * s)) / SR; hit = lambda q, at, k: (q >= at) * np.exp(-np.maximum(0, q - at) * k)
    q = t(.7); n = len(q); x = .7 * np.exp(-q * 9) * tone(120 + 900 * (1 - np.exp(-q * 16))) + .5 * highpass(noise(n, 21)) * np.exp(-q * 13) + .35 * np.exp(-q * 7) * tone(46 + 60 * np.exp(-q * 20)); save_sound("implant/tendon_jump", x, .75)        # spring and a puff of air
    q = t(.9); n = len(q); x = 1.1 * np.exp(-q * 9) * tone(38 + 150 * np.exp(-q * 26)) + .7 * noise(n, 22) * np.exp(-q * 30) + .3 * np.sign(tone(np.full(n, 74.))) * np.exp(-q * 18) + .3 * hit(q, .1, 12) * highpass(noise(n, 23)); x = np.tanh(1.8 * x); save_sound("implant/gorilla_punch", x, .95)   # boom, crunch, hiss of the ram
    def blades(out, seed):
        q = t(.7); n = len(q); u = np.minimum(1, q / .5); slide = tone(700 + 3400 * (u if out else 1 - u)); x = .22 * slide * np.exp(-q * 5) + .5 * highpass(noise(n, seed)) * np.exp(-((q - .09) / .06) ** 2)
        for at, f in (((.06, 1500), (.27, 2300), (.40, 3300)) if out else ((.06, 3000), (.2, 2100), (.34, 1300))): x += .5 * hit(q, at, 26) * (tone(np.full(n, float(f))) + .7 * tone(np.full(n, f * 1.51)))
        return x + (.3 * hit(q, .4, 9) * tone(np.full(n, 4200.)) if out else .5 * hit(q, .3, 40) * noise(n, seed + 1))
    save_sound("implant/mantis_out", blades(True, 24), .7); save_sound("implant/mantis_in", blades(False, 26), .6)
    q = t(.45); n = len(q); x = .8 * sweep_noise(n, 7600, 900, .5, 28) * np.exp(-((q - .07) / .07) ** 2) + .3 * hit(q, .07, 12) * (tone(np.full(n, 3300.)) + tone(np.full(n, 4970.))) + .35 * hit(q, .08, 30) * noise(n, 29); save_sound("implant/mantis_cut", x, .75)
    q = t(.8); n = len(q); u = q / .8; x = .7 * sweep_noise(n, 300, 5200, .6, 30) * np.sin(np.pi * u) ** 2 + .5 * np.exp(-q * 6) * tone(70 + 500 * u); save_sound("implant/mantis_leap", x, .75)


def main():
    for t in range(5):
        items(t); body(t)
        for n in ("gorilla_arms", "mantis_blades", "reinforced_tendons"): dump({"model": {"type": "minecraft:special", "base": f"chromeneon:item/{n}", "model": {"type": "geckolib:geckolib"}}}, f"items/{n}_{t + 1}.json")
    bleeding_icon(); sounds()
