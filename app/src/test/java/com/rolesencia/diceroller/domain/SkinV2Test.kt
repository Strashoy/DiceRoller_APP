package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.apariencia.CategoriaSkin
import com.rolesencia.diceroller.domain.apariencia.FichasV2
import com.rolesencia.diceroller.domain.apariencia.PaletaV2
import com.rolesencia.diceroller.domain.apariencia.RuidoV2
import com.rolesencia.diceroller.domain.apariencia.SkinV2
import com.rolesencia.diceroller.domain.apariencia.Tipografia
import com.rolesencia.diceroller.domain.pro.ReglasPro
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 03/12: fichas `dadodice.skin/2` del Laboratorio de dados en la app. */
class SkinV2Test {

    private val legendario = File("src/main/assets/skins/dado_legendario.json").readText()

    @After fun limpiar() = FichasV2.limpiar()

    @Test fun lee_la_ficha_del_dado_legendario_tal_como_la_exporta_el_laboratorio() {
        val f = SkinV2.desdeJson(legendario)
        assertNotNull(f)
        f!!
        assertEquals("Dado Legendario", f.nombre)
        assertEquals(41204, f.semilla)
        assertEquals("capas", f.cuerpo.degradadoModo)
        assertEquals(0.64f, f.cuerpo.translucidez, 1e-6f)
        assertEquals(0.77f, f.particulas.cantidad, 1e-6f)
        assertNull(f.numeros.contornoGrosor)
        val p = PaletaV2(f)
        assertEquals(0xFF61307AL, p.cuerpo)
        assertEquals(0xFF112698L, p.tono3)
        assertEquals(Tipografia.MODERNA, p.tipografia)
        assertEquals(0f, p.grosorContorno, 0f)
    }

    @Test fun rechaza_lo_que_no_es_una_ficha() {
        assertNull(SkinV2.desdeJson("hola"))
        assertNull(SkinV2.desdeJson("""{"formato":"otro","nombre":"x","colores":{"cuerpo":"#000000"}}"""))
        assertNull(SkinV2.desdeJson("""{"formato":"dadodice.skin/2","nombre":"x","colores":{"cuerpo":"verde"}}"""))
    }

    @Test fun una_ficha_minima_toma_los_valores_por_defecto() {
        val f = SkinV2.desdeJson("""{"formato":"dadodice.skin/2","nombre":"Mínima","colores":{"cuerpo":"#123456"},"campoNuevo":1}""")!!
        val p = PaletaV2(f)
        assertEquals(p.cuerpo, p.secundario)
        assertEquals(0.18f, f.numeros.tamano, 0f)
        assertEquals(Tipografia.CLASICA, p.tipografia)
    }

    @Test fun la_ficha_del_catalogo_conserva_la_skin_y_su_regla_pro() {
        FichasV2.registrar("dado_legendario", SkinV2.desdeJson(legendario)!!)
        val skin = CatalogoSkins.porId("dado_legendario")
        assertEquals(CategoriaSkin.SISTEMA, skin.categoria)
        assertTrue(FichasV2.laboratorio.isEmpty())
        assertTrue(ReglasPro.usaAlgoPro(skin))
        assertTrue(ReglasPro.esDeSuSistema(skin, "rolesencia"))
    }

    @Test fun una_ficha_sin_skin_en_el_catalogo_es_de_laboratorio_y_no_pide_pro() {
        FichasV2.registrar("lab_prueba", SkinV2.desdeJson(legendario)!!)
        val skin = CatalogoSkins.porId("lab_prueba")
        assertEquals("lab_prueba", skin.id)
        assertEquals(CategoriaSkin.LABORATORIO, skin.categoria)
        assertFalse(ReglasPro.usaAlgoPro(skin))
    }

    @Test fun el_ruido_es_determinista_y_queda_entre_0_y_1() {
        repeat(200) { k ->
            val x = k * 0.37f; val y = k * 0.11f - 3f; val z = k * 0.05f
            val a = RuidoV2.fbm(x, y, z, 41204)
            assertEquals(a, RuidoV2.fbm(x, y, z, 41204), 0f)
            assertTrue(a in 0f..1f)
        }
        val azar = RuidoV2.Azar(7)
        assertTrue((0 until 100).map { azar.siguiente() }.all { it in 0f..1f })
    }
}
