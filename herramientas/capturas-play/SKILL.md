---
name: capturas-play
description: Rehace las capturas de la ficha de Google Play de Dado Dice (celular, tablet 7" y 10", plegable) por adb, con el teléfono y el emulador redimensionable, y las valida contra los requisitos de Play. Usala cuando cambie la interfaz, una skin o una torre y haya que regenerar las capturas de la tienda, o cuando pidan capturas, screenshots o imágenes para la ficha.
---

# Capturas de la ficha de Play

Todo se hace por adb sobre la build **debug** (`com.rolesencia.diceroller.debug`), sin tocar el código.
Las escenas se arman tocando por texto (volcado de `uiautomator`) y se tira en bucle hasta que la
pantalla muestre el resultado buscado. Salida en `store_assets/` (no entra al repo: está en `.gitignore`).

**No subir nada a Play Console, no generar el AAB, no hacer commit** salvo que lo pidan.

## Antes de empezar

- adb: `D:/DEV/sdk/platform-tools/adb.exe` (o la variable `ADB`). Python con Pillow.
- Scripts: `herramientas/capturas-play/scripts/` (`dd.py` arma escenas, `final.py` escala,
  `validar.py` valida y hace hojas de contacto). Correrlos desde esa carpeta. `python dd.py -h` lista todo.
- La build debug instalada y al día. Si hay que compilar: `JAVA_HOME="/e/Aplicaciones/Android/Android Studio1/jbr"`,
  `GRADLE_USER_HOME='D:\Gradle'`, `./gradlew.bat installDebug --offline`. **Nunca** `bundleRelease`.
- En la app (Ajustes): **Simular Pro** encendido (sección DEBUG), **Pantalla completa** encendida,
  **Enviar las tiradas a Discord** apagado (así no aparece ningún webhook).
- Ahorrar: mirar solo las `*_prev.jpg` reducidas que deja `dd.py lanzar/captura`, no las PNG enteras.

## Dispositivos y tamaños

| Carpeta | Dónde | Preparación | Captura | Final |
|---|---|---|---|---|
| `celular` | Realme (`98f28f4a`), 1240×2772 físico | Pantalla virtual de 1240×2480 a densidad 517 (384 dp, la app se arma en 1:2); ver abajo | 1240×2480 | `final.py … 1200 2400` |
| `tablet-10` | Emulador | `wm size 2560x1440` + `wm density 180` (1422×800 dp) | 2560×1440 | igual |
| `tablet-7` | Emulador | `wm size 1920x1080` + `wm density 288` (1067×600 dp) | 1920×1080 | igual |
| `plegable` 1:1 | Emulador | `wm size 1840x1840` + `wm density 420` | 1840×1840 | igual |
| `plegable` 4:3 | Emulador | `wm size 2208x1656` + `wm density 420` | 2208×1656 | igual |
| `plegable` 10:16 (exterior) | Emulador | `wm size 1080x1728` + `wm density 420` | 1080×1728 | igual |

- **Realme: pantalla virtual, nunca `wm size`.** El 12/12/2026, después de usar `wm size`, el panel quedó
  dibujando solo la mitad izquierda hasta reiniciar (causa probable, no confirmada). La densidad 620 es un
  ajuste del usuario: **no** correr `wm density reset`.
  1. `adb -s S shell settings put global overlay_display_devices 1240x2480/517`
  2. Buscar el id nuevo: `adb -s S shell cmd display get-displays`.
  3. Abrir la app ahí: `am start --display <id> -n com.rolesencia.diceroller.debug/com.rolesencia.diceroller.MainActivity`.
  4. `export PANTALLA=<id>` antes de usar `dd.py`: toques, volcado y captura van a esa pantalla.
  5. Al terminar: `settings delete global overlay_display_devices`.
  Con otro tamaño y densidad sirve también para tablet y plegable, sin emulador.
- **Emulador:** AVD `Resizable_Experimental` (API 36). Arrancarlo en segundo plano:
  `/d/DEV/sdk/emulator/emulator.exe -avd Resizable_Experimental -no-snapshot-save -no-boot-anim -gpu host`.
  Instalar `app/build/outputs/apk/debug/app-debug.apk` y poner la app en español:
  `adb -s emulator-5554 shell cmd locale set-app-locales com.rolesencia.diceroller.debug --locales es-AR`.
  En un emulador nuevo, activar Simular Pro (`dd.py toca emulator-5554 "|Ajustes"` y el interruptor).
  Al terminar: `wm size reset`, `wm density reset`, `adb -s emulator-5554 emu kill`.
- Tras cada `wm size` (emulador), esperar ~4 s a que la app se reacomode.
- En tablet conviene **horizontal**: en pantallas verticales anchas (9:16 de tablet, 3:4 de plegable)
  la cámara de la mesa se acerca demasiado (dados gigantes, paredes fuera de cuadro).

## Escenas

`S` es el serial (`98f28f4a` o `emulator-5554`). Cambiar de sistema reinicia la mesa y la tirada:
el orden es **sistema → torre → skin → tirada → dados → lanzar**.

| Escena | Sistema | Torre | Skin | Tirada / dados | `--hasta` |
|---|---|---|---|---|---|
| 01 d20 ventaja 20 natural | `d20 contra dificultad` | `Bandeja` | `Dado Legendario` | `--mod 5 --dif 15 --modo Ventaja` | `"d20, 2 en la mesa, salió (20,\|[0-9]+, 20\.)"` |
| 02 torre castillo oro | `d20 contra dificultad` | `Castillo de piedra` | `Oro` | `--mod 5 --dif 15`; `dados S d4 d6 d8 d10 d12` | `"Éxito"` |
| 03 pool d10 crítico madera | `Pool de d10 con dados de riesgo` | `Torre de madera` | `Marfil` | la sugerida | `"Crítico"` |
| 04 torre madera pool d6 | `Pool de d6, hits con 5–6` | `Torre de madera` | `Rojo` | la sugerida | `"[3-9] hits"` |
| 05 fate caja de cuero | `Fate (4dF)` | `Caja de cuero` | `Blanco` | la sugerida | `"Éxito"` |
| 06 dado legendario | `Dado Legendario (d12)` | `Castillo de piedra` | `Dado Legendario` | la sugerida | `"xito legendario"` |
| 07 creador de skins | — | — | — | `dd.py creador S` y `dd.py captura` | — |
| 08 historial | — | — | — | antes, 4–5 tiradas de sistemas distintos; `dd.py historial S` y `dd.py captura` | — |

Ejemplo (escena 03 en el celular):

```bash
S=98f28f4a; T=/ruta/temporal
python dd.py sistema $S "Pool de d10 con dados de riesgo"
python dd.py torre   $S "Torre de madera"
python dd.py skin    $S "Marfil"
python dd.py lanzar  $S $T/c03.png --hasta "Crítico" --max 60
# mirar $T/c03_prev.jpg; si sirve:
python final.py $T/c03.png ../../../store_assets/celular/03-pool-d10-critico-madera.png 1200 2400
```

Tiempos: un crítico de d10 o un 20 natural con ventaja salen en 10–30 tiradas (~6 s cada una).

**Historial (08):** queda mejor si arriba hay resultados variados y no diez fallos seguidos. Antes de
abrirlo, tirar una vez en 4–5 sistemas distintos (`--max 1`, sin `--hasta`), y si algún fallo queda
arriba, tirar de nuevo ese sistema.

**Elección por formato** (lo que quedó bien en diciembre de 2026):
- Tablet 10" (horizontal): 02 castillo oro, 06 legendario en `Caja de cuero`, 08 historial.
- Tablet 7" (horizontal): 01, 04, la hoja de sets (`dd.py skin` abre la hoja; capturar antes de elegir) y 06.
- Plegable: 1:1 = 02, 4:3 = 03, 10:16 = 05; opcional un extra.

## Requisitos de Play y validación

- Celular: 2–8, lados 320–3840, el lado largo no más del doble del corto.
- Tablet 7" y 10": 2–8, 16:9 o 9:16, lados 320–3840 (≥1080 de lado corto para destacar).
- Plegable: 3–8, lados 960–3840; obligatorias 1:1 y 4:3 desplegadas y 10:16 exterior;
  extras en 4:3, 3:4, 16:10, 10:16, 1:1, 16:9 o 9:16.
- Todas PNG/JPEG de hasta 8 MB.

```bash
python validar.py ../../../store_assets
```

Imprime la tabla de cumplimiento (debe terminar en `TODO CUMPLE`) y deja una hoja de contactos por
formato en `store_assets/hojas-de-contacto/`. Revisar esas hojas, no las imágenes una por una.

## Al terminar

1. Restaurar: Realme `settings delete global overlay_display_devices` y confirmar que `wm size` solo muestra el físico; emulador `wm size reset`,
   `wm density reset` y `emu kill`.
2. Contar crashes: `adb -s S logcat -d -b crash | grep -c diceroller` (limpiar antes con `logcat -c -b crash`).
3. Reportar la tabla de cumplimiento, las escenas flojas y lo que se vea mal por el tamaño, con captura.
   No arreglar el código sin avisar.

## Trampas conocidas

- **BACK de más sale de la app.** `dd.py` usa `principal` (cierra hojas hasta ver "Sistema de juego:").
- **Las hojas se mueven después del primer toque**: nunca reusar coordenadas; `dd.py` vuelve a volcar.
- **En pantallas anchas la hoja es angosta**: deslizar fuera de ella la cierra (`dd.py` desliza en el centro).
- **`screencap` del emulador** escribe un aviso de "Multiple displays" antes del PNG; `comun.py` lo corta.
- **El emulador a veces arranca roto** (al volcar la UI se cuelga, o `dumpsys window` responde
  `DEAD_OBJECT`): `emu kill` y arrancarlo en frío con `-no-snapshot`. Si sale "System UI isn't
  responding", `dd.py toca S Wait --exacto`.
- **El emulador puede perder la build debug** entre arranques (queda solo la release):
  si `monkey` dice "No activities found", reinstalar el APK y volver a poner el idioma y Simular Pro.
- **Sin Simular Pro** el creador muestra candados en los estilos Pro y algunas skins/torres no se pueden usar.
- **Toques que se pierden** justo después de cerrar una hoja: `dd.py` espera a que se abra lo pedido
  y reintenta; `lanzar` compara la pantalla antes y después y vuelve a tocar si no cambió.
- **"Set" vs "Dados y sets"**: buscar "Set" exacto, si no se toca el botón equivocado.
- **El chip de Historial** a veces no abre tocando su content-desc; tocar el texto "Historial".
- Con el teléfono a 320 dp, los títulos largos del historial se cortan ("¡Éxito par…").
