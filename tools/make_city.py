"""How the city blocks look: textures, models and which model goes with which state. Every picture is drawn here. Run: python3 tools/make_city.py"""
import json, os, random
import cairocffi as cairo, numpy as np
from PIL import Image, ImageFilter
from city import *
A = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources/assets/chromeneon")
CN = "chromeneon:"
def dump(path, data):
    os.makedirs(os.path.dirname(f"{A}/{path}"), exist_ok=True); json.dump(data, open(f"{A}/{path}.json", "w"), separators=(",", ":"))
def save(name, px):
    path = f"{A}/textures/block/city/{name}.png"; os.makedirs(os.path.dirname(path), exist_ok=True)
    (px if isinstance(px, Image.Image) else Image.fromarray(np.clip(px, 0, 255).astype("uint8"))).save(path)
def rgb(h): return np.array([int(h[i:i + 2], 16) for i in (1, 3, 5)], float)

# ---- Textures, 32 pixels to a block ----------------------------------------------------------------------------------
S = 32
def cloud(seed, *sizes):
    """Smooth noise that repeats without a seam, about -1 to 1."""
    r = np.random.default_rng(seed); out = np.zeros((S, S)); y, x = np.mgrid[0:S, 0:S] / S
    for n, much in sizes:
        g = r.uniform(-1, 1, (n, n)); fx, fy = x * n, y * n; ix, iy = fx.astype(int), fy.astype(int); u, v = fx - ix, fy - iy; u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v)
        out += much * ((g[iy, ix] * (1 - u) + g[iy, (ix + 1) % n] * u) * (1 - v) + (g[(iy + 1) % n, ix] * (1 - u) + g[(iy + 1) % n, (ix + 1) % n] * u) * v)
    return out
def flat(color, seed, *sizes): return rgb(color)[None, None] * (1 + cloud(seed, *sizes))[..., None]
def rect(p, x0, y0, x1, y1, color): p[y0:y1, x0:x1] = rgb(color)
def light(p, x0, y0, x1, y1, k): p[y0:y1, x0:x1] *= k
def raised(p, x0, y0, x1, y1, up=1.35, down=.6):
    light(p, x0, y0, x1, y0 + 1, up); light(p, x0, y0 + 1, x0 + 1, y1, (up + 1) / 2); light(p, x0, y1 - 1, x1, y1, down); light(p, x1 - 1, y0, x1, y1 - 1, (down + 1) / 2)
def bolt(p, x, y): p[y, x] *= 1.7; p[y + 1, x + 1] *= .5

def asphalt(seed=3):
    p = flat("#25272e", seed, (16, .1), (32, .3)); wet = np.clip((cloud(seed + 1, (3, .9), (6, .4)) - .12) * 3, 0, 1)[..., None]   # puddles: smoother, and they mirror the neon
    tint = np.clip(cloud(seed + 2, (2, 1.0), (4, .4)) * .5 + .5, 0, 1)[..., None]; shine = rgb("#1d3f55") * tint + rgb("#4a2350") * (1 - tint)
    return p * (1 - wet * .65) + shine * wet * .65
save("wet_asphalt", asphalt())
p = asphalt(); worn = cloud(9, (8, .6), (16, .6)); stripe = np.zeros((S, S), bool); stripe[:, 13:19] = True; p[stripe & (worn > -.45)] = (flat("#d9a514", 10, (16, .12), (32, .12)))[stripe & (worn > -.45)]; save("road_line", p)
def concrete():
    p = flat("#8b9098", 20, (4, .06), (16, .06), (32, .05)); streak = np.random.default_rng(21).uniform(0, 1, S); run = np.linspace(1, 0, S)[:, None] ** .6
    p *= (1 - .22 * (streak > .74)[None, :] * run)[..., None]; raised(p, 0, 0, 32, 32, 1.18, .55); light(p, 1, 15, 31, 16, .62); light(p, 1, 16, 31, 17, 1.12)
    for x, y in ((3, 3), (27, 3), (3, 11), (27, 11), (3, 19), (27, 19), (3, 27), (27, 27)): bolt(p, x, y)
    return p
save("concrete_panel", concrete())
p = flat("#2b2f3a", 30, (8, .06), (32, .06)); raised(p, 0, 0, 32, 32, 1.45, .5); light(p, 4, 4, 28, 28, .82); raised(p, 4, 4, 28, 28, .6, 1.5); light(p, 7, 23, 17, 24, 1.8); light(p, 7, 25, 13, 26, 1.5); rect(p, 23, 23, 25, 25, "#8b6a1e")
for x, y in ((2, 2), (28, 2), (2, 28), (28, 28)): bolt(p, x, y)
save("dark_panel", p)
p = flat("#59616e", 40, (8, .08), (32, .06))
for y in range(0, 32, 4): light(p, 0, y, 32, y + 1, 1.35); light(p, 0, y + 2, 32, y + 3, .8); light(p, 0, y + 3, 32, y + 4, .42)
p *= (1 - .12 * (cloud(41, (5, 1.0)) > .25))[..., None]; save("shutter", p)
p = flat("#3a404c", 50, (8, .06), (32, .05)); raised(p, 0, 0, 32, 32, 1.4, .5); rect(p, 4, 4, 28, 28, "#0c0e12")
for y in range(5, 27, 4): light(p, 4, y, 28, y + 1, 1); rect(p, 5, y, 27, y + 2, "#4d5563"); rect(p, 5, y, 27, y + 1, "#6c7686")
for x, y in ((1, 1), (29, 1), (1, 29), (29, 29)): bolt(p, x, y)
save("vent", p)
p = flat("#5c6573", 60, (8, .1), (32, .08)); hole = np.ones((S, S), bool)
for i in range(0, 32, 8): hole[i:i + 2, :] = False; hole[:, i:i + 2] = False; light(p, 0, i, 32, i + 1, 1.35); light(p, i, 0, i + 1, 32, 1.2)
save("steel_grate", np.dstack([p, np.where(hole, 0, 255)]))
p = flat("#5a6474", 70, (8, .12), (32, .08)) * np.array([.62, .82, 1.15, 1.35, 1.2, 1.0, .82, .6]).repeat(4)[None, :, None]; rust = (cloud(71, (6, 1.0)) > .5)[..., None]; p = np.where(rust, p * .55 + rgb("#6b4a34") * .3, p); save("pipe", p)
p = flat("#3d434f", 72, (8, .08), (32, .06)); raised(p, 0, 0, 32, 32, 1.4, .5); save("pipe_collar", p)
p = flat("#4a515e", 74, (8, .08), (32, .06)); rect(p, 0, 0, 8, 8, "#ff3b30"); rect(p, 2, 2, 6, 6, "#ffd0c8"); save("antenna", p)
def window(seed, on, hot, edge, blind):
    p = flat("#20242d", seed, (8, .06), (32, .06)); raised(p, 0, 0, 32, 32, 1.5, .5); r = random.Random(seed)
    for x0, y0 in ((3, 3), (17, 3), (3, 17), (17, 17)):
        yy, xx = np.mgrid[0:12, 0:12] / 11
        if on: k = np.clip(1.15 - np.hypot(xx - .5, yy - .35) * .9, 0, 1)[..., None]; pane = rgb(hot) * k + rgb(edge) * (1 - k)
        else: k = (((xx + yy) * 6).astype(int) % 5 == 0)[..., None]; pane = np.where(k, rgb("#25303f"), rgb("#121720"))
        down = r.choice([0, 3, 5, 9])
        for y in range(0, down, 2): pane[y] = pane[y] * .45 + rgb(blind) * (.35 if on else .12)
        p[y0:y0 + 12, x0:x0 + 12] = pane
    return p
save("warm_window_on", window(84, True, "#ffe9b0", "#e07b26", "#8a4a1c")); save("cold_window_on", window(82, True, "#d9fbff", "#2a8fd6", "#1e4e7a")); save("warm_window_off", window(84, False, "", "", "#6a7690")); save("cold_window_off", window(82, False, "", "", "#6a7690"))
p = flat("#1c5a66", 90, (8, .05), (32, .05)); raised(p, 0, 0, 32, 32, 1.5, .5); save("snack_side", p.copy()); light(p, 4, 4, 28, 28, .8); save("snack_top", p)
p = flat("#1c5a66", 90, (8, .05), (32, .05)); raised(p, 0, 0, 32, 32, 1.5, .5); g = np.zeros_like(p); rect(p, 3, 3, 22, 24, "#0a1c24"); r = random.Random(4)   # shelves of wrapped things
for row, y in enumerate((4, 11, 18)):
    for x in range(4, 21, 4):
        c = r.choice(["#ff4fa8", "#ffd21f", "#3dff9c", "#ff7a1a", "#7fe8ff", "#c08bff"]); rect(p, x, y, x + 3, y + 4, c); light(p, x, y, x + 1, y + 4, 1.25); light(p, x, y + 2, x + 3, y + 3, .55)
    rect(p, 3, y + 4, 22, y + 5, "#5fd9e8")
rect(p, 24, 4, 30, 9, "#0a1c24"); rect(p, 25, 5, 29, 6, "#3dff9c"); rect(p, 25, 7, 28, 8, "#3dff9c")
for y in (12, 15, 18): rect(p, 24, y, 26, y + 2, "#c9d3dc"); rect(p, 27, y, 29, y + 2, "#c9d3dc")
rect(p, 25, 21, 28, 22, "#050709"); rect(p, 4, 26, 21, 30, "#050709"); light(p, 4, 29, 21, 30, 6); save("snack_front", p)
screen = np.zeros((S, S, 4)); screen[..., :3] = p; lit = np.zeros((S, S), bool); lit[3:24, 3:22] = True; lit[4:9, 24:30] = True; screen[..., 3] = lit * 255; save("snack_glow", screen)
for c, (main, _, _) in NEON.items():
    p = np.zeros((S, S, 3)); across = np.array([.55, .9, 0, 0, .9, .55, .4, .4])   # columns 0 to 6 are the glass: white in the middle
    for i in range(6): p[:, i] = rgb(main) * [.7, 1, 1, 1, 1, .7][i] + (255 - rgb(main)) * [0, .35, .85, .85, .35, 0][i]
    p[:, 6:] = rgb("#15171d"); p[:, 6::4] = rgb("#2a2e38"); save(f"tube_{c}", p)

# The glow on the wall around a tube or a sign: only colour, thinner and thinner
SOFT = np.linspace(-1, 1, 64)
for c, (main, _, _) in NEON.items():
    a = np.zeros((16, 64, 4)); a[..., :3] = rgb(main); a[..., 3] = (np.clip(1 - np.abs(SOFT), 0, 1) ** 2.2 * 190)[None, :]; save(f"glow_{c}", a)
    far = np.hypot(np.clip(np.abs(SOFT)[:, None] - .42, 0, 1), np.clip(np.abs(SOFT)[None, :] - .42, 0, 1)) / .58; a = np.zeros((64, 64, 4)); a[..., :3] = rgb(main); a[..., 3] = np.clip(1 - far, 0, 1) ** 1.8 * 150; save(f"glow_sign_{c}", a)

# ---- The pictures on the signs ----------------------------------------------------------------------------------------
Z = 64
def stroke(draw, width, color, only=None):
    """Draws the picture's lines. draw(ctx, part) adds the lines of part 0 (first colour) or 1 (second colour)."""
    s = cairo.ImageSurface(cairo.FORMAT_ARGB32, Z, Z); g = cairo.Context(s); g.set_line_cap(cairo.LINE_CAP_ROUND); g.set_line_join(cairo.LINE_JOIN_ROUND); g.set_line_width(width); g.set_source_rgb(1, 1, 1); draw(g, only); g.stroke()
    return np.frombuffer(bytes(s.get_data()), "uint8").reshape(Z, Z, 4)[..., 3] / 255
def path(g, *pts, close=False):
    g.new_sub_path(); [g.line_to(*q) for q in pts]
    if close: g.close_path()
def circle(g, x, y, r, a=0, b=6.2832): g.new_sub_path(); g.arc(x, y, r, a, b)
def picture(kind):
    def draw(g, part):
        if kind == "bowl":
            if part == 0: g.move_to(12, 34); g.line_to(52, 34); g.curve_to(50, 48, 42, 52, 32, 52); g.curve_to(22, 52, 14, 48, 12, 34); path(g, (25, 55), (39, 55))
            else:
                path(g, (40, 30), (54, 11)); path(g, (46, 30), (57, 16))
                for x in (20, 29): g.move_to(x, 28); g.curve_to(x - 6, 22, x + 6, 18, x, 11)
        elif kind == "eye":
            if part == 0: g.move_to(8, 32); g.curve_to(20, 14, 44, 14, 56, 32); g.curve_to(44, 50, 20, 50, 8, 32); g.close_path()
            else: circle(g, 32, 32, 9); circle(g, 32, 32, 2.5); path(g, (32, 9), (32, 14)); path(g, (14, 13), (17, 17)); path(g, (50, 13), (47, 17))
        elif kind == "skull":
            if part == 0: g.move_to(22, 42); g.curve_to(8, 36, 12, 11, 32, 11); g.curve_to(52, 11, 56, 36, 42, 42); g.line_to(42, 52); g.line_to(22, 52); g.close_path(); path(g, (29, 46), (29, 52)); path(g, (35, 46), (35, 52))
            else: circle(g, 24, 29, 4.5); circle(g, 40, 29, 4.5); path(g, (32, 36), (30, 39.5), (34, 39.5), close=True)
        elif kind == "bolt":
            if part == 0: path(g, (36, 8), (17, 35), (30, 35), (26, 56), (47, 27), (34, 27), close=True)
            else: path(g, (9, 18), (16, 18)); path(g, (6, 26), (13, 26)); path(g, (50, 40), (57, 40)); path(g, (47, 48), (54, 48))
        elif kind == "heart":
            if part == 0: g.move_to(32, 54); g.curve_to(2, 34, 10, 10, 24, 12); g.curve_to(29, 13, 31, 17, 32, 21); g.curve_to(33, 17, 35, 13, 40, 12); g.curve_to(54, 10, 62, 34, 32, 54); g.close_path()
            else: path(g, (15, 32), (25, 32), (29, 24), (34, 41), (38, 32), (49, 32))
        elif kind == "cross":
            if part == 0: path(g, (25, 12), (39, 12), (39, 25), (52, 25), (52, 39), (39, 39), (39, 52), (25, 52), (25, 39), (12, 39), (12, 25), (25, 25), close=True)
            else: path(g, (32, 20), (32, 44)); path(g, (20, 32), (44, 32))
        elif kind == "glass":
            if part == 0: path(g, (11, 14), (53, 14), (32, 37), close=True); path(g, (32, 37), (32, 53)); path(g, (21, 54), (43, 54))
            else: path(g, (19, 22), (45, 22)); circle(g, 36, 25, 3); path(g, (38, 22), (49, 7))
        elif kind == "cat":
            if part == 0: g.move_to(12, 10); g.line_to(23, 19); g.curve_to(29, 17, 35, 17, 41, 19); g.line_to(52, 10); g.curve_to(55, 30, 54, 50, 32, 53); g.curve_to(10, 50, 9, 30, 12, 10); g.close_path()
            else:
                for x in (23, 41): g.move_to(x - 4, 32); g.curve_to(x - 3, 27, x + 3, 27, x + 4, 32)
                path(g, (32, 37), (32, 41)); g.move_to(26, 43); g.curve_to(28, 46, 31, 46, 32, 41); g.curve_to(33, 46, 36, 46, 38, 43); path(g, (6, 36), (15, 38)); path(g, (58, 36), (49, 38))
        elif kind == "chip":
            if part == 0:
                path(g, (18, 18), (46, 18), (46, 46), (18, 46), close=True)
                for i in (23, 32, 41): path(g, (i, 9), (i, 18)); path(g, (i, 46), (i, 55)); path(g, (9, i), (18, i)); path(g, (46, i), (55, i))
            else: path(g, (26, 26), (38, 26), (38, 38), (26, 38), close=True); path(g, (31, 32), (33, 32))
        elif kind == "arrow":
            if part == 0: path(g, (10, 22), (32, 22), (32, 11), (54, 32), (32, 53), (32, 42), (10, 42), close=True)
            else: path(g, (16, 32), (26, 32)); path(g, (33, 25), (40, 32), (33, 39))
        elif kind == "moon":
            if part == 0: g.move_to(38, 9); g.curve_to(4, 8, 4, 56, 38, 55); g.curve_to(18, 46, 18, 18, 38, 9); g.close_path()
            else: path(g, (44, 17), (46, 25), (54, 27), (46, 29), (44, 37), (42, 29), (34, 27), (42, 25), close=True); path(g, (50, 44), (50, 48)); path(g, (48, 46), (52, 46))
        else:   # OPEN, in letters of single tubes
            if part == 0:
                path(g, (8, 25), (17, 25), (17, 39), (8, 39), close=True); path(g, (22, 39), (22, 25), (30, 25), (30, 32), (22, 32))
                path(g, (43, 25), (35, 25), (35, 39), (43, 39)); path(g, (35, 32), (41, 32)); path(g, (48, 39), (48, 25), (56, 39), (56, 25))
            else: path(g, (9, 15), (55, 15)); path(g, (9, 49), (55, 49))
    return draw
def blur(a, r): return np.asarray(Image.fromarray((np.clip(a, 0, 1) * 255).astype("uint8")).filter(ImageFilter.GaussianBlur(r)), float) / 255
def sign(kind, main, second):
    p = np.zeros((Z, Z, 3)) + rgb("#0b0c11"); p[:1] = p[-1:] = rgb("#343a46"); p[:, :1] = p[:, -1:] = rgb("#343a46"); p[1:2, 1:-1] = p[-2:-1, 1:-1] = rgb("#1b1e26"); p[1:-1, 1:2] = p[1:-1, -2:-1] = rgb("#1b1e26")
    for part, c in ((0, main), (1, second)):
        tube, core = stroke(picture(kind), 3.4, c, part), stroke(picture(kind), 1.3, c, part); halo = blur(tube, 5) * .75 + blur(tube, 2) * .5
        p += rgb(c)[None, None] * halo[..., None] * .8; p = p * (1 - tube[..., None]) + rgb(c) * tube[..., None]; p = p * (1 - core[..., None] * .85) + 255 * core[..., None] * .85
    return p
for c, (main, second, _) in NEON.items():
    for i, kind in enumerate(PICTURES): save(f"sign/{c}_{i}", sign(kind, main, second))

# ---- Models and states ------------------------------------------------------------------------------------------------
T = lambda n: CN + "block/city/" + n
def model(name, parent, textures, **more): dump(f"models/block/city/{name}", {"parent": parent, "textures": {k: T(v) if ":" not in v and v[0] != "#" else v for k, v in textures.items()}, **more})
def item(name, target=None): dump(f"items/{name}", {"model": {"type": "minecraft:model", "model": target or T(name)}})
def states(name, variants): dump(f"blockstates/{name}", {"variants": variants})
def cube(from_, to, tex, faces="north south east west up down", emission=0, uv=None, cull=(), shade=None):
    e = {"from": from_, "to": to, "faces": {f: {"texture": tex, **({"uv": uv[f] if isinstance(uv, dict) else uv} if uv else {}), **({"cullface": f} if f in cull else {})} for f in faces.split()}}
    if emission: e["light_emission"] = emission; e["shade"] = False
    if shade is not None: e["shade"] = shade
    return e
turn = lambda way: {"north": 0, "east": 90, "south": 180, "west": 270}[way]
spin = lambda m, x=0, y=0, lock=False: {"model": T(m), **({"x": x} if x else {}), **({"y": y} if y else {}), **({"uvlock": True} if lock and (x or y) else {})}

for n in ("wet_asphalt", "concrete_panel", "dark_panel", "shutter", "vent"): model(n, "minecraft:block/cube_all", {"all": n}); item(n); states(n, {"": spin(n) if n != "wet_asphalt" else [spin(n, y=y) for y in (0, 90, 180, 270)]})
for n, (_, wall) in FAMILIES.items():
    for kind, parent in (("_slab", "slab"), ("_slab_top", "slab_top"), ("_stairs", "stairs"), ("_stairs_inner", "inner_stairs"), ("_stairs_outer", "outer_stairs")): model(n + kind, "minecraft:block/" + parent, {k: n for k in ("bottom", "top", "side")})
    states(n + "_slab", {"type=bottom": spin(n + "_slab"), "type=top": spin(n + "_slab_top"), "type=double": spin(n)}); item(n + "_slab"); item(n + "_stairs"); v = {}
    for face, y in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
        for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
            m = n + "_stairs" + ("" if shape == "straight" else "_" + shape[:5])
            v[f"facing={face},half=bottom,shape={shape}"] = spin(m, 0, (y + (270 if shape.endswith("left") else 0)) % 360, True); v[f"facing={face},half=top,shape={shape}"] = spin(m, 180, (y + (90 if shape.endswith("right") else 0)) % 360, True)
    states(n + "_stairs", v)
    if wall:
        for kind, parent in (("_wall_post", "template_wall_post"), ("_wall_side", "template_wall_side"), ("_wall_side_tall", "template_wall_side_tall"), ("_wall", "wall_inventory")): model(n + kind, "minecraft:block/" + parent, {"wall": n})
        dump(f"blockstates/{n}_wall", {"multipart": [{"apply": spin(n + "_wall_post"), "when": {"up": "true"}}] + [{"apply": spin(n + "_wall_side" + ("_tall" if high == "tall" else ""), 0, turn(way), True) | {"uvlock": True}, "when": {way: high}} for high in ("low", "tall") for way in ("north", "east", "south", "west")]}); item(n + "_wall")
pillar = lambda n: states(n, {"axis=y": spin(n), "axis=z": spin(n, 90), "axis=x": spin(n, 90, 90)})
model("road_line", "minecraft:block/cube_column", {"end": "wet_asphalt", "side": "road_line"}); pillar("road_line"); item("road_line")
model("steel_grate", "minecraft:block/cube_all", {"all": "steel_grate"}); states("steel_grate", {"": spin("steel_grate")}); item("steel_grate")
side = {f: [0, 0, 16, 16] for f in ("north", "south", "east", "west")}; caps = {**{f: [4, 0, 12, 2] for f in ("north", "south", "east", "west")}, "up": [4, 4, 12, 12], "down": [4, 4, 12, 12]}
model("pipe", "minecraft:block/block", {"pipe": "pipe", "collar": "pipe_collar", "particle": "pipe"}, elements=[cube([5, 0, 5], [11, 16, 11], "#pipe", "north south east west", uv=side), cube([4, 0, 4], [12, 2, 12], "#collar", uv=caps, cull=("down",)), cube([4, 14, 4], [12, 16, 12], "#collar", uv=caps, cull=("up",))]); pillar("pipe"); item("pipe")
thin = {f: [4, 0, 5, 16] for f in ("north", "south", "east", "west")}; bar = {f: [6, 6, 14, 7] for f in ("north", "south", "east", "west", "up", "down")}; red = {f: [0, 0, 4, 4] for f in ("north", "south", "east", "west", "up", "down")}
model("antenna", "minecraft:block/block", {"a": "antenna", "particle": "antenna"}, elements=[cube([7.25, 0, 7.25], [8.75, 16, 8.75], "#a", "north south east west", uv=thin), cube([3, 5, 7.6], [13, 5.8, 8.4], "#a", uv=bar), cube([4.5, 10, 7.6], [11.5, 10.8, 8.4], "#a", uv=bar), cube([7.6, 7.5, 4], [8.4, 8.3, 12], "#a", uv=bar), cube([6.5, 14, 6.5], [9.5, 16, 9.5], "#a", uv=red, emission=15)]); states("antenna", {"": spin("antenna")}); item("antenna")
for tone in ("warm", "cold"):
    n = tone + "_window"; full = {f: [0, 0, 16, 16] for f in ("north", "south", "east", "west", "up", "down")}
    model(n, "minecraft:block/block", {"side": n + "_on", "cap": "dark_panel", "particle": "dark_panel"}, elements=[cube([0, 0, 0], [16, 16, 16], "#side", "north south east west", uv=full, cull=side, emission=13), cube([0, 0, 0], [16, 16, 16], "#cap", "up down", uv=full, cull=("up", "down"))])
    model(n + "_off", "minecraft:block/cube_column", {"side": n + "_off", "end": "dark_panel"}); states(n, {"lit=true": spin(n), "lit=false": spin(n + "_off")}); item(n)
full = {f: [0, 0, 16, 16] for f in ("north", "south", "east", "west", "up", "down")}
model("snack_machine", "minecraft:block/orientable", {"top": "snack_top", "side": "snack_side", "front": "snack_front", "glow": "snack_glow", "particle": "snack_side"}, elements=[cube([0, 0, 0], [16, 16, 16], "#side", "south east west", uv=full, cull=side), cube([0, 0, 0], [16, 16, 16], "#top", "up down", uv=full, cull=("up", "down")), cube([0, 0, 0], [16, 16, 16], "#front", "north", uv=full, cull=side), cube([0, 0, -.02], [16, 16, 16], "#glow", "north", uv=full, cull=side, emission=14)])
states("snack_machine", {f"facing={w}": spin("snack_machine", 0, turn(w)) for w in ("north", "east", "south", "west")}); item("snack_machine")
# A tube on a wall, looking north, is at the south side of its block. The uv keeps the white line in the middle
def tube(run, low, high):
    """run: the axis it runs along. low and high: the box of the glass on the two other axes, by letter."""
    def box(pad, back):
        a, b = {run: 0}, {run: 16}
        for axis, (l, h, wall) in low.items(): a[axis], b[axis] = (l - pad, h + pad) if wall is None else ((15.2, 16) if wall > 0 else (0, .8)) if back else (l, h)
        return [a[k] for k in "xyz"], [b[k] for k in "xyz"]
    ends = {"x": "east west", "y": "up down", "z": "north south"}[run].split(); faces = [f for f in ("north", "south", "east", "west", "up", "down") if f not in ends]
    # On a face whose picture's up and down don't follow the tube, the picture is turned a quarter
    turned = {"y": (), "x": ("north", "south", "up", "down"), "z": ("east", "west")}[run]
    def one(a, b, uv, emission):
        e = cube(a, b, "#t", " ".join(faces), emission=emission, uv=uv)
        for f in turned: e["faces"][f]["rotation"] = 90
        for f in ends: e["faces"][f] = {"texture": "#t", "uv": [1, 0, 2, 1] if emission else [4, 0, 5, 1], "cullface": f}
        return e
    # The glow lies on the wall, 24 wide
    wide = next(k for k, v in low.items() if v[2] is None); out = next((k for k, v in low.items() if v[2] is not None), None); back = low[out][2]; at = 15.96 if back > 0 else .04
    a, b = {run: 0, wide: -5, out: at}, {run: 16, wide: 21, out: at}; face = {("z", 1): "north", ("y", 1): "down", ("y", -1): "up"}[out, back]
    glow = cube([a[k] for k in "xyz"], [b[k] for k in "xyz"], "#glow", face, emission=15, uv=[0, 0, 16, 16])
    if run == "x": glow["faces"][face]["rotation"] = 90
    return [one(*box(0, False), [0, 0, 3, 16], 15), one(*box(.6, True), [3.5, 0, 5.5, 16], 0), glow]
mid = (7, 9, None)
for n, run, low in (("up_wall", "y", {"x": mid, "z": (13.4, 15.2, 1)}), ("across_wall", "x", {"y": mid, "z": (13.4, 15.2, 1)}), ("floor", "z", {"x": mid, "y": (.8, 2.6, -1)}), ("ceiling", "z", {"x": mid, "y": (13.4, 15.2, 1)})):
    dump(f"models/block/city/tube_{n}", {"parent": "minecraft:block/block", "textures": {"particle": "#t"}, "elements": tube(run, low, None)})
dump("models/block/city/tube_item", {"parent": "minecraft:block/block", "textures": {"particle": "#t"}, "elements": [cube([7, 0, 7], [9, 16, 9], "#t", "north south east west", emission=15, uv=[0, 0, 3, 16])] + [cube([6.4, y, 6.4], [9.6, y + 1.5, 9.4], "#t", uv=[4, 0, 6, 2]) for y in (0, 14.5)]})
for c in NEON:
    n = f"{c}_neon_tube"; v = {}
    for kind in ("up_wall", "across_wall", "floor", "ceiling"): model(f"tube_{c}_{kind}", CN + f"block/city/tube_{kind}", {"t": f"tube_{c}", "glow": f"glow_{c}"})
    model(f"tube_{c}_item", CN + "block/city/tube_item", {"t": f"tube_{c}"}); item(n, T(f"tube_{c}_item"))
    for across in ("false", "true"):
        for w in ("north", "east", "south", "west"): v[f"across={across},facing={w}"] = spin(f"tube_{c}_" + ("up_wall" if across == "false" else "across_wall"), 0, turn(w))
        v[f"across={across},facing=up"] = spin(f"tube_{c}_floor", 0, 90 if across == "true" else 0); v[f"across={across},facing=down"] = spin(f"tube_{c}_ceiling", 0, 90 if across == "true" else 0)
    states(n, v); n = f"{c}_neon_sign"; v = {}
    for i in range(len(PICTURES)):
        model(f"sign_{c}_{i}", CN + "block/city/sign", {"sign": f"sign/{c}_{i}", "glow": f"glow_sign_{c}"})
        for w in ("north", "east", "south", "west"): v[f"facing={w},picture={i}"] = spin(f"sign_{c}_{i}", 0, turn(w))
    states(n, v); dump(f"models/item/{n}", {"parent": "minecraft:item/generated", "textures": {"layer0": T(f"sign/{c}_{PICTURES.index({'cyan': 'eye', 'magenta': 'heart', 'yellow': 'bolt', 'orange': 'bowl', 'green': 'cross', 'violet': 'moon'}[c])}")}}); item(n, CN + f"item/{n}")
dump("models/block/city/sign", {"parent": "minecraft:block/block", "textures": {"back": T("pipe_collar"), "particle": T("pipe_collar")}, "elements": [cube([1, 1, 14.4], [15, 15, 16], "#back", "south east west up down", uv=[0, 0, 14, 2], cull=("south",)), cube([1, 1, 14.4], [15, 15, 16], "#sign", "north", uv=[0, 0, 16, 16], emission=15), cube([-7, -7, 15.93], [23, 23, 15.93], "#glow", "north", uv=[0, 0, 16, 16], emission=15)]})
print(len(NAMES), "blocks")
