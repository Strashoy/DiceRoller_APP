package com.rolesencia.diceroller.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/** Veces que late un indicio antes de quedarse quieto (como las vueltas del GIF de Discord). */
const val LATIDOS = 3

/**
 * Latido de un indicio ("acá hay algo"): mientras [activo], la opacidad va de 1 a 0,35 y vuelve, [LATIDOS] veces,
 * y después se queda quieta en 1. Vuelve a latir cada vez que [activo] pasa a true o el indicio reaparece en
 * pantalla. Devuelve null cuando no late: quien lo usa dibuja su estado quieto.
 *
 * Decisión de Lucas (19/12): antes latía sin parar, y una animación infinita obliga a redibujar la pantalla
 * entera 60 veces por segundo aunque la mesa esté quieta (batería, calor y GPU en los teléfonos lentos).
 */
@Composable
fun rememberLatido(activo: Boolean): State<Float>? {
    val valor = remember { Animatable(1f) }
    var latiendo by remember { mutableStateOf(false) }
    LaunchedEffect(activo) {
        if (!activo) return@LaunchedEffect
        latiendo = true
        try {
            repeat(LATIDOS) {
                valor.animateTo(0.35f, tween(900))
                valor.animateTo(1f, tween(900))
            }
        } finally {
            valor.snapTo(1f)
            latiendo = false
        }
    }
    return if (latiendo) valor.asState() else null
}
