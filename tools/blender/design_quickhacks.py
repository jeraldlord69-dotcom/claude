"""Quickhacks: slim chips with a lit screen that shows what is on them. One body for each of the four groups; quickhacks.py gives every hack its own screen."""
import designs
from kit import Model
from design_more import slab

def chip(name, outline, screen, depth=(7.25, 8.75), pins=6, pin_x=5.05):
    """outline runs around the card, screen is its lower left and upper right corner."""
    m = Model(name, size=256); z0, z1 = depth; (x0, y0), (x1, y1) = screen
    m.prism("root", outline, "xy", z0, z1, "own", .14, inset=(.3, .28)); slab(m, "root", x0 - .42, y0 - .42, x1 + .42, y1 + .42, z0 - .22, z0 + .1, "dark", .5, .07); slab(m, "root", x0 - .16, y0 - .16, x1 + .16, y1 + .16, z0 - .27, z0 - .1, "void", .3, .02)
    m.decal("root", [(x1, y1, z0 - .3), (x0, y1, z0 - .3), (x1, y0, z0 - .3)], "screen", dens=4.2)
    slab(m, "root", 4.6, 2.5, 11.4, 3.5, z0 - .05, z1 + .05, "dark", .2, .06); [m.box("root", (pin_x + i * 1.04, 1.5, z0 + .35), (pin_x + .66 + i * 1.04, 3.0, z1 - .35), "gold", .05) for i in range(pins)]
    return m

@designs.model
def quickhack_combat():
    """Sharp: one long cut corner, and cooling fins down its side."""
    m = chip("quickhack_combat", [(3.9, 3.2), (3.9, 13.0), (5.3, 14.5), (9.3, 14.5), (12.1, 11.4), (12.1, 3.2)], ((4.9, 4.9), (11.1, 11.1)))
    [m.box("root", (11.75, 4.6 + i * 1.05, 7.1), (12.55, 5.15 + i * 1.05, 8.9), "gun", .08) for i in range(6)]; m.cable("root", [(5.2, 13.2, 7.15), (8.9, 13.2, 7.15), (10.9, 11.95, 7.15)], .13, "lit", 8, 1); m.box("root", (3.7, 5.0, 7.75), (3.95, 11.6, 8.25), "lit", 0)
    return m

@designs.model
def quickhack_control():
    """Square and heavy, held by two steel rails."""
    m = chip("quickhack_control", [(4.2, 3.2), (4.2, 13.6), (5.0, 14.4), (11.0, 14.4), (11.8, 13.6), (11.8, 3.2)], ((4.9, 5.0), (11.1, 11.2)))
    for a, b in ((3.45, 4.25), (11.75, 12.55)): slab(m, "root", a, 4.2, b, 13.4, 7.0, 9.0, "steel", .2, .08); m.box("root", (a + .3, 6.4, 6.93), (b - .3, 11.2, 7.05), "lit", 0)
    [m.cyl("root", (x, 13.05, 7.35), (x, 13.05, 7.05), .42, "gun", n=6, bev=.05) for x in (5.6, 10.4)]; m.box("root", (6.7, 12.9, 7.1), (9.3, 13.2, 7.3), "lit", 0)
    return m

@designs.model
def quickhack_covert():
    """Thin and dark, with a slanted top and hardly any light."""
    m = chip("quickhack_covert", [(4.4, 3.2), (4.4, 12.0), (7.0, 14.9), (10.8, 14.9), (11.6, 14.1), (11.6, 3.2)], ((4.95, 4.8), (11.05, 10.9)), depth=(7.45, 8.55))
    m.prism("root", [(5.3, 12.05), (7.35, 14.3), (10.7, 14.3), (10.7, 12.05)], "xy", 7.2, 7.5, "dark", .08); [m.box("root", (x, 12.6, 7.12), (x + .5, 12.9 + i * .38, 7.25), "lit", 0) for i, x in enumerate((7.2, 8.0, 8.8, 9.6))]
    return m

@designs.model
def quickhack_ultimate():
    """Wider, with a crown of three prongs and a light behind it."""
    m = chip("quickhack_ultimate", [(3.6, 3.2), (3.2, 4.4), (3.2, 12.2), (4.6, 13.6), (11.4, 13.6), (12.8, 12.2), (12.8, 4.4), (12.4, 3.2)], ((4.8, 4.8), (11.2, 11.2)), depth=(7.05, 8.95))
    for x, h, w in ((5.0, 15.2, .55), (8, 16.2, .75), (11.0, 15.2, .55)): m.loft("root", [[(x + sx * k, y, 8 + sz * k * .9) for sx, sz in ((-1, -1), (1, -1), (1, 1), (-1, 1))] for y, k in ((13.2, w), (14.3, w * .8), (h, w * .2))], "trim", sharp=40)
    m.box("root", (4.9, 12.35, 6.92), (11.1, 12.65, 7.1), "lit", 0); [m.box("root", (x, 5.4, 6.95), (x + .22, 10.6, 7.1), "lit", 0) for x in (3.75, 12.03)]; m.box("root", (6.2, 13.55, 7.7), (9.8, 13.8, 8.3), "lit", 0)
    return m
