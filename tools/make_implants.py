"""The implants in all five finishes, the medicine, the afterimage, and their sounds and screen effects."""
import math, random
import numpy as np
from make_assets import *
from make_machines import chrome, key, path, noise, highpass, chime

# Metal, light and trim of each tier: copper, iron, gold, diamond, netherite
TIERS = [((186, 104, 66), (255, 158, 84), (74, 160, 132)), ((176, 184, 198), (140, 214, 255), (96, 104, 122)), ((222, 172, 62), (255, 236, 96), (150, 96, 34)),
         ((66, 168, 176), (92, 255, 236), (214, 250, 255)), ((66, 56, 72), (222, 96, 255), (150, 112, 74))]


def plated(base, trim):
    """Metal with a bright top edge, a dark bottom edge and thin trim lines."""
    m = metal(base)
    def paint(x, y, w, h, r):
        c = m(x, y, w, h, r)
        if y == 0: return tint(c, 1.35)
        if y == h - 1: return tint(c, .6)
        return tint(trim, r.uniform(.9, 1.1)) if h > 6 and y == h // 2 and 1 < x < w - 2 else c
    return paint
def eyeball(x, y, w, h, r):
    d = math.hypot(x / max(1, w - 1) * 2 - 1, y / max(1, h - 1) * 2 - 1); c = tint((236, 240, 246), 1.02 - .28 * d)
    return tint((224, 150, 154), 1) if d > .8 and r.random() < .07 else c
def iris(light):
    """A glowing ring with spokes, a dark pupil and one bright reflection."""
    def paint(x, y, w, h, r):
        dx, dy = (x + .5) / w * 2 - 1, (y + .5) / h * 2 - 1; d = math.hypot(dx, dy); a = math.atan2(dy, dx)
        if d > 1: return (0, 0, 0, 0)
        if math.hypot(dx + .36, dy + .4) < .17: return WHITE + (255,)
        if d < .32: return (8, 10, 18, 255)
        return tint(light, (1.15 if d < .5 or d > .86 else .62 + .3 * (math.sin(a * 9) > 0))) + (255,)
    return paint


def kiroshi(t):
    base, light, trim = TIERS[t]; m = GeoModel("kiroshi", seed=31); m.bone("root"); b = lambda *a, **k: m.box("root", *a, **k); body = plated(base, trim)
    # A mount that holds the pair, with a plug for the nerves underneath
    b((2.6, 3.2, 7), (13.4, 4.6, 10.4), body); b((2.9, 3.6, 6.8), (13.1, 4, 7), flat(light), True); b((6.4, 1.8, 7.4), (9.6, 3.2, 10), metal(DARK))
    for i in range(4): b((6.7 + i * .72, .9, 8.3), (7.15 + i * .72, 1.8, 9.1), metal(GOLD))
    for x in (4.4, 11.6): b((x - 1.1, 4.6, 8.2), (x + 1.1, 6.4, 10), metal(EDGE))
    b((7.3, 4.6, 7.8), (8.7, 9.4, 9.6), metal(DARK)); b((7.55, 5, 7.6), (8.45, 9, 7.8), flat(trim)); b((7.7, 8, 7.5), (8.3, 8.6, 7.7), flat(light), True)
    for side, x in (("left", 4.4), ("right", 11.6)):
        e = f"eye_{side}"; m.bone(e, "root", (x, 9.2, 7.8)); q = lambda *a, **k: m.box(e, *a, **k); y, z = 9.2, 7.8
        def disc(r, z0, z1, paint):                                                        # an eight-sided slice made of three boxes
            for a, c in ((1, .42), (.42, 1), (.78, .78)): q((x - r * a, y - r * c, z0), (x + r * a, y + r * c, z1), paint)
        disc(2.0, z - 2.95, z - 2.45, eyeball); disc(2.65, z - 2.45, z - 1.7, eyeball); disc(3.05, z - 1.7, z + .6, eyeball)
        disc(3.2, z + .6, z + 2.1, body); disc(2.3, z + 2.1, z + 3, metal(MID))
        q((x - 3.3, y - .4, z + 1), (x + 3.3, y + .4, z + 1.6), flat(light), True); q((x - .4, y - 3.3, z + 1), (x + .4, y + 3.3, z + 1.6), flat(light), True)
        disc(1.85, z - 3.1, z - 2.9, flat((14, 16, 26)))
        m.bone(f"iris_{side}", e, (x, y, z - 3.2)); m.box(f"iris_{side}", (x - 1.7, y - 1.7, z - 3.2), (x + 1.7, y + 1.7, z - 3.2), iris(light), True, False, density=6, faces="north")
        q((x - .6, y - .6, z + 3), (x + .6, y + .6, z + 4.4), flat((156, 44, 66))); q((x - .55, y - 3.2, z + 3.4), (x + .55, y + .2, z + 4.5), flat((156, 44, 66)))   # optic nerve
    look = lambda p: {"rotation": path(p)}
    glance = [(0, 0, 0, 0), (.9, 0, 0, 0), (1.05, -8, 16, 0), (2.1, -8, 16, 0), (2.25, 5, -14, 0), (3.4, 5, -14, 0), (3.6, 0, 0, 0), (5, 0, 0, 0)]
    open_ = {"scale": {"0.0": key([1, 1, 1]), "1.05": key([1, 1, 1]), "1.2": key([.72, .72, 1], "easeOutSine"), "2.2": key([.8, .8, 1]), "2.4": key([1.12, 1.12, 1], "easeOutBack"), "3.6": key([1, 1, 1], "easeInOutSine"), "5.0": key([1, 1, 1])}}
    m.save({"idle": {"loop": True, "animation_length": 5, "bones": {"eye_left": look(glance), "eye_right": look(glance), "iris_left": open_, "iris_right": open_}}}, {
        "gui": {"rotation": [14, 202, 0], "translation": [0, .8, 0], "scale": [1.12, 1.12, 1.12]}, "ground": {"translation": [0, 2, 0], "scale": [.5, .5, .5]}, "fixed": {"rotation": [0, 180, 0], "scale": [1, 1, 1]}, **hands(.36)}, f"kiroshi_{t + 1}")


def sandevistan(t):
    base, light, trim = TIERS[t]; m = GeoModel("sandevistan", seed=37); m.bone("root"); body = plated(base, trim); bones = {}
    m.box("root", (6.9, .4, 8.4), (9.1, 15.4, 9.4), metal(DARK)); m.box("root", (7.6, .2, 9.4), (8.4, 15.2, 9.8), flat(light), True)       # the spine rail behind
    for i in range(5):                                                                                                                      # five vertebrae, widest in the middle
        y = 1 + i * 2.75; wide = 1 + .35 * math.sin((i + .6) / 5 * math.pi); v = f"bone_{i}"; m.bone(v, "root", (8, y + 1.1, 8.4)); q = lambda *a, **k: m.box(v, *a, **k); w = 2.5 * wide
        q((8 - w, y, 6), (8 + w, y + 2.2, 8.6), body); q((8 - w * .62, y + .35, 5.3), (8 + w * .62, y + 1.85, 6), metal(DARK))
        q((8 - w - 1.5, y + .5, 6.9), (8 - w, y + 1.6, 8.1), metal(MID)); q((8 + w, y + .5, 6.9), (8 + w + 1.5, y + 1.6, 8.1), metal(MID))
        q((8 - w - 2.4, y + .1, 6.6), (8 - w - 1.5, y + 2, 8.4), body); q((8 + w + 1.5, y + .1, 6.6), (8 + w + 2.4, y + 2, 8.4), body)
        for s in (-1, 1): q((8 + s * (w - .75) - .22, y + .5, 5.85), (8 + s * (w - .75) + .22, y + 1.7, 6), flat(trim))
        led = f"led_{i}"; m.bone(led, v, (8, y + 1.1, 5.3)); m.box(led, (8 - w * .5, y + .5, 5.1), (8 + w * .5, y + 1.7, 5.35), flat(light), True)
        a = i * .16
        bones[v] = {"rotation": path([(0, 2.5 * math.sin(a * 6), 0, 0), (1, 2.5 * math.sin(a * 6 + 1.57), 0, 0), (2, 2.5 * math.sin(a * 6 + 3.14), 0, 0), (3, 2.5 * math.sin(a * 6 + 4.71), 0, 0), (4, 2.5 * math.sin(a * 6 + 6.28), 0, 0)])}
        bones[led] = {"scale": {"0.0": key([.6, .7, 1]), f"{.2 + a:.2f}": key([.6, .7, 1]), f"{.35 + a:.2f}": key([1.2, 1.15, 1.2], "easeOutSine"), f"{1.1 + a:.2f}": key([.6, .7, 1], "easeInOutSine"),
                                f"{2.2 + a:.2f}": key([.6, .7, 1]), f"{2.35 + a:.2f}": key([1.2, 1.15, 1.2], "easeOutSine"), f"{3.1 + a:.2f}": key([.6, .7, 1], "easeInOutSine"), "4.0": key([.6, .7, 1])}}
    m.box("root", (6.6, 14.7, 6.4), (9.4, 15.8, 9), metal(EDGE)); m.box("root", (7.1, 15.8, 7), (8.9, 16.4, 8.6), metal(GOLD))               # plug at the top
    m.save({"idle": {"loop": True, "animation_length": 4, "bones": bones}}, {
        "gui": {"rotation": [12, 206, -30], "translation": [0, 0, 0], "scale": [1.04, 1.04, 1.04]}, "ground": {"translation": [0, 2, 0], "scale": [.5, .5, .5]}, "fixed": {"rotation": [0, 180, 0], "scale": [.95, .95, .95]}, **hands(.42)}, f"sandevistan_{t + 1}")


def neuroblocker():
    m = GeoModel("neuroblocker", seed=41); m.bone("root"); b = lambda *a, **k: m.box("root", *a, **k); GREEN, SHELL = (96, 255, 150), (206, 214, 226)
    b((5.6, 1.4, 6.2), (10.4, 9.4, 9.8), metal(SHELL)); b((5.4, 2.2, 6), (10.6, 3.4, 10), flat(tint(MAGENTA, .85))); b((5.2, 8.2, 5.9), (10.8, 9.8, 10.1), metal(DARK))
    b((6.4, 4.4, 5.9), (9.6, 7.2, 6.2), flat((16, 22, 34))); b((6.7, 5.2, 5.8), (9.3, 5.7, 5.95), flat(GREEN), True); b((7.7, 4.7, 5.8), (8.3, 6.2, 5.95), flat(GREEN), True)       # a small display with a cross
    b((6.3, .6, 2.8), (9.7, 3.6, 6.4), metal(DARK)); b((6.7, 1, 1.6), (9.3, 3.2, 2.9), metal(SHELL)); b((7.1, 1.4, 1.5), (8.9, 2.8, 1.65), flat((10, 12, 20)))                      # mouthpiece
    m.bone("vial", "root", (8, 9.8, 8)); v = lambda *a, **k: m.box("vial", *a, **k)
    v((6.5, 9, 6.6), (9.5, 14, 9.4), lambda x, y, w, h, r: tint(GREEN, .55 + .45 * (y / h)) if y > h * .2 else (40, 60, 70), True); v((6.3, 13.6, 6.4), (9.7, 14.6, 9.6), metal(GOLD)); v((7.2, 14.6, 7.2), (8.8, 15.2, 8.8), metal(EDGE))
    for x in (6.35, 9.4): v((x, 9.6, 6.45), (x + .25, 13.6, 6.7), metal(EDGE))
    m.bone("bubble", "vial"); m.box("bubble", (7.3, 10, 6.45), (7.8, 10.5, 6.6), flat(WHITE), True); m.box("bubble", (8.4, 10.9, 6.45), (8.8, 11.3, 6.6), flat(WHITE), True)
    rise = {"position": {"0.0": key([0, 0, 0]), "2.4": key([0, 2.4, 0], "easeInOutSine"), "2.41": key([0, 0, 0])}}
    m.save({"idle": {"loop": True, "animation_length": 2.41, "bones": {"bubble": rise}},
            "use": {"animation_length": 1.5, "bones": {"vial": {"position": {"0.0": key([0, 0, 0]), "0.25": key([0, .7, 0], "easeOutSine"), "0.5": key([0, -3.2, 0], "easeInBack"), "1.2": key([0, -3.2, 0]), "1.45": key([0, 0, 0], "easeOutBack")},
                    "rotation": {"0.0": key([0, 0, 0]), "0.5": key([0, 90, 0], "easeInOutSine"), "1.5": key([0, 180, 0], "easeInOutSine")}}, "root": {"rotation": path([(0, 0, 0, 0), (.5, -6, 0, 0), (.62, 5, 0, 0), (1.2, 0, 0, 2), (1.5, 0, 0, 0)])}}}}, {
        "gui": {"rotation": [14, 212, 0], "translation": [0, 0, 0], "scale": [1.02, 1.02, 1.02]}, "ground": {"translation": [0, 2, 0], "scale": [.5, .5, .5]}, "fixed": {"rotation": [0, 180, 0], "scale": [.95, .95, .95]},
        **{k: {**v, "rotation": [0, 195, 0]} if k.startswith("first") else v for k, v in hands(.45).items()}})

def hands(size):
    return {**{f"firstperson_{s}hand": {"rotation": [4, 168, 0], "translation": [1.2, 1.8, -1], "scale": [size] * 3} for s in ("right", "left")},
            **{f"thirdperson_{s}hand": {"rotation": [10, 0, 0], "translation": [0, 3, 1], "scale": [size] * 3} for s in ("right", "left")}}


def afterimage():
    """A pale figure made of light: bright at the edges of each face, see-through in the middle. The game tints it."""
    im = Image.new("RGBA", (64, 64)); px = im.load()
    for u, v, w, h, d in ((0, 0, 8, 8, 8), (16, 16, 8, 12, 4), (40, 16, 4, 12, 4), (32, 48, 4, 12, 4), (0, 16, 4, 12, 4), (16, 48, 4, 12, 4)):
        for fx, fy, fw, fh in ((u + d, v, w, d), (u + d + w, v, w, d), (u, v + d, d, h), (u + d, v + d, w, h), (u + d + w, v + d, d, h), (u + 2 * d + w, v + d, w, h)):
            for y in range(fh):
                for x in range(fw):
                    edge = min(x, y, fw - 1 - x, fh - 1 - y); px[fx + x, fy + y] = (255, 255, 255, 235 if edge == 0 else 150 if (y % 3) else 175)
    im.save(f"{ROOT}/textures/entity/afterimage.png")


def sounds():
    t = lambda s: np.arange(int(SR * s)) / SR
    q = t(1.9); n = len(q); x = np.zeros(n)                                                # time slams to a crawl
    x += .9 * np.exp(-q * 2.1) * tone(34 + 190 * np.exp(-q * 6)); x += .55 * sweep_noise(n, 6800, 120, .5, 11) * np.exp(-q * 2.4)
    for f, g in ((622, .2), (932, .14), (1397, .1)): x += g * np.exp(-q * 2.6) * tone(f * (.25 + .75 * np.exp(-q * 2.8)))
    x[:int(SR * .05)] += .8 * highpass(noise(int(SR * .05), 2)) * np.linspace(1, 0, int(SR * .05)); k = int(SR * .19); x[k:] += .3 * x[:-k]; save_sound("implant/sandevistan_start", x, .95)
    q = t(.9); n = len(q); u = q / .9; x = .5 * u * tone(60 + 900 * u ** 3) * (q < .62) + .5 * sweep_noise(n, 200, 5200, .6, 12)[::1] * u ** 2 * (q < .62)   # and snaps back
    h = np.maximum(0, q - .62); x += (q >= .62) * np.exp(-h * 14) * (.9 * tone(np.full(n, 110.)) + .4 * noise(n, 3)); save_sound("implant/sandevistan_end", x, .8)
    q = t(.55); x = chime(q, 0, 988, 11, .4) + chime(q, .09, 1480, 9, .5) + chime(q, .18, 1976, 8, .35); save_sound("implant/ready", x, .6)
    q = t(.5); n = len(q); x = .4 * np.exp(-q * 7) * tone(300 + 2400 * (1 - np.exp(-q * 9))) + .15 * highpass(noise(n, 4)) * np.exp(-q * 22); save_sound("implant/optics_on", x, .55)
    x = .4 * np.exp(-q * 8) * tone(240 + 2000 * np.exp(-q * 9)) + .15 * highpass(noise(n, 5)) * np.exp(-q * 26); save_sound("implant/optics_off", x, .5)
    def surgery(rising, seed):                                                              # drill, servo and a click home
        q = t(1.7); n = len(q); on = np.clip(np.minimum(q / .12, (1.15 - q) / .2), 0, 1); f = 420 + (260 if rising else -200) * q + 40 * np.sin(q * 60)
        x = on * (.22 * np.sign(tone(f)) + .2 * tone(f * 2.02) + .16 * highpass(noise(n, seed))); h = np.maximum(0, q - 1.18); x += (q >= 1.18) * (np.exp(-h * 30) * .9 * noise(n, seed + 1) * .5 + np.exp(-h * 12) * .8 * tone(np.full(n, 150.)))
        return x + (chime(q, 1.3, 1318, 8, .3) if rising else chime(q, 1.3, 660, 8, .3))
    save_sound("implant/fit", surgery(True, 6), .75); save_sound("implant/remove", surgery(False, 8), .7)
    q = t(1.5); n = len(q); x = np.zeros(n); h = np.maximum(0, q - .5); x += (q >= .5) * .6 * highpass(noise(n, 9), .7) * np.exp(-h * 3.2) + (q >= .5) * .25 * tone(np.full(n, 70.)) * np.exp(-h * 6)       # click, hiss, calm chord
    x += np.exp(-q * 60) * .6 * noise(n, 10) + (chime(q, .85, 523, 4, .16) + chime(q, .95, 784, 4, .14)); save_sound("item/neuroblocker_use", x, .7)
    q = t(3.0); n = len(q); x = .7 * np.exp(-q * .9) * np.tanh(3 * tone(46 + 14 * np.sin(q * 3))) * .5; rng = np.random.default_rng(13)                    # your mind breaking
    for i in range(26): s = int(rng.uniform(0, 2.3) * SR); L = int(rng.uniform(.02, .11) * SR); x[s:s + L] += rng.uniform(.2, .55) * np.sign(np.sin(2 * np.pi * rng.uniform(90, 2600) * np.arange(L) / SR))
    x += .35 * np.exp(-q * 1.3) * tone(1400 * np.exp(-q * 1.1) + 60); save_sound("implant/psychosis", x, .9)
    q = t(.6); n = len(q); x = np.zeros(n)
    for i in range(9): s = int(rng.uniform(0, .48) * SR); L = int(rng.uniform(.015, .07) * SR); x[s:s + L] += rng.uniform(.3, .6) * np.sign(np.sin(2 * np.pi * rng.uniform(120, 1900) * np.arange(L) / SR)) + .2 * rng.normal(size=L)
    save_sound("implant/glitch", x, .55)


def effects():
    """Screen effects. Every file uses the same shader with different strengths."""
    def effect(name, slow=0, glitch=0, calm=0):
        dump({"targets": {"swap": {}}, "passes": [
            {"vertex_shader": "minecraft:core/screentriangle", "fragment_shader": "chromeneon:post/cyber", "inputs": [{"sampler_name": "In", "target": "minecraft:main", "bilinear": True}], "output": "swap",
             "uniforms": {"CyberConfig": [{"name": n, "type": "float", "value": float(v)} for n, v in (("Slow", slow), ("Glitch", glitch), ("Calm", calm))]}},
            {"vertex_shader": "minecraft:core/screentriangle", "fragment_shader": "minecraft:post/blit", "inputs": [{"sampler_name": "In", "target": "swap"}], "output": "minecraft:main",
             "uniforms": {"BlitConfig": [{"name": "ColorModulate", "type": "vec4", "value": [1.0, 1.0, 1.0, 1.0]}]}}]}, f"post_effect/{name}.json")
    for i, s in enumerate((.35, .7, 1)): effect(f"sandevistan_{i + 1}", slow=s)
    effect("sandevistan_calm", slow=.6, calm=1); effect("glitch_calm", glitch=.6, calm=1)
    for i, s in enumerate((.35, .65, 1)): effect(f"glitch_{i + 1}", glitch=s)


def main():
    for t in range(5): kiroshi(t); sandevistan(t)
    neuroblocker(); afterimage(); sounds(); effects()
    special = lambda model: {"model": {"type": "minecraft:special", "base": f"chromeneon:item/{model}", "model": {"type": "geckolib:geckolib"}}}
    for t in range(1, 6):
        for n in ("kiroshi", "sandevistan"): dump(special(n), f"items/{n}_{t}.json")
    dump(special("neuroblocker"), "items/neuroblocker.json")
