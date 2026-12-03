package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.apariencia.CategoriaSkin
import com.rolesencia.diceroller.domain.apariencia.PaletasAmbiente
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.pro.ReglasPro
import org.junit.Assert.assertEquals
import org.junit.Test

/** F3 (03/12): sets de un color por tipo, fijos, en la sección "Un color por tipo". */
class SetsPorTipoTest {

    private val tipos = TipoDado.entries.filter { it != TipoDado.LEGENDARIO }

    @Test fun cada_set_trae_un_color_distinto_para_cada_tipo() {
        CatalogoSkins.setsPorTipo.forEach { set ->
            assertEquals(set.id, CategoriaSkin.POR_TIPO, set.categoria)
            assertEquals(set.id, tipos.toSet(), set.porTipo!!.keys)
            assertEquals(set.id, tipos.size, tipos.map { set.cuerpoPara(it) }.distinct().size)
        }
    }

    @Test fun los_sets_no_cambian_con_el_ambiente() {
        val antes = CatalogoSkins.ambienteActivo
        try {
            val ambientes = listOf(
                PaletasAmbiente.BANDEJA_LONA, PaletasAmbiente.BANDEJA_MADERA, PaletasAmbiente.TORRE_MADERA,
                PaletasAmbiente.TORRE_CASTILLO, PaletasAmbiente.TORRE_CUERO
            )
            val colores = ambientes.map { amb ->
                CatalogoSkins.ambienteActivo = amb
                CatalogoSkins.setsPorTipo.map { s -> tipos.map(s::cuerpoPara) }
            }
            assertEquals(1, colores.distinct().size)
        } finally {
            CatalogoSkins.ambienteActivo = antes
        }
    }

    @Test fun mitad_y_mitad_pastel_y_grises_gratis() {
        val pro = CatalogoSkins.setsPorTipo.filter { ReglasPro.usaAlgoPro(it) }.map { it.id }.toSet()
        assertEquals(setOf("set_oscura", "set_joyas", "set_elementos"), pro)
    }

    @Test fun se_guardan_y_recuperan_por_id() {
        CatalogoSkins.setsPorTipo.forEach { assertEquals(it, CatalogoSkins.porId(it.id)) }
    }
}
