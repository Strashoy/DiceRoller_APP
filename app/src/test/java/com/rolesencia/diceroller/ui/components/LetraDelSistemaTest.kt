package com.rolesencia.diceroller.ui.components

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** La letra del sistema agrandada no corta textos ni cambia el diseño a tamaño normal (13/12). */
class LetraDelSistemaTest {
    private fun letra(escala: Float) = Density(1f, escala)

    @Test fun a_tamano_normal_o_chico_quedan_los_altos_de_diseno() {
        listOf(0.85f, 1f).forEach {
            assertEquals(104.dp, letra(it).altoMarcador())
            assertEquals(108.dp, letra(it).altoFilaDados())
        }
    }

    @Test fun al_agrandar_la_letra_las_cajas_crecen_y_nunca_se_achican() {
        val escalas = listOf(1f, 1.15f, 1.3f, 1.5f, 1.8f, 2f)
        escalas.zipWithNext().forEach { (a, b) ->
            assertTrue(letra(b).altoMarcador() >= letra(a).altoMarcador())
            assertTrue(letra(b).altoFilaDados() >= letra(a).altoFilaDados())
        }
        assertTrue(letra(2f).altoMarcador() > 120.dp)
        assertTrue(letra(2f).altoFilaDados() > 112.dp)
    }

    @Test fun los_botones_siguen_la_letra_hasta_el_tope() {
        assertEquals(1.15f, letra(1.15f).conTope(topeBotones(384)).fontScale, 0f)
        assertEquals(1.3f, letra(2f).conTope(topeBotones(384)).fontScale, 0f)
        assertEquals(1.1f, letra(2f).conTope(topeBotones(320)).fontScale, 0f)
    }
}
