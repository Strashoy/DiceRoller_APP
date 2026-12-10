package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.apariencia.EstiloSkin
import com.rolesencia.diceroller.domain.apariencia.SelectorCatalogo
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.reglas.CatalogoSistemas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** El selector nuevo (05/12) agrupa sin perder ni repetir ninguna skin. */
class SelectorCatalogoTest {

    private val enSelector = SelectorCatalogo.porTipo + SelectorCatalogo.colores + SelectorCatalogo.combinaciones +
        SelectorCatalogo.familias.flatMap { it.variantes } + CatalogoSkins.porSistema

    @Test fun cada_predefinida_aparece_una_sola_vez() {
        val ids = enSelector.map { it.id }
        assertEquals(ids.groupBy { it }.filterValues { it.size > 1 }.keys.toString(), ids.size, ids.toSet().size)
        assertEquals(CatalogoSkins.predefinidas.map { it.id }.toSet(), ids.toSet())
    }

    @Test fun treinta_colores_y_ocho_familias() {
        assertEquals(30, SelectorCatalogo.colores.size)
        assertEquals(8, SelectorCatalogo.familias.size)
    }

    /** Regla 2 de la poda: como mucho 3 variantes por familia. */
    @Test fun familias_de_hasta_tres_variantes() {
        SelectorCatalogo.familias.forEach { assertTrue(it.id, it.variantes.size in 2..3) }
    }

    @Test fun una_familia_es_de_un_solo_estilo() {
        SelectorCatalogo.familias.filter { it.estilo != null }.forEach { f ->
            assertTrue(f.id, f.variantes.all { it.estilo == f.estilo })
        }
        assertTrue(SelectorCatalogo.familias.first { it.estilo == null }.variantes.all { it.estilo == EstiloSkin.SOLIDO })
    }

    @Test fun del_sistema_y_de_otros_no_se_pisan() {
        val propias = SelectorCatalogo.delSistema("v5").map { it.id }
        assertEquals(listOf("v5_normal", "v5_hambre"), propias)
        assertTrue(SelectorCatalogo.deOtrosSistemas("v5").none { it.id in propias })
        assertTrue(SelectorCatalogo.delSistema("inexistente").isEmpty())   // 10/12: todos los sistemas tienen la suya
    }

    /** El dado de muestra es uno que el sistema usa (Lucas, 05/12). */
    @Test fun el_dado_principal_es_del_sistema() {
        CatalogoSistemas.todos.forEach { s ->
            assertTrue(s.id, SelectorCatalogo.dadoPrincipal(s.id) in s.tiposDeDado)
        }
        assertEquals(TipoDado.D20, SelectorCatalogo.dadoPrincipal("d20"))
        assertEquals(TipoDado.LEGENDARIO, SelectorCatalogo.dadoPrincipal("rolesencia"))
    }
}
