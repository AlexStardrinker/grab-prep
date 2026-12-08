"""Cut scraped junk out of method text: reader comments, links, blog adverts and footnotes.

    python tools/recipes/clean_steps.py     # apply to the committed recipes.db (ids stay the same)

build.py uses clean_steps() too, so a rebuilt database stays clean.
"""
import re

# Everything from here to the end of the recipe is reader comments, not method.
TAIL = re.compile(r"\bComments?\s*:")
# Asides that point somewhere else, inside an otherwise useful sentence.
ASIDE = re.compile(r"\s*\([^()]*(?:click here|see blog)[^()]*\)", re.I)
# A sentence containing any of these is an advert, link or footnote.
JUNK = re.compile(
    r"https?:|www\.|\w\.(?:com|net|org|info)\b|<\s*/?\s*a[\s>]|href=|\[/?url|↑"
    r"|click here|click for|©|facebook page|my website|appeared first on|\bmy (?:food )?blog\b|\bsubscribe\b|\bfollow (?:me|us) on\b",
    re.I)
SENTENCE_END = re.compile(r"(?<=[.!?])\s+(?=[A-Z(\"'<↑\[])")


def clean_steps(text: str) -> str:
    """Steps, one per line, without the junk."""
    tail = TAIL.search(text)
    if tail:
        text = text[:tail.start()]
    text = ASIDE.sub("", text)
    lines = []
    for line in text.split("\n"):
        if JUNK.search(line):
            line = " ".join(s for s in SENTENCE_END.split(line) if not JUNK.search(s))
        if line.strip():
            lines.append(line.strip())
    return "\n".join(lines)


if __name__ == "__main__":
    import sqlite3
    import sys
    from pathlib import Path

    sys.path.insert(0, str(Path(__file__).resolve().parent))
    from enrich import enrich_db

    path = Path(__file__).resolve().parents[2] / "app/src/main/assets/recipes.db"
    db = sqlite3.connect(path)
    changed = []
    for rid, steps in db.execute("SELECT id, steps FROM recipe").fetchall():
        new = clean_steps(steps)
        if new != steps and len(new) >= 40:
            changed.append((new, rid))
    db.executemany("UPDATE recipe SET steps = ? WHERE id = ?", changed)
    db.commit()
    db.close()
    enrich_db(str(path))  # step count, minutes and meal are read from the steps
    db = sqlite3.connect(path)
    db.execute("VACUUM")
    db.close()
    print(f"cleaned {len(changed)} recipes")
