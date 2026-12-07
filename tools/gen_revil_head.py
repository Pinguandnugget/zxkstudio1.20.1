"""Extrae del video "ruleta invoca zombi" la cabeza de zombie verde (24 frames limpios) y arma el spritesheet.

Cada frame se recorta, se reduce a 320x440 y se le calcula alpha quitando el fondo negro/rojizo.
Salida: revil_head.png (6 columnas x 4 filas, 1920x1760).
Uso: python3 gen_revil_head.py <video.mp4> <salida.png> [preview.png]"""
import subprocess, sys, tempfile, os
import numpy as np
from PIL import Image
from scipy import ndimage as ndi

CROP = (640, 160, 1280, 1040)            # x0, y0, x1, y1 (640x880 del frame 1920x1080)
FW, FH, COLS, ROWS = 320, 440, 6, 4
TIMES = [25.1 + 0.1 * i for i in range(8)] + [26.0] + [26.2 + 0.1 * i for i in range(15)]   # sin el parpadeo oscuro de 26.1 s


def grab(video, t, path):
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-ss", f"{t:.3f}", "-i", video, "-frames:v", "1", path], check=True)
    return np.array(Image.open(path).convert("RGB"))


def alpha_mask(rgb):
    mx = rgb.max(axis=2).astype(float)
    m = mx > 34
    m = ndi.binary_closing(m, structure=np.ones((9, 9)))
    m = ndi.binary_fill_holes(m)
    lab, n = ndi.label(m)
    if n > 1:                                                       # solo el componente grande (la cabeza)
        sizes = ndi.sum(m, lab, range(1, n + 1))
        m = lab == (1 + int(np.argmax(sizes)))
    a = ndi.gaussian_filter(m.astype(float), 2.0)
    return np.clip(a * 1.15 - 0.05, 0, 1)


def main():
    video, out = sys.argv[1], sys.argv[2]
    tmp = tempfile.mkdtemp()
    sheet = Image.new("RGBA", (FW * COLS, FH * ROWS), (0, 0, 0, 0))
    for i, t in enumerate(TIMES):
        rgb = grab(video, t, os.path.join(tmp, "f.png"))[CROP[1]:CROP[3], CROP[0]:CROP[2]]
        a = alpha_mask(rgb)
        rgba = np.dstack([rgb, (a * 255).astype("uint8")]).astype("uint8")
        im = Image.fromarray(rgba, "RGBA").resize((FW, FH), Image.LANCZOS)
        sheet.paste(im, ((i % COLS) * FW, (i // COLS) * FH))
    sheet.save(out)
    with open(out + ".mcmeta", "w") as f:
        f.write('{"texture":{"blur":true}}')
    if len(sys.argv) > 3:
        bg = Image.new("RGBA", sheet.size, (60, 20, 90, 255))
        bg.alpha_composite(sheet)
        bg.save(sys.argv[3])
    print("ok", sheet.size)


if __name__ == "__main__":
    main()
