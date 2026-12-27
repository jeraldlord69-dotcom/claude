"""Voices and sounds of the bosses of the small places. Their looks are in make_npcs.py, their homes in make_buildings.py. Run: python3 tools/make_keepers.py"""
import json
import numpy as np
from make_assets import ROOT, save_sound, tone
from make_machines import noise, highpass
from make_weapons import T, after, low, room, clicks
from make_people import ring, voice

def sounds():
    say = lambda name, x, peak: save_sound(f"mob/{name}", x, peak); hiss = lambda q, seed: noise(len(q), seed)
    q, x = voice(1.5, 601, 58, ((0, .4, .9, -.2), (.5, .5, .8, -.35)), .35, False, .3); say("grist_idle", room(low(x, 1300) * 2 + .15 * clicks(q, 602, (.9, 500, 1), (1.05, 420, .8)), ((.1, .2),), 1200), .55)
    q, x = voice(2.4, 603, 52, ((0, .6, 1, -.2), (.8, 1.0, .8, -.6)), .45, False, .3); say("grist_death", room(x * np.linspace(1, .4, len(q)) + .5 * clicks(q, 604, (1.5, 420, 1), (1.6, 700, .8), (1.75, 300, 1), (1.95, 520, .7)), ((.12, .3), (.3, .15)), 1300), .85)
    for i, w in enumerate((((0, .3, .7, .1), (.38, .5, .7, -.1)), ((0, .7, .7, -.05),))): q, x = voice(1.4, 611 + i, 176, w, .05, False, .5); say(f"vesper_idle_{i + 1}", room(x * (.55 + .45 * np.sign(np.sin(2 * np.pi * 23 * q))) + .2 * after(q, .1, 3) * tone(np.full(len(q), 1240.)) * np.sin(2 * np.pi * 7 * q), ((.07, .35), (.16, .25)), 2600), .4)
    q, x = voice(2.6, 615, 170, ((0, .5, 1, .2), (.6, 1.4, .9, -.9)), .2, False, .5); say("vesper_death", room(x * (.6 + .4 * np.sign(np.sin(2 * np.pi * (30 - 9 * q) * q))) + .5 * np.exp(-q * 1.4) * tone(900 * np.exp(-q * 1.3) + 40), ((.1, .35), (.23, .25)), 2400), .7)
    q, x = voice(1.1, 621, 168, ((0, .35, .6, -.1), (.45, .3, .6, -.2)), .08, False, .25); say("kessa_idle", room(x, ((.12, .2),), 2200), .34)
    q, x = voice(2.0, 622, 160, ((0, .4, .9, -.1), (.6, .9, .6, -.5)), .2, False, .3); say("kessa_death", room(x + .35 * ring(q, .9, 4, 1480, 2230, 3710), ((.14, .3), (.31, .2)), 2200), .62)
    q = T(1.6); say("matron_idle", (.5 + .5 * np.sin(2 * np.pi * 3 * q)) * (tone(np.full(len(q), 92.)) + .5 * tone(np.full(len(q), 185.))) * np.sin(np.pi * q / 1.6) * .6 + .3 * sum(after(q, at, 26) * tone(np.full(len(q), f)) for at, f in ((.4, 880.), (.52, 1175.), (1.0, 880.))), .42)
    q = T(3.0); say("matron_death", np.exp(-q * .9) * tone(300 * np.exp(-q * 1.1) + 30) + .6 * low(hiss(q, 631), 900) * after(q, 1.2, 2.2) * 3 + .5 * clicks(q, 632, (.3, 900, 1), (.55, 600, .8), (.9, 1400, .7), (1.25, 300, 1)), .85)
    q = T(1.5); say("keeper_quake", np.tanh(2.2 * (after(q, 0, 5) * tone(34 + 120 * np.exp(-q * 13)) * 1.3 + after(q, 0, 16) * low(hiss(q, 641), 1100) * 3 + .5 * after(q, .05, 3.2) * low(hiss(q, 642), 240) * 5)) + .25 * ring(q, 0, 7, 311, 497, 760), .95)
    q = T(2.0); u = q / 2; say("keeper_magnet", np.sin(np.pi * np.minimum(1, u * 1.02)) ** .5 * (np.sign(np.sin(2 * np.pi * 50 * q)) * .25 + tone(np.full(len(q), 100.)) * .6 + tone(np.full(len(q), 151.)) * .4) * (.8 + .2 * np.sin(2 * np.pi * 9 * q)), .6)
    q = T(1.4); u = np.minimum(1, q / 1.35); say("keeper_marked", u ** 1.4 * (.5 * tone(260 + 620 * u ** 2) + .3 * tone(390 + 930 * u ** 2)) * (.6 + .4 * np.sign(np.sin(2 * np.pi * (4 + 14 * u) * q))) * (q < 1.35), .34)
    q = T(.8); say("keeper_blast", np.tanh(2 * (after(q, 0, 9) * tone(60 + 300 * np.exp(-q * 22)) + after(q, 0, 16) * low(hiss(q, 651), 1800) * 2.4 + .5 * after(q, 0, 40) * highpass(hiss(q, 652)))), .8)
    q = T(.9); say("keeper_jolt", np.tanh(1.8 * (after(q, 0, 10) * np.sign(np.sin(2 * np.pi * (180 + 900 * np.exp(-q * 18)) * q)) * .5 + after(q, 0, 22) * highpass(hiss(q, 661)) + .7 * after(q, 0, 8) * tone(70 + 200 * np.exp(-q * 14)))), .8)
    q = T(1.0); say("keeper_iai", .8 * ring(q, .02, 3.4, 1975, 2960, 4440, 5920) + .3 * after(q, 0, 40) * highpass(hiss(q, 671)), .5)
    q = T(1.6); say("keeper_stance", .7 * ring(q, .0, 2.0, 392, 588, 1180) + .25 * np.sin(np.pi * q / 1.6) * low(hiss(q, 681), 700) * 2, .5)
    q = T(2.5); e = np.minimum(1, q / .08) * np.minimum(1, (2.5 - q) / .3); say("keeper_sweep", e * (np.sign(np.sin(2 * np.pi * 88 * q)) * .28 + .5 * tone(np.full(len(q), 176.)) + .3 * tone(480 + 30 * np.sin(2 * np.pi * 6 * q)) + .5 * highpass(hiss(q, 691)) * (.5 + .5 * np.sin(2 * np.pi * 31 * q))), .7)
    q = T(.5); say("keeper_shielded", ring(q, 0, 11, 660, 990, 1490) + .4 * after(q, 0, 30) * highpass(hiss(q, 695)), .55)
    path = f"{ROOT}/sounds.json"; book = json.load(open(path)); put = lambda event, sub, *files: book.__setitem__(f"mob.{event}", {"subtitle": f"subtitles.chromeneon.{sub}", "sounds": [f"chromeneon:mob/{f}" for f in files]})
    for who in ("grist", "vesper", "kessa", "matron"): put(f"{who}.idle", who, *(("vesper_idle_1", "vesper_idle_2") if who == "vesper" else (f"{who}_idle",))); put(f"{who}.death", f"{who}.death", f"{who}_death")
    for k in ("quake", "magnet", "marked", "blast", "jolt", "iai", "stance", "sweep", "shielded"): put(f"keeper.{k}", f"keeper.{k}", f"keeper_{k}")
    json.dump(book, open(path, "w"), indent=2)

if __name__ == "__main__": sounds(); print("keepers made")
