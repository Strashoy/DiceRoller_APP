package com.rolesencia.diceroller.sensorial

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.Locale
import kotlin.math.sqrt

/**
 * Lee el veredicto en voz alta, como la opción "speak results" de Dice by PCalc. Sirve a quien
 * tira sin mirar la pantalla (dirigiendo la partida, con el teléfono en la mesa) y complementa
 * a TalkBack, que sólo habla si el usuario lo tiene activado.
 */
class LectorVoz(context: Context) {
    private var listo = false
    private lateinit var tts: TextToSpeech

    init {
        tts = TextToSpeech(context.applicationContext) { estado ->
            listo = estado == TextToSpeech.SUCCESS
            if (listo) {
                // Español rioplatense si el motor lo tiene; si no, español genérico.
                val rioplatense = Locale.forLanguageTag("es-AR")
                val ok = tts.isLanguageAvailable(rioplatense) >= TextToSpeech.LANG_AVAILABLE
                tts.language = if (ok) rioplatense else Locale.forLanguageTag("es")
            }
        }
    }

    fun decir(texto: String) {
        if (listo && texto.isNotBlank()) tts.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "veredicto")
    }

    fun cerrar() {
        tts.stop()
        tts.shutdown()
    }
}

@Composable
fun rememberLectorVoz(activo: Boolean): LectorVoz? {
    val contexto = LocalContext.current
    // Sólo se crea el motor de voz si el ajuste está activado: arrancarlo cuesta memoria y tiempo.
    val lector = remember(activo) { if (activo) LectorVoz(contexto) else null }
    DisposableEffect(lector) { onDispose { lector?.cerrar() } }
    return lector
}

/**
 * Agitar el teléfono lanza los dados, como sacudir un cubilete (gesto típico de las apps de dados).
 *
 * Usa siempre el acelerómetro físico (`TYPE_ACCELEROMETER`) con filtro pasa-altos 3D en [DetectorAgitado]:
 * equipos sin giroscopio físico (p. ej. TCL 40 SE / MediaTek Helio G37) exponen
 * `TYPE_LINEAR_ACCELERATION` como sensor virtual defectuoso o sin señal y nunca caían al fallback (F15).
 * También pausa la escucha en segundo plano (`ON_PAUSE`) para no gastar batería.
 */
@Composable
fun AgitarParaLanzar(activo: Boolean, onAgitar: (fuerza: Float) -> Unit) {
    val contexto = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val accion by rememberUpdatedState(onAgitar)
    DisposableEffect(activo, lifecycleOwner) {
        if (!activo) return@DisposableEffect onDispose { }
        val sensores = contexto.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val acelerometro = sensores?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            ?: return@DisposableEffect onDispose { }
        val detector = DetectorAgitado()
        val oyente = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val fuerza = detector.registrar(e.values[0], e.values[1], e.values[2], SystemClock.uptimeMillis())
                if (fuerza != null) accion(fuerza)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        var registrado = false
        fun registrar() {
            if (!registrado) {
                detector.reiniciar()
                registrado = sensores.registerListener(oyente, acelerometro, SensorManager.SENSOR_DELAY_GAME)
            }
        }
        fun desregistrar() {
            if (registrado) {
                sensores.unregisterListener(oyente)
                registrado = false
            }
        }
        val observador = LifecycleEventObserver { _, evento ->
            when (evento) {
                Lifecycle.Event.ON_RESUME -> registrar()
                Lifecycle.Event.ON_PAUSE -> desregistrar()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observador)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) registrar()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observador)
            desregistrar()
        }
    }
}

/**
 * Máquina de estados pura para detectar una sacudida intencional (tipo cubilete) a partir de
 * muestras crudas de [Sensor.TYPE_ACCELEROMETER] (en m/s², incluyendo gravedad).
 *
 * - Aísla la gravedad en los 3 ejes con un filtro pasa-bajos independiente de la frecuencia del
 *   sensor, dando igual sensibilidad al agitar en horizontal o vertical.
 * - Exige un segundo pico dentro de la ventana ([VENTANA_MIN_MS]..[VENTANA_MAX_MS]) tras una pausa
 *   o un cambio de dirección, sin pisar [primerPico] durante el primer impulso (F15).
 */
internal class DetectorAgitado {
    private var inicializado = false
    private var gx = 0f
    private var gy = 0f
    private var gz = 0f
    private var ultimoInstante = 0L

    private var primerPico = 0L
    private var picoX = 0f
    private var picoY = 0f
    private var picoZ = 0f
    private var bajoEntrePicos = false
    private var ultimoLanzamiento = Long.MIN_VALUE

    /**
     * Registra una muestra ([x], [y], [z] en m/s²) tomada en [instanteMs].
     * Devuelve la fuerza normalizada (0.3..1.0) si se completó la sacudida, o `null` si no.
     */
    fun registrar(x: Float, y: Float, z: Float, instanteMs: Long): Float? {
        if (!inicializado) {
            gx = x; gy = y; gz = z
            ultimoInstante = instanteMs
            inicializado = true
            return null
        }
        val dt = (instanteMs - ultimoInstante).coerceIn(1L, 200L)
        ultimoInstante = instanteMs

        // Restamos la gravedad estimada ANTES de actualizarla: así un pico real (incluso tras una
        // pausa o caída de cuadros del sensor) no contamina su propia referencia de gravedad.
        val lx = x - gx
        val ly = y - gy
        val lz = z - gz
        val a = sqrt(lx * lx + ly * ly + lz * lz)

        val alfa = TAU_GRAVEDAD_MS / (TAU_GRAVEDAD_MS + dt)
        gx = alfa * gx + (1f - alfa) * x
        gy = alfa * gy + (1f - alfa) * y
        gz = alfa * gz + (1f - alfa) * z

        if (a < UMBRAL_BAJADA) {
            if (primerPico != 0L) bajoEntrePicos = true
            return null
        }
        if (a < UMBRAL) return null

        if (ultimoLanzamiento != Long.MIN_VALUE && instanteMs - ultimoLanzamiento < ESPERA_MS) return null

        if (primerPico == 0L || instanteMs - primerPico > VENTANA_MAX_MS) {
            primerPico = instanteMs
            picoX = lx; picoY = ly; picoZ = lz
            bajoEntrePicos = false
            return null
        }

        val transcurrido = instanteMs - primerPico
        if (transcurrido < VENTANA_MIN_MS) return null

        val cambioDeDireccion = lx * picoX + ly * picoY + lz * picoZ < 0f
        if (!bajoEntrePicos && !cambioDeDireccion) return null

        ultimoLanzamiento = instanteMs
        primerPico = 0L
        bajoEntrePicos = false
        return (a / (UMBRAL * 2f)).coerceIn(0.3f, 1f)
    }

    fun reiniciar() {
        inicializado = false
        primerPico = 0L
        bajoEntrePicos = false
    }

    internal companion object {
        /** Constante de tiempo del filtro de gravedad (ms): sigue giros suaves sin comer sacudidas. */
        const val TAU_GRAVEDAD_MS = 200f
        /** m/s² lineales (~1,17 G): sacudón firme, alcanzable incluso en acelerómetros ±2 G. */
        const val UMBRAL = 11.5f
        /** Por debajo de este valor se considera que el primer impulso cedió. */
        const val UMBRAL_BAJADA = UMBRAL * 0.5f
        const val VENTANA_MIN_MS = 80L
        const val VENTANA_MAX_MS = 650L
        /** Después de lanzar se ignora el sensor un rato, mientras la mano sigue moviéndose. */
        const val ESPERA_MS = 1500L
    }
}
