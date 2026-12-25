# Chrome & Neon

A survival mod for **Minecraft Java 26.4.1** on **Forge 68.0.2**: neon streets, cyberware, and the price of too much chrome.

![A scan at night](docs/scan-night.png)

| The workshop | The Tech Bench | The Ripperdoc Chair |
|---|---|---|
| ![Workshop](docs/workshop.png) | ![Tech Bench screen](docs/tech-bench.png) | ![Body scan](docs/ripperdoc-chair.png) |

The full design is in [PLAN.md](PLAN.md). Finished versions are in [releases](releases).

## Install
Install [GeckoLib](https://www.curseforge.com/minecraft/mc-mods/geckolib) (Forge, 26.4.1), then put the newest `chromeneon-x.y.z.jar` in the `mods` folder of your profile. Keep only one version there at a time.

Because the mod adds ores, Minecraft asks once per world whether to make a backup first. Ores only appear in land nobody has explored yet.

## For developers
- `tools/make_assets.py` makes the models, textures, screens and sounds
- `tools/make_data.py` makes the recipes, drops, ore generation and text. Change balance numbers here
- `build.sh` builds the jar. Set `CP` to the Minecraft, Forge and GeckoLib jars from your own install; they are not included here
- `src/test` is a test-only mod that checks each stage on a real Forge server, and takes screenshots in the real game client
