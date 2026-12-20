package com.rolesencia.diceroller.data.rendimiento

import android.content.Context
import com.rolesencia.diceroller.domain.rendimiento.EstadoFluidez
import com.rolesencia.diceroller.domain.rendimiento.Fluidez
import com.rolesencia.diceroller.domain.rendimiento.LugarFluidez

/** Guarda en el teléfono cuántos dados van fluidos en la bandeja y en la torre ([Fluidez]). */
class AlmacenFluidez(contexto: Context) {
    private val app = contexto.applicationContext
    private val prefs = contexto.applicationContext.getSharedPreferences("fluidez", Context.MODE_PRIVATE)

    /** Un estado por lugar ([LugarFluidez.de]). Las claves "BANDEJA" y "TORRE" eran de las copias de prueba del 20/12. */
    fun leer(): Map<String, EstadoFluidez> {
        if (prefs.contains("TORRE") || prefs.contains("BANDEJA")) prefs.edit().remove("TORRE").remove("BANDEJA").apply()
        return prefs.all.mapNotNull { (k, v) -> (v as? String)?.let { k to Fluidez.decodificar(it) } }.toMap()
    }

    fun guardar(lugar: String, estado: EstadoFluidez) {
        prefs.edit().putString(lugar, Fluidez.codificar(estado)).apply()
    }

    /** Solo copias de prueba: una línea por caída en `files/fluidez/caidas.txt`, que adb puede leer. */
    fun anotarCaida(linea: String) {
        runCatching { java.io.File(app.getExternalFilesDir("fluidez"), "caidas.txt").appendText(linea + "\n") }
    }
}
