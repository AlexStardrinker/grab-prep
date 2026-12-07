"""Per-recipe facts the app filters on: meal type, lunch, cooking time and step count.

    python tools/recipes/enrich.py RECIPES.db     # add or refresh the columns in an existing database

build.py calls enrich_db() at the end of every build, so a rebuilt database always has them.
Everything here works from the title, the food names and the step text, so it needs no raw sources.

Meal types:
  main       a dish to eat as dinner (the default list)
  side       vegetables, salads, breads and grains without a protein
  breakfast  pancakes, eggs, porridge and the like
  sweet      cakes, cookies, desserts, sweet breads
  drink      smoothies, cocktails, hot drinks
  basics     sauces, dressings, dips, spice mixes, stocks, doughs: things you make to use in another dish

Lunch is a flag on top of the meal type, not a meal type of its own: a chicken salad stays a main (so it
still shows under Dinner) and is also a lunch. See is_lunch.
"""
import re
import sqlite3
import sys

MEALS = ("main", "side", "breakfast", "sweet", "drink", "basics")

# Words that name what the dish *is*. Matched against the head of the title (see head_words).
DRINK = {
    "smoothie", "smoothies", "shake", "shakes", "milkshake", "cocktail", "cocktails", "martini", "margarita",
    "margaritas", "punch", "lemonade", "limeade", "latte", "cappuccino", "espresso", "tea", "coffee", "juice",
    "sangria", "mojito", "mojitos", "daiquiri", "spritzer", "spritz", "eggnog", "nog", "liqueur", "cordial",
    "frappe", "frappuccino", "lassi", "toddy", "cider", "mimosa", "slushie", "slush", "float", "chai", "cocoa",
    "colada", "cosmopolitan", "sour", "fizz", "julep", "mule", "highball", "drink", "drinks", "kombucha",
    "horchata", "wine", "bellini", "negroni", "manhattan", "shooter", "shot", "shots", "affogato",
}
DRINK_PHRASES = ("hot chocolate", "bloody mary", "iced tea", "hot buttered")

BASICS = {
    "sauce", "sauces", "dressing", "vinaigrette", "marinade", "rub", "seasoning", "seasonings", "spice", "spices",
    "blend", "mix", "pesto", "salsa", "dip", "spread", "gravy", "stock", "broth", "syrup", "jam", "jelly",
    "marmalade", "chutney", "relish", "ketchup", "mayonnaise", "mayo", "aioli", "glaze", "frosting", "icing",
    "ganache", "compote", "curd", "pickle", "pickles", "pickled", "hummus", "houmous", "guacamole", "paste",
    "masala", "crust", "dough", "pastry", "breadcrumbs", "croutons", "tapenade", "coulis", "butter", "oil",
    "vinegar", "extract", "sugar", "condiment", "topping", "filling", "batter", "roux", "tzatziki", "raita",
    "harissa", "chimichurri", "ragu", "bechamel", "hollandaise", "sofrito", "ghee", "yogurt", "yoghurt",
    "starter", "preserves", "conserve", "sprinkles", "streusel", "bouillon", "demi-glace", "remoulade",
}

SWEET = {
    "cake", "cakes", "cupcake", "cupcakes", "cookie", "cookies", "brownie", "brownies", "blondies", "tart",
    "tarts", "tartlets", "tartlet", "muffin", "muffins", "pudding", "puddings", "custard", "custards", "sorbet",
    "sherbet", "gelato", "fudge", "candy", "candies", "truffle", "truffles", "macaroons", "macarons", "biscotti",
    "cheesecake", "crumble", "cobbler", "crisp", "mousse", "parfait", "sundae", "donut", "donuts", "doughnut",
    "doughnuts", "profiteroles", "eclairs", "eclair", "meringue", "meringues", "pavlova", "tiramisu", "trifle",
    "bars", "shortbread", "caramel", "caramels", "toffee", "brittle", "popsicle", "popsicles", "granita",
    "dessert", "desserts", "sweets", "cupcake", "torte", "strudel", "baklava", "flan", "souffle", "bonbons",
    "fritters", "turnovers", "turnover", "galette", "clafoutis", "biscuits", "snickerdoodles", "gingerbread",
    "marshmallows", "praline", "pralines", "halva", "halwa", "kheer", "panna", "cotta", "loaf", "buns", "rolls",
    "scones", "scone", "caneles", "madeleines", "financiers", "churros", "beignets", "ghraybeh", "crepes",
    "icecream", "semifreddo", "zabaglione", "cannoli", "bark", "pie", "pies", "squares", "slice", "mochi",
    "cheesecakes", "crumbles", "cobblers", "tortes", "puffs", "danish", "kolaches", "babka", "brioche",
}
SWEET_PHRASES = ("ice cream", "panna cotta", "rice pudding", "bread pudding")

BREAKFAST = {
    "pancake", "pancakes", "waffle", "waffles", "omelet", "omelette", "omelets", "omelettes", "granola",
    "oatmeal", "porridge", "muesli", "breakfast", "brunch", "crepe", "crepes", "hotcakes", "flapjacks",
    "benedict", "shakshuka", "huevos",
}
BREAKFAST_PHRASES = ("french toast", "scrambled eggs", "hash browns", "eggs benedict", "overnight oats", "dutch baby")

SIDE = {
    "salad", "salads", "slaw", "coleslaw", "bread", "breads", "rolls", "biscuits", "focaccia", "naan", "pilaf",
    "rice", "potatoes", "fries", "mash", "mashed", "vegetables", "veggies", "greens", "medley", "beans", "corn",
    "couscous", "quinoa", "polenta", "stuffing", "dressing", "asparagus", "broccoli", "carrots", "spinach",
    "mushrooms", "zucchini", "cauliflower", "sprouts", "cabbage", "squash", "eggplant", "tabouli", "tabbouleh",
    "cornbread", "flatbread", "crackers", "chips", "appetizer", "appetizers", "bruschetta", "crostini",
    "canapes", "skewers", "wedges", "gratin", "risotto",
}

# Foods that make a salad or a plate of vegetables a meal.
PROTEIN = {
    "chicken", "turkey", "duck", "beef", "pork", "lamb", "bacon", "ham", "sausage", "venison", "rabbit",
    "fish", "salmon", "tuna", "shrimp", "crab", "scallops", "shellfish", "anchovies", "tofu", "lentils",
    "chickpeas", "beans", "eggs", "egg", "black beans", "kidney beans", "pinto beans", "white beans", "edamame",
    "tempeh", "seitan", "cod", "halibut", "tilapia", "mussels", "clams", "lobster", "squid", "goat",
}
STARCH_MAIN = {"pasta", "spaghetti", "noodles", "rice", "potatoes", "tortillas", "pizza dough", "bread"}
SAVOURY = {"onion", "garlic", "red onion", "green onion", "leek", "shallots"}
SUGARY = {
    "sugar", "brown sugar", "powdered sugar", "honey", "maple syrup", "corn syrup", "molasses", "chocolate",
    "chocolate chips", "cocoa powder", "cooking chocolate", "vanilla extract", "condensed milk", "jam",
    "marshmallows", "instant pudding", "cake mix", "nutella", "agave syrup",
}

DISH_WORDS = SWEET | SIDE | BREAKFAST | PROTEIN | {
    "pasta", "penne", "spaghetti", "noodles", "steak", "steaks", "chops", "stew", "soup", "curry", "casserole",
    "burger", "burgers", "sandwich", "sandwiches", "pizza", "tacos", "wings", "meatballs", "roast", "fillets",
    "enchiladas", "quesadillas", "burritos", "wraps", "toast", "lasagna", "lasagne",
}

# Lunch: sandwiches, wraps, salads, soups and other light, hand-held or one-bowl dishes.
# Matched against the last head word, like the meal types ("Chicken Soup with Noodles" -> soup).
LUNCH = {
    "sandwich", "sandwiches", "wrap", "wraps", "salad", "salads", "soup", "soups", "chowder", "bisque", "gazpacho",
    "minestrone", "ramen", "pho", "burger", "burgers", "sliders", "quesadilla", "quesadillas", "panini", "panino",
    "sub", "subs", "hoagie", "hoagies", "pita", "pitas", "pitta", "melt", "melts", "toastie", "toasties", "burrito",
    "burritos", "taco", "tacos", "tostadas", "bowl", "bowls", "quiche", "frittata", "croque", "blt", "bagel",
    "bagels", "pasty", "pasties", "empanada", "empanadas", "calzone", "calzones", "pizza", "flatbread", "falafel",
    "gyro", "gyros", "shawarma", "onigiri", "bento", "poke", "tartine", "tartines",
}
LUNCH_PHRASES = (
    "grilled cheese", "lettuce wrap", "fried rice", "spring roll", "summer roll", "sloppy joe", "club sandwich",
)

CONNECTORS = re.compile(r"\s+(?:with|over|on|in|atop|served|stuffed|topped|filled|wrapped|for|alla|a la|au)\s+", re.I)


def words(text: str) -> list[str]:
    return re.findall(r"[a-z]+(?:-[a-z]+)?", text.lower())


def head_words(title: str) -> list[str]:
    """The words that say what the dish is: the title before 'with', 'over', 'on'... ('Tofu over pesto' -> tofu)."""
    head = CONNECTORS.split(title, maxsplit=1)[0]
    head = re.sub(r"\([^)]*\)", " ", head)
    return words(head) or words(title)


def food_set(foods: str) -> set[str]:
    return {f.rstrip("?") for f in foods.split("|") if f}


def meal_type(title: str, foods: str) -> str:
    t = title.lower()
    head = head_words(title)
    last = head[-1] if head else ""
    tail2 = " ".join(head[-2:])
    fs = food_set(foods)
    has_protein = bool(fs & PROTEIN) or any(f.endswith("fish") or f.endswith("beans") for f in fs)
    savoury = bool(fs & SAVOURY) or has_protein
    sugary = len(fs & SUGARY)

    if any(p in t for p in BREAKFAST_PHRASES) or last in BREAKFAST or "breakfast" in head:
        return "breakfast"
    if any(t.rstrip().endswith(p) for p in DRINK_PHRASES) or (last in DRINK and not (last == "wine" and savoury)):
        # "Chicken in wine" is a dinner, "mulled wine" a drink; "sour" only counts when it isn't food.
        if not (last in {"sour", "float", "punch", "shot", "mule", "cocktail", "cocktails"} and savoury):
            return "drink"
    if any(t.rstrip().endswith(p) for p in SWEET_PHRASES):
        return "sweet"
    # "Strawberry tart & balsamic glaze": a dish served with a basic is still the dish.
    parts = [words(p) for p in re.split(r"\s+(?:and|&|\+)\s+", CONNECTORS.split(title, maxsplit=1)[0])]
    dish_parts = [p for p in parts if p and p[-1] not in BASICS and p[-1] in DISH_WORDS]
    all_basic = not dish_parts
    if (last in BASICS or tail2 in {"spice mix", "spice blend", "salad dressing"}) and all_basic:
        # "Garlic butter" is a basic, "peanut butter cookies" is not: only the last head word counts.
        # A sauce with meat or pasta in it ("bolognese sauce", "meat sauce") is still a sauce; keep it basic.
        return "basics"
    if dish_parts:
        last = dish_parts[0][-1]
    if last in SWEET:
        # Savoury pies, tarts, rolls and fritters exist: meat, fish or onion makes it a main or a side.
        if last in {"pie", "pies", "tart", "tarts", "tartlets", "galette", "fritters", "rolls", "buns", "loaf",
                    "biscuits", "scones", "crepes", "turnovers", "puffs", "slice", "squares", "crisp", "bark",
                    "souffle", "strudel"} and savoury and sugary < 2:
            return "main" if has_protein else "side"
        return "sweet"
    if last in {"bread", "breads", "muffins"} and sugary >= 2:
        return "sweet"
    if last in SIDE:
        if has_protein or last == "risotto":
            return "main"
        return "side"
    # No telling word: judge by the foods. Lots of sugar and nothing savoury is a sweet.
    if sugary >= 2 and not savoury:
        return "sweet"
    if not has_protein and not (fs & STARCH_MAIN) and not any(w in t for w in ("soup", "stew", "curry", "chili")):
        return "side"
    return "main"


def is_lunch(title: str, meal: str) -> bool:
    """A main or side that makes a good lunch. Sweets, drinks, breakfasts and sauces never are."""
    if meal not in ("main", "side"):
        return False
    t = title.lower()
    if any(p in t for p in LUNCH_PHRASES):
        return True
    head = head_words(title)
    return bool(head) and head[-1] in LUNCH


_DURATION = re.compile(
    r"(\d+\s+\d/\d|\d+/\d+|\d+(?:[.,]\d+)?|½|one|two|three|four|five|six|ten|fifteen|twenty|thirty|forty|forty-five|sixty|"
    r"a few|several|a couple of|an?)"
    r"(?:\s*(?:-|–|to|or)\s*(\d+(?:[.,]\d+)?))?"
    r"\s*(?:more\s+|additional\s+|extra\s+)?(hours?|hrs?|minutes?|mins?)\b",
    re.I,
)
_WORD_NUMBERS = {
    "one": 1, "two": 2, "three": 3, "four": 4, "five": 5, "six": 6, "ten": 10, "fifteen": 15, "twenty": 20,
    "thirty": 30, "forty": 40, "forty-five": 45, "sixty": 60, "a few": 3, "several": 5, "a couple of": 2,
    "a": 1, "an": 1, "½": 0.5,
}
OVERNIGHT = re.compile(r"\bovernight\b", re.I)


def _number(text: str) -> float:
    """'20', '2.5', '1/2', '1 1/2'."""
    total = 0.0
    for part in text.replace(",", ".").split():
        if "/" in part:
            a, b = part.split("/")
            total += float(a) / float(b)
        else:
            total += float(part)
    return total


def step_minutes(step: str) -> float:
    """The longest time a step mentions, in minutes (a range counts at its top: '20-25 minutes' -> 25)."""
    best = 0.0
    for m in _DURATION.finditer(step):
        first, second, unit = m.group(1).lower(), m.group(2), m.group(3).lower()
        try:
            value = _number(second) if second else (_number(first) if first[0].isdigit() else _WORD_NUMBERS[first])
        except (KeyError, ValueError, ZeroDivisionError):
            continue
        minutes = value * 60 if unit.startswith("h") else value
        best = max(best, minutes)
    if OVERNIGHT.search(step):
        best = max(best, 8 * 60)
    return best


def total_minutes(steps: list[str], foods: str) -> int | None:
    """
    About how long the recipe takes: the times its steps state, plus a little prep per ingredient.
    None when no step states a time (about a quarter of recipes); the app then shows only the step count.
    """
    cooking = sum(step_minutes(s) for s in steps)
    if cooking <= 0:
        return None
    ingredients = len([f for f in foods.split("|") if f and not f.endswith("?")])
    prep = min(20, 3 + ingredients)
    total = cooking + prep
    # Round to a friendly number: 5-minute steps up to an hour, then 15.
    step = 5 if total <= 60 else 15
    return int(min(48 * 60, max(5, round(total / step) * step)))


def enrich_db(path: str) -> dict:
    db = sqlite3.connect(path)
    cols = {r[1] for r in db.execute("PRAGMA table_info(recipe)")}
    for name, kind in (("meal", "TEXT NOT NULL DEFAULT 'main'"), ("minutes", "INTEGER"), ("step_count", "INTEGER NOT NULL DEFAULT 0"),
                       ("lunch", "INTEGER NOT NULL DEFAULT 0")):
        if name not in cols:
            db.execute(f"ALTER TABLE recipe ADD COLUMN {name} {kind}")
    counts = {f"meal_{m}": 0 for m in MEALS}
    timed = 0
    lunches = 0
    updates = []
    for rid, title, foods, steps_text in db.execute("SELECT id, title, foods, steps FROM recipe"):
        steps = [s for s in steps_text.split("\n") if s.strip()]
        meal = meal_type(title, foods)
        minutes = total_minutes(steps, foods)
        counts[f"meal_{meal}"] += 1
        timed += minutes is not None
        lunch = is_lunch(title, meal)
        lunches += lunch
        updates.append((meal, minutes, len(steps), int(lunch), rid))
    db.executemany("UPDATE recipe SET meal = ?, minutes = ?, step_count = ?, lunch = ? WHERE id = ?", updates)
    db.commit()
    db.close()
    counts["recipes_with_time"] = timed
    counts["lunch"] = lunches
    return counts


def content_sha1(path: str) -> str:
    """The same content hash build.py reports, so an enriched database can be checked against a rebuild."""
    import hashlib
    content = hashlib.sha1()
    check = sqlite3.connect(path)
    for table in ("source", "recipe", "alias"):
        for row in check.execute(f"SELECT * FROM {table} ORDER BY 1"):
            content.update(repr(row).encode())
    check.close()
    return content.hexdigest()


if __name__ == "__main__":
    import json
    path = sys.argv[1]
    result = enrich_db(path)
    db = sqlite3.connect(path)
    db.execute("PRAGMA user_version = 2")
    db.execute("VACUUM")
    db.close()
    result["content_sha1"] = content_sha1(path)
    print(json.dumps(result, indent=1, sort_keys=True))
