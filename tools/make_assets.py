"""Makes the mod's original models, textures and sounds from code. Run: python3 tools/make_assets.py"""
import json, os, random, subprocess, wave
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources/assets/chromeneon")
DARK, MID, EDGE = (22, 22, 34), (40, 41, 60), (78, 82, 112)
CYAN, MAGENTA, YELLOW, GOLD = (24, 240, 224), (255, 46, 136), (248, 238, 42), (226, 168, 62)
D = 3        # texture pixels per model unit
SIZE = 128   # texture sheet size


class Sheet:
    """Packs one private patch of texture for each face of each box."""
    def __init__(self, seed):
        self.img = Image.new("RGBA", (SIZE, SIZE)); self.x = self.y = self.row = 0
        self.rng = random.Random(seed); self.elements = []

    def patch(self, w, h, paint):
        w, h = max(1, round(w * D)), max(1, round(h * D))
        if self.x + w > SIZE: self.x, self.y, self.row = 0, self.y + self.row, 0
        assert self.y + h <= SIZE, "texture sheet full"
        for py in range(h):
            for px in range(w):
                self.img.putpixel((self.x + px, self.y + py), paint(px, py, w, h, self.rng) + (255,))
        k = 16 / SIZE
        uv = [self.x * k, self.y * k, (self.x + w) * k, (self.y + h) * k]
        self.x += w; self.row = max(self.row, h)
        return uv

    def box(self, a, b, paint, glow=0, front=None):
        dx, dy, dz = (b[i] - a[i] for i in range(3)); faces = {}
        for name, (w, h) in dict(north=(dx, dy), south=(dx, dy), east=(dz, dy), west=(dz, dy), up=(dx, dz), down=(dx, dz)).items():
            if front and name in ("north", "south"): faces[name] = {"uv": [0, 0, 16, 16], "texture": front}
            else: faces[name] = {"uv": self.patch(w, h, paint), "texture": "#main"}
        e = {"from": list(a), "to": list(b), "faces": faces}
        if glow: e["light_emission"] = glow; e["shade_direction_override"] = "up"
        self.elements.append(e)


def tint(c, k): return tuple(max(0, min(255, int(v * k))) for v in c)
def metal(base):
    def paint(x, y, w, h, r):
        k = r.uniform(.88, 1.08)
        if x == 0 or y == 0: k *= 1.45                       # worn, lighter top-left edge
        elif x == w - 1 or y == h - 1: k *= .6
        elif r.random() < .05: k *= 1.35                     # scratches
        return tint(base, k)
    return paint
def flat(c): return lambda x, y, w, h, r: tint(c, .92 + .16 * (x / max(1, w - 1)))
def hazard(x, y, w, h, r): return tint(YELLOW, r.uniform(.8, 1)) if ((x + y) // 3) % 2 else DARK


def datashard():
    s = Sheet(7)
    s.box((4.5, 2.5, 7.25), (11.5, 13, 8.75), metal(DARK))                 # body
    s.box((5.5, 13, 7.25), (11.5, 14, 8.75), metal(DARK))                  # stepped top corner
    s.box((3.9, 3.2, 7), (4.7, 11.6, 9), metal(EDGE))                      # side rails
    s.box((11.3, 3.2, 7), (12.1, 12.8, 9), metal(EDGE))
    s.box((4.6, 11.7, 7.05), (11.4, 12.7, 8.95), hazard)                   # hazard strip
    s.box((5.25, 5.4, 6.95), (10.75, 10.9, 9.05), metal(MID))              # window frame
    s.box((5.75, 5.9, 6.8), (10.25, 10.4, 9.2), flat(CYAN), 15, "#core")   # glowing animated core
    s.box((5.3, 3.5, 6.95), (7.3, 4.2, 9.05), flat(MAGENTA), 15)           # status lights
    s.box((7.8, 3.5, 6.95), (8.5, 4.2, 9.05), flat(YELLOW), 15)
    s.box((9, 3.4, 7), (10.7, 4.3, 9), metal(MID))
    for i in range(5): s.box((4.95 + i * 1.3, 1.3, 7.55), (5.85 + i * 1.3, 2.6, 8.45), metal(GOLD))  # contact pins
    s.box((9.7, 14, 7.6), (10.4, 15.3, 8.4), metal(EDGE))                  # antenna and tip
    s.box((9.6, 15.3, 7.5), (10.5, 15.9, 8.5), flat(MAGENTA), 15)
    display = {
        "gui": {"rotation": [18, 205, -14], "translation": [0, -.5, 0], "scale": [1.08, 1.08, 1.08]},
        "ground": {"translation": [0, 2, 0], "scale": [.5, .5, .5]},
        "fixed": {"rotation": [0, 180, 0], "scale": [.95, .95, .95]},
        "thirdperson_righthand": {"rotation": [10, 0, 0], "translation": [0, 3, 1], "scale": [.5, .5, .5]},
        "thirdperson_lefthand": {"rotation": [10, 0, 0], "translation": [0, 3, 1], "scale": [.5, .5, .5]},
        "firstperson_righthand": {"rotation": [5, 160, 0], "translation": [0, 3.4, 0], "scale": [.62, .62, .62]},
        "firstperson_lefthand": {"rotation": [5, 160, 0], "translation": [0, 3.4, 0], "scale": [.62, .62, .62]},
    }
    model = {"gui_light": "front", "textures": {"main": "chromeneon:item/datashard", "core": "chromeneon:item/datashard_core", "particle": "#main"},
             "elements": s.elements, "display": display}
    json.dump(model, open(f"{ROOT}/models/item/datashard.json", "w"), indent=1)
    s.img.save(f"{ROOT}/textures/item/datashard.png")

    # The core: circuit traces with light travelling along them. 16 looping frames.
    n, frames, rng = 32, 16, random.Random(21)
    traces = []
    for _ in range(9):
        x, y, path = rng.randrange(3, 29), rng.randrange(3, 29), []
        for _ in range(4):
            ddx, ddy = rng.choice([(1, 0), (-1, 0), (0, 1), (0, -1)])
            for _ in range(rng.randrange(4, 9)):
                path.append((x, y)); x, y = max(2, min(29, x + ddx)), max(2, min(29, y + ddy))
        traces.append(path)
    strip = Image.new("RGBA", (n, n * frames))
    for f in range(frames):
        for y in range(n):
            for x in range(n):
                k = .20 + (.07 if y % 4 == 0 else 0)
                strip.putpixel((x, y + f * n), tint(CYAN, k) + (255,))
        for t, path in enumerate(traces):
            c = MAGENTA if t % 4 == 1 else CYAN
            for i, (x, y) in enumerate(path):
                d = (i / len(path) - f / frames - t * .13) % 1.0
                strip.putpixel((x, y + f * n), tint(c, .62 + .38 * max(0, 1 - d * 3.2)) + (255,))
            strip.putpixel((path[-1][0], path[-1][1] + f * n), YELLOW + (255,))
    strip.save(f"{ROOT}/textures/item/datashard_core.png")
    json.dump({"animation": {"frametime": 2, "interpolate": True}}, open(f"{ROOT}/textures/item/datashard_core.png.mcmeta", "w"))


def datashard_sound():
    sr = 44100; t = np.arange(int(sr * .7)) / sr; out = np.zeros_like(t)
    for start, f0, f1, amp in [(0, 620, 940, .5), (.09, 1240, 1250, .45), (.18, 1865, 1870, .35)]:
        m = t >= start; u = t[m] - start
        f = f1 + (f0 - f1) * np.exp(-u * 40); ph = 2 * np.pi * np.cumsum(f) / sr
        out[m] += amp * np.exp(-u * 9) * (np.sin(ph + 1.6 * np.sin(ph * 2) * np.exp(-u * 14)))
    e = int(sr * .11); out[e:] += .28 * out[:-e]                             # short echo
    out *= np.minimum(1, t / .003) * np.minimum(1, (t[-1] - t) / .05)
    out = np.tanh(out * 1.1); out *= .8 / np.abs(out).max()
    with wave.open("/tmp/cn.wav", "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(sr); w.writeframes((out * 32767).astype("<i2").tobytes())
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", "/tmp/cn.wav", "-c:a", "libvorbis", "-q:a", "5",
                    "-map_metadata", "-1", f"{ROOT}/sounds/item/datashard_ping.ogg"], check=True)


datashard(); datashard_sound(); print("assets made")
