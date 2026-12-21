package com.rolesencia.diceroller.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** El rótulo de la tarjeta queda a mitad de camino entre el centro del espacio libre y el centro del dado (Lucas, 20/12). */
class RotuloJuntoAlMasTest {

    // Medidas en dp (densidad 1): tarjeta de 56, texto de 16 de alto, margen de abajo 4, «+» de 24 que sobresale 4.
    private fun x(anchoTexto: Int, anchoTarjeta: Int = 56) =
        xRotulo(anchoTarjeta, anchoTexto, altoTexto = 16, margenAbajo = 4f, ladoSigno = 24f, sobresale = 4f)

    /** Borde del «+» a la altura del medio del texto: centro a 8 del borde, 4 por encima del medio, radio 12. */
    private fun bordeDelMas(anchoTarjeta: Int = 56) = anchoTarjeta - 8f - kotlin.math.sqrt(12f * 12f - 4f * 4f)

    @Test
    fun quedaAMitadDeCaminoEntreLoLibreYElDado() {
        for (ancho in listOf(12, 18, 24)) {
            val enLoLibre = (bordeDelMas() - ancho) / 2f
            val bajoElDado = (56f - ancho) / 2f
            assertEquals((enLoLibre + bajoElDado) / 2f, x(ancho), 0.01f)
        }
    }

    @Test
    fun noTocaElMas() {
        for (ancho in listOf(12, 18, 24)) assertTrue(x(ancho) + ancho < bordeDelMas())
    }

    @Test
    fun siLaTarjetaCreceElRotuloLaSigue() {
        assertEquals(x(18) + 10f, x(18, anchoTarjeta = 76), 0.01f)
    }
}
