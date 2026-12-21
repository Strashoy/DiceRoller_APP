package com.rolesencia.diceroller.ui.mesa3d

import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.runtime.mutableFloatStateOf
import com.rolesencia.diceroller.ui.theme.LocalAmbiente
import com.rolesencia.diceroller.ui.theme.LocalAcento
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import android.view.HapticFeedbackConstants
import androidx.compose.ui.platform.LocalView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntRect
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.rolesencia.diceroller.fisica.Poliedros
import com.rolesencia.diceroller.fisica.Vec3
import com.rolesencia.diceroller.tirada.torre.ModeloTorre
import com.rolesencia.diceroller.sensorial.MaterialMesa
import com.rolesencia.diceroller.tirada.ConfigMesa
import com.rolesencia.diceroller.tirada.GeneradorLanzamiento
import com.rolesencia.diceroller.tirada.DadoVisual
import com.rolesencia.diceroller.tirada.FrameMesa
import com.rolesencia.diceroller.tirada.Gesto
import com.rolesencia.diceroller.tirada.SesionTirada
import kotlinx.coroutines.isActive
import kotlin.math.hypot

private const val ALTO_PARED = 3.5f
/** Lo que tarda en reconocerse una pulsación larga (el estándar de Android ronda los 400–500 ms). */
private const val PULSACION_LARGA_MS = 500L
/** Altura de la cámara cenital del resultado (cm). */
private const val ALTO_CENITAL = 40f
/** Medio lado mínimo del encuadre del resultado: un solo dado no ocupa toda la pantalla. */
private const val MEDIO_ENCUADRE_MINIMO = 4.5f

/**
 * Bandeja 3D. Es "tonta" a propósito: no sabe de modos ni de reglas.
 * Si hay [sesion], la avanza en cada cuadro con el tiempo real y dibuja lo que devuelve;
 * si no, dibuja [dadosQuietos]. Deslizar el dedo sobre la mesa lanza con esa dirección y fuerza.
 */
@Composable
fun MesaDados3D(
    mesa: ConfigMesa,
    material: MaterialMesa,
    sesion: SesionTirada?,
    dadosQuietos: List<DadoVisual>,
    destacados: Set<Int>,
    preparando: Boolean,
    puedeLanzar: Boolean,
    onCuadro: (FrameMesa, Long) -> Unit,
    onSesionTerminada: (SesionTirada) -> Unit,
    onGesto: (Gesto) -> Unit,
    onProporcion: (Float) -> Unit,
    modifier: Modifier = Modifier,
    /** Torre de dados; null = bandeja sola. */
    modelo: ModeloTorre? = null,
    /**
     * Franjas del lienzo tapadas por la interfaz superpuesta (barras, botón de lanzar…). La mesa se
     * dibuja a sangre en todo el lienzo, pero la cámara encuadra la bandeja y el resultado dentro
     * del área que queda libre, para que ningún dado quede escondido detrás de un botón.
     */
    areaUtil: PaddingValues = PaddingValues(),
    /**
     * Acercar la cámara a los dados quietos, como en la vista del resultado. Lo usa el probador de
     * skins (29/11): una skin se aprecia de cerca, no en la vista general de la mesa.
     */
    acercarDados: Boolean = false,
    /**
     * Con torre: avisa desde qué altura (cm) un dado soltado sobre la boca queda entero por encima
     * del borde superior de la pantalla. Así los dados entran cayendo desde fuera de cuadro.
     */
    onAlturaEntrada: (String, Float) -> Unit = { _, _ -> },
    /** Mantener apretado un dado de la mesa (sin tirada en curso): se lo quiere quitar. */
    onMantenerDado: (Int) -> Unit = {},
    /**
     * Al terminar una tirada no salteada: el tiempo entre cuadros (ms) de la caída, solo con la cámara quieta. No
     * entran el paso a la vista de arriba, el corte al lanzar ni la vuelta a la torre (20/12, ver `Fluidez`).
     */
    onFluidez: (List<Float>) -> Unit = {},
    /**
     * La cámara está por dejar la toma de arriba del resultado para volver a la vista general (sola a los 10 s, o
     * con un toque). Se avisa antes de moverla: así quien escucha puede cambiar la torre primero (20/12, Lucas).
     */
    onVistaGeneral: () -> Unit = {},
    /**
     * Pedido de "foto" del resultado: cuando no es null, la mesa entrega por [onFoto] una imagen de
     * los dados tal como quedaron, apenas la cámara termina de bajar a la toma cenital. El valor
     * identifica la tirada (cambia en cada pedido).
     */
    pedidoFoto: PedidoFoto? = null,
    /** La imagen de la tirada en curso, para armar mientras los dados caen (con Discord, 12/12). */
    anticipo: AnticipoFoto? = null,
    /** La tarjeta ya armada: JPEG, o GIF si [animado]. null si no se pudo. */
    onAdjunto: (clave: Long, adjunto: ByteArray?, animado: Boolean) -> Unit = { _, _, _ -> }
) {
    var dibujo by remember { mutableStateOf(dadosQuietos) }
    val escena = remember(modelo) { modelo?.let { EscenaTorre(it) } }
    val cuadro by rememberUpdatedState(onCuadro)
    val terminada by rememberUpdatedState(onSesionTerminada)
    val medirFluidez by rememberUpdatedState(onFluidez)
    val contexto = LocalContext.current
    // El acento del ambiente resalta los dados que deciden la tirada; leer el ambiente hace que la
    // mesa se vuelva a pintar si cambian los colores "Por tipo".
    val acento = LocalAcento.current
    LocalAmbiente.current
    val pintor = remember { PintorDados(SimbolosLegendarios(contexto)) }

    // Área útil en píxeles (izquierda, arriba, derecha, abajo).
    val densidad = LocalDensity.current
    val direccion = LocalLayoutDirection.current
    val izq = with(densidad) { areaUtil.calculateLeftPadding(direccion).toPx() }
    val arr = with(densidad) { areaUtil.calculateTopPadding().toPx() }
    val der = with(densidad) { areaUtil.calculateRightPadding(direccion).toPx() }
    val aba = with(densidad) { areaUtil.calculateBottomPadding().toPx() }
    var tamano by remember { mutableStateOf(IntSize.Zero) }
    val proporcion by rememberUpdatedState(onProporcion)
    // La profundidad de la bandeja sigue la proporción del área útil, no la del lienzo entero.
    LaunchedEffect(tamano, izq, arr, der, aba) {
        val w = tamano.width - izq - der
        val h = tamano.height - arr - aba
        if (w > 0f && h > 0f) proporcion(h / w)
    }

    val alturaEntrada by rememberUpdatedState(onAlturaEntrada)
    LaunchedEffect(tamano, izq, arr, der, aba, modelo, escena, mesa) {
        val m = modelo ?: return@LaunchedEffect
        val e = escena ?: return@LaunchedEffect
        if (tamano.width <= 0 || tamano.height <= 0) return@LaunchedEffect
        val camara = camaraGeneral(e, mesa, tamano.width.toFloat(), tamano.height.toFloat(), izq, arr, der, aba)
        alturaEntrada(m.id, alturaFueraDeCuadro(camara, m))
    }

    LaunchedEffect(dadosQuietos, sesion) { if (sesion == null) dibujo = dadosQuietos }

    // Vista del resultado: al terminar la tirada la cámara pasa a cenital y se acerca a los dados.
    // Vuelve a la vista general en cuanto empieza otra tirada o cambian los dados de la mesa.
    val vistaResultado = remember { Animatable(0f) }
    var idsResultado by remember { mutableStateOf<Set<Int>?>(null) }
    // Cambiar de escenario o de superficie reacomoda los dados para la próxima tirada: el resultado
    // anterior ya no está en la mesa, así que se vuelve a la vista general.
    LaunchedEffect(modelo?.id, material) { idsResultado = null }
    val enResultado = sesion == null && !preparando && idsResultado != null &&
        dadosQuietos.isNotEmpty() && dadosQuietos.map { it.dado.id }.toSet() == idsResultado
    // Con el resultado en pantalla, un toque alterna entre la vista cenital y la general (torre).
    var verGeneral by remember { mutableStateOf(false) }
    val cenital = (enResultado && !verGeneral) || (acercarDados && sesion == null && !preparando && dadosQuietos.isNotEmpty())
    val avisarVistaGeneral by rememberUpdatedState(onVistaGeneral)
    val alternarVista by rememberUpdatedState {
        if (enResultado) {
            if (!verGeneral) avisarVistaGeneral()
            verGeneral = !verGeneral
        }
    }
    LaunchedEffect(cenital) {
        // Con torre, al lanzar la cámara salta directo a la torre entera (19/12, decisión de Lucas): moverla con
        // los dados cayendo obliga a redibujar la torre entera en cada cuadro y en un teléfono lento se ve a saltos.
        // La ida a la toma de arriba y la vuelta sola a los 10 s siguen animadas: ahí los dados ya están quietos.
        if (!cenital && modelo != null && (sesion != null || preparando)) vistaResultado.snapTo(0f)
        else if (cenital) vistaResultado.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
        else vistaResultado.animateTo(0f, tween(500, easing = FastOutSlowInEasing))
    }
    // Con torre (19/12, idea de Lucas): a los 10 s de llegar a la toma de arriba, la cámara vuelve sola a la torre
    // entera. Así la próxima tirada arranca ya en la vista general, sin movimiento de cámara con dados cayendo.
    // Tocar la mesa vuelve a la toma de arriba y el plazo empieza de nuevo.
    LaunchedEffect(cenital, enResultado, modelo?.id) {
        if (modelo == null || !enResultado || !cenital) return@LaunchedEffect
        snapshotFlow { vistaResultado.value }.first { it >= 0.999f }
        delay(VUELTA_A_LA_TORRE_MS)
        avisarVistaGeneral()
        verGeneral = true
    }

    // Imagen del resultado: se dibuja fuera de la pantalla cuando la cámara llega a la toma cenital. Si el
    // jugador vuelve a la vista general o tira de nuevo antes, no hay imagen: quien la pidió sigue sin ella.
    val entregarAdjunto by rememberUpdatedState(onAdjunto)
    // Para la animación: las posiciones de los dados en los últimos segundos de la tirada. Guardar
    // una lista por cuadro no cuesta nada; el dibujo se rehace después, fuera de la pantalla.
    val grabacion = remember { ArrayDeque<Pair<Long, List<DadoVisual>>>() }

    // Con Discord y Resultado predeterminado (12/12): la imagen se arma mientras los dados caen, con la
    // caída ya calculada y fuera de la pantalla. Al asentarse, el pedido la encuentra lista.
    val preparadas = remember { HashMap<Long, CompletableDeferred<Pair<ByteArray?, Boolean>>>() }
    LaunchedEffect(anticipo?.id) {
        val a = anticipo ?: return@LaunchedEffect
        val lista = CompletableDeferred<Pair<ByteArray?, Boolean>>()
        preparadas.clear()
        preparadas[a.id] = lista
        val resultado = withContext(Dispatchers.Default) {
            val finales = a.sesion.estadoFinal()
            val gif = if (!a.animada) null else runCatching {
                AnimacionTirada.componer(contexto, mesa, material, modelo, a.sesion.caida(), finales, a.destacados, acento, a.datos)
            }.getOrNull()
            if (gif != null) gif to true
            else runCatching { AnimacionTirada.foto(contexto, mesa, material, modelo, finales, a.destacados, acento, a.datos) }.getOrNull() to false
        }
        lista.complete(resultado)
    }

    LaunchedEffect(pedidoFoto?.clave, cenital) {
        val pedido = pedidoFoto ?: return@LaunchedEffect
        // La imagen ya se armó (o se está terminando de armar) durante la caída: sale sin esperar a la cámara.
        val lista = pedido.anticipo?.let { preparadas[it] }
        if (lista != null) {
            val (imagen, animado) = lista.await()
            if (imagen != null) {
                entregarAdjunto(pedido.clave, imagen, animado)
                return@LaunchedEffect
            }
        }
        if (!cenital) return@LaunchedEffect
        snapshotFlow { vistaResultado.value }.first { it >= 0.999f }
        val area = IntRect(izq.toInt(), arr.toInt(), (tamano.width - der).toInt(), (tamano.height - aba).toInt())
        if (area.width < 64 || area.height < 64) return@LaunchedEffect
        val grabados = grabacion.toList()
        val finales = dibujo
        var animado = false
        val adjunto = withContext(Dispatchers.Default) {
            val gif = if (!pedido.animada) null else runCatching {
                AnimacionTirada.componer(
                    contexto, mesa, material, modelo, grabados, finales, destacados, acento,
                    pedido.datos
                )
            }.getOrNull()
            animado = gif != null
            // Sin animación (o si falló), la foto.
            gif ?: runCatching {
                AnimacionTirada.foto(
                    contexto, mesa, material, modelo, finales, destacados, acento,
                    pedido.datos
                )
            }.getOrNull()
        }
        entregarAdjunto(pedido.clave, adjunto, animado)
    }

    // Tocar la mesa mientras ruedan los dados adelanta la tirada hasta el final (como piden los
    // usuarios de otras apps de dados: la física es linda, pero no siempre hay ganas de esperarla).
    // Un solo estado para toda la vida de la mesa (el gesto lo captura una vez); se reinicia en cada tirada.
    var saltar by remember { mutableStateOf(false) }

    // Bucle de animación: un paso de sesión por cuadro de pantalla (vsync).
    LaunchedEffect(sesion) {
        saltar = false
        PerfilDibujo.leer()
        val actual = sesion ?: return@LaunchedEffect
        grabacion.clear()
        // La física va en otro hilo, un cuadro adelantada (19/12): mientras el hilo principal dibuja el cuadro que
        // ya está calculado, otro núcleo calcula el siguiente. En un Galaxy A12 la física era un cuarto del hilo
        // principal durante la caída en la torre. Se ve lo mismo, con un cuadro de demora (16 ms a 60 cuadros/s).
        // Solo el hilo de la física toca la sesión mientras rueda; acá se lee lo que devolvió.
        fun mostrar(frame: FrameMesa, ahora: Long) {
            dibujo = frame.dados
            cuadro(frame, ahora)
            grabacion.addLast(ahora to frame.dados)
            while (grabacion.size > 2 && ahora - grabacion.first().first > 2_500_000_000L) grabacion.removeFirst()
        }
        var anterior = withFrameNanos { it }
        var enCurso: Deferred<FrameMesa>? = null
        var terminadaYa = actual.terminada
        // Fluidez (20/12): solo los cuadros con la cámara quieta. Una cámara animándose (en la bandeja vuelve a la
        // vista general al lanzar) es más cara que la caída y daría lentas falsas.
        val intervalosCaida = ArrayList<Float>()
        var salteada = false
        while (isActive && !(terminadaYa && enCurso == null)) {
            val ahora = withFrameNanos { it }
            if (saltar) salteada = true
            else if (vistaResultado.value == 0f && !vistaResultado.isRunning) intervalosCaida += (ahora - anterior) / 1e6f
            val calculado = enCurso?.await()
            enCurso = null
            terminadaYa = actual.terminada
            if (saltar) {
                // Medio segundo de tirada por cuadro (unas 30 veces más rápido) y sin sonidos: se ve
                // un instante de avance rápido y termina, sin congelar la pantalla.
                var frame = calculado ?: actual.avanzar(0.1f)
                repeat(4) { if (!actual.terminada) frame = actual.avanzar(0.1f) }
                terminadaYa = actual.terminada
                dibujo = frame.dados
                cuadro(FrameMesa(frame.dados, emptyList()), ahora)
                grabacion.clear()   // tirada salteada: no hay caída que mostrar
            } else {
                if (calculado != null) mostrar(calculado, ahora)
                // Tiempo real siempre (19/12, decisión de Lucas: sin cámara lenta). La tirada dura lo mismo en
                // cualquier teléfono; uno lento muestra menos cuadros, no una tirada más larga.
                if (!terminadaYa) {
                    val dt = (ahora - anterior) / 1e9f
                    enCurso = async(Dispatchers.Default) { actual.avanzar(dt) }
                }
            }
            anterior = ahora
        }
        if (isActive) {
            idsResultado = dibujo.map { it.dado.id }.toSet()
            verGeneral = false
            if (!salteada) medirFluidez(intervalosCaida.toList())
            terminada(actual)
        }
    }

    val lanzarConGesto by rememberUpdatedState(onGesto)
    val habilitado by rememberUpdatedState(puedeLanzar)
    val rodando by rememberUpdatedState(sesion != null)
    val mantenerDado by rememberUpdatedState(onMantenerDado)
    val vistaAndroid = LocalView.current
    var arribaEnVentana by remember { mutableFloatStateOf(0f) }
    // Última cámara con la que se dibujó: sirve para saber qué dado hay debajo del dedo.
    val camaraDibujada = remember { arrayOfNulls<Camara>(1) }
    // Capa del fondo: se pinta en una textura aparte y se reusa mientras no cambie lo que se ve en ella.
    val capaFondo = rememberGraphicsLayer().apply { compositingStrategy = androidx.compose.ui.graphics.layer.CompositingStrategy.Offscreen }
    val claveFondoGrabado = remember { arrayOfNulls<Any>(1) }
    // Capa del frente de la torre: va encima de los dados que caen por adentro (19/12).
    val capaFrente = rememberGraphicsLayer()
    val frente = remember(capaFrente, escena) { CapaFrente(capaFrente) }

    /** El dado quieto cuyo contorno en pantalla contiene (con un poco de margen) al punto tocado. */
    fun dadoEn(punto: Offset): DadoVisual? {
        val camara = camaraDibujada[0] ?: return null
        return dibujo.filter { it.enReposo }
            .map { d -> d to (camara.proyectar(d.posicion) - punto).getDistance() / camara.tamanoEnPantalla(d.posicion, Poliedros.de(d.dado.tipo).radio) }
            .filter { it.second < 1.3f }
            .minByOrNull { it.second }?.first
    }

    Box(modifier) {
        Canvas(
            Modifier
                .fillMaxSize()
                .onSizeChanged { tamano = it }
                .onGloballyPositioned { arribaEnVentana = it.positionInWindow().y }
                .pointerInput(Unit) {
                    // Se capturan los toques en la pasada inicial: la mesa se queda con el gesto
                    // y la página no se desplaza mientras se "agita" la mano sobre ella.
                    awaitEachGesture {
                        val inicio = awaitFirstDown(requireUnconsumed = false)
                        // Feedback 02/12: en pantalla completa, deslizar desde el borde para ver las
                        // barras del sistema lanzaba los dados. Lo que empieza pegado al borde de la
                        // ventana es del sistema: la mesa no lo toma.
                        val yVentana = arribaEnVentana + inicio.position.y
                        val borde = BORDE_DEL_SISTEMA.toPx()
                        if (yVentana < borde || yVentana > vistaAndroid.rootView.height - borde) return@awaitEachGesture
                        val rastreador = VelocityTracker()
                        var ultima = inicio.position
                        var ultimoTiempo = inicio.uptimeMillis
                        rastreador.addPosition(inicio.uptimeMillis, inicio.position)
                        inicio.consume()
                        val margenToque = 24.dp.toPx()
                        var suelto = false
                        // Primer medio segundo: ¿suelta, se mueve o se queda quieto (pulsación larga)?
                        val definido = withTimeoutOrNull(PULSACION_LARGA_MS) {
                            while (true) {
                                val evento = awaitPointerEvent(PointerEventPass.Initial)
                                val cambio = evento.changes.firstOrNull { it.id == inicio.id }
                                if (cambio == null) { suelto = true; break }
                                rastreador.addPosition(cambio.uptimeMillis, cambio.position)
                                ultima = cambio.position
                                ultimoTiempo = cambio.uptimeMillis
                                cambio.consume()
                                if (!cambio.pressed) { suelto = true; break }
                                if ((cambio.position - inicio.position).getDistance() > margenToque) break
                            }
                            true
                        }
                        if (definido == null) {
                            // Pulsación larga sobre un dado de la mesa: quitarlo (como en el carrusel).
                            if (!rodando) dadoEn(inicio.position)?.let { d ->
                                vistaAndroid.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                mantenerDado(d.dado.id)
                            }
                            while (true) {
                                val evento = awaitPointerEvent(PointerEventPass.Initial)
                                evento.changes.forEach { it.consume() }
                                if (evento.changes.none { it.pressed }) break
                            }
                            return@awaitEachGesture
                        }
                        while (!suelto) {
                            val evento = awaitPointerEvent(PointerEventPass.Initial)
                            val cambio = evento.changes.firstOrNull { it.id == inicio.id } ?: break
                            rastreador.addPosition(cambio.uptimeMillis, cambio.position)
                            ultima = cambio.position
                            ultimoTiempo = cambio.uptimeMillis
                            cambio.consume()
                            if (!cambio.pressed) break
                        }
                        val v = rastreador.calculateVelocity()
                        val rapidez = hypot(v.x, v.y)
                        val recorrido = (ultima - inicio.position).getDistance()
                        // Un toque o un roce corto no lanza: hace falta un deslizamiento decidido.
                        if (habilitado && rapidez > 800f && recorrido > 80.dp.toPx()) {
                            lanzarConGesto(Gesto(v.x, v.y, (rapidez / 4000f).coerceIn(0.15f, 1f)))
                        } else if (recorrido < 24.dp.toPx() && ultimoTiempo - inicio.uptimeMillis < 400) {
                            if (rodando) saltar = true else alternarVista()
                        }
                    }
                }
        ) {
            // Fondo y bandeja (o fondo, piso y torre) en una capa grabada aparte (19/12): se vuelve a grabar solo si
            // cambia algo que se ve en ella. Mientras ruedan los dados la GPU reusa la imagen guardada y en cada cuadro
            // se dibujan solo los dados. Antes el lienzo del fondo se rearmaba en cada recomposición de la mesa, que
            // durante la tirada pasa en cada cuadro: en un Galaxy A12 era un tercio del tiempo del cuadro.
            val t = vistaResultado.value
            val claveFondo = listOf(size, mesa, material, escena, acento, izq, arr, der, aba, t, if (t > 0f) dibujo else null)
            if (claveFondo != claveFondoGrabado[0]) {
                capaFondo.record {
                    dibujarMesa(
                        mesa, material, escena, if (t > 0f) dibujo else emptyList(), destacados, pintor, acento, t, izq, arr, der, aba,
                        capa = CapaMesa.FONDO
                    )
                }
                claveFondoGrabado[0] = claveFondo
            }
            drawLayer(capaFondo)
            camaraDibujada[0] = dibujarMesa(
                mesa, material, escena, dibujo, destacados, pintor, acento, t, izq, arr, der, aba,
                capa = CapaMesa.DADOS, frente = frente
            )
        }
        // El aviso de "pre-simulando" lo muestra la pantalla, en la zona de estado de la interfaz.
    }
}

private fun mezcla(a: Vec3, b: Vec3, t: Float) = a + (b - a) * t

/** Qué parte de la mesa dibuja [dibujarMesa]: todo (GIF y foto), solo lo que no se mueve o solo lo que se mueve. */
/** Tiempo en la toma de arriba antes de que la cámara vuelva sola a la torre entera. */
private const val VUELTA_A_LA_TORRE_MS = 10_000L

internal enum class CapaMesa { TODO, FONDO, DADOS }

/**
 * Dibuja la mesa entera (escenario, sombras y dados) y devuelve la cámara que usó.
 *
 * Es una función aparte del `Canvas` de la pantalla para poder dibujar la misma escena **fuera de la
 * pantalla**: así se arma la animación de la tirada (ver [AnimacionTirada]).
 *
 * @param t cuánto bajó la cámara hacia el resultado: 0 = vista general, 1 = toma cenital.
 * @param izq, arr, der, aba franjas del lienzo que tapa la interfaz (0 fuera de la pantalla).
 * @param fondoLiso color único detrás de la mesa, sin degradado, halos ni viñeta (las imágenes para Discord);
 *   null = el fondo de la pantalla.
 */
internal fun DrawScope.dibujarMesa(
    mesa: ConfigMesa, material: MaterialMesa, escena: EscenaTorre?, dibujo: List<DadoVisual>,
    destacados: Set<Int>, pintor: PintorDados, acento: Color, t: Float,
    izq: Float, arr: Float, der: Float, aba: Float, fondoLiso: Color? = null, capa: CapaMesa = CapaMesa.TODO,
    frente: CapaFrente? = null
): Camara {
    val conFondo = capa != CapaMesa.DADOS
    val conDados = capa != CapaMesa.FONDO
    val mx = mesa.ancho / 2f
    val mz = mesa.profundidad / 2f
    val anchoUtil = (size.width - izq - der).coerceAtLeast(1f)
    val altoUtil = (size.height - arr - aba).coerceAtLeast(1f)
    val piso = esquinasDelPiso(escena, mx, mz)
    val general = if (escena != null) escena.vertices + piso else listOf(
        Vec3(-mx, ALTO_PARED, -mz), Vec3(mx, ALTO_PARED, -mz), Vec3(-mx, 0f, mz), Vec3(mx, 0f, mz),
        Vec3(-mx, ALTO_PARED, mz), Vec3(mx, ALTO_PARED, mz)
    )
    val ojoGeneral = if (escena != null) Vec3(0f, 30f, mz + 26f) else Vec3(0f, 40f, mesa.profundidad * 0.6f)
    val miraGeneral = if (escena != null) Vec3(0f, 8f, -mz * 0.3f) else Vec3(0f, 0f, 1f)
    val camara: Camara
    if (t > 0f && dibujo.isNotEmpty()) {
        val resultado = encuadreResultado(dibujo, altoUtil / anchoUtil)
        val centro = Vec3(
            resultado.sumOf { it.x.toDouble() }.toFloat() / resultado.size, 0f,
            resultado.sumOf { it.z.toDouble() }.toFloat() / resultado.size
        )
        // Casi cenital: una pizca de inclinación conserva "arriba" de la pantalla = fondo de la mesa.
        val ojoCenital = centro + Vec3(0f, ALTO_CENITAL, 0.4f)
        camara = Camara(mezcla(ojoGeneral, ojoCenital, t), mezcla(miraGeneral, centro, t))
        camara.ajustarEntre(general, 6f, resultado, 0f, anchoUtil, altoUtil, t, izq, arr)
    } else {
        camara = if (escena != null) camaraGeneral(escena, mesa, size.width, size.height, izq, arr, der, aba)
        else Camara(ojoGeneral, miraGeneral).also { it.ajustar(general, anchoUtil, altoUtil, margen = 6f, x0 = izq, y0 = arr) }
    }
    if (escena != null) {
        val vineta = if (fondoLiso != null) 0f else 1f - t
        when (capa) {
            CapaMesa.TODO -> {
                escena.dibujarFondoYPiso(this, camara, fondoLiso)
                dibujarConTorre(escena, camara, dibujo, destacados, pintor, vineta, acento)
            }
            // La torre entera va en la capa guardada: durante la caída la cámara no se mueve y la torre se pinta
            // una sola vez (19/12). Antes se volvía a armar baldosa por baldosa en cada cuadro.
            CapaMesa.FONDO -> {
                escena.dibujarFondoYPiso(this, camara, fondoLiso)
                escena.dibujables(camara).sortedByDescending { it.profundidad }.forEach { it.dibujar(this) }
            }
            CapaMesa.DADOS -> dibujarDadosSobreTorre(escena, camara, dibujo, destacados, pintor, vineta, acento, fondoLiso, frente)
        }
        return camara
    }
    if (conFondo && !PerfilDibujo.sinFondo) {
        if (fondoLiso != null) drawRect(fondoLiso) else dibujarFondoBandeja(arr + altoUtil / 2f)
        dibujarBandeja(camara, mx, mz, material)
    }
    if (!conDados || PerfilDibujo.sinDados) return camara
    val ordenados = dibujo.sortedByDescending { camara.profundidad(it.posicion) }
    if (!PerfilDibujo.sinSombras) ordenados.forEach { pintor.dibujarSombra(this, camara, it) }
    ordenados.forEach { pintor.dibujarDado(this, camara, it, it.dado.id in destacados, acento) }
    return camara
}

/** Lo que el piso suma al encuadre: con muro curvo nada, porque el muro (que ya se cuenta) lo rodea entero. */
private fun esquinasDelPiso(escena: EscenaTorre?, mx: Float, mz: Float): List<Vec3> =
    if (escena != null && escena.modelo.perimetro.isNotEmpty()) emptyList()
    else listOf(Vec3(-mx, 0f, -mz), Vec3(mx, 0f, -mz), Vec3(mx, 0f, mz), Vec3(-mx, 0f, mz))

/** Cámara de la vista general con torre, encuadrada en el área útil (la misma del dibujo). */
private fun camaraGeneral(
    escena: EscenaTorre, mesa: ConfigMesa, ancho: Float, alto: Float, izq: Float, arr: Float, der: Float, aba: Float
): Camara {
    val mx = mesa.ancho / 2f
    val mz = mesa.profundidad / 2f
    val piso = esquinasDelPiso(escena, mx, mz)
    return Camara(Vec3(0f, 30f, mz + 26f), Vec3(0f, 8f, -mz * 0.3f)).also {
        it.ajustar(escena.vertices + piso, (ancho - izq - der).coerceAtLeast(1f), (alto - arr - aba).coerceAtLeast(1f), margen = 6f, x0 = izq, y0 = arr)
    }
}

/**
 * Menor altura desde la que un dado, soltado sobre la boca de la torre, queda **entero** por encima
 * del borde superior del lienzo (y < 0 en pantalla). Se prueba el punto más bajo del dado en los dos
 * puntos de vertido; si ni el techo alcanza, se usa el techo.
 */
private fun alturaFueraDeCuadro(camara: Camara, modelo: ModeloTorre): Float {
    val radio = 1.6f
    val techo = modelo.altoTecho - 3f
    var y = modelo.alturaCaida
    val puntos = GeneradorLanzamiento.puntosDeCaida(modelo)
    while (y < techo) {
        val oculto = puntos.all { p ->
            camara.proyectar(Vec3(p.x, y - radio, p.z)).y < -camara.tamanoEnPantalla(Vec3(p.x, y, p.z), radio * 0.2f)
        }
        if (oculto) return y
        y += 0.5f
    }
    return techo
}

/**
 * Rectángulo del piso que encuadra el resultado: encierra a los dados (con un tamaño mínimo), tiene
 * la proporción del área útil ([proporcion] = alto / ancho) y está **centrado en los dados**.
 *
 * Antes no podía salirse del piso, para que no se viera lo que hay alrededor de la mesa; pero con los
 * dados cerca de una pared el encuadre se corría hacia el centro de la mesa y los dados quedaban a un
 * costado o pegados a los botones (Lucas, 11/12). Alrededor del piso hay pared, torre o el halo del
 * fondo, así que se prefiere el resultado centrado entre la banda y los botones.
 */
internal fun encuadreResultado(dados: List<DadoVisual>, proporcion: Float): List<Vec3> {
    var x0 = Float.MAX_VALUE
    var x1 = -Float.MAX_VALUE
    var z0 = Float.MAX_VALUE
    var z1 = -Float.MAX_VALUE
    for (d in dados) {
        val r = Poliedros.de(d.dado.tipo).radio
        x0 = minOf(x0, d.posicion.x - r)
        x1 = maxOf(x1, d.posicion.x + r)
        z0 = minOf(z0, d.posicion.z - r)
        z1 = maxOf(z1, d.posicion.z + r)
    }
    var hx = maxOf((x1 - x0) / 2f + 1f, MEDIO_ENCUADRE_MINIMO)
    var hz = maxOf((z1 - z0) / 2f + 1f, MEDIO_ENCUADRE_MINIMO)
    if (hz < hx * proporcion) hz = hx * proporcion else hx = hz / proporcion
    val cx = (x0 + x1) / 2f
    val cz = (z0 + z1) / 2f
    return listOf(Vec3(cx - hx, 0f, cz - hz), Vec3(cx + hx, 0f, cz - hz), Vec3(cx - hx, 0f, cz + hz), Vec3(cx + hx, 0f, cz + hz))
}

/**
 * Fondo a sangre detrás de la bandeja: con la mesa a pantalla completa no debe verse un color plano
 * en los bordes. Un halo cálido, como una lámpara sobre la mesa de juego, que se apaga hacia afuera.
 */
private fun DrawScope.dibujarFondoBandeja(centroY: Float) {
    drawRect(Color(0xFF0B1520))
    val centro = androidx.compose.ui.geometry.Offset(size.width / 2f, centroY)
    drawRect(
        androidx.compose.ui.graphics.Brush.radialGradient(
            listOf(Color(0xFF2B2A28), Color(0xFF16202B), Color(0xFF0B1520)),
            center = centro,
            radius = maxOf(size.width, size.height) * 0.7f
        )
    )
}

private fun DrawScope.dibujarBandeja(camara: Camara, mx: Float, mz: Float, material: MaterialMesa) {
    fun quad(vararg p: Vec3) = Path().apply {
        p.forEachIndexed { i, v -> camara.proyectar(v).let { o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) } }
        close()
    }
    val piso = if (material == MaterialMesa.LONA) Color(0xFF1B4D3E) else Color(0xFF7A4E2D)
    val madera = Color(0xFF5D3A1A)
    drawPath(quad(Vec3(-mx, 0f, -mz), Vec3(mx, 0f, -mz), Vec3(mx, 0f, mz), Vec3(-mx, 0f, mz)), piso)
    if (material == MaterialMesa.MADERA) {
        // Vetas de la madera.
        for (k in 1 until 12) {
            val z = -mz + k * (2 * mz / 12f)
            drawLine(Color.Black.copy(alpha = 0.12f), camara.proyectar(Vec3(-mx, 0f, z)), camara.proyectar(Vec3(mx, 0f, z)), 2f)
        }
    }
    // Paredes interiores visibles (se descartan las que dan la espalda a la cámara).
    val paredes = listOf(
        Triple(Vec3(0f, 0f, 1f), Vec3(-mx, 0f, -mz), Vec3(mx, 0f, -mz)),
        Triple(Vec3(1f, 0f, 0f), Vec3(-mx, 0f, mz), Vec3(-mx, 0f, -mz)),
        Triple(Vec3(-1f, 0f, 0f), Vec3(mx, 0f, -mz), Vec3(mx, 0f, mz)),
        Triple(Vec3(0f, 0f, -1f), Vec3(mx, 0f, mz), Vec3(-mx, 0f, mz))
    )
    val alto = Vec3(0f, ALTO_PARED, 0f)
    paredes.forEach { (normal, a, b) ->
        if (((camara.ojo - a) dot normal) > 0f) {
            val luz = 0.6f + 0.4f * (normal dot Vec3(-0.35f, 0f, 0.45f).normalizado()).coerceAtLeast(0f)
            drawPath(quad(a, b, b + alto, a + alto), androidx.compose.ui.graphics.lerp(Color.Black, madera, luz))
        }
    }
    // Borde superior de la bandeja.
    drawPath(
        quad(Vec3(-mx, ALTO_PARED, -mz), Vec3(mx, ALTO_PARED, -mz), Vec3(mx, ALTO_PARED, mz), Vec3(-mx, ALTO_PARED, mz)),
        Color(0xFF8D6E4A), style = Stroke(width = 7f)
    )
}

/**
 * Vista de torre: cámara más baja y de frente para ver la torre de pie. Piso, sombras y después
 * baldosas de la torre y dados juntos, ordenados por profundidad (algoritmo del pintor).
 */
private fun DrawScope.dibujarConTorre(
    escena: EscenaTorre, camara: Camara,
    dados: List<DadoVisual>, destacados: Set<Int>, pintor: PintorDados, vineta: Float, acento: Color
) {
    // El fondo y el piso los dibuja quien llama (en pantalla, en su propia capa).
    dados.forEach { pintor.dibujarSombra(this, camara, it) }
    val lista = escena.dibujables(camara) + dados.map { d ->
        // Un poco hacia la cámara: un dado apoyado se dibuja después de la baldosa sobre la que está.
        Dibujable(camara.profundidad(d.posicion) - Poliedros.de(d.dado.tipo).radio * 0.6f) {
            pintor.dibujarDado(this, camara, d, d.dado.id in destacados, acento)
        }
    }
    lista.sortedByDescending { it.profundidad }.forEach { it.dibujar(this) }
    escena.dibujarVineta(this, vineta)
}

/** El frente de la torre pintado aparte, y con qué cámara: se vuelve a pintar solo si la cámara cambia. */
internal class CapaFrente(val capa: GraphicsLayer) { var camara: Camara? = null }

private fun encierra(cajas: List<Rect>, pantalla: Rect): Rect = cajas.reduce { a, b ->
    Rect(minOf(a.left, b.left), minOf(a.top, b.top), maxOf(a.right, b.right), maxOf(a.bottom, b.bottom))
}.intersect(pantalla)

/** Junta los rectángulos que se tocan, hasta que ninguno toque a otro. */
private fun agrupar(cajas: List<Rect>): List<Rect> {
    val grupos = cajas.toMutableList()
    var junto = true
    while (junto) {
        junto = false
        loop@ for (i in grupos.indices) for (j in i + 1 until grupos.size) {
            if (grupos[i].overlaps(grupos[j])) {
                val a = grupos[i]; val b = grupos[j]
                grupos[i] = Rect(minOf(a.left, b.left), minOf(a.top, b.top), maxOf(a.right, b.right), maxOf(a.bottom, b.bottom))
                grupos.removeAt(j)
                junto = true
                break@loop
            }
        }
    }
    return grupos
}

/**
 * Los dados sobre la torre ya pintada en la capa del fondo (19/12). Se repinta solo lo que cambia, siempre desde cero
 * dentro de un rectángulo (nada se pinta dos veces encima de sí mismo: el vidrio y las juntas son semitransparentes).
 * 1. Dados que caen por adentro de la torre y se ven (por una ventana o por la salida): en su rectángulo se repintan el
 *    fondo, el piso, el interior de la torre y esos dados, y encima la capa del frente (pared delantera con sus
 *    ventanas, vidrio, marcos). Así el frente, lo más caro de dibujar por los huecos de las ventanas, no se rearma en
 *    cada cuadro: en un Galaxy A12 se pasaba de 50 a 15 cuadros/s cuando un dado pasaba detrás de una ventana.
 * 2. Dados afuera de la torre: en cada grupo de dados cercanos, en el rectángulo que los encierra con sus sombras se
 *    repinta todo (piso, sombras, piezas y los dados que caen ahí), en el mismo orden de profundidad que
 *    [dibujarConTorre].
 * Rectángulos y no un recorte con forma: con forma, la GPU arma una máscara para cada figura (100-180 ms en el A12).
 */
private fun DrawScope.dibujarDadosSobreTorre(
    escena: EscenaTorre, camara: Camara, dados: List<DadoVisual>, destacados: Set<Int>,
    pintor: PintorDados, vineta: Float, acento: Color, fondoLiso: Color?, frente: CapaFrente?
) {
    // Los dados que la torre tapa no se dibujan, y los que están sobre su piso no tienen sombra (19/12): las dos cosas
    // pasan donde no se ven. Con todos tapados no se repinta nada y queda la capa del fondo tal cual.
    val visibles = dados.mapNotNull { d ->
        val caja = pintor.cajaDado(camara, d)
        val radio = Poliedros.de(d.dado.tipo).radio
        if (escena.tapado(camara, d.posicion, radio, caja)) null else Triple(d, caja, escena.adentro(d.posicion, radio))
    }
    if (visibles.isNotEmpty() && !PerfilDibujo.sinDados) {
        val pantalla = Rect(0f, 0f, size.width, size.height)
        fun dibujable(d: DadoVisual) = Dibujable(camara.profundidad(d.posicion) - Poliedros.de(d.dado.tipo).radio * 0.6f) {
            pintor.dibujarDado(this, camara, d, d.dado.id in destacados, acento)
        }
        val dentro = if (frente != null) visibles.filter { (d, _, _) -> escena.porDentro(d.posicion, Poliedros.de(d.dado.tipo).radio) } else emptyList()
        if (dentro.isNotEmpty() && frente != null) {
            if (!camara.igualA(frente.camara)) {
                frente.capa.record { escena.dibujarFrente(this, camara) }
                frente.camara = camara
            }
            // Adentro de la torre un dado solo se ve por una abertura: se repinta cada abertura que tenga un dado
            // detrás, no el rectángulo entero de los dados (que agarraba cientos de tablones).
            for (vista in escena.vistas(camara)) {
                val detras = dentro.filter { it.second.overlaps(vista) }
                if (detras.isEmpty()) continue
                val caja = encierra(detras.map { it.second }, pantalla).intersect(vista)
                if (caja.width <= 0f || caja.height <= 0f) continue
                clipRect(caja.left, caja.top, caja.right, caja.bottom) {
                    escena.dibujarFondoYPiso(this, camara, fondoLiso, solo = listOf(caja))
                    val lista = escena.dibujables(camara).filter { p -> !p.frente && (p.caja == null || caja.overlaps(p.caja)) } +
                        detras.map { dibujable(it.first) }
                    lista.sortedByDescending { it.profundidad }.forEach { it.dibujar(this) }
                    drawLayer(frente.capa)
                }
            }
        }
        val fuera = visibles.filter { it !in dentro }
        if (fuera.isNotEmpty()) {
            val sinSombra = PerfilDibujo.sinSombras
            // Un rectángulo por grupo de dados cercanos (20/12), no uno solo que los encierre a todos: con un dado
            // todavía entrando por arriba y otro ya en la bandeja, el rectángulo único cubría la torre entera y se
            // repintaba toda (140 ms por cuadro en el A12). Los grupos se juntan hasta no tocarse entre sí.
            // El dado y su sombra van en rectángulos aparte: la de un dado en el aire cae lejos de él.
            val grupos = agrupar(fuera.flatMap { (d, caja, adentro) ->
                if (sinSombra || adentro) listOf(caja) else listOf(caja, pintor.cajaSombra(camara, d))
            }.map { it.intersect(pantalla) }.filter { it.width > 0f && it.height > 0f })
            for (caja in grupos) clipRect(caja.left, caja.top, caja.right, caja.bottom) {
                escena.dibujarFondoYPiso(this, camara, fondoLiso, solo = listOf(caja))
                if (!sinSombra) fuera.forEach { (d, _, adentro) ->
                    if (!adentro && caja.overlaps(pintor.cajaSombra(camara, d))) pintor.dibujarSombra(this, camara, d)
                }
                val lista = escena.dibujables(camara).filter { p -> p.caja == null || caja.overlaps(p.caja) } +
                    visibles.filter { it.second.overlaps(caja) }.map { dibujable(it.first) }
                lista.sortedByDescending { it.profundidad }.forEach { it.dibujar(this) }
            }
        }
    }
    escena.dibujarVineta(this, vineta)
}

/** Franja junto al borde de la ventana que queda para el gesto del sistema (mostrar las barras). */
private val BORDE_DEL_SISTEMA = 32.dp
