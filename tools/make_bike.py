"""The motorbike's item files and sounds. Its shape is in blender/design_bike.py. Run: python3 tools/make_bike.py"""
import json, os, subprocess, wave
import numpy as np
from make_assets import ROOT, SR, save_sound, tone
from make_machines import key, noise, highpass
from make_weapons import T, after, low, room
from make_people import IO, dump, item
import city

def items():
    """Six colours of one model."""
    item("bike", {"root": {"rotation": {"0.0": key([0, 0, 0]), "4.0": key([0, 0, 0])}}}, [14, 232, 0], 4.0, .84, (.4, .9))
    model = json.load(open(f"{ROOT}/models/item/bike.json")); os.remove(f"{ROOT}/models/item/bike.json"); os.remove(f"{ROOT}/items/bike.json")
    hold = lambda k, m, r: {"rotation": r, "translation": m, "scale": [k] * 3}
    for side in ("right", "left"): model["display"][f"firstperson_{side}hand"] = hold(.5, [1.5, 3.4, -1], [4, 205, 0]); model["display"][f"thirdperson_{side}hand"] = hold(.55, [0, 3, 1], [70, 0, 0])
    model["display"]["ground"] = hold(.6, [0, 3, 0], [0, 0, 0]); model["display"]["fixed"] = hold(.9, [0, 1, 0], [0, 90, 0])
    for c in city.NEON:
        dump(f"models/item/{c}_bike.json", model); dump(f"items/{c}_bike.json", {"model": {"type": "minecraft:special", "base": f"chromeneon:item/{c}_bike", "model": {"type": "geckolib:geckolib"}}})

def loop(name, x, peak):
    """A sound without a seam: nothing fades out at its end."""
    x = np.tanh(x * 1.1); x *= peak / np.abs(x).max()
    with wave.open("/tmp/cn.wav", "wb") as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes((x * 32767).astype("<i2").tobytes())
    os.makedirs(f"{ROOT}/sounds/bike", exist_ok=True); subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", "/tmp/cn.wav", "-c:a", "libvorbis", "-q:a", "6", "-map_metadata", "-1", f"{ROOT}/sounds/{name}.ogg"], check=True)

def sounds():
    q = np.arange(int(SR * 2.0)) / SR; s = lambda f, a=1.0, p=0.0: a * np.sin(2 * np.pi * f * q + p)   # whole numbers of waves in two seconds
    hiss = np.fft.irfft(np.fft.rfft(np.random.default_rng(3).normal(size=len(q))) * np.exp(-((np.fft.rfftfreq(len(q), 1 / SR) - 1500) / 900) ** 2), len(q)); hiss /= np.abs(hiss).max()
    whine = s(392, .30) + s(395, .22) + s(784.5, .13) + s(1177, .07) + s(1569, .05); body = s(98, .8) + s(98.5, .5) + s(147, .35) + s(196, .4) + s(49, .5)
    loop("bike/hum", (body * (1 + .22 * np.sin(2 * np.pi * 6 * q)) + whine * (1 + .3 * np.sin(2 * np.pi * 11 * q)) + hiss * .22), .62)
    q = T(1.5); u = q / 1.5; save_sound("bike/start", np.minimum(1, q / .05) * np.exp(-q * 1.5) * (tone(70 + 330 * (1 - np.exp(-q * 4))) + .5 * tone(141 + 660 * (1 - np.exp(-q * 4)))) + .5 * after(q, 0, 30) * highpass(noise(len(q), 61)) + .3 * after(q, .16, 14) * tone(np.full(len(q), 1175.)) + .3 * after(q, .3, 9) * tone(np.full(len(q), 1568.)), .6)
    q = T(1.6); save_sound("bike/boost", after(q, 0, 2.4) * tone(120 + 700 * (1 - np.exp(-q * 5))) * .6 + after(q, 0, 2.0) * low(noise(len(q), 62), 1700) * 2.2 + after(q, 0, 11) * tone(60 + 90 * np.exp(-q * 14)), .72)
    q = T(.55); save_sound("bike/charge", after(q, 0, 9) * tone(320 + 1500 * q) + .5 * after(q, .09, 12) * tone(np.full(len(q), 1318.)) + .25 * after(q, 0, 26) * highpass(noise(len(q), 63)), .5)
    q = T(.9); save_sound("bike/hit", room(after(q, 0, 14) * low(noise(len(q), 64), 1300) * 3 + after(q, 0, 9) * tone(62 + 120 * np.exp(-q * 22)) + .35 * after(q, .01, 11) * sum(tone(np.full(len(q), f)) for f in (427., 713., 1190.)) / 2, ((.06, .25), (.13, .15)), 1600), .82)
    path = f"{ROOT}/sounds.json"; book = json.load(open(path))
    for event, subtitle in (("hum", None), ("start", "bike.start"), ("boost", "bike.boost"), ("charge", "bike.charge"), ("hit", "bike.hit")): book[f"entity.bike.{event}"] = {**({"subtitle": f"subtitles.chromeneon.{subtitle}"} if subtitle else {}), "sounds": [f"chromeneon:bike/{event}"]}
    json.dump(book, open(path, "w"), indent=2)

if __name__ == "__main__": items(); sounds(); print("bike made")
