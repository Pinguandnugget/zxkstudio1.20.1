#!/usr/bin/env python3
"""Convierte diente.bbmodel y diente_de_oro.bbmodel (formato Java Block de Blockbench) a modelos de item del mod.

uso: convert_dientes.py <diente.bbmodel> <diente_de_oro.bbmodel> <carpeta src/main/resources>
"""
import base64, json, os, sys

diente, oro, res = sys.argv[1:4]
A = os.path.join(res, "assets", "vidas")


def r(v):
    return round(v, 4)


def convert(path, name):
    d = json.load(open(path, encoding="utf-8"))
    rw, rh = d["resolution"]["width"], d["resolution"]["height"]
    elements = []
    for e in d["elements"]:
        faces = {}
        for f, fd in e["faces"].items():
            if fd.get("texture") is None:
                continue
            u = fd["uv"]
            faces[f] = {"uv": [r(u[0] * 16 / rw), r(u[1] * 16 / rh), r(u[2] * 16 / rw), r(u[3] * 16 / rh)], "texture": "#0"}
        elements.append({"name": e["name"], "from": [r(v) for v in e["from"]], "to": [r(v) for v in e["to"]], "faces": faces})
    model = {"textures": {"0": "vidas:item/diente_texturas", "particle": "vidas:item/diente_texturas"},
             "gui_light": "front", "elements": elements, "display": d["display"]}
    os.makedirs(os.path.join(A, "models/item"), exist_ok=True)
    with open(os.path.join(A, "models/item", name + ".json"), "w", encoding="utf-8") as f:
        json.dump(model, f, indent=1, ensure_ascii=False)
    return d


d = convert(diente, "diente")
convert(oro, "diente_de_oro")
os.makedirs(os.path.join(A, "textures/item"), exist_ok=True)
with open(os.path.join(A, "textures/item/diente_texturas.png"), "wb") as f:
    f.write(base64.b64decode(d["textures"][0]["source"].split(",")[1]))
print("ok")
