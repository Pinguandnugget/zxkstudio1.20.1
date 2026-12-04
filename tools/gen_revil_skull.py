"""Genera el spritesheet del craneo zombie del "Momento Revil".
Salida: tira vertical de 16 frames de 64x92 (64 x 1472). Bucle perfecto:
la boca abre/cierra 1 vez y la lengua ondea 2 veces por ciclo.
Uso: python3 gen_revil_skull.py <ruta_salida.png> [<preview.png>]"""
import math, random, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

W, H, S, FRAMES = 64, 92, 8, 16
C = dict(
    g_dark=(18, 52, 22), g_mid=(40, 116, 36), g_light=(74, 160, 52), g_rot=(28, 78, 30),
    bone=(206, 200, 160), bone_sh=(150, 140, 104), teeth=(232, 228, 200), teeth_sh=(170, 160, 128),
    brain=(206, 70, 82), brain_hi=(244, 128, 130), brain_dk=(120, 28, 44),
    mouth=(30, 6, 10), tongue=(214, 84, 104), tongue_hi=(244, 138, 150), tongue_dk=(140, 40, 64),
    eye_glow=(255, 40, 30), eye_core=(255, 210, 160), slime=(54, 150, 40), outline=(8, 22, 10))

def sc(p): return [(x * S, y * S) for x, y in p]

def noise_field(seed, scale):
    rng = np.random.default_rng(seed)
    g = rng.random((H // scale + 2, W // scale + 2))
    img = Image.fromarray((g * 255).astype('uint8')).resize((W * S, H * S), Image.BICUBIC)
    return np.asarray(img, dtype=float) / 255.0

NOISE_A, NOISE_B = noise_field(3, 4), noise_field(11, 2)

def head_polygon():
    return [(8, 31), (13, 27), (19, 28), (24, 24), (30, 26), (36, 22), (42, 23), (48, 19), (55, 20), (57, 26),
            (59, 36), (57, 46), (52, 54), (47, 58), (17, 58), (12, 54), (7, 46), (6, 37)]

def draw_frame(i):
    t = i / FRAMES
    openness = 0.5 - 0.5 * math.cos(2 * math.pi * t)          # 0 cerrada .. 1 abierta
    jaw_dy = 1.0 + openness * 9.0
    img = Image.new('RGBA', (W * S, H * S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    # --- cerebro expuesto (late un poco) ---
    pulse = 0.4 * math.sin(2 * math.pi * t * 2)
    d.ellipse([(11 * S, (4 - pulse) * S), (54 * S, 31 * S)], fill=C['brain'])
    rnd = random.Random(7)
    for _ in range(26):
        cx, cy = rnd.uniform(15, 50), rnd.uniform(8, 27)
        r = rnd.uniform(2.2, 4.2)
        d.ellipse([((cx - r) * S, (cy - r) * S), ((cx + r) * S, (cy + r) * S)], outline=C['brain_dk'], width=S // 2)
        d.ellipse([((cx - r * .5) * S, (cy - r * .6) * S), ((cx + r * .1) * S, (cy - r * .1) * S)], fill=C['brain_hi'])
    d.line(sc([(32, 6), (31, 14), (33, 22), (32, 28)]), fill=C['brain_dk'], width=S)

    # --- craneo con piel maltratada ---
    hp = head_polygon()
    mask = Image.new('L', img.size, 0)
    ImageDraw.Draw(mask).polygon(sc(hp), fill=255)
    skin = np.zeros((H * S, W * S, 3), dtype=float)
    base = np.array(C['g_mid'], dtype=float)
    shade = (NOISE_A * 0.7 + NOISE_B * 0.3)
    skin[:] = base
    lo = np.array(C['g_dark'], dtype=float); hi = np.array(C['g_light'], dtype=float)
    k = shade[..., None]
    skin = np.where(k < 0.42, lo + (base - lo) * (k / 0.42), base + (hi - base) * ((k - 0.42) / 0.58))
    skin_img = Image.fromarray(skin.astype('uint8'), 'RGB').convert('RGBA')
    sd = ImageDraw.Draw(skin_img)
    # parches de piel podrida
    for cx, cy, rx, ry in [(16, 38, 5, 4), (50, 40, 4, 5), (24, 30, 4, 3), (44, 28, 5, 3), (34, 34, 3, 2)]:
        sd.ellipse([((cx - rx) * S, (cy - ry) * S), ((cx + rx) * S, (cy + ry) * S)], fill=C['g_rot'])
    # hueso expuesto en la mejilla derecha y la frente
    sd.polygon(sc([(46, 44), (53, 42), (55, 49), (49, 52), (45, 49)]), fill=C['bone'])
    sd.polygon(sc([(49, 46), (54, 45), (54, 49), (50, 50)]), fill=C['bone_sh'])
    sd.polygon(sc([(10, 33), (15, 31), (16, 35), (11, 37)]), fill=C['bone'])
    # grietas y costuras
    for pts in [[(30, 27), (28, 31), (30, 34), (27, 37)], [(40, 26), (42, 30), (40, 33)], [(20, 44), (23, 47), (21, 51)]]:
        sd.line(sc(pts), fill=C['g_dark'], width=S // 2 + 2)
    for sx, sy in [(14, 49), (52, 33)]:
        sd.line(sc([(sx - 2, sy - 2), (sx + 2, sy + 2)]), fill=C['outline'], width=S // 2)
        sd.line(sc([(sx - 2, sy + 2), (sx + 2, sy - 2)]), fill=C['outline'], width=S // 2)
    # agujeros / carne desgarrada
    for cx, cy, r in [(36, 31, 1.4), (20, 36, 1.1), (27, 50, 1.3)]:
        sd.ellipse([((cx - r) * S, (cy - r) * S), ((cx + r) * S, (cy + r) * S)], fill=C['brain_dk'])
    img.paste(skin_img, (0, 0), mask)
    d = ImageDraw.Draw(img)

    # --- cuencas, ojos rojos furiosos, nariz ---
    for (x0, x1, flip) in [(12, 28, 1), (36, 52, -1)]:
        d.polygon(sc([(x0, 33 + (0 if flip == 1 else 4)), (x1, 33 + (4 if flip == 1 else 0)), (x1, 43), (x0, 43)]), fill=C['mouth'])
        ex = (x0 + x1) / 2 + (1 if flip == 1 else -1)
        d.ellipse([((ex - 3.2) * S, 36.5 * S), ((ex + 3.2) * S, 42 * S)], fill=C['eye_glow'])
        d.ellipse([((ex - 1.4) * S, 38 * S), ((ex + 1.4) * S, 40.6 * S)], fill=C['eye_core'])
    d.polygon(sc([(29, 43), (35, 43), (33, 52), (31, 52)]), fill=C['mouth'])

    # --- boca: interior, mandibula, lengua, dientes ---
    jy = 55 + jaw_dy
    d.polygon(sc([(17, 55), (47, 55), (46, jy + 6), (18, jy + 6)]), fill=C['mouth'])
    # mandibula
    jaw = [(15, jy), (49, jy), (47, jy + 11), (41, jy + 17), (32, jy + 19), (23, jy + 17), (17, jy + 11)]
    jm = Image.new('L', img.size, 0); ImageDraw.Draw(jm).polygon(sc(jaw), fill=255)
    jaw_img = Image.fromarray(np.where(NOISE_A[..., None] < .5, np.array(C['g_rot']), np.array(C['g_mid'])).astype('uint8'), 'RGB').convert('RGBA')
    img.paste(jaw_img, (0, 0), jm)
    d = ImageDraw.Draw(img)
    # dientes inferiores (hacia arriba)
    for k in range(7):
        x = 19 + k * 4.2
        h = 5 - abs(k - 3) * 0.5
        d.polygon(sc([(x, jy + 1), (x + 3.2, jy + 1), (x + 1.6, jy - h)]), fill=C['teeth'])
    # lengua ondulante: sale por la derecha-abajo, ondea con fase propia
    path = []; n = 22
    length = 15 + 9 * openness
    for j in range(n):
        u = j / (n - 1)
        wave = math.sin(2 * math.pi * (2 * t - u * 1.2)) * (2.5 + 5.0 * u)
        path.append((30 + 14 * u + wave * 0.5, jy - 2 + length * u * 0.95 + wave * 0.9))
    for j, (x, y) in enumerate(path):
        u = j / (n - 1); r = 4.6 - 2.0 * u
        d.ellipse([((x - r) * S, (y - r) * S), ((x + r) * S, (y + r) * S)], fill=C['tongue'])
    for j, (x, y) in enumerate(path):
        u = j / (n - 1); r = 1.4 - 0.7 * u
        d.ellipse([((x - r - 1) * S, (y - r - 1) * S), ((x + r - 1) * S, (y + r - 1) * S)], fill=C['tongue_hi'])
    d.line(sc(path[2:-2]), fill=C['tongue_dk'], width=S // 2)
    # dientes superiores
    for k in range(8):
        x = 18 + k * 3.8
        h = 5 + (0 if k % 2 else 1.2)
        d.polygon(sc([(x, 53), (x + 3.2, 53), (x + 1.6, 53 + h)]), fill=C['teeth'])
        d.line(sc([(x + 3.2, 53), (x + 1.6, 53 + h)]), fill=C['teeth_sh'], width=S // 3)
    # baba / slime verde oscuro goteando
    for sx, base_y, ph in [(19, 43, 0.0), (45, 43, 0.35), (13, 52, 0.6), (50, 54, 0.15), (24, jy + 17, 0.8), (40, jy + 17, 0.45)]:
        ln = 4 + 4 * (0.5 + 0.5 * math.sin(2 * math.pi * (t + ph)))
        d.rectangle([((sx - 0.7) * S, base_y * S), ((sx + 0.7) * S, (base_y + ln) * S)], fill=C['slime'])
        d.ellipse([((sx - 1.3) * S, (base_y + ln - 1) * S), ((sx + 1.3) * S, (base_y + ln + 1.6) * S)], fill=C['slime'])

    # --- reduccion a pixel art: alpha duro, paleta limitada y contorno ---
    small = img.filter(ImageFilter.GaussianBlur(S / 3)).resize((W, H), Image.BOX)
    a = np.asarray(small)[..., 3] > 110
    rgb = small.convert('RGB').quantize(28, method=Image.Quantize.MEDIANCUT).convert('RGB')
    arr = np.asarray(rgb).copy()
    out = np.zeros((H, W, 4), dtype='uint8')
    pad = np.pad(a, 1)
    edge = (~a) & (pad[:-2, 1:-1] | pad[2:, 1:-1] | pad[1:-1, :-2] | pad[1:-1, 2:])
    out[a, :3] = arr[a]; out[a, 3] = 255
    out[edge, :3] = C['outline']; out[edge, 3] = 255
    return Image.fromarray(out, 'RGBA')

if __name__ == '__main__':
    sheet = Image.new('RGBA', (W, H * FRAMES), (0, 0, 0, 0))
    for i in range(FRAMES):
        sheet.paste(draw_frame(i), (0, i * H))
    sheet.save(sys.argv[1])
    if len(sys.argv) > 2:
        prev = Image.new('RGBA', (W * 4 * 4, H * 4 * 4), (14, 14, 22, 255))
        for i in range(FRAMES):
            f = sheet.crop((0, i * H, W, (i + 1) * H)).resize((W * 4, H * 4), Image.NEAREST)
            prev.alpha_composite(f, ((i % 4) * W * 4, (i // 4) * H * 4))
        prev.save(sys.argv[2])
