"""Packaging and kitchen containers: jars, bottles, cartons, cans, tubs, bags, boxes, spice jars and bowls."""
import math
from geom import circle, ellipse, rrect, poly, leaf, stroke_line, rot, shade, tint, mix, f
from style import *
from produce import translate, scale_items


def mini(icon, cx, cy, k=0.34):
    """Shrink a drawing (built around 24,28) and centre it on (cx, cy), for labels."""
    items = icon[0] if isinstance(icon, tuple) else icon
    return translate(scale_items(items, k, 24, 28), cx - 24, cy - 28)


def glass_shine(x, y, h, w=1.6, alpha=0.45):
    return [("p", rrect(x, y, w, h, w / 2), WHITE, alpha)]


def side_shade(d, x, col, alpha=0.14):
    return [("clip", d, [("p", f"M{x},-10H60V60H{x}Z", INK, alpha)])]


# ------------------------------------------------------------------ jars

def jar(contents, lid=LID, label=PAPER, band=None, fill_top=21, w=20, top=17, icon=None, chunks=None, gingham=False):
    x = 24 - w / 2
    body = rrect(x, top, w, 41 - top, 4)
    out = [("p", body, GLASS, 1.0)]
    kids = [("p", f"M0,{fill_top}H48V48H0Z", contents, 1.0)]
    if chunks:
        kids.append(("p", "".join(circle(px, py, r) for px, py, r in chunks), shade(contents, 0.18), 0.7))
    kids.append(("p", f"M{24 + w * 0.22},{top - 2}H48V48H{24 + w * 0.22}Z", INK, 0.1))
    out.append(("clip", body, kids))
    if label:
        ly = top + (41 - top) * 0.36
        lh = (41 - top) * 0.4
        out += flat(rrect(x, ly, w, lh, 0.6), label)
        if band:
            out += flat(rrect(x, ly + lh - 2.4, w, 2.4, 0), band)
        if icon:
            out += mini(icon, 24, ly + lh / 2 - (0.8 if band else 0), 0.3)
        out += [("clip", rrect(x, ly, w, lh, 0.6), [("p", f"M{24 + w * 0.22},0H48V48H{24 + w * 0.22}Z", INK, 0.08)])]
    out += glass_shine(x + 2.2, top + 3, (41 - top) - 8)
    # lid
    lid_d = rrect(x - 0.8, top - 5.5, w + 1.6, 6, 1.6)
    out += [("p", lid_d, lid, 1.0)]
    kids = [("p", f"M{24 + w * 0.25},0H48V48H{24 + w * 0.25}Z", INK, 0.14)]
    if gingham:
        g = "".join(rrect(x - 1 + i * 3.2, top - 5.5, 1.6, 6, 0) for i in range(8))
        kids.insert(0, ("p", g, WHITE, 0.45))
    else:
        kids.insert(0, ("p", "".join(rrect(x + i * 2.4, top - 5.5, 0.9, 6, 0) for i in range(1, 9)), INK, 0.08))
    out += [("clip", lid_d, kids)]
    return out, 12


def honey_pot():
    cx = 24
    body = f"M{cx - 8},{17}C{cx - 15},{20} {cx - 15},{40} {cx - 6},{41}H{cx + 6}C{cx + 15},{40} {cx + 15},{20} {cx + 8},{17}Z"
    out = solid(body, "#E9A23B", ellipse(cx - 3, 26, 12, 15), ellipse(cx - 7, 25, 1.4, 4, 10), 0.18)
    out += flat(rrect(cx - 9, 14, 18, 4, 1.5), "#D18A2A")
    out += flat(rrect(cx - 11.5, 27, 23, 6, 1), PAPER)
    out += flat(poly([(cx - 3, 30), (cx - 1.5, 28.3), (cx + 1.5, 28.3), (cx + 3, 30), (cx + 1.5, 31.7), (cx - 1.5, 31.7)]), "#E9A23B")
    out += bar(cx + 3, 16, cx + 11, 7, 1.6, "#B9864E")
    out += flat(rrect(cx + 8.5, 5, 5, 4, 1.6), "#B9864E")
    out += flat(f"M{cx - 8},{17}H{cx + 8}V{19}Q{cx + 6},{23} {cx + 4},{19}Q{cx + 1},{25} {cx - 2},{19}Q{cx - 5},{22} {cx - 8},{19}Z", "#F2C14E")
    return out, 13


# ------------------------------------------------------------------ bottles

def bottle_path(cx, bw, nw, neck_top, shoulder, bottom=41, r=2.5, round_sh=True):
    hb, hn = bw / 2, nw / 2
    s1 = shoulder - 5 if round_sh else shoulder - 1.5
    return (f"M{f(cx - hn)},{f(neck_top)}H{f(cx + hn)}V{f(s1)}"
            f"C{f(cx + hn)},{f(shoulder - 1.5)} {f(cx + hb)},{f(shoulder - 2)} {f(cx + hb)},{f(shoulder + 2)}"
            f"V{f(bottom - r)}Q{f(cx + hb)},{f(bottom)} {f(cx + hb - r)},{f(bottom)}H{f(cx - hb + r)}"
            f"Q{f(cx - hb)},{f(bottom)} {f(cx - hb)},{f(bottom - r)}V{f(shoulder + 2)}"
            f"C{f(cx - hb)},{f(shoulder - 2)} {f(cx - hn)},{f(shoulder - 1.5)} {f(cx - hn)},{f(s1)}Z")


SHAPES = {
    #           body w, neck w, neck top, shoulder
    "tall": (13, 4.4, 8, 21),
    "wine": (12, 4, 6, 22),
    "squat": (16, 5, 13, 22),
    "small": (10, 4, 17, 25),
    "sauce": (11, 5, 11, 20),
    "square": (15, 6, 12, 18),
    "round": (17, 5, 11, 20),
}


def bottle(glass, liquid=None, shape="tall", cap="#4B3A3A", label=PAPER, band=None, level=0.62, icon=None,
           foil=None, label_h=None):
    bw, nw, top, sh = SHAPES[shape]
    if shape == "round":
        d = circle(24, 32, 9) + rrect(24 - nw / 2, top, nw, 16, 1)
    else:
        d = bottle_path(24, bw, nw, top, sh, round_sh=shape != "square")
    out = [("p", d, glass, 1.0)]
    kids = []
    if liquid:
        lv = 41 - (41 - sh) * level
        kids.append(("p", f"M0,{f(lv)}H48V48H0Z", liquid, 1.0))
    kids.append(("p", f"M{24 + bw * 0.18},0H48V48H{24 + bw * 0.18}Z", INK, 0.12))
    out.append(("clip", d, kids))
    out += glass_shine(24 - bw / 2 + 1.6, sh + 2, 41 - sh - 6, 1.4, 0.4)
    if label:
        lh = label_h or (41 - sh) * 0.42
        ly = sh + (41 - sh) * 0.34
        lw = bw if shape != "round" else 14
        lab = rrect(24 - lw / 2, ly, lw, lh, 0.5)
        out += flat(lab, label)
        kids = []
        if band:
            kids.append(("p", rrect(24 - lw / 2, ly + lh - 2.2, lw, 2.2, 0), band, 1.0))
        kids.append(("p", f"M{24 + bw * 0.18},0H48V48H{24 + bw * 0.18}Z", INK, 0.08))
        out += [("clip", lab, kids)]
        if icon:
            out += mini(icon, 24, ly + lh / 2 - (0.9 if band else 0), min(0.22, lh / 40, lw / 55))
    if foil:
        out += flat(rrect(24 - nw / 2 - 0.4, top - 1, nw + 0.8, 8, 1), foil)
    out += flat(rrect(24 - nw / 2 - 0.5, top - 3, nw + 1, 4, 1), cap)
    return out, 9


def squeeze_bottle(col, cap, label=None, icon=None):
    cx = 24
    d = f"M{cx - 7},{16}C{cx - 9},{18} {cx - 8.5},{36} {cx - 7.5},{39}Q{cx - 7},{41} {cx - 4},{41}H{cx + 4}Q{cx + 7},{41} {cx + 7.5},{39}C{cx + 8.5},{36} {cx + 9},{18} {cx + 7},{16}Z"
    out = solid(d, col, ellipse(cx - 2, 27, 8.5, 14), ellipse(cx - 4.5, 24, 1, 5), 0.2)
    if label:
        out += flat(rrect(cx - 8, 25, 16, 9, 1), label)
        if icon:
            out += mini(icon, cx, 29.5, 0.22)
    out += flat(rrect(cx - 6, 11, 12, 6, 2), cap)
    out += flat(poly([(cx - 2, 11), (cx, 5), (cx + 2, 11)]), cap)
    return out, 9


# ------------------------------------------------------------------ cartons, cans, tubs

def carton(col, band, icon=None, drop=False):
    x, w, top = 15, 18, 19
    out = []
    face = rrect(x, top, w, 41 - top, 1.2)
    out += solid(face, col)
    out += flat(poly([(x, top + 0.5), (24, 13), (x + w, top + 0.5)]), shade(col, 0.08))
    out += flat(poly([(24 - 4, 12), (24 + 4, 12), (24 + 4, 14.5), (24 - 4, 14.5)]), shade(col, 0.15))
    out += flat(rrect(x, top + 3, w, 6.5, 0), band)
    out += [("clip", face, [("p", f"M{x + w - 5},0H48V48H{x + w - 5}Z", INK, 0.1)])]
    if icon:
        out += mini(icon, 24, 31.5, 0.3)
    elif drop:
        out += flat(f"M24,26C27,30 28.5,32 28.5,34A4.5,4.5 0 0,1 19.5,34C19.5,32 21,30 24,26Z", band)
    return out, 11


def brick(col, band, icon=None):
    """A brick-shaped carton (stock, plant milk, coconut milk)."""
    x, w, top = 15.5, 17, 13
    face = rrect(x, top, w, 41 - top, 1.2)
    out = flat(face, col)
    out += flat(rrect(x + w - 6, top - 3, 3.2, 4, 0.8), band)
    out += flat(rrect(x, top + 3, w, 6, 0), band)
    out += [("clip", face, [("p", f"M{x + w - 4.5},0H48V48H{x + w - 4.5}Z", INK, 0.1)])]
    if icon:
        out += mini(icon, 24, 28.5, 0.27)
    return out, 10


def can(label, band=None, icon=None, metal="#C9C3BD", w=18, top=17):
    x = 24 - w / 2
    body = rrect(x, top, w, 41 - top, 2)
    out = flat(body, label)
    kids = []
    if band:
        kids.append(("p", rrect(x, top + 2.5, w, 3, 0), band, 1.0))
        kids.append(("p", rrect(x, 41 - 5.5, w, 3, 0), band, 1.0))
    kids.append(("p", f"M{24 + w * 0.22},0H48V48H{24 + w * 0.22}Z", INK, 0.12))
    kids.append(("p", rrect(x + 2, top, 2, 41 - top, 1), WHITE, 0.25))
    out.append(("clip", body, kids))
    out += flat(rrect(x - 0.4, top - 1.5, w + 0.8, 2.6, 1.2), metal)
    out += flat(rrect(x - 0.4, 39.4, w + 0.8, 2, 1), shade(metal, 0.12))
    if icon:
        out += mini(icon, 24, top + (41 - top) / 2 + 0.5, min(0.3, (41 - top) / 60))
    return out, 11


def tub(body_col, lid_col, icon=None, tall=False):
    top = 21 if not tall else 16
    cx = 24
    d = f"M{cx - 12},{top}H{cx + 12}L{cx + 10},{41}H{cx - 10}Z"
    out = flat(d, mix(body_col, "#E9E1D6", 0.35))
    out += [("clip", d, [("p", rrect(0, top + (41 - top) * 0.55, 48, 3, 0), lid_col, 0.9),
                         ("p", f"M{cx + 5},0H48V48H{cx + 5}Z", INK, 0.1), ("p", rrect(cx - 10.5, top, 1.6, 20, 0.8), WHITE, 0.35)])]
    out += flat(rrect(cx - 13, top - 4.5, 26, 5, 1.8), lid_col)
    out += [("clip", rrect(cx - 13, top - 4.5, 26, 5, 1.8), [("p", f"M{cx + 6},0H48V48H{cx + 6}Z", INK, 0.12)])]
    if icon:
        out += mini(icon, cx, top + (41 - top) * 0.35, 0.26)
    return out, 13


# ------------------------------------------------------------------ dry goods

def wheat(cx, cy, s=1.0, col="#D9A84E"):
    out = bar(cx, cy + 7 * s, cx, cy - 6 * s, 0.9 * s, col)
    for k in range(4):
        y = cy - 4 * s + k * 2.6 * s
        out += flat(leaf(cx, y + 1.5 * s, 3.6 * s, 1.3 * s, -35) + leaf(cx, y + 1.5 * s, 3.6 * s, 1.3 * s, 35), col)
    out += flat(leaf(cx, cy - 4.5 * s, 3 * s, 1.1 * s, 0), col)
    return out


def sack(col="#F1E6D2", band="#D9A84E", mark=None, text_col=None):
    cx = 24
    d = f"M{cx - 11},{15}L{cx + 11},{15}L{cx + 12.5},{39}Q{cx + 12.5},{41} {cx + 10},{41}H{cx - 10}Q{cx - 12.5},{41} {cx - 12.5},{39}Z"
    out = flat(d, col)
    kids = [("p", f"M{cx + 6},0H48V48H{cx + 6}Z", INK, 0.08), ("p", rrect(cx - 11, 22, 23, 3, 0), band, 0.9)]
    out.append(("clip", d, kids))
    crimp = "".join(poly([(cx - 11 + i * 2.75, 15), (cx - 11 + i * 2.75 + 1.375, 12.5), (cx - 11 + (i + 1) * 2.75, 15)]) for i in range(8))
    out += flat(crimp + rrect(cx - 11, 14.5, 22, 1.5, 0), shade(col, 0.06))
    if mark == "wheat":
        out += wheat(cx, 32, 0.95, band)
    elif mark is not None:
        out += mini(mark, cx, 32.5, 0.3)
    return out, 13


def box(col, panel=PAPER, icon=None, flap=True, w=18, top=13):
    x = 24 - w / 2
    face = rrect(x, top, w, 41 - top, 1)
    out = flat(face, col)
    out += flat(rrect(x + 2.5, top + 7, w - 5, 41 - top - 11, 1.5), panel)
    if icon:
        out += mini(icon, 24, top + 7 + (41 - top - 11) / 2, 0.34)
    out += [("clip", face, [("p", f"M{x + w - 4},0H48V48H{x + w - 4}Z", INK, 0.1)])]
    if flap:
        out += flat(rrect(x, top - 2, w, 2.6, 0.6), shade(col, 0.12))
    return out, 11


def packet(col, band, icon=None):
    cx = 24
    d = rrect(cx - 9, 14, 18, 26, 1.5)
    out = flat(d, col)
    teeth = "".join(poly([(cx - 9 + i * 2.25, 14), (cx - 9 + i * 2.25 + 1.125, 12.6), (cx - 9 + (i + 1) * 2.25, 14)]) for i in range(8))
    out += flat(teeth, col)
    out += [("clip", d, [("p", rrect(cx - 9, 17, 18, 4, 0), band, 1.0), ("p", f"M{cx + 4.5},0H48V48H{cx + 4.5}Z", INK, 0.1)])]
    if icon:
        out += mini(icon, cx, 30, 0.3)
    return out, 10


def spice_jar(contents, cap="#3B2A33", label=PAPER, band=None, seeds=False, pile=True):
    cx, w, top = 21, 13, 19
    x = cx - w / 2
    body = rrect(x, top, w, 41 - top, 2.5)
    kids = [("p", f"M0,{top + 3}H48V48H0Z", contents, 1.0)]
    if seeds:
        pts = [(x + 1.5 + (i * 2.3) % (w - 2), top + 5 + (i * 3.7) % 16) for i in range(18)]
        kids.append(("p", "".join(ellipse(px, py, 0.7, 0.5) for px, py in pts), shade(contents, 0.3), 0.7))
    kids.append(("p", f"M{cx + 2.5},0H48V48H{cx + 2.5}Z", INK, 0.12))
    out = [("p", body, GLASS, 1.0), ("clip", body, kids)]
    out += flat(rrect(x, 27, w, 8, 0.4), label)
    if band:
        out += flat(rrect(x, 32.5, w, 2.5, 0), band)
    out += glass_shine(x + 1.6, top + 3, 16, 1.2, 0.45)
    out += flat(rrect(x - 0.6, top - 5, w + 1.2, 5.5, 1.6), cap)
    out += [("clip", rrect(x - 0.6, top - 5, w + 1.2, 5.5, 1.6), [("p", "".join(rrect(x + 0.5 + i * 2.2, top - 5, 0.8, 6, 0) for i in range(6)), WHITE, 0.15)])]
    if pile:
        p = f"M{25},{41.2}Q{31.5},{32.5} {38},{41.2}Z"
        out += flat(p, contents)
        out += [("clip", p, [("p", FULL + ellipse(30.5, 39, 6, 4.5), shade(contents, 0.2), 1.0, "eo")])]
        if seeds:
            out += dots([(29, 39.5), (31.5, 38), (33.5, 40), (31, 40.6), (34.6, 39)], 0.6, shade(contents, 0.35), 0.8)
    return out, 13


def shaker(col="#F4F1EC", cap="#C9C3BD", grains=None, cx=24):
    d = f"M{cx - 6},{18}H{cx + 6}L{cx + 7.5},{39}Q{cx + 7.5},{41} {cx + 5.5},{41}H{cx - 5.5}Q{cx - 7.5},{41} {cx - 7.5},{39}Z"
    out = [("p", d, GLASS, 1.0), ("clip", d, [("p", f"M0,24H48V48H0Z", col, 1.0), ("p", f"M{cx + 3},0H48V48H{cx + 3}Z", INK, 0.12)])]
    out += glass_shine(cx - 5, 21, 15, 1.3)
    cap_d = f"M{cx - 6.3},{18.5}C{cx - 6.3},{9} {cx + 6.3},{9} {cx + 6.3},{18.5}Z"
    out += flat(cap_d, cap)
    out += [("clip", cap_d, [("p", f"M{cx + 2},0H48V48H{cx + 2}Z", INK, 0.14)])]
    out += dots([(cx - 2.2, 14), (cx, 13), (cx + 2.2, 14), (cx, 15.5)], 0.6, shade(cap, 0.45))
    return out, 10


def grinder(col="#3A2E2E"):
    cx = 24
    out = []
    body = rrect(cx - 6, 18, 12, 23, 4)
    out += solid(body, "#8A5A3B", None)
    out += [("clip", body, [("p", f"M{cx + 2.5},0H48V48H{cx + 2.5}Z", INK, 0.14), ("p", rrect(cx - 4.5, 21, 1.4, 16, 0.7), WHITE, 0.3)])]
    out += flat(rrect(cx - 4.5, 13, 9, 6, 2), "#6E4530")
    out += flat(circle(cx, 11, 2.2), "#6E4530")
    out += flat(rrect(cx - 6.5, 25, 13, 3, 1), "#C9C3BD")
    return out, 9


# ------------------------------------------------------------------ bowls of loose food

BOWL = "#EAE0CF"


def bowl(pile, texture=None, tex_col=None, items_fn=None, mound=7.0, rim=BOWL, cx=24):
    out = []
    top = 29
    m = f"M{cx - 13},{top + 0.5}C{cx - 11},{top - mound * 1.4} {cx + 11},{top - mound * 1.4} {cx + 13},{top + 0.5}Z"
    out += flat(m, pile)
    kids = [("p", FULL + ellipse(cx - 2, top - mound * 0.6, 12, mound * 1.2), shade(pile, 0.16), 1.0, "eo")]
    if texture:
        kids.insert(0, ("p", texture, tex_col or shade(pile, 0.25), 0.85))
    out.append(("clip", m, kids))
    if items_fn:
        out += items_fn(cx, top, mound)
    b = f"M{cx - 14},{top}H{cx + 14}C{cx + 14},{top + 8} {cx + 8},{41} {cx},{41}C{cx - 8},{41} {cx - 14},{top + 8} {cx - 14},{top}Z"
    out += flat(b, rim)
    out += [("clip", b, [("p", FULL + ellipse(cx - 3, top - 2, 15, 12), shade(rim, 0.12), 1.0, "eo"),
                         ("p", rrect(cx - 14, top, 28, 1.6, 0), tint(rim, 0.4), 1.0)])]
    return out, 13


def grain_texture(cx=24, top=29, mound=7, n=40, rx=1.1, ry=0.55, seed=3, round_=False):
    pts = []
    for i in range(n):
        t = (i * 0.618 + seed * 0.1) % 1
        u = ((i * 7 + seed) % 13) / 13
        x = cx - 12 + 24 * t
        h = mound * 1.05 * (1 - ((x - cx) / 13) ** 2)
        y = top - h * u
        pts.append((x, y, (i * 47) % 180))
    if round_:
        return "".join(circle(x, y, rx) for x, y, a in pts)
    return "".join(ellipse(x, y, rx, ry, a) for x, y, a in pts)


def bowl_of(pile, kind="grain", tex_col=None, n=40, size=1.0):
    if kind == "grain":
        tex = grain_texture(n=n, rx=1.1 * size, ry=0.5 * size)
    elif kind == "round":
        tex = grain_texture(n=n, rx=1.0 * size, round_=True)
    elif kind == "fine":
        tex = grain_texture(n=n + 20, rx=0.45 * size, ry=0.45 * size, round_=True)
    elif kind == "flake":
        tex = grain_texture(n=n, rx=1.8 * size, ry=1.1 * size)
    else:
        tex = None
    return bowl(pile, tex, tex_col)


def bowl_pieces(pile, piece_fn):
    """Bowl with larger pieces sitting on the mound, drawn by piece_fn(x, y, i)."""
    def fn(cx, top, mound):
        out = []
        spots = [(cx - 7, top - 3), (cx + 7, top - 3), (cx, top - 4), (cx - 3.5, top - 8.5), (cx + 3.5, top - 8.5), (cx, top - 12)]
        for i, (x, y) in enumerate(spots):
            out += piece_fn(x, y, i)
        return out
    return bowl(pile, None, None, fn, mound=5.5)
