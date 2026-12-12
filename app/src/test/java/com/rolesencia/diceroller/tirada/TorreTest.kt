package com.rolesencia.diceroller.tirada

import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.reglas.pool
import com.rolesencia.diceroller.fisica.LectorCara
import com.rolesencia.diceroller.fisica.Vec3
import com.rolesencia.diceroller.fisica.motor.MotorFisicoPropio
import com.rolesencia.diceroller.tirada.predeterminada.PreSimulador
import com.rolesencia.diceroller.tirada.predeterminada.SesionResultadoPredeterminado
import com.rolesencia.diceroller.tirada.torre.ModelosTorre
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Las tres torres: los dados bajan por las rampas, salen a la bandeja, no se superponen y la tirada termina. */
class TorreTest {

    private fun mesa(n: Int) = ConfigMesa.para(n, 1.2f).let { it.copy(profundidad = maxOf(it.profundidad, ModelosTorre.PROFUNDIDAD_MINIMA)) }

    @Test fun los_dados_salen_de_cada_torre_a_la_bandeja() {
        for (id in ModelosTorre.ids) {
            for (n in listOf(1, 3, 6, 10, 15, 20)) {
                var tiempo = 0f; var forzados = 0; var empujones = 0; var golpecitos = 0; var adentro = 0; var peorSolape = 0f; var maximo = 0f
                repeat(10) { k ->
                    val semilla = 900L + n * 31 + k
                    val dados = pool { repeat(n) { i -> agregar(TipoDado.entries[(i + k) % TipoDado.entries.size]) } }
                    val m = mesa(n)
                    val modelo = ModelosTorre.construir(id, m)
                    val motor = MotorFisicoPropio(semilla = semilla)
                    val sim = SimulacionTirada(
                        dados, GeneradorLanzamiento.impulsosTorre(dados, modelo, Random(semilla), alturaEntrada = modelo.alturaCaida + ENTRADA_SOBRE_BOCA), emptyList(), m, semilla,
                        motor = motor, escenario = modelo.escenarioFisico()
                    )
                    while (!sim.terminada) sim.paso()
                    tiempo += sim.tiempo; forzados += sim.forzados; empujones += sim.empujones; golpecitos += sim.golpecitos
                    maximo = maxOf(maximo, sim.tiempo)
                    peorSolape = maxOf(peorSolape, motor.solapamientoMaximo())
                    adentro += sim.estados().count { modelo.escenarioFisico().dentroDeTorre(it.posicion) }
                    sim.estados().forEach { e ->
                        assertTrue("$id n=$n montado", !LectorCara.leer(e.dado.tipo, e.orientacion, e.apoyo).estaMontado(SimulacionTirada.ALINEACION_MINIMA))
                    }
                }
                println("$id n=$n: media ${"%.2f".format(tiempo / 10)} s, máx ${"%.2f".format(maximo)} s, empujones $empujones, golpecitos $golpecitos, forzados $forzados, adentro $adentro, solape $peorSolape")
                assertEquals("$id n=$n: dados que quedaron dentro de la torre", 0, adentro)
                assertTrue("$id n=$n solape $peorSolape", peorSolape <= SimulacionTirada.SOLAPAMIENTO_TOLERADO)
            }
        }
    }

    /** 12/12: el muro del castillo no llegaba a la torre y los dados salían por los costados. */
    @Test fun en_el_castillo_ningun_dado_pasa_el_muro() {
        for (proporcion in listOf(1.2f, 1.6f)) for (n in listOf(3, 10, 20)) repeat(5) { k ->
            val semilla = 500L + n * 31 + k
            val dados = pool { repeat(n) { i -> agregar(TipoDado.entries[(i + k) % TipoDado.entries.size]) } }
            val m = ConfigMesa.para(n, proporcion).let { it.copy(profundidad = maxOf(it.profundidad, ModelosTorre.PROFUNDIDAD_MINIMA)) }
            val modelo = ModelosTorre.construir("castillo", m)
            val espera = GeneradorLanzamiento.disposicionInicial(dados, m, modelo.zonaBandeja)
            assertTrue("n=$n: esperan adentro", espera.all { dentro(it.posicion, modelo.perimetro) })
            val sim = SimulacionTirada(
                dados, GeneradorLanzamiento.impulsosTorre(dados, modelo, Random(semilla), alturaEntrada = modelo.alturaCaida + ENTRADA_SOBRE_BOCA), emptyList(), m, semilla,
                motor = MotorFisicoPropio(semilla = semilla), escenario = modelo.escenarioFisico()
            )
            while (!sim.terminada) {
                sim.paso()
                sim.estados().filter { it.posicion.z > modelo.zonaTorre[3] }.forEach {
                    assertTrue("proporción=$proporcion n=$n: ${it.posicion}", dentro(it.posicion, modelo.perimetro))
                }
            }
        }
    }

    private fun dentro(p: Vec3, borde: List<Vec3>) = borde.indices.all { k ->
        val a = borde[k]
        val lado = borde[(k + 1) % borde.size] - a
        lado.x * (p.z - a.z) - lado.z * (p.x - a.x) >= 0f
    }

    @Test fun el_modo_predeterminado_tambien_funciona_en_la_torre() {
        val random = Random(4)
        val dados = pool { TipoDado.entries.forEach { agregar(it) } }
        val m = mesa(dados.size)
        for (id in ModelosTorre.ids) {
            val modelo = ModelosTorre.construir(id, m)
            val deseados = dados.associate { it.id to it.tipo.valoresCaras.random(random) }
            val sim = SimulacionTirada(dados, GeneradorLanzamiento.impulsosTorre(dados, modelo, Random(1), alturaEntrada = modelo.alturaCaida + ENTRADA_SOBRE_BOCA), emptyList(), m, 1, escenario = modelo.escenarioFisico())
            val sesion = SesionResultadoPredeterminado(dados, PreSimulador.grabar(sim), deseados, random)
            while (!sesion.terminada) sesion.avanzar(1f / 60f)
            sesion.estadoFinal().forEach { assertEquals(deseados[it.dado.id], LectorCara.leer(it.dado.tipo, it.orientacion, it.apoyo).valor) }
        }
    }
}

/**
 * Los dados se sueltan por encima del borde de la pantalla: en un teléfono típico eso queda unos
 * 14 cm sobre la boca de la torre. Se prueba con algo más para tener margen.
 */
private const val ENTRADA_SOBRE_BOCA = 18f
