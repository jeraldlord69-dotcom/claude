"""Makes the lighter versions of every model: _mid for a few blocks away, _far for further. Also sorts out which faces really glow. Run it after paint.py:  python3 far.py [names]"""
import glob, json, os, struct, sys
import bpy, numpy as np
from PIL import Image
from mathutils import Vector
from mathutils.bvhtree import BVHTree
HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = f"{HERE}/../../src/main/resources/assets/chromeneon/mesh"
SHARE = {"item/detoxifier": .34, "item/sandevistan": .2}
FAR, MID, SMALL = 320, 800, 1900   # how many faces each may have, and below how many a model needs no middle version

def read(path):
    d = open(path, "rb").read(); at = 4; out = []
    for _ in range(struct.unpack(">I", d[:4])[0]):
        l = struct.unpack(">H", d[at:at + 2])[0]; bone = d[at + 2:at + 2 + l]; at += 2 + l; q, g = struct.unpack(">II", d[at:at + 8]); at += 8
        p = np.frombuffer(d, ">f4", q * 12, at).reshape(-1, 4, 3).astype(float); at += q * 48; n = np.frombuffer(d, "i1", q * 12, at).reshape(-1, 4, 3) / 127.; at += q * 12
        u = np.frombuffer(d, ">u2", q * 8, at).reshape(-1, 4, 2) / 65535.; at += q * 16; out.append((bone, g, p, n, u))
    return out

def share_of(a, b, c, p):
    """How much of each corner of a triangle belongs to the place p on it."""
    x, y, z = b - a, c - a, p - a; xx, xy, yy, zx, zy = x.dot(x), x.dot(y), y.dot(y), z.dot(x), z.dot(y); d = xx * yy - xy * xy
    v = min(1, max(0, (yy * zx - xy * zy) / d)); w = min(1 - v, max(0, (xx * zy - xy * zx) / d)); return 1 - v - w, v, w

class Full:
    """The full model, to look up which spot of the texture belongs to a place. Pieces of the texture are kept apart, so a face never reaches over a seam."""
    def __init__(self, p, u, picture):
        t = [(q, k) for q in range(len(p)) for k in ((0, 1, 2), (0, 2, 3))]; self.p = [[Vector(p[q][i]) for i in k] for q, k in t]; self.u = [[u[q][i] for i in k] for q, k in t]
        good = [i for i, c in enumerate(self.p) if (c[1] - c[0]).cross(c[2] - c[0]).length > 1e-7]; self.p = [self.p[i] for i in good]; self.u = [self.u[i] for i in good]
        self.n = [(c[1] - c[0]).cross(c[2] - c[0]).normalized() for c in self.p]; h, w = picture.shape; top = {}
        def seen(s): c = sum(np.array(x) for x in s) / 3; return max(picture[min(h - 1, int(y * h)), min(w - 1, int(x * w))] for x, y in [c, *((np.array(x) + c) / 2 for x in s)]) > 14
        self.dark = [not seen(s) for s in self.u]                       # hidden under something else, so no light ever reached it
        def find(x):
            while top.setdefault(x, x) != x: top[x] = top[top[x]]; x = top[x]
            return x
        ids = [[(*np.round(c, 4), *np.round(s, 4)) for c, s in zip(cs, ss)] for cs, ss in zip(self.p, self.u)]
        for a, b, c in ids: top[find(a)] = find(b); top[find(b)] = find(c)
        self.piece = [find(i[0]) for i in ids]; self.tree = self.grow(range(len(self.p))); self.trees = {}
        for i, k in enumerate(self.piece): self.trees.setdefault(k, []).append(i)
        self.trees = {k: (v, self.grow(v)) for k, v in self.trees.items()}
    def grow(self, which): return BVHTree.FromPolygons([c for i in which for c in self.p[i]], [(k * 3, k * 3 + 1, k * 3 + 2) for k in range(len(which))])
    def spots(self, corners, normal):
        corners = [Vector(c) for c in corners]; mid = sum(corners, Vector()) / len(corners); _, _, i, d = self.tree.find_nearest(mid)
        if self.n[i].dot(normal) < .6 or self.dark[i]: i = max(self.tree.find_nearest_range(mid, d + (1 if self.dark[i] else .4)), key=lambda f: self.n[f[2]].dot(normal) - f[3] - self.dark[f[2]])[2]
        which, tree = self.trees[self.piece[i]]; out = []
        for c in corners:
            at, _, k, _ = tree.find_nearest(c); k = which[k]; a, b, e = self.p[k]; w = share_of(a, b, e, at); out.append(sum(w[j] * self.u[k][j] for j in range(3)))
        return out

def light(p, u, share, angle, picture):
    """Fewer faces for one part. Gives back corners (always four, the last one twice for a triangle), directions and texture spots."""
    keys, back = np.unique(np.round(p.reshape(-1, 3), 4), axis=0, return_inverse=True); faces = []
    for f in back.reshape(-1, 4):
        keep = [int(f[i]) for i in range(4) if f[i] != f[i - 1]]
        if len(set(keep)) == len(keep) >= 3: faces.append(keep)
    m = bpy.data.meshes.new("m"); m.from_pydata(keys, [], faces); m.validate(); full = Full(p, u, picture)
    o = bpy.data.objects.new("o", m); bpy.context.collection.objects.link(o)
    d = o.modifiers.new("d", "DECIMATE"); d.ratio = share; d.use_collapse_triangulate = False
    r = bpy.data.meshes.new_from_object(o.evaluated_get(bpy.context.evaluated_depsgraph_get())) if bpy.context.view_layer.update() is None else None
    r.shade_smooth(); r.set_sharp_from_angle(angle=angle); P, N, U = [], [], []
    for f in r.polygons:
        loops = list(f.loop_indices)
        if len(loops) == 3: loops.append(loops[2])
        if len(loops) != 4: continue
        P.append([r.vertices[r.loops[i].vertex_index].co[:] for i in loops]); N.append([r.corner_normals[i].vector[:] for i in loops]); U.append(full.spots(P[-1], f.normal))
    bpy.data.objects.remove(o); bpy.data.meshes.remove(m); bpy.data.meshes.remove(r)
    return np.array(P).reshape(-1, 4, 3), np.array(N).reshape(-1, 4, 3), np.array(U).reshape(-1, 4, 2)

def write(path, parts):
    with open(path, "wb") as w:
        w.write(struct.pack(">I", len(parts)))
        for bone, g, P, N, U in parts: w.write(struct.pack(">H", len(bone)) + bone + struct.pack(">II", len(P), g) + np.asarray(P).astype(">f4").tobytes() + np.round(np.asarray(N) * 127).astype("i1").tobytes() + np.round(np.clip(U, 0, 1) * 65535).astype(">u2").tobytes())

def pictures(name):
    """Every texture a model can wear, without the glow masks."""
    kind, own = name.split("/"); at = f"{ROOT}/../textures/" + (f"mesh/{kind}" if kind in ("item", "block") else kind)
    if own.startswith("quickhack_"):
        from quickhacks_groups import GROUPS
        return [f"{at}/hack_{h}.png" for h, g in GROUPS.items() if g == own[10:]]
    return [f for f in [f"{at}/{own}.png"] + [f"{at}/{own}_{i}.png" for i in range(10)] if os.path.exists(f)]

def sort(path):
    """Only faces that clearly glow are drawn a second time for it. A faint shine is in the picture itself already."""
    name = path[len(ROOT) + 1:-5]; masks = [m for m in (f[:-4] + "_glowmask.png" for f in pictures(name)) if os.path.exists(m)]
    if not masks: return
    level = np.max([(lambda a: a[..., :3].max(2) * a[..., 3] / 255)(np.asarray(Image.open(m).convert("RGBA")).astype(float)) for m in masks], 0); h, w = level.shape; out = []
    for bone, g, p, n, u in read(path):
        x = np.clip((u[..., 0] * w).astype(int), 0, w - 1); y = np.clip((u[..., 1] * h).astype(int), 0, h - 1); on = np.zeros(len(p), bool)
        for q in range(g): on[q] = level[y[q].min():y[q].max() + 1, x[q].min():x[q].max() + 1].max() > 84
        order = np.argsort(~on, kind="stable"); out.append((bone, int(on.sum()), p[order], n[order], u[order]))
    write(path, out)

def make(path):
    sort(path); total = sum(len(x[2]) for x in read(path)); reduce(path, "_far", FAR)
    if total > SMALL: reduce(path, "_mid", MID)
    elif os.path.exists(path[:-5] + "_mid.mesh"): os.remove(path[:-5] + "_mid.mesh")

def reduce(path, end, goal):
    name = path[len(ROOT) + 1:-5]; parts = read(path); total = sum(len(x[2]) for x in parts); share = SHARE.get(name) if end == "_far" and name in SHARE else min(1, max(.05, goal / max(1, total))); before = after = 0
    picture = np.asarray(Image.open(pictures(name)[0]).convert("RGB")).max(2)
    with open(path[:-5] + end + ".mesh", "wb") as w:
        w.write(struct.pack(">I", len(parts)))
        for bone, g, p, n, u in parts:
            done = [(p[s], n[s], u[s]) if len(p[s]) < 8 or share >= 1 else light(p[s], u[s], min(1, share * k), .7, picture) for s, k in ((slice(0, g), 1.6), (slice(g, None), 1))]
            P, N, U = (np.concatenate([d[i] for d in done]) for i in range(3)); before += len(p); after += len(P)
            w.write(struct.pack(">H", len(bone)) + bone + struct.pack(">II", len(P), len(done[0][0])) + P.astype(">f4").tobytes() + np.round(N * 127).astype("i1").tobytes() + np.round(np.clip(U, 0, 1) * 65535).astype(">u2").tobytes())
    print(name + end, before, "->", after)

if __name__ == "__main__":
    bpy.ops.wm.read_factory_settings(use_empty=True)
    for f in sorted(glob.glob(f"{ROOT}/*/*.mesh")):
        if not f.endswith(("_far.mesh", "_mid.mesh")) and (len(sys.argv) < 2 or os.path.basename(f)[:-5] in sys.argv[1:]): make(f)
