"""The people of the city, in the shape of a Minecraft player: boxes, and hand-sized pixels painted in code. Writes a skeleton with boxes for each kind (mesh/mob/*.json) and a
picture with its lights for every single person (textures/mob/*.png). Run: python3 tools/make_npcs.py [names]
Places are in pixels, as in the game: x to the character's left, y down with the chin at 0 and the feet at 24, z backwards."""
import json, math, os, sys
from PIL import Image
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../src/main/resources/assets/chromeneon"); SIZE = 128

def mix(a, b, t): return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))
def lit(c, f): return tuple(max(0, min(255, round(v * f))) for v in c[:3])
def rnd(*k):
    h = 2166136261
    for v in k: h = ((h ^ (int(v * 8) & 0xFFFF)) * 16777619) & 0xFFFFFFFF
    return ((h >> 13) ^ h) % 1000 / 1000

class Model:
    def __init__(self): self.parts, self.boxes, self.at = {}, [], [0, 0, 0]
    def part(self, name, parent, x, y, z): self.parts[name] = {"name": name, "parent": parent, "pivot": [x, y, z], "boxes": []}; return self
    def box(self, part, tag, x, y, z, w, h, d, grow=0.0):
        """tag says how it gets painted. grow makes it a little bigger than its pixels, for hair, sleeves and coats."""
        W, H = 2 * (w + d), h + d; u, v, row = self.at
        if u + W > SIZE: u, v, row = 0, v + row, 0
        assert v + H <= SIZE, "the picture is full"
        self.at = [u + W, v, max(row, H)]; self.boxes.append((tag, x, y, z, w, h, d, u, v))
        px, py, pz = self.parts[part]["pivot"]; self.parts[part]["boxes"].append([x - px, y - py, z - pz, w, h, d, u, v, grow]); return self

    def paint(self, person):
        """person(tag, side, x, y, z) gives a colour, None for nothing, or (colour, True) for something that shines."""
        im, glow = Image.new("RGBA", (SIZE, SIZE)), Image.new("RGBA", (SIZE, SIZE))
        for tag, x, y, z, w, h, d, u, v in self.boxes:
            faces = [("right", u, v + d, d, h, lambda i, j: (x, y + j, z + d - 1 - i)), ("front", u + d, v + d, w, h, lambda i, j: (x + i, y + j, z)), ("left", u + d + w, v + d, d, h, lambda i, j: (x + w - 1, y + j, z + i)),
                     ("back", u + 2 * d + w, v + d, w, h, lambda i, j: (x + w - 1 - i, y + j, z + d - 1)), ("top", u + d, v, w, d, lambda i, j: (x + i, y, z + d - 1 - j)), ("bottom", u + d + w, v, w, d, lambda i, j: (x + i, y + h - 1, z + d - 1 - j))]
            for side, fu, fv, fw, fh, where in faces:
                for i in range(fw):
                    for j in range(fh):
                        at = where(i, j); c = person(tag, side, *at)
                        if c is None: continue
                        shine = isinstance(c[0], (tuple, list)); c = c[0] if shine else c
                        if not shine:   # soft light from above, darker towards the edges, and a little unevenness: how the game's own skins look
                            f = {"top": 1.08, "front": 1, "right": .9, "left": .9, "back": .92, "bottom": .72}[side] * (1.03 - .07 * j / max(1, fh - 1)) * (.965 + .07 * rnd(*at, len(side)))
                            if side not in ("top", "bottom") and fw > 3 and i in (0, fw - 1): f *= .94
                            c = lit(c, f)
                        im.putpixel((fu + i, fv + j), (*c, 255))
                        if shine: glow.putpixel((fu + i, fv + j), (*c, 255))
        return im, glow

def human(m, waist=12):
    m.part("hips", None, 0, 12, 0).part("body", "hips", 0, 11, 0).part("head", "body", 0, 0, 0)
    m.box("head", "head", -4, -8, -4, 8, 8, 8).box("head", "hair", -4, -8, -4, 8, 8, 8, .5).box("body", "body", -4, 0, -2, 8, 12, 4).box("body", "coat", -4, 0, -2, 8, 12, 4, .28)
    for s, end in ((-1, "_r"), (1, "_l")):
        x = -8 if s < 0 else 4; lx = -4 if s < 0 else 0
        m.part("arm" + end, "body", 5 * s, 2, 0).part("fore" + end, "arm" + end, 6 * s, 6, 0).part("leg" + end, "hips", 1.9 * s, 12, 0).part("shin" + end, "leg" + end, 1.9 * s, 18, 0)
        m.box("arm" + end, "arm", x, 0, -2, 4, 6, 4).box("fore" + end, "arm", x, 5, -2, 4, 7, 4, -.02).box("arm" + end, "sleeve", x, 0, -2, 4, 6, 4, .25).box("fore" + end, "sleeve", x, 5, -2, 4, 7, 4, .23)
        m.box("leg" + end, "leg", lx, 12, -2, 4, 6, 4).box("shin" + end, "leg", lx, 17, -2, 4, 7, 4, -.02)
    return m

STEEL, DARK, BLACK = (150, 156, 170), (62, 66, 80), (28, 29, 38)
def metal(x, y, z, base=STEEL): return lit(base, 1.12 if (y + z) % 4 == 0 else .82 if rnd(x, y, z, 5) < .16 else 1)

class Person:
    """Someone's looks. top(side, x, y, z, layer) paints the clothes on the body and arms."""
    def __init__(self, skin, hair, style, eyes, top, legs, boots, light, beard=None, face=None, coat=None, glow_eyes=False, lips=None, gloves=None, things=None, brow=1):
        self.__dict__.update({k: v for k, v in locals().items() if k != "self"})

    def __call__(self, tag, side, x, y, z):
        if self.things and tag in self.things: return self.things[tag](side, x, y, z)
        f = getattr(self, "do_" + tag, None)
        return f(side, x, y, z) if f else extra(tag, side, x, y, z, self)

    def do_head(self, side, x, y, z):
        px, py = x + 4, y + 8; skin = self.skin
        if self.face:
            c = self.face(side, px, py, z)
            if c is not None: return c
        if side == "front":
            if py == 4 and px in (1, 6): return (236, 236, 240)
            if py == 4 and px in (2, 5): return (self.eyes, True) if self.glow_eyes else self.eyes
            if py == 3 and px in (1, 2, 5, 6) and self.brow: return lit(self.hair, .8)
            if py == 5 and px in (3, 4): return lit(skin, .86)
            if self.beard and (py == 7 or py == 6 and px in (0, 1, 6, 7) or py == 6 and px in (2, 5) or py == 5 and px in (0, 7)): return lit(self.beard, .95)
            if py == 6 and px in (3, 4): return self.lips or lit(skin, .7)
            if py == 6 and px in (2, 5) and self.lips: return mix(skin, self.lips, .35)
        if side in ("right", "left"):
            if self.style != "bald" and (py < 4 - (z < -2) or z > 1 and py < 6): return self.hair
            if py in (4, 5) and z in (-1, 0): return lit(skin, .88)
            if self.beard and py >= 6 and z < 0: return lit(self.beard, .9)
        if side in ("back", "top") and self.style != "bald" and (side == "top" or py < 7): return self.hair
        if side == "front" and py < 2 and self.style not in ("bald", "back"): return self.hair
        if side == "front" and py == 0: return self.hair if self.style != "bald" else skin
        return skin

    def do_hair(self, side, x, y, z):
        px, py = x + 4, y + 8; s = self.style; c = lit(self.hair, 1.1 if (x * 3 + z) % 5 == 0 else .9 if (x + z * 2) % 4 == 0 else 1)
        if s in ("bald", "shaved"): return None
        if s == "hood":
            if side == "front" and 1 <= px <= 6 and py >= 2: return None
            return self.top(side, x, 1, z, "coat") if side != "bottom" else None
        if s == "cap":
            return self.light if py == 2 and side != "top" else lit(DARK, .9) if side == "top" or py < 3 else None
        low = {"short": 3, "bob": 8, "long": 8, "messy": 4, "back": 4, "afro": 6, "bun": 4}.get(s, 3)
        if side == "top": return c
        if side == "bottom": return None
        if side == "front":
            if s == "back": return c if py == 0 else None
            if s == "messy": return c if py < 2 or py == 2 and px in (0, 2, 3, 6, 7) or py == 3 and px in (0, 7) else None
            if s in ("bob", "long"): return c if py < 2 or px in (0, 7) and py < 7 or py == 2 and px < 3 else None
            if s == "afro": return c if py < 2 or px in (0, 7) and py < 5 else None
            return c if py < 1 or py == 1 and px != 5 else None
        if side == "back": return c if py < low + 1 else None
        edge = low - (2 if z < -2 and s not in ("bob", "long") else 0)
        return c if py < edge and not (s in ("bob", "long") and z < -2 and py > 6) else None

    def do_body(self, side, x, y, z): return self.top(side, x, y, z, "body")
    def do_coat(self, side, x, y, z): return self.coat(side, x, y, z) if self.coat else None
    def do_arm(self, side, x, y, z):
        if y >= 10: return self.gloves or self.skin
        return self.top(side, x, y, z, "arm") or self.skin
    def do_sleeve(self, side, x, y, z): return self.coat(side, x, y, z) if self.coat and y < 10 and side != "bottom" else None
    def do_leg(self, side, x, y, z):
        if y >= 21: return lit(self.boots, 1.25) if y == 21 else self.boots if y < 23 else lit(self.boots, .6)
        if side == "front" and y == 18: return lit(self.legs, 1.18)
        if y == 12: return lit(self.legs, .6) if not (side == "front" and x in (-1, 0)) else self.light
        return self.legs if x not in (-1, 0) or side != "front" else lit(self.legs, .86)
    def do_tail(self, side, x, y, z): return lit(self.coat(side, x, 8, z) or self.legs, 1.0 if y < 21 else .8)
    def do_locks(self, side, x, y, z): return lit(self.hair, 1.08 if (x + y) % 3 == 0 else .92)
    def do_brim(self, side, x, y, z): return lit(DARK, .9)
    def do_crown(self, side, x, y, z): return self.light if y == -10 and side != "top" else lit(DARK, .95)

def extra(tag, side, x, y, z, p):
    """Weapons and implants, the same on everyone apart from the colour of their lights."""
    on = lambda c=None: (c or p.light, True)
    if tag == "machete": return lit((70, 58, 50), 1) if z > -3 else on() if y == (12 if side != "bottom" else 12) and side in ("left", "right", "bottom") else metal(x, y, z, (112, 118, 134))
    if tag == "gun": return on() if side in ("left", "right") and y == 10 and z in (-6, -5, -4) else metal(x, y, z, (70, 74, 88))
    if tag == "mag": return metal(x, y, z, (48, 50, 62))
    if tag == "tablet": return on((255, 196, 110)) if side == "top" and (z % 2 == 0 or x in (5, 6)) else (36, 34, 42)
    if tag == "grip": return (96, 40, 48) if z % 2 else (40, 34, 42)
    if tag == "katana": return on((255, 70, 86)) if side == "bottom" else metal(x, y, z, (196, 202, 216))
    if tag == "mantis": return on((255, 70, 86)) if side == "front" else metal(x, y, z, (120, 126, 142))
    if tag == "fist": return on() if (side in ("left", "right") and y in (8,) and z in (-1, 0)) or side == "bottom" and x % 3 == 0 else (52, 54, 66) if y == 10 else metal(x, y, z, (134, 140, 156))
    if tag == "reel": return on((255, 120, 60)) if y == 10 else (46, 48, 60)
    if tag == "cannon": return on((255, 150, 60)) if side == "front" and x == 5 or side in ("left", "right") and y == 9 and z in (-4, -3) else metal(x, y, z, (92, 98, 114))
    if tag == "pistol": return on() if side in ("left", "right") and z == -3 and y == 11 else metal(x, y, z, (64, 68, 82))
    if tag == "spine": return on((60, 236, 220)) if y % 3 == 1 and side == "back" else metal(x, y, z, (128, 134, 150))
    if tag == "core": return on((255, 48, 60)) if side == "front" and (x, y) in ((-1, 4), (0, 4), (-1, 5), (0, 5), (-1, 3), (0, 6)) else (44, 40, 50)
    if tag == "deck": return on((80, 220, 255)) if side in ("left", "front") and (y + z) % 3 == 0 else (54, 58, 74)
    if tag == "plate": return lit((104, 110, 126), 1.1 if y < 1 else .95) if (y + x) % 5 else (60, 64, 78)
    if tag == "coil": return on((150, 190, 255)) if y % 2 == 0 else (176, 112, 70)
    if tag == "heart": return on((255, 70, 110)) if side == "front" else (70, 40, 54)
    if tag == "nerve": return on((120, 255, 190)) if (x + z) % 3 == 0 else (52, 56, 70)
    if tag == "brace": return on() if side == "front" and x in (-3, 2) and y in (19, 20) else metal(x, y, z, (118, 124, 140)) if y in (17, 21) or side == "back" or x in (-5, -1, 0, 4) else None
    if tag == "emitter": return on((190, 140, 255)) if side in ("left", "right", "back") and y == 11 else (58, 60, 76)
    if tag == "rocket": return on((255, 170, 70)) if side == "back" else (206, 66, 54) if z < -2 else metal(x, y, z, (120, 126, 140))
    raise KeyError(tag)

# ---- The kinds of people --------------------------------------------------------------------------------------------
def ganger(gun):
    m = human(Model())
    m.part("mohawk", "head", 0, -8, 0).box("mohawk", "locks", -1, -11, -4, 2, 3, 8).part("ponytail", "head", 0, -6, 4).box("ponytail", "locks", -1, -7, 4, 2, 8, 2)
    if gun: m.part("gun", "fore_r", -6, 11, -1).box("gun", "gun", -7, 10, -9, 2, 2, 9).box("gun", "gun", -7, 12, -2, 2, 2, 1).part("mag", "gun", -6, 11.5, -4).box("mag", "mag", -7, 12, -5, 2, 4, 2)
    else: m.part("blade", "fore_r", -6, 11, -.5).box("blade", "machete", -6, 10, -18, 1, 3, 15).box("blade", "machete", -6, 11, -3, 1, 1, 5)
    return m
def psycho():
    m = human(Model())
    m.part("mohawk", "head", 0, -8, 0).box("mohawk", "locks", -1, -11, -4, 2, 3, 8).part("ponytail", "head", 0, -6, 4).box("ponytail", "locks", -1, -7, 4, 2, 8, 2)
    m.part("blade", "fore_r", -6, 11, -.5).box("blade", "grip", -7, 10, -3, 1, 1, 5).part("tip", "blade", -6, 11, -3).box("tip", "katana", -7, 10, -20, 1, 2, 17)
    for s, end in ((-1, "_r"), (1, "_l")):
        a, x = -8 if s < 0 else 4, -9 if s < 0 else 8
        m.part("mantis" + end, "fore" + end, 6 * s, 9, 0).box("mantis" + end, "mantis", x, 8, -2, 1, 8, 2).part("sting" + end, "mantis" + end, 6 * s, 16, -1).box("sting" + end, "mantis", x, 16, -2, 1, 10, 1)
        m.part("fist" + end, "fore" + end, 6 * s, 9, 0).box("fist" + end, "fist", a - 1, 6, -3, 6, 7, 6)
        m.part("reel" + end, "fore" + end, 6 * s, 10, 0).box("reel" + end, "reel", a, 9, -2, 4, 2, 4, .55)
        m.part("plate" + end, "arm" + end, 5 * s, 2, 0).box("plate" + end, "plate", a, -1, -2, 4, 3, 4, .6)
        m.part("brace" + end, "shin" + end, 1.9 * s, 18, 0).box("brace" + end, "brace", -4 if s < 0 else 0, 17, -2, 4, 5, 4, .5)
    m.part("cannon", "fore_l", 6, 9.5, -1).box("cannon", "cannon", 4, 8, -9, 3, 3, 9).part("pistol", "fore_l", 6, 11, -1).box("pistol", "pistol", 5, 10, -7, 2, 2, 6).box("pistol", "pistol", 5, 12, -2, 2, 2, 1)
    m.part("spine", "body", 0, 5, 2).box("spine", "spine", -1, 0, 2, 2, 10, 1).part("core", "body", 0, 4, -2).box("core", "core", -2, 2, -3, 4, 5, 1).part("deck", "head", 4, -5, 0).box("deck", "deck", 4, -7, -1, 1, 4, 3)
    m.part("coils", "body", 0, 1, 2).box("coils", "coil", -4, -1, 2, 2, 5, 2).box("coils", "coil", 2, -1, 2, 2, 5, 2).part("heart", "body", 2, 3, -2).box("heart", "heart", 1, 2, -3, 2, 2, 1)
    m.part("rocket", None, 0, 40, 0).box("rocket", "rocket", -1, 39, -4, 2, 2, 7)
    m.part("nerve", "body", 0, 0, 0).box("nerve", "nerve", -2, -1, -2, 4, 1, 4, .3).part("emitters", "hips", 0, 11, 0).box("emitters", "emitter", -5, 10, -1, 1, 3, 2).box("emitters", "emitter", 4, 10, -1, 1, 3, 2)
    return m
def fixer():
    m = human(Model())
    m.part("tail_r", "hips", -2, 12, 0).box("tail_r", "tail", -4, 12, -2, 4, 9, 4, .35).part("tail_l", "hips", 2, 12, 0).box("tail_l", "tail", 0, 12, -2, 4, 9, 4, .35)
    m.part("tablet", "fore_l", 6, 11, -1).box("tablet", "tablet", 3, 11, -8, 6, 1, 7)
    m.part("hat", "head", 0, -8, 0).box("hat", "brim", -6, -8, -6, 12, 1, 12).box("hat", "crown", -4, -12, -4, 8, 4, 8, .05).part("ponytail", "head", 0, -6, 4).box("ponytail", "locks", -1, -8, 4, 3, 3, 3)
    return m
def kiln():
    m = human(Model())
    m.part("jaw", "head", 0, -7, -4).box("jaw", "visor", -4, -11, -5, 8, 5, 1, .3)
    m.part("furnace", "body", 0, 5, 0).box("furnace", "furnace", -5, 0, -5, 10, 9, 3).box("furnace", "boiler", -5, -1, 2, 10, 10, 4).box("furnace", "stack", -5, -9, 3, 2, 8, 2).box("furnace", "stack", 3, -9, 3, 2, 8, 2)
    for s, end in ((-1, "_r"), (1, "_l")):
        a = -10 if s < 0 else 4; b = -10 if s < 0 else 3
        m.part("pad" + end, "arm" + end, 6 * s, 1, 0).box("pad" + end, "bone", a, -3, -4, 6, 6, 8).part("fist" + end, "fore" + end, 6 * s, 9, 0).box("fist" + end, "gauntlet", b, 7, -4, 7, 8, 8).box("fist" + end, "piston", (-11 if s < 0 else 10), 3, -1, 1, 7, 2)
        m.part("boot" + end, "shin" + end, 1.9 * s, 18, 0).box("boot" + end, "boot", -5 if s < 0 else 0, 17, -3, 5, 7, 6).part("thigh" + end, "leg" + end, 1.9 * s, 13, 0).box("thigh" + end, "bone2", -5 if s < 0 else 1, 12, -3, 4, 4, 6)
    return m

def rook():
    """Tall and narrow: a battlement for a collar, a coat in four strips, a lance, and a second pair of arms folded on his back like the legs of a crane."""
    m = human(Model())
    m.part("mask", "head", 0, -4, -4).box("mask", "mask", -4, -8, -5, 8, 9, 1, .15).part("collar", "body", 0, 1, 0).box("collar", "collar", -5, -4, -4, 10, 5, 8, .1)
    for s, end in ((-1, "_r"), (1, "_l")):
        a = -9 if s < 0 else 4
        m.part("pad" + end, "arm" + end, 6 * s, 1, 0).box("pad" + end, "pad", a, -2, -3, 5, 3, 6, .1)
        m.part("tail" + end, "hips", 2 * s, 11, 2).box("tail" + end, "tail", -4 if s < 0 else 0, 11, 1, 4, 12, 1, .15).part("side" + end, "hips", 4 * s, 11, 0).box("side" + end, "tail", -5 if s < 0 else 4, 11, -2, 1, 11, 4, .1)
        m.part("arm2" + end, "body", 3 * s, 3, 3).box("arm2" + end, "crane", 3 * s - 1, 2, 2, 2, 11, 2).part("fore2" + end, "arm2" + end, 3 * s, 12, 3).box("fore2" + end, "crane", 3 * s - 1, 12, 2, 2, 9, 2, -.1).part("edge" + end, "fore2" + end, 3 * s, 20, 3).box("edge" + end, "edge", (-3 if s < 0 else 3) - (0 if s < 0 else 1), 20, 1, 1, 15, 3)
    m.part("back", "body", 0, 4, 2).box("back", "hub", -3, 1, 2, 6, 6, 2)
    m.part("lance", "fore_r", -6, 11, -1).box("lance", "lance", -7, 10, -22, 2, 2, 30).box("lance", "rail", -7, 9, -20, 2, 1, 14).box("lance", "point", -6, 10, -28, 1, 2, 6)
    return m

def grist():
    """A broad man under a scrapyard: plates bolted to his shoulders, a magnet for a left hand, and a hammer made of an engine block."""
    m = human(Model())
    m.part("jaw", "head", 0, -7, -4).box("jaw", "visor", -4, -8, -5, 8, 7, 1, .25)
    m.part("blade", "fore_r", -6, 11, -.5).box("blade", "haft", -7, 10, -15, 2, 2, 20).box("blade", "hammer", -10, 6, -23, 8, 10, 8)
    m.part("magnet", "fore_l", 6, 10, 0).box("magnet", "magnet", 3, 8, -3, 6, 5, 6).box("magnet", "pole", 3, 13, -3, 2, 3, 6).box("magnet", "pole", 7, 13, -3, 2, 3, 6)
    m.part("plate", "body", 0, 4, -2).box("plate", "scrap", -5, 1, -4, 10, 8, 2).part("pack", "body", 0, 4, 2).box("pack", "pack", -5, 0, 2, 10, 10, 4).box("pack", "pipe", -4, -7, 3, 2, 7, 2)
    for s, end in ((-1, "_r"), (1, "_l")):
        m.part("pad" + end, "arm" + end, 6 * s, 1, 0).box("pad" + end, "scrap", -10 if s < 0 else 4, -3, -4, 6, 5, 8).part("boot" + end, "shin" + end, 1.9 * s, 18, 0).box("boot" + end, "boot", -5 if s < 0 else 0, 18, -3, 5, 6, 6)
    return m
def vesper():
    """Hangs in the air with her feet pointing down. A ring of light behind her head, and cables where her hair used to be."""
    m = human(Model())
    m.part("halo", "head", 0, -5, 5).box("halo", "halo", -8, -13, 5, 16, 16, 1).part("collar", "body", 0, 0, 0).box("collar", "collar", -5, -2, -3, 10, 3, 6, .1)
    for i, x in enumerate((-3, -1, 1, 3)): m.part(f"cable_{i}", "head", x, -3, 4).box(f"cable_{i}", "cable", x - 1, -4, 4, 1, 9, 1).part(f"end_{i}", f"cable_{i}", x, 5, 4.5).box(f"end_{i}", "cable", x - 1, 5, 4, 1, 10, 1)
    for s, end in ((-1, "_r"), (1, "_l")):
        m.part("tail" + end, "hips", 2 * s, 11, 2).box("tail" + end, "robe", -4 if s < 0 else 0, 11, 1, 4, 14, 1, .15).part("side" + end, "hips", 4 * s, 11, 0).box("side" + end, "robe", -5 if s < 0 else 4, 11, -2, 1, 13, 4, .1)
        m.part("cuff" + end, "fore" + end, 6 * s, 9, 0).box("cuff" + end, "cuff", -9 if s < 0 else 3, 7, -3, 6, 4, 6)
    return m
def kessa():
    """A wide hat, a long coat, and one sword."""
    m = human(Model())
    m.part("hat", "head", 0, -7, 0).box("hat", "straw", -8, -8, -8, 16, 1, 16).box("hat", "straw", -5, -10, -5, 10, 2, 10).box("hat", "straw", -2, -12, -2, 4, 2, 4)
    m.part("ponytail", "head", 0, -4, 4).box("ponytail", "locks", -1, -5, 4, 2, 11, 2)
    m.part("blade", "fore_r", -6, 11, -.5).box("blade", "grip", -7, 10, -3, 1, 1, 7).part("tip", "blade", -6, 11, -3).box("tip", "steel", -7, 10, -23, 1, 2, 20)
    m.part("sheath", "hips", 4, 11, 0).box("sheath", "sheath", 4, 10, -4, 1, 2, 20)
    for s, end in ((-1, "_r"), (1, "_l")):
        m.part("tail" + end, "hips", 2 * s, 11, 2).box("tail" + end, "tail", -4 if s < 0 else 0, 11, 1, 4, 11, 1, .2).part("side" + end, "hips", 4 * s, 11, 0).box("side" + end, "tail", -5 if s < 0 else 4, 11, -2, 1, 10, 4, .15)
        m.part("wide" + end, "fore" + end, 6 * s, 6, 0).box("wide" + end, "wide", -9 if s < 0 else 3, 5, -3, 6, 5, 6)
    return m
def matron():
    """A machine as large as a van: a body with one eye, four arms with a rotor each, two guns, and a back full of drones that aren't finished yet."""
    m = Model()
    m.part("hull", None, 0, 8, 0).box("hull", "hull", -8, 3, -9, 16, 9, 18).part("eye", "hull", 0, 7, -9).box("eye", "eye", -3, 5, -12, 6, 5, 3).part("brow", "hull", 0, 3, -9).box("brow", "brow", -6, 2, -11, 12, 2, 4)
    m.part("back", "hull", 0, 3, 3).box("back", "cells", -6, -2, 0, 12, 5, 9).part("belly", "hull", 0, 12, 0).box("belly", "belly", -4, 12, -5, 8, 3, 10)
    for i, (x, z) in enumerate(((-1, -1), (1, -1), (-1, 1), (1, 1))):
        m.part(f"arm_{i}", "hull", 8 * x, 5, 6 * z).box(f"arm_{i}", "beam", 8 if x > 0 else -14, 4, 6 * z - 1, 6, 2, 2).part(f"rotor_{i}", f"arm_{i}", 14 * x, 4, 6 * z).box(f"rotor_{i}", "rotor", 14 * x - 5, 3, 6 * z - 5, 10, 1, 10)
    for s, end in ((-1, "_r"), (1, "_l")): m.part("gun" + end, "hull", 7 * s, 11, -6).box("gun" + end, "gun", 7 * s - 1, 10, -14, 2, 2, 10)
    return m

# ---- Clothes --------------------------------------------------------------------------------------------------------
def jacket(cloth, shirt, light, style=0, sleeves=10):
    """An open jacket over a shirt, with thin lines of light."""
    def top(side, x, y, z, layer):
        if layer == "arm" and y >= sleeves: return None
        if layer in ("arm", "coat"):
            if style == 1 and y == 3 and layer == "arm": return (light, True)
            if style == 2 and layer == "arm" and side in ("left", "right") and z == 0 and y < 9: return (light, True)
            return lit(cloth, 1.15 if y == 0 else 1)
        if side == "front":
            open_ = 1 if y < 3 else 2 if style == 0 else 1
            if -open_ <= x < open_: return shirt if not (y == 0 and x in (-1, 0)) else None or shirt
            if x in (-open_ - 1, open_): return lit(cloth, 1.3)
            if style == 1 and y == 8: return (light, True)
            if style == 0 and y == 7 and x in (-4, -3, 2, 3): return lit(cloth, .7)
        if side == "back":
            if style == 0 and 2 <= y <= 6 and (abs(x + .5) + abs(y - 4) in (2.5,)): return (light, True)
            if style == 2 and x in (-1, 0) and 1 <= y < 10: return (light, True)
            if style == 1 and y in (3, 4) and -3 <= x <= 2: return (light, True) if (x + y) % 2 else lit(cloth, .7)
        if y == 11: return lit(cloth, .65)
        return cloth
    return top
def vest(cloth, skin, light):
    """No sleeves: bare arms with a painted band."""
    def top(side, x, y, z, layer):
        if layer == "arm": return (light, True) if y == 7 and side != "back" else lit(skin, .72) if y in (3, 4) and (x + z + y) % 3 == 0 else None
        if layer == "coat": return cloth
        if side == "front" and y < 2 and -2 <= x < 2: return skin
        if y == 6: return (light, True) if side == "front" and x % 2 == 0 else lit(cloth, .7)
        return lit(cloth, 1.2) if side == "front" and x in (-3, 2) else cloth
    return top
def shirt(cloth, tie=None, torn=True, stripes=None, sleeves=10, skin=None, badge=None):
    def top(side, x, y, z, layer):
        if layer == "arm" and y >= sleeves: return None
        if torn and skin and rnd(x, y, z, 9) < .09 and y > 2: return lit(skin, .9)
        if torn and rnd(x, y, z, 11) < .05: return lit(cloth, .6)
        if side == "front" and layer == "body":
            if tie and x == 0 and 0 < y < 8: return tie
            if x in (-1, 0) and y == 0: return skin or cloth
            if badge and y == 3 and x in (1, 2): return badge
        if stripes and y % 4 == 1: return stripes
        return lit(cloth, 1.1 if y == 0 else 1) if y < 11 else lit(cloth, .7)
    return top
def longcoat(cloth, trim, light, fur=None):
    def coat(side, x, y, z):
        if side == "front" and -1 <= x < 1 and y < 12: return None
        if y in (0, 1) and fur: return lit(fur, 1.1 if (x + z) % 2 else .85)
        if side == "front" and x in (-2, 1): return trim
        if y == 9 and abs(x) > 4: return trim
        return lit(cloth, .93 if (x + z) % 4 == 0 else 1)
    return coat

# Marks of cyberware on a face
def chrome_half(light, eye=(255, 60, 70)):
    def face(side, px, py, z):
        if side == "front" and px >= 4:
            if py == 4 and px in (5, 6): return (eye, True)
            if py == 4 or px == 4: return (46, 48, 60)
            if py >= 2: return (150, 156, 172) if (px + py) % 5 else (96, 100, 116)
        if side == "left" and 2 <= py and z < 2: return (light, True) if py == 5 and z in (-1, 0) else (138, 144, 160)
    return face
def visor(light, high=3):
    def face(side, px, py, z):
        if side == "front" and py in (high, high + 1): return (light, True) if py == high + 1 and 0 < px < 7 else (30, 30, 40)
        if side in ("left", "right") and py in (high, high + 1) and z < 1: return (40, 40, 52)
    return face
def respirator(light, cloth=(52, 54, 66)):
    def face(side, px, py, z):
        if side == "front" and py >= 5: return (light, True) if py == 6 and px in (1, 6) else lit(cloth, 1.4) if py == 5 or px in (2, 5) else cloth
        if side in ("left", "right") and py >= 5 and z < 0: return cloth
    return face
def goggles(light):
    def face(side, px, py, z):
        if side == "front" and py in (3, 4): return (light, True) if px in (1, 2, 5, 6) and py == 4 or px in (1, 5) else (44, 44, 54)
        if side in ("left", "right") and py in (3, 4): return (60, 52, 46)
    return face
def glasses(light, rim=(214, 170, 90)):
    def face(side, px, py, z):
        if side == "front" and py in (4, 5) and px in (1, 2, 5, 6): return (light, True) if py == 4 else rim
        if side == "front" and py == 4 and px in (3, 4) or side in ("left", "right") and py == 4 and z < 0: return rim
    return face
def lines(light, skin):
    """Thin seams where the plates under the skin meet."""
    def face(side, px, py, z):
        if side == "front" and ((px, py) in ((1, 5), (1, 6), (2, 7), (6, 5), (6, 6), (5, 7), (3, 2), (3, 1)) ): return lit(skin, .55)
        if side == "front" and (px, py) in ((0, 5), (7, 5)): return (light, True)
    return face
def cracked(light, skin):
    def face(side, px, py, z):
        if side == "front" and (px, py) in ((5, 2), (6, 3), (6, 5), (7, 6), (5, 6), (2, 5)): return (light, True)
        if side == "front" and py >= 5 and px in (5, 6, 7): return (90, 94, 110)
    return face

P1, P2, P3, P4, P5 = (242, 200, 168), (222, 170, 130), (178, 122, 84), (128, 84, 58), (92, 60, 44)
def gangers():
    A, B, C = (255, 104, 52), (255, 64, 176), (214, 246, 70); out = {}
    dark = (54, 52, 64)
    looks = [
        [Person(P2, (226, 84, 40), "shaved", (70, 90, 120), vest((72, 56, 56), P2, A), (58, 60, 76), (40, 36, 42), A, face=respirator(A), gloves=(48, 44, 52)), Person(P4, (30, 26, 32), "short", (60, 40, 30), jacket((104, 56, 44), (60, 58, 68), A), (48, 50, 64), (36, 32, 38), A, beard=(34, 28, 32)),
         Person(P1, (240, 150, 60), "bob", (60, 130, 110), jacket((66, 60, 70), (170, 74, 50), A, 1), (74, 60, 60), (40, 36, 42), A, lips=(170, 60, 60), face=lines(A, P1)), Person(P3, (120, 116, 128), "cap", (80, 60, 40), vest((86, 76, 66), P3, A), (60, 58, 70), (38, 34, 40), A, beard=(90, 86, 96), face=goggles(A))],
        [Person(P1, (250, 90, 180), "messy", (120, 70, 150), jacket((50, 44, 70), (220, 220, 232), B, 2), (40, 40, 56), (60, 40, 66), B, face=visor(B)), Person(P5, (240, 236, 246), "bob", (150, 60, 120), jacket((96, 44, 86), (40, 38, 50), B, 1), (44, 40, 58), (34, 30, 42), B, lips=(200, 60, 130)),
         Person(P2, (60, 40, 90), "back", (90, 60, 130), jacket((44, 46, 66), (110, 50, 100), B, 0), (52, 48, 68), (36, 32, 46), B, face=respirator(B, (70, 50, 78))), Person(P3, (30, 28, 40), "short", (90, 50, 60), vest((66, 48, 80), P3, B), (42, 42, 58), (36, 32, 44), B, beard=(32, 28, 40), face=lines(B, P3))],
        [Person(P3, (40, 36, 34), "hood", (90, 110, 40), jacket((80, 88, 58), (48, 50, 56), C, 1), (56, 58, 62), (44, 42, 40), C, face=goggles(C)), Person(P1, (200, 230, 90), "messy", (90, 130, 60), jacket((58, 62, 58), (190, 200, 90), C, 0), (62, 64, 70), (42, 42, 44), C, face=lines(C, P1)),
         Person(P4, (28, 28, 30), "long", (110, 90, 40), vest((74, 82, 54), P4, C), (50, 54, 58), (40, 40, 42), C, lips=(140, 60, 60)), Person(P2, (92, 62, 40), "hood", (70, 80, 90), jacket((52, 58, 52), (90, 96, 70), C, 2), (66, 62, 58), (42, 40, 40), C, face=respirator(C, (60, 64, 54)))]]
    for g, crew in enumerate(looks):
        for f, person in enumerate(crew): out[f"{g}_{f}"] = person
    return out
def guards():
    """The tower's own people: dark armour with white plates, and all of them look alike on purpose."""
    L = (120, 226, 255); W, N = (222, 226, 234), (40, 44, 58)
    def armour(side, x, y, z, layer):
        if layer == "arm":
            if y >= 10: return None
            if y < 4: return lit(W, 1.05 if y == 0 else .82 if y == 3 else 1)
            return (L, True) if y == 5 and side in ("left", "right", "front") else lit(W, .9) if y in (7, 8, 9) and side != "back" else N
        if side in ("front", "back") and y < 7 and -3 <= x < 3:
            if side == "front" and y == 2 and x in (-3, -2): return (L, True)
            return lit(W, .8 if y == 6 or x in (-1, 0) and side == "front" else 1)
        if y in (9, 10): return lit(N, 1.5) if x % 3 else lit(N, .7)
        return N
    def helmet(high):
        def face(side, px, py, z):
            if side == "front": return (L, True) if py == high and 0 < px < 7 else (24, 27, 38) if py in (high - 1, high + 1) else lit(W, .95 if py < 6 else .75)
            return lit(W, .9 if py > 5 else 1) if side in ("left", "right", "top", "back") else None
        return face
    return {f"3_{i}": Person(skin, N, "bald", (120, 200, 230), armour, (50, 54, 70), (30, 33, 44), L, face=helmet(high), gloves=(34, 37, 48)) for i, (skin, high) in enumerate(((P2, 4), (P4, 3), (P1, 3), (P5, 4)))}
def psychos():
    R = (255, 60, 70)
    return [Person(P1, (92, 66, 48), "short", R, shirt((226, 228, 234), (150, 40, 46), skin=P1), (52, 56, 76), (38, 34, 36), R, face=chrome_half(R), glow_eyes=True),                                   # someone from an office
            Person(P4, (28, 26, 30), "afro", R, shirt((214, 150, 60), stripes=(120, 60, 50), skin=P4), (64, 76, 110), (228, 228, 232), R, face=cracked(R, P4), glow_eyes=True, lips=(150, 70, 70)),
            Person(P2, (54, 60, 74), "hood", R, shirt((74, 82, 104), skin=P2), (48, 48, 58), (190, 70, 60), R, face=lines(R, P2), glow_eyes=True, beard=(70, 58, 52)),                                         # a hoodie
            Person(P3, (206, 206, 214), "long", R, shirt((150, 206, 200), badge=(230, 60, 60), skin=P3), (140, 190, 188), (230, 232, 236), R, face=chrome_half((80, 220, 255)), glow_eyes=True),                 # a nurse
            Person(P1, (190, 60, 50), "shaved", R, shirt((60, 58, 66), sleeves=0, skin=P1), (92, 82, 60), (54, 46, 40), R, face=cracked(R, P1), glow_eyes=True, beard=(170, 60, 46)),                            # bare arms
            Person(P2, (30, 30, 40), "back", R, jacket((110, 34, 44), (230, 226, 220), (255, 170, 60), 1), (34, 34, 44), (30, 28, 34), R, face=visor(R), glow_eyes=True),
            Person(P5, (20, 20, 24), "bald", R, shirt((236, 150, 50), stripes=(250, 236, 150), skin=P5), (70, 74, 86), (60, 50, 40), R, face=chrome_half(R), glow_eyes=True, beard=(24, 22, 26)),               # a road worker
            Person(P1, (120, 200, 190), "bun", R, shirt((60, 40, 80), stripes=(200, 80, 160), skin=P1), (36, 36, 48), (200, 80, 160), R, face=lines(R, P1), glow_eyes=True, lips=(60, 50, 90))]
def fixers():
    W = (255, 190, 96)
    return [Person(P4, (226, 226, 232), "back", (90, 60, 40), jacket((60, 58, 72), (186, 150, 96), W), (50, 50, 62), (120, 84, 50), W, face=glasses((255, 206, 130)), coat=longcoat((62, 60, 76), (196, 154, 84), W), beard=(216, 216, 224)),
            Person(P1, (126, 66, 160), "bob", (70, 120, 90), jacket((70, 40, 58), (230, 224, 214), W), (52, 40, 54), (44, 34, 42), W, coat=longcoat((86, 42, 60), (220, 176, 110), W, (232, 226, 218)), lips=(176, 48, 70)),
            Person(P2, (96, 82, 72), "short", (80, 90, 110), jacket((96, 84, 66), (210, 206, 196), W), (70, 62, 56), (60, 44, 34), W, coat=longcoat((120, 100, 72), (74, 58, 44), W), beard=(118, 104, 94)),
            Person(P5, (28, 24, 28), "afro", (110, 70, 40), jacket((40, 78, 80), (236, 170, 80), W), (44, 46, 58), (56, 40, 36), W, coat=longcoat((38, 86, 88), (240, 176, 84), W), lips=(140, 50, 50), face=None)]
def the_kiln():
    E, BONE, SOOT = (255, 142, 40), (206, 198, 178), (48, 44, 46)
    bone = lambda side, x, y, z: lit(SOOT, 1.1) if rnd(x, y, z, 3) < .10 or (y % 5 == 4 and side != "top") else lit(BONE, .9 if rnd(x, y, z, 8) < .3 else 1)
    iron = lambda side, x, y, z: lit((74, 70, 74), 1.25 if (x + y) % 6 == 0 else 1)
    things = {"bone": lambda s, x, y, z: (E, True) if s in ("left", "right") and y == 1 and z in (-1, 0) else bone(s, x, y, z), "bone2": bone, "stack": lambda s, x, y, z: (E, True) if s == "top" else iron(s, x, y, z) if y > -7 else SOOT,
              "furnace": lambda s, x, y, z: ((E if (y + x) % 3 else (255, 220, 120)), True) if s == "front" and -3 <= x <= 2 and 2 <= y <= 6 and y % 2 == 0 else SOOT if s == "front" and -4 <= x <= 3 and 1 <= y <= 7 else bone(s, x, y, z),
              "boiler": lambda s, x, y, z: (E, True) if s == "back" and y in (2, 6) and x % 3 == 0 else iron(s, x, y, z), "gauntlet": lambda s, x, y, z: (E, True) if y == 9 and s != "back" and (x + z) % 2 or s == "bottom" and (x + z) % 4 == 0 else iron(s, x, y, z) if y > 11 else bone(s, x, y, z),
              "piston": lambda s, x, y, z: (210, 214, 224) if y < 7 else iron(s, x, y, z), "boot": lambda s, x, y, z: (E, True) if y == 19 and s == "front" else iron(s, x, y, z) if y > 21 else bone(s, x, y, z), "visor": lambda s, x, y, z: (30, 60, 50) if s == "front" and y in (-9, -8) and -3 <= x <= 2 else iron(s, x, y, z)}
    def scars(side, px, py, z):
        if side == "front" and (px, py) in ((6, 5), (6, 6), (7, 4), (2, 5)): return lit(P2, .7)
    return Person(P2, (150, 146, 144), "shaved", E, shirt((84, 60, 44), skin=P2, torn=False), (62, 52, 46), SOOT, E, face=scars, glow_eyes=True, beard=(172, 166, 160), things=things)

def the_rook():
    COLD, INK, IVORY, GREY = (206, 226, 255), (24, 25, 33), (232, 234, 240), (92, 97, 114)
    cloth = lambda side, x, y, z: lit(INK, 1.35 if (x * 2 + z) % 7 == 0 else .85 if rnd(x, y, z, 21) < .12 else 1)
    steel = lambda side, x, y, z: lit((58, 62, 76), 1.3 if (y + z) % 5 == 0 else .8 if rnd(x, y, z, 4) < .15 else 1)
    def mask(side, x, y, z):   # plain ivory with two narrow slits, one crack, and nothing else
        px, py = x + 4, y + 8
        if side == "front":
            if px in (2, 5) and 2 <= py <= 5: return (COLD, True)
            if px in (1, 6) and py == 3 or px in (2, 5) and py in (1, 6): return (60, 64, 78)
            if (px, py) in ((3, 0), (3, 1), (4, 7), (4, 8)): return (120, 124, 138)
            if py == 8 and px in (0, 7) or py == 0 and px in (0, 7): return None
            return lit(IVORY, 1 - .02 * py - (.05 if px in (0, 7) else 0))
        return lit(IVORY, .8) if side != "back" else (40, 42, 52)
    def collar(side, x, y, z):   # the top of a tower: every other block is missing
        if side == "bottom": return None
        if side == "top": return None
        across = x if side in ("front", "back") else z
        if y < -2 and (across + 20) % 4 >= 2: return None
        if side == "front" and y < -1 and -3 <= x <= 2: return None
        if y == 0: return (COLD, True) if (across + 20) % 4 < 2 else lit(INK, 1.5)
        return lit(GREY, 1.15) if y == -4 else lit(INK, 1.25)
    def crane(side, x, y, z): return (COLD, True) if y in (4, 14) and side != "front" else lit(GREY, 1.2) if y in (3, 5, 11, 12, 13) else steel(side, x, y, z)
    def edge(side, x, y, z):
        if z == 1 and side in ("left", "right", "front"): return (COLD, True) if y > 21 else IVORY
        if y > 32 and z == 3: return None
        return lit((150, 156, 174), 1 - .012 * (y - 20)) if z == 2 else lit((78, 82, 98), 1)
    things = {"mask": mask, "collar": collar, "crane": crane, "edge": edge, "hub": lambda s, x, y, z: (COLD, True) if s == "back" and x in (-1, 0) and y in (3, 4) else lit(GREY, .9) if (x + y) % 3 else steel(s, x, y, z),
              "pad": lambda s, x, y, z: lit(IVORY, .95) if y == -2 or s == "top" and (z in (-3, 2) or x in (-9, 8)) else lit(INK, 1.4) if y == -1 else lit(GREY, 1),
              "tail": lambda s, x, y, z: IVORY if y == 22 and (x + z) % 2 == 0 else lit(GREY, 1) if y == 11 else cloth(s, x, y, z), "lance": lambda s, x, y, z: (COLD, True) if s in ("left", "right") and y == 11 and z % 6 in (0, 1) and z < -2 else IVORY if z in (4, 5, -3) else steel(s, x, y, z),
              "rail": lambda s, x, y, z: IVORY if z in (-20, -7) else lit(GREY, 1.1), "point": lambda s, x, y, z: (COLD, True) if z < -26 or y == 10 and z % 2 == 0 else lit((190, 196, 212), 1)}
    coat = lambda side, x, y, z: (COLD, True) if side == "front" and x == -1 and 2 <= y <= 9 and y % 2 == 0 else IVORY if side == "front" and x in (-2, 1) and y < 2 else lit(GREY, .9) if y == 10 else cloth(side, x, y, z)
    top = lambda side, x, y, z, layer: (IVORY if layer == "arm" and y in (10, 11) else lit(INK, 1.25 if y == 4 and layer == "arm" else 1) if layer == "arm" else cloth(side, x, y, z))
    return Person((70, 72, 84), (18, 18, 24), "back", COLD, top, (30, 31, 40), (20, 20, 27), COLD, face=lambda side, px, py, z: (30, 31, 40), coat=coat, things=things, gloves=(40, 42, 54))

def the_grist():
    A, RUST, STEEL_, SOOT = (255, 176, 60), (158, 84, 48), (104, 106, 114), (44, 42, 46)
    def rusty(side, x, y, z): r = rnd(x, y, z, 31); return lit(RUST, .8 + .5 * rnd(x, y, 3)) if r < .42 else lit(STEEL_, .75 if r > .9 else 1.05 if (x + y) % 5 == 0 else .95)
    hazard = lambda a, b: (226, 178, 48) if (a + b) % 4 < 2 else SOOT
    things = {"visor": lambda s, x, y, z: (A, True) if s == "front" and y == -5 and x not in (-4, 3) else SOOT if s == "front" and y in (-6, -4) else rusty(s, x, y, z), "haft": lambda s, x, y, z: (70, 60, 54) if z % 3 else SOOT,
              "hammer": lambda s, x, y, z: hazard(y, z) if s in ("left", "right") and z in (-23, -22, -17, -16) else (A, True) if s in ("left", "right") and y in (9, 12) and -20 <= z <= -19 else (150, 152, 160) if s in ("top", "bottom") and (x + z) % 5 else rusty(s, x, y, z),
              "magnet": lambda s, x, y, z: (A, True) if y == 10 and s != "bottom" and (x + z) % 3 == 0 else (176, 48, 44), "pole": lambda s, x, y, z: (206, 210, 220) if y > 13 else (176, 48, 44), "scrap": lambda s, x, y, z: hazard(x, y) if s == "front" and y in (7, 8) else (60, 60, 66) if (x + 20) % 5 == 0 and y % 4 == 0 else rusty(s, x, y, z),
              "pack": lambda s, x, y, z: (A, True) if s == "back" and y in (3, 6) and x % 2 else SOOT if s == "back" and 2 <= y <= 7 and -4 <= x <= 3 else rusty(s, x, y, z), "pipe": lambda s, x, y, z: (A, True) if s == "top" else lit(SOOT, 1.4 if y % 3 else 1), "boot": lambda s, x, y, z: lit(SOOT, 1.3 if y > 21 else 1) if y != 19 else rusty(s, x, y, z)}
    return Person(P3, (60, 52, 48), "bald", A, vest((92, 74, 56), P3, A), (66, 62, 60), SOOT, A, beard=(76, 62, 54), things=things, gloves=(58, 52, 50))
def the_vesper():
    V, INK, PALE = (206, 120, 255), (30, 26, 42), (214, 206, 226)
    robe = lambda side, x, y, z: (V, True) if y in (22, 23) and (x + z) % 3 == 0 else lit((58, 48, 82), 1.2 if (x * 2 + z) % 5 == 0 else .9 if rnd(x, y, z, 7) < .2 else 1)
    def halo(side, x, y, z):   # a broken ring: everything else is air
        if side not in ("front", "back"): return None
        r = math.hypot(x + .5, y + 5.5); a = math.degrees(math.atan2(y + 5.5, x + .5)) % 360
        if 6.2 < r < 7.6 and a % 90 > 14: return (V, True)
        return (120, 116, 140) if 5.2 < r <= 6.2 and int(a / 12) % 3 == 0 else None
    def face(side, px, py, z):
        if side == "front": return (V, True) if py == 4 and px in (1, 2, 5, 6) or (px, py) in ((3, 1), (4, 1), (2, 6), (5, 6)) else INK if py in (3, 5) and 0 < px < 7 or py == 4 else lit(PALE, .94)
        if side in ("left", "right") and py in (3, 4, 5): return INK
    things = {"halo": halo, "collar": lambda s, x, y, z: (V, True) if y == -1 and s != "bottom" and (x + z) % 2 else INK, "cable": lambda s, x, y, z: (V, True) if y % 5 == 4 else lit((52, 50, 66), 1.3 if y % 2 else 1), "robe": robe, "cuff": lambda s, x, y, z: (V, True) if y == 9 and s != "bottom" else lit((74, 62, 102), 1)}
    top = lambda side, x, y, z, layer: None if layer == "arm" and y >= 10 else (V, True) if layer == "body" and side == "front" and x in (-1, 0) and y % 3 == 1 else (V, True) if layer == "body" and side == "back" and x in (-1, 0) and y % 2 else robe(side, x, y if y < 20 else 0, z)
    return Person(PALE, INK, "bald", V, top, (44, 38, 62), INK, V, face=face, things=things, gloves=(150, 142, 172))
def the_kessa():
    R, WHITE, INK, STRAW = (255, 84, 92), (222, 218, 210), (34, 33, 42), (188, 160, 108)
    cloth = lambda side, x, y, z: lit(WHITE, 1 if (x * 2 + z + y // 3) % 6 else .88)
    coat = lambda side, x, y, z: (160, 34, 44) if y in (8, 9) else None if side == "front" and -1 <= x < 1 and y < 8 else lit(INK, 1.6) if side == "front" and x in (-2, 1) and y < 8 else (R, True) if side == "back" and (abs(x + .5) + abs(y - 4)) in (2.5, 1.5) and y != 4 else cloth(side, x, y, z)
    straw = lambda side, x, y, z: (196, 192, 186) if y == -8 and (x in (-8, 7) or z in (-8, 7)) and side != 'bottom' else lit((52, 49, 58), 1 + .22 * ((int(max(abs(x + .5), abs(z + .5)))) % 2) - (.35 if side == 'bottom' else 0))
    def face(side, px, py, z):
        if side == "front" and (px, py) in ((5, 2), (5, 3), (5, 5), (5, 6)): return lit(P2, .72)   # an old scar over one eye
        if side == "front" and py == 4 and px in (5, 6): return (R, True)
        if side == "front" and py == 0: return INK
    things = {"straw": straw, "steel": lambda s, x, y, z: (R, True) if s == "bottom" and z % 2 == 0 else lit((206, 212, 226), 1.05 if y == 10 else .8), "sheath": lambda s, x, y, z: (160, 34, 44) if z in (2, 3, 8) else lit(INK, 1.3 if s == "top" else 1), "tail": lambda s, x, y, z: lit(INK, 1.6) if y > 19 else cloth(s, x, y, z), "wide": lambda s, x, y, z: lit(INK, 1.6) if y == 9 else cloth(s, x, y, z)}
    top = lambda side, x, y, z, layer: None if layer == "arm" and y >= 10 else (cloth(side, x, y, z) if layer == "arm" else lit(INK, 1.3 if (x + y) % 5 else 1))
    return Person(P2, (30, 28, 36), "back", (90, 60, 50), top, (46, 44, 56), INK, R, face=face, coat=coat, things=things, lips=(150, 70, 72))
def the_matron(tag, side, x, y, z):
    B, SHELL, IRON = (96, 214, 255), (206, 210, 218), (66, 72, 88); shell = lambda c=SHELL: lit(c, .82 if (x + 40) % 8 == 0 or (z + 40) % 9 == 0 else .72 if rnd(x, y, z, 12) < .06 else 1)
    if tag == "hull":
        if side == "bottom": return lit(IRON, .9)
        if y == 9 and side != "top": return (B, True) if (x + z) % 7 not in (0, 1) else IRON
        if y > 9 and side != "top": return shell(IRON)
        if side in ("left", "right") and y in (5, 6) and -4 <= z <= 1: return (226, 178, 48) if (z + y) % 3 else IRON
        return shell()
    if tag == "eye": return ((255, 255, 255) if x in (-1, 0) and y in (7,) else B, True) if side == "front" and -3 < x < 2 and 5 < y < 9 else (24, 28, 38)
    if tag == "brow": return shell()
    if tag == "cells": return (B, True) if side in ("top", "back") and (x + 6) % 4 in (1, 2) and (z if side == "top" else y + 2) % 4 in (1, 2) else lit(IRON, 1.1 if (x + 6) % 4 == 0 else .9)
    if tag == "belly": return (B, True) if side == "bottom" and -2 <= x <= 1 and -3 <= z <= 2 else lit(IRON, .85)
    if tag == "beam": return lit(IRON, 1.2 if x % 3 else .8)
    if tag == "rotor":
        if side not in ("top", "bottom"): return lit(SHELL, .8)
        cx, cz = (9 if x > 0 else -19) + 4.5, (1 if z > 0 else -11) + 4.5; dx, dz = x - cx, z - cz; r = math.hypot(dx, dz)
        if r > 5.4 or r < 5.4 and r >= 4.4: return (B, True) if (x + z) % 5 == 0 and r <= 5.4 else shell() if r <= 5.6 else None
        return lit(IRON, 1.3) if r < 1.6 else lit(IRON, .9) if abs(dx) < 1 or abs(dz) < 1 else None
    if tag == "gun": return (B, True) if side == "front" or side in ("left", "right") and z in (-10, -8) and y == 10 else metal(x, y, z, (92, 98, 116))
    raise KeyError(tag)

def write(kind, model, people):
    parts = [{"name": p["name"], **({"parent": p["parent"]} if p["parent"] else {}), "pivot": [p["pivot"][0], -p["pivot"][1], p["pivot"][2]], **({"boxes": p["boxes"]} if p["boxes"] else {})} for p in model.parts.values()]
    if kind: json.dump(parts, open(f"{OUT}/mesh/mob/{kind}.json", "w"))
    for name, person in people.items():
        im, glow = model.paint(person); im.save(f"{OUT}/textures/mob/{name}.png", optimize=True); glow.save(f"{OUT}/textures/mob/{name}_glowmask.png", optimize=True)

if __name__ == "__main__":
    crew = gangers() | guards()
    write("ganger_blade", ganger(False), {f"ganger_blade_{k}": p for k, p in crew.items()}); write("ganger_gun", ganger(True), {f"ganger_gun_{k}": p for k, p in crew.items()})
    write("cyberpsycho", psycho(), {f"cyberpsycho_{i}": p for i, p in enumerate(psychos())}); write("fixer", fixer(), {f"fixer_{i}": p for i, p in enumerate(fixers())}); write("kiln", kiln(), {"kiln": the_kiln()}); write("rook", rook(), {"rook": the_rook()})
    write("grist", grist(), {"grist": the_grist()}); write("vesper", vesper(), {"vesper": the_vesper()}); write("kessa", kessa(), {"kessa": the_kessa()}); write("matron", matron(), {"matron": the_matron})
    print("people made")
