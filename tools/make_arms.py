"""Implants for arms and legs. Each design is built twice: as an item, and as a part of a player's body."""
import math, random
import numpy as np
from PIL import Image
from make_assets import *
from make_machines import key, path, noise, highpass, chime
from make_implants import TIERS, plated, hands

STEEL, RUBBER, CORE = (150, 158, 178), (34, 38, 58), (26, 28, 40)


class BodyModel(GeoModel):
    """A part worn on the right arm or leg. y is 20 at the shoulder or hip and goes down from there; the outside is at high x."""
    def __init__(self, name, seed): super().__init__(name, seed=seed, kind="body"); self.floor = 20
    def save(self, texture):
        self.pack(); os.makedirs(f"{ROOT}/textures/body", exist_ok=True)
        dump({"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": f"geometry.{self.name}", "texture_width": self.size, "texture_height": self.size,
            "visible_bounds_width": 4, "visible_bounds_height": 4, "visible_bounds_offset": [0, 0, 0]}, "bones": list(self.bones.values())}]}, f"geckolib/models/body/{self.name}.geo.json")
        self.base.save(f"{ROOT}/textures/body/{texture}.png"); self.glow.save(f"{ROOT}/textures/body/{texture}_glowmask.png")


def placed(m, dx, dy, k=1):
    """Lets one design be put anywhere: shifts every part, and optionally scales it around the middle."""
    at = lambda p: tuple(8 + (v + d - 8) * k for v, d in zip(p, (dx, dy, 0)))
    def box(bone, a, b, paint, glow=False, **o):
        if "turn" in o: o["turn"] = (at(o["turn"][0]), o["turn"][1])
        m.box(bone, at(a), at(b), paint, glow, **o)
    return box, (lambda name, parent=None, pivot=(8, 8, 8): m.bone(name, parent, at(pivot)))
def fibre(x, y, w, h, r):
    """Dark artificial muscle: long strands with a dull shine."""
    c = tint(CORE, (1.7 if x % 3 == 0 else .75 if x % 3 == 1 else 1.15) * r.uniform(.85, 1.15)); return tint(c, 1.5) if y % 9 == 0 else c
def vents(base):
    m = metal(base)
    return lambda x, y, w, h, r: tint(base, .28) if 1 < x < w - 2 and 1 < y < h - 2 and y % 3 == 0 else m(x, y, w, h, r)


def gorilla(m, tier, dx=0, dy=0, k=1):
    base, light, trim = TIERS[tier]; b, bone = placed(m, dx, dy, k); armour, lit, steel, dark = plated(base, trim), flat(light), metal(STEEL), metal(CORE)
    bone("arm", None, (9, 20, 8)); b("arm", (6.7, 14.6, 5.7), (11.3, 22.28, 10.3), fibre); b("arm", (6.72, 9.72, 5.72), (11.28, 14.7, 10.28), metal(CORE))
    b("arm", (6.9, 18.7, 5.0), (12.3, 22.9, 11.0), armour); b("arm", (8.2, 22.7, 5.8), (12.0, 23.7, 10.2), armour); b("arm", (12.1, 19.5, 6.2), (12.7, 22.3, 9.8), metal(base)); b("arm", (12.6, 20.4, 6.9), (12.85, 21.0, 9.1), lit, True)
    for z in (4.75, 10.95): b("arm", (8.6, 19.6, z), (10.6, 20.1, z + .3), lit, True)
    for z in (4.9, 10.2): b("arm", (8.0, 17.0, z), (10.0, 19.0, z + .9), metal(trim)); b("arm", (8.5, 14.2, z + .15), (9.5, 17.2, z + .75), steel)                       # pistons in front and behind
    b("arm", (11.2, 15.4, 7.0), (12.1, 18.9, 9.0), vents(base)); b("arm", (6.6, 14.9, 5.5), (11.6, 16.2, 10.5), dark); b("arm", (11.5, 14.9, 7.2), (12.2, 16.1, 8.8), metal(trim))
    bone("ram", "arm", (9, 13, 8))                                                                                                                                   # the gauntlet that shoots forward in a punch
    b("ram", (6.4, 11.2, 4.8), (12.4, 15.2, 11.2), armour); b("ram", (6.3, 14.3, 4.7), (12.5, 14.7, 11.3), lit, True); b("ram", (12.3, 11.6, 5.8), (13.1, 14.9, 10.2), armour); b("ram", (13.0, 12.6, 6.6), (13.2, 13.2, 9.4), lit, True)
    for z in (5.6, 8.9): b("ram", (7.2, 15.1, z), (9.8, 16.3, z + 1.5), vents(tint(base, .8)))
    bone("fist", "arm", (9, 11, 8)); b("fist", (6.6, 8.9, 5.2), (11.9, 11.6, 10.8), dark); b("fist", (11.6, 9.2, 5.8), (12.2, 11.3, 10.2), metal(tint(base, .8)))
    for i in range(4): z = 5.2 + i * 1.42; b("fist", (7.0, 7.7, z), (11.7, 9.1, z + 1.32), metal(tint(base, .92))); b("fist", (8.1, 7.35, z + .26), (11.2, 7.8, z + 1.06), metal(trim)); b("fist", (11.65, 8.0, z + .3), (11.85, 8.6, z + 1.0), lit, True)
    b("fist", (6.1, 8.8, 5.0), (7.1, 11.0, 7.0), metal(tint(base, .85)))


def mantis(m, tier, dx=0, dy=0, k=1, item=False):
    base, light, trim = TIERS[tier]; b, bone = placed(m, dx, dy, k); armour, lit, dark = plated(base, trim), flat(light), metal(CORE); blade = metal(tint(tuple((v + 210) // 2 for v in base), .95))
    bone("arm", None, (9, 20, 8))
    if item: b("arm", (7.0, 11.4, 6.0), (11.0, 18.6, 10.0), fibre); b("arm", (7.4, 18.5, 6.4), (10.6, 19.4, 9.6), metal(trim))
    b("arm", (6.6, 12.3, 5.6), (11.4, 14.4, 10.4), armour); b("arm", (6.6, 15.0, 5.6), (11.4, 17.9, 10.4), armour); b("arm", (6.7, 14.3, 5.7), (11.3, 15.1, 10.3), dark); b("arm", (7.6, 14.55, 5.5), (10.4, 14.85, 10.5), lit, True)
    b("arm", (8.0, 15.4, 5.2), (10.0, 17.5, 5.7), metal(trim)); b("arm", (8.6, 15.8, 5.05), (9.4, 17.1, 5.25), lit, True); b("arm", (11.3, 12.4, 6.6), (11.75, 17.6, 9.4), dark); b("arm", (8.2, 12.6, 10.3), (9.8, 17.4, 10.9), vents(base))
    bone("flap", "arm", (11.6, 17.6, 8)); b("flap", (11.6, 13.9, 5.9), (12.0, 17.7, 6.7), armour); b("flap", (11.6, 13.9, 9.3), (12.0, 17.7, 10.1), armour)
    bone("blade", "arm", (12.2, 12.8, 8)); b("blade", (11.7, 12.0, 7.2), (12.75, 13.6, 8.8), metal(trim)); b("blade", (12.7, 12.5, 7.7), (12.85, 13.1, 8.3), lit, True)
    b("blade", (12.0, 6.0, 7.15), (12.4, 12.2, 8.75), blade); b("blade", (12.08, 6.0, 6.75), (12.32, 12.0, 7.17), lit, True); b("blade", (11.93, 6.8, 8.7), (12.47, 11.8, 9.05), metal(tint(base, .8)))
    bone("tip", "blade", (12.2, 6.2, 8)); b("tip", (11.85, 5.4, 7.3), (13.0, 7.0, 8.7), metal(trim)); n = 7
    for i in range(n):                                                                                                                                                # a curved point in thin slices
        y1, y0 = 6.2 - 9.2 * i / n, 6.2 - 9.2 * (i + 1) / n; w = 1.75 * (1 - i / n) ** .75 + .12; z = 8.05 - .055 * i ** 1.9
        b("tip", (12.48, y0, z - w / 2), (12.84, y1 + .05, z + w / 2), blade); b("tip", (12.55, y0, z - w / 2 - .34), (12.77, y1 + .05, z - w / 2 + .03), lit, True)
        if i < 4: b("tip", (12.4, y0, z + w / 2 - .1), (12.92, y1 + .05, z + w / 2 + .2), metal(tint(base, .8)))


def tendons(m, tier, dx=0, dy=0, k=1, item=False):
    base, light, trim = TIERS[tier]; b, bone = placed(m, dx, dy, k); armour, lit, steel, dark, cable = plated(base, trim), flat(light), metal(STEEL), metal(CORE), metal(RUBBER)
    bone("leg", None, (8, 20, 8))
    if item: b("leg", (6.4, 9.0, 6.4), (9.6, 19.2, 9.6), fibre); b("leg", (6.0, 7.2, 4.2), (10.0, 8.6, 10.0), dark); b("leg", (6.3, 8.5, 5.2), (9.7, 9.2, 9.8), metal(tint(base, .8)))
    b("leg", (5.6, 17.3, 5.6), (10.4, 18.5, 10.4), dark); b("leg", (5.6, 14.0, 5.6), (10.4, 15.2, 10.4), dark); b("leg", (5.55, 8.4, 5.55), (10.45, 10.0, 10.45), armour)
    for x in (5.35, 10.2): b("leg", (x, 17.0, 7.2), (x + .45, 18.8, 8.8), metal(trim)); b("leg", (x, 13.6, 7.0), (x + .45, 15.6, 9.0), armour); b("leg", (x - .06 if x < 8 else x + .4, 14.3, 7.7), (x + .05 if x < 8 else x + .52, 14.9, 8.3), lit, True)
    b("leg", (6.5, 13.3, 5.0), (9.5, 15.9, 5.8), armour); b("leg", (7.2, 14.3, 4.85), (8.8, 14.8, 5.05), lit, True)
    b("leg", (6.7, 9.6, 5.1), (9.3, 13.1, 5.75), armour); b("leg", (7.8, 9.9, 4.95), (8.2, 12.8, 5.15), lit, True)
    b("leg", (7.1, 12.0, 10.3), (8.9, 16.2, 11.5), armour); b("leg", (7.5, 9.6, 10.6), (8.5, 12.2, 11.3), steel); b("leg", (6.9, 8.2, 10.3), (9.1, 9.7, 11.7), metal(trim)); b("leg", (7.75, 12.6, 11.45), (8.25, 15.6, 11.6), lit, True)       # the big tendon at the back
    for x in (6.0, 9.4):
        for i in range(5): y = 9.8 + i * 1.5; b("leg", (x, y, 10.35), (x + .6, y + 1.2, 10.95), cable); b("leg", (x - .08, y + 1.1, 10.3), (x + .68, y + 1.55, 11.05), lit if i % 2 else metal(trim), bool(i % 2))
    for x in (5.3, 10.25): b("leg", (x, 10.0, 7.7), (x + .45, 13.7, 8.3), cable)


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
