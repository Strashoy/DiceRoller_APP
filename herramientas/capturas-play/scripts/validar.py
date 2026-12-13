"""validar.py CARPETA_store_assets -> tabla de cumplimiento de Play + hojas de contacto reducidas por formato."""
import os, sys
from PIL import Image, ImageDraw, ImageFont
raiz = sys.argv[1]
MB8 = 8 * 1024 * 1024
R = lambda a, b: a / b
REGLAS = {
    "celular":  dict(lado=(320, 3840), ratios=None, cant=(2, 8)),
    "tablet-7": dict(lado=(320, 3840), ratios={"16:9": R(16, 9), "9:16": R(9, 16)}, cant=(2, 8)),
    "tablet-10": dict(lado=(320, 3840), ratios={"16:9": R(16, 9), "9:16": R(9, 16)}, cant=(2, 8)),
    "plegable": dict(lado=(960, 3840), ratios={"1:1": 1, "4:3": R(4, 3), "3:4": R(3, 4), "16:10": R(16, 10),
                     "10:16": R(10, 16), "16:9": R(16, 9), "9:16": R(9, 16)}, cant=(3, 8),
                     obligatorias=("1:1", "4:3", "10:16")),
}
def nombre_ratio(w, h, ratios):
    for k, v in ratios.items():
        if abs(w / h - v) / v < 0.01: return k
    return None
todo_ok = True
print(f"{'carpeta':10} {'archivo':48} {'px':>11} {'relación':>9} {'MB':>5}  ok")
# cada formato y, si existe, su versión en inglés (celular-en, tablet-7-en…)
con_ingles = [(c + x, r) for c, r in REGLAS.items() for x in ("", "-en") if not x or os.path.isdir(os.path.join(raiz, c + x))]
for carpeta, r in con_ingles:
    d = os.path.join(raiz, carpeta)
    archivos = sorted(f for f in os.listdir(d) if f.lower().endswith((".png", ".jpg", ".jpeg")))
    vistos = set(); imgs = []
    for f in archivos:
        p = os.path.join(d, f); im = Image.open(p); w, h = im.size; mb = os.path.getsize(p) / 1048576
        fallas = []
        if not (r["lado"][0] <= min(w, h) and max(w, h) <= r["lado"][1]): fallas.append("lados")
        if os.path.getsize(p) > MB8: fallas.append("peso")
        if r["ratios"]:
            rn = nombre_ratio(w, h, r["ratios"]); vistos.add(rn)
            if not rn: fallas.append("relación")
        else:
            rn = f"{w/h:.3f}"
            if max(w, h) > 2 * min(w, h): fallas.append("relación>2:1")
        if carpeta.startswith("tablet"):
            if min(w, h) < 1080: fallas.append("(aviso: lado corto <1080)")
        ok = not [x for x in fallas if not x.startswith("(")]
        todo_ok &= ok
        print(f"{carpeta:10} {f[:48]:48} {w:>5}x{h:<5} {rn:>9} {mb:5.2f}  {'SI' if ok else 'NO ' + ','.join(fallas)}")
        imgs.append((f, im.convert("RGB")))
    n = len(archivos); c = r["cant"]
    if not (c[0] <= n <= c[1]): print(f"  !! {carpeta}: {n} capturas, Play pide {c[0]}-{c[1]}"); todo_ok = False
    for ob in r.get("obligatorias", ()):
        if ob not in vistos: print(f"  !! {carpeta}: falta la obligatoria {ob}"); todo_ok = False
    # hoja de contacto: misma altura por fila
    H = 600; pad = 16; fuente = ImageFont.load_default(size=18)
    miniaturas = []
    for f, im in imgs:
        t = im.copy(); t.thumbnail((10000, H)); miniaturas.append((f, t))
    W = sum(t.width for _, t in miniaturas) + pad * (len(miniaturas) + 1)
    hoja = Image.new("RGB", (W, H + 2 * pad + 50), (24, 28, 36)); x = pad
    dr = ImageDraw.Draw(hoja)
    for f, t in miniaturas:
        hoja.paste(t, (x, pad)); dr.text((x, H + pad + 8), f"{f[:34]}\n{imgs[[a for a,_ in imgs].index(f)][1].size[0]}x{imgs[[a for a,_ in imgs].index(f)][1].size[1]}", fill=(230, 230, 230), font=fuente)
        x += t.width + pad
    os.makedirs(os.path.join(raiz, "hojas-de-contacto"), exist_ok=True)
    hoja.save(os.path.join(raiz, "hojas-de-contacto", f"{carpeta}.jpg"), quality=82)
print("\nTODO CUMPLE" if todo_ok else "\nHAY INCUMPLIMIENTOS")
