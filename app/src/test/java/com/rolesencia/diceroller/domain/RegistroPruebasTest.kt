package com.rolesencia.diceroller.domain

import com.rolesencia.pro.dominio.RegistroPruebas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Una tirada de prueba por skin por día (29/11, opción C). */
class RegistroPruebasTest {

    @Test
    fun una_prueba_por_skin_por_dia() {
        val hoy = 20_786L
        var registro = emptyMap<String, Long>()
        assertTrue(RegistroPruebas.puedeProbar(registro, "fitd_humo", hoy))
        registro = RegistroPruebas.registrar(registro, "fitd_humo", hoy)
        assertFalse(RegistroPruebas.puedeProbar(registro, "fitd_humo", hoy))
        // Otra skin el mismo día, sí.
        assertTrue(RegistroPruebas.puedeProbar(registro, "coc_mythos", hoy))
        // La misma skin al día siguiente, sí.
        assertTrue(RegistroPruebas.puedeProbar(registro, "fitd_humo", hoy + 1))
    }

    @Test
    fun solo_guarda_las_pruebas_de_hoy() {
        val ayer = mapOf("fitd_humo" to 20_785L, "coc_mythos" to 20_785L)
        assertEquals(mapOf("v5_hambre" to 20_786L), RegistroPruebas.registrar(ayer, "v5_hambre", 20_786L))
    }

    @Test
    fun codificar_y_decodificar_ida_y_vuelta() {
        val registro = mapOf("fitd_humo" to 20_786L, "mia_1732900000000" to 20_786L)
        assertEquals(registro, RegistroPruebas.decodificar(RegistroPruebas.codificar(registro)))
        assertEquals(emptyMap<String, Long>(), RegistroPruebas.decodificar(""))
        assertEquals(mapOf("ok" to 5L), RegistroPruebas.decodificar("roto;=3;ok=5;x=no"))
    }

    @Test
    fun el_dia_cambia_a_medianoche_local() {
        val utc3 = -3 * 3_600_000
        // 29/11/2026 23:59 en Buenos Aires = 30/11 02:59 UTC: para el teléfono sigue siendo el 29.
        val antes = 1_796_007_540_000L
        val despues = antes + 2 * 60_000L
        assertEquals(RegistroPruebas.diaLocal(antes, utc3) + 1, RegistroPruebas.diaLocal(despues, utc3))
    }

    // --- Torres (20/12): 3 tiradas de prueba y después una por día ---

    @Test
    fun las_tres_primeras_no_esperan_al_dia_siguiente() {
        val hoy = 20_807L
        var r = emptyMap<String, Long>()
        repeat(3) { k ->
            assertEquals(3 - k, RegistroPruebas.quedan(r, "torre:castillo", 3))
            assertTrue(RegistroPruebas.puedeProbar(r, "torre:castillo", hoy, 3))
            r = RegistroPruebas.registrarContando(r, "torre:castillo", hoy)
        }
        assertEquals(0, RegistroPruebas.quedan(r, "torre:castillo", 3))
        assertFalse(RegistroPruebas.puedeProbar(r, "torre:castillo", hoy, 3))
        // Al otro día, una; y la cuenta no se borra.
        assertTrue(RegistroPruebas.puedeProbar(r, "torre:castillo", hoy + 1, 3))
        r = RegistroPruebas.registrarContando(r, "torre:castillo", hoy + 1)
        assertFalse(RegistroPruebas.puedeProbar(r, "torre:castillo", hoy + 1, 3))
        assertEquals(4, RegistroPruebas.usadas(r, "torre:castillo"))
    }

    @Test
    fun la_cuenta_sobrevive_a_otras_pruebas_y_al_guardado() {
        val r = RegistroPruebas.registrarContando(emptyMap(), "torre:cuero", 20_807L)
        val conSkin = RegistroPruebas.registrar(r, "v5_hambre", 20_808L)
        assertEquals(1, RegistroPruebas.usadas(conSkin, "torre:cuero"))
        assertEquals(conSkin, RegistroPruebas.decodificar(RegistroPruebas.codificar(conSkin)))
        // Las skins siguen con una por día y sin cupo.
        assertFalse(RegistroPruebas.puedeProbar(conSkin, "v5_hambre", 20_808L))
    }
}
