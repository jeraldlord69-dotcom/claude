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

**Tech Bench** (crafting table): 5 iron, 2 copper, 1 redstone, 1 crafting table. It has four pages: implants, weapons, gear and recycling. It takes the exact price, works for a few seconds, and gives everything back if it is broken halfway.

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

It slows mobs, projectiles, falling blocks and dropped items, but not your own arrows. Bosses never drop below 70%.

Press the key to switch it on, press again to switch it off. It stops by itself when its time is up, and then has to cool down. Switching it off early shortens the cooldown to match, but never below 40% of it. Humanity is paid bit by bit, only for the time it runs.

Afterimages stay where they are for as long as it is on. When it stops they vanish one after the other, oldest first.

**With other players:** everyone nearby lives in slowed time too: walking, jumping, eating, digging and attacking. The only protection is your own Sandevistan, of any tier, while it is running. Everyone sees the same afterimages, scans, shockwaves and cuts, and the implants on each other's bodies. All players need the same version of the mod.

**Reinforced Tendons** (legs). Press jump again in mid-air.

| Tier | Added cost | Extra height | Jumps in mid-air | Falls you survive unhurt | Stops working after a fall of | Humanity |
|---|---|---|---|---|---|---|
| I | 8 copper, 4 redstone, 6 string, 2 slimeballs | 1.3 | 1 | +1 | 4 | -10 |
| II | 10 iron, 8 redstone, 4 slimeballs, 6 feathers | 1.5 | 1 | +2 | 5 | -9 |
| III | 12 gold, 8 quartz, 2 pistons, 6 slimeballs | 1.7 | 1 | +3 | 6 | -8 |
| IV | 6 diamonds, 6 gold, 3 blaze rods, 3 phantom membranes | 2.0 | 1 | +4 | 8 | -7 |
| V | 1 netherite, 8 diamonds, 4 breeze rods, 1 echo shard | 2.4 each | 2 | +6 | 10 | -6 |

**Gorilla Arms** (arms). Punch with an empty hand. A full punch also hits everything close to the target for 35%.

| Tier | Added cost | Damage | Punches a second | Knockback | Shockwave | Humanity |
|---|---|---|---|---|---|---|
| I | 20 copper, 12 redstone, 2 pistons, 4 leather | 6 | 1 | 1 | 1.5 | -26 |
| II | 24 iron, 16 redstone, 4 pistons | 7.5 | 1.05 | 1.5 | 1.8 | -24 |
| III | 20 gold, 12 quartz, 6 pistons, 4 magma cream | 9 | 1.1 | 2 | 2.2 | -22 |
| IV | 12 diamonds, 8 obsidian, 5 blaze rods, 8 pistons | 10.5 | 1.15 | 2.5 | 2.6 | -20 |
| V | 2 netherite, 12 diamonds, 8 crying obsidian, 2 echo shards | 12 | 1.2 | 3 | 3 | -18 |

**Mantis Blades** (arms). B folds them out, and they need an empty hand. Full hits cause bleeding, 1 damage a second through armour. The use key leaps at an enemy out of reach and hits for 130%.

| Tier | Added cost | Damage | Cuts a second | Bleeding | Leap | Leap again after | Humanity |
|---|---|---|---|---|---|---|---|
| I | 16 copper, 12 redstone, 8 flint, 4 spider eyes | 4.5 | 1.6 | 2 s | 5 | 10 s | -26 |
| II | 20 iron, 16 redstone, 6 spider eyes, 2 ender pearls | 5.5 | 1.7 | 3 s | 6 | 9 s | -24 |
| III | 18 gold, 16 quartz, 3 blaze rods, 4 ender pearls | 6.5 | 1.8 | 4 s | 7 | 8 s | -22 |
| IV | 12 diamonds, 5 blaze rods, 4 eyes of ender, 1 ghast tear | 7.5 | 1.9 | 5 s | 8.5 | 7 s | -20 |
| V | 2 netherite, 12 diamonds, 6 eyes of ender, 3 echo shards | 8.5 | 2 | 6 s | 10 | 6 s | -18 |

There is one slot for arms, so you choose one kind. For comparison, a netherite sword does 8 damage 1.6 times a second and can still be enchanted.

## More implants (0.8.0)

Each range runs from tier I to V. All of them can be seen in the Tech Bench, with one row for every implant and a button for each tier.

| Implant | Where | What it does | Tier I | Tier V, on top of tier IV |
|---|---|---|---|---|
| Newton Module | Cortex | Every kill takes 2 to 7 s off all waiting times | 8 copper, 6 redstone, 1 clock, 4 string | 1 netherite, 8 diamond, 6 ender eye, 2 echo shard |
| Second Heart | Heart | Brings you back when you would die, with 30 to 75% health. Rests 10 to 4 minutes | 12 copper, 16 redstone, 1 golden apple, 4 leather | 2 netherite, 10 diamond, 1 totem of undying, 2 echo shard |
| Blood Pump | Heart | H heals 6 to 16 over 3 s. Rests 60 to 36 s | 10 copper, 8 redstone, 4 glass, 2 glistering melon slice | 1 netherite, 8 diamond, 2 ghast tear, 1 echo shard |
| Heal-On-Kill | Heart | Every kill heals 1 to 4 | 8 copper, 4 redstone, 4 apple, 4 bone | 1 netherite, 7 diamond, 2 golden apple, 1 ghast tear |
| Detoxifier | Immune system | Bad effects are 25 to 85% shorter. No poison from tier III, no wither at V | 8 copper, 8 charcoal, 1 milk bucket, 2 glass | 1 netherite, 6 diamond, 1 wither rose, 1 ghast tear |
| Kerenzikov | Nerves | C dodges where you walk and slows time around you for 0.6 to 1.4 s. Rests 8 to 4 s | 12 copper, 12 redstone, 1 clock, 4 rabbit hide | 1 netherite, 10 diamond, 4 breeze rod, 2 echo shard |
| Adreno-Trigger | Nerves | 10 to 30% faster for 3 to 8 s when a fight begins | 8 copper, 6 redstone, 12 sugar, 2 glass | 1 netherite, 7 diamond, 3 breeze rod, 4 blaze rod |
| Subdermal Armor | Skin | +2 to +8 armour, up to +3 toughness | 20 copper, 6 leather, 6 redstone, 4 flint | 2 netherite, 14 diamond, 2 shulker shell, 6 crying obsidian |
| Optical Camo | Skin | X makes enemies lose you for 5 to 15 s, bosses excepted. Attacking gives you away. Rests 60 to 40 s | 14 copper, 14 redstone, 16 glass, 6 amethyst shard | 2 netherite, 10 diamond, 3 echo shard, 6 ender eye |
| Shock-n-Awe | Skin | 15 to 40% chance to shock everyone around you for 2 to 6 when you get hit | 24 copper, 12 redstone, 1 lightning rod, 4 string | 1 netherite, 9 diamond, 4 breeze rod, 1 echo shard |
| Titanium Bones | Skeleton | 1 to 5 extra hearts | 14 copper, 12 bone, 6 redstone, 12 iron nugget | 1 netherite, 10 diamond, 16 bone block, 1 nautilus shell |
| Dense Marrow | Skeleton | Hits up close do 10 to 30% more, and make you hungrier | 10 copper, 24 bone meal, 6 redstone, 2 leather | 1 netherite, 9 diamond, 1 wither skeleton skull, 12 bone block |
| Ballistic Coprocessor | Hands | Pistol and shotgun rounds bounce 1 to 3 times, towards enemies, and do 20 to 60% more after a bounce | 10 copper, 8 redstone, 6 flint, 2 slime ball | 1 netherite, 8 diamond, 4 ender eye, 1 echo shard |
| Smart Link | Hands | Smart Rifle: 4 to 20 blocks further, wider aim, 10 to 30% more damage | 10 copper, 10 redstone, 1 compass, 2 glass | 1 netherite, 8 diamond, 6 ender eye, 1 echo shard |
| Monowire | Arms | Empty hand. 4 to 8 damage, reaches 4.5 to 6.5 blocks, everyone in front takes 70% of it | 18 copper, 12 redstone, 16 string, 4 flint | 2 netherite, 12 diamond, 3 breeze rod, 3 echo shard |
| Berserk | Operating system | On the Sandevistan key. 5 to 10 s of 15 to 40% more damage up close and 20 to 40% less taken. Kills heal 2 to 6. Rests 60 to 40 s | 16 copper, 16 redstone, 12 rotten flesh, 4 spider eye | 2 netherite, 12 diamond, 1 wither skeleton skull, 3 echo shard |
| Fortified Ankles | Legs | Sneak and jump: 2.6 to 6.8 blocks high. Falls 3 to 9 blocks longer without getting hurt | 10 copper, 4 redstone, 3 slime ball, 3 leather | 1 netherite, 8 diamond, 3 breeze rod, 3 slime block |

You can wear different implants in one part of the body, but never two of the same. Only one of Sandevistan and Berserk, one of the three arms, one of the two legs, and one of the two hands.

**Damage counter:** the number next to an enemy adds up all your hits on it, after its armour. Yellow is a headshot or a critical hit, red is the last hit. It can be switched off with K.

## Humanity

Starts at 100. Each implant lowers your limit while it is fitted, and the Sandevistan costs some while it runs. It comes back slowly by itself (1 every 20 seconds), and a full night's sleep restores 30.

- **Below 30:** light glitches. **Below 15:** heavy ones. A full set of tier 5 implants leaves you at 40.
- **At 0, cyberpsychosis:** heavy glitches, no Sandevistan, and 1 heart of damage every 3 seconds. Like hunger, it stops at half health on Easy, at half a heart on Normal, and can kill on Hard. It does not heal by itself.
- **Neuroblocker:** 1 amethyst, 1 golden carrot, 2 redstone and a glass bottle. Restores 40 and ends cyberpsychosis. The Tech Bench makes 3 at a time for less.
- Implants survive death. Humanity starts fresh.

## Keys

V scans, N is night vision, Z is the Sandevistan or Berserk, B the Mantis Blades, H the Blood Pump, C the Kerenzikov dodge, X Optical Camo, R reloads a gun, K opens the effect settings. All can be changed under Controls.
For testing, with cheats on: `/cyberware humanity 15` and `/cyberware refresh`.

## Weapons

Made on the Weapons page of the Tech Bench. For comparison, a full bow shot does 6 to 10 damage about once a second, and a diamond sword does 7 damage 1.6 times a second.

| Weapon | Price | Damage | Magazine | Notes |
|---|---|---|---|---|
| Pistol | 10 iron, 6 copper, 4 redstone, 2 flint | 5, headshots 7.5 | 12, reload 1.5 s | 3.3 shots a second. Rounds skip off walls once at flat angles |
| Shotgun | 16 iron, 6 gold, 2 pistons, 8 redstone | 7 pellets of 2.5 | 5, one shell at a time | Falls off past 8 blocks, pushes back up close |
| Smart rifle | 12 iron, 8 gold, 4 diamonds, 8 quartz, 2 eyes of ender, 1 spyglass | 3 per round | 24, reload 2.3 s | 5 shots a second. Rounds steer to the enemy in the brackets, up to 40 blocks away. Animals, villagers and players are only chosen when you point right at them, your own pets never |
| Katana | 5 diamonds, 8 iron, 2 blaze rods, 4 leather, 1 netherite scrap | 7, 1.8 times a second | none | Takes sword enchantments. Guarding halves damage from the front and sends arrows and bullets back where you look |

- **Rounds** can be crafted anywhere: 8 pistol rounds from gunpowder and copper, 4 shells from gunpowder, paper and an iron nugget, 12 smart rounds from gunpowder, copper, quartz and redstone. The Tech Bench makes them for a little less. Some turn up in dungeon, mine and outpost chests.
- **Controls:** left click shoots (hold it for the rifle), right click aims or guards, R reloads. Doors, chests and villagers still work with a gun in your hand.
- Bullets are real things in the world: a Sandevistan slows them, a katana can turn them, and endermen dodge them like arrows.
- Numbers are in `weapon/Gun.java` and `weapon/KatanaItem.java`.

## People (0.10.0)

Numbers are for Normal difficulty. How they behave is in `mob/`, what they drop is in `tools/make_data.py`, what the fixer trades is in `mob/Offer.java`.

**Gangers** come out at night, under the open sky, in groups of 2 to 4 from one of three gangs. Never on the first day of a world, and not on mushroom islands. 24 health, 3 armour. Six in ten carry a blade (5 damage: slash, backhand, and a lunge you can step away from). The others carry a gun: short bursts, then they reload. They don't shoot each other. They drop scrap, often a Gang Tag, sometimes a circuit, an emerald or a Neuroblocker.

**Security drones** also come at night, alone and rarer. 16 health. They hover above you and fire three bolts of 2.5. Hits up close do half as much again. Shot down, they crash. They drop scrap, redstone and circuits.

**The cyberpsycho** only comes if you start a Cyberpsycho Contract, outside. 220 health, 8 armour. It leaves after two minutes without anyone near.

| Phase | Health | What is new |
|---|---|---|
| 1 | above 66% | Two cuts in a row, a long stab, a leap that slams the ground, a stream of rounds |
| 2 | above 33% | A Sandevistan: everyone nearby is slowed, unless their own is running. Three dashes, then it is worn out for a moment. Also a pulse that switches off your running implants |
| 3 | the rest | Five dashes, less rest, and it attacks everything that moves |

It drops 1 netherite scrap, 2 to 4 raw chrome, scrap, circuits, emeralds, and one implant of tier 2 to 4. Everyone in the fight gets the goal.

**The fixer** comes when you call him with a **Burner Phone** (Tech Bench: 4 iron, 2 gold, 8 redstone, 2 amethyst, 1 paper; one call every five minutes), and on some mornings by himself. He stays about ten minutes. Hit him and he is gone.

| He sells | Price | | He buys | Pays |
|---|---|---|---|---|
| Cyberpsycho Contract | 12 emeralds, 4 circuits | | 3 Gang Tags | 2 emeralds |
| 20 pistol rounds, or 8 shells | 1 emerald | | 14 scrap | 1 emerald |
| 20 smart rounds | 2 emeralds | | 5 circuits | 1 emerald |
| 1 Neuroblocker | 4 emeralds | | 1 raw chrome | 1 emerald |
| Two tier I implants, picked at random | 12 emeralds, 6 scrap | | One of copper, gunpowder or glass | 1 emerald |
| One tier II implant, picked at random | 24 emeralds, 12 scrap | | | |
| One of quartz, ender pearls, amethyst or redstone | 1 to 3 emeralds | | | |

## World

Still to come in stage 7. Gangers, drones and a cyberpsycho will also guard some of these.

Small natural structures: noodle stand, back-alley clinic, drone relay, gang hideout. Building blocks: wet asphalt, concrete panels, vents, pipes, grates, glowing neon tubes and signs in six colours. Everything is craftable.

## Settings

Press K, or open Mods, Chrome & Neon, Config: reduce flashing, effect detail (full, reduced, minimal), screen effects on or off, and the damage counter on or off. The game's own "Hide Lightning Flashes" option also turns on reduced flashing.
Still to come: HUD position and size.

## Stages

- [x] 1. Setup and one test item: **Datashard** (0.2.0: animated device, scan wave, reticles, settings)
- [x] 2. Materials, ores, Tech Bench, Ripperdoc Chair (0.3.0; new cyberware screen in 0.3.1)
- [x] 3. Implant system with five tiers, Sandevistan, Kiroshi Optics (took over the scan), Humanity, medicine, HUD, settings screen (0.4.0; on/off Sandevistan, outlines through walls and new implant models in 0.4.1; plain cooldown and lasting afterimages in 0.4.2)
- [x] 4. Reinforced Tendons, Gorilla Arms, Mantis Blades, implants visible on the body, and Sandevistans that slow other players (0.5.0)
- [x] New look for every screen, the HUD and every model (0.6.0): one shared interface style with its own lettering, smooth metal with cut edges, and lights that stay bright in the dark. Mantis Blades rebuilt longer, slimmer and in dark steel, with their own unfolding, cuts, sprint and leap (0.6.1)
- [x] 5. Pistol, shotgun, smart rifle and katana, with rounds, aiming, recoil, reloads, a target finder and deflected shots (0.7.0)
- [x] Damage counter, and 17 more implants with ideas from the setting (0.8.0). Also fixed: enemies in slowed time could shrug off most hits
- [x] Every model rebuilt in Blender (0.9.0): round and bevelled shapes instead of boxes, with light, shadow and worn edges baked in. Small icons and far away models use lighter versions to keep the game quick
- [x] 6. Gangers, security drones, the cyberpsycho boss and the trading fixer (0.10.0). Also fixed: when many of this mod's items were on screen at once, some icons could go missing
- [ ] 7. World generation, neon signs, city blocks
- [ ] 8. Polish: settings, performance, balance

Each stage is built, checked, saved here (code and finished jar), and tested in game before the next one starts.
Numbers here are starting points and will change after play testing.
