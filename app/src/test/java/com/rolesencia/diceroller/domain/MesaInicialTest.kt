package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.reglas.CatalogoSistemas
import com.rolesencia.diceroller.domain.reglas.Conservar
import com.rolesencia.diceroller.domain.reglas.MesaInicial
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** F8 "Limpiar": a qué vuelve la mesa y cuándo ya no hay nada que limpiar. */
class MesaInicialTest {

    @Test fun limpiar_deja_el_objetivo_en_su_inicial_y_la_cd_opcional_sin_fijar() {
        CatalogoSistemas.todos.forEach { s ->
            val p = MesaInicial.parametros(s)
            assertEquals(s.id, 0, p.modificador)
            assertEquals(s.id, Conservar.TODOS, p.conservar)
            assertEquals(s.id, s.campoObjetivo?.inicial, p.objetivo)
        }
    }

    @Test fun sin_dados_y_con_parametros_de_fabrica_ya_esta_limpia() {
        CatalogoSistemas.todos.forEach { s ->
            assertTrue(s.id, MesaInicial.estaLimpia(s, emptyList(), MesaInicial.parametros(s)))
        }
    }

    @Test fun un_dado_un_modificador_o_la_ventaja_se_pueden_limpiar() {
        val s = CatalogoSistemas.INICIAL
        val limpios = MesaInicial.parametros(s)
        assertFalse(MesaInicial.estaLimpia(s, listOf(DadoEnMesa(0, TipoDado.D6)), limpios))
        assertFalse(MesaInicial.estaLimpia(s, emptyList(), limpios.copy(modificador = 2)))
        assertFalse(MesaInicial.estaLimpia(s, emptyList(), limpios.copy(conservar = Conservar.MAYOR)))
    }
}
