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

**The mod has no materials of its own.** Everything is made from vanilla ones, and an upgrade also uses up the tier below it.

Worlds from before 0.11.0 can still hold the old ores and materials. They turn into vanilla things by themselves: ores into stone or deepslate, scrap into iron nuggets, circuits into gold nuggets, chrome into diamonds, chrome alloy into netherite scrap, and Gang Tags into emeralds.

## Workstations

**Tech Bench** (crafting table): 5 iron, 2 copper, 1 redstone, 1 crafting table. It has four pages: implants, augments, weapons and gear. It takes the exact price, works for a few seconds, and gives everything back if it is broken halfway.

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
| I | 16 copper, 16 redstone, 2 clocks, 2 ender pearls, 8 sugar | 60% | +10% | 5 s | 10 | 60 s | -10 | -40 |
| II | 16 iron, 24 redstone, 2 clocks, 4 ender pearls | 50% | +15% | 6.5 s | 12 | 55 s | -9 | -37 |
| III | 20 gold, 16 quartz, 4 clocks, 4 blaze rods | 40% | +20% | 8 s | 14 | 50 s | -8 | -34 |
| IV | 10 diamonds, 6 blaze rods, 6 eyes of ender, 2 ghast tears | 30% | +25% | 10.5 s | 17 | 45 s | -7 | -31 |
| V | 2 netherite, 12 diamonds, 8 eyes of ender, 4 echo shards | 20% | +30% | 13 s | 20 | 40 s | -6 | -28 |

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

You can wear different implants in one part of the body, but never two of the same. There is one slot each for eyes, operating system (Sandevistan, Berserk, Cyberdeck), arms, legs and hands.

## More implants (0.11.0)

| Implant | Where | What it does | Tier I | Tier V, on top of tier IV |
|---|---|---|---|---|
| Cyberdeck | Operating system | Z hacks whoever you look at, sneak and Z picks the next hack, N slots them in. 6 to 12 RAM, which fills up by itself | 16 copper, 24 redstone, 1 comparator, 2 ender pearl | 2 netherite, 12 diamond, 8 ender eye, 4 echo shard |
| Projectile Launcher | Arms | Use key with an empty hand: a rocket for 9 to 19 damage within 2.5 to 4 blocks. Never breaks blocks. Rests 9 to 5 s | 18 copper, 12 redstone, 8 gunpowder, 1 piston | 2 netherite, 12 diamond, 3 breeze rod, 8 tnt |
| Self-ICE | Cortex | Stops one hack, pulse or bad effect, then rests 60 to 20 s | 8 copper, 8 redstone, 8 snowball, 2 amethyst shard | 1 netherite, 7 diamond, 6 blue ice, 2 echo shard |
| Ex-Disk | Cortex | 15 to 70% more experience, and 1 to 3 more RAM | 8 copper, 6 redstone, 8 lapis, 1 book | 1 netherite, 7 diamond, 5 lapis block, 1 sculk catalyst |
| Biomonitor | Heart | Heals 4 to 12 by itself below 35% health. Rests 75 to 40 s | 8 copper, 10 redstone, 1 clock, 2 apple | 1 netherite, 8 diamond, 2 ghast tear, 3 golden apple |
| Microrotors | Heart | 6 to 20% faster attacks up close | 12 copper, 6 redstone, 6 feather, 4 string | 1 netherite, 8 diamond, 4 breeze rod, 8 wind charge |
| Pain Editor | Immune system | Stops 4 to 13% of all damage | 12 copper, 8 redstone, 6 poppy, 1 honey bottle | 1 netherite, 10 diamond, 1 wither rose, 3 ghast tear |
| Reflex Tuner | Nerves | Slows time for 1.5 to 3.5 s when a hit leaves you below 35% health. Rests 60 to 35 s | 12 copper, 12 redstone, 1 clock, 1 note block | 1 netherite, 10 diamond, 2 breeze rod, 3 echo shard |
| Neofiber | Nerves | 4 to 14% chance to avoid a hit | 10 copper, 8 redstone, 8 glass, 8 string | 1 netherite, 9 diamond, 8 end rod, 2 echo shard |
| Nano-Plating | Skin | Stops one arrow or bullet every 14 to 5 s | 18 copper, 8 redstone, 6 flint, 3 leather | 1 netherite, 12 diamond, 2 shulker shell, 2 breeze rod |
| Scar Coalescer | Skeleton | The less health you have, the less hurts you: up to 12 to 32% | 12 copper, 10 bone, 6 redstone, 8 rotten flesh | 1 netherite, 9 diamond, 12 bone block, 2 ghast tear |
| Shock Absorber | Hands | 25 to 80% less recoil and spread | 10 copper, 6 redstone, 3 slime ball, 2 leather | 1 netherite, 7 diamond, 3 slime block, 2 breeze rod |
| Lynx Paws | Legs | Enemies notice you from 70 to 25% of the distance, and you sneak faster | 8 copper, 4 redstone, 6 white wool, 3 leather | 1 netherite, 8 diamond, 2 sculk sensor, 2 echo shard |

What it can do depends on the quickhacks you slot in, see below.

**Kiln Frame:** three parts that only Magnus Kiln drops, 5% each. They have no tiers and no recipe.

- **Kiln Heart** (operating system): Z burns everyone within 6.5 blocks for up to 14, every 30 s. 20% less damage taken, and fire doesn't hurt you.
- **Kiln Fists** (arms): 15 damage, just under once a second, with fire and a wide shockwave.
- **Kiln Striders** (legs): climb a whole block, fall 14 blocks further, and end long falls in a shockwave.

**Damage counter:** the number next to an enemy adds up all your hits on it, after its armour. Yellow is a headshot or a critical hit, red is the last hit. It can be switched off with K.

## More implants (0.12.0)

| Implant | Where | What it does, tier I to V |
|---|---|---|
| Limbic System | Cortex | 5 to 18% chance that a hit does 50 to 100% more. Works for fists, blades, guns, rockets and hacks |
| Mechatronic Core | Cortex | 10 to 35% more damage to gangers, drones, cyberpsychos, iron golems and players with implants |
| Synthetic Lungs | Heart | Breath lasts 2 to 10 times as long under water, and sprinting makes you 20 to 65% less hungry |
| Cataresist | Immune system | 15 to 55% less damage from fire, cold, magic, lightning and explosions |
| Painducer | Immune system | 15 to 40% of every hit is spread over the next 5 s |
| Tyrosine Injector | Nerves | You dig and chop 8 to 30% faster |
| Rangeguard | Skin | 12 to 34% less damage from arrows and bullets shot from more than 8 blocks away |
| Proxishield | Skin | 2 to 5% less damage for each enemy within 6 blocks, four at most |
| Spring Joints | Skeleton | Stops 20 to 75% of knockback and 20 to 65% of fall damage |
| Microgenerator | Hands | The first round after a full reload shocks its target and everyone beside it for 2 to 7 |
| Ligament System | Legs | You run 6 to 16% faster. From tier IV you run up whole blocks |

Their prices are in `tools/make_data.py`, their numbers in `cyberware/Stats.java`.

## Augments (0.12.0)

Small chips that slot into an implant, on the second page of the Ripperdoc Chair. The Tech Bench has a page for making them. An implant has one place at tiers I and II, two at III and IV, and three at V. The parts of the Kiln Frame have two. Slotting is free and doesn't hurt, an augment can always be taken out again, and an upgraded implant keeps what was in it.

| Augment | Fits | Buff | Price | Made from |
|---|---|---|---|---|
| Endless Loop | Sandevistan | Your Sandevistan lasts until you switch it off | Past its normal time it costs half a heart every second | 2 netherite scrap, 4 clock, 2 echo shard |
| Overclock | Implants you use with a key | Ready again 40% sooner | Every use costs a whole heart | 4 redstone block, 6 blaze powder, 3 diamond |
| Blood Edge | Arms, but not the Projectile Launcher | Your implanted arms hit 30% harder | Every full hit costs a quarter of a heart | 3 diamond, 1 ghast tear, 3 fermented spider eye |
| Hollow Frame | Legs | You run 14% faster | You have two hearts less | 3 phantom membrane, 16 feather, 2 diamond |
| Cracked Firmware | Any implant below tier V | The implant works one tier better | It takes 10 more Humanity | 4 ender eye, 4 comparator, 4 diamond |
| Redline | Berserk | Berserk lasts 60% longer | Afterwards you are weak and slow for 6 seconds | 6 magma cream, 3 blaze rod, 2 diamond |
| Hot Wire | Cyberdeck | RAM comes back twice as fast | Every hack costs half a heart | 4 copper block, 4 blaze rod, 2 ender eye |
| Heavy Warhead | Projectile Launcher | Rockets do 35% more damage and reach a block further | The launcher rests 40% longer | 4 tnt, 4 fire charge, 2 diamond |
| Blood Debt | Blood Pump, Heal-On-Kill and Biomonitor | The implant heals 50% more | You have one heart less | 1 golden apple, 8 nether wart, 2 diamond |
| Dead Weight | Armour under your skin, and Titanium Bones | +4 armour | You run 8% slower | 4 iron block, 6 obsidian, 2 diamond |
| Quick Relay | Implants that have to rest | Ready again 12% sooner | Free | 16 redstone, 6 gold ingot, 1 clock |
| Fine Edge | Arms | Your implanted arms hit 8% harder | Free | 8 iron ingot, 8 flint, 4 amethyst shard |
| Soft Lining | Any implant | Takes 3 less Humanity | Free | 8 white wool, 4 slime ball, 1 honey bottle |
| Long Coil | Implants that run for a while | Lasts 15% longer | Free | 24 copper ingot, 12 redstone, 8 quartz |
| Light Step | Legs | You run 4% faster | Free | 16 sugar, 4 rabbit hide, 4 gold ingot |
| Backing Plate | Skin and skeleton | +1 armour | Free | 12 iron ingot, 4 leather, 4 flint |
| Spare RAM | Cyberdeck and Ex-Disk | +1 RAM | Free | 12 lapis lazuli, 4 gold ingot, 1 comparator |
| Warm Blood | Heart | One more heart | Free | 4 glistering melon slice, 6 gold ingot, 4 apple |
| Wide Lens | Kiroshi Optics | Outlines enemies 5 blocks further away | Free | 1 spyglass, 6 amethyst shard, 6 glass |
| Steady Grip | Hands | 10% less recoil and spread | Free | 8 iron ingot, 4 slime ball, 4 leather |

- Prices in health come straight off, past armour, but never take the last half heart. The Endless Loop switches the Sandevistan off when you can't pay any more. It only starts to cost health after the Sandevistan's normal time (5 to 13 s), which works and costs Humanity as always.
- Gangers sometimes drop a free one (3%), cyberpsychos always drop one with a price, and fixers pay with them now and then.
- What they do is in `cyberware/Augment.java`.

## Quickhacks (0.13.0)

A Cyberdeck runs quickhacks: small chips that you make at the Tech Bench and slot in with the **N** key. Each works on whoever you look at and costs RAM.

| Deck | Slots | RAM | Reach | Power |
|---|---|---|---|---|
| I | 2 | 6 | 14 blocks | 100% |
| II | 3 | 7 | 17 | 125% |
| III | 4 | 8 | 20 | 150% |
| IV | 6 | 10 | 24 | 180% |
| V | 8 | 12 | 28 | 220% |

A new deck comes with Overheat and Short Circuit. An upgraded one keeps what is in it, and so does one that a ripperdoc takes out.

| Quickhack | Group | From deck | RAM | What it does | Price |
|---|---|---|---|---|---|
| Overheat | Combat | I | 3 | Sets someone's implants on fire. Burns for 5 seconds | 8 redstone, 6 copper ingot, 1 blaze powder |
| Short Circuit | Combat | I | 4 | A hard shock that also slows and weakens for a moment. Twice as strong on drones | 10 redstone, 8 copper ingot, 1 lightning rod |
| Cryo Flush | Combat | II | 4 | Freezes someone from the inside. They are very slow and take cold damage for 6 seconds | 10 redstone, 3 gold ingot, 8 snow block |
| Brain Worm | Combat | II | 4 | Eats away at someone for 12 seconds. Slow, but it adds up | 10 redstone, 3 gold ingot, 2 fermented spider eye |
| Feedback Loop | Combat | II | 4 | For 10 seconds, every hit someone lands hurts them too | 2 comparator, 4 gold ingot, 8 cactus |
| Contagion | Combat | III | 5 | Poison that hurts for 5 seconds and jumps to others nearby | 2 comparator, 6 slime ball, 8 spider eye |
| Deadfall | Combat | III | 5 | Lifts someone into the air and slams them down | 2 comparator, 2 phantom membrane, 4 obsidian |
| Leech | Combat | III | 5 | Drains someone for 5 seconds. Half of it heals you | 2 comparator, 1 ghast tear, 1 diamond |
| Synapse Burnout | Combat | III | 6 | Fries someone's brain. The more they are hurt already, the harder it hits | 2 comparator, 3 blaze rod, 2 diamond |
| Chain Lightning | Combat | III | 6 | A shock that jumps on to as many as four others | 3 copper block, 4 lightning rod, 2 diamond |
| Detonate Grenade | Combat | IV | 7 | Something they carry blows up and hurts everyone around them, but never you | 4 tnt, 2 ender eye, 3 diamond |
| Cripple Movement | Control | I | 3 | Locks someone's legs for 8 seconds. They can still attack | 8 redstone, 6 iron ingot, 1 cobweb |
| Weapon Glitch | Control | I | 3 | For 6 seconds nothing they do can hurt anyone | 8 redstone, 6 iron ingot, 4 gunpowder |
| Repulse | Control | I | 3 | Throws someone, and everyone beside them, away from you | 8 redstone, 3 slime ball, 1 piston |
| Sonic Shock | Control | I | 4 | Stuns someone and everyone beside them for 2 seconds | 10 redstone, 2 note block, 4 amethyst shard |
| Reboot Optics | Control | II | 3 | Switches someone's eyes off. They lose you and can't find anyone | 10 redstone, 3 gold ingot, 6 ink sac |
| Magnet Pull | Control | II | 3 | Pulls someone right to you | 8 redstone, 1 iron block, 1 ender pearl |
| Lag Spike | Control | II | 4 | Someone moves at less than half speed and hits half as hard for 8 seconds | 10 redstone, 2 clock, 4 soul sand |
| Soft Target | Control | II | 4 | They and everyone near them take 25% more damage from everything for 10 seconds | 10 redstone, 4 gold ingot, 8 spectral arrow |
| Cyberware Malfunction | Control | III | 5 | Switches off someone's implants for 10 seconds: no big powers, and 25% more damage taken | 3 comparator, 1 ender eye, 1 diamond |
| System Shutdown | Control | IV | 6 | Knocks someone out for 8 seconds. Any hit wakes them, but the first one hits 50% harder | 4 comparator, 2 ender eye, 3 diamond |
| Ping | Covert | I | 2 | Shows you every enemy within 40 blocks through walls, for 15 seconds. Needs no target | 8 redstone, 3 amethyst shard, 1 compass |
| Whistle | Covert | I | 2 | Someone forgets what they were doing and walks to where you stood | 6 redstone, 1 note block, 6 copper ingot |
| Distract Enemies | Covert | I | 3 | Everyone near your target walks off to look at a noise further away | 8 redstone, 3 firework rocket, 6 copper ingot |
| Memory Wipe | Covert | II | 4 | Someone forgets you and won't notice you for 15 seconds, unless you hurt them | 10 redstone, 4 gold ingot, 2 ender pearl |
| Datamine | Covert | II | 3 | Take them down within 15 seconds for twice the experience | 12 lapis lazuli, 4 gold ingot, 2 book |
| Memory Tap | Covert | III | 2 | Take them down within 10 seconds and you get 5 RAM back | 2 comparator, 12 lapis lazuli, 1 diamond |
| Request Backup | Covert | III | 4 | Everyone within 20 blocks runs to your target and forgets you. Good before an explosion | 2 comparator, 1 goat horn, 1 diamond |
| White Flag | Covert | III | 5 | Someone won't attack any player for 12 seconds, whatever you do to them | 2 comparator, 6 golden carrot, 2 diamond |
| Overclock | Ultimate | IV | 3 | For 10 seconds you can hack without enough RAM. Every missing RAM costs half a heart | 6 redstone block, 4 blaze rod, 3 diamond |
| System Collapse | Ultimate | IV | 9 | Ends anyone below 40% health. Anyone else, and any boss, is knocked out | 1 wither skeleton skull, 3 ender eye, 4 diamond |
| Meltdown | Ultimate | IV | 9 | Someone overheats for 4 seconds and then blows up. It goes off early if they fall before that | 8 magma cream, 6 tnt, 4 diamond |
| Cyberpsychosis | Ultimate | V | 8 | Someone attacks their own side for 12 seconds | 1 wither skeleton skull, 2 echo shard, 5 diamond |
| Take Control | Ultimate | V | 9 | Someone fights for you for 20 seconds and stays by your side | 6 ender eye, 3 echo shard, 6 diamond |
| Blackout | Ultimate | V | 10 | Knocks out your target and everyone within 8 blocks for 4 seconds | 1 netherite scrap, 2 echo shard, 5 diamond |
| Blackwall Gateway | Ultimate | V | 12 | Something tears at your target and everyone near them. It costs you two hearts | 1 netherite ingot, 6 echo shard, 1 nether star |

- **Z** hacks. Sneak and Z picks the next one, and holding Left Alt while you scroll goes through all of them.
- Damage grows with the deck's power. Covert ones don't end your Optical Camo.
- Hacked enemies get an outline in the colour of the group, and signs above their head that run out. Everyone nearby sees that.
- Bosses shake off anything that stops them after 40% of the time, and nobody can turn them, make them forget you or end them with a System Collapse. The same shorter time goes for other players, and Self-ICE stops one hack completely.
- No hack ever breaks blocks.
- Gangers sometimes drop a simple one (4%), cyberpsychos always drop a better one, and fixers pay with them now and then. The Blackwall Gateway can only be made.
- The numbers are in `cyberware/Hack.java`, what they do is in `cyberware/Deck.java`.

## Humanity

Starts at 100. Each implant lowers your limit while it is fitted, and the Sandevistan costs some while it runs. It comes back slowly by itself (1 every 20 seconds), and a full night's sleep restores 30.

- **Below 30:** light glitches. **Below 15:** heavy ones. A full set of tier 5 implants leaves you at 40.
- **At 0, cyberpsychosis:** heavy glitches, no Sandevistan, and 1 heart of damage every 3 seconds. Like hunger, it stops at half health on Easy, at half a heart on Normal, and can kill on Hard. It does not heal by itself.
- **Neuroblocker:** 1 amethyst, 1 golden carrot, 2 redstone and a glass bottle. Restores 40 and ends cyberpsychosis. The Tech Bench makes 3 at a time for less.
- Implants survive death. Humanity starts fresh.

## Keys

V scans, J is night vision (N before 0.13.0), Z is the Sandevistan, Berserk or Cyberdeck, N opens the quickhacks, Left Alt and the mouse wheel choose one, B the Mantis Blades, H the Blood Pump, C the Kerenzikov dodge, X Optical Camo, R reloads a gun, K opens the effect settings, Y the parts of the gun in your hand, and U skills and Street Cred. All can be changed under Controls.
For testing, with cheats on: `/cyberware humanity 15` and `/cyberware refresh`.

## Weapons

Made on the Weapons page of the Tech Bench. For comparison, a full bow shot does 6 to 10 damage about once a second, and a diamond sword does 7 damage 1.6 times a second.

| Weapon | Price | Damage | Magazine | Notes |
|---|---|---|---|---|
| Pistol | 10 iron, 6 copper, 4 redstone, 2 flint | 5, headshots 7.5 | 12, reload 1.5 s | 3.3 shots a second. Rounds skip off walls once at flat angles |
| Shotgun | 16 iron, 6 gold, 2 pistons, 8 redstone | 7 pellets of 2.5 | 5, one shell at a time | Falls off past 8 blocks, pushes back up close |
| Smart rifle | 12 iron, 8 gold, 4 diamonds, 8 quartz, 2 eyes of ender, 1 spyglass | 3 per round | 24, reload 2.3 s | 5 shots a second. Rounds steer to the enemy in the brackets, up to 40 blocks away. Animals, villagers and players are only chosen when you point right at them, your own pets never |
| Submachine gun | 14 iron, 8 copper, 10 redstone, 3 gold, 1 piston | 2.2 | 30, reload 2 s | 10 shots a second, falls off early, always hungry for pistol rounds |
| Revolver | 14 iron, 4 gold, 4 copper, 4 flint, 2 leather | 11, headshots 17.6 | 6, reload 2.3 s | Slow and heavy, kicks hard. Heavy rounds |
| Sniper rifle | 18 iron, 6 gold, 5 diamonds, 8 quartz, 1 spyglass, 1 netherite scrap | 20, headshots 40 | 4, reload 2.9 s | One shot every second and a half, goes through one enemy to the next. Useless from the hip. Heavy rounds |
| Katana | 5 diamonds, 8 iron, 2 blaze rods, 4 leather, 1 netherite scrap | 7, 1.8 times a second | none | Takes sword enchantments. Guarding halves damage from the front and sends arrows and bullets back where you look |

- **Rounds** can be crafted anywhere: 8 pistol rounds from gunpowder and copper, 4 shells from gunpowder, paper and an iron nugget, 12 smart rounds from gunpowder, copper, quartz and redstone. The Tech Bench makes them for a little less. Some turn up in dungeon, mine and outpost chests.
- **Controls:** left click shoots (hold it for the rifle), right click aims or guards, R reloads. Doors, chests and villagers still work with a gun in your hand.
- Bullets are real things in the world: a Sandevistan slows them, a katana can turn them, and endermen dodge them like arrows.
- All guns do between 9 and 13 damage a second with reloading, if every round hits.
- Numbers are in `weapon/Gun.java` and `weapon/KatanaItem.java`.

## Skills and Street Cred (stage 14, 0.18.0)

Press **U**. Nothing here is crafted: you get better by playing.

- **Five skills**, up to level 20. Each one grows with the damage you do in its own way, and only against enemies. Every level makes that way of fighting 1% stronger. Vanilla weapons count too
- **Street Cred**, up to 25, comes from beating enemies (a ganger 6, a cyberpsycho 90, a boss of a small place 120, Sable Rook 300) and from jobs (30 for each star). Every level is one point for a perk, and fixers pay better when people know you
- **30 perks**, six for each skill. They open at levels 2, 5, 8, 12, 16 and 20. All of them together cost 35 points and you get 25, so you have to choose. Starting over costs 10 experience levels
- You keep all of it when you die. Creative players don't train

| Skill | Trained by | Perks, from level 2 to 20 |
|---|---|---|
| Body | Fists, axes, shotguns and taking hits | **Thick Skin**: you take 6% less damage; **Second Wind**: beating an enemy gives back a heart, once every 3 seconds; **Hard Knuckles**: fists, implanted arms, axes and maces do 12% more damage; **Buckshot**: shotguns do 15% more damage; **Stubborn**: below a third of your health you take 25% less damage; **Heavyweight**: three extra hearts |
| Reflexes | Swords, katanas, blades and submachine guns | **Light Feet**: you are 6% faster on foot; **Cat Landing**: falling hurts half as much; **Momentum**: beating an enemy with a blade makes you much faster for 5 seconds; **Rhythm**: with submachine guns and smart rifles every sixth hit does double damage; **Sidestep**: every eighth shot or arrow misses you, on average; **Quick Recovery**: all implants are ready again 20% sooner |
| Tech | Making things at the Tech Bench, rockets and fitting implants | **Fast Hands**: The Tech Bench works twice as fast for you; **Scavenger**: every fifth enemy drops something useful on top: metal, redstone, quartz or gunpowder; **Spare Rounds**: rounds you make at the Tech Bench come out half as many again; **Steady Surgeon**: fitting and removing implants doesn't hurt any more; **Lucky Salvage**: one time in five the Tech Bench gives half of the materials back; **Built for Chrome**: your implants strain you less: up to 12 more Humanity |
| Intelligence | Quickhacks, smart rounds and scanning | **Spare Memory**: your Cyberdeck has 2 more RAM; **Fast Bus**: RAM comes back 20% faster; **Salvaged Code**: beating someone while your quickhack works on them gives 2 RAM back; **Long Look**: Kiroshi Optics outline enemies 8 blocks further, and scan again 40% sooner; **Deep Roots**: your quickhacks last 25% longer; **Root Access**: your quickhacks are 20% stronger |
| Cool | Pistols, bows, long shots and headshots | **Soft Steps**: while you sneak, enemies notice you from only half as far; **Steady Breath**: 20% less recoil, and shots stray 20% less; **Headhunter**: headshots do 12% more damage; **Cold Blood**: for 10 seconds after beating an enemy you take 4% less damage, up to five times over; **Finisher**: 20% more damage to enemies below 30% health; **First Strike**: 40% more damage to anyone who isn't after you yet |

Everything is in `cyberware/Skills.java`. For testing with cheats: `/cyberware skills 20 25`.

## Grenades, medicine and street food (stage 15, 0.18.0)

Grenades and medicine are made on the Gear page of the Tech Bench. Right click throws a grenade, and while you sneak it only rolls a few blocks. They bounce, never break blocks and never hurt whoever threw them.

| Thing | Price | Makes | What it does |
|---|---|---|---|
| Frag Grenade | 4 iron ingot, 4 gunpowder, 2 flint | 3 | Up to 16 damage within 4 blocks |
| Flash Grenade | 3 iron ingot, 2 gunpowder, 4 glowstone dust | 3 | Stuns and blinds everyone within 8 blocks for 4 seconds |
| EMP Grenade | 6 copper ingot, 2 gunpowder, 8 redstone, 1 amethyst shard | 3 | Shuts down drones and people with implants for a moment, and burns their circuits |
| Fire Grenade | 3 glass bottle, 6 coal, 2 gunpowder, 1 blaze powder | 3 | Breaks where it lands and burns there for 6 seconds |
| Smoke Grenade | 2 iron ingot, 4 coal, 3 paper, 3 sugar | 3 | Nobody can see you in the cloud from more than 3 blocks away. Lasts 10 seconds |
| Seeker Grenade | 4 iron ingot, 4 gunpowder, 6 redstone, 1 ender pearl | 2 | Flies to the closest enemy by itself. Up to 14 damage |
| First Aid Inhaler | 2 glass bottle, 6 sweet berries, 1 glistering melon slice, 4 iron nugget | 2 | 4 hearts at once |
| Slow Fix | 2 glass bottle, 3 apple, 1 golden carrot, 1 slime ball | 2 | Heals you bit by bit for 10 seconds |
| Health Booster | 3 glass bottle, 1 golden apple, 1 honey bottle | 2 | 4 extra hearts for 3 minutes, or until they are gone |
| RAM Jolt | 3 glass bottle, 8 redstone, 4 lapis lazuli, 1 amethyst shard | 2 | Fills the RAM of your Cyberdeck |
| Sprint Booster | 3 glass bottle, 10 sugar, 4 feather, 4 cocoa beans | 2 | Faster feet and hands for 3 minutes |
| Red Haze | 3 glass bottle, 2 blaze powder, 4 nether wart, 1 fermented spider eye | 2 | 25% more damage for 30 seconds. Costs 15 Humanity |

**Street food** comes from the crafting table, from snack machines and from chests: Noodle Cup (wheat, dried kelp, egg, brown mushroom, paper), Street Burger (bread and cooked beef), Street Skewer (cooked chicken, carrot, stick) and Volt Cola (sugar, sweet berries, iron nuggets, glowstone dust), which also makes you quicker for half a minute.

## Attachments (stage 12, 0.17.0)

Hold a gun and press **Y**. Every gun has up to five places, with one part in each. Fitting and taking off is free, and the screen shows what changes before you choose. A part stays on the gun, everyone can see it, and it does what it says: the scope is a real scope, the pointer has a real beam.

| Part | Place | Price | What it does | Downside |
|---|---|---|---|---|
| Red Dot Sight | Sight | 4 iron ingot, 2 glass pane, 4 redstone | Shots stray 40% less while you aim | No downside |
| Long Scope | Sight | 4 iron ingot, 4 copper ingot, 1 spyglass, 2 amethyst shard | Zooms in 3 times, and rounds stay strong 20% further | You see little of what is around you |
| Silencer | Muzzle | 6 iron ingot, 2 leather, 2 copper ingot | Quiet. Keeps you hidden, and 40% more to someone who isn't after you | 10% less damage |
| Muzzle Brake | Muzzle | 6 iron ingot, 4 flint, 1 gold ingot | 40% less recoil, and shots stray 20% less | No downside |
| Long Barrel | Muzzle | 8 iron ingot, 2 gold ingot, 2 quartz | 10% more damage, and rounds stay strong 40% further | Shots from the hip stray 25% more |
| Big Magazine | Magazine | 6 iron ingot, 4 copper ingot, 1 piston | Holds half as many rounds again | Reloading takes 20% longer |
| Quick Magazine | Magazine | 4 iron ingot, 2 slime ball, 4 redstone | Reloading takes 35% less time | No downside |
| Laser Pointer | Below | 3 iron ingot, 6 redstone, 2 amethyst shard | Shots from the hip stray 45% less | No downside |
| Foregrip | Below | 3 iron ingot, 3 leather, 2 stick | 25% less recoil, and your aim holds longer when you keep shooting | No downside |
| Hot Chamber | Chamber | 6 blaze powder, 2 magma cream, 4 iron ingot, 1 diamond | Every hit sets fire for 4 seconds | 15% less damage |
| Cold Chamber | Chamber | 4 packed ice, 4 amethyst shard, 4 iron ingot, 1 diamond | Every hit slows down for 2.5 seconds | 15% less damage |
| Live Wire | Chamber | 1 lightning rod, 8 copper ingot, 8 redstone, 2 diamond | A spark jumps to one more enemy within 5 blocks | 15% less damage |

Three more chambers can't be made. Each belongs to a boss of a small place: see below. Drones and gangers sometimes drop one of the simpler parts. Numbers are in `weapon/Build.java`.

## People

Numbers are for Normal difficulty. How they behave is in `mob/`, what they drop is in `tools/make_data.py`. Everyone is built from boxes like a Minecraft player, with skins painted in `tools/make_npcs.py`.

**Gangers** come out at night, under the open sky, in groups of 2 to 4 from one of three gangs, each with four people. Never on the first day of a world, and not on mushroom islands. 24 health, 3 armour. Six in ten carry a blade (5 damage: slash, backhand, and a lunge you can step away from). The others carry a gun: short bursts, then they reload. They don't shoot each other. They drop gunpowder, iron nuggets, sometimes emeralds, rounds, gold or a Neuroblocker.

**Security drones** also come at night, alone and rarer. 16 health. They hover above you and fire three bolts of 2.5. Hits up close do half as much again. They drop redstone, copper, iron nuggets and quartz.

**Cyberpsychos** come when you use the contract from a job. No two are the same: one of eight people, a tier from 1 to 4 (195 to 270 health), and random implants that you can see on their body.

| Part | One of |
|---|---|
| Arms | A katana, Mantis Blades (bleeding), Gorilla Arms (heavy knockback) or a Monowire (long reach) |
| Left hand | A pistol, or a Projectile Launcher |
| Big power, below 66% health | Sandevistan (slows everyone nearby, then dashes), Berserk (hits harder, takes less) or Cyberdeck (sets you on fire from afar, and a pulse that switches off your implants) |
| Two extras | Optical Camo, Shock-n-Awe, Subdermal Armor, Second Heart (comes back once), Kerenzikov (steps away from shots), Reinforced Tendons (leaps more often) |

Below 33% it attacks everything that moves. It drops 1 netherite scrap, 1 to 3 diamonds, gold, emeralds, smart rounds, and one of the implants it was wearing.

**Magnus Kiln** takes the place of one cyberpsycho in a thousand: a foundry worker in his own furnace of a frame. 480 health, slow, burning punches, lumps of slag from a distance, and a blast of fire around him. He drops a netherite ingot and a pile of diamonds, and each part of his frame with a chance of 5%. To see him without that luck, use his spawn egg in creative.

**The fixer** (one of four people) comes when you call with a **Burner Phone** (Tech Bench: 4 iron, 2 gold, 8 redstone, 2 amethyst, 1 paper; one call every two minutes), and on some mornings by himself. He stays about ten minutes. Hit him and he is gone.

He has four jobs for you, and you can have three at a time. When one is done, get paid at any fixer. Jobs are only about things you can do: hacking jobs only come if you have a Cyberdeck.

| Job | Difficulty | Pays |
|---|---|---|
| Beat gangers, shoot, use a katana, scan enemies, deliver medicine or rounds | 1 | 4 to 10 emeralds, and rounds, medicine, gold, pearls or quartz |
| Knock down drones, headshots, send shots back, use implanted arms, a Sandevistan, Berserk, hacks or rockets | 2 | 8 to 17 emeralds, an implant of tier 1 or 2, and diamonds or smart rounds |
| Cyberpsycho sighting: comes with the contract | 3 | 12 to 24 emeralds, an implant of tier 2 to 4, diamonds and netherite scrap |

Every three jobs you finish make the pay better, up to nine.

### Sable Rook (0.15.0)

After nine finished jobs every fixer also has a **black contract**. Use it outside at any time and the city's executioner comes: tall, slim, a long black coat, a white mask and four arms. 640 health, and 190 more for every extra player.

- **Four cuts** in a row, the last one with all blades, and a long, narrow **thrust**: step aside
- **The shot**: a thin line follows you, stands still, and then he fires along it. Move when it stops, or stand behind a wall
- **Back flip** with a hand of thrown blades
- **Castling**: he changes places with you
- From two thirds of his health: **the board**. Rows and columns light up, so stand between them. Afterwards he is worn out for a moment and takes 35% more damage
- He calls two drones, and his spare arms turn away almost half of all bullets while he isn't busy

He leaves netherite, a nether star, diamonds, a strong quickhack, and about one time in three his **second pair of arms**: an implant that cuts whoever stands closest to you.

## World

### Buildings (stage 7, 0.15.0)

Neon buildings stand on fairly flat land, about one every 600 blocks: a **noodle bar** (safe, with a fixer), a **street corner** (safe), a **clinic** with a Ripperdoc Chair (2 guards and a drone), a **drone relay** (3 drones, chest on top), a **gang hideout** (5 gangers) and **flats** with a ladder to the roof (3 gangers and a drone). Guards belong to the place: they stay near it, and don't come back once they are gone.

### Small places with a boss (stage 13, 0.17.0)

About one every 600 blocks on fairly flat land. A **Marked Map** from the chest of a noodle bar, a hideout or a flat shows the way to the closest one, and `/locate structure #chromeneon:lairs` does too. The boss belongs there: it follows you for about 26 blocks, and if you run it goes back and heals. Every extra player gives it a quarter more health. It never comes back once it has fallen.

| Place | Boss | How to fight | Always leaves behind |
|---|---|---|---|
| **Scrapyard**: a ring of crushed machines under a crane | **Grist**, 340 health, a digger's arms on a man | His fists send a wave over the ground: jump. A magnet pulls you in. After the wave he is out of breath and takes 35% more | **Wrecker**: 30% more damage and a hard shove, 60% more recoil |
| **Crypt**: servers in the dark | **Vesper**, 230 health, a netrunner | Her drones shield her, so shoot them first. Circles light up under your feet: get out. When you come close she blinks away | **Jammer**: whoever you hit does 40% less damage for 4 seconds |
| **Shrine**: a quiet garden with neon lanterns | **Kessa**, 270 health, a duelist with a Sandevistan | A thin line shows where her draw will go: step aside. When she holds her blade still, don't touch her | **The Still Blade**: a katana with 9 damage, 2 cuts a second, and a guard that stops 65% |
| **Nest**: a half open drone workshop | **The Matron**, 330 health, half machine | A beam turns through the room: jump over it. Bombs land in circles, and she keeps building drones | **Hive Link**: rounds of any gun steer |

Each also drops diamonds, emeralds, gold and netherite scrap, and has a chest with an implant of tier 3 to 5 and gun parts. The bosses are in `mob/Keeper.java` and the four files that use it.

### City blocks

32 blocks, all made from vanilla materials, and all shown in the creative inventory:

| Block | Made from |
|---|---|
| Wet Asphalt, Road Line | gravel and coal (yellow dye for the line) |
| Concrete Panel | smooth stone and an iron nugget |
| Dark Panel | cobbled deepslate and an iron nugget |
| Shop Shutter, Vent, Steel Grate, Pipe, Antenna | iron, smooth stone, copper |
| Warm and Cold City Window | glass panes, a torch and dye. Right click switches the light |
| Snack Machine | iron, glass panes, a chest and redstone. Hold an emerald and right click |
| Neon Tubes in 6 colours | glass panes, glowstone dust and dye. Right click turns them |
| Neon Signs in 6 colours, 12 pictures | the same, and iron nuggets. Right click for the next picture, sneak for the one before |

Asphalt and panels also come as slabs and stairs, panels as walls too, and a stonecutter cuts them.

## Motorbike (stage 11, 0.16.0)

Made on the Gear page of the Tech Bench: 24 iron, 16 copper, 16 redstone, 4 leather, 3 diamonds and a dye for its colour (cyan, magenta, yellow, orange, lime or purple).

- Put it on the ground like a boat, right click to get on, steer with the walking keys. Sneak to get off, hit it a few times to pick it up again
- About 43 km/h on normal ground, 58 on asphalt, concrete and paved roads, 30 on sand, snow and mud. Hold jump to go 40% faster, which costs three times the power
- One charge lasts 3000 blocks. Right click with redstone for 10%, or with a block of redstone for 90%. Empty, it only crawls
- A second player can sit behind you. Dyes repaint it
- It climbs one block, slides on ice, and hurts what it hits at speed

Numbers are in `entity/Bike.java`.

## Speed (0.16.0)

What the mod adds to the time for one picture, measured on a slow computer without a graphics card:

| Scene | Before | Now |
|---|---|---|
| Implant display | 9.3 ms | about 1 ms |
| A hotbar full of the mod's items | 18.6 ms | about 3 ms |
| A gun in your hand | 6.7 ms | 0.4 to 3.7 ms |
| Six Ripperdoc Chairs | 54.6 ms | 4.2 ms |
| Six motorbikes | 57.6 ms | 5.8 ms |
| Buildings with machines | 17.7 ms | 4.4 ms |

How: items in the inventory are drawn as pictures, models have a middle and a far version, and sides that look away from you are left out.

## Settings (stage 8, 0.15.0)

Press K, or open Mods, Chrome & Neon, Config. Three pages:

- **Effects**: reduce flashing, screen effects, effect detail (full, reduced, minimal), damage counter. The game's own "Hide Lightning Flashes" option also turns on reduced flashing
- **Display**: the implant display on or off, its corner, its size (60% to 160%), and whether it shows the keys
- **This world**: how tough enemies are (easy, normal, hard), how many gangers and drones come at night (none, few, normal), and whether cyberpsychosis costs health. These count for everyone in the world. On a server they are in `chromeneon-server.toml`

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
- [x] Blocky, human characters, cyberpsychos with random implants, jobs instead of a shop, 13 more implants, Magnus Kiln, and no more materials of our own (0.11.0)
- [x] Augments, 11 more implants, and a longer Sandevistan (0.12.0)
- [x] 36 quickhacks to make, slot in and swap, decks with 2 to 8 slots, and a new screen for them (0.13.0). An Endless Loop is free for the Sandevistan's normal time
- [x] Sable Rook, the last boss (0.15.0)
- [x] 7. Neon signs, city blocks, and buildings that generate with guards and loot (0.15.0)
- [x] 8. The display can move and change size, settings for each world, and balance (0.15.0). Also fixed: gangers always dropped their rare things. An augment, a quickhack or an emerald is now as rare as it was meant to be
- [x] 9. Downtown: a city the game puts together, with the corporate tower (0.15.0). Taken out of the world again in 0.16.0
- [x] 10. Final check of everything together (0.15.0): every stage's checks in one run, two players, Vulkan, an old world, and an audit for missing textures, names, sounds, recipes and loot
- [x] 11. A motorbike for two, much better frame rates, and no more cities (0.16.0)
- [x] 12. Submachine gun, revolver, sniper rifle, and 15 attachments for every gun (0.17.0). Also fixed: at some distances a round could fly right through someone
- [x] 13. Four small places in the world, each with its own boss, its own trophy and a chest (0.17.0)
- [x] 14. Street Cred, five skills and 30 perks (0.18.0)
- [x] 15. Six grenades, medicine, boosters and street food (0.18.0)
- [ ] 16. Armour and clothes: street, netrunner and corporate
- [ ] 17. More weapons: assault rifle, light machine gun, a charged rifle that shoots through walls, hammer, baton, throwing knives
- [ ] 18. More enemies: netrunners, heavies, snipers, turrets, a walker
- [ ] 19. A home of your own: stash, bed, wardrobe, terminal
- [ ] 20. Cars
- [ ] 21. The Deep Net: a dimension inside the network, with a final boss

Each stage is built, checked, saved here (code and finished jar), and tested in game before the next one starts.
Numbers here are starting points and will change after play testing.
