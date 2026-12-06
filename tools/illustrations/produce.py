"""Fruit, vegetables and herbs."""
import math
from geom import circle, ellipse, rrect, poly, leaf, stroke_line, rot, shade, tint, mix, f
from style import *


# ---------------------------------------------------------------- round fruit

def round_fruit(col, r=12.5, cy=28.5, stem=True, leaf_col=LEAF, crease=False, blush=None, squash=1.0,
                specks=None, navel=False):
    cx = 24
    rx, ry = r * 1.03, r * squash
    d = ellipse(cx, cy, rx, ry)
    kids = []
    if blush:
        kids.append(("p", ellipse(cx + rx * 0.35, cy - ry * 0.1, rx * 0.7, ry * 0.8, 20), blush, 0.55))
    if specks:
        pts = [(cx + rx * math.cos(a) * k, cy + ry * math.sin(a) * k)
               for i, (a, k) in enumerate((i * 2.4, 0.25 + 0.6 * ((i * 37) % 10) / 10) for i in range(14))]
        kids.append(("p", "".join(circle(x, y, 0.45) for x, y in pts), specks, 0.5))
    if crease:
        kids.append(("p", stroke_line(cx - 1, cy - ry + 1, cx - 3, cy + ry * 0.6, 0.8), shade(col, 0.35), 0.45))
    kids.append(("p", FULL + lit_ellipse(cx, cy, rx, ry), shade(col, 0.2), 1.0, "eo"))
    kids.append(("p", hl_dot(cx - rx * 0.45, cy - ry * 0.42, r * 0.24, r * 0.14), WHITE, 0.42))
    items = [("p", d, col, 1.0), ("clip", d, kids)]
    top = cy - ry
    if navel:
        items += flat(circle(cx, top + 1.6, 0.9), shade(col, 0.35), 0.6)
    if stem:
        items += bar(cx, top + 1.5, cx + 1.2, top - 3.5, 1.5, STEM)
    if leaf_col:
        items += leafy(cx + 1.4, top - 1.2, 7.5, 2.9, 62, leaf_col)
    return items, 13.5


def apple(col="#D93A2B"):
    cx, cy = 24, 28.5
    d = circle(cx - 5, cy - 2, 9.3) + circle(cx + 5, cy - 2, 9.3) + ellipse(cx, cy + 3, 11.5, 9.5)
    items = solid(d, col, circle(cx - 3.5, cy - 3.5, 12.5), hl_dot(cx - 7, cy - 6, 2.6, 1.5))
    items += bar(cx, cy - 9.5, cx + 1, cy - 14.5, 1.6, STEM)
    items += leafy(cx + 1.3, cy - 12.5, 7.5, 3, 62)
    return items, 13.5


def lemon(col="#F2C94C", deg=-18, r=(12.5, 9.5), leaf_col=LEAF):
    cx, cy = 24, 28
    rx, ry = r
    a = rot(cx - rx - 1.2, cy, cx, cy, deg)
    b = rot(cx + rx + 1.2, cy, cx, cy, deg)
    d = ellipse(cx, cy, rx, ry, deg) + circle(a[0], a[1], 2.2) + circle(b[0], b[1], 2.2)
    items = solid(d, col, ellipse(cx - 2.5, cy - 3, rx + 0.5, ry, deg), ellipse(cx - 5, cy - 4.5, 2.6, 1.3, deg - 15))
    if leaf_col:
        items += leafy(b[0] - 1, b[1] - 1.5, 7, 2.6, 30, leaf_col)
    return items, 13


def citrus_half(rind="#F29A3A", flesh="#F8B65A", pith=CREAM, cy=29):
    """A whole fruit behind and a cut half in front."""
    # shift whole fruit up-right by drawing it at another place
    whole, _ = round_fruit(rind, r=9.5, cy=24, stem=False, leaf_col=LEAF, navel=True)
    out = translate(whole, 6, -1)
    cx, cy2, r = 19, 31, 9.5
    out += flat(circle(cx, cy2, r), rind)
    out += flat(circle(cx, cy2, r - 1.3), pith)
    segs = ""
    for i in range(8):
        a1 = math.radians(i * 45 + 5)
        a2 = math.radians(i * 45 + 40)
        rr = r - 2.4
        segs += poly([(cx + 0.9 * math.cos((a1 + a2) / 2), cy2 + 0.9 * math.sin((a1 + a2) / 2)),
                      (cx + rr * math.cos(a1), cy2 + rr * math.sin(a1)),
                      (cx + rr * math.cos(a2), cy2 + rr * math.sin(a2))])
    out += flat(segs, flesh)
    out += flat(ellipse(cx - 4, cy2 - 4.5, 2.2, 1.1, -35), WHITE, 0.4)
    return out, 14


def translate(items, dx, dy):
    """Move a drawing by re-emitting it inside a transform-free shift (paths are re-parsed)."""
    import re

    def shift_path(d):
        # Only absolute commands are used by our builders except the arcs in circle(), whose
        # relative offsets don't need moving. Shift every absolute coordinate pair.
        out = []
        tokens = re.findall(r"[A-Za-z]|-?\d*\.?\d+(?:e-?\d+)?", d)
        cmd = None
        nums = []

        def flush():
            if cmd is None:
                return
            if cmd in "MLQTCS":
                vals = [float(v) for v in nums]
                vals = [v + (dx if i % 2 == 0 else dy) for i, v in enumerate(vals)]
                out.append(cmd + " ".join(f(v) for v in vals))
            elif cmd == "H":
                out.append("H" + " ".join(f(float(v) + dx) for v in nums))
            elif cmd == "V":
                out.append("V" + " ".join(f(float(v) + dy) for v in nums))
            elif cmd == "A":
                vals = [float(v) for v in nums]
                for i in range(0, len(vals), 7):
                    vals[i + 5] += dx
                    vals[i + 6] += dy
                out.append("A" + " ".join(f(v) for v in vals))
            else:
                out.append(cmd + " ".join(nums))

        for t in tokens:
            if t.isalpha():
                flush()
                cmd, nums = t, []
            else:
                nums.append(t)
        flush()
        return "".join(out)

    res = []
    for it in items:
        if it[0] == "p":
            res.append(("p", shift_path(it[1])) + tuple(it[2:]))
        else:
            res.append(("clip", shift_path(it[1]), translate(it[2], dx, dy)))
    return res


def scale_items(items, k, cx=24, cy=42):
    """Scale a drawing about (cx, cy)."""
    import re

    def sp(d):
        out = []
        tokens = re.findall(r"[A-Za-z]|-?\d*\.?\d+(?:e-?\d+)?", d)
        cmd, nums = None, []

        def flush():
            if cmd is None:
                return
            vals = [float(v) for v in nums]
            if cmd in "MLQTCS":
                vals = [(cx + (v - cx) * k) if i % 2 == 0 else (cy + (v - cy) * k) for i, v in enumerate(vals)]
            elif cmd == "H":
                vals = [cx + (v - cx) * k for v in vals]
            elif cmd == "V":
                vals = [cy + (v - cy) * k for v in vals]
            elif cmd in "ml":
                vals = [v * k for v in vals]
            elif cmd in "Aa":
                for i in range(0, len(vals), 7):
                    vals[i] *= k
                    vals[i + 1] *= k
                    if cmd == "A":
                        vals[i + 5] = cx + (vals[i + 5] - cx) * k
                        vals[i + 6] = cy + (vals[i + 6] - cy) * k
                    else:
                        vals[i + 5] *= k
                        vals[i + 6] *= k
            out.append(cmd + " ".join(f(v) for v in vals))

        for t in tokens:
            if t.isalpha():
                flush()
                cmd, nums = t, []
            else:
                nums.append(t)
        flush()
        return "".join(out)

    res = []
    for it in items:
        if it[0] == "p":
            res.append(("p", sp(it[1])) + tuple(it[2:]))
        else:
            res.append(("clip", sp(it[1]), scale_items(it[2], k, cx, cy)))
    return res


def tomato(col=TOMATO, r=12.5, cy=29):
    cx = 24
    d = ellipse(cx, cy, r * 1.08, r * 0.92)
    items = solid(d, col, lit_ellipse(cx, cy, r * 1.08, r * 0.92), hl_dot(cx - 6, cy - 5, 2.8, 1.5))
    top = cy - r * 0.92
    for deg in (-70, -25, 20, 65, 110):
        items += flat(leaf(cx, top + 1.2, 6, 1.9, deg), LEAF_DARK)
    items += bar(cx, top + 1, cx + 0.6, top - 3, 1.5, LEAF_DARK)
    return items, 14


def cherry_tomatoes(col=TOMATO):
    out = []
    for x, y, r in ((17, 32, 6.5), (30.5, 32.5, 6.5), (24, 23.5, 6.2)):
        items, _ = tomato(col, r, y)
        out += translate(items, x - 24, 0)
    return out, 14


def berries(cols, layout, r=4.6, crown=None, seeds=None):
    out = []
    for (x, y), c in zip(layout, cols):
        out += ball(x, y, r, c, 0.25)
        if crown:
            pts = [(x + 1.5 * math.cos(math.radians(a)), y - r * 0.15 + 1.5 * math.sin(math.radians(a))) for a in range(0, 360, 72)]
            out += flat(poly(pts), crown, 0.8)
    return out, 13


def blueberries():
    lay = [(17, 34), (25, 35), (32, 33), (20.5, 27), (28.5, 26.5), (24.5, 19.5)]
    cols = ["#4A5FA8", "#3E4F94", "#5568B3", "#4A5FA8", "#3E4F94", "#5568B3"]
    return berries(cols, lay, 4.8, crown="#26305E")


def cranberries():
    lay = [(17, 35), (25, 35.5), (32, 34), (20.5, 28), (28.5, 27.5), (24.5, 21)]
    return berries(["#B9213A", "#A51C34", "#C8303F"] * 2, lay, 4.4)


def drupe_berry(cx, cy, col, n_rows=4, r=1.75):
    out = []
    pts = []
    for row in range(n_rows):
        y = cy - 4.8 + row * 2.9
        w = [2, 3, 3, 2][row] if n_rows == 4 else 3
        for i in range(w):
            x = cx - (w - 1) * 1.6 + i * 3.2
            pts.append((x, y))
    body = "".join(circle(x, y, r) for x, y in pts)
    out.append(("p", body, col, 1.0))
    out.append(("clip", body, [("p", FULL + circle(cx - 2, cy - 2.5, 6.6), shade(col, 0.22), 1.0, "eo"),
                               ("p", "".join(circle(x - 0.5, y - 0.6, 0.5) for x, y in pts), WHITE, 0.45)]))
    return out


def raspberries(col="#D83A5A"):
    out = drupe_berry(18, 31, col) + drupe_berry(30, 31.5, shade(col, 0.06))
    out += drupe_berry(24, 24, tint(col, 0.08))
    for x, y in ((18, 26), (30, 26.5), (24, 19)):
        out += flat(leaf(x, y + 0.5, 3, 1.3, -50) + leaf(x, y + 0.5, 3, 1.3, 50), LEAF_DARK)
    return out, 13


def blackberries():
    return raspberries("#3B2346")


def strawberry(col="#E0393E"):
    cx, cy = 24, 29
    d = f"M{cx},{cy + 13}C{cx - 7},{cy + 9} {cx - 13},{cy - 2} {cx - 11},{cy - 7}C{cx - 9},{cy - 11} {cx - 3},{cy - 10} {cx},{cy - 9}" \
        f"C{cx + 3},{cy - 10} {cx + 9},{cy - 11} {cx + 11},{cy - 7}C{cx + 13},{cy - 2} {cx + 7},{cy + 9} {cx},{cy + 13}Z"
    seeds = [(cx + x, cy + y) for x, y in ((-6, -4), (0, -5), (6, -4), (-3, 0), (3, 0), (-7, 1), (7, 1), (0, 5), (-4, 5), (4, 5), (0, 9.5), (-2.5, 9), (2.5, 9))]
    items = [("p", d, col, 1.0), ("clip", d, [
        ("p", FULL + ellipse(cx - 3, cy - 2, 12, 13), shade(col, 0.2), 1.0, "eo"),
        ("p", "".join(ellipse(x, y, 0.55, 0.85) for x, y in seeds), "#FBE7A1", 0.95),
        ("p", ellipse(cx - 6.5, cy - 5, 2.5, 1.3, -30), WHITE, 0.4)])]
    for deg in (-80, -40, 0, 40, 80):
        items += flat(leaf(cx, cy - 8.5, 6, 2.1, deg), LEAF)
    items += bar(cx, cy - 9, cx + 1, cy - 13.5, 1.5, LEAF_DARK)
    return items, 12


def cherries(col="#B8203A"):
    out = bar(18.5, 30, 25, 14, 1.2, STEM) + bar(30.5, 31, 25, 14, 1.2, STEM)
    out += leafy(25.5, 14.5, 8, 3, 70)
    out += ball(18, 32, 6.3, col, 0.25) + ball(30.5, 33, 6.3, shade(col, 0.05), 0.25)
    return out, 13


def grapes(col="#7C4B9A"):
    lay = [(19, 20), (25, 19.5), (31, 20), (16.5, 25.5), (22.2, 25.5), (28, 25.5), (33, 25.8),
           (19.5, 31), (25.2, 31), (30.6, 31), (22.5, 36.5), (28, 36.5)]
    out = bar(25, 18, 26.5, 11, 1.5, STEM) + leafy(27, 13, 9, 3.6, 75)
    for i, (x, y) in enumerate(lay):
        out += ball(x, y, 3.6, shade(col, 0.08 * (i % 3)), 0.25)
    return out, 12


def banana(col="#F4CB45", tip="#6B4A2B"):
    def one(dx, dy, deg, c):
        cx, cy = 24 + dx, 30 + dy
        p = [(-14, -6), (-8, 6), (8, 7), (14, -4)]
        P = [rot(cx + x, cy + y, cx, cy, deg) for x, y in p]
        Q = [rot(cx + x, cy + y, cx, cy, deg) for x, y in ((-13, -7), (-5, 0), (5, 1), (14, -5.5))]
        d = (f"M{f(P[0][0])},{f(P[0][1])}C{f(P[1][0])},{f(P[1][1])} {f(P[2][0])},{f(P[2][1])} {f(P[3][0])},{f(P[3][1])}"
             f"L{f(Q[3][0])},{f(Q[3][1])}C{f(Q[2][0])},{f(Q[2][1])} {f(Q[1][0])},{f(Q[1][1])} {f(Q[0][0])},{f(Q[0][1])}Z")
        it = [("p", d, c, 1.0), ("clip", d, [("p", FULL + ellipse(cx, cy - 4, 18, 7.5, deg), shade(c, 0.2), 1.0, "eo")])]
        it += flat(circle(P[0][0] + 0.3, P[0][1] - 0.4, 1.5), tip)
        it += bar(Q[3][0], Q[3][1], Q[3][0] + 2.5, Q[3][1] - 2.5, 2.2, "#8BA448")
        return it
    return one(-1, -3, -8, shade(col, 0.06)) + one(1, 3, 0, col), 14


def pear(col="#B9C94A", blush=None):
    cx = 24
    d = circle(cx, 33, 9.5) + circle(cx - 0.5, 23, 6.3) + poly([(cx - 9.3, 31), (cx + 9, 31), (cx + 5.6, 23), (cx - 6.2, 23)])
    kids = [("p", FULL + circle(cx - 3, 27, 13.5), shade(col, 0.2), 1.0, "eo"),
            ("p", ellipse(cx - 3.5, 22, 1.8, 1.1, -40), WHITE, 0.42)]
    if blush:
        kids.insert(0, ("p", circle(cx + 4, 31, 5.5), blush, 0.45))
    out = [("p", d, col, 1.0), ("clip", d, kids)]
    out += bar(cx - 0.5, 17.5, cx + 1.5, 12.5, 1.5, STEM) + leafy(cx + 1.2, 15, 6.5, 2.6, 60)
    return out, 12


def pineapple():
    cx, cy = 24, 31
    out = []
    for deg, ln in ((-40, 10), (-15, 13), (0, 15), (15, 13), (40, 10)):
        out += flat(leaf(cx, cy - 8, ln, 2.3, deg), LEAF_DARK if deg % 30 else LEAF)
    d = ellipse(cx, cy, 8.8, 11)
    lines = ""
    for k in range(-4, 5):
        lines += stroke_line(cx - 12 + k * 4.5, cy - 12, cx + 12 + k * 4.5, cy + 12, 0.7)
        lines += stroke_line(cx + 12 + k * 4.5, cy - 12, cx - 12 + k * 4.5, cy + 12, 0.7)
    out += [("p", d, "#E7A93A", 1.0), ("clip", d, [("p", lines, "#B9772A", 0.6),
                                                  ("p", FULL + ellipse(cx - 2, cy - 2.5, 9, 11), shade("#E7A93A", 0.22), 1.0, "eo"),
                                                  ("p", ellipse(cx - 4, cy - 6, 1.8, 3, 20), WHITE, 0.35)])]
    return out, 11


def mango():
    cx, cy = 24, 29
    d = ellipse(cx, cy, 13, 10, -25)
    out = [("p", d, "#F2B233", 1.0), ("clip", d, [
        ("p", ellipse(cx + 6, cy - 5, 10, 8), "#E8573A", 0.7),
        ("p", FULL + ellipse(cx - 2.5, cy - 3, 13, 10, -25), shade("#F2B233", 0.2), 1.0, "eo"),
        ("p", ellipse(cx - 6, cy - 2, 3, 1.4, -40), WHITE, 0.4)])]
    out += bar(cx + 10, cy - 7, cx + 12, cy - 10, 1.5, STEM) + leafy(cx + 11.5, cy - 9, 7, 2.6, 75)
    return out, 13


def avocado():
    cx = 24
    d = circle(cx, 31, 10.5) + circle(cx, 21, 7) + poly([(cx - 10.3, 29), (cx + 10.3, 29), (cx + 7, 21), (cx - 7, 21)])
    inner = circle(cx, 31, 8.6) + circle(cx, 21.5, 5.4) + poly([(cx - 8.4, 29.5), (cx + 8.4, 29.5), (cx + 5.4, 21.5), (cx - 5.4, 21.5)])
    out = solid(d, "#3D6B35", circle(cx - 2, 27, 13))
    out += flat(inner, "#D7E58C")
    out += [("clip", inner, [("p", FULL + circle(cx, 29, 7.5), "#B9D46A", 0.6, "eo")])]
    out += ball(cx, 31.5, 4.6, "#8A5236", 0.25)
    return out, 12


def kiwi():
    whole = oval(29, 25, 9, 7.5, "#8C6A43", -20)
    cx, cy, r = 20, 31, 8.8
    out = whole + flat(circle(cx, cy, r), "#8C6A43") + flat(circle(cx, cy, r - 1.1), "#8DBF3F")
    out += flat(circle(cx, cy, r - 3.3), "#B9DA6A", 0.9)
    seeds = "".join(ellipse(cx + 4 * math.cos(math.radians(a)), cy + 4 * math.sin(math.radians(a)), 0.45, 0.9, a + 90) for a in range(0, 360, 24))
    out += flat(seeds, "#2A1D2E") + flat(ellipse(cx, cy, 2.2, 1.6), "#F1F5D2")
    return out, 13


def watermelon():
    cx, cy = 24, 36
    rind = f"M{cx - 15},{cy - 4}A15,15 0 0,0 {cx + 15},{cy - 4}Z"
    pith = f"M{cx - 13.4},{cy - 4}A13.4,13.4 0 0,0 {cx + 13.4},{cy - 4}Z"
    flesh = f"M{cx - 12.2},{cy - 4}A12.2,12.2 0 0,0 {cx + 12.2},{cy - 4}Z"
    rind = rind.replace(f"A15,15 0 0,0", "A15,15 0 0,0")
    # Draw as a wedge seen from the front: an upside-down half disc.
    out = flat(f"M{cx - 15},{cy - 16}A15,15 0 0,0 {cx + 15},{cy - 16}Z".replace(f"{cy - 16}", f"{cy - 16}"), "#3E8A4A")
    out = flat(f"M{cx - 15},{cy - 15}A15,15 0 0,0 {cx + 15},{cy - 15}Z", "#3E8A4A")
    out += flat(f"M{cx - 13.5},{cy - 15}A13.5,13.5 0 0,0 {cx + 13.5},{cy - 15}Z", "#E9F2C9")
    fl = f"M{cx - 12.3},{cy - 15}A12.3,12.3 0 0,0 {cx + 12.3},{cy - 15}Z"
    out += [("p", fl, "#EC4E57", 1.0), ("clip", fl, [("p", FULL + circle(cx - 3, cy - 18, 13), shade("#EC4E57", 0.15), 1.0, "eo")])]
    seeds = [(cx - 6, cy - 11), (cx, cy - 10), (cx + 6, cy - 11), (cx - 3, cy - 6.5), (cx + 3, cy - 6.5), (cx, cy - 3.5)]
    out += flat("".join(ellipse(x, y, 0.6, 1.1) for x, y in seeds), INK)
    return out, 14


def melon():
    cx = 24
    out = oval(cx + 4, 25, 11, 9, "#C9C47A", 0)
    lines = "".join(stroke_line(cx - 8 + i * 4, 15, cx - 4 + i * 4, 35, 0.6) for i in range(7))
    out += [("clip", ellipse(cx + 4, 25, 11, 9), [("p", lines, "#8E8A4A", 0.4)])]
    w = f"M{cx - 13},{29}A11,11 0 0,0 {cx + 9},{29}Z"
    out += flat(w, "#B7B36A")
    w2 = f"M{cx - 11.6},{29}A9.6,9.6 0 0,0 {cx + 7.6},{29}Z"
    out += flat(w2, "#F3A45E")
    out += flat(f"M{cx - 7},{29}A5,4 0 0,0 {cx + 3},{29}Z", "#E98A3E", 0.7)
    return out, 14


def peach(col="#F4A261", blush="#E76F51"):
    return round_fruit(col, r=12, crease=True, blush=blush, leaf_col=LEAF)


def plum():
    return round_fruit("#7A3B69", r=11.5, squash=1.02, crease=True, leaf_col=LEAF_DARK)


def apricots():
    a, _ = round_fruit("#F5A54A", r=9, cy=31, crease=True, blush="#E8743B", leaf_col=None, stem=False)
    b, _ = round_fruit("#F5A54A", r=8.5, cy=27, crease=True, blush="#E8743B", leaf_col=LEAF)
    return translate(b, 6, -1) + translate(a, -5, 2), 14


def figs():
    def one(cx, cy, s, c):
        d = f"M{cx},{cy - 11 * s}C{cx + 3 * s},{cy - 6 * s} {cx + 10 * s},{cy - 3 * s} {cx + 9 * s},{cy + 4 * s}" \
            f"C{cx + 8 * s},{cy + 10 * s} {cx - 8 * s},{cy + 10 * s} {cx - 9 * s},{cy + 4 * s}C{cx - 10 * s},{cy - 3 * s} {cx - 3 * s},{cy - 6 * s} {cx},{cy - 11 * s}Z"
        return solid(d, c, circle(cx - 2 * s, cy - 1 * s, 10 * s), hl_dot(cx - 4.5 * s, cy - 1 * s, 1.8, 1)) + bar(cx, cy - 10.5 * s, cx + 1, cy - 13 * s, 1.4, STEM)
    out = one(29, 27, 0.85, "#6E3A5E")
    cx, cy = 19, 31
    out += one(cx, cy, 0.95, "#7A4468")
    return out, 13


def dates():
    out = []
    for cx, cy, deg in ((17, 33, -20), (31, 33, 25), (24, 25, -5)):
        out += oval(cx, cy, 7, 4.2, "#7A3E26", deg, 0.25)
    return out, 13


def coconut():
    out = ball(29, 25, 10, "#7A5232", 0.25)
    out += flat(circle(26, 20, 0.9) + circle(29.5, 19, 0.9) + circle(28, 22.5, 0.9), "#4B3220")
    cx, cy = 19, 33
    out += flat(f"M{cx - 10},{cy - 2}A10,8 0 0,0 {cx + 10},{cy - 2}Z", "#7A5232")
    out += flat(ellipse(cx, cy - 2, 10, 3.2), "#7A5232")
    out += flat(ellipse(cx, cy - 2, 8.6, 2.4), "#FBF6EC")
    return out, 14


def pomegranate():
    out = []
    cx, cy = 24, 29
    out += flat(poly([(cx - 3.2, cy - 10), (cx - 3.8, cy - 14.5), (cx - 1.5, cy - 12.5), (cx, cy - 15), (cx + 1.5, cy - 12.5), (cx + 3.8, cy - 14.5), (cx + 3.2, cy - 10)]), "#9E1F2F")
    out += solid(ellipse(cx, cy, 12, 11.2), "#C42A3A", lit_ellipse(cx, cy, 12, 11.2), hl_dot(cx - 6, cy - 5, 2.6, 1.4))
    return out, 13


def papaya():
    cx, cy = 24, 29
    out = flat(ellipse(cx, cy, 14, 9.5, -15), "#7CA548")
    out += flat(ellipse(cx, cy, 12.7, 8.3, -15), "#F28A4E")
    out += flat(ellipse(cx + 1, cy, 7, 3.8, -15), "#E2683A")
    pts = [rot(cx + 1 + x, cy + y, cx, cy, -15) for x, y in ((-4, -1), (-2, 1), (0, -1.5), (2, 1), (4, -0.5), (-1, 0.3), (1.5, -0.3), (3, 1.5), (-3, 1.4))]
    out += dots(pts, 0.9, INK)
    return out, 15


def plantain():
    items, w = banana("#C4C24E", "#4B3A2A")
    return items, w


def coconut_like():
    return coconut()


def rhubarb():
    out = []
    for x, tilt, c in ((18, -10, "#C8364F"), (24, 0, "#D9475A"), (30, 10, "#B82F48")):
        out += bar(24 + (x - 24) * 0.4, 40, x + tilt * 0.3, 16, 4, c)
        out += [("clip", stroke_line(24 + (x - 24) * 0.4, 40, x + tilt * 0.3, 16, 4), [("p", stroke_line(24 + (x - 24) * 0.4 + 1.4, 40, x + tilt * 0.3 + 1.4, 16, 2), shade(c, 0.2), 1.0)])]
    out += leafy(18, 18, 11, 6, -35, "#4C9A50") + leafy(30, 17, 11, 6, 40, "#3E8A48")
    return out, 10


# ---------------------------------------------------------------- vegetables

def root(col, top=LEAF, length=26, width=6.5, deg=-28, ridges=True, fronds=3, cx=24, cy=27):
    """Carrot or parsnip: a long tapered root with leafy tops."""
    a = (cx - length / 2, cy)
    P = lambda x, y: rot(x, y, cx, cy, deg + 90)
    base1, base2 = P(cx - width, cy - length / 2), P(cx + width, cy - length / 2)
    tip = P(cx, cy + length / 2)
    c1, c2 = P(cx - width * 0.8, cy + length * 0.15), P(cx + width * 0.8, cy + length * 0.15)
    capl, capr = P(cx - width, cy - length / 2 - 2.5), P(cx + width, cy - length / 2 - 2.5)
    d = (f"M{f(base1[0])},{f(base1[1])}C{f(capl[0])},{f(capl[1])} {f(capr[0])},{f(capr[1])} {f(base2[0])},{f(base2[1])}"
         f"Q{f(c2[0])},{f(c2[1])} {f(tip[0])},{f(tip[1])}Q{f(c1[0])},{f(c1[1])} {f(base1[0])},{f(base1[1])}Z")
    kids = [("p", FULL + "".join([]) + ellipse(*P(cx - 2.2, cy - 1), width * 0.95, length * 0.62, deg), shade(col, 0.2), 1.0, "eo")]
    if ridges:
        r = ""
        for t in (-0.25, 0.0, 0.25):
            s1, s2 = P(cx - width * 0.7, cy + length * t), P(cx - width * 0.1, cy + length * t + 0.8)
            r += stroke_line(s1[0], s1[1], s2[0], s2[1], 0.7)
        kids.append(("p", r, shade(col, 0.35), 0.5))
    out = []
    top_pt = P(cx, cy - length / 2 - 1)
    for i in range(fronds):
        dd = deg + (i - (fronds - 1) / 2) * 22
        out += flat(leaf(top_pt[0], top_pt[1], 10, 2.3, dd), top if i % 2 == 0 else shade(top, 0.12))
    out += [("p", d, col, 1.0), ("clip", d, kids)]
    return out, 13


def carrots():
    a, _ = root("#EE7B30", deg=-35, cx=22, cy=29, length=25)
    b, _ = root("#F28C3C", deg=-15, cx=28, cy=27, length=22, width=5.5)
    return b + a, 13


def parsnips():
    a, _ = root("#EADBB4", top="#6FA35B", deg=-30, cx=23, cy=28, length=27)
    return a, 12


def bulb(col, line, cx=24, cy=30, r=11, tip=7, roots=True, papery=None):
    d = (f"M{cx},{cy - r - tip}C{cx + 2},{cy - r - 1} {cx + r + 1},{cy - r * 0.6} {cx + r},{cy + 1}"
         f"C{cx + r - 1},{cy + r * 0.85} {cx - r + 1},{cy + r * 0.85} {cx - r},{cy + 1}"
         f"C{cx - r - 1},{cy - r * 0.6} {cx - 2},{cy - r - 1} {cx},{cy - r - tip}Z")
    lines = ""
    for k in (-0.55, 0, 0.55):
        lines += f"M{cx},{cy - r - tip + 2}Q{f(cx + k * r * 1.5)},{cy - 2} {f(cx + k * r * 0.6)},{f(cy + r * 0.75)}"
    stroke = "".join(stroke_line(cx, cy - r - tip + 3, cx + k * r * 0.95, cy + r * 0.2, 0.6) for k in (-0.6, -0.2, 0.2, 0.6))
    out = []
    if roots:
        out += flat("".join(stroke_line(cx, cy + r * 0.7, cx + k, cy + r * 0.7 + 2.5, 0.7) for k in (-2, 0, 2)), shade(col, 0.3))
    out += [("p", d, col, 1.0), ("clip", d, [("p", stroke, line, 0.45),
                                             ("p", FULL + circle(cx - 2.5, cy - 2.5, r + 1), shade(col, 0.2), 1.0, "eo"),
                                             ("p", ellipse(cx - r * 0.5, cy - 2, 1.8, 3, 20), WHITE, 0.35)])]
    return out, r + 2


def onion():
    return bulb("#D9A050", "#9A6428")


def red_onion():
    out, w = bulb("#9B3B6B", "#5E1F43")
    return out, w


def shallot():
    a, _ = bulb("#C77A6A", "#8A4A40", cx=19, cy=31, r=7.5, tip=6)
    b, _ = bulb("#B86B5D", "#7A3D33", cx=29, cy=30, r=8, tip=7)
    return a + b, 13


def garlic():
    cx, cy = 24, 30
    out = []
    cloves = [(-6, 1, 6.2, 9, -12), (6, 1, 6.2, 9, 12), (0, 0, 6.8, 10.5, 0)]
    for dx, dy, rx, ry, deg in cloves:
        out += solid(ellipse(cx + dx, cy + dy, rx, ry, deg), "#F3EBDD", lit_ellipse(cx + dx, cy + dy, rx, ry, deg), None, 0.12)
    out += flat(poly([(cx - 2, cy - 9), (cx, cy - 15), (cx + 2, cy - 9)]), "#E6DAC6")
    out += flat(ellipse(cx - 2, cy - 3, 1.4, 3.5, 10), WHITE, 0.6)
    out += flat("".join(stroke_line(cx, cy + 10, cx + k, cy + 12, 0.6) for k in (-2, 0, 2)), "#B9A88E")
    return out, 13


def potato(col="#C99A5B", n=2):
    out = oval(30, 30, 9, 7, shade(col, 0.05), 20)
    out += oval(19, 32, 10, 7.5, col, -10)
    out += dots([(15, 30), (21, 34), (23, 29.5), (32, 27), (28, 32)], 0.6, shade(col, 0.4), 0.7)
    return out, 15


def sweet_potato():
    cx, cy = 24, 30
    d = f"M{cx - 15},{cy + 2}C{cx - 10},{cy - 9} {cx + 8},{cy - 9} {cx + 15},{cy - 2}C{cx + 10},{cy + 9} {cx - 8},{cy + 9} {cx - 15},{cy + 2}Z"
    return solid(d, "#B85B3E", ellipse(cx - 2, cy - 2.5, 15, 7), ellipse(cx - 5, cy - 4, 3, 1.1, -10)), 15


def beet(col="#8E1F4A", leaves=True, tail=True, cx=24, cy=31, r=9.5):
    out = []
    if leaves:
        out += bar(cx - 1, cy - r + 1, cx - 5, cy - r - 6, 1.4, "#B8355F") + bar(cx + 1, cy - r + 1, cx + 5, cy - r - 6, 1.4, "#B8355F")
        out += leafy(cx - 5, cy - r - 5, 9, 3.6, -30, "#3E8A48") + leafy(cx + 5, cy - r - 5, 9, 3.6, 30, LEAF)
    if tail:
        out += bar(cx, cy + r - 1, cx + 1.5, cy + r + 4, 1, col)
    out += ball(cx, cy, r, col, 0.25)
    return out, 12


def radishes():
    out = []
    for cx, cy, r in ((18, 32, 6.5), (29.5, 31, 7)):
        o, _ = beet("#D93A5A", True, True, cx, cy, r)
        out += o
        out += [("clip", circle(cx, cy, r), [("p", circle(cx + 1, cy + r + 1.5, r * 0.75), "#FBEFF2", 1.0)])]
    return out, 14


def turnip():
    out, w = beet("#F3EEE8", True, True)
    out += [("clip", circle(24, 31, 9.5), [("p", circle(24, 18, 11), "#9C5A9A", 1.0)])]
    return out, w


def celery_root():
    out = []
    out += flat("".join(stroke_line(24 + k, 38, 24 + k * 1.6, 41.5, 0.8) for k in (-5, -2, 1, 4)), "#9C876A")
    out += solid(ellipse(24, 30, 12, 10), "#D9C9A3", lit_ellipse(24, 30, 12, 10), None, 0.2)
    out += dots([(19, 28), (27, 26), (22, 34), (29, 33)], 0.8, "#A99474", 0.7)
    out += bar(22, 21, 20, 14, 2, "#7FAE60") + bar(26, 21, 28, 14, 2, "#7FAE60")
    return out, 13


def jicama():
    out, w = beet("#C9A774", False, True, r=10.5)
    out += bar(24, 20.5, 24.5, 17, 1.6, STEM)
    return out, w


def bell_pepper(col="#E2442F"):
    cx, cy = 24, 30
    d = circle(cx - 5, cy, 7.8) + circle(cx + 5, cy, 7.8) + circle(cx, cy + 2.5, 8) + ellipse(cx, cy - 4, 11.5, 7)
    lobes = stroke_line(cx - 1.5, cy - 7, cx - 1.8, cy + 8, 0.9)
    out = [("p", d, col, 1.0), ("clip", d, [("p", lobes + stroke_line(cx + 4.5, cy - 7, cx + 5, cy + 7, 0.9), shade(col, 0.3), 0.35),
                                           ("p", FULL + circle(cx - 3, cy - 3, 13), shade(col, 0.2), 1.0, "eo"),
                                           ("p", ellipse(cx - 7, cy - 4, 1.5, 3.2, 15), WHITE, 0.42)])]
    out += flat(ellipse(cx, cy - 10, 4.5, 1.8), LEAF_DARK)
    out += bar(cx, cy - 10, cx + 2, cy - 15.5, 2.2, LEAF_DARK)
    return out, 13


def chili(col="#D8322B", stem_col=LEAF_DARK, length=1.0, deg=0):
    cx, cy = 24, 28
    s = length
    d = (f"M{cx - 10 * s},{cy - 5}C{cx - 2 * s},{cy - 9} {cx + 8 * s},{cy - 6} {cx + 13 * s},{cy + 9}"
         f"C{cx + 6 * s},{cy + 1} {cx - 2 * s},{cy + 3} {cx - 10 * s},{cy + 2}Z")
    out = [("p", d, col, 1.0), ("clip", d, [("p", FULL + ellipse(cx, cy - 4, 18 * s, 5.5, 18), shade(col, 0.22), 1.0, "eo"),
                                           ("p", ellipse(cx - 2, cy - 4.5, 4.5, 0.9, 8), WHITE, 0.45)])]
    out += flat(ellipse(cx - 10.5 * s, cy - 1.5, 2.4, 3.8), stem_col)
    out += bar(cx - 11.5 * s, cy - 2, cx - 15 * s, cy - 6, 1.8, stem_col)
    return out, 13


def chili_pepper():
    a, _ = chili("#D8322B")
    b, _ = chili("#E8572F")
    return translate(b, 1, -6) + translate(a, -1, 4), 14


def jalapeno():
    a, _ = chili("#3F8A3A", "#2F6A2E", 0.95)
    return translate(a, 0, 2), 13


def eggplant():
    cx, cy = 25, 30
    d = f"M{cx - 9},{cy - 9}C{cx - 4},{cy - 13} {cx + 3},{cy - 8} {cx + 8},{cy - 2}C{cx + 16},{cy + 7} {cx + 6},{cy + 15} {cx - 2},{cy + 9}" \
        f"C{cx - 7},{cy + 5} {cx - 12},{cy - 4} {cx - 9},{cy - 9}Z"
    out = solid(d, "#5B2C6F", ellipse(cx - 1, cy - 2, 12, 9, 40), ellipse(cx - 6, cy - 5, 3, 1.2, 40))
    out += flat(leaf(cx - 8, cy - 9, 6, 3, 110) + leaf(cx - 8, cy - 9, 6, 3, 200) + leaf(cx - 8, cy - 9, 5, 2.5, 160), "#4E8A3E")
    out += bar(cx - 8, cy - 9, cx - 12, cy - 13, 2, "#4E8A3E")
    return out, 13


def long_veg(col, cx=24, cy=29, length=30, width=8, deg=-25, bumps=None, end=None, stripes=None):
    d = ellipse(cx, cy, length / 2, width / 2, deg)
    kids = []
    if stripes:
        st = "".join(stroke_line(*rot(cx - length / 2, cy + k, cx, cy, deg), *rot(cx + length / 2, cy + k, cx, cy, deg), 0.8) for k in (-2, 0, 2))
        kids.append(("p", st, stripes, 0.35))
    kids.append(("p", FULL + ellipse(cx - 1, cy - 1.8, length / 2, width / 2.1, deg), shade(col, 0.22), 1.0, "eo"))
    kids.append(("p", ellipse(*rot(cx - 4, cy - width * 0.25, cx, cy, deg), length * 0.25, 0.8, deg), WHITE, 0.4))
    if bumps:
        pts = [rot(cx + x, cy + y, cx, cy, deg) for x, y in ((-9, -1), (-4, 1.5), (1, -1.5), (6, 1), (10, -0.5), (-12, 1))]
        kids.append(("p", "".join(circle(x, y, 0.6) for x, y in pts), bumps, 0.6))
    out = [("p", d, col, 1.0), ("clip", d, kids)]
    if end:
        ex, ey = rot(cx + length / 2 - 0.5, cy, cx, cy, deg)
        out += flat(circle(ex, ey, width * 0.28), end)
    return out, 14


def cucumber():
    a, _ = long_veg("#4C8F3E", bumps="#2F6A2E", length=31, width=8.5)
    return a, 14


def zucchini():
    a, _ = long_veg("#3F7A38", cx=24, cy=29, length=30, width=8, deg=-25, stripes="#9BC27A", end="#7B9A4E")
    return a, 14


def broccoli(col="#3E8A48"):
    cx = 24
    out = flat(poly([(cx - 3, 26), (cx + 3, 26), (cx + 2.5, 40), (cx - 2.5, 40)]), "#9AC27A")
    out += flat(poly([(cx - 1, 31), (cx - 7, 27), (cx - 6, 26), (cx, 29)]), "#9AC27A")
    out += flat(poly([(cx + 1, 30), (cx + 7, 26.5), (cx + 6, 25.5), (cx, 28)]), "#9AC27A")
    flor = [(cx - 8, 24, 5.5), (cx + 8, 24, 5.5), (cx - 4, 18, 6), (cx + 4, 17.5, 6), (cx, 23, 6)]
    d = "".join(circle(x, y, r) for x, y, r in flor)
    out += [("p", d, col, 1.0), ("clip", d, [("p", FULL + circle(cx - 2, 18, 11), shade(col, 0.22), 1.0, "eo"),
                                            ("p", "".join(circle(x - 1.5, y - 1.5, 1.2) for x, y, r in flor), tint(col, 0.35), 0.7)])]
    return out, 11


def cauliflower():
    cx = 24
    out = leafy(cx - 7, 38, 13, 5, -60, LEAF) + leafy(cx + 7, 38, 13, 5, 60, LEAF_DARK)
    flor = [(cx - 7, 28, 5.5), (cx + 7, 28, 5.5), (cx - 3.5, 22, 6), (cx + 4, 22, 6), (cx, 29, 6.5)]
    d = "".join(circle(x, y, r) for x, y, r in flor)
    out += [("p", d, "#F2E8D2", 1.0), ("clip", d, [("p", FULL + circle(cx - 2, 23, 11), "#D9CBAE", 1.0, "eo")])]
    out += leafy(cx - 3, 40, 9, 4.5, -25, "#5FAE6A") + leafy(cx + 3, 40, 9, 4.5, 25, LEAF)
    return out, 12


def cabbage(col="#9BC77A", vein="#E6F0C8"):
    cx, cy = 24, 29
    out = leafy(cx - 7, cy + 9, 12, 6, -60, shade(col, 0.1), False) + leafy(cx + 7, cy + 9, 12, 6, 60, shade(col, 0.1), False)
    d = circle(cx, cy, 11)
    veins = "".join(stroke_line(cx, cy + 9, cx + k * 4, cy - 9, 0.7) for k in (-2, -1, 0, 1, 2))
    out += [("p", d, col, 1.0), ("clip", d, [("p", veins, vein, 0.6),
                                            ("p", f"M{cx - 11},{cy - 3}Q{cx},{cy - 9} {cx + 11},{cy - 1}L{cx + 12},{cy + 12}L{cx - 12},{cy + 12}Z", shade(col, 0.08), 1.0),
                                            ("p", FULL + circle(cx - 2, cy - 2.5, 11), shade(col, 0.2), 1.0, "eo")])]
    return out, 13


def lettuce():
    cx = 24
    out = []
    for deg, ln, c in ((-55, 15, "#7DBA5A"), (55, 15, "#7DBA5A"), (-25, 17, "#94C96A"), (25, 17, "#94C96A"), (0, 18, "#A8D67A")):
        out += leafy(cx, 40, ln, 7.5, deg, c)
    return out, 12


def leafy_greens(col="#2F7A4A", n=3, frill=False):
    out = []
    for i, deg in enumerate((-30, 30, 0)[:n]):
        c = shade(col, 0.08 * i) if i < 2 else col
        out += bar(24, 41, 24 + math.sin(math.radians(deg)) * 6, 41 - math.cos(math.radians(deg)) * 6, 1.6, tint(col, 0.4))
        bx, by = 24 + math.sin(math.radians(deg)) * 5, 41 - math.cos(math.radians(deg)) * 5
        out += leafy(bx, by, 19, 7, deg, c)
        if frill:
            pts = []
            for t in range(1, 9):
                y = by - t * 2.1
                for side in (-1, 1):
                    w = 7 * math.sin(math.pi * t / 9) * 0.95
                    pts.append(rot(bx + side * w, y, bx, by, deg))
            out += dots(pts, 1.5, c)
    return out, 12


def bok_choy():
    cx = 24
    out = []
    for deg, c in ((-22, "#2F7A4A"), (22, "#2F7A4A"), (0, "#3E8A48")):
        bx, by = cx + math.sin(math.radians(deg)) * 2, 41
        out += leafy(*rot(bx, by - 13, bx, by, deg), 15, 6.5, deg, c)
        out += flat(leaf(bx, by, 17, 3.2, deg), "#EEF2DA")
    return out, 10


def brussels_sprouts():
    out = []
    for cx, cy, r in ((17, 33, 6.5), (31, 33, 6.5), (24, 25, 6.8)):
        out += ball(cx, cy, r, "#6FAE4E", 0.22, False)
        out += flat(f"M{cx - r},{cy}Q{cx},{cy - r * 0.9} {cx + r},{cy + 0.5}Q{cx},{cy - r * 0.4} {cx - r},{cy}Z", "#4E8F3A", 0.8)
        out += flat(f"M{cx - r * 0.8},{cy + r * 0.4}Q{cx},{cy - r * 0.2} {cx + r * 0.85},{cy + r * 0.45}Q{cx},{cy + r * 0.1} {cx - r * 0.8},{cy + r * 0.4}Z", "#4E8F3A", 0.6)
    return out, 14


def pea_pod(col="#5FA343", seed="#8CC65A", n=5, open_=True, cx=24, cy=29, deg=-20, length=30):
    out = []
    d = f"M{cx - length / 2},{cy}Q{cx},{cy + 9} {cx + length / 2},{cy - 2}Q{cx},{cy + 2} {cx - length / 2},{cy}Z"
    d = (f"M{f(cx - length / 2)},{f(cy)}C{f(cx - 6)},{f(cy + 9)} {f(cx + 8)},{f(cy + 8)} {f(cx + length / 2)},{f(cy - 3)}"
         f"C{f(cx + 6)},{f(cy - 4)} {f(cx - 8)},{f(cy - 4)} {f(cx - length / 2)},{f(cy)}Z")
    out += solid(d, col, ellipse(cx - 1, cy - 2, length / 2, 5), None, 0.22)
    if open_:
        for i in range(n):
            x = cx - length * 0.32 + i * length * 0.16
            y = cy + 0.6 - 2.2 * math.sin(math.pi * (i + 0.5) / n) + 1.2
            out += ball(x, y, 2.6, seed, 0.2)
    out = [it for it in out]
    return out, 15


def peas():
    return pea_pod()


def green_beans():
    out = []
    for i, (dy, deg) in enumerate(((-6, -14), (0, -8), (6, -2))):
        cx, cy = 24, 29 + dy
        d = (f"M{cx - 15},{cy + 1}C{cx - 5},{cy - 3} {cx + 5},{cy - 3} {cx + 15},{cy - 3}"
             f"C{cx + 5},{cy + 1} {cx - 5},{cy + 2.5} {cx - 15},{cy + 1}Z")
        out += solid(d, ["#4E9A3E", "#5FAE4A", "#459036"][i], ellipse(cx, cy - 1.5, 16, 2), None)
    return out, 15


def edamame():
    out = []
    for cx, cy, deg, c in ((23, 25, -18, "#7FB356"), (25, 34, 8, "#6FA84A")):
        pts = [rot(cx + k * 6, cy, cx, cy, deg) for k in (-1, 0, 1)]
        e1, e2 = rot(cx - 10.5, cy + 0.5, cx, cy, deg), rot(cx + 10.5, cy - 0.5, cx, cy, deg)
        d = "".join(circle(x, y, 4.4) for x, y in pts) + stroke_line(e1[0], e1[1], e2[0], e2[1], 4.5)
        out += [("p", d, c, 1.0), ("clip", d, [("p", FULL + "".join(circle(x - 1, y - 1.4, 4.3) for x, y in pts), shade(c, 0.2), 1.0, "eo"),
                                              ("p", "".join(ellipse(x - 1.5, y - 1.8, 1.4, 0.8, deg - 30) for x, y in pts), WHITE, 0.45)])]
    return out, 14


def asparagus():
    out = []
    for i, x in enumerate((18, 21, 24, 27, 30)):
        top = 12 + abs(i - 2) * 2
        c = ["#5E9A3E", "#6FAE4A", "#4E8F35", "#6FAE4A", "#5E9A3E"][i]
        out += bar(x, 40, x + (i - 2) * 0.6, top, 2.8, c)
        tx = x + (i - 2) * 0.6
        out += flat(leaf(tx, top + 4, 5.5, 2.1, 0), "#7A5A8A" if i % 2 else "#4E7A35")
        out += flat("".join(leaf(tx - 1.3, top + 10 + k * 7, 2.5, 0.8, -40) for k in range(3)), shade(c, 0.25), 0.8)
    out += flat(rrect(16, 31, 16, 3, 1), TOMATO)
    return out, 10


def corn():
    cx, cy = 24, 28
    out = leafy(cx - 2, 41, 24, 5, -30, "#8FBF5A", False) + leafy(cx + 2, 41, 24, 5, 32, "#7AAE4A", False)
    d = ellipse(cx, cy, 6.5, 13)
    grid = ""
    for row in range(-7, 8):
        for col in (-2, -1, 0, 1, 2):
            grid += ellipse(cx + col * 2.6 + (row % 2) * 0.4, cy + row * 1.95, 1.15, 0.9)
    out += [("p", d, "#E3A72F", 1.0), ("clip", d, [("p", grid, "#F6CF4E", 1.0),
                                                  ("p", FULL + ellipse(cx - 1.5, cy - 1, 6.5, 13), INK, 0.12, "eo")])]
    out += leafy(cx - 1, 41, 16, 5, -12, "#9ACB62", False)
    return out, 12


def okra():
    out = []
    for cx, deg, c in ((18, -20, "#5F9E45"), (25, 5, "#4E8F3A"), (31, 25, "#6AAA4E")):
        d = leaf(cx, 40, 24, 3.6, deg)
        out += solid(d, c, leaf(cx - 1, 40, 24, 3.4, deg), None)
        cap = rot(cx, 17, cx, 40, deg)
        out += flat(circle(*rot(cx, 17.5, cx, 40, deg), 1.8), "#8A9A4A")
    return out, 11


def mushroom(cx, cy, s, cap="#B88A6A", stem="#F1E6D4", gill="#8A6650"):
    out = flat(rrect(cx - 3 * s, cy - 2 * s, 6 * s, 11 * s, 2.5 * s), stem)
    out += [("clip", rrect(cx - 3 * s, cy - 2 * s, 6 * s, 11 * s, 2.5 * s), [("p", rrect(cx + 0.8 * s, cy - 2 * s, 3 * s, 11 * s, 1), "#D9CBB6", 1.0)])]
    d = f"M{cx - 10 * s},{cy}C{cx - 10 * s},{cy - 12 * s} {cx + 10 * s},{cy - 12 * s} {cx + 10 * s},{cy}Q{cx},{cy + 2.5 * s} {cx - 10 * s},{cy}Z"
    out += solid(d, cap, ellipse(cx - 2 * s, cy - 7 * s, 10 * s, 8 * s), ellipse(cx - 4.5 * s, cy - 5.5 * s, 2.6 * s, 1.2 * s, -25))
    return out


def mushrooms():
    out = mushroom(30, 28, 0.75, "#9A6F55") + mushroom(20, 30, 1.0)
    return out, 13


def artichoke():
    cx = 24
    out = bar(cx, 34, cx + 1, 41, 3, "#7A9A55")
    rows = [(33, 11, "#6E9A55"), (28, 10, "#7FAE60"), (23, 8, "#6E9A55"), (18.5, 5.5, "#8FBF6A")]
    for y, w, c in rows:
        for k in range(-2, 3):
            if abs(k) * 3 > w:
                continue
            out += flat(leaf(cx + k * w / 2.6, y + 4, 9, 3.4, k * 14), shade(c, 0.12 if k % 2 else 0))
    return out, 11


def fennel():
    cx = 24
    out = []
    for dx in (-3, 0, 3):
        out += bar(cx + dx * 0.6, 28, cx + dx * 2, 12, 2.2, "#9ACB72")
    fr = "".join(leaf(cx + dx * 2 + s * 1.6, y, 3.5, 0.6, s * 60) for dx in (-3, 0, 3) for y in (12, 15, 18) for s in (-1, 1))
    out += flat(fr, "#5FAE5A")
    d = f"M{cx - 5},{25}C{cx - 14},{29} {cx - 12},{41} {cx},{41}C{cx + 12},{41} {cx + 14},{29} {cx + 5},{25}Z"
    out += solid(d, "#EEF2D2", ellipse(cx - 2, 31, 10, 9), None, 0.15)
    out += flat(stroke_line(cx - 3, 27, cx - 5, 39, 0.7) + stroke_line(cx + 3, 27, cx + 5, 39, 0.7), "#C7D6A0", 0.8)
    return out, 12


def celery():
    out = []
    for dx, c in ((-5, "#9ACB72"), (5, "#8ABE62"), (0, "#A8D67F")):
        out += bar(24 + dx * 0.6, 41, 24 + dx * 1.5, 15, 4.2, c)
        out += [("clip", stroke_line(24 + dx * 0.6, 41, 24 + dx * 1.5, 15, 4.2), [("p", stroke_line(24 + dx * 0.6 + 1.2, 41, 24 + dx * 1.5 + 1.2, 15, 1), shade(c, 0.2), 0.8)])]
    for dx, deg in ((-7, -40), (-2, -10), (3, 15), (8, 45)):
        out += leafy(24 + dx * 0.9, 16, 7, 3, deg, LEAF)
    return out, 9


def leek():
    out = flat(leaf(23, 18, 14, 3.5, -25) + leaf(25, 18, 14, 3.5, 20), "#3E7A48")
    out += [("p", rrect(21, 16, 6, 24, 3), "#F2F2DE", 1.0),
            ("clip", rrect(21, 16, 6, 24, 3), [("p", rrect(19, 10, 10, 13, 0), "#8FBF6A", 1.0), ("p", rrect(25, 10, 3, 32, 0), INK, 0.08)])]
    out += flat("".join(stroke_line(24, 40, 24 + k, 42, 0.5) for k in (-2, 0, 2)), "#C7B89A")
    return out, 8


def green_onion():
    out = []
    for dx in (-3.5, 0, 3.5):
        x = 24 + dx
        out += bar(x, 40, x + dx * 0.9, 9, 2.6, "#4E9A3E")
        out += bar(x, 40, x + dx * 0.2, 30, 3, "#F3F3E2")
        out += [("clip", stroke_line(x, 40, x + dx * 0.9, 9, 2.6), [("p", rrect(x + 0.2, 8, 2, 34, 0), INK, 0.1)])]
    return out, 8


def tomatillos():
    out = []
    for cx, cy, r in ((19, 32, 7), (30, 30, 7.5)):
        out += ball(cx, cy, r, "#9FCB5A", 0.2)
        out += [("clip", circle(cx, cy, r + 2), [("p", circle(cx - r * 0.2, cy - r * 1.35, r * 1.05), "#D9D6A0", 0.9)])]
    return out, 14


def ginger(col="#D9B27A"):
    cx, cy = 24, 30
    d = (ellipse(cx, cy, 11, 5.5, -10) + ellipse(cx - 7, cy - 4, 4, 5, -30) + ellipse(cx + 4, cy - 5.5, 3.5, 5, 20)
         + ellipse(cx + 9, cy + 2, 4, 3.5, 30) + ellipse(cx - 9, cy + 3, 3.5, 3, 0))
    out = [("p", d, col, 1.0), ("clip", d, [("p", FULL + ellipse(cx - 1.5, cy - 3, 13, 8, -10), shade(col, 0.22), 1.0, "eo"),
                                           ("p", "".join(stroke_line(cx + k, cy - 2, cx + k + 1, cy + 3, 0.5) for k in (-6, -1, 5)), shade(col, 0.35), 0.5)])]
    return out, 14


def galangal():
    return ginger("#E2B49A")


def lemongrass():
    out = []
    for dx, c in ((-4, "#C9D68A"), (4, "#B7C972"), (0, "#D7E09A")):
        out += bar(24 + dx * 0.5, 40, 24 + dx * 1.6, 11, 3.6, c)
        out += bar(24 + dx * 0.5, 40, 24 + dx * 0.9, 30, 3.8, "#EDE6C2")
    return out, 8


def herb(leaf_kind, col=LEAF, stem_col=None, stems=5):
    """A bunch of herbs tied with kitchen twine."""
    stem_col = stem_col or shade(col, 0.15)
    out = []
    fan = [(-34, 22), (-16, 26), (0, 28), (16, 26), (34, 22)][:stems]
    bx, by = 24, 40
    for j, (deg, ln) in enumerate(fan):
        tx, ty = rot(bx, by - ln, bx, by, deg)
        c = col if j % 2 == 0 else shade(col, 0.1)
        out += bar(bx, by, tx, ty, 1.2, stem_col)
        steps = (0.45, 0.6, 0.75, 0.9)
        for t in steps:
            px, py = bx + (tx - bx) * t, by + (ty - by) * t
            if leaf_kind == "flat":       # parsley
                for s in (-1, 1):
                    out += flat(leaf(px, py, 6, 2.8, deg + s * 48), c)
            elif leaf_kind == "round":    # cilantro
                for s in (-1, 1):
                    out += flat(circle(*rot(px + s * 2.4, py - 0.8, px, py, deg), 2.3), c)
            elif leaf_kind == "big":      # basil, mint, sage
                if t in (0.6, 0.9):
                    for s in (-1, 1):
                        out += leafy(px, py, 8.5, 3.8, deg + s * 52, c)
            elif leaf_kind == "needle":   # rosemary, tarragon
                for s in (-1, 1):
                    out += flat(leaf(px, py, 6, 1.2, deg + s * 32), c)
            elif leaf_kind == "tiny":     # thyme, oregano, marjoram
                for s in (-1, 1):
                    out += flat(ellipse(*rot(px + s * 2.1, py, px, py, deg), 1.9, 1.3, deg), c)
            elif leaf_kind == "feather":  # dill, chervil
                for s in (-1, 1):
                    for k in (0, 1):
                        out += flat(leaf(px, py, 4.5 + k * 1.5, 0.6, deg + s * (28 + k * 22)), c)
        if leaf_kind in ("big", "flat"):
            out += leafy(tx, ty + 1, 7.5, 3.4, deg, c)
        elif leaf_kind == "round":
            out += flat(circle(tx, ty, 2.4), c)
        else:
            out += flat(leaf(tx, ty + 2.5, 5, 1.2 if leaf_kind != "tiny" else 1.5, deg), c)
    out += flat(rrect(20.5, 34, 7, 2.6, 1), "#C9A774")
    return out, 10


def chives():
    out = []
    for i, dx in enumerate((-4, -2, 0, 2, 4)):
        out += bar(24 + dx * 0.5, 41, 24 + dx * 1.8, 11 + abs(dx), 1.4, ["#3E8A48", "#4FA35F"][i % 2])
    out += ball(24 + 4 * 1.8, 14.5, 2.4, "#B98AC9", 0.2, False)
    out += flat(rrect(20.5, 34, 7, 2.6, 1), "#C9A774")
    return out, 8


def bay_leaf():
    out = leafy(21, 38, 24, 5.5, -18, "#6E8F4E") + leafy(27, 38, 22, 5, 22, "#5E7F42")
    return out, 10


def curry_leaves():
    out = bar(24, 41, 25, 10, 1.1, "#4E7A35")
    for t in range(6):
        y = 37 - t * 4.6
        for s in (-1, 1):
            out += leafy(24.2 + t * 0.15, y, 7, 2.6, s * 60, "#2F7A4A" if s < 0 else "#3E8A48", False)
    out += leafy(25, 12, 6, 2.6, 0, "#3E8A48", False)
    return out, 9


def sprouts():
    out = []
    for i in range(9):
        a = -60 + i * 15
        x2, y2 = rot(24, 16, 24, 38, a)
        out += bar(24, 38, x2, y2, 1, "#F3EEDA")
        out += flat(leaf(x2, y2, 3.2, 1.4, a - 30) + leaf(x2, y2, 3.2, 1.4, a + 30), "#8CC65A")
    return out, 10


def bean_sprouts():
    out = []
    for i in range(8):
        a = -70 + i * 20
        x1, y1 = rot(24, 34, 24, 40, a * 0.3)
        x2, y2 = rot(24, 14, 24, 40, a * 0.55)
        out += [("p", f"M{f(x1)},{f(y1)}Q{f((x1 + x2) / 2 + 4)},{f((y1 + y2) / 2)} {f(x2)},{f(y2)}", "#000000", 0.0)]
        out += bar(x1, y1 + 4, x2, y2, 1.4, "#F6F1E1")
        out += oval(x2, y2, 1.8, 2.6, "#E8D46A", a * 0.55, 0.15, False)
    return out, 9


def bamboo_shoots():
    cx = 24
    d = f"M{cx - 9},{40}C{cx - 9},{30} {cx - 4},{18} {cx},{12}C{cx + 4},{18} {cx + 9},{30} {cx + 9},{40}Z"
    rings = "".join(f"M{cx - 9},{y}Q{cx},{y - 3} {cx + 9},{y}L{cx + 9},{y + 1}Q{cx},{y - 2} {cx - 9},{y + 1}Z" for y in (22, 28, 34))
    out = [("p", d, "#E9D8A6", 1.0), ("clip", d, [("p", rings, "#C9B27A", 0.8), ("p", FULL + ellipse(cx - 2, 28, 9, 16), shade("#E9D8A6", 0.15), 1.0, "eo")])]
    return out, 10


def water_chestnuts():
    out = []
    for cx, cy in ((18, 33), (30, 33), (24, 25)):
        out += oval(cx, cy, 6.5, 5, "#4B3428", 0, 0.2)
        out += flat(poly([(cx - 1.2, cy - 4.5), (cx, cy - 7.5), (cx + 1.2, cy - 4.5)]), "#4B3428")
    return out, 13


def hearts_palm():
    out = []
    for cx, cy in ((17, 34), (29, 34), (23, 26)):
        out += solid(rrect(cx - 5, cy - 3, 12, 6, 3), "#EDE4C4", rrect(cx - 6, cy - 4, 12, 6, 3), None, 0.18)
        out += flat(ellipse(cx + 6.5, cy, 1.8, 3), "#D9CC9E")
        out += flat(ellipse(cx + 6.5, cy, 1.0, 1.8), "#F4EEDA")
    return out, 13


def pumpkin():
    cx, cy = 24, 30
    d = ellipse(cx - 6, cy, 7, 10) + ellipse(cx + 6, cy, 7, 10) + ellipse(cx, cy, 7.5, 10.5)
    ribs = stroke_line(cx - 3.5, cy - 9, cx - 3.5, cy + 9, 0.9) + stroke_line(cx + 3.5, cy - 9, cx + 3.5, cy + 9, 0.9)
    out = [("p", d, "#EB8A2E", 1.0), ("clip", d, [("p", ribs, "#B85E1E", 0.5), ("p", FULL + ellipse(cx - 2.5, cy - 2.5, 14, 11), shade("#EB8A2E", 0.2), 1.0, "eo"),
                                                 ("p", ellipse(cx - 8, cy - 4, 1.5, 3.5, 10), WHITE, 0.4)])]
    out += bar(cx, cy - 9, cx + 2, cy - 14, 2.4, "#6B7A3A")
    out += leafy(cx + 2, cy - 11, 7, 3, 70, LEAF)
    return out, 15


def olives():
    out = []
    for cx, cy, deg in ((17, 33, -20), (30, 34, 20), (24, 25, 0)):
        out += oval(cx, cy, 5.2, 6.5, "#7C8A3A", deg, 0.22)
        out += flat(circle(cx + 1.5, cy - 3, 1.6), "#D9472F")
    return out, 13


def mixed_veg_items():
    return []
