#!/usr/bin/env python3
"""Genera el icono del perro para los rangos (blanco/gris: Minecraft lo tine con el color del rango).

uso: gen_dog_icon.py <perro.png> <salida.png> [vista_previa.png]   (requiere Pillow)
"""
import sys

from PIL import Image, ImageDraw

src = Image.open(sys.argv[1]).convert("RGB")
# fondo blanco -> transparente, rellenando desde las esquinas (el contorno oscuro protege el cuerpo)
KEY = (255, 0, 255)
work = src.copy()
for xy in [(0, 0), (work.width - 1, 0), (0, work.height - 1), (work.width - 1, work.height - 1)]:
    ImageDraw.floodfill(work, xy, KEY, thresh=45)
mask = Image.new("L", src.size, 0)
mask.putdata([0 if p == KEY else 255 for p in work.getdata()])
# la marca de agua de abajo a la derecha no es parte del perro
ImageDraw.Draw(mask).rectangle([src.width * 0.7, src.height * 0.88, src.width, src.height], fill=0)

body = src.getpixel((src.width * 2 // 5, src.height // 2))
top = sum(body) / 3
gray = src.convert("L").point(lambda v: min(255, int(v * 255 / top)))
dog = Image.merge("RGBA", (gray, gray, gray, mask)).crop(mask.getbbox())
side = max(dog.size)
square = Image.new("RGBA", (side, side))
square.paste(dog, ((side - dog.width) // 2, (side - dog.height) // 2))
icon = square.resize((32, 32), Image.LANCZOS)
icon.putalpha(icon.getchannel("A").point(lambda a: 255 if a >= 110 else 0))
icon.save(sys.argv[2])

if len(sys.argv) > 3:
    sheet = Image.new("RGBA", (4 * 272, 272), (40, 40, 40, 255))
    for i, c in enumerate([(0xFF, 0x1A, 0x1A), (0xA8, 0xE0, 0x63), (0x55, 0xFF, 0xFF), (0xFF, 0x55, 0xFF)]):
        r, g, b, a = icon.split()
        t = Image.merge("RGBA", [ch.point(lambda v, k=k: v * k // 255) for ch, k in zip((r, g, b), c)] + [a])
        sheet.alpha_composite(t.resize((256, 256), Image.NEAREST), (i * 272 + 8, 8))
    sheet.save(sys.argv[3])
