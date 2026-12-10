"""Control de Dado Dice por adb para armar escenas de captura. Uso: python dd.py COMANDO SERIAL [args]

  lista    SERIAL                      textos visibles con su centro (C = clickeable)
  toca     SERIAL TEXTO [--exacto]     toca el primer nodo que contiene TEXTO ('|' adelante = content-desc)
  principal SERIAL                     cierra hojas con BACK hasta la pantalla principal
  sistema  SERIAL "Fate (4dF)"         elige el sistema de juego (nombre exacto de la lista)
  torre    SERIAL "Castillo de piedra" Bandeja | Torre de madera | Castillo de piedra | Caja de cuero
  skin     SERIAL "Oro"                elige la skin/set por su nombre y toca Usar
  tirada   SERIAL [--mod 5] [--dif 15] [--modo Normal|Ventaja|Desventaja]
  dados    SERIAL d4 d6 d8 ...         agrega un dado de cada tipo nombrado
  quitar   SERIAL d6 [N]               quita N dados de ese tipo (pulsación larga)
  lanzar   SERIAL SALIDA.png [--hasta REGEX] [--max 40] [--espera 6]
                                       tira hasta que la UI coincida con REGEX y captura
  captura  SERIAL SALIDA.png           captura + vista previa reducida (SALIDA_prev.jpg)
  historial SERIAL                     abre el historial y lo expande
  creador  SERIAL                      abre Dados y sets > Set > + Crear set
"""
import argparse, re, sys, time
from comun import Dispositivo, vista_previa


def cmd_lista(d, a):
    for lab, x, y in d.volcar():
        print(f"{x:5d},{y:5d}  {lab[:80]}")


def cmd_toca(d, a):
    sys.exit(0 if d.tocar_texto(a.texto, a.exacto) else 1)


def cmd_principal(d, a):
    sys.exit(0 if d.a_principal() else 1)


def abrir_hoja_y_buscar(d, abrir, objetivo, titulo):
    """Abre una hoja con el nodo `abrir`, la expande y busca `objetivo` (exacto) bajando y luego subiendo.
    Desliza en el centro horizontal: en pantallas anchas la hoja es angosta y tocar fuera la cierra."""
    W, H = d.tamano()
    if not d.abrir(abrir, titulo):
        return False
    d.deslizar(W // 2, int(H * .6), W // 2, int(H * .12))
    prev = None
    for sentido in ("baja", "sube"):
        for _ in range(12):
            nodos = d.volcar()
            if titulo and not d.buscar(titulo, True, nodos):
                print("se cerró la hoja"); return False
            hit = [e for e in nodos if e[0].lower() == objetivo.lower() and H * .08 < e[2] < H * .9]
            if hit:
                print("->", hit[0][0]); d.tocar(hit[0][1], hit[0][2], 1.5); return True
            if nodos == prev:
                break
            prev = nodos
            if sentido == "baja":
                d.deslizar(W // 2, int(H * .75), W // 2, int(H * .40))
            else:
                d.deslizar(W // 2, int(H * .45), W // 2, int(H * .75))
    print("NO ENCONTRADO:", objetivo); return False


def cmd_sistema(d, a):
    d.a_principal()
    sys.exit(0 if abrir_hoja_y_buscar(d, "|Sistema de juego:", a.nombre, "Sistema de juego") else 1)


def cmd_torre(d, a):
    d.a_principal()
    ok = d.abrir("|Dónde se lanza", a.nombre) and d.tocar_texto(a.nombre, exacto=True, espera=2)
    sys.exit(0 if ok else 1)


def cmd_skin(d, a):
    d.a_principal()
    W, H = d.tamano()
    # "Set" es el botón al pie del riel de dados; "+ Crear set" aparece cuando abrió la hoja de sets
    if not (d.abrir("|Dados y sets", "Set") and d.abrir("Set", "+ Crear set", exacto=True)):
        sys.exit(1)
    prev = None
    for _ in range(16):
        nodos = d.volcar()
        hit = [e for e in nodos if e[0] == a.nombre and e[2] < H * .85]
        if hit:
            d.tocar(hit[0][1], hit[0][2], 1.2); break
        if nodos == prev:
            print("NO ENCONTRADO:", a.nombre); sys.exit(1)
        prev = nodos
        d.deslizar(W // 2, int(H * .72), W // 2, int(H * .40), 400)
    d.tocar_texto("Usar", espera=1.5)  # si ya estaba en uso no hay botón Usar: no pasa nada
    d.a_principal()
    print("-> skin", a.nombre)


def valor_en_fila(nodos, campo):
    """Valor de una fila de la hoja Tirada: el texto que está entre los botones 'restar 1' y 'sumar 1'.
    Se elige por posición porque el valor puede ser '+5', igual que el texto del botón 'sumar 5'."""
    menos = [e for e in nodos if e[0] == f"|{campo}: restar 1"]
    mas = [e for e in nodos if e[0] == f"|{campo}: sumar 1"]
    if not menos or not mas:
        return None
    x1, x2, y = menos[0][1], mas[0][1], mas[0][2]
    for lab, x, yy in nodos:
        if abs(yy - y) < 15 and x1 < x < x2 and not lab.startswith("|"):
            return lab
    return None


def ajustar(d, campo, objetivo):
    """Lleva Modificador o Dificultad al valor pedido tocando ±5/±1 y releyendo cada vez
    (la hoja se mueve después del primer toque: no se reusan coordenadas)."""
    for _ in range(25):
        nodos = d.volcar()
        v = valor_en_fila(nodos, campo)
        actual = None if v in (None, "—") else int(v.replace("+", "").replace("−", "-"))
        if actual == objetivo:
            print(f"{campo} = {objetivo}"); return True
        if actual is None:
            paso = "sumar 5"
        else:
            dif = objetivo - actual
            paso = ("sumar " if dif > 0 else "restar ") + ("5" if abs(dif) >= 5 else "1")
        r = d.buscar(f"|{campo}: {paso}", True, nodos)
        if not r:
            print("no está el botón", campo, paso); return False
        d.tocar(r[1], r[2], 0.8)
    return False


def cmd_tirada(d, a):
    d.a_principal()
    if not d.abrir("|Tirada:", "|Modificador: sumar 1"):
        sys.exit(1)
    if a.mod is not None:
        ajustar(d, "Modificador", a.mod)
    if a.dif is not None:
        ajustar(d, "Dificultad", a.dif)
    if a.modo:
        d.tocar_texto(a.modo, exacto=True, espera=1)
    d.a_principal()
    print(d.buscar("|Tirada:")[0])


def cmd_dados(d, a):
    d.a_principal()
    for t in a.tipos:
        d.tocar_texto(f"|{t}, ", espera=0.6)
    print(d.buscar("|Dados y sets")[0])


def cmd_quitar(d, a):
    d.a_principal()
    for _ in range(a.n):
        r = d.buscar(f"|{a.tipo}, ")
        if not r or ", 0 en la mesa" in r[0]:
            break
        d.deslizar(r[1], r[2], r[1], r[2], 800, 0.6)
    print(d.buscar(f"|{a.tipo}, ")[0])


def cmd_lanzar(d, a):
    d.a_principal()
    l = d.buscar("LANZAR", True)
    if not l:
        print("no está LANZAR"); sys.exit(1)
    antes = [e[0] for e in d.volcar()]
    for i in range(a.max):
        # Si la pantalla no cambió, el toque se perdió (pasa justo después de cerrar una hoja): otra vez.
        for _ in range(3):
            d.tocar(l[1], l[2], a.espera)
            ahora = [e[0] for e in d.volcar()]
            if ahora != antes:
                break
            print("el toque no lanzó; reintento")
        antes = ahora
        etiquetas = " ## ".join(ahora)
        if not a.hasta or re.search(a.hasta, etiquetas):
            d.captura(a.salida); vista_previa(a.salida)
            print("OK en el intento", i + 1); return
    print("sin suerte en", a.max, "intentos"); sys.exit(1)


def cmd_captura(d, a):
    d.captura(a.salida); vista_previa(a.salida)


def cmd_historial(d, a):
    d.a_principal()
    # el texto del chip: tocar el content-desc a veces no abre la hoja
    if not d.abrir("Historial", "Borrar historial", exacto=True):
        sys.exit(1)
    h = d.buscar("|Controlador de arrastre")
    W, H = d.tamano()
    if h:
        d.deslizar(h[1], h[2], h[1], int(H * .05), 500, 1.5)


def cmd_creador(d, a):
    d.a_principal()
    if d.abrir("|Dados y sets", "Set") and d.abrir("Set", "+ Crear set", exacto=True):
        d.abrir("+ Crear set", "Guardar set", exacto=True)


p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
s = p.add_subparsers(dest="cmd", required=True)
def sub(nombre, *args):
    q = s.add_parser(nombre); q.add_argument("serial")
    for a in args:
        q.add_argument(*a[0], **a[1])
    return q
sub("lista"); sub("principal"); sub("historial"); sub("creador")
sub("toca", (["texto"], {}), (["--exacto"], dict(action="store_true")))
sub("sistema", (["nombre"], {})); sub("torre", (["nombre"], {})); sub("skin", (["nombre"], {}))
sub("tirada", (["--mod"], dict(type=int)), (["--dif"], dict(type=int)), (["--modo"], {}))
sub("dados", (["tipos"], dict(nargs="+")))
sub("quitar", (["tipo"], {}), (["n"], dict(type=int, nargs="?", default=1)))
sub("lanzar", (["salida"], {}), (["--hasta"], {}), (["--max"], dict(type=int, default=40)),
    (["--espera"], dict(type=float, default=6)))
sub("captura", (["salida"], {}))
a = p.parse_args()
globals()["cmd_" + a.cmd](Dispositivo(a.serial), a)
