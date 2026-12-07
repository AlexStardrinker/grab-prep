"""Remove duplicate and near-duplicate recipes, keeping the most complete version of each dish.

Two recipes count as the same dish when
  1. their titles match once case, accents, punctuation, a trailing number ("Crêpes II", "Hummus 3"),
     a note in brackets ("(Original Version)") and a few filler words ("easy", "best", "my") are ignored, and
  2. they share most of their foods: at least SAME_FOODS of the foods in either recipe (Jaccard overlap),
     not counting salt, pepper and water, which nearly every recipe has.
Recipes with a matching title but different foods ("Apple Cake" with walnuts and oil vs. one with
butter and whipped cream) are different dishes and both stay. Recipes whose steps are word for word
the same and that pass the same food test are reposts under another title ("Oriental Chicken Stir Fry" /
"Asian Chicken Stir Fry"). Shared steps alone are not enough: short generic steps ("Blend until smooth.")
appear in many different smoothies, and "Raspberry Icing" / "Blackberry Icing" differ in the food that matters.

Within a group of the same dish the most complete recipe stays: more ingredient lines, more steps
and fuller instructions win; ties go to Wikibooks, then to a fixed hash so builds are repeatable.

Rows are the tuples build.py makes: (source, title, author, url, foods, ingredients, steps).
"""
import hashlib
import re
import unicodedata

SAME_FOODS = 0.6
STAPLES = {"salt", "pepper", "black pepper", "water"}
FILLER = {
    "a", "the", "my", "our", "easy", "easiest", "best", "simple", "quick", "homemade",
    "classic", "perfect", "favorite", "favourite", "delicious", "yummy", "basic", "traditional", "recipe",
    "version", "grandma", "grandmas", "mom", "moms",
}
# Kept even inside brackets: "Chocolate Chip Cookies (Gluten-Free)" is a different recipe for some people.
DIET = re.compile(r"gluten[ -]?free|dairy[ -]?free|egg[ -]?free|sugar[ -]?free|vegan|vegetarian|paleo|keto|low[ -]?(?:carb|fat)")
ROMAN = re.compile(r"^(?:i{1,3}|iv|v|vi{1,3}|ix|x|xi{1,3})$")


def title_key(title: str) -> str:
    t = unicodedata.normalize("NFKD", title).encode("ascii", "ignore").decode().lower()
    diet = " ".join(sorted(m.replace(" ", "").replace("-", "") for m in DIET.findall(t)))
    t = re.sub(r"\(.*?\)|\[.*?\]", " ", t).replace("&", " and ")
    t = DIET.sub(" ", t)
    t = re.sub(r"'s\b", "s", t)
    words = re.sub(r"[^a-z0-9]+", " ", t).split()
    # Drop trailing version marks: "II", "2", "#2".
    while len(words) > 1 and (ROMAN.match(words[-1]) or words[-1].isdigit()):
        words.pop()
    words = [w for w in words if w not in FILLER] or words
    # "Pancake" and "Pancakes" are the same dish.
    words = [w[:-1] if len(w) > 3 and w.endswith("s") and not w.endswith("ss") else w for w in words]
    return " ".join(words + ([diet] if diet else []))


def foods_of(row: tuple) -> frozenset[str]:
    return frozenset(f.rstrip("?") for f in row[4].split("|")) - STAPLES


def overlap(a: frozenset[str], b: frozenset[str]) -> float:
    if not a and not b:
        return 1.0
    return len(a & b) / len(a | b)


def steps_key(row: tuple) -> str:
    return re.sub(r"[^a-z0-9]", "", row[6].lower())


def completeness(row: tuple) -> tuple:
    ing_lines = [l for l in row[5].split("\n") if l and not l.startswith("## ")]
    steps = row[6].split("\n")
    score = len(ing_lines) + 1.5 * len(steps) + min(len(row[6]), 3000) / 150
    return (-score, 0 if row[0] == "wikibooks" else 1, hashlib.sha1((row[3] + row[1]).encode()).hexdigest())


def dedupe(rows: list[tuple]) -> tuple[list[tuple], list[tuple[tuple, tuple]]]:
    """Return (kept rows in their original order, [(removed row, the row kept in its place)])."""
    ranked = sorted(range(len(rows)), key=lambda i: completeness(rows[i]))
    kept_by_title: dict[str, list[int]] = {}
    kept_by_steps: dict[str, list[int]] = {}
    keep: set[int] = set()
    removed: list[tuple[tuple, tuple]] = []
    for i in ranked:
        row = rows[i]
        foods = foods_of(row)
        sk, tk = steps_key(row), title_key(row[1])
        twin = next((j for j in kept_by_steps.get(sk, []) if overlap(foods, foods_of(rows[j])) >= SAME_FOODS), None)
        if twin is None:
            twin = next((j for j in kept_by_title.get(tk, []) if overlap(foods, foods_of(rows[j])) >= SAME_FOODS), None)
        if twin is not None:
            removed.append((row, rows[twin]))
            continue
        keep.add(i)
        kept_by_title.setdefault(tk, []).append(i)
        kept_by_steps.setdefault(sk, []).append(i)
    return [r for i, r in enumerate(rows) if i in keep], removed
