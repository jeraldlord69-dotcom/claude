"""Ordinary item models built from boxes, for ammunition."""
import math, random
from PIL import Image, ImageDraw
from make_assets import *


class BakedModel:
    """An ordinary (not animated) item model built from boxes, each with its own painted patch of texture."""
    def __init__(self, name, size=256, density=4, seed=3):
        self.name, self.size, self.density = name, size, density; self.img = Image.new("RGBA", (size, size))
        self.faces = []; self.rng = random.Random(seed); self.elements = []

    def patch(self, w, h, paint, density):
        w, h = max(1, round(w * density)), max(1, round(h * density)); img = Image.new("RGBA", (w, h)); px = img.load()
        for y in range(h):
            for x in range(w):
                c = paint(x, y, w, h, self.rng); px[x, y] = c if len(c) == 4 else c + (255,)
        uv = [0, 0, 0, 0]; self.faces.append((img, uv)); return uv

    def pack(self):
        x = y = row = 0; k = 16 / self.size
        for img, uv in sorted(self.faces, key=lambda f: (-f[0].height, -f[0].width)):
            if x + img.width > self.size: x, y, row = 0, y + row, 0
            assert y + img.height <= self.size, f"{self.name}: texture sheet full"
            self.img.paste(img, (x, y)); uv[:] = [x * k, y * k, (x + img.width) * k, (y + img.height) * k]; x += img.width; row = max(row, img.height)

    def box(self, a, b, paint, glow=0, turn=None, only=None, density=None, faces="north south east west up down"):
        """turn is (centre point, (x, y, z) degrees)."""
        dx, dy, dz = (b[i] - a[i] for i in range(3))
        sizes = dict(north=(dx, dy), south=(dx, dy), east=(dz, dy), west=(dz, dy), up=(dx, dz), down=(dx, dz))
        e = {"from": [round(v, 3) for v in a], "to": [round(v, 3) for v in b],
             "faces": {f: {"uv": self.patch(*sizes[f], (only or {}).get(f, paint), density or self.density), "texture": "#main"} for f in faces.split()}}
        if glow: e["light_emission"] = glow; e["shade_direction_override"] = "up"
        if turn: e["rotation"] = {"origin": list(turn[0]), **dict(zip("xyz", turn[1]))}
        self.elements.append(e)

    def cut(self, a, b, paint, c=.5, axis="x", glow=0, edge=None, **o): bevelled(self.piece, None, a, b, paint, c, axis, glow, edge, **o)
    def rod(self, middle, radius, lo, hi, paint, axis="y", n=4, glow=0, **o): rounded(self.piece, None, middle, radius, lo, hi, paint, axis, n, glow, **o)
    def piece(self, bone, a, b, paint, glow=0, turn=None, **o): self.box(a, b, paint, glow, turn and (turn[0], (-turn[1][0], -turn[1][1], turn[1][2])), **o)   # ordinary models count two of the angles the other way

    def save(self, gui=(28, 32, 0), scale=1.0, lift=0):
        self.pack()
        hand = {"rotation": [0, 90, 25], "translation": [1.1, 3, 1.1], "scale": [.46, .46, .46]}; third = {"translation": [0, 3, 1], "scale": [.5, .5, .5]}
        dump({"gui_light": "front", "textures": {"main": f"chromeneon:item/{self.name}", "particle": "#main"}, "elements": self.elements, "display": {
            "gui": {"rotation": list(gui), "translation": [0, lift, 0], "scale": [scale] * 3}, "ground": {"translation": [0, 2, 0], "scale": [.5, .5, .5]},
            "fixed": {"rotation": [-90, 0, 0] if gui[0] > 50 else [0, 180, 0], "scale": [.9, .9, .9]}, "thirdperson_righthand": third, "thirdperson_lefthand": third, "firstperson_righthand": hand, "firstperson_lefthand": hand}},
            f"models/item/{self.name}.json")
        self.img.save(f"{ROOT}/textures/item/{self.name}.png")
        dump({"model": {"type": "minecraft:model", "model": f"chromeneon:item/{self.name}"}}, f"items/{self.name}.json")
