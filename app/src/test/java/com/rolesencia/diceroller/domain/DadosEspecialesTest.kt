package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.reglas.CatalogoSistemas
import org.junit.Assert.assertEquals
import org.junit.Test

/** 03/12: el interruptor "Agregar como …" sólo aparece en los sistemas con dados especiales. */
class DadosEspecialesTest {

    @Test fun estres_hambre_miedo_y_desafio_tienen_nombre() {
        val conNombre = CatalogoSistemas.todos.filter { it.nombreEspecial != null }.map { it.id }.toSet()
        assertEquals(setOf("v5", "yze", "daggerheart", "ironsworn"), conNombre)   // 10/12: Desafío
    }

    @Test fun los_sistemas_que_sugieren_especiales_muestran_el_interruptor() {
        CatalogoSistemas.todos
            .filter { s -> s.id != "legendario" && s.tiradaSugerida().any { it.rol == RolDado.ESPECIAL } }
            .forEach { assertEquals(it.id, true, it.nombreEspecial != null) }
    }
}
