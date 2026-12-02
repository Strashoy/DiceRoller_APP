package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.texto.Clave
import com.rolesencia.diceroller.domain.texto.CodecTexto
import com.rolesencia.diceroller.domain.texto.Texto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class CodecTextoTest {

    private fun idaYVuelta(t: Texto) = assertEquals(t, CodecTexto.decodificar(CodecTexto.codificar(t)))

    @Test fun todos_los_tipos_van_y_vuelven() {
        idaYVuelta(Texto.VACIO)
        idaYVuelta(Texto.Literal("¡Crítico! (a, b) | 50% · x\ny"))
        idaYVuelta(Texto.de(Clave.RESULTADO_EXITO))
        idaYVuelta(Texto.de(Clave.POOL_REGLAS_BASE, "d10", 6))
        idaYVuelta(Texto.de(Clave.FITD_DADO_CLAVE, 6))
        idaYVuelta(Texto.plural(Clave.POOL_EXITOS_DE, 3, 5))
        idaYVuelta(Texto.Unido(listOf(Texto.plural(Clave.SEIS_SEISES, 2), Texto.Literal("a,b"), Texto.de(Clave.SEIS_PANICO)), " · "))
        idaYVuelta(Texto.Unido(listOf(Texto.Unido(listOf(Texto.Literal("x"), Texto.Literal("y")), ", "), Texto.Literal("z")), " "))
    }

    @Test fun la_linea_no_trae_separadores_del_historial() {
        val linea = CodecTexto.codificar(Texto.Literal("a|b\nc"))
        assertFalse('|' in linea)
        assertFalse('\n' in linea)
    }

    @Test fun lo_roto_o_viejo_devuelve_null() {
        assertNull(CodecTexto.decodificar("Éxito"))
        assertNull(CodecTexto.decodificar("K(CLAVE_QUE_NO_EXISTE)"))
        assertNull(CodecTexto.decodificar("L(sin cerrar"))
        assertNull(CodecTexto.decodificar(""))
    }
}
