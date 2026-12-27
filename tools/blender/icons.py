"""Draws the picture of every item once, for the inventory and the screen display. Drawing the real models there cost more time than anything else.  python3 icons.py [items]"""
import glob, json, os, re, sys
import cv2, numpy as np
from PIL import Image
import paint
A = paint.ROOT; SIZE = 64; COLOURS = ["cyan", "magenta", "yellow", "orange", "green", "violet"]

def label(item, model):
    """Which texture an item wears."""
    m = re.fullmatch(r"(\w+)_bike", item)
    return f"bike_{COLOURS.index(m[1]) + 1}" if m else item if os.path.exists(f"{A}/textures/mesh/item/{item}.png") or os.path.exists(f"{A}/textures/mesh/block/{item}.png") else model

def draw(item, base):
    display = json.load(open(f"{A}/models/item/{base}.json"))["display"].get("gui", {}); model = "bike" if base.endswith("_bike") else base; kind = "block" if os.path.exists(f"{A}/mesh/block/{model}.mesh") else "item"
    turn = display.get("rotation", [0, 0, 0]); move = display.get("translation", [0, 0, 0]); scale = display.get("scale", [1, 1, 1])[0]; n = SIZE * 4
    dark, light = (np.asarray(paint.look(kind, model, label(item, model), turn, n, scale * 18 / 16, (move[0] * 18 / 16, move[1] * 18 / 16), back=(v, v, v))).astype(np.float32) / 255 for v in (0, 255))
    alpha = np.clip(1 - (light - dark).mean(2, keepdims=True), 0, 1); im = np.concatenate([dark, alpha], 2); im = cv2.resize(im, (SIZE, SIZE), interpolation=cv2.INTER_AREA); im[..., :3] = np.clip(im[..., :3] / np.maximum(im[..., 3:], 1e-3), 0, 1); im[im[..., 3] < .02] = 0
    # A little crisper, since it's shown so small
    soft = cv2.GaussianBlur(im[..., :3], (0, 0), .8); im[..., :3] = np.clip(im[..., :3] + (im[..., :3] - soft) * .45, 0, 1); os.makedirs(f"{A}/textures/item/icon", exist_ok=True); Image.fromarray((im * 255 + .5).astype(np.uint8)).save(f"{A}/textures/item/icon/{item}.png", optimize=True)

if __name__ == "__main__":
    n = 0; os.makedirs(f"{A}/models/item/icon", exist_ok=True)
    for f in sorted(glob.glob(f"{A}/items/*.json")):
        item = os.path.basename(f)[:-5]; m = json.load(open(f))["model"]; special = m.get("fallback", m)
        if special["type"] != "minecraft:special" or sys.argv[1:] and item not in sys.argv[1:]: continue
        draw(item, special["base"].split("/")[-1]); n += 1
        json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"chromeneon:item/icon/{item}"}}, open(f"{A}/models/item/icon/{item}.json", "w"))
        json.dump({"model": {"type": "minecraft:select", "property": "minecraft:display_context", "cases": [{"when": ["gui"], "model": {"type": "minecraft:model", "model": f"chromeneon:item/icon/{item}"}}], "fallback": special}}, open(f, "w"), indent=1)
    print(n, "icons")
