package com.rolesencia.diceroller.domain.historial

import com.rolesencia.diceroller.domain.reglas.SistemaReglas
import com.rolesencia.diceroller.domain.reglas.MesaInicial
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.domain.dados.ResultadoDado
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.discord.EnvioDiscord
import com.rolesencia.diceroller.domain.reglas.Conservar
import com.rolesencia.diceroller.domain.reglas.NivelResultado
import com.rolesencia.diceroller.domain.reglas.ParametrosTirada
import com.rolesencia.diceroller.domain.texto.Texto

/**
 * Lo que las apps de dados pagas resuelven igual (Dice by PCalc, D&D Beyond, Roll20, Dice Roller
 * PRO+): la tirada se describe en notación estándar, queda en un historial que se puede repetir y
 * las tiradas frecuentes se guardan con nombre. Todo esto es Kotlin puro y se testea sin Android.
 */

/** Una tirada ya resuelta, tal como se muestra en el historial. */
data class EntradaHistorial(
    /** Momento de la tirada (System.currentTimeMillis). */
    val instante: Long,
    /** El nombre del sistema no se guarda: sale del catálogo, en el idioma de ese momento. */
    val sistemaId: String,
    /** "1d20 + 2d8 + 5" */
    val notacion: String,
    /** Valores obtenidos, en orden: "18 · 6 · 5". */
    val valores: String,
    val nivel: NivelResultado,
    /** Sin traducir: se convierte al idioma de la app recién al mostrarlo (ver `CodecTexto`). */
    val titulo: Texto,
    val detalle: Texto,
    /** Lo necesario para repetirla: el pool (codificado como en las preferencias) y los parámetros. */
    val pool: List<DadoEnMesa>,
    val parametros: ParametrosTirada,
    /** Si se publicó en Discord, cómo terminó; null = no se publicó o todavía está saliendo. */
    val discord: EnvioDiscord? = null
)

/** Tirada frecuente guardada con nombre ("Espada larga", "Bola de fuego"…). */
data class TiradaGuardada(
    val nombre: String,
    val sistemaId: String,
    val pool: List<DadoEnMesa>,
    val parametros: ParametrosTirada
)

object Notacion {

    /**
     * Notación de dados estándar: agrupa por tipo, de los más grandes a los más chicos (como se
     * escribe en rol), y suma el modificador. Los dados especiales (Hambre, Miedo, Estrés…) se
     * cuentan aparte. Ej.: [d8, d20, d8] con +5 → "1d20 + 2d8 + 5".
     */
    fun de(pool: List<DadoEnMesa>, modificador: Int = 0, especial: String = "especial", sinDados: String = "Sin dados"): String {
        if (pool.isEmpty()) return if (modificador != 0) conSigno(modificador) else sinDados
        val partes = pool
            .groupBy { it.tipo to it.rol }
            .entries
            .sortedBy { -orden(it.key.first) * 10 + it.key.second.ordinal }
            .map { (clave, dados) ->
                val (tipo, rol) = clave
                "${dados.size}${tipo.etiqueta}" + if (rol == RolDado.ESPECIAL) " $especial" else ""
            }
        val base = partes.joinToString(" + ")
        return when {
            modificador > 0 -> "$base + $modificador"
            modificador < 0 -> "$base − ${-modificador}"
            else -> base
        }
    }

    /** "18 · 6 · 5"; el dF se escribe con signo y el Legendario con su número de cara. */
    fun valores(resultados: List<ResultadoDado>): String = resultados.joinToString(" · ") { r ->
        when (r.tipo) {
            TipoDado.FATE -> when { r.valor > 0 -> "+"; r.valor < 0 -> "−"; else -> "0" }
            TipoDado.D100_DECENAS -> if (r.valor == 0) "00" else "${r.valor}"
            else -> "${r.valor}"
        }
    }

    // El orden "natural" de los dados en rol: d20 antes que d8, el percentil y el Fate al final.
    private fun orden(tipo: TipoDado): Int = when (tipo) {
        TipoDado.D20 -> 20
        TipoDado.D12 -> 12
        TipoDado.LEGENDARIO -> 11
        TipoDado.D10 -> 10
        TipoDado.D8 -> 8
        TipoDado.D6 -> 6
        TipoDado.D4 -> 4
        TipoDado.D100_DECENAS -> 2
        TipoDado.FATE -> 1
    }

    private fun conSigno(n: Int) = if (n >= 0) "+$n" else "−${-n}"
}

/**
 * Ventaja y desventaja "de un toque", como el botón de tirada de D&D Beyond: en el sistema d20
 * basta un d20 en la mesa; al pedir ventaja o desventaja se agrega el segundo, y al volver a una
 * tirada normal se quita. En los demás sistemas el pool no se toca.
 */
object Ventaja {
    const val SISTEMA_D20 = "d20"

    fun ajustarPool(
        sistemaId: String,
        pool: List<DadoEnMesa>,
        conservar: Conservar,
        skin: SkinDado
    ): List<DadoEnMesa> {
        if (sistemaId != SISTEMA_D20) return pool
        val d20 = pool.filter { it.tipo == TipoDado.D20 }
        return when {
            conservar != Conservar.TODOS && d20.size == 1 -> {
                val id = (pool.maxOfOrNull { it.id } ?: -1) + 1
                // El segundo d20 copia la skin del primero: se ve como "el mismo dado, dos veces".
                pool + DadoEnMesa(id, TipoDado.D20, RolDado.NORMAL, d20.first().skin)
            }
            conservar == Conservar.TODOS && d20.size == 2 -> pool - d20.last()
            d20.isEmpty() && conservar != Conservar.TODOS -> {
                val id = (pool.maxOfOrNull { it.id } ?: -1) + 1
                pool + DadoEnMesa(id, TipoDado.D20, RolDado.NORMAL, skin) + DadoEnMesa(id + 1, TipoDado.D20, RolDado.NORMAL, skin)
            }
            else -> pool
        }
    }
}

/**
 * Atajos de la franja del pulgar: además de las tiradas guardadas, las últimas tiradas **distintas**
 * de la que está armada en la mesa. Después de tirar el daño, el atajo que aparece es el ataque (y al
 * revés): se alternan con un toque, sin guardar nada.
 */
object Atajos {
    const val MAX_RECIENTES = 2

    /** Dos tiradas son "la misma" si coinciden el sistema, los dados y los parámetros. */
    internal fun clave(sistemaId: String, pool: List<DadoEnMesa>, parametros: ParametrosTirada): String =
        sistemaId + "|" + pool.map { "${it.tipo.name}${it.rol.ordinal}" }.sorted().joinToString(",") + "|" + parametros

    /**
     * 11/12: ya no se muestra en la mesa (Lucas sacó los atajos ↻). Queda, con sus tests, para la idea
     * pendiente de alternar entre dos tiradas de forma más clara.
     */
    fun recientes(
        historial: List<EntradaHistorial>,
        guardadas: List<TiradaGuardada>,
        sistemaActual: String,
        poolActual: List<DadoEnMesa>,
        parametrosActuales: ParametrosTirada,
        maximo: Int = MAX_RECIENTES
    ): List<EntradaHistorial> {
        // No se repite lo que ya está a un toque: la mesa actual (LANZAR) y las guardadas (su atajo).
        val vistas = HashSet<String>()
        vistas += clave(sistemaActual, poolActual, parametrosActuales)
        guardadas.forEach { vistas += clave(it.sistemaId, it.pool, it.parametros) }
        return historial.asSequence()
            .filter { it.pool.isNotEmpty() && vistas.add(clave(it.sistemaId, it.pool, it.parametros)) }
            .take(maximo)
            .toList()
    }
}

/**
 * Pista "Repetiste esta tirada · Guardar" (03/12, decisión de Lucas: guardar no se descubría). Sale en
 * el momento en que guardar sirve (guía de Material para descubrir funciones), no al abrir la app:
 * la **tercera vez** que se lanza la misma mesa entre las últimas [VENTANA] tiradas, si es una mesa
 * armada por la persona (no la sugerida del sistema) y todavía no está guardada. Como mucho [VECES]
 * en total, como la pista de quitar dados.
 */
object PistaGuardar {
    const val VECES = 2
    const val REPETICIONES = 3
    const val VENTANA = 10

    fun mostrar(
        historial: List<EntradaHistorial>,
        guardadas: List<TiradaGuardada>,
        sistema: SistemaReglas,
        yaMostradas: Int
    ): Boolean {
        if (yaMostradas >= VECES) return false
        val ultima = historial.firstOrNull() ?: return false
        if (ultima.sistemaId != sistema.id || ultima.pool.isEmpty()) return false
        if (MesaInicial.estaLimpia(sistema, ultima.pool, ultima.parametros)) return false
        val clave = Atajos.clave(ultima.sistemaId, ultima.pool, ultima.parametros)
        if (guardadas.any { Atajos.clave(it.sistemaId, it.pool, it.parametros) == clave }) return false
        // "==" y no ">=": sale una sola vez por mesa, no en cada tirada siguiente.
        return historial.take(VENTANA).count { Atajos.clave(it.sistemaId, it.pool, it.parametros) == clave } == REPETICIONES
    }
}

/**
 * Nombre que se propone al guardar la mesa: la notación ("2d6 + 1d4"), para guardar con un toque en
 * el caso común. Si ya hay una guardada con ese nombre se le agrega " (2)", " (3)"…: guardar nunca
 * pisa otra sin querer.
 */
object NombreGuardada {
    const val MAX = 40

    fun sugerido(pool: List<DadoEnMesa>, notacion: String, existentes: List<TiradaGuardada>): String {
        if (pool.isEmpty()) return ""   // "Sin dados" no es un nombre
        val base = notacion.take(MAX)
        val usados = existentes.map { it.nombre.lowercase() }.toSet()
        if (base.lowercase() !in usados) return base
        var n = 2
        while (true) {
            val sufijo = " ($n)"
            val candidato = base.take(MAX - sufijo.length) + sufijo
            if (candidato.lowercase() !in usados) return candidato
            n++
        }
    }
}

/**
 * El chip "Historial": muestra cuántas tiradas hay y, hasta que la persona lo abre por primera vez,
 * se resalta para que descubra que ahí queda todo (en las pruebas nadie lo notó solo).
 */
object IndicioHistorial {
    fun resaltar(descubierto: Boolean, tiradas: Int): Boolean = !descubierto && tiradas > 0

    /** Número del contador; sin tiradas no se muestra. Con Pro pasa de 99: "99+" para que el chip no crezca. */
    fun contador(tiradas: Int): String? = when {
        tiradas <= 0 -> null
        tiradas > 99 -> "99+"
        else -> tiradas.toString()
    }
}

/** Límite del historial gratis: alcanza para una sesión larga. */
const val MAX_HISTORIAL = 50

/**
 * Historial Pro "sin límite" (F7, decisión de Lucas del 03/12). En la práctica, un techo técnico:
 * el historial vive en un solo texto de DataStore que se reescribe en cada tirada y se lee entero al
 * abrir la app. 1000 tiradas son ~250 KB: decenas de sesiones sin que se note al guardar ni al abrir.
 */
const val MAX_HISTORIAL_PRO = 1000

/** Cuántas tiradas guarda el historial según la compra. Al perder el Pro (reembolso) se recorta en la próxima tirada. */
fun limiteHistorial(pro: Boolean): Int = if (pro) MAX_HISTORIAL_PRO else MAX_HISTORIAL
