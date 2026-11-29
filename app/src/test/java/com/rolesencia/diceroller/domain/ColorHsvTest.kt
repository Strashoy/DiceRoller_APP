package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.apariencia.ColorArgb
import org.junit.Assert.assertEquals
import org.junit.Test

/** Modelo HSV del editor de color (29/11): ida y vuelta sin perder el color, y los casos que confundían en HSL. */
class ColorHsvTest {

    @Test
    fun ida_y_vuelta_conserva_el_color() {
        listOf(0xFFC62828L, 0xFF1565C0L, 0xFFF9D71CL, 0xFF616161L, 0xFF4FC3F7L, 0xFF111111L, 0xFFFFFFFFL).forEach { c ->
            val hsv = ColorArgb.aHsv(c)
            assertEquals(ColorArgb.hex(c), ColorArgb.hex(ColorArgb.desdeHsv(hsv.h, hsv.s, hsv.v)))
        }
    }

    @Test
    fun brillo_al_maximo_es_el_color_puro() {
        assertEquals("#FF0000", ColorArgb.hex(ColorArgb.desdeHsv(0f, 1f, 1f)))
        assertEquals("#00FF00", ColorArgb.hex(ColorArgb.desdeHsv(120f, 1f, 1f)))
        assertEquals("#0000FF", ColorArgb.hex(ColorArgb.desdeHsv(240f, 1f, 1f)))
    }

    @Test
    fun la_saturacion_funciona_sobre_el_blanco() {
        // En HSL, con luz 1 cualquier saturación daba blanco. En HSV, partiendo del blanco, subir la saturación da color.
        val blanco = ColorArgb.aHsv(0xFFFFFFFFL)
        assertEquals(1f, blanco.v, 0.001f)
        assertEquals("#FF0000", ColorArgb.hex(ColorArgb.desdeHsv(0f, 1f, blanco.v)))
    }

    @Test
    fun el_tono_da_la_vuelta_completa() {
        assertEquals(ColorArgb.hex(ColorArgb.desdeHsv(0f, 1f, 1f)), ColorArgb.hex(ColorArgb.desdeHsv(360f, 1f, 1f)))
        assertEquals("#FF00FF", ColorArgb.hex(ColorArgb.desdeHsv(300f, 1f, 1f)))
    }
}
