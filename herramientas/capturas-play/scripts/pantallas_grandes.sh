#!/usr/bin/env bash
# Tablet y plegable en el Realme, con pantalla virtual y resultado elegido.
#   T=/carpeta/temporal bash pantallas_grandes.sh es|en ["t10 t7 p11 p43 p1016"]
# Deja varias candidatas por escena en $T. Al terminar: bash pantallas_grandes.sh restaurar
export MSYS_NO_PATHCONV=1; L=$1; A=${ADB:-D:/DEV/sdk/platform-tools/adb.exe}; S=${S:-98f28f4a}; P=com.rolesencia.diceroller.debug
cd "$(dirname "$0")" || exit 1
if [ "$L" = restaurar ]; then  # pantalla virtual fuera e idioma del sistema
  $A -s $S shell "am force-stop $P; settings delete global overlay_display_devices"
  $A -s $S shell cmd locale set-app-locales $P --locales '""'; exit; fi
: "${T:?falta T, la carpeta temporal (ruta D:/...)}"
if [ $L = en ]; then export IDIOMA=en; LOC=en-US; else LOC=es-AR; fi
$A -s $S shell cmd locale set-app-locales $P --locales $LOC
pant(){ $A -s $S shell "am force-stop $P; settings delete global overlay_display_devices; sleep 1; settings put global overlay_display_devices $1; sleep 3" >/dev/null
  export PANTALLA=$($A -s $S shell cmd display get-displays | grep -oE 'Display id [0-9]+' | tail -1 | grep -oE '[0-9]+')
  $A -s $S shell am start --display $PANTALLA -n $P/com.rolesencia.diceroller.MainActivity >/dev/null; sleep 6; echo "== $1 pantalla $PANTALLA $SECONDS s"; }
rein(){ $A -s $S shell "am force-stop $P; sleep 1; am start --display $PANTALLA -n $P/com.rolesencia.diceroller.MainActivity" >/dev/null; sleep 5; }
esc(){ [ -n "$2" ] && rein; python dd.py sistema $S "$1"; python dd.py torre $S "$2"; python dd.py skin $S "$3"; }
tir(){ python dd.py lanzar $S $T/$L-$1.png --max 1 --espera 5 --candidatas ${2:-3}; }
oro(){ esc "d20 contra dificultad" "Castillo de piedra" "Oro"; python dd.py tirada $S --mod 5 --dif 15 --modo Normal; python dd.py dados $S d4 d6 d8 d10 d12; python dd.py fijar $S d20=17 d4=3 d6=5 d8=6 d10=7 d12=9; tir $1; }
leg(){ esc "Dado Legendario (d12)" "$2" "Dado Legendario"; python dd.py fijar $S dL=10 d6=5; tir $1 4; }
d10(){ python dd.py fijar $S d10=10 d10=10 d10=8 d10=3 d10=7 d10=5; }
fate(){ python dd.py fijar $S dF=0; }
for f in ${2:-t10 t7 p11 p43 p1016}; do case $f in
t10) pant 2560x1440/288; python dd.py torre $S "Caja de cuero"; python dd.py sistema $S "Fate (4dF)"; python dd.py skin $S "Marfil"; fate; tir x 1; rein; python dd.py sistema $S "Pool de d6, hits con 5–6"; tir x 1; python dd.py sistema $S "Pool de d10 con dados de riesgo"; d10; tir x 1; python dd.py historial $S; python dd.py captura $S $T/$L-t10-04.png;;
t7) pant 1920x1080/288; esc "d20 contra dificultad" "Bandeja" "Dado Legendario"; python dd.py tirada $S --mod 5 --dif 15 --modo Ventaja; python dd.py fijar $S d20=8 d20=20; tir t7-01 4; python dd.py tirada $S --modo Normal
  python - <<PY
import sys; sys.argv=['x']
from comun import *
d=Dispositivo("$S"); d.a_principal(); d.abrir("|Dados y sets","Set"); d.abrir("Set","+ Crear set",exacto=True); W,H=d.tamano(); d.deslizar(W//2,int(H*.6),W//2,int(H*.12)); d.captura("$T/$L-t7-03.png")
PY
  esc "Pool de d6, hits con 5–6" "Torre de madera" "Rojo"; python dd.py fijar $S d6=6 d6=5 d6=5 d6=3 d6=1 d6=4 d6=2 d6=6; tir t7-02
  leg t7-04 "Castillo de piedra";;
p11) pant 1840x1840/420; oro p-01;;
p43) pant 2208x1656/420; esc "Pool de d10 con dados de riesgo" "Torre de madera" "Marfil"; d10; tir p-02 4;;
p1016) pant 1080x1728/420; esc "Fate (4dF)" "Caja de cuero" "Blanco"; fate; tir p-03 4;;
esac; done; echo FIN $SECONDS s
