package com.rolesencia.diceroller.tirada

import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.reglas.pool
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

    /** Cada sistema numera sus dados desde 0: el id se repite con otro tipo de dado (13/12). */
    @Test fun al_cambiar_los_dados_solo_quedan_los_valores_que_el_dado_nuevo_tiene() {
        val elegidos = mapOf(0 to 8, 1 to 5, 2 to 3)
        val d6 = pool { agregar(TipoDado.D6, 2) }
        assertEquals(mapOf(1 to 5), ModoDecision.conservarElegidos(elegidos, d6))
        val d20 = pool { agregar(TipoDado.D20, 3) }
        assertEquals(elegidos, ModoDecision.conservarElegidos(elegidos, d20))
    }
}
