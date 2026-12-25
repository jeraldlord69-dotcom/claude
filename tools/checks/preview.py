"""Draws a GeckoLib model to a picture without starting the game. python3 tools/checks/preview.py out.png kiroshi:kiroshi_3 sandevistan:sandevistan_5 ..."""
import json, math, os, sys
import numpy as np
from PIL import Image
A = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src/main/resources/assets/chromeneon")


def rot(x, y, z):
    x, y, z = (math.radians(v) for v in (x, y, z)); cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    return np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]) @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
def seen(x, y, z):
    """The game turns an item for its picture in the other order."""
    return rot(x, 0, 0) @ rot(0, y, 0) @ rot(0, 0, z)
def about(p, r):
    m = np.eye(4); m[:3, :3] = r; m[:3, 3] = p - r @ p; return m


SMOOTH = True
KIND = lambda model: "block" if model in ("tech_bench", "ripperdoc_chair") else "item"
def soft(tex, x, y):
    """The colour between four neighbouring pixels, as the game shows it."""
    x0, y0 = np.floor(x).astype(int), np.floor(y).astype(int); fx, fy = (x - x0)[..., None], (y - y0)[..., None]; n = len(tex) - 1; at = lambda a, b: tex[np.clip(b, 0, n), np.clip(a, 0, n)]
    return (at(x0, y0) * (1 - fx) + at(x0 + 1, y0) * fx) * (1 - fy) + (at(x0, y0 + 1) * (1 - fx) + at(x0 + 1, y0 + 1) * fx) * fy


def quads(model):
    geo = json.load(open(f"{A}/geckolib/models/{KIND(model)}/{model}.geo.json"))["minecraft:geometry"][0]; size = geo["description"]["texture_width"]; bones = {b["name"]: b for b in geo["bones"]}; done = {}
    def matrix(n):
        if n not in done:
            b = bones[n]; r = b.get("rotation", [0, 0, 0]); m = about(np.array(b["pivot"], float) * [-1, 1, 1], rot(-r[0], -r[1], r[2])); done[n] = matrix(b["parent"]) @ m if "parent" in b else m
        return done[n]
    out = []
    for b in geo["bones"]:
        for c in b["cubes"]:
            o, s = np.array(c["origin"], float), np.array(c["size"], float); x1, x0 = -o[0], -(o[0] + s[0]); y0, z0 = o[1], o[2]; y1, z1 = y0 + s[1], z0 + s[2]; m = matrix(b["name"])
            if "rotation" in c: r = c["rotation"]; m = m @ about(np.array(c["pivot"], float) * [-1, 1, 1], rot(-r[0], -r[1], r[2]))
            corner = {"north": ((x1, y1, z0), (x0, y1, z0), (x1, y0, z0)), "south": ((x0, y1, z1), (x1, y1, z1), (x0, y0, z1)), "west": ((x0, y1, z0), (x0, y1, z1), (x0, y0, z0)), "east": ((x1, y1, z1), (x1, y1, z0), (x1, y0, z1)),
                      "up": ((x1, y1, z1), (x0, y1, z1), (x1, y1, z0)), "down": ((x1, y0, z0), (x0, y0, z0), (x1, y0, z1))}
            for f, uv in c["uv"].items(): out.append(([(m @ np.array([*p, 1.]))[:3] for p in corner[f]], uv["uv"], uv["uv_size"]))
    return out, size


def draw(model, texture, view, n=420, zoom=None):
    qs, size = quads(model); base = np.asarray(Image.open(f"{A}/textures/{KIND(model)}/{texture}.png")).astype(float); glow = np.asarray(Image.open(f"{A}/textures/{KIND(model)}/{texture}_glowmask.png")).astype(float)
    r = seen(*view["rotation"]); k = view["scale"][0] * n / 18; off = np.array(view.get("translation", [0, 0, 0]), float) * n / 18; img = np.zeros((n, n, 3)) + (26, 28, 38); depth = np.full((n, n), -1e9)
    light = np.array([.35, .85, .55]); light /= np.linalg.norm(light)
    for solid in (True, False):
        tex = base if solid else glow
        for p, uv, sz in qs:
            a, b, c = (r @ v * k + off for v in p); u, v = b - a, c - a; det = u[0] * v[1] - u[1] * v[0]
            if abs(det) < 1e-6: continue
            normal = np.cross(v, u); length = np.linalg.norm(normal); normal = normal / length if length else normal
            if normal[2] < 0:
                if solid: continue
                normal = -normal
            pts = np.array([a, b, c, b + v]); x0, y0 = np.floor(pts[:, :2].min(0)).astype(int); x1, y1 = np.ceil(pts[:, :2].max(0)).astype(int); x0, y0, x1, y1 = max(x0, -n // 2), max(y0, -n // 2), min(x1, n // 2 - 1), min(y1, n // 2 - 1)
            if x0 > x1 or y0 > y1: continue
            gx, gy = np.meshgrid(np.arange(x0, x1 + 1) + .5, np.arange(y0, y1 + 1) + .5); dx, dy = gx - a[0], gy - a[1]; s = (dx * v[1] - dy * v[0]) / det; t = (dy * u[0] - dx * u[1]) / det; inside = (s >= 0) & (s < 1) & (t >= 0) & (t < 1)
            z = a[2] + s * u[2] + t * v[2]; px, py = np.floor(gx).astype(int) + n // 2, n // 2 - 1 - np.floor(gy).astype(int); tx = np.clip((uv[0] + s * sz[0]).astype(int), 0, size - 1); ty = np.clip((uv[1] + t * sz[1]).astype(int), 0, size - 1); col = tex[ty, tx] if not SMOOTH else soft(tex, uv[0] + s * sz[0] - .5, uv[1] + t * sz[1] - .5)
            ok = inside & (z > depth[py, px] - (0 if solid else .6)) & (col[..., 3] > 20); al = col[..., 3:][ok] / 255; shade = (.55 + .5 * max(0, normal @ light)) if solid else 1
            img[py[ok], px[ok]] = img[py[ok], px[ok]] * (1 - al) + col[..., :3][ok] * shade * al
            if solid: depth[py[ok], px[ok]] = z[ok]
    return Image.fromarray(np.clip(img, 0, 255).astype("uint8"))


if __name__ == "__main__":
    shots = []
    for a in sys.argv[2:]:
        model, texture = a.split(":")[:2]; gui = json.load(open(f"{A}/models/item/{model}.json"))["display"]["gui"]; big = draw(model, texture, gui); icon = draw(model, texture, gui, 64).resize((192, 192), Image.NEAREST); side = draw(model, texture, {"rotation": [10, 100, 0], "scale": [.62] * 3}, 228)
        tile = Image.new("RGB", (660, 420)); tile.paste(big, (0, 0)); tile.paste(icon, (424, 0)); tile.paste(side, (424, 192)); shots.append(tile)
    w = 2; sheet = Image.new("RGB", (660 * w, 424 * math.ceil(len(shots) / w)))
    for i, s in enumerate(shots): sheet.paste(s, (660 * (i % w), 424 * (i // w)))
    sheet.save(sys.argv[1])
