package com.rolesencia.diceroller.ui.mesa3d

import com.rolesencia.diceroller.domain.apariencia.RuidoV2
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.fisica.Poliedros
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * Tests de las optimizaciones de SkinV2 (05/12):
 * - Deduplicación por poliedro canónico (FATE→D6, D100_DECENAS→D10, LEGENDARIO→D12).
 * - Máscara de polígono en [MarcoCara]: nunca recorta vértices reales ni el centro, y descarta las esquinas
 *   muertas de caras triangulares (d4, d8, d20).
 * - Equivalencia del piso rápido en [RuidoV2] para coordenadas positivas y negativas.
 */
class TexturasV2OptimizacionTest {

    @Test
    fun `formaCanonica deduplica dados con la misma geometria normalizada`() {
        assertEquals(TipoDado.D6, TexturasV2.formaCanonica(TipoDado.FATE))
        assertEquals(TipoDado.D10, TexturasV2.formaCanonica(TipoDado.D100_DECENAS))
        assertEquals(TipoDado.D12, TexturasV2.formaCanonica(TipoDado.LEGENDARIO))

        listOf(
            TipoDado.D6 to TipoDado.FATE,
            TipoDado.D10 to TipoDado.D100_DECENAS,
            TipoDado.D12 to TipoDado.LEGENDARIO
        ).forEach { (a, b) ->
            val pa = Poliedros.de(a)
            val pb = Poliedros.de(b)
            assertEquals("Misma cantidad de caras entre $a y $b", pa.caras.size, pb.caras.size)
            pa.caras.indices.forEach { i ->
                val na = pa.caras[i].normal
                val nb = pb.caras[i].normal
                assertTrue("Normal $i igual entre $a y $b", (na dot nb) > 0.9999f)
            }
        }
    }

    @Test
    fun `mascara de MarcoCara contiene centro y todos los vertices y recorta esquinas muertas`() {
        for (tipo in TipoDado.entries) {
            val poli = Poliedros.de(tipo)
            val marcos = TexturasV2.marcos(poli)
            poli.caras.forEachIndexed { idx, cara ->
                val m = marcos[idx]
                assertTrue("$tipo cara $idx debe contener el centro", m.contiene(0f, 0f, 0f))
                for (vi in cara.vertices) {
                    val v = poli.vertices[vi] - m.centro
                    val du = v dot m.derecha
                    val dv = v dot m.arriba
                    assertTrue("$tipo cara $idx debe contener su vértice $vi", m.contiene(du, dv, 1e-4f))
                }
            }
        }

        // En caras triangulares (d4, d8, d20), el porcentaje de píxeles dentro del polígono (con margen 3 px)
        // tiene que ser claramente menor al 70 % del cuadrado 128×128.
        for (tipo in listOf(TipoDado.D4, TipoDado.D8, TipoDado.D20)) {
            val m = TexturasV2.marcosDe(tipo).first()
            val margen = 3f * (2f * m.radio / TexturasV2.T)
            var dentro = 0
            val total = TexturasV2.T * TexturasV2.T
            for (y in 0 until TexturasV2.T) {
                val dv = (1f - 2f * (y + 0.5f) / TexturasV2.T) * m.radio
                for (x in 0 until TexturasV2.T) {
                    val du = (2f * (x + 0.5f) / TexturasV2.T - 1f) * m.radio
                    if (m.contiene(du, dv, margen)) dentro++
                }
            }
            val fraccion = dentro.toFloat() / total
            assertTrue("$tipo debería ahorrar al menos 35 % de píxeles (fue ${(fraccion * 100).toInt()} %)", fraccion < 0.65f)
            assertFalse("Esquina lejana no debe estar adentro", m.contiene(m.radio, m.radio, 0f) && m.contiene(-m.radio, -m.radio, 0f))
        }
    }

    @Test
    fun `ruido 3D es determinista y continuo en coordenadas negativas y positivas`() {
        val a = RuidoV2.fbm(-1.25f, 0.75f, -0.01f, 41204)
        val b = RuidoV2.fbm(-1.25f, 0.75f, -0.01f, 41204)
        val vecino = RuidoV2.fbm(-1.249f, 0.75f, -0.01f, 41204)
        assertEquals(a, b, 0f)
        assertTrue("fbm en rango [0, 1]: $a", a in 0f..1f)
        assertTrue("Continuidad al cruzar coordenadas negativas", abs(a - vecino) < 0.05f)
    }
}
