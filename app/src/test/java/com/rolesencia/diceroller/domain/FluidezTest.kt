package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.rendimiento.EstadoFluidez
import com.rolesencia.diceroller.domain.rendimiento.Fluidez
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FluidezTest {

    private fun tiradas(vararg t: Pair<Int, Float>): EstadoFluidez =
        t.fold(EstadoFluidez()) { e, (dados, cps) -> Fluidez.registrar(e, dados, cps) }

    @Test fun `la mediana descarta los primeros cuadros y las pausas`() {
        // 3 cuadros caros del fondo, una pausa de segundo plano y 20 cuadros de 50 ms: 20 cuadros/s.
        val intervalos = listOf(300f, 300f, 300f, 2000f) + List(20) { 50f }
        assertEquals(20f, Fluidez.cuadrosPorSegundo(intervalos)!!, 0.01f)
    }

    @Test fun `una tirada corta o salteada no cuenta`() {
        assertNull(Fluidez.cuadrosPorSegundo(List(40) { 16f }))          // 0,6 s de caída
        assertNull(Fluidez.cuadrosPorSegundo(List(3 + 8) { 150f }))      // 8 cuadros
    }

    @Test fun `una tirada muy lenta igual cuenta`() {
        // 8 cuadros/s durante 2 s: 16 cuadros. Con un mínimo de 20 no contaría justo el peor caso.
        assertEquals(8f, Fluidez.cuadrosPorSegundo(List(3 + 16) { 125f })!!, 0.01f)
    }

    @Test fun `diez cuadros alcanzan solo si la caida dura un segundo`() {
        // El mínimo es de muestra, no de fluidez: 10 cuadros en 1 s son 10 cuadros/s, lenta sin discusión.
        assertEquals(10f, Fluidez.cuadrosPorSegundo(List(3 + 10) { 100f })!!, 0.01f)
        assertTrue(Fluidez.cuadrosPorSegundo(List(3 + 10) { 100f })!! < Fluidez.LENTA - Fluidez.MARGEN)
        assertNull(Fluidez.cuadrosPorSegundo(List(3 + 9) { 100f }))      // 9 cuadros: no cuenta
        // Un teléfono fluido nunca llega con solo 10 cuadros: en 1 s junta 20 o más.
        assertNull(Fluidez.cuadrosPorSegundo(List(3 + 10) { 50f }))      // 10 cuadros a 20/s: 0,5 s
        assertNull(Fluidez.cuadrosPorSegundo(List(3 + 19) { 50f }))      // 19 cuadros a 20/s: 0,95 s
        assertEquals(20f, Fluidez.cuadrosPorSegundo(List(3 + 20) { 50f })!!, 0.01f)
    }

    @Test fun `al cambiar de lugar avisa si la mesa ya pasa el limite de ese lugar`() {
        val castillo = EstadoFluidez(limite = 25)
        assertTrue(Fluidez.superaLimite(castillo, 30))
        assertFalse(Fluidez.superaLimite(castillo, 25))
        assertFalse(Fluidez.superaLimite(EstadoFluidez(), 30))   // sin medir: no avisa
    }

    @Test fun `cada torre se mide aparte y las dos bandejas son un lugar`() {
        assertEquals("bandeja", com.rolesencia.diceroller.domain.rendimiento.LugarFluidez.de(null))
        assertEquals("castillo", com.rolesencia.diceroller.domain.rendimiento.LugarFluidez.de("castillo"))
    }

    @Test fun `una sola tirada lenta no baja el limite`() {
        assertNull(tiradas(9 to 30f, 20 to 12f).limite)
    }

    @Test fun `dos lentas seguidas bajan a la mayor cantidad que anduvo fluida`() {
        assertEquals(9, tiradas(5 to 50f, 9 to 30f, 20 to 12f, 18 to 15f).limite)
    }

    @Test fun `sin ninguna fluida conocida baja a la lenta menos uno`() {
        assertEquals(17, tiradas(20 to 12f, 18 to 15f).limite)
    }

    @Test fun `una fluida en el medio corta la racha de lentas`() {
        assertNull(tiradas(20 to 12f, 9 to 30f, 20 to 12f).limite)
    }

    @Test fun `vuelve a subir con dos tiradas buenas por encima del limite`() {
        val bajo = tiradas(20 to 12f, 20 to 12f)                       // límite 19
        assertEquals(19, bajo.limite)
        assertEquals(19, Fluidez.registrar(bajo, 22, 30f).limite)       // una sola no alcanza
        assertEquals(22, tiradas(20 to 12f, 20 to 12f, 22 to 30f, 25 to 30f).limite)
    }

    @Test fun `veinte justos no es lenta aunque la pantalla redondee`() {
        // A 60 Hz una mediana de 3 cuadros de pantalla da 20; con temblor del reloj, 19,96.
        assertNull(tiradas(40 to 19.96f, 40 to 19.96f).limite)
        assertEquals(39, tiradas(40 to 15f, 40 to 15f).limite)
    }

    @Test fun `para subir hace falta margen`() {
        // 22 cuadros/s no es lenta, pero tampoco alcanza para subir: el límite no rebota.
        assertEquals(19, tiradas(20 to 12f, 20 to 12f, 22 to 22f, 22 to 22f).limite)
    }

    @Test fun `en el tope ya no hay limite`() {
        assertNull(tiradas(20 to 12f, 20 to 12f, 30 to 40f, 30 to 40f).limite)
    }

    @Test fun `el aviso sale solo al cruzar el limite`() {
        val e = EstadoFluidez(limite = 12)
        assertTrue(Fluidez.cruzaLimite(e, 12, 13))
        assertFalse(Fluidez.cruzaLimite(e, 13, 14))     // ya estaba por encima
        assertFalse(Fluidez.cruzaLimite(e, 11, 12))
        assertTrue(Fluidez.cruzaLimite(e, 10, 16))      // un set que lo pasa de golpe
        assertFalse(Fluidez.cruzaLimite(EstadoFluidez(), 29, 30))
    }

    @Test fun `se guarda y se recupera igual`() {
        val e = tiradas(5 to 50f, 9 to 30f, 20 to 12f)
        assertEquals(e, Fluidez.decodificar(Fluidez.codificar(e)))
        assertEquals(EstadoFluidez(), Fluidez.decodificar("basura"))
        assertEquals(EstadoFluidez(), Fluidez.decodificar(null))
    }
}
