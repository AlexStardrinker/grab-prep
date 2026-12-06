"""Generate food photos with an image AI, in one house style.

    python tools/photos/generate.py PROMPTS.json OUT_DIR

PROMPTS.json is a list of {"id", "kind": "food"|"dish", "subject"}. Needs OPENAI_API_KEY (a GitHub
secret in CI). Writes OUT_DIR/<id>.webp at 512 px plus OUT_DIR/report.json. Existing files are kept,
so a re-run only pays for what is missing.
"""
import base64
import io
import json
import os
import sys
import time
import urllib.error
import urllib.request

from PIL import Image

MODEL = os.environ.get("PHOTO_MODEL", "gpt-image-2.5-flare")
QUALITY = os.environ.get("PHOTO_QUALITY", "medium")
SIZE_PX = 512

STYLE = (
    "Realistic food photograph, shot from directly above, bright soft natural daylight, "
    "on a pale warm off-white linen tabletop, gentle soft shadows, appetizing and fresh, centred with "
    "space around it, no text, no labels, no hands, no cutlery clutter."
)
KIND = {
    "food": "Show only {subject}, raw and unprepared, as a small portion in the middle of the frame.",
    "dish": "Show {subject}, served on a plain white plate or in the pan it was cooked in.",
}


def prompt_for(item: dict) -> str:
    return f"{KIND[item['kind']].format(subject=item['subject'])} {STYLE}"


def generate(prompt: str, key: str) -> bytes:
    body = json.dumps({"model": MODEL, "prompt": prompt, "size": "1024x1024", "quality": QUALITY, "n": 1}).encode()
    req = urllib.request.Request(
        "https://api.openai.com/v1/images/generations",
        data=body,
        headers={"Authorization": f"Bearer {key}", "Content-Type": "application/json"},
    )
    for attempt in range(4):
        try:
            with urllib.request.urlopen(req, timeout=180) as r:
                data = json.load(r)
            return base64.b64decode(data["data"][0]["b64_json"])
        except urllib.error.HTTPError as e:
            detail = e.read().decode(errors="replace")[:300]
            if e.code in (429, 500, 502, 503) and attempt < 3:
                time.sleep(10 * (attempt + 1))
                continue
            raise SystemExit(f"Image service said {e.code}: {detail}")
    raise SystemExit("Image service kept failing")


def main(prompts_path: str, out_dir: str):
    key = os.environ.get("OPENAI_API_KEY")
    if not key:
        raise SystemExit("OPENAI_API_KEY is not set. Add it as a repository secret to generate photos.")
    os.makedirs(out_dir, exist_ok=True)
    items = json.load(open(prompts_path, encoding="utf-8"))
    report = []
    for item in items:
        path = os.path.join(out_dir, f"{item['id']}.webp")
        if os.path.exists(path):
            continue
        raw = generate(prompt_for(item), key)
        img = Image.open(io.BytesIO(raw)).convert("RGB").resize((SIZE_PX, SIZE_PX), Image.LANCZOS)
        img.save(path, "WEBP", quality=80, method=6)
        report.append({"id": item["id"], "bytes": os.path.getsize(path)})
        print(item["id"], os.path.getsize(path), "bytes", flush=True)
    with open(os.path.join(out_dir, "report.json"), "w") as f:
        json.dump({"model": MODEL, "quality": QUALITY, "images": report}, f, indent=1)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
