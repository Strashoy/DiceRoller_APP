"""Funciones compartidas: adb, volcado de la UI (uiautomator), toques por texto y capturas.
La ruta de adb sale de la variable ADB o, si no está, de D:/DEV/sdk/platform-tools/adb.exe."""
import os, re, subprocess, sys, time

ADB = os.environ.get("ADB", r"D:/DEV/sdk/platform-tools/adb.exe")
sys.stdout.reconfigure(encoding="utf-8")

# Con la app en inglés (IDIOMA=en) cada etiqueta leída se pasa al español: las escenas y las
# búsquedas se escriben una sola vez. Los textos salen de values/ y values-en/strings.xml.
INGLES = os.environ.get("IDIOMA") == "en"
EXACTAS = {
    "Game system": "Sistema de juego", "Skin": "Set", "+ Create skin": "+ Crear set", "✓ Use": "✓ Usar",
    "Save skin": "Guardar set", "ROLL": "LANZAR", "History": "Historial", "Clear history": "Borrar historial",
    "|Drag handle": "|Controlador de arrastre", "Advantage": "Ventaja", "|Settings": "|Ajustes", "Settings": "Ajustes",
    "Simulate Pro": "Simular Pro", "Tray": "Bandeja", "Wooden tower": "Torre de madera",
    "Stone castle": "Castillo de piedra", "Leather box": "Caja de cuero",
    "d20 vs difficulty": "d20 contra dificultad", "d10 pool with risk dice": "Pool de d10 con dados de riesgo",
    "d6 pool, hits on 5–6": "Pool de d6, hits con 5–6", "Legendary Die (d12)": "Dado Legendario (d12)",
    "Gold": "Oro", "Ocean": "Océano", "Ivory": "Marfil", "Red": "Rojo", "White": "Blanco", "Legendary Die": "Dado Legendario",
    "Preset result": "Resultado predeterminado", "Random values": "Valores sorteados al azar",
    "Chosen values (tap a die to change it)": "Valores elegidos (tocá un dado para cambiarlo)",
    "Legendary success!": "¡Éxito legendario!", "Success": "Éxito", "Critical!": "¡Crítico!",
}
PARTES = [
    (r"^\|Game system:", "|Sistema de juego:"), (r"^\|Where you roll:", "|Dónde se lanza:"),
    (r"^\|Dice and skins:", "|Dados y sets:"), (r"^\|Roll:", "|Tirada:"), (r"^\|Modifier:", "|Modificador:"),
    (r"^\|Difficulty:", "|Dificultad:"), (r": plus (\d)", r": sumar \1"), (r": minus (\d)", r": restar \1"),
    (r" on the table", " en la mesa"), (r", rolled ", ", salió "),
]


def al_espanol(lab):
    if lab in EXACTAS:
        return EXACTAS[lab]
    for a, b in PARTES:
        lab = re.sub(a, b, lab)
    return lab


# PANTALLA=<displayId> usa una pantalla virtual (ver SKILL.md): no toca el tamaño del panel del teléfono.
PANTALLA = os.environ.get("PANTALLA")


class Dispositivo:
    def __init__(self, serial):
        self.serial = serial
        self.entrada = ["input"] + (["-d", PANTALLA] if PANTALLA else [])

    def adb(self, *a):
        return subprocess.run([ADB, "-s", self.serial, *a], capture_output=True).stdout

    def sh(self, *a):
        return self.adb("shell", *a).decode("utf-8", "replace")

    def tamano(self):
        """(ancho, alto) lógicos: el override de `wm size` si hay, si no el físico."""
        if PANTALLA:
            m = re.search(r"Display id %s:.*?real (\d+) x (\d+)" % PANTALLA, self.sh("cmd", "display", "get-displays"))
            return int(m.group(1)), int(m.group(2))
        w, h = self.sh("wm", "size").split()[-1].split("x")
        return int(w), int(h)

    def volcar(self):
        """Lista de (etiqueta, x, y). El text va tal cual; el content-desc va como '|desc'."""
        self.sh("uiautomator", "dump", *(["--windows"] if PANTALLA else []), "/sdcard/ui.xml")
        x = self.adb("exec-out", "cat", "/sdcard/ui.xml").decode("utf-8", "replace")
        if PANTALLA:
            x = (x.split(f'<display id="{PANTALLA}">') + [""])[1].split("</display>")[0]
        out = []
        for m in re.finditer(r"<node [^>]*>", x):
            n = m.group(0)
            t = re.search(r' text="([^"]*)"', n).group(1)
            d = re.search(r' content-desc="([^"]*)"', n).group(1)
            a, b, c, e = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n).groups())
            for lab in ([t] if t else []) + (["|" + d] if d else []):
                out.append((al_espanol(lab) if INGLES else lab, (a + c) // 2, (b + e) // 2))
        return out

    def interruptores(self):
        """Centros (x, y) de los interruptores en pantalla."""
        self.volcar()
        x = self.adb("exec-out", "cat", "/sdcard/ui.xml").decode("utf-8", "replace")
        if PANTALLA:
            x = (x.split(f'<display id="{PANTALLA}">') + [""])[1].split("</display>")[0]
        return [((a + c) // 2, (b + e) // 2) for a, b, c, e in (
            map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n).groups())
            for n in re.findall(r"<node [^>]*>", x) if 'checkable="true"' in n)]

    def buscar(self, texto, exacto=False, nodos=None):
        nodos = self.volcar() if nodos is None else nodos
        q = texto.lower()
        for lab, x, y in nodos:
            if (lab.lower() == q) if exacto else (q in lab.lower()):
                return lab, x, y
        return None

    def tocar(self, x, y, espera=0.0):
        self.sh(*self.entrada, "tap", str(x), str(y))
        time.sleep(espera)

    def tocar_texto(self, texto, exacto=False, espera=1.2):
        r = self.buscar(texto, exacto)
        if not r:
            print("NO ENCONTRADO:", texto)
            return False
        print("->", r[0][:60])
        self.tocar(r[1], r[2], espera)
        return True

    def abrir(self, texto, espera_ver, exacto=False, plazo=6.0, intentos=2):
        """Toca `texto` y espera hasta `plazo` s a que aparezca `espera_ver` (exacto).
        Si no aparece, vuelve a tocar: en el emulador las hojas tardan y a veces el toque se pierde."""
        for _ in range(intentos):
            r = self.buscar(texto, exacto)
            if not r:
                if self.buscar(espera_ver, True):
                    return True
                print("NO ENCONTRADO:", texto)
                return False
            print("->", r[0][:60])
            self.tocar(r[1], r[2])
            fin = time.time() + plazo
            while time.time() < fin:
                time.sleep(0.8)
                if self.buscar(espera_ver, True):
                    time.sleep(0.6)  # que termine la animación
                    return True
        print("no se abrió:", espera_ver)
        return False

    def deslizar(self, x1, y1, x2, y2, ms=350, espera=0.9):
        self.sh(*self.entrada, "swipe", str(x1), str(y1), str(x2), str(y2), str(ms))
        time.sleep(espera)

    def atras(self, espera=1.0):
        self.sh(*self.entrada, "keyevent", "BACK")
        time.sleep(espera)

    def captura(self, ruta):
        """PNG de la pantalla. El emulador redimensionable escribe un aviso antes del PNG: se corta."""
        extra = []
        if PANTALLA:
            ids = re.findall(r"Display (\d+) \(Virtual", self.sh("dumpsys", "SurfaceFlinger", "--display-id"))
            extra = ["-d", ids[-1]]
        b = self.adb("exec-out", "screencap", *extra, "-p")
        open(ruta, "wb").write(b[b.index(b"\x89PNG"):])

    def en_principal(self, nodos=None):
        return self.buscar("|Sistema de juego:", nodos=nodos) is not None

    def a_principal(self, max_atras=3):
        """Cierra hojas con BACK hasta ver la pantalla principal (sin salir de la app)."""
        for _ in range(max_atras + 1):
            nodos = self.volcar()
            # Con el panel de dados abierto la principal se sigue leyendo detrás: "Set" es su botón al pie.
            if self.en_principal(nodos) and not self.buscar("Set", True, nodos):
                return True
            self.atras()
        print("no se llegó a la pantalla principal")
        return False


def vista_previa(ruta_png, ruta_jpg=None, lado=900):
    """JPEG reducido para mirar sin gastar: ruta_png -> *_prev.jpg."""
    from PIL import Image
    ruta_jpg = ruta_jpg or os.path.splitext(ruta_png)[0] + "_prev.jpg"
    im = Image.open(ruta_png).convert("RGB")
    tam = im.size
    im.thumbnail((lado, lado))
    im.save(ruta_jpg, quality=70)
    print("captura", tam, "->", ruta_jpg)
    return ruta_jpg
