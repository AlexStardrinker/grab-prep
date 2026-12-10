"""Translate recipes with a local Ollama model into the block format used by <lang>/NNNNN.txt.

    python tools/recipes/translations/local_translate.py de --model MODEL            # all missing recipes
    python tools/recipes/translations/local_translate.py de --model MODEL --limit 10 --out SAMPLE_DIR

The English source is the metric/Celsius version (metric.py), so amounts and temperatures come out right.
Each recipe is checked (same ingredient lines/headings, same number of steps) and retried; recipes that
keep failing are listed in <out>/failed-<lang>.txt and skipped. Safe to stop and restart: finished ids are
skipped. Uses the GPU through Ollama, so don't run it while another GPU job is running.
"""
from __future__ import annotations

import argparse
import json
import sys
import urllib.request
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import metric  # noqa: E402
import texts  # noqa: E402

NAMES = {
    "de": "German", "pt": "Brazilian Portuguese", "es": "Spanish",
    "fr": "French", "it": "Italian", "ja": "Japanese",
}
HINTS = {
    "de": "Use metric units and the German abbreviations EL (tablespoon) and TL (teaspoon). Use the formal recipe style (Infinitiv: \"Die Butter schmelzen.\").",
    "pt": "Use metric units: xícara -> g/ml, colher de sopa, colher de chá. Use the instructional imperative style.",
    "es": "Use metric units: cucharada, cucharadita. Use the imperative style common in recipes.",
    "fr": "Use metric units: c. à soupe, c. à café. Use the imperative or infinitive recipe style.",
    "it": "Use metric units: cucchiaio, cucchiaino. Use the imperative recipe style.",
    "ja": "Use metric units: 大さじ, 小さじ, g, ml, ℃. Use polite です・ます style for steps, and keep ingredient lines short.",
}

PROMPT = """You are a professional cookbook translator. Translate the recipe below from English into {name}.

Rules:
- Output EXACTLY the same block format: first line "# <id>", second line the translated title, then every line starting with "- ", "## " or "> " in the same order.
- Keep exactly the same number of ingredient lines, group headings ("## ") and steps ("> ") as the input. Never merge, split, add or drop lines.
- Keep every number, quantity, unit and temperature unchanged (they are already metric/Celsius). Do not convert anything.
- Translate naturally, as a native cookbook would phrase it; do not translate word for word. Brand names stay.
- {hint}
- Output only the translated block, no comments, no code fences.

{recipe}"""


def ask(model: str, prompt: str, host: str) -> str:
    body = json.dumps({
        "model": model, "stream": False, "think": False,
        "messages": [{"role": "user", "content": prompt}],
        "options": {"temperature": 0.2, "num_ctx": 4096},
    }).encode()
    req = urllib.request.Request(f"{host}/api/chat", body, {"Content-Type": "application/json"})
    with urllib.request.urlopen(req, timeout=900) as r:
        return json.loads(r.read())["message"]["content"]


def clean(raw: str) -> str:
    lines = [l.rstrip() for l in raw.strip().splitlines() if not l.strip().startswith("```")]
    return "\n".join(l for l in lines if l.strip())


def valid(rid: int, text: str, en_ing: list[str], en_steps: list[str]) -> bool:
    tmp = Path(text_file := "_check.tmp")
    try:
        tmp.write_text(text, encoding="utf-8")
        got = texts.parse_blocks(tmp)
    except Exception:
        return False
    finally:
        tmp.unlink(missing_ok=True)
    if list(got) != [rid]:
        return False
    title, ing, steps = got[rid]
    return ([l.startswith("## ") for l in ing] == [l.startswith("## ") for l in en_ing]
            and len(steps) == len(en_steps))


def done_ids(lang_dir: Path) -> set[int]:
    ids: set[int] = set()
    for p in lang_dir.glob("*.txt"):
        ids |= set(texts.parse_blocks(p))
    return ids


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("lang", choices=NAMES)
    ap.add_argument("--model", required=True)
    ap.add_argument("--host", default="http://localhost:11434")
    ap.add_argument("--limit", type=int, default=0)
    ap.add_argument("--out", default=str(texts.HERE))
    ap.add_argument("--retries", type=int, default=3)
    a = ap.parse_args()
    sys.stdout.reconfigure(encoding="utf-8")

    lang_dir = Path(a.out) / a.lang
    lang_dir.mkdir(parents=True, exist_ok=True)
    en = texts.english()
    skip = done_ids(lang_dir) | ({*()} if Path(a.out) != texts.HERE else set())
    todo = [r for r in sorted(en) if r not in skip]
    if a.limit:
        step = max(1, len(todo) // a.limit)  # spread the sample over the whole id range
        todo = todo[::step][: a.limit]
    print(f"{len(todo)} recipes to translate into {NAMES[a.lang]} with {a.model}", flush=True)
    failed = Path(a.out) / f"failed-{a.lang}.txt"
    ok = 0
    for rid in todo:
        title, ing, steps = en[rid]
        m_ing, m_steps = metric.recipe(ing, steps)
        src = texts.block(rid, title, m_ing, m_steps)
        prompt = PROMPT.format(name=NAMES[a.lang], hint=HINTS[a.lang], recipe=src)
        result = None
        for _ in range(a.retries):
            try:
                out = clean(ask(a.model, prompt, a.host))
            except Exception as e:  # server hiccup: try again
                print(f"{rid}: {e}", flush=True)
                continue
            if valid(rid, out, m_ing, m_steps):
                result = out
                break
        if result is None:
            with failed.open("a", encoding="utf-8") as f:
                f.write(f"{rid}\n")
            print(f"{rid}: FAILED", flush=True)
            continue
        start = (rid - 1) // 20 * 20 + 1
        with (lang_dir / f"{start:05d}.txt").open("a", encoding="utf-8", newline="\n") as f:
            f.write(result + "\n\n")
        ok += 1
        print(f"{rid}: ok ({ok}/{len(todo)})", flush=True)
    return 0


if __name__ == "__main__":
    sys.exit(main())
