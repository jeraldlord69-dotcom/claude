"""Makes the mod's original models, animations, textures and sounds from code. Run: python3 tools/make_assets.py"""
import json, math, os, random, subprocess, wave
import numpy as np
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources/assets/chromeneon")
DARK, MID, EDGE = (24, 24, 36), (42, 43, 62), (84, 88, 120)
CYAN, MAGENTA, YELLOW, GOLD, WHITE = (24, 240, 224), (255, 46, 136), (248, 238, 42), (226, 168, 62), (214, 255, 255)


def tint(c, k): return tuple(max(0, min(255, int(v * k))) for v in c)


class GeoModel:
    """Builds a GeckoLib model. Boxes are given in block pixels, 0 to 16. Each face gets its own patch of texture."""
    def __init__(self, name, size=256, density=4, seed=7, kind="item"):
        self.name, self.size, self.density, self.kind = name, size, density, kind
        self.floor = 8 if kind == "item" else 0  # items turn around their middle, blocks stand on the ground
        self.base, self.glow = Image.new("RGBA", (size, size)), Image.new("RGBA", (size, size))
        self.faces = []; self.rng = random.Random(seed); self.bones = {}

    def bone(self, name, parent=None, pivot=(8, 8, 8), rotation=None):
        b = {"name": name, "pivot": [8 - pivot[0], pivot[1] - self.floor, pivot[2] - 8], "cubes": []}
        if parent: b["parent"] = parent
        if rotation: b["rotation"] = rotation
        self.bones[name] = b

    def patch(self, w, h, paint, glow, solid, density):
        """Paints one face now; pack() decides later where it goes on the texture."""
        w, h = max(1, round(w * density)), max(1, round(h * density)); img = Image.new("RGBA", (w, h)); px = img.load()
        for y in range(h):
            for x in range(w):
                c = paint(x, y, w, h, self.rng); px[x, y] = c if len(c) == 4 else c + (255,)
        uv = {"uv": [0, 0], "uv_size": [w, h]}
        self.faces.append((img, uv, glow, solid))
        return uv

    def pack(self):
        """Tallest faces first, in rows, which wastes very little space."""
        x = y = row = 0
        for img, uv, glow, solid in sorted(self.faces, key=lambda f: (-f[0].height, -f[0].width)):
            if x + img.width > self.size: x, y, row = 0, y + row, 0
            assert y + img.height <= self.size, f"{self.name}: texture sheet full"
            if solid: self.base.paste(img, (x, y))
            if glow: self.glow.paste(img, (x, y))
            uv["uv"] = [x, y]; x += img.width; row = max(row, img.height)

    def box(self, bone, a, b, paint, glow=False, solid=True, density=None, faces="north south east west up down", front=None, only=None, turn=None):
        dx, dy, dz = (b[i] - a[i] for i in range(3)); uv = {}
        sizes = dict(north=(dx, dy), south=(dx, dy), east=(dz, dy), west=(dz, dy), up=(dx, dz), down=(dx, dz))
        for f in faces.split():
            p = (only or {}).get(f) or (front if front and f in ("north", "south") else paint)
            uv[f] = self.patch(*sizes[f], p, glow, solid, density or self.density)
        cube = {"origin": [round(8 - b[0], 4), round(a[1] - self.floor, 4), round(a[2] - 8, 4)],
                "size": [round(v, 4) for v in (dx, dy, dz)], "uv": uv}
        if turn: cube["pivot"] = [8 - turn[0][0], turn[0][1] - self.floor, turn[0][2] - 8]; cube["rotation"] = turn[1]
        self.bones[bone]["cubes"].append(cube)

    def save(self, animations, display, texture=None):
        """texture gives the picture its own name, so one model can come in several colours."""
        self.pack(); texture = texture or self.name
        geo = {"format_version": "1.12.0", "minecraft:geometry": [{"description": {
            "identifier": f"geometry.{self.name}", "texture_width": self.size, "texture_height": self.size,
            "visible_bounds_width": 4, "visible_bounds_height": 4, "visible_bounds_offset": [0, 0, 0]}, "bones": list(self.bones.values())}]}
        dump(geo, f"geckolib/models/{self.kind}/{self.name}.geo.json")
        dump({"format_version": "1.8.0", "animations": animations}, f"geckolib/animations/{self.kind}/{self.name}.animation.json")
        dump({"gui_light": "front", "textures": {"particle": "chromeneon:item/datashard" if self.kind == "item" else "minecraft:block/iron_block"}, "display": display}, f"models/item/{self.name}.json")
        self.base.save(f"{ROOT}/textures/{self.kind}/{texture}.png"); self.glow.save(f"{ROOT}/textures/{self.kind}/{texture}_glowmask.png")


def dump(data, path):
    os.makedirs(os.path.dirname(f"{ROOT}/{path}"), exist_ok=True)
    with open(f"{ROOT}/{path}", "w") as f: json.dump(data, f, indent=1)


def metal(base):
    def paint(x, y, w, h, r):
        k = r.uniform(.9, 1.07) * (1.08 - .16 * y / max(1, h - 1))
        if x == 0 or y == 0: k *= 1.5                      # worn, lighter top-left edge
        elif x == w - 1 or y == h - 1: k *= .55
        elif r.random() < .04: k *= 1.4                    # scratches
        elif w > 14 and h > 14 and (x in (3, w - 4)) and (y in (3, h - 4)): k *= 2.1   # rivets
        return tint(base, k)
    return paint
def flat(c): return lambda x, y, w, h, r: tint(c, .9 + .2 * (x / max(1, w - 1)))
def hazard(x, y, w, h, r): return tint(YELLOW, r.uniform(.82, 1)) if ((x + y) // 4) % 2 else DARK


def circuit_painter(n, seed):
    """A screen full of circuit traces, n by n pixels."""
    rng = random.Random(seed); img = Image.new("RGB", (n, n)); px = img.load()
    for y in range(n):
        for x in range(n):
            edge = 1 - .5 * max(abs(x - n / 2), abs(y - n / 2)) / (n / 2)
            px[x, y] = tint(CYAN, (.20 + (.08 if y % 3 == 0 else 0)) * edge * 1.3)
    for t in range(11):
        x, y = rng.randrange(3, n - 3), rng.randrange(3, n - 3); c = MAGENTA if t % 4 == 1 else CYAN
        for _ in range(4):
            dx, dy = rng.choice([(1, 0), (-1, 0), (0, 1), (0, -1)])
            for _ in range(rng.randrange(4, 10)):
                px[x, y] = tint(c, .85); x, y = max(2, min(n - 3, x + dx)), max(2, min(n - 3, y + dy))
        for ox in (0, 1):
            for oy in (0, 1): px[x + ox, y + oy] = YELLOW
    return lambda x, y, w, h, r: px[min(n - 1, x * n // w), min(n - 1, y * n // h)]


def hologram_disc(x, y, w, h, r):
    """A radar dish made of light: rings, spokes and one bright wedge. Clear everywhere else."""
    dx, dy = (x + .5) / w * 2 - 1, (y + .5) / h * 2 - 1; d = math.hypot(dx, dy); a = math.atan2(dy, dx)
    if d > 1: return (0, 0, 0, 0)
    ring = max(0, 1 - min(abs(d - q) for q in (.97, .66, .34)) * w / 2.4)
    spoke = max(0, 1 - min(abs(math.sin(a)), abs(math.cos(a))) * d * w / 2) * .55
    wedge = max(0, 1 - ((a % (2 * math.pi)) / 1.5)) * .75
    k = max(ring, spoke, wedge, .10)
    return tint(CYAN if k < .85 else WHITE, 1) + (int(235 * min(1, k)),)


def hologram_ring(x, y, w, h, r):
    dx, dy = (x + .5) / w * 2 - 1, (y + .5) / h * 2 - 1; d = math.hypot(dx, dy); a = math.degrees(math.atan2(dy, dx)) % 360
    on = .84 < d < .98 and (a % 90) < 58
    return MAGENTA + (225,) if on else (0, 0, 0, 0)


TILT = [-48, 0, 0]


def datashard():
    m = GeoModel("datashard")
    m.bone("root")
    m.bone("body", "root")
    m.box("body", (4.5, 2.5, 7.25), (11.5, 13, 8.75), metal(DARK))
    m.box("body", (4.1, 3.7, 7.55), (4.5, 11.2, 8.45), flat(CYAN), True)            # light hidden behind the rails
    m.box("body", (11.5, 3.7, 7.55), (11.9, 12.4, 8.45), flat(CYAN), True)
    m.box("body", (4.6, 11.7, 7.05), (11.4, 12.7, 8.95), hazard)
    m.box("body", (5.25, 5.4, 6.95), (10.75, 10.9, 9.05), metal(MID))
    m.box("body", (5.75, 5.9, 6.85), (10.25, 10.4, 9.15), flat(tint(CYAN, .35)), True, density=8, front=circuit_painter(36, 21))
    m.box("body", (5.3, 3.5, 6.95), (7.3, 4.2, 9.05), flat(MAGENTA), True)
    m.box("body", (7.8, 3.5, 6.95), (8.5, 4.2, 9.05), flat(YELLOW), True)
    m.box("body", (9, 3.4, 7), (10.7, 4.3, 9), metal(MID))
    m.box("body", (6, 13, 7.5), (11, 13.4, 8.5), flat(CYAN), True)                  # light hidden under the cap
    for i in range(5): m.box("body", (4.95 + i * 1.3, 1.3, 7.55), (5.85 + i * 1.3, 2.6, 8.45), metal(GOLD))
    m.bone("rail_a", "root"); m.box("rail_a", (3.6, 3.2, 6.95), (4.7, 11.6, 9.05), metal(EDGE))
    m.box("rail_a", (3.45, 5, 7.6), (3.65, 9.5, 8.4), flat(MAGENTA), True)
    m.bone("rail_b", "root"); m.box("rail_b", (11.3, 3.2, 6.95), (12.4, 12.8, 9.05), metal(EDGE))
    m.box("rail_b", (12.35, 5, 7.6), (12.55, 10.5, 8.4), flat(MAGENTA), True)
    m.bone("cap", "root"); m.box("cap", (5.5, 13, 7.15), (11.5, 14.1, 8.85), metal(MID))
    m.bone("antenna", "cap"); m.box("antenna", (9.7, 12.6, 7.6), (10.4, 15.3, 8.4), metal(EDGE))
    m.box("antenna", (9.6, 15.3, 7.5), (10.5, 15.9, 8.5), flat(MAGENTA), True)
    m.bone("scanline", "root"); m.box("scanline", (5.75, 5.95, 6.8), (10.25, 6.25, 9.2), flat(WHITE), True)
    m.bone("holo_tilt", "root", (8, 18.5, 8)); m.bones["holo_tilt"]["rotation"] = TILT  # leans toward your face
    m.bone("holo", "holo_tilt", (8, 18.5, 8))
    m.box("holo", (2, 18.5, 2), (14, 18.5, 14), hologram_disc, True, False, density=5, faces="up down")
    m.bone("holo_ring", "holo_tilt", (8, 18.5, 8))
    m.box("holo_ring", (.5, 18.5, .5), (15.5, 18.5, 15.5), hologram_ring, True, False, density=4, faces="up down")
    m.bone("holo_beam", "root", (8, 14, 8))
    beam = lambda x, y, w, h, r: CYAN + (int(150 * (y / h) ** 1.3 * (1 - abs(x / w * 2 - 1) * .7)),)
    m.box("holo_beam", (6, 14, 8), (10, 18.4, 8), beam, True, False, faces="north south")
    m.box("holo_beam", (8, 14, 6), (8, 18.4, 10), beam, True, False, faces="east west")

    k = lambda v, e=None: {"vector": v, **({"easing": e} if e else {})}
    off, on = [.001] * 3, [1, 1, 1]; end = 3.0
    idle = {"loop": True, "animation_length": 4, "bones": {
        "scanline": {"position": {"0.0": k([0, 0, 0]), "2.0": k([0, 4.1, 0], "easeInOutSine"), "4.0": k([0, 0, 0], "easeInOutSine")}},
        "holo": {"scale": off}, "holo_ring": {"scale": off}, "holo_beam": {"scale": off}}}
    opened = lambda v: {"position": {"0.0": k([0, 0, 0]), "0.22": k(v, "easeOutBack"), str(end - .5): k(v), str(end - .2): k([0, 0, 0], "easeInOutSine")}}
    pop = lambda t: {"0.0": k(off), str(t): k(off), str(t + .3): k(on, "easeOutBack"), str(end - .55): k(on), str(end - .25): k(off, "easeInSine")}
    scan = {"animation_length": end, "bones": {
        "root": {"rotation": {"0.0": k([0, 0, 0]), "0.12": k([-9, 0, 0], "easeOutSine"), "0.45": k([0, 0, 0], "easeOutBack")}},
        # Positions use GeckoLib's mirrored x: rail_a sits at low x and moves away from the centre
        "rail_a": opened([1.5, 0, 0]), "rail_b": opened([-1.5, 0, 0]), "cap": opened([0, 1.3, 0]),
        "antenna": {"position": {"0.0": k([0, 0, 0]), "0.3": k([0, 1.6, 0], "easeOutBack"), str(end - .5): k([0, 1.6, 0]), str(end - .2): k([0, 0, 0], "easeInOutSine")}},
        "scanline": {"position": {str(round(i * .25, 2)): k([0, 4.1 * (i % 2), 0], "easeInOutSine") for i in range(int(end / .25) + 1)}},
        "holo": {"scale": pop(.15), "rotation": {"0.0": k([0, 0, 0]), str(end): k([0, 900, 0])}},
        "holo_ring": {"scale": pop(.25), "rotation": {"0.0": k([0, 0, 0]), str(end): k([0, -360, 0])},
                      "position": {"0.0": k([0, .8, 0]), "1.5": k([0, 1.6, 0], "easeInOutSine"), str(end): k([0, .8, 0], "easeInOutSine")}},
        "holo_beam": {"scale": pop(.1)}}}
    hand = {"rotation": [4, 168, 0], "translation": [1.2, 1.4, -1], "scale": [.52, .52, .52]}
    third = {"rotation": [10, 0, 0], "translation": [0, 3, 1], "scale": [.5, .5, .5]}
    m.save({"idle": idle, "scan": scan}, {
        "gui": {"rotation": [18, 205, -14], "translation": [0, -.5, 0], "scale": [1.08, 1.08, 1.08]},
        "ground": {"translation": [0, 2, 0], "scale": [.5, .5, .5]}, "fixed": {"rotation": [0, 180, 0], "scale": [.95, .95, .95]},
        "thirdperson_righthand": third, "thirdperson_lefthand": third, "firstperson_righthand": hand, "firstperson_lefthand": hand})


def radar_texture():
    n, s = 128, 4; img = Image.new("RGBA", (n * s, n * s)); d = ImageDraw.Draw(img); c = n * s / 2
    circle = lambda r, **a: d.ellipse([c - r, c - r, c + r, c + r], **a)
    circle(62 * s, fill=(4, 12, 20, 175))
    for r, a, w in ((62, 255, 2), (42, 130, 1), (21, 110, 1)): circle(r * s, outline=CYAN + (a,), width=w * s)
    d.line([c, c - 62 * s, c, c + 62 * s], fill=CYAN + (70,), width=s); d.line([c - 62 * s, c, c + 62 * s, c], fill=CYAN + (70,), width=s)
    for i in range(48):
        a = math.tau * i / 48; q = 56 if i % 4 else 52
        d.line([c + math.cos(a) * q * s, c + math.sin(a) * q * s, c + math.cos(a) * 61 * s, c + math.sin(a) * 61 * s], fill=CYAN + (200,), width=s)
    d.polygon([(c, c - 60 * s), (c - 4 * s, c - 52 * s), (c + 4 * s, c - 52 * s)], fill=YELLOW + (255,))
    img.resize((n, n), Image.LANCZOS).save(f"{ROOT}/textures/gui/radar.png")


SR = 44100
def tone(f, ph=0): return np.sin(2 * np.pi * np.cumsum(f) / SR + ph)
def sweep_noise(n, f0, f1, q, seed):
    """Noise pushed through a moving filter, for whooshes."""
    noise = np.random.default_rng(seed).normal(size=n); f = f1 + (f0 - f1) * np.exp(-np.arange(n) / SR * 4.2)
    low = band = 0.0; out = np.empty(n); g = 2 * np.sin(np.pi * np.minimum(f, 7000) / SR)
    for i in range(n):
        low += g[i] * band; high = noise[i] - low - q * band; band += g[i] * high; out[i] = band
    return out / np.abs(out).max()
def save_sound(name, x, peak):
    x = np.tanh(x * 1.15); n = int(SR * .02); x[-n:] *= np.linspace(1, 0, n); x *= peak / np.abs(x).max()
    with wave.open("/tmp/cn.wav", "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes((x * 32767).astype("<i2").tobytes())
    os.makedirs(os.path.dirname(f"{ROOT}/sounds/{name}"), exist_ok=True)
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", "/tmp/cn.wav", "-c:a", "libvorbis", "-q:a", "6",
                    "-map_metadata", "-1", f"{ROOT}/sounds/{name}.ogg"], check=True)

def sounds():
    n = int(SR * 2.2); t = np.arange(n) / SR; x = np.zeros(n); hit = .2; u = np.maximum(0, t - hit); on = t >= hit
    rise = np.minimum(1, t / hit)                                                          # charge up
    x += .28 * (~on) * rise ** 2 * (tone(180 + 1500 * rise ** 2) + .5 * tone(270 + 2260 * rise ** 2))
    x += .95 * on * np.exp(-u * 3.4) * tone(40 + 105 * np.exp(-u * 9))                     # deep thump
    m = int(SR * hit); x[m:] += .50 * sweep_noise(n - m, 5200, 260, .55, 3) * np.exp(-u[m:] * 2.9)  # wave rushing outward
    x += .15 * on * np.exp(-u * 2.2) * tone(np.full(n, 1244.5)) * (1 + .6 * np.sin(t * 2 * np.pi * 11)) # shimmer
    x += .10 * on * np.exp(-u * 1.9) * tone(np.full(n, 1864.7)) * (1 + .6 * np.sin(t * 2 * np.pi * 7.3))
    rng = random.Random(4)                                                                 # data chatter
    for i in range(16):
        s = int(SR * (hit + .06 + i * .062)); L = int(SR * .035); f = rng.choice([1568, 1865, 2093, 2489, 2794, 3136])
        e = np.linspace(1, 0, L) ** 1.5; w = np.sin(2 * np.pi * f * np.arange(L) / SR + 1.8 * np.sin(2 * np.pi * f * 2.01 * np.arange(L) / SR))
        x[s:s + L] += .17 * (1 - i / 18) * e * w
    for d, g in ((.137, .30), (.283, .16)): k = int(SR * d); x[k:] += g * x[:-k]             # echo
    save_sound("item/datashard_scan", x, .92)
    n = int(SR * .3); t = np.arange(n) / SR; x = np.zeros(n)
    for s, f in ((0, 1318), (.055, 1976)):
        u = np.maximum(0, t - s); x += (t >= s) * np.exp(-u * 26) * (np.sign(np.sin(2 * np.pi * f * u)) * .3 + np.sin(2 * np.pi * f * u) * .7)
    save_sound("item/datashard_lock", x, .75)
    n = int(SR * .8); t = np.arange(n) / SR; x = np.zeros(n)
    for s, f in ((0, 880), (.11, 1318.5)):
        u = np.maximum(0, t - s); x += (t >= s) * np.minimum(1, u / .008) * np.exp(-u * 7) * (np.sin(2 * np.pi * f * u) + .25 * np.sin(4 * np.pi * f * u))
    save_sound("item/datashard_clear", x, .6)


if __name__ == "__main__":
    for d in ("textures/gui", "textures/item", "textures/block", "textures/entity", "sounds/item", "sounds/block", "sounds/implant"): os.makedirs(f"{ROOT}/{d}", exist_ok=True)
    datashard(); radar_texture(); sounds()
    import make_machines, make_materials, make_implants, make_screens  # the other art files
    make_machines.main(); make_materials.main(); make_implants.main(); make_screens.main(); print("assets made")
