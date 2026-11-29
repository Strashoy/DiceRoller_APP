package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.apariencia.ColorArgb
import com.rolesencia.diceroller.domain.apariencia.EstiloSkin
import com.rolesencia.diceroller.domain.apariencia.MuestrasEstilo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Explicación y colores de muestra de cada estilo en el creador (29/11). */
class MuestrasEstiloTest {

    @Test
    fun todos_los_estilos_tienen_explicacion() {
        EstiloSkin.entries.forEach { assertTrue(it.name, MuestrasEstilo.explicacion(it).isNotBlank()) }
    }

    @Test
    fun las_muestras_se_leen_bien() {
        // Una muestra tiene que lucir el estilo sin que la app tenga que corregir los números.
        EstiloSkin.entries.mapNotNull { e -> MuestrasEstilo.muestra(e)?.let { e to it } }.forEach { (e, m) ->
            assertTrue("${e.name}: contraste", ColorArgb.contraste(m.cuerpo, m.tinta) >= 4.5)
        }
    }

    @Test
    fun el_segundo_color_solo_en_los_estilos_que_lo_usan() {
        EstiloSkin.entries.forEach { e ->
            val m = MuestrasEstilo.muestra(e) ?: return@forEach
            assertEquals(e.name, e.etiquetaColor2 != null, m.color2 != null)
        }
        assertNull(MuestrasEstilo.muestra(EstiloSkin.IMAGEN))
    }
}
