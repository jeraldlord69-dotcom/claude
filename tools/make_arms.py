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


def mantis(m, tier, dx=0, dy=0, k=1, item=False):
    """A forearm sleeve with a folding blade: two smooth cuffs, a glowing gap, and a long curved edge of light."""
    base, light, trim = TIERS[tier]; b, bone = placed(m, dx, dy, k); cut, rod = tools(m, b); armour, lit, dark, steel = plated(base, trim), flat(light), metal(GRAPHITE), polished(STEEL); bright = blend(base, (226, 232, 244), .62)
    def blade(x, y, w, h, r): u = (x + .5) / w; u = u if u < .5 else 1 - u; return lift(bright, .62 + .5 * u + .5 * band(u, .33, .05))                               # a ground edge on both sides, running on over every slice
    bone("arm", None, (9, 20, 8))
    if item: rod("arm", (9, 8), 2.05, 11.4, 18.6, fibre, ends=False); rod("arm", (9, 8), 2.2, 18.4, 19.2, metal(trim)); rod("arm", (9, 8), 2.15, 11.2, 11.7, dark)
    cut("arm", (6.6, 12.3, 5.6), (11.4, 14.4, 10.4), armour, .7); cut("arm", (6.6, 15.0, 5.6), (11.4, 17.9, 10.4), armour, .7); cut("arm", (6.75, 14.3, 5.75), (11.25, 15.1, 10.25), dark, .7); cut("arm", (6.68, 14.58, 5.68), (11.32, 14.82, 10.32), lit, .7, glow=True, edge=lit)
    cut("arm", (8.0, 15.5, 5.25), (10.0, 17.4, 5.75), dark, .3, "z"); b("arm", (8.7, 15.9, 5.15), (9.3, 17.0, 5.28), lit, True); cut("arm", (11.3, 12.5, 6.7), (11.75, 17.5, 9.3), dark, .25, "x"); cut("arm", (8.2, 12.7, 10.3), (9.8, 17.3, 10.85), vents(GRAPHITE), .25, "z")
    bone("flap", "arm", (11.6, 17.6, 8)); cut("flap", (11.6, 13.9, 5.9), (12.0, 17.7, 6.7), metal(base), .15, "x"); cut("flap", (11.6, 13.9, 9.3), (12.0, 17.7, 10.1), metal(base), .15, "x")
    bone("blade", "arm", (12.2, 12.8, 8)); rod("blade", (12.8, 8), .82, 11.75, 12.72, dark, axis="x"); rod("blade", (12.8, 8), .42, 12.6, 12.86, lit, axis="x", n=3, glow=True)
    b("blade", (12.0, 6.0, 7.15), (12.4, 12.2, 8.75), blade); b("blade", (12.1, 6.0, 6.75), (12.3, 12.0, 7.17), lit, True); b("blade", (11.94, 6.8, 8.65), (12.46, 11.8, 8.98), dark); b("blade", (11.96, 7.4, 7.85), (12.44, 11.2, 8.05), matte(tint(GRAPHITE, .8)))
    bone("tip", "blade", (12.2, 6.2, 8)); rod("tip", (6.2, 8), .74, 11.86, 12.98, dark, axis="x"); rod("tip", (6.2, 8), .34, 12.9, 13.06, lit, axis="x", n=3, glow=True); n = 12
    at = lambda i: (6.2 - 9.2 * i / n, 8.05 - .055 * (i * 7 / n) ** 1.9)
    for i in range(n):                                                                                                                                                # a curved point: short pieces, each turned to follow the bend
        (y1, z1), (y0, z0) = at(i), at(i + 1); w = 1.72 * (1 - (i + .5) / n) ** .75 + .06; mid = (12.66, (y0 + y1) / 2, (z0 + z1) / 2); long = math.hypot(y1 - y0, z1 - z0) / 2 + .06; bend = ((mid[0], mid[1], mid[2]), [-math.degrees(math.atan2(z1 - z0, y1 - y0)), 0, 0])
        part = lambda x0, x1, z0, z1, paint, **o: b("tip", (x0, mid[1] - long, mid[2] + z0), (x1, mid[1] + long, mid[2] + z1), paint, turn=bend, **o)
        part(12.5, 12.82, -w / 2, w / 2, blade); part(12.57, 12.75, -w / 2 - .3, -w / 2 + .03, lit, glow=True)
        if i < 7: part(12.45, 12.87, w / 2 - .08, w / 2 + .12, dark)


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


def items(t):
    stand = lambda turn, move, size: {"gui": {"rotation": turn, "translation": move, "scale": [size] * 3}, "ground": {"translation": [0, 2, 0], "scale": [.45] * 3}, "fixed": {"rotation": [0, 180, 0], "scale": [.8] * 3}}
    ease = lambda keys: {f"{q:.2f}": key(v, *e) for q, v, *e in keys}
    m = GeoModel("gorilla_arms", seed=51); gorilla(m, t, -1.3, -7.4, .92)
    m.save({"idle": {"loop": True, "animation_length": 4, "bones": {"ram": {"position": ease([(0, [0, 1.1, 0]), (2.2, [0, 1.6, 0], "easeInOutSine"), (2.32, [0, -2.6, 0], "easeOutExpo"), (2.9, [0, -2.6, 0]), (3.6, [0, 1.1, 0], "easeInOutSine"), (4, [0, 1.1, 0])])},
            "fist": {"position": ease([(0, [0, 0, 0]), (2.2, [0, .3, 0], "easeInOutSine"), (2.32, [0, -.8, 0], "easeOutExpo"), (3.4, [0, 0, 0], "easeInOutSine"), (4, [0, 0, 0])])}}}},
           {**stand([14, 152, -38], [0, 0, 0], .92), **hands(.4, (10, 160, -20), (-.5, 4, -2))}, f"gorilla_arms_{t + 1}")
    m = GeoModel("mantis_blades", seed=53); mantis(m, t, -2.2, -.3, .92, True)
    m.save({"idle": {"loop": True, "animation_length": 5, "bones": {"blade": {"rotation": ease([(0, [0, 0, 0]), (3.3, [0, 0, 0]), (3.8, [176, 0, 0], "easeInOutSine"), (4.2, [176, 0, 0]), (4.45, [0, 0, 0], "easeOutBack"), (5, [0, 0, 0])])},
            "tip": {"rotation": ease([(0, [0, 0, 0]), (3, [0, 0, 0]), (3.5, [-178, 0, 0], "easeInOutSine"), (4.32, [-178, 0, 0]), (4.6, [0, 0, 0], "easeOutBack"), (5, [0, 0, 0])])}}}},
           {**stand([12, 118, -45], [.4, .2, 0], .84), **hands(.36, (6, 120, -10), (-.5, 5, -2))}, f"mantis_blades_{t + 1}")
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
        q = t(.55); n = len(q); u = q / .55; slide = tone(700 + 3400 * (u if out else 1 - u)); x = .22 * slide * np.exp(-q * 5) + .5 * highpass(noise(n, seed)) * np.exp(-((q - .09) / .06) ** 2)
        for at, f in (((.05, 1900), (.2, 2900)) if out else ((.12, 2300), (.3, 1300))): x += .5 * hit(q, at, 26) * (tone(np.full(n, float(f))) + .7 * tone(np.full(n, f * 1.51)))
        return x + (.3 * hit(q, .2, 7) * tone(np.full(n, 4200.)) if out else .5 * hit(q, .3, 40) * noise(n, seed + 1))
    save_sound("implant/mantis_out", blades(True, 24), .7); save_sound("implant/mantis_in", blades(False, 26), .6)
    q = t(.45); n = len(q); x = .8 * sweep_noise(n, 7600, 900, .5, 28) * np.exp(-((q - .07) / .07) ** 2) + .3 * hit(q, .07, 12) * (tone(np.full(n, 3300.)) + tone(np.full(n, 4970.))) + .35 * hit(q, .08, 30) * noise(n, 29); save_sound("implant/mantis_cut", x, .75)
    q = t(.8); n = len(q); u = q / .8; x = .7 * sweep_noise(n, 300, 5200, .6, 30) * np.sin(np.pi * u) ** 2 + .5 * np.exp(-q * 6) * tone(70 + 500 * u); save_sound("implant/mantis_leap", x, .75)


def main():
    for t in range(5):
        items(t); body(t)
        for n in ("gorilla_arms", "mantis_blades", "reinforced_tendons"): dump({"model": {"type": "minecraft:special", "base": f"chromeneon:item/{n}", "model": {"type": "geckolib:geckolib"}}}, f"items/{n}_{t + 1}.json")
    bleeding_icon(); sounds()
