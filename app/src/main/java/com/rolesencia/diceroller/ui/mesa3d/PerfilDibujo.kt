package com.rolesencia.diceroller.ui.mesa3d

import com.rolesencia.diceroller.BuildConfig

/**
 * Solo en la copia de medición (19/12): interruptores para medir cuánto cuesta cada parte del dibujo de la
 * mesa en un teléfono. Se prenden desde la PC, antes de lanzar, con
 *
 *     adb shell setprop debug.dado.perfil nsa
 *
 * n = sin números, s = sin sombras, c = sin capas de la cara (textura, velos, brillos: solo el color),
 * a = sin aristas, f = sin fondo ni bandeja, d = sin dados, v = números vectoriales (como antes del 19/12).
 * Vacío = todo, como en la app.
 * En la versión de Play y en la debug no se lee nada: todo queda en false.
 */
internal object PerfilDibujo {
    private val activo = BuildConfig.BUILD_TYPE == "medicion"
    var sinNumeros = false; private set
    var sinSombras = false; private set
    var sinCapas = false; private set
    var sinAristas = false; private set
    var sinFondo = false; private set
    var sinDados = false; private set
    var numerosVectoriales = false; private set

    /** Lee los interruptores (se llama al empezar cada tirada). */
    fun leer() {
        if (!activo) return
        val f = runCatching {
            Class.forName("android.os.SystemProperties").getMethod("get", String::class.java).invoke(null, "debug.dado.perfil") as String
        }.getOrDefault("")
        sinNumeros = 'n' in f
        sinSombras = 's' in f
        sinCapas = 'c' in f
        sinAristas = 'a' in f
        sinFondo = 'f' in f
        sinDados = 'd' in f
        numerosVectoriales = 'v' in f
    }
}
