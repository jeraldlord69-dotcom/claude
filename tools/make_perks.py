"""The throwing knife, and the sounds of perks, for 0.19.0. Its shape is in blender/design_perks.py.
Run after blender/paint.py: python3 tools/make_perks.py. Then blender/icons.py throwing_knife."""
import json, math, os
import numpy as np
from make_assets import ROOT, save_sound, tone
from make_machines import key, noise, highpass
from make_weapons import T, after, low, room, clicks
from make_people import IO, item
from make_arsenal import box

def items():
    name, turn = "throwing_knife", [8, 200, -42]; k, m = box(name, turn, 15.2); item(name, {"root": {"rotation": {"0.0": key([0, 0, 0])}}}, turn, 1, round(float(k), 3), tuple(round(float(v), 2) for v in m))
    path = f"{ROOT}/models/item/{name}.json"; model = json.load(open(path))
    for side, s in (("right", 1), ("left", -1)):
        model["display"][f"firstperson_{side}hand"] = {"rotation": [-28, 100 * s, 14 * s], "translation": [.4, 4.6, -1.0], "scale": [.72] * 3}; model["display"][f"thirdperson_{side}hand"] = {"rotation": [-64, 90 * s, 0], "translation": [0, 3.2, 1.2], "scale": [.62] * 3}
    model["display"]["ground"] = {"translation": [0, 2, 0], "scale": [.5] * 3}; model["display"]["fixed"] = {"rotation": [0, 180, 0], "scale": [1, 1, 1]}; json.dump(model, open(path, "w"), indent=1)

def sounds():
    hiss = lambda q, seed: noise(len(q), seed); os.makedirs(f"{ROOT}/sounds/perk", exist_ok=True); say = lambda n, x, peak: save_sound(f"perk/{n}", x, peak); ring = lambda q, at, f, k: after(q, at, k) * (tone(np.full(len(q), f)) + .5 * tone(np.full(len(q), f * 2.76)))
    q = T(.45); say("throw", np.exp(-((q - .07) / .045) ** 2) * highpass(hiss(q, 901)) + .5 * np.exp(-((q - .1) / .07) ** 2) * low(hiss(q, 902), 1800) * 2 + .1 * ring(q, .02, 2900., 18), .5)
    q = T(.6); say("stick", clicks(q, 903, (.0, 1500, 1), (.008, 700, 1)) + .5 * after(q, 0, 40) * low(hiss(q, 904), 900) * 3 + .22 * ring(q, .01, 1850., 13), .55)
    q = T(1.5); say("finisher", room(np.tanh(1.5 * (after(q, .05, 5) * tone(52 + 90 * np.exp(-q * 14)) * 1.3 + np.exp(-((q - .05) / .035) ** 2) * highpass(hiss(q, 905)) * 1.2 + .3 * ring(q, .07, 1240., 5) + after(q, .06, 16) * low(hiss(q, 906), 1200) * 2.4)), ((.09, .25), (.21, .12)), 2600), .9)
    q = T(1.1); say("obliterate", np.tanh(2 * (after(q, 0, 9) * low(hiss(q, 907), 520) * 4 + after(q, 0, 7) * tone(44 + 70 * np.exp(-q * 12)) + clicks(q, 908, (.03, 800, .6), (.07, 560, .7), (.12, 900, .5), (.19, 640, .4)))), .9)
    q = T(.4); say("bash", np.tanh(1.8 * (after(q, 0, 20) * tone(90 + 110 * np.exp(-q * 30)) + after(q, 0, 38) * low(hiss(q, 909), 1700) * 2 + .25 * clicks(q, 910, (.0, 1300, 1)))), .7)
    q = T(.7); say("slide", np.minimum(1, q / .04) * np.exp(-q * 4.5) * (low(hiss(q, 911), 1300) * 2 + .3 * highpass(hiss(q, 912))), .45)
    q = T(.9); say("bolt", np.tanh(1.5 * (after(q, 0, 10) * np.sign(np.sin(2 * np.pi * (180 + 1500 * np.exp(-q * 16)) * q)) * .6 + after(q, 0, 22) * highpass(hiss(q, 913)) + .5 * after(q, .02, 6) * tone(70 + 300 * np.exp(-q * 9)))), .6)
    path = f"{ROOT}/sounds.json"; book = json.load(open(path)); put = lambda event, sub, f: book.__setitem__(event, {"subtitle": f"subtitles.chromeneon.{sub}", "sounds": [f"chromeneon:perk/{f}"]})
    for e in ("finisher", "obliterate", "bash", "slide", "bolt"): put(f"perk.{e}", e, e)
    put("weapon.knife.throw", "knife.throw", "throw"); put("weapon.knife.stick", "knife.stick", "stick"); json.dump(book, open(path, "w"), indent=2)

if __name__ == "__main__": items(); sounds(); print("perks made")
