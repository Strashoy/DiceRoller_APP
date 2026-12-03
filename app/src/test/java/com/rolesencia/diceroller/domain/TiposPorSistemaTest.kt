package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.dados.tiposVisibles
import com.rolesencia.diceroller.domain.reglas.CatalogoSistemas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 03/12: cada sistema ofrece solo sus dados; el dF es de Fate y el dL del Dado Legendario. */
class TiposPorSistemaTest {

    private fun sistema(id: String) = CatalogoSistemas.todos.first { it.id == id }

    @Test fun legendario_ofrece_d4_a_d10_y_el_dl() {
        assertEquals(
            listOf(TipoDado.D4, TipoDado.D6, TipoDado.D8, TipoDado.D10, TipoDado.LEGENDARIO),
            sistema("rolesencia").tiposDeDado
        )
    }

    @Test fun fate_ofrece_solo_el_df() {
        assertEquals(listOf(TipoDado.FATE), sistema("fate").tiposDeDado)
    }

    @Test fun los_demas_no_ofrecen_df_ni_dl() {
        CatalogoSistemas.todos.filterNot { it.id in setOf("rolesencia", "fate") }.forEach {
            assertTrue(it.id, TipoDado.FATE !in it.tiposDeDado && TipoDado.LEGENDARIO !in it.tiposDeDado)
        }
    }

    @Test fun la_tirada_sugerida_usa_dados_que_el_sistema_ofrece() {
        CatalogoSistemas.todos.forEach { s ->
            s.tiradaSugerida().forEach { assertTrue("${s.id}: ${it.tipo}", it.tipo in s.tiposDeDado) }
        }
    }

    @Test fun un_dado_ya_en_la_mesa_sigue_a_la_vista_para_quitarlo() {
        val mesa = listOf(DadoEnMesa(1, TipoDado.D20))
        assertTrue(TipoDado.D20 in tiposVisibles(mesa, sistema("fate").tiposDeDado))
    }
}
