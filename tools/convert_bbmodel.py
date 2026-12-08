#!/usr/bin/env python3
"""Convierte los .bbmodel de misiones a recursos del mod.

  informe_militar.bbmodel          -> modelo de item (assets/vidas/models/item/informe_mision.json) + textura
  maquina_informes_animada.bbmodel -> modelo estatico en reposo (para el icono / particulas),
                                      textura y datos de animacion (assets/vidas/machine/maquina_informes.json)
                                      que usa MissionMachineRenderer.

uso: convert_bbmodel.py <informe.bbmodel | - para no regenerarlo> <maquina.bbmodel> <carpeta src/main/resources>
"""
import base64, json, os, sys

informe, maquina, res = sys.argv[1:4]
A = os.path.join(res, "assets", "vidas")


def png(d, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(base64.b64decode(d["textures"][0]["source"].split(",")[1]))


def dump(o, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(o, f, indent=1, ensure_ascii=False)


def r(v):
    return round(v, 4)


def java_elements(d, elems, off=(8, 0, 8), rot_of=None):
    """elementos de bbmodel -> elementos de modelo Java (uv en 0..16)."""
    rw, rh = d["resolution"]["width"], d["resolution"]["height"]
    out = []
    for e in elems:
        o = {"name": e["name"],
             "from": [r(e["from"][i] + off[i]) for i in range(3)],
             "to": [r(e["to"][i] + off[i]) for i in range(3)],
             "faces": {}}
        for f, fd in e["faces"].items():
            u = fd["uv"]
            o["faces"][f] = {"uv": [r(u[0] * 16 / rw), r(u[1] * 16 / rh), r(u[2] * 16 / rw), r(u[3] * 16 / rh)], "texture": "#0"}
        rot = e.get("rotation")
        if rot and any(rot):
            ax = [i for i in range(3) if rot[i]][0]
            og = e.get("origin", [8, 8, 8])
            o["rotation"] = {"origin": [r(og[i] + off[i]) for i in range(3)], "axis": "xyz"[ax], "angle": rot[ax]}
        if rot_of and e["uuid"] in rot_of:
            ax, ang, og = rot_of[e["uuid"]]
            o["rotation"] = {"origin": [r(og[i] + off[i]) for i in range(3)], "axis": ax, "angle": ang}
        out.append(o)
    return out


# ------------------------------------------------------------------ informe (item)
if informe != "-":
    d = json.load(open(informe))
    png(d, os.path.join(A, "textures/item/informe_militar.png"))
    disp = d.get("display", {})
    dump({"textures": {"0": "vidas:item/informe_militar", "particle": "vidas:item/informe_militar"},
          "gui_light": "front",
          "elements": java_elements(d, d["elements"], off=(0, 0, 0)),
          "display": disp}, os.path.join(A, "models/item/informe_mision.json"))

# ------------------------------------------------------------------ maquina
d = json.load(open(maquina))
png(d, os.path.join(A, "textures/block/maquina_informes.png"))
by_uuid = {e["uuid"]: e for e in d["elements"]}
rw, rh = d["resolution"]["width"], d["resolution"]["height"]
groups_by_uuid = {}


def node(g):
    n = {"name": g["name"], "origin": g["origin"], "cubes": [], "children": []}
    groups_by_uuid[g["uuid"]] = n["name"]
    for c in g["children"]:
        if isinstance(c, dict):
            n["children"].append(node(c))
        else:
            e = by_uuid[c]
            assert not any(e.get("rotation") or [0]), e["name"]
            n["cubes"].append({"name": e["name"], "from": e["from"], "to": e["to"],
                               "uv": {f: fd["uv"] for f, fd in e["faces"].items()}})
    return n


roots, loose = [], []
for c in d["outliner"]:
    if isinstance(c, dict):
        roots.append(node(c))
    else:
        e = by_uuid[c]
        loose.append({"name": e["name"], "from": e["from"], "to": e["to"], "uv": {f: fd["uv"] for f, fd in e["faces"].items()}})
if loose:
    roots.insert(0, {"name": "_root", "origin": [0, 0, 0], "cubes": loose, "children": []})

anims = {}
for a in d["animations"]:
    tracks = {}
    for k, an in a["animators"].items():
        nm = groups_by_uuid.get(k)
        if not nm:
            continue
        for kf in an["keyframes"]:
            p = kf["data_points"][0]
            tracks.setdefault(nm, {}).setdefault(kf["channel"], []).append(
                {"t": kf["time"], "v": [float(p["x"]), float(p["y"]), float(p["z"])]})
    for nm in tracks:
        for ch in tracks[nm]:
            tracks[nm][ch].sort(key=lambda x: x["t"])
    anims[a["name"].split(".")[-1]] = {"length": a["length"], "loop": a["loop"] == "loop", "tracks": tracks}

dump({"texW": rw, "texH": rh, "nodes": roots, "anims": anims}, os.path.join(A, "machine/maquina_informes.json"))

# modelo estatico en reposo (frame 0 de "reposo"): sin humo ni luces apagadas; la aguja a -45 (maximo de Java)
rest = anims["reposo"]["tracks"]


def rest_scale(nm):
    s = rest.get(nm, {}).get("scale")
    return s[0]["v"][0] if s else 1.0


skip, rot_of, elems = set(), {}, []


def walk(n, hidden):
    h = hidden or rest_scale(n["name"]) < 0.1 or n["name"].startswith("humo")
    for c in n["cubes"]:
        if h:
            continue
        e = next(x for x in d["elements"] if x["name"] == c["name"])
        elems.append(e)
        if n["name"] == "aguja":
            rot_of[e["uuid"]] = ("z", -45, n["origin"])
    for ch in n["children"]:
        walk(ch, h)


for rt in roots:
    walk(rt, False)
# Java solo admite coordenadas de -16 a 32: un modelo mas grande que un bloque se encoge solo para el icono
k = min(1.0, 16.0 / max(e["to"][0] - e["from"][0] for e in elems))
elems = [dict(e, **{key: [v * k for v in e[key]] for key in ("from", "to", "origin") if key in e}) for e in elems]
rot_of = {u: (ax, ang, [v * k for v in og]) for u, (ax, ang, og) in rot_of.items()}
dump({"textures": {"0": "vidas:block/maquina_informes", "particle": "vidas:block/maquina_informes"},
      "texture_size": [rw, rh],
      "elements": java_elements(d, elems, rot_of=rot_of),
      "display": {"gui": {"rotation": [30, 225, 0], "scale": [0.6, 0.6, 0.6]},
                  "ground": {"scale": [0.4, 0.4, 0.4]},
                  "fixed": {"scale": [0.5, 0.5, 0.5]},
                  "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.35, 0.35, 0.35]},
                  "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.4, 0.4, 0.4]}}},
     os.path.join(A, "models/block/maquina_informes.json"))
print("ok", len(elems), "elementos estaticos")
