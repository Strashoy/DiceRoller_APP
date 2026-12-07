package com.rolesencia.diceroller.sensorial

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pruebas del detector de agitado (F15): verifica que responda en horizontal y vertical con
 * acelerómetro físico crudo, que no pierda sacudidas continuas (bug del pico deslizante) y que
 * ignore giros suaves o golpes aislados.
 */
class DetectorAgitadoTest {

    private companion object {
        const val G = 9.81f
    }

    @Test fun sacudida_horizontal_continua_ida_y_vuelta_dispara() {
        // Caso real que fallaba en F15: sacudir fuerte de lado a lado sin pausa entre muestras de 20 ms.
        val d = DetectorAgitado()
        assertNull(d.registrar(0f, G, 0f, 0L))
        // Ida a la derecha durante 80 ms (muestras cada 20 ms: antes pisaba primerPico en cada muestra)
        assertNull(d.registrar(15f, G, 0f, 20L))
        assertNull(d.registrar(15f, G, 0f, 40L))
        assertNull(d.registrar(15f, G, 0f, 60L))
        assertNull(d.registrar(15f, G, 0f, 80L))
        // Vuelta hacia la izquierda en t = 120 ms (100 ms tras el primer pico, dirección opuesta)
        val fuerza = d.registrar(-15f, G, 0f, 120L)
        assertNotNull("una sacudida horizontal ida y vuelta debe disparar", fuerza)
        assertTrue("fuerza normalizada en rango: $fuerza", fuerza!! in 0.3f..1f)
    }

    @Test fun sacudida_vertical_dos_impulsos_dispara() {
        val d = DetectorAgitado()
        assertNull(d.registrar(0f, G, 0f, 0L))
        // Primer impulso hacia arriba
        assertNull(d.registrar(0f, G + 14f, 0f, 20L))
        // Breve pausa intermedia
        assertNull(d.registrar(0f, G, 0f, 100L))
        // Segundo impulso hacia arriba dentro de la ventana
        val fuerza = d.registrar(0f, G + 14f, 0f, 220L)
        assertNotNull("dos impulsos verticales seguidos deben disparar", fuerza)
    }

    @Test fun girar_el_telefono_suavemente_para_mostrar_al_dm_no_dispara() {
        val d = DetectorAgitado()
        // Giro de 90° en 600 ms (30 pasos de 20 ms): la gravedad rota de Y a X suavemente.
        for (i in 0..30) {
            val ang = (PI / 2.0) * (i / 30.0)
            val x = (G * sin(ang)).toFloat()
            val y = (G * cos(ang)).toFloat()
            assertNull("girar el teléfono no debe lanzar (paso $i)", d.registrar(x, y, 0f, i * 20L))
        }
    }

    @Test fun un_golpe_aislado_sobre_la_mesa_no_dispara() {
        val d = DetectorAgitado()
        assertNull(d.registrar(0f, G, 0f, 0L))
        // Golpe breve de 40 ms en Z, luego quieto
        assertNull(d.registrar(0f, G, 20f, 20L))
        assertNull(d.registrar(0f, G, 18f, 40L))
        for (t in 60L..1000L step 20L) {
            assertNull("un golpe aislado no debe disparar (t=$t)", d.registrar(0f, G, 0f, t))
        }
    }

    @Test fun espera_minima_evita_doble_lanzamiento_inmediato() {
        val d = DetectorAgitado()
        assertNull(d.registrar(0f, G, 0f, 0L))
        assertNull(d.registrar(16f, G, 0f, 20L))
        assertNotNull(d.registrar(-16f, G, 0f, 140L))
        // Sacudir de nuevo 300 ms después: debe ignorarse durante ESPERA_MS (1500 ms)
        assertNull(d.registrar(16f, G, 0f, 300L))
        assertNull(d.registrar(-16f, G, 0f, 440L))
        // Pasada la espera sí vuelve a disparar
        assertNull(d.registrar(0f, G, 0f, 1700L))
        assertNull(d.registrar(16f, G, 0f, 1800L))
        assertNotNull(d.registrar(-16f, G, 0f, 1920L))
    }
}
