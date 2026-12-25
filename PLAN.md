# Chrome & Neon: the plan

Minecraft Java 26.4.1, Forge 68.0.2, Java 25. Mod id `chromeneon`.
All art, models, sounds and names of gangs and characters are original. Nothing is copied from the show or the games.

Ideas and rules from the setting are collected in [docs/REFERENCE.md](docs/REFERENCE.md).

**Animation:** GeckoLib 5.6 for Forge 26.4.1. It must be installed next to this mod.

## How you progress

1. **Early (iron):** build the Tech Bench, make tier 1 implants from copper.
2. **Middle (a few diamonds):** build the Ripperdoc Chair and get your first implants fitted. Upgrade to iron and gold.
3. **Late (Nether, ancient cities):** diamond and netherite tiers. Hunt the cyberpsycho boss.

## Materials

**Everything you need is made from vanilla materials.** An upgrade also uses up the tier below it.
The mod's own finds are bonus loot, never required. The Tech Bench recycles them:

| Find | Where | Recycles into |
|---|---|---|
| Scrap | Scrap ore, chests, some monsters | 5 make 1 iron, 3 make 1 copper |
| Circuit | Some chests, illagers and witches | 2 make 1 gold |
| Raw chrome | Chrome ore near the bottom of the world, about 4 times rarer than diamond | Smelt it, then 1 makes 1 diamond |

## Workstations

**Tech Bench** (crafting table): 5 iron, 2 copper, 1 redstone, 1 crafting table. It has three pages: implants, gear and recycling. It takes the exact price, works for a few seconds, and gives everything back if it is broken halfway.

**Ripperdoc Chair** (Tech Bench): 8 iron, 8 copper, 8 redstone, 4 leather, 2 diamonds. Sit down to fit, swap or remove implants. Each operation costs 2 hearts but never kills.

| Slots | Systems |
|---|---|
| 3 | Cortex, Heart, Skin |
| 2 | Immune System, Nervous System, Skeleton |
| 1 | Eyes, Operating System, Hands, Arms, Legs |

## Implants: five tiers

Copper, Iron, Gold, Diamond, Netherite. Every number gets better with each tier. All of them are in `Stats.java`, and all prices in `tools/make_data.py`.

**Kiroshi Optics** (eyes)

| Tier | Added cost | Range | Names last | Scan again after | Night vision | Humanity |
|---|---|---|---|---|---|---|
| I | 8 copper, 4 redstone, 2 glass, 2 amethyst | 12 | 3.2 s | 6 s | 20 s | -12 |
| II | 8 iron, 8 redstone, 4 glass, 2 ender pearls | 16 | 4.5 s | 5 s | 45 s | -11 |
| III | 10 gold, 12 redstone, 8 quartz, 1 spyglass | 20 | 6 s | 4 s | 90 s | -10 |
| IV | 6 diamonds, 4 eyes of ender, 4 glowstone, 4 gold | 26 | 8 s | 3.5 s | 240 s | -9 |
| V | 1 netherite, 8 diamonds, 6 eyes of ender, 1 echo shard | 32 | 10 s | 3 s | never runs out | -8 |

Enemies in range are always outlined in red, also through walls. It costs nothing and needs no key. A scan (V) adds their names and distance, and from tier III their health.

**Sandevistan** (operating system)

| Tier | Added cost | World speed | You run | Lasts | Reach | Cooldown | Per use | Humanity |
|---|---|---|---|---|---|---|---|---|
| I | 16 copper, 16 redstone, 2 clocks, 2 ender pearls, 8 sugar | 60% | +10% | 3 s | 10 | 60 s | -10 | -40 |
| II | 16 iron, 24 redstone, 2 clocks, 4 ender pearls | 50% | +15% | 4 s | 12 | 55 s | -9 | -37 |
| III | 20 gold, 16 quartz, 4 clocks, 4 blaze rods | 40% | +20% | 5 s | 14 | 50 s | -8 | -34 |
| IV | 10 diamonds, 6 blaze rods, 6 eyes of ender, 2 ghast tears | 30% | +25% | 6.5 s | 17 | 45 s | -7 | -31 |
| V | 2 netherite, 12 diamonds, 8 eyes of ender, 4 echo shards | 20% | +30% | 8 s | 20 | 40 s | -6 | -28 |

It slows mobs, projectiles, falling blocks and dropped items, but not players or your own arrows. Bosses never drop below 70%.

Press the key to switch it on, press again to switch it off. It stops by itself when its time is up, and then has to cool down. Switching it off early shortens the cooldown to match, but never below 40% of it. Humanity is paid bit by bit, only for the time it runs.

Afterimages stay where they are for as long as it is on. When it stops they vanish one after the other, oldest first.

**Still to come (stage 4), also in five tiers:** Reinforced Tendons (legs, double jump), Mantis Blades and Gorilla Arms (arms).

## Humanity

Starts at 100. Each implant lowers your limit while it is fitted, and the Sandevistan costs some while it runs. It comes back slowly by itself (1 every 20 seconds), and a full night's sleep restores 30.

- **Below 40:** light glitches. **Below 20:** heavy ones.
- **At 0, cyberpsychosis:** heavy glitches, no Sandevistan, and 1 heart of damage every 3 seconds. Like hunger, it stops at half health on Easy, at half a heart on Normal, and can kill on Hard. It does not heal by itself.
- **Neuroblocker:** 1 amethyst, 1 golden carrot, 2 redstone and a glass bottle. Restores 40 and ends cyberpsychosis. The Tech Bench makes 3 at a time for less.
- Implants survive death. Humanity starts fresh.

## Keys

V scans, N is night vision, Z is the Sandevistan, K opens the effect settings. All can be changed under Controls.
For testing, with cheats on: `/cyberware humanity 15` and `/cyberware refresh`.

## Weapons

| Weapon | Damage | Magazine | Notes |
|---|---|---|---|
| Pistol | 5 | 12 | Reliable, small recoil |
| Shotgun | 7 pellets of 2.5 | 5 | Falls off quickly past 8 blocks |
| Smart rifle | 4 per round | 24 | Rounds curve to a target within a 20 degree cone |
| Katana | 8, fast | none | Blocks some projectiles; between diamond and netherite |

Weapons and ammunition are made from vanilla materials (gunpowder, copper, iron). Reload with a key. For comparison, a full bow shot does 6 to 10.

## Mobs

- **Gangers** (melee and gunner): night spawns and structures. 24 health.
- **Security drone:** flies and guards structures. 16 health, weak to melee.
- **Cyberpsycho (boss):** 220 health, three phases, uses a Sandevistan dash. Rare, in one structure type only.
- **Fixer:** trades emeralds and scrap for materials, ammunition and jobs.

## World

Small natural structures: noodle stand, back-alley clinic, drone relay, gang hideout. Building blocks: wet asphalt, concrete panels, vents, pipes, grates, glowing neon tubes and signs in six colours. Everything is craftable.

## Settings

Press K, or open Mods, Chrome & Neon, Config: reduce flashing, effect detail (full, reduced, minimal), and screen effects on or off. The game's own "Hide Lightning Flashes" option also turns on reduced flashing.
Still to come: HUD position and size.

## Stages

- [x] 1. Setup and one test item: **Datashard** (0.2.0: animated device, scan wave, reticles, settings)
- [x] 2. Materials, ores, Tech Bench, Ripperdoc Chair (0.3.0; new cyberware screen in 0.3.1)
- [x] 3. Implant system with five tiers, Sandevistan, Kiroshi Optics (took over the scan), Humanity, medicine, HUD, settings screen (0.4.0; on/off Sandevistan, outlines through walls and new implant models in 0.4.1; plain cooldown and lasting afterimages in 0.4.2)
- [ ] 4. Other cyberware
- [ ] 5. Weapons
- [ ] 6. Mobs, boss, fixer
- [ ] 7. World generation, neon signs, city blocks
- [ ] 8. Polish: settings, performance, balance

Each stage is built, checked, saved here (code and finished jar), and tested in game before the next one starts.
Numbers here are starting points and will change after play testing.
