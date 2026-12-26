"""What the implants and augments of 0.12.0 need besides their shape: joints, item files, how they move, and sounds. The shapes are in tools/blender/design_extra.py and design_augments.py. Run: python3 tools/make_extra.py"""
import json, os
import numpy as np
import make_people
from make_assets import ROOT, save_sound
from make_machines import key, noise, highpass
from make_weapons import T, after
from make_people import BONES, IO, dump, item, ring
from make_more import beat, spin, sway

# Joints of the moving parts, in the same units as the shapes: a place in the model, not a distance from its middle
JOINTS = {"synthetic_lungs": {"lobe_0": (5.1, 10.4, 8), "lobe_1": (10.9, 10.4, 8)}, "ligament_system": {"cord": (8, 9, 12)}, "proxishield": {"ring": (8, 8, 8)}, "rangeguard": {"lens": (8, 8, 6.4)}, "spring_joints": {"top": (8, 7.4, 8)}, "painducer": {"valve": (8, 8, 8)}, "cataresist": {},
          "limbic_system": {"node": (5.916, 7.424, 6.15)}, "mechatronic_core": {"gear_0": (6.7, 6.9, 8), "gear_1": (10.9, 10.9, 8)}, "microgenerator": {"rotor": (8, 7.2, 8)}, "tyrosine_injector": {"plunger": (8, 11, 8)}}
PRICED = ("endless_loop", "overclock", "blood_edge", "light_frame", "cracked_firmware", "redline", "hot_wire", "big_warhead", "blood_debt", "heavy_plate")
FREE = ("quick_relay", "fine_edge", "soft_lining", "long_coil", "light_step", "backing_plate", "spare_ram", "warm_blood", "wide_lens", "steady_grip")
CENTRES = {"overclock": (8, 9, 6.6), "redline": (8, 9, 6.6)}
def joints():
    place = lambda p: [round(8 - p[0], 4), round(p[1] - 8, 4), round(p[2] - 8, 4)]
    for name, parts in {**JOINTS, **{n: {"core": (8, 9, 6.6)} for n in PRICED + FREE}}.items(): BONES[f"item/{name}"] = [{"name": "root", "pivot": [0, 0, 0]}, *({"name": b, "pivot": place(p), "parent": "root"} for b, p in parts.items())]
    json.dump(BONES, open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "blender/bones.json"), "w"))

ITEMS = {"synthetic_lungs": ({p: {"scale": {"0.0": key([1, 1, 1]), "1.5": key([1.07, 1.03, 1.12], IO), "3.2": key([1, 1, 1], IO)}} for p in ("lobe_0", "lobe_1")}, [10, 200, 0], 3.2, 1.0, (0, 0)), "ligament_system": (sway("root", [0, 0, 0], [0, -.45, 0], 1.8, "position"), [14, 232, 0], 1.8, 1.0, (0, 0)),
    "proxishield": (spin("ring", "z", 9.0), [14, 206, 0], 9.0, 1.02, (0, 0)), "rangeguard": (sway("lens", [0, 0, 0], [0, 0, -.18], 2.6, "position"), [12, 208, 0], 2.6, 1.0, (0, 0)), "spring_joints": (sway("top", [0, 0, 0], [0, -.55, 0], 2.0, "position"), [12, 206, 28], 2.0, .98, (0, 0)),
    "painducer": (spin("valve", "y", 6.0), [16, 204, 22], 6.0, .98, (0, 0)), "cataresist": (sway("root", [0, -8, 0], [0, 8, 0], 4.0), [14, 204, -8], 4.0, 1.0, (0, -.3)), "limbic_system": (beat("node", .2, .55, size=1.4), [10, 200, 0], 2.0, 1.02, (0, 0)),
    "mechatronic_core": ({**spin("gear_0", "z", 6.0), **spin("gear_1", "z", 6.0, -1.5)}, [14, 208, 0], 6.0, 1.0, (0, 0)), "microgenerator": (spin("rotor", "z", 1.6), [12, 206, 0], 1.6, .98, (0, 0)), "tyrosine_injector": (sway("plunger", [0, .1, 0], [0, -.55, 0], 3.4, "position"), [12, 204, -16], 3.4, 1.0, (0, 0))}
MOVES = {"endless_loop": beat("core", .1, size=1.08, length=1.0), "overclock": spin("core", "z", 1.2, -1), "redline": {"core": {"rotation": {"0.0": key([0, 0, 0]), "0.12": key([0, 0, 5]), "0.25": key([0, 0, -3]), "0.4": key([0, 0, 3]), "0.6": key([0, 0, 0]), "1.6": key([0, 0, 0])}}}, "blood_debt": beat("core", .2, .5, size=1.06),
         "warm_blood": beat("core", .2, .5, size=1.07), "quick_relay": sway("core", [0, 0, 0], [0, -.5, 0], .8, "position"), "long_coil": spin("core", "y", 5.0), "wide_lens": sway("core", [0, 0, 0], [0, 0, -.2], 3.0, "position"), "steady_grip": sway("core", [.35, 0, 0], [-.35, 0, 0], 3.0, "position"), "light_step": sway("core", [0, 0, 0], [0, .35, 0], 1.4, "position")}
LENGTH = {"endless_loop": 1.0, "overclock": 1.2, "redline": 1.6, "blood_debt": 2.0, "warm_blood": 2.0, "quick_relay": .8, "long_coil": 5.0, "wide_lens": 3.0, "steady_grip": 3.0, "light_step": 1.4}

def items():
    for name, (bones, turn, seconds, size, move) in ITEMS.items():
        item(name, bones, turn, seconds, size, move)
        for t in range(1, 6): dump(f"items/{name}_{t}.json", {"model": {"type": "minecraft:special", "base": f"chromeneon:item/{name}", "model": {"type": "geckolib:geckolib"}}})
        os.remove(f"{ROOT}/items/{name}.json")
    for name in PRICED + FREE: item(name, MOVES.get(name) or sway("root", [0, -7, 0], [0, 7, 0], 4.0), [10, 202, -10], LENGTH.get(name, 4.0), 1.02, (0, -.4 if name in PRICED else -.2))

def sounds():
    q = T(.5); save_sound("implant/augment_in", .8 * after(q, 0, 60) * highpass(noise(len(q), 301)) + ring(q, .07, 12, 660, 1320) + .7 * ring(q, .16, 9, 990, 1980), .55)
    q = T(.4); save_sound("implant/augment_out", .8 * after(q, 0, 60) * highpass(noise(len(q), 302)) + ring(q, .05, 13, 880) + .7 * ring(q, .14, 11, 587), .5)
    q = T(.6); save_sound("implant/generator", .7 * after(q, 0, 10) * highpass(noise(len(q), 303)) * (np.sin(2 * np.pi * 57 * q) > -.2) + .5 * after(q, 0, 14) * np.sign(np.sin(2 * np.pi * (180 * q - 90 * q * q))), .6)
    path = f"{ROOT}/sounds.json"; s = json.load(open(path)); one = lambda f, sub: {"subtitle": f"subtitles.chromeneon.{sub}", "sounds": [f"chromeneon:{f}"]}
    s.update({"augment.in": one("implant/augment_in", "augment"), "augment.out": one("implant/augment_out", "augment"), "implant.microgenerator": one("implant/generator", "generator")}); json.dump(s, open(path, "w"), indent=2)

if __name__ == "__main__": joints(); items(); sounds(); print("extra made")
