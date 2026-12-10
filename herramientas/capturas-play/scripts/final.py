"""final.py ENTRADA.png SALIDA.png ANCHO ALTO -> escala (LANCZOS) al tamaño final y guarda PNG optimizado."""
import sys
from PIL import Image
im = Image.open(sys.argv[1]).convert("RGB")
w, h = int(sys.argv[3]), int(sys.argv[4])
if abs(im.width / im.height - w / h) > 0.01:
    sys.exit(f"la relación no coincide: {im.size} vs {w}x{h}")
if im.size != (w, h):
    im = im.resize((w, h), Image.LANCZOS)
im.save(sys.argv[2], optimize=True)
print(sys.argv[2], im.size)
