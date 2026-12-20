package com.rolesencia.diceroller.sensorial

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

object FeedbackTactil {

    // 1. TIC MECÁNICO (Para el Selector de Dificultad y Piedras)
    // Usamos CLOCK_TICK que es compatible con todos los Androids
    // y se siente como un "Click" físico o una piedra encajando.
    fun impactoSlector(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /**
     * Tic suave por cada dado que se quita o se suma en ráfaga (decisión de Lucas, 20/12): en un efecto que se repite,
     * Android pide golpes nítidos y suaves para que no se sumen en una vibración larga.
     */
    fun ticDado(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /** Golpe firme: la ráfaga de quitar llegó a 0, o la de sumar frenó en el límite de fluidez. */
    fun golpeFirme(view: View) {
        view.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS)
    }

    /** Rechazo: se quiso sumar un dado y el lugar ya está en su tope. */
    fun rechazo(view: View) {
        view.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS)
    }

    // 2. CLICK SECO (Para botones normales)
    fun clickBoton(view: View) {
        // VIRTUAL_KEY es el estándar clásico, CONTEXT_CLICK es más suave en modernos
        if (Build.VERSION.SDK_INT >= 23) {
            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
    }
}