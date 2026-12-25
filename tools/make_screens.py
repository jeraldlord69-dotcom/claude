"""The x-ray skins for the Ripperdoc screen: what shows through your own skin. The rest of the interface is drawn by make_ui.py."""
import math, random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from make_assets import *

# ---- The Ripperdoc Chair: red, blocky and pixel-sharp ------------------------------------------------------------------
BLOOD, EMBER, BONE, CORAL = (58, 10, 20), (255, 84, 72), (255, 176, 96), (255, 110, 120)
def xray(slim):
    """What shows through your skin: bones, wires, a heart and a brain. Laid out like a player skin at double detail, so it fits everyone."""
    im = Image.new("RGBA", (128, 128)); px = im.load(); arm = 3 if slim else 4; r = random.Random(5)
    WIRE, HOT = (255, 60, 110), (255, 236, 170)
    def box(u, v, w, h, dd):
        """The faces of one body part: where each starts and its size, in detail pixels."""
        return {k: tuple(2 * q for q in f) for k, f in {"top": (u + dd, v, w, dd), "bottom": (u + dd + w, v, w, dd), "right": (u, v + dd, dd, h), "front": (u + dd, v + dd, w, h), "left": (u + dd + w, v + dd, dd, h), "back": (u + 2 * dd + w, v + dd, w, h)}.items()}
    def put(f, x, y, c, a=255):
        if 0 <= x < f[2] and 0 <= y < f[3]: px[f[0] + int(x), f[1] + int(y)] = c + (a,)
    def line(f, pts, c, a=255):
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
            n = max(abs(x1 - x0), abs(y1 - y0), 1)
            for i in range(n + 1): put(f, round(x0 + (x1 - x0) * i / n), round(y0 + (y1 - y0) * i / n), c, a)
    def edges(faces):
        for f in faces.values():
            for x in range(f[2]): put(f, x, 0, EMBER, 120); put(f, x, f[3] - 1, EMBER, 120)
            for y in range(f[3]): put(f, 0, y, EMBER, 120); put(f, f[2] - 1, y, EMBER, 120)
    def brain(f, y0, y1):
        for y in range(y0, y1):
            for x in range(1, f[2] - 1):
                fold = math.sin(x * 1.5 + math.sin(y * 1.9) * 1.7) + math.sin(y * 1.7 + x * .6); put(f, x, y, CORAL if fold > .15 else (150, 34, 66), 215 if fold > .15 else 140)
    head, body, legs = box(0, 0, 8, 8, 8), box(16, 16, 8, 12, 4), [box(0, 16, 4, 12, 4), box(16, 48, 4, 12, 4)]; arms = [box(40, 16, arm, 12, 4), box(32, 48, arm, 12, 4)]
    for p in [head, body, *legs, *arms]: edges(p)
    # Head: brain, optic nerves, eyes, jaw, and a port at the back of the neck
    brain(head["front"], 1, 5); brain(head["right"], 1, 8); brain(head["left"], 1, 8); brain(head["back"], 1, 9)
    brain(head["top"], 1, 15); line(head["top"], [(8, 1), (8, 14)], (90, 14, 40)); line(head["top"], [(7, 1), (7, 14)], (90, 14, 40))
    f = head["front"]
    for s in (0, 1):
        q = lambda x: 15 - x if s else x
        line(f, [(q(3), 7), (q(3), 6), (q(6), 6)], WIRE)
        for x in range(2, 6):
            for y in (8, 9): put(f, q(x), y, CYAN)
        put(f, q(4), 8, WHITE); put(f, q(4), 9, WHITE); line(f, [(q(1), 9), (q(1), 12), (q(4), 15)], BONE, 150)
    for side in ("right", "left"):
        f = head[side]; line(f, [(6, 9), (9, 9), (9, 12), (6, 12), (6, 9)], YELLOW); put(f, 7, 10, WHITE); put(f, 8, 11, WHITE); line(f, [(8, 12), (8, 15)], WIRE)
    f = head["back"]; line(f, [(7, 9), (7, 15)], BONE); line(f, [(8, 9), (8, 15)], BONE); line(f, [(5, 11), (10, 11), (10, 13), (5, 13), (5, 11)], YELLOW)
    # Chest: ribs, spine, heart and wiring
    f = body["front"]
    for y in range(1, 24, 2): put(f, 7, y, BONE, 150); put(f, 8, y, BONE, 150)
    line(f, [(1, 1), (6, 2)], BONE); line(f, [(14, 1), (9, 2)], BONE)
    for i in range(4):                                  # ribs, shorter towards the bottom
        y = 4 + i * 3; far = 1 + i // 2; line(f, [(6, y), (far, y)], BONE, 225); put(f, far, y + 1, BONE, 225); line(f, [(9, y), (15 - far, y)], BONE, 225); put(f, 15 - far, y + 1, BONE, 225)
    for x, y in ((9, 6), (11, 6), (8, 7), (9, 7), (10, 7), (11, 7), (12, 7), (8, 8), (9, 8), (10, 8), (11, 8), (12, 8), (9, 9), (10, 9), (11, 9), (10, 10)): put(f, x, y, MAGENTA)
    put(f, 9, 7, HOT); put(f, 10, 8, HOT)
    line(f, [(10, 10), (10, 15), (12, 17), (12, 23)], WIRE); line(f, [(7, 15), (5, 17), (5, 20), (3, 22), (3, 23)], CYAN, 220); line(f, [(8, 17), (8, 19), (10, 21)], WIRE, 200)
    line(f, [(2, 21), (5, 23)], BONE); line(f, [(13, 21), (10, 23)], BONE)
    f = body["back"]
    for i in range(4):
        y = 3 + i * 3; line(f, [(5, y), (1, y)], BONE, 210); put(f, 1, y + 1, BONE, 210); line(f, [(10, y), (14, y)], BONE, 210); put(f, 14, y + 1, BONE, 210)
    for y in range(24):
        if y % 3 != 2:
            for x in (7, 8): put(f, x, y, YELLOW)
            if y % 3 == 0: put(f, 6, y, HOT); put(f, 9, y, HOT)
    line(f, [(4, 1), (4, 18), (6, 20)], CYAN, 220); line(f, [(11, 1), (11, 18), (9, 20)], WIRE)
    for side in ("right", "left"):
        f = body[side]
        for i in range(4): line(f, [(0, 5 + i * 3), (7, 5 + i * 3)], BONE, 190)
        line(f, [(3, 15), (3, 19), (5, 21), (5, 23)], WIRE)
    # Limbs: bones with joints, one wire down each side, glowing fingertips and heels
    for part, w, is_arm in [(p, arm * 2, True) for p in arms] + [(p, 8, False) for p in legs]:
        for name in ("front", "back", "right", "left"):
            f = part[name]; m = f[2] // 2
            for y in range(1, 22): put(f, m - 1, y, BONE, 235); put(f, m, y, BONE, 150)
            for y in (0, 11, 12): line(f, [(m - 2, y), (m + 1, y)], HOT)
            line(f, [(1, 1), (1, 8), (2, 9), (2, 14), (1, 15), (1, 20)], WIRE if name in ("front", "left") else CYAN, 230)
            put(f, 1, 8, WHITE); put(f, 1, 15, WHITE)
            if is_arm:
                line(f, [(0, 19), (f[2] - 1, 19)], YELLOW)
                for x in range(1, f[2] - 1, 2): line(f, [(x, 20), (x, 23)], CYAN)
            else: line(f, [(0, 20), (f[2] - 1, 20)], YELLOW); line(f, [(1, 22), (f[2] - 2, 22)], BONE)
    im.save(f"{ROOT}/textures/gui/xray{'_slim' if slim else ''}.png")


def main(): xray(False); xray(True)
