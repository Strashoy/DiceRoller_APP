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

    companion object {
        val VACIO: Texto = Literal("")
        fun de(clave: Clave, vararg args: Any): Texto = DeClave(clave, args.toList())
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
}
