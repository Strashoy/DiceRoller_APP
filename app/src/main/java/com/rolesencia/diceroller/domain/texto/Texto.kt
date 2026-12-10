package com.rolesencia.diceroller.domain.texto

/**
 * Un texto que ve el usuario, sin decir en qué idioma. El dominio no usa `R.string` (es de Android
 * y rompería la regla KMP 90/10): devuelve una [Clave] con sus valores y la UI la convierte al
 * idioma del teléfono (ver `ui/texto/TextoUi.kt`).
 */
sealed interface Texto {

    /** Texto traducible: la clave de `strings.xml` y los valores de sus `%1$s`, `%2$d`… */
    data class DeClave(val clave: Clave, val args: List<Any> = emptyList()) : Texto

    /**
     * **Transitorio.** Texto de un sistema que todavía no pasó a `strings.xml`: se muestra tal cual.
     * Desaparece cuando migren todos los sistemas (tanda 4 de la propuesta de arquitectura).
     */
    data class Literal(val texto: String) : Texto

    /**
     * Un número con su palabra en singular o plural según el idioma ("1 éxito" / "3 éxitos", "1 success" /
     * "3 successes"). La clave apunta a un `<plurals>` de `strings.xml`; [cantidad] elige la forma y
     * [args] llena los `%1$d`, `%2$d`… (el primero suele ser la misma cantidad).
     */
    data class Plural(val clave: Clave, val cantidad: Int, val args: List<Any> = listOf(cantidad)) : Texto

    /** Varias partes en una sola línea ("2 seises · 1 uno al forzar"), cada una traducida por separado. */
    data class Unido(val partes: List<Texto>, val separador: String = " · ") : Texto

    companion object {
        val VACIO: Texto = Literal("")
        fun de(clave: Clave, vararg args: Any): Texto = DeClave(clave, args.toList())
        /** `plural(Clave.POOL_EXITOS_DE, 3, 5)` → "3 éxitos de 5": la cantidad va primero y elige la forma. */
        fun plural(clave: Clave, cantidad: Int, vararg mas: Any): Texto = Plural(clave, cantidad, listOf<Any>(cantidad) + mas)
        /** Une las partes no vacías; con una sola, la devuelve tal cual. */
        fun unido(partes: List<Texto>, separador: String = " · "): Texto =
            partes.filter { it != VACIO }.let { if (it.size == 1) it[0] else Unido(it, separador) }
    }
}

/** Convierte un [Texto] a palabras. La implementación vive en la UI; los tests usan una propia. */
fun interface Traductor {
    fun traducir(texto: Texto): String
}

/**
 * Una entrada por texto del dominio. Si se agrega una y falta su `strings.xml`, la app no compila
 * (el `when` de `Clave.res()` es exhaustivo).
 */
enum class Clave {
    // Resultados que comparten varios sistemas
    RESULTADO_CRITICO,
    RESULTADO_PARCIAL,
    RESULTADO_FALLO,

    // Forged in the Dark
    SISTEMA_FITD,
    SISTEMA_FITD_CORTO,
    SISTEMA_FITD_REGLAS,
    FITD_EXITO_TOTAL,
    FITD_FALTAN_D6,
    FITD_DADO_CLAVE,

    // Pool de éxitos (tanda 2): compartidos
    RESULTADO_EXITO,
    POOL_PIFIA,
    POOL_EXITO_EXCEPCIONAL,
    /** `<plurals>`: "%1$d éxitos de %2$d". */
    POOL_EXITOS_DE,

    // Conteo de éxitos en d10 (tres variantes del catálogo)
    SISTEMA_POOL_UNOS_RESTAN,
    SISTEMA_POOL_UNOS_RESTAN_CORTO,
    SISTEMA_POOL_10_EXPLOTA,
    SISTEMA_POOL_10_EXPLOTA_CORTO,
    SISTEMA_POOL_10_DOBLE,
    SISTEMA_POOL_10_DOBLE_CORTO,
    POOL_REGLAS_BASE,
    POOL_REGLAS_DOBLE,
    POOL_REGLAS_UNOS,
    POOL_REGLAS_EXPLOTA,
    POOL_REGLAS_EXCEPCIONAL,

    // Pool de d6 con hits
    SISTEMA_POOL_HITS,
    SISTEMA_POOL_HITS_CORTO,
    SISTEMA_POOL_6_EXPLOTA,
    SISTEMA_POOL_6_EXPLOTA_CORTO,
    HITS_REGLAS,
    HITS_REGLA_DEL_SEIS,
    HITS_GLITCH_CRITICO,
    HITS_EXITO_GLITCH,
    HITS_FALLO_GLITCH,
    /** `<plurals>`: "%1$d hits de %2$d". */
    HITS_DE,

    // Pool de d10 con dados de riesgo
    SISTEMA_POOL_RIESGO,
    SISTEMA_POOL_RIESGO_CORTO,
    RIESGO_REGLAS,
    RIESGO_CRITICO,
    RIESGO_FALLO,
    RIESGO_FALLO_TOTAL,

    // Pool de d6, éxito con 6
    SISTEMA_POOL_SEIS,
    SISTEMA_POOL_SEIS_CORTO,
    SEIS_REGLAS,
    /** `<plurals>`: "Éxito +%1$d efectos". */
    SEIS_EXITO_EFECTOS,
    /** `<plurals>`: "%1$d seises". */
    SEIS_SEISES,
    /** `<plurals>`: "%1$d unos al forzar". */
    SEIS_UNOS_AL_FORZAR,
    SEIS_PANICO,

    // Nombre de los dados especiales de cada sistema (interruptor de la solapa, 03/12)
    ESPECIAL_HAMBRE,
    ESPECIAL_ESTRES,
    ESPECIAL_MIEDO,
    ESPECIAL_DESAFIO,

    // Etiquetas de los campos de cada sistema (tanda 4)
    CAMPO_DIFICULTAD,
    CAMPO_DIFICULTAD_CORTO,
    CAMPO_HABILIDAD,
    CAMPO_HABILIDAD_CORTO,
    CAMPO_OPOSICION,
    CAMPO_OPOSICION_CORTO,
    CAMPO_EXITOS_NECESARIOS,
    CAMPO_EXITOS_NECESARIOS_CORTO,
    CAMPO_UMBRAL,
    CAMPO_UMBRAL_CORTO,

    // Tanda 3: sistemas de suma, Percentil y Dado Legendario
    SISTEMA_SUMA,
    SUMA_REGLAS,
    SISTEMA_D20,
    SISTEMA_D20_CORTO,
    D20_REGLAS,
    D20_NATURAL_20,
    D20_NATURAL_1,
    FALTA_D20,
    SISTEMA_PBTA,
    SISTEMA_PBTA_CORTO,
    PBTA_REGLAS,
    PBTA_EXITO_COMPLETO,
    SISTEMA_CYPHER,
    SISTEMA_CYPHER_CORTO,
    CYPHER_REGLAS,
    CYPHER_EFECTO_MAYOR,
    CYPHER_EFECTO_MENOR,
    CYPHER_DANIO,
    CYPHER_INTRUSION,
    SISTEMA_FATE,
    FATE_REGLAS,
    FATE_EXITO_ESTILO,
    FATE_EMPATE,
    /** `<plurals>`: "%1$s aumentos" (la diferencia contra la oposición, con signo). */
    FATE_AUMENTOS,
    FATE_8,
    FATE_7,
    FATE_6,
    FATE_5,
    FATE_4,
    FATE_3,
    FATE_2,
    FATE_1,
    FATE_0,
    FATE_M1,
    FATE_M2,
    SISTEMA_DAGGERHEART,
    SISTEMA_DAGGERHEART_CORTO,
    DH_REGLAS,
    DH_FALTAN,
    DH_EXITO_ESPERANZA,
    DH_EXITO_MIEDO,
    DH_FALLO_ESPERANZA,
    DH_FALLO_MIEDO,
    SISTEMA_IRONSWORN,
    SISTEMA_IRONSWORN_CORTO,
    IS_REGLAS,
    IS_NECESITA,
    IS_FUERTE,
    IS_DEBIL,
    IS_FALLO,
    IS_COINCIDENCIA,
    IS_DETALLE,
    SISTEMA_PERCENTIL,
    PCT_REGLAS,
    PCT_NECESITA,
    PCT_EXTREMO,
    PCT_DIFICIL,
    PCT_NORMAL,
    PCT_PIFIA,
    SISTEMA_LEGENDARIO,
    SISTEMA_LEGENDARIO_CORTO,
    LEG_REGLAS,
    LEG_ATRIBUTO,
    LEG_ATRIBUTO_EXITO,
    LEG_ATRIBUTO_FALLO,
    LEG_SIN_DADOS,
    LEG_EXITO,
    LEG_PARCIAL,
    LEG_CAPACIDAD,
    LEG_FALLO,
    LEG_SIMBOLO_HEPTAGRAMA,
    LEG_SIMBOLO_YIN_YANG,
    LEG_SIMBOLO_MEGA,
    NOTACION_ESPECIAL,
    NOTACION_SIN_DADOS,
}
