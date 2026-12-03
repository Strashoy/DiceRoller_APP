package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.historial.EntradaHistorial
import com.rolesencia.diceroller.domain.historial.Notacion
import com.rolesencia.diceroller.domain.historial.PistaGuardar
import com.rolesencia.diceroller.domain.historial.TiradaGuardada
import com.rolesencia.diceroller.domain.reglas.MesaInicial
import com.rolesencia.diceroller.domain.reglas.NivelResultado
import com.rolesencia.diceroller.domain.reglas.ParametrosTirada
import com.rolesencia.diceroller.domain.reglas.sistemas.SumaLibre
import com.rolesencia.diceroller.domain.texto.Texto
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** "Repetiste esta tirada · Guardar": sólo cuando guardar sirve, y pocas veces. */
class PistaGuardarTest {

    private val sistema = SumaLibre
    private val propia = listOf(DadoEnMesa(0, TipoDado.D8), DadoEnMesa(1, TipoDado.D8))
    private val otra = listOf(DadoEnMesa(0, TipoDado.D20))

    private fun entrada(t: Long, pool: List<DadoEnMesa>, p: ParametrosTirada = ParametrosTirada()) = EntradaHistorial(
        t, sistema.id, Notacion.de(pool, p.modificador), "1", NivelResultado.NEUTRO,
        titulo = Texto.Literal("1"), detalle = Texto.VACIO, pool = pool, parametros = p
    )

    /** El historial va de la más nueva a la más vieja, como en la app. */
    private fun historial(vararg pools: List<DadoEnMesa>) = pools.mapIndexed { i, p -> entrada(100L - i, p) }

    @Test fun sale_la_tercera_vez_que_se_lanza_la_misma_mesa() {
        assertFalse(PistaGuardar.mostrar(historial(propia, otra, propia), emptyList(), sistema, 0))
        assertTrue(PistaGuardar.mostrar(historial(propia, otra, propia, propia), emptyList(), sistema, 0))
    }

    @Test fun no_se_repite_en_la_cuarta_ni_si_ya_se_mostro_dos_veces() {
        assertFalse(PistaGuardar.mostrar(historial(propia, propia, propia, propia), emptyList(), sistema, 0))
        assertFalse(PistaGuardar.mostrar(historial(propia, propia, propia), emptyList(), sistema, PistaGuardar.VECES))
    }

    @Test fun no_sale_para_la_tirada_sugerida_ni_para_una_ya_guardada() {
        val sugerida = MesaInicial.dados(sistema)
        assertFalse(PistaGuardar.mostrar(historial(sugerida, sugerida, sugerida), emptyList(), sistema, 0))
        val guardada = TiradaGuardada("Espada", sistema.id, propia.reversed(), ParametrosTirada())
        assertFalse(PistaGuardar.mostrar(historial(propia, propia, propia), listOf(guardada), sistema, 0))
    }
}
