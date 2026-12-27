"""What Sable Rook needs besides his body: voice and weapon sounds, the item files of his contract and of the arms he can leave behind. Run: python3 tools/make_rook.py"""
import json, os
import numpy as np
from make_assets import ROOT, save_sound, tone
from make_machines import key, noise, highpass
from make_weapons import T, after, low, room
from make_people import BONES, IO, dump, item, ring, voice
from make_more import sway

def items():
    place = lambda p: [round(8 - p[0], 4), round(p[1] - 8, 4), round(p[2] - 8, 4)]
    BONES["item/black_contract"] = [{"name": "root", "pivot": [0, 0, 0]}, {"name": "core", "pivot": place((5.0, 12.9, 7.0)), "parent": "root"}]
    BONES["item/rook_arms"] = [{"name": "root", "pivot": [0, 0, 0]}, *({"name": f"arm_{i}", "pivot": place((x, 9.4, 8.2)), "parent": "root"} for i, x in enumerate((5.6, 10.4)))]
    json.dump(BONES, open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "blender/bones.json"), "w"))
    item("black_contract", {"root": {"rotation": {"0.0": key([0, -7, 0]), "1.8": key([0, 7, 0], IO), "3.6": key([0, -7, 0], IO)}}}, [12, 205, -8], 3.6, .98)
    item("rook_arms", {f"arm_{i}": {"rotation": {"0.0": key([0, 0, 0]), "1.7": key([0, 0, s * 5], IO), "3.4": key([0, 0, 0], IO)}} for i, s in ((0, 1), (1, -1))}, [12, 204, 0], 3.4, .92, (0, -.2))

def sounds():
    say = lambda name, x, peak: save_sound(f"mob/rook_{name}", x, peak); bell = lambda q, at, f, k=2.2: sum(after(q, at, k * (1 + i * .7)) * np.sin(2 * np.pi * f * r * q) * g for i, (r, g) in enumerate(((1, 1), (2.76, .6), (5.4, .3), (8.9, .14))))
    # A calm voice behind a mask, with a cold bell under it
    for i, w in enumerate((((0, .34, .8, -.15), (.42, .2, .7, 0), (.7, .5, .8, -.3)), ((0, .2, .7, .1), (.26, .5, .8, -.3)))): q, x = voice(1.4, 501 + i, 71, w, .08, False, .22); say(f"idle_{i + 1}", room(low(x, 1500) * 2, ((.09, .3), (.21, .2)), 1300), .42)
    q = T(3.2); say("arrives", bell(q, 0, 98, 1.0) + .8 * bell(q, .9, 73, .9) + .25 * after(q, 0, 1.2) * low(noise(len(q), 503), 260) * 4, .85)
    q = T(1.5); u = q / 1.5; say("aim", np.minimum(1, q / .1) * (.5 * tone(240 + 900 * u ** 2.2) + .25 * tone(481 + 1804 * u ** 2.2)) * (.55 + .45 * np.sign(np.sin(2 * np.pi * (5 + 16 * u) * q))) * (q < 1.38) * .8, .42)
    q = T(1.4); say("shot", np.tanh(2.4 * (after(q, 0, 26) * highpass(noise(len(q), 505)) + 1.2 * after(q, 0, 5) * tone(46 + 260 * np.exp(-q * 16)) + .6 * after(q, 0, 9) * low(noise(len(q), 506), 900) * 3)) + .35 * after(q, .02, 3.2) * tone(2600 * np.exp(-q * 1.4)) * .5 + .25 * bell(q, .02, 196, 3), .9)
    q = T(1.1); say("castle", bell(q, 0, 294, 4) * .7 + bell(q, .28, 392, 4) * .7 + bell(q, .56, 587, 4) * .8, .6)
    q = T(.9); say("swap", after(q, .02, 9) * highpass(noise(len(q), 507)) * .7 + np.minimum(1, q / .02) * np.exp(-q * 6) * tone(1300 * np.exp(-q * 5) + 90) + .7 * bell(q, .05, 147, 4), .75)
    q = T(2.9); u = q / 2.8; say("lanes", sum(bell(q, at, f, 6) * .5 for at, f in ((0, 196), (.7, 233), (1.4, 277), (1.95, 330), (2.35, 392), (2.6, 440))) + .3 * u ** 2 * tone(60 + 60 * u) * (q < 2.8), .62)
    q, x = voice(2.4, 509, 66, ((0, .5, 1, -.2), (.7, .4, .8, -.3), (1.3, .8, .7, -.7)), .3, False, .3); say("death", room(x * np.linspace(1, .4, len(q)) + .7 * bell(q, .1, 98, 1.1) + .5 * bell(q, 1.2, 65, 1.1), ((.12, .3), (.3, .2)), 1500), .8)
    path = f"{ROOT}/sounds.json"; book = json.load(open(path))
    for event, subtitle, *files in (("idle", "rook", "idle_1", "idle_2"), ("arrives", "rook.arrives", "arrives"), ("aim", "rook.aim", "aim"), ("shot", "rook.shot", "shot"), ("castle", "rook.castle", "castle"), ("swap", "rook.swap", "swap"), ("lanes", "rook.lanes", "lanes"), ("death", "rook", "death")):
        book[f"mob.rook.{event}"] = {"subtitle": f"subtitles.chromeneon.{subtitle}", "sounds": [f"chromeneon:mob/rook_{f}" for f in files]}
    json.dump(book, open(path, "w"), indent=2)

if __name__ == "__main__": items(); sounds(); print("rook made")
