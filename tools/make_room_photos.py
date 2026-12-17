#!/usr/bin/env python3
"""Genera app/src/main/res/drawable-nodpi/foto_tag1..7.jpg e indoor2.jpg.

Input: lo screenshot della Figura 15 della tesi (schermata Indoor 480x800). Si ritaglia la foto
della sala, si rimuove con inpainting la freccia verde originale (tag 5) e si disegna la freccia
nella posizione di ciascun tag. Solo il tag 5 ha la posizione indicata nella tesi; per gli altri la posizione è indicativa
(la tesi non include le sette foto).
Uso: python3 tools/make_room_photos.py fig15.png app/src/main/res/drawable-nodpi
"""
import sys, os
import numpy as np, cv2
from PIL import Image, ImageDraw, ImageFilter

src, out = sys.argv[1], sys.argv[2]
im = cv2.imread(src)
photo = im[152:790, 0:480].copy()           # 480x638
hsv = cv2.cvtColor(photo, cv2.COLOR_BGR2HSV)
mask = cv2.inRange(hsv, (35, 90, 90), (85, 255, 255))
mask[:150, :] = 0; mask[330:, :] = 0; mask[:, 130:] = 0   # solo la freccia a sinistra
mask = cv2.dilate(mask, np.ones((9, 9), np.uint8), iterations=2)
clean = cv2.inpaint(photo, mask, 5, cv2.INPAINT_TELEA)
base = Image.fromarray(cv2.cvtColor(clean, cv2.COLOR_BGR2RGB))
os.makedirs(out, exist_ok=True)
base.save(os.path.join(out, 'indoor2.jpg'), quality=88)

def arrow(img, tip):
    S = 4
    w, h = 58 * S, 104 * S
    a = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(a)
    sh = 0.38 * w
    cx = w / 2
    head_y = 0.52 * h
    pts = [(cx - sh / 2, 4), (cx + sh / 2, 4), (cx + sh / 2, head_y), (w - 4, head_y), (cx, h - 4), (4, head_y), (cx - sh / 2, head_y)]
    d.polygon(pts, fill=(96, 200, 20, 255), outline=(40, 110, 10, 255))
    d.line(pts + [pts[0]], fill=(40, 110, 10, 255), width=3 * S)
    hl = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    ImageDraw.Draw(hl).polygon([(cx - sh / 2 + 6 * S, 10 * S), (cx - 2 * S, 10 * S), (cx - 2 * S, head_y), (cx - sh / 2 + 6 * S, head_y)], fill=(190, 250, 90, 150))
    a = Image.alpha_composite(a, hl).resize((w // S, h // S), Image.LANCZOS)
    shadow = Image.new('RGBA', a.size, (0, 0, 0, 0))
    shadow.putalpha(a.split()[3].point(lambda v: v * 0.45))
    shadow = shadow.filter(ImageFilter.GaussianBlur(3))
    x, y = int(tip[0] - a.width / 2), int(tip[1] - a.height)
    img.paste(shadow, (x + 4, y + 4), shadow)
    img.paste(a, (x, y), a)

TIPS = {1: (240, 262), 2: (392, 350), 3: (446, 566), 4: (428, 450), 5: (72, 300), 6: (62, 432), 7: (60, 596)}
for n, tip in TIPS.items():
    im2 = base.copy().convert('RGBA')
    arrow(im2, tip)
    im2.convert('RGB').save(os.path.join(out, 'foto_tag%d.jpg' % n), quality=88)
print('ok', sorted(os.listdir(out)))
