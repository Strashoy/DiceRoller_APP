package com.rolesencia.diceroller.tirada

import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.reglas.pool
import com.rolesencia.diceroller.fisica.EstadoCuerpo
import com.rolesencia.diceroller.fisica.Poliedros
import com.rolesencia.diceroller.fisica.Vec3
import com.rolesencia.diceroller.fisica.motor.MotorFisicoPropio
import com.rolesencia.diceroller.tirada.torre.ModeloTorre
import com.rolesencia.diceroller.tirada.torre.ModelosTorre
import com.rolesencia.diceroller.tirada.torre.Reparto
import com.rolesencia.diceroller.tirada.torre.RepartoBandeja
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Reparto de los dados en la bandeja de las torres (20/12): cuántos quedan en la boca, cuántos encima de otros y
 * si alguno queda fuera de la bandeja. El banco solo corre con `BANCO_REPARTO=1`:
 *
 *     BANCO_REPARTO=1 ./gradlew testDebugUnitTest --tests '*RepartoBandejaTest*' -i
 */
class RepartoBandejaTest {
    /** Proporción del área útil: Realme (320 dp) ≈ 0,87; Galaxy A33 y A12 (384 dp) ≈ 1,10. */
    private val PROPORCION = System.getenv("BANCO_PROPORCION")?.toFloat() ?: 0.87f

    class Medida(val boca: Float, val apilados: Float, val afuera: Int, val adentro: Int, val frente: Float, val costados: Float, val vecinos: Float, val anchoX: Float,
                 val lejos: Float, val segundos: Float, val forzados: Int)

    private fun mesa(n: Int, proporcion: Float) = ConfigMesa.para(n, proporcion)
        .let { it.copy(profundidad = maxOf(it.profundidad, ModelosTorre.PROFUNDIDAD_MINIMA)) }

    private fun bajo(e: EstadoCuerpo) = e.posicion.y + Poliedros.de(e.dado.tipo).vertices.minOf { e.orientacion.rotar(it).y }

    /** Dentro de la bandeja (sin pisar las paredes). */
    private fun dentroDeBandeja(p: Vec3, modelo: ModeloTorre, m: ConfigMesa): Boolean {
        if (modelo.perimetro.isNotEmpty()) return dentro(p, modelo.perimetro)
        val pared = if (modelo.id == "cuero") 0.7f else 0.6f
        return abs(p.x) < m.ancho / 2f - pared + 0.05f && p.z < m.profundidad / 2f - pared + 0.05f
    }

    private fun dentro(p: Vec3, borde: List<Vec3>) = borde.indices.all { k ->
        val a = borde[k]
        val lado = borde[(k + 1) % borde.size] - a
        lado.x * (p.z - a.z) - lado.z * (p.x - a.x) >= -0.05f
    }

    fun medir(id: String, n: Int, reparto: Reparto, semillas: Int = 6, proporcion: Float = PROPORCION): Medida {
        var boca = 0; var apilados = 0; var afuera = 0; var adentro = 0; var frente = 0; var costados = 0; var vecinos = 0; var ancho = 0f; var lejos = 0f
        var segundos = 0f; var forzados = 0
        repeat(semillas) { k ->
            val semilla = 7000L + n * 31 + k
            val dados = pool { repeat(n) { i -> agregar(TipoDado.entries[(i + k) % TipoDado.entries.size]) } }
            val m = mesa(n, proporcion)
            val modelo = ModelosTorre.construir(id, m)
            val escenario = modelo.escenarioFisico(reparto)
            val sim = SimulacionTirada(
                dados, GeneradorLanzamiento.impulsosTorre(dados, modelo, Random(semilla), alturaEntrada = modelo.alturaCaida + 18f),
                emptyList(), m, semilla, motor = MotorFisicoPropio(semilla = semilla), escenario = escenario
            )
            while (!sim.terminada) {
                sim.paso()
                sim.estados().forEach { if (!escenario.dentroDeTorre(it.posicion) && !dentroDeBandeja(it.posicion, modelo, m)) afuera++ }
            }
            val zLengua = modelo.zonaBoca[3] - 3f
            val fuera = sim.estados().filter { !escenario.dentroDeTorre(it.posicion) }
            adentro += n - fuera.size
            boca += fuera.count { it.posicion.z < zLengua + 2.5f && abs(it.posicion.x) < 5.6f }
            apilados += fuera.count { it.posicion.z > zLengua && bajo(it) > 0.4f }
            val zFrente = if (modelo.perimetro.isNotEmpty()) modelo.perimetro.maxOf { it.z } else m.profundidad / 2f
            frente += fuera.count { it.posicion.z > zFrente - 3f }
            // Contra las paredes de los costados (en el castillo, contra el muro fuera del frente).
            val xMax = if (modelo.perimetro.isNotEmpty()) modelo.perimetro.maxOf { it.x } else m.ancho / 2f
            costados += fuera.count { abs(it.posicion.x) > xMax - 3f }
            // Amontonamiento: cuántos dados hay a menos de 2,5 cm (centro a centro) de cada dado, en el plano.
            vecinos += fuera.sumOf { a -> fuera.count { b -> b !== a && (a.posicion.x - b.posicion.x).let { it * it } + (a.posicion.z - b.posicion.z).let { it * it } < 6.25f } }
            val xs = fuera.map { it.posicion.x }
            val media = xs.average().toFloat()
            ancho += sqrt(xs.map { (it - media) * (it - media) }.average().toFloat())
            lejos += fuera.map { it.posicion.z - zLengua }.average().toFloat()
            segundos += sim.tiempo; forzados += sim.forzados
        }
        val total = (n * semillas).toFloat()
        return Medida(boca / total, apilados / total, afuera, adentro, frente / total, costados / total, vecinos / total, ancho / semillas, lejos / semillas, segundos / semillas, forzados)
    }

    private fun linea(id: String, n: Int, r: Reparto, m: Medida) =
        "REPARTO $id n=$n incl=${r.inclinacionGrados} abanico=${r.abanico}: boca ${pct(m.boca)} apilados ${pct(m.apilados)} " +
            "frente ${pct(m.frente)} costados ${pct(m.costados)} vecinos ${"%.2f".format(m.vecinos)} anchoX ${"%.1f".format(m.anchoX)} lejos ${"%.1f".format(m.lejos)} afuera ${m.afuera} adentro ${m.adentro} " +
            "tirada ${"%.2f".format(m.segundos)} s forzados ${m.forzados}"

    private fun pct(f: Float) = "%3.0f%%".format(f * 100f)

    @Test fun banco_sin_reparto() {
        assumeTrue(System.getenv("BANCO_REPARTO") != null)
        for (id in ModelosTorre.ids) for (n in listOf(3, 6, 9, 12, 15, 20, 25, 30, 36))
            println(linea(id, n, Reparto.NINGUNO, medir(id, n, Reparto.NINGUNO)))
    }

    /** La regla de la app ([RepartoBandeja]) contra nada, de 3 a 36 dados. */
    @Test fun banco_regla() {
        assumeTrue(System.getenv("BANCO_REPARTO") != null)
        for (id in ModelosTorre.ids) for (n in listOf(3, 6, 9, 12, 15, 20, 25, 30, 36)) {
            val r = RepartoBandeja.para(id, n)
            println(linea(id, n, r, medir(id, n, r)))
        }
    }

    @Test fun banco_opciones() {
        assumeTrue(System.getenv("BANCO_REPARTO") != null)
        val opciones = (System.getenv("BANCO_OPCIONES") ?: "0:0,0:40,0:80,0:120,6:0,10:0,14:0,6:60,10:60")
            .split(",").map { it.split(":").let { (a, b) -> Reparto(a.toFloat(), b.toFloat()) } }
        val cantidades = (System.getenv("BANCO_N") ?: "12,20,30").split(",").map { it.toInt() }
        val torres = System.getenv("BANCO_TORRES")?.split(",") ?: ModelosTorre.ids
        for (id in torres) for (n in cantidades) for (r in opciones) println(linea(id, n, r, medir(id, n, r)))
    }

    /**
     * Capacidad visible antes de lanzar: la mayor cantidad con la que todos los dados que esperan quedan dentro de la
     * bandeja, a [margen] cm de la pared como mínimo (un dado mide unos 2 cm). Depende de la proporción del área útil.
     */
    fun capacidad(id: String?, proporcion: Float, margen: Float = 0.9f, tope: Int = 120): Int {
        for (n in 1..tope) {
            val dados = pool { repeat(n) { agregar(TipoDado.D6) } }
            val m = if (id == null) ConfigMesa.para(n, proporcion) else mesa(n, proporcion)
            val ok = if (id == null) {
                GeneradorLanzamiento.disposicionInicial(dados, m).all {
                    abs(it.posicion.x) < m.ancho / 2f - margen && abs(it.posicion.z) < m.profundidad / 2f - margen
                }
            } else {
                val modelo = ModelosTorre.construir(id, m)
                val zSalida = modelo.zonaTorre[3]
                GeneradorLanzamiento.disposicionInicial(dados, m, modelo.zonaBandeja).all { d ->
                    val p = d.posicion
                    val dentroConMargen = listOf(Vec3(margen, 0f, 0f), Vec3(-margen, 0f, 0f), Vec3(0f, 0f, margen), Vec3(0f, 0f, -margen))
                        .all { dentroDeBandeja(p + it, modelo, m) }
                    dentroConMargen && p.z - margen > zSalida
                }
            }
            if (!ok) return n - 1
        }
        return tope
    }

    @Test fun banco_capacidad() {
        assumeTrue(System.getenv("BANCO_REPARTO") != null)
        for (p in listOf(0.8f, 0.85f, 0.9f, 0.94f, 1.0f, 1.05f, 1.1f, 1.14f, 1.2f, 1.3f))
            println("CAPACIDAD proporcion=$p " + (ModelosTorre.ids + listOf<String?>(null)).joinToString(" ") { "${it ?: "bandeja"}=${capacidad(it, p)}" })
    }

    /** Con el reparto de la app ningún dado queda fuera de la bandeja ni dentro de la torre. */
    @Test fun con_el_reparto_ningun_dado_sale_de_la_bandeja() {
        for (id in ModelosTorre.ids) for (n in listOf(10, 20, 30)) {
            val m = medir(id, n, RepartoBandeja.para(id, n), semillas = 3)
            assertEquals("$id n=$n fuera de la bandeja", 0, m.afuera)
            assertEquals("$id n=$n dentro de la torre", 0, m.adentro)
        }
    }
}
