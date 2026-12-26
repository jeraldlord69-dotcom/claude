"""What the implants of 0.11.0 need besides their shape: item files, how their small parts move, and sounds. The shapes are in tools/blender/design_more.py. Run: python3 tools/make_more.py"""
import json
import numpy as np
from make_assets import ROOT, save_sound, sweep_noise
from make_machines import key, noise, highpass
from make_weapons import T, after, low, room, clicks, shot
from make_people import IO, dump, item, ring

def beat(part, *times, size=1.25, length=2.0, what="scale"):
    frames = {"0.0": key([1, 1, 1])}
    for t in times: frames[f"{t:.2f}"] = key([size] * 3, IO); frames[f"{t + .18:.2f}"] = key([1, 1, 1], IO)
    return {part: {what: {**frames, f"{length:.1f}": key([1, 1, 1])}}}
spin = lambda part, axis, seconds, turns=1: {part: {"rotation": {"0.0": key([0, 0, 0]), f"{seconds}": key([360 * turns * (a == axis) for a in "xyz"])}}}
sway = lambda part, a, b, seconds, what="rotation": {part: {what: {"0.0": key(a), f"{seconds / 2}": key(b, IO), f"{seconds}": key(a, IO)}}}
ITEMS = {   # name: (moving parts, turn in the inventory, seconds, size, place)
    "cyberdeck": (spin("dial", "z", 6.0), [16, 204, -8], 6.0, 1.02, (0, .3)), "projectile_launcher": (spin("drum", "z", 7.0), [18, 222, 0], 7.0, 1.0, (.2, .1)), "self_ice": ({**spin("core", "y", 5.0), **sway("ring", [0, -1.6, 0], [0, 1.6, 0], 5.0, "position")}, [14, 200, 0], 5.0, 1.02, (0, 0)),
    "ex_disk": (spin("disk", "z", 3.0), [14, 206, -6], 3.0, 1.0, (0, 0)), "biomonitor": (beat("beat", .2, .5, size=1.6), [10, 200, 0], 2.0, 1.02, (0, .2)), "microrotors": ({**spin("rotor_0", "x", 2.0), **spin("rotor_1", "x", 2.0, -1), **spin("rotor_2", "x", 2.0)}, [18, 216, -24], 2.0, 1.02, (0, 0)),
    "pain_editor": (sway("slide", [0, .12, 0], [0, -.12, 0], 3.0, "position"), [12, 206, 28], 3.0, 1.04, (0, 0)), "reflex_tuner": (sway("fork", [0, 0, -1.6], [0, 0, 1.6], .4), [10, 206, 14], .4, 1.0, (0, 0)), "neofiber": (sway("root", [0, -9, 0], [0, 9, 0], 4.0), [8, 200, 34], 4.0, 1.04, (0, 0)),
    "nano_plating": (sway("root", [0, -8, 0], [0, 8, 0], 4.0), [14, 206, -8], 4.0, 1.04, (0, 0)), "scar_coalescer": (sway("root", [0, -9, 0], [0, 9, 0], 4.0), [8, 202, 38], 4.0, 1.0, (0, 0)), "shock_absorber": (sway("arm", [0, 0, 0], [0, -.9, 0], 2.4, "position"), [10, 206, 38], 2.4, 1.0, (0, 0)),
    "lynx_paws": ({p: {"rotation": {"0.0": key([0, 0, 0]), f"{.9 + i * .08:.2f}": key([9, 0, 0], IO), "2.8": key([0, 0, 0], IO)}} for i, p in enumerate(f"toe_{i}" for i in range(4))}, [8, 200, 0], 2.8, 1.04, (0, -.4)),
    "kiln_heart": ({**beat("core", .2, .55, size=1.05), **spin("wheel", "z", 2.0)}, [14, 208, 0], 2.0, 1.02, (0, -.6)), "kiln_fists": (sway("fist", [0, 0, 0], [0, -.7, 0], 2.2, "position"), [14, 212, 16], 2.2, 1.0, (0, .3)), "kiln_striders": (sway("shaft", [0, 0, 0], [0, -.6, 0], 2.4, "position"), [14, 226, 0], 2.4, 1.0, (0, .2))}

def items():
    for name, (bones, turn, seconds, size, move) in ITEMS.items():
        item(name, bones, turn, seconds, size, move)
        if name.startswith("kiln"): continue
        for t in range(1, 6): dump(f"items/{name}_{t}.json", {"model": {"type": "minecraft:special", "base": f"chromeneon:item/{name}", "model": {"type": "geckolib:geckolib"}}})
        import os; os.remove(f"{ROOT}/items/{name}.json")

def sounds():
    say = lambda name, x, peak: save_sound(name, x, peak)
    q = T(.7); say("implant/hack", .5 * sum(after(q, i * .045, 26) * np.sign(np.sin(2 * np.pi * f * q)) for i, f in enumerate((880, 1320, 660, 1760, 990, 2640))) + .5 * after(q, .3, 9) * highpass(noise(len(q), 201)) * (np.sin(2 * np.pi * 38 * q) > 0) + ring(q, .3, 8, 440, 660), .6)
    q = T(.4); say("implant/hack_fail", sum(after(q, a, 20) * np.sign(np.sin(2 * np.pi * f * q)) for a, f in ((0, 220), (.13, 165))), .4)
    q, x = shot(.9, 203, .9, .5, .5, .9); say("implant/rocket_fire", room(x, ((.08, .2),)) + .8 * sweep_noise(len(x), 2600, 300, .8, 204) * np.exp(-np.arange(len(x)) / 9000), .8)
    q, x = shot(1.5, 205, 1.4, .5, .9, 1.5); say("implant/rocket_blast", room(x, ((.07, .4), (.16, .28), (.31, .16))) + .5 * after(q, .02, 4) * low(noise(len(q), 206), 260) * 5, .92)
    q = T(.8); say("implant/ice", ring(q, 0, 6, 1568, 2093, 3136) + .4 * after(q, .02, 14) * highpass(noise(len(q), 207)), .55)
    q = T(.35); say("implant/plating", ring(q, 0, 16, 2100, 3170, 4400) + .6 * after(q, 0, 40) * highpass(noise(len(q), 208)), .55)
    q = T(1.0); say("job_done", ring(q, 0, 7, 784) + ring(q, .11, 6, 988) + ring(q, .22, 4.5, 1318, 1976), .5)
    q, x = shot(1.0, 209, 1.5, .7, .4, 1.6); say("implant/kiln_punch", x + .7 * ring(q, .01, 9, 146, 233, 391) + .35 * after(q, .05, 5) * highpass(noise(len(q), 210)), .9)
    q = T(1.8); say("implant/kiln_blast", 1.3 * after(q, .0, 2.4) * low(noise(len(q), 211), 500) * 4 + .8 * after(q, 0, 5) * np.sin(2 * np.pi * (70 * q - 14 * q * q)) + .3 * after(q, .05, 3) * highpass(noise(len(q), 212)), .92)
    path = f"{ROOT}/sounds.json"; s = json.load(open(path)); one = lambda f, sub: {"subtitle": f"subtitles.chromeneon.{sub}", "sounds": [f"chromeneon:{f}"]}
    s.update({"job.done": one("job_done", "job"), "implant.cyberdeck.hack": one("implant/hack", "hack"), "implant.cyberdeck.fail": one("implant/hack_fail", "hack.fail"), "implant.launcher.fire": one("implant/rocket_fire", "rocket"), "implant.launcher.blast": one("implant/rocket_blast", "rocket.blast"),
        "implant.self_ice": one("implant/ice", "ice"), "implant.nano_plating": one("implant/plating", "plating"), "implant.kiln.punch": one("implant/kiln_punch", "kiln.punch"), "implant.kiln.blast": one("implant/kiln_blast", "kiln.blast")})
    json.dump(s, open(path, "w"), indent=2)

if __name__ == "__main__": items(); sounds(); print("more made")
