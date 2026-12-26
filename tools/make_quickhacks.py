"""What the quickhacks need besides their shape and texture: model and item files, and all hacking sounds. Run: python3 tools/make_quickhacks.py"""
import json, os
import numpy as np
from make_assets import ROOT, save_sound
from make_machines import noise, highpass
from make_weapons import T, after, low
from make_people import dump, item, ring
from make_more import sway
from blender.quickhacks_groups import GROUPS

def items():
    for group in ("combat", "control", "covert", "ultimate"):
        item(f"quickhack_{group}", sway("root", [0, -7, 0], [0, 7, 0], 4.0), [10, 202, -8], 4.0, 1.02, (0, -.55 if group == "ultimate" else -.1)); os.remove(f"{ROOT}/items/quickhack_{group}.json")
    for hack, group in GROUPS.items(): dump(f"items/hack_{hack}.json", {"model": {"type": "minecraft:special", "base": f"chromeneon:item/quickhack_{group}", "model": {"type": "geckolib:geckolib"}}})

def sounds():
    square = lambda q, f: np.sign(np.sin(2 * np.pi * f * q)); burst = lambda q, fs, gap, k: sum(after(q, i * gap, k) * square(q, f) for i, f in enumerate(fs))
    q = T(.75); save_sound("hack/combat", .5 * burst(q, (1320, 990, 1760, 660, 880, 330), .04, 26) + .8 * after(q, .24, 9) * highpass(noise(len(q), 401)) * (np.sin(2 * np.pi * 47 * q) > -.1) + .7 * after(q, .22, 7) * np.sin(2 * np.pi * (150 * q - 60 * q * q)), .6)
    q = T(.7); save_sound("hack/control", .45 * burst(q, (520, 520, 1040, 390, 260), .055, 24) + .9 * after(q, .27, 8) * np.sin(2 * np.pi * (420 * q - 330 * q * q)) + ring(q, .3, 11, 262, 393), .6)
    q = T(.7); save_sound("hack/covert", .22 * burst(q, (1760, 2093, 2637), .06, 30) + .5 * ring(q, .05, 7, 880, 1318) + .4 * ring(q, .2, 6, 659, 1760) + .12 * after(q, 0, 6) * highpass(noise(len(q), 402)), .45)
    q = T(1.3); sweep = np.clip(q / .34, 0, 1); save_sound("hack/ultimate", .45 * burst(q, (330, 440, 660, 880, 1320, 1760, 2640), .05, 20) + 1.1 * after(q, .36, 3.6) * np.sin(2 * np.pi * (96 * q - 26 * q * q)) + .6 * after(q, .36, 5) * highpass(noise(len(q), 403)) + .5 * sweep * (q < .36) * highpass(noise(len(q), 404)) * .6 + .5 * ring(q, .37, 4, 220, 330, 555), .7)
    q = T(1.1); save_sound("hack/blast", 1.2 * after(q, 0, 5) * low(noise(len(q), 405), 420) * 3 + 1.0 * after(q, 0, 5.5) * np.sin(2 * np.pi * (88 * q - 34 * q * q)) + .5 * after(q, 0, 16) * highpass(noise(len(q), 406)) + .3 * after(q, .08, 8) * square(q, 62) * (np.sin(2 * np.pi * 23 * q) > 0), .8)
    q = T(.16); save_sound("hack/beep", after(q, 0, 16) * (np.sin(2 * np.pi * 1660 * q) + .3 * square(q, 1660)), .5)
    q = T(.45); save_sound("hack/in", .8 * after(q, 0, 70) * highpass(noise(len(q), 407)) + .3 * burst(q, (880, 1320, 1760), .05, 28) + .6 * ring(q, .15, 9, 1318, 1976), .5)
    q = T(.4); save_sound("hack/out", .8 * after(q, 0, 70) * highpass(noise(len(q), 408)) + .3 * burst(q, (1320, 880, 587), .05, 28), .5)
    q = T(.1); save_sound("hack/pick", after(q, 0, 60) * np.sin(2 * np.pi * 1480 * q) + .4 * after(q, 0, 160) * highpass(noise(len(q), 409)), .4)
    path = f"{ROOT}/sounds.json"; s = json.load(open(path)); subs = {**{g: "hack" for g in ("combat", "control", "covert", "ultimate")}, "blast": "hack.blast", "beep": "hack.beep", "in": "hack.slot", "out": "hack.slot"}
    for n in (*subs, "pick"): s[f"hack.{n}"] = {**({"subtitle": f"subtitles.chromeneon.{subs[n]}"} if n in subs else {}), "sounds": [f"chromeneon:hack/{n}"]}
    json.dump(s, open(path, "w"), indent=2)

if __name__ == "__main__": items(); sounds(); print("quickhacks made")
