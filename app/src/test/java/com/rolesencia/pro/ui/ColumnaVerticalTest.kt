package com.rolesencia.pro.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColumnaVerticalTest {

    @Test fun en_un_telefono_los_controles_usan_todo_el_ancho() {
        for ((ancho, alto) in listOf(320f to 640f, 320f to 715f, 360f to 640f, 384f to 854f, 599f to 900f))
            assertEquals("$ancho x $alto", 0f, margenDeColumna(ancho, alto), 0f)
    }

    @Test fun en_una_tablet_acostada_la_columna_tiene_proporcion_de_telefono() {
        assertEquals(800f / 1.9f, 1280f - 2 * margenDeColumna(1280f, 800f), 0.01f)
    }

    @Test fun la_columna_nunca_es_mas_angosta_que_un_telefono_ni_mas_ancha_que_la_pantalla() {
        for ((ancho, alto) in listOf(1024f to 600f, 701f to 701f, 841f to 631f, 600f to 400f, 800f to 1280f, 600f to 2000f)) {
            val columna = ancho - 2 * margenDeColumna(ancho, alto)
            assertTrue("$ancho x $alto: $columna", columna >= 400f - 0.01f && columna <= ancho + 0.01f)
        }
    }
}
