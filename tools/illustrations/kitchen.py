"""Dairy, eggs, meat, fish, bread and grains, sweets, nuts and drinks."""
import math
from geom import circle, ellipse, rrect, poly, leaf, stroke_line, rot, shade, tint, mix, f
from style import *
from produce import translate, scale_items


# ------------------------------------------------------------------ dairy and eggs

def eggs():
    out = solid(ellipse(29, 31, 7.6, 9.6, 12), "#F1DFC4", lit_ellipse(29, 31, 7.6, 9.6, 12), ellipse(26.5, 26, 1.6, 2.6, 12), 0.15)
    out += solid(ellipse(18.5, 34, 7.2, 9, -18), "#F7EBDA", lit_ellipse(18.5, 34, 7.2, 9, -18), ellipse(16, 29.5, 1.5, 2.5, -18), 0.13)
    return out, 13


def egg_whole():
    return eggs()


def cheese_wedge(col="#F2C14E", rind=None, holes=True, veins=None):
    top = f"M10,29L33,20L38,27L15,35Z"
    front = f"M15,35L38,27V37L15,41Z"
    side = f"M10,29L15,35V41L10,36Z"
    out = flat(side, shade(col, 0.22)) + flat(front, shade(col, 0.1)) + flat(top, tint(col, 0.15))
    if rind:
        out += flat(f"M33,20L38,27V37L37,36.3V27.5L32.2,21Z", rind) + flat(f"M10,29L15,35V41L10,36Z", rind, 0.0)
    if holes:
        out += [("clip", front, [("p", circle(21, 36, 1.6) + circle(29, 32.5, 2.2) + circle(34, 34, 1.2), shade(col, 0.3), 0.6)])]
        out += [("clip", top, [("p", ellipse(22, 28, 2.2, 1.2, -20) + ellipse(30, 25, 1.4, 0.8, -20), shade(col, 0.25), 0.6)])]
    if veins:
        v = stroke_line(18, 37, 24, 33, 0.8) + stroke_line(27, 35, 33, 31, 0.8) + stroke_line(20, 29, 27, 25, 0.8) + stroke_line(24, 31, 30, 28, 0.7)
        out += [("clip", front + top, [("p", v, veins, 0.75)])]
    return out, 14


def cheese_block(col="#F2A23A", rind=None):
    top = "M12,24L30,19L37,23L19,28Z"
    front = "M19,28L37,23V36L19,41Z"
    side = "M12,24L19,28V41L12,37Z"
    out = flat(side, shade(col, 0.2)) + flat(front, shade(col, 0.08)) + flat(top, tint(col, 0.15))
    if rind:
        out += flat("M12,24L19,28V41L12,37Z", rind)
    return out, 14


def mozzarella():
    out = ball(21, 31, 9.5, "#FBF7EE", 0.1)
    out += ball(32, 34, 6, "#F7F2E6", 0.1)
    out += leafy(28, 22, 8, 3.5, 40, BASIL)
    return out, 14


def brie(col="#F4E6C8", rind="#F7F3EA"):
    cx, cy = 24, 32
    out = flat(ellipse(cx, cy + 3, 14, 5), shade(rind, 0.12))
    out += flat(rrect(cx - 14, cy - 2, 28, 5, 0), shade(rind, 0.12))
    out += flat(ellipse(cx, cy - 2, 14, 5), rind)
    # a cut wedge removed shows the inside
    out += flat(poly([(cx, cy - 2), (cx + 10, cy + 1.6), (cx + 10, cy + 6.5), (cx, cy + 3)]), col)
    out += flat(poly([(cx, cy - 2), (cx + 13.6, cy - 3.2), (cx + 10, cy + 1.6)]), tint(rind, 0.2))
    return out, 15


def goat_cheese():
    out = solid(rrect(10, 26, 26, 12, 6), "#FBF8F1", rrect(9, 24, 26, 12, 6), None, 0.1)
    out += flat(ellipse(36, 32, 3.2, 6), "#F1ECE0")
    out += dots([(14, 29), (19, 31), (24, 28.5), (29, 31)], 0.6, "#D9D2C2")
    return out, 14


def feta():
    out = cheese_block("#FBF8EF")
    out = out[0]
    out += dots([(23, 30), (28, 28), (33, 30), (25, 35), (31, 33)], 0.5, "#D9D2C2")
    out += flat(rrect(30, 35, 5, 4, 1) + rrect(36, 37, 4, 3.5, 1), "#F4EFE3")
    return out, 15


def paneer():
    out = []
    for x, y in ((14, 32), (24, 32), (19, 24)):
        t = f"M{x - 5},{y - 2}L{x},{y - 4.5}L{x + 6},{y - 2}L{x + 1},{y + 0.5}Z"
        out += flat(f"M{x - 5},{y - 2}L{x + 1},{y + 0.5}V{y + 7}L{x - 5},{y + 4.5}Z", "#E6DAC0")
        out += flat(f"M{x + 1},{y + 0.5}L{x + 6},{y - 2}V{y + 4.5}L{x + 1},{y + 7}Z", "#D2C4A6")
        out += flat(t, "#FBF7EE")
    return translate(out, 5, 2), 14


def halloumi():
    out = []
    for i, (x, y) in enumerate(((17, 34), (24, 28))):
        d = rrect(x - 8, y - 4, 18, 8, 2)
        out += flat(d, "#F2E6CC")
        out += [("clip", d, [("p", "".join(stroke_line(x - 6 + k * 4.5, y - 4, x - 9 + k * 4.5, y + 4, 1.2) for k in range(5)), "#B98A4E", 0.7)])]
    return out, 14


def parmesan():
    out, w = cheese_wedge("#F2D58A", rind="#C99A4E", holes=False)
    out += dots([(22, 34), (27, 32), (31, 33.5), (24, 37), (19, 26.5)], 0.45, "#D9B865")
    return out, w


def butter():
    out = flat("M7,33L28,25L41,30L20,38Z", "#F2E9DC")  # paper
    top = "M11,30L28,24L36,27.5L19,33.5Z"
    front = "M19,33.5L36,27.5V32L19,38Z"
    side = "M11,30L19,33.5V38L11,34.5Z"
    out += flat(side, "#E9C25A") + flat(front, "#F2CE62") + flat(top, "#F8DD84")
    out += flat("M28,24L36,27.5V32L30,34L41,30L28,25Z", "#E3D8C6", 0.0)
    return out, 15


def block(col, cubes=False):
    top = "M11,27L28,21L37,25L20,31Z"
    front = "M20,31L37,25V34L20,40Z"
    side = "M11,27L20,31V40L11,36Z"
    return flat(side, shade(col, 0.26)) + flat(front, shade(col, 0.13)) + flat(top, tint(col, 0.2)), 14


def tofu():
    out = []
    for x, y in ((15, 31), (27, 31), (21, 22)):
        t = f"M{x - 6},{y - 2}L{x},{y - 5}L{x + 6},{y - 2}L{x},{y + 1}Z"
        out += flat(f"M{x - 6},{y - 2}L{x},{y + 1}V{y + 8}L{x - 6},{y + 5}Z", "#E0D8C6")
        out += flat(f"M{x},{y + 1}L{x + 6},{y - 2}V{y + 5}L{x},{y + 8}Z", "#CBC2AE")
        out += flat(t, "#FBF9F3")
    return translate(out, 3, 2), 14


def jug(col, liquid, spout=True):
    col = "#9AB8D9" if col == "#E6EEF2" else col
    cx = 22
    d = f"M{cx - 8},{17}H{cx + 8}L{cx + 10},{38}Q{cx + 10},{41} {cx + 7},{41}H{cx - 7}Q{cx - 10},{41} {cx - 10},{38}Z"
    out = [("p", d, col, 1.0), ("clip", d, [("p", f"M0,22H48V48H0Z", liquid, 1.0), ("p", f"M{cx + 4},0H48V48H{cx + 4}Z", INK, 0.1)])]
    out += flat(poly([(cx - 8, 17), (cx - 12, 15), (cx - 7.5, 20)]), col)
    out += flat(f"M{cx + 9},{21}C{cx + 16},{21} {cx + 16},{33} {cx + 9.8},{33}V{30}C{cx + 13},{30} {cx + 13},{24} {cx + 9.3},{24}Z", col)
    out += flat(rrect(cx - 7, 19, 1.4, 17, 0.7), WHITE, 0.4)
    return out, 12


def ice_cream():
    cx = 24
    cone = f"M{cx - 7.5},{24}L{cx},{41}L{cx + 7.5},{24}Z"
    out = flat(cone, "#D9A05A")
    grid = "".join(stroke_line(cx - 8 + k * 3, 23, cx + 2 + k * 3, 41, 0.6) + stroke_line(cx + 8 - k * 3, 23, cx - 2 - k * 3, 41, 0.6) for k in range(5))
    out += [("clip", cone, [("p", grid, "#B97F3E", 0.7), ("p", f"M{cx + 2},0H48V48H{cx + 2}Z", INK, 0.1)])]
    out += ball(cx, 19, 8, "#F6C9D2", 0.15)
    out += flat(f"M{cx - 8},{20}Q{cx - 6},{26} {cx - 3},{23}Q{cx},{27} {cx + 3},{23}Q{cx + 6},{26} {cx + 8},{20}Z", "#F6C9D2")
    out += flat(circle(cx + 1, 11.5, 2), TOMATO) + bar(cx + 1, 10, cx + 3, 6.5, 0.8, STEM)
    return out, 9


def whipped_cream():
    cx = 24
    out = []
    bowl_d = f"M{cx - 13},{31}H{cx + 13}C{cx + 13},{38} {cx + 7},{41} {cx},{41}C{cx - 7},{41} {cx - 13},{38} {cx - 13},{31}Z"
    swirl = (f"M{cx - 11},{31}C{cx - 12},{26} {cx - 7},{25} {cx - 6},{25}C{cx - 6},{20} {cx - 1},{19} {cx},{19}"
             f"C{cx},{15} {cx + 2},{13} {cx + 3},{11}C{cx + 4},{15} {cx + 6},{18} {cx + 5},{21}C{cx + 9},{22} {cx + 10},{25} {cx + 8},{26}"
             f"C{cx + 12},{27} {cx + 12},{30} {cx + 11},{31}Z")
    out += solid(swirl, "#FFFDF8", ellipse(cx - 3, 22, 12, 12), None, 0.1)
    out += flat(stroke_line(cx - 9, 28, cx + 8, 27, 0.6) + stroke_line(cx - 4, 23.5, cx + 6, 23, 0.6), "#E2DCCF")
    out += flat(bowl_d, "#B8D8E0")
    out += [("clip", bowl_d, [("p", FULL + ellipse(cx - 3, 29, 15, 9), INK, 0.1, "eo")])]
    return out, 13


# ------------------------------------------------------------------ meat

def drumstick(col="#C9793F", bone="#F4EADB", raw=False):
    out = bar(29, 20, 37, 12, 3.2, bone)
    out += flat(circle(36.5, 10.5, 2.4) + circle(38.8, 13, 2.4), bone)
    d = f"M30,19C34,25 30,36 20,38C11,40 8,31 13,24C17,18 26,15 30,19Z"
    out += solid(d, col, ellipse(19, 26, 11, 10, -40), ellipse(15, 26, 2.8, 1.4, -50), 0.22)
    if not raw:
        out += [("clip", d, [("p", ellipse(23, 28, 5, 2.2, -40) + ellipse(17, 33, 3, 1.4, -40), tint(col, 0.25), 0.6)])]
    return out, 14


def chicken():
    return drumstick("#D99A54")


def turkey():
    cx = 24
    out = []
    for s in (-1, 1):
        out += bar(cx + s * 9, 30, cx + s * 14, 20, 3, "#F4EADB")
        out += flat(circle(cx + s * 14.5, 18.5, 1.8) + circle(cx + s * 13, 18, 1.8), "#F4EADB")
    body = f"M{cx - 13},{33}C{cx - 13},{22} {cx + 13},{22} {cx + 13},{33}C{cx + 13},{39} {cx - 13},{39} {cx - 13},{33}Z"
    out += flat(rrect(cx - 16, 36, 32, 4, 2), "#EAE0CF")
    out += solid(body, "#C7783A", ellipse(cx - 2, 29, 13, 8), ellipse(cx - 6, 27, 3.5, 1.5, -10), 0.2)
    for s in (-1, 1):
        out += solid(ellipse(cx + s * 9, 30.5, 4.5, 6, s * -35), "#B9682E", None)
    return out, 15


def duck():
    cx, cy = 24, 31
    d = f"M{cx - 13},{cy + 2}C{cx - 12},{cy - 8} {cx + 10},{cy - 9} {cx + 13},{cy}C{cx + 14},{cy + 6} {cx - 12},{cy + 9} {cx - 13},{cy + 2}Z"
    out = flat(d, "#B9532F")
    out += [("clip", d, [("p", f"M0,{cy + 0.5}H48V48H0Z", "#E07A6A", 1.0),
                         ("p", "".join(stroke_line(cx - 6 + k * 5, cy - 7, cx - 9 + k * 5, cy + 1, 0.8) for k in range(4)), "#8A3A1F", 0.6),
                         ("p", f"M0,{cy + 0.5}H48V{cy + 2}H0Z", "#F6E7D4", 1.0)])]
    return out, 14


def steak(col="#B8402F", fat="#F4E3D2", bone=False, marble=True):
    d = "M10,28C9,20 20,17 28,19C36,21 40,26 38,33C36,40 22,41 16,38C12,36 10,33 10,28Z"
    inner = "M12.5,28C12,22 20.5,20 27.5,21.5C34,23 37,27 35.5,32C34,37.5 22,38.5 17,36C14,34.5 12.7,32 12.5,28Z"
    out = solid(d, fat, None) + flat(inner, col)
    kids = [("p", FULL + ellipse(23, 27, 13, 8.5, 10), shade(col, 0.2), 1.0, "eo")]
    if marble:
        kids.append(("p", stroke_line(16, 27, 22, 25, 0.7) + stroke_line(25, 31, 31, 28, 0.7) + stroke_line(19, 33, 23, 32, 0.6), tint(col, 0.55), 0.7))
    out += [("clip", inner, kids)]
    if bone:
        out += flat(f"M28,22C30,26 30,30 27,34", "#000000", 0.0)
        out += bar(20, 26, 26, 30, 2.2, "#F4EADB")
    return out, 14


def beef():
    return steak()


def venison():
    return steak("#7E2A24", "#C98A6A", marble=False)


def pork():
    out, w = steak("#E79A8C", "#F7EADF")
    out += bar(31, 24, 39, 18, 3, "#F4EADB") + flat(circle(39, 17, 2.4), "#F4EADB")
    return out, w


def lamb():
    out = []
    for i, (dx, deg) in enumerate(((-6, -12), (6, 12))):
        cx = 24 + dx
        out += bar(cx + math.sin(math.radians(deg)) * 3, 27, cx + math.sin(math.radians(deg)) * 12, 12, 2.4, "#F4EADB")
        d = ellipse(cx, 32, 8, 7, deg)
        out += solid(d, "#C25A4A", None)
        out += [("clip", d, [("p", FULL + ellipse(cx - 0.5, 33, 6.5, 5.6, deg), "#F4E3D2", 1.0, "eo"), ("p", FULL + ellipse(cx - 2, 30, 8, 7, deg), INK, 0.12, "eo")])]
    return out, 15


def rabbit():
    return drumstick("#E3B48A")


def bacon():
    out = []
    for i, dy in enumerate((-6, 3)):
        top = 26 + dy
        d = f"M8,{top}Q14,{top - 4} 20,{top}T32,{top}T42,{top - 1}V{top + 7}Q36,{top + 3} 32,{top + 7}T20,{top + 7}T8,{top + 7}Z"
        out += flat(d, "#C9483A")
        out += [("clip", d, [("p", f"M0,{top + 1.5}H48V{top + 3.2}H0Z", "#F4D3C3", 1.0),
                             ("p", f"M0,{top + 5}H48V{top + 6}H0Z", "#F4D3C3", 0.8)])]
    return translate(out, -1, 2), 16


def ham():
    out = bar(29, 18, 36, 11, 3.2, "#F4EADB") + flat(circle(36, 10.5, 2.6) + circle(38, 12.5, 2.4), "#F4EADB")
    d = "M30,19C36,26 33,38 21,40C10,41 7,31 11,25C15,19 25,14 30,19Z"
    out += solid(d, "#E8907E", ellipse(19, 27, 12, 11, -40), None, 0.18)
    out += [("clip", d, [("p", ellipse(17, 31, 6.5, 6.5), "#F6B9A8", 1.0), ("p", ellipse(17, 31, 2, 2), "#F4EADB", 1.0),
                         ("p", FULL + "M7,10L40,10L40,48L7,48Z" + ellipse(20, 28, 12, 12), "#A9583F", 0.0, "eo")])]
    return out, 14


def sausage():
    out = []
    for i, (x, y, deg) in enumerate(((16, 30, -20), (31, 30, 20))):
        out += solid(ellipse(x, y, 9, 4.3, deg), "#B5573C", lit_ellipse(x, y, 9, 4.3, deg), ellipse(x - 3, y - 2, 3, 0.9, deg), 0.22)
    out += flat(circle(24, 31.5, 1.6), "#8A3F2A")
    out += solid(ellipse(24, 36.5, 11, 4.4), "#C2643F", lit_ellipse(24, 36.5, 11, 4.4), ellipse(20, 35, 3.5, 0.9), 0.22)
    return out, 15


def gravy_boat():
    cx = 23
    d = f"M{cx - 14},{25}C{cx - 6},{26} {cx + 4},{25} {cx + 13},{24}C{cx + 12},{34} {cx + 6},{37} {cx - 2},{37}C{cx - 9},{37} {cx - 12},{31} {cx - 14},{25}Z"
    out = flat(rrect(cx - 6, 37, 12, 4, 1.5), "#E3D8C6")
    out += solid(d, "#F4EEE4", ellipse(cx - 2, 26, 15, 9), None, 0.12)
    out += flat(ellipse(cx, 25.5, 12, 1.8), "#8A4F2E")
    out += flat(f"M{cx + 12},{26}C{cx + 18},{25} {cx + 18},{33} {cx + 10},{33}V{31}C{cx + 15},{31} {cx + 15},{27.5} {cx + 12.3},{28}Z", "#F4EEE4")
    out += flat(f"M{cx - 14},{25}C{cx - 15},{27} {cx - 13},{29} {cx - 11},{28}Z", "#8A4F2E")
    return out, 14


# ------------------------------------------------------------------ fish

def fish(col="#7FA7BF", belly="#D7E5EC", fin=None):
    fin = fin or shade(col, 0.15)
    cx, cy = 22, 30
    body = f"M{cx - 13},{cy}C{cx - 7},{cy - 9} {cx + 7},{cy - 9} {cx + 13},{cy}C{cx + 7},{cy + 8} {cx - 7},{cy + 8} {cx - 13},{cy}Z"
    out = flat(poly([(cx + 11, cy), (cx + 19, cy - 7), (cx + 17.5, cy), (cx + 19, cy + 7)]), fin)
    out += flat(poly([(cx - 3, cy - 6.3), (cx + 2, cy - 10), (cx + 6, cy - 6)]), fin)
    out += [("p", body, col, 1.0), ("clip", body, [("p", f"M0,{cy + 1}H48V48H0Z", belly, 1.0),
                                                  ("p", f"M{cx - 6},{cy - 10}Q{cx - 3},{cy} {cx - 6},{cy + 10}L{cx - 7.5},{cy + 10}Q{cx - 4.5},{cy} {cx - 7.5},{cy - 10}Z", shade(col, 0.25), 0.7),
                                                  ("p", ellipse(cx + 1, cy - 3.5, 7, 1.2), WHITE, 0.35)])]
    out += flat(circle(cx - 8.5, cy - 1.5, 1.5), INK) + flat(circle(cx - 8.9, cy - 1.9, 0.5), WHITE)
    return out, 15


def salmon():
    d = "M8,31C10,24 22,21 32,22C38,22.5 41,26 40,30C39,35 30,37 20,37C12,37 7,35 8,31Z"
    out = flat(d, "#F08A5D")
    lines = "".join(f"M{12 + k * 5},{23}Q{9 + k * 5},{30} {13 + k * 5},{38}" for k in range(6))
    lines = "".join(stroke_line(14 + k * 5, 23, 11 + k * 5, 30, 0.9) + stroke_line(11 + k * 5, 30, 14 + k * 5, 38, 0.9) for k in range(6))
    out += [("clip", d, [("p", lines, "#FBD3BE", 0.85), ("p", "M0,34H48V48H0Z", "#C9CDD2", 1.0), ("p", FULL + ellipse(23, 28, 16, 6.5, -4), INK, 0.08, "eo")])]
    return out, 16


def tuna_steak():
    out, w = steak("#B8405A", "#9A3048", marble=False)
    return out, w


def shrimp(col="#F08A6A"):
    cx, cy = 24, 29
    out = []
    segs = [(0, 10.5), (40, 10.5), (80, 10.5), (120, 10), (160, 9.2), (200, 8)]
    for i, (a, r) in enumerate(segs):
        x = cx + r * math.cos(math.radians(a - 90)) * 0.9
        y = cy + r * math.sin(math.radians(a - 90)) * 0.9
        out += solid(ellipse(x, y, 4.8 - i * 0.35, 3.6 - i * 0.25, a), col if i % 2 == 0 else shade(col, 0.07), None)
    out += flat(poly([(cx - 6, cy - 4), (cx - 13, cy - 8), (cx - 10, cy - 2), (cx - 13, cy + 2)]), shade(col, 0.15))
    out += flat(circle(cx + 3, cy - 10.5, 0.9), INK)
    out += bar(cx + 4, cy - 10, cx + 13, cy - 16, 0.5, shade(col, 0.2)) + bar(cx + 4, cy - 10, cx + 14, cy - 12, 0.5, shade(col, 0.2))
    return translate(out, 1, 2), 13


def crab():
    cx, cy = 24, 31
    col = "#E0533A"
    out = []
    for s in (-1, 1):
        for k in range(3):
            out += bar(cx + s * 8, cy + 1 + k * 2, cx + s * (14 + k), cy + 5 + k * 2.5, 1.6, shade(col, 0.1))
        out += bar(cx + s * 7, cy - 3, cx + s * 11, cy - 10, 2, col)
        out += solid(ellipse(cx + s * 12, cy - 13, 4, 3.2, s * 30), col, None)
        out += flat(poly([(cx + s * 12, cy - 13), (cx + s * 15.5, cy - 17), (cx + s * 15.5, cy - 13)]), WHITE)
    out += solid(ellipse(cx, cy, 11, 7.5), col, lit_ellipse(cx, cy, 11, 7.5), ellipse(cx - 5, cy - 3.5, 3, 1.2, -10))
    out += flat(circle(cx - 3, cy - 7.5, 1.4) + circle(cx + 3, cy - 7.5, 1.4), INK)
    return out, 15


def scallops():
    out = []
    for cx, cy in ((16, 33), (31, 33), (23.5, 26)):
        out += flat(ellipse(cx, cy + 2.5, 6.5, 2.5), "#E6D3B0")
        out += flat(rrect(cx - 6.5, cy - 2, 13, 4.5, 0), "#F3E6CC")
        out += flat(ellipse(cx, cy - 2, 6.5, 2.5), "#E3B36A")
    return out, 14


def clam(col="#D9C2A6"):
    cx, cy = 24, 30
    d = f"M{cx},{cy + 9}L{cx - 13},{cy}C{cx - 12},{cy - 11} {cx + 12},{cy - 11} {cx + 13},{cy}Z"
    ribs = "".join(stroke_line(cx, cy + 8, cx + k * 3.2, cy - 9, 0.9) for k in range(-4, 5))
    out = [("p", d, col, 1.0), ("clip", d, [("p", ribs, shade(col, 0.25), 0.45), ("p", FULL + circle(cx - 3, cy - 3, 12), shade(col, 0.15), 1.0, "eo")])]
    out += flat(rrect(cx - 4, cy + 7, 8, 3.5, 1.5), shade(col, 0.2))
    out = translate(out, 0, 1)
    return out, 13


def shellfish():
    m = mussel()
    return translate(clam()[0], -5, 2) + translate(m[0], 7, -2), 15


def mussel():
    d = "M14,37C10,30 18,18 30,15C34,14 36,17 33,22C29,30 24,38 14,37Z"
    out = solid(d, "#2E2B44", ellipse(20, 25, 12, 7, -50), ellipse(22, 23, 4, 0.9, -50), 0.25)
    return out, 12


def anchovies():
    out = []
    tin = rrect(8, 26, 32, 12, 4)
    out += flat(tin, "#C9C3BD") + flat(rrect(9.5, 27.5, 29, 9, 3), "#7A6A4A")
    for k in range(3):
        y = 29.5 + k * 2.6
        out += flat(ellipse(24, y, 13, 1.4), "#9AA6B4") + flat(ellipse(24, y - 0.4, 12, 0.6), "#C7D0D9")
    out += flat(f"M34,26C38,18 44,16 44,22C44,24 40,25 36,26Z", "#D9D3CC")
    return out, 16


def nori():
    d = poly([(10, 23), (34, 18), (38, 36), (14, 41)])
    out = flat(d, "#24352A")
    out += [("clip", d, [("p", "".join(stroke_line(8, 22 + k * 3.5, 40, 16 + k * 3.5, 0.5) for k in range(8)), "#3E5A44", 0.6)])]
    out += flat(poly([(14, 20), (31, 16.5), (34, 29), (17, 33)]), "#2E4434")
    return out, 14


# ------------------------------------------------------------------ bread and grains

def loaf(col="#D9934A"):
    d = "M8,33C8,22 14,18 24,18C34,18 40,22 40,33C40,38 38,40 35,40H13C10,40 8,38 8,33Z"
    out = solid(d, col, ellipse(22, 27, 17, 11), ellipse(15, 24, 3.5, 1.4, -20), 0.18)
    cuts = "".join(f"M{14 + k * 7},{21}Q{17 + k * 7},{24} {16 + k * 7},{30}" for k in range(3))
    out += [("clip", d, [("p", "".join(stroke_line(14 + k * 7, 21, 18 + k * 7, 28, 1.6) for k in range(3)), tint(col, 0.45), 0.9)])]
    return out, 16


def baguette():
    out, w = loaf()
    return out, w


def pita():
    out = solid(ellipse(24, 33, 15, 7), "#E6BE7E", ellipse(23, 32, 15, 6), None, 0.15)
    out += dots([(17, 31), (24, 30), (30, 32), (21, 35), (28, 35.5)], 0.9, "#C99A5B", 0.8)
    out += solid(ellipse(24, 28, 13, 5.5), "#EDCB8E", None)
    return out, 16


def tortillas():
    out = []
    for i in range(4):
        y = 37 - i * 2.4
        out += flat(ellipse(24, y, 15, 4.5), "#E9CF95" if i % 2 else "#E2C384")
    out += dots([(17, 29.5), (24, 28.5), (30, 30), (21, 31.5), (28, 31.6)], 0.8, "#C9A062", 0.9)
    return out, 16


def bun():
    out = solid("M9,30C9,19 39,19 39,30Z", "#D89A4E", ellipse(23, 26, 15, 6), ellipse(17, 24, 3, 1.2, -15), 0.18)
    out += dots([(15, 25), (20, 23), (25, 22.5), (30, 24), (33, 26.8), (22, 27), (28, 27.5), (17, 28)], 0.0, WHITE)
    out += [("p", "".join(ellipse(x, y, 0.9, 0.5, -20) for x, y in ((15, 25), (20, 23), (25, 22.5), (30, 24), (33, 26.8), (22, 27), (28, 27.5), (17, 28))), "#FBF3E2", 1.0)]
    out += flat(rrect(9, 30, 30, 3, 1.2), "#F3E1BE")
    out += solid("M9,33H39C39,38 35,40 31,40H17C13,40 9,38 9,33Z", "#C98A44", None)
    return out, 15


def pie_crust():
    out = flat(ellipse(24, 33, 16, 6), "#9AA6B0")
    out += flat("M8,31H40L37,38H11Z", "#9AA6B0")
    out += flat(ellipse(24, 31, 16, 5.5), "#E3B26A")
    out += flat(ellipse(24, 31, 13.5, 4.2), "#F1D49A")
    out += dots([(8 + k * 2.65, 31 + 4.9 * math.sin(math.pi * k / 12)) for k in range(13)], 1.2, "#D9A05A")
    return out, 16


def crackers():
    out = []
    for x, y, deg in ((20, 32, -8), (27, 26, 10)):
        d = rrect(x - 8, y - 6.5, 16, 13, 1.5)
        pts = [(x - 4 + i * 4, y - 3 + j * 3) for i in range(3) for j in range(3)]
        out += flat(d, "#E3B76E") + flat("".join(circle(px, py, 0.6) for px, py in pts), "#B9853E")
    return out, 13


def tortilla_chips():
    out = []
    for (a, b, c), col in ((((12, 38), (19, 22), (26, 37)), "#E7B54A"), (((22, 38), (34, 26), (38, 40)), "#EFC25A"), (((15, 30), (30, 18), (31, 33)), "#F2CB6A")):
        d = poly([a, b, c])
        out += flat(d, col) + [("clip", d, [("p", FULL + circle(b[0] - 3, b[1] + 6, 10), INK, 0.08, "eo")])]
    return out, 14


def croutons():
    out = []
    for x, y in ((15, 34), (25, 35), (34, 34), (20, 27), (30, 27)):
        out += flat(f"M{x - 4},{y - 2}L{x},{y - 4}L{x + 4},{y - 2}L{x},{y}Z", "#F1C67A")
        out += flat(f"M{x - 4},{y - 2}L{x},{y}V{y + 4}L{x - 4},{y + 2}Z", "#C98A44")
        out += flat(f"M{x},{y}L{x + 4},{y - 2}V{y + 2}L{x},{y + 4}Z", "#B5783A")
    return out, 15


def wonton_wrappers():
    out = []
    for i in range(4):
        out += flat(poly([(10 + i, 32 - i * 2), (24, 24 - i * 2), (38 - i, 32 - i * 2), (24, 40 - i * 2)]), "#F3E6C2" if i % 2 else "#EAD9AE")
    return out, 15


def crepe():
    d = "M8,38L24,16L40,38Q24,42 8,38Z"
    out = solid(d, "#EBC27A", ellipse(22, 30, 14, 10), None, 0.15)
    out += dots([(18, 31), (24, 26), (29, 33), (22, 36)], 1.1, "#C9934A", 0.6)
    return out, 15


def pasta_penne(col="#EBC26A"):
    out = []
    for x, y, deg in ((16, 34, -30), (30, 35, 25), (23, 27, 5), (14, 26, 40), (33, 27, -35)):
        d = poly([rot(x + px, y + py, x, y, deg) for px, py in ((-6, -2.4), (5, -2.4), (7, 2.4), (-4, 2.4))])
        out += flat(d, col)
        out += [("clip", d, [("p", "".join(stroke_line(*rot(x + k, y - 3, x, y, deg), *rot(x + k + 2, y + 3, x, y, deg), 0.5) for k in (-4, -1, 2, 5)), shade(col, 0.25), 0.6)])]
        e = rot(x + 6, y, x, y, deg)
        out += flat(ellipse(e[0], e[1], 1.3, 2.4, deg + 20), shade(col, 0.3))
    return out, 15


def spaghetti(col="#EBC26A"):
    out = []
    for k in range(-4, 5):
        out += bar(24 + k * 0.9, 39, 21 + k * 1.6, 10, 0.9, col if k % 2 else shade(col, 0.12))
    out += flat(rrect(18, 23, 12, 4, 1), TOMATO)
    return out, 9


def noodles(col="#EBC26A"):
    out = flat(ellipse(24, 34, 13, 6), shade(col, 0.15))
    waves = ""
    for k in range(7):
        y = 26 + k * 1.8
        waves += f"M{11 + abs(3 - k)},{y}Q{14 + abs(3 - k)},{y - 2} {17 + abs(3 - k)},{y}T{23 + abs(3 - k)},{y}T{29 + abs(3 - k)},{y}T{36 - abs(3 - k)},{y}"
    d = ellipse(24, 31, 13, 8)
    out += flat(d, col)
    lines = "".join(f"M{x},{26 + k * 1.9}" for k in range(1) for x in (0,))
    wv = "".join(stroke_line(11 + i * 2, 25 + k * 2.2 + (i % 2), 13 + i * 2, 25 + k * 2.2 + ((i + 1) % 2), 0.7) for k in range(6) for i in range(12))
    out += [("clip", d, [("p", wv, shade(col, 0.25), 0.55), ("p", FULL + ellipse(23, 29, 13, 7.5), shade(col, 0.15), 1.0, "eo")])]
    return out, 14


def lasagna_sheets():
    out = []
    for i, (y, c) in enumerate(((33, "#E3B85E"), (27, "#EDC56E"))):
        d = f"M8,{y}Q11,{y - 2.5} 14,{y}T20,{y}T26,{y}T32,{y}T38,{y}L40,{y + 6}Q37,{y + 3.5} 34,{y + 6}T28,{y + 6}T22,{y + 6}T16,{y + 6}T10,{y + 6}Z"
        out += flat(d, c)
    return out, 16


def popcorn():
    cx = 24
    tub_d = f"M{cx - 11},{22}H{cx + 11}L{cx + 8},{41}H{cx - 8}Z"
    pops = [(cx - 8, 21), (cx - 3, 18), (cx + 3, 18.5), (cx + 8, 21), (cx, 14), (cx - 5.5, 13.5), (cx + 5.5, 14)]
    out = []
    for x, y in pops:
        out += flat(circle(x - 1.5, y, 2.6) + circle(x + 1.5, y - 0.5, 2.6) + circle(x, y - 2.2, 2.5), "#FBF1D2")
        out += flat(circle(x + 0.5, y + 0.8, 1.2), "#F2C14E", 0.8)
    out += flat(tub_d, "#FBF7EE")
    out += [("clip", tub_d, [("p", "".join(poly([(cx - 9 + k * 6, 22), (cx - 6 + k * 6, 22), (cx - 6.5 + k * 5, 41), (cx - 8.5 + k * 5, 41)]) for k in range(4)), TOMATO, 1.0),
                            ("p", f"M{cx + 4},0H48V48H{cx + 4}Z", INK, 0.1)])]
    return out, 11


# ------------------------------------------------------------------ sweets

def chocolate_bar(col="#6B3B2A", wrap="#C8361F"):
    d = rrect(11, 14, 22, 27, 1.5)
    out = flat(d, col)
    grid = "".join(rrect(12.5 + i * 7, 15.5 + j * 6, 5.6, 4.8, 0.8) for i in range(3) for j in range(2))
    out += flat(grid, tint(col, 0.12))
    out += flat(poly([(10, 27), (34, 25), (34, 42), (10, 42)]), wrap)
    out += flat(rrect(10, 33, 24, 2.5, 0), "#F2B233")
    out += [("clip", poly([(10, 27), (34, 25), (34, 42), (10, 42)]), [("p", "M28,0H48V48H28Z", INK, 0.12)])]
    return out, 13


def chips_bowl(col):
    def piece(x, y, i):
        return flat(f"M{x - 2.2},{y + 1.6}Q{x},{y - 3.5} {x + 2.2},{y + 1.6}Z", col if i % 2 else shade(col, 0.1))
    from pantry import bowl_pieces
    return bowl_pieces(shade(col, 0.05), piece)


def marshmallows():
    out = []
    for x, y, c in ((15.5, 34, "#F7F1EE"), (31, 34, "#F6CBD3"), (23, 24.5, "#F7F1EE")):
        d = rrect(x - 7, y - 4, 14, 9.5, 3.5)
        out += flat(d, shade(c, 0.1))
        out += [("clip", d, [("p", f"M{x + 3},0H48V48H{x + 3}Z", INK, 0.08)])]
        out += flat(ellipse(x, y - 4, 7, 2.8), tint(c, 0.4))
    return out, 15


def cookies():
    out = []
    for cx, cy, r in ((19, 33, 9), (30, 27, 8)):
        out += solid(circle(cx, cy, r), "#D9A05A", lit_circle(cx, cy, r), None, 0.18)
        out += dots([(cx - 3, cy - 3), (cx + 3, cy - 1), (cx - 1, cy + 3), (cx + 4, cy + 4), (cx - 5, cy + 2)], 1.2, "#5A3324")
    return out, 15


def candied_cubes(col="#E6B866"):
    from kitchen import croutons
    out, w = croutons()
    return out, w


def honey_dipper():
    return []


# ------------------------------------------------------------------ nuts and seeds

def walnut(x, y, s=1.0):
    d = ellipse(x, y, 4.2 * s, 3.4 * s)
    return [("p", d, "#B98A5A", 1.0), ("clip", d, [("p", stroke_line(x, y - 4 * s, x, y + 4 * s, 0.7) + stroke_line(x - 3, y - 1, x + 3, y + 1, 0.5) + stroke_line(x - 3, y + 1.5, x + 2, y - 1.5, 0.5), "#7A5530", 0.7)])]


def nut_pile(piece, n=6):
    spots = [(16, 36), (25, 37), (33, 35.5), (20, 30), (29, 30), (24.5, 24)]
    out = []
    for i, (x, y) in enumerate(spots[:n]):
        out += piece(x, y, i)
    return out, 14


def almond(x, y, i):
    deg = (-30, 20, 60, -10, 35, 0)[i % 6]
    return solid(leaf(*rot(x, y + 4.5, x, y, deg), 9, 3.6, deg), "#C98A55", None) + flat(leaf(*rot(x - 0.6, y + 3.5, x, y, deg), 6, 1.2, deg), "#E3B07E", 0.6)


def peanut(x, y, i):
    deg = (-30, 20, 60, -10, 35, 0)[i % 6]
    a, b = rot(x - 2.4, y, x, y, deg), rot(x + 2.4, y, x, y, deg)
    d = circle(a[0], a[1], 2.9) + circle(b[0], b[1], 2.7)
    return [("p", d, "#D9B07A", 1.0), ("clip", d, [("p", FULL + circle(x - 1, y - 1, 5.2), shade("#D9B07A", 0.18), 1.0, "eo")])]


def cashew(x, y, i):
    deg = (-30, 40, 100, 160, 220, 280)[i % 6]
    d = circle(x, y, 3.9)
    cx2, cy2 = rot(x + 2.6, y - 2.0, x, y, deg)
    return [("clip", d, [("p", FULL + circle(cx2, cy2, 2.9), "#EBCB94", 1.0, "eo"),
                         ("p", FULL + circle(cx2, cy2, 2.9) + circle(*rot(x - 3.6, y + 2.4, x, y, deg), 3.2), "#D2A86A", 0.0, "eo")])]


def hazelnut(x, y, i):
    return ball(x, y + 0.5, 3.6, "#A86F3E", 0.22) + flat(ellipse(x, y - 2.6, 2.8, 1.3), "#D9B58A")


def pistachio(x, y, i):
    deg = (-30, 20, 60, -10, 35, 0)[i % 6]
    return flat(ellipse(x, y, 4.3, 3, deg), "#D9C29A") + flat(ellipse(x + 0.4, y - 0.4, 2.6, 1.6, deg), "#8DB04E")


def pecan(x, y, i):
    deg = (-30, 20, 60, -10, 35, 0)[i % 6]
    d = ellipse(x, y, 4.6, 2.6, deg)
    return [("p", d, "#9A5A33", 1.0), ("clip", d, [("p", stroke_line(*rot(x - 5, y, x, y, deg), *rot(x + 5, y, x, y, deg), 0.6), "#6A3A1F", 0.8)])]


def macadamia(x, y, i):
    return ball(x, y, 3.8, "#E6C894", 0.2)


def pine_nut(x, y, i):
    deg = (-30, 20, 60, -10, 35, 0)[i % 6]
    out = []
    for k, (dx, dy) in enumerate(((0, 0), (2.6, 1.4), (-2.6, 1.2))):
        out += flat(leaf(*rot(x + dx, y + dy + 2.5, x + dx, y + dy, deg + k * 50), 5.5, 1.9, deg + k * 50), "#E6C88A" if k % 2 else "#EED7A2")
    return out


def seeds_piece(col, w=1.6, h=3.2, stripe=None):
    def fn(x, y, i):
        out = []
        for k, (dx, dy) in enumerate(((0, 0), (2.8, 1.2), (-2.8, 1.4))):
            deg = (i * 40 + k * 70) % 180
            out += flat(ellipse(x + dx, y + dy, w, h, deg), col)
            if stripe:
                out += flat(ellipse(x + dx, y + dy, w * 0.35, h * 0.8, deg), stripe, 0.8)
        return out
    return fn


# ------------------------------------------------------------------ drinks

def cup(liquid="#6B3B2A", col="#F7EFE0", saucer=True, tag=None):
    cx = 22
    out = []
    if saucer:
        out += flat(ellipse(cx + 1, 39.5, 15, 3), shade(col, 0.08))
    d = f"M{cx - 10},{22}H{cx + 10}C{cx + 10},{33} {cx + 6},{38.5} {cx},{38.5}C{cx - 6},{38.5} {cx - 10},{33} {cx - 10},{22}Z"
    out += flat(f"M{cx + 9},{24}C{cx + 16},{23} {cx + 16},{32} {cx + 8},{33}V{30.5}C{cx + 13},{30} {cx + 13},{26} {cx + 9.5},{26.5}Z", col)
    out += solid(d, col, ellipse(cx - 2, 27, 11, 12), ellipse(cx - 6.5, 27, 1, 3.5), 0.12)
    out += flat(ellipse(cx, 22, 10, 2.4), shade(col, 0.15))
    out += flat(ellipse(cx, 22.3, 8.8, 1.8), liquid)
    if tag:
        out += bar(cx + 6, 22, cx + 12, 31, 0.5, "#B9AFA6")
        out += flat(rrect(cx + 10.5, 30, 5, 6, 0.6), tag)
    else:
        out += flat(f"M{cx - 2},{18}Q{cx - 4},{15} {cx - 2},{12}Q{cx},{9} {cx - 2},{6}", "#000000", 0.0)
        out += bar(cx - 2, 18, cx - 3, 14, 1.2, "#D8CFC4", 0.8) + bar(cx - 3, 14, cx - 1, 9.5, 1.2, "#D8CFC4", 0.8)
        out += bar(cx + 3, 18, cx + 2, 14.5, 1.2, "#D8CFC4", 0.8) + bar(cx + 2, 14.5, cx + 4, 10.5, 1.2, "#D8CFC4", 0.8)
    return out, 15


def glass_drink(liquid, garnish=None, ice=False, stem=False):
    cx = 24
    if stem:
        bowl_d = f"M{cx - 9},{12}H{cx + 9}C{cx + 9},{24} {cx + 5},{28} {cx},{28}C{cx - 5},{28} {cx - 9},{24} {cx - 9},{12}Z"
        out = flat(rrect(cx - 0.8, 27, 1.6, 12, 0.8), GLASS) + flat(ellipse(cx, 40.5, 7, 1.6), GLASS)
        out += [("p", bowl_d, GLASS, 0.9), ("clip", bowl_d, [("p", "M0,17H48V48H0Z", liquid, 1.0), ("p", rrect(cx - 7, 14, 1.4, 9, 0.7), WHITE, 0.5)])]
        return out, 9
    d = f"M{cx - 9},{14}H{cx + 9}L{cx + 7.5},{39}Q{cx + 7.3},{41} {cx + 5.5},{41}H{cx - 5.5}Q{cx - 7.3},{41} {cx - 7.5},{39}Z"
    kids = [("p", "M0,19H48V48H0Z", liquid, 1.0)]
    if ice:
        kids.append(("p", rrect(cx - 6, 20, 6, 6, 1.2) + rrect(cx + 0.5, 24, 5.5, 5.5, 1.2), WHITE, 0.4))
    kids.append(("p", f"M{cx + 4},0H48V48H{cx + 4}Z", INK, 0.08))
    kids.append(("p", rrect(cx - 7.2, 17, 1.4, 20, 0.7), WHITE, 0.5))
    out = [("p", d, GLASS, 1.0), ("clip", d, kids)]
    if garnish == "lemon":
        out += flat(circle(cx + 8, 15, 5.5), "#F2C94C") + flat(circle(cx + 8, 15, 4.4), "#FBE89A")
        out += flat("".join(stroke_line(cx + 8, 15, cx + 8 + 4 * math.cos(math.radians(a)), 15 + 4 * math.sin(math.radians(a)), 0.5) for a in range(0, 360, 60)), "#F2C94C")
        out += bar(cx - 2, 41, cx + 3, 6, 1.4, TOMATO)
    return out, 9


def soda_can(col=TOMATO, band=WHITE):
    out, w = can(col, None, None, w=15, top=14) if False else (None, None)
    from pantry import can as _can
    out, w = _can(col, None, None, w=15, top=13)
    out += flat(f"M16.5,26Q24,22 31.5,27V31Q24,26 16.5,30Z", band, 0.9)
    return out, 9
