"""The dish pictures, split into layers the app stacks at runtime.

Each kind of dish is two lists of layers, drawn bottom to top, with the recipe's foods in between:
  under   layers drawn first (shadow, plate, the inside of a bowl, what's in it)
  the recipe's foods, shrunk, at the slots listed here: (x, y, scale), the food's base point at (x, y)
  over    layers drawn over the foods (the outside of a bowl, the top of a bun, the front of a taco)
Every layer has a role that says how the app colours it:
  "fixed"  drawn as is
  "fill"   drawn in white and greys; the app multiplies it by the dish's colour (soup, curry, frosting...)
  "ware"   drawn in white and greys; the app multiplies it by the dishware colour picked for the recipe
           (a bowl, a plate rim, a cupcake case, a jar lid), so similar recipes don't all look the same
The hero slot is for the main food of a plated dish (meat, fish, eggs, tofu).
"""
import math
from geom import circle, ellipse, rrect, poly, leaf, stroke_line, rot, shade, tint, f
from style import *
from dishes import PLATE, PLATE_RIM, BOWL_IN, dish_shadow, swirl

WHITE_FILL = "#FFFFFF"
SHADE_FILL = "#D2D2D2"     # a fill's shaded part, multiplied by the dish colour
SPOT_FILL = "#B8B8B8"
WARE = "#FFFFFF"           # dishware, multiplied by the dishware colour
WARE_SHADE = "#D4D2D5"     # the same as shade(colour, 0.2) once multiplied
WARE_DARK = "#BFBBC0"      # shade(colour, 0.3)
WARE_EDGE = "#CAC6CB"      # shade(colour, 0.25)

CRUST = "#E3A857"          # baked dough
CRUST_DARK = "#B9772F"
DOUGH = "#F1D39A"
WOOD = "#C98A52"
WOOD_DARK = "#A8693A"
PAPER_CUP = "#F7EFE0"


def fixed(items):
    return (items, "fixed")


def fill(items):
    return (items, "fill")


def ware(items):
    return (items, "ware")


def kind(under, over=(), slots=(), hero=None):
    return dict(under=[l for l in under if l[0]], over=[l for l in over if l[0]], slots=list(slots), hero=hero)


# ---------- shared vessels ----------

def _plate_base(shadow=20):
    out = dish_shadow(shadow)
    out += flat(ellipse(24, 34.5, 21, 7.6), shade(PLATE_RIM, 0.12))
    out += flat(ellipse(24, 33.5, 21, 7.6), PLATE_RIM)
    out += flat(ellipse(24, 33.2, 16, 5.4), PLATE)
    return out


def _plate_rim():
    """The plate's rim, washed with the dishware colour."""
    ring = ellipse(24, 33.5, 21, 7.6) + ellipse(24, 33.2, 16, 5.4)
    lower = ellipse(24, 34.5, 21, 7.6) + ellipse(24, 33.5, 21, 7.6)
    return [("p", ring, WARE, 0.5, "eo"), ("p", lower, WARE_SHADE, 0.5, "eo")]


def plate_layers():
    return [fixed(_plate_base()), ware(_plate_rim())]


RIM_Y = 25


def _bowl_back():
    return dish_shadow(15) + flat(ellipse(24, RIM_Y, 17, 5), BOWL_IN)


def _bowl_body():
    cx = 24
    return f"M{cx - 17},{RIM_Y}A17,5 0 0,0 {cx + 17},{RIM_Y}C{cx + 17},{RIM_Y + 11} {cx + 9},{41} {cx},{41}C{cx - 9},{41} {cx - 17},{RIM_Y + 11} {cx - 17},{RIM_Y}Z"


def _bowl_front():
    """The outside of a bowl: the glaze (ware) and its shine (fixed)."""
    cx = 24
    body = _bowl_body()
    glaze = flat(body, WARE) + [("clip", body, [("p", FULL + ellipse(cx - 4, RIM_Y + 2, 17, 14), WARE_SHADE, 1.0, "eo")])]
    glaze += flat(rrect(cx - 6, 40.2, 12, 1.8, 0.9), WARE_DARK)
    shine = [("clip", body, [("p", ellipse(cx - 10, RIM_Y + 6, 1.4, 3.5, 25), WHITE, 0.3)])]
    return [ware(glaze), fixed(shine)]


def _surface():
    return ellipse(24, RIM_Y + 0.6, 15.6, 4.1)


def _mound(h=5.5):
    cx = 24
    return f"M{cx - 15.5},{RIM_Y + 1}C{cx - 13},{RIM_Y - h * 1.5} {cx + 13},{RIM_Y - h * 1.5} {cx + 15.5},{RIM_Y + 1}Z"


def _shaded(d, lit, depth_col=SHADE_FILL):
    """A fill shape in white with its unlit part in grey (both multiplied by the dish colour)."""
    return flat(d, WHITE_FILL) + [("clip", d, [("p", FULL + lit, depth_col, 1.0, "eo")])]


# ---------- the first twelve kinds ----------

def soup():
    d = _surface()
    f_ = flat(d, WHITE_FILL) + [("clip", d, [("p", FULL + ellipse(22, RIM_Y - 0.6, 15, 4), SHADE_FILL, 0.6, "eo")])]
    return kind([fixed(_bowl_back()), fill(f_)], _bowl_front(), [(15, 27, 0.27), (30, 26.5, 0.27), (24, 23.5, 0.27)])


def cream_swirl():
    return swirl(22, 25.5)


def curry():
    d = _surface()
    chunks = "".join(rrect(x - 1.8, y - 1.2, 3.6, 2.6, 1) for x, y in ((14, 25), (19, 27), (27, 24), (31, 26.5), (23, 26.5), (18, 23.5)))
    f_ = flat(d, SHADE_FILL) + [("clip", d, [("p", chunks, WHITE_FILL, 1.0)])]
    return kind([fixed(_bowl_back()), fill(f_)], _bowl_front(), [(26, 26, 0.27), (16, 26.5, 0.27), (31, 24.5, 0.27)])


def grain():
    from pantry import grain_texture
    m = _mound()
    tex = grain_texture(cx=24, top=26, mound=6, n=36, rx=1.0, ry=0.45)
    f_ = flat(m, WHITE_FILL) + [("clip", m, [("p", tex, SPOT_FILL, 0.55),
                                            ("p", FULL + ellipse(21, RIM_Y - 3.8, 14, 6.6), SHADE_FILL, 0.8, "eo")])]
    return kind([fixed(_bowl_back()), fill(f_)], _bowl_front(),
                [(16, 24.5, 0.3), (31, 24.5, 0.28), (24, 22, 0.32)], (24, 23, 0.45))


def salad():
    greens = "#5FAE4A"
    mid = flat(_mound(2), "#4E9A3E")
    for i, (x, deg) in enumerate(((12, -60), (16, -30), (21, -10), (26, 10), (31, 30), (35, 60), (19, -45), (29, 45))):
        mid += flat(leaf(x, 27, 9, 3.6, deg), [greens, shade(greens, 0.15), tint(greens, 0.15)][i % 3])
    return kind([fixed(_bowl_back()), fixed(mid)], _bowl_front(),
                [(15, 25.5, 0.27), (24, 23, 0.27), (32, 25.5, 0.27), (20, 27.5, 0.27)])


def plate():
    return kind(plate_layers(), (), [(13.5, 35, 0.28), (34.5, 35, 0.28), (24, 37.5, 0.28)], (24, 36.5, 0.72))


def omelette():
    d = "M8,34C9,26 18,23 26,24C34,25 40,29 39,34Q24,38 8,34Z"
    f_ = flat(d, WHITE_FILL) + [("clip", d, [("p", FULL + ellipse(23, 30, 15, 6), SHADE_FILL, 1.0, "eo"),
                                            ("p", stroke_line(10, 34, 38, 33.5, 1.2), SPOT_FILL, 0.8)])]
    mid = [("p", ellipse(16, 28, 3, 0.9, -15), WHITE, 0.42)]
    return kind(plate_layers() + [fill(f_), fixed(mid)], (), [(31, 37, 0.26), (14, 37, 0.26), (23, 29.5, 0.24)])


def noodles():
    nest = ellipse(24, 31.5, 12, 5.5)
    wv = "".join(stroke_line(13 + i * 2.2, 27.5, 15 + i * 2.2, 35, 0.6) for i in range(10))
    nest_items = flat(nest, "#EBC26A") + [("clip", nest, [("p", wv, "#C99A4A", 0.6)])]
    sauce = ellipse(24, 30, 6, 2.6)
    f_ = flat(sauce, WHITE_FILL) + [("clip", sauce, [("p", FULL + ellipse(23, 29.4, 5.6, 2.2), SHADE_FILL, 1.0, "eo")])]
    return kind(plate_layers() + [fixed(nest_items), fill(f_)], (),
                [(21, 32, 0.32), (29, 31.5, 0.32), (16, 35, 0.3), (32, 35.5, 0.3)])


def pancakes():
    stack = []
    for i in range(4):
        y = 33 - i * 3.2
        stack += flat(ellipse(24, y + 1.4, 12, 3.4), "#C98A44")
        stack += flat(ellipse(24, y, 12, 3.4), "#E9B76A")
    syrup = "M14,23C16,21 32,21 34,23C34,26 31,27 30,29C29,27 28,26 25,26.5C22,27 21,30 19,29C19,27 14,26 14,23Z"
    return kind(plate_layers() + [fixed(stack), fill(flat(syrup, WHITE_FILL)), fixed(flat(rrect(21, 20.5, 6, 3, 1), "#F6DC86"))], (),
                [(30.5, 24, 0.25), (17, 24.5, 0.25), (35, 37, 0.25), (12.5, 37, 0.25)])


def drink():
    cx = 24
    d = f"M{cx - 9},{11}H{cx + 9}L{cx + 7},{39}Q{cx + 6.8},{41} {cx + 5},{41}H{cx - 5}Q{cx - 6.8},{41} {cx - 7},{39}Z"
    straw = bar(cx + 2, 30, cx + 7, 3, 1.6, WARE)
    f_ = [("clip", d, [("p", "M0,15H48V48H0Z", WHITE_FILL, 1.0)])]
    mid = [("clip", d, [("p", "M0,15H48V18H0Z", WHITE, 0.5), ("p", f"M{cx + 4},0H48V48H{cx + 4}Z", INK, 0.08),
                        ("p", rrect(cx - 7.4, 17, 1.4, 20, 0.7), WHITE, 0.5)])]
    return kind([fixed(dish_shadow(9)), ware(straw), fixed(flat(d, GLASS)), fill(f_), fixed(mid)], (),
                [(cx + 8.5, 15, 0.3), (cx - 6, 14.5, 0.22)])


def cupcake():
    cx = 24
    cup = f"M{cx - 10},{27}H{cx + 10}L{cx + 8},{41}H{cx - 8}Z"
    pleats = [("clip", cup, [("p", "".join(rrect(cx - 10 + i * 3.4, 27, 1.2, 15, 0) for i in range(7)), WHITE, 0.25),
                             ("p", f"M{cx + 3},0H48V48H{cx + 3}Z", INK, 0.1)])]
    fr = (f"M{cx - 12},{28}C{cx - 14},{23} {cx - 9},{20} {cx - 7},{20}C{cx - 7},{15} {cx - 1},{13} {cx + 1},{15}"
          f"C{cx + 4},{12} {cx + 9},{15} {cx + 8},{19}C{cx + 13},{19} {cx + 14},{25} {cx + 12},{28}Z")
    f_ = _shaded(fr, ellipse(cx - 2, 21, 13, 9))
    mid = [("p", ellipse(cx - 6, 21, 2.6, 1.2, -20), WHITE, 0.42)]
    return kind([fixed(dish_shadow(10)), ware(flat(cup, WARE)), fixed(pleats), fill(f_), fixed(mid)], (), [(cx + 1, 18, 0.3)])


def _baking_dish(top_y=29, rx=19, ry=6):
    """A deep oval baking dish seen from the front: (back layers, fill area, front layers)."""
    cx = 24
    body = f"M{cx - rx},{top_y}A{rx},{ry} 0 0,0 {cx + rx},{top_y}L{cx + rx - 3},{39}Q{cx + rx - 4},{41} {cx + rx - 7},{41}H{cx - rx + 7}Q{cx - rx + 4},{41} {cx - rx + 3},{39}Z"
    back = [fixed(dish_shadow(rx - 1)), ware(flat(ellipse(cx, top_y, rx, ry), WARE_EDGE))]
    glaze = flat(body, WARE) + [("clip", body, [("p", f"M{cx + 8},0H48V48H{cx + 8}Z", WARE_SHADE, 1.0)])]
    glaze += flat(rrect(cx - rx - 4, top_y + 0.5, 5, 2.6, 1.3) + rrect(cx + rx - 1, top_y + 0.5, 5, 2.6, 1.3), "#EAE8EA")
    shine = [("clip", body, [("p", rrect(cx - rx + 4, top_y + 2, 2, 7, 1), WHITE, 0.3)])]
    return back, ellipse(cx, top_y, rx - 2.5, ry - 1.2), [ware(glaze), fixed(shine)]


def bake():
    """A baking dish: casseroles, lasagne, gratins, bakes."""
    back, top, front = _baking_dish()
    f_ = flat(top, WHITE_FILL) + [("clip", top, [("p", FULL + ellipse(22, 28, 16, 4.4), SHADE_FILL, 1.0, "eo"),
                                                ("p", "".join(circle(x, y, 1.2) for x, y in ((15, 28), (22, 30.5), (29, 27.5), (33, 30), (19, 31.5))), SPOT_FILL, 0.7)])]
    return kind(back + [fill(f_)], front, [(16, 29.5, 0.27), (31, 29.5, 0.27), (24, 27.5, 0.27)])


def jar():
    """Sauces, dressings, jams, dips, doughs, spice mixes."""
    w, top, x = 18, 17, 24 - 9
    body = rrect(x, top, w, 41 - top, 4)
    f_ = [("clip", body, [("p", f"M0,{top + 4}H48V48H0Z", WHITE_FILL, 1.0), ("p", f"M{24 + w * 0.22},0H48V48H{24 + w * 0.22}Z", SHADE_FILL, 1.0)])]
    lid = rrect(x - 0.8, top - 5.5, w + 1.6, 6, 1.6)
    shine = [("p", rrect(x + 2.2, top + 3, 1.6, 41 - top - 8, 0.8), WHITE, 0.45)]
    ridges = [("clip", lid, [("p", "".join(rrect(x + i * 2.4, top - 5.5, 0.9, 6, 0) for i in range(1, 9)), INK, 0.08),
                             ("p", f"M{24 + w * 0.25},0H48V48H{24 + w * 0.25}Z", INK, 0.14)])]
    return kind([fixed(dish_shadow(13) + flat(body, GLASS)), fill(f_), fixed(shine), ware(flat(lid, WARE)), fixed(ridges)], (),
                [(34, 42, 0.36), (14, 42, 0.32)])


# ---------- sweet bakes ----------

def cookies():
    """A stack of cookies on a plate; the dough takes the dish colour."""
    under = plate_layers()
    dough = []
    for cx, cy, rx in ((23, 34, 11), (25.5, 30.6, 10.5), (23.5, 27.2, 10)):
        side = ellipse(cx, cy + 1.6, rx, 3.4)
        top = ellipse(cx, cy, rx, 3.4)
        dough += flat(side, SHADE_FILL) + flat(top, WHITE_FILL)
        dough += [("clip", top, [("p", FULL + ellipse(cx - 1.5, cy - 0.6, rx, 3.2), "#E6E6E6", 1.0, "eo")])]
    # a cookie leaning on the stack
    lean = ellipse(34.5, 31, 4.2, 6.6, 18)
    dough += flat(ellipse(35.4, 31.3, 4.2, 6.6, 18), SHADE_FILL) + flat(lean, WHITE_FILL)
    mid = dots([(19, 27.4), (23, 26.2), (27.5, 27.8), (24.5, 28.6), (21.5, 31.6), (29.5, 31), (34, 29), (35.4, 33), (33.6, 31.6)], 0.75, "#5A3324", 0.85)
    mid += [("p", ellipse(19.5, 26.4, 2.2, 0.7, -8), WHITE, 0.35)]
    return kind(under + [fill(dough), fixed(mid)], (), [(23.5, 27.4, 0.26), (12.5, 37, 0.26), (36, 38.5, 0.24)])


def cake():
    """A layer cake on a stand: sponge and cream fixed, the frosting takes the dish colour."""
    cx = 24
    stand = flat(rrect(cx - 3, 36.5, 6, 4.5, 1), WARE_SHADE) + flat(ellipse(cx, 41, 7, 1.6), WARE_DARK)
    stand += flat(ellipse(cx, 36.5, 17, 3.6), WARE_SHADE) + flat(ellipse(cx, 35.8, 17, 3.6), WARE)
    body = f"M{cx - 13},{19}V{33}A13,3.6 0 0,0 {cx + 13},{33}V{19}Z"
    sponge = flat(body, "#F1D39A") + [("clip", body, [("p", f"M{cx + 5},0H48V48H{cx + 5}Z", "#D9B676", 1.0),
                                                      ("p", f"M0,{25.2}H48V{27.4}H0Z", "#FFF8EC", 1.0)])]
    top = ellipse(cx, 19, 13, 3.6)
    drips = (f"M{cx - 13},{19}V{22.5}Q{cx - 11.5},{25} {cx - 10},{22.5}Q{cx - 8.5},{26.5} {cx - 7},{23}Q{cx - 4},{24.5} {cx - 2},{22.8}"
             f"Q{cx},{27} {cx + 2},{23}Q{cx + 5},{24.6} {cx + 6.5},{22.6}Q{cx + 8.5},{26} {cx + 10},{22.5}Q{cx + 11.5},{24.5} {cx + 13},{22}V{19}Z")
    frosting = flat(drips, SHADE_FILL) + flat(top, WHITE_FILL) + [("clip", top, [("p", FULL + ellipse(cx - 2, 18.4, 13, 3.4), "#E8E8E8", 1.0, "eo")])]
    mid = [("p", ellipse(cx - 7, 18, 2.6, 0.7, -6), WHITE, 0.45), ("p", rrect(cx - 11.5, 27.6, 1.4, 4.6, 0.7), WHITE, 0.3)]
    return kind([fixed(dish_shadow(15)), ware(stand), fixed(sponge), fill(frosting), fixed(mid)], (),
                [(cx - 4, 19.2, 0.26), (cx + 5, 19.8, 0.26), (cx + 0.5, 17.6, 0.22)])


def bars():
    """Brownies, blondies, fudge and other squares, on a plate; the top takes the dish colour."""
    under = plate_layers()
    tops, sides = "", ""
    blocks = ((15.5, 30.5), (27, 31.5), (21, 25.5))
    pieces = []
    for x, y in blocks:
        topf = poly([(x - 6, y - 1.5), (x + 1, y - 3.5), (x + 7.5, y - 1.2), (x + 0.5, y + 1)])
        front = poly([(x - 6, y - 1.5), (x + 0.5, y + 1), (x + 0.5, y + 5.6), (x - 6, y + 3.1)])
        right = poly([(x + 0.5, y + 1), (x + 7.5, y - 1.2), (x + 7.5, y + 3.4), (x + 0.5, y + 5.6)])
        pieces += flat(front, SHADE_FILL) + flat(right, "#BDBDBD") + flat(topf, WHITE_FILL)
    crumbs = dots([(11, 36.5), (33, 37.2), (36.5, 35.4)], 0.6, "#2A1D2E", 0.25)
    shine = [("p", ellipse(13.2, 28.6, 1.8, 0.5, -16), WHITE, 0.35), ("p", ellipse(19.2, 23.4, 1.8, 0.5, -16), WHITE, 0.35)]
    return kind(under + [fill(pieces), fixed(crumbs + shine)], (), [(21.5, 24.8, 0.24), (27.5, 30.4, 0.22), (15.5, 29.6, 0.22)])


def donut():
    """A ring donut on a plate: the dough is fixed, the glaze takes the dish colour."""
    under = plate_layers()
    cx, cy = 24, 30
    ring = ellipse(cx, cy + 1.6, 13, 6.2)
    hole = ellipse(cx, cy - 0.4, 4, 1.7)
    dough = [("p", ring + ellipse(cx, cy + 0.4, 4, 1.8), CRUST, 1.0, "eo"),
             ("clip", ring, [("p", f"M0,{cy + 3}H48V48H0Z", CRUST_DARK, 0.55)])]
    glaze_d = (f"M{cx - 12.4},{cy}C{cx - 12.4},{cy - 4.6} {cx - 6},{cy - 6.2} {cx},{cy - 6.2}C{cx + 6},{cy - 6.2} {cx + 12.4},{cy - 4.6} {cx + 12.4},{cy}"
               f"Q{cx + 11},{cy + 4} {cx + 9.5},{cy + 2.2}Q{cx + 8},{cy + 5.4} {cx + 5},{cy + 3.4}Q{cx + 2},{cy + 5.8} {cx - 1},{cy + 3.6}"
               f"Q{cx - 4},{cy + 5.6} {cx - 6.5},{cy + 3.2}Q{cx - 9},{cy + 5} {cx - 10.5},{cy + 2.4}Q{cx - 12.4},{cy + 3} {cx - 12.4},{cy}Z")
    glaze = [("p", glaze_d + hole, WHITE_FILL, 1.0, "eo"),
             ("clip", glaze_d, [("p", FULL + ellipse(cx - 1.5, cy - 1, 12, 5.4), SHADE_FILL, 1.0, "eo")])]
    cols = [TOMATO, SAFFRON, BASIL, "#FFFFFF", "#7FB7E0", TOMATO, SAFFRON, "#FFFFFF", BASIL, "#7FB7E0"]
    spr = []
    for i, (x, y, a) in enumerate(((cx - 9, cy - 1.5, 30), (cx - 6, cy - 4, -40), (cx - 2, cy - 4.8, 70), (cx + 3, cy - 4.4, 10), (cx + 7, cy - 3.2, -60),
                                    (cx + 9.5, cy - 0.6, 40), (cx + 6, cy + 1.6, -20), (cx - 5, cy + 1.8, 50), (cx - 8.8, cy + 0.8, -70), (cx + 1, cy + 2.4, 80))):
        x2, y2 = rot(x + 1.4, y, x, y, a)
        spr += bar(x, y, x2, y2, 0.8, cols[i])
    spr += [("p", ellipse(cx - 7, cy - 3.6, 2.4, 0.8, -15), WHITE, 0.4)]
    return kind(under + [fixed(dough), fill(glaze), fixed(spr)], (), [(cx + 6.5, cy - 2.5, 0.22), (36.5, 38, 0.24), (12, 37.5, 0.24)])


def candy():
    """Truffles and sweets in paper cases on a plate; the sweets take the dish colour."""
    under = plate_layers()
    cases, balls, shine = [], [], []
    for x, y in ((14.5, 33.5), (24, 35.2), (33.5, 33.5), (19.3, 29.4), (28.7, 29.4)):
        cup = f"M{x - 4.6},{y - 1}L{x - 3.4},{y + 2.6}H{x + 3.4}L{x + 4.6},{y - 1}Z"
        cases += flat(cup, PAPER_CUP) + [("clip", cup, [("p", "".join(rrect(x - 4.6 + i * 1.5, y - 1, 0.5, 4, 0) for i in range(7)), INK, 0.08)])]
        balls += _shaded(circle(x, y - 2.6, 4), circle(x - 0.8, y - 3.5, 3.9))
        shine += [("p", ellipse(x - 1.6, y - 4.4, 1, 0.6, -35), WHITE, 0.45)]
    return kind(under + [fixed(cases), fill(balls), fixed(shine)], (), [(19.3, 25.6, 0.2), (28.7, 25.6, 0.2), (24, 31.6, 0.2)])


def pie():
    """A pie in a dish with a lattice top; the filling takes the dish colour."""
    back, top, front = _baking_dish(top_y=28, rx=18, ry=6.4)
    f_ = flat(top, WHITE_FILL) + [("clip", top, [("p", FULL + ellipse(22.5, 27.4, 15, 4.6), SHADE_FILL, 1.0, "eo")])]
    lattice = []
    for i in range(-2, 3):
        lattice += [("clip", top, [("p", stroke_line(24 + i * 6.2 - 3, 21, 24 + i * 6.2 + 3, 35, 2.2), CRUST, 1.0),
                                   ("p", stroke_line(10, 28 + i * 2.3, 38, 28 + i * 2.3, 1.6), "#EDBB6A", 1.0)])]
    crimp = ""
    for i in range(22):
        a = i / 22 * 6.283
        crimp += circle(24 + 16.2 * math.cos(a), 28 + 5.4 * math.sin(a), 1.25)
    lattice += flat(crimp, CRUST) + [("p", ellipse(17, 26, 2.4, 0.7, -10), WHITE, 0.3)]
    return kind(back + [fill(f_), fixed(lattice)], front, [(18, 27.5, 0.22), (30, 27.5, 0.22)])


def dessert():
    """Puddings, mousses, custards, ice cream: a glass cup on a saucer; the pudding takes the dish colour."""
    cx = 24
    saucer = flat(ellipse(cx, 39.6, 13, 2.8), WARE_SHADE) + flat(ellipse(cx, 39, 13, 2.8), WARE)
    glass = f"M{cx - 10},{17}H{cx + 10}C{cx + 10},{28} {cx + 6},{33} {cx + 2},{34}V{37}H{cx - 2}V{34}C{cx - 6},{33} {cx - 10},{28} {cx - 10},{17}Z"
    bowl = f"M{cx - 10},{17}H{cx + 10}C{cx + 10},{28} {cx + 6},{33} {cx},{33.5}C{cx - 6},{33} {cx - 10},{28} {cx - 10},{17}Z"
    base = flat(rrect(cx - 5, 36.2, 10, 1.8, 0.9), GLASS) + flat(glass, GLASS)
    pud = [("clip", bowl, [("p", "M0,20H48V48H0Z", WHITE_FILL, 1.0), ("p", f"M{cx + 4},0H48V48H{cx + 4}Z", SHADE_FILL, 1.0)])]
    cream = [("clip", bowl, [("p", f"M0,{24.5}Q{cx - 5},{23} {cx},{25}T48,{24.5}V{27}Q{cx + 5},{28.5} {cx},{26.5}T0,{27}Z", CREAM, 1.0)])]
    top = f"M{cx - 9},{20}C{cx - 9},{14} {cx - 3},{12.5} {cx},{14.5}C{cx + 3},{12.5} {cx + 9},{14} {cx + 9},{20}Z"
    cream += flat(top, CREAM) + [("clip", top, [("p", FULL + ellipse(cx - 1.5, 17.5, 9, 4.6), "#E9DCC2", 1.0, "eo")])]
    cream += [("clip", glass, [("p", rrect(cx - 8, 19, 1.4, 9, 0.7), WHITE, 0.5), ("p", f"M{cx + 6},0H48V48H{cx + 6}Z", INK, 0.06)])]
    return kind([fixed(dish_shadow(12)), ware(saucer), fixed(base), fill(pud), fixed(cream)], (), [(cx + 2, 15, 0.26), (cx - 4.5, 15.4, 0.22)])


# ---------- breads and savoury ----------

def bread():
    """A loaf on a board over a striped cloth; the crust takes the dish colour."""
    cloth = poly([(5, 36), (20, 30.5), (44, 35), (30, 41.5)])
    stripes = [("clip", cloth, [("p", stroke_line(5, 37.5, 31, 42.5, 1.1) + stroke_line(9, 34.6, 35, 39.6, 1.1) + stroke_line(16, 31.7, 42, 36.7, 1.1), WARE, 1.0)])]
    board = flat(rrect(8, 33.5, 32, 4.5, 2.2), WOOD_DARK) + flat(rrect(8, 32.5, 32, 4.2, 2.1), WOOD)
    loaf = "M10,33C9,27 13,21 24,21C35,21 39,27 38,33Z"
    crust = _shaded(loaf, ellipse(22, 27, 15, 7.5))
    scores = "".join(ellipse(x, 25.5, 1.1, 3.6, 30) for x in (17, 22.5, 28, 33))
    mid = [("clip", loaf, [("p", scores, "#FFF3D6", 0.9)]), ("p", ellipse(16, 25, 2.6, 1, -25), WHITE, 0.35)]
    slice_ = ellipse(39.5, 34.6, 3.6, 3.2)
    mid += flat(slice_, CRUST_DARK) + flat(ellipse(39.5, 34.6, 2.7, 2.4), DOUGH)
    return kind([fixed(dish_shadow(19)), fixed(flat(cloth, "#F7F3EC")), ware(stripes), fixed(board), fill(crust), fixed(mid)], (),
                [(20, 22.6, 0.22), (28.5, 22.6, 0.22), (11, 39.5, 0.24)])


def pizza():
    """A pizza on a plate: crust and cheese fixed, the sauce takes the dish colour."""
    under = plate_layers()
    cx, cy = 24, 31.5
    crust = flat(ellipse(cx, cy + 1, 17, 6.4), CRUST_DARK) + flat(ellipse(cx, cy, 17, 6.4), CRUST)
    sauce = ellipse(cx, cy, 14.5, 5.2)
    f_ = _shaded(sauce, ellipse(cx - 1, cy - 0.5, 14.5, 5))
    cheese = [("clip", sauce, [("p", "".join(ellipse(x, y, 2.6, 1.2, a) for x, y, a in
                                             ((15, 31, 10), (21, 28.6, -10), (28, 29, 20), (33, 31.6, -5), (24, 33.4, 5), (18, 34, -15), (29.5, 34, 12))),
                                "#FBE6A8", 0.95)])]
    cuts = [("clip", sauce, [("p", stroke_line(cx - 15, cy - 3, cx + 15, cy + 3, 0.5) + stroke_line(cx - 15, cy + 3, cx + 15, cy - 3, 0.5), "#B9772F", 0.5)])]
    return kind(under + [fixed(crust), fill(f_), fixed(cheese + cuts)], (),
                [(17.5, 31, 0.22), (29.5, 30.5, 0.22), (23.5, 34.4, 0.22), (24, 28.8, 0.2)])


def sandwich():
    """A burger or sandwich on a plate: the foods sit between the buns."""
    under = plate_layers()
    cx = 24
    bottom = f"M{cx - 12},{31}H{cx + 12}V{33}Q{cx + 12},{36} {cx + 9},{36}H{cx - 9}Q{cx - 12},{36} {cx - 12},{33}Z"
    under.append(fixed(flat(bottom, CRUST) + [("clip", bottom, [("p", f"M{cx + 4},0H48V48H{cx + 4}Z", CRUST_DARK, 0.4)])]
                       + flat(ellipse(cx, 31, 12, 1.8), DOUGH)))
    lettuce = "".join(ellipse(cx - 12 + i * 3, 30.6, 2.4, 1.6) for i in range(9))
    under.append(fixed(flat(lettuce, LEAF)))
    bun = f"M{cx - 13},{24}C{cx - 13},{14} {cx + 13},{14} {cx + 13},{24}Q{cx + 13},{25.4} {cx + 11.5},{25.4}H{cx - 11.5}Q{cx - 13},{25.4} {cx - 13},{24}Z"
    top = solid(bun, CRUST, ellipse(cx - 2, 18.5, 13, 8), ellipse(cx - 6, 18, 2.6, 1.2, -20), 0.18)
    top += dots([(cx - 6, 19.5), (cx - 2, 17.6), (cx + 2.5, 18.4), (cx + 6, 20.2), (cx, 20.6), (cx - 8.5, 22)], 0.55, "#FFF6E0", 0.95)
    return kind(under, [fixed(top)], [(cx - 8, 31.4, 0.24), (cx + 8, 31.4, 0.24), (cx, 32, 0.24)], (cx, 31.2, 0.36))


def taco():
    """Tacos, wraps and burritos: a folded shell seen from the side, the foods peeking out of the top."""
    under = plate_layers()
    under.append(fixed(flat(ellipse(24, 22.5, 15.5, 2.6), "#C98A44")))
    under.append(fixed(flat("".join(ellipse(x, 21.6, 2.8, 1.9) for x in (11, 15.5, 20, 24.5, 29, 33.5, 37)), LEAF)))
    shell = "M8,22A16,13.5 0 0,0 40,22Q24,25 8,22Z"
    front = solid(shell, "#F2C46E", ellipse(22, 25, 17, 10), ellipse(14, 26.5, 2.6, 0.9, 30), 0.16)
    front += dots([(14, 27), (20, 31), (27, 29), (32, 26), (24, 25.4), (17, 24), (30, 32)], 0.5, "#C98A44", 0.7)
    return kind(under, [fixed(front)], [(14, 23.6, 0.26), (34, 23.6, 0.26), (24, 23.4, 0.26)], (24, 24.4, 0.34))


def skewer():
    """Kebabs and skewers: foods threaded on a stick across a plate."""
    under = plate_layers()
    under.append(fixed(bar(6, 37, 42, 27.5, 1.1, "#D9B27A") + flat(circle(42, 27.5, 0.9), "#B9925A")))
    return kind(under, (), [(11.5, 38.6, 0.3), (19.2, 36.6, 0.3), (26.9, 34.6, 0.3), (34.6, 32.6, 0.3)])


KINDS = {
    "soup": soup, "curry": curry, "grain": grain, "salad": salad, "plate": plate, "omelette": omelette,
    "noodles": noodles, "pancakes": pancakes, "drink": drink, "cupcake": cupcake, "bake": bake, "jar": jar,
    "cookies": cookies, "cake": cake, "bars": bars, "donut": donut, "candy": candy, "pie": pie, "dessert": dessert,
    "bread": bread, "pizza": pizza, "sandwich": sandwich, "taco": taco, "skewer": skewer,
}
