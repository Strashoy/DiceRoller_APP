package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.apariencia.ColoresPropios
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** El "+" del creador: colores propios guardados (29/11). */
class ColoresPropiosTest {

    private val azul = 0xFF1565C0L
    private val rojo = 0xFFC62828L
    private val celeste = 0xFF4FC3F7L

    @Test
    fun agrega_al_final_sin_repetir() {
        var lista = ColoresPropios.agregar(emptyList(), azul)
        lista = ColoresPropios.agregar(lista, celeste)
        lista = ColoresPropios.agregar(lista, azul)
        // El azul repetido no se duplica: pasa al final, como el más reciente.
        assertEquals(listOf(celeste, azul), lista)
    }

    @Test
    fun un_color_prearmado_no_se_guarda() {
        assertEquals(emptyList<Long>(), ColoresPropios.agregar(emptyList(), rojo, prearmados = listOf(rojo)))
        assertFalse(ColoresPropios.sePuedeAgregar(emptyList(), rojo, listOf(rojo)))
        assertFalse(ColoresPropios.sePuedeAgregar(listOf(azul), azul, emptyList()))
        assertTrue(ColoresPropios.sePuedeAgregar(listOf(azul), celeste, listOf(rojo)))
    }

    @Test
    fun como_mucho_doce_y_se_va_el_mas_viejo() {
        var lista = emptyList<Long>()
        (1..13).forEach { lista = ColoresPropios.agregar(lista, 0xFF000000L + it) }
        assertEquals(ColoresPropios.MAXIMO, lista.size)
        assertEquals(0xFF000002L, lista.first())
        assertEquals(0xFF00000DL, lista.last())
    }

    @Test
    fun quitar_y_codificar_ida_y_vuelta() {
        val lista = listOf(azul, celeste, rojo)
        assertEquals(listOf(azul, rojo), ColoresPropios.quitar(lista, celeste))
        assertEquals(lista, ColoresPropios.decodificar(ColoresPropios.codificar(lista)))
        assertEquals(emptyList<Long>(), ColoresPropios.decodificar(""))
        assertEquals(listOf(azul), ColoresPropios.decodificar("roto;#1565C0;#12"))
    }
}
