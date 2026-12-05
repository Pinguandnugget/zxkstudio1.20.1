"""Texturas de la animacion nueva de la tirada (cubo de caras lisas -> cubo zombie).

Salida en <out>/ :
  face_<color>.png      cara lisa y brillante con marco dorado (una por color)
  zombie_<v>_0.png      venas verdes + (v=f) agujero en estrella, sobre transparente
  zombie_<v>_1..3.png   parches de pixeles verdes que van cubriendo la cara (1=lima, 2=mixto, 3=cubo zombie completo)
                        v = f (frente), s (laterales), t (arriba/abajo)
  pin.png               pin dorado (sin gema)         gem.png   gema blanca que se tiñe del color de la cara
  ring.png              aro luminoso                  rays.png  rayos de luz radiales
Uso: python3 gen_roll_textures.py <carpeta_salida> [preview.png]"""
import math, os, random, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

N, SS = 128, 4
M = N * SS

COLORS = {
    'rojo': (232, 30, 46), 'naranja': (255, 140, 24), 'amarillo': (255, 222, 28), 'verde': (46, 222, 62),
    'cian': (28, 222, 238), 'azul': (46, 80, 236), 'morado': (156, 50, 228), 'rosa': (255, 62, 172),
}


def mix(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def gold_gradient(size):
    yy, xx = np.mgrid[0:size, 0:size] / size
    t = np.clip((xx * 0.5 + yy * 0.9) / 1.4, 0, 1)[..., None]
    light, mid, dark = np.array((255, 236, 130)), np.array((244, 178, 40)), np.array((196, 112, 12))
    img = np.where(t < 0.5, light + (mid - light) * (t / 0.5), mid + (dark - mid) * ((t - 0.5) / 0.5))
    return Image.fromarray(np.clip(img, 0, 255).astype('uint8'), 'RGB').convert('RGBA')


def rr(inset, radius, size=M):
    m = Image.new('L', (size, size), 0)
    ImageDraw.Draw(m).rounded_rectangle([inset, inset, size - inset - 1, size - inset - 1], radius=radius, fill=255)
    return m


def face(color):
    frame = gold_gradient(M)
    frame.putalpha(rr(1 * SS, 18 * SS))
    # linea oscura entre marco y panel
    edge = Image.new('RGBA', (M, M), (0, 0, 0, 0))
    ImageDraw.Draw(edge).rounded_rectangle([7 * SS, 7 * SS, M - 7 * SS - 1, M - 7 * SS - 1], radius=13 * SS,
                                           outline=(150, 86, 8, 255), width=2 * SS)
    yy, xx = np.mgrid[0:M, 0:M] / M
    dx, dy = xx - 0.5, yy - 0.5
    r = np.clip(np.hypot(dx, dy) / 0.62, 0, 1) ** 1.25
    centre, border = np.array(mix(color, (255, 255, 255), 0.50)), np.array(mix(color, (0, 0, 0), 0.12))
    px = centre[None, None, :] * (1 - r[..., None]) + border[None, None, :] * r[..., None]
    px = px * (1 - 0.14 * ((xx + yy) / 2))[..., None]                               # sombra abajo-derecha
    gloss = np.clip(1 - np.hypot(xx - 0.30, yy - 0.26) / 0.45, 0, 1) ** 2 * 0.32     # brillo arriba-izquierda
    px = px + 255 * gloss[..., None]
    panel = Image.fromarray(np.clip(px, 0, 255).astype('uint8'), 'RGB').convert('RGBA')
    panel.putalpha(rr(8 * SS, 12 * SS))
    rim = Image.new('RGBA', (M, M), (0, 0, 0, 0))                                      # borde interior claro
    ImageDraw.Draw(rim).rounded_rectangle([10 * SS, 10 * SS, M - 10 * SS - 1, M - 10 * SS - 1], radius=10 * SS,
                                          outline=tuple(int(v) for v in mix(color, (255, 255, 255), 0.7)) + (150,),
                                          width=2 * SS)
    out = Image.alpha_composite(Image.alpha_composite(Image.alpha_composite(Image.new('RGBA', (M, M), (0, 0, 0, 0)), frame), edge), panel)
    out = Image.alpha_composite(out, rim)
    return out.resize((N, N), Image.LANCZOS)


# ---------------------------------------------------------------- zombie
DARK = [(34, 118, 36), (42, 140, 42), (28, 100, 30), (48, 152, 46)]
SPECK = [(150, 26, 30), (122, 20, 26)]
LIME = [(168, 240, 70), (204, 255, 112)]


def cell_order(v, cells):
    """Umbral 0..1 de cada celda (misma semilla para todas las etapas): crece desde el centro con ruido."""
    rnd = random.Random(1000 + ord(v))
    keys = {}
    for j in range(cells):
        for i in range(cells):
            d = math.hypot(i - (cells - 1) / 2, j - (cells - 1) / 2) / (cells * 0.75)
            keys[(i, j)] = d * 0.8 + rnd.random() * 0.6
    order = sorted(keys, key=keys.get)
    return {c: k / (len(order) - 1) for k, c in enumerate(order)}


def zombie_stage(v, stage):
    cells, cs = 16, 8
    img = Image.new('RGBA', (N, N), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    u = cell_order(v, cells)
    rnd = random.Random(2000 + ord(v) * 7 + stage)
    cov = {1: 0.38, 2: 0.76, 3: 1.01}[stage]
    for (i, j), th in u.items():
        inner = 1 <= i <= cells - 2 and 1 <= j <= cells - 2
        if stage < 3 and not inner:
            continue
        if th > cov:
            continue
        if stage == 3:
            col = rnd.choice(SPECK) if rnd.random() < 0.05 else rnd.choice(DARK)
        else:
            col = rnd.choice(LIME) if th > cov - 0.22 else (rnd.choice(SPECK) if rnd.random() < 0.04 else rnd.choice(DARK))
        d.rectangle([i * cs, j * cs, i * cs + cs - 1, j * cs + cs - 1], fill=col + (255,))
    if stage == 3:                                                  # marco dorado fino
        d.rectangle([0, 0, N - 1, N - 1], outline=(236, 172, 38, 255), width=2)
        d.rectangle([2, 2, N - 3, N - 3], outline=(150, 98, 10, 255), width=1)
    return img


def walk(rnd, x, y, ang, length, step=5.0, jitter=0.4, bounds=(7, 121)):
    pts = [(x, y)]
    walked = 0
    while walked < length:
        ang += (rnd.random() - 0.5) * 2 * jitter
        x += math.cos(ang) * step
        y += math.sin(ang) * step
        if not (bounds[0] < x < bounds[1] and bounds[0] < y < bounds[1]):
            break
        pts.append((x, y))
        walked += step
    return pts


def veins(v):
    rnd = random.Random(3000 + ord(v))
    paths = []
    if v == 'f':
        cx, cy = 64, 66
        n = 14
        for k in range(n):
            ang = k / n * math.tau + (rnd.random() - 0.5) * 0.3
            pts = walk(rnd, cx + math.cos(ang) * 15, cy + math.sin(ang) * 15, ang, 30 + rnd.random() * 34)
            paths.append(pts)
            for q in range(2, len(pts) - 1):
                if rnd.random() < 0.28:
                    s = rnd.choice([-1, 1])
                    paths.append(walk(rnd, *pts[q], ang + s * (0.6 + rnd.random() * 0.6), 8 + rnd.random() * 18, jitter=0.5))
    else:
        for k in range(16):                                            # haces casi paralelos que convergen al centro
            x0 = 64 + (rnd.random() - 0.5) * 44
            direction = (-math.pi / 2) if k % 2 else (math.pi / 2)
            if v == 't':
                direction += math.pi / 2
                x0, y0 = 64 + (rnd.random() - 0.5) * 8, 64 + (rnd.random() - 0.5) * 44
                pts = walk(rnd, x0 + 0, y0, direction, 30 + rnd.random() * 40, jitter=0.28)
            else:
                y0 = 64 + (rnd.random() - 0.5) * 8
                pts = walk(rnd, x0, y0, direction, 30 + rnd.random() * 40, jitter=0.28)
            paths.append(pts)
            for q in range(2, len(pts) - 1):
                if rnd.random() < 0.2:
                    paths.append(walk(rnd, *pts[q], direction + rnd.choice([-1, 1]) * (0.8 + rnd.random() * 0.5), 7 + rnd.random() * 12, jitter=0.5))
    im = Image.new('RGBA', (M, M), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    for width, col in ((7.0, (6, 52, 14, 255)), (3.4, (96, 255, 62, 255)), (1.3, (205, 255, 175, 255))):
        for pts in paths:
            if len(pts) > 1:
                d.line([(x * SS, y * SS) for x, y in pts], fill=col, width=max(1, int(width * SS)), joint='curve')
    if v == 'f':                                                       # agujero en estrella
        cx, cy = 64 * SS, 66 * SS
        star = []
        for k in range(10):
            rad = (17 if k % 2 == 0 else 8) * SS
            a = -math.pi / 2 + k * math.pi / 5
            star.append((cx + math.cos(a) * rad, cy + math.sin(a) * rad))
        d.polygon(star, fill=(4, 34, 10, 255), outline=(110, 255, 70, 255))
        d.line(star + [star[0]], fill=(110, 255, 70, 255), width=3 * SS, joint='curve')
        d.polygon([(x * 0.7 + cx * 0.3, y * 0.7 + cy * 0.3) for x, y in star], fill=(4, 30, 9, 255))
    return im.resize((N, N), Image.LANCZOS)


# ---------------------------------------------------------------- pin, gema, aro, rayos
def pin():
    W, H = 64, 80
    S = 4
    im = Image.new('RGBA', (W * S, H * S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    shape = [(10, 4), (54, 4), (61, 12), (60, 34), (32, 77), (4, 34), (3, 12)]
    d.polygon([(x * S, y * S) for x, y in shape], fill=(150, 78, 8, 255))                      # contorno marron
    g = gold_gradient(W * S).crop((0, 0, W * S, H * S))
    inner = Image.new('L', (W * S, H * S), 0)
    shape2 = [(11, 9), (53, 9), (57, 14), (56, 33), (32, 70), (8, 33), (7, 14)]
    ImageDraw.Draw(inner).polygon([(x * S, y * S) for x, y in shape2], fill=255)
    im.paste(g, (0, 0), inner)
    d.line([(x * S, y * S) for x, y in shape2 + [shape2[0]]], fill=(255, 238, 150, 255), width=2 * S, joint='curve')
    d.ellipse([(32 - 16) * S, (28 - 16) * S, (32 + 16) * S, (28 + 16) * S], fill=(110, 56, 6, 255))   # engaste
    d.ellipse([(32 - 14) * S, (28 - 14) * S, (32 + 14) * S, (28 + 14) * S], fill=(60, 28, 4, 255))
    return im.resize((W, H), Image.LANCZOS)


def gem():
    S = 4
    n = 32 * S
    yy, xx = np.mgrid[0:n, 0:n] / n
    r = np.hypot(xx - 0.5, yy - 0.5) / 0.44
    shade = 255 - 85 * np.clip(r, 0, 1) ** 2
    spec = np.clip(1 - np.hypot(xx - 0.40, yy - 0.38) / 0.12, 0, 1) ** 1.5
    c = np.clip(shade + 255 * spec, 0, 255)
    a = np.clip((1 - r) * 12, 0, 1) * 255
    arr = np.dstack([c, c, c, a]).astype('uint8')
    return Image.fromarray(arr, 'RGBA').resize((32, 32), Image.LANCZOS)


def ring():
    n = 256
    yy, xx = np.mgrid[0:n, 0:n]
    r = np.hypot(xx - n / 2 + 0.5, yy - n / 2 + 0.5)
    dist = np.abs(r - 112)
    a = np.clip(np.exp(-(dist / 3.2) ** 2) + 0.45 * np.exp(-(dist / 13) ** 2), 0, 1)
    return Image.fromarray(np.dstack([np.full((n, n), 255)] * 3 + [(a * 255).astype('uint8')]).astype('uint8'), 'RGBA')


def rays():
    n = 256
    rnd = random.Random(77)
    prof = np.zeros(2048)
    ang = np.linspace(0, math.tau, 2048, endpoint=False)
    for _ in range(26):
        c, w, amp = rnd.random() * math.tau, 0.02 + rnd.random() * 0.05, 0.35 + rnd.random() * 0.65
        dd = np.angle(np.exp(1j * (ang - c)))
        prof += amp * np.exp(-(dd / w) ** 2)
    prof = np.clip(prof, 0, 1)
    yy, xx = np.mgrid[0:n, 0:n]
    dx, dy = xx - n / 2 + 0.5, yy - n / 2 + 0.5
    r = np.hypot(dx, dy) / (n / 2)
    th = (np.arctan2(dy, dx) % math.tau) / math.tau * 2048
    p = prof[np.clip(th.astype(int), 0, 2047)]
    fade = np.clip((r - 0.10) / 0.18, 0, 1) * np.clip(1 - r, 0, 1) ** 1.4
    a = np.clip(p * fade * 1.1 + 0.18 * np.clip(1 - r, 0, 1) ** 3, 0, 1)
    return Image.fromarray(np.dstack([np.full((n, n), 255)] * 3 + [(a * 255).astype('uint8')]).astype('uint8'), 'RGBA')


def main():
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    files = {}
    for name, col in COLORS.items():
        files['face_' + name] = face(col)
    for v in 'fst':
        files['zombie_%s_0' % v] = veins(v)
        for s in (1, 2, 3):
            files['zombie_%s_%d' % (v, s)] = zombie_stage(v, s)
    files['pin'], files['gem'], files['ring'], files['rays'] = pin(), gem(), ring(), rays()
    for name, im in files.items():
        im.save(os.path.join(out, name + '.png'))
        with open(os.path.join(out, name + '.png.mcmeta'), 'w') as f:
            f.write('{"texture":{"blur":true}}')
    print(len(files), 'texturas en', out)
    if len(sys.argv) > 2:                                              # hoja de previsualizacion
        bg = (14, 12, 22, 255)
        sheet = Image.new('RGBA', (N * 8 + 80, N * 5 + 60), bg)
        for k, name in enumerate(COLORS):
            sheet.alpha_composite(files['face_' + name], (k * N, 0))
        red = files['face_rojo']
        for r_, v in enumerate('fst'):
            for s in range(4):
                tile = red.copy() if s < 3 else Image.new('RGBA', (N, N), bg)
                if s == 3:
                    tile.alpha_composite(files['zombie_%s_3' % v])
                else:
                    for k in range(1, s + 1):
                        tile.alpha_composite(files['zombie_%s_%d' % (v, k)])
                tile.alpha_composite(files['zombie_%s_0' % v])
                sheet.alpha_composite(tile, (s * N, N * (r_ + 1)))
        sheet.alpha_composite(files['pin'], (N * 4 + 10, N + 10))
        g = files['gem'].copy()
        sheet.alpha_composite(g, (N * 4 + 26, N + 38))
        sheet.alpha_composite(files['ring'].resize((N, N)), (N * 5, N))
        sheet.alpha_composite(files['rays'].resize((N, N)), (N * 6, N))
        sheet.save(sys.argv[2])


if __name__ == '__main__':
    main()
