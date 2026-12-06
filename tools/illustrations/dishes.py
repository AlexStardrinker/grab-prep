"""Dish pictures: a vessel for the kind of dish, filled in the colour of the dish, topped with its main foods.

Each builder takes the toppings as drawings (from spec.S) so any recipe can be composed from its own foods.
"""
import math
from geom import circle, ellipse, rrect, poly, leaf, stroke_line, rot, shade, tint, mix, f
from style import *
from produce import translate, scale_items

PLATE = "#F3EEE6"
PLATE_RIM = "#E6DED2"
BOWL_OUT = "#2F8A57"     # basil glaze outside, ties dishes to the app
BOWL_IN = "#F7F1E6"


def top(food, x, y, k=0.3):
    """Place a food drawing (built around 24,28, sitting on y 42) with its base at (x, y)."""
    items = food[0] if isinstance(food, tuple) else food
    return translate(scale_items(items, k, 24, 42), x - 24, y - 42)


def dish_shadow(w=19, y=42.5):
    return [("p", ellipse(24, y, w, 2.6), INK, 0.10)]


def plate(toppings_fn, rim=PLATE_RIM, face=PLATE):
    out = dish_shadow(20)
    out += flat(ellipse(24, 34.5, 21, 7.6), shade(rim, 0.12))
    out += flat(ellipse(24, 33.5, 21, 7.6), rim)
    out += flat(ellipse(24, 33.2, 16, 5.4), face)
    out += toppings_fn()
    return out


def bowl(surface, toppings_fn, outside=BOWL_OUT, mound=0.0, texture=None, tex_col=None):
    cx, rim_y = 24, 25
    out = dish_shadow(15)
    inner = ellipse(cx, rim_y, 17, 5)
    out += flat(inner, BOWL_IN)
    if mound:
        m = f"M{cx - 15.5},{rim_y + 1}C{cx - 13},{rim_y - mound * 1.5} {cx + 13},{rim_y - mound * 1.5} {cx + 15.5},{rim_y + 1}Z"
        out += flat(m, surface)
        kids = []
        if texture:
            kids.append(("p", texture, tex_col or shade(surface, 0.2), 0.8))
        kids.append(("p", FULL + ellipse(cx - 3, rim_y - mound * 0.7, 14, mound * 1.2), shade(surface, 0.14), 1.0, "eo"))
        out.append(("clip", m, kids))
    else:
        out += flat(ellipse(cx, rim_y + 0.6, 15.6, 4.1), surface)
        if texture:
            out += [("clip", ellipse(cx, rim_y + 0.6, 15.6, 4.1), [("p", texture, tex_col or tint(surface, 0.4), 0.8)])]
    out += toppings_fn()
    body = f"M{cx - 17},{rim_y}A17,5 0 0,0 {cx + 17},{rim_y}C{cx + 17},{rim_y + 11} {cx + 9},{41} {cx},{41}C{cx - 9},{41} {cx - 17},{rim_y + 11} {cx - 17},{rim_y}Z"
    out += flat(body, outside)
    out += [("clip", body, [("p", FULL + ellipse(cx - 4, rim_y + 2, 17, 14), shade(outside, 0.2), 1.0, "eo"),
                            ("p", ellipse(cx - 10, rim_y + 6, 1.4, 3.5, 25), WHITE, 0.3)])]
    out += flat(rrect(cx - 6, 40.2, 12, 1.8, 0.9), shade(outside, 0.3))
    return out


def swirl(cx, cy, col=WHITE, alpha=0.75):
    return [("p", f"M{cx - 6},{cy}C{cx - 6},{cy - 3} {cx + 5},{cy - 3} {cx + 5},{cy}C{cx + 5},{cy + 2} {cx - 2},{cy + 2} {cx - 2},{cy}"
                  f"C{cx - 2},{cy - 1} {cx + 2},{cy - 1} {cx + 2},{cy}L{cx + 3},{cy}C{cx + 3},{cy - 1.8} {cx - 3},{cy - 1.8} {cx - 3},{cy}"
                  f"C{cx - 3},{cy + 3} {cx + 6},{cy + 3} {cx + 6},{cy}C{cx + 6},{cy - 4} {cx - 7},{cy - 4} {cx - 7},{cy}Z", col, alpha)]


def soup(colour, toppings, cream=True):
    def tops():
        out = swirl(22, 25.5) if cream else []
        slots = [(15, 27), (30, 26.5), (24, 23.5)]
        for food, (x, y) in zip(toppings, slots):
            out += top(food, x, y, 0.27)
        return out
    return bowl(colour, tops)


def curry(colour, chunk, toppings):
    chunks = "".join(rrect(x - 1.8, y - 1.2, 3.6, 2.6, 1) for x, y in ((14, 25), (19, 27), (27, 24), (31, 26.5), (23, 26.5), (18, 23.5)))
    def tops():
        out = []
        for food, (x, y) in zip(toppings, [(26, 26), (16, 26.5), (31, 24.5)]):
            out += top(food, x, y, 0.27)
        return out
    return bowl(colour, tops, texture=chunks, tex_col=chunk)


def rice_bowl(rice, toppings, grains="#E3DCCF"):
    from pantry import grain_texture
    tex = grain_texture(cx=24, top=26, mound=6, n=36, rx=1.0, ry=0.45)
    def tops():
        out = []
        for food, (x, y, k) in zip(toppings, [(16, 24.5, 0.3), (31, 24.5, 0.28), (24, 23, 0.5)]):
            out += top(food, x, y, k)
        return out
    return bowl(rice, tops, mound=5.5, texture=tex, tex_col=grains)


def salad(toppings, greens="#5FAE4A"):
    def tops():
        out = []
        for i, (x, deg) in enumerate(((12, -60), (16, -30), (21, -10), (26, 10), (31, 30), (35, 60), (19, -45), (29, 45))):
            out += flat(leaf(x, 27, 9, 3.6, deg), [greens, shade(greens, 0.15), tint(greens, 0.15)][i % 3])
        slots = [(15, 25.5), (24, 23), (32, 25.5), (20, 27.5), (28, 27.5)]
        for food, (x, y) in zip(toppings, slots):
            out += top(food, x, y, 0.27)
        return out
    return bowl("#4E9A3E", tops, mound=2)


def plated(hero, sides, hero_k=0.72):
    def tops():
        out = []
        for food, (x, y) in zip(sides, [(13.5, 35), (34.5, 35), (24, 37.5)]):
            out += top(food, x, y, 0.28)
        out += top(hero, 24, 36.5, hero_k)
        return out
    return plate(tops)


def omelette(colour="#F4CF5A", toppings=()):
    def tops():
        d = "M8,34C9,26 18,23 26,24C34,25 40,29 39,34Q24,38 8,34Z"
        out = solid(d, colour, ellipse(23, 30, 15, 6), ellipse(16, 28, 3, 0.9, -15), 0.15)
        out += flat(stroke_line(10, 34, 38, 33.5, 1.2), shade(colour, 0.2), 0.7)
        out += dots([(16, 29.5), (22, 27.5), (30, 29), (26, 31)], 0.8, "#3E8A48", 0.9)
        for food, (x, y) in zip(toppings, [(31, 37), (14, 37)]):
            out += top(food, x, y, 0.26)
        return out
    return plate(tops)


def noodle_plate(sauce, toppings):
    def tops():
        nest = ellipse(24, 31.5, 12, 5.5)
        out = flat(nest, "#EBC26A")
        waves = "".join(f"M{12 + i * 2.2},{28}Q{14 + i * 2.2},{31.5} {12 + i * 2.2},{35}" for i in range(11))
        wv = "".join(stroke_line(13 + i * 2.2, 27.5, 15 + i * 2.2, 35, 0.6) for i in range(10))
        out += [("clip", nest, [("p", wv, "#C99A4A", 0.6), ("p", ellipse(24, 30, 6, 2.6), sauce, 1.0)])]
        for food, (x, y) in zip(toppings, [(21, 32), (29, 31.5), (16, 35), (32, 35.5)]):
            out += top(food, x, y, 0.32)
        return out
    return plate(tops)


def drink(colour, toppings, foam=None):
    cx = 24
    out = dish_shadow(9)
    d = f"M{cx - 9},{11}H{cx + 9}L{cx + 7},{39}Q{cx + 6.8},{41} {cx + 5},{41}H{cx - 5}Q{cx - 6.8},{41} {cx - 7},{39}Z"
    kids = [("p", "M0,15H48V48H0Z", colour, 1.0), ("p", "M0,15H48V18H0Z", foam or tint(colour, 0.45), 1.0),
            ("p", f"M{cx + 4},0H48V48H{cx + 4}Z", INK, 0.08), ("p", rrect(cx - 7.4, 17, 1.4, 20, 0.7), WHITE, 0.5)]
    out += bar(cx + 2, 30, cx + 7, 3, 1.6, "#E2442F")
    out += [("p", d, GLASS, 1.0), ("clip", d, kids)]
    for food, (x, y, k) in zip(toppings, [(cx + 8.5, 15, 0.3), (cx + 3, 13, 0.2)]):
        out += top(food, x, y, k)
    return out


def cupcake(frosting, toppings, case="#E2442F"):
    cx = 24
    out = dish_shadow(10)
    cup = f"M{cx - 10},{27}H{cx + 10}L{cx + 8},{41}H{cx - 8}Z"
    out += flat(cup, case)
    out += [("clip", cup, [("p", "".join(rrect(cx - 10 + i * 3.4, 27, 1.2, 15, 0) for i in range(7)), WHITE, 0.25),
                           ("p", f"M{cx + 3},0H48V48H{cx + 3}Z", INK, 0.1)])]
    fr = (f"M{cx - 12},{28}C{cx - 14},{23} {cx - 9},{20} {cx - 7},{20}C{cx - 7},{15} {cx - 1},{13} {cx + 1},{15}"
          f"C{cx + 4},{12} {cx + 9},{15} {cx + 8},{19}C{cx + 13},{19} {cx + 14},{25} {cx + 12},{28}Z")
    out += solid(fr, frosting, ellipse(cx - 2, 21, 13, 9), ellipse(cx - 6, 21, 2.6, 1.2, -20), 0.12)
    for food, (x, y, k) in zip(toppings, [(cx + 1, 18, 0.3)]):
        out += top(food, x, y, k)
    return out


def pancakes(toppings, syrup="#C2741F"):
    def tops():
        out = []
        for i in range(4):
            y = 33 - i * 3.2
            out += flat(ellipse(24, y + 1.4, 12, 3.4), "#C98A44")
            out += flat(ellipse(24, y, 12, 3.4), "#E9B76A")
        out += flat(f"M14,23C16,21 32,21 34,23C34,26 31,27 30,29C29,27 28,26 25,26.5C22,27 21,30 19,29C19,27 14,26 14,23Z", syrup, 0.9)
        out += flat(rrect(21, 20.5, 6, 3, 1), "#F6DC86")
        for food, (x, y) in zip(toppings, [(30.5, 24), (17, 24.5), (35, 37), (12.5, 37)]):
            out += top(food, x, y, 0.25)
        return out
    return plate(tops)


def fried_egg():
    """A fried egg seen from above, as a topping (built around 24,28 sitting on 42)."""
    d = "M10,38C8,33 13,30 17,31C19,27 27,27 30,30C35,29 40,33 37,37C35,41 13,41 10,38Z"
    out = flat(d, "#FFFDF8") + [("clip", d, [("p", FULL + ellipse(23, 34, 14, 5), "#E9E2D6", 1.0, "eo")])]
    out += ball(24, 34.5, 4.5, "#F2B233", 0.18)
    return out, 14
