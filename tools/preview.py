"""Draws an item model outside the game. Usage: python3 tools/preview.py datashard out.png"""
import json, os, sys
import numpy as np
from PIL import Image
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources/assets/chromeneon")
CORNERS = {  # top-left, top-right, bottom-left as seen from outside each face
 "north": ((1,1,0),(0,1,0),(1,0,0)), "south": ((0,1,1),(1,1,1),(0,0,1)), "east": ((1,1,1),(1,1,0),(1,0,1)),
 "west": ((0,1,0),(0,1,1),(0,0,0)), "up": ((0,1,0),(1,1,0),(0,1,1)), "down": ((0,0,1),(1,0,1),(0,0,0))}
SHADE = {"up": 1, "down": .5, "north": .8, "south": .8, "east": .6, "west": .6}
def rot(d):
    x, y, z = np.radians(d); c, s = np.cos, np.sin
    return (np.array([[1,0,0],[0,c(x),-s(x)],[0,s(x),c(x)]]) @ np.array([[c(y),0,s(y)],[0,1,0],[-s(y),0,c(y)]]) @ np.array([[c(z),-s(z),0],[s(z),c(z),0],[0,0,1]]))
def load(ref):
    im = np.asarray(Image.open(f"{R}/textures/{ref.split(':')[1]}.png").convert("RGBA")).astype(np.float32)
    return im[:im.shape[1]] if im.shape[0] > im.shape[1] else im
def draw(name, rotation, size=480, scale=1.0, bg=(58, 58, 66)):
    m = json.load(open(f"{R}/models/item/{name}.json")); tex = {k: load(v) for k, v in m["textures"].items() if not v.startswith("#")}
    img = np.zeros((size, size, 3), np.float32) + bg; zb = np.full((size, size), -1e9); M = rot(rotation); px = size / 18 * scale
    for e in m["elements"]:
        a, b = np.array(e["from"], float), np.array(e["to"], float)
        for f, face in e["faces"].items():
            p = [(M @ (a + (b - a) * np.array(c) - 8)) for c in CORNERS[f]]
            s = [np.array([size / 2 + q[0] * px, size / 2 - q[1] * px]) for q in p]; u, v = s[1] - s[0], s[2] - s[0]
            det = u[0] * v[1] - u[1] * v[0]
            if det <= 1e-6: continue
            pts = np.array([s[0], s[1], s[2], s[1] + v]); x0, y0 = np.maximum(np.floor(pts.min(0)).astype(int), 0); x1, y1 = np.minimum(np.ceil(pts.max(0)).astype(int) + 1, size)
            X, Y = np.meshgrid(np.arange(x0, x1) + .5, np.arange(y0, y1) + .5); dx, dy = X - s[0][0], Y - s[0][1]
            U, V = (dx * v[1] - dy * v[0]) / det, (dy * u[0] - dx * u[1]) / det; Z = p[0][2] + U * (p[1][2] - p[0][2]) + V * (p[2][2] - p[0][2])
            ok = (U >= 0) & (U < 1) & (V >= 0) & (V < 1) & (Z > zb[y0:y1, x0:x1]); t = tex[face["texture"][1:]]; h, w = t.shape[:2]; q = face["uv"]
            tx = np.clip(((q[0] + U * (q[2] - q[0])) / 16 * w).astype(int), 0, w - 1); ty = np.clip(((q[1] + V * (q[3] - q[1])) / 16 * h).astype(int), 0, h - 1)
            k = 1 if e.get("light_emission") else SHADE[f] * .95
            img[y0:y1, x0:x1][ok] = t[ty, tx, :3][ok] * k; zb[y0:y1, x0:x1][ok] = Z[ok]
    return Image.fromarray(img.clip(0, 255).astype(np.uint8))
if __name__ == "__main__":
    n, out = sys.argv[1:3]; g = json.load(open(f"{R}/models/item/{n}.json"))["display"]["gui"]
    views = [draw(n, g["rotation"], scale=g["scale"][0]), draw(n, (0, 180, 0)), draw(n, (15, 40, 0))]
    small = draw(n, g["rotation"], 128, g["scale"][0], (139, 139, 139)).resize((48, 48), Image.BOX)
    sheet = Image.new("RGB", (480 * 3 + 200, 480), (58, 58, 66))
    for i, v in enumerate(views): sheet.paste(v, (480 * i, 0))
    sheet.paste(small, (1510, 100)); sheet.paste(small.resize((144, 144), Image.NEAREST), (1470, 200)); sheet.save(out)
