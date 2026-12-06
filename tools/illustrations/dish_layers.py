"""The dish pictures, split into layers the app stacks at runtime.

For each kind of dish the app draws, bottom to top:
  back   fixed colours (shadow, the inside of a bowl, a plate, a glass)
  fill   drawn in white and greys; the app multiplies it by the dish's colour (soup, curry, juice...)
  mid    fixed colours drawn over the fill (salad leaves, noodles, foam)
  the recipe's foods, shrunk, at the slots listed here: (x, y, scale), the food's base point at (x, y)
  front  fixed colours over everything (the outside of a bowl, a glass's shine)
The hero slot is for the main food of a plated dish (meat, fish, eggs, tofu).
"""
from geom import circle, ellipse, rrect, poly, leaf, stroke_line, rot, shade, tint, f
from style import *
from dishes import PLATE, PLATE_RIM, BOWL_OUT, BOWL_IN, dish_shadow, swirl

WHITE_FILL = "#FFFFFF"
SHADE_FILL = "#D2D2D2"     # the fill's shaded part, multiplied by the dish colour
SPOT_FILL = "#B8B8B8"


def _plate():
    out = dish_shadow(20)
    out += flat(ellipse(24, 34.5, 21, 7.6), shade(PLATE_RIM, 0.12))
    out += flat(ellipse(24, 33.5, 21, 7.6), PLATE_RIM)
    out += flat(ellipse(24, 33.2, 16, 5.4), PLATE)
    return out


RIM_Y = 25


def _bowl_back():
    return dish_shadow(15) + flat(ellipse(24, RIM_Y, 17, 5), BOWL_IN)


def _bowl_front():
    cx = 24
    body = f"M{cx - 17},{RIM_Y}A17,5 0 0,0 {cx + 17},{RIM_Y}C{cx + 17},{RIM_Y + 11} {cx + 9},{41} {cx},{41}C{cx - 9},{41} {cx - 17},{RIM_Y + 11} {cx - 17},{RIM_Y}Z"
    out = flat(body, BOWL_OUT)
    out += [("clip", body, [("p", FULL + ellipse(cx - 4, RIM_Y + 2, 17, 14), shade(BOWL_OUT, 0.2), 1.0, "eo"),
                            ("p", ellipse(cx - 10, RIM_Y + 6, 1.4, 3.5, 25), WHITE, 0.3)])]
    out += flat(rrect(cx - 6, 40.2, 12, 1.8, 0.9), shade(BOWL_OUT, 0.3))
    return out


def _surface():
    return ellipse(24, RIM_Y + 0.6, 15.6, 4.1)


def _mound(h=5.5):
    cx = 24
    return f"M{cx - 15.5},{RIM_Y + 1}C{cx - 13},{RIM_Y - h * 1.5} {cx + 13},{RIM_Y - h * 1.5} {cx + 15.5},{RIM_Y + 1}Z"


def soup():
    d = _surface()
    fill = flat(d, WHITE_FILL) + [("clip", d, [("p", FULL + ellipse(22, RIM_Y - 0.6, 15, 4), SHADE_FILL, 0.6, "eo")])]
    return dict(back=_bowl_back(), fill=fill, mid=[], front=_bowl_front(),
                slots=[(15, 27, 0.27), (30, 26.5, 0.27), (24, 23.5, 0.27)], hero=None)


def cream_swirl():
    return swirl(22, 25.5)


def curry():
    d = _surface()
    chunks = "".join(rrect(x - 1.8, y - 1.2, 3.6, 2.6, 1) for x, y in ((14, 25), (19, 27), (27, 24), (31, 26.5), (23, 26.5), (18, 23.5)))
    fill = flat(d, SHADE_FILL) + [("clip", d, [("p", chunks, WHITE_FILL, 1.0)])]
    return dict(back=_bowl_back(), fill=fill, mid=[], front=_bowl_front(),
                slots=[(26, 26, 0.27), (16, 26.5, 0.27), (31, 24.5, 0.27)], hero=None)


def grain():
    from pantry import grain_texture
    m = _mound()
    tex = grain_texture(cx=24, top=26, mound=6, n=36, rx=1.0, ry=0.45)
    fill = flat(m, WHITE_FILL) + [("clip", m, [("p", tex, SPOT_FILL, 0.55),
                                              ("p", FULL + ellipse(21, RIM_Y - 3.8, 14, 6.6), SHADE_FILL, 0.8, "eo")])]
    return dict(back=_bowl_back(), fill=fill, mid=[], front=_bowl_front(),
                slots=[(16, 24.5, 0.3), (31, 24.5, 0.28), (24, 22, 0.32)], hero=(24, 23, 0.45))


def salad():
    greens = "#5FAE4A"
    mid = flat(_mound(2), "#4E9A3E")
    for i, (x, deg) in enumerate(((12, -60), (16, -30), (21, -10), (26, 10), (31, 30), (35, 60), (19, -45), (29, 45))):
        mid += flat(leaf(x, 27, 9, 3.6, deg), [greens, shade(greens, 0.15), tint(greens, 0.15)][i % 3])
    return dict(back=_bowl_back(), fill=None, mid=mid, front=_bowl_front(),
                slots=[(15, 25.5, 0.27), (24, 23, 0.27), (32, 25.5, 0.27), (20, 27.5, 0.27)], hero=None)


def plate():
    return dict(back=_plate(), fill=None, mid=[], front=[],
                slots=[(13.5, 35, 0.28), (34.5, 35, 0.28), (24, 37.5, 0.28)], hero=(24, 36.5, 0.72))


def omelette():
    d = "M8,34C9,26 18,23 26,24C34,25 40,29 39,34Q24,38 8,34Z"
    fill = flat(d, WHITE_FILL) + [("clip", d, [("p", FULL + ellipse(23, 30, 15, 6), SHADE_FILL, 1.0, "eo"),
                                              ("p", stroke_line(10, 34, 38, 33.5, 1.2), SPOT_FILL, 0.8)])]
    mid = [("p", ellipse(16, 28, 3, 0.9, -15), WHITE, 0.42)]
    return dict(back=_plate(), fill=fill, mid=mid, front=[],
                slots=[(31, 37, 0.26), (14, 37, 0.26), (23, 29.5, 0.24)], hero=None)


def noodles():
    nest = ellipse(24, 31.5, 12, 5.5)
    wv = "".join(stroke_line(13 + i * 2.2, 27.5, 15 + i * 2.2, 35, 0.6) for i in range(10))
    back = _plate() + flat(nest, "#EBC26A") + [("clip", nest, [("p", wv, "#C99A4A", 0.6)])]
    fill = flat(ellipse(24, 30, 6, 2.6), WHITE_FILL) + [("clip", ellipse(24, 30, 6, 2.6), [("p", FULL + ellipse(23, 29.4, 5.6, 2.2), SHADE_FILL, 1.0, "eo")])]
    return dict(back=back, fill=fill, mid=[], front=[],
                slots=[(21, 32, 0.32), (29, 31.5, 0.32), (16, 35, 0.3), (32, 35.5, 0.3)], hero=None)


def pancakes():
    back = _plate()
    for i in range(4):
        y = 33 - i * 3.2
        back += flat(ellipse(24, y + 1.4, 12, 3.4), "#C98A44")
        back += flat(ellipse(24, y, 12, 3.4), "#E9B76A")
    syrup = "M14,23C16,21 32,21 34,23C34,26 31,27 30,29C29,27 28,26 25,26.5C22,27 21,30 19,29C19,27 14,26 14,23Z"
    fill = flat(syrup, WHITE_FILL)
    mid = flat(rrect(21, 20.5, 6, 3, 1), "#F6DC86")
    return dict(back=back, fill=fill, mid=mid, front=[],
                slots=[(30.5, 24, 0.25), (17, 24.5, 0.25), (35, 37, 0.25), (12.5, 37, 0.25)], hero=None)


def drink():
    cx = 24
    d = f"M{cx - 9},{11}H{cx + 9}L{cx + 7},{39}Q{cx + 6.8},{41} {cx + 5},{41}H{cx - 5}Q{cx - 6.8},{41} {cx - 7},{39}Z"
    back = dish_shadow(9) + bar(cx + 2, 30, cx + 7, 3, 1.6, "#E2442F") + flat(d, GLASS)
    fill = [("clip", d, [("p", "M0,15H48V48H0Z", WHITE_FILL, 1.0)])]
    mid = [("clip", d, [("p", "M0,15H48V18H0Z", WHITE, 0.5), ("p", f"M{cx + 4},0H48V48H{cx + 4}Z", INK, 0.08),
                        ("p", rrect(cx - 7.4, 17, 1.4, 20, 0.7), WHITE, 0.5)])]
    return dict(back=back, fill=fill, mid=mid, front=[],
                slots=[(cx + 8.5, 15, 0.3), (cx - 6, 14.5, 0.22)], hero=None)


def cupcake():
    cx = 24
    cup = f"M{cx - 10},{27}H{cx + 10}L{cx + 8},{41}H{cx - 8}Z"
    back = dish_shadow(10) + flat(cup, "#E2442F")
    back += [("clip", cup, [("p", "".join(rrect(cx - 10 + i * 3.4, 27, 1.2, 15, 0) for i in range(7)), WHITE, 0.25),
                            ("p", f"M{cx + 3},0H48V48H{cx + 3}Z", INK, 0.1)])]
    fr = (f"M{cx - 12},{28}C{cx - 14},{23} {cx - 9},{20} {cx - 7},{20}C{cx - 7},{15} {cx - 1},{13} {cx + 1},{15}"
          f"C{cx + 4},{12} {cx + 9},{15} {cx + 8},{19}C{cx + 13},{19} {cx + 14},{25} {cx + 12},{28}Z")
    fill = flat(fr, WHITE_FILL) + [("clip", fr, [("p", FULL + ellipse(cx - 2, 21, 13, 9), SHADE_FILL, 1.0, "eo")])]
    mid = [("p", ellipse(cx - 6, 21, 2.6, 1.2, -20), WHITE, 0.42)]
    return dict(back=back, fill=fill, mid=mid, front=[], slots=[(cx + 1, 18, 0.3)], hero=None)


def bake():
    """A baking dish seen from the front: pies, casseroles, lasagne, bread, bakes."""
    cx = 24
    body = f"M{cx - 19},{29}A19,6 0 0,0 {cx + 19},{29}L{cx + 16},{39}Q{cx + 15},{41} {cx + 12},{41}H{cx - 12}Q{cx - 15},{41} {cx - 16},{39}Z"
    back = dish_shadow(18) + flat(ellipse(cx, 29, 19, 6), shade("#E2442F", 0.25))
    top = ellipse(cx, 29, 16.5, 4.8)
    fill = flat(top, WHITE_FILL) + [("clip", top, [("p", FULL + ellipse(cx - 2, 28, 16, 4.4), SHADE_FILL, 1.0, "eo"),
                                                  ("p", "".join(circle(x, y, 1.2) for x, y in ((15, 28), (22, 30.5), (29, 27.5), (33, 30), (19, 31.5))), SPOT_FILL, 0.7)])]
    front = flat(body, "#E2442F") + [("clip", body, [("p", f"M{cx + 8},0H48V48H{cx + 8}Z", INK, 0.12),
                                                     ("p", rrect(cx - 15, 31, 2, 7, 1), WHITE, 0.3)])]
    front += flat(rrect(cx - 23, 29.5, 5, 2.6, 1.3) + rrect(cx + 18, 29.5, 5, 2.6, 1.3), shade("#E2442F", 0.1))
    return dict(back=back, fill=fill, mid=[], front=front,
                slots=[(16, 29.5, 0.27), (31, 29.5, 0.27), (24, 27.5, 0.27)], hero=None)


def jar():
    """Sauces, dressings, jams, dips, doughs, spice mixes."""
    w, top, x = 18, 17, 24 - 9
    body = rrect(x, top, w, 41 - top, 4)
    back = dish_shadow(13) + flat(body, GLASS)
    fill = [("clip", body, [("p", f"M0,{top + 4}H48V48H0Z", WHITE_FILL, 1.0), ("p", f"M{24 + w * 0.22},0H48V48H{24 + w * 0.22}Z", SHADE_FILL, 1.0)])]
    lid = rrect(x - 0.8, top - 5.5, w + 1.6, 6, 1.6)
    mid = [("p", rrect(x + 2.2, top + 3, 1.6, 41 - top - 8, 0.8), WHITE, 0.45)] + flat(lid, LID)
    mid += [("clip", lid, [("p", "".join(rrect(x + i * 2.4, top - 5.5, 0.9, 6, 0) for i in range(1, 9)), INK, 0.08),
                           ("p", f"M{24 + w * 0.25},0H48V48H{24 + w * 0.25}Z", INK, 0.14)])]
    return dict(back=back, fill=fill, mid=mid, front=[], slots=[(34, 42, 0.36), (14, 42, 0.32)], hero=None)


KINDS = {
    "soup": soup, "curry": curry, "grain": grain, "salad": salad, "plate": plate, "omelette": omelette,
    "noodles": noodles, "pancakes": pancakes, "drink": drink, "cupcake": cupcake, "bake": bake, "jar": jar,
}
