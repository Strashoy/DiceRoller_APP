package com.rolesencia.diceroller.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** El rótulo de la tarjeta queda con el mismo espacio a cada lado: hasta el borde y hasta el «+» (Lucas, 20/12). */
class RotuloJuntoAlMasTest {

    // Medidas en dp (densidad 1): tarjeta de 56, texto de 16 de alto, margen de abajo 4, «+» de 24 que sobresale 4.
    private fun x(anchoTexto: Int, anchoTarjeta: Int = 56) =
        xRotulo(anchoTarjeta, anchoTexto, altoTexto = 16, margenAbajo = 4f, ladoSigno = 24f, sobresale = 4f)

    /** Borde del «+» a la altura del medio del texto: centro a 8 del borde, 4 por encima del medio, radio 12. */
    private fun bordeDelMas(anchoTarjeta: Int = 56) = anchoTarjeta - 8f - kotlin.math.sqrt(12f * 12f - 4f * 4f)

    @Test
    fun mismoEspacioAlBordeQueAlMas() {
        for (ancho in listOf(12, 18, 24)) {
            val izquierda = x(ancho)
            val derecha = bordeDelMas() - (izquierda + ancho)
            assertEquals(izquierda, derecha, 0.01f)
        }
    }

    @Test
    fun laCurvaDelMasDejaElRotuloMasALaDerechaQueSuPuntoMasALaIzquierda() {
        // Si se tomara el punto más a la izquierda del «+» (56 - 20 = 36), el rótulo quedaría más a la izquierda.
        assertTrue(x(18) > (36f - 18) / 2)
    }

    @Test
    fun unTextoQueNoEntraEmpiezaEnElBorde() {
        assertEquals(0f, x(60), 0f)
    }

    @Test
    fun siLaTarjetaCreceElRotuloLaSigue() {
        assertEquals(x(18) + 10f, x(18, anchoTarjeta = 76), 0.01f)
    }
}
