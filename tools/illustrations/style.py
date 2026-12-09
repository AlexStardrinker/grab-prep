"""The house style shared by every illustration.

Flat shapes in warm colours; foods get a thin rim in a deeper shade (see geom.to_vector) so pale ones keep an edge. Each solid gets a soft shade on its lower right (the light
comes from the top left), one small white highlight, and the whole object sits on a faint shadow.
Everything is drawn on a 48x48 canvas with the ground line at y = 42.
"""
from geom import circle, ellipse, rrect, shade, tint, mix, leaf, stroke_line, poly, f, rot

INK = "#2A1D2E"
WHITE = "#FFFFFF"
FULL = "M-10,-10H58V58H-10Z"

# Shared colours, picked to sit next to the app's tomato, saffron, basil and aubergine.
TOMATO = "#E2442F"
SAFFRON = "#F2B233"
BASIL = "#2F8A57"
LEAF = "#4FA35F"
LEAF_DARK = "#2F7A4A"
STEM = "#8A5A3B"
GLASS = "#DCEBEA"
LID = "#B9AFA6"
PAPER = "#F7EFE0"
CREAM = "#FBF3E2"


def ground(w=14.0, y=42.0):
    return [("p", ellipse(24, y, w, 2.3), INK, 0.10)]


def solid(d, col, lit=None, hl=None, depth=0.2, hl_alpha=0.42):
    """A filled shape with a lower-right shade and an optional highlight.

    lit: path of the lit area; everything of the shape outside it is shaded.
    hl: path of the white highlight.
    """
    items = [("p", d, col, 1.0)]
    kids = []
    if lit:
        kids.append(("p", FULL + lit, shade(col, depth), 1.0, "eo"))
    if hl:
        kids.append(("p", hl, WHITE, hl_alpha))
    if kids:
        items.append(("clip", d, kids))
    return items


def lit_circle(cx, cy, r, k=0.98, dx=-0.2, dy=-0.24):
    """The lit part of a round shape: the same circle nudged towards the light."""
    return circle(cx + dx * r, cy + dy * r, r * k)


def lit_ellipse(cx, cy, rx, ry, deg=0.0, k=0.98, dx=-0.18, dy=-0.24):
    return ellipse(cx + dx * min(rx, ry) * 1.2, cy + dy * min(rx, ry) * 1.2, rx * k, ry * k, deg)


def hl_dot(cx, cy, rx=2.2, ry=1.3, deg=-35):
    return ellipse(cx, cy, rx, ry, deg)


def ball(cx, cy, r, col, depth=0.2, hl=True):
    return solid(circle(cx, cy, r), col, lit_circle(cx, cy, r),
                 hl_dot(cx - r * 0.42, cy - r * 0.45, r * 0.22, r * 0.13) if hl else None, depth)


def oval(cx, cy, rx, ry, col, deg=0.0, depth=0.2, hl=True):
    d = ellipse(cx, cy, rx, ry, deg)
    h = None
    if hl:
        hx, hy = rot(cx - rx * 0.45, cy - ry * 0.4, cx, cy, deg)
        h = ellipse(hx, hy, max(rx, ry) * 0.2, min(rx, ry) * 0.16, deg - 30)
    return solid(d, col, lit_ellipse(cx, cy, rx, ry, deg), h, depth)


def flat(d, col, alpha=1.0):
    return [("p", d, col, alpha)]


def bar(x1, y1, x2, y2, w, col, alpha=1.0):
    return [("p", stroke_line(x1, y1, x2, y2, w), col, alpha)]


def leafy(bx, by, length, width, deg, col=LEAF, vein=True):
    items = [("p", leaf(bx, by, length, width, deg), col, 1.0)]
    d = leaf(bx, by, length, width, deg)
    tip = rot(bx, by - length * 0.8, bx, by, deg)
    kids = [("p", FULL + leaf(*rot(bx - width * 0.25, by, bx, by, deg), length, width * 0.8, deg), shade(col, 0.18), 1.0, "eo")]
    if vein:
        kids.append(("p", stroke_line(bx, by, tip[0], tip[1], 0.6), shade(col, 0.3), 0.55))
    items.append(("clip", d, kids))
    return items


def dots(points, r, col, alpha=1.0):
    return [("p", "".join(circle(x, y, r) for x, y in points), col, alpha)]
