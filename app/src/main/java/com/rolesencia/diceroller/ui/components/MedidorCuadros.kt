package com.rolesencia.diceroller.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.view.FrameMetrics
import android.view.Window
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rolesencia.diceroller.BuildConfig
import kotlinx.coroutines.delay

/**
 * Medidor de cuadros en pantalla (20/12, pedido de Lucas): solo en las copias de prueba. Con FrameMetrics sabe en
 * qué momento salió cada cuadro, sin pedir cuadros de más: el medidor se actualiza dos veces por segundo, así que en
 * reposo marca ~2 cuadros/s (la app quieta no dibuja).
 *
 * Cada barra es el tiempo entre un cuadro y el siguiente, lo que se ve como un salto (los últimos 90): verde hasta
 * 16,7 ms (60 cuadros/s), amarilla hasta 33 ms (30 cuadros/s), roja de ahí para arriba. Más de [QUIETA_MS] sin cuadros
 * es la app quieta, no un salto, y no se cuenta. Arriba: cuadros/s del último segundo y el peor salto.
 * (No se usa la duración total de cada cuadro: incluye la espera en la cola de la pantalla y da rojo aunque vaya fluido.)
 */
object MedidorCuadros {
    var activo by mutableStateOf(false)
        private set
    private var cargado = false

    fun cargar(contexto: Context) {
        if (!BuildConfig.PRUEBAS || cargado) return
        cargado = true
        activo = contexto.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("activo", false)
    }

    fun alternar(contexto: Context) {
        if (!BuildConfig.PRUEBAS) return
        activo = !activo
        contexto.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("activo", activo).apply()
    }

    private const val PREFS = "medidor_cuadros"
}

private const val BARRAS = 90
private const val META_MS = 16.7f
private const val MEDIO_MS = 33.3f
private const val TOPE_MS = 66f
private const val QUIETA_MS = 400f

private class Lectura(val cuadrosPorSegundo: Int, val peorMs: Float, val barras: FloatArray)

private tailrec fun Context.actividad(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.actividad()
    else -> null
}

@Composable
fun MedidorCuadrosSuperpuesto(modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    LaunchedEffect(Unit) { MedidorCuadros.cargar(contexto) }
    if (!BuildConfig.PRUEBAS || !MedidorCuadros.activo || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val ventana: Window = contexto.actividad()?.window ?: return

    // (momento del cuadro, duración) de los últimos cuadros; lo escribe el hilo del medidor.
    val registro = remember { ArrayDeque<Pair<Long, Float>>() }
    DisposableEffect(ventana) {
        val hilo = HandlerThread("medidor-cuadros").apply { start() }
        val oyente = Window.OnFrameMetricsAvailableListener { _, m, _ ->
            val momento = m.getMetric(FrameMetrics.INTENDED_VSYNC_TIMESTAMP)
            synchronized(registro) {
                val ms = registro.lastOrNull()?.let { (momento - it.first) / 1e6f } ?: QUIETA_MS
                registro.addLast(momento to ms)
                while (registro.size > 400) registro.removeFirst()
            }
        }
        ventana.addOnFrameMetricsAvailableListener(oyente, Handler(hilo.looper))
        onDispose {
            ventana.removeOnFrameMetricsAvailableListener(oyente)
            hilo.quitSafely()
        }
    }
    var lectura by remember { mutableStateOf(Lectura(0, 0f, FloatArray(0))) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(500)
            val ahora = System.nanoTime()
            val copia = synchronized(registro) { registro.toList() }
            val ultimoSegundo = copia.filter { ahora - it.first <= 1_000_000_000L }
            val saltos = copia.filter { it.second < QUIETA_MS }
            lectura = Lectura(
                ultimoSegundo.size,
                ultimoSegundo.filter { it.second < QUIETA_MS }.maxOfOrNull { it.second } ?: 0f,
                saltos.takeLast(BARRAS).map { it.second }.toFloatArray()
            )
        }
    }

    Column(
        modifier
            .statusBarsPadding()
            .padding(6.dp)
            .background(Color.Black.copy(alpha = 0.62f), RoundedCornerShape(6.dp))
            .padding(6.dp)
    ) {
        Text(
            "${lectura.cuadrosPorSegundo} cuadros/s · peor ${"%.0f".format(lectura.peorMs)} ms",
            color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace
        )
        Canvas(Modifier.padding(top = 4.dp).size(135.dp, 36.dp)) {
            val alto = size.height
            fun y(ms: Float) = alto - (ms.coerceAtMost(TOPE_MS) / TOPE_MS) * alto
            val ancho = size.width / BARRAS
            val inicio = BARRAS - lectura.barras.size
            lectura.barras.forEachIndexed { k, ms ->
                val color = when {
                    ms <= META_MS -> Color(0xFF4CAF50)
                    ms <= MEDIO_MS -> Color(0xFFFFC107)
                    else -> Color(0xFFF44336)
                }
                drawRect(color, Offset((inicio + k) * ancho, y(ms)), Size(ancho * 0.8f, alto - y(ms)))
            }
            drawLine(Color.White.copy(alpha = 0.7f), Offset(0f, y(META_MS)), Offset(size.width, y(META_MS)), 1f)
            drawLine(Color.White.copy(alpha = 0.4f), Offset(0f, y(MEDIO_MS)), Offset(size.width, y(MEDIO_MS)), 1f)
        }
    }
}
