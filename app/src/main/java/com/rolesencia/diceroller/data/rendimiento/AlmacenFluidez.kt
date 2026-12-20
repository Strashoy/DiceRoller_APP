package com.rolesencia.diceroller.data.rendimiento

import android.content.Context
import com.rolesencia.diceroller.domain.rendimiento.EstadoFluidez
import com.rolesencia.diceroller.domain.rendimiento.Fluidez
import com.rolesencia.diceroller.domain.rendimiento.LugarFluidez

/** Guarda en el teléfono cuántos dados van fluidos en la bandeja y en la torre ([Fluidez]). */
class AlmacenFluidez(contexto: Context) {
    private val prefs = contexto.applicationContext.getSharedPreferences("fluidez", Context.MODE_PRIVATE)

    fun leer(): Map<LugarFluidez, EstadoFluidez> =
        LugarFluidez.entries.associateWith { Fluidez.decodificar(prefs.getString(it.name, null)) }

    fun guardar(lugar: LugarFluidez, estado: EstadoFluidez) {
        prefs.edit().putString(lugar.name, Fluidez.codificar(estado)).apply()
    }
}
