"""Builds the app's food and dish pictures from the drawings in this folder.

    python3 tools/illustrations/build.py            everything (needs Playwright and Pillow to measure food colours)
    python3 tools/illustrations/build.py --dishes   only the dish layers and ArtResources.kt (plain Python)

Writes:
  app/src/main/res/drawable/food_<name>.xml        one picture per canonical food in recipes.db
  app/src/main/res/drawable/dish_<kind>_<n>.xml    the layers of each kind of dish, bottom to top (see dish_layers.py)
  app/src/main/java/com/grabprep/app/ui/art/ArtResources.kt   food name -> drawable, dish layers and slots
  matching/src/main/kotlin/com/grabprep/matching/FoodLooks.kt  each food's colour and whether it can top a dish

A food's colour is measured from its own picture (the average of its painted pixels, rendered with
Playwright), so it always matches the drawing. A few are set by hand where the picture is a pack.
"""
import inspect
import json
import os
import re
import sqlite3
import subprocess
import sys
import tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
sys.path.insert(0, HERE)

from geom import to_svg, to_vector  # noqa: E402
from style import ground  # noqa: E402
from spec import S  # noqa: E402
import dish_layers  # noqa: E402

DRAWABLE = os.path.join(ROOT, "app/src/main/res/drawable")
ART_KT = os.path.join(ROOT, "app/src/main/java/com/grabprep/app/ui/art/ArtResources.kt")
LOOKS_KT = os.path.join(ROOT, "matching/src/main/kotlin/com/grabprep/matching/FoodLooks.kt")
# Width of the rim drawn around every food picture, in 48-unit canvas units (half of it shows outside the shape).
OUTLINE = 1.8
DB = os.path.join(ROOT, "app/src/main/assets/recipes.db")

# Colours of what's inside a pack, where the pack's own colour would mislead.
TINT_OVERRIDES = {
    "milk": "#F4F1EA", "buttermilk": "#F1EEE2", "cream": "#F7F0DF", "almond milk": "#EFE3D0", "coconut milk": "#F6F1E6",
    "coconut cream": "#F8F4EA", "evaporated milk": "#F1E6CC", "condensed milk": "#F0DDAE", "yogurt": "#F6F2EA",
    "greek yogurt": "#F6F2EA", "sour cream": "#F6F2EA", "cream cheese": "#F6F1E4", "mascarpone": "#F7EFD9",
    "chicken stock": "#E6B566", "beef stock": "#8A4A2A", "vegetable stock": "#C9A24E", "fish stock": "#D9C08A",
    "soy sauce": "#3A2420", "fish sauce": "#B8742A", "oyster sauce": "#4A2A20", "hoisin sauce": "#4A2026",
    "teriyaki sauce": "#4A2A1F", "worcestershire sauce": "#3A2A1F", "bbq sauce": "#5A2A1F", "steak sauce": "#4A2018",
    "hot sauce": "#D8322B", "ketchup": "#D8322B", "mustard": "#F2B233", "tomato sauce": "#C8361F", "tomato paste": "#B8321F",
    "canned tomatoes": "#D8402F", "condensed soup": "#E9D9B6", "olive oil": "#B9B23A", "oil": "#F2CF5A",
    "wine": "#7A1F2E", "beer": "#D99A2A", "coffee": "#5A3324", "tea": "#C9813A", "orange juice": "#F5A23A",
    "apple juice": "#E9B84A", "pineapple juice": "#F2CF5A", "cranberry juice": "#B8203A", "cocoa powder": "#6B3B2A",
    "honey": "#E9A23B", "maple syrup": "#A8541F", "peanut butter": "#C98A44", "nutella": "#5A3324", "jam": "#B8203A",
    "curry powder": "#E3A12A", "curry paste": "#D9542F", "turmeric": "#F0A21A", "paprika": "#C8401F",
    "chili powder": "#B8321F", "garam masala": "#8A5530", "cinnamon": "#9A5A33", "pesto": "#5E8A3A",
    "flour": "#F1E6D2", "sugar": "#FBF8F1", "rice": "#F6F1E4", "lemonade": "#F8EB9A", "water": "#DDEFF4",
    "pasta": "#EBC26A", "spaghetti": "#EBC26A", "noodles": "#EBC26A", "lentils": "#D9763A", "miso": "#E3B060",
    "tahini": "#E3C48E", "mayonnaise": "#F6EED2", "salsa": "#D8402F", "guacamole": "#9CBB52", "hummus": "#E9CD94",
    "chocolate": "#6B3B2A", "cooking chocolate": "#5A3324", "chocolate chips": "#5A3324", "vanilla extract": "#F3E3C2",
    "ice cream": "#F6C9D2", "whipped cream": "#FBF8F1", "custard powder": "#F2C94C", "coconut water": "#F1F4EC",
}


def slug(name):
    return re.sub(r"[^a-z0-9]+", "_", name.lower()).strip("_")


def db_foods():
    c = sqlite3.connect(DB)
    foods = set()
    for (fs,) in c.execute("SELECT foods FROM recipe"):
        for x in fs.split("|"):
            if x:
                foods.add(x.rstrip("?"))
    return sorted(foods)


def is_pack(fn):
    """Packaged or served-in-a-bowl foods make poor toppings on a dish."""
    if getattr(fn, "__module__", "") == "pantry":
        return True
    try:
        src = inspect.getsource(fn)
    except (OSError, TypeError):
        return False
    return "J." in src or "chips_bowl" in src or "glass_drink" in src or "K.cup" in src or "soda_can" in src


def measure_tints(drawings):
    """Average colour of each picture's painted pixels (its ground shadow left out)."""
    from PIL import Image
    names = list(drawings)
    cols = 20
    cell = 48
    rows = (len(names) + cols - 1) // cols
    parts = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{cols * cell}" height="{rows * cell}">']
    for i, n in enumerate(names):
        parts.append(to_svg(drawings[n], 48, (i % cols) * cell, (i // cols) * cell, 1))
    parts.append("</svg>")
    tmp = tempfile.mkdtemp()
    html = os.path.join(tmp, "t.html")
    png = os.path.join(tmp, "t.png")
    with open(html, "w", newline="\n") as fh:
        fh.write('<html><body style="margin:0">' + "".join(parts) + "</body></html>")
    js = os.path.join(tmp, "t.js")
    with open(js, "w", newline="\n") as fh:
        fh.write(f"""const {{chromium}} = require('playwright');
(async () => {{ const b = await chromium.launch(); const p = await b.newPage({{viewport: {{width: {cols * cell}, height: {rows * cell}}}}});
await p.goto('file://{html}'); await p.screenshot({{path: '{png}', omitBackground: true}}); await b.close(); }})();""")
    subprocess.run(["node", js], check=True, cwd=tmp)
    im = Image.open(png).convert("RGBA")
    out = {}
    for i, n in enumerate(names):
        x0, y0 = (i % cols) * cell, (i // cols) * cell
        r = g = b = k = 0
        for y in range(y0, y0 + 39):  # above the ground shadow
            for x in range(x0, x0 + cell):
                pr, pg, pb, pa = im.getpixel((x, y))
                if pa > 200:
                    r, g, b, k = r + pr, g + pg, b + pb, k + 1
        out[n] = "#%02X%02X%02X" % (r // k, g // k, b // k) if k else "#D8CFC4"
    return out


def kt_string(s):
    return '"' + s.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$") + '"'


def main():
    dishes_only = "--dishes" in sys.argv[1:]
    foods = db_foods()
    missing = [f for f in foods if f not in S]
    if missing:
        sys.exit(f"No drawing for: {missing}")
    os.makedirs(DRAWABLE, exist_ok=True)
    for old in os.listdir(DRAWABLE):
        if old.startswith("dish_" if dishes_only else ("food_", "dish_")) and old.endswith(".xml"):
            os.remove(os.path.join(DRAWABLE, old))

    kinds = write_dishes()
    write_art_kt(foods, kinds)
    if not dishes_only:
        write_foods(foods)
    total = sum(os.path.getsize(os.path.join(DRAWABLE, f)) for f in os.listdir(DRAWABLE) if f.startswith(("food_", "dish_")))
    print(f"{len(foods)} foods, {len(kinds)} dish kinds, {total / 1024:.0f} KB of drawables")


def write_dishes():
    """Each dish kind's layers as drawables: kind -> (under [(res, role)], over [(res, role)], slots, hero)."""
    kinds = {}
    for kind, build in dish_layers.KINDS.items():
        spec = build()
        n = 0
        stacks = {}
        for part in ("under", "over"):
            stacks[part] = []
            for items, role in spec[part]:
                res = f"dish_{kind}_{n}"
                n += 1
                with open(os.path.join(DRAWABLE, res + ".xml"), "w", newline="\n") as fh:
                    fh.write(to_vector(items))
                stacks[part].append((res, role))
        kinds[kind] = (stacks["under"], stacks["over"], spec["slots"], spec["hero"])
    with open(os.path.join(DRAWABLE, "dish_cream_swirl.xml"), "w", newline="\n") as fh:
        fh.write(to_vector(dish_layers.cream_swirl()))
    return kinds


def write_foods(foods):
    drawings, toppable = {}, set()
    for name in foods:
        items, w = S[name]()
        drawings[name] = ground(w) + items
        if not is_pack(S[name]):
            toppable.add(name)
        with open(os.path.join(DRAWABLE, f"food_{slug(name)}.xml"), "w", newline="\n") as fh:
            fh.write(to_vector(drawings[name], outline=OUTLINE))

    tints = measure_tints({n: S[n]()[0] for n in foods})
    tints.update({k: v for k, v in TINT_OVERRIDES.items() if k in tints})
    write_looks_kt(foods, tints, toppable)


def write_art_kt(foods, kinds):
    os.makedirs(os.path.dirname(ART_KT), exist_ok=True)
    lines = [
        "// Generated by tools/illustrations/build.py. Do not edit by hand.",
        "package com.grabprep.app.ui.art",
        "",
        "import com.grabprep.app.R",
        "import com.grabprep.matching.DishKind",
        "",
        "/** A food's base point and size on a dish: (x, y) on the 48-unit canvas, scale of the 48-unit food picture. */",
        "data class Slot(val x: Float, val y: Float, val scale: Float)",
        "",
        "/** How the app colours a layer: as drawn, by the dish's colour, or by the dishware colour. */",
        "enum class Tint { NONE, FILL, WARE }",
        "",
        "/** One drawable of a dish and how it is coloured. */",
        "data class Layer(val res: Int, val tint: Tint)",
        "",
        "/** The layers of one kind of dish, bottom to top, under and over its foods, and where the foods sit. */",
        "data class DishLayers(val under: List<Layer>, val over: List<Layer>, val slots: List<Slot>, val hero: Slot?)",
        "",
        "object ArtResources {",
        "    /** Picture of each canonical food. */",
        "    val foods: Map<String, Int> = mapOf(",
    ]
    for n in foods:
        lines.append(f"        {kt_string(n)} to R.drawable.food_{slug(n)},")
    lines += ["    )", "", "    val creamSwirl: Int = R.drawable.dish_cream_swirl", "",
              "    fun dish(kind: DishKind): DishLayers = when (kind) {"]

    tints = {"fixed": "Tint.NONE", "fill": "Tint.FILL", "ware": "Tint.WARE"}

    def stack(layers):
        return "listOf(" + ", ".join(f"Layer(R.drawable.{res}, {tints[role]})" for res, role in layers) + ")"

    def slot(s):
        return f"Slot({s[0]}f, {s[1]}f, {s[2]}f)"

    for kind, (under, over, slots, hero) in kinds.items():
        lines.append(f"        DishKind.{kind.upper()} -> DishLayers(")
        lines.append(f"            {stack(under)},")
        lines.append(f"            {stack(over)},")
        lines.append(f"            listOf({', '.join(slot(s) for s in slots)}),")
        lines.append(f"            {slot(hero) if hero else 'null'},")
        lines.append("        )")
    lines += ["    }", "}", ""]
    with open(ART_KT, "w", newline="\n") as fh:
        fh.write("\n".join(lines))


def write_looks_kt(foods, tints, toppable):
    lines = [
        "// Generated by tools/illustrations/build.py. Do not edit by hand.",
        "package com.grabprep.matching",
        "",
        "/** How each food looks: its main colour (0xRRGGBB) and whether it can sit on top of a dish picture. */",
        "object FoodLooks {",
        "    val colours: Map<String, Int> = mapOf(",
    ]
    for n in foods:
        lines.append(f"        {kt_string(n)} to 0x{tints[n].lstrip('#')},")
    lines += ["    )", "", "    /** Foods drawn as themselves rather than as a pack, jar or bowl. */",
              "    val toppings: Set<String> = setOf("]
    for n in foods:
        if n in toppable:
            lines.append(f"        {kt_string(n)},")
    lines += ["    )", "}", ""]
    with open(LOOKS_KT, "w", newline="\n") as fh:
        fh.write("\n".join(lines))


if __name__ == "__main__":
    main()
