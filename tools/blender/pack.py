"""Makes the finished textures smaller without a visible change: at most 256 well chosen shades each, packed as tightly as possible. Run it last. Needs: pip install imagequant pyoxipng"""
import glob, os, sys
from concurrent.futures import ThreadPoolExecutor
import imagequant, oxipng
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); T = f"{HERE}/../../src/main/resources/assets/chromeneon/textures"
names = [os.path.basename(m)[:-5] for m in glob.glob(f"{T}/../mesh/*/*.mesh") if not m.endswith("_far.mesh")]

def pack(f):
    before = os.path.getsize(f); im = Image.open(f)
    if im.mode != "P":
        im = imagequant.quantize_pil_image(im.convert("RGBA"), dithering_level=.5, max_colors=256); im.save(f)
    oxipng.optimize(f, f, level=4); return before, os.path.getsize(f)

if __name__ == "__main__":
    files = [f for k in ("item", "body", "block") for f in glob.glob(f"{T}/{k}/*.png") if any(os.path.basename(f).startswith(n) for n in names)]
    with ThreadPoolExecutor(2) as pool: sizes = list(pool.map(pack, files))
    print(len(files), "pictures,", sum(a for a, b in sizes) // 1024, "KB ->", sum(b for a, b in sizes) // 1024, "KB")
