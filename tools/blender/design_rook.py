"""The second pair of arms: a hub that sits on the spine, and two folded limbs with long pale blades."""
import designs
from kit import Model
from design_more import slab

@designs.model
def rook_arms():
    m = Model("rook_arms", size=512); slab(m, "root", 5.4, 3.0, 10.6, 11.0, 7.0, 9.6, "dark", 1.0, .16, inset=(.35, .3), seams=(("y", 5.0), ("y", 9.0))); slab(m, "root", 6.3, 4.0, 9.7, 8.2, 6.5, 7.1, "gun", .6, .08)
    for i in range(4): m.box("root", (6.8, 4.5 + i * .9, 6.36), (9.2, 4.86 + i * .9, 6.55), "lit", .02)
    for i in range(3): x = 6.2 + i * 1.8; m.box("root", (x - .55, 10.7, 7.4), (x + .55, 12.0, 9.2), "ceramic", .12)     # a small battlement on top
    m.cyl("root", (8, 6.6, 9.4), (8, 6.6, 10.5), 1.5, "steel", n=28, bev=.12); m.cyl("root", (8, 6.6, 10.4), (8, 6.6, 10.75), .8, "lit", n=22)
    for i, s in ((0, -1), (1, 1)):
        b = f"arm_{i}"; x = lambda v, s=s: 8 + s * v; m.cyl(b, (x(2.4), 9.4, 7.2), (x(2.4), 9.4, 9.2), 1.05, "steel", n=24, bev=.12); m.cyl(b, (x(2.4), 9.4, 6.95), (x(2.4), 9.4, 7.25), .5, "lit", n=18)
        m.cyl(b, (x(2.7), 9.7, 8.2), (x(5.3), 14.2, 8.2), .62, "gun", n=18, bev=.08); m.cyl(b, (x(3.4), 10.9, 8.2), (x(4.6), 13.0, 8.2), .82, "dark", n=18, bev=.1); m.cyl(b, (x(5.3), 14.2, 7.3), (x(5.3), 14.2, 9.1), .8, "steel", n=22, bev=.1); m.cyl(b, (x(5.3), 14.2, 7.05), (x(5.3), 14.2, 7.35), .36, "lit", n=16)
        m.cyl(b, (x(5.4), 13.9, 8.2), (x(6.7), 8.8, 8.2), .5, "gun", n=16, bev=.07); m.cyl(b, (x(6.7), 8.7, 7.5), (x(6.7), 8.7, 8.9), .62, "steel", n=20, bev=.08)
        tip = [(x(7.35), 8.9), (x(7.6), 4.4), (x(6.7), 1.0), (x(6.15), 4.4), (x(6.2), 8.9)]; m.prism(b, tip if s > 0 else tip[::-1], "xy", 8.0, 8.4, "blade", .1); edge = [(x(7.5), 8.4), (x(7.74), 4.4), (x(6.76), .9), (x(7.42), 4.4), (x(7.26), 8.4)]; m.prism(b, edge if s > 0 else edge[::-1], "xy", 7.94, 8.46, "lit", .02)
    return m
