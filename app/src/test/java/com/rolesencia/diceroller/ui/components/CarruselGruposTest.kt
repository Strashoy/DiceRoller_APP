package com.rolesencia.diceroller.ui.components

import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.domain.dados.ResultadoDado
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.dados.TipoDado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CarruselGruposTest {

    @Test
    fun dualD12_separaNormalYEspecialAntesYDespuesDeTirar() {
        val esperanza = CatalogoSkins.porId("dh_esperanza")
        val miedo = CatalogoSkins.porId("dh_miedo")
        val d1 = DadoEnMesa(1, TipoDado.D12, RolDado.NORMAL, esperanza)
        val d2 = DadoEnMesa(2, TipoDado.D12, RolDado.ESPECIAL, miedo)
        val orden = listOf(TipoDado.D12, TipoDado.D4)

        val antes = construirEntradasCarrusel(orden, listOf(d1, d2), emptyList(), false, esperanza)
        assertEquals(3, antes.size)
        assertEquals(RolDado.NORMAL, antes[0].muestra.rol)
        assertEquals(esperanza.id, antes[0].muestra.skin.id)
        assertEquals(1, antes[0].cantidad)
        assertTrue(antes[0].esGrupoActivo)
        assertEquals(RolDado.ESPECIAL, antes[1].muestra.rol)
        assertEquals(miedo.id, antes[1].muestra.skin.id)
        assertEquals(1, antes[1].cantidad)
        assertEquals(TipoDado.D4, antes[2].tipo)
        assertFalse(antes[2].esGrupoActivo)

        val despues = construirEntradasCarrusel(
            orden,
            listOf(d1, d2),
            listOf(ResultadoDado(d1, 10), ResultadoDado(d2, 6)),
            false,
            esperanza
        )
        assertEquals(listOf(10), despues[0].resultados.map { it.valor })
        assertEquals(listOf(6), despues[1].resultados.map { it.valor })
    }

    @Test
    fun mismoTipoConSkinsDistintas_seSeparaSinDependerDeRolNiSistema() {
        val rojo = CatalogoSkins.porId("rojo")
        val oro = CatalogoSkins.porId("oro_pulido")
        val galaxia = CatalogoSkins.porId("galaxia")
        val pool = listOf(
            DadoEnMesa(1, TipoDado.D20, RolDado.NORMAL, rojo),
            DadoEnMesa(2, TipoDado.D20, RolDado.NORMAL, oro),
            DadoEnMesa(3, TipoDado.D20, RolDado.NORMAL, rojo),
            DadoEnMesa(4, TipoDado.D20, RolDado.NORMAL, galaxia),
            DadoEnMesa(5, TipoDado.D20, RolDado.NORMAL, oro)
        )

        val entradas = construirEntradasCarrusel(listOf(TipoDado.D20), pool, emptyList(), false, rojo)
        assertEquals(3, entradas.size)
        assertEquals(listOf("rojo", "oro_pulido", "galaxia"), entradas.map { it.muestra.skin.id })
        assertEquals(listOf(2, 2, 1), entradas.map { it.cantidad })
        assertEquals("D20", entradas[0].key)
    }

    @Test
    fun dadosIguales_quedanAgrupadosEnUnaSolaTarjeta() {
        val marfil = CatalogoSkins.porId("marfil")
        val pool = (1..3).map { DadoEnMesa(it, TipoDado.D6, RolDado.NORMAL, marfil) }

        val entradas = construirEntradasCarrusel(listOf(TipoDado.D6), pool, emptyList(), false, marfil)
        assertEquals(1, entradas.size)
        assertEquals(3, entradas[0].cantidad)
    }
}
