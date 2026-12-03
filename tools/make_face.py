"""Cut the protagonist's head out of the source photo into assets/sprites/face.png (oval, soft edge).
Usage: python tools/make_face.py <photo> [cx cy rx ry]   (coords in the source photo's pixels)"""
import sys
from PIL import Image, ImageDraw, ImageFilter, ImageEnhance
src = Image.open(sys.argv[1]).convert("RGB")
cx, cy, rx, ry = (map(int, sys.argv[2:6]) if len(sys.argv) >= 6 else (150, 160, 84, 124))
box = (cx - rx, cy - ry, cx + rx, cy + ry)
head = src.crop(box)
head = ImageEnhance.Brightness(head).enhance(1.45)
head = ImageEnhance.Contrast(head).enhance(1.15)
w, h = head.size
mask = Image.new("L", (w, h), 0)
ImageDraw.Draw(mask).ellipse((4, 4, w - 5, h - 5), fill=255)
mask = mask.filter(ImageFilter.GaussianBlur(3))
head.putalpha(mask)
out = head.resize((168, 248), Image.LANCZOS)
out.save("assets/sprites/face.png")
print("wrote assets/sprites/face.png", out.size)
