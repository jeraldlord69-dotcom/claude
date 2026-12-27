"""The throwing knife of 0.19.0. How it flies is in weapon/ThrownKnife.java."""
import designs
from kit import Model


@designs.model
def throwing_knife():
    """Narrow and black, with a bright edge, a ring at the end and one thin line of light."""
    m = Model("throwing_knife", size=512); lamp = "lit:magenta"
    m.prism("root", [(7.05, 5.2), (6.75, 7.4), (7.0, 10.2), (8.1, 15.2), (8.9, 11.4), (9.1, 8.0), (8.85, 5.2)], "xy", 7.78, 8.22, "steel", .13)
    m.prism("root", [(7.35, 5.0), (7.2, 7.4), (7.4, 9.8), (8.0, 12.6), (8.3, 9.8), (8.35, 5.0)], "xy", 7.66, 8.34, "gun", .08)
    for z in (7.62, 8.34): m.box("root", (7.74, 5.9, z), (7.92, 10.4, z + .04), lamp, 0)
    m.prism("root", [(6.3, 4.6), (6.7, 5.3), (9.3, 5.3), (9.7, 4.6), (9.2, 4.2), (6.8, 4.2)], "xy", 7.3, 8.7, "dark", .1)
    m.prism("root", [(7.15, 4.4), (7.3, 1.7), (8.7, 1.7), (8.85, 4.4)], "xy", 7.42, 8.58, "polymer", .16)
    for y in (2.1, 2.7, 3.3, 3.9): m.box("root", (7.1, y, 7.36), (8.9, y + .24, 8.64), "dark", .05)
    m.torus("root", (8, .95, 8), "z", .72, .2, "steel", 24, 8); return m
