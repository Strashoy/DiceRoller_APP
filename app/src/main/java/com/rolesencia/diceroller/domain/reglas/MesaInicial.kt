package com.rolesencia.diceroller.domain.reglas

import com.rolesencia.diceroller.domain.dados.DadoEnMesa

/**
 * Cómo arranca la mesa de un sistema: su tirada sugerida y los parámetros de fábrica (modificador 0,
 * objetivo en su valor inicial, sin ventaja). Es lo que deja el botón "Limpiar" (F8, pedido de una
 * tester el 03/12: "llevar dados, modificador y dificultad a 0 de una vez").
 *
 * "A 0" literal no sirve en todos los sistemas (hay dificultades que no admiten 0 y una mesa sin
 * dados no se puede lanzar), por eso limpiar es volver al estado inicial del sistema.
 */
object MesaInicial {

    fun parametros(sistema: SistemaReglas): ParametrosTirada =
        ParametrosTirada(objetivo = sistema.campoObjetivo?.inicial)

    /**
     * La mesa ya está como al empezar: mismos dados (tipo y rol; la skin y el orden no cuentan) y
     * mismos parámetros. Así el botón sólo aparece cuando hay algo que limpiar.
     */
    fun esInicial(sistema: SistemaReglas, pool: List<DadoEnMesa>, parametros: ParametrosTirada): Boolean =
        parametros == parametros(sistema) && firma(pool) == firma(sistema.tiradaSugerida())

    private fun firma(pool: List<DadoEnMesa>) = pool.groupingBy { it.tipo to it.rol }.eachCount()
}
