package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.apariencia.CategoriaSkin
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.reglas.CatalogoSistemas
import com.rolesencia.diceroller.ui.viewmodel.DiceRollerUiState
import com.rolesencia.diceroller.ui.viewmodel.conSetElegido
import com.rolesencia.diceroller.ui.viewmodel.conSetGuardado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 11/12: guardar un set nuevo lo pone en uso, aunque estén prendidos los sets del sistema de juego. */
class GuardarSetTest {

    private val nuevo = SkinDado("mio", "Mío", CategoriaSkin.PERSONALIZADAS, cuerpo = 0xFF224466L, tinta = 0xFFFFFFFFL)
    private val daggerheart = CatalogoSistemas.todos.first { it.id == "daggerheart" }
    private fun mesa(especialSiguiente: Boolean = false) = DiceRollerUiState(
        sistema = daggerheart, skinsDelSistema = true, especialSiguiente = especialSiguiente,
        pool = listOf(DadoEnMesa(1, TipoDado.D12), DadoEnMesa(2, TipoDado.D12, RolDado.ESPECIAL))
    )

    @Test fun queda_en_uso_aunque_el_sistema_proponga_uno() {
        val antes = mesa()
        assertEquals("dh_esperanza", antes.skinPara(RolDado.NORMAL).id)
        val despues = antes.conSetGuardado(nuevo)
        assertEquals(listOf(nuevo), despues.skinsPersonalizadas)
        // 15/12: ya no apaga el interruptor; el set elegido vale en este sistema.
        assertTrue(despues.skinsDelSistema)
        assertEquals("daggerheart", despues.setAManoEn)
        assertEquals(nuevo, despues.skinPara(RolDado.NORMAL))
    }

    @Test fun pinta_los_normales_de_la_mesa_y_deja_el_especial_del_sistema() {
        val despues = mesa().conSetGuardado(nuevo)
        assertEquals(nuevo, despues.pool[0].skin)
        assertEquals("dh_miedo", despues.skinPara(RolDado.ESPECIAL).id)
    }

    @Test fun con_agregar_como_especial_es_el_de_los_especiales() {
        val despues = mesa(especialSiguiente = true).conSetGuardado(nuevo)
        assertEquals(nuevo, despues.skinPara(RolDado.ESPECIAL))
        assertEquals(nuevo, despues.pool[1].skin)
        assertEquals("dh_esperanza", despues.skinPara(RolDado.NORMAL).id)
    }

    @Test fun guardar_es_lo_mismo_que_elegirlo_de_la_lista() {
        val antes = mesa()
        assertEquals(antes.copy(skinsPersonalizadas = listOf(nuevo)).conSetElegido(nuevo), antes.conSetGuardado(nuevo))
    }

    @Test fun reemplaza_el_que_tiene_el_mismo_id() {
        val editado = nuevo.copy(cuerpo = 0xFF884422L)
        val despues = mesa().conSetGuardado(nuevo).conSetGuardado(editado)
        assertEquals(listOf(editado), despues.skinsPersonalizadas)
        assertEquals(editado, despues.skinPara(RolDado.NORMAL))
    }
}
