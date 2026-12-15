package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.apariencia.CategoriaSkin
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.reglas.CatalogoSistemas
import com.rolesencia.diceroller.ui.viewmodel.DiceRollerUiState
import com.rolesencia.diceroller.ui.viewmodel.conSetElegido
import com.rolesencia.diceroller.ui.viewmodel.conSistema
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 15/12: elegir un set a mano ya no apaga "Sets del sistema de juego". Prendido, el set elegido vale hasta
 * cambiar de sistema y el nuevo pone el suyo. Apagado, el elegido queda fijo en todos los sistemas.
 */
class SetAlCambiarSistemaTest {

    private val mio = SkinDado("mio", "Mío", CategoriaSkin.PERSONALIZADAS, cuerpo = 0xFF224466L, tinta = 0xFFFFFFFFL)
    private fun sistema(id: String) = CatalogoSistemas.todos.first { it.id == id }
    private fun en(id: String, prendido: Boolean = true) =
        DiceRollerUiState(skinsDelSistema = prendido).conSistema(sistema(id))

    @Test fun elegir_a_mano_no_apaga_el_interruptor_y_vale_en_ese_sistema() {
        val elegido = en("daggerheart").conSetElegido(mio)
        assertTrue(elegido.skinsDelSistema)
        assertEquals(mio, elegido.skinPara(RolDado.NORMAL))
        assertEquals("dh_miedo", elegido.skinPara(RolDado.ESPECIAL).id)
    }

    @Test fun al_cambiar_de_sistema_vuelve_el_set_del_sistema() {
        val v5 = en("daggerheart").conSetElegido(mio).conSistema(sistema("v5"))
        assertNull(v5.setAManoEn)
        assertTrue(v5.pool.isNotEmpty())
        v5.pool.forEach { assertEquals(if (it.rol == RolDado.ESPECIAL) "v5_hambre" else "v5_normal", it.skin.id) }
        assertEquals("v5_normal", v5.skinParaAgregar.id)
    }

    @Test fun al_volver_al_primer_sistema_tambien_vuelve_su_set() {
        val ida = en("daggerheart").conSetElegido(mio).conSistema(sistema("v5")).conSistema(sistema("daggerheart"))
        assertEquals("dh_esperanza", ida.skinPara(RolDado.NORMAL).id)
    }

    @Test fun apagado_el_set_elegido_queda_fijo_en_todos_los_sistemas() {
        var estado = en("daggerheart", prendido = false).conSetElegido(mio)
        CatalogoSistemas.todos.forEach { s ->
            estado = estado.conSistema(s)
            assertEquals(s.id, mio, estado.skinPara(RolDado.NORMAL))
            estado.pool.filter { it.rol == RolDado.NORMAL }.forEach { assertEquals(s.id, mio, it.skin) }
        }
    }

    @Test fun elegir_dos_veces_en_el_mismo_sistema_no_pisa_el_primero() {
        // Primero el normal, después el especial: el normal elegido sigue.
        val otro = mio.copy(id = "otro")
        val estado = en("daggerheart").conSetElegido(mio).copy(especialSiguiente = true).conSetElegido(otro)
        assertEquals(mio, estado.skinPara(RolDado.NORMAL))
        assertEquals(otro, estado.skinPara(RolDado.ESPECIAL))
    }
}
