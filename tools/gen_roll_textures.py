"""Texturas de la animacion de la tirada del cubo (caras lisas brillantes, pin, cubo zombie) en ALTA resolucion.

Todo se dibuja en "unidades" de una cara de 128x128 y se renderiza a 512x512 (x2 de supersampling) para que no se
vea borroso ni con la interfaz grande.

Salida en <out>/ :
  face_<color>.png      cara lisa y brillante con marco dorado biselado (una por color)
  zombie_<v>_0.png      venas verdes + (v=f) agujero en estrella, sobre transparente
  zombie_<v>_1..3.png   parches de pixeles verdes que van cubriendo la cara (1=lima, 2=mixto, 3=cubo zombie completo)
                        v = f (frente), s (laterales), t (arriba/abajo)
  pin.png               pin dorado (sin gema)         gem.png   gema blanca que se tine del color de la cara
  ring.png              aro luminoso                  rays.png  rayos de luz radiales
Uso: python3 gen_roll_textures.py <carpeta_salida> [preview.png]"""
import math, os, random, sys
import numpy as np
from PIL import Image, ImageDraw

N = 512                    # tamano final de las caras
SS = 2                     # supersampling
K = N // 128               # pixeles finales por unidad
UN = K * SS                # pixeles del lienzo (supersampleado) por unidad
M = N * SS

COLORS = {
    'rojo': (240, 26, 40), 'naranja': (255, 142, 22), 'amarillo': (255, 224, 26), 'verde': (44, 224, 60),
    'cian': (26, 224, 240), 'azul': (46, 84, 242), 'morado': (160, 52, 232), 'rosa': (255, 60, 176),
}


def mix(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def u(x):
    return x * UN


def gold_gradient(w, h=None):
    h = h or w
    yy, xx = np.mgrid[0:h, 0:w]
    t = np.clip((xx / w * 0.55 + yy / h * 0.95) / 1.5, 0, 1)[..., None]
    light, mid, dark = np.array((255, 238, 140)), np.array((250, 186, 44)), np.array((200, 116, 12))
    img = np.where(t < 0.5, light + (mid - light) * (t / 0.5), mid + (dark - mid) * ((t - 0.5) / 0.5))
    return Image.fromarray(np.clip(img, 0, 255).astype('uint8'), 'RGB').convert('RGBA')


def rr(inset, radius, size=M):
    m = Image.new('L', (size, size), 0)
    ImageDraw.Draw(m).rounded_rectangle([inset, inset, size - inset - 1, size - inset - 1], radius=radius, fill=255)
    return m


def face(color):
    frame = gold_gradient(M)
    frame.putalpha(rr(u(0.6), u(15)))
    fx = Image.new('RGBA', (M, M), (0, 0, 0, 0))
    d = ImageDraw.Draw(fx)
    d.rounded_rectangle([u(1.2), u(1.2), M - u(1.2) - 1, M - u(1.2) - 1], radius=u(14), outline=(255, 246, 180, 230), width=int(u(1.6)))     # brillo del canto
    d.rounded_rectangle([u(8.2), u(8.2), M - u(8.2) - 1, M - u(8.2) - 1], radius=u(9.5), outline=(138, 76, 6, 255), width=int(u(2.2)))      # linea oscura al panel
    yy, xx = np.mgrid[0:M, 0:M] / M
    dx, dy = xx - 0.5, yy - 0.5
    r = np.clip(np.hypot(dx, dy) / 0.64, 0, 1)
    edge_dark = np.clip((np.maximum(np.abs(dx), np.abs(dy)) - 0.36) / 0.10, 0, 1) ** 1.6            # borde interior mas oscuro
    centre, border = np.array(mix(color, (255, 255, 255), 0.42)), np.array(mix(color, (0, 0, 0), 0.20))
    px = centre[None, None, :] * (1 - (r ** 1.35)[..., None]) + border[None, None, :] * (r ** 1.35)[..., None]
    px = px * (1 - 0.34 * edge_dark)[..., None]
    px = px * (1 - 0.12 * ((xx + yy) / 2))[..., None]
    gloss = np.clip(1 - np.hypot((xx - 0.33) / 1.25, (yy - 0.30)) / 0.34, 0, 1) ** 2 * 0.30
    spec = np.clip(1 - np.hypot(xx - 0.22, yy - 0.19) / 0.07, 0, 1) ** 1.5 * 0.55
    px = px + 255 * (gloss + spec)[..., None]
    panel = Image.fromarray(np.clip(px, 0, 255).astype('uint8'), 'RGB').convert('RGBA')
    panel.putalpha(rr(u(9.2), u(8.5)))
    rim = Image.new('RGBA', (M, M), (0, 0, 0, 0))
    ImageDraw.Draw(rim).rounded_rectangle([u(11.5), u(11.5), M - u(11.5) - 1, M - u(11.5) - 1], radius=u(6.5),
                                          outline=tuple(int(v) for v in mix(color, (255, 255, 255), 0.55)) + (120,), width=int(u(1.4)))
    out = Image.alpha_composite(Image.alpha_composite(Image.new('RGBA', (M, M), (0, 0, 0, 0)), frame), fx)
    out = Image.alpha_composite(Image.alpha_composite(out, panel), rim)
    return out.resize((N, N), Image.LANCZOS)


# ---------------------------------------------------------------- zombie
DARK = [(18, 58, 22), (24, 78, 28), (34, 104, 36), (44, 130, 42), (58, 150, 50)]
SPECK = [(150, 26, 30), (118, 20, 26)]
LIME = [(150, 232, 62), (198, 255, 108)]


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
    cells = 16
    cs = N // cells                                                  # bloques nitidos (sin suavizar)
    img = Image.new('RGBA', (N, N), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    uo = cell_order(v, cells)
    rnd = random.Random(2000 + ord(v) * 7 + stage)
    cov = {1: 0.38, 2: 0.76, 3: 1.01}[stage]
    for (i, j), th in uo.items():
        if th > cov:
            continue
        if stage == 3:
            col = rnd.choice(SPECK) if rnd.random() < 0.05 else (rnd.choice(LIME) if rnd.random() < 0.04 else rnd.choice(DARK))
        else:
            col = rnd.choice(LIME) if th > cov - 0.22 else (rnd.choice(SPECK) if rnd.random() < 0.04 else rnd.choice(DARK))
        d.rectangle([i * cs, j * cs, i * cs + cs - 1, j * cs + cs - 1], fill=col + (255,))
    w = 3 * K                                                        # marco dorado fino
    d.rectangle([0, 0, N - 1, N - 1], outline=(240, 176, 40, 255), width=w)
    d.rectangle([w, w, N - 1 - w, N - 1 - w], outline=(138, 86, 8, 255), width=max(1, K // 2))
    return img


def walk(rnd, x, y, ang, length, step=8.0, jitter=0.5, bounds=(8, 120)):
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
        cx, cy = 62, 68
        n = 10
        for k in range(n):
            ang = k / n * math.tau + (rnd.random() - 0.5) * 0.35
            pts = walk(rnd, cx + math.cos(ang) * 18, cy + math.sin(ang) * 18, ang, 34 + rnd.random() * 34)
            paths.append(pts)
            for q in range(2, len(pts) - 1):
                if rnd.random() < 0.20:
                    s = rnd.choice([-1, 1])
                    paths.append(walk(rnd, *pts[q], ang + s * (0.7 + rnd.random() * 0.5), 12 + rnd.random() * 18, jitter=0.5))
    else:
        for k in range(10):                                          # haces casi paralelos que cruzan la cara
            if v == 't':
                pts = walk(rnd, 64 + (rnd.random() - 0.5) * 12, 64 + (rnd.random() - 0.5) * 44,
                           math.pi / 2 * (1 if k % 2 else -1) + math.pi / 2, 34 + rnd.random() * 34, jitter=0.35)
            else:
                pts = walk(rnd, 64 + (rnd.random() - 0.5) * 44, 64 + (rnd.random() - 0.5) * 12,
                           math.pi / 2 * (1 if k % 2 else -1), 34 + rnd.random() * 34, jitter=0.35)
            paths.append(pts)
            for q in range(2, len(pts) - 1):
                if rnd.random() < 0.16:
                    paths.append(walk(rnd, *pts[q], rnd.random() * math.tau, 10 + rnd.random() * 14, jitter=0.5))
    im = Image.new('RGBA', (M, M), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    for width, col in ((8.5, (4, 40, 10, 255)), (4.4, (104, 255, 66, 255)), (1.7, (214, 255, 186, 255))):
        for pts in paths:
            if len(pts) > 1:
                d.line([(x * UN, y * UN) for x, y in pts], fill=col, width=max(1, int(width * UN)), joint='curve')
                for x, y in (pts[0], pts[-1]):                       # puntas redondas
                    r = width * UN / 2
                    d.ellipse([x * UN - r, y * UN - r, x * UN + r, y * UN + r], fill=col)
    if v == 'f':                                                     # agujero en estrella
        cx, cy = 62 * UN, 68 * UN
        star = []
        for k in range(10):
            rad = (21 if k % 2 == 0 else 10) * UN
            a = -math.pi / 2 + k * math.pi / 5
            star.append((cx + math.cos(a) * rad, cy + math.sin(a) * rad))
        d.polygon(star, fill=(3, 30, 8, 255))
        d.line(star + [star[0]], fill=(4, 40, 10, 255), width=int(7 * UN), joint='curve')
        d.line(star + [star[0]], fill=(110, 255, 70, 255), width=int(3.2 * UN), joint='curve')
        d.polygon([(x * 0.62 + cx * 0.38, y * 0.62 + cy * 0.38) for x, y in star], fill=(2, 26, 6, 255))
    return im.resize((N, N), Image.LANCZOS)


# ---------------------------------------------------------------- pin, gema, aro, rayos
def pin():
    W, H, S = 256, 320, 2
    k = W / 64
    im = Image.new('RGBA', (W * S, H * S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    sc = k * S

    def P(pts):
        return [(x * sc, y * sc) for x, y in pts]

    shape = [(9, 3), (55, 3), (62, 11), (61, 35), (32, 77), (3, 35), (2, 11)]
    d.polygon(P(shape), fill=(138, 70, 6, 255))                                                  # contorno marron
    g = gold_gradient(W * S, H * S)
    inner = Image.new('L', (W * S, H * S), 0)
    shape2 = [(11, 7), (53, 7), (58, 13), (57, 34), (32, 71), (7, 34), (6, 13)]
    ImageDraw.Draw(inner).polygon(P(shape2), fill=255)
    im.paste(g, (0, 0), inner)
    d.line(P(shape2 + [shape2[0]]), fill=(255, 244, 168, 255), width=int(1.6 * sc), joint='curve')   # brillo del canto
    d.ellipse([(32 - 17) * sc, (28 - 17) * sc, (32 + 17) * sc, (28 + 17) * sc], fill=(122, 62, 6, 255))   # engaste
    d.ellipse([(32 - 15) * sc, (28 - 15) * sc, (32 + 15) * sc, (28 + 15) * sc], fill=(56, 26, 3, 255))
    return im.resize((W, H), Image.LANCZOS)


def gem():
    S = 2
    n = 128 * S
    yy, xx = np.mgrid[0:n, 0:n] / n
    r = np.hypot(xx - 0.5, yy - 0.5) / 0.44
    shade = 255 - 100 * np.clip(r, 0, 1) ** 2.2
    spec = np.clip(1 - np.hypot(xx - 0.38, yy - 0.36) / 0.13, 0, 1) ** 1.4
    c = np.clip(shade + 255 * spec, 0, 255)
    a = np.clip((1 - r) * 40, 0, 1) * 255
    arr = np.dstack([c, c, c, a]).astype('uint8')
    return Image.fromarray(arr, 'RGBA').resize((128, 128), Image.LANCZOS)


def ring():
    n = 512
    yy, xx = np.mgrid[0:n, 0:n]
    r = np.hypot(xx - n / 2 + 0.5, yy - n / 2 + 0.5)
    dist = np.abs(r - 224)
    a = np.clip(np.exp(-(dist / 6.0) ** 2) + 0.45 * np.exp(-(dist / 26) ** 2), 0, 1)
    return Image.fromarray(np.dstack([np.full((n, n), 255)] * 3 + [(a * 255).astype('uint8')]).astype('uint8'), 'RGBA')


def rays():
    n = 512
    rnd = random.Random(77)
    bins = 4096
    prof = np.zeros(bins)
    ang = np.linspace(0, math.tau, bins, endpoint=False)
    K_ = 20
    for k in range(K_):                                                # haces anchos y suaves, casi regulares
        c = k / K_ * math.tau + (rnd.random() - 0.5) * 0.08
        w, amp = 0.055 + rnd.random() * 0.04, 0.5 + rnd.random() * 0.5
        dd = np.angle(np.exp(1j * (ang - c)))
        prof += amp * np.exp(-(dd / w) ** 2)
    prof = np.clip(prof, 0, 1)
    yy, xx = np.mgrid[0:n, 0:n]
    dx, dy = xx - n / 2 + 0.5, yy - n / 2 + 0.5
    r = np.hypot(dx, dy) / (n / 2)
    th = (np.arctan2(dy, dx) % math.tau) / math.tau * bins
    p = prof[np.clip(th.astype(int), 0, bins - 1)]
    fade = np.clip((r - 0.08) / 0.2, 0, 1) * np.clip(1 - r, 0, 1) ** 1.25
    a = np.clip(p * fade * 1.15 + 0.22 * np.clip(1 - r, 0, 1) ** 3, 0, 1)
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
        im.save(os.path.join(out, name + '.png'), optimize=True)
        with open(os.path.join(out, name + '.png.mcmeta'), 'w') as f:
            f.write('{"texture":{"blur":true}}')
    print(len(files), 'texturas en', out)
    if len(sys.argv) > 2:                                              # hoja de previsualizacion
        bg = (14, 12, 22, 255)
        T = 256
        sheet = Image.new('RGBA', (T * 8, T * 4), bg)
        for k, name in enumerate(COLORS):
            sheet.alpha_composite(files['face_' + name].resize((T, T), Image.LANCZOS), (k * T, 0))
        red = files['face_rojo']
        for r_, v in enumerate('fst'):
            for s in range(4):
                tile = red.copy()
                if s == 3:
                    tile = Image.new('RGBA', (N, N), bg)
                for k in range(1, s + 1):
                    tile.alpha_composite(files['zombie_%s_%d' % (v, k)])
                tile.alpha_composite(files['zombie_%s_0' % v])
                sheet.alpha_composite(tile.resize((T, T), Image.LANCZOS), (s * T, T * (r_ + 1)))
        sheet.alpha_composite(files['pin'].resize((T * 4 // 5, T), Image.LANCZOS), (T * 4 + 20, T + 0))
        gm = files['gem'].resize((T // 3, T // 3), Image.LANCZOS)
        sheet.alpha_composite(gm, (T * 4 + 20 + T * 4 // 5 // 2 - T // 6, T + int(T * 0.36 - T / 6)))
        sheet.alpha_composite(files['ring'].resize((T, T), Image.LANCZOS), (T * 5, T))
        sheet.alpha_composite(files['rays'].resize((T, T), Image.LANCZOS), (T * 6, T))
        sheet.save(sys.argv[2])


if __name__ == '__main__':
    main()
