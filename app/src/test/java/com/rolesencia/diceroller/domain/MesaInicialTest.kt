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

/** F8 "Limpiar": cuándo la mesa ya está como al empezar y a qué vuelve. */
class MesaInicialTest {

    @Test fun cada_sistema_arranca_limpio() {
        CatalogoSistemas.todos.forEach { s ->
            assertTrue(s.id, MesaInicial.esInicial(s, s.tiradaSugerida(), MesaInicial.parametros(s)))
        }
    }

    @Test fun limpiar_deja_el_objetivo_en_su_inicial_y_la_cd_opcional_sin_fijar() {
        CatalogoSistemas.todos.forEach { s ->
            val p = MesaInicial.parametros(s)
            assertEquals(s.id, 0, p.modificador)
            assertEquals(s.id, Conservar.TODOS, p.conservar)
            assertEquals(s.id, s.campoObjetivo?.inicial, p.objetivo)
        }
    }

    @Test fun la_skin_y_el_orden_de_los_dados_no_cuentan() {
        val s = CatalogoSistemas.todos.first { it.tiradaSugerida().size > 1 }
        val pintada = s.tiradaSugerida().reversed().map { it.copy(skin = CatalogoSkins.predefinidas.last()) }
        assertTrue(MesaInicial.esInicial(s, pintada, MesaInicial.parametros(s)))
    }

    @Test fun un_dado_de_mas_o_un_modificador_ya_no_es_la_mesa_inicial() {
        val s = CatalogoSistemas.INICIAL
        val sugerida = s.tiradaSugerida()
        val inicial = MesaInicial.parametros(s)
        assertFalse(MesaInicial.esInicial(s, sugerida + DadoEnMesa(99, TipoDado.D20), inicial))
        assertFalse(MesaInicial.esInicial(s, sugerida, inicial.copy(modificador = 2)))
        assertFalse(MesaInicial.esInicial(s, sugerida, inicial.copy(conservar = Conservar.MAYOR)))
        assertFalse(MesaInicial.esInicial(s, emptyList(), inicial))
    }
}
