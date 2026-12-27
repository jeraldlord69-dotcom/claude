"""The words for attributes, skills and perks. What they do is in cyberware/Perks.java and Trait.java, so the numbers here have to match. The names are those of Cyberpunk 2077, the explanations are ours."""
TRAITS = {"body": ("Body", "+0.4 health a point"), "reflexes": ("Reflexes", "+0.5% critical chance a point"), "tech": ("Technical Ability", "+0.2 armour a point"), "intelligence": ("Intelligence", "+1 RAM every 4 points"), "cool": ("Cool", "+1.25% critical damage a point")}
SKILLS = {
    "headhunter": ("Headhunter", "Headshots, pistols, revolvers, sniper rifles, thrown blades and unseen kills", {5: "Enemies notice you from 10% closer", 10: "Headshots do 10% more damage", 20: "Shots stray 30% less while you sneak", 25: "Enemies notice you from another 10% closer", 30: "Headshots do another 15% more damage",
        40: "Optical Camo lasts 20% longer", 45: "Thrown knives are back 30% sooner", 50: "You sneak 30% faster", 55: "What helps you while unseen goes on for 3 seconds after they notice you", 60: "Unseen kills recharge Optical Camo by 15%"}),
    "netrunner": ("Netrunner", "Quickhacks, smart rounds and scanning", {5: "RAM comes back 5% faster", 10: "1 more RAM", 20: "Smart weapons lock on 20% further away", 25: "RAM comes back another 5% faster", 30: "1 more RAM", 40: "Quickhacks on drones cost 1 RAM less",
        45: "Control quickhacks last 15% longer, Combat quickhacks do 5% more damage", 50: "Overclock lasts 50% longer", 55: "Quickhacks in Overclock cost 10% less health", 60: "Your quickhacks reach twice as far in Overclock"}),
    "shinobi": ("Shinobi", "Blades, submachine guns and dashing", {5: "You are 5% faster", 10: "Dashing costs 5% less stamina", 20: "Shots stray 15% less just after a dash", 25: "Shots stray another 15% less just after a dash", 30: "Dashing costs another 10% less stamina",
        40: "5% more shots miss you while you move fast", 45: "Quick cuts that aren't fully charged do 25% more damage", 50: "You reload 20% faster just after a dash or a slide", 55: "Being out of stamina doesn't matter in mid-air or in slowed time", 60: "40% more critical chance while your Sandevistan runs"}),
    "solo": ("Solo", "Fists, axes, hammers, shotguns and getting hit", {5: "You break blocks 10% faster", 10: "1 more heart", 20: "Fists and implanted fists are 20% faster and do 20% more damage", 25: "You break blocks another 15% faster", 30: "One and a half more hearts", 40: "10% more critical chance within 5 blocks",
        45: "Full blows and gun butts do 25% more damage", 50: "Finishers heal 5 more", 55: "Adrenaline runs out half as fast", 60: "During Berserk, blunt hits do 30% more damage and cost no stamina"}),
    "engineer": ("Engineer", "Making things, grenades, rockets, bows and fitting implants", {5: "1.5 more armour", 10: "Room for 5 more strain", 20: "Grenades do 10% more damage and reach 10% further", 25: "2.5 more armour", 30: "Room for 10 more strain", 40: "Your grenades stun and blind 25% longer",
        45: "Medicine heals 15% more", 50: "Implants are 10% stronger", 55: "Bolts do 10% more damage", 60: "Fury starts with an electric blast around you"}),
}
P = {}
def perks(text):
    for line in text.strip().split("\n"):
        name, *about = [part.strip() for part in line.split("|")]; key, _, title = name.partition("="); P[key.strip()] = (title.strip() or key.strip().replace("_", " ").title(), about)
perks("""
painkiller|You heal slowly while you fight
dorph_head=Dorph-Head|After medicine or a Blood Pump, every hit is mitigated for 2 seconds
comeback_kid|Painkiller heals 1% faster for every 1% of your health that is gone
speed_junkie|Painkiller heals 60% faster while you sprint
army_of_one=Army of One|Painkiller heals 10% faster for every enemy within 8 blocks
fury_road|Your motorbike hits 50% harder, and falls and crashes on something you ride hurt half as much
die_die_die=Die! Die! Die!|Shotguns kick 15% less when your stamina is low|Shotguns shoot faster the less stamina you have, up to 25%
like_a_feather|You are 10% faster with a shotgun in your hands
dont_stop_me_now=Don't Stop Me Now|With a shotgun and low stamina, 15% more hits are mitigated, and a little better
bullet_ballet|Shotguns spread 25% less while you move
wrecking_ball|Blunt attacks cost 15% less stamina|Sprint into enemies with fists, an axe or a hammer to knock them aside
breakthrough|A full blow with something blunt takes 40% of the enemy's armour away for 7 seconds
kinetic_absorption|Blocking a blow gives 10 stamina, and blunt hits do 30% more damage for 5 seconds
fly_swatter|Shots that get past your raised shield do 40% less damage
clapback|Your first blunt hit after a block knocks the enemy down. Once every 10 seconds
spontaneous_obliteration|Shotguns kick another 15% less when your stamina is low|Shotguns do 10% more damage within 6 blocks|Shotguns can obliterate an enemy at once. More likely the more hurt they are, up to 20%
skullcracker|Hitting with your gun does more damage the less stamina you have, up to 200%
rush_of_blood|You reload 20% faster for 8 seconds after tearing an enemy apart
dread|Shotgun hits take 15% of the armour away. Tearing someone apart does it to everyone near
close_quarters_carnage=Close-Quarters Carnage|10% more chance to obliterate within 4 blocks
adrenaline_rush|7 more health|Painkiller heals 20% faster|Medicine and the Blood Pump also give Adrenaline: golden hearts worth 30% of your health, up to 50%, that slowly run out
unstoppable_force|With Adrenaline nothing slows, blinds or pushes you
juggernaut|With Adrenaline you are 20% faster and do 10% more damage
calm_mind|Adrenaline starts to run out 3 seconds later
bloodlust|With Adrenaline, tearing an enemy apart gives 4 more of it
quake|Blunt attacks cost another 15% less stamina|Blunt attacks are 20% faster|Press the quick melee key with something blunt to slam the ground, also from mid-air. Once every 10 seconds
epicenter|Quake from mid-air is stronger and wider the further you fell
aftershock|Quake gives 30 stamina for every enemy it hits
ripple_effect|Quake heals 15% of your health for every enemy it hits
rip_and_tear|A shotgun hit doubles your next blow, and a blow doubles your next shotgun shot
onslaught|Killing with a shotgun puts a fifth of its rounds back
pain_to_gain|With Adrenaline, every kill recharges the Blood Pump by 20%
savage_sling=Finisher: Savage Sling|Finish weak enemies with fists, axes or hammers. Heals 20%. Sneak to throw them at the others

slippery|10% of all shots miss you while you move fast, and 20% while you dash
multitasker|Shots no longer stray more while you sprint
muscle_memory|You reload 15% faster while you sprint
power_slide|Sneak while you sprint to slide
parkour=Parkour!|You run up whole blocks without jumping
stunt_jock|Leaving something fast: no fall damage, and your shots hardly stray for 3 seconds
ready_rested_reloaded=Ready, Rested, Reloaded|Submachine guns and smart rifles cost 10% less stamina|They reload 30% faster above half of your stamina
tunnel_vision|Submachine guns and smart rifles stray 20% less
spice_of_life|Guns are ready sooner after you take them out, and stray 30% less for 2 seconds
mind_over_matter|Submachine guns and smart rifles kick 25% less while you aim
dash|Dashing costs 20% less stamina|Press the dash key to dash in any direction, without an implant
steady_grip|Shots stray half as much just after a dash
cant_touch_this=Can't Touch This|Every hit during a dash is mitigated
mean_streak|A kill just after a dash gives 40 stamina
mad_dash|You dash up to twice as far towards an enemy
lead_and_steel|Blades cost 15% less stamina|A guarding katana also stops what comes from the sides
seeing_double|Your first cut after a block does 50% more damage and stuns
bullet_deflect|Bullets you send back fly to whoever you look at and hit 50% harder. Needs a third of your stamina
bullet_time|In slowed time, bullets you send back are always critical and cost no stamina
flash_and_thunderclap|A full cut at someone out of reach takes you there. Full cuts after a dash do 50% more damage, and 25% in mid-air
sharpshooter|Submachine guns and smart rifles stray 15% less while you aim|They kick 15% less|Every hit with them makes stamina come back 7% faster, up to 7 times
spray_and_pray|From the hip they cost 10% less stamina and stray 15% less
shoot_to_chill|They cost 7% less stamina for every hit of Sharpshooter
practice_makes_perfect|7% more critical chance and damage for every hit of Sharpshooter
gundancer|You are 15% faster while you aim
air_kerenzikov|The Kerenzikov slows time 50% longer in mid-air
air_dash|Dashing costs another 20% less stamina|You dash 20% further|You can dash in mid-air
aerodynamic|In mid-air 15% of hits are mitigated, and mitigated hits lose much more
aerial_acrobat|You steer better in mid-air
bladerunner=Finisher: Bladerunner|Blades cost another 15% less stamina|Blades are 20% faster|Finish weak enemies with the quick melee key. Heals 25%
flash_of_steel|A finisher makes you 25% faster, on foot and with blades, for 6 seconds
opportunist|Enemies with something bad on them can be finished sooner
going_the_distance|Finishers reach twice as far
salt_in_the_wound|Every seventh hit in a row on one enemy also does the damage of the six before
submachine_fun|Submachine guns are loaded when you take them out, and shoot 22% faster for 4 seconds
tailwind|Dashing and jumping in mid-air gives 25 stamina
slaughterhouse|Blades make enemies bleed, and tearing one apart gives 25 stamina

glutton_for_war|Every kill recharges the Blood Pump by 5%, and sometimes brings back the last grenade or medicine you used
first_aid|You can take medicine again 15% sooner
transfusion|The last one of a stack of medicine heals 30% more
gearhead|33% less damage to your motorbike, and 25% more damage when you shoot while riding
health_freak|Medicine recharges 8% faster, and 8% of your grenades stay in your hand|You can take two doses in a row, and they recharge much faster when nobody fights you
borrowed_time|A kill below a quarter of your health makes medicine and the Blood Pump ready at once
coming_in_hot|Half of the time, your last grenade stays in your hand
field_medic|Medicine takes 15% less time
demolitions_surplus|The Tech Bench makes one more grenade every time
all_things_cyber|Implants are 10% stronger|Skin and skeleton implants strain you 20% less
renaissance_punk|Room for 4 more strain for every attribute at 9 or more
chrome_constitution|5% less damage while all skin and skeleton slots are filled
lucky_day|Every fourth enemy drops something useful on top
driver_update|Implants are ready 8% sooner
chipware_connoisseur|You get a quarter of the materials back for every implant and augment you make
pyromania|Medicine recharges another 8% faster, and 8% more grenades stay in your hand|Grenades reach 10% further|Every enemy you hit with an explosion: 5% faster and 10% stronger explosions for 12 seconds, up to 5 times
burn_this_city|At 5 levels of Pyromania you get a frag grenade
heat_shield|10% of hits are mitigated for every level of Pyromania
friendlier_fire|All explosions do half as much damage to you
flash_sale|Half of your flash and smoke grenades stay in your hand
license_to_chrome|Implants are another 10% stronger|4 more armour, and one more slot in your skeleton|Skeleton implants are another 20% stronger
ambidextrous|One more slot in your hands
cyborg|Implants are ready 15% sooner when every part of your body has one
built_different|Skin implants are 20% stronger
extended_warranty|Implants keep going 15% longer
doomlauncher|The Projectile Launcher holds two rockets and reloads 20% faster
bolt|You draw bows and load crossbows 20% faster|Fully drawn shots do 15% more damage|Let go right after a bow is fully drawn for a Bolt: 30% more damage
internal_clock|Twice as much time for a Bolt
lightning_storm|You draw 10% faster after every Bolt, up to 3 times
shock_value|Bolts go straight through armour
in_charge|Fully drawn shots that miss the moment fly 20% faster and do 10% more damage
ticking_time_bomb|3 seconds after you use your operating system, an electric blast goes off around you. You take half the damage until then
edgerunner|Go up to 50 below what your body can take. Every point costs 0.5% health, and kills can throw you into a Fury: more damage and many critical hits for 12 seconds
chain_lightning|Bolts jump to three more enemies

eye_in_the_sky|Control and Covert quickhacks cost 1 RAM less and last 50% longer on enemies you pinged or scanned
forcekill_cypher|Every fourth enemy you kill while hacked drops something useful
warning=Warning: Explosion Hazard|Quickhacks that explode do 40% more damage, and 80% more if another quickhack is on the enemy
optimization|RAM comes back 35% faster
proximate_propagation|The closer the enemy, the cheaper your quickhack, up to 35%
encryption|30% of the time nobody notices where a quickhack came from
subordination|Control quickhacks last twice as long on enemies at full health
carhacker|Drones explode when you destroy them while hacked
hack_queue|1 more RAM|You can queue 2 quickhacks on one enemy. The second goes through 30% faster
data_recycler|You get 80% of the RAM back for queued quickhacks if the enemy dies first
feedback_loop|RAM comes back 25% faster for every quickhack that is waiting
counter_a_hack=Counter-A-Hack|When someone jams your implants you get 3 RAM and they get a shock
copy_paste=Copy-Paste|The same quickhack again within 8 seconds costs 1 RAM less
embedded_exploit|RAM comes back 10% faster|Quickhacks are 60% stronger on enemies that already have one
shadowrunner|After an unseen kill, everyone further than 7 blocks away loses you
icepick|Combat quickhacks cost 1 RAM less on enemies that already have one
siphon|Every hit with a Monowire gives half a RAM, or a whole one if the enemy is hacked
system_overwhelm|Quickhacks are 7% stronger for everything bad that is already on the enemy
speculation|Killing a hacked enemy gives a quarter of the RAM back
acquisition_specialist|Smart weapons lock on in a 15% wider circle|They lock on 20% further away
precision_subroutines|Smart rifles stray 2% less for every RAM you can have
no_escape|Smart rounds turn 50% sharper
recirculation|A kill with a smart rifle gives 2 RAM, and half of what is on the enemy
queue_acceleration|1 more RAM|Quickhacks on drones cost 1 RAM less|One more place in the queue, and queued quickhacks go through faster
queue_prioritization|The first quickhack goes through 50% faster when others wait behind it
live_wire=Finisher: Live Wire|Finish weak enemies with a Monowire. Heals 15% and gives 5 RAM
queue_hack_root=Queue HACK_ROOT|The first queued quickhack of another kind costs 1 RAM less
overclock|RAM comes back another 10% faster|Quickhacks are 10% stronger|Overclock joins your quickhacks, free and without a slot: 14 seconds in which missing RAM is paid in health. Again after 30 seconds
sublimation|Quickhacks in Overclock cost half the health
race_against_mind|In Overclock, quickhacks are stronger the less health you have, up to 50%
power_surge|Starting Overclock heals as much as you have RAM
blood_daemon|In Overclock, killing a hacked enemy heals 2 hearts for every quickhack still waiting
target_lock_transfer|Smart weapons lock on in another 15% wider circle|Smart headshots do 10% more damage|They lock on another 15% further away
terminal_velocity|Every kill with a smart rifle: 5% faster and 5% more smart damage for 10 seconds, up to 3 times
targeting_prism|Smart weapons take turns between two enemies
queue_mastery|One more place in the queue. The last one costs half the RAM and is 15% stronger
spillover|In Overclock, half of your quickhacks also work on someone near
smart_synergy|In Overclock, smart rounds do 25% more damage to hacked enemies

road_warrior|25% more damage while what you ride is in the air or drifts
feline_footwork|You sneak 15% faster, and 15% of hits are mitigated while you sneak
small_target|Another 20% of hits are mitigated while you sneak and stand still
blind_spot|Enemies notice you from 35% closer while you sneak
unexposed|Another 20% of hits are mitigated while you sneak and aim
killer_instinct|25% more damage to enemies who don't know you are there, with knives, axes, bows and silenced guns
quick_getaway|An unseen kill makes you 10% faster for 30 seconds, twice over
gag_order|Your first hit on someone who hasn't seen you leaves them helpless for a second
focus|Pistols, revolvers and sniper rifles do 10% more damage to the head|Aim one of them with full stamina: for 2.5 seconds shots cost no stamina and stray half as much. Then 40 stamina is gone
rinse_and_reload|A kill in the head makes you reload 10% faster for 10 seconds, twice over
no_sweat|Every kill in Focus halves the stamina it takes at the end
pull=Pull!|Shots in Focus go exactly where you aim
head_to_head|A kill in the head starts Focus over
deep_breath|Focus also slows time around you by 25%
scorpion_sting|Thrown knives are back in your hand 15% sooner|Thrown blades poison for 5 seconds
neurotoxin|Poisoned enemies also bleed and can't run
parasite|Critical hits and headshots with thrown blades heal one and a half hearts
accelerated_toxin_absorption|Poison works twice as fast below half of the enemy's health
corrosion|Poison also works on drones and the undead
deadeye|Pistols, revolvers and sniper rifles do another 10% more damage to the head|They cost 25% less stamina|Aiming above 85% of your stamina: shots hardly stray and do 10% more damage
high_noon|A kill in the head makes you reload 35% faster for 5 seconds
california_reaper|A kill in the head gives 30 stamina
long_shot|With Deadeye, distance doesn't weaken your shots
quick_draw|Guns are ready twice as fast after you take them out, and that gives 30 stamina in a fight
ninjutsu|You sneak another 15% faster|Another 15% of hits are mitigated while you sneak|You can run while you sneak
creeping_death|An unseen kill while you sneak heals 15%, gives 15 stamina, and makes you 10% faster for 6 seconds
vanishing_act|Optical Camo lasts 30% longer, and your first strike from it doesn't give you away while you sneak
shinobi_sprint|Dashing while you sneak costs 75% less stamina
serpentine|Another 30% of hits are mitigated while you sneak and move
juggler|Thrown knives are back another 15% sooner|Thrown blades do 20% more damage to the head|A headshot kill, or a kill by poison, brings your knife back at once
pay_it_forward|Pick up a knife that hit someone: your next blow does three times the damage
sleight_of_hand|Every hit with a thrown blade adds 20% critical damage to the next ones, up to 5 times
act_of_mercy=Finisher: Act of Mercy|Finish weak enemies from up to 14 blocks away with a knife in your hand. Heals 25%
pounce|After an Act of Mercy your knife is ready, you get 30 stamina, and your next blow does three times the damage
nerves_of_tungsten_steel=Nerves of Tungsten-Steel|Pistols, revolvers and sniper rifles do more damage the further the shot, up to 25%
run_n_gun=Run 'n' Gun|Focus and Deadeye also work from the hip
style_over_substance|Attacks on someone who hasn't seen you are always critical while you sneak or dash
""".replace("\n\n", "\n"))
LANG = {}
for key, (title, about) in TRAITS.items(): LANG[f"trait.chromeneon.{key}"] = title; LANG[f"trait.chromeneon.{key}.about"] = about
for key, (title, about, ranks) in SKILLS.items():
    LANG[f"skill.chromeneon.{key}"] = title; LANG[f"skill.chromeneon.{key}.about"] = about; assert sorted(ranks) == [5, 10, 20, 25, 30, 40, 45, 50, 55, 60], key
    for rank, text in ranks.items(): LANG[f"skill.chromeneon.{key}.{rank}"] = text
for key, (title, about) in P.items():
    LANG[f"perk.chromeneon.{key}"] = title
    if len(about) == 1: LANG[f"perk.chromeneon.{key}.about"] = about[0]
    else:
        for i, text in enumerate(about): LANG[f"perk.chromeneon.{key}.{i + 1}"] = text
LANG.update({
    "skill.chromeneon.point": "1 perk point", "key.chromeneon.skills": "Attributes, perks and skills", "key.chromeneon.strike": "Quick melee and finishers", "gui.chromeneon.skills.title": "Character", "gui.chromeneon.skills.traits": "Attributes", "gui.chromeneon.skills.progress": "Skills",
    "gui.chromeneon.skills.trait_points": "Attribute points", "gui.chromeneon.skills.perk_points": "Perk points", "gui.chromeneon.skills.level": "Level", "gui.chromeneon.skills.cred": "Street Cred", "gui.chromeneon.skills.top": "The highest level", "gui.chromeneon.skills.to_next": "%s of %s to the next level",
    "gui.chromeneon.skills.how": "Win fights, finish jobs, make things and reach goals to level up", "gui.chromeneon.skills.spent": "Perks: %s", "gui.chromeneon.skills.most": "Full", "gui.chromeneon.skills.reset": "Place all points anew (once)", "gui.chromeneon.skills.clear": "Take all back", "gui.chromeneon.skills.sure": "Click again to be sure",
    "gui.chromeneon.skills.hint": "Click a perk to learn it. Right click takes it back, free and at any time", "gui.chromeneon.skills.at": "%s %s", "gui.chromeneon.skills.yours": "You have this", "gui.chromeneon.skills.not_yet": "Not reached yet", "gui.chromeneon.skills.have": "Learned. Right click takes it back",
    "gui.chromeneon.skills.held": "Learned. Another perk needs it", "gui.chromeneon.skills.needs": "Needs %s %s", "gui.chromeneon.skills.first": "First complete: %s", "gui.chromeneon.skills.learn": "Click to learn it for 1 point", "gui.chromeneon.skills.more": "Click for the next level, 1 point", "gui.chromeneon.skills.poor": "You need a perk point. Every level gives one",
    "hud.chromeneon.skill": "%s is now rank %s: %s", "hud.chromeneon.level": "Level %s. New points to spend (%s)", "hud.chromeneon.level_up": "Level %s", "hud.chromeneon.level_points": "Attribute points: %s   Perk points: %s   Press %s", "hud.chromeneon.cred": "Street Cred %s", "hud.chromeneon.finish": "Finish",
    "hud.chromeneon.hack.busy": "Another quickhack is still on its way in", "hud.chromeneon.hack.rest": "%s isn't ready again yet", "commands.chromeneon.skills": "You are level %s now, with all skills at rank %s. All points are back",
    "subtitles.chromeneon.skill": "Skill improves", "subtitles.chromeneon.cred": "New level", "subtitles.chromeneon.perk": "Perk learned", "subtitles.chromeneon.finisher": "Enemy finished", "subtitles.chromeneon.obliterate": "Enemy torn apart", "subtitles.chromeneon.bash": "Gun butt hits", "subtitles.chromeneon.slide": "Someone slides",
    "subtitles.chromeneon.bolt": "Bolt leaves the bow", "subtitles.chromeneon.knife.throw": "Knife flies", "subtitles.chromeneon.knife.stick": "Knife sticks",
})
