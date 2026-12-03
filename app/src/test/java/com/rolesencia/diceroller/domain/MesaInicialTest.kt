package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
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

    @Test fun reiniciar_vuelve_a_la_tirada_sugerida() {
        CatalogoSistemas.todos.forEach { s ->
            assertEquals(s.id, s.tiradaSugerida(), MesaInicial.dados(s))
            assertTrue(s.id, MesaInicial.estaLimpia(s, MesaInicial.dados(s), MesaInicial.parametros(s)))
        }
    }

    @Test fun la_skin_y_el_orden_de_los_dados_no_cuentan() {
        val s = CatalogoSistemas.todos.first { MesaInicial.dados(it).size > 1 }
        val pintada = MesaInicial.dados(s).reversed().map { it.copy(skin = CatalogoSkins.predefinidas.last()) }
        assertTrue(MesaInicial.estaLimpia(s, pintada, MesaInicial.parametros(s)))
    }

    @Test fun suma_libre_arranca_con_un_dado_de_cada_tipo() {
        assertEquals(
            listOf(TipoDado.D4, TipoDado.D6, TipoDado.D8, TipoDado.D10, TipoDado.D12, TipoDado.D20),
            CatalogoSistemas.porId("suma").tiradaSugerida().map { it.tipo }
        )
    }

    @Test fun un_dado_de_mas_un_modificador_o_la_ventaja_se_pueden_limpiar() {
        val s = CatalogoSistemas.INICIAL
        val dados = MesaInicial.dados(s)
        val limpios = MesaInicial.parametros(s)
        assertFalse(MesaInicial.estaLimpia(s, dados + DadoEnMesa(99, TipoDado.D20), limpios))
        assertFalse(MesaInicial.estaLimpia(s, emptyList(), limpios))
        assertFalse(MesaInicial.estaLimpia(s, dados, limpios.copy(modificador = 2)))
        assertFalse(MesaInicial.estaLimpia(s, dados, limpios.copy(conservar = Conservar.MAYOR)))
    }
}
