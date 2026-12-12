package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.historial.Alternar
import com.rolesencia.diceroller.domain.historial.EntradaHistorial
import com.rolesencia.diceroller.domain.historial.MemoriaAlternar
import com.rolesencia.diceroller.domain.historial.MesaArmada
import com.rolesencia.diceroller.domain.historial.Notacion
import com.rolesencia.diceroller.domain.reglas.NivelResultado
import com.rolesencia.diceroller.domain.reglas.ParametrosTirada
import com.rolesencia.diceroller.domain.texto.Texto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 11/12 (Lucas): el botón ↻ alterna entre dos tiradas sin guardarlas. */
class AlternarTiradaTest {

    private fun pool(vararg tipos: TipoDado) = tipos.mapIndexed { i, t -> DadoEnMesa(i, t) }
    private fun entrada(instante: Long, mesa: MesaArmada) = EntradaHistorial(
        instante, mesa.sistemaId, Notacion.de(mesa.pool, mesa.parametros.modificador), "1", NivelResultado.NEUTRO,
        titulo = Texto.Literal("1"), detalle = Texto.VACIO, pool = mesa.pool, parametros = mesa.parametros
    )
    private val ataque = MesaArmada("d20", pool(TipoDado.D20), ParametrosTirada(modificador = 5))
    private val danio = MesaArmada("d20", pool(TipoDado.D6, TipoDado.D6), ParametrosTirada(modificador = 3))

    @Test fun despues_del_ataque_con_el_danio_armado_lleva_al_ataque() {
        assertEquals(ataque, Alternar.destino(listOf(entrada(1, ataque)), danio, null))
    }

    @Test fun tocar_dos_veces_vuelve_a_lo_que_habia_aunque_no_se_haya_tirado() {
        val historial = listOf(entrada(1, ataque))
        val memoria = MemoriaAlternar(cargada = ataque, antes = danio)
        assertEquals(danio, Alternar.destino(historial, ataque, memoria))
        // Y otra vez: vuelve al ataque.
        assertEquals(ataque, Alternar.destino(historial, danio, MemoriaAlternar(cargada = danio, antes = ataque)))
    }

    @Test fun despues_de_tirar_lo_cargado_sigue_alternando() {
        // Se cargó el ataque con ↻ y se lanzó: la memoria sigue valiendo porque la mesa no cambió.
        val historial = listOf(entrada(2, ataque), entrada(1, ataque))
        assertEquals(danio, Alternar.destino(historial, ataque, MemoriaAlternar(ataque, danio)))
    }

    @Test fun si_se_cambiaron_los_dados_manda_el_historial() {
        val otra = MesaArmada("d20", pool(TipoDado.D8), ParametrosTirada())
        val historial = listOf(entrada(1, ataque))
        assertEquals(ataque, Alternar.destino(historial, otra, MemoriaAlternar(ataque, danio)))
    }

    @Test fun ignora_las_tiradas_de_otro_sistema() {
        val v5 = MesaArmada("v5", pool(TipoDado.D10, TipoDado.D10), ParametrosTirada())
        val historial = listOf(entrada(3, v5), entrada(2, danio), entrada(1, ataque))
        assertEquals(danio, Alternar.destino(historial, ataque, null))
        assertNull(Alternar.destino(listOf(entrada(1, v5)), ataque, null))
    }

    @Test fun no_lleva_a_la_misma_mesa_y_distingue_un_dado_especial() {
        assertNull(Alternar.destino(listOf(entrada(2, ataque), entrada(1, ataque)), ataque, null))
        val normales = MesaArmada("v5", pool(TipoDado.D10, TipoDado.D10), ParametrosTirada())
        val hambre = MesaArmada("v5", listOf(DadoEnMesa(0, TipoDado.D10), DadoEnMesa(1, TipoDado.D10, RolDado.ESPECIAL)), ParametrosTirada())
        assertEquals(hambre, Alternar.destino(listOf(entrada(1, hambre)), normales, null))
    }

    @Test fun sin_historial_esta_apagado() {
        assertNull(Alternar.destino(emptyList(), ataque, null))
    }
}
