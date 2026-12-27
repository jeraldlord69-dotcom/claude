"""Everything around the characters that isn't their shape: skeleton files, spawn eggs, the moving parts of the small items, and all their voices and sounds.
The shapes themselves come from tools/blender. Run: python3 tools/make_people.py"""
import json, math, os
import numpy as np
from PIL import Image
from make_assets import ROOT, SR, tone, sweep_noise, save_sound
from make_machines import key, noise, highpass, chime
from make_weapons import T, after, low, room, clicks, shot

def ring(q, at, k, *fs): return sum(after(q, at, k * (1 + i * .35)) * np.sin(2 * np.pi * f * q) / (1 + i * .5) for i, f in enumerate(fs))
BONES = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "blender/bones.json")))
def dump(path, data):
    os.makedirs(os.path.dirname(f"{ROOT}/{path}"), exist_ok=True); json.dump(data, open(f"{ROOT}/{path}", "w"), indent=1)

# ---- Files the game needs -------------------------------------------------------------------------------------------
def skeletons():
    for name, bones in BONES.items():
        if name.startswith("mob/"): dump(f"mesh/{name}.json", bones)

IO = "easeInOutSine"
def item(name, bones, turn, seconds, size=1.0, move=(0, 0)):
    """A small item whose model moves a little."""
    dump(f"geckolib/models/item/{name}.geo.json", {"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": f"geometry.{name}", "texture_width": 256, "texture_height": 256, "visible_bounds_width": 4, "visible_bounds_height": 4, "visible_bounds_offset": [0, 0, 0]}, "bones": [{**b, "cubes": []} for b in BONES[f"item/{name}"]]}]})
    dump(f"geckolib/animations/item/{name}.animation.json", {"format_version": "1.8.0", "animations": {"idle": {"loop": True, "animation_length": seconds, "bones": bones}}})
    dump(f"items/{name}.json", {"model": {"type": "minecraft:special", "base": f"chromeneon:item/{name}", "model": {"type": "geckolib:geckolib"}}})
    hold = lambda k, m, r: {"rotation": r, "translation": m, "scale": [k] * 3}
    dump(f"models/item/{name}.json", {"gui_light": "front", "textures": {"particle": "minecraft:block/iron_block"}, "display": {"gui": hold(size, [*move, 0], turn), "fixed": hold(1, [0, 0, 0], [0, 180, 0]), "ground": hold(.45, [0, 2, 0], [0, 0, 0]),
        **{f"firstperson_{s}hand": hold(.42, [.8, 3.2, -1.2], [6, 190, 0]) for s in ("right", "left")}, **{f"thirdperson_{s}hand": hold(.42, [0, 3, 1], [70, 0, 0]) for s in ("right", "left")}}})

def items():
    item("burner_phone", {"lid": {"rotation": {"0.0": key([0, 0, 0]), "1.6": key([-7, 0, 0], IO), "3.2": key([0, 0, 0], IO)}}, "root": {"position": {"0.0": key([0, 0, 0]), "1.6": key([0, .25, 0], IO), "3.2": key([0, 0, 0], IO)}}}, [12, 200, -6], 3.2, .94, (-.3, -.3))
    item("contract", {"root": {"rotation": {"0.0": key([0, -7, 0]), "1.8": key([0, 7, 0], IO), "3.6": key([0, -7, 0], IO)}}, "core": {"scale": {"0.0": key([1, 1, 1]), "0.45": key([1.5, 1.5, 1.5], IO), "0.9": key([1, 1, 1], IO), "3.6": key([1, 1, 1])}}}, [12, 205, -8], 3.6, .98)

def eggs():
    """Spawn eggs as small armoured capsules, each with its owner's light."""
    for name, base, light in (("ganger", (70, 66, 74), (255, 84, 44)), ("kiln", (206, 198, 178), (255, 142, 40)), ("security_drone", (112, 120, 140), (120, 226, 255)), ("cyberpsycho", (34, 36, 46), (255, 38, 62)), ("fixer", (44, 42, 52), (255, 186, 92)), ("rook", (30, 31, 40), (206, 226, 255)), ("grist", (142, 82, 52), (255, 176, 60)), ("vesper", (62, 50, 88), (206, 120, 255)), ("kessa", (214, 210, 204), (255, 84, 92)), ("matron", (188, 194, 206), (96, 214, 255))):
        im = Image.new("RGBA", (16, 16)); rows = {1: 2, 2: 3, 3: 4, 4: 4, 5: 5, 6: 5, 7: 6, 8: 6, 9: 6, 10: 6, 11: 6, 12: 5, 13: 4, 14: 3}
        for y, w in rows.items():
            for x in range(8 - w, 8 + w):
                edge = x in (8 - w, 7 + w) or y in (1, 14); shine = 1.5 - .09 * (x - 8 + w) - .035 * y; c = tuple(int(max(0, min(255, v * (.5 if edge else shine)))) for v in base)
                if name == "ganger": lit = (x, y) in ((5, 6), (6, 6), (5, 7), (6, 7), (10, 6), (10, 8))
                elif name == "security_drone": lit = 2 <= math.hypot(x - 7.5, y - 7.5) < 3 or math.hypot(x - 7.5, y - 7.5) < 1
                elif name == "cyberpsycho": lit = (x, y) in ((4, 6), (5, 7), (6, 7), (9, 5), (11, 6), (9, 8), (11, 9)); c = tuple(min(255, v + 120) for v in c) if x < 7 and 4 <= y <= 10 and not edge else c
                elif name == "kiln": lit = y in (7, 9, 11) and 5 <= x <= 10; c = c if y > 4 else (60, 56, 58)
                elif name == "grist": lit = y in (6, 7) and 5 <= x <= 10; c = c if y < 9 or (x + y) % 4 > 1 else (92, 90, 94)
                elif name == "vesper": lit = 3.4 <= math.hypot(x - 7.5, y - 7.5) < 4.4 and (x + y) % 5 != 0
                elif name == "kessa": lit = y == 9 and not edge; c = (46, 44, 52) if y < 6 else c
                elif name == "matron": lit = 6 <= x <= 9 and 6 <= y <= 8 or y == 11 and x % 2 == 0
                elif name == "rook": lit = x in (6, 9) and 5 <= y <= 8; c = (232, 234, 240) if 4 <= y <= 9 and 5 <= x <= 10 else c
                else: lit = (y in (6, 7) and x in (4, 5, 6, 9, 10, 11)) or (y == 6 and x in (7, 8))
                if not lit and y == 11 and not edge: c = tuple(int(v * .6) for v in c)
                im.putpixel((x, y), (light if lit else c) + (255,))
        im.save(f"{ROOT}/textures/item/{name}_spawn_egg.png"); dump(f"items/{name}_spawn_egg.json", {"model": {"type": "minecraft:model", "model": f"chromeneon:item/{name}_spawn_egg"}}); dump(f"models/item/{name}_spawn_egg.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"chromeneon:item/{name}_spawn_egg"}})

# ---- Voices ---------------------------------------------------------------------------------------------------------
def band(x, f, q):
    """Lets through what is near one pitch. f can change over time."""
    f = np.broadcast_to(f, x.shape); g = 2 * np.sin(np.pi * np.minimum(f, 7000) / SR); lo = ba = 0.0; out = np.empty(len(x)); d = 1 / q
    for i in range(len(x)): lo += g[i] * ba; hi = x[i] - lo - d * ba; ba += g[i] * hi; out[i] = ba
    return out
def voice(seconds, seed, pitch, words, rough=.3, radio=True, breath=.15):
    """Someone talking in a language that doesn't exist, through a cheap speaker. words: (start, length, loudness, how the pitch moves)."""
    q = T(seconds); n = len(q); r = np.random.default_rng(seed); level = np.zeros(n); f = np.full(n, float(pitch)); mouths = np.zeros((2, n)) + np.array([[600.], [1500.]])
    for at, long_, loud, bend in words:
        u = (q - at) / long_; on = (u >= 0) & (u < 1); level += on * np.sin(np.pi * np.clip(u, 0, 1)) ** .6 * loud; f += on * pitch * bend * (u - .3)
        a, b = r.uniform(320, 900, 2), r.uniform(1000, 2500, 2)
        for k, v in enumerate((a, b)): mouths[k] = np.where(on, v[0] + (v[1] - v[0]) * np.clip(u, 0, 1), mouths[k])
    f *= 1 + rough * .12 * low(r.normal(size=n), 40) * 8; ph = np.cumsum(f) / SR; src = (2 * (ph % 1) - 1) * (1 - breath) + breath * 2 * r.normal(size=n); src += rough * np.sign(np.sin(2 * np.pi * ph * .5)) * .5
    x = (band(src, mouths[0], 6) + .7 * band(src, mouths[1], 8) + .25 * band(src, 2900, 7)) * level
    if radio: x = np.tanh(x * 1.6); x = highpass(x, .93); x += .06 * highpass(r.normal(size=n)) * (level > .02)
    return q, x / np.abs(x).max()

def sounds():
    say = lambda name, x, peak: save_sound(f"mob/{name}", x, peak)
    # Gangers: short orders over a bad radio
    for i, (s, w) in enumerate(((91, ((0, .16, 1, -.2), (.19, .12, .8, .1), (.36, .24, 1, -.4))), (92, ((0, .22, 1, .3), (.27, .13, .8, -.2))), (93, ((0, .12, .8, 0), (.15, .12, .9, .2), (.30, .12, .8, 0), (.46, .26, 1, -.5))))): q, x = voice(.95, s, 104, w); say(f"ganger_idle_{i + 1}", x + .25 * clicks(q, s, (.80, 1800, .5)), .42)
    for i, (s, w) in enumerate(((94, ((0, .15, 1, .5), (.17, .30, 1.2, -.3))), (95, ((0, .34, 1.2, .5),)))): q, x = voice(.62, s, 138, w, .6); say(f"ganger_alert_{i + 1}", x, .7)
    q, x = voice(.9, 96, 128, ((0, .62, 1.2, -1.0),), .9); say("ganger_death", x * np.linspace(1, .5, len(q)) + .3 * after(q, .45, 7) * highpass(noise(len(q), 97)) * (np.sin(q * 190) > 0), .66)
    q, x = voice(.5, 98, 150, ((0, .34, 1.2, .8),), 1); say("ganger_lunge", x, .62)
    q, x = shot(.42, 99, .55, .95, .16, .55); say("ganger_fire", room(x, ((.069, .18), (.15, .09))), .72)
    for i in range(3): q = T(.26); n = len(q); say(f"hurt_{i + 1}", .8 * highpass(noise(n, 110 + i)) * np.exp(-q * 70) + .5 * ring(q, 0, 26, 1300 + 190 * i, 2140 + 260 * i, 3350) + .9 * np.exp(-q * 34) * np.sin(2 * np.pi * (150 - 14 * i) * q), .56)
    # The drone
    q = T(1.6); n = len(q); w = np.sin(np.pi * q / 1.6) ** .5; say("drone_hum", w * (.5 * tone(118 + 5 * np.sin(q * 5)) + .35 * tone(236 + 9 * np.sin(q * 5 + 1)) + .22 * np.sign(tone(59 + 0 * q)) + .16 * band(noise(n, 121), 900 + 200 * np.sin(q * 3), 3)) * (1 + .22 * np.sin(2 * np.pi * 27 * q)), .30)
    q = T(.72); say("drone_charge", np.minimum(1, q / .05) * (.6 * tone(420 + 1500 * (q / .72) ** 2) + .3 * tone(630 + 2260 * (q / .72) ** 2)) * (.4 + .6 * q / .72) * (.7 + .3 * np.sign(np.sin(2 * np.pi * (12 + 26 * q) * q))), .5)
    q = T(.34); n = len(q); say("drone_fire", np.exp(-q * 15) * tone(300 + 2300 * np.exp(-q * 24)) + .5 * highpass(noise(n, 122)) * np.exp(-q * 60) + .6 * np.exp(-q * 22) * tone(80 + 160 * np.exp(-q * 30)), .6)
    q = T(.3); n = len(q); say("drone_hurt", .7 * highpass(noise(n, 123)) * np.exp(-q * 60) + .5 * ring(q, 0, 20, 2210, 3170, 4430) + .4 * np.exp(-q * 14) * tone(1500 - 2600 * q), .55)
    q = T(1.1); n = len(q); say("drone_down", (.6 * tone(880 * np.exp(-q * 1.6)) + .3 * np.sign(tone(440 * np.exp(-q * 1.6)))) * np.exp(-q * 1.2) * (.6 + .4 * np.sign(np.sin(q * 90))) + .4 * highpass(noise(n, 124)) * np.exp(-q * 9), .6)
    q = T(1.0); n = len(q); say("drone_crash", np.tanh(2.2 * (1.2 * low(noise(n, 125), 900) * np.exp(-q * 6) * 3 + np.exp(-q * 9) * tone(40 + 90 * np.exp(-q * 14)))) + .4 * clicks(q, 126, (.02, 1100, 1), (.13, 1700, .7), (.22, 900, .8), (.41, 2100, .4), (.6, 1500, .25)), .85)
    # The cyberpsycho: a human voice somewhere under all that metal, with a second one a moment behind it
    def cracked(seconds, seed, pitch, words, rough):
        q, a = voice(seconds, seed, pitch, words, rough, False, .3); _, b = voice(seconds, seed, pitch * .497, words, rough, False, .2); d = int(SR * .031); x = a + .9 * np.concatenate([np.zeros(d), b[:-d]]); gate = np.repeat((np.random.default_rng(seed).random(len(q) // 900 + 1) > .13), 900)[:len(q)]; return q, np.tanh(1.8 * x) * np.where(gate, 1, .25)
    for i, (s, w) in enumerate(((131, ((0, .3, .6, 0), (.36, .2, .5, -.2), (.7, .5, .7, -.4))), (132, ((.05, .16, .5, .2), (.25, .16, .6, .2), (.45, .16, .7, .3), (.68, .6, .6, -.7))))): q, x = cracked(1.5, s, 92, w, .5); say(f"psycho_idle_{i + 1}", room(x, ((.13, .25), (.27, .15)), 1500), .48)
    q, x = cracked(1.7, 133, 150, ((0, 1.35, 1.3, .55),), 1.1); say("psycho_roar", room(np.tanh(1.6 * x + .5 * np.sin(np.pi * np.clip(q / 1.4, 0, 1)) * low(noise(len(q), 134), 500) * 4), ((.11, .3), (.25, .2), (.42, .12)), 1700), .92)
    q = T(.5); n = len(q); say("psycho_swing", sweep_noise(n, 500, 4200, .5, 135) * np.exp(-((q - .13) / .075) ** 2) + .16 * ring(q, .1, 9, 2350, 3730, 5210) + .3 * np.exp(-((q - .12) / .06) ** 2) * tone(90 + 0 * q), .74)
    q, x = shot(.4, 136, .7, .7, .2, .9); say("psycho_fire", room(x + .4 * np.exp(-q * 20) * tone(200 + 1700 * np.exp(-q * 30)), ((.077, .2),)), .78)
    q = T(1.6); n = len(q); u = q / 1.6; say("psycho_charge", u ** 1.3 * (.5 * tone(70 + 330 * u ** 2) + .35 * np.sign(tone(35 + 165 * u ** 2)) * .6 + .3 * band(noise(n, 137), 500 + 5200 * u ** 2, 3)) * (.75 + .25 * np.sin(2 * np.pi * (8 + 22 * u) * q)), .74)
    q = T(1.5); n = len(q); say("psycho_pulse", np.tanh(2 * (np.exp(-q * 3.6) * tone(34 + 150 * np.exp(-q * 7)) + .8 * sweep_noise(n, 6500, 200, .5, 138) * np.exp(-q * 4))) + .25 * np.exp(-q * 3) * tone(1900 * np.exp(-q * 2.2)) * np.sign(np.sin(q * 230)), .92)
    q, x = cracked(1.9, 139, 118, ((0, .5, 1, .4), (.55, .3, .9, -.5), (.92, .85, 1.4, .9)), 1.3); say("psycho_break", room(x + .5 * clicks(q, 140, (.08, 700, 1), (.31, 1200, .8), (.5, 500, 1), (.72, 1500, .7), (.92, 420, 1.2)) + .7 * after(q, .92, 3) * tone(38 + 60 * np.exp(-np.maximum(0, q - .92) * 5)), ((.12, .25), (.29, .15)), 1600), .95)
    q = T(1.1); n = len(q); say("psycho_slam", np.tanh(2.4 * (np.exp(-q * 6) * tone(32 + 120 * np.exp(-q * 18)) + 1.1 * low(noise(n, 141), 700) * np.exp(-q * 7) * 3)) + .3 * clicks(q, 142, (.05, 600, .8), (.16, 900, .6), (.3, 700, .4)), .95)
    # The fixer, and his phone
    for i, (s, w) in enumerate(((151, ((0, .14, 1, .1), (.16, .22, 1, -.3))), (152, ((0, .2, 1, -.1), (.24, .12, .8, .1), (.38, .28, 1, -.4))))): q, x = voice(.85, s, 88, w, .12, False, .1); say(f"fixer_hello_{i + 1}", x, .5)
    q, x = voice(.7, 153, 84, ((0, .5, .8, -.15),), .1, False, .1); say("fixer_idle", x, .32)
    q, x = voice(.62, 154, 90, ((.12, .13, .8, .1), (.28, .2, 1, -.3)), .1, False, .1); say("fixer_deal", .7 * x + .5 * sum(after(q, a, 22) * np.sin(2 * np.pi * f * q) * g for a, f, g in ((0, 1976, .6), (.07, 2637, .8))), .5)
    q = T(1.5); x = np.zeros(len(q))
    for at in (0, .62): on = (q >= at) & (q < at + .4); x += on * np.minimum(1, (q - at) / .01) * (np.sin(2 * np.pi * 440 * q) + np.sin(2 * np.pi * 480 * q)) * .5 * (.8 + .2 * np.sign(np.sin(2 * np.pi * 20 * q)))
    save_sound("item/phone_call", np.tanh(1.5 * x) + .5 * clicks(q, 155, (1.2, 1500, .8)), .4)

    path = f"{ROOT}/sounds.json"; book = json.load(open(path))
    def entry(event, subtitle, *files, folder="mob"): book[event] = {"subtitle": f"subtitles.chromeneon.{subtitle}", "sounds": [f"chromeneon:{folder}/{f}" for f in files]}
    entry("mob.hurt", "chrome_hurt", "hurt_1", "hurt_2", "hurt_3"); entry("mob.ganger.idle", "ganger", "ganger_idle_1", "ganger_idle_2", "ganger_idle_3"); entry("mob.ganger.alert", "ganger.alert", "ganger_alert_1", "ganger_alert_2"); entry("mob.ganger.lunge", "ganger.alert", "ganger_lunge"); entry("mob.ganger.death", "ganger.death", "ganger_death"); entry("mob.ganger.fire", "gunshot", "ganger_fire")
    for a, b in (("hum", "drone"), ("charge", "drone.charge"), ("fire", "drone.fire"), ("hurt", "chrome_hurt"), ("down", "drone.down"), ("crash", "drone.down")): entry(f"mob.drone.{a}", b, f"drone_{a}")
    entry("mob.psycho.idle", "psycho", "psycho_idle_1", "psycho_idle_2")
    for a, b in (("roar", "psycho.roar"), ("swing", "psycho.swing"), ("fire", "gunshot"), ("charge", "psycho.charge"), ("pulse", "psycho.pulse"), ("break", "psycho.roar"), ("slam", "psycho.slam")): entry(f"mob.psycho.{a}", b, f"psycho_{a}")
    entry("mob.fixer.hello", "fixer", "fixer_hello_1", "fixer_hello_2"); entry("mob.fixer.idle", "fixer", "fixer_idle"); entry("mob.fixer.deal", "fixer", "fixer_deal"); entry("item.burner_phone.call", "phone", "phone_call", folder="item")
    json.dump(book, open(path, "w"), indent=1)

if __name__ == "__main__": skeletons(); items(); eggs(); sounds(); print("people done")
