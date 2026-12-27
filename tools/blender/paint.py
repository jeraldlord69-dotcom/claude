"""Turns what Blender baked into the files the game uses: one shape, and a texture and a glow picture for every tier.
python3 tools/blender/paint.py BAKED [names]"""
import ctypes, glob, json, math, os, struct, subprocess, sys
import numpy as np, cv2
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, os.path.join(HERE, "..")); sys.path.insert(0, HERE)
ROOT = os.path.join(HERE, "..", "..", "src/main/resources/assets/chromeneon")
so = "/tmp/raster.so"
if not os.path.exists(so) or os.path.getmtime(so) < os.path.getmtime(f"{HERE}/raster.c"): subprocess.run(["gcc", "-O3", "-march=native", "-ffast-math", "-shared", "-fPIC", "-o", so, f"{HERE}/raster.c", "-lm"], check=True)
C = ctypes.CDLL(so); F = lambda a: a.ctypes.data_as(ctypes.POINTER(ctypes.c_float)); I = lambda a: a.ctypes.data_as(ctypes.POINTER(ctypes.c_int))
TIERS = [((192, 106, 68), (255, 158, 84), (96, 196, 164)), ((190, 199, 214), (140, 214, 255), (84, 150, 214)), ((226, 172, 66), (255, 232, 96), (255, 246, 206)), ((62, 170, 180), (92, 255, 236), (220, 252, 255)), ((88, 78, 106), (222, 96, 255), (206, 158, 104))]
# Things that don't come in tiers have colours of their own: metal, light, trim. More than one means it comes in that many versions
PALETTES = {"bike": [((34, 38, 50), (46, 230, 218), (150, 158, 178)), ((150, 26, 62), (255, 70, 150), (44, 44, 56)), ((214, 168, 34), (255, 214, 70), (40, 42, 52)), ((206, 92, 34), (255, 150, 60), (46, 46, 56)), ((40, 116, 84), (90, 255, 140), (190, 200, 200)), ((214, 220, 230), (176, 116, 255), (52, 48, 70))], "rook_arms": [((58, 62, 76), (206, 226, 255), (232, 234, 240))], "black_contract": [((44, 46, 58), (206, 226, 255), (232, 234, 240))], **{k: [((86, 80, 88), (255, 78, 58), (190, 140, 96))] for k in ("endless_loop", "overclock", "blood_edge", "light_frame", "cracked_firmware", "redline", "hot_wire", "big_warhead", "blood_debt", "heavy_plate")}, **{k: [((104, 114, 134), (96, 236, 226), (176, 186, 206))] for k in ("quick_relay", "fine_edge", "soft_lining", "long_coil", "light_step", "backing_plate", "spare_ram", "warm_blood", "wide_lens", "steady_grip")}, **{k: [c] for ks, c in ((("quickhack_combat", "overheat short_circuit cryo_flush brain_worm feedback_loop contagion deadfall leech synapse_burnout chain_lightning detonate_grenade"), ((92, 78, 86), (255, 77, 94), (190, 140, 96))), (("quickhack_control", "cripple_movement weapon_glitch repulse sonic_shock reboot_optics magnet lag_spike soft_target cyberware_malfunction shutdown"), ((104, 100, 92), (255, 194, 58), (196, 170, 110))), (("quickhack_covert", "ping whistle distract_enemies memory_wipe datamine memory_tap request_backup white_flag"), ((66, 82, 94), (63, 224, 212), (150, 176, 190))), (("quickhack_ultimate", "overclock system_collapse meltdown cyberpsychosis take_control blackout blackwall_gateway"), ((78, 66, 98), (200, 107, 255), (214, 176, 120)))) for k in (ks[0], *("hack_" + n for n in ks[1].split()))}, **{k: [((206, 196, 172), (255, 142, 40), (190, 130, 70))] for k in ("kiln_heart", "kiln_fists", "kiln_striders")}, "security_drone": [((104, 112, 132), (120, 226, 255), (190, 198, 214))], "burner_phone": [((74, 80, 98), (92, 255, 236), (160, 168, 188))], "contract": [((70, 72, 86), (255, 52, 72), (214, 160, 78))]}
exec(open(f"{HERE}/kit.py").read().split("MATERIALS = ")[0].split("import bpy")[0])                                       # nothing from Blender itself
source = open(f"{HERE}/kit.py").read(); MATERIALS = eval("{" + source.split("MATERIALS = {", 1)[1].split("}\n", 1)[0] + "}"); LIGHTS = eval("{" + source.split("LIGHTS = {", 1)[1].split("}\n", 1)[0] + "}")
lin = lambda c: (np.asarray(c, np.float32) / 255) ** 2.2
def srgb(c): return np.clip(c, 0, None) ** (1 / 2.2)
mix = lambda a, b, t: a + (b - a) * t
def grown(img, known):
    """Fills everything outside the used spots with the nearest used colour, so nothing dark bleeds in at the seams."""
    _, lab = cv2.distanceTransformWithLabels((~known).astype(np.uint8), cv2.DIST_L2, 5, labelType=cv2.DIST_LABEL_PIXEL); idx = np.zeros(lab.max() + 1, int); idx[lab[known]] = np.flatnonzero(known.ravel()); return img.reshape(-1, img.shape[-1])[idx[lab]].reshape(img.shape)


def where(kind):
    """Minecraft packs everything in textures/item and textures/block into two big sheets for its own flat models. These pictures are far too large for that and are never used that way, so they live elsewhere."""
    return f"mesh/{kind}" if kind in ("item", "block") else kind

def paint(file, tiers=None):
    import pictures
    z = np.load(file); a = json.loads(str(z["about"])); name, kind = a["name"], a["kind"]; size = a["size"]; big = size * (2 if size < 2048 else 1); light, glow, edge = (cv2.resize(np.nan_to_num(z[k].astype(np.float32)), (big, big), interpolation=cv2.INTER_LINEAR) for k in ("light", "glow", "edges")); edge /= 255; n = len(z["part"])
    uv = z["uv"].astype(np.float32).copy(); uv[..., 1] = 1 - uv[..., 1]; corner = np.concatenate([z["posed"], z["posed_normal"]], -1).astype(np.float32); face = np.full(big * big, -1, np.int32); info = np.zeros((big * big, 6), np.float32); C.unwrap(n, F(uv), F(corner), 6, big, I(face), F(info))
    known = face >= 0; f = np.where(known, face, 0); place, normal = info[:, :3], info[:, 3:]; mat, part, dec = z["mat"][f], z["part"][f], z["decal"][f]; names = a["mats"]; tiered = any(m in ("own", "trim", "lit", "liquid") for m in names) or any(pictures.tiered(d["picture"]) for d in a["decals"]); L = light.ravel(); G = glow.reshape(-1, 3); E, O = edge.reshape(-1, 2)[:, 0], edge.reshape(-1, 2)[:, 1]
    L = np.where(np.isfinite(L), L, 0); G = np.where(np.isfinite(G), G, 0); rng = np.random.default_rng(5); cloud = cv2.resize(rng.random((big // 24, big // 24), np.float32), (big, big), interpolation=cv2.INTER_CUBIC).ravel(); fixed = any(m.startswith(("lit:", "liquid:")) for m in names); tier_g = G.min(1) if fixed else G.mean(1); own_g = np.clip(G - tier_g[:, None], 0, None) if fixed else np.zeros_like(G)
    lamp = np.array([m.split(":")[0] in ("lit", "liquid") for m in names] or [False])[mat]; wet = np.array([m.startswith("liquid") for m in names])[mat]; key = np.array((-.45, .35, -.82)); key2 = np.array((.45, .35, .82)); curve = np.maximum(normal @ key, normal @ key2) / 1.0; metal = np.array([MATERIALS.get(m, (0, 0))[1] for m in names], np.float32)[mat]; worn = np.array([MATERIALS.get(m, (0, 0, 0, 0, 0))[4] for m in names], np.float32)[mat]
    seam = np.ones(big * big, np.float32); lip = np.zeros(big * big, np.float32)                                                   # thin panel lines, each with a lit edge beside it
    for i, p in enumerate(a["parts"]):
        for axis, at, *w in p["seams"]:
            s = part == i; w = w[0] if w else .055; d = place[s, axis] - at; face_on = np.abs(normal[s, axis]) < .75; seam[s] *= 1 - .72 * face_on * np.clip((w - np.abs(d)) / .03 + .5, 0, 1); lip[s] += face_on * np.exp(-((d + w * 2) / .05) ** 2) * .35
    wear = np.clip((.97 - E) / .42, 0, 1) ** .8 * worn * (.55 + .75 * cloud); shade = mix(.50, 1, np.clip(O * 1.15, 0, 1)); L = np.clip(L, 0, 6); out = []; mine = PALETTES.get(name, TIERS)
    for t in (range(len(mine)) if len(mine) > 1 and tiered else [None]):
        if tiers and t is not None and t not in tiers: continue
        base, light_c, trim = mine[t or 0]; own = np.array(base) * .62 + np.array((104, 110, 128)) * .38 if mine is TIERS else np.array(base); table = [own if m == "own" else trim if m == "trim" else MATERIALS[m][0] if m in MATERIALS else (light_c if m in ("lit", "liquid") else LIGHTS.get(m.split(":")[-1], (0, 0, 0))) for m in names]; albedo = lin(table)[mat]; neon = lin(light_c)
        c = albedo * (L * 2.0 * shade * seam)[:, None]; hot = np.clip(L - .85, 0, 2.2)[:, None]; c += hot * mix(.07, .13, metal)[:, None] * mix(1, albedo * 3, .5 * metal[:, None]); c += (wear * L)[:, None] * mix(albedo * 2, lin((186, 194, 214)), .42) * 1.25; c += (lip * L)[:, None] * (albedo * .9 + .02)
        if name in ("katana", "still_blade"):                                                                                                        # a tempered edge: bright steel up to a wavy line
            y, q = place[:, 1], place[:, 2]; u = np.clip((y - 6.4) / 21.1, 0, 1); w = 1.42 - .34 * u; front = 8 + 1.9 * np.clip((y - 5.2) / 22.3, 0, 1) ** 2 - w / 2; k = (q - front) / w; wave = .36 + .05 * np.sin(y * 2.1) + .03 * np.sin(y * 5.3); b = np.array([m == "blade" for m in names])[mat]; bright = np.clip((wave - k) / .03 + .5, 0, 1) * b; line = np.exp(-((k - wave) / .035) ** 2) * b
            c = c * mix(np.where(b, .62, 1), 1.55, bright)[:, None] + (line * L * .22 + np.clip(.07 - k, 0, .07) / .07 * b * .45)[:, None]
        shine = (tier_g[:, None] * neon + own_g) * mix(albedo * 2.2, .16, .5); shine = shine / (1 + shine * .9); c += shine * .62; deep = mix(albedo ** 1.6 * .16, albedo * .85, np.clip(curve * .5 + .32, 0, 1)[:, None] ** 1.5) + (np.exp(-((curve - .93) / .035) ** 2) * .55)[:, None]; c = np.where(wet[:, None], deep, c); c = np.where((lamp & ~wet)[:, None], mix(albedo, 1, np.where(np.array([m == "lit:white" for m in names])[mat], .5, .22)[:, None]), c); g = np.where(lamp[:, None], c, 0); al = lamp.astype(np.float32)
        faint = np.clip(shine * .55, 0, 1); fa = np.clip(faint.max(1) ** .5 * .85, 0, .8); fa[fa < .06] = 0; put = ~lamp & (fa > 0); g[put] = np.clip(faint[put] / np.maximum(1e-4, faint[put].max(1, keepdims=True)), 0, 1); al[put] = fa[put]
        solid = np.ones(big * big, np.float32); c = srgb(c); g = srgb(g); rgba = np.concatenate([c, solid[:, None]], 1).reshape(big, big, 4); glows = np.concatenate([g, al[:, None]], 1).reshape(big, big, 4)
        for i, d in enumerate(a["decals"]):                                                                                         # flat pictures go in last, straight from their own painter
            q = np.flatnonzero(z["decal"] == i)[0]; tl, bl, br, tr = uv[q] * big; pic = np.asarray(pictures.make(d["picture"], t or 0).convert("RGBA")).astype(np.float32) / 255; h, w = pic.shape[:2]; long = np.linalg.norm(tr - tl)
            if long < w * .9: pic = cv2.resize(pic, None, fx=long / w * 1.0, fy=long / w * 1.0, interpolation=cv2.INTER_AREA); h, w = pic.shape[:2]
            pad = 6; pic = cv2.copyMakeBorder(pic, pad, pad, pad, pad, cv2.BORDER_REPLICATE); m = cv2.getAffineTransform(np.float32([[pad, pad], [pad + w, pad], [pad, pad + h]]), np.float32([tl, tr, bl])); s = cv2.warpAffine(pic, m, (big, big), flags=cv2.INTER_LINEAR, borderMode=cv2.BORDER_CONSTANT); here = (dec == i).reshape(big, big) & known.reshape(big, big); here = cv2.dilate(here.astype(np.uint8), np.ones((9, 9), np.uint8)).astype(bool) & (~known.reshape(big, big) | here)
            rgba[here] = s[here] if d["solid"] else s[here] * (1, 1, 1, 0); glows[here] = s[here] if d["glow"] else s[here] * (1, 1, 1, 0)
        k2 = known.reshape(big, big).copy(); 
        def small(im, keep):
            im = grown(im, keep); w = im[..., 3:] + 1e-4; c = cv2.resize(im[..., :3] * w, (size, size), interpolation=cv2.INTER_AREA); al = cv2.resize(w, (size, size), interpolation=cv2.INTER_AREA)[..., None]; return np.clip(np.concatenate([c / al, al - 1e-4], -1), 0, 1)
        pics = small(rgba, k2), small(glows, k2); folder = where(kind); os.makedirs(f"{ROOT}/textures/{folder}", exist_ok=True); label = name + (f"_{t + 1}" if t is not None else "")
        for im, end in zip(pics, ("", "_glowmask")):
            im = (im * 255 + .5).astype(np.uint8); path = f"{ROOT}/textures/{folder}/{label}{end}.png"
            if end: near = cv2.dilate((im[..., 3] > 0).astype(np.uint8), np.ones((3, 3), np.uint8)) > 0; im[~near] = 0
            Image.fromarray(im).save(path)   # pack.py makes it smaller
            json.dump({"texture": {"blur": True, "clamp": True}}, open(f"{ROOT}/textures/{folder}/{label}{end}.png.mcmeta", "w"))
        out.append(label); seen = pics[1][..., 3]
        m = np.zeros(n); u = (uv * size).clip(0, size - 1).astype(int)
        for i in range(n): x0, y0, x1, y1 = u[i, :, 0].min(), u[i, :, 1].min(), u[i, :, 0].max(), u[i, :, 1].max(); m[i] = seen[y0:y1 + 1, x0:x1 + 1].max()
        bright = m > .13; glowing = bright if len(out) == 1 else glowing | bright
    back = np.array([i for i in range(n) if z["decal"][i] >= 0 and a["decals"][z["decal"][i]]["both"]], int); pick = np.concatenate([np.arange(n), back]); flip = np.arange(len(pick)) >= n; AT, NO, UVS, BONE, glowing = z["at"][pick], z["normal"][pick], uv[pick], z["bone"][pick], glowing[pick]; AT[flip], NO[flip], UVS[flip] = AT[flip][:, ::-1], -NO[flip][:, ::-1], UVS[flip][:, ::-1]
    order = np.argsort(~glowing, kind="stable"); os.makedirs(f"{ROOT}/mesh/{kind}", exist_ok=True)
    with open(f"{ROOT}/mesh/{kind}/{name}.mesh", "wb") as w:                                                                          # for each moving part: how many four-cornered faces, how many of those glow, and then their corners
        w.write(struct.pack(">I", len(a["bones"])))
        for b, bone in enumerate(a["bones"]):
            mine = order[BONE[order] == b]; s = bone.encode(); w.write(struct.pack(">H", len(s)) + s + struct.pack(">II", len(mine), int(glowing[mine].sum())))
            w.write(AT[mine].astype(">f4").tobytes() + np.clip(np.round(NO[mine] * 127), -127, 127).astype("i1").tobytes() + np.clip(np.round(UVS[mine] * 65535), 0, 65535).astype(">u2").tobytes())
    print(f"{kind}/{name}: {n} faces, {int(glowing.sum())} glow, {len(out)} colours", flush=True); return out


def look(kind, name, label, turn, n=420, zoom=1.0, move=(0, 0), order="gui", back=(26, 28, 38), bright=1.0, size=None):
    """A picture of a finished model, lit the way the game does it."""
    W, H = size or (n, n); d = open(f"{ROOT}/mesh/{kind}/{name}.mesh", "rb").read(); at = 4; P, N, U, B = [], [], [], []; bones = {b["name"]: b for b in json.load(open(f"{HERE}/bones.json"))[f"{kind}/{name.removesuffix('_far')}"]}
    from preview import rot, seen, about
    def pose(b): b = bones[b]; m = about(np.array(b["pivot"], float) * [-1, 1, 1], rot(-b.get("rotation", [0, 0, 0])[0], -b.get("rotation", [0, 0, 0])[1], b.get("rotation", [0, 0, 0])[2])); return pose(b["parent"]) @ m if "parent" in b else m
    for _ in range(struct.unpack(">I", d[:4])[0]):
        l = struct.unpack(">H", d[at:at + 2])[0]; bone = d[at + 2:at + 2 + l].decode(); at += 2 + l; q, _ = struct.unpack(">II", d[at:at + 8]); at += 8; p = np.frombuffer(d, ">f4", q * 12, at).reshape(-1, 3).astype(float); at += q * 48; m = np.frombuffer(d, "i1", q * 12, at).reshape(-1, 3) / 127.; at += q * 12; u = np.frombuffer(d, ">u2", q * 8, at).reshape(-1, 2) / 65535.; at += q * 16; k = pose(bone)
        if bone in ("flash", "holo", "holo_ring", "holo_beam", "shell"): continue
        P.append(p @ k[:3, :3].T + k[:3, 3]); N.append(m @ k[:3, :3].T); U.append(u)
    P, N, U = (np.concatenate(v) for v in (P, N, U)); r = seen(*turn) if order == "gui" else rot(*turn); p = P @ r.T; nn = (N @ r.T).astype(np.float32); s = zoom * W / 18; scr = np.stack([p[:, 0] * s + W / 2 + move[0] * W / 18, H / 2 - p[:, 1] * s - move[1] * W / 18, p[:, 2] * s], 1).astype(np.float32); img = (np.zeros((H, W, 3), np.float32) + np.array(back, np.float32) / 255); depth = np.full(W * H, -1e9, np.float32); U = U.astype(np.float32).copy(); img = np.ascontiguousarray(img)
    for g, end in ((0, ""), (1, "_glowmask")): tex = np.ascontiguousarray(np.asarray(Image.open(f"{ROOT}/textures/{where(kind)}/{label}{end}.png").convert("RGBA")).astype(np.float32) / 255); C.picture(len(P) // 4, F(scr), F(nn), F(U), F(tex), len(tex), W, H, F(img), F(depth), g, ctypes.c_float(bright))
    return Image.fromarray((np.clip(img, 0, 1) * 255).astype(np.uint8))
sys.path.insert(0, os.path.join(HERE, "..", "checks"))


if __name__ == "__main__":
    folder, *names = sys.argv[1:]
    todo = [f for f in sorted(glob.glob(f"{folder}/*.npz")) if not names or os.path.basename(f)[:-4].split("_", 1)[1] in names]
    if len(todo) == 1: paint(todo[0])
    else:
        for f in todo: subprocess.run([sys.executable, __file__, folder, os.path.basename(f)[:-4].split("_", 1)[1]], check=True)   # one at a time, so the memory is free again for the next
