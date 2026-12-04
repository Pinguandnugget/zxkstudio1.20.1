"""Craneo zombie del "Momento Revil" (v2): pixel art 96x128 con volumen y sombreado.
Spritesheet 4x4 (16 frames) -> 384x512. Bucle perfecto: la boca abre/cierra una vez por ciclo y la
lengua ondea dos veces. Rueda de la frente en verde oscuro con sectores rojos (el morado paso a rojo).
Uso: python3 gen_revil_skull.py <salida.png> [preview.png]"""
import math, random, sys
from PIL import ImageChops
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

W, H, S, FRAMES, COLS = 96, 144, 6, 16, 4
PW, PH = W * S, H * S

def noise(seed, cell):
    rng = np.random.default_rng(seed)
    g = rng.random((H // cell + 3, W // cell + 3))
    return np.asarray(Image.fromarray((g * 255).astype('uint8')).resize((PW, PH), Image.BICUBIC), dtype=float) / 255


N1, N2, N3 = noise(3, 9), noise(11, 4), noise(23, 2)

def P(pts): return [(x * S, y * S) for x, y in pts]
def L(img): return Image.new('L', (PW, PH), 0)
def poly_mask(pts):
    m = L(None); ImageDraw.Draw(m).polygon(P(pts), fill=255); return m
def ell_mask(cx, cy, rx, ry):
    m = L(None); ImageDraw.Draw(m).ellipse([(cx - rx) * S, (cy - ry) * S, (cx + rx) * S, (cy + ry) * S], fill=255); return m

LIGHT = np.array([-0.45, -0.62, 0.64]); LIGHT /= np.linalg.norm(LIGHT)

def shade(mask, base, blur=3.2, k=2.6, lo=0.42, hi=1.28):
    """Luz tipo cupula: el borde se oscurece y el centro arriba-izquierda brilla."""
    m = np.asarray(mask.filter(ImageFilter.GaussianBlur(blur * S)), dtype=float) / 255
    gy, gx = np.gradient(m)
    n = np.dstack([-gx * k * S, -gy * k * S, np.ones_like(m)])
    n /= np.linalg.norm(n, axis=2, keepdims=True)
    lam = np.clip((n * LIGHT).sum(2), 0, 1)
    f = lo + (hi - lo) * lam
    rgb = np.clip(base * f[..., None], 0, 255).astype('uint8')
    out = Image.fromarray(rgb, 'RGB').convert('RGBA')
    out.putalpha(mask)
    return out

def color_field(stops, t):
    """stops = [(posicion, (r,g,b))...] ; t en 0..1 (array)."""
    out = np.zeros(t.shape + (3,))
    for i in range(len(stops) - 1):
        (p0, c0), (p1, c1) = stops[i], stops[i + 1]
        sel = (t >= p0) & (t <= p1)
        u = ((t - p0) / max(p1 - p0, 1e-6))[..., None]
        out = np.where(sel[..., None], np.array(c0) + (np.array(c1) - np.array(c0)) * u, out)
    return out

SKIN = [(0, (14, 44, 22)), (0.35, (30, 92, 36)), (0.65, (52, 136, 46)), (1, (96, 186, 70))]
SKIN_ROT = [(0, (10, 30, 18)), (1, (34, 84, 40))]
BRAIN = [(0, (110, 22, 44)), (0.5, (206, 64, 84)), (1, (246, 134, 140))]
BONE = [(0, (150, 138, 100)), (1, (226, 218, 176))]

def head_mask():
    cut = [(8, 56), (14, 52), (20, 54), (27, 48), (34, 50), (42, 45), (50, 47), (58, 41), (66, 43), (74, 36), (84, 38), (88, 44)]
    cranium = ell_mask(48, 70, 41, 40)
    # recortar todo lo que quede por encima de la linea irregular de corte
    keep = poly_mask(cut + [(96, 0 + 128), (0, 128)])
    from PIL import ImageChops
    cranium = ImageChops.multiply(cranium, keep)
    face = poly_mask([(14, 78), (82, 78), (80, 96), (70, 104), (26, 104), (16, 96)])
    return ImageChops.lighter(cranium, face)

def build_static():
    from PIL import ImageChops
    head = head_mask()
    t = (N1 * 0.55 + N2 * 0.3 + N3 * 0.15)
    base = color_field(SKIN, np.clip(t * 1.25 - 0.1, 0, 1))
    rot = (N1 > 0.62) & (N2 > 0.45)
    base = np.where(rot[..., None], color_field(SKIN_ROT, N3), base)
    img = Image.fromarray(base.astype('uint8'), 'RGB').convert('RGBA')
    d = ImageDraw.Draw(img)
    # carne expuesta (musculo rojo) en la sien izquierda y la mejilla
    for pts, col in [([(12, 64), (20, 60), (24, 70), (18, 80), (11, 74)], (150, 30, 44)),
                     ([(70, 84), (79, 82), (80, 94), (72, 98), (68, 92)], (136, 26, 40))]:
        d.polygon(P(pts), fill=col + (255,))
        d.line(P(pts + [pts[0]]), fill=(70, 12, 22, 255), width=S)
    # hueso expuesto en la frente derecha
    bone_pts = [(61, 56), (65, 51), (71, 50), (76, 53), (79, 60), (77, 66), (71, 69), (65, 67), (62, 62)]
    bone_t = np.clip(N2 * 0.7 + N3 * 0.3, 0, 1)
    bone_base = color_field(BONE, bone_t)
    d.polygon(P(bone_pts), fill=(40, 20, 14, 255))
    bone_layer = shade(poly_mask(bone_pts), bone_base, blur=1.8, k=3.2, lo=0.62, hi=1.15)
    d.line(P([(66, 53), (68, 58), (66, 63)]), fill=(96, 80, 52, 255), width=S // 2)
    # grietas, venas y costuras
    for pts in [[(40, 50), (37, 58), (40, 64), (35, 72)], [(58, 46), (61, 54), (57, 60)], [(26, 82), (30, 88), (27, 95)],
                [(52, 70), (55, 74), (53, 78)]]:
        d.line(P(pts), fill=(8, 26, 14, 255), width=int(1.4 * S))
    for sx, sy in [(20, 90), (74, 70)]:
        for dx, dy in ((-3, -3), (3, -3)):
            d.line(P([(sx + dx, sy + dy), (sx - dx, sy - dy)]), fill=(10, 18, 10, 255), width=int(1.3 * S))
        d.line(P([(sx - 4, sy), (sx + 4, sy)]), fill=(210, 190, 150, 255), width=S // 2)
    # agujeros de carne podrida
    for cx, cy, r in [(46, 64, 2), (30, 56, 1.5), (62, 76, 1.6), (22, 74, 1.2)]:
        d.ellipse([(cx - r) * S, (cy - r) * S, (cx + r) * S, (cy + r) * S], fill=(94, 18, 32, 255))
    head_img = Image.new('RGBA', (PW, PH), (0, 0, 0, 0))
    shaded = shade(head, np.asarray(img.convert('RGB'), dtype=float), blur=4.2, k=3.0, lo=0.40, hi=1.22)
    head_img.alpha_composite(shaded)
    head_img.alpha_composite(bone_layer)
    hd = ImageDraw.Draw(head_img)
    hd.line(P(bone_pts + [bone_pts[0]]), fill=(52, 36, 20, 255), width=int(0.9 * S))
    # cicatrices diagonales y sangre seca
    for pts in [[(20, 84), (34, 96)], [(22, 80), (36, 92)], [(60, 82), (72, 90)]]:
        hd.line(P(pts), fill=(120, 20, 34, 255), width=int(1.2 * S))
        hd.line([(x, y - S) for x, y in P(pts)], fill=(210, 120, 120, 200), width=S // 3)
    for x0, ln in [(18, 14), (30, 9), (52, 12), (70, 16), (80, 8)]:
        hd.line(P([(x0, 52), (x0 + 0.5, 52 + ln)]), fill=(100, 14, 28, 230), width=int(1.1 * S))
    return head, head_img

HEAD_MASK, HEAD_IMG = build_static()

def draw_wheel(img, cx, cy, r):
    """Rueda de la frente: sectores verde oscuro + rojo (antes arcoiris con morado)."""
    d = ImageDraw.Draw(img)
    cols = [(8, 62, 22), (22, 120, 40), (12, 86, 30), (196, 26, 34), (30, 146, 48), (8, 52, 20), (160, 14, 28), (18, 104, 36)]
    for k, c in enumerate(cols):
        d.pieslice([(cx - r) * S, (cy - r) * S, (cx + r) * S, (cy + r) * S], -90 + k * 45, -45 + k * 45, fill=c + (255,))
    d.ellipse([(cx - r - 1.8) * S, (cy - r - 1.8) * S, (cx + r + 1.8) * S, (cy + r + 1.8) * S], outline=(236, 176, 40, 255), width=int(1.6 * S))
    d.ellipse([(cx - r - 2.8) * S, (cy - r - 2.8) * S, (cx + r + 2.8) * S, (cy + r + 2.8) * S], outline=(30, 16, 4, 255), width=int(0.9 * S))
    d.ellipse([(cx - r) * S, (cy - r) * S, (cx + r) * S, (cy + r) * S], outline=(8, 24, 12, 255), width=int(0.9 * S))
    d.ellipse([(cx - 1.6) * S, (cy - 1.6) * S, (cx + 1.6) * S, (cy + 1.6) * S], fill=(255, 226, 110, 255))

def draw_frame(i):
    t = i / FRAMES
    opened = 0.5 - 0.5 * math.cos(2 * math.pi * t)
    jaw_dy = 2.0 + opened * 12.0
    pulse = math.sin(2 * math.pi * t * 2)
    img = Image.new('RGBA', (PW, PH), (0, 0, 0, 0))

    # --- cerebro (latido leve) ---
    bm = ell_mask(47, 36, 33 + pulse * 0.5, 27 + pulse * 0.6)
    t_b = np.clip(N3 * 0.5 + N2 * 0.5, 0, 1)
    brain_base = color_field(BRAIN, t_b)
    bi = Image.fromarray(brain_base.astype('uint8'), 'RGB').convert('RGBA')
    bd = ImageDraw.Draw(bi)
    rnd = random.Random(5)
    for _ in range(34):
        cx, cy, r = rnd.uniform(18, 76), rnd.uniform(14, 54), rnd.uniform(3, 6)
        bd.arc([(cx - r) * S, (cy - r) * S, (cx + r) * S, (cy + r) * S], rnd.randint(0, 360), rnd.randint(0, 360) + 140,
               fill=(96, 14, 36, 255), width=int(1.3 * S))
    bd.line(P([(47, 12), (45, 24), (49, 36), (46, 52)]), fill=(80, 10, 30, 255), width=int(1.8 * S))
    img.alpha_composite(shade(bm, np.asarray(bi.convert('RGB'), dtype=float), blur=3.4, k=2.4, lo=0.50, hi=1.30))

    # --- craneo ---
    img.alpha_composite(HEAD_IMG)
    d = ImageDraw.Draw(img)

    # borde de piel desgarrada en el corte (musculo oscuro)
    cut = [(8, 56), (14, 52), (20, 54), (27, 48), (34, 50), (42, 45), (50, 47), (58, 41), (66, 43), (74, 36), (84, 38), (88, 44)]
    d.line(P(cut), fill=(96, 18, 34, 255), width=int(2.2 * S))
    d.line([(x, y - 1.5 * S) for x, y in P(cut)], fill=(26, 70, 32, 255), width=int(1.3 * S))

    # --- cuencas, ojos rojos furiosos, nariz ---
    for (x0, x1, left) in [(14, 41, True), (55, 82, False)]:
        brow_in, brow_out = (66, 56) if left else (56, 66)
        sock = [(x0, brow_in + 3), (x1, brow_in + 9) if left else (x1, brow_in + 3)]
        cx0 = (x0 + x1) / 2
        sm = ell_mask(cx0, 76, 14.5, 11.5)
        brow = poly_mask([(x0 - 6, 50), (x1 + 6, 50), (x1 + 6, 70 if not left else 62), (x0 - 6, 62 if not left else 70)])
        sm = ImageChops.subtract(sm, brow)
        ring = sm.filter(ImageFilter.MaxFilter(int(2.2 * S) | 1))
        dark = Image.new('RGBA', (PW, PH), (40, 8, 14, 255)); dark.putalpha(ring)
        img.alpha_composite(dark)
        dark2 = Image.new('RGBA', (PW, PH), (8, 1, 4, 255)); dark2.putalpha(sm)
        img.alpha_composite(dark2)
        d = ImageDraw.Draw(img)
        pts = [(x0, 62 if left else 70), (x1, 70 if left else 62)]
        ex = (x0 + x1) / 2 + (2 if left else -2)
        glow = 0.75 + 0.25 * pulse
        for rad, col in ((7.2, (110, 6, 10)), (5.6, (200, 20, 20)), (4.0, (255, 60, 40)), (2.0, (255, 220, 170))):
            rr = rad * (0.9 + 0.1 * glow)
            d.ellipse([(ex - rr) * S, (76 - rr * .8) * S, (ex + rr) * S, (76 + rr * .8) * S], fill=col + (255,))
        d.line(P(pts[:2]), fill=(60, 12, 18, 255), width=int(1.6 * S))
    d.polygon(P([(41, 80), (55, 80), (53, 96), (48, 91), (43, 96)]), fill=(8, 2, 6, 255))
    d.line(P([(41, 80), (43, 96), (48, 91), (53, 96), (55, 80)]), fill=(60, 14, 20, 255), width=S // 2)

    # --- rueda de la frente ---
    draw_wheel(img, 48, 61, 7.4)

    # --- boca ---
    jy = 98 + jaw_dy
    d.polygon(P([(24, 96), (72, 96), (70, jy + 8), (26, jy + 8)]), fill=(26, 4, 8, 255))
    jaw = [(20, jy), (76, jy), (73, jy + 15), (64, jy + 24), (48, jy + 27), (32, jy + 24), (23, jy + 15)]
    jm = poly_mask(jaw)
    jb = color_field(SKIN, np.clip(N1 * 0.6 + N2 * 0.4, 0, 1) * 1.1)
    jb = np.where((N1 > 0.66)[..., None], color_field(SKIN_ROT, N3), jb)
    img.alpha_composite(shade(jm, jb, blur=3.0, k=3.0, lo=0.42, hi=1.2))
    d = ImageDraw.Draw(img)
    # dientes inferiores
    for k in range(9):
        x = 26 + k * 5.0
        h = 7 - abs(k - 4) * 0.55
        d.polygon(P([(x, jy + 1), (x + 4, jy + 1), (x + 2, jy - h)]), fill=(232, 226, 196, 255), outline=(120, 108, 78, 255))
    # lengua ondulante (sale por la derecha-abajo)
    n = 30
    length = 18 + 10 * opened
    path = []
    for j in range(n):
        u = j / (n - 1)
        wave = math.sin(2 * math.pi * (2 * t - u * 1.25)) * (3.5 + 7.5 * u)
        path.append((44 + 22 * u + wave * 0.45, jy - 3 + length * u + wave * 0.85))
    tg = Image.new('L', (PW, PH), 0)
    td = ImageDraw.Draw(tg)
    for j, (x, y) in enumerate(path):
        u = j / (n - 1); r = 6.6 - 2.8 * u
        td.ellipse([(x - r) * S, (y - r) * S, (x + r) * S, (y + r) * S], fill=255)
    tb = np.zeros((PH, PW, 3)); tb[:] = (214, 80, 104)
    tongue = shade(tg, tb, blur=2.0, k=3.4, lo=0.55, hi=1.35)
    img.alpha_composite(tongue)
    d = ImageDraw.Draw(img)
    d.line(P(path[3:-3]), fill=(138, 36, 62, 255), width=int(1.1 * S))
    hx = [(x - 1.8, y - 1.8) for x, y in path[2:-5]]
    d.line(P(hx), fill=(250, 170, 180, 255), width=int(1.2 * S))
    # dientes superiores
    for k in range(10):
        x = 24 + k * 4.9
        h = 8 + (1.6 if k % 2 == 0 else 0)
        d.polygon(P([(x, 95), (x + 4.4, 95), (x + 2.2, 95 + h)]), fill=(238, 232, 204, 255), outline=(120, 108, 78, 255))
    # baba verde oscuro goteando (animada)
    for sx, by, ph in [(24, 80, 0.0), (72, 82, 0.35), (16, 92, 0.6), (80, 96, 0.15), (34, jy + 24, 0.8), (62, jy + 24, 0.45)]:
        ln = 6 + 7 * (0.5 + 0.5 * math.sin(2 * math.pi * (t + ph)))
        d.rounded_rectangle([(sx - 1) * S, by * S, (sx + 1) * S, (by + ln) * S], radius=S, fill=(40, 130, 36, 255))
        d.ellipse([(sx - 2) * S, (by + ln - 1.4) * S, (sx + 2) * S, (by + ln + 2.6) * S], fill=(60, 170, 50, 255))

    # --- a pixel art: alpha duro + contorno ---
    small = img.filter(ImageFilter.GaussianBlur(S / 2.6)).resize((W, H), Image.BOX)
    arr = np.asarray(small)
    a = arr[..., 3] > 120
    rgb = arr[..., :3].copy()
    pad = np.pad(a, 1)
    edge = (~a) & (pad[:-2, 1:-1] | pad[2:, 1:-1] | pad[1:-1, :-2] | pad[1:-1, 2:])
    return rgb, a, edge

def build_sheet():
    frames = [draw_frame(i) for i in range(FRAMES)]
    # paleta compartida para que no parpadee entre frames
    mont = np.concatenate([f[0] for f in frames], axis=0)
    pal_img = Image.fromarray(mont, 'RGB').quantize(56, method=Image.Quantize.MEDIANCUT)
    sheet = Image.new('RGBA', (W * COLS, H * (FRAMES // COLS)), (0, 0, 0, 0))
    for i, (rgb, a, edge) in enumerate(frames):
        q = np.asarray(Image.fromarray(rgb, 'RGB').quantize(palette=pal_img, dither=Image.Dither.NONE).convert('RGB'))
        out = np.zeros((H, W, 4), dtype='uint8')
        out[a, :3] = q[a]; out[a, 3] = 255
        out[edge, :3] = (6, 20, 10); out[edge, 3] = 255
        sheet.paste(Image.fromarray(out, 'RGBA'), ((i % COLS) * W, (i // COLS) * H))
    return sheet

if __name__ == '__main__':
    sheet = build_sheet()
    sheet.save(sys.argv[1])
    if len(sys.argv) > 2:
        prev = Image.new('RGBA', (sheet.width * 3, sheet.height * 3), (12, 11, 18, 255))
        prev.alpha_composite(sheet.resize((sheet.width * 3, sheet.height * 3), Image.NEAREST))
        prev.save(sys.argv[2])
