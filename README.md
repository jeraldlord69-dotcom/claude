# Chrome & Neon

A survival mod for **Minecraft Java 26.4.1** on **Forge 68.0.2**: neon streets, cyberware, and the price of too much chrome.

![A Sandevistan leaving a trail of afterimages](docs/sandevistan.png)

| Scanning | Fitting implants | Too much chrome |
|---|---|---|
| ![Kiroshi scan](docs/kiroshi-scan.png) | ![Fitting implants](docs/fitting.png) | ![Cyberpsychosis](docs/cyberpsychosis.png) |

![Every implant in all five tiers](docs/implants.png)

![The implants added in 0.8.0](docs/implants-2.png)

![The implants added in 0.11.0](docs/implants-3.png)

![The implants added in 0.12.0](docs/implants-4.png)

![The augments: with a price on top, free ones below](docs/augments.png)

![Slotting augments into an implant](docs/augmenting.png)

![All 36 quickhacks](docs/quickhacks.png)

![Slotting quickhacks into a Cyberdeck](docs/quickhack-screen.png)

| Damage counter | Monowire | Berserk |
|---|---|---|
| ![Damage next to an enemy](docs/damage-counter.png) | ![A wire cutting three enemies](docs/monowire.png) | ![Rage](docs/berserk.png) |

| Another player's Sandevistan | Gorilla Arms | Mantis Blades |
|---|---|---|
| ![Slowed by another player](docs/two-players.png) | ![A punch and its shockwave](docs/gorilla-arms.png) | ![A cut](docs/mantis-blades.png) |

![Pistol, shotgun, smart rifle and katana](docs/weapons.png)

![Ashwing, the mind on a shard: beside you, her menu, and the Lampguard from inside](docs/ashwing.png)

![A tree of perks for each of five attributes](docs/skills.png)

![Grenades, medicine, boosters and street food](docs/supplies.png)

![Submachine gun, revolver and sniper rifle, and the parts for them](docs/weapons-2.png)

| Fitting parts to a gun | Through the scope |
|---|---|
| ![The parts screen](docs/gun-parts.png) | ![The scope](docs/scope.png) |

| Pistol | Smart rifle | Katana |
|---|---|---|
| ![A shot](docs/pistol.png) | ![Rounds steering to a target](docs/smart-rifle.png) | ![A cut](docs/katana.png) |

![Neon signs: 12 pictures in 6 colours](docs/neon-signs.png)

![The people of the city](docs/people.png)

| Three cyberpsychos, and Magnus Kiln | Jobs from the fixer |
|---|---|
| ![No two are the same](docs/cyberpsycho.png) | ![The job board](docs/fixer.png) |

![Sable Rook, the last boss](docs/sable-rook.png)

![The four small places and their bosses](docs/lairs.png)

![The motorbike in its six colours](docs/motorbike.png)

**Contains flashing effects.** Press K in the game to turn them down.

The full design is in [PLAN.md](PLAN.md). Finished versions are in [releases](releases).

## Install
Install [GeckoLib](https://www.curseforge.com/minecraft/mc-mods/geckolib) (Forge, 26.4.1), then put the newest `chromeneon-x.y.z.jar` in the `mods` folder of your profile. Keep only one version there at a time.

Coming from 0.10.0 or older? The ores and materials the mod used to add turn into vanilla ones by themselves. Make a backup of your world first, as with any update.

## For developers
**Models come from Blender** since 0.9.0. In `tools/blender`:
- `design_*.py` holds the shapes, built with the tools in `kit.py`. `bones.json` says which parts move
- `bake.py OUT 192 2 gpu` works out the light, shadow and glow for each one (needs Blender or its `bpy` package)
- Then, in this order: `paint.py OUT` colours all tiers and writes the shapes, `far.py` makes the two lighter versions, `icons.py` draws the pictures for the inventory, `pack.py` makes the textures small
- The game reads them with `client/mesh/Mesh.java`. GeckoLib still moves the parts

The older `make_*.py` tools below still make sounds, icons, animations and data, but they also write their old box models. After running `make_implants.py`, `make_arms.py`, `make_cyber.py`, `make_weapons.py`, `make_machines.py` or `make_assets.py`, bring back the Blender textures and the files in `geckolib/models` with git. `checks/preview.py` only shows those old box models; use `look` in `paint.py` for the new ones.

- `tools/make_assets.py` makes the models, textures, screens and sounds
- `tools/make_ui.py` draws the shapes, icons and letters all screens share, and writes `Shape.java`. The style itself (colours, frames, text) is in `client/screen/Neon.java`
- `tools/checks/preview.py` draws an item model to a picture without starting the game
- `tools/make_data.py` makes the recipes, drops, ore generation and text. Change balance numbers here
- `build.sh` builds the jar. Set `CP` to the Minecraft, Forge and GeckoLib jars from your own install; they are not included here
- `tools/make_arms.py` makes the arms and legs, as items and as parts of the body. How Mantis Blades move is in `client/body/BladeMoves.java`
- `tools/make_cyber.py` makes the implants of 0.8.0 and their sounds. How strong they are is in `cyberware/Stats.java`, and what they do is in `cyberware/Quiet.java`
- `tools/make_weapons.py` makes the weapons, rounds and gun sounds. How strong they are is in `weapon/Gun.java`, and how they move in your hands is in `client/weapon/Moves.java`
- `tools/make_npcs.py` makes the characters: their boxes, skins and visible implants. `tools/make_people.py` makes their voices, sounds and spawn eggs. How they move is in `client/mob`, how they fight is in `mob`, and the jobs are in `mob/Jobs.java`
- `tools/make_quickhacks.py` makes the quickhacks' files and sounds, `tools/hack_icons.py` holds their little pictures, and `tools/blender/quickhacks.py` puts those on the chips (run it after `paint.py`)
- `tools/make_more.py` and `tools/make_extra.py` make the item files and sounds of the implants from 0.11.0 and 0.12.0, and of the augments
- `tools/make_city.py` draws the city blocks and signs, `tools/make_buildings.py` builds the buildings block by block, and `tools/city.py` lists their names. Where they appear and what their chests hold is in `make_data.py`, and `world/CityStructure.java` checks the ground
- `tools/make_bike.py` makes the motorbike's files and sounds. How it drives is in `entity/Bike.java`
- Tools that write item files (`make_people.py`, `make_more.py` and others) also write `items/*.json`. Run `tools/blender/icons.py` for those items afterwards, or they go back to the slow 3D icon
- `tools/make_arsenal.py` makes the files, sounds and screen pictures of the 0.17.0 weapons and all attachments; their shapes are in `tools/blender/design_arsenal.py`. How strong a gun with its parts is: `weapon/Build.java`
- `tools/make_skills.py` and `tools/make_perks.py` make the sounds of skills and perks, and the throwing knife. What perks do is in `cyberware/Perks.java`, their words are in `tools/perk_texts.py` and their icons in `tools/perk_icons.py` (run `make_ui.py` after changing one). `tools/make_supplies.py` makes the files and sounds of grenades, medicine and food; their shapes are in `tools/blender/design_supplies.py`
- `tools/make_keepers.py` makes the voices and sounds of the four bosses of the small places
- `tools/make_rook.py` makes Sable Rook's sounds and item files
- `tools/checks/audit.py` looks for missing textures, names, sounds, recipes and loot
- `src/test` is a test-only mod that checks each stage on a real Forge server, and takes screenshots in the real game client

## Credits
The interface uses letters made from [Saira Semi Condensed](https://github.com/Omnibus-Type/Saira), under the SIL Open Font License 1.1. A copy of the licence is in `tools/fonts` and inside the jar.
