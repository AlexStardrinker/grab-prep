"""Map a cleaned ingredient phrase to a canonical food name from vocab.txt."""
import os
import re

HERE = os.path.dirname(os.path.abspath(__file__))
DROP = "-"

IRREGULAR = {"leaves": "leaf", "loaves": "loaf", "halves": "half", "knives": "knife", "radishes": "radish",
             "tomatoes": "tomato", "potatoes": "potato", "mangoes": "mango", "dishes": "dish"}
NOT_PLURAL = {"hummus", "couscous", "asparagus", "molasses", "swiss", "bass", "citrus", "grits", "brussels",
              "peas", "cress", "watercress", "chives", "series", "species", "herbes", "glass", "anise", "bitters",
              "tahini", "jus", "lentils", "oats"}


def singular(word: str) -> str:
    if word in IRREGULAR:
        return IRREGULAR[word]
    if word in NOT_PLURAL or len(word) <= 3:
        return word
    if word.endswith("ies"):
        return word[:-3] + "y"
    if word.endswith("oes"):
        return word[:-2]
    if word.endswith(("ches", "shes", "sses", "xes")):
        return word[:-2]
    if word.endswith(("ss", "us", "is")):
        return word
    if word.endswith("s"):
        return word[:-1]
    return word


def norm(phrase: str) -> str:
    return " ".join(singular(w) for w in phrase.split())


# Aliases that name a cut or form rather than the food ("swordfish steak" is fish, not beef).
WEAK = {"steak", "meat", "roast", "breast", "fillet", "filet", "mince", "chuck", "rib", "drumstick", "liver",
        "cheese", "sauce", "oil", "powder", "juice", "stock", "broth", "soup", "flake", "mix"}


class Vocab:
    def __init__(self, path: str = os.path.join(HERE, "vocab.txt")):
        self.lookup: dict[str, str] = {}
        self.canonical: list[str] = []
        self.max_words = 1
        for raw in open(path, encoding="utf-8"):
            line = raw.split("#", 1)[0].strip() if raw.lstrip().startswith("#") else raw.strip()
            if not line:
                continue
            names = [n.strip() for n in line.split("|") if n.strip()]
            canon = names[0]
            if canon != DROP:
                self.canonical.append(canon)
            for n in names:
                if n == DROP:
                    continue
                key = norm(n)
                # First definition wins, so a food's own line beats a later generic one.
                self.lookup.setdefault(key, canon)
                self.max_words = max(self.max_words, len(key.split()))

    def _best_span(self, words: list[str]):
        """Longest known n-gram; ties go to the rightmost (the head noun is usually last)."""
        for size in range(min(self.max_words, len(words)), 0, -1):
            found = []
            for start in range(len(words) - size, -1, -1):
                key = " ".join(words[start:start + size])
                if key in self.lookup:
                    found.append((key in WEAK, start, size, self.lookup[key]))
            if found:
                found.sort(key=lambda f: f[0])  # stable: strong names first, then rightmost
                _, start, size, canon = found[0]
                return start, size, canon
        return None

    def map_part(self, phrase: str):
        """One food phrase -> canonical name, DROP, or None (unknown)."""
        words = norm(phrase).split()
        if not words:
            return DROP
        whole = " ".join(words)
        if whole in self.lookup:
            return self.lookup[whole]
        span = self._best_span(words)
        if span is None:
            return None
        start, size, canon = span
        leftover = words[:start] + words[start + size:]
        # Accept when the rest is short (brand words, adjectives) or itself unknown filler.
        if len(leftover) <= 2:
            return canon
        rest = self._best_span(leftover)
        return canon if rest is None or len(leftover) <= 3 else None

    def map(self, phrase: str) -> list[str] | None:
        """Phrase (with '|' for "or" and '&' for "and") -> list of canonical foods, [] to drop, None if unknown."""
        whole = self.map_part(phrase.replace("&", " ").replace("|", " "))
        if "&" not in phrase and "|" not in phrase:
            return None if whole is None else ([] if whole == DROP else [whole])
        # "x or y": the first alternative that maps.
        if "|" in phrase and "&" not in phrase:
            for alt in phrase.split("|"):
                m = self.map_part(alt)
                if m is not None:
                    return [] if m == DROP else [m]
            return None
        # "x and y": every part ("salt and pepper"), unless the whole phrase is one food.
        exact = norm(phrase.replace("&", " ").replace("|", " ").strip())
        if exact in self.lookup:
            c = self.lookup[exact]
            return [] if c == DROP else [c]
        out = []
        for part in re.split(r"[&|]", phrase):
            m = self.map_part(part)
            if m is None:
                return None
            if m != DROP and m not in out:
                out.append(m)
        return out
