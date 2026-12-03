package com.rolesencia.diceroller.domain.reglas.sistemas

import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.domain.dados.ResultadoDado
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.reglas.CampoParametro
import com.rolesencia.diceroller.domain.reglas.Conservar
import com.rolesencia.diceroller.domain.reglas.NivelResultado
import com.rolesencia.diceroller.domain.reglas.ParametrosTirada
import com.rolesencia.diceroller.domain.reglas.SistemaReglas
import com.rolesencia.diceroller.domain.reglas.Veredicto
import com.rolesencia.diceroller.domain.reglas.pool
import com.rolesencia.diceroller.domain.texto.Clave
import com.rolesencia.diceroller.domain.texto.Texto

// Sistemas de "pool": se lanzan varios dados y se cuentan éxitos o se mira el más alto.

/**
 * Forged in the Dark (Blades in the Dark, Scum and Villainy…): se mira el d6 más alto.
 * 1–3 fallo, 4–5 éxito parcial, 6 éxito, dos o más 6 = crítico.
 * Con 0 dados en la acción: se lanzan 2 y se conserva el MENOR (sin crítico posible).
 */
object ForgedInTheDark : SistemaReglas {
    override val id = "fitd"
    // Primer sistema migrado a claves (tanda 1): sus textos viven en strings.xml, en ES y EN.
    override val nombre = Texto.de(Clave.SISTEMA_FITD)
    override val nombreCorto = Texto.de(Clave.SISTEMA_FITD_CORTO)
    override val descripcion = Texto.de(Clave.SISTEMA_FITD_REGLAS)

    override fun tiradaSugerida() = pool { agregar(TipoDado.D6, 2) }

    override fun evaluar(resultados: List<ResultadoDado>, parametros: ParametrosTirada): Veredicto {
        val d6 = resultados.filter { it.tipo == TipoDado.D6 }
        if (d6.isEmpty()) return Veredicto(NivelResultado.NEUTRO, Texto.de(Clave.FITD_FALTAN_D6))
        val sinDados = parametros.conservar == Conservar.MENOR
        val clave = if (sinDados) d6.minOf { it.valor } else d6.maxOf { it.valor }
        val seises = d6.count { it.valor == 6 }
        val (nivel, titulo) = when {
            !sinDados && seises >= 2 -> NivelResultado.EXITO_CRITICO to Clave.RESULTADO_CRITICO
            clave == 6 -> NivelResultado.EXITO to Clave.FITD_EXITO_TOTAL
            clave >= 4 -> NivelResultado.EXITO_PARCIAL to Clave.RESULTADO_PARCIAL
            else -> NivelResultado.FALLO to Clave.RESULTADO_FALLO
        }
        val destacados = if (nivel == NivelResultado.EXITO_CRITICO) d6.filter { it.valor == 6 }
        else listOfNotNull(d6.firstOrNull { it.valor == clave })
        return Veredicto(
            nivel, Texto.de(titulo), Texto.de(Clave.FITD_DADO_CLAVE, clave), clave, destacados.map { it.dado.id }.toSet()
        )
    }
}

/**
 * Conteo de éxitos genérico y configurable. Cubre el caso "sólo los 10 en d10 son éxitos"
 * y la familia Storyteller/Storytelling.
 *
 * @param umbral valor mínimo para que un dado sea éxito.
 * @param unosRestan cada 1 cancela un éxito (Mundo de Tinieblas clásico); 0 éxitos con algún 1 = pifia.
 * @param explotaCon los dados con este valor o más se relanzan y se suman (10-again).
 * @param dobleCon los dados con este valor o más cuentan 2 éxitos (Exalted).
 * @param excepcional con esta cantidad de éxitos o más es éxito excepcional.
 * [ParametrosTirada.objetivo] = éxitos necesarios.
 */
class ConteoExitos(
    override val id: String,
    override val nombre: Texto,
    override val nombreCorto: Texto = nombre,
    private val tipo: TipoDado = TipoDado.D10,
    private val umbral: Int,
    private val unosRestan: Boolean = false,
    private val explotaCon: Int? = null,
    private val dobleCon: Int? = null,
    private val excepcional: Int? = null,
    private val dadosIniciales: Int = 5
) : SistemaReglas {

    // Tanda 2: la explicación se arma con frases traducibles, en el mismo orden que antes.
    override val descripcion: Texto = Texto.unido(
        listOfNotNull(
            Texto.de(Clave.POOL_REGLAS_BASE, tipo.etiqueta, umbral),
            dobleCon?.let { Texto.de(Clave.POOL_REGLAS_DOBLE, it) },
            if (unosRestan) Texto.de(Clave.POOL_REGLAS_UNOS) else null,
            explotaCon?.let { Texto.de(Clave.POOL_REGLAS_EXPLOTA, it) },
            excepcional?.let { Texto.de(Clave.POOL_REGLAS_EXCEPCIONAL, it) }
        ),
        separador = " "
    )
    override val campoObjetivo = CampoParametro(Texto.de(Clave.CAMPO_EXITOS_NECESARIOS), 1..10, 1, etiquetaCorta = Texto.de(Clave.CAMPO_EXITOS_NECESARIOS_CORTO))

    override fun tiradaSugerida() = pool { agregar(tipo, dadosIniciales) }

    override fun evaluar(resultados: List<ResultadoDado>, parametros: ParametrosTirada): Veredicto {
        val dados = resultados.filter { it.tipo == tipo }
        val aciertos = dados.filter { it.valor >= umbral }
        val dobles = if (dobleCon == null) 0 else aciertos.count { it.valor >= dobleCon }
        val brutos = aciertos.size + dobles
        val unos = dados.count { it.valor == 1 }
        val exitos = if (unosRestan) (brutos - unos).coerceAtLeast(0) else brutos
        val necesarios = parametros.objetivo ?: 1
        val (nivel, titulo) = when {
            unosRestan && brutos == 0 && unos > 0 -> NivelResultado.FALLO_CRITICO to Clave.POOL_PIFIA
            excepcional != null && exitos >= excepcional -> NivelResultado.EXITO_CRITICO to Clave.POOL_EXITO_EXCEPCIONAL
            exitos >= necesarios -> NivelResultado.EXITO to Clave.RESULTADO_EXITO
            else -> NivelResultado.FALLO to Clave.RESULTADO_FALLO
        }
        return Veredicto(
            nivel, Texto.de(titulo), Texto.plural(Clave.POOL_EXITOS_DE, exitos, necesarios), exitos, aciertos.map { it.dado.id }.toSet()
        )
    }

    override fun dadosExplosivos(ultimaRonda: List<ResultadoDado>, siguienteId: Int): List<DadoEnMesa> {
        val limite = explotaCon ?: return emptyList()
        var id = siguienteId
        return ultimaRonda.filter { it.tipo == tipo && it.valor >= limite }.map { DadoEnMesa(id++, tipo, it.dado.rol) }
    }
}

/**
 * Shadowrun (5e/6e): pool de d6, 5 y 6 son "hits". Más de la mitad de unos = glitch;
 * glitch sin hits = glitch crítico. [ParametrosTirada.objetivo] = umbral de hits.
 */
class Shadowrun(private val reglaDelSeis: Boolean = false) : SistemaReglas {
    override val id = if (reglaDelSeis) "shadowrun_edge" else "shadowrun"
    override val nombre = Texto.de(if (reglaDelSeis) Clave.SISTEMA_POOL_6_EXPLOTA else Clave.SISTEMA_POOL_HITS)
    override val nombreCorto = Texto.de(if (reglaDelSeis) Clave.SISTEMA_POOL_6_EXPLOTA_CORTO else Clave.SISTEMA_POOL_HITS_CORTO)
    override val descripcion = Texto.unido(
        listOfNotNull(Texto.de(Clave.HITS_REGLAS), if (reglaDelSeis) Texto.de(Clave.HITS_REGLA_DEL_SEIS) else null), separador = " "
    )
    override val campoObjetivo = CampoParametro(Texto.de(Clave.CAMPO_UMBRAL), 1..10, 2, etiquetaCorta = Texto.de(Clave.CAMPO_UMBRAL_CORTO))

    override fun tiradaSugerida() = pool { agregar(TipoDado.D6, 8) }

    override fun evaluar(resultados: List<ResultadoDado>, parametros: ParametrosTirada): Veredicto {
        val d6 = resultados.filter { it.tipo == TipoDado.D6 }
        val hits = d6.filter { it.valor >= 5 }
        val glitch = d6.count { it.valor == 1 } * 2 > d6.size
        val umbral = parametros.objetivo ?: 1
        val logrado = hits.size >= umbral
        val (nivel, titulo) = when {
            glitch && hits.isEmpty() -> NivelResultado.FALLO_CRITICO to Clave.HITS_GLITCH_CRITICO
            logrado && glitch -> NivelResultado.EXITO_PARCIAL to Clave.HITS_EXITO_GLITCH
            logrado -> NivelResultado.EXITO to Clave.RESULTADO_EXITO
            glitch -> NivelResultado.FALLO to Clave.HITS_FALLO_GLITCH
            else -> NivelResultado.FALLO to Clave.RESULTADO_FALLO
        }
        return Veredicto(nivel, Texto.de(titulo), Texto.plural(Clave.HITS_DE, hits.size, umbral), hits.size, hits.map { it.dado.id }.toSet())
    }

    override fun dadosExplosivos(ultimaRonda: List<ResultadoDado>, siguienteId: Int): List<DadoEnMesa> {
        if (!reglaDelSeis) return emptyList()
        var id = siguienteId
        return ultimaRonda.filter { it.tipo == TipoDado.D6 && it.valor == 6 }.map { DadoEnMesa(id++, TipoDado.D6) }
    }
}

/**
 * Vampiro: la Mascarada 5ª ed.: pool de d10, 6+ es éxito; cada PAR de 10 suma 4 éxitos (crítico).
 * Dados ESPECIALES = Hambre: un 10 de Hambre en un crítico lo vuelve "caótico"; un 1 de Hambre
 * en una tirada fallida es un "fallo bestial". [ParametrosTirada.objetivo] = dificultad.
 */
object VampiroV5 : SistemaReglas {
    override val id = "v5"
    override val nombre = Texto.de(Clave.SISTEMA_POOL_RIESGO)
    override val nombreCorto = Texto.de(Clave.SISTEMA_POOL_RIESGO_CORTO)
    override val descripcion = Texto.de(Clave.RIESGO_REGLAS)
    override val nombreEspecial = Texto.de(Clave.ESPECIAL_HAMBRE)
    override val campoObjetivo = CampoParametro(Texto.de(Clave.CAMPO_DIFICULTAD), 1..10, 3, etiquetaCorta = Texto.de(Clave.CAMPO_DIFICULTAD_CORTO))

    override fun tiradaSugerida() = pool {
        agregar(TipoDado.D10, 4)
        agregar(TipoDado.D10, 2, RolDado.ESPECIAL)
    }

    override fun evaluar(resultados: List<ResultadoDado>, parametros: ParametrosTirada): Veredicto {
        val d10 = resultados.filter { it.tipo == TipoDado.D10 }
        val aciertos = d10.filter { it.valor >= 6 }
        val dieces = d10.filter { it.valor == 10 }
        val pares = dieces.size / 2
        val exitos = aciertos.size + pares * 2
        val dificultad = parametros.objetivo ?: 1
        val logrado = exitos >= dificultad
        val (nivel, titulo) = when {
            logrado && pares > 0 && dieces.any { it.esEspecial } -> NivelResultado.EXITO_CRITICO to Clave.RIESGO_CRITICO
            logrado && pares > 0 -> NivelResultado.EXITO_CRITICO to Clave.RESULTADO_CRITICO
            logrado -> NivelResultado.EXITO to Clave.RESULTADO_EXITO
            d10.any { it.esEspecial && it.valor == 1 } -> NivelResultado.FALLO_CRITICO to Clave.RIESGO_FALLO
            exitos == 0 -> NivelResultado.FALLO to Clave.RIESGO_FALLO_TOTAL
            else -> NivelResultado.FALLO to Clave.RESULTADO_FALLO
        }
        return Veredicto(
            nivel, Texto.de(titulo), Texto.plural(Clave.POOL_EXITOS_DE, exitos, dificultad), exitos, aciertos.map { it.dado.id }.toSet()
        )
    }
}

/**
 * Year Zero Engine (Mutant, Alien, Vaesen, Forbidden Lands…): pool de d6, cada 6 es un éxito.
 * Dados ESPECIALES = Estrés (Alien): cualquier 1 en ellos dispara una tirada de Pánico.
 * Los 1 en dados normales importan si se "fuerza" la tirada.
 */
object YearZero : SistemaReglas {
    override val id = "yze"
    override val nombre = Texto.de(Clave.SISTEMA_POOL_SEIS)
    override val nombreCorto = Texto.de(Clave.SISTEMA_POOL_SEIS_CORTO)
    override val descripcion = Texto.de(Clave.SEIS_REGLAS)
    override val nombreEspecial = Texto.de(Clave.ESPECIAL_ESTRES)

    override fun tiradaSugerida() = pool { agregar(TipoDado.D6, 5) }

    override fun evaluar(resultados: List<ResultadoDado>, parametros: ParametrosTirada): Veredicto {
        val d6 = resultados.filter { it.tipo == TipoDado.D6 }
        val seises = d6.filter { it.valor == 6 }
        val panico = d6.any { it.esEspecial && it.valor == 1 }
        val unosBase = d6.count { !it.esEspecial && it.valor == 1 }
        val (nivel, titulo) = when {
            seises.size >= 2 -> NivelResultado.EXITO_CRITICO to Texto.plural(Clave.SEIS_EXITO_EFECTOS, seises.size - 1)
            seises.size == 1 -> NivelResultado.EXITO to Texto.de(Clave.RESULTADO_EXITO)
            else -> NivelResultado.FALLO to Texto.de(Clave.RESULTADO_FALLO)
        }
        val detalle = Texto.unido(
            listOfNotNull(
                Texto.plural(Clave.SEIS_SEISES, seises.size),
                if (unosBase > 0) Texto.plural(Clave.SEIS_UNOS_AL_FORZAR, unosBase) else null,
                if (panico) Texto.de(Clave.SEIS_PANICO) else null
            )
        )
        return Veredicto(
            if (panico && nivel == NivelResultado.FALLO) NivelResultado.FALLO_CRITICO else nivel,
            titulo, detalle, seises.size, seises.map { it.dado.id }.toSet()
        )
    }
}
