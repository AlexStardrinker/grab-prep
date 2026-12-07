"""Recipe translations: export English recipes in batches and pack translations for the app.

    python tools/recipes/translations/texts.py export FIRST LAST        # English, block format
    python tools/recipes/translations/texts.py titles FIRST LAST        # English titles, id<TAB>title
    python tools/recipes/translations/texts.py pack [OUT_DIR]           # writes OUT_DIR/<lang>.db
    python tools/recipes/translations/texts.py check                    # check every translation
    python tools/recipes/translations/texts.py metric FIRST LAST        # English in metric, block format

Sources, all UTF-8 text in this folder:

  titles/NNNNN.tsv    one recipe per line: id, then the title in pt, es, de, fr, it, ja,
                      tab separated (header line "id<TAB>pt<TAB>es..." first).
  <lang>/NNNNN.txt    whole recipes in block format:

        # 101
        Sopa africana de batata-doce
        - 1 colher de sopa de óleo de canola
        ## Para o molho
        > Em uma panela grande, aqueça o óleo.

      "# id" starts a recipe, the next line is its title, "- " is an ingredient line, "## " is an
      ingredient group heading and "> " is a step. Ingredient lines, headings and steps must match
      the English recipe one for one, so step timers and food pictures still line up.

A whole recipe wins over its title-only line. The Build workflow runs "pack" before Gradle, so the
app gets app/src/main/assets/recipe-text/<lang>.db (not kept in git):
table text(id INTEGER PRIMARY KEY, title TEXT NOT NULL, ingredients TEXT, steps TEXT), stored like
recipes.db (lines joined by newlines, "## " marks a heading); ingredients and steps are NULL when
only the title is translated.

"pack" also writes OUT_DIR/metric.db, the same table with the English recipes in metric amounts and
Celsius (see metric.py), only for recipes that change. Phones in another language read it for any
recipe without a whole translation, so the steps they read are in their units.
"""
from __future__ import annotations

import sqlite3
import sys
import tempfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import metric  # noqa: E402

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
RECIPES_DB = ROOT / "app/src/main/assets/recipes.db"
APP_DIR = ROOT / "app/src/main/assets/recipe-text"
DROPPED = HERE.parent / "dropped.tsv"
LANGUAGES = ["pt", "es", "de", "fr", "it", "ja"]


def english() -> dict[int, tuple[str, list[str], list[str]]]:
    con = sqlite3.connect(RECIPES_DB)
    out = {}
    for rid, title, ingredients, steps in con.execute("SELECT id, title, ingredients, steps FROM recipe ORDER BY id"):
        lines = [l.strip() for l in ingredients.splitlines() if l.strip()]
        out[rid] = (title, lines, [s.strip() for s in steps.splitlines() if s.strip()])
    return out


def block(rid: int, title: str, ingredients: list[str], steps: list[str]) -> str:
    rows = [f"# {rid}", title]
    rows += [l if l.startswith("## ") else f"- {l}" for l in ingredients]
    rows += [f"> {s}" for s in steps]
    return "\n".join(rows)


def dropped() -> set[int]:
    """Recipes left out of the app. Their translations stay in the repo and are skipped when packing."""
    return {int(line.split("\t")[0]) for line in DROPPED.read_text(encoding="utf-8").splitlines()[1:] if line}


def parse_blocks(path: Path) -> dict[int, tuple[str, list[str], list[str]]]:
    recipes: dict[int, tuple[str, list[str], list[str]]] = {}
    rid = None
    title = None
    ingredients: list[str] = []
    steps: list[str] = []

    def done():
        if rid is not None:
            if not title:
                raise ValueError(f"{path.name}: recipe {rid} has no title")
            if rid in recipes:
                raise ValueError(f"{path.name}: recipe {rid} appears twice")
            recipes[rid] = (title, ingredients, steps)

    for n, raw in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
        line = raw.strip()
        if not line:
            continue
        if line.startswith("# "):
            done()
            rid, title, ingredients, steps = int(line[2:]), None, [], []
        elif rid is None:
            raise ValueError(f"{path.name}:{n}: text before the first '# id' line")
        elif title is None:
            title = line
        elif line.startswith("## "):
            ingredients.append("## " + line[3:].strip())
        elif line.startswith("- "):
            ingredients.append(line[2:].strip())
        elif line.startswith("> "):
            steps.append(line[2:].strip())
        else:
            raise ValueError(f"{path.name}:{n}: line must start with '- ', '## ' or '> ': {line[:40]}")
    done()
    return recipes


def load(lang: str, en: dict) -> dict[int, tuple[str, str | None, str | None]]:
    """id -> (title, ingredients, steps) for one language, checked against the English recipes."""
    rows: dict[int, tuple[str, str | None, str | None]] = {}
    col = LANGUAGES.index(lang) + 1
    skip = dropped()
    for path in sorted((HERE / "titles").glob("*.tsv")):
        lines = path.read_text(encoding="utf-8").splitlines()
        if lines[0].split("\t") != ["id", *LANGUAGES]:
            raise ValueError(f"{path.name}: header must be id, {', '.join(LANGUAGES)}")
        for n, line in enumerate(lines[1:], 2):
            if not line.strip():
                continue
            cells = line.split("\t")
            if len(cells) != len(LANGUAGES) + 1:
                raise ValueError(f"{path.name}:{n}: expected {len(LANGUAGES) + 1} columns, got {len(cells)}")
            rid = int(cells[0])
            if rid in skip:
                continue
            if rid not in en:
                raise ValueError(f"{path.name}:{n}: no recipe {rid}")
            title = cells[col].strip()
            if not title:
                raise ValueError(f"{path.name}:{n}: empty {lang} title")
            rows[rid] = (title, None, None)
    for path in sorted((HERE / lang).glob("*.txt")) if (HERE / lang).is_dir() else []:
        for rid, (title, ingredients, steps) in parse_blocks(path).items():
            if rid in skip:
                continue
            if rid not in en:
                raise ValueError(f"{path.name}: no recipe {rid}")
            _, en_ing, en_steps = en[rid]
            heads = [l.startswith("## ") for l in ingredients]
            en_heads = [l.startswith("## ") for l in en_ing]
            if heads != en_heads:
                raise ValueError(
                    f"{path.name}: recipe {rid} has {len(ingredients)} ingredient lines/headings, "
                    f"English has {len(en_ing)} (or the headings are in other places)"
                )
            if len(steps) != len(en_steps):
                raise ValueError(f"{path.name}: recipe {rid} has {len(steps)} steps, English has {len(en_steps)}")
            rows[rid] = (title, "\n".join(ingredients), "\n".join(steps))
    return rows


def pack(out_dir: Path) -> list[Path]:
    en = english()
    out_dir.mkdir(parents=True, exist_ok=True)
    written = []
    for lang in LANGUAGES:
        rows = load(lang, en)
        target = out_dir / f"{lang}.db"
        if target.exists():
            target.unlink()
        if not rows:
            continue
        con = sqlite3.connect(target)
        con.execute(
            "CREATE TABLE text (id INTEGER PRIMARY KEY, title TEXT NOT NULL, ingredients TEXT, steps TEXT)"
        )
        con.executemany("INSERT INTO text VALUES (?, ?, ?, ?)", [(k, *rows[k]) for k in sorted(rows)])
        con.commit()
        con.execute("VACUUM")
        con.close()
        full = sum(1 for r in rows.values() if r[1] is not None)
        print(f"{lang}: {len(rows)} titles, {full} whole recipes -> {target}")
        written.append(target)
    written.append(pack_metric(en, out_dir))
    return written


def pack_metric(en: dict, out_dir: Path) -> Path:
    target = out_dir / "metric.db"
    if target.exists():
        target.unlink()
    rows = []
    for rid, (title, ingredients, steps) in en.items():
        m_ing, m_steps = metric.recipe(ingredients, steps)
        if m_ing != ingredients or m_steps != steps:
            rows.append((rid, title, "\n".join(m_ing), "\n".join(m_steps)))
    con = sqlite3.connect(target)
    con.execute("CREATE TABLE text (id INTEGER PRIMARY KEY, title TEXT NOT NULL, ingredients TEXT, steps TEXT)")
    con.executemany("INSERT INTO text VALUES (?, ?, ?, ?)", rows)
    con.commit()
    con.execute("VACUUM")
    con.close()
    print(f"metric: {len(rows)} recipes -> {target}")
    return target


def check() -> int:
    """Packs into a temporary folder, which fails loudly on any translation that doesn't line up."""
    metric.selftest()
    with tempfile.TemporaryDirectory() as tmp:
        pack(Path(tmp))
    return 0


def main(argv: list[str]) -> int:
    if len(argv) >= 2 and argv[1] in ("export", "titles"):
        first, last = int(argv[2]), int(argv[3])
        en = english()
        sys.stdout.reconfigure(encoding="utf-8")
        for rid in range(first, last + 1):
            if rid not in en:
                continue
            title, ing, steps = en[rid]
            print(f"{rid}\t{title}" if argv[1] == "titles" else block(rid, title, ing, steps) + "\n")
        return 0
    if len(argv) >= 2 and argv[1] == "metric":
        en = english()
        sys.stdout.reconfigure(encoding="utf-8")
        for rid in range(int(argv[2]), int(argv[3]) + 1):
            if rid in en:
                title, ing, steps = en[rid]
                print(block(rid, title, *metric.recipe(ing, steps)) + "\n")
        return 0
    if len(argv) >= 2 and argv[1] == "pack":
        pack(Path(argv[2]) if len(argv) > 2 else APP_DIR)
        return 0
    if len(argv) >= 2 and argv[1] == "check":
        return check()
    print(__doc__)
    return 2


if __name__ == "__main__":
    sys.exit(main(sys.argv))
