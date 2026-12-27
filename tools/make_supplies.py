"""Grenades, medicine, boosters and street food of 0.18.0: item files and sounds. Their shapes are in blender/design_supplies.py.
Run after blender/paint.py: python3 tools/make_supplies.py. Then blender/icons.py for the same items."""
import json, math, os
import numpy as np
from PIL import Image, ImageDraw
from make_assets import ROOT, save_sound, tone
from make_machines import key, noise, highpass
from make_weapons import T, after, low, room, clicks
from make_people import IO, dump, item
from make_arsenal import box
GRENADES = ("frag_grenade", "flash_grenade", "emp_grenade", "fire_grenade", "smoke_grenade", "seeker_grenade")
MEDICINE = ("first_aid", "slow_fix", "health_booster", "ram_jolt", "sprint_booster", "red_haze")
FOOD = ("noodle_cup", "street_burger", "volt_cola", "street_skewer")
TURN = {"seeker_grenade": [18, 222, 14], "slow_fix": [12, 205, -40], "street_skewer": [12, 205, -42], "first_aid": [12, 228, 0], "street_burger": [16, 215, 0]}

def items():
    sway = {"root": {"rotation": {"0.0": key([0, 0, 0]), "2.2": key([0, 8, 0], IO), "4.4": key([0, 0, 0], IO)}}}
    for name in (*GRENADES, *MEDICINE, *FOOD):
        turn = TURN.get(name, [14, 210, -10]); k, m = box(name, turn, 14.8); item(name, sway, turn, 4.4, round(float(k), 3), tuple(round(float(v), 2) for v in m))
        path = f"{ROOT}/models/item/{name}.json"; model = json.load(open(path)); size = .62 if name in GRENADES else .56 if name in FOOD else .5
        for side in ("right", "left"):
            model["display"][f"firstperson_{side}hand"] = {"rotation": [4, 200, 0], "translation": [.2, 4.2, -1.4], "scale": [size] * 3}; model["display"][f"thirdperson_{side}hand"] = {"rotation": [0, 0, 0], "translation": [0, 1.6, -.6], "scale": [size * .8] * 3}
        model["display"]["ground"] = {"translation": [0, 2, 0], "scale": [.5] * 3}; model["display"]["fixed"] = {"rotation": [0, 180, 0], "scale": [1, 1, 1]}; json.dump(model, open(path, "w"), indent=1)

def effect():
    """The sign of Red Haze: a hot star."""
    im = Image.new("RGBA", (18 * 8, 18 * 8)); d = ImageDraw.Draw(im); c = 72
    for r, colour in ((62, (120, 20, 12, 255)), (50, (232, 66, 34, 255)), (28, (255, 176, 88, 255))): d.polygon([(c + (r if i % 2 == 0 else r * .45) * math.sin(math.tau * i / 10), c + 4 - (r if i % 2 == 0 else r * .45) * math.cos(math.tau * i / 10)) for i in range(10)], fill=colour)
    im.resize((18, 18), Image.LANCZOS).save(f"{ROOT}/textures/mob_effect/red_haze.png")

def sounds():
    hiss = lambda q, seed: noise(len(q), seed); os.makedirs(f"{ROOT}/sounds/supply", exist_ok=True); say = lambda n, x, peak: save_sound(f"supply/{n}", x, peak)
    q = T(.4); say("pin", clicks(q, 801, (.0, 2600, .8), (.03, 3900, .6), (.17, 1500, 1), (.19, 2700, .5)) + .3 * after(q, .02, 14) * tone(np.full(len(q), 3100.)), .5)
    q = T(.28); say("bounce_1", clicks(q, 802, (.0, 900, 1), (.012, 1900, .5)) + .4 * after(q, 0, 30) * tone(np.full(len(q), 620.)), .5); say("bounce_2", clicks(q, 803, (.0, 760, 1), (.02, 1600, .4)) + .4 * after(q, 0, 26) * tone(np.full(len(q), 540.)), .5)
    q = T(1.9); say("flash", np.tanh(3 * (after(q, 0, 30) * highpass(hiss(q, 804)) + after(q, 0, 14) * low(hiss(q, 805), 2400) * 2)) + .22 * np.minimum(1, q / .05) * np.exp(-q * 1.9) * tone(np.full(len(q), 3300.)), .9)
    q = T(1.6); say("emp", np.tanh(1.6 * (after(q, 0, 6) * tone(900 * np.exp(-q * 9) + 45) + .5 * after(q, .03, 4) * np.sign(np.sin(2 * np.pi * (70 + 500 * np.exp(-q * 5)) * q)) * (.5 + .5 * np.sin(2 * np.pi * 37 * q)) + .5 * after(q, .02, 9) * highpass(hiss(q, 806)))), .85)
    q = T(1.8); say("fire", clicks(q, 807, (.0, 3200, 1), (.02, 4400, .8), (.05, 3700, .5)) * .6 + np.minimum(1, q / .06) * np.exp(-q * 2.1) * low(hiss(q, 808), 700) * 4 + .35 * after(q, .04, 5) * highpass(hiss(q, 809)), .85)
    q = T(3.2); say("smoke", np.minimum(1, q / .03) * np.exp(-q * 1.1) * (highpass(hiss(q, 810)) * .7 + low(hiss(q, 811), 1500)) + .8 * after(q, 0, 30) * tone(np.full(len(q), 170.)), .55)
    q = T(.7); say("seek", sum(after(q, at, 24) * tone(np.full(len(q), f)) for at, f in ((0, 1250.), (.09, 1560.), (.18, 1960.))) + .5 * np.minimum(1, q / .2) * np.exp(-q * 3) * low(hiss(q, 812), 1800), .5)
    q = T(1.0); say("inhale", clicks(q, 813, (.0, 1200, .8), (.05, 700, .6)) * .7 + np.exp(-((q - .42) / .2) ** 2) * (highpass(hiss(q, 814)) * .5 + low(hiss(q, 815), 2600)), .5)
    q = T(.8); say("inject", clicks(q, 816, (.0, 1700, .7), (.22, 900, 1)) + .5 * np.exp(-((q - .4) / .13) ** 2) * highpass(hiss(q, 817)), .5)
    q = T(1.2); say("boost", room(.6 * after(q, 0, 9) * tone(56 + 60 * np.exp(-q * 9)) + .6 * after(q, .32, 9) * tone(56 + 60 * np.exp(-np.maximum(0, q - .32) * 9)) + .18 * np.minimum(1, q / .5) * np.exp(-q * 2) * tone(420 + 380 * q), ((.1, .25),), 2400), .6)
    path = f"{ROOT}/sounds.json"; book = json.load(open(path)); put = lambda event, sub, *files: book.__setitem__(event, {"subtitle": f"subtitles.chromeneon.{sub}", "sounds": [f"chromeneon:supply/{f}" for f in files]})
    for e in ("pin", "flash", "emp", "fire", "smoke", "seek"): put(f"weapon.grenade.{e}", f"grenade.{e}", e)
    put("weapon.grenade.bounce", "grenade.bounce", "bounce_1", "bounce_2")
    for e in ("inhale", "inject", "boost"): put(f"item.{e}", e, e)
    json.dump(book, open(path, "w"), indent=2)

if __name__ == "__main__": items(); effect(); sounds(); print("supplies made")
