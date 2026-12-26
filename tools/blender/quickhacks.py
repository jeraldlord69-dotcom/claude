"""Gives every quickhack its own texture: the baked chip of its group with its own picture on the screen.  python3 quickhacks.py BAKED [names]"""
import json, os, sys, tempfile
import numpy as np
import paint
from quickhacks_groups import GROUPS

if __name__ == "__main__":
    folder, *names = sys.argv[1:]
    for hack, group in GROUPS.items():
        if names and hack not in names: continue
        z = dict(np.load(f"{folder}/item_quickhack_{group}.npz")); about = json.loads(str(z["about"])); about["name"] = "hack_" + hack
        for d in about["decals"]: d["picture"] = "hack_" + hack
        z["about"] = np.array(json.dumps(about))
        with tempfile.NamedTemporaryFile(suffix=".npz") as f: np.savez(f, **z); f.flush(); paint.paint(f.name)
        os.remove(f"{paint.ROOT}/mesh/item/hack_{hack}.mesh")   # the shape is the one of its group
