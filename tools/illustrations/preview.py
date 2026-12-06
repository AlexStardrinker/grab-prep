"""Renders dish pictures the way the app stacks them, from plans dumped by the Kotlin DishPlanner.

    python3 preview.py plans.tsv out.png [count]
plans.tsv rows: id, title, kind, colour hex, hero, toppings (|), creamy, dishware colour hex
"""
import random
import sys
from geom import hexrgb
from style import ground
from spec import S
import dish_layers
from dishes import top
from sheet import sheet, png


def multiply(items, colour):
    cr, cg, cb = hexrgb(colour)
    out = []
    for it in items:
        if it[0] == "p":
            r, g, b = hexrgb(it[2])
            c = "#%02X%02X%02X" % (r * cr // 255, g * cg // 255, b * cb // 255)
            out.append(("p", it[1], c) + tuple(it[3:]))
        else:
            out.append(("clip", it[1], multiply(it[2], colour)))
    return out


def compose(kind, colour, hero, toppings, creamy, ware="2F8A57"):
    spec = dish_layers.KINDS[kind.lower()]()

    def layer(items, role):
        if role == "fill":
            return multiply(items, "#" + colour if colour else "#FFFFFF")
        if role == "ware":
            return multiply(items, "#" + ware)
        return list(items)

    out = []
    for items, role in spec["under"]:
        out += layer(items, role)
    if creamy:
        out += dish_layers.cream_swirl()
    if hero and spec["hero"]:
        x, y, k = spec["hero"]
        out += top(S[hero](), x, y, k)
    for food, (x, y, k) in zip(toppings, spec["slots"]):
        out += top(S[food](), x, y, k)
    for items, role in spec["over"]:
        out += layer(items, role)
    return out


def main():
    rows = [l.rstrip("\n").split("\t") for l in open(sys.argv[1])]
    n = int(sys.argv[3]) if len(sys.argv) > 3 else 36
    random.seed(7)
    pick = random.sample(rows, n)
    entries = []
    for _, title, kind, colour, hero, tops, creamy, *ware in pick:
        entries.append((title[:22], compose(kind, colour, hero or None, [t for t in tops.split("|") if t], creamy == "true", *ware)))
    sheet(entries, "/tmp/preview.svg", cols=9, cell=130)
    png("/tmp/preview.svg", sys.argv[2])


if __name__ == "__main__":
    main()
