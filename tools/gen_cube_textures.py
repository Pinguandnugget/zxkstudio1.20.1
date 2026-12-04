"""Genera las texturas de las caras del cubo (estilo ruleta dorada brillante).

Salida en <out>/ :
  face_rainbow_<color>.png  cara con 8 sectores arcoiris (gema del color del cubo)
  face_<color>.png          cara con 8 sectores del color elegido (se superpone por sectores al "rellenar")
  glow.png                  halo blanco suave (destello de aparicion / desaparicion)
  spark.png                 estrellita de 4 puntas (brillos)
Los sectores empiezan en el angulo 0 (derecha) y avanzan 45 grados cada uno: coinciden con las
esquinas y puntos medios de la cara cuadrada para que el cubo pueda pintarlos como 8 cunas.
Uso: python3 gen_cube_textures.py <carpeta_salida> [preview.png]"""
import math, os, random, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

N, SS = 128, 4
M = N * SS
CX = CY = M / 2

COLORS = {
    'rojo': (232, 28, 44), 'naranja': (255, 140, 24), 'amarillo': (255, 218, 28), 'verde': (46, 214, 64),
    'cian': (28, 218, 236), 'azul': (44, 76, 232), 'morado': (150, 52, 224), 'rosa': (255, 62, 170),
}
RAINBOW = [(232, 28, 44), (255, 140, 24), (255, 218, 28), (46, 214, 64), (28, 218, 236), (44, 76, 232),
           (150, 52, 224), (255, 62, 170)]

def lerp(a, b, t): return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))

def rr_mask(inset, radius):
    m = Image.new('L', (M, M), 0)
    ImageDraw.Draw(m).rounded_rectangle([inset * SS, inset * SS, M - inset * SS - 1, M - inset * SS - 1],
                                        radius=radius * SS, fill=255)
    return m

def gold_gradient():
    yy, xx = np.mgrid[0:M, 0:M] / M
    t = np.clip((xx * 0.55 + yy * 0.85) / 1.4, 0, 1)
    light, mid, dark = np.array((255, 238, 140)), np.array((240, 174, 40)), np.array((190, 104, 10))
    t3 = t[..., None]
    img = np.where(t3 < 0.5, light + (mid - light) * (t3 / 0.5), mid + (dark - mid) * ((t3 - 0.5) / 0.5))
    # bandas de brillo metalico
    img += 22 * np.sin((xx + yy) * 30)[..., None] * 0.35
    return Image.fromarray(np.clip(img, 0, 255).astype('uint8'), 'RGB').convert('RGBA')

def sector_image(colors, seed, sparkle):
    """Panel interior: 8 sectores brillantes con degradado radial, separadores y destellos."""
    rnd = random.Random(seed)
    yy, xx = np.mgrid[0:M, 0:M].astype(float)
    ang = (np.degrees(np.arctan2(yy - CY, xx - CX)) + 360) % 360
    sec = (ang // 45).astype(int) % 8
    r = np.hypot(xx - CX, yy - CY) / (M * 0.62)
    out = np.zeros((M, M, 3))
    for k in range(8):
        c = np.array(colors[k], dtype=float)
        # centro mas claro, bordes mas profundos (efecto de gema)
        f = 1.18 - 0.52 * np.clip(r, 0, 1) ** 1.2
        # brillo difuso arriba-izquierda
        gloss = np.clip(1 - np.hypot(xx - M * 0.30, yy - M * 0.26) / (M * 0.55), 0, 1) ** 2 * 0.28
        layer = c * f[..., None] + 255 * gloss[..., None]
        out = np.where((sec == k)[..., None], layer, out)
    img = Image.fromarray(np.clip(out, 0, 255).astype('uint8'), 'RGB').convert('RGBA')
    d = ImageDraw.Draw(img)
    # separadores oscuros con filo de luz
    for k in range(8):
        a = math.radians(k * 45)
        ex, ey = CX + math.cos(a) * M, CY + math.sin(a) * M
        d.line([(CX, CY), (ex, ey)], fill=(60, 8, 14, 235), width=int(2.6 * SS))
        ox, oy = -math.sin(a) * 1.6 * SS, math.cos(a) * 1.6 * SS
        d.line([(CX + ox, CY + oy), (ex + ox, ey + oy)], fill=(255, 255, 255, 70), width=int(0.8 * SS))
    # arcos punteados concentricos (como el anillo de puntos de la ruleta)
    for rad in (30, 44):
        for j in range(48):
            a = math.radians(j * 7.5)
            x, y = CX + math.cos(a) * rad * SS, CY + math.sin(a) * rad * SS
            d.ellipse([x - 0.9 * SS, y - 0.9 * SS, x + 0.9 * SS, y + 0.9 * SS], fill=(255, 255, 255, 38))
    if sparkle:
        for _ in range(46):
            x, y, s = rnd.uniform(14, 114) * SS, rnd.uniform(14, 114) * SS, rnd.uniform(0.5, 1.5) * SS
            d.ellipse([x - s, y - s, x + s, y + s], fill=(255, 255, 255, rnd.randint(110, 220)))
    return img

def build_face(colors, gem, seed, sparkle):
    face = Image.new('RGBA', (M, M), (0, 0, 0, 0))
    # marco dorado biselado
    outer = rr_mask(0, 20)
    gold = gold_gradient()
    face.paste(gold, (0, 0), outer)
    d = ImageDraw.Draw(face)
    d.rounded_rectangle([0, 0, M - 1, M - 1], radius=20 * SS, outline=(120, 66, 8, 255), width=int(2.2 * SS))
    d.rounded_rectangle([2.4 * SS, 2.4 * SS, M - 2.4 * SS, M - 2.4 * SS], radius=18 * SS, outline=(255, 246, 190, 235), width=int(1.4 * SS))
    # canal oscuro entre marco y panel
    d.rounded_rectangle([11 * SS, 11 * SS, M - 11 * SS, M - 11 * SS], radius=11 * SS, fill=(66, 34, 6, 255))
    # panel de sectores
    panel_mask = rr_mask(13, 9)
    face.paste(sector_image(colors, seed, sparkle), (0, 0), panel_mask)
    d = ImageDraw.Draw(face)
    d.rounded_rectangle([13 * SS, 13 * SS, M - 13 * SS, M - 13 * SS], radius=9 * SS, outline=(40, 12, 6, 255), width=int(1.4 * SS))
    # sombra interior del panel (profundidad de cristal)
    inner = Image.new('RGBA', (M, M), (0, 0, 0, 0))
    ImageDraw.Draw(inner).rounded_rectangle([13 * SS, 13 * SS, M - 13 * SS, M - 13 * SS], radius=9 * SS, outline=(0, 0, 0, 120), width=int(5 * SS))
    face.alpha_composite(inner.filter(ImageFilter.GaussianBlur(2.2 * SS)))
    # centro: moneda dorada
    d = ImageDraw.Draw(face)
    for rad, col in ((11.5, (50, 28, 6, 255)), (10, (232, 168, 36, 255)), (7.6, (255, 226, 120, 255))):
        d.ellipse([CX - rad * SS, CY - rad * SS, CX + rad * SS, CY + rad * SS], fill=col)
    d.arc([CX - 7.6 * SS, CY - 7.6 * SS, CX + 7.6 * SS, CY + 7.6 * SS], 200, 300, fill=(255, 255, 255, 230), width=int(1.6 * SS))
    d.line([(CX - 3 * SS, CY + 4 * SS), (CX + 3 * SS, CY - 4 * SS)], fill=(190, 110, 12, 255), width=int(1.4 * SS))
    # pin dorado con gema arriba al centro (como el marcador de la ruleta)
    pin = [(CX - 10 * SS, 0), (CX + 10 * SS, 0), (CX + 11 * SS, 12 * SS), (CX, 26 * SS), (CX - 11 * SS, 12 * SS)]
    d.polygon(pin, fill=(240, 176, 40, 255), outline=(60, 30, 4, 255))
    d.line(pin + [pin[0]], fill=(60, 30, 4, 255), width=int(1.6 * SS))
    d.polygon([(CX - 8 * SS, 1.5 * SS), (CX + 8 * SS, 1.5 * SS), (CX + 8.5 * SS, 11 * SS), (CX, 21 * SS), (CX - 8.5 * SS, 11 * SS)], outline=(255, 238, 150, 255))
    g = [(CX + math.cos(math.radians(22.5 + 45 * i)) * 6.2 * SS, 9 * SS + math.sin(math.radians(22.5 + 45 * i)) * 6.2 * SS) for i in range(8)]
    d.polygon(g, fill=tuple(int(c) for c in lerp(gem, (0, 0, 0), 0.25)) + (255,), outline=(40, 20, 4, 255))
    gi = [(CX + math.cos(math.radians(22.5 + 45 * i)) * 3.8 * SS, 8.4 * SS + math.sin(math.radians(22.5 + 45 * i)) * 3.8 * SS) for i in range(8)]
    d.polygon(gi, fill=tuple(int(c) for c in lerp(gem, (255, 255, 255), 0.35)) + (255,))
    return face.resize((N, N), Image.LANCZOS)

def make_glow():
    yy, xx = np.mgrid[0:N, 0:N] / (N - 1) * 2 - 1
    r = np.hypot(xx, yy)
    a = np.clip(1 - r, 0, 1) ** 1.6
    img = np.zeros((N, N, 4), dtype='uint8')
    img[..., :3] = 255
    img[..., 3] = (a * 255).astype('uint8')
    return Image.fromarray(img, 'RGBA')

def make_spark():
    S = 64
    yy, xx = np.mgrid[0:S, 0:S] / (S - 1) * 2 - 1
    a = np.clip(1 - (np.abs(xx) ** 0.45 + np.abs(yy) ** 0.45) ** 2.2, 0, 1)
    a = np.maximum(a, np.clip(1 - np.hypot(xx, yy) * 2.6, 0, 1))
    img = np.zeros((S, S, 4), dtype='uint8'); img[..., :3] = 255; img[..., 3] = (a * 255).astype('uint8')
    return Image.fromarray(img, 'RGBA')

def tones(c):
    # sectores del mismo color con variaciones sutiles (como la ruleta roja rellena)
    rnd = random.Random(sum(c))
    return [lerp(c, (255, 255, 255) if rnd.random() < .5 else (0, 0, 0), rnd.uniform(0.0, 0.14)) for _ in range(8)]

if __name__ == '__main__':
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    prev = Image.new('RGBA', (N * 8, N * 2), (14, 12, 22, 255))
    for i, (name, c) in enumerate(COLORS.items()):
        rb = build_face(RAINBOW, c, 100 + i, False)
        solid = build_face(tones(c), c, 200 + i, True)
        rb.save(os.path.join(out, f'face_rainbow_{name}.png'))
        solid.save(os.path.join(out, f'face_{name}.png'))
        prev.alpha_composite(rb, (i * N, 0)); prev.alpha_composite(solid, (i * N, N))
    make_glow().save(os.path.join(out, 'glow.png'))
    make_spark().save(os.path.join(out, 'spark.png'))
    if len(sys.argv) > 2:
        prev.save(sys.argv[2])
