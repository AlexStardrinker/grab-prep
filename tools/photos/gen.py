"""Make the app's dish and ingredient photos on the PC's GPU (free open model, no API).

    C:\\Users\\lucas\\ai-tools\\sdxl-venv\\Scripts\\python tools/photos/gen.py foods|dishes OUT_DIR [--overrides foods.json]

Model: Stable Diffusion XL 1.0 base (OpenRAIL++, commercial use allowed) + LCM-LoRA, 5 steps, 640 px, in batches.
foods:  one file per canonical food in assets/food-names.tsv     -> OUT_DIR/<food>.png (white background, cut out later)
dishes: one file per recipe in assets/recipes.db                 -> OUT_DIR/<id>.png
Existing files are skipped, so it can be stopped and restarted. overrides = {"food": "better description"}.
"""
import hashlib, json, os, re, sqlite3, sys
import torch
from diffusers import StableDiffusionXLPipeline, LCMScheduler

ASSETS = os.path.join(os.path.dirname(__file__), "..", "..", "app", "src", "main", "assets")
DISH = ("professional food photography, the finished dish served and ready to eat, in a fitting plate, bowl or glass, "
        "close-up three-quarter view, soft natural window light, shallow depth of field, appetizing, realistic, high detail")
FOOD = ("{s}, one ingredient, studio product photo, isolated on a pure white background, centred, "
        "soft even light, soft shadow underneath, sharp focus, realistic, high detail")
NEG_DISH = ("raw ingredients, ingredients piled up, text, watermark, logo, hands, people, cartoon, illustration, drawing, blurry, "
            "packaging, orange juice, drinking glass of juice, cutlery clutter, multiple dishes")
NEG_FOOD = ("text, letters, watermark, logo, hands, people, cartoon, illustration, drawing, blurry, packaging, label, box, frame, "
            "border, table, background objects, pattern, grid, many, repeated copies, collage, multiple items")


def slug(name):
    return re.sub(r"[^\w\-]+", "_", name)


def foods_list():
    rows = [l.split("\t")[0] for l in open(os.path.join(ASSETS, "food-names.tsv"), encoding="utf-8")][1:]
    return [r.strip() for r in rows if r.strip()]


def jobs(kind, over):
    if kind == "foods":
        return [(f, FOOD.format(s=over.get(f, f)), NEG_FOOD) for f in foods_list()]
    db = sqlite3.connect(os.path.join(ASSETS, "recipes.db"))
    out = []
    for i, title, foods in db.execute("select id,title,foods from recipe order by id"):
        main = ", ".join(x.rstrip("?") for x in foods.split("|")[:5] if x.rstrip("?") not in ("salt", "pepper", "water", "oil"))
        out.append((str(i), f"{title}, made with {main}. {DISH}", NEG_DISH))
    return out


def main(kind, out, over_path=None, batch=4):
    over = json.load(open(over_path, encoding="utf-8")) if over_path else {}
    os.makedirs(out, exist_ok=True)
    todo = [j for j in jobs(kind, over) if not os.path.exists(os.path.join(out, slug(j[0]) + ".png"))]
    print(len(todo), "to make", flush=True)
    pipe = StableDiffusionXLPipeline.from_pretrained("stabilityai/stable-diffusion-xl-base-1.0", torch_dtype=torch.float16, variant="fp16", use_safetensors=True)
    pipe.load_lora_weights("latent-consistency/lcm-lora-sdxl")
    pipe.scheduler = LCMScheduler.from_config(pipe.scheduler.config)
    pipe.enable_model_cpu_offload(); pipe.vae.enable_tiling(); pipe.set_progress_bar_config(disable=True)
    for k in range(0, len(todo), batch):
        chunk = todo[k:k + batch]
        gens = [torch.Generator("cpu").manual_seed(int(hashlib.md5((c[0] + os.environ.get("SEED_SALT", "")).encode()).hexdigest()[:8], 16)) for c in chunk]
        imgs = pipe([c[1] for c in chunk], negative_prompt=[c[2] for c in chunk], num_inference_steps=5, guidance_scale=1.5,
                    width=640, height=640, generator=gens).images
        for c, im in zip(chunk, imgs):
            im.resize((512, 512)).save(os.path.join(out, slug(c[0]) + ".png"))
        print(k + len(chunk), "/", len(todo), flush=True)


if __name__ == "__main__":
    a = sys.argv[1:]
    main(a[0], a[1], a[a.index("--overrides") + 1] if "--overrides" in a else None)
