package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.texto.contar
import org.junit.Assert.assertEquals
import org.junit.Test

/** El marcador decía "éxito(s)" y "hit(s)": ahora el número concuerda con la palabra. */
class PluralTest {

    @Test
    fun soloElUnoVaEnSingular() {
        assertEquals("0 éxitos", contar(0, "éxito", "éxitos"))
        assertEquals("1 éxito", contar(1, "éxito", "éxitos"))
        assertEquals("7 éxitos", contar(7, "éxito", "éxitos"))
        assertEquals("1 seis", contar(1, "seis", "seises"))
        assertEquals("2 seises", contar(2, "seis", "seises"))
    }
}
