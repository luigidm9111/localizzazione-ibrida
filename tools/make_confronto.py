"""Affianca figure della tesi e screenshot dell'app -> docs/confronto/*.png (richiede Pillow)."""
import os
from PIL import Image, ImageDraw
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PAIRS = [("menu", "menu", "Menu"), ("outdoor-gps", "outdoor", "Outdoor"), ("indoor-tag5", "indoor", "Indoor")]
os.makedirs(f"{R}/docs/confronto", exist_ok=True)
H = 800
for fig, shot, title in PAIRS:
    a = Image.open(f"{R}/docs/figure-tesi/{fig}.png").convert("RGB")
    b = Image.open(f"{R}/docs/screenshots/{shot}.png").convert("RGB")
    a = a.resize((int(a.width * H / a.height), H)); b = b.resize((int(b.width * H / b.height), H))
    s = Image.new("RGB", (a.width + b.width + 30, H + 40), "white")
    s.paste(a, (0, 40)); s.paste(b, (a.width + 30, 40))
    d = ImageDraw.Draw(s)
    d.text((10, 12), f"{title} - tesi", fill="black"); d.text((a.width + 40, 12), f"{title} - app", fill="black")
    s.save(f"{R}/docs/confronto/{shot}.png")
