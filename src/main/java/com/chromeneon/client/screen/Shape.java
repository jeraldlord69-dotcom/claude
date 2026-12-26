package com.chromeneon.client.screen;

/**
 * Where each shape sits on the interface sheet. Made by tools/make_ui.py, so change it there.
 * The sheet has 4 pixels for every interface pixel. Edge is how much of a shape's border keeps its size when it is stretched.
 */
public enum Shape {
    PANEL(4, 4, 160, 160, 12),
    PANEL_EDGE(172, 4, 160, 160, 12),
    PANEL_GLOW(340, 4, 256, 256, 24),
    CHIP(604, 4, 160, 160, 12),
    CHIP_EDGE(772, 4, 160, 160, 12),
    CHIP_GLOW(4, 268, 256, 256, 24),
    SLOT(268, 268, 160, 160, 12),
    SLOT_EDGE(436, 268, 160, 160, 12),
    SLOT_GLOW(604, 268, 256, 256, 24),
    RADIAL(868, 268, 128, 128, 0),
    FADE(4, 532, 128, 16, 0),
    SHADE(140, 532, 16, 64, 0),
    LINE(164, 532, 32, 16, 0),
    SOLID(204, 532, 16, 16, 0),
    DOT(228, 532, 32, 32, 0),
    RING(268, 532, 48, 48, 0),
    ARROW(324, 532, 32, 32, 0),
    BRACKET(364, 532, 64, 64, 0),
    ICON_CORTEX(436, 532, 64, 64, 0),
    ICON_EYES(508, 532, 64, 64, 0),
    ICON_HEART(580, 532, 64, 64, 0),
    ICON_IMMUNE(652, 532, 64, 64, 0),
    ICON_NERVES(724, 532, 64, 64, 0),
    ICON_SKIN(796, 532, 64, 64, 0),
    ICON_OPERATING_SYSTEM(868, 532, 64, 64, 0),
    ICON_SKELETON(940, 532, 64, 64, 0),
    ICON_HANDS(4, 604, 64, 64, 0),
    ICON_ARMS(76, 604, 64, 64, 0),
    ICON_LEGS(148, 604, 64, 64, 0),
    ICON_IMPLANTS(220, 604, 64, 64, 0),
    ICON_GEAR(292, 604, 64, 64, 0),
    ICON_WEAPONS(364, 604, 64, 64, 0),
    ICON_RECYCLE(436, 604, 64, 64, 0),
    ICON_TIME(508, 604, 64, 64, 0),
    ICON_FOOD(580, 604, 64, 64, 0),
    ICON_AUGMENTS(652, 604, 64, 64, 0);

    public static final int DETAIL = 4, SHEET = 1024;
    final int u, v, w, h, edge;

    Shape(int u, int v, int w, int h, int edge) {
        this.u = u;
        this.v = v;
        this.w = w;
        this.h = h;
        this.edge = edge;
    }
}
