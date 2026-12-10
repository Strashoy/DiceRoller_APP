package com.rolesencia.diceroller.domain.reglas.sistemas

import com.rolesencia.diceroller.domain.texto.Clave
import com.rolesencia.diceroller.domain.texto.Texto
import com.rolesencia.diceroller.domain.dados.ResultadoDado
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.reglas.CampoParametro
import com.rolesencia.diceroller.domain.reglas.Conservar
import com.rolesencia.diceroller.domain.reglas.NivelResultado
import com.rolesencia.diceroller.domain.reglas.ParametrosTirada
import com.rolesencia.diceroller.domain.reglas.SistemaReglas
import kotlin.math.abs
import com.rolesencia.diceroller.domain.reglas.Veredicto
import com.rolesencia.diceroller.domain.reglas.pool

// Sistemas donde se SUMAN los dados (más un modificador) y el total se compara con algo.

internal fun conSigno(n: Int) = if (n >= 0) "+$n" else "$n"

/** El modificador como paso de una cuenta, con espacios: "15 + 3 = 18", "15 − 2 = 13". */
internal fun operacion(n: Int) = if (n >= 0) "+ $n" else "− ${-n}"

/**
 * La cuenta del detalle sin el "+ 0" que no aporta (feedback de un tester, 02/12): "1 + 1 = 2",
 * "13 + 3 = 16". Con un solo número y sin modificador queda sólo ese número ("17", no "17 = 17").
 */
internal fun cuenta(base: String, modificador: Int, total: Int, partes: Int): String = when {
    modificador != 0 -> "$base ${operacion(modificador)} = $total"
    partes == 1 -> base
    else -> "$base = $total"
}

/** "17 + 2" o "17" si el modificador es 0. */
internal fun conModificador(base: String, modificador: Int) = if (modificador == 0) base else "$base ${operacion(modificador)}"

/** Elige el dado que se conserva según ventaja/desventaja. */
private fun List<ResultadoDado>.conservar(modo: Conservar): ResultadoDado? = when (modo) {
    Conservar.MAYOR -> maxByOrNull { it.valor }
    Conservar.MENOR -> minByOrNull { it.valor }
    Conservar.TODOS -> firstOrNull()
}

/** Suma todo y listo. El clásico "3d6+2". */
object SumaLibre : SistemaReglas {
    override val id = "suma"
    override val nombre = Texto.de(Clave.SISTEMA_SUMA)
    override val descripcion = Texto.de(Clave.SUMA_REGLAS)
    override val usaModificador = true

    /** Un dado de cada tipo (Lucas, 03/12): con "Un color por tipo" la mesa arranca con todos los colores. */
    override fun tiradaSugerida() = pool {
        listOf(TipoDado.D4, TipoDado.D6, TipoDado.D8, TipoDado.D10, TipoDado.D12, TipoDado.D20).forEach { agregar(it) }
    }

    override fun evaluar(resultados: List<ResultadoDado>, parametros: ParametrosTirada): Veredicto {
        val suma = resultados.sumOf { it.valor } + parametros.modificador
        return Veredicto(
            nivel = NivelResultado.NEUTRO,
            titulo = Texto.Literal("$suma"),
            detalle = Texto.Literal(resultados.joinToString(" + ") { it.valor.toString() } +
                if (parametros.modificador != 0) " (${conSigno(parametros.modificador)})" else ""),
            total = suma,
            dadosDestacados = resultados.map { it.dado.id }.toSet()
        )
    }
}

/**
 * D&D 5e / Pathfinder / d20 System: 1d20 + modificador contra una Clase de Dificultad.
 * Con 2d20 se aplica ventaja (MAYOR) o desventaja (MENOR). 20 natural = crítico, 1 natural = pifia.
 */
object D20ContraCd : SistemaReglas {
    override val id = "d20"
    override val nombre = Texto.de(Clave.SISTEMA_D20)
    override val nombreCorto = Texto.de(Clave.SISTEMA_D20_CORTO)
    override val descripcion = Texto.de(Clave.D20_REGLAS)
    override val usaModificador = true
    override val campoObjetivo = CampoParametro(Texto.de(Clave.CAMPO_DIFICULTAD), 1..30, 15, etiquetaCorta = Texto.de(Clave.CAMPO_DIFICULTAD_CORTO), opcional = true)

    override fun tiradaSugerida() = pool { agregar(TipoDado.D20) }

    override fun evaluar(resultados: List<ResultadoDado>, parametros: ParametrosTirada): Veredicto {
        val elegido = resultados.filter { it.tipo == TipoDado.D20 }.conservar(parametros.conservar)
            ?: return Veredicto(NivelResultado.NEUTRO, Texto.de(Clave.FALTA_D20))
        val natural = elegido.valor
        val total = natural + parametros.modificador
        val cd = parametros.objetivo
        // Sin dificultad ni modificador el título ya es el número: el detalle iría repetido ("14" / "14").
        val detalle = if (cd == null && parametros.modificador == 0) ""
        else cuenta("$natural", parametros.modificador, total, 1) + (cd?.let { " vs $it" } ?: "")
        val nivel = when {
            natural == 20 -> NivelResultado.EXITO_CRITICO
            natural == 1 -> NivelResultado.FALLO_CRITICO
            cd == null -> NivelResultado.NEUTRO
            total >= cd -> NivelResultado.EXITO
            else -> NivelResultado.FALLO
        }
        val titulo = when (nivel) {
            NivelResultado.EXITO_CRITICO -> Texto.de(Clave.D20_NATURAL_20)
            NivelResultado.FALLO_CRITICO -> Texto.de(Clave.D20_NATURAL_1)
            NivelResultado.EXITO -> Texto.de(Clave.RESULTADO_EXITO)
            NivelResultado.FALLO -> Texto.de(Clave.RESULTADO_FALLO)
            else -> Texto.Literal("$total")
        }
        return Veredicto(nivel, titulo, Texto.Literal(detalle), total, setOf(elegido.dado.id))
    }
}

/**
 * Powered by the Apocalypse (Apocalypse World, Dungeon World, Masks…):
 * 2d6 + modificador. 6 o menos fallo, 7–9 éxito parcial (con coste), 10+ éxito completo.
 */
object PoweredByTheApocalypse : SistemaReglas {
    override val id = "pbta"
    override val nombre = Texto.de(Clave.SISTEMA_PBTA)
    override val nombreCorto = Texto.de(Clave.SISTEMA_PBTA_CORTO)
    override val descripcion = Texto.de(Clave.PBTA_REGLAS)
    override val usaModificador = true

    override fun tiradaSugerida() = pool { agregar(TipoDado.D6, 2) }

    override fun evaluar(resultados: List<ResultadoDado>, parametros: ParametrosTirada): Veredicto {
        val total = resultados.sumOf { it.valor } + parametros.modificador
        val (nivel, titulo) = when {
            total >= 10 -> NivelResultado.EXITO to Texto.de(Clave.PBTA_EXITO_COMPLETO)
            total >= 7 -> NivelResultado.EXITO_PARCIAL to Texto.de(Clave.RESULTADO_PARCIAL)
            else -> NivelResultado.FALLO to Texto.de(Clave.RESULTADO_FALLO)
        }
        return Veredicto(
            nivel, titulo,
            detalle = Texto.Literal(cuenta(resultados.joinToString(" + ") { "${it.valor}" }, parametros.modificador, total, resultados.size)),
            total = total,
            dadosDestacados = resultados.map { it.dado.id }.toSet()
        )
    }
}

/**
 * 1d20 contra nivel de dificultad × 3 (la mecánica de los juegos "compatibles con Cypher").
 * 1 = intrusión del DJ, 17–18 = daño extra, 19 = efecto menor, 20 = efecto mayor.
 *
 * **Nombre genérico (Lucas, 29/11):** "Cypher" es marca de Monte Cook Games y su licencia abierta es
 * un contrato que solo deja usar "Compatible with Cypher". El modo se nombra por su mecánica, como los
 * de dd-7. El id interno sigue siendo "cypher" para no romper la preferencia guardada.
 */
object CypherSystem : SistemaReglas {
    override val id = "cypher"
    override val nombre = Texto.de(Clave.SISTEMA_CYPHER)
    override val nombreCorto = Texto.de(Clave.SISTEMA_CYPHER_CORTO)
    override val descripcion = Texto.de(Clave.CYPHER_REGLAS)
    override val usaModificador = true
    override val campoObjetivo = CampoParametro(Texto.de(Clave.CAMPO_DIFICULTAD), 0..10, 4, etiquetaCorta = Texto.de(Clave.CAMPO_DIFICULTAD_CORTO))

    override fun tiradaSugerida() = pool { agregar(TipoDado.D20) }

    override fun evaluar(resultados: List<ResultadoDado>, parametros: ParametrosTirada): Veredicto {
        val d20 = resultados.firstOrNull { it.tipo == TipoDado.D20 }
            ?: return Veredicto(NivelResultado.NEUTRO, Texto.de(Clave.FALTA_D20))
        val natural = d20.valor
        val objetivo = (parametros.objetivo ?: 4) * 3
        val exito = natural + parametros.modificador >= objetivo
        val extra = when (natural) {
            20 -> Texto.de(Clave.CYPHER_EFECTO_MAYOR)
            19 -> Texto.de(Clave.CYPHER_EFECTO_MENOR)
            17, 18 -> Texto.de(Clave.CYPHER_DANIO, natural - 16)
            else -> null
        }
        val exitoConExtra = Texto.unido(listOfNotNull(Texto.de(Clave.RESULTADO_EXITO), extra))
        val (nivel, titulo) = when {
            natural == 1 -> NivelResultado.FALLO_CRITICO to Texto.de(Clave.CYPHER_INTRUSION)
            exito && natural >= 19 -> NivelResultado.EXITO_CRITICO to exitoConExtra
            exito -> NivelResultado.EXITO to exitoConExtra
            else -> NivelResultado.FALLO to Texto.de(Clave.RESULTADO_FALLO)
        }
        return Veredicto(nivel, titulo, Texto.Literal(conModificador("$natural", parametros.modificador) + " vs $objetivo"), natural, setOf(d20.dado.id))
    }
}

/**
 * Fate Core / Fate Condensed: 4dF + habilidad contra oposición. La diferencia son los "shifts".
 * <0 fallo, 0 empate, 1–2 éxito, 3+ éxito con estilo.
 */
object FateCore : SistemaReglas {
    override val id = "fate"
    override val nombre = Texto.de(Clave.SISTEMA_FATE)
    override val descripcion = Texto.de(Clave.FATE_REGLAS)
    override val usaModificador = true
    override val campoObjetivo = CampoParametro(Texto.de(Clave.CAMPO_OPOSICION), -2..8, 2, etiquetaCorta = Texto.de(Clave.CAMPO_OPOSICION_CORTO))

    /** La escalera de Fate, con sus nombres oficiales en cada idioma ("Grande" / "Great"). */
    private val escalera = mapOf(
        8 to Clave.FATE_8, 7 to Clave.FATE_7, 6 to Clave.FATE_6, 5 to Clave.FATE_5, 4 to Clave.FATE_4,
        3 to Clave.FATE_3, 2 to Clave.FATE_2, 1 to Clave.FATE_1, 0 to Clave.FATE_0, -1 to Clave.FATE_M1, -2 to Clave.FATE_M2
    )

    fun nombreEscalera(valor: Int): Texto = Texto.de(escalera.getValue(valor.coerceIn(-2, 8)))

    /** Fate solo tira dados Fudge. */
    override val tiposDeDado = listOf(TipoDado.FATE)

    override fun tiradaSugerida() = pool { agregar(TipoDado.FATE, 4) }

    override fun evaluar(resultados: List<ResultadoDado>, parametros: ParametrosTirada): Veredicto {
        val dados = resultados.filter { it.tipo == TipoDado.FATE }.sumOf { it.valor }
        val total = dados + parametros.modificador
        val oposicion = parametros.objetivo ?: 0
        val shifts = total - oposicion
        val (nivel, titulo) = when {
            shifts >= 3 -> NivelResultado.EXITO_CRITICO to Texto.de(Clave.FATE_EXITO_ESTILO)
            shifts >= 1 -> NivelResultado.EXITO to Texto.de(Clave.RESULTADO_EXITO)
            shifts == 0 -> NivelResultado.EXITO_PARCIAL to Texto.de(Clave.FATE_EMPATE)
            else -> NivelResultado.FALLO to Texto.de(Clave.RESULTADO_FALLO)
        }
        return Veredicto(
            nivel, titulo,
            // "+2 + 1 = Grande (+3) · +1 aumento": la escalera y los aumentos ("shifts" en inglés) se traducen.
            detalle = Texto.unido(
                listOf(
                    Texto.Literal(conModificador(conSigno(dados), parametros.modificador) + " = "),
                    nombreEscalera(total),
                    Texto.Literal(" ($total) · "),
                    Texto.Plural(Clave.FATE_AUMENTOS, abs(shifts), listOf(conSigno(shifts)))
                ),
                separador = ""
            ),
            total = total,
            dadosDestacados = resultados.filter { it.valor != 0 }.map { it.dado.id }.toSet()
        )
    }
}

/**
 * Daggerheart: dado de Esperanza (d12 normal) + dado de Miedo (d12 especial) + modificador vs dificultad.
 * El dado mayor colorea el resultado. Dobles = crítico (éxito automático).
 */
object Daggerheart : SistemaReglas {
    override val id = "daggerheart"
    override val nombre = Texto.de(Clave.SISTEMA_DAGGERHEART)
    override val nombreCorto = Texto.de(Clave.SISTEMA_DAGGERHEART_CORTO)
    override val descripcion = Texto.de(Clave.DH_REGLAS)
    override val nombreEspecial = Texto.de(Clave.ESPECIAL_MIEDO)
    override val usaModificador = true
    override val campoObjetivo = CampoParametro(Texto.de(Clave.CAMPO_DIFICULTAD), 5..30, 12, etiquetaCorta = Texto.de(Clave.CAMPO_DIFICULTAD_CORTO))

    override fun tiradaSugerida() = pool {
        agregar(TipoDado.D12)
        agregar(TipoDado.D12, rol = RolDado.ESPECIAL)
    }

    override fun evaluar(resultados: List<ResultadoDado>, parametros: ParametrosTirada): Veredicto {
        val esperanza = resultados.firstOrNull { it.tipo == TipoDado.D12 && !it.esEspecial }
        val miedo = resultados.firstOrNull { it.tipo == TipoDado.D12 && it.esEspecial }
        if (esperanza == null || miedo == null) return Veredicto(NivelResultado.NEUTRO, Texto.de(Clave.DH_FALTAN))
        val total = esperanza.valor + miedo.valor + parametros.modificador
        val exito = total >= (parametros.objetivo ?: 12)
        val conEsperanza = esperanza.valor > miedo.valor
        val (nivel, titulo) = when {
            esperanza.valor == miedo.valor -> NivelResultado.EXITO_CRITICO to Texto.de(Clave.RESULTADO_CRITICO)
            exito && conEsperanza -> NivelResultado.EXITO to Texto.de(Clave.DH_EXITO_ESPERANZA)
            exito -> NivelResultado.EXITO_PARCIAL to Texto.de(Clave.DH_EXITO_MIEDO)
            conEsperanza -> NivelResultado.FALLO to Texto.de(Clave.DH_FALLO_ESPERANZA)
            else -> NivelResultado.FALLO_CRITICO to Texto.de(Clave.DH_FALLO_MIEDO)
        }
        val destacados = when {
            esperanza.valor == miedo.valor -> setOf(esperanza.dado.id, miedo.dado.id)
            conEsperanza -> setOf(esperanza.dado.id)
            else -> setOf(miedo.dado.id)
        }
        return Veredicto(
            nivel, titulo, Texto.Literal(cuenta("${esperanza.valor} + ${miedo.valor}", parametros.modificador, total, 2)),
            total, destacados
        )
    }
}

/**
 * Ironsworn / Starforged: dado de acción (d6 + modificador, tope 10) contra dos d10 de desafío.
 * Superar ambos = golpe fuerte, uno = golpe débil, ninguno = fallo. d10 iguales = "coincidencia".
 * Dados ESPECIALES = Desafío (Lucas, 10/12): los d10 entran con ese rol para llevar su propia skin.
 * Las reglas siguen leyendo los dados por tipo (d6 y d10), así que el rol no cambia el resultado.
 */
object Ironsworn : SistemaReglas {
    override val id = "ironsworn"
    override val nombre = Texto.de(Clave.SISTEMA_IRONSWORN)
    override val nombreCorto = Texto.de(Clave.SISTEMA_IRONSWORN_CORTO)
    override val descripcion = Texto.de(Clave.IS_REGLAS)
    override val usaModificador = true
    override val nombreEspecial = Texto.de(Clave.ESPECIAL_DESAFIO)

    override fun tiradaSugerida() = pool {
        agregar(TipoDado.D6)
        agregar(TipoDado.D10, 2, RolDado.ESPECIAL)
    }

    override fun evaluar(resultados: List<ResultadoDado>, parametros: ParametrosTirada): Veredicto {
        val accion = resultados.firstOrNull { it.tipo == TipoDado.D6 }
        val desafio = resultados.filter { it.tipo == TipoDado.D10 }.take(2)
        if (accion == null || desafio.size < 2) return Veredicto(NivelResultado.NEUTRO, Texto.de(Clave.IS_NECESITA))
        val puntaje = (accion.valor + parametros.modificador).coerceAtMost(10)
        val superados = desafio.count { puntaje > it.valor }
        val coincidencia = desafio[0].valor == desafio[1].valor
        val (nivel, titulo) = when (superados) {
            2 -> (if (coincidencia) NivelResultado.EXITO_CRITICO else NivelResultado.EXITO) to Clave.IS_FUERTE
            1 -> NivelResultado.EXITO_PARCIAL to Clave.IS_DEBIL
            else -> (if (coincidencia) NivelResultado.FALLO_CRITICO else NivelResultado.FALLO) to Clave.IS_FALLO
        }
        return Veredicto(
            nivel, Texto.unido(listOfNotNull(Texto.de(titulo), if (coincidencia) Texto.de(Clave.IS_COINCIDENCIA) else null)),
            Texto.de(Clave.IS_DETALLE, puntaje, desafio[0].valor, desafio[1].valor),
            puntaje,
            setOf(accion.dado.id) + desafio.filter { puntaje > it.valor }.map { it.dado.id }
        )
    }
}
