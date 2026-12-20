package com.rolesencia.diceroller.tirada.torre

import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.fisica.Vec3
import com.rolesencia.diceroller.tirada.ConfigMesa
import com.rolesencia.diceroller.tirada.GeneradorLanzamiento
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.roundToInt

/**
 * Cuántos dados entran en cada lugar (la bandeja o una torre) **viéndose todos dentro** antes de lanzar (20/12,
 * decisión de Lucas: un dado que no se ve es un error, no algo lento).
 *
 * No es un número fijo: la profundidad de la bandeja sigue la proporción del área útil de la pantalla, así que un
 * teléfono de 320 dp (Realme, 0,848) tiene menos lugar que uno de 384 dp (A12 y A33, 1,097). Se calcula con la
 * misma grilla con la que esperan los dados ([GeneradorLanzamiento.disposicionInicial]): entran N si los N quedan
 * dentro de la bandeja a [MARGEN] cm de las paredes y, con torre, fuera de la salida. Comprobado en pantalla:
 *
 * | Proporción | Bandeja | Madera | Castillo | Cuero |
 * |---|---|---|---|---|
 * | 0,848 (Realme) | 72 | 36 | 28 | 36 |
 * | 1,097 (A12, A33) | 90 | 63 | 48 | 63 |
 *
 * El margen sale de comparar con la pantalla: con 0,5 cm el Realme da los 28 del castillo que Lucas contó (con
 * 0,7 cm daría 24, y entre 25 y 28 se ven todos). En el A12 el dado 48 queda a 0,6 cm del muro del frente: se ve
 * entero, pegado a la esquina; el 49 lo pisa.
 */
object CapacidadLugar {
    /** Lo que el centro de cada dado tiene que quedar adentro de la pared, medido en ocho direcciones. */
    const val MARGEN = 0.5f

    private val calculadas = HashMap<String, Int>()

    /** La mesa física para [cantidad] dados en ese lugar (la misma que usa la tirada). */
    fun mesa(cantidad: Int, torre: String?, proporcion: Float): ConfigMesa {
        val base = ConfigMesa.para(cantidad, proporcion)
        return if (torre == null) base else base.copy(profundidad = maxOf(base.profundidad, ModelosTorre.PROFUNDIDAD_MINIMA))
    }

    /** El máximo de dados en ese lugar para esa proporción, nunca más que [tope]. */
    fun maximo(torre: String?, proporcion: Float, tope: Int): Int {
        val clave = "$torre:${(proporcion * 100f).roundToInt()}:$tope"
        return synchronized(calculadas) { calculadas[clave] } ?: calcular(torre, proporcion, tope).also {
            synchronized(calculadas) { calculadas[clave] = it }
        }
    }

    /** La primera cantidad que no entra, menos uno (la mesa cambia de tamaño con 10 y 20 dados: no es monótona). */
    private fun calcular(torre: String?, proporcion: Float, tope: Int): Int {
        for (n in 1..tope) if (!entran(n, torre, proporcion)) return (n - 1).coerceAtLeast(1)
        return tope
    }

    fun entran(n: Int, torre: String?, proporcion: Float, margen: Float = MARGEN): Boolean {
        val dados = List(n) { DadoEnMesa(it, TipoDado.D6) }
        val m = mesa(n, torre, proporcion)
        if (torre == null) return GeneradorLanzamiento.disposicionInicial(dados, m).all {
            abs(it.posicion.x) < m.ancho / 2f - margen && abs(it.posicion.z) < m.profundidad / 2f - margen
        }
        val modelo = ModelosTorre.construir(torre, m)
        val salida = modelo.zonaTorre[3]
        // Ocho direcciones: el muro del castillo es un aro y un dado de la punta puede pisarlo en diagonal.
        val lados = (0 until 8).map { k -> (k * Math.PI / 4).let { a -> Vec3((margen * cos(a)).toFloat(), 0f, (margen * sin(a)).toFloat()) } }
        return GeneradorLanzamiento.disposicionInicial(dados, m, modelo.zonaBandeja).all { d ->
            d.posicion.z - margen > salida && lados.all { dentroDeBandeja(d.posicion + it, modelo, m) }
        }
    }

    /** Dentro de la bandeja de la torre, sin pisar sus paredes (el muro del castillo es un aro). */
    fun dentroDeBandeja(p: Vec3, modelo: ModeloTorre, m: ConfigMesa): Boolean {
        if (modelo.perimetro.isNotEmpty()) {
            val borde = modelo.perimetro
            return borde.indices.all { k ->
                val a = borde[k]
                val lado = borde[(k + 1) % borde.size] - a
                lado.x * (p.z - a.z) - lado.z * (p.x - a.x) >= -0.05f
            }
        }
        val pared = if (modelo.id == "cuero") 0.7f else 0.6f
        return abs(p.x) < m.ancho / 2f - pared + 0.05f && p.z < m.profundidad / 2f - pared + 0.05f
    }
}
