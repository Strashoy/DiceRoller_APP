package com.rolesencia.diceroller.tirada

import com.rolesencia.diceroller.tirada.ModoDecision.FISICA_REAL
import com.rolesencia.diceroller.tirada.ModoDecision.PREDETERMINADO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** En la tienda el modo no se elige: lo decide Discord (12/12). */
class ModoEfectivoTest {
    @Test fun en_la_tienda_sin_discord_es_fisica_real() {
        assertEquals(FISICA_REAL, ModoDecision.efectivo(FISICA_REAL, discordActivo = false, debug = false))
        // Aunque un tester haya dejado guardado el otro modo.
        assertEquals(FISICA_REAL, ModoDecision.efectivo(PREDETERMINADO, discordActivo = false, debug = false))
    }

    @Test fun en_la_tienda_con_discord_es_predeterminado() {
        assertEquals(PREDETERMINADO, ModoDecision.efectivo(FISICA_REAL, discordActivo = true, debug = false))
    }

    @Test fun en_debug_fisica_real_se_porta_como_la_tienda_y_predeterminado_se_fuerza() {
        assertEquals(FISICA_REAL, ModoDecision.efectivo(FISICA_REAL, discordActivo = false, debug = true))
        assertEquals(PREDETERMINADO, ModoDecision.efectivo(FISICA_REAL, discordActivo = true, debug = true))
        assertEquals(PREDETERMINADO, ModoDecision.efectivo(PREDETERMINADO, discordActivo = false, debug = true))
    }

    @Test fun los_valores_elegidos_solo_valen_en_debug_con_el_modo_forzado() {
        assertFalse(ModoDecision.valoresElegidos(PREDETERMINADO, elegirValores = true, debug = false))
        assertFalse(ModoDecision.valoresElegidos(FISICA_REAL, elegirValores = true, debug = true))
        assertTrue(ModoDecision.valoresElegidos(PREDETERMINADO, elegirValores = true, debug = true))
    }
}
