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
import concurrent.futures
import json
import sys
import threading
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
    "de": "Use metric units and the German abbreviations EL (tablespoon) and TL (teaspoon). Write steps in the infinitive recipe style, never with \"Sie\" (e.g. \"Die Butter schmelzen.\", \"Den Ofen auf 175 °C vorheizen.\"). Use °C for temperatures.",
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
    if host.rstrip("/").endswith("/v1"):  # OpenAI-compatible server (Magnitude)
        body = json.dumps({
            "model": model, "temperature": 0.2, "stream": False,
            "chat_template_kwargs": {"enable_thinking": False},
            "messages": [{"role": "user", "content": prompt}],
        }).encode()
        req = urllib.request.Request(f"{host.rstrip('/')}/chat/completions", body,
                                     {"Content-Type": "application/json"})
        with urllib.request.urlopen(req, timeout=1800) as r:
            text = json.loads(r.read())["choices"][0]["message"]["content"]
        return text.split("</think>")[-1]
    body = json.dumps({
        "model": model, "stream": False, "think": False,
        "messages": [{"role": "user", "content": prompt}],
        "options": {"temperature": 0.2, "num_ctx": 4096},
    }).encode()
    req = urllib.request.Request(f"{host}/api/chat", body, {"Content-Type": "application/json"})
    with urllib.request.urlopen(req, timeout=900) as r:
        return json.loads(r.read())["message"]["content"]


def clean(raw: str, rid: int | None = None) -> str:
    if rid is not None:  # drop any reasoning text before the block
        at = raw.find(f"# {rid}\n")
        if at > 0:
            raw = raw[at:]
    lines = [l.rstrip() for l in raw.strip().splitlines() if not l.strip().startswith("```")]
    return "\n".join(l for l in lines if l.strip())


def repair(rid: int, text: str, en_ing: list[str], en_steps: list[str]) -> str:
    """The model sometimes uses the wrong bullet ("- " for steps). If the line count is right, rebuild the
    prefixes from the English structure."""
    lines = [l for l in text.splitlines() if l.strip()]
    body = lines[2:]
    if len(lines) < 2 or not lines[0].startswith("# ") or len(body) != len(en_ing) + len(en_steps):
        return text
    strip = lambda l: l[3:] if l.startswith("## ") else l[2:] if l[:2] in ("- ", "> ") else l
    out = lines[:2]
    for l, e in zip(body[: len(en_ing)], en_ing):
        out.append("## " + strip(l).strip() if e.startswith("## ") else "- " + strip(l).strip())
    out += ["> " + strip(l).strip() for l in body[len(en_ing):]]
    return "\n".join(out)


def valid(rid: int, text: str, en_ing: list[str], en_steps: list[str]) -> bool:
    tmp = Path(f"_check-{rid}.tmp")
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
    ap.add_argument("--model", default="hf:unsloth/Qwen3.6-35B-A3B-GGUF/Qwen3.6-35B-A3B-UD-IQ4_XS.gguf")
    ap.add_argument("--host", default="http://127.0.0.1:10100/inference/v1")
    ap.add_argument("--limit", type=int, default=0)
    ap.add_argument("--out", default=str(texts.HERE))
    ap.add_argument("--retries", type=int, default=3)
    ap.add_argument("--workers", type=int, default=1, help="recipes translated at the same time")
    ap.add_argument("--max", type=int, default=0, help="stop after this many recipes (exit code 10 = more remain)")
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
    if a.max:  # chunked run: leave recipes that already failed for a later manual pass
        ff = Path(a.out) / f"failed-{a.lang}.txt"
        bad = set(ff.read_text().split()) if ff.exists() else set()
        todo = [r for r in todo if str(r) not in bad]
    more = bool(a.max and len(todo) > a.max)
    if a.max:
        todo = todo[: a.max]
    print(f"{len(todo)} recipes to translate into {NAMES[a.lang]} with {a.model}", flush=True)
    import time
    started = time.time()
    failed = Path(a.out) / f"failed-{a.lang}.txt"
    ok = 0
    streak = 0
    lock = threading.Lock()

    def translate(rid: int):
        title, ing, steps = en[rid]
        m_ing, m_steps = metric.recipe(ing, steps)
        src = texts.block(rid, title, m_ing, m_steps)
        prompt = PROMPT.format(name=NAMES[a.lang], hint=HINTS[a.lang], recipe=src)
        for _ in range(a.retries):
            try:
                out = repair(rid, clean(ask(a.model, prompt, a.host), rid), m_ing, m_steps)
            except Exception as e:  # server hiccup: try again
                print(f"{rid}: {e}", flush=True)
                continue
            if valid(rid, out, m_ing, m_steps):
                return rid, out
            print(f"{rid}: invalid output, retrying", flush=True)
            (Path(a.out) / f"invalid-{a.lang}-{rid}.txt").write_text(out, encoding="utf-8")
        return rid, None

    stop = threading.Event()

    def work(rid: int):
        nonlocal ok, streak
        if stop.is_set():
            return
        rid, result = translate(rid)
        with lock:
            if result is None:
                with failed.open("a", encoding="utf-8") as f:
                    f.write(f"{rid}\n")
                print(f"{rid}: FAILED", flush=True)
                streak += 1
                if streak >= 6:  # the server is probably down: stop so the launcher can restart it
                    print("too many failures in a row, stopping", flush=True)
                    stop.set()
                return
            streak = 0
            start = (rid - 1) // 20 * 20 + 1
            with (lang_dir / f"{start:05d}.txt").open("a", encoding="utf-8", newline="\n") as f:
                f.write(result + "\n\n")
            ok += 1
            print(f"{rid}: ok ({ok}/{len(todo)}) {(time.time() - started) / ok:.0f}s each", flush=True)

    with concurrent.futures.ThreadPoolExecutor(max_workers=a.workers) as pool:
        list(pool.map(work, todo))
    if stop.is_set():
        return 1
    return 10 if more else 0


if __name__ == "__main__":
    sys.exit(main())
