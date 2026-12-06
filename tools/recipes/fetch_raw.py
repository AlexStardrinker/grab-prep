"""Download the raw recipe sources from Hugging Face into raw/ (run on GitHub Actions).

Sources:
- common-pile/foodista_filtered (CC BY 3.0, Foodista community recipes)
- gossminn/wikibooks-cookbook (CC BY-SA 4.0, Wikibooks Cookbook), JSON only, no HTML
"""
import os
import sys
from huggingface_hub import list_repo_files, hf_hub_download

out = sys.argv[1] if len(sys.argv) > 1 else "raw"
os.makedirs(out, exist_ok=True)

for repo, keep in [
    ("common-pile/foodista_filtered", lambda f: not f.endswith(".md") and not f.startswith(".")),
    ("gossminn/wikibooks-cookbook", lambda f: f.endswith(".json") or f.endswith(".jsonl")),
]:
    files = list_repo_files(repo, repo_type="dataset")
    print(repo, "files:", files)
    for f in files:
        if keep(f):
            p = hf_hub_download(repo, f, repo_type="dataset", local_dir=os.path.join(out, repo.split("/")[1]))
            print("  got", p, os.path.getsize(p))
