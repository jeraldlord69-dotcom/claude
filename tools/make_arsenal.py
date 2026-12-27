"""The guns and attachments of 0.17.0: item files, sounds, muzzle flashes, and the pictures on the gun parts screen. Their shapes are in blender/design_arsenal.py.
Run after blender/paint.py: python3 tools/make_arsenal.py. Then blender/icons.py for the same items."""
import json, math, os, sys
import cv2, numpy as np
from PIL import Image, ImageDraw
from make_assets import ROOT, save_sound, tone
from make_machines import key, noise, highpass
from make_weapons import T, after, low, room, clicks, shot, facing, flashes, ammunition
from make_people import IO, dump, item
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "blender")); import paint
GUNS = {"smg": ([0, .8, 2.4], .72), "revolver": ([0, 2.0, -1.9], .6), "sniper": ([0, .65, .55], .72)}
PARTS = {"red_dot": (1.5, (0, -1.6)), "long_scope": (1.0, (0, -1.8)), "silencer": (1.25, (-3.6, 0)), "muzzle_brake": (1.9, (-1.6, 0)), "long_barrel": (1.15, (-3.5, 0)), "big_magazine": (.98, (0, .6)), "quick_magazine": (1.05, (0, .4)), "laser_pointer": (1.5, (0, .8)), "foregrip": (1.35, (0, 3)), "hot_chamber": (1.15, (0, 0)), "cold_chamber": (1.15, (0, 0)), "live_wire": (1.15, (0, 0)), "wrecker": (1, (0, 0)), "jammer": (1, (0, 0)), "hive_link": (1, (0, 0))}

def box(name, turn, size=15.4, skip=()):
    """How large a model is on a slot, turned like this, so it can fill it. Same corners as paint.look."""
    import struct
    from preview import rot, seen, about
    d = open(f"{ROOT}/mesh/item/{name}.mesh", "rb").read(); at = 4; P = []; bones = {b["name"]: b for b in json.load(open(f"{paint.HERE}/bones.json"))[f"item/{name}"]}
    def pose(b): b = bones[b]; m = about(np.array(b["pivot"], float) * [-1, 1, 1], rot(-b.get("rotation", [0, 0, 0])[0], -b.get("rotation", [0, 0, 0])[1], b.get("rotation", [0, 0, 0])[2])); return pose(b["parent"]) @ m if "parent" in b else m
    for _ in range(struct.unpack(">I", d[:4])[0]):
        l = struct.unpack(">H", d[at:at + 2])[0]; bone = d[at + 2:at + 2 + l].decode(); at += 2 + l; q, _ = struct.unpack(">II", d[at:at + 8]); at += 8; p = np.frombuffer(d, ">f4", q * 12, at).reshape(-1, 3).astype(float); at += q * 48 + q * 12 + q * 16
        if bone not in skip and len(p): P.append((np.c_[p, np.ones(len(p))] @ pose(bone).T)[:, :3])
    p = (np.concatenate(P) @ seen(*turn).T)[:, :2]; lo, hi = p.min(0), p.max(0); k = size / max(hi - lo); return k, -(lo + hi) / 2 * k

def items():
    still = {"root": {"rotation": {"0.0": key([0, 0, 0]), "2.4": key([0, 9, 0], IO), "4.8": key([0, 0, 0], IO)}}}
    for name, (size, move) in PARTS.items(): turn = [14, 235, 0] if not name.endswith(("chamber", "wire", "wrecker", "jammer", "link")) else [14, 215, -14]; k, m = box(name, turn, 14.6); item(name, still, turn, 4.8, round(float(k), 3), tuple(round(float(v), 2) for v in m))
    for name, (at, size) in GUNS.items():
        bones = {"shell": {"scale": [.001, .001, .001]}} if name == "revolver" else {}; turn = facing(90, 0, {"revolver": 28, "smg": 36, "sniper": 40}[name]); k, m = box(name, turn, skip=("shell",)); item(name, bones, turn, 1, round(float(k), 3), tuple(round(float(v), 2) for v in m))
        path = f"{ROOT}/models/item/{name}.json"; model = json.load(open(path)); hold = {"rotation": [0, 0, 0], "translation": at, "scale": [size] * 3}
        for side in ("right", "left"): model["display"][f"thirdperson_{side}hand"] = model["display"][f"firstperson_{side}hand"] = hold
        model["display"]["fixed"] = model["display"]["gui"]; model["display"]["ground"] = {"translation": [0, 2, 0], "scale": [.5] * 3}; json.dump(model, open(path, "w"), indent=1)

def still_blade():
    """The same sword as the katana, with another look."""
    for folder, end in (("geckolib/models/item", ".geo.json"), ("geckolib/animations/item", ".animation.json"), ("models/item", ".json")): open(f"{ROOT}/{folder}/still_blade{end}", "w").write(open(f"{ROOT}/{folder}/katana{end}").read().replace("geometry.katana", "geometry.still_blade"))
    dump("items/still_blade.json", {"model": {"type": "minecraft:special", "base": "chromeneon:item/still_blade", "model": {"type": "geckolib:geckolib"}}})

def clear(name, n, zoom, turn, size):
    """A model with nothing behind it."""
    dark, light = (np.asarray(paint.look("item", name, name, turn, n, zoom, (0, 0), back=(v, v, v), size=size)).astype(np.float32) / 255 for v in (0, 255)); a = np.clip(1 - (light - dark).mean(2, keepdims=True), 0, 1); return np.concatenate([np.clip(dark / np.maximum(a, 1e-3), 0, 1), a], 2)

def side_views():
    """Every gun and every part from the right side, 24 pixels for each unit, for the gun parts screen."""
    os.makedirs(f"{ROOT}/textures/gui/gun", exist_ok=True)
    for name in ("pistol", "shotgun", "smart_rifle", *GUNS, *PARTS):
        w, h = (1280, 480) if name not in PARTS else (480, 480); im = clear(name, 0, 48 * 18 / (w * 2), (0, 270, 0), (w * 2, h * 2)); a = im[..., 3:]; im = cv2.resize(np.concatenate([im[..., :3] * a, a], 2), (w, h), interpolation=cv2.INTER_AREA); im[..., :3] = np.clip(im[..., :3] / np.maximum(im[..., 3:], 1e-3) * 1.12, 0, 1)
        Image.fromarray((im * 255 + .5).astype(np.uint8)).save(f"{ROOT}/textures/gui/gun/{name}.png"); dump(f"textures/gui/gun/{name}.png.mcmeta", {"texture": {"blur": True, "clamp": True}})

def scope():
    """The dark rim around what you see in a scope: soft inside, solid in the corners."""
    n = 512; y, x = np.mgrid[0:n, 0:n]; r = np.hypot(x - n / 2 + .5, y - n / 2 + .5) / (n / 2); a = np.clip((r - .955) / .012, 0, 1); shade = np.clip((r - .60) / .36, 0, 1) ** 2.6 * .62; ring = np.exp(-((r - .962) / .006) ** 2)
    alpha = np.maximum(a, shade); rgb = np.stack([4 + ring * 60, 6 + ring * 74, 10 + ring * 92], 2); Image.fromarray(np.dstack([rgb, alpha * 255]).clip(0, 255).astype(np.uint8)).save(f"{ROOT}/textures/gui/scope.png"); dump("textures/gui/scope.png.mcmeta", {"texture": {"blur": True, "clamp": True}})

def sounds():
    q, x = shot(.30, 201, .55, 1.0, .10, .65); x += .30 * clicks(q, 202, (.03, 2900, 1), (.048, 2200, .7)); save_sound("weapon/smg_fire", room(x, ((.061, .13),)), .74)
    q, x = shot(1.3, 203, 1.3, 1.2, .42, 1.7); x = np.tanh(1.4 * x + .55 * np.exp(-q * 8) * tone(40 + 90 * np.exp(-q * 14))); save_sound("weapon/revolver_fire", room(x, ((.107, .26), (.236, .15), (.38, .07)), 1700), .95)
    q, x = shot(2.4, 204, 1.0, 1.6, .75, 1.6); x = np.tanh(1.5 * x + .5 * np.exp(-q * 5) * tone(34 + 60 * np.exp(-q * 9)) + .5 * highpass(noise(len(q), 205)) * after(q, .012, 30)); save_sound("weapon/sniper_fire", room(x, ((.16, .30), (.34, .22), (.61, .15), (.95, .09)), 1100), .97)
    q = T(.32); n = len(q); x = .8 * low(noise(n, 206), 2300) * np.exp(-q * 34) * 3 + .35 * highpass(noise(n, 207)) * np.exp(-q * 60) + .5 * np.exp(-q * 38) * tone(130 + 180 * np.exp(-q * 40)) + .35 * clicks(q, 208, (.045, 2300, .8), (.075, 1700, .6)); save_sound("weapon/silenced", x, .62)
    q = T(.78); n = len(q); save_sound("weapon/bolt", clicks(q, 209, (.02, 1300, .8), (.20, 800, .9), (.225, 1500, .6), (.48, 950, 1), (.60, 1250, .9), (.622, 2100, .6)) + .4 * highpass(noise(n, 210)) * (np.exp(-((q - .13) / .05) ** 2) + np.exp(-((q - .41) / .05) ** 2)) + .5 * after(q, .48, 40) * np.sin(2 * np.pi * 150 * q), .72)
    q = T(.34); n = len(q); x = clicks(q, 211, (.01, 1700, .7), (.15, 1050, 1), (.17, 2300, .5)) + .22 * sum(after(q, .04 + .018 * i, 150) * np.sin(2 * np.pi * (2600 + 90 * i) * q) for i in range(6)) + .5 * after(q, .15, 45) * np.sin(2 * np.pi * 210 * q); save_sound("weapon/cylinder", x, .66)
    q = T(.42); n = len(q); save_sound("weapon/fit", clicks(q, 212, (.0, 1200, .6), (.10, 1900, .5), (.16, 1500, .5), (.24, 760, 1), (.262, 2100, .7)) + .3 * highpass(noise(n, 213)) * np.exp(-((q - .17) / .05) ** 2) + .5 * after(q, .24, 38) * np.sin(2 * np.pi * 170 * q), .66)

if __name__ == "__main__":
    what = sys.argv[1:] or ["items", "views", "scope", "sounds", "flashes", "ammo"]
    for w in what: {"items": lambda: (items(), still_blade()), "views": side_views, "scope": scope, "sounds": sounds, "flashes": flashes, "ammo": ammunition}[w]()
    print("arsenal made")
