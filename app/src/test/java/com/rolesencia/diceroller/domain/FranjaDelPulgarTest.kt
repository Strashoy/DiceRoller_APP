package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.domain.dados.ResultadoDado
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.dados.ordenParaElegir
import com.rolesencia.diceroller.domain.historial.EntradaHistorial
import com.rolesencia.diceroller.domain.historial.Notacion
import com.rolesencia.diceroller.domain.historial.TiradaGuardada
import com.rolesencia.diceroller.domain.reglas.CatalogoSistemas
import com.rolesencia.diceroller.domain.reglas.Conservar
import com.rolesencia.diceroller.domain.reglas.NivelResultado
import com.rolesencia.diceroller.domain.reglas.ParametrosTirada
import com.rolesencia.diceroller.domain.reglas.sistemas.D20ContraCd
import com.rolesencia.diceroller.domain.reglas.totalFueraDelTitulo
import com.rolesencia.diceroller.domain.texto.Texto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lo que sostiene la pantalla principal en un teléfono angosto (auditoría del capítulo 19). */
class FranjaDelPulgarTest {

    private fun pool(vararg tipos: TipoDado) = tipos.mapIndexed { i, t -> DadoEnMesa(i, t) }

    private fun entrada(instante: Long, sistema: String, pool: List<DadoEnMesa>, parametros: ParametrosTirada = ParametrosTirada()) =
        EntradaHistorial(
            instante, sistema, Notacion.de(pool, parametros.modificador), "1", NivelResultado.NEUTRO,
            titulo = Texto.Literal("1"), detalle = Texto.VACIO, pool = pool, parametros = parametros
        )

    // --- El carrusel ---

    @Test fun los_dados_de_la_mesa_van_primero() {
        // D&D: un d20 en la mesa. Con el orden fijo quedaba sexto, fuera de una pantalla de 320 dp.
        assertEquals(TipoDado.D20, ordenParaElegir(pool(TipoDado.D20)).first())
        assertEquals(
            listOf(TipoDado.D6, TipoDado.D20, TipoDado.D4, TipoDado.D8),
            ordenParaElegir(pool(TipoDado.D20, TipoDado.D6, TipoDado.D6)).take(4)
        )
    }

    @Test fun con_la_mesa_vacia_la_fila_vuelve_al_orden_natural() {
        // Lucas (15/12): al quitar todo con los "−" la fila quedaba d6, dL, d4… con la mesa vacía.
        val leyenda = listOf(TipoDado.D4, TipoDado.D6, TipoDado.D8, TipoDado.D10, TipoDado.LEGENDARIO)
        assertEquals(listOf(TipoDado.D6, TipoDado.LEGENDARIO, TipoDado.D4, TipoDado.D8, TipoDado.D10),
            ordenParaElegir(pool(TipoDado.D6, TipoDado.LEGENDARIO), leyenda))
        assertEquals(leyenda, ordenParaElegir(pool(), leyenda))
    }

    @Test fun el_orden_siempre_trae_todos_los_tipos_una_vez() {
        listOf(pool(), pool(TipoDado.D20), pool(*TipoDado.entries.toTypedArray())).forEach { p ->
            val orden = ordenParaElegir(p)
            assertEquals(TipoDado.entries.size, orden.size)
            assertEquals(TipoDado.entries.toSet(), orden.toSet())
        }
        assertEquals(TipoDado.entries.toList(), ordenParaElegir(pool()))
    }

    // --- El marcador ---

    @Test fun el_total_va_aparte_solo_si_el_titulo_no_lo_dice() {
        assertEquals(19, totalFueraDelTitulo("Éxito", 19))
        assertEquals(25, totalFueraDelTitulo("¡20 natural!", 25))
        assertNull(totalFueraDelTitulo("54", 54))
        assertNull(totalFueraDelTitulo("3 éxitos", 3))
        assertNull(totalFueraDelTitulo("Fallo", null))
        assertEquals(-2, totalFueraDelTitulo("Fallo", -2))
    }

    @Test fun sin_cd_el_d20_no_juzga_y_muestra_el_total() {
        val campo = D20ContraCd.campoObjetivo
        assertTrue(campo.opcional)
        assertNull("al elegir D&D la mesa arranca sin CD", campo.inicial)
        val tirada = listOf(ResultadoDado(DadoEnMesa(0, TipoDado.D20), 14))
        val sinCd = D20ContraCd.evaluar(tirada, ParametrosTirada(modificador = 5, objetivo = null))
        assertEquals(NivelResultado.NEUTRO, sinCd.nivel)
        assertEquals("19", TraductorDePrueba().traducir(sinCd.titulo))
        assertEquals(19, sinCd.total)
        // Con CD sigue juzgando, y el natural 20 es crítico aunque no haya CD.
        assertEquals(NivelResultado.EXITO, D20ContraCd.evaluar(tirada, ParametrosTirada(5, 15)).nivel)
        val veinte = listOf(ResultadoDado(DadoEnMesa(0, TipoDado.D20), 20))
        assertEquals(NivelResultado.EXITO_CRITICO, D20ContraCd.evaluar(veinte, ParametrosTirada()).nivel)
    }

    @Test fun solo_la_cd_es_opcional() {
        // Los demás sistemas necesitan su objetivo para decir algo (habilidad, dificultad, umbral).
        val opcionales = CatalogoSistemas.todos.filter { it.campoObjetivo?.opcional == true }.map { it.id }
        assertEquals(listOf(D20ContraCd.id), opcionales)
        CatalogoSistemas.todos.mapNotNull { it.campoObjetivo }.filterNot { it.opcional }.forEach {
            assertEquals(it.porDefecto, it.inicial)
        }
    }

    // --- La barra superior y el botón "Tirada" ---

    @Test fun los_nombres_cortos_entran_en_un_telefono_angosto() {
        // 148 dp para el nombre en una pantalla de 320 dp: unas 18 letras en negrita de 14 sp.
        // Se controla en los dos idiomas, con los strings.xml reales.
        listOf(TraductorDePrueba("values"), TraductorDePrueba("values-en")).forEach { traductor ->
            val cortos = CatalogoSistemas.todos.map { traductor.traducir(it.nombreCorto) }
            cortos.forEach { assertTrue("$it (${it.length})", it.length <= 18) }
            assertEquals("los nombres cortos no se repiten", cortos.size, cortos.toSet().size)
        }
    }

    @Test fun las_etiquetas_cortas_entran_en_el_boton_tirada() {
        // 50 dp de texto a 12 sp: "Éxitos 10" es lo más largo que entra.
        // En los dos idiomas: "Successes 10" no entraba, por eso el corto en inglés es "Succ.".
        listOf(TraductorDePrueba("values"), TraductorDePrueba("values-en")).forEach { t ->
            CatalogoSistemas.todos.mapNotNull { it.campoObjetivo }.forEach {
                val texto = "${t.traducir(it.etiquetaCorta)} ${it.rango.last}"
                assertTrue(texto, texto.length <= 9)
            }
        }
    }
}
