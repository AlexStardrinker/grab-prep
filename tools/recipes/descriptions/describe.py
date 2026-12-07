"""Short dish descriptions (about 150 characters, English and German), written by hand per recipe.

    python tools/recipes/descriptions/describe.py show FIRST LAST   # the facts to write from
    python tools/recipes/descriptions/describe.py todo [N]          # the next N without a description
    python tools/recipes/descriptions/describe.py pack [OUT.db]     # check and pack for the app
    python tools/recipes/descriptions/describe.py check             # check only

Sources are NNNNN.tsv in this folder (NNNNN = first id in the file): id, English, German,
tab separated, one recipe per line. Ids are those of recipes.db, so a rebuilt recipe database
needs the descriptions matched to the new ids. The Build workflow runs "pack" before Gradle, so
the app gets app/src/main/assets/descriptions.db (not kept in git). A recipe without a line
simply shows no description.
"""
import sqlite3
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
RECIPES_DB = ROOT / "app/src/main/assets/recipes.db"
APP_DB = ROOT / "app/src/main/assets/descriptions.db"
DROPPED = HERE.parent / "dropped.tsv"
# Aim for about 150 characters (what was asked for); these are the hard limits.
LENGTHS = {"English": (100, 190), "German": (100, 220)}


def read() -> dict[int, tuple[str, str]]:
    ids = {r[0] for r in sqlite3.connect(RECIPES_DB).execute("SELECT id FROM recipe")}
    # Recipes left out of the app: their lines stay here and are skipped when packing.
    dropped = {int(l.split("	")[0]) for l in DROPPED.read_text(encoding="utf-8").splitlines()[1:] if l}
    out: dict[int, tuple[str, str]] = {}
    errors = []
    for path in sorted(HERE.glob("*.tsv")):
        for n, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
            if not line.strip():
                continue
            at = f"{path.name}:{n}"
            parts = line.split("\t")
            if len(parts) != 3 or not parts[0].isdigit():
                errors.append(f"{at}: expected id<TAB>English<TAB>German")
                continue
            rid = int(parts[0])
            if rid in dropped:
                continue
            if rid not in ids:
                errors.append(f"{at}: no recipe {rid}")
            if rid in out:
                errors.append(f"{at}: recipe {rid} appears twice")
            for (name, (low, high)), text in zip(LENGTHS.items(), parts[1:]):
                if not low <= len(text) <= high or text != text.strip():
                    errors.append(f"{at}: {name} is {len(text)} characters, wanted {low} to {high}")
            out[rid] = (parts[1], parts[2])
    if errors:
        raise SystemExit("\n".join(errors))
    return out


def pack(target: Path) -> None:
    rows = read()
    target.unlink(missing_ok=True)
    con = sqlite3.connect(target)
    con.execute("CREATE TABLE description (id INTEGER PRIMARY KEY, en TEXT NOT NULL, de TEXT NOT NULL)")
    con.executemany("INSERT INTO description VALUES (?, ?, ?)", [(i, *t) for i, t in sorted(rows.items())])
    con.commit()
    con.execute("VACUUM")
    con.close()
    print(f"descriptions: {len(rows)} recipes -> {target}")


def show(where: str, args: tuple) -> None:
    sys.stdout.reconfigure(encoding="utf-8")
    sql = f"SELECT id, title, foods, minutes, steps FROM recipe WHERE {where} ORDER BY id"
    for rid, title, foods, minutes, steps in sqlite3.connect(RECIPES_DB).execute(sql, args):
        text = " ".join(steps.split())
        if len(text) > 160:
            text = text[:110] + " … " + text[-50:]
        print(f"{rid} {title} [{foods.replace('|', ', ')}] {minutes or '?'}m: {text}")


def todo(count: int) -> None:
    """Breakfasts, lunches and drinks first, then the rest."""
    done = set(read())
    con = sqlite3.connect(RECIPES_DB)
    first = "(meal IN ('breakfast', 'drink') OR lunch = 1)"
    ids = [r[0] for r in con.execute(f"SELECT id FROM recipe ORDER BY NOT {first}, id") if r[0] not in done]
    print(f"# {len(done)} written, {len(ids)} to go", flush=True)
    batch = ids[:count]
    show(f"id IN ({','.join('?' * len(batch))})", tuple(batch))


def main(argv: list[str]) -> int:
    command = argv[1] if len(argv) > 1 else ""
    if command == "show":
        show("id BETWEEN ? AND ?", (int(argv[2]), int(argv[3])))
    elif command == "todo":
        todo(int(argv[2]) if len(argv) > 2 else 100)
    elif command == "pack":
        pack(Path(argv[2]) if len(argv) > 2 else APP_DB)
    elif command == "check":
        with tempfile.TemporaryDirectory() as tmp:
            pack(Path(tmp) / "check.db")
    else:
        print(__doc__)
        return 2
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
