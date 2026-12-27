"""Ashwing's shard and her sounds, for 0.20.0. The shapes are in blender/design_guest.py, the words in guest_texts.py.
Run after blender/paint.py: python3 tools/make_guest.py. Then blender/icons.py ashwing_shard."""
import json, math, os
import numpy as np
from make_assets import ROOT, save_sound, tone
from make_machines import key, noise, highpass
from make_weapons import T, after, low, room, clicks
from make_people import IO, item
from make_arsenal import box

def items():
    name, turn = "ashwing_shard", [12, 205, -8]; k, m = box(name, turn, 14.8); item(name, {"root": {"rotation": {"0.0": key([0, 0, 0]), "2.4": key([0, 10, 0], IO), "4.8": key([0, 0, 0], IO)}, "position": {"0.0": key([0, 0, 0]), "2.4": key([0, .35, 0], IO), "4.8": key([0, 0, 0], IO)}}}, turn, 4.8, round(float(k), 3), tuple(round(float(v), 2) for v in m))
    path = f"{ROOT}/models/item/{name}.json"; model = json.load(open(path))
    for side in ("right", "left"): model["display"][f"firstperson_{side}hand"] = {"rotation": [6, 190, 0], "translation": [.2, 4.4, -1.4], "scale": [.62] * 3}; model["display"][f"thirdperson_{side}hand"] = {"rotation": [0, 0, 0], "translation": [0, 1.8, -.6], "scale": [.5] * 3}
    model["display"]["ground"] = {"translation": [0, 2, 0], "scale": [.5] * 3}; model["display"]["fixed"] = {"rotation": [0, 180, 0], "scale": [1, 1, 1]}; json.dump(model, open(path, "w"), indent=1)

def bodies():
    """The files that say where the hinges are."""
    G = f"{ROOT}/geckolib/models"; bones = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "blender", "bones.json"))); base = json.load(open(f"{G}/body/tendon_leg.geo.json"))
    for n in ("item/ashwing", "body/lamp_chest", "body/lamp_head", "body/lamp_arm", "body/lamp_leg"):
        g = base["minecraft:geometry"][0]; g["description"]["identifier"] = "geometry." + n.split("/")[1]; g["bones"] = [{**b, "cubes": []} for b in bones[n]]; json.dump(base, open(f"{G}/{n}.geo.json", "w"), indent=1)

def sounds():
    hiss = lambda q, seed: noise(len(q), seed); os.makedirs(f"{ROOT}/sounds/guest", exist_ok=True); say = lambda n, x, peak: save_sound(f"guest/{n}", x, peak)
    bell = lambda q, at, f, k: after(q, at, k) * (tone(np.full(len(q), f)) + .42 * tone(np.full(len(q), f * 2.76)) + .2 * tone(np.full(len(q), f * 5.4))); wings = lambda q, rate: (.5 + .5 * np.sin(2 * np.pi * rate * q)) ** 3
    metal = lambda q, at, f, k: sum(after(q, at, k * w) * tone(np.full(len(q), f * r)) * g for r, w, g in ((1, 1, 1), (1.52, 1.3, .7), (2.31, 1.7, .55), (3.17, 2.4, .4)))
    q = T(2.0); say("enter", room(np.minimum(1, q / .1) * np.exp(-q * 1.8) * wings(q, 15) * low(hiss(q, 951), 1900) * 2.2 + .45 * bell(q, .1, 392., 2.6) + .4 * bell(q, .38, 587., 2.6) + .35 * bell(q, .66, 784., 2.4), ((.13, .3),), 3200), .6)
    q = T(1.5); say("leave", np.exp(-q * 2.6) * wings(q, 13 - 5 * q) * low(hiss(q, 952), 1600) * 2 + .4 * bell(q, .02, 587., 3) + .4 * bell(q, .28, 392., 3), .5)
    q = T(1.5); say("spark", room(np.tanh(1.5 * (after(q, 0, 7) * np.sign(np.sin(2 * np.pi * (260 + 900 * np.exp(-q * 8)) * q)) * .5 * wings(q, 31) + .5 * after(q, .04, 9) * highpass(hiss(q, 953)) + .5 * bell(q, .06, 523., 4))), ((.11, .3),), 3000), .7)
    q = T(1.8); say("overdrive", np.tanh(1.5 * (np.minimum(1, q / .5) * np.exp(-np.maximum(0, q - .55) * 4) * tone(90 + 320 * np.minimum(q, .6) ** 2 * 2.6) + .4 * np.minimum(1, q / .5) * np.exp(-np.maximum(0, q - .55) * 6) * low(hiss(q, 954), 2200) + .6 * bell(q, .55, 659., 3))), .7)
    q = T(1.9); rise = np.minimum(1, q / 1.3); say("pull", np.tanh(1.7 * (rise ** 1.5 * np.exp(-np.maximum(0, q - 1.45) * 18) * (tone(46 + 50 * rise) * (.7 + .3 * np.sin(2 * np.pi * (7 + 9 * rise) * q)) + .4 * low(hiss(q, 955), 900) * 2) + .3 * clicks(q, 956, (.3, 900, .5), (.55, 1300, .5), (.8, 1050, .6), (1.0, 1600, .7), (1.15, 1200, .7), (1.3, 1900, .8)))), .8)
    q = T(1.7); say("slam", np.tanh(1.9 * (after(q, 0, 6) * tone(38 + 70 * np.exp(-q * 13)) * 1.3 + after(q, 0, 15) * low(hiss(q, 957), 700) * 3.4 + .3 * metal(q, .01, 214., 4) + .3 * clicks(q, 958, (.12, 1300, .6), (.21, 900, .5), (.33, 1700, .4), (.47, 1100, .3)))), .9)
    q = T(.6); say("throw", np.exp(-((q - .09) / .06) ** 2) * low(hiss(q, 959), 1500) * 2.2 + .3 * metal(q, .01, 480., 14), .5)
    q = T(.9); say("clang_1", np.tanh(1.6 * (.7 * metal(q, 0, 330., 7) + after(q, 0, 40) * low(hiss(q, 960), 2400) * 2 + after(q, 0, 18) * tone(80 + 60 * np.exp(-q * 30)))), .65); say("clang_2", np.tanh(1.6 * (.7 * metal(q, 0, 287., 8) + after(q, 0, 34) * low(hiss(q, 961), 2000) * 2 + after(q, 0, 18) * tone(76 + 50 * np.exp(-q * 30)))), .65)
    q = T(.5); say("cut", np.exp(-((q - .06) / .04) ** 2) * highpass(hiss(q, 962)) + .5 * np.exp(-((q - .09) / .06) ** 2) * low(hiss(q, 963), 2400) + .16 * bell(q, .05, 1568., 12), .5)
    q = T(2.1); say("takeover", room(np.tanh(1.3 * (np.minimum(1, q / .3) * np.exp(-q * 1.5) * (tone(np.full(len(q), 98.)) + .7 * tone(np.full(len(q), 103.5))) + np.exp(-q * 2) * wings(q, 19) * low(hiss(q, 964), 2300) * 1.6 + .4 * bell(q, .12, 311., 2.6) + .35 * bell(q, .4, 370., 2.6))), ((.17, .35),), 2600), .7)
    q = T(2.6); say("build", np.tanh(1.7 * (.5 * sum(metal(q, at, f, 9) for at, f in ((.05, 520.), (.25, 390.), (.42, 610.), (.6, 330.), (.76, 450.), (.92, 270.))) + 1.0 * metal(q, 1.15, 120., 2.6) + after(q, 1.15, 7) * tone(40 + 60 * np.exp(-np.maximum(0, q - 1.15) * 11)) * 1.3 + after(q, 1.15, 14) * low(hiss(q, 965), 800) * 3 + .35 * np.minimum(1, np.maximum(0, q - 1.3) / .3) * np.exp(-np.maximum(0, q - 1.5) * 2.5) * low(hiss(q, 966), 420) * 3)), .9)
    q = T(.7)
    for i, (a, b) in enumerate(((784., 988.), (988., 880.), (880., 1175.))): say(f"voice_{i + 1}", .5 * bell(q, 0, a, 9) + .45 * bell(q, .11, b, 8) + np.exp(-q * 7) * wings(q, 22) * low(hiss(q, 967 + i), 2600) * .7, .4)
    path = f"{ROOT}/sounds.json"; book = json.load(open(path)); put = lambda e, *f: book.__setitem__(f"guest.{e}", {"subtitle": f"subtitles.chromeneon.guest.{e}", "sounds": [f"chromeneon:guest/{n}" for n in f]})
    for e in ("enter", "leave", "spark", "overdrive", "pull", "slam", "throw", "cut", "takeover", "build"): put(e, e)
    put("clang", "clang_1", "clang_2"); put("voice", "voice_1", "voice_2", "voice_3"); json.dump(book, open(path, "w"), indent=2)

if __name__ == "__main__": items(); bodies(); sounds(); print("guest made")
