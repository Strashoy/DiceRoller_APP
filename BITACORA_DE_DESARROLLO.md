# Bitácora de desarrollo — Dice Roller

> Cómo se construyó la app, feature por feature, contado en el orden en que pasó: qué se quería,
> qué se intentó, qué salió mal, cómo se arregló y qué idea nueva salió de cada paso.
> Está pensada para alguien que quiere **aprender** (física de juegos, gráficos 3D a mano en
> Compose, diseño de reglas de rol) y no sólo usar el código.
>
> **Este documento se actualiza con cada feature nueva.** Al final hay una plantilla.

## Cómo leer este documento

Cada capítulo sigue la misma forma:

- **El pedido** — qué se quería lograr y por qué.
- **La solución** — la idea central, sin entrar en cada línea.
- **Problemas y soluciones** — lo que no funcionó a la primera. Es la parte más útil para aprender.
- **Lo que aprendimos** — la lección que se puede llevar a otros proyectos.
- **De acá salió…** — la idea o el pedido siguiente que nació de este capítulo.

Los documentos de referencia (qué hay hoy, sin la historia) siguen existiendo:

| Documento | Para qué sirve |
|---|---|
| [DICE_ROLLER_PLAN.md](DICE_ROLLER_PLAN.md) | Estructura del código, qué se reutilizó del proyecto anterior, mecánicas de juego investigadas y fuentes. |
| [MODOS_DE_DECISION.md](MODOS_DE_DECISION.md) | Física, garantías de resultado, los dos modos, latencia, sonido y torres. |
| [SKINS.md](SKINS.md) | Catálogo de skins, contraste de los números, creador y estilos. |
| [GUIA_UX_UI.md](GUIA_UX_UI.md) | Pautas de interfaz (ergonomía, normas de Android y Material, patrones de otras apps) y cómo se aplica cada una. |
| [INVESTIGACION_COMPETENCIA.md](INVESTIGACION_COMPETENCIA.md) | Apps de dados pagas, cómo se promocionan, sus patrones de interfaz e ideas todavía no implementadas. |
| **Esta bitácora** | La historia: por qué las cosas son como son. |

---

## Capítulo 1 · Punto de partida: del *Lanzador Dado Legendario* a *Dice Roller*

**El pedido.** Tomar como base una app anterior (un lanzador de un único dado legendario) y
convertirla en un lanzador de **muchos dados en 3D** que entienda las **reglas de distintos juegos
de rol**: "sólo cuentan los 10 en el d10", "2d6: 6 o menos falla, 7–9 éxito parcial, 10+ éxito",
ventaja y desventaja, etc. Investigar en internet las mecánicas reales y documentar qué se
reutiliza, qué se reemplaza por librerías y qué es nuevo.

**La solución.**

- **Reglas enchufables** (`SistemaReglas`, patrón *Strategy*): cada juego es una clase que sugiere
  el pool inicial, declara qué parámetros necesita y traduce los números en un veredicto. Agregar
  un juego = una clase + una línea en el catálogo. Hoy hay 17 mecánicas (D&D, PbtA, Blades, V5,
  Year Zero, Daggerheart, Cthulhu, Fate, Shadowrun…).
- **Dados con rol** (`RolDado.ESPECIAL`): un solo mecanismo cubre Hambre (V5), Estrés (Alien),
  Miedo (Daggerheart) y el d12 Legendario.
- **Dados explosivos** (10-again, regla del seis): el sistema pide relanzar ciertos dados y la
  tirada se encadena en rondas.
- Del proyecto anterior se reutilizó lo que ya funcionaba (splash, háptica, preferencias) y se
  reescribió lo que estaba pensado para un solo dado.

**Lo que aprendimos.** Separar **dominio** (reglas, Kotlin puro y testeable) de **presentación**
desde el primer día hizo posible todo lo que vino después: las reglas no saben nada de 3D y la
mesa 3D no sabe nada de reglas.

**De acá salió…** la pregunta central de la app: *¿quién decide el número de cada dado, la física
o el sorteo?*

---

## Capítulo 2 · Dos formas de decidir el número

**El pedido.** Dos modos, en apartados separados y elegibles:

1. **Física real con garantía de resultado**: los dados ruedan de verdad y el número es la cara
   que queda arriba, pero la tirada *siempre* termina con un resultado legible.
2. **Resultado predeterminado**: el número se sortea antes y la animación 3D tiene que terminar
   mostrando exactamente ese número. Medir si eso introduce una demora perceptible.

Y aprovechar las **65 grabaciones** de sonido que había.

**La solución.**

- **Motor físico propio** (`MotorFisicoPropio`): cuerpos rígidos con impulsos secuenciales (el
  método de Box2D), *warm starting*, corrección de Baumgarte, fricción de Coulomb y "sueño" de los
  dados quietos. Las mallas son las reales de cada dado (el d10 es un trapezoedro calculado).
- **Lector de caras** (`LectorCara`): se rota la normal de cada cara con la orientación final del
  dado y gana la más alineada con "arriba". El d4 se lee por abajo.
- **Modo predeterminado sin trampas visibles**: se simula la tirada completa antes de mostrarla
  (*pre-simulación*), se ve qué cara cayó y se aplica una **rotación de simetría** del poliedro
  (`Simetrias`) que deja al dado idéntico en forma pero con el número pedido arriba. La película
  grabada se reproduce con esa rotación: el movimiento es 100 % físico.
- **Garantías** (`SimulacionTirada`): contención, espera a que todos duerman, tratamiento de dados
  montados, temblores, límite de tiempo.
- **Sonido**: cada choque del motor genera un evento (impacto, roce, asentamiento) con velocidad y
  posición; un planificador elige toma, volumen, tono y paneo (detalle en MODOS_DE_DECISION §5).

**Problemas y soluciones.**

| Problema | Solución |
|---|---|
| ¿La pre-simulación demora el lanzamiento? | Se midió: hasta ~10 dados es casi imperceptible (13 ms en JVM con 10 d6); con 20–30 se nota (60–300 ms). Se dejaron anotadas formas de esconderla (pre-simular al apoyar el dedo). |
| La misma toma de sonido repetida suena "a máquina" | Bolsa aleatoria por banco, capas suave/fuerte por probabilidad, superposición en golpes fuertes, tono según tamaño del dado. Una tirada de 9 dados usó 48 de las 65 tomas. |
| La app se cerraba al vibrar | Faltaba el permiso `VIBRATE` en el manifiesto. |

**Lo que aprendimos.** Para "elegir" un resultado sin que se note, no hay que tocar la física:
alcanza con una **simetría** del objeto. Y medir la latencia con números concretos evita discutir
sobre sensaciones.

**De acá salió…** que, con muchos dados en pantalla, hacía falta una forma cómoda de agregarlos.

---

## Capítulo 3 · La solapa lateral con dados 3D

**El pedido.** Que los dados aparezcan al deslizar desde el borde derecho, como una solapa, de
arriba hacia abajo en orden ascendente, y que cada botón muestre **la forma 3D del dado**.
Después: el dado legendario debajo del dF y un botón (−) para quitar de a uno.

**La solución.** `SolapaDados` con `IconoDado3D`, que reutiliza el mismo pintor de la mesa con una
cámara fija: el ícono es literalmente el dado de la mesa.

**Problemas y soluciones.**

| Problema | Solución |
|---|---|
| El deslizamiento lo "robaba" el `verticalScroll` de la pantalla | Detectar el gesto con `awaitEachGesture` en la pasada *Initial* y consumirlo; exigir 80 dp de recorrido y 800 px/s para que un roce no abra nada. |

**Lo que aprendimos.** En Compose, cuando dos gestos compiten, el orden de las pasadas
(*Initial / Main / Final*) decide quién gana.

**De acá salió…** que, con muchos dados chocando, se notaron dados **superpuestos** y el pedido de
poder elegir **colores**.

---

## Capítulo 4 · Nunca superpuestos, y los primeros colores (skins)

**El pedido.** Que los dados no se superpongan nunca (ni al empezar, ni en el recorrido, ni al
final; sí pueden taparse por perspectiva). Un desplegable para elegir colores, un catálogo de
referencia de skins con números que contrasten, un creador de skins y la posibilidad de tomar una
imagen como referencia.

**La solución.**

- **Choques exactos con SAT** (teorema del eje separador): se prueban las normales de las caras de
  ambos dados y los productos cruz de sus aristas. Así se detecta también el cruce **arista contra
  arista**, que la prueba anterior ("¿algún vértice quedó adentro del otro?") no veía.
- **Proyección de posiciones**: después de cada sub-paso se separan directamente los pares que se
  meten más de 0,4 mm, sin agregar velocidad.
- **Skins**: catálogo por categorías; la tinta de los números se elige por **contraste WCAG**; si un
  color medio no contrasta con blanco ni con negro, el número lleva contorno.
- **Creador**: elige colores a mano o los extrae de una imagen (AndroidX Palette, Photo Picker).

**Problemas y soluciones.**

| Problema | Solución |
|---|---|
| Dados que se atravesaban por las aristas | SAT completo (caras + aristas) en `EjeSeparador`. |
| Colores intermedios (p. ej. "Atardecer") ilegibles con tinta blanca o negra | Contorno automático (`necesitaContorno`). |
| El emulador congelaba la interfaz del sistema (ANR) | Se pasó a probar en el **teléfono real** conectado, mucho más fiel. |

**Lo que aprendimos.** "No superponer" no es una sola técnica: es detección exacta + corrección de
posición + verificación final. Y la legibilidad de los números se puede **calcular** (contraste),
no adivinar.

**De acá salió…** el deseo de una forma más teatral de tirar: las **torres de dados**.

---

## Capítulo 5 · TowerDice: tres torres de dados

**El pedido.** Un modo distinto a la bandeja, con tres torres a partir de fotos reales: madera,
castillo de piedra y caja de cuero. Probarlas en el teléfono.

**La solución.** Cada torre es una lista de **piezas** (cajas orientadas) que el motor trata como
escenario fijo: paredes, rampas internas alternadas y una rampa de salida. El dibujo parte cada
cara en **baldosas** que se ordenan por profundidad junto con los dados (algoritmo del pintor),
para que un dado pueda pasar por delante o por detrás de una pared.

**Lo que aprendimos.** Con un motor propio, el escenario es "más cuerpos": las torres no
necesitaron física nueva, sólo piezas estáticas.

**De acá salió…** el primer problema serio: con muchos dados, las torres se **trababan**.

---

## Capítulo 6 · Muchos dados: puertas que se achican y rampas trabadas

**El pedido.** (1) En el castillo, con más dados, la "puerta inferior" se achicaba hasta
desaparecer. (2) Con 11 dados o más, quedaban en la última rampa y la tirada tardaba mucho.
Buscar una solución "elegante y coherente con la realidad". Además, implementar la hoja de ruta de
skins: bicolor, degradado, gema translúcida, metálico, mármol, purpurina, brillo nocturno, imagen
por cara, tipografías y skins por sistema de juego.

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| La puerta del castillo se achicaba con más dados | La bandeja crece con la cantidad de dados; el aro de piedra crece con ella y sus tramos terminaban delante de la puerta. | El aro **se abre siempre frente a la torre**: se omite todo tramo que tape la puerta o el pasillo de salida. |
| Con ≥11 dados se formaba un tapón en la boca | Todos entraban juntos y se apilaban en la salida. | **Vertido escalonado** (un dado cada 0,12 s), como al volcar un cubilete. |
| Los que salían quedaban en la puerta y frenaban a los de atrás | La rampa terminaba justo en la boca. | **Lengua de salida**: la rampa sigue 4 cm dentro de la bandeja y lanza a los dados lejos. |
| Un dado quieto dentro de la torre frenaba todo | — | **Golpecito a la torre**: si un dado queda quieto adentro, se le da un impulso hacia la salida, como haría un jugador. |
| Dados que no "se dormían" por temblores mínimos | El reposo se decidía con la velocidad instantánea. | Velocidades **promediadas** (media móvil exponencial) y más roce entre dados apilados. |
| Dados montados en un montón | — | Se relanzaban en el lugar más libre de la bandeja *(esto después se cambió: ver capítulo 8)*. |

Resultado de entonces: 15 dados en 3,6–4,5 s sin forzar ningún dado.

**Skins.** Se implementaron los diez estilos con un pintor que entiende de estilos (`PintorDados`):
el metal tiene reflejo especular, la gema es translúcida, el mármol tiene vetas fijas a la cara,
etc. El color "Cobre pulido" se aclaró porque no pasaba el test de contraste.

**Lo que aprendimos.** Los atascos se resolvieron imitando lo que hace una persona (verter de a
poco, golpear la torre), no con trucos invisibles. Esa idea de "que sea coherente con la realidad"
guió todo lo que vino después.

**De acá salió…** el repositorio en GitHub (privado, `DiceRoller_APP`) y una crítica clave: el
relanzamiento "al lugar más libre" no era natural.

---

## Capítulo 7 · (Infraestructura) Git y GitHub

Se inicializó el repositorio, se hizo el primer commit con todo y se publicó en GitHub como
repositorio privado. A partir de acá cada bloque de trabajo termina en un commit con un mensaje
que explica el *porqué*.

---

## Capítulo 8 · Basta de teletransportes: leer la cara respecto del apoyo

**El pedido.** "No me gusta que el dado que no queda dormido de repente aparezca en otro lado del
tablero. Es antinatural." Propuesta del usuario: aceptar los dados apoyados en una rampa,
reconociendo la cara de arriba por estar **paralela a la rampa**, usando el lector de caras que ya
existía.

**La solución.** El lector no cambió: sólo se le pasó **otra vertical**.

- El motor calcula, para cada dado, su **normal de apoyo**: la normal de la superficie que lo
  sostiene (piso, rampa o cara de otro dado).
- `LectorCara.leer(tipo, orientación, arriba)` lee la cara respecto de esa normal. Un dado plano
  sobre una rampa es válido.
- Un dado realmente **montado** (sobre una arista o un vértice) recibe un **empujoncito en el
  lugar**; si persiste, se lo **acomoda donde está** (`asentarEnSitio`): se lo gira lo mínimo y se
  lo separa milímetros de lo que toca. Nunca se mueve de sitio.

**Problemas y soluciones.** Este capítulo es un buen ejemplo de **depurar con datos**: se
imprimió, para cada dado "mal apoyado", su posición, su normal de apoyo y su alineación.

| Problema | Lo que mostraron los datos | Solución |
|---|---|---|
| Con 20 dados: 142 empujones y 34 forzados en 10 tiradas | Dados **perfectamente planos** en el piso (alineación 0,9999) tenían una normal de apoyo inclinada. | La primera versión sumaba todos los contactos pesados por la fuerza; la **presión lateral** de los vecinos en un montón inclinaba la suma. Ahora se agrupan los contactos por "con quién" y gana la superficie contra la que el dado tiene **una cara más pareja**. |
| Aparecían como apoyo paredes o caras casi verticales | Normales con componente vertical 0,3–0,47. | Sólo cuentan superficies de **hasta 60°** de pendiente. |
| Un d4 trabado en una esquina no salía nunca | El empujón sólo se alejaba de los dados, no de las paredes; y un dado dormido no tiene contactos calculados. | El empujón busca vecinos **por cercanía** y también se aleja de las paredes. |
| Tiradas de 20 dados que llegaban al límite de tiempo | Dados planos que los vecinos seguían zarandeando y nunca se dormían. | Si en 1,5 s **ningún dado nuevo se durmió**, los que ya están planos se asientan ahí mismo y sólo los montados reciben empujón. |

Resultado: 15 dados en torre, 3,3–4 s de media sin acomodar ninguno; 20 dados, 5–5,7 s, sin llegar
nunca al límite. En el modo predeterminado la simetría sigue funcionando: la cara paralela al
apoyo es la pedida.

**Lo que aprendimos.** Antes de ajustar parámetros, **mirar los datos**: el error no estaba en los
empujones sino en la definición de "apoyo". Y una buena abstracción (el lector de caras) se
extiende cambiando una entrada, no reescribiéndola.

**De acá salió…** que, con dados apoyados en rampas y en montones, hacía falta **mirar el
resultado de cerca**.

---

## Capítulo 9 · La toma cenital del resultado

**El pedido.** Al terminar la tirada, que la cámara pase a vista **cenital** y haga zoom sobre los
dados; ya no importa ver toda la bandeja o la torre, sino leer bien las caras. Después: un toque
alterna entre la cenital y la vista general.

**La solución.** La cámara mezcla posición y objetivo entre la vista general y una casi cenital
(una pizca de inclinación conserva "arriba" = fondo de la mesa). El **encuadre** (escala y centro)
también se mezcla, así el zoom acompaña al movimiento sin saltos. Animación de 1,1 s al entrar y
0,5 s al salir.

**Problemas y soluciones.**

| Problema | Solución |
|---|---|
| Con dados muy desparramados a lo ancho se veía el vacío fuera de la mesa | El encuadre toma la **proporción del lienzo** y se mantiene **dentro del piso**. |
| Un solo dado ocupaba toda la pantalla | Tamaño mínimo del encuadre. |
| Las sombras se veían como un halo enorme desde arriba | Las sombras se vuelven redondas y más chicas a medida que la cámara se pone cenital. |
| Con dados explosivos el zoom empezaba y se cortaba | Sólo se acerca cuando no hay otra ronda en curso. |

**Lo que aprendimos.** Interpolar *parámetros de encuadre* además de la cámara da transiciones
mucho más naturales que interpolar sólo la posición.

**De acá salió…** una observación sobre el **color** de los dados en la vista cenital.

---

## Capítulo 10 · El color de la cara superior no debe cambiar con la cámara

**El pedido.** En la cenital, la cara superior "ganaba brillo" y un dado oscuro se veía gris.
Después apareció otro detalle: al elegir "Amatista" el dado se agregaba gris metálico. Y se pidió
**probar con distintas skins** si la diferencia era sólo de metálicos y gemas.

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| La cara de arriba se aclaraba en la cenital | El **reflejo especular** depende del ángulo de la cámara; mirando a plomo la cara superior quedaba justo en el reflejo. La luz difusa, en cambio, es fija al mundo. | En la cenital se apagan sólo los reflejos de las caras que miran arriba. Un primer intento llevó la cara al color base puro, y eso tampoco coincidía con la vista normal: lo correcto era conservar la luz difusa. |
| "Amatista" se agregaba como gris metálico | Con "skins del sistema de juego" activado, el dado nuevo recibía la skin sugerida para Blades aunque se hubiera elegido otra. | Elegir una skin a mano **desactiva** las del sistema. |
| ¿Afecta a otras skins? | — | Se extrajo la iluminación a una función pura (`Sombreado`) y un test recorre **las 79 skins** en 9 posiciones: sólo 5 metálicas y 4 gemas cambiaban (13–90 de 255); las otras 70, cero. |

**Lo que aprendimos.** Separar lo que depende del **mundo** (luz difusa) de lo que depende del
**observador** (reflejos) explica casi todos los "cambios de color raros" en 3D. Y sacar una
fórmula a una función pura permite probarla con todo el catálogo en milisegundos.

**De acá salió…** el pedido de darle **ambiente** a las torres.

---

## Capítulo 11 · Torres medievales: ambiente, luz y aberturas

**El pedido.** A partir de tres imágenes de referencia (una taberna iluminada con velas, un salón
con luces violeta y turquesa y una muralla de castillo en la niebla), dar un enfoque medieval: la
taberna inspira la torre de madera; las luces violetas, la iluminación del castillo y la caja de
cuero (y los colores del cuero); la muralla, un castillo muy temático. **Ventanas sólo en el
frente**, por donde se vea caer a los dados en parte, en vez de un frente simplemente abierto.

**La solución.**

- **Ambiente por torre**: fondo con degradado y resplandores, luz ambiente y principal de color,
  luces puntuales (velas, antorchas, focos desde abajo) y niebla que aclara lo alto. Como el
  escenario no se mueve, la luz se calcula **una sola vez** y no cuesta nada por cuadro.
- **Aparejo**: piedras, ladrillos y tablones trabados (hilera por medio), veta en la madera y musgo
  en la piedra, más cerca del suelo.
- **Aberturas** definidas en coordenadas de la cara: ventanas con arco (redondo o gótico) y
  parteluz, puerta en arco medida en X del mundo (abarca varias caras de la torre octogonal) y
  troneras. El hueco se recorta con operaciones de *path* (`Difference`), así se ve el interior.
- **La física no cambió**: la pared visible es decoración; la que choca es la misma de antes.

**Problemas y soluciones.** Casi todos fueron del **algoritmo del pintor**: ordenar por profundidad
funciona para piezas chicas, pero falla con piezas grandes o con adornos que sobresalen.

| Problema | Causa | Solución |
|---|---|---|
| La luz de velas y focos se veía en **cuadros** | La luz se calculaba en el centro de cada baldosa. | **Colores por vértice** (`Canvas.drawVertices`): la luz se interpola entre las esquinas. Necesita Android 10+; antes se usa un color por baldosa. |
| El marco de la puerta se estiraba en líneas negras enormes | La puerta abarca varias caras y cada una dibujaba el marco completo, proyectado en su propio plano. | Cada cara dibuja el marco **recortado a sí misma** (`clipPath`). |
| Un triángulo turquesa sobre el frente del cuero | Una cara **interior** de la torre se ordenaba delante de la pared exterior. | Las superficies interiores se ordenan como si estuvieran un poco más lejos. |
| Costuras que faltaban a medias | Una arista larga tiene una sola profundidad y las baldosas más cercanas la tapaban. | Las aristas se parten en **tramos cortos**, cada uno con su profundidad. |
| El ribete de la ventana se cortaba arriba | El adorno sobresale del hueco y la baldosa de arriba, más cercana, lo tapaba. | Cada adorno se ordena **detrás de todas las baldosas que pisa**. |
| Los cordones cruzados del frente de cuero "parecían un zapato" | Decisión de diseño. | Se propusieron siete alternativas; se eligió una **ventana de medio punto con ribete de cuero y doble pespunte dorado**. El hilo brilla algo más que el cuero para que se note con la luz tenue. |

**Lo que aprendimos.** El algoritmo del pintor es simple y rápido, pero cada vez que algo se
dibuja "de más" o "de menos" la pregunta es la misma: *¿con qué profundidad se está ordenando este
elemento, y qué otro elemento queda más cerca?* Partir en piezas chicas o mover la profundidad de
referencia resuelve casi todo. Y en diseño visual, **ofrecer opciones en texto antes de programar**
ahorra iteraciones.

---

## Capítulo 12 · La mesa a pantalla completa

**El pedido.** Primero se pidió investigar las apps de dados para rol que la gente paga y sus videos
promocionales. Con esa investigación, el pedido fue: "Fijate si podés incorporar una solución en base
a la investigación que hiciste". Antes, la mesa era un recuadro de 400 dp dentro de una página con
scroll, con todos los controles apilados debajo.

**De la investigación se tomó** una conclusión: en esas apps los dados son el protagonista y ocupan
la pantalla, los controles son pocos y están abajo, y el resultado se anuncia grande. El detalle
(apps, precios, tipos de video y patrones) está en
[INVESTIGACION_COMPETENCIA.md](INVESTIGACION_COMPETENCIA.md).

**La solución.**

- **Mesa a sangre** (`MesaDados3D` con `fillMaxSize`) y la interfaz **superpuesta** encima, sobre
  degradés oscuros que garantizan la lectura sin tapar la mesa con paneles opacos.
- **Área útil**: la cámara (`Camara.ajustar(…, x0, y0)`) encuadra la bandeja, la torre y la toma
  cenital del resultado **dentro del rectángulo que no tapan las barras**, medido con
  `onSizeChanged`. La profundidad de la bandeja sigue la proporción de esa área. El fondo (halo
  cálido para la bandeja, ambiente para las torres) se dibuja igual en toda la pantalla.
- **Arriba**: píldoras translúcidas con el **sistema de juego** y **dónde se lanza** (bandeja o torre,
  en un menú), y el engranaje de **ajustes**. Debajo, el **marcador**: el veredicto en 30 sp con el
  color de su nivel; antes de tirar, una pista de uso ("Deslizá el dedo sobre la mesa…").
- **Abajo, en la zona del pulgar**: una fila de fichas que se desplaza de costado (no se envuelve) y
  tres botones de 64 dp: **Tirada** (resume "+2 · CD 15 · Mayor" y abre los parámetros),
  **LANZAR** al centro y **Dados** (abre la solapa lateral).
- **Hojas inferiores** (`ModalBottomSheet`) en vez de diálogos y listas apiladas: *Sistema*,
  *Tirada* y *Ajustes* (modo de decisión con botones segmentados y su explicación, superficie,
  sonido, vibración y pantalla). Se cierran deslizando o con el "atrás" predictivo.
- **Modo inmersivo** de Android (`BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`), activable en Ajustes y
  guardado en DataStore: las barras del sistema se ocultan y vuelven un instante deslizando el borde.
- **Durante la tirada** los controles bajan a 25 % de opacidad y el marcador dice "Rodando…".
- **Accesibilidad**: el marcador es una región "viva" (TalkBack lee cada veredicto nuevo), todos los
  botones miden 48 dp o más y los íconos son vectores propios (Material Icons, Apache 2.0), sin sumar
  la librería de íconos.

**Pautas que se aplicaron.**

| Pauta | De dónde | Cómo quedó |
|---|---|---|
| Edge-to-edge y respetar *insets* (barras, recorte de cámara) | Android: *Display content edge-to-edge* | Mesa detrás de todo; barras con `WindowInsets.safeDrawing` |
| Modo inmersivo con barras transitorias para juegos | Android: *Hide system bars for immersive mode* | `ModoInmersivo`, opcional |
| Acciones frecuentes al alcance del pulgar | Material 3: *bottom app bar*, zona de alcance | LANZAR, Tirada y Dados abajo |
| Opciones secundarias en hojas inferiores | Material 3: *bottom sheets* | Sistema, Tirada, Ajustes |
| Todo gesto necesita un control visible | Material 3: *gestures* | Botón "Dados" además del deslizamiento desde el borde |
| Objetivos táctiles ≥ 48 dp | Material 3: *accessibility* | Píldoras 48 dp, botones inferiores 64 dp |
| Resultado protagonista, interfaz que se aparta | Investigación de competencia | Marcador grande; controles atenuados al rodar |

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| Con la mesa a pantalla completa, los dados del borde quedaban detrás de los botones | La cámara encuadraba el lienzo entero | Encuadre dentro del área útil medida (`areaUtil`) |
| La mesa "saltaba" al aparecer el veredicto | Un panel que crece cambia el área útil | Marcador de altura fija y fichas en una sola línea con scroll horizontal |
| Fuera de la bandeja se veía un color plano | Antes la mesa era un recuadro | Fondo con halo cálido en todo el lienzo |
| El deslizamiento desde el borde era la única forma de agregar dados | Gesto sin control visible | `SolapaDados(solicitudApertura)` abierto desde el botón "Dados" |

**Lo que aprendimos.** En una app donde el gráfico es el producto, la interfaz no se "pone debajo":
se superpone y **le avisa al gráfico qué parte de la pantalla tapa**. Medir las barras y pasarle ese
rectángulo a la cámara es poco código y evita toda la familia de "el dado quedó detrás del botón".

**Cómo se trabajó.** Este capítulo y el siguiente se hicieron desde claude.ai, en un entorno sin SDK
de Android y sin permiso de escritura en GitHub: no se pudo compilar, y los cambios se entregaron
como un parche (`git am`) que se aplicó a mano. Las capturas que acompañaron la propuesta eran
simulaciones en HTML, no capturas reales. Después de aplicar el parche, el proyecto **compiló y
pasaron los 60 tests**. Queda por probar en el teléfono: recorte de cámara, navegación por gestos y
la toma cenital con las barras visibles.

**De acá salió…** el pedido de sumar los atajos de interacción de esas mismas apps (capítulo 13).

---

## Capítulo 13 · Lo que hacen bien las otras apps de dados

**El pedido.** "Incorporá las mejores prácticas de UI e interacción del resto de las apps de dados."

**La solución.** Se tomaron los patrones que se repiten en varias apps pagas (cuáles y en qué apps:
[INVESTIGACION_COMPETENCIA.md](INVESTIGACION_COMPETENCIA.md) §3) y que encajan con una mesa a
pantalla completa:

| Atajo | Cómo quedó en Dice Roller |
|---|---|
| **Historial** de tiradas | Hoja "Historial": notación, valores, veredicto con su color y hace cuánto. Guarda las últimas 50 |
| **"Otra vez"** | Botón en cada entrada: restaura sistema, dados y parámetros, y lanza |
| **Tiradas guardadas** con nombre | Pestaña "Guardadas": "Espada larga" se guarda una vez y se lanza con un toque |
| **Notación de dados** (1d20 + 2d8 + 5) | En el marcador (antes de tirar), el historial y las guardadas |
| **Ventaja / desventaja de un gesto** | Mantener LANZAR: ventaja, desventaja o normal, y lanza. En D&D agrega o quita el segundo d20 solo. El botón avisa "con ventaja" |
| **Agitar para lanzar** | Acelerómetro: dos picos fuertes seguidos lanzan; 1,5 s de espera; desactivable |
| **Leer el resultado en voz alta** | TextToSpeech en español (rioplatense si el motor lo tiene), desactivado por defecto |
| **Deshacer** (pauta de Material: snackbar con acción) | Quitar un dado con pulsación larga muestra "Quitaste un d8 · Deshacer" |
| **Pistas que se retiran solas** | Las tres primeras tiradas el marcador enseña los gestos; después muestra la notación |

El historial se guarda en DataStore: con 50 entradas alcanza.

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| Al abrir la app, la voz leía la última tirada guardada | El historial persistido "aparecía" como tirada nueva | Sólo se leen tiradas posteriores a la apertura |
| Ventaja en D&D exigía agregar el segundo d20 a mano | El sistema evalúa "el mayor de los d20" | `Ventaja.ajustarPool` agrega/quita el segundo d20 (testeado) |
| Agitar lanzaba al caminar o al apoyar el teléfono | Un solo pico de aceleración alcanza | Umbral de 14 m/s² sobre la gravedad y dos picos en menos de 0,6 s |
| Guardar el historial reescribía todas las preferencias | Un solo `guardar()` para todo | `guardarHistorial` y `guardarTiradas` escriben sólo su clave |

**Lo que aprendimos.** Las apps que la gente paga no se diferencian en tirar dados (eso lo hace
cualquiera) sino en **todo lo que ahorra pasos entre tirada y tirada**: repetir, guardar, elegir
ventaja sin abrir un menú. Copiar sus pantallas no sirve; copiar sus atajos, sí.

**Verificación.** Igual que el capítulo 12, se escribió sin compilar; después de aplicar el parche
compiló y pasaron los 60 tests (incluidos los nuevos de notación, ventaja e historial). Falta
probarlo en el teléfono: agitar, voz y deshacer.

**De acá salió…** ideas que todavía no están implementadas (tiradas agrupadas por personaje,
compartir una tirada con el grupo); están en
[INVESTIGACION_COMPETENCIA.md](INVESTIGACION_COMPETENCIA.md) §4.

---

## Capítulo 14 · Los dados entran cayendo desde fuera de la pantalla

**El pedido.** "Necesito ahora que los dados caigan desde la parte más arriba del celular. Que
realmente parezcan que caen por encima de lo que se ve y no que se 'popeen' de la nada. Actualmente
inician su caída desde dentro de las torres."

**Por qué pasaba.** Cada dado entraba a la simulación en su turno de vertido, ya ubicado dentro de
la torre (a la altura de la boca, entre 16,5 y 26 cm). Antes de ese instante no existía, así que
aparecía de golpe.

**La solución.** La altura desde la que se suelta cada dado ya no es fija: la calcula la mesa 3D
con **la misma cámara con la que dibuja**.

- `alturaFueraDeCuadro` sube de a medio centímetro desde la boca de la torre hasta encontrar la
  altura en la que el punto más bajo del dado queda **por encima del borde superior del lienzo**,
  en los dos puntos de vertido.
- La mesa avisa esa altura (`onAlturaEntrada`), el ViewModel la guarda por torre y
  `GeneradorLanzamiento.impulsosTorre(…, alturaEntrada)` suelta los dados desde ahí. Nunca es menor
  que la boca, nunca llega al techo físico.
- Como la caída es física (no una animación aparte), el modo predeterminado la pre-simula igual
  que el resto de la tirada.

En un Samsung A33 (1080 × 2400), el castillo necesita soltar los dados a 40 cm, 14 cm sobre la boca.
Grabando la pantalla se ve el dado asomar por el borde, pasar detrás de la barra superior, caer
sobre las almenas, verse por las ventanas y salir por la puerta.

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| ¿Caer desde más alto traba la torre? | Los dados llegan más rápido a la primera rampa. | Se midió con `TorreTest` soltándolos 18 cm sobre la boca: ningún dado forzado ni trabado en las tres torres. Con 20 dados las tiradas fueron incluso más cortas (madera: 4,1 s de media contra 5,7 s antes), porque los dados llegan más separados entre sí. |
| La altura depende de cada pantalla | Proporción del teléfono, barras de la interfaz y tamaño de la bandeja cambian el encuadre. | Se recalcula cada vez que cambian el tamaño, el área útil, la torre o la mesa. |
| Las capturas sueltas no alcanzaban a mostrar la caída | Una captura por adb tarda medio segundo. | Se grabó la pantalla (`screenrecord`) y se extrajeron cuadros cada 0,1 s con ffmpeg. |

**Lo que aprendimos.** Para que algo "entre en cuadro" de forma natural, la física no tiene que
saber de pantallas: alcanza con que la vista le diga **desde dónde ya no se ve**, usando la misma
cámara con la que dibuja.

**De acá salió…** que en la bandeja los dados todavía aparecen de golpe junto al borde cercano (no
se cambió en este capítulo).

---

## Capítulo 15 · La franja del pulgar: dados a un toque y sin bordes del sistema

**El pedido.** "Ahora necesito que mejores la UX/UI en base a las mejores prácticas actuales que
incluso solucionen problemas que puedan aparecer actualmente." Junto con un informe sobre cómo
gestionan los controles las apps con un gráfico dominante (cámaras, mapas, dados 3D, juegos de
cartas), hecho a partir de un video de la versión anterior de la pantalla. Las pautas y sus fuentes
quedaron en [GUIA_UX_UI.md](GUIA_UX_UI.md).

**Qué seguía siendo un problema.** Varios puntos del informe ya estaban resueltos desde el
capítulo 12 (mesa a pantalla completa, controles abajo, modo en Ajustes, pistas sólo al principio).
Comparando el informe con la pantalla actual quedaban cuatro:

1. La **manija amarilla del borde derecho**. Además de chocar con el "Atrás" de Android, estaba
   centrada en la altura de la pantalla, y Android sólo respeta la exclusión del gesto en los 200 dp
   de abajo de cada borde: deslizar ahí podía sacar al usuario de la app.
2. **Tocar una ficha de dado no hacía nada**; para agregar un dado había que abrir la solapa.
3. **No se podía saltar la animación** de la tirada.
4. **No había modo para zurdos.**

**La solución.**

- **Sin manija ni gesto desde el borde.** La solapa (Legendario, especiales, skins) se abre con el
  botón "Dados" y se cierra deslizando, tocando afuera o con "Atrás".
- **Carrusel de dados** (`CarruselDados`) en lugar de la fila de fichas: todos los tipos en una fila
  que se desplaza de costado. **Tocar suma uno, mantener quita uno** con "Deshacer", contador dorado
  por tipo, los tipos que no están en la mesa se ven apagados y, después de la tirada, cada ficha
  muestra sus valores (borde dorado si alguno decide el resultado). TalkBack lee, por ejemplo,
  "d6, 2 en la mesa, salió 3, 4. Tocá para agregar, mantené para quitar".
- **Tocar la mesa mientras ruedan los dados** adelanta la tirada hasta el final, sin sonido. El
  marcador lo avisa: "Tocá la mesa para ver el resultado ya".
- **Controles para zurdos** en Ajustes: "Tirada" y "Dados" cambian de lado; LANZAR queda al centro.
  Se guarda en las preferencias.
- Las pistas del marcador ya no mencionan el borde: enseñan a tocar los dados.

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| Al probar, el nombre del sistema de juego quedaba reducido a ".." con una torre elegida | El nombre del escenario ("Torre de madera") ocupaba todo el ancho que necesitaba | Nombre corto del escenario ("Madera", "Castillo"), ancho máximo de 170 dp y sin las flechas "▾"; TalkBack lee los nombres completos |
| Tocar la mesa durante una tirada no la saltaba | El gesto de la mesa se registra una sola vez y quedaba atado al estado de "saltar" de la primera tirada | Un único estado para toda la vida de la mesa, que se reinicia al empezar cada tirada |
| Al saltar, la pantalla se congelaba unos 400 ms | Se calculaban 3 s de física en un solo cuadro | Medio segundo de tirada por cuadro: se ve un avance rápido (unas 30 veces la velocidad normal) y termina sin trabarse |
| Los botones laterales no compilaban dentro de una lambda | `Modifier.weight` sólo existe dentro de una fila | Las lambdas de los botones son extensiones de `RowScope` |
| Los resultados debajo del nombre del dado no se leían | Letra de 10 sp, apretada en una línea | El valor reemplaza al dado, en 22 sp, con una ficha por dado |
| ¿Cómo distinguir una pulsación larga de un toque o un deslizamiento en la mesa? | El gesto de la mesa decidía todo al soltar el dedo | Se espera hasta 500 ms: si suelta es un toque, si se mueve es un deslizamiento, y si sigue quieto es una pulsación larga |

**Segunda vuelta, con lo visto en el teléfono.** El primer carrusel mostraba cuadros con el nombre
del dado y los resultados en letra chica debajo, que no se apreciaban. El pedido: "El carrusel
debería tener las imágenes en 3D que ya están en el sidebar", los resultados deberían "ocupar el
espacio que tenía el nombre del dado" y verse bien cuando hay varios dados del mismo tipo, y
"debería poder eliminarse un dado manteniéndolo presionado en el dice tray también".

- Antes de tirar, cada tipo se ve con su **dado 3D** (`IconoDado3D`, el mismo de la solapa), con el
  nombre debajo y el contador dorado.
- Después de tirar, **el número ocupa el lugar del dado**: una ficha por dado con el valor en 22 sp,
  sobre el color de su skin (el Legendario muestra su símbolo). Varios dados del mismo tipo forman
  un grupo de fichas bajo un solo nombre ("d6: 5 6"); la que decide el resultado lleva borde dorado.
- **Mantener apretado un dado sobre la mesa 3D lo quita**, con vibración y "Deshacer", igual que en
  el carrusel. La mesa guarda la última cámara con la que dibujó y busca el dado quieto cuyo
  contorno en pantalla contiene el dedo. La pulsación larga se reconoce a los 500 ms sin moverse;
  si el dedo se mueve, sigue siendo un deslizamiento para lanzar, y un toque corto sigue alternando
  la vista (o saltando la tirada).

**Verificación.** Compila y pasan los 60 tests. En un Samsung A33 se comprobó: el carrusel (tocar
suma, mantener quita con "Deshacer"; dados 3D antes de tirar; fichas grandes después, con dos d6
agrupados), quitar un dado manteniéndolo apretado en la mesa, que no queda nada en el borde derecho, el salto de la tirada
(registrado por log) y la barra superior sin recortes. Quedan por probar en el teléfono el modo
zurdo y el comportamiento con navegación por gestos (el A33 usa los tres botones).

**Lo que aprendimos.** Un informe hecho sobre una versión anterior sirve igual, pero hay que
contrastarlo con la pantalla actual antes de tocar código: la mitad ya estaba resuelta, y probar en
el teléfono encontró un problema que el informe no mencionaba (el nombre recortado).

**De acá salió…** las ideas de UX que quedan pendientes en [GUIA_UX_UI.md](GUIA_UX_UI.md) §5
(tiradas recientes a la vista, chip de último resultado, elegir escenario con miniaturas).

---

## Capítulo 16 · Colores que pertenecen al ambiente

**El pedido.** "Lo que me está molestando hace rato es el delineado amarillo que está en los dados
relevantes a la tirada, a la vez que bordeando los dados actuales en el carrusel. ¿Podrías hacer
que el color del delineado y borde tenga coherencia y armonía con el ambiente del lanzador que esté
seleccionado?" Y que los colores de los dados "sean diferentes entre sí, pero tengan algún contraste
interesante con los colores del ambiente seleccionado. Actualmente son todos azules, verdes, violetas".

**La solución.** Un objeto de dominio, `PaletasAmbiente`, con dos cosas por ambiente (bandeja de
tapete, bandeja de madera, taberna, castillo, cuero):

- **Acento**: sale de la luz de cada escena. Ámbar de vela en la taberna, lavanda de antorcha en el
  castillo, turquesa en el cuero, crema sobre el tapete y ámbar suave sobre la madera. Lo usan el
  contorno de los dados que deciden la tirada (en la mesa y en las fichas de resultado), los bordes
  del carrusel y los contadores de la fila y de la solapa.
- **Paleta "Por tipo"**: ocho colores bien distintos que evitan los tonos dominantes de la escena
  (nada verde sobre el tapete, nada marrón ni naranja en la madera, nada violeta, gris ni turquesa
  en el castillo, nada ciruela ni turquesa en el cuero). El Legendario conserva su dorado y las
  skins elegidas a mano no cambian.

La pantalla fija el ambiente activo según la torre o la superficie de la bandeja y lo reparte con
`CompositionLocal` (`LocalAmbiente`, `LocalAcento`); los íconos 3D, el carrusel y la mesa lo leen
para volver a pintarse cuando cambia.

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| El test de skins fallaba con las paletas nuevas | Exigía que la tinta declarada de "Por tipo" (blanca) se leyera sobre cada color, y ahora hay colores claros | Para "Por tipo" vale la tinta efectiva (pasa a negro sobre colores claros), comprobada en los cinco ambientes por `PaletasAmbienteTest` |
| Sobre el tapete, el rojo del d4 y el magenta del dF se parecían | Los elegí "a ojo" | El test de distancia mínima lo detectó; el dF pasó a violeta |
| En el cuero, el dorado del d4 y el naranja del d10 se parecían | Igual | El d10 pasó a esmeralda |
| En el carrusel, los dados claros (marfil, dorado) mostraban números blancos ilegibles | Las fichas usaban la tinta declarada de la skin ("Por tipo" la declara blanca), no la tinta efectiva que ya usaba la mesa 3D | `colorTinta` usa la tinta efectiva: negro cuando el blanco no se lee sobre el color del dado |
| El resaltado crema no se veía sobre una ficha marfil | Acento y cuerpo casi del mismo tono | Un anillo oscuro fino por dentro del borde de acento en las fichas resaltadas |
| Al cambiar de escenario después de una tirada, la cámara seguía en la toma cenital | La vista del resultado sólo se cerraba si cambiaban los dados de la mesa, y cambiar de escenario los reacomoda sin cambiarlos | Cambiar de escenario o de superficie vuelve a la vista general |

**Verificación.** Compila y pasan los 63 tests. En el Samsung A33 se vieron los cuatro ambientes
(taberna, castillo, cuero y bandeja de tapete) con sus paletas y acentos, una tirada en la taberna
con el Legendario resaltado en ámbar, y el cambio de escenario volviendo a la vista general.

**Lo que aprendimos.** Un color de resaltado fijo funciona en una sola escena; cuando la escena
cambia, el acento tiene que salir de ella. Y elegir colores "a ojo" engaña: un test con una
distancia mínima entre colores encontró dos pares parecidos que en la pantalla no se notaban.

**De acá salió…** que las skins elegidas a mano no se adaptan al ambiente (a propósito); una idea
posible es sugerir, para cada escenario, skins que contrasten con él.

---

## Capítulo 17 · Que se sepa cómo quitar un dado

**El pedido.** "Hacé que la gente sepa que manteniendo presionado pueda quitar un dado, porque
actualmente no hay forma de saberlo."

**Por qué pasaba.** La pulsación larga era la única forma de quitar un dado desde el carrusel o la
mesa, y sólo la mencionaba la pista del marcador en la versión con torre. Rompía una pauta de la
propia [guía de UX/UI](GUIA_UX_UI.md): todo gesto necesita un control visible.

**La solución, en tres capas.**

- **Un "−" visible** encima del recuadro de cada dado del carrusel que está en la mesa: un círculo
  rojo, como el de la solapa. Es la forma descubrible de quitar. Toda la franja de arriba, a lo ancho
  de la ficha, es zona de "quitar", y un espacio libre la separa del recuadro: tocar cerca del "−"
  nunca agrega un dado por error. Los tipos sin dados reservan ese espacio para que la fila quede
  alineada.
- **Una pista en el momento justo**: las dos primeras veces que se agrega un dado desde el carrusel
  aparece "Para quitar un dado, mantenelo apretado (acá o en la mesa) o tocá su −". La cuenta se
  guarda en las preferencias, así que después no vuelve a aparecer.
- **Accesibilidad**: la ficha anuncia sus acciones a TalkBack ("agregar un d6", "quitar un d6").

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| Los "−" en la esquina se veían cortados arriba | La fila de dados recorta lo que sobresale de su alto | Primero se los bajó; después pasaron a su propia franja encima del recuadro, dentro del alto de la fila |
| Con el "−" arriba en forma de pastilla, no gustaba la forma y un toque cerca podía caer en el recuadro y agregar un dado | Pastilla angosta pegada al recuadro | Círculo como el de la solapa; la franja entera es zona de "quitar" y un espacio la separa del recuadro; la franja toma el ancho de la ficha (`IntrinsicSize.Max`) |
| El borde de la ficha cruzaba el "−" con una línea | `Modifier.border` se dibuja después del contenido, encima de los hijos | El borde se dibuja por detrás (`drawBehind`) |

**Verificación.** Compila y pasan los 63 tests. En el Samsung A33 se vieron los "−" en cada dado con
contador y la pista al agregar un dado.

**Lo que aprendimos.** Un gesto oculto necesita, además del control visible, que alguien lo cuente
justo cuando sirve: la pista aparece al agregar, que es cuando uno puede querer deshacerlo.

---

## Capítulo 18 · Cada torre suena distinto

**El pedido.** "Hacé que con los sonidos que ya tenés en la base de datos, se note una gran
diferencia entre la torre de madera (con los sonidos más agudos) y la torre de cuero (con los más
apagados)."

**Cómo estaba.** La torre de madera y el castillo usaban el banco de madera para el piso, el cuero
el de tapete, y las paredes de todas sonaban a madera: la diferencia era poca.

**La solución.** Un `PerfilAcustico` por lugar. Sin grabar nada nuevo se pueden variar cuatro cosas:
el banco (madera o tapete), la capa (toma suave o fuerte), el tono (velocidad de reproducción) y el
volumen.

| | Torre de madera (taberna) | Caja de cuero |
|---|---|---|
| Piso y paredes | madera | tapete, también las paredes (cuero acolchado) |
| Tono | +18 % | −20 % |
| Capa | sesgo hacia tomas fuertes (golpe seco) | sesgo hacia tomas suaves, sin capa de refuerzo |
| Volumen | completo | ~70 % |
| Dado contra dado | +10 % de tono | −15 % de tono, 65 % de volumen (amortiguado por el fieltro) |

El castillo suena a piedra, apenas más grave que la madera; la bandeja sigue igual.

**Verificación.** Un test simula la misma tirada (600 choques) en los dos perfiles: la madera queda
con tono medio 1,17 contra 0,82 del cuero (43 % más aguda), volumen 0,68 contra 0,46, y 63 % de
tomas fuertes contra 32 %; el cuero no usa ninguna toma de madera. Pasan los 64 tests. La
diferencia **de oído** la tiene que confirmar una persona: el test sólo mide lo que se manda a
reproducir.

**Lo que aprendimos.** Con pocas grabaciones, el "carácter" de un lugar sale de combinar decisiones
simples (banco, capa, tono, volumen) en un perfil, en vez de sumar más archivos.

---

## Capítulo 19 · Las tiradas van solas a Discord

**El pedido.** "Quiero implementar una función donde la app envíe automáticamente el resultado de la
tirada y el desglose de los dados al chat de texto de una sala de Discord", "manteniendo la app
ligera y respetando mi enfoque offline-first cuando no haya conexión". Llegó junto con un pedido de
auditoría de UX/UI, y con el celular conectado "para que puedas probar en el celular lo que
necesites".

**Antes del código: medir en otro teléfono.** Se instaló `main` en un Realme (RMX3709) que tenía una
versión del 13 de octubre. Con el tamaño de pantalla que tiene configurado mide **320 × 715 dp**,
bastante más angosto que el Samsung A33 de las pruebas anteriores. Cada control se midió con
`uiautomator dump` y el contraste se sacó de los píxeles de las capturas. Lo que apareció (y todavía
no se arregló) está en "Ideas pendientes". Dos hallazgos marcaron el diseño de este capítulo:

- "Fallo" en `RojoFallo` sobre la piedra del castillo da un contraste de **1,15:1** (2,7:1 sobre el
  fondo liso; el mínimo es 3:1). El indicador de Discord usa un rojo nuevo, `RojoSobreOscuro`, de 6,3:1.
- En "Resultado predeterminado" los números se pueden elegir a mano. Publicarlos como una tirada le
  quitaría toda la confianza al canal: esas tiradas no se publican.

**La solución.** Un **webhook** del canal: una URL que crea quien administra el canal (Editar canal →
Integraciones → Webhooks) y que acepta mensajes por HTTP. No hay bot, cuentas ni servidor propio: la
app sólo guarda esa URL.

- **Liviana.** Ninguna biblioteca nueva: el pedido sale con `HttpURLConnection` y el JSON se escribe
  a mano, como los códecs de las preferencias. Lo que sí cambió es el manifiesto: además de
  `VIBRATE`, ahora pide `INTERNET` y `ACCESS_NETWORK_STATE`.
- **Primero el teléfono.** La tirada se resuelve y se guarda en el historial igual que antes. Recién
  después entra en una **bandeja de salida** guardada en DataStore.
- **Una sola corrutina** (`PublicadorDiscord`) atiende comandos (configurar, publicar, despertar) y,
  entre comando y comando, envía la primera tirada de la cola. Nunca hay dos envíos a la vez: el
  canal recibe las tiradas en orden y no hace falta ningún candado.
- **Las tiradas caducan a los 10 minutos.** Una tirada que aparece en el canal una hora después
  confunde más de lo que ayuda. El mensaje lleva la hora real de la tirada. La cola guarda hasta 50.
- **Cuándo se reintenta:** al encolar, al volver la red (`registerDefaultNetworkCallback`) y al
  abrir la app; sin red, cada 2, 4, 8… hasta 30 segundos.

| Respuesta de Discord | Qué hace la app |
|---|---|
| 204 | Enviada: sale de la cola y el historial la marca "Discord · enviada" |
| 429 | Espera lo que diga `retry_after` (no hay límites escritos en el código, como pide su documentación) |
| 5xx o sin red | Reintenta con espera creciente mientras no caduque |
| 404, 401, 403 | El webhook ya no existe: descarta la cola, apaga el envío y avisa. Discord pide no insistir |
| Otro 4xx | Descarta ese mensaje y sigue con el próximo |

**El mensaje.** Una línea en `content` con todo lo esencial, porque es lo que muestra la notificación
del teléfono y lo único que ve quien tiene las tarjetas desactivadas:
`🎲 Espada larga: **Éxito · 19** — 1d20 + 5 → 14`. Un `embed` agrega el color del veredicto, el
detalle del sistema y la hora. `username` es el nombre que el jugador elige en Ajustes, y
`allowed_mentions` va vacío: una tirada guardada que se llame "@everyone" no menciona a nadie.

**Lo que nunca se publica.** La **tirada oculta** del máster (una opción nueva al mantener LANZAR,
que sólo aparece con Discord encendido) y las tiradas con valores elegidos a mano.

**Dónde se ve.** Una píldora debajo del marcador dice qué pasó con la tirada que está en pantalla
("enviando…", "en cola, sin conexión", "enviada", "no se envió", "tirada oculta"); el historial lo
guarda en cada entrada; y Ajustes abre con la sección Discord: interruptor, webhook, nombre y
"Enviar prueba".

**El webhook es un secreto** (quien lo tenga puede escribir en el canal): sólo se aceptan direcciones
HTTPS de Discord, una vez guardado se muestra enmascarado, vive en un archivo de DataStore aparte
que queda fuera de la copia de seguridad en la nube, y se puede quitar.

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| El teclado tapaba el campo del webhook | La hoja de Ajustes abre a media altura; cuando aparece el teclado la ventana se achica y la hoja queda en la mitad de lo que queda, con el campo debajo del teclado | Al enfocar un campo, la hoja se abre entera (`sheetState.expand()`). Medido después: el campo queda al 46 % de la altura y el teclado empieza al 60 % |
| El indicador de Discord pisaba el desglose del marcador | Se ubicó con `altoSuperior`, que se mide después del relleno por el recorte de la cámara y por eso no lo cuenta (36 dp en este teléfono) | Una segunda medida tomada antes del relleno (`bordeSuperior`). `altoSuperior` también define el encuadre de la cámara 3D y quedó como estaba: ver "Ideas pendientes" |
| No había forma de sacar un webhook guardado | "Cambiar" sólo permitía reemplazarlo | Botón "Quitar el webhook" |
| Lo que quedaba pendiente de la sesión anterior se habría descartado al abrir la app (detectado al releer el código, antes de compilar) | La primera configuración se tomaba como "cambió el canal" | Sólo cuenta como cambio a partir de la segunda; lo cubre un test |
| El nombre del jugador se leía desde un hilo y se escribía desde otro (también al releer) | `publicar()` armaba el JSON del lado de la pantalla con la configuración del publicador | El JSON se arma dentro de la corrutina del publicador |
| Gradle no arrancaba desde la terminal | `JAVA_HOME` no está definido fuera de Android Studio | Apuntarlo al JBR que trae Android Studio (carpeta `jbr`) |

**Verificación.**

- **106 tests** (había 64): 16 del formato del mensaje y la validación del webhook, 7 de la cola y
  las respuestas, 7 del cliente HTTP contra un servidor local de un solo pedido, 11 del publicador
  con un Discord de mentira (orden, reintentos, caducidad, webhook borrado, cambio de canal) y uno
  más del códec del historial.
- **En el Realme**, con un webhook inventado: "Enviar prueba" hizo el pedido real a discord.com y
  mostró "Discord no reconoce ese webhook"; la tirada oculta mostró su píldora; una tirada normal
  terminó con el envío apagado solo, el aviso en pantalla y la entrada del historial marcada
  "Discord · no se envió", que siguió ahí después de cerrar y abrir la app.
- **No se probó:** un envío que llegue a un canal de verdad (hace falta un webhook real), cómo se ve
  el mensaje en Discord, ni cortar la conexión en el teléfono: la cola y los reintentos sólo están
  cubiertos por los tests.

**Lo que aprendimos.**

- "Offline-first" no quiere decir "entregar siempre". Lo que nunca se pierde es la tirada en el
  teléfono; para el mensaje hay que decidir cuánto vale llegar tarde, y para un dado vale poco.
- Una corrutina que atiende una cola de comandos reemplaza a los candados: si sólo ella toca el
  estado, no hay carreras que cuidar.
- Otro teléfono encontró en minutos lo que el de siempre no mostraba: textos cortados, el d20 fuera
  de la fila, el teclado sobre el campo.

**De acá salió…** la lista de hallazgos de la auditoría (en "Ideas pendientes") y la primera prueba
que falta: pegar un webhook real y ver llegar una tirada al canal.

---

## Capítulo 20 · La pantalla en un teléfono angosto: el número manda

**El pedido.** "Hacé commit de los cambios y seguí con la UX". La auditoría del capítulo 19 había
dejado diez hallazgos medidos en un Realme de 320 × 715 dp; este capítulo los arregla.

**La solución, de arriba hacia abajo.**

| Qué se veía mal (medido) | Cómo quedó |
|---|---|
| "Fallo" en rojo sobre la piedra: contraste 1,15:1. En d20 el título era "Fallo" y el total iba en 13 sp | **El número manda**: total en 40 sp y en marfil sobre una placa oscura; el veredicto debajo, como etiqueta, en un rojo y un violeta más claros. "Fallo" medido en la captura: **5,8:1** |
| La CD arrancaba en 15 y juzgaba contra un número que nadie había dicho | En D&D **la CD es opcional** y arranca vacía: sin CD se ve sólo el total. "Sin CD" la quita; cualquier + o − la fija en 15 |
| "Sum…", "d20 c…", "+0 · CD…", "Dados ·…" | Cada sistema tiene un nombre corto ("D&D 5e (d20)"); en menos de 380 dp el escenario es sólo su ícono; "Tirada" muestra el modificador en grande y el objetivo en corto; la cantidad de dados es una insignia |
| Entraban 4,75 fichas y en D&D el d20 quedaba fuera de la fila | Los dados que están en la mesa van primero |
| El historial estaba al 9 % de la altura; lanzar una guardada eran 3 toques | **Fila de atajos** sobre los dados: Historial, las guardadas y las dos últimas tiradas distintas de la que está en la mesa |
| El modificador se movía de a 1; "Mayor/Menor" en la hoja y "ventaja/desventaja" en LANZAR | Pasos de 1 y de 5 con botones de 48 dp; "Normal · Ventaja · Desventaja", que ahora también agrega o quita el segundo d20 |
| "Borrar historial" y la ✕ de una guardada no tenían vuelta atrás | "Deshacer" dentro de la hoja |
| Chips, segmentos y menús en un gris violáceo ajeno a la app | El esquema oscuro define todos los roles de color de Material |
| La solapa de dados abría desde la derecha aun en modo zurdo; las skins, al 11 % de la altura | Sale del lado de su botón y las skins quedan fijas abajo |
| Ajustes abría con la explicación técnica de "Resultado predeterminado" (cortado en "Resultado") | El modo de decisión pasó al final, como "Avanzado"; toda la fila de cada opción es el interruptor |

Además: "Recién" en vez de "Hace 0 minutos", la fila de dados se atenúa mientras ruedan, y la hoja
de guardadas se abre entera al escribir el nombre (el teclado tapaba el campo, igual que en Discord).

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| Reordenar la fila de dados podía hacer que el segundo toque cayera en otro dado | Si la ficha tocada se corre al principio, lo que queda bajo el dedo es otra | El orden sólo cambia cuando nadie toca: al cambiar de sistema y al empezar o terminar una tirada. Mientras se arma la tirada, cada ficha se queda donde está |
| La solapa de dados no se convirtió en hoja inferior, como proponía la auditoría | Una hoja inferior tapa la bandeja de la torre, que es donde se ve caer cada dado que se agrega; la solapa lateral la deja a la vista | Se arregló lo que estaba mal sin cambiar de patrón: lado según la mano y skins abajo |
| La torre se encuadraba detrás del marcador | El alto de las barras se medía por dentro de los márgenes del sistema: en un teléfono con recorte de cámara faltaban 36 dp | Se mide por fuera (el mismo valor ubica el indicador de Discord y los avisos) |
| El "Deshacer" no se podía mostrar con el aviso de siempre | La hoja inferior es otra ventana y tapa los avisos de la pantalla | Una fila "Borraste… · Deshacer" dentro de la hoja |
| En el marcador, "1d20 + 1d12 + 1d10 + 1d8 +…" | La notación de una mesa cargada no entra en un renglón de 320 dp | Dos renglones para lo que no es un veredicto |
| Elegir "Ventaja" en la hoja no cambiaba nada con un solo d20 | Sólo el menú de LANZAR agregaba el segundo d20 | La hoja usa la misma función (`Ventaja.ajustarPool`) |

**Verificación.** 117 tests (11 nuevos: orden de la fila, total aparte del título, CD opcional,
largo de los nombres cortos y atajos). En el Realme, con medidas y capturas: el sistema se lee
entero, ningún texto cortado en la pantalla principal, el d20 primero en la fila, "Fallo" a 5,8:1,
botones de 48 dp en la hoja "Tirada", guardar una tirada y verla como atajo, alternar entre dos
tiradas sólo con los atajos, "Deshacer" del historial (11 entradas) y de una guardada, y la solapa
del lado izquierdo en modo zurdo con las skins al 95 % de la altura. **No se probó** en un teléfono
ancho (en el A33 la barra superior muestra otra vez el nombre del escenario) ni con TalkBack.

**Lo que aprendimos.**

- Un teléfono de 320 dp es el mejor revisor de una interfaz: lo que ahí entra, entra en todos.
- Contraste "a ojo" no alcanza sobre una escena 3D: el fondo cambia con la cámara. Una placa propia
  vuelve medible lo que se promete.
- Antes de reemplazar un patrón conviene preguntarse qué hacía bien: la solapa lateral dejaba ver la
  mesa, y eso no figuraba en la lista de problemas.

**De acá salió…** lo que quedó sin resolver de la auditoría (ver "Ideas pendientes"): la barra de
estado que reaparece al abrir una hoja y el orden del desglose respecto de las fichas.

---

## Capítulo 21 · El teclado cerraba la app

**El pedido.** "Teniendo el webhook copiado en el portapapeles y querer ingresarlo en la aplicación
se cierra la aplicación. Soluciona el problema."

**Qué pasaba.** No era el portapapeles: era el teclado. El registro de cierres del teléfono
(`adb logcat -b crash`) mostraba la misma excepción dos veces:

```
IllegalArgumentException: ending radius must be > 0
    at android.graphics.RadialGradient.<init>
    at …EscenaTorre.dibujarLlama(DibujoTorre.kt:479)
```

La cadena completa, de la causa al síntoma:

1. En el capítulo 20 las barras de la pantalla pasaron a medirse **con** los márgenes del sistema,
   para arreglar el encuadre en teléfonos con recorte de cámara.
2. Esos márgenes eran `WindowInsets.safeDrawing`, que además de las barras y el recorte **incluye el
   teclado**. Al tocar un campo de texto, la barra inferior "crecía" unos 280 dp.
3. A la mesa 3D le quedaba un alto útil negativo. `MesaDados3D` ya lo limitaba a 1 px, pero la cámara
   le resta 6 px de margen de cada lado: `(1 − 12) / alto de la escena` da una **escala negativa**.
4. Con escala negativa, el halo de la antorcha del castillo tiene radio negativo, y Android no
   acepta un degradé radial de radio menor o igual a cero.

Sólo pasaba con la mesa en vista general, que es cuando se dibujan las antorchas, y con una torre
elegida. Por eso el celular lo mostró recién al cargar un webhook nuevo, con la app recién abierta.

**La solución, en dos capas.**

- **El origen:** las barras de la pantalla usan las barras del sistema y el recorte de la cámara,
  sin el teclado (`WindowInsets.systemBars.union(WindowInsets.displayCutout)`). Esta pantalla no
  tiene campos de texto: el teclado sólo aparece dentro de una hoja, y la mesa no tiene por qué
  enterarse.
- **El blindaje:** `Camara.encuadre` nunca devuelve una escala cero o negativa, por chica que sea el
  área que le den. Si otra vez algo deja a la mesa sin lugar, la escena se dibuja diminuta un
  instante en vez de cerrar la app.

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| La app se cerraba al abrirse el teclado | La barra inferior se medía incluyendo el teclado y la mesa quedaba sin alto útil | Márgenes sin el teclado |
| Un área útil de 1 px igual daba escala negativa | La cámara resta el margen después del límite de 1 px | El límite se aplica al área ya descontado el margen, y también al tamaño de la escena |
| El mismo cierre había aparecido a las 18:59, durante las pruebas del capítulo 20, y pasó de largo | La app desapareció en medio de un gesto de deslizar y se dio por hecho que el gesto la había mandado al inicio, sin mirar el registro | Ahora cada tanda de pruebas en el teléfono termina contando los cierres registrados |
| TalkBack leía "Tirada: Tirada" en los sistemas sin modificador (visto de paso) | El botón anteponía "Tirada:" a un resumen que ya decía "Tirada" | Sólo se antepone cuando hay algo que resumir |

**Verificación.** 121 tests (4 nuevos de la cámara: sin lugar, con área cero o negativa y al pasar a
la cenital, la escala sigue siendo positiva). En el Realme, con el castillo y la mesa en vista
general: tocar el campo del webhook abre el teclado sin cerrar la app; "Pegar" tomó el webhook del
portapapeles; con el nombre "Fluke", "Enviar prueba" respondió "Llegó"; una tirada mostró
"Discord · enviada" y quedó marcada en el historial; una tirada oculta no se envió; salir al inicio
y volver, sin cierres. **Es el primer envío real**: lo que faltaba verificar del capítulo 19. Cómo
se ve el mensaje dentro de Discord no se pudo ver desde acá, y cortar la conexión en el teléfono
sigue sin probarse.

**Lo que aprendimos.**

- `safeDrawing` incluye el teclado. Para un contenido que no tiene dónde escribir, los márgenes que
  corresponden son los de las barras y el recorte.
- Un límite ("al menos 1 px") protege sólo hasta la próxima resta. El lugar para garantizar que un
  número sea positivo es donde se usa, no tres pasos antes.
- Si una app desaparece durante una prueba, primero se mira el registro de cierres. Suponer otra
  causa costó que el error llegara al usuario.

---

## Capítulo 22 · La foto de la tirada en Discord

**El pedido.** "Incluime alguna imagen o gif que aparezca en ese canal de Discord con la tirada de
forma más atractiva y diferencial a cualquier bot de tiradas de Discord."

**La idea.** Un bot de dados sólo puede escribir números o mostrar dados genéricos. Esta app tiene
algo que ningún bot tiene: **los dados del jugador, con su skin, tal como cayeron en su mesa**.
Entonces el mensaje lleva esa foto: la toma cenital del resultado, y debajo una franja con el total
en grande, el veredicto en su color, la notación, el sistema y la firma "DICE ROLLER".

**Cómo se hace.**

- **La captura.** Mientras hay una foto pedida, el lienzo de la mesa se graba en una capa gráfica
  (`rememberGraphicsLayer`). Cuando la cámara termina de bajar a la toma cenital (1,1 s después de
  terminar la tirada) se esperan dos cuadros y la capa se copia a una imagen.
- **La tarjeta** (`TarjetaTirada`, con `android.graphics`, en un hilo de fondo): recorta el área que
  no tapa la interfaz, que es donde la cámara encuadra los dados; la lleva a 960 px de ancho; agrega
  la franja del resultado y la comprime en JPEG. Pesa unos **60 KB**.
- **El envío.** Con foto, el pedido al webhook es un formulario de dos partes (`payload_json` y
  `files[0]`) y la tarjeta del mensaje la muestra con `attachment://tirada.jpg`. Sigue saliendo con
  `HttpURLConnection`, sin bibliotecas.
- **La espera.** La tirada ya no se publica en el instante en que termina: espera la foto hasta
  **3 segundos**. Si no llega (se tiró de nuevo, se volvió a la vista general, la app quedó en segundo
  plano), sale igual, sin imagen. Tirar de nuevo publica primero la anterior: el orden no cambia.
- **Sin conexión.** La foto se guarda en la caché, junto a la cola. Si el sistema la borra antes de
  que salga, el mensaje se envía sin la referencia al adjunto; si Discord rechaza el mensaje con foto,
  se reintenta una vez sin ella. Al enviarse o descartarse la tirada, su foto se borra.
- En Ajustes → Discord, "Adjuntar la foto de la tirada" (encendido por defecto) permite apagarla.

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| En la primera tarjeta, el total tapaba el dado que había quedado más abajo | El resultado se escribía sobre la foto, encima de un degradé | La foto arriba y el resultado en una franja propia, separada por una línea del color del veredicto |
| La foto no puede sacarse cuando termina la tirada | En ese momento la cámara recién empieza a bajar a la toma cenital | El pedido de foto viaja en el estado de la pantalla y la mesa responde cuando la cámara llegó |

**Verificación.** 127 tests (6 nuevos: la foto viaja y después se borra, tirada sin foto si la foto
se perdió, reintento sin foto ante un rechazo, descarte que no deja la foto, formulario de dos partes
contra el servidor local, y el JSON con y sin adjunto). En el Realme, con el webhook real: dos
tiradas con foto mostraron "Discord · enviando…" y, un segundo después, "Discord · enviada"; las
tarjetas generadas (61 y 65 KB) se trajeron del teléfono y se revisaron. **No se pudo ver** cómo
queda el mensaje dentro de Discord, y el interruptor para apagar la foto no se probó en el teléfono.

**Lo que aprendimos.** Para diferenciarse no hace falta agregar algo: alcanza con mostrar lo que la
app ya tiene y los demás no. La física y las skins existían; faltaba sacarlas de la pantalla.

**De acá salió…** dos ideas, en "Ideas pendientes": un GIF de la tirada rodando, y conectar la app
con Discord sin copiar un enlace de webhook.

---

## Capítulo 23 · La tirada animada: un GIF hecho en el teléfono

**El pedido.** "¿Hay forma de pasar alguna animación para que la gente pueda disfrutar de una
parcial experiencia dentro de Discord?"

**La solución.** Un GIF adjunto al mensaje. Discord reproduce los GIF solos y en bucle dentro del
chat (un video hay que tocarlo). Muestra el final de la caída de los dados, la cámara bajando a la
toma cenital y la tarjeta con el resultado, sostenida 2,8 segundos antes de repetirse.

- **No se graba la pantalla.** Copiar el lienzo en cada cuadro mientras ruedan los dados trabaría la
  tirada. Durante la tirada la mesa sólo guarda las posiciones de los dados de los últimos 2,5
  segundos (una lista por cuadro). Con la tirada terminada, `AnimacionTirada` vuelve a dibujar la
  escena en chico (400 px de ancho, 12 cuadros por segundo) en un hilo de fondo.
- **El mismo dibujo, en dos lugares.** El código que pintaba la mesa dentro del `Canvas` de la
  pantalla pasó a una función (`dibujarMesa`) que recibe la cámara "a medio bajar" como un número de
  0 a 1. La pantalla y la animación llaman a la misma función: lo que se ve en Discord es lo que se
  vio en el teléfono.
- **El codificador.** Android no trae uno de GIF, así que se escribió (`CodificadorGif`, Kotlin
  puro): paleta de 255 colores por corte de mediana, compresión LZW y, en cada cuadro, sólo el
  rectángulo que cambió respecto del anterior, con los píxeles iguales como transparentes.
- **La opción.** En Ajustes → Discord, "Tirada animada (GIF)": Nunca (queda la foto), Críticos (sólo
  críticos y pifias) o Siempre. Viene en "Nunca".
- Si la tirada se saltó tocando la mesa no hay caída grabada: la animación es sólo la bajada de la
  cámara. Si armar el GIF falla, se envía la foto.

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| El dibujo de la mesa no se podía usar fuera de la pantalla | Estaba escrito dentro del `Canvas`, leyendo estados de Compose | Se extrajo a `dibujarMesa`, que sólo recibe datos |
| Dibujar desde otro hilo con las piezas de la pantalla | El pintor de dados guarda pinceles y matrices, y los símbolos del Legendario son `Drawable` que no se pueden usar desde dos hilos | La animación crea su propio pintor, su propia escena y sus propios símbolos; las cachés compartidas (tipografías, vetas) pasaron a mapas concurrentes |
| Un test de la paleta fallaba: el gris 141 salía 132 | El color más cercano se buscaba con el primer píxel de cada grupo de 15 bits; en un empate ganaba el vecino | Se busca con el color representativo del grupo |

**Verificación.** 132 tests. El codificador se prueba leyendo lo que escribe con un decodificador
independiente hecho para el test (incluido un cuadro de ruido que llena la tabla LZW). En el Realme,
con el castillo y 5d6: el GIF pesó **566 KB** (34 cuadros de 400 × 430, 5,4 s), se abrió sin errores
con otra biblioteca (Pillow) y el mensaje quedó "enviado" **3,5 segundos** después de terminar la
tirada, contando la bajada de la cámara, el dibujo, la compresión y la subida. La foto pesa unos
60 KB: la animación, casi diez veces más. **No se probó** el modo "Críticos", la tirada salteada, la
bandeja sin torre, otros teléfonos, ni cómo se ve dentro de Discord.

**Lo que aprendimos.** Para animar algo fuera de la pantalla conviene guardar los datos (dónde
estaba cada dado) y no las imágenes: pesan nada, no frenan nada y se pueden volver a dibujar a
cualquier tamaño.

---

## Capítulo 24 · La mesa ocupada no se toca (N1: "Otra vez" no hacía nada)

**El pedido.** Dos videos de testeo con una persona mostraron que "Otra vez" fallaba. La Fase 0
(investigación, sin tocar código) concluyó que no estaba roto: el toque caía mientras los dados
rodaban y la app lo ignoraba en silencio. La Fase 1 pedía una regla única: **con la mesa ocupada
(rodando, pre-simulando o sacando la foto) se bloquea toda la interfaz, salvo tocar la mesa**.

**La solución.**
- La condición vive en un solo lugar y se prueba sin Android: `mesaOcupada` e `interaccionHabilitada`,
  dos propiedades de extensión sobre el estado de la pantalla. El ViewModel usa la misma para sus
  guardas, así que pantalla y lógica no pueden discrepar.
- La pantalla ya atenuaba varios controles, pero botón por botón y con huecos. Quedaban tocables el
  botón de **Ajustes**, el atajo **Historial**, el atajo "Guardar esta tirada" y mantener apretado un
  dado en la mesa (lo quitaba en pleno rodaje). Ahora todos obedecen la regla.
- Los controles se atenúan al 40 % (antes 25 %) y vuelven con un fundido de 150 ms; para irse tardan
  350 ms, como antes.
- La espera de la **foto** de Discord cuenta como ocupado: si no, se podía abrir el Historial, tocar
  "Otra vez" y la tirada anterior salía sin imagen. La espera del **GIF** no cuenta, porque puede
  durar hasta 25 s y dejar la app muerta todo ese tiempo era peor.
- `repetir` y `lanzarGuardada` ahora devuelven si la tirada arrancó, y la hoja del Historial sólo se
  cierra si arrancó: ya no se cierra "contestando" a un toque que no hizo nada.
- Un aviso con "Deshacer" se descarta cuando empieza un rodaje, para que no quede un botón tocable
  que se perdería.

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| El carrusel de dados ocultaba los resultados durante la espera de la foto | Recibía `ocupado` como "está rodando"; al ampliar `ocupado` a la foto, dejaba de mostrar lo que salió | La pantalla separa `rodando` (dados en movimiento: rótulo "Rodando…", valores del carrusel) de `ocupado` (bloqueo) |
| Un test no compilaba | El nombre en backticks llevaba `:` y la JVM no lo admite | Se reescribió el nombre |
| Gradle no encontraba el SDK en el worktree | `local.properties` no se versiona y el worktree no lo trae | Se copió del repositorio principal (queda fuera del commit) |
| El volcado de `uiautomator` no sirve para ver "deshabilitado" | Compose publica los botones con `enabled="true"` y `clickable="false"` aunque estén deshabilitados, y el volcado tarda más que el rodaje | Se verificó por comportamiento: tocar y ver si la hoja se abre |

**Verificación.** 139 tests (7 nuevos en `MesaOcupadaTest`: reposo, rodando, pre-simulando, foto,
GIF, rodando con GIF y vuelta a reposo), todos en verde. En el Realme `98f28f4a`: en un volcado
tomado en plena tirada apareció "Rodando…" y, tras tocar el Historial y Ajustes a los 0,3 s, ninguna
hoja se abrió; con la mesa libre, el mismo toque abre el Historial y Ajustes. También se tocaron 10
veces seguidas el atajo de repetir y LANZAR, cada 0,25 s, sin cierres (`FATAL EXCEPTION`: 0 en toda
la tanda). **No se probó** con Discord y foto reales, ni el caso de "Otra vez" desde la hoja del
Historial en el instante exacto en que empieza un rodaje, ni otros teléfonos; tampoco se midió con
una persona.

**Lo que aprendimos.** Un toque que se pierde en silencio es peor que un botón deshabilitado: el
usuario concluye que la app está rota. Cuando una regla ("ocupado") se aplica botón por botón, siempre
queda alguno sin cubrir; conviene que la regla viva en un solo lugar y que la pantalla la consulte.

**De acá salió…** El resto de la Fase 1: confirmar el guardado de una tirada (N4) y los textos que
tapan la mesa (N2 y N3).

---

## Capítulo 25 · Descubrir y guardar sin esfuerzo (Fase 2 del plan de testeos)

**El pedido.** La Fase 2 del plan pedía "descubrimiento y claridad": cinco cosas que los testers no
encontraban o hacían con demasiado esfuerzo. **N5**: cambiar el color de todos los dados tardó 30 s y
55 s en los dos videos. **A1**: el historial no se descubre solo. **A2**: escribir el nombre al guardar
llevó unos 20 s. **N6**: el nombre guardado se corta en el chip. **N7**: con el teclado abierto la hoja
de Guardadas queda corta. (N4, N2 y N3 son de la Fase 1 y no se tocaron acá.)

**La solución.**
- **N5.** La opción ya existía, pero se llamaba "Pintar los dados de la mesa" y era el segundo renglón
  de un menú larguísimo. Ahora es el **primero**, se llama "Todos los dados", lleva la muestra del color
  que se va a aplicar y dice qué hará ("Pintar los 5 dados de la mesa con «Rojo»"); con la mesa vacía
  está apagado y explica por qué ("Agregá dados a la mesa primero"). Arriba de la lista de colores hay
  una línea que aclara que ese color es "para los dados nuevos", y "Por tipo" pasó a "Un color por tipo
  (de dado)". Un acceso directo desde la barra de la mesa se evaluó y **no se hizo**: la barra ya tiene
  tres controles y el menú es el sitio donde la persona ya mira cuando piensa en "color".
- **A1.** El chip Historial muestra un **contador** (hasta 50, el tope del historial). Mientras la
  persona no lo abrió nunca, el borde toma el acento del ambiente y el contador late; al abrirlo se
  guarda (DataStore, `historial_descubierto`) y no vuelve a resaltarse. No se usó un globo flotante
  porque los avisos que tapan los dados son justo la queja N2/N3.
- **A2.** El campo del nombre viene **prellenado con la notación** ("2d6 + 1d4") y "Guardar" ya está
  habilitado: guardar es un toque. Si ya hay una guardada con ese nombre, propone "… (2)", "… (3)":
  guardar no pisa otra sin querer. Al tocar el campo queda todo seleccionado, así escribir reemplaza.
  Tras guardar, el campo se vacía y el ítem aparece en la lista.
- **N6.** El atajo de una guardada admite hasta 232 dp (antes 168) y, si aun así se corta, **mantenerlo
  apretado** muestra el nombre completo. Como un chip de Material no tiene toque largo, es un `Surface`
  propio con `combinedClickable`, con la misma zona táctil de 48 dp.
- **N7.** El contenido de la hoja lleva `imePadding()` y la lista `weight(1f, fill = false)`: con el
  teclado abierto la hoja sube entera y la lista se achica en vez de quedar tapada.
- La lógica que se puede probar sin Android quedó en Kotlin puro: `NombreGuardada.sugerido`,
  `IndicioHistorial` (cuándo resaltar y el contador) y `textoTodosLosDados`.

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| No compilaba `weight` en la pestaña Guardadas | La función no estaba en un `ColumnScope` | Se declaró como extensión de `ColumnScope` |
| Gradle no encontraba el SDK en el worktree | `local.properties` no se versiona | Se copió del repositorio principal (queda fuera del commit) |
| Los scripts de adb fallaban con rutas | Git Bash convierte `/sdcard/...` en una ruta de Windows | `MSYS_NO_PATHCONV=1`, y `pull` a un nombre relativo |
| Python no podía imprimir "↻" del volcado | Consola en cp1252 | `PYTHONIOENCODING=utf-8` |

**Verificación.** 147 tests (8 nuevos: nombre propuesto, vacío, repetido sin importar mayúsculas, largo
máximo, resaltado y contador del chip, y el texto de "Todos los dados"), todos en verde. En el Realme
`98f28f4a`, con volcados de `uiautomator` y capturas recortadas: el chip mostró "Historial · 50" con
borde de acento y, tras abrirlo, volvió al borde normal; el campo vino con la notación y un toque en
"Guardar" creó la guardada; con el teclado abierto se vieron el campo y dos ítems de la lista (antes
ninguno); "Todos los dados" pintó los 5 dados de rojo; el toque largo mostró el nombre completo. Cierres
(`FATAL EXCEPTION`): 0. **No se probó** con una persona nueva (la meta de "color en menos de 10 s" y
"guardar sin preguntar" es de la Fase 4), ni en teléfonos angostos o con TalkBack; el toque largo usa un
`Toast`, que tapa un momento los dados.

**Lo que aprendimos.** Muchas veces la función ya está y lo que falta es el **nombre y el lugar**: "Pintar
los dados de la mesa" en el segundo renglón no se encontraba; "Todos los dados" primero, sí. Y un valor
por defecto bueno (la notación como nombre) vale más que una pantalla más rápida.

**De acá salió…** La Fase 3 (pulido: barra del sistema sobre LANZAR, motivo de LANZAR deshabilitado) y
la Fase 4 (nueva ronda de pruebas para medir tiempos). Idea: un toque largo con un tooltip propio en vez
de `Toast`.

---

## Capítulo 26 · El GIF más nítido y a lo pixel art (Fase 3 del plan de testeos)

**El pedido.** Al ver una tirada en Discord, el usuario notó que el contorno resaltado de los dados
salía unas tres veces más grueso que en el teléfono y con **puntas triples** en las esquinas, y que los
números de las caras claras salían grisáceos. Pidió más nitidez, pero con una condición: si cada mejora
alarga la publicación (hoy 3,5 s hasta "enviada", 566 KB por GIF), se descarta. Y un criterio de **pixel
art para los fondos**, porque el formato sólo tiene 256 colores.

**La solución.** Cuatro cambios chicos, medidos uno por uno con la misma tirada.
- **Contorno.** Los trazos de los dados usan unión y extremos **redondeados** (con el pico por defecto,
  las caras triangulares del d8 y el d20 se superponían en cada vértice: las "puntas triples"). Además,
  el ancho se escala con el ancho de la imagen respecto de una pantalla de 1080 px (`escalaTrazo`, nunca
  más de 1 ni menos de 0,45): en pantalla no cambia nada; en el GIF de 400 px el resaltado pasó de 3 px
  a 1,35 px.
- **Tramado de Bayer 4×4** al cuantizar cada cuadro (`PaletaGif.indice(argb, x, y)`). Sólo se trama donde
  la paleta no tiene un color parecido (los degradés); lo que ya está en la paleta (caras, texto,
  contorno) sale liso. Como depende de la posición y no del cuadro, el fondo quieto da los mismos índices
  y sigue sin pesar. La caché de "color más parecido" pasó de 15 a 18 bits para que el corrimiento del
  tramado no se pierda en el redondeo.
- **Fondo en escalones (queda apagado: ver abajo).** `EscenaTorre.escalones` (probado con 7; hoy 0 en el GIF y en pantalla) dibuja el cielo, los
  halos de las velas y la viñeta en tramos de color liso, con bordes limpios; el tramado suaviza sólo el
  paso de un escalón al otro.
- **Paleta repartida a propósito.** Además de los tres cuadros de muestra, se dibujan los dados solos
  (con y sin resaltado) y sus píxeles cuentan el doble al armar la paleta: la cara azul oscura de un dado
  ya no se come con los marrones de la madera.

**Se descartó el dibujo a doble resolución (800 px reducido a 400 con filtro):** bordes y números un poco
más suaves, y el archivo pesa 9 % menos, pero tarda 21 % más (unos 0,8 s de más en una tirada real) y la
paleta pierde matices de los dados. El usuario dijo que el tiempo manda: queda como opción apagada
(`supermuestreo = 2`).

**Los escalones no gustaron.** Al verlos en Discord, el usuario dijo que el fondo quedó "incluso peor": los
7 escalones se leen como anillos concéntricos oscuros alrededor de la torre. Se apagaron. El tramado solo
(sin escalones) ya elimina los anillos violáceos que la paleta de 255 colores dejaba en los halos y se ve
más parejo; el criterio de pixel art queda cubierto por el tramado de Bayer, no por el escalonado.

**Medición** (banco `BancoGif`, prueba instrumentada que compone la misma tirada inventada de 4 dados,
2 resaltados, 20 cuadros, en el Realme `98f28f4a`; 4 corridas alternadas por variante; una tirada real
tiene unos 34 cuadros, así que los tiempos reales son ~1,7 veces estos):

| Variante | Tiempo | Peso |
|---|---|---|
| Antes (sólo el contorno fino) | 1927 ms | 372 KB |
| + tramado y paleta repartida (**queda**) | 2057 ms (+7 %) | 382 KB |
| + fondo en escalones (probado, **apagado**) | 2128 ms (+10 %) | 348 KB (−7 %) |
| + doble resolución (descartado) | 2570 ms (+33 %) | 315 KB (−15 %) |

Estimación sobre la tirada real, con lo que queda (tramado y paleta): **unos 0,25 s más** de composición
(de 3,5 s a unos 3,75 s hasta "enviada") y un 3 % más de bytes. El tiempo real hasta "enviada" no se midió: requiere publicar en
el canal de Discord del usuario.

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| Con el tramado, las caras oscuras de los dados salían con textura de rejilla | Amplitud de 16 niveles y umbral bajo: caras con degradé suave tramadas | Amplitud 12 y umbral de error mayor: las caras salen lisas y el tramado queda en el fondo |
| La primera paleta repartida (dados ×8) estropeó la madera y el azul de los dados | Demasiado peso a los píxeles de dados dejó pocos colores para el piso | Peso ×2; el piso conserva sus tonos |
| El log de `adb` mostraba una sola corrida | `logcat` colapsa líneas repetidas | Se limpia el log y se lee tras cada corrida |
| Primeras mediciones con tiempos que saltaban 1,7 s → 3,4 s | Calor y carga del teléfono con corridas sueltas | Variantes alternadas, 4 corridas, y se compara la media |
| `gradle` sin SDK en el worktree | `local.properties` no se versiona | Se copió (queda fuera del commit) |
| Un test de "paleta repartida" daba lo mismo con y sin prioridad | El corte de mediana ya separa los colores muy distintos; la prioridad sólo se nota con colores cercanos y muy pocos lugares | El test usa un azul oscuro pegado a una rampa de marrones y una paleta de 3 |

**Verificación.** 150 tests (3 nuevos en `CodificadorGifTest`: el tramado acerca el promedio de cada
bloque al original y es determinista con repetición cada 4 filas; un color de la paleta no se trama; la
prioridad acerca el color de los dados), todos en verde. Comparación de cuadros antes y después de la
misma tirada, recortada con Pillow: el contorno es fino y continuo, sin picos; los degradés ya no hacen
bandas sino escalones con borde tramado; los números salen igual de legibles (el d6 blanco de la
tirada real queda por mirar en Discord). Cierres (`FATAL EXCEPTION`): 0. **No se probó** el envío real.

**Lo que aprendimos.** Medir cada paso con variantes **alternadas** vale más que cualquier estimación:
el teléfono se calienta y los tiempos de corridas sueltas engañan. Y en un formato con 256 colores, lo
barato (tramado, escalones, repartir la paleta) rinde más que lo caro (más resolución).

**De acá salió…** Mirar en Discord la tirada real con el d6 blanco. Idea: un cuadro por zona (dados /
fondo) con paletas separadas, si hiciera falta más fidelidad sin más tiempo.

---

## Patrones que se repitieron

1. **Imitar lo que haría una persona.** Verter de a poco, golpear la torre, empujar un dado montado,
   enderezarlo donde está: cada vez que la solución fue "natural", también fue robusta.
2. **Medir antes de suponer.** Latencia, empujones, forzados, tiempos de tirada, píxeles de color:
   los números guiaron cada decisión y quedaron como tests.
3. **Probar en el dispositivo real.** El emulador escondía problemas de rendimiento y de gestos, y
   generaba otros que no existían. Y un cambio hecho sin poder compilar (capítulos 12 y 13) no está
   terminado hasta compilarlo y correr los tests.
4. **Funciones puras para lo que se quiere probar.** Reglas, lector de caras, planificador de
   sonido y sombreado se testean sin Android.
5. **El algoritmo del pintor tiene un costo.** Ver capítulo 11.

## Capítulo 26 · Avisos que no tapan y un guardado que se nota (N2, N3, N4)

**El pedido.** Tres hallazgos de los videos de testeo que ni la Fase 1 ni la Fase 2 habían tocado:
el consejo "Para quitar un dado, mantenelo apretado… o tocá su –" se cortaba y tapaba la bandeja
(N2, V1 0:18, V2 0:12 y 0:18); el aviso "Quitaste un d6" tapaba atajos y dados cada vez (N3,
V1 0:24 y 1:30); y al guardar una tirada nadie veía si se había guardado: la persona preguntó
"¿se guardó?" (N4, V1 1:22).

**La solución.**
- **N2:** el consejo pasó a "Mantené apretado un dado para quitarlo" (38 letras, una línea en
  320 dp) y a duración corta.
- **N3:** el aviso "Quitaste un d6 · Deshacer" ya era una línea y uno solo a la vez (se descarta el
  anterior); lo que sobraba era el margen: flotaba 42 dp por encima de los atajos, encima de la
  mesa. Se lo pegó a la franja de los atajos sin pisarla.
- **N4:** al tocar "Guardar" se cierra el teclado, aparece "Guardada: <nombre>" dentro de la hoja
  (los avisos de la pantalla quedan tapados por la hoja), la lista se desplaza hasta el ítem nuevo y
  éste se resalta en verde 3,5 s. El aviso se anuncia a TalkBack (`liveRegion`).
- Los textos y sus límites de largo viven en `Avisos.kt` (puro Kotlin), con 5 tests nuevos.

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| La app se cerró al abrir (1 `FATAL EXCEPTION`, dos veces) | Para pegar el aviso a los atajos resté 8 dp al margen medido; mientras la barra inferior aún no se medía (alto 0) el padding quedaba negativo | `coerceAtLeast(0.dp)`. Después: 0 cierres |
| Compilación: `LocalFocusManager` sin resolver | Está en `ui.platform`, no en `ui.focus` | Importación corregida |
| El worktree no compilaba ("SDK location not found") | `local.properties` no se versiona y el worktree no lo tiene | Copiarlo del repo principal |
| Mi app murió "en frío" sin ningún cierre en el registro y Chrome quedó al frente | La sesión `fase-3` instaló su build en el mismo celular y reemplazó la mía | Reinstalar y repetir la prueba de corrido; recordar que dos sesiones no deben probar a la vez en el mismo teléfono |

**Números reales (celular 98f28f4a, 320 dp de ancho).**
- Aviso "Quitaste un d12": antes y=1631–1709 px con los atajos arriba en 1872 (hueco de 163 px,
  42 dp); ahora y=1693–1771 (hueco de 101 px, 26 dp, que incluye el margen propio y la sombra). Cuatro
  dados quitados seguidos con "−": un solo aviso visible, el último.
- Guardar: teclado visible antes (`mInputShown=true`), cerrado después; "Guardada: 1d20 + 1d6"
  visible y a los 3 s ya no; el contador de la pestaña pasó de 2 a 3; ítem a la vista sin desplazar a mano.
- 152 tests, 0 fallas. Cierres en la prueba final: 0.

**Lo que no se pudo verificar.** El consejo de quitar no volvió a aparecer en el teléfono (ya se mostró
las 2 veces permitidas y ese contador vive en DataStore); su ancho se calculó, no se vio. Tampoco se
repitió con una persona nueva (el criterio del plan: que no pregunte si se guardó).

**Lo que aprendimos.** Un aviso que "tapa" puede no ser un problema de tamaño sino de margen: medir los
límites con `uiautomator` mostró 42 dp de aire que no servían a nadie. Y una resta de márgenes tiene que
acotarse siempre en cero: el primer cuadro de Compose se mide antes que las barras.

**De acá salió…** Probar el consejo con una instalación limpia y con una persona nueva.

## Capítulo 27 · Auditoría de licencias y de la hoja Pro antes de producción

**El pedido.** Con 7 de los 14 días de prueba cerrada cumplidos, cerrar lo que bloquea la publicación:
el aviso de licencia de Cypher y los textos "borrador" de la hoja Pro.

**La solución.** Se auditó en vez de agregar. Cypher no necesita aviso: el 29/11 Lucas decidió
nombrar el modo por su mecánica ("d20 × 3 con intrusión") y no adherir a la Cypher Open License. Ningún
sistema con licencia se nombra en la interfaz salvo Forged in the Dark y Fate, que ya tienen su aviso
literal en Ajustes → Licencias. Daggerheart e Ironsworn aparecen como "Dual d12" y "Acción contra desafío".
La hoja Pro ya tenía la opción A elegida; se contrastó con el código (7 tipografías − 2 gratis = "5 más",
torres de castillo y cuero Pro, estilos gema/metal/mármol Pro) y se corrigió el comentario que seguía
diciendo "BORRADOR".

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| Se creyó que faltaba el aviso de Cypher | Una nota vieja de la bitácora lo daba por pendiente | Se leyó `HojaLicencias.kt` y `SistemasDeSuma.kt`: la decisión ya estaba tomada y aplicada |
| El comentario de `HojaPro.kt` decía "BORRADOR" | Nadie lo actualizó tras elegir la opción A | Comentario corregido, sin cambios de comportamiento |

**Lo que aprendimos.** Antes de dar un pendiente por cierto, verificarlo en el código: las notas envejecen más rápido que las decisiones aplicadas.

**De acá salió…** Un build con todo lo posterior al versionCode 4 y las pruebas de Discord sin conexión, gama baja y TalkBack.

## Capítulo 28 · La caja de cuero opaca en el Galaxy A12 (F1): lo que se probó y se descartó

**El pedido.** Una tester de México vio las torres negras en su Galaxy A12; con el AAB 4 el castillo
quedó bien, pero la caja de cuero seguía oscura y sin el brillo violeta de las velas.

**Lo que se probó.** Se sospechó de `drawVertices` (colores por vértice) en la GPU Mali-G52 y se lo
reemplazó por dibujo con `drawPath`: primero un degradado entre dos esquinas (se veían cuadros en los
bordes de las baldosas) y después una grilla de sub-baldosas con color bilineal (suave, sin cuadros).

**Por qué se descartó.** Midiendo en el Realme (build debug, 12 tiradas de 6 dados con la caja de
cuero): con `drawVertices` la mediana de un cuadro fue de **48 ms** (17,8 % de cuadros lentos); con la
grilla de sub-baldosas, **400 ms** (86 %). Cada baldosa pasaba de 2 a hasta 18 llamadas de dibujo. Un
arreglo especulativo para un teléfono que no se puede probar no justifica volver 8 veces más lenta la
torre en todos los demás. Se volvió al código anterior (`drawVertices` con `Paint` blanco, y desde
Android 13).

**Estado.** F1 sigue abierto: es estético (la caja se ve con color, solo más apagada) y la causa en la
Mali-G52 es una hipótesis sin verificar. Para cerrarlo hace falta una prueba en ese teléfono (por
ejemplo, la tester instalando un build de prueba, o el informe previo al lanzamiento de Play). Mientras
tanto, la caja de cuero se ve bien en Adreno (Realme) y en la A33.

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| Cuadros visibles entre baldosas con el degradado de dos esquinas | El degradado no coincide con el color de las otras dos esquinas, que comparten las baldosas vecinas | Grilla de sub-baldosas con color bilineal |
| Esa grilla multiplicó por 8 el tiempo por cuadro | De 2 a hasta 18 dibujos por baldosa | Descartada; se volvió a `drawVertices` |

**Lo que aprendimos.** Medir antes de dar un arreglo visual por bueno: la captura se veía perfecta y
el teléfono andaba a 2 cuadros por segundo. Y un arreglo que depende del driver no se cierra sin la GPU
del problema.

**De acá salió…** Pedirle a la tester una prueba del cuero en su A12 con un build de prueba, o dejarlo
como detalle estético conocido.

## Capítulo 29 · Cierre de pendientes en el teléfono: Discord sin conexión y barra de estado

**El pedido.** Antes de producción, probar en un teléfono real lo que solo cubrían los tests (la
bandeja de salida de Discord sin red) y cerrar el pendiente de la barra de estado en pantalla completa.

**Discord sin conexión (Realme, 320 dp, webhook de mentira con formato válido para no tocar ningún canal).**
- Sin red, la tirada sale en el historial y queda "Discord · esperando para enviarse"; arriba aparece
  "Discord · en cola, sin conexión" (con "· 2 tiradas" si hay más). La cola se guarda en el teléfono.
- A los 10 minutos las tiradas en cola caducan: el indicador desaparece y el historial dice
  "Discord · no se envió".
- Al volver la red la app se despierta sola, intenta enviar, Discord contesta que el webhook no existe y
  la app apaga el envío con el aviso "Discord ya no reconoce el webhook…". La cola queda vacía.
- Lo que no se probó: la entrega real con varias tiradas en cola (necesita un webhook real; el envío real
  se había verificado en el capítulo 21 y el orden está cubierto por tests).

**Barra de estado en pantalla completa.** Las hojas inferiores son ventanas aparte y no heredaban las
barras ocultas: la barra de estado reaparecía al abrir una hoja y se quedaba al cerrarla. Ahora
`OcultarBarrasEnHoja()` (primera línea de cada `ModalBottomSheet`) la oculta también en la hoja, y el modo
inmersivo vuelve a ocultar las barras cuando la ventana principal recupera el foco.

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| El "modo avión" por `adb` no cortaba la red (el ping seguía andando) | ColorOS vuelve a prender el Wi-Fi | `svc wifi disable` y `svc data disable`, y comprobar con ping |
| Con la red apagada el teléfono pidió confirmar la instalación y no dejó instalar por cable | La verificación de riesgos del instalador necesita internet | Aprobar el aviso en el teléfono, o volver a prender la red antes de instalar |
| Un toque ciego cayó en Opciones de desarrollador y cambió "tiempo límite de autorización de adb" | La app había salido al frente por dos "atrás" seguidos | Se restauró el valor por defecto (7 días); desde entonces cada toque comprueba que la app esté al frente |

**Lo que aprendimos.** Un "modo avión" simulado por línea de comandos hay que verificarlo con un ping, y
conviene que el script de pruebas se niegue a tocar la pantalla si la app no está al frente.

**De acá salió…** Probar la entrega real con tiradas en cola y un webhook propio, y repetir la
prueba de la barra de estado en el A33 (botones de navegación).

## Capítulo 30 · Decisiones de lanzamiento: edad y copia de seguridad

**Edad.** La audiencia declarada en Play será 13–15, 16–17 y 18+, sin menores de 13. Así no entra la
política de Familias (más revisión y límites de anuncios y SDKs), y coincide con la edad mínima de
Discord (13, o 16 en algunos países), que es una función opcional de la app.

**Copia de seguridad.** Se mantiene `allowBackup="true"`. Las reglas (`backup_rules.xml` para Android 11
o anterior y `data_extraction_rules.xml` para Android 12 o superior) ya excluyen
`datastore/discord.preferences_pb`, donde está la URL secreta del webhook; en un teléfono nuevo se vuelve
a pegar. Historial, ajustes y skins sí se respaldan.

**Falta (a mano, en Play Console y en la web).** Que la política de privacidad
(rolesencia.com/privacidad/dado-dice) y la declaración de seguridad de datos digan lo mismo: el webhook
queda solo en el teléfono, no se respalda y se envía únicamente a Discord. Y cargar la audiencia
13–15, 16–17 y 18+.

## Capítulo 31 · Capturas de la ficha para celular, tablet y plegable

**El pedido.** La ficha de Play tenía 8 capturas de teléfono y ninguna de tablet de 7"/10" ni de
plegable. No hay tablets ni plegables a mano: había que simularlos, validar tamaño y aspecto, y no
subir nada todavía.

**La solución.** Todo por adb, sin tocar el código. En el Realme, `wm size 1240x2480` para que la app
se arme en 1:2 exacto (después `wm size reset`; la densidad 620 es del usuario y no se toca). Para el
resto, el AVD `Resizable_Experimental` (API 36) con `wm size`/`wm density` por formato: tablet 10"
2560x1440 a 180 dpi (1422x800 dp), tablet 7" 1920x1080 a 288 dpi (1067x600 dp), plegable 1840x1840 y
2208x1656 a 420 dpi, pantalla exterior 1080x1728. La app va en español con
`cmd locale set-app-locales com.rolesencia.diceroller.debug --locales es-AR`. Las escenas se arman
tocando por texto (`uiautomator dump`) y se tira en bucle hasta que el volcado muestre el resultado
buscado (¡20 natural!, ¡Crítico!, ¡Éxito legendario!). Un script final comprueba lados, relación y peso
y arma una hoja de contactos por formato. Las imágenes quedan en `store_assets/`, que no entra al repo.
El procedimiento para rehacerlas, con los scripts, está versionado como skill en
`herramientas/capturas-play/` (`SKILL.md` + `scripts/`).

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| El Realme mide 1240x2772 y la ficha pide 1:2 | Recortar cortaba la barra superior o los botones | `wm size 1240x2480` y escalar a 1200x2400 |
| `screencap` del emulador traía texto antes del PNG | El AVD redimensionable tiene varias pantallas y avisa | Cortar todo lo anterior a la firma `\x89PNG` |
| Los toques por coordenadas fallaban en tablet | Las hojas se mueven al primer toque y el centro de la pantalla no es el fondo | Buscar por texto en cada paso y cerrar con BACK |
| Pantallas verticales anchas (tablet 9:16, plegable 3:4) | La cámara de la mesa se acerca: dados gigantes, paredes de la torre fuera de cuadro | Las capturas de tablet se hicieron en horizontal; queda anotado como pendiente de diseño |

**Lo que aprendimos.** Un emulador redimensionable con `wm size` alcanza para mirar una app en
cualquier forma de pantalla, y ahí aparece lo que el teléfono esconde: el encuadre de la mesa depende
de la forma, no solo del ancho.

**De acá salió…** Revisar el encuadre de la cámara en pantallas verticales anchas y el creador de sets
en horizontal (queda casi vacío).

## Capítulo 32 · Caja de cuero sin sombreado por vértice y Fate con "aumentos"

**El pedido.** Dos arreglos para el AAB 5, cerrados el 10/12. Una tester con un Galaxy A12 (Mali-G52,
Android 13) vio la caja de cuero opaca con el Pro activo, y en cambio bien en la vista previa de la
hoja Pro (F1). Y Fate mostraba "shifts" en inglés con la interfaz en español.

**La solución.** La caja de cuero ya no usa `drawVertices` en ningún teléfono: sus caras van con
`drawPath` y un color liso (`DibujoTorre.kt`, `suave` exige `modelo.id != "cuero"`). Madera y castillo
siguen con sombreado suave en Android 13+. Fate usa un plural propio, `fate_aumentos`: "+1 aumento",
"+2 aumentos" en español; "+1 shift", "+2 shifts" en inglés.

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| Cuero opaco en el A12 solo con el Pro activo | Sin confirmar. La hipótesis es `drawVertices` en la Mali-G52 | Cuero siempre plano |
| La primera explicación decía que la vista previa usaba el dibujo plano | Falso: la vista previa de la hoja Pro pasa por el mismo `EscenaTorre.dibujarTesela` | Se corrigió el comentario; la diferencia que vio la tester puede venir de otro lado |
| "shifts" en español | El texto del resultado de Fate estaba fijo en inglés | Clave `Clave.FATE_AUMENTOS` con plurales en `values` y `values-en` |

En el Realme (10/12), contra el build del 09/12 con la misma tirada en la caja de cuero, cambia el 0,4 %
de los píxeles y ninguno de forma marcada. Gfxinfo en dos lanzamientos de 6 dados: mediana de 69 y 85 ms
por cuadro, sin el salto a 400 ms del intento por sub-baldosas (no se midió una base vieja en las mismas
condiciones). Imagen: `OUTPUTS/2026-12-10-f1-cuero-antes-despues-realme.jpg` del Grimorio. Tests: 251/251.

**F1 queda "probable, sin confirmar"** hasta que la tester del A12 pruebe el AAB 5.

**Lo que aprendimos.** Antes de usar una diferencia como pista ("en la vista previa se ve bien"),
conviene leer en el código si de verdad son dos caminos distintos. Acá eran el mismo.

**De acá salió…** Confirmar F1 con la tester del A12 en el AAB 5.

## Capítulo 33 · La letra del teléfono y las cajas de medida fija

**El pedido.** Lucas mandó dos capturas (13/12): en el Samsung A33 el número debajo de cada dado quedaba
cortado por el borde del carrusel, y en el Realme se veía bien. Después preguntó si probar al 150 %
aseguraba que se viera bien con cualquier ajuste. No lo aseguraba: al 200 % se cortaban también «Guardar»,
«TIRADA» y «DADOS», y desaparecía el detalle del resultado.

**La solución.** Lucas eligió entre tres opciones con imagen. Lo que se lee (el resultado y los números de
los dados) crece siempre y **su caja crece con él**. Los botones de la pantalla principal crecen hasta un
tope: 130 %, o 110 % en pantallas de menos de 360 dp. Todo vive en `LetraDelSistema.kt`; con la letra al
100 %, el marcador (104 dp) y la fila de dados (108 dp) miden lo mismo que antes.

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| El número del carrusel se cortaba en el A33 | El A33 tiene la letra al 115 %; la fila medía 108 dp fijos y el renglón heredado del tema (24 sp) ya no entraba al 100 % | Renglón explícito de 16 sp y alto calculado (`altoFilaDados`) |
| El detalle del resultado seguía cortado aunque la banda creciera | Se sumaron los renglones y se convirtieron en bloque. Desde Android 14 la letra chica crece más que la grande | Se convierte renglón por renglón |
| Faltaban unos dp | Compose agranda el renglón en proporción a su letra, no por su propio valor en sp | `altoRenglon` = letra en dp × (renglón ÷ letra) |
| Con tope de 130 %, en 320 dp se cortaban «Guardar» y «DADOS» | El tope se había elegido mirando 384 dp | Tope de 110 % por debajo de 360 dp |

**Cambio de rumbo el mismo día: tope de 115 % en toda la app.** Al revisar las hojas al 200 % aparecieron
cortes en cinco. Lucas propuso volver atrás: la app está diseñada al milímetro, ¿no convenía poner la letra
en `dp`? Se compararon 100, 115, 130 y 200 % con capturas y eligió **115 %**. El tope está en un solo lugar:
`limitarLetra()`, que `MainActivity` llama en `attachBaseContext`. Alcanza a la pantalla, las hojas y los menús.

**Cómo saber qué palabras se van a cortar.** Una palabra se parte cuando es más ancha que su lugar. Compose
informa dónde termina cada renglón, así que se puede preguntar en vez de mirar. `TextosCortadosTest` abre las
hojas sin teléfono, en 320 dp, en español e inglés, al 100 y al 115 %, y revisa cada texto:

1. ¿Un renglón termina en medio de una palabra? Compose no lo cuenta como error.
2. ¿El texto es más ancho o más alto que su lugar, termina en "…" o le faltan renglones?
3. ¿Un marco (`Modifier.border`) se dibuja sobre sus bordes?

Antes de corregir nada encontró las mismas palabras que se habían visto en el Realme, sin falsas alarmas.

| Palabra | Por qué no entraba | Solución |
|---|---|---|
| «Disadvantage», ya al 100 % | Las tres opciones medían lo mismo, aunque «Normal» es mucho más corta | `SelectorSegmentado`: si no entran parejas, el ancho se reparte según la palabra |
| «Aguamarina», ya al 100 %; «Esmeralda», «Pergamino», «Turquoise» y «Parchment» al 115 % | Cinco dados por fila dejan unos 55 dp por nombre | `SinPartirPalabras`: solo esa palabra se achica lo justo |
| «Volver a la tirada sugerida» fuera de alcance | La hoja Tirada no se podía deslizar | Ahora se desliza |

**Verificación.** 319 pruebas, 32 del detector. En el Realme, con el teléfono al 200 %, en español e inglés, y
al 100 %: pantalla principal, Tirada, Ajustes y la parte de arriba de los sets, sin cortes y con 0 cierres. El
detector no abre la pantalla principal, los menús ni la solapa de dados: eso se mira en el teléfono.

**Lo que aprendimos.**
- **Se escribe en `sp` y se limita por código.** No hace falta pasar todo a `dp` para cuidar un diseño: un solo
  número decide cuánto puede crecer la letra (y, si hiciera falta, cuánto achicarse). En `dp` la decisión queda
  repartida en cada texto, y volver atrás es reescribirlos todos. Un tope de 100 % da lo mismo que `dp`.
- El límite es una decisión de producto con un costo: quien necesita la letra muy grande no la tiene.
- Fijar la letra no garantiza que todo entre: dos palabras ya se cortaban al 100 %. El otro idioma corta tanto
  como la letra grande.
- Una prueba solo ve lo que se le pregunta. Al ganar lugar para «Aguamarina», el marco del set elegido pasó a
  tapar los bordes de su nombre con todo en verde, y se vio en el A33. El detector ahora también compara cada
  texto con los marcos que lo rodean. Se comprobó con el código anterior: encontró esa falla y dos más.
- Lo que se puede medir no se busca a ojo. Mirar hoja por hoja llevó horas; el detector tarda un minuto.

**De acá salió…** La regla 24 de la [guía de UX](GUIA_UX_UI.md) y el detector, que corre con las demás pruebas.

## Capítulo 34 · Dos filas con el mismo nombre

**El pedido.** El día del lanzamiento (25/12), Lucas tocó «Set» en Suma Libre y la app se cerró. Le pasaba
con «Un color por tipo» y no en los demás sistemas. Su hipótesis: ese set no estaba en la lista.

**La solución.** Era al revés: el set estaba dos veces. Cada fila de la hoja llevaba como clave el primer set
que mostraba. En Suma Libre «Un color por tipo» encabeza «De este sistema» y también su propio bloque, y una
lista de Compose con dos claves iguales a la vista cierra la app. Ahora la clave es el bloque más el número
de fila, así que ningún set puede repetirla.

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|
| El cierre parecía depender del set elegido | Suma Libre pone «Un color por tipo» al entrar, y por eso siempre estaba asignado | Un test con cinco sets distintos: se cerraba con todos |
| Los tests no lo vieron | La hoja de sets solo se abría en d20 | `HojaSkinsTest` la abre completa en los 17 sistemas |

Lucas eligió solo el arreglo del cierre: en Suma Libre «Un color por tipo» se ve en los dos bloques, como ya
pasaba con Rojo en Forged in the Dark.

**Verificación.** `HojaSkinsTest` falla sin el arreglo y pasa con él; 364 pruebas en verde. En el A33: abrir los
sets en Suma Libre, recorrer la lista entera, elegir Grises y volver a abrir, con 0 cierres.

**Lo que aprendimos.** La clave de una fila sale de su lugar en la lista, no de lo que muestra: el contenido se
puede repetir por una decisión de producto (el set sugerido de un sistema, 10/12) tomada en otro archivo. Y si
una hoja depende del sistema de juego, se prueba en todos.

**De acá salió…** El arreglo para la versión siguiente a la 11, la primera pública.

## Árbol de ideas: cómo una feature trajo la siguiente

```
Lanzador de un dado ──► muchos dados + reglas de rol
        │
        └─► ¿quién decide el número? ──► dos modos (física / predeterminado) + sonido
                                │
                                └─► muchos dados en pantalla ──► solapa lateral con íconos 3D
                                                │
                                                ├─► dados superpuestos ──► SAT + proyección
                                                └─► elegir colores ──► skins, contraste, creador
                                                                │
                                                                └─► estilos (metal, gema, mármol…)
        ┌───────────────────────────────────────────────────────┘
        └─► una forma más teatral de tirar ──► TowerDice (3 torres)
                    │
                    └─► atascos con muchos dados ──► vertido, lengua, golpecito, reposo promediado
                                │
                                └─► "relanzar lejos" es antinatural ──► lectura respecto del apoyo
                                                │
                                                └─► dados en rampas y montones ──► toma cenital
                                                                │
                                                                └─► color distinto en la cenital ──► reflejos vs. luz difusa
                    ┌───────────────────────────────────────────┘
                    └─► torres más lindas ──► ambiente, luz, aberturas medievales
                                │
                                └─► dados que aparecen de golpe ──► entrada desde fuera de la pantalla

Informe de UX sobre gráficos dominantes ──► sin manija lateral, carrusel de dados, saltar la tirada, modo zurdo
        └─► carrusel con dados 3D y resultados grandes ──► mantener apretado en la mesa también quita
                └─► amarillo fijo y dados de la misma gama ──► acento y paleta "Por tipo" por ambiente
        └─► "no hay forma de saber que se puede quitar" ──► "−" visible, pista en el momento justo
        └─► torres que suenan parecido ──► perfil acústico por lugar (madera aguda, cuero apagado)

Investigación de apps pagas ──► mesa a pantalla completa (interfaz superpuesta, hojas, inmersivo)
        └─► sus atajos ──► historial, "otra vez", guardadas, ventaja con pulsación larga, agitar, voz
                └─► "compartir una tirada con el grupo" ──► tiradas a Discord (webhook, bandeja de salida, tirada oculta)

Auditoría en un teléfono de 320 dp ──► hallazgos medidos (contraste del veredicto, d20 fuera de la fila, textos cortados)
        ├─► valores elegidos a mano ──► esas tiradas no se publican en Discord
        └─► el número manda (placa, CD opcional), atajos en la franja del pulgar, dados en uso primero, paleta completa
```

## Ideas pendientes (de dónde salieron)

| Idea | Surgió de |
|---|---|
| Pre-simular al apoyar el dedo, para esconder la latencia con 20–30 dados | Capítulo 2 (medición de latencia). |
| Girar los números en la cenital para que se lean derechos | Capítulo 9 (algunos números quedan de cabeza). |
| Atenuar la torre del castillo en la cenital (queda muy cerca de la cámara) | Capítulo 11. |
| Otras aberturas para el cuero (ojos de buey con aro de latón, calado, escudo) | Capítulo 11 (opciones no elegidas). |
| Que en la bandeja los dados también entren desde fuera de la pantalla | Capítulo 14. |
| Sugerir skins que contrasten con cada escenario | Capítulo 16. |
| "Conectar con Discord" sin copiar un webhook: el permiso `webhook.incoming` de OAuth2 deja elegir servidor y canal en la propia pantalla de Discord, y el webhook nace con el nombre y la imagen de la aplicación. Hace falta registrar una aplicación en Discord, y resolver dónde guardar su clave: la documentación pide la clave secreta para canjear el código | Capítulo 22. |
| Probar la tirada animada en "Críticos", con una tirada salteada, en la bandeja y en un teléfono de gama baja; decidir si "Críticos" debería venir por defecto | Capítulo 23 (lo que no se pudo verificar). |
| Compartir la tarjeta de la tirada con cualquier app (WhatsApp, Telegram): la última ya queda guardada en la caché | Capítulo 22. |
| Que el desglose del marcador siga el orden de las fichas del carrusel | Capítulo 20. |
| Probar la pantalla nueva en un teléfono ancho y con TalkBack | Capítulo 20 (lo que no se pudo verificar). |
| Tiradas con muchos dados: las fichas con resultado todavía pueden pasarse del ancho en 320 dp | Capítulo 20 (con seis dados, la del d20 queda cortada). |

Las ideas que salieron de la investigación de la competencia están en
[INVESTIGACION_COMPETENCIA.md](INVESTIGACION_COMPETENCIA.md) §4.

---

## Plantilla para el próximo capítulo

```markdown
## Capítulo N · Título

**El pedido.** Qué se quería y por qué (con las palabras de quien lo pidió, si ayudan).

**La solución.** La idea central.

**Problemas y soluciones.**

| Problema | Causa | Solución |
|---|---|---|

**Lo que aprendimos.** La lección que sirve fuera de este proyecto.

**De acá salió…** La idea o el pedido siguiente.
```
