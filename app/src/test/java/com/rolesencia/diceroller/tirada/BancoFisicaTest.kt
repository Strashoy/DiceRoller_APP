package com.rolesencia.diceroller.tirada

import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.reglas.pool
import org.junit.Assume.assumeTrue
import org.junit.Test
import com.rolesencia.diceroller.fisica.motor.EjeSeparador
import java.lang.management.ManagementFactory
import kotlin.random.Random

/**
 * Banco de la física (19/12): cuánto cuesta simular una tirada según la cantidad de dados.
 * No afirma nada; solo corre con la variable de entorno `BANCO_FISICA=1`:
 *
 *     BANCO_FISICA=1 ./gradlew testDebugUnitTest --tests '*BancoFisicaTest*' -i
 *
 * Mide en la JVM de la PC: sirve para comparar antes y después de un cambio, no como tiempo del teléfono.
 * Por cuadro de pantalla (60 Hz) la app corre 4 sub-pasos de 1/240 s: "ms/cuadro" = 4 sub-pasos.
 */
class BancoFisicaTest {
    private val hilos = ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean

    private fun asignado() = hilos.getThreadAllocatedBytes(Thread.currentThread().id)

    @Test fun costo_por_cantidad_de_dados() {
        assumeTrue(System.getenv("BANCO_FISICA") != null)
        // Calentar el JIT.
        repeat(3) { correr(20, TipoDado.D10, 99L + it) }
        for (n in listOf(5, 20, 50, 100)) for (tipo in listOf(TipoDado.D10, null)) {
            var ns = 0L
            var bytes = 0L
            var pasos = 0
            var peorCuadro = 0L
            var segundos = 0f
            var huella = 0L
            repeat(5) { k ->
                val r = correr(n, tipo, 1000L * n + k)
                ns += r.ns; bytes += r.bytes; pasos += r.pasos; segundos += r.segundos
                peorCuadro = maxOf(peorCuadro, r.peorCuadroNs)
                huella = huella * 31 + r.huella
            }
            val porCuadro = ns / 1e6 / pasos * 4
            println(
                "BANCO n=$n ${tipo?.etiqueta ?: "mixto"}: ${"%.2f".format(porCuadro)} ms/cuadro medio, " +
                    "peor cuadro ${"%.1f".format(peorCuadro / 1e6)} ms, ${"%.0f".format(bytes / 1024.0 / (pasos / 4.0))} KB/cuadro, " +
                    "tirada ${"%.2f".format(segundos / 5)} s simulados, huella ${java.lang.Long.toHexString(huella)}"
            )
        }
    }

    /** Con `BANCO_FISICA`: 5 y 20 dados en cada torre (la física sola, sin dibujar). */
    @Test fun costo_en_las_torres() {
        assumeTrue(System.getenv("BANCO_FISICA") != null)
        repeat(3) { correrTorre("madera", 5, 7L + it) }
        for (id in com.rolesencia.diceroller.tirada.torre.ModelosTorre.ids) for (n in listOf(5, 20)) {
            var ns = 0L; var pasos = 0; var segundos = 0f; var peor = 0L
            repeat(5) { k -> val r = correrTorre(id, n, 500L * n + k); ns += r.ns; pasos += r.pasos; segundos += r.segundos; peor = maxOf(peor, r.peorCuadroNs) }
            println("BANCO torre=$id n=$n: ${"%.2f".format(ns / 1e6 / pasos * 4)} ms por 1/60 s de tirada, peor ${"%.1f".format(peor / 1e6)} ms, " +
                "${"%.2f".format(ns / 1e6 / (segundos * 1000f))} ms de cálculo por ms de tirada, tirada ${"%.2f".format(segundos / 5)} s")
        }
    }

    private fun correrTorre(id: String, n: Int, semilla: Long): Resultado {
        val mesa = ConfigMesa.para(n, 1.6f)
        val torre = com.rolesencia.diceroller.tirada.torre.ModelosTorre.construir(id, mesa)
        val dados = pool { repeat(n) { i -> agregar(TipoDado.entries[i % 6]) } }
        val imp = GeneradorLanzamiento.impulsosTorre(dados, torre, Random(semilla), torre.alturaCaida)
        val sim = SimulacionTirada(dados, imp, emptyList(), mesa, semilla, escenario = torre.escenarioFisico())
        val t0 = System.nanoTime(); var peor = 0L
        while (!sim.terminada) { val c0 = System.nanoTime(); repeat(4) { if (!sim.terminada) sim.paso() }; peor = maxOf(peor, System.nanoTime() - c0) }
        return Resultado(System.nanoTime() - t0, 0L, sim.pasos, peor, sim.tiempo, 0L)
    }

    /** [huella]: resumen exacto de dónde y cómo quedó cada dado; si cambia, cambió la física, no solo la velocidad. */
    /** Con `BANCO_FISICA=perfil`: muestrea la pila cada 0,5 ms con 100 d10 y cuenta en qué función del motor se está. */
    @Test fun donde_se_va_el_tiempo_con_100() {
        assumeTrue(System.getenv("BANCO_FISICA") == "perfil")
        repeat(2) { correr(50, TipoDado.D10, 7L + it) }
        val hilo = Thread.currentThread()
        val cuenta = HashMap<String, Int>()
        var total = 0
        val seguir = java.util.concurrent.atomic.AtomicBoolean(true)
        val muestreo = Thread {
            while (seguir.get()) {
                val pila = hilo.stackTrace
                val propio = pila.firstOrNull { it.className.startsWith("com.rolesencia") }
                val clave = pila.take(12).filter { it.className.startsWith("com.rolesencia") && !it.className.contains("EjeSeparador") && it.methodName != "penetracion" && !it.methodName.startsWith("access") }.take(2)
                    .joinToString(" ← ") { it.className.substringAfterLast('.') + "." + it.methodName }
                if (propio != null) { cuenta.merge(clave, 1, Int::plus); total++ }
                Thread.sleep(0, 500_000)
            }
        }.apply { isDaemon = true; start() }
        repeat(3) { correr(100, TipoDado.D10, 2000L + it) }
        seguir.set(false)
        muestreo.join()
        cuenta.entries.sortedByDescending { it.value }.take(15).forEach {
            println("PERFIL ${"%5.1f".format(100.0 * it.value / total)} %  ${it.key}")
        }
    }

    /** La pista del eje separador nunca cambia una respuesta: con 100 dados, cada "separados" se confirma con la prueba completa. */
    @Test fun la_pista_del_eje_separador_no_cambia_nada() {
        EjeSeparador.verificarPistas = true
        try {
            for (tipo in listOf(TipoDado.D10, null)) correr(100, tipo, 31L)
            correr(30, TipoDado.D6, 32L)
        } finally {
            EjeSeparador.verificarPistas = false
        }
    }

    private class Resultado(val ns: Long, val bytes: Long, val pasos: Int, val peorCuadroNs: Long, val segundos: Float, val huella: Long)

    private fun correr(n: Int, tipo: TipoDado?, semilla: Long): Resultado {
        val mesa = ConfigMesa.para(n, 1.6f)
        val dados = pool { repeat(n) { i -> agregar(tipo ?: TipoDado.entries[i % 6]) } }
        val sim = SimulacionTirada(dados, GeneradorLanzamiento.impulsos(dados, mesa, null, Random(semilla)), emptyList(), mesa, semilla)
        val b0 = asignado()
        val t0 = System.nanoTime()
        var peor = 0L
        while (!sim.terminada) {
            val c0 = System.nanoTime()
            repeat(4) { if (!sim.terminada) sim.paso() }
            peor = maxOf(peor, System.nanoTime() - c0)
        }
        val ns = System.nanoTime() - t0
        var huella = sim.pasos.toLong()
        for (e in sim.estados()) for (f in floatArrayOf(e.posicion.x, e.posicion.y, e.posicion.z, e.orientacion.x, e.orientacion.y, e.orientacion.z, e.orientacion.w))
            huella = huella * 31 + f.toRawBits()
        return Resultado(ns, asignado() - b0, sim.pasos, peor, sim.tiempo, huella)
    }
}
