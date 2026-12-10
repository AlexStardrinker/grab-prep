"""Pack the generated photos into the two files the app reads (assets/photos.pack + photos.idx).

    C:\\Users\\lucas\\ai-tools\\sdxl-venv\\Scripts\\python tools/photos/pack.py FOODS_DIR DISHES_DIR [--dish-size 256] [--dish-quality 50]

FOODS_DIR / DISHES_DIR hold the 512 px PNGs made by gen.py. Ingredients are cut out of their white background
(rembg, u2netp), cleaned of shadow and specks, with no outline; dishes are
resized as they are. Keys: "f:<food>" and "d:<recipe title>" (lower case). Recipes without a PNG are skipped
and show their drawn picture. Cut-outs are cached next to the PNGs as <name>.cut.png.
"""
import io, os, re, sqlite3, sys
import numpy as np
from PIL import Image, ImageFilter

ASSETS = os.path.join(os.path.dirname(__file__), "..", "..", "app", "src", "main", "assets")
OUTLINE = (150, 130, 115)


def slug(name):
    return re.sub(r"[^\w\-]+", "_", name)


def cut(png, cache):
    if os.path.exists(cache):
        return Image.open(cache).convert("RGBA")
    from rembg import remove, new_session
    src = Image.open(png).convert("RGB")
    cut.session = cut.session or new_session("u2netp")
    im = remove(src, session=cut.session)
    if np.asarray(im.getchannel("A")).mean() < 0.06 * 255:
        im = by_distance(src)  # rembg takes pale foods (flour, white beans...) for background: cut by distance from white instead
    im.save(cache)
    return im


def by_distance(src):
    a = np.asarray(src).astype(float)
    bg = np.median(np.concatenate([a[:6].reshape(-1, 3), a[-6:].reshape(-1, 3), a[:, :6].reshape(-1, 3), a[:, -6:].reshape(-1, 3)]), axis=0)
    d = np.sqrt(((a - bg) ** 2).sum(axis=2))
    alpha = np.clip((d - 14) / 40, 0, 1)
    out = src.convert("RGBA")
    out.putalpha(Image.fromarray((alpha * 255).astype("uint8")))
    return out


cut.session = None


def clean(im):
    """Drop the soft shadow and stray specks the cut-out leaves behind: faint alpha goes, small loose pieces go."""
    from scipy import ndimage
    a = np.asarray(im.getchannel("A")).astype(float) / 255
    solid = a > 0.4
    labels, n = ndimage.label(solid)
    if n:
        sizes = ndimage.sum(solid, labels, range(1, n + 1))
        keep = np.isin(labels, [i + 1 for i, s in enumerate(sizes) if s >= 0.06 * sizes.max()])
        keep = ndimage.binary_dilation(keep, iterations=3)
        a = a * keep
    a = np.clip((a - 0.35) / 0.4, 0, 1)
    out = im.copy()
    out.putalpha(Image.fromarray((a * 255).astype("uint8")))
    return out


def fit(im, size=192, fill=0.9):
    im = clean(im)
    """Crop to the food and scale it to fill the square, so a small cheese and a big loaf look the same size."""
    box = im.getchannel("A").point(lambda v: 255 if v > 40 else 0).getbbox()
    if box:
        im = im.crop(box)
    k = size * fill / max(im.size)
    im = im.resize((max(1, round(im.width * k)), max(1, round(im.height * k))), Image.LANCZOS)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(im, ((size - im.width) // 2, (size - im.height) // 2), im)
    return out


def with_outline(im):
    a = im.getchannel("A")
    ring = a.filter(ImageFilter.MaxFilter(5)).point(lambda v: min(255, v * 2 // 3))
    base = Image.new("RGBA", im.size, OUTLINE + (0,))
    base.putalpha(ring)
    base.alpha_composite(im)
    return base


def webp(im, quality):
    b = io.BytesIO()
    im.save(b, "WEBP", quality=quality, method=6)
    return b.getvalue()


def main(foods_dir, dishes_dir, dish_size=256, dish_quality=50):
    pack, idx = bytearray(), []
    names = [l.split("\t")[0].strip() for l in open(os.path.join(ASSETS, "food-names.tsv"), encoding="utf-8")][1:]
    nfood = 0
    for f in names:
        png = os.path.join(foods_dir, slug(f) + ".png")
        if not os.path.exists(png):
            continue
        im = fit(cut(png, png[:-4] + ".cut.png"))
        data = webp(im, 80)
        idx.append(f"f:{f.lower()}\t{len(pack)}\t{len(data)}")
        pack += data
        nfood += 1
    db = sqlite3.connect(os.path.join(ASSETS, "recipes.db"))
    ndish = 0
    for i, title in db.execute("select id,title from recipe order by id"):
        png = os.path.join(dishes_dir, f"{i}.png")
        key = "d:" + title.strip().lower()
        if not os.path.exists(png) or "\t" in key or "\n" in key:
            continue
        data = webp(Image.open(png).convert("RGB").resize((dish_size, dish_size), Image.LANCZOS), dish_quality)
        idx.append(f"{key}\t{len(pack)}\t{len(data)}")
        pack += data
        ndish += 1
    with open(os.path.join(ASSETS, "photos.pack"), "wb") as fh:
        fh.write(pack)
    with open(os.path.join(ASSETS, "photos.idx"), "w", encoding="utf-8", newline="\n") as fh:
        fh.write("\n".join(idx) + "\n")
    print(f"{nfood} foods, {ndish} dishes, pack {len(pack) / 1e6:.1f} MB")


if __name__ == "__main__":
    a = sys.argv[1:]
    opt = lambda k, d: type(d)(a[a.index(k) + 1]) if k in a else d
    main(a[0], a[1], opt("--dish-size", 256), opt("--dish-quality", 50))
