"""Render a sample sheet (SVG -> PNG) of named drawings for review."""
import sys, subprocess
from geom import to_svg
from style import ground


def sheet(entries, path, cols=10, cell=120, label=True):
    rows = (len(entries) + cols - 1) // cols
    h = rows * (cell + (22 if label else 0))
    parts = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{cols*cell}" height="{h}" viewBox="0 0 {cols*cell} {h}">',
             f'<rect width="100%" height="100%" fill="#FFFFFF"/>']
    for i, (name, items) in enumerate(entries):
        x, y = (i % cols) * cell, (i // cols) * (cell + (22 if label else 0))
        parts.append(to_svg(items, 48, x + cell * 0.1, y + cell * 0.05, cell * 0.8 / 48))
        if label:
            parts.append(f'<text x="{x + cell/2}" y="{y + cell + 12}" font-family="sans-serif" font-size="12" text-anchor="middle" fill="#2A1D2E">{name}</text>')
    parts.append("</svg>")
    open(path, "w").write("".join(parts))
    return path


def png(svg_path, png_path, scale=1):
    js = f"""
const {{chromium}} = require('playwright');
(async () => {{
  const b = await chromium.launch();
  const p = await b.newPage({{deviceScaleFactor: {scale}}});
  const fs = require('fs');
  await p.setContent('<html><body style="margin:0">' + fs.readFileSync('{svg_path}', 'utf8') + '</body></html>');
  const s = await p.evaluate(() => {{ const e = document.querySelector('svg'); return [e.width.baseVal.value, e.height.baseVal.value]; }});
  await p.setViewportSize({{width: Math.ceil(s[0]), height: Math.ceil(s[1])}});
  await p.screenshot({{path: '{png_path}', timeout: 120000}});
  await b.close();
}})();"""
    open("/tmp/shot.js", "w").write(js)
    subprocess.run(["node", "/tmp/shot.js"], check=True, cwd="/tmp")
