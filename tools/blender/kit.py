"""Modelling kit for Blender 5.3. Builds a model out of smooth shapes, unwraps it, and bakes light, neon glow and edges.

Everything is written in the mod's own units: 16 to a block, x to the right, y up, and the front of a thing at low z.
Which parts can move, and where their hinges are, comes from the mod's own bone files, so the animations keep working."""
import bpy, bmesh, json, math, os
import numpy as np
from mathutils import Matrix, Vector

HERE = os.path.dirname(os.path.abspath(__file__))

# name: (colour, metal, roughness, surface, how worn its edges are). "own" and "trim" take the colour of the tier.
MATERIALS = {
    "gun": ((66, 72, 90), 1, .34, "brushed", .8), "dark": ((37, 40, 52), 1, .42, "brushed", .65), "soft": ((102, 110, 131), 1, .30, "brushed", .7), "steel": ((160, 168, 188), 1, .17, "", .4),
    "own": ((140, 140, 150), 1, .30, "brushed", .7), "trim": ((150, 150, 160), 1, .28, "", .5), "gold": ((226, 168, 62), 1, .22, "", .3), "brass": ((214, 160, 78), 1, .24, "", .3),
    "ceramic": ((226, 231, 240), 0, .16, "", .05), "bone": ((206, 208, 214), 0, .42, "pores", .1), "rubber": ((33, 35, 45), 0, .62, "stipple", .25), "polymer": ((40, 43, 55), 0, .45, "grain", .45),
    "fibre": ((44, 48, 64), 0, .34, "strands", .1), "leather": ((142, 28, 48), 0, .38, "leather", .12), "shellred": ((158, 34, 46), 0, .32, "", .2), "crimson": ((108, 18, 34), 0, .2, "organic", .05),
    "board": ((22, 84, 76), 0, .4, "", .2), "void": ((7, 8, 12), 0, .7, "", 0), "blade": ((150, 158, 176), 1, .16, "blade", .2), "amber": ((226, 172, 48), 0, .3, "", .5), "matred": ((226, 58, 70), 0, .4, "", .2),
    "cloth": ((58, 62, 80), 0, .74, "weave", .12), "coat": ((42, 45, 58), 0, .46, "leather", .3), "shirt": ((78, 84, 106), 0, .8, "weave", .08), "skin": ((176, 124, 98), 0, .5, "pores", 0), "hair": ((168, 172, 186), 0, .42, "strands", .1), "chrome": ((176, 184, 202), 1, .11, "", .3),
    "bun": ((204, 136, 66), 0, .5, "pores", .06), "noodle": ((240, 208, 128), 0, .4, "", .05), "meat": ((124, 62, 40), 0, .42, "organic", .05), "leaf": ((96, 172, 72), 0, .42, "", .05), "cheese": ((250, 186, 58), 0, .35, "", .05), "paper": ((232, 226, 212), 0, .7, "", .12), "wood": ((196, 150, 92), 0, .6, "", .1), "broth": ((176, 96, 40), 0, .15, "", 0), "ink": ((196, 40, 70), 0, .4, "", .1),
    "wrap": ((34, 36, 47), 0, .6, "", .1), "slab": ((92, 100, 122), 1, .3, "brushed", .7), "mid": ((56, 62, 80), 1, .36, "brushed", .7), "cable": ((26, 28, 38), 0, .5, "", .1), "cablered": ((170, 34, 70), 0, .45, "", .1), "cableblue": ((40, 104, 156), 0, .45, "", .1)}
LIGHTS = {"cyan": (24, 240, 224), "magenta": (255, 46, 136), "yellow": (248, 238, 42), "green": (96, 255, 150), "red": (255, 52, 76), "lime": (214, 255, 74), "amber_light": (255, 196, 104), "ember": (255, 112, 74), "teal": (84, 240, 222), "pale": (214, 236, 255), "white": (232, 248, 255), "hot": (255, 160, 70), "sun": (240, 186, 44)}


def turn_matrix(rotation):
    """How a rotation written in a bone file turns things."""
    return (Matrix.Rotation(math.radians(rotation[2]), 4, "Z") @ Matrix.Rotation(math.radians(-rotation[1]), 4, "Y") @ Matrix.Rotation(math.radians(-rotation[0]), 4, "X"))
def about(centre, m): return Matrix.Translation(centre) @ m @ Matrix.Translation(-Vector(centre))
def frame(a, b):
    """A matrix whose z axis runs from a to b, starting at a."""
    a, b = Vector(a), Vector(b); return Matrix.Translation(a) @ (b - a).to_track_quat("Z", "Y").to_matrix().to_4x4()


class Model:
    def __init__(self, name, kind="item", size=512, bones=None):
        self.name, self.kind, self.size = name, kind, size; self.floor = {"item": 8, "block": 0, "body": 20, "mob": 24}[kind]
        source = bones or json.load(open(f"{HERE}/bones.json"))[f"{kind}/{name}"]; self.bones = {}
        for b in source:
            p = b["pivot"]; at = Vector((8 + p[0] * -1, p[1] + self.floor, p[2] + 8)); own = about(at, turn_matrix(b.get("rotation", [0, 0, 0]))); up = self.bones[b["parent"]]["pose"] if b.get("parent") else Matrix.Identity(4)
            self.bones[b["name"]] = {"pivot": at, "pose": up @ own, "index": len(self.bones)}
        self.parts, self.decals, self.away, self.scale, self.shift, self.only = [], [], {}, 1.0, Vector((0, 0, 0)), None
        self.mats = []; self.fine = 1

    # ---- where things go: a whole design can be shifted and scaled, like the old models could
    def at(self, p): return Vector([8 + (v + d - 8) * self.scale for v, d in zip(p, self.shift)])

    def add(self, bone, bm, mat, bevel=0, seg=1, angle=30, sharp=38, dens=1, seams=(), turn=None, glow=1, limit=None, flat=False):
        """Takes a finished shape into the model. turn = (centre, (degrees around x, y, z)). seams are thin panel lines at (axis, place)."""
        if turn:
            c, d = turn; m = Matrix.Rotation(math.radians(d[2]), 4, "Z") @ Matrix.Rotation(math.radians(d[1]), 4, "Y") @ Matrix.Rotation(math.radians(d[0]), 4, "X"); bmesh.ops.transform(bm, matrix=about(c, m), verts=bm.verts)
        if self.scale != 1 or self.shift.length: bmesh.ops.transform(bm, matrix=Matrix.Translation((8, 8, 8)) @ Matrix.Scale(self.scale, 4) @ Matrix.Translation(self.shift - Vector((8, 8, 8))), verts=bm.verts)
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
        if bevel:
            bm.normal_update(); edges = [e for e in bm.edges if len(e.link_faces) == 2 and e.calc_face_angle(0) > math.radians(angle) and (limit is None or limit(e))]
            if edges: bmesh.ops.bevel(bm, geom=edges, offset=bevel * self.scale, segments=seg, profile=.5, affect="EDGES", clamp_overlap=True, miter_outer="ARC" if seg > 1 else "SHARP")
        bmesh.ops.remove_doubles(bm, verts=bm.verts, dist=1e-4)
        self.parts.append(dict(bone=bone, bm=bm, mat=mat, sharp=sharp, dens=dens, seams=[("xyz".index(a), 8 + (v + self.shift["xyz".index(a)] - 8) * self.scale, *w) for a, v, *w in seams], glow=glow, flat=flat)); return len(self.parts) - 1

    # ---- shapes
    def box(self, bone, a, b, mat, bev=.12, taper=None, **o):
        """taper = (axis, amount in the first other direction, amount in the second): how much smaller the far end is."""
        bm = bmesh.new(); bmesh.ops.create_cube(bm, size=1); a, b = Vector(a), Vector(b)
        for v in bm.verts:
            q = Vector([a[i] + (b[i] - a[i]) * (v.co[i] + .5) for i in range(3)])
            if taper:
                i = "xyz".index(taper[0]); t = v.co[i] + .5
                for j, k in zip([j for j in range(3) if j != i], taper[1:]): c = (a[j] + b[j]) / 2; q[j] = c + (q[j] - c) * (1 - k * t)
            v.co = q
        return self.add(bone, bm, mat, bev, **o)
    def cyl(self, bone, a, b, r, mat, r2=None, n=16, bev=0, start=0, **o):
        bm = bmesh.new(); long = (Vector(b) - Vector(a)).length; bmesh.ops.create_cone(bm, cap_ends=True, cap_tris=False, segments=n, radius1=r, radius2=r if r2 is None else max(r2, .001), depth=long)
        bmesh.ops.transform(bm, matrix=frame(a, b) @ Matrix.Translation((0, 0, long / 2)) @ Matrix.Rotation(math.radians(start), 4, "Z"), verts=bm.verts); return self.add(bone, bm, mat, bev, angle=max(30, 400 / n), sharp=max(38, 400 / n), **o)
    def lathe(self, bone, a, b, profile, mat, n=18, closed=False, sweep=360, start=0, **o):
        """Turns a profile of (radius, distance from a) around the line from a to b. closed joins the end of the profile to its start, for rings."""
        bm = bmesh.new(); m = frame(a, b); steps = n if sweep == 360 else n + 1; rings = []
        for i in range(steps):
            t = math.radians(start + sweep * i / n); rings.append([bm.verts.new(m @ Vector((r * math.cos(t), r * math.sin(t), h))) if r > 1e-4 else None for r, h in profile])
        tips = {j: bm.verts.new(m @ Vector((0, 0, h))) for j, (r, h) in enumerate(profile) if r <= 1e-4}; k = len(profile)
        for i in range(n):
            p, q = rings[i], rings[(i + 1) % steps]
            for j in range(k if closed else k - 1):
                l = (j + 1) % k; vs = [p[j] or tips[j], q[j] or tips[j], q[l] or tips[l], p[l] or tips[l]]; vs = list(dict.fromkeys(vs))
                if len(vs) > 2: bm.faces.new(vs)
        if not closed and sweep == 360:
            for j in (0, k - 1):
                if profile[j][0] > 1e-4: bm.faces.new([r[j] for r in rings])
        if sweep != 360 and closed: bm.faces.new(rings[0]); bm.faces.new(rings[-1])
        return self.add(bone, bm, mat, 0, sharp=o.pop("sharp", 40), **o)
    def ring(self, bone, c, axis, r, wall, lo, hi, mat, n=20, bev=.08, **o):
        """A flat ring around a line along one axis, from lo to hi."""
        i = "xyz".index(axis); a, b = list(c), list(c); a[i], b[i] = lo, hi; h = hi - lo; e = min(bev, wall / 3, h / 3)
        p = [(r - wall + e, 0), (r - e, 0), (r, e), (r, h - e), (r - e, h), (r - wall + e, h), (r - wall, h - e), (r - wall, e)] if e > .01 else [(r - wall, 0), (r, 0), (r, h), (r - wall, h)]; return self.lathe(bone, a, b, p, mat, n, True, **o)
    def ball(self, bone, c, r, mat, n=16, m=10, squash=(1, 1, 1), **o):
        bm = bmesh.new(); bmesh.ops.create_uvsphere(bm, u_segments=n, v_segments=m, radius=1); bmesh.ops.transform(bm, matrix=Matrix.Translation(c) @ Matrix.Diagonal((r * squash[0], r * squash[1], r * squash[2], 1)) @ Matrix.Rotation(math.radians(-90), 4, "X"), verts=bm.verts); return self.add(bone, bm, mat, sharp=80, **o)
    def torus(self, bone, c, axis, R, r, mat, n=24, m=8, **o):
        z = {"x": (1, 0, 0), "y": (0, 1, 0), "z": (0, 0, 1)}[axis] if isinstance(axis, str) else axis; c = Vector(c); return self.lathe(bone, c, c + Vector(z), [(R + r * math.cos(t), r * math.sin(t)) for t in (math.tau * i / m for i in range(m))], mat, n, True, sharp=80, **o)
    def prism(self, bone, points, plane, lo, hi, mat, bev=.12, inset=None, hole=None, **o):
        """An outline drawn in two directions ("zy" is a side view) and given thickness in the third. inset = (depth, amount) pulls both outer faces in a little, like a machined plate."""
        i, j = "xyz".index(plane[0]), "xyz".index(plane[1]); k = 3 - i - j; bm = bmesh.new()
        def loop(at, grow=0):
            out = []; n = len(points); area = sum(points[q][0] * points[(q + 1) % n][1] - points[(q + 1) % n][0] * points[q][1] for q in range(n))
            for q in range(n):
                p0, p1, p2 = (Vector(points[(q + d) % n]) for d in (-1, 0, 1)); e1, e2 = (p1 - p0).normalized(), (p2 - p1).normalized(); s = 1 if area > 0 else -1; n1, n2 = Vector((-e1.y, e1.x)) * s, Vector((-e2.y, e2.x)) * s; w = (n1 + n2); w = w / max(.25, w.dot(n1)) if w.length > 1e-6 else n1; p = p1 + w * grow
                v = [0, 0, 0]; v[i], v[j], v[k] = p.x, p.y, at; out.append(bm.verts.new(v))
            return out
        loops = [loop(lo), loop(hi)] if not inset else [loop(lo, inset[1]), loop(lo + inset[0]), loop(hi - inset[0]), loop(hi, inset[1])]
        for p, q in zip(loops, loops[1:]):
            for a in range(len(p)): bm.faces.new((p[a], p[(a + 1) % len(p)], q[(a + 1) % len(p)], q[a]))
        bm.faces.new(loops[0]); bm.faces.new(loops[-1]); return self.add(bone, bm, mat, bev, **o)
    def loft(self, bone, loops, mat, caps=True, **o):
        """A skin over a row of outlines with the same number of points."""
        bm = bmesh.new(); rows = [[bm.verts.new(p) for p in l] for l in loops]; n = len(rows[0])
        for p, q in zip(rows, rows[1:]):
            for a in range(n): bm.faces.new((p[a], p[(a + 1) % n], q[(a + 1) % n], q[a]))
        if caps: bm.faces.new(rows[0]); bm.faces.new(rows[-1])
        return self.add(bone, bm, mat, **o)
    def cable(self, bone, points, r, mat, n=8, steps=4, **o):
        """A round cable that runs smoothly through these points."""
        p = [Vector(q) for q in points]; p = [p[0] * 2 - p[1]] + p + [p[-1] * 2 - p[-2]]; line = []
        for i in range(1, len(p) - 2):
            for s in range((steps if self.fine == 1 else 3) if len(points) > 2 else 1):
                t = s / (steps if self.fine == 1 else 3); a, b, c, d = p[i - 1:i + 3]; line.append(.5 * ((2 * b) + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
        line.append(p[-2]); loops = []; up = Vector((0, 0, 1)); prev = None
        for i, q in enumerate(line):
            d = (line[min(i + 1, len(line) - 1)] - line[max(i - 1, 0)]).normalized()
            side = (d.orthogonal() if prev is None else (prev - d * prev.dot(d))).normalized(); prev = side; other = d.cross(side); rr = r(i / (len(line) - 1)) if callable(r) else r
            loops.append([q + (side * math.cos(t) + other * math.sin(t)) * rr for t in (math.tau * k / n for k in range(n))])
        return self.loft(bone, loops, mat, sharp=70, **o)
    def bolt(self, bone, c, axis, r=.2, h=.1, mat="soft", **o):
        """A small screw head with a dark socket in it, standing out of a surface at c in the direction of axis (like "x" or "-x")."""
        d = Vector({"x": (1, 0, 0), "y": (0, 1, 0), "z": (0, 0, 1)}[axis[-1]]) * (-1 if axis[0] == "-" else 1); c = Vector(c); self.lathe(bone, c - d * .05, c + d, [(r, 0), (r, h * .6 + .05), (r * .8, h + .05), (r * .45, h + .05), (r * .4, h * .4 + .05), (0, h * .4 + .05)], mat, 8, sharp=50, **o)
    def decal(self, bone, corners, picture, solid=False, glow=True, dens=2.2, both=False):
        """A flat picture: its top left, top right and bottom left corner, seen from its front. The picture itself is made later, by name."""
        a, b, d = (self.at(c) for c in corners); self.decals.append(dict(bone=bone, corners=[a, b, b + d - a, d], picture=picture, solid=solid, glow=glow, dens=dens, both=both))
    def cut(self, target, *cutters):
        """Takes the shapes last added (by number) out of another one."""
        import bpy
        def obj(bm): me = bpy.data.meshes.new("t"); bm.to_mesh(me); o = bpy.data.objects.new("t", me); bpy.context.scene.collection.objects.link(o); return o
        base = obj(self.parts[target]["bm"]); inside = []
        for c in cutters: o = obj(self.parts[c]["bm"]); inside.append(o); m = base.modifiers.new("c", "BOOLEAN"); m.operation, m.object, m.solver = "DIFFERENCE", o, "EXACT"
        dg = bpy.context.evaluated_depsgraph_get(); me = bpy.data.meshes.new_from_object(base.evaluated_get(dg)); bm = bmesh.new(); bm.from_mesh(me); bmesh.ops.dissolve_limit(bm, angle_limit=math.radians(1), verts=bm.verts, edges=bm.edges); self.parts[target]["bm"] = bm
        for o in [base] + inside: bpy.data.objects.remove(o)
        for c in cutters: self.parts[c]["bm"] = None
    def spin(self, count, make, axis="z", centre=(8, 8, 8), first=0):
        """Calls make once, then copies what it added around a line."""
        n = len(self.parts); make(); new = self.parts[n:]; c = self.at(centre)
        if first:
            for p in new: bmesh.ops.transform(p["bm"], matrix=about(c, Matrix.Rotation(math.radians(first), 4, axis.upper())), verts=p["bm"].verts)
        for i in range(1, count):
            for p in new: bm = p["bm"].copy(); bmesh.ops.transform(bm, matrix=about(c, Matrix.Rotation(math.tau * i / count, 4, axis.upper())), verts=bm.verts); self.parts.append({**p, "bm": bm})
    def mirror(self, make, axis="x", at=8):
        """Calls make, then adds its mirror image."""
        n = len(self.parts); make(); i = "xyz".index(axis); at = self.at((at, at, at))[i]
        for p in self.parts[n:]:
            bm = p["bm"].copy()
            for v in bm.verts: v.co[i] = 2 * at - v.co[i]
            bmesh.ops.reverse_faces(bm, faces=bm.faces); self.parts.append({**p, "bm": bm, "seams": [s if s[0] != i else (i, 2 * at - s[1], *s[2:]) for s in p["seams"]]})

    # ---- putting it together
    def join(self):
        """One mesh in its resting pose, with a note on every face of which part, bone and material it is."""
        bpy.ops.wm.read_factory_settings(use_empty=True); names = []; big = bmesh.new(); part_l, bone_l, mat_l, dec_l = (big.faces.layers.int.new(n) for n in ("part", "bone", "matl", "decal")); dens_l = big.faces.layers.float.new("dens")
        for i, p in enumerate(self.parts):
            if p["bm"] is None: continue
            bm = p["bm"]; bm.normal_update(); me = bpy.data.meshes.new("p"); 
            for f in bm.faces: f.smooth = not p["flat"]
            bm.to_mesh(me); me.set_sharp_from_angle(angle=math.radians(p["sharp"])); pose = Matrix.Translation(self.away.get(p["bone"], (0, 0, 0))) @ self.bones[p["bone"]]["pose"]; me.transform(pose); start = len(big.faces); big.from_mesh(me); big.faces.ensure_lookup_table()
            if p["mat"] not in names: names.append(p["mat"])
            for f in big.faces[start:]: f[part_l], f[bone_l], f[mat_l], f[dec_l], f[dens_l] = i, self.bones[p["bone"]]["index"], names.index(p["mat"]), -1, p["dens"]; f.material_index = names.index(p["mat"])
        if self.decals: names.append("decal")
        for i, d in enumerate(self.decals):
            pose = Matrix.Translation(self.away.get(d["bone"], (0, 0, 0))) @ self.bones[d["bone"]]["pose"]; f = big.faces.new([big.verts.new(pose @ c) for c in (d["corners"][0], d["corners"][3], d["corners"][2], d["corners"][1])]); f[part_l], f[bone_l], f[mat_l], f[dec_l], f[dens_l] = -1, self.bones[d["bone"]]["index"], names.index("decal"), i, d["dens"]; f.material_index = names.index("decal")
        bmesh.ops.triangulate(big, faces=[f for f in big.faces if len(f.verts) > 4]); self.unseen(big, bone_l, dec_l); self.mats = names; me = bpy.data.meshes.new(self.name); big.to_mesh(me); o = bpy.data.objects.new(self.name, me); bpy.context.scene.collection.objects.link(o)
        bpy.context.view_layer.objects.active = o; o.select_set(True); w = o.modifiers.new("w", "WEIGHTED_NORMAL"); w.keep_sharp = True; w.weight = 60; bpy.ops.object.modifier_apply(modifier="w"); self.object = o; return o

    def unseen(self, big, bone_l, dec_l):
        """Removes faces that are buried inside their own moving part, where nobody can ever see them."""
        from mathutils.bvhtree import BVHTree
        rays = []; gone = []
        for i in range(26): h = 1 - (i + .5) / 26 * .985; t = i * 2.39996; r = math.sqrt(1 - h * h); rays.append(Vector((r * math.cos(t), r * math.sin(t), h)))
        for bone in {f[bone_l] for f in big.faces}:
            mine = [f for f in big.faces if f[bone_l] == bone and f[dec_l] < 0]
            if not mine: continue
            index, at, polys = {}, [], []
            for f in mine:
                for v in f.verts:
                    if v not in index: index[v] = len(at); at.append(v.co.copy())
                polys.append([index[v] for v in f.verts])
            tree = BVHTree.FromPolygons(at, polys)
            for f in mine:
                f.normal_update(); n = f.normal; c = f.calc_center_median()
                if n.length < .5: gone.append(f); continue
                m = n.to_track_quat("Z", "Y").to_matrix(); spots = [c.lerp(v.co, .9) for v in f.verts] + [c] + [(a.co + b.co) / 2 * .9 + c * .1 for a, b in zip(f.verts, f.verts[1:])]
                if all(tree.ray_cast(p + n * .012, m @ d)[0] is not None for p in spots for d in rays): gone.append(f)
        bmesh.ops.delete(big, geom=gone, context="FACES")

    def unwrap(self, margin):
        o = self.object; bpy.ops.object.mode_set(mode="EDIT"); bpy.ops.mesh.select_all(action="SELECT"); bpy.ops.uv.smart_project(angle_limit=math.radians(62), island_margin=0, scale_to_bounds=False, correct_aspect=True); bpy.ops.uv.average_islands_scale(); bpy.ops.object.mode_set(mode="OBJECT")
        me = o.data; uv = me.uv_layers.active.data; dens = me.attributes["dens"].data; co = np.zeros(len(me.loops) * 2); uv.foreach_get("uv", co); co = co.reshape(-1, 2)   # some parts get more, others less of the picture
        for f in me.polygons:
            if abs(dens[f.index].value - 1) > 1e-3: co[f.loop_start:f.loop_start + f.loop_total] = co[f.loop_start:f.loop_start + f.loop_total] * dens[f.index].value
        uv.foreach_set("uv", co.ravel()); bpy.ops.object.mode_set(mode="EDIT"); bpy.ops.mesh.select_all(action="SELECT"); bpy.ops.uv.select_all(action="SELECT"); bpy.ops.uv.pack_islands(rotate=True, rotate_method="CARDINAL", scale=True, margin_method="FRACTION", margin=margin, shape_method="CONCAVE"); bpy.ops.object.mode_set(mode="OBJECT")

    def data(self):
        """Everything the game file and the painter need, as plain numbers. Places and directions are in the pose they were drawn in."""
        me = self.object.data; n = len(me.polygons); quads = np.zeros((n, 4), int); order = []
        for f in me.polygons: l = list(f.loop_indices); quads[f.index] = l if len(l) == 4 else l + [l[-1]]
        vert = np.zeros(len(me.loops), int); me.loops.foreach_get("vertex_index", vert); co = np.zeros(len(me.vertices) * 3); me.vertices.foreach_get("co", co); co = co.reshape(-1, 3); nor = np.zeros(len(me.loops) * 3); me.corner_normals.foreach_get("vector", nor); nor = nor.reshape(-1, 3); uv = np.zeros(len(me.loops) * 2); me.uv_layers.active.data.foreach_get("uv", uv); uv = uv.reshape(-1, 2)
        get = lambda k, t: np.array([v.value for v in me.attributes[k].data], t); bone = get("bone", int); posed = co[vert][quads]; pn = nor[quads]; p, q = posed.copy(), pn.copy()
        for name, b in self.bones.items():
            back = np.array((Matrix.Translation(self.away.get(name, (0, 0, 0))) @ b["pose"]).inverted()); s = bone == b["index"]; p[s] = posed[s] @ back[:3, :3].T + back[:3, 3]; q[s] = pn[s] @ back[:3, :3].T
        return dict(at=p - np.array([8, self.floor, 8]), normal=q, uv=uv[quads], posed=posed, posed_normal=pn, bone=bone, part=get("part", int), mat=get("matl", int), decal=get("decal", int))
