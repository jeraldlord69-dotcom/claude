"""Sounds for skills, Street Cred and perks. What they do is in cyberware/Skills.java, the screen is client/screen/SkillScreen.java. Run: python3 tools/make_skills.py"""
import json, os
import numpy as np
from make_assets import ROOT, save_sound, tone
from make_machines import noise, highpass
from make_weapons import T, after, low, room

def sounds():
    os.makedirs(f"{ROOT}/sounds/skill", exist_ok=True)
    note = lambda q, at, f, k=6: after(q, at, k) * (np.sin(2 * np.pi * f * q) + .35 * np.sin(4 * np.pi * f * q) + .15 * np.sign(np.sin(2 * np.pi * f * .5 * q)))
    q = T(.9); save_sound("skill/up", room(note(q, 0, 523, 9) * .7 + note(q, .09, 784, 7), ((.11, .25),), 3200), .5)
    q = T(1.9); save_sound("skill/cred", room(sum(note(q, at, f, 3.4) for at, f in ((0, 220), (0, 330), (.14, 440), (.28, 659))) * .5 + .7 * after(q, 0, 7) * tone(48 + 120 * np.exp(-q * 14)) + .12 * after(q, .28, 5) * highpass(noise(len(q), 701)), ((.13, .3), (.29, .18)), 2800), .7)
    q = T(1.0); save_sound("skill/perk", room(after(q, 0, 22) * low(noise(len(q), 702), 2400) * 1.6 + note(q, .05, 330, 5) * .5 + note(q, .05, 495, 5) * .5 + .4 * np.minimum(1, q / .3) * after(q, .3, 6) * tone(700 + 900 * q), ((.09, .3),), 3000), .6)
    path = f"{ROOT}/sounds.json"; book = json.load(open(path))
    for event, sub in (("up", "skill"), ("cred", "cred"), ("perk", "perk")): book[f"skill.{event}"] = {"subtitle": f"subtitles.chromeneon.{sub}", "sounds": [f"chromeneon:skill/{event}"]}
    json.dump(book, open(path, "w"), indent=2)

if __name__ == "__main__": sounds(); print("skills made")
