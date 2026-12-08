"""Build the bundled recipe database from the raw sources.

    python tools/recipes/build.py RAW_DIR OUT.db

RAW_DIR holds foodista-dolma-0000.json.gz (Common Pile copy of Foodista, CC BY 3.0) and
wikibooks.json.gz (gossminn/wikibooks-cookbook recipes_parsed.json, CC BY-SA 4.0).
Writes a SQLite file the app copies out of its assets and reads directly, plus a stats report.
"""
import gzip
import hashlib
import json
import os
import re
import sqlite3
import sys
import unicodedata

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from clean_line import clean, is_section_header  # noqa: E402
from clean_steps import clean_steps  # noqa: E402
from vocab import Vocab, norm, DROP  # noqa: E402
from enrich import enrich_db  # noqa: E402
from dedupe import dedupe  # noqa: E402

# Bump when the database layout changes; the app re-copies the file when this differs.
SCHEMA_VERSION = 2
MIN_INGREDIENTS = 3
MAX_INGREDIENTS = 25
MAX_STEPS_CHARS = 5000
MAX_TITLE = 80
# How many recipes to number. The full set (~33k) makes a ~45 MB database; this keeps the app small.
# The app ships these minus the ones listed in dropped.tsv (about 10,000), see left_out().
MAX_RECIPES = 15000
DROPPED = os.path.join(os.path.dirname(os.path.abspath(__file__)), "dropped.tsv")

FOODISTA = ("foodista", "Foodista", "CC BY 3.0", "https://creativecommons.org/licenses/by/3.0/")
WIKIBOOKS = ("wikibooks", "Wikibooks Cookbook", "CC BY-SA 4.0", "https://creativecommons.org/licenses/by-sa/4.0/")

vocab = Vocab()
stats: dict[str, int] = {}


def bump(key: str, n: int = 1):
    stats[key] = stats.get(key, 0) + n


def tidy(text: str) -> str:
    text = unicodedata.normalize("NFKC", text).replace("⁄", "/")
    return re.sub(r"\s+", " ", text).strip()


def map_ingredients(lines: list[str]):
    """Return (display lines, [(canonical, optional)]) or None when a line can't be understood."""
    shown: list[str] = []
    foods: dict[str, bool] = {}
    for raw in lines:
        line = tidy(raw).lstrip("•*-–· ").strip()
        if not line:
            continue
        if is_section_header(line):
            shown.append("## " + line.rstrip(":"))
            continue
        phrase, optional = clean(line)
        mapped = vocab.map(phrase)
        if mapped is None:
            bump("unknown_ingredient_lines")
            return None
        shown.append(line)
        for food in mapped:
            # A food listed as required anywhere stays required.
            foods[food] = foods.get(food, True) and optional
    return shown, list(foods.items())


def split_numbered_steps(text: str) -> list[str]:
    """Foodista runs steps together as "1 Do this. 2 Do that." Split on the expected next number."""
    text = tidy(text)
    steps, expected, start, pos = [], 1, 0, 0
    first = re.match(r"1\s+", text)
    if not first:
        return [text] if text else []
    start = first.end()
    expected = 2
    while True:
        m = re.compile(r"(?:(?<=[.!?)\"'])|(?<=[.!?)]\")) %d\s+(?=\S)" % expected).search(text, start)
        if not m:
            steps.append(text[start:].strip())
            break
        steps.append(text[start:m.start()].strip())
        start = m.end()
        expected += 1
    return [s for s in steps if s]


def foodista_recipes(path: str):
    for raw in gzip.open(path, "rt", encoding="utf-8"):
        d = json.loads(raw)
        url = d["metadata"]["url"]
        if "/recipe/" not in url:
            continue
        bump("foodista_seen")
        if "creativecommons.org/licenses/by/3.0" not in d["metadata"].get("license", ""):
            bump("foodista_skipped_licence")
            continue
        text = d["text"]
        title = text.split("\n", 1)[0].strip()
        m = re.search(r"\nIngredients\n(.*?)\nPreparation\n(.*?)(?:\nAbout\n|\nTools\n|\Z)", text, re.S)
        if not m:
            bump("foodista_skipped_no_sections")
            continue
        ing_lines = [l for l in m.group(1).split("\n") if l.strip()]
        steps = split_numbered_steps(m.group(2))
        authors = d["metadata"].get("authors") or []
        yield FOODISTA, url, title, ", ".join(authors), ing_lines, steps


def wikibooks_recipes(path: str):
    for rec in json.load(gzip.open(path, "rt", encoding="utf-8")):
        r = rec["recipe_data"]
        bump("wikibooks_seen")
        lines = r["text_lines"]
        ing = [l["text"] for l in lines if l["line_type"] == "ul" and l["section"] and "ngredient" in l["section"]]
        steps = [l["text"] for l in lines if l["line_type"] == "ol" and l["section"]
                 and re.search(r"procedure|preparation|method|direction|instruction|step", l["section"], re.I)]
        title = re.sub(r"\s+", " ", r["title"]).strip()
        yield WIKIBOOKS, r["url"], title, "Wikibooks contributors", ing, steps


def looks_english(text: str) -> bool:
    letters = [c for c in text if c.isalpha()]
    if not letters:
        return False
    ascii_share = sum(c.isascii() for c in letters) / len(letters)
    return ascii_share > 0.97 and re.search(r"\b(the|and|with|until|add|in)\b", text, re.I) is not None


def pick_best(rows: list[tuple], limit: int) -> list[tuple]:
    """Keep the recipes most likely to be useful: everyday foods, a sensible length, clear steps."""
    counts: dict[str, int] = {}
    for r in rows:
        for f in r[4].split("|"):
            counts[f.rstrip("?")] = counts.get(f.rstrip("?"), 0) + 1
    common = {f for f, _ in sorted(counts.items(), key=lambda kv: -kv[1])[:120]}

    def score(r: tuple) -> float:
        foods = [f.rstrip("?") for f in r[4].split("|")]
        steps = r[6].split("\n")
        title = r[1]
        s = 3.0 * sum(f in common for f in foods) / len(foods)
        s += 2.0 if 5 <= len(foods) <= 12 else 0.0
        s += 1.0 if len(steps) >= 2 else 0.0
        s += 1.0 if 150 <= len(r[6]) <= 2500 else 0.0
        s += 1.0 if r[0] == "wikibooks" else 0.0
        s -= 1.0 if title.isupper() or "!" in title or "?" in title else 0.0
        return s

    def tiebreak(r: tuple) -> str:
        return hashlib.sha1((r[3] + r[1]).encode()).hexdigest()

    ranked = sorted(rows, key=lambda r: (-score(r), tiebreak(r)))
    stats["recipes_before_cap"] = len(rows)
    return ranked[:limit]


def left_out(path: str = DROPPED) -> set[str]:
    """Source URLs of the recipes kept in the repo but not shipped. Delete a line to bring one back."""
    with open(path, encoding="utf-8") as f:
        return {line.split("\t")[1] for line in f.read().splitlines()[1:] if line}


def build(raw_dir: str, out_path: str):
    os.makedirs(os.path.dirname(os.path.abspath(out_path)), exist_ok=True)
    if os.path.exists(out_path):
        os.remove(out_path)
    db = sqlite3.connect(out_path)
    db.executescript(f"""
        PRAGMA user_version = {SCHEMA_VERSION};
        CREATE TABLE source (id TEXT PRIMARY KEY, name TEXT NOT NULL, licence TEXT NOT NULL, licence_url TEXT NOT NULL);
        CREATE TABLE recipe (
            id INTEGER PRIMARY KEY,
            source TEXT NOT NULL REFERENCES source(id),
            title TEXT NOT NULL,
            author TEXT NOT NULL,
            url TEXT NOT NULL,
            foods TEXT NOT NULL,        -- canonical food names, '|' separated; optional ones end with '?'
            ingredients TEXT NOT NULL,  -- ingredient lines as written, one per line; a leading double hash marks a group
            steps TEXT NOT NULL         -- steps, one per line
        );
        CREATE TABLE alias (alias TEXT PRIMARY KEY, food TEXT NOT NULL);
    """)
    for src in (FOODISTA, WIKIBOOKS):
        db.execute("INSERT INTO source VALUES (?,?,?,?)", src)

    seen_keys: set[str] = set()
    rows = []
    sources = [
        wikibooks_recipes(os.path.join(raw_dir, "wikibooks.json.gz")),
        foodista_recipes(os.path.join(raw_dir, "foodista-dolma-0000.json.gz")),
    ]
    for gen in sources:
        for src, url, title, author, ing_lines, steps in gen:
            sid = src[0]
            title = re.sub(r"\s+recipe$", "", tidy(title), flags=re.I)
            if not title or len(title) > MAX_TITLE:
                bump(f"{sid}_skipped_title")
                continue
            mapped = map_ingredients(ing_lines)
            if mapped is None:
                bump(f"{sid}_skipped_unknown_ingredient")
                continue
            shown, foods = mapped
            required = [f for f, opt in foods if not opt]
            if not (MIN_INGREDIENTS <= len(foods) <= MAX_INGREDIENTS) or len(required) < 2:
                bump(f"{sid}_skipped_ingredient_count")
                continue
            steps = [tidy(s) for s in steps if tidy(s)]
            steps_text = "\n".join(steps)
            if not steps or len(steps_text) < 40 or len(steps_text) > MAX_STEPS_CHARS:
                bump(f"{sid}_skipped_steps")
                continue
            if not looks_english(steps_text):
                bump(f"{sid}_skipped_language")
                continue
            # Same title and same foods = duplicate post.
            key = re.sub(r"[^a-z]", "", title.lower()) + "|" + ",".join(sorted(f for f, _ in foods))
            if key in seen_keys:
                bump(f"{sid}_skipped_duplicate")
                continue
            seen_keys.add(key)
            foods_text = "|".join(f + ("?" if opt else "") for f, opt in foods)
            rows.append((sid, title, author, url, foods_text, "\n".join(shown), steps_text))
            bump(f"{sid}_kept")

    # Near-duplicates (same dish posted twice, "Crêpes II") go before the cap, so other recipes fill the gap.
    rows, removed = dedupe(rows)
    stats["near_duplicates_removed"] = len(removed)
    rows = pick_best(rows, MAX_RECIPES)
    rows.sort(key=lambda r: (r[1].lower(), r[3]))
    # Ids are given before leaving recipes out, so translations and saved recipes keep pointing at the same dish.
    skip = left_out()
    numbered = [(i, *r) for i, r in enumerate(rows, 1) if r[3] not in skip]
    # Cleaned after choosing and numbering, so the cleaning never changes which recipes get which id.
    numbered = [(*r[:-1], clean_steps(r[-1]) if len(clean_steps(r[-1])) >= 40 else r[-1]) for r in numbered]
    stats["left_out"] = len(rows) - len(numbered)
    rows = [r[1:] for r in numbered]
    db.executemany(
        "INSERT INTO recipe (id, source, title, author, url, foods, ingredients, steps) VALUES (?,?,?,?,?,?,?,?)",
        numbered)

    used = {f.rstrip("?") for r in rows for f in r[4].split("|")}
    aliases = {}
    for alias_key, canon in vocab.lookup.items():
        if canon != DROP and canon in used and alias_key != norm(canon):
            aliases[alias_key] = canon
    db.executemany("INSERT INTO alias VALUES (?,?)", sorted(aliases.items()))
    db.commit()
    db.close()
    # Meal type, cooking time and step count (columns meal, minutes, step_count).
    stats.update(enrich_db(out_path))
    db = sqlite3.connect(out_path)
    db.execute("VACUUM")
    db.close()
    stats["recipes_total"] = len(rows)
    stats["foods_used"] = len(used)
    stats["aliases"] = len(aliases)
    stats["db_bytes"] = os.path.getsize(out_path)
    # Hash of the content, not the file bytes, so different SQLite versions give the same answer.
    content = hashlib.sha1()
    check = sqlite3.connect(out_path)
    for table in ("source", "recipe", "alias"):
        for row in check.execute(f"SELECT * FROM {table} ORDER BY 1"):
            content.update(repr(row).encode())
    check.close()
    stats["content_sha1"] = content.hexdigest()  # type: ignore[assignment]
    return stats


if __name__ == "__main__":
    result = build(sys.argv[1], sys.argv[2])
    report = json.dumps(result, indent=1, sort_keys=True)
    print(report)
    if len(sys.argv) > 3:
        with open(sys.argv[3], "w", encoding="utf-8") as f:
            f.write(report + "\n")
