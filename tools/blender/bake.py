"""Bakes one model or many. Runs inside Blender: blender --background --python bake.py -- OUTPUT SAMPLES PIXELS gpu|cpu [names]"""
import sys, os, json, math, time
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bpy
import numpy as np
import kit
from kit import MATERIALS, LIGHTS


def world(on):
    """A studio: a soft bright ceiling, a dark horizon, a dim floor and two large lamps in front and behind."""
    w = bpy.data.worlds.new("studio"); bpy.context.scene.world = w; w.use_nodes = True; t = w.node_tree; bg = t.nodes["Background"]
    if not on: bg.inputs[1].default_value = 0; return
    n = lambda k, **v: [setattr(q := t.nodes.new(k), a, b) for a, b in v.items()] and q or t.nodes[-1]
    c = t.nodes.new("ShaderNodeTexCoord"); s = t.nodes.new("ShaderNodeSeparateXYZ"); t.links.new(c.outputs["Generated"], s.inputs[0]); m = t.nodes.new("ShaderNodeMapRange"); m.inputs[1].default_value, m.inputs[2].default_value = -1, 1; t.links.new(s.outputs[1], m.inputs[0]); r = t.nodes.new("ShaderNodeValToRGB"); t.links.new(m.outputs[0], r.inputs[0]); e = r.color_ramp.elements
    stops = ((0, .50), (.27, .34), (.38, .20), (.44, .46), (.52, .66), (.70, .84), (.84, 1.04), (1, 1.18)); e[0].position, e[0].color = stops[0][0], (stops[0][1],) * 3 + (1,); e[1].position, e[1].color = 1, (stops[-1][1],) * 3 + (1,)
    for p, v in stops[1:-1]: q = e.new(p); q.color = (v,) * 3 + (1,)
    last = r.outputs[0]
    for d, power, size in (((-.52, .50, -.69), 3.4, .90), ((.55, .46, .70), 2.6, .91), ((.85, .30, -.42), 1.2, .95)):
        dot = t.nodes.new("ShaderNodeVectorMath"); dot.operation = "DOT_PRODUCT"; dot.inputs[1].default_value = np.array(d) / np.linalg.norm(d); t.links.new(c.outputs["Generated"], dot.inputs[0]); f = t.nodes.new("ShaderNodeMapRange"); f.interpolation_type = "SMOOTHSTEP"; f.inputs[1].default_value, f.inputs[2].default_value, f.inputs[4].default_value = size, min(.995, size + .06), power; t.links.new(dot.outputs["Value"], f.inputs[0]); a = t.nodes.new("ShaderNodeMix"); a.data_type, a.blend_type = "RGBA", "ADD"; a.inputs[0].default_value = 1; t.links.new(last, a.inputs[6]); t.links.new(f.outputs[0], a.inputs[7]); last = a.outputs[2]
    t.links.new(last, bg.inputs[0])


def surface(t, kind, shader):
    """Fine relief: brushed metal, rubber dots, leather, muscle strands."""
    if not kind: return
    c = t.nodes.new("ShaderNodeTexCoord"); b = t.nodes.new("ShaderNodeBump"); link = t.links.new
    def noise(scale, detail=3, stretch=(1, 1, 1)): m = t.nodes.new("ShaderNodeMapping"); m.inputs["Scale"].default_value = stretch; link(c.outputs["Object"], m.inputs[0]); q = t.nodes.new("ShaderNodeTexNoise"); q.inputs["Scale"].default_value, q.inputs["Detail"].default_value = scale, detail; link(m.outputs[0], q.inputs["Vector"]); return q.outputs["Fac"] if "Fac" in q.outputs else q.outputs[0]
    power, dist, out = {"brushed": (.022, .08, lambda: noise(5, 4, (1, 1, .12))), "grain": (.10, .08, lambda: noise(14, 2)), "pores": (.22, .12, lambda: noise(5, 5)), "organic": (.35, .25, lambda: noise(1.6, 4)), "blade": (.02, .06, lambda: noise(6, 3, (1, .1, 1))), "leather": (.22, .10, lambda: noise(3.2, 6)), "weave": (.16, .12, lambda: noise(9, 2, (1, .5, 1)))}.get(kind, (None,) * 3)
    if kind in ("stipple", "strands"):
        w = t.nodes.new("ShaderNodeTexVoronoi" if kind == "stipple" else "ShaderNodeTexWave"); m = t.nodes.new("ShaderNodeMapping"); link(c.outputs["Object"], m.inputs[0]); link(m.outputs[0], w.inputs["Vector"])
        if kind == "stipple": w.inputs["Scale"].default_value = 3.4; w.inputs["Randomness"].default_value = 0; m.inputs["Rotation"].default_value = (.78, .4, .78); power, dist = .55, .14
        else: w.bands_direction = "X"; w.inputs["Scale"].default_value = .62; w.inputs["Distortion"].default_value = 1.2; w.inputs["Detail"].default_value = 1; power, dist = .8, .22; m.inputs["Scale"].default_value = (1, .06, .8); m.inputs["Rotation"].default_value = (0, .7, 0)
        out = lambda: w.outputs["Distance" if kind == "stipple" else 1]
    b.inputs["Strength"].default_value, b.inputs["Distance"].default_value = power, dist; link(out(), b.inputs["Height"]); link(b.outputs[0], shader.inputs["Normal"])


def materials(model, image, mode):
    """mode: light, glow (only what the neon lights up), edges."""
    for i, name in enumerate(model.mats):
        m = bpy.data.materials.new(name); m.use_nodes = True; t = m.node_tree; t.nodes.clear(); out = t.nodes.new("ShaderNodeOutputMaterial"); p = t.nodes.new("ShaderNodeTexImage"); p.image = image; t.nodes.active = p
        lamp = name.split(":")[0] in ("lit", "liquid")
        if mode == "edges":
            e = t.nodes.new("ShaderNodeEmission"); a = t.nodes.new("ShaderNodeAmbientOcclusion"); a.inside, a.samples, a.only_local = True, 24, False; a.inputs["Distance"].default_value = .22; b = t.nodes.new("ShaderNodeAmbientOcclusion"); b.samples = 24; b.inputs["Distance"].default_value = 1.1; j = t.nodes.new("ShaderNodeCombineColor"); t.links.new(a.outputs["AO"], j.inputs[0]); t.links.new(b.outputs["AO"], j.inputs[1]); t.links.new(j.outputs[0], e.inputs[0]); t.links.new(e.outputs[0], out.inputs[0])
        elif lamp or name == "decal":
            e = t.nodes.new("ShaderNodeEmission"); c = LIGHTS.get(name.split(":")[1]) if ":" in name else (255, 255, 255); e.inputs[0].default_value = tuple((v / 255) ** 2.2 for v in c) + (1,); e.inputs[1].default_value = (7 if name.startswith("lit") else 2.2) if mode == "glow" and lamp else 0 if mode == "glow" else 1; t.links.new(e.outputs[0], out.inputs[0])
        else:
            colour, metal, rough, kind, worn = MATERIALS[name]; s = t.nodes.new("ShaderNodeBsdfPrincipled"); s.inputs["Base Color"].default_value = (.82, .82, .82, 1); s.inputs["Metallic"].default_value = metal if mode == "light" else 0; s.inputs["Roughness"].default_value = rough
            if mode == "glow": s.inputs["Specular IOR Level"].default_value = 0
            if mode == "light": surface(t, kind, s)
            t.links.new(s.outputs[0], out.inputs[0])
        model.object.data.materials[i] = m


def shrink(a, k, mode):
    """Four samples become one, which also calms the last bit of noise. Light only needs one number, edges two."""
    if k > 1: a = a.reshape(len(a) // k, k, len(a) // k, k, 3).mean((1, 3))
    return a.mean(2).astype(np.float16) if mode == "light" else (np.clip(a[..., :2], 0, 1) * 255 + .5).astype(np.uint8) if mode == "edges" else np.where(a < .002, 0, a).astype(np.float16)


def bake(model, out, samples, scale, gpu, blend=None):
    began = time.time(); o = model.join(); model.unwrap(.0045 if model.size >= 1024 else .008); [o.data.materials.append(None) for _ in model.mats]; info = model.data(); s = bpy.context.scene; s.render.engine = "CYCLES"; s.cycles.samples = samples; s.cycles.use_denoising = False; s.cycles.max_bounces, s.cycles.diffuse_bounces, s.cycles.glossy_bounces = 4, 2, 3; s.cycles.sample_clamp_indirect = 4
    if gpu:
        p = bpy.context.preferences.addons["cycles"].preferences; p.compute_device_type = "OPTIX"; p.get_devices()
        for d in p.devices: d.use = d.type == "OPTIX"
        s.cycles.device = "GPU"
    size = int(model.size * scale); s.render.bake.margin = 6; s.render.bake.margin_type = "EXTEND"; s.render.bake.view_from = "ABOVE_SURFACE"; passes = {}
    for mode in ("light", "glow", "edges"):
        if mode == "glow" and not any(n.startswith("li") for n in model.mats): passes[mode] = np.zeros((model.size, model.size, 3), np.float16); continue
        image = bpy.data.images.new(mode, size, size, float_buffer=True); image.colorspace_settings.name = "Non-Color"; world(mode == "light"); materials(model, image, mode); s.cycles.samples = samples if mode != "edges" else max(4, samples // 8)
        bpy.ops.object.bake(type="EMIT" if mode == "edges" else "COMBINED", use_clear=True); px = np.zeros(size * size * 4, np.float32); image.pixels.foreach_get(px); passes[mode] = shrink(px.reshape(size, size, 4)[::-1, :, :3], size // model.size, mode)
    about = dict(name=model.name, kind=model.kind, size=model.size, mats=model.mats, bones=[*model.bones], pivots=[list(b["pivot"]) for b in model.bones.values()], parts=[dict(seams=p["seams"], glow=p["glow"], mat=p["mat"]) for p in model.parts], decals=[dict(picture=d["picture"], solid=d["solid"], glow=d["glow"], both=d["both"]) for d in model.decals])
    np.savez_compressed(f"{out}/{model.kind}_{model.name}.npz", about=json.dumps(about), **info, **passes)
    if blend:
        world(True); image = bpy.data.images.new("none", 8, 8); materials(model, image, "light")
        for m in o.data.materials:
            c = MATERIALS.get(m.name.split(".")[0], (None,))[0]
            for q in m.node_tree.nodes:
                if q.type == "BSDF_PRINCIPLED" and c: q.inputs["Base Color"].default_value = tuple((v / 255) ** 2.2 for v in c) + (1,)
        o.rotation_euler.x = math.pi / 2; bpy.ops.wm.save_as_mainfile(filepath=f"{blend}/{model.kind}_{model.name}.blend", compress=True)
    print(f"BAKED {model.kind}/{model.name}: {len(info['part'])} faces, {size} px, {time.time() - began:.1f} s", flush=True)


def main(argv):
    import designs
    out, samples, scale, device, *names = argv; os.makedirs(out, exist_ok=True); blend = os.environ.get("BLENDS")
    if blend: os.makedirs(blend, exist_ok=True)
    for key, make in designs.ALL.items():
        if names and key not in names: continue
        bake(make(), out, int(samples), float(scale), device == "gpu", blend)
    open(f"{out}/done.txt", "w").write("done"); print("ALL DONE", flush=True)


if __name__ == "__main__": main(sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else sys.argv[1:])
