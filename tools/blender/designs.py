"""Every model of the mod, as shapes for Blender. Loads one file for each group."""
import importlib
ALL = {}
def model(f): ALL[f.__name__] = f; return f
for part in ("weapons", "limbs", "implants", "machines", "people", "more", "extra", "augments", "quickhacks", "rook", "bike", "arsenal", "supplies", "perks", "guest"):
    try: importlib.import_module(f"design_{part}")
    except ModuleNotFoundError as e:
        if f"design_{part}" not in str(e): raise
