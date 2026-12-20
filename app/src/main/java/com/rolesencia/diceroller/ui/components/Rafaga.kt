package com.rolesencia.diceroller.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.material3.ripple
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch

/** Cuánto hay que mantener para que empiece la ráfaga (Lucas aprobó los tiempos, 20/12). */
internal const val ESPERA_RAFAGA_MS = 400L

/**
 * Tiempo hasta el paso siguiente de una ráfaga: los 3 primeros cada 250 ms (se pueden contar), después cada 120 ms y
 * desde el décimo cada 80 ms. 30 dados se van en unos 3 segundos.
 */
internal fun intervaloRafaga(pasosHechos: Int): Long = when {
    pasosHechos < 3 -> 250L
    pasosHechos < 10 -> 120L
    else -> 80L
}

/** Cuántos pasos tendría que llevar una ráfaga a los [ms] de empezar (el primero sale en 0). */
internal fun pasosEsperados(ms: Long): Int {
    var pasos = 1
    var t = 0L
    while (true) {
        t += intervaloRafaga(pasos)
        if (t > ms) return pasos
        pasos++
    }
}

/**
 * Como mucho, cuántos pasos se recuperan de una vez. En un teléfono lento cada paso redibuja la mesa y tarda más que
 * el intervalo (A12 con 54 dados: 6 dados en 2 s en lugar de 11): el ritmo sigue al reloj y no a los cuadros.
 */
private const val MAX_PASOS_JUNTOS = 4

/**
 * Tocar o mantener (20/12): un toque hace [onToque]; mantener [ESPERA_RAFAGA_MS] hace [onPaso] una vez y lo repite cada
 * [intervaloRafaga] hasta soltar o hasta que [onPaso] devuelva false (por ejemplo, el grupo llegó a 0). Al terminar
 * la ráfaga llama a [onFinRafaga] (ahí se junta el «Deshacer»). Si el dedo se corre (la fila se desplaza), no hace nada.
 *
 * Solo maneja el dedo: la acción para TalkBack la pone quien lo usa, con `semantics`.
 */
internal fun Modifier.tocarOMantener(
    habilitado: Boolean,
    onToque: () -> Unit,
    onPaso: (() -> Boolean)?,
    onFinRafaga: () -> Unit = {}
): Modifier = composed {
    val toque by rememberUpdatedState(onToque)
    val paso by rememberUpdatedState(onPaso)
    val fin by rememberUpdatedState(onFinRafaga)
    val interaccion = remember { MutableInteractionSource() }
    val alcance = rememberCoroutineScope()
    this
        .indication(interaccion, ripple())
        .then(
            if (!habilitado) Modifier else Modifier.pointerInput(Unit) {
                awaitEachGesture {
                    val abajo = awaitFirstDown()
                    val presion = PressInteraction.Press(abajo.position)
                    alcance.launch { interaccion.emit(presion) }
                    // 1 = soltó (toque), 2 = se canceló (se corrió o lo tomó el desplazamiento), null = sigue apretado.
                    val antes = withTimeoutOrNull(ESPERA_RAFAGA_MS) {
                        val arriba = waitForUpOrCancellation()
                        if (arriba != null) { arriba.consume(); 1 } else 2
                    }
                    when (antes) {
                        1 -> { alcance.launch { interaccion.emit(PressInteraction.Release(presion)) }; toque() }
                        2 -> alcance.launch { interaccion.emit(PressInteraction.Cancel(presion)) }
                        else -> {
                            val repetir = paso
                            if (repetir == null) {
                                // Sin ráfaga, mantener no hace nada: se espera a que suelte.
                                waitForUpOrCancellation()
                            } else {
                                val inicio = System.nanoTime()
                                var hechos = 0
                                var solto = false
                                var seguir = repetir()
                                while (seguir) {
                                    hechos++
                                    val ms = (System.nanoTime() - inicio) / 1_000_000
                                    // Lo que falta para el próximo paso según el reloj (nunca menos de un cuadro).
                                    var t = 0L
                                    for (n in 1..hechos) t += intervaloRafaga(n)
                                    val espera = (t - ms).coerceAtLeast(16L)
                                    val suelta = withTimeoutOrNull(espera) {
                                        while (true) {
                                            val evento = awaitPointerEvent()
                                            evento.changes.forEach { it.consume() }
                                            if (evento.changes.none { it.pressed }) break
                                        }
                                        true
                                    }
                                    if (suelta != null) { solto = true; break }
                                    // Si el teléfono se atrasó, se ponen al día varios pasos juntos.
                                    val atrasados = (pasosEsperados((System.nanoTime() - inicio) / 1_000_000) - hechos)
                                        .coerceIn(1, MAX_PASOS_JUNTOS)
                                    seguir = repetir()
                                    for (extra in 1 until atrasados) {
                                        if (!seguir) break
                                        hechos++
                                        seguir = repetir()
                                    }
                                }
                                // Cortó solo (llegó a 0 o al tope): el resto del gesto no hace nada.
                                if (!solto) {
                                    while (true) {
                                        val evento = awaitPointerEvent()
                                        evento.changes.forEach { it.consume() }
                                        if (evento.changes.none { it.pressed }) break
                                    }
                                }
                                fin()
                            }
                            alcance.launch { interaccion.emit(PressInteraction.Release(presion)) }
                        }
                    }
                }
            }
        )
}
