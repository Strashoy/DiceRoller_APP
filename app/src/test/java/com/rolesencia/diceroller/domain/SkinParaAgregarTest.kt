package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.reglas.CatalogoSistemas
import com.rolesencia.diceroller.ui.viewmodel.DiceRollerUiState
import org.junit.Assert.assertEquals
import org.junit.Test

/** 10/12 (Lucas): los dados inactivos se ven con el set del dado normal del sistema. */
class SkinParaAgregarTest {

    private val aMano = CatalogoSkins.porId("lavanda")

    @Test fun los_inactivos_llevan_el_set_normal_de_cada_sistema() {
        CatalogoSistemas.todos.forEach { s ->
            val estado = DiceRollerUiState(sistema = s, skinActual = aMano, skinsDelSistema = true)
            assertEquals(s.id, CatalogoSkins.sugeridaPara(s.id, false) ?: aMano, estado.skinParaAgregar)
        }
    }

    @Test fun sin_sets_del_sistema_llevan_la_elegida() {
        CatalogoSistemas.todos.forEach { s ->
            val estado = DiceRollerUiState(sistema = s, skinActual = aMano, skinsDelSistema = false)
            assertEquals(s.id, aMano, estado.skinParaAgregar)
        }
    }

    @Test fun con_agregar_como_especial_llevan_la_del_especial() {
        val v5 = CatalogoSistemas.todos.first { it.id == "v5" }
        val estado = DiceRollerUiState(sistema = v5, skinActual = aMano, skinsDelSistema = true, especialSiguiente = true)
        assertEquals("v5_hambre", estado.skinParaAgregar.id)
    }
}
