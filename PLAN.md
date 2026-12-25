# Chrome & Neon: the plan

Minecraft Java 26.4.1, Forge 68.0.2, Java 25. Mod id `chromeneon`.
All art, models, sounds and names of gangs and characters are original. Nothing is copied from the show or the games.

**Animation:** GeckoLib 5.6 for Forge 26.4.1. It must be installed next to this mod.

## How you progress

1. **Early (stone and iron):** find scrap, make circuits, build the Tech Bench. First gun and Reinforced Tendons.
2. **Middle (diamond):** build the Ripperdoc Chair. Kiroshi Optics, Gorilla Arms, Mantis Blades, shotgun, katana.
3. **Late (Nether and after):** chrome alloy for the Sandevistan and smart rifle. Hunt the cyberpsycho boss.

## Materials

| Material | Where it comes from |
|---|---|
| Scrap | Scrap ore (y -16 to 80, stone pickaxe, 1 to 3 each), many chests (60%), 15% of monsters you kill |
| Circuit | Crafted from scrap, redstone, copper and gold; some chests (30%); 6% of pillagers, vindicators, evokers and witches |
| Raw chrome | Chrome ore near the bottom of the world, diamond pickaxe, about 4 times rarer than diamond; rich chests (20%) |
| Chrome ingot | Smelted raw chrome |
| Chrome alloy | 2 chrome ingots + netherite scrap + circuit at the Tech Bench; later the boss drops some |

Later stages add gangs, drones and structures as sources.

## Workstations

**Tech Bench:** 5 scrap, 2 circuits, 1 iron ingot and a crafting table. It takes the exact price from your inventory, works for a few seconds, and gives everything back if it is broken halfway.

| Blueprint | Price | Time |
|---|---|---|
| 2 circuits | 3 scrap, 1 redstone, 1 copper, 1 gold (a crafting table makes only 1, for more scrap) | 3 s |
| Iron ingot | 5 scrap | 2 s |
| Copper ingot | 3 scrap | 2 s |
| Ripperdoc Chair | 12 scrap, 4 circuits, 6 iron, 4 leather, 2 diamonds | 12 s |
| Chrome alloy | 2 chrome ingots, 1 netherite scrap, 1 circuit | 10 s |

**Ripperdoc Chair:** two blocks long. Sit down and the cyberware screen opens: an x-ray of your own character, wired to 20 implant slots in 11 body systems. Implants can be fitted from stage 3.

| Slots | Systems |
|---|---|
| 3 | Cortex, Heart, Skin |
| 2 | Immune System, Nervous System, Skeleton |
| 1 | Eyes, Operating System, Hands, Arms, Legs |

The five planned implants use Eyes (Kiroshi), Operating System (Sandevistan), Arms (Mantis Blades or Gorilla Arms) and Legs (Tendons). The other systems have room for more implants later.

## Cyberware

Implants are fitted and removed at the Ripperdoc Chair. Humanity runs from 100 to 0, and each implant lowers your maximum.

| Implant | Effect | Limits | Humanity cost |
|---|---|---|---|
| Reinforced Tendons | Double jump | Uses extra hunger, does not cancel fall damage | 10 |
| Kiroshi Optics | Eye implant. Night vision, plus the scan wave, radar and lock-on reticles from the Datashard, used with a key and no item in hand | Scan 12 blocks, 4 s cooldown; night vision switches on and off | 10 |
| Gorilla Arms | 7 damage punches, strong knockback | Slow swings, empty hand only | 20 |
| Mantis Blades | 8 damage retractable blades, short lunge | Lunge has a 6 s cooldown | 25 |
| Sandevistan | Mobs and projectiles within 16 blocks run at about 25% speed for 6 s, coloured afterimages | 45 s cooldown, costs 8 Humanity per use | 35 |

**The scanner becomes an eye implant.** The handheld Datashard is the test version of the scan. When the Ripperdoc Chair can fit implants (stage 3), the scan moves into the Kiroshi Optics and the Datashard becomes a part used to craft them.

All five cost 100, so a full set leaves you at zero. You choose a build rather than taking everything.

- **Below 40:** light screen glitches and whispers.
- **Below 20:** stronger glitches, short slowness.
- **At 0:** cyberpsychosis. Damage over time and heavy glitches until treated.
- **Neuroblocker (medicine):** crafted from a golden carrot, glowstone, a circuit and a bottle. Restores 30 temporarily. Sleeping restores a little.

In multiplayer, the Sandevistan slows mobs and projectiles, not other players.

## Weapons

| Weapon | Damage | Magazine | Notes |
|---|---|---|---|
| Pistol | 5 | 12 | Reliable, small recoil |
| Shotgun | 7 pellets of 2.5 | 5 | Falls off quickly past 8 blocks |
| Smart rifle | 4 per round | 24 | Rounds curve to a target within a 20 degree cone |
| Katana | 8, fast | none | Blocks some projectiles; between diamond and netherite |

Ammunition is crafted from scrap, gunpowder and copper. Reload with a key. For comparison, a full bow shot does 6 to 10.

## Mobs

- **Gangers** (melee and gunner): night spawns and structures. 24 health.
- **Security drone:** flies and guards structures. 16 health, weak to melee.
- **Cyberpsycho (boss):** 220 health, three phases, uses a Sandevistan dash. Rare, in one structure type only.
- **Fixer:** trades emeralds and scrap for circuits, ammunition and jobs.

## World

Small natural structures: noodle stand, back-alley clinic, drone relay, gang hideout. Building blocks: wet asphalt, concrete panels, vents, pipes, grates, glowing neon tubes and signs in six colours. Everything is craftable.

## Settings

Already in, in `config/chromeneon-client.toml`: effect detail (full, reduced, minimal), reduce flashing, and screen readout on or off.
Still to come: afterimages, HUD position and size, and a settings screen in the game.

## Stages

- [x] 1. Setup and one test item: **Datashard** (0.2.0: animated device, scan wave, radar, reticles, settings)
- [x] 2. Materials, ores, Tech Bench, Ripperdoc Chair (0.3.0; new cyberware screen in 0.3.1)
- [ ] 3. Implant system, Sandevistan, Kiroshi Optics (takes over the scan), Humanity, medicine, first HUD
- [ ] 4. Other cyberware
- [ ] 5. Weapons
- [ ] 6. Mobs, boss, fixer
- [ ] 7. World generation, neon signs, city blocks
- [ ] 8. Polish: settings, performance, balance

Each stage is built, checked, saved here (code and finished jar), and tested in game before the next one starts.
Numbers here are starting points and will change after play testing.
