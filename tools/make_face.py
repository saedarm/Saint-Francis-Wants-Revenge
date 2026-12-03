"""Cut the protagonist's head out of the source photo into assets/sprites/face.png (oval, soft edge).
Usage: python tools/make_face.py <photo> [cx cy rx ry [brightness [out.png]]]   (coords in the source photo's pixels)
  Hero:  python tools/make_face.py hero.png 148 170 72 116
  Moat:  python tools/make_face.py moat.png 228 205 104 162 1.0 assets/sprites/moat.png"""
import sys
from PIL import Image, ImageDraw, ImageFilter, ImageEnhance
src = Image.open(sys.argv[1]).convert("RGB")
cx, cy, rx, ry = (map(int, sys.argv[2:6]) if len(sys.argv) >= 6 else (150, 160, 84, 124))
bright = float(sys.argv[6]) if len(sys.argv) >= 7 else 1.45
out_path = sys.argv[7] if len(sys.argv) >= 8 else "assets/sprites/face.png"
box = (cx - rx, cy - ry, cx + rx, cy + ry)
head = src.crop(box)
head = ImageEnhance.Brightness(head).enhance(bright)
head = ImageEnhance.Contrast(head).enhance(1.15)
w, h = head.size
mask = Image.new("L", (w, h), 0)
ImageDraw.Draw(mask).ellipse((4, 4, w - 5, h - 5), fill=255)
mask = mask.filter(ImageFilter.GaussianBlur(3))
head.putalpha(mask)
out = head.resize((168, 248), Image.LANCZOS)
out.save(out_path)
print("wrote", out_path, out.size)
