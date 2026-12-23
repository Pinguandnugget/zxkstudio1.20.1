#!/usr/bin/env python3
"""Convierte el .bbmodel del Pozo de los Deseos a recursos del mod y dibuja el icono del item (requiere Pillow).

uso: convert_pozo.py <altar_deseos.bbmodel> <carpeta src/main/resources>
"""
import base64, io, json, math, os, sys

from PIL import Image, ImageDraw

src, res = sys.argv[1:3]
A = os.path.join(res, "assets", "vidas")
d = json.load(open(src, encoding="utf-8"))
by_uuid = {e["uuid"]: e for e in d["elements"]}
rw, rh = d["resolution"]["width"], d["resolution"]["height"]
names = {}


def cube(e):
    c = {"from": e["from"], "to": e["to"],
         "uv": {f: fd["uv"] for f, fd in e["faces"].items() if fd.get("texture") is not None}}
    if any(e.get("rotation") or []):
        c["origin"], c["rotation"] = e.get("origin", [0, 0, 0]), e["rotation"]
    return c


def node(g):
    names[g["uuid"]] = g["name"]
    return {"name": g["name"], "origin": g.get("origin", [0, 0, 0]), "rotation": g.get("rotation", [0, 0, 0]),
            "cubes": [cube(by_uuid[c]) for c in g["children"] if not isinstance(c, dict)],
            "children": [node(c) for c in g["children"] if isinstance(c, dict)]}


roots = [node(g) for g in d["outliner"]]
anims = {}
for a in d["animations"]:
    tracks = {}
    for uuid, an in a["animators"].items():
        for kf in an["keyframes"]:
            p = kf["data_points"][0]
            tracks.setdefault(names[uuid], {}).setdefault(kf["channel"], []).append(
                {"t": kf["time"], "v": [float(p[k]) for k in "xyz"], "smooth": kf["interpolation"] == "catmullrom"})
    for channels in tracks.values():
        for keys in channels.values():
            keys.sort(key=lambda k: k["t"])
    anims[a["name"]] = {"length": a["length"], "tracks": tracks}

png = base64.b64decode(d["textures"][0]["source"].split(",")[1])
for sub in ("pozo", "textures/block", "textures/item"):
    os.makedirs(os.path.join(A, sub), exist_ok=True)
open(os.path.join(A, "textures/block/pozo_deseos.png"), "wb").write(png)
with open(os.path.join(A, "pozo/pozo_deseos.json"), "w", encoding="utf-8") as f:
    json.dump({"texW": rw, "texH": rh, "nodes": roots, "anims": anims}, f, separators=(",", ":"))

# ------------------------------------------------------------------ icono: vista isometrica en reposo (sin humo ni suelo)
tex = Image.open(io.BytesIO(png)).convert("RGBA")


def rotate(p, origin, rot):
    x, y, z = (p[i] - origin[i] for i in range(3))
    rx, ry, rz = (math.radians(v) for v in rot)
    y, z = y * math.cos(rx) - z * math.sin(rx), y * math.sin(rx) + z * math.cos(rx)
    x, z = x * math.cos(ry) + z * math.sin(ry), -x * math.sin(ry) + z * math.cos(ry)
    x, y = x * math.cos(rz) - y * math.sin(rz), x * math.sin(rz) + y * math.cos(rz)
    return [x + origin[0], y + origin[1], z + origin[2]]


ICON_NODES = {"pozo", "base", "runas", "agua", "pedestal", "cristal", "pilares", "faroles", "farol1", "farol2", "farol3", "farol4"}
quads = []


def walk(n, chain):
    if n["name"] not in ICON_NODES:
        return
    chain = [(n["origin"], n["rotation"])] + chain
    for c in n["cubes"]:
        (x1, y1, z1), (x2, y2, z2) = c["from"], c["to"]
        faces = {"up": [(x1, y2, z1), (x2, y2, z1), (x2, y2, z2), (x1, y2, z2)],
                 "down": [(x1, y1, z2), (x2, y1, z2), (x2, y1, z1), (x1, y1, z1)],
                 "north": [(x2, y2, z1), (x1, y2, z1), (x1, y1, z1), (x2, y1, z1)],
                 "south": [(x1, y2, z2), (x2, y2, z2), (x2, y1, z2), (x1, y1, z2)],
                 "east": [(x2, y2, z2), (x2, y2, z1), (x2, y1, z1), (x2, y1, z2)],
                 "west": [(x1, y2, z1), (x1, y2, z2), (x1, y1, z2), (x1, y1, z1)]}
        for f, pts in faces.items():
            if f not in c["uv"]:
                continue
            if "rotation" in c:
                pts = [rotate(p, c["origin"], c["rotation"]) for p in pts]
            for origin, rot in chain:
                pts = [rotate(p, origin, rot) for p in pts]
            # camara isometrica
            cam = [rotate(rotate(p, (0, 0, 0), (0, 45, 0)), (0, 0, 0), (30, 0, 0)) for p in pts]
            u = c["uv"][f]
            px = tex.getpixel((min(int((u[0] + u[2]) / 2 * tex.width / rw), tex.width - 1),
                               min(int((u[1] + u[3]) / 2 * tex.height / rh), tex.height - 1)))
            if px[3]:
                shade = {"up": 1.0, "north": 0.8, "south": 0.8, "down": 0.5}.get(f, 0.65)
                quads.append((sum(p[2] for p in cam) / 4, [(p[0], p[1]) for p in cam],
                              tuple(int(v * shade) for v in px[:3]) + (255,)))
    for ch in n["children"]:
        walk(ch, chain)


for rt in roots:
    walk(rt, [])
xs = [p[0] for q in quads for p in q[1]]
ys = [p[1] for q in quads for p in q[1]]
size = 1024
k = size * 0.96 / max(max(xs) - min(xs), max(ys) - min(ys))
cx, cy = (max(xs) + min(xs)) / 2, (max(ys) + min(ys)) / 2
img = Image.new("RGBA", (size, size))
draw = ImageDraw.Draw(img)
for _, pts, col in sorted(quads, key=lambda q: q[0]):
    draw.polygon([(size / 2 + (x - cx) * k, size / 2 - (y - cy) * k) for x, y in pts], fill=col)
if len(sys.argv) > 3:
    img.save(sys.argv[3])
img.resize((64, 64), Image.LANCZOS).save(os.path.join(A, "textures/item/pozo_deseos.png"))
print("ok", len(d["elements"]), "cubos")
