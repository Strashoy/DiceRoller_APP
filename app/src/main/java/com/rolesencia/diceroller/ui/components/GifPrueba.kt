package com.rolesencia.diceroller.ui.components

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.rolesencia.diceroller.BuildConfig

/**
 * «Guardar GIF de prueba» (20/12): solo en las copias de prueba. Cada tirada arma la imagen animada igual que para
 * Discord, pero no publica nada: la guarda en Android/data/<paquete>/files/imagenes-discord, donde adb la puede leer.
 * Sirve para comparar el GIF entre teléfonos sin configurar un webhook.
 */
object GifPrueba {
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

    /** Si la tirada tiene que armar el GIF de prueba. Siempre false en la versión de Play. */
    val enUso: Boolean get() = BuildConfig.PRUEBAS && activo

    private const val PREFS = "gif_prueba"
}
