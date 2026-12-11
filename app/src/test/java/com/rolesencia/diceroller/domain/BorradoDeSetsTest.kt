package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.apariencia.CategoriaSkin
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.ui.viewmodel.DiceRollerUiState
import com.rolesencia.diceroller.ui.viewmodel.conSetRestaurado
import com.rolesencia.diceroller.ui.viewmodel.setABorrar
import com.rolesencia.diceroller.ui.viewmodel.sinSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 11/12: borrar un set propio se puede deshacer. */
class BorradoDeSetsTest {

    private fun set(id: String) = SkinDado(id, id, CategoriaSkin.PERSONALIZADAS, cuerpo = 0xFF222222L, tinta = 0xFFFFFFFFL)
    private val a = set("a"); private val b = set("b"); private val c = set("c")
    private val lavanda = CatalogoSkins.porId("lavanda")

    @Test fun deshacer_deja_todo_como_estaba() {
        val antes = DiceRollerUiState(skinsPersonalizadas = listOf(a, b, c), skinActual = b, skinEspecial = b)
        val borrado = antes.setABorrar(b)!!
        val sin = antes.sinSet(b)
        assertEquals(listOf(a, c), sin.skinsPersonalizadas)
        assertEquals(CatalogoSkins.POR_TIPO, sin.skinActual)
        assertNull(sin.skinEspecial)
        assertEquals(antes, sin.conSetRestaurado(borrado))
    }

    @Test fun deshacer_no_pisa_lo_elegido_despues() {
        val antes = DiceRollerUiState(skinsPersonalizadas = listOf(a), skinActual = a)
        val borrado = antes.setABorrar(a)!!
        val despues = antes.sinSet(a).copy(skinActual = lavanda).conSetRestaurado(borrado)
        assertEquals(listOf(a), despues.skinsPersonalizadas)
        assertEquals(lavanda, despues.skinActual)
    }

    @Test fun deshacer_dos_veces_no_duplica() {
        val antes = DiceRollerUiState(skinsPersonalizadas = listOf(a, b))
        val borrado = antes.setABorrar(b)!!
        val una = antes.sinSet(b).conSetRestaurado(borrado)
        assertEquals(una, una.conSetRestaurado(borrado))
    }

    @Test fun un_set_del_catalogo_no_se_borra() {
        assertNull(DiceRollerUiState(skinsPersonalizadas = listOf(a)).setABorrar(lavanda))
    }
}
