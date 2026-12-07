"""Turns US kitchen units in English recipe text into metric ones and Fahrenheit into Celsius.

Used by texts.py to build recipe-text/metric.db, which phones in other languages read when a
recipe has no whole translation. The wording stays English; only amounts and temperatures change:

    "1 1/2 cups milk"            -> "360 ml milk"
    "1 (16 ounce) package"       -> "1 (450 g) package"
    "Bake at 350 degrees F."     -> "Bake at 175°C."
    "a 9 x 13 inch pan"          -> "a 23 x 33 cm pan"
    "2 pounds (900 g) beef"      -> "900 g beef"     (the recipe's own metric amount wins)

Spoons stay as they are (tablespoons and teaspoons are used everywhere).
"""
from __future__ import annotations

import re

_UNICODE_FRACTIONS = {"½": "1/2", "⅓": "1/3", "⅔": "2/3", "¼": "1/4", "¾": "3/4", "⅛": "1/8", "⅜": "3/8", "⅝": "5/8", "⅞": "7/8"}

# One amount: "2", "2.5", "1/2", "1 1/2", "1-1/2" (a whole number joined to a fraction).
_NUM = r"(?:\d+(?:\.\d+)?(?:[ -]\d+/\d+)?|\d+/\d+|\.\d+)"
# A range or choice: "3-4", "3 – 4", "1 to 1 1/2", "8 or 9".
_AMOUNT = rf"(?P<a>{_NUM})(?:(?P<sep>\s*[-–]\s*|\s+(?:to|or)\s+)(?P<b>{_NUM}))?"

# unit pattern -> (kind, factor to grams / millilitres / centimetres)
_UNITS: list[tuple[str, str, float]] = [
    (r"fl\.?\s?oz\.?|fluid\s+ounces?", "ml", 29.5735),
    (r"cups?|c\.(?=\s)", "ml", 240.0),
    (r"pints?|pts?\.?", "ml", 473.176),
    (r"quarts?|qts?\.?", "ml", 946.353),
    (r"gallons?|gal\.?", "ml", 3785.41),
    (r"ounces?|oz\.?", "g", 28.3495),
    (r"pounds?|lbs?\.?", "g", 453.592),
    # Sticks of butter, only in lines that speak of butter (not cinnamon or celery sticks).
    (r"sticks?(?!\s*(?:of\s+)?(?:cinnamon|celery|lemon\s*grass|rhubarb|gum|licorice|liquorice))", "stick", 113.4),
    (r"inch(?:es)?|in\.(?=\s)|[\"″]|′′|''", "cm", 2.54),
]
_UNIT_RE = "|".join(f"(?P<u{i}>{p})" for i, (p, _, _) in enumerate(_UNITS))
# "-" between amount and unit: "a 9-inch pan", "16-ounce can". "size" keeps "8-inch-square" readable.
_QTY = re.compile(rf"(?<![\d.])(?<!\d/)(?P<amount>{_AMOUNT})(?P<gap>\s*-\s*|\s*)(?:{_UNIT_RE})(?![a-zA-Z])", re.I)

# Pans: "9 x 13 inch", "9x13-inch", "8 by 8 inches", "9 x 5 x 3 inch".
_DIMS = re.compile(rf"(?<![\w/.])(?P<dims>{_NUM}(?:\s*(?:x|×|by)\s*{_NUM}){{1,2}})(?P<gap>\s*-?\s*)(?:inch(?:es)?|in\.(?=\s)|[\"″]|′′)(?![a-zA-Z])", re.I)

# Fahrenheit: "350°F", "350 ° F", "350 degrees F", "350 degrees Fahrenheit", "350F", "350oF".
_DEG = r"(?:\s*-?\s*(?:°|º|˚|o(?=\s*F\b))\s*|\s*-?\s*degrees?\s*|\s*deg\.?\s*|\s*-?\s*)"
_FAHRENHEIT = re.compile(rf"(?<![\w.])(?<!\d/)(?P<a>\d{{1,3}})(?:(?P<sep>\s*[-–/]\s*|\s+(?:to|or|and)\s+)(?P<b>\d{{1,3}}))?(?P<deg>{_DEG})(?:F\b|Fahrenheit\b|F(?=\.))", re.I)
# "350 degrees" with no letter after it: Fahrenheit in a US recipe when it is an oven heat.
_BARE_DEGREES = re.compile(r"(?<![\w/.])(?P<a>\d{3})(?:(?P<sep>\s*[-–/]\s*|\s+(?:to|or|and)\s+)(?P<b>\d{3}))?\s*(?:°|º|˚|degrees?)(?!\s*(?:C\b|Celsius|centigrade|F\b|Fahrenheit))", re.I)

# "Preheat oven to 425." or "bake at 350 for 30 minutes": an oven heat with no unit at all.
_OVEN_NUMBER = re.compile(r"(?P<pre>\b(?:oven|bake|baked|baking|broil|roast|heat)\w*\b[^.;]{0,30}?\b(?:to|at)\s+)(?P<a>\d{3})\b(?!\s*(?:°|º|˚|degrees?|deg|[CF]\b|minutes?|mins?|g\b|grams?|ml|%|watts?|w\b))", re.I)

_METRIC_WORD = r"(?:g|grams?|kg|kilos?|kilograms?|ml|mls|millilit(?:re|er)s?|l|lit(?:re|er)s?|cl|dl|cm|mm|°C|ºC|˚C|C|degrees?\s*C(?:elsius)?)"

_IMPERIAL_HINT = re.compile(r"\b(?:cups?|ounces?|oz|pounds?|lbs?|quarts?|pints?|°\s?F|degrees\s*F)\b", re.I)


# Grams in one US cup, for the solid things recipes measure by the cup most.
_CUP_GRAMS: list[tuple[str, float]] = [
    (r"butter|margarine", 227),
    (r"shortening|lard", 190),
    (r"whole[- ]wheat flour|wholemeal flour", 120),
    (r"(?:all[- ]purpose |plain |bread |self[- ]rising |self[- ]raising |cake |white |unbleached |wheat )*flour", 125),
    (r"(?:light |dark )?brown sugar", 220),
    (r"powdered sugar|confectioners'? sugar|icing sugar", 120),
    (r"(?:granulated |white |caster |cane )?sugar", 200),
    (r"(?:unsweetened )?cocoa(?: powder)?", 85),
    (r"(?:old[- ]fashioned |quick |rolled )*oats", 90),
    (r"(?:semi[- ]?sweet |dark |milk |white )?chocolate chips", 170),
    (r"(?:grated )?parmesan(?: cheese)?", 100),
    (r"(?:shredded |grated )(?:\w+ )?cheese|(?:shredded |grated )?(?:cheddar|mozzarella|swiss|monterey jack)(?: cheese)?(?:, shredded|, grated)?", 113),
    (r"(?:chopped |toasted )*(?:walnuts|pecans|nuts)", 120),
    (r"(?:sliced |slivered |chopped )*almonds", 110),
    (r"raisins|dried cranberries|craisins", 150),
    (r"cornmeal|polenta", 150),
    (r"corn ?starch|cornflour", 128),
    (r"(?:dry |dried |plain |panko )*bread ?crumbs|panko", 110),
    (r"(?:uncooked |long[- ]grain |white |brown )*rice(?! milk| vinegar| wine)", 185),
]
_CUP_GRAMS_RE = [(re.compile(rf"^\s*(?:\([^)]*\)\s*)?(?:of\s+)?(?:(?:packed|firmly|lightly|sifted|cold|softened|melted|unsalted|salted|chilled|room[- ]temperature|vegan|good|fresh),?\s+)*(?:{p})\b", re.I), g) for p, g in _CUP_GRAMS]


def _grams_per_cup(after: str) -> float | None:
    for pattern, grams in _CUP_GRAMS_RE:
        if pattern.match(after):
            return grams
    return None


def _value(text: str) -> float:
    text = text.strip()
    if " " in text or ("-" in text and "/" in text):
        whole, frac = re.split(r"[ -]", text, maxsplit=1)
        return float(whole) + _value(frac)
    if "/" in text:
        n, d = text.split("/")
        return float(n) / float(d) if float(d) else 0.0
    return float(text)


def _round(x: float, kind: str) -> str:
    """A friendly metric amount: 28 g -> 30 g, 1 cup -> 240 ml, 5 pounds -> 2.3 kg."""
    if kind == "cm":
        if x < 1:
            return f"{x:.1f}".rstrip("0").rstrip(".")
        return str(int(round(x)))
    if kind == "C":  # ovens in steps of 5, the rest exactly
        return str(int(5 * round(x / 5))) if x >= 100 else str(int(round(x)))
    if x >= 1000:
        big = x / 1000
        s = f"{big:.1f}".rstrip("0").rstrip(".") if big < 10 else str(int(round(big)))
        return s
    if x < 10:
        s = f"{round(x, 1):.1f}".rstrip("0").rstrip(".") if x < 3 else str(int(round(x)))
        return s or "0"
    if x < 100:
        return str(int(5 * round(x / 5)))
    if x < 250:
        return str(int(5 * round(x / 5)))
    return str(int(10 * round(x / 10)))


def _amount(a: float, b: float | None, sep: str | None, kind: str) -> str:
    """'240 ml', '1.4–1.8 kg', '20 or 23 cm' for a converted amount or range."""
    unit = {"ml": "ml", "g": "g", "cm": "cm"}[kind]
    big = kind in ("ml", "g") and max(a, b or 0) >= 1000
    if big:
        unit = "l" if kind == "ml" else "kg"
    first = _round(a, kind) if not big or a >= 1000 else f"{a / 1000:.1f}".rstrip("0").rstrip(".")
    if b is None:
        return f"{first} {unit}"
    second = _round(b, kind)
    if big and b < 1000:
        second = f"{b / 1000:.1f}".rstrip("0").rstrip(".")
    return f"{first}{sep}{second} {unit}"


def _celsius(f: float) -> float:
    return (f - 32) * 5 / 9


def convert(text: str, us: bool = True) -> str:
    """[text] with US amounts and Fahrenheit replaced. [us] says the whole recipe uses US units,
    which lets a bare "350 degrees" count as Fahrenheit."""
    for k, v in _UNICODE_FRACTIONS.items():
        text = re.sub(rf"(\d)\s?{k}", rf"\1 {v}", text).replace(k, v)
    text = re.sub(r"(\d)\s*o\s*C\b", r"\1°C", text)  # "150oC"

    def fahrenheit(m: re.Match) -> str:
        a = int(m.group("a"))
        b = int(m.group("b")) if m.group("b") else None
        if a < 90 and not m.group("deg").strip() and " " in m.group(0):  # "2 F": not a heat ("85F" is)
            return m.group(0)
        out = _round(_celsius(a), "C")
        if b is not None:
            out += f"{m.group('sep')}{_round(_celsius(b), 'C')}"
        return f"{_S}{out}°C{_E}"

    text = _FAHRENHEIT.sub(fahrenheit, text)
    if us:
        def bare(m: re.Match) -> str:
            a = int(m.group("a"))
            b = int(m.group("b")) if m.group("b") else None
            if not 200 <= a <= 550:
                return m.group(0)
            out = _round(_celsius(a), "C")
            if b is not None:
                out += f"{m.group('sep')}{_round(_celsius(b), 'C')}"
            return f"{_S}{out}°C{_E}"
        text = _BARE_DEGREES.sub(bare, text)

        def oven(m: re.Match) -> str:
            a = int(m.group("a"))
            if not 250 <= a <= 550:
                return m.group(0)
            return f"{m.group('pre')}{_S}{_round(_celsius(a), 'C')}°C{_E}"
        text = _OVEN_NUMBER.sub(oven, text)

    def dims(m: re.Match) -> str:
        parts = re.split(r"(\s*(?:x|×|by)\s*)", m.group("dims"), flags=re.I)
        out = "".join(p if i % 2 else _round(_value(p) * 2.54, "cm") for i, p in enumerate(parts))
        return f"{_S}{out} cm{_E}"

    text = _DIMS.sub(dims, text)

    def qty(m: re.Match) -> str:
        i = next(int(k[1:]) for k, v in m.groupdict().items() if k.startswith("u") and v)
        _, kind, factor = _UNITS[i]
        if kind == "stick":  # sticks of butter, only in a line that speaks of butter
            if not re.search(r"\b(?:butter|margarine)\b", m.string, re.I):
                return m.group(0)
            kind = "g"
        elif kind == "ml" and factor == 240.0:  # cups of something solid read better in grams
            grams = _grams_per_cup(m.string[m.end():m.end() + 60])
            if grams:
                kind, factor = "g", grams
        try:
            a = _value(m.group("a")) * factor
            b = _value(m.group("b")) * factor if m.group("b") else None
        except (ValueError, ZeroDivisionError):
            return m.group(0)
        sep = m.group("sep")
        if sep is not None and sep.strip() in ("to", "or"):
            sep = f" {sep.strip()} "
        elif sep is not None:
            sep = "–"
        return _S + _amount(a, b, sep, kind) + _E

    text = _QTY.sub(qty, text)
    return _dedupe(text)


_S = ""  # marks the start of an amount this module wrote
_E = ""  # and its end


def _one(name: str) -> str:
    """A metric amount, either one this module wrote (between _S and _E) or the recipe's own."""
    own = rf"(?:about |approx\.? |approximately |~)?\d[\d.,]*(?:\s*(?:–|-|to)\s*\d[\d.,]*)?\s*{_METRIC_WORD}(?![a-zA-Z])\.?"
    return rf"(?P<{name}>{_S}[^{_E}]*{_E}|{own})"


_PAIRS = [
    re.compile(rf"{_one('a')}\s*[(\[]\s*{_one('b')}\s*[)\]]", re.I),       # "1 cup (240 ml)"
    re.compile(rf"{_one('a')}\s*(?:/|\bor\b)\s*{_one('b')}", re.I),          # "10 oz / 280 g", "2.5 oz or 75 g"
    # "200°C (400°F / gas 6)" -> "200°C (gas 6)"
    re.compile(rf"{_one('a')}(?P<open>\s*[(\[]\s*){_one('b')}\s*(?:/|,|;|\bor\b)\s*", re.I),
]


_LATE_PAREN = re.compile(rf"\s*-?\s*[(\[]\s*{_S}(?P<x>[^{_E}]*){_E}\s*[)\]]")


def _drop_repeats(text: str) -> str:
    """'115 g butter (115 g)' -> '115 g butter': brackets holding only an amount we wrote, after an
    amount of the same kind earlier in the line."""
    def sub(m: re.Match) -> str:
        unit = m.group("x").split()[-1]
        before = re.sub(f"[{_S}{_E}]", "", m.string[:m.start()])
        same = {"g": r"k?g", "kg": r"k?g", "ml": r"m?l", "l": r"m?l", "cm": r"cm", "°C": r"°C"}.get(unit)
        if same and re.search(rf"\d\s*(?:{same})\b|\d°C", before) and (unit != "°C" or "°C" in before):
            return ""
        return m.group(0)
    return _LATE_PAREN.sub(sub, text)


def _pick(a: str, b: str) -> str:
    a_ours, b_ours = a.startswith(_S), b.startswith(_S)
    if a_ours != b_ours:
        return _tidy(b if a_ours else a)       # the recipe's own metric amount wins
    if a_ours and b_ours:
        grams = lambda x: bool(re.search(r"\bk?g" + _E, x))
        return b if grams(b) and not grams(a) else a
    return None


def _dedupe(text: str) -> str:
    """Two metric amounts side by side after converting, like '450 g (450 g)', '240 ml (225 g)'
    or '300g (280 g/480 ml)': keeps one, the recipe's own when it had one, else grams."""
    changed = True
    while changed:
        changed = False
        for pair in _PAIRS:
            def sub(m: re.Match) -> str:
                nonlocal changed
                keep = _pick(m.group("a"), m.group("b"))
                if keep is None:
                    return m.group(0)
                changed = True
                return keep + m.group("open") if "open" in m.groupdict() else keep
            text = pair.sub(sub, text)
    return _drop_repeats(text).replace(_S, "").replace(_E, "")


def _tidy(amount: str) -> str:
    """'225g' -> '225 g', '180°C' stays, '190 C' -> '190°C'."""
    amount = re.sub(r"(\d)\s*(g|kg|ml|l|cl|dl|cm|mm)\b", r"\1 \2", amount, flags=re.I)
    amount = re.sub(r"(\d)\s*(?:°|º|˚)?\s*C\b", r"\1°C", amount)
    amount = re.sub(r"(\d)\s*degrees?\s*C(?:elsius)?", r"\1°C", amount, flags=re.I)
    return amount


def is_us(lines: list[str]) -> bool:
    return any(_IMPERIAL_HINT.search(l) for l in lines)


def recipe(ingredients: list[str], steps: list[str]) -> tuple[list[str], list[str]]:
    us = is_us(ingredients + steps)
    return [convert(l, us) for l in ingredients], [convert(s, us) for s in steps]


# Checked by "texts.py check", so a change here can't quietly break what phones read.
EXAMPLES = [
    ("1 1/2 cups milk", "360 ml milk"),
    ("1 (16 ounce) package dry beans", "1 (450 g) package dry beans"),
    ("Bake at 350 degrees F.", "Bake at 175°C."),
    ("Preheat oven to 350 degrees. Grease a 9 x 13 inch pan", "Preheat oven to 175°C. Grease a 23 x 33 cm pan"),
    ("Preheat oven to 425.", "Preheat oven to 220°C."),
    ("2 pounds (900 g) beef", "900 g beef"),
    ("300g (10oz/2 cups) frozen peas", "300 g frozen peas"),
    ("1 cup (2 sticks) butter", "225 g butter"),
    ("1/2 cup butter (1 stick)", "115 g butter"),
    ("2 cinnamon sticks", "2 cinnamon sticks"),
    ("bake for 45 minutes at 375°F (190°C).", "bake for 45 minutes at 190°C."),
    ("Preheat the oven to 200°C (400°F / gas 6)", "Preheat the oven to 200°C (gas 6)"),
    ("1 ea. (3–4 pounds) chicken", "1 ea. (1.4–1.8 kg) chicken"),
    ("2 1/4 cups all-purpose flour", "280 g all-purpose flour"),
    ("1 cup packed brown sugar", "220 g packed brown sugar"),
    ("1/2 gallon chicken stock", "1.9 l chicken stock"),
    ("a 9-inch pie plate", "a 23 cm pie plate"),
    ("Cook 10 minutes at 70% power", "Cook 10 minutes at 70% power"),
    ("2 tablespoons sugar", "2 tablespoons sugar"),
    ("Chill to 40°F", "Chill to 4°C"),
]


def selftest() -> None:
    for before, after in EXAMPLES:
        got = convert(before)
        if got != after:
            raise ValueError(f"metric: {before!r} gave {got!r}, expected {after!r}")
