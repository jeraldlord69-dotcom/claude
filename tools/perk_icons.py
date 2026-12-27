"""One small line picture for every perk, on a grid of 16 by 16: something it is about, and a little sign in the corner for what it does to it.
They go on the interface sheet (make_ui.py) as PERK_..."""
import math
from hack_icons import circle, box, turn, rays, bolt, eye, head, man, ICONS as HACKS
arc = lambda x, y, r, a, b: (lambda c: c.arc(x, y, r, math.radians(a), math.radians(b)))
poly = lambda x, y, r, n, off=0: tuple(turn(x, y, r, off + 360 * i / n) for i in range(n + 1))
gear = lambda x, y, r, n=8: [circle(x, y, r * .62), *rays(x, y, r * .72, r, n)]
drop = lambda x, y, k=1: ((x, y - 5 * k), (x - 2.6 * k, y - .8 * k, x - 3.4 * k, y + .4 * k, x - 3.4 * k, y + 1.6 * k), (x - 3.4 * k, y + 3.6 * k, x - 1.8 * k, y + 5 * k, x, y + 5 * k), (x + 1.8 * k, y + 5 * k, x + 3.4 * k, y + 3.6 * k, x + 3.4 * k, y + 1.6 * k), (x + 3.4 * k, y + .4 * k, x + 2.6 * k, y - .8 * k, x, y - 5 * k))
heart = ((8, 13.6), (1, 8.8, 1.6, 3, 5, 3), (6.6, 3, 7.6, 4, 8, 5.2), (8.4, 4, 9.4, 3, 11, 3), (14.4, 3, 15, 8.8, 8, 13.6))
shield = ((8, 1.6), (13.4, 3.5), (13.4, 8), (13.2, 11.3, 10.6, 13.4, 8, 14.4), (5.4, 13.4, 2.8, 11.3, 2.6, 8), (2.6, 3.5), (8, 1.6))
skull = [((3.4, 9.6), (2, 4.4, 5, 1.8, 8, 1.8), (11, 1.8, 14, 4.4, 12.6, 9.6), (10.9, 10.8), (10.9, 13.6), (5.1, 13.6), (5.1, 10.8), (3.4, 9.6)), circle(5.9, 7.4, 1.3), circle(10.1, 7.4, 1.3), ((7, 13.4), (7, 11.8)), ((9, 13.4), (9, 11.8))]
hexa = lambda x, y, r: poly(x, y, r, 6, 30)
# Things: strokes, then dots
BASE = {
    "fist": ([((4, 13.8), (4, 10.6), (2.6, 9.2), (2.6, 5.4), (4, 4.2), (12.4, 4.2), (13.4, 5.4), (13.4, 9), (12, 10.8), (12, 13.8)), ((5.6, 4.4), (5.6, 7.6)), ((8.2, 4.4), (8.2, 7.6)), ((10.8, 4.4), (10.8, 7.6)), ((2.8, 8), (8.6, 8), (8.6, 9.8), (6, 9.8))], []),
    "axe": ([((4, 14.4), (10.4, 3)), ((8.4, 1.8), (12.6, 4.2)), ((12, 3.8), (15, 4.6, 15, 8.4, 12.2, 10.4), (11.2, 8.2, 10, 6.6, 9.4, 6.2))], []),
    "hammer": ([((3.4, 14), (9, 6.4)), ((6.2, 4.4), (9.8, 1.6), (14, 7), (10.4, 9.8), (6.2, 4.4))], []),
    "shotgun": ([((1.2, 7), (12, 3.2)), ((1.8, 8.8), (8.4, 6.4)), ((12, 3.2), (14.8, 6.2), (14.2, 9.2), (11.2, 6.6), (8.4, 6.4)), ((3.8, 8.2), (4.3, 9.6), (7.6, 8.4), (7.1, 7))], []),
    "smg": ([((1.4, 5), (12.6, 5), (12.6, 7.4), (1.4, 7.4), (1.4, 5)), ((5, 7.4), (4.4, 13.4), (6.8, 13.4), (7.4, 7.4)), ((9.8, 7.4), (10.8, 11.4), (12.6, 11.4), (11.8, 7.4)), ((12.6, 5.6), (15, 5.6), (15, 9))], []),
    "pistol": ([((1.6, 4), (13.4, 4), (13.4, 7.2), (11.6, 7.2), (13, 13), (9.8, 13), (8.4, 7.2), (1.6, 7.2), (1.6, 4)), ((8.6, 9.6), (6.2, 9.6), (5.8, 7.2))], []),
    "scope": ([circle(8, 8, 5.2), ((8, .8), (8, 5.6)), ((8, 10.4), (8, 15.2)), ((.8, 8), (5.6, 8)), ((10.4, 8), (15.2, 8))], [(8, 8, .8)]),
    "smart": ([((1.4, 11), (5.4, 11), (6.6, 4.6, 10.4, 4.4, 12.4, 5.2)), ((1.4, 13.4), (6.6, 13.4), (8, 8.6, 11, 7.4, 13.4, 8)), circle(13, 4.2, 1.7)], [(13, 4.2, .6)]),
    "blade": ([((2, 14), (4.2, 11.8)), ((3, 9.8), (6.2, 13)), ((4.4, 10.6), (13.6, 1.6), (12.8, 4.8), (5.6, 11.8))], []),
    "knife": ([((1.8, 14.2), (5.8, 10.2)), ((4.4, 9), (7, 11.6)), ((6, 9.8), (11.4, 3, 13, 2.4, 14.2, 1.8), (13.8, 4.6, 11.6, 7, 6.8, 10.4))], []),
    "heart": ([heart], []), "pulse": ([heart, ((2.6, 8), (5.6, 8), (6.8, 5.8), (8.6, 10.2), (9.8, 8), (13.2, 8))], []),
    "inject": ([((1.8, 14.2), (4.2, 11.8)), ((3.4, 9.4), (6.6, 12.6)), ((4.4, 10.4), (10, 4.8), (11.2, 6), (5.6, 11.6)), ((9.2, 4), (12, 6.8)), ((10.6, 5.4), (13.4, 2.6)), ((12, 1.2), (14.8, 4))], []),
    "grenade": ([circle(7.2, 9.8, 4.6), ((5.6, 5.4), (5.6, 3.4), (8.8, 3.4), (8.8, 5.4)), ((8.8, 3.8), (11.4, 3.8), (12.6, 6.4))], [(7.2, 9.8, 1)]),
    "flame": HACKS["overheat"], "bolt": ([bolt], []), "skull": (skull, []), "shield": ([shield], []), "eye": ([eye, circle(8, 8, 2.4)], [(8, 8, .8)]), "drop": ([drop(8, 8, 1.2)], []),
    "chip": ([box(4, 4, 8, 8), box(6.4, 6.4, 3.2, 3.2), *[((x, 1.6), (x, 4)) for x in (6, 10)], *[((x, 12), (x, 14.4)) for x in (6, 10)], *[((1.6, y), (4, y)) for y in (6, 10)], *[((12, y), (14.4, y)) for y in (6, 10)]], []),
    "ram": ([box(1.6, 4.6, 12.8, 5.2), *[((x, 6.2), (x, 8.2)) for x in (4, 6.7, 9.3, 12)], *[((x, 9.8), (x, 12)) for x in (3, 5.5, 8, 10.5, 13)]], []),
    "queue": ([box(1.8, 2.2, 12.4, 3), box(1.8, 6.5, 9.4, 3), box(1.8, 10.8, 6.4, 3)], []), "net": ([circle(8, 8, 1.6), *[c for a in (30, 150, 270) for c in ((turn(8, 8, 1.8, a), turn(8, 8, 4.6, a)), circle(*turn(8, 8, 6, a), 1.4))]], []),
    "man": (man(8, 3.4, 1.55), []), "crouch": ([circle(6, 4.2, 1.7), ((6.6, 6.2), (10, 8), (9.2, 11), (5.4, 10.4), (4.8, 14)), ((10, 8), (13, 9.6)), ((9.2, 11), (11.6, 14))], []),
    "runner": ([circle(10.2, 2.9, 1.6), ((8.8, 5.2), (6.8, 9), (9.6, 10.8), (8.6, 14.4)), ((6.8, 9), (4.8, 11.6), (2, 11.6)), ((8.6, 5.6), (5.2, 5.2), (3.6, 7.4)), ((9, 6), (11, 8.4), (13.4, 7.6))], []),
    "dash": ([((7.6, 3.4), (13, 8), (7.6, 12.6)), ((3.8, 5.2), (7.2, 8), (3.8, 10.8)), ((1, 6.6), (2.6, 8), (1, 9.4))], []), "wing": ([((2, 12.6), (3.4, 6, 8, 3, 14.2, 2.4), (13.4, 6, 11, 7.4, 9.4, 7.8), (9.6, 9.6, 8, 10.4, 6.6, 10.6), (6, 12, 4, 12.6, 2, 12.6))], []),
    "boot": ([((5, 1.8), (5, 9), (3.4, 10.4), (3.4, 13.4), (13.6, 13.4), (13.6, 11.4), (9.8, 9.8), (9.8, 1.8), (5, 1.8)), ((5, 4.4), (9.8, 4.4))], []), "stairs": ([((1.6, 13.6), (5, 13.6), (5, 10), (8.4, 10), (8.4, 6.4), (11.8, 6.4), (11.8, 2.8), (14.6, 2.8))], []),
    "wheel": ([circle(8, 8, 6), circle(8, 8, 2), *rays(8, 8, 2, 6, 6)], []), "bike": ([circle(3.8, 11, 2.7), circle(12.2, 11, 2.7), ((3.8, 11), (6.2, 6.8), (10.4, 6.8), (12.2, 11)), ((9.4, 3.8), (11, 3.8), (12.2, 11)), ((5, 6), (7.6, 6))], []),
    "clock": ([circle(8, 8, 6), ((8, 4.2), (8, 8), (10.8, 9.6))], []), "hand": ([((4.2, 9.6), (4.2, 5)), ((6.6, 8), (6.6, 2.6)), ((9, 8), (9, 2.2)), ((11.4, 8.4), (11.4, 3.6)), ((4.2, 9.4), (4.2, 12.6, 5.4, 14.4, 8, 14.4), (10.8, 14.4, 11.6, 12.8, 13.8, 8.4))], []),
    "body": ([circle(8, 3, 1.8), ((3.6, 6.4), (12.4, 6.4), (11, 10.4), (10.4, 14.4), (5.6, 14.4), (5, 10.4), (3.6, 6.4)), ((8, 7.6), (8, 13))], []), "bone": ([((5.4, 10.6), (10.6, 5.4)), arc(4, 10.2, 1.9, 60, 330), arc(5.8, 12, 1.9, -60, 210), arc(12, 5.8, 1.9, -120, 150), arc(10.2, 4, 1.9, 120, 390)], []),
    "gear": (gear(8, 8, 6.4), []), "burst": ([poly(8, 8, 2.4, 5, -90), *rays(8, 8, 4, 6.8, 8)], []), "wave": ([arc(8, 13, 3, 180, 360), arc(8, 13, 6, 195, 345), arc(8, 13, 9, 205, 335), ((1.4, 14.4), (14.6, 14.4))], []),
    "bow": ([((4, 1.8), (12.6, 3, 12.6, 13, 4, 14.2)), ((4, 1.8), (4, 14.2)), ((1.4, 8), (14.4, 8)), ((12.4, 6), (14.6, 8), (12.4, 10))], []), "bandit": ([head, ((3, 6.8), (13, 6.8), (13, 9), (3, 9), (3, 6.8))], []), "mind": (HACKS["synapse_burnout"][0][:1], []),
    "magazine": ([((4.6, 2), (10, 2), (12, 13.8), (6.6, 13.8), (4.6, 2)), ((5.4, 5), (10.4, 5)), ((5.9, 8), (10.9, 8)), ((6.4, 11), (11.4, 11))], []), "rocket": ([((14, 2), (9.4, 2.4, 6.4, 4.6, 5.2, 8.4), (7.6, 10.8), (11.4, 9.6, 13.6, 6.6, 14, 2)), ((5.2, 8.4), (2.4, 8.8), (4.6, 6), (6.2, 6)), ((7.6, 10.8), (7.2, 13.6), (10, 11.4), (10, 9.8)), circle(10.4, 5.6, 1.1), ((4.4, 11.6), (2, 14))], []),
    "wire": ([((2, 3), (10, 1, 13, 5, 8, 8), (3, 11, 6, 15, 14, 13)), circle(2, 3, .9), circle(14, 13, .9)], []), "sack": ([((5.6, 4), (10.4, 4)), ((6, 4), (5, 1.8), (11, 1.8), (10, 4)), ((6, 4), (1.6, 8.6, 2, 14.2, 8, 14.2), (14, 14.2, 14.4, 8.6, 10, 4))], []), "drone": ([((5, 6.4), (11, 6.4), (12, 9), (10, 11), (6, 11), (4, 9), (5, 6.4)), ((5, 6.4), (2.6, 4)), ((11, 6.4), (13.4, 4)), ((.8, 4), (4.4, 4)), ((11.6, 4), (15.2, 4)), circle(8, 8.7, 1.1)], []),
}
# Signs for the corner, around (0, 0) and about 3 wide
SIGN = {
    "": [], "up": [((-2, .8), (0, -1.6), (2, .8)), ((0, -1.4), (0, 2.4))], "plus": [((-2, 0), (2, 0)), ((0, -2), (0, 2))], "minus": [((-2, 0), (2, 0))], "two": [((-2, 2), (0, 0), (2, 2)), ((-2, -.4), (0, -2.4), (2, -.4))], "down": [((-2, -.8), (0, 1.6), (2, -.8)), ((0, 1.4), (0, -2.4))],
    "star": [poly(0, 0, 2.3, 5, -90)[::2] + poly(0, 0, 2.3, 5, -90)[1::2]], "ring": [circle(0, 0, 1.9)], "cross": [((-1.7, -1.7), (1.7, 1.7)), ((1.7, -1.7), (-1.7, 1.7))], "again": [arc(0, 0, 2, -60, 210), ((-.4, -2.8), (1.2, -1.8), (.2, -.2))], "bolt": [((.8, -2.6), (-1.4, .3), (1.2, -.1), (-.6, 2.6))], "drop": [drop(0, 0, .5)],
    "heart": [((0, 2.3), (-3.4, 0, -2.6, -2.4, -1.2, -2.2), (-.5, -2.1, -.1, -1.6, 0, -1.1), (.1, -1.6, .5, -2.1, 1.2, -2.2), (2.6, -2.4, 3.4, 0, 0, 2.3))], "clock": [circle(0, 0, 2.2), ((0, -1.2), (0, 0), (.9, .5))], "shield": [((0, -2.4), (2, -1.6), (2, .4), (1.6, 1.8, .6, 2.2, 0, 2.5), (-.6, 2.2, -1.6, 1.8, -2, .4), (-2, -1.6), (0, -2.4))], "fast": [((-2.2, -1.8), (-.4, 0), (-2.2, 1.8)), ((.4, -1.8), (2.2, 0), (.4, 1.8))], "dots": [circle(-1.8, 0, .5), circle(0, 0, .5), circle(1.8, 0, .5)], "eye": [((-2.6, 0), (-1, -2, 1, -2, 2.6, 0), (1, 2, -1, 2, -2.6, 0)), circle(0, 0, .6)], "lock": [box(-1.7, -.3, 3.4, 2.6), arc(0, -.4, 1.2, 180, 360)], "aim": [circle(0, 0, 1.5), ((0, -2.7), (0, -1)), ((0, 2.7), (0, 1)), ((-2.7, 0), (-1, 0)), ((2.7, 0), (1, 0))], "flame": [((0, -2.6), (.6, -.8, 2, -.4, 2, 1), (2, 2.2, 1, 2.6, 0, 2.6), (-1, 2.6, -2, 2.2, -2, 1), (-2, 0, -.6, -.8, 0, -2.6))],
}
PERKS = dict(line.split(":") for line in """
painkiller:pulse dorph_head:inject,shield comeback_kid:heart,up speed_junkie:runner,heart army_of_one:man,plus fury_road:bike,flame die_die_die:shotgun like_a_feather:shotgun,fast dont_stop_me_now:shotgun,shield bullet_ballet:shotgun,aim wrecking_ball:hammer breakthrough:shield,cross kinetic_absorption:shield,bolt fly_swatter:shield,aim clapback:fist,again
spontaneous_obliteration:burst skullcracker:skull rush_of_blood:magazine,drop dread:skull,down close_quarters_carnage:burst,plus adrenaline_rush:heart unstoppable_force:body,shield juggernaut:body,up calm_mind:mind,clock bloodlust:heart,drop quake:wave epicenter:wave,down aftershock:wave,bolt ripple_effect:wave,heart rip_and_tear:shotgun,again onslaught:magazine,again pain_to_gain:heart,again savage_sling:fist,star
slippery:runner multitasker:pistol,fast muscle_memory:magazine,fast power_slide:boot,fast parkour:stairs,up stunt_jock:bike,up ready_rested_reloaded:smg tunnel_vision:smg,aim spice_of_life:smg,again mind_over_matter:smg,down dash:dash steady_grip:hand,aim cant_touch_this:dash,shield mean_streak:dash,bolt mad_dash:dash,plus lead_and_steel:blade seeing_double:blade,two bullet_deflect:shield,again bullet_time:shield,clock flash_and_thunderclap:blade,bolt
sharpshooter:scope spray_and_pray:smg,dots shoot_to_chill:smg,minus practice_makes_perfect:scope,star gundancer:runner,aim air_kerenzikov:wing,clock air_dash:wing aerodynamic:wing,shield aerial_acrobat:wing,again bladerunner:blade,star flash_of_steel:blade,fast opportunist:blade,eye going_the_distance:blade,plus salt_in_the_wound:drop,star submachine_fun:smg,star tailwind:wing,fast slaughterhouse:blade,drop
glutton_for_war:skull,heart first_aid:inject,again transfusion:inject,up gearhead:wheel health_freak:inject borrowed_time:clock,heart coming_in_hot:grenade,again field_medic:inject,fast demolitions_surplus:grenade,plus all_things_cyber:chip renaissance_punk:chip,plus chrome_constitution:body,plus lucky_day:sack,star driver_update:chip,up chipware_connoisseur:chip,eye
pyromania:flame burn_this_city:grenade,flame heat_shield:flame,shield friendlier_fire:grenade,shield flash_sale:grenade,star license_to_chrome:bone ambidextrous:hand,plus cyborg:body,clock built_different:body,star extended_warranty:clock,plus doomlauncher:rocket bolt:bow internal_clock:bow,clock lightning_storm:bow,two shock_value:bow,cross in_charge:bow,lock ticking_time_bomb:clock,bolt edgerunner:skull,star chain_lightning:bolt,again
eye_in_the_sky:eye forcekill_cypher:sack,eye warning:grenade,eye optimization:ram proximate_propagation:net,down encryption:net,lock subordination:bandit,clock carhacker:drone hack_queue:queue data_recycler:queue,again feedback_loop:ram,again counter_a_hack:net,shield copy_paste:queue,two embedded_exploit:net shadowrunner:crouch,again icepick:net,minus siphon:wire,up system_overwhelm:net,star speculation:ram,skull
acquisition_specialist:smart precision_subroutines:smart,aim no_escape:smart,lock recirculation:smart,again queue_acceleration:queue,fast queue_prioritization:queue,up live_wire:wire,star queue_hack_root:queue,minus overclock:mind sublimation:mind,minus race_against_mind:mind,drop power_surge:mind,heart blood_daemon:heart,skull target_lock_transfer:smart,plus terminal_velocity:smart,fast targeting_prism:smart,two queue_mastery:queue,star spillover:mind,again smart_synergy:smart,star
road_warrior:bike,star feline_footwork:crouch small_target:crouch,down blind_spot:eye,cross unexposed:crouch,aim killer_instinct:knife quick_getaway:runner,two gag_order:bandit,cross focus:pistol rinse_and_reload:magazine,two no_sweat:pistol,drop pull:pistol,aim head_to_head:skull,again deep_breath:clock,down scorpion_sting:knife,drop neurotoxin:drop,cross parasite:knife,heart accelerated_toxin_absorption:drop,fast corrosion:gear,drop
deadeye:scope,skull high_noon:clock,star california_reaper:skull,bolt long_shot:scope,plus quick_draw:pistol,again ninjutsu:crouch,star creeping_death:crouch,skull vanishing_act:man,cross shinobi_sprint:crouch,fast serpentine:crouch,shield juggler:knife,two pay_it_forward:knife,again sleight_of_hand:hand,star act_of_mercy:knife,star pounce:knife,fast nerves_of_tungsten_steel:scope,star run_n_gun:runner,star style_over_substance:crouch,plus
""".split())
SIGN["skull"] = [((-1.9, .4), (-2.4, -2.6, 2.4, -2.6, 1.9, .4), (1, 1), (1, 2.2), (-1, 2.2), (-1, 1), (-1.9, .4)), circle(-.75, -.5, .3), circle(.75, -.5, .3)]


def strokes(c, lines, dots=()):
    for p in lines:
        c.new_path()
        if callable(p): p(c)
        else: c.move_to(*p[0]); [c.curve_to(*q) if len(q) == 6 else c.line_to(*q) for q in p[1:]]
        c.stroke()
    for x, y, r in dots: c.new_path(); c.arc(x, y, r, 0, 7); c.fill()


def paint(c, name, wide=1.0):
    base, _, sign = PERKS[name].partition(","); lines, dots = BASE[base]; c.set_line_cap(1); c.set_line_join(1); c.save()
    if sign:
        c.scale(.86, .86); c.set_line_width(wide / .86); c.push_group(); strokes(c, lines, dots); c.pop_group_to_source(); c.paint()
        c.restore(); c.save(); c.set_operator(0); c.arc(12.4, 12.4, 3.75, 0, 7); c.fill(); c.set_operator(2); c.set_source_rgba(1, 1, 1, 1); c.translate(12.5, 12.5); c.set_line_width(wide); strokes(c, SIGN[sign])   # operator 0 clears a little room for the sign
    else: c.set_line_width(wide); strokes(c, lines, dots)
    c.restore(); c.set_source_rgba(1, 1, 1, 1)


TRAITS = {"body": "fist", "reflexes": "runner", "tech": "gear", "intelligence": "chip", "cool": "bandit"}
def trait(c, name): c.set_line_width(.95); c.set_line_cap(1); c.set_line_join(1); strokes(c, *BASE[TRAITS[name]])
