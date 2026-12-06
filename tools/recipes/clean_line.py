"""Turn one ingredient line ("2 large onions, finely chopped") into a bare food phrase ("onions").

This is step one. Step two (vocab.py) maps the phrase to a canonical food name.
"""
import re
import unicodedata

UNITS = {
    "cup", "cups", "c", "tablespoon", "tablespoons", "tbsp", "tbsps", "tbs", "tbl", "tbls", "tb", "t",
    "teaspoon", "teaspoons", "tsp", "tsps", "ts", "ounce", "ounces", "oz", "pound", "pounds", "lb", "lbs",
    "gram", "grams", "g", "gr", "kg", "kilogram", "kilograms", "kilo", "kilos", "ml", "milliliter", "milliliters",
    "millilitre", "millilitres", "l", "liter", "liters", "litre", "litres", "dl", "cl", "quart", "quarts", "qt",
    "pint", "pints", "pt", "gallon", "gallons", "gal", "fl", "fluid", "pinch", "pinches", "dash", "dashes",
    "drop", "drops", "clove", "cloves", "can", "cans", "tin", "tins", "jar", "jars", "package", "packages",
    "pkg", "pkgs", "packet", "packets", "pack", "packs", "box", "boxes", "bag", "bags", "bottle", "bottles",
    "bunch", "bunches", "head", "heads", "stalk", "stalks", "stick", "sticks", "sprig", "sprigs", "slice",
    "slices", "piece", "pieces", "handful", "handfuls", "inch", "inches", "cm", "envelope", "envelopes",
    "carton", "cartons", "container", "containers", "scoop", "scoops", "splash", "knob", "cube", "cubes",
    "fillet", "fillets", "filet", "filets", "leaf", "leaves", "ear", "ears", "pod", "pods", "strip", "strips",
    "lrg", "lrgs", "larges", "mediums", "smalls", "pch", "clv", "clvs", "stk", "slc", "slcs", "dsh", "pkt",
    "env", "sprg", "whl", "whls", "mls", "healthy", "drizzle", "drizzles", "grinds", "tsps", "tbsps",
    "rib", "ribs", "loaf", "loaves", "sheet", "sheets", "wedge", "wedges", "dozen", "small", "medium", "large",
    "heaping", "heaped", "level", "scant", "generous", "big", "whole", "half", "quarter", "dessertspoon",
    "dessertspoons", "glass", "glasses", "mug", "mugs", "bowl", "bowls", "part", "parts", "portion",
    "portions", "serving", "servings", "lg", "sm", "med", "x", "squeeze", "sachet", "sachets", "tub", "tubs",
    "punnet", "punnets", "block", "blocks", "round", "rounds", "spoon", "spoons", "spoonful", "spoonfuls",
    "cupful", "cupfuls", "shot", "shots", "jigger", "jiggers", "pat", "pats", "dollop", "dollops",
}

# Words that say how the food is prepared or bought, not which food it is.
DESCRIPTORS = {
    "fresh", "freshly", "chopped", "diced", "minced", "sliced", "grated", "shredded", "crushed", "peeled",
    "ripe", "finely", "roughly", "coarsely", "thinly", "thickly", "raw", "organic", "canned", "tinned",
    "cooked", "uncooked", "boiled", "softened", "melted", "cold", "warm", "hot", "room", "temperature",
    "cubed", "halved", "quartered", "trimmed", "rinsed", "drained", "washed", "cleaned", "seeded", "deseeded",
    "pitted", "cored", "skinned", "skinless", "boneless", "bone", "in", "beaten", "lightly", "well", "packed",
    "firmly", "loosely", "sifted", "unsalted", "salted", "plain", "pure", "good", "quality", "best",
    "homemade", "store", "bought", "frozen", "thawed", "defrosted", "dried", "dry", "about", "approx",
    "approximately", "more", "less", "to", "taste", "optional", "for", "the", "a", "an", "of",
    "some", "few", "extra", "additional", "plus", "divided", "separated", "julienned", "mashed", "toasted",
    "roasted", "fine", "coarse", "thin", "thick", "cut", "into", "pieces", "bite", "sized", "size",
    "chunks", "chunk", "strips", "rings", "wedges", "lengthwise", "crosswise", "torn", "snipped", "zested",
    "juiced", "squeezed", "garnish", "serving", "serve", "decoration", "decorate", "approx", "each",
    "preferably", "such", "as", "like", "your", "favorite", "favourite", "choice", "any", "kind", "type",
    "brand", "low", "fat", "reduced", "sodium", "lite", "light", "nonfat", "non", "free", "sugar-free",
    "fat-free", "sweetened", "unsweetened", "very", "really", "nice", "lean", "extra-virgin", "pre",
    "prepared", "ready", "made", "instant", "quick", "cooking", "thawed", "at", "with", "without", "on",
    "if", "desired", "needed", "necessary", "you", "can", "use", "used", "fluffed", "stemmed", "hulled",
    "shelled", "deveined", "smashed", "bruised", "ground", "whole", "large", "small", "medium", "big",
    "mini", "baby", "young", "tender", "firm", "soft", "hard", "heaping", "level", "scant", "generous",
    "jumbo", "plus", "extra", "inch", "inches",
}
# Some descriptors are part of a food's name: keep them when followed by these words.
KEEP_BEFORE = {
    "ground": {"beef", "pork", "turkey", "chicken", "lamb", "meat", "veal", "cinnamon", "cumin", "ginger",
               "nutmeg", "coriander", "cardamom", "cloves", "clove", "allspice", "almonds", "flaxseed",
               "black", "white", "pepper", "mustard", "turmeric", "paprika"},
    "dried": {"cranberries", "cranberry", "apricots", "apricot", "figs", "fig", "dates", "cherries",
              "mushrooms", "mushroom", "fruit", "currants", "beans", "lentils", "chickpeas", "oregano",
              "thyme", "basil", "rosemary", "parsley", "dill", "chili", "chilies", "chiles", "mango", "tomatoes"},
    "baby": {"spinach", "carrots", "carrot", "corn", "potatoes", "potato", "arugula", "bok", "back"},
    "hard": {"boiled", "cider"},
    "light": {"brown", "cream", "corn", "soy"},
    "powdered": {"sugar", "milk"},
    "whole": {"wheat", "grain", "milk"},
    "plain": {"yogurt", "yoghurt", "flour"},
    "cooking": {"spray"},
    "dry": {"yeast", "mustard", "white", "red", "sherry", "vermouth"},
    "hot": {"sauce", "dog", "dogs", "pepper", "peppers", "chili", "chilies", "water"},
    "sweetened": {"condensed"},
    "instant": {"coffee", "yeast", "oats", "pudding", "espresso"},
    "quick": {"oats"},
    "low": set(),
    "cold": {"water"},
    "warm": {"water"},
    "frozen": set(),
}

FRACTIONS = "½⅓⅔¼¾⅕⅖⅗⅘⅙⅚⅛⅜⅝⅞"
QTY = re.compile(r"(?<![a-z])(\d+([.,/⁄]\d+)?|[" + FRACTIONS + r"])+(\s*(-|–|to|or)\s*(\d+([.,/⁄]\d+)?|[" + FRACTIONS + r"])+)?")
PAREN = re.compile(r"\([^)]*\)|\[[^\]]*\]")
OPTIONAL = re.compile(r"\b(optional|to serve|for serving|for garnish|garnish|to garnish|for decoration|if desired|if you like|to taste)\b", re.I)
SECTION = re.compile(r"^\s*(for|for the)\s+(the\s+)?[\w\s&/-]{2,40}:?\s*$|^[^a-z]*:$|^[A-Z][A-Z &/-]{3,}:?$|:\s*$", re.I)
NOT_A_LINE = re.compile(r"https?://|www\.|recipe|see |page|instructions|ingredients", re.I)


def is_section_header(line: str) -> bool:
    s = line.strip()
    if not s:
        return True
    if s.endswith(":"):
        return True
    if re.match(r"^(for|for the)\s", s, re.I) and not QTY.search(s):
        return True
    return False


def clean(line: str) -> tuple[str, bool]:
    """Return (food phrase, optional). The phrase is lowercase, may be empty."""
    s = unicodedata.normalize("NFKC", line)
    s = s.replace("⁄", "/")
    optional = bool(OPTIONAL.search(s))
    s = PAREN.sub(" ", s)
    s = s.lower()
    # Text after the first comma is usually a preparation note ("onion, chopped"), but sometimes the
    # food comes after it ("3 cups thinly sliced, raw zucchini"): use the first part that names something.
    for part in re.split(r"[,;]| - | – |\*", s):
        phrase = _phrase(part)
        if phrase:
            return phrase, optional
    return "", optional


def _phrase(s: str) -> str:
    s = re.sub(r"\b(to taste|as needed|as required|for serving|to serve|for garnish|for frying|for dusting|for greasing|for brushing)\b.*", " ", s)
    s = QTY.sub(" ", s)
    s = s.replace("&", " and ").replace("/", " or ")
    s = re.sub(r"[^a-zà-ÿ' -]", " ", s)
    s = s.replace("'s ", " ").replace("'", "")
    words = [w for w in re.split(r"[\s]+", s) if w]
    # Hyphenated words: keep as separate words.
    words = [p for w in words for p in w.split("-") if p]
    out = []
    for i, w in enumerate(words):
        nxt = words[i + 1] if i + 1 < len(words) else ""
        if w in KEEP_BEFORE and nxt in KEEP_BEFORE[w]:
            out.append(w)
            continue
        if w in UNITS and not out:
            continue  # units only before the food
        if w in DESCRIPTORS:
            continue
        out.append(w)
    out = ["&" if w in ("and", "&") else "|" if w in ("or", "/") else w for w in out]
    while out and out[0] in "&|":
        out.pop(0)
    while out and out[-1] in "&|":
        out.pop()
    return " ".join(out).strip()
