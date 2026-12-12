package com.rolesencia.diceroller.ui.screen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** La banda del marcador: pareja en el núcleo y desvanecida hasta los bordes. */
class PerfilBandaTest {
    private val perfil = perfilBanda(ancho = 720f, nucleo = 288f)

    @Test fun empieza_y_termina_transparente() {
        assertEquals(0f to 0f, perfil.first())
        assertEquals(1f to 0f, perfil.last())
    }

    @Test fun es_opaca_justo_en_los_bordes_del_nucleo() {
        val opacas = perfil.filter { it.second == 1f }.map { it.first }
        assertEquals(listOf(0.3f, 0.7f), opacas.map { Math.round(it * 100) / 100f })
    }

    @Test fun las_posiciones_avanzan_y_la_opacidad_sube_y_baja_sin_saltos() {
        assertTrue(perfil.zipWithNext().all { (a, b) -> b.first >= a.first })
        val mitad = perfil.size / 2
        assertTrue(perfil.take(mitad).zipWithNext().all { (a, b) -> b.second >= a.second })
        assertTrue(perfil.drop(mitad).zipWithNext().all { (a, b) -> b.second <= a.second })
    }

    @Test fun un_nucleo_mas_ancho_que_la_pantalla_queda_parejo() {
        assertTrue(perfilBanda(300f, 400f).all { it.first in 0f..1f })
    }
}
