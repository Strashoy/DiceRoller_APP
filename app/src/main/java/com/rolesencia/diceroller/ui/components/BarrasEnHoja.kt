package com.rolesencia.diceroller.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * ¿Está activa la pantalla completa? La escribe `ModoInmersivo` (ventana principal) y la leen las hojas
 * inferiores, que son ventanas aparte (diálogos) y no heredan las barras ocultas: sin esto la barra de
 * estado reaparecía al abrir cualquier hoja (pendiente de los capítulos 19 y 20 de la bitácora).
 */
internal var barrasOcultas by mutableStateOf(false)

/** Va al principio del contenido de cada `ModalBottomSheet`: oculta las barras en la ventana de la hoja. */
@Composable
internal fun OcultarBarrasEnHoja() {
    val ocultar = barrasOcultas
    val vista = LocalView.current
    SideEffect {
        val ventana = (vista.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        val control = WindowCompat.getInsetsController(ventana, vista)
        control.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (ocultar) control.hide(WindowInsetsCompat.Type.systemBars())
        else control.show(WindowInsetsCompat.Type.systemBars())
    }
}
