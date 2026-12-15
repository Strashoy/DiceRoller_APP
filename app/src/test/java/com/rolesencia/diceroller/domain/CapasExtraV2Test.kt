package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.apariencia.CapaExtraV2
import com.rolesencia.diceroller.domain.apariencia.SkinV2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Capas extra de partículas y vetas (15/12): se leen del JSON del laboratorio y las fichas viejas siguen andando. */
class CapasExtraV2Test {

    @Test fun una_ficha_sin_capas_extra_se_lee_igual_que_antes() {
        val f = SkinV2.desdeJson("""{"formato":"dadodice.skin/2","nombre":"Vieja","colores":{"cuerpo":"#123456"}}""")
        assertNotNull(f)
        assertTrue(f!!.extras.isEmpty())
    }

    @Test fun se_leen_dos_capas_extra_de_distinto_tipo_con_su_color() {
        val f = SkinV2.desdeJson(
            """{"formato":"dadodice.skin/2","nombre":"Dos","colores":{"cuerpo":"#123456"},
               "extras":[{"tipo":"particulas","color":"#FFD700","cantidad":0.4,"destello":0.9},
                         {"tipo":"vetas","color":"#FFFFFF","cantidad":0.7,"turbulencia":1}]}"""
        )!!
        assertEquals(2, f.extras.size)
        assertEquals(CapaExtraV2.PARTICULAS, f.extras[0].tipo)
        assertEquals("#FFD700", f.extras[0].color)
        assertEquals(0.9f, f.extras[0].destello)
        assertEquals(CapaExtraV2.VETAS, f.extras[1].tipo)
        assertEquals(1f, f.extras[1].turbulencia)
    }

    @Test fun cada_capa_extra_tiene_su_propia_semilla_igual_que_el_laboratorio() {
        assertEquals(1234 + 1009, CapaExtraV2.semilla(1234, 0))
        assertEquals(1234 + 2018, CapaExtraV2.semilla(1234, 1))
    }

    @Test fun el_dado_legendario_lleva_la_capa_de_estrellas() {
        val f = SkinV2.desdeJson(File("src/main/assets/skins/dado_legendario.json").readText())!!
        val estrellas = f.extras.single()
        assertEquals(CapaExtraV2.PARTICULAS, estrellas.tipo)
        assertTrue(estrellas.destello > 0.5f && estrellas.tamano < 0.3f)
    }
}
